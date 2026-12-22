package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazPluginHealthStatus(val label: String) {
    HEALTHY("Healthy"),
    QUARANTINED("Quarantined"),
    ROLLED_BACK("Rolled Back"),
}

data class QazPluginQuotaRecord(
    val pluginId: String,
    val displayName: String,
    val maxSteps: Int,
    val maxMemoryKb: Int,
    val maxExecMs: Long,
    val lastStepsUsed: Int,
    val lastMemoryKb: Int,
    val lastExecMs: Long,
    val crashCount: Int,
    val status: QazPluginHealthStatus,
    val lastKnownGoodVersion: String,
    val activeVersion: String,
    val reason: String,
)

/**
 * Qphase 42: Declarative Plugin Sandbox Quota Monitor & Crash Quarantine.
 *
 * Enforces deterministic step, memory, and execution-time quotas across declarative
 * QAZ system plugins (zero dynamic code loading), quarantining plugins that exceed
 * bounds or crash, with 1-tap rollback to the last-known-good declarative state.
 */
object QazPluginQuotaAndQuarantineEngine {

    private const val STORE_REL_PATH = "secdev/plugin_quarantine_ledger.json"

    private val defaultPlugins: List<QazPluginQuotaRecord> = listOf(
        QazPluginQuotaRecord(
            pluginId = "qaz.theme.nebula_shader",
            displayName = "Nebula Glass Accent Driver",
            maxSteps = 5_000,
            maxMemoryKb = 4_096,
            maxExecMs = 50L,
            lastStepsUsed = 420,
            lastMemoryKb = 512,
            lastExecMs = 6L,
            crashCount = 0,
            status = QazPluginHealthStatus.HEALTHY,
            lastKnownGoodVersion = "1.0.0",
            activeVersion = "1.0.0",
            reason = "Within declarative quota.",
        ),
        QazPluginQuotaRecord(
            pluginId = "qaz.terminal.ansi_formatter",
            displayName = "Terminal ANSI Table Formatter",
            maxSteps = 10_000,
            maxMemoryKb = 8_192,
            maxExecMs = 120L,
            lastStepsUsed = 1_120,
            lastMemoryKb = 1_024,
            lastExecMs = 14L,
            crashCount = 0,
            status = QazPluginHealthStatus.HEALTHY,
            lastKnownGoodVersion = "1.0.0",
            activeVersion = "1.0.0",
            reason = "Within declarative quota.",
        ),
        QazPluginQuotaRecord(
            pluginId = "qaz.audio.ocarina_harmonics",
            displayName = "Ocarina Harmonic Preset Pack",
            maxSteps = 4_000,
            maxMemoryKb = 2_048,
            maxExecMs = 40L,
            lastStepsUsed = 310,
            lastMemoryKb = 384,
            lastExecMs = 4L,
            crashCount = 0,
            status = QazPluginHealthStatus.HEALTHY,
            lastKnownGoodVersion = "1.0.0",
            activeVersion = "1.0.0",
            reason = "Within declarative quota.",
        ),
    )

