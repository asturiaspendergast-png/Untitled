package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazPythonBaselineCatalog
import com.example.qaz.contracts.QazPythonPackageSupportState
import com.example.qaz.contracts.QazPythonRuntimeMode
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase4PythonEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazRemasterV2Phase4StudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class RemasterV2Phase4PythonMatrixTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun rv2Phase4AuditVerifiesNoSilentFallbackSafeSubsetMatrixAndDoctor() {
        val rep = QazRemasterV2Phase4PythonEngine.runPhase4PythonAudit(context)
        assertTrue(rep.allPassed)
        assertTrue(rep.strictNoSilentFallbackPassed)
        assertTrue(rep.explicitSafeSubsetExecutionPassed)
        assertTrue(rep.scientificMatrixTruthfulPassed)
        assertTrue(rep.pyprojectAndEnvironmentLockPassed)
        assertTrue(rep.trustBoundaryHonestyPassed)
        assertEquals("3.12", rep.doctorReport.baselineTarget)
        assertTrue(rep.doctorReport.tensorflowPolicySummary.contains("LiteRT"))

        // Negative fixture: requesting CPython when Chaquopy is absent MUST NOT fall back to Safe Script Subset
        val cpythonBlocked = QazRemasterV2Phase4PythonEngine.executeWithStrictPolicy(
            script = "print(1 + 1)",
            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            storageRoot = context.cacheDir,
        )
        assertFalse(cpythonBlocked.dispatch.allowedToExecute)
        assertTrue(cpythonBlocked.dispatch.silentFallbackBlocked)
        assertEquals("", cpythonBlocked.stdout)

        // Positive fixture: explicit Safe Script Subset executes cleanly
        val subsetRun = QazRemasterV2Phase4PythonEngine.executeWithStrictPolicy(
            script = "print(21 * 2)",
            requestedMode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET,
            storageRoot = context.cacheDir,
        )
        assertTrue(subsetRun.dispatch.allowedToExecute)
        assertFalse(subsetRun.dispatch.silentFallbackBlocked)
        assertEquals("42", subsetRun.stdout.trim())

        // Verify Android TensorFlow = INFERENCE_ADAPTER_ONLY (LiteRT) and Torch = NOT_SUPPORTED_ON_DEVICE
        val tf = QazPythonBaselineCatalog.SCIENTIFIC_PACKAGE_MATRIX.first { it.packageName == "tensorflow" }
        assertEquals(QazPythonPackageSupportState.INFERENCE_ADAPTER_ONLY, tf.androidState)
        assertTrue(tf.windows11Note.contains("WSL2"))

        // Verify RV2.04 marked complete in both roadmap trackers
        val phase4 = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.04" }
        assertTrue(phase4.completed)
        assertTrue(QazMasterRoadmapCatalog.PHASES.any { it.code.startsWith("RV2.04") && it.status == "COMPLETE" })
    }

    @Test
    fun rv2Phase4CliAndPythonBridgePass() {
        assertNotNull(QazCommandRegistry.find("qaz-rv2-phase4"))
        assertNotNull(QazCommandRegistry.find("qaz-py-matrix"))

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase4",
            listOf("qaz-rv2-phase4", "matrix"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS"))
        assertTrue(cli.output.contains("INFERENCE_ADAPTER_ONLY"))
        assertTrue(cli.output.contains("LiteRT"))

        val doctorCli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase4",
            listOf("qaz-rv2-phase4", "doctor"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(doctorCli)
        assertTrue(doctorCli!!.output.contains("silentFallback=BLOCKED"))

        val tomlCli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase4",
            listOf("qaz-rv2-phase4", "toml"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(tomlCli)
        assertTrue(tomlCli!!.output.contains("requires-python = \">=3.12,<3.13\""))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase4_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
        assertEquals("RV2.04", pyMap["phase"])
        assertEquals(true, pyMap["no_silent_fallback_ok"])
        assertEquals(true, pyMap["matrix_11_truth_ok"])
    }

    @Test
    fun rv2Phase4StudioCardRendersAndRunsInteractiveChecks() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRemasterV2Phase4StudioCard()
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rv2_phase4_python_card").assertIsDisplayed()

        composeRule.onNodeWithTag("rv2_phase4_audit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase4_output_console").assertTextContains("PASS", substring = true)

        composeRule.onNodeWithTag("rv2_phase4_matrix_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase4_output_console").assertTextContains("LiteRT", substring = true)

        composeRule.onNodeWithTag("rv2_phase4_doctor_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase4_output_console").assertTextContains("silentFallback=BLOCKED", substring = true)

        composeRule.onNodeWithTag("rv2_phase4_guard_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase4_output_console").assertTextContains("silent_subset_fallback = false", substring = true)
    }
}
