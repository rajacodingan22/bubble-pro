package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.model.BubbleProUiState
import com.example.model.DockShortcutItem
import com.example.model.FloatingWindowItem
import com.example.runtime.BubbleRuntimeController
import com.example.runtime.detectDisplayCutoutMetrics
import com.example.runtime.resolveSystemIslandOffsetDp
import com.example.ui.components.BubbiOrbMascot
import com.example.ui.components.DockShortcutBadge
import com.example.ui.components.FloatingWindowCardContent
import com.example.ui.components.InteractiveDynamicIsland
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.BubbleProTheme
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.StudioThemeOptions
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.customStudioThemeFromHue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class BubbleOverlayService :
    Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private lateinit var controller: BubbleRuntimeController

    private var islandView: ComposeView? = null
    private var islandParams: WindowManager.LayoutParams? = null

    private var dockView: ComposeView? = null
    private var dockParams: WindowManager.LayoutParams? = null
    private var dockRightSide = true
    private var dockYFraction = 0.46f
    private var dockOffsetY = 0
    private var isDraggingDock = false

    private data class FloatingHost(
        val id: String,
        val view: ComposeView,
        val params: WindowManager.LayoutParams,
        val itemState: MutableState<FloatingWindowItem>,
    )

    private val floatingHosts = linkedMapOf<String, FloatingHost>()

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        controller = BubbleRuntimeController.getInstance(applicationContext)
        val (_, screenH) = screenSizePx()
        dockOffsetY = computeDockY(screenH)

        createNotificationChannel()
        startForegroundSafely()

        if (!Settings.canDrawOverlays(this)) {
            controller.setSystemOverlayRunning(false)
            stopSelf()
            return
        }

        controller.setSystemOverlayRunning(true)
        refreshCutoutMetrics()

        lifecycleScope.launch {
            controller.uiState.collectLatest { state ->
                if (!Settings.canDrawOverlays(this@BubbleOverlayService)) {
                    controller.setSystemOverlayRunning(false)
                    stopSelf()
                    return@collectLatest
                }
                if (!state.islandActive && !state.bubbleActive) {
                    controller.setSystemOverlayRunning(false)
                    stopSelf()
                    return@collectLatest
                }
                syncIslandOverlay(state)
                syncDockOverlay(state)
                syncFloatingWindows(state)
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val (screenW, screenH) = screenSizePx()
        dockOffsetY = computeDockY(screenH)
        dockParams?.let { cur ->
            cur.y = dockOffsetY
            runCatching { windowManager.updateViewLayout(dockView, cur) }
        }
        floatingHosts.values.forEach { host ->
            val maxX = (screenW - dpToPx(120)).coerceAtLeast(dpToPx(16))
            val maxY = (screenH - dpToPx(84)).coerceAtLeast(dpToPx(24))
            host.params.x = host.params.x.coerceIn(0, maxX)
            host.params.y = host.params.y.coerceIn(dpToPx(16), maxY)
            runCatching { windowManager.updateViewLayout(host.view, host.params) }
        }
        refreshCutoutMetrics()
    }

    private fun computeDockY(screenH: Int): Int {
        val minY = dpToPx(40)
        val maxY = (screenH - dpToPx(96)).coerceAtLeast(minY)
        return (screenH * dockYFraction).roundToInt().coerceIn(minY, maxY)
    }

    private fun refreshCutoutMetrics(rootInsets: android.view.WindowInsets? = islandView?.rootWindowInsets) {
        val metrics = detectDisplayCutoutMetrics(this, rootInsets)
        controller.updateDisplayCutoutMetrics(
            safeTopDp = metrics.safeTopDp,
            cutoutTopDp = metrics.cutoutTopDp,
            cutoutBottomDp = metrics.cutoutBottomDp,
            cutoutCenterOffsetXDp = metrics.cutoutCenterOffsetXDp,
            centerCutoutWidthDp = metrics.centerCutoutWidthDp,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            controller.setSystemOverlayRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundSafely()
        return START_STICKY
    }

    override fun onDestroy() {
        removeIslandOverlay()
        removeDockOverlay()
        floatingHosts.values.toList().forEach { host ->
            removeComposeOverlayView(host.view)
        }
        floatingHosts.clear()

        if (::controller.isInitialized) {
            controller.setSystemOverlayRunning(false)
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafely() {
        val notification = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Keeps Dynamic Island and Floating Windows active across Android"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openHubIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openHubIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, BubbleOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Bubble Pro Overlay Active")
            .setContentText("Dynamic Island & Floating Windows are live over Android")
            .setContentIntent(openPending)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Open Hub", openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun baseOverlayFlags(focusable: Boolean = false): Int {
        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        if (!focusable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        return flags
    }

    private fun WindowManager.LayoutParams.applyImmersiveCutoutMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun createServiceComposeView(content: @Composable () -> Unit): ComposeView {
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@BubbleOverlayService)
            setViewTreeViewModelStoreOwner(this@BubbleOverlayService)
            setViewTreeSavedStateRegistryOwner(this@BubbleOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val state by controller.uiState.collectAsStateWithLifecycle()
                val accentOption = if (state.selectedThemeIndex == -1) {
                    customStudioThemeFromHue(state.customThemeHue)
                } else {
                    StudioThemeOptions.getOrElse(state.selectedThemeIndex) { StudioThemeOptions.first() }
                }
                BubbleProTheme(
                    accentOption = accentOption,
                    iconShape = state.selectedIconShape,
                    highContrastGlass = state.highContrastGlass,
                ) {
                    content()
                }
            }
        }
    }

    private fun removeComposeOverlayView(view: ComposeView?) {
        if (view == null) return
        runCatching {
            view.disposeComposition()
            if (view.isAttachedToWindow) {
                windowManager.removeViewImmediate(view)
            }
        }
    }

    private fun syncIslandOverlay(state: BubbleProUiState) {
        if (!state.shouldShowSystemIsland) {
            removeIslandOverlay()
            return
        }
        val (targetXDp, targetYDp) = resolveSystemIslandOffsetDp(state)
        val targetXPx = dpToPx(targetXDp.roundToInt())
        val targetYPx = dpToPx(targetYDp.roundToInt())

        if (islandView != null) {
            islandParams?.let { cur ->
                if (cur.x != targetXPx || cur.y != targetYPx) {
                    cur.x = targetXPx
                    cur.y = targetYPx
                    runCatching { windowManager.updateViewLayout(islandView, cur) }
                }
            }
            return
        }

        val (screenW, _) = screenSizePx()
        val screenWidthDp = (screenW / resources.displayMetrics.density).dp
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            baseOverlayFlags() or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = targetXPx
            y = targetYPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val view = createServiceComposeView {
            val liveState by controller.uiState.collectAsStateWithLifecycle()
            InteractiveDynamicIsland(
                state = liveState,
                onToggleExpanded = controller::toggleIslandExpanded,
                onSetExpanded = controller::setIslandExpanded,
                onTapMascot = controller::interactWithBubbiMascot,
                onSelectMood = controller::setBubbiMood,
                onTogglePlay = controller::togglePlayPause,
                onNextTrack = controller::nextTrack,
                onPrevTrack = controller::previousTrack,
                onSeekTrack = controller::seekTrackTo,
                onSeekToLyric = controller::seekToLyricLine,
                onExecuteGesture = controller::executeMappedGesture,
                onTogglePreferExternalMedia = controller::togglePreferExternalMedia,
                applyStatusBarPadding = false,
                maxAvailableWidthDp = (screenWidthDp - 16.dp).coerceAtLeast(240.dp),
            )
        }.apply {
            setOnApplyWindowInsetsListener { _, insets ->
                refreshCutoutMetrics(insets)
                insets
            }
        }

        runCatching {
            windowManager.addView(view, params)
            islandView = view
            islandParams = params
            view.requestApplyInsets()
        }
    }

    private fun removeIslandOverlay() {
        removeComposeOverlayView(islandView)
        islandView = null
        islandParams = null
    }

    private fun syncDockOverlay(state: BubbleProUiState) {
        val showDock = state.bubbleActive && state.bubbleDockEnabled
        if (!showDock) {
            removeDockOverlay()
            return
        }

        if (dockView == null) {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                baseOverlayFlags(),
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or (if (dockRightSide) Gravity.END else Gravity.START)
                x = if (state.isDockSummoned) dpToPx(8) else 0
                y = dockOffsetY
                applyImmersiveCutoutMode()
            }

            val view = createServiceComposeView {
                val liveState by controller.uiState.collectAsStateWithLifecycle()
                SystemEdgeDockContent(
                    state = liveState,
                    isRightSide = dockRightSide,
                    onSetSummoned = { summoned ->
                        controller.summonBubbleDock(summoned)
                    },
                    onToggleOverlayMode = {
                        controller.togglePreferNativeFloatingApps()
                    },
                    onLaunchShortcut = { shortcut ->
                        controller.launchDockShortcut(this@BubbleOverlayService, shortcut)
                        controller.summonBubbleDock(false)
                    },
                    onTuckedVerticalDrag = { dy ->
                        val (_, screenH) = screenSizePx()
                        val minY = dpToPx(40)
                        val maxY = (screenH - dpToPx(96)).coerceAtLeast(minY)
                        dockOffsetY = (dockOffsetY + dy.roundToInt()).coerceIn(minY, maxY)
                        dockYFraction = (dockOffsetY.toFloat() / screenH.coerceAtLeast(1)).coerceIn(0.1f, 0.88f)
                        dockParams?.let { cur ->
                            cur.y = dockOffsetY
                            runCatching { windowManager.updateViewLayout(dockView, cur) }
                        }
                    },
                    onDragStart = {
                        isDraggingDock = true
                        val cur = dockParams ?: return@SystemEdgeDockContent
                        val (screenW, _) = screenSizePx()
                        val viewWidth = dockView?.width?.takeIf { it > 0 } ?: dpToPx(56)
                        cur.gravity = Gravity.TOP or Gravity.START
                        cur.x = if (dockRightSide) (screenW - viewWidth - cur.x).coerceAtLeast(0) else cur.x
                        runCatching { windowManager.updateViewLayout(dockView, cur) }
                    },
                    onDragDelta = { dx, dy ->
                        val cur = dockParams ?: return@SystemEdgeDockContent
                        val (screenW, screenH) = screenSizePx()
                        val viewWidth = dockView?.width?.takeIf { it > 0 } ?: dpToPx(56)
                        val minY = dpToPx(40)
                        val maxY = (screenH - dpToPx(96)).coerceAtLeast(minY)
                        cur.x = (cur.x + dx.roundToInt()).coerceIn(0, (screenW - viewWidth).coerceAtLeast(0))
                        dockOffsetY = (dockOffsetY + dy.roundToInt()).coerceIn(minY, maxY)
                        dockYFraction = (dockOffsetY.toFloat() / screenH.coerceAtLeast(1)).coerceIn(0.1f, 0.88f)
                        cur.y = dockOffsetY
                        runCatching { windowManager.updateViewLayout(dockView, cur) }
                    },
                    onDragEnd = {
                        isDraggingDock = false
                        val cur = dockParams ?: return@SystemEdgeDockContent
                        val (screenW, _) = screenSizePx()
                        val viewWidth = dockView?.width?.takeIf { it > 0 } ?: dpToPx(56)
                        dockRightSide = (cur.x + viewWidth / 2) > (screenW / 2)
                        cur.gravity = Gravity.TOP or (if (dockRightSide) Gravity.END else Gravity.START)
                        cur.x = if (controller.uiState.value.isDockSummoned) dpToPx(8) else 0
                        cur.y = dockOffsetY
                        runCatching { windowManager.updateViewLayout(dockView, cur) }
                    },
                )
            }

            runCatching {
                windowManager.addView(view, params)
                dockView = view
                dockParams = params
            }
        } else if (!isDraggingDock) {
            dockParams?.let { cur ->
                val targetGravity = Gravity.TOP or (if (dockRightSide) Gravity.END else Gravity.START)
                val targetX = if (state.isDockSummoned) dpToPx(8) else 0
                if (cur.gravity != targetGravity || cur.x != targetX || cur.y != dockOffsetY) {
                    cur.gravity = targetGravity
                    cur.x = targetX
                    cur.y = dockOffsetY
                    runCatching { windowManager.updateViewLayout(dockView, cur) }
                }
            }
        }
    }

    private fun removeDockOverlay() {
        removeComposeOverlayView(dockView)
        dockView = null
        dockParams = null
        isDraggingDock = false
    }

    private fun syncFloatingWindows(state: BubbleProUiState) {
        val activeOverlays = if (state.bubbleActive) state.overlayWindows.take(2) else emptyList()
        val desiredIds = activeOverlays.map { it.id }.toSet()

        // Remove closed windows
        val toRemove = floatingHosts.keys.filterNot { it in desiredIds }
        toRemove.forEach { id ->
            floatingHosts.remove(id)?.let { host ->
                removeComposeOverlayView(host.view)
            }
        }

        val (screenW, screenH) = screenSizePx()
        val isLandscape = screenW > screenH
        activeOverlays.forEachIndexed { index, item ->
            val existing = floatingHosts[item.id]
            if (existing != null) {
                existing.itemState.value = item
            } else {
                val itemState = mutableStateOf(item)
                val defaultCardW = dpToPx(276)
                val startX = if (isLandscape) {
                    if (index == 0) dpToPx(20) else (screenW - defaultCardW - dpToPx(20)).coerceAtLeast(dpToPx(20))
                } else if (index == 0) {
                    ((screenW - defaultCardW) / 2).coerceAtLeast(dpToPx(10))
                } else {
                    dpToPx(14)
                }
                val startY = if (isLandscape) {
                    dpToPx(24)
                } else if (index == 0) {
                    dpToPx(106)
                } else {
                    dpToPx(310).coerceAtMost((screenH - dpToPx(220)).coerceAtLeast(dpToPx(60)))
                }

                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    overlayWindowType(),
                    baseOverlayFlags(focusable = false),
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = startX
                    y = startY
                    applyImmersiveCutoutMode()
                }

                val view = createServiceComposeView {
                    val liveState by controller.uiState.collectAsStateWithLifecycle()
                    val currentItem = itemState.value
                    val (curW, curH) = screenSizePx()
                    val density = resources.displayMetrics.density.coerceAtLeast(1f)
                    val maxAllowedWidthDp = ((curW / density) - 16f).coerceAtLeast(240f)
                    val maxAllowedBodyHeightDp = ((curH / density) - 86f).coerceAtLeast(112f)
                    val scaledWidth = (currentItem.widthDp * liveState.bubbleSizeScale.coerceIn(0.85f, 1.15f))
                        .coerceIn(190f, maxAllowedWidthDp).dp
                    val bodyHeight = currentItem.heightDp.coerceIn(112f, maxAllowedBodyHeightDp).dp

                    FloatingWindowCardContent(
                        window = currentItem,
                        cardWidth = scaledWidth,
                        cardBodyHeight = bodyHeight,
                        isPlayingMusic = liveState.activeDisplayIsPlaying,
                        onTogglePlay = controller::togglePlayPause,
                        onToggleMinimize = { controller.toggleMinimizeWindow(currentItem.id) },
                        onToggleSize = { controller.toggleWindowSize(currentItem.id) },
                        onCloseTask = { controller.closeFloatingWindow(currentItem.id) },
                        onOpenNativeFreeform = {
                            val pkg = currentItem.launchPackage
                            if (!pkg.isNullOrBlank()) {
                                controller.launchNativePackageFreeform(
                                    this@BubbleOverlayService,
                                    pkg,
                                    currentItem.displayTitle,
                                )
                            } else {
                                controller.launchNativeAppFreeform(this@BubbleOverlayService, currentItem.app)
                            }
                        },
                        onRequestKeyboardFocus = { focusable ->
                            floatingHosts[currentItem.id]?.let { host ->
                                host.params.flags = baseOverlayFlags(focusable = focusable)
                                runCatching { windowManager.updateViewLayout(host.view, host.params) }
                            }
                        },
                        onResizeDelta = { dw, dh ->
                            controller.resizeFloatingWindow(currentItem.id, dw, dh)
                        },
                        onDragDelta = { dx, dy ->
                            floatingHosts[currentItem.id]?.let { host ->
                                val (dragW, dragH) = screenSizePx()
                                val wPx = host.view.width.takeIf { it > 0 } ?: dpToPx(120)
                                val maxX = (dragW - wPx / 2).coerceAtLeast(dpToPx(16))
                                val minTop = if (dragW > dragH) dpToPx(12) else dpToPx(36)
                                val maxY = (dragH - dpToPx(72)).coerceAtLeast(minTop + dpToPx(24))
                                host.params.x = (host.params.x + dx.roundToInt()).coerceIn(-wPx / 4, maxX)
                                host.params.y = (host.params.y + dy.roundToInt()).coerceIn(minTop, maxY)
                                runCatching { windowManager.updateViewLayout(host.view, host.params) }
                            }
                        },
                    )
                }

                runCatching {
                    windowManager.addView(view, params)
                    floatingHosts[item.id] = FloatingHost(
                        id = item.id,
                        view = view,
                        params = params,
                        itemState = itemState,
                    )
                }
            }
        }
    }

    private fun screenSizePx(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val dm = resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).roundToInt()
    }

    companion object {
        private const val CHANNEL_ID = "bubble_overlay_channel"
        private const val NOTIFICATION_ID = 7001
        private const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
    }
}

