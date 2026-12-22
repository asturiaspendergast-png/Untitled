package com.example.qaz.viewmodel

import android.content.Context
import android.net.Uri
import androidx.annotation.VisibleForTesting
import com.example.qaz.companion.CompanionAssetRecordSummary
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.CompanionMood
import com.example.qaz.companion.EmbeddedLlamaCppRuntime
import com.example.qaz.companion.FoundryUiState
import com.example.qaz.companion.InferenceLogEntry
import com.example.qaz.companion.InferenceStreamChunk
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.LoopbackDriverKind
import com.example.qaz.companion.LoopbackEndpointValidator
import com.example.qaz.companion.LoopbackLocalInferenceRuntime
import com.example.qaz.companion.ModelPipelineStage
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.NativeLlamaBridge
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionRecordsStore
import com.example.qaz.companion.QazCompanionRegressionSuite
import com.example.qaz.companion.QazCompanionResponder
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazInferenceRuntimeMode
import com.example.qaz.companion.QazLocalDocIndex
import com.example.qaz.companion.QazLocalInferenceDriver
import com.example.qaz.companion.QazLocalInferenceRuntime
import com.example.qaz.companion.QazModelBenchmarkRunner
import com.example.qaz.companion.QazPersonaCatalog
import com.example.qaz.companion.QazPromptComposer
import com.example.qaz.companion.QazRuntimeCapabilityMatrix
import com.example.qaz.companion.QazThermalBatteryThrottle
import com.example.qaz.companion.RuntimeCompatibilityStatus
import com.example.qaz.companion.RuntimeStartupCheckResult
import com.example.qaz.companion.StarterCatalogLoadResult
import com.example.qaz.companion.StarterDownloadJob
import com.example.qaz.companion.StarterDownloadTransferStatus
import com.example.qaz.companion.StarterInstallAuthorization
import com.example.qaz.companion.StarterInstallLifecycleState
import com.example.qaz.companion.StarterModelCatalog
import com.example.qaz.companion.StarterModelDownloadCoordinator
import com.example.qaz.companion.StarterModelEntry
import com.example.qaz.companion.StarterModelInstaller
import com.example.qaz.companion.StarterModelStorage
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Modular coordinator for QAZ Companion offline SAF model import, explicit lifecycle states,
 * QAZ-owned LocalInferenceRuntime streaming/cancellation (Embedded Native llama.cpp JNI &
 * 127.0.0.1 loopback with zero silent substitution), multi-model registry, Tier 4 staging,
 * versioned personas (QAZ & Vera Bishop), local document RAG with citations, and privacy-first logs.
 */
object QazCompanionCoordinator {

    private val activeRuntime = LoopbackLocalInferenceRuntime()
    @Volatile
    private var embeddedRuntimeInstance: EmbeddedLlamaCppRuntime? = null
    @Volatile
    private var embeddedRuntimeOverride: EmbeddedLlamaCppRuntime? = null
    @Volatile
    private var latestDeviceSnapshot: DeviceSnapshot? = null
    @Volatile
    private var latestThermalOverride: Boolean = false
    @Volatile
    private var latestAvailableRamOverride: Long? = null

    fun updateDeviceContext(
        snapshot: DeviceSnapshot?,
        thermalOverride: Boolean,
        availableRamBytes: Long? = snapshot?.memory?.deviceAvailableBytes,
    ) {
        latestDeviceSnapshot = snapshot
        latestThermalOverride = thermalOverride
        if (availableRamBytes != null) {
            latestAvailableRamOverride = availableRamBytes
        }
    }

    @VisibleForTesting
    fun setEmbeddedRuntimeForTest(runtime: EmbeddedLlamaCppRuntime?) {
        embeddedRuntimeOverride = runtime
    }

    fun embeddedRuntimeFor(context: Context): EmbeddedLlamaCppRuntime {
        embeddedRuntimeOverride?.let { return it }
        val existing = embeddedRuntimeInstance
        if (existing != null) return existing
        val created = EmbeddedLlamaCppRuntime(
            context = context.applicationContext,
            availableRamProvider = {
                latestAvailableRamOverride
                    ?: EmbeddedLlamaCppRuntime.queryAvailableRamBytes(context.applicationContext)
            },
            deviceSnapshotProvider = { latestDeviceSnapshot },
            thermalOverrideProvider = { latestThermalOverride },
        )
        embeddedRuntimeInstance = created
        return created
    }

    private fun closeAllRuntimes() {
        runCatching { activeRuntime.closeModel() }
        runCatching { embeddedRuntimeOverride?.closeModel() }
        runCatching { embeddedRuntimeInstance?.closeModel() }
    }

    data class ImportOutcome(
        val success: Boolean,
        val statusMsg: String,
        val nextCompanionState: QazCompanionUiState,
    )

    data class ProbeOutcome(
        val reachable: Boolean,
        val statusMsg: String,
        val nextCompanionState: QazCompanionUiState,
    )

    data class PromptOutcome(
        val nextCompanionState: QazCompanionUiState,
        val qazReplied: Boolean,
    )

    private fun isEmbeddedBackendReady(): Boolean =
        embeddedRuntimeOverride?.startupSelfTest()?.embeddedNativeRuntimeAvailable ?: NativeLlamaBridge.isAvailable()

    fun deriveRuntimeState(state: QazCompanionUiState): ModelRuntimeState = when {
        state.isImportingModel -> ModelRuntimeState.IMPORTING
        state.isGeneratingReply -> ModelRuntimeState.GENERATING
        !state.importError.isNullOrBlank() -> ModelRuntimeState.ERROR
        state.loadedManifest?.format == OfflineModelFormat.JSON_MANIFEST && state.loadedManifest.isValidHeader ->
            ModelRuntimeState.RUNTIME_READY
        state.selectedRuntimeMode == QazInferenceRuntimeMode.EMBEDDED_NATIVE -> when {
            state.isRuntimeResident && isEmbeddedBackendReady() -> ModelRuntimeState.RUNTIME_READY
            state.loadedManifest != null && !state.loadedManifest.isValidHeader -> ModelRuntimeState.ERROR
            state.loadedManifest != null -> ModelRuntimeState.INDEXED
            !isEmbeddedBackendReady() -> ModelRuntimeState.UNAVAILABLE
            else -> ModelRuntimeState.NONE
        }
        state.isRuntimeResident && state.localServerReachable == true -> ModelRuntimeState.RUNTIME_READY
        state.loadedManifest != null && !state.loadedManifest.isValidHeader -> ModelRuntimeState.ERROR
        state.loadedManifest != null -> ModelRuntimeState.INDEXED
        state.localServerReachable == false -> ModelRuntimeState.UNAVAILABLE
        else -> ModelRuntimeState.NONE
    }

    fun selectRuntimeMode(
        currentState: QazCompanionUiState,
        mode: QazInferenceRuntimeMode,
    ): QazCompanionUiState {
        cancelActiveGeneration(1_500L)
        closeAllRuntimes()
        val nativeAvail = isEmbeddedBackendReady()
        val draft = currentState.copy(
            selectedRuntimeMode = mode,
            embeddedNativeAvailable = nativeAvail,
            isRuntimeResident = false,
            isGeneratingReply = false,
            streamingPartialReply = "",
            lastBridgeDiagnosticError = null,
            pipelineStage = if (currentState.loadedManifest != null) ModelPipelineStage.REGISTER else ModelPipelineStage.IMPORT,
            statusBanner = if (mode == QazInferenceRuntimeMode.EMBEDDED_NATIVE) {
                if (nativeAvail) {
                    "Runtime Mode: Embedded Native (llama.cpp JNI) · ready to load verified GGUF"
                } else {
                    "Runtime Mode: Embedded Native (Unavailable on this build) · ${NativeLlamaBridge.abiStatusDetail()}"
                }
            } else {
                "Runtime Mode: External 127.0.0.1 Loopback (${currentState.localServerUrl})"
            },
        )
        return draft.copy(runtimeState = deriveRuntimeState(draft))
    }

    fun cancelActiveGeneration(timeoutMs: Long = 3_000L): Boolean {
        val embCancelled = embeddedRuntimeOverride?.cancelGeneration(timeoutMs) == true ||
            embeddedRuntimeInstance?.cancelGeneration(timeoutMs) == true
        val loopCancelled = activeRuntime.cancelGeneration(timeoutMs)
        return embCancelled || loopCancelled
    }

    fun runStartupSelfTest(currentState: QazCompanionUiState): QazCompanionUiState =
        runStartupSelfTest(null, currentState)

    fun runStartupSelfTest(
        context: Context?,
        currentState: QazCompanionUiState,
    ): QazCompanionUiState {
        val embeddedRes = when {
            embeddedRuntimeOverride != null -> embeddedRuntimeOverride!!.startupSelfTest()
            context != null -> embeddedRuntimeFor(context).startupSelfTest()
            else -> null
        }
        val loopbackRes = if (currentState.selectedRuntimeMode == QazInferenceRuntimeMode.LOOPBACK_EXTERNAL) {
            activeRuntime.configureEndpoint(currentState.localServerUrl, currentState.activeDriverKind)
            activeRuntime.startupSelfTest()
        } else {
            null
        }
        val merged = RuntimeStartupCheckResult(
            embeddedNativeRuntimeAvailable = embeddedRes?.embeddedNativeRuntimeAvailable
                ?: loopbackRes?.embeddedNativeRuntimeAvailable
                ?: NativeLlamaBridge.isAvailable(),
            embeddedNativeDetail = embeddedRes?.embeddedNativeDetail
                ?: loopbackRes?.embeddedNativeDetail
                ?: NativeLlamaBridge.abiStatusDetail(),
            externalLoopbackReachable = loopbackRes?.externalLoopbackReachable
                ?: (currentState.localServerReachable == true),
            externalLoopbackDetail = loopbackRes?.externalLoopbackDetail
                ?: "127.0.0.1 loopback probe skipped while Embedded Native mode is selected.",
            primaryTargetFormat = OfflineModelFormat.GGUF,
        )
        val nextRuntimeState = when (currentState.selectedRuntimeMode) {
            QazInferenceRuntimeMode.EMBEDDED_NATIVE -> when {
                currentState.isRuntimeResident && merged.embeddedNativeRuntimeAvailable -> ModelRuntimeState.RUNTIME_READY
                currentState.loadedManifest != null -> ModelRuntimeState.INDEXED
                !merged.embeddedNativeRuntimeAvailable -> ModelRuntimeState.UNAVAILABLE
                else -> ModelRuntimeState.NONE
            }
            QazInferenceRuntimeMode.LOOPBACK_EXTERNAL -> when {
                merged.externalLoopbackReachable && currentState.isRuntimeResident -> ModelRuntimeState.RUNTIME_READY
                currentState.loadedManifest != null -> ModelRuntimeState.INDEXED
                else -> ModelRuntimeState.UNAVAILABLE
            }
        }
        val statusMsg = if (currentState.selectedRuntimeMode == QazInferenceRuntimeMode.EMBEDDED_NATIVE) {
            "Startup Self-Test (Embedded): ${merged.embeddedNativeDetail}"
        } else if (merged.externalLoopbackReachable) {
            "Startup Self-Test: ${merged.externalLoopbackDetail}"
        } else {
            "Startup Self-Test: ${merged.embeddedNativeDetail} ${merged.externalLoopbackDetail}"
        }
        return currentState.copy(
            embeddedNativeAvailable = merged.embeddedNativeRuntimeAvailable,
            startupSelfTestResult = merged,
            localServerReachable = if (loopbackRes != null) merged.externalLoopbackReachable else currentState.localServerReachable,
            runtimeState = nextRuntimeState,
            statusBanner = statusMsg,
        )
    }

