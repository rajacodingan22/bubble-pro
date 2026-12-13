package com.example.runtime

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.data.BubblePreferencesRepository
import com.example.model.ActiveModal
import com.example.model.AppKind
import com.example.model.AppPairItem
import com.example.model.BubbiMood
import com.example.model.BubbleProUiState
import com.example.model.FloatingWindowItem
import com.example.model.IslandBuilderStyle
import com.example.model.LayoutPresetKind
import com.example.model.NavTab
import com.example.model.WorkspaceIconType
import com.example.model.WorkspaceProfile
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

class BubbleRuntimeController private constructor(
    private val appContext: Context,
) {
    private val repository = BubblePreferencesRepository(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(
        BubbleProUiState(
            overlayPermissionGranted = Settings.canDrawOverlays(appContext),
            notificationAccessEnabled = isNotificationListenerEnabled(appContext),
        )
    )
    val uiState: StateFlow<BubbleProUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null

    init {
        scope.launch {
            val saved = repository.settingsFlow.first()
            val layout = runCatching { LayoutPresetKind.valueOf(saved.selectedLayoutName) }
                .getOrDefault(LayoutPresetKind.SPLIT_50_50)
            _uiState.update {
                it.copy(
                    bubbleActive = saved.bubbleActive,
                    islandActive = saved.islandActive,
                    bubbleDockEnabled = saved.bubbleDockEnabled,
                    selectedThemeIndex = saved.selectedThemeIndex,
                    selectedWorkspaceId = saved.selectedWorkspaceId,
                    selectedLayoutPreset = layout,
                    overlayPermissionGranted = Settings.canDrawOverlays(appContext),
                    notificationAccessEnabled = isNotificationListenerEnabled(appContext),
                )
            }
            syncOverlayService()
        }

        // Background-resilient 1-second loop for Dynamic Island lyrics, timer & stopwatch across all apps
        scope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value
                if (current.isTimerRunning || current.isStopwatchRunning || current.isPlaying) {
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
                        val nextTrackProgress = if (state.isPlaying) {
                            if (state.trackProgressSec + 1 >= state.trackDurationSec) 0 else state.trackProgressSec + 1
                        } else {
                            state.trackProgressSec
                        }
                        state.copy(
                            timerSeconds = nextTimer,
                            isTimerRunning = keepTimerRunning,
                            stopwatchSeconds = nextStopwatch,
                            trackProgressSec = nextTrackProgress,
                        )
                    }
                }
            }
        }
    }

    fun refreshSystemPermissions() {
        val canDraw = Settings.canDrawOverlays(appContext)
        val notifAccess = isNotificationListenerEnabled(appContext)
        _uiState.update {
            it.copy(
                overlayPermissionGranted = canDraw,
                notificationAccessEnabled = notifAccess,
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

    fun launchNativeAppFreeform(context: Context, app: AppKind) {
        if (app.packageName.isBlank()) {
            showIslandToast("${app.title} runs in Floating Window")
            return
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent == null) {
            showIslandToast("${app.title} app not installed")
            return
        }
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
        )
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            ActivityOptions.makeBasic().apply {
                val dm = context.resources.displayMetrics
                val left = (dm.widthPixels * 0.10f).toInt()
                val top = (dm.heightPixels * 0.16f).toInt()
                val right = (dm.widthPixels * 0.90f).toInt()
                val bottom = (dm.heightPixels * 0.72f).toInt()
                setLaunchBounds(Rect(left, top, right, bottom))
            }
        } else {
            null
        }
        runCatching {
            if (options != null) {
                context.startActivity(launchIntent, options.toBundle())
            } else {
                context.startActivity(launchIntent)
            }
            showIslandToast("${app.title} Multi-Window")
        }.onFailure {
            showIslandToast("Unable to pop ${app.title}")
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
            val updatedOverlays = state.overlayWindows.map {
                if (it.id == id) it.copy(isLarge = !it.isLarge) else it
            }
            val updatedActive = state.activeWindows.map {
                if (it.id == id) it.copy(isLarge = !it.isLarge) else it
            }
            state.copy(overlayWindows = updatedOverlays, activeWindows = updatedActive)
        }
    }

    fun dismissWindowPreview(id: String? = null) {
        _uiState.update { state ->
            val next = if (id == null) emptyList() else state.overlayWindows.filterNot { it.id == id }
            state.copy(overlayWindows = next)
        }
    }

    fun toggleFavoriteApp(app: AppKind) {
        _uiState.update { state ->
            val updated = if (app in state.favoriteApps) {
                if (state.favoriteApps.size > 1) state.favoriteApps - app else state.favoriteApps
            } else {
                state.favoriteApps + app
            }
            state.copy(favoriteApps = updated)
        }
    }

    fun addAppToDock(app: AppKind) {
        _uiState.update { state ->
            val updated = if (app in state.dockApps) state.dockApps else state.dockApps + app
            state.copy(dockApps = updated, activeModal = ActiveModal.NONE)
        }
    }

    fun launchAppPair(pair: AppPairItem) {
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
                overlayPermissionGranted = Settings.canDrawOverlays(appContext),
                notificationAccessEnabled = isNotificationListenerEnabled(appContext),
                systemOverlayRunning = state.systemOverlayRunning,
                lastBackupLabel = "Restored to Defaults",
            )
        }
        syncOverlayService()
        showIslandToast("Defaults Restored")
    }

    fun openModal(modal: ActiveModal, detailTitle: String = "") {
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
