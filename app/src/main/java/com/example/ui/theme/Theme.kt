package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VaultDarkColorScheme = darkColorScheme(
    primary = VaultEmerald,
    onPrimary = VaultObsidian,
    primaryContainer = VaultEmeraldContainer,
    onPrimaryContainer = VaultEmeraldBright,
    secondary = VaultAmber,
    onSecondary = VaultObsidian,
    secondaryContainer = VaultAmberContainer,
    onSecondaryContainer = VaultAmberBright,
    tertiary = VaultCyan,
    onTertiary = VaultObsidian,
    background = VaultMidnight,
    onBackground = VaultTextPrimary,
    surface = VaultSurfaceLow,
    onSurface = VaultTextPrimary,
    surfaceVariant = VaultSlateNavy,
    onSurfaceVariant = VaultTextSecondary,
    surfaceContainerLowest = VaultObsidian,
    surfaceContainerLow = VaultSurfaceLow,
    surfaceContainer = VaultSlateNavy,
    surfaceContainerHigh = VaultSlateHigh,
    outline = VaultBorderSubtle,
    outlineVariant = VaultBorderGlow,
    error = VaultRose,
    onError = Color.White,
    errorContainer = VaultRoseContainer,
    onErrorContainer = Color(0xFFFFB4C0)
)

val VaultShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun VaultModeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VaultDarkColorScheme,
        typography = VaultTypography,
        shapes = VaultShapes,
        content = content
    )
}
