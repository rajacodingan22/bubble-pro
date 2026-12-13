package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.runtime.BubbleRuntimeController
import com.example.runtime.ExternalMediaTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class BubbleNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeMediaController: MediaController? = null
    private lateinit var runtimeController: BubbleRuntimeController
    private lateinit var listenerComponent: ComponentName
    private var listenerScope: CoroutineScope? = null
    private var exclusiveHintsJob: Job? = null
    private var pauseTimeoutJob: Job? = null
    private var lastAppliedHints: Int = -1

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMediaSnapshot(activeMediaController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaSnapshot(activeMediaController)
        }

        override fun onSessionDestroyed() {
            refreshActiveMediaSessions()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindBestMediaController(controllers)
        }

    override fun onCreate() {
        super.onCreate()
        runtimeController = BubbleRuntimeController.getInstance(applicationContext)
        listenerComponent = ComponentName(this, BubbleNotificationListenerService::class.java)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runtimeController.refreshSystemPermissions()
        setupMediaSessionBridge()
        startExclusiveHintsObserver()
    }

    override fun onListenerDisconnected() {
        restoreSystemNotificationHints()
        pauseTimeoutJob?.cancel()
        exclusiveHintsJob?.cancel()
        listenerScope?.cancel()
        listenerScope = null
        teardownMediaSessionBridge()
        runtimeController.refreshSystemPermissions()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        restoreSystemNotificationHints()
        pauseTimeoutJob?.cancel()
        exclusiveHintsJob?.cancel()
        listenerScope?.cancel()
        listenerScope = null
        teardownMediaSessionBridge()
        super.onDestroy()
    }

    private fun ensureScope(): CoroutineScope {
        val current = listenerScope
        if (current != null) return current
        return CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also {
            listenerScope = it
        }
    }

    private fun startExclusiveHintsObserver() {
        exclusiveHintsJob?.cancel()
        exclusiveHintsJob = ensureScope().launch {
            runtimeController.uiState
                .map { it.islandActive && it.exclusiveIslandMode }
                .distinctUntilChanged()
                .collectLatest { suppressSystem ->
                    val targetHint = if (suppressSystem) {
                        HINT_HOST_DISABLE_NOTIFICATION_EFFECTS
                    } else {
                        0
                    }
                    if (lastAppliedHints != targetHint) {
                        lastAppliedHints = targetHint
                        runCatching { requestListenerHints(targetHint) }
                    }
                }
        }
    }

    private fun restoreSystemNotificationHints() {
        if (lastAppliedHints != 0) {
            lastAppliedHints = 0
            runCatching { requestListenerHints(0) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return

        // Always refresh active media sessions when any app (including ongoing Spotify/YT Music) posts
        refreshActiveMediaSessions(fallbackNotification = sbn)

        // Do not flood the Island toast with ongoing persistent media/progress notifications
        if (sbn.isOngoing) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val appLabel = resolveAppLabel(sbn.packageName)
        runtimeController.onSystemNotificationPosted(appLabel = appLabel, title = title, text = text)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        refreshActiveMediaSessions()
    }

    private fun setupMediaSessionBridge() {
        runCatching {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = manager
            manager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent)
            refreshActiveMediaSessions()
        }
    }

    private fun teardownMediaSessionBridge() {
        runCatching {
            activeMediaController?.unregisterCallback(controllerCallback)
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        }
        activeMediaController = null
        runtimeController.registerExternalMediaTransport(null)
        clearExternalMedia()
    }

    private fun clearExternalMedia() {
        runtimeController.updateExternalMediaSession(
            active = false,
            title = "",
            artist = "",
            packageName = "",
            appLabel = "",
            artwork = null,
            isPlaying = false,
            progressSec = 0,
            durationSec = 180,
        )
    }

    private fun refreshActiveMediaSessions(fallbackNotification: StatusBarNotification? = null) {
        val controllers = runCatching {
            mediaSessionManager?.getActiveSessions(listenerComponent)
        }.getOrNull().orEmpty().toMutableList()

        // Also inspect media token attached directly to an ongoing player notification (e.g. Spotify)
        val notifToken = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            fallbackNotification?.notification?.extras?.getParcelable(
                Notification.EXTRA_MEDIA_SESSION,
                MediaSession.Token::class.java,
            )
        } else {
            @Suppress("DEPRECATION")
            fallbackNotification?.notification?.extras?.getParcelable(Notification.EXTRA_MEDIA_SESSION)
        }
        if (notifToken != null && controllers.none { it.sessionToken == notifToken }) {
            runCatching {
                controllers.add(0, MediaController(this, notifToken))
            }
        }

        bindBestMediaController(controllers)
    }

    private fun scoreMediaController(controller: MediaController): Int {
        val pkg = controller.packageName
        if (pkg == packageName) return -1
        val pbState = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        if (pbState == PlaybackState.STATE_STOPPED || pbState == PlaybackState.STATE_NONE || pbState == PlaybackState.STATE_ERROR) {
            return -1
        }
        val isPlayingNow = pbState == PlaybackState.STATE_PLAYING || pbState == PlaybackState.STATE_BUFFERING
        val meta = controller.metadata
        val hasTitle = !(meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)).isNullOrBlank()
        if (!hasTitle && !isPlayingNow) return -1

        var score = if (isPlayingNow) 100 else 20
        score += when (pkg) {
            "com.spotify.music", "com.spotify.lite" -> 60
            "com.google.android.apps.youtube.music" -> 55
            "com.apple.android.music" -> 52
            "com.aspiro.tidal", "deezer.android.app", "com.soundcloud.android" -> 48
            "com.google.android.youtube", "app.revanced.android.youtube" -> 40
            else -> 10
        }
        if (hasTitle) score += 15
        return score
    }

    private fun bindBestMediaController(controllers: List<MediaController>?) {
        val chosen = controllers.orEmpty()
            .filter { it.packageName != packageName }
            .map { it to scoreMediaController(it) }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first

        if (chosen?.sessionToken != activeMediaController?.sessionToken) {
            runCatching { activeMediaController?.unregisterCallback(controllerCallback) }
            activeMediaController = chosen
            if (chosen != null) {
                runCatching { chosen.registerCallback(controllerCallback) }
            }
        }

        if (chosen != null) {
            runtimeController.registerExternalMediaTransport(object : ExternalMediaTransport {
                override fun playPause() {
                    val state = chosen.playbackState?.state
                    if (state == PlaybackState.STATE_PLAYING) {
                        chosen.transportControls.pause()
                    } else {
                        chosen.transportControls.play()
                    }
                }

                override fun next() {
                    chosen.transportControls.skipToNext()
                }

                override fun previous() {
                    chosen.transportControls.skipToPrevious()
                }

                override fun seekToSeconds(seconds: Int) {
                    chosen.transportControls.seekTo(seconds * 1000L)
                }
            })
            pushMediaSnapshot(chosen)
        } else {
            pauseTimeoutJob?.cancel()
            runtimeController.registerExternalMediaTransport(null)
            clearExternalMedia()
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrElse { pkg.substringAfterLast('.') }
    }

    private fun pushMediaSnapshot(controller: MediaController?) {
        if (controller == null) return
        val playback = controller.playbackState
        val pbState = playback?.state ?: PlaybackState.STATE_NONE
        if (pbState == PlaybackState.STATE_STOPPED || pbState == PlaybackState.STATE_NONE || pbState == PlaybackState.STATE_ERROR) {
            pauseTimeoutJob?.cancel()
            clearExternalMedia()
            return
        }

        val meta = controller.metadata
        val title = (meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "").trim()
        val artist = (meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: "").trim()
        val artwork: Bitmap? = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 180_000L
        val isPlaying = pbState == PlaybackState.STATE_PLAYING || pbState == PlaybackState.STATE_BUFFERING
        val posMs = (playback?.position ?: 0L).coerceAtLeast(0L)
        val appLabel = resolveAppLabel(controller.packageName)

        if (title.isBlank() && !isPlaying) {
            clearExternalMedia()
            return
        }

        runtimeController.updateExternalMediaSession(
            active = true,
            title = title.ifBlank { appLabel },
            artist = artist,
            packageName = controller.packageName,
            appLabel = appLabel,
            artwork = artwork,
            isPlaying = isPlaying,
            progressSec = (posMs / 1000L).toInt(),
            durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1),
        )

        pauseTimeoutJob?.cancel()
        if (!isPlaying && pbState == PlaybackState.STATE_PAUSED) {
            pauseTimeoutJob = ensureScope().launch {
                delay(5000L)
                // If user kept it paused and didn't expand the island, auto-hide cleanly
                if (!runtimeController.uiState.value.isIslandExpanded &&
                    !runtimeController.uiState.value.externalMediaPlaying
                ) {
                    clearExternalMedia()
                }
            }
        }
    }
}
