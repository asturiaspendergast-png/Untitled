package com.example.qaz.companion

import android.os.Build

/**
 * Parameters passed across the narrow JNI boundary when opening an app-managed GGUF file (Roadmap 054).
 */
data class LlamaLoadParams(
    val contextLength: Int = 2048,
    val threads: Int = 2,
    val useMmap: Boolean = true,
)

/**
 * Sampling & stop parameters for streaming native token generation (Roadmap 054, 057).
 */
data class LlamaGenerateParams(
    val maxTokens: Int = 256,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val repeatPenalty: Float = 1.1f,
    val threads: Int = 2,
    val stopSequences: List<String> = emptyList(),
)

data class LlamaGenerateStats(
    val generatedTokens: Int,
    val stoppedByCancel: Boolean,
    val elapsedMs: Long,
)

/**
 * Callback invoked by native C++ JNI for every decoded UTF-8 piece.
 * Returning `false` requests immediate native loop cancellation.
 */
interface LlamaTokenCallback {
    fun onTokenBytes(utf8Bytes: ByteArray): Boolean
}

/**
 * Decoupled backend contract allowing JVM/Robolectric tests to exercise the full
 * [EmbeddedLlamaCppRuntime] lifecycle without requiring host NDK binaries.
 */
interface LlamaEngineBackend {
    val backendName: String

    fun isEngineAvailable(): Boolean
    fun supportedAbis(): List<String>
    fun runtimeInfo(): String
    fun createEngine(): Long
    fun loadModel(engineHandle: Long, canonicalModelPath: String, params: LlamaLoadParams): Result<String>
    fun generateStream(
        engineHandle: Long,
        formattedPrompt: String,
        params: LlamaGenerateParams,
        onToken: LlamaTokenCallback,
    ): Result<LlamaGenerateStats>

    fun cancel(engineHandle: Long): Boolean
    fun unloadModel(engineHandle: Long)
    fun destroyEngine(engineHandle: Long)
}

/**
 * QAZ-owned narrow JNI bridge wrapping `libqazllama.so` (ggml-org/llama.cpp, MIT).
 * Zero UI references. Gracefully reports unavailable when built without NDK/CMake
 * or running on an unsupported ABI (Roadmap 050, 051, 054).
 */
object NativeLlamaBridge {

    val SUPPORTED_NATIVE_ABIS: Set<String> = setOf("arm64-v8a", "x86_64")

    val isNativeLoaded: Boolean = try {
        System.loadLibrary("qazllama")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun nativeCreateEngine(): Long

    external fun nativeLoadModel(
        handle: Long,
        canonicalPath: String,
        contextLength: Int,
        threads: Int,
        useMmap: Boolean,
    ): Boolean

    external fun nativeGenerateStream(
        handle: Long,
        formattedPrompt: String,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        repeatPenalty: Float,
        threads: Int,
        stopSequences: Array<String>,
        callback: LlamaTokenCallback,
    ): Int

    external fun nativeCancel(handle: Long): Boolean

    external fun nativeUnloadModel(handle: Long)

    external fun nativeDestroyEngine(handle: Long)

    external fun nativeGetRuntimeInfo(): String

    external fun nativeSupportedAbis(): String

    fun currentDeviceAbis(): List<String> {
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty().filter { it.isNotBlank() }
        if (abis.isNotEmpty()) return abis
        val arch = System.getProperty("os.arch")?.trim().orEmpty()
        return if (arch.isNotEmpty()) listOf(arch) else emptyList()
    }

    fun hasCompatibleAbi(): Boolean = currentDeviceAbis().any { it in SUPPORTED_NATIVE_ABIS }

    fun supportedAbis(): List<String> = if (isNativeLoaded) {
        runCatching {
            nativeSupportedAbis()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "unsupported" }
        }.getOrDefault(emptyList())
    } else {
        emptyList()
    }

    fun isAvailable(): Boolean {
        if (!isNativeLoaded || !hasCompatibleAbi()) return false
        val abis = runCatching { nativeSupportedAbis() }.getOrDefault("")
        return abis.contains("arm64-v8a") || abis.contains("x86_64")
    }

