package com.danstudios.reelnotes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.ads.AdPlacementPolicy
import com.danstudios.reelnotes.ads.AdaptiveBannerAd
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.ui.components.AddReelDialog
import com.danstudios.reelnotes.ui.components.AppLogo
import com.danstudios.reelnotes.ui.components.BottomBarTab
import com.danstudios.reelnotes.ui.components.CategoryChipRow
import com.danstudios.reelnotes.ui.components.CreateCollectionDialog
import com.danstudios.reelnotes.ui.components.FloatingBottomBar
import com.danstudios.reelnotes.ui.components.InstagramLoginDialog
import com.danstudios.reelnotes.ui.components.NoteCard
import com.danstudios.reelnotes.ui.components.OnboardingDialog
import com.danstudios.reelnotes.ui.components.PaywallDialog
import com.danstudios.reelnotes.ui.components.ProcessingOverlay
import com.danstudios.reelnotes.ui.components.rememberLocalizedDialogProviders
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.danstudios.reelnotes.ui.util.UrlLauncher
import com.danstudios.reelnotes.ui.viewmodel.ReelNotesViewModel
import com.danstudios.reelnotes.ui.viewmodel.UiErrorMessage
import kotlinx.coroutines.flow.collectLatest

@Composable
fun NotesListScreen(
    viewModel: ReelNotesViewModel,
    onNoteClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    onShoppingListClick: (() -> Unit)? = null
) {
    val colors = ClipMemoTheme.colors
    val context = LocalContext.current
    val notes by viewModel.filteredNotes.collectAsState()
    val allNotes by viewModel.allNotes.collectAsState()
    val shoppingItems by viewModel.shoppingItems.collectAsState()
    val collections by viewModel.collections.collectAsState()
    val selectedCollectionId by viewModel.selectedCollectionId.collectAsState()
    val noteCollectionCrossRefs by viewModel.noteCollectionCrossRefs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val onlyFavorites by viewModel.onlyFavorites.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val processingStage by viewModel.processingStage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val showOnboarding by viewModel.showOnboarding.collectAsState()
    val showPaywall by viewModel.showPaywall.collectAsState()
    val offerState by viewModel.offerState.collectAsState()
    val restrictedReelInput by viewModel.restrictedReelInput.collectAsState()
    val isPro by viewModel.isPro.collectAsState()
    val withLocalized = rememberLocalizedDialogProviders()

    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogInitialUrl by remember { mutableStateOf("") }
    var showInstagramLoginDialog by remember { mutableStateOf(false) }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var pendingRetryAfterLogin by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val uncheckedShoppingCount = remember(shoppingItems) { shoppingItems.count { !it.isChecked } }

    val totalNotesCount = allNotes.size
    val categoryCounts: Map<NoteCategory?, Int> = remember(allNotes) {
        val map = mutableMapOf<NoteCategory?, Int>()
        for (cat in NoteCategory.entries) {
            map[cat] = allNotes.count { it.category == cat }
        }
        map
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let { err ->
            val msg = when (err) {
                is UiErrorMessage.Resource -> context.getString(err.resId)
                is UiErrorMessage.Text -> err.value
            }
            if (msg.contains("Paramètres") || msg.contains("Settings")) {
                val res = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = context.getString(R.string.tab_settings),
                    duration = SnackbarDuration.Long
                )
                if (res == SnackbarResult.ActionPerformed) {
                    onSettingsClick()
                }
            } else {
                snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            }
            viewModel.clearError()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.recentlyDeletedNoteEvent.collectLatest {
            val res = snackbarHostState.showSnackbar(
                message = context.getString(R.string.snackbar_note_deleted),
                actionLabel = context.getString(R.string.snackbar_undo),
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteLastNote()
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Editorial Top Bar: Brand Identity + Shopping List Pill (>= 48dp touch target)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(size = 34.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.textPrimary
                            )
                            if (totalNotesCount > 0) {
                                Text(
                                    text = if (totalNotesCount == 1) {
                                        stringResource(R.string.home_notes_count_singular, totalNotesCount)
                                    } else {
                                        stringResource(R.string.home_notes_count, totalNotesCount)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                            }
                        }
                    }

                    if (onShoppingListClick != null) {
                        val hasActiveItems = uncheckedShoppingCount > 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (hasActiveItems) colors.accentSoft else colors.surface)
                                .border(
                                    1.dp,
                                    if (hasActiveItems) colors.accentBorder else colors.border,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(
                                    role = Role.Button,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = colors.accent),
                                    onClick = onShoppingListClick
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingCart,
                                contentDescription = stringResource(R.string.shopping_list_title),
                                tint = if (hasActiveItems) colors.accentText else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            if (hasActiveItems) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "$uncheckedShoppingCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.accentText
                                )
                            }
                        }
                    }
                }

                // Editorial Search Field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = colors.textPlaceholder,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { viewModel.setSearchQuery("") },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.btn_close),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Category filter row only when multiple categories are active (100% cooking pivot removes redundant Tout/Recettes pair)
                if (com.danstudios.reelnotes.domain.model.NoteCategory.activeCategories.size > 1) {
                    CategoryChipRow(
                        selectedCategory = selectedCategory,
                        onlyFavorites = onlyFavorites,
                        onCategorySelected = { viewModel.setCategory(it) },
                        onToggleFavorites = { viewModel.toggleOnlyFavorites() },
                        categoryCounts = categoryCounts,
                        totalNotesCount = totalNotesCount
                    )
                }

                // Custom Collections / Notebooks Row
                if (totalNotesCount > 0 || collections.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        collections.forEach { col ->
                            val isSelected = selectedCollectionId == col.id
                            val colCount = noteCollectionCrossRefs.count { it.collectionId == col.id }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        role = Role.Tab,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(color = colors.accent),
                                        onClick = {
                                            viewModel.setSelectedCollection(if (isSelected) null else col.id)
                                        }
                                    )
                                    .padding(vertical = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) colors.accentSoft else colors.surface)
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.accentBorder else colors.border,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (col.emoji == "📁" || col.emoji.isBlank()) {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.accentText else colors.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Text(text = col.emoji, fontSize = 12.sp)
                                    }
                                    Text(
                                        text = col.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.accentText else colors.textSecondary
                                    )
                                    if (colCount > 0) {
                                        Text(
                                            text = "$colCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) colors.accentText else colors.textTertiary
                                        )
                                    }
                                }
                            }
                        }

                        // "+ Carnet / + Collection" action pill with vector folder icon
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    role = Role.Button,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = colors.primary),
                                    onClick = { showCreateCollectionDialog = true }
                                )
                                .padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CreateNewFolder,
                                    contentDescription = null,
                                    tint = colors.primaryText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.btn_new_collection).removePrefix("+").trim(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Feed or Editorial Empty State
                if (notes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp)
                            .padding(bottom = 148.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(colors.primarySoft)
                                    .border(1.dp, colors.primaryBorder, CircleShape)
                            ) {
                                val icon = when {
                                    onlyFavorites -> Icons.AutoMirrored.Outlined.MenuBook
                                    searchQuery.isNotBlank() -> Icons.Default.Search
                                    else -> Icons.Outlined.RestaurantMenu
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = colors.primaryText,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Text(
                                text = when {
                                    onlyFavorites -> stringResource(R.string.empty_favorites_title)
                                    searchQuery.isNotBlank() -> stringResource(R.string.empty_search_title)
                                    selectedCategory != null || selectedCollectionId != null -> stringResource(R.string.empty_category_title)
                                    else -> stringResource(R.string.empty_notes_title)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = when {
                                    onlyFavorites -> stringResource(R.string.empty_favorites_subtitle)
                                    searchQuery.isNotBlank() -> stringResource(R.string.empty_search_subtitle)
                                    else -> stringResource(R.string.empty_notes_subtitle)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )

                            if (!onlyFavorites && searchQuery.isBlank() && selectedCategory == null && selectedCollectionId == null) {
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(
                                    onClick = {
                                        addDialogInitialUrl = ""
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.empty_notes_cta),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedButton(
                                    onClick = {
                                        viewModel.processSharedUrl(
                                            sharedText = UrlLauncher.SAMPLE_REEL_URL,
                                            context = context
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, colors.primaryBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = colors.surface,
                                        contentColor = colors.primaryText
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.empty_notes_try_sample),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 160.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                onClick = { onNoteClick(note.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(note) }
                            )
                        }
                    }
                }
            }

            // Bottom Floating Dock + SnackbarHost + Adaptive Banner Ad
            val selectedTab = if (onlyFavorites) BottomBarTab.FAVORITES else BottomBarTab.NOTES
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colors.surface,
                        contentColor = colors.textPrimary,
                        actionColor = colors.primaryText,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
                    )
                }

                FloatingBottomBar(
                    selectedTab = selectedTab,
                    shoppingBadgeCount = uncheckedShoppingCount,
                    onTabSelected = { tab ->
                        when (tab) {
                            BottomBarTab.NOTES -> {
                                if (onlyFavorites) viewModel.toggleOnlyFavorites()
                                viewModel.setCategory(null)
                                viewModel.setSelectedCollection(null)
                            }
                            BottomBarTab.FAVORITES -> {
                                if (!onlyFavorites) viewModel.toggleOnlyFavorites()
                            }
                            BottomBarTab.SHOPPING -> {
                                onShoppingListClick?.invoke()
                            }
                            BottomBarTab.SETTINGS -> {
                                onSettingsClick()
                            }
                        }
                    },
                    onAddClick = {
                        addDialogInitialUrl = ""
                        showAddDialog = true
                    },
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                if (AdPlacementPolicy.shouldShowHomeBanner(totalNotesCount, isPro)) {
                    AdaptiveBannerAd()
                }
            }
        }
    }

    if (showAddDialog) {
        AddReelDialog(
            onDismiss = { showAddDialog = false },
            initialUrl = addDialogInitialUrl,
            onSubmit = { url, caption ->
                showAddDialog = false
                viewModel.processSharedUrl(
                    sharedText = url,
                    manualCaption = caption,
                    context = context
                )
            }
        )
    }

    if (showCreateCollectionDialog) {
        CreateCollectionDialog(
            onDismiss = { showCreateCollectionDialog = false },
            onCreate = { name, emoji ->
                showCreateCollectionDialog = false
                viewModel.createCollection(name, emoji)
            }
        )
    }

    restrictedReelInput?.takeIf { !showInstagramLoginDialog }?.let { blockedInput ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestrictedReel() },
            containerColor = colors.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(24.dp)),
            title = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.restricted_reel_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
            },
            text = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.restricted_reel_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                withLocalized {
                    Button(
                        onClick = {
                            pendingRetryAfterLogin = true
                            showInstagramLoginDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.restricted_reel_btn_login))
                    }
                }
            },
            dismissButton = {
                withLocalized {
                    TextButton(
                        onClick = {
                            addDialogInitialUrl = blockedInput
                            viewModel.dismissRestrictedReel()
                            showAddDialog = true
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryText)
                    ) {
                        Text(stringResource(R.string.restricted_reel_btn_paste))
                    }
                }
            }
        )
    }

    if (showPaywall) {
        val activity = context as? android.app.Activity
        val availableOffer = offerState as? com.danstudios.reelnotes.billing.ProOfferState.Available
        val isLoadingPrice = offerState is com.danstudios.reelnotes.billing.ProOfferState.Loading
        PaywallDialog(
            formattedPrice = availableOffer?.priceString,
            isLoadingPrice = isLoadingPrice,
            onBuyClick = {
                if (activity != null) {
                    viewModel.purchasePro(activity) { success, _ ->
                        if (success) viewModel.dismissPaywall()
                    }
                } else {
                    viewModel.dismissPaywall()
                }
            },
            onRestoreClick = {
                viewModel.restorePurchases { success, _ ->
                    if (success) viewModel.dismissPaywall()
                }
            },
            onDismiss = { viewModel.dismissPaywall() }
        )
    }

    if (showOnboarding) {
        OnboardingDialog(
            onDismiss = { viewModel.dismissOnboarding() },
            onTrySampleReel = {
                viewModel.dismissOnboarding()
                viewModel.processSharedUrl(
                    sharedText = UrlLauncher.SAMPLE_REEL_URL,
                    context = context
                )
            },
            onConnectInstagram = {
                viewModel.dismissOnboarding()
                showInstagramLoginDialog = true
            }
        )
    }

    if (showInstagramLoginDialog) {
        InstagramLoginDialog(
            onDismiss = {
                showInstagramLoginDialog = false
                pendingRetryAfterLogin = false
            },
            onLoginSuccess = {
                showInstagramLoginDialog = false
                viewModel.refreshInstagramLoginState()
                if (pendingRetryAfterLogin) {
                    pendingRetryAfterLogin = false
                    viewModel.retryRestrictedReel(context)
                }
            }
        )
    }

    if (isProcessing) {
        ProcessingOverlay(stage = processingStage)
    }
}
