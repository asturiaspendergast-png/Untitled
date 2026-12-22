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
import com.example.qaz.engines.QazAudioHapticsChannelEngine
import com.example.qaz.engines.QazDynamicFontMotionA11yEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQeTouchTargetSpec
import com.example.qaz.engines.QazRedactedDiagnosticsPrivacyEngine
import com.example.qaz.engines.QazTalkBackFocusAuditEngine
import com.example.qaz.engines.QazVisualA11yComplianceEngine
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
class QEEra8Part2AudioA11yAndPrivacyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0751To0760_audioHapticsChannels_verifiesDecoupledChannelsMasterMuteAndAtomicSave() {
        val report = QazAudioHapticsChannelEngine.runAudioHapticsAudit(context)
        assertTrue(report.allPassed)
        assertEquals(3, report.channelCount)
        assertTrue(report.independentChannelControlVerified)
        assertTrue(report.masterMuteCascadeVerified)
        assertTrue(report.batterySaverHapticsSuppressed)
        assertTrue(report.atomicPersistenceVerified)
    }

    @Test
    fun qe0761To0770_talkBackFocusAudit_catchesMissingDescriptionsDupFocusAndThinRings() {
        val report = QazTalkBackFocusAuditEngine.runTalkBackFocusAudit()
        assertTrue(report.allPassed)
        assertTrue(report.cleanScreenPassed)
        assertTrue(report.missingDescriptionCaught)
        assertTrue(report.duplicateFocusOrderCaught)
        assertTrue(report.thinFocusRingCaught)
    }

    @Test
    fun qe0771To0780_visualA11yCompliance_enforces48DpWcagContrastAndColorBlindBadges() {
        val report = QazVisualA11yComplianceEngine.runVisualA11yAudit()
        assertTrue(report.allPassed)
        assertTrue(report.nebulaTextContrastRatio >= 7.0)
        assertTrue(report.touchTarget48DpVerified)
        assertTrue(report.undersizedTargetRejected)
        assertTrue(report.wcagAaContrastVerified)
        assertTrue(report.colorBlindNonColorCueVerified)
        assertFalse(QazVisualA11yComplianceEngine.isTouchTargetCompliant(QazQeTouchTargetSpec("tiny", 44f, 44f)))
    }

    @Test
    fun qe0781To0790_dynamicFontMotionA11y_enforces2xReflowAndReducedMotionStillness() {
        val report = QazDynamicFontMotionA11yEngine.runDynamicFontMotionAudit()
        assertTrue(report.allPassed)
        assertTrue(report.font1xMultiColumnOk)
        assertTrue(report.font2xStackedReflowOk)
        assertTrue(report.font2xZeroTruncationOk)
        assertTrue(report.reducedMotionZeroParallaxOk)
        assertTrue(report.animatorZeroInstantSettleOk)
    }

    @Test
    fun qe0791To0800_redactedDiagnosticsPrivacy_scrubsPiiVerifiesSha256AndZeroAutoUpload() {
        val report = QazRedactedDiagnosticsPrivacyEngine.runDiagnosticsPrivacyAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.emailRedacted)
        assertTrue(report.ipAddressRedacted)
        assertTrue(report.bearerAndKeyRedacted)
        assertTrue(report.sha256Verified)
        assertTrue(report.atomicLocalExportVerified)
        assertTrue(report.zeroAutoUploadVerified)
    }

    @Test
    fun qe0751To0800_cliPythonBridgeAndMasterplan_passEra8CompleteAuditAt800Steps() {
        listOf(
            "qaz-qe-audiohapt",
            "qaz-qe-talkback",
            "qaz-qe-a11yvis",
            "qaz-qe-a11ymot",
            "qaz-qe-diagpriv",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE8-P2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-audiohapt audit").output.contains("PASS (INDEPENDENT AUDIO & HAPTICS CHANNELS VERIFIED)"))
        assertTrue(eval("qaz-qe-talkback audit").output.contains("PASS (TALKBACK SEMANTICS & KEYBOARD FOCUS VERIFIED)"))
        assertTrue(eval("qaz-qe-a11yvis audit").output.contains("PASS (48DP TARGETS, WCAG CONTRAST & COLOR-BLIND BADGES VERIFIED)"))
        assertTrue(eval("qaz-qe-a11ymot audit").output.contains("PASS (1.0X-2.0X FONT REFLOW & REDUCED MOTION VERIFIED)"))
        assertTrue(eval("qaz-qe-diagpriv audit").output.contains("PASS (REDACTED LOCAL DIAGNOSTICS & PRIVACY VERIFIED)"))
        assertTrue(eval("qaz-qe-diagpriv scrub email test@domain.com from 10.0.0.5").output.contains("[REDACTED_EMAIL]"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era8_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0701–QE.0800", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 800L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["audio_haptics_ok"])
        assertEquals(true, pyAudit["talkback_ok"])
        assertEquals(true, pyAudit["a11y_visual_ok"])
        assertEquals(true, pyAudit["a11y_motion_ok"])
        assertEquals(true, pyAudit["diag_privacy_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 800)
        assertTrue(QazPhaseMasterplanCatalog.formatQEvolutionReport().contains("COMPLETE: QE.0001"))
    }

    @Test
    fun qe0751To0800_era8HubTabAndPart2Actions_renderAndExecuteAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionRemasterHubCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe00_studio_tab_qe_era8").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_telemetry_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era8_subpart_part2").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_audiohapt_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_talkback_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_a11yvis_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_a11ymot_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_diagpriv_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_output_console").performScrollTo().assertIsDisplayed()
    }
}
