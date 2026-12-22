package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.EmbeddedLlamaCppRuntime
import com.example.qaz.companion.LlamaEngineBackend
import com.example.qaz.companion.LlamaGenerateParams
import com.example.qaz.companion.LlamaGenerateStats
import com.example.qaz.companion.LlamaLoadParams
import com.example.qaz.companion.LlamaTokenCallback
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.NativeLlamaBridge
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazInferenceRuntimeMode
import com.example.qaz.companion.QazRuntimeCapabilityMatrix
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.NetworkConnectivitySnapshot
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class Phase04EmbeddedLlamaRuntimeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        QazCompanionCoordinator.setEmbeddedRuntimeForTest(null)
    }

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun buildSyntheticGgufBytes(
        architecture: String = "llama",
        name: String = "SmolLM2-360M-Instruct",
        contextLength: Int = 4096,
        fileType: Int = 15, // Q4_K_M
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun writeU32(v: Int) {
            out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
        }
        fun writeU64(v: Long) {
            out.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(v).array())
        }
        fun writeStr(s: String) {
            val bytes = s.toByteArray(Charsets.UTF_8)
            writeU64(bytes.size.toLong())
            out.write(bytes)
        }

        val kvs = listOf<() -> Unit>(
            { writeStr("general.architecture"); writeU32(8); writeStr(architecture) },
            { writeStr("general.name"); writeU32(8); writeStr(name) },
            { writeStr("$architecture.context_length"); writeU32(4); writeU32(contextLength) },
            { writeStr("general.file_type"); writeU32(4); writeU32(fileType) },
            { writeStr("tokenizer.ggml.model"); writeU32(8); writeStr("gpt2") },
            { writeStr("tokenizer.chat_template"); writeU32(8); writeStr("{% for m in messages %}<|im_start|>{{ m['role'] }}\n{{ m['content'] }}<|im_end|>\n{% endfor %}") },
        )

        out.write("GGUF".toByteArray(Charsets.US_ASCII))
        writeU32(3)
        writeU64(32L)
        writeU64(kvs.size.toLong())
        kvs.forEach { it() }
        return out.toByteArray()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun stageTestGguf(ctx: Context, fileName: String = "smollm2-360m-q4_k_m.gguf"): OfflineLlmManifest {
        val tier4 = QazTerminalHome.tierDir(ctx, IsolationTier.TIER_4_PYTHON_STORAGE).apply { mkdirs() }
        val bytes = buildSyntheticGgufBytes(name = fileName)
        val file = File(tier4, fileName).apply { writeBytes(bytes) }
        return OfflineModelInspector.inspectModelHeader(
            fileName = fileName,
            headerBytes = bytes,
            fileSizeBytes = bytes.size.toLong(),
            sha256 = sha256(bytes),
            safUri = file.absolutePath,
            sourceType = "WORKSPACE",
        ).copy(localStagedPath = file.canonicalPath)
    }

    private class FakeLlamaEngineBackend : LlamaEngineBackend {
        override val backendName: String = "Fake Embedded llama.cpp JNI"
        var available: Boolean = true
        val handleSeq = AtomicLong(100L)
        val createdHandles = mutableListOf<Long>()
        val unloadedHandles = mutableListOf<Long>()
        val destroyedHandles = mutableListOf<Long>()
        val cancelledHandles = mutableListOf<Long>()
        var lastLoadedPath: String? = null
        var lastLoadParams: LlamaLoadParams? = null
        var lastGenerateParams: LlamaGenerateParams? = null
        val slowCancelMode = AtomicBoolean(false)
        val activeCancelFlag = AtomicBoolean(false)
        var tokenByteChunks: List<ByteArray> = listOf(
            "Embedded ".toByteArray(Charsets.UTF_8),
            "OK".toByteArray(Charsets.UTF_8),
        )

        override fun isEngineAvailable(): Boolean = available

        override fun supportedAbis(): List<String> = if (available) listOf("arm64-v8a", "x86_64") else emptyList()

        override fun runtimeInfo(): String =
            if (available) "engine=llama.cpp;abi=arm64-v8a;mock=true" else "Embedded libqazllama.so unavailable"

        override fun createEngine(): Long {
            val h = handleSeq.incrementAndGet()
            createdHandles.add(h)
            return h
        }

        override fun loadModel(
            engineHandle: Long,
            canonicalModelPath: String,
            params: LlamaLoadParams,
        ): Result<String> = runCatching {
            lastLoadedPath = canonicalModelPath
            lastLoadParams = params
            canonicalModelPath.substringAfterLast('/')
        }

        override fun generateStream(
            engineHandle: Long,
            formattedPrompt: String,
            params: LlamaGenerateParams,
            onToken: LlamaTokenCallback,
        ): Result<LlamaGenerateStats> = runCatching {
            lastGenerateParams = params
            activeCancelFlag.set(false)
            val started = System.currentTimeMillis()
            var emitted = 0
            if (slowCancelMode.get()) {
                for (i in 0 until 20) {
                    if (activeCancelFlag.get()) {
                        return@runCatching LlamaGenerateStats(emitted, stoppedByCancel = true, elapsedMs = 10L)
                    }
                    if (!onToken.onTokenBytes("step$i ".toByteArray(Charsets.UTF_8))) {
                        return@runCatching LlamaGenerateStats(emitted, stoppedByCancel = true, elapsedMs = 10L)
                    }
                    emitted += 1
                    Thread.sleep(60L)
                }
            } else {
                for (chunk in tokenByteChunks) {
                    if (activeCancelFlag.get() || !onToken.onTokenBytes(chunk)) {
                        return@runCatching LlamaGenerateStats(emitted, stoppedByCancel = true, elapsedMs = 10L)
                    }
                    emitted += 1
                }
            }
            LlamaGenerateStats(
                generatedTokens = emitted,
                stoppedByCancel = false,
                elapsedMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
            )
        }

        override fun cancel(engineHandle: Long): Boolean {
            cancelledHandles.add(engineHandle)
            activeCancelFlag.set(true)
            return true
        }

        override fun unloadModel(engineHandle: Long) {
            unloadedHandles.add(engineHandle)
        }

        override fun destroyEngine(engineHandle: Long) {
            destroyedHandles.add(engineHandle)
        }
    }

    @Test
    fun unavailableNativeLibReportsGracefullyAndDoesNotFakeReadyOrSubstituteLoopback() {
        val ctx = appContext()
        val manifest = stageTestGguf(ctx, "offline-check.gguf")
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val loopbackHits = AtomicInteger(0)
        server.createContext("/") { ex ->
            loopbackHits.incrementAndGet()
            val body = """{"status":"ok"}""".toByteArray()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            // In unbuilt JVM Robolectric test runner, libqazllama.so is absent
            assertFalse(NativeLlamaBridge.isAvailable())
            val runtime = EmbeddedLlamaCppRuntime(ctx)
            val startup = runtime.startupSelfTest()
            assertFalse(startup.embeddedNativeRuntimeAvailable)
            assertFalse(runtime.isModelOpen())
            assertTrue(runtime.openModel(manifest, null, QazInferenceConfig()).isFailure)

            val state = QazCompanionUiState(
                loadedManifest = manifest,
                selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
                localServerUrl = "http://127.0.0.1:${server.address.port}",
                messages = listOf(CompanionChatEntry("u1", false, "Hello", null, 1L)),
            )
            val loadOutcome = QazCompanionCoordinator.loadRuntimeModel(ctx, state, 4_096L * 1024L * 1024L)
            assertFalse(loadOutcome.reachable)
            assertFalse(loadOutcome.nextCompanionState.isRuntimeResident)
            assertEquals(ModelRuntimeState.UNAVAILABLE, loadOutcome.nextCompanionState.runtimeState)
            // Strict non-substitution guarantee: 127.0.0.1 was NEVER touched
            assertEquals(0, loopbackHits.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun verifyCanonicalAppManagedGgufEnforcesAllSecurityGates() {
        val ctx = appContext()
        val runtime = EmbeddedLlamaCppRuntime(ctx)
        val validManifest = stageTestGguf(ctx, "valid-canonical.gguf")
        val canonicalRes = runtime.verifyCanonicalAppManagedGguf(validManifest)
        assertTrue(canonicalRes.isSuccess)

        // 1. Block content:// URIs across JNI
        assertTrue(
            runtime.verifyCanonicalAppManagedGguf(
                validManifest.copy(localStagedPath = null, safUri = "content://com.android.providers/models/1"),
            ).isFailure,
        )

        // 2. Block unregistered external path outside allowed QAZ roots
        val outside = File.createTempFile("outside_", ".gguf").apply {
            writeBytes(buildSyntheticGgufBytes())
            deleteOnExit()
        }
        assertTrue(
            runtime.verifyCanonicalAppManagedGguf(
                validManifest.copy(
                    localStagedPath = outside.canonicalPath,
                    safUri = outside.canonicalPath,
                    fileSizeBytes = outside.length(),
                ),
            ).isFailure,
        )

        // 3. Block prohibited dynamic executable filenames (.so / .dex / .jar)
        assertTrue(
            runtime.verifyCanonicalAppManagedGguf(
                validManifest.copy(fileName = "payload.so"),
            ).isFailure,
        )

        // 4. Block file-size mismatch & tampered file hash
        assertTrue(
            runtime.verifyCanonicalAppManagedGguf(
                validManifest.copy(fileSizeBytes = validManifest.fileSizeBytes + 99L),
            ).isFailure,
        )
        val tamperedFile = File(validManifest.localStagedPath!!).apply { appendText("X") }
        assertTrue(
            runtime.verifyCanonicalAppManagedGguf(
                validManifest.copy(fileSizeBytes = tamperedFile.length()),
            ).isFailure,
        )

        // 5. Block truncated <24 byte files
        val tier4 = QazTerminalHome.tierDir(ctx, IsolationTier.TIER_4_PYTHON_STORAGE).apply { mkdirs() }
        val tiny = File(tier4, "truncated.gguf").apply { writeBytes(byteArrayOf(0x47, 0x47, 0x55, 0x46)) }
        assertTrue(
            runtime.verifyCanonicalAppManagedGguf(
                validManifest.copy(localStagedPath = tiny.canonicalPath, fileSizeBytes = tiny.length()),
            ).isFailure,
        )

        // 6. Block POSIX symbolic links if supported by host FS
        val linkFile = File(tier4, "symlink_model.gguf")
        linkFile.delete()
        val symlinkCreated = runCatching {
            Files.createSymbolicLink(linkFile.toPath(), outside.toPath())
        }.isSuccess
        if (symlinkCreated) {
            try {
                assertTrue(
                    runtime.verifyCanonicalAppManagedGguf(
                        validManifest.copy(
                            fileName = "symlink_model.gguf",
                            localStagedPath = linkFile.absolutePath,
                            fileSizeBytes = outside.length(),
                        ),
                    ).isFailure,
                )
            } finally {
                linkFile.delete()
            }
        }
    }

    @Test
    fun memoryAwareContextPlannerBlocksLowRamAndLoadsWithinHeadroom() {
        val ctx = appContext()
        val manifest24Gb = stageTestGguf(ctx, "phi3-planner.gguf").copy(fileSizeBytes = 2_400L * 1024L * 1024L)
        val fitLow = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
            manifest = manifest24Gb,
            contextLength = 4096,
            availableRamBytes = 2_048L * 1024L * 1024L,
        )!!
        assertFalse(fitLow.safeToLoadNow)
        assertEquals(512L, fitLow.safetyReserveMb)
        assertTrue(fitLow.computeBufferEstimateMb > 0L)
        assertEquals(512, fitLow.recommendedMaxContext)
        assertEquals("Installed — Cannot Safely Load Now", fitLow.statusBadge)

        val smallManifest = stageTestGguf(ctx, "smol-mem-check.gguf")
        val backend = FakeLlamaEngineBackend()

        // Low free RAM (512 MB) fails KV + 512 MB reserve budget gate cleanly
        val lowRamRuntime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = backend,
            availableRamProvider = { 512L * 1024L * 1024L },
        )
        val lowOpen = lowRamRuntime.openModel(smallManifest, null, QazInferenceConfig(contextLength = 4096))
        assertTrue(lowOpen.isFailure)
        assertFalse(lowRamRuntime.isModelOpen())

        // Sufficient RAM (4096 MB) opens cleanly with clamped threads and context
        val highRamRuntime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = backend,
            availableRamProvider = { 4_096L * 1024L * 1024L },
        )
        val okOpen = highRamRuntime.openModel(smallManifest, null, QazInferenceConfig(contextLength = 4096, threads = 6))
        assertTrue(okOpen.isSuccess)
        assertTrue(highRamRuntime.isModelOpen())
        assertEquals(4, backend.lastLoadParams!!.threads)
        assertEquals(4096, backend.lastLoadParams!!.contextLength)
        highRamRuntime.closeModel()
    }

    @Test
    fun thermalAwareThreadClampingAndCriticalPauseWithOverride() {
        runBlocking {
            val ctx = appContext()
            val manifest = stageTestGguf(ctx, "thermal-check.gguf")
            val backend = FakeLlamaEngineBackend()
            var currentThermal = ThermalState.MODERATE
            var overrideThermal = false

            val runtime = EmbeddedLlamaCppRuntime(
                context = ctx,
                backend = backend,
                availableRamProvider = { 4_096L * 1024L * 1024L },
                deviceSnapshotProvider = {
                    DeviceSnapshot(
                        power = PowerThermalMetrics(
                            batteryPercent = 55,
                            chargingState = ChargingState.DISCHARGING,
                            thermalState = currentThermal,
                        ),
                    )
                },
                thermalOverrideProvider = { overrideThermal },
            )

            assertTrue(runtime.openModel(manifest, null, QazInferenceConfig(threads = 6, contextLength = 4096)).isSuccess)
            assertEquals(2, backend.lastLoadParams!!.threads)
            assertEquals(1024, backend.lastLoadParams!!.contextLength)

            val moderateChunks = runtime.generateStream("Hi", null, emptyList(), manifest, QazInferenceConfig(threads = 6, maxTokens = 512)).toList()
            assertTrue(moderateChunks.last().isDone)
            assertEquals(2, backend.lastGenerateParams!!.threads)
            assertEquals(128, backend.lastGenerateParams!!.maxTokens)

            // CRITICAL thermal pauses generation unless override is toggled on
            currentThermal = ThermalState.CRITICAL
            val criticalErr = runCatching {
                runtime.generateStream("Hi", null, emptyList(), manifest, QazInferenceConfig()).toList()
            }.exceptionOrNull()
            assertNotNull(criticalErr)
            assertTrue(criticalErr!!.message!!.contains("Paused generation", ignoreCase = true))

            overrideThermal = true
            val overriddenChunks = runtime.generateStream("Hi", null, emptyList(), manifest, QazInferenceConfig(threads = 6, maxTokens = 512)).toList()
            assertTrue(overriddenChunks.last().isDone)
            assertEquals(6, backend.lastGenerateParams!!.threads)
            runtime.closeModel()
        }
    }

    @Test
    fun utf8SplitByteStreamingMidStreamCancelAndSingleResidentSwitch() {
        runBlocking {
            val ctx = appContext()
            val manifestA = stageTestGguf(ctx, "model-a.gguf")
            val manifestB = stageTestGguf(ctx, "model-b.gguf")
            val backend = FakeLlamaEngineBackend()
            // Split 4-byte UTF-8 rocket emoji "🚀" (F0 9F 9A 80) across two BPE token chunks
            backend.tokenByteChunks = listOf(
                byteArrayOf(0xF0.toByte(), 0x9F.toByte()),
                byteArrayOf(0x9A.toByte(), 0x80.toByte()),
                " Ready".toByteArray(Charsets.UTF_8),
            )

            val runtime = EmbeddedLlamaCppRuntime(
                context = ctx,
                backend = backend,
                availableRamProvider = { 4_096L * 1024L * 1024L },
            )

            // 1. Multi-byte UTF-8 streaming without mojibake
            assertTrue(runtime.openModel(manifestA, "Model-A", QazInferenceConfig()).isSuccess)
            val chunks = runtime.generateStream("Emoji", null, emptyList(), manifestA, QazInferenceConfig()).toList()
            assertTrue(chunks.last().isDone)
            assertEquals("🚀 Ready", chunks.last().accumulatedText)
            assertFalse(chunks.last().accumulatedText.contains('\uFFFD'))

            // 2. Bounded mid-stream cancel & clean subsequent recovery
            backend.slowCancelMode.set(true)
            val slowJob = async(Dispatchers.IO) {
                runtime.generateStream("Long", null, emptyList(), manifestA, QazInferenceConfig()).toList()
            }
            delay(120)
            assertTrue(runtime.cancelGeneration(1_500L))
            val cancelEx = runCatching { slowJob.await() }.exceptionOrNull()
            assertTrue(cancelEx is CancellationException || cancelEx != null)

            backend.slowCancelMode.set(false)
            backend.tokenByteChunks = listOf("Recovered".toByteArray(Charsets.UTF_8))
            val recoveryChunks = runtime.generateStream("Retry", null, emptyList(), manifestA, QazInferenceConfig()).toList()
            assertEquals("Recovered", recoveryChunks.last().accumulatedText)

            // 3. Single resident model enforcement: opening Model B unloads & destroys Model A
            val handleA = backend.createdHandles.first()
            assertTrue(runtime.openModel(manifestB, "Model-B", QazInferenceConfig()).isSuccess)
            assertTrue(handleA in backend.unloadedHandles)
            assertTrue(handleA in backend.destroyedHandles)
            assertEquals("Model-B", runtime.activeModelIdentifier())
            assertEquals(2, backend.createdHandles.size)
            runtime.closeModel()
        }
    }

    @Test
    fun coordinatorAirplaneModeEmbeddedLifecycleAndCliBuiltinsWork() {
        val ctx = appContext()
        val manifest = stageTestGguf(ctx, "airplane-embedded.gguf")
        val backend = FakeLlamaEngineBackend().apply {
            tokenByteChunks = listOf("Offline Embedded Answer".toByteArray(Charsets.UTF_8))
        }
        val testRuntime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = backend,
            availableRamProvider = { 4_096L * 1024L * 1024L },
        )
        QazCompanionCoordinator.setEmbeddedRuntimeForTest(testRuntime)

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val loopbackHits = AtomicInteger(0)
        server.createContext("/") { ex ->
            loopbackHits.incrementAndGet()
            val body = """{"status":"ok"}""".toByteArray()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()

        try {
            val offlineSnap = DeviceSnapshot(
                connectivity = NetworkConnectivitySnapshot(hasActiveNetwork = false, transportLabel = "Airplane Mode"),
            )
            var state = QazCompanionUiState(
                loadedManifest = manifest,
                selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
                localServerUrl = "http://127.0.0.1:${server.address.port}",
                retainChatHistory = false,
            )

            // Startup self-test -> Load -> Stream Offline -> Unload -> Reload -> Self-test
            state = QazCompanionCoordinator.runStartupSelfTest(ctx, state)
            assertTrue(state.embeddedNativeAvailable)
            assertFalse(state.isRuntimeResident)

            val loaded = QazCompanionCoordinator.loadRuntimeModel(ctx, state, 4_096L * 1024L * 1024L)
            assertTrue(loaded.reachable)
            state = loaded.nextCompanionState
            assertEquals(ModelRuntimeState.RUNTIME_READY, state.runtimeState)

            val promptOut = QazCompanionCoordinator.evaluatePrompt(
                context = ctx,
                prompt = "Summarize tiers offline",
                currentState = state.copy(messages = listOf(CompanionChatEntry("u", false, "Summarize tiers offline", null, 1L))),
                activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                ptyCount = 1,
                mountedCount = 0,
                trackTitle = null,
                deviceSnapshot = offlineSnap,
            )
            assertTrue(promptOut.qazReplied)
            assertEquals("Offline Embedded Answer", promptOut.nextCompanionState.messages.last().text)
            state = promptOut.nextCompanionState

            state = QazCompanionCoordinator.unloadRuntimeModel(state)
            assertFalse(state.isRuntimeResident)
            assertFalse(testRuntime.isModelOpen())

            val reloaded = QazCompanionCoordinator.loadRuntimeModel(ctx, state, 4_096L * 1024L * 1024L)
            assertTrue(reloaded.reachable)
            val selfTest = QazCompanionCoordinator.runBridgeSelfTest(ctx, reloaded.nextCompanionState)
            assertTrue(selfTest.reachable)
            assertEquals(0, loopbackHits.get())

            // Terminal builtins for runtime mode switching and status
            val bridgeStatus = BridgeStatus(
                optInEnabled = false,
                bridgePaired = false,
                activeIdentity = "rootless",
                detail = "Test",
            )
            val embCmd = QazTerminalBuiltins.evaluate(
                ctx, "qaz-llm runtime embedded", IsolationTier.TIER_2_TERMINAL_SHELL, "SH",
                X11ServerState(), bridgeStatus, emptyList(), emptyList(), emptyList(),
            )
            assertEquals(BuiltinAction.SelectLlmRuntimeMode(QazInferenceRuntimeMode.EMBEDDED_NATIVE), embCmd.action)

            val loopCmd = QazTerminalBuiltins.evaluate(
                ctx, "qaz-llm runtime loopback", IsolationTier.TIER_2_TERMINAL_SHELL, "SH",
                X11ServerState(), bridgeStatus, emptyList(), emptyList(), emptyList(),
            )
            assertEquals(BuiltinAction.SelectLlmRuntimeMode(QazInferenceRuntimeMode.LOOPBACK_EXTERNAL), loopCmd.action)

            val statusCmd = QazTerminalBuiltins.evaluate(
                ctx, "qaz-llm status", IsolationTier.TIER_2_TERMINAL_SHELL, "SH",
                X11ServerState(), bridgeStatus, emptyList(), emptyList(), emptyList(),
            )
            assertTrue(statusCmd.output.contains("Embedded JNI"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun companionScreenDisplaysRuntimeModeSelectorAndMemoryFitBadge() {
        val manifest = OfflineLlmManifest(
            fileName = "phi-3-mini-4k-instruct-q4_k_m.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = 2_400L * 1024L * 1024L,
            sha256 = "abcdef1234567890abcdef1234567890",
            isValidHeader = true,
            ggufVersion = 3,
            architecture = "phi3",
            quantizationHint = "Q4_K_M",
            contextLength = 4096,
            statusDetail = "GGUF v3 verified",
            importedAtMs = 1L,
            safUri = "/tmp/phi3.gguf",
        )
        var pickedMode: QazInferenceRuntimeMode? = null

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = QazCompanionUiState(
                        loadedManifest = manifest,
                        modelRegistry = listOf(manifest),
                        selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
                        runtimeState = ModelRuntimeState.INDEXED,
                    ),
                    availableRamBytes = 2_048L * 1024L * 1024L,
                    onSelectRuntimeMode = { pickedMode = it },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("companion_runtime_mode_embedded").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_runtime_mode_loopback").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(QazInferenceRuntimeMode.LOOPBACK_EXTERNAL, pickedMode)

        composeTestRule.onNodeWithTag("companion_runtime_state_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_inspector_disclosure").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("companion_runtime_suite_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("companion_compat_report").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Reserve 512 MB · Rec Ctx=512", substring = true).assertIsDisplayed()
    }
}
