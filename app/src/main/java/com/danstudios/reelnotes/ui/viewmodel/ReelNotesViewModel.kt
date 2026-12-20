package com.danstudios.reelnotes.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.danstudios.reelnotes.ads.AdPlacementPolicy
import com.danstudios.reelnotes.billing.BillingManager
import com.danstudios.reelnotes.billing.ProOfferState
import com.danstudios.reelnotes.data.local.NoteCollectionCrossRef
import com.danstudios.reelnotes.data.local.PreferencesManager
import com.danstudios.reelnotes.data.network.InstagramSessionManager
import com.danstudios.reelnotes.data.repository.ReelNoteRepository
import com.danstudios.reelnotes.domain.extractor.ExtractionErrorType
import com.danstudios.reelnotes.domain.extractor.InstagramRestrictedException
import com.danstudios.reelnotes.domain.extractor.ProcessingStage
import com.danstudios.reelnotes.domain.extractor.ReelExtractionException
import com.danstudios.reelnotes.domain.extractor.ReelExtractionPipeline
import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.NoteCollection
import com.danstudios.reelnotes.domain.model.ReelNote
import com.danstudios.reelnotes.domain.model.ShoppingItem
import com.danstudios.reelnotes.domain.model.StepItem
import com.danstudios.reelnotes.domain.util.UrlParser
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class UiErrorMessage {
    data class Resource(@StringRes val resId: Int) : UiErrorMessage()
    data class Text(val value: String) : UiErrorMessage()
}

