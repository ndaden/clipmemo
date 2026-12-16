package com.danstudios.reelnotes.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeColorsTest {

    @Test
    fun testDarkPremiumPaletteValues() {
        assertEquals(Color(0xFF0A0B0E), DarkBackground)
        assertEquals(Color(0xFF14161D), DarkSurface)
        assertEquals(Color(0xFF1C1F2B), DarkSurfaceElevated)
        assertEquals(Color(0xFF232733), DarkBorder)
        assertEquals(Color(0xFF8B5CF6), NeonViolet)
        assertEquals(Color(0xFF10B981), EmeraldSuccess)
        assertEquals(Color(0xFF06B6D4), CyanAccent)
        assertEquals(Color(0xFFFBBF24), GoldStar)
        assertEquals(Color(0xFFF8FAFC), TextPrimary)
        assertEquals(Color(0xFFEF4444), ErrorRed)
        assertEquals(Color(0xFFFCA5A5), ErrorRedLight)
    }

    @Test
    fun testLightThemeMeetsWcagAaTextContrast() {
        val c = LightClipMemoColors
        assertContrastAtLeast(c.textPrimary, c.surface, 4.5, "Light textPrimary on surface")
        assertContrastAtLeast(c.textPrimary, c.background, 4.5, "Light textPrimary on background")
        assertContrastAtLeast(c.textSecondary, c.surface, 4.5, "Light textSecondary on surface")
        assertContrastAtLeast(c.textTertiary, c.surface, 4.5, "Light textTertiary on surface")
        assertContrastAtLeast(c.onPrimary, c.primary, 4.5, "Light onPrimary on primary")
        assertContrastAtLeast(c.primaryText, c.surface, 4.5, "Light primaryText on surface")
        assertContrastAtLeast(c.primaryText, c.primarySoft, 4.5, "Light primaryText on primarySoft")
        assertContrastAtLeast(c.accentText, c.surface, 4.5, "Light accentText on surface")
        assertContrastAtLeast(c.accentText, c.accentSoft, 4.5, "Light accentText on accentSoft")
        assertContrastAtLeast(c.successText, c.surface, 4.5, "Light successText on surface")
        assertContrastAtLeast(c.warningText, c.warningSoft, 4.5, "Light warningText on warningSoft")
        assertContrastAtLeast(c.dangerText, c.surface, 4.5, "Light dangerText on surface")
    }

    @Test
    fun testDarkThemeMeetsWcagAaTextContrast() {
        val c = DarkClipMemoColors
        assertContrastAtLeast(c.textPrimary, c.surface, 4.5, "Dark textPrimary on surface")
        assertContrastAtLeast(c.textPrimary, c.background, 4.5, "Dark textPrimary on background")
        assertContrastAtLeast(c.textSecondary, c.surface, 4.5, "Dark textSecondary on surface")
        assertContrastAtLeast(c.textTertiary, c.surface, 4.5, "Dark textTertiary on surface")
        assertContrastAtLeast(c.onPrimary, c.primary, 4.5, "Dark onPrimary on primary")
        assertContrastAtLeast(c.primaryText, c.surface, 4.5, "Dark primaryText on surface")
        assertContrastAtLeast(c.primaryText, c.primarySoft, 4.5, "Dark primaryText on primarySoft")
        assertContrastAtLeast(c.accentText, c.surface, 4.5, "Dark accentText on surface")
        assertContrastAtLeast(c.accentText, c.accentSoft, 4.5, "Dark accentText on accentSoft")
        assertContrastAtLeast(c.successText, c.surface, 4.5, "Dark successText on surface")
        assertContrastAtLeast(c.warningText, c.warningSoft, 4.5, "Dark warningText on warningSoft")
        assertContrastAtLeast(c.dangerText, c.surface, 4.5, "Dark dangerText on surface")
    }

    @Test
    fun testThemeModeStorageParsing() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("system"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("unknown"))
    }

    private fun assertContrastAtLeast(fg: Color, bg: Color, minRatio: Double, label: String) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$label contrast was ${"%.2f".format(ratio)}:1 (expected >= $minRatio:1)", ratio >= minRatio)
    }

    private fun contrastRatio(c1: Color, c2: Color): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
