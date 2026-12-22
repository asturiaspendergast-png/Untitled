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
import com.example.qaz.engines.QazAdaptiveLayoutFormFactorEngine
import com.example.qaz.engines.QazBrandingProvenanceHygieneEngine
import com.example.qaz.engines.QazMotionBudgetStillnessEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazThemeStudioContrastPackEngine
import com.example.qaz.engines.QazVirtualDesktopTilingEngine
import com.example.qaz.engines.QazQeWindowSizeClass
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionRemasterHubCard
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra6Part2VirtualDeskMotionDexTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0551To0560_virtualDesktopTiling_verifiesFourSpacesNonOverlapZOrderAndClamping() {
        val report = QazVirtualDesktopTilingEngine.runVirtualDesktopAudit()
        assertTrue(report.allPassed)
        assertEquals(4, report.spaceCount)
        assertTrue(report.snapZonesNonOverlapping)
        assertTrue(report.zOrderPromotionVerified)
        assertTrue(report.spaceIsolationVerified)
        assertTrue(report.viewportClampingVerified)
    }

    @Test
    fun qe0561To0570_motionBudgetStillness_enforcesStageABoundAndStageBZeroIdleCpu() {
        val report = QazMotionBudgetStillnessEngine.runMotionStillnessAudit()
        assertTrue(report.allPassed)
        assertTrue(report.stageABoundedUnder300Ms)
        assertTrue(report.stageBZeroIdleCpuVerified)
        assertTrue(report.reducedMotionInstantSettleVerified)
        assertTrue(report.thermalCriticalZeroIdleVerified)
    }

    @Test
    fun qe0571To0580_themeStudioContrastPacks_verifiesWcagAaaSignedEnvelopeAndTamperBlock() {
        val report = QazThemeStudioContrastPackEngine.runThemeStudioAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.contrastAudit.wcagAaPassed)
        assertTrue(report.contrastAudit.wcagAaaTextPassed)
        assertTrue(report.exportImportRoundTripVerified)
        assertTrue(report.malformedHexRejected)
        assertTrue(report.tamperChecksumRejected)
    }

    @Test
    fun qe0581To0590_adaptiveLayoutFormFactor_verifiesSizeClassesFoldableHingeAnd48DpTargets() {
        val report = QazAdaptiveLayoutFormFactorEngine.runAdaptiveLayoutAudit()
        assertTrue(report.allPassed)
        assertEquals(QazQeWindowSizeClass.COMPACT, report.compactPlan.sizeClass)
        assertEquals(QazQeWindowSizeClass.MEDIUM, report.mediumPlan.sizeClass)
        assertEquals(QazQeWindowSizeClass.EXPANDED, report.expandedPlan.sizeClass)
        assertTrue(report.foldableHingeProtected)
        assertTrue(report.touchTarget48DpEnforced)
        assertTrue(report.fontScale2xSafe)
    }

    @Test
    fun qe0591To0600_brandingProvenanceHygiene_verifiesOriginalQazCopyAndPlayTitleRules() {
        val report = QazBrandingProvenanceHygieneEngine.runBrandingHygieneAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.appTitlePlayPolicyCompliant)
        assertTrue(report.cleanOriginalCopyPassed)
        assertTrue(report.blockedThirdPartyTermCaught)
        assertTrue(report.promoBuzzwordRejected)
        assertTrue(report.canonicalQazTermsVerified)
        assertFalse(QazBrandingProvenanceHygieneEngine.isPlayStoreTitleCompliant("A Very Long App Title Exceeding Thirty Characters Limit"))
    }

    @Test
    fun qe0551To0600_cliPythonBridgeAndMasterplan_passEra6CompleteAuditAt600Steps() {
        listOf(
            "qaz-qe-vdesk",
            "qaz-qe-motion",
            "qaz-qe-themestudio",
            "qaz-qe-adaptive",
            "qaz-qe-brandlint",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE6-P2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-vdesk audit").output.contains("PASS (4 SPACES & SNAP TILING VERIFIED)"))
        assertTrue(eval("qaz-qe-motion audit").output.contains("PASS (ZERO-IDLE-CPU STILLNESS VERIFIED)"))
        assertTrue(eval("qaz-qe-themestudio audit").output.contains("PASS (WCAG AAA & SHA-256 PACK VERIFIED)"))
        assertTrue(eval("qaz-qe-adaptive audit").output.contains("PASS (COMPACT/MEDIUM/EXPANDED/DEX VERIFIED)"))
        assertTrue(eval("qaz-qe-brandlint audit").output.contains("PASS (ORIGINAL QAZ BRANDING VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era6_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0501–QE.0600", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 600L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["virtual_desk_ok"])
        assertEquals(true, pyAudit["motion_budget_ok"])
        assertEquals(true, pyAudit["theme_studio_ok"])
        assertEquals(true, pyAudit["adaptive_ui_ok"])
        assertEquals(true, pyAudit["brand_lint_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 600)
        assertTrue(QazPhaseMasterplanCatalog.formatQEvolutionReport().contains("COMPLETE: QE.0001"))
    }

    @Test
    fun qe0551To0600_era6HubTabAndPart2Actions_renderAndExecuteAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionRemasterHubCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe00_studio_tab_qe_era6").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_atlas_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era6_subpart_part2").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_vdesk_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_motion_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_themestudio_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_adaptive_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_brandlint_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_output_console").performScrollTo().assertIsDisplayed()
    }
}
