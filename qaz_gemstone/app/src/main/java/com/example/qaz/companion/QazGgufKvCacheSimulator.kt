package com.example.qaz.companion

import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

enum class QazGgufQuantPreset(
    val code: String,
    val label: String,
    val bitsPerWeight: Double,
    val qualityNote: String,
) {
    Q2_K("Q2_K", "Q2_K (Ultra-Compact)", 2.625, "Smallest RAM footprint; noticeable reasoning loss"),
    Q3_K_M("Q3_K_M", "Q3_K_M (Compact)", 3.4375, "Good fallback for 4 GB phones"),
    Q4_K_M("Q4_K_M", "Q4_K_M (Balanced Default)", 4.85, "Best offline quality-to-RAM ratio on mobile"),
    Q5_K_M("Q5_K_M", "Q5_K_M (High Fidelity)", 5.69, "Higher accuracy; needs 6–8 GB devices"),
    Q6_K("Q6_K", "Q6_K (Near-FP16)", 6.56, "Minimal quantization loss; higher thermal draw"),
    Q8_0("Q8_0", "Q8_0 (8-Bit Reference)", 8.5, "Near-lossless weights; heavy mobile RAM usage"),
    F16("F16", "F16 (Unquantized 16-Bit)", 16.0, "Full half-precision; workstation/high-RAM only");

    companion object {
        fun fromCode(raw: String?): QazGgufQuantPreset =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: Q4_K_M
    }
}

enum class QazKvCachePrecision(
    val code: String,
    val bytesPerElement: Double,
    val label: String,
) {
    FP16("FP16", 2.0, "FP16 KV (2 B/elem)"),
    Q8_0("Q8_0", 1.0, "Q8_0 KV (1 B/elem)"),
    Q4_0("Q4_0", 0.5625, "Q4_0 KV (0.56 B/elem)");

    companion object {
        fun fromCode(raw: String?): QazKvCachePrecision =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: FP16
    }
}

data class QazModelArchitecturePreset(
    val id: String,
    val displayName: String,
    val paramsBillions: Double,
    val nLayers: Int,
    val nKvHeads: Int,
    val headDim: Int,
    val defaultContext: Int,
)

enum class QazMemoryFitVerdict(val badge: String) {
    COMFORTABLE("FIT: COMFORTABLE"),
    TIGHT_REDUCE_CONTEXT("FIT: TIGHT (REDUCE CTX)"),
    OOM_RISK_BLOCKED("OOM RISK (DO NOT LOAD)"),
}

enum class QazThermalEnvelope(val badge: String) {
    COOL("COOL"),
    MODERATE("MODERATE"),
    WARM_THROTTLE_LIKELY("WARM · THROTTLE LIKELY"),
}

data class QazGgufSimulationResult(
    val preset: QazModelArchitecturePreset,
    val quant: QazGgufQuantPreset,
    val kvPrecision: QazKvCachePrecision,
    val contextTokens: Int,
    val availableRamMb: Long,
    val weightsMb: Long,
    val kvCacheMb: Long,
    val runtimeScratchMb: Long,
    val totalPeakRamMb: Long,
    val headroomMb: Long,
    val recommendedMaxContext: Int,
    val fitVerdict: QazMemoryFitVerdict,
    val thermalEnvelope: QazThermalEnvelope,
    val guidance: String,
)

/**
 * Qphase 18: GGUF Quantization & KV-Cache Memory Simulator.
 *
 * Pure deterministic RAM, KV-cache, headroom, and thermal envelope estimator so users can inspect
 * whether a local GGUF model fits safely on their Android device before loading weights.
 */
object QazGgufKvCacheSimulator {

    val PRESETS: List<QazModelArchitecturePreset> = listOf(
        QazModelArchitecturePreset(
            id = "smollm2-360m",
            displayName = "SmolLM2 360M",
            paramsBillions = 0.36,
            nLayers = 32,
            nKvHeads = 5,
            headDim = 64,
            defaultContext = 2048,
        ),
        QazModelArchitecturePreset(
            id = "tinyllama-1.1b",
            displayName = "TinyLlama 1.1B",
            paramsBillions = 1.1,
            nLayers = 22,
            nKvHeads = 4,
            headDim = 64,
            defaultContext = 2048,
        ),
        QazModelArchitecturePreset(
            id = "phi3-mini-3.8b",
            displayName = "Phi-3 Mini 3.8B",
            paramsBillions = 3.8,
            nLayers = 32,
            nKvHeads = 32,
            headDim = 96,
            defaultContext = 4096,
        ),
    )

    fun presetById(raw: String?): QazModelArchitecturePreset {
        val needle = raw?.trim()?.lowercase(Locale.US).orEmpty()
        if (needle.isEmpty()) return PRESETS[1] // TinyLlama 1.1B default
        return PRESETS.firstOrNull {
            it.id.equals(needle, ignoreCase = true) ||
                it.displayName.lowercase(Locale.US).contains(needle)
        } ?: PRESETS[1]
    }