    /**
     * Explicitly opens/loads the selected model on the selected local runtime after compatibility,
     * memory fit, and SHA-256 integrity checks (Roadmap 056-064, 258, 264, 266, 297).
     * Never silently substitutes 127.0.0.1 loopback when EMBEDDED_NATIVE is selected.
     */
    fun loadRuntimeModel(
        context: Context,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
    ): ProbeOutcome {
        if (availableRamBytes != null) {
            latestAvailableRamOverride = availableRamBytes
        }
        latestThermalOverride = currentState.thermalThrottleOverride
        var workingState = currentState
        var manifest = currentState.loadedManifest
        if (manifest != null) {
            if (!manifest.isValidHeader) {
                val msg = "Cannot load runtime: model header is invalid."
                return ProbeOutcome(
                    reachable = false,
                    statusMsg = msg,
                    nextCompanionState = currentState.copy(
                        isRuntimeResident = false,
                        runtimeState = ModelRuntimeState.ERROR,
                        importError = msg,
                        statusBanner = msg,
                    ),
                )
            }
            val driftCheck = OfflineModelInspector.detectOnDiskDriftOrStale(manifest)
            val integrity = OfflineModelInspector.recheckManifestIntegrity(context, manifest)
            if (!integrity.verified) {
                val staleManifest = manifest.copy(
                    integrityStale = true,
                    statusDetail = integrity.detail,
                )
                val updatedReg = OfflineModelInspector.upsertRegistry(context, staleManifest)
                runCatching { LocalLlmBridge.saveManifest(context, staleManifest) }
                closeAllRuntimes()
                return ProbeOutcome(
                    reachable = false,
                    statusMsg = integrity.detail,
                    nextCompanionState = currentState.copy(
                        loadedManifest = staleManifest,
                        modelRegistry = updatedReg,
                        isRuntimeResident = false,
                        runtimeState = ModelRuntimeState.ERROR,
                        importError = driftCheck.reason?.let { "$it ${integrity.detail}" } ?: integrity.detail,
                        statusBanner = integrity.detail,
                    ),
                )
            }
            val verifiedManifest = manifest.copy(
                integrityStale = false,
                lastVerifiedAtMs = integrity.checkedAtMs,
                fileLastModifiedMs = integrity.observedLastModifiedMs ?: manifest.fileLastModifiedMs,
            )
            if (driftCheck.needsRescan || manifest.integrityStale || manifest.lastVerifiedAtMs == null) {
                val updatedReg = OfflineModelInspector.upsertRegistry(context, verifiedManifest)
                runCatching { LocalLlmBridge.saveManifest(context, verifiedManifest) }
                workingState = workingState.copy(
                    loadedManifest = verifiedManifest,
                    modelRegistry = updatedReg,
                )
            } else {
                workingState = workingState.copy(loadedManifest = verifiedManifest)
            }
            manifest = verifiedManifest

            if (manifest.format == OfflineModelFormat.JSON_MANIFEST) {
                val msg = "Deterministic JSON Persona runtime active (${manifest.fileName})."
                return ProbeOutcome(
                    reachable = true,
                    statusMsg = msg,
                    nextCompanionState = workingState.copy(
                        isRuntimeResident = true,
                        bridgeAdapterReady = true,
                        runtimeState = ModelRuntimeState.RUNTIME_READY,
                        pipelineStage = ModelPipelineStage.INFERENCE,
                        lastRuntimeActivityMs = System.currentTimeMillis(),
                        importError = null,
                        statusBanner = msg,
                    ),
                )
            }
            val compat = QazRuntimeCapabilityMatrix.evaluateCompatibility(
                manifest = manifest,
                config = workingState.inferenceConfig,
                availableRamBytes = availableRamBytes,
            )
            if (compat.compatibility == RuntimeCompatibilityStatus.UNSUPPORTED) {
                val msg = "Unsupported model for GGUF runtime: ${compat.reasons.joinToString("; ")}"
                return ProbeOutcome(
                    reachable = false,
                    statusMsg = msg,
                    nextCompanionState = workingState.copy(
                        isRuntimeResident = false,
                        runtimeState = ModelRuntimeState.UNAVAILABLE,
                        importError = msg,
                        statusBanner = msg,
                    ),
                )
            }
        }

        if (workingState.selectedRuntimeMode == QazInferenceRuntimeMode.EMBEDDED_NATIVE) {
            runCatching { activeRuntime.closeModel() }
            if (manifest == null) {
                val msg = "No verified GGUF model manifest selected for Embedded Native runtime."
                return ProbeOutcome(
                    reachable = false,
                    statusMsg = msg,
                    nextCompanionState = workingState.copy(
                        isRuntimeResident = false,
                        runtimeState = ModelRuntimeState.UNAVAILABLE,
                        lastBridgeDiagnosticError = msg,
                        statusBanner = msg,
                    ),
                )
            }
            val embedded = embeddedRuntimeFor(context)
            val embeddedAvail = embedded.startupSelfTest().embeddedNativeRuntimeAvailable
            val memFit = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
                manifest = manifest,
                contextLength = workingState.inferenceConfig.contextLength,
                availableRamBytes = availableRamBytes,
            )
            if (!embeddedAvail) {
                val msg = "Embedded llama.cpp runtime unavailable on this build (${NativeLlamaBridge.abiStatusDetail()}). Switch to 127.0.0.1 Loopback explicitly if running llama-server."
                return ProbeOutcome(
                    reachable = false,
                    statusMsg = msg,
                    nextCompanionState = workingState.copy(
                        embeddedNativeAvailable = false,
                        isRuntimeResident = false,
                        runtimeState = ModelRuntimeState.UNAVAILABLE,
                        lastBridgeDiagnosticError = msg,
                        ramAdvisoryBanner = memFit?.summary ?: workingState.ramAdvisoryBanner,
                        statusBanner = msg,
                    ),
                )
            }
            val openRes = embedded.openModel(
                manifest = manifest,
                preferredModelName = manifest.modelDisplayName ?: manifest.fileName,
                config = workingState.inferenceConfig,
            )
            return openRes.fold(
                onSuccess = { modelId ->
                    val readyManifest = manifest.copy(
                        installLifecycleState = StarterInstallLifecycleState.RUNTIME_READY.name,
                        integrityStale = false,
                    )
                    val updatedReg = OfflineModelInspector.upsertRegistry(context, readyManifest)
                    runCatching { LocalLlmBridge.saveManifest(context, readyManifest) }
                    val msg = "Runtime Ready (Embedded llama.cpp JNI): $modelId"
                    ProbeOutcome(
                        reachable = true,
                        statusMsg = msg,
                        nextCompanionState = workingState.copy(
                            loadedManifest = readyManifest,
                            modelRegistry = updatedReg,
                            embeddedNativeAvailable = true,
                            isRuntimeResident = true,
                            bridgeAdapterReady = true,
                            activeDriverKind = LoopbackDriverKind.NONE,
                            selectedLoopbackModel = null,
                            runtimeState = ModelRuntimeState.RUNTIME_READY,
                            pipelineStage = ModelPipelineStage.INFERENCE,
                            lastRuntimeActivityMs = System.currentTimeMillis(),
                            lastBridgeDiagnosticError = null,
                            importError = null,
                            ramAdvisoryBanner = memFit?.summary ?: workingState.ramAdvisoryBanner,
                            mood = CompanionMood.CODING,
                            statusBanner = msg,
                        ),
                    )
                },
                onFailure = { err ->
                    val msg = err.message ?: "Embedded llama.cpp runtime failed to open model."
                    val nextRuntimeState = when {
                        !embedded.startupSelfTest().embeddedNativeRuntimeAvailable -> ModelRuntimeState.UNAVAILABLE
                        memFit != null && !memFit.safeToLoadNow -> ModelRuntimeState.INDEXED
                        else -> ModelRuntimeState.ERROR
                    }
                    ProbeOutcome(
                        reachable = false,
                        statusMsg = msg,
                        nextCompanionState = workingState.copy(
                            embeddedNativeAvailable = embeddedAvail,
                            isRuntimeResident = false,
                            runtimeState = nextRuntimeState,
                            lastBridgeDiagnosticError = msg,
                            ramAdvisoryBanner = memFit?.summary ?: workingState.ramAdvisoryBanner,
                            statusBanner = msg,
                        ),
                    )
                },
            )
        }

