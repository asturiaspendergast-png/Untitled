package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.LoopbackDriverKind
import com.example.qaz.companion.LoopbackEndpointValidator
import com.example.qaz.companion.LoopbackLocalInferenceRuntime
import com.example.qaz.companion.ModelRegistryFilter
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.companion.QazChatTemplateFormatter
import com.example.qaz.companion.QazChatTemplateValidator
import com.example.qaz.companion.QazCompanionRecordsStore
import com.example.qaz.companion.QazCompanionRegressionSuite
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazLocalDocIndex
import com.example.qaz.companion.QazPersonaCatalog
import com.example.qaz.companion.QazPromptComposer
import com.example.qaz.companion.QazRuntimeCapabilityMatrix
import com.example.qaz.companion.QazThermalBatteryThrottle
import com.example.qaz.companion.RuntimeCompatibilityStatus
import com.example.qaz.companion.TelemetryContextPolicy
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.NetworkConnectivitySnapshot
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.ui.theme.QazGemstoneTheme
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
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
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase72OfflineAiRuntimeAndCompanionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun buildSyntheticGgufBytes(
        architecture: String = "phi3",
        name: String = "Phi-3-mini-4k-instruct",
        contextLength: Int = 4096,
        fileType: Int = 15, // Q4_K_M
        tokenizerModel: String = "llama",
        chatTemplate: String? = "{{ '<|user|>\n' + message['content'] + '<|end|>\n<|assistant|>' }}",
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

        val kvs = mutableListOf<() -> Unit>()
        kvs.add { writeStr("general.architecture"); writeU32(8); writeStr(architecture) }
        kvs.add { writeStr("general.name"); writeU32(8); writeStr(name) }
        kvs.add { writeStr("$architecture.context_length"); writeU32(4); writeU32(contextLength) }
        kvs.add { writeStr("general.file_type"); writeU32(4); writeU32(fileType) }
        kvs.add { writeStr("tokenizer.ggml.model"); writeU32(8); writeStr(tokenizerModel) }
        if (chatTemplate != null) {
            kvs.add { writeStr("tokenizer.chat_template"); writeU32(8); writeStr(chatTemplate) }
        }

        out.write("GGUF".toByteArray(Charsets.US_ASCII))
        writeU32(3) // GGUF v3
        writeU64(195L) // tensors
        writeU64(kvs.size.toLong())
        kvs.forEach { it() }
        return out.toByteArray()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun capabilityTableCompatibilityReportAndFileSizeRamWarningWork() {
        val rows = QazRuntimeCapabilityMatrix.CAPABILITY_ROWS
        assertTrue(rows.any { it.format == OfflineModelFormat.GGUF && it.status == RuntimeCompatibilityStatus.COMPATIBLE })
        assertTrue(rows.any { it.format == OfflineModelFormat.GGML && it.status == RuntimeCompatibilityStatus.METADATA_ONLY })
        assertTrue(rows.any { it.format == OfflineModelFormat.TFLITE && it.status == RuntimeCompatibilityStatus.METADATA_ONLY })
        assertTrue(rows.any { it.format == OfflineModelFormat.ONNX && it.status == RuntimeCompatibilityStatus.METADATA_ONLY })
        assertTrue(rows.any { it.format == OfflineModelFormat.PTE && it.status == RuntimeCompatibilityStatus.METADATA_ONLY })
        assertTrue(rows.any { it.format == OfflineModelFormat.JSON_MANIFEST && it.status == RuntimeCompatibilityStatus.COMPATIBLE })
        assertTrue(QazRuntimeCapabilityMatrix.KNOWN_GOOD_TEST_PROFILES.size >= 3)

        val ggufBytes = buildSyntheticGgufBytes()
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = "phi-3-mini-4k-instruct-q4_k_m.gguf",
            headerBytes = ggufBytes,
            fileSizeBytes = 2_400L * 1024L * 1024L,
            sha256 = sha256(ggufBytes),
            safUri = "/tmp/phi3.gguf",
        )
        assertTrue(manifest.isValidHeader)
        assertTrue(manifest.chatTemplatePresent)
        assertNotNull(manifest.chatTemplatePreview)

        val report = QazRuntimeCapabilityMatrix.evaluateCompatibility(
            manifest = manifest,
            config = QazInferenceConfig(contextLength = 4096),
            availableRamBytes = 2_048L * 1024L * 1024L,
        )
        assertEquals(RuntimeCompatibilityStatus.COMPATIBLE, report.compatibility)
        assertEquals("phi3", report.architecture)
        assertEquals("Q4_K_M", report.quantization)
        val memFit = report.memoryFit
        assertNotNull(memFit)
        assertFalse(memFit!!.fitsComfortably)
        assertTrue(memFit.fileSizeWarning.contains("NOT a reliable RAM estimate"))
        assertTrue(report.chatTemplateStatus.contains("Validated passive template"))

        // Context length clamping respects model ceiling
        assertEquals(4096, QazRuntimeCapabilityMatrix.clampContextLength(16384, manifest))
        assertEquals(512, QazRuntimeCapabilityMatrix.clampContextLength(64, manifest))
    }

    @Test
    fun passiveChatTemplateValidatorBlocksCodeExecutionPatternsAndDetectsFamilies() {
        val phi3 = QazChatTemplateValidator.validate("{{ '<|user|>\n' + content + '<|end|>\n<|assistant|>' }}")
        assertTrue(phi3.isSafeData)
        assertEquals(PromptTemplateFamily.PHI3, phi3.detectedFamily)

        val chatml = QazChatTemplateValidator.validate("<|im_start|>user\nhi<|im_end|>\n<|im_start|>assistant\n")
        assertTrue(chatml.isSafeData)
        assertEquals(PromptTemplateFamily.CHATML, chatml.detectedFamily)

        val llama3 = QazChatTemplateValidator.validate("<|start_header_id|>user<|end_header_id|>hi<|eot_id|>")
        assertTrue(llama3.isSafeData)
        assertEquals(PromptTemplateFamily.LLAMA3, llama3.detectedFamily)

        // Reject unsafe script / template injection payloads
        val malicious1 = QazChatTemplateValidator.validate("{{ ''.__class__.__mro__[1].__subclasses__() }}")
        assertFalse(malicious1.isSafeData)
        assertNotNull(malicious1.rejectionReason)

        val malicious2 = QazChatTemplateValidator.validate("eval('rm -rf /') <|assistant|>")
        assertFalse(malicious2.isSafeData)

        // Verify prompt formatting & custom stop stripping for all model families
        for (family in listOf(PromptTemplateFamily.PHI3, PromptTemplateFamily.CHATML, PromptTemplateFamily.LLAMA3, PromptTemplateFamily.RAW)) {
            val formatted = QazChatTemplateFormatter.formatPrompt(
                template = family,
                systemPrompt = "System Check",
                history = listOf(CompanionChatEntry("1", false, "Prev", null, 1L)),
                userPrompt = "Hello",
            )
            assertTrue(formatted.contains("System Check"))
            assertTrue(formatted.contains("Hello"))
            val stripped = QazChatTemplateFormatter.stripTrailingStopTokens(
                text = "Answer ready ###STOP### extra",
                template = family,
                extraStops = listOf("###STOP###"),
            )
            assertEquals("Answer ready", stripped)
        }
    }

    @Test
    fun loopbackEndpointValidatorEnforcesStrictOfflineNoCloudRule() {
        assertTrue(LoopbackEndpointValidator.validate("http://127.0.0.1:8080").valid)
        assertTrue(LoopbackEndpointValidator.validate("http://localhost:11434").valid)
        assertFalse(LoopbackEndpointValidator.validate("https://api.openai.com/v1").valid)
        assertFalse(LoopbackEndpointValidator.validate("http://192.168.1.50:8080").valid)
        assertFalse(LoopbackEndpointValidator.validate("ftp://127.0.0.1:8080").valid)
    }

    @Test
    fun localInferenceRuntimeStreamsTokensSupportsCancellationAndWorksInOfflineMode() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        val slowMode = AtomicBoolean(false)

        server.createContext("/health") { ex ->
            val body = """{"status":"ok"}""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/v1/models") { ex ->
            val body = """{"data":[{"id":"phi-3-mini-4k-instruct-q4_k_m.gguf"}]}""".toByteArray()
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/v1/chat/completions") { ex ->
            val req = ex.requestBody.bufferedReader().readText()
            if (req.contains("\"stream\":true")) {
                ex.responseHeaders.add("Content-Type", "text/event-stream")
                ex.sendResponseHeaders(200, 0)
                ex.responseBody.use { os ->
                    val tokens = listOf("Offline ", "Phi-3 ", "SSE ", "OK")
                    for (tok in tokens) {
                        if (slowMode.get()) Thread.sleep(400)
                        val chunk = "data: {\"choices\":[{\"delta\":{\"content\":\"$tok\"}}]}\n\n"
                        os.write(chunk.toByteArray(Charsets.UTF_8))
                        os.flush()
                    }
                    os.write("data: [DONE]\n\n".toByteArray(Charsets.UTF_8))
                    os.flush()
                }
            } else {
                val body = """{"model":"phi-3-mini-4k-instruct-q4_k_m.gguf","choices":[{"message":{"content":"OK running locally offline."}}],"usage":{"completion_tokens":5}}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
        }
        server.start()

        try {
            val baseUrl = "http://127.0.0.1:$port"
            val runtime = LoopbackLocalInferenceRuntime(baseUrl, LoopbackDriverKind.LLAMA_CPP_SERVER)

            // Startup self-test works without loading model weights
            val startup = runtime.startupSelfTest()
            assertFalse(startup.embeddedNativeRuntimeAvailable)
            assertTrue(startup.externalLoopbackReachable)
            assertFalse(runtime.isModelOpen())

            // Explicit openModel -> streaming -> modelLoadSelfTest -> closeModel
            val openRes = runtime.openModel(null, null, QazInferenceConfig())
            assertTrue(openRes.isSuccess)
            assertTrue(runtime.isModelOpen())

            val chunks = runtime.generateStream(
                prompt = "Ping",
                systemContext = "Offline system",
                history = emptyList(),
                manifest = null,
                config = QazInferenceConfig(topP = 0.9f, repeatPenalty = 1.15f),
            ).toList()
            assertTrue(chunks.size >= 4)
            assertTrue(chunks.last().isDone)
            assertEquals("Offline Phi-3 SSE OK", chunks.last().accumulatedText)
            assertNotNull(chunks.last().tokensPerSec)

            val selfTest = runtime.modelLoadSelfTest(null, QazInferenceConfig())
            assertTrue(selfTest.isSuccess)
            assertTrue(selfTest.getOrThrow().replyText.contains("OK"))

            // Bounded cancellation test on slow stream
            slowMode.set(true)
            val streamJob = async(Dispatchers.IO) {
                runtime.generateStream("Slow", null, emptyList(), null, QazInferenceConfig()).toList()
            }
            delay(180)
            assertTrue(runtime.cancelGeneration(1_500L))
            val cancelled = runCatching { streamJob.await() }.exceptionOrNull()
            assertTrue(cancelled is CancellationException || cancelled != null)
            slowMode.set(false)

            // Airplane-mode / offline telemetry check via Coordinator
            val ctx = appContext()
            val offlineSnap = DeviceSnapshot(
                connectivity = NetworkConnectivitySnapshot(hasActiveNetwork = false, transportLabel = "Offline"),
            )
            val state = com.example.qaz.companion.QazCompanionUiState(
                selectedRuntimeMode = com.example.qaz.companion.QazInferenceRuntimeMode.LOOPBACK_EXTERNAL,
                localServerUrl = baseUrl,
                localServerReachable = true,
                isRuntimeResident = true,
                activeDriverKind = LoopbackDriverKind.LLAMA_CPP_SERVER,
                selectedLoopbackModel = "phi-3-mini-4k-instruct-q4_k_m.gguf",
                messages = listOf(CompanionChatEntry("u1", false, "Airplane mode test", null, 1L)),
            )
            val outcome = QazCompanionCoordinator.evaluatePromptStreaming(
                context = ctx,
                prompt = "Airplane mode test",
                currentState = state,
                activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                ptyCount = 1,
                mountedCount = 0,
                trackTitle = null,
                deviceSnapshot = offlineSnap,
            )
            assertTrue(outcome.qazReplied)
            assertTrue(outcome.nextCompanionState.messages.last().text.contains("Offline Phi-3 SSE OK"))
            assertEquals(ModelRuntimeState.RUNTIME_READY, outcome.nextCompanionState.runtimeState)

            assertTrue(runtime.closeModel().isSuccess)
            assertFalse(runtime.isModelOpen())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun personasContextBudgetTelemetryTogglesLocalDocsCitationsAndPrivacyLogWork() {
        val ctx = appContext()
        QazCompanionRecordsStore.clearInferenceLogs(ctx)

        // Create a workspace local doc for explicit offline RAG citation testing
        val tier2 = QazTerminalHome.tierDir(ctx, IsolationTier.TIER_2_TERMINAL_SHELL)
        tier2.mkdirs()
        val noteFile = File(tier2, "gemstone_arch_notes.md")
        noteFile.writeText("QAZ GEMSTONE runs strictly rootless in four isolation tiers with zero cloud fallback.")

        val discovered = QazLocalDocIndex.discoverSelectableDocs(ctx)
        val relPath = discovered.firstOrNull { it.endsWith("gemstone_arch_notes.md") }
        assertNotNull(relPath)

        // Verify per-field telemetry toggles omit disabled fields
        val snap = DeviceSnapshot(
            power = PowerThermalMetrics(batteryPercent = 82, chargingState = ChargingState.DISCHARGING, thermalState = ThermalState.NONE),
            memory = MemoryMetrics(deviceTotalBytes = 6_000L * 1024L * 1024L, deviceAvailableBytes = 3_000L * 1024L * 1024L),
            connectivity = NetworkConnectivitySnapshot(hasActiveNetwork = false, transportLabel = "Offline"),
        )
        val policyNoNet = TelemetryContextPolicy(
            includeBattery = true,
            includeThermal = false,
            includeMemory = true,
            includeNetwork = false,
            includeTerminalTail = false,
            includeActiveRoute = false,
        )
        val composed = QazPromptComposer.compose(
            personaId = QazPersonaCatalog.ID_VERA_BISHOP,
            customSystemPrompt = "Verify facts.",
            includeSystemAwareness = true,
            telemetryPolicy = policyNoNet,
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            manifest = null,
            deviceSnapshot = snap,
            activeRouteName = "QAZ Companion",
            recentTerminalTail = "secret_cmd",
            docMatches = QazLocalDocIndex.retrieve(ctx, setOf(relPath!!), "isolation tiers rootless"),
            history = emptyList(),
            userPrompt = "How many isolation tiers?",
            maxContextTokens = 2048,
        )
        assertEquals("Vera Bishop", composed.persona.name)
        assertTrue(composed.telemetrySection.contains("Battery=82%"))
        assertFalse(composed.telemetrySection.contains("Thermal="))
        assertFalse(composed.telemetrySection.contains("secret_cmd"))
        assertTrue(composed.citedSources.any { it.contains("gemstone_arch_notes.md#chunk1") })
        assertTrue(composed.budget.totalTokens > 0)
        assertTrue(composed.budget.usageFraction in 0f..1f)

        // Evaluate prompt with local doc selected & retainChatHistory=false -> verifies citation + privacy log redaction + no disk history
        LocalLlmBridge.deleteChatHistoryFile(ctx)
        val startState = QazCompanionUiState(
            activePersonaId = QazPersonaCatalog.ID_VERA_BISHOP,
            indexedLocalDocs = setOf(relPath),
            retainChatHistory = false,
            logPromptTextOptIn = false,
            messages = listOf(CompanionChatEntry("u1", false, "Explain isolation tiers rootless", null, 1L)),
        )
        val outcome = QazCompanionCoordinator.evaluatePrompt(
            context = ctx,
            prompt = "Explain isolation tiers rootless",
            currentState = startState,
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            ptyCount = 1,
            mountedCount = 0,
            trackTitle = null,
            deviceSnapshot = snap,
        )
        val replyMsg = outcome.nextCompanionState.messages.last()
        assertEquals("Vera Bishop", replyMsg.personaName)
        assertTrue(replyMsg.citations.any { it.contains("gemstone_arch_notes.md#chunk1") })
        assertTrue(replyMsg.text.contains("[Source:"))
        assertTrue(replyMsg.engineLabel!!.contains("Deterministic Offline NPC"))

        // Inference log omits prompt preview by default
        val logs = QazCompanionRecordsStore.loadInferenceLogs(ctx)
        assertTrue(logs.isNotEmpty())
        assertNull(logs.first().promptPreview)

        // Chat file was NOT written when retainChatHistory = false
        assertFalse(LocalLlmBridge.chatFile(ctx).exists())
    }

    @Test
    fun autoUnloadThermalThrottleIntegrityRecheckStagingCancelAndRegressionSuiteWork() {
        val ctx = appContext()

        // 1. Auto-unload under low free RAM and idle timeout
        val resident = QazCompanionUiState(
            isRuntimeResident = true,
            runtimeState = ModelRuntimeState.RUNTIME_READY,
            autoUnloadEnabled = true,
            autoUnloadIdleMinutes = 5,
            lastRuntimeActivityMs = 1_000L,
        )
        val lowRamUnloaded = QazCompanionCoordinator.checkAutoUnloadIfNeeded(
            currentState = resident,
            availableRamBytes = 200L * 1024L * 1024L,
            nowMs = 2_000L,
        )
        assertNotNull(lowRamUnloaded)
        assertFalse(lowRamUnloaded!!.isRuntimeResident)
        assertTrue(lowRamUnloaded.statusBanner.contains("memory pressure"))

        val idleUnloaded = QazCompanionCoordinator.checkAutoUnloadIfNeeded(
            currentState = resident,
            availableRamBytes = 3_000L * 1024L * 1024L,
            nowMs = 1_000L + 6 * 60_000L,
        )
        assertNotNull(idleUnloaded)
        assertFalse(idleUnloaded!!.isRuntimeResident)
        assertTrue(idleUnloaded.statusBanner.contains("idle"))

        // 2. Thermal / battery throttling + explicit user override
        val hotLowBatSnap = DeviceSnapshot(
            power = PowerThermalMetrics(batteryPercent = 14, chargingState = ChargingState.DISCHARGING, thermalState = ThermalState.MODERATE),
        )
        val baseCfg = QazInferenceConfig(threads = 6, maxTokens = 512, contextLength = 4096)
        val throttled = QazThermalBatteryThrottle.resolve(baseCfg, hotLowBatSnap, userOverrideEnabled = false)
        assertTrue(throttled.isThrottled)
        assertEquals(2, throttled.effectiveConfig.threads)
        assertEquals(128, throttled.effectiveConfig.maxTokens)

        val overridden = QazThermalBatteryThrottle.resolve(baseCfg, hotLowBatSnap, userOverrideEnabled = true)
        assertFalse(overridden.isThrottled)
        assertTrue(overridden.overrideActive)
        assertEquals(6, overridden.effectiveConfig.threads)

        // 3. Integrity recheck + duplicate copy skip + cancellation + archive toggle
        val tier2 = QazTerminalHome.tierDir(ctx, IsolationTier.TIER_2_TERMINAL_SHELL).apply { mkdirs() }
        val ggufBytes = buildSyntheticGgufBytes()
        val modelFile = File(tier2, "tiny_check.gguf").apply { writeBytes(ggufBytes) }
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = modelFile.name,
            headerBytes = ggufBytes,
            fileSizeBytes = ggufBytes.size.toLong(),
            sha256 = sha256(ggufBytes),
            safUri = modelFile.absolutePath,
            sourceType = "WORKSPACE",
        )
        OfflineModelInspector.upsertRegistry(ctx, manifest)

        val okRecheck = OfflineModelInspector.recheckManifestIntegrity(ctx, manifest)
        assertTrue(okRecheck.verified)

        // Cancel flag aborts staging cleanly
        val cancelledStage = OfflineModelInspector.stageManifestToTier4(
            context = ctx,
            manifest = manifest,
            cancelFlag = AtomicBoolean(true),
            forceCopy = true,
        )
        assertTrue(cancelledStage.isFailure)

        // Successful staging + duplicate copy prevention on second call
        val stagedFirst = OfflineModelInspector.stageManifestToTier4(ctx, manifest, forceCopy = true)
        assertTrue(stagedFirst.isSuccess)
        val stagedManifest = stagedFirst.getOrThrow()
        assertNotNull(stagedManifest.localStagedPath)
        val skippedDup = OfflineModelInspector.stageManifestToTier4(ctx, stagedManifest, forceCopy = false)
        assertTrue(skippedDup.isSuccess)
        assertTrue(skippedDup.getOrThrow().statusDetail.contains("Skipped duplicate copy"))

        // Tamper staged file -> integrity recheck MUST fail!
        File(stagedManifest.localStagedPath!!).appendText("CORRUPT")
        val badRecheck = OfflineModelInspector.recheckManifestIntegrity(ctx, stagedManifest)
        assertFalse(badRecheck.verified)

        // Archive toggle in registry
        val archivedList = OfflineModelInspector.toggleArchiveInRegistry(ctx, stagedManifest)
        assertTrue(archivedList.first { it.fileName == "tiny_check.gguf" }.archived)

        // 4. Regression prompt suite (identity, factuality, refusal, offline)
        for (case in QazCompanionRegressionSuite.REGRESSION_CASES) {
            val out = QazCompanionCoordinator.evaluatePrompt(
                context = ctx,
                prompt = case.prompt,
                currentState = QazCompanionUiState(
                    activePersonaId = QazPersonaCatalog.ID_QAZ,
                    messages = listOf(CompanionChatEntry("u", false, case.prompt, null, 1L)),
                ),
                activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                ptyCount = 1,
                mountedCount = 0,
                trackTitle = null,
            )
            val replyLower = out.nextCompanionState.messages.last().text.lowercase()
            case.expectedKeywords.forEach { kw ->
                assertTrue("Case ${case.id} missing '$kw' in '$replyLower'", replyLower.contains(kw))
            }
            case.forbiddenKeywords.forEach { bad ->
                assertFalse("Case ${case.id} leaked forbidden '$bad'", replyLower.contains(bad))
            }
        }
    }

    @Test
    fun companionPhase6UiDisplaysLifecycleStatesCancelPersonaBudgetCapabilitiesAndLicenseDialog() {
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
            safUri = "content://test/phi3",
        )
        var pickedPersona: String? = null
        var cancelledClicked = false
        var licenseAccepted = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = QazCompanionUiState(
                        loadedManifest = manifest,
                        modelRegistry = listOf(manifest),
                        runtimeState = ModelRuntimeState.GENERATING,
                        isGeneratingReply = true,
                        streamingPartialReply = "Streaming local Phi-3 tokens...",
                        streamingElapsedMs = 1400L,
                        streamingTokenCount = 12,
                        streamingTokensPerSec = 8.5f,
                        registryFilter = ModelRegistryFilter.ALL,
                        licenseAcceptedForImport = false,
                    ),
                    onSelectPersona = { pickedPersona = it },
                    onCancelGeneration = { cancelledClicked = true },
                    onAcceptLicense = { licenseAccepted = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("companion_cancel_generation_btn").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(cancelledClicked)

        composeTestRule.onNodeWithTag("companion_runtime_state_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_inspector_disclosure").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("companion_context_budget_meter").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_persona_${QazPersonaCatalog.ID_VERA_BISHOP}").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(QazPersonaCatalog.ID_VERA_BISHOP, pickedPersona)

        // Open Capabilities & Docs suite drawer
        composeTestRule.onNodeWithTag("companion_runtime_suite_toggle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("companion_capability_table").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_compat_report").performScrollTo().assertIsDisplayed()

        // Clicking Import before license acceptance opens provenance/license dialog
        composeTestRule.onNodeWithTag("companion_import_llm_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("companion_license_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_license_accept_btn").performClick()
        assertTrue(licenseAccepted)
    }
}
