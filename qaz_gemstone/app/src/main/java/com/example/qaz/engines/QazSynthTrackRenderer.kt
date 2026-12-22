package com.example.qaz.engines

import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class SynthesisGenre(val label: String, val badge: String) {
    SYNTHWAVE_OUTRUN("Synthwave Outrun", "OUTRUN"),
    DRUM_AND_BASS("Drum & Bass", "DnB-172"),
    CHIPTUNE_8BIT("8-Bit Chiptune", "8-BIT"),
    LOFI_CHILLHOP("Lo-Fi Chillhop", "LO-FI"),
    AMBIENT_GEMSTONE("Ambient Gemstone", "AMBIENT"),
    DARK_TECHNO("Kernel Acid Techno", "ACID-303"),
    CYBERPUNK_INDUSTRIAL("Cyberpunk Industrial", "CYB-IND"),
    VAPORWAVE_TAPE("Vaporwave Tape", "VAPOR-84"),
    BREAKBEAT_GLITCH("Breakbeat Glitch", "GLITCH-7"),
    ACOUSTIC_PLUCK("Acoustic Pluck", "KARPLUS"),
}

enum class AmbientNoiseBed(val label: String) {
    NONE("No Noise Bed"),
    VINYL_CRACKLE("Vinyl Crackle"),
    CYBER_RAIN("Cyber Rain"),
    SERVER_HUM("Server Hum"),
}

class SynthRenderState {
    var phaseLead: Double = 0.0
    var phaseSub: Double = 0.0
    var phaseMod: Double = 0.0
    var phasePad1: Double = 0.0
    var phasePad2: Double = 0.0
    var elapsedSec: Double = 0.0
    var sampleCursor: Long = 0L
    internal var prevLow: Double = 0.0
    internal var prevLowMid: Double = 0.0
    internal var prevHighMid: Double = 0.0
    internal var prevHigh: Double = 0.0
    internal var bedLp: Double = 0.0
    internal val reverbTail = FloatArray(2800)
    internal var reverbCursor: Int = 0

    fun reset() {
        phaseLead = 0.0
        phaseSub = 0.0
        phaseMod = 0.0
        phasePad1 = 0.0
        phasePad2 = 0.0
        elapsedSec = 0.0
        sampleCursor = 0L
        prevLow = 0.0
        prevLowMid = 0.0
        prevHighMid = 0.0
        prevHigh = 0.0
        bedLp = 0.0
        reverbTail.fill(0f)
        reverbCursor = 0
    }
}

/**
 * Procedural multi-genre DSP audio engine for SkullGems QAZ Music Player v1.0.
 * Synthesizes 10 distinct musical styles with multi-band EQ shaping, harmonic bass warmth,
 * bitcrusher/saturation, stereo/mono bounce, ambient texture beds, and WAV bounce export.
 */
object QazSynthTrackRenderer {

    private val sharedState = SynthRenderState()

    fun renderChunk(
        genre: SynthesisGenre,
        baseFreqHz: Double,
        tempoBpm: Int,
        sampleRate: Int,
        chunkFrames: Int,
        speed: Float,
        volume: Float,
        eqBandsDb: List<Float>,
        state: SynthRenderState,
        outPcm: ShortArray,
        bassBoost: Float = 0f,
        reverbMix: Float = 0f,
        bitcrushMix: Float = 0f,
        ambientBed: AmbientNoiseBed = AmbientNoiseBed.NONE,
        monoFoldDown: Boolean = false,
        stereoBalance: Float = 0f,
    ) {
        val frames = chunkFrames.coerceAtMost(outPcm.size)
        val rendered = renderInternal(
            genre = genre,
            baseFreqHz = baseFreqHz,
            tempoBpm = tempoBpm,
            sampleRate = sampleRate,
            sampleCount = frames,
            startSampleIndex = state.sampleCursor,
            speed = speed,
            volume = volume,
            bassBoost = bassBoost,
            reverbMix = reverbMix,
            eqBandsDb = eqBandsDb,
            bitcrushMix = bitcrushMix,
            ambientBed = ambientBed,
            monoFoldDown = monoFoldDown,
            stereoBalance = stereoBalance,
            state = state,
        )
        rendered.copyInto(outPcm, destinationOffset = 0, startIndex = 0, endIndex = frames)
        state.sampleCursor += (frames * speed.coerceIn(0.5f, 2.0f)).toLong().coerceAtLeast(1L)
        state.elapsedSec += (frames.toDouble() / sampleRate.coerceAtLeast(8000)) * speed.coerceIn(0.5f, 2.0f)
    }

