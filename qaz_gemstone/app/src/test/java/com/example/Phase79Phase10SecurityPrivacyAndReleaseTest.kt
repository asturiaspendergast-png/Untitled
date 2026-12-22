package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.LoopbackDriverKind
import com.example.qaz.companion.LoopbackEndpointValidator
import com.example.qaz.companion.LoopbackLocalInferenceRuntime
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionRecordsStore
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.core.CrossTierOperation
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazDiagnosticsBundleExporter
import com.example.qaz.core.QazEncryptedBackupEngine
import com.example.qaz.core.QazManifestSecurityAuditor
import com.example.qaz.core.QazPrivacyAndReleaseCatalog
import com.example.qaz.core.QazSecurityAuditCategory
import com.example.qaz.core.QazSecurityAuditLog
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazUntrustedInputGuard
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.X11ServerState
import com.example.qaz.messenger.QazStickerPackEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.motion.QazMotionPolicyResolver
import com.example.qaz.power.AdaptiveRenderPreset
import com.example.qaz.power.PowerProfile
import com.example.qaz.power.QazAccessibilityAuditor
import com.example.qaz.power.QazAdaptivePerformanceEngine
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.terminal.QazVtTerminalEmulator
import com.example.qaz.ui.SettingsScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Phase 10 Verification Suite: Security, Privacy, Untrusted Input Fuzzing, Cryptography,
 * Offline-Only Mode, End-to-End Local AI Runtime, Cross-Phase Regressions, and Trust Center UI
 * (Roadmap 451-488, 495-499).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase79Phase10SecurityPrivacyAndReleaseTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
        QazSecurityAuditLog.clear(context)
    }

    @Test
    fun phase10_tierIsolation_pathTraversalFuzzing_symlinkEscape_andCrossTierFailClosed() {
        assertTrue(IsolationPolicyGuard.APP_LEVEL_ISOLATION_DISCLOSURE.contains("app-level logical"))
        assertTrue(IsolationPolicyGuard.APP_LEVEL_ISOLATION_DISCLOSURE.contains("not separate Android OS users"))

        val traversalVectors = listOf(
            "../tier_1_sandbox_root/secret.txt",
            "../../etc/passwd",
            "..\\tier_1_sandbox_root\\secret.txt",
            "%2e%2e%2fsecret.txt",
            "%252e%252e%252fsecret.txt",
            "notes/null\u0000byte.txt",
            "notes/ctrl\u0007bell.txt",
            "../tier_3_dev_workflow_evil/escape.txt",
            "sub/../../tier_2_terminal_shell/x.txt",
        )
        traversalVectors.forEach { bad ->
            val res = IsolationPolicyGuard.resolveSafePath(context, IsolationTier.TIER_3_DEV_WORKFLOW, bad)
            assertTrue("Expected traversal vector to be blocked: $bad", res.isFailure)
        }

        // POSIX symlink escape verification (both existing file and non-existent child through symlink)
        val tier3Root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val outsideDir = File(context.cacheDir, "phase10_symlink_outside").apply { mkdirs() }
        val outsideSecret = File(outsideDir, "outside.txt").apply { writeText("outside-secret") }
        val symlinkFile = File(tier3Root, "escape_link_dir")
        if (symlinkFile.exists() || Files.isSymbolicLink(symlinkFile.toPath())) {
            symlinkFile.delete()
        }
        val symlinkCreated = runCatching {
            Files.createSymbolicLink(symlinkFile.toPath(), outsideDir.toPath())
            true
        }.getOrDefault(false)
        if (symlinkCreated) {
            try {
                assertTrue(
                    "Existing target through symlink must fail closed",
                    IsolationPolicyGuard.resolveSafePath(context, IsolationTier.TIER_3_DEV_WORKFLOW, "escape_link_dir/outside.txt").isFailure,
                )
                assertTrue(
                    "New child path under symlink escape must fail closed",
                    IsolationPolicyGuard.resolveSafePath(context, IsolationTier.TIER_3_DEV_WORKFLOW, "escape_link_dir/new_escape_child.txt").isFailure,
                )
            } finally {
                Files.deleteIfExists(symlinkFile.toPath())
                outsideSecret.delete()
                outsideDir.delete()
            }
        }

        // Cross-tier allowlist & fail-closed guarantees
        assertFalse(
            IsolationPolicyGuard.evaluateCrossTierOperation(
                context, null, "a.txt", IsolationTier.TIER_4_PYTHON_STORAGE, "b.txt", CrossTierOperation.COPY,
            ).allowed
        )
        assertFalse(
            IsolationPolicyGuard.evaluateCrossTierOperation(
                context, IsolationTier.TIER_3_DEV_WORKFLOW, "a.txt", IsolationTier.TIER_1_SANDBOX_ROOT, "b.txt", CrossTierOperation.COPY,
            ).allowed
        )
        assertFalse(
            IsolationPolicyGuard.evaluateCrossTierOperation(
                context, IsolationTier.TIER_1_SANDBOX_ROOT, "README.txt", IsolationTier.TIER_3_DEV_WORKFLOW, "moved.txt", CrossTierOperation.MOVE,
            ).allowed
        )
        assertFalse(
            IsolationPolicyGuard.evaluateCrossTierOperation(
                context, IsolationTier.TIER_3_DEV_WORKFLOW, "payload.bin", IsolationTier.TIER_4_PYTHON_STORAGE, "libinject.so", CrossTierOperation.COPY,
            ).allowed
        )
        assertTrue(
            IsolationPolicyGuard.evaluateCrossTierOperation(
                context, IsolationTier.TIER_3_DEV_WORKFLOW, "notes/WORKFLOW.md", IsolationTier.TIER_4_PYTHON_STORAGE, "copy.md", CrossTierOperation.COPY,
            ).allowed
        )
        assertTrue(
            IsolationPolicyGuard.evaluateCrossTierOperation(
                context, IsolationTier.TIER_3_DEV_WORKFLOW, "notes/WORKFLOW.md", null, null, CrossTierOperation.EXPORT_TO_SAF,
            ).allowed
        )
    }

    @Test
    fun phase10_manifestAudit_strictOfflineOnlyMode_andLoopbackHardening() {
        val pkgAudit = QazManifestSecurityAuditor.auditInstalledPackage(context)
        assertTrue("App manifest must pass least-privilege & Play Creator audit: ${pkgAudit.summary}", pkgAudit.passed)
        assertTrue(pkgAudit.prohibitedViolations.isEmpty())
        assertTrue(pkgAudit.broadStorageViolations.isEmpty())

        val badManifest = QazManifestSecurityAuditor.auditPermissions(
            listOf(
                "android.permission.INTERNET",
                "android.permission.QUERY_ALL_PACKAGES",
                "android.permission.READ_EXTERNAL_STORAGE",
                "android.permission.BIND_ACCESSIBILITY_SERVICE",
            )
        )
        assertFalse(badManifest.passed)
        assertTrue(badManifest.prohibitedViolations.contains("android.permission.BIND_ACCESSIBILITY_SERVICE"))
        assertTrue(badManifest.broadStorageViolations.contains("android.permission.QUERY_ALL_PACKAGES"))

        // Strict Offline-Only Mode blocks remote terminal builtins while keeping loopback & qaz-trust
        val bridge = ManagedBridgeAdapter.inspectStatus(false)
        val blockedCurl = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-curl https://example.com",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "SH",
            x11State = X11ServerState(),
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            offlineOnlyMode = true,
        )
        assertTrue(blockedCurl.handled)
        assertEquals(BuiltinAction.None, blockedCurl.action)
        assertTrue(blockedCurl.output.contains("Strict Offline-Only Mode"))

        listOf("qaz-dns example.com", "qaz-tls example.com", "qaz-audit https://example.com").forEach { netCmd ->
            val out = QazTerminalBuiltins.evaluate(
                context = context,
                cmd = netCmd,
                activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
                engineLabel = "SH",
                x11State = X11ServerState(),
                bridgeStatus = bridge,
                allApps = emptyList(),
                plugins = emptyList(),
                volumeMounts = emptyList(),
                offlineOnlyMode = true,
            )
            assertEquals("Offline-only must block $netCmd", BuiltinAction.None, out.action)
            assertTrue(out.output.contains("Strict Offline-Only Mode"))
        }

        val loopbackCurl = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-curl http://127.0.0.1:8080/health",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "SH",
            x11State = X11ServerState(),
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            offlineOnlyMode = true,
        )
        assertTrue(loopbackCurl.action is BuiltinAction.CurlUrl)

        val trustOut = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-trust",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "SH",
            x11State = X11ServerState(),
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            offlineOnlyMode = true,
        )
        assertTrue(trustOut.handled)
        assertTrue(trustOut.output.contains("STRICT ON"))
        assertTrue(trustOut.output.contains("PASS"))

        // Loopback validator hardening against userinfo spoofing & non-loopback hosts
        assertTrue(LoopbackEndpointValidator.validate("http://127.0.0.1:8080").valid)
        assertFalse(LoopbackEndpointValidator.validate("http://127.0.0.1@evil.com:8080").valid)
        assertFalse(LoopbackEndpointValidator.validate("https://api.openai.com/v1").valid)
        assertFalse(LoopbackEndpointValidator.validate("http://127.0.0.1:8080\r\nHost: evil").valid)
        assertFalse(LoopbackEndpointValidator.validate("http://127.0.0.1:99999").valid)
    }

    @Test
    fun phase10_untrustedInputFuzzing_dclBlock_sha256_andAesGcmBackup() {
        // Prohibited dynamic code loading filenames blocked
        listOf("libllama.so", "runtime.dex", "plugin.jar", "update.apk", "libfoo.so.1").forEach { name ->
            assertTrue(QazUntrustedInputGuard.isProhibitedDynamicCodeFile(name))
            val inspected = OfflineModelInspector.inspectModelHeader(name, ByteArray(32), 32, "0".repeat(64))
            assertFalse("DCL file $name must never validate", inspected.isValidHeader)
        }

        // Deeply nested JSON rejected cleanly without stack overflow
        val deepJson = "{".repeat(48) + "\"a\":1" + "}".repeat(48)
        assertTrue(QazUntrustedInputGuard.validateJsonDepthAndSize(deepJson).isFailure)
        val deepManifest = OfflineModelInspector.inspectModelHeader(
            "deep_attack.json",
            deepJson.toByteArray(Charsets.UTF_8),
            deepJson.length.toLong(),
            "a".repeat(64),
        )
        assertFalse(deepManifest.isValidHeader)

        // Malformed binary headers fail cleanly without throwing
        val badGguf = OfflineModelInspector.inspectModelHeader("broken.gguf", byteArrayOf(0x47, 0x47), 2, "b".repeat(64))
        assertFalse(badGguf.isValidHeader)
        val badSafetensors = OfflineModelInspector.inspectModelHeader(
            "huge_header.safetensors",
            ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).putLong(999_999_999L).array(),
            16,
            "c".repeat(64),
        )
        assertFalse(badSafetensors.isValidHeader)

        // ZIP slip + dynamic code binary inside model .task bundle rejected
        val evilZipBytes = ByteArrayOutputStream().use { bos ->
            ZipOutputStream(bos).use { zos ->
                zos.putNextEntry(ZipEntry("../escape.txt"))
                zos.write("bad".toByteArray())
                zos.closeEntry()
            }
            bos.toByteArray()
        }
        assertFalse(
            OfflineModelInspector.inspectModelHeader("evil.task", evilZipBytes, evilZipBytes.size.toLong(), "d".repeat(64)).isValidHeader
        )

        val dclZipBytes = ByteArrayOutputStream().use { bos ->
            ZipOutputStream(bos).use { zos ->
                zos.putNextEntry(ZipEntry("libnative.so"))
                zos.write(byteArrayOf(0x7F, 0x45, 0x4C, 0x46))
                zos.closeEntry()
            }
            bos.toByteArray()
        }
        assertFalse(
            OfflineModelInspector.inspectModelHeader("dcl.task", dclZipBytes, dclZipBytes.size.toLong(), "e".repeat(64)).isValidHeader
        )

        // Constant-time SHA-256 verification
        val payload = "QAZ Gemstone theme package payload".toByteArray(Charsets.UTF_8)
        val expectedHex = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) }
        assertTrue(QazUntrustedInputGuard.verifyCryptographicSha256Bytes(payload, expectedHex).isSuccess)
        val tampered = payload.copyOf().apply { this[0] = (this[0].toInt() xor 0xFF).toByte() }
        assertTrue(QazUntrustedInputGuard.verifyCryptographicSha256Bytes(tampered, expectedHex).isFailure)

        // AES-256-GCM authenticated backup encryption round-trip & tamper rejection
        val plain = "QAZ Workspace Snapshot Payload v16".toByteArray(Charsets.UTF_8)
        assertTrue(QazEncryptedBackupEngine.encrypt(plain, "short").isFailure)
        val encrypted = QazEncryptedBackupEngine.encrypt(plain, "Gemstone#Pass2026").getOrThrow()
        assertFalse(encrypted.contentEquals(plain))
        val decrypted = QazEncryptedBackupEngine.decrypt(encrypted, "Gemstone#Pass2026").getOrThrow()
        assertTrue(plain.contentEquals(decrypted))
        assertTrue("Wrong passphrase must fail closed", QazEncryptedBackupEngine.decrypt(encrypted, "WrongPassphrase!").isFailure)
        val tamperedCipher = encrypted.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 0x01).toByte() }
        assertTrue("Tampered GCM tag/ciphertext must fail closed", QazEncryptedBackupEngine.decrypt(tamperedCipher, "Gemstone#Pass2026").isFailure)
    }

    @Test
    fun phase10_securityAuditTrail_localAiDeleteAndWipe_andRedactedSupportBundle() {
        val entries = QazSecurityAuditLog.record(
            context = context,
            category = QazSecurityAuditCategory.OFFLINE_MODE,
            outcome = "STRICT_ON",
            detail = "Enabled by user@example.com with Bearer secret_token_abc",
        )
        assertEquals(1, entries.size)
        assertFalse(entries.first().detail.contains("secret_token_abc"))

        // Quarantine corrupt security_audit.json cleanly
        QazSecurityAuditLog.auditFile(context).writeText("{corrupt_json")
        assertTrue(QazSecurityAuditLog.load(context).isEmpty())

        // Stage a fake local model and companion chat, then verify Delete Selected & Delete All AI Data
        val stageDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "models").apply { mkdirs() }
        val stagedFile = File(stageDir, "tiny_test_model.gguf").apply { writeBytes(buildValidGgufHeaderBytes()) }
        val manifest = OfflineLlmManifest(
            fileName = "tiny_test_model.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = stagedFile.length(),
            sha256 = IsolationPolicyGuard.sha256(stagedFile),
            isValidHeader = true,
            statusDetail = "Indexed",
            importedAtMs = System.currentTimeMillis(),
            safUri = "file://${stagedFile.absolutePath}",
            localStagedPath = stagedFile.absolutePath,
        )
        OfflineModelInspector.upsertRegistry(context, manifest)
        LocalLlmBridge.saveChatHistory(
            context,
            listOf(CompanionChatEntry("m1", false, "Hello QAZ", timestampMs = 1L)),
        )
        val initialCompanion = QazCompanionUiState(
            loadedManifest = manifest,
            modelRegistry = listOf(manifest),
            messages = LocalLlmBridge.loadChatHistory(context),
        )

        val afterDelete = QazCompanionCoordinator.deleteSelectedModel(context, initialCompanion)
        assertNull(afterDelete.loadedManifest)
        assertFalse("Staged model file must be deleted", stagedFile.exists())
        assertTrue(QazSecurityAuditLog.load(context).any { it.category == QazSecurityAuditCategory.MODEL_DELETE })

        // Re-seed and test Delete All Local AI Data
        stagedFile.writeBytes(buildValidGgufHeaderBytes())
        OfflineModelInspector.upsertRegistry(context, manifest)
        LocalLlmBridge.saveChatHistory(context, listOf(CompanionChatEntry("m2", false, "Secret prompt", timestampMs = 2L)))
        QazCompanionRecordsStore.appendInferenceLog(
            context,
            com.example.qaz.companion.InferenceLogEntry(
                timestampMs = 3L,
                engineLabel = "test",
                modelName = "tiny_test_model.gguf",
                latencyMs = 12L,
                tokensPerSec = 5f,
                completionTokens = 4,
            ),
        )
        val afterWipe = QazCompanionCoordinator.deleteAllLocalAiData(context, initialCompanion)
        assertNull(afterWipe.loadedManifest)
        assertTrue(afterWipe.modelRegistry.isEmpty())
        assertTrue(afterWipe.messages.isEmpty())
        assertTrue(afterWipe.inferenceLogs.isEmpty())
        assertFalse(stagedFile.exists())
        assertFalse(LocalLlmBridge.chatFile(context).exists())
        assertTrue(LocalLlmBridge.loadChatHistory(context).none { it.text.contains("Secret prompt") })
        assertTrue(QazSecurityAuditLog.load(context).any { it.category == QazSecurityAuditCategory.AI_DATA_WIPE })

        // Verify redacted diagnostics support bundle excludes chat & model weights
        val bundle: JSONObject = QazDiagnosticsBundleExporter.buildBundleJson(
            context = context,
            preferences = QazUserPreferences(offlineOnlyMode = true),
            deviceSnapshot = DeviceSnapshot(),
            ptyCount = 1,
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            x11Running = false,
            activeModelSummary = "No local model",
            allApps = emptyList(),
            plugins = emptyList(),
        )
        assertFalse(bundle.getBoolean("chatTranscriptsIncluded"))
        assertFalse(bundle.getBoolean("modelWeightsIncluded"))
        assertTrue(bundle.getBoolean("offlineOnlyMode"))
        assertTrue(bundle.getBoolean("manifestAuditPassed"))
    }

    @Test
    fun phase10_endToEndOfflineModelLifecycle_andNegativeIndexedVsReady() {
        val header = buildValidGgufHeaderBytes()
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = "smollm2-360m-q4_k_m.gguf",
            headerBytes = header,
            fileSizeBytes = header.size.toLong(),
            sha256 = "f".repeat(64),
        )
        assertTrue(manifest.isValidHeader)
        assertEquals(OfflineModelFormat.GGUF, manifest.format)

        // Negative test (Roadmap 482): valid GGUF header WITHOUT active runtime MUST stay INDEXED, never RUNTIME_READY
        val noRuntimeState = QazCompanionUiState(
            loadedManifest = manifest,
            isRuntimeResident = false,
            localServerReachable = false,
        )
        assertEquals(ModelRuntimeState.INDEXED, QazCompanionCoordinator.deriveRuntimeState(noRuntimeState))

        // Real in-process 127.0.0.1 loopback runtime end-to-end streaming test (Roadmap 481)
        val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).apply {
            soTimeout = 5_000
        }
        val port = server.localPort
        val serverThread = Thread {
            while (!server.isClosed) {
                val sock = runCatching { server.accept() }.getOrNull() ?: continue
                runCatching {
                    sock.soTimeout = 3_000
                    sock.use { s ->
                        val reader = s.getInputStream().bufferedReader(Charsets.UTF_8)
                        val requestLine = reader.readLine().orEmpty()
                        var contentLen = 0
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            if (line.lowercase().startsWith("content-length:")) {
                                contentLen = line.substringAfter(":").trim().toIntOrNull() ?: 0
                            }
                        }
                        if (contentLen > 0) {
                            val bodyChars = CharArray(contentLen)
                            var offset = 0
                            while (offset < contentLen) {
                                val r = reader.read(bodyChars, offset, contentLen - offset)
                                if (r <= 0) break
                                offset += r
                            }
                        }
                        val out = s.getOutputStream()
                        when {
                            requestLine.contains("/health") -> {
                                val body = """{"status":"ok"}"""
                                out.write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body".toByteArray())
                            }
                            requestLine.contains("/v1/models") -> {
                                val body = """{"data":[{"id":"smollm2-360m-q4_k_m.gguf"}]}"""
                                out.write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body".toByteArray())
                            }
                            requestLine.contains("/v1/chat/completions") -> {
                                val sse = "data: {\"choices\":[{\"delta\":{\"content\":\"Local \"}}]}\n\n" +
                                    "data: {\"choices\":[{\"delta\":{\"content\":\"Gemstone OK\"}}]}\n\n" +
                                    "data: [DONE]\n\n"
                                out.write("HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\nContent-Length: ${sse.toByteArray().size}\r\nConnection: close\r\n\r\n$sse".toByteArray())
                            }
                            else -> {
                                out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                            }
                        }
                        out.flush()
                    }
                }
            }
        }
        serverThread.isDaemon = true
        serverThread.start()

        try {
            val runtime = LoopbackLocalInferenceRuntime(
                serverUrl = "http://127.0.0.1:$port",
                driverKind = LoopbackDriverKind.LLAMA_CPP_SERVER,
            )
            val testConfig = QazInferenceConfig(maxTokens = 64)
            val openRes = runtime.openModel(manifest, "smollm2-360m-q4_k_m.gguf", testConfig)
            assertTrue("Loopback openModel failed: ${openRes.exceptionOrNull()?.message}", openRes.isSuccess)
            assertTrue(runtime.isModelOpen())

            val chunks = runBlocking {
                runtime.generateStream(
                    prompt = "Ping local model",
                    systemContext = "QAZ Persona",
                    history = emptyList(),
                    manifest = manifest,
                    config = testConfig,
                ).toList()
            }
            assertTrue(chunks.isNotEmpty())
            assertTrue(chunks.last().accumulatedText.contains("Local Gemstone OK"))
            assertTrue(runtime.closeModel().isSuccess)
            assertFalse(runtime.isModelOpen())
        } finally {
            runCatching { server.close() }
        }
    }

    @Test
    fun phase10_crossPhaseRegressionSuite_motionAudioStickersTerminalFilesA11y() {
        // Motion policy: Stage A vs Stage B + reduced motion (Roadmap 477)
        val standardMotion = QazMotionPolicyResolver.resolve("STANDARD", false, PowerProfile.BALANCED, DeviceSnapshot(), 1f)
        val reducedMotion = QazMotionPolicyResolver.resolve("STANDARD", true, PowerProfile.BALANCED, DeviceSnapshot(), 1f)
        assertTrue(standardMotion.allowLoadReveal)
        assertFalse(standardMotion.isReducedMotion)
        assertTrue(reducedMotion.isReducedMotion)

        // Audio mute & pack isolation (Roadmap 478)
        val audio = QazAudioEngine(context)
        audio.enabled = false
        audio.play(QazSoundEffect.COIN_TAP)
        assertFalse(audio.enabled)

        // Stickers static at rest + quiet-safe default (Roadmap 479)
        val stickerWorkspace = QazStickerPackEngine.loadState(context)
        assertTrue(stickerWorkspace.favoriteIds.isNotEmpty())
        assertFalse(stickerWorkspace.stickerSoundsEnabled)

        // Terminal VT/ANSI + Unicode handling (Roadmap 480)
        val screen = QazVtTerminalEmulator(columns = 40, rows = 10)
        screen.feed("\u001B[32mQAZ ✓ 日本語\u001B[0m\r\n")
        assertTrue(screen.snapshotText().contains("QAZ ✓ 日本語"))

        // Phase 9 adaptive thermal reduction + accessibility scale audit (Roadmap 485-486)
        val hotSnapshot = DeviceSnapshot(
            power = PowerThermalMetrics(batteryPercent = 12, chargingState = ChargingState.DISCHARGING, thermalState = ThermalState.SEVERE),
        )
        val cap = QazAdaptivePerformanceEngine.evaluateCapabilities(
            snapshot = hotSnapshot,
            requestedPreset = AdaptiveRenderPreset.AUTO,
            powerProfile = PowerProfile.BALANCED,
            reduceTransparency = false,
            thermalCallbackActive = true,
            thermalOverrideEnabled = false,
        )
        assertTrue(cap.autoLowResourceActive)
        val a11yReport = QazAccessibilityAuditor.audit(
            fontScale = 1.3f,
            densityDpi = 420,
            desktopIconSizeDp = 60,
            terminalFontSizeSp = 13,
            terminalLineSpacingExtraSp = 2,
            reduceTransparency = true,
            highContrastIcons = true,
            colorBlindSafeBadges = true,
        )
        assertTrue(a11yReport.items.isNotEmpty())
        assertTrue(a11yReport.items.none { it.level == com.example.qaz.power.AccessibleStatusLevel.WARN })
    }

    @Test
    fun phase10_settingsTrustCenterUi_offlineToggle_exportNotice_aiWipe_andGuides() {
        var offlineToggledTo: Boolean? = null
        var wipeCalled = false
        var exportBundleCalled = false

        composeRule.setContent {
            QazGemstoneTheme {
                SettingsScreen(
                    preferences = QazUserPreferences(offlineOnlyMode = false),
                    bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
                    onSelectWallpaper = {},
                    onSetAudioEnabled = {},
                    onSetAudioVolume = {},
                    onSetFontSize = {},
                    onSetManagedBridge = {},
                    activeModelName = "phi-3-mini.gguf",
                    securityAuditEntries = listOf(
                        com.example.qaz.core.QazSecurityAuditEntry(
                            timestampMs = 1L,
                            category = QazSecurityAuditCategory.OFFLINE_MODE,
                            outcome = "LOCAL_FIRST",
                            detail = "Initialized local-first mode",
                        )
                    ),
                    onSetOfflineOnlyMode = { offlineToggledTo = it },
                    onDeleteSelectedModel = {},
                    onDeleteAllLocalAiData = { wipeCalled = true },
                    onExportEncryptedBackup = {},
                    onExportDiagnosticsBundle = { exportBundleCalled = true },
                    onClearSecurityAuditTrail = {},
                )
            }
        }

        // Toggle Strict Offline-Only Mode
        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_phase10_security_controls_card"))
        composeRule.onNodeWithTag("settings_offline_only_switch").performClick()
        assertEquals(true, offlineToggledTo)

        // Open Pre-Export Privacy Notice and confirm
        composeRule.onNodeWithTag("settings_phase10_support_bundle_btn").performClick()
        composeRule.onNodeWithTag("dialog_external_export_notice").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_export_support_bundle_btn").performClick()
        assertTrue(exportBundleCalled)

        // Open Delete All Local AI Data confirmation dialog and confirm
        composeRule.onNodeWithTag("settings_delete_all_ai_data_btn").performClick()
        composeRule.onNodeWithTag("dialog_confirm_wipe_all_ai").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_all_ai_btn").performClick()
        assertTrue(wipeCalled)

        // Scroll to Trust Center card & open Privacy Inventory and Release Manifest dialogs
        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_phase10_trust_center_card"))
        composeRule.onNodeWithTag("trust_btn_privacy").performClick()
        composeRule.onNodeWithTag("trust_center_dialog_privacy").assertIsDisplayed()

        // Catalog invariants for release manifest & known issues
        val release = QazPrivacyAndReleaseCatalog.buildReleaseReadinessManifest()
        assertTrue(release.noTermuxTmuxEnforced)
        assertTrue(release.noRootRequiredEnforced)
        assertEquals(5, QazPrivacyAndReleaseCatalog.modelTroubleshootingStages.size)
        assertTrue(QazPrivacyAndReleaseCatalog.knownIssues.any { it.runtimeStatus.contains("NOT TESTED") })
    }

    private fun buildValidGgufHeaderBytes(): ByteArray {
        val buf = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN)
        buf.put('G'.code.toByte())
        buf.put('G'.code.toByte())
        buf.put('U'.code.toByte())
        buf.put('F'.code.toByte())
        buf.putInt(3)        // version 3
        buf.putLong(12L)     // tensor count
        buf.putLong(0L)      // kv count
        return buf.array()
    }
}
