package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazPythonBackendKind
import com.example.qaz.contracts.QazPythonExecutionRequest
import com.example.qaz.engines.AndroidQazPythonRuntimeProvider
import com.example.qaz.engines.QazGovernorProfile
import com.example.qaz.engines.QazPerformanceBenchmarkHarness
import com.example.qaz.engines.QazThermalAndFrameGovernor
import com.example.qaz.engines.QazToolActionKind
import com.example.qaz.engines.QazToolExecutionStatus
import com.example.qaz.engines.QazToolRequest
import com.example.qaz.engines.QazUnifiedToolBroker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave14ToolBrokerPythonContractAndThermalBenchTest {

    @Test
    fun unifiedToolBrokerRequiresSingleUseApprovalTokenAndBlocksL1AndTraversal() {
        QazUnifiedToolBroker.resetForTest()
        val workspace = createTempDirectory("qaz_wave14_broker_").toFile()
        try {
            // Path traversal must fail closed immediately
            val escapeDecision = QazUnifiedToolBroker.submit(
                QazToolRequest(
                    action = QazToolActionKind.APPLY_PATCH,
                    workspaceRoot = workspace,
                    relativeTargetPath = "../outside.txt",
                    proposedContent = "bad",
                ),
            )
            assertEquals(QazToolExecutionStatus.DENIED_OUT_OF_SCOPE, escapeDecision.status)

            // Valid mutation must stage PENDING_APPROVAL without modifying disk
            val staged = QazUnifiedToolBroker.submit(
                QazToolRequest(
                    action = QazToolActionKind.APPLY_PATCH,
                    workspaceRoot = workspace,
                    relativeTargetPath = "hello.txt",
                    proposedContent = "approved line\n",
                ),
            )
            assertEquals(QazToolExecutionStatus.PENDING_APPROVAL, staged.status)
            assertNotNull(staged.approvalToken)
            assertNotNull(staged.dryRunDiffPreview)
            assertFalse("File must NOT exist on disk prior to user approval", File(workspace, "hello.txt").exists())

            // Wrong token must fail closed
            val badApprove = QazUnifiedToolBroker.approveAndExecute(staged.requestId, "wrong-token")
            assertEquals(QazToolExecutionStatus.DENIED_UNAPPROVED, badApprove.status)
            assertFalse(File(workspace, "hello.txt").exists())

            val token = requireNotNull(staged.approvalToken)

            // Exact single-use token executes mutation
            val goodApprove = QazUnifiedToolBroker.approveAndExecute(staged.requestId, token)
            assertEquals(QazToolExecutionStatus.EXECUTED, goodApprove.status)
            assertEquals("approved line\n", File(workspace, "hello.txt").readText())

            // Replay of consumed token must fail closed
            val replay = QazUnifiedToolBroker.approveAndExecute(staged.requestId, token)
            assertEquals(QazToolExecutionStatus.DENIED_UNAPPROVED, replay.status)
        } finally {
            QazUnifiedToolBroker.resetForTest()
            workspace.deleteRecursively()
        }
    }

    @Test
    fun androidPythonRuntimeProviderDisclosesHonestSubsetContractAndExecutesSmokeCode() {
        val provider = AndroidQazPythonRuntimeProvider()
        val caps = provider.inspectCapabilities()
        assertEquals(QazPythonBackendKind.QAZ_COMPATIBILITY_SUBSET, caps.backendKind)
        assertFalse(caps.backendKind.isRealCPython)
        assertFalse(caps.supportsPipWheels)
        assertFalse(caps.supportsNativeCExtensions)
        assertTrue(caps.limitations.isNotEmpty())

        val ws = createTempDirectory("qaz_wave14_py_").toFile()
        try {
            val res = provider.execute(
                QazPythonExecutionRequest(
                    code = "import math\nprint(int(math.sqrt(144)))",
                    workspacePath = ws.absolutePath,
                    timeoutMs = 2_000L,
                ),
            )
            assertEquals(0, res.exitCode)
            assertFalse(res.isRealCPython)
            assertTrue(res.stdout.trim().contains("12"))
        } finally {
            ws.deleteRecursively()
        }
    }

    @Test
    fun thermalGovernorAdaptsBudgetsAndPerformanceHarnessProducesMetrics() {
        QazThermalAndFrameGovernor.reset()
        val rescue = QazThermalAndFrameGovernor.evaluateAndApply(
            batteryPercent = 8,
            isCharging = false,
            thermalLevel = 4,
            observedFrameMs = 45.0,
        )
        assertEquals(QazGovernorProfile.CRITICAL_RESCUE, rescue.profile)
        assertEquals(0, rescue.glassBlurRadiusDp)
        assertEquals(0, rescue.visualizerFpsCap)
        assertEquals(1, rescue.aiInferenceThreads)
        assertTrue(rescue.reducedMotionEnforced)

        val optimal = QazThermalAndFrameGovernor.evaluateAndApply(
            batteryPercent = 92,
            isCharging = true,
            thermalLevel = 0,
            observedFrameMs = 10.0,
        )
        assertEquals(QazGovernorProfile.OPTIMAL, optimal.profile)
        assertEquals(4, optimal.aiInferenceThreads)

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val run = QazPerformanceBenchmarkHarness.runBenchmarks(context, exportToTier3 = false)
        assertEquals(4, run.metrics.size)
        assertTrue(run.totalDurationMs >= 0.0)
        QazThermalAndFrameGovernor.reset()
    }
}
