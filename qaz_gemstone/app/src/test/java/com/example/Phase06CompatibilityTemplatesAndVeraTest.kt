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
import com.example.qaz.companion.ModelBenchmarkResult
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.companion.QazChatTemplateFormatter
import com.example.qaz.companion.QazCompanionRecordsStore
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazInferenceRuntimeMode
import com.example.qaz.companion.QazModelBenchmarkRunner
import com.example.qaz.companion.QazPersonaCatalog
import com.example.qaz.companion.QazPromptComposer
import com.example.qaz.companion.QazRuntimeCapabilityMatrix
import com.example.qaz.companion.QazRuntimeTroubleshooting
import com.example.qaz.companion.RuntimeCompatibilityStatus
import com.example.qaz.companion.RuntimeRecoveryAction
import com.example.qaz.companion.StarterModelCatalog
import com.example.qaz.companion.TelemetryContextPolicy
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class Phase06CompatibilityTemplatesAndVeraTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        QazCompanionCoordinator.setEmbeddedRuntimeForTest(null)
    }

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun buildSyntheticGgufBytes(
        architecture: String,
        name: String,
        contextLength: Int,
        fileType: Int,
        trailingSalt: Byte = 0x2A,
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
        )

        out.write("GGUF".toByteArray(Charsets.US_ASCII))
        writeU32(3)
        writeU64(16L)
        writeU64(kvs.size.toLong())
        kvs.forEach { it() }
        out.write(ByteArray(256) { trailingSalt })
        return out.toByteArray()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun stageTestGguf(
        ctx: Context,
        fileName: String,
        architecture: String,
        displayName: String,
        contextLength: Int,
        fileType: Int,
        trailingSalt: Byte = 0x2A,
    ): OfflineLlmManifest {
        val tier4 = QazTerminalHome.tierDir(ctx, IsolationTier.TIER_4_PYTHON_STORAGE).apply { mkdirs() }
        val bytes = buildSyntheticGgufBytes(
            architecture = architecture,
            name = displayName,
            contextLength = contextLength,
            fileType = fileType,
            trailingSalt = trailingSalt,
        )
        val file = File(tier4, fileName).apply { writeBytes(bytes) }
        return OfflineModelInspector.inspectModelHeader(
            fileName = fileName,
            headerBytes = bytes,
            fileSizeBytes = bytes.size.toLong(),
            sha256 = sha256(bytes),
            safUri = file.absolutePath,
            sourceType = "FOUNDRY",
        ).copy(
            localStagedPath = file.canonicalPath,
            integrityStale = false,
            lastVerifiedAtMs = System.currentTimeMillis(),
            fileLastModifiedMs = file.lastModified(),
        )
    }

    private class Phase06FakeBackend : LlamaEngineBackend {
        override val backendName: String = "Fake llama.cpp Phase06"
        val handleSeq = AtomicLong(200L)
        val activeResidentCount = AtomicInteger(0)
        val maxSimultaneousResident = AtomicInteger(0)
        val unloadCalls = AtomicInteger(0)
        var lastFormattedPrompt: String = ""
        var rawTokenOutput: ByteArray = "Verified reply".toByteArray(Charsets.UTF_8)

        override fun isEngineAvailable(): Boolean = true
        override fun supportedAbis(): List<String> = listOf("arm64-v8a", "x86_64")
        override fun runtimeInfo(): String = "engine=llama.cpp;abi=arm64-v8a;phase06_fake=true"

        override fun createEngine(): Long = handleSeq.incrementAndGet()

        override fun loadModel(
            engineHandle: Long,
            canonicalModelPath: String,
            params: LlamaLoadParams,
        ): Result<String> = runCatching {
            val active = activeResidentCount.incrementAndGet()
            maxSimultaneousResident.updateAndGet { prev -> maxOf(prev, active) }
            Thread.sleep(5L)
            canonicalModelPath.substringAfterLast('/')
        }

        override fun generateStream(
            engineHandle: Long,
            formattedPrompt: String,
            params: LlamaGenerateParams,
            onToken: LlamaTokenCallback,
        ): Result<LlamaGenerateStats> = runCatching {
            lastFormattedPrompt = formattedPrompt
            Thread.sleep(6L)
            onToken.onTokenBytes(rawTokenOutput)
            LlamaGenerateStats(generatedTokens = 6, stoppedByCancel = false, elapsedMs = 8L)
        }

        override fun cancel(engineHandle: Long): Boolean = true

        override fun unloadModel(engineHandle: Long) {
            unloadCalls.incrementAndGet()
            activeResidentCount.updateAndGet { (it - 1).coerceAtLeast(0) }
        }

        override fun destroyEngine(engineHandle: Long) = Unit
    }

    @Test
    fun starterProfilesMatchCatalogAndKeepPhi3ContextDeviceBounded() {
        val ctx = appContext()
        val catalog = StarterModelCatalog.loadBundled(ctx)
        assertEquals(3, catalog.models.size)

        val profiles = QazRuntimeCapabilityMatrix.KNOWN_GOOD_TEST_PROFILES
        assertEquals(3, profiles.size)

        val smol = profiles[0]
        assertEquals("smollm2-360m-instruct-q8_0.gguf", smol.expectedFileName)
        assertEquals("Q8_0", smol.quantization)
        assertEquals(386, smol.approxSizeMb)
        assertEquals(PromptTemplateFamily.CHATML, smol.recommendedTemplate)
        assertEquals(2048, smol.deviceDefaultContext)
        assertEquals(8192, smol.modelCardMaxContext)

        val tiny = profiles[1]
        assertEquals("TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf", tiny.expectedFileName)
        assertEquals("Q3_K_M", tiny.quantization)
        assertEquals(548, tiny.approxSizeMb)
        assertEquals(PromptTemplateFamily.TINYLLAMA_ZEPHYR, tiny.recommendedTemplate)
        assertTrue(tiny.notes.contains("TensorBlock", ignoreCase = true))

        val phi3 = profiles[2]
        assertEquals("Phi-3-mini-4k-instruct-q4.gguf", phi3.expectedFileName)
        assertEquals("Q4_K_M", phi3.quantization)
        assertEquals(2200, phi3.approxSizeMb)
        assertEquals("MIT", phi3.license)
        assertEquals(PromptTemplateFamily.PHI3, phi3.recommendedTemplate)
        assertEquals(2048, phi3.deviceDefaultContext)
        assertEquals(4096, phi3.modelCardMaxContext)

        // Phi-3 4K context must stay capped at 2048 on ~4 GB available RAM phones,
        // and only permit 4096 when RAM headroom approves it (Roadmap 090).
        val phi3Manifest = OfflineLlmManifest(
            fileName = "Phi-3-mini-4k-instruct-q4.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = 2_393_232_672L,
            sha256 = "a".repeat(64),
            isValidHeader = true,
            architecture = "phi3",
            contextLength = 4096,
            quantizationHint = "Q4_K_M",
            statusDetail = "GGUF v3",
            importedAtMs = 1L,
            safUri = "/models/Phi-3-mini-4k-instruct-q4.gguf",
        )
        assertEquals(
            2048,
            QazRuntimeCapabilityMatrix.resolveDeviceBoundedContext(
                requested = 4096,
                manifest = phi3Manifest,
                availableRamBytes = 4_000L * 1024L * 1024L,
            ),
        )
        assertEquals(
            4096,
            QazRuntimeCapabilityMatrix.resolveDeviceBoundedContext(
                requested = 4096,
                manifest = phi3Manifest,
                availableRamBytes = 6_000L * 1024L * 1024L,
            ),
        )
    }

    @Test
    fun unknownModelFailsClosedWithoutGuessingPhi3AndAllThreeTemplatesSmokeGenerateCleanly() {
        val ctx = appContext()
        val backend = Phase06FakeBackend()
        val runtime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = backend,
            availableRamProvider = { 6_000L * 1024L * 1024L },
        )

        // Roadmap 091: unknown model MUST return UNRESOLVED, never PHI3, and fail closed
        val unknownManifest = stageTestGguf(
            ctx = ctx,
            fileName = "mystery-weights-v1.gguf",
            architecture = "custom_unknown",
            displayName = "MysteryModel",
            contextLength = 2048,
            fileType = 7,
        )
        assertEquals(
            PromptTemplateFamily.UNRESOLVED,
            QazChatTemplateFormatter.resolveTemplate(PromptTemplateFamily.AUTO, unknownManifest, null),
        )
        runBlocking {
            assertTrue(runtime.openModel(unknownManifest, null, QazInferenceConfig()).isSuccess)
            val err = runCatching {
                runtime.generateStream("Hi", "Sys", emptyList(), unknownManifest, QazInferenceConfig()).toList()
            }.exceptionOrNull()
            assertNotNull(err)
            assertTrue(err!!.message!!.contains("unresolved", ignoreCase = true))
            runtime.closeModel()
        }

        // Roadmap 088 & 092: Golden format & generation smoke check per catalog row (no leaked stop markers)
        val cases = listOf(
            Triple(
                stageTestGguf(ctx, "smollm2-360m-instruct-q8_0.gguf", "llama", "SmolLM2-360M-Instruct", 8192, 7),
                PromptTemplateFamily.CHATML,
                "Smol answer<|im_end|>leaked",
            ),
            Triple(
                stageTestGguf(ctx, "TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf", "llama", "TinyLlama-1.1B-Chat-v1.0", 2048, 11),
                PromptTemplateFamily.TINYLLAMA_ZEPHYR,
                "Zephyr answer</s><|user|>leaked",
            ),
            Triple(
                stageTestGguf(ctx, "Phi-3-mini-4k-instruct-q4.gguf", "phi3", "Phi-3-mini-4k-instruct", 4096, 15),
                PromptTemplateFamily.PHI3,
                "Phi3 answer<|end|>leaked",
            ),
        )

        runBlocking {
            cases.forEach { (manifest, expectedFamily, rawReply) ->
                val resolved = QazChatTemplateFormatter.resolveTemplate(PromptTemplateFamily.AUTO, manifest, null)
                assertEquals(expectedFamily, resolved)

                backend.rawTokenOutput = rawReply.toByteArray(Charsets.UTF_8)
                assertTrue(runtime.openModel(manifest, manifest.fileName, QazInferenceConfig.SAFE_FIRST_RUN_PRESET).isSuccess)
                val chunks = runtime.generateStream(
                    prompt = "Ping",
                    systemContext = "Offline sys",
                    history = emptyList(),
                    manifest = manifest,
                    config = QazInferenceConfig.SAFE_FIRST_RUN_PRESET,
                ).toList()

                val formatted = backend.lastFormattedPrompt
                when (expectedFamily) {
                    PromptTemplateFamily.CHATML -> {
                        assertTrue(formatted.contains("<|im_start|>system"))
                        assertTrue(formatted.contains("<|im_end|>"))
                        assertEquals("Smol answer", chunks.last().accumulatedText)
                    }
                    PromptTemplateFamily.TINYLLAMA_ZEPHYR -> {
                        assertTrue(formatted.startsWith("<|system|>\nOffline sys</s>\n"))
                        assertTrue(formatted.endsWith("<|user|>\nPing</s>\n<|assistant|>\n"))
                        assertEquals("Zephyr answer", chunks.last().accumulatedText)
                    }
                    PromptTemplateFamily.PHI3 -> {
                        assertTrue(formatted.startsWith("<|system|>\nOffline sys<|end|>\n"))
                        assertTrue(formatted.endsWith("<|user|>\nPing<|end|>\n<|assistant|>\n"))
                        assertEquals("Phi3 answer", chunks.last().accumulatedText)
                    }
                    else -> error("Unexpected template $expectedFamily")
                }
                assertFalse(chunks.last().accumulatedText.contains("<|im_end|>"))
                assertFalse(chunks.last().accumulatedText.contains("</s>"))
                assertFalse(chunks.last().accumulatedText.contains("<|end|>"))
                runtime.closeModel()
            }
        }
    }

    @Test
    fun safeFirstRunPresetPersonasSeparationAndPrivatePromptLoggingWork() {
        val ctx = appContext()
        QazCompanionRecordsStore.wipeAllLocalCompanionRecords(ctx)

        // Roadmap 093: SAFE_FIRST_RUN_PRESET values & coordinator reset
        val preset = QazInferenceConfig.SAFE_FIRST_RUN_PRESET
        assertEquals(0.7f, preset.temperature, 0.001f)
        assertEquals(256, preset.maxTokens)
        assertEquals(2048, preset.contextLength)
        assertTrue(preset.isSafeFirstRunPreset)

        val customState = QazCompanionUiState(
            inferenceConfig = QazInferenceConfig(temperature = 1.0f, maxTokens = 512, contextLength = 4096),
        )
        assertFalse(customState.inferenceConfig.isSafeFirstRunPreset)
        val resetState = QazCompanionCoordinator.resetToSafeInferencePreset(customState)
        assertTrue(resetState.inferenceConfig.isSafeFirstRunPreset)
        assertEquals(2048, resetState.inferenceConfig.contextLength)

        // Roadmap 094 & 095: QAZ vs Vera Bishop system prompts separated cleanly from GGUF file
        val smol = stageTestGguf(ctx, "smollm2-360m-instruct-q8_0.gguf", "llama", "SmolLM2-360M-Instruct", 2048, 7)
        val ggufFile = File(smol.localStagedPath!!)
        val originalBytesSha = sha256(ggufFile.readBytes())

        val qazPrompt = QazPromptComposer.compose(
            personaId = QazPersonaCatalog.ID_QAZ,
            customSystemPrompt = "",
            includeSystemAwareness = true,
            telemetryPolicy = TelemetryContextPolicy(),
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            manifest = smol,
            deviceSnapshot = null,
            activeRouteName = "Desktop",
            recentTerminalTail = null,
            docMatches = emptyList(),
            history = emptyList(),
            userPrompt = "who are you",
            maxContextTokens = 2048,
        )
        val veraPrompt = QazPromptComposer.compose(
            personaId = QazPersonaCatalog.ID_VERA_BISHOP,
            customSystemPrompt = "",
            includeSystemAwareness = true,
            telemetryPolicy = TelemetryContextPolicy(),
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            manifest = smol,
            deviceSnapshot = null,
            activeRouteName = "Desktop",
            recentTerminalTail = null,
            docMatches = emptyList(),
            history = emptyList(),
            userPrompt = "who are you",
            maxContextTokens = 2048,
        )
        assertTrue(qazPrompt.combinedSystemContext.contains("You are QAZ"))
        assertFalse(qazPrompt.combinedSystemContext.contains("Vera Bishop"))
        assertTrue(veraPrompt.combinedSystemContext.contains("You are Vera Bishop"))
        assertFalse(veraPrompt.combinedSystemContext.contains("You are QAZ"))

        val qazPersonaState = QazCompanionUiState(
            loadedManifest = smol,
            activePersonaId = QazPersonaCatalog.ID_QAZ,
            retainChatHistory = false,
            assetRecordSummary = QazCompanionRecordsStore.syncSeparateRecords(ctx, listOf(smol), QazPersonaCatalog.ID_QAZ),
        )
        val qazIdentity = QazCompanionCoordinator.evaluatePrompt(
            context = ctx,
            prompt = "who are you",
            currentState = qazPersonaState,
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            ptyCount = 0,
            mountedCount = 0,
            trackTitle = null,
        )
        assertEquals("QAZ", qazIdentity.nextCompanionState.messages.last().personaName)

        val veraPersonaState = qazIdentity.nextCompanionState.copy(
            activePersonaId = QazPersonaCatalog.ID_VERA_BISHOP,
            assetRecordSummary = QazCompanionRecordsStore.syncSeparateRecords(ctx, listOf(smol), QazPersonaCatalog.ID_VERA_BISHOP),
        )
        val veraIdentity = QazCompanionCoordinator.evaluatePrompt(
            context = ctx,
            prompt = "who are you",
            currentState = veraPersonaState,
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            ptyCount = 0,
            mountedCount = 0,
            trackTitle = null,
        )
        assertEquals("Vera Bishop", veraIdentity.nextCompanionState.messages.last().personaName)
        assertTrue(veraIdentity.nextCompanionState.messages.last().text.contains("Vera Bishop"))
        assertEquals(originalBytesSha, sha256(ggufFile.readBytes()))

        // Roadmap 096: Prompt text logging redacted by default unless user explicitly opts in
        val baseRunState = QazCompanionUiState(
            loadedManifest = smol,
            retainChatHistory = false,
            logPromptTextOptIn = false,
        )
        val redactedRes = QazCompanionCoordinator.evaluatePrompt(
            context = ctx,
            prompt = "SECRET_PROMPT_DO_NOT_SAVE",
            currentState = baseRunState,
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            ptyCount = 0,
            mountedCount = 0,
            trackTitle = null,
        )
        val redactedLogs = QazCompanionRecordsStore.loadInferenceLogs(ctx)
        assertTrue(redactedLogs.isNotEmpty())
        assertNull(redactedLogs.first().promptPreview)

        val optInRes = QazCompanionCoordinator.evaluatePrompt(
            context = ctx,
            prompt = "ALLOWED_PROMPT_PREVIEW",
            currentState = redactedRes.nextCompanionState.copy(logPromptTextOptIn = true),
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            ptyCount = 0,
            mountedCount = 0,
            trackTitle = null,
        )
        val optInLogs = QazCompanionRecordsStore.loadInferenceLogs(ctx)
        assertEquals("ALLOWED_PROMPT_PREVIEW", optInLogs.first().promptPreview)
        assertTrue(optInRes.qazReplied)
    }

    @Test
    fun benchmarkRunnerMeasuresHardwareMetricsAndTroubleshooterMapsEveryStage() {
        val ctx = appContext()
        QazCompanionRecordsStore.wipeAllLocalCompanionRecords(ctx)

        val smol = stageTestGguf(ctx, "smollm2-360m-instruct-q8_0.gguf", "llama", "SmolLM2-360M-Instruct", 2048, 7)
        val backend = Phase06FakeBackend()
        val runtime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = backend,
            availableRamProvider = { 4_096L * 1024L * 1024L },
        )
        QazCompanionCoordinator.setEmbeddedRuntimeForTest(runtime)

        // Roadmap 097: Genuine benchmark metrics persisted per model
        runBlocking {
            val initialState = QazCompanionUiState(
                loadedManifest = smol,
                modelRegistry = listOf(smol),
                selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
            )
            val (benchResult, nextState) = QazCompanionCoordinator.runModelBenchmark(
                context = ctx,
                currentState = initialState,
                availableRamBytes = 4_096L * 1024L * 1024L,
            )
            val bench = benchResult.getOrThrow()
            assertTrue(bench.isDeviceSpecificMeasurement)
            assertTrue(bench.loadTimeMs >= 1L)
            assertTrue(bench.firstTokenDelayMs >= 1L)
            assertTrue(bench.tokensPerSec > 0f)
            assertTrue(bench.peakAppMemoryMb >= 1L)
            assertTrue(bench.thermalTrend.isNotBlank())
            assertEquals(1, nextState.benchmarks.size)
            assertEquals(1, QazCompanionRecordsStore.loadBenchmarks(ctx).size)

            // Unresolved template refuses benchmark cleanly
            val unknown = stageTestGguf(ctx, "mystery.gguf", "mystery_arch", "Mystery", 2048, 7)
            val failBench = QazModelBenchmarkRunner.runDeviceBenchmark(
                context = ctx,
                manifest = unknown,
                runtime = runtime,
                config = QazInferenceConfig(),
                availableRamBytes = 4_096L * 1024L * 1024L,
            )
            assertTrue(failBench.isFailure)
        }

        // Roadmap 098: Troubleshooting stage identification & recovery CTA mapping
        val noModelDiag = QazRuntimeTroubleshooting.diagnose(QazCompanionUiState(), 4_096L * 1024L * 1024L)
        assertEquals(RuntimeRecoveryAction.OPEN_FOUNDRY, noModelDiag.recommendedAction)
        assertEquals(7, noModelDiag.stageExplanations.size)

        val staleDiag = QazRuntimeTroubleshooting.diagnose(
            QazCompanionUiState(loadedManifest = smol.copy(integrityStale = true)),
            4_096L * 1024L * 1024L,
        )
        assertEquals("Verified", staleDiag.blockedStageName)
        assertEquals(RuntimeRecoveryAction.RECHECK_INTEGRITY, staleDiag.recommendedAction)

        val unknownManifest = stageTestGguf(ctx, "unknown-tpl.gguf", "custom_arch", "Unknown", 2048, 7)
        val tplDiag = QazRuntimeTroubleshooting.diagnose(
            QazCompanionUiState(loadedManifest = unknownManifest),
            4_096L * 1024L * 1024L,
        )
        assertEquals("Indexed", tplDiag.blockedStageName)
        assertEquals(RuntimeRecoveryAction.SELECT_TEMPLATE, tplDiag.recommendedAction)

        val lowRamDiag = QazRuntimeTroubleshooting.diagnose(
            QazCompanionUiState(
                loadedManifest = smol.copy(
                    fileSizeBytes = 2_400L * 1024L * 1024L,
                    localStagedPath = null,
                    safUri = "saf://simulated_phi3",
                ),
                inferenceConfig = QazInferenceConfig(contextLength = 4096),
            ),
            availableRamBytes = 2_048L * 1024L * 1024L,
        )
        assertEquals("Loading", lowRamDiag.blockedStageName)
        assertEquals(RuntimeRecoveryAction.APPLY_SAFE_PRESET, lowRamDiag.recommendedAction)

        val readyToLoadDiag = QazRuntimeTroubleshooting.diagnose(
            QazCompanionUiState(
                loadedManifest = smol,
                selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
                embeddedNativeAvailable = true,
                isRuntimeResident = false,
            ),
            availableRamBytes = 4_096L * 1024L * 1024L,
        )
        assertEquals(RuntimeRecoveryAction.LOAD_RUNTIME, readyToLoadDiag.recommendedAction)
    }

    @Test
    fun modelSwitchingUnloadsPreviousNativeModelAndIntegrityRescanBlocksReplacedFiles() {
        val ctx = appContext()
        OfflineModelInspector.clearAllRegistryAndStagedModels(ctx)

        val smol = stageTestGguf(ctx, "smollm2-360m-instruct-q8_0.gguf", "llama", "SmolLM2-360M-Instruct", 2048, 7, trailingSalt = 0x11)
        val tiny = stageTestGguf(ctx, "TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf", "llama", "TinyLlama-1.1B-Chat-v1.0", 2048, 11, trailingSalt = 0x22)
        OfflineModelInspector.upsertRegistry(ctx, smol)
        OfflineModelInspector.upsertRegistry(ctx, tiny)

        val backend = Phase06FakeBackend()
        val runtime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = backend,
            availableRamProvider = { 6_000L * 1024L * 1024L },
        )
        QazCompanionCoordinator.setEmbeddedRuntimeForTest(runtime)

        // Roadmap 099: Load A -> Switch B -> Load B -> Switch A -> Load A keeps at most 1 resident model & calls unload
        var state = QazCompanionUiState(
            loadedManifest = smol,
            modelRegistry = listOf(smol, tiny),
            selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
        )
        state = QazCompanionCoordinator.loadRuntimeModel(ctx, state, 6_000L * 1024L * 1024L).nextCompanionState
        assertTrue(state.isRuntimeResident)
        assertEquals(1, backend.activeResidentCount.get())

        val switchToTiny = QazCompanionCoordinator.switchActiveModel(ctx, tiny, state, 6_000L * 1024L * 1024L)
        assertTrue(switchToTiny.success)
        assertFalse(switchToTiny.nextCompanionState.isRuntimeResident)
        assertEquals(0, backend.activeResidentCount.get())
        assertTrue(backend.unloadCalls.get() >= 1)

        state = QazCompanionCoordinator.loadRuntimeModel(ctx, switchToTiny.nextCompanionState, 6_000L * 1024L * 1024L).nextCompanionState
        assertTrue(state.isRuntimeResident)
        assertEquals(1, backend.maxSimultaneousResident.get())

        val switchBackToSmol = QazCompanionCoordinator.switchActiveModel(ctx, smol, state, 6_000L * 1024L * 1024L)
        assertTrue(switchBackToSmol.success)
        assertEquals(0, backend.activeResidentCount.get())
        assertTrue(backend.unloadCalls.get() >= 2)

        // Roadmap 100: Same-length file replacement + stale flag triggers SHA-256 recompute & blocks load
        val smolFile = File(smol.localStagedPath!!)
        val tampered = smolFile.readBytes()
        tampered[tampered.size - 1] = (tampered[tampered.size - 1].toInt() xor 0xFF).toByte()
        smolFile.writeBytes(tampered)
        assertEquals(smol.fileSizeBytes, smolFile.length())

        val driftCheck = OfflineModelInspector.detectOnDiskDriftOrStale(smol.copy(integrityStale = true))
        assertTrue(driftCheck.needsRescan)

        val blockedLoad = QazCompanionCoordinator.loadRuntimeModel(
            ctx,
            switchBackToSmol.nextCompanionState.copy(loadedManifest = smol.copy(integrityStale = true)),
            6_000L * 1024L * 1024L,
        )
        assertFalse(blockedLoad.reachable)
        assertFalse(blockedLoad.nextCompanionState.isRuntimeResident)
        assertEquals(ModelRuntimeState.ERROR, blockedLoad.nextCompanionState.runtimeState)
        assertTrue(blockedLoad.nextCompanionState.loadedManifest?.integrityStale == true)
    }

    @Test
    fun phase06ComposeUiExposesSafePresetZephyrFoundryPersonasBenchmarkAndTroubleshooting() {
        val ctx = appContext()
        val catalog = StarterModelCatalog.loadBundled(ctx)
        val tinyManifest = OfflineLlmManifest(
            fileName = "TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = 548L * 1024L * 1024L,
            sha256 = "b".repeat(64),
            isValidHeader = true,
            ggufVersion = 3,
            architecture = "llama",
            quantizationHint = "Q3_K_M",
            contextLength = 2048,
            statusDetail = "GGUF v3 verified",
            importedAtMs = 1L,
            safUri = "/models/TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf",
            integrityStale = true,
        )
        val sampleBench = ModelBenchmarkResult(
            modelKey = "tinyllama",
            modelName = "TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf",
            engineLabel = "Embedded llama.cpp",
            loadTimeMs = 420L,
            firstTokenDelayMs = 180L,
            tokensPerSec = 14.2f,
            generatedTokens = 32,
            peakAppMemoryMb = 640L,
            thermalStart = "Nominal",
            thermalEnd = "Nominal",
            thermalTrend = "Steady (Nominal)",
            contextUsed = 2048,
            measuredAtMs = 100L,
            isDeviceSpecificMeasurement = true,
        )

        var selectedPersona = QazPersonaCatalog.ID_QAZ
        var benchmarkTriggered = false
        var rescanTriggered = false

        val uiState = QazCompanionUiState(
            loadedManifest = tinyManifest,
            modelRegistry = listOf(tinyManifest),
            selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
            embeddedNativeAvailable = true,
            benchmarks = mapOf(sampleBench.modelKey to sampleBench),
            foundryState = com.example.qaz.companion.FoundryUiState(
                catalogModels = catalog.models,
                catalogStatus = catalog.catalogStatus,
                freeStorageBytes = 8L * 1024L * 1024L * 1024L,
            ),
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = uiState,
                    availableRamBytes = 4_096L * 1024L * 1024L,
                    onSelectPersona = { selectedPersona = it },
                    onRunBenchmark = { benchmarkTriggered = true },
                    onRecheckIntegrity = { rescanTriggered = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Safe First-Run Preset & TinyLlama/Zephyr chip in Driver Panel
        composeTestRule.onNodeWithTag("companion_driver_panel_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("companion_safe_preset_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_custom_stops_input").performScrollTo()
        composeTestRule.onNodeWithTag("driver_tpl_chip_tinyllama_zephyr").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_driver_panel_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 2. Benchmark & Troubleshoot tabs in Runtime Suite Drawer
        composeTestRule.onNodeWithTag("companion_runtime_suite_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("companion_runtime_suite_drawer").performScrollTo()
        composeTestRule.onNodeWithTag("companion_suite_tab_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("companion_benchmark_page").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_benchmark_disclaimer").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_benchmark_card_TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_run_benchmark_btn").performScrollTo().performClick()
        assertTrue(benchmarkTriggered)

        composeTestRule.onNodeWithTag("companion_runtime_suite_drawer").performScrollTo()
        composeTestRule.onNodeWithTag("companion_suite_tab_4").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("companion_troubleshoot_panel").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_troubleshoot_recovery_btn").performScrollTo().performClick()
        assertTrue(rescanTriggered)
        composeTestRule.onNodeWithTag("companion_runtime_suite_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 3. Foundry Persona buttons & Integrity Stale badge
        composeTestRule.onNodeWithTag("companion_foundry_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("foundry_card_tinyllama_1_1b_chat_q3_k_m").performScrollTo()
        composeTestRule.onNodeWithText("Integrity Stale", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("foundry_use_qaz_tinyllama_1_1b_chat_q3_k_m").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("foundry_use_vera_tinyllama_1_1b_chat_q3_k_m").performScrollTo().performClick()
        assertEquals(QazPersonaCatalog.ID_VERA_BISHOP, selectedPersona)
    }
}
