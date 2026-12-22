package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazPythonReplRuntime
import com.example.qaz.engines.QazPythonReplSession
import com.example.qaz.engines.X11DisplayServer
import com.example.qaz.engines.X11ServerState
import com.example.qaz.engines.X11WmLayoutMode
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.X11AppKind
import com.example.qaz.ui.PythonContainerScreen
import com.example.qaz.ui.X11DisplayScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.PythonLabUiState
import com.example.qaz.viewmodel.QazTerminalBuiltins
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QazPythonReplAndX11WmTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var tier4Dir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
        tier4Dir = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        QazPythonReplRuntime.defaultSession.reset(tier4Dir)
    }

    @Test
    fun pythonReplPersistsVariablesFunctionsClassesUnderscoreAndHistoryAcrossTurns() {
        val session = QazPythonReplSession { tier4Dir }

        val t1 = session.evaluate("base = 14", tier4Dir)
        assertNull(t1.entry?.error)
        assertEquals("14", t1.snapshot.variables["base"])

        val t2 = session.evaluate("base * 3", tier4Dir)
        assertNull(t2.entry?.error)
        assertEquals("42", t2.entry?.resultRepr)
        assertEquals("42", t2.snapshot.variables["_"])

        val t3 = session.evaluate("_ + 8", tier4Dir)
        assertEquals("50", t3.entry?.resultRepr)

        val defTurn = session.evaluate(
            """
            def scale_pair(x, factor=2):
                return x * factor
            """.trimIndent(),
            tier4Dir,
        )
        assertNull(defTurn.entry?.error)
        assertTrue(defTurn.snapshot.functions.any { it.startsWith("scale_pair(") })

        val classTurn = session.evaluate(
            """
            class Accumulator:
                def __init__(self, start):
                    self.total = start
                def add(self, n):
                    self.total += n
                    return self.total
            """.trimIndent(),
            tier4Dir,
        )
        assertNull(classTurn.entry?.error)
        assertTrue(classTurn.snapshot.classes.contains("Accumulator"))

        val useTurn = session.evaluate(
            """
            acc = Accumulator(scale_pair(5, 3))
            acc.add(7)
            print("acc_total=", acc.total)
            """.trimIndent(),
            tier4Dir,
        )
        assertNull(useTurn.entry?.error)
        assertTrue(useTurn.entry?.stdout?.contains("acc_total= 22") == true)
        assertEquals(6, useTurn.snapshot.history.size)
    }

    @Test
    fun pythonReplDetectsIncompleteBlocksPreservesStateOnErrorAndSupportsMetaCommands() {
        val session = QazPythonReplSession { tier4Dir }

        assertTrue(session.isIncompleteBlock("for i in range(3):"))
        assertTrue(session.isIncompleteBlock("sum([1, 2,"))
        assertTrue(session.isIncompleteBlock("text = 'unterminated"))
        assertFalse(session.isIncompleteBlock("for i in range(3):\n    print(i)"))
        assertFalse(session.isIncompleteBlock("x = (1 + 2)"))

        val incompleteTurn = session.evaluate("def pending(a):", tier4Dir)
        assertTrue(incompleteTurn.needsContinuation)
        assertEquals("... ", incompleteTurn.snapshot.nextPrompt)
        assertNull(incompleteTurn.entry)

        session.evaluate("kept_val = 99", tier4Dir)
        val errTurn = session.evaluate("1 / 0", tier4Dir)
        assertNotNull(errTurn.entry?.error)
        assertEquals("99", errTurn.snapshot.variables["kept_val"])

        val varsTurn = session.evaluate("vars()", tier4Dir)
        assertTrue(varsTurn.entry?.stdout?.contains("kept_val = 99") == true)

        val dirTurn = session.evaluate("dir()", tier4Dir)
        assertTrue(dirTurn.entry?.resultRepr?.contains("'kept_val'") == true)

        val loaded = session.loadScriptIntoSession(
            scriptName = "demo.py",
            scriptSource = "loaded_magic = 777\ndef greet_qaz(n):\n    return n + 1\nprint('loaded_ok')",
            storageRoot = tier4Dir,
        )
        assertNull(loaded.entry?.error)
        assertTrue(loaded.entry?.stdout?.contains("loaded_ok") == true)
        assertEquals("777", loaded.snapshot.variables["loaded_magic"])
        assertTrue(loaded.snapshot.functions.any { it.startsWith("greet_qaz(") })

        val clearTurn = session.evaluate("%clear", tier4Dir)
        assertTrue(clearTurn.snapshot.entries.isEmpty())
        assertEquals("777", clearTurn.snapshot.variables["loaded_magic"])

        val resetTurn = session.evaluate("%reset", tier4Dir)
        assertFalse(resetTurn.snapshot.variables.containsKey("loaded_magic"))
        assertTrue(resetTurn.snapshot.functions.isEmpty())
    }

    @Test
    fun x11WindowManagerHandlesMultiWindowSpawningTilingCascadeWorkspacesAndGeom() {
        val server = X11DisplayServer()
        try {
            val initial = server.state.value
            assertEquals(1, initial.windows.size)
            assertEquals("win_xclock_1", initial.focusedWindowId)
            assertEquals(1, initial.activeWorkspace)
            assertEquals(X11WmLayoutMode.FLOATING, initial.layoutMode)

            val plotWin = server.launchWindow(X11AppKind.XPLOT, allowDuplicate = false)
            val hexWin = server.launchWindow(X11AppKind.XHEX, allowDuplicate = false)
            val extraClock = server.launchWindow(X11AppKind.XCLOCK, allowDuplicate = true)

            assertNotEquals("win_xclock_1", extraClock.id)
            assertEquals(4, server.state.value.windows.size)
            assertEquals(extraClock.id, server.state.value.focusedWindowId)

            // Focus raising updates zIndex cleanly
            server.focusWindowById(plotWin.id)
            val focusedPlot = server.state.value.windows.first { it.id == plotWin.id }
            val otherMaxZ = server.state.value.windows.filter { it.id != plotWin.id }.maxOf { it.zIndex }
            assertTrue(focusedPlot.zIndex > otherMaxZ)

            // Workspace tiling arranges all windows in WS 1
            server.tileWorkspace(containerWidthDp = 700f, containerHeightDp = 500f)
            assertEquals(X11WmLayoutMode.TILING, server.state.value.layoutMode)
            val tiledGeoms = server.state.value.windows.map { it.xDp to it.yDp }.distinct()
            assertEquals(4, tiledGeoms.size)

            // Drag move detaches tiling back to floating and updates position
            server.moveWindow(hexWin.id, 120f, 95f)
            val movedHex = server.state.value.windows.first { it.id == hexWin.id }
            assertEquals(120f, movedHex.xDp, 0.01f)
            assertEquals(95f, movedHex.yDp, 0.01f)
            assertEquals(X11WmLayoutMode.FLOATING, server.state.value.layoutMode)

            // Resize, shade, maximize, minimize, snap
            server.resizeWindow(hexWin.id, 420f, 310f)
            val resizedHex = server.state.value.windows.first { it.id == hexWin.id }
            assertEquals(420f, resizedHex.widthDp, 0.01f)
            assertEquals(310f, resizedHex.heightDp, 0.01f)

            server.toggleShadeWindow(hexWin.id)
            assertTrue(server.state.value.windows.first { it.id == hexWin.id }.isShaded)
            server.toggleMaximizeWindow(hexWin.id)
            val maxHex = server.state.value.windows.first { it.id == hexWin.id }
            assertTrue(maxHex.isMaximized)
            assertFalse(maxHex.isShaded)

            server.snapWindow(hexWin.id, "right", containerWidthDp = 700f, containerHeightDp = 500f)
            val snappedHex = server.state.value.windows.first { it.id == hexWin.id }
            assertFalse(snappedHex.isMaximized)
            assertTrue(snappedHex.xDp > 300f)

            server.toggleMinimizeWindow(hexWin.id)
            assertTrue(server.state.value.windows.first { it.id == hexWin.id }.isMinimized)
            assertNotEquals(hexWin.id, server.state.value.focusedWindowId)

            // Workspace 2 isolation & cascade
            server.switchWorkspace(2)
            assertEquals(2, server.state.value.activeWorkspace)
            val ws2Calc = server.launchWindow(X11AppKind.XCALC, allowDuplicate = false)
            assertEquals(2, ws2Calc.workspace)
            server.cascadeWorkspace()
            assertEquals(X11WmLayoutMode.CASCADE, server.state.value.layoutMode)

            val summary = server.formatWindowManagerSummary()
            assertTrue(summary.contains("QAZWM X11 WINDOW MANAGER"))
            assertTrue(summary.contains("win_xclock_1"))
            assertTrue(summary.contains(ws2Calc.id))

            // Close by ID removes only that specific instance
            server.closeWindowById(extraClock.id)
            assertFalse(server.state.value.windows.any { it.id == extraClock.id })
            assertTrue(server.state.value.windows.any { it.id == "win_xclock_1" })
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun terminalBuiltinsDispatchPythonReplAndX11WmCommands() {
        val dummyX11 = X11ServerState()
        val bridge = BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "tier2-shell",
            detail = "Test sandbox bridge",
        )

        val r1 = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "repl x = 6 * 7",
            activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
            engineLabel = PythonContainerEngine.RUNTIME_LABEL,
            x11State = dummyX11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(r1.handled)
        assertTrue(r1.action is BuiltinAction.OpenPythonRepl)

        val r2 = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "python repl x + 8",
            activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
            engineLabel = PythonContainerEngine.RUNTIME_LABEL,
            x11State = dummyX11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(r2.handled)
        assertTrue(r2.output.contains("Out[2]: 50"))

        val rUi = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "repl ui",
            activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
            engineLabel = PythonContainerEngine.RUNTIME_LABEL,
            x11State = dummyX11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(BuiltinAction.OpenPythonRepl(openUi = true), rUi.action)

        val launchPlot = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-x11 xplot",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = PythonContainerEngine.RUNTIME_LABEL,
            x11State = dummyX11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(BuiltinAction.LaunchX11(X11AppKind.XPLOT), launchPlot.action)

        val wmTile = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-wm tile",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = PythonContainerEngine.RUNTIME_LABEL,
            x11State = dummyX11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(BuiltinAction.X11WmAction("tile", null), wmTile.action)

        val wmSpawn = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "wm spawn xhex",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = PythonContainerEngine.RUNTIME_LABEL,
            x11State = dummyX11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertEquals(BuiltinAction.X11WmAction("spawn", "xhex"), wmSpawn.action)
    }

    @Test
    fun pythonContainerScreenReplUiEvaluatesAndInspectsSession() {
        val session = QazPythonReplSession { tier4Dir }
        composeTestRule.setContent {
            var state by remember {
                mutableStateOf(
                    PythonLabUiState(
                        activeScriptName = "main.py",
                        availableScripts = listOf("main.py"),
                        scriptSource = "seed_val = 21",
                        replModeActive = false,
                    ),
                )
            }
            QazGemstoneTheme {
                PythonContainerScreen(
                    pythonState = state,
                    onLoadScript = {},
                    onUpdateSource = { src -> state = state.copy(scriptSource = src) },
                    onRunScript = {},
                    onUpdateReplInput = { input -> state = state.copy(replInput = input) },
                    onRunRepl = {
                        val turn = session.evaluate(state.replInput, tier4Dir)
                        val snap = turn.snapshot
                        state = state.copy(
                            replInput = if (turn.needsContinuation) "${state.replInput}\n    " else "",
                            replEntries = snap.entries,
                            replVariables = snap.variables,
                            replFunctions = snap.functions,
                            replClasses = snap.classes,
                            replHistory = snap.history,
                            replPrompt = snap.nextPrompt,
                        )
                    },
                    onSetReplMode = { active -> state = state.copy(replModeActive = active) },
                    onLoadScriptIntoRepl = {
                        val turn = session.loadScriptIntoSession(state.activeScriptName, state.scriptSource, tier4Dir)
                        val snap = turn.snapshot
                        state = state.copy(
                            replModeActive = true,
                            replEntries = snap.entries,
                            replVariables = snap.variables,
                            replFunctions = snap.functions,
                            replClasses = snap.classes,
                            replHistory = snap.history,
                        )
                    },
                    onResetRepl = {
                        val snap = session.reset(tier4Dir)
                        state = state.copy(
                            replEntries = snap.entries,
                            replVariables = snap.variables,
                            replFunctions = snap.functions,
                            replClasses = snap.classes,
                            replHistory = snap.history,
                        )
                    },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("python_mode_repl_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("python_repl_console").assertIsDisplayed()
        composeTestRule.onNodeWithTag("python_repl_inspector").assertIsDisplayed()

        composeTestRule.onNodeWithTag("python_repl_load_script_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("python_repl_vars_summary").assertTextContains("1 vars", substring = true)

        composeTestRule.onNodeWithTag("python_repl_input").performTextReplacement("seed_val * 2")
        composeTestRule.onNodeWithTag("python_repl_eval_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Out[2]: 42").assertIsDisplayed()
    }

    @Test
    fun x11DisplayScreenWmRendersMultipleWindowsWorkspacesAndTaskbar() {
        val server = X11DisplayServer()
        server.launchWindow(X11AppKind.XPLOT, allowDuplicate = false)
        server.launchWindow(X11AppKind.XHEX, allowDuplicate = false)
        try {
            composeTestRule.setContent {
                val x11State by server.state.collectAsState()
                QazGemstoneTheme {
                    X11DisplayScreen(
                        x11State = x11State,
                        ptyCount = 1,
                        mountCount = 4,
                        onToggleServer = {},
                        onLaunchWindow = { app -> server.launchWindow(app, allowDuplicate = false) },
                        onSpawnWindow = { app -> server.launchWindow(app, allowDuplicate = true) },
                        onFocusWindow = server::focusWindow,
                        onFocusWindowById = server::focusWindowById,
                        onMoveWindow = server::moveWindow,
                        onResizeWindow = server::resizeWindow,
                        onToggleMinimizeWindow = server::toggleMinimizeWindow,
                        onToggleMaximizeWindow = server::toggleMaximizeWindow,
                        onToggleShadeWindow = server::toggleShadeWindow,
                        onCloseWindow = server::closeWindow,
                        onCloseWindowById = server::closeWindowById,
                        onSwitchWorkspace = server::switchWorkspace,
                        onTileWindows = server::tileWorkspace,
                        onCascadeWindows = server::cascadeWorkspace,
                        onSetFloatLayout = { server.setLayoutMode(X11WmLayoutMode.FLOATING) },
                        onSnapWindow = server::snapWindow,
                    )
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("x11_wm_desktop").assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_wm_taskbar").assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_ws_btn_1").assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_ws_btn_2").assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_wm_tile_btn").assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_wm_cascade_btn").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_win_win_xclock_1").assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_win_win_xplot_2").assertIsDisplayed()
            composeTestRule.onNodeWithTag("x11_win_win_xhex_3").assertIsDisplayed()
            composeTestRule.onNodeWithTag("xplot_canvas").assertIsDisplayed()
            composeTestRule.onNodeWithTag("xhex_magic_badge").assertIsDisplayed()

            composeTestRule.onNodeWithTag("x11_wm_tile_btn").performClick()
            composeTestRule.waitForIdle()
            assertEquals(X11WmLayoutMode.TILING, server.state.value.layoutMode)
        } finally {
            server.shutdown()
        }
    }
}
