package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazProgrammerKeyboardLayout
import com.example.qaz.contracts.QazProgrammerKeymapModel
import com.example.qaz.contracts.QazProgrammerModifier
import com.example.qaz.contracts.QazTerminalBackendMode
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase3TerminalEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.terminal.QazPtySession
import com.example.qaz.ui.QazRemasterV2Phase3StudioCard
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
class RemasterV2Phase3TerminalAndKeyboardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun rv2Phase3AuditVerifiesHonestBackendModesShellsScrollbackAndSixLayoutKeymap() {
        val rep = QazRemasterV2Phase3TerminalEngine.runPhase3TerminalAudit(context)
        assertTrue(rep.allPassed)
        assertTrue(rep.honestBackendDistinctionPassed)
        assertTrue(rep.crossPlatformShellDiscoveryPassed)
        assertTrue(rep.boundedScrollbackUtf8Passed)
        assertTrue(rep.liveHostShellProbePassed)
        assertTrue(rep.splitPaneDiagnosticsPassed)
        assertTrue(rep.keymapAudit.passed)
        assertTrue(rep.stickyModifierLifecyclePassed)

        // Confirm Android/Linux/Win11 backend descriptors are truthful
        assertEquals(QazHostOsFamily.ANDROID, rep.androidBackend.hostOs)
        assertEquals(QazHostOsFamily.LINUX, rep.linuxBackend.hostOs)
        assertEquals(QazHostOsFamily.WINDOWS_11, rep.windowsBackend.hostOs)
        assertFalse(rep.windowsBackend.discoveredShells.any { it.requiresWsl2 })

        // Confirm QazPtySession exposes honest backendMode (PIPE_SHELL_FALLBACK when NDK .so absent)
        val session = QazPtySession(onOutput = {}, onState = {})
        try {
            assertEquals(QazTerminalBackendMode.PIPE_SHELL_FALLBACK, session.backendMode)
            assertTrue(session.engineModeLabel.contains("PIPE SHELL"))
        } finally {
            session.close()
        }

        // Confirm RV2.03 is marked complete in both Remaster v2.0 roadmap and QAZ Store catalog
        val phase3 = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.03" }
        assertTrue(phase3.completed)
        assertTrue(QazMasterRoadmapCatalog.PHASES.any { it.code.startsWith("RV2.03") && it.status == "COMPLETE" })
    }

    @Test
    fun programmerKeyboardSixLayoutsAndVtChordEncodingPass() {
        assertEquals(6, QazProgrammerKeyboardLayout.entries.size)
        assertEquals("\u0003", QazProgrammerKeymapModel.encodeChord("c", setOf(QazProgrammerModifier.CTRL)))
        assertEquals("\u0004", QazProgrammerKeymapModel.encodeChord("d", setOf(QazProgrammerModifier.CTRL)))
        assertEquals("\u001A", QazProgrammerKeymapModel.encodeChord("z", setOf(QazProgrammerModifier.CTRL)))
        assertEquals("\u001B[1;3D", QazProgrammerKeymapModel.encodeChord("LEFT", setOf(QazProgrammerModifier.ALT)))
        assertEquals("\u001B[24~", QazProgrammerKeymapModel.encodeChord("F12", emptySet()))
    }

    @Test
    fun rv2Phase3CliAndPythonBridgePass() {
        assertNotNull(QazCommandRegistry.find("qaz-rv2-phase3"))
        assertNotNull(QazCommandRegistry.find("qaz-pty-matrix"))

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase3",
            listOf("qaz-rv2-phase3", "matrix"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS"))
        assertTrue(cli.output.contains("qaz_conpty_win.cpp"))
        assertTrue(cli.output.contains("RV2.03"))

        val keymapCli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase3",
            listOf("qaz-rv2-phase3", "keymap"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(keymapCli)
        assertTrue(keymapCli!!.output.contains("Ctrl+C=0x03"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase3_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
        assertEquals("RV2.03", pyMap["phase"])
        assertEquals(true, pyMap["honest_modes_ok"])
        assertEquals(true, pyMap["keymap_6layout_ok"])
    }

    @Test
    fun rv2Phase3StudioCardRendersAndRunsInteractiveChecks() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRemasterV2Phase3StudioCard()
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rv2_phase3_terminal_card").assertIsDisplayed()

        composeRule.onNodeWithTag("rv2_phase3_audit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase3_output_console").assertTextContains("PASS", substring = true)

        composeRule.onNodeWithTag("rv2_phase3_backends_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase3_output_console").assertTextContains("qaz_conpty_core.dll", substring = true)

        composeRule.onNodeWithTag("rv2_phase3_keymap_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase3_output_console").assertTextContains("Layouts (6)", substring = true)

        composeRule.onNodeWithTag("rv2_phase3_chord_test_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase3_output_console").assertTextContains("0x03 (SIGINT)", substring = true)
    }
}
