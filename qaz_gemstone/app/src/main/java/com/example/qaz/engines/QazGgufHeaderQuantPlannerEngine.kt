package com.example.qaz.engines

import java.nio.ByteBuffer
import java.nio.ByteOrder

data class QazGgufHeaderInspection(
    val valid: Boolean,
    val magic: String,
    val formatVersion: Int,
    val tensorCount: Long,
    val kvMetadataCount: Long,
    val headerSha256: String,
    val errorReason: String? = null,
)

enum class QazQuantFitVerdict(val label: String) {
    COMFORTABLE("Comfortable Fit"),
    TIGHT("Tight RAM Fit"),
    EXCEEDS_BUDGET("Exceeds RAM Budget"),
}

data class QazQuantizationPlan(
    val quantization: String,
    val paramsBillions: Double,
    val contextTokens: Int,
    val estimatedModelMb: Long,
    val estimatedKvCacheMb: Long,
    val totalEstimatedMb: Long,
    val availableRamMb: Long,
    val verdict: QazQuantFitVerdict,
)

data class QazGgufPlannerAuditReport(
    val schemaVersion: String,
    val validHeaderParsed: Boolean,
    val badMagicRejected: Boolean,
    val truncatedHeaderRejected: Boolean,
    val driftRescanDetected: Boolean,
    val samplePlan: QazQuantizationPlan,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0431–QE.0440 [gguf_inspect]: GGUF Header Parsing, Drift Rescan & Quantization Planner Engine.
 *
 * Parses real little-endian GGUF v2/v3 headers (`GGUF` magic + version + tensor/KV counts),
 * detects file drift via header SHA-256, and estimates quantization + KV-cache RAM fit honestly.
 */
object QazGgufHeaderQuantPlannerEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-gguf-planner-v1"
    const val MIN_GGUF_HEADER_BYTES: Int = 24

    fun buildSyntheticGgufHeader(
        version: Int = 3,
        tensorCount: Long = 291L,
        kvCount: Long = 34L,
    ): ByteArray {
        val buf = ByteBuffer.allocate(MIN_GGUF_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        buf.put('G'.code.toByte())
        buf.put('G'.code.toByte())
        buf.put('U'.code.toByte())
        buf.put('F'.code.toByte())
        buf.putInt(version)
        buf.putLong(tensorCount)
        buf.putLong(kvCount)
        return buf.array()
    }

    fun inspectHeaderBytes(bytes: ByteArray): QazGgufHeaderInspection {
        val digest = QazModelFoundryPinEngine.sha256Hex(bytes)
        if (bytes.size < MIN_GGUF_HEADER_BYTES) {
            return QazGgufHeaderInspection(
                valid = false,
                magic = "",
                formatVersion = 0,
                tensorCount = 0L,
                kvMetadataCount = 0L,
                headerSha256 = digest,
                errorReason = "Truncated GGUF header (${bytes.size} < $MIN_GGUF_HEADER_BYTES bytes)",
            )
        }
        val magic = String(bytes, 0, 4, Charsets.US_ASCII)
        if (magic != "GGUF") {
            return QazGgufHeaderInspection(
                valid = false,
                magic = magic,
                formatVersion = 0,
                tensorCount = 0L,
                kvMetadataCount = 0L,
                headerSha256 = digest,
                errorReason = "Invalid GGUF magic '$magic'",
            )
        }
        val buf = ByteBuffer.wrap(bytes, 4, 20).order(ByteOrder.LITTLE_ENDIAN)
        val version = buf.int
        val tensors = buf.long
        val kvCount = buf.long
        if (version !in 1..3 || tensors < 0L || kvCount < 0L) {
            return QazGgufHeaderInspection(
                valid = false,
                magic = magic,
                formatVersion = version,
                tensorCount = tensors,
                kvMetadataCount = kvCount,
                headerSha256 = digest,
                errorReason = "Unsupported GGUF version=$version or negative counts",
            )
        }
        return QazGgufHeaderInspection(
            valid = true,
            magic = magic,
            formatVersion = version,
            tensorCount = tensors,
            kvMetadataCount = kvCount,
            headerSha256 = digest,
        )
    }

    fun planQuantizationFit(
        quantization: String,
        paramsBillions: Double,
        contextTokens: Int,
        availableRamMb: Long,
    ): QazQuantizationPlan {
        val bitsPerWeight = when (quantization.uppercase()) {
            "Q2_K" -> 2.6
            "Q3_K_M" -> 3.4
            "Q4_K_M", "Q4_0" -> 4.8
            "Q5_K_M" -> 5.7
            "Q6_K" -> 6.6
            "Q8_0" -> 8.5
            "F16" -> 16.0
            else -> 5.0
        }
        val modelMb = ((paramsBillions * 1_000_000_000.0 * (bitsPerWeight / 8.0)) / (1024.0 * 1024.0)).toLong().coerceAtLeast(32L)
        val kvMb = ((contextTokens / 1024.0) * (paramsBillions * 38.0).coerceAtLeast(18.0)).toLong().coerceAtLeast(16L)
        val totalMb = modelMb + kvMb + 128L // runtime overhead
        val safeBudget = availableRamMb.coerceAtLeast(256L)
        val verdict = when {
            totalMb <= (safeBudget * 0.65).toLong() -> QazQuantFitVerdict.COMFORTABLE
            totalMb <= (safeBudget * 0.88).toLong() -> QazQuantFitVerdict.TIGHT
            else -> QazQuantFitVerdict.EXCEEDS_BUDGET
        }
        return QazQuantizationPlan(
            quantization = quantization.uppercase(),
            paramsBillions = paramsBillions,
            contextTokens = contextTokens,
            estimatedModelMb = modelMb,
            estimatedKvCacheMb = kvMb,
            totalEstimatedMb = totalMb,
            availableRamMb = safeBudget,
            verdict = verdict,
        )
    }

    fun runGgufInspectorAudit(): QazGgufPlannerAuditReport {
        val started = System.nanoTime()
        val goodBytes = buildSyntheticGgufHeader(version = 3, tensorCount = 291L, kvCount = 34L)
        val goodRes = inspectHeaderBytes(goodBytes)
        val validParsed = goodRes.valid && goodRes.formatVersion == 3 && goodRes.tensorCount == 291L && goodRes.kvMetadataCount == 34L

        val badMagic = inspectHeaderBytes("NOTGGUF_PADDING_1234567890".toByteArray())
        val truncated = inspectHeaderBytes("GGUF\u0003".toByteArray())

        val driftedBytes = buildSyntheticGgufHeader(version = 3, tensorCount = 292L, kvCount = 34L)
        val driftRes = inspectHeaderBytes(driftedBytes)
        val driftDetected = driftRes.valid && driftRes.headerSha256 != goodRes.headerSha256

        val plan = planQuantizationFit("Q4_K_M", paramsBillions = 1.1, contextTokens = 4096, availableRamMb = 4096L)
        val passed = validParsed && !badMagic.valid && !truncated.valid && driftDetected && plan.verdict == QazQuantFitVerdict.COMFORTABLE
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazGgufPlannerAuditReport(
            schemaVersion = SCHEMA_VERSION,
            validHeaderParsed = validParsed,
            badMagicRejected = !badMagic.valid,
            truncatedHeaderRejected = !truncated.valid,
            driftRescanDetected = driftDetected,
            samplePlan = plan,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazGgufPlannerAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 5 (QE.0431–QE.0440) — GGUF INSPECTOR & QUANT PLANNER ===")
        appendLine("Schema      : ${report.schemaVersion}")
        appendLine("Status      : ${if (report.allPassed) "PASS (GGUF PARSER & PLANNER VERIFIED)" else "FAIL"}")
        appendLine("Header Gate : parsed=${report.validHeaderParsed} · badMagicBlocked=${report.badMagicRejected} · truncatedBlocked=${report.truncatedHeaderRejected} · driftDetected=${report.driftRescanDetected}")
        val p = report.samplePlan
        appendLine("Sample Plan : ${p.paramsBillions}B ${p.quantization} @ ${p.contextTokens}ctx -> model=${p.estimatedModelMb}MB + kv=${p.estimatedKvCacheMb}MB = ${p.totalEstimatedMb}MB/${p.availableRamMb}MB (${p.verdict.label})")
        append("Duration    : ${report.durationMicros}us · Usage: qaz-qe-gguf [audit|plan <quant> <paramsB> <ctx> <ramMb>]")
    }
}
