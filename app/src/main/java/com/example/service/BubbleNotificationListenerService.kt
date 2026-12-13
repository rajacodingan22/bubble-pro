package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.runtime.BubbleRuntimeController

class BubbleNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        BubbleRuntimeController.getInstance(applicationContext).refreshSystemPermissions()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        BubbleRuntimeController.getInstance(applicationContext).refreshSystemPermissions()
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

        BubbleRuntimeController.getInstance(applicationContext)
            .onSystemNotificationPosted(appLabel = appLabel, title = title, text = text)
    }
}
