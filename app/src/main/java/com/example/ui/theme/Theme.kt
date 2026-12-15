package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun buildDarkColorScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = CallixTextPrimary,
    primaryContainer = accent.copy(alpha = 0.16f),
    onPrimaryContainer = accent,
    secondary = CyanGlow,
    onSecondary = CallixBlack,
    secondaryContainer = CallixCardElevated,
    onSecondaryContainer = CallixTextPrimary,
    tertiary = CallixPurple,
    onTertiary = CallixTextPrimary,
    background = CallixBlack,
    onBackground = CallixTextPrimary,
    surface = CallixBlack,
    onSurface = CallixTextPrimary,
    surfaceVariant = CallixCard,
    onSurfaceVariant = CallixTextSecondary,
    surfaceContainerLowest = CallixBlack,
    surfaceContainerLow = CallixSurface,
    surfaceContainer = CallixCard,
    surfaceContainerHigh = CallixCardElevated,
    surfaceContainerHighest = ColorTokens.HighestSurface,
    outline = CallixSeparator,
    outlineVariant = CallixSeparator,
    error = CallixRed,
    onError = CallixTextPrimary,
    errorContainer = CallixRedSoft,
    onErrorContainer = CallixRed,
)

private object ColorTokens {
    val HighestSurface = Color(0xFF303034)
}

val CallixShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private fun scaleTypography(base: Typography, scale: Float): Typography {
    if (scale == 1f) return base
    return Typography(
        displayLarge = base.displayLarge.copy(fontSize = base.displayLarge.fontSize * scale),
        headlineLarge = base.headlineLarge.copy(fontSize = base.headlineLarge.fontSize * scale),
        headlineMedium = base.headlineMedium.copy(fontSize = base.headlineMedium.fontSize * scale),
        titleLarge = base.titleLarge.copy(fontSize = base.titleLarge.fontSize * scale),
        titleMedium = base.titleMedium.copy(fontSize = base.titleMedium.fontSize * scale),
        bodyLarge = base.bodyLarge.copy(fontSize = base.bodyLarge.fontSize * scale),
        bodyMedium = base.bodyMedium.copy(fontSize = base.bodyMedium.fontSize * scale),
        labelLarge = base.labelLarge.copy(fontSize = base.labelLarge.fontSize * scale),
        labelMedium = base.labelMedium.copy(fontSize = base.labelMedium.fontSize * scale),
        labelSmall = base.labelSmall.copy(fontSize = base.labelSmall.fontSize * scale),
    )
}

@Composable
fun CallixTheme(
    accentColorKey: String = "Electric Blue",
    fontSizeScale: String = "Default",
    content: @Composable () -> Unit,
) {
    val accent = remember(accentColorKey) {
        when (accentColorKey) {
            "Cyan Glow" -> CyanGlow
            "Royal Violet" -> CallixPurple
            "Emerald" -> CallixGreen
            else -> ElectricBlue
        }
    }
    val scale = remember(fontSizeScale) {
        when (fontSizeScale) {
            "Compact" -> 0.92f
            "Large" -> 1.12f
            else -> 1.0f
        }
    }
    val colors = remember(accent) { buildDarkColorScheme(accent) }
    val typography = remember(scale) { scaleTypography(CallixTypography, scale) }

    MaterialTheme(
        colorScheme = colors,
        typography = typography,
        shapes = CallixShapes,
        content = content,
    )
}
