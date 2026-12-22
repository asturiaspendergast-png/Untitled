package com.example

import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.core.QazAudioBus
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.engines.QazIdeToolchainAndTestRunner
import com.example.qaz.engines.QazTestCaseStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave10ThreatModelTestExplorerAndDesktopParityTest {

    @Test
    fun ideToolchainMatrixIsHonestAndSupportsDiscoveryPlusRerunFailed() {
        val matrix = QazIdeToolchainAndTestRunner.languageCapabilityMatrix()
        assertEquals(5, matrix.size)
        assertTrue(matrix.all { it.platformDisclosure.isNotBlank() })
        assertTrue("No bundled language claims an unshipped LSP server", matrix.none { it.hasLspServer })
        assertTrue("No bundled language claims an unshipped DAP debugger", matrix.none { it.hasDapDebugger })

        val root = createTempDirectory("qaz_wave10_ide_").toFile()
        try {
            File(root, "test_math.py").writeText(
                """
                x = 2 + 2
                print("ok", x)
                """.trimIndent(),
            )
            File(root, "valid.json").writeText("""{"status":"ok","version":31}""")
            File(root, "broken.json").writeText("""{"status": broken_json""")

            val fullReport = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(root)
            assertEquals(4, fullReport.totalDiscovered) // test_math.py, valid.json, broken.json, security::static_hardening
            assertEquals(3, fullReport.passedCount)
            assertEquals(1, fullReport.failedCount)
            val failedTargets = fullReport.results
                .filter { it.status == QazTestCaseStatus.FAILED && it.filePath != "." }
                .map { it.filePath }
                .toSet()
            assertEquals(setOf("broken.json"), failedTargets)

            // Fix broken.json and re-run only the previously failed target
            File(root, "broken.json").writeText("""{"status":"fixed"}""")
            val rerunReport = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(
                workspaceRoot = root,
                selectedRelativePaths = failedTargets,
            )
            assertEquals(0, rerunReport.failedCount)
            assertTrue(rerunReport.results.any { it.filePath == "broken.json" && it.status == QazTestCaseStatus.PASSED })
            assertFalse("Unselected passing test_math.py should not rerun during targeted rerun-failed", rerunReport.results.any { it.filePath == "test_math.py" })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun audioPolicyEngineSupportsBusGainAdjustmentAndAuthoredCuePreviews() {
        val engine = QazAudioEngine()
        engine.setBusGain(QazAudioBus.UI_CUES, 0.75f)
        engine.setBusMuted(QazAudioBus.UI_CUES, false)
        assertEquals(0.75f, engine.effectiveGainFor(QazAudioBus.UI_CUES), 0.001f)

        val saveDecision = engine.playWithPolicy(QazSoundEffect.FILE_SAVE, bypassDebounce = true)
        assertTrue("Authored FILE_SAVE cue preview should play when UI_CUES is unmuted", saveDecision.allowed)

        engine.setBusMuted(QazAudioBus.UI_CUES, true)
        val mutedDecision = engine.playWithPolicy(QazSoundEffect.FILE_SAVE, bypassDebounce = true)
        assertFalse("Muted UI_CUES bus must suppress cue playback", mutedDecision.allowed)
        engine.stopActive()
    }

    @Test
    fun threatModelDocCoversAllNineSurfacesAndCapabilityTruthHasNoUnverifiedL4Claims() {
        assertFalse(QazCapabilityTruthRegistry.hasUnverifiedL4Claims())

        val candidates = listOf(
            File("docs/THREAT_MODEL.md"),
            File("../docs/THREAT_MODEL.md"),
        )
        val threatModelFile = candidates.firstOrNull { it.isFile }
        assertTrue("docs/THREAT_MODEL.md must exist in repository root", threatModelFile != null)
        val text = threatModelFile!!.readText()
        listOf(
            "## 1. AI Tool Calls & Prompt Injection",
            "## 2. Plugins & Dynamic Code Execution",
            "## 3. Package Installation & Supply Chain",
            "## 4. Rootless Linux Userland & Terminal Execution",
            "## 5. File Providers, Workspaces & Inbound Intents",
            "## 6. Keyboard, Clipboard & Input Privacy",
            "## 7. Media URIs & Audio Pipeline",
            "## 8. Model Downloads, Native Builds & Provenance",
            "## 9. Update Channels, Release Integrity & Key Continuity",
        ).forEach { heading ->
            assertTrue("Missing threat model section: $heading", text.contains(heading))
        }
    }
}
