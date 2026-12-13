package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.AppKind
import com.example.model.BubbiMood
import com.example.model.BubbleProUiState
import com.example.model.DockShortcutItem
import com.example.model.FloatingWindowItem
import com.example.model.IslandPlacementMode
import com.example.model.LayoutPresetKind
import com.example.ui.screens.LayoutPresetWireframeCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CosmicBgMid
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.StudioThemeOptions
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.customStudioThemeFromHue
import com.example.ui.viewmodel.BubbleProViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun FloatingWindowOverlayLayer(
    windows: List<FloatingWindowItem>,
    layoutPreset: LayoutPresetKind,
    sizeScale: Float,
    isPlayingMusic: Boolean,
    onTogglePlay: () -> Unit,
    onToggleMinimize: (String) -> Unit,
    onToggleSize: (String) -> Unit,
    onCloseTask: (String) -> Unit,
    onOpenNativeFreeform: (AppKind) -> Unit,
    onResizeDelta: (String, Float, Float) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    if (windows.isEmpty()) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }

        windows.take(2).forEachIndexed { index, window ->
            val baseWidth = when {
                windows.size == 2 && layoutPreset != LayoutPresetKind.STACK_TOP_BOTTOM && !window.isLarge -> {
                    window.widthDp.coerceAtMost(192f)
                }
                else -> window.widthDp
            }
            val cardWidthDp = (baseWidth * sizeScale.coerceIn(0.85f, 1.15f)).dp
            val bodyHeightDp = window.heightDp.dp
            val cardWpx = with(density) { if (window.isMinimized) 50.dp.toPx() else cardWidthDp.toPx() }
            val cardHpx = with(density) { if (window.isMinimized) 50.dp.toPx() else (bodyHeightDp + 52.dp).toPx() }

            val initialX = when {
                window.isMinimized -> (maxW - cardWpx - 14f).coerceAtLeast(10f)
                windows.size == 1 -> (maxW - cardWpx) / 2f
                layoutPreset == LayoutPresetKind.STACK_TOP_BOTTOM -> (maxW - cardWpx) / 2f
                index == 0 -> 14f
                else -> (maxW - cardWpx - 14f).coerceAtLeast(14f)
            }
            val initialY = when {
                window.isMinimized -> maxH * (0.28f + index * 0.14f)
                windows.size == 1 -> maxH * 0.28f
                layoutPreset == LayoutPresetKind.STACK_TOP_BOTTOM && index == 0 -> maxH * 0.18f
                layoutPreset == LayoutPresetKind.STACK_TOP_BOTTOM -> maxH * 0.44f
                else -> maxH * 0.26f
            }

            DraggableFloatingWindowCard(
                window = window,
                cardWidth = cardWidthDp,
                bodyHeight = bodyHeightDp,
                initialX = initialX,
                initialY = initialY,
                maxBoundX = (maxW - cardWpx - 8f).coerceAtLeast(8f),
                maxBoundY = (maxH - cardHpx - 90f).coerceAtLeast(60f),
                isPlayingMusic = isPlayingMusic,
                onTogglePlay = onTogglePlay,
                onToggleMinimize = { onToggleMinimize(window.id) },
                onToggleSize = { onToggleSize(window.id) },
                onCloseTask = { onCloseTask(window.id) },
                onOpenNativeFreeform = { onOpenNativeFreeform(window.app) },
                onResizeDelta = { dw, dh -> onResizeDelta(window.id, dw, dh) },
            )
        }
    }
}

@Composable
private fun DraggableFloatingWindowCard(
    window: FloatingWindowItem,
    cardWidth: androidx.compose.ui.unit.Dp,
    bodyHeight: androidx.compose.ui.unit.Dp,
    initialX: Float,
    initialY: Float,
    maxBoundX: Float,
    maxBoundY: Float,
    isPlayingMusic: Boolean,
    onTogglePlay: () -> Unit,
    onToggleMinimize: () -> Unit,
    onToggleSize: () -> Unit,
    onCloseTask: () -> Unit,
    onOpenNativeFreeform: () -> Unit,
    onResizeDelta: (Float, Float) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val offsetX = remember(window.id, initialX) { Animatable(initialX) }
    var offsetY by remember(window.id, initialY) { mutableFloatStateOf(initialY) }

    Box(
        modifier = Modifier.offset { IntOffset(offsetX.value.roundToInt(), offsetY.roundToInt()) },
    ) {
        FloatingWindowCardContent(
            window = window,
            cardWidth = cardWidth,
            cardBodyHeight = bodyHeight,
            isPlayingMusic = isPlayingMusic,
            onTogglePlay = onTogglePlay,
            onToggleMinimize = onToggleMinimize,
            onToggleSize = onToggleSize,
            onCloseTask = onCloseTask,
            onOpenNativeFreeform = onOpenNativeFreeform,
            onResizeDelta = onResizeDelta,
            onDragDelta = { dx, dy ->
                offsetY = (offsetY + dy).coerceIn(60f, maxBoundY)
                scope.launch {
                    offsetX.snapTo((offsetX.value + dx).coerceIn(8f, maxBoundX))
                }
            },
            onDragEnd = {
                val curX = offsetX.value
                val snapTarget = when {
                    curX < 44f -> 8f
                    curX > maxBoundX - 36f -> maxBoundX
                    else -> curX
                }
                if (snapTarget != curX) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        offsetX.animateTo(
                            targetValue = snapTarget,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                        )
                    }
                }
            },
        )
    }
}

