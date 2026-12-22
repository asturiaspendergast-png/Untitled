package com.example.qaz.companion

import com.example.qaz.telemetry.DeviceSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Explicit model lifecycle state machine replacing ambiguous "Loaded" labels (Roadmap 251-252).
 */
enum class ModelRuntimeState(val badgeLabel: String, val detailLabel: String) {
    NONE("No Model", "No model manifest registered"),
    IMPORTING("Importing", "Reading file handle & header"),
    INSPECTING("Inspecting", "Parsing magic header & metadata"),
    INDEXED("Indexed", "Metadata indexed only · weights not resident"),
    LOADING("Loading", "Verifying integrity & opening runtime"),
    RUNTIME_READY("Runtime Ready", "Runtime active and ready for generation"),
    GENERATING("Generating", "Streaming tokens from local runtime"),
    UNAVAILABLE("Unavailable", "No compatible local inference runtime active"),
    ERROR("Error", "Model inspection or runtime error"),
}

/**
 * Explicit pipeline stage separating import, inspection, registration, and inference (Roadmap 251).
 */
enum class ModelPipelineStage(val label: String) {
    IMPORT("Import"),
    INSPECT("Inspect"),
    REGISTER("Register"),
    INFERENCE("Inference"),
}

enum class RuntimeCompatibilityStatus(val label: String) {
    COMPATIBLE("Compatible"),
    METADATA_ONLY("Metadata Only"),
    UNSUPPORTED("Unsupported"),
}

enum class ModelRegistryFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INDEXED("Indexed"),
    UNSUPPORTED("Unsupported"),
    ARCHIVED("Archived"),
}

data class RuntimeCapabilityRow(
    val format: OfflineModelFormat,
    val formatName: String,
    val inspectorSupport: String,
    val embeddedOnDeviceRuntime: String,
    val externalLoopbackSupport: String,
    val status: RuntimeCompatibilityStatus,
)

data class MemoryFitEvaluation(
    val fileSizeMb: Long,
    val kvCacheEstimateMb: Long,
    val estimatedRuntimeRamMb: Long,
    val freeRamMb: Long?,
    val fitsComfortably: Boolean,
    val summary: String,
    val fileSizeWarning: String,
    val computeBufferEstimateMb: Long = 0L,
    val safetyReserveMb: Long = 512L,
    val safeToLoadNow: Boolean = fitsComfortably,
    val recommendedMaxContext: Int = 2048,
    val statusBadge: String = if (fitsComfortably) "Safe to Load" else "Installed — Cannot Safely Load Now",
)

data class ModelCompatibilityReport(
    val format: OfflineModelFormat,
    val ggufVersion: Int?,
    val architecture: String,
    val tokenizer: String,
    val quantization: String,
    val contextLength: Long?,
    val chatTemplateStatus: String,
    val compatibility: RuntimeCompatibilityStatus,
    val runtimeSupportNote: String,
    val reasons: List<String>,
    val memoryFit: MemoryFitEvaluation?,
)

data class QazTestModelProfile(
    val id: String,
    val displayName: String,
    val expectedFileName: String,
    val architecture: String,
    val quantization: String,
    val contextLength: Int,
    val approxSizeMb: Int,
    val recommendedTemplate: PromptTemplateFamily,
    val notes: String,
    val deviceDefaultContext: Int = contextLength,
    val modelCardMaxContext: Int = contextLength,
    val license: String = "Apache-2.0",
)

data class ChatTemplateValidationResult(
    val isSafeData: Boolean,
    val detectedFamily: PromptTemplateFamily?,
    val summary: String,
    val rejectionReason: String? = null,
)

data class LoopbackValidationResult(
    val valid: Boolean,
    val normalizedUrl: String,
    val port: Int,
    val maxResponseBytes: Int,
    val timeoutMs: Int,
    val error: String? = null,
)

data class RuntimeStartupCheckResult(
    val embeddedNativeRuntimeAvailable: Boolean,
    val embeddedNativeDetail: String,
    val externalLoopbackReachable: Boolean,
    val externalLoopbackDetail: String,
    val primaryTargetFormat: OfflineModelFormat = OfflineModelFormat.GGUF,
)

data class InferenceStreamChunk(
    val deltaText: String,
    val accumulatedText: String,
    val generatedTokensEstimate: Int,
    val elapsedMs: Long,
    val tokensPerSec: Float?,
    val isDone: Boolean = false,
    val engineLabel: String? = null,
    val driverKind: LoopbackDriverKind = LoopbackDriverKind.NONE,
    val modelUsed: String? = null,
)

data class ThermalThrottleDecision(
    val isThrottled: Boolean,
    val effectiveConfig: QazInferenceConfig,
    val reason: String,
    val overrideActive: Boolean,
)

/**
 * QAZ-owned LocalInferenceRuntime interface completely decoupled from Compose UI (Roadmap 255-256).
 */
interface QazLocalInferenceRuntime {
    val runtimeId: String
    val displayName: String
    val isExternalLocalService: Boolean

    fun isModelOpen(): Boolean
    fun activeModelIdentifier(): String?
    fun startupSelfTest(): RuntimeStartupCheckResult
    fun openModel(manifest: OfflineLlmManifest?, preferredModelName: String?, config: QazInferenceConfig): Result<String>
    fun closeModel(): Result<Unit>
    fun estimateTokenCount(text: String): Int
    fun generateStream(
        prompt: String,
        systemContext: String?,
        history: List<CompanionChatEntry>,
        manifest: OfflineLlmManifest?,
        config: QazInferenceConfig,
    ): Flow<InferenceStreamChunk>
    fun cancelGeneration(timeoutMs: Long = 3_000L): Boolean
    fun modelLoadSelfTest(manifest: OfflineLlmManifest?, config: QazInferenceConfig): Result<QazBridgeInferenceResult>
}

