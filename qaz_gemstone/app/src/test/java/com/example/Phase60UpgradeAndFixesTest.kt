package com.example

import android.content.Context
import android.os.Process
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.AndroidQuickTileStatus
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.LinuxToolkitEngine
import com.example.qaz.engines.MediaPlayerUiState
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.QazDynamicCoinIconGenerator
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.power.PowerProfile
import com.example.qaz.ui.MediaPlayerScreen
import com.example.qaz.ui.QazCoinIcon
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.ui.QazEmoticonCatalog
import com.example.qaz.ui.QazGlassQuickShade
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.qaz.viewmodel.QazShortcutCatalog
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class Phase60UpgradeAndFixesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    @Test
    fun dynamicCoinIconGeneratorDeterminismAndRegeneration() {
        val k1 = QazDynamicCoinIconGenerator.encodeKey("Signal Chat", salt = 0)
        val k2 = QazDynamicCoinIconGenerator.encodeKey("Signal Chat", salt = 0)
        assertEquals(k1, k2)
        val spec = QazDynamicCoinIconGenerator.parseOrNull(k1)
        assertNotNull(spec)
        assertEquals("SC", spec?.monogram)
        assertTrue((spec?.patternVariant ?: -1) in 0..3)

        val next = QazDynamicCoinIconGenerator.regenerateKey(k1, "Signal Chat")
        assertNotEquals(k1, next)
        val nextSpec = QazDynamicCoinIconGenerator.parseOrNull(next)
        assertNotNull(nextSpec)
        assertTrue((nextSpec?.patternVariant ?: -1) in 0..3)
        assertNotEquals(spec?.seedHex, nextSpec?.seedHex)
        assertNull(QazDynamicCoinIconGenerator.parseOrNull("terminal"))
    }

    @Test
    fun ggufKvMetadataAndSampledFingerprintInspection() {
        val bytes = buildSyntheticGgufHeader(
            arch = "llama",
            modelName = "QAZ-TinyLlama-1.1B",
            contextLength = 4096L,
        )
        val manifest = LocalLlmBridge.parseModelHeader(
            fileName = "tinyllama-q4.gguf",
            headerBytes = bytes,
            fileSizeBytes = 750_000_000L,
            sha256 = "abcd1234",
            isSampledFingerprint = true,
        )
        assertTrue(manifest.isValidHeader)
        assertEquals(OfflineModelFormat.GGUF, manifest.format)
        assertEquals(3, manifest.ggufVersion)
        assertEquals("llama", manifest.architecture)
        assertEquals("QAZ-TinyLlama-1.1B", manifest.modelDisplayName)
        assertEquals(4096L, manifest.contextLength)
        assertTrue(manifest.isSampledFingerprint)
    }

    @Test
    fun jsonOfflineRulesAndLoopbackGuard() {
        val json = """
            {
              "name": "QAZ Custom Pack",
              "default_reply": "Standing by on local rules.",
              "rules": [
                { "match": "rescue", "reply": "Run qaz-rescue to verify all 4 isolated tiers." }
              ]
            }
        """.trimIndent()
        val matched = LocalLlmBridge.evaluateJsonRulesText(json, "How do I run rescue checks?")
        assertEquals("Run qaz-rescue to verify all 4 isolated tiers.", matched)
        val fallback = LocalLlmBridge.evaluateJsonRulesText(json, "hello")
        assertEquals("Standing by on local rules.", fallback)

        assertTrue(LocalLlmBridge.isLoopbackUrl("http://127.0.0.1:11434"))
        assertTrue(LocalLlmBridge.isLoopbackUrl("http://localhost:8080"))
        assertFalse(LocalLlmBridge.isLoopbackUrl("https://api.example.com/v1/chat"))
        assertFalse(LocalLlmBridge.isLoopbackUrl("http://192.168.1.25:11434"))
    }

    @Test
    fun emoticonCatalogHasSixteenUniqueStickersIncludingAlert() {
        assertEquals(24, QazEmoticonCatalog.items.size)
        assertEquals(24, QazEmoticonCatalog.items.map { it.id }.toSet().size)
        assertNotNull(QazEmoticonCatalog.byId("emo_alert"))
        assertEquals("SkullGems Vibe", QazEmoticonCatalog.byId("emo_music")?.label)
    }

    @Test
    fun shortcutCatalogExpandedToTwentyTwoZeroPermissionTemplates() {
        assertTrue(QazShortcutCatalog.builtInTemplates.size >= 22)
        assertEquals(
            QazShortcutCatalog.builtInTemplates.size,
            QazShortcutCatalog.builtInTemplates.map { it.id }.toSet().size,
        )
        assertTrue(QazShortcutCatalog.builtInTemplates.all { it.intentAction.isNotBlank() })
    }

    @Test
    fun linuxToolkitRealProcessTelemetryHasRealPidAndNoSpoofedNames() {
        val procs = LinuxToolkitEngine.snapshotProcesses(
            ptyCount = 2,
            windowCount = 1,
            isMediaPlaying = true,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        val myPid = Process.myPid()
        assertTrue(procs.any { it.pid == myPid && it.name == "qaz-vm-process" })
        assertTrue(procs.any { it.name == "skullgems-dsp" && it.state == "R" })
        assertFalse(procs.any { it.name == "qaz-init" || it.name == "qaz-desktop-wm" || it.name == "winamp-vlc-dsp" })
    }

    @Test
    fun pythonContainerEngineSupportsDictsFStringsMathAndJson() {
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val script = """
            import math
            import json
            cfg = {"name": "qaz", "nodes": [9, 3, 16]}
            cfg["root"] = math.sqrt(cfg["nodes"][2])
            ordered = sorted(cfg["nodes"])
            msg = f"host={cfg['name']} sqrt={int(cfg['root'])} min={min(ordered)} max={max(ordered)}"
            print(msg)
            print(json.dumps({"ok": True, "len": len(cfg)}))
        """.trimIndent()
        val result = PythonContainerEngine.execute(script, tier4)
        assertNull("Unexpected Python error: ${result.error}", result.error)
        assertTrue(result.stdout.contains("host=qaz sqrt=4 min=3 max=16"))
        assertTrue(result.stdout.contains("\"ok\":true") || result.stdout.contains("\"ok\": true"))
    }

    @Test
    fun terminalBuiltinsSupportNewCommandsAndSkullgemsAlias() {
        val bridge = ManagedBridgeAdapter.inspectStatus(false)
        val x11 = X11ServerState()

        val unameOut = QazTerminalBuiltins.evaluate(context, "uname -a", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(unameOut.handled && unameOut.output.contains("QAZ-GemstoneOS"))

        val idOut = QazTerminalBuiltins.evaluate(context, "id", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(idOut.handled && idOut.output.contains("qaz_operator"))

        val dfOut = QazTerminalBuiltins.evaluate(context, "df", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(dfOut.handled && dfOut.output.contains("Filesystem Volume"))

        val freeOut = QazTerminalBuiltins.evaluate(context, "free", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(freeOut.handled && freeOut.output.contains("JVM Heap"))

        val psOut = QazTerminalBuiltins.evaluate(context, "ps", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(psOut.handled && psOut.output.contains("skullgems-dsp"))

        val rescueOut = QazTerminalBuiltins.evaluate(context, "qaz-rescue", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(rescueOut.handled && rescueOut.output.contains("All 4 isolated tiers healthy"))

        val iconOut = QazTerminalBuiltins.evaluate(context, "qaz-icongen Qaz Studio", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(iconOut.handled && iconOut.output.contains("dyn:") && iconOut.output.contains(":QS:"))

        val shaFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL), "verify_me.txt")
        shaFile.writeText("qaz-sha-check")
        val shaOut = QazTerminalBuiltins.evaluate(context, "sha256sum verify_me.txt", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(shaOut.handled && shaOut.output.contains("verify_me.txt"))

        val playerOut = QazTerminalBuiltins.evaluate(context, "skullgems", IsolationTier.TIER_4_PYTHON_STORAGE, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(playerOut.handled && playerOut.output.contains("SkullGems QAZ Music Player v1.0"))
        assertTrue(playerOut.action is BuiltinAction.LaunchRoute)
    }

    @Test
    fun glassQuickShadeDisplaysTilesProfilesAndPowerOptionsUi() {
        var selectedProfile = ""
        var selectedPower: PowerProfile? = null
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazGlassQuickShade(
                    state = QazDesktopUiState(),
                    tileStatus = AndroidQuickTileStatus(
                        networkLabel = "Wi-Fi Active",
                        isWifiConnected = true,
                        bluetoothEnabled = true,
                        batteryPercent = 82,
                    ),
                    tierMode = TierSelectionMode.AUTO,
                    onSelectTierMode = {},
                    onSelectLayoutMode = {},
                    onLaunchQuickTile = {},
                    onSelectOperatorProfile = { selectedProfile = it },
                    onSelectPowerProfile = { selectedPower = it },
                    onToggleAudio = {},
                    onSetAudioVolume = {},
                    onOpenPowerManager = {},
                    onCollapse = {},
                    onPinAndroidTemplate = {},
                    onAddCustomShortcut = { _, _ -> },
                    onRemoveShortcut = {},
                    onLaunchAndroidTarget = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("android_quick_shade").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_tile_wifi").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_tile_battery").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shade_profile_DEV_ROOTLESS").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("shade_power_EFFICIENCY").performScrollTo().performClick()
        assertEquals("DEV_ROOTLESS", selectedProfile)
        assertEquals(PowerProfile.EFFICIENCY, selectedPower)
    }

    @Test
    fun skullGemsMediaScreenCompanionBridgeAndCoinOptionsRenderCleanly() {
        var showCompanion by mutableIntStateOf(0)
        var longPressOptionClicked = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                when (showCompanion) {
                    0 -> MediaPlayerScreen(
                        mediaState = MediaPlayerUiState(lastImportNotice = "Imported 2 tracks cleanly"),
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
                    )
                    1 -> QazCompanionScreen(
                        companionState = QazCompanionUiState(
                            isImportingModel = true,
                            importError = "Test permission notice",
                        ),
                    )
                    else -> QazCoinIcon(
                        label = "Demo App",
                        subtitle = "App",
                        iconKey = QazDynamicCoinIconGenerator.encodeKey("Demo App"),
                        badgeText = "SYS",
                        badgeColor = QazCyan,
                        testTag = "test_coin_icon",
                        onClick = {},
                        onRegenerateStyle = { longPressOptionClicked = true },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("skullgems_header_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("SKULLGEMS QAZ MUSIC PLAYER").assertIsDisplayed()
        composeTestRule.onNodeWithText("v1.0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("skullgems_import_notice").assertIsDisplayed()

        showCompanion = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("companion_import_progress").assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_import_error").assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_test_loopback_btn").assertIsDisplayed()

        showCompanion = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("test_coin_icon").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("coin_opt_regen_Demo App").performClick()
        assertTrue(longPressOptionClicked)
    }

    private fun buildSyntheticGgufHeader(
        arch: String,
        modelName: String,
        contextLength: Long,
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        fun writeU32(v: Int) {
            baos.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
        }
        fun writeU64(v: Long) {
            baos.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(v).array())
        }
        fun writeGgufString(s: String) {
            val utf = s.toByteArray(Charsets.UTF_8)
            writeU64(utf.size.toLong())
            baos.write(utf)
        }
        // Magic "GGUF" + v3 + 32 tensors + 3 KVs
        writeU32(0x46554747)
        writeU32(3)
        writeU64(32L)
        writeU64(3L)

        writeGgufString("general.architecture")
        writeU32(8) // STRING
        writeGgufString(arch)

        writeGgufString("general.name")
        writeU32(8) // STRING
        writeGgufString(modelName)

        writeGgufString("$arch.context_length")
        writeU32(4) // UINT32
        writeU32(contextLength.toInt())

        return baos.toByteArray()
    }
}
