package com.example

import android.content.Context
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.X11ServerState
import com.example.qaz.keyboard.QazKeyEncodingProtocol
import com.example.qaz.keyboard.QazProKeyAction
import com.example.qaz.keyboard.QazProKeybridgeResolver
import com.example.qaz.keyboard.QazProKeyboardSettingsStore
import com.example.qaz.keyboard.QazProModifierMode
import com.example.qaz.keyboard.QazProModifierState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.terminal.QazMouseTrackingMode
import com.example.qaz.terminal.QazPromptMarkKind
import com.example.qaz.terminal.QazVtTerminalEmulator
import com.example.qaz.ui.QazProKeyboardStudioScreen
import com.example.qaz.ui.QazStoreAppScreen
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazMasterplanP3P7P8ProtocolsAndStoreTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("qaz_pro_ime_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        context.getSharedPreferences("qaz_store_sandbox_apps", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        QazProKeyboardSettingsStore.resetForTest()
    }

    @Test
    fun vtEmulator_handlesOsc133_7_8_0_52_decModes_andScrollbackSearchSafely() {
        val emu = QazVtTerminalEmulator(80, 24)

        // OSC 133 shell prompt marks + navigation
        emu.feed("\u001B]133;A\u0007prompt1> \u001B]133;C\u0007echo hello\n")
        emu.feed("hello gemstone scrollback\n")
        emu.feed("\u001B]133;D;0\u0007\u001B]133;A\u0007prompt2> ")
        assertEquals(4, emu.oscPromptMarks.size)
        assertEquals(QazPromptMarkKind.PROMPT_START, emu.oscPromptMarks.first().kind)
        assertEquals(0, emu.oscPromptMarks[2].exitCode)
        val firstPrompt = emu.jumpToPrompt(beforeMarkIndex = 3, previous = true)
        assertEquals(0, firstPrompt?.row)

        // OSC 7 CWD
        emu.feed("\u001B]7;file://localhost/sandbox/qaz/workspace\u0007")
        assertEquals("/sandbox/qaz/workspace", emu.currentWorkingDir)

        // OSC 8 hyperlinks allowlist vs rejected unsafe scheme
        emu.feed("\u001B]8;id=doc1;https://qaz.local/docs\u0007Docs\u001B]8;;\u0007")
        emu.feed("\u001B]8;;javascript:alert(1)\u0007Bad\u001B]8;;\u0007")
        assertEquals(1, emu.oscHyperlinks.size)
        assertEquals("https://qaz.local/docs", emu.oscHyperlinks.first().url)
        assertEquals(1, emu.rejectedHyperlinkCount)
        assertNull(emu.activeHyperlink)

        // OSC 0/2 title sanitization (Bidi + C0/C1 strip + 120-char cap)
        val longTitle = "QAZ\u202E_Title_" + "x".repeat(150)
        emu.feed("\u001B]2;$longTitle\u0007")
        assertEquals(120, emu.windowTitle.length)
        assertTrue(!emu.windowTitle.contains('\u202E'))

        // Oversized OSC (>512 chars) fail-closed truncation guard
        val hugeOsc = "\u001B]0;" + "a".repeat(600) + "\u0007"
        emu.feed(hugeOsc)
        assertEquals(1, emu.truncatedOscCount)
        assertTrue(emu.windowTitle.startsWith("QAZ_Title_"))

        // OSC 52: read ('?') ignored fail-closed, write stored as explicit preview
        emu.feed("\u001B]52;c;?\u0007")
        assertNull(emu.lastClipboardWriteRequest)
        emu.feed("\u001B]52;c;cWF6LW9r\u0007")
        assertEquals("cWF6LW9r", emu.lastClipboardWriteRequest)

        // DEC ?2004 bracketed paste + ?1004 focus + ?1000/?1002/?1003/?1006 mouse modes
        emu.feed("\u001B[?2004h\u001B[?1004h\u001B[?1000h\u001B[?1002h\u001B[?1003h\u001B[?1006h")
        assertTrue(emu.bracketedPasteEnabled)
        assertTrue(emu.focusReportingEnabled)
        assertEquals(QazMouseTrackingMode.ANY_EVENT, emu.mouseTrackingMode)
        assertTrue(emu.sgrMouseFormatEnabled)
        assertEquals(
            "\u001B[200~safe_paste\u001B[201~",
            emu.formatPastePayload("safe_\u001B[201~paste"),
        )

        // Kitty push / query / pop & xterm modifyOtherKeys negotiation
        emu.feed("\u001B[>1u\u001B[?u")
        assertEquals(QazKeyEncodingProtocol.KITTY_DISAMBIGUATE, emu.activeKeyEncodingProtocol())
        val replies = emu.drainResponses()
        assertEquals(listOf("\u001B[?1u"), replies)
        emu.feed("\u001B[<1u\u001B[>4;2m")
        assertEquals(QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS, emu.activeKeyEncodingProtocol())

        // Scrollback search
        val hits = emu.searchScrollback("gemstone")
        assertEquals(1, hits.size)
        assertTrue(hits.first().lineText.contains("gemstone"))
    }

    @Test
    fun keybridgeResolver_encodesLegacyModifyOtherKeysAndKittyAccurately() {
        val ctrl = QazProModifierState(ctrl = QazProModifierMode.ONE_SHOT)
        val ctrlShift = QazProModifierState(
            ctrl = QazProModifierMode.ONE_SHOT,
            shift = QazProModifierMode.ONE_SHOT,
        )

        val legacyCtrlC = QazProKeybridgeResolver.resolveKey("c", ctrl, QazKeyEncodingProtocol.LEGACY_XTERM).first
        assertEquals(byteArrayOf(0x03).toList(), (legacyCtrlC as QazProKeyAction.HardwareKey).terminalBytes.toList())

        val mokCtrlC = QazProKeybridgeResolver.resolveKey("c", ctrl, QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS).first
        assertEquals("\u001B[27;5;99~", (mokCtrlC as QazProKeyAction.HardwareKey).terminalBytes.decodeToString())

        val kittyCtrlC = QazProKeybridgeResolver.resolveKey("c", ctrl, QazKeyEncodingProtocol.KITTY_DISAMBIGUATE).first
        assertEquals("\u001B[99;5u", (kittyCtrlC as QazProKeyAction.HardwareKey).terminalBytes.decodeToString())

        val kittyCtrlShiftC = QazProKeybridgeResolver.resolveKey("c", ctrlShift, QazKeyEncodingProtocol.KITTY_DISAMBIGUATE).first
        assertEquals("\u001B[99;6u", (kittyCtrlShiftC as QazProKeyAction.HardwareKey).terminalBytes.decodeToString())

        val kittyEsc = QazProKeybridgeResolver.resolveKey("ESC", QazProModifierState(), QazKeyEncodingProtocol.KITTY_DISAMBIGUATE).first
        assertEquals("\u001B[27u", (kittyEsc as QazProKeyAction.HardwareKey).terminalBytes.decodeToString())
    }

    @Test
    fun cliTermCapsAndMasterRoadmap_reportP3Protocols() {
        assertNotNull(QazCommandRegistry.find("qaz-term-caps"))
        val outcome = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-term-caps test",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ Rootless SH",
            x11State = X11ServerState(),
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(outcome.handled)
        assertTrue(outcome.output.contains("OSC 133 Prompt Marks  : PASS"))
        assertTrue(outcome.output.contains("Kitty CSI u           : PASS"))
        assertTrue(outcome.output.contains("modifyOtherKeys       : PASS"))

        val umPhase = QazMasterRoadmapCatalog.PHASES.first { it.code.startsWith("UM-2026-12-16") }
        assertEquals(100, umPhase.progressPercent)
    }

    @Test
    fun keyboardStudio_protocolSelectorSwitchesInspectorToKittyEncoding() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazProKeyboardStudioScreen(onBackToDesktop = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("qaz_pro_chord_inspector_card").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_protocol_chip_kitty_disambiguate").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_chord_mod_ctrl").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_pro_chord_key_c").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("qaz_pro_chord_output_text")
            .assertTextContains("0x1B 0x5B 0x39 0x39 0x3B 0x35 0x75", substring = true)
    }

    @Test
    fun storeHealthTab_displaysHardeningMatrixAndRunsProtocolAudit() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazStoreAppScreen(
                    onBackToDesktop = {},
                    onLaunchRoute = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("store_tab_health").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("store_health_security_card").performScrollTo().assertExists()
        composeRule.onNodeWithTag("store_version_matrix_card").performScrollTo().assertExists()
        composeRule.onNodeWithTag("store_run_health_audit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("store_health_audit_result")
            .performScrollTo()
            .assertTextContains("AUDIT STATUS      : PASS", substring = true)
    }
}
