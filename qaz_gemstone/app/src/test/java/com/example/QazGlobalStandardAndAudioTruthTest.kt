package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.contracts.QazCapabilityTruthState
import com.example.qaz.contracts.QazProofLevel
import com.example.qaz.engines.AmbientNoiseBed
import com.example.qaz.engines.AudioAnalysisStatus
import com.example.qaz.engines.QazAdaptiveAspectProfile
import com.example.qaz.engines.QazAdaptiveLayoutFormFactorEngine
import com.example.qaz.engines.QazDspEffectStatus
import com.example.qaz.engines.QazMediaCodecProbe
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazRealAudioAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazGlobalStandardAndAudioTruthTest {

    private fun generateSineMonoPcm(freqHz: Double, sampleRateHz: Int = 22050, frames: Int = 1024, amp: Double = 0.7): ShortArray {
        return ShortArray(frames) { n ->
            (sin(2.0 * PI * freqHz * n / sampleRateHz) * amp * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    @Test
    fun realFftDistinguishes440HzAnd3500HzSineTonesAccurately() {
        val sr = 22050
        val lowFrame = QazRealAudioAnalyzer.analyzePcm16(
            pcm = generateSineMonoPcm(440.0, sr),
            sampleRateHz = sr,
            channelCount = 1,
            sourceId = "tone_440",
            playbackGeneration = 1L,
        )
        val highFrame = QazRealAudioAnalyzer.analyzePcm16(
            pcm = generateSineMonoPcm(3500.0, sr),
            sampleRateHz = sr,
            channelCount = 1,
            sourceId = "tone_3500",
            playbackGeneration = 2L,
        )

        assertEquals(AudioAnalysisStatus.REAL_PCM_FFT, lowFrame.analysisStatus)
        assertTrue("Expected dominant freq near 440 Hz, got ${lowFrame.dominantFreqHz}", abs(lowFrame.dominantFreqHz - 440f) < 40f)
        assertTrue("Expected dominant freq near 3500 Hz, got ${highFrame.dominantFreqHz}", abs(highFrame.dominantFreqHz - 3500f) < 60f)

        val lowPeakBand = lowFrame.normalizedBars.indices.maxByOrNull { lowFrame.normalizedBars[it] } ?: -1
        val highPeakBand = highFrame.normalizedBars.indices.maxByOrNull { highFrame.normalizedBars[it] } ?: -1
        assertTrue("Expected 3500 Hz band ($highPeakBand) strictly higher than 440 Hz band ($lowPeakBand)", highPeakBand > lowPeakBand + 6)
        assertTrue("Mono source must be honestly flagged", lowFrame.isMonoSource)
        assertEquals(1f, lowFrame.stereoCorrelation, 0.01f)
    }

    @Test
    fun realFftSilenceProducesZeroBarsAndSilenceDbfs() {
        val silence = ShortArray(1024) { 0 }
        val frame = QazRealAudioAnalyzer.analyzePcm16(silence, sampleRateHz = 22050, channelCount = 1)
        assertEquals(AudioAnalysisStatus.REAL_PCM_FFT, frame.analysisStatus)
        assertEquals(QazRealAudioAnalyzer.SILENCE_DBFS, frame.rmsDbFs, 0.01f)
        assertTrue("Silence must produce all-zero spectrum bars", frame.normalizedBars.all { it == 0f })
        assertEquals(0f, frame.onsetConfidence, 0.001f)
    }

    @Test
    fun mediaPlayerUnavailableFrameHasZeroSimulatedBars() {
        val frame = QazRealAudioAnalyzer.unavailableMediaPlayerFrame("saf_1", 7L)
        assertEquals(AudioAnalysisStatus.PCM_TAP_UNAVAILABLE_FOR_MEDIAPLAYER, frame.analysisStatus)
        assertTrue(frame.normalizedBars.all { it == 0f })
        assertTrue(frame.waveformL.all { it == 0f })
        assertEquals(QazRealAudioAnalyzer.SILENCE_DBFS, frame.rmsDbFs, 0.01f)
    }

    @Test
    fun dspCapabilitiesReportUnavailableForSynthOnlyEffectsOnImportedMedia() {
        val caps = QazRealAudioAnalyzer.buildDspCapabilitySnapshot(
            isImportedMediaPlayer = true,
            hardwareEqAttached = true,
            hardwareBassAttached = true,
            bassBoost = 0.5f,
            reverbMix = 0.6f,
            bitcrushMix = 0.4f,
            ambientBed = AmbientNoiseBed.entries.first { it != AmbientNoiseBed.NONE },
            monoFoldDown = true,
            eqAutoGainEnabled = true,
        )
        assertEquals(QazDspEffectStatus.ACTIVE, caps.equalizer)
        assertEquals(QazDspEffectStatus.ACTIVE, caps.bassBoost)
        assertEquals(QazDspEffectStatus.UNAVAILABLE, caps.reverb)
        assertEquals(QazDspEffectStatus.UNAVAILABLE, caps.bitcrush)
        assertEquals(QazDspEffectStatus.UNAVAILABLE, caps.ambientBed)
        assertEquals(QazDspEffectStatus.UNAVAILABLE, caps.monoFoldDown)
        assertEquals(QazDspEffectStatus.UNAVAILABLE, caps.eqAutoGain)
    }

    @Test
    fun magicByteSnifferDistinguishesOggVorbisOpusFlacWavMp3Mp4() {
        val oggOpus = "OggS\u0000\u0002000000000000000000000000OpusHead".toByteArray(Charsets.US_ASCII)
        val oggVorbis = "OggS\u0000\u0002000000000000000000000000\u0001vorbis".toByteArray(Charsets.US_ASCII)
        val oggFlac = "OggS\u0000\u0002000000000000000000000000\u007fFLAC".toByteArray(Charsets.US_ASCII)
        val flac = "fLaC00000000".toByteArray(Charsets.US_ASCII)
        val wav = "RIFF1234WAVEfmt ".toByteArray(Charsets.US_ASCII)
        val mp3 = "ID3\u0003\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII)
        val mp4 = "\u0000\u0000\u0000\u0018ftypM4A ".toByteArray(Charsets.US_ASCII)

        assertEquals("OPUS (Ogg)" to "audio/opus", QazMediaCodecProbe.sniffMagicBytes(oggOpus))
        assertEquals("OGG Vorbis" to "audio/vorbis", QazMediaCodecProbe.sniffMagicBytes(oggVorbis))
        assertEquals("FLAC (Ogg)" to "audio/flac", QazMediaCodecProbe.sniffMagicBytes(oggFlac))
        assertEquals("FLAC" to "audio/flac", QazMediaCodecProbe.sniffMagicBytes(flac))
        assertEquals("WAV" to "audio/wav", QazMediaCodecProbe.sniffMagicBytes(wav))
        assertEquals("MP3" to "audio/mpeg", QazMediaCodecProbe.sniffMagicBytes(mp3))
        assertEquals("AAC / MP4" to "audio/mp4", QazMediaCodecProbe.sniffMagicBytes(mp4))
    }

    @Test
    fun probeSafTrackDoesNotFabricate180SecondDurationOnUnreadableUri() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val badUri = Uri.parse("content://com.example.nonexistent/audio/broken_track.ogg")
        val meta = QazMediaCodecProbe.probeSafTrack(context, badUri, "broken_track.ogg")
        assertEquals("Duration must not be fabricated as 180s", 0, meta.durationSec)
        assertFalse(meta.durationKnown)
        assertNotNull("Probe error should be preserved for diagnostics", meta.probeError)
    }

    @Test
    fun mediaEngineNeverSubstitutesSynthOnImportedFailureAndRefusesImportedWavBounce() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = QazMediaEngine(context)
        try {
            val badUri = Uri.parse("content://com.example.nonexistent/audio/user_song.ogg")
            engine.addSafAudioTrack(badUri, "user_song.ogg", autoPlay = true)

            val state = engine.state.value
            val selected = state.currentTrack
            assertNotNull(selected)
            assertEquals("user_song", selected?.title)
            assertEquals(badUri.toString(), selected?.safUri)
            assertFalse("Failed imported track must NOT silently play synth audio", state.isPlaying)
            assertNotNull("Typed playback failure must be surfaced", state.lastPlaybackFailure)
            assertEquals(selected?.id, state.lastPlaybackFailure?.trackId)

            // Source-aware WAV bounce must refuse imported SAF tracks instead of rendering synth audio
            val importedBounce = engine.bounceCurrentTrackToWav()
            assertTrue("Imported track WAV bounce must fail explicitly", importedBounce.isFailure)

            // Synthetic track WAV bounce must succeed with a real RIFF/WAVE file
            engine.playTrack(0)
            engine.stop()
            val synthBounce = engine.bounceCurrentTrackToWav()
            assertTrue("Synthetic track WAV bounce should succeed: ${synthBounce.exceptionOrNull()}", synthBounce.isSuccess)
            val wavFile = synthBounce.getOrThrow()
            assertTrue(wavFile.exists() && wavFile.length() > 44L)
        } finally {
            engine.stop()
        }
    }

    @Test
    fun capabilityTruthRegistryHasNoUnverifiedL4ClaimsAndLabelsSimulatedSystems() {
        assertEquals(10, QazCapabilityTruthRegistry.entries.size)
        assertFalse("No capability should claim L4_CERTIFIED without device matrix proof", QazCapabilityTruthRegistry.hasUnverifiedL4Claims())
        assertEquals(QazCapabilityTruthState.SIMULATED, QazCapabilityTruthRegistry.findById("cap_linux_userland")?.state)
        assertEquals(QazCapabilityTruthState.SIMULATED, QazCapabilityTruthRegistry.findById("cap_gui_compat")?.state)
        assertEquals(QazCapabilityTruthState.VERIFIED, QazCapabilityTruthRegistry.findById("cap_release_ci")?.state)
        assertTrue(QazCapabilityTruthRegistry.entries.all { it.proofLevel != QazProofLevel.L4_CERTIFIED })
    }

    @Test
    fun adaptiveLayoutControllerClassifiesAspectRatiosAndShortHeightAccurately() {
        val pocket = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(360, 800)
        val tall = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(412, 915)
        val shortSplit = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(412, 360)
        val landscapeMobile = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(800, 360)
        val square = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(720, 740)
        val dex = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(1280, 800, dexPointerActive = true)
        val ultrawide = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(2560, 1080)

        assertEquals(QazAdaptiveAspectProfile.POCKET_COMPACT, pocket.aspectProfile)
        assertFalse(pocket.recommendsLinuxDesktopShell)
        assertEquals(QazAdaptiveAspectProfile.TALL_PORTRAIT, tall.aspectProfile)
        assertEquals(QazAdaptiveAspectProfile.SHORT_HEIGHT, shortSplit.aspectProfile)
        assertTrue(shortSplit.shortHeightConstrained)
        assertEquals(QazAdaptiveAspectProfile.LANDSCAPE_MOBILE, landscapeMobile.aspectProfile)
        assertTrue(landscapeMobile.shortHeightConstrained)
        assertEquals(QazAdaptiveAspectProfile.BALANCED_NEAR_SQUARE, square.aspectProfile)
        assertEquals(QazAdaptiveAspectProfile.DESKTOP_DEX, dex.aspectProfile)
        assertTrue(dex.recommendsLinuxDesktopShell)
        assertEquals(QazAdaptiveAspectProfile.ULTRAWIDE, ultrawide.aspectProfile)
        assertTrue(ultrawide.layoutRationale.contains("Ultrawide"))
    }
}
