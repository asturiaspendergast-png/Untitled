package com.example.qaz.companion

import android.content.Context
import android.os.Debug
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.ThermalState
import kotlinx.coroutines.flow.collect
import kotlin.math.max

/**
 * Recovery actions exposed by [QazRuntimeTroubleshooting] so the user can see which pipeline stage
 * blocked or failed and run a safe corrective step (Roadmap 098).
 */
enum class RuntimeRecoveryAction(val label: String) {
    OPEN_FOUNDRY("Open AI Model Foundry"),
    RECHECK_INTEGRITY("Rescan SHA-256 Integrity"),
    APPLY_SAFE_PRESET("Apply Safe First-Run Preset"),
    SWITCH_TO_LOOPBACK("Switch to 127.0.0.1 Loopback"),
    LOAD_RUNTIME("Load Model Runtime"),
    UNLOAD_RUNTIME("Unload Model Runtime"),
    SELECT_TEMPLATE("Choose Prompt Template Manually"),
    NONE("No Action Needed"),
}

data class PipelineStageExplanation(
    val stageName: String,
    val meaning: String,
    val reached: Boolean,
    val active: Boolean,
    val failedHere: Boolean,
)

data class RuntimeTroubleshootingReport(
    val currentStatusTitle: String,
    val blockedStageName: String?,
    val rootCauseDetail: String,
    val recommendedAction: RuntimeRecoveryAction,
    val recoveryGuidance: String,
    val stageExplanations: List<PipelineStageExplanation>,
)

/**
 * Device-specific GGUF benchmark runner & pipeline stage troubleshooter (Roadmap 097, 098).
 * Benchmarks NEVER fabricate estimates when a runtime cannot execute — they measure actual elapsed
 * open/load time, first-token delay (TTFT), tokens/sec, peak heap+native memory MB, and thermal trend.
 */
object QazModelBenchmarkRunner {

    const val DEVICE_SPECIFIC_DISCLAIMER: String =
        "Device-Specific Live Measurement (not vendor marketing estimates): Measured on this device's live CPU, RAM, and thermal state."

    private fun currentProcessMemoryMb(): Long {
        val rt = Runtime.getRuntime()
        val javaHeapBytes = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val nativeHeapBytes = runCatching { Debug.getNativeHeapAllocatedSize() }.getOrDefault(0L).coerceAtLeast(0L)
        return ((javaHeapBytes + nativeHeapBytes) / (1024L * 1024L)).coerceAtLeast(1L)
    }

