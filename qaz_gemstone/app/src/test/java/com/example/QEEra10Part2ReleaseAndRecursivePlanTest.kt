package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazE2eAcceptanceGateEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRecursiveRoadmapSynthesisEngine
import com.example.qaz.engines.QazReleaseManifestChecksumEngine
import com.example.qaz.engines.QazRollbackPlaybookAndSupportBundleEngine
import com.example.qaz.engines.QazSbomAndLicenseComplianceEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra10HardeningStudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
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
class QEEra10Part2ReleaseAndRecursivePlanTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun qe0951To1000ReleaseGovernanceAndRecursivePlanPass() {
        listOf(
            "qaz-qe-sbom",
            "qaz-qe-relmanifest",
            "qaz-qe-rollback",
            "qaz-qe-e2egates",
            "qaz-qe-nextplan",
        ).forEach { cmd ->
            assertNotNull("Missing command $cmd", QazCommandRegistry.find(cmd))
            val out = QazEraTerminalDispatcher.tryEvaluate(
                context,
                cmd,
                listOf(cmd, "audit"),
                IsolationTier.TIER_2_TERMINAL_SHELL,
            )
            assertNotNull(out)
            assertTrue(out!!.handled)
            assertTrue("Expected PASS for $cmd, got: ${out.output}", out.output.contains("PASS"))
        }

        assertTrue(QazSbomAndLicenseComplianceEngine.runSbomAudit().allPassed)
        assertTrue(QazReleaseManifestChecksumEngine.runReleaseManifestAudit().allPassed)
        assertTrue(QazRollbackPlaybookAndSupportBundleEngine.runRollbackAndBundleAudit().allPassed)
        assertTrue(QazE2eAcceptanceGateEngine.runE2eGateAudit().allPassed)

        val nextPlan = QazRecursiveRoadmapSynthesisEngine.runRecursivePlanAudit()
        assertTrue(nextPlan.allPassed)
        assertTrue(nextPlan.evolutionComplete1000)
        assertEquals("RV2.00", nextPlan.handoff.openingGateId)
        assertEquals(1000, QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS)

        val evoReport = QazPhaseMasterplanCatalog.formatQEvolutionReport()
        assertTrue(evoReport.contains("COMPLETE: QE.0001"))
        assertTrue(evoReport.contains("1000 / 1000"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era10_complete_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
        assertEquals(1000L, pyMap["completed_steps"])
    }

    @Test
    fun qeEra10StudioCardRendersAndRunsInteractiveAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazEvolutionEra10HardeningStudioCard()
            }
        }

        composeRule.onNodeWithTag("qe_era10_hardening_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era10_perfbench_button").performClick()
        composeRule.onNodeWithTag("qe_era10_output_console").assertTextContains("QE.0901–0910", substring = true)

        composeRule.onNodeWithTag("qe_era10_subpart_part2").performClick()
        composeRule.onNodeWithTag("qe_era10_nextplan_button").performClick()
        composeRule.onNodeWithTag("qe_era10_output_console").assertTextContains("RV2.00", substring = true)
    }
}
