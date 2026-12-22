package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.AmbientNoiseBed
import com.example.qaz.engines.CppSandboxEngine
import com.example.qaz.engines.LinuxToolkitEngine
import com.example.qaz.engines.MediaTrack
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazMediaCodecProbe
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazSynthTrackRenderer
import com.example.qaz.engines.SkullGemsLibraryStore
import com.example.qaz.engines.SynthRenderState
import com.example.qaz.engines.SynthesisGenre
import com.example.qaz.engines.VimEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.SkullGemsSkin
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.VisualizerStyle
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.ui.LinuxAppsSuiteScreen
import com.example.qaz.ui.MediaPlayerScreen
import com.example.qaz.ui.PythonContainerScreen
import com.example.qaz.ui.SystemVolumesScreen
import com.example.qaz.viewmodel.PythonLabUiState
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.qaz.gemstone.terminal.NativePty
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase67SkullGemsPythonCpp20Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    @Test
    fun skullGemsAudioDspWavExportM3uAndLibraryPersistenceWork() {
        assertEquals(12, VisualizerStyle.entries.size)
        assertEquals(5, SkullGemsSkin.entries.size)
        assertEquals(10, SynthesisGenre.entries.size)

        // Verify all 10 synth genres + FX render cleanly
        SynthesisGenre.entries.forEach { genre ->
            val state = SynthRenderState()
            val pcm = ShortArray(512)
            QazSynthTrackRenderer.renderChunk(
                genre = genre,
                baseFreqHz = 220.0,
                tempoBpm = 124,
                sampleRate = 22050,
                chunkFrames = 512,
                speed = 1.0f,
                volume = 0.8f,
                eqBandsDb = listOf(0f, 0f, 0f, 0f, 0f),
                state = state,
                outPcm = pcm,
                bassBoost = 0.3f,
                reverbMix = 0.2f,
                bitcrushMix = 0.25f,
                ambientBed = AmbientNoiseBed.VINYL_CRACKLE,
            )
            assertTrue("Genre $genre should produce non-silent audio", pcm.any { abs(it.toInt()) > 5 })
        }

        // Verify RIFF/WAVE export
        val wavOut = File(context.cacheDir, "test_bounce.wav")
        if (wavOut.exists()) wavOut.delete()
        val synthTrack = MediaTrack(
            id = "test_cyber",
            title = "Cyber Test",
            artist = "QAZ",
            album = "QAZ DSP Lab",
            durationSec = 4,
            bitrateLabel = "SYNTH DSP · 16-bit",
            genre = SynthesisGenre.CYBERPUNK_INDUSTRIAL,
            baseFreqHz = 110.0,
            tempoBpm = 132,
        )
        val written = QazSynthTrackRenderer.renderToWavFile(
            track = synthTrack,
            outFile = wavOut,
            maxSeconds = 4,
        )
        assertTrue(written.isFile && written.length() > 44L)
        val header = wavOut.readBytes().take(12).toByteArray()
        assertEquals("RIFF", String(header.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(header.copyOfRange(8, 12), Charsets.US_ASCII))
        wavOut.delete()

        // M3U8 round-trip & SkullGemsLibraryStore persistence
        val m3uEntries = SkullGemsLibraryStore.parseM3u(
            """
            #EXTM3U
            #EXTINF:180,Subzero - Terminal Pulse
            synth://dubstep
            #EXTINF:210,Neon - Vapor Tape
            synth://vaporwave
            """.trimIndent()
        )
        assertEquals(2, m3uEntries.size)
        assertEquals("Terminal Pulse", m3uEntries[0].title)
        assertEquals("Subzero", m3uEntries[0].artist)
        val exported = SkullGemsLibraryStore.exportM3u(listOf(synthTrack))
        assertTrue(exported.contains("#EXTM3U"))
        assertTrue(exported.contains("qaz-synth://test_cyber/cyberpunk_industrial"))

        // QazMediaEngine controls & Codex report
        val engine = QazMediaEngine(context)
        assertEquals(10, engine.state.value.playlist.size)
        engine.setVisualizerStyle(VisualizerStyle.LISSAJOUS_SCOPE)
        engine.setSkin(SkullGemsSkin.WINAMP_AMBER)
        engine.toggleTenBandEq()
        engine.toggleFavorite("synth_ambient")
        engine.saveCustomEqPreset("NightLab")
        engine.playNextTrack(1)
        engine.deduplicatePlaylist()
        val tier4Root = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val mdReport = QazMediaCodecProbe.exportCodecCodexReport(
            QazMediaCodecProbe.inspectDeviceCodecCodex(),
            tier4Root,
        )
        assertTrue(mdReport.isFile && mdReport.readText().contains("SkullGems QAZ Codec Codex Report"))
        engine.shutdown()
    }

    @Test
    fun skullGemsPlayerUiTabsAndCodecCodexWork() {
        val engine = QazMediaEngine(context)
        composeTestRule.setContent {
            val mediaState by engine.state.collectAsState()
            QazGemstoneTheme {
                MediaPlayerScreen(
                    mediaState = mediaState,
                    onTogglePlayPause = engine::togglePlayPause,
                    onStop = engine::stop,
                    onPrevTrack = engine::prevTrack,
                    onNextTrack = engine::nextTrack,
                    onSelectTrack = engine::playTrack,
                    onSeekTo = engine::seekTo,
                    onSetVolume = engine::setVolume,
                    onSetSpeed = engine::setPlaybackSpeed,
                    onSetVisualizerStyle = engine::setVisualizerStyle,
                    onSetRepeatMode = engine::setRepeatMode,
                    onToggleShuffle = engine::toggleShuffle,
                    onApplyEqPreset = engine::applyEqPreset,
                    onUpdateEqBand = engine::updateEqBand,
                    onToggleEqPanel = engine::toggleEqExpanded,
                    onTogglePlaylistPanel = engine::togglePlaylistExpanded,
                    onPickSafAudio = {},
                    onClearCustomTracks = engine::clearCustomTracks,
                    onOpenCodecCodex = { engine.setCodecDialogOpen(true) },
                    onCloseCodecCodex = { engine.setCodecDialogOpen(false) },
                    onSelectLibraryTab = engine::setLibraryTab,
                    onToggleFavorite = engine::toggleFavorite,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("skullgems_header_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("media_menu_codec").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_codec_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("SkullGems Codec Codex").assertIsDisplayed()
        composeTestRule.onNodeWithTag("media_codec_close_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_tab_library").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_library_browser").performScrollTo().assertIsDisplayed()
        engine.shutdown()
    }

    @Test
    fun linuxToolkitHexPatchQazIgnoreAndVimBracketMatchWork() {
        assertEquals(8, LinuxToolkitEngine.manPages().size)
        IsolationPolicyGuard.writeFileText(
            context,
            IsolationTier.TIER_3_DEV_WORKFLOW,
            "projects/hex_sample.bin",
            "ABCD",
        )
        val hits = LinuxToolkitEngine.searchHexPattern(context, IsolationTier.TIER_3_DEV_WORKFLOW, "projects/hex_sample.bin", "42 43")
        assertTrue(hits.isSuccess)
        assertEquals(listOf(1), hits.getOrThrow())

        val patched = LinuxToolkitEngine.patchHexByte(context, IsolationTier.TIER_3_DEV_WORKFLOW, "projects/hex_sample.bin", 1, 0x5A)
        assertTrue(patched.isSuccess)
        val after = IsolationPolicyGuard.readFileText(context, IsolationTier.TIER_3_DEV_WORKFLOW, "projects/hex_sample.bin").getOrThrow()
        assertEquals("AZCD", after)
        val backup = IsolationPolicyGuard.readFileText(context, IsolationTier.TIER_3_DEV_WORKFLOW, "projects/hex_sample.bin.bak").getOrThrow()
        assertEquals("ABCD", backup)

        // Vim % bracket jump
        val buf = VimEngine.openText(
            fileName = "sample.py",
            relativePath = "projects/sample.py",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            content = "if (a + [b * c]) > 0:\n    pass",
        )
        val jumped = VimEngine.jumpMatchingBracket(buf.copy(cursorCol = 3))
        assertEquals(15, jumped.cursorCol)
        val jumpedBack = VimEngine.jumpMatchingBracket(jumped)
        assertEquals(3, jumpedBack.cursorCol)
    }

    @Test
    fun pythonContainerExpandedLanguageAndIdeWork() {
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val script = """
            import base64, hashlib, collections, statistics, itertools, uuid

            class MetricNode:
                def __init__(self, tag, vals):
                    self.tag = tag
                    self.vals = vals
                def score(self, mult=2):
                    return sum([v * mult for v in self.vals if v > 0])

            node = MetricNode("alpha", [1, -3, 4, 5])
            m = {k: k ** 2 for k in range(4) if k != 2}
            mapped = map(lambda x: x + 10, [1, 2, 3])
            status = "high" if node.score() > 10 else "low"

            total = 0
            for i in range(10):
                if i == 2:
                    continue
                if i == 5:
                    break
                total += i

            print("score:", node.score(), status, 7 // 2)
            print("dict:", m[3], "mapped:", mapped)
            print("loop:", total)
            print("b64:", base64.b64decode(base64.b64encode("qaz20")))
            print("hash:", len(hashlib.sha256("qaz")), "uid:", len(uuid.uuid4()))
            print("var:", round(statistics.variance([2, 4, 6]), 1), "acc:", itertools.accumulate([1, 2, 3]))
            c = collections.Counter(["a", "b", "a"])
            print("top:", collections.most_common(c, 1))
        """.trimIndent()

        val result = PythonContainerEngine.execute(script, tier4)
        assertNull("Unexpected Python error: ${result.error}", result.error)
        assertTrue(result.stdout.contains("score: 20 high 3"))
        assertTrue(result.stdout.contains("dict: 9 mapped: [11, 12, 13]"))
        assertTrue(result.stdout.contains("loop: 8"))
        assertTrue(result.stdout.contains("b64: qaz20"))
        assertTrue(result.stdout.contains("hash: 64 uid: 36"))
        assertTrue(result.stdout.contains("var: 4.0 acc: [1, 3, 6]"))
        assertTrue(result.stdout.contains("top: [[a, 2]]"))

        val replRes = PythonContainerEngine.executeRepl("node.score(3)", tier4, script)
        assertNull(replRes.error)
        assertEquals("30", replRes.stdout.trim())

        // Verify PythonContainerScreen IDE UI
        var replTapped = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                PythonContainerScreen(
                    pythonState = PythonLabUiState(
                        activeScriptName = "hello_container.py",
                        scriptSource = script,
                        availableScripts = listOf("hello_container.py"),
                        volumeFiles = listOf("README.txt"),
                        showVolumesPanel = true,
                    ),
                    onLoadScript = {},
                    onUpdateSource = {},
                    onRunScript = {},
                    onRunRepl = { replTapped = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("python_volumes_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("python_repl_eval_btn").performClick()
        assertTrue(replTapped)
    }

    @Test
    fun cpp20SandboxNativeDiagnosticsAndTerminalBuiltinsWork() {
        val diag = NativePty.queryDiagnostics()
        assertTrue(diag.pointerBits in listOf(32, 64))
        assertTrue(diag.hardwareCores >= 1)
        assertTrue(diag.cppStandard.isNotBlank())

        val cppCode = """
            #include <iostream>
            #include <vector>
            #include <algorithm>
            #include <numeric>
            #include <format>

            struct Box {
                int w;
                int h;
            };

            int area(int a, int b) {
                return a * b;
            }

            int main() {
                std::vector<int> nums = {9, 3, 7, 1};
                std::sort(nums.begin(), nums.end());
                int sum = std::accumulate(nums.begin(), nums.end(), 0);
                Box bx = {4, 5};
                int clamped = std::clamp(area(bx.w, bx.h), 0, 15);
                std::cout << std::format("min={} sum={} clamped={}", nums[0], sum, clamped) << std::endl;
                for (auto n : nums) {
                    if (n == 7) continue;
                    std::cout << n << ",";
                }
                return 0;
            }
        """.trimIndent()

        val res = CppSandboxEngine.execute(cppCode)
        assertNull("Unexpected C++20 error: ${res.error}", res.error)
        assertEquals(0, res.exitCode)
        assertTrue(res.stdout.contains("min=1 sum=20 clamped=15"))
        assertTrue(res.stdout.contains("1,3,9,"))

        val warnings = CppSandboxEngine.analyzeSafety("char buf[8]; strcpy(buf, \"overflow\"); system(\"id\");")
        assertTrue(warnings.size >= 2)

        // Terminal CLI qaz-cpp & which
        val outcome = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-cpp diag",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ PTY",
            x11State = X11ServerState(),
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            deviceSnapshot = DeviceSnapshot(),
            activeTheme = TerminalColorTheme.NEON_DISTRICT,
        )
        assertTrue(outcome.handled)
        assertTrue(outcome.output.contains("QAZ NATIVE C++20 RUNTIME DIAGNOSTICS"))

        val cppRunOutcome = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-cpp projects/hello_cpp20.cpp",
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ PTY",
            x11State = X11ServerState(),
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            deviceSnapshot = DeviceSnapshot(),
            activeTheme = TerminalColorTheme.NEON_DISTRICT,
        )
        assertTrue(cppRunOutcome.handled)
        assertTrue(cppRunOutcome.output.contains("QAZ C++20 Tier 3 Total=222"))

        // Compose SecDev C++20 Lab
        composeTestRule.setContent {
            QazGemstoneTheme {
                LinuxAppsSuiteScreen(
                    activeLinuxApp = LinuxAppKind.HTOP,
                    activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
                    ptyCount = 1,
                    openWindowCount = 1,
                    isMediaPlaying = false,
                    installedPkgCount = 5,
                    isLinuxDesktopMode = false,
                    onSelectLinuxApp = {},
                    onOpenInVim = { _, _ -> },
                    onRunInTerminal = {},
                    onBackToDesktop = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("linux_secdev_lab_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("secdev_tab_cpp").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("secdev_cpp_run_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("secdev_output_box").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("secdev_output_box").assertTextContains("C++20 Sorted count=4", substring = true)
    }

    @Test
    fun systemVolumesScreenShowsNativeCpp20Telemetry() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                SystemVolumesScreen(
                    activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
                    engineLabel = "QAZ PTY C++20",
                    volumeMounts = emptyList(),
                    bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
                    onSelectTier = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("system_cpp_diag_text").assertIsDisplayed()
    }
}
