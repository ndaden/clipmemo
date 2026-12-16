package com.danstudios.reelnotes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(value: String?): ThemeMode {
            return entries.firstOrNull { it.storageKey.equals(value, ignoreCase = true) } ?: SYSTEM
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = EditorialIndigo,
    onPrimary = Color.White,
    primaryContainer = EditorialIndigoSoftLight,
    onPrimaryContainer = EditorialIndigoDark,
    secondary = EditorialTealLight,
    onSecondary = Color.White,
    secondaryContainer = EditorialTealSoftLight,
    onSecondaryContainer = EditorialTealLight,
    tertiary = EditorialSuccessLight,
    onTertiary = Color.White,
    tertiaryContainer = EditorialSuccessSoftLight,
    onTertiaryContainer = EditorialSuccessTextLight,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorderStrong,
    error = EditorialDangerLight,
    onError = Color.White,
    errorContainer = EditorialDangerSoftLight,
    onErrorContainer = EditorialDangerTextLight
)

private val DarkColorScheme = darkColorScheme(
    primary = EditorialIndigo,
    onPrimary = Color.White,
    primaryContainer = EditorialIndigoSoftDark,
    onPrimaryContainer = EditorialIndigoLight,
    secondary = EditorialTealDark,
    onSecondary = DarkBackground,
    secondaryContainer = EditorialTealSoftDark,
    onSecondaryContainer = EditorialTealDark,
    tertiary = EmeraldSuccess,
    onTertiary = DarkBackground,
    tertiaryContainer = EditorialSuccessSoftDark,
    onTertiaryContainer = EmeraldLight,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF252A3A),
    outlineVariant = Color(0xFF384057),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = EditorialDangerSoftDark,
    onErrorContainer = ErrorRedLight
)

object ClipMemoTheme {
    val colors: ClipMemoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalClipMemoColors.current
}

@Composable
fun ReelNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val clipMemoColors = if (darkTheme) DarkClipMemoColors else LightClipMemoColors
    val materialColorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalClipMemoColors provides clipMemoColors) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = Typography,
            content = content
        )
    }
}
