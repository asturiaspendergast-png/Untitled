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
import com.example.qaz.engines.QazGemsCombatDirectorEngine
import com.example.qaz.engines.QazGemsHangarLoadoutEngine
import com.example.qaz.engines.QazGemsWorkspaceIsolationEngine
import com.example.qaz.engines.QazOcarinaPcmSynthEngine
import com.example.qaz.engines.QazOrbDampedPhysicsEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQeBossPhase
import com.example.qaz.engines.QazQeHangarLedgerState
import com.example.qaz.engines.QazQeOcarinaTimbre
import com.example.qaz.engines.QazQeOrbPhysicsBody
import com.example.qaz.engines.QazThermalSeverityLevel
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra7CreativeArcadeStudioCard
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
class QEEra7Part1GemsAndOcarinaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0601To0610_gemsWorkspaceIsolation_blocksRealStorageMutationAndRestoresSnapshot() {
        val report = QazGemsWorkspaceIsolationEngine.runGemsIsolationAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.virtualCloneIsolated)
        assertTrue(report.realWorkspaceUntouched)
        assertTrue(report.realStorageMutationBlocked)
        assertTrue(report.cleanExitRestoresSnapshot)
    }

    @Test
    fun qe0611To0620_gemsCombatDirector_verifiesCollisionBossPhasesAndThermalFlashCaps() {
        val report = QazGemsCombatDirectorEngine.runCombatDirectorAudit()
        assertTrue(report.allPassed)
        assertTrue(report.collisionDetectionVerified)
        assertTrue(report.bossPhaseProgressionVerified)
        assertTrue(report.waveDirectorScalingVerified)
        assertTrue(report.flashAndEntityCapsVerified)

        assertEquals(QazQeBossPhase.DEFEATED, QazGemsCombatDirectorEngine.resolveBossPhase(0, 100))
        val reducedWave = QazGemsCombatDirectorEngine.buildWaveDirective(
            waveNumber = 6,
            reducedMotion = true,
            thermalSeverity = QazThermalSeverityLevel.CRITICAL,
        )
        assertTrue(reducedWave.bossSpawned)
        assertTrue(reducedWave.flashIntensityCap <= 0.25f)
        assertTrue(reducedWave.maxActiveProjectiles <= 10)
    }

    @Test
    fun qe0621To0630_gemsHangarLoadout_enforcesOfflineGemBalanceAndAtomicLedgerSave() {
        val report = QazGemsHangarLoadoutEngine.runHangarLoadoutAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.catalogShipCount >= 4)
        assertTrue(report.insufficientGemsBlocked)
        assertTrue(report.unlockAndEquipVerified)
        assertTrue(report.atomicPersistenceVerified)

        val poorState = QazQeHangarLedgerState(gemBalance = 25)
        assertTrue(QazGemsHangarLoadoutEngine.unlockShip(poorState, "ship_nova_phoenix").isFailure)
        assertTrue(QazGemsHangarLoadoutEngine.equipShip(poorState, "ship_nova_phoenix").isFailure)
    }

    @Test
    fun qe0631To0640_orbDampedPhysics_verifiesFourBounceLaserInstantCaptureAndSleep() {
        val report = QazOrbDampedPhysicsEngine.runOrbPhysicsAudit()
        assertTrue(report.allPassed)
        assertTrue(report.wallBounceAnd4BounceTriggerVerified)
        assertTrue(report.instantDragCaptureZerosVelocity)
        assertTrue(report.dampedSleepStillnessVerified)
        assertTrue(report.boundsContainmentVerified)

        val moving = QazQeOrbPhysicsBody(x = 120f, y = 120f, vx = 900f, vy = -700f)
        val captured = QazOrbDampedPhysicsEngine.captureByPointer(moving, 220f, 180f, 500f, 500f)
        assertEquals(0f, captured.vx, 0.001f)
        assertEquals(0f, captured.vy, 0.001f)
        assertTrue(captured.isSleeping)
    }

    @Test
    fun qe0641To0650_ocarinaPcmSynth_synthesizesFourTimbresWithZeroClippingAndDeterminism() {
        val report = QazOcarinaPcmSynthEngine.runOcarinaSynthAudit()
        assertTrue(report.allPassed)
        assertEquals(4, report.timbreCount)
        assertTrue(report.allTimbresSynthesizedCleanly)
        assertTrue(report.zeroClippingVerified)
        assertTrue(report.adsrAttackReleaseVerified)
        assertTrue(report.deterministicPcmVerified)

        val a = QazOcarinaPcmSynthEngine.synthesizeNotePcm(440.0, 60, QazQeOcarinaTimbre.CRYSTAL_GLASS)
        val b = QazOcarinaPcmSynthEngine.synthesizeNotePcm(440.0, 60, QazQeOcarinaTimbre.CRYSTAL_GLASS)
        assertEquals(a.sha256, b.sha256)
        assertFalse(a.samples.isEmpty())
    }

    @Test
    fun qe0601To0650_cliAndPythonBridge_routeAllFiveCommandsAndPassEra7Part1Audit() {
        listOf(
            "qaz-qe-gemsiso",
            "qaz-qe-gemscombat",
            "qaz-qe-gemshangar",
            "qaz-qe-orbphys",
            "qaz-qe-ocsynth",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE7-P1-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-gemsiso audit").output.contains("PASS (ZERO-MUTATION ARENA VERIFIED)"))
        assertTrue(eval("qaz-qe-gemscombat audit").output.contains("PASS (COMBAT PHYSICS & BOSS PHASES VERIFIED)"))
        assertTrue(eval("qaz-qe-gemshangar audit").output.contains("PASS (HANGAR LEDGER & FX LOADOUTS VERIFIED)"))
        assertTrue(eval("qaz-qe-orbphys audit").output.contains("PASS (4-BOUNCE, CAPTURE & SLEEP VERIFIED)"))
        assertTrue(eval("qaz-qe-ocsynth audit").output.contains("PASS (TOUCH-FIRST PCM SYNTH VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era7_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0601–QE.0650", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 650L)
        assertEquals(true, pyAudit["gems_isolation_ok"])
        assertEquals(true, pyAudit["gems_combat_ok"])
        assertEquals(true, pyAudit["gems_hangar_ok"])
        assertEquals(true, pyAudit["orb_physics_ok"])
        assertEquals(true, pyAudit["ocarina_synth_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 650)
    }

    @Test
    fun qe0601To0650_era7StudioCardPart1_rendersAndRunsAllFiveInteractiveAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra7CreativeArcadeStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era7_creative_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era7_subpart_part1").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_gemsiso_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_gemscombat_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_gemshangar_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_orbphys_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_ocsynth_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era7_output_console").performScrollTo().assertIsDisplayed()
    }
}
