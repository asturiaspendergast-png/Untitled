package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazNotebookCellKind
import com.example.qaz.engines.QazOutputStructureKind
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPyDepKind
import com.example.qaz.engines.QazPythonDependencyGraphEngine
import com.example.qaz.engines.QazPythonNotebookEngine
import com.example.qaz.engines.QazStructuredOutputInspector
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.engines.QazTerminalMacroEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.PythonContainerScreen
import com.example.qaz.ui.QazEra1WorkbenchPanel
import com.example.qaz.viewmodel.PythonLabUiState
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase06To10Era1CompletionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun resetBus() {
        QazSubsystemEventBus.clear()
    }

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
    fun qphase06DependencyGraphAndSha256IntegrityVerifierClassifiesAllEdges() {
        val sample = """
            import qaz_math, qaz_atlas
            from hashlib import sha256
            import numpy as np
        """.trimIndent()
        val report = QazPythonDependencyGraphEngine.analyzeSource(context, "sample_graph.py", sample)
        assertTrue(report.bundledIntegrity.allVerified)
        assertEquals(18, report.bundledIntegrity.verifiedCount)
        assertEquals(4, report.totalEdges)
        assertEquals(1, report.blocked3pCount)
        assertFalse(report.cleanAndPlaySafe)

        val edges = report.analyzedNodes.first().imports.associateBy { it.targetModule }
        assertEquals(QazPyDepKind.QAZ_BUNDLED_MODULE, edges["qaz_math"]?.kind)
        assertEquals(QazPyDepKind.QAZ_BUNDLED_MODULE, edges["qaz_atlas"]?.kind)
        assertEquals(QazPyDepKind.STDLIB_SUBSET, edges["hashlib"]?.kind)
        assertEquals(QazPyDepKind.UNSUPPORTED_3P_BLOCKED, edges["numpy"]?.kind)

        val cliOut = evalTerminal("qaz-py graph qaz_math")
        assertTrue(cliOut.handled)
        assertTrue(cliOut.output.contains("18/18 SHA-256 verified"))
    }

    @Test
    fun qphase07InteractiveTier4PythonNotebookPersistsExecutesWithSharedContextAndExportsMarkdown() {
        val starter = QazPythonNotebookEngine.loadNotebook(context, QazPythonNotebookEngine.DEFAULT_NOTEBOOK_NAME)
        assertEquals(3, starter.cells.size)

        // Execute all cells sequentially: cell_3 depends on base_gcd computed in cell_2
        val executed = QazPythonNotebookEngine.runAllCells(context, starter)
        val cell2 = executed.cells.first { it.id == "cell_2" }
        val cell3 = executed.cells.first { it.id == "cell_3" }
        assertNull(cell2.error)
        assertTrue("Expected GCD: 12 in cell_2 stdout: ${cell2.stdout}", cell2.stdout.contains("GCD: 12"))
        assertNull(cell3.error)
        assertTrue("Expected shared context Scaled GCD x10: 120 in cell_3 stdout: ${cell3.stdout}", cell3.stdout.contains("Scaled GCD x10: 120"))
        assertTrue(cell3.stdout.contains("190"))

        val md = QazPythonNotebookEngine.exportToMarkdown(executed)
        assertTrue(md.contains("# QAZ Tier 4 Interactive Notebook"))
        assertTrue(md.contains("```python"))
        assertTrue(md.contains("Scaled GCD x10: 120"))

        // Add cell + verify CLI qaz-nb run & export
        val expanded = QazPythonNotebookEngine.addCell(executed, QazNotebookCellKind.CODE, "print('extra_ok')")
        assertEquals(4, expanded.cells.size)

        val nbRun = evalTerminal("qaz-nb run")
        assertTrue(nbRun.handled)
        assertTrue(nbRun.output.contains("Scaled GCD x10: 120"))
    }

    @Test
    fun qphase08TerminalMacroRecorderParameterizedExpansionAndSecurityGuardWork() {
        assertNotNull(QazCommandRegistry.find("qaz-macro"))

        // Record a live sequence of commands and save as Tier 2 macro
        assertTrue(evalTerminal("qaz-macro rec start").output.contains("STARTED"))
        assertTrue(QazTerminalMacroEngine.isRecording())
        evalTerminal("qaz-py run qaz_math.gcd 84 36")
        evalTerminal("qaz-phase status")
        val stopRes = evalTerminal("qaz-macro rec stop demo_rec")
        assertTrue(stopRes.output.contains("Saved recorded macro 'demo_rec' (2 step(s))"))
        assertFalse(QazTerminalMacroEngine.isRecording())

        val recorded = QazTerminalMacroEngine.findMacro(context, "demo_rec")
        assertNotNull(recorded)
        assertEquals(2, recorded!!.steps.size)

        // Parameterized built-in macro execution
        val runHash = evalTerminal("qaz-macro run hash_text QAZ")
        assertTrue(runHash.handled)
        assertTrue(runHash.output.contains("UUFa")) // base64("QAZ")

        // Parameter injection guard blocks unsafe shell chaining
        val hashMacro = QazTerminalMacroEngine.findMacro(context, "hash_text")!!
        val blocked = QazTerminalMacroEngine.expandMacro(hashMacro, listOf("foo && rm -rf /"))
        assertNotNull("Expected unsafe macro parameter to be rejected", blocked.error)

        // Cleanup custom macro
        assertTrue(QazTerminalMacroEngine.deleteMacro(context, "demo_rec"))
    }

    @Test
    fun qphase09StructuredOutputInspectorParsesJsonCsvAndPipedTerminalStreams() {
        assertNotNull(QazCommandRegistry.find("qaz-inspect"))

        val jsonRes = QazStructuredOutputInspector.inspect("""{"phase":9,"status":"ok","items":[1,2]}""")
        assertEquals(QazOutputStructureKind.JSON_OBJECT, jsonRes.kind)
        assertTrue(jsonRes.isStructured)
        assertTrue(jsonRes.formattedText.contains("phase: 9"))

        val csvRes = QazStructuredOutputInspector.inspect("module,category,status\nqaz_sys,stdlib,ok\nqaz_atlas,bridge,ok")
        assertEquals(QazOutputStructureKind.CSV_TABLE, csvRes.kind)
        assertEquals(listOf("module", "category", "status"), csvRes.table?.headers)
        assertEquals(2, csvRes.table?.rows?.size)
        assertTrue(csvRes.formattedText.contains("| qaz_atlas"))

        // Piped terminal stream into qaz-inspect
        val piped = evalTerminal("""echo {"qaz":"gemstone","vc":1} | qaz-inspect""")
        assertTrue(piped.handled)
        assertTrue(piped.output.contains("[JSON Object]"))
        assertTrue(piped.output.contains("gemstone"))
    }

    @Test
    fun qphase10UnifiedSubsystemEventBusRedactsSecretsAndComputesDeterministicReplayDigest() {
        assertNotNull(QazCommandRegistry.find("qaz-bus"))

        val ev1 = QazSubsystemEventBus.publish(
            QazEventDomain.TERMINAL,
            "auth_check",
            "Bearer secret_tok_999 verified",
            outcome = "OK",
        )
        assertFalse("Secrets must be redacted in Event Bus", ev1.summary.contains("secret_tok_999"))
        assertTrue(ev1.summary.contains("[REDACTED]"))

        QazSubsystemEventBus.publish(QazEventDomain.PYTHON, "run_script", "demo.py ok", "OK")
        val replayA = QazSubsystemEventBus.replayDeterministic()
        val replayB = QazSubsystemEventBus.replayDeterministic()
        assertEquals(2, replayA.eventCount)
        assertEquals(64, replayA.deterministicDigestSha256.length)
        assertEquals(replayA.deterministicDigestSha256, replayB.deterministicDigestSha256)

        val cliReplay = evalTerminal("qaz-bus replay")
        assertTrue(cliReplay.handled)
        assertTrue(cliReplay.output.contains(replayA.deterministicDigestSha256))

        // Era I (Qphase 01..10) + Step 50 = at least 11 completed phases (grows with Era II+)
        assertTrue(QazPhaseMasterplanCatalog.completedQphaseCount() >= 11)
    }

    @Test
    fun qphase06To10UiPanelsRenderNotebooksDepGraphEventBusAndStructuredStdoutToggle() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazEra1WorkbenchPanel(
                    activeScriptName = "demo.py",
                    activeScriptSource = "import qaz_math\nprint(qaz_math.gcd(84, 36))",
                    initialTab = 0,
                )
            }
        }
        composeTestRule.waitForIdle()

        // Run All Notebook Cells & export Markdown
        composeTestRule.onNodeWithTag("qaz_nb_run_all_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_nb_stdout_cell_2").assertIsDisplayed()

        composeTestRule.onNodeWithTag("qaz_nb_export_md_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_nb_markdown_export_box").assertIsDisplayed()

        // Switch to Dep Graph tab
        composeTestRule.onNodeWithTag("qaz_era1_tab_depgraph").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_dep_graph_panel").assertIsDisplayed()
        composeTestRule.onNodeWithText("18/18 Verified", substring = true).assertIsDisplayed()

        // Switch to Event Bus tab and run deterministic SHA-256 replay
        composeTestRule.onNodeWithTag("qaz_era1_tab_bus").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_bus_replay_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_bus_replay_box").assertIsDisplayed()
    }

    @Test
    fun pythonContainerScreenStructuredOutputToggleRendersJsonTree() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                PythonContainerScreen(
                    pythonState = PythonLabUiState(
                        activeScriptName = "json_out.py",
                        scriptSource = "print('{\"qaz\":1}')",
                        stdout = """{"qaz":"gemstone","era":1}""",
                        elapsedMs = 4L,
                    ),
                    onLoadScript = {},
                    onUpdateSource = {},
                    onRunScript = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("python_notebooks_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("python_stdout_structured_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("JSON Object · 2 top-level key(s)", substring = true).assertIsDisplayed()
    }
}