/**
 * Static runtime capability matrix and model compatibility analyzer (Roadmap 253-254, 258-265).
 */
object QazRuntimeCapabilityMatrix {

    const val INSPECTOR_DISCLOSURE: String =
        "Inspector verifies format headers & metadata only — it does not execute GGUF weights itself."

    const val FILE_SIZE_RAM_WARNING: String =
        "Warning: Model file size is NOT a reliable RAM estimate. Active inference requires additional memory for KV cache, context window buffers, and dequantization scratchpads."

    val PRIMARY_TARGET_FORMAT: OfflineModelFormat = OfflineModelFormat.GGUF

    private val SUPPORTED_GGUF_ARCHS = setOf(
        "phi3", "phi-3", "llama", "qwen2", "qwen", "mistral", "gemma", "gemma2", "starcoder2", "smollm", "tinyllama",
    )

    private val SUPPORTED_GGUF_QUANTS = setOf(
        "Q4_K_M", "Q4_K_S", "Q5_K_M", "Q5_K_S", "Q6_K", "Q8_0", "Q4_0", "Q4_1", "Q3_K_M", "Q3_K_S", "Q2_K", "IQ4_XS", "F16", "BF16",
    )

    val CAPABILITY_ROWS: List<RuntimeCapabilityRow>
        get() = listOf(
            RuntimeCapabilityRow(
                format = OfflineModelFormat.GGUF,
                formatName = "GGUF (Primary Target)",
                inspectorSupport = "Header v1-v4 + KV + Tokenizer",
                embeddedOnDeviceRuntime = if (NativeLlamaBridge.isAvailable()) {
                    "Embedded llama.cpp JNI ACTIVE (arm64-v8a / x86_64)"
                } else {
                    "JNI source integrated · not packaged on this ABI/build"
                },
                externalLoopbackSupport = "Supported (llama-server / Ollama 127.0.0.1)",
                status = RuntimeCompatibilityStatus.COMPATIBLE,
            ),
            RuntimeCapabilityRow(
                format = OfflineModelFormat.GGML,
                formatName = "GGML (Legacy)",
                inspectorSupport = "Magic & Version Indexed",
                embeddedOnDeviceRuntime = "Not integrated (Metadata Only)",
                externalLoopbackSupport = "Legacy only — convert to GGUF",
                status = RuntimeCompatibilityStatus.METADATA_ONLY,
            ),
            RuntimeCapabilityRow(
                format = OfflineModelFormat.TFLITE,
                formatName = "TFLite / LiteRT",
                inspectorSupport = "TFL3 FlatBuffer Indexed",
                embeddedOnDeviceRuntime = "Not integrated (Metadata Only)",
                externalLoopbackSupport = "Metadata only",
                status = RuntimeCompatibilityStatus.METADATA_ONLY,
            ),
            RuntimeCapabilityRow(
                format = OfflineModelFormat.ONNX,
                formatName = "ONNX",
                inspectorSupport = "Protobuf Header Indexed",
                embeddedOnDeviceRuntime = "Not integrated (Metadata Only)",
                externalLoopbackSupport = "Metadata only",
                status = RuntimeCompatibilityStatus.METADATA_ONLY,
            ),
            RuntimeCapabilityRow(
                format = OfflineModelFormat.PTE,
                formatName = "ExecuTorch (.pte)",
                inspectorSupport = "Header Indexed",
                embeddedOnDeviceRuntime = "Not integrated (Metadata Only)",
                externalLoopbackSupport = "Metadata only",
                status = RuntimeCompatibilityStatus.METADATA_ONLY,
            ),
            RuntimeCapabilityRow(
                format = OfflineModelFormat.SAFETENSORS,
                formatName = "Safetensors",
                inspectorSupport = "Tensor JSON Header Indexed",
                embeddedOnDeviceRuntime = "Not integrated (Metadata Only)",
                externalLoopbackSupport = "Convert to GGUF for llama-server",
                status = RuntimeCompatibilityStatus.METADATA_ONLY,
            ),
            RuntimeCapabilityRow(
                format = OfflineModelFormat.JSON_MANIFEST,
                formatName = "JSON Persona Rules",
                inspectorSupport = "Schema & Rules Verified",
                embeddedOnDeviceRuntime = "Deterministic Rule Engine Active",
                externalLoopbackSupport = "N/A (Runs Locally)",
                status = RuntimeCompatibilityStatus.COMPATIBLE,
            ),
        )

    val KNOWN_GOOD_TEST_PROFILES: List<QazTestModelProfile> = listOf(
        QazTestModelProfile(
            id = "profile_smollm2_360m",
            displayName = "SmolLM2 360M Instruct (Recommended First Install)",
            expectedFileName = "smollm2-360m-instruct-q8_0.gguf",
            architecture = "llama",
            quantization = "Q8_0",
            contextLength = 2048,
            approxSizeMb = 386,
            recommendedTemplate = PromptTemplateFamily.CHATML,
            notes = "Smallest starter GGUF (Q8_0, ~386 MB file, ChatML tokens, 2048 device default vs 8K model card max).",
            deviceDefaultContext = 2048,
            modelCardMaxContext = 8192,
            license = "Apache-2.0",
        ),
        QazTestModelProfile(
            id = "profile_tinyllama_1b",
            displayName = "TinyLlama 1.1B Chat v1.0 (Mobile Baseline · TensorBlock)",
            expectedFileName = "TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf",
            architecture = "llama",
            quantization = "Q3_K_M",
            contextLength = 2048,
            approxSizeMb = 548,
            recommendedTemplate = PromptTemplateFamily.TINYLLAMA_ZEPHYR,
            notes = "Community quantization by TensorBlock (~548 MB Q3_K_M, Zephyr role markers <|system|>/<|user|>/<|assistant|> + </s>).",
            deviceDefaultContext = 2048,
            modelCardMaxContext = 2048,
            license = "Apache-2.0",
        ),
        QazTestModelProfile(
            id = "profile_phi3_mini_4k",
            displayName = "Phi-3 Mini 4K Instruct (High-Memory Option)",
            expectedFileName = "Phi-3-mini-4k-instruct-q4.gguf",
            architecture = "phi3",
            quantization = "Q4_K_M",
            contextLength = 2048,
            approxSizeMb = 2200,
            recommendedTemplate = PromptTemplateFamily.PHI3,
            notes = "Official Microsoft GGUF (~2.2 GB, MIT license). Keeps 4096 max identity while defaulting to 2048 ctx on phone unless live RAM approves 4096.",
            deviceDefaultContext = 2048,
            modelCardMaxContext = 4096,
            license = "MIT",
        ),
    )

