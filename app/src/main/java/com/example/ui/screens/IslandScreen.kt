package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.BubbleProUiState
import com.example.ui.components.BubbleGlassCard
import com.example.ui.components.GlowingWaveform
import com.example.ui.components.formatHms
import com.example.ui.components.formatSecondsShort
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun IslandScreen(
    state: BubbleProUiState,
    onNavigateSettings: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeekTrack: (Int) -> Unit,
    onSeekToLyric: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSetTimerPreset: (Int) -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onOpenModal: (ActiveModal, String) -> Unit,
    modifier: Modifier = Modifier,
    onTogglePreferExternalMedia: (() -> Unit)? = null,
    onToggleAutoHideIsland: () -> Unit = {},
    onOpenNotificationAccess: () -> Unit = {},
) {
    val accent = LocalStudioAccent.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    var showTimerControls by remember { mutableStateOf(false) }
    var showLyricsDrawer by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Island",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 27.sp),
                    color = TextPrimary,
                )
                Text(
                    text = "Live & Smart",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
            CircleHeaderButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Island Settings",
                onClick = onNavigateSettings,
                testTag = "island_settings_button",
            )
        }

        if (!state.notificationAccessEnabled) {
            BubbleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                highlighted = true,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                onClick = onOpenNotificationAccess,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Connect Spotify & Media Sync",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = Color.White,
                        )
                        Text(
                            text = "Grant Notification Access so Dynamic Island detects Spotify, YT Music & other players",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                    Text(
                        text = "Connect",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = AccentCyan,
                    )
                }
            }
        }

        // Now Playing Hero Card with Seekable Progress + Interactive Live Lyrics
        BubbleGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("island_now_playing_card"),
            cornerRadius = 22.dp,
            highlighted = true,
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val extBitmap = state.externalMediaArtwork
                    if (state.isShowingExternalMedia && extBitmap != null) {
                        Image(
                            bitmap = extBitmap.asImageBitmap(),
                            contentDescription = state.activeDisplayTrackTitle,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_album_good_days),
                            contentDescription = state.activeDisplayTrackTitle,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (state.isShowingExternalMedia) {
                                    state.activeDisplayTrackArtist
                                } else {
                                    "Demo • ${state.activeDisplayTrackArtist}"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (state.externalMediaActive && onTogglePreferExternalMedia != null) {
                                Text(
                                    text = if (state.isShowingExternalMedia) "Live" else "Mix",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = AccentCyan,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .clickable { onTogglePreferExternalMedia() }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = state.activeDisplayTrackTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = onPrevTrack,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous Track",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("island_play_pause_button"),
                            ) {
                                Icon(
                                    imageVector = if (state.activeDisplayIsPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.activeDisplayIsPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            IconButton(
                                onClick = onNextTrack,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Next Track",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    GlowingWaveform(
                        isAnimating = state.activeDisplayIsPlaying,
                        barCount = 6,
                        maxBarHeight = 28.dp,
                        modifier = Modifier.width(42.dp),
                    )
                }

                // Seekable progress scrubber
                val durationSafe = state.activeDisplayDurationSec.coerceAtLeast(1)
                val progressFraction = (state.activeDisplayProgressSec.toFloat() / durationSafe.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatSecondsShort(state.activeDisplayProgressSec),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.78f),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .pointerInput(durationSafe) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSeekTrack((frac * durationSafe).toInt())
                                }
                            }
                            .pointerInput(durationSafe) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                                    onSeekTrack((frac * durationSafe).toInt())
                                }
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Brush.horizontalGradient(listOf(Color.White, AccentCyan)))
                            )
                        }
                    }
                    Text(
                        text = formatSecondsShort(durationSafe),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }

                if (state.isShowingExternalMedia) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.24f))
                            .border(1.dp, AccentCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable { onTogglePreferExternalMedia?.invoke() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Live Android Media",
                                tint = AccentCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Synced with live Android player",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                        }
                        if (onTogglePreferExternalMedia != null) {
                            Text(
                                text = "Bubbi Lyrics",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AccentCyan,
                            )
                        }
                    }
                } else {
                    // Live Synced Lyric Strip + Expandable Seekable Lyrics Drawer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.24f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showLyricsDrawer = !showLyricsDrawer
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Synced Lyrics",
                                tint = AccentCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            AnimatedContent(
                                targetState = state.currentLyricLine,
                                transitionSpec = {
                                    (slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(160)))
                                },
                                label = "islandScreenLyric",
                                modifier = Modifier.weight(1f),
                            ) { lyric ->
                                Text(
                                    text = lyric,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = if (showLyricsDrawer) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Expand lyrics",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        AnimatedVisibility(visible = showLyricsDrawer) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                state.currentTrack.lyrics.forEachIndexed { idx, line ->
                                    val isCurrent = idx == state.currentLyricIndex
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isCurrent) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSeekToLyric(idx)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 12.sp,
                                            ),
                                            color = if (isCurrent) AccentCyan else Color.White.copy(alpha = 0.72f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notifications Card
        IslandInfoCard(
            icon = Icons.Rounded.Notifications,
            iconTint = AccentMint,
            badgeBg = AccentMint.copy(alpha = 0.16f),
            title = "Notifications",
            subtitle = "Manage your notifications",
            onClick = { onOpenModal(ActiveModal.NOTIFICATIONS_PREVIEW, "Notifications") },
        )

        // Battery Card
        IslandInfoCard(
            icon = Icons.Rounded.BatteryChargingFull,
            iconTint = AccentMint,
            badgeBg = AccentMint.copy(alpha = 0.16f),
            title = "Battery",
            subtitle = "78% • 1h 20m left",
            onClick = { onOpenModal(ActiveModal.SETTINGS_DETAIL, "Battery Optimization") },
        )

        // Timer Card with circular blue Play/Pause button + expandable preset & reset pills
        IslandTimerCard(
            icon = Icons.Rounded.WatchLater,
            title = "Timer",
            timeText = formatHms(state.timerSeconds),
            isRunning = state.isTimerRunning,
            showReset = state.timerSeconds != state.timerPresetMinutes * 60 || showTimerControls,
            presetMinutes = if (showTimerControls) listOf(5, 15, 25) else emptyList(),
            selectedPreset = state.timerPresetMinutes,
            onCardClick = { showTimerControls = !showTimerControls },
            onToggle = onToggleTimer,
            onReset = onResetTimer,
            onSelectPreset = onSetTimerPreset,
            accentColor = accent.primary,
            testTag = "island_timer_toggle",
        )

        // Stopwatch Card with circular blue Play/Pause button + Reset when active
        IslandTimerCard(
            icon = Icons.Rounded.Timer,
            title = "Stopwatch",
            timeText = formatHms(state.stopwatchSeconds),
            isRunning = state.isStopwatchRunning,
            showReset = state.stopwatchSeconds > 0,
            presetMinutes = emptyList(),
            selectedPreset = 0,
            onCardClick = null,
            onToggle = onToggleStopwatch,
            onReset = onResetStopwatch,
            onSelectPreset = {},
            accentColor = accent.primary,
            testTag = "island_stopwatch_toggle",
        )

        // Auto-Hide Island When Idle toggle card
        BubbleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Auto-Hide Island When Idle",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = TextPrimary,
                    )
                    Text(
                        text = "Show pill only when Spotify, media, timer, or alerts are active",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Switch(
                    checked = state.autoHideIslandWhenIdle,
                    onCheckedChange = { onToggleAutoHideIsland() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = accent.primary,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                    ),
                )
            }
        }

        // Camera Cutout & Island Position Card
        IslandInfoCard(
            icon = Icons.Rounded.CameraFront,
            iconTint = AccentCyan,
            badgeBg = AccentCyan.copy(alpha = 0.16f),
            title = "Camera Cutout & Position",
            subtitle = "${state.islandPlacementMode.label} • Offset ${state.islandOffsetYDp.toInt()}dp",
            onClick = { onOpenModal(ActiveModal.ISLAND_PLACEMENT, "Camera Cutout & Position") },
        )

        // Gesture Mapping Card
        IslandInfoCard(
            icon = Icons.Rounded.TouchApp,
            iconTint = TextPrimary,
            badgeBg = Color.White.copy(alpha = 0.10f),
            title = "Gesture Mapping",
            subtitle = "Customize your gestures",
            onClick = { onOpenModal(ActiveModal.GESTURE_MAPPING, "Gesture Mapping") },
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun IslandInfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    badgeBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    BubbleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(badgeBg)
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = TextSecondary,
            )
        }
    }
}

@Composable
private fun IslandTimerCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    timeText: String,
    isRunning: Boolean,
    showReset: Boolean,
    presetMinutes: List<Int>,
    selectedPreset: Int,
    onCardClick: (() -> Unit)?,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onSelectPreset: (Int) -> Unit,
    accentColor: Color,
    testTag: String,
) {
    BubbleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onCardClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        color = TextPrimary,
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        ),
                        color = TextPrimary,
                    )
                }

                if (showReset) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset $title",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(AccentBlue, accentColor)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .clickable(onClick = onToggle)
                        .testTag(testTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Pause $title" else "Start $title",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            AnimatedVisibility(visible = presetMinutes.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presetMinutes.forEach { mins ->
                        val active = mins == selectedPreset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) accentColor.copy(alpha = 0.35f)
                                    else Color.White.copy(alpha = 0.07f)
                                )
                                .border(
                                    1.dp,
                                    if (active) accentColor else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onSelectPreset(mins) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${mins}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}
