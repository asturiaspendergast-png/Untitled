package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazHiddenGemsCampaignAndHangarEngine
import com.example.qaz.companion.QazOcarinaLoopAndScaleEngine
import com.example.qaz.companion.QazOcarinaSynthPatch
import com.example.qaz.companion.QazOcarinaTrainerScale
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazSkullGemsEqAndPlaylistEngine
import com.example.qaz.engines.QazSpectrumThermalTier
import com.example.qaz.engines.X11ServerState
import com.example.qaz.messenger.QazMessengerEncryptedVaultEngine
import com.example.qaz.messenger.QazVaultChannelTemplate
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEra3CreativeStudiosCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Era III Part 2 (Qphase 26–32) Verification Suite (Completes Era III 100%):
 * - Qphase 26: Bubble Ocarina Multi-Track Loop Recorder & Synth Patch Bank (Touch-Only, 0 raw audio)
 * - Qphase 27: Bubble Ocarina Scale Trainer & Offline Pattern Exporter
 * - Qphase 28: Hidden GEMS Arcade Multi-Stage Campaign & Wave Director (Isolated from real desktop apps)
 * - Qphase 29: Hidden GEMS Ship Hangar Cosmetic 4K Atlas Unlocks (Offline GEM Ledger)
 * - Qphase 30: SkullGems 10-Band Parametric EQ & Thermal-Throttled Spectrum Governor
 * - Qphase 31: SkullGems Smart Offline Playlist Builder (.m3u + .qazpl.json + Resume Position)
 * - Qphase 32: QAZ Messenger AES-256-GCM Encrypted Local Notes Vault & Structured Templates
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase26To32Era3CreativeStudiosTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).mkdirs()
        QazOcarinaLoopAndScaleEngine.clearSession()
        QazOcarinaLoopAndScaleEngine.resetScaleTrainer()
        QazHiddenGemsCampaignAndHangarEngine.resetForTest(context)
        QazSkullGemsEqAndPlaylistEngine.resetForTest(context)
        QazMessengerEncryptedVaultEngine.clearVaultForTest(context)
    }

    private fun evalTerminal(cmd: String) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = cmd,
        activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        engineLabel = "QAZ-Test",
        x11State = X11ServerState(),
        bridgeStatus = BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "QAZ Rootless SH",
            detail = "Rootless app-UID sandbox",
        ),
        allApps = emptyList(),
        plugins = emptyList(),
        volumeMounts = emptyList(),
    )

    @Test
    fun qphase26And27OcarinaMultiTrackLoopRecorderAndScaleTrainerPersistZeroRawAudio() {
        assertNotNull(QazCommandRegistry.find("qaz-ocarina-studio"))

        QazOcarinaLoopAndScaleEngine.selectTrackAndPatch(1, QazOcarinaSynthPatch.CRYSTAL_GLASS)
        QazOcarinaLoopAndScaleEngine.recordTouchNote("C5", 523.25f, trackIndex = 1, stepIndex = 0)
        QazOcarinaLoopAndScaleEngine.recordTouchNote("E5", 659.25f, trackIndex = 2, stepIndex = 2)
        val savedFile = QazOcarinaLoopAndScaleEngine.saveLoopJson(context)
        assertTrue(savedFile.isFile)
        assertTrue(savedFile.name.endsWith(".qazloop.json"))

        val reloaded = QazOcarinaLoopAndScaleEngine.loadLoopJson(savedFile)
        assertNotNull(reloaded)
        assertEquals(2, reloaded!!.events.size)
        assertTrue(reloaded.touchOnlyNoMicVerified)
        assertEquals(0, reloaded.rawAudioFilesPersisted)

        val hit = QazOcarinaLoopAndScaleEngine.evaluateScaleStep(QazOcarinaTrainerScale.MAJOR_PENTATONIC, "C5", 523.25f)
        assertTrue(hit.hit)
        assertEquals(1, hit.streakCount)
        assertEquals(100, hit.accuracyPct)

        val patternFile = QazOcarinaLoopAndScaleEngine.exportScaleAndLoopPattern(context, QazOcarinaTrainerScale.MAJOR_PENTATONIC)
        assertTrue(patternFile.isFile)
        assertTrue(patternFile.readText().contains("0 raw audio files"))

        val cli = evalTerminal("qaz-ocarina-studio status")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("Raw Audio Persisted=0"))
    }

    @Test
    fun qphase28And29HiddenGemsCampaignAndHangarUnlockCosmeticsWithoutTouchingMascotStyle() {
        assertNotNull(QazCommandRegistry.find("qaz-campaign"))

        // Lock Mascot Style to Gearpunk before equipping Bubble Ship
        QazIconAtlasPackCoordinator.setGlobalMascotStyle(context, "05_QAZ_MASCOT_STYLE_VARIANTS_25_04", "Gearpunk")

        val afterClear = QazHiddenGemsCampaignAndHangarEngine.recordStageClear(context, stageNumber = 1, scoreEarned = 2400)
        assertEquals(1, afterClear.highestClearedStage)
        assertEquals(2, afterClear.currentStage)
        assertEquals(200, afterClear.offlineGemBalance) // 120 starting + 80 stage 1 reward
        assertFalse(afterClear.touchesRealDesktopApps)

        val equipRes = QazHiddenGemsCampaignAndHangarEngine.unlockAndEquipCosmetic(context, "ship_fighter")
        assertTrue(equipRes.isSuccess)
        assertEquals(100, equipRes.getOrThrow().offlineGemBalance)
        assertEquals("ship_fighter", equipRes.getOrThrow().equippedShipUnlockId)
        assertEquals(
            "05_QAZ_MASCOT_STYLE_VARIANTS_25_04",
            QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.value.selectedMascotStyleAssetId,
        )

        // Expensive ship fails cleanly if GEM balance is insufficient
        val tooExpensive = QazHiddenGemsCampaignAndHangarEngine.unlockAndEquipCosmetic(context, "ship_phoenix")
        assertTrue(tooExpensive.isFailure)

        val cli = evalTerminal("qaz-campaign status")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("IsolatedApps=true"))
    }

    @Test
    fun qphase30And31SkullGems10BandEqThermalGovernorAndOfflineM3uPlaylistPersistCleanly() {
        assertNotNull(QazCommandRegistry.find("qaz-eq"))

        val bass = QazSkullGemsEqAndPlaylistEngine.applyPreset(context, "vocal_clarity")
        assertEquals("vocal_clarity", bass.activeEqPresetId)
        assertEquals(10, bass.bandGainsDb.size)

        QazSkullGemsEqAndPlaylistEngine.setBandGain(context, 0, 6.5f)
        val savedCustom = QazSkullGemsEqAndPlaylistEngine.saveCustomPreset(context, "Midnight Sub")
        assertEquals(1, savedCustom.customPresets.size)

        val throttled = QazSkullGemsEqAndPlaylistEngine.setSpectrumThermalTier(context, QazSpectrumThermalTier.SEVERE)
        assertEquals(0, throttled.spectrumThermalTier.fpsCap)

        QazSkullGemsEqAndPlaylistEngine.addTrackToQueue(context, "Cyber Glass Overture", "L4/music/overture.wav", 215_000L)
        QazSkullGemsEqAndPlaylistEngine.toggleFavoriteTrack(context, "trk_1")
        QazSkullGemsEqAndPlaylistEngine.updateResumePosition(context, 0, 42_500L)

        val (m3u, json) = QazSkullGemsEqAndPlaylistEngine.exportPlaylistM3uAndJson(context, "Late Night Mix")
        assertTrue(m3u.isFile && m3u.readText().contains("#EXTM3U"))
        assertTrue(m3u.readText().contains("Cyber Glass Overture"))
        assertTrue(json.isFile && json.readText().contains("\"resumePositionMs\": 42500"))

        val reloaded = QazSkullGemsEqAndPlaylistEngine.loadEqAndQueueState(context)
        assertEquals(42_500L, reloaded.queue.resumePositionMs)
        assertTrue(reloaded.queue.tracks.first().favorite)

        val cli = evalTerminal("qaz-eq status")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("10-BAND PARAMETRIC EQ"))
    }

    @Test
    fun qphase32MessengerEncryptedVaultUsesRealAesGcmAndRejectsWrongPassphrase() {
        assertNotNull(QazCommandRegistry.find("qaz-vault"))

        val secretBody = "QAZ AES-256-GCM zero-trust engineering secret #9941"
        val added = QazMessengerEncryptedVaultEngine.addEncryptedNote(
            context = context,
            passphrase = "strong-pass-2026",
            channelTitle = "Incident Postmortem",
            body = secretBody,
            template = QazVaultChannelTemplate.INCIDENT_POSTMORTEM,
        )
        assertTrue(added.isSuccess)
        val noteId = added.getOrThrow().noteId

        // Plaintext MUST NOT appear on disk in Tier 1 encrypted JSON
        val rawVaultFile = java.io.File(
            QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT),
            "messenger/encrypted_vault.qazv1.json",
        )
        assertTrue(rawVaultFile.isFile)
        assertFalse(rawVaultFile.readText().contains("secret #9941"))

        // Correct passphrase decrypts cleanly
        val ok = QazMessengerEncryptedVaultEngine.decryptNote(context, noteId, "strong-pass-2026")
        assertTrue(ok.isSuccess)
        assertEquals(secretBody, ok.getOrThrow().body)

        // Wrong passphrase fails GCM authentication tag verification
        val bad = QazMessengerEncryptedVaultEngine.decryptNote(context, noteId, "wrong-passphrase")
        assertTrue(bad.isFailure)

        // Markdown export succeeds to Tier 3
        val exported = QazMessengerEncryptedVaultEngine.exportDecryptedMarkdown(context, noteId, "strong-pass-2026")
        assertTrue(exported.isSuccess)
        assertTrue(exported.getOrThrow().readText().contains(secretBody))

        val cli = evalTerminal("qaz-vault list")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("AES-256-GCM"))

        // Era I (10) + Era II (10) + Era III (12) + Step 50 (1) = 33 completed phases!
        assertTrue(QazPhaseMasterplanCatalog.completedQphaseCount() >= 33)
    }

    @Test
    fun qphase26To32ComposeCreativeStudiosCardDrivesAllFourStudioTabs() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazEra3CreativeStudiosCard()
            }
        }

        // Tab 0: Q26–27 Bubble Ocarina Loop Recorder & Scale Trainer
        composeTestRule.onNodeWithTag("era3_creative_studios_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era3_ocarina_record_btn").performClick()
        composeTestRule.onNodeWithTag("era3_ocarina_save_btn").performClick()
        composeTestRule.onNodeWithTag("era3_ocarina_status").assertIsDisplayed()

        // Tab 1: Q28–29 Hidden GEMS Campaign & Ship Hangar
        composeTestRule.onNodeWithTag("era3_creative_tab_1").performClick()
        composeTestRule.onNodeWithTag("era3_campaign_clear_btn").performClick()
        composeTestRule.onNodeWithTag("era3_hangar_equip_btn").performClick()
        composeTestRule.onNodeWithTag("era3_campaign_summary").assertIsDisplayed()

        // Tab 2: Q30–31 SkullGems 10-Band EQ & Offline Playlist
        composeTestRule.onNodeWithTag("era3_creative_tab_2").performClick()
        composeTestRule.onNodeWithTag("era3_eq_preset_vocal_clarity").performClick()
        composeTestRule.onNodeWithTag("era3_playlist_export_btn").performClick()
        composeTestRule.onNodeWithTag("era3_skullgems_status").assertIsDisplayed()

        // Tab 3: Q32 Encrypted Messenger Vault
        composeTestRule.onNodeWithTag("era3_creative_tab_3").performClick()
        composeTestRule.onNodeWithTag("era3_vault_encrypt_btn").performClick()
        composeTestRule.onNodeWithTag("era3_vault_export_btn").performClick()
        composeTestRule.onNodeWithTag("era3_vault_status").assertIsDisplayed()
    }
}
