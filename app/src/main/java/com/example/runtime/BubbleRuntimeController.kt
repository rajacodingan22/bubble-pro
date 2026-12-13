package com.example.runtime

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Display
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.data.BubblePreferencesRepository
import com.example.model.ActiveModal
import com.example.model.AppKind
import com.example.model.AppPairItem
import com.example.model.BubbiMood
import com.example.model.BubbleProUiState
import com.example.model.DockShortcutItem
import com.example.model.FloatingWindowItem
import com.example.model.InstalledAppInfo
import com.example.model.IslandBuilderStyle
import com.example.model.IslandPlacementMode
import com.example.model.LayoutPresetKind
import com.example.model.NavTab
import com.example.model.WorkspaceIconType
import com.example.model.WorkspaceProfile
import com.example.model.defaultDockShortcuts
import com.example.service.BubbleOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

interface ExternalMediaTransport {
    fun playPause()
    fun next()
    fun previous()
    fun seekToSeconds(seconds: Int)
}

class BubbleRuntimeController private constructor(
    private val appContext: Context,
) {
    private val repository = BubblePreferencesRepository(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(
        BubbleProUiState(
            overlayPermissionGranted = Settings.canDrawOverlays(appContext),
            notificationAccessEnabled = isNotificationListenerEnabled(appContext),
            freeformWindowSupported = isFreeformWindowSupported(appContext),
            detectedOemIslandFeatureName = detectOemIslandFeatureLabel(),
        )
    )
    val uiState: StateFlow<BubbleProUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null
    @Volatile
    private var externalMediaTransport: ExternalMediaTransport? = null

    init {
        scope.launch {
            val saved = repository.settingsFlow.first()
            val layout = runCatching { LayoutPresetKind.valueOf(saved.selectedLayoutName) }
                .getOrDefault(LayoutPresetKind.SPLIT_50_50)
            val placementMode = runCatching { IslandPlacementMode.valueOf(saved.islandPlacementModeName) }
                .getOrDefault(IslandPlacementMode.BELOW_CAMERA)
            val parsedDock = decodeDockShortcuts(saved.pinnedDockPackagesRaw)
            val parsedFavs = decodeDockShortcuts(saved.pinnedFavoritePackagesRaw)
            _uiState.update {
                it.copy(
                    bubbleActive = saved.bubbleActive,
                    islandActive = saved.islandActive,
                    bubbleDockEnabled = saved.bubbleDockEnabled,
                    autoStartOnBoot = saved.autoStartOnBoot,
                    exclusiveIslandMode = saved.exclusiveIslandMode,
                    preferNativeFloatingApps = saved.preferNativeFloatingApps,
                    autoHideIslandWhenIdle = saved.autoHideIslandWhenIdle,
                    freeformWindowSupported = isFreeformWindowSupported(appContext),
                    freeformWidthFraction = saved.freeformWidthFraction.coerceIn(0.45f, 0.96f),
                    freeformHeightFraction = saved.freeformHeightFraction.coerceIn(0.35f, 0.88f),
                    selectedThemeIndex = saved.selectedThemeIndex,
                    selectedWorkspaceId = saved.selectedWorkspaceId,
                    selectedLayoutPreset = layout,
                    islandPlacementMode = placementMode,
                    islandOffsetXDp = saved.islandOffsetXDp,
                    islandOffsetYDp = saved.islandOffsetYDp,
                    customDockShortcuts = parsedDock.ifEmpty { defaultDockShortcuts() },
                    dockApps = parsedDock.mapNotNull { sc -> sc.appKind }.ifEmpty { it.dockApps },
                    customFavoriteShortcuts = parsedFavs.ifEmpty { defaultDockShortcuts() },
                    favoriteApps = parsedFavs.mapNotNull { sc -> sc.appKind }.ifEmpty { it.favoriteApps },
                    overlayPermissionGranted = Settings.canDrawOverlays(appContext),
                    notificationAccessEnabled = isNotificationListenerEnabled(appContext),
                    detectedOemIslandFeatureName = detectOemIslandFeatureLabel(),
                )
            }
            syncOverlayService()
            loadInstalledApps()
        }

        // Background-resilient 1-second loop for Dynamic Island lyrics, external media progress, timer & stopwatch
        scope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value
                val tickExternal = current.isShowingExternalMedia && current.externalMediaPlaying
                if (current.isTimerRunning || current.isStopwatchRunning || current.isPlaying || tickExternal) {
                    _uiState.update { state ->
                        val nextTimer = if (state.isTimerRunning && state.timerSeconds > 0) {
                            state.timerSeconds - 1
                        } else {
                            state.timerSeconds
                        }
                        val keepTimerRunning = state.isTimerRunning && nextTimer > 0
                        val nextStopwatch = if (state.isStopwatchRunning) {
                            state.stopwatchSeconds + 1
                        } else {
                            state.stopwatchSeconds
                        }
                        val nextTrackProgress = if (state.isPlaying && !state.isShowingExternalMedia) {
                            if (state.trackProgressSec + 1 >= state.trackDurationSec) 0 else state.trackProgressSec + 1
                        } else {
                            state.trackProgressSec
                        }
                        val nextExternalProgress = if (state.isShowingExternalMedia && state.externalMediaPlaying) {
                            (state.externalMediaProgressSec + 1).coerceAtMost(state.externalMediaDurationSec.coerceAtLeast(1))
                        } else {
                            state.externalMediaProgressSec
                        }
                        state.copy(
                            timerSeconds = nextTimer,
                            isTimerRunning = keepTimerRunning,
                            stopwatchSeconds = nextStopwatch,
                            trackProgressSec = nextTrackProgress,
                            externalMediaProgressSec = nextExternalProgress,
                        )
                    }
                }
            }
        }
    }

    fun loadInstalledApps() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val pm = appContext.packageManager
                    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    val resolveInfos = pm.queryIntentActivities(intent, 0)
                    val seen = hashSetOf<String>()
                    resolveInfos.mapNotNull { ri ->
                        val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                        if (pkg == appContext.packageName || !seen.add(pkg)) return@mapNotNull null
                        val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                        val match = AppKind.entries.find { it.packageName == pkg }
                        InstalledAppInfo(packageName = pkg, label = label, matchingAppKind = match)
                    }.sortedBy { it.label.lowercase() }
                }.getOrElse { emptyList() }
            }
            if (loaded.isNotEmpty()) {
                _uiState.update { it.copy(installedApps = loaded) }
            }
        }
    }

    fun registerExternalMediaTransport(transport: ExternalMediaTransport?) {
        externalMediaTransport = transport
    }

    fun updateExternalMediaSession(
        active: Boolean,
        title: String,
        artist: String,
        packageName: String,
        appLabel: String = "",
        artwork: Bitmap? = null,
        isPlaying: Boolean,
        progressSec: Int,
        durationSec: Int,
    ) {
        _uiState.update { state ->
            state.copy(
                externalMediaActive = active && title.isNotBlank(),
                externalMediaTitle = title,
                externalMediaArtist = artist,
                externalMediaPackage = packageName,
                externalMediaAppLabel = appLabel,
                externalMediaArtwork = artwork,
                externalMediaPlaying = isPlaying,
                externalMediaProgressSec = progressSec.coerceAtLeast(0),
                externalMediaDurationSec = durationSec.coerceAtLeast(1),
                bubbiMood = if (active && isPlaying) BubbiMood.MUSIC else state.bubbiMood,
            )
        }
    }

    fun togglePreferExternalMedia() {
        _uiState.update { it.copy(preferExternalMedia = !it.preferExternalMedia) }
    }

    fun refreshSystemPermissions() {
        val canDraw = Settings.canDrawOverlays(appContext)
        val notifAccess = isNotificationListenerEnabled(appContext)
        val freeformReady = isFreeformWindowSupported(appContext)
        _uiState.update {
            it.copy(
                overlayPermissionGranted = canDraw,
                notificationAccessEnabled = notifAccess,
                freeformWindowSupported = freeformReady,
            )
        }
        syncOverlayService()
    }

    fun setSystemOverlayRunning(running: Boolean) {
        _uiState.update { it.copy(systemOverlayRunning = running) }
    }

    fun syncOverlayService() {
        val state = _uiState.value
        val canDraw = Settings.canDrawOverlays(appContext)
        val wantsOverlay = state.islandActive || state.bubbleActive
        if (canDraw && wantsOverlay) {
            val intent = Intent(appContext, BubbleOverlayService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appContext, intent)
            }
        } else {
            val intent = Intent(appContext, BubbleOverlayService::class.java)
            appContext.stopService(intent)
            _uiState.update { it.copy(systemOverlayRunning = false) }
        }
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openOemDynamicIslandSettings(context: Context) {
        val opened = com.example.runtime.openOemDynamicIslandSettings(context)
        if (opened) {
            showIslandToast("Turn off ${detectOemIslandFeatureLabel()}")
        } else {
            showIslandToast("Open Settings > Special Function")
        }
    }

    fun openDeveloperFreeformSettings(context: Context) {
        val opened = com.example.runtime.openDeveloperFreeformSettings(context)
        if (opened) {
            showIslandToast("Enable 'Freeform windows' in Dev Options")
        } else {
            showIslandToast("Open Settings > System > Developer Options")
        }
    }

    fun isPackageInstalled(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        return context.packageManager.getLaunchIntentForPackage(packageName) != null
    }

    fun resolveInstalledPackage(context: Context, app: AppKind): String? {
        if (app.packageName.isNotBlank() && isPackageInstalled(context, app.packageName)) {
            return app.packageName
        }
        val titleLower = app.title.lowercase()
        val matched = _uiState.value.installedApps.firstOrNull { info ->
            val labelLower = info.label.lowercase()
            labelLower == titleLower ||
                (app == AppKind.CALCULATOR && ("calculator" in labelLower || "kalkulator" in labelLower)) ||
                (app == AppKind.NOTES && ("notes" in labelLower || "catatan" in labelLower || "keep" in labelLower))
        }?.packageName
        return matched?.takeIf { isPackageInstalled(context, it) }
    }

    fun launchSmartApp(context: Context, app: AppKind) {
        val preferNative = _uiState.value.preferNativeFloatingApps
        val resolvedPkg = resolveInstalledPackage(context, app)
        if (preferNative && resolvedPkg != null) {
            recordActiveWindow(app)
            launchNativePackageFreeform(context, resolvedPkg, app.title)
        } else {
            launchFloatingApp(app)
        }
    }

    private fun recordActiveWindow(app: AppKind, customLabel: String? = null, customPkg: String? = null) {
        _uiState.update { state ->
            val existing = state.activeWindows.find { win ->
                if (!customPkg.isNullOrBlank()) win.customPackageName == customPkg
                else win.customPackageName.isNullOrBlank() && win.app == app
            }
            val entry = (existing ?: FloatingWindowItem(
                id = if (!customPkg.isNullOrBlank()) "w_pkg_${customPkg.hashCode()}_${System.currentTimeMillis()}"
                else "w_${app.name}_${System.currentTimeMillis()}",
                app = app,
                subtitle = "Native Android App",
                customLabel = customLabel,
                customPackageName = customPkg,
            )).copy(
                subtitle = "Native Android App",
                customLabel = customLabel ?: existing?.customLabel,
                customPackageName = customPkg ?: existing?.customPackageName,
            )
            state.copy(
                bubbleActive = true,
                activeWindows = listOf(entry) + state.activeWindows.filterNot { it.id == entry.id },
                bubbiMood = BubbiMood.EXCITED,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
        scope.launch { repository.setBubbleActive(true) }
        syncOverlayService()
    }

    private fun launchMiniOverlayCustomApp(label: String, packageName: String, matchingAppKind: AppKind?) {
        if (matchingAppKind != null) {
            launchFloatingApp(matchingAppKind)
            return
        }
        _uiState.update { state ->
            val existing = state.activeWindows.find { it.customPackageName == packageName }
            val launched = (existing ?: FloatingWindowItem(
                id = "w_pkg_${packageName.hashCode()}_${System.currentTimeMillis()}",
                app = AppKind.CHROME,
                subtitle = "Mini Floating Overlay",
                customLabel = label,
                customPackageName = packageName,
            )).copy(
                subtitle = "Mini Floating Overlay",
                isMinimized = false,
                customLabel = label,
                customPackageName = packageName,
            )
            val updatedList = listOf(launched) + state.activeWindows.filterNot { it.id == launched.id }
            val updatedOverlays = (listOf(launched) + state.overlayWindows.filterNot { it.id == launched.id }).take(2)
            state.copy(
                bubbleActive = true,
                activeWindows = updatedList,
                overlayWindows = updatedOverlays,
                bubbiMood = BubbiMood.EXCITED,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
        scope.launch { repository.setBubbleActive(true) }
        syncOverlayService()
        showIslandToast("$label Floating")
    }

    fun launchInstalledAppAsFloating(context: Context, appInfo: InstalledAppInfo) {
        if (!_uiState.value.preferNativeFloatingApps || !isPackageInstalled(context, appInfo.packageName)) {
            launchMiniOverlayCustomApp(appInfo.label, appInfo.packageName, appInfo.matchingAppKind)
            return
        }
        recordActiveWindow(
            app = appInfo.matchingAppKind ?: AppKind.CHROME,
            customLabel = appInfo.label,
            customPkg = appInfo.packageName,
        )
        launchNativePackageFreeform(context, appInfo.packageName, appInfo.label)
    }

    fun launchFloatingWindowItem(context: Context, window: FloatingWindowItem) {
        val pkg = window.customPackageName ?: resolveInstalledPackage(context, window.app)
        if (_uiState.value.preferNativeFloatingApps && !pkg.isNullOrBlank() && isPackageInstalled(context, pkg)) {
            recordActiveWindow(window.app, window.customLabel, pkg)
            launchNativePackageFreeform(context, pkg, window.displayTitle)
        } else {
            openWindowPreview(window)
        }
    }

    fun launchNativeAppFreeform(context: Context, app: AppKind) {
        val pkg = resolveInstalledPackage(context, app)
        if (pkg == null) {
            showIslandToast("${app.title} app not installed")
            return
        }
        launchNativePackageFreeform(context, pkg, app.title)
    }

    fun launchNativePackageFreeform(
        context: Context,
        packageName: String,
        label: String,
        leftFrac: Float? = null,
        topFrac: Float? = null,
        rightFrac: Float? = null,
        bottomFrac: Float? = null,
        adjacentSplit: Boolean = false,
    ) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            showIslandToast("$label app not installed")
            return
        }
        val flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
            (if (adjacentSplit) Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT else 0)
        launchIntent.addFlags(flags)

        val prefW = _uiState.value.freeformWidthFraction.coerceIn(0.45f, 0.96f)
        val prefH = _uiState.value.freeformHeightFraction.coerceIn(0.35f, 0.88f)
        val resolvedLeft = leftFrac ?: ((1f - prefW) / 2f)
        val resolvedRight = rightFrac ?: (1f - resolvedLeft)
        val resolvedTop = topFrac ?: ((1f - prefH) * 0.42f)
        val resolvedBottom = bottomFrac ?: (resolvedTop + prefH).coerceAtMost(0.94f)

        val dm = context.resources.displayMetrics
        val boundsRect = Rect(
            (dm.widthPixels * resolvedLeft).toInt(),
            (dm.heightPixels * resolvedTop).toInt(),
            (dm.widthPixels * resolvedRight).toInt(),
            (dm.heightPixels * resolvedBottom).toInt(),
        )

        val launchedWithFreeform = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val freeformOptions = ActivityOptions.makeBasic().apply {
                setLaunchBounds(boundsRect)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runCatching { setLaunchDisplayId(Display.DEFAULT_DISPLAY) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && context !is Activity) {
                    runCatching {
                        setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    }
                }
                runCatching {
                    val method = ActivityOptions::class.java.getMethod(
                        "setLaunchWindowingMode",
                        Int::class.javaPrimitiveType,
                    )
                    method.invoke(this, 5) // WindowConfiguration.WINDOWING_MODE_FREEFORM
                }
            }
            val tryFreeform = runCatching {
                context.startActivity(launchIntent, freeformOptions.toBundle())
            }.isSuccess

            if (tryFreeform) {
                true
            } else {
                val boundsOnlyOptions = ActivityOptions.makeBasic().apply {
                    setLaunchBounds(boundsRect)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        runCatching { setLaunchDisplayId(Display.DEFAULT_DISPLAY) }
                    }
                }
                runCatching {
                    context.startActivity(launchIntent, boundsOnlyOptions.toBundle())
                }.isSuccess
            }
        } else {
            false
        }

        if (!launchedWithFreeform) {
            runCatching {
                val fallbackIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (fallbackIntent != null) {
                    context.startActivity(fallbackIntent)
                }
            }.onFailure {
                showIslandToast("Unable to open $label")
                return
            }
        }

        val freeformEnabled = isFreeformWindowSupported(context)
        _uiState.update { it.copy(freeformWindowSupported = freeformEnabled) }
        showIslandToast(
            if (freeformEnabled) {
                "$label Opened (Reboot or use XOS Smart Panel if fullscreen)"
            } else {
                "$label Opened (Enable Freeform for pop-out)"
            }
        )
    }

    fun launchDockShortcut(context: Context, shortcut: DockShortcutItem) {
        val preferNative = _uiState.value.preferNativeFloatingApps
        val resolvedPkg = when {
            !shortcut.packageName.isNullOrBlank() && isPackageInstalled(context, shortcut.packageName) ->
                shortcut.packageName
            shortcut.appKind != null -> resolveInstalledPackage(context, shortcut.appKind)
            else -> null
        }

        if (preferNative && resolvedPkg != null) {
            recordActiveWindow(
                app = shortcut.appKind ?: AppKind.CHROME,
                customLabel = shortcut.label,
                customPkg = resolvedPkg,
            )
            launchNativePackageFreeform(context, resolvedPkg, shortcut.label)
        } else if (shortcut.appKind != null) {
            launchFloatingApp(shortcut.appKind)
        } else if (!shortcut.packageName.isNullOrBlank()) {
            launchMiniOverlayCustomApp(shortcut.label, shortcut.packageName, null)
        }
    }

    fun onSystemNotificationPosted(appLabel: String, title: String, text: String) {
        val current = _uiState.value
        if (!current.islandActive || !current.notificationAccessEnabled) return
        val summary = when {
            title.isNotBlank() && text.isNotBlank() -> "$appLabel • $title: $text"
            title.isNotBlank() -> "$appLabel • $title"
            text.isNotBlank() -> "$appLabel • $text"
            else -> appLabel
        }.take(48)
        showIslandToast(summary)
    }

    fun showIslandToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(islandToastText = message) }
        toastJob = scope.launch {
            delay(2100L)
            _uiState.update { it.copy(islandToastText = null) }
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(currentTab = tab, statusBannerMessage = null) }
    }

    fun toggleBubbleActive() {
        val next = !_uiState.value.bubbleActive
        _uiState.update {
            it.copy(
                bubbleActive = next,
                isDockSummoned = if (!next) false else it.isDockSummoned,
            )
        }
        scope.launch { repository.setBubbleActive(next) }
        syncOverlayService()
    }

    fun toggleIslandActive() {
        val next = !_uiState.value.islandActive
        _uiState.update {
            it.copy(
                islandActive = next,
                isIslandExpanded = if (!next) false else it.isIslandExpanded,
            )
        }
        scope.launch { repository.setIslandActive(next) }
        syncOverlayService()
    }

    fun toggleBubbleDock() {
        val next = !_uiState.value.bubbleDockEnabled
        _uiState.update {
            it.copy(
                bubbleDockEnabled = next,
                isDockSummoned = if (!next) false else it.isDockSummoned,
            )
        }
        scope.launch { repository.setBubbleDockEnabled(next) }
    }

    fun toggleAutoStartOnBoot() {
        val next = !_uiState.value.autoStartOnBoot
        _uiState.update { it.copy(autoStartOnBoot = next) }
        scope.launch { repository.setAutoStartOnBoot(next) }
        showIslandToast(if (next) "Auto-Start On Boot Enabled" else "Auto-Start Paused")
    }

    fun toggleExclusiveIslandMode() {
        val next = !_uiState.value.exclusiveIslandMode
        _uiState.update { it.copy(exclusiveIslandMode = next) }
        scope.launch { repository.setExclusiveIslandMode(next) }
        showIslandToast(if (next) "Exclusive Island Active" else "System Popups Restored")
    }

    fun togglePreferNativeFloatingApps() {
        val next = !_uiState.value.preferNativeFloatingApps
        _uiState.update { it.copy(preferNativeFloatingApps = next) }
        scope.launch { repository.setPreferNativeFloatingApps(next) }
        showIslandToast(if (next) "Native Phone Apps Mode" else "Mini Overlay Cards Mode")
    }

    fun toggleAutoHideIslandWhenIdle() {
        val next = !_uiState.value.autoHideIslandWhenIdle
        _uiState.update { it.copy(autoHideIslandWhenIdle = next) }
        scope.launch { repository.setAutoHideIslandWhenIdle(next) }
        showIslandToast(if (next) "Island Auto-Hides When Idle" else "Island Always Visible")
    }

    fun summonBubbleDock(summoned: Boolean) {
        _uiState.update { state ->
            if (!state.bubbleDockEnabled || !state.bubbleActive) state
            else state.copy(
                isDockSummoned = summoned,
                bubbiTapNonce = if (summoned) state.bubbiTapNonce + 1 else state.bubbiTapNonce,
            )
        }
    }

    fun toggleDockSummoned() {
        val state = _uiState.value
        if (!state.bubbleActive || !state.bubbleDockEnabled) return
        summonBubbleDock(!state.isDockSummoned)
    }

    fun toggleSearchVisibility() {
        _uiState.update {
            it.copy(
                isSearchVisible = !it.isSearchVisible,
                searchQuery = if (it.isSearchVisible) "" else it.searchQuery,
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleShowAllActiveWindows() {
        _uiState.update { it.copy(showAllActiveWindows = !it.showAllActiveWindows) }
    }

    fun launchFloatingApp(app: AppKind) {
        _uiState.update { state ->
            val existing = state.activeWindows.find { it.app == app }
            val launched = (existing ?: FloatingWindowItem(
                id = "w_${app.name}_${System.currentTimeMillis()}",
                app = app,
            )).copy(isMinimized = false)
            val updatedList = listOf(launched) + state.activeWindows.filterNot { it.app == app }
            val updatedOverlays = (listOf(launched) + state.overlayWindows.filterNot { it.app == app }).take(2)
            state.copy(
                bubbleActive = true,
                activeWindows = updatedList,
                overlayWindows = updatedOverlays,
                bubbiMood = BubbiMood.EXCITED,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
        scope.launch { repository.setBubbleActive(true) }
        syncOverlayService()
        showIslandToast("${app.title} Floating")
    }

    fun closeFloatingWindow(id: String) {
        _uiState.update { state ->
            val remaining = state.activeWindows.filterNot { it.id == id }
            val remainingOverlays = state.overlayWindows.filterNot { it.id == id }
            state.copy(activeWindows = remaining, overlayWindows = remainingOverlays)
        }
    }

    fun clearAllFloatingWindows() {
        _uiState.update {
            it.copy(
                activeWindows = emptyList(),
                overlayWindows = emptyList(),
                statusBannerMessage = "All floating windows cleared",
            )
        }
    }

    fun openWindowPreview(window: FloatingWindowItem) {
        _uiState.update { state ->
            val restored = window.copy(isMinimized = false)
            val next = (listOf(restored) + state.overlayWindows.filterNot { it.id == window.id }).take(2)
            state.copy(
                bubbleActive = true,
                overlayWindows = next,
            )
        }
        scope.launch { repository.setBubbleActive(true) }
        syncOverlayService()
    }

    fun toggleMinimizeWindow(id: String) {
        _uiState.update { state ->
            val updatedOverlays = state.overlayWindows.map {
                if (it.id == id) it.copy(isMinimized = !it.isMinimized) else it
            }
            val updatedActive = state.activeWindows.map {
                if (it.id == id) it.copy(isMinimized = !it.isMinimized) else it
            }
            state.copy(overlayWindows = updatedOverlays, activeWindows = updatedActive)
        }
    }

    fun toggleWindowSize(id: String) {
        _uiState.update { state ->
            fun toggled(item: FloatingWindowItem): FloatingWindowItem {
                val nextLarge = !item.isLarge
                return item.copy(
                    isLarge = nextLarge,
                    widthDp = if (nextLarge) 326f else 274f,
                    heightDp = if (nextLarge) 248f else 156f,
                )
            }
            state.copy(
                overlayWindows = state.overlayWindows.map { if (it.id == id) toggled(it) else it },
                activeWindows = state.activeWindows.map { if (it.id == id) toggled(it) else it },
            )
        }
    }

    fun updateFreeformBounds(widthFrac: Float, heightFrac: Float) {
        val clampedW = widthFrac.coerceIn(0.45f, 0.96f)
        val clampedH = heightFrac.coerceIn(0.35f, 0.88f)
        _uiState.update {
            it.copy(
                freeformWidthFraction = clampedW,
                freeformHeightFraction = clampedH,
            )
        }
        scope.launch { repository.setFreeformBounds(clampedW, clampedH) }
    }

    fun resizeFloatingWindow(id: String, deltaWidthDp: Float, deltaHeightDp: Float) {
        _uiState.update { state ->
            fun resized(item: FloatingWindowItem): FloatingWindowItem {
                val nextW = (item.widthDp + deltaWidthDp).coerceIn(190f, 410f)
                val nextH = (item.heightDp + deltaHeightDp).coerceIn(112f, 440f)
                return item.copy(
                    widthDp = nextW,
                    heightDp = nextH,
                    isLarge = nextW > 300f || nextH > 210f,
                )
            }
            state.copy(
                overlayWindows = state.overlayWindows.map { if (it.id == id) resized(it) else it },
                activeWindows = state.activeWindows.map { if (it.id == id) resized(it) else it },
            )
        }
    }

    fun dismissWindowPreview(id: String? = null) {
        _uiState.update { state ->
            val next = if (id == null) emptyList() else state.overlayWindows.filterNot { it.id == id }
            state.copy(overlayWindows = next)
        }
    }

    fun toggleFavoriteApp(app: AppKind) {
        val shortcut = DockShortcutItem(
            id = "app_${app.name}",
            label = app.title,
            packageName = app.packageName.ifBlank { null },
            appKind = app,
        )
        toggleFavoriteShortcut(shortcut)
    }

    fun toggleInstalledAppInFavorites(appInfo: InstalledAppInfo) {
        val id = if (appInfo.matchingAppKind != null) {
            "app_${appInfo.matchingAppKind.name}"
        } else {
            "pkg_${appInfo.packageName}"
        }
        val shortcut = DockShortcutItem(
            id = id,
            label = appInfo.label,
            packageName = appInfo.packageName,
            appKind = appInfo.matchingAppKind,
        )
        toggleFavoriteShortcut(shortcut)
    }

    fun toggleFavoriteShortcut(shortcut: DockShortcutItem) {
        _uiState.update { state ->
            val exists = state.customFavoriteShortcuts.any { it.id == shortcut.id }
            val updated = if (exists) {
                if (state.customFavoriteShortcuts.size > 1) {
                    state.customFavoriteShortcuts.filterNot { it.id == shortcut.id }
                } else {
                    state.customFavoriteShortcuts
                }
            } else {
                (listOf(shortcut) + state.customFavoriteShortcuts).take(6)
            }
            state.copy(
                customFavoriteShortcuts = updated,
                favoriteApps = updated.mapNotNull { it.appKind }.ifEmpty { state.favoriteApps },
            )
        }
        persistFavoriteShortcuts(_uiState.value.customFavoriteShortcuts)
    }

    private fun persistFavoriteShortcuts(list: List<DockShortcutItem>) {
        val encoded = list.joinToString("\n") { sc ->
            if (sc.appKind != null) {
                "kind|${sc.appKind.name}|${sc.label.replace("|", " ")}"
            } else {
                "pkg|${sc.packageName.orEmpty()}|${sc.label.replace("|", " ")}"
            }
        }
        scope.launch { repository.setPinnedFavoritePackagesRaw(encoded) }
    }

    fun addAppToDock(app: AppKind) {
        val shortcut = DockShortcutItem(
            id = "app_${app.name}",
            label = app.title,
            packageName = app.packageName.ifBlank { null },
            appKind = app,
        )
        pinDockShortcut(shortcut)
    }

    fun toggleInstalledAppInDock(appInfo: InstalledAppInfo) {
        val id = if (appInfo.matchingAppKind != null) {
            "app_${appInfo.matchingAppKind.name}"
        } else {
            "pkg_${appInfo.packageName}"
        }
        val shortcut = DockShortcutItem(
            id = id,
            label = appInfo.label,
            packageName = appInfo.packageName,
            appKind = appInfo.matchingAppKind,
        )
        val exists = _uiState.value.customDockShortcuts.any { it.id == id }
        if (exists && _uiState.value.customDockShortcuts.size > 1) {
            removeDockShortcut(id)
        } else if (!exists) {
            pinDockShortcut(shortcut)
        }
    }

    fun pinDockShortcut(shortcut: DockShortcutItem) {
        _uiState.update { state ->
            val filtered = state.customDockShortcuts.filterNot { it.id == shortcut.id }
            val updated = (listOf(shortcut) + filtered).take(5)
            state.copy(
                customDockShortcuts = updated,
                dockApps = updated.mapNotNull { it.appKind }.ifEmpty { state.dockApps },
                activeModal = ActiveModal.NONE,
            )
        }
        persistDockShortcuts(_uiState.value.customDockShortcuts)
        showIslandToast("${shortcut.label} Pinned")
    }

    fun removeDockShortcut(id: String) {
        _uiState.update { state ->
            if (state.customDockShortcuts.size <= 1) return@update state
            val updated = state.customDockShortcuts.filterNot { it.id == id }
            state.copy(
                customDockShortcuts = updated,
                dockApps = updated.mapNotNull { it.appKind }.ifEmpty { state.dockApps },
            )
        }
        persistDockShortcuts(_uiState.value.customDockShortcuts)
    }

    private fun persistDockShortcuts(list: List<DockShortcutItem>) {
        val encoded = list.joinToString("\n") { sc ->
            if (sc.appKind != null) {
                "kind|${sc.appKind.name}|${sc.label.replace("|", " ")}"
            } else {
                "pkg|${sc.packageName.orEmpty()}|${sc.label.replace("|", " ")}"
            }
        }
        scope.launch { repository.setPinnedDockPackagesRaw(encoded) }
    }

    private fun decodeDockShortcuts(raw: String): List<DockShortcutItem> {
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@mapNotNull null
            when (parts[0]) {
                "kind" -> {
                    val kind = runCatching { AppKind.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
                    DockShortcutItem("app_${kind.name}", kind.title, kind.packageName.ifBlank { null }, kind)
                }
                "pkg" -> {
                    val pkg = parts[1].trim()
                    if (pkg.isBlank()) return@mapNotNull null
                    DockShortcutItem("pkg_$pkg", parts[2], pkg, null)
                }
                else -> null
            }
        }
    }

    fun launchAppPair(pair: AppPairItem) {
        val preferNative = _uiState.value.preferNativeFloatingApps
        val firstPkg = resolveInstalledPackage(appContext, pair.first)
        val secondPkg = resolveInstalledPackage(appContext, pair.second)
        if (preferNative && firstPkg != null && secondPkg != null) {
            recordActiveWindow(pair.first)
            recordActiveWindow(pair.second)
            launchNativePackageFreeform(
                context = appContext,
                packageName = firstPkg,
                label = pair.first.title,
                leftFrac = 0.04f,
                topFrac = 0.14f,
                rightFrac = 0.96f,
                bottomFrac = 0.49f,
                adjacentSplit = false,
            )
            launchNativePackageFreeform(
                context = appContext,
                packageName = secondPkg,
                label = pair.second.title,
                leftFrac = 0.04f,
                topFrac = 0.51f,
                rightFrac = 0.96f,
                bottomFrac = 0.88f,
                adjacentSplit = true,
            )
            showIslandToast("${pair.label} Native Split")
            return
        }

        _uiState.update { state ->
            val firstWindow = FloatingWindowItem("pair_${pair.first.name}", pair.first, isMinimized = false)
            val secondWindow = FloatingWindowItem("pair_${pair.second.name}", pair.second, isMinimized = false)
            val rest = state.activeWindows.filterNot { it.app == pair.first || it.app == pair.second }
            state.copy(
                bubbleActive = true,
                activeWindows = listOf(firstWindow, secondWindow) + rest,
                overlayWindows = listOf(firstWindow, secondWindow),
                bubbiMood = BubbiMood.EXCITED,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
        scope.launch { repository.setBubbleActive(true) }
        syncOverlayService()
        showIslandToast("${pair.label} Floating")
    }

    fun togglePlayPause() {
        val current = _uiState.value
        if (current.isShowingExternalMedia && externalMediaTransport != null) {
            externalMediaTransport?.playPause()
            _uiState.update {
                it.copy(
                    externalMediaPlaying = !it.externalMediaPlaying,
                    bubbiTapNonce = it.bubbiTapNonce + 1,
                )
            }
            return
        }
        _uiState.update { state ->
            val nextPlaying = !state.isPlaying
            state.copy(
                isPlaying = nextPlaying,
                bubbiMood = if (nextPlaying) BubbiMood.MUSIC else BubbiMood.HAPPY,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun nextTrack() {
        val current = _uiState.value
        if (current.isShowingExternalMedia && externalMediaTransport != null) {
            externalMediaTransport?.next()
            _uiState.update { it.copy(bubbiTapNonce = it.bubbiTapNonce + 1) }
            return
        }
        _uiState.update { state ->
            state.copy(
                currentTrackIndex = (state.currentTrackIndex + 1) % state.tracks.size,
                trackProgressSec = 0,
                isPlaying = true,
                bubbiMood = BubbiMood.MUSIC,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun previousTrack() {
        val current = _uiState.value
        if (current.isShowingExternalMedia && externalMediaTransport != null) {
            externalMediaTransport?.previous()
            _uiState.update { it.copy(bubbiTapNonce = it.bubbiTapNonce + 1) }
            return
        }
        _uiState.update { state ->
            val prev = if (state.currentTrackIndex == 0) state.tracks.lastIndex else state.currentTrackIndex - 1
            state.copy(
                currentTrackIndex = prev,
                trackProgressSec = 0,
                isPlaying = true,
                bubbiMood = BubbiMood.MUSIC,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun seekTrackTo(seconds: Int) {
        val current = _uiState.value
        if (current.isShowingExternalMedia && externalMediaTransport != null) {
            val target = seconds.coerceIn(0, current.externalMediaDurationSec.coerceAtLeast(1))
            externalMediaTransport?.seekToSeconds(target)
            _uiState.update { it.copy(externalMediaProgressSec = target) }
            return
        }
        _uiState.update { state ->
            state.copy(
                trackProgressSec = seconds.coerceIn(0, state.trackDurationSec - 1),
            )
        }
    }

    fun seekToLyricLine(lyricIndex: Int) {
        _uiState.update { state ->
            val count = state.currentTrack.lyrics.size.coerceAtLeast(1)
            val safeIdx = lyricIndex.coerceIn(0, count - 1)
            val cycleSec = count * 4
            val baseCycle = (state.trackProgressSec / cycleSec) * cycleSec
            val targetSec = (baseCycle + safeIdx * 4).coerceIn(0, state.trackDurationSec - 1)
            state.copy(
                preferExternalMedia = false,
                trackProgressSec = targetSec,
                isPlaying = true,
                bubbiMood = BubbiMood.MUSIC,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun toggleTimer() {
        _uiState.update { state ->
            val resetIfZero = if (state.timerSeconds == 0) state.timerPresetMinutes * 60 else state.timerSeconds
            state.copy(
                timerSeconds = resetIfZero,
                isTimerRunning = !state.isTimerRunning,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun setTimerPreset(minutes: Int) {
        _uiState.update {
            it.copy(
                timerPresetMinutes = minutes,
                timerSeconds = minutes * 60,
                isTimerRunning = false,
            )
        }
    }

    fun resetTimer() {
        _uiState.update {
            it.copy(
                timerSeconds = it.timerPresetMinutes * 60,
                isTimerRunning = false,
            )
        }
    }

    fun toggleStopwatch() {
        _uiState.update { state ->
            state.copy(
                isStopwatchRunning = !state.isStopwatchRunning,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun resetStopwatch() {
        _uiState.update { it.copy(stopwatchSeconds = 0, isStopwatchRunning = false) }
    }

    fun toggleIslandExpanded() {
        _uiState.update {
            it.copy(
                isIslandExpanded = !it.isIslandExpanded,
                bubbiTapNonce = it.bubbiTapNonce + 1,
            )
        }
    }

    fun setIslandExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isIslandExpanded = expanded) }
    }

    fun interactWithBubbiMascot() {
        _uiState.update { state ->
            val moods = BubbiMood.entries
            val nextMood = moods[(moods.indexOf(state.bubbiMood) + 1) % moods.size]
            state.copy(
                bubbiMood = nextMood,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun setBubbiMood(mood: BubbiMood) {
        _uiState.update { state ->
            state.copy(
                bubbiMood = mood,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun selectWorkspace(id: String) {
        _uiState.update { state ->
            val syncedMood = when (id) {
                "gaming" -> BubbiMood.EXCITED
                "study" -> BubbiMood.HAPPY
                "work" -> BubbiMood.WINK
                else -> BubbiMood.HAPPY
            }
            val syncedLayout = when (id) {
                "gaming" -> LayoutPresetKind.FOCUS_70_30
                "work" -> LayoutPresetKind.TRIPLE_PANE
                else -> LayoutPresetKind.SPLIT_50_50
            }
            val syncedTimer = if (id == "study" && !state.isTimerRunning) 25 else state.timerPresetMinutes
            state.copy(
                selectedWorkspaceId = id,
                bubbiMood = syncedMood,
                selectedLayoutPreset = syncedLayout,
                timerPresetMinutes = syncedTimer,
                timerSeconds = if (id == "study" && !state.isTimerRunning) 25 * 60 else state.timerSeconds,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
        val label = _uiState.value.workspaces.find { it.id == id }?.name ?: "Workspace"
        showIslandToast("$label Mode")
        scope.launch { repository.setWorkspaceId(id) }
    }

    fun executeMappedGesture(action: String) {
        when (action) {
            "Expand Dynamic Island" -> toggleIslandExpanded()
            "Cycle Bubbi Expression" -> interactWithBubbiMascot()
            "Toggle Music Playback" -> togglePlayPause()
            "Toggle Floating Dock" -> {
                if (!_uiState.value.bubbleDockEnabled) {
                    toggleBubbleDock()
                    summonBubbleDock(true)
                } else {
                    toggleDockSummoned()
                }
                showIslandToast(if (_uiState.value.isDockSummoned) "Dock Summoned" else "Dock Tucked")
            }
            else -> interactWithBubbiMascot()
        }
    }

    fun addCustomWorkspace(name: String, subtitle: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val newId = "ws_${System.currentTimeMillis()}"
        val profile = WorkspaceProfile(
            id = newId,
            name = cleanName,
            subtitle = subtitle.trim().ifEmpty { "Custom multitasking space" },
            iconType = WorkspaceIconType.SPARKLES,
            badgeGradientStart = Color(0xFF5EEAD4),
            badgeGradientEnd = Color(0xFF6366F1),
        )
        _uiState.update {
            it.copy(
                workspaces = it.workspaces + profile,
                selectedWorkspaceId = newId,
                activeModal = ActiveModal.NONE,
            )
        }
        scope.launch { repository.setWorkspaceId(newId) }
    }

    fun selectLayoutPreset(preset: LayoutPresetKind) {
        _uiState.update { it.copy(selectedLayoutPreset = preset) }
        scope.launch { repository.setLayoutName(preset.name) }
    }

    fun selectThemePreset(index: Int) {
        _uiState.update { it.copy(selectedThemeIndex = index, activeModal = ActiveModal.NONE) }
        scope.launch { repository.setThemeIndex(index) }
    }

    fun setCustomThemeHue(hue: Float) {
        _uiState.update { it.copy(selectedThemeIndex = -1, customThemeHue = hue) }
        scope.launch { repository.setThemeIndex(-1) }
    }

    fun cycleIslandBuilderStyle() {
        _uiState.update { state ->
            val styles = IslandBuilderStyle.entries
            val next = styles[(styles.indexOf(state.islandBuilderStyle) + 1) % styles.size]
            state.copy(
                islandBuilderStyle = next,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun selectIslandBuilderStyle(style: IslandBuilderStyle) {
        _uiState.update { state ->
            state.copy(
                islandBuilderStyle = style,
                bubbiTapNonce = state.bubbiTapNonce + 1,
            )
        }
    }

    fun updateDisplayCutoutMetrics(
        safeTopDp: Float,
        cutoutTopDp: Float,
        cutoutBottomDp: Float,
        cutoutCenterOffsetXDp: Float,
        centerCutoutWidthDp: Float,
    ) {
        _uiState.update { state ->
            state.copy(
                detectedSafeTopDp = safeTopDp.coerceIn(0f, 96f),
                detectedCutoutTopDp = cutoutTopDp.coerceIn(0f, 80f),
                detectedCutoutBottomDp = cutoutBottomDp.coerceIn(0f, 96f),
                detectedCutoutCenterOffsetXDp = cutoutCenterOffsetXDp.coerceIn(-120f, 120f),
                detectedCenterCutoutWidthDp = centerCutoutWidthDp.coerceIn(0f, 140f),
            )
        }
    }

    fun selectIslandPlacementMode(mode: IslandPlacementMode) {
        _uiState.update { it.copy(islandPlacementMode = mode) }
        scope.launch { repository.setIslandPlacementModeName(mode.name) }
        showIslandToast(mode.label)
    }

    fun updateIslandOffsets(xDp: Float, yDp: Float) {
        val clampedX = xDp.coerceIn(-80f, 80f)
        val clampedY = yDp.coerceIn(-30f, 70f)
        _uiState.update {
            it.copy(
                islandOffsetXDp = clampedX,
                islandOffsetYDp = clampedY,
            )
        }
        scope.launch { repository.setIslandOffsets(clampedX, clampedY) }
    }

    fun resetIslandOffsets() {
        updateIslandOffsets(0f, 0f)
        showIslandToast("Position Reset")
    }

    fun updateBubbleScale(scale: Float) {
        _uiState.update { it.copy(bubbleSizeScale = scale) }
    }

    fun updateAnimationSpeed(speed: Float) {
        _uiState.update { it.copy(animationSpeed = speed) }
    }

    fun updateIconShape(shape: String) {
        _uiState.update { it.copy(selectedIconShape = shape) }
    }

    fun updateGestures(tap: String, doubleTap: String, longPress: String) {
        _uiState.update {
            it.copy(
                tapGestureAction = tap,
                doubleTapGestureAction = doubleTap,
                longPressGestureAction = longPress,
                activeModal = ActiveModal.NONE,
            )
        }
    }

    fun toggleAccessibilityService() {
        _uiState.update { it.copy(accessibilityServiceEnabled = !it.accessibilityServiceEnabled) }
    }

    fun setBatteryProfile(profile: String) {
        _uiState.update { state ->
            val speed = when (profile) {
                "Turbo 120Hz" -> 1.25f
                "Eco Sleep" -> 0.75f
                else -> 1.0f
            }
            state.copy(batteryProfile = profile, animationSpeed = speed)
        }
        showIslandToast("$profile Power")
    }

    fun togglePrivacyShield() {
        _uiState.update { it.copy(privacyShieldEnabled = !it.privacyShieldEnabled) }
    }

    fun toggleReducedMotion() {
        _uiState.update { state ->
            val next = !state.reducedMotionEnabled
            state.copy(
                reducedMotionEnabled = next,
                animationSpeed = if (next) 0.5f else 1.0f,
            )
        }
    }

    fun toggleHighContrastGlass() {
        _uiState.update { it.copy(highContrastGlass = !it.highContrastGlass) }
    }

    fun createBackupSnapshot() {
        val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date())
        _uiState.update { it.copy(lastBackupLabel = "Saved at $now • Local") }
        showIslandToast("Snapshot Saved")
    }

    fun restoreDefaults() {
        scope.launch { repository.resetDefaults() }
        _uiState.update { state ->
            BubbleProUiState(
                currentTab = state.currentTab,
                activeModal = ActiveModal.NONE,
                installedApps = state.installedApps,
                overlayPermissionGranted = Settings.canDrawOverlays(appContext),
                notificationAccessEnabled = isNotificationListenerEnabled(appContext),
                freeformWindowSupported = isFreeformWindowSupported(appContext),
                detectedOemIslandFeatureName = detectOemIslandFeatureLabel(),
                systemOverlayRunning = state.systemOverlayRunning,
                lastBackupLabel = "Restored to Defaults",
            )
        }
        syncOverlayService()
        showIslandToast("Defaults Restored")
    }

    fun openModal(modal: ActiveModal, detailTitle: String = "") {
        if (modal == ActiveModal.ADD_DOCK_APP || modal == ActiveModal.ADD_FLOATING_APP || modal == ActiveModal.EDIT_FAVORITES) {
            loadInstalledApps()
        }
        _uiState.update { it.copy(activeModal = modal, settingsDetailTitle = detailTitle) }
    }

    fun dismissModal() {
        _uiState.update { it.copy(activeModal = ActiveModal.NONE) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    companion object {
        @Volatile
        private var instance: BubbleRuntimeController? = null

        fun getInstance(context: Context): BubbleRuntimeController {
            return instance ?: synchronized(this) {
                instance ?: BubbleRuntimeController(context.applicationContext).also { instance = it }
            }
        }

        fun isNotificationListenerEnabled(context: Context): Boolean {
            return NotificationManagerCompat
                .getEnabledListenerPackages(context)
                .contains(context.packageName)
        }
    }
}
