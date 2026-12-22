package com.example.qaz.engines

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class AudioAnalysisStatus(val label: String) {
    REAL_PCM_FFT("Real 1024-pt Radix-2 FFT (PCM)"),
    PCM_TAP_UNAVAILABLE_FOR_MEDIAPLAYER("Analysis Unavailable (MediaPlayer PCM tap absent)"),
    STOPPED("Stopped"),
}

enum class QazDspEffectStatus(val label: String) {
    ACTIVE("ACTIVE"),
    BYPASSED("BYPASSED"),
    UNAVAILABLE("UNAVAILABLE"),
    PARTIAL("PARTIAL"),
}

data class QazDspCapabilitySnapshot(
    val isImportedMediaPlayer: Boolean = false,
    val equalizer: QazDspEffectStatus = QazDspEffectStatus.ACTIVE,
    val bassBoost: QazDspEffectStatus = QazDspEffectStatus.BYPASSED,
    val reverb: QazDspEffectStatus = QazDspEffectStatus.BYPASSED,
    val bitcrush: QazDspEffectStatus = QazDspEffectStatus.BYPASSED,
    val ambientBed: QazDspEffectStatus = QazDspEffectStatus.BYPASSED,
    val monoFoldDown: QazDspEffectStatus = QazDspEffectStatus.BYPASSED,
    val eqAutoGain: QazDspEffectStatus = QazDspEffectStatus.BYPASSED,
    val stereoBalance: QazDspEffectStatus = QazDspEffectStatus.ACTIVE,
    val summary: String = "Synth PCM DSP active",
)

