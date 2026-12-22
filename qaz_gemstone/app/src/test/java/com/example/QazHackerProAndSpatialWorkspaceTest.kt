package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.qaz.engines.QazSpatialTerminalWorkspaceController
import com.example.qaz.engines.SpatialDirection
import com.example.qaz.engines.SpatialZoomLod
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.terminal.KeyboardLayoutLayer
import com.example.qaz.terminal.KeyboardModifier
import com.example.qaz.terminal.ProgrammerKeyAction
import com.example.qaz.terminal.QazProgrammerKeyboardState
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class QazHackerProAndSpatialWorkspaceTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun programmerKeyboardModelExposesAllLayersForwardDeleteFn10AndVisualPipe() {
        var kbState = QazProgrammerKeyboardState()
        assertEquals(KeyboardLayoutLayer.FULL_QWERTY, kbState.activeLayer)
        assertTrue(kbState.customMacros.any { it.second.contains("| spawn") })

        // Verify sticky FN + 0 -> F10 escape sequence & ForwardDelete action exist
        kbState = kbState.toggleStickyModifier(KeyboardModifier.FN)
        assertTrue(kbState.isModifierActive(KeyboardModifier.FN))
        val (fnZero, _) = kbState.resolveKeyPress("0")
        assertTrue(fnZero is ProgrammerKeyAction.SendVtEscape && fnZero.displayLabel == "F10")
        assertNotNull(ProgrammerKeyAction.ForwardDelete)
        assertNotNull(ProgrammerKeyAction.Backspace)
    }

    @Test
    fun spatialControllerSupportsMagneticNonOverlapAltHjklZoomLodAndJsonRoundTrip() {
        val ctrl = QazSpatialTerminalWorkspaceController()
        val root = ctrl.state.value.nodes.first()
        assertEquals(SpatialZoomLod.FULL_TERMINAL, ctrl.state.value.semanticLod)

        val child1 = ctrl.spawnChildNode(
            title = "Build Logs",
            command = "qaz-info | spawn Build Logs",
            pipedOutput = "OK build 0 errors",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        val child2 = ctrl.spawnChildNode(
            title = "Unit Tests",
            command = "qaz-math calc 2+2 | spawn Unit Tests",
            pipedOutput = "Exact=4",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )

        val nodes = ctrl.state.value.nodes
        assertEquals(3, nodes.size)
        // Verify non-overlapping magnetic placement between child1 and child2
        val overlaps = kotlin.math.abs(child1.x - child2.x) < 280f && kotlin.math.abs(child1.y - child2.y) < 180f
        assertFalse("Spawned nodes must auto-tile without overlapping", overlaps)

        // Directional navigation back to root
        ctrl.focusNode(child1.id)
        val jumpedLeft = ctrl.jumpDirection(SpatialDirection.LEFT)
        assertNotNull(jumpedLeft)
        assertEquals(root.id, jumpedLeft!!.id)

        // Semantic Zoom LOD switch
        ctrl.setZoom(0.50f)
        assertEquals(SpatialZoomLod.STATUS_CARD, ctrl.state.value.semanticLod)
        ctrl.setZoom(1.0f)
        assertEquals(SpatialZoomLod.FULL_TERMINAL, ctrl.state.value.semanticLod)

        // Cluster collapse & expand
        assertTrue(ctrl.toggleClusterCollapse(root.id))
        assertFalse(ctrl.toggleClusterCollapse(root.id))

        // JSON export & restore round-trip
        val json = ctrl.serializeStateJson()
        assertTrue(json.contains("Build Logs"))
        assertTrue(json.contains("Unit Tests"))

        val restored = QazSpatialTerminalWorkspaceController()
        assertTrue(restored.deserializeStateJson(json).isSuccess)
        assertEquals(3, restored.state.value.nodes.size)
        assertEquals(2, restored.state.value.edges.size)
    }

    @Test
    fun terminalWorkspaceScreenRendersHackerProKeyboardImeInfoAndSpatial2DToggle() {
        val tab = TerminalTabUiState(
            sessionId = "tab_hacker_pro_1",
            title = "L2 Shell",
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            workingDirectory = "",
            transcript = "$ qaz-info\nQAZ GEMSTONE Ready\n",
            history = listOf("qaz-info"),
            engineLabel = "QAZ Rootless SH",
            statusLine = "Ready",
        )
        var sentCommand = ""

        composeRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(tab),
                    activeTabId = tab.sessionId,
                    fontSizeSp = 14,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { _, cmd -> sentCommand = cmd },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                    compactKeyboard = true,
                    onToggleCompactKeyboard = {},
                    colorTheme = TerminalColorTheme.NEON_DISTRICT,
                )
            }
        }

        // Default Hacker-Pro keyboard is active & visible
        composeRule.onNodeWithTag("qaz_programmer_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_hacker_pro_mode_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_restore_ime_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_ime_info_chip").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("terminal_ime_info_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_ime_activate_hacker_btn").performClick()

        // Toggle Spatial 2D workspace canvas
        composeRule.onNodeWithTag("terminal_spatial_mode_chip").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("spatial_terminal_workspace").assertIsDisplayed()
    }
}
