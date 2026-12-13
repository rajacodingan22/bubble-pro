package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Real (opt-in) accessibility service. It only observes window/notification
 * events and records lightweight metadata (package + time). Window content
 * retrieval is disabled in the service config (canRetrieveWindowContent=false),
 * so no screen content is read. Enabled state is read from system settings.
 */
class BubbleAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        isConnected = false
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        lastPackageName = event.packageName?.toString()
        lastEventTimeMillis = System.currentTimeMillis()
        lastEventType = event.eventType
    }

    override fun onInterrupt() = Unit

    companion object {
        @Volatile var isConnected: Boolean = false
        @Volatile var lastPackageName: String? = null
        @Volatile var lastEventTimeMillis: Long = 0L
        @Volatile var lastEventType: Int = 0
    }
}
