package com.example.qaz.engines

import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

data class QazSpectralReferenceResult(
    val detected440Hz: Float,
    val detected4000Hz: Float,
    val rmsDbFs440Hz: Float,
    val tone440Accurate: Boolean,
    val tone4000Accurate: Boolean,
    val rmsAccurate: Boolean,
    val passed: Boolean,
)

data class QazDspMutationAuditResult(
    val bassBoostDelta: Float,
    val bitcrushDelta: Float,
    val reverbDelta: Float,
    val ambientBedDelta: Float,
    val allEffectsAlterSignal: Boolean,
)

data class QazSoakBenchmarkResult(
    val iterations: Int,
    val p50Micros: Long,
    val p95Micros: Long,
    val maxMicros: Long,
    val passed: Boolean,
)

data class QazMediaAndSoakCertificationReport(
    val spectral: QazSpectralReferenceResult,
    val dspMutation: QazDspMutationAuditResult,
    val soak: QazSoakBenchmarkResult,
    val allPassed: Boolean,
    val summary: String,
)

/**
 * Wave 8 & Wave 9 Quality Acceptance Harness — Real FFT Spectral Truth (MD-03),
 * DSP Signal Mutation Audit (MD-04), and Latency/Stability Soak Benchmark (OPS-02).
 */
object QazMediaDspAndSoakCertifier {

    private const val SAMPLE_RATE_HZ = 44_100

