package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.model.AppKind
import com.example.model.DockShortcutItem
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentViolet
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AppShortcutTile(
    app: AppKind,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    cornerRadius: Dp = 15.dp,
    onClick: (() -> Unit)? = null,
) {
    val iconShapeName = com.example.ui.theme.LocalIconShape.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 560f),
        label = "appTileScale",
    )
    val shape = when (iconShapeName) {
        "Cosmic Circle" -> CircleShape
        "Rounded Box" -> RoundedCornerShape(cornerRadius * 0.55f)
        else -> RoundedCornerShape(cornerRadius)
    }
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .testTag("app_tile_${app.name.lowercase()}")
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            },
                        )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (app) {
            AppKind.YOUTUBE -> YouTubeGlyph(Modifier.fillMaxSize())
            AppKind.CHROME -> ChromeGlyph(Modifier.fillMaxSize())
            AppKind.DISCORD -> DiscordGlyph(Modifier.fillMaxSize())
            AppKind.SPOTIFY -> SpotifyGlyph(Modifier.fillMaxSize())
            AppKind.NOTES -> GenericAppGlyph(Color(0xFFF59E0B), Color(0xFFD97706), Icons.Rounded.EditNote)
            AppKind.MAPS -> GenericAppGlyph(Color(0xFF10B981), Color(0xFF059669), Icons.Rounded.Map)
            AppKind.TELEGRAM -> GenericAppGlyph(Color(0xFF38BDF8), Color(0xFF0284C7), Icons.Rounded.Send)
            AppKind.CALCULATOR -> GenericAppGlyph(Color(0xFF8B5CF6), Color(0xFF6D28D9), Icons.Rounded.Calculate)
        }
        // Subtle diagonal glass highlight sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(90f, 90f),
                    )
                )
        )
    }
}

@Composable
fun DockShortcutBadge(
    shortcut: DockShortcutItem,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 13.dp,
    onClick: (() -> Unit)? = null,
) {
    if (shortcut.appKind != null) {
        AppShortcutTile(
            app = shortcut.appKind,
            modifier = modifier,
            size = size,
            cornerRadius = cornerRadius,
            onClick = onClick,
        )
    } else {
        PackageAppIconBadge(
            packageName = shortcut.packageName.orEmpty(),
            label = shortcut.label,
            modifier = modifier,
            size = size,
            cornerRadius = cornerRadius,
            onClick = onClick,
        )
    }
}

@Composable
fun PackageAppIconBadge(
    packageName: String,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 13.dp,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val iconShapeName = com.example.ui.theme.LocalIconShape.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 560f),
        label = "pkgTileScale",
    )
    val shape = when (iconShapeName) {
        "Cosmic Circle" -> CircleShape
        "Rounded Box" -> RoundedCornerShape(cornerRadius * 0.55f)
        else -> RoundedCornerShape(cornerRadius)
    }
    val bitmap: ImageBitmap? = androidx.compose.runtime.remember(packageName) {
        if (packageName.isBlank()) null
        else runCatching {
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(width = 128, height = 128)
                .asImageBitmap()
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF28325C), Color(0xFF151C36))
                )
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.24f), shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .testTag("dock_pkg_${packageName.ifBlank { label }}")
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            },
                        )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                text = label.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = AccentCyan,
            )
        }
    }
}

@Composable
private fun GenericAppGlyph(
    topColor: Color,
    bottomColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(topColor, bottomColor))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun YouTubeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFF1F1F), Color(0xFFD90429)),
            )
        )
        // White rounded play screen pill inside or classic crisp white play triangle
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val triW = size.width * 0.30f
        val triH = size.height * 0.34f
        val path = Path().apply {
            moveTo(cx - triW * 0.35f, cy - triH * 0.5f)
            lineTo(cx + triW * 0.65f, cy)
            lineTo(cx - triW * 0.35f, cy + triH * 0.5f)
            close()
        }
        drawPath(path, Color.White)
    }
}

