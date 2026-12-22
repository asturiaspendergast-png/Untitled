package com.example.qaz.companion

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import kotlin.math.roundToLong

enum class QazThermalState(val label: String, val blocksHeavyInference: Boolean) {
    NOMINAL("Nominal", false),
    MODERATE("Warm / Moderate", false),
    SEVERE("High Thermal Throttle", true),
    CRITICAL("Critical Overheat", true),
    UNKNOWN("Unknown (JVM/No Sensor)", false),
}

enum class QazModelLoadDecision(val canLoad: Boolean, val label: String) {
    READY(true, "Ready to Load"),
    THROTTLED_REDUCE_CONTEXT(true, "Load with Reduced Context/Threads"),
    BLOCKED_LOW_MEMORY(false, "Blocked: Insufficient Available RAM"),
    BLOCKED_THERMAL_CRITICAL(false, "Blocked: Device Thermal State Too High"),
    BLOCKED_NATIVE_RUNTIME_UNAVAILABLE(false, "Blocked: Native libqazllama.so Not Packaged"),
}

data class QazDeviceResourceSnapshot(
    val availableRamMb: Long,
    val totalRamMb: Long,
    val lowMemoryFlag: Boolean,
    val thermalState: QazThermalState,
    val nativeLlamaAvailable: Boolean,
    val deviceAbis: List<String>,
)

data class QazModelBudgetVerdict(
    val decision: QazModelLoadDecision,
    val estimatedRequiredRamMb: Long,
    val availableRamMb: Long,
    val recommendedContextLength: Int,
    val recommendedThreads: Int,
    val rationale: String,
    val snapshot: QazDeviceResourceSnapshot,
)

/**
 * Wave 3 — AI Model Resource, Memory, ABI & Thermal Budget Guard (AI-03, AI-06).
 *
 * Estimates memory footprint before loading any GGUF model, respects Android MemoryInfo
 * and PowerManager thermal telemetry, and distinguishes missing native runtime from OOM or thermal limits.
 */
object QazAiResourceAndThermalGuard {

    private const val MINIMUM_OS_HEADROOM_MB = 384L

    fun inspectDeviceResources(
        context: Context,
        nativeLlamaAvailable: Boolean = NativeLlamaBridge.isAvailable(),
    ): QazDeviceResourceSnapshot {
        val am = runCatching { context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager }.getOrNull()
        val memInfo = ActivityManager.MemoryInfo()
        var availMb = 2048L
        var totalMb = 4096L
        var lowMem = false
        if (am != null) {
            runCatching {
                am.getMemoryInfo(memInfo)
                if (memInfo.totalMem > 0L) {
                    availMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
                    totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(availMb)
                    lowMem = memInfo.lowMemory
                }
            }
        }

        val thermal = inspectThermalState(context)
        return QazDeviceResourceSnapshot(
            availableRamMb = availMb,
            totalRamMb = totalMb,
            lowMemoryFlag = lowMem,
            thermalState = thermal,
            nativeLlamaAvailable = nativeLlamaAvailable,
            deviceAbis = NativeLlamaBridge.currentDeviceAbis(),
        )
    }