        // Explicit LOOPBACK_EXTERNAL runtime branch (127.0.0.1 only)
        runCatching { embeddedRuntimeOverride?.closeModel() }
        runCatching { embeddedRuntimeInstance?.closeModel() }
        activeRuntime.configureEndpoint(workingState.localServerUrl, workingState.activeDriverKind)
        val openRes = activeRuntime.openModel(
            manifest = manifest,
            preferredModelName = workingState.selectedLoopbackModel ?: manifest?.fileName,
            config = workingState.inferenceConfig,
        )
        return openRes.fold(
            onSuccess = { modelId ->
                val detected = QazLocalInferenceDriver.detectEndpoint(workingState.localServerUrl)
                val msg = "Runtime Ready (External Local Service): $modelId at ${workingState.localServerUrl}"
                ProbeOutcome(
                    reachable = true,
                    statusMsg = msg,
                    nextCompanionState = workingState.copy(
                        isRuntimeResident = true,
                        localServerReachable = true,
                        bridgeAdapterReady = true,
                        activeDriverKind = detected?.driverKind ?: workingState.activeDriverKind,
                        loopbackModels = detected?.models ?: workingState.loopbackModels,
                        selectedLoopbackModel = modelId,
                        runtimeState = ModelRuntimeState.RUNTIME_READY,
                        pipelineStage = ModelPipelineStage.INFERENCE,
                        lastRuntimeActivityMs = System.currentTimeMillis(),
                        lastBridgeDiagnosticError = null,
                        importError = null,
                        ramAdvisoryBanner = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
                            manifest = manifest,
                            contextLength = workingState.inferenceConfig.contextLength,
                            availableRamBytes = availableRamBytes,
                        )?.summary ?: workingState.ramAdvisoryBanner,
                        mood = CompanionMood.CODING,
                        statusBanner = msg,
                    ),
                )
            },
            onFailure = { err ->
                val msg = err.message ?: "No external local inference service available at ${workingState.localServerUrl}."
                ProbeOutcome(
                    reachable = false,
                    statusMsg = msg,
                    nextCompanionState = workingState.copy(
                        isRuntimeResident = false,
                        localServerReachable = false,
                        runtimeState = if (manifest != null) ModelRuntimeState.INDEXED else ModelRuntimeState.UNAVAILABLE,
                        lastBridgeDiagnosticError = msg,
                        statusBanner = msg,
                    ),
                )
            },
        )
    }

    fun unloadRuntimeModel(
        currentState: QazCompanionUiState,
        reason: String = "Runtime unloaded by operator · model remains indexed only.",
    ): QazCompanionUiState {
        closeAllRuntimes()
        val draft = currentState.copy(
            isRuntimeResident = false,
            isGeneratingReply = false,
            streamingPartialReply = "",
            pipelineStage = if (currentState.loadedManifest != null) ModelPipelineStage.REGISTER else ModelPipelineStage.IMPORT,
            statusBanner = reason,
            mood = CompanionMood.ATTENTIVE,
        )
        return draft.copy(runtimeState = deriveRuntimeState(draft))
    }

    /**
     * Auto-unloads resident runtime when idle timeout expires or memory pressure becomes high (Roadmap 267).
     */
    fun checkAutoUnloadIfNeeded(
        currentState: QazCompanionUiState,
        availableRamBytes: Long?,
        nowMs: Long = System.currentTimeMillis(),
    ): QazCompanionUiState? {
        if (!currentState.autoUnloadEnabled || !currentState.isRuntimeResident || currentState.isGeneratingReply) {
            return null
        }
        val lowRamBytes = 384L * 1024L * 1024L
        if (availableRamBytes != null && availableRamBytes in 1L until lowRamBytes) {
            return unloadRuntimeModel(
                currentState,
                "Auto-unloaded runtime due to high memory pressure (${OfflineModelInspector.formatSize(availableRamBytes)} free).",
            )
        }
        val idleLimitMs = currentState.autoUnloadIdleMinutes.coerceIn(1, 120) * 60_000L
        if (currentState.lastRuntimeActivityMs > 0L && nowMs - currentState.lastRuntimeActivityMs >= idleLimitMs) {
            return unloadRuntimeModel(
                currentState,
                "Auto-unloaded runtime after ${currentState.autoUnloadIdleMinutes}m idle.",
            )
        }
        return null
    }

    fun importSafModel(
        context: Context,
        uri: Uri,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
    ): ImportOutcome {
        val result = LocalLlmBridge.importFromSafUri(context, uri).map { m ->
            if (currentState.licenseAcceptedForImport) m.copy(licenseAcceptedAtMs = System.currentTimeMillis()) else m
        }
        return applyManifestResult(context, result, currentState, availableRamBytes)
    }

    fun importWorkspaceModel(
        context: Context,
        relativePath: String,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
    ): ImportOutcome {
        val result = LocalLlmBridge.importFromWorkspaceFile(context, relativePath)
        return applyManifestResult(context, result, currentState, availableRamBytes)
    }

    fun installStarterJsonPersona(
        context: Context,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
    ): ImportOutcome {
        val result = LocalLlmBridge.createStarterPersonaManifest(context)
        return applyManifestResult(context, result, currentState, availableRamBytes)
    }

    fun switchActiveModel(
        context: Context,
        manifest: OfflineLlmManifest,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
    ): ImportOutcome {
        val currentKey = currentState.loadedManifest?.let { OfflineModelInspector.manifestKey(it) }
        val nextKey = OfflineModelInspector.manifestKey(manifest)
        val switchedModel = currentKey == null || currentKey != nextKey
        // Enforce single resident model on switch: explicitly unload previous native/loopback weights cleanly (Roadmap 062, 099)
        if (switchedModel || currentState.isRuntimeResident) {
            cancelActiveGeneration(1_500L)
            closeAllRuntimes()
        }

        // Rescan on-disk digest automatically when registry flag is stale or disk mtime/size drifted (Roadmap 100)
        val driftCheck = OfflineModelInspector.detectOnDiskDriftOrStale(manifest)
        var effectiveManifest = manifest
        var integrityFailureDetail: String? = null
        if (driftCheck.needsRescan) {
            val recheck = OfflineModelInspector.recheckManifestIntegrity(context, manifest)
            if (!recheck.verified) {
                integrityFailureDetail = driftCheck.reason?.let { "$it ${recheck.detail}" } ?: recheck.detail
                effectiveManifest = manifest.copy(
                    integrityStale = true,
                    statusDetail = recheck.detail,
                )
            } else {
                effectiveManifest = manifest.copy(
                    integrityStale = false,
                    lastVerifiedAtMs = recheck.checkedAtMs,
                    fileLastModifiedMs = recheck.observedLastModifiedMs ?: manifest.fileLastModifiedMs,
                )
            }
            OfflineModelInspector.upsertRegistry(context, effectiveManifest)
        }

        LocalLlmBridge.saveManifest(context, effectiveManifest)
        if (effectiveManifest.format == OfflineModelFormat.JSON_MANIFEST && effectiveManifest.isValidHeader) {
            runCatching {
                val srcPath = effectiveManifest.localStagedPath ?: effectiveManifest.safUri
                val text = when {
                    srcPath.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(srcPath))
                        ?.use { it.readBytes().toString(Charsets.UTF_8) }
                    srcPath.startsWith("file://") -> File(Uri.parse(srcPath).path.orEmpty()).takeIf { it.isFile }?.readText()
                    srcPath.startsWith("/") -> File(srcPath).takeIf { it.isFile }?.readText()
                    else -> null
                }
                if (!text.isNullOrBlank()) {
                    OfflineModelInspector.atomicWriteText(LocalLlmBridge.rulesCacheFile(context), text)
                }
            }
        } else {
            runCatching { LocalLlmBridge.rulesCacheFile(context).delete() }
        }
        val access = OfflineModelInspector.verifyManifestAccess(context, effectiveManifest)
        val registry = OfflineModelInspector.loadRegistry(context)
        val ramAdvisory = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
            manifest = effectiveManifest,
            contextLength = currentState.inferenceConfig.contextLength,
            availableRamBytes = availableRamBytes,
        )?.summary ?: OfflineModelInspector.buildRamAdvisory(effectiveManifest, availableRamBytes)
        val records = QazCompanionRecordsStore.syncSeparateRecords(context, registry, currentState.activePersonaId)
        val isJsonReady = effectiveManifest.format == OfflineModelFormat.JSON_MANIFEST && effectiveManifest.isValidHeader
        val statusMsg = when {
            integrityFailureDetail != null -> integrityFailureDetail
            !access.readable -> access.detail
            isJsonReady -> "Runtime Ready (JSON Rules): ${effectiveManifest.modelDisplayName ?: effectiveManifest.fileName}"
            else -> "Switched & Unloaded Previous Runtime · Indexed: ${effectiveManifest.modelDisplayName ?: effectiveManifest.fileName} (${effectiveManifest.format.label}) — tap Load Runtime"
        }
        val nextRuntimeState = when {
            integrityFailureDetail != null || !access.readable || !effectiveManifest.isValidHeader -> ModelRuntimeState.ERROR
            isJsonReady -> ModelRuntimeState.RUNTIME_READY
            else -> ModelRuntimeState.INDEXED
        }
        val finalError = integrityFailureDetail ?: if (!access.readable) access.detail else null
        return ImportOutcome(
            success = effectiveManifest.isValidHeader && access.readable && integrityFailureDetail == null,
            statusMsg = statusMsg,
            nextCompanionState = currentState.copy(
                mood = if (finalError == null && effectiveManifest.isValidHeader) CompanionMood.CODING else CompanionMood.CAUTIOUS,
                loadedManifest = effectiveManifest,
                isRuntimeResident = isJsonReady && finalError == null,
                isGeneratingReply = false,
                streamingPartialReply = "",
                bridgeAdapterReady = (effectiveManifest.isValidHeader && finalError == null) || currentState.localServerReachable == true,
                runtimeState = nextRuntimeState,
                pipelineStage = if (nextRuntimeState == ModelRuntimeState.RUNTIME_READY) ModelPipelineStage.INFERENCE else ModelPipelineStage.REGISTER,
                modelRegistry = registry,
                assetRecordSummary = records,
                importError = finalError,
                lastBridgeDiagnosticError = null,
                ramAdvisoryBanner = ramAdvisory,
                statusBanner = statusMsg,
            ),
        )
    }

    fun removeRegistryModel(
        context: Context,
        manifest: OfflineLlmManifest,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
    ): QazCompanionUiState {
        val updated = OfflineModelInspector.removeFromRegistry(context, manifest)
        val records = QazCompanionRecordsStore.syncSeparateRecords(context, updated, currentState.activePersonaId)
        val removingActive = currentState.loadedManifest?.let {
            OfflineModelInspector.manifestKey(it) == OfflineModelInspector.manifestKey(manifest)
        } ?: false
        return if (removingActive) {
            LocalLlmBridge.clearManifest(context)
            closeAllRuntimes()
            val draft = currentState.copy(
                loadedManifest = null,
                modelRegistry = updated,
                assetRecordSummary = records,
                isRuntimeResident = false,
                pipelineStage = ModelPipelineStage.IMPORT,
                bridgeAdapterReady = currentState.selectedRuntimeMode == QazInferenceRuntimeMode.LOOPBACK_EXTERNAL && currentState.localServerReachable == true,
                ramAdvisoryBanner = null,
                importError = null,
                mood = CompanionMood.ATTENTIVE,
                statusBanner = "Removed ${manifest.fileName} from offline bridge",
            )
            draft.copy(runtimeState = deriveRuntimeState(draft))
        } else {
            currentState.copy(
                modelRegistry = updated,
                assetRecordSummary = records,
                ramAdvisoryBanner = OfflineModelInspector.buildRamAdvisory(currentState.loadedManifest, availableRamBytes),
                statusBanner = "Removed ${manifest.fileName} from saved model registry",
            )
        }
    }

    fun toggleArchiveModel(
        context: Context,
        manifest: OfflineLlmManifest,
        currentState: QazCompanionUiState,
    ): QazCompanionUiState {
        val updated = OfflineModelInspector.toggleArchiveInRegistry(context, manifest)
        val key = OfflineModelInspector.manifestKey(manifest)
        val nextActive = currentState.loadedManifest?.let { active ->
            if (OfflineModelInspector.manifestKey(active) == key) active.copy(archived = !active.archived) else active
        }
        val archivedNow = !manifest.archived
        return currentState.copy(
            modelRegistry = updated,
            loadedManifest = nextActive,
            statusBanner = if (archivedNow) "Archived ${manifest.fileName} in registry" else "Restored ${manifest.fileName} from archive",
        )
    }

    fun stageActiveModelToTier4(
        context: Context,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
        cancelFlag: AtomicBoolean? = null,
        forceCopy: Boolean = false,
    ): ImportOutcome {
        val active = currentState.loadedManifest
            ?: return ImportOutcome(
                success = false,
                statusMsg = "No active model to stage.",
                nextCompanionState = currentState.copy(isStagingModel = false, importError = "No active model indexed."),
            )
        val result = OfflineModelInspector.stageManifestToTier4(context, active, cancelFlag, forceCopy)
        return result.fold(
            onSuccess = { staged ->
                val registry = OfflineModelInspector.loadRegistry(context)
                val discovered = runCatching { LocalLlmBridge.discoverWorkspaceModels(context) }
                    .getOrDefault(currentState.discoveredWorkspaceModels)
                val msg = staged.statusDetail
                ImportOutcome(
                    success = true,
                    statusMsg = msg,
                    nextCompanionState = currentState.copy(
                        loadedManifest = staged,
                        modelRegistry = registry,
                        discoveredWorkspaceModels = discovered,
                        isStagingModel = false,
                        importError = null,
                        ramAdvisoryBanner = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
                            manifest = staged,
                            contextLength = currentState.inferenceConfig.contextLength,
                            availableRamBytes = availableRamBytes,
                        )?.summary ?: OfflineModelInspector.buildRamAdvisory(staged, availableRamBytes),
                        statusBanner = msg,
                    ),
                )
            },
            onFailure = { err ->
                val msg = err.message ?: "Unable to stage model to Tier 4."
                ImportOutcome(
                    success = false,
                    statusMsg = msg,
                    nextCompanionState = currentState.copy(
                        isStagingModel = false,
                        importError = msg,
                        statusBanner = msg,
                    ),
                )
            },
        )
    }

    fun verifyActiveModel(context: Context, currentState: QazCompanionUiState): Pair<Boolean, QazCompanionUiState> {
        val check = OfflineModelInspector.verifyManifestAccess(context, currentState.loadedManifest)
        return check.readable to currentState.copy(
            importError = if (!check.readable) check.detail else null,
            runtimeState = if (!check.readable) ModelRuntimeState.ERROR else deriveRuntimeState(currentState),
            statusBanner = check.detail,
        )
    }

    fun recheckActiveModelIntegrity(context: Context, currentState: QazCompanionUiState): Pair<Boolean, QazCompanionUiState> {
        val active = currentState.loadedManifest
        val check = OfflineModelInspector.recheckManifestIntegrity(context, active)
        val updatedManifest = active?.let { m ->
            if (check.verified) {
                m.copy(
                    integrityStale = false,
                    lastVerifiedAtMs = check.checkedAtMs,
                    fileLastModifiedMs = check.observedLastModifiedMs ?: m.fileLastModifiedMs,
                    statusDetail = check.detail,
                )
            } else {
                m.copy(
                    integrityStale = true,
                    statusDetail = check.detail,
                )
            }
        }
        val updatedRegistry = if (updatedManifest != null) {
            runCatching { LocalLlmBridge.saveManifest(context, updatedManifest) }
            OfflineModelInspector.upsertRegistry(context, updatedManifest)
        } else {
            currentState.modelRegistry
        }
        if (!check.verified) {
            closeAllRuntimes()
        }
        val draft = currentState.copy(
            loadedManifest = updatedManifest,
            modelRegistry = updatedRegistry,
            isRuntimeResident = if (!check.verified) false else currentState.isRuntimeResident,
            importError = if (!check.verified) check.detail else null,
            statusBanner = check.detail,
        )
        return check.verified to draft.copy(
            runtimeState = if (!check.verified) ModelRuntimeState.ERROR else deriveRuntimeState(draft),
        )
    }

    fun resetToSafeInferencePreset(currentState: QazCompanionUiState): QazCompanionUiState {
        val safe = QazInferenceConfig.SAFE_FIRST_RUN_PRESET
        val clampedCtx = QazRuntimeCapabilityMatrix.clampContextLength(safe.contextLength, currentState.loadedManifest)
        val finalCfg = safe.copy(contextLength = clampedCtx)
        return currentState.copy(
            inferenceConfig = finalCfg,
            statusBanner = "Safe First-Run Preset applied (T=0.7 · max=${finalCfg.maxTokens} · ctx=${finalCfg.contextLength})",
        )
    }

    suspend fun runModelBenchmark(
        context: Context,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = latestAvailableRamOverride,
    ): Pair<Result<com.example.qaz.companion.ModelBenchmarkResult>, QazCompanionUiState> {
        val manifest = currentState.loadedManifest
            ?: return Result.failure<com.example.qaz.companion.ModelBenchmarkResult>(
                IllegalStateException("Select and verify a GGUF model before running benchmark."),
            ) to currentState.copy(
                isRunningBenchmark = false,
                statusBanner = "Benchmark blocked: no model selected.",
            )

        val runtime: QazLocalInferenceRuntime = when (currentState.selectedRuntimeMode) {
            QazInferenceRuntimeMode.EMBEDDED_NATIVE -> embeddedRuntimeFor(context)
            QazInferenceRuntimeMode.LOOPBACK_EXTERNAL -> {
                activeRuntime.configureEndpoint(currentState.localServerUrl, currentState.activeDriverKind)
                activeRuntime
            }
        }

        val res = QazModelBenchmarkRunner.runDeviceBenchmark(
            context = context,
            manifest = manifest,
            runtime = runtime,
            config = currentState.inferenceConfig,
            availableRamBytes = availableRamBytes,
            snapshotProvider = { latestDeviceSnapshot },
        )

        return res.fold(
            onSuccess = { bench ->
                val saved = QazCompanionRecordsStore.saveBenchmark(context, bench)
                val msg = "Device Benchmark (${bench.modelName}): load ${bench.loadTimeMs}ms · " +
                    "first-token ${bench.firstTokenDelayMs}ms · %.1f tok/s · peak ${bench.peakAppMemoryMb} MB"
                        .format(bench.tokensPerSec)
                val next = currentState.copy(
                    benchmarks = saved,
                    isRunningBenchmark = false,
                    isRuntimeResident = true,
                    bridgeAdapterReady = true,
                    runtimeState = ModelRuntimeState.RUNTIME_READY,
                    pipelineStage = ModelPipelineStage.INFERENCE,
                    lastLatencyMs = bench.firstTokenDelayMs,
                    lastTokensPerSec = bench.tokensPerSec,
                    lastInferenceEngineLabel = bench.engineLabel,
                    lastBridgeDiagnosticError = null,
                    statusBanner = msg,
                )
                Result.success(bench) to next
            },
            onFailure = { err ->
                val msg = err.message ?: "Device benchmark failed."
                Result.failure<com.example.qaz.companion.ModelBenchmarkResult>(err) to currentState.copy(
                    isRunningBenchmark = false,
                    lastBridgeDiagnosticError = msg,
                    statusBanner = "Benchmark failed: $msg",
                )
            },
        )
    }

    fun discoverLocalDocs(context: Context, currentState: QazCompanionUiState): QazCompanionUiState {
        val docs = runCatching { QazLocalDocIndex.discoverSelectableDocs(context) }.getOrDefault(emptyList())
        val kept = currentState.indexedLocalDocs.filter { it in docs }.toSet()
        return currentState.copy(
            selectableLocalDocs = docs,
            indexedLocalDocs = kept,
        )
    }

    private fun applyManifestResult(
        context: Context,
        result: Result<OfflineLlmManifest>,
        currentState: QazCompanionUiState,
        availableRamBytes: Long? = null,
    ): ImportOutcome = result.fold(
        onSuccess = { manifest ->
            val isJsonReady = manifest.format == OfflineModelFormat.JSON_MANIFEST && manifest.isValidHeader
            val statusMsg = if (manifest.isValidHeader) {
                if (isJsonReady) {
                    "Runtime Ready (JSON Rules): ${manifest.modelDisplayName ?: manifest.fileName}"
                } else {
                    "Indexed (Metadata Only): ${manifest.modelDisplayName ?: manifest.fileName} (${manifest.format.label})"
                }
            } else {
                "Inspection Warning: ${manifest.statusDetail}"
            }
            val noteBody = buildString {
                append(manifest.statusDetail)
                if (manifest.format == OfflineModelFormat.GGUF) {
                    append("\n").append(QazRuntimeCapabilityMatrix.INSPECTOR_DISCLOSURE)
                }
                manifest.personaGreeting?.takeIf { it.isNotBlank() }?.let {
                    append("\nGreeting: ")
                    append(it)
                }
            }
            val note = CompanionChatEntry(
                id = "qaz_llm_${UUID.randomUUID().toString().take(6)}",
                isFromQaz = true,
                text = noteBody,
                emoticonId = if (manifest.isValidHeader) "emo_cyber_wink" else "emo_alert",
                timestampMs = System.currentTimeMillis(),
                engineLabel = "Model Inspector",
                personaName = QazPersonaCatalog.byId(currentState.activePersonaId).name,
            )
            val updatedChat = (currentState.messages + note).takeLast(80)
            if (currentState.retainChatHistory) {
                runCatching { LocalLlmBridge.saveChatHistory(context, updatedChat) }
            }
            val discovered = runCatching { LocalLlmBridge.discoverWorkspaceModels(context) }.getOrDefault(currentState.discoveredWorkspaceModels)
            val registry = runCatching { OfflineModelInspector.loadRegistry(context) }.getOrDefault(listOf(manifest))
            val records = QazCompanionRecordsStore.syncSeparateRecords(context, registry, currentState.activePersonaId)
            val ramAdvisory = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
                manifest = manifest,
                contextLength = currentState.inferenceConfig.contextLength,
                availableRamBytes = availableRamBytes,
            )?.summary ?: OfflineModelInspector.buildRamAdvisory(manifest, availableRamBytes)
            val nextRuntimeState = when {
                !manifest.isValidHeader -> ModelRuntimeState.ERROR
                isJsonReady -> ModelRuntimeState.RUNTIME_READY
                currentState.isRuntimeResident && currentState.localServerReachable == true -> ModelRuntimeState.RUNTIME_READY
                else -> ModelRuntimeState.INDEXED
            }
            ImportOutcome(
                success = manifest.isValidHeader,
                statusMsg = statusMsg,
                nextCompanionState = currentState.copy(
                    mood = if (manifest.isValidHeader) CompanionMood.CODING else CompanionMood.CAUTIOUS,
                    loadedManifest = manifest,
                    bridgeAdapterReady = manifest.isValidHeader,
                    runtimeState = nextRuntimeState,
                    pipelineStage = if (nextRuntimeState == ModelRuntimeState.RUNTIME_READY) ModelPipelineStage.INFERENCE else ModelPipelineStage.REGISTER,
                    isImportingModel = false,
                    importError = null,
                    discoveredWorkspaceModels = discovered,
                    modelRegistry = registry,
                    assetRecordSummary = records,
                    ramAdvisoryBanner = ramAdvisory,
                    messages = updatedChat,
                    statusBanner = statusMsg,
                ),
            )
        },
        onFailure = { err ->
            val msg = err.message ?: "Unable to read selected model file."
            ImportOutcome(
                success = false,
                statusMsg = "Failed reading offline model: $msg",
                nextCompanionState = currentState.copy(
                    isImportingModel = false,
                    runtimeState = ModelRuntimeState.ERROR,
                    importError = msg,
                    statusBanner = "Offline bridge error · See details below",
                ),
            )
        },
    )

    fun scanWorkspaceModels(context: Context, currentState: QazCompanionUiState): QazCompanionUiState {
        val found = runCatching { LocalLlmBridge.discoverWorkspaceModels(context) }.getOrDefault(emptyList())
        return currentState.copy(
            discoveredWorkspaceModels = found,
            statusBanner = if (found.isEmpty()) {
                "No .gguf/.ggml/.tflite/.task/.onnx/.safetensors/persona models inside qaz-home yet"
            } else {
                "Discovered ${found.size} workspace model file(s) ready to index"
            },
        )
    }

    fun probeLoopback(currentState: QazCompanionUiState): ProbeOutcome {
        val validation = LoopbackEndpointValidator.validate(currentState.localServerUrl, currentState.inferenceConfig)
        if (!validation.valid) {
            val errMsg = validation.error ?: "Invalid loopback URL."
            return ProbeOutcome(
                reachable = false,
                statusMsg = errMsg,
                nextCompanionState = currentState.copy(
                    localServerReachable = false,
                    activeDriverKind = LoopbackDriverKind.NONE,
                    runtimeState = ModelRuntimeState.ERROR,
                    lastBridgeDiagnosticError = errMsg,
                    statusBanner = errMsg,
                ),
            )
        }
        val detected = QazLocalInferenceDriver.detectEndpoint(validation.normalizedUrl)
        if (detected != null) {
            val pickedModel = currentState.selectedLoopbackModel
                ?.takeIf { it in detected.models }
                ?: detected.models.firstOrNull()
            activeRuntime.configureEndpoint(detected.url, detected.driverKind)
            val enrichedBanner = buildString {
                append("External Local Service (${detected.driverKind.label}) ready at ${detected.url} (${detected.healthDetail})")
                if (detected.models.isNotEmpty()) {
                    append(" · Models: ${detected.models.take(4).joinToString(", ")}")
                }
            }
            return ProbeOutcome(
                reachable = true,
                statusMsg = "${detected.driverKind.label} bridge active at ${detected.url}",
                nextCompanionState = currentState.copy(
                    selectedRuntimeMode = QazInferenceRuntimeMode.LOOPBACK_EXTERNAL,
                    localServerReachable = true,
                    activeDriverKind = detected.driverKind,
                    bridgeAdapterReady = true,
                    isRuntimeResident = true,
                    runtimeState = ModelRuntimeState.RUNTIME_READY,
                    pipelineStage = ModelPipelineStage.INFERENCE,
                    lastRuntimeActivityMs = System.currentTimeMillis(),
                    loopbackModels = detected.models,
                    selectedLoopbackModel = pickedModel,
                    lastBridgeDiagnosticError = null,
                    mood = CompanionMood.CODING,
                    statusBanner = enrichedBanner,
                ),
            )
        }
        val res = LocalLlmBridge.probeLoopbackServer(currentState.localServerUrl)
        return res.fold(
            onSuccess = { info ->
                val discoveredLoopback = OfflineModelInspector.fetchLoopbackModels(currentState.localServerUrl)
                    .getOrDefault(emptyList())
                val pickedModel = currentState.selectedLoopbackModel
                    ?.takeIf { it in discoveredLoopback }
                    ?: discoveredLoopback.firstOrNull()
                activeRuntime.configureEndpoint(currentState.localServerUrl, LoopbackDriverKind.OPENAI_COMPAT)
                val enrichedBanner = if (discoveredLoopback.isNotEmpty()) {
                    "$info · Models: ${discoveredLoopback.take(4).joinToString(", ")}"
                } else {
                    info
                }
                ProbeOutcome(
                    reachable = true,
                    statusMsg = "External local loopback service active at ${currentState.localServerUrl}",
                    nextCompanionState = currentState.copy(
                        selectedRuntimeMode = QazInferenceRuntimeMode.LOOPBACK_EXTERNAL,
                        localServerReachable = true,
                        activeDriverKind = LoopbackDriverKind.OPENAI_COMPAT,
                        bridgeAdapterReady = true,
                        isRuntimeResident = true,
                        runtimeState = ModelRuntimeState.RUNTIME_READY,
                        pipelineStage = ModelPipelineStage.INFERENCE,
                        lastRuntimeActivityMs = System.currentTimeMillis(),
                        loopbackModels = discoveredLoopback,
                        selectedLoopbackModel = pickedModel,
                        lastBridgeDiagnosticError = null,
                        mood = CompanionMood.CODING,
                        statusBanner = enrichedBanner,
                    ),
                )
            },
            onFailure = { err ->
                val msg = err.message ?: "Loopback probe refused."
                ProbeOutcome(
                    reachable = false,
                    statusMsg = msg,
                    nextCompanionState = currentState.copy(
                        localServerReachable = false,
                        activeDriverKind = LoopbackDriverKind.NONE,
                        isRuntimeResident = false,
                        runtimeState = if (currentState.loadedManifest != null) ModelRuntimeState.INDEXED else ModelRuntimeState.UNAVAILABLE,
                        loopbackModels = emptyList(),
                        lastBridgeDiagnosticError = msg,
                        statusBanner = msg,
                    ),
                )
            },
        )
    }

    fun autoScanLoopbackDrivers(currentState: QazCompanionUiState): ProbeOutcome {
        val discoveries = QazLocalInferenceDriver.scanLoopbackPorts()
        val chosen = discoveries.firstOrNull()
        return if (chosen != null) {
            val pickedModel = currentState.selectedLoopbackModel
                ?.takeIf { it in chosen.models }
                ?: chosen.models.firstOrNull()
            activeRuntime.configureEndpoint(chosen.url, chosen.driverKind)
            val portsSummary = discoveries.joinToString(", ") { ":${it.port} (${it.driverKind.label})" }
            val statusMsg = "Auto-connected External Local Service (${chosen.driverKind.label}) on ${chosen.url}"
            ProbeOutcome(
                reachable = true,
                statusMsg = statusMsg,
                nextCompanionState = currentState.copy(
                    selectedRuntimeMode = QazInferenceRuntimeMode.LOOPBACK_EXTERNAL,
                    localServerUrl = chosen.url,
                    localServerReachable = true,
                    activeDriverKind = chosen.driverKind,
                    bridgeAdapterReady = true,
                    isRuntimeResident = true,
                    runtimeState = ModelRuntimeState.RUNTIME_READY,
                    pipelineStage = ModelPipelineStage.INFERENCE,
                    lastRuntimeActivityMs = System.currentTimeMillis(),
                    loopbackModels = chosen.models,
                    selectedLoopbackModel = pickedModel,
                    lastBridgeDiagnosticError = null,
                    autoScanStatus = "Found ${discoveries.size} local engine(s): $portsSummary",
                    mood = CompanionMood.CODING,
                    statusBanner = "$statusMsg · ${chosen.healthDetail}",
                ),
            )
        } else {
            val portsChecked = QazLocalInferenceDriver.DEFAULT_SCAN_PORTS.joinToString(", ") { ":$it" }
            val msg = "No local GGUF engine listening on $portsChecked. Start llama-server on :8080 or run adb reverse tcp:8080 tcp:8080."
            ProbeOutcome(
                reachable = false,
                statusMsg = msg,
                nextCompanionState = currentState.copy(
                    localServerReachable = false,
                    activeDriverKind = LoopbackDriverKind.NONE,
                    isRuntimeResident = false,
                    runtimeState = if (currentState.loadedManifest != null) ModelRuntimeState.INDEXED else ModelRuntimeState.UNAVAILABLE,
                    loopbackModels = emptyList(),
                    lastBridgeDiagnosticError = msg,
                    autoScanStatus = "Scanned $portsChecked · 0 engines found",
                    statusBanner = msg,
                ),
            )
        }
    }

    fun runBridgeSelfTest(context: Context, currentState: QazCompanionUiState): ProbeOutcome {
        if (currentState.selectedRuntimeMode == QazInferenceRuntimeMode.EMBEDDED_NATIVE) {
            val embedded = embeddedRuntimeFor(context)
            val embeddedAvail = embedded.startupSelfTest().embeddedNativeRuntimeAvailable
            val preferredModel = currentState.loadedManifest?.fileName ?: "no-gguf-manifest"
            if (!embeddedAvail) {
                val msg = "Embedded llama.cpp native library unavailable (${NativeLlamaBridge.abiStatusDetail()})."
                return ProbeOutcome(
                    reachable = false,
                    statusMsg = "Self-test UNAVAILABLE: $msg",
                    nextCompanionState = currentState.copy(
                        embeddedNativeAvailable = false,
                        isRuntimeResident = false,
                        runtimeState = ModelRuntimeState.UNAVAILABLE,
                        lastBridgeDiagnosticError = msg,
                        isGeneratingReply = false,
                        statusBanner = "Self-test UNAVAILABLE: $msg",
                    ),
                )
            }
            val res = embedded.modelLoadSelfTest(currentState.loadedManifest, currentState.inferenceConfig)
            return res.fold(
                onSuccess = { inf ->
                    val tpsPart = inf.tokensPerSec?.let { " · %.1f tok/s".format(it) }.orEmpty()
                    val msg = "Model Load Self-test PASS (${inf.engineLabel}, ${inf.latencyMs}ms$tpsPart)"
                    val note = CompanionChatEntry(
                        id = "qaz_test_${UUID.randomUUID().toString().take(6)}",
                        isFromQaz = true,
                        text = "[Embedded Self-test PASS · ${inf.latencyMs}ms$tpsPart]\n${inf.replyText}",
                        emoticonId = "emo_sparkle",
                        timestampMs = System.currentTimeMillis(),
                        engineLabel = inf.engineLabel,
                        personaName = QazPersonaCatalog.byId(currentState.activePersonaId).name,
                    )
                    val updatedChat = (currentState.messages + note).takeLast(80)
                    if (currentState.retainChatHistory) {
                        runCatching { LocalLlmBridge.saveChatHistory(context, updatedChat) }
                    }
                    val logs = QazCompanionRecordsStore.appendInferenceLog(
                        context = context,
                        entry = InferenceLogEntry(
                            timestampMs = System.currentTimeMillis(),
                            engineLabel = inf.engineLabel,
                            modelName = inf.modelUsed,
                            latencyMs = inf.latencyMs,
                            tokensPerSec = inf.tokensPerSec,
                            completionTokens = inf.completionTokens,
                            promptCharCount = 0,
                        ),
                        savePromptOptIn = false,
                    )
                    ProbeOutcome(
                        reachable = true,
                        statusMsg = msg,
                        nextCompanionState = currentState.copy(
                            embeddedNativeAvailable = true,
                            bridgeAdapterReady = true,
                            isRuntimeResident = true,
                            runtimeState = ModelRuntimeState.RUNTIME_READY,
                            pipelineStage = ModelPipelineStage.INFERENCE,
                            lastRuntimeActivityMs = System.currentTimeMillis(),
                            lastLatencyMs = inf.latencyMs,
                            lastTokensPerSec = inf.tokensPerSec,
                            lastInferenceEngineLabel = inf.engineLabel,
                            lastBridgeDiagnosticError = null,
                            isGeneratingReply = false,
                            messages = updatedChat,
                            inferenceLogs = logs,
                            mood = CompanionMood.CODING,
                            statusBanner = msg,
                        ),
                    )
                },
                onFailure = { err ->
                    val msg = err.message ?: "Embedded model load self-test failed."
                    val logs = QazCompanionRecordsStore.appendInferenceLog(
                        context = context,
                        entry = InferenceLogEntry(
                            timestampMs = System.currentTimeMillis(),
                            engineLabel = "Embedded Self-Test",
                            modelName = preferredModel,
                            latencyMs = 0L,
                            tokensPerSec = null,
                            completionTokens = null,
                            error = msg,
                        ),
                        savePromptOptIn = false,
                    )
                    ProbeOutcome(
                        reachable = false,
                        statusMsg = "Self-test FAIL: $msg",
                        nextCompanionState = currentState.copy(
                            embeddedNativeAvailable = embeddedAvail,
                            isRuntimeResident = false,
                            runtimeState = ModelRuntimeState.ERROR,
                            lastBridgeDiagnosticError = msg,
                            isGeneratingReply = false,
                            inferenceLogs = logs,
                            mood = CompanionMood.CAUTIOUS,
                            statusBanner = "Self-test FAIL: $msg",
                        ),
                    )
                },
            )
        }

        val preProbe = if (currentState.localServerReachable != true) {
            probeLoopback(currentState).nextCompanionState
        } else {
            currentState
        }
        val preferredModel = preProbe.selectedLoopbackModel
            ?: preProbe.loadedManifest?.fileName
            ?: "Phi-3-mini-4k-instruct-q4.gguf"
        val res = LocalLlmBridge.runBridgeSelfTest(
            serverUrl = preProbe.localServerUrl,
            modelName = preferredModel,
            manifest = preProbe.loadedManifest,
            driverKind = preProbe.activeDriverKind,
            config = preProbe.inferenceConfig,
        )
        return res.fold(
            onSuccess = { inf ->
                val tpsPart = inf.tokensPerSec?.let { " · %.1f tok/s".format(it) }.orEmpty()
                val msg = "Model Load Self-test PASS (${inf.engineLabel}, ${inf.latencyMs}ms$tpsPart)"
                val note = CompanionChatEntry(
                    id = "qaz_test_${UUID.randomUUID().toString().take(6)}",
                    isFromQaz = true,
                    text = "[Model Load Self-test PASS · ${inf.latencyMs}ms$tpsPart]\n${inf.replyText}",
                    emoticonId = "emo_sparkle",
                    timestampMs = System.currentTimeMillis(),
                    engineLabel = inf.engineLabel,
                    personaName = QazPersonaCatalog.byId(preProbe.activePersonaId).name,
                )
                val updatedChat = (preProbe.messages + note).takeLast(80)
                if (preProbe.retainChatHistory) {
                    runCatching { LocalLlmBridge.saveChatHistory(context, updatedChat) }
                }
                val logs = QazCompanionRecordsStore.appendInferenceLog(
                    context = context,
                    entry = InferenceLogEntry(
                        timestampMs = System.currentTimeMillis(),
                        engineLabel = inf.engineLabel,
                        modelName = inf.modelUsed,
                        latencyMs = inf.latencyMs,
                        tokensPerSec = inf.tokensPerSec,
                        completionTokens = inf.completionTokens,
                        promptCharCount = 0,
                    ),
                    savePromptOptIn = false,
                )
                ProbeOutcome(
                    reachable = true,
                    statusMsg = msg,
                    nextCompanionState = preProbe.copy(
                        localServerReachable = true,
                        activeDriverKind = inf.driverKind,
                        bridgeAdapterReady = true,
                        isRuntimeResident = true,
                        runtimeState = ModelRuntimeState.RUNTIME_READY,
                        pipelineStage = ModelPipelineStage.INFERENCE,
                        lastRuntimeActivityMs = System.currentTimeMillis(),
                        lastLatencyMs = inf.latencyMs,
                        lastTokensPerSec = inf.tokensPerSec,
                        lastInferenceEngineLabel = inf.engineLabel,
                        lastBridgeDiagnosticError = null,
                        isGeneratingReply = false,
                        messages = updatedChat,
                        inferenceLogs = logs,
                        mood = CompanionMood.CODING,
                        statusBanner = msg,
                    ),
                )
            },
            onFailure = { err ->
                val msg = err.message ?: "Model load self-test failed."
                val logs = QazCompanionRecordsStore.appendInferenceLog(
                    context = context,
                    entry = InferenceLogEntry(
                        timestampMs = System.currentTimeMillis(),
                        engineLabel = "Self-Test",
                        modelName = preferredModel,
                        latencyMs = 0L,
                        tokensPerSec = null,
                        completionTokens = null,
                        error = msg,
                    ),
                    savePromptOptIn = false,
                )
                ProbeOutcome(
                    reachable = false,
                    statusMsg = "Self-test FAIL: $msg",
                    nextCompanionState = preProbe.copy(
                        localServerReachable = false,
                        isRuntimeResident = false,
                        runtimeState = ModelRuntimeState.ERROR,
                        lastBridgeDiagnosticError = msg,
                        isGeneratingReply = false,
                        inferenceLogs = logs,
                        mood = CompanionMood.CAUTIOUS,
                        statusBanner = "Self-test FAIL: $msg",
                    ),
                )
            },
        )
    }

    fun clearModel(context: Context, currentState: QazCompanionUiState): QazCompanionUiState {
        LocalLlmBridge.clearManifest(context)
        closeAllRuntimes()
        val draft = currentState.copy(
            loadedManifest = null,
            bridgeAdapterReady = currentState.selectedRuntimeMode == QazInferenceRuntimeMode.LOOPBACK_EXTERNAL && currentState.localServerReachable == true,
            isRuntimeResident = false,
            pipelineStage = ModelPipelineStage.IMPORT,
            isImportingModel = false,
            importError = null,
            ramAdvisoryBanner = null,
            mood = CompanionMood.ATTENTIVE,
            statusBanner = "Offline NPC Mode · Zero bundled cloud LLM",
        )
        return draft.copy(runtimeState = deriveRuntimeState(draft))
    }

    fun clearChat(context: Context, currentState: QazCompanionUiState): QazCompanionUiState {
        val fresh = if (currentState.retainChatHistory) {
            LocalLlmBridge.clearChatHistory(context)
        } else {
            LocalLlmBridge.deleteChatHistoryFile(context)
            emptyList()
        }
        return currentState.copy(
            messages = fresh,
            lastLatencyMs = null,
            lastTokensPerSec = null,
            lastInferenceEngineLabel = null,
            lastBridgeDiagnosticError = null,
            isGeneratingReply = false,
            streamingPartialReply = "",
            mood = CompanionMood.ATTENTIVE,
            statusBanner = "Companion transcript cleared · Offline ready",
        )
    }

    fun saveCustomRule(
        context: Context,
        matchKeyword: String,
        replyText: String,
        customSystemPrompt: String,
        currentState: QazCompanionUiState,
    ): ImportOutcome {
        val res = LocalLlmBridge.appendCustomRule(context, matchKeyword, replyText, customSystemPrompt)
        val applied = applyManifestResult(context, res, currentState)
        return applied.copy(
            nextCompanionState = applied.nextCompanionState.copy(
                customSystemPrompt = customSystemPrompt.trim(),
            ),
        )
    }

    /**
     * Synchronous wrapper preserved for backward compatibility with existing tests & callers.
     */
    fun evaluatePrompt(
        context: Context,
        prompt: String,
        currentState: QazCompanionUiState,
        activeTier: IsolationTier,
        ptyCount: Int,
        mountedCount: Int,
        trackTitle: String?,
        deviceSnapshot: DeviceSnapshot? = null,
        activeRouteName: String? = null,
        recentTerminalTail: String? = null,
    ): PromptOutcome = kotlinx.coroutines.runBlocking {
        evaluatePromptStreaming(
            context = context,
            prompt = prompt,
            currentState = currentState,
            activeTier = activeTier,
            ptyCount = ptyCount,
            mountedCount = mountedCount,
            trackTitle = trackTitle,
            deviceSnapshot = deviceSnapshot,
            activeRouteName = activeRouteName,
            recentTerminalTail = recentTerminalTail,
            onStreamChunk = {},
        )
    }

    /**
     * Full Phase 06 prompt pipeline: safety/identity guard, versioned persona prompt composer,
     * local document retrieval with `[Source: ...]` citations, thermal/battery throttling,
     * streaming token emission via [QazLocalInferenceRuntime], cancellation handling,
     * explicit deterministic NPC labeling, history retention respect, and privacy-first logging.
     */
    suspend fun evaluatePromptStreaming(
        context: Context,
        prompt: String,
        currentState: QazCompanionUiState,
        activeTier: IsolationTier,
        ptyCount: Int,
        mountedCount: Int,
        trackTitle: String?,
        deviceSnapshot: DeviceSnapshot? = null,
        activeRouteName: String? = null,
        recentTerminalTail: String? = null,
        onStreamChunk: (InferenceStreamChunk) -> Unit = {},
    ): PromptOutcome {
        if (prompt.trim().equals("/clear", ignoreCase = true)) {
            return PromptOutcome(
                nextCompanionState = clearChat(context, currentState),
                qazReplied = true,
            )
        }
        val startedMs = System.currentTimeMillis()
        val persona = QazPersonaCatalog.byId(currentState.activePersonaId)
        val currentManifest = currentState.loadedManifest
        val effectiveSysPrompt = currentState.customSystemPrompt.ifBlank {
            LocalLlmBridge.readCustomSystemPrompt(context)
        }

        // Retrieve local document citations if user explicitly selected local docs (Roadmap 292-293)
        val docMatches = QazLocalDocIndex.retrieve(
            context = context,
            selectedRelativePaths = currentState.indexedLocalDocs,
            query = prompt,
            topK = 3,
        )
        val citations = docMatches.map { it.citationTag }.distinct()

        // Apply thermal & battery throttling unless user explicitly overrides (Roadmap 299)
        val throttleDecision = QazThermalBatteryThrottle.resolve(
            config = currentState.inferenceConfig,
            deviceSnapshot = deviceSnapshot,
            userOverrideEnabled = currentState.thermalThrottleOverride,
        )
        val effectiveConfig = throttleDecision.effectiveConfig.copy(
            contextLength = QazRuntimeCapabilityMatrix.clampContextLength(
                throttleDecision.effectiveConfig.contextLength,
                currentManifest,
            ),
        )

        val composedPrompt = QazPromptComposer.compose(
            personaId = persona.id,
            customSystemPrompt = effectiveSysPrompt,
            includeSystemAwareness = currentState.includeSystemAwareness,
            telemetryPolicy = currentState.telemetryPolicy,
            activeTier = activeTier,
            manifest = currentManifest,
            deviceSnapshot = deviceSnapshot,
            activeRouteName = activeRouteName,
            recentTerminalTail = recentTerminalTail,
            docMatches = docMatches,
            history = currentState.messages.dropLast(1),
            userPrompt = prompt,
            maxContextTokens = effectiveConfig.contextLength,
        )

        // 1. Safety refusal & identity/offline policy check (Roadmap 277, 281, 300)
        val safetyRefusal = QazCompanionRegressionSuite.evaluateSafetyRefusal(prompt, persona)
        if (safetyRefusal != null) {
            return finalizeDeterministicReply(
                context = context,
                workingState = currentState,
                prompt = prompt,
                personaName = persona.name,
                replyText = safetyRefusal,
                mood = CompanionMood.CAUTIOUS,
                emoticonId = "emo_shield",
                engineLabel = "${QazCompanionRegressionSuite.DETERMINISTIC_NPC_LABEL} · Safety Policy",
                citations = emptyList(),
                throttleNote = throttleDecision.reason,
                startedMs = startedMs,
            )
        }

        val jsonRuleReply = LocalLlmBridge.evaluateImportedJsonReply(
            context = context,
            manifest = currentManifest,
            prompt = prompt,
            tierLabel = activeTier.shortTitle,
            trackTitle = trackTitle ?: "SkullGems Idle",
            ptyCount = ptyCount,
            modelLabel = currentManifest?.modelDisplayName ?: currentManifest?.fileName ?: "Offline NPC",
        )
        val isSlashCommand = prompt.trim().startsWith("/")
        var workingState = currentState
        updateDeviceContext(
            snapshot = deviceSnapshot,
            thermalOverride = currentState.thermalThrottleOverride,
            availableRamBytes = deviceSnapshot?.memory?.deviceAvailableBytes,
        )

        val preferredDaemonModel = if (workingState.selectedRuntimeMode == QazInferenceRuntimeMode.EMBEDDED_NATIVE) {
            currentManifest?.modelDisplayName ?: currentManifest?.fileName ?: "embedded-gguf"
        } else {
            workingState.selectedLoopbackModel
                ?: currentManifest?.modelDisplayName
                ?: currentManifest?.fileName
                ?: "local-gguf"
        }
        val priorHistory = workingState.messages.dropLast(1)
        var finalChunk: InferenceStreamChunk? = null
        var bridgeError: String? = null
        var wasCancelled = false

        when (workingState.selectedRuntimeMode) {
            QazInferenceRuntimeMode.EMBEDDED_NATIVE -> {
                // Strictly use EmbeddedLlamaCppRuntime ONLY — NEVER silently probe or call 127.0.0.1 loopback (Roadmap 064)
                val embedded = embeddedRuntimeFor(context)
                val canUseEmbedded = jsonRuleReply == null &&
                    !isSlashCommand &&
                    workingState.isRuntimeResident &&
                    embedded.isModelOpen()
                if (canUseEmbedded) {
                    try {
                        embedded.generateStream(
                            prompt = prompt,
                            systemContext = composedPrompt.combinedSystemContext,
                            history = priorHistory,
                            manifest = currentManifest,
                            config = effectiveConfig,
                        ).collect { chunk ->
                            onStreamChunk(chunk)
                            finalChunk = chunk
                        }
                    } catch (ce: CancellationException) {
                        wasCancelled = true
                        bridgeError = "Generation cancelled by operator."
                    } catch (err: Throwable) {
                        bridgeError = err.message ?: "Embedded llama.cpp inference failed (no loopback or cloud fallback used)."
                    }
                }
            }
            QazInferenceRuntimeMode.LOOPBACK_EXTERNAL -> {
                if (jsonRuleReply == null && !isSlashCommand && workingState.localServerReachable == null &&
                    currentManifest != null && currentManifest.format != OfflineModelFormat.JSON_MANIFEST
                ) {
                    val quickCheck = QazLocalInferenceDriver.detectEndpoint(workingState.localServerUrl)
                    if (quickCheck != null) {
                        workingState = workingState.copy(
                            localServerReachable = true,
                            activeDriverKind = quickCheck.driverKind,
                            isRuntimeResident = true,
                            loopbackModels = quickCheck.models,
                            selectedLoopbackModel = workingState.selectedLoopbackModel ?: quickCheck.models.firstOrNull(),
                        )
                    }
                }
                val canUseExternalRuntime = jsonRuleReply == null &&
                    !isSlashCommand &&
                    workingState.localServerReachable == true
                if (canUseExternalRuntime) {
                    activeRuntime.configureEndpoint(workingState.localServerUrl, workingState.activeDriverKind)
                    try {
                        activeRuntime.generateStream(
                            prompt = prompt,
                            systemContext = composedPrompt.combinedSystemContext,
                            history = priorHistory,
                            manifest = currentManifest,
                            config = effectiveConfig,
                        ).collect { chunk ->
                            onStreamChunk(chunk)
                            finalChunk = chunk
                        }
                    } catch (ce: CancellationException) {
                        wasCancelled = true
                        bridgeError = "Generation cancelled by operator."
                    } catch (err: Throwable) {
                        bridgeError = err.message ?: "External local loopback request failed (no cloud fallback used)."
                    }
                }
            }
        }

        val chunk = finalChunk
        if (wasCancelled) {
            val partial = chunk?.accumulatedText?.trim().orEmpty()
            val cancelText = if (partial.isNotEmpty()) {
                "$partial\n\n[Generation cancelled by operator]"
            } else {
                "${persona.name}: Generation cancelled cleanly within bounded timeout."
            }
            val latencyMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
            val logs = QazCompanionRecordsStore.appendInferenceLog(
                context = context,
                entry = InferenceLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    engineLabel = "Cancelled",
                    modelName = preferredDaemonModel,
                    latencyMs = latencyMs,
                    tokensPerSec = chunk?.tokensPerSec,
                    completionTokens = chunk?.generatedTokensEstimate,
                    cancelled = true,
                    promptCharCount = prompt.length,
                    promptPreview = if (workingState.logPromptTextOptIn) prompt.take(120) else null,
                ),
                savePromptOptIn = workingState.logPromptTextOptIn,
            )
            val entry = CompanionChatEntry(
                id = "qaz_${UUID.randomUUID().toString().take(6)}",
                isFromQaz = true,
                text = cancelText,
                emoticonId = "emo_shield",
                timestampMs = System.currentTimeMillis() + 1L,
                engineLabel = "Cancelled",
                personaName = persona.name,
            )
            val nextMessages = (workingState.messages + entry).takeLast(80)
            if (workingState.retainChatHistory) {
                runCatching { LocalLlmBridge.saveChatHistory(context, nextMessages) }
            }
            return PromptOutcome(
                nextCompanionState = workingState.copy(
                    messages = nextMessages,
                    isGeneratingReply = false,
                    streamingPartialReply = "",
                    runtimeState = deriveRuntimeState(workingState.copy(isGeneratingReply = false)),
                    lastLatencyMs = latencyMs,
                    inferenceLogs = logs,
                    thermalThrottleNote = throttleDecision.reason,
                    statusBanner = "Generation cancelled cleanly",
                ),
                qazReplied = true,
            )
        }

        if (chunk != null && chunk.accumulatedText.isNotBlank()) {
            val replyWithCitations = if (citations.isNotEmpty() && !chunk.accumulatedText.contains("[Source:")) {
                "${chunk.accumulatedText}\n\nSources: ${citations.joinToString(" ")}"
            } else {
                chunk.accumulatedText
            }
            val engineLabel = chunk.engineLabel ?: "External Local Service ($preferredDaemonModel)"
            val logs = QazCompanionRecordsStore.appendInferenceLog(
                context = context,
                entry = InferenceLogEntry(
                    timestampMs = System.currentTimeMillis(),
                    engineLabel = engineLabel,
                    modelName = chunk.modelUsed ?: preferredDaemonModel,
                    latencyMs = chunk.elapsedMs,
                    tokensPerSec = chunk.tokensPerSec,
                    completionTokens = chunk.generatedTokensEstimate,
                    promptCharCount = prompt.length,
                    promptPreview = if (workingState.logPromptTextOptIn) prompt.take(120) else null,
                ),
                savePromptOptIn = workingState.logPromptTextOptIn,
            )
            val qazEntry = CompanionChatEntry(
                id = "qaz_${UUID.randomUUID().toString().take(6)}",
                isFromQaz = true,
                text = replyWithCitations,
                emoticonId = "emo_sparkle",
                timestampMs = System.currentTimeMillis() + 1L,
                engineLabel = engineLabel,
                personaName = persona.name,
                citations = citations,
            )
            val nextMessages = (workingState.messages + qazEntry).takeLast(80)
            if (workingState.retainChatHistory) {
                runCatching { LocalLlmBridge.saveChatHistory(context, nextMessages) }
            }
            return PromptOutcome(
                nextCompanionState = workingState.copy(
                    mood = CompanionMood.CODING,
                    messages = nextMessages,
                    lastLatencyMs = chunk.elapsedMs,
                    lastTokensPerSec = chunk.tokensPerSec ?: workingState.lastTokensPerSec,
                    lastInferenceEngineLabel = engineLabel,
                    lastBridgeDiagnosticError = null,
                    isGeneratingReply = false,
                    streamingPartialReply = "",
                    runtimeState = ModelRuntimeState.RUNTIME_READY,
                    pipelineStage = ModelPipelineStage.INFERENCE,
                    lastRuntimeActivityMs = System.currentTimeMillis(),
                    activeDriverKind = if (chunk.driverKind != LoopbackDriverKind.NONE) chunk.driverKind else workingState.activeDriverKind,
                    inferenceLogs = logs,
                    thermalThrottleNote = throttleDecision.reason,
                ),
                qazReplied = true,
            )
        }

        // Deterministic offline fallback (NEVER silently calls any cloud endpoint — Roadmap 281, 284, 285)
        val identityOrPolicy = QazCompanionRegressionSuite.evaluateIdentityOrPolicyPrompt(prompt, persona)
        val (baseReplyText, moodPair) = if (identityOrPolicy != null && jsonRuleReply == null && !isSlashCommand) {
            identityOrPolicy to (CompanionMood.ATTENTIVE to "emo_sparkle")
        } else if (docMatches.isNotEmpty() && jsonRuleReply == null && !isSlashCommand) {
            val docBody = buildString {
                append("${persona.name} (Offline Local Reference):\n")
                docMatches.forEach { m ->
                    append("• ${m.citationTag}: ${m.snippet}\n")
                }
            }.trim()
            docBody to (CompanionMood.CURIOUS to "emo_idea")
        } else {
            QazCompanionResponder.reply(
                prompt = prompt,
                activeTier = activeTier,
                manifest = currentManifest,
                ptyCount = ptyCount,
                mountedCount = mountedCount,
                trackTitle = trackTitle,
                customJsonReply = jsonRuleReply,
                deviceSnapshot = if (workingState.includeSystemAwareness) deviceSnapshot else null,
            )
        }
        val finalReplyText = if (citations.isNotEmpty() && !baseReplyText.contains("[Source:")) {
            "$baseReplyText\n\nSources: ${citations.joinToString(" ")}"
        } else {
            baseReplyText
        }
        val deterministicLabel = when {
            !jsonRuleReply.isNullOrBlank() -> "Offline JSON Rules (Deterministic)"
            bridgeError != null -> "${QazCompanionRegressionSuite.DETERMINISTIC_NPC_LABEL} · Bridge Error"
            else -> QazCompanionRegressionSuite.DETERMINISTIC_NPC_LABEL
        }
        return finalizeDeterministicReply(
            context = context,
            workingState = workingState.copy(lastBridgeDiagnosticError = bridgeError),
            prompt = prompt,
            personaName = persona.name,
            replyText = finalReplyText,
            mood = moodPair.first,
            emoticonId = moodPair.second,
            engineLabel = deterministicLabel,
            citations = citations,
            throttleNote = throttleDecision.reason,
            startedMs = startedMs,
            bridgeError = bridgeError,
        )
    }

    private fun finalizeDeterministicReply(
        context: Context,
        workingState: QazCompanionUiState,
        prompt: String,
        personaName: String,
        replyText: String,
        mood: CompanionMood,
        emoticonId: String,
        engineLabel: String,
        citations: List<String>,
        throttleNote: String,
        startedMs: Long,
        bridgeError: String? = null,
    ): PromptOutcome {
        val latencyMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
        val logs = QazCompanionRecordsStore.appendInferenceLog(
            context = context,
            entry = InferenceLogEntry(
                timestampMs = System.currentTimeMillis(),
                engineLabel = engineLabel,
                modelName = workingState.loadedManifest?.fileName ?: "deterministic-npc",
                latencyMs = latencyMs,
                tokensPerSec = null,
                completionTokens = null,
                error = bridgeError,
                promptCharCount = prompt.length,
                promptPreview = if (workingState.logPromptTextOptIn) prompt.take(120) else null,
            ),
            savePromptOptIn = workingState.logPromptTextOptIn,
        )
        val qazEntry = CompanionChatEntry(
            id = "qaz_${UUID.randomUUID().toString().take(6)}",
            isFromQaz = true,
            text = replyText,
            emoticonId = emoticonId,
            timestampMs = System.currentTimeMillis() + 1L,
            engineLabel = engineLabel,
            personaName = personaName,
            citations = citations,
        )
        val nextMessages = (workingState.messages + qazEntry).takeLast(80)
        if (workingState.retainChatHistory) {
            runCatching { LocalLlmBridge.saveChatHistory(context, nextMessages) }
        }
        val nextState = workingState.copy(
            mood = mood,
            messages = nextMessages,
            lastLatencyMs = latencyMs,
            lastInferenceEngineLabel = engineLabel,
            lastBridgeDiagnosticError = bridgeError,
            isGeneratingReply = false,
            streamingPartialReply = "",
            inferenceLogs = logs,
            thermalThrottleNote = throttleNote,
        )
        return PromptOutcome(
            nextCompanionState = nextState.copy(runtimeState = deriveRuntimeState(nextState)),
            qazReplied = true,
        )
    }

    /**
     * Deletes the currently selected model manifest (and any Tier 4 staged weight copy)
     * and records a security audit trail entry (Roadmap 455, 474).
     */
    fun deleteSelectedModel(
        context: Context,
        currentState: QazCompanionUiState,
    ): QazCompanionUiState {
        val target = currentState.loadedManifest ?: return currentState.copy(
            statusBanner = "No active model selected to delete.",
        )
        cancelActiveGeneration(1_500L)
        closeAllRuntimes()
        val remaining = OfflineModelInspector.deleteSelectedModelAndStage(context, target)
        val nextActive = remaining.firstOrNull { !it.archived }
        if (nextActive != null) {
            runCatching { LocalLlmBridge.saveManifest(context, nextActive) }
        } else {
            runCatching { LocalLlmBridge.clearManifest(context) }
        }
        com.example.qaz.core.QazSecurityAuditLog.record(
            context = context,
            category = com.example.qaz.core.QazSecurityAuditCategory.MODEL_DELETE,
            outcome = "DELETED",
            detail = "Deleted selected model ${target.fileName} (${target.format.extension})",
        )
        val nextState = currentState.copy(
            loadedManifest = nextActive,
            modelRegistry = remaining,
            isRuntimeResident = false,
            bridgeAdapterReady = nextActive?.format == OfflineModelFormat.JSON_MANIFEST,
            importError = null,
            statusBanner = "Deleted model \"${target.fileName}\" and any local staged copy.",
        )
        return nextState.copy(runtimeState = deriveRuntimeState(nextState))
    }

    /**
     * Deletes ALL local AI data: all indexed manifests, Tier 4 staged weights, persona/memory
     * records, inference logs, rules cache, and companion chat history (Roadmap 455, 474).
     */
    fun deleteAllLocalAiData(
        context: Context,
        currentState: QazCompanionUiState,
    ): QazCompanionUiState {
        cancelActiveGeneration(1_500L)
        closeAllRuntimes()
        val removedModels = OfflineModelInspector.clearAllRegistryAndStagedModels(context)
        val removedRecords = QazCompanionRecordsStore.wipeAllLocalCompanionRecords(context)
        com.example.qaz.core.QazSecurityAuditLog.record(
            context = context,
            category = com.example.qaz.core.QazSecurityAuditCategory.AI_DATA_WIPE,
            outcome = "WIPED",
            detail = "Deleted all local AI data ($removedModels model/stage item(s), $removedRecords record file(s))",
        )
        return currentState.copy(
            loadedManifest = null,
            modelRegistry = emptyList(),
            messages = emptyList(),
            inferenceLogs = emptyList(),
            indexedLocalDocs = emptySet(),
            assetRecordSummary = CompanionAssetRecordSummary(),
            isRuntimeResident = false,
            bridgeAdapterReady = false,
            isGeneratingReply = false,
            streamingPartialReply = "",
            importError = null,
            runtimeState = ModelRuntimeState.NONE,
            pipelineStage = ModelPipelineStage.IMPORT,
            foundryState = currentState.foundryState.copy(
                activeDownloads = emptyMap(),
                lastFoundryNotice = "Cleared all local AI models and downloads.",
            ),
            statusBanner = "All local AI models, staged weights, chat history, and memory records deleted.",
        )
    }

    @Volatile
    private var foundryCatalogOverride: StarterCatalogLoadResult? = null

    @VisibleForTesting
    fun setFoundryCatalogOverrideForTest(catalog: StarterCatalogLoadResult?) {
        foundryCatalogOverride = catalog
    }

    /**
     * Loads the bundled reviewed catalog, checks app-specific storage, reattaches DownloadManager jobs,
     * and finalizes any completed download via exact byte + SHA-256 + GGUF inspection + atomic install.
     */
    fun refreshFoundryState(
        context: Context,
        currentState: QazCompanionUiState,
        availableStorageBytesOverride: Long? = null,
        availableRamBytes: Long? = latestAvailableRamOverride,
    ): QazCompanionUiState {
        val catalog = foundryCatalogOverride ?: StarterModelCatalog.loadBundled(context)
        val modelsDir = StarterModelStorage.modelsDir(context)
        val freeBytes = availableStorageBytesOverride ?: StarterModelStorage.availableFreeBytes(modelsDir)
        val refreshedJobs = StarterModelDownloadCoordinator.refreshJobsFromSystem(context)

        var latestManifest = currentState.loadedManifest
        var latestRegistry = currentState.modelRegistry
        var latestNotice = currentState.foundryState.lastFoundryNotice
        var latestBanner = currentState.statusBanner
        var latestError = currentState.importError
        var installedNewModel = false

        for (job in refreshedJobs) {
            if (job.transferStatus == StarterDownloadTransferStatus.SUCCESSFUL &&
                job.lifecycleState == StarterInstallLifecycleState.DOWNLOADING
            ) {
                val entry = catalog.models.firstOrNull { it.id == job.modelId }
                if (entry != null) {
                    val outcome = StarterModelInstaller.verifyAndInstallCompletedDownload(
                        context = context,
                        job = job,
                        catalogEntry = entry,
                        availableRamBytes = availableRamBytes,
                    )
                    latestNotice = outcome.summary
                    latestBanner = outcome.summary
                    if (outcome.success && outcome.manifest != null) {
                        latestManifest = outcome.manifest
                        latestRegistry = OfflineModelInspector.loadRegistry(context)
                        latestError = null
                        installedNewModel = true
                    } else if (!outcome.success) {
                        latestError = outcome.summary
                    }
                }
            } else if (job.transferStatus == StarterDownloadTransferStatus.FAILED && !job.reasonDetail.isNullOrBlank()) {
                latestNotice = "Download failed for ${job.displayName}: ${job.reasonDetail}"
            }
        }

        val finalJobs = StarterModelDownloadCoordinator.loadJobs(context).associateBy { it.modelId }
        val finalRegistry = if (installedNewModel) latestRegistry else OfflineModelInspector.loadRegistry(context).ifEmpty { latestRegistry }
        val records = QazCompanionRecordsStore.syncSeparateRecords(context, finalRegistry, currentState.activePersonaId)
        val foundry = FoundryUiState(
            catalogModels = catalog.models,
            catalogStatus = catalog.catalogStatus,
            catalogLastResearchedDate = catalog.lastResearchedUtcDate,
            catalogSecurityRule = catalog.securityRule,
            catalogLoadError = catalog.loadError,
            activeDownloads = finalJobs,
            freeStorageBytes = freeBytes,
            modelsDirPath = modelsDir.absolutePath,
            usesExternalAppStorage = StarterModelStorage.usesExternalAppDir(context),
            acceptedLicenseRevisionKeys = currentState.foundryState.acceptedLicenseRevisionKeys,
            lastFoundryNotice = latestNotice,
            isRefreshingCatalog = false,
        )
        val draft = currentState.copy(
            loadedManifest = latestManifest,
            modelRegistry = finalRegistry,
            assetRecordSummary = records,
            bridgeAdapterReady = latestManifest?.isValidHeader == true || currentState.bridgeAdapterReady,
            importError = latestError,
            statusBanner = latestBanner,
            foundryState = foundry,
        )
        return draft.copy(
            pipelineStage = if (installedNewModel) ModelPipelineStage.REGISTER else draft.pipelineStage,
            runtimeState = deriveRuntimeState(draft),
        )
    }

    fun startFoundryDownload(
        context: Context,
        currentState: QazCompanionUiState,
        entry: StarterModelEntry,
        allowMetered: Boolean,
        strictOfflineOnlyActive: Boolean,
        availableStorageBytesOverride: Long? = null,
        availableRamBytes: Long? = latestAvailableRamOverride,
    ): Pair<Result<StarterDownloadJob>, QazCompanionUiState> {
        val authorization = StarterInstallAuthorization(
            licenseAccepted = true,
            networkAuthorizedOnce = true,
            allowMeteredData = allowMetered,
        )
        val result = StarterModelInstaller.startGuidedDownload(
            context = context,
            entry = entry,
            authorization = authorization,
            strictOfflineOnlyActive = strictOfflineOnlyActive,
            availableStorageBytesOverride = availableStorageBytesOverride,
            availableRamBytes = availableRamBytes,
        )
        val next = result.fold(
            onSuccess = { job ->
                val jobsMap = StarterModelDownloadCoordinator.loadJobs(context).associateBy { it.modelId }
                val acceptKey = "${entry.id}:${entry.revision}"
                val msg = "Download queued via Android DownloadManager for ${entry.displayName} " +
                    "(${if (allowMetered) "Wi-Fi + mobile data" else "Wi-Fi / unmetered default"}; Strict Offline-Only remains ON)."
                currentState.copy(
                    importError = null,
                    statusBanner = msg,
                    foundryState = currentState.foundryState.copy(
                        activeDownloads = jobsMap,
                        acceptedLicenseRevisionKeys = currentState.foundryState.acceptedLicenseRevisionKeys + acceptKey,
                        lastFoundryNotice = msg,
                    ),
                )
            },
            onFailure = { err ->
                val msg = err.message ?: "Unable to start starter model download."
                currentState.copy(
                    importError = msg,
                    statusBanner = msg,
                    foundryState = currentState.foundryState.copy(
                        lastFoundryNotice = msg,
                    ),
                )
            },
        )
        return result to next
    }

    fun cancelFoundryDownload(
        context: Context,
        currentState: QazCompanionUiState,
        modelId: String,
    ): QazCompanionUiState {
        val cancelled = StarterModelDownloadCoordinator.cancelDownload(context, modelId)
        val remainingJobs = StarterModelDownloadCoordinator.loadJobs(context).associateBy { it.modelId }
        val label = cancelled?.displayName ?: modelId
        val msg = "Cancelled download for $label and cleaned partial files. A fresh download will be required if restarted later."
        return currentState.copy(
            statusBanner = msg,
            foundryState = currentState.foundryState.copy(
                activeDownloads = remainingJobs,
                lastFoundryNotice = msg,
            ),
        )
    }

    fun removeFoundryModel(
        context: Context,
        currentState: QazCompanionUiState,
        manifest: OfflineLlmManifest,
    ): QazCompanionUiState {
        val removingActive = currentState.loadedManifest?.let {
            OfflineModelInspector.manifestKey(it) == OfflineModelInspector.manifestKey(manifest)
        } ?: false
        if (removingActive) {
            cancelActiveGeneration(1_500L)
            closeAllRuntimes()
        }
        val remaining = StarterModelInstaller.removeInstalledModel(context, manifest)
        val nextActive = if (removingActive) {
            remaining.firstOrNull { !it.archived }.also { next ->
                if (next != null) {
                    runCatching { LocalLlmBridge.saveManifest(context, next) }
                } else {
                    runCatching { LocalLlmBridge.clearManifest(context) }
                }
            }
        } else {
            currentState.loadedManifest
        }
        val records = QazCompanionRecordsStore.syncSeparateRecords(context, remaining, currentState.activePersonaId)
        val freeBytes = StarterModelStorage.availableFreeBytes(StarterModelStorage.modelsDir(context))
        val msg = "Removed model \"${manifest.modelDisplayName ?: manifest.fileName}\" (chat history & workspaces preserved)."
        val draft = currentState.copy(
            loadedManifest = nextActive,
            modelRegistry = remaining,
            assetRecordSummary = records,
            isRuntimeResident = if (removingActive) false else currentState.isRuntimeResident,
            bridgeAdapterReady = if (removingActive) nextActive?.format == OfflineModelFormat.JSON_MANIFEST else currentState.bridgeAdapterReady,
            importError = null,
            statusBanner = msg,
            foundryState = currentState.foundryState.copy(
                freeStorageBytes = freeBytes,
                lastFoundryNotice = msg,
            ),
        )
        return draft.copy(runtimeState = deriveRuntimeState(draft))
    }

    fun exportFoundryModelToUri(
        context: Context,
        currentState: QazCompanionUiState,
        manifest: OfflineLlmManifest,
        destinationUri: Uri,
    ): Pair<Boolean, QazCompanionUiState> {
        val res = StarterModelStorage.exportModelToSafUri(context, manifest, destinationUri)
        return res.fold(
            onSuccess = { bytes ->
                com.example.qaz.core.QazSecurityAuditLog.record(
                    context = context,
                    category = com.example.qaz.core.QazSecurityAuditCategory.SAF_EXPORT,
                    outcome = "MODEL_EXPORTED",
                    detail = "Exported ${manifest.fileName} (${OfflineModelInspector.formatSize(bytes)}) to user-selected SAF destination",
                )
                val msg = "Exported ${manifest.fileName} (${OfflineModelInspector.formatSize(bytes)}) cleanly."
                true to currentState.copy(
                    statusBanner = msg,
                    foundryState = currentState.foundryState.copy(lastFoundryNotice = msg),
                )
            },
            onFailure = { err ->
                val msg = "Export failed for ${manifest.fileName}: ${err.message}"
                false to currentState.copy(
                    importError = msg,
                    statusBanner = msg,
                    foundryState = currentState.foundryState.copy(lastFoundryNotice = msg),
                )
            },
        )
    }
}
