package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.NavTab
import com.example.ui.components.BubbleBottomBar
import com.example.ui.components.BubbleProModalHost
import com.example.ui.components.CosmicBackground
import com.example.ui.components.FloatingEdgeBubbleDock
import com.example.ui.components.FloatingWindowOverlayLayer
import com.example.ui.components.InteractiveDynamicIsland
import com.example.ui.screens.BubbleScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IslandScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.BubbleProTheme
import com.example.ui.theme.StudioThemeOptions
import com.example.ui.theme.customStudioThemeFromHue
import com.example.ui.viewmodel.BubbleProViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            BubbleProApp()
        }
    }
}

@Composable
fun BubbleProApp(
    viewModel: BubbleProViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshSystemPermissions()
    }

    // Re-sync real Android overlay & notification permissions whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Prompt politely for POST_NOTIFICATIONS on Android 13+ once overlay is granted
    LaunchedEffect(state.overlayPermissionGranted) {
        if (state.overlayPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val accentOption = if (state.selectedThemeIndex == -1) {
        customStudioThemeFromHue(state.customThemeHue)
    } else {
        StudioThemeOptions.getOrElse(state.selectedThemeIndex) { StudioThemeOptions.first() }
    }

    val popFloatingWindowsAction: () -> Unit = {
        val target = state.activeWindows.firstOrNull()?.app ?: com.example.model.AppKind.CHROME
        if (state.overlayWindows.isEmpty()) {
            viewModel.launchFloatingApp(target)
        } else {
            state.overlayWindows.forEach { win ->
                if (win.isMinimized) viewModel.toggleMinimizeWindow(win.id)
            }
        }
    }

    val floatToHomeAction: () -> Unit = {
        if (!state.overlayPermissionGranted) {
            viewModel.openOverlayPermissionSettings(context)
        } else {
            (context as? Activity)?.moveTaskToBack(true)
        }
    }

    // Support system back gesture cleanly across tabs, overlays, Bubble Dock, and Dynamic Island
    BackHandler(
        enabled = state.isDockSummoned ||
            state.isIslandExpanded ||
            state.overlayWindows.isNotEmpty() ||
            state.currentTab != NavTab.HOME
    ) {
        when {
            state.overlayWindows.isNotEmpty() -> viewModel.dismissWindowPreview()
            state.isDockSummoned -> viewModel.summonBubbleDock(false)
            state.isIslandExpanded -> viewModel.setIslandExpanded(false)
            state.currentTab != NavTab.HOME -> viewModel.selectTab(NavTab.HOME)
        }
    }

    BubbleProTheme(
        accentOption = accentOption,
        iconShape = state.selectedIconShape,
        highContrastGlass = state.highContrastGlass,
    ) {
        CosmicBackground(
            workspaceId = state.selectedWorkspaceId,
            reducedMotion = state.reducedMotionEnabled,
            onDoubleTapBackground = viewModel::toggleDockSummoned,
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    BubbleBottomBar(
                        currentTab = state.currentTab,
                        onSelectTab = viewModel::selectTab,
                        islandLiveActive = state.islandActive && (state.isPlaying || state.isTimerRunning || state.isStopwatchRunning),
                        bubblesActiveCount = state.overlayWindows.size,
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxSize()
                            .statusBarsPadding(),
                    ) {
                        // Reserve clean top space for the persistent Dynamic Island pill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (state.islandActive) 48.dp else 8.dp)
                        )

                        AnimatedContent(
                            targetState = state.currentTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                            },
                            label = "tabRouter",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) { tab ->
                            val bottomPad = innerPadding.calculateBottomPadding()
                            Box(modifier = Modifier.fillMaxSize()) {
                                when (tab) {
                                    NavTab.HOME -> HomeScreen(
                                        state = state,
                                        onToggleBubble = viewModel::toggleBubbleActive,
                                        onToggleIsland = viewModel::toggleIslandActive,
                                        onNavigateTab = viewModel::selectTab,
                                        onLaunchApp = viewModel::launchFloatingApp,
                                        onPopFloatingWindows = popFloatingWindowsAction,
                                        onRequestOverlayPermission = {
                                            viewModel.openOverlayPermissionSettings(context)
                                        },
                                        onFloatToHome = floatToHomeAction,
                                        onOpenModal = { viewModel.openModal(it) },
                                        onTapHeroMascot = viewModel::interactWithBubbiMascot,
                                        modifier = Modifier.padding(bottom = bottomPad),
                                    )
                                    NavTab.BUBBLE -> BubbleScreen(
                                        state = state,
                                        onToggleSearch = viewModel::toggleSearchVisibility,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onNavigateSettings = { viewModel.selectTab(NavTab.SETTINGS) },
                                        onLaunchApp = viewModel::launchFloatingApp,
                                        onOpenWindowPreview = viewModel::openWindowPreview,
                                        onCloseWindow = viewModel::closeFloatingWindow,
                                        onToggleShowAllWindows = viewModel::toggleShowAllActiveWindows,
                                        onToggleBubbleDock = viewModel::toggleBubbleDock,
                                        onRequestOverlayPermission = {
                                            viewModel.openOverlayPermissionSettings(context)
                                        },
                                        onFloatToHome = floatToHomeAction,
                                        onOpenModal = { viewModel.openModal(it) },
                                        modifier = Modifier.padding(bottom = bottomPad),
                                    )
                                    NavTab.ISLAND -> IslandScreen(
                                        state = state,
                                        onNavigateSettings = { viewModel.selectTab(NavTab.SETTINGS) },
                                        onTogglePlay = viewModel::togglePlayPause,
                                        onNextTrack = viewModel::nextTrack,
                                        onPrevTrack = viewModel::previousTrack,
                                        onSeekTrack = viewModel::seekTrackTo,
                                        onSeekToLyric = viewModel::seekToLyricLine,
                                        onToggleTimer = viewModel::toggleTimer,
                                        onResetTimer = viewModel::resetTimer,
                                        onSetTimerPreset = viewModel::setTimerPreset,
                                        onToggleStopwatch = viewModel::toggleStopwatch,
                                        onResetStopwatch = viewModel::resetStopwatch,
                                        onOpenModal = viewModel::openModal,
                                        modifier = Modifier.padding(bottom = bottomPad),
                                    )
                                    NavTab.WORKSPACE -> WorkspaceScreen(
                                        state = state,
                                        onSelectWorkspace = viewModel::selectWorkspace,
                                        onLaunchAppPair = viewModel::launchAppPair,
                                        onSelectLayoutPreset = viewModel::selectLayoutPreset,
                                        onNavigateTab = viewModel::selectTab,
                                        onOpenModal = { viewModel.openModal(it) },
                                        modifier = Modifier.padding(bottom = bottomPad),
                                    )
                                    NavTab.STUDIO -> StudioScreen(
                                        state = state,
                                        onSelectTheme = viewModel::selectThemePreset,
                                        onCycleIslandStyle = viewModel::cycleIslandBuilderStyle,
                                        onSelectIslandStyle = viewModel::selectIslandBuilderStyle,
                                        onOpenModal = { viewModel.openModal(it) },
                                        modifier = Modifier.padding(bottom = bottomPad),
                                    )
                                    NavTab.SETTINGS -> SettingsScreen(
                                        onOpenModal = viewModel::openModal,
                                        modifier = Modifier.padding(bottom = bottomPad),
                                    )
                                }
                            }
                        }
                    }

                    // When the real WindowManager BubbleOverlayService is running, it draws
                    // Dynamic Island, Edge Dock & Floating Windows system-wide on top of everything.
                    // Render in-app fallback only when overlay permission hasn't been granted yet.
                    if (!state.systemOverlayRunning) {
                        InteractiveDynamicIsland(
                            state = state,
                            onToggleExpanded = viewModel::toggleIslandExpanded,
                            onSetExpanded = viewModel::setIslandExpanded,
                            onTapMascot = viewModel::interactWithBubbiMascot,
                            onSelectMood = viewModel::setBubbiMood,
                            onTogglePlay = viewModel::togglePlayPause,
                            onNextTrack = viewModel::nextTrack,
                            onPrevTrack = viewModel::previousTrack,
                            onSeekTrack = viewModel::seekTrackTo,
                            onSeekToLyric = viewModel::seekToLyricLine,
                            onExecuteGesture = viewModel::executeMappedGesture,
                        )

                        FloatingEdgeBubbleDock(
                            visible = state.bubbleActive && state.bubbleDockEnabled,
                            isSummoned = state.isDockSummoned,
                            dockApps = state.dockApps,
                            bubbiMood = state.bubbiMood,
                            tapNonce = state.bubbiTapNonce,
                            animationSpeed = state.animationSpeed,
                            onSetSummoned = viewModel::summonBubbleDock,
                            onLaunchApp = viewModel::launchFloatingApp,
                        )

                        FloatingWindowOverlayLayer(
                            windows = state.overlayWindows,
                            layoutPreset = state.selectedLayoutPreset,
                            sizeScale = state.bubbleSizeScale,
                            isPlayingMusic = state.isPlaying,
                            onTogglePlay = viewModel::togglePlayPause,
                            onToggleMinimize = viewModel::toggleMinimizeWindow,
                            onToggleSize = viewModel::toggleWindowSize,
                            onCloseTask = viewModel::closeFloatingWindow,
                            onOpenNativeFreeform = { app -> viewModel.launchNativeAppFreeform(context, app) },
                        )
                    }
                }
            }

            BubbleProModalHost(state = state, viewModel = viewModel)
        }
    }
}
