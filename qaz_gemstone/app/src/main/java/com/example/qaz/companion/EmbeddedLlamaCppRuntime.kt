package com.example.qaz.companion

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazUntrustedInputGuard
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.ThermalState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Embedded in-process GGUF inference runtime backed by `libqazllama.so` (ggml-org/llama.cpp).
 *
 * Security & Resource Guarantees (Roadmap Phase 04, Tasks 055-064):
 * - Loads ONLY canonical, verified app-managed GGUF files (never `content://`, symlinks,
 *   traversal paths, or prohibited `.so`/`.dex`/`.jar` executables).
 * - Verifies SHA-256 integrity, GGUF magic header, and live RAM + KV cache budget before opening.
 * - Enforces single resident neural model at a time (explicitly unloads prior native buffers).
 * - Applies thermal/battery-aware thread clamping and real mid-stream JNI cancellation.
 * - Never substitutes external loopback servers when embedded runtime is unavailable.
 */
class EmbeddedLlamaCppRuntime(
    context: Context,
    private val backend: LlamaEngineBackend = JniLlamaEngineBackend,
    private val availableRamProvider: () -> Long? = {
        val appCtx = context.applicationContext ?: context
        queryAvailableRamBytes(appCtx)
    },
    private val deviceSnapshotProvider: () -> DeviceSnapshot? = { null },
    private val thermalOverrideProvider: () -> Boolean = { false },
    private val allowedRootsProvider: () -> List<File> = {
        val appCtx = context.applicationContext ?: context
        defaultAppManagedRoots(appCtx)
    },
    integrityVerifier: (Context, OfflineLlmManifest) -> OfflineModelInspector.ModelIntegrityRecheckResult = { ctx, manifest ->
        OfflineModelInspector.recheckManifestIntegrity(ctx, manifest)
    },
    private val loopbackStatusProbe: () -> Pair<Boolean, String> = { false to "Explicit embedded runtime active (127.0.0.1 loopback not substituted)." },
) : QazLocalInferenceRuntime {

    private val verifyManifestIntegrity: (OfflineLlmManifest) -> OfflineModelInspector.ModelIntegrityRecheckResult =
        run {
            val appCtx = context.applicationContext ?: context
            { manifest -> integrityVerifier(appCtx, manifest) }
        }

    override val runtimeId: String = "embedded_llama_cpp"
    override val displayName: String = "Embedded Native (llama.cpp JNI)"
    override val isExternalLocalService: Boolean = false

    private val engineLock = Any()
    private var residentHandle: Long = 0L
    private var residentManifestKey: String? = null
    private val activeModelIdRef = AtomicReference<String?>(null)
    private val activeCanonicalPathRef = AtomicReference<String?>(null)
    private val cancelledFlag = AtomicBoolean(false)
    private val generatingFlag = AtomicBoolean(false)

    override fun isModelOpen(): Boolean = synchronized(engineLock) {
        residentHandle > 0L && activeModelIdRef.get() != null
    }

    override fun activeModelIdentifier(): String? = activeModelIdRef.get()

    fun activeCanonicalPath(): String? = activeCanonicalPathRef.get()

    override fun startupSelfTest(): RuntimeStartupCheckResult {
        val available = backend.isEngineAvailable()
        val abis = backend.supportedAbis().joinToString(", ").ifBlank { "none" }
        val nativeDetail = if (available) {
            "${backend.runtimeInfo()} (ABIs: $abis)"
        } else {
            NativeLlamaBridge.abiStatusDetail()
        }
        val (loopbackReachable, loopbackDetail) = runCatching { loopbackStatusProbe() }
            .getOrDefault(false to "Loopback check skipped.")
        return RuntimeStartupCheckResult(
            embeddedNativeRuntimeAvailable = available,
            embeddedNativeDetail = nativeDetail,
            externalLoopbackReachable = loopbackReachable,
            externalLoopbackDetail = loopbackDetail,
            primaryTargetFormat = OfflineModelFormat.GGUF,
        )
    }

    override fun openModel(
        manifest: OfflineLlmManifest?,
        preferredModelName: String?,
        config: QazInferenceConfig,
    ): Result<String> = runCatching {
        require(backend.isEngineAvailable()) { backend.runtimeInfo() }
        val verifiedPath = verifyCanonicalAppManagedGguf(manifest).getOrThrow()
        val safeManifest = manifest!!

        // 1. Verify format/architecture/quantization compatibility (Task 059)
        val compat = QazRuntimeCapabilityMatrix.evaluateCompatibility(
            manifest = safeManifest,
            config = config,
            availableRamBytes = availableRamProvider(),
        )
        require(compat.compatibility != RuntimeCompatibilityStatus.UNSUPPORTED) {
            "Unsupported GGUF model: ${compat.reasons.joinToString("; ")}"
        }

        // 2. Enforce conservative memory-aware context & KV budget (Task 060, 090)
        val clampedCtx = QazRuntimeCapabilityMatrix.clampContextLength(
            requested = config.contextLength,
            manifest = safeManifest,
        )
        val memFit = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
            manifest = safeManifest,
            contextLength = clampedCtx,
            availableRamBytes = availableRamProvider(),
        )
        if (memFit != null && !memFit.safeToLoadNow) {
            // Ensure no stale resident model remains open if load fails budget gate
            closeModel()
            error(
                "Installed — cannot safely load now (${memFit.summary}). " +
                    "Suggested safe context: ${memFit.recommendedMaxContext} or free RAM / use 127.0.0.1 offload."
            )
        }

        // 3. Apply thermal/battery-aware thread controls (Task 061)
        val throttle = QazThermalBatteryThrottle.resolve(
            config = config.copy(contextLength = clampedCtx),
            deviceSnapshot = deviceSnapshotProvider(),
            userOverrideEnabled = thermalOverrideProvider(),
        )
        val effectiveThreads = throttle.effectiveConfig.threads.coerceIn(1, 4)
        val effectiveCtx = QazRuntimeCapabilityMatrix.clampContextLength(
            requested = throttle.effectiveConfig.contextLength,
            manifest = safeManifest,
        )

        synchronized(engineLock) {
            // 4. Enforce single resident neural model: unload previous before switching (Task 062)
            if (residentHandle > 0L) {
                unloadLocked()
            }
            val newHandle = backend.createEngine()
            require(newHandle > 0L) { "Failed to create native llama.cpp engine handle." }
            val loadRes = backend.loadModel(
                engineHandle = newHandle,
                canonicalModelPath = verifiedPath,
                params = LlamaLoadParams(
                    contextLength = effectiveCtx,
                    threads = effectiveThreads,
                    useMmap = true,
                ),
            )
            if (loadRes.isFailure) {
                backend.destroyEngine(newHandle)
                throw loadRes.exceptionOrNull() ?: IllegalStateException("Failed loading native GGUF model.")
            }
            val loadedLabel = preferredModelName?.takeIf { it.isNotBlank() }
                ?: safeManifest.modelDisplayName?.takeIf { it.isNotBlank() }
                ?: loadRes.getOrThrow()
            residentHandle = newHandle
            residentManifestKey = OfflineModelInspector.manifestKey(safeManifest)
            activeModelIdRef.set(loadedLabel)
            activeCanonicalPathRef.set(verifiedPath)
            cancelledFlag.set(false)
            loadedLabel
        }
    }

    override fun closeModel(): Result<Unit> = runCatching {
        cancelGeneration(1_500L)
        synchronized(engineLock) {
            unloadLocked()
        }
    }

    private fun unloadLocked() {
        val h = residentHandle
        residentHandle = 0L
        residentManifestKey = null
        activeModelIdRef.set(null)
        activeCanonicalPathRef.set(null)
        generatingFlag.set(false)
        if (h > 0L) {
            runCatching { backend.cancel(h) }
            runCatching { backend.unloadModel(h) }
            runCatching { backend.destroyEngine(h) }
        }
    }

    override fun estimateTokenCount(text: String): Int {
        if (text.isBlank()) return 0
        return ((text.trim().length + 3) / 4).coerceAtLeast(1)
    }

    override fun cancelGeneration(timeoutMs: Long): Boolean {
        cancelledFlag.set(true)
        val handle = synchronized(engineLock) { residentHandle }
        val sent = if (handle > 0L) backend.cancel(handle) else false
        val deadline = System.currentTimeMillis() + timeoutMs.coerceIn(100L, 5_000L)
        while (generatingFlag.get() && System.currentTimeMillis() < deadline) {
            runCatching { Thread.sleep(20L) }
        }
        return sent || !generatingFlag.get()
    }

    override fun generateStream(
        prompt: String,
        systemContext: String?,
        history: List<CompanionChatEntry>,
        manifest: OfflineLlmManifest?,
        config: QazInferenceConfig,
    ): Flow<InferenceStreamChunk> = callbackFlow {
        val activeHandle: Long
        val modelLabel: String
        synchronized(engineLock) {
            require(backend.isEngineAvailable()) { backend.runtimeInfo() }
            require(residentHandle > 0L) { "No GGUF model loaded in Embedded Native runtime. Tap Load Runtime first." }
            if (manifest != null && residentManifestKey != null) {
                val reqKey = OfflineModelInspector.manifestKey(manifest)
                require(reqKey == residentManifestKey) {
                    "Requested model '${manifest.fileName}' is not the currently resident native model. Unload and switch first."
                }
            }
            require(!generatingFlag.get()) { "Generation already active on embedded runtime." }
            activeHandle = residentHandle
            modelLabel = activeModelIdRef.get() ?: manifest?.fileName ?: "embedded-gguf"
        }

        val snapshot = deviceSnapshotProvider()
        val thermalOverride = thermalOverrideProvider()
        if (!thermalOverride && snapshot != null &&
            (snapshot.power.thermalState == ThermalState.CRITICAL || snapshot.power.thermalState == ThermalState.EMERGENCY)
        ) {
            close(
                IllegalStateException(
                    "Paused generation due to ${snapshot.power.thermalState.label} device thermal state. Cool device or toggle Thermal Override."
                )
            )
            return@callbackFlow
        }

        val throttle = QazThermalBatteryThrottle.resolve(
            config = config,
            deviceSnapshot = snapshot,
            userOverrideEnabled = thermalOverride,
        )
        val effCfg = throttle.effectiveConfig
        val template = QazChatTemplateFormatter.resolveTemplate(effCfg.templateFamily, manifest, modelLabel)
        if (template == PromptTemplateFamily.UNRESOLVED || template == PromptTemplateFamily.AUTO) {
            close(
                IllegalStateException(
                    "Prompt template unresolved for '$modelLabel'. Select ChatML, TinyLlama/Zephyr, Phi-3, Llama-3, or Raw explicitly in Drivers.",
                ),
            )
            return@callbackFlow
        }
        val stops = (QazChatTemplateFormatter.stopSequences(template) + effCfg.customStopSequences)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val formattedPrompt = QazChatTemplateFormatter.formatPrompt(
            template = template,
            systemPrompt = systemContext,
            history = history,
            userPrompt = prompt,
        )
        val startedMs = System.currentTimeMillis()
        cancelledFlag.set(false)
        generatingFlag.set(true)

        val workerJob = launch(Dispatchers.IO) {
            val acc = StringBuilder()
            var tokenCount = 0
            val pendingUtf8 = java.io.ByteArrayOutputStream()
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPLACE)

            fun flushUtf8Incremental(rawBytes: ByteArray): String {
                pendingUtf8.write(rawBytes)
                val all = pendingUtf8.toByteArray()
                val inBuf = ByteBuffer.wrap(all)
                val outBuf = CharBuffer.allocate(all.size + 4)
                decoder.reset()
                while (inBuf.hasRemaining()) {
                    val res = decoder.decode(inBuf, outBuf, false)
                    if (res.isUnderflow) break
                    if (res.isError) {
                        outBuf.put('\uFFFD')
                        val skip = res.length().coerceAtLeast(1)
                        inBuf.position((inBuf.position() + skip).coerceAtMost(inBuf.limit()))
                    }
                }
                outBuf.flip()
                pendingUtf8.reset()
                if (inBuf.hasRemaining()) {
                    val leftover = ByteArray(inBuf.remaining())
                    inBuf.get(leftover)
                    pendingUtf8.write(leftover)
                }
                return outBuf.toString()
            }

            try {
                val callback = object : LlamaTokenCallback {
                    override fun onTokenBytes(utf8Bytes: ByteArray): Boolean {
                        if (cancelledFlag.get()) return false
                        val snapNow = deviceSnapshotProvider()
                        if (!thermalOverrideProvider() && snapNow != null &&
                            snapNow.power.thermalState.severityRank >= ThermalState.CRITICAL.severityRank
                        ) {
                            return false
                        }
                        val piece = flushUtf8Incremental(utf8Bytes)
                        if (piece.isEmpty()) return !cancelledFlag.get()
                        acc.append(piece)
                        tokenCount += 1
                        val elapsed = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                        val tps = (tokenCount * 1000f) / elapsed.toFloat()
                        val cleanedPreview = QazChatTemplateFormatter.stripTrailingStopTokens(
                            text = acc.toString(),
                            template = template,
                            extraStops = stops,
                        )
                        trySend(
                            InferenceStreamChunk(
                                deltaText = piece,
                                accumulatedText = cleanedPreview,
                                generatedTokensEstimate = tokenCount,
                                elapsedMs = elapsed,
                                tokensPerSec = tps,
                                isDone = false,
                                engineLabel = "${backend.backendName} ($modelLabel)",
                                driverKind = LoopbackDriverKind.NONE,
                                modelUsed = modelLabel,
                            )
                        )
                        return !cancelledFlag.get()
                    }
                }

                val genRes = backend.generateStream(
                    engineHandle = activeHandle,
                    formattedPrompt = formattedPrompt,
                    params = LlamaGenerateParams(
                        maxTokens = effCfg.maxTokens.coerceIn(8, 2048),
                        temperature = effCfg.temperature.coerceIn(0.0f, 1.5f),
                        topP = effCfg.topP.coerceIn(0.1f, 1.0f),
                        repeatPenalty = effCfg.repeatPenalty.coerceIn(1.0f, 1.5f),
                        threads = effCfg.threads.coerceIn(1, 8),
                        stopSequences = stops,
                    ),
                    onToken = callback,
                )

                val stats = genRes.getOrThrow()
                if (cancelledFlag.get() || stats.stoppedByCancel) {
                    close(CancellationException("Generation cancelled by operator."))
                    return@launch
                }

                // Flush any trailing buffered bytes cleanly
                if (pendingUtf8.size() > 0) {
                    val rest = pendingUtf8.toByteArray().toString(Charsets.UTF_8)
                    acc.append(rest)
                    pendingUtf8.reset()
                }
                val finalClean = QazChatTemplateFormatter.stripTrailingStopTokens(
                    text = acc.toString(),
                    template = template,
                    extraStops = stops,
                )
                val finalTokens = maxOf(tokenCount, stats.generatedTokens)
                val elapsed = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                val tps = (finalTokens * 1000f) / elapsed.toFloat()
                trySend(
                    InferenceStreamChunk(
                        deltaText = "",
                        accumulatedText = finalClean,
                        generatedTokensEstimate = finalTokens,
                        elapsedMs = elapsed,
                        tokensPerSec = tps,
                        isDone = true,
                        engineLabel = "${backend.backendName} ($modelLabel)",
                        driverKind = LoopbackDriverKind.NONE,
                        modelUsed = modelLabel,
                    )
                )
                close()
            } catch (ce: CancellationException) {
                close(ce)
            } catch (err: Throwable) {
                close(err)
            } finally {
                generatingFlag.set(false)
            }
        }

        awaitClose {
            cancelledFlag.set(true)
            backend.cancel(activeHandle)
            workerJob.cancel()
            generatingFlag.set(false)
        }
    }.flowOn(Dispatchers.IO)

    override fun modelLoadSelfTest(
        manifest: OfflineLlmManifest?,
        config: QazInferenceConfig,
    ): Result<QazBridgeInferenceResult> = runCatching {
        val started = System.currentTimeMillis()
        val openedModel = if (isModelOpen() && (manifest == null || residentManifestKey == OfflineModelInspector.manifestKey(manifest))) {
            activeModelIdRef.get()!!
        } else {
            openModel(manifest, manifest?.fileName, config).getOrThrow()
        }
        var lastChunk: InferenceStreamChunk? = null
        kotlinx.coroutines.runBlocking {
            generateStream(
                prompt = "Reply with OK.",
                systemContext = "Respond briefly.",
                history = emptyList(),
                manifest = manifest,
                config = config.copy(maxTokens = minOf(config.maxTokens, 32)),
            ).collect { chunk ->
                lastChunk = chunk
            }
        }
        val final = lastChunk ?: error("Embedded runtime self-test produced no output.")
        require(final.accumulatedText.isNotBlank()) { "Embedded runtime self-test returned blank text." }
        QazBridgeInferenceResult(
            replyText = final.accumulatedText,
            engineLabel = final.engineLabel ?: backend.backendName,
            driverKind = LoopbackDriverKind.NONE,
            modelUsed = openedModel,
            latencyMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
            completionTokens = final.generatedTokensEstimate,
            tokensPerSec = final.tokensPerSec,
        )
    }

    /**
     * Validates that [manifest] points to an existing, non-symlink, verified app-managed
     * GGUF file before any path ever crosses the JNI boundary (Roadmap 056).
     */
    fun verifyCanonicalAppManagedGguf(manifest: OfflineLlmManifest?): Result<String> = runCatching {
        require(manifest != null) { "No model manifest registered." }
        require(manifest.format == OfflineModelFormat.GGUF) {
            "Embedded llama.cpp JNI supports GGUF files only (got ${manifest.format.label})."
        }
        require(manifest.isValidHeader) {
            "GGUF header validation failed: ${manifest.statusDetail}"
        }
        require(!QazUntrustedInputGuard.isProhibitedDynamicCodeFile(manifest.fileName)) {
            "Blocked prohibited executable filename '${manifest.fileName}'."
        }

        val candidateRaw = manifest.localStagedPath?.trim()?.takeIf { it.isNotEmpty() }
            ?: manifest.safUri.trim().let { raw ->
                when {
                    raw.startsWith("content://") -> error(
                        "Direct content:// URIs cannot be passed to native C++ JNI. Install via AI Model Foundry or stage '${manifest.fileName}' into app-managed storage first."
                    )
                    raw.startsWith("file://") -> Uri.parse(raw).path.orEmpty()
                    raw.startsWith("/") -> raw
                    else -> ""
                }
            }
        require(candidateRaw.isNotEmpty()) {
            "Model has no app-managed file path. Install or stage '${manifest.fileName}' first."
        }
        require(!QazUntrustedInputGuard.isProhibitedDynamicCodeFile(candidateRaw)) {
            "Blocked prohibited dynamic code file '$candidateRaw'."
        }

        val rawFile = File(candidateRaw)
        require(rawFile.exists() && rawFile.isFile && rawFile.canRead()) {
            "App-managed GGUF file missing or unreadable: ${rawFile.name}"
        }
        require(!runCatching { Files.isSymbolicLink(rawFile.toPath()) }.getOrDefault(false)) {
            "Symbolic links are blocked from native GGUF loading."
        }

        val canonical = rawFile.canonicalFile
        require(canonical.path == rawFile.absoluteFile.canonicalPath) {
            "Canonical path verification mismatch for ${rawFile.name}."
        }
        val roots = allowedRootsProvider().mapNotNull { runCatching { it.canonicalFile }.getOrNull() }
        val inAllowedRoot = roots.any { root ->
            canonical.path.startsWith(root.path + File.separator) || canonical.path == root.path
        }
        require(inAllowedRoot) {
            "Blocked path outside QAZ app-managed storage (${canonical.path})."
        }

        // Verify byte length and cryptographic hash/fingerprint before handing path to C++ JNI
        if (manifest.fileSizeBytes > 0L) {
            require(canonical.length() == manifest.fileSizeBytes) {
                "GGUF byte size changed on disk (expected ${manifest.fileSizeBytes}, found ${canonical.length()})."
            }
        }
        val magic = ByteArray(4)
        RandomAccessFile(canonical, "r").use { raf ->
            require(raf.length() >= 24L) { "Truncated GGUF file (< 24 bytes)." }
            raf.readFully(magic)
        }
        val leMagic = ByteBuffer.wrap(magic).order(ByteOrder.LITTLE_ENDIAN).int
        require(leMagic == 0x46554747 || leMagic == 0x47475546) {
            "Invalid GGUF magic header on verified file."
        }

        val integrity = verifyManifestIntegrity(manifest)
        require(integrity.verified) {
            "Pre-load integrity check failed: ${integrity.detail}"
        }

        canonical.path
    }

    companion object {
        fun defaultAppManagedRoots(context: Context): List<File> = buildList {
            add(context.filesDir)
            context.getExternalFilesDir("models")?.let { add(it) }
            context.getExternalFilesDir(null)?.let { add(it) }
            add(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE))
            add(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW))
            add(QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL))
        }

        fun queryAvailableRamBytes(context: Context): Long? = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return null
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            info.availMem.takeIf { it > 0L }
        }.getOrNull()
    }
}
