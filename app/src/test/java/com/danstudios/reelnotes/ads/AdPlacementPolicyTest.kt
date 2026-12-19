package com.danstudios.reelnotes.ads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPlacementPolicyTest {

    @Test
    fun `shows interstitial after every single conversion with no grace period or cooldown`() {
        assertTrue(
            AdPlacementPolicy.shouldShowInterstitial(
                totalNotesCreated = 1,
                notesSinceLastAd = 1,
                lastInterstitialShownAtMs = 0L,
                nowMs = 1_000_000L
            )
        )
        assertTrue(
            AdPlacementPolicy.shouldShowInterstitial(
                totalNotesCreated = 2,
                notesSinceLastAd = 1,
                lastInterstitialShownAtMs = 1_000_000L,
                nowMs = 1_005_000L
            )
        )
        assertTrue(
            AdPlacementPolicy.shouldShowInterstitial(
                totalNotesCreated = 3,
                notesSinceLastAd = 1,
                lastInterstitialShownAtMs = 1_005_000L,
                nowMs = 1_010_000L
            )
        )
    }

    @Test
    fun `does not show interstitial when no note was created since last ad`() {
        assertFalse(
            AdPlacementPolicy.shouldShowInterstitial(
                totalNotesCreated = 4,
                notesSinceLastAd = 0,
                lastInterstitialShownAtMs = 1_000_000L,
                nowMs = 2_000_000L
            )
        )
    }

    @Test
    fun `hides home banner when note library is empty and shows it when not empty`() {
        assertFalse(AdPlacementPolicy.shouldShowHomeBanner(totalNotesCount = 0))
        assertTrue(AdPlacementPolicy.shouldShowHomeBanner(totalNotesCount = 1))
        assertTrue(AdPlacementPolicy.shouldShowHomeBanner(totalNotesCount = 10))
    }

    @Test
    fun `never shows interstitial or home banner when isPro is true`() {
        assertFalse(
            AdPlacementPolicy.shouldShowInterstitial(
                totalNotesCreated = 3,
                notesSinceLastAd = 3,
                lastInterstitialShownAtMs = 0L,
                nowMs = 1_000_000L,
                isPro = true
            )
        )
        assertFalse(
            AdPlacementPolicy.shouldShowInterstitial(
                totalNotesCreated = 10,
                notesSinceLastAd = 10,
                lastInterstitialShownAtMs = 1_000_000L,
                nowMs = 2_000_000L,
                isPro = true
            )
        )
        assertFalse(AdPlacementPolicy.shouldShowHomeBanner(totalNotesCount = 5, isPro = true))
    }
}
