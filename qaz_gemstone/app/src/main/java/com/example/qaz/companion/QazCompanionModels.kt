package com.example.qaz.companion

enum class OfflineModelFormat(val extension: String, val label: String) {
    GGUF("gguf", "GGUF (llama.cpp weights)"),
    GGML("ggml", "GGML Legacy Weights"),
    ONNX("onnx", "ONNX Runtime Graph"),
    TFLITE("tflite", "LiteRT / TFLite FlatBuffer"),
    TASK("task", "MediaPipe LLM Task Bundle"),
    LITERTLM("litertlm", "LiteRT-LM Bundle"),
    SAFETENSORS("safetensors", "Safetensors Weights"),
    PTE("pte", "ExecuTorch Program"),
    JSON_MANIFEST("json", "Model Adapter Manifest"),
    BIN("bin", "Raw Weights Binary"),
    UNKNOWN("", "Unrecognized Format");

    companion object {
        fun fromFileName(name: String): OfflineModelFormat {
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext.isEmpty() || ext == name.lowercase()) return UNKNOWN
            return when (ext) {
                "ggmf", "ggjt" -> GGML
                "tfl" -> TFLITE
                else -> entries.firstOrNull { it.extension.isNotEmpty() && it.extension == ext } ?: UNKNOWN
            }
        }
    }
}

enum class CompanionMood(val label: String, val kaomoji: String) {
    ATTENTIVE("Attentive", "(◕‿◕✿)"),
    CODING("Dev Ops", "(ง •̀_•́)ง"),
    PLAYING_MUSIC("Vibing", "♪(┌・。・)┌"),
    CAUTIOUS("Shield Lock", "(•̀ᴗ•́)و"),
    CURIOUS("Scanning", "(☉_☉)"),
}

enum class StarterInstallLifecycleState(val label: String) {
    NOT_INSTALLED("Not Installed"),
    DOWNLOADING("Downloading"),
    VERIFYING("Verifying"),
    INSTALLED("Downloaded / Installed"),
    INDEXED("Verified & Indexed"),
    RUNTIME_READY("Runtime Ready"),
    ERROR("Error"),
}

data class FoundryUiState(
    val catalogModels: List<StarterModelEntry> = emptyList(),
    val catalogStatus: String = "",
    val catalogLastResearchedDate: String = "",
    val catalogSecurityRule: String = "",
    val catalogLoadError: String? = null,
    val activeDownloads: Map<String, StarterDownloadJob> = emptyMap(),
    val freeStorageBytes: Long = 0L,
    val modelsDirPath: String = "",
    val usesExternalAppStorage: Boolean = true,
    val acceptedLicenseRevisionKeys: Set<String> = emptySet(),
    val lastFoundryNotice: String? = null,
    val isRefreshingCatalog: Boolean = false,
)

data class OfflineLlmManifest(
    val fileName: String,
    val format: OfflineModelFormat,
    val fileSizeBytes: Long,
    val sha256: String,
    val isValidHeader: Boolean,
    val ggufVersion: Int? = null,
    val tensorCount: Long? = null,
    val kvCount: Long? = null,
    val architecture: String? = null,
    val modelDisplayName: String? = null,
    val contextLength: Long? = null,
    val quantizationHint: String? = null,
    val isSampledFingerprint: Boolean = false,
    val statusDetail: String,
    val importedAtMs: Long,
    val safUri: String,
    val personaGreeting: String? = null,
    val tokenizerModel: String? = null,
    val chatTemplatePresent: Boolean = false,
    val chatTemplatePreview: String? = null,
    val hasPersistableUriGrant: Boolean = false,
    val localStagedPath: String? = null,
    val sourceType: String = "SAF",
    val estimatedRamMb: Long? = null,
    val archived: Boolean = false,
    val licenseAcceptedAtMs: Long? = null,
    val sourceRepository: String? = null,
    val pinnedRevision: String? = null,
    val licenseName: String? = null,
    val installLifecycleState: String? = null,
    val integrityStale: Boolean = false,
    val lastVerifiedAtMs: Long? = null,
    val fileLastModifiedMs: Long? = null,
)

data class ModelBenchmarkResult(
    val modelKey: String,
    val modelName: String,
    val engineLabel: String,
    val loadTimeMs: Long,
    val firstTokenDelayMs: Long,
    val tokensPerSec: Float,
    val generatedTokens: Int,
    val peakAppMemoryMb: Long,
    val thermalStart: String,
    val thermalEnd: String,
    val thermalTrend: String,
    val contextUsed: Int,
    val measuredAtMs: Long,
    val isDeviceSpecificMeasurement: Boolean = true,
)

