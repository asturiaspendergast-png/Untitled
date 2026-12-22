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
import com.example.qaz.engines.QazCellDiffStatus
import com.example.qaz.engines.QazImportOrigin
import com.example.qaz.engines.QazNotebookCellDiffEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonAppBridgeAuditEngine
import com.example.qaz.engines.QazPythonBudgetProfilerEngine
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazPythonStdlibParityEngine
import com.example.qaz.engines.QazTier4PackageResolverEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra2PythonStudioCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra2Part1PythonToolingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0101To0110_stdlibParity_passesAll12ModulesAndEdgeCases() {
        val report = QazPythonStdlibParityEngine.runParityAudit(context)
        assertTrue(report.allPassed)
        assertEquals(report.vectors.size, report.passedCount)
        assertTrue(report.edgeCasesTotal >= 5)
        assertEquals(report.edgeCasesTotal, report.edgeCasesPassed)
        assertEquals(report.totalManifestModules, report.manifestModulesVerified)
        assertTrue(report.auditFile.isFile)
    }

    @Test
    fun qe0111To0120_tier4PackageResolver_resolvesLocalPackagesDetectsCyclesAndBlocksDcl() {
        val audit = QazTier4PackageResolverEngine.runPackageResolverAudit(context)
        assertTrue(audit.allPassed)
        assertTrue(audit.localPackagesFound.contains("qaz_demo_pkg"))
        assertEquals(audit.adversarialImportsTotal, audit.adversarialImportsBlocked)
        assertTrue(audit.cycleDetectionVerified)

        val localHit = QazTier4PackageResolverEngine.resolveImport(context, "qaz_demo_pkg.helpers")
        assertTrue(localHit.allowed)
        assertEquals(QazImportOrigin.TIER4_LOCAL_PACKAGE, localHit.origin)

        val blockedSo = QazTier4PackageResolverEngine.resolveImport(context, "malicious.so")
        assertFalse(blockedSo.allowed)
        assertEquals(QazImportOrigin.BLOCKED_POLICY, blockedSo.origin)

        assertNotNull(QazTier4PackageResolverEngine.detectImportCycle(mapOf("a" to listOf("b"), "b" to listOf("a"))))
        assertNull(QazTier4PackageResolverEngine.detectImportCycle(mapOf("a" to listOf("b"), "b" to emptyList())))
    }

    @Test
    fun qe0121To0130_notebookCellDiff_executesStarterNotebookAndExportsMarkdownDiff() {
        val report = QazNotebookCellDiffEngine.executeAndDiffStarterNotebook(context, exportMarkdown = true)
        assertTrue(report.allPassed)
        assertEquals(2, report.cellsExecuted)
        assertEquals(2, report.cellsSucceeded)
        assertTrue(report.diffs.any { it.status == QazCellDiffStatus.OUTPUT_MODIFIED })
        assertNotNull(report.exportedDiffFile)
        assertTrue(report.exportedDiffFile!!.isFile)
    }

    @Test
    fun qe0131To0140_appBridgeAudit_verifiesAllSixBridgesAndFailClosedRejection() {
        val report = QazPythonAppBridgeAuditEngine.runBridgeBindingsAudit(context)
        assertTrue(report.allPassed)
        assertEquals(6, report.passedCount)
        assertTrue(report.failClosedUnknownRejected)
        assertTrue(report.auditFile.isFile)
    }

    @Test
    fun qe0141To0150_budgetProfiler_haltsRunawayLoopsHonorsCancelAndExportsProfile() {
        val report = QazPythonBudgetProfilerEngine.runBudgetProfileAndDrills(context, exportReport = true)
        assertTrue(report.allPassed)
        assertTrue(report.nominalWorkloadPassed)
        assertTrue(report.runawayLoopHalted)
        assertTrue(report.cooperativeCancelHalted)
        assertTrue(report.activeBudget.maxSteps in 10_000..50_000)
        assertNotNull(report.exportedProfileFile)
        assertTrue(report.exportedProfileFile!!.isFile)
    }

    @Test
    fun qe0101To0150_cliAndPythonBridge_routeAllFiveCommandsAndPassEra2Part1Audit() {
        listOf("qaz-qe-pystdlib", "qaz-qe-pypkg", "qaz-qe-pynb", "qaz-qe-pybridge", "qaz-qe-pybudget").forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
            engineLabel = "QAZ-QE2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-pystdlib audit").output.contains("PASS (STDLIB PARITY LOCKED)"))
        assertTrue(eval("qaz-qe-pypkg audit").output.contains("PASS (TIER 4 RESOLVER LOCKED)"))
        assertTrue(eval("qaz-qe-pypkg resolve ctypes").output.contains("allowed=false"))
        assertTrue(eval("qaz-qe-pynb diff").output.contains("PASS (NOTEBOOK DIFF VERIFIED)"))
        assertTrue(eval("qaz-qe-pybridge audit").output.contains("6/6 bridges PASSED"))
        assertTrue(eval("qaz-qe-pybudget profile").output.contains("PASS (EXECUTION BUDGET LOCKED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era2_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0101–QE.0150", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 150L)
        assertEquals(true, pyAudit["stdlib_parity_ok"])
        assertEquals(true, pyAudit["tier4_pkg_ok"])
        assertEquals(true, pyAudit["notebook_diff_ok"])
        assertEquals(true, pyAudit["app_bridge_ok"])
        assertEquals(true, pyAudit["budget_profiler_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 150)
    }

    @Test
    fun qe0101To0150_era2PythonStudioCard_rendersAndExecutesAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra2PythonStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era2_python_studio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era2_stdlib_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_pkg_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_nb_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_bridge_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_budget_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era2_output_console").performScrollTo().assertIsDisplayed()
    }
}
