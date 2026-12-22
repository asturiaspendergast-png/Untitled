package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazContractSerializationSuite
import com.example.qaz.contracts.QazContractVersionPolicy
import com.example.qaz.contracts.QazVersionedContractEnvelope
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazDesktopPackagingSpecGenerator
import com.example.qaz.engines.QazDesktopTargetPlatform
import com.example.qaz.engines.QazPerformanceBenchmarkHarness
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPreEvolutionEvidencePackEngine
import com.example.qaz.engines.QazPwaSignedPairingProtocolEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEra5CrossPlatformAndEvolutionCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Era V (Qphase 45–49) Verification Suite — Completes 50/50 Qphase Masterplan:
 * - Qphase 45: Platform-Neutral Contract Serialization & Forward-Compatibility Suite
 * - Qphase 46: Windows 11 & Linux Reproducible Packaging & PTY Spec Generator
 * - Qphase 47: Browser PWA Signed Local-Pairing Protocol (HMAC-SHA256, Loopback, Replay Guard)
 * - Qphase 48: Automated Performance Regression Benchmark Harness
 * - Qphase 49: Pre-Evolution Codebase Hygiene & SHA-256 Checksummed Release Evidence Pack
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase45To49Era5CrossPlatformAndReleaseTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        IsolationTier.entries.forEach { QazTerminalHome.tierDir(context, it).mkdirs() }
        QazPwaSignedPairingProtocolEngine.revokeSession()
    }

    private fun evalTerminal(cmd: String) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = cmd,
        activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        engineLabel = "QAZ-Test",
        x11State = X11ServerState(),
        bridgeStatus = BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "QAZ Rootless SH",
            detail = "Rootless app-UID sandbox",
        ),
        allApps = emptyList(),
        plugins = emptyList(),
        volumeMounts = emptyList(),
    )

    @Test
    fun qphase45ContractsSerializeForwardCompatiblyWithZeroAndroidImports() {
        assertNotNull(QazCommandRegistry.find("qaz-contracts"))
        val suite = QazContractSerializationSuite.runSelfCompatibilitySuite()
        assertTrue(suite.passed)
        assertEquals(3, suite.checkedVectors)

        val env = QazVersionedContractEnvelope(
            schemaVersion = 1,
            contractApiVersion = QazContractVersionPolicy.CONTRACT_API_VERSION,
            contractType = "era5_test",
            applicationId = "com.aistudio.qazgemstone.kxmpzq",
            displayBetaVersion = "Beta_Version 1.0",
            releaseOrdinal = 100,
            monotonicPackageCode = 24,
            payload = mapOf("k" to "v"),
        )
        val decoded = QazContractSerializationSuite.deserialize(QazContractSerializationSuite.serialize(env)).getOrThrow()
        assertEquals(env, decoded)

        val cli = evalTerminal("qaz-contracts verify")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("ALL PASSED"))
    }

    @Test
    fun qphase46DesktopPackagingGeneratorExportsChecksummedWin11AndLinuxSpecs() {
        assertNotNull(QazCommandRegistry.find("qaz-pkg-spec"))

        val winSpec = QazDesktopPackagingSpecGenerator.generateSpec(QazDesktopTargetPlatform.WINDOWS_11)
        assertTrue(winSpec.ptyAdapterContract.contains("ConPTY"))
        assertEquals(64, winSpec.manifestSha256.length)

        val linSpec = QazDesktopPackagingSpecGenerator.generateSpec(QazDesktopTargetPlatform.LINUX_DEBIAN)
        assertTrue(linSpec.ptyAdapterContract.contains("POSIX PTY"))

        val files = QazDesktopPackagingSpecGenerator.exportAllSpecs(context)
        assertEquals(3, files.size)
        assertTrue(files.all { it.isFile && it.length() > 40 })

        val cli = evalTerminal("qaz-pkg-spec export")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("DEBIAN_control.txt"))
    }

    @Test
    fun qphase47PwaSignedPairingEnforcesOptInLoopbackOriginHmacAndReplayProtection() {
        assertNotNull(QazCommandRegistry.find("qaz-pwa-pair"))

        // Default disabled -> rejected
        val preReq = QazPwaSignedPairingProtocolEngine.signLocalRequest("http://127.0.0.1:4173", "/mirror/status", secretHex = "temp")
        assertFalse(QazPwaSignedPairingProtocolEngine.verifyAndServeMirror(preReq).accepted)

        // Start opt-in session -> valid loopback request accepted once
        QazPwaSignedPairingProtocolEngine.startOptInSession()
        val okReq = QazPwaSignedPairingProtocolEngine.signLocalRequest("http://127.0.0.1:4173", "/mirror/status")
        val first = QazPwaSignedPairingProtocolEngine.verifyAndServeMirror(okReq)
        assertTrue(first.accepted)
        assertEquals("true", first.mirrorSnapshot["readOnly"])

        // Exact replay of same nonce MUST be blocked
        val replay = QazPwaSignedPairingProtocolEngine.verifyAndServeMirror(okReq)
        assertFalse(replay.accepted)
        assertTrue(replay.reason.contains("Replay"))

        // Non-loopback remote origin MUST be blocked
        val remoteReq = QazPwaSignedPairingProtocolEngine.signLocalRequest("https://evil.example.com", "/mirror/status")
        val remoteCheck = QazPwaSignedPairingProtocolEngine.verifyAndServeMirror(remoteReq)
        assertFalse(remoteCheck.accepted)
        assertTrue(remoteCheck.reason.contains("loopback"))

        // Mutated signature MUST be blocked
        val badSigReq = QazPwaSignedPairingProtocolEngine.signLocalRequest("http://localhost:8080", "/mirror/status")
            .copy(signatureHex = "0".repeat(64))
        assertFalse(QazPwaSignedPairingProtocolEngine.verifyAndServeMirror(badSigReq).accepted)

        val cli = evalTerminal("qaz-pwa-pair selftest")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("FreshAccepted=true, ReplayBlocked=true"))
    }

    @Test
    fun qphase48And49BenchmarksAndPreEvolutionEvidencePackVerify50Of50Closure() {
        assertNotNull(QazCommandRegistry.find("qaz-bench"))
        assertNotNull(QazCommandRegistry.find("qaz-evidence"))

        val bench = QazPerformanceBenchmarkHarness.runBenchmarks(context)
        assertEquals(4, bench.metrics.size)
        assertNotNull(bench.exportedReportFile)
        assertTrue(bench.exportedReportFile!!.isFile)
        assertTrue(QazPerformanceBenchmarkHarness.baselineHistoryCount(context) >= 1)

        // Full 50/50 Masterplan closure check!
        assertEquals(50, QazPhaseMasterplanCatalog.completedQphaseCount())

        val pack = QazPreEvolutionEvidencePackEngine.generateEvidencePack(context)
        assertEquals(50, pack.completedQphaseCount)
        assertEquals(50, pack.totalQphaseCount)
        assertEquals(64, pack.evidenceSha256.length)
        assertTrue(pack.readyForQEvolution00Remaster)
        assertTrue(pack.jsonFile.isFile)
        assertTrue(pack.markdownFile.isFile)

        val cli = evalTerminal("qaz-evidence")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("50/50 Qphases"))
        assertTrue(cli.output.contains("QE.00 Ready=true"))
    }

    @Test
    fun era5CrossPlatformAndEvolutionCardRendersAllFiveTabsInteractively() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazEra5CrossPlatformAndEvolutionCard()
            }
        }

        composeTestRule.onNodeWithTag("era5_crossplatform_evolution_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era5_contracts_run_btn").performClick()
        composeTestRule.onNodeWithTag("era5_contracts_result_text").assertIsDisplayed()

        composeTestRule.onNodeWithTag("era5_tab_1").performClick()
        composeTestRule.onNodeWithTag("era5_pkg_export_btn").performClick()
        composeTestRule.onNodeWithTag("era5_pkg_export_text").assertIsDisplayed()

        composeTestRule.onNodeWithTag("era5_tab_2").performClick()
        composeTestRule.onNodeWithTag("era5_pwa_selftest_btn").performClick()
        composeTestRule.onNodeWithTag("era5_pwa_status_text").assertIsDisplayed()

        composeTestRule.onNodeWithTag("era5_tab_3").performClick()
        composeTestRule.onNodeWithTag("era5_bench_run_btn").performClick()
        composeTestRule.onNodeWithTag("era5_bench_result_text").assertIsDisplayed()

        composeTestRule.onNodeWithTag("era5_tab_4").performClick()
        composeTestRule.onNodeWithTag("era5_evidence_generate_btn").performClick()
        composeTestRule.onNodeWithTag("era5_evidence_result_text").assertIsDisplayed()
    }
}
