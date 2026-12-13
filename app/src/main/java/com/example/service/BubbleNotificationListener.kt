package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.model.CapturedNotification

/** In-process bridge holding notifications actually posted on this device. */
object NotificationBridge {
    private val items = mutableListOf<CapturedNotification>()

    @Synchronized
    fun add(notification: CapturedNotification) {
        items.add(0, notification)
        while (items.size > 20) items.removeAt(items.lastIndex)
    }

    @Synchronized
    fun snapshot(): List<CapturedNotification> = items.toList()

    @Synchronized
    fun clear() = items.clear()
}

/**
 * Real notification listener (only active when the user grants Notification
 * Access in system settings). Captures title/text of posted notifications
 * so the in-app Island Notifications screen shows actual device data.
 */
class BubbleNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        runCatching {
            activeNotifications?.forEach { sbn -> record(sbn) }
        }
    }

    override fun onListenerDisconnected() {
        isConnected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) record(sbn)
    }

    private fun record(sbn: StatusBarNotification) {
        val notification: Notification = sbn.notification ?: return
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: sbn.packageName
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ""
        NotificationBridge.add(
            CapturedNotification(
                packageName = sbn.packageName,
                title = title,
                text = text,
                timeMillis = sbn.postTime,
            ),
        )
    }

    companion object {
        @Volatile var isConnected: Boolean = false
    }
}