    fun generateReferenceSinePcm16(
        freqHz: Double,
        sampleCount: Int = 2048,
        sampleRateHz: Int = SAMPLE_RATE_HZ,
        amplitude: Double = 0.99,
    ): ShortArray {
        val pcm = ShortArray(sampleCount)
        val omega = 2.0 * PI * freqHz / sampleRateHz.toDouble()
        for (i in 0 until sampleCount) {
            val sample = (sin(omega * i) * amplitude * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }
        return pcm
    }

    fun certifyReferenceToneFft(): QazSpectralReferenceResult {
        val pcm440 = generateReferenceSinePcm16(440.0)
        val pcm4k = generateReferenceSinePcm16(4000.0)

        val frame440 = QazRealAudioAnalyzer.analyzePcm16(
            pcm = pcm440,
            sampleRateHz = SAMPLE_RATE_HZ,
            channelCount = 1,
            sourceId = "ref_440hz",
        )
        val frame4k = QazRealAudioAnalyzer.analyzePcm16(
            pcm = pcm4k,
            sampleRateHz = SAMPLE_RATE_HZ,
            channelCount = 1,
            sourceId = "ref_4000hz",
        )

        val tone440Ok = frame440.analysisStatus == AudioAnalysisStatus.REAL_PCM_FFT &&
            abs(frame440.dominantFreqHz - 440f) <= 65f
        val tone4kOk = frame4k.analysisStatus == AudioAnalysisStatus.REAL_PCM_FFT &&
            abs(frame4k.dominantFreqHz - 4000f) <= 90f &&
            frame4k.dominantFreqHz > frame440.dominantFreqHz * 5f
        // Full-scale sine RMS is -3.01 dBFS; allow window/quantization tolerance
        val rmsOk = frame440.rmsDbFs in -6.0f..-1.5f

        return QazSpectralReferenceResult(
            detected440Hz = frame440.dominantFreqHz,
            detected4000Hz = frame4k.dominantFreqHz,
            rmsDbFs440Hz = frame440.rmsDbFs,
            tone440Accurate = tone440Ok,
            tone4000Accurate = tone4kOk,
            rmsAccurate = rmsOk,
            passed = tone440Ok && tone4kOk && rmsOk,
        )
    }

    fun certifySynthDspEffectsMutateSignal(): QazDspMutationAuditResult {
        val frames = 1024
        val flatEq = List(5) { 0f }

        fun renderWith(
            bassBoost: Float = 0f,
            reverbMix: Float = 0f,
            bitcrushMix: Float = 0f,
            ambientBed: AmbientNoiseBed = AmbientNoiseBed.NONE,
        ): ShortArray {
            val out = ShortArray(frames)
            QazSynthTrackRenderer.renderChunk(
                genre = SynthesisGenre.SYNTHWAVE_OUTRUN,
                baseFreqHz = 110.0,
                tempoBpm = 120,
                sampleRate = 22_050,
                chunkFrames = frames,
                speed = 1f,
                volume = 0.85f,
                eqBandsDb = flatEq,
                state = SynthRenderState(),
                outPcm = out,
                bassBoost = bassBoost,
                reverbMix = reverbMix,
                bitcrushMix = bitcrushMix,
                ambientBed = ambientBed,
            )
            return out
        }

        val dry = renderWith()
        val bass = renderWith(bassBoost = 0.85f)
        val crush = renderWith(bitcrushMix = 0.85f)
        val reverb = renderWith(reverbMix = 0.75f)
        val ambient = renderWith(ambientBed = AmbientNoiseBed.CYBER_RAIN)

        val bassDelta = meanAbsDelta(dry, bass)
        val crushDelta = meanAbsDelta(dry, crush)
        val reverbDelta = meanAbsDelta(dry, reverb)
        val ambientDelta = meanAbsDelta(dry, ambient)

        return QazDspMutationAuditResult(
            bassBoostDelta = bassDelta,
            bitcrushDelta = crushDelta,
            reverbDelta = reverbDelta,
            ambientBedDelta = ambientDelta,
            allEffectsAlterSignal = bassDelta > 1f && crushDelta > 1f && reverbDelta > 1f && ambientDelta > 1f,
        )
    }

    fun runLatencySoakCycle(
        iterations: Int = 24,
        scratchRoot: File? = null,
    ): QazSoakBenchmarkResult {
        val safeIterations = iterations.coerceIn(4, 200)
        val refPcm = generateReferenceSinePcm16(880.0, sampleCount = 1024)
        val lsp = QazLspProtocolAdapter().apply { initialize("file:///soak") }
        val latenciesUs = LongArray(safeIterations)

        for (i in 0 until safeIterations) {
            val startNs = System.nanoTime()
            QazRealAudioAnalyzer.analyzePcm16(refPcm, SAMPLE_RATE_HZ, 1, "soak_$i")
            lsp.didOpen("file:///soak_$i.py", "python", "def fn_$i(v):\n    return v + $i\n")
            lsp.diagnostics("file:///soak_$i.py")
            if (scratchRoot != null && i % 6 == 0) {
                QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                    workspaceRoot = scratchRoot,
                    relativePath = "soak_tick.txt",
                    content = "tick=$i\n",
                )
            }
            latenciesUs[i] = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        }

        latenciesUs.sort()
        val p50 = latenciesUs[(safeIterations * 0.50).toInt().coerceIn(0, safeIterations - 1)]
        val p95 = latenciesUs[(safeIterations * 0.95).toInt().coerceIn(0, safeIterations - 1)]
        val maxUs = latenciesUs[safeIterations - 1]
        return QazSoakBenchmarkResult(
            iterations = safeIterations,
            p50Micros = p50,
            p95Micros = p95,
            maxMicros = maxUs,
            passed = p95 < 250_000L, // < 250ms p95 budget even on emulated/JVM CI runners
        )
    }

    fun runFullCertification(scratchRoot: File? = null): QazMediaAndSoakCertificationReport {
        val spectral = certifyReferenceToneFft()
        val dsp = certifySynthDspEffectsMutateSignal()
        val soak = runLatencySoakCycle(iterations = 24, scratchRoot = scratchRoot)
        val ok = spectral.passed && dsp.allEffectsAlterSignal && soak.passed
        val summary = "FFT ${spectral.detected440Hz.roundToInt()}Hz/${spectral.detected4000Hz.roundToInt()}Hz " +
            "(${if (spectral.passed) "PASS" else "FAIL"}) · DSP=${if (dsp.allEffectsAlterSignal) "MUTATES" else "NO-OP"} " +
            "· Soak p95=${soak.p95Micros}us"
        return QazMediaAndSoakCertificationReport(
            spectral = spectral,
            dspMutation = dsp,
            soak = soak,
            allPassed = ok,
            summary = summary,
        )
    }

    private fun meanAbsDelta(a: ShortArray, b: ShortArray): Float {
        val n = minOf(a.size, b.size).coerceAtLeast(1)
        var sum = 0.0
        for (i in 0 until n) {
            sum += abs(a[i].toInt() - b[i].toInt())
        }
        return (sum / n.toDouble()).toFloat()
    }
}
