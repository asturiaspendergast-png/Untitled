package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazAiResourceAndThermalGuard
import com.example.qaz.companion.QazDeviceResourceSnapshot
import com.example.qaz.companion.QazModelLoadDecision
import com.example.qaz.companion.QazThermalState
import com.example.qaz.contracts.QazPythonBackendKind
import com.example.qaz.contracts.QazPythonExecutionRequest
import com.example.qaz.engines.AndroidQazPythonRuntimeProvider
import com.example.qaz.engines.QazExecutionSessionManager
import com.example.qaz.engines.QazIdeToolchainAndTestRunner
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazTestCaseStatus
import com.example.qaz.engines.VisualizerPowerTier
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave3And4AiPythonIdeAndMediaPolishTest {

    private lateinit var context: Context
    private lateinit var workspaceDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazExecutionSessionManager.resetForTest()
        workspaceDir = File(context.cacheDir, "qaz_wave34_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        QazExecutionSessionManager.resetForTest()
        workspaceDir.deleteRecursively()
    }

    @Test
    fun androidPythonRuntimeProviderDisclosesSubsetHonestlyAndExecutesCode() {
        val provider = AndroidQazPythonRuntimeProvider()
        val caps = provider.inspectCapabilities()
        assertEquals(QazPythonBackendKind.QAZ_COMPATIBILITY_SUBSET, caps.backendKind)
        assertFalse("Must not claim real CPython", caps.backendKind.isRealCPython)
        assertFalse("Must not claim pip wheel support", caps.supportsPipWheels)
        assertFalse("Must not claim native C extensions", caps.supportsNativeCExtensions)
        assertTrue(caps.supportedModules.contains("math"))

        val res = provider.execute(
            QazPythonExecutionRequest(
                code = "x = 6 * 7\nprint(x)",
                workspacePath = workspaceDir.absolutePath,
            ),
        )
        assertEquals(0, res.exitCode)
        assertFalse(res.isRealCPython)
        assertTrue(res.stdout.contains("42"))
    }

    @Test
    fun aiResourceAndThermalGuardEvaluatesNativeRuntimeRamAndThermalBudgets() {
        val missingNative = QazDeviceResourceSnapshot(
            availableRamMb = 4096L,
            totalRamMb = 8192L,
            lowMemoryFlag = false,
            thermalState = QazThermalState.NOMINAL,
            nativeLlamaAvailable = false,
            deviceAbis = listOf("arm64-v8a"),
        )
        val blockedNative = QazAiResourceAndThermalGuard.evaluateModelLoadBudget(
            modelSizeBytes = 1_000_000_000L,
            snapshot = missingNative,
        )
        assertEquals(QazModelLoadDecision.BLOCKED_NATIVE_RUNTIME_UNAVAILABLE, blockedNative.decision)
        assertFalse(blockedNative.decision.canLoad)

        val hotDevice = missingNative.copy(nativeLlamaAvailable = true, thermalState = QazThermalState.SEVERE)
        val blockedThermal = QazAiResourceAndThermalGuard.evaluateModelLoadBudget(
            modelSizeBytes = 1_000_000_000L,
            snapshot = hotDevice,
        )
        assertEquals(QazModelLoadDecision.BLOCKED_THERMAL_CRITICAL, blockedThermal.decision)

        val lowRamDevice = missingNative.copy(nativeLlamaAvailable = true, availableRamMb = 1024L)
        val blockedRam = QazAiResourceAndThermalGuard.evaluateModelLoadBudget(
            modelSizeBytes = 2_000_000_000L,
            snapshot = lowRamDevice,
        )
        assertEquals(QazModelLoadDecision.BLOCKED_LOW_MEMORY, blockedRam.decision)

        val warmDevice = missingNative.copy(nativeLlamaAvailable = true, thermalState = QazThermalState.MODERATE)
        val throttled = QazAiResourceAndThermalGuard.evaluateModelLoadBudget(
            modelSizeBytes = 800_000_000L,
            requestedContextLength = 4096,
            requestedThreads = 6,
            snapshot = warmDevice,
        )
        assertEquals(QazModelLoadDecision.THROTTLED_REDUCE_CONTEXT, throttled.decision)
        assertTrue(throttled.decision.canLoad)
        assertTrue(throttled.recommendedContextLength <= 1024)
        assertTrue(throttled.recommendedThreads <= 2)

        val healthyDevice = missingNative.copy(nativeLlamaAvailable = true, availableRamMb = 4096L)
        val ready = QazAiResourceAndThermalGuard.evaluateModelLoadBudget(
            modelSizeBytes = 800_000_000L,
            requestedContextLength = 2048,
            requestedThreads = 4,
            snapshot = healthyDevice,
        )
        assertEquals(QazModelLoadDecision.READY, ready.decision)
        assertTrue(ready.decision.canLoad)
    }

    @Test
    fun ideToolchainMatrixIsHonestAndWorkspaceTestRunnerExecutesChecksCleanly() {
        val matrix = QazIdeToolchainAndTestRunner.languageCapabilityMatrix()
        val kotlinRow = matrix.first { it.languageId == "kotlin_java" }
        val cppRow = matrix.first { it.languageId == "cpp" }
        val pyRow = matrix.first { it.languageId == "python" }
        assertFalse(kotlinRow.canExecuteLocally)
        assertFalse(kotlinRow.hasLspServer)
        assertFalse(cppRow.canExecuteLocally)
        assertFalse(cppRow.hasDapDebugger)
        assertTrue(pyRow.canExecuteLocally)

        // Seed workspace with 1 passing python test, 1 valid JSON, and 1 malformed JSON
        File(workspaceDir, "test_sample.py").writeText("total = 10 + 15\nprint(total)\n")
        File(workspaceDir, "valid_config.json").writeText("""{"name":"qaz","ok":true}""")
        File(workspaceDir, "broken_config.json").writeText("""{"name": """)

        val report = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(workspaceDir)
        assertEquals(4, report.totalDiscovered) // py + 2 json + static hardening
        assertEquals(3, report.passedCount)
        assertEquals(1, report.failedCount)
        assertEquals(
            QazTestCaseStatus.FAILED,
            report.results.first { it.filePath == "broken_config.json" }.status,
        )
        assertTrue(
            "Session must close after IDE workspace checks complete",
            QazExecutionSessionManager.listSessions(activeOnly = true).isEmpty(),
        )
    }

    @Test
    fun mediaEngineVisualizerPowerTiersAndM3uImportWorkEndToEnd() {
        val engine = QazMediaEngine(context)
        engine.clearCustomTracks()

        engine.setVisualizerPowerTier(VisualizerPowerTier.REDUCED_MOTION)
        assertEquals(VisualizerPowerTier.REDUCED_MOTION, engine.state.value.visualizerPowerTier)
        engine.setVisualizerPowerTier(VisualizerPowerTier.ECO_24FPS)
        assertEquals(VisualizerPowerTier.ECO_24FPS, engine.state.value.visualizerPowerTier)

        val m3u = """
            #EXTM3U
            #EXTINF:142,QAZ Artist - Test M3U Track
            content://com.example.qaz.test.provider/audio/m3u_track.ogg
        """.trimIndent()
        val imported = engine.importM3uContent(m3u, "studio_mix.m3u8")
        assertEquals(1, imported)
        assertTrue(engine.state.value.playlist.any { it.title == "Test M3U Track" })

        engine.clearCustomTracks()
        engine.shutdown()
    }
}