    private fun estimateTotalMbForContext(fileMb: Long, contextLength: Int): Triple<Long, Long, Long> {
        val clampedCtx = contextLength.coerceIn(512, 8192)
        val kvMb = ((clampedCtx / 512.0) * 64.0).toLong().coerceAtLeast(64L)
        val computeMb = (fileMb / 8L).coerceIn(96L, 256L)
        val totalMb = ((fileMb * 1.15).toLong() + kvMb + computeMb).coerceAtLeast(fileMb + 128L)
        return Triple(kvMb, computeMb, totalMb)
    }

    fun evaluateMemoryFit(
        manifest: OfflineLlmManifest?,
        contextLength: Int,
        availableRamBytes: Long?,
    ): MemoryFitEvaluation? {
        if (manifest == null || manifest.fileSizeBytes <= 0L) return null
        if (manifest.format == OfflineModelFormat.JSON_MANIFEST) {
            return MemoryFitEvaluation(
                fileSizeMb = 1L,
                kvCacheEstimateMb = 0L,
                estimatedRuntimeRamMb = 2L,
                freeRamMb = availableRamBytes?.div(1024L * 1024L),
                fitsComfortably = true,
                summary = "JSON Rule Persona uses <2 MB RAM.",
                fileSizeWarning = "Deterministic JSON rules do not allocate neural KV caches.",
                computeBufferEstimateMb = 0L,
                safetyReserveMb = 0L,
                safeToLoadNow = true,
                recommendedMaxContext = 4096,
                statusBadge = "Safe to Load",
            )
        }
        val fileMb = (manifest.fileSizeBytes / (1024L * 1024L)).coerceAtLeast(1L)
        val clampedCtx = clampContextLength(contextLength, manifest)
        val (kvEstimateMb, computeMb, estimatedTotalMb) = estimateTotalMbForContext(fileMb, clampedCtx)
        val freeMb = availableRamBytes?.takeIf { it > 0L }?.div(1024L * 1024L)
        val safetyReserveMb = if (freeMb != null && freeMb < 1024L) (freeMb / 4L).coerceAtLeast(128L) else 512L
        val safeHeadroomMb = freeMb?.let { (it - safetyReserveMb).coerceAtLeast(0L) }
        val fitsComfortably = freeMb == null || estimatedTotalMb <= (freeMb * 3L) / 4L
        val safeToLoadNow = safeHeadroomMb == null || (estimatedTotalMb <= safeHeadroomMb && estimatedTotalMb <= (freeMb * 4L) / 5L)

        val recommendedMaxCtx = if (safeHeadroomMb == null) {
            minOf(clampedCtx, 2048)
        } else {
            val candidates = listOf(4096, 2048, 1024, 512).filter { it <= clampContextLength(8192, manifest) }
            candidates.firstOrNull { cand ->
                val (_, _, estCand) = estimateTotalMbForContext(fileMb, cand)
                estCand <= safeHeadroomMb && estCand <= (freeMb * 4L) / 5L
            } ?: 512
        }

        val statusBadge = when {
            freeMb == null || safeHeadroomMb == null -> "Memory Telemetry Pending"
            safeToLoadNow -> "Safe to Load (ctx=$clampedCtx)"
            estimatedTotalMb <= freeMb && estimateTotalMbForContext(fileMb, recommendedMaxCtx).third <= safeHeadroomMb ->
                "Loadable @ Reduced Ctx=$recommendedMaxCtx"
            else -> "Installed — Cannot Safely Load Now"
        }

        val summary = when {
            freeMb == null ->
                "File: ${fileMb} MB · Est. Runtime RAM: ~${estimatedTotalMb} MB (KV ~${kvEstimateMb} MB + compute ~${computeMb} MB @ ctx=$clampedCtx)."
            !safeToLoadNow ->
                "$statusBadge: ~${estimatedTotalMb} MB est. (file ${fileMb} MB + KV ~${kvEstimateMb} MB + compute ~${computeMb} MB + ${safetyReserveMb} MB reserve) vs ${freeMb} MB free."
            !fitsComfortably ->
                "TIGHT RAM ($statusBadge): ~${estimatedTotalMb} MB est. vs ${freeMb} MB free."
            else ->
                "Memory Fit OK: ~${estimatedTotalMb} MB est. (file ${fileMb} MB + KV ~${kvEstimateMb} MB + compute ~${computeMb} MB) vs ${freeMb} MB free (reserve ${safetyReserveMb} MB)."
        }
        return MemoryFitEvaluation(
            fileSizeMb = fileMb,
            kvCacheEstimateMb = kvEstimateMb,
            estimatedRuntimeRamMb = estimatedTotalMb,
            freeRamMb = freeMb,
            fitsComfortably = fitsComfortably,
            summary = summary,
            fileSizeWarning = FILE_SIZE_RAM_WARNING,
            computeBufferEstimateMb = computeMb,
            safetyReserveMb = safetyReserveMb,
            safeToLoadNow = safeToLoadNow,
            recommendedMaxContext = recommendedMaxCtx,
            statusBadge = statusBadge,
        )
    }

