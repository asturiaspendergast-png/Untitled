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
import com.example.qaz.engines.QazCommandIntrospectionEngine
import com.example.qaz.engines.QazMuxSplitOrientation
import com.example.qaz.engines.QazParameterizedMacroRecipeEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazShellPipelineSemanticsEngine
import com.example.qaz.engines.QazTerminalMuxSessionEngine
import com.example.qaz.engines.QazVtAnsiUnicodeEngine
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
class QEEra3Part1TerminalWorkbenchTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0201To0210_vtAnsiUnicode_parsesTrueColorBlocksOscAndMeasuresEastAsianEmojiWidths() {
        val audit = QazVtAnsiUnicodeEngine.runFidelityAudit(context)
        assertTrue(audit.allPassed)
        assertTrue(audit.trueColorVerified)
        assertTrue(audit.palette256Verified)
        assertTrue(audit.unicodeWidthMatrixPassed)
        assertEquals(2, audit.oscInjectionBlockedCount)

        val parsed = QazVtAnsiUnicodeEngine.parseAnsiStream("\u001B[38;2;10;20;30m漢字\u001B[0m\u001B]52;c;abc\u0007")
        assertEquals("漢字", parsed.plainText)
        assertEquals(4, parsed.displayColumnWidth)
        assertEquals(1, parsed.trueColorTokens)
        assertEquals(1, parsed.oscInjectionsBlocked)
    }

    @Test
    fun qe0211To0220_terminalMux_enforcesCeilingsAndPersistsAtomically() {
        val report = QazTerminalMuxSessionEngine.runMuxAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.persistenceRoundTripPassed)
        assertTrue(report.ceilingGuardPassed)

        val reset = QazTerminalMuxSessionEngine.resetWorkspace(context)
        assertEquals(1, reset.tabs.size)
        assertTrue(QazTerminalMuxSessionEngine.closePane(context, reset.activeTabId, reset.tabs.first().activePaneId).isFailure)
        val split = QazTerminalMuxSessionEngine.splitActiveTab(context, QazMuxSplitOrientation.HORIZONTAL).getOrThrow()
        assertEquals(2, split.tabs.first().panes.size)
    }

    @Test
    fun qe0221To0230_shellPipelines_propagatesExitCodesAndBlocksTraversalAndTier1Writes() {
        val report = QazShellPipelineSemanticsEngine.runPipelineAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.pipeChainVerified)
        assertTrue(report.shortCircuitVerified)
        assertTrue(report.redirectContainmentVerified)
        assertTrue(report.stageCapGuardVerified)

        val escaped = QazShellPipelineSemanticsEngine.evaluate(context, "echo bad > ../escape.txt")
        assertFalse(escaped.succeeded)
        assertNotNull(escaped.blockedReason)
    }

    @Test
    fun qe0231To0240_macroRecipes_expandsDefaultsBlocksMetacharactersAndPersistsCustom() {
        val report = QazParameterizedMacroRecipeEngine.runMacroAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.expansionVerified)
        assertTrue(report.injectionGuardVerified)
        assertTrue(report.stepCapGuardVerified)
        assertTrue(report.persistenceVerified)

        val blocked = QazParameterizedMacroRecipeEngine.expandRecipe(context, "py_smoke", listOf("qaz_math && whoami"))
        assertFalse(blocked.allowed)
        assertNotNull(blocked.blockReason)
    }

    @Test
    fun qe0241To0250_commandIntrospection_auditsRegistryRanksFuzzyAndExportsMarkdownManual() {
        val report = QazCommandIntrospectionEngine.runIntrospectionAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.duplicatePrimaryNames.isEmpty())
        assertTrue(report.incompleteSpecs.isEmpty())
        assertEquals(64, report.manualSha256.length)

        val manualFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), report.manualRelativePath)
        assertTrue(manualFile.isFile)
        assertTrue(manualFile.readText().contains("qaz-qe-man"))

        val fuzzy = QazCommandIntrospectionEngine.fuzzySearch("qaz-qe-vt")
        assertEquals("qaz-qe-vt", fuzzy.firstOrNull()?.spec?.name)
        assertTrue(QazCommandIntrospectionEngine.renderManPage("qaz-qe-pipes").contains("SYNOPSIS"))
    }

    @Test
    fun qe0201To0250_cliAndPythonBridge_routeAllFiveCommandsAndPassEra3Part1Audit() {
        listOf("qaz-qe-vt", "qaz-qe-mux", "qaz-qe-pipes", "qaz-qe-macros", "qaz-qe-man").forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE3-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-vt audit").output.contains("6/6 checks PASSED"))
        assertTrue(eval("qaz-qe-mux audit").output.contains("Persistence=true"))
        assertTrue(eval("qaz-qe-pipes audit").output.contains("5/5 checks PASSED"))
        assertTrue(eval("qaz-qe-macros audit").output.contains("InjectionBlock=true"))
        assertTrue(eval("qaz-qe-man audit").output.contains("Status=PASS"))
        assertTrue(eval("qaz-qe-man qaz-qe-vt").output.contains("QAZ-MAN(1)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era3_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0201–QE.0250", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 250L)
        assertEquals(true, pyAudit["vt_ansi_ok"])
        assertEquals(true, pyAudit["term_mux_ok"])
        assertEquals(true, pyAudit["term_pipes_ok"])
        assertEquals(true, pyAudit["term_macros_ok"])
        assertEquals(true, pyAudit["term_docs_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 250)
    }

    @Test
    fun qe0201To0250_era3TerminalWorkbenchCard_executesAllFiveInteractiveAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra3TerminalWorkbenchCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era3_terminal_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era3_vt_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_mux_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_pipes_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_macros_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_man_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era3_output_console").performScrollTo().assertIsDisplayed()
    }
}
