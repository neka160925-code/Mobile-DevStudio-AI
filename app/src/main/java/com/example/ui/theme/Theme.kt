package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorBorderHighlight = androidx.compose.ui.graphics.Color(0xFF213040)
private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF1C2937)

private val CyberPitchColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = CyberPitchBackground,
    primaryContainer = NeonGreenContainer,
    onPrimaryContainer = NeonGreen,
    secondary = CyberCyan,
    onSecondary = CyberPitchBackground,
    secondaryContainer = CyberCyanContainer,
    onSecondaryContainer = CyberCyan,
    tertiary = CyberAmber,
    onTertiary = CyberPitchBackground,
    tertiaryContainer = CyberAmberContainer,
    onTertiaryContainer = CyberAmber,
    background = CyberPitchBackground,
    onBackground = CyberTextPrimary,
    surface = CyberPitchSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberPitchSurfaceHigh,
    onSurfaceVariant = CyberTextSecondary,
    surfaceContainerLowest = CyberPitchBackground,
    surfaceContainerLow = CyberPitchSurfaceLow,
    surfaceContainer = CyberPitchSurface,
    surfaceContainerHigh = CyberPitchSurfaceHigh,
    surfaceContainerHighest = ColorBorderHighlight,
    outline = CyberPitchBorder,
    outlineVariant = ColorOutlineSubtle,
    error = CyberError,
    onError = CyberPitchBackground,
    errorContainer = CyberErrorContainer,
    onErrorContainer = CyberError
)

val CyberPitchShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DevStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberPitchColorScheme,
        typography = Typography,
        shapes = CyberPitchShapes,
        content = content
    )
}
