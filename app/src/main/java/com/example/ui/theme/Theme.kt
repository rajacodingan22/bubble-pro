package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalStudioAccent = staticCompositionLocalOf { StudioThemeOptions.first() }
val LocalIconShape = staticCompositionLocalOf { "Squircle" }
val LocalHighContrastGlass = staticCompositionLocalOf { false }

private val BubbleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BubbleProTheme(
    accentOption: StudioThemeOption = StudioThemeOptions.first(),
    iconShape: String = "Squircle",
    highContrastGlass: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = accentOption.primary,
        onPrimary = Color.White,
        secondary = accentOption.secondary,
        onSecondary = Color.White,
        tertiary = AccentCyan,
        background = CosmicBgDeep,
        onBackground = TextPrimary,
        surface = CosmicSurfaceGlass,
        onSurface = TextPrimary,
        surfaceVariant = CosmicSurfaceGlassLight,
        onSurfaceVariant = TextSecondary,
        outline = GlassBorderTop,
    )

    CompositionLocalProvider(
        LocalStudioAccent provides accentOption,
        LocalIconShape provides iconShape,
        LocalHighContrastGlass provides highContrastGlass,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BubbleShapes,
            content = content,
        )
    }
}
