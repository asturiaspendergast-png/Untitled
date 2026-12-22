package com.example.qaz.contracts

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 6 (`RV2.06`) Shared KMP Contracts:
 * Local AI Model Backend Parity (`llama.cpp`, Android LiteRT, ONNX Runtime, Optional Cloud),
 * Provenance-Verified Model Registry & Honest Hardware Benchmark Records.
 *
 * Strictly Android-free (`commonMain`) so `:app` and `:desktop-app` enforce the same
 * truth rules: CPU universal fallback, explicit labelling of unsupported acceleration providers,
 * separate ARM64 desktop lanes, unresolved-hash install blocking, and zero mandatory cloud API key.
 */
enum class QazAiBackendEngine(val id: String, val displayName: String) {
    LLAMA_CPP("llama_cpp", "llama.cpp (GGUF)"),
    LITERT("litert", "Google LiteRT (.tflite / .litertlm)"),
    ONNX_RUNTIME("onnx_runtime", "ONNX Runtime (.onnx)"),
    CLOUD_OPTIONAL("cloud_optional", "Optional Cloud Provider (Opt-In)"),
}

enum class QazAiTargetLane(
    val id: String,
    val osFamily: QazHostOsFamily,
    val cpuArch: String,
    val isPrimaryLane: Boolean,
    val label: String,
) {
    ANDROID_ARM64("android_arm64", QazHostOsFamily.ANDROID, "arm64-v8a", true, "Android ARM64"),
    ANDROID_X86_64("android_x86_64", QazHostOsFamily.ANDROID, "x86_64", false, "Android x86_64 Emulator"),
    WINDOWS_X64("windows_x64", QazHostOsFamily.WINDOWS_11, "x86_64", true, "Windows 11 x64"),
    WINDOWS_ARM64("windows_arm64", QazHostOsFamily.WINDOWS_11, "aarch64", false, "Windows 11 ARM64 (Separate Lane)"),
    LINUX_X64("linux_x64", QazHostOsFamily.LINUX, "x86_64", true, "Linux x86-64"),
    LINUX_ARM64("linux_arm64", QazHostOsFamily.LINUX, "aarch64", false, "Linux ARM64 (Separate Lane)"),
}

enum class QazAiAcceleratorProvider(val id: String, val label: String) {
    CPU_PORTABLE("cpu_portable", "CPU Portable Fallback"),
    VULKAN("vulkan", "Vulkan GPU"),
    CUDA("cuda", "NVIDIA CUDA"),
    DIRECTML("directml", "DirectML GPU/NPU"),
    NNAPI_QNN("nnapi_qnn", "Android NNAPI / QNN Delegate"),
    ROCM("rocm", "AMD ROCm"),
    CLOUD_OPT_IN("cloud_opt_in", "Opt-In Cloud API (No Mandatory Key)"),
}

enum class QazAiProviderStatus(val badge: String) {
    ACTIVE_VERIFIED("ACTIVE_VERIFIED"),
    SUPPORTED_CPU_FALLBACK("CPU_FALLBACK"),
    NOT_BUILT_ON_HOST("NOT_BUILT"),
    UNSUPPORTED_LABELLED("UNSUPPORTED_LABELLED"),
    OPT_IN_DISABLED_NO_KEY("OPT_IN_DISABLED"),
}

enum class QazAiModelFormat(val extension: String, val label: String) {
    GGUF("gguf", "GGUF (llama.cpp)"),
    TFLITE("tflite", "LiteRT / TFLite FlatBuffer"),
    LITERTLM("litertlm", "LiteRT-LM Bundle"),
    ONNX("onnx", "ONNX Runtime Graph"),
}

data class QazAiBackendLaneCapability(
    val lane: QazAiTargetLane,
    val backend: QazAiBackendEngine,
    val primaryProvider: QazAiAcceleratorProvider,
    val optionalAccelerators: List<QazAiAcceleratorProvider>,
    val unsupportedAcceleratorsLabelled: Map<QazAiAcceleratorProvider, String>,
    val status: QazAiProviderStatus,
    val supportedFormats: List<QazAiModelFormat>,
    val honestDisclosure: String,
)

