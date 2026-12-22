package com.example.qaz.engines

import android.content.Context
import com.example.qaz.contracts.QazIsolatedPersonaMemoryLedger
import com.example.qaz.contracts.QazMemoryPromotionStatus
import com.example.qaz.contracts.QazPersonaBridgeEnvelope
import com.example.qaz.contracts.QazPersonaBridgeProtocol
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.contracts.QazPersonaMemoryRecord
import com.example.qaz.contracts.QazPersonaProvenance
import com.example.qaz.contracts.QazVeraRehydrationAuditSummary

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 5 (`RV2.05`):
 * Vera Bishop Canonical Package Restoration, Strict LLM Separation & Versioned Kotlin/Python Bridge (`P0/P1`).
 */
data class QazRv2Phase5VeraReport(
    val status: String,
    val bridgeContractVersion: String,
    val offlineDeterministicTickPassed: Boolean,
    val llmFaultIsolationPassed: Boolean,
    val llmAutoPromotionBlockedPassed: Boolean,
    val dualPersonaIsolationPassed: Boolean,
    val crashRecoveryRestorePassed: Boolean,
    val rehydrationAudit: QazVeraRehydrationAuditSummary,
    val sampleEnvelope: QazPersonaBridgeEnvelope,
    val allPassed: Boolean,
    val durationMicros: Long,
)

object QazRemasterV2Phase5VeraBridgeEngine {

    const val PHASE_5_DOC_PATH: String = "docs/remaster_v2/PHASE_05_VERA_BISHOP_RESTORATION_AND_BRIDGE_REPORT.md"

    fun runPhase5VeraBridgeAudit(context: Context? = null): QazRv2Phase5VeraReport {
        val started = System.nanoTime()
        val ledger = QazIsolatedPersonaMemoryLedger()

        // 1) Offline deterministic persona tick with NO LLM connected
        val offlineTick = QazPersonaBridgeProtocol.runDeterministicTick(
            personaId = QazPersonaId.VERA_BISHOP,
            sessionId = "rv2-p5-offline-${context?.packageName ?: "jvm"}",
            eventId = "ev-offline-1",
            userInput = "Inspect deterministic offline tick",
            llmConnected = false,
            ledger = ledger,
        )
        val offlineOk = offlineTick.contractVersion == QazPersonaBridgeProtocol.CONTRACT_VERSION &&
            offlineTick.llmRouteStatus.contains("UNAVAILABLE") &&
            offlineTick.acceptedMemories.size == 1 &&
            offlineTick.avatarFrame.boneCount == 39 &&
            offlineTick.avatarFrame.facialChannelCount == 7 &&
            offlineTick.avatarFrame.facsActionUnitCount == 17 &&
            !offlineTick.avatarFrame.renderedVisualVerified

        // 2) Simulated LLM provider failure + unverified LLM memory proposal MUST NOT corrupt state or auto-promote
        val faultTick = QazPersonaBridgeProtocol.runDeterministicTick(
            personaId = QazPersonaId.VERA_BISHOP,
            sessionId = "rv2-p5-fault",
            eventId = "ev-fault-2",
            userInput = "Continue despite local LLM error",
            llmConnected = true,
            llmProposedReply = "Unverified model rewrite of Vera identity",
            llmProviderError = "LocalInferenceUnavailable: llama.cpp socket closed",
            ledger = ledger,
        )
        val llmFaultOk = faultTick.llmRouteStatus.contains("DEGRADED_LLM_FAULT") &&
            faultTick.structuredError != null &&
            faultTick.acceptedMemories.size == 1 &&
            faultTick.proposedMemories.size == 1

        // Explicit negative check on provenance gate
        val directLlmReject = ledger.evaluateAndAppend(
            targetPersona = QazPersonaId.VERA_BISHOP,
            candidate = QazPersonaMemoryRecord(
                recordId = "direct-llm-probe",
                personaId = QazPersonaId.VERA_BISHOP,
                scopeId = QazPersonaId.VERA_BISHOP.memoryScopeId,
                content = "Hallucinated fact",
                provenance = QazPersonaProvenance.LLM_PROPOSED_OUTPUT,
                verifiedByPersona = false,
                timestampEpochMs = 1_765_900_000_010L,
            ),
            explicitPersonaVerification = false,
        )
        val llmBlockOk = directLlmReject.status == QazMemoryPromotionStatus.REJECTED_UNVERIFIED_LLM_OUTPUT &&
            ledger.recordsFor(QazPersonaId.VERA_BISHOP).none { it.provenance == QazPersonaProvenance.LLM_PROPOSED_OUTPUT }

        // 3) Strict QAZ vs Vera Bishop memory scope isolation
        val qazRecord = QazPersonaMemoryRecord(
            recordId = "qaz-scope-1",
            personaId = QazPersonaId.QAZ,
            scopeId = QazPersonaId.QAZ.memoryScopeId,
            content = "QAZ teaching curriculum checkpoint",
            provenance = QazPersonaProvenance.USER_OBSERVATION,
            verifiedByPersona = false,
            timestampEpochMs = 1_765_900_000_020L,
        )
        val crossReject = ledger.evaluateAndAppend(QazPersonaId.VERA_BISHOP, qazRecord)
        val qazAccept = ledger.evaluateAndAppend(QazPersonaId.QAZ, qazRecord)
        val isolationOk = crossReject.status == QazMemoryPromotionStatus.REJECTED_SCOPE_MISMATCH &&
            qazAccept.status == QazMemoryPromotionStatus.ACCEPTED_VERIFIED &&
            ledger.recordsFor(QazPersonaId.QAZ).size == 1 &&
            ledger.recordsFor(QazPersonaId.VERA_BISHOP).size == 2 &&
            ledger.recordsFor(QazPersonaId.VERA_BISHOP).all { it.personaId == QazPersonaId.VERA_BISHOP }

        // 4) Crash recovery snapshot & restore
        val snapshot = ledger.snapshotAll()
        val restored = QazIsolatedPersonaMemoryLedger().apply { restoreFromSnapshot(snapshot) }
        val recoveryOk = restored.recordsFor(QazPersonaId.QAZ) == ledger.recordsFor(QazPersonaId.QAZ) &&
            restored.recordsFor(QazPersonaId.VERA_BISHOP) == ledger.recordsFor(QazPersonaId.VERA_BISHOP)

        // 5) Honest manifest-driven rehydration disclosure (0 external upstream hashed .py & 0 Godot assets)
        val rehydrationAudit = QazPersonaBridgeProtocol.auditWorkspaceRehydrationState()
        val rehydrationHonestOk = rehydrationAudit.manifestDrivenOnly &&
            !rehydrationAudit.sourceArchiveMutated &&
            !rehydrationAudit.godotAssetsPresent &&
            rehydrationAudit.canonicalSubpackages.size == 15

        val allOk = offlineOk && llmFaultOk && llmBlockOk && isolationOk && recoveryOk && rehydrationHonestOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazRv2Phase5VeraReport(
            status = if (allOk) {
                "PASS (RV2.05 VERA BISHOP BRIDGE v1.0.0, LLM SEPARATION & MANIFEST REHYDRATOR VERIFIED)"
            } else {
                "FAIL (RV2.05 VERA BRIDGE AUDIT FAILED)"
            },
            bridgeContractVersion = QazPersonaBridgeProtocol.CONTRACT_VERSION,
            offlineDeterministicTickPassed = offlineOk,
            llmFaultIsolationPassed = llmFaultOk,
            llmAutoPromotionBlockedPassed = llmBlockOk,
            dualPersonaIsolationPassed = isolationOk,
            crashRecoveryRestorePassed = recoveryOk,
            rehydrationAudit = rehydrationAudit,
            sampleEnvelope = offlineTick,
            allPassed = allOk,
            durationMicros = micros,
        )
    }

