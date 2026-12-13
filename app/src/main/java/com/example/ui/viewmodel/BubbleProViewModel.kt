package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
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
import com.example.runtime.BubbleRuntimeController
import kotlinx.coroutines.flow.StateFlow

class BubbleProViewModel(application: Application) : AndroidViewModel(application) {

    private val controller = BubbleRuntimeController.getInstance(application.applicationContext)

    val uiState: StateFlow<BubbleProUiState> = controller.uiState

    fun refreshSystemPermissions() = controller.refreshSystemPermissions()
    fun openOverlayPermissionSettings(context: Context) = controller.openOverlayPermissionSettings(context)
    fun openNotificationAccessSettings(context: Context) = controller.openNotificationAccessSettings(context)
    fun openOemDynamicIslandSettings(context: Context) = controller.openOemDynamicIslandSettings(context)
    fun openDeveloperFreeformSettings(context: Context) = controller.openDeveloperFreeformSettings(context)
    fun launchSmartApp(context: Context, app: AppKind) = controller.launchSmartApp(context, app)
    fun launchInstalledAppAsFloating(context: Context, appInfo: InstalledAppInfo) =
        controller.launchInstalledAppAsFloating(context, appInfo)
    fun launchFloatingWindowItem(context: Context, window: FloatingWindowItem) =
        controller.launchFloatingWindowItem(context, window)
    fun launchNativeAppFreeform(context: Context, app: AppKind) = controller.launchNativeAppFreeform(context, app)
    fun launchNativePackageFreeform(context: Context, packageName: String, label: String) =
        controller.launchNativePackageFreeform(context, packageName, label)
    fun launchDockShortcut(context: Context, shortcut: DockShortcutItem) =
        controller.launchDockShortcut(context, shortcut)
    fun loadInstalledApps() = controller.loadInstalledApps()

    fun showIslandToast(message: String) = controller.showIslandToast(message)
    fun selectTab(tab: NavTab) = controller.selectTab(tab)
    fun toggleBubbleActive() = controller.toggleBubbleActive()
    fun toggleIslandActive() = controller.toggleIslandActive()
    fun toggleBubbleDock() = controller.toggleBubbleDock()
    fun toggleAutoStartOnBoot() = controller.toggleAutoStartOnBoot()
    fun toggleExclusiveIslandMode() = controller.toggleExclusiveIslandMode()
    fun togglePreferNativeFloatingApps() = controller.togglePreferNativeFloatingApps()
    fun toggleAutoHideIslandWhenIdle() = controller.toggleAutoHideIslandWhenIdle()
    fun summonBubbleDock(summoned: Boolean) = controller.summonBubbleDock(summoned)
    fun toggleDockSummoned() = controller.toggleDockSummoned()
    fun toggleSearchVisibility() = controller.toggleSearchVisibility()
    fun updateSearchQuery(query: String) = controller.updateSearchQuery(query)
    fun toggleShowAllActiveWindows() = controller.toggleShowAllActiveWindows()

    fun launchFloatingApp(app: AppKind) = controller.launchFloatingApp(app)
    fun closeFloatingWindow(id: String) = controller.closeFloatingWindow(id)
    fun clearAllFloatingWindows() = controller.clearAllFloatingWindows()
    fun openWindowPreview(window: FloatingWindowItem) = controller.openWindowPreview(window)
    fun toggleMinimizeWindow(id: String) = controller.toggleMinimizeWindow(id)
    fun toggleWindowSize(id: String) = controller.toggleWindowSize(id)
    fun resizeFloatingWindow(id: String, deltaWidthDp: Float, deltaHeightDp: Float) =
        controller.resizeFloatingWindow(id, deltaWidthDp, deltaHeightDp)
    fun updateFreeformBounds(widthFrac: Float, heightFrac: Float) =
        controller.updateFreeformBounds(widthFrac, heightFrac)
    fun dismissWindowPreview(id: String? = null) = controller.dismissWindowPreview(id)