    fun evaluateCompatibility(
        manifest: OfflineLlmManifest,
        config: QazInferenceConfig = QazInferenceConfig(),
        availableRamBytes: Long? = null,
    ): ModelCompatibilityReport {
        val reasons = mutableListOf<String>()
        val arch = manifest.architecture?.trim()?.ifBlank { null } ?: "Unknown"
        val tokenizer = manifest.tokenizerModel?.trim()?.ifBlank { null } ?: "Not declared"
        val quant = manifest.quantizationHint?.trim()?.ifBlank { null } ?: "Unspecified"
        val memFit = evaluateMemoryFit(manifest, config.contextLength, availableRamBytes)

        if (!manifest.isValidHeader) {
            reasons.add("Header validation failed: ${manifest.statusDetail}")
            return ModelCompatibilityReport(
                format = manifest.format,
                ggufVersion = manifest.ggufVersion,
                architecture = arch,
                tokenizer = tokenizer,
                quantization = quant,
                contextLength = manifest.contextLength,
                chatTemplateStatus = if (manifest.chatTemplatePresent) "Present (unvalidated)" else "None",
                compatibility = RuntimeCompatibilityStatus.UNSUPPORTED,
                runtimeSupportNote = "Corrupted or invalid model header; cannot be loaded.",
                reasons = reasons,
                memoryFit = memFit,
            )
        }

        if (manifest.format == OfflineModelFormat.JSON_MANIFEST) {
            reasons.add("Deterministic local JSON rule pack runs natively with zero cloud dependency.")
            return ModelCompatibilityReport(
                format = manifest.format,
                ggufVersion = null,
                architecture = arch,
                tokenizer = "Keyword Matcher",
                quantization = "JSON-Rules",
                contextLength = manifest.contextLength,
                chatTemplateStatus = "Rule Template",
                compatibility = RuntimeCompatibilityStatus.COMPATIBLE,
                runtimeSupportNote = "Deterministic Offline JSON Rule Engine active.",
                reasons = reasons,
                memoryFit = memFit,
            )
        }

        if (manifest.format != OfflineModelFormat.GGUF) {
            reasons.add("${manifest.format.label} is inspected as metadata-only until its matching runtime is integrated.")
            return ModelCompatibilityReport(
                format = manifest.format,
                ggufVersion = manifest.ggufVersion,
                architecture = arch,
                tokenizer = tokenizer,
                quantization = quant,
                contextLength = manifest.contextLength,
                chatTemplateStatus = "N/A",
                compatibility = RuntimeCompatibilityStatus.METADATA_ONLY,
                runtimeSupportNote = "Metadata Only — no embedded runtime for ${manifest.format.extension.uppercase()}.",
                reasons = reasons,
                memoryFit = memFit,
            )
        }

        // Strict GGUF pre-flight check (Roadmap 258 & 263)
        val verOk = manifest.ggufVersion in 2..3
        if (!verOk) {
            reasons.add("GGUF version v${manifest.ggufVersion ?: "?"} is outside validated v2..v3 target.")
        } else {
            reasons.add("GGUF v${manifest.ggufVersion} header confirmed.")
        }

        val archLower = arch.lowercase()
        val archKnown = SUPPORTED_GGUF_ARCHS.any { archLower.contains(it) }
        if (archKnown) {
            reasons.add("Architecture '$arch' confirmed for GGUF llama.cpp runtime.")
        } else {
            reasons.add("Architecture '$arch' is unverified; confirm support before loading.")
        }

        val quantUpper = quant.uppercase()
        val quantKnown = SUPPORTED_GGUF_QUANTS.any { quantUpper.contains(it) }
        if (quantKnown) {
            reasons.add("Quantization '$quant' supported by GGUF runtime.")
        } else {
            reasons.add("Quantization '$quant' not confirmed in validated GGUF set.")
        }

        val resolvedTpl = QazChatTemplateFormatter.resolveTemplate(config.templateFamily, manifest, manifest.fileName)
        val tplValidation = manifest.chatTemplatePreview?.let {
            QazChatTemplateValidator.validate(it)
        }
        val tplStatus = when {
            tplValidation != null && tplValidation.isSafeData ->
                "Validated passive template (${tplValidation.detectedFamily?.label ?: resolvedTpl.label})"
            tplValidation != null && !tplValidation.isSafeData ->
                "Rejected unsafe template (${tplValidation.rejectionReason})"
            manifest.chatTemplatePresent && resolvedTpl != PromptTemplateFamily.UNRESOLVED ->
                "Present in GGUF KV (${resolvedTpl.label})"
            resolvedTpl == PromptTemplateFamily.UNRESOLVED ->
                "Unresolved (manual template selection required — never guessed)"
            else -> "Not embedded (using ${resolvedTpl.label})"
        }
        if (resolvedTpl == PromptTemplateFamily.UNRESOLVED) {
            reasons.add("Prompt template unresolved: select ChatML, TinyLlama/Zephyr, Phi-3, Llama-3, or Raw manually.")
        }

        val status = when {
            !verOk -> RuntimeCompatibilityStatus.UNSUPPORTED
            resolvedTpl == PromptTemplateFamily.UNRESOLVED && !manifest.chatTemplatePresent ->
                RuntimeCompatibilityStatus.METADATA_ONLY
            archKnown && quantKnown -> RuntimeCompatibilityStatus.COMPATIBLE
            else -> RuntimeCompatibilityStatus.METADATA_ONLY
        }
        val embeddedAvail = NativeLlamaBridge.isAvailable()
        val runtimeNote = when (status) {
            RuntimeCompatibilityStatus.COMPATIBLE ->
                if (embeddedAvail) {
                    "Compatible with Embedded llama.cpp JNI (${NativeLlamaBridge.abiStatusDetail()}) and 127.0.0.1 loopback."
                } else {
                    "Compatible with 127.0.0.1 loopback runtime (llama-server / Ollama). ${NativeLlamaBridge.abiStatusDetail()}"
                }
            RuntimeCompatibilityStatus.METADATA_ONLY ->
                "Indexed as metadata only until architecture/quantization is confirmed by your local runtime."
            RuntimeCompatibilityStatus.UNSUPPORTED ->
                "Unsupported GGUF version or format."
        }
        return ModelCompatibilityReport(
            format = manifest.format,
            ggufVersion = manifest.ggufVersion,
            architecture = arch,
            tokenizer = tokenizer,
            quantization = quant,
            contextLength = manifest.contextLength,
            chatTemplateStatus = tplStatus,
            compatibility = status,
            runtimeSupportNote = runtimeNote,
            reasons = reasons,
            memoryFit = memFit,
        )
    }

