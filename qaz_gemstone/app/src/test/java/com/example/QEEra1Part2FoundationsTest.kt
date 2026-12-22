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
import com.example.qaz.engines.QazContractBoundaryGuardEngine
import com.example.qaz.engines.QazCoroutineCancellationEngine
import com.example.qaz.engines.QazMemoryLruGovernanceEngine
import com.example.qaz.engines.QazOfflineFirstPolicyEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazStateFlowInvariantEngine
import com.example.qaz.engines.QazVersionProgressionGateEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra1FoundationsCard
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
class QEEra1Part2FoundationsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0051To0060_memoryLruGovernance_enforcesBoundedEvictionAndThermalScaling() {
        val (kept, evictions) = QazMemoryLruGovernanceEngine.simulateBoundedLru(
            capacity = 3,
            accessKeys = listOf("a", "b", "c", "a", "d", "e"),
        )
        assertEquals(3, kept.size)
        assertEquals(2, evictions)
        assertTrue(kept.contains("a"))
        assertFalse(kept.contains("b"))

        val report = QazMemoryLruGovernanceEngine.auditAndEnforceBudgets(
            context = context,
            trimAtlasSprites = true,
            stressInsertions = 32,
        )
        assertTrue(report.allPoolsWithinBudget)
        assertEquals(4, report.pools.size)
        assertTrue(report.totalEvictions >= 96)
        assertTrue(report.thermalScaleFactor in 0.25..1.0)
    }

    @Test
    fun qe0061To0070_coroutineCancellationDiscipline_rejectsGlobalScopeAndEnforcesCeilings() {
        val (globalAllowed, _) = QazCoroutineCancellationEngine.validateScopeOwner("GlobalScope.launch")
        assertFalse(globalAllowed)
        val (blockingAllowed, _) = QazCoroutineCancellationEngine.validateScopeOwner("runBlocking")
        assertFalse(blockingAllowed)
        val (vmAllowed, _) = QazCoroutineCancellationEngine.validateScopeOwner("QazDesktopViewModel.viewModelScope")
        assertTrue(vmAllowed)

        val (stepsCancel, cancelOutcome) = QazCoroutineCancellationEngine.runBoundedCooperativeLoop(
            totalSteps = 50,
            cancelAtStep = 5,
        )
        assertEquals(4, stepsCancel)
        assertEquals("CANCELLED_COOPERATIVELY", cancelOutcome)

        val (stepsCeiling, ceilingOutcome) = QazCoroutineCancellationEngine.runBoundedCooperativeLoop(
            totalSteps = 10_000,
            cancelAtStep = null,
            maxStepsCeiling = 100,
        )
        assertEquals(100, stepsCeiling)
        assertEquals("CEILING_STOPPED", ceilingOutcome)

        val audit = QazCoroutineCancellationEngine.runCancellationDisciplineAudit(context)
        assertTrue(audit.allPassed)
        assertTrue(audit.cooperativeCancelVerified)
        assertTrue(audit.timeoutCeilingEnforced)
        assertTrue(audit.globalScopeRejected)
    }

    @Test
    fun qe0071To0080_contractBoundaryGuard_verifiesAndroidFreeForwardCompatAndExportsReport() {
        val report = QazContractBoundaryGuardEngine.verifyContractBoundaries(context, exportReport = true)
        assertTrue(report.allPassed)
        assertTrue(report.selfCompatibilityPassed)
        assertTrue(report.unknownFieldForwardCompatPassed)
        assertTrue(report.majorVersionRejectionPassed)
        assertEquals(64, report.deterministicDigestSha256.length)
        assertNotNull(report.exportedReportFile)
        assertTrue(report.exportedReportFile!!.isFile)
    }

    @Test
    fun qe0081To0090_versionProgressionGate_blocksDowngradeAndVerifiesPlayConsoleFloor() {
        val downgrade = QazVersionProgressionGateEngine.evaluateCandidateVersionCode(27)
        assertFalse(downgrade.allowed)

        val parity = QazVersionProgressionGateEngine.evaluateCandidateVersionCode(BuildConfig.VERSION_CODE)
        assertTrue(parity.allowed)

        val next = QazVersionProgressionGateEngine.evaluateCandidateVersionCode(BuildConfig.VERSION_CODE + 1)
        assertTrue(next.allowed)

        val currentMinusOne = QazVersionProgressionGateEngine.evaluateCandidateVersionCode(BuildConfig.VERSION_CODE - 1)
        assertFalse(currentMinusOne.allowed)

        val audit = QazVersionProgressionGateEngine.runProgressionGateAudit(context, exportReport = true)
        assertTrue(audit.allPassed)
        assertTrue(audit.versionTruthPassed)
        assertTrue(audit.monotonicFloorVerified)
        assertTrue(audit.downgradeRejected)
        assertTrue(audit.ordinalFormattingVerified)
        assertNotNull(audit.exportedAuditFile)
        assertTrue(audit.exportedAuditFile!!.isFile)
    }

    @Test
    fun qe0091To0100_offlineFirstPolicy_allowsLoopbackBlocksExternalAndPassesAllInvariants() {
        assertTrue(QazOfflineFirstPolicyEngine.evaluateTargetHost("http://127.0.0.1:8080").first)
        assertTrue(QazOfflineFirstPolicyEngine.evaluateTargetHost("localhost").first)
        assertFalse(QazOfflineFirstPolicyEngine.evaluateTargetHost("https://external.example.com/api").first)
        assertFalse(QazOfflineFirstPolicyEngine.evaluateTargetHost("").first)

        val audit = QazOfflineFirstPolicyEngine.runPolicyEnforcementAudit(context)
        assertTrue(audit.allPassed)
        assertEquals(7, audit.passedCount)
        assertTrue(audit.loopbackAllowed)
        assertTrue(audit.externalHostBlocked)
        assertTrue(audit.auditFile.isFile)
    }

    @Test
    fun qe0051To0100_cliAndPythonBridge_routeAllFiveCommandsAndPassCompleteEra1Audit() {
        QazStateFlowInvariantEngine.resetHistory(context)
        listOf("qaz-qe-mem", "qaz-qe-jobs", "qaz-qe-contracts", "qaz-qe-version", "qaz-qe-policy").forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-mem stress").output.contains("ALL POOLS WITHIN BUDGET"))
        assertTrue(eval("qaz-qe-jobs drill").output.contains("PASS (ZERO RUNAWAY COROUTINES)"))
        assertTrue(eval("qaz-qe-contracts verify").output.contains("PASS (BOUNDARY LOCKED)"))
        assertTrue(eval("qaz-qe-version verify").output.contains("PASS (MONOTONIC TRUTH LOCKED)"))
        assertTrue(eval("qaz-qe-version simulate 23").output.contains("allowed=false"))
        assertTrue(eval("qaz-qe-policy audit").output.contains("7/7 invariants PASSED"))
        assertTrue(eval("qaz-qe-policy check-host https://example.org").output.contains("allowed=false"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era1_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0001–QE.0100", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 100L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["memory_lru_ok"])
        assertEquals(true, pyAudit["concurrency_ok"])
        assertEquals(true, pyAudit["contracts_ok"])
        assertEquals(true, pyAudit["version_gate_ok"])
        assertEquals(true, pyAudit["offline_policy_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 100)
    }

    @Test
    fun qe0051To0100_era1FoundationsCard_switchesToPart2AndExecutesAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra1FoundationsCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era1_foundations_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era1_subpart_part2").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_mem_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_jobs_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_contracts_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_version_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_policy_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_output_console").performScrollTo().assertIsDisplayed()
    }
}
