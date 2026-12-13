package com.example.ui.components

import android.os.Build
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.model.FloatingWindowItem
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
    onDismiss: (String) -> Unit,
    onCloseTask: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (windows.isEmpty()) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }

        windows.take(2).forEachIndexed { index, window ->
            val cardWidthDp = if (windows.size == 2 && layoutPreset != LayoutPresetKind.STACK_TOP_BOTTOM) {
                (176 * sizeScale.coerceIn(0.85f, 1.15f)).dp
            } else {
                (260 * sizeScale.coerceIn(0.85f, 1.15f)).dp
            }
            val cardWpx = with(density) { cardWidthDp.toPx() }
            val cardHpx = with(density) { 178.dp.toPx() }

            val initialX = when {
                windows.size == 1 -> (maxW - cardWpx) / 2f
                layoutPreset == LayoutPresetKind.STACK_TOP_BOTTOM -> (maxW - cardWpx) / 2f
                index == 0 -> 14f
                else -> (maxW - cardWpx - 14f).coerceAtLeast(14f)
            }
            val initialY = when {
                windows.size == 1 -> maxH * 0.28f
                layoutPreset == LayoutPresetKind.STACK_TOP_BOTTOM && index == 0 -> maxH * 0.18f
                layoutPreset == LayoutPresetKind.STACK_TOP_BOTTOM -> maxH * 0.44f
                else -> maxH * 0.26f
            }

            DraggableFloatingWindowCard(
                window = window,
                cardWidth = cardWidthDp,
                initialX = initialX,
                initialY = initialY,
                maxBoundX = (maxW - cardWpx - 8f).coerceAtLeast(8f),
                maxBoundY = (maxH - cardHpx - 90f).coerceAtLeast(60f),
                isPlayingMusic = isPlayingMusic,
                onTogglePlay = onTogglePlay,
                onDismiss = { onDismiss(window.id) },
                onCloseTask = { onCloseTask(window.id) },
            )
        }
    }
}

