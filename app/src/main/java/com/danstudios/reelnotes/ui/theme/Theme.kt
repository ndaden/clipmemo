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
            return entries.firstOrNull { it.storageKey.equals(value, ignoreCase = true) } ?: DARK
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = BistroAmberLight,
    onPrimary = Color.White,
    primaryContainer = BistroAmberSoftLight,
    onPrimaryContainer = BistroAmberTextLight,
    secondary = BistroHerbLight,
    onSecondary = Color.White,
    secondaryContainer = BistroHerbSoftLight,
    onSecondaryContainer = BistroHerbLight,
    tertiary = EditorialSuccessLight,
    onTertiary = Color.White,
    tertiaryContainer = EditorialSuccessSoftLight,
    onTertiaryContainer = EditorialSuccessTextLight,
    background = BistroLightBackground,
    onBackground = BistroLightTextPrimary,
    surface = BistroLightSurface,
    onSurface = BistroLightTextPrimary,
    surfaceVariant = BistroLightSurfaceElevated,
    onSurfaceVariant = BistroLightTextSecondary,
    outline = BistroLightBorder,
    outlineVariant = BistroLightBorderStrong,
    error = EditorialDangerLight,
    onError = Color.White,
    errorContainer = EditorialDangerSoftLight,
    onErrorContainer = EditorialDangerTextLight
)

private val DarkColorScheme = darkColorScheme(
    primary = BistroAmber,
    onPrimary = BistroOnAmber,
    primaryContainer = BistroAmberSoftDark,
    onPrimaryContainer = BistroAmberTextDark,
    secondary = BistroHerbDark,
    onSecondary = BistroDarkBackground,
    secondaryContainer = BistroHerbSoftDark,
    onSecondaryContainer = BistroHerbTextDark,
    tertiary = EmeraldSuccess,
    onTertiary = BistroDarkBackground,
    tertiaryContainer = EditorialSuccessSoftDark,
    onTertiaryContainer = EmeraldLight,
    background = BistroDarkBackground,
    onBackground = BistroDarkTextPrimary,
    surface = BistroDarkSurface,
    onSurface = BistroDarkTextPrimary,
    surfaceVariant = BistroDarkSurfaceElevated,
    onSurfaceVariant = BistroDarkTextSecondary,
    outline = BistroDarkBorder,
    outlineVariant = BistroDarkBorderStrong,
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
