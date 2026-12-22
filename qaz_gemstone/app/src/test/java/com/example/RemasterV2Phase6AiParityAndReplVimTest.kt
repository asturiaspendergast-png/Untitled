package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazAiBackendEngine
import com.example.qaz.contracts.QazAiModelFormat
import com.example.qaz.contracts.QazLocalAiParityCatalog
import com.example.qaz.contracts.QazPythonRuntimeMode
import com.example.qaz.contracts.QazReplKernelStatus
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazPythonReplSession
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase6AiParityEngine
import com.example.qaz.engines.VimEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.QazRemasterV2Phase6StudioCard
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
 * Remaster v2.0 Phase 6 (`RV2.06`) Robolectric Verification Suite:
 * Local AI Backend Parity (llama.cpp, LiteRT, ONNX, Optional Cloud)
 * + 12-Point Python REPL & Modal Vim Requirements Audit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemasterV2Phase6AiParityAndReplVimTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phase6EngineVerifiesAiParityMatrixAndAllTwelveReplVimRequirements() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = QazRemasterV2Phase6AiParityEngine.runPhase6Audit(context)

        assertTrue("Phase 6 audit must pass: ${report.status}", report.allPassed)
        assertTrue(report.binaryHeadersVerified)
        assertTrue(report.parityAudit.primaryLanesCovered)
        assertTrue(report.parityAudit.separateArm64DesktopLanesVerified)
        assertTrue(report.parityAudit.unsupportedAcceleratorsExplicitlyLabelled)
        assertTrue(report.parityAudit.unresolvedHashBlockedProperly)
        assertTrue(report.parityAudit.formatInterchangeabilityBlocked)
        assertTrue(report.parityAudit.optionalCloudZeroKeyVerified)
        assertTrue(report.parityAudit.benchmarkHonestyVerified)

        // Format strictness negative checks
        assertFalse(QazLocalAiParityCatalog.isFormatCompatibleWithBackend(QazAiModelFormat.GGUF, QazAiBackendEngine.LITERT))
        assertFalse(QazLocalAiParityCatalog.isFormatCompatibleWithBackend(QazAiModelFormat.TFLITE, QazAiBackendEngine.ONNX_RUNTIME))

        // All 12 Python REPL + Vim requirements pass
        assertEquals(6, report.replVimReport.replChecks.size)
        assertEquals(6, report.replVimReport.vimChecks.size)
        assertEquals(12, report.replVimReport.passedChecks)
        assertTrue(report.replVimReport.allPassed)
    }

    @Test
    fun pythonReplSessionSupportsProjectEnvBindingStatusAndKernelRestart() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val session = QazPythonReplSession(storageRootProvider = { context.cacheDir })
        session.bindProjectEnvironment("proj-alpha-py312", QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET, context.cacheDir)

        val turn1 = session.evaluate("alpha = 19", context.cacheDir)
        assertEquals(null, turn1.entry?.error)
        val turn2 = session.evaluate("alpha + 23", context.cacheDir)
        assertEquals("42", turn2.entry?.resultRepr)

        val cont = session.evaluate("if alpha > 0:", context.cacheDir)
        assertTrue(cont.needsContinuation)
        assertEquals(QazReplKernelStatus.NEEDS_CONTINUATION, cont.snapshot.kernelStatus)

        val status = session.evaluate("%status", context.cacheDir)
        assertTrue(status.entry?.stdout?.contains("env=proj-alpha-py312") == true)

        val restart = session.evaluate("%restart", context.cacheDir)
        assertTrue(restart.entry?.stdout?.contains("restarted (#1)") == true)
        assertEquals(1, restart.snapshot.restartCount)
        assertTrue(restart.snapshot.variables.isEmpty())
    }

    @Test
    fun vimExCommandsSupportSetNuNonuSubstituteDirtyGuardAndReplRunBridge() {
        val buf = VimEngine.openText(
            fileName = "demo.py",
            relativePath = "scripts/demo.py",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            content = "def greet():\n    msg = 'old'\n    print(msg)\n",
        )
        val sub = VimEngine.executeExCommand(buf, ":%s/old/gemstone/g")
        assertTrue(sub.state.dirty)
        assertTrue(sub.state.lines[1].contains("gemstone"))

        // :q on dirty buffer MUST refuse without force
        val blockedQuit = VimEngine.executeExCommand(sub.state, ":q")
        assertFalse(blockedQuit.requestedClose)
        assertTrue(blockedQuit.state.statusMessage.contains("E37"))

        val nonu = VimEngine.executeExCommand(sub.state, ":set nonu")
        assertFalse(nonu.state.showLineNumbers)
        val nu = VimEngine.executeExCommand(nonu.state, ":set nu")
        assertTrue(nu.state.showLineNumbers)

        val run = VimEngine.executeExCommand(nu.state, ":run")
        assertTrue(run.requestedRunInRepl)

        val wq = VimEngine.executeExCommand(run.state, ":wq")
        assertTrue(wq.requestedSave)
        assertTrue(wq.requestedClose)
        assertFalse(wq.state.dirty)
    }

    @Test
    fun phase6CliPythonBridgeAndRoadmapReflectRv206Complete() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-rv2-phase6",
            parts = listOf("qaz-rv2-phase6", "full"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS (RV2.06 LOCAL AI PARITY + PYTHON REPL & VIM REQUIREMENTS VERIFIED)"))
        assertTrue(cli.output.contains("LOCAL AI BACKEND PARITY MATRIX"))
        assertTrue(cli.output.contains("PYTHON REPL & MODAL VIM REQUIREMENTS (12/12 PASS)"))

        val replVimCli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-repl-vim",
            parts = listOf("qaz-repl-vim"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(replVimCli)
        assertTrue(replVimCli!!.output.contains("REPL.01"))
        assertTrue(replVimCli.output.contains("VIM.06"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase6_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals("RV2.06", pyMap!!["phase"])
        assertEquals(true, pyMap["all_passed"])
        assertEquals(12L, pyMap["repl_vim_passed"])

        val p6Phase = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.06" }
        assertTrue("RV2.06 must be marked completed on Remaster v2.0 roadmap", p6Phase.completed)
    }

    @Test
    fun phase6StudioCardRendersAndRunsInteractiveAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRemasterV2Phase6StudioCard()
            }
        }
        composeRule.onNodeWithTag("rv2_phase6_ai_parity_card").assertIsDisplayed()

        composeRule.onNodeWithTag("rv2_phase6_audit_button").performClick()
        composeRule.onNodeWithTag("rv2_phase6_output_console").assertTextContains("PASS (RV2.06", substring = true)

        composeRule.onNodeWithTag("rv2_phase6_repl_vim_button").performClick()
        composeRule.onNodeWithTag("rv2_phase6_output_console").assertTextContains("12/12 PASS", substring = true)

        composeRule.onNodeWithTag("rv2_phase6_matrix_button").performClick()
        composeRule.onNodeWithTag("rv2_phase6_output_console").assertTextContains("LOCAL AI BACKEND PARITY MATRIX", substring = true)
    }
}