    fun abiStatusDetail(): String {
        val deviceAbis = currentDeviceAbis().joinToString(", ").ifBlank { "unknown" }
        return when {
            isAvailable() -> {
                val info = runCatching { nativeGetRuntimeInfo() }.getOrDefault("engine=llama.cpp")
                "Embedded libqazllama.so ACTIVE ($info)"
            }
            !hasCompatibleAbi() ->
                "Unsupported ABI ($deviceAbis): embedded llama.cpp supports 64-bit arm64-v8a / x86_64 only."
            else ->
                "Embedded libqazllama.so not packaged in this APK build (device ABI: $deviceAbis). Attach pinned llama.cpp via NDK CMake or select 127.0.0.1 Loopback."
        }
    }
}

/**
 * Production [LlamaEngineBackend] delegating strictly to [NativeLlamaBridge] C++ JNI.
 */
object JniLlamaEngineBackend : LlamaEngineBackend {

    override val backendName: String = "Embedded llama.cpp JNI"

    override fun isEngineAvailable(): Boolean = NativeLlamaBridge.isAvailable()

    override fun supportedAbis(): List<String> = NativeLlamaBridge.supportedAbis()

    override fun runtimeInfo(): String = NativeLlamaBridge.abiStatusDetail()

    override fun createEngine(): Long {
        if (!isEngineAvailable()) return 0L
        return runCatching { NativeLlamaBridge.nativeCreateEngine() }.getOrDefault(0L)
    }

    override fun loadModel(
        engineHandle: Long,
        canonicalModelPath: String,
        params: LlamaLoadParams,
    ): Result<String> = runCatching {
        require(isEngineAvailable()) { NativeLlamaBridge.abiStatusDetail() }
        require(engineHandle > 0L) { "Invalid native engine handle." }
        val ok = NativeLlamaBridge.nativeLoadModel(
            handle = engineHandle,
            canonicalPath = canonicalModelPath,
            contextLength = params.contextLength.coerceIn(512, 8192),
            threads = params.threads.coerceIn(1, 8),
            useMmap = params.useMmap,
        )
        require(ok) { "nativeLoadModel failed for $canonicalModelPath (check GGUF compatibility and RAM budget)." }
        canonicalModelPath.substringAfterLast('/')
    }

    override fun generateStream(
        engineHandle: Long,
        formattedPrompt: String,
        params: LlamaGenerateParams,
        onToken: LlamaTokenCallback,
    ): Result<LlamaGenerateStats> = runCatching {
        require(isEngineAvailable()) { NativeLlamaBridge.abiStatusDetail() }
        require(engineHandle > 0L) { "Native engine handle is not open." }
        val started = System.currentTimeMillis()
        val count = NativeLlamaBridge.nativeGenerateStream(
            handle = engineHandle,
            formattedPrompt = formattedPrompt,
            maxTokens = params.maxTokens.coerceIn(8, 2048),
            temperature = params.temperature.coerceIn(0.0f, 1.5f),
            topP = params.topP.coerceIn(0.1f, 1.0f),
            repeatPenalty = params.repeatPenalty.coerceIn(1.0f, 1.5f),
            threads = params.threads.coerceIn(1, 8),
            stopSequences = params.stopSequences.toTypedArray(),
            callback = onToken,
        )
        require(count >= 0) { "Native generation error code=$count" }
        LlamaGenerateStats(
            generatedTokens = count,
            stoppedByCancel = false,
            elapsedMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
        )
    }

    override fun cancel(engineHandle: Long): Boolean {
        if (!NativeLlamaBridge.isNativeLoaded || engineHandle <= 0L) return false
        return runCatching { NativeLlamaBridge.nativeCancel(engineHandle) }.getOrDefault(false)
    }

    override fun unloadModel(engineHandle: Long) {
        if (!NativeLlamaBridge.isNativeLoaded || engineHandle <= 0L) return
        runCatching { NativeLlamaBridge.nativeUnloadModel(engineHandle) }
    }

    override fun destroyEngine(engineHandle: Long) {
        if (!NativeLlamaBridge.isNativeLoaded || engineHandle <= 0L) return
        runCatching { NativeLlamaBridge.nativeDestroyEngine(engineHandle) }
    }
}
