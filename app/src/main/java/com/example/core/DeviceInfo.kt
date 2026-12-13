package com.example.core

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.Settings
import com.example.model.AppKind
import com.example.service.BubbleAccessibilityService
import com.example.service.BubbleNotificationListener
import java.util.Locale

data class InstalledApp(val label: String, val packageName: String)

data class DeviceSong(
    val uri: Uri,
    val title: String,
    val artist: String,
    val durationSec: Int,
)

data class DeviceStats(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val performancePercent: Int,
    val freeStorageGb: Float,
)

object DeviceInfo {

    fun stats(context: Context): DeviceStats {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val percent = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1

        val sticky = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val totalGb = mem.totalMem / 1_000_000_000f
        val freeGb = mem.availMem / 1_000_000_000f
        val usedGb = (totalGb - freeGb).coerceAtLeast(0f)
        val perf = if (mem.totalMem > 0) (mem.availMem * 100 / mem.totalMem).toInt() else -1

        val freeStorageGb = try {
            val stat = StatFs(context.filesDir.path)
            stat.availableBytes / 1_000_000_000f
        } catch (_: Exception) {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes / 1_000_000_000f
        }

        return DeviceStats(
            batteryPercent = percent,
            isCharging = charging,
            ramUsedGb = usedGb,
            ramTotalGb = totalGb,
            performancePercent = perf.coerceIn(0, 100),
            freeStorageGb = freeStorageGb,
        )
    }

    fun ramLabel(stats: DeviceStats): String =
        if (stats.ramTotalGb <= 0f) "-- GB" else
            String.format(Locale.US, "%.1f / %.1f GB", stats.ramUsedGb, stats.ramTotalGb)

    fun batteryLabel(stats: DeviceStats): String = when {
        stats.batteryPercent < 0 -> "--%"
        stats.isCharging -> "${stats.batteryPercent}% • Charging"
        else -> "${stats.batteryPercent}%"
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isOurAccessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(context, BubbleAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun isOurNotificationListenerEnabled(context: Context): Boolean {
        val expected = ComponentName(context, BubbleNotificationListener::class.java)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ) ?: return false
        return enabled.split(':').any {
            it.equals(expected.flattenToString(), ignoreCase = true) ||
                it.equals(expected.flattenToShortString(), ignoreCase = true)
        }
    }

    fun openOverlaySettings(context: Context): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openAccessibilitySettings(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    fun openNotificationListenerSettings(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    private fun packagesFor(app: AppKind): List<String> = when (app) {
        AppKind.YOUTUBE -> listOf("com.google.android.youtube")
        AppKind.CHROME -> listOf("com.android.chrome")
        AppKind.DISCORD -> listOf("com.discord")
        AppKind.SPOTIFY -> listOf("com.spotify.music")
        AppKind.NOTES -> listOf("com.google.android.keep", "com.samsung.android.app.notes")
        AppKind.MAPS -> listOf("com.google.android.apps.maps")
        AppKind.TELEGRAM -> listOf("org.telegram.messenger", "org.thunderdog.challegram")
        AppKind.CALCULATOR -> listOf("com.google.android.calculator", "com.sec.android.app.popupcalculator")
    }

    fun launchPackage(context: Context, packageName: String, freeform: Boolean = false): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return startRealIntent(context, intent, freeform)
    }

    /** Returns true only if a real installed app was actually launched. */
    fun launchAppKind(context: Context, app: AppKind, freeform: Boolean = false): Boolean {
        for (pkg in packagesFor(app)) {
            if (launchPackage(context, pkg, freeform)) return true
        }
        // Generic fallbacks for Notes / Calculator via system app category intents.
        val generic = when (app) {
            AppKind.CALCULATOR -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)
            AppKind.NOTES -> Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_NOTES")
            else -> null
        } ?: return false
        generic.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(generic)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun startRealIntent(context: Context, intent: Intent, freeform: Boolean): Boolean {
        if (freeform && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // WINDOWING_MODE_FREEFORM (5) has no public setter in the SDK;
            // set it reflectively and fall back to a normal launch on failure.
            return try {
                val options = ActivityOptions.makeBasic()
                ActivityOptions::class.java
                    .getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                    .invoke(options, 5)
                context.startActivity(intent, options.toBundle())
                true
            } catch (_: Exception) {
                runCatching { context.startActivity(intent); true }.getOrDefault(false)
            }
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean =
        runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)

    fun installedLauncherApps(context: Context): List<InstalledApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        } catch (_: Exception) {
            return emptyList()
        }
        return resolved
            .mapNotNull { it.activityInfo?.packageName?.let { pkg -> InstalledApp(it.loadLabel(context.packageManager).toString(), pkg) } }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun deviceMusic(context: Context): List<DeviceSong> {
        val songs = mutableListOf<DeviceSong>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
        )
        try {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.DURATION} > 15000",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                while (cursor.moveToNext() && songs.size < 50) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    songs += DeviceSong(
                        uri = uri,
                        title = cursor.getString(titleCol) ?: "Unknown title",
                        artist = cursor.getString(artistCol) ?: "Unknown artist",
                        durationSec = (cursor.getLong(durCol) / 1000).toInt().coerceAtLeast(1),
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return songs
    }
}
