package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Light palette — Crisp Daylight Slate
val WbBluePrimary = Color(0xFF1D4ED8)
val WbBlueOnPrimary = Color(0xFFFFFFFF)
val WbBluePrimaryContainer = Color(0xFFDBEAFE)
val WbBlueOnPrimaryContainer = Color(0xFF0F2666)

val WbCyanSecondary = Color(0xFF2563EB)
val WbCyanOnSecondary = Color(0xFFFFFFFF)
val WbCyanSecondaryContainer = Color(0xFFE0E7FF)
val WbCyanOnSecondaryContainer = Color(0xFF1E1B4B)

val WbVioletTertiary = Color(0xFF7C3AED)
val WbVioletOnTertiary = Color(0xFFFFFFFF)
val WbVioletTertiaryContainer = Color(0xFFEDE9FE)
val WbVioletOnTertiaryContainer = Color(0xFF2E1065)

val WbLightBackground = Color(0xFFF4F7FC)
val WbLightSurface = Color(0xFFFFFFFF)
val WbLightSurfaceLow = Color(0xFFEEF2F9)
val WbLightSurfaceContainer = Color(0xFFE6ECF6)
val WbLightSurfaceHigh = Color(0xFFDCE4F2)
val WbLightSurfaceHighest = Color(0xFFD0DBED)
val WbLightSurfaceVariant = Color(0xFFE9EFF8)
val WbLightOnSurface = Color(0xFF0F172A)
val WbLightOnSurfaceVariant = Color(0xFF52607A)
val WbLightOutline = Color(0xFFBECADF)
val WbLightOutlineVariant = Color(0xFFDCE4F0)

// Dark palette — Midnight Sapphire Glass (Matches WBrowser Reference UI)
val WbBluePrimaryDark = Color(0xFF3B82F6)
val WbBlueOnPrimaryDark = Color(0xFFFFFFFF)
val WbBluePrimaryContainerDark = Color(0xFF1C2B4B)
val WbBlueOnPrimaryContainerDark = Color(0xFFEAF2FF)

val WbCyanSecondaryDark = Color(0xFF60A5FA)
val WbCyanOnSecondaryDark = Color(0xFF08142B)
val WbCyanSecondaryContainerDark = Color(0xFF17233D)
val WbCyanOnSecondaryContainerDark = Color(0xFFDBEAFE)

val WbVioletTertiaryDark = Color(0xFF8B5CF6)
val WbVioletOnTertiaryDark = Color(0xFFFFFFFF)
val WbVioletTertiaryContainerDark = Color(0xFF241C42)
val WbVioletOnTertiaryContainerDark = Color(0xFFEDE9FE)

val WbDarkBackground = Color(0xFF0A0E19)
val WbDarkSurfaceLowest = Color(0xFF070A12)
val WbDarkSurface = Color(0xFF101624)
val WbDarkSurfaceLow = Color(0xFF141C2E)
val WbDarkSurfaceContainer = Color(0xFF182135)
val WbDarkSurfaceHigh = Color(0xFF1E2942)
val WbDarkSurfaceHighest = Color(0xFF263350)
val WbDarkSurfaceVariant = Color(0xFF161E31)
val WbDarkOnSurface = Color(0xFFF3F6FC)
val WbDarkOnSurfaceVariant = Color(0xFF93A3C0)
val WbDarkOutline = Color(0xFF334366)
val WbDarkOutlineVariant = Color(0xFF232E47)

// Semantic browser & badge tokens
val WbIncognitoSurface = Color(0xFF100E1B)
val WbIncognitoBar = Color(0xFF1A162B)
val WbIncognitoAccent = Color(0xFFC4B5FD)
val WbSuccess = Color(0xFF22C55E)
val WbWarning = Color(0xFFF59E0B)
val WbDanger = Color(0xFFEF4444)

// Signature gradients for hero CTA, AI pill & glass cards
val WbHeroGradientColors = listOf(
    Color(0xFF38BDF8),
    Color(0xFF3B82F6),
    Color(0xFF7C3AED)
)
val WbHeroGradientBrush: Brush
    get() = Brush.horizontalGradient(WbHeroGradientColors)

val WbAiBadgeGradientBrush: Brush
    get() = Brush.horizontalGradient(listOf(Color(0xFF4F46E5), Color(0xFF2563EB)))

// Curated editorial tab/group/container colors
val TabAccentColors = listOf(
    Color(0xFF3B82F6), // Electric Cobalt
    Color(0xFF06B6D4), // Cyan Pulse
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber Gold
    Color(0xFFEF4444), // Crimson
    Color(0xFF8B5CF6), // Royal Violet
    Color(0xFFEC4899), // Rose Magenta
    Color(0xFF64748B)  // Slate
)

val TabAccentHexes = listOf(
    0xFF3B82F6L,
    0xFF06B6D4L,
    0xFF10B981L,
    0xFFF59E0BL,
    0xFFEF4444L,
    0xFF8B5CF6L,
    0xFFEC4899L,
    0xFF64748BL
)
