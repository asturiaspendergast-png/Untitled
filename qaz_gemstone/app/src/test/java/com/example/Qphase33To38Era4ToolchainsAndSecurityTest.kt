package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazBackupDiffAndKeyWizardEngine
import com.example.qaz.engines.QazCppProjectAndHeaderEngine
import com.example.qaz.engines.QazCppProjectTemplate
import com.example.qaz.engines.QazGovernorProfile
import com.example.qaz.engines.QazHardwareCapabilityProfileExporter
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazSecDevHashChainEngine
import com.example.qaz.engines.QazThermalAndFrameGovernor
import com.example.qaz.engines.QazX11PlotAndHexEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEra4ToolchainsAndSecurityCard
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
import java.io.File

/**
 * Era IV Part 1 (Qphase 33–38) Verification Suite:
 * - Qphase 33: X11 Vector Applet Expansion (xplot Data Grapher & xhex Binary Inspector)
 * - Qphase 34: C++20 Sandbox Multi-File Project Templates & Header Analyzer
 * - Qphase 35: SecDev Offline File Integrity Monitor & Tamper-Evident SHA-256 Hash Chain Ledger
 * - Qphase 36: Incremental Encrypted .qazbk1 Backup Diff & Key-Check Wizard
 * - Qphase 37: Real-Time Thermal, Battery & Frame-Jank Budget Governor
 * - Qphase 38: Hardware, ABI & Sensor Capability Profile Exporter (Honest Rootless Reporting)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase33To38Era4ToolchainsAndSecurityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).mkdirs()
        QazSecDevHashChainEngine.clearChainForTest(context)
        QazThermalAndFrameGovernor.reset()
        QazBackupDiffAndKeyWizardEngine.backupsDir(context).listFiles()?.forEach { it.delete() }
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
    fun qphase33XplotAndXhexParseSeriesDetectMagicAndRunViaCli() {
        assertNotNull(QazCommandRegistry.find("qaz-xplot"))
        assertNotNull(QazCommandRegistry.find("qaz-xhex"))

        val series = QazX11PlotAndHexEngine.parsePlotSeries("t1,10\nt2,25\nt3,15\nt4,40", "Lab")
        assertEquals(4, series.values.size)
        assertEquals(10.0, series.minValue, 0.001)
        assertEquals(40.0, series.maxValue, 0.001)
        assertEquals(4, QazX11PlotAndHexEngine.renderAsciiSparkline(series).length)

        val ggufMagic = QazX11PlotAndHexEngine.inspectBytes("m.gguf", "GGUF\u0003\u0000\u0000\u0000".toByteArray())
        assertEquals("GGUF Model Binary", ggufMagic.detectedMagic)
        val pngMagic = QazX11PlotAndHexEngine.detectMagicSignature(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        assertEquals("PNG Image", pngMagic)

        val plotCli = evalTerminal("qaz-xplot 5,15,25,10,30")
        assertTrue(plotCli.handled)
        assertTrue(plotCli.output.contains("xplot VECTOR DATA GRAPHER"))

        val hexCli = evalTerminal("qaz-xhex")
        assertTrue(hexCli.handled)
        assertTrue(hexCli.output.contains("GGUF Model Binary"))
    }

    @Test
    fun qphase34Cpp20ProjectScaffoldResolvesHeadersAndDetectsCyclesAndUb() {
        assertNotNull(QazCommandRegistry.find("qaz-cpp-proj"))

        val root = QazCppProjectAndHeaderEngine.scaffoldProject(context, "vec_clean", QazCppProjectTemplate.MATH_VECTOR)
        val cleanReport = QazCppProjectAndHeaderEngine.analyzeProject(root)
        assertTrue(cleanReport.cleanBuildReady)
        assertTrue(cleanReport.resolvedIncludes.any { it.contains("vec3.hpp") })
        assertTrue(cleanReport.missingIncludes.isEmpty())
        assertFalse(cleanReport.cycleDetected)

        // Inject cycle + unsafe C call + system() call to verify analyzer catches all three
        val incDir = File(root, "include")
        File(incDir, "a.hpp").writeText("#include \"b.hpp\"\n")
        File(incDir, "b.hpp").writeText("#include \"a.hpp\"\n")
        File(root, "src/bad.cpp").writeText(
            """
            #include "missing_hdr.hpp"
            void f(char* d, const char* s) { strcpy(d, s); system("ls"); }
            """.trimIndent()
        )
        val badReport = QazCppProjectAndHeaderEngine.analyzeProject(root)
        assertFalse(badReport.cleanBuildReady)
        assertTrue(badReport.cycleDetected)
        assertTrue(badReport.missingIncludes.any { it.contains("missing_hdr.hpp") })
        assertTrue(badReport.safetyFindings.any { it.ruleId == "QAZ-CPP-UB01" })
        assertTrue(badReport.safetyFindings.any { it.ruleId == "QAZ-CPP-SEC01" })

        val cli = evalTerminal("qaz-cpp-proj scaffold ring_cli ring_buffer")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("Ready=true"))
    }

    @Test
    fun qphase35SecDevFimHashChainDetectsFileDriftAndLedgerTampering() {
        assertNotNull(QazCommandRegistry.find("qaz-fim"))

        val l3 = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val watched = File(l3, "fim_watch_target.txt")
        watched.writeText("baseline-content-v1")

        val b0 = QazSecDevHashChainEngine.sealDirectorySnapshot(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertEquals(0, b0.blockIndex)

        val cleanVerify = QazSecDevHashChainEngine.verifyAgainstLatestBlock(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertTrue(cleanVerify.chainIntact)
        assertFalse(cleanVerify.hasDrift)

        // Modify file -> drift detected
        watched.writeText("mutated-content-v2")
        val driftVerify = QazSecDevHashChainEngine.verifyAgainstLatestBlock(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertTrue(driftVerify.chainIntact)
        assertTrue(driftVerify.hasDrift)
        assertTrue(driftVerify.modifiedFiles.contains("fim_watch_target.txt"))

        // Tamper with persisted chain JSON -> broken block hash detected
        val store = QazSecDevHashChainEngine.storeFile(context)
        store.writeText(store.readText().replace(b0.blockHash, "deadbeef".repeat(8)))
        val tamperVerify = QazSecDevHashChainEngine.verifyAgainstLatestBlock(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertFalse(tamperVerify.chainIntact)
        assertTrue(tamperVerify.diagnostics.any { it.contains("Tampered block hash") })

        QazSecDevHashChainEngine.clearChainForTest(context)
        val cliSeal = evalTerminal("qaz-fim seal")
        assertTrue(cliSeal.handled)
        assertTrue(cliSeal.output.contains("Sealed FIM hash chain block #0"))
    }

    @Test
    fun qphase36BackupDiffWizardValidatesAesGcmPassphraseAndPreviewsNonDestructiveDiff() {
        assertNotNull(QazCommandRegistry.find("qaz-bkdiff"))

        val l3 = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val doc = File(l3, "bk_note.md")
        doc.writeText("original-version")

        val created = QazBackupDiffAndKeyWizardEngine.createEncryptedBackup(
            context = context,
            passphrase = "qaz-secret-pass",
            backupName = "unit_snap",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        ).getOrThrow()
        assertTrue(created.backupFile.isFile)
        assertTrue(created.backupFile.name.endsWith(".qazbk1"))

        // Wrong passphrase must fail GCM auth tag cleanly and leave live file untouched
        val wrongCheck = QazBackupDiffAndKeyWizardEngine.verifyPassphraseAndPreviewDiff(
            context = context,
            backupFile = created.backupFile,
            passphrase = "wrong-passphrase",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        ).getOrThrow()
        assertFalse(wrongCheck.keyVerified)
        assertEquals("original-version", doc.readText())

        // Mutate live file and verify correct passphrase detects diff without mutating live file
        doc.writeText("edited-live-version")
        val okCheck = QazBackupDiffAndKeyWizardEngine.verifyPassphraseAndPreviewDiff(
            context = context,
            backupFile = created.backupFile,
            passphrase = "qaz-secret-pass",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        ).getOrThrow()
        assertTrue(okCheck.keyVerified)
        assertTrue(okCheck.modifiedVsLive.contains("bk_note.md"))
        assertEquals("edited-live-version", doc.readText())

        val cli = evalTerminal("qaz-bkdiff verify unit_snap.qazbk1 qaz-secret-pass")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("KeyVerified=true"))
    }

    @Test
    fun qphase37And38ThermalGovernorAndHonestRootlessHardwareExporterWorkEndToEnd() {
        assertNotNull(QazCommandRegistry.find("qaz-governor"))
        assertNotNull(QazCommandRegistry.find("qaz-hwprofile"))

        val optimal = QazThermalAndFrameGovernor.evaluateAndApply(92, false, 0, 10.0)
        assertEquals(QazGovernorProfile.OPTIMAL, optimal.profile)
        assertEquals(20, optimal.glassBlurRadiusDp)
        assertEquals(4, optimal.aiInferenceThreads)

        val rescue = QazThermalAndFrameGovernor.evaluateAndApply(8, false, 4, 48.0)
        assertEquals(QazGovernorProfile.CRITICAL_RESCUE, rescue.profile)
        assertEquals(0, rescue.glassBlurRadiusDp)
        assertEquals(0, rescue.visualizerFpsCap)
        assertEquals(1, rescue.aiInferenceThreads)
        assertTrue(rescue.reducedMotionEnforced)

        val govCli = evalTerminal("qaz-governor rescue")
        assertTrue(govCli.handled)
        assertTrue(govCli.output.contains("Critical Rescue"))

        val exported = QazHardwareCapabilityProfileExporter.exportProfile(context)
        assertTrue(exported.jsonFile.isFile)
        assertTrue(exported.markdownFile.isFile)
        assertEquals(
            QazHardwareCapabilityProfileExporter.ROOTLESS_UNAVAILABLE_LABEL,
            exported.profile.rootRestrictedTelemetry["gpuJunctionTempC"],
        )
        assertTrue(exported.markdownFile.readText().contains(QazHardwareCapabilityProfileExporter.ROOTLESS_UNAVAILABLE_LABEL))

        val hwCli = evalTerminal("qaz-hwprofile export")
        assertTrue(hwCli.handled)
        assertTrue(hwCli.output.contains("hardware_profile.json"))

        // Masterplan progress check: 32 (Era I-III) + 6 (Era IV Part 1) + 1 (Step 50) = 39
        assertTrue(QazPhaseMasterplanCatalog.completedQphaseCount() >= 39)
    }

    @Test
    fun era4ToolchainsAndSecurityCardRendersAllSixTabsInteractively() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazEra4ToolchainsAndSecurityCard()
            }
        }

        composeTestRule.onNodeWithTag("era4_toolchains_security_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era4_xplot_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era4_xhex_mode_btn").performClick()
        composeTestRule.onNodeWithTag("era4_xhex_preview").assertIsDisplayed()

        // Tab 1: C++20
        composeTestRule.onNodeWithTag("era4_tab_1").performClick()
        composeTestRule.onNodeWithTag("era4_cpp_scaffold_btn").performClick()
        composeTestRule.onNodeWithTag("era4_cpp_report_text").assertIsDisplayed()

        // Tab 2: FIM Hash Chain
        composeTestRule.onNodeWithTag("era4_tab_2").performClick()
        composeTestRule.onNodeWithTag("era4_fim_seal_btn").performClick()
        composeTestRule.onNodeWithTag("era4_fim_report_text").assertIsDisplayed()

        // Tab 3: .qazbk1 Diff Wizard
        composeTestRule.onNodeWithTag("era4_tab_3").performClick()
        composeTestRule.onNodeWithTag("era4_bkdiff_passphrase_input").performTextInput("testpass42")
        composeTestRule.onNodeWithTag("era4_bkdiff_create_btn").performClick()
        composeTestRule.onNodeWithTag("era4_bkdiff_verify_btn").performClick()
        composeTestRule.onNodeWithTag("era4_bkdiff_status_text").assertIsDisplayed()

        // Tab 4: Thermal Governor
        composeTestRule.onNodeWithTag("era4_tab_4").performClick()
        composeTestRule.onNodeWithTag("era4_gov_rescue_btn").performClick()
        composeTestRule.onNodeWithTag("era4_gov_state_text").assertIsDisplayed()

        // Tab 5: Hardware Profile
        composeTestRule.onNodeWithTag("era4_tab_5").performClick()
        composeTestRule.onNodeWithTag("era4_hwprofile_export_btn").performClick()
        composeTestRule.onNodeWithTag("era4_hwprofile_result_text").assertIsDisplayed()
    }
}
