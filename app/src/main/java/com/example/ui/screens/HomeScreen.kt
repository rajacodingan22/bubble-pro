package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.AppKind
import com.example.model.BubbleProUiState
import com.example.model.DockShortcutItem
import com.example.model.NavTab
import com.example.ui.components.AppShortcutTile
import com.example.ui.components.BubbleGlassCard
import com.example.ui.components.DockShortcutBadge
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HomeScreen(
    state: BubbleProUiState,
    onToggleBubble: () -> Unit,
    onToggleIsland: () -> Unit,
    onNavigateTab: (NavTab) -> Unit,
    onLaunchApp: (AppKind) -> Unit,
    onPopFloatingWindows: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onFloatToHome: () -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    onTapHeroMascot: () -> Unit,
    modifier: Modifier = Modifier,
    onLaunchShortcut: (DockShortcutItem) -> Unit = { it.appKind?.let(onLaunchApp) },
) {
    val accent = LocalStudioAccent.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header Row with Hi, BUBBI! and glowing 3D mascot
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .clickable { onNavigateTab(NavTab.WORKSPACE) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .testTag("home_workspace_badge"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        state.activeWorkspace.badgeGradientStart,
                                        state.activeWorkspace.badgeGradientEnd,
                                    )
                                )
                            )
                    )
                    Text(
                        text = "${state.activeWorkspace.name} Workspace",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ),
                        color = TextPrimary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Switch Workspace",
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            HeroBubbiMascotBadge(
                tapNonce = state.bubbiTapNonce,
                onClick = onTapHeroMascot,
            )
        }

        // System-Wide Android Overlay Bridge Strip
        BubbleGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_system_overlay_card"),
            cornerRadius = 18.dp,
            highlighted = !state.overlayPermissionGranted,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
            onClick = {
                if (state.overlayPermissionGranted) onFloatToHome() else onRequestOverlayPermission()
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (state.overlayPermissionGranted) AccentMint else AccentAmber)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.overlayPermissionGranted) {
                            if (state.systemOverlayRunning) "Live Across Android" else "System Overlay Ready"
                        } else {
                            "Enable Android System Overlay"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = Color.White,
                    )
                    Text(
                        text = if (state.overlayPermissionGranted) {
                            "Dynamic Island & Floating Windows stay active outside this app"
                        } else {
                            "Required for Dynamic Island & Floating Windows over other apps"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (state.overlayPermissionGranted) AccentCyan.copy(alpha = 0.24f)
                            else Color.White.copy(alpha = 0.22f)
                        )
                        .border(
                            1.dp,
                            if (state.overlayPermissionGranted) AccentCyan.copy(alpha = 0.65f)
                            else Color.White.copy(alpha = 0.4f),
                            RoundedCornerShape(12.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (state.overlayPermissionGranted) "Float Now" else "Grant",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }

        // Asymmetric Status Grid (Left: Bubble + Island stacked; Right: Floating Windows pop-out)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1.32f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ServiceStatusMiniCard(
                    title = "Bubble",
                    active = state.bubbleActive,
                    isIslandIcon = false,
                    onClick = onToggleBubble,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_bubble_toggle_card"),
                )
                ServiceStatusMiniCard(
                    title = "Island",
                    active = state.islandActive,
                    isIslandIcon = true,
                    onClick = onToggleIsland,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_island_toggle_card"),
                )
            }

            BubbleGlassCard(
                modifier = Modifier
                    .weight(0.98f)
                    .fillMaxHeight()
                    .testTag("home_floating_count_card"),
                cornerRadius = 22.dp,
                onClick = onPopFloatingWindows,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = state.activeWindows.size.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Floating\nWindows",
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 18.sp),
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pop Float • Manage >",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AccentCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigateTab(NavTab.BUBBLE) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }

        // Device Compatibility Card
        BubbleGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_compatibility_card"),
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = { onOpenModal(ActiveModal.COMPATIBILITY) },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(AccentMint, Color(0xFF10B981))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Supported",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Device Compatibility",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Fully Supported",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AccentMint,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Compatibility",
                    tint = TextSecondary,
                )
            }
        }

        // Performance Card
        BubbleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(16.dp),
            onClick = { onOpenModal(ActiveModal.COMPATIBILITY) },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Performance",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(AccentCyan.copy(alpha = 0.14f))
                            .border(1.dp, AccentCyan.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = state.batteryProfile,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = AccentCyan,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PerformanceRing(percentage = 92)
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PerformanceMetricRow(
                            icon = Icons.Rounded.Memory,
                            label = "RAM Usage",
                            value = "2.8 GB",
                        )
                        PerformanceMetricRow(
                            icon = Icons.Rounded.BatteryChargingFull,
                            label = "Battery",
                            value = "78%",
                        )
                    }
                }
            }
        }

        // Recent Sessions / Floating Apps
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Floating Apps",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "+ Pick App >",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accent.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenModal(ActiveModal.ADD_FLOATING_APP) }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            BubbleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                val quickShortcuts = state.customFavoriteShortcuts.ifEmpty {
                    listOf(
                        AppKind.YOUTUBE,
                        AppKind.CHROME,
                        AppKind.DISCORD,
                        AppKind.SPOTIFY,
                    ).map { DockShortcutItem("app_${it.name}", it.title, it.packageName.ifBlank { null }, it) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    quickShortcuts.take(4).forEach { shortcut ->
                        DockShortcutBadge(
                            shortcut = shortcut,
                            size = 54.dp,
                            cornerRadius = 15.dp,
                            onClick = { onLaunchShortcut(shortcut) },
                        )
                    }
                }
            }
        }

        // Quick Controls CTA
        BubbleGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_quick_controls_button"),
            cornerRadius = 18.dp,
            highlighted = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            onClick = { onOpenModal(ActiveModal.QUICK_CONTROLS) },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.quick_controls),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Quick Controls",
                    tint = Color.White,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HeroBubbiMascotBadge(
    tapNonce: Int,
    onClick: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "heroBubbi")
    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "heroFloat",
    )
    val sparklePulse by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sparklePulse",
    )
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(tapNonce) {
        if (tapNonce > 0) {
            bounce.snapTo(0.84f)
            bounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
        }
    }

    Box(
        modifier = Modifier
            .size(94.dp)
            .graphicsLayer {
                translationY = sin(floatPhase) * 4.5f
                scaleX = bounce.value
                scaleY = bounce.value
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .testTag("home_hero_bubbi"),
        contentAlignment = Alignment.Center,
    ) {
        // Soft ambient cosmic halo behind Bubbi
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentCyan.copy(alpha = 0.34f),
                        AccentViolet.copy(alpha = 0.22f),
                        Color.Transparent,
                    )
                ),
                radius = size.minDimension * 0.52f,
            )

            // Cute celebration spark lines upper-right matching the reference mockup
            val sparkAlpha = sparklePulse
            val startX = size.width * 0.80f
            val startY = size.height * 0.22f
            drawLine(
                color = Color(0xFFF472B6).copy(alpha = sparkAlpha),
                start = Offset(startX, startY),
                end = Offset(startX + 10.dp.toPx(), startY - 12.dp.toPx()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = AccentCyan.copy(alpha = sparkAlpha),
                start = Offset(startX + 4.dp.toPx(), startY + 8.dp.toPx()),
                end = Offset(startX + 15.dp.toPx(), startY + 2.dp.toPx()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFFA78BFA).copy(alpha = sparkAlpha),
                start = Offset(startX + 3.dp.toPx(), startY + 18.dp.toPx()),
                end = Offset(startX + 14.dp.toPx(), startY + 22.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Feathered radial alpha mask so Bubbi blends seamlessly without any circle border
        Image(
            painter = painterResource(id = R.drawable.img_bubbi_mascot),
            contentDescription = "Bubbi Mascot",
            modifier = Modifier
                .size(86.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color.White,
                            0.62f to Color.White,
                            0.88f to Color.White.copy(alpha = 0.35f),
                            1.0f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun ServiceStatusMiniCard(
    title: String,
    active: Boolean,
    isIslandIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BubbleGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (isIslandIcon) {
                    Box(
                        modifier = Modifier
                            .size(width = 20.dp, height = 10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.6.dp, TextPrimary, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(TextPrimary)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PictureInPictureAlt,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (active) AccentMint else AccentAmber)
                    )
                    Text(
                        text = if (active) "Active" else "Paused",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (active) TextSecondary else AccentAmber,
                    )
                }
            }
        }
    }
}

@Composable
private fun PerformanceRing(percentage: Int) {
    val accent = LocalStudioAccent.current
    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(percentage) {
        animatedProgress.animateTo(
            targetValue = percentage / 100f,
            animationSpec = tween(durationMillis = 900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        )
    }

    Box(
        modifier = Modifier.size(84.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val sweep = 360f * animatedProgress.value
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(AccentCyan, AccentMint, accent.primary, AccentCyan)
                ),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // Glowing leading tip dot
            val rad = (-90f + sweep) * (PI / 180.0)
            val r = (size.minDimension - stroke) / 2f
            val tipX = size.width / 2f + (kotlin.math.cos(rad) * r).toFloat()
            val tipY = size.height / 2f + (sin(rad) * r).toFloat()
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = stroke * 0.34f,
                center = Offset(tipX, tipY),
            )
        }
        Text(
            text = "${(animatedProgress.value * 100).toInt()}%",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = TextPrimary,
        )
    }
}

@Composable
private fun PerformanceMetricRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
    }
}
