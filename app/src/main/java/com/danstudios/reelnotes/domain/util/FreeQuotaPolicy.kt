package com.danstudios.reelnotes.domain.util

/**
 * Free tier quota policy for ReelFoody:
 * - 5 free recipe imports per device (tracked locally + server-side via hashed ANDROID_ID).
 * - Saved recipes remain readable forever even after quota exhaustion.
 * - Sample recipe, duplicates, and failed imports never count against the quota.
 */
object FreeQuotaPolicy {
    const val FREE_RECIPES_LIMIT = 5

    fun canImportRecipe(usedCount: Int, isPro: Boolean, isSample: Boolean = false): Boolean {
        if (isPro || isSample) return true
        return usedCount < FREE_RECIPES_LIMIT
    }

    fun remainingFreeRecipes(usedCount: Int, isPro: Boolean): Int {
        if (isPro) return Int.MAX_VALUE
        return (FREE_RECIPES_LIMIT - usedCount).coerceAtLeast(0)
    }

    fun shouldShowLowQuotaHint(usedCount: Int, isPro: Boolean): Boolean {
        if (isPro) return false
        val remaining = remainingFreeRecipes(usedCount, isPro)
        return remaining in 1..2
    }
}