data class QazMediaFailureState(
    val trackId: String,
    val trackTitle: String,
    val safUri: String?,
    val reason: String,
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class AudioAnalysisFrame(
    val sourceId: String,
    val playbackGeneration: Long,
    val sampleRateHz: Int,
    val channelCount: Int,
    val waveformL: List<Float>,
    val waveformR: List<Float>,
    val spectrumDb: List<Float>,
    val normalizedBars: List<Float>,
    val bandEnergy: Triple<Float, Float, Float>, // low, mid, high (0..1)
    val rmsL: Float,
    val rmsR: Float,
    val rmsDbFs: Float,
    val peakL: Float,
    val peakR: Float,
    val spectralFlux: Float,
    val onsetConfidence: Float,
    val stereoCorrelation: Float,
    val isMonoSource: Boolean,
    val dominantFreqHz: Float,
    val analysisStatus: AudioAnalysisStatus,
)

/**
 * Audio Engineering Remaster (AUD-007, AUD-008, AUD-016):
 * Real Hann-windowed 1024-point Radix-2 Cooley-Tukey FFT & Stereo/Mono PCM Analyzer.
 *
 * Guarantees:
 * - Zero fake sine/cosine tempo modulation.
 * - Silence produces zero bars and -80 dBFS RMS (no artificial floor).
 * - Reference sine tones peak accurately in their true logarithmic frequency band.
 * - Mono sources are labeled honestly (`isMonoSource = true`, correlation = 1.0f) instead
 *   of fabricating pseudo-stereo L/R VU values from frequency bands.
 * - Imported MediaPlayer playback without a PCM tap emits an honest UNAVAILABLE frame.
 */
object QazRealAudioAnalyzer {

    const val FFT_SIZE: Int = 1024
    const val SPECTRUM_BANDS: Int = 28
    const val WAVEFORM_POINTS: Int = 48
    const val SILENCE_DBFS: Float = -80f
    private const val NOISE_FLOOR_DB: Float = -72f

    private val hannWindow: DoubleArray = DoubleArray(FFT_SIZE) { n ->
        0.5 * (1.0 - cos((2.0 * PI * n) / (FFT_SIZE - 1)))
    }

    fun buildDspCapabilitySnapshot(
        isImportedMediaPlayer: Boolean,
        hardwareEqAttached: Boolean,
        hardwareBassAttached: Boolean,
        bassBoost: Float,
        reverbMix: Float,
        bitcrushMix: Float,
        ambientBed: AmbientNoiseBed,
        monoFoldDown: Boolean,
        eqAutoGainEnabled: Boolean,
    ): QazDspCapabilitySnapshot {
        if (isImportedMediaPlayer) {
            return QazDspCapabilitySnapshot(
                isImportedMediaPlayer = true,
                equalizer = if (hardwareEqAttached) QazDspEffectStatus.ACTIVE else QazDspEffectStatus.UNAVAILABLE,
                bassBoost = when {
                    !hardwareBassAttached -> QazDspEffectStatus.UNAVAILABLE
                    bassBoost > 0.01f -> QazDspEffectStatus.ACTIVE
                    else -> QazDspEffectStatus.BYPASSED
                },
                reverb = QazDspEffectStatus.UNAVAILABLE,
                bitcrush = QazDspEffectStatus.UNAVAILABLE,
                ambientBed = QazDspEffectStatus.UNAVAILABLE,
                monoFoldDown = QazDspEffectStatus.UNAVAILABLE,
                eqAutoGain = QazDspEffectStatus.UNAVAILABLE,
                stereoBalance = QazDspEffectStatus.ACTIVE,
                summary = "Imported MediaPlayer: HW EQ=${if (hardwareEqAttached) "ACTIVE" else "UNAVAILABLE"} · Synth-only FX (Reverb/Bitcrush/Ambient/Mono/Auto-Gain) UNAVAILABLE",
            )
        }
        return QazDspCapabilitySnapshot(
            isImportedMediaPlayer = false,
            equalizer = QazDspEffectStatus.ACTIVE,
            bassBoost = if (bassBoost > 0.01f) QazDspEffectStatus.ACTIVE else QazDspEffectStatus.BYPASSED,
            reverb = if (reverbMix > 0.01f) QazDspEffectStatus.ACTIVE else QazDspEffectStatus.BYPASSED,
            bitcrush = if (bitcrushMix > 0.01f) QazDspEffectStatus.ACTIVE else QazDspEffectStatus.BYPASSED,
            ambientBed = if (ambientBed != AmbientNoiseBed.NONE) QazDspEffectStatus.ACTIVE else QazDspEffectStatus.BYPASSED,
            monoFoldDown = if (monoFoldDown) QazDspEffectStatus.ACTIVE else QazDspEffectStatus.BYPASSED,
            eqAutoGain = if (eqAutoGainEnabled) QazDspEffectStatus.ACTIVE else QazDspEffectStatus.BYPASSED,
            stereoBalance = QazDspEffectStatus.ACTIVE,
            summary = "Synth PCM DSP Bus: all effects active on real PCM",
        )
    }

    fun unavailableMediaPlayerFrame(
        sourceId: String,
        playbackGeneration: Long,
        sampleRateHz: Int = 44100,
        channelCount: Int = 2,
    ): AudioAnalysisFrame = AudioAnalysisFrame(
        sourceId = sourceId,
        playbackGeneration = playbackGeneration,
        sampleRateHz = sampleRateHz,
        channelCount = channelCount,
        waveformL = List(WAVEFORM_POINTS) { 0f },
        waveformR = List(WAVEFORM_POINTS) { 0f },
        spectrumDb = List(SPECTRUM_BANDS) { SILENCE_DBFS },
        normalizedBars = List(SPECTRUM_BANDS) { 0f },
        bandEnergy = Triple(0f, 0f, 0f),
        rmsL = 0f,
        rmsR = 0f,
        rmsDbFs = SILENCE_DBFS,
        peakL = 0f,
        peakR = 0f,
        spectralFlux = 0f,
        onsetConfidence = 0f,
        stereoCorrelation = 0f,
        isMonoSource = channelCount <= 1,
        dominantFreqHz = 0f,
        analysisStatus = AudioAnalysisStatus.PCM_TAP_UNAVAILABLE_FOR_MEDIAPLAYER,
    )

    fun stoppedFrame(sourceId: String = "", playbackGeneration: Long = 0L): AudioAnalysisFrame = AudioAnalysisFrame(
        sourceId = sourceId,
        playbackGeneration = playbackGeneration,
        sampleRateHz = 22050,
        channelCount = 1,
        waveformL = List(WAVEFORM_POINTS) { 0f },
        waveformR = List(WAVEFORM_POINTS) { 0f },
        spectrumDb = List(SPECTRUM_BANDS) { SILENCE_DBFS },
        normalizedBars = List(SPECTRUM_BANDS) { 0f },
        bandEnergy = Triple(0f, 0f, 0f),
        rmsL = 0f,
        rmsR = 0f,
        rmsDbFs = SILENCE_DBFS,
        peakL = 0f,
        peakR = 0f,
        spectralFlux = 0f,
        onsetConfidence = 0f,
        stereoCorrelation = 1f,
        isMonoSource = true,
        dominantFreqHz = 0f,
        analysisStatus = AudioAnalysisStatus.STOPPED,
    )

    fun analyzePcm16(
        pcm: ShortArray,
        sampleRateHz: Int,
        channelCount: Int = 1,
        sourceId: String = "",
        playbackGeneration: Long = 0L,
        previousNormalizedBars: List<Float>? = null,
        stereoBalance: Float = 0f,
        monoFoldDown: Boolean = false,
    ): AudioAnalysisFrame {
        if (pcm.isEmpty() || sampleRateHz <= 0) {
            return stoppedFrame(sourceId, playbackGeneration)
        }
        val ch = channelCount.coerceIn(1, 2)
        val totalFrames = pcm.size / ch
        if (totalFrames <= 0) return stoppedFrame(sourceId, playbackGeneration)

        val startFrame = max(0, totalFrames - FFT_SIZE)
        val availableFrames = min(FFT_SIZE, totalFrames)

        val real = DoubleArray(FFT_SIZE)
        val imag = DoubleArray(FFT_SIZE)

        var sumSqL = 0.0
        var sumSqR = 0.0
        var peakL = 0.0
        var peakR = 0.0
        var dotLR = 0.0

        for (i in 0 until availableFrames) {
            val frameIdx = startFrame + i
            val lRaw = pcm[frameIdx * ch].toDouble() / Short.MAX_VALUE.toDouble()
            val rRaw = if (ch == 2) {
                pcm[frameIdx * ch + 1].toDouble() / Short.MAX_VALUE.toDouble()
            } else {
                lRaw
            }
            val mono = if (ch == 2) 0.5 * (lRaw + rRaw) else lRaw
            real[i] = mono * hannWindow[i]
            sumSqL += lRaw * lRaw
            sumSqR += rRaw * rRaw
            dotLR += lRaw * rRaw
            val al = abs(lRaw)
            val ar = abs(rRaw)
            if (al > peakL) peakL = al
            if (ar > peakR) peakR = ar
        }

        val rmsLVal = sqrt(sumSqL / availableFrames).toFloat().coerceIn(0f, 1f)
        val rmsRVal = sqrt(sumSqR / availableFrames).toFloat().coerceIn(0f, 1f)
        val isMono = ch == 1 || monoFoldDown
        val balanceClamped = stereoBalance.coerceIn(-1f, 1f)
        val lGain = if (isMono) 1f else (if (balanceClamped > 0f) 1f - balanceClamped * 0.85f else 1f)
        val rGain = if (isMono) 1f else (if (balanceClamped < 0f) 1f + balanceClamped * 0.85f else 1f)
        val displayRmsL = (rmsLVal * lGain).coerceIn(0f, 1f)
        val displayRmsR = (rmsRVal * rGain).coerceIn(0f, 1f)

        val combinedRms = sqrt(((sumSqL + sumSqR) * 0.5) / availableFrames)
        val rmsDbFs = if (combinedRms <= 1e-6) {
            SILENCE_DBFS
        } else {
            (20.0 * log10(combinedRms)).toFloat().coerceIn(SILENCE_DBFS, 0f)
        }

        val correlation = when {
            isMono -> 1f
            sumSqL <= 1e-12 || sumSqR <= 1e-12 -> 0f
            else -> (dotLR / sqrt(sumSqL * sumSqR)).toFloat().coerceIn(-1f, 1f)
        }

        // Waveform decimation (real PCM samples, never synthesized)
        val waveL = List(WAVEFORM_POINTS) { idx ->
            val f = startFrame + ((idx * availableFrames) / WAVEFORM_POINTS).coerceIn(0, availableFrames - 1)
            (pcm[f * ch].toFloat() / Short.MAX_VALUE.toFloat()).coerceIn(-1f, 1f)
        }
        val waveR = if (ch == 2) {
            List(WAVEFORM_POINTS) { idx ->
                val f = startFrame + ((idx * availableFrames) / WAVEFORM_POINTS).coerceIn(0, availableFrames - 1)
                (pcm[f * ch + 1].toFloat() / Short.MAX_VALUE.toFloat()).coerceIn(-1f, 1f)
            }
        } else {
            waveL
        }

        // Fast-exit true silence without injecting artificial noise floor
        if (combinedRms <= 1e-6) {
            return AudioAnalysisFrame(
                sourceId = sourceId,
                playbackGeneration = playbackGeneration,
                sampleRateHz = sampleRateHz,
                channelCount = ch,
                waveformL = waveL,
                waveformR = waveR,
                spectrumDb = List(SPECTRUM_BANDS) { SILENCE_DBFS },
                normalizedBars = List(SPECTRUM_BANDS) { 0f },
                bandEnergy = Triple(0f, 0f, 0f),
                rmsL = 0f,
                rmsR = 0f,
                rmsDbFs = SILENCE_DBFS,
                peakL = 0f,
                peakR = 0f,
                spectralFlux = 0f,
                onsetConfidence = 0f,
                stereoCorrelation = correlation,
                isMonoSource = isMono,
                dominantFreqHz = 0f,
                analysisStatus = AudioAnalysisStatus.REAL_PCM_FFT,
            )
        }

        // In-place Radix-2 Cooley-Tukey FFT
        fftRadix2(real, imag)

        val halfN = FFT_SIZE / 2
        val magnitudes = DoubleArray(halfN + 1)
        // Single-sided amplitude scaling with Hann coherent gain (0.5) compensation
        val scale = 4.0 / FFT_SIZE.toDouble()
        var maxMag = 0.0
        var maxBin = 0
        for (k in 1..halfN) {
            val mag = sqrt(real[k] * real[k] + imag[k] * imag[k]) * scale
            magnitudes[k] = mag
            if (mag > maxMag) {
                maxMag = mag
                maxBin = k
            }
        }
        val dominantFreqHz = (maxBin.toFloat() * sampleRateHz.toFloat()) / FFT_SIZE.toFloat()

        // Logarithmic band mapping from 40 Hz up to min(Nyquist, 10 kHz)
        val nyquist = sampleRateHz / 2.0
        val fMin = 40.0
        val fMax = min(nyquist, 10_000.0).coerceAtLeast(fMin * 2.0)
        val binHz = sampleRateHz.toDouble() / FFT_SIZE.toDouble()

        val spectrumDb = MutableList(SPECTRUM_BANDS) { SILENCE_DBFS }
        val normalizedBars = MutableList(SPECTRUM_BANDS) { 0f }

        for (b in 0 until SPECTRUM_BANDS) {
            val t0 = b.toDouble() / SPECTRUM_BANDS.toDouble()
            val t1 = (b + 1).toDouble() / SPECTRUM_BANDS.toDouble()
            val bandLowHz = fMin * (fMax / fMin).pow(t0)
            val bandHighHz = fMin * (fMax / fMin).pow(t1)
            val kStart = max(1, (bandLowHz / binHz).toInt())
            val kEnd = min(halfN, max(kStart, (bandHighHz / binHz).toInt()))

            var peakMag = 0.0
            for (k in kStart..kEnd) {
                if (magnitudes[k] > peakMag) peakMag = magnitudes[k]
            }
            val db = if (peakMag <= 1e-6) {
                SILENCE_DBFS
            } else {
                (20.0 * log10(peakMag)).toFloat().coerceIn(SILENCE_DBFS, 0f)
            }
            spectrumDb[b] = db
            val norm = ((db - NOISE_FLOOR_DB) / -NOISE_FLOOR_DB).coerceIn(0f, 1f)
            normalizedBars[b] = norm
        }

        // Positive spectral flux for real transient onset energy
        var flux = 0f
        if (previousNormalizedBars != null && previousNormalizedBars.size == SPECTRUM_BANDS) {
            for (b in 0 until SPECTRUM_BANDS) {
                val delta = normalizedBars[b] - previousNormalizedBars[b]
                if (delta > 0f) flux += delta
            }
        }
        val normalizedFlux = (flux / 8f).coerceIn(0f, 1f)
        val lowEnergy = normalizedBars.subList(0, 9).average().toFloat()
        val midEnergy = normalizedBars.subList(9, 19).average().toFloat()
        val highEnergy = normalizedBars.subList(19, SPECTRUM_BANDS).average().toFloat()

        return AudioAnalysisFrame(
            sourceId = sourceId,
            playbackGeneration = playbackGeneration,
            sampleRateHz = sampleRateHz,
            channelCount = ch,
            waveformL = waveL,
            waveformR = waveR,
            spectrumDb = spectrumDb,
            normalizedBars = normalizedBars,
            bandEnergy = Triple(lowEnergy, midEnergy, highEnergy),
            rmsL = displayRmsL,
            rmsR = displayRmsR,
            rmsDbFs = rmsDbFs,
            peakL = peakL.toFloat().coerceIn(0f, 1f),
            peakR = peakR.toFloat().coerceIn(0f, 1f),
            spectralFlux = normalizedFlux,
            onsetConfidence = (normalizedFlux * 0.75f + lowEnergy * 0.25f).coerceIn(0f, 1f),
            stereoCorrelation = correlation,
            isMonoSource = isMono,
            dominantFreqHz = dominantFreqHz,
            analysisStatus = AudioAnalysisStatus.REAL_PCM_FFT,
        )
    }

    /**
     * In-place iterative Radix-2 Cooley-Tukey FFT. Array lengths must be a power of 2.
     */
    internal fun fftRadix2(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        require(n > 0 && (n and (n - 1)) == 0) { "FFT size must be a power of 2, got $n" }

        // Bit-reversal permutation
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }

        // Butterfly stages
        var len = 2
        while (len <= n) {
            val halfLen = len shr 1
            val angle = -2.0 * PI / len.toDouble()
            val wLenRe = cos(angle)
            val wLenIm = sin(angle)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until halfLen) {
                    val uRe = real[i + k]
                    val uIm = imag[i + k]
                    val vRe = real[i + k + halfLen] * wRe - imag[i + k + halfLen] * wIm
                    val vIm = real[i + k + halfLen] * wIm + imag[i + k + halfLen] * wRe
                    real[i + k] = uRe + vRe
                    imag[i + k] = uIm + vIm
                    real[i + k + halfLen] = uRe - vRe
                    imag[i + k + halfLen] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    /**
     * Helper to inspect logarithmic band index for a target frequency (used in tests & diagnostics).
     */
    fun expectedBandForFrequency(freqHz: Double, sampleRateHz: Int): Int {
        val nyquist = sampleRateHz / 2.0
        val fMin = 40.0
        val fMax = min(nyquist, 10_000.0).coerceAtLeast(fMin * 2.0)
        val clamped = freqHz.coerceIn(fMin, fMax)
        val frac = ln(clamped / fMin) / ln(fMax / fMin)
        return (frac * SPECTRUM_BANDS).toInt().coerceIn(0, SPECTRUM_BANDS - 1)
    }
}