    fun simulate(
        preset: QazModelArchitecturePreset,
        quant: QazGgufQuantPreset = QazGgufQuantPreset.Q4_K_M,
        contextTokens: Int = preset.defaultContext,
        availableRamMb: Long = 3200L,
        kvPrecision: QazKvCachePrecision = QazKvCachePrecision.FP16,
        publishTelemetry: Boolean = false,
    ): QazGgufSimulationResult {
        val safeCtx = contextTokens.coerceIn(256, 32768)
        val safeAvailRamMb = availableRamMb.coerceAtLeast(512L)

        // Weights size in MiB: params * 1e9 * (bits / 8) / (1024^2), plus ~3% GGUF header/metadata overhead
        val rawWeightBytes = preset.paramsBillions * 1_000_000_000.0 * (quant.bitsPerWeight / 8.0) * 1.03
        val weightsMb = ceil(rawWeightBytes / (1024.0 * 1024.0)).toLong().coerceAtLeast(32L)

        // KV Cache in MiB: 2 (K & V) * nLayers * nKvHeads * headDim * ctx * kvBytesPerElem / (1024^2)
        val kvBytesPerToken = 2.0 * preset.nLayers * preset.nKvHeads * preset.headDim * kvPrecision.bytesPerElement
        val kvCacheMb = ceil((kvBytesPerToken * safeCtx) / (1024.0 * 1024.0)).toLong().coerceAtLeast(4L)

        // Compute graph + tokenizer + Android mmap buffer overhead
        val runtimeScratchMb = (140L + (weightsMb * 0.08).toLong()).coerceIn(160L, 640L)

        val totalPeakRamMb = weightsMb + kvCacheMb + runtimeScratchMb
        val headroomMb = safeAvailRamMb - totalPeakRamMb

        // Reserve at least 384 MiB for Android UI/compositor to avoid LMK kills
        val safeBudgetForKvMb = (safeAvailRamMb - 384L - weightsMb - runtimeScratchMb).coerceAtLeast(0L)
        val recommendedMaxContext = if (safeBudgetForKvMb <= 0L || kvBytesPerToken <= 0.0) {
            0
        } else {
            val rawMaxTokens = floor((safeBudgetForKvMb * 1024.0 * 1024.0) / kvBytesPerToken).toInt()
            // Round down to nearest 256-token step, capped at 16384
            ((rawMaxTokens / 256) * 256).coerceIn(256, 16384)
        }

        val fitVerdict = when {
            headroomMb >= 512L -> QazMemoryFitVerdict.COMFORTABLE
            headroomMb >= 128L -> QazMemoryFitVerdict.TIGHT_REDUCE_CONTEXT
            else -> QazMemoryFitVerdict.OOM_RISK_BLOCKED
        }

        val thermalEnvelope = when {
            weightsMb <= 850L && safeCtx <= 2048 -> QazThermalEnvelope.COOL
            weightsMb <= 2200L && safeCtx <= 4096 -> QazThermalEnvelope.MODERATE
            else -> QazThermalEnvelope.WARM_THROTTLE_LIKELY
        }

        val guidance = when (fitVerdict) {
            QazMemoryFitVerdict.COMFORTABLE ->
                "Safe to stage and run locally with ${headroomMb} MB Android headroom."
            QazMemoryFitVerdict.TIGHT_REDUCE_CONTEXT ->
                "Tight fit (${headroomMb} MB left). Recommend lowering context to <= ${recommendedMaxContext.coerceAtLeast(256)} tokens or using Q8_0 KV."
            QazMemoryFitVerdict.OOM_RISK_BLOCKED ->
                "Exceeds safe Android RAM budget by ${-headroomMb} MB. Switch to smaller model/quantization (e.g. SmolLM2/TinyLlama Q4_K_M) before loading."
        }

        val result = QazGgufSimulationResult(
            preset = preset,
            quant = quant,
            kvPrecision = kvPrecision,
            contextTokens = safeCtx,
            availableRamMb = safeAvailRamMb,
            weightsMb = weightsMb,
            kvCacheMb = kvCacheMb,
            runtimeScratchMb = runtimeScratchMb,
            totalPeakRamMb = totalPeakRamMb,
            headroomMb = headroomMb,
            recommendedMaxContext = recommendedMaxContext,
            fitVerdict = fitVerdict,
            thermalEnvelope = thermalEnvelope,
            guidance = guidance,
        )

        if (publishTelemetry) {
            QazSubsystemEventBus.publish(
                domain = QazEventDomain.COMPANION,
                action = "kv_cache_sim",
                summary = "${preset.displayName} ${quant.code} ctx=$safeCtx -> ${totalPeakRamMb}MB/${safeAvailRamMb}MB (${fitVerdict.badge})",
                outcome = if (fitVerdict == QazMemoryFitVerdict.OOM_RISK_BLOCKED) "WARN" else "OK",
            )
        }
        return result
    }

    fun formatCliReport(result: QazGgufSimulationResult): String = buildString {
        appendLine("=== QAZ GGUF QUANTIZATION & KV-CACHE SIMULATOR (Qphase 18) ===")
        appendLine("Model   : ${result.preset.displayName} (${result.preset.paramsBillions}B · ${result.preset.nLayers}L · ${result.preset.nKvHeads} KV heads)")
        appendLine("Profile : Quant=${result.quant.code} (${result.quant.bitsPerWeight} bpw) · KV=${result.kvPrecision.code} · Ctx=${result.contextTokens} tokens")
        appendLine("Memory  : Weights=${result.weightsMb} MB + KV=${result.kvCacheMb} MB + Scratch=${result.runtimeScratchMb} MB = ${result.totalPeakRamMb} MB peak")
        appendLine("Device  : Available=${result.availableRamMb} MB · Headroom=${result.headroomMb} MB · MaxSafeCtx=${result.recommendedMaxContext}")
        appendLine("Verdict : ${result.fitVerdict.badge} · Thermal=${result.thermalEnvelope.badge}")
        appendLine("Advice  : ${result.guidance}")
        append("Usage: qaz-kvsim [smollm2|tinyllama|phi3] [Q2_K|Q3_K_M|Q4_K_M|Q5_K_M|Q6_K|Q8_0|F16] [ctx] [availMb]")
    }
}
