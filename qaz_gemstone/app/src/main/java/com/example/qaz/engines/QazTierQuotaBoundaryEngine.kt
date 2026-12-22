package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazQeTierQuotaSnapshot(
    val tier: IsolationTier,
    val canonicalRoot: String,
    val fileCount: Int,
    val usedBytes: Long,
    val quotaBytes: Long,
    val userWritable: Boolean,
    val withinQuota: Boolean,
) {
    val utilizationPercent: Double
        get() = if (quotaBytes <= 0L) 0.0 else (usedBytes.toDouble() * 100.0 / quotaBytes.toDouble()).coerceIn(0.0, 100.0)
}

data class QazQeTierQuotaAuditReport(
    val tiers: List<QazQeTierQuotaSnapshot>,
    val allRootsDisjoint: Boolean,
    val allWithinQuota: Boolean,
    val l1WriteGuardVerified: Boolean,
    val totalUsedBytes: Long,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = tiers.size == IsolationTier.entries.size &&
            allRootsDisjoint &&
            allWithinQuota &&
            l1WriteGuardVerified
}

/**
 * QE.0301–QE.0310 [tier_isolation]: L1–L4 Logical Isolation Boundary Audits & Quotas Engine.
 *
 * Measures live recursive byte usage and file counts across all four QAZ isolation tiers (L1–L4),
 * enforces per-tier storage ceilings, verifies pairwise disjoint canonical roots, checks L1
 * system-only write protection, and persists an atomic audit snapshot in Tier 1.
 */
object QazTierQuotaBoundaryEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-tier-quota-v1"
    private const val AUDIT_FILE = "qe_tier_quota_audit.json"

    val TIER_QUOTA_BYTES: Map<IsolationTier, Long> = mapOf(
        IsolationTier.TIER_1_SANDBOX_ROOT to 64L * 1024L * 1024L,
        IsolationTier.TIER_2_TERMINAL_SHELL to 128L * 1024L * 1024L,
        IsolationTier.TIER_3_DEV_WORKFLOW to 512L * 1024L * 1024L,
        IsolationTier.TIER_4_PYTHON_STORAGE to 2048L * 1024L * 1024L,
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun isUserWritable(tier: IsolationTier): Boolean = tier != IsolationTier.TIER_1_SANDBOX_ROOT

    fun runTierQuotaAudit(context: Context): QazQeTierQuotaAuditReport {
        val startNs = System.nanoTime()
        val snapshots = IsolationTier.entries.map { tier ->
            val root = QazTerminalHome.tierDir(context, tier).apply { mkdirs() }
            val (files, bytes) = measureDirectory(root)
            val quota = TIER_QUOTA_BYTES[tier] ?: (128L * 1024L * 1024L)
            QazQeTierQuotaSnapshot(
                tier = tier,
                canonicalRoot = root.canonicalPath,
                fileCount = files,
                usedBytes = bytes,
                quotaBytes = quota,
                userWritable = isUserWritable(tier),
                withinQuota = bytes <= quota,
            )
        }

        // Verify no two tier roots are identical or nested inside one another
        var disjoint = true
        for (i in snapshots.indices) {
            for (j in i + 1 until snapshots.size) {
                val a = snapshots[i].canonicalRoot
                val b = snapshots[j].canonicalRoot
                if (a == b || a.startsWith("$b${File.separator}") || b.startsWith("$a${File.separator}")) {
                    disjoint = false
                }
            }
        }

        val allQuota = snapshots.all { it.withinQuota }
        val l1Guard = !isUserWritable(IsolationTier.TIER_1_SANDBOX_ROOT) &&
            !QazCanonicalTierContainmentEngine.evaluatePath(
                context = context,
                tier = IsolationTier.TIER_3_DEV_WORKFLOW,
                rawRelativePath = "../tier1_sandbox/escape.json",
                recordAudit = false,
            ).allowed

        val totalBytes = snapshots.sumOf { it.usedBytes }
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        val tiersArr = JSONArray()
        snapshots.forEach { s ->
            tiersArr.put(
                JSONObject()
                    .put("tier", s.tier.name)
                    .put("fileCount", s.fileCount)
                    .put("usedBytes", s.usedBytes)
                    .put("quotaBytes", s.quotaBytes)
                    .put("userWritable", s.userWritable)
                    .put("withinQuota", s.withinQuota),
            )
        }
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("allRootsDisjoint", disjoint)
                .put("allWithinQuota", allQuota)
                .put("l1WriteGuardVerified", l1Guard)
                .put("totalUsedBytes", totalBytes)
                .put("tiers", tiersArr)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0301_tier_quota_audit",
            summary = "L1–L4 Quota Audit: disjoint=$disjoint, withinQuota=$allQuota, total=${totalBytes / 1024}KB",
            outcome = if (disjoint && allQuota && l1Guard) "OK" else "WARN",
        )

        return QazQeTierQuotaAuditReport(
            tiers = snapshots,
            allRootsDisjoint = disjoint,
            allWithinQuota = allQuota,
            l1WriteGuardVerified = l1Guard,
            totalUsedBytes = totalBytes,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeTierQuotaAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0301–QE.0310) — L1–L4 ISOLATION & QUOTAS ===")
        appendLine("Boundary   : DisjointRoots=${report.allRootsDisjoint} · WithinQuota=${report.allWithinQuota} · L1WriteGuard=${report.l1WriteGuardVerified}")
        report.tiers.forEach { s ->
            val usedKb = s.usedBytes / 1024L
            val quotaMb = s.quotaBytes / (1024L * 1024L)
            val mode = if (s.userWritable) "RW" else "SYS-ONLY"
            appendLine("  [${s.tier.name.padEnd(22)}] $mode · ${s.fileCount} files · ${usedKb}KB / ${quotaMb}MB (${String.format(Locale.US, "%.2f", s.utilizationPercent)}%)")
        }
        appendLine("Status     : ${if (report.allPassed) "PASS (L1–L4 ISOLATED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-tierquota [audit | status]")
    }

    private fun measureDirectory(dir: File): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        dir.walkTopDown().maxDepth(16).forEach { f ->
            if (f.isFile) {
                count++
                bytes += f.length().coerceAtLeast(0L)
            }
        }
        return count to bytes
    }
}
