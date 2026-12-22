package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.LoopbackDriverKind
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.companion.QazChatTemplateFormatter
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazLocalInferenceDriver
import com.example.qaz.model.IsolationTier
import com.example.qaz.motion.MotionDurationPreset
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.ui.StitchReaperBootOverlay
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import com.sun.net.httpserver.HttpServer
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
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase71BootSplashAndPhi3BridgeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun buildSyntheticPhi3Gguf(): ByteArray {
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
        // GGUF v3 header: magic "GGUF", version 3, tensorCount 195, kvCount 5
        out.write(byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte()))
        writeU32(3)
        writeU64(195L)
        writeU64(5L)

        // KV 1: general.architecture = "phi3"
        writeStr("general.architecture")
        writeU32(8)
        writeStr("phi3")

        // KV 2: general.name = "Phi-3-mini-4k-instruct"
        writeStr("general.name")
        writeU32(8)
        writeStr("Phi-3-mini-4k-instruct")

        // KV 3: phi3.context_length = 4096 (u32)
        writeStr("phi3.context_length")
        writeU32(4)
        writeU32(4096)

        // KV 4: general.file_type = 15 (Q4_K_M)
        writeStr("general.file_type")
        writeU32(4)
        writeU32(15)

        // KV 5: tokenizer.chat_template
        writeStr("tokenizer.chat_template")
        writeU32(8)
        writeStr("{% for message in messages %}<|{{ message['role'] }}|>\n{{ message['content'] }}<|end|>\n{% endfor %}")

        return out.toByteArray()
    }

    @Test
    fun stitchReaperBootOverlay_rendersCleanBarAndSkipsOnce() {
        var finishCalls = 0
        composeRule.setContent {
            QazGemstoneTheme {
                StitchReaperBootOverlay(
                    onDismissBoot = { finishCalls++ },
                    autoFinishMs = 0L,
                    motionPolicy = MotionPolicySnapshot(preset = MotionDurationPreset.OFF),
                )
            }
        }
        composeRule.onNodeWithTag("stitchreaper_boot_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("stitchreaper_crest_transparent").assertIsDisplayed()
        composeRule.onNodeWithTag("boot_progress_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("boot_stage_label").assertIsDisplayed()
        composeRule.onNodeWithTag("boot_skip_btn").assertIsDisplayed().performClick()
        assertEquals(1, finishCalls)
    }

    @Test
    fun phi3GgufHeaderAndTemplateFormatter_parseAndFormatAccurately() {
        val ggufBytes = buildSyntheticPhi3Gguf()
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = "phi-3-mini-4k-instruct-q4_k_m.gguf",
            headerBytes = ggufBytes,
            fileSizeBytes = 2_393_232_672L,
            sha256 = "abcdef0123456789abcdef0123456789",
        )
        assertTrue(manifest.isValidHeader)
        assertEquals(OfflineModelFormat.GGUF, manifest.format)
        assertEquals(3, manifest.ggufVersion)
        assertEquals("phi3", manifest.architecture)
        assertEquals("Q4_K_M", manifest.quantizationHint)
        assertEquals(4096L, manifest.contextLength)
        assertTrue(manifest.chatTemplatePresent)

        val resolved = QazChatTemplateFormatter.resolveTemplate(PromptTemplateFamily.AUTO, manifest, null)
        assertEquals(PromptTemplateFamily.PHI3, resolved)
        val formatted = QazChatTemplateFormatter.formatPrompt(
            template = resolved,
            systemPrompt = "You are QAZ offline.",
            history = listOf(
                CompanionChatEntry("u1", false, "Hi", timestampMs = 1L),
                CompanionChatEntry("a1", true, "Hello operator.", timestampMs = 2L),
            ),
            userPrompt = "Summarize Tier 4.",
        )
        assertTrue(formatted.startsWith("<|system|>\nYou are QAZ offline.<|end|>\n"))
        assertTrue(formatted.contains("<|user|>\nHi<|end|>\n<|assistant|>\nHello operator.<|end|>\n"))
        assertTrue(formatted.endsWith("<|user|>\nSummarize Tier 4.<|end|>\n<|assistant|>\n"))
        assertEquals("Clean answer", QazChatTemplateFormatter.stripTrailingStopTokens("Clean answer<|end|>\nextra", PromptTemplateFamily.PHI3))
    }

    @Test
    fun loopbackDriver_connectsToRealLlamaServerChatAndCompletionFallback() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        var lastCompletionBody = ""
        server.createContext("/health") { ex ->
            val resp = """{"status":"ok"}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.createContext("/props") { ex ->
            val resp = """{"model_path":"/models/phi-3-mini-4k-instruct-q4_k_m.gguf"}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.createContext("/v1/models") { ex ->
            val resp = """{"data":[{"id":"phi-3-mini-4k-instruct-q4_k_m.gguf"}]}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        var failChat = false
        server.createContext("/v1/chat/completions") { ex ->
            if (failChat) {
                ex.sendResponseHeaders(404, 0)
                ex.responseBody.close()
                return@createContext
            }
            val resp = """{"model":"phi-3-mini-4k-instruct-q4_k_m.gguf","choices":[{"message":{"content":"OK from Phi-3 chat!<|end|>"}}],"usage":{"completion_tokens":8},"timings":{"predicted_per_second":14.5}}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.createContext("/completion") { ex ->
            lastCompletionBody = ex.requestBody.bufferedReader().readText()
            val resp = """{"content":"OK from llama.cpp completion!<|end|>","tokens_predicted":7,"timings":{"predicted_per_second":12.3}}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong())
            ex.responseBody.use { it.write(resp) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val detected = QazLocalInferenceDriver.detectEndpoint(baseUrl)
            assertNotNull(detected)
            assertEquals(LoopbackDriverKind.LLAMA_CPP_SERVER, detected!!.driverKind)
            assertTrue(detected.models.contains("phi-3-mini-4k-instruct-q4_k_m.gguf"))

            // 1. OpenAI-compatible /v1/chat/completions path
            val chatRes = LocalLlmBridge.queryLoopbackDriver(
                serverUrl = baseUrl,
                prompt = "Ping",
                modelName = "phi-3-mini-4k-instruct-q4_k_m.gguf",
                driverKind = detected.driverKind,
                config = QazInferenceConfig(readTimeoutSec = 30),
            ).getOrThrow()
            assertEquals("OK from Phi-3 chat!", chatRes.replyText)
            assertEquals(14.5f, chatRes.tokensPerSec)

            // 2. Fallback to native /completion with Phi-3 template
            failChat = true
            val compRes = LocalLlmBridge.queryLoopbackDriver(
                serverUrl = baseUrl,
                prompt = "Hello Phi-3",
                modelName = "phi-3-mini-4k-instruct-q4_k_m.gguf",
                driverKind = detected.driverKind,
                config = QazInferenceConfig(readTimeoutSec = 30),
            ).getOrThrow()
            assertEquals("OK from llama.cpp completion!", compRes.replyText)
            assertTrue(lastCompletionBody.contains("<|user|>"))
            assertTrue(lastCompletionBody.contains("<|assistant|>"))

            // 3. Coordinator self-test
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            val testOutcome = QazCompanionCoordinator.runBridgeSelfTest(
                context = ctx,
                currentState = QazCompanionUiState(
                    localServerUrl = baseUrl,
                    selectedRuntimeMode = com.example.qaz.companion.QazInferenceRuntimeMode.LOOPBACK_EXTERNAL,
                ),
            )
            assertTrue(testOutcome.reachable)
            assertTrue(testOutcome.statusMsg.contains("Self-test PASS"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun companionDriverPanel_displaysPhi3ControlsAndCommands() {
        val manifest = OfflineLlmManifest(
            fileName = "phi-3-mini-4k-instruct-q4_k_m.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = 2_393_232_672L,
            sha256 = "1234567890abcdef",
            isValidHeader = true,
            architecture = "phi3",
            contextLength = 4096L,
            quantizationHint = "Q4_K_M",
            statusDetail = "GGUF v3 verified",
            importedAtMs = 1L,
            safUri = "content://test/phi3",
        )
        var scanned = false
        var selfTested = false
        composeRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = QazCompanionUiState(
                        loadedManifest = manifest,
                        localServerUrl = "http://127.0.0.1:8080",
                    ),
                    onAutoScanDrivers = { scanned = true },
                    onRunBridgeSelfTest = { selfTested = true },
                    availableRamBytes = 4L * 1024L * 1024L * 1024L,
                )
            }
        }
        composeRule.onNodeWithTag("companion_driver_panel_toggle").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("companion_driver_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("companion_autoscan_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("companion_selftest_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("companion_copy_llama_cmd").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("companion_copy_adb_cmd").performScrollTo().assertIsDisplayed()
        assertTrue(scanned)
        assertTrue(selfTested)
    }

    @Test
    fun terminalBuiltins_supportPhi3DriverScanPortsAndSelfTest() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val bridgeStatus = com.example.qaz.core.ManagedBridgeAdapter.inspectStatus(false)
        val guide = QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-llm phi3",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "rootless-sh",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = bridgeStatus,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            localLlmServerUrl = "http://127.0.0.1:8080",
        )
        assertTrue(guide.handled)
        assertTrue(guide.output.contains("llama-server -m Phi-3-mini-4k-instruct-q4.gguf"))
        assertTrue(guide.output.contains("adb reverse tcp:8080 tcp:8080"))

        val scan = QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-llm scan-ports",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "rootless-sh",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = bridgeStatus,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(BuiltinAction.ScanLoopbackPorts, scan.action)

        val selfTest = QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-llm selftest",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "rootless-sh",
            x11State = com.example.qaz.engines.X11ServerState(),
            bridgeStatus = bridgeStatus,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(BuiltinAction.SelfTestLoopbackLlm, selfTest.action)
        assertFalse(guide.output.contains("Termux", ignoreCase = true))
    }
}