data class CompanionChatEntry(
    val id: String,
    val isFromQaz: Boolean,
    val text: String,
    val emoticonId: String? = null,
    val timestampMs: Long,
    val engineLabel: String? = null,
    val personaName: String? = null,
    val citations: List<String> = emptyList(),
)

enum class QazInferenceRuntimeMode(val id: String, val label: String, val shortLabel: String) {
    EMBEDDED_NATIVE("embedded_llama_cpp", "Embedded Native (llama.cpp JNI)", "Embedded JNI"),
    LOOPBACK_EXTERNAL("loopback_external_local", "External Local Service (127.0.0.1)", "127.0.0.1 Loopback"),
}

data class QazCompanionUiState(
    val mood: CompanionMood = CompanionMood.ATTENTIVE,
    val loadedManifest: OfflineLlmManifest? = null,
    val bridgeAdapterReady: Boolean = false,
    val selectedRuntimeMode: QazInferenceRuntimeMode = QazInferenceRuntimeMode.EMBEDDED_NATIVE,
    val embeddedNativeAvailable: Boolean = NativeLlamaBridge.isAvailable(),
    val runtimeState: ModelRuntimeState = ModelRuntimeState.NONE,
    val pipelineStage: ModelPipelineStage = ModelPipelineStage.IMPORT,
    val isRuntimeResident: Boolean = false,
    val isImportingModel: Boolean = false,
    val importError: String? = null,
    val localServerUrl: String = "http://127.0.0.1:8080",
    val localServerReachable: Boolean? = null,
    val activeDriverKind: LoopbackDriverKind = LoopbackDriverKind.NONE,
    val inferenceConfig: QazInferenceConfig = QazInferenceConfig(),
    val includeSystemAwareness: Boolean = true,
    val telemetryPolicy: TelemetryContextPolicy = TelemetryContextPolicy(),
    val activePersonaId: String = QazPersonaCatalog.ID_QAZ,
    val discoveredWorkspaceModels: List<String> = emptyList(),
    val messages: List<CompanionChatEntry> = emptyList(),
    val statusBanner: String = "Offline NPC Mode · Zero bundled cloud LLM",
    val customSystemPrompt: String = "",
    val modelRegistry: List<OfflineLlmManifest> = emptyList(),
    val registryFilter: ModelRegistryFilter = ModelRegistryFilter.ALL,
    val loopbackModels: List<String> = emptyList(),
    val selectedLoopbackModel: String? = null,
    val lastLatencyMs: Long? = null,
    val lastTokensPerSec: Float? = null,
    val lastInferenceEngineLabel: String? = null,
    val lastBridgeDiagnosticError: String? = null,
    val isGeneratingReply: Boolean = false,
    val streamingPartialReply: String = "",
    val streamingElapsedMs: Long = 0L,
    val streamingTokensPerSec: Float? = null,
    val streamingTokenCount: Int = 0,
    val autoScanStatus: String? = null,
    val isStagingModel: Boolean = false,
    val ramAdvisoryBanner: String? = null,
    val autoUnloadEnabled: Boolean = true,
    val autoUnloadIdleMinutes: Int = 10,
    val lastRuntimeActivityMs: Long = 0L,
    val retainChatHistory: Boolean = true,
    val logPromptTextOptIn: Boolean = false,
    val thermalThrottleOverride: Boolean = false,
    val thermalThrottleNote: String? = null,
    val licenseAcceptedForImport: Boolean = false,
    val selectableLocalDocs: List<String> = emptyList(),
    val indexedLocalDocs: Set<String> = emptySet(),
    val inferenceLogs: List<InferenceLogEntry> = emptyList(),
    val assetRecordSummary: CompanionAssetRecordSummary = CompanionAssetRecordSummary(),
    val startupSelfTestResult: RuntimeStartupCheckResult? = null,
    val foundryState: FoundryUiState = FoundryUiState(),
    val benchmarks: Map<String, ModelBenchmarkResult> = emptyMap(),
    val isRunningBenchmark: Boolean = false,
    val activeTaskerFeature: QazAiTaskerFeatureId = QazAiTaskerFeatureId.GENERATE_MUSIC,
    val activeTaskerFolder: QazAiTaskerFolderId? = null,
    val taskerAutoExpandFoundry: Boolean = false,
    val lastTaskerResult: QazAiTaskerCollaborationResult? = null,
)



