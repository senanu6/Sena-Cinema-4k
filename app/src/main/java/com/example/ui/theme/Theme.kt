package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SenaDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = TextOnCyan,
    primaryContainer = ElectricCyanGlow,
    onPrimaryContainer = ElectricCyan,
    secondary = LuminousAmber,
    onSecondary = TextOnAmber,
    secondaryContainer = AmberDim,
    onSecondaryContainer = LuminousAmber,
    tertiary = SignalEmerald,
    onTertiary = TextOnCyan,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = ObsidianCardHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderSubtle,
    error = LiveCrimson,
    onError = TextPrimary,
)

val SenaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SenaStreamTheme(
    content: @Composable () -> Unit,
) {
    // TV cinema interfaces always use the dark obsidian color system
    MaterialTheme(
        colorScheme = SenaDarkColorScheme,
        typography = SenaTypography,
        shapes = SenaShapes,
        content = content,
    )
}