    suspend fun runDeviceBenchmark(
        context: Context,
        manifest: OfflineLlmManifest,
        runtime: QazLocalInferenceRuntime,
        config: QazInferenceConfig,
        availableRamBytes: Long?,
        snapshotProvider: () -> DeviceSnapshot? = { null },
    ): Result<ModelBenchmarkResult> = runCatching {
        require(manifest.isValidHeader) { "Cannot benchmark model with invalid header." }
        val drift = OfflineModelInspector.detectOnDiskDriftOrStale(manifest)
        val integrity = OfflineModelInspector.recheckManifestIntegrity(context, manifest)
        require(integrity.verified) {
            drift.reason ?: integrity.detail
        }

        val resolvedTemplate = QazChatTemplateFormatter.resolveTemplate(
            preferred = config.templateFamily,
            manifest = manifest,
            modelName = manifest.modelDisplayName ?: manifest.fileName,
        )
        require(resolvedTemplate != PromptTemplateFamily.UNRESOLVED && resolvedTemplate != PromptTemplateFamily.AUTO) {
            "Prompt template is unresolved for '${manifest.fileName}'. Select a supported template family before benchmarking."
        }

        val boundedCtx = QazRuntimeCapabilityMatrix.resolveDeviceBoundedContext(
            requested = config.contextLength,
            manifest = manifest,
            availableRamBytes = availableRamBytes,
        )
        val benchConfig = config.copy(
            contextLength = boundedCtx,
            maxTokens = minOf(config.maxTokens.coerceIn(16, 128), 64),
            templateFamily = resolvedTemplate,
        )

        val memBeforeMb = currentProcessMemoryMb()
        var peakMemMb = memBeforeMb
        val thermalStartState = snapshotProvider()?.power?.thermalState ?: ThermalState.NONE

        val loadStartNs = System.nanoTime()
        runtime.openModel(
            manifest = manifest,
            preferredModelName = manifest.modelDisplayName ?: manifest.fileName,
            config = benchConfig,
        ).getOrThrow()
        val loadTimeMs = max(1L, (System.nanoTime() - loadStartNs) / 1_000_000L)
        peakMemMb = max(peakMemMb, currentProcessMemoryMb())

        val genStartNs = System.nanoTime()
        var firstTokenDelayMs: Long? = null
        var lastChunk: InferenceStreamChunk? = null
        runtime.generateStream(
            prompt = "Summarize offline status in one short sentence.",
            systemContext = "Respond concisely in plain text.",
            history = emptyList(),
            manifest = manifest,
            config = benchConfig,
        ).collect { chunk ->
            if (firstTokenDelayMs == null && (chunk.deltaText.isNotEmpty() || chunk.generatedTokensEstimate > 0)) {
                firstTokenDelayMs = max(1L, (System.nanoTime() - genStartNs) / 1_000_000L)
            }
            peakMemMb = max(peakMemMb, currentProcessMemoryMb())
            lastChunk = chunk
        }

        val finalChunk = lastChunk ?: error("Benchmark generation emitted zero chunks.")
        val totalGenMs = max(1L, (System.nanoTime() - genStartNs) / 1_000_000L)
        val ttftMs = firstTokenDelayMs ?: totalGenMs
        val generatedTokens = finalChunk.generatedTokensEstimate.coerceAtLeast(1)
        val tokPerSec = finalChunk.tokensPerSec
            ?: ((generatedTokens.toFloat() * 1000f) / totalGenMs.toFloat())
        val thermalEndState = snapshotProvider()?.power?.thermalState ?: thermalStartState
        val thermalTrend = if (thermalStartState == thermalEndState) {
            "Steady (${thermalEndState.label})"
        } else {
            "${thermalStartState.label} -> ${thermalEndState.label}"
        }

        ModelBenchmarkResult(
            modelKey = OfflineModelInspector.manifestKey(manifest),
            modelName = manifest.modelDisplayName ?: manifest.fileName,
            engineLabel = finalChunk.engineLabel ?: runtime.displayName,
            loadTimeMs = loadTimeMs,
            firstTokenDelayMs = ttftMs,
            tokensPerSec = tokPerSec,
            generatedTokens = generatedTokens,
            peakAppMemoryMb = max(peakMemMb, currentProcessMemoryMb()),
            thermalStart = thermalStartState.label,
            thermalEnd = thermalEndState.label,
            thermalTrend = thermalTrend,
            contextUsed = boundedCtx,
            measuredAtMs = System.currentTimeMillis(),
            isDeviceSpecificMeasurement = true,
        )
    }
}

/**
 * Pipeline stage explainer & live blocker diagnostic tool (Roadmap 098).
 */
object QazRuntimeTroubleshooting {