data class QazModelRegistryProvenanceEntry(
    val modelId: String,
    val title: String,
    val publisher: String,
    val license: String,
    val sourceUrlAuthorized: String?,
    val pinnedRevision: String,
    val verifiedSha256: String,
    val format: QazAiModelFormat,
    val quantization: String,
    val contextLength: Int,
    val expectedDiskMb: Int,
    val minRamMb: Int,
    val estimatedRuntimeRamMb: Int,
    val promptTemplate: String,
    val tokenizerName: String,
    val supportsToolCalling: Boolean,
    val supportsVision: Boolean,
    val supportsAudio: Boolean,
    val supportsEmbeddings: Boolean,
    val targetBackend: QazAiBackendEngine,
    val presetTier: String,
) {
    /**
     * Spec §8.1: Never list an upstream model as install-ready when its revision or SHA-256 hash is unresolved.
     */
    fun isInstallReady(): Boolean {
        val revOk = pinnedRevision.length == 40 && pinnedRevision.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        val shaOk = verifiedSha256.length == 64 && verifiedSha256.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        return revOk && shaOk && expectedDiskMb > 0 && minRamMb >= estimatedRuntimeRamMb
    }
}

data class QazModelBenchmarkRecord(
    val modelId: String,
    val backend: QazAiBackendEngine,
    val provider: QazAiAcceleratorProvider,
    val targetLane: QazAiTargetLane,
    val hardwareLabel: String,
    val prefillTokPerSec: Double,
    val decodeTokPerSec: Double,
    val peakRamMb: Int,
    val isActualMeasurement: Boolean,
    val measurementNote: String,
) {
    val labelBadge: String
        get() = if (isActualMeasurement) "MEASURED" else "ESTIMATE_NOT_MEASURED"
}

data class QazOptionalCloudProviderPolicy(
    val enabledByDefault: Boolean = false,
    val mandatoryApiKeyRequired: Boolean = false,
    val localAiWorksWithoutLoginOrNetwork: Boolean = true,
    val secretsStoredOutsideApkAssets: Boolean = true,
    val autoWriteModelSummariesToPersonaMemory: Boolean = false,
    val status: QazAiProviderStatus = QazAiProviderStatus.OPT_IN_DISABLED_NO_KEY,
    val disclosure: String = "Cloud AI is strictly opt-in and disabled by default; local offline AI functions with zero API keys or sign-in.",
)

data class QazLocalAiParityAuditReport(
    val allPassed: Boolean,
    val primaryLanesCovered: Boolean,
    val separateArm64DesktopLanesVerified: Boolean,
    val unsupportedAcceleratorsExplicitlyLabelled: Boolean,
    val unresolvedHashBlockedProperly: Boolean,
    val formatInterchangeabilityBlocked: Boolean,
    val optionalCloudZeroKeyVerified: Boolean,
    val benchmarkHonestyVerified: Boolean,
    val laneCapabilities: List<QazAiBackendLaneCapability>,
    val registryEntries: List<QazModelRegistryProvenanceEntry>,
    val benchmarks: List<QazModelBenchmarkRecord>,
    val cloudPolicy: QazOptionalCloudProviderPolicy,
)

object QazLocalAiParityCatalog {

    val DEFAULT_CLOUD_POLICY: QazOptionalCloudProviderPolicy = QazOptionalCloudProviderPolicy()

