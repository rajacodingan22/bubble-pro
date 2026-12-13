package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BubbiMood
import com.example.model.BubbleProUiState
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.CosmicSurfaceIsland
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun InteractiveDynamicIsland(
    state: BubbleProUiState,
    onToggleExpanded: () -> Unit,
    onSetExpanded: (Boolean) -> Unit,
    onTapMascot: () -> Unit,
    onSelectMood: (BubbiMood) -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeekTrack: (Int) -> Unit,
    onSeekToLyric: (Int) -> Unit,
    onExecuteGesture: (String) -> Unit,
    modifier: Modifier = Modifier,
    onTogglePreferExternalMedia: (() -> Unit)? = null,
    applyStatusBarPadding: Boolean = true,
    maxAvailableWidthDp: Dp? = null,
) {
    if (!state.shouldShowSystemIsland) return

    val accent = LocalStudioAccent.current
    val haptic = LocalHapticFeedback.current
    val expanded = state.isIslandExpanded
    val speed = state.animationSpeed.coerceIn(0.5f, 1.5f)
    val hasToast = !state.islandToastText.isNullOrBlank()
    var gazeBiasX by remember { mutableFloatStateOf(0f) }
    var showAllLyricsInIsland by remember { mutableStateOf(false) }

    val compactTrackDisplay = if (state.isShowingExternalMedia) {
        "${state.activeDisplayTrackTitle} • ${state.activeDisplayTrackArtist}"
    } else {
        state.currentLyricLine
    }
    val showCompactLyrics = state.activeDisplayIsPlaying &&
        !hasToast &&
        !state.isTimerRunning &&
        !state.isStopwatchRunning &&
        state.islandBuilderStyle != com.example.model.IslandBuilderStyle.MINIMAL_PILL &&
        compactTrackDisplay.isNotBlank()

    val compactLyricStyle = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
    )
    val compactToastStyle = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val hostModifier = if (maxAvailableWidthDp != null) {
        modifier.padding(horizontal = 6.dp, vertical = 4.dp)
    } else {
        modifier
            .fillMaxWidth()
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            .padding(top = 6.dp, start = 10.dp, end = 10.dp)
    }

    BoxWithConstraints(
        modifier = hostModifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        val effectiveWidth = maxAvailableWidthDp ?: maxWidth
        val maxCompactPillWidth = effectiveWidth.coerceIn(220.dp, 404.dp)
        val expandedPillWidth = effectiveWidth.coerceIn(280.dp, 376.dp)

        val measuredLyricWidthDp = remember(compactTrackDisplay, showCompactLyrics) {
            if (!showCompactLyrics) 0.dp
            else with(density) {
                textMeasurer.measure(
                    text = compactTrackDisplay,
                    style = compactLyricStyle,
                    maxLines = 1,
                ).size.width.toDp()
            }
        }
        val measuredToastWidthDp = remember(state.islandToastText, hasToast) {
            val toast = state.islandToastText.orEmpty()
            if (!hasToast || toast.isBlank()) 0.dp
            else with(density) {
                textMeasurer.measure(
                    text = toast,
                    style = compactToastStyle,
                    maxLines = 1,
                ).size.width.toDp()
            }
        }

        val wrapCameraGapDp = if (
            state.islandPlacementMode == com.example.model.IslandPlacementMode.WRAP_CAMERA && !expanded
        ) {
            if (state.detectedCenterCutoutWidthDp > 0f) {
                (state.detectedCenterCutoutWidthDp + 8f).coerceIn(26f, 44f).dp
            } else {
                26.dp
            }
        } else {
            0.dp
        }

        val compactWidth = when {
            // Left/right pill padding (20) + mascot (28) + gaps (8+10) + right wave (34) + buffer (12) = 112.dp
            hasToast -> (measuredToastWidthDp + 112.dp + wrapCameraGapDp).coerceIn(200.dp, maxCompactPillWidth)
            // + music note icon (13) + note gap (5) = 130.dp
            showCompactLyrics -> (measuredLyricWidthDp + 130.dp + wrapCameraGapDp).coerceIn(184.dp, maxCompactPillWidth)
            state.islandBuilderStyle == com.example.model.IslandBuilderStyle.MINIMAL_PILL -> 168.dp + wrapCameraGapDp
            state.islandBuilderStyle == com.example.model.IslandBuilderStyle.DUAL_WIDGET -> 244.dp + wrapCameraGapDp
            state.islandBuilderStyle == com.example.model.IslandBuilderStyle.MASCOT_LIVE -> 212.dp + wrapCameraGapDp
            else -> 222.dp + wrapCameraGapDp
        }.coerceAtMost(maxCompactPillWidth)

        val pillWidth by animateDpAsState(
            targetValue = if (expanded) expandedPillWidth else compactWidth,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow * speed),
            label = "islandWidth",
        )
        val pillCorner by animateDpAsState(
            targetValue = if (expanded) 28.dp else 22.dp,
            animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow * speed),
            label = "islandCorner",
        )
        val trackGlow = if (state.isShowingExternalMedia) AccentCyan else state.currentTrack.glowColor
        val borderColor by animateColorAsState(
            targetValue = when {
                hasToast -> AccentCyan.copy(alpha = 0.78f)
                expanded && state.activeDisplayIsPlaying -> trackGlow.copy(alpha = 0.75f)
                expanded -> accent.primary.copy(alpha = 0.70f)
                showCompactLyrics -> trackGlow.copy(alpha = 0.56f)
                else -> accent.primary.copy(alpha = 0.36f)
            },
            animationSpec = tween(320),
            label = "islandBorder",
        )

        val shape = RoundedCornerShape(pillCorner)

        Box(
            modifier = Modifier
                .widthIn(max = 412.dp)
                .width(pillWidth)
                .shadow(
                    elevation = if (expanded || hasToast) 24.dp else 12.dp,
                    shape = shape,
                    ambientColor = if (state.activeDisplayIsPlaying) trackGlow else accent.glow,
                    spotColor = if (state.activeDisplayIsPlaying) trackGlow else accent.primary,
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0D18),
                            CosmicSurfaceIsland,
                        )
                    )
                )
                .border(1.dp, borderColor, shape)
                .pointerInput(expanded) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount > 14f && !expanded) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetExpanded(true)
                        } else if (dragAmount < -14f && expanded) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetExpanded(false)
                        }
                    }
                }
                .pointerInput(state.tapGestureAction, state.doubleTapGestureAction, state.longPressGestureAction) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            gazeBiasX = ((tapOffset.x / size.width) - 0.5f).coerceIn(-0.4f, 0.4f)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExecuteGesture(state.tapGestureAction)
                        },
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onExecuteGesture(state.doubleTapGestureAction)
                        },
                        onLongPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onExecuteGesture(state.longPressGestureAction)
                        },
                    )
                }
                .testTag("dynamic_island_container"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (expanded) 14.dp else 10.dp,
                        vertical = if (expanded) 12.dp else 5.dp,
                    ),
            ) {
                // Compact Top Bar (always present, smoothly morphs)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BubbiOrbMascot(
                            mood = state.bubbiMood,
                            tapNonce = state.bubbiTapNonce,
                            isPlayingMusic = state.activeDisplayIsPlaying,
                            animationSpeed = speed,
                            gazeBiasX = gazeBiasX,
                            size = if (expanded) 44.dp else 28.dp,
                            modifier = Modifier
                                .testTag("dynamic_island_mascot")
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTapMascot()
                                    },
                                ),
                        )

                        if (wrapCameraGapDp > 0.dp) {
                            Spacer(modifier = Modifier.width(wrapCameraGapDp))
                        }

                        if (expanded) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (state.isShowingExternalMedia) {
                                            state.externalMediaAppLabel.ifBlank { "ANDROID MEDIA" }.uppercase()
                                        } else {
                                            "BUBBI LIVE"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                        ),
                                        color = AccentCyan,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(AccentMint)
                                    )
                                }
                                Text(
                                    text = state.bubbiMood.statusText,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                            }
                        } else if (showCompactLyrics) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dynamic_island_compact_lyrics"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = "Live lyrics",
                                    tint = AccentCyan,
                                    modifier = Modifier.size(13.dp),
                                )
                                AnimatedContent(
                                    targetState = compactTrackDisplay,
                                    transitionSpec = {
                                        (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(240)))
                                            .togetherWith(slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(180)))
                                    },
                                    contentAlignment = Alignment.CenterStart,
                                    label = "compactLyricLine",
                                    modifier = Modifier.weight(1f),
                                ) { lyric ->
                                    Text(
                                        text = lyric,
                                        style = compactLyricStyle,
                                        color = Color(0xFFE8FAFF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .basicMarquee(iterations = Int.MAX_VALUE),
                                    )
                                }
                            }
                        } else {
                            val compactLabel = state.islandToastText ?: when (state.islandBuilderStyle) {
                                com.example.model.IslandBuilderStyle.MASCOT_LIVE -> state.bubbiMood.label
                                com.example.model.IslandBuilderStyle.MINIMAL_PILL -> "Live"
                                com.example.model.IslandBuilderStyle.DUAL_WIDGET -> "${state.activeWindows.size} Win"
                                com.example.model.IslandBuilderStyle.MUSIC_WAVE -> when {
                                    state.isTimerRunning -> "Timer"
                                    state.isStopwatchRunning -> "Watch"
                                    state.activeDisplayIsPlaying -> state.activeDisplayTrackTitle
                                    else -> "${state.activeWindows.size} Active"
                                }
                            }
                            Text(
                                text = compactLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (hasToast) AccentCyan else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (expanded) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable(onClick = onToggleExpanded),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Collapse Dynamic Island",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        // Right mini live indicator in compact mode synced with IslandBuilderStyle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            when {
                                state.isTimerRunning -> {
                                    Text(
                                        text = formatSecondsShort(state.timerSeconds),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AccentCyan,
                                    )
                                }
                                state.isStopwatchRunning -> {
                                    Text(
                                        text = formatSecondsShort(state.stopwatchSeconds),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AccentMint,
                                    )
                                }
                                state.islandBuilderStyle == com.example.model.IslandBuilderStyle.MINIMAL_PILL -> {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(AccentMint)
                                    )
                                }
                                state.islandBuilderStyle == com.example.model.IslandBuilderStyle.MASCOT_LIVE -> {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accent.primary.copy(alpha = 0.25f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "LIVE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = AccentCyan,
                                        )
                                    }
                                }
                                else -> {
                                    GlowingWaveform(
                                        isAnimating = state.activeDisplayIsPlaying,
                                        barCount = 5,
                                        maxBarHeight = 16.dp,
                                        modifier = Modifier.width(34.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Expanded Interactive Hub Content
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.78f)),
                    exit = fadeOut(tween(180)) + shrinkVertically(tween(200)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = if (state.islandPlacementMode == com.example.model.IslandPlacementMode.WRAP_CAMERA) {
                                    18.dp
                                } else {
                                    12.dp
                                }
                            ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Mini Now Playing bar inside Dynamic Island with live progress bar
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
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
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop,
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_album_good_days),
                                        contentDescription = state.activeDisplayTrackTitle,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.activeDisplayTrackTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = state.activeDisplayTrackArtist,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (state.externalMediaActive && onTogglePreferExternalMedia != null) {
                                            Text(
                                                text = if (state.isShowingExternalMedia) "Live" else "Mix",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                                color = AccentCyan,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(AccentCyan.copy(alpha = 0.16f))
                                                    .clickable { onTogglePreferExternalMedia() }
                                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = onPrevTrack,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(accent.primary)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTogglePlay()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (state.activeDisplayIsPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (state.activeDisplayIsPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onNextTrack,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            val durationSafe = state.activeDisplayDurationSec.coerceAtLeast(1)
                            val progressFraction = (state.activeDisplayProgressSec.toFloat() / durationSafe.toFloat()).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = formatSecondsShort(state.activeDisplayProgressSec),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TextSecondary,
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
                                            .background(Color.White.copy(alpha = 0.14f)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progressFraction)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Brush.horizontalGradient(listOf(AccentCyan, trackGlow)))
                                        )
                                    }
                                }
                                Text(
                                    text = formatSecondsShort(durationSafe),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TextSecondary,
                                )
                            }
                        }

                        // Live Synced Lyrics Card inside Expanded Dynamic Island (hidden while syncing external Android player)
                        AnimatedVisibility(
                            visible = !state.isShowingExternalMedia && state.currentTrack.lyrics.isNotEmpty(),
                            enter = fadeIn(tween(220)) + expandVertically(),
                            exit = fadeOut(tween(180)) + shrinkVertically(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                trackGlow.copy(alpha = if (state.isPlaying) 0.18f else 0.08f),
                                                AccentCyan.copy(alpha = if (state.isPlaying) 0.12f else 0.05f),
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        if (state.isPlaying) trackGlow.copy(alpha = 0.36f)
                                        else Color.White.copy(alpha = 0.08f),
                                        RoundedCornerShape(16.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("dynamic_island_lyrics_card"),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (state.isPlaying) AccentCyan else TextSecondary.copy(alpha = 0.5f))
                                        )
                                        Text(
                                            text = "LIVE LYRICS",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = if (state.isPlaying) AccentCyan else TextSecondary,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.09f))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showAllLyricsInIsland = !showAllLyricsInIsland
                                            }
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (showAllLyricsInIsland) "Compact" else "All (${state.currentTrack.lyrics.size})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                        )
                                        Icon(
                                            imageVector = if (showAllLyricsInIsland) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Toggle full lyrics",
                                            tint = TextPrimary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }

                                if (showAllLyricsInIsland) {
                                    val lyricsScroll = rememberScrollState()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 122.dp)
                                            .verticalScroll(lyricsScroll),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        state.currentTrack.lyrics.forEachIndexed { idx, line ->
                                            val isCurrent = idx == state.currentLyricIndex
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isCurrent) trackGlow.copy(alpha = 0.28f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSeekToLyric(idx)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isCurrent) AccentCyan else Color.White.copy(alpha = 0.20f))
                                                )
                                                Text(
                                                    text = line,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = if (isCurrent) 12.5.sp else 11.5.sp,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                    ),
                                                    color = if (isCurrent) Color.White else TextSecondary.copy(alpha = 0.72f),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onTogglePlay()
                                            },
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        AnimatedContent(
                                            targetState = state.currentLyricLine,
                                            transitionSpec = {
                                                (slideInVertically(tween(280)) { it / 2 } + fadeIn(tween(260)))
                                                    .togetherWith(slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(180)))
                                            },
                                            label = "expandedCurrentLyric",
                                        ) { currentLine ->
                                            Text(
                                                text = currentLine,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    lineHeight = 18.sp,
                                                ),
                                                color = if (state.isPlaying) Color(0xFFF3FDFF) else TextPrimary.copy(alpha = 0.82f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        if (state.nextLyricLine.isNotBlank()) {
                                            AnimatedContent(
                                                targetState = state.nextLyricLine,
                                                transitionSpec = {
                                                    (slideInVertically(tween(260)) { it / 3 } + fadeIn(tween(240)))
                                                        .togetherWith(slideOutVertically(tween(180)) { -it / 3 } + fadeOut(tween(160)))
                                                },
                                                label = "expandedNextLyric",
                                            ) { nextLine ->
                                                Text(
                                                    text = nextLine,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 11.sp,
                                                    ),
                                                    color = TextSecondary.copy(alpha = 0.68f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Interactive Bubbi Mood Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BubbiMood.entries.forEach { mood ->
                                val selected = state.bubbiMood == mood
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) accent.primary.copy(alpha = 0.85f)
                                            else Color.White.copy(alpha = 0.07f)
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) Color.White.copy(alpha = 0.35f)
                                            else Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { onSelectMood(mood) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = mood.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) Color.White else TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom smooth animated interactive Bubbi mascot inside the Dynamic Island.
 * Supports smooth levitation, periodic natural blinking, mood expressions,
 * orbital ring rotation, and spring squash-and-stretch + sparkle bursts on tap.
 */
@Composable
fun BubbiOrbMascot(
    mood: BubbiMood,
    tapNonce: Int,
    isPlayingMusic: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    animationSpeed: Float = 1f,
    gazeBiasX: Float = 0f,
) {
    val speed = animationSpeed.coerceIn(0.5f, 1.5f)
    val infinite = rememberInfiniteTransition(label = "bubbiMotion")
    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween((2600 / speed).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bubbiFloat",
    )
    val musicBeat by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween((420 / speed).toInt(), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "musicBeat",
    )

    // Natural eye blink every ~3.4 seconds
    val blinkAnim = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3200L)
            blinkAnim.animateTo(0.06f, tween(80))
            blinkAnim.animateTo(1f, tween(130))
        }
    }

    // Interactive spring bounce, ring spin & sparkle burst on every tap
    val jumpScaleY = remember { Animatable(1f) }
    val ringSpin = remember { Animatable(0f) }
    val sparkleProgress = remember { Animatable(0f) }

    LaunchedEffect(tapNonce) {
        if (tapNonce > 0) {
            launch {
                jumpScaleY.snapTo(0.76f)
                jumpScaleY.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f * speed),
                )
            }
            launch {
                ringSpin.snapTo(0f)
                ringSpin.animateTo(
                    targetValue = 360f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f * speed),
                )
            }
            launch {
                sparkleProgress.snapTo(0.05f)
                sparkleProgress.animateTo(1f, tween((650 / speed).toInt(), easing = FastOutSlowInEasing))
                sparkleProgress.snapTo(0f)
            }
        }
    }

    val bobOffsetY = sin(floatPhase) * 2.2f + if (isPlayingMusic || mood == BubbiMood.MUSIC) {
        (musicBeat - 0.5f) * 2.4f
    } else 0f

    val scaleX = 1f + (1f - jumpScaleY.value) * 0.45f
    val scaleY = jumpScaleY.value

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bobOffsetY
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)
        val orbR = w * 0.34f

        // 1. Soft cosmic aura glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AccentCyan.copy(alpha = 0.38f),
                    AccentViolet.copy(alpha = 0.24f),
                    Color.Transparent,
                ),
                center = center,
                radius = w * 0.56f,
            ),
            radius = w * 0.56f,
            center = center,
        )

        // 2. Back half of tilted orbital ring
        val tiltAngle = -18f + sin(floatPhase) * 4f + ringSpin.value * 0.15f
        rotate(degrees = tiltAngle, pivot = center) {
            drawArc(
                brush = Brush.horizontalGradient(
                    listOf(AccentCyan.copy(alpha = 0.55f), AccentViolet.copy(alpha = 0.55f))
                ),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - orbR * 1.48f, center.y - orbR * 0.38f),
                size = Size(orbR * 2.96f, orbR * 0.76f),
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round),
            )
        }

        // 3. Cute top ear nubs
        val earR = orbR * 0.27f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF93C5FD), AccentCyan)),
            radius = earR,
            center = Offset(center.x - orbR * 0.76f, center.y - orbR * 0.72f),
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFC4B5FD), AccentViolet)),
            radius = earR,
            center = Offset(center.x + orbR * 0.76f, center.y - orbR * 0.72f),
        )

        // 4. Main 3D iridescent cosmic orb body
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF7DF9FF),
                    Color(0xFF6B8CFF),
                    Color(0xFF7C4DFF),
                ),
                start = Offset(center.x - orbR, center.y - orbR),
                end = Offset(center.x + orbR, center.y + orbR),
            ),
            radius = orbR,
            center = center,
        )

        // Glossy specular highlight on top-left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(center.x - orbR * 0.36f, center.y - orbR * 0.42f),
                radius = orbR * 0.48f,
            ),
            radius = orbR * 0.48f,
            center = Offset(center.x - orbR * 0.36f, center.y - orbR * 0.42f),
        )

        // 5. Dark obsidian glossy visor screen
        val visorW = orbR * 1.32f
        val visorH = orbR * 0.86f
        val visorTopLeft = Offset(center.x - visorW / 2f, center.y - visorH / 2f + orbR * 0.04f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF14182D), Color(0xFF070912))
            ),
            topLeft = visorTopLeft,
            size = Size(visorW, visorH),
            cornerRadius = CornerRadius(visorH * 0.42f),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.16f),
            topLeft = visorTopLeft,
            size = Size(visorW, visorH),
            cornerRadius = CornerRadius(visorH * 0.42f),
            style = Stroke(width = w * 0.015f),
        )

        // 6. Animated facial expressions, touch-reactive gaze & natural blink
        val eyeGazeX = sin(floatPhase * 0.7f) * orbR * 0.05f + gazeBiasX * orbR * 0.25f
        val visorCenter = Offset(center.x + eyeGazeX, visorTopLeft.y + visorH / 2f)
        val eyeOffset = visorW * 0.22f
        val blinkScale = blinkAnim.value
        val eyeStroke = (w * 0.048f).coerceAtLeast(1.8f)

        drawBubbiEyes(
            mood = mood,
            visorCenter = visorCenter,
            eyeOffset = eyeOffset,
            visorH = visorH,
            blinkScale = blinkScale,
            strokeW = eyeStroke,
            musicPulse = musicBeat,
        )

        // 7. Front half of tilted orbital ring wrapping around Bubbi
        rotate(degrees = tiltAngle, pivot = center) {
            drawArc(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF67E8F9), Color.White.copy(alpha = 0.9f), Color(0xFFC084FC))
                ),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - orbR * 1.48f, center.y - orbR * 0.38f),
                size = Size(orbR * 2.96f, orbR * 0.76f),
                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round),
            )
        }

        // 8. Interactive tap sparkle burst particles
        if (sparkleProgress.value > 0f) {
            val alpha = (1f - sparkleProgress.value).coerceIn(0f, 1f)
            val burstR = orbR * (1.1f + sparkleProgress.value * 0.75f)
            for (i in 0 until 6) {
                val angle = (i * 60f + sparkleProgress.value * 45f) * (PI / 180.0)
                val px = center.x + (cos(angle) * burstR).toFloat()
                val py = center.y + (sin(angle) * burstR).toFloat()
                drawCircle(
                    color = (if (i % 2 == 0) AccentCyan else Color(0xFFF472B6)).copy(alpha = alpha),
                    radius = w * 0.045f * (1f - sparkleProgress.value * 0.4f),
                    center = Offset(px, py),
                )
            }
        }
    }
}

