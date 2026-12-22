package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QazLinkAndEncryptedSyncContractsTest {

    @Test
    fun phase10QazLinkAndSyncContractAuditPasses() {
        val audit = QazLinkProtocolEngine.runPhase10ContractAudit()
        assertTrue("Phase 10 QAZ Link audit must pass", audit.allPassed)
        assertTrue(audit.qrRoundTripVerified)
        assertTrue(audit.lanOnlyGuardVerified)
        assertTrue(audit.unauthenticatedBlockedVerified)
        assertTrue(audit.expiredSessionBlockedVerified)
        assertTrue(audit.revokedPeerBlockedVerified)
        assertTrue(audit.replayNonceBlockedVerified)
        assertTrue(audit.scopeAndToolApprovalEnforced)
        assertTrue(audit.syncSecretExclusionVerified)
        assertTrue(audit.conflictDetectionVerified)
        assertTrue(audit.offlineModeAuthoritativeVerified)
    }

    @Test
    fun qrPairingRejectsPublicWanEndpointsAndExpiredTickets() {
        val now = 1_760_000_000_000L
        val publicUri = "qazlink://pair?v=1.0.0&id=pair-wan-1&name=Remote&host=8.8.8.8&port=54321&fp=${"a".repeat(64)}&chal=${"b".repeat(32)}&iat=${now - 1000}&exp=${now + 60000}&lan=true"
        assertNull("Public WAN IP must be rejected under default LAN-only policy", QazLinkProtocolEngine.parseQrPairingUri(publicUri, now))

        val expiredUri = "qazlink://pair?v=1.0.0&id=pair-exp-1&name=Local&host=192.168.1.50&port=54321&fp=${"a".repeat(64)}&chal=${"b".repeat(32)}&iat=${now - 60000}&exp=${now - 1}&lan=true"
        assertNull("Expired QR ticket must be rejected", QazLinkProtocolEngine.parseQrPairingUri(expiredUri, now))

        val validUri = "qazlink://pair?v=1.0.0&id=pair-ok-1&name=Workstation&host=192.168.1.50&port=54321&fp=${"a".repeat(64)}&chal=${"b".repeat(32)}&iat=${now - 1000}&exp=${now + 60000}&lan=true"
        val parsed = QazLinkProtocolEngine.parseQrPairingUri(validUri, now)
        assertNotNull(parsed)
        assertEquals("192.168.1.50", parsed!!.hostEndpoint)
    }

    @Test
    fun defaultSyncPolicyBlocksSecretsSshKeysModelsAvatarsAndPathTraversal() {
        assertTrue(QazLinkProtocolEngine.isPathAllowedForDefaultSync("src/app.py"))
        assertTrue(QazLinkProtocolEngine.isPathAllowedForDefaultSync("qaz-project.json"))
        assertTrue(QazLinkProtocolEngine.isPathAllowedForDefaultSync("notebooks/analysis.ipynb"))

        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync(".env"))
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync("keys/id_ed25519"))
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync("secrets/api.key"))
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync(".venv/lib/python3.12/site.py"))
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync("models/llama3.gguf"))
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync("assets/vera.glb"))
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync("../../etc/passwd"))
    }
}
