package com.example

import com.example.qaz.core.AudioPackTheme
import com.example.qaz.core.QazAudioBus
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.core.QazSoundPriority
import com.example.qaz.engines.QazDapSessionController
import com.example.qaz.engines.QazDapSessionState
import com.example.qaz.engines.QazDataClass
import com.example.qaz.engines.QazDatabaseSchemaAndRetentionCertifier
import com.example.qaz.engines.QazLspProtocolAdapter
import com.example.qaz.engines.QazPatchDiffAndUndoEngine
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave8AudioBankDbSchemaAndVimLspDapTest {

    @Test
    fun authoredStereoSoundBankCoversAllEffectsWithValidProfilesAnd44kStereoPcm() {
        val profiles = QazAudioEngine.allCueProfiles()
        assertEquals(QazSoundEffect.entries.size, profiles.size)
        profiles.forEach { profile ->
            assertTrue("Cooldown must be positive for ${profile.effect}", profile.cooldownMs > 0L)
            assertTrue("Duration must be positive for ${profile.effect}", profile.estimatedDurationMs > 0L)
            assertTrue("Stereo pan out of bounds for ${profile.effect}", profile.stereoPan in -1f..1f)
            assertTrue("Harmonic profile blank for ${profile.effect}", profile.harmonicProfile.isNotBlank())
        }

        val mono = QazAudioEngine.synthesizePcm(QazSoundEffect.BOOT_CHIME, 0.7f, AudioPackTheme.CYBERDECK_COIN)
        val stereo = QazAudioEngine.synthesizeStereoAuthoredPcm(QazSoundEffect.BOOT_CHIME, 0.7f, AudioPackTheme.CYBERDECK_COIN)
        assertEquals(mono.size * 4, stereo.size)
        assertEquals(0, stereo.size % 2)
        assertTrue("Stereo PCM RMS must be audible", QazAudioEngine.computeRmsNormalized(stereo) > 0.02)
    }

    @Test
    fun audioPolicyEnforcesPerEventCooldownVoiceBudgetPriorityPreemptionAndBusIsolation() {
        val engine = QazAudioEngine(context = null)
        try {
            val t0 = 10_000L
            // Per-event cooldown enforcement (ERROR_BLIP has 140ms cooldown)
            val firstErr = engine.playWithPolicy(QazSoundEffect.ERROR_BLIP, nowMs = t0)
            assertTrue(firstErr.allowed)
            assertTrue(firstErr.shouldDuckMusic)
            assertEquals(QazSoundPriority.CRITICAL, firstErr.priority)

            val spamErr = engine.playWithPolicy(QazSoundEffect.ERROR_BLIP, nowMs = t0 + 80L)
            assertFalse("Second ERROR_BLIP within 140ms cooldown must be blocked", spamErr.allowed)
            assertTrue(spamErr.reason.startsWith("COOLDOWN_"))

            val allowedAfterCooldown = engine.playWithPolicy(QazSoundEffect.ERROR_BLIP, nowMs = t0 + 200L)
            assertTrue(allowedAfterCooldown.allowed)

            // Fill all 4 concurrent voice slots with LOW/NORMAL effects at t1
            engine.clearActiveVoices()
            val t1 = 20_000L
            assertTrue(engine.playWithPolicy(QazSoundEffect.COIN_TAP, nowMs = t1).allowed)
            assertTrue(engine.playWithPolicy(QazSoundEffect.DRAG_DROP, nowMs = t1 + 1).allowed)
            assertTrue(engine.playWithPolicy(QazSoundEffect.FOLDER_PAGE_FLIP, nowMs = t1 + 2).allowed)
            assertTrue(engine.playWithPolicy(QazSoundEffect.TERMINAL_FOCUS, nowMs = t1 + 3).allowed)
            assertEquals(QazAudioEngine.MAX_CONCURRENT_VOICES, engine.activeVoiceSnapshot(t1 + 4).size)

            // CRITICAL cue preempts a LOW active voice
            assertTrue(engine.canPreempt(QazSoundEffect.BOOT_CHIME, nowMs = t1 + 5))
            val criticalDecision = engine.playWithPolicy(QazSoundEffect.BOOT_CHIME, nowMs = t1 + 5, bypassDebounce = true)
            assertTrue(criticalDecision.allowed)
            assertNotNull("CRITICAL cue must report preempted lower-priority effect", criticalDecision.preemptedEffect)

            // Now fill all 4 slots with HIGH/CRITICAL cues -> LOW cue must be denied!
            engine.clearActiveVoices()
            val t2 = 30_000L
            assertTrue(engine.playWithPolicy(QazSoundEffect.BOOT_CHIME, nowMs = t2, bypassDebounce = true).allowed)
            assertTrue(engine.playWithPolicy(QazSoundEffect.ERROR_BLIP, nowMs = t2 + 1, bypassDebounce = true).allowed)
            assertTrue(engine.playWithPolicy(QazSoundEffect.MODEL_READY, nowMs = t2 + 2, bypassDebounce = true).allowed)
            assertTrue(engine.playWithPolicy(QazSoundEffect.COMPANION_CHIRP, nowMs = t2 + 3, bypassDebounce = true).allowed)

            assertFalse(engine.canPreempt(QazSoundEffect.COIN_TAP, nowMs = t2 + 4))
            val lowDenied = engine.playWithPolicy(QazSoundEffect.COIN_TAP, nowMs = t2 + 4, bypassDebounce = true)
            assertFalse(lowDenied.allowed)
            assertEquals("VOICE_BUDGET_PRIORITY_DENIED", lowDenied.reason)

            // Muting UI_CUES never affects MUSIC bus effective gain
            val isolatedEngine = QazAudioEngine(context = null)
            try {
                isolatedEngine.setBusMuted(QazAudioBus.UI_CUES, true)
                assertEquals(1.0f, isolatedEngine.effectiveGainFor(QazAudioBus.MUSIC), 0.001f)
                val mutedUi = isolatedEngine.evaluatePlayPolicy(QazSoundEffect.COIN_TAP, nowMs = t2 + 500, bypassDebounce = true)
                assertFalse(mutedUi.allowed)
                assertEquals("BUS_MUTED_UI_CUES", mutedUi.reason)
            } finally {
                isolatedEngine.shutdown()
            }
        } finally {
            engine.shutdown()
        }
    }

    @Test
    fun roomSchemaSnapshotMigrationCertifierAndEphemeralCachePurgeWorkEndToEnd() {
        val report = QazDatabaseSchemaAndRetentionCertifier.certifySchemaAndRetention()
        assertTrue("DB schema certification must pass", report.passed)
        assertEquals(2, report.schemaVersion)
        assertEquals(5, report.tableCount)
        assertTrue(report.migration1To2Verified)
        assertTrue(report.destructiveMigrationProhibited)
        assertTrue(report.secretsIsolatedFromPlaintextTables)
        assertTrue(report.allDataClassesGoverned)
        assertEquals(64, report.schemaSha256Hex.length)
        assertEquals(report.schemaSha256Hex, QazDatabaseSchemaAndRetentionCertifier.schemaFingerprintSha256())

        val tempDir = createTempDirectory("qaz_db_cert_").toFile()
        try {
            val exported = QazDatabaseSchemaAndRetentionCertifier.writeSchemaSnapshotFile(tempDir).getOrThrow()
            assertTrue(exported.exists())
            val parsed = JSONObject(exported.readText(Charsets.UTF_8))
            assertEquals(2, parsed.getInt("schemaVersion"))
            assertEquals(5, parsed.getJSONArray("tables").length())
            assertEquals(QazDataClass.entries.size, parsed.getJSONArray("dataClasses").length())

            // Create ephemeral cache files alongside protected DB/backup/schema files
            File(tempDir, "qaz_gemstone_workspace.db").writeText("sqlite-header")
            File(tempDir, "workspace.qazbackup").writeText("backup-header")
            File(tempDir, "pcm_render_01.tmp").writeText("0123456789")
            File(tempDir, "lint_index.cache").writeText("abcdef")

            val purge = QazDatabaseSchemaAndRetentionCertifier.purgeEphemeralCaches(tempDir)
            assertEquals(2, purge.deletedFiles)
            assertEquals(16L, purge.reclaimedBytes)
            assertEquals(3, purge.preservedProtectedPaths)
            assertTrue(File(tempDir, "qaz_gemstone_workspace.db").exists())
            assertTrue(File(tempDir, "workspace.qazbackup").exists())
            assertTrue(exported.exists())
            assertFalse(File(tempDir, "pcm_render_01.tmp").exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun vimDrawerLspDapAndUnifiedDiffWorkflowSucceedsEndToEnd() {
        val baseline = """
            x = 10
            y = x + 5
            print(y)
        """.trimIndent()
        val edited = """
            def broken_fn()
            x = 10
            y = x + 7
            print(y)
        """.trimIndent()

        // LSP diagnostics & honest runtime notice
        val lsp = QazLspProtocolAdapter()
        val init = lsp.initialize("workspace://qaz")
        assertTrue(init.runtimeTruthNotice.contains("not bundled"))
        lsp.didOpen("file:///main.py", "python", edited)
        val diags = lsp.diagnostics("file:///main.py")
        assertTrue("Expected PY001 missing colon diagnostic", diags.any { it.code == "PY001" })

        // DAP stopOnEntry, breakpoint, stepOver & console output on baseline valid script
        val dap = QazDapSessionController()
        val launched = dap.launch("main.py", baseline, stopOnEntry = true)
        assertEquals(QazDapSessionState.PAUSED_STEP, launched.state)
        assertEquals(1, launched.currentLine)
        val afterStep1 = dap.stepOver()
        assertEquals("10", afterStep1.localVariables.firstOrNull { it.name == "x" }?.value)
        val afterContinue = dap.continueExecution()
        assertEquals(QazDapSessionState.TERMINATED, afterContinue.state)
        assertEquals(listOf("15"), afterContinue.consoleOutput)

        // Unified diff vs baseline
        val (diff, added, removed) = QazPatchDiffAndUndoEngine.buildUnifiedDiff("main.py", baseline, edited)
        assertTrue(added > 0)
        assertTrue(removed > 0)
        assertTrue(diff.contains("+def broken_fn()"))
        val (_, cleanAdded, cleanRemoved) = QazPatchDiffAndUndoEngine.buildUnifiedDiff("main.py", baseline, baseline)
        assertEquals(0, cleanAdded)
        assertEquals(0, cleanRemoved)
    }
}
