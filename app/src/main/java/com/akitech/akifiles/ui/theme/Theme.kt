package com.akitech.akifiles.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = AkiBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF17265B),
    secondary = AkiInk,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4EAF8),
    onSecondaryContainer = Color(0xFF18243D),
    tertiary = AkiViolet,
    onTertiary = Color.White,
    background = AkiCanvasLight,
    surface = Color.White,
    surfaceVariant = AkiSurfaceVariantLight,
    onSurface = AkiTextLight,
    onSurfaceVariant = Color(0xFF56627A),
    outline = Color(0xFFB8C2D9)
)

private val DarkColors = darkColorScheme(
    primary = AkiBlueLight,
    onPrimary = AkiMidnight,
    primaryContainer = Color(0xFF26376E),
    onPrimaryContainer = Color(0xFFE1E8FF),
    secondary = AkiCyan,
    onSecondary = AkiMidnight,
    secondaryContainer = Color(0xFF1B344B),
    onSecondaryContainer = Color(0xFFDCEEFF),
    tertiary = AkiViolet,
    onTertiary = AkiMidnight,
    background = AkiCanvasDark,
    surface = AkiSurfaceDark,
    surfaceVariant = AkiSurfaceVariantDark,
    onSurface = AkiTextDark,
    onSurfaceVariant = Color(0xFFB0BED5),
    outline = Color(0xFF435575)
)

@Composable
fun AkiFilesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