private fun DrawScope.drawBubbiEyes(
    mood: BubbiMood,
    visorCenter: Offset,
    eyeOffset: Float,
    visorH: Float,
    blinkScale: Float,
    strokeW: Float,
    musicPulse: Float,
) {
    val eyeR = visorH * 0.19f
    val eyeColor = Color(0xFFE0F7FF)

    // Subtle pink blush cheeks for Happy & Wink
    if (mood == BubbiMood.HAPPY || mood == BubbiMood.WINK || mood == BubbiMood.MUSIC) {
        val blushY = visorCenter.y + visorH * 0.22f
        drawCircle(Color(0xFFF472B6).copy(alpha = 0.55f), radius = eyeR * 0.45f, center = Offset(visorCenter.x - eyeOffset * 1.38f, blushY))
        drawCircle(Color(0xFFF472B6).copy(alpha = 0.55f), radius = eyeR * 0.45f, center = Offset(visorCenter.x + eyeOffset * 1.38f, blushY))
    }

    fun drawCaretEye(cx: Float, cy: Float, flipDown: Boolean = false) {
        val h = eyeR * blinkScale * (if (flipDown) -0.55f else 1f)
        val path = Path().apply {
            moveTo(cx - eyeR, cy + h * 0.45f)
            lineTo(cx, cy - h * 0.65f)
            lineTo(cx + eyeR, cy + h * 0.45f)
        }
        drawPath(path, eyeColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
    }

    when (mood) {
        BubbiMood.HAPPY -> {
            drawCaretEye(visorCenter.x - eyeOffset, visorCenter.y)
            drawCaretEye(visorCenter.x + eyeOffset, visorCenter.y)
        }
        BubbiMood.WINK -> {
            drawCaretEye(visorCenter.x - eyeOffset, visorCenter.y)
            // Wink chevron '<'
            val rx = visorCenter.x + eyeOffset
            val path = Path().apply {
                moveTo(rx + eyeR * 0.7f, visorCenter.y - eyeR * 0.5f)
                lineTo(rx - eyeR * 0.4f, visorCenter.y)
                lineTo(rx + eyeR * 0.7f, visorCenter.y + eyeR * 0.5f)
            }
            drawPath(path, AccentCyan, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        }
        BubbiMood.EXCITED -> {
            // Glowing star eyes
            listOf(visorCenter.x - eyeOffset, visorCenter.x + eyeOffset).forEach { cx ->
                val r = eyeR * 1.15f * blinkScale
                drawLine(Color(0xFFFDE047), Offset(cx - r, visorCenter.y), Offset(cx + r, visorCenter.y), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(Color(0xFFFDE047), Offset(cx, visorCenter.y - r), Offset(cx, visorCenter.y + r), strokeWidth = strokeW, cap = StrokeCap.Round)
            }
        }
        BubbiMood.MUSIC -> {
            val bounceY = visorCenter.y - musicPulse * eyeR * 0.35f
            drawCaretEye(visorCenter.x - eyeOffset, bounceY)
            drawCaretEye(visorCenter.x + eyeOffset, bounceY)
        }
        BubbiMood.SLEEPY -> {
            drawCaretEye(visorCenter.x - eyeOffset, visorCenter.y + eyeR * 0.25f, flipDown = true)
            drawCaretEye(visorCenter.x + eyeOffset, visorCenter.y + eyeR * 0.25f, flipDown = true)
        }
    }
}

fun formatSecondsShort(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}

fun formatHms(totalSeconds: Int): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return "%02d:%02d:%02d".format(hrs, mins, secs)
}
