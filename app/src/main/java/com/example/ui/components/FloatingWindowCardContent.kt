package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AppKind
import com.example.model.FloatingWindowItem
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FloatingWindowCardContent(
    window: FloatingWindowItem,
    cardWidth: Dp,
    cardBodyHeight: Dp,
    isPlayingMusic: Boolean,
    onTogglePlay: () -> Unit,
    onToggleMinimize: () -> Unit,
    onToggleSize: () -> Unit,
    onCloseTask: () -> Unit,
    onOpenNativeFreeform: (() -> Unit)? = null,
    onRequestKeyboardFocus: ((Boolean) -> Unit)? = null,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float, Float) -> Unit = { _, _ -> },
    onDragEnd: () -> Unit = {},
    onResizeDelta: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accent = LocalStudioAccent.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    if (window.isMinimized) {
        // Minimized floating bubble head — stays out of the way and taps open immediately
        Box(
            modifier = modifier
                .size(50.dp)
                .shadow(16.dp, CircleShape, ambientColor = window.app.accentColor, spotColor = accent.primary)
                .clip(CircleShape)
                .background(Color(0xEE11162B))
                .border(1.5.dp, window.app.accentColor.copy(alpha = 0.85f), CircleShape)
                .pointerInput(window.id) {
                    detectDragGestures(
                        onDragStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDragStart()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDragDelta(dragAmount.x, dragAmount.y)
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                    )
                }
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleMinimize()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (!window.customPackageName.isNullOrBlank()) {
                PackageAppIconBadge(
                    packageName = window.customPackageName,
                    label = window.displayTitle,
                    size = 34.dp,
                    cornerRadius = 10.dp,
                )
            } else {
                AppShortcutTile(app = window.app, size = 34.dp, cornerRadius = 10.dp)
            }
        }
        return
    }

    var isDragging by remember(window.id) { mutableStateOf(false) }
    var isResizing by remember(window.id) { mutableStateOf(false) }
    var translucentGlass by remember(window.id) { mutableStateOf(false) }
    var ytPlaying by remember(window.id) { mutableStateOf(true) }
    var useLiveWeb by remember(window.id) {
        mutableStateOf(window.app == AppKind.CHROME && window.customPackageName.isNullOrBlank())
    }
    var keyboardFocused by remember(window.id) { mutableStateOf(false) }

    val glassTop = if (translucentGlass) Color(0xBA1B2340) else Color(0xF51B2340)
    val glassBottom = if (translucentGlass) Color(0xB50E1325) else Color(0xF50E1325)

    Box(
        modifier = modifier
            .width(cardWidth)
            .shadow(
                elevation = if (isDragging || isResizing) 30.dp else 22.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = if (isDragging || isResizing) AccentCyan else accent.glow,
                spotColor = accent.primary,
            )
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
            .border(
                width = if (isDragging || isResizing) 1.6.dp else 1.2.dp,
                color = if (isDragging || isResizing) AccentCyan.copy(alpha = 0.85f) else accent.primary.copy(alpha = 0.58f),
                shape = RoundedCornerShape(22.dp),
            ),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Top Bar — acts as drag handle for moving the floating window anywhere on Android
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(window.id) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDragStart()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.x, dragAmount.y)
                            },
                            onDragEnd = {
                                isDragging = false
                                onDragEnd()
                            },
                            onDragCancel = {
                                isDragging = false
                                onDragEnd()
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (!window.customPackageName.isNullOrBlank()) {
                        PackageAppIconBadge(
                            packageName = window.customPackageName,
                            label = window.displayTitle,
                            size = 24.dp,
                            cornerRadius = 7.dp,
                        )
                    } else {
                        AppShortcutTile(app = window.app, size = 24.dp, cornerRadius = 7.dp)
                    }
                    Text(
                        text = window.displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(1.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (window.app.defaultWebUrl != null) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                useLiveWeb = !useLiveWeb
                                if (!useLiveWeb && keyboardFocused) {
                                    keyboardFocused = false
                                    onRequestKeyboardFocus?.invoke(false)
                                }
                            },
                            modifier = Modifier.size(25.dp),
                        ) {
                            Icon(
                                imageVector = if (useLiveWeb) Icons.Rounded.Widgets else Icons.Rounded.Language,
                                contentDescription = if (useLiveWeb) "Switch to Mini Pad" else "Switch to Live Web",
                                tint = if (useLiveWeb) AccentCyan else TextSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    if (onRequestKeyboardFocus != null) {
                        IconButton(
                            onClick = {
                                keyboardFocused = !keyboardFocused
                                onRequestKeyboardFocus(keyboardFocused)
                            },
                            modifier = Modifier.size(25.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Keyboard,
                                contentDescription = "Toggle Keyboard Input",
                                tint = if (keyboardFocused) AccentMint else TextSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            translucentGlass = !translucentGlass
                        },
                        modifier = Modifier.size(25.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Opacity,
                            contentDescription = "Toggle Glass Opacity",
                            tint = if (translucentGlass) AccentCyan else TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSize()
                        },
                        modifier = Modifier.size(25.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = "Resize Floating Window",
                            tint = if (window.isLarge) AccentCyan else TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (onOpenNativeFreeform != null && !window.launchPackage.isNullOrBlank()) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenNativeFreeform()
                            },
                            modifier = Modifier.size(25.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Pop Native App Multi-Window",
                                tint = TextSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (keyboardFocused) {
                                keyboardFocused = false
                                onRequestKeyboardFocus?.invoke(false)
                            }
                            onToggleMinimize()
                        },
                        modifier = Modifier.size(25.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Minimize,
                            contentDescription = "Minimize to Bubble",
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (keyboardFocused) {
                                keyboardFocused = false
                                onRequestKeyboardFocus?.invoke(false)
                            }
                            onCloseTask()
                        },
                        modifier = Modifier.size(25.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Floating Window",
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardBodyHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF080C18))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
            ) {
                val defaultUrl = window.app.defaultWebUrl
                if (useLiveWeb && defaultUrl != null) {
                    FloatingLiveWebPanel(
                        windowId = window.id,
                        initialUrl = defaultUrl,
                        onFocusUrlInput = { focused ->
                            keyboardFocused = focused
                            onRequestKeyboardFocus?.invoke(focused)
                        },
                    )
                } else {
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
                                    .background(Color.Black.copy(alpha = 0.34f))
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
                            if (onOpenNativeFreeform != null) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xDD111827))
                                        .border(1.dp, AccentCyan.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                                        .clickable { onOpenNativeFreeform() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open YouTube App",
                                        tint = AccentCyan,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Open App",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White,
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
                            if (!window.customPackageName.isNullOrBlank()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        PackageAppIconBadge(
                                            packageName = window.customPackageName,
                                            label = window.displayTitle,
                                            size = 44.dp,
                                            cornerRadius = 12.dp,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = window.displayTitle,
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "Game-Safe Mini Overlay",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AccentCyan,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.10f))
                                                .clickable { useLiveWeb = true }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Mini Web",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = TextPrimary,
                                            )
                                        }
                                        if (onOpenNativeFreeform != null) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(accent.primary.copy(alpha = 0.85f))
                                                    .clickable { onOpenNativeFreeform() }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "Open App",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                FloatingLiveWebPanel(
                                    windowId = window.id,
                                    initialUrl = "https://www.google.com",
                                    onFocusUrlInput = { focused ->
                                        keyboardFocused = focused
                                        onRequestKeyboardFocus?.invoke(focused)
                                    },
                                )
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
                                        storedOperand = calcDisplay.toDoubleOrNull() ?: 0.0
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
                                            calcDisplay = if (res % 1.0 == 0.0) res.toLong().toString() else "%.2f".format(res)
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
                                    "Floating overlay ready" to false,
                                    "Test multitasking" to false,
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
                                    if (window.app == AppKind.DISCORD) "New mockup feedback ready!"
                                    else "Syncing workspace preset"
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

        if (onResizeDelta != null) {
            // Right-edge dedicated horizontal width resize handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 18.dp, height = 62.dp)
                    .pointerInput(window.id) {
                        detectDragGestures(
                            onDragStart = {
                                isResizing = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = dragAmount.x / density.density
                                onResizeDelta(dxDp, 0f)
                            },
                            onDragEnd = { isResizing = false },
                            onDragCancel = { isResizing = false },
                        )
                    },
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .padding(end = 3.dp)
                        .size(width = 3.5.dp, height = 30.dp)
                        .clip(CircleShape)
                        .background(
                            if (isResizing) AccentCyan else AccentCyan.copy(alpha = 0.60f)
                        )
                )
            }

            // Bottom-right diagonal corner resize grip (width + height)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(34.dp)
                    .pointerInput(window.id) {
                        detectDragGestures(
                            onDragStart = {
                                isResizing = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = dragAmount.x / density.density
                                val dyDp = dragAmount.y / density.density
                                onResizeDelta(dxDp, dyDp)
                            },
                            onDragEnd = { isResizing = false },
                            onDragCancel = { isResizing = false },
                        )
                    }
                    .padding(6.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 2.4.dp.toPx()
                    val pad = 1.dp.toPx()
                    val path = Path().apply {
                        moveTo(size.width * 0.2f, size.height - pad)
                        quadraticTo(
                            size.width - pad,
                            size.height - pad,
                            size.width - pad,
                            size.height * 0.2f,
                        )
                    }
                    drawPath(
                        path = path,
                        color = if (isResizing) Color.White else AccentCyan.copy(alpha = 0.9f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
            }

            if (isResizing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xE60B1022))
                        .border(1.dp, AccentCyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${cardWidth.value.toInt()} × ${cardBodyHeight.value.toInt()} dp",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = AccentCyan,
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun FloatingLiveWebPanel(
    windowId: String,
    initialUrl: String,
    onFocusUrlInput: (Boolean) -> Unit,
) {
    var addressText by remember(windowId, initialUrl) { mutableStateOf(initialUrl) }
    var webViewRef by remember(windowId) { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF12182D))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { webViewRef?.takeIf { it.canGoBack() }?.goBack() },
                modifier = Modifier.size(22.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextSecondary,
                    modifier = Modifier.size(13.dp),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onFocusUrlInput(true) }
                    .padding(horizontal = 7.dp, vertical = 4.dp),
            ) {
                BasicTextField(
                    value = addressText,
                    onValueChange = { addressText = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = AccentCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(AccentCyan),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            IconButton(
                onClick = {
                    val trimmed = addressText.trim()
                    val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                        trimmed
                    } else {
                        "https://$trimmed"
                    }
                    addressText = normalized
                    onFocusUrlInput(false)
                    webViewRef?.loadUrl(normalized)
                },
                modifier = Modifier.size(22.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Go / Reload",
                    tint = AccentCyan,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                addressText = url
                                return false // Keep inside floating window!
                            }
                            return true // Prevent jumping to full-screen external app
                        }
                    }
                    loadUrl(initialUrl)
                    webViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}
