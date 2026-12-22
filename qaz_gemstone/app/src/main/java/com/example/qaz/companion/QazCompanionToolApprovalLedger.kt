package com.example.qaz.companion

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.TerminalSecretsRedactor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class QazToolRiskLevel(val badge: String) {
    LOW_READ_ONLY("LOW · READ-ONLY"),
    MEDIUM_WORKSPACE_WRITE("MEDIUM · WORKSPACE WRITE"),
    HIGH_DESTRUCTIVE("HIGH · DESTRUCTIVE"),
    BLOCKED_POLICY("BLOCKED · POLICY GUARD"),
}

enum class QazToolApprovalDecision(val badge: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    DENIED("DENIED"),
    BLOCKED("BLOCKED");

    companion object {
        fun fromName(raw: String?): QazToolApprovalDecision =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

data class QazToolDryRunPreview(
    val sanitizedCommand: String,
    val targetTier: IsolationTier,
    val riskLevel: QazToolRiskLevel,
    val affectedScope: String,
    val policyReason: String,
    val canApprove: Boolean,
)

data class QazToolApprovalRecord(
    val callId: String,
    val actorPersona: String,
    val sanitizedCommand: String,
    val targetTier: IsolationTier,
    val riskLevel: QazToolRiskLevel,
    val affectedScope: String,
    val policyReason: String,
    val decision: QazToolApprovalDecision,
    val createdAtEpochMs: Long,
    val decidedAtEpochMs: Long? = null,
)

/**
 * Qphase 20: Companion Tool-Call Approval Ledger with Dry-Run Preview.
 *
 * Every companion-suggested terminal or workspace action passes through a deterministic dry-run
 * risk preview with secret redaction, explicit policy blocks (root/su, dynamic code loading,
 * Tier 1 mutation, Termux/tmux), and an auditable Tier 1 approval/denial ledger.
 */
object QazCompanionToolApprovalLedger {

    private const val STORE_REL_PATH = "companion/tool_approval_ledger.json"
    private const val MAX_RECORDS = 80

    private val POLICY_BLOCK_PATTERNS = listOf(
        Regex("\\b(su|sudo|magisk|supersu)\\b", RegexOption.IGNORE_CASE),
        Regex("rm\\s+-rf\\s+/", RegexOption.IGNORE_CASE),
        Regex("\\b(termux|tmux)\\b", RegexOption.IGNORE_CASE),
        Regex("\\.(dex|jar|so)\\b", RegexOption.IGNORE_CASE),
        Regex("/system/|/vendor/|/data/data/", RegexOption.IGNORE_CASE),
    )

    private val DESTRUCTIVE_PATTERNS = listOf(
        Regex("^\\s*(rm|rmdir|unlink|shred|truncate)\\b", RegexOption.IGNORE_CASE),
        Regex("--force|--delete|--wipe", RegexOption.IGNORE_CASE),
    )

    private val WRITE_PATTERNS = listOf(
        Regex("^\\s*(touch|mkdir|cp|mv|vim|qaz-nb\\s+new|qaz-macro\\s+save|qaz-env\\s+set|qaz-profile\\s+save)\\b", RegexOption.IGNORE_CASE),
        Regex(">>|(?<!2)>", RegexOption.IGNORE_CASE),
    )

    fun buildDryRunPreview(
        rawCommand: String,
        targetTier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    ): QazToolDryRunPreview {
        val redacted = TerminalSecretsRedactor.redact(rawCommand.trim()).redactedText
        val lower = redacted.lowercase(Locale.US)

        val blockedMatch = POLICY_BLOCK_PATTERNS.firstOrNull { it.containsMatchIn(redacted) }
        if (blockedMatch != null) {
            return QazToolDryRunPreview(
                sanitizedCommand = redacted,
                targetTier = targetTier,
                riskLevel = QazToolRiskLevel.BLOCKED_POLICY,
                affectedScope = "Rejected before execution",
                policyReason = "Blocked by QAZ rootless & Play Creator policy guard (disallowed binary/path/DCL pattern).",
                canApprove = false,
            )
        }

        val isDestructive = DESTRUCTIVE_PATTERNS.any { it.containsMatchIn(redacted) }
        val isWrite = isDestructive || WRITE_PATTERNS.any { it.containsMatchIn(redacted) }

        if (targetTier == IsolationTier.TIER_1_SANDBOX_ROOT && isWrite) {
            return QazToolDryRunPreview(
                sanitizedCommand = redacted,
                targetTier = targetTier,
                riskLevel = QazToolRiskLevel.BLOCKED_POLICY,
                affectedScope = "Tier 1 Sandbox Root (Protected)",
                policyReason = "Tier 1 Sandbox Root is immutable to companion write/delete calls.",
                canApprove = false,
            )
        }

        return when {
            isDestructive -> QazToolDryRunPreview(
                sanitizedCommand = redacted,
                targetTier = targetTier,
                riskLevel = QazToolRiskLevel.HIGH_DESTRUCTIVE,
                affectedScope = "L${targetTier.level} (${targetTier.shortTitle}) — destructive file operation",
                policyReason = "Requires explicit operator confirmation; destructive operations are logged in Tier 1.",
                canApprove = true,
            )
            isWrite -> QazToolDryRunPreview(
                sanitizedCommand = redacted,
                targetTier = targetTier,
                riskLevel = QazToolRiskLevel.MEDIUM_WORKSPACE_WRITE,
                affectedScope = "L${targetTier.level} (${targetTier.shortTitle}) — workspace mutation",
                policyReason = "Modifies files inside isolated workspace tier; requires operator approval.",
                canApprove = true,
            )
            lower.isEmpty() -> QazToolDryRunPreview(
                sanitizedCommand = "",
                targetTier = targetTier,
                riskLevel = QazToolRiskLevel.BLOCKED_POLICY,
                affectedScope = "None",
                policyReason = "Empty command cannot be approved.",
                canApprove = false,
            )
            else -> QazToolDryRunPreview(
                sanitizedCommand = redacted,
                targetTier = targetTier,
                riskLevel = QazToolRiskLevel.LOW_READ_ONLY,
                affectedScope = "L${targetTier.level} (${targetTier.shortTitle}) — read-only inspection",
                policyReason = "Read-only diagnostic command; safe to approve after reviewing preview.",
                canApprove = true,
            )
        }
    }

    fun proposeToolCall(
        context: Context,
        rawCommand: String,
        targetTier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        actorPersona: String = "QAZ",
    ): QazToolApprovalRecord {
        val preview = buildDryRunPreview(rawCommand, targetTier)
        val existing = listLedger(context)
        val now = System.currentTimeMillis()
        val callId = "TCL-${(existing.size + 1).toString().padStart(3, '0')}"
        val initialDecision = if (preview.canApprove) {
            QazToolApprovalDecision.PENDING
        } else {
            QazToolApprovalDecision.BLOCKED
        }
        val record = QazToolApprovalRecord(
            callId = callId,
            actorPersona = actorPersona,
            sanitizedCommand = preview.sanitizedCommand,
            targetTier = targetTier,
            riskLevel = preview.riskLevel,
            affectedScope = preview.affectedScope,
            policyReason = preview.policyReason,
            decision = initialDecision,
            createdAtEpochMs = now,
            decidedAtEpochMs = if (initialDecision == QazToolApprovalDecision.BLOCKED) now else null,
        )
        saveLedger(context, (listOf(record) + existing).take(MAX_RECORDS))
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.COMPANION,
            action = "tool_approval_propose",
            summary = "Proposed $callId [${record.riskLevel.badge}] -> ${record.decision.badge}",
            outcome = if (initialDecision == QazToolApprovalDecision.BLOCKED) "WARN" else "OK",
        )
        return record
    }

    fun approveToolCall(context: Context, callId: String): QazToolApprovalRecord? {
        val records = listLedger(context)
        val target = records.firstOrNull { it.callId.equals(callId.trim(), ignoreCase = true) }
            ?: return null
        // Fail-closed: NEVER allow approving a BLOCKED_POLICY entry
        if (target.riskLevel == QazToolRiskLevel.BLOCKED_POLICY || target.decision == QazToolApprovalDecision.BLOCKED) {
            return target
        }
        val updated = target.copy(
            decision = QazToolApprovalDecision.APPROVED,
            decidedAtEpochMs = System.currentTimeMillis(),
        )
        saveLedger(context, records.map { if (it.callId == updated.callId) updated else it })
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.COMPANION,
            action = "tool_approval_approve",
            summary = "Approved ${updated.callId}: ${updated.sanitizedCommand.take(60)}",
            outcome = "OK",
        )
        return updated
    }

    fun denyToolCall(context: Context, callId: String): QazToolApprovalRecord? {
        val records = listLedger(context)
        val target = records.firstOrNull { it.callId.equals(callId.trim(), ignoreCase = true) }
            ?: return null
        if (target.decision == QazToolApprovalDecision.BLOCKED) return target
        val updated = target.copy(
            decision = QazToolApprovalDecision.DENIED,
            decidedAtEpochMs = System.currentTimeMillis(),
        )
        saveLedger(context, records.map { if (it.callId == updated.callId) updated else it })
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.COMPANION,
            action = "tool_approval_deny",
            summary = "Denied ${updated.callId}: ${updated.sanitizedCommand.take(60)}",
            outcome = "OK",
        )
        return updated
    }

    fun listLedger(context: Context): List<QazToolApprovalRecord> {
        val file = storeFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val risk = QazToolRiskLevel.entries.firstOrNull { it.name == o.optString("riskLevel") }
                        ?: QazToolRiskLevel.LOW_READ_ONLY
                    add(
                        QazToolApprovalRecord(
                            callId = o.optString("callId"),
                            actorPersona = o.optString("actorPersona", "QAZ"),
                            sanitizedCommand = o.optString("sanitizedCommand"),
                            targetTier = IsolationTier.fromLevel(o.optInt("targetTierLevel", 3)),
                            riskLevel = risk,
                            affectedScope = o.optString("affectedScope"),
                            policyReason = o.optString("policyReason"),
                            decision = QazToolApprovalDecision.fromName(o.optString("decision")),
                            createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                            decidedAtEpochMs = if (o.has("decidedAtEpochMs") && !o.isNull("decidedAtEpochMs")) {
                                o.optLong("decidedAtEpochMs")
                            } else {
                                null
                            },
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun clearLedger(context: Context) {
        saveLedger(context, emptyList())
    }

    fun formatCliReport(records: List<QazToolApprovalRecord>): String = buildString {
        appendLine("=== QAZ COMPANION TOOL-CALL APPROVAL LEDGER (Qphase 20) ===")
        appendLine(
            "Entries: ${records.size} · Pending: ${records.count { it.decision == QazToolApprovalDecision.PENDING }} · " +
                "Approved: ${records.count { it.decision == QazToolApprovalDecision.APPROVED }} · " +
                "Blocked: ${records.count { it.decision == QazToolApprovalDecision.BLOCKED }}"
        )
        if (records.isEmpty()) {
            appendLine("  (No tool-call proposals recorded yet)")
        } else {
            records.take(10).forEach { r ->
                appendLine("  [${r.callId}] ${r.decision.badge} · ${r.riskLevel.badge} · L${r.targetTier.level}")
                appendLine("    cmd: ${r.sanitizedCommand}")
                appendLine("    why: ${r.policyReason}")
            }
        }
        append("Usage: qaz-tool-ledger [list|preview <cmd>|propose <cmd>|approve <id>|deny <id>|clear]")
    }

    private fun storeFile(context: Context): File {
        val root = QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        val target = File(root, STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    private fun saveLedger(context: Context, records: List<QazToolApprovalRecord>) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val arr = JSONArray()
        records.forEach { r ->
            val obj = JSONObject()
                .put("callId", r.callId)
                .put("actorPersona", r.actorPersona)
                .put("sanitizedCommand", r.sanitizedCommand)
                .put("targetTierLevel", r.targetTier.level)
                .put("riskLevel", r.riskLevel.name)
                .put("affectedScope", r.affectedScope)
                .put("policyReason", r.policyReason)
                .put("decision", r.decision.name)
                .put("createdAtEpochMs", r.createdAtEpochMs)
            if (r.decidedAtEpochMs != null) {
                obj.put("decidedAtEpochMs", r.decidedAtEpochMs)
            }
            arr.put(obj)
        }
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
