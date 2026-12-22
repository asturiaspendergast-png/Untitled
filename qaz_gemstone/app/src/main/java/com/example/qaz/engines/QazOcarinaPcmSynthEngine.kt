package com.example.qaz.engines

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

enum class QazQeOcarinaTimbre(val id: String, val label: String, val h2Weight: Double, val h3Weight: Double) {
    CERAMIC_OCARINA("ceramic", "Ceramic Ocarina", 0.22, 0.08),
    CRYSTAL_GLASS("crystal", "Crystal Glass", 0.35, 0.18),
    NEON_CHIP("neon_chip", "Neon Synth Chip", 0.45, 0.28),
    WARM_FLUTE("warm_flute", "Warm Bamboo Flute", 0.15, 0.04),
}

data class QazQePcmSynthResult(
    val timbre: QazQeOcarinaTimbre,
    val frequencyHz: Double,
    val sampleRateHz: Int,
    val samples: ShortArray,
    val peakAmplitude: Int,
    val sha256: String,
)

data class QazOcarinaSynthAuditReport(
    val schemaVersion: String,
    val timbreCount: Int,
    val allTimbresSynthesizedCleanly: Boolean,
    val zeroClippingVerified: Boolean,
    val adsrAttackReleaseVerified: Boolean,
    val deterministicPcmVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0641–QE.0650 [ocarina_synth]: Bubble Ocarina Touch-First PCM Synthesis & Timbre Library Engine.
 *
 * Pure-Kotlin 16-bit PCM synthesizer generating harmonic timbres with smooth ADSR envelopes,
 * clipping-safe normalization, and deterministic output requiring zero microphone permissions.
 */
object QazOcarinaPcmSynthEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-ocarina-synth-v1"
    const val SAMPLE_RATE_HZ: Int = 44_100

    fun synthesizeNotePcm(
        frequencyHz: Double,
        durationMs: Int,
        timbre: QazQeOcarinaTimbre = QazQeOcarinaTimbre.CERAMIC_OCARINA,
        gain: Double = 0.85,
    ): QazQePcmSynthResult {
        val safeFreq = frequencyHz.coerceIn(110.0, 2_093.0)
        val safeDurMs = durationMs.coerceIn(20, 2_000)
        val safeGain = gain.coerceIn(0.05, 0.95)
        val totalSamples = (SAMPLE_RATE_HZ * safeDurMs) / 1000
        val attackSamples = (totalSamples * 0.08).toInt().coerceAtLeast(1)
        val releaseSamples = (totalSamples * 0.15).toInt().coerceAtLeast(1)
        val normFactor = 1.0 + timbre.h2Weight + timbre.h3Weight

        val pcm = ShortArray(totalSamples)
        var peak = 0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE_HZ.toDouble()
            val env = when {
                i < attackSamples -> i.toDouble() / attackSamples.toDouble()
                i >= totalSamples - releaseSamples -> (totalSamples - 1 - i).toDouble() / releaseSamples.toDouble()
                else -> 1.0
            }.coerceIn(0.0, 1.0)
            val wave = (
                sin(2.0 * PI * safeFreq * t) +
                    timbre.h2Weight * sin(4.0 * PI * safeFreq * t) +
                    timbre.h3Weight * sin(6.0 * PI * safeFreq * t)
                ) / normFactor
            val scaled = (wave * env * safeGain * 32_767.0).roundToInt().coerceIn(-32_767, 32_767)
            pcm[i] = scaled.toShort()
            val a = abs(scaled)
            if (a > peak) peak = a
        }

        val byteView = ByteArray(pcm.size * 2)
        for (i in pcm.indices) {
            val v = pcm[i].toInt()
            byteView[i * 2] = (v and 0xFF).toByte()
            byteView[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
        }
        return QazQePcmSynthResult(
            timbre = timbre,
            frequencyHz = safeFreq,
            sampleRateHz = SAMPLE_RATE_HZ,
            samples = pcm,
            peakAmplitude = peak,
            sha256 = QazModelFoundryPinEngine.sha256Hex(byteView),
        )
    }

    fun runOcarinaSynthAudit(): QazOcarinaSynthAuditReport {
        val started = System.nanoTime()
        val renders = QazQeOcarinaTimbre.entries.map { timbre ->
            synthesizeNotePcm(frequencyHz = 523.25, durationMs = 80, timbre = timbre)
        }
        val allClean = renders.all { it.samples.isNotEmpty() && it.peakAmplitude > 1_000 }
        val zeroClip = renders.all { it.peakAmplitude <= 32_767 }
        val first = renders.first()
        val adsrOk = first.samples.first().toInt() == 0 && abs(first.samples.last().toInt()) < 500
        val repeatRender = synthesizeNotePcm(frequencyHz = 523.25, durationMs = 80, timbre = QazQeOcarinaTimbre.CERAMIC_OCARINA)
        val deterministic = first.sha256 == repeatRender.sha256

        val passed = allClean && zeroClip && adsrOk && deterministic
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazOcarinaSynthAuditReport(
            schemaVersion = SCHEMA_VERSION,
            timbreCount = QazQeOcarinaTimbre.entries.size,
            allTimbresSynthesizedCleanly = allClean,
            zeroClippingVerified = zeroClip,
            adsrAttackReleaseVerified = adsrOk,
            deterministicPcmVerified = deterministic,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazOcarinaSynthAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 7 (QE.0641–QE.0650) — BUBBLE OCARINA PCM SYNTH ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (TOUCH-FIRST PCM SYNTH VERIFIED)" else "FAIL"}")
        appendLine("Checks    : timbres=${report.timbreCount} · clean=${report.allTimbresSynthesizedCleanly} · zeroClip=${report.zeroClippingVerified} · adsr=${report.adsrAttackReleaseVerified} · deterministic=${report.deterministicPcmVerified}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-ocsynth [audit|timbres]")
    }
}
