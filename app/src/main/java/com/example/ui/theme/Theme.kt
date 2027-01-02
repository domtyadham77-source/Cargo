package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val EmberCoalColorScheme = darkColorScheme(
    primary = VibrantOrange,
    onPrimary = PureWhite,
    primaryContainer = EmberOrangeContainer,
    onPrimaryContainer = EmberOrangeGlow,
    secondary = ElectricBlue,
    onSecondary = PureWhite,
    secondaryContainer = AzureBlueContainer,
    onSecondaryContainer = AzureBlueGlow,
    tertiary = SuccessEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = SignalGreenContainer,
    onTertiaryContainer = SuccessEmerald,
    background = CharcoalBlack,
    onBackground = PureWhite,
    surface = CoalSurface,
    onSurface = PureWhite,
    surfaceVariant = CoalCard,
    onSurfaceVariant = CoolGray,
    surfaceContainerLowest = CharcoalBlack,
    surfaceContainerLow = CoalSurface,
    surfaceContainer = CoalCard,
    surfaceContainerHigh = CoalElevated,
    surfaceContainerHighest = Color(0xFF33333D),
    outline = CoalBorder,
    outlineVariant = Color(0x14FFFFFF),
    error = SignalRed,
    onError = PureWhite,
    errorContainer = SignalRedContainer,
    onErrorContainer = SignalRed
)

val EmberShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CargoTheme(content: @Composable () -> Unit) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    MaterialTheme(
        colorScheme = EmberCoalColorScheme,
        typography = cargoTypography(isRtl = isRtl),
        shapes = EmberShapes,
        content = content
    )
}