@Composable
fun FloatingEdgeBubbleDock(
    visible: Boolean,
    isSummoned: Boolean,
    dockApps: List<AppKind>,
    bubbiMood: BubbiMood,
    tapNonce: Int,
    animationSpeed: Float,
    onSetSummoned: (Boolean) -> Unit,
    onLaunchApp: (AppKind) -> Unit,
    modifier: Modifier = Modifier,
    dockShortcuts: List<DockShortcutItem> = emptyList(),
    onLaunchShortcut: ((DockShortcutItem) -> Unit)? = null,
) {
    if (!visible) return

    val accent = LocalStudioAccent.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isDraggingHandle by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val edgePadPx = with(density) { 10.dp.toPx() }
        val handleSizePx = with(density) { 46.dp.toPx() }
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val maxX = screenWidthPx - handleSizePx - edgePadPx
        val maxY = with(density) { maxHeight.toPx() } - with(density) { 160.dp.toPx() }
        val minY = with(density) { 120.dp.toPx() }

        val animX = remember { Animatable(maxX) }
        var offsetY by remember { mutableFloatStateOf(maxY * 0.56f) }
        var isRightSide by remember { mutableStateOf(true) }

        LaunchedEffect(maxX, isRightSide) {
            if (!isDraggingHandle) {
                animX.snapTo(if (isRightSide) maxX else edgePadPx)
            }
        }

        // Tap anywhere outside while summoned to tuck the Bubble Dock back to the slim edge bar
        if (isSummoned) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        onSetSummoned(false)
                    }
            )
        }

        // Sleek flush-edge handle tab when tucked so it never covers card chevrons
        if (!isSummoned) {
            val edgeWidthPx = with(density) { 18.dp.toPx() }
            val edgeOffsetX = if (isRightSide) (screenWidthPx - edgeWidthPx).roundToInt() else 0
            Box(
                modifier = Modifier
                    .offset { IntOffset(edgeOffsetX, (offsetY - with(density) { 10.dp.toPx() }).roundToInt()) }
                    .size(width = 18.dp, height = 68.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetSummoned(true)
                    }
                    .pointerInput(isRightSide) {
                        var triggered = false
                        detectHorizontalDragGestures(
                            onDragStart = { triggered = false },
                            onHorizontalDrag = { change, dragAmount ->
                                val inward = if (isRightSide) dragAmount < -5f else dragAmount > 5f
                                if (inward && !triggered) {
                                    triggered = true
                                    change.consume()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetSummoned(true)
                                }
                            },
                        )
                    }
                    .testTag("floating_edge_bubble_dock"),
                contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(width = 4.dp, height = 46.dp)
                        .shadow(10.dp, CircleShape, ambientColor = accent.glow, spotColor = accent.primary)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    accent.primary.copy(alpha = 0.72f),
                                    AccentCyan.copy(alpha = 0.92f),
                                    accent.glow.copy(alpha = 0.72f),
                                )
                            )
                        )
                )
            }
        }

        // Summoned Floating Bubbi Bubble + Draggable Anchor
        AnimatedVisibility(
            visible = isSummoned,
            enter = fadeIn() + scaleIn(initialScale = 0.72f),
            exit = fadeOut() + scaleOut(targetScale = 0.72f),
            modifier = Modifier
                .offset { IntOffset(animX.value.roundToInt(), offsetY.roundToInt()) },
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(18.dp, CircleShape, ambientColor = accent.glow, spotColor = accent.primary)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1B2342), Color(0xFF0A0D1B))
                        )
                    )
                    .border(1.2.dp, accent.primary.copy(alpha = 0.78f), CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetSummoned(false)
                    }
                    .pointerInput(maxX, maxY, minY) {
                        detectDragGestures(
                            onDragStart = { isDraggingHandle = true },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                offsetY = (offsetY + dragAmount.y).coerceIn(minY, maxY)
                                scope.launch {
                                    animX.snapTo((animX.value + dragAmount.x).coerceIn(edgePadPx, maxX))
                                }
                            },
                            onDragEnd = {
                                isDraggingHandle = false
                                val snapRight = animX.value > (maxX + edgePadPx) / 2f
                                isRightSide = snapRight
                                val targetX = if (snapRight) maxX else edgePadPx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    animX.animateTo(
                                        targetValue = targetX,
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
                                    )
                                }
                            },
                            onDragCancel = { isDraggingHandle = false },
                        )
                    }
                    .testTag("floating_edge_bubble_dock"),
                contentAlignment = Alignment.Center,
            ) {
                BubbiOrbMascot(
                    mood = bubbiMood,
                    tapNonce = tapNonce,
                    isPlayingMusic = false,
                    animationSpeed = animationSpeed,
                    size = 34.dp,
                )
            }
        }

        // Inward Expanding Shortcut Tray anchored beside the summoned handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, (offsetY - with(density) { 4.dp.toPx() }).roundToInt()) }
                .padding(
                    start = if (!isRightSide) 62.dp else 12.dp,
                    end = if (isRightSide) 62.dp else 12.dp,
                ),
            contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            AnimatedVisibility(
                visible = isSummoned && !isDraggingHandle,
                enter = fadeIn() + expandHorizontally(
                    expandFrom = if (isRightSide) Alignment.End else Alignment.Start
                ),
                exit = fadeOut() + shrinkHorizontally(
                    shrinkTowards = if (isRightSide) Alignment.End else Alignment.Start
                ),
            ) {
                Row(
                    modifier = Modifier
                        .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = accent.glow)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xEC12172D))
                        .border(1.dp, accent.primary.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val shortcuts = dockShortcuts.ifEmpty {
                        dockApps.map { DockShortcutItem("app_${it.name}", it.title, it.packageName.ifBlank { null }, it) }
                    }
                    shortcuts.take(5).forEach { shortcut ->
                        DockShortcutBadge(
                            shortcut = shortcut,
                            size = 38.dp,
                            cornerRadius = 11.dp,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (onLaunchShortcut != null) {
                                    onLaunchShortcut(shortcut)
                                } else if (shortcut.appKind != null) {
                                    onLaunchApp(shortcut.appKind)
                                }
                                onSetSummoned(false)
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BubbleProModalHost(
    state: BubbleProUiState,
    viewModel: BubbleProViewModel,
) {
    if (state.activeModal == ActiveModal.NONE) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = LocalStudioAccent.current

    ModalBottomSheet(
        onDismissRequest = viewModel::dismissModal,
        sheetState = sheetState,
        containerColor = CosmicBgMid,
        contentColor = TextPrimary,
    ) {
        val sheetScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(sheetScroll)
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (state.activeModal) {
                ActiveModal.QUICK_CONTROLS -> {
                    ModalTitle("Quick Controls", "Instant multitasking actions")
                    QuickToggleRow("Floating Bubble Engine", state.bubbleActive, viewModel::toggleBubbleActive)
                    QuickToggleRow("Dynamic Island Hub", state.islandActive, viewModel::toggleIslandActive)
                    QuickToggleRow("Auto-Hide Island (Spotify/Media)", state.autoHideIslandWhenIdle, viewModel::toggleAutoHideIslandWhenIdle)
                    QuickToggleRow("Bubble Dock Overlay", state.bubbleDockEnabled, viewModel::toggleBubbleDock)
                    QuickToggleRow("Open Installed Phone Apps (Freeform)", state.preferNativeFloatingApps, viewModel::togglePreferNativeFloatingApps)
                    Button(
                        onClick = {
                            viewModel.clearAllFloatingWindows()
                            viewModel.dismissModal()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Clear Active Floating Windows (${state.activeWindows.size})")
                    }
                }

                ActiveModal.COMPATIBILITY -> {
                    val modalContext = LocalContext.current
                    ModalTitle("Device Compatibility", "Android Multitasking Readiness")
                    listOf(
                        "Floating Window Overlay API" to if (state.overlayPermissionGranted) "Granted" else "Needs Permission",
                        "Android Freeform Multi-Window" to if (state.freeformWindowSupported) "Dev On (OEM Dependent)" else "Needs Dev Toggle",
                        "Dynamic Island Safe Insets" to "Calibrated",
                        "Spring Physics Engine (120Hz)" to "Enabled",
                    ).forEach { (feature, status) ->
                        BubbleGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(feature, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
                                Text(
                                    status,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (status == "Needs Dev Toggle" || status == "Needs Permission") Color(0xFFFBBF24) else AccentMint,
                                )
                            }
                        }
                    }
                    if (!state.freeformWindowSupported) {
                        Button(
                            onClick = { viewModel.openDeveloperFreeformSettings(modalContext) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Enable Freeform in Developer Options")
                        }
                    } else {
                        BubbleGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Freeform Launch Width: ${(state.freeformWidthFraction * 100).roundToInt()}% • Height: ${(state.freeformHeightFraction * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                    color = Color.White,
                                )
                                Slider(
                                    value = state.freeformWidthFraction,
                                    onValueChange = { viewModel.updateFreeformBounds(it, state.freeformHeightFraction) },
                                    valueRange = 0.45f..0.96f,
                                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan),
                                )
                                Slider(
                                    value = state.freeformHeightFraction,
                                    onValueChange = { viewModel.updateFreeformBounds(state.freeformWidthFraction, it) },
                                    valueRange = 0.35f..0.88f,
                                    colors = SliderDefaults.colors(thumbColor = accent.primary, activeTrackColor = accent.primary),
                                )
                                Text(
                                    text = "Note: On Infinix XOS / some Android skins, external apps ignore 3rd-party Freeform bounds or resizing after launch unless opened from the phone Smart Panel. Switch off 'Open Installed Phone Apps' for Mini Overlay Cards with drag-to-resize edges.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }

                ActiveModal.EDIT_FAVORITES -> {
                    val modalContext = LocalContext.current
                    var appFilter by remember { mutableStateOf("") }
                    ModalTitle("Favorite Floating Apps", "Pick up to 6 apps from your phone or built-in tools")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        state.customFavoriteShortcuts.forEach { fav ->
                            Box(contentAlignment = Alignment.TopEnd) {
                                DockShortcutBadge(
                                    shortcut = fav,
                                    size = 44.dp,
                                    cornerRadius = 12.dp,
                                    onClick = {
                                        viewModel.launchDockShortcut(modalContext, fav)
                                        viewModel.dismissModal()
                                    },
                                )
                                if (state.customFavoriteShortcuts.size > 1) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444))
                                            .clickable {
                                                if (fav.appKind != null) {
                                                    viewModel.toggleFavoriteApp(fav.appKind)
                                                } else if (!fav.packageName.isNullOrBlank()) {
                                                    viewModel.toggleInstalledAppInFavorites(
                                                        com.example.model.InstalledAppInfo(fav.packageName, fav.label, null)
                                                    )
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${fav.label}",
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        placeholder = { Text("Search installed apps...", color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val listScroll = rememberScrollState()
                    val filteredInstalled = state.installedApps.filter {
                        appFilter.isBlank() || it.label.contains(appFilter, ignoreCase = true)
                    }
                    val builtInTools = AppKind.entries.filter { kind ->
                        (appFilter.isBlank() || kind.title.contains(appFilter, ignoreCase = true)) &&
                            state.installedApps.none { it.matchingAppKind == kind }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(listScroll),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        builtInTools.forEach { app ->
                            val isFav = state.customFavoriteShortcuts.any { it.appKind == app }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = if (isFav) 0.12f else 0.06f))
                                    .clickable { viewModel.toggleFavoriteApp(app) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppShortcutTile(app = app, size = 36.dp, cornerRadius = 10.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Built-in Tool", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                if (isFav) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = AccentMint)
                                }
                            }
                        }

                        filteredInstalled.forEach { appInfo ->
                            val favId = if (appInfo.matchingAppKind != null) {
                                "app_${appInfo.matchingAppKind.name}"
                            } else {
                                "pkg_${appInfo.packageName}"
                            }
                            val isFav = state.customFavoriteShortcuts.any { it.id == favId }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = if (isFav) 0.12f else 0.06f))
                                    .clickable { viewModel.toggleInstalledAppInFavorites(appInfo) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (appInfo.matchingAppKind != null) {
                                    AppShortcutTile(app = appInfo.matchingAppKind, size = 36.dp, cornerRadius = 10.dp)
                                } else {
                                    PackageAppIconBadge(packageName = appInfo.packageName, label = appInfo.label, size = 36.dp, cornerRadius = 10.dp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(appInfo.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(appInfo.packageName, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (isFav) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = AccentMint)
                                }
                            }
                        }
                    }
                }

                ActiveModal.ADD_FLOATING_APP -> {
                    val modalContext = LocalContext.current
                    var appFilter by remember { mutableStateOf("") }
                    ModalTitle("Add Floating Window", "Tap any phone app to open it in Floating Window")

                    OutlinedTextField(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        placeholder = { Text("Search installed phone apps...", color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val listScroll = rememberScrollState()
                    val filteredInstalled = state.installedApps.filter {
                        appFilter.isBlank() || it.label.contains(appFilter, ignoreCase = true)
                    }
                    val builtInTools = AppKind.entries.filter { kind ->
                        (appFilter.isBlank() || kind.title.contains(appFilter, ignoreCase = true)) &&
                            state.installedApps.none { it.matchingAppKind == kind }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(listScroll),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        builtInTools.forEach { app ->
                            val isActive = state.activeWindows.any { it.app == app && it.customPackageName.isNullOrBlank() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = if (isActive) 0.12f else 0.06f))
                                    .clickable {
                                        viewModel.launchSmartApp(modalContext, app)
                                        viewModel.dismissModal()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppShortcutTile(app = app, size = 38.dp, cornerRadius = 11.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Built-in Floating Pad", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Text(
                                    text = if (isActive) "Active" else "Float",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isActive) AccentMint else AccentCyan,
                                )
                            }
                        }

                        filteredInstalled.forEach { appInfo ->
                            val isActive = state.activeWindows.any { it.customPackageName == appInfo.packageName }
                            val isFav = state.customFavoriteShortcuts.any {
                                it.packageName == appInfo.packageName ||
                                    (appInfo.matchingAppKind != null && it.appKind == appInfo.matchingAppKind)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = if (isActive) 0.12f else 0.06f))
                                    .clickable {
                                        viewModel.launchInstalledAppAsFloating(modalContext, appInfo)
                                        viewModel.dismissModal()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (appInfo.matchingAppKind != null) {
                                    AppShortcutTile(app = appInfo.matchingAppKind, size = 38.dp, cornerRadius = 11.dp)
                                } else {
                                    PackageAppIconBadge(packageName = appInfo.packageName, label = appInfo.label, size = 38.dp, cornerRadius = 11.dp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(appInfo.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Installed Phone App", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = if (isFav) "Pinned" else "Pin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isFav) AccentMint else TextSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable { viewModel.toggleInstalledAppInFavorites(appInfo) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Float",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AccentCyan,
                                )
                            }
                        }
                    }
                }

                ActiveModal.ADD_DOCK_APP -> {
                    val modalContext = LocalContext.current
                    var appFilter by remember { mutableStateOf("") }
                    ModalTitle("Edge Bubble Dock Picker", "Pin up to 5 Android apps or tap Float to open now")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        state.customDockShortcuts.forEach { pinned ->
                            Box(contentAlignment = Alignment.TopEnd) {
                                DockShortcutBadge(
                                    shortcut = pinned,
                                    size = 44.dp,
                                    cornerRadius = 12.dp,
                                    onClick = {
                                        if (state.customDockShortcuts.size > 1) {
                                            viewModel.removeDockShortcut(pinned.id)
                                        }
                                    },
                                )
                                if (state.customDockShortcuts.size > 1) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444))
                                            .clickable { viewModel.removeDockShortcut(pinned.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${pinned.label}",
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        placeholder = { Text("Search installed apps...", color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val listScroll = rememberScrollState()
                    val filteredInstalled = state.installedApps.filter {
                        appFilter.isBlank() || it.label.contains(appFilter, ignoreCase = true)
                    }
                    val builtInTools = AppKind.entries.filter { kind ->
                        (appFilter.isBlank() || kind.title.contains(appFilter, ignoreCase = true)) &&
                            state.installedApps.none { it.matchingAppKind == kind }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(listScroll),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        builtInTools.forEach { app ->
                            val isPinned = state.customDockShortcuts.any { it.appKind == app }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = if (isPinned) 0.12f else 0.06f))
                                    .clickable {
                                        if (isPinned) viewModel.removeDockShortcut("app_${app.name}")
                                        else viewModel.addAppToDock(app)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppShortcutTile(app = app, size = 36.dp, cornerRadius = 10.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Floating Mini Window", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Text(
                                    text = "Float",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AccentCyan,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable {
                                            viewModel.launchSmartApp(modalContext, app)
                                            viewModel.dismissModal()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                if (isPinned) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Pinned", tint = AccentMint)
                                }
                            }
                        }

                        filteredInstalled.forEach { appInfo ->
                            val shortcutId = if (appInfo.matchingAppKind != null) {
                                "app_${appInfo.matchingAppKind.name}"
                            } else {
                                "pkg_${appInfo.packageName}"
                            }
                            val isPinned = state.customDockShortcuts.any { it.id == shortcutId }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = if (isPinned) 0.12f else 0.06f))
                                    .clickable { viewModel.toggleInstalledAppInDock(appInfo) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (appInfo.matchingAppKind != null) {
                                    AppShortcutTile(app = appInfo.matchingAppKind, size = 36.dp, cornerRadius = 10.dp)
                                } else {
                                    PackageAppIconBadge(packageName = appInfo.packageName, label = appInfo.label, size = 36.dp, cornerRadius = 10.dp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(appInfo.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (appInfo.matchingAppKind != null) "Installed App + Mini Pad" else appInfo.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "Float",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AccentCyan,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable {
                                            viewModel.launchInstalledAppAsFloating(modalContext, appInfo)
                                            viewModel.dismissModal()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                if (isPinned) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Pinned", tint = AccentMint)
                                }
                            }
                        }
                    }
                }

                ActiveModal.GESTURE_MAPPING -> {
                    ModalTitle("Gesture Mapping", "Tap or Double-Tap the Dynamic Island to test")
                    val actions = listOf("Expand Dynamic Island", "Cycle Bubbi Expression", "Toggle Music Playback", "Toggle Floating Dock")
                    Text("Double-Tap Action: ${state.doubleTapGestureAction}", color = AccentCyan, style = MaterialTheme.typography.bodyMedium)
                    actions.forEach { action ->
                        val selected = state.doubleTapGestureAction == action
                        BubbleGlassCard(
                            highlighted = selected,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = { viewModel.updateGestures(state.tapGestureAction, action, state.longPressGestureAction) },
                        ) {
                            Text(action, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                ActiveModal.NOTIFICATIONS_PREVIEW -> {
                    ModalTitle("Island Notifications", "Tap any alert to test it live on Dynamic Island")
                    listOf(
                        Triple("Discord • #design-lab", "New mockup feedback ready", "Discord Alert"),
                        Triple("Calendar • Focus Block", "Starts in 15 minutes", "Focus in 15m"),
                        Triple("Battery Guard", "78% • Optimal thermal state", "Battery 78%"),
                    ).forEach { (title, body, islandShort) ->
                        BubbleGlassCard(
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                viewModel.showIslandToast(islandShort)
                                viewModel.dismissModal()
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                Text(
                                    text = "Ping Island",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = AccentCyan,
                                )
                            }
                        }
                    }
                }

                ActiveModal.ADD_WORKSPACE -> {
                    var name by remember { mutableStateOf("") }
                    var subtitle by remember { mutableStateOf("") }
                    ModalTitle("New Workspace", "Group floating apps & layouts")
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Goal / Subtitle") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { viewModel.addCustomWorkspace(name, subtitle) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Create Workspace")
                    }
                }

                ActiveModal.CUSTOM_THEME_PICKER -> {
                    ModalTitle("Theme Studio", "Pick a preset or craft a custom cosmic aura")
                    StudioThemeOptions.forEachIndexed { index, option ->
                        BubbleGlassCard(
                            highlighted = index == state.selectedThemeIndex,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = { viewModel.selectThemePreset(index) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(option.primary, option.secondary)))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(option.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                        }
                    }

                    val previewCustom = customStudioThemeFromHue(state.customThemeHue)
                    BubbleGlassCard(
                        highlighted = state.selectedThemeIndex == -1,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(previewCustom.primary, previewCustom.secondary)))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Custom Hue (${state.customThemeHue.roundToInt()}°)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Slider(
                                value = state.customThemeHue,
                                onValueChange = viewModel::setCustomThemeHue,
                                valueRange = 0f..360f,
                                colors = SliderDefaults.colors(
                                    thumbColor = previewCustom.primary,
                                    activeTrackColor = previewCustom.primary,
                                ),
                            )
                        }
                    }
                }

                ActiveModal.STUDIO_BUBBLE_CUSTOM -> {
                    ModalTitle("Bubble & Window Size", "Mini card scale: ${(state.bubbleSizeScale * 100).roundToInt()}%")
                    Slider(
                        value = state.bubbleSizeScale,
                        onValueChange = viewModel::updateBubbleScale,
                        valueRange = 0.85f..1.15f,
                        colors = SliderDefaults.colors(thumbColor = accent.primary, activeTrackColor = accent.primary),
                    )
                    Text(
                        text = "Freeform Launch Width: ${(state.freeformWidthFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    Slider(
                        value = state.freeformWidthFraction,
                        onValueChange = { viewModel.updateFreeformBounds(it, state.freeformHeightFraction) },
                        valueRange = 0.45f..0.96f,
                        colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan),
                    )
                    Text(
                        text = "Freeform Launch Height: ${(state.freeformHeightFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    Slider(
                        value = state.freeformHeightFraction,
                        onValueChange = { viewModel.updateFreeformBounds(state.freeformWidthFraction, it) },
                        valueRange = 0.35f..0.88f,
                        colors = SliderDefaults.colors(thumbColor = AccentMint, activeTrackColor = AccentMint),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Triple("Narrow", 0.58f, 0.52f),
                            Triple("Standard", 0.78f, 0.56f),
                            Triple("Wide", 0.92f, 0.68f),
                        ).forEach { (label, wf, hf) ->
                            OutlinedButton(
                                onClick = { viewModel.updateFreeformBounds(wf, hf) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(label, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Text(
                        text = "Tip: Drag the right edge or bottom-right corner of any Mini Overlay window to resize width & height live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                ActiveModal.STUDIO_ANIMATION -> {
                    ModalTitle("Animation Studio", "Spring motion speed: ${"%.1fx".format(state.animationSpeed)}")
                    Slider(
                        value = state.animationSpeed,
                        onValueChange = viewModel::updateAnimationSpeed,
                        valueRange = 0.5f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = accent.primary, activeTrackColor = accent.primary),
                    )
                }

                ActiveModal.STUDIO_ICON_PACKS -> {
                    ModalTitle("Icon Packs", "Select bubble icon mask")
                    listOf("Squircle", "Cosmic Circle", "Rounded Box").forEach { shapeName ->
                        BubbleGlassCard(
                            highlighted = state.selectedIconShape == shapeName,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                viewModel.updateIconShape(shapeName)
                                viewModel.dismissModal()
                            },
                        ) {
                            Text(shapeName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }

                ActiveModal.STUDIO_LAYOUT_PRESETS -> {
                    ModalTitle("Layout Presets", "Choose default split configuration")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LayoutPresetKind.entries.forEach { preset ->
                            LayoutPresetWireframeCard(
                                preset = preset,
                                selected = state.selectedLayoutPreset == preset,
                                accentColor = accent.primary,
                                onClick = {
                                    viewModel.selectLayoutPreset(preset)
                                    viewModel.dismissModal()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                ActiveModal.ISLAND_PLACEMENT -> {
                    val modalContext = LocalContext.current
                    val cutoutStatus = if (state.detectedCenterCutoutWidthDp > 0f) {
                        "Center camera detected (${state.detectedCenterCutoutWidthDp.roundToInt()}dp • top ${state.detectedCutoutBottomDp.roundToInt()}dp)"
                    } else {
                        "Safe status inset: ${state.detectedSafeTopDp.roundToInt()}dp"
                    }
                    ModalTitle("Camera Cutout & Position", cutoutStatus)

                    IslandPlacementMode.entries.forEach { mode ->
                        val selected = state.islandPlacementMode == mode
                        BubbleGlassCard(
                            highlighted = selected,
                            cornerRadius = 15.dp,
                            contentPadding = PaddingValues(13.dp),
                            onClick = { viewModel.selectIslandPlacementMode(mode) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = AccentMint)
                                }
                            }
                        }
                    }

                    QuickToggleRow(
                        label = "Auto-Hide Island When Idle",
                        checked = state.autoHideIslandWhenIdle,
                        onToggle = viewModel::toggleAutoHideIslandWhenIdle,
                    )

                    QuickToggleRow(
                        label = "Suppress Competing System Popups",
                        checked = state.exclusiveIslandMode,
                        onToggle = viewModel::toggleExclusiveIslandMode,
                    )

                    BubbleGlassCard(
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(13.dp),
                        onClick = { viewModel.openOemDynamicIslandSettings(modalContext) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Disable ${state.detectedOemIslandFeatureName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Android prevents apps from altering OEM system rings silently — tap to turn off phone built-in island in Settings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AccentCyan,
                            )
                        }
                    }

                    Text(
                        text = "Horizontal Offset: ${state.islandOffsetXDp.roundToInt()}dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    Slider(
                        value = state.islandOffsetXDp,
                        onValueChange = { viewModel.updateIslandOffsets(it, state.islandOffsetYDp) },
                        valueRange = -80f..80f,
                        colors = SliderDefaults.colors(thumbColor = accent.primary, activeTrackColor = accent.primary),
                    )

                    Text(
                        text = "Vertical Offset: ${state.islandOffsetYDp.roundToInt()}dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    Slider(
                        value = state.islandOffsetYDp,
                        onValueChange = { viewModel.updateIslandOffsets(state.islandOffsetXDp, it) },
                        valueRange = -30f..70f,
                        colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan),
                    )

                    OutlinedButton(
                        onClick = viewModel::resetIslandOffsets,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Reset Camera Alignment", color = TextPrimary)
                    }
                }

                ActiveModal.SETTINGS_DETAIL -> {
                    when (state.settingsDetailTitle) {
                        "Permissions" -> {
                            val modalContext = LocalContext.current
                            ModalTitle("System Permissions", "Required to float Dynamic Island & Windows across Android")
                            BubbleGlassCard(
                                highlighted = state.overlayPermissionGranted,
                                cornerRadius = 15.dp,
                                contentPadding = PaddingValues(13.dp),
                                onClick = { viewModel.openOverlayPermissionSettings(modalContext) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Display Over Other Apps", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(
                                            text = if (state.overlayPermissionGranted) "Active • Floating across all Android apps" else "Tap to grant Android overlay permission",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (state.overlayPermissionGranted) AccentMint else AccentCyan,
                                        )
                                    }
                                    Text(
                                        text = if (state.overlayPermissionGranted) "Manage" else "Grant",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                            BubbleGlassCard(
                                highlighted = state.notificationAccessEnabled,
                                cornerRadius = 15.dp,
                                contentPadding = PaddingValues(13.dp),
                                onClick = { viewModel.openNotificationAccessSettings(modalContext) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Notification Island Bridge", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(
                                            text = if (state.notificationAccessEnabled) "Connected • Live alerts mirror to Island" else "Tap to bridge system notifications to Island",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (state.notificationAccessEnabled) AccentMint else TextSecondary,
                                        )
                                    }
                                    Text(
                                        text = if (state.notificationAccessEnabled) "Connected" else "Enable",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AccentCyan,
                                    )
                                }
                            }
                            QuickToggleRow(
                                label = "Auto-Hide Island When Idle",
                                checked = state.autoHideIslandWhenIdle,
                                onToggle = viewModel::toggleAutoHideIslandWhenIdle,
                            )
                            QuickToggleRow(
                                label = "Suppress Competing System Popups",
                                checked = state.exclusiveIslandMode,
                                onToggle = viewModel::toggleExclusiveIslandMode,
                            )
                            BubbleGlassCard(
                                cornerRadius = 15.dp,
                                contentPadding = PaddingValues(13.dp),
                                onClick = { viewModel.openOemDynamicIslandSettings(modalContext) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Disable ${state.detectedOemIslandFeatureName}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(
                                            text = "Turn off phone built-in Dynamic Bar / Magic Ring in Settings to avoid overlap",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    Text(
                                        text = "Settings",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AccentCyan,
                                    )
                                }
                            }
                            QuickToggleRow(
                                label = "Open Installed Phone Apps (Freeform)",
                                checked = state.preferNativeFloatingApps,
                                onToggle = viewModel::togglePreferNativeFloatingApps,
                            )
                            BubbleGlassCard(
                                highlighted = state.freeformWindowSupported,
                                cornerRadius = 15.dp,
                                contentPadding = PaddingValues(13.dp),
                                onClick = { viewModel.openDeveloperFreeformSettings(modalContext) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Android Freeform Multi-Window", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(
                                            text = if (state.freeformWindowSupported) {
                                                "Dev Toggle On • Reboot phone or use OEM Smart Panel if apps still launch fullscreen"
                                            } else {
                                                "Tap to enable 'Freeform windows' in Developer Options"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (state.freeformWindowSupported) AccentMint else TextSecondary,
                                        )
                                    }
                                    Text(
                                        text = if (state.freeformWindowSupported) "Open" else "Setup",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AccentCyan,
                                    )
                                }
                            }
                            QuickToggleRow(
                                label = "Accessibility Gesture Engine",
                                checked = state.accessibilityServiceEnabled,
                                onToggle = viewModel::toggleAccessibilityService,
                            )
                            QuickToggleRow(
                                label = "Auto-Start Overlay on Boot",
                                checked = state.autoStartOnBoot,
                                onToggle = viewModel::toggleAutoStartOnBoot,
                            )
                        }

                        "Battery", "Battery Optimization" -> {
                            ModalTitle("Battery Optimization", "Current battery: 78% • 1h 20m remaining")
                            listOf(
                                "Turbo 120Hz" to "Max spring responsiveness & live shaders",
                                "Balanced" to "Adaptive refresh rate with cosmic idle sleep",
                                "Eco Sleep" to "Reduced motion & lower overlay polling",
                            ).forEach { (mode, desc) ->
                                val selected = state.batteryProfile == mode
                                BubbleGlassCard(
                                    highlighted = selected,
                                    cornerRadius = 15.dp,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = { viewModel.setBatteryProfile(mode) },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mode, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = AccentMint)
                                        }
                                    }
                                }
                            }
                        }

                        "Privacy" -> {
                            ModalTitle("Privacy & Security", "Zero tracking • On-device multitasking")
                            QuickToggleRow(
                                label = "Shield Floating Previews",
                                checked = state.privacyShieldEnabled,
                                onToggle = viewModel::togglePrivacyShield,
                            )
                            BubbleGlassCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AccentMint)
                                    Text(
                                        text = "No cloud account required. All Workspace profiles, dock apps, and theme presets stay strictly on your device.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }

                        "Backup & Restore" -> {
                            ModalTitle("Backup & Restore", state.lastBackupLabel)
                            BubbleGlassCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Local Profile Snapshot", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = "Workspace: ${state.activeWorkspace.name} • Layout: ${state.selectedLayoutPreset.title} • Dock Apps: ${state.dockApps.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            Button(
                                onClick = viewModel::createBackupSnapshot,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Save Local Snapshot")
                            }
                            OutlinedButton(
                                onClick = viewModel::restoreDefaults,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Restore Default Settings", color = TextPrimary)
                            }
                        }

                        "Accessibility" -> {
                            ModalTitle("Accessibility", "Comfort, motion & visual clarity")
                            QuickToggleRow(
                                label = "Reduced Motion (0.5x Spring)",
                                checked = state.reducedMotionEnabled,
                                onToggle = viewModel::toggleReducedMotion,
                            )
                            QuickToggleRow(
                                label = "High Contrast Glass Borders",
                                checked = state.highContrastGlass,
                                onToggle = viewModel::toggleHighContrastGlass,
                            )
                        }

                        else -> {
                            ModalTitle(state.settingsDetailTitle.ifEmpty { "About Bubble Pro" }, "Version 1.0.0 • Build 120Hz")
                            BubbleGlassCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Cosmic Multitasking Engine",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AccentCyan,
                                    )
                                    Text(
                                        text = "Built with Jetpack Compose spring physics, live Dynamic Island lyric sync, magnetic edge dock, and adaptive glassmorphic layers.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                ActiveModal.BUBBLE_PRO_PREMIUM -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_bubbi_mascot),
                            contentDescription = "Bubble Pro",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                        Column {
                            Text("BUBBLE PRO", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text("More Control. More Freedom.", style = MaterialTheme.typography.bodyMedium, color = AccentCyan)
                        }
                    }
                    listOf(
                        Icons.Rounded.Diamond to "Premium Glassmorphism",
                        Icons.Rounded.Bolt to "Native Android Multitasking",
                        Icons.Rounded.Shield to "Strong Privacy — No Account Required",
                        Icons.Rounded.AllInclusive to "Lifetime Ownership — One-Time Purchase",
                    ).forEach { (icon, text) ->
                        BubbleGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(icon, contentDescription = null, tint = AccentCyan)
                                Text(text, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                        }
                    }
                }

                ActiveModal.NONE -> Unit
            }
        }
    }
}

@Composable
private fun ModalTitle(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun QuickToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val accent = LocalStudioAccent.current
    BubbleGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
            )
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent.primary),
            )
        }
    }
}
