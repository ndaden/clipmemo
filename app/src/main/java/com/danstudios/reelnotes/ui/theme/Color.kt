package com.danstudios.reelnotes.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Legacy Dark Palette Primitives (kept for backward compatibility & ThemeColorsTest)
val DarkBackground = Color(0xFF0A0B0E)
val DarkSurface = Color(0xFF14161D)
val DarkSurfaceElevated = Color(0xFF1C1F2B)
val DarkBorder = Color(0xFF232733)
val DarkBorderHover = Color(0xFF383D52)

val NeonViolet = Color(0xFF8B5CF6)
val NeonVioletLight = Color(0xFFA78BFA)
val NeonVioletDark = Color(0xFF6D28D9)
val EmeraldSuccess = Color(0xFF10B981)
val EmeraldLight = Color(0xFF34D399)
val CyanAccent = Color(0xFF06B6D4)
val GoldStar = Color(0xFFFBBF24)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextTertiary = Color(0xFF64748B)
val TextPlaceholder = Color(0xFF475569)

val RecipeColor = Color(0xFFF59E0B)
val WorkoutColor = Color(0xFF10B981)
val TipsColor = Color(0xFF8B5CF6)
val TutorialColor = Color(0xFF06B6D4)
val TravelColor = Color(0xFF3B82F6)
val ProductColor = Color(0xFFEC4899)
val GeneralColor = Color(0xFF94A3B8)

val ErrorRed = Color(0xFFEF4444)
val ErrorRedLight = Color(0xFFFCA5A5)

// Editorial Light Palette Primitives (WCAG AA >= 4.5:1 verified)
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFF1F5F9)
val LightBorder = Color(0xFFE2E8F0)
val LightBorderStrong = Color(0xFFCBD5E1)

val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextTertiary = Color(0xFF64748B)
val LightTextPlaceholder = Color(0xFF64748B)

val EditorialIndigo = Color(0xFF4F46E5)
val EditorialIndigoDark = Color(0xFF4338CA)
val EditorialIndigoLight = Color(0xFFA5B4FC)
val EditorialIndigoSoftLight = Color(0xFFEEF2FF)
val EditorialIndigoSoftDark = Color(0xFF1E2243)

val EditorialTealLight = Color(0xFF0F766E)
val EditorialTealDark = Color(0xFF2DD4BF)
val EditorialTealSoftLight = Color(0xFFF0FDFA)
val EditorialTealSoftDark = Color(0xFF112E2E)

val EditorialSuccessLight = Color(0xFF059669)
val EditorialSuccessTextLight = Color(0xFF047857)
val EditorialSuccessSoftLight = Color(0xFFECFDF5)
val EditorialSuccessSoftDark = Color(0xFF0F2922)

val EditorialWarningTextLight = Color(0xFFB45309)
val EditorialWarningSoftLight = Color(0xFFFFFBEB)
val EditorialWarningSoftDark = Color(0xFF2B2111)

val EditorialDangerLight = Color(0xFFDC2626)
val EditorialDangerTextLight = Color(0xFFB91C1C)
val EditorialDangerSoftLight = Color(0xFFFEF2F2)
val EditorialDangerSoftDark = Color(0xFF2D1619)

val EditorialStarLight = Color(0xFFD97706)

@Immutable
data class ClipMemoColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceOverlay: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textPlaceholder: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryText: Color,
    val primarySoft: Color,
    val primaryBorder: Color,
    val accent: Color,
    val accentText: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val success: Color,
    val successText: Color,
    val successSoft: Color,
    val successBorder: Color,
    val warningText: Color,
    val warningSoft: Color,
    val warningBorder: Color,
    val danger: Color,
    val dangerText: Color,
    val dangerSoft: Color,
    val star: Color,
    val scrim: Color
)

val LightClipMemoColors = ClipMemoColors(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    surfaceOverlay = LightSurface.copy(alpha = 0.95f),
    border = LightBorder,
    borderStrong = LightBorderStrong,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    textPlaceholder = LightTextPlaceholder,
    primary = EditorialIndigo,
    onPrimary = Color.White,
    primaryText = EditorialIndigoDark,
    primarySoft = EditorialIndigoSoftLight,
    primaryBorder = Color(0xFFC7D2FE),
    accent = EditorialTealLight,
    accentText = EditorialTealLight,
    accentSoft = EditorialTealSoftLight,
    accentBorder = Color(0xFF99F6E4),
    success = EditorialSuccessLight,
    successText = EditorialSuccessTextLight,
    successSoft = EditorialSuccessSoftLight,
    successBorder = Color(0xFFA7F3D0),
    warningText = EditorialWarningTextLight,
    warningSoft = EditorialWarningSoftLight,
    warningBorder = Color(0xFFFDE68A),
    danger = EditorialDangerLight,
    dangerText = EditorialDangerTextLight,
    dangerSoft = EditorialDangerSoftLight,
    star = EditorialStarLight,
    scrim = Color(0xFF0F172A).copy(alpha = 0.55f)
)

val DarkClipMemoColors = ClipMemoColors(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    surfaceOverlay = DarkSurface.copy(alpha = 0.94f),
    border = Color(0xFF252A3A),
    borderStrong = Color(0xFF384057),
    textPrimary = TextPrimary,
    textSecondary = Color(0xFFCBD5E1),
    textTertiary = Color(0xFF94A3B8),
    textPlaceholder = Color(0xFF64748B),
    primary = EditorialIndigo,
    onPrimary = Color.White,
    primaryText = EditorialIndigoLight,
    primarySoft = EditorialIndigoSoftDark,
    primaryBorder = EditorialIndigo.copy(alpha = 0.55f),
    accent = EditorialTealDark,
    accentText = EditorialTealDark,
    accentSoft = EditorialTealSoftDark,
    accentBorder = EditorialTealDark.copy(alpha = 0.45f),
    success = EmeraldSuccess,
    successText = EmeraldLight,
    successSoft = EditorialSuccessSoftDark,
    successBorder = EmeraldSuccess.copy(alpha = 0.45f),
    warningText = GoldStar,
    warningSoft = EditorialWarningSoftDark,
    warningBorder = RecipeColor.copy(alpha = 0.45f),
    danger = ErrorRed,
    dangerText = ErrorRedLight,
    dangerSoft = EditorialDangerSoftDark,
    star = GoldStar,
    scrim = Color.Black.copy(alpha = 0.72f)
)

val LocalClipMemoColors = staticCompositionLocalOf { LightClipMemoColors }
