package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NavTab
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CosmicNavBarBg
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.TextSecondary

@Composable
fun BubbleBottomBar(
    currentTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    islandLiveActive: Boolean = false,
    bubblesActiveCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    val accent = LocalStudioAccent.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CosmicNavBarBg)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accent.primary.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.18f),
                            accent.glow.copy(alpha = 0.25f),
                            Color.Transparent,
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val iconColor by animateColorAsState(
                    targetValue = if (selected) Color.White else TextSecondary,
                    label = "navIconColor",
                )
                val pillScale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.78f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                    label = "navPillScale",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nav_tab_${tab.name.lowercase()}")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            },
                        )
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 28.dp)
                                .graphicsLayer {
                                    scaleX = pillScale
                                    scaleY = pillScale
                                }
                                .then(
                                    if (selected) {
                                        Modifier
                                            .drawBehind {
                                                drawRoundRect(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            accent.glow.copy(alpha = 0.45f),
                                                            Color.Transparent,
                                                        )
                                                    ),
                                                    cornerRadius = CornerRadius(12.dp.toPx()),
                                                )
                                            }
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        accent.primary.copy(alpha = 0.72f),
                                                        accent.secondary.copy(alpha = 0.62f),
                                                    )
                                                )
                                            )
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = 0.25f),
                                                RoundedCornerShape(10.dp),
                                            )
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (tab == NavTab.ISLAND) {
                                IslandNavIcon(color = iconColor, filled = selected)
                            } else {
                                val vector = when (tab) {
                                    NavTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                    NavTab.BUBBLE -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
                                    NavTab.WORKSPACE -> if (selected) Icons.Rounded.Layers else Icons.Outlined.Layers
                                    NavTab.STUDIO -> if (selected) Icons.Rounded.Palette else Icons.Outlined.Palette
                                    NavTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                                    NavTab.ISLAND -> Icons.Rounded.Home
                                }
                                Icon(
                                    imageVector = vector,
                                    contentDescription = tab.label,
                                    tint = iconColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        val showLiveDot = !selected && (
                            (tab == NavTab.ISLAND && islandLiveActive) ||
                                (tab == NavTab.BUBBLE && bubblesActiveCount > 0)
                            )
                        if (showLiveDot) {
                            Box(
                                modifier = Modifier
                                    .offset(x = (-3).dp, y = 2.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (tab == NavTab.ISLAND) AccentCyan else AccentMint)
                            )
                        }
                    }

                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = iconColor,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }
    }
}

@Composable
private fun IslandNavIcon(
    color: Color,
    filled: Boolean,
) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val pillW = size.width * 0.90f
        val pillH = size.height * 0.46f
        val left = (size.width - pillW) / 2f
        val top = (size.height - pillH) / 2f
        if (filled) {
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f),
            )
            drawCircle(
                color = Color(0xFF282064),
                radius = pillH * 0.24f,
                center = Offset(left + pillW * 0.30f, size.height / 2f),
            )
        } else {
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f),
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawCircle(
                color = color,
                radius = pillH * 0.20f,
                center = Offset(left + pillW * 0.30f, size.height / 2f),
            )
        }
    }
}
