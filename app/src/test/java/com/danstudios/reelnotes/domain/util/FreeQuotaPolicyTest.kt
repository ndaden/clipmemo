package com.danstudios.reelnotes.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeQuotaPolicyTest {

    @Test
    fun `allows first 5 non-sample recipes then blocks free users`() {
        for (used in 0 until 5) {
            assertTrue(FreeQuotaPolicy.canImportRecipe(usedCount = used, isPro = false))
        }
        assertFalse(FreeQuotaPolicy.canImportRecipe(usedCount = 5, isPro = false))
        assertFalse(FreeQuotaPolicy.canImportRecipe(usedCount = 12, isPro = false))
    }

    @Test
    fun `always allows sample recipe and Pro users`() {
        assertTrue(FreeQuotaPolicy.canImportRecipe(usedCount = 5, isPro = false, isSample = true))
        assertTrue(FreeQuotaPolicy.canImportRecipe(usedCount = 100, isPro = true))
    }

    @Test
    fun `remaining and low quota hint behave cleanly`() {
        assertEquals(5, FreeQuotaPolicy.remainingFreeRecipes(0, isPro = false))
        assertEquals(2, FreeQuotaPolicy.remainingFreeRecipes(3, isPro = false))
        assertEquals(0, FreeQuotaPolicy.remainingFreeRecipes(7, isPro = false))

        assertFalse(FreeQuotaPolicy.shouldShowLowQuotaHint(2, isPro = false))
        assertTrue(FreeQuotaPolicy.shouldShowLowQuotaHint(3, isPro = false))
        assertTrue(FreeQuotaPolicy.shouldShowLowQuotaHint(4, isPro = false))
        assertFalse(FreeQuotaPolicy.shouldShowLowQuotaHint(5, isPro = false))
        assertFalse(FreeQuotaPolicy.shouldShowLowQuotaHint(4, isPro = true))
    }
}
