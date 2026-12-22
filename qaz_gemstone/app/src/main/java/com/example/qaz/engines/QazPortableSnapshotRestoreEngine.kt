package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazQeSnapshotFileRecord(
    val tier: IsolationTier,
    val relativePath: String,
    val content: String,
    val sha256: String,
)

data class QazQeSnapshotDryRunReport(
    val validBundle: Boolean,
    val bundleSha256Verified: Boolean,
    val totalRecords: Int,
    val wouldCreate: Int,
    val wouldModify: Int,
    val unchanged: Int,
    val violations: List<String>,
)

data class QazQeSnapshotAuditReport(
    val exportedRelativePath: String,
    val bundleSha256: String,
    val exportVerified: Boolean,
    val dryRunVerified: Boolean,
    val restoreRoundTripVerified: Boolean,
    val tamperRejectionVerified: Boolean,
    val l1TargetBlockedVerified: Boolean,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = exportVerified &&
            dryRunVerified &&
            restoreRoundTripVerified &&
            tamperRejectionVerified &&
            l1TargetBlockedVerified &&
            bundleSha256.length == 64
}

/**
 * QE.0371–QE.0380 [snapshots]: Portable Workspace Snapshot Export, Dry-Run & Restore Engine.
 *
 * Exports deterministic checksum-sealed `.qazsnap.json` bundles for writable workspace files
 * (`L2`–`L4`), supports non-destructive dry-run diff previews before writing disk, rejects
 * tampered digests, traversal paths, and Tier 1 (`L1`) restore targets, and performs atomic restores.
 */
object QazPortableSnapshotRestoreEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-snapshot-v1"
    const val EXPORT_SNAPSHOT_RELATIVE_PATH: String = "snapshots/qe_workspace_snapshot.qazsnap.json"
    private const val AUDIT_FILE = "qe_portable_snapshot_audit.json"

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun buildSnapshotJson(
        snapshotName: String,
        records: List<QazQeSnapshotFileRecord>,
    ): JSONObject {
        val sorted = records.sortedBy { "${it.tier.name}:${it.relativePath}" }
        val arr = JSONArray()
        val digestMaterial = StringBuilder()
        sorted.forEach { r ->
            val computedSha = QazAtomicPersistenceEngine.sha256Hex(r.content.toByteArray(Charsets.UTF_8))
            arr.put(
                JSONObject()
                    .put("tier", r.tier.name)
                    .put("relativePath", r.relativePath)
                    .put("content", r.content)
                    .put("sha256", computedSha),
            )
            digestMaterial.append(r.tier.name).append('|').append(r.relativePath).append('|').append(computedSha).append('\n')
        }
        val bundleSha = QazAtomicPersistenceEngine.sha256Hex(digestMaterial.toString().toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("schema", SCHEMA_VERSION)
            .put("snapshotName", snapshotName)
            .put("createdAtMs", System.currentTimeMillis())
            .put("recordCount", sorted.size)
            .put("bundleSha256", bundleSha)
            .put("records", arr)
    }

    fun dryRunInspect(context: Context, bundle: JSONObject): QazQeSnapshotDryRunReport {
        val violations = mutableListOf<String>()
        if (bundle.optString("schema") != SCHEMA_VERSION) {
            violations += "Unsupported snapshot schema: ${bundle.optString("schema")}"
        }
        val arr = bundle.optJSONArray("records") ?: JSONArray()
        val digestMaterial = StringBuilder()
        var wouldCreate = 0
        var wouldModify = 0
        var unchanged = 0

        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val tierName = o.optString("tier")
            val tier = runCatching { IsolationTier.valueOf(tierName) }.getOrNull()
            val rel = o.optString("relativePath")
            val content = o.optString("content")
            val declaredSha = o.optString("sha256")

            if (tier == null) {
                violations += "Invalid tier '$tierName'"
                continue
            }
            if (tier == IsolationTier.TIER_1_SANDBOX_ROOT) {
                violations += "Snapshot restore into Tier 1 (L1) is strictly forbidden: '$rel'"
                continue
            }
            val contain = QazCanonicalTierContainmentEngine.evaluatePath(context, tier, rel, recordAudit = false)
            if (!contain.allowed) {
                violations += "Containment guard rejected '$rel': ${contain.blockReason}"
                continue
            }
            val actualSha = QazAtomicPersistenceEngine.sha256Hex(content.toByteArray(Charsets.UTF_8))
            if (actualSha != declaredSha) {
                violations += "Per-file SHA-256 mismatch on '$rel'"
            }
            digestMaterial.append(tier.name).append('|').append(rel).append('|').append(declaredSha).append('\n')

            val target = File(QazTerminalHome.tierDir(context, tier), rel)
            when {
                !target.exists() -> wouldCreate++
                target.readText(Charsets.UTF_8) == content -> unchanged++
                else -> wouldModify++
            }
        }

        val expectedBundleSha = QazAtomicPersistenceEngine.sha256Hex(digestMaterial.toString().toByteArray(Charsets.UTF_8))
        val bundleShaOk = expectedBundleSha == bundle.optString("bundleSha256")
        if (!bundleShaOk) {
            violations += "Bundle SHA-256 integrity seal mismatch"
        }

        return QazQeSnapshotDryRunReport(
            validBundle = violations.isEmpty(),
            bundleSha256Verified = bundleShaOk,
            totalRecords = arr.length(),
            wouldCreate = wouldCreate,
            wouldModify = wouldModify,
            unchanged = unchanged,
            violations = violations,
        )
    }

    fun restoreSnapshot(context: Context, bundle: JSONObject): Result<Int> {
        val dryRun = dryRunInspect(context, bundle)
        if (!dryRun.validBundle) {
            return Result.failure(SecurityException("Snapshot restore blocked: ${dryRun.violations.joinToString("; ")}"))
        }
        val arr = bundle.optJSONArray("records") ?: JSONArray()
        var restored = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val tier = IsolationTier.valueOf(o.optString("tier"))
            val rel = o.optString("relativePath")
            val content = o.optString("content")
            val target = File(QazTerminalHome.tierDir(context, tier), rel)
            QazAtomicPersistenceEngine.writeTextAtomic(target, content)
            restored++
        }
        return Result.success(restored)
    }

    fun runSnapshotLifecycleAudit(context: Context): QazQeSnapshotAuditReport {
        val startNs = System.nanoTime()
        val probeRel = "snapshot_probe/workspace_preset.json"
        val originalContent = """{"preset":"NEBULA_GLASS_MEDALLION","mood":"happy","style":"Nebula Core"}"""
        val probeFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), probeRel)
        QazAtomicPersistenceEngine.writeTextAtomic(probeFile, originalContent)

        val bundle = buildSnapshotJson(
            snapshotName = "qe_era4_baseline",
            records = listOf(
                QazQeSnapshotFileRecord(
                    tier = IsolationTier.TIER_3_DEV_WORKFLOW,
                    relativePath = probeRel,
                    content = originalContent,
                    sha256 = QazAtomicPersistenceEngine.sha256Hex(originalContent.toByteArray(Charsets.UTF_8)),
                ),
            ),
        )
        val bundleSha = bundle.optString("bundleSha256")
        val exportFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), EXPORT_SNAPSHOT_RELATIVE_PATH)
        QazAtomicPersistenceEngine.writeJsonAtomic(exportFile, bundle)
        val exportOk = exportFile.isFile && bundleSha.length == 64

        // Mutate file on disk -> dry-run must report 1 wouldModify without changing file -> restore must revert
        QazAtomicPersistenceEngine.writeTextAtomic(probeFile, """{"preset":"MODIFIED"}""")
        val dryRun = dryRunInspect(context, bundle)
        val dryRunOk = dryRun.validBundle &&
            dryRun.wouldModify == 1 &&
            probeFile.readText(Charsets.UTF_8).contains("MODIFIED")

        val restoreRes = restoreSnapshot(context, bundle)
        val restoreOk = restoreRes.isSuccess && probeFile.readText(Charsets.UTF_8) == originalContent

        // Tamper test: alter bundleSha256 -> must reject
        val tampered = JSONObject(bundle.toString()).put("bundleSha256", "0".repeat(64))
        val tamperBlocked = restoreSnapshot(context, tampered).isFailure

        // L1 target test: must reject Tier 1 restore target
        val l1Bundle = buildSnapshotJson(
            snapshotName = "illegal_l1",
            records = listOf(
                QazQeSnapshotFileRecord(
                    tier = IsolationTier.TIER_1_SANDBOX_ROOT,
                    relativePath = "illegal.json",
                    content = "{}",
                    sha256 = "",
                ),
            ),
        )
        val l1Blocked = restoreSnapshot(context, l1Bundle).isFailure

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("bundleSha256", bundleSha)
                .put("exportVerified", exportOk)
                .put("dryRunVerified", dryRunOk)
                .put("restoreRoundTripVerified", restoreOk)
                .put("tamperRejectionVerified", tamperBlocked)
                .put("l1TargetBlockedVerified", l1Blocked)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0371_portable_snapshot_audit",
            summary = "Portable Snapshot audit: export=$exportOk, dryRun=$dryRunOk, restore=$restoreOk, tamperBlock=$tamperBlocked",
            outcome = if (exportOk && dryRunOk && restoreOk && tamperBlocked && l1Blocked) "OK" else "WARN",
        )

        return QazQeSnapshotAuditReport(
            exportedRelativePath = EXPORT_SNAPSHOT_RELATIVE_PATH,
            bundleSha256 = bundleSha,
            exportVerified = exportOk,
            dryRunVerified = dryRunOk,
            restoreRoundTripVerified = restoreOk,
            tamperRejectionVerified = tamperBlocked,
            l1TargetBlockedVerified = l1Blocked,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeSnapshotAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0371–QE.0380) — PORTABLE WORKSPACE SNAPSHOTS ===")
        appendLine("Lifecycle  : Export=${report.exportVerified} · DryRun=${report.dryRunVerified} · RestoreRoundTrip=${report.restoreRoundTripVerified}")
        appendLine("Guards     : TamperRejected=${report.tamperRejectionVerified} · L1Blocked=${report.l1TargetBlockedVerified} · SHA=${report.bundleSha256.take(12)}…")
        appendLine("Status     : ${if (report.allPassed) "PASS (SNAPSHOTS VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-snapshot [audit]")
    }
}