class ReelNotesViewModel(
    private val repository: ReelNoteRepository,
    private val preferences: PreferencesManager,
    private val billingManager: BillingManager? = null
) : ViewModel() {

    val isPro: StateFlow<Boolean> = billingManager?.isPro ?: MutableStateFlow(preferences.isPro).asStateFlow()
    val lifetimePriceString: StateFlow<String?> = billingManager?.lifetimePriceString ?: MutableStateFlow<String?>(null).asStateFlow()
    val offerState: StateFlow<ProOfferState> = billingManager?.offerState ?: MutableStateFlow<ProOfferState>(ProOfferState.Unavailable).asStateFlow()
    val isBillingLoading: StateFlow<Boolean> = billingManager?.isBillingLoading ?: MutableStateFlow(false).asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<NoteCategory?>(null)
    val selectedCategory: StateFlow<NoteCategory?> = _selectedCategory.asStateFlow()

    private val _selectedCollectionId = MutableStateFlow<Long?>(null)
    val selectedCollectionId: StateFlow<Long?> = _selectedCollectionId.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites: StateFlow<Boolean> = _onlyFavorites.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _processingStage = MutableStateFlow<ProcessingStage?>(null)
    val processingStage: StateFlow<ProcessingStage?> = _processingStage.asStateFlow()

    private val _errorMessage = MutableStateFlow<UiErrorMessage?>(null)
    val errorMessage: StateFlow<UiErrorMessage?> = _errorMessage.asStateFlow()

    private val _preferredLanguage = MutableStateFlow(preferences.preferredLanguage)
    val preferredLanguage: StateFlow<String> = _preferredLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(preferences.themeMode)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _isInstagramLoggedIn = MutableStateFlow(InstagramSessionManager.isLoggedIn())
    val isInstagramLoggedIn: StateFlow<Boolean> = _isInstagramLoggedIn.asStateFlow()

    private val _newlyCreatedNoteId = MutableSharedFlow<Long>()
    val newlyCreatedNoteId: SharedFlow<Long> = _newlyCreatedNoteId.asSharedFlow()

    private val _duplicateNoteOpenedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val duplicateNoteOpenedEvent: SharedFlow<Unit> = _duplicateNoteOpenedEvent.asSharedFlow()

    private val _navigateToNotesList = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)
    val navigateToNotesList: SharedFlow<Unit> = _navigateToNotesList.asSharedFlow()

    private val _showPaywall = MutableStateFlow(false)
    val showPaywall: StateFlow<Boolean> = _showPaywall.asStateFlow()

    private val _showOnboarding = MutableStateFlow(!preferences.hasSeenOnboarding)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private var hasPendingPostCreationAdCheck: Boolean = false
    private var lastDeletedNote: ReelNote? = null

    private val _recentlyDeletedNoteEvent = MutableSharedFlow<ReelNote>(extraBufferCapacity = 1)
    val recentlyDeletedNoteEvent: SharedFlow<ReelNote> = _recentlyDeletedNoteEvent.asSharedFlow()

    private val _restrictedReelInput = MutableStateFlow<String?>(null)
    val restrictedReelInput: StateFlow<String?> = _restrictedReelInput.asStateFlow()

    // All notes unfiltered for counts
    val allNotes: StateFlow<List<ReelNote>> = repository.getAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Shopping list items
    val shoppingItems: StateFlow<List<ShoppingItem>> = repository.getAllShoppingItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Collections & cross-refs
    val collections: StateFlow<List<NoteCollection>> = repository.getAllCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteCollectionCrossRefs: StateFlow<List<NoteCollectionCrossRef>> = repository.getAllNoteCollectionCrossRefs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notes filtered by search, category, favorites, and collection
    val filteredNotes: StateFlow<List<ReelNote>> = combine(
        allNotes,
        _searchQuery,
        _selectedCategory,
        _onlyFavorites,
        combine(_selectedCollectionId, noteCollectionCrossRefs) { colId, refs -> colId to refs }
    ) { allNotes, query, category, favOnly, (collectionId, crossRefs) ->
        val allowedNoteIdsForCollection: Set<Long>? = collectionId?.let { targetColId ->
            crossRefs.filter { it.collectionId == targetColId }.map { it.noteId }.toSet()
        }

        allNotes.filter { note ->
            val matchesCategory = (category == null || note.category == category)
            val matchesFav = (!favOnly || note.isFavorite)
            val matchesCollection = (allowedNoteIdsForCollection == null || note.id in allowedNoteIdsForCollection)
            val matchesQuery = if (query.isBlank()) {
                true
            } else {
                val cleanQ = query.removePrefix("#")
                note.title.contains(cleanQ, ignoreCase = true) ||
                    note.summary.contains(cleanQ, ignoreCase = true) ||
                    note.author?.contains(cleanQ, ignoreCase = true) == true ||
                    note.tags.any { it.contains(cleanQ, ignoreCase = true) } ||
                    note.rawCaption.contains(cleanQ, ignoreCase = true) ||
                    note.structuredData.personalNotes.contains(cleanQ, ignoreCase = true) ||
                    note.structuredData.ingredients.any { it.name.contains(cleanQ, ignoreCase = true) } ||
                    note.structuredData.steps.any { it.instruction.contains(cleanQ, ignoreCase = true) } ||
                    note.structuredData.places.any {
                        it.name.contains(cleanQ, ignoreCase = true) ||
                            (it.cityOrArea?.contains(cleanQ, ignoreCase = true) == true)
                    }
            }
            matchesCategory && matchesFav && matchesCollection && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getNoteById(id: Long): Flow<ReelNote?> {
        return repository.getNoteById(id)
    }

    fun getCollectionIdsForNote(noteId: Long): Flow<List<Long>> {
        return repository.getCollectionIdsForNote(noteId)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategory(category: NoteCategory?) {
        _selectedCategory.value = category
    }

    fun setSelectedCollection(collectionId: Long?) {
        _selectedCollectionId.value = collectionId
    }

    fun toggleOnlyFavorites() {
        _onlyFavorites.value = !_onlyFavorites.value
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun updateLanguage(lang: String) {
        preferences.preferredLanguage = lang
        _preferredLanguage.value = lang
    }

    fun updateThemeMode(mode: String) {
        preferences.themeMode = mode
        _themeMode.value = mode
    }

    fun dismissOnboarding() {
        preferences.hasSeenOnboarding = true
        _showOnboarding.value = false
    }

    fun dismissPaywall() {
        _showPaywall.value = false
    }

    fun openPaywall() {
        billingManager?.refreshOfferings()
        _showPaywall.value = true
    }

    fun recordNoteCreated() {
        preferences.totalNotesCreatedCount += 1
        preferences.notesCreatedSinceLastAd += 1
        hasPendingPostCreationAdCheck = true
    }

    fun consumeInterstitialOnDetailExit(
        nowMs: Long = System.currentTimeMillis(),
        isAdAvailable: Boolean = true
    ): Boolean {
        if (!hasPendingPostCreationAdCheck) return false
        hasPendingPostCreationAdCheck = false

        if (!isAdAvailable) return false

        val shouldShow = AdPlacementPolicy.shouldShowInterstitial(
            totalNotesCreated = preferences.totalNotesCreatedCount,
            notesSinceLastAd = preferences.notesCreatedSinceLastAd,
            lastInterstitialShownAtMs = preferences.lastInterstitialShownAtMs,
            nowMs = nowMs,
            isPro = preferences.isPro
        )
        if (shouldShow) {
            preferences.notesCreatedSinceLastAd = 0
            preferences.lastInterstitialShownAtMs = nowMs
        }
        return shouldShow
    }

    fun dismissRestrictedReel() {
        _restrictedReelInput.value = null
    }

    fun retryRestrictedReel(context: Context? = null) {
        val pending = _restrictedReelInput.value ?: return
        _restrictedReelInput.value = null
        processSharedUrl(sharedText = pending, context = context)
    }

    fun refreshInstagramLoginState() {
        _isInstagramLoggedIn.value = InstagramSessionManager.isLoggedIn()
    }

    fun logoutInstagram() {
        InstagramSessionManager.logout {
            _isInstagramLoggedIn.value = false
        }
    }

    fun toggleFavorite(note: ReelNote) {
        viewModelScope.launch {
            repository.toggleFavorite(note.id, !note.isFavorite)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            val existing = allNotes.value.firstOrNull { it.id == noteId }
            lastDeletedNote = existing
            repository.deleteNote(noteId)
            if (existing != null) {
                _recentlyDeletedNoteEvent.tryEmit(existing)
            }
        }
    }

    fun undoDeleteLastNote() {
        val toRestore = lastDeletedNote ?: return
        lastDeletedNote = null
        viewModelScope.launch {
            repository.saveNote(toRestore)
        }
    }

    fun saveEditedNote(
        originalNote: ReelNote,
        newTitle: String,
        newCategory: NoteCategory,
        newServings: String?,
        newPrepTime: String?,
        newCookTime: String?,
        newIngredients: List<IngredientItem>,
        newSteps: List<StepItem>,
        newPersonalNotes: String
    ) {
        viewModelScope.launch {
            val cleanTitle = newTitle.trim().ifEmpty { originalNote.title }
            val cleanIngredients = newIngredients
                .filter { it.name.isNotBlank() }
                .map {
                    it.copy(
                        name = it.name.trim(),
                        amount = it.amount?.trim()?.ifEmpty { null },
                        unit = it.unit?.trim()?.ifEmpty { null }
                    )
                }
            val cleanSteps = newSteps
                .filter { it.instruction.isNotBlank() }
                .mapIndexed { idx, step ->
                    step.copy(stepNumber = idx + 1, instruction = step.instruction.trim())
                }

            val updatedStructured = originalNote.structuredData.copy(
                servings = newServings?.trim()?.ifEmpty { null },
                prepTime = newPrepTime?.trim()?.ifEmpty { null },
                cookTime = newCookTime?.trim()?.ifEmpty { null },
                ingredients = cleanIngredients,
                steps = cleanSteps,
                personalNotes = newPersonalNotes.trim()
            )
            val updatedMarkdown = ReelExtractionPipeline.buildMarkdown(
                title = cleanTitle,
                author = originalNote.author,
                reelUrl = originalNote.reelUrl,
                category = newCategory,
                structuredData = updatedStructured,
                tags = originalNote.tags
            )
            repository.updateNote(
                originalNote.copy(
                    title = cleanTitle,
                    category = newCategory,
                    structuredData = updatedStructured,
                    markdownContent = updatedMarkdown
                )
            )
        }
    }

    fun updateIngredientChecked(note: ReelNote, ingredientIndex: Int, isChecked: Boolean) {
        viewModelScope.launch {
            val currentIngredients = note.structuredData.ingredients.toMutableList()
            if (ingredientIndex in currentIngredients.indices) {
                currentIngredients[ingredientIndex] = currentIngredients[ingredientIndex].copy(isChecked = isChecked)
                val updatedData = note.structuredData.copy(ingredients = currentIngredients)
                repository.updateNote(note.copy(structuredData = updatedData))
            }
        }
    }

    fun updateStepDone(note: ReelNote, stepNumber: Int, isDone: Boolean) {
        viewModelScope.launch {
            val currentSteps = note.structuredData.steps.toMutableList()
            val stepIndex = currentSteps.indexOfFirst { it.stepNumber == stepNumber }
            if (stepIndex != -1) {
                currentSteps[stepIndex] = currentSteps[stepIndex].copy(isDone = isDone)
                val updatedData = note.structuredData.copy(steps = currentSteps)
                repository.updateNote(note.copy(structuredData = updatedData))
            }
        }
    }

    // --- Shopping List Actions ---

    fun addIngredientsToShoppingList(
        ingredients: List<IngredientItem>,
        sourceNoteId: Long?,
        sourceNoteTitle: String?,
        onAdded: ((Int) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val isFrench = _preferredLanguage.value.startsWith("fr", ignoreCase = true)
            val count = repository.addIngredientsToShoppingList(
                ingredients = ingredients,
                sourceNoteId = sourceNoteId,
                sourceNoteTitle = sourceNoteTitle,
                useComma = isFrench
            )
            onAdded?.invoke(count)
        }
    }

    fun addManualShoppingItem(name: String) {
        viewModelScope.launch {
            repository.addManualShoppingItem(name)
        }
    }

    fun toggleShoppingItemChecked(id: Long, isChecked: Boolean) {
        viewModelScope.launch {
            repository.toggleShoppingItemChecked(id, isChecked)
        }
    }

    fun deleteShoppingItem(id: Long) {
        viewModelScope.launch {
            repository.deleteShoppingItem(id)
        }
    }

    fun clearCheckedShoppingItems() {
        viewModelScope.launch {
            repository.clearCheckedShoppingItems()
        }
    }

    // --- Collections Actions ---

    fun createCollection(name: String, emoji: String = "📁", assignNoteId: Long? = null) {
        viewModelScope.launch {
            val id = repository.createCollection(name, emoji)
            if (id > 0L && assignNoteId != null) {
                repository.setNoteInCollection(assignNoteId, id, true)
            }
        }
    }

    fun deleteCollection(collectionId: Long) {
        viewModelScope.launch {
            if (_selectedCollectionId.value == collectionId) {
                _selectedCollectionId.value = null
            }
            repository.deleteCollection(collectionId)
        }
    }

    fun setNoteInCollection(noteId: Long, collectionId: Long, inCollection: Boolean) {
        viewModelScope.launch {
            repository.setNoteInCollection(noteId, collectionId, inCollection)
        }
    }

    fun processSharedUrl(
        sharedText: String,
        manualCaption: String? = null,
        context: Context? = null,
        forceReanalyzeNoteId: Long? = null,
        onFinished: ((Long) -> Unit)? = null
    ) {
        if (sharedText.isBlank()) return

        _navigateToNotesList.tryEmit(Unit)

        viewModelScope.launch {
            // Deduplication check: if this Reel shortcode is already saved and we aren't forcing re-analysis, open it directly!
            if (forceReanalyzeNoteId == null && manualCaption.isNullOrBlank()) {
                val parsedInfo = UrlParser.extractReelInfo(sharedText)
                if (parsedInfo != null) {
                    val existing = repository.getNoteByShortcode(parsedInfo.shortcode)
                    if (existing != null) {
                        _duplicateNoteOpenedEvent.tryEmit(Unit)
                        _newlyCreatedNoteId.emit(existing.id)
                        onFinished?.invoke(existing.id)
                        return@launch
                    }
                }
            }

            val isSampleReel = sharedText.contains("SAMPLE", ignoreCase = true) ||
                sharedText.contains("DGS9fE8", ignoreCase = true)
            if (forceReanalyzeNoteId == null &&
                !com.danstudios.reelnotes.domain.util.FreeQuotaPolicy.canImportRecipe(
                    usedCount = preferences.freeRecipesUsedCount,
                    isPro = isPro.value,
                    isSample = isSampleReel
                )
            ) {
                billingManager?.refreshOfferings()
                _showPaywall.value = true
                return@launch
            }

            _isProcessing.value = true
            _processingStage.value = ProcessingStage.FETCHING
            try {
                com.danstudios.reelnotes.data.network.GeminiSummarizer.deviceHash =
                    com.danstudios.reelnotes.data.local.DeviceIdHelper.getDeviceHash(context)
                com.danstudios.reelnotes.data.network.GeminiSummarizer.isProActive = isPro.value
                val note = ReelExtractionPipeline.processReel(
                    sharedInput = sharedText,
                    preferredLanguage = preferences.preferredLanguage,
                    manualCaption = manualCaption,
                    context = context,
                    onStageUpdate = { stage ->
                        _processingStage.value = stage
                    }
                )

                _processingStage.value = ProcessingStage.SAVING
                val savedId = if (forceReanalyzeNoteId != null) {
                    val existing = allNotes.value.firstOrNull { it.id == forceReanalyzeNoteId }
                    val updatedNote = note.copy(
                        id = forceReanalyzeNoteId,
                        isFavorite = existing?.isFavorite ?: false,
                        createdAt = existing?.createdAt ?: note.createdAt,
                        structuredData = note.structuredData.copy(
                            personalNotes = existing?.structuredData?.personalNotes.orEmpty()
                        )
                    )
                    repository.updateNote(updatedNote)
                    forceReanalyzeNoteId
                } else {
                    val id = repository.saveNote(note)
                    recordNoteCreated()
                    if (!isPro.value && !isSampleReel) {
                        preferences.freeRecipesUsedCount += 1
                    }
                    id
                }
                _newlyCreatedNoteId.emit(savedId)
                onFinished?.invoke(savedId)
            } catch (e: InstagramRestrictedException) {
                if (manualCaption.isNullOrBlank()) {
                    _restrictedReelInput.value = sharedText
                } else {
                    _errorMessage.value = e.message?.let { UiErrorMessage.Text(it) }
                        ?: UiErrorMessage.Resource(ExtractionErrorType.REEL_UNAVAILABLE.messageRes)
                }
            } catch (e: ReelExtractionException) {
                _errorMessage.value = UiErrorMessage.Resource(e.errorType.messageRes)
            } catch (e: Exception) {
                _errorMessage.value = e.message?.takeIf { it.isNotBlank() }?.let { UiErrorMessage.Text(it) }
                    ?: UiErrorMessage.Resource(ExtractionErrorType.PROCESSING_FAILED.messageRes)
            } finally {
                _isProcessing.value = false
                _processingStage.value = null
            }
        }
    }

    fun retryLoadOfferings() {
        billingManager?.refreshOfferings()
    }

    fun purchasePro(activity: Activity, onComplete: ((Boolean, String?) -> Unit)? = null) {
        val manager = billingManager ?: run {
            onComplete?.invoke(false, "Billing manager not available")
            return
        }
        viewModelScope.launch {
            val result = manager.purchasePro(activity)
            if (result.isSuccess) {
                onComplete?.invoke(result.getOrDefault(false), null)
            } else {
                val err = result.exceptionOrNull()
                onComplete?.invoke(false, err?.localizedMessage ?: err?.message)
            }
        }
    }

    fun restorePurchases(onComplete: ((Boolean, String?) -> Unit)? = null) {
        val manager = billingManager ?: run {
            onComplete?.invoke(false, "Billing manager not available")
            return
        }
        viewModelScope.launch {
            val result = manager.restorePurchases()
            if (result.isSuccess) {
                onComplete?.invoke(result.getOrDefault(false), null)
            } else {
                val err = result.exceptionOrNull()
                onComplete?.invoke(false, err?.localizedMessage ?: err?.message)
            }
        }
    }

    class Factory(
        private val repository: ReelNoteRepository,
        private val preferences: PreferencesManager,
        private val billingManager: BillingManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReelNotesViewModel(repository, preferences, billingManager) as T
        }
    }
}
