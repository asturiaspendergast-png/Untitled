package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazDesktopLayoutPreset(
    val id: String,
    val displayName: String,
    val columns: Int,
    val dockMaxItems: Int,
) {
    CYBERDECK_GRID("cyberdeck_grid", "Cyberdeck Grid", 5, 6),
    CREATOR_DOCK("creator_dock", "Creator Dock", 4, 8),
    ZEN_FOCUS("zen_focus", "Zen Focus", 3, 4),
    COMPACT_ORBIT("compact_orbit", "Compact Orbit", 4, 5),
}

data class QazFolderOrbSpec(
    val folderId: String,
    val label: String,
    val appIds: List<String>,
)

data class QazDesktopShellConfig(
    val preset: QazDesktopLayoutPreset = QazDesktopLayoutPreset.CYBERDECK_GRID,
    val pinnedDockIds: List<String> = listOf("terminal", "dualfiles", "companion", "vim"),
    val folders: List<QazFolderOrbSpec> = emptyList(),
)

data class QazDesktopShellAuditReport(
    val schemaVersion: String,
    val presetCount: Int,
    val dockDeduplicationVerified: Boolean,
    val folderCapacityEnforced: Boolean,
    val atomicPersistenceVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0541–QE.0550 [desktop_shell]: Desktop Layout Presets, Workspace Bar & Folder Orbs Engine.
 *
 * Enforces deterministic desktop layout presets, deduplicated workspace dock pinning, folder orb
 * capacity caps, and atomic JSON persistence inside Tier 1 sandbox configuration.
 */
object QazDesktopShellPresetEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-desktop-shell-v1"
    const val MAX_APPS_PER_FOLDER_ORB: Int = 9

    fun pinToWorkspaceBar(config: QazDesktopShellConfig, appId: String): QazDesktopShellConfig {
        val clean = appId.trim().lowercase()
        if (clean.isEmpty()) return config
        val deduped = (config.pinnedDockIds + clean).distinct().take(config.preset.dockMaxItems)
        return config.copy(pinnedDockIds = deduped)
    }

    fun upsertFolderOrb(config: QazDesktopShellConfig, folderId: String, label: String, appIds: List<String>): QazDesktopShellConfig {
        val cleanApps = appIds.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().take(MAX_APPS_PER_FOLDER_ORB)
        val updated = QazFolderOrbSpec(folderId.trim(), label.trim().ifEmpty { "Folder Orb" }, cleanApps)
        val others = config.folders.filterNot { it.folderId == updated.folderId }
        return config.copy(folders = others + updated)
    }

    private fun configFile(context: Context, fileName: String = "qaz_desktop_shell_preset.json"): File {
        val dir = File(context.filesDir, "tier1_sandbox_root/desktop_shell")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, fileName)
    }

    fun saveConfigAtomically(context: Context, config: QazDesktopShellConfig, fileName: String = "qaz_desktop_shell_preset.json"): Boolean {
        return runCatching {
            val obj = JSONObject().apply {
                put("schema", SCHEMA_VERSION)
                put("preset", config.preset.id)
                put("pinnedDockIds", JSONArray(config.pinnedDockIds))
                val folderArr = JSONArray()
                config.folders.forEach { f ->
                    folderArr.put(
                        JSONObject().apply {
                            put("folderId", f.folderId)
                            put("label", f.label)
                            put("appIds", JSONArray(f.appIds))
                        },
                    )
                }
                put("folders", folderArr)
            }
            val target = configFile(context, fileName)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(obj.toString(2), Charsets.UTF_8)
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }

    fun loadConfig(context: Context, fileName: String = "qaz_desktop_shell_preset.json"): QazDesktopShellConfig {
        val target = configFile(context, fileName)
        if (!target.exists()) return QazDesktopShellConfig()
        return runCatching {
            val obj = JSONObject(target.readText(Charsets.UTF_8))
            val presetId = obj.optString("preset")
            val preset = QazDesktopLayoutPreset.entries.firstOrNull { it.id == presetId }
                ?: QazDesktopLayoutPreset.CYBERDECK_GRID
            val dockArr = obj.optJSONArray("pinnedDockIds") ?: JSONArray()
            val dock = List(dockArr.length()) { dockArr.optString(it) }.filter { it.isNotBlank() }
            val foldersArr = obj.optJSONArray("folders") ?: JSONArray()
            val folders = List(foldersArr.length()) { idx ->
                val f = foldersArr.getJSONObject(idx)
                val appsArr = f.optJSONArray("appIds") ?: JSONArray()
                QazFolderOrbSpec(
                    folderId = f.optString("folderId"),
                    label = f.optString("label"),
                    appIds = List(appsArr.length()) { appsArr.optString(it) }.filter { it.isNotBlank() },
                )
            }
            QazDesktopShellConfig(preset = preset, pinnedDockIds = dock, folders = folders)
        }.getOrElse { QazDesktopShellConfig() }
    }

    fun runDesktopShellAudit(context: Context): QazDesktopShellAuditReport {
        val started = System.nanoTime()
        val drillFile = "qaz_qe6_desktop_shell_audit.json"

        var cfg = QazDesktopShellConfig(preset = QazDesktopLayoutPreset.ZEN_FOCUS, pinnedDockIds = listOf("terminal", "vim"))
        cfg = pinToWorkspaceBar(cfg, "terminal") // duplicate ignored
        cfg = pinToWorkspaceBar(cfg, "python")
        cfg = pinToWorkspaceBar(cfg, "dualfiles")
        cfg = pinToWorkspaceBar(cfg, "ocarina") // exceeds ZEN_FOCUS max 4
        val dockOk = cfg.pinnedDockIds.size == 4 && cfg.pinnedDockIds.distinct().size == 4

        val overfilled = (1..15).map { "app_$it" }
        cfg = upsertFolderOrb(cfg, "creative_orb", "Creative Suite", overfilled)
        val folderOk = cfg.folders.first().appIds.size == MAX_APPS_PER_FOLDER_ORB

        val saved = saveConfigAtomically(context, cfg, drillFile)
        val loaded = loadConfig(context, drillFile)
        val persistOk = saved && loaded.preset == QazDesktopLayoutPreset.ZEN_FOCUS &&
            loaded.pinnedDockIds == cfg.pinnedDockIds &&
            loaded.folders.size == 1 &&
            loaded.folders.first().appIds.size == MAX_APPS_PER_FOLDER_ORB
        configFile(context, drillFile).delete()

        val passed = dockOk && folderOk && persistOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazDesktopShellAuditReport(
            schemaVersion = SCHEMA_VERSION,
            presetCount = QazDesktopLayoutPreset.entries.size,
            dockDeduplicationVerified = dockOk,
            folderCapacityEnforced = folderOk,
            atomicPersistenceVerified = persistOk,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazDesktopShellAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0541–QE.0550) — DESKTOP PRESETS & FOLDER ORBS ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (SHELL PRESETS & ORBS VERIFIED)" else "FAIL"}")
        appendLine("Checks    : presets=${report.presetCount} · dockDedup=${report.dockDeduplicationVerified} · folderCap=${report.folderCapacityEnforced} · atomicPersist=${report.atomicPersistenceVerified}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-deskshell [audit|presets]")
    }
}
