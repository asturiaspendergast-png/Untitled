package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazApkSizeAbiR8AuditEngine
import com.example.qaz.engines.QazCodeHygieneAndScriptGuardEngine
import com.example.qaz.engines.QazComposeRecompositionAuditEngine
import com.example.qaz.engines.QazFailClosedPreflightCiEngine
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazStartupFrameMemoryBenchEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra10Part1BenchAndPreflightTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun qe0901To0910PerfBenchAuditAndCliPass() {
        assertNotNull(QazCommandRegistry.find("qaz-qe-perfbench"))
        val rep = QazStartupFrameMemoryBenchEngine.runPerfBenchAudit()
        assertTrue(rep.allPassed)
        assertTrue(rep.invalidInputRejected)
        assertTrue(rep.regressionDetected)
        assertTrue(rep.heapMaxMb >= 1L)

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-qe-perfbench",
            listOf("qaz-qe-perfbench", "audit"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS"))
    }

    @Test
    fun qe0911To0920ComposeRecompositionAuditPasses() {
        assertNotNull(QazCommandRegistry.find("qaz-qe-composeperf"))
        val rep = QazComposeRecompositionAuditEngine.runComposePerfAudit()
        assertTrue(rep.allPassed)
        assertTrue(rep.zeroIdleSpinVerified)
        assertTrue(rep.stormDetected)

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-qe-composeperf",
            listOf("qaz-qe-composeperf"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.output.contains("PASS"))
    }

    @Test
    fun qe0921To0930CodeHygieneAndScriptGuardPasses() {
        assertNotNull(QazCommandRegistry.find("qaz-qe-hygiene"))
        val rep = QazCodeHygieneAndScriptGuardEngine.runCodeHygieneAudit()
        assertTrue(rep.allPassed)
        assertTrue(rep.strictScriptVerified)
        assertTrue(rep.unsafeScriptBlocked)
        assertTrue(rep.dclCallBlocked)
        assertTrue(rep.hardcodedKeyBlocked)

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-qe-hygiene",
            listOf("qaz-qe-hygiene"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.output.contains("PASS"))
    }

    @Test
    fun qe0931To0940ApkSizeAbiR8AuditPasses() {
        assertNotNull(QazCommandRegistry.find("qaz-qe-apkaudit"))
        val rep = QazApkSizeAbiR8AuditEngine.runApkSizeAbiR8Audit()
        assertTrue(rep.allPassed)
        assertEquals(QazApkSizeAbiR8AuditEngine.EXPECTED_APPLICATION_ID, rep.applicationId)
        assertTrue(rep.cleanAabVerified)
        assertTrue(rep.bundledWeightsBlocked)
        assertTrue(rep.oversizeArtifactBlocked)

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-qe-apkaudit",
            listOf("qaz-qe-apkaudit"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.output.contains("PASS"))
    }

    @Test
    fun qe0941To0950FailClosedPreflightAndPythonBridgePass() {
        assertNotNull(QazCommandRegistry.find("qaz-qe-preflight"))
        val rep = QazFailClosedPreflightCiEngine.runPreflightAudit()
        assertTrue(rep.allPassed)
        assertTrue(rep.liveBaselinePassed)
        assertEquals(5, rep.negativeFixturesBlockedCount)

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-qe-preflight",
            listOf("qaz-qe-preflight"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.output.contains("5/5 NEGATIVE FIXTURES BLOCKED"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era10_part1_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
    }
}
