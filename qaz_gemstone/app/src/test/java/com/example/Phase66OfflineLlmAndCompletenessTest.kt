package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.LinuxToolkitEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.qaz.viewmodel.QazTerminalBuiltins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase66OfflineLlmAndCompletenessTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
        OfflineModelInspector.registryFile(context).delete()
        LocalLlmBridge.clearManifest(context)
    }

    private fun buildGgufHeaderWithStringArray(
        order: ByteOrder = ByteOrder.LITTLE_ENDIAN,
        vocabCount: Int = 500,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun writeU32(v: Int) {
            val b = ByteBuffer.allocate(4).order(order).putInt(v).array()
            out.write(b)
        }
        fun writeU64(v: Long) {
            val b = ByteBuffer.allocate(8).order(order).putLong(v).array()
            out.write(b)
        }
        fun writeGgufStr(s: String) {
            val raw = s.toByteArray(Charsets.UTF_8)
            writeU64(raw.size.toLong())
            out.write(raw)
        }

        // Magic always reads ASCII "GGUF" on wire: LE 0x46554747, BE 0x47475546
        out.write("GGUF".toByteArray(Charsets.US_ASCII))
        writeU32(3) // version
        writeU64(64L) // tensorCount
        writeU64(6L) // kvCount

        // KV #1: Large string array BEFORE architecture/file_type/context_length
        writeGgufStr("tokenizer.ggml.tokens")
        writeU32(9) // GGUF_TYPE_ARRAY
        writeU32(8) // elemType = STRING
        writeU64(vocabCount.toLong())
        for (i in 0 until vocabCount) {
            writeGgufStr("<tok_$i>")
        }

        // KV #2: general.architecture
        writeGgufStr("general.architecture")
        writeU32(8)
        writeGgufStr("llama")

        // KV #3: general.file_type = 15 (Q4_K_M)
        writeGgufStr("general.file_type")
        writeU32(4) // U32
        writeU32(15)

        // KV #4: llama.context_length = 8192
        writeGgufStr("llama.context_length")
        writeU32(4)
        writeU32(8192)

        // KV #5: tokenizer.ggml.model
        writeGgufStr("tokenizer.ggml.model")
        writeU32(8)
        writeGgufStr("llama")

        // KV #6: tokenizer.chat_template
        writeGgufStr("tokenizer.chat_template")
        writeU32(8)
        writeGgufStr("{% for m in messages %}{{ m.content }}{% endfor %}")

        return out.toByteArray()
    }

    @Test
    fun ggufParserSkipsLargeStringArrayAndExtractsQuantTokenizerChatTemplate() {
        val leBytes = buildGgufHeaderWithStringArray(ByteOrder.LITTLE_ENDIAN, vocabCount = 500)
        val manifest = OfflineModelInspector.inspectModelHeader(
            fileName = "tiny-qaz.gguf",
            headerBytes = leBytes,
            fileSizeBytes = leBytes.size.toLong(),
            sha256 = "abcd1234",
            streamOpener = { leBytes.inputStream() },
        )
        assertTrue(manifest.isValidHeader)
        assertEquals(OfflineModelFormat.GGUF, manifest.format)
        assertEquals(3, manifest.ggufVersion)
        assertEquals("llama", manifest.architecture)
        assertEquals("Q4_K_M", manifest.quantizationHint)
        assertEquals(8192L, manifest.contextLength)
        assertEquals("llama", manifest.tokenizerModel)
        assertTrue(manifest.chatTemplatePresent)

        // Verify big-endian GGUF stream also parses cleanly
        val beBytes = buildGgufHeaderWithStringArray(ByteOrder.BIG_ENDIAN, vocabCount = 40)
        val beManifest = OfflineModelInspector.inspectModelHeader(
            fileName = "be-model.gguf",
            headerBytes = beBytes,
            fileSizeBytes = beBytes.size.toLong(),
            sha256 = "beef1234",
            streamOpener = { beBytes.inputStream() },
        )
        assertTrue(beManifest.isValidHeader)
        assertEquals("llama", beManifest.architecture)
        assertEquals("Q4_K_M", beManifest.quantizationHint)
    }

    @Test
    fun extensionlessSafSniffingDetectsAllMajorModelFormats() {
        val ggufMagic = "GGUF".toByteArray(Charsets.US_ASCII) + ByteArray(28)
        assertEquals(OfflineModelFormat.GGUF, OfflineModelInspector.sniffFormat("document", ggufMagic, "application/octet-stream"))

        val tfliteMagic = byteArrayOf(0x20, 0x00, 0x00, 0x00, 'T'.code.toByte(), 'F'.code.toByte(), 'L'.code.toByte(), '3'.code.toByte()) + ByteArray(8)
        assertEquals(OfflineModelFormat.TFLITE, OfflineModelInspector.sniffFormat("100042", tfliteMagic))

        val jsonStr = """{"tensor_a":{"dtype":"F16","shape":[2,2]}}"""
        val stLenBuf = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(jsonStr.length.toLong()).array()
        val stBytes = stLenBuf + jsonStr.toByteArray(Charsets.UTF_8)
        assertEquals(OfflineModelFormat.SAFETENSORS, OfflineModelInspector.sniffFormat("weights_blob", stBytes))

        val zipBytes = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("model.tflite"))
                zos.write(tfliteMagic)
                zos.closeEntry()
            }
        }.toByteArray()
        assertEquals(OfflineModelFormat.TASK, OfflineModelInspector.sniffFormat("android_picker_99", zipBytes))

        val personaJson = """{"name":"QazTester","rules":[]}""".toByteArray(Charsets.UTF_8)
        assertEquals(OfflineModelFormat.JSON_MANIFEST, OfflineModelInspector.sniffFormat("100099", personaJson, "application/json"))
    }

    @Test
    fun modelRegistrySwitchRemoveRamAdvisoryAndDiscoveryPrecedenceWork() {
        val tier4Dir = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val modelsDir = File(tier4Dir, "models").apply { mkdirs() }
        val ggufFile = File(modelsDir, "custom_q4_k_m.gguf")
        ggufFile.writeBytes(buildGgufHeaderWithStringArray(vocabCount = 16))

        // Noise JSON outside models/ should NOT pollute model discovery, whereas custom_q4_k_m.gguf SHOULD
        val tier2Dir = QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL)
        File(tier2Dir, "random_config.json").writeText("""{"foo":"bar"}""")

        val discovered = LocalLlmBridge.discoverWorkspaceModels(context)
        assertTrue(discovered.any { it.endsWith("models/custom_q4_k_m.gguf") })
        assertFalse(discovered.any { it.endsWith("random_config.json") })

        val baseState = QazCompanionUiState()
        val importRes = QazCompanionCoordinator.importWorkspaceModel(
            context = context,
            relativePath = discovered.first { it.endsWith("models/custom_q4_k_m.gguf") },
            currentState = baseState,
            availableRamBytes = 256L * 1024L * 1024L,
        )
        assertTrue(importRes.success)
        assertNotNull(importRes.nextCompanionState.loadedManifest)
        assertEquals(1, importRes.nextCompanionState.modelRegistry.size)

        val starterRes = QazCompanionCoordinator.installStarterJsonPersona(
            context = context,
            currentState = importRes.nextCompanionState,
            availableRamBytes = 256L * 1024L * 1024L,
        )
        assertTrue(starterRes.success)
        assertEquals(2, starterRes.nextCompanionState.modelRegistry.size)

        val ggufManifest = starterRes.nextCompanionState.modelRegistry.first { it.format == OfflineModelFormat.GGUF }
        val switched = QazCompanionCoordinator.switchActiveModel(
            context = context,
            manifest = ggufManifest,
            currentState = starterRes.nextCompanionState,
            availableRamBytes = 512L * 1024L * 1024L,
        )
        assertTrue(switched.success)
        assertEquals(ggufManifest.fileName, switched.nextCompanionState.loadedManifest?.fileName)
        assertTrue(switched.nextCompanionState.ramAdvisoryBanner?.contains("Memory Fit OK") == true)

        // Verify tight RAM warning
        val hugeManifest = OfflineLlmManifest(
            fileName = "llama-70b.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = 4L * 1024L * 1024L * 1024L,
            sha256 = "0000",
            isValidHeader = true,
            statusDetail = "Large model",
            importedAtMs = 1000L,
            safUri = "content://test/llama-70b.gguf",
            estimatedRamMb = 4800L,
        )
        val ramWarn = OfflineModelInspector.buildRamAdvisory(hugeManifest, 2048L * 1024L * 1024L)
        assertTrue(ramWarn?.contains("RAM Advisory") == true)

        // Remove active GGUF model -> active manifest clears cleanly, starter remains in registry
        val afterRemove = QazCompanionCoordinator.removeRegistryModel(
            context = context,
            manifest = ggufManifest,
            currentState = switched.nextCompanionState,
        )
        assertNull(afterRemove.loadedManifest)
        assertEquals(1, afterRemove.modelRegistry.size)
    }

    @Test
    fun gitSnapshotRestoreDiffAndTarZipSlipGuardWork() {
        val tier3Root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val trackedFile = File(tier3Root, "notes/WORKFLOW.md")
        trackedFile.parentFile?.mkdirs()
        trackedFile.writeText("alpha line\nbeta line\n")

        val commit = LinuxToolkitEngine.commitGitSnapshot(context, "initial snapshot")
        assertTrue(commit.fileCount >= 1)

        // Modify working file -> diff should flag change, checkout restores original content
        trackedFile.writeText("alpha line\nmodified line\n")
        val diffRes = LinuxToolkitEngine.diffWorkingFile(context, "notes/WORKFLOW.md")
        assertTrue(diffRes.isSuccess)
        val diffText = diffRes.getOrThrow()
        assertTrue(diffText.contains("-beta line") && diffText.contains("+modified line"))

        val restoreRes = LinuxToolkitEngine.checkoutGitSnapshot(context, commit.commitHash)
        assertTrue(restoreRes.isSuccess)
        assertEquals("alpha line\nbeta line\n", trackedFile.readText())

        // Pack Tier 3 -> list entries -> extract safely
        val packRes = LinuxToolkitEngine.packTierArchive(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertTrue(packRes.isSuccess)
        val (archiveName, _) = packRes.getOrThrow()
        val entries = LinuxToolkitEngine.listArchiveEntries(context, archiveName).getOrThrow()
        assertTrue(entries.any { it.first.contains("WORKFLOW.md") })

        val extractRes = LinuxToolkitEngine.extractArchiveToTier4(context, archiveName)
        assertTrue(extractRes.isSuccess)
        assertTrue(extractRes.getOrThrow().isNotEmpty())

        // Zip-slip archive MUST be rejected
        val tier4Root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val evilZip = File(tier4Root, "volumes/evil_zipslip.zip").apply { parentFile?.mkdirs() }
        ZipOutputStream(FileOutputStream(evilZip)).use { zos ->
            zos.putNextEntry(ZipEntry("../../outside_escape.txt"))
            zos.write("pwn".toByteArray())
            zos.closeEntry()
        }
        val blockedExtract = LinuxToolkitEngine.extractArchiveToTier4(context, "evil_zipslip.zip")
        assertTrue(blockedExtract.isFailure)
        assertFalse(File(tier4Root.parentFile, "outside_escape.txt").exists())
    }

    @Test
    fun terminalBuiltinsSupportNewPosixAndLlmCommands() {
        val tier2 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_2_TERMINAL_SHELL)
        File(tier2, "nums.txt").writeText("10\n2\n10\n30\n2\n")

        fun eval(cmd: String, tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = tier,
            engineLabel = "QAZ Rootless SH",
            x11State = X11ServerState(),
            bridgeStatus = com.example.qaz.core.BridgeStatus(
                optInEnabled = false,
                bridgePaired = false,
                activeIdentity = "rootless-uid",
                detail = "Sandbox active",
            ),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        val sorted = eval("sort -rn nums.txt")
        assertTrue(sorted.handled)
        assertEquals(listOf("30", "10", "10", "2", "2"), sorted.output.trim().lines())

        val sortedUnique = eval("sort -nu nums.txt")
        assertEquals(listOf("2", "10", "30"), sortedUnique.output.trim().lines())

        File(tier2, "dups.txt").writeText("apple\napple\nbanana\n")
        val uniqOut = eval("uniq -c dups.txt")
        assertTrue(uniqOut.output.contains("2 apple") && uniqOut.output.contains("1 banana"))

        val b64Enc = eval("base64 qaz-gemstone")
        val encodedToken = b64Enc.output.trim()
        val b64Dec = eval("base64 -d $encodedToken")
        assertEquals("qaz-gemstone", b64Dec.output.trim())

        val statOut = eval("stat nums.txt")
        assertTrue(statOut.output.contains("REGULAR FILE") && statOut.output.contains("SHA-256"))

        val tarListOut = eval("tar")
        assertTrue(tarListOut.handled && tarListOut.output.contains("TIER 4 VOLUME ARCHIVES"))

        val importAct = eval("qaz-llm import tier4-python-storage/models/test.gguf")
        assertTrue(importAct.action is BuiltinAction.ImportWorkspaceLlm)

        val verifyOut = eval("qaz-llm verify")
        assertTrue(verifyOut.handled && verifyOut.output.contains("QAZ OFFLINE MODEL VERIFICATION"))

        val modelsOut = eval("qaz-llm models")
        assertTrue(modelsOut.handled && modelsOut.output.contains("SAVED OFFLINE LLM REGISTRY"))

        val clearAct = eval("qaz-llm clear")
        assertTrue(clearAct.action === BuiltinAction.ClearOfflineLlm)

        assertTrue(eval("which sort").output.contains("builtin"))
        assertTrue(eval("which tar").output.contains("builtin"))
    }
}
