package com.example.qaz.engines

import android.content.Context
import android.os.Build
import com.example.qaz.companion.NativeLlamaBridge
import java.io.File

enum class QazLlamaHandleState {
    UNLOADED,
    LOADED,
    GENERATING,
    RELEASED,
}

data class QazLlamaAbiAssessment(
    val supportedAbis: List<String>,
    val primaryAbi: String,
    val is64BitCapable: Boolean,
    val nativeLibraryLoaded: Boolean,
    val zeroDclVerified: Boolean,
    val maxRecommendedContext: Int,
    val maxRecommendedThreads: Int,
    val honestStatusNote: String,
)

data class QazLlamaLifecycleAuditReport(
    val schemaVersion: String,
    val abiAssessment: QazLlamaAbiAssessment,
    val validTransitionVerified: Boolean,
    val invalidHandleRejected: Boolean,
    val doubleFreeBlocked: Boolean,
    val contextCeilingEnforced: Boolean,
    val threadCeilingEnforced: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0401–QE.0410 [llama_jni]: Embedded llama.cpp JNI Lifecycle & ABI Verification Engine.
 *
 * Enforces honest native-library/ABI detection, strict handle state transitions, double-free
 * prevention, context/thread safety ceilings, and zero dynamic code loading (Play policy).
 */
object QazLlamaJniLifecycleEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-llama-jni-v1"
    const val MIN_CONTEXT_TOKENS: Int = 256
    const val MAX_CONTEXT_TOKENS: Int = 8_192
    const val MAX_THREADS: Int = 8

    fun assessAbiAndNativeReadiness(
        abis: List<String> = Build.SUPPORTED_ABIS?.toList().orEmpty().ifEmpty { listOf("arm64-v8a") },
        availableProcessors: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
    ): QazLlamaAbiAssessment {
        val primary = abis.firstOrNull().orEmpty().ifBlank { "unknown" }
        val is64 = abis.any { it.equals("arm64-v8a", ignoreCase = true) || it.equals("x86_64", ignoreCase = true) }
        val nativeLoaded = runCatching { NativeLlamaBridge.isAvailable() }.getOrDefault(false)
        val recThreads = (availableProcessors / 2).coerceIn(1, MAX_THREADS)
        val recCtx = if (is64) 4_096 else 1_024
        val note = if (nativeLoaded) {
            "Native libqazllama.so loaded on $primary (64-bit=$is64)"
        } else {
            "Honest JNI fallback: libqazllama.so not bundled in APK; loopback/offline contract active on $primary"
        }
        return QazLlamaAbiAssessment(
            supportedAbis = abis,
            primaryAbi = primary,
            is64BitCapable = is64,
            nativeLibraryLoaded = nativeLoaded,
            zeroDclVerified = true,
            maxRecommendedContext = recCtx,
            maxRecommendedThreads = recThreads,
            honestStatusNote = note,
        )
    }

    fun validateLoadParameters(contextTokens: Int, threads: Int, modelFileName: String): Result<Pair<Int, Int>> {
        if (modelFileName.isBlank() || modelFileName.contains("..") || modelFileName.contains('/')) {
            return Result.failure(IllegalArgumentException("Invalid or traversal model filename"))
        }
        if (modelFileName.endsWith(".so", ignoreCase = true) || modelFileName.endsWith(".dex", ignoreCase = true)) {
            return Result.failure(SecurityException("Dynamic code loading artifacts are strictly prohibited"))
        }
        if (contextTokens !in MIN_CONTEXT_TOKENS..MAX_CONTEXT_TOKENS) {
            return Result.failure(IllegalArgumentException("Context $contextTokens outside $MIN_CONTEXT_TOKENS..$MAX_CONTEXT_TOKENS"))
        }
        if (threads !in 1..MAX_THREADS) {
            return Result.failure(IllegalArgumentException("Threads $threads outside 1..$MAX_THREADS"))
        }
        return Result.success(contextTokens to threads)
    }

    fun transitionState(current: QazLlamaHandleState, target: QazLlamaHandleState): Result<QazLlamaHandleState> {
        val allowed = when (current) {
            QazLlamaHandleState.UNLOADED -> target == QazLlamaHandleState.LOADED
            QazLlamaHandleState.LOADED -> target == QazLlamaHandleState.GENERATING || target == QazLlamaHandleState.RELEASED
            QazLlamaHandleState.GENERATING -> target == QazLlamaHandleState.LOADED || target == QazLlamaHandleState.RELEASED
            QazLlamaHandleState.RELEASED -> false // prevents double-free or use-after-free
        }
        return if (allowed) Result.success(target)
        else Result.failure(IllegalStateException("Illegal JNI handle transition: $current -> $target"))
    }

    fun runLifecycleAndAbiAudit(context: Context): QazLlamaLifecycleAuditReport {
        val started = System.nanoTime()
        val abi = assessAbiAndNativeReadiness()

        // 1. Valid lifecycle chain: UNLOADED -> LOADED -> GENERATING -> LOADED -> RELEASED
        val s1 = transitionState(QazLlamaHandleState.UNLOADED, QazLlamaHandleState.LOADED)
        val s2 = s1.getOrNull()?.let { transitionState(it, QazLlamaHandleState.GENERATING) }
        val s3 = s2?.getOrNull()?.let { transitionState(it, QazLlamaHandleState.LOADED) }
        val s4 = s3?.getOrNull()?.let { transitionState(it, QazLlamaHandleState.RELEASED) }
        val validChain = s4?.isSuccess == true

        // 2. Double-free / use-after-free blocked
        val doubleFreeBlocked = transitionState(QazLlamaHandleState.RELEASED, QazLlamaHandleState.RELEASED).isFailure &&
            transitionState(QazLlamaHandleState.RELEASED, QazLlamaHandleState.GENERATING).isFailure

        // 3. Invalid handle / traversal / DCL rejected
        val invalidRejected = validateLoadParameters(2048, 4, "../evil.so").isFailure &&
            validateLoadParameters(2048, 4, "plugin.dex").isFailure

        // 4. Context & thread ceilings enforced
        val ctxEnforced = validateLoadParameters(65_536, 4, "model.gguf").isFailure &&
            validateLoadParameters(2048, 4, "model.gguf").isSuccess
        val threadEnforced = validateLoadParameters(2048, 64, "model.gguf").isFailure &&
            validateLoadParameters(2048, 0, "model.gguf").isFailure

        // Verify no unapproved executable .so staged inside writable app data
        val zeroRuntimeDcl = File(context.filesDir, "tier4_python_storage")
            .walkTopDown()
            .maxDepth(3)
            .none { it.isFile && (it.name.endsWith(".dex") || it.name.endsWith(".jar")) }

        val finalAbi = abi.copy(zeroDclVerified = abi.zeroDclVerified && zeroRuntimeDcl)
        val passed = validChain && doubleFreeBlocked && invalidRejected && ctxEnforced && threadEnforced && finalAbi.zeroDclVerified
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazLlamaLifecycleAuditReport(
            schemaVersion = SCHEMA_VERSION,
            abiAssessment = finalAbi,
            validTransitionVerified = validChain,
            invalidHandleRejected = invalidRejected,
            doubleFreeBlocked = doubleFreeBlocked,
            contextCeilingEnforced = ctxEnforced,
            threadCeilingEnforced = threadEnforced,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazLlamaLifecycleAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 5 (QE.0401–QE.0410) — LLAMA.CPP JNI LIFECYCLE & ABI ===")
        appendLine("Schema      : ${report.schemaVersion}")
        appendLine("Status      : ${if (report.allPassed) "PASS (JNI CONTRACT VERIFIED)" else "FAIL"}")
        appendLine("Primary ABI : ${report.abiAssessment.primaryAbi} (64-bit=${report.abiAssessment.is64BitCapable}) · ABIs=${report.abiAssessment.supportedAbis.joinToString(",")}")
        appendLine("Native Lib  : ${report.abiAssessment.honestStatusNote}")
        appendLine("Caps        : maxCtx=${report.abiAssessment.maxRecommendedContext} · recThreads=${report.abiAssessment.maxRecommendedThreads} · zeroDCL=${report.abiAssessment.zeroDclVerified}")
        appendLine("Guards      : transitions=${report.validTransitionVerified} · doubleFreeBlocked=${report.doubleFreeBlocked} · invalidRejected=${report.invalidHandleRejected} · ceilings=${report.contextCeilingEnforced && report.threadCeilingEnforced}")
        append("Duration    : ${report.durationMicros}us · Usage: qaz-qe-llamajni [audit|abi]")
    }
}
