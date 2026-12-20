package com.danstudios.reelnotes.ui.viewmodel

import com.danstudios.reelnotes.data.local.PreferencesManager
import com.danstudios.reelnotes.data.local.ReelNoteDao
import com.danstudios.reelnotes.data.local.ReelNoteEntity
import com.danstudios.reelnotes.data.repository.ReelNoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReelNotesViewModelNavigationTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeDao = object : ReelNoteDao {
        override fun getAllNotes(): Flow<List<ReelNoteEntity>> = flowOf(emptyList())
        override fun getNoteById(id: Long): Flow<ReelNoteEntity?> = flowOf(null)
        override suspend fun getNoteByShortcode(shortcode: String): ReelNoteEntity? = null
        override fun getFavoriteNotes(): Flow<List<ReelNoteEntity>> = flowOf(emptyList())
        override fun getNotesByCategory(category: String): Flow<List<ReelNoteEntity>> = flowOf(emptyList())
        override fun searchNotes(query: String): Flow<List<ReelNoteEntity>> = flowOf(emptyList())
        override suspend fun insertNote(note: ReelNoteEntity): Long = 1L
        override suspend fun updateNote(note: ReelNoteEntity) {}
        override suspend fun deleteNote(note: ReelNoteEntity) {}
        override suspend fun deleteById(id: Long) {}
        override suspend fun updateFavorite(id: Long, isFavorite: Boolean, updatedAt: Long) {}
    }

    private val fakeRepository = ReelNoteRepository(fakeDao)
    private val fakePreferences = object : PreferencesManager(null) {
        override var preferredLanguage: String = "fr"
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testProcessSharedUrlEmitsNavigateToNotesList() = runTest {
        val viewModel = ReelNotesViewModel(fakeRepository, fakePreferences)

        viewModel.processSharedUrl("https://www.instagram.com/reel/C_JGaVLuiU0")

        val event = viewModel.navigateToNotesList.firstOrNull()
        assertNotNull("Expected navigateToNotesList to emit an event when valid URL is shared", event)
    }

    @Test
    fun testProcessSharedUrlWithBlankDoesNotEmitNavigate() = runTest {
        val viewModel = ReelNotesViewModel(fakeRepository, fakePreferences)

        viewModel.processSharedUrl("   ")

        val replayCache = viewModel.navigateToNotesList.replayCache
        assertTrue("Expected no navigation event for blank input", replayCache.isEmpty())
    }

    @Test
    fun testOnboardingShownOnFirstLaunch() = runTest {
        val prefs = object : PreferencesManager(null) {
            override var hasSeenOnboarding: Boolean = false
        }
        val viewModel = ReelNotesViewModel(fakeRepository, prefs)
        assertTrue("Expected showOnboarding to be true on first launch", viewModel.showOnboarding.value)
    }

    @Test
    fun testDismissOnboardingPersistsPreference() = runTest {
        var persisted = false
        val prefs = object : PreferencesManager(null) {
            override var hasSeenOnboarding: Boolean
                get() = persisted
                set(value) { persisted = value }
        }
        val viewModel = ReelNotesViewModel(fakeRepository, prefs)
        assertTrue(viewModel.showOnboarding.value)

        viewModel.dismissOnboarding()

        assertTrue("Expected hasSeenOnboarding to be persisted as true", prefs.hasSeenOnboarding)
        assertTrue("Expected showOnboarding StateFlow to become false", !viewModel.showOnboarding.value)
    }

    @Test
    fun testOnboardingNotShownWhenAlreadySeen() = runTest {
        val prefs = object : PreferencesManager(null) {
            override var hasSeenOnboarding: Boolean = true
        }
        val viewModel = ReelNotesViewModel(fakeRepository, prefs)
        assertTrue("Expected showOnboarding to be false when already seen", !viewModel.showOnboarding.value)
    }

    @Test
    fun testInterstitialOnDetailExitFollowsGraceFrequencyAndCooldownPolicy() = runTest {
        val prefs = object : PreferencesManager(null) {
            override var totalNotesCreatedCount: Int = 0
            override var notesCreatedSinceLastAd: Int = 0
            override var lastInterstitialShownAtMs: Long = 0L
        }
        val viewModel = ReelNotesViewModel(fakeRepository, prefs)
        val t0 = 1_000_000L

        // Browsing an existing note without creating one should never show an interstitial
        assertTrue(!viewModel.consumeInterstitialOnDetailExit(t0))

        // Note 1: grace note (no interstitial on the very first recipe!)
        viewModel.recordNoteCreated()
        assertTrue(!viewModel.consumeInterstitialOnDetailExit(t0 + 10_000L))

        // Note 2: shows ad on exit
        viewModel.recordNoteCreated()
        assertTrue(viewModel.consumeInterstitialOnDetailExit(t0 + 12_000L))

        // Exiting detail again (e.g. after viewing an existing note) does not re-trigger ad
        assertTrue(!viewModel.consumeInterstitialOnDetailExit(t0 + 15_000L))

        // Note 2: shows ad on exit immediately even with no cooldown elapsed
        viewModel.recordNoteCreated()
        assertTrue(viewModel.consumeInterstitialOnDetailExit(t0 + 20_000L))

        // Note 3: shows ad on exit immediately again
        viewModel.recordNoteCreated()
        assertTrue(viewModel.consumeInterstitialOnDetailExit(t0 + 30_000L))
    }

    @Test
    fun testInterstitialCountersNotResetWhenAdNotReadyOnExit() = runTest {
        val prefs = object : PreferencesManager(null) {
            override var totalNotesCreatedCount: Int = 2
            override var notesCreatedSinceLastAd: Int = 2
            override var lastInterstitialShownAtMs: Long = 0L
        }
        val viewModel = ReelNotesViewModel(fakeRepository, prefs)
        val t0 = 1_000_000L

        // 3rd note created, eligible for ad, but ad is not loaded (offline)
        viewModel.recordNoteCreated()
        assertTrue(
            !viewModel.consumeInterstitialOnDetailExit(
                nowMs = t0,
                isAdAvailable = false
            )
        )

        // Next note (4th note) when ad becomes ready should now show the ad immediately on exit
        viewModel.recordNoteCreated()
        assertTrue(
            viewModel.consumeInterstitialOnDetailExit(
                nowMs = t0 + 30_000L,
                isAdAvailable = true
            )
        )
    }

    @Test
    fun testInterstitialBlockedWhenUserIsPro() = runTest {
        val prefs = object : PreferencesManager(null) {
            override var totalNotesCreatedCount: Int = 2
            override var notesCreatedSinceLastAd: Int = 2
            override var lastInterstitialShownAtMs: Long = 0L
            override var isPro: Boolean = true
        }
        val viewModel = ReelNotesViewModel(fakeRepository, prefs)
        val t0 = 1_000_000L

        viewModel.recordNoteCreated()
        val shouldShow = viewModel.consumeInterstitialOnDetailExit(
            nowMs = t0,
            isAdAvailable = true
        )
        assertTrue("Expected interstitial to be blocked when user is Pro", !shouldShow)
    }

    @Test
    fun testPurchaseProUpdatesStateFlow() = runTest {
        val fakeBilling = com.danstudios.reelnotes.billing.FakeBillingManager(initialIsPro = false)
        val viewModel = ReelNotesViewModel(fakeRepository, fakePreferences, fakeBilling)

        assertTrue(!viewModel.isPro.value)

        var purchaseSuccess: Boolean? = null
        viewModel.purchasePro(android.app.Activity()) { success, _ ->
            purchaseSuccess = success
        }

        testScheduler.advanceUntilIdle()
        assertTrue("Expected fakeBilling.isPro to become true", fakeBilling.isPro.value)
        assertTrue("Expected purchaseSuccess to be true", purchaseSuccess == true)
    }
}
