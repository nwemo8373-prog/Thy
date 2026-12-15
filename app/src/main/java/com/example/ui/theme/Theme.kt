package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CallixDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = CallixTextPrimary,
    primaryContainer = ElectricBlueSoft,
    onPrimaryContainer = ElectricBlue,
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
    val HighestSurface = androidx.compose.ui.graphics.Color(0xFF303034)
}

val CallixShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CallixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CallixDarkColorScheme,
        typography = CallixTypography,
        shapes = CallixShapes,
        content = content,
    )
}
