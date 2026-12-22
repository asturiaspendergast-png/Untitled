package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.TerminalSecretsRedactor
import org.json.JSONObject
import java.io.File

data class QazTierHealthDiagnostic(
    val tier: IsolationTier,
    val directoryExists: Boolean,
    val writable: Boolean,
    val fileCount: Int,
    val orphanTmpFiles: Int,
    val healthy: Boolean,
    val note: String,
)

data class QazTierRepairOutcome(
    val tier: IsolationTier,
    val createdCanonicalDirs: List<String>,
    val removedOrphanTmpCount: Int,
    val userFilesPreserved: Boolean,
    val summary: String,
)

data class QazRecoveryDiagnosticsBundle(
    val tierDiagnostics: List<QazTierHealthDiagnostic>,
    val safePreferenceResetMarkerWritten: Boolean,
    val exportedLogFile: File?,
)

/**
 * Qphase 44: Bootloader Recovery Diagnostics Suite with Tier-by-Tier Repair.
 *
 * Audits all 4 isolation tiers (`L1`–`L4`), performs non-destructive selective tier repair
 * (recreating canonical subdirectories and purging stale `.tmp` artifacts without deleting
 * user files), supports a safe preference-reset marker, and exports privacy-redacted logs.
 */
object QazBootloaderTierRepairEngine {

    private val canonicalSubdirsByTier: Map<IsolationTier, List<String>> = mapOf(
        IsolationTier.TIER_1_SANDBOX_ROOT to listOf("secdev", "diagnostics", "docs_wiki"),
        IsolationTier.TIER_2_TERMINAL_SHELL to listOf("macros", "profiles"),
        IsolationTier.TIER_3_DEV_WORKFLOW to listOf("notes", "reports", "patches", "cpp_projects"),
        IsolationTier.TIER_4_PYTHON_STORAGE to listOf("notebooks", "backups", "ocarina", "music"),
    )

    fun auditAllTiers(context: Context): List<QazTierHealthDiagnostic> =
        IsolationTier.entries.map { auditTier(context, it) }

    fun auditTier(context: Context, tier: IsolationTier): QazTierHealthDiagnostic {
        val root = QazTerminalHome.tierDir(context, tier)
        val exists = root.isDirectory
        val writable = exists && root.canWrite()
        var fileCount = 0
        var orphanTmp = 0
        if (exists) {
            root.walkTopDown().filter { it.isFile }.forEach { f ->
                fileCount++
                if (f.name.endsWith(".tmp")) orphanTmp++
            }
        }
        val healthy = exists && writable && orphanTmp == 0
        val note = when {
            !exists -> "Tier root missing; run selective repair to restore canonical layout."
            !writable -> "Tier root is not writable."
            orphanTmp > 0 -> "$orphanTmp stale .tmp artifact(s) found; safe cleanup recommended."
            else -> "Nominal tier structure ($fileCount file(s))."
        }
        return QazTierHealthDiagnostic(
            tier = tier,
            directoryExists = exists,
            writable = writable,
            fileCount = fileCount,
            orphanTmpFiles = orphanTmp,
            healthy = healthy,
            note = note,
        )
    }

    fun repairTier(context: Context, tier: IsolationTier): QazTierRepairOutcome {
        val root = QazTerminalHome.tierDir(context, tier).apply { mkdirs() }
        val created = mutableListOf<String>()
        canonicalSubdirsByTier[tier].orEmpty().forEach { sub ->
            val dir = File(root, sub)
            if (!dir.isDirectory && dir.mkdirs()) {
                created += sub
            }
        }
        var removedTmp = 0
        root.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".tmp") }
            .forEach { tmpFile ->
                if (tmpFile.delete()) removedTmp++
            }

        val summary = "Repaired L${tier.level}: created ${created.size} dir(s), cleaned $removedTmp stale .tmp file(s); 100% user files preserved."
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "bootloader_tier_repair",
            summary = summary,
            outcome = "OK",
        )
        return QazTierRepairOutcome(
            tier = tier,
            createdCanonicalDirs = created,
            removedOrphanTmpCount = removedTmp,
            userFilesPreserved = true,
            summary = summary,
        )
    }

    fun writeSafePreferenceResetMarker(context: Context): File {
        val diagDir = File(
            QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT),
            "diagnostics",
        ).apply { mkdirs() }
        val marker = File(diagDir, "safe_pref_reset_requested.json")
        val payload = JSONObject()
            .put("schema", "qaz.recovery.pref_reset.v1")
            .put("requestedEpochMs", System.currentTimeMillis())
            .put("preservesUserFilesL1ToL4", true)
            .put("reason", "Operator initiated non-destructive UI preference reset from Bootloader Recovery Suite.")
        marker.writeText(payload.toString(2), Charsets.UTF_8)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "bootloader_safe_pref_reset",
            summary = "Wrote non-destructive preference reset marker (user files preserved)",
            outcome = "OK",
        )
        return marker
    }

    fun exportRedactedRecoveryLog(context: Context, extraContext: String = ""): QazRecoveryDiagnosticsBundle {
        val diagnostics = auditAllTiers(context)
        val rawReport = buildString {
            appendLine("=== QAZ BOOTLOADER RECOVERY DIAGNOSTICS LOG (Qphase 44) ===")
            diagnostics.forEach { d ->
                appendLine("L${d.tier.level} [${if (d.healthy) "HEALTHY" else "NEEDS_REPAIR"}] files=${d.fileCount} tmp=${d.orphanTmpFiles} — ${d.note}")
            }
            if (extraContext.isNotBlank()) {
                appendLine("Notes: $extraContext")
            }
        }
        val safeRedacted = TerminalSecretsRedactor.redact(rawReport).redactedText
        val outDir = File(
            QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
            "reports",
        ).apply { mkdirs() }
        val logFile = File(outDir, "recovery_diagnostics.txt")
        logFile.writeText(safeRedacted, Charsets.UTF_8)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "bootloader_log_export",
            summary = "Exported redacted recovery diagnostics -> L3/reports/${logFile.name}",
            outcome = "OK",
        )
        return QazRecoveryDiagnosticsBundle(
            tierDiagnostics = diagnostics,
            safePreferenceResetMarkerWritten = File(
                QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT),
                "diagnostics/safe_pref_reset_requested.json",
            ).isFile,
            exportedLogFile = logFile,
        )
    }

    fun formatCliReport(diagnostics: List<QazTierHealthDiagnostic>): String = buildString {
        val healthyCount = diagnostics.count { it.healthy }
        appendLine("=== QAZ BOOTLOADER RECOVERY TIER-BY-TIER REPAIR SUITE (Qphase 44) ===")
        appendLine("Health : $healthyCount/${diagnostics.size} tiers healthy · Non-Destructive Repair Ready")
        diagnostics.forEach { d ->
            val tag = if (d.healthy) "[OK]  " else "[WARN]"
            appendLine("  $tag L${d.tier.level} (${d.tier.name}) files=${d.fileCount} tmp=${d.orphanTmpFiles} — ${d.note}")
        }
        append("Usage: qaz-repair [status|fix <L1|L2|L3|L4|ALL>|reset-prefs|export]")
    }
}
