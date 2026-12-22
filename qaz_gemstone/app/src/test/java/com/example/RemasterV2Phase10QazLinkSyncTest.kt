package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazLinkProtocolEngine
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase10QazLinkEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.platform.android.QazAndroidHostPlatformBundle
import com.example.qaz.ui.QazRemasterV2Phase10StudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Remaster v2.0 Phase 10 (`RV2.10`, P2) Robolectric Verification Suite:
 * QAZ Link LAN-Only QR Pairing, Constant-Time HMAC-SHA256 Mutual Auth,
 * Revocation/Expiry/Replay Guards, Secret-Excluding AES-256-GCM E2E Sync & Offline Authority.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemasterV2Phase10QazLinkSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phase10EngineVerifiesQrPairingHmacAesGcmTamperRejectionAndOfflineAuthority() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = QazRemasterV2Phase10QazLinkEngine.runPhase10Audit(context)

        assertTrue("Phase 10 QAZ Link audit must pass: ${report.status}", report.allPassed)
        assertTrue(report.hmacMutualAuthVerified)
        assertTrue(report.aesGcmRoundTripVerified)
        assertTrue(report.aesGcmTamperRejected)
        assertTrue(report.contractAudit.qrRoundTripVerified)
        assertTrue(report.contractAudit.lanOnlyGuardVerified)
        assertTrue(report.contractAudit.unauthenticatedBlockedVerified)
        assertTrue(report.contractAudit.expiredSessionBlockedVerified)
        assertTrue(report.contractAudit.revokedPeerBlockedVerified)
        assertTrue(report.contractAudit.replayNonceBlockedVerified)
        assertTrue(report.contractAudit.syncSecretExclusionVerified)
        assertTrue(report.contractAudit.offlineModeAuthoritativeVerified)

        val (ticket, uri) = QazRemasterV2Phase10QazLinkEngine.generateEphemeralLanQrTicket()
        val parsed = QazLinkProtocolEngine.parseQrPairingUri(uri, ticket.issuedAtEpochMs + 1_000L)
        assertNotNull(parsed)
        assertEquals(ticket.pairingId, parsed!!.pairingId)
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync(".env"))
        assertFalse(QazLinkProtocolEngine.isPathAllowedForDefaultSync("models/qwen.gguf"))
    }

    @Test
    fun phase10CliPythonBridgeAndroidBundleAndRoadmapReflectRv210Complete() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-rv2-phase10",
            parts = listOf("qaz-rv2-phase10", "full"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS (RV2.10 QAZ LINK QR PAIRING"))
        assertTrue(cli.output.contains("AES-256-GCM"))
        assertTrue(cli.output.contains("localAuthoritativeOffline=true"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase10_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals("RV2.10", pyMap!!["phase"])
        assertEquals(true, pyMap["hmac_auth_ok"])
        assertEquals(true, pyMap["aes_gcm_ok"])
        assertEquals(true, pyMap["tamper_rejected"])
        assertEquals(true, pyMap["unauth_blocked"])
        assertEquals(true, pyMap["revoked_blocked"])
        assertEquals(true, pyMap["offline_authoritative"])
        assertEquals(true, pyMap["all_passed"])

        val p10Phase = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.10" }
        assertTrue("RV2.10 must be marked completed on Remaster v2.0 roadmap", p10Phase.completed)

        val bundle = QazAndroidHostPlatformBundle(context)
        val cards = bundle.subsystemAdapter.inspectSubsystems()
        assertTrue(cards.any { it.subsystemId == "qaz_link_lan_sync" })
        assertTrue(cards.any { it.subsystemId == "release_hardening_signoff" })
    }

    @Test
    fun phase10StudioCardSupportsRevocationOfflineToggleQrAndCryptoAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazRemasterV2Phase10StudioCard()
                }
            }
        }
        composeRule.onNodeWithTag("rv2_phase10_qazlink_card").assertIsDisplayed()

        // Toggle Revoke Peer and verify immediate DENY posture
        composeRule.onNodeWithTag("rv2_phase10_revoke_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase10_posture_banner")
            .assertTextContains("REVOKED", substring = true)
            .assertTextContains("DENY", substring = true)

        // Toggle Offline-Only mode and verify LOCAL authoritative mode
        composeRule.onNodeWithTag("rv2_phase10_offline_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase10_posture_banner")
            .assertTextContains("LOCAL", substring = true)
            .assertTextContains("Offline-Only", substring = true)

        // Run interactive Phase 10 audits
        composeRule.onNodeWithTag("rv2_phase10_audit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase10_output_console").assertTextContains("PASS (RV2.10", substring = true)

        composeRule.onNodeWithTag("rv2_phase10_qr_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase10_output_console").assertTextContains("qazlink://pair?", substring = true)

        composeRule.onNodeWithTag("rv2_phase10_crypto_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase10_output_console").assertTextContains("AES-256-GCM", substring = true)

        composeRule.onNodeWithTag("rv2_phase10_sync_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase10_output_console").assertTextContains("localAuthoritativeOffline=true", substring = true)
    }
}
