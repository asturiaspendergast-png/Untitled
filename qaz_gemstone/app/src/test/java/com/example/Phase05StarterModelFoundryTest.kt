package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.DownloadEnqueueSpec
import com.example.qaz.companion.DownloadQuerySnapshot
import com.example.qaz.companion.FoundryMemoryVerdict
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.StarterDownloadBackend
import com.example.qaz.companion.StarterDownloadTransferStatus
import com.example.qaz.companion.StarterInstallAuthorization
import com.example.qaz.companion.StarterInstallLifecycleState
import com.example.qaz.companion.StarterModelCatalog
import com.example.qaz.companion.StarterModelDownloadCoordinator
import com.example.qaz.companion.StarterModelInstaller
import com.example.qaz.companion.StarterModelStorage
import com.example.qaz.companion.StarterPinStatus
import com.example.qaz.core.QazSecurityAuditCategory
import com.example.qaz.core.QazSecurityAuditLog
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.ui.theme.QazGemstoneTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase05StarterModelFoundryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        StarterModelDownloadCoordinator.backend = com.example.qaz.companion.AndroidDownloadManagerBackend
        QazCompanionCoordinator.setFoundryCatalogOverrideForTest(null)
    }

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    private fun buildSyntheticGgufBytes(
        architecture: String = "llama",
        name: String = "SmolLM2-360M-Instruct",
        contextLength: Int = 2048,
        fileType: Int = 7, // Q8_0
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun writeU32(v: Int) {
            out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
        }
        fun writeU64(v: Long) {
            out.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(v).array())
        }
        fun writeGgufString(s: String) {
            val bytes = s.toByteArray(Charsets.UTF_8)
            writeU64(bytes.size.toLong())
            out.write(bytes)
        }
        writeU32(0x46554747) // GGUF LE magic
        writeU32(3) // GGUF v3
        writeU64(4L) // tensor count
        writeU64(4L) // kv count
        writeGgufString("general.architecture")
        writeU32(8)
        writeGgufString(architecture)
        writeGgufString("general.name")
        writeU32(8)
        writeGgufString(name)
        writeGgufString("$architecture.context_length")
        writeU32(4)
        writeU32(contextLength)
        writeGgufString("general.file_type")
        writeU32(4)
        writeU32(fileType)
        out.write(ByteArray(257) { 0x2A })
        return out.toByteArray()
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun pinnedCatalogJson(
        payloadSha256: String,
        exactBytes: Long,
        revision: String = "1234567890abcdef1234567890abcdef12345678",
        catalogStatus: String = "RELEASE_PINNED",
    ): String = """
        {
          "catalog_schema": 1,
          "catalog_status": "$catalogStatus",
          "last_researched_utc_date": "2026-12-05",
          "security_rule": "Test fixture pinned catalog.",
          "models": [
            {
              "id": "smollm2_360m_instruct_q8_0",
              "display_name": "SmolLM2 360M Instruct",
              "tier": "Beginner / Recommended first install",
              "repository": "HuggingFaceTB/SmolLM2-360M-Instruct-GGUF",
              "repository_url": "https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF",
              "revision": "$revision",
              "filename": "smollm2-360m-instruct-q8_0.gguf",
              "sha256": "$payloadSha256",
              "exact_size_bytes": $exactBytes,
              "approx_size_bytes": $exactBytes,
              "quantization": "Q8_0",
              "license": "Apache-2.0",
              "license_url": "https://www.apache.org/licenses/LICENSE-2.0",
              "architecture": "llama",
              "prompt_template": "CHATML",
              "device_default_context": 2048,
              "model_card_max_context": 8192,
              "notes": "Pinned test fixture."
            }
          ]
        }
    """.trimIndent()

    @Test
    fun bundled_catalog_loads_offline_with_three_models_and_fail_closed_pins() {
        val ctx = appContext()
        val loaded = StarterModelCatalog.loadBundled(ctx)
        assertNull(loaded.loadError)
        assertEquals(1, loaded.schemaVersion)
        assertEquals(3, loaded.models.size)

        val smol = loaded.models[0]
        val tiny = loaded.models[1]
        val phi3 = loaded.models[2]

        assertEquals("smollm2-360m-instruct-q8_0.gguf", smol.filename)
        assertEquals("TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf", tiny.filename)
        assertEquals("Phi-3-mini-4k-instruct-q4.gguf", phi3.filename)
        assertTrue(tiny.isCommunityQuantization)
        assertTrue(tiny.attributionNote.contains("TensorBlock", ignoreCase = true))

        // Draft catalog must fail closed for every PIN_REQUIRED entry
        loaded.models.forEach { entry ->
            assertEquals(StarterPinStatus.UNPINNED_DRAFT, entry.pinStatus)
            assertFalse("Unpinned row ${entry.id} must have download disabled", entry.isDownloadEnabled)
            assertNull(entry.resolvedDownloadUrl)
            assertFalse(entry.pinValidationReason.isNullOrBlank())
        }
    }

    @Test
    fun catalog_rejects_branch_names_bad_hashes_non_https_and_constructs_strict_urls() {
        val validSha = "a".repeat(64)
        val validRev = "0123456789abcdef0123456789abcdef01234567"

        // Branch names like "main" MUST be rejected (Roadmap 068)
        val mainBranchCatalog = StarterModelCatalog.parseJson(
            pinnedCatalogJson(validSha, 1024L, revision = "main"),
        )
        assertFalse(mainBranchCatalog.models.single().isDownloadEnabled)
        assertNull(mainBranchCatalog.models.single().resolvedDownloadUrl)

        // Malformed SHA-256 MUST disable download (Roadmap 069)
        val badShaCatalog = StarterModelCatalog.parseJson(
            pinnedCatalogJson("not-a-sha", 1024L, revision = validRev),
        )
        assertFalse(badShaCatalog.models.single().isDownloadEnabled)

        // Valid pinned row produces exact HTTPS Hugging Face resolve URL only (Roadmap 075)
        val goodCatalog = StarterModelCatalog.parseJson(
            pinnedCatalogJson(validSha, 1024L, revision = validRev),
        )
        val goodEntry = goodCatalog.models.single()
        assertTrue(goodEntry.isDownloadEnabled)
        assertEquals(
            "https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF/resolve/$validRev/smollm2-360m-instruct-q8_0.gguf?download=true",
            goodEntry.resolvedDownloadUrl,
        )
        assertFalse(StarterModelCatalog.verifyUrlMatchesEntry(goodEntry, "http://huggingface.co/foo.gguf"))
        assertFalse(StarterModelCatalog.verifyUrlMatchesEntry(goodEntry, "https://evil.example/foo.gguf"))
        assertTrue(StarterModelCatalog.constructPinnedDownloadUrl("repo/ok", "main", "m.gguf").isFailure)
        assertTrue(StarterModelCatalog.constructPinnedDownloadUrl("repo/ok", validRev, "../evil.gguf").isFailure)
        assertTrue(StarterModelCatalog.constructPinnedDownloadUrl("repo/ok", validRev, "evil.so").isFailure)
    }

    @Test
    fun storage_reserve_and_memory_fit_are_checked_independently() {
        val ctx = appContext()
        val bundled = StarterModelCatalog.loadBundled(ctx)
        val smol = bundled.models.first { it.id == "smollm2_360m_instruct_q8_0" }
        val phi3 = bundled.models.first { it.id == "phi3_mini_4k_instruct_q4_k_m" }

        // Disk check: require model size + 256 MB reserve (Roadmap 072)
        val lowDisk = StarterModelStorage.checkStorageForModel(
            context = ctx,
            expectedModelBytes = smol.effectiveSizeBytes,
            availableBytesOverride = smol.effectiveSizeBytes + 32L * 1024L * 1024L,
        )
        assertFalse(lowDisk.hasEnoughSpace)
        assertTrue(lowDisk.recoveryGuidance?.contains("Insufficient storage") == true)

        val okDisk = StarterModelStorage.checkStorageForModel(
            context = ctx,
            expectedModelBytes = smol.effectiveSizeBytes,
            availableBytesOverride = smol.effectiveSizeBytes + StarterModelStorage.SAFETY_RESERVE_BYTES + 10L * 1024L * 1024L,
        )
        assertTrue(okDisk.hasEnoughSpace)

        // Memory check evaluated separately from file size (Roadmap 073):
        // 1500 MB free RAM allows SmolLM2 (~775 MB + 512 MB reserve), but blocks Phi-3 (~2.9 GB + 512 MB reserve).
        val constrainedRamBytes = 1500L * 1024L * 1024L
        val smolMem = StarterModelInstaller.assessMemoryForCatalogEntry(smol, constrainedRamBytes)
        val phi3Mem = StarterModelInstaller.assessMemoryForCatalogEntry(phi3, constrainedRamBytes)
        assertTrue(smolMem.safeToLoadNow)
        assertFalse(phi3Mem.safeToLoadNow)
        assertEquals(FoundryMemoryVerdict.INSTALLED_CANNOT_SAFELY_LOAD_NOW, phi3Mem.verdict)
        assertTrue(phi3Mem.fileSizeRamWarning.contains("file size is NOT a reliable RAM estimate", ignoreCase = true))
    }

    @Test
    fun guided_download_reattachment_cancellation_and_end_to_end_verification_work_with_offline_mode_intact() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)
        QazSecurityAuditLog.clear(ctx)
        OfflineModelInspector.clearAllRegistryAndStagedModels(ctx)

        val ggufBytes = buildSyntheticGgufBytes(architecture = "llama", contextLength = 2048, fileType = 7)
        val ggufSha = sha256Hex(ggufBytes)
        val catalog = StarterModelCatalog.parseJson(
            pinnedCatalogJson(ggufSha, ggufBytes.size.toLong()),
        )
        val entry = catalog.models.single()
        QazCompanionCoordinator.setFoundryCatalogOverrideForTest(catalog)

        val capturedSpecs = mutableListOf<DownloadEnqueueSpec>()
        val fakeSnapshots = mutableMapOf<Long, DownloadQuerySnapshot>()
        val removedIds = mutableListOf<Long>()
        var nextId = 101L

        StarterModelDownloadCoordinator.backend = object : StarterDownloadBackend {
            override fun enqueue(context: Context, spec: DownloadEnqueueSpec): Result<Long> {
                val id = nextId++
                capturedSpecs.add(spec)
                fakeSnapshots[id] = DownloadQuerySnapshot(
                    downloadId = id,
                    status = StarterDownloadTransferStatus.RUNNING,
                    bytesDownloaded = ggufBytes.size.toLong() / 2L,
                    totalBytes = ggufBytes.size.toLong(),
                )
                return Result.success(id)
            }

            override fun query(context: Context, downloadId: Long): DownloadQuerySnapshot? =
                fakeSnapshots[downloadId]

            override fun remove(context: Context, downloadId: Long): Int {
                removedIds.add(downloadId)
                fakeSnapshots.remove(downloadId)
                return 1
            }
        }

        // Strict Offline-Only Mode default is true and stays true after download grant (Roadmap 071)
        val strictOffline = true
        val (_, startedState) = QazCompanionCoordinator.startFoundryDownload(
            context = ctx,
            currentState = QazCompanionUiState(),
            entry = entry,
            allowMetered = false,
            strictOfflineOnlyActive = strictOffline,
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
            availableRamBytes = 4L * 1024L * 1024L * 1024L,
        )
        assertEquals(1, capturedSpecs.size)
        val spec = capturedSpecs.single()
        assertFalse("Metered data must default to false", spec.allowMetered)
        assertFalse("Roaming must be false", spec.allowRoaming)
        assertTrue(spec.url.startsWith("https://huggingface.co/"))
        assertTrue(StarterModelStorage.isInsideModelsDir(ctx, spec.tempDestinationFile))

        val activeJob = startedState.foundryState.activeDownloads[entry.id]
        assertNotNull(activeJob)
        assertEquals(StarterInstallLifecycleState.DOWNLOADING, activeJob!!.lifecycleState)
        assertTrue(
            QazSecurityAuditLog.load(ctx).any {
                it.category == QazSecurityAuditCategory.OFFLINE_MODE && it.outcome == "SCOPED_DOWNLOAD_GRANT"
            },
        )

        // Simulate app restart & reattachment querying DownloadManager (Roadmap 077-078)
        val reattached = QazCompanionCoordinator.refreshFoundryState(
            context = ctx,
            currentState = QazCompanionUiState(),
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
            availableRamBytes = 4L * 1024L * 1024L * 1024L,
        )
        val polledJob = reattached.foundryState.activeDownloads[entry.id]
        assertNotNull(polledJob)
        assertEquals(50, polledJob!!.progressPercent)
        assertEquals(StarterDownloadTransferStatus.RUNNING, polledJob.transferStatus)

        // Test user cancellation removes partial file and never leaves model installed (Roadmap 079)
        File(polledJob.tempFilePath).writeBytes(ByteArray(32))
        val afterCancel = QazCompanionCoordinator.cancelFoundryDownload(ctx, reattached, entry.id)
        assertTrue(removedIds.contains(polledJob.downloadId))
        assertFalse(File(polledJob.tempFilePath).exists())
        assertTrue(afterCancel.foundryState.activeDownloads.isEmpty())
        assertNull(afterCancel.loadedManifest)

        // Test 1-byte corruption rejection & quarantine (Roadmap 080)
        val (_, restartedState) = QazCompanionCoordinator.startFoundryDownload(
            context = ctx,
            currentState = afterCancel,
            entry = entry,
            allowMetered = false,
            strictOfflineOnlyActive = true,
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
        )
        val job2 = restartedState.foundryState.activeDownloads[entry.id]!!
        val corrupted = ggufBytes.copyOf()
        corrupted[corrupted.size - 1] = (corrupted[corrupted.size - 1].toInt() xor 0x01).toByte()
        File(job2.tempFilePath).writeBytes(corrupted)
        fakeSnapshots[job2.downloadId] = DownloadQuerySnapshot(
            downloadId = job2.downloadId,
            status = StarterDownloadTransferStatus.SUCCESSFUL,
            bytesDownloaded = corrupted.size.toLong(),
            totalBytes = corrupted.size.toLong(),
        )
        val rejectedCorrupt = QazCompanionCoordinator.refreshFoundryState(
            context = ctx,
            currentState = restartedState,
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
        )
        assertFalse(File(job2.tempFilePath).exists())
        assertTrue(rejectedCorrupt.modelRegistry.isEmpty())
        assertTrue(rejectedCorrupt.importError?.contains("Integrity rejected", ignoreCase = true) == true)

        // Test clean verified download -> bounded GGUF inspection -> atomic install -> provenance -> export -> remove (Roadmap 080-085)
        val (_, validQueuedState) = QazCompanionCoordinator.startFoundryDownload(
            context = ctx,
            currentState = rejectedCorrupt.copy(importError = null),
            entry = entry,
            allowMetered = false,
            strictOfflineOnlyActive = true,
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
        )
        val job3 = validQueuedState.foundryState.activeDownloads[entry.id]!!
        File(job3.tempFilePath).writeBytes(ggufBytes)
        fakeSnapshots[job3.downloadId] = DownloadQuerySnapshot(
            downloadId = job3.downloadId,
            status = StarterDownloadTransferStatus.SUCCESSFUL,
            bytesDownloaded = ggufBytes.size.toLong(),
            totalBytes = ggufBytes.size.toLong(),
        )
        val installedState = QazCompanionCoordinator.refreshFoundryState(
            context = ctx,
            currentState = validQueuedState,
            availableStorageBytesOverride = 2L * 1024L * 1024L * 1024L,
            availableRamBytes = 4L * 1024L * 1024L * 1024L,
        )
        val manifest = installedState.loadedManifest
        assertNotNull(manifest)
        assertEquals(ggufSha, manifest!!.sha256)
        assertEquals("FOUNDRY", manifest.sourceType)
        assertEquals(entry.repository, manifest.sourceRepository)
        assertEquals(entry.revision, manifest.pinnedRevision)
        assertEquals(entry.license, manifest.licenseName)
        assertNotNull(manifest.licenseAcceptedAtMs)
        assertEquals(StarterInstallLifecycleState.INDEXED.name, manifest.installLifecycleState)
        assertFalse(File(job3.tempFilePath).exists())
        val canonicalFile = StarterModelStorage.canonicalModelFile(ctx, entry.filename)
        assertTrue(canonicalFile.isFile)
        assertEquals(canonicalFile.absolutePath, manifest.localStagedPath)
        assertEquals(ModelRuntimeState.INDEXED, installedState.runtimeState)

        // Export to SAF URI preserves bytes cleanly
        val exportTarget = File(ctx.cacheDir, "exported_smollm2.gguf")
        val (exportOk, _) = QazCompanionCoordinator.exportFoundryModelToUri(
            context = ctx,
            currentState = installedState,
            manifest = manifest,
            destinationUri = Uri.fromFile(exportTarget),
        )
        assertTrue(exportOk)
        assertEquals(ggufBytes.size.toLong(), exportTarget.length())
        exportTarget.delete()

        // Create chat history and a Tier 3 file to prove removeFoundryModel leaves them untouched (Roadmap 085)
        LocalLlmBridge.saveChatHistory(
            ctx,
            listOf(
                com.example.qaz.companion.CompanionChatEntry(
                    id = "c1",
                    isFromQaz = false,
                    text = "Keep my history",
                    timestampMs = 1L,
                ),
            ),
        )
        val tier3Note = File(QazTerminalHome.tierDir(ctx, IsolationTier.TIER_3_DEV_WORKFLOW), "notes/KEEP_ME.md").apply {
            parentFile?.mkdirs()
            writeText("keep me")
        }

        val afterRemove = QazCompanionCoordinator.removeFoundryModel(ctx, installedState, manifest)
        assertFalse(canonicalFile.exists())
        assertTrue(afterRemove.modelRegistry.isEmpty())
        assertEquals(1, LocalLlmBridge.loadChatHistory(ctx).size)
        assertTrue(tier3Note.isFile)
    }

    @Test
    fun starter_installer_rejects_mismatched_gguf_architecture_even_with_valid_sha() {
        val ctx = appContext()
        val wrongArchBytes = buildSyntheticGgufBytes(architecture = "qwen2", fileType = 7)
        val catalog = StarterModelCatalog.parseJson(
            pinnedCatalogJson(sha256Hex(wrongArchBytes), wrongArchBytes.size.toLong()),
        )
        val entry = catalog.models.single()
        val tempFile = StarterModelStorage.tempDownloadFile(ctx, entry.id).apply { writeBytes(wrongArchBytes) }
        val outcome = StarterModelInstaller.verifyAndInstallCompletedDownload(
            context = ctx,
            job = com.example.qaz.companion.StarterDownloadJob(
                downloadId = 999L,
                modelId = entry.id,
                displayName = entry.displayName,
                repository = entry.repository,
                revision = entry.revision,
                filename = entry.filename,
                sourceUrl = entry.resolvedDownloadUrl!!,
                expectedSha256 = entry.sha256,
                expectedBytes = wrongArchBytes.size.toLong(),
                tempFilePath = tempFile.absolutePath,
                allowMetered = false,
                licenseName = entry.license,
                licenseAcceptedAtMs = 100L,
                oneTimeNetworkAuthorizedAtMs = 100L,
                startedAtMs = 100L,
            ),
            catalogEntry = entry,
        )
        assertFalse(outcome.success)
        assertEquals(StarterInstallLifecycleState.ERROR, outcome.lifecycleState)
        assertTrue(outcome.summary.contains("Architecture mismatch"))
        assertFalse(tempFile.exists())
    }

    @Test
    fun foundry_compose_ui_shows_cards_blocks_unpinned_and_requires_consent_for_pinned() {
        val ctx = appContext()
        val bundled = StarterModelCatalog.loadBundled(ctx)
        var downloadTriggered = false

        val unpinnedState = QazCompanionUiState(
            foundryState = com.example.qaz.companion.FoundryUiState(
                catalogModels = bundled.models,
                catalogStatus = bundled.catalogStatus,
                freeStorageBytes = 8L * 1024L * 1024L * 1024L,
            ),
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = unpinnedState,
                    strictOfflineOnlyMode = true,
                    availableRamBytes = 4L * 1024L * 1024L * 1024L,
                    onStartFoundryDownload = { _, _ -> downloadTriggered = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("companion_foundry_toggle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("qaz_model_foundry_panel").assertExists()
        composeTestRule.onNodeWithTag("foundry_network_disclosure").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("foundry_card_smollm2_360m_instruct_q8_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("foundry_card_tinyllama_1_1b_chat_q3_k_m").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("foundry_install_btn_smollm2_360m_instruct_q8_0").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("foundry_manual_saf_btn").performScrollTo().assertIsEnabled()
        assertFalse(downloadTriggered)
    }

    @Test
    fun foundry_compose_ui_consent_dialog_enforces_license_and_one_time_network_opt_in() {
        val ggufBytes = buildSyntheticGgufBytes()
        val pinned = StarterModelCatalog.parseJson(
            pinnedCatalogJson(sha256Hex(ggufBytes), ggufBytes.size.toLong()),
        )
        var capturedMetered: Boolean? = null

        val pinnedState = QazCompanionUiState(
            foundryState = com.example.qaz.companion.FoundryUiState(
                catalogModels = pinned.models,
                catalogStatus = pinned.catalogStatus,
                freeStorageBytes = 4L * 1024L * 1024L * 1024L,
            ),
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = pinnedState,
                    strictOfflineOnlyMode = true,
                    availableRamBytes = 4L * 1024L * 1024L * 1024L,
                    onStartFoundryDownload = { _, metered -> capturedMetered = metered },
                )
            }
        }

        composeTestRule.onNodeWithTag("companion_foundry_toggle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("foundry_install_btn_smollm2_360m_instruct_q8_0")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.onNodeWithTag("foundry_consent_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("foundry_consent_confirm_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("foundry_consent_license_checkbox").performClick()
        composeTestRule.onNodeWithTag("foundry_consent_confirm_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("foundry_consent_network_checkbox").performClick()
        composeTestRule.onNodeWithTag("foundry_consent_confirm_btn").assertIsEnabled().performClick()

        assertEquals(false, capturedMetered)
    }
}
