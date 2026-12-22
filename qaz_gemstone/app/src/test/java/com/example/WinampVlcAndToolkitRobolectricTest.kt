package com.example

import android.content.Context
import androidx.compose.material3.Text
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
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.TierProtectionPolicy
import com.example.qaz.engines.EqPreset
import com.example.qaz.engines.LinuxToolkitEngine
import com.example.qaz.engines.MediaPlayerUiState
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.RepeatMode
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.model.VisualizerStyle
import com.example.qaz.ui.AndroidAppsPlacePanel
import com.example.qaz.ui.FreeformWindowStage
import com.example.qaz.ui.LinuxAppsSuiteScreen
import com.example.qaz.ui.MediaPlayerScreen
import com.example.qaz.viewmodel.FloatingWindowState
import com.example.qaz.viewmodel.QazWindowManagerHelper
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WinampVlcAndToolkitRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    @Test
    fun tierProtectionPolicyAutoSelectsRecommendedTiersAndRespectsManualChoiceLock() {
        assertEquals(
            IsolationTier.TIER_4_PYTHON_STORAGE,
            TierProtectionPolicy.resolveEffectiveTier(
                mode = TierSelectionMode.AUTO,
                manualTier = IsolationTier.TIER_1_SANDBOX_ROOT,
                route = DesktopRoute.MEDIA_PLAYER,
            )
        )
        assertEquals(
            IsolationTier.TIER_3_DEV_WORKFLOW,
            TierProtectionPolicy.resolveEffectiveTier(
                mode = TierSelectionMode.AUTO,
                manualTier = IsolationTier.TIER_1_SANDBOX_ROOT,
                route = DesktopRoute.VIM_EDITOR,
            )
        )
        assertEquals(
            IsolationTier.TIER_4_PYTHON_STORAGE,
            TierProtectionPolicy.resolveEffectiveTier(
                mode = TierSelectionMode.AUTO,
                manualTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                route = DesktopRoute.LINUX_SUITE,
                linuxApp = LinuxAppKind.TAR,
            )
        )
        // User Choice Lock overrides auto-routing
        assertEquals(
            IsolationTier.TIER_2_TERMINAL_SHELL,
            TierProtectionPolicy.resolveEffectiveTier(
                mode = TierSelectionMode.MANUAL,
                manualTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                route = DesktopRoute.MEDIA_PLAYER,
            )
        )
    }

    @Test
    fun windowManagerSupportsMultipleSimultaneousFreeformWindowsAndLayouts() {
        val (after1, win1) = QazWindowManagerHelper.openOrFocus(emptyList(), DesktopRoute.TERMINAL)
        val (after2, win2) = QazWindowManagerHelper.openOrFocus(after1, DesktopRoute.MEDIA_PLAYER)
        val (after3, win3) = QazWindowManagerHelper.openOrFocus(after2, DesktopRoute.LINUX_SUITE, LinuxAppKind.GIT)

        assertEquals(3, after3.size)
        assertTrue(win3.zIndex > win2.zIndex && win2.zIndex > win1.zIndex)

        val focused1 = QazWindowManagerHelper.focus(after3, win1.id)
        assertTrue(focused1.first { it.id == win1.id }.zIndex > focused1.first { it.id == win3.id }.zIndex)

        val tiled = QazWindowManagerHelper.tileVisible(focused1, 800f, 500f)
        assertEquals(3, tiled.size)
        assertTrue(tiled.all { it.widthDp >= 240f && it.heightDp >= 200f })

        val snapped = QazWindowManagerHelper.snapHalf(win2, leftHalf = true, stageWidthDp = 800f, stageHeightDp = 500f)
        assertEquals(6f, snapped.xDp, 0.01f)
    }

    @Test
    fun linuxToolkitEngineSupportsAllLocalTools() {
        val procs = LinuxToolkitEngine.snapshotProcesses(2, 3, isMediaPlaying = true, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertTrue(procs.any { it.name == "skullgems-dsp" && it.state == "R" })

        IsolationPolicyGuard.writeFileText(context, IsolationTier.TIER_3_DEV_WORKFLOW, "src/test_note.txt", "QAZ_KERNEL_TOKEN_99")
        val grepResults = LinuxToolkitEngine.grepInTier(context, IsolationTier.TIER_3_DEV_WORKFLOW, "QAZ_KERNEL_TOKEN_99")
        assertTrue(grepResults.any { it.relativePath.contains("test_note.txt") })

        val hex = LinuxToolkitEngine.readHexDump(context, IsolationTier.TIER_3_DEV_WORKFLOW, "src/test_note.txt").getOrThrow()
        assertTrue(hex.contains("00000000:"))

        val commit = LinuxToolkitEngine.commitGitSnapshot(context, "test snapshot")
        val (statuses, commits) = LinuxToolkitEngine.inspectGitStatus(context)
        assertTrue(statuses.any { it.relativePath.contains("test_note.txt") && it.status == "CLEAN" })
        assertTrue(commits.any { it.commitHash == commit.commitHash })

        val (archiveName, sha) = LinuxToolkitEngine.packTierArchive(context, IsolationTier.TIER_3_DEV_WORKFLOW).getOrThrow()
        assertTrue(archiveName.endsWith(".zip"))
        assertTrue(sha.length >= 8)

        val jobs = LinuxToolkitEngine.defaultCronJobs()
        assertTrue(LinuxToolkitEngine.runCronJob(context, jobs.first()).contains("OK"))

        assertEquals(8, LinuxToolkitEngine.manPages().size)
        assertTrue(LinuxToolkitEngine.buildQazFetchReport(context, IsolationTier.TIER_3_DEV_WORKFLOW, 12, 2, true).contains("QAZ Linux Freeform WM"))
    }

    @Test
    fun mediaPlayerScreenSupportsDropdownVisualizerEqAndTransport() {
        var state by mutableStateOf(MediaPlayerUiState())
        var playPauseClicks = 0

        composeTestRule.setContent {
            QazGemstoneTheme {
                MediaPlayerScreen(
                    mediaState = state,
                    onTogglePlayPause = {
                        playPauseClicks++
                        state = state.copy(isPlaying = !state.isPlaying)
                    },
                    onStop = { state = state.copy(isPlaying = false, positionSec = 0f) },
                    onPrevTrack = {},
                    onNextTrack = { state = state.copy(currentIndex = (state.currentIndex + 1) % state.playlist.size) },
                    onSelectTrack = { idx -> state = state.copy(currentIndex = idx) },
                    onSeekTo = { state = state.copy(positionSec = it) },
                    onSetVolume = { state = state.copy(volume = it) },
                    onSetSpeed = { state = state.copy(playbackSpeed = it) },
                    onSetVisualizerStyle = { state = state.copy(visualizerStyle = it) },
                    onSetRepeatMode = { state = state.copy(repeatMode = it) },
                    onToggleShuffle = { state = state.copy(shuffleEnabled = !state.shuffleEnabled) },
                    onApplyEqPreset = { state = state.copy(eqPreset = it, eqBandsDb = it.bandsDb) },
                    onUpdateEqBand = { _, _ -> },
                    onToggleEqPanel = { state = state.copy(eqExpanded = !state.eqExpanded) },
                    onTogglePlaylistPanel = { state = state.copy(playlistExpanded = !state.playlistExpanded) },
                    onPickSafAudio = {},
                    onClearCustomTracks = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("media_visualizer_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("media_play_pause_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, playPauseClicks)
        assertTrue(state.isPlaying)

        composeTestRule.onNodeWithTag("media_menu_viz").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_viz_option_radial_pulse").performClick()
        composeTestRule.waitForIdle()
        assertEquals(VisualizerStyle.RADIAL_PULSE, state.visualizerStyle)

        composeTestRule.onNodeWithTag("media_next_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, state.currentIndex)
    }

    @Test
    fun androidAppsPlacePanelHasScrollMenuBorderAndCategoryFilter() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                AndroidAppsPlacePanel(
                    allApps = emptyList(),
                    onPinTemplate = {},
                    onAddCustomShortcut = { _, _ -> },
                    onRemoveShortcut = {},
                    onLaunchTarget = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("android_apps_place_border").assertIsDisplayed()
        composeTestRule.onNodeWithTag("android_apps_scroll_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("android_apps_filter_dropdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("android_filter_web").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Web & Docs", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun freeformWindowStageRendersMultipleSimultaneousWindowsAndLinuxSuiteSwitchesTools() {
        var windows by mutableStateOf(
            listOf(
                FloatingWindowState("w1", DesktopRoute.TERMINAL, title = "Terminal", xDp = 10f, yDp = 10f, widthDp = 300f, heightDp = 240f, zIndex = 1),
                FloatingWindowState("w2", DesktopRoute.LINUX_SUITE, LinuxAppKind.HTOP, title = "htop Monitor", xDp = 40f, yDp = 40f, widthDp = 320f, heightDp = 260f, zIndex = 2),
            )
        )
        var activeApp by mutableStateOf(LinuxAppKind.HTOP)

        composeTestRule.setContent {
            QazGemstoneTheme {
                FreeformWindowStage(
                    floatingWindows = windows,
                    focusedWindowId = "w2",
                    activeWorkspaceTier = IsolationTier.TIER_1_SANDBOX_ROOT,
                    onFocusWindow = {},
                    onMinimizeWindow = {},
                    onToggleMaximizeWindow = {},
                    onMoveWindow = { _, _, _, _, _ -> },
                    onResizeWindow = { _, _, _, _, _ -> },
                    onSnapWindow = { _, _, _, _ -> },
                    onCloseWindow = { id -> windows = windows.filterNot { it.id == id } },
                    onSetWindowTierOverride = { _, _ -> },
                    onCascadeWindows = {},
                    onTileWindows = { _, _ -> },
                    backdropContent = { Text("Desktop Backdrop") },
                    windowContent = { win ->
                        if (win.route == DesktopRoute.LINUX_SUITE) {
                            LinuxAppsSuiteScreen(
                                activeLinuxApp = activeApp,
                                activeTier = IsolationTier.TIER_1_SANDBOX_ROOT,
                                ptyCount = 1,
                                openWindowCount = windows.size,
                                isMediaPlaying = false,
                                installedPkgCount = 5,
                                isLinuxDesktopMode = true,
                                onSelectLinuxApp = { activeApp = it },
                                onOpenInVim = { _, _ -> },
                                onRunInTerminal = {},
                                onBackToDesktop = {},
                            )
                        } else {
                            Text("Terminal Body")
                        }
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("floating_window_w1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("floating_window_w2").assertIsDisplayed()

        // Switch Linux app via 10 Apps dropdown inside floating window w2
        composeTestRule.onNodeWithTag("linux_tools_dropdown_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("linux_menu_item_qazfetch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinuxAppKind.QAZFETCH, activeApp)
        composeTestRule.onNodeWithTag("linux_panel_qazfetch").assertIsDisplayed()

        // Close w1 while w2 remains open
        composeTestRule.onNodeWithTag("floating_close_btn_w1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, windows.size)
        composeTestRule.onNodeWithTag("floating_window_w2").assertIsDisplayed()
    }
}
