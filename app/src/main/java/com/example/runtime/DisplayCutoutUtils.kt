package com.example.runtime

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.WindowInsets
import android.view.WindowManager
import com.example.model.BubbleProUiState
import com.example.model.IslandPlacementMode
import kotlin.math.abs

data class DetectedCutoutMetrics(
    val safeTopDp: Float,
    val cutoutTopDp: Float,
    val cutoutBottomDp: Float,
    val cutoutCenterOffsetXDp: Float,
    val centerCutoutWidthDp: Float,
)

fun detectDisplayCutoutMetrics(
    context: Context,
    rootWindowInsets: WindowInsets? = null,
): DetectedCutoutMetrics {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val dm = context.resources.displayMetrics
    val density = dm.density.coerceAtLeast(1f)

    val statusBarResId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
    val fallbackStatusBarPx = if (statusBarResId > 0) {
        context.resources.getDimensionPixelSize(statusBarResId)
    } else {
        (32f * density).toInt()
    }

    var screenWidthPx = dm.widthPixels
    var statusBarTopPx = fallbackStatusBarPx
    var cutoutTopPx = 0
    var cutoutBottomPx = fallbackStatusBarPx
    var centerCutoutWidthPx = 0
    var cutoutCenterOffsetXPx = 0f

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val metrics = wm.currentWindowMetrics
        screenWidthPx = metrics.bounds.width().coerceAtLeast(1)
        val insets = metrics.windowInsets
        val sysTop = insets.getInsetsIgnoringVisibility(
            WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()
        ).top
        statusBarTopPx = maxOf(sysTop, fallbackStatusBarPx)

        val cutout = insets.displayCutout ?: rootWindowInsets?.displayCutout
        val topRect = cutout?.boundingRectTop
        if (topRect != null && !topRect.isEmpty) {
            cutoutTopPx = topRect.top
            cutoutBottomPx = maxOf(topRect.bottom, cutout.safeInsetTop)
            val isCentered = abs(topRect.centerX() - screenWidthPx / 2f) < screenWidthPx * 0.22f
            if (isCentered) {
                centerCutoutWidthPx = topRect.width()
                cutoutCenterOffsetXPx = topRect.centerX() - screenWidthPx / 2f
            }
        } else if (cutout != null) {
            cutoutBottomPx = maxOf(cutout.safeInsetTop, statusBarTopPx)
        }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val cutout = rootWindowInsets?.displayCutout
        val topRect = cutout?.boundingRectTop
        if (topRect != null && !topRect.isEmpty) {
            cutoutTopPx = topRect.top
            cutoutBottomPx = maxOf(topRect.bottom, cutout.safeInsetTop)
            val isCentered = abs(topRect.centerX() - screenWidthPx / 2f) < screenWidthPx * 0.22f
            if (isCentered) {
                centerCutoutWidthPx = topRect.width()
                cutoutCenterOffsetXPx = topRect.centerX() - screenWidthPx / 2f
            }
        } else if (cutout != null) {
            cutoutBottomPx = maxOf(cutout.safeInsetTop, statusBarTopPx)
        }
    }

    return DetectedCutoutMetrics(
        safeTopDp = statusBarTopPx / density,
        cutoutTopDp = cutoutTopPx / density,
        cutoutBottomDp = maxOf(cutoutBottomPx, statusBarTopPx) / density,
        cutoutCenterOffsetXDp = cutoutCenterOffsetXPx / density,
        centerCutoutWidthDp = centerCutoutWidthPx / density,
    )
}

fun resolveSystemIslandOffsetDp(state: BubbleProUiState): Pair<Float, Float> {
    val baseY = when (state.islandPlacementMode) {
        IslandPlacementMode.BELOW_CAMERA -> {
            maxOf(state.detectedCutoutBottomDp, state.detectedSafeTopDp, 32f) + 4f
        }
        IslandPlacementMode.WRAP_CAMERA -> {
            if (state.detectedCenterCutoutWidthDp > 0f) {
                (state.detectedCutoutTopDp - 3f).coerceAtLeast(4f)
            } else {
                8f
            }
        }
    }
    val baseX = when (state.islandPlacementMode) {
        IslandPlacementMode.BELOW_CAMERA -> 0f
        IslandPlacementMode.WRAP_CAMERA -> state.detectedCutoutCenterOffsetXDp
    }
    val finalX = (baseX + state.islandOffsetXDp).coerceIn(-120f, 120f)
    val finalY = (baseY + state.islandOffsetYDp).coerceIn(2f, 140f)
    return finalX to finalY
}

fun detectOemIslandFeatureLabel(): String {
    val brand = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
    return when {
        "infinix" in brand || "tecno" in brand || "itel" in brand -> "Magic Ring / Dynamic Bar"
        "realme" in brand -> "Mini Capsule"
        "oppo" in brand || "oneplus" in brand -> "Live Alerts / Fluid Cloud"
        "xiaomi" in brand || "redmi" in brand || "poco" in brand -> "HyperOS Dynamic Island"
        "honor" in brand -> "Magic Capsule"
        "vivo" in brand || "iqoo" in brand -> "Atomic / Origin Island"
        else -> "Built-in Phone Island"
    }
}

fun openOemDynamicIslandSettings(context: Context): Boolean {
    val pm = context.packageManager
    val candidateIntents = listOf(
        // Transsion (Infinix / Tecno / Itel) Magic Ring / Dynamic Bar / Special Function
        Intent().setClassName("com.transsion.magicring", "com.transsion.magicring.MainActivity"),
        Intent().setClassName("com.transsion.magicring", "com.transsion.magicring.SettingActivity"),
        Intent().setClassName("com.transsion.dynamicbar", "com.transsion.dynamicbar.MainActivity"),
        Intent("com.transsion.settings.MAGIC_RING"),
        Intent("com.infinix.settings.MAGIC_RING"),
        // Realme / ColorOS / OxygenOS Mini Capsule & Live Alerts
        Intent().setClassName("com.oplus.minicapsule", "com.oplus.minicapsule.SettingsActivity"),
        Intent().setClassName("com.realme.minicapsule", "com.realme.minicapsule.SettingsActivity"),
        // Fallback to Android Notification / System Settings so user can toggle OEM Dynamic Bar off cleanly
        Intent(android.provider.Settings.ACTION_NOTIFICATION_ASSISTANT_SETTINGS),
        Intent(android.provider.Settings.ACTION_SETTINGS),
    )

    for (intent in candidateIntents) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (pm.resolveActivity(intent, 0) != null) {
            val launched = runCatching { context.startActivity(intent) }.isSuccess
            if (launched) return true
        }
    }
    return false
}

fun isFreeformWindowSupported(context: Context): Boolean {
    val pmFeature = context.packageManager.hasSystemFeature(
        android.content.pm.PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT
    )
    val devFreeform = runCatching {
        Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) != 0
    }.getOrDefault(false)
    val forceResizable = runCatching {
        Settings.Global.getInt(context.contentResolver, "force_resizable_activities", 0) != 0
    }.getOrDefault(false)
    return pmFeature || devFreeform || forceResizable
}

fun openDeveloperFreeformSettings(context: Context): Boolean {
    val pm = context.packageManager
    val candidates = listOf(
        Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
        Intent(Settings.ACTION_DEVICE_INFO_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (pm.resolveActivity(intent, 0) != null) {
            val launched = runCatching { context.startActivity(intent) }.isSuccess
            if (launched) return true
        }
    }
    return false
}


