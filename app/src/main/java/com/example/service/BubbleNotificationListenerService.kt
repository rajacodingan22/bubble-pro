package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.runtime.BubbleRuntimeController
import com.example.runtime.ExternalMediaTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
        exclusiveHintsJob?.cancel()
        listenerScope?.cancel()
        listenerScope = null
        teardownMediaSessionBridge()
        runtimeController.refreshSystemPermissions()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        restoreSystemNotificationHints()
        exclusiveHintsJob?.cancel()
        listenerScope?.cancel()
        listenerScope = null
        teardownMediaSessionBridge()
        super.onDestroy()
    }

    private fun startExclusiveHintsObserver() {
        exclusiveHintsJob?.cancel()
        if (listenerScope == null) {
            listenerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        }
        exclusiveHintsJob = listenerScope?.launch {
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
        if (sbn == null || sbn.packageName == packageName || sbn.isOngoing) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrElse { sbn.packageName.substringAfterLast('.') }

        runtimeController.onSystemNotificationPosted(appLabel = appLabel, title = title, text = text)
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
        runtimeController.updateExternalMediaSession(
            active = false,
            title = "",
            artist = "",
            packageName = "",
            isPlaying = false,
            progressSec = 0,
            durationSec = 180,
        )
    }

    private fun refreshActiveMediaSessions() {
        runCatching {
            val controllers = mediaSessionManager?.getActiveSessions(listenerComponent)
            bindBestMediaController(controllers)
        }
    }

    private fun bindBestMediaController(controllers: List<MediaController>?) {
        val candidates = controllers.orEmpty().filter { it.packageName != packageName }
        val chosen = candidates.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: candidates.firstOrNull {
            it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.isNotBlank() == true
        }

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
            runtimeController.registerExternalMediaTransport(null)
            runtimeController.updateExternalMediaSession(
                active = false,
                title = "",
                artist = "",
                packageName = "",
                isPlaying = false,
                progressSec = 0,
                durationSec = 180,
            )
        }
    }

    private fun pushMediaSnapshot(controller: MediaController?) {
        if (controller == null) return
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        val artist = (meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty().trim()
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 180_000L
        val playback = controller.playbackState
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING
        val posMs = (playback?.position ?: 0L).coerceAtLeast(0L)

        runtimeController.updateExternalMediaSession(
            active = title.isNotBlank(),
            title = title,
            artist = artist,
            packageName = controller.packageName,
            isPlaying = isPlaying,
            progressSec = (posMs / 1000L).toInt(),
            durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1),
        )
    }
}
