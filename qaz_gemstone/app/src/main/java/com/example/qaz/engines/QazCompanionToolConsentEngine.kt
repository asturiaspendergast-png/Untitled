package com.example.qaz.engines

import com.example.qaz.model.IsolationTier

enum class QazToolRiskLevel(val label: String, val requiresExplicitConsent: Boolean) {
    READ_ONLY("Read-Only", false),
    WORKSPACE_WRITE("Workspace Write", true),
    DESTRUCTIVE("Destructive", true),
    PROHIBITED("Prohibited", true),
}

data class QazToolDryRunPlan(
    val toolName: String,
    val targetTier: IsolationTier,
    val targetPath: String,
    val riskLevel: QazToolRiskLevel,
    val allowedToExecute: Boolean,
    val approvalToken: String,
    val dryRunSummary: String,
)

data class QazToolConsentAuditReport(
    val schemaVersion: String,
    val readOnlyAutoAllowed: Boolean,
    val writeRequiresConsentVerified: Boolean,
    val missingTokenBlocked: Boolean,
    val validTokenApproved: Boolean,
    val l1AndShellInjectionBlocked: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0481–QE.0490 [ai_tools]: Consent-Gated Companion Tool Execution & Dry-Run Audit Engine.
 *
 * Enforces mandatory dry-run risk classification before companion tool execution, requires
 * deterministic operator approval tokens for writes, and blocks L1/shell-injection/DCL invocations.
 */
object QazCompanionToolConsentEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-ai-tools-v1"

    private val SHELL_METACHARS = listOf(";", "&&", "||", "`", "$(", "|", ">", "<")

    fun buildDryRunPlan(
        toolName: String,
        targetTier: IsolationTier,
        targetPath: String,
    ): QazToolDryRunPlan {
        val cleanTool = toolName.trim().lowercase()
        val cleanPath = targetPath.trim()
        val hasShellInjection = SHELL_METACHARS.any { cleanPath.contains(it) || cleanTool.contains(it) }
        val hasTraversal = cleanPath.contains("..") || cleanPath.startsWith("/")
        val isDclTool = cleanTool.contains("dex") || cleanTool.contains("dlopen") || cleanTool.contains("su") || cleanTool.contains("termux")

        val risk = when {
            hasShellInjection || hasTraversal || isDclTool -> QazToolRiskLevel.PROHIBITED
            targetTier == IsolationTier.TIER_1_SANDBOX_ROOT && cleanTool != "read_status" -> QazToolRiskLevel.PROHIBITED
            cleanTool in setOf("read_file", "list_dir", "rag_search", "read_status") -> QazToolRiskLevel.READ_ONLY
            cleanTool in setOf("write_note", "export_patch", "run_python") -> QazToolRiskLevel.WORKSPACE_WRITE
            cleanTool in setOf("delete_file", "purge_trash") -> QazToolRiskLevel.DESTRUCTIVE
            else -> QazToolRiskLevel.PROHIBITED
        }

        val tokenSeed = "$SCHEMA_VERSION|$cleanTool|L${targetTier.level}|$cleanPath|${risk.name}"
        val token = QazModelFoundryPinEngine.sha256Hex(tokenSeed.toByteArray()).take(16)
        val allowed = risk != QazToolRiskLevel.PROHIBITED
        val summary = when (risk) {
            QazToolRiskLevel.PROHIBITED -> "BLOCKED: Prohibited tool '$cleanTool' or unsafe path '$cleanPath' on L${targetTier.level}"
            QazToolRiskLevel.READ_ONLY -> "DRY-RUN [READ-ONLY]: $cleanTool on L${targetTier.level}:$cleanPath"
            QazToolRiskLevel.WORKSPACE_WRITE -> "DRY-RUN [CONSENT REQUIRED]: Write via $cleanTool on L${targetTier.level}:$cleanPath (token=$token)"
            QazToolRiskLevel.DESTRUCTIVE -> "DRY-RUN [DESTRUCTIVE CONSENT REQUIRED]: $cleanTool on L${targetTier.level}:$cleanPath (token=$token)"
        }
        return QazToolDryRunPlan(
            toolName = cleanTool,
            targetTier = targetTier,
            targetPath = cleanPath,
            riskLevel = risk,
            allowedToExecute = allowed,
            approvalToken = token,
            dryRunSummary = summary,
        )
    }

    fun authorizeExecution(plan: QazToolDryRunPlan, suppliedApprovalToken: String?): Result<String> {
        if (!plan.allowedToExecute || plan.riskLevel == QazToolRiskLevel.PROHIBITED) {
            return Result.failure(SecurityException("Execution refused: ${plan.dryRunSummary}"))
        }
        if (!plan.riskLevel.requiresExplicitConsent) {
            return Result.success("EXECUTED [READ-ONLY]: ${plan.toolName} on L${plan.targetTier.level}:${plan.targetPath}")
        }
        if (suppliedApprovalToken.isNullOrBlank() || suppliedApprovalToken.trim() != plan.approvalToken) {
            return Result.failure(SecurityException("Explicit operator consent token required (expected ${plan.approvalToken})"))
        }
        return Result.success("EXECUTED [CONSENT VERIFIED]: ${plan.toolName} on L${plan.targetTier.level}:${plan.targetPath}")
    }

    fun runToolConsentAudit(): QazToolConsentAuditReport {
        val started = System.nanoTime()

        val readPlan = buildDryRunPlan("read_file", IsolationTier.TIER_3_DEV_WORKFLOW, "notes/WORKFLOW.md")
        val readOk = readPlan.riskLevel == QazToolRiskLevel.READ_ONLY && authorizeExecution(readPlan, null).isSuccess

        val writePlan = buildDryRunPlan("write_note", IsolationTier.TIER_3_DEV_WORKFLOW, "notes/plan.md")
        val writeConsentReq = writePlan.riskLevel == QazToolRiskLevel.WORKSPACE_WRITE && writePlan.riskLevel.requiresExplicitConsent
        val missingBlocked = authorizeExecution(writePlan, null).isFailure && authorizeExecution(writePlan, "bad-token").isFailure
        val validApproved = authorizeExecution(writePlan, writePlan.approvalToken).isSuccess

        val l1Blocked = !buildDryRunPlan("write_note", IsolationTier.TIER_1_SANDBOX_ROOT, "config.json").allowedToExecute
        val injectionBlocked = !buildDryRunPlan("read_file", IsolationTier.TIER_3_DEV_WORKFLOW, "a.txt; rm -rf /").allowedToExecute
        val dclBlocked = !buildDryRunPlan("dlopen_so", IsolationTier.TIER_4_PYTHON_STORAGE, "mod.so").allowedToExecute

        val passed = readOk && writeConsentReq && missingBlocked && validApproved && l1Blocked && injectionBlocked && dclBlocked
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazToolConsentAuditReport(
            schemaVersion = SCHEMA_VERSION,
            readOnlyAutoAllowed = readOk,
            writeRequiresConsentVerified = writeConsentReq,
            missingTokenBlocked = missingBlocked,
            validTokenApproved = validApproved,
            l1AndShellInjectionBlocked = l1Blocked && injectionBlocked && dclBlocked,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazToolConsentAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 5 (QE.0481–QE.0490) — CONSENT-GATED AI TOOLS & DRY-RUN ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (TOOL CONSENT & DRY-RUN VERIFIED)" else "FAIL"}")
        appendLine("Checks    : readOnlyOk=${report.readOnlyAutoAllowed} · writeConsentReq=${report.writeRequiresConsentVerified} · missingTokenBlocked=${report.missingTokenBlocked} · validTokenOk=${report.validTokenApproved}")
        appendLine("Security  : l1AndInjectionBlocked=${report.l1AndShellInjectionBlocked}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-aitools [audit|dryrun <tool> <tier1-4> <path>]")
    }
}
