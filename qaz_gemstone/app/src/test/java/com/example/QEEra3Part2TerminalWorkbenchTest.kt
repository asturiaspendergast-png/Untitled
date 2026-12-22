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
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazCpp20SafetyDiagnosticsEngine
import com.example.qaz.engines.QazHardwareInputErgonomicsEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQeStdoutFormat
import com.example.qaz.engines.QazSessionRedactionExportEngine
import com.example.qaz.engines.QazStructuredStdoutViewEngine
import com.example.qaz.engines.QazVimMultiBufferMarksEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra3TerminalWorkbenchCard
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
class QEEra3Part2TerminalWorkbenchTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0251To0260_vimMultiBufferMarks_verifiesModalEditingOutlineBracketsAndContainment() {
        val audit = QazVimMultiBufferMarksEngine.runVimIdeAudit(context)
        assertTrue(audit.allPassed)
        assertTrue(audit.bracketBalanceVerified)
        assertTrue(audit.modalTransitionsVerified)
        assertTrue(audit.containmentGuardVerified)
        assertTrue(audit.persistenceRoundTripVerified)
        assertTrue(audit.symbolsExtractedCount >= 3)

        val (balanced, _) = QazVimMultiBufferMarksEngine.checkBracketBalance("fun ok(a: Int) { val b = listOf(1, 2) }")
        assertTrue(balanced)
        val (unbalanced, _) = QazVimMultiBufferMarksEngine.checkBracketBalance("fun bad(a: Int { return }")
        assertFalse(unbalanced)
    }

    @Test
    fun qe0261To0270_cpp20SafetyDiagnostics_catchesUbDclAndCyclesWhileExportingReport() {
        val report = QazCpp20SafetyDiagnosticsEngine.runSafetyDiagnosticsAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.cleanProjectPassed)
        assertTrue(report.ubUnsafeCallsCaught)
        assertTrue(report.dclShellExecBlocked)
        assertTrue(report.includeCycleDetected)
        assertTrue(report.cpp20FeaturesVerified)

        val mdFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), report.exportedReportFile)
        assertTrue(mdFile.isFile)
        assertTrue(mdFile.readText().contains("C++20 Safety Diagnostics Report"))
    }

    @Test
    fun qe0271To0280_structuredStdoutViews_detectsJsonCsvKeyValueAndEnforcesRowCap() {
        val report = QazStructuredStdoutViewEngine.runStdoutInspectionAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.jsonTreeVerified)
        assertTrue(report.csvTableVerified)
        assertTrue(report.keyValueVerified)
        assertTrue(report.rowCeilingGuardVerified)
        assertTrue(report.malformedFallbackVerified)

        val view = QazStructuredStdoutViewEngine.inspectStdout("""{"tier":"L3","ok":true}""")
        assertEquals(QazQeStdoutFormat.JSON_OBJECT, view.detectedFormat)
        assertTrue(view.renderedView.contains("tier = L3"))
    }

    @Test
    fun qe0281To0290_sessionRedactionExport_stripsAnsiScrubsSecretsAndVerifiesZeroLeak() {
        val result = QazSessionRedactionExportEngine.runRedactionExportSelfTest(context)
        assertTrue(result.allPassed)
        assertTrue(result.zeroLeakVerified)
        assertTrue(result.redactionCount >= 5)
        assertTrue(result.ansiSequencesStripped >= 2)
        assertFalse(result.sanitizedText.contains("super_secret_demo_pass"))
        assertFalse(result.sanitizedText.contains("AIzaSySyntheticFixtureKey"))
        assertFalse(result.sanitizedText.contains("/data/user/0/"))

        val exportFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), result.exportedRelativePath)
        assertTrue(exportFile.isFile)
        assertTrue(exportFile.readText().contains("Zero-Leak Verification: **PASS**"))
    }

    @Test
    fun qe0291To0300_hardwareInputErgonomics_preventsChordConflictsAndPersistsKeymap() {
        val report = QazHardwareInputErgonomicsEngine.runInputErgonomicsAudit(context)
        assertTrue(report.allPassed)
        assertEquals(0, report.conflictCount)
        assertTrue(report.minTouchTargetDp >= 48)
        assertTrue(report.pointerHoverReady)
        assertTrue(report.focusRingAccessibilityReady)
        assertTrue(report.persistenceRoundTripVerified)

        val conflictAttempt = QazHardwareInputErgonomicsEngine.remapBinding(context, "vim_save", "Ctrl+K")
        assertTrue(conflictAttempt.isFailure)
    }

    @Test
    fun qe0251To0300_cliAndPythonBridge_routeAllFiveCommandsAndPassCompleteEra3Audit() {
        listOf("qaz-qe-vim", "qaz-qe-cpp", "qaz-qe-inspect", "qaz-qe-exportlog", "qaz-qe-keys").forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE3-P2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-vim audit").output.contains("PASS (VIM IDE VERIFIED)"))
        assertTrue(eval("qaz-qe-cpp audit").output.contains("Status=PASS"))
        assertTrue(eval("qaz-qe-inspect audit").output.contains("PASS (INSPECTOR VERIFIED)"))
        assertTrue(eval("qaz-qe-exportlog audit").output.contains("PASS (ZERO-LEAK EXPORT)"))
        assertTrue(eval("qaz-qe-keys audit").output.contains("PASS (ERGONOMICS VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era3_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0201–QE.0300", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 300L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["vim_ide_ok"])
        assertEquals(true, pyAudit["cpp_sandbox_ok"])
        assertEquals(true, pyAudit["term_inspect_ok"])
        assertEquals(true, pyAudit["term_redact_ok"])
        assertEquals(true, pyAudit["term_input_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 300)
    }

    @Test
    fun qe0251To0300_era3TerminalWorkbenchCard_switchesToPart2AndExecutesAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra3TerminalWorkbenchCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era3_terminal_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era3_subpart_part2").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_vim_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_cpp_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_inspect_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_redact_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_keys_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_output_console").performScrollTo().assertIsDisplayed()
    }
}
