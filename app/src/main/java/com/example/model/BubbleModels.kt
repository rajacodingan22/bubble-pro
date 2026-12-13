package com.example.model

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color

enum class NavTab(val label: String) {
    HOME("Home"),
    BUBBLE("Bubble"),
    ISLAND("Island"),
    WORKSPACE("Workspace"),
    STUDIO("Studio"),
    SETTINGS("Settings"),
}

enum class AppKind(
    val title: String,
    val accentColor: Color,
    val previewSummary: String,
    val packageName: String,
    val defaultWebUrl: String?,
) {
    YOUTUBE("YouTube", Color(0xFFFF1A1A), "Live Tech Showcase • 4K HDR", "com.google.android.youtube", "https://m.youtube.com"),
    CHROME("Chrome", Color(0xFF4C8DFF), "developer.android.com/compose", "com.android.chrome", "https://www.google.com"),
    DISCORD("Discord", Color(0xFF5865F2), "#design-lab • 12 online", "com.discord", "https://discord.com/app"),
    SPOTIFY("Spotify", Color(0xFF1ED760), "Good Days — Mixtape Radio", "com.spotify.music", "https://open.spotify.com"),
    NOTES("Notes", Color(0xFFFBBF24), "Sprint Q4 • Multitasking Spec", "", null),
    MAPS("Maps", Color(0xFF34D399), "12 min • Downtown Express", "com.google.android.apps.maps", "https://maps.google.com"),
    TELEGRAM("Telegram", Color(0xFF38BDF8), "Bubbi Group • 3 unread", "org.telegram.messenger", "https://web.telegram.org"),
    CALCULATOR("Calculator", Color(0xFFA78BFA), "Quick Expression Pad", "com.google.android.calculator", null),
}

data class FloatingWindowItem(
    val id: String,
    val app: AppKind,
    val subtitle: String = "Floating Window",
    val isPinned: Boolean = true,
    val isMinimized: Boolean = false,
    val isLarge: Boolean = false,
    val widthDp: Float = 274f,
    val heightDp: Float = 156f,
    val customLabel: String? = null,
    val customPackageName: String? = null,
) {
    val displayTitle: String get() = customLabel?.takeIf { it.isNotBlank() } ?: app.title
    val launchPackage: String? get() = customPackageName?.takeIf { it.isNotBlank() } ?: app.packageName.ifBlank { null }
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val matchingAppKind: AppKind? = null,
)