@Composable
private fun DraggableFloatingWindowCard(
    window: FloatingWindowItem,
    cardWidth: androidx.compose.ui.unit.Dp,
    initialX: Float,
    initialY: Float,
    maxBoundX: Float,
    maxBoundY: Float,
    isPlayingMusic: Boolean,
    onTogglePlay: () -> Unit,
    onDismiss: () -> Unit,
    onCloseTask: () -> Unit,
) {
    val accent = LocalStudioAccent.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val offsetX = remember(window.id, initialX) { Animatable(initialX) }
    var offsetY by remember(window.id, initialY) { mutableFloatStateOf(initialY) }
    var isDragging by remember(window.id) { mutableStateOf(false) }
    var ytPlaying by remember(window.id) { mutableStateOf(true) }
    var chromeTabIndex by remember(window.id) { mutableIntStateOf(0) }
    var translucentGlass by remember(window.id) { mutableStateOf(false) }

    val glassTop = if (translucentGlass) Color(0xBD1B2340) else Color(0xF51B2340)
    val glassBottom = if (translucentGlass) Color(0xBA0E1325) else Color(0xF50E1325)

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.value.roundToInt(), offsetY.roundToInt()) }
            .width(cardWidth)
            .shadow(
                elevation = if (isDragging) 30.dp else 22.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = if (isDragging) AccentCyan else accent.glow,
                spotColor = accent.primary,
            )
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(glassTop, glassBottom)
                )
            )
            .border(
                width = if (isDragging) 1.6.dp else 1.2.dp,
                color = if (isDragging) AccentCyan.copy(alpha = 0.85f) else accent.primary.copy(alpha = 0.58f),
                shape = RoundedCornerShape(22.dp),
            )
            .pointerInput(window.id, maxBoundX, maxBoundY) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragEnd = {
                        isDragging = false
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
                    onDragCancel = { isDragging = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offsetY = (offsetY + dragAmount.y).coerceIn(60f, maxBoundY)
                        scope.launch {
                            offsetX.snapTo((offsetX.value + dragAmount.x).coerceIn(8f, maxBoundX))
                        }
                    },
                )
            },
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    AppShortcutTile(app = window.app, size = 24.dp, cornerRadius = 7.dp)
                    Text(
                        text = window.app.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                        color = TextPrimary,
                        maxLines = 1,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            translucentGlass = !translucentGlass
                        },
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Opacity,
                            contentDescription = "Toggle Glass Opacity",
                            tint = if (translucentGlass) AccentCyan else TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Minimize Overlay",
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    IconButton(onClick = onCloseTask, modifier = Modifier.size(26.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Floating Window",
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
            Text(
                text = window.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF080C18))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
            ) {
                when (window.app) {
                    AppKind.YOUTUBE -> {
                        Image(
                            painter = painterResource(id = R.drawable.img_floating_preview),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.28f))
                                .clickable { ytPlaying = !ytPlaying },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (ytPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Toggle Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.64f)
                                .height(3.dp)
                                .background(Color(0xFFFF2424))
                        )
                    }

                    AppKind.SPOTIFY -> {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_album_good_days),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Good Days",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                    color = TextPrimary,
                                    maxLines = 1,
                                )
                                GlowingWaveform(
                                    isAnimating = isPlayingMusic,
                                    barCount = 6,
                                    maxBarHeight = 16.dp,
                                    modifier = Modifier.width(46.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1ED760))
                                    .clickable(onClick = onTogglePlay),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlayingMusic) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Toggle Spotify",
                                    tint = Color(0xFF0A1016),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    AppKind.CHROME -> {
                        val tabs = listOf("Compose", "Design", "Docs")
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                tabs.forEachIndexed { idx, label ->
                                    val selected = idx == chromeTabIndex
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (selected) accent.primary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f))
                                            .clickable { chromeTabIndex = idx }
                                            .padding(horizontal = 7.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = "https://bubble.pro/${tabs[chromeTabIndex].lowercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    AppKind.CALCULATOR -> {
                        var calcDisplay by remember(window.id) { mutableStateOf("0") }
                        var storedOperand by remember(window.id) { mutableStateOf<Double?>(null) }
                        var pendingOp by remember(window.id) { mutableStateOf<String?>(null) }
                        var startNew by remember(window.id) { mutableStateOf(true) }

                        fun pressKey(key: String) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            when (key) {
                                "C" -> {
                                    calcDisplay = "0"
                                    storedOperand = null
                                    pendingOp = null
                                    startNew = true
                                }
                                "+", "-", "×", "÷" -> {
                                    // Evaluate any pending operation first so
                                    // 2+3+4= computes (2+3)+4 instead of dropping work.
                                    val currentValue = calcDisplay.replace(',', '.').toDoubleOrNull() ?: 0.0
                                    val left = storedOperand
                                    storedOperand = if (left != null && pendingOp != null && !startNew) {
                                        when (pendingOp) {
                                            "+" -> left + currentValue
                                            "-" -> left - currentValue
                                            "×" -> left * currentValue
                                            "÷" -> if (currentValue != 0.0) left / currentValue else 0.0
                                            else -> currentValue
                                        }
                                    } else {
                                        currentValue
                                    }
                                    pendingOp = key
                                    startNew = true
                                }
                                "=" -> {
                                    val left = storedOperand
                                    val right = calcDisplay.toDoubleOrNull()
                                    if (left != null && right != null && pendingOp != null) {
                                        val res = when (pendingOp) {
                                            "+" -> left + right
                                            "-" -> left - right
                                            "×" -> left * right
                                            "÷" -> if (right != 0.0) left / right else 0.0
                                            else -> right
                                        }
                                        calcDisplay = if (res % 1.0 == 0.0) res.toLong().toString() else String.format(java.util.Locale.US, "%.2f", res)
                                        storedOperand = null
                                        pendingOp = null
                                        startNew = true
                                    }
                                }
                                else -> {
                                    calcDisplay = if (startNew || calcDisplay == "0") key else (calcDisplay + key).take(10)
                                    startNew = false
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = pendingOp ?: "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = AccentCyan,
                                )
                                Text(
                                    text = calcDisplay,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                )
                            }
                            listOf(
                                listOf("7", "8", "9", "÷"),
                                listOf("4", "5", "6", "×"),
                                listOf("1", "2", "3", "-"),
                                listOf("C", "0", "=", "+"),
                            ).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    row.forEach { key ->
                                        val isOp = key in listOf("÷", "×", "-", "+", "=")
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    when {
                                                        key == "=" -> accent.primary.copy(alpha = 0.78f)
                                                        isOp -> accent.primary.copy(alpha = 0.28f)
                                                        key == "C" -> Color(0x33EF4444)
                                                        else -> Color.White.copy(alpha = 0.08f)
                                                    }
                                                )
                                                .clickable { pressKey(key) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = TextPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AppKind.NOTES -> {
                        val checklist = remember(window.id) {
                            mutableStateListOf(
                                "Sync Island lyrics" to true,
                                "Test 120Hz spring" to false,
                                "Ship cosmic glass" to false,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "Quick Checklist",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = Color(0xFFFBBF24),
                            )
                            checklist.forEachIndexed { idx, (task, done) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color.White.copy(alpha = if (done) 0.04f else 0.08f))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            checklist[idx] = task to !done
                                        }
                                        .padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(if (done) AccentMint else Color.Transparent)
                                            .border(1.dp, if (done) AccentMint else TextSecondary, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (done) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(9.dp))
                                        }
                                    }
                                    Text(
                                        text = task,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        color = if (done) TextSecondary else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    AppKind.MAPS -> {
                        var ecoRoute by remember(window.id) { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(color = Color(0xFF0A1424))
                                // Subtle grid
                                val step = 20.dp.toPx()
                                var x = 0f
                                while (x < size.width) {
                                    drawLine(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                    x += step
                                }
                                var y = 0f
                                while (y < size.height) {
                                    drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                    y += step
                                }
                                val routePath = Path().apply {
                                    moveTo(size.width * 0.14f, size.height * 0.78f)
                                    quadraticTo(
                                        size.width * if (ecoRoute) 0.35f else 0.55f,
                                        size.height * if (ecoRoute) 0.25f else 0.70f,
                                        size.width * 0.84f,
                                        size.height * 0.26f,
                                    )
                                }
                                drawPath(
                                    path = routePath,
                                    color = if (ecoRoute) AccentMint else AccentCyan,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                                )
                                drawCircle(AccentCyan, radius = 5.dp.toPx(), center = Offset(size.width * 0.14f, size.height * 0.78f))
                                drawCircle(Color(0xFFF472B6), radius = 5.dp.toPx(), center = Offset(size.width * 0.84f, size.height * 0.26f))
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(7.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xD80A0F1F))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        ecoRoute = !ecoRoute
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (ecoRoute) "15 min • Eco" else "12 min • Fastest",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = if (ecoRoute) AccentMint else AccentCyan,
                                )
                                Text(
                                    text = "Switch",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TextSecondary,
                                )
                            }
                        }
                    }

                    AppKind.DISCORD, AppKind.TELEGRAM -> {
                        var lastReply by remember(window.id) {
                            mutableStateOf(
                                if (window.app == AppKind.DISCORD) "Preview — buka Discord asli dari tile untuk chat nyata"
                                else "Preview — buka ${window.app.title} asli dari tile"
                            )
                        }
                        val quickReplies = listOf("On it!", "Looks great", "Synced")
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(window.app.accentColor.copy(alpha = 0.22f))
                                    .border(1.dp, window.app.accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = lastReply,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                quickReplies.forEach { reply ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color.White.copy(alpha = 0.09f))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                lastReply = "You: $reply"
                                            }
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = reply,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = AccentCyan,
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
                    dockApps.take(4).forEach { app ->
                        AppShortcutTile(
                            app = app,
                            size = 38.dp,
                            cornerRadius = 11.dp,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLaunchApp(app)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (state.activeModal) {
                ActiveModal.QUICK_CONTROLS -> {
                    ModalTitle("Quick Controls", "Instant multitasking actions")
                    QuickToggleRow("Floating Bubble Engine", state.bubbleActive, viewModel::toggleBubbleActive)
                    QuickToggleRow("Dynamic Island Hub", state.islandActive, viewModel::toggleIslandActive)
                    QuickToggleRow("Bubble Dock Overlay", state.bubbleDockEnabled, viewModel::toggleBubbleDock)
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
                    OutlinedButton(
                        onClick = { viewModel.toggleOverlayPermission() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = when {
                                state.overlayServiceRunning -> "Floating Bubble (Atas Aplikasi Lain): AKTIF — Ketuk untuk Matikan"
                                state.overlayPermissionGranted -> "Floating Bubble: Izin Ada — Ketuk untuk Aktifkan"
                                else -> "Floating Bubble: Beri Izin Overlay di Pengaturan"
                            },
                            color = TextPrimary,
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.openModal(ActiveModal.ASK_BUBBI) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = if (state.geminiConfigured) "Ask Bubbi — Gemini (AI asli)" else "Ask Bubbi — Gemini (belum ada API key)",
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = "Sumber musik: ${state.musicSourceLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                ActiveModal.ASK_BUBBI -> {
                    ModalTitle("Ask Bubbi — Gemini", "Jawaban dari Google Gemini API (bukan jawaban palsu)")
                    if (!state.geminiConfigured) {
                        Text(
                            text = "GEMINI_API_KEY belum ada di .env. Buat file .env di root proyek berisi:\nGEMINI_API_KEY=<key Anda>\nlalu rebuild. Selama belum dikonfigurasi, fitur ini nonaktif secara jujur.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    OutlinedTextField(
                        value = state.geminiQuestion,
                        onValueChange = viewModel::updateGeminiQuestion,
                        label = { Text("Tulis pertanyaan...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = AccentCyan,
                            unfocusedLabelColor = TextSecondary,
                        ),
                    )
                    Button(
                        onClick = viewModel::askGemini,
                        enabled = !state.geminiLoading && state.geminiQuestion.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(if (state.geminiLoading) "Menghubungi Gemini..." else "Kirim ke Gemini")
                    }
                    if (state.geminiAnswer.isNotBlank()) {
                        BubbleGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                            Text(state.geminiAnswer, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        }
                    }
                }

                ActiveModal.COMPATIBILITY -> {
                    ModalTitle("Device Compatibility", "Android Multitasking Readiness")
                    listOf(
                        "Floating Window Overlay API" to when {
                            state.overlayServiceRunning -> "Running — bubble nyata di atas aplikasi lain"
                            state.overlayPermissionGranted -> "Izin diberikan — bubble siap jalan"
                            else -> "Belum diberikan (ketuk Permissions di Settings)"
                        },
                        "Android Version" to "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE ?: "?"})",
                        "RAM (used / total)" to state.ramUsageLabel,
                        "Free Storage" to state.freeStorageLabel,
                        "Battery" to if (state.batteryPercent < 0) "--%" else {
                            "${state.batteryPercent}%" + if (state.isCharging) " • Charging" else ""
                        },
                        "Notification Island Bridge" to if (state.notificationAccessEnabled) {
                            "Aktif — ${state.capturedNotifications.size} notifikasi asli tertangkap"
                        } else {
                            "Belum diberikan (Notification Access)"
                        },
                        "Accessibility Gesture Engine" to if (state.accessibilityServiceEnabled) {
                            "Aktif di Pengaturan sistem"
                        } else {
                            "Belum diberikan (Accessibility)"
                        },
                    ).forEach { (feature, status) ->
                        BubbleGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(feature, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text(status, style = MaterialTheme.typography.labelMedium, color = AccentMint)
                            }
                        }
                    }
                }

                ActiveModal.EDIT_FAVORITES -> {
                    ModalTitle("Edit Favorites", "Choose quick launch apps")
                    AppKind.entries.forEach { app ->
                        val isFav = app in state.favoriteApps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable { viewModel.toggleFavoriteApp(app) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppShortcutTile(app = app, size = 36.dp, cornerRadius = 10.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(app.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            if (isFav) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = AccentMint)
                            }
                        }
                    }
                }

                ActiveModal.ADD_DOCK_APP -> {
                    ModalTitle("Add to Bubble Dock", "Select an app shortcut")
                    AppKind.entries.filterNot { it in state.dockApps }.ifEmpty { AppKind.entries }.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable { viewModel.addAppToDock(app) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppShortcutTile(app = app, size = 36.dp, cornerRadius = 10.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(app.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                    }
                }

                ActiveModal.GESTURE_MAPPING -> {
                    ModalTitle("Gesture Mapping", "Ketuk kartu untuk rotasi aksi; uji langsung di Dynamic Island")
                    val actions = listOf("Expand Dynamic Island", "Cycle Bubbi Expression", "Toggle Music Playback", "Toggle Floating Dock")
                    fun nextAction(current: String): String =
                        actions[(actions.indexOf(current).coerceAtLeast(0) + 1) % actions.size]
                    val gestureRows = listOf(
                        Triple("Tap", state.tapGestureAction) {
                            viewModel.updateGestures(nextAction(state.tapGestureAction), state.doubleTapGestureAction, state.longPressGestureAction)
                        },
                        Triple("Double-Tap", state.doubleTapGestureAction) {
                            viewModel.updateGestures(state.tapGestureAction, nextAction(state.doubleTapGestureAction), state.longPressGestureAction)
                        },
                        Triple("Long-Press", state.longPressGestureAction) {
                            viewModel.updateGestures(state.tapGestureAction, state.doubleTapGestureAction, nextAction(state.longPressGestureAction))
                        },
                    )
                    gestureRows.forEach { (gesture, currentAction, onCycle) ->
                        BubbleGlassCard(
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = onCycle,
                        ) {
                            Column {
                                Text(gesture, style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                                Text(currentAction, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                Text("Ketuk untuk aksi berikutnya", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }

                ActiveModal.NOTIFICATIONS_PREVIEW -> {
                    ModalTitle(
                        "Island Notifications",
                        if (state.notificationAccessEnabled) {
                            "Notifikasi asli yang tertangkap listener perangkat ini"
                        } else {
                            "Aktifkan Notification Access agar notifikasi asli tertangkap"
                        },
                    )
                    if (state.capturedNotifications.isEmpty()) {
                        Text(
                            text = if (state.notificationAccessEnabled) {
                                "Belum ada notifikasi tertangkap sesi ini. Kirim notifikasi apa pun (chat/email) lalu kembali ke sini — daftar diperbarui dari NotificationListenerService asli."
                            } else {
                                "Notification Access belum diberikan. Buka Settings → Permissions → Notification Island Bridge, aktifkan Bubble Pro, lalu kembali."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    state.capturedNotifications.forEach { notification ->
                        val timeLabel = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                            .format(java.util.Date(notification.timeMillis))
                        BubbleGlassCard(
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                viewModel.showIslandToast(notification.title.take(40))
                                viewModel.dismissModal()
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${notification.title} • $timeLabel",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(notification.text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text(
                                        notification.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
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
                    ModalTitle("Bubble Customization", "Floating window scale: ${(state.bubbleSizeScale * 100).roundToInt()}%")
                    Slider(
                        value = state.bubbleSizeScale,
                        onValueChange = viewModel::updateBubbleScale,
                        valueRange = 0.85f..1.15f,
                        colors = SliderDefaults.colors(thumbColor = accent.primary, activeTrackColor = accent.primary),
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

                ActiveModal.SETTINGS_DETAIL -> {
                    when (state.settingsDetailTitle) {
                        "Permissions" -> {
                            ModalTitle("System Permissions", "Native multitasking & live Dynamic Island routing")
                            QuickToggleRow(
                                label = "Display Over Other Apps (Floating Bubble)",
                                checked = state.overlayServiceRunning,
                                onToggle = viewModel::toggleOverlayPermission,
                            )
                            Text(
                                text = if (state.overlayPermissionGranted) {
                                    "Izin overlay diberikan sistem. Toggle menjalankan/mematikan service bubble nyata."
                                } else {
                                    "Izin belum diberikan — toggle membuka Pengaturan sistem."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            QuickToggleRow(
                                label = "Accessibility Gesture Engine",
                                checked = state.accessibilityServiceEnabled,
                                onToggle = viewModel::toggleAccessibilityService,
                            )
                            QuickToggleRow(
                                label = "Notification Island Bridge",
                                checked = state.notificationAccessEnabled,
                                onToggle = viewModel::toggleNotificationAccess,
                            )
                        }

                        "Battery", "Battery Optimization" -> {
                            ModalTitle(
                                "Battery Optimization",
                                if (state.batteryPercent < 0) "Baterai: --%" else {
                                    "Baterai asli: ${state.batteryPercent}%" +
                                        if (state.isCharging) " • Charging" else "" +
                                        " • RAM ${state.ramUsageLabel} • Storage ${state.freeStorageLabel}"
                                },
                            )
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
            Text(label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent.primary),
            )
        }
    }
}
