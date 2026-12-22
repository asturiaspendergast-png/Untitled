package com.example.qaz.telemetry

import android.content.Context
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager

object DisplayProbe {

    @Suppress("DEPRECATION")
    fun read(context: Context): DisplayMetricsSnapshot {
        val dm = runCatching { context.getSystemService(DisplayManager::class.java) }.getOrNull()
        val wm = runCatching { context.getSystemService(WindowManager::class.java) }.getOrNull()
        val resMetrics = runCatching { context.resources.displayMetrics }.getOrNull()
        val config = runCatching { context.resources.configuration }.getOrNull()

        val orientationLabel = when (config?.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> "Landscape"
            Configuration.ORIENTATION_PORTRAIT -> "Portrait"
            Configuration.ORIENTATION_SQUARE -> "Square"
            else -> "Undefined"
        }

        val rawDisplays = runCatching { dm?.displays?.toList().orEmpty() }.getOrDefault(emptyList())
        var defaultW: Int? = null
        var defaultH: Int? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            runCatching {
                val bounds = wm.currentWindowMetrics.bounds
                if (bounds.width() > 0 && bounds.height() > 0) {
                    defaultW = bounds.width()
                    defaultH = bounds.height()
                }
            }
        }
        if ((defaultW == null || defaultH == null) && resMetrics != null) {
            if (resMetrics.widthPixels > 0 && resMetrics.heightPixels > 0) {
                defaultW = resMetrics.widthPixels
                defaultH = resMetrics.heightPixels
            }
        }

        val densityDpi = resMetrics?.densityDpi?.takeIf { it > 0 }
        val displayInfos = rawDisplays.map { disp ->
            val isDefault = disp.displayId == Display.DEFAULT_DISPLAY
            var w: Int? = null
            var h: Int? = null
            var dpi: Int? = null

            runCatching {
                val mode = disp.mode
                if (mode.physicalWidth > 0 && mode.physicalHeight > 0) {
                    w = mode.physicalWidth
                    h = mode.physicalHeight
                }
            }
            if (w == null || h == null) {
                val out = DisplayMetrics()
                runCatching { disp.getRealMetrics(out) }
                if (out.widthPixels > 0 && out.heightPixels > 0) {
                    w = out.widthPixels
                    h = out.heightPixels
                }
                if (out.densityDpi > 0) dpi = out.densityDpi
            }
            if (isDefault) {
                if (w == null) w = defaultW
                if (h == null) h = defaultH
                if (dpi == null) dpi = densityDpi
            }

            DisplayTargetInfo(
                displayId = disp.displayId,
                name = disp.name?.takeIf { it.isNotBlank() } ?: "Display #${disp.displayId}",
                stateLabel = mapDisplayState(disp.state),
                widthPx = w,
                heightPx = h,
                densityDpi = dpi ?: densityDpi,
                refreshRateHz = disp.refreshRate.takeIf { it > 0f },
                isDefault = isDefault,
            )
        }

        val defaultInfo = displayInfos.firstOrNull { it.isDefault } ?: displayInfos.firstOrNull()
        val externalCount = displayInfos.count { !it.isDefault }
        val reason = if (displayInfos.isEmpty()) "DisplayManager reported no active displays" else null

        return DisplayMetricsSnapshot(
            displays = displayInfos,
            defaultWidthPx = defaultW ?: defaultInfo?.widthPx,
            defaultHeightPx = defaultH ?: defaultInfo?.heightPx,
            defaultDensityDpi = densityDpi ?: defaultInfo?.densityDpi,
            defaultRefreshRateHz = defaultInfo?.refreshRateHz,
            orientationLabel = orientationLabel,
            externalDisplayCount = externalCount,
            displayReason = reason,
        )
    }

    private fun mapDisplayState(state: Int): String = when (state) {
        Display.STATE_ON -> "ON"
        Display.STATE_OFF -> "OFF"
        Display.STATE_DOZE -> "DOZE"
        Display.STATE_DOZE_SUSPEND -> "DOZE_SUSPEND"
        Display.STATE_ON_SUSPEND -> "ON_SUSPEND"
        Display.STATE_VR -> "VR"
        else -> "UNKNOWN"
    }
}
