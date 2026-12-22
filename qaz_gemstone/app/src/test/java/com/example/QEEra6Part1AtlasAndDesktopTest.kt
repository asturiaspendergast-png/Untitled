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
import com.example.qaz.engines.QazAtlasDecodeBudgetEngine
import com.example.qaz.engines.QazDesktopShellPresetEngine
import com.example.qaz.engines.QazModeInteractionBoundaryEngine
import com.example.qaz.engines.QazNebulaGlassHarmonyEngine
import com.example.qaz.engines.QazOrbGestureEvent
import com.example.qaz.engines.QazOrbGestureResolution
import com.example.qaz.engines.QazOrthogonalMascotStateEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazShellInteractionMode
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra6AtlasDesktopStudioCard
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
class QEEra6Part1AtlasAndDesktopTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0501To0510_atlasDecodeBudget_verifiesSevenSheets190SpritesAndThermalCacheBudget() {
        val report = QazAtlasDecodeBudgetEngine.runAtlasDecodeAudit(context)
        assertTrue(report.allPassed)
        assertEquals(7, report.atlasCount)
        assertEquals(190, report.totalEntryCount)
        assertTrue(report.cropsExcludeLabelsVerified)
        assertTrue(report.zeroApkBadgesVerified)
        assertTrue(report.staticSheetsOnlyVerified)
        assertTrue(report.cacheTrimVerified)
        assertTrue(report.thermalBudgetMonotonic)
    }

    @Test
    fun qe0511To0520_orthogonalMascotState_keepsAxesIndependentAndBlocksIdleCombatFx() {
        val report = QazOrthogonalMascotStateEngine.runOrthogonalStateAudit()
        assertTrue(report.allPassed)
        assertTrue(report.moodPreservesStyleVerified)
        assertTrue(report.stylePreservesMoodVerified)
        assertTrue(report.shipChangePreservesBothVerified)
        assertTrue(report.combatFxBlockedOutsideArcade)
        assertTrue(report.combatFxAllowedInArcade)
    }

    @Test
    fun qe0521To0530_nebulaGlassHarmony_extractsAccentMeetsWcagAaAndScalesThermally() {
        val report = QazNebulaGlassHarmonyEngine.runNebulaGlassAudit()
        assertTrue(report.allPassed)
        assertTrue(report.contrastAaVerified)
        assertTrue(report.thermalBlurScaledDown)
        assertTrue(report.reducedMotionDisablesShimmer)
        assertTrue(report.nominalToken.textContrastRatio >= 4.5)
    }

    @Test
    fun qe0531To0540_modeInteractionBoundary_enforcesGestureAndDesktopIsolation() {
        val report = QazModeInteractionBoundaryEngine.runModeBoundaryAudit()
        assertTrue(report.allPassed)
        assertTrue(report.singleTapSheenOnlyVerified)
        assertTrue(report.doubleTapLaunchesVerified)
        assertTrue(report.dragOverridesInertiaVerified)
        assertTrue(report.desktopHoverAndContextAllowed)
        assertTrue(report.mobileBlocksFreeformLeakage)

        val (hoverMobile, _) = QazModeInteractionBoundaryEngine.resolveGesture(
            QazShellInteractionMode.MOBILE_COMPACT,
            QazOrbGestureEvent.POINTER_HOVER,
        )
        assertEquals(QazOrbGestureResolution.IGNORED_IN_MOBILE_MODE, hoverMobile)
        assertFalse(QazModeInteractionBoundaryEngine.allowFreeformWindowSpawn(QazShellInteractionMode.MOBILE_COMPACT))
    }

    @Test
    fun qe0541To0550_desktopShellPresets_verifiesDockDeduplicationFolderCapAndAtomicSave() {
        val report = QazDesktopShellPresetEngine.runDesktopShellAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.presetCount >= 4)
        assertTrue(report.dockDeduplicationVerified)
        assertTrue(report.folderCapacityEnforced)
        assertTrue(report.atomicPersistenceVerified)
    }

    @Test
    fun qe0501To0550_cliAndPythonBridge_routeAllFiveCommandsAndPassEra6Part1Audit() {
        listOf(
            "qaz-qe-atlasdec",
            "qaz-qe-atlasstate",
            "qaz-qe-nebula",
            "qaz-qe-modebound",
            "qaz-qe-deskshell",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE6-P1-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-atlasdec audit").output.contains("PASS (7-SHEET / 190-SPRITE ATLAS VERIFIED)"))
        assertTrue(eval("qaz-qe-atlasstate audit").output.contains("PASS (4-AXIS ORTHOGONALITY VERIFIED)"))
        assertTrue(eval("qaz-qe-nebula audit").output.contains("PASS (PALETTE & WCAG AA VERIFIED)"))
        assertTrue(eval("qaz-qe-modebound audit").output.contains("PASS (INTERACTION BOUNDARIES VERIFIED)"))
        assertTrue(eval("qaz-qe-deskshell audit").output.contains("PASS (SHELL PRESETS & ORBS VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era6_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0501–QE.0550", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 550L)
        assertEquals(true, pyAudit["atlas_decode_ok"])
        assertEquals(true, pyAudit["atlas_state_ok"])
        assertEquals(true, pyAudit["nebula_glass_ok"])
        assertEquals(true, pyAudit["mode_boundary_ok"])
        assertEquals(true, pyAudit["desktop_shell_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 550)
    }

    @Test
    fun qe0501To0550_era6AtlasDesktopStudioCard_rendersAndExecutesAllFivePart1Actions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra6AtlasDesktopStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era6_atlas_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era6_atlasdec_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_atlasstate_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_nebula_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_modebound_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_deskshell_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era6_output_console").performScrollTo().assertIsDisplayed()
    }
}