    fun clampContextLength(requested: Int, manifest: OfflineLlmManifest?): Int {
        val modelMax = manifest?.contextLength?.toInt()?.coerceIn(512, 8192) ?: 4096
        return requested.coerceIn(512, modelMax)
    }

    /**
     * Bounds on-device runtime context allocation safely using live available RAM while preserving
     * higher model-card ceilings (e.g. Phi-3 4096 max defaults to 2048 unless RAM approves 4096).
     */
    fun resolveDeviceBoundedContext(
        requested: Int,
        manifest: OfflineLlmManifest?,
        availableRamBytes: Long?,
    ): Int {
        val clamped = clampContextLength(requested, manifest)
        if (manifest == null || clamped <= 2048 || availableRamBytes == null) return clamped
        val memFit = evaluateMemoryFit(manifest, clamped, availableRamBytes) ?: return clamped
        return if (memFit.safeToLoadNow) clamped else memFit.recommendedMaxContext.coerceAtMost(2048)
    }

    fun isModelUnsupported(manifest: OfflineLlmManifest): Boolean {
        return !manifest.isValidHeader ||
            evaluateCompatibility(manifest).compatibility == RuntimeCompatibilityStatus.UNSUPPORTED
    }
}

/**
 * Parses and validates model-provided GGUF `tokenizer.chat_template` strings strictly as passive data.
 * Never executes Jinja or script code (Roadmap 275).
 */
object QazChatTemplateValidator {

    private const val MAX_TEMPLATE_CHARS = 8192

    private val FORBIDDEN_EXECUTION_PATTERNS = listOf(
        "__import__",
        "__builtins__",
        "__subclasses__",
        "__globals__",
        "os.system",
        "subprocess",
        "eval(",
        "exec(",
        "<script",
        "javascript:",
        "Runtime.getRuntime",
    )

    fun validate(rawTemplate: String?): ChatTemplateValidationResult {
        if (rawTemplate.isNullOrBlank()) {
            return ChatTemplateValidationResult(
                isSafeData = false,
                detectedFamily = null,
                summary = "No embedded chat template",
                rejectionReason = "Empty template",
            )
        }
        if (rawTemplate.length > MAX_TEMPLATE_CHARS) {
            return ChatTemplateValidationResult(
                isSafeData = false,
                detectedFamily = null,
                summary = "Template rejected (> $MAX_TEMPLATE_CHARS chars)",
                rejectionReason = "Exceeds $MAX_TEMPLATE_CHARS char safety cap",
            )
        }
        if (rawTemplate.any { it.code < 9 || (it.code in 11..12) || (it.code in 14..31) }) {
            return ChatTemplateValidationResult(
                isSafeData = false,
                detectedFamily = null,
                summary = "Template rejected (unexpected control bytes)",
                rejectionReason = "Contains non-printable control characters",
            )
        }
        val lower = rawTemplate.lowercase()
        val forbidden = FORBIDDEN_EXECUTION_PATTERNS.firstOrNull { lower.contains(it.lowercase()) }
        if (forbidden != null) {
            return ChatTemplateValidationResult(
                isSafeData = false,
                detectedFamily = null,
                summary = "Unsafe template content blocked",
                rejectionReason = "Contains forbidden code-like token '$forbidden'",
            )
        }
        val detected = when {
            (rawTemplate.contains("<|user|>") || rawTemplate.contains("<|system|>")) &&
                rawTemplate.contains("</s>") -> PromptTemplateFamily.TINYLLAMA_ZEPHYR
            rawTemplate.contains("<|assistant|>") && rawTemplate.contains("<|end|>") -> PromptTemplateFamily.PHI3
            rawTemplate.contains("<|im_start|>") && rawTemplate.contains("<|im_end|>") -> PromptTemplateFamily.CHATML
            rawTemplate.contains("<|start_header_id|>") && rawTemplate.contains("<|eot_id|>") -> PromptTemplateFamily.LLAMA3
            else -> PromptTemplateFamily.RAW
        }
        return ChatTemplateValidationResult(
            isSafeData = true,
            detectedFamily = detected,
            summary = "Passive template verified (${detected.label}, ${rawTemplate.length} chars, never executed as code)",
        )
    }
}

/**
 * Validates loopback endpoints, ports, timeouts, and response caps before connecting (Roadmap 281-284).
 */
object LoopbackEndpointValidator {

    const val MAX_RESPONSE_BYTES: Int = 262_144 // 256 KB strict cap