    fun diagnose(
        companionState: QazCompanionUiState,
        availableRamBytes: Long?,
    ): RuntimeTroubleshootingReport {
        val manifest = companionState.loadedManifest
        val activeDownloads = companionState.foundryState.activeDownloads.values
        val isDownloading = activeDownloads.any {
            it.lifecycleState == StarterInstallLifecycleState.DOWNLOADING
        }
        val isVerifying = activeDownloads.any {
            it.lifecycleState == StarterInstallLifecycleState.VERIFYING
        }
        val driftCheck = OfflineModelInspector.detectOnDiskDriftOrStale(manifest)
        val compat = manifest?.let {
            QazRuntimeCapabilityMatrix.evaluateCompatibility(it, companionState.inferenceConfig, availableRamBytes)
        }
        val resolvedTemplate = QazChatTemplateFormatter.resolveTemplate(
            preferred = companionState.inferenceConfig.templateFamily,
            manifest = manifest,
            modelName = manifest?.modelDisplayName ?: manifest?.fileName,
        )

        var blockedStage: String? = null
        var rootCause = "No blocking issues detected."
        var action = RuntimeRecoveryAction.NONE
        var guidance = "Pipeline is healthy for the currently selected mode."

        when {
            !companionState.importError.isNullOrBlank() -> {
                blockedStage = if (driftCheck.needsRescan) "Verified" else "Import / Integrity"
                rootCause = companionState.importError
                action = if (driftCheck.needsRescan || companionState.importError.contains("integrity", ignoreCase = true) ||
                    companionState.importError.contains("mismatch", ignoreCase = true)
                ) {
                    RuntimeRecoveryAction.RECHECK_INTEGRITY
                } else {
                    RuntimeRecoveryAction.OPEN_FOUNDRY
                }
                guidance = if (action == RuntimeRecoveryAction.RECHECK_INTEGRITY) {
                    "Tap Rescan Integrity to re-verify SHA-256 on disk, or remove and reinstall the corrupted model."
                } else {
                    "Inspect the error detail or pick a verified model in AI Model Foundry."
                }
            }
            manifest == null -> {
                blockedStage = "Downloaded / Imported"
                rootCause = "No model file is currently selected or indexed."
                action = RuntimeRecoveryAction.OPEN_FOUNDRY
                guidance = "Open AI Model Foundry to install SmolLM2 (Recommended first install) or pick a local GGUF via SAF."
            }
            driftCheck.needsRescan -> {
                blockedStage = "Verified"
                rootCause = driftCheck.reason ?: "Model integrity metadata is stale."
                action = RuntimeRecoveryAction.RECHECK_INTEGRITY
                guidance = "Tap Rescan Integrity so QAZ recomputes the file digest before opening the runtime."
            }
            compat != null && compat.compatibility == RuntimeCompatibilityStatus.UNSUPPORTED -> {
                blockedStage = "Indexed"
                rootCause = compat.reasons.joinToString("; ")
                action = RuntimeRecoveryAction.OPEN_FOUNDRY
                guidance = "Choose a verified GGUF file compatible with llama.cpp or switch to an explicit compatible runtime."
            }
            resolvedTemplate == PromptTemplateFamily.UNRESOLVED -> {
                blockedStage = "Indexed"
                rootCause = "Unknown chat template for '${manifest.fileName}'. QAZ refuses to guess Phi-3."
                action = RuntimeRecoveryAction.SELECT_TEMPLATE
                guidance = "Open Drivers & Tuning and manually select ChatML, TinyLlama/Zephyr, Phi-3, Llama-3, or Raw."
            }
            compat?.memoryFit != null && !compat.memoryFit.safeToLoadNow -> {
                blockedStage = "Loading"
                rootCause = compat.memoryFit.summary
                action = if (companionState.inferenceConfig.contextLength > 2048 || !companionState.inferenceConfig.isSafeFirstRunPreset) {
                    RuntimeRecoveryAction.APPLY_SAFE_PRESET
                } else {
                    RuntimeRecoveryAction.SWITCH_TO_LOOPBACK
                }
                guidance = "Close background apps or apply the Safe First-Run Preset (ctx=2048); if phone RAM stays too low, use 127.0.0.1 Loopback offload."
            }
            companionState.selectedRuntimeMode == QazInferenceRuntimeMode.EMBEDDED_NATIVE &&
                !companionState.embeddedNativeAvailable &&
                manifest.format != OfflineModelFormat.JSON_MANIFEST -> {
                blockedStage = "Runtime Ready"
                rootCause = "Embedded native llama.cpp shared library (${NativeLlamaBridge.abiStatusDetail()}) is not packaged on this host/ABI."
                action = RuntimeRecoveryAction.SWITCH_TO_LOOPBACK
                guidance = "Switch Runtime Mode explicitly to 127.0.0.1 Loopback or install an ARM64 build containing libqazllama.so."
            }
            companionState.selectedRuntimeMode == QazInferenceRuntimeMode.LOOPBACK_EXTERNAL &&
                companionState.localServerReachable != true &&
                manifest.format != OfflineModelFormat.JSON_MANIFEST -> {
                blockedStage = "Runtime Ready"
                rootCause = companionState.lastBridgeDiagnosticError
                    ?: "No local 127.0.0.1 server reachable at ${companionState.localServerUrl}."
                action = RuntimeRecoveryAction.SWITCH_TO_LOOPBACK
                guidance = "Start llama-server / Ollama on 127.0.0.1 (or tap Auto-Scan Ports) then Load Runtime."
            }
            !companionState.isRuntimeResident -> {
                blockedStage = "Runtime Ready"
                rootCause = "Model is verified and indexed on disk, but weights are not resident in memory yet."
                action = RuntimeRecoveryAction.LOAD_RUNTIME
                guidance = "Tap Load Runtime to map verified GGUF weights into native memory."
            }
            companionState.isGeneratingReply -> {
                blockedStage = null
                rootCause = "Runtime is actively streaming generated tokens."
                action = RuntimeRecoveryAction.NONE
                guidance = "Wait for stream completion or tap Cancel Generation cleanly."
            }
        }

        val currentRank = when {
            companionState.isGeneratingReply -> 6
            companionState.isRuntimeResident -> 5
            manifest != null && companionState.runtimeState == ModelRuntimeState.LOADING -> 4
            manifest != null && !driftCheck.needsRescan && manifest.isValidHeader -> 3
            manifest != null -> 2
            isVerifying -> 1
            isDownloading -> 0
            else -> -1
        }

        val explanations = listOf(
            PipelineStageExplanation(
                stageName = "Downloading",
                meaning = "Downloading optional GGUF via DownloadManager to app-specific storage (HTTPS, pinned SHA).",
                reached = isDownloading || currentRank >= 1,
                active = isDownloading && blockedStage == null,
                failedHere = blockedStage == "Downloading",
            ),
            PipelineStageExplanation(
                stageName = "Verifying",
                meaning = "Checking exact byte count, full SHA-256 digest, and GGUF header metadata before activation.",
                reached = isVerifying || currentRank >= 2,
                active = isVerifying || blockedStage == "Verified" || blockedStage == "Import / Integrity",
                failedHere = blockedStage == "Verified" || blockedStage == "Import / Integrity",
            ),
            PipelineStageExplanation(
                stageName = "Downloaded / Imported",
                meaning = "Artifact exists locally in app storage or SAF, not yet inspected as ready weights.",
                reached = currentRank >= 2,
                active = currentRank == 2 && blockedStage == null,
                failedHere = blockedStage == "Downloaded / Imported",
            ),
            PipelineStageExplanation(
                stageName = "Indexed",
                meaning = "Metadata, quantization, prompt template & RAM fit indexed in QAZ Registry (not using GGUF RAM yet).",
                reached = currentRank >= 3,
                active = currentRank == 3 && blockedStage == null,
                failedHere = blockedStage == "Indexed",
            ),
            PipelineStageExplanation(
                stageName = "Loading",
                meaning = "Allocating bounded context/KV buffers and opening the single resident model handle.",
                reached = currentRank >= 4,
                active = companionState.runtimeState == ModelRuntimeState.LOADING || blockedStage == "Loading",
                failedHere = blockedStage == "Loading",
            ),
            PipelineStageExplanation(
                stageName = "Runtime Ready",
                meaning = "One verified model handle is resident in native/loopback memory and ready for prompts.",
                reached = currentRank >= 5,
                active = currentRank == 5 && blockedStage == null,
                failedHere = blockedStage == "Runtime Ready",
            ),
            PipelineStageExplanation(
                stageName = "Generating",
                meaning = "Streaming tokens cleanly into chat using formatted system/user template and stop sequences.",
                reached = currentRank >= 6,
                active = companionState.isGeneratingReply,
                failedHere = false,
            ),
        )

        val statusTitle = when {
            blockedStage != null -> "Blocked at Stage: $blockedStage"
            companionState.isGeneratingReply -> "Active Stage: Generating Tokens"
            companionState.isRuntimeResident -> "Ready Stage: Runtime Ready (${companionState.selectedRuntimeMode.shortLabel})"
            else -> "Stage: Indexed"
        }

        return RuntimeTroubleshootingReport(
            currentStatusTitle = statusTitle,
            blockedStageName = blockedStage,
            rootCauseDetail = rootCause,
            recommendedAction = action,
            recoveryGuidance = guidance,
            stageExplanations = explanations,
        )
    }
}