    fun toggleFavoriteApp(app: AppKind) = controller.toggleFavoriteApp(app)
    fun toggleInstalledAppInFavorites(appInfo: InstalledAppInfo) = controller.toggleInstalledAppInFavorites(appInfo)
    fun addAppToDock(app: AppKind) = controller.addAppToDock(app)
    fun toggleInstalledAppInDock(appInfo: InstalledAppInfo) = controller.toggleInstalledAppInDock(appInfo)
    fun pinDockShortcut(shortcut: DockShortcutItem) = controller.pinDockShortcut(shortcut)
    fun removeDockShortcut(id: String) = controller.removeDockShortcut(id)
    fun launchAppPair(pair: AppPairItem) = controller.launchAppPair(pair)

    fun togglePreferExternalMedia() = controller.togglePreferExternalMedia()
    fun togglePlayPause() = controller.togglePlayPause()
    fun nextTrack() = controller.nextTrack()
    fun previousTrack() = controller.previousTrack()
    fun seekTrackTo(seconds: Int) = controller.seekTrackTo(seconds)
    fun seekToLyricLine(lyricIndex: Int) = controller.seekToLyricLine(lyricIndex)

    fun toggleTimer() = controller.toggleTimer()
    fun setTimerPreset(minutes: Int) = controller.setTimerPreset(minutes)
    fun resetTimer() = controller.resetTimer()
    fun toggleStopwatch() = controller.toggleStopwatch()
    fun resetStopwatch() = controller.resetStopwatch()

    fun toggleIslandExpanded() = controller.toggleIslandExpanded()
    fun setIslandExpanded(expanded: Boolean) = controller.setIslandExpanded(expanded)
    fun interactWithBubbiMascot() = controller.interactWithBubbiMascot()
    fun setBubbiMood(mood: BubbiMood) = controller.setBubbiMood(mood)

    fun selectWorkspace(id: String) = controller.selectWorkspace(id)
    fun executeMappedGesture(action: String) = controller.executeMappedGesture(action)
    fun addCustomWorkspace(name: String, subtitle: String) = controller.addCustomWorkspace(name, subtitle)
    fun selectLayoutPreset(preset: LayoutPresetKind) = controller.selectLayoutPreset(preset)
    fun selectThemePreset(index: Int) = controller.selectThemePreset(index)
    fun setCustomThemeHue(hue: Float) = controller.setCustomThemeHue(hue)
    fun cycleIslandBuilderStyle() = controller.cycleIslandBuilderStyle()
    fun selectIslandBuilderStyle(style: IslandBuilderStyle) = controller.selectIslandBuilderStyle(style)
    fun updateDisplayCutoutMetrics(
        safeTopDp: Float,
        cutoutTopDp: Float,
        cutoutBottomDp: Float,
        cutoutCenterOffsetXDp: Float,
        centerCutoutWidthDp: Float,
    ) = controller.updateDisplayCutoutMetrics(
        safeTopDp = safeTopDp,
        cutoutTopDp = cutoutTopDp,
        cutoutBottomDp = cutoutBottomDp,
        cutoutCenterOffsetXDp = cutoutCenterOffsetXDp,
        centerCutoutWidthDp = centerCutoutWidthDp,
    )
    fun selectIslandPlacementMode(mode: IslandPlacementMode) = controller.selectIslandPlacementMode(mode)
    fun updateIslandOffsets(xDp: Float, yDp: Float) = controller.updateIslandOffsets(xDp, yDp)
    fun resetIslandOffsets() = controller.resetIslandOffsets()
    fun updateBubbleScale(scale: Float) = controller.updateBubbleScale(scale)
    fun updateAnimationSpeed(speed: Float) = controller.updateAnimationSpeed(speed)
    fun updateIconShape(shape: String) = controller.updateIconShape(shape)
    fun updateGestures(tap: String, doubleTap: String, longPress: String) = controller.updateGestures(tap, doubleTap, longPress)

    fun toggleAccessibilityService() = controller.toggleAccessibilityService()
    fun setBatteryProfile(profile: String) = controller.setBatteryProfile(profile)
    fun togglePrivacyShield() = controller.togglePrivacyShield()
    fun toggleReducedMotion() = controller.toggleReducedMotion()
    fun toggleHighContrastGlass() = controller.toggleHighContrastGlass()
    fun createBackupSnapshot() = controller.createBackupSnapshot()
    fun restoreDefaults() = controller.restoreDefaults()

    fun openModal(modal: ActiveModal, detailTitle: String = "") = controller.openModal(modal, detailTitle)
    fun dismissModal() = controller.dismissModal()
    fun clearBanner() = controller.clearBanner()
}
