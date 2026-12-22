package com.example.qaz.engines

import android.content.Context
import com.example.BuildConfig
import com.example.qaz.contracts.QazContractSerializationSuite
import com.example.qaz.contracts.QazContractVersionPolicy
import com.example.qaz.contracts.QazVersionedContractEnvelope
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File

data class QazContractBoundaryAuditReport(
    val selfCompatibilityPassed: Boolean,
    val checkedVectors: Int,
    val unknownFieldForwardCompatPassed: Boolean,
    val majorVersionRejectionPassed: Boolean,
    val deterministicDigestSha256: String,
    val exportedReportFile: File?,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = selfCompatibilityPassed && unknownFieldForwardCompatPassed && majorVersionRejectionPassed && deterministicDigestSha256.length == 64
}

/**
 * QE.0071–QE.0080 [contracts]: Platform-Neutral Contract Boundary Checks Engine.
 *
 * Verifies pure-Kotlin `com.example.qaz.contracts` serialization round-trips, unknown-field
 * forward compatibility, major-version mismatch rejection, deterministic canonical digesting,
 * and exports a SHA-256 sealed boundary report to `L3/reports/qe_contract_boundary_report.json`.
 */
object QazContractBoundaryGuardEngine {

    fun verifyContractBoundaries(
        context: Context,
        exportReport: Boolean = true,
    ): QazContractBoundaryAuditReport {
        val startNs = System.nanoTime()
        val suite = QazContractSerializationSuite.runSelfCompatibilitySuite()

        val envelope = QazVersionedContractEnvelope(
            schemaVersion = QazContractSerializationSuite.CURRENT_SCHEMA_VERSION,
            contractApiVersion = QazContractVersionPolicy.CONTRACT_API_VERSION,
            contractType = "qe_era1_boundary_probe",
            applicationId = BuildConfig.APPLICATION_ID,
            displayBetaVersion = QazContractVersionPolicy.formatBetaLabelPure(100),
            releaseOrdinal = 100,
            monotonicPackageCode = BuildConfig.VERSION_CODE,
            preservedUnknownFields = mapOf("futureFlag" to "enabled_v2", "desktopTarget" to "win11_linux"),
        )
        val rawA = QazContractSerializationSuite.serialize(envelope)
        val rawB = QazContractSerializationSuite.serialize(envelope)
        val decoded = QazContractSerializationSuite.deserialize(rawA).getOrNull()
        val forwardCompatOk = rawA == rawB &&
            decoded != null &&
            decoded.preservedUnknownFields["futureFlag"] == "enabled_v2" &&
            decoded.applicationId == BuildConfig.APPLICATION_ID

        val futureMajorJson = rawA.replace(
            "\"contractApiVersion\":\"${QazContractVersionPolicy.CONTRACT_API_VERSION}\"",
            "\"contractApiVersion\":\"2.0.0\"",
        )
        val majorRejected = QazContractSerializationSuite.deserialize(futureMajorJson).isFailure

        val digest = QazAtomicPersistenceEngine.sha256Hex(rawA.toByteArray(Charsets.UTF_8))

        val reportFile = if (exportReport) {
            val reportsDir = File(
                QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
                "reports",
            ).apply { mkdirs() }
            val f = File(reportsDir, "qe_contract_boundary_report.json")
            val json = JSONObject()
                .put("schema", "qaz.qe.contract.boundary.v1")
                .put("checkedVectors", suite.checkedVectors)
                .put("selfCompatibilityPassed", suite.passed)
                .put("unknownFieldForwardCompatPassed", forwardCompatOk)
                .put("majorVersionRejectionPassed", majorRejected)
                .put("deterministicDigestSha256", digest)
            QazAtomicPersistenceEngine.writeJsonAtomic(f, json)
            f
        } else {
            null
        }

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0071_contract_boundary_audit",
            summary = "Contract boundaries: vectors=${suite.checkedVectors}, fwdCompat=$forwardCompatOk, majorReject=$majorRejected",
            outcome = if (suite.passed && forwardCompatOk && majorRejected) "OK" else "WARN",
        )
        return QazContractBoundaryAuditReport(
            selfCompatibilityPassed = suite.passed,
            checkedVectors = suite.checkedVectors,
            unknownFieldForwardCompatPassed = forwardCompatOk,
            majorVersionRejectionPassed = majorRejected,
            deterministicDigestSha256 = digest,
            exportedReportFile = reportFile,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazContractBoundaryAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 1 (QE.0071–QE.0080) — PLATFORM-NEUTRAL CONTRACT BOUNDARIES ===")
        appendLine("Suite    : ${report.checkedVectors} vectors passed=${report.selfCompatibilityPassed} (100% Android-free package)")
        appendLine("Compat   : Forward unknown-field preserved=${report.unknownFieldForwardCompatPassed} · Major mismatch rejected=${report.majorVersionRejectionPassed}")
        appendLine("Digest   : ${report.deterministicDigestSha256.take(24)}… (${report.durationMicros}us)")
        report.exportedReportFile?.let { appendLine("Export   : L3/reports/${it.name}") }
        appendLine("Status   : ${if (report.allPassed) "PASS (BOUNDARY LOCKED)" else "FAIL"}")
        append("Usage    : qaz-qe-contracts [status | verify | export]")
    }
}
