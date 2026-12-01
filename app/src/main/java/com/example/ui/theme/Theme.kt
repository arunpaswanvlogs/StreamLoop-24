package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val GameLoopDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepViolet,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricBlue,
    onSecondary = ObsidianBlack,
    secondaryContainer = CobaltAccent,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldReady,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = MidnightCanvas,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = MidnightCanvas,
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = ElevatedCardSurface,
    outline = BorderGlow,
    outlineVariant = BorderGlow,
    error = LiveCrimson,
    onError = TextPrimary,
    errorContainer = LiveCrimsonMuted,
    onErrorContainer = TextPrimary
)

private val GameLoopShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GameLoopLiveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GameLoopDarkColorScheme,
        typography = GameLoopTypography,
        shapes = GameLoopShapes,
        content = content
    )
}
