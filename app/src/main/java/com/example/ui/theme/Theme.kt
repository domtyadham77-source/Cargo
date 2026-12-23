package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EmberCoalColorScheme = darkColorScheme(
    primary = EmberOrange,
    onPrimary = Color.White,
    primaryContainer = EmberOrangeContainer,
    onPrimaryContainer = EmberOrangeGlow,
    secondary = SignalAmber,
    onSecondary = CoalVoid,
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmber,
    tertiary = SignalGreen,
    onTertiary = CoalVoid,
    tertiaryContainer = SignalGreenContainer,
    onTertiaryContainer = SignalGreen,
    background = CoalVoid,
    onBackground = TextPrimary,
    surface = CoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CoalCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CoalVoid,
    surfaceContainerLow = CoalSurface,
    surfaceContainer = CoalCard,
    surfaceContainerHigh = CoalElevated,
    surfaceContainerHighest = CoalBorder,
    outline = CoalBorder,
    outlineVariant = Color(0xFF1E222A),
    error = SignalRed,
    onError = Color.White,
    errorContainer = SignalRedContainer,
    onErrorContainer = SignalRed
)

val EmberShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EmberGoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EmberCoalColorScheme,
        typography = EmberTypography,
        shapes = EmberShapes,
        content = content
    )
}
