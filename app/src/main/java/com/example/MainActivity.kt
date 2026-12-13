package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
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

    // Privacy Shield is real: FLAG_SECURE makes Android block screenshots
    // and screen recording of this window at the system level.
    LaunchedEffect(state.privacyShieldEnabled) {
        val activity = context as? Activity ?: return@LaunchedEffect
        if (state.privacyShieldEnabled) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Refresh real system permission/service states whenever we return here
    // (e.g. after granting overlay/accessibility/notification access).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Runtime permissions: notifications (foreground-service notification)
    // and media audio (reading the device's real music library).
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val mediaPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            mediaPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
        }
        viewModel.refreshSystemPermissions()
    }

    // Status banner (real outcomes: backup path, launch failures, permission
    // guidance, timer done) auto-dismisses after a few seconds.
    LaunchedEffect(state.statusBannerMessage) {
        if (state.statusBannerMessage != null) {
            delay(6000L)
            viewModel.clearBanner()
        }
    }

    val accentOption = if (state.selectedThemeIndex == -1) {
        customStudioThemeFromHue(state.customThemeHue)
    } else {
        StudioThemeOptions.getOrElse(state.selectedThemeIndex) { StudioThemeOptions.first() }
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

                    // Persistent Interactive Dynamic Island Pill (floating at top-center over content)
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

                    // Edge-summoned Floating Bubble Dock when Bubble & Bubble Dock are active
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

                    // Real status banner: backup paths, launch results, permission guidance
                    val bannerMessage = state.statusBannerMessage
                    if (bannerMessage != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .background(Color(0xE61A1A2E), RoundedCornerShape(14.dp))
                                .clickable { viewModel.clearBanner() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                        }
                    }

                    // Bounded Multi-Window Floating Preview Overlays
                    FloatingWindowOverlayLayer(
                        windows = state.overlayWindows,
                        layoutPreset = state.selectedLayoutPreset,
                        sizeScale = state.bubbleSizeScale,
                        isPlayingMusic = state.isPlaying,
                        onTogglePlay = viewModel::togglePlayPause,
                        onDismiss = { id -> viewModel.dismissWindowPreview(id) },
                        onCloseTask = viewModel::closeFloatingWindow,
                    )
                }
            }

            BubbleProModalHost(state = state, viewModel = viewModel)
        }
    }
}
