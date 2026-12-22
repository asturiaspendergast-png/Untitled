package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazDesktopPackagingSpecGenerator
import com.example.qaz.engines.QazDesktopTargetPlatform
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRv2MaturityStage
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazRemasterV2Phase0StudioCard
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
class RemasterV2Phase0BaselineAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun rv2Phase0BaselineAuditVerifiesVersionTruthXdgFixAndHonestMaturity() {
        val rep = QazRemasterV2BaselineAuditEngine.runPhase0BaselineAudit()
        assertTrue(rep.allPassed)
        assertTrue(rep.versionTruthPassed)
        assertTrue(rep.xdgPersistentDataFixed)
        assertTrue(rep.safeScriptSubsetLabelled)
        assertTrue(rep.desktopHonestNotBuilt)
        assertTrue(rep.missingGodotAssetsDisclosed)
        assertEquals(12, rep.roadmapPhases.size)
        assertTrue(rep.roadmapPhases.first().completed)
        assertEquals("RV2.00", rep.roadmapPhases.first().code)

        // Confirm Linux L4 persistent storage is no longer under XDG_CACHE_HOME
        val linuxSpec = QazDesktopPackagingSpecGenerator.generateSpec(QazDesktopTargetPlatform.LINUX_DEBIAN)
        val l4Path = linuxSpec.pathMappings["L4_PYTHON_STORAGE"].orEmpty()
        assertTrue(l4Path.contains("XDG_DATA_HOME"))
        assertFalse(l4Path.contains("XDG_CACHE_HOME"))
        assertTrue(linuxSpec.rawManifestJson.contains("SPEC_ONLY_NOT_BUILT"))

        // Confirm honest Python Safe Script Subset label exists
        assertTrue(PythonContainerEngine.SAFE_SCRIPT_SUBSET_LABEL.contains("QAZ Safe Script Subset"))
        assertTrue(PythonContainerEngine.SAFE_SCRIPT_SUBSET_LABEL.contains("Not CPython"))

        // Confirm desktop targets are honestly NOT BUILT in Phase 0
        val hostRow = rep.subsystemRows.first { it.subsystem.startsWith("Gradle") }
        assertEquals(QazRv2MaturityStage.PACKAGED, hostRow.androidMaturity)
        assertEquals(QazRv2MaturityStage.NOT_BUILT, hostRow.windows11Maturity)
        assertEquals(QazRv2MaturityStage.NOT_BUILT, hostRow.linuxMaturity)
    }

    @Test
    fun rv2Phase0CliAndPythonBridgePass() {
        assertNotNull(QazCommandRegistry.find("qaz-rv2-phase0"))

        val auditCli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase0",
            listOf("qaz-rv2-phase0", "matrix"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(auditCli)
        assertTrue(auditCli!!.handled)
        assertTrue(auditCli.output.contains("PASS"))
        assertTrue(auditCli.output.contains("Per-Platform Maturity Matrix"))

        val roadmapCli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase0",
            listOf("qaz-rv2-phase0", "roadmap"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(roadmapCli)
        assertTrue(roadmapCli!!.output.contains("RV2.00"))
        assertTrue(roadmapCli.output.contains("RV2.11"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase0_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
        assertEquals(true, pyMap["xdg_l4_data_fixed"])
    }

    @Test
    fun rv2Phase0StudioCardRendersAndUpdatesConsole() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRemasterV2Phase0StudioCard()
            }
        }

        composeRule.onNodeWithTag("rv2_phase0_baseline_card").assertIsDisplayed()
        composeRule.onNodeWithTag("rv2_phase0_audit_button").performClick()
        composeRule.onNodeWithTag("rv2_phase0_output_console").assertTextContains("PASS", substring = true)

        composeRule.onNodeWithTag("rv2_phase0_truth_button").performClick()
        composeRule.onNodeWithTag("rv2_phase0_output_console").assertTextContains("XDG_DATA_HOME", substring = true)

        composeRule.onNodeWithTag("rv2_phase0_roadmap_button").performClick()
        composeRule.onNodeWithTag("rv2_phase0_output_console").assertTextContains("RV2.01", substring = true)
    }
}