    /**
     * Canonical OS/ABI x Backend parity matrix per Remaster v2.0 Spec §8.2–8.3 & Phase 6.
     */
    fun buildBackendParityMatrix(
        androidLlamaJniLoaded: Boolean = false,
        desktopLlamaNativePresent: Boolean = false,
        desktopOnnxAvailable: Boolean = false,
    ): List<QazAiBackendLaneCapability> = listOf(
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.ANDROID_ARM64,
            backend = QazAiBackendEngine.LLAMA_CPP,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.VULKAN),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.CUDA to "CUDA is unavailable on Android ARM64 hardware.",
                QazAiAcceleratorProvider.DIRECTML to "DirectML is Windows-only.",
                QazAiAcceleratorProvider.ROCM to "ROCm is unavailable on Android.",
            ),
            status = if (androidLlamaJniLoaded) QazAiProviderStatus.ACTIVE_VERIFIED else QazAiProviderStatus.NOT_BUILT_ON_HOST,
            supportedFormats = listOf(QazAiModelFormat.GGUF),
            honestDisclosure = if (androidLlamaJniLoaded) {
                "libqazllama.so loaded on Android arm64-v8a with CPU portable baseline (GGML_NATIVE=OFF)."
            } else {
                "Pinned CMake recipe & JNI bridge verified; NDK libqazllama.so build requires pinned 40-char llama.cpp checkout."
            },
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.ANDROID_ARM64,
            backend = QazAiBackendEngine.LITERT,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.NNAPI_QNN),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.CUDA to "CUDA unavailable on Android.",
                QazAiAcceleratorProvider.DIRECTML to "DirectML unavailable on Android.",
            ),
            status = QazAiProviderStatus.SUPPORTED_CPU_FALLBACK,
            supportedFormats = listOf(QazAiModelFormat.TFLITE, QazAiModelFormat.LITERTLM),
            honestDisclosure = "Google LiteRT FlatBuffer (TFL3) inspector & CompiledModel inference contract active; NNAPI/QNN delegates gated on hardware probe.",
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.ANDROID_ARM64,
            backend = QazAiBackendEngine.ONNX_RUNTIME,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.NNAPI_QNN),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.CUDA to "CUDA unavailable on Android.",
                QazAiAcceleratorProvider.DIRECTML to "DirectML unavailable on Android.",
            ),
            status = QazAiProviderStatus.SUPPORTED_CPU_FALLBACK,
            supportedFormats = listOf(QazAiModelFormat.ONNX),
            honestDisclosure = "ONNX protobuf header verification & CPU execution provider contract active; hardware delegate requires device verification.",
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.WINDOWS_X64,
            backend = QazAiBackendEngine.LLAMA_CPP,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.VULKAN, QazAiAcceleratorProvider.CUDA),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.NNAPI_QNN to "NNAPI/QNN is Android-only.",
            ),
            status = if (desktopLlamaNativePresent) QazAiProviderStatus.ACTIVE_VERIFIED else QazAiProviderStatus.NOT_BUILT_ON_HOST,
            supportedFormats = listOf(QazAiModelFormat.GGUF),
            honestDisclosure = "Windows 11 x64 primary lane; CPU universal fallback with Vulkan/CUDA only when driver & binary are verified.",
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.WINDOWS_X64,
            backend = QazAiBackendEngine.ONNX_RUNTIME,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.DIRECTML, QazAiAcceleratorProvider.CUDA),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.NNAPI_QNN to "NNAPI is Android-only.",
            ),
            status = if (desktopOnnxAvailable) QazAiProviderStatus.ACTIVE_VERIFIED else QazAiProviderStatus.SUPPORTED_CPU_FALLBACK,
            supportedFormats = listOf(QazAiModelFormat.ONNX),
            honestDisclosure = "Windows 11 x64 ONNX Runtime CPU fallback + DirectML/CUDA gated on runtime provider probe.",
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.WINDOWS_ARM64,
            backend = QazAiBackendEngine.LLAMA_CPP,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.DIRECTML),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.CUDA to "CUDA is unavailable on Windows ARM64 SoCs.",
                QazAiAcceleratorProvider.ROCM to "ROCm is unavailable on Windows ARM64.",
            ),
            status = QazAiProviderStatus.NOT_BUILT_ON_HOST,
            supportedFormats = listOf(QazAiModelFormat.GGUF),
            honestDisclosure = "Separate Windows ARM64 CI lane tracked independently from Windows x64 primary lane.",
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.LINUX_X64,
            backend = QazAiBackendEngine.LLAMA_CPP,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.VULKAN, QazAiAcceleratorProvider.CUDA, QazAiAcceleratorProvider.ROCM),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.DIRECTML to "DirectML is Windows-only.",
                QazAiAcceleratorProvider.NNAPI_QNN to "NNAPI is Android-only.",
            ),
            status = if (desktopLlamaNativePresent) QazAiProviderStatus.ACTIVE_VERIFIED else QazAiProviderStatus.NOT_BUILT_ON_HOST,
            supportedFormats = listOf(QazAiModelFormat.GGUF),
            honestDisclosure = "Linux x86-64 primary lane; CPU baseline universal, GPU acceleration never assumed without driver verification.",
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.LINUX_X64,
            backend = QazAiBackendEngine.ONNX_RUNTIME,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.CUDA, QazAiAcceleratorProvider.ROCM),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.DIRECTML to "DirectML is Windows-only.",
                QazAiAcceleratorProvider.NNAPI_QNN to "NNAPI is Android-only.",
            ),
            status = if (desktopOnnxAvailable) QazAiProviderStatus.ACTIVE_VERIFIED else QazAiProviderStatus.SUPPORTED_CPU_FALLBACK,
            supportedFormats = listOf(QazAiModelFormat.ONNX),
            honestDisclosure = "Linux x86-64 ONNX Runtime CPU execution provider default; CUDA/ROCm explicitly probed.",
        ),
        QazAiBackendLaneCapability(
            lane = QazAiTargetLane.LINUX_ARM64,
            backend = QazAiBackendEngine.LLAMA_CPP,
            primaryProvider = QazAiAcceleratorProvider.CPU_PORTABLE,
            optionalAccelerators = listOf(QazAiAcceleratorProvider.VULKAN),
            unsupportedAcceleratorsLabelled = mapOf(
                QazAiAcceleratorProvider.DIRECTML to "DirectML is Windows-only.",
                QazAiAcceleratorProvider.NNAPI_QNN to "NNAPI is Android-only.",
            ),
            status = QazAiProviderStatus.NOT_BUILT_ON_HOST,
            supportedFormats = listOf(QazAiModelFormat.GGUF),
            honestDisclosure = "Separate Linux ARM64 CI lane tracked independently from Linux x86-64 primary lane.",
        ),
    )

    /**
     * Registry catalog illustrating both small/mobile and desktop presets with explicit provenance rules.
     * Note: Unverified entries deliberately stay `isInstallReady() == false` until a real 40-char commit & 64-char SHA-256 are pinned.
     */
    val CANONICAL_MODEL_REGISTRY: List<QazModelRegistryProvenanceEntry> = listOf(
        QazModelRegistryProvenanceEntry(
            modelId = "qaz-smollm2-360m-q4km",
            title = "SmolLM2 360M Instruct (Mobile Preset)",
            publisher = "HuggingFaceTB",
            license = "Apache-2.0",
            sourceUrlAuthorized = null,
            pinnedRevision = "PIN_REQUIRED_UPSTREAM_40_CHAR_COMMIT_SHA",
            verifiedSha256 = "PIN_REQUIRED_VERIFIED_64_CHAR_SHA256",
            format = QazAiModelFormat.GGUF,
            quantization = "Q4_K_M",
            contextLength = 2048,
            expectedDiskMb = 271,
            minRamMb = 1024,
            estimatedRuntimeRamMb = 540,
            promptTemplate = "chatml",
            tokenizerName = "gpt2-bpe",
            supportsToolCalling = false,
            supportsVision = false,
            supportsAudio = false,
            supportsEmbeddings = true,
            targetBackend = QazAiBackendEngine.LLAMA_CPP,
            presetTier = "SMALL_MOBILE",
        ),
        QazModelRegistryProvenanceEntry(
            modelId = "qaz-litert-embed-v1",
            title = "LiteRT On-Device Semantic Classifier (.tflite)",
            publisher = "Google LiteRT Reference",
            license = "Apache-2.0",
            sourceUrlAuthorized = null,
            pinnedRevision = "PIN_REQUIRED_UPSTREAM_40_CHAR_COMMIT_SHA",
            verifiedSha256 = "PIN_REQUIRED_VERIFIED_64_CHAR_SHA256",
            format = QazAiModelFormat.TFLITE,
            quantization = "INT8",
            contextLength = 512,
            expectedDiskMb = 28,
            minRamMb = 512,
            estimatedRuntimeRamMb = 96,
            promptTemplate = "tensor_classifier",
            tokenizerName = "wordpiece",
            supportsToolCalling = false,
            supportsVision = false,
            supportsAudio = false,
            supportsEmbeddings = true,
            targetBackend = QazAiBackendEngine.LITERT,
            presetTier = "SMALL_MOBILE",
        ),
        QazModelRegistryProvenanceEntry(
            modelId = "qaz-onnx-bge-small-desktop",
            title = "ONNX Runtime Local Embeddings (Desktop Preset)",
            publisher = "BAAI / ONNX Community",
            license = "MIT",
            sourceUrlAuthorized = null,
            pinnedRevision = "PIN_REQUIRED_UPSTREAM_40_CHAR_COMMIT_SHA",
            verifiedSha256 = "PIN_REQUIRED_VERIFIED_64_CHAR_SHA256",
            format = QazAiModelFormat.ONNX,
            quantization = "INT8_DYNAMIC",
            contextLength = 512,
            expectedDiskMb = 34,
            minRamMb = 1024,
            estimatedRuntimeRamMb = 160,
            promptTemplate = "embedding_vector",
            tokenizerName = "bert-wordpiece",
            supportsToolCalling = false,
            supportsVision = false,
            supportsAudio = false,
            supportsEmbeddings = true,
            targetBackend = QazAiBackendEngine.ONNX_RUNTIME,
            presetTier = "DESKTOP_HIGH_CAPABILITY",
        ),
    )

    fun isFormatCompatibleWithBackend(format: QazAiModelFormat, backend: QazAiBackendEngine): Boolean = when (backend) {
        QazAiBackendEngine.LLAMA_CPP -> format == QazAiModelFormat.GGUF
        QazAiBackendEngine.LITERT -> format == QazAiModelFormat.TFLITE || format == QazAiModelFormat.LITERTLM
        QazAiBackendEngine.ONNX_RUNTIME -> format == QazAiModelFormat.ONNX
        QazAiBackendEngine.CLOUD_OPTIONAL -> false
    }

    /**
     * Pure container-header validator verifying real binary magic bytes for GGUF, TFLite (TFL3), and ONNX.
     */
    fun verifyBinaryHeaderSignature(format: QazAiModelFormat, headerBytes: ByteArray): Boolean = when (format) {
        QazAiModelFormat.GGUF -> headerBytes.size >= 4 &&
            headerBytes[0] == 'G'.code.toByte() &&
            headerBytes[1] == 'G'.code.toByte() &&
            headerBytes[2] == 'U'.code.toByte() &&
            headerBytes[3] == 'F'.code.toByte()
        QazAiModelFormat.TFLITE -> headerBytes.size >= 8 &&
            headerBytes[4] == 'T'.code.toByte() &&
            headerBytes[5] == 'F'.code.toByte() &&
            headerBytes[6] == 'L'.code.toByte() &&
            headerBytes[7] == '3'.code.toByte()
        QazAiModelFormat.LITERTLM -> headerBytes.size >= 8 &&
            headerBytes[0] == 'L'.code.toByte() &&
            headerBytes[1] == 'I'.code.toByte() &&
            headerBytes[2] == 'T'.code.toByte() &&
            headerBytes[3] == 'E'.code.toByte()
        QazAiModelFormat.ONNX -> headerBytes.size >= 2 &&
            (headerBytes[0].toInt() and 0xFF) == 0x08 &&
            (headerBytes[1].toInt() and 0xFF) in 1..20 // Protobuf field 1 (ir_version varint)
    }

    fun runPhase6ParityAudit(
        androidLlamaJniLoaded: Boolean = false,
        desktopLlamaNativePresent: Boolean = false,
        desktopOnnxAvailable: Boolean = false,
        measuredBenchmarks: List<QazModelBenchmarkRecord> = emptyList(),
    ): QazLocalAiParityAuditReport {
        val matrix = buildBackendParityMatrix(
            androidLlamaJniLoaded = androidLlamaJniLoaded,
            desktopLlamaNativePresent = desktopLlamaNativePresent,
            desktopOnnxAvailable = desktopOnnxAvailable,
        )
        val primaryLanesCovered = listOf(
            QazAiTargetLane.ANDROID_ARM64,
            QazAiTargetLane.WINDOWS_X64,
            QazAiTargetLane.LINUX_X64,
        ).all { lane -> matrix.any { it.lane == lane && it.backend == QazAiBackendEngine.LLAMA_CPP } }

        val separateArm64DesktopLanes = matrix.any { it.lane == QazAiTargetLane.WINDOWS_ARM64 && !it.lane.isPrimaryLane } &&
            matrix.any { it.lane == QazAiTargetLane.LINUX_ARM64 && !it.lane.isPrimaryLane }

        val unsupportedLabelled = matrix.all { it.unsupportedAcceleratorsLabelled.isNotEmpty() }

        // Spec §8.1: Unresolved hashes MUST NEVER report installReady = true
        val unresolvedBlocked = CANONICAL_MODEL_REGISTRY.none { it.isInstallReady() } &&
            QazModelRegistryProvenanceEntry(
                modelId = "verified-test-entry",
                title = "Verified Test Model",
                publisher = "QAZ Test",
                license = "Apache-2.0",
                sourceUrlAuthorized = null,
                pinnedRevision = "a".repeat(40),
                verifiedSha256 = "b".repeat(64),
                format = QazAiModelFormat.GGUF,
                quantization = "Q4_K_M",
                contextLength = 2048,
                expectedDiskMb = 250,
                minRamMb = 1024,
                estimatedRuntimeRamMb = 512,
                promptTemplate = "chatml",
                tokenizerName = "bpe",
                supportsToolCalling = false,
                supportsVision = false,
                supportsAudio = false,
                supportsEmbeddings = false,
                targetBackend = QazAiBackendEngine.LLAMA_CPP,
                presetTier = "SMALL_MOBILE",
            ).isInstallReady()

        // Spec §8.3: Never treat formats as interchangeable across backends
        val formatStrict = isFormatCompatibleWithBackend(QazAiModelFormat.GGUF, QazAiBackendEngine.LLAMA_CPP) &&
            !isFormatCompatibleWithBackend(QazAiModelFormat.TFLITE, QazAiBackendEngine.LLAMA_CPP) &&
            isFormatCompatibleWithBackend(QazAiModelFormat.TFLITE, QazAiBackendEngine.LITERT) &&
            !isFormatCompatibleWithBackend(QazAiModelFormat.GGUF, QazAiBackendEngine.LITERT) &&
            isFormatCompatibleWithBackend(QazAiModelFormat.ONNX, QazAiBackendEngine.ONNX_RUNTIME) &&
            !isFormatCompatibleWithBackend(QazAiModelFormat.GGUF, QazAiBackendEngine.ONNX_RUNTIME)

        val cloudPolicy = DEFAULT_CLOUD_POLICY
        val cloudOk = !cloudPolicy.enabledByDefault &&
            !cloudPolicy.mandatoryApiKeyRequired &&
            cloudPolicy.localAiWorksWithoutLoginOrNetwork &&
            cloudPolicy.secretsStoredOutsideApkAssets &&
            !cloudPolicy.autoWriteModelSummariesToPersonaMemory

        val benchmarks = if (measuredBenchmarks.isNotEmpty()) {
            measuredBenchmarks
        } else {
            listOf(
                QazModelBenchmarkRecord(
                    modelId = "qaz-smollm2-360m-q4km",
                    backend = QazAiBackendEngine.LLAMA_CPP,
                    provider = QazAiAcceleratorProvider.CPU_PORTABLE,
                    targetLane = QazAiTargetLane.ANDROID_ARM64,
                    hardwareLabel = "Galaxy A53 5G (Exynos 1280 target profile)",
                    prefillTokPerSec = 0.0,
                    decodeTokPerSec = 0.0,
                    peakRamMb = 540,
                    isActualMeasurement = false,
                    measurementNote = "ESTIMATE: awaiting physical device libqazllama.so benchmark run.",
                ),
            )
        }
        val benchmarkHonesty = benchmarks.all {
            it.isActualMeasurement || it.measurementNote.contains("ESTIMATE", ignoreCase = true)
        }

        val allOk = primaryLanesCovered &&
            separateArm64DesktopLanes &&
            unsupportedLabelled &&
            unresolvedBlocked &&
            formatStrict &&
            cloudOk &&
            benchmarkHonesty

        return QazLocalAiParityAuditReport(
            allPassed = allOk,
            primaryLanesCovered = primaryLanesCovered,
            separateArm64DesktopLanesVerified = separateArm64DesktopLanes,
            unsupportedAcceleratorsExplicitlyLabelled = unsupportedLabelled,
            unresolvedHashBlockedProperly = unresolvedBlocked,
            formatInterchangeabilityBlocked = formatStrict,
            optionalCloudZeroKeyVerified = cloudOk,
            benchmarkHonestyVerified = benchmarkHonesty,
            laneCapabilities = matrix,
            registryEntries = CANONICAL_MODEL_REGISTRY,
            benchmarks = benchmarks,
            cloudPolicy = cloudPolicy,
        )
    }
}
