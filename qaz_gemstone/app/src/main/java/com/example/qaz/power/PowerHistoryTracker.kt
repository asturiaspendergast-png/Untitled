package com.example.qaz.power

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import org.json.JSONObject
import java.io.File

data class PowerSample(
    val timestampMs: Long,
    val jvmHeapPct: Float,
    val deviceRamUsedPct: Float,
    val batteryPercent: Int?,
    val thermalRank: Int,
)

/**
 * Bounded 60-sample telemetry ring buffer + JSON diagnostic exporter for Power Manager HUD.
 */
object PowerHistoryTracker {
    const val MAX_SAMPLES = 60

    fun appendSample(
        history: List<PowerSample>,
        snapshot: DeviceSnapshot,
    ): List<PowerSample> {
        val jvmUsed = snapshot.memory.jvmUsedBytes
        val jvmMax = snapshot.memory.jvmMaxBytes
        val jvmPct = if (jvmUsed != null && jvmMax != null && jvmMax > 0L) {
            ((jvmUsed.toDouble() / jvmMax.toDouble()) * 100.0)
                .toFloat()
                .coerceIn(0f, 100f)
        } else {
            0f
        }
        val ramUsedPct = (TelemetryFormatters.calculateUsedPercent(
            snapshot.memory.deviceTotalBytes,
            snapshot.memory.deviceAvailableBytes,
        )?.toFloat() ?: 0f).coerceIn(0f, 100f)

        val sample = PowerSample(
            timestampMs = snapshot.capturedAtMs,
            jvmHeapPct = jvmPct,
            deviceRamUsedPct = ramUsedPct,
            batteryPercent = snapshot.power.batteryPercent,
            thermalRank = snapshot.power.thermalState.severityRank,
        )
        return (history + sample).takeLast(MAX_SAMPLES)
    }

    fun exportDiagnosticsJson(
        context: Context,
        snapshot: DeviceSnapshot,
        powerPolicy: PowerPolicyConfig,
        activePtyCount: Int = 0,
        historyCount: Int = 0,
    ): Result<String> = runCatching {
        val diagDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "volumes/diagnostics")
        if (!diagDir.exists()) diagDir.mkdirs()
        val fileName = "qaz_power_diag_${System.currentTimeMillis() / 1000L}.json"
        val outFile = File(diagDir, fileName)
        val payload = JSONObject().apply {
            put("capturedAtMs", snapshot.capturedAtMs)
            put("profile", powerPolicy.profile.name)
            put("profileDisplayName", powerPolicy.profile.displayName)
            put("summaryLine", powerPolicy.summaryLine)
            put("batteryPercent", snapshot.power.batteryPercent ?: JSONObject.NULL)
            put("chargingState", snapshot.power.chargingState.label)
            put("powerSource", snapshot.power.powerSource.label)
            put("thermalState", snapshot.power.thermalState.label)
            put("thermalRank", snapshot.power.thermalState.severityRank)
            put("batterySaverEnabled", snapshot.power.batterySaverEnabled ?: JSONObject.NULL)
            put("deviceRamTotalBytes", snapshot.memory.deviceTotalBytes ?: JSONObject.NULL)
            put("deviceRamAvailableBytes", snapshot.memory.deviceAvailableBytes ?: JSONObject.NULL)
            put("jvmUsedBytes", snapshot.memory.jvmUsedBytes ?: JSONObject.NULL)
            put("jvmMaxBytes", snapshot.memory.jvmMaxBytes ?: JSONObject.NULL)
            put("appPssKb", snapshot.memory.appPssKb ?: JSONObject.NULL)
            put("qazHomeBytes", snapshot.storage.qazHomeBytes)
            put("safMountCount", snapshot.storage.safMountCount)
            put("transportLabel", snapshot.connectivity.transportLabel)
            put("networkValidated", snapshot.connectivity.validated)
            put("x11Running", snapshot.health.x11ServerRunning)
            put("x11Port", snapshot.health.x11Port)
            put("activePtyCount", activePtyCount)
            put("historySamplesCount", historyCount)
        }.toString(2)
        outFile.writeText(payload, Charsets.UTF_8)
        "volumes/diagnostics/$fileName"
    }

    fun trimAppIdleCaches(context: Context): Long {
        val cacheRoot = context.cacheDir ?: return 0L
        var freed = 0L
        cacheRoot.listFiles()?.forEach { child ->
            freed += deleteRecursivelyCountingBytes(child)
        }
        return freed
    }

    private fun deleteRecursivelyCountingBytes(target: File): Long {
        if (!target.exists()) return 0L
        if (target.isDirectory) {
            var sum = 0L
            target.listFiles()?.forEach { child ->
                sum += deleteRecursivelyCountingBytes(child)
            }
            runCatching { target.delete() }
            return sum
        }
        val len = target.length()
        return if (runCatching { target.delete() }.getOrDefault(false)) len else 0L
    }
}
