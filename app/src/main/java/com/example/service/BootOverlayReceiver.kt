package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BubblePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootOverlayReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = BubblePreferencesRepository(appContext).settingsFlow.first()
                val canDraw = Settings.canDrawOverlays(appContext)
                if (settings.autoStartOnBoot && canDraw && (settings.islandActive || settings.bubbleActive)) {
                    val serviceIntent = Intent(appContext, BubbleOverlayService::class.java)
                    val started = runCatching {
                        ContextCompat.startForegroundService(appContext, serviceIntent)
                    }.isSuccess
                    if (!started) {
                        postBootFallbackNotification(appContext)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postBootFallbackNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "bubble_boot_channel",
                context.getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            manager.createNotificationChannel(channel)
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            context,
            702,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, "bubble_boot_channel")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Bubble Pro Ready")
            .setContentText("Tap to resume Dynamic Island & Floating Windows")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(7002, notif) }
    }
}
