package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Cosmic Dark Palette matching the Bubble Pro design
val CosmicBgDeep = Color(0xFF070A14)
val CosmicBgMid = Color(0xFF0C1022)
val CosmicSurfaceGlass = Color(0xFF151B33)
val CosmicSurfaceGlassLight = Color(0xFF1D2442)
val CosmicSurfaceIsland = Color(0xFF05070E)
val CosmicNavBarBg = Color(0xEB0A0D1A)

// Text Hierarchy
val TextPrimary = Color(0xFFF8FAFF)
val TextSecondary = Color(0xFF9AA3C7)
val TextMuted = Color(0xFF6B7399)

// Brand & Accent Gradients
val AccentViolet = Color(0xFF7B6BFF)
val AccentIndigo = Color(0xFF5A52E8)
val AccentBlue = Color(0xFF4C8DFF)
val AccentCyan = Color(0xFF4FE3F5)
val AccentMint = Color(0xFF34D399)
val AccentAmber = Color(0xFFFBBF24)
val AccentOrange = Color(0xFFF97316)
val AccentRose = Color(0xFFF43F5E)

// Glass Borders
val GlassBorderTop = Color(0x38FFFFFF)
val GlassBorderBottom = Color(0x0DFFFFFF)

// Studio Theme Swatch Presets
data class StudioThemeOption(
    val id: Int,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color,
)

val StudioThemeOptions = listOf(
    StudioThemeOption(
        id = 0,
        name = "Cosmic Violet",
        primary = Color(0xFF7B6BFF),
        secondary = Color(0xFF4F46E5),
        glow = Color(0xFF8B5CF6),
    ),
    StudioThemeOption(
        id = 1,
        name = "Nebula Blue",
        primary = Color(0xFF60A5FA),
        secondary = Color(0xFF3B82F6),
        glow = Color(0xFF38BDF8),
    ),
    StudioThemeOption(
        id = 2,
        name = "Aurora Mint",
        primary = Color(0xFF5EEAD4),
        secondary = Color(0xFF10B981),
        glow = Color(0xFF34D399),
    ),
    StudioThemeOption(
        id = 3,
        name = "Frost Ice",
        primary = Color(0xFFC7D2FE),
        secondary = Color(0xFF818CF8),
        glow = Color(0xFF93C5FD),
    ),
)

fun customStudioThemeFromHue(hue: Float): StudioThemeOption {
    val primary = Color.hsl(hue = hue, saturation = 0.85f, lightness = 0.68f)
    val secondary = Color.hsl(hue = (hue + 24f) % 360f, saturation = 0.80f, lightness = 0.54f)
    val glow = Color.hsl(hue = (hue + 340f) % 360f, saturation = 0.90f, lightness = 0.72f)
    return StudioThemeOption(
        id = -1,
        name = "Custom Aura",
        primary = primary,
        secondary = secondary,
        glow = glow,
    )
}
