package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CosmicSurfaceGlass
import com.example.ui.theme.CosmicSurfaceGlassLight
import com.example.ui.theme.GlassBorderBottom
import com.example.ui.theme.GlassBorderTop
import com.example.ui.theme.LocalHighContrastGlass
import com.example.ui.theme.LocalStudioAccent

@Composable
fun BubbleGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = LocalStudioAccent.current
    val highContrast = LocalHighContrastGlass.current
    val haptic = LocalHapticFeedback.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.972f else 1f,
        animationSpec = spring(stiffness = 520f, dampingRatio = 0.68f),
        label = "cardPressScale",
    )

    val backgroundBrush = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                accent.primary.copy(alpha = 0.94f),
                accent.secondary.copy(alpha = 0.88f),
                Color(0xFF28245E).copy(alpha = 0.96f),
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                CosmicSurfaceGlassLight.copy(alpha = 0.74f),
                CosmicSurfaceGlass.copy(alpha = 0.68f),
            )
        )
    }

    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (highContrast) 0.72f else 0.45f),
                accent.glow.copy(alpha = if (highContrast) 0.56f else 0.36f),
                Color.White.copy(alpha = if (highContrast) 0.32f else 0.14f),
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                if (highContrast) Color.White.copy(alpha = 0.42f) else GlassBorderTop,
                if (highContrast) Color.White.copy(alpha = 0.18f) else GlassBorderBottom,
            )
        )
    }

    val baseModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawBehind {
            if (highlighted) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.glow.copy(alpha = 0.34f),
                            Color.Transparent,
                        )
                    ),
                    cornerRadius = CornerRadius(cornerRadius.toPx()),
                )
            }
        }
        .clip(shape)
        .background(backgroundBrush, shape)
        .drawBehind {
            // Subtle top specular bevel reflection for authentic glass depth
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (highlighted) 0.16f else 0.08f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.38f,
                ),
            )
            if (highlighted) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.15f),
                        radius = size.width * 0.55f,
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.15f),
                    radius = size.width * 0.55f,
                )
            }
        }
        .border(width = if (highContrast) 1.4.dp else 1.dp, brush = borderBrush, shape = shape)
        .then(
            if (onClick != null) {
                Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        },
                    )
            } else Modifier
        )
        .padding(contentPadding)

    Box(modifier = baseModifier, content = content)
}
