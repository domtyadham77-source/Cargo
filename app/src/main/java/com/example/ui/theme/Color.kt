package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Cargo Design System — Charcoal Black (#121214), Surface Dark (#1E1E24),
// Vibrant Orange (#FF6B00), Electric Blue (#2563EB), Pure White (#FFFFFF)
val CharcoalBlack = Color(0xFF121214)
val PureWhite = Color(0xFFFFFFFF)
val VibrantOrange = Color(0xFFFF6B00)
val ElectricBlue = Color(0xFF2563EB)
val CoolGray = Color(0xFF9CA3AF)
val SuccessEmerald = Color(0xFF10B981)

// Semantic aliases preserved for zero breaking changes across existing screens
val Graphite = CharcoalBlack
val Bone = PureWhite
val IgnitionOrange = VibrantOrange

val CoalVoid = CharcoalBlack
val CoalSurface = Color(0xFF1E1E24)
val CoalCard = Color(0xFF1E1E24)
val CoalElevated = Color(0xFF2A2A32)
val CoalBorder = Color(0x14FFFFFF) // rgba(255, 255, 255, 0.08)

val EmberOrange = VibrantOrange
val EmberOrangePressed = Color(0xFFE05E00)
val EmberOrangeGlow = Color(0xFFFF8A33)
val EmberOrangeContainer = Color(0xFF331908)

// Electric Blue accent family (Accept buttons, route polyline, destination pin, secondary accents)
val AzureBlue = ElectricBlue
val AzureBluePressed = Color(0xFF1D4ED8)
val AzureBlueGlow = Color(0xFF60A5FA)
val AzureBlueContainer = Color(0xFF12203E)

val TextPrimary = PureWhite
val TextSecondary = CoolGray
val TextTertiary = Color(0xFF6B7280)

val SignalGreen = SuccessEmerald
val SignalGreenContainer = Color(0xFF0D2B22)
val SignalAmber = Color(0xFFF59E0B)
val SignalAmberContainer = Color(0xFF332106)
val SignalRed = Color(0xFFEF4444)
val SignalRedContainer = Color(0xFF331414)

// Dark-mode map canvas tones matching #121214 with subtle blue road accents
val MapGround = Color(0xFF121214)
val MapPark = Color(0xFF15201C)
val MapWater = Color(0xFF111C2E)
val MapBlock = Color(0xFF1A1A20)
val MapRoadMinor = Color(0xFF232631)
val MapRoadMajor = Color(0xFF293245)
val MapRoadHighway = Color(0xFF2563EB)
