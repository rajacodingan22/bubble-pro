package com.example.ui.viewmodel

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.BubbleMusicPlayer
import com.example.core.DeviceInfo
import com.example.core.DeviceSong
import com.example.core.GeminiClient
import com.example.data.BubblePreferencesRepository
import com.example.data.decodeWorkspaces
import com.example.data.encodeWorkspaces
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
import com.example.service.NotificationBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class BubbleProViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BubblePreferencesRepository(application.applicationContext)
    private val appContext get() = getApplication<Application>().applicationContext

    private val musicPlayer = BubbleMusicPlayer(application.applicationContext).apply {
        onCompletion = { onTrackCompleted() }
        onError = { message ->
            _uiState.update { it.copy(isPlaying = false, statusBannerMessage = "Audio error: $message") }
        }
    }

    private var deviceSongs: List<DeviceSong> = emptyList()
    private var usingDeviceMusic = false
    private var huePersistJob: Job? = null

    private val rawTrackIds = listOf(
        R.raw.track_good_days,
        R.raw.track_cosmic_drift,
        R.raw.track_midnight_glass,
    )

    private val _uiState = MutableStateFlow(BubbleProUiState())
    val uiState: StateFlow<BubbleProUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = runCatching { repository.settingsFlow.first() }.getOrNull()
            if (saved != null) {
                val layout = runCatching { LayoutPresetKind.valueOf(saved.selectedLayoutName) }
                    .getOrDefault(LayoutPresetKind.SPLIT_50_50)
                val customs = decodeWorkspaces(saved.customWorkspacesJson)
                _uiState.update { state ->
                    val merged = (state.workspaces + customs).distinctBy { it.id }
                    state.copy(
                        bubbleActive = saved.bubbleActive,
                        islandActive = saved.islandActive,
                        bubbleDockEnabled = saved.bubbleDockEnabled,
                        selectedThemeIndex = saved.selectedThemeIndex,
                        customThemeHue = saved.customThemeHue,
                        workspaces = merged,
                        selectedWorkspaceId = saved.selectedWorkspaceId,
                        selectedLayoutPreset = layout,
                    )
                }
            }
        }
        refreshSystemPermissions()
        refreshDeviceStats()
        loadDeviceMusicIfAvailable()

        // Live Timer, Stopwatch & real MediaPlayer progress ticker.
        // Device-stats/bridge refresh interval depends on battery profile:
        // Turbo = 5s, Balanced = 15s, Eco = 30s (real polling difference).
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(1000L)
                tick++
                val current = _uiState.value
                if (current.isTimerRunning || current.isStopwatchRunning || current.isPlaying) {
                    val timerFinished = current.isTimerRunning && current.timerSeconds <= 1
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
                        // Progress comes from the real player, not a fake counter.
                        val realPosition = if (state.isPlaying) musicPlayer.positionSec else state.trackProgressSec
                        val realDuration = if (state.isPlaying && musicPlayer.durationSec > 0) {
                            musicPlayer.durationSec
                        } else {
                            state.trackDurationSec
                        }
                        state.copy(
                            timerSeconds = nextTimer,
                            isTimerRunning = keepTimerRunning,
                            stopwatchSeconds = nextStopwatch,
                            trackProgressSec = realPosition.coerceIn(0, realDuration.coerceAtLeast(1)),
                            trackDurationSec = realDuration,
                        )
                    }
                    if (timerFinished) {
                        beepTimerDone()
                        _uiState.update { it.copy(statusBannerMessage = "Timer selesai") }
                        showIslandToast("Timer selesai")
                    }
                }
                val interval = when (current.batteryProfile) {
                    "Turbo 120Hz" -> 5
                    "Eco Sleep" -> 30
                    else -> 15
                }
                if (tick % interval == 0) {
                    refreshDeviceStats()
                    _uiState.update {
                        it.copy(
                            capturedNotifications = NotificationBridge.snapshot(),
                            overlayServiceRunning = BubbleOverlayService.isRunning,
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        musicPlayer.release()
        super.onCleared()
    }

    private fun beepTimerDone() {
        viewModelScope.launch {
            val tone = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 100) }.getOrNull()
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 600)
            delay(750L)
            runCatching { tone?.release() }
        }
    }

    fun refreshSystemPermissions() {
        val ctx = appContext
        _uiState.update {
            it.copy(
                overlayPermissionGranted = DeviceInfo.canDrawOverlays(ctx),
                overlayServiceRunning = BubbleOverlayService.isRunning,
                accessibilityServiceEnabled = DeviceInfo.isOurAccessibilityEnabled(ctx),
                notificationAccessEnabled = DeviceInfo.isOurNotificationListenerEnabled(ctx),
                capturedNotifications = NotificationBridge.snapshot(),
                geminiConfigured = GeminiClient.isConfigured(),
            )
        }
        if (!usingDeviceMusic) loadDeviceMusicIfAvailable()
    }

    fun refreshDeviceStats() {
        val stats = DeviceInfo.stats(appContext)
        _uiState.update {
            it.copy(
                batteryPercent = stats.batteryPercent,
                isCharging = stats.isCharging,
                ramUsageLabel = DeviceInfo.ramLabel(stats),
                performancePercent = stats.performancePercent,
                freeStorageLabel = String.format(Locale.US, "%.1f GB free", stats.freeStorageGb),
            )
        }
    }

    private fun loadDeviceMusicIfAvailable() {
        viewModelScope.launch {
            val songs = withContext(Dispatchers.IO) { DeviceInfo.deviceMusic(appContext) }
            if (songs.isEmpty() || usingDeviceMusic) return@launch
            usingDeviceMusic = true
            deviceSongs = songs
            val colors = listOf(
                Color(0xFF7C4DFF), Color(0xFF22D3EE), Color(0xFFEC4899), Color(0xFF34D399),
            )
            val tracks = songs.mapIndexed { index, song ->
                com.example.model.MusicTrack(
                    title = song.title,
                    artist = song.artist,
                    glowColor = colors[index % colors.size],
                    lyrics = listOf("♪ ${song.title}", song.artist, "Diputar dari musik perangkat Anda"),
                )
            }
            val wasPlaying = musicPlayer.isPlaying
            if (wasPlaying) musicPlayer.pause()
            _uiState.update {
                it.copy(
                    tracks = tracks,
                    currentTrackIndex = 0,
                    trackProgressSec = 0,
                    trackDurationSec = songs.firstOrNull()?.durationSec ?: it.trackDurationSec,
                    isPlaying = false,
                    musicSourceLabel = "Musik perangkat Anda (MediaStore) • ${songs.size} lagu",
                )
            }
        }
    }

    private fun onTrackCompleted() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        val nextIndex = (state.currentTrackIndex + 1) % state.tracks.size
        _uiState.update { it.copy(currentTrackIndex = nextIndex, trackProgressSec = 0) }
        playCurrentTrack()
    }

    private fun playCurrentTrack(): Boolean {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return false
        val index = ((state.currentTrackIndex % state.tracks.size) + state.tracks.size) % state.tracks.size
        val played = if (usingDeviceMusic && deviceSongs.isNotEmpty()) {
            val song = deviceSongs[index % deviceSongs.size]
            musicPlayer.playUri(song.uri, "uri:${song.uri}")
        } else {
            musicPlayer.playRaw(rawTrackIds[index % rawTrackIds.size], "raw:$index")
        }
        if (played) {
            val duration = musicPlayer.durationSec
            _uiState.update {
                it.copy(
                    isPlaying = true,
                    trackProgressSec = musicPlayer.positionSec,
                    trackDurationSec = if (duration > 0) duration else it.trackDurationSec,
                    bubbiMood = BubbiMood.MUSIC,
                    bubbiTapNonce = it.bubbiTapNonce + 1,
                )
            }
        } else {
            _uiState.update { it.copy(isPlaying = false) }
        }
        return played
    }

    private var toastJob: kotlinx.coroutines.Job? = null

    fun showIslandToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(islandToastText = message) }
        toastJob = viewModelScope.launch {
            delay(1800L)
            _uiState.update { it.copy(islandToastText = null) }
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(currentTab = tab, statusBannerMessage = null) }
    }

    fun toggleBubbleActive() {
        val next = !_uiState.value.bubbleActive
        _uiState.update { it.copy(bubbleActive = next) }
        viewModelScope.launch { repository.setBubbleActive(next) }
    }

    fun toggleIslandActive() {
        val next = !_uiState.value.islandActive
        _uiState.update {
            it.copy(
                islandActive = next,
                isIslandExpanded = if (!next) false else it.isIslandExpanded,
            )
        }
        viewModelScope.launch { repository.setIslandActive(next) }
    }

    fun toggleBubbleDock() {
        val next = !_uiState.value.bubbleDockEnabled
        _uiState.update {
            it.copy(
                bubbleDockEnabled = next,
                isDockSummoned = if (!next) false else it.isDockSummoned,
            )
        }
        viewModelScope.launch { repository.setBubbleDockEnabled(next) }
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
        // Real launch: opens the actual installed app (freeform window when
        // the device supports it). Android cannot embed another app's window
        // inside ours, so the in-app card stays a preview of that launch.
        val launchedReal = DeviceInfo.launchAppKind(appContext, app, freeform = true)
        _uiState.update { state ->
            val existing = state.activeWindows.find { it.app == app }
            val launched = existing ?: FloatingWindowItem(
                id = "w_${app.name}_${System.currentTimeMillis()}",
                app = app,
                subtitle = if (launchedReal) "Real app launched" else "Preview — app not installed",
            )
            val updatedList = listOf(launched) + state.activeWindows.filterNot { it.app == app }
            val updatedOverlays = listOf(launched) + state.overlayWindows.filterNot { it.app == app }
            state.copy(
                activeWindows = updatedList,
                overlayWindows = updatedOverlays.take(2),
                bubbiMood = BubbiMood.EXCITED,
                bubbiTapNonce = state.bubbiTapNonce + 1,
                statusBannerMessage = if (launchedReal) {
                    null
                } else {
                    "${app.title} tidak terinstall di perangkat ini — tidak ada aplikasi asli yang dibuka."
                },
            )
        }
        showIslandToast(if (launchedReal) "${app.title} dibuka" else "${app.title} tidak terinstall")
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
            val next = (listOf(window) + state.overlayWindows.filterNot { it.id == window.id }).take(2)
            state.copy(overlayWindows = next)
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
        // Launch both apps for real (freeform where supported).
        val firstOk = DeviceInfo.launchAppKind(appContext, pair.first, freeform = true)
        val secondOk = DeviceInfo.launchAppKind(appContext, pair.second, freeform = true)
        _uiState.update { state ->
            val firstWindow = FloatingWindowItem("pair_${pair.first.name}", pair.first)
            val secondWindow = FloatingWindowItem("pair_${pair.second.name}", pair.second)
            val rest = state.activeWindows.filterNot { it.app == pair.first || it.app == pair.second }
            val missing = mutableListOf<String>()
            if (!firstOk) missing += pair.first.title
            if (!secondOk) missing += pair.second.title
            state.copy(
                activeWindows = listOf(firstWindow, secondWindow) + rest,
                overlayWindows = listOf(firstWindow, secondWindow),
                currentTab = NavTab.BUBBLE,
                bubbiMood = BubbiMood.EXCITED,
                bubbiTapNonce = state.bubbiTapNonce + 1,
                statusBannerMessage = if (missing.isEmpty()) null else {
                    "Tidak terinstall: ${missing.joinToString(", ")} — pasangan tetap ditampilkan sebagai preview."
                },
            )
        }
        showIslandToast("${pair.first.title} + ${pair.second.title} dibuka")
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            musicPlayer.pause()
            _uiState.update { state ->
                state.copy(
                    isPlaying = false,
                    trackProgressSec = musicPlayer.positionSec,
                    bubbiMood = BubbiMood.HAPPY,
                    bubbiTapNonce = state.bubbiTapNonce + 1,
                )
            }
        } else {
            playCurrentTrack()
        }
    }

    fun nextTrack() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        val next = (state.currentTrackIndex + 1) % state.tracks.size
        _uiState.update { it.copy(currentTrackIndex = next, trackProgressSec = 0) }
        musicPlayer.release()
        playCurrentTrack()
    }

    fun previousTrack() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        val prev = if (state.currentTrackIndex <= 0) state.tracks.lastIndex else state.currentTrackIndex - 1
        _uiState.update { it.copy(currentTrackIndex = prev, trackProgressSec = 0) }
        musicPlayer.release()
        playCurrentTrack()
    }

    fun seekTrackTo(seconds: Int) {
        val state = _uiState.value
        val maxSec = (state.trackDurationSec - 1).coerceAtLeast(0)
        val safe = seconds.coerceIn(0, maxSec)
        musicPlayer.seekTo(safe)
        _uiState.update { it.copy(trackProgressSec = safe) }
    }

    fun seekToLyricLine(lyricIndex: Int) {
        val state = _uiState.value
        val count = state.currentTrack.lyrics.size.coerceAtLeast(1)
        val safeIdx = lyricIndex.coerceIn(0, count - 1)
        val cycleSec = count * 4
        val baseCycle = (state.trackProgressSec / cycleSec) * cycleSec
        val maxSec = (state.trackDurationSec - 1).coerceAtLeast(0)
        val targetSec = (baseCycle + safeIdx * 4).coerceIn(0, maxSec)
        seekTrackTo(targetSec)
        if (!musicPlayer.isPlaying) playCurrentTrack()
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
        viewModelScope.launch { repository.setWorkspaceId(id) }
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
        // Persist the FULL custom profile (not just its id) so it survives restart.
        val defaultIds = setOf("daily", "gaming", "study", "work")
        val customs = _uiState.value.workspaces.filterNot { it.id in defaultIds }
        viewModelScope.launch {
            repository.setCustomWorkspacesJson(encodeWorkspaces(customs))
            repository.setWorkspaceId(newId)
        }
    }

    fun selectLayoutPreset(preset: LayoutPresetKind) {
        _uiState.update { it.copy(selectedLayoutPreset = preset) }
        viewModelScope.launch { repository.setLayoutName(preset.name) }
    }

    fun selectThemePreset(index: Int) {
        _uiState.update { it.copy(selectedThemeIndex = index, activeModal = ActiveModal.NONE) }
        viewModelScope.launch { repository.setThemeIndex(index) }
    }

    fun setCustomThemeHue(hue: Float) {
        _uiState.update { it.copy(selectedThemeIndex = -1, customThemeHue = hue) }
        // Debounced persistence: the slider fires every drag tick; only the
        // settled hue (and theme index -1) is written to DataStore.
        huePersistJob?.cancel()
        huePersistJob = viewModelScope.launch {
            delay(350L)
            repository.setCustomThemeHue(hue)
            repository.setThemeIndex(-1)
        }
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

    /**
     * Real overlay flow: no permission -> open the system "Display over other
     * apps" settings; permission granted -> start/stop the real floating
     * bubble foreground service. State always reflects the system truth.
     */
    fun toggleOverlayPermission() {
        val ctx = appContext
        refreshSystemPermissions()
        if (!DeviceInfo.canDrawOverlays(ctx)) {
            val opened = DeviceInfo.openOverlaySettings(ctx)
            _uiState.update {
                it.copy(
                    overlayPermissionGranted = false,
                    statusBannerMessage = if (opened) {
                        "Aktifkan izin 'Display over other apps' untuk Bubble Pro, lalu kembali ke aplikasi."
                    } else {
                        "Tidak bisa membuka pengaturan overlay di perangkat ini."
                    },
                )
            }
            return
        }
        if (BubbleOverlayService.isRunning) {
            BubbleOverlayService.stop(ctx)
            _uiState.update { it.copy(overlayPermissionGranted = true, overlayServiceRunning = false) }
            showIslandToast("Floating bubble dimatikan")
        } else {
            runCatching { BubbleOverlayService.start(ctx) }
                .onSuccess {
                    _uiState.update { it.copy(overlayPermissionGranted = true, overlayServiceRunning = true) }
                    showIslandToast("Floating bubble aktif di atas aplikasi lain")
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            overlayPermissionGranted = true,
                            overlayServiceRunning = false,
                            statusBannerMessage = "Gagal memulai floating bubble: ${error.message}",
                        )
                    }
                }
        }
    }

    fun toggleAccessibilityService() {
        val ctx = appContext
        refreshSystemPermissions()
        val opened = DeviceInfo.openAccessibilitySettings(ctx)
        _uiState.update {
            it.copy(
                accessibilityServiceEnabled = DeviceInfo.isOurAccessibilityEnabled(ctx),
                statusBannerMessage = if (opened) {
                    "Kelola 'Bubble Pro' di Pengaturan Accessibility sistem. Status di sini membaca pengaturan asli."
                } else {
                    "Tidak bisa membuka Pengaturan Accessibility di perangkat ini."
                },
            )
        }
    }

    fun toggleNotificationAccess() {
        val ctx = appContext
        refreshSystemPermissions()
        val opened = DeviceInfo.openNotificationListenerSettings(ctx)
        _uiState.update {
            it.copy(
                notificationAccessEnabled = DeviceInfo.isOurNotificationListenerEnabled(ctx),
                statusBannerMessage = if (opened) {
                    "Aktifkan 'Bubble Pro' di Notification Access. Notifikasi asli akan tampil di Island."
                } else {
                    "Tidak bisa membuka Notification Access di perangkat ini."
                },
            )
        }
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
        // Real effect: MainActivity applies/clears WindowManager FLAG_SECURE
        // from this state, which makes Android block screenshots and screen
        // recording of Bubble Pro windows at the system level.
        val next = !_uiState.value.privacyShieldEnabled
        _uiState.update { it.copy(privacyShieldEnabled = next) }
        showIslandToast(if (next) "Privacy Shield ON — screenshot diblokir" else "Privacy Shield OFF")
    }

    fun toggleReducedMotion() {
        // Only flips the reduced-motion flag; the user's chosen animation
        // speed is preserved (reduced motion is honored per-animation).
        _uiState.update { it.copy(reducedMotionEnabled = !it.reducedMotionEnabled) }
    }

    fun toggleHighContrastGlass() {
        _uiState.update { it.copy(highContrastGlass = !it.highContrastGlass) }
    }

    fun createBackupSnapshot() {
        viewModelScope.launch {
            val state = _uiState.value
            val result = withContext(Dispatchers.IO) {
                try {
                    val now = System.currentTimeMillis()
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(java.util.Date(now))
                    val payload = JSONObject()
                        .put("app", "Bubble Pro")
                        .put("exportedAtEpochMs", now)
                        .put("bubbleActive", state.bubbleActive)
                        .put("islandActive", state.islandActive)
                        .put("bubbleDockEnabled", state.bubbleDockEnabled)
                        .put("selectedThemeIndex", state.selectedThemeIndex)
                        .put("customThemeHue", state.customThemeHue.toDouble())
                        .put("selectedWorkspaceId", state.selectedWorkspaceId)
                        .put("selectedLayoutPreset", state.selectedLayoutPreset.name)
                        .put("batteryProfile", state.batteryProfile)
                        .put("workspaces", org.json.JSONArray(encodeWorkspaces(state.workspaces)))
                        .put("favoriteApps", org.json.JSONArray(state.favoriteApps.map { it.name }))
                        .put("dockApps", org.json.JSONArray(state.dockApps.map { it.name }))
                    val baseDir = appContext.getExternalFilesDir(null) ?: appContext.filesDir
                    val backupDir = File(baseDir, "backups").apply { mkdirs() }
                    val file = File(backupDir, "bubble-pro-backup-$stamp.json")
                    file.writeText(payload.toString(2))
                    Result.success(file)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            result.fold(
                onSuccess = { file ->
                    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date())
                    val kb = (file.length() / 1024).coerceAtLeast(1)
                    _uiState.update {
                        it.copy(
                            lastBackupLabel = "Saved at $time • $kb KB • ${file.name}",
                            statusBannerMessage = "Backup nyata tersimpan: ${file.absolutePath}",
                        )
                    }
                    showIslandToast("Snapshot tersimpan (${file.name})")
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(statusBannerMessage = "Backup gagal: ${error.message}")
                    }
                    showIslandToast("Backup gagal")
                },
            )
        }
    }

    fun updateGeminiQuestion(question: String) {
        _uiState.update { it.copy(geminiQuestion = question) }
    }

    fun askGemini() {
        val question = _uiState.value.geminiQuestion.trim()
        if (question.isEmpty()) return
        if (!GeminiClient.isConfigured()) {
            _uiState.update {
                it.copy(
                    geminiConfigured = false,
                    geminiAnswer = "GEMINI_API_KEY belum dikonfigurasi. Buat file .env di root proyek berisi baris GEMINI_API_KEY=<key Anda> (pakai .env.example sebagai panduan), lalu rebuild aplikasi. Tidak ada jawaban palsu yang dibuat.",
                )
            }
            return
        }
        _uiState.update { it.copy(geminiLoading = true, geminiAnswer = "") }
        viewModelScope.launch {
            GeminiClient.ask(question).fold(
                onSuccess = { answer ->
                    _uiState.update { it.copy(geminiLoading = false, geminiAnswer = answer) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(geminiLoading = false, geminiAnswer = "Gemini gagal: ${error.message}")
                    }
                },
            )
        }
    }

    fun restoreDefaults() {
        viewModelScope.launch { repository.resetDefaults() }
        musicPlayer.pause()
        _uiState.update { state ->
            BubbleProUiState(
                currentTab = state.currentTab,
                activeModal = ActiveModal.NONE,
                lastBackupLabel = "Restored to Defaults",
            ).copy(geminiConfigured = GeminiClient.isConfigured())
        }
        refreshSystemPermissions()
        refreshDeviceStats()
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
}
