package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BetaVersionAuditLogger
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazPythonModuleCategory
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazPythonAndPhaseStudioPanel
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase00To05VersionResetAndPythonModulesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun evalTerminal(command: String) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = command,
        activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
        engineLabel = "QAZ Rootless SH Bridge",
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
    fun qphase00VersionResetAndHardenedTruthCheckPass() {
        assertEquals(31, BuildConfig.VERSION_CODE)
        assertEquals("31.0", BuildConfig.VERSION_NAME)
        assertEquals("Beta_Version 1.0", BuildConfig.CANONICAL_VERSION_NAME)
        assertEquals(100, BuildConfig.BETA_RELEASE_ORDINAL)

        val check = BetaVersionAuditLogger.verifyVersionTruthIntegrity()
        assertTrue("Version truth check must pass: ${check.summary}", check.passed)
        assertEquals(31, check.versionCode)
        assertEquals("31.0", check.versionName)
        assertEquals("Beta_Version 1.0", check.canonicalBetaLabel)

        // Monotonic floor strictly advances beyond current versionCode
        assertEquals(32, BetaVersionAuditLogger.nextMonotonicVersionCode(31))
        assertEquals(33, BetaVersionAuditLogger.nextMonotonicVersionCode(32))
    }

    @Test
    fun qphase01And02Bundled18QazPythonModulesVerifyIntegrityAndExecuteInSandbox() {
        val manifest = QazPythonModuleCatalog.loadManifest(context)
        assertEquals(18, manifest.size)
        assertEquals(12, manifest.count { it.category == QazPythonModuleCategory.STDLIB_QAZ })
        assertEquals(6, manifest.count { it.category == QazPythonModuleCategory.APP_BRIDGE })

        // Verify every bundled .py file matches its SHA-256 digest in MANIFEST.json
        val integrity = QazPythonModuleCatalog.verifyBundledModulesIntegrity(context)
        assertTrue("Expected all 18 bundled .py files verified: ${integrity.failures}", integrity.allVerified)
        assertEquals(18, integrity.verifiedCount)

        // Verify live 11-check self-test passes 100%
        val selfTest = QazPythonModuleCatalog.runAllModuleSelfTests(context)
        assertTrue("Expected all QAZ Python self-tests passing:\n${selfTest.lines.joinToString("\n")}", selfTest.allPassed)
        assertEquals(selfTest.totalChecks, selfTest.passedChecks)

        // Execute multi-module Python script via PythonContainerEngine inside Tier 4
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val script = """
            import qaz_math
            import qaz_hashlib
            import qaz_pathlib
            import qaz_phase
            import qaz_atlas
            print("GCD=" + str(qaz_math.gcd(84, 36)))
            print("SAFE=" + str(qaz_pathlib.is_safe("../escape.txt")))
            print("JOIN=" + str(qaz_pathlib.safe_join("notebooks", "demo.py")))
            print("HASHLEN=" + str(len(qaz_hashlib.sha256("QAZ"))))
            print("PHASE=" + str(qaz_phase.summary()))
            print("ATLAS=" + str(qaz_atlas.status()))
        """.trimIndent()
        val result = PythonContainerEngine.execute(script, tier4)
        assertEquals(null, result.error)
        assertTrue(result.stdout.contains("GCD=12"))
        assertTrue(result.stdout.contains("SAFE=False"))
        assertTrue(result.stdout.contains("JOIN=notebooks/demo.py"))
        assertTrue(result.stdout.contains("HASHLEN=64"))
        assertTrue(result.stdout.contains("1000"))
        assertTrue(result.stdout.contains("190"))

        // Traversal attempt fails closed
        val traversalResult = PythonContainerEngine.executeRepl("qaz_pathlib.safe_join('..', 'passwd')", tier4)
        assertNotNull("Expected traversal error", traversalResult.error)
    }

    @Test
    fun qphase04TerminalCommandsWiredForQazPyQazPhaseAndQazEvolution() {
        // Verify command registry entries and aliases
        assertNotNull(QazCommandRegistry.find("qaz-py"))
        assertNotNull(QazCommandRegistry.find("pymod"))
        assertNotNull(QazCommandRegistry.find("qaz-phase"))
        assertNotNull(QazCommandRegistry.find("qphase"))
        assertNotNull(QazCommandRegistry.find("qaz-evolution"))
        assertNotNull(QazCommandRegistry.find("qevolution"))

        // qaz-py ls / inspect / run / eval / test
        val lsOut = evalTerminal("qaz-py ls")
        assertTrue(lsOut.handled)
        assertTrue(lsOut.output.contains("18 bundled"))
        assertTrue(lsOut.output.contains("qaz_sys"))
        assertTrue(lsOut.output.contains("qaz_atlas"))

        val inspectOut = evalTerminal("pymod inspect qaz_math")
        assertTrue(inspectOut.handled)
        assertTrue(inspectOut.output.contains("QAZ PYTHON MODULE: qaz_math"))
        assertTrue(inspectOut.output.contains("def gcd"))

        val runOut = evalTerminal("qaz-py run qaz_math.gcd 84 36")
        assertTrue(runOut.handled)
        assertTrue(runOut.output.contains("12"))

        val evalOut = evalTerminal("qaz-py eval qaz_base64.encode('QAZ')")
        assertTrue(evalOut.handled)
        assertTrue(evalOut.output.contains("UUFa"))

        val testOut = evalTerminal("qaz-py test")
        assertTrue(testOut.handled)
        assertTrue(testOut.output.contains("11/11 PASSED"))

        // qaz-phase & qaz-evolution
        val phaseOut = evalTerminal("qaz-phase status")
        assertTrue(phaseOut.handled)
        assertTrue(phaseOut.output.contains("Qphase 00"))
        assertTrue(phaseOut.output.contains("Beta_Version 1.0"))

        val phaseListOut = evalTerminal("qphase list")
        assertTrue(phaseListOut.handled)
        assertTrue(phaseListOut.output.contains("Qphase 50"))

        val evoRemasterOut = evalTerminal("qaz-evolution remaster")
        assertTrue(evoRemasterOut.handled)
        assertTrue(evoRemasterOut.output.contains("QE.00"))
        assertTrue(evoRemasterOut.output.contains("Remaster"))

        val evoEraOut = evalTerminal("qevolution era 2")
        assertTrue(evoEraOut.handled)
        assertTrue(evoEraOut.output.contains("QE.0101"))
        assertTrue(evoEraOut.output.contains("QE.0200"))
    }

    @Test
    fun qphaseMasterplanAnd1000StepQEvolutionDocumentsAreCompleteAndWellFormed() {
        assertEquals(50, QazPhaseMasterplanCatalog.QPHASE_01_TO_50.size)
        assertEquals(1000, QazPhaseMasterplanCatalog.TOTAL_EVOLUTION_STEPS)
        assertEquals(10, QazPhaseMasterplanCatalog.Q_EVOLUTION_ERAS.size)

        val rootDir = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "docs/q_phase/QPHASE_MASTERPLAN_CHECKLIST.md").isFile }
        assertNotNull("Workspace root with docs/q_phase should be resolvable", rootDir)

        val qphaseDoc = File(rootDir!!, "docs/q_phase/QPHASE_MASTERPLAN_CHECKLIST.md").readText()
        assertTrue(qphaseDoc.contains("Qphase 00"))
        for (i in 1..50) {
            val tag = "Qphase ${i.toString().padStart(2, '0')}"
            assertTrue("Missing $tag in QPHASE_MASTERPLAN_CHECKLIST.md", qphaseDoc.contains(tag))
        }

        val evoDoc = File(rootDir, "docs/q_phase/Q_EVOLUTION_1000_MASTERPLAN.md").readText()
        assertTrue("Missing Q Evolution 00 Remaster Gate", evoDoc.contains("Q Evolution 00"))
        val stepMatches = Regex("""- \[[ xX]] \*\*QE\.(\d{4})\*\*""").findAll(evoDoc).map { it.groupValues[1].toInt() }.toList()
        assertEquals("Expected exactly 1,000 numbered evolutionary steps (QE.0001..QE.1000)", 1000, stepMatches.size)
        assertEquals(1, stepMatches.first())
        assertEquals(1000, stepMatches.last())
        assertFalse(evoDoc.contains("com.termux"))
    }

    @Test
    fun qphase03InAppPythonAndQphaseStudioPanelRendersRunsExamplesAndSwitchesTabs() {
        var loadedScript: String? = null
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazPythonAndPhaseStudioPanel(
                    initialTab = 0,
                    onLoadIntoEditor = { name, src -> loadedScript = "$name::$src" },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("qaz_python_and_phase_studio_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_py_run_example_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_py_run_output_box").assertIsDisplayed()

        composeTestRule.onNodeWithTag("qaz_py_run_selftest_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_py_selftest_output_box").assertIsDisplayed()
        composeTestRule.onNodeWithText("Self-Test: 11/11 PASSED · SHA-256 Verified", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("qaz_py_load_ide_btn").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(loadedScript)
        assertTrue(loadedScript!!.contains("import qaz_"))

        // Switch to Qphase 00–50 & Q Evolution 00–1000 tab
        composeTestRule.onNodeWithTag("qaz_studio_tab_qphase").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_qphase_version_truth_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_q_evolution_hero_card").assertIsDisplayed()
    }
}
