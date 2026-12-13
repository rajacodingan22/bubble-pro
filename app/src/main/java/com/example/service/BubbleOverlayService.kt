package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.DeviceInfo

/**
 * Real system-wide floating bubble (TYPE_APPLICATION_OVERLAY).
 * Drag the bubble anywhere; tap it to open a panel listing the device's
 * real launcher apps — tapping one launches that app for real.
 * Requires the "Display over other apps" permission, started explicitly
 * by the user from the app (foreground service, specialUse type).
 */
class BubbleOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: BubbleDragView? = null
    private var panelView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelVisible = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundWithNotification()
        showBubble()
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removePanel()
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null
        isRunning = false
        super.onDestroy()
    }

    private fun startForegroundWithNotification() {
        val channelId = "bubble_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Bubble Pro floating bubble",
                NotificationManager.IMPORTANCE_LOW,
            )
            (getSystemService(NotificationManager::class.java))?.createNotificationChannel(channel)
        }
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopService = PendingIntent.getService(
            this,
            1,
            Intent(this, BubbleOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Bubble Pro")
            .setContentText("Floating bubble aktif — ketuk untuk membuka aplikasi")
            .setContentIntent(openApp)
            .setOngoing(true)
            .addAction(0, "Stop", stopService)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun showBubble() {
        if (bubbleView != null) return
        val sizePx = (56 * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * resources.displayMetrics.density).toInt()
            y = (220 * resources.displayMetrics.density).toInt()
        }
        val view = BubbleDragView(this) { togglePanel() }
        bubbleView = view
        bubbleParams = params
        windowManager.addView(view, params)
    }

    private fun togglePanel() {
        if (panelVisible) removePanel() else showPanel()
    }

    private fun showPanel() {
        if (panelView != null) return
        val density = resources.displayMetrics.density
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = 18 * density
                setColor(Color.argb(242, 18, 18, 38))
                setStroke((1 * density).toInt(), Color.argb(180, 255, 255, 255))
            }
            setPadding((12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt())
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "Bubble Pro — Launch App"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val close = TextView(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
            setOnClickListener { removePanel() }
        }
        header.addView(title)
        header.addView(close)
        panel.addView(header)

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val apps = DeviceInfo.installedLauncherApps(this)
        if (apps.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Tidak ada aplikasi launcher terdeteksi di perangkat ini."
                setTextColor(Color.LTGRAY)
                textSize = 13f
            }
            list.addView(empty)
        } else {
            for (app in apps) {
                val row = TextView(this).apply {
                    text = app.label
                    setTextColor(Color.WHITE)
                    textSize = 15f
                    setPadding((8 * density).toInt(), (11 * density).toInt(), (8 * density).toInt(), (11 * density).toInt())
                    setOnClickListener {
                        val launched = DeviceInfo.launchPackage(this@BubbleOverlayService, app.packageName, freeform = false)
                        Toast.makeText(
                            this@BubbleOverlayService,
                            if (launched) "${app.label} dibuka" else "${app.label} gagal dibuka",
                            Toast.LENGTH_SHORT,
                        ).show()
                        removePanel()
                    }
                }
                list.addView(row)
            }
        }
        val scroll = ScrollView(this).apply {
            addView(list)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (380 * density).toInt(),
            )
        }
        panel.addView(scroll)

        val params = WindowManager.LayoutParams(
            (300 * density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = (8 * density).toInt()
            y = (90 * density).toInt()
        }
        panelView = panel
        windowManager.addView(panel, params)
        panelVisible = true
    }

    private fun removePanel() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        panelView = null
        panelVisible = false
    }

    /** Draggable circular bubble; a tap (no drag) fires [onTap]. */
    private inner class BubbleDragView(context: Context, private val onTap: () -> Unit) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var dragged = false

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val radius = minOf(width, height) / 2f
            paint.color = Color.argb(235, 124, 77, 255)
            canvas.drawCircle(width / 2f, height / 2f, radius, paint)
            paint.color = Color.argb(90, 255, 255, 255)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            canvas.drawCircle(width / 2f, height / 2f, radius - 3f, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.textSize = radius * 0.95f
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("B", width / 2f, height / 2f + radius * 0.38f, paint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val params = bubbleParams ?: return super.onTouchEvent(event)
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragged = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (kotlin.math.abs(dx) > 12f || kotlin.math.abs(dy) > 12f) dragged = true
                    if (dragged) {
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        runCatching { windowManager.updateViewLayout(this, params) }
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!dragged) {
                        performClick()
                        onTap()
                    }
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        override fun performClick(): Boolean = super.performClick()
    }

    companion object {
        const val ACTION_STOP = "com.example.BUBBLE_OVERLAY_STOP"
        private const val NOTIFICATION_ID = 4201

        @Volatile var isRunning: Boolean = false

        fun start(context: Context) {
            val intent = Intent(context, BubbleOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BubbleOverlayService::class.java).setAction(ACTION_STOP))
            runCatching { context.stopService(Intent(context, BubbleOverlayService::class.java)) }
        }
    }
}