@Composable
private fun ChromeGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1F2745), Color(0xFF13182E)),
            )
        )
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.38f

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 210f,
            sweepAngle = 120f,
            useCenter = true,
            topLeft = Offset(center.x - outerR, center.y - outerR),
            size = Size(outerR * 2f, outerR * 2f),
        )
        // Yellow right arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 330f,
            sweepAngle = 120f,
            useCenter = true,
            topLeft = Offset(center.x - outerR, center.y - outerR),
            size = Size(outerR * 2f, outerR * 2f),
        )
        // Green bottom-left arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 90f,
            sweepAngle = 120f,
            useCenter = true,
            topLeft = Offset(center.x - outerR, center.y - outerR),
            size = Size(outerR * 2f, outerR * 2f),
        )
        // White ring
        drawCircle(color = Color.White, radius = outerR * 0.44f, center = center)
        // Blue center core
        drawCircle(color = Color(0xFF4285F4), radius = outerR * 0.34f, center = center)
    }
}

@Composable
private fun DiscordGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF6A74FF), Color(0xFF4F59E8)),
            )
        )
        val w = size.width
        val h = size.height
        val bodyPath = Path().apply {
            moveTo(w * 0.27f, h * 0.32f)
            quadraticTo(w * 0.50f, h * 0.26f, w * 0.73f, h * 0.32f)
            quadraticTo(w * 0.82f, h * 0.48f, w * 0.79f, h * 0.67f)
            quadraticTo(w * 0.70f, h * 0.74f, w * 0.61f, h * 0.72f)
            lineTo(w * 0.57f, h * 0.66f)
            quadraticTo(w * 0.50f, h * 0.68f, w * 0.43f, h * 0.66f)
            lineTo(w * 0.39f, h * 0.72f)
            quadraticTo(w * 0.30f, h * 0.74f, w * 0.21f, h * 0.67f)
            quadraticTo(w * 0.18f, h * 0.48f, w * 0.27f, h * 0.32f)
            close()
        }
        drawPath(bodyPath, Color.White)
        // Two expressive eyes inside Discord glyph
        drawCircle(
            color = Color(0xFF5865F2),
            radius = w * 0.068f,
            center = Offset(w * 0.39f, h * 0.50f),
        )
        drawCircle(
            color = Color(0xFF5865F2),
            radius = w * 0.068f,
            center = Offset(w * 0.61f, h * 0.50f),
        )
    }
}

@Composable
private fun SpotifyGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF142428), Color(0xFF0C141A)),
            )
        )
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.37f
        drawCircle(color = Color(0xFF1ED760), radius = r, center = center)

        // Three curved sound arcs
        for (i in 0..2) {
            val yOffset = (i - 1) * r * 0.29f
            val halfW = r * (0.58f - i * 0.09f)
            val arcPath = Path().apply {
                moveTo(center.x - halfW, center.y + yOffset + r * 0.04f)
                quadraticTo(
                    center.x + r * 0.04f,
                    center.y + yOffset - r * 0.22f,
                    center.x + halfW,
                    center.y + yOffset + r * 0.10f,
                )
            }
            drawPath(
                path = arcPath,
                color = Color(0xFF0D151B),
                style = Stroke(width = size.minDimension * (0.065f - i * 0.008f), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun GlowingWaveform(
    isAnimating: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 7,
    maxBarHeight: Dp = 26.dp,
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    Canvas(modifier = modifier.height(maxBarHeight)) {
        val barWidth = (size.width / (barCount * 1.9f)).coerceAtLeast(3f)
        val spacing = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val norm = if (isAnimating) {
                0.28f + 0.72f * ((sin(phase + i * 0.9f) + 1f) * 0.5f)
            } else {
                0.22f + 0.35f * (1f - kotlin.math.abs(i - barCount / 2f) / (barCount / 2f))
            }
            val barH = size.height * norm
            val x = i * (barWidth + spacing)
            val color = if (i % 2 == 0) AccentViolet else AccentCyan
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(AccentCyan, color, AccentViolet)),
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}

@Composable
fun FloatingWindowThumbnail(
    app: AppKind,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(86.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0D1224))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
    ) {
        if (app == AppKind.YOUTUBE) {
            Image(
                painter = painterResource(id = R.drawable.img_floating_preview),
                contentDescription = "${app.title} floating preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0xFFFF2424))
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1A2342), Color(0xFF10162B))
                        )
                    )
                    .padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(app.accentColor)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(app.accentColor.copy(alpha = 0.32f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                    )
                }
            }
        }
        // Small floating app pill badge in bottom-right
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.Black.copy(alpha = 0.68f))
                .padding(horizontal = 4.dp, vertical = 1.dp),
        ) {
            Text(
                text = app.title.take(2).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }
    }
}
