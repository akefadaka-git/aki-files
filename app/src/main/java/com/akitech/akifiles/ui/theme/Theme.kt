package com.akitech.akifiles.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NeonDarkColors = darkColorScheme(
    primary = AkiCyan,
    onPrimary = Color(0xFF001418),
    primaryContainer = Color(0xFF12333D),
    onPrimaryContainer = Color(0xFFBDFBFF),
    secondary = AkiBlueLight,
    onSecondary = Color(0xFF071126),
    secondaryContainer = Color(0xFF18294B),
    onSecondaryContainer = Color(0xFFDCE7FF),
    tertiary = AkiViolet,
    onTertiary = Color(0xFF1B0A2B),
    tertiaryContainer = Color(0xFF35204E),
    onTertiaryContainer = Color(0xFFF0DEFF),
    background = AkiCanvasDark,
    onBackground = AkiTextDark,
    surface = AkiSurfaceDark,
    onSurface = AkiTextDark,
    surfaceVariant = AkiSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFA8BED2),
    outline = Color(0xFF31536A),
    outlineVariant = Color(0xFF1D3549),
    error = Color(0xFFFF6B86),
    onError = Color(0xFF2A0010),
    errorContainer = Color(0xFF4B1526),
    onErrorContainer = Color(0xFFFFD9E0),
    inverseSurface = Color(0xFFD9F6FA),
    inverseOnSurface = Color(0xFF0A1820),
    inversePrimary = Color(0xFF006A73),
    scrim = Color(0xCC00030A)
)

@Composable
fun AkiFilesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeonDarkColors,
        content = content
    )
}
