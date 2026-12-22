package com.example

import android.content.ComponentCallbacks2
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
import com.example.qaz.engines.QazAdaptivePollingBackoffEngine
import com.example.qaz.engines.QazLowMemoryCacheEvictorEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPowerProfilePolicyEngine
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQePollingLifecycleState
import com.example.qaz.engines.QazQePowerProfileId
import com.example.qaz.engines.QazQeThermalTier
import com.example.qaz.engines.QazRootlessTelemetryTagEngine
import com.example.qaz.engines.QazThermalWorkloadGovernorEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra8TelemetryA11yStudioCard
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
class QEEra8Part1TelemetryAndThermalTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0701To0710_rootlessTelemetryTag_tagsRealEstimatedUnavailableWithoutFabrication() {
        val report = QazRootlessTelemetryTagEngine.runTelemetryTagAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.realCount >= 2)
        assertTrue(report.estimatedCount >= 1)
        assertTrue(report.unavailableCount >= 1)
        assertTrue(report.zeroFabricatedRootMetrics)
    }

    @Test
    fun qe0711To0720_adaptivePollingBackoff_scalesMonotonicallyAndSuspendsInBackground() {
        val report = QazAdaptivePollingBackoffEngine.runPollingBackoffAudit()
        assertTrue(report.allPassed)
        assertTrue(report.monotonicBackoffVerified)
        assertTrue(report.backgroundPollingSuspended)
        assertTrue(report.screenOffPollingSuspended)

        val bg = QazAdaptivePollingBackoffEngine.resolveNextPoll(QazQePollingLifecycleState.BACKGROUND_STOPPED)
        assertFalse(bg.pollingEnabled)
        assertEquals(0L, bg.nextIntervalMs)
    }

    @Test
    fun qe0721To0730_powerProfilePolicy_verifiesMonotonicProfilesOverridesAndAtomicSave() {
        val report = QazPowerProfilePolicyEngine.runPowerProfileAudit(context)
        assertTrue(report.allPassed)
        assertEquals(3, report.profileCount)
        assertTrue(report.monotonicOrderingVerified)
        assertTrue(report.osBatterySaverOverrideVerified)
        assertTrue(report.lowBatteryDowngradeVerified)
        assertTrue(report.atomicPersistenceVerified)

        val chargingLow = QazPowerProfilePolicyEngine.resolveEffectivePolicy(
            requested = QazQePowerProfileId.PERFORMANCE,
            osBatterySaverActive = false,
            batteryPercent = 10,
            isCharging = true,
        )
        assertEquals(QazQePowerProfileId.PERFORMANCE, chargingLow.profile)
    }

    @Test
    fun qe0731To0740_thermalWorkloadGovernor_verifiesMonotonicThrottlingAndHysteresis() {
        val report = QazThermalWorkloadGovernorEngine.runThermalGovernorAudit()
        assertTrue(report.allPassed)
        assertEquals(5, report.tierCount)
        assertTrue(report.monotonicThrottlingVerified)
        assertTrue(report.criticalSafeguardVerified)
        assertTrue(report.hysteresisCooldownVerified)
        assertTrue(report.androidCodeMappingVerified)
        assertEquals(QazQeThermalTier.CRITICAL, QazThermalWorkloadGovernorEngine.fromAndroidThermalStatus(6))
    }

    @Test
    fun qe0741To0750_lowMemoryCacheEvictor_evictsLruAndProtectsPinnedDirtyState() {
        val report = QazLowMemoryCacheEvictorEngine.runLowMemoryEvictionAudit()
        assertTrue(report.allPassed)
        assertTrue(report.lruOrderingVerified)
        assertTrue(report.pinnedDirtyStateProtected)
        assertEquals(4, report.criticalEvictedCount)
        assertEquals(0.0f, QazLowMemoryCacheEvictorEngine.retentionRatioForTrimLevel(ComponentCallbacks2.TRIM_MEMORY_COMPLETE), 0.001f)
    }

    @Test
    fun qe0701To0750_cliAndPythonBridge_routeAllFiveCommandsAndPassEra8Part1Audit() {
        listOf(
            "qaz-qe-telemetry",
            "qaz-qe-pollbackoff",
            "qaz-qe-powerprof",
            "qaz-qe-thermgov",
            "qaz-qe-lowmem",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE8-P1-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-telemetry audit").output.contains("PASS (HONEST ROOTLESS TELEMETRY TAGGING VERIFIED)"))
        assertTrue(eval("qaz-qe-pollbackoff audit").output.contains("PASS (ADAPTIVE BACKOFF & ZERO-BACKGROUND POLL VERIFIED)"))
        assertTrue(eval("qaz-qe-powerprof audit").output.contains("PASS (POWER PROFILES & BATTERY SAVER OVERRIDE VERIFIED)"))
        assertTrue(eval("qaz-qe-thermgov audit").output.contains("PASS (THERMAL THROTTLING & HYSTERESIS GOVERNOR VERIFIED)"))
        assertTrue(eval("qaz-qe-lowmem audit").output.contains("PASS (GRACEFUL LRU EVICTION & PINNED PROTECTION VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era8_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0701–QE.0750", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 750L)
        assertEquals(true, pyAudit["telemetry_ok"])
        assertEquals(true, pyAudit["poll_backoff_ok"])
        assertEquals(true, pyAudit["power_profiles_ok"])
        assertEquals(true, pyAudit["thermal_gov_ok"])
        assertEquals(true, pyAudit["low_mem_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 750)
    }

    @Test
    fun qe0701To0750_era8StudioCardPart1_rendersAndRunsAllFiveInteractiveAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra8TelemetryA11yStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era8_telemetry_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era8_subpart_part1").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_telemetry_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_pollbackoff_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_powerprof_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_thermgov_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_lowmem_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era8_output_console").performScrollTo().assertIsDisplayed()
    }
}