@Composable
private fun SystemEdgeDockContent(
    state: BubbleProUiState,
    isRightSide: Boolean,
    onSetSummoned: (Boolean) -> Unit,
    onToggleOverlayMode: () -> Unit,
    onLaunchShortcut: (DockShortcutItem) -> Unit,
    onTuckedVerticalDrag: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    val accent = LocalStudioAccent.current
    val haptic = LocalHapticFeedback.current

    if (!state.isDockSummoned) {
        Box(
            modifier = Modifier
                .size(width = 24.dp, height = 78.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSetSummoned(true)
                }
                .pointerInput(isRightSide) {
                    var triggered = false
                    detectDragGestures(
                        onDragStart = { triggered = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val inward = if (isRightSide) dragAmount.x < -6f else dragAmount.x > 6f
                            if (inward && !triggered) {
                                triggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetSummoned(true)
                            } else if (kotlin.math.abs(dragAmount.y) > kotlin.math.abs(dragAmount.x)) {
                                onTuckedVerticalDrag(dragAmount.y)
                            }
                        },
                    )
                },
            contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .size(width = 4.5.dp, height = 48.dp)
                    .shadow(10.dp, CircleShape, ambientColor = accent.glow, spotColor = accent.primary)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.primary.copy(alpha = 0.78f),
                                AccentCyan.copy(alpha = 0.95f),
                                accent.glow.copy(alpha = 0.78f),
                            )
                        )
                    )
            )
        }
        return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp),
    ) {
        val trayContent = @Composable {
            AnimatedVisibility(
                visible = state.isDockSummoned,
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
                        .background(Color(0xEE12172D))
                        .border(1.dp, accent.primary.copy(alpha = 0.50f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.customDockShortcuts.take(5).forEach { shortcut ->
                        DockShortcutBadge(
                            shortcut = shortcut,
                            size = 38.dp,
                            cornerRadius = 11.dp,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLaunchShortcut(shortcut)
                            },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (!state.preferNativeFloatingApps) AccentCyan.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.09f)
                            )
                            .border(
                                1.dp,
                                if (!state.preferNativeFloatingApps) AccentCyan.copy(alpha = 0.75f)
                                else Color.White.copy(alpha = 0.16f),
                                RoundedCornerShape(10.dp),
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleOverlayMode()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.preferNativeFloatingApps) "App" else "Mini",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (!state.preferNativeFloatingApps) AccentCyan else TextSecondary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.09f))
                            .clickable { onSetSummoned(false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tuck Dock",
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        val handleOrb = @Composable {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(18.dp, CircleShape, ambientColor = accent.glow, spotColor = accent.primary)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF1B2342), Color(0xFF0A0D1B))))
                    .border(1.2.dp, accent.primary.copy(alpha = 0.80f), CircleShape)
                    .pointerInput(Unit) {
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
                        onSetSummoned(false)
                    },
                contentAlignment = Alignment.Center,
            ) {
                BubbiOrbMascot(
                    mood = state.bubbiMood,
                    tapNonce = state.bubbiTapNonce,
                    isPlayingMusic = false,
                    animationSpeed = state.animationSpeed,
                    size = 34.dp,
                )
            }
        }

        if (isRightSide) {
            trayContent()
            handleOrb()
        } else {
            handleOrb()
            trayContent()
        }
    }
}
