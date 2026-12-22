package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazWorkspaceContextRetrievalEngine
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazAudioBus
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.engines.QazIdeToolchainAndTestRunner
import com.example.qaz.model.IsolationTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave11AudioMixerContextDrawerAndIdeRootTest {

    @Test
    fun multiBusMixerGainMuteAndAuthoredCuePreviewsWorkAcrossAllBuses() {
        val engine = QazAudioEngine()
        engine.setBusGain(QazAudioBus.MUSIC, 0.85f)
        engine.setBusGain(QazAudioBus.SFX, 0.65f)
        engine.setBusGain(QazAudioBus.AMBIENT, 0.40f)
        engine.setBusGain(QazAudioBus.UI_CUES, 0.90f)

        val snap = engine.mixerSnapshot()
        assertEquals(0.85f, snap.getValue(QazAudioBus.MUSIC).gain, 0.001f)
        assertEquals(0.65f, snap.getValue(QazAudioBus.SFX).gain, 0.001f)
        assertEquals(0.40f, snap.getValue(QazAudioBus.AMBIENT).gain, 0.001f)
        assertEquals(0.90f, snap.getValue(QazAudioBus.UI_CUES).gain, 0.001f)

        val bootDecision = engine.playWithPolicy(QazSoundEffect.BOOT_CHIME, bypassDebounce = true)
        assertTrue(bootDecision.allowed)
        assertEquals(QazAudioBus.SFX, bootDecision.targetBus)

        val saveDecision = engine.playWithPolicy(QazSoundEffect.FILE_SAVE, bypassDebounce = true)
        assertTrue(saveDecision.allowed)
        assertEquals(QazAudioBus.UI_CUES, saveDecision.targetBus)

        engine.setBusMuted(QazAudioBus.SFX, true)
        val mutedSfx = engine.playWithPolicy(QazSoundEffect.MODEL_READY, bypassDebounce = true)
        assertFalse(mutedSfx.allowed)
        assertTrue("UI_CUES should remain active while SFX is muted", engine.playWithPolicy(QazSoundEffect.FILE_SAVE, bypassDebounce = true).allowed)
        engine.stopActive()
    }

    @Test
    fun activeTierWorkspaceRootDrivesIdeChecksAndContextMemoryRedaction() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val tier4Root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        tier4Root.mkdirs()

        val testScript = File(tier4Root, "test_wave11_smoke.py")
        val secretEnv = File(tier4Root, ".env")
        try {
            testScript.writeText("val_out = 21 * 2\nprint('wave11_ok', val_out)\n")
            secretEnv.writeText("API_KEY=AIzaSyWave11SecretNeverLeak1234567890")

            val report = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(tier4Root)
            assertTrue(report.results.any { it.filePath == "test_wave11_smoke.py" && it.status.label == "PASS" })

            QazWorkspaceContextRetrievalEngine.clearUserMemory(IsolationTier.TIER_4_PYTHON_STORAGE.name)
            val saved = QazWorkspaceContextRetrievalEngine.putUserMemory(
                workspaceKey = IsolationTier.TIER_4_PYTHON_STORAGE.name,
                id = "mem_wave11",
                rawNote = "Keep tests fast; never print AIzaSyWave11SecretNeverLeak1234567890",
            )
            assertFalse("Inline secret in user memory must be redacted", saved.note.contains("AIzaSyWave11SecretNeverLeak"))

            val bundle = QazWorkspaceContextRetrievalEngine.retrieveContext(
                workspaceRoot = tier4Root,
                query = "wave11_ok",
                maxContextChars = 2400,
                workspaceMemoryKey = IsolationTier.TIER_4_PYTHON_STORAGE.name,
            )
            assertTrue(bundle.citations.any { it.relativePath == "test_wave11_smoke.py" })
            assertTrue(bundle.excludedFiles.any { it.relativePath == ".env" })
            assertFalse(bundle.promptSafeContextBlock.contains("AIzaSyWave11SecretNeverLeak"))
        } finally {
            testScript.delete()
            secretEnv.delete()
            QazWorkspaceContextRetrievalEngine.clearUserMemory(IsolationTier.TIER_4_PYTHON_STORAGE.name)
        }
    }
}
