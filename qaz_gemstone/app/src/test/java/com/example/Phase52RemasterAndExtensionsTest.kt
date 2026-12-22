package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.QazCompanionResponder
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.AudioPackTheme
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.data.SafWorkspaceRepository
import com.example.qaz.engines.MediaPlayerUiState
import com.example.qaz.engines.QazMediaCodecProbe
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazSynthTrackRenderer
import com.example.qaz.engines.SynthRenderState
import com.example.qaz.engines.SynthesisGenre
import com.example.qaz.messenger.MessengerUiState
import com.example.qaz.messenger.QazMessengerStore
import com.example.qaz.model.IconPackStyle
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.VisualizerStyle
import com.example.qaz.terminal.AnsiTextParser
import com.example.qaz.ui.AndroidAppCoinTrayOverlay
import com.example.qaz.ui.DesktopShellScreen
import com.example.qaz.ui.MediaPlayerScreen
import com.example.qaz.ui.MessengerScreen
import com.example.qaz.ui.QazCoinIcon
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.ui.StitchReaperBootOverlay
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class Phase52RemasterAndExtensionsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    @Test
    fun synthTrackRendererProducesDistinctNonSilentPcmPerGenre() {
        val waveforms = SynthesisGenre.entries.map { genre ->
            val pcm = ShortArray(2048)
            val state = SynthRenderState()
            QazSynthTrackRenderer.renderChunk(
                genre = genre,
                baseFreqHz = 220.0,
                tempoBpm = 132,
                sampleRate = 22050,
                chunkFrames = pcm.size,
                speed = 1.0f,
                volume = 0.85f,
                eqBandsDb = listOf(2f, 1f, 0f, 1f, 2f),
                state = state,
                outPcm = pcm,
            )
            assertTrue("PCM for $genre should not be silent", pcm.any { it.toInt() != 0 })
            pcm.contentHashCode()
        }
        assertEquals(SynthesisGenre.entries.size, waveforms.distinct().size)
    }

    @Test
    fun audioEngineSynthesizesDistinctWaveformsForPhase52SoundEffects() {
        val effects = listOf(
            QazSoundEffect.COIN_TAP,
            QazSoundEffect.FOLDER_PAGE_FLIP,
            QazSoundEffect.COMPANION_CHIRP,
            QazSoundEffect.MESSAGE_CHIME,
        )
        val hashes = effects.map { eff ->
            val pcm = QazAudioEngine.synthesizePcm(eff, volume = 0.8f, theme = AudioPackTheme.CYBERDECK_COIN)
            assertTrue("$eff PCM should be non-empty", pcm.isNotEmpty())
            assertTrue("$eff PCM should contain non-zero samples", pcm.any { it.toInt() != 0 })
            pcm.contentHashCode()
        }
        assertEquals(effects.size, hashes.distinct().size)

        val retroCoin = QazAudioEngine.synthesizePcm(QazSoundEffect.COIN_TAP, 0.8f, AudioPackTheme.RETRO_8BIT)
        val crystalCoin = QazAudioEngine.synthesizePcm(QazSoundEffect.COIN_TAP, 0.8f, AudioPackTheme.CRYSTAL_GLASS)
        assertNotEquals(retroCoin.contentHashCode(), crystalCoin.contentHashCode())
    }

    @Test
    fun localLlmBridgeValidatesGgufHeaderAndRejectsBadOrTruncatedHeaders() {
        val validGguf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0x46554747) // "GGUF"
            putInt(3)
            putLong(42L)
            putLong(19L)
        }.array()
        val parsed = LocalLlmBridge.parseModelHeader(
            fileName = "qaz-mini-q4.gguf",
            headerBytes = validGguf,
            fileSizeBytes = 1024L * 1024L,
            sha256 = "abc123",
        )
        assertTrue(parsed.isValidHeader)
        assertEquals(OfflineModelFormat.GGUF, parsed.format)
        assertEquals(3, parsed.ggufVersion)
        assertEquals(42L, parsed.tensorCount)
        assertEquals(19L, parsed.kvCount)

        val badMagic = ByteArray(24) { 0x11 }
        val invalid = LocalLlmBridge.parseModelHeader("broken.gguf", badMagic, 1024L, "def")
        assertFalse(invalid.isValidHeader)

        val truncated = LocalLlmBridge.parseModelHeader("short.gguf", ByteArray(8), 8L, "ghi")
        assertFalse(truncated.isValidHeader)

        val (reply, _) = QazCompanionResponder.reply(
            prompt = "Check my local llm",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            manifest = parsed,
            ptyCount = 2,
            mountedCount = 1,
            trackTitle = "Neon Fuji Outrun",
        )
        assertTrue(reply.contains("qaz-mini-q4.gguf"))
    }

    @Test
    fun messengerStoreSeedsPersistsAndCreatesChannels() {
        QazMessengerStore.storeFile(context).delete()
        val seeded = QazMessengerStore.loadOrSeed(context)
        assertEquals(6, seeded.size)
        assertTrue(seeded.any { it.id == "ch_companion" })

        val updated = QazMessengerStore.appendMessage(
            channels = seeded,
            channelId = "ch_general",
            sender = "operator",
            body = "Verify Phase 5.2 build",
            emoticonId = "emo_dev",
            terminalSnippet = "qaz-codec",
        )
        val (withNewChannel, created) = QazMessengerStore.createChannel(
            channels = updated,
            rawName = "Rust Kernel",
            topic = "Local bridge experiments",
            isLinuxBridge = true,
        )
        assertEquals("#rust-kernel", created.name)
        QazMessengerStore.save(context, withNewChannel)

        val reloaded = QazMessengerStore.loadOrSeed(context)
        assertEquals(7, reloaded.size)
        assertTrue(reloaded.first { it.id == "ch_general" }.messages.any { it.terminalSnippet == "qaz-codec" })
    }

    @Test
    fun ansiTextParserAndBinaryDetectorHandleSgrAndNulBytes() {
        val annotated = AnsiTextParser.parseToAnnotatedString("\u001B[32mPASS\u001B[0m\n$ qaz-info")
        assertEquals("PASS\n$ qaz-info", annotated.text)
        assertTrue(annotated.spanStyles.any { it.item.color == QazEmerald })

        val binary = byteArrayOf(0x7F, 0x45, 0x4C, 0x46, 0x00, 0x01)
        assertTrue(SafWorkspaceRepository.isLikelyBinary(binary))
        assertFalse(SafWorkspaceRepository.isLikelyBinary("print('hello qaz')\n".toByteArray()))
    }

    @Test
    fun databaseSeedsMessengerAndCompanionDesktopApps() = kotlinx.coroutines.runBlocking {
        val db = QazDatabase.get(context)
        QazDatabase.seedDefaultsIfEmpty(db)
        val apps = db.desktopAppDao().getAllOnce()
        val ids = apps.map { it.appId }
        assertTrue(ids.contains("sys_messenger"))
        assertTrue(ids.contains("sys_qaz_companion"))
        val codecList = QazMediaCodecProbe.inspectDeviceCodecCodex()
        assertTrue(codecList.size >= 6)
    }

    @Test
    fun stitchReaperBootOverlayDismissesOnSkipTap() {
        var dismissed = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                StitchReaperBootOverlay(
                    onDismissBoot = { dismissed = true },
                    autoFinishMs = 60_000L,
                )
            }
        }
        composeTestRule.onNodeWithTag("stitchreaper_boot_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boot_skip_btn").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun vitaCoinIconTriggersSoundAndClickOnTap() {
        var coinSounds = 0
        var coinClicks = 0

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCoinIcon(
                    label = "Terminal",
                    iconKey = "terminal",
                    testTag = "test_coin_terminal",
                    onCoinSound = { coinSounds++ },
                    onClick = { coinClicks++ },
                )
            }
        }
        composeTestRule.onNodeWithTag("test_coin_terminal").assertIsDisplayed().performClick()
        assertEquals(1, coinSounds)
        assertEquals(1, coinClicks)
    }

    @Test
    fun desktopShellIsClutterFreeUntilWorkspaceOrAndroidTrayClicked() {
        var trayOpened = false
        val seededIcons = listOf(
            com.example.qaz.data.DesktopAppEntity(
                appId = "sys_terminal",
                name = "Terminal",
                subtitle = "PTY Shell",
                category = "SYSTEM",
                iconKey = "terminal",
                launchTarget = "TERMINAL",
                version = "1.0",
                sizeKb = 64,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 1,
            ),
            com.example.qaz.data.DesktopAppEntity(
                appId = "sys_messenger",
                name = "Messenger",
                subtitle = "Channels & Emotes",
                category = "SYSTEM",
                iconKey = "messenger",
                launchTarget = "MESSENGER",
                version = "5.2.0",
                sizeKb = 185,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 14,
            ),
        )
        val state = QazDesktopUiState(
            preferences = QazUserPreferences(iconPackStyle = IconPackStyle.VITA_HOLO.name),
            desktopIcons = seededIcons,
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                DesktopShellScreen(
                    state = state,
                    activeTier = IsolationTier.TIER_1_SANDBOX_ROOT,
                    onSelectTier = {},
                    onLaunchApp = {},
                    workspaceInitiallyExpanded = false,
                    onOpenAndroidTray = { trayOpened = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        // Workspace manager & Android tray overlay should stay hidden until tapped
        composeTestRule.onNodeWithTag("workspace_manager").assertDoesNotExist()
        composeTestRule.onNodeWithTag("android_apps_place_border").assertDoesNotExist()

        composeTestRule.onNodeWithTag("desktop_workspace_toggle_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("workspace_manager").assertIsDisplayed()

        // Collapse workspace drawer again so the desktop grid has full height in test viewport
        composeTestRule.onNodeWithTag("desktop_workspace_toggle_pill").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("desktop_android_tray_btn").performScrollTo().performClick()
        assertTrue(trayOpened)
    }

    @Test
    fun qazCompanionScreenDisplaysOfflineLlmBridgeCard() {
        var sentPrompt = ""
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = QazCompanionUiState(),
                    onSendPrompt = { sentPrompt = it },
                )
            }
        }
        composeTestRule.onNodeWithTag("qaz_companion_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_llm_bridge_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_import_llm_btn").assertIsDisplayed()
        assertEquals("", sentPrompt)
    }

    @Test
    fun androidAppCoinTrayDisplaysBuiltInCoins() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                AndroidAppCoinTrayOverlay(
                    allApps = emptyList(),
                    onLaunchTarget = { _, _ -> },
                    onOpenShortcutManager = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("android_app_coin_tray_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("android_tray_coin_android_mail").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun messengerScreenDisplaysChannelsAndEmotePack() {
        var sentChannelBody = ""
        composeTestRule.setContent {
            QazGemstoneTheme {
                MessengerScreen(
                    messengerState = MessengerUiState(
                        channels = QazMessengerStore.loadOrSeed(context),
                        activeChannelId = "ch_general",
                    ),
                    onSendMessage = { _, body, _, _ -> sentChannelBody = body },
                )
            }
        }
        composeTestRule.onNodeWithTag("messenger_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messenger_channel_ch_companion").performScrollTo().assertIsDisplayed()
        assertEquals("", sentChannelBody)
    }

    @Test
    fun mediaPlayerSupportsCodecCodexDialogAndHolographicRibbonVisualizer() {
        var state by mutableStateOf(
            MediaPlayerUiState(
                playlist = QazMediaEngine.defaultTracks(),
                codecCodex = QazMediaCodecProbe.inspectDeviceCodecCodex(),
            )
        )
        composeTestRule.setContent {
            QazGemstoneTheme {
                MediaPlayerScreen(
                    mediaState = state,
                    onTogglePlayPause = {},
                    onStop = {},
                    onPrevTrack = {},
                    onNextTrack = {},
                    onSelectTrack = {},
                    onSeekTo = {},
                    onSetVolume = {},
                    onSetSpeed = {},
                    onSetVisualizerStyle = { state = state.copy(visualizerStyle = it) },
                    onSetRepeatMode = {},
                    onToggleShuffle = {},
                    onApplyEqPreset = {},
                    onUpdateEqBand = { _, _ -> },
                    onToggleEqPanel = {},
                    onTogglePlaylistPanel = {},
                    onPickSafAudio = {},
                    onClearCustomTracks = {},
                    onOpenCodecCodex = { state = state.copy(codecDialogOpen = true) },
                    onCloseCodecCodex = { state = state.copy(codecDialogOpen = false) },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_menu_viz").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_viz_option_holographic_ribbon").performClick()
        composeTestRule.waitForIdle()
        assertEquals(VisualizerStyle.HOLOGRAPHIC_RIBBON, state.visualizerStyle)

        composeTestRule.onNodeWithTag("media_menu_codec").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_codec_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("SkullGems Codec Codex").assertIsDisplayed()
    }
}