    fun formatRehydrationSummary(audit: QazVeraRehydrationAuditSummary): String = buildString {
        appendLine("=== VERA BISHOP MANIFEST REHYDRATION AUDIT (RV2.05) ===")
        appendLine("Tool       : scripts/rehydrate_vera_bishop.py (manifest-driven only, read-only source archive)")
        appendLine("Bridge Pkg : persona/vera_bishop/bridge_protocol.py (stdlib-only, contract v${QazPersonaBridgeProtocol.CONTRACT_VERSION})")
        appendLine("Subpackages: ${audit.canonicalSubpackages.size} canonical layers (${audit.canonicalSubpackages.take(6).joinToString(", ")}...)")
        appendLine("Assets     : rehydrated=${audit.rehydratedCount}/${audit.declaredModulesCount} | missingExternal=${audit.missingExternalAssetsCount} | godotAssets=${audit.godotAssetsPresent}")
        append("Disclosure : ${audit.honestDisclosure}")
    }

    fun formatCliReport(report: QazRv2Phase5VeraReport, includeRehydration: Boolean = false): String = buildString {
        appendLine("=== QAZ GEMSTONE REMASTER v2.0 — PHASE 5 VERA BISHOP & BRIDGE (RV2.05) ===")
        appendLine("Status   : ${report.status}")
        appendLine("Bridge   : contract v${report.bridgeContractVersion} | llmRoute=${report.sampleEnvelope.llmRouteStatus} | rig=${report.sampleEnvelope.avatarFrame.boneCount} bones / ${report.sampleEnvelope.avatarFrame.facsActionUnitCount} FACS AUs")
        appendLine(
            "Checks   : offlineTick=${report.offlineDeterministicTickPassed} | llmFaultSafe=${report.llmFaultIsolationPassed} | " +
                "llmAutoPromoteBlocked=${report.llmAutoPromotionBlockedPassed} | qazVeraIsolated=${report.dualPersonaIsolationPassed} | " +
                "crashRecovery=${report.crashRecoveryRestorePassed} (${report.durationMicros}us)"
        )
        if (includeRehydration) {
            appendLine()
            appendLine(formatRehydrationSummary(report.rehydrationAudit))
        }
        append("Docs     : $PHASE_5_DOC_PATH · Next -> RV2.06 (Local AI Backend Parity: llama.cpp, LiteRT, ONNX)")
    }.trimEnd()
}
