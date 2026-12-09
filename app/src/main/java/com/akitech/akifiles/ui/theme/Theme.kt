package com.akitech.akifiles.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = AkiBlue,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    secondary = AkiInk,
    background = AkiCanvasLight,
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = AkiTextLight
)

private val DarkColors = darkColorScheme(
    primary = AkiBlueLight,
    onPrimary = AkiMidnight,
    secondary = AkiBlue,
    background = AkiCanvasDark,
    surface = AkiSurfaceDark,
    onSurface = AkiTextDark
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