    fun renderFrame(
        genre: SynthesisGenre,
        baseFreqHz: Double,
        tempoBpm: Int,
        sampleRate: Int = 22050,
        sampleCount: Int = 512,
        startSampleIndex: Long = 0L,
        volume: Float = 0.72f,
        bassBoost: Float = 0.25f,
        reverbMix: Float = 0.22f,
        eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
        bitcrushMix: Float = 0f,
        ambientBed: AmbientNoiseBed = AmbientNoiseBed.NONE,
        monoFoldDown: Boolean = false,
        stereoBalance: Float = 0f,
    ): ShortArray = renderInternal(
        genre = genre,
        baseFreqHz = baseFreqHz,
        tempoBpm = tempoBpm,
        sampleRate = sampleRate,
        sampleCount = sampleCount,
        startSampleIndex = startSampleIndex,
        speed = 1.0f,
        volume = volume,
        bassBoost = bassBoost,
        reverbMix = reverbMix,
        eqBandsDb = eqBandsDb,
        bitcrushMix = bitcrushMix,
        ambientBed = ambientBed,
        monoFoldDown = monoFoldDown,
        stereoBalance = stereoBalance,
        state = sharedState,
    )

    private fun renderInternal(
        genre: SynthesisGenre,
        baseFreqHz: Double,
        tempoBpm: Int,
        sampleRate: Int,
        sampleCount: Int,
        startSampleIndex: Long,
        speed: Float,
        volume: Float,
        bassBoost: Float,
        reverbMix: Float,
        eqBandsDb: List<Float>,
        bitcrushMix: Float,
        ambientBed: AmbientNoiseBed,
        monoFoldDown: Boolean,
        stereoBalance: Float,
        state: SynthRenderState,
    ): ShortArray {
        val pcm = ShortArray(sampleCount)
        val safeBpm = tempoBpm.coerceIn(60, 200)
        val beatSec = 60.0 / safeBpm
        val stepSec = beatSec / 4.0

        val eq5 = if (eqBandsDb.size >= 10) {
            listOf(
                (eqBandsDb[0] + eqBandsDb[1]) * 0.5f,
                (eqBandsDb[2] + eqBandsDb[3]) * 0.5f,
                (eqBandsDb[4] + eqBandsDb[5]) * 0.5f,
                (eqBandsDb[6] + eqBandsDb[7]) * 0.5f,
                (eqBandsDb[8] + eqBandsDb[9]) * 0.5f,
            )
        } else eqBandsDb

        val lowGain = dbToLinear(eq5.getOrElse(0) { 0f } + bassBoost * 6f).coerceIn(0.25, 3.0)
        val lowMidGain = dbToLinear(eq5.getOrElse(1) { 0f }).coerceIn(0.25, 2.5)
        val midGain = dbToLinear(eq5.getOrElse(2) { 0f }).coerceIn(0.25, 2.5)
        val hiMidGain = dbToLinear(eq5.getOrElse(3) { 0f }).coerceIn(0.25, 2.5)
        val airGain = dbToLinear(eq5.getOrElse(4) { 0f }).coerceIn(0.25, 2.5)
        val reverbAmt = reverbMix.coerceIn(0f, 0.75f).toDouble()
        val crushAmt = bitcrushMix.coerceIn(0f, 1f).toDouble()
        val balanceAtten = (1.0 - abs(stereoBalance.coerceIn(-1f, 1f)) * 0.15)
        val monoFactor = if (monoFoldDown) 0.92 else 1.0
        val spd = speed.coerceIn(0.5f, 2.0f).toDouble()
        val noiseRng = Random((startSampleIndex / 64L) xor genre.ordinal.toLong())

        for (i in 0 until sampleCount) {
            val sampleIdx = startSampleIndex + i
            val t = (sampleIdx.toDouble() / sampleRate.toDouble()) * spd
            val stepPos = t / stepSec
            val stepIndex = stepPos.toInt()
            val stepPhase = stepPos - stepIndex

            var raw = when (genre) {
                SynthesisGenre.SYNTHWAVE_OUTRUN -> renderSynthwave(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.DRUM_AND_BASS -> renderDrumAndBass(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.CHIPTUNE_8BIT -> renderChiptune(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.LOFI_CHILLHOP -> renderLofi(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.AMBIENT_GEMSTONE -> renderAmbient(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.DARK_TECHNO -> renderTechno(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.CYBERPUNK_INDUSTRIAL -> renderCyberpunkIndustrial(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.VAPORWAVE_TAPE -> renderVaporwaveTape(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.BREAKBEAT_GLITCH -> renderBreakbeatGlitch(t, baseFreqHz, stepIndex, stepPhase)
                SynthesisGenre.ACOUSTIC_PLUCK -> renderAcousticPluck(t, baseFreqHz, stepIndex, stepPhase)
            }

            raw += when (ambientBed) {
                AmbientNoiseBed.NONE -> 0.0
                AmbientNoiseBed.VINYL_CRACKLE -> {
                    val pop = if (noiseRng.nextInt(97) == 0) noiseRng.nextDouble(-0.22, 0.22) else 0.0
                    val hiss = noiseRng.nextDouble(-0.025, 0.025)
                    pop + hiss
                }
                AmbientNoiseBed.CYBER_RAIN -> {
                    val white = noiseRng.nextDouble(-0.11, 0.11)
                    state.bedLp = state.bedLp * 0.72 + white * 0.28
                    state.bedLp + sin(2.0 * PI * 92.0 * t) * 0.02
                }
                AmbientNoiseBed.SERVER_HUM -> {
                    0.07 * sin(2.0 * PI * 60.0 * t) +
                        0.035 * sin(2.0 * PI * 120.0 * t) +
                        0.015 * noiseRng.nextDouble(-1.0, 1.0)
                }
            }

            val lowBand = state.prevLow + 0.08 * (raw - state.prevLow)
            state.prevLow = lowBand
            val lowMidBand = state.prevLowMid + 0.22 * (raw - state.prevLowMid)
            state.prevLowMid = lowMidBand
            val midBand = state.prevHighMid + 0.48 * (raw - state.prevHighMid)
            state.prevHighMid = midBand
            val highDelta = raw - state.prevHigh
            state.prevHigh = raw

            val shaped = (
                lowBand * lowGain * 0.40 +
                    (lowMidBand - lowBand) * lowMidGain * 0.55 +
                    (midBand - lowMidBand) * midGain * 0.65 +
                    (raw - midBand) * hiMidGain * 0.55 +
                    highDelta * airGain * 0.45
                )

            val crushed = if (crushAmt > 0.01) {
                val levels = (4.0 + (1.0 - crushAmt) * 28.0)
                val quantized = kotlin.math.round(shaped * levels) / levels
                val driven = tanh(shaped * (1.0 + crushAmt * 2.2))
                shaped * (1.0 - crushAmt) + (quantized * 0.6 + driven * 0.4) * crushAmt
            } else {
                shaped
            }

            val delayed = state.reverbTail[state.reverbCursor].toDouble()
            val wet = crushed * (1.0 - reverbAmt * 0.25) + delayed * reverbAmt
            state.reverbTail[state.reverbCursor] = ((crushed + delayed * 0.42).coerceIn(-1.0, 1.0)).toFloat()
            state.reverbCursor = (state.reverbCursor + 1) % state.reverbTail.size

            val softClip = tanh(wet * volume.coerceIn(0f, 1f).toDouble() * 1.12 * balanceAtten * monoFactor)
            pcm[i] = (softClip.coerceIn(-0.99, 0.99) * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    /**
     * Renders a procedural synth track directly into a standard 16-bit PCM RIFF/WAVE file.
     */
    fun renderToWavFile(
        track: MediaTrack,
        outFile: File,
        sampleRate: Int = 22050,
        maxSeconds: Int = 18,
        volume: Float = 0.8f,
        bassBoost: Float = 0.25f,
        reverbMix: Float = 0.22f,
        eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
        bitcrushMix: Float = 0f,
        ambientBed: AmbientNoiseBed = AmbientNoiseBed.NONE,
    ): File {
        outFile.parentFile?.mkdirs()
        val renderSec = track.durationSec.coerceIn(4, maxSeconds)
        val totalSamples = renderSec * sampleRate
        val chunkSize = 2048
        var sampleCursor = 0L
        val localState = SynthRenderState()

        RandomAccessFile(outFile, "rw").use { raf ->
            raf.setLength(0L)
            raf.write(ByteArray(44))
            val byteBuf = ByteArray(chunkSize * 2)
            while (sampleCursor < totalSamples) {
                val count = minOf(chunkSize, (totalSamples - sampleCursor).toInt())
                val pcm = renderInternal(
                    genre = track.genre,
                    baseFreqHz = track.baseFreqHz,
                    tempoBpm = track.tempoBpm,
                    sampleRate = sampleRate,
                    sampleCount = count,
                    startSampleIndex = sampleCursor,
                    speed = 1.0f,
                    volume = volume,
                    bassBoost = bassBoost,
                    reverbMix = reverbMix,
                    eqBandsDb = eqBandsDb,
                    bitcrushMix = bitcrushMix,
                    ambientBed = ambientBed,
                    monoFoldDown = false,
                    stereoBalance = 0f,
                    state = localState,
                )
                for (i in 0 until count) {
                    val s = pcm[i].toInt()
                    byteBuf[i * 2] = (s and 0xFF).toByte()
                    byteBuf[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
                }
                raf.write(byteBuf, 0, count * 2)
                sampleCursor += count
            }
            val dataBytes = totalSamples * 2
            val riffSize = 36 + dataBytes
            raf.seek(0L)
            raf.writeBytes("RIFF")
            writeIntLE(raf, riffSize)
            raf.writeBytes("WAVE")
            raf.writeBytes("fmt ")
            writeIntLE(raf, 16)
            writeShortLE(raf, 1)
            writeShortLE(raf, 1)
            writeIntLE(raf, sampleRate)
            writeIntLE(raf, sampleRate * 2)
            writeShortLE(raf, 2)
            writeShortLE(raf, 16)
            raf.writeBytes("data")
            writeIntLE(raf, dataBytes)
        }
        return outFile
    }

    private fun writeIntLE(raf: RandomAccessFile, value: Int) {
        raf.write(value and 0xFF)
        raf.write((value ushr 8) and 0xFF)
        raf.write((value ushr 16) and 0xFF)
        raf.write((value ushr 24) and 0xFF)
    }

    private fun writeShortLE(raf: RandomAccessFile, value: Int) {
        raf.write(value and 0xFF)
        raf.write((value ushr 8) and 0xFF)
    }

    private fun renderSynthwave(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val arpRatios = doubleArrayOf(1.0, 1.25, 1.5, 1.875, 2.0, 1.5, 1.25, 1.0)
        val arpHz = baseHz * 2.0 * arpRatios[step % arpRatios.size]
        val supersaw = (
            sawWave(arpHz * t) +
                0.7 * sawWave(arpHz * 1.006 * t) +
                0.7 * sawWave(arpHz * 0.994 * t)
            ) / 2.4
        val bassRoot = baseHz * if ((step / 8) % 2 == 0) 0.5 else 0.375
        val bassPulse = sawWave(bassRoot * t) * (1.0 - phase * 0.45)
        val kick = if (step % 4 == 0 && phase < 0.55) {
            sin(2.0 * PI * (115.0 * (1.0 - phase * 0.7)) * phase * 0.14) * (1.0 - phase * 1.7).coerceAtLeast(0.0)
        } else 0.0
        val snare = if (step % 8 == 4 && phase < 0.4) {
            pseudoNoise(step, phase) * (1.0 - phase * 2.4).coerceAtLeast(0.0) * 0.42
        } else 0.0
        return supersaw * 0.34 + bassPulse * 0.36 + kick * 0.55 + snare
    }

    private fun renderDrumAndBass(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val reeseHz = baseHz * 0.5 * if ((step / 16) % 2 == 0) 1.0 else 1.122
        val reese = tanh(1.6 * (sawWave(reeseHz * t) + sawWave(reeseHz * 1.012 * t)))
        val amenKick = if ((step % 16 == 0 || step % 16 == 10) && phase < 0.5) {
            sin(2.0 * PI * (125.0 * (1.0 - phase * 0.65)) * phase * 0.12) * (1.0 - phase * 1.8).coerceAtLeast(0.0)
        } else 0.0
        val amenSnare = if ((step % 16 == 4 || step % 16 == 12 || step % 16 == 15) && phase < 0.45) {
            (sin(2.0 * PI * 210.0 * t) * 0.35 + pseudoNoise(step, phase) * 0.65) * (1.0 - phase * 2.1).coerceAtLeast(0.0)
        } else 0.0
        val hat = if (step % 2 == 1 && phase < 0.25) pseudoNoise(step + 3, phase) * 0.16 else 0.0
        return reese * 0.42 + amenKick * 0.65 + amenSnare * 0.48 + hat
    }

    private fun renderChiptune(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val melody = doubleArrayOf(1.0, 1.189, 1.498, 1.335, 1.782, 1.498, 1.189, 2.0)
        val leadHz = baseHz * 2.0 * melody[step % melody.size]
        val leadPulse = if ((leadHz * t) % 1.0 < 0.25) 0.7 else -0.7
        val triSub = 2.0 * abs(2.0 * ((baseHz * 0.5 * t) % 1.0) - 1.0) - 1.0
        val chipNoise = if (step % 4 == 2 && phase < 0.28) pseudoNoise(step * 7, phase) * 0.28 else 0.0
        return leadPulse * (1.0 - phase * 0.35) * 0.38 + triSub * 0.36 + chipNoise
    }

    private fun renderLofi(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val chordRoots = doubleArrayOf(1.0, 0.891, 0.749, 0.841)
        val chordBase = baseHz * chordRoots[(step / 8) % chordRoots.size]
        val wobble = 1.0 + 0.004 * sin(2.0 * PI * 1.8 * t)
        val rhodes = (
            sin(2.0 * PI * chordBase * wobble * t) +
                0.65 * sin(2.0 * PI * chordBase * 1.189 * wobble * t) +
                0.5 * sin(2.0 * PI * chordBase * 1.498 * wobble * t) +
                0.4 * sin(2.0 * PI * chordBase * 1.782 * wobble * t)
            ) / 2.2
        val brushKick = if (step % 8 == 0 && phase < 0.45) {
            sin(2.0 * PI * (72.0 * (1.0 - phase * 0.5)) * phase * 0.16) * (1.0 - phase * 2.0).coerceAtLeast(0.0)
        } else 0.0
        val vinylCrackle = if (((step * 17 + (phase * 100).toInt()) % 53) == 0) 0.08 else 0.0
        return rhodes * 0.52 + brushKick * 0.45 + vinylCrackle
    }

    private fun renderAmbient(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val pad1 = sin(2.0 * PI * baseHz * t + 1.4 * sin(2.0 * PI * 0.22 * t))
        val pad2 = sin(2.0 * PI * (baseHz * 1.5) * t + 0.8 * sin(2.0 * PI * 0.31 * t))
        val shimmer = sin(2.0 * PI * (baseHz * 3.0) * t) * (0.25 + 0.25 * sin(2.0 * PI * 0.15 * t))
        val crystalBell = if (step % 12 == 0) {
            sin(2.0 * PI * (baseHz * 4.0) * t) * kotlin.math.exp(-phase * 3.8) * 0.35
        } else 0.0
        return pad1 * 0.36 + pad2 * 0.28 + shimmer * 0.22 + crystalBell
    }

    private fun renderTechno(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val accentSteps = intArrayOf(0, 3, 6, 7, 10, 12, 14)
        val isAccented = (step % 16) in accentSteps
        val acidHz = baseHz * 0.5 * if (isAccented) 1.5 else 1.0
        val squelch = tanh(2.1 * sawWave(acidHz * t) + 0.8 * sin(2.0 * PI * acidHz * (2.5 - phase * 1.6) * t))
        val fourOnFloor = if (step % 4 == 0 && phase < 0.6) {
            sin(2.0 * PI * (120.0 * (1.0 - phase * 0.72)) * phase * 0.15) * (1.0 - phase * 1.55).coerceAtLeast(0.0)
        } else 0.0
        val offHat = if (step % 4 == 2 && phase < 0.3) pseudoNoise(step * 11, phase) * 0.24 else 0.0
        return squelch * 0.38 + fourOnFloor * 0.62 + offHat
    }

    private fun renderCyberpunkIndustrial(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val fmMod = sin(2.0 * PI * baseHz * 1.414 * t) * (2.2 + sin(2.0 * PI * 0.5 * t))
        val metallicLead = tanh(1.8 * sin(2.0 * PI * baseHz * t + fmMod))
        val stompKick = if (step % 4 == 0 && phase < 0.62) {
            tanh(2.4 * sin(2.0 * PI * (105.0 * (1.0 - phase * 0.7)) * phase * 0.15)) * (1.0 - phase * 1.5).coerceAtLeast(0.0)
        } else 0.0
        val clang = if (step % 8 == 4 && phase < 0.35) {
            (sin(2.0 * PI * 540.0 * t) * sin(2.0 * PI * 811.0 * t)) * (1.0 - phase * 2.5).coerceAtLeast(0.0) * 0.45
        } else 0.0
        return metallicLead * 0.38 + stompKick * 0.58 + clang
    }

    private fun renderVaporwaveTape(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val slowHz = baseHz * 0.749 * (1.0 + 0.008 * sin(2.0 * PI * 0.9 * t))
        val chord = (
            sin(2.0 * PI * slowHz * t) +
                0.7 * sin(2.0 * PI * slowHz * 1.25 * t) +
                0.55 * sin(2.0 * PI * slowHz * 1.498 * t) +
                0.4 * sin(2.0 * PI * slowHz * 1.875 * t)
            ) / 2.2
        val gate = if (step % 16 in 12..13) 0.55 else 1.0
        val slapKick = if (step % 8 == 0 && phase < 0.5) {
            sin(2.0 * PI * (68.0 * (1.0 - phase * 0.55)) * phase * 0.16) * (1.0 - phase * 1.8).coerceAtLeast(0.0)
        } else 0.0
        return chord * gate * 0.54 + slapKick * 0.42
    }

    private fun renderBreakbeatGlitch(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val pattern = intArrayOf(1, 0, 2, 1, 3, 0, 1, 2)
        val p = pattern[step % pattern.size]
        val stutter = sin(2.0 * PI * (baseHz * (1.0 + p * 0.25)) * ((t * 16.0) % 1.0) * 0.25)
        val sub = sin(2.0 * PI * baseHz * 0.5 * t) * (1.0 - phase * 0.6)
        val glitchClick = if (p == 2 && phase < 0.22) pseudoNoise(step * 23, phase) * 0.34 else 0.0
        return stutter * 0.34 + sub * 0.46 + glitchClick
    }

    private fun renderAcousticPluck(t: Double, baseHz: Double, step: Int, phase: Double): Double {
        val scale = doubleArrayOf(1.0, 1.122, 1.26, 1.498, 1.682, 2.0)
        val noteHz = baseHz * scale[(step / 2) % scale.size]
        val env = kotlin.math.exp(-phase * 3.4)
        val fundamental = sin(2.0 * PI * noteHz * t)
        val overtone2 = 0.45 * sin(2.0 * PI * noteHz * 2.0 * t) * kotlin.math.exp(-phase * 5.0)
        val overtone3 = 0.25 * sin(2.0 * PI * noteHz * 3.0 * t) * kotlin.math.exp(-phase * 7.2)
        val bodyRes = 0.32 * sin(2.0 * PI * (baseHz * 0.5) * t) * (1.0 - phase * 0.7)
        return (fundamental + overtone2 + overtone3) * env * 0.52 + bodyRes
    }

    private fun sawWave(cycles: Double): Double {
        val frac = cycles - kotlin.math.floor(cycles)
        return 2.0 * frac - 1.0
    }

    private fun pseudoNoise(seed: Int, phase: Double): Double {
        val n = ((seed * 1103515245 + (phase * 10000).toInt() * 12345) and 0x7FFFFFFF)
        return ((n % 2000) / 1000.0) - 1.0
    }

    private fun dbToLinear(db: Float): Double =
        Math.pow(10.0, db.toDouble() / 20.0)
}
