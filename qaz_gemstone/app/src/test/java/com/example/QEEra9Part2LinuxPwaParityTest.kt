package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.engines.QazCrossPlatformParityMatrixEngine
import com.example.qaz.engines.QazLinuxPosixPtyAdapterEngine
import com.example.qaz.engines.QazLinuxXdgPackagingEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQeCapabilitySupport
import com.example.qaz.engines.QazQeTargetPlatform
import com.example.qaz.engines.QazSignedLocalConnectorEngine
import com.example.qaz.engines.QazWebPwaCompanionWorkspaceEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionRemasterHubCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra9Part2LinuxPwaParityTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0851To0860_linuxPosixPty_stripsLdPreloadAndEnforcesShellAllowlist() {
        val report = QazLinuxPosixPtyAdapterEngine.runLinuxPosixPtyAudit()
        assertTrue(report.allPassed)
        assertTrue(report.shellAllowlistVerified)
        assertTrue(report.ldPreloadStrippedVerified)
        assertTrue(report.winsizeClampedVerified)
        assertTrue(report.signalPolicyVerified)
    }

    @Test
    fun qe0861To0870_linuxXdgPackaging_resolvesXdgBlocksTraversalAndBuildsDebRpmSpecs() {
        val report = QazLinuxXdgPackagingEngine.runLinuxPkgAudit()
        assertTrue(report.allPassed)
        assertTrue(report.xdgResolutionVerified)
        assertTrue(report.poisonedXdgRejected)
        assertTrue(report.desktopEntryVerified)
        assertTrue(report.debAndRpmSpecsVerified)
    }

    @Test
    fun qe0871To0880_webPwaCompanion_enforcesReadOnly50MbQuotaAndStrictCsp() {
        val report = QazWebPwaCompanionWorkspaceEngine.runWebPwaAudit()
        assertTrue(report.allPassed)
        assertTrue(report.readOnlyEnforcedVerified)
        assertTrue(report.quotaCapEnforcedVerified)
        assertTrue(report.pruneWatermarkTriggered)
        assertTrue(report.manifestAndCspVerified)
    }

    @Test
    fun qe0881To0890_signedLocalConnector_enforcesLoopbackOriginHmacExpiryAndReplayBlock() {
        val report = QazSignedLocalConnectorEngine.runLocalConnectorAudit()
        assertTrue(report.allPassed)
        assertTrue(report.loopbackOriginOnlyVerified)
        assertTrue(report.validSignatureAccepted)
        assertTrue(report.replayNonceBlocked)
        assertTrue(report.expiredTokenBlocked)
        assertTrue(report.tamperedOriginBlocked)
        assertFalse(QazSignedLocalConnectorEngine.isAllowedLoopbackOrigin("https://evil.example.com"))
    }

    @Test
    fun qe0891To0900_crossPlatformParityMatrix_honestlyNegotiatesCapabilitiesAcross4Platforms() {
        val report = QazCrossPlatformParityMatrixEngine.runParityMatrixAudit()
        assertTrue(report.allPassed)
        assertEquals(4, report.platformCount)
        assertTrue(report.capabilityCount >= 5)
        assertTrue(report.pwaHonestRestrictionsVerified)
        assertTrue(report.unknownCapabilityFailClosed)
        assertTrue(report.matrixCompleteVerified)
        assertEquals(
            QazQeCapabilitySupport.UNSUPPORTED,
            QazCrossPlatformParityMatrixEngine.negotiate(QazQeTargetPlatform.WEB_PWA, "offline_gguf_ai"),
        )
    }

    @Test
    fun qe0851To0900_cliPythonBridgeAndMasterplan_passEra9CompleteAuditAt900Steps() {
        listOf(
            "qaz-qe-linuxpty",
            "qaz-qe-linuxpkg",
            "qaz-qe-webpwa",
            "qaz-qe-localconn",
            "qaz-qe-parity",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE9-P2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-linuxpty audit").output.contains("PASS (LINUX POSIX PTY & ENV SANITIZER VERIFIED)"))
        assertTrue(eval("qaz-qe-linuxpkg audit").output.contains("PASS (LINUX XDG, .DESKTOP & DEB/RPM SPECS VERIFIED)"))
        assertTrue(eval("qaz-qe-webpwa audit").output.contains("PASS (PWA READ-ONLY MIRROR, 50MB QUOTA & CSP VERIFIED)"))
        assertTrue(eval("qaz-qe-localconn audit").output.contains("PASS (SIGNED LOCAL CONNECTOR, ORIGIN & REPLAY DEFENSE VERIFIED)"))
        assertTrue(eval("qaz-qe-parity audit").output.contains("PASS (HONEST CROSS-PLATFORM PARITY MATRIX VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era9_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0801–QE.0900", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 900L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["linux_pty_ok"])
        assertEquals(true, pyAudit["linux_pkg_ok"])
        assertEquals(true, pyAudit["web_pwa_ok"])
        assertEquals(true, pyAudit["local_connector_ok"])
        assertEquals(true, pyAudit["parity_matrix_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 900)
        assertTrue(QazPhaseMasterplanCatalog.formatQEvolutionReport().contains("COMPLETE: QE.0001"))
    }

    @Test
    fun qe0851To0900_era9HubTabAndPart2Actions_renderAndExecuteAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionRemasterHubCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe00_studio_tab_qe_era9").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_crossplat_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era9_subpart_part2").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_linuxpty_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_linuxpkg_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_webpwa_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_localconn_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_parity_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era9_output_console").performScrollTo().assertIsDisplayed()
    }
}
