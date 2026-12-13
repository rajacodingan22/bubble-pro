package com.example.model

import androidx.compose.ui.graphics.Color

enum class NavTab(val label: String) {
    HOME("Home"),
    BUBBLE("Bubble"),
    ISLAND("Island"),
    WORKSPACE("Workspace"),
    STUDIO("Studio"),
    SETTINGS("Settings"),
}

enum class AppKind(val title: String, val accentColor: Color, val previewSummary: String) {
    YOUTUBE("YouTube", Color(0xFFFF1A1A), "Live Tech Showcase • 4K HDR"),
    CHROME("Chrome", Color(0xFF4C8DFF), "developer.android.com/compose"),
    DISCORD("Discord", Color(0xFF5865F2), "#design-lab • 12 online"),
    SPOTIFY("Spotify", Color(0xFF1ED760), "Good Days — Mixtape Radio"),
    NOTES("Notes", Color(0xFFFBBF24), "Sprint Q4 • Multitasking Spec"),
    MAPS("Maps", Color(0xFF34D399), "12 min • Downtown Express"),
    TELEGRAM("Telegram", Color(0xFF38BDF8), "Bubbi Group • 3 unread"),
    CALCULATOR("Calculator", Color(0xFFA78BFA), "Quick Expression Pad"),
}

data class FloatingWindowItem(
    val id: String,
    val app: AppKind,
    // In-app cards are previews only — Android cannot embed another app's
    // window. Tapping the app tile launches the real installed app.
    val subtitle: String = "In-app preview",
    val isPinned: Boolean = true,
)

enum class BubbiMood(val label: String, val statusText: String) {
    HAPPY("Happy", "Ready & Vibing"),
    WINK("Playful", "Feeling Snappy"),
    EXCITED("Boosted", "Turbo Multitask"),
    MUSIC("Music", "Grooving to Beats"),
    SLEEPY("Chill", "Low Power Zen"),
}

enum class IslandBuilderStyle(val label: String) {
    MUSIC_WAVE("Audio Wave"),
    MASCOT_LIVE("Bubbi Live"),
    MINIMAL_PILL("Minimal Glow"),
    DUAL_WIDGET("Dual Status"),
}

data class MusicTrack(
    val title: String,
    val artist: String,
    val glowColor: Color,
    val lyrics: List<String>,
)

data class WorkspaceProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val iconType: WorkspaceIconType,
    val badgeGradientStart: Color,
    val badgeGradientEnd: Color,
)

enum class WorkspaceIconType {
    SUN,
    GAMEPAD,
    BOOK,
    BRIEFCASE,
    SPARKLES,
}

data class AppPairItem(
    val id: String,
    val first: AppKind,
    val second: AppKind,
) {
    val label: String get() = "${first.title} + ${second.title}"
}

enum class LayoutPresetKind(val title: String) {
    SPLIT_50_50("Split 50/50"),
    STACK_TOP_BOTTOM("Top & Bottom"),
    FOCUS_70_30("Focus 70/30"),
    TRIPLE_PANE("Triple Grid"),
}

enum class ActiveModal {
    NONE,
    QUICK_CONTROLS,
    COMPATIBILITY,
    EDIT_FAVORITES,
    ADD_DOCK_APP,
    GESTURE_MAPPING,
    NOTIFICATIONS_PREVIEW,
    ADD_WORKSPACE,
    CUSTOM_THEME_PICKER,
    STUDIO_BUBBLE_CUSTOM,
    STUDIO_ANIMATION,
    STUDIO_ICON_PACKS,
    STUDIO_LAYOUT_PRESETS,
    SETTINGS_DETAIL,
    BUBBLE_PRO_PREMIUM,
    ASK_BUBBI,
}

private val FALLBACK_TRACK = MusicTrack(
    title = "No track",
    artist = "—",
    glowColor = Color(0xFF7C4DFF),
    lyrics = emptyList(),
)

