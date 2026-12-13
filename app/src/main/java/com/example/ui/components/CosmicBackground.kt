package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.CosmicBgDeep
import com.example.ui.theme.CosmicBgMid
import com.example.ui.theme.LocalStudioAccent
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun CosmicBackground(
    workspaceId: String = "daily",
    reducedMotion: Boolean = false,
    onDoubleTapBackground: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = LocalStudioAccent.current
    val animatedPrimary by animateColorAsState(
        targetValue = accent.primary,
        animationSpec = tween(550),
        label = "bgPrimaryGlow",
    )
    val animatedGlow by animateColorAsState(
        targetValue = accent.glow,
        animationSpec = tween(550),
        label = "bgSecondaryGlow",
    )
    val workspaceTint by animateColorAsState(
        targetValue = when (workspaceId) {
            "gaming" -> Color(0xFFC084FC)
            "study" -> Color(0xFF38BDF8)
            "work" -> Color(0xFFFBBF24)
            else -> AccentCyan
        },
        animationSpec = tween(650),
        label = "bgWorkspaceTint",
    )

    val starPhase = if (!reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "cosmicStars")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "starShimmer",
        )
        anim
    } else 0.8f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CosmicBgDeep, CosmicBgMid, CosmicBgDeep),
                )
            )
            .pointerInput(onDoubleTapBackground) {
                if (onDoubleTapBackground != null) {
                    detectTapGestures(
                        onDoubleTap = { onDoubleTapBackground() }
                    )
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right cosmic aura behind Bubbi / header
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.24f),
                        animatedGlow.copy(alpha = 0.09f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.width * 0.72f,
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.85f, size.height * 0.14f),
            )

            // Mid-left workspace-reactive nebula glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        workspaceTint.copy(alpha = 0.14f),
                        animatedPrimary.copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.48f),
                    radius = size.width * 0.65f,
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.12f, size.height * 0.48f),
            )

            // Bottom subtle violet horizon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedGlow.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.55f, size.height * 0.92f),
                    radius = size.width * 0.80f,
                ),
                radius = size.width * 0.80f,
                center = Offset(size.width * 0.55f, size.height * 0.92f),
            )

            // Subtle ambient starlight micro-particles for depth
            val stars = listOf(
                Triple(0.14f, 0.11f, 1.4f),
                Triple(0.32f, 0.22f, 1.0f),
                Triple(0.74f, 0.09f, 1.6f),
                Triple(0.89f, 0.30f, 1.2f),
                Triple(0.21f, 0.56f, 1.3f),
                Triple(0.64f, 0.44f, 1.0f),
                Triple(0.84f, 0.68f, 1.5f),
                Triple(0.16f, 0.82f, 1.1f),
                Triple(0.49f, 0.76f, 1.4f),
            )
            stars.forEachIndexed { idx, (fx, fy, radiusScale) ->
                val pulse = 0.22f + 0.48f * ((sin(starPhase + idx * 0.85f) + 1f) * 0.5f)
                val starColor = if (idx % 3 == 0) workspaceTint else Color.White
                drawCircle(
                    color = starColor.copy(alpha = pulse),
                    radius = radiusScale * density,
                    center = Offset(size.width * fx, size.height * fy),
                )
            }
        }
        content()
    }
}
