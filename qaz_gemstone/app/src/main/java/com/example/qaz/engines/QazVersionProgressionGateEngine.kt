package com.example.qaz.engines

import android.content.Context
import com.example.BuildConfig
import com.example.qaz.contracts.QazContractVersionPolicy
import com.example.qaz.core.BetaVersionAuditLogger
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File

data class QazVersionProgressionDecision(
    val currentVersionCode: Int,
    val candidateVersionCode: Int,
    val allowed: Boolean,
    val reason: String,
)

data class QazVersionGateAuditReport(
    val versionTruthPassed: Boolean,
    val monotonicFloorVerified: Boolean,
    val downgradeRejected: Boolean,
    val ordinalFormattingVerified: Boolean,
    val currentVersionLabel: String,
    val exportedAuditFile: File?,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = versionTruthPassed && monotonicFloorVerified && downgradeRejected && ordinalFormattingVerified
}

/**
 * QE.0081–QE.0090 [versioning]: Version Truth & Monotonic Progression Gates Engine.
 *
 * Cross-checks single-source Play Console monotonic version truth (`versionCode >= 24`,
 * `versionName = "24.0"`, `Beta_Version 1.0`, `releaseOrdinal = 100`), rejects any
 * simulated `versionCode` downgrade, validates integer Beta ordinal formatting math,
 * and exports a signed progression audit to `L3/reports/qe_version_gate_audit.json`.
 */
object QazVersionProgressionGateEngine {

    const val PLAY_CONSOLE_MONOTONIC_FLOOR: Int = 24

    fun evaluateCandidateVersionCode(
        candidateCode: Int,
        currentCode: Int = BuildConfig.VERSION_CODE,
    ): QazVersionProgressionDecision {
        val floor = maxOf(currentCode, PLAY_CONSOLE_MONOTONIC_FLOOR)
        return when {
            candidateCode < PLAY_CONSOLE_MONOTONIC_FLOOR -> QazVersionProgressionDecision(
                currentVersionCode = currentCode,
                candidateVersionCode = candidateCode,
                allowed = false,
                reason = "Rejected: candidate vc$candidateCode is below Play Console monotonic floor ($PLAY_CONSOLE_MONOTONIC_FLOOR).",
            )
            candidateCode < currentCode -> QazVersionProgressionDecision(
                currentVersionCode = currentCode,
                candidateVersionCode = candidateCode,
                allowed = false,
                reason = "Rejected: candidate vc$candidateCode downgrades current vc$currentCode.",
            )
            candidateCode == floor -> QazVersionProgressionDecision(
                currentVersionCode = currentCode,
                candidateVersionCode = candidateCode,
                allowed = true,
                reason = "Parity maintained at canonical monotonic floor vc$floor.",
            )
            else -> QazVersionProgressionDecision(
                currentVersionCode = currentCode,
                candidateVersionCode = candidateCode,
                allowed = true,
                reason = "Monotonic progression approved: vc$currentCode -> vc$candidateCode.",
            )
        }
    }

    fun runProgressionGateAudit(
        context: Context,
        exportReport: Boolean = true,
    ): QazVersionGateAuditReport {
        val startNs = System.nanoTime()
        val truth = BetaVersionAuditLogger.verifyVersionTruthIntegrity()
        val floorOk = BuildConfig.VERSION_CODE >= PLAY_CONSOLE_MONOTONIC_FLOOR
        val downgradeBlocked = !evaluateCandidateVersionCode(PLAY_CONSOLE_MONOTONIC_FLOOR - 1).allowed
        val ordinalMathOk =
            QazContractVersionPolicy.formatBetaLabelPure(100) == "Beta_Version 1.0" &&
                QazContractVersionPolicy.formatBetaLabelPure(101) == "Beta_Version 1.01" &&
                QazContractVersionPolicy.formatBetaLabelPure(199) == "Beta_Version 1.99" &&
                QazContractVersionPolicy.formatBetaLabelPure(200) == "Beta_Version 2.0"

        val label = "${truth.canonicalBetaLabel} (v${BuildConfig.VERSION_NAME} / vc${BuildConfig.VERSION_CODE})"
        val exported = if (exportReport) {
            val reportsDir = File(
                QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
                "reports",
            ).apply { mkdirs() }
            val f = File(reportsDir, "qe_version_gate_audit.json")
            val json = JSONObject()
                .put("schema", "qaz.qe.version.progression.gate.v1")
                .put("applicationId", BuildConfig.APPLICATION_ID)
                .put("versionName", BuildConfig.VERSION_NAME)
                .put("versionCode", BuildConfig.VERSION_CODE)
                .put("playConsoleFloor", PLAY_CONSOLE_MONOTONIC_FLOOR)
                .put("versionTruthPassed", truth.passed)
                .put("monotonicFloorVerified", floorOk)
                .put("downgradeRejected", downgradeBlocked)
                .put("ordinalFormattingVerified", ordinalMathOk)
            QazAtomicPersistenceEngine.writeJsonAtomic(f, json)
            f
        } else {
            null
        }

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0081_version_progression_gate",
            summary = "Version gate: truth=${truth.passed}, floor=$floorOk, noDowngrade=$downgradeBlocked, ordinal=$ordinalMathOk",
            outcome = if (truth.passed && floorOk && downgradeBlocked && ordinalMathOk) "OK" else "WARN",
        )
        return QazVersionGateAuditReport(
            versionTruthPassed = truth.passed,
            monotonicFloorVerified = floorOk,
            downgradeRejected = downgradeBlocked,
            ordinalFormattingVerified = ordinalMathOk,
            currentVersionLabel = label,
            exportedAuditFile = exported,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazVersionGateAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 1 (QE.0081–QE.0090) — VERSION TRUTH & MONOTONIC GATES ===")
        appendLine("Identity : ${report.currentVersionLabel}")
        appendLine("Checks   : Truth=${report.versionTruthPassed} · Floor(>=24)=${report.monotonicFloorVerified} · DowngradeBlocked=${report.downgradeRejected} · OrdinalMath=${report.ordinalFormattingVerified}")
        report.exportedAuditFile?.let { appendLine("Export   : L3/reports/${it.name}") }
        appendLine("Status   : ${if (report.allPassed) "PASS (MONOTONIC TRUTH LOCKED)" else "FAIL"} (${report.durationMicros}us)")
        append("Usage    : qaz-qe-version [verify | simulate <versionCode> | export]")
    }
}