private val FALLBACK_WORKSPACE = WorkspaceProfile(
    id = "daily",
    name = "Daily",
    subtitle = "Boost your daily use",
    iconType = WorkspaceIconType.SUN,
    badgeGradientStart = Color(0xFFFBBF24),
    badgeGradientEnd = Color(0xFFF97316),
)

data class BubbleProUiState(
    val currentTab: NavTab = NavTab.HOME,
    val bubbleActive: Boolean = true,
    val islandActive: Boolean = true,
    val bubbleDockEnabled: Boolean = true,
    val isDockSummoned: Boolean = false,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val showAllActiveWindows: Boolean = false,
    val favoriteApps: List<AppKind> = listOf(AppKind.YOUTUBE, AppKind.CHROME, AppKind.DISCORD, AppKind.SPOTIFY),
    val dockApps: List<AppKind> = listOf(AppKind.YOUTUBE, AppKind.CHROME, AppKind.DISCORD, AppKind.SPOTIFY),
    val activeWindows: List<FloatingWindowItem> = listOf(
        FloatingWindowItem("w_yt", AppKind.YOUTUBE),
        FloatingWindowItem("w_ch", AppKind.CHROME),
        FloatingWindowItem("w_dc", AppKind.DISCORD),
    ),
    val overlayWindows: List<FloatingWindowItem> = emptyList(),
    // Fallback playback sources (bundled generative audio in res/raw).
    // When the device has real music in MediaStore, the ViewModel replaces
    // this list with the device's actual songs.
    val tracks: List<MusicTrack> = listOf(
        MusicTrack(
            title = "Good Days",
            artist = "Bubbi Generative Audio",
            glowColor = Color(0xFF7C4DFF),
            lyrics = listOf(
                "♪ Generative tone session",
                "Good Days — Bubbi audio sketch (res/raw)",
                "Real MediaPlayer playback on-device",
                "Your own music is used automatically when available",
            ),
        ),
        MusicTrack(
            title = "Cosmic Drift",
            artist = "Bubbi Generative Audio",
            glowColor = Color(0xFF22D3EE),
            lyrics = listOf(
                "♪ Generative tone session",
                "Cosmic Drift — Bubbi audio sketch (res/raw)",
                "Real MediaPlayer playback on-device",
                "Your own music is used automatically when available",
            ),
        ),
        MusicTrack(
            title = "Midnight Glass",
            artist = "Bubbi Generative Audio",
            glowColor = Color(0xFFEC4899),
            lyrics = listOf(
                "♪ Generative tone session",
                "Midnight Glass — Bubbi audio sketch (res/raw)",
                "Real MediaPlayer playback on-device",
                "Your own music is used automatically when available",
            ),
        ),
    ),
    val currentTrackIndex: Int = 0,
    val isPlaying: Boolean = false,
    val trackProgressSec: Int = 0,
    val trackDurationSec: Int = 36,
    val musicSourceLabel: String = "Bubbi generative audio (res/raw)",
    val timerPresetMinutes: Int = 15,
    val timerSeconds: Int = 15 * 60,
    val isTimerRunning: Boolean = false,
    val stopwatchSeconds: Int = 0,
    val isStopwatchRunning: Boolean = false,
    val isIslandExpanded: Boolean = false,
    val islandToastText: String? = null,
    val bubbiMood: BubbiMood = BubbiMood.HAPPY,
    val bubbiTapNonce: Int = 0,
    val islandBuilderStyle: IslandBuilderStyle = IslandBuilderStyle.MUSIC_WAVE,
    val workspaces: List<WorkspaceProfile> = defaultWorkspaces(),
    val selectedWorkspaceId: String = "daily",
    val appPairs: List<AppPairItem> = listOf(
        AppPairItem("pair_1", AppKind.YOUTUBE, AppKind.CHROME),
        AppPairItem("pair_2", AppKind.DISCORD, AppKind.SPOTIFY),
    ),
    val selectedLayoutPreset: LayoutPresetKind = LayoutPresetKind.SPLIT_50_50,
    val selectedThemeIndex: Int = 0,
    val customThemeHue: Float = 258f,
    val bubbleSizeScale: Float = 1.0f,
    val animationSpeed: Float = 1.0f,
    val selectedIconShape: String = "Squircle",
    val tapGestureAction: String = "Expand Dynamic Island",
    val doubleTapGestureAction: String = "Cycle Bubbi Expression",
    val longPressGestureAction: String = "Toggle Floating Dock",
    // Real system states — refreshed from Android settings/services, never faked.
    val overlayPermissionGranted: Boolean = false,
    val overlayServiceRunning: Boolean = false,
    val accessibilityServiceEnabled: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val batteryProfile: String = "Balanced",
    val privacyShieldEnabled: Boolean = false,
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val ramUsageLabel: String = "--",
    val performancePercent: Int = -1,
    val freeStorageLabel: String = "--",
    val capturedNotifications: List<CapturedNotification> = emptyList(),
    val geminiQuestion: String = "",
    val geminiAnswer: String = "",
    val geminiLoading: Boolean = false,
    val geminiConfigured: Boolean = false,
    val reducedMotionEnabled: Boolean = false,
    val highContrastGlass: Boolean = false,
    val lastBackupLabel: String = "Today • Local Snapshot",
    val activeModal: ActiveModal = ActiveModal.NONE,
    val settingsDetailTitle: String = "",
    val statusBannerMessage: String? = null,
) {
    val currentTrack: MusicTrack
        get() = if (tracks.isEmpty()) {
            FALLBACK_TRACK
        } else {
            val safeIndex = ((currentTrackIndex % tracks.size) + tracks.size) % tracks.size
            tracks[safeIndex]
        }
    val currentLyricIndex: Int
        get() {
            val lyrics = currentTrack.lyrics
            if (lyrics.isEmpty()) return 0
            val safeProgress = trackProgressSec.coerceAtLeast(0)
            return (safeProgress / 4) % lyrics.size
        }
    val currentLyricLine: String get() = currentTrack.lyrics.getOrElse(currentLyricIndex) { "" }
    val nextLyricLine: String
        get() {
            val lyrics = currentTrack.lyrics
            if (lyrics.isEmpty()) return ""
            return lyrics[(currentLyricIndex + 1) % lyrics.size]
        }
    val activeWorkspace: WorkspaceProfile
        get() = workspaces.find { it.id == selectedWorkspaceId }
            ?: workspaces.firstOrNull()
            ?: FALLBACK_WORKSPACE
}

private fun defaultWorkspaces(): List<WorkspaceProfile> = listOf(
    WorkspaceProfile(
        id = "daily",
        name = "Daily",
        subtitle = "Boost your daily use",
        iconType = WorkspaceIconType.SUN,
        badgeGradientStart = Color(0xFFFBBF24),
        badgeGradientEnd = Color(0xFFF97316),
    ),
    WorkspaceProfile(
        id = "gaming",
        name = "Gaming",
        subtitle = "Game without limits",
        iconType = WorkspaceIconType.GAMEPAD,
        badgeGradientStart = Color(0xFFA78BFA),
        badgeGradientEnd = Color(0xFF6366F1),
    ),
    WorkspaceProfile(
        id = "study",
        name = "Study",
        subtitle = "Focus on learning",
        iconType = WorkspaceIconType.BOOK,
        badgeGradientStart = Color(0xFF60A5FA),
        badgeGradientEnd = Color(0xFF38BDF8),
    ),
    WorkspaceProfile(
        id = "work",
        name = "Work",
        subtitle = "Be more productive",
        iconType = WorkspaceIconType.BRIEFCASE,
        badgeGradientStart = Color(0xFFFCD34D),
        badgeGradientEnd = Color(0xFFD97706),
    ),
)