    fun validate(rawUrl: String, config: QazInferenceConfig = QazInferenceConfig()): LoopbackValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return LoopbackValidationResult(false, "", -1, MAX_RESPONSE_BYTES, 30_000, "Endpoint URL is empty.")
        }
        if (trimmed.any { it.code < 0x20 || it.isWhitespace() }) {
            return LoopbackValidationResult(false, trimmed, -1, MAX_RESPONSE_BYTES, 30_000, "Whitespace or control characters blocked in loopback URL.")
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return LoopbackValidationResult(false, trimmed, -1, MAX_RESPONSE_BYTES, 30_000, "Malformed URL syntax.")
        if (!uri.rawUserInfo.isNullOrEmpty() || uri.rawAuthority?.contains('@') == true) {
            return LoopbackValidationResult(false, trimmed, -1, MAX_RESPONSE_BYTES, 30_000, "URL credentials/userinfo (@) blocked on loopback endpoints.")
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return LoopbackValidationResult(false, trimmed, -1, MAX_RESPONSE_BYTES, 30_000, "Unsupported scheme '$scheme'. Only local http/https loopback allowed.")
        }
        val host = uri.host?.lowercase()
        val isLoopback = host == "127.0.0.1" || host == "localhost" || host == "::1" || host == "[::1]"
        if (!isLoopback) {
            return LoopbackValidationResult(
                valid = false,
                normalizedUrl = trimmed,
                port = uri.port,
                maxResponseBytes = MAX_RESPONSE_BYTES,
                timeoutMs = 30_000,
                error = "Non-loopback host '$host' blocked. Offline AI never falls back to remote/cloud hosts.",
            )
        }
        val port = if (uri.port > 0) uri.port else if (scheme == "https") 443 else 80
        if (port !in 1..65535) {
            return LoopbackValidationResult(false, trimmed, port, MAX_RESPONSE_BYTES, 30_000, "Port $port out of valid range 1..65535.")
        }
        val timeoutMs = (config.readTimeoutSec * 1000).coerceIn(10_000, 180_000)
        val normalized = "${scheme}://${uri.host}:$port"
        return LoopbackValidationResult(
            valid = true,
            normalizedUrl = normalized,
            port = port,
            maxResponseBytes = MAX_RESPONSE_BYTES,
            timeoutMs = timeoutMs,
        )
    }

    fun validateApiResponseShape(jsonBody: String): Boolean {
        if (jsonBody.isBlank() || jsonBody.length > MAX_RESPONSE_BYTES) return false
        val obj = runCatching { JSONObject(jsonBody) }.getOrNull() ?: return false
        return obj.has("choices") || obj.has("content") || obj.has("message") || obj.has("response")
    }
}

/**
 * Thermal and battery-aware generation throttling with explicit user override (Roadmap 299).
 */
object QazThermalBatteryThrottle {

    fun resolve(
        config: QazInferenceConfig,
        deviceSnapshot: DeviceSnapshot?,
        userOverrideEnabled: Boolean,
    ): ThermalThrottleDecision {
        if (deviceSnapshot == null) {
            return ThermalThrottleDecision(
                isThrottled = false,
                effectiveConfig = config,
                reason = "Nominal telemetry",
                overrideActive = userOverrideEnabled,
            )
        }
        val thermal = deviceSnapshot.power.thermalState.name.uppercase()
        val highThermal = thermal in setOf("MODERATE", "SEVERE", "CRITICAL", "EMERGENCY", "SHUTDOWN")
        val batteryPct = deviceSnapshot.power.batteryPercent
        val isCharging = deviceSnapshot.power.chargingState == com.example.qaz.telemetry.ChargingState.CHARGING ||
            deviceSnapshot.power.chargingState == com.example.qaz.telemetry.ChargingState.FULL
        val lowBattery = batteryPct != null && batteryPct in 1..20 && !isCharging

        if (!highThermal && !lowBattery) {
            return ThermalThrottleDecision(
                isThrottled = false,
                effectiveConfig = config,
                reason = "Nominal (Battery ${batteryPct?.let { "$it%" } ?: "?"}, Thermal ${deviceSnapshot.power.thermalState.label})",
                overrideActive = userOverrideEnabled,
            )
        }
        val reason = buildList {
            if (highThermal) add("Thermal ${deviceSnapshot.power.thermalState.label}")
            if (lowBattery) add("Low Battery ($batteryPct%, unplugged)")
        }.joinToString(" + ")

        if (userOverrideEnabled) {
            return ThermalThrottleDecision(
                isThrottled = false,
                effectiveConfig = config,
                reason = "User Override active ($reason)",
                overrideActive = true,
            )
        }

        val throttled = config.copy(
            threads = minOf(config.threads, 2).coerceAtLeast(1),
            maxTokens = minOf(config.maxTokens, 128).coerceAtLeast(32),
            contextLength = minOf(config.contextLength, 1024).coerceAtLeast(512),
        )
        return ThermalThrottleDecision(
            isThrottled = true,
            effectiveConfig = throttled,
            reason = "Throttled ($reason): threads=${throttled.threads}, maxTok=${throttled.maxTokens}, ctx=${throttled.contextLength}",
            overrideActive = false,
        )
    }
}

/**
 * External-local-service (127.0.0.1 loopback) implementation of [QazLocalInferenceRuntime]
 * with explicit open/close lifecycle, SSE/NDJSON token streaming, active connection cancellation,
 * bounded shutdown timeout, and startup/model self-tests (Roadmap 255-256, 266-273, 282-287).
 */
