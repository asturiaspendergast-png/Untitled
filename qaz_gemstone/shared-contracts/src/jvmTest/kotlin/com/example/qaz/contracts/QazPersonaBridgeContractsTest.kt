package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazPersonaBridgeContractsTest {

    @Test
    fun llmProposedMemoryIsNeverAutoPromotedToVerifiedPersonaMemory() {
        val ledger = QazIsolatedPersonaMemoryLedger()
        val llmRec = QazPersonaMemoryRecord(
            recordId = "llm-1",
            personaId = QazPersonaId.VERA_BISHOP,
            scopeId = QazPersonaId.VERA_BISHOP.memoryScopeId,
            content = "Unverified model claim about identity",
            provenance = QazPersonaProvenance.LLM_PROPOSED_OUTPUT,
            verifiedByPersona = false,
            timestampEpochMs = 1000L,
        )
        val rejected = ledger.evaluateAndAppend(QazPersonaId.VERA_BISHOP, llmRec, explicitPersonaVerification = false)
        assertEquals(QazMemoryPromotionStatus.REJECTED_UNVERIFIED_LLM_OUTPUT, rejected.status)
        assertTrue(ledger.recordsFor(QazPersonaId.VERA_BISHOP).isEmpty())

        val accepted = ledger.evaluateAndAppend(QazPersonaId.VERA_BISHOP, llmRec, explicitPersonaVerification = true)
        assertEquals(QazMemoryPromotionStatus.ACCEPTED_VERIFIED, accepted.status)
        assertEquals(1, ledger.recordsFor(QazPersonaId.VERA_BISHOP).size)
    }

    @Test
    fun qazAndVeraMemoryScopesRemainStrictlyIsolatedAndRecoverable() {
        val ledger = QazIsolatedPersonaMemoryLedger()
        val qazObs = QazPersonaMemoryRecord(
            recordId = "qaz-1",
            personaId = QazPersonaId.QAZ,
            scopeId = QazPersonaId.QAZ.memoryScopeId,
            content = "QAZ lesson state",
            provenance = QazPersonaProvenance.USER_OBSERVATION,
            verifiedByPersona = false,
            timestampEpochMs = 1000L,
        )
        // Cross-scope write into Vera MUST be rejected
        val crossReject = ledger.evaluateAndAppend(QazPersonaId.VERA_BISHOP, qazObs)
        assertEquals(QazMemoryPromotionStatus.REJECTED_SCOPE_MISMATCH, crossReject.status)
        assertTrue(ledger.recordsFor(QazPersonaId.VERA_BISHOP).isEmpty())

        // Proper writes stay strictly partitioned
        assertEquals(QazMemoryPromotionStatus.ACCEPTED_VERIFIED, ledger.evaluateAndAppend(QazPersonaId.QAZ, qazObs).status)
        val tick = QazPersonaBridgeProtocol.runDeterministicTick(
            personaId = QazPersonaId.VERA_BISHOP,
            sessionId = "s1",
            eventId = "ev-1",
            userInput = "Check offline diagnostics",
            llmConnected = false,
            llmProposedReply = "Model guess",
            llmProviderError = "Simulated local LLM timeout",
            ledger = ledger,
        )
        assertEquals("1.0.0", tick.contractVersion)
        assertTrue(tick.llmRouteStatus.contains("DEGRADED_LLM_FAULT"))
        assertEquals(1, tick.proposedMemories.size)
        assertEquals(1, ledger.recordsFor(QazPersonaId.VERA_BISHOP).size)
        assertEquals(1, ledger.recordsFor(QazPersonaId.QAZ).size)

        // Crash recovery snapshot & restore
        val snapshot = ledger.snapshotAll()
        val recovered = QazIsolatedPersonaMemoryLedger().apply { restoreFromSnapshot(snapshot) }
        assertEquals(ledger.recordsFor(QazPersonaId.VERA_BISHOP), recovered.recordsFor(QazPersonaId.VERA_BISHOP))
        assertEquals(ledger.recordsFor(QazPersonaId.QAZ), recovered.recordsFor(QazPersonaId.QAZ))
    }

    @Test
    fun rehydrationAuditDisclosesMissingUpstreamAndGodotAssetsHonestly() {
        val summary = QazPersonaBridgeProtocol.auditWorkspaceRehydrationState()
        assertTrue(summary.manifestDrivenOnly)
        assertFalse(summary.sourceArchiveMutated)
        assertFalse(summary.godotAssetsPresent)
        assertEquals(0, summary.rehydratedCount)
        assertEquals(summary.declaredModulesCount, summary.missingExternalAssetsCount)
        assertTrue(summary.honestDisclosure.contains("0 Godot"))
    }
}
