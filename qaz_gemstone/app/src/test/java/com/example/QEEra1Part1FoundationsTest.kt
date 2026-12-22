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
import com.example.qaz.engines.QazAtomicPersistenceEngine
import com.example.qaz.engines.QazBootRecoveryVerificationEngine
import com.example.qaz.engines.QazCanonicalTierContainmentEngine
import com.example.qaz.engines.QazErrorTelemetryRedactionEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazStateFlowInvariantEngine
import com.example.qaz.engines.QazTelemetrySeverity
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
class QEEra1Part1FoundationsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0001To0010_stateFlowInvariants_enforcesContractsMonotonicRevisionsAndCollectorCeilings() {
        QazStateFlowInvariantEngine.resetHistory(context)

        val valid1 = QazStateFlowInvariantEngine.recordTransition(
            context = context,
            streamId = "desktop_shell_state",
            fromState = "BOOTING",
            toState = "MOBILE_MODE",
            collectorCount = 3,
        )
        assertTrue(valid1.valid)
        assertEquals(1L, valid1.revision)

        val valid2 = QazStateFlowInvariantEngine.recordTransition(
            context = context,
            streamId = "desktop_shell_state",
            fromState = "MOBILE_MODE",
            toState = "DESKTOP_MODE",
            collectorCount = 4,
        )
        assertTrue(valid2.valid)
        assertEquals(2L, valid2.revision)

        val healthy = QazStateFlowInvariantEngine.auditInvariants(context)
        assertTrue(healthy.allInvariantsHealthy)
        assertEquals(0, healthy.violationCount)

        // Collector leak ceiling breach & illegal state must be flagged with zero silent fallback
        val leakBreach = QazStateFlowInvariantEngine.recordTransition(
            context = context,
            streamId = "desktop_shell_state",
            fromState = "MOBILE_MODE",
            toState = "DESKTOP_MODE",
            collectorCount = 99,
        )
        assertFalse(leakBreach.valid)
        assertNotNull(leakBreach.violationReason)

        val badState = QazStateFlowInvariantEngine.recordTransition(
            context = context,
            streamId = "desktop_shell_state",
            fromState = "MOBILE_MODE",
            toState = "INVALID_STATE_XYZ",
        )
        assertFalse(badState.valid)

        val unhealthy = QazStateFlowInvariantEngine.auditInvariants(context)
        assertFalse(unhealthy.allInvariantsHealthy)
        assertEquals(2, unhealthy.violationCount)

        QazStateFlowInvariantEngine.resetHistory(context)
        assertTrue(QazStateFlowInvariantEngine.auditInvariants(context).allInvariantsHealthy)
    }

    @Test
    fun qe0011To0020_canonicalTierContainment_blocksAllAdversarialTraversalAndAllowsValidTiers() {
        val report = QazCanonicalTierContainmentEngine.runAdversarialProbeSuite(context)
        assertTrue(report.allPassed)
        assertEquals(QazCanonicalTierContainmentEngine.ADVERSARIAL_PROBES.size, report.adversarialCasesBlocked)
        assertEquals(4, report.validTierCasesAllowed)
        assertTrue(report.cumulativeBlockedAttempts >= report.totalAdversarialCases.toLong())

        val directBlock = QazCanonicalTierContainmentEngine.evaluatePath(
            context,
            IsolationTier.TIER_4_PYTHON_STORAGE,
            "../../etc/shadow",
        )
        assertFalse(directBlock.allowed)
        assertNotNull(directBlock.blockReason)
    }

    @Test
    fun qe0021To0030_errorTelemetryRedaction_stripsTokensKeysEmailsAndSandboxPaths() {
        QazErrorTelemetryRedactionEngine.clearLog(context)
        val selfTest = QazErrorTelemetryRedactionEngine.runSelfTest(context)
        assertTrue(selfTest.allPassed)
        assertEquals(selfTest.vectorsTested, selfTest.vectorsClean)
        assertTrue(selfTest.persistedEventsCount >= selfTest.vectorsTested)

        val custom = QazErrorTelemetryRedactionEngine.captureError(
            context = context,
            severity = QazTelemetrySeverity.ERROR,
            component = "auth_probe",
            rawMessage = "Bearer secretXYZ987654 for dev@qaz.local at /data/user/0/com.aistudio.qazgemstone.kxmpzq/cache",
        )
        assertFalse(custom.redactedMessage.contains("secretXYZ987654"))
        assertFalse(custom.redactedMessage.contains("dev@qaz.local"))
        assertFalse(custom.redactedMessage.contains("/data/user/0/"))
        assertTrue(custom.redactionHits >= 3)
    }

    @Test
    fun qe0031To0050_bootRecoveryCertificateAndAtomicPersistenceBench_passAllChecks() {
        val persist = QazAtomicPersistenceEngine.runSelfTestAndBenchmark(context, iterations = 10)
        assertTrue(persist.corruptionRecoveryPassed)
        assertTrue(persist.rotationPassed)
        assertTrue(persist.avgWriteMicros > 0.0)

        val cert = QazBootRecoveryVerificationEngine.verifyAndSealCertificate(context, runNonDestructiveDrill = true)
        assertTrue(cert.allPassed)
        assertEquals(6, cert.passedCount)
        assertEquals(64, cert.certificateSha256.length)
        assertTrue(cert.certificateFile.isFile)
    }

    @Test
    fun qe0001To0050_cliAndPythonBridge_routeAllFiveCommandsAndAuditCleanly() {
        QazStateFlowInvariantEngine.resetHistory(context)
        listOf("qaz-qe-flow", "qaz-qe-contain", "qaz-qe-redact", "qaz-qe-boot", "qaz-qe-persist").forEach { cmd ->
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

        assertTrue(eval("qaz-qe-flow audit").output.contains("ALL INVARIANTS HEALTHY"))
        assertTrue(eval("qaz-qe-contain probe").output.contains("PASS (100% CONTAINED)"))
        assertTrue(eval("qaz-qe-redact selftest").output.contains("PASS (ZERO LEAKAGE)"))
        assertTrue(eval("qaz-qe-boot verify").output.contains("6/6 stages PASSED"))
        assertTrue(eval("qaz-qe-persist bench").output.contains("Corruption quarantine=true"))

        // Python bridge check: qaz_phase.qe_era1_audit()
        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0001–QE.0050", pyAudit["scope"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 50)
    }

    @Test
    fun qe0001To0050_era1FoundationsCard_rendersAndExecutesAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra1FoundationsCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era1_foundations_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era1_flow_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_contain_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_redact_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_boot_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_persist_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era1_output_console").performScrollTo().assertIsDisplayed()
    }
}