data class DockShortcutItem(
    val id: String,
    val label: String,
    val packageName: String? = null,
    val appKind: AppKind? = null,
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

enum class IslandPlacementMode(val label: String, val subtitle: String) {
    BELOW_CAMERA("Clear Camera", "Auto sits cleanly below front camera cutout"),
    WRAP_CAMERA("Wrap Punch-Hole", "Wraps around center camera cutout"),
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
    ADD_FLOATING_APP,
    ADD_DOCK_APP,
    GESTURE_MAPPING,
    NOTIFICATIONS_PREVIEW,
    ADD_WORKSPACE,
    CUSTOM_THEME_PICKER,
    STUDIO_BUBBLE_CUSTOM,
    STUDIO_ANIMATION,
    STUDIO_ICON_PACKS,
    STUDIO_LAYOUT_PRESETS,
    ISLAND_PLACEMENT,
    SETTINGS_DETAIL,
    BUBBLE_PRO_PREMIUM,
}

data class BubbleProUiState(
    val currentTab: NavTab = NavTab.HOME,
    val bubbleActive: Boolean = true,
    val islandActive: Boolean = true,
    val bubbleDockEnabled: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val preferNativeFloatingApps: Boolean = true,
    val freeformWindowSupported: Boolean = false,
    val freeformWidthFraction: Float = 0.78f,
    val freeformHeightFraction: Float = 0.56f,
    val isDockSummoned: Boolean = false,
    val searchQuery: String = "",
    val isSearchVisible: Boolean = false,
    val showAllActiveWindows: Boolean = false,
    val favoriteApps: List<AppKind> = listOf(AppKind.YOUTUBE, AppKind.CHROME, AppKind.DISCORD, AppKind.SPOTIFY),
    val customFavoriteShortcuts: List<DockShortcutItem> = defaultDockShortcuts(),
    val dockApps: List<AppKind> = listOf(AppKind.YOUTUBE, AppKind.CHROME, AppKind.DISCORD, AppKind.SPOTIFY),
    val customDockShortcuts: List<DockShortcutItem> = defaultDockShortcuts(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val activeWindows: List<FloatingWindowItem> = listOf(
        FloatingWindowItem("w_yt", AppKind.YOUTUBE),
        FloatingWindowItem("w_ch", AppKind.CHROME),
        FloatingWindowItem("w_dc", AppKind.DISCORD),
    ),
    val overlayWindows: List<FloatingWindowItem> = emptyList(),
    val tracks: List<MusicTrack> = listOf(
        MusicTrack(
            title = "Good Days",
            artist = "Sunset Mix",
            glowColor = Color(0xFF7C4DFF),
            lyrics = listOf(
                "Golden skies",
                "Floating through the quiet city lights",
                "Beat drops slow",
                "All the static fades wherever we go",
                "Sunlight on the glass",
                "Leaving every heavy thought behind tonight",
            ),
        ),
        MusicTrack(
            title = "Cosmic Drift",
            artist = "Bubbi Lo-Fi",
            glowColor = Color(0xFF22D3EE),
            lyrics = listOf(
                "Midnight orbit",
                "Soft electric echoes in the breeze",
                "Neon glow",
                "Stardust in our headphones while the hours pass",
            ),
        ),
        MusicTrack(
            title = "Midnight Glass",
            artist = "Aurora Pulse",
            glowColor = Color(0xFFEC4899),
            lyrics = listOf(
                "Violet horizon",
                "Every single heartbeat leaves a spark",
                "Open skies",
                "Watching all the constellations drift slowly by",
            ),
        ),
    ),
    val currentTrackIndex: Int = 0,
    val isPlaying: Boolean = false,
    val trackProgressSec: Int = 0,
    val trackDurationSec: Int = 218,
    val preferExternalMedia: Boolean = true,
    val autoHideIslandWhenIdle: Boolean = true,
    val externalMediaActive: Boolean = false,
    val externalMediaTitle: String = "",
    val externalMediaArtist: String = "",
    val externalMediaPackage: String = "",
    val externalMediaAppLabel: String = "",
    val externalMediaArtwork: Bitmap? = null,
    val externalMediaPlaying: Boolean = false,
    val externalMediaProgressSec: Int = 0,
    val externalMediaDurationSec: Int = 180,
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
    val islandPlacementMode: IslandPlacementMode = IslandPlacementMode.BELOW_CAMERA,
    val exclusiveIslandMode: Boolean = true,
    val detectedOemIslandFeatureName: String = "Magic Ring / Mini Capsule",
    val islandOffsetXDp: Float = 0f,
    val islandOffsetYDp: Float = 0f,
    val detectedSafeTopDp: Float = 36f,
    val detectedCutoutTopDp: Float = 8f,
    val detectedCutoutBottomDp: Float = 34f,
    val detectedCutoutCenterOffsetXDp: Float = 0f,
    val detectedCenterCutoutWidthDp: Float = 0f,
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
    val overlayPermissionGranted: Boolean = false,
    val systemOverlayRunning: Boolean = false,
    val accessibilityServiceEnabled: Boolean = true,
    val notificationAccessEnabled: Boolean = false,
    val batteryProfile: String = "Balanced",
    val privacyShieldEnabled: Boolean = true,
    val reducedMotionEnabled: Boolean = false,
    val highContrastGlass: Boolean = false,
    val lastBackupLabel: String = "Today • Local Snapshot",
    val activeModal: ActiveModal = ActiveModal.NONE,
    val settingsDetailTitle: String = "",
    val statusBannerMessage: String? = null,
) {
    val currentTrack: MusicTrack get() = tracks[currentTrackIndex % tracks.size]
    val currentLyricIndex: Int get() = (trackProgressSec / 4) % currentTrack.lyrics.size
    val currentLyricLine: String get() = currentTrack.lyrics[currentLyricIndex]
    val nextLyricLine: String get() = currentTrack.lyrics[(currentLyricIndex + 1) % currentTrack.lyrics.size]
    val activeWorkspace: WorkspaceProfile get() = workspaces.find { it.id == selectedWorkspaceId } ?: workspaces.first()

    val isShowingExternalMedia: Boolean
        get() = preferExternalMedia && externalMediaActive && externalMediaTitle.isNotBlank()
    val hasActiveIslandMediaOrEvent: Boolean
        get() = isShowingExternalMedia ||
            isPlaying ||
            isTimerRunning ||
            isStopwatchRunning ||
            !islandToastText.isNullOrBlank() ||
            isIslandExpanded
    val shouldShowSystemIsland: Boolean
        get() = islandActive && (!autoHideIslandWhenIdle || hasActiveIslandMediaOrEvent)
    val activeDisplayTrackTitle: String
        get() = if (isShowingExternalMedia) externalMediaTitle
        else if (isPlaying) currentTrack.title
        else if (externalMediaActive && externalMediaTitle.isNotBlank()) externalMediaTitle
        else "No Media Playing"
    val activeDisplayTrackArtist: String
        get() = if (isShowingExternalMedia) {
            listOfNotNull(
                externalMediaAppLabel.takeIf { it.isNotBlank() },
                externalMediaArtist.takeIf { it.isNotBlank() },
            ).joinToString(" • ").ifBlank { "Android Media" }
        } else if (isPlaying) {
            currentTrack.artist
        } else {
            "Play Spotify or media to sync"
        }
    val activeDisplayIsPlaying: Boolean
        get() = if (isShowingExternalMedia) externalMediaPlaying else isPlaying
    val activeDisplayProgressSec: Int
        get() = if (isShowingExternalMedia) externalMediaProgressSec else trackProgressSec
    val activeDisplayDurationSec: Int
        get() = if (isShowingExternalMedia) externalMediaDurationSec.coerceAtLeast(1) else trackDurationSec
}

fun defaultDockShortcuts(): List<DockShortcutItem> = listOf(
    DockShortcutItem("app_YOUTUBE", AppKind.YOUTUBE.title, AppKind.YOUTUBE.packageName, AppKind.YOUTUBE),
    DockShortcutItem("app_CHROME", AppKind.CHROME.title, AppKind.CHROME.packageName, AppKind.CHROME),
    DockShortcutItem("app_DISCORD", AppKind.DISCORD.title, AppKind.DISCORD.packageName, AppKind.DISCORD),
    DockShortcutItem("app_SPOTIFY", AppKind.SPOTIFY.title, AppKind.SPOTIFY.packageName, AppKind.SPOTIFY),
)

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
