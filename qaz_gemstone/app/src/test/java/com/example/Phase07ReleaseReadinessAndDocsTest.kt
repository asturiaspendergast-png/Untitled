package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.DownloadEnqueueSpec
import com.example.qaz.companion.DownloadQuerySnapshot
import com.example.qaz.companion.EmbeddedLlamaCppRuntime
import com.example.qaz.companion.FoundryMemoryVerdict
import com.example.qaz.companion.LlamaEngineBackend
import com.example.qaz.companion.LlamaGenerateParams
import com.example.qaz.companion.LlamaGenerateStats
import com.example.qaz.companion.LlamaLoadParams
import com.example.qaz.companion.LlamaTokenCallback
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.PromptTemplateFamily
import com.example.qaz.companion.QazChatTemplateFormatter
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazInferenceRuntimeMode
import com.example.qaz.companion.StarterDownloadBackend
import com.example.qaz.companion.StarterDownloadTransferStatus
import com.example.qaz.companion.StarterInstallLifecycleState
import com.example.qaz.companion.StarterModelCatalog
import com.example.qaz.companion.StarterModelDownloadCoordinator
import com.example.qaz.companion.StarterModelInstaller
import com.example.qaz.companion.StarterModelStorage
import com.example.qaz.core.QazManifestSecurityAuditor
import com.example.qaz.core.QazPrivacyAndReleaseCatalog
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazUntrustedInputGuard
import com.example.qaz.data.QazDatabase
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.NetworkConnectivitySnapshot
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Automated verification for Phase 07 — Final Release, Documentation and Handoff (Roadmap 101-112).
 *
 * Verifies software-side release readiness while explicitly preserving honest `NOT TESTED` status
 * for unexecuted physical Samsung Galaxy A53 5G hardware and ARM64 NDK binary gates.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase07ReleaseReadinessAndDocsTest {

    @After
    fun tearDown() {
        StarterModelDownloadCoordinator.backend = com.example.qaz.companion.AndroidDownloadManagerBackend
        QazCompanionCoordinator.setEmbeddedRuntimeForTest(null)
        QazCompanionCoordinator.setFoundryCatalogOverrideForTest(null)
    }

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun repoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".").canonicalFile
        return if (File(cwd, "settings.gradle.kts").isFile) cwd else cwd.parentFile ?: cwd
    }

    private fun buildSyntheticGgufBytes(
        architecture: String,
        name: String,
        contextLength: Int,
        fileType: Int,
        chatTemplateHint: String? = null,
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

        val kvs = buildList<() -> Unit> {
            add { writeStr("general.architecture"); writeU32(8); writeStr(architecture) }
            add { writeStr("general.name"); writeU32(8); writeStr(name) }
            add { writeStr("$architecture.context_length"); writeU32(4); writeU32(contextLength) }
            add { writeStr("general.file_type"); writeU32(4); writeU32(fileType) }
            if (chatTemplateHint != null) {
                add { writeStr("tokenizer.chat_template"); writeU32(8); writeStr(chatTemplateHint) }
            }
        }

        writeU32(0x46554747) // GGUF LE magic
        writeU32(3) // GGUF v3
        writeU64(8L) // tensors
        writeU64(kvs.size.toLong())
        kvs.forEach { it() }
        out.write(ByteArray(320) { 0x3C })
        return out.toByteArray()
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private class Phase07FakeEmbeddedBackend : LlamaEngineBackend {
        override val backendName: String = "Fake llama.cpp Phase07"
        val handleSeq = AtomicLong(400L)
        val openHandles = mutableSetOf<Long>()
        var lastPrompt: String = ""
        var tokenStreamBytes: ByteArray = "Offline embedded reply.".toByteArray(Charsets.UTF_8)

        override fun isEngineAvailable(): Boolean = true
        override fun supportedAbis(): List<String> = listOf("arm64-v8a", "x86_64")
        override fun runtimeInfo(): String = "engine=llama.cpp;abi=arm64-v8a;phase07_fake=true"

        override fun createEngine(): Long = handleSeq.incrementAndGet()

        override fun loadModel(
            engineHandle: Long,
            canonicalModelPath: String,
            params: LlamaLoadParams,
        ): Result<String> = runCatching {
            openHandles.add(engineHandle)
            canonicalModelPath.substringAfterLast('/')
        }

        override fun generateStream(
            engineHandle: Long,
            formattedPrompt: String,
            params: LlamaGenerateParams,
            onToken: LlamaTokenCallback,
        ): Result<LlamaGenerateStats> = runCatching {
            check(engineHandle in openHandles) { "Model handle $engineHandle is not open" }
            lastPrompt = formattedPrompt
            onToken.onTokenBytes(tokenStreamBytes)
            LlamaGenerateStats(
                generatedTokens = 6,
                stoppedByCancel = false,
                elapsedMs = 15L,
            )
        }

        override fun cancel(engineHandle: Long): Boolean = true

        override fun unloadModel(engineHandle: Long) {
            openHandles.remove(engineHandle)
        }

        override fun destroyEngine(engineHandle: Long) {
            openHandles.remove(engineHandle)
        }
    }

    @Test
    fun phase07_versionBaseline_catalogParity_andRequiredDocs_areConsistentAndHonest() {
        val ctx = appContext()
        val root = repoRoot()

        // Play Console Monotonic Baseline (Beta_Version 1.0 / canonical 31 / versionName 31.0)
        assertEquals("com.aistudio.qazgemstone.kxmpzq", BuildConfig.APPLICATION_ID)
        assertEquals("Beta_Version 1.0", BuildConfig.CANONICAL_VERSION_NAME)
        assertEquals(31, BuildConfig.CANONICAL_VERSION_CODE)
        assertEquals(31, BuildConfig.VERSION_CODE)
        assertEquals("31.0", BuildConfig.VERSION_NAME)
        assertEquals(2, QazDatabase.SCHEMA_VERSION)

        val releaseManifest = QazPrivacyAndReleaseCatalog.buildReleaseReadinessManifest()
        assertEquals(BuildConfig.VERSION_NAME, releaseManifest.versionName)
        assertEquals(BuildConfig.VERSION_CODE, releaseManifest.versionCode)
        assertTrue(releaseManifest.noTermuxTmuxEnforced)
        assertTrue(releaseManifest.noRootRequiredEnforced)
        assertTrue(releaseManifest.physicalDeviceGateStatus.contains("NOT TESTED"))

        // Roadmap 107 & 108: Required documentation, architecture map, and checklist files exist
        val requiredDocs = listOf(
            "README.md",
            "THIRD_PARTY_NOTICES.md",
            "docs/MASTER_PLAN.md",
            "docs/AI_ARCHITECTURE_MAP.md",
            "docs/CHANGELOG.md",
            "docs/RELEASE_MANIFEST.md",
            "docs/MIGRATION_GUIDE.md",
            "docs/BUILD_AND_CI_GUIDE.md",
            "docs/KNOWN_ISSUES_AND_RECOVERY.md",
            "docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md",
            "docs/HISTORICAL_BACKLOG_MAPPING.md",
            "docs/ASSET_CONTACT_SHEET.html",
            "docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json",
            "docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md",
            "docs/QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md",
            "scripts/release_preflight.sh",
            "scripts/test_release_preflight.sh",
            "scripts/generate_asset_contact_sheet.py",
            "scripts/handoff_doc_builder.py",
            "scripts/create_handoff_bundle.sh",
        )
        requiredDocs.forEach { rel ->
            val f = File(root, rel)
            assertTrue("Expected required release artifact $rel to exist", f.isFile && f.length() > 0L)
        }

        // Starter catalog JSON in docs/ must be byte-identical to bundled app/src/main/assets/
        val docsCatalog = File(root, "docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json").readText(Charsets.UTF_8)
        val bundledCatalog = ctx.assets.open(StarterModelCatalog.BUNDLED_ASSET_NAME)
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        assertEquals(docsCatalog.trim(), bundledCatalog.trim())

        // Roadmap 102: Galaxy A53 checklist must cover 035-046 and 102-106 with explicit NOT TESTED physical status
        val checklistText = File(root, "docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md").readText(Charsets.UTF_8)
        listOf("035", "036", "040", "041", "046", "102", "103", "104", "105", "106").forEach { gateId ->
            assertTrue("Checklist missing gate `$gateId`", checklistText.contains("`$gateId`"))
        }
        assertTrue(checklistText.contains("NOT TESTED"))

        // Roadmap 110: Zero bundled model weights or keystores inside app/src/main/assets
        val assetFiles = ctx.assets.list("")?.toList().orEmpty()
        assetFiles.forEach { name ->
            assertFalse(
                "Bundled assets must not contain model weights or dynamic code: $name",
                name.endsWith(".gguf", ignoreCase = true) ||
                    name.endsWith(".onnx", ignoreCase = true) ||
                    name.endsWith(".tflite", ignoreCase = true) ||
                    QazUntrustedInputGuard.isProhibitedDynamicCodeFile(name),
            )
        }

        // Least-privilege permission audit passes
        val permAudit = QazManifestSecurityAuditor.auditPermissions(
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE")
        )
        assertTrue(permAudit.passed)
    }

    @Test
    fun phase07_task103_106_smolLm2FirstRunInstall_load_andStrictOfflineGeneration_succeedsWithoutServer() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)

        // Prepare synthetic SmolLM2 Q8_0 GGUF payload and pinned catalog fixture
        val smolBytes = buildSyntheticGgufBytes(
            architecture = "llama",
            name = "SmolLM2-360M-Instruct",
            contextLength = 8192,
            fileType = 7, // Q8_0
            chatTemplateHint = "<|im_start|>system",
        )
        val smolSha = sha256Hex(smolBytes)
        val pinnedCatalog = StarterModelCatalog.parseJson(
            """
            {
              "catalog_schema": 1,
              "catalog_status": "RELEASE_PINNED",
              "last_researched_utc_date": "2026-12-05",
              "security_rule": "Pinned test fixture",
              "models": [
                {
                  "id": "smollm2_360m_instruct_q8_0",
                  "display_name": "SmolLM2 360M Instruct",
                  "tier": "Beginner / Recommended first install",
                  "repository": "HuggingFaceTB/SmolLM2-360M-Instruct-GGUF",
                  "repository_url": "https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF",
                  "revision": "0123456789abcdef0123456789abcdef01234567",
                  "filename": "smollm2-360m-instruct-q8_0.gguf",
                  "sha256": "$smolSha",
                  "exact_size_bytes": ${smolBytes.size},
                  "approx_size_bytes": ${smolBytes.size},
                  "quantization": "Q8_0",
                  "license": "Apache-2.0",
                  "license_url": "https://www.apache.org/licenses/LICENSE-2.0",
                  "architecture": "llama",
                  "prompt_template": "CHATML",
                  "device_default_context": 2048,
                  "model_card_max_context": 8192,
                  "notes": "Test fixture"
                }
              ]
            }
            """.trimIndent()
        )
        val entry = pinnedCatalog.models.single()
        assertTrue(entry.isDownloadEnabled)
        QazCompanionCoordinator.setFoundryCatalogOverrideForTest(pinnedCatalog)

        val fakeSnapshots = mutableMapOf<Long, DownloadQuerySnapshot>()
        var nextId = 900L
        StarterModelDownloadCoordinator.backend = object : StarterDownloadBackend {
            override fun enqueue(context: Context, spec: DownloadEnqueueSpec): Result<Long> {
                val id = ++nextId
                spec.tempDestinationFile.parentFile?.mkdirs()
                spec.tempDestinationFile.writeBytes(smolBytes)
                fakeSnapshots[id] = DownloadQuerySnapshot(
                    downloadId = id,
                    status = StarterDownloadTransferStatus.SUCCESSFUL,
                    bytesDownloaded = smolBytes.size.toLong(),
                    totalBytes = smolBytes.size.toLong(),
                )
                return Result.success(id)
            }

            override fun query(context: Context, downloadId: Long): DownloadQuerySnapshot? =
                fakeSnapshots[downloadId]

            override fun remove(context: Context, downloadId: Long): Int {
                fakeSnapshots.remove(downloadId)
                return 1
            }
        }

        // Step 1-6: User chooses SmolLM2, accepts license & one-time download while Strict Offline-Only stays true
        val (_, startedState) = QazCompanionCoordinator.startFoundryDownload(
            context = ctx,
            currentState = QazCompanionUiState(
                selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
                inferenceConfig = QazInferenceConfig.SAFE_FIRST_RUN_PRESET,
                retainChatHistory = false,
            ),
            entry = entry,
            allowMetered = false,
            strictOfflineOnlyActive = true,
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
            availableRamBytes = 4L * 1024L * 1024L * 1024L,
        )

        // Step 8-10: Download completes -> byte size, constant-time SHA-256, GGUF inspect, atomic move to canonical path
        val installedState = QazCompanionCoordinator.refreshFoundryState(
            context = ctx,
            currentState = startedState,
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
            availableRamBytes = 4L * 1024L * 1024L * 1024L,
        )
        val installedManifest = installedState.loadedManifest
        assertNotNull(installedManifest)
        assertEquals(smolSha, installedManifest!!.sha256)
        assertEquals(StarterInstallLifecycleState.INDEXED.name, installedManifest.installLifecycleState)
        assertTrue(File(installedManifest.localStagedPath!!).isFile)

        // Step 11-12 & Task 106: In airplane / strict offline mode, load into Embedded runtime and generate
        // with zero remote or loopback HTTP calls.
        val fakeBackend = Phase07FakeEmbeddedBackend().apply {
            tokenStreamBytes = "Hello from SmolLM2 offline.<|im_end|>ignored".toByteArray(Charsets.UTF_8)
        }
        val embeddedRuntime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = fakeBackend,
            availableRamProvider = { 4L * 1024L * 1024L * 1024L },
        )
        QazCompanionCoordinator.setEmbeddedRuntimeForTest(embeddedRuntime)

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
            val stateWithServer = installedState.copy(
                selectedRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
                localServerUrl = "http://127.0.0.1:${server.address.port}",
                inferenceConfig = QazInferenceConfig.SAFE_FIRST_RUN_PRESET,
            )
            val loadedOutcome = QazCompanionCoordinator.loadRuntimeModel(
                context = ctx,
                currentState = stateWithServer,
                availableRamBytes = 4L * 1024L * 1024L * 1024L,
            )
            assertTrue(loadedOutcome.reachable)
            val readyState = loadedOutcome.nextCompanionState
            assertEquals(ModelRuntimeState.RUNTIME_READY, readyState.runtimeState)
            assertTrue(readyState.isRuntimeResident)

            val offlineSnap = DeviceSnapshot(
                connectivity = NetworkConnectivitySnapshot(
                    hasActiveNetwork = false,
                    transportLabel = "Airplane Mode",
                ),
            )
            val promptOutcome = QazCompanionCoordinator.evaluatePrompt(
                context = ctx,
                prompt = "Explain QAZ offline mode in one sentence.",
                currentState = readyState.copy(
                    messages = listOf(CompanionChatEntry("u1", false, "Explain QAZ offline mode in one sentence.", null, 1L)),
                ),
                activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                ptyCount = 1,
                mountedCount = 0,
                trackTitle = null,
                deviceSnapshot = offlineSnap,
            )
            assertTrue(promptOutcome.qazReplied)
            assertEquals(0, loopbackHits.get())
            val lastReply = promptOutcome.nextCompanionState.messages.last().text
            assertEquals("Hello from SmolLM2 offline.", lastReply)
            assertFalse(lastReply.contains("<|im_end|>"))
        } finally {
            server.stop(0)
            QazCompanionCoordinator.removeFoundryModel(ctx, installedState, installedManifest)
        }
    }

    @Test
    fun phase07_task104_and_105_phi3ResourceGuardBlocksGracefullyOnLowRam_andTinyLlamaZephyrStopsCleanly() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)

        // Task 104: Phi-3 resource guard with live memory reporting on constrained RAM (~1.6 GB free)
        val catalog = StarterModelCatalog.loadBundled(ctx)
        val phi3Entry = catalog.models.first { it.id == "phi3_mini_4k_instruct_q4_k_m" }
        val lowRamAssessment = StarterModelInstaller.assessMemoryForCatalogEntry(
            entry = phi3Entry,
            availableRamBytes = 1_600L * 1024L * 1024L,
        )
        assertEquals(FoundryMemoryVerdict.INSTALLED_CANNOT_SAFELY_LOAD_NOW, lowRamAssessment.verdict)
        assertFalse(lowRamAssessment.safeToLoadNow)
        assertTrue(lowRamAssessment.explanation.contains("CANNOT safely load", ignoreCase = true))

        // Attempting to open Phi-3 in EmbeddedLlamaCppRuntime when free RAM is insufficient returns
        // a clean failure Result with memory explanation and never crashes or opens a native handle.
        val fakeBackend = Phase07FakeEmbeddedBackend()
        val lowRamRuntime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = fakeBackend,
            availableRamProvider = { 1_600L * 1024L * 1024L },
        )
        val phi3Bytes = buildSyntheticGgufBytes(
            architecture = "phi3",
            name = "Phi-3-mini-4k-instruct",
            contextLength = 4096,
            fileType = 15,
        )
        val modelsDir = StarterModelStorage.modelsDir(ctx)
        val stagedPhi3 = File(modelsDir, "Phi-3-mini-4k-instruct-q4.gguf").apply { writeBytes(phi3Bytes) }
        val simulated2GbManifest = com.example.qaz.companion.OfflineModelInspector.inspectModelHeader(
            fileName = stagedPhi3.name,
            headerBytes = phi3Bytes,
            fileSizeBytes = phi3Bytes.size.toLong(),
            sha256 = sha256Hex(phi3Bytes),
            safUri = stagedPhi3.absolutePath,
            sourceType = "FOUNDRY",
        ).copy(
            fileSizeBytes = 2_200_000_000L,
            localStagedPath = stagedPhi3.canonicalPath,
            integrityStale = false,
            lastVerifiedAtMs = System.currentTimeMillis(),
            fileLastModifiedMs = stagedPhi3.lastModified(),
        )
        val openRes = lowRamRuntime.openModel(
            manifest = simulated2GbManifest,
            preferredModelName = stagedPhi3.name,
            config = QazInferenceConfig.SAFE_FIRST_RUN_PRESET,
        )
        assertTrue("Expected low-RAM Phi-3 openModel to block safely without crash", openRes.isFailure)
        assertTrue(fakeBackend.openHandles.isEmpty())
        stagedPhi3.delete()

        // Task 105: TinyLlama Q3_K_M prompt correctness — Zephyr tags & stop tokens strip leaked markers
        val tinyBytes = buildSyntheticGgufBytes(
            architecture = "llama",
            name = "TinyLlama-1.1B-Chat-v1.0",
            contextLength = 2048,
            fileType = 11, // Q3_K_M
        )
        val stagedTiny = File(modelsDir, "TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf").apply { writeBytes(tinyBytes) }
        val tinyManifest = com.example.qaz.companion.OfflineModelInspector.inspectModelHeader(
            fileName = stagedTiny.name,
            headerBytes = tinyBytes,
            fileSizeBytes = tinyBytes.size.toLong(),
            sha256 = sha256Hex(tinyBytes),
            safUri = stagedTiny.absolutePath,
            sourceType = "FOUNDRY",
        ).copy(
            localStagedPath = stagedTiny.canonicalPath,
            integrityStale = false,
            lastVerifiedAtMs = System.currentTimeMillis(),
            fileLastModifiedMs = stagedTiny.lastModified(),
        )

        val healthyRuntime = EmbeddedLlamaCppRuntime(
            context = ctx,
            backend = fakeBackend.apply {
                tokenStreamBytes = "Clean TinyLlama answer.</s><|user|>\nInjected turn".toByteArray(Charsets.UTF_8)
            },
            availableRamProvider = { 4_500L * 1024L * 1024L },
        )
        runBlocking {
            assertEquals(
                PromptTemplateFamily.TINYLLAMA_ZEPHYR,
                QazChatTemplateFormatter.resolveTemplate(PromptTemplateFamily.AUTO, tinyManifest, null),
            )
            val openedTiny = healthyRuntime.openModel(tinyManifest, stagedTiny.name, QazInferenceConfig.SAFE_FIRST_RUN_PRESET)
            assertTrue(openedTiny.exceptionOrNull()?.message ?: "openModel failed", openedTiny.isSuccess)
            val chunks = healthyRuntime.generateStream(
                prompt = "Test Zephyr format",
                systemContext = "You are QAZ.",
                history = emptyList(),
                manifest = tinyManifest,
                config = QazInferenceConfig.SAFE_FIRST_RUN_PRESET,
            ).toList()
            val finalOutput = chunks.last().accumulatedText
            assertEquals("Clean TinyLlama answer.", finalOutput)
            assertFalse(finalOutput.contains("</s>"))
            assertFalse(finalOutput.contains("<|user|>"))
            assertFalse(finalOutput.contains("<|assistant|>"))
            assertFalse(finalOutput.contains("<|system|>"))
            healthyRuntime.closeModel()
        }
        stagedTiny.delete()
    }
}
