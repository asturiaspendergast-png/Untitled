package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.QazCompanionResponder
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.engines.MediaTrack
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazSynthTrackRenderer
import com.example.qaz.engines.SynthRenderState
import com.example.qaz.engines.SynthesisGenre
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.AppCategory
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.VisualizerStyle
import com.example.qaz.telemetry.DeviceIdentityInfo
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.NetworkConnectivitySnapshot
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.StorageMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.terminal.AnsiTextParser
import com.example.qaz.ui.MediaPlayerScreen
import com.example.qaz.ui.QazCoinIcon
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.ui.QazTrashManagerDialog
import com.example.qaz.ui.SystemStatusAndToolsCard
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazCompanionCoordinator
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase63RemasterThemesAiMusicTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
        LocalLlmBridge.clearManifest(context)
    }

    @Test
    fun terminalColorThemesBuiltinsAndUiControlsWork() {
        assertEquals(TerminalColorTheme.MATRIX_PHOSPHOR, TerminalColorTheme.fromNameOrDefault("matrix_phosphor"))
        assertEquals(TerminalColorTheme.NEON_DISTRICT, TerminalColorTheme.fromNameOrDefault("does-not-exist"))

        val styled = AnsiTextParser.parseToAnnotatedString(
            raw = "$ qaz-theme list\n[Theme: Amber VT100]",
            theme = TerminalColorTheme.AMBER_VT100,
        )
        assertTrue(styled.spanStyles.isNotEmpty())

        val x11 = X11ServerState()
        val bridge = ManagedBridgeAdapter.inspectStatus(false)
        val tier = IsolationTier.TIER_3_DEV_WORKFLOW

        val mk = QazTerminalBuiltins.evaluate(context, "mkdir phase63_box", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(mk.handled)
        val cd = QazTerminalBuiltins.evaluate(context, "cd phase63_box", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.UpdateCwd("phase63_box"), cd.action)

        val echo = QazTerminalBuiltins.evaluate(context, "echo neon_ok > hello.txt", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList(), relativeCwd = "phase63_box")
        assertTrue(echo.handled)
        val cat = QazTerminalBuiltins.evaluate(context, "cat hello.txt", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList(), relativeCwd = "phase63_box")
        assertTrue(cat.output.contains("neon_ok"))
        val find = QazTerminalBuiltins.evaluate(context, "find hello", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(find.output.contains("phase63_box/hello.txt"))
        val tree = QazTerminalBuiltins.evaluate(context, "tree", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(tree.output.contains("hello.txt"))

        val aliasOut = QazTerminalBuiltins.evaluate(context, "alias ll=ls -l", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.SetAlias("ll", "ls -l"), aliasOut.action)
        val expanded = QazTerminalBuiltins.evaluate(context, "ll", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList(), aliases = mapOf("ll" to "ls -l"))
        assertTrue(expanded.handled)
        assertTrue(expanded.output.contains("phase63_box"))

        val themeSet = QazTerminalBuiltins.evaluate(context, "qaz-theme set dracula_violet", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.SwitchTerminalTheme(TerminalColorTheme.DRACULA_VIOLET), themeSet.action)

        QazTerminalBuiltins.evaluate(context, "rm phase63_box/hello.txt", tier, "QAZ SH", x11, bridge, emptyList(), emptyList(), emptyList())
        IsolationPolicyGuard.deleteEntry(context, tier, "phase63_box")

        var selectedTheme = TerminalColorTheme.NEON_DISTRICT
        var fontSizeDelta = 0
        val tab = TerminalTabUiState("t1", "Shell 1", tier, "phase63_box", "READY", "Rootless SH", "$ pwd\n~/phase63_box")
        composeTestRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(tab),
                    activeTabId = "t1",
                    fontSizeSp = 13,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { _, _ -> },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                    colorTheme = selectedTheme,
                    onSelectColorTheme = { selectedTheme = it },
                    onAdjustFontSize = { fontSizeDelta += it },
                )
            }
        }
        composeTestRule.onNodeWithTag("terminal_font_inc").performClick()
        assertEquals(1, fontSizeDelta)
        composeTestRule.onNodeWithTag("terminal_font_dec").performClick()
        assertEquals(0, fontSizeDelta)
        composeTestRule.onNodeWithTag("terminal_theme_btn").performClick()
        composeTestRule.onNodeWithTag("terminal_theme_item_matrix_phosphor").performClick()
        assertEquals(TerminalColorTheme.MATRIX_PHOSPHOR, selectedTheme)
    }

    @Test
    fun companionCustomRulesSlashCommandsAndClearChatWork() {
        val ruleOutcome = QazCompanionCoordinator.saveCustomRule(
            context = context,
            matchKeyword = "overclock",
            replyText = "Zero-root policy enforces safe app-local power profiles only.",
            customSystemPrompt = "Respond concisely as QAZ cyberdeck operator.",
            currentState = QazCompanionUiState(),
        )
        assertTrue(ruleOutcome.success)
        assertNotNull(ruleOutcome.nextCompanionState.loadedManifest)
        assertEquals(
            "Zero-root policy enforces safe app-local power profiles only.",
            LocalLlmBridge.evaluateImportedJsonReply(context, ruleOutcome.nextCompanionState.loadedManifest, "can you overclock cpu?"),
        )

        val (helpReply, _) = QazCompanionResponder.reply(
            prompt = "/help",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            manifest = ruleOutcome.nextCompanionState.loadedManifest,
            ptyCount = 1,
            mountedCount = 0,
            trackTitle = null,
        )
        assertTrue(helpReply.contains("/status"))
        assertTrue(helpReply.contains("/clear"))

        var cleared = false
        var updatedUrl = ""
        var savedMatch = ""
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = ruleOutcome.nextCompanionState,
                    onUpdateLocalServerUrl = { updatedUrl = it },
                    onSaveCustomRule = { m, _, _ -> savedMatch = m },
                    onClearChat = { cleared = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("companion_clear_chat_btn").performClick()
        assertTrue(cleared)

        composeTestRule.onNodeWithTag("companion_server_url_input").performTextReplacement("http://127.0.0.1:8080")
        composeTestRule.onNodeWithTag("companion_apply_url_btn").performClick()
        assertEquals("http://127.0.0.1:8080", updatedUrl)

        composeTestRule.onNodeWithTag("companion_rule_toggle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("companion_rule_match_input").performScrollTo().performTextInput("gemstone")
        composeTestRule.onNodeWithTag("companion_rule_reply_input").performScrollTo().performTextInput("Refraction matrices nominal.")
        composeTestRule.onNodeWithTag("companion_rule_save_btn").performScrollTo().performClick()
        assertEquals("gemstone", savedMatch)
    }

    @Test
    fun skullGemsDspBassReverbAbLoopSleepAndQueueReorderWork() {
        val dryPcm = ShortArray(512)
        QazSynthTrackRenderer.renderChunk(
            genre = SynthesisGenre.SYNTHWAVE_OUTRUN,
            baseFreqHz = 110.0,
            tempoBpm = 118,
            sampleRate = 22050,
            chunkFrames = 512,
            speed = 1.0f,
            volume = 0.8f,
            eqBandsDb = listOf(0f, 0f, 0f, 0f, 0f),
            state = SynthRenderState(),
            outPcm = dryPcm,
            bassBoost = 0f,
            reverbMix = 0f,
        )
        val wetPcm = ShortArray(512)
        QazSynthTrackRenderer.renderChunk(
            genre = SynthesisGenre.SYNTHWAVE_OUTRUN,
            baseFreqHz = 110.0,
            tempoBpm = 118,
            sampleRate = 22050,
            chunkFrames = 512,
            speed = 1.0f,
            volume = 0.8f,
            eqBandsDb = listOf(0f, 0f, 0f, 0f, 0f),
            state = SynthRenderState(),
            outPcm = wetPcm,
            bassBoost = 0.85f,
            reverbMix = 0.65f,
        )
        val deltaEnergy = dryPcm.indices.sumOf { i -> abs(wetPcm[i] - dryPcm[i]).toLong() }
        assertTrue("Bass+Reverb DSP should measurably alter PCM samples", deltaEnergy > 1000L)

        val engine = QazMediaEngine(context)
        try {
            engine.seekTo(12f)
            engine.markLoopA()
            engine.seekTo(28f)
            engine.markLoopB()
            assertEquals(12f, engine.state.value.loopA)
            assertEquals(28f, engine.state.value.loopB)
            engine.clearAbLoop()
            assertEquals(null, engine.state.value.loopA)

            engine.setSleepTimerMinutes(10)
            assertEquals(600, engine.state.value.sleepRemainingSec)
            engine.setSleepTimerMinutes(null)
            assertEquals(null, engine.state.value.sleepRemainingSec)

            val firstTitle = engine.state.value.playlist.first().title
            val secondTitle = engine.state.value.playlist[1].title
            engine.moveTrack(0, 1)
            assertEquals(secondTitle, engine.state.value.playlist.first().title)
            assertEquals(firstTitle, engine.state.value.playlist[1].title)

            engine.setVisualizerStyle(VisualizerStyle.NEON_MATRIX)
            assertEquals(VisualizerStyle.NEON_MATRIX, engine.state.value.visualizerStyle)
        } finally {
            engine.shutdown()
        }

        var markACalled = false
        var movedUpIdx = -1
        composeTestRule.setContent {
            QazGemstoneTheme {
                MediaPlayerScreen(
                    mediaState = com.example.qaz.engines.MediaPlayerUiState(
                        playlist = listOf(
                            MediaTrack("t1", "Alpha Track", "QAZ", "Neon", 120, "PCM-Synth", 110.0, 118, genre = SynthesisGenre.SYNTHWAVE_OUTRUN),
                            MediaTrack("t2", "Beta Track", "QAZ", "Neon", 120, "PCM-Synth", 92.5, 86, genre = SynthesisGenre.LOFI_CHILLHOP),
                        ),
                        eqExpanded = true,
                        playlistExpanded = true,
                        visualizerStyle = VisualizerStyle.NEON_MATRIX,
                    ),
                    onTogglePlayPause = {},
                    onStop = {},
                    onPrevTrack = {},
                    onNextTrack = {},
                    onSelectTrack = {},
                    onSeekTo = {},
                    onSetVolume = {},
                    onSetSpeed = {},
                    onSetVisualizerStyle = {},
                    onSetRepeatMode = {},
                    onToggleShuffle = {},
                    onApplyEqPreset = {},
                    onUpdateEqBand = { _, _ -> },
                    onToggleEqPanel = {},
                    onTogglePlaylistPanel = {},
                    onPickSafAudio = {},
                    onClearCustomTracks = {},
                    onMarkLoopA = { markACalled = true },
                    onMoveTrack = { idx, _ -> movedUpIdx = idx },
                )
            }
        }
        composeTestRule.onNodeWithTag("media_eq_panel_toggle").performScrollTo()
        composeTestRule.onNodeWithTag("media_loop_a_btn").performScrollTo().performClick()
        assertTrue(markACalled)
        composeTestRule.onNodeWithTag("media_bass_slider").assertExists()
        composeTestRule.onNodeWithTag("media_reverb_slider").assertExists()
        composeTestRule.onNodeWithTag("media_queue_filter_input").performScrollTo().performTextInput("Beta")
        composeTestRule.onNodeWithTag("media_move_up_1").performScrollTo().performClick()
        assertEquals(1, movedUpIdx)
    }

    @Test
    fun systemStatusWidgetTrashBinAndCoinReorderWork() {
        val sampleSnapshot = DeviceSnapshot(
            device = DeviceIdentityInfo(cpuCores = 8, supportedAbis = listOf("arm64-v8a")),
            memory = MemoryMetrics(deviceTotalBytes = 8_000_000_000L, deviceAvailableBytes = 3_000_000_000L),
            storage = StorageMetrics(internalAppVolumeTotalBytes = 64_000_000_000L, internalAppVolumeAvailableBytes = 20_000_000_000L),
            power = PowerThermalMetrics(batteryPercent = 88, thermalState = ThermalState.NONE),
            connectivity = NetworkConnectivitySnapshot(transportLabel = "Wi-Fi", loopbackLlmPort = 11434),
        )
        val trashedPkg = DesktopAppEntity(
            appId = "pkg_htop",
            name = "htop",
            subtitle = "Process viewer",
            category = AppCategory.LINUX_APP.name,
            iconKey = "diagnostics",
            launchTarget = "HTOP",
            version = "3.3",
            sizeKb = 250,
            isInstalled = false,
            pinnedToDesktop = false,
            sortOrder = 9,
        )

        var hudOpened = false
        var restoredId = ""
        var movedDelta = 0
        composeTestRule.setContent {
            val showTrash = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column {
                    SystemStatusAndToolsCard(
                        deviceSnapshot = sampleSnapshot,
                        activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                        activePtyCount = 2,
                        installedPkgCount = 12,
                        onOpenHud = { hudOpened = true },
                        onOpenPowerManager = {},
                        onOpenPackageManager = {},
                        onOpenCompanion = {},
                        onRunRescue = {},
                    )
                    QazCoinIcon(
                        label = "Terminal",
                        iconKey = "terminal",
                        onClick = {},
                        testTag = "test_coin_terminal",
                        onMoveLeft = { movedDelta = -1 },
                        onMoveRight = { movedDelta = 1 },
                    )
                    if (showTrash.value) {
                        QazTrashManagerDialog(
                            allApps = listOf(trashedPkg),
                            onRestoreApp = { restoredId = it.appId },
                            onDismiss = { showTrash.value = false },
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("trash_manager_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("trash_restore_btn_pkg_htop").performClick()
        assertEquals("pkg_htop", restoredId)

        composeTestRule.onNodeWithTag("trash_close_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("trash_manager_dialog").assertDoesNotExist()

        composeTestRule.onNodeWithTag("system_status_tools_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_tool_hud").performClick()
        assertTrue(hudOpened)

        composeTestRule.onNodeWithTag("test_coin_terminal").performTouchInput { longClick() }
        composeTestRule.onNodeWithTag("coin_opt_move_right_Terminal").performClick()
        assertEquals(1, movedDelta)
    }
}
