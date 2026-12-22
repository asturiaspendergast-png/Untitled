package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazAvatarActivityState
import com.example.qaz.contracts.QazAvatarRenderMode
import com.example.qaz.contracts.QazAvatarRigContract
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.contracts.QazVfxQualityPreset
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase7AvatarBakeoffEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.QazRemasterV2Phase7StudioCard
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
 * Remaster v2.0 Phase 7 (`RV2.07`) Robolectric Verification Suite:
 * 39-Bone AvatarRigContract v1.0.0, GLB Binary Validator, Live Pixel Companion Fallback,
 * Thermal/Reduced-Motion VFX Controls & Honest Godot 4.x vs Filament Bake-Off Gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemasterV2Phase7AvatarBakeoffTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phase7EngineVerifies39BoneRigGlbValidatorAndHonestMissingAssets() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = QazRemasterV2Phase7AvatarBakeoffEngine.runPhase7Audit(context)

        assertTrue("Phase 7 avatar audit must pass: ${report.status}", report.allPassed)
        assertEquals(39, report.bakeoffReport.canonicalBoneCount)
        assertEquals(7, report.bakeoffReport.facialChannelCount)
        assertEquals(17, report.bakeoffReport.facsActionUnitCount)
        assertEquals(10, report.bakeoffReport.visemeCount)
        assertTrue(report.bakeoffReport.skeletonParentGraphValid)
        assertTrue(report.bakeoffReport.coordinateConversionRoundTripOk)
        assertTrue(report.bakeoffReport.jointClampLimitsOk)
        assertTrue(report.bakeoffReport.bindPoseZeroDriftOk)
        assertTrue(report.bakeoffReport.glbBinaryValidatorOk)
        assertTrue(report.bakeoffReport.pixelFallbackAvailableAllPlatforms)
        assertTrue(report.bakeoffReport.lowMemoryPreservesPersonaState)
        assertTrue(report.bakeoffReport.thermalPauseAndVfxReadabilityOk)

        // Honest zero-fabrication check
        assertEquals(0, report.apkGlbAssetsFound)
        assertEquals(0, report.apkGodotAssetsFound)
        assertEquals(0, report.bakeoffReport.externalAssetsRecoveredCount)
        assertEquals(QazAvatarRenderMode.PIXEL_COMPANION, report.samplePixelFallbackFrame.activeMode)
        assertFalse(report.samplePixelFallbackFrame.renderedGpuFrameVerified)
        assertTrue(report.bakeoffReport.rendererAssessments.none { it.realFrameCaptured })
    }

    @Test
    fun vfxReducedMotionAndBackgroundPauseEnforceReadabilityAndZeroRunawayFps() {
        val off = QazAvatarRigContract.resolveEffectiveVfx(
            requested = QazVfxQualityPreset.HIGH,
            reducedMotionEnabled = true,
            thermalThrottled = false,
        )
        assertEquals(QazVfxQualityPreset.OFF, off)

        val bg = QazAvatarRigContract.buildStateFrame(
            personaId = QazPersonaId.QAZ,
            requestedMode = QazAvatarRenderMode.MOBILE_3D,
            activityState = QazAvatarActivityState.IDLE,
            isBackgrounded = true,
        )
        assertTrue(bg.pausedForBackgroundOrThermal)
        assertEquals(0, bg.targetFpsCap)
    }

    @Test
    fun phase7CliPythonBridgeAndRoadmapReflectRv207Complete() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-rv2-phase7",
            parts = listOf("qaz-rv2-phase7", "full"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS (RV2.07 AVATAR RIG CONTRACT v1.0.0"))
        assertTrue(cli.output.contains("GODOT 4.x vs GOOGLE FILAMENT"))
        assertTrue(cli.output.contains("0 Godot"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase7_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals("RV2.07", pyMap!!["phase"])
        assertEquals(39L, pyMap["bones"])
        assertEquals(17L, pyMap["facs_action_units"])
        assertEquals(true, pyMap["all_passed"])

        val p7Phase = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.07" }
        assertTrue("RV2.07 must be marked completed on Remaster v2.0 roadmap", p7Phase.completed)
    }

    @Test
    fun phase7StudioCardRendersLivePixelCanvasAndRunsInteractiveAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazRemasterV2Phase7StudioCard()
                }
            }
        }
        composeRule.onNodeWithTag("rv2_phase7_avatar_card").assertIsDisplayed()
        composeRule.onNodeWithTag("rv2_phase7_pixel_preview_canvas").assertIsDisplayed()

        // Switch avatar state stream & toggle reduced motion
        composeRule.onNodeWithTag("rv2_phase7_state_speaking").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase7_reduced_motion_chip").performScrollTo().performClick()

        // Run interactive diagnostics
        composeRule.onNodeWithTag("rv2_phase7_audit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase7_output_console").assertTextContains("PASS (RV2.07", substring = true)

        composeRule.onNodeWithTag("rv2_phase7_bakeoff_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase7_output_console").assertTextContains("GODOT 4.x vs GOOGLE FILAMENT", substring = true)

        composeRule.onNodeWithTag("rv2_phase7_assets_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase7_output_console").assertTextContains("0/4 RECOVERED", substring = true)
    }
}