    fun inspectThermalState(context: Context): QazThermalState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return QazThermalState.UNKNOWN
        val pm = runCatching { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }.getOrNull()
            ?: return QazThermalState.UNKNOWN
        val status = runCatching { pm.currentThermalStatus }.getOrDefault(-1)
        return when (status) {
            PowerManager.THERMAL_STATUS_NONE,
            PowerManager.THERMAL_STATUS_LIGHT -> QazThermalState.NOMINAL
            PowerManager.THERMAL_STATUS_MODERATE -> QazThermalState.MODERATE
            PowerManager.THERMAL_STATUS_SEVERE -> QazThermalState.SEVERE
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> QazThermalState.CRITICAL
            else -> QazThermalState.UNKNOWN
        }
    }

    /**
     * Pure deterministic budget evaluator (callable directly in unit tests with custom snapshots).
     */
    fun evaluateModelLoadBudget(
        modelSizeBytes: Long,
        requestedContextLength: Int = 2048,
        requestedThreads: Int = 4,
        snapshot: QazDeviceResourceSnapshot,
        requireEmbeddedNative: Boolean = true,
    ): QazModelBudgetVerdict {
        val safeModelBytes = modelSizeBytes.coerceAtLeast(0L)
        val modelMb = (safeModelBytes.toDouble() / (1024.0 * 1024.0))
        val kvCacheMb = ((requestedContextLength.coerceIn(512, 8192) / 2048.0) * 160.0)
        val estimatedRequiredMb = (modelMb * 1.25 + kvCacheMb + 128.0).roundToLong().coerceAtLeast(128L)
        val safeHeadroomAvailMb = (snapshot.availableRamMb - MINIMUM_OS_HEADROOM_MB).coerceAtLeast(0L)

        if (requireEmbeddedNative && !snapshot.nativeLlamaAvailable) {
            return QazModelBudgetVerdict(
                decision = QazModelLoadDecision.BLOCKED_NATIVE_RUNTIME_UNAVAILABLE,
                estimatedRequiredRamMb = estimatedRequiredMb,
                availableRamMb = snapshot.availableRamMb,
                recommendedContextLength = 0,
                recommendedThreads = 0,
                rationale = NativeLlamaBridge.abiStatusDetail(),
                snapshot = snapshot,
            )
        }

        if (snapshot.thermalState.blocksHeavyInference) {
            return QazModelBudgetVerdict(
                decision = QazModelLoadDecision.BLOCKED_THERMAL_CRITICAL,
                estimatedRequiredRamMb = estimatedRequiredMb,
                availableRamMb = snapshot.availableRamMb,
                recommendedContextLength = 512,
                recommendedThreads = 1,
                rationale = "Device thermal state is ${snapshot.thermalState.label}; deferring local model load to prevent overheating.",
                snapshot = snapshot,
            )
        }

        if (snapshot.lowMemoryFlag || estimatedRequiredMb > safeHeadroomAvailMb) {
            return QazModelBudgetVerdict(
                decision = QazModelLoadDecision.BLOCKED_LOW_MEMORY,
                estimatedRequiredRamMb = estimatedRequiredMb,
                availableRamMb = snapshot.availableRamMb,
                recommendedContextLength = 512,
                recommendedThreads = 2,
                rationale = "Model needs ~${estimatedRequiredMb}MB RAM (incl. KV cache), exceeding safe budget (${safeHeadroomAvailMb}MB after ${MINIMUM_OS_HEADROOM_MB}MB OS headroom).",
                snapshot = snapshot,
            )
        }

        val tightMemory = estimatedRequiredMb > (safeHeadroomAvailMb * 0.78).roundToLong()
        if (snapshot.thermalState == QazThermalState.MODERATE || tightMemory) {
            val cappedCtx = requestedContextLength.coerceAtMost(1024)
            val cappedThreads = requestedThreads.coerceIn(1, 2)
            return QazModelBudgetVerdict(
                decision = QazModelLoadDecision.THROTTLED_REDUCE_CONTEXT,
                estimatedRequiredRamMb = estimatedRequiredMb,
                availableRamMb = snapshot.availableRamMb,
                recommendedContextLength = cappedCtx,
                recommendedThreads = cappedThreads,
                rationale = "Budget tight (${snapshot.thermalState.label}, ${snapshot.availableRamMb}MB free): capping context to $cappedCtx tokens and $cappedThreads threads.",
                snapshot = snapshot,
            )
        }

        return QazModelBudgetVerdict(
            decision = QazModelLoadDecision.READY,
            estimatedRequiredRamMb = estimatedRequiredMb,
            availableRamMb = snapshot.availableRamMb,
            recommendedContextLength = requestedContextLength.coerceIn(512, 8192),
            recommendedThreads = requestedThreads.coerceIn(1, 6),
            rationale = "RAM (${snapshot.availableRamMb}MB free vs ~${estimatedRequiredMb}MB est.) and thermal (${snapshot.thermalState.label}) within safe budget.",
            snapshot = snapshot,
        )
    }
}