class LoopbackLocalInferenceRuntime(
    private var serverUrl: String = "http://127.0.0.1:8080",
    private var driverKind: LoopbackDriverKind = LoopbackDriverKind.NONE,
) : QazLocalInferenceRuntime {

    override val runtimeId: String = "loopback_external_local"
    override val displayName: String = "External Local Service (127.0.0.1)"
    override val isExternalLocalService: Boolean = true

    private val openFlag = AtomicBoolean(false)
    private val cancelledFlag = AtomicBoolean(false)
    private val activeModelRef = AtomicReference<String?>(null)
    private val activeConnectionRef = AtomicReference<HttpURLConnection?>(null)

    fun configureEndpoint(url: String, kind: LoopbackDriverKind = driverKind) {
        serverUrl = url.trim()
        driverKind = kind
    }

    override fun isModelOpen(): Boolean = openFlag.get()

    override fun activeModelIdentifier(): String? = activeModelRef.get()

    override fun startupSelfTest(): RuntimeStartupCheckResult {
        val embeddedAvail = NativeLlamaBridge.isAvailable()
        val embeddedDetail = NativeLlamaBridge.abiStatusDetail()
        val validation = LoopbackEndpointValidator.validate(serverUrl)
        if (!validation.valid) {
            return RuntimeStartupCheckResult(
                embeddedNativeRuntimeAvailable = embeddedAvail,
                embeddedNativeDetail = embeddedDetail,
                externalLoopbackReachable = false,
                externalLoopbackDetail = validation.error ?: "Invalid loopback URL.",
            )
        }
        val detected = QazLocalInferenceDriver.detectEndpoint(validation.normalizedUrl)
        return if (detected != null) {
            driverKind = detected.driverKind
            RuntimeStartupCheckResult(
                embeddedNativeRuntimeAvailable = embeddedAvail,
                embeddedNativeDetail = embeddedDetail,
                externalLoopbackReachable = true,
                externalLoopbackDetail = "${detected.driverKind.label} reachable at ${detected.url} (${detected.healthDetail}) without loading weights into app RAM.",
            )
        } else {
            RuntimeStartupCheckResult(
                embeddedNativeRuntimeAvailable = embeddedAvail,
                embeddedNativeDetail = embeddedDetail,
                externalLoopbackReachable = false,
                externalLoopbackDetail = "No external local service listening at ${validation.normalizedUrl}.",
            )
        }
    }

    override fun openModel(
        manifest: OfflineLlmManifest?,
        preferredModelName: String?,
        config: QazInferenceConfig,
    ): Result<String> = runCatching {
        val validation = LoopbackEndpointValidator.validate(serverUrl, config)
        require(validation.valid) { validation.error ?: "Invalid loopback endpoint." }
        if (manifest != null && manifest.format == OfflineModelFormat.GGUF) {
            val report = QazRuntimeCapabilityMatrix.evaluateCompatibility(manifest, config)
            require(report.compatibility != RuntimeCompatibilityStatus.UNSUPPORTED) {
                "Model compatibility check failed: ${report.reasons.joinToString("; ")}"
            }
        }
        val detected = QazLocalInferenceDriver.detectEndpoint(validation.normalizedUrl)
            ?: error("External local service at ${validation.normalizedUrl} is unreachable. Start llama-server or Ollama first.")
        driverKind = detected.driverKind
        val modelId = preferredModelName?.takeIf { it.isNotBlank() }
            ?: detected.models.firstOrNull()
            ?: manifest?.fileName
            ?: "Phi-3-mini-4k-instruct-q4.gguf"
        activeModelRef.set(modelId)
        openFlag.set(true)
        modelId
    }

    override fun closeModel(): Result<Unit> = runCatching {
        cancelGeneration(1_500L)
        openFlag.set(false)
        activeModelRef.set(null)
    }

    override fun estimateTokenCount(text: String): Int {
        if (text.isBlank()) return 0
        // Conservative ~3.8 chars/token approximation for BPE/SentencePiece models
        return ((text.trim().length + 3) / 4).coerceAtLeast(1)
    }

    override fun cancelGeneration(timeoutMs: Long): Boolean {
        cancelledFlag.set(true)
        val conn = activeConnectionRef.getAndSet(null)
        if (conn != null) {
            runCatching { conn.disconnect() }
        }
        val deadline = System.currentTimeMillis() + timeoutMs.coerceIn(250L, 5_000L)
        while (activeConnectionRef.get() != null && System.currentTimeMillis() < deadline) {
            runCatching { Thread.sleep(25L) }
        }
        return true
    }

    override fun generateStream(
        prompt: String,
        systemContext: String?,
        history: List<CompanionChatEntry>,
        manifest: OfflineLlmManifest?,
        config: QazInferenceConfig,
    ): Flow<InferenceStreamChunk> = flow {
        cancelledFlag.set(false)
        val validation = LoopbackEndpointValidator.validate(serverUrl, config)
        require(validation.valid) { validation.error ?: "Invalid loopback URL." }

        val model = activeModelRef.get()
            ?: manifest?.fileName
            ?: "Phi-3-mini-4k-instruct-q4.gguf"
        val template = QazChatTemplateFormatter.resolveTemplate(config.templateFamily, manifest, model)
        require(template != PromptTemplateFamily.UNRESOLVED && template != PromptTemplateFamily.AUTO) {
            "Prompt template unresolved for '$model'. Select ChatML, TinyLlama/Zephyr, Phi-3, Llama-3, or Raw explicitly in Drivers."
        }
        val stops = (QazChatTemplateFormatter.stopSequences(template) + config.customStopSequences)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val effectiveCtx = QazRuntimeCapabilityMatrix.clampContextLength(config.contextLength, manifest)
        val startedMs = System.currentTimeMillis()

        // Try streaming OpenAI-compatible SSE `/v1/chat/completions` first (supported by llama-server & Ollama)
        val streamed = runCatching {
            val url = URL("${validation.normalizedUrl}/v1/chat/completions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 4_000
                readTimeout = validation.timeoutMs
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "text/event-stream, application/json")
            }
            activeConnectionRef.set(conn)
            try {
                val payload = JSONObject().apply {
                    put("model", model)
                    put("stream", true)
                    put("temperature", config.temperature.coerceIn(0.0f, 1.5f).toDouble())
                    put("top_p", config.topP.coerceIn(0.1f, 1.0f).toDouble())
                    put("repeat_penalty", config.repeatPenalty.coerceIn(1.0f, 1.5f).toDouble())
                    put("max_tokens", config.maxTokens.coerceIn(32, 2048))
                    put("n_ctx", effectiveCtx)
                    if (stops.isNotEmpty()) put("stop", JSONArray(stops))
                    put("messages", buildMessagesArray(systemContext, history, prompt))
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                if (code !in 200..299) {
                    val errText = conn.errorStream?.bufferedReader()?.use { it.readText().take(512) }.orEmpty()
                    error("HTTP $code $errText")
                }

                val contentType = conn.contentType.orEmpty().lowercase()
                val acc = StringBuilder()
                var totalBytes = 0
                var tokenCount = 0

                if (contentType.contains("text/event-stream")) {
                    BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            if (cancelledFlag.get()) throw CancellationException("Generation cancelled by operator.")
                            val line = reader.readLine() ?: break
                            totalBytes += line.length
                            if (totalBytes > validation.maxResponseBytes) break
                            val trimmedLine = line.trim()
                            if (!trimmedLine.startsWith("data:")) continue
                            val dataPart = trimmedLine.removePrefix("data:").trim()
                            if (dataPart == "[DONE]") break
                            val obj = runCatching { JSONObject(dataPart) }.getOrNull() ?: continue
                            val delta = obj.optJSONArray("choices")
                                ?.optJSONObject(0)
                                ?.optJSONObject("delta")
                                ?.optString("content", "")
                                .orEmpty()
                            if (delta.isNotEmpty()) {
                                acc.append(delta)
                                tokenCount += 1
                                val elapsed = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                                val tps = if (elapsed > 0L) (tokenCount * 1000f) / elapsed.toFloat() else null
                                emit(
                                    InferenceStreamChunk(
                                        deltaText = delta,
                                        accumulatedText = acc.toString(),
                                        generatedTokensEstimate = tokenCount,
                                        elapsedMs = elapsed,
                                        tokensPerSec = tps,
                                        isDone = false,
                                        engineLabel = "${driverKind.label.ifBlank { "Loopback" }} SSE ($model)",
                                        driverKind = if (driverKind == LoopbackDriverKind.NONE) LoopbackDriverKind.OPENAI_COMPAT else driverKind,
                                        modelUsed = model,
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    val rawBody = conn.inputStream.bufferedReader().use { it.readText().take(validation.maxResponseBytes) }
                    require(LoopbackEndpointValidator.validateApiResponseShape(rawBody)) {
                        "Unexpected JSON API response shape from loopback service."
                    }
                    val obj = JSONObject(rawBody)
                    val content = obj.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content", "")
                        ?.trim()
                        .orEmpty()
                    if (content.isNotEmpty()) {
                        acc.append(content)
                        tokenCount = estimateTokenCount(content)
                    }
                }

                val cleaned = QazChatTemplateFormatter.stripTrailingStopTokens(acc.toString(), template, stops)
                if (cleaned.isEmpty()) error("Empty response from /v1/chat/completions")
                val elapsed = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                val finalTokens = tokenCount.coerceAtLeast(estimateTokenCount(cleaned))
                val tps = (finalTokens * 1000f) / elapsed.toFloat()
                emit(
                    InferenceStreamChunk(
                        deltaText = "",
                        accumulatedText = cleaned,
                        generatedTokensEstimate = finalTokens,
                        elapsedMs = elapsed,
                        tokensPerSec = tps,
                        isDone = true,
                        engineLabel = "${if (driverKind == LoopbackDriverKind.NONE) LoopbackDriverKind.OPENAI_COMPAT.label else driverKind.label} ($model)",
                        driverKind = if (driverKind == LoopbackDriverKind.NONE) LoopbackDriverKind.OPENAI_COMPAT else driverKind,
                        modelUsed = model,
                    ),
                )
            } finally {
                activeConnectionRef.compareAndSet(conn, null)
                runCatching { conn.disconnect() }
            }
        }

        if (streamed.isFailure) {
            val err = streamed.exceptionOrNull()
            if (err is CancellationException || cancelledFlag.get()) {
                throw CancellationException("Generation cancelled.")
            }
            // Fallback to multi-protocol LocalLlmBridge driver (/completion, /api/chat, /api/generate)
            val fallback = LocalLlmBridge.queryLoopbackDriver(
                serverUrl = validation.normalizedUrl,
                prompt = prompt,
                modelName = model,
                systemContext = systemContext,
                history = history,
                manifest = manifest,
                driverKind = driverKind,
                config = config.copy(contextLength = effectiveCtx),
            ).getOrThrow()
            val tok = fallback.completionTokens ?: estimateTokenCount(fallback.replyText)
            emit(
                InferenceStreamChunk(
                    deltaText = fallback.replyText,
                    accumulatedText = fallback.replyText,
                    generatedTokensEstimate = tok,
                    elapsedMs = fallback.latencyMs,
                    tokensPerSec = fallback.tokensPerSec,
                    isDone = true,
                    engineLabel = fallback.engineLabel,
                    driverKind = fallback.driverKind,
                    modelUsed = fallback.modelUsed,
                ),
            )
        }
    }.flowOn(Dispatchers.IO)

    override fun modelLoadSelfTest(
        manifest: OfflineLlmManifest?,
        config: QazInferenceConfig,
    ): Result<QazBridgeInferenceResult> = runCatching {
        val modelId = activeModelRef.get() ?: openModel(manifest, manifest?.fileName, config).getOrThrow()
        val res = LocalLlmBridge.runBridgeSelfTest(
            serverUrl = serverUrl,
            modelName = modelId,
            manifest = manifest,
            driverKind = driverKind,
            config = config,
        ).getOrThrow()
        require(res.replyText.isNotBlank()) { "Model load self-test returned empty output." }
        res
    }

    private fun buildMessagesArray(
        systemContext: String?,
        history: List<CompanionChatEntry>,
        prompt: String,
    ): JSONArray = JSONArray().apply {
        if (!systemContext.isNullOrBlank()) {
            put(JSONObject().apply {
                put("role", "system")
                put("content", systemContext)
            })
        }
        history.takeLast(6).filter { it.text.isNotBlank() }.forEach { entry ->
            put(JSONObject().apply {
                put("role", if (entry.isFromQaz) "assistant" else "user")
                put("content", entry.text.trim())
            })
        }
        put(JSONObject().apply {
            put("role", "user")
            put("content", prompt)
        })
    }
}