    fun listPlugins(context: Context): List<QazPluginQuotaRecord> {
        val file = storeFile(context)
        if (!file.isFile) return defaultPlugins
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            if (arr.length() == 0) return defaultPlugins
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val status = runCatching {
                        QazPluginHealthStatus.valueOf(o.optString("status", "HEALTHY"))
                    }.getOrDefault(QazPluginHealthStatus.HEALTHY)
                    add(
                        QazPluginQuotaRecord(
                            pluginId = o.optString("pluginId"),
                            displayName = o.optString("displayName"),
                            maxSteps = o.optInt("maxSteps", 5000),
                            maxMemoryKb = o.optInt("maxMemoryKb", 4096),
                            maxExecMs = o.optLong("maxExecMs", 50L),
                            lastStepsUsed = o.optInt("lastStepsUsed", 0),
                            lastMemoryKb = o.optInt("lastMemoryKb", 0),
                            lastExecMs = o.optLong("lastExecMs", 0L),
                            crashCount = o.optInt("crashCount", 0),
                            status = status,
                            lastKnownGoodVersion = o.optString("lastKnownGoodVersion", "1.0.0"),
                            activeVersion = o.optString("activeVersion", "1.0.0"),
                            reason = o.optString("reason", ""),
                        )
                    )
                }
            }
        }.getOrElse { defaultPlugins }
    }

    fun recordExecutionTelemetry(
        context: Context,
        pluginId: String,
        stepsUsed: Int,
        memoryKb: Int,
        execMs: Long,
        crashed: Boolean = false,
        version: String? = null,
    ): Result<QazPluginQuotaRecord> {
        val list = listPlugins(context).toMutableList()
        val idx = list.indexOfFirst { it.pluginId == pluginId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Unknown plugin: $pluginId"))

        val cur = list[idx]
        val breaches = mutableListOf<String>()
        if (stepsUsed > cur.maxSteps) breaches += "steps $stepsUsed > ${cur.maxSteps}"
        if (memoryKb > cur.maxMemoryKb) breaches += "mem ${memoryKb}KB > ${cur.maxMemoryKb}KB"
        if (execMs > cur.maxExecMs) breaches += "time ${execMs}ms > ${cur.maxExecMs}ms"
        if (crashed) breaches += "unhandled sandbox exception"

        val nextStatus = if (breaches.isNotEmpty()) QazPluginHealthStatus.QUARANTINED else QazPluginHealthStatus.HEALTHY
        val updated = cur.copy(
            lastStepsUsed = stepsUsed,
            lastMemoryKb = memoryKb,
            lastExecMs = execMs,
            crashCount = if (crashed) cur.crashCount + 1 else cur.crashCount,
            status = nextStatus,
            activeVersion = version ?: cur.activeVersion,
            reason = if (breaches.isNotEmpty()) "Auto-quarantined: ${breaches.joinToString(", ")}" else "Within declarative quota.",
        )
        list[idx] = updated
        savePlugins(context, list)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = if (nextStatus == QazPluginHealthStatus.QUARANTINED) "plugin_quarantine" else "plugin_quota_ok",
            summary = "Plugin ${updated.pluginId} -> ${updated.status.label} (${updated.reason})",
            outcome = if (nextStatus == QazPluginHealthStatus.QUARANTINED) "WARN" else "OK",
        )
        return Result.success(updated)
    }

    fun rollbackAndRelease(context: Context, pluginId: String): Result<QazPluginQuotaRecord> {
        val list = listPlugins(context).toMutableList()
        val idx = list.indexOfFirst { it.pluginId == pluginId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Unknown plugin: $pluginId"))

        val cur = list[idx]
        val restored = cur.copy(
            status = QazPluginHealthStatus.ROLLED_BACK,
            activeVersion = cur.lastKnownGoodVersion,
            lastStepsUsed = 0,
            lastMemoryKb = 0,
            lastExecMs = 0L,
            reason = "Rolled back to last-known-good v${cur.lastKnownGoodVersion} and cleared quarantine.",
        )
        list[idx] = restored
        savePlugins(context, list)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "plugin_rollback",
            summary = "Rolled back ${restored.pluginId} to v${restored.lastKnownGoodVersion}",
            outcome = "OK",
        )
        return Result.success(restored)
    }

    fun resetForTest(context: Context) {
        savePlugins(context, defaultPlugins)
    }

    fun formatCliReport(plugins: List<QazPluginQuotaRecord>): String = buildString {
        val quarantined = plugins.count { it.status == QazPluginHealthStatus.QUARANTINED }
        appendLine("=== QAZ DECLARATIVE PLUGIN QUOTA MONITOR & QUARANTINE (Qphase 42) ===")
        appendLine("Plugins : ${plugins.size} tracked · Quarantined=$quarantined · Zero-DCL Sandbox Enforced")
        plugins.forEach { p ->
            appendLine("  • [${p.status.label}] ${p.pluginId} (v${p.activeVersion}) steps=${p.lastStepsUsed}/${p.maxSteps} mem=${p.lastMemoryKb}/${p.maxMemoryKb}KB")
        }
        append("Usage: qaz-plugin-guard [status|trip <pluginId>|rollback <pluginId>]")
    }

    private fun storeFile(context: Context): File {
        val target = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    private fun savePlugins(context: Context, list: List<QazPluginQuotaRecord>) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject()
                    .put("pluginId", p.pluginId)
                    .put("displayName", p.displayName)
                    .put("maxSteps", p.maxSteps)
                    .put("maxMemoryKb", p.maxMemoryKb)
                    .put("maxExecMs", p.maxExecMs)
                    .put("lastStepsUsed", p.lastStepsUsed)
                    .put("lastMemoryKb", p.lastMemoryKb)
                    .put("lastExecMs", p.lastExecMs)
                    .put("crashCount", p.crashCount)
                    .put("status", p.status.name)
                    .put("lastKnownGoodVersion", p.lastKnownGoodVersion)
                    .put("activeVersion", p.activeVersion)
                    .put("reason", p.reason)
            )
        }
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
