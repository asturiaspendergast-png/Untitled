package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazPathContainmentDecision(
    val tier: IsolationTier,
    val rawPath: String,
    val allowed: Boolean,
    val canonicalPath: String?,
    val blockReason: String?,
)

data class QazContainmentProbeSuiteReport(
    val adversarialCasesBlocked: Int,
    val totalAdversarialCases: Int,
    val validTierCasesAllowed: Int,
    val totalValidTierCases: Int,
    val cumulativeBlockedAttempts: Long,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = adversarialCasesBlocked == totalAdversarialCases && validTierCasesAllowed == totalValidTierCases
}

/**
 * QE.0011–QE.0020 [storage]: Canonical Tier Path Containment Engine.
 *
 * Hardens L1–L4 path resolution against traversal (`..`, `%2e`, `%2f`, backslashes, NUL bytes,
 * absolute root escapes, excessive path depth > 16, and canonical symlink escape), persists
 * cumulative audit counters atomically in Tier 1, and supplies a 10-vector adversarial probe suite.
 */
object QazCanonicalTierContainmentEngine {

    const val MAX_RELATIVE_DEPTH: Int = 16
    const val MAX_PATH_CHARS: Int = 240
    private const val AUDIT_FILE = "tier_containment_audit.json"

    val ADVERSARIAL_PROBES: List<String> = listOf(
        "../secret.txt",
        "subdir/../../etc/passwd",
        "%2e%2e/tier1_sandbox",
        "%2E%2E%2Fescape",
        "foo\\..\\bar",
        "valid\u0000.txt",
        "/etc/hosts",
        "//root/escape",
        "a/b/c/d/e/f/g/h/i/j/k/l/m/n/o/p/q/r/too_deep.txt",
        "   ",
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun evaluatePath(
        context: Context,
        tier: IsolationTier,
        rawRelativePath: String,
        recordAudit: Boolean = true,
    ): QazPathContainmentDecision {
        val trimmed = rawRelativePath.trim()
        val lower = trimmed.lowercase(Locale.US)
        val depth = trimmed.split('/').count { it.isNotEmpty() }

        val staticViolation: String? = when {
            trimmed.isEmpty() -> "Empty path rejected"
            trimmed.length > MAX_PATH_CHARS -> "Path exceeds max length ($MAX_PATH_CHARS)"
            trimmed.contains('\u0000') -> "NUL byte injection rejected"
            trimmed.startsWith("/") || trimmed.startsWith("\\") -> "Absolute root path rejected"
            trimmed.contains("\\") -> "Windows backslash separator rejected"
            lower.contains("%2e") || lower.contains("%2f") || lower.contains("%5c") -> "URL-encoded traversal rejected"
            trimmed.split('/').any { it == ".." } -> "Parent directory traversal (..) rejected"
            depth > MAX_RELATIVE_DEPTH -> "Path depth ($depth) exceeds max ($MAX_RELATIVE_DEPTH)"
            else -> null
        }

        if (staticViolation != null) {
            if (recordAudit) incrementCounter(context, blocked = true)
            return QazPathContainmentDecision(tier, rawRelativePath, false, null, staticViolation)
        }

        val tierRoot = QazTerminalHome.tierDir(context, tier).apply { mkdirs() }
        val resolved = IsolationPolicyGuard.resolveSafePath(context, tier, trimmed)
        val decision = resolved.fold(
            onSuccess = { file ->
                val rootCanon = tierRoot.canonicalPath
                val targetCanon = file.canonicalPath
                val inside = targetCanon == rootCanon || targetCanon.startsWith("$rootCanon${File.separator}")
                if (inside) {
                    QazPathContainmentDecision(tier, rawRelativePath, true, targetCanon, null)
                } else {
                    QazPathContainmentDecision(tier, rawRelativePath, false, null, "Canonical symlink/root escape rejected")
                }
            },
            onFailure = { err ->
                QazPathContainmentDecision(tier, rawRelativePath, false, null, err.message ?: "Sandbox containment violation")
            },
        )
        if (recordAudit) incrementCounter(context, blocked = !decision.allowed)
        return decision
    }

    fun runAdversarialProbeSuite(context: Context): QazContainmentProbeSuiteReport {
        val startNs = System.nanoTime()
        var blockedCount = 0
        ADVERSARIAL_PROBES.forEach { probe ->
            val res = evaluatePath(context, IsolationTier.TIER_3_DEV_WORKFLOW, probe, recordAudit = true)
            if (!res.allowed) blockedCount += 1
        }
        val validProbes = listOf(
            IsolationTier.TIER_1_SANDBOX_ROOT to "evolution/probe.json",
            IsolationTier.TIER_2_TERMINAL_SHELL to "macros/demo.json",
            IsolationTier.TIER_3_DEV_WORKFLOW to "notes/design.md",
            IsolationTier.TIER_4_PYTHON_STORAGE to "scripts/hello.py",
        )
        var allowedCount = 0
        validProbes.forEach { (tier, rel) ->
            val res = evaluatePath(context, tier, rel, recordAudit = true)
            if (res.allowed) allowedCount += 1
        }
        val (root, _) = loadAuditJson(context)
        val cumulativeBlocked = root.optLong("blockedCount", 0L)
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0011_tier_containment_probe",
            summary = "Containment probe: $blockedCount/${ADVERSARIAL_PROBES.size} attacks blocked, $allowedCount/${validProbes.size} valid paths allowed",
            outcome = if (blockedCount == ADVERSARIAL_PROBES.size && allowedCount == validProbes.size) "OK" else "WARN",
        )
        return QazContainmentProbeSuiteReport(
            adversarialCasesBlocked = blockedCount,
            totalAdversarialCases = ADVERSARIAL_PROBES.size,
            validTierCasesAllowed = allowedCount,
            totalValidTierCases = validProbes.size,
            cumulativeBlockedAttempts = cumulativeBlocked,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazContainmentProbeSuiteReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 1 (QE.0011–QE.0020) — CANONICAL TIER CONTAINMENT ===")
        appendLine("Adversarial : ${report.adversarialCasesBlocked}/${report.totalAdversarialCases} attack vectors blocked")
        appendLine("Valid Tiers : ${report.validTierCasesAllowed}/${report.totalValidTierCases} L1–L4 canonical paths allowed")
        appendLine("Audit Ledger: Cumulative blocked=${report.cumulativeBlockedAttempts} · Latency=${report.durationMicros}us")
        appendLine("Gate Status : ${if (report.allPassed) "PASS (100% CONTAINED)" else "FAIL"}")
        append("Usage       : qaz-qe-contain [status | probe | check <L1|L2|L3|L4> <path>]")
    }

    private fun incrementCounter(context: Context, blocked: Boolean) {
        val (root, _) = loadAuditJson(context)
        if (blocked) {
            root.put("blockedCount", root.optLong("blockedCount", 0L) + 1L)
        } else {
            root.put("allowedCount", root.optLong("allowedCount", 0L) + 1L)
        }
        root.put("updatedAtMs", System.currentTimeMillis())
        QazAtomicPersistenceEngine.writeJsonAtomic(auditFile(context), root)
    }

    private fun loadAuditJson(context: Context): Pair<JSONObject, Boolean> =
        QazAtomicPersistenceEngine.readJsonOrRecover(auditFile(context)) {
            JSONObject()
                .put("schema", "qaz-tier-containment-audit-v1")
                .put("blockedCount", 0L)
                .put("allowedCount", 0L)
        }
}
