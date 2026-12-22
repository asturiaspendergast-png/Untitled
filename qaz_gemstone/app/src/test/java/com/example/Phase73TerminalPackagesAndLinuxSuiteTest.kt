package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazHybridStorageEngine
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPackageCatalog
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.QazShellProfile
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TerminalCursorStyle
import com.example.qaz.model.TerminalSplitLayout
import com.example.qaz.terminal.AnsiTextParser
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.LinuxAppsSuiteScreen
import com.example.qaz.ui.PackageManagerScreen
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.qaz.viewmodel.QazTerminalPipelineEngine
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase73TerminalPackagesAndLinuxSuiteTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    @After
    fun tearDown() {
        QazHybridStorageEngine.shutdownAll()
    }

    @Test
    fun hybridSparseStorageProbeCrudResizeAndBootChainWork() {
        val context = appContext()
        val backend = QazHybridStorageEngine.backend(context)

        val probe = QazHybridStorageEngine.probeHybridStorage(context)
        assertTrue(probe.summary.contains("HYBRID PARALLEL STORAGE"))
        assertTrue(probe.ceilingGb >= 5.0)

        backend.mkdir("/testdir").getOrThrow()
        backend.writeText("/testdir/alpha.txt", "sparse_payload_gemstone").getOrThrow()
        assertEquals("sparse_payload_gemstone", backend.readText("/testdir/alpha.txt").getOrThrow())

        val nodes = backend.listdir("/testdir").getOrThrow()
        assertTrue(nodes.any { it.name == "alpha.txt" && !it.isDir })

        val stat = backend.stat("/testdir/alpha.txt")!!
        assertEquals(23L, stat.sizeBytes)

        backend.setCeilingGb(6.5).getOrThrow()
        assertEquals(6.5, QazHybridStorageEngine.probeHybridStorage(context).ceilingGb, 0.01)
        backend.setCeilingGb(5.0).getOrThrow()

        backend.flush().getOrThrow()
        backend.remove("/testdir/alpha.txt").getOrThrow()
        backend.remove("/testdir").getOrThrow()

        val stages = QazHybridStorageEngine.runBootChain(context, IsolationTier.TIER_2_TERMINAL_SHELL)
        assertEquals(5, stages.size)
        assertTrue(stages.all { it.status == "PASS" || it.status == "WARN" })
    }

    @Test
    fun commandRegistryAndUnixPipelinesWork() {
        val context = appContext()
        val bridge = BridgeStatus(false, false, "Rootless SH", "Ready")
        val x11 = X11ServerState()

        // Self-documenting registry: help --json, apropos, typo edit distance
        val helpJson = QazCommandRegistry.formatJsonReference()
        assertTrue(helpJson.contains("\"storage\""))
        assertTrue(helpJson.contains("\"boot-chain\""))

        val aproposMatches = QazCommandRegistry.apropos("sparse")
        assertTrue(aproposMatches.any { it.name == "storage" })

        val suggestions = QazCommandRegistry.suggestions("strage")
        assertTrue("Expected 'storage' suggestion, got $suggestions", "storage" in suggestions)

        // Multi-stage pipeline: echo | sort -u | wc
        val pipeOutcome = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "echo \"beta\\nalpha\\nbeta\\ngamma\" | sort -u | wc",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(pipeOutcome.handled)
        assertTrue("Expected lines=3 in '${pipeOutcome.output}'", pipeOutcome.output.contains("lines=3"))

        // Pipe into hash sha256 + cut + tr
        val hashOutcome = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "echo \"qaz\" | tr a-z A-Z | hash sha256",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(hashOutcome.handled)
        assertTrue("Expected SHA-256 in '${hashOutcome.output}'", hashOutcome.output.contains("SHA-256") && hashOutcome.output.contains("Hex  :"))

        // Redirection > / >>
        val splitPipes = QazTerminalPipelineEngine.splitPipelineStages("echo \"a|b\" | cut -d\"|\" -f2")
        assertEquals(2, splitPipes.size)

        // Hybrid bridge & host-open builtins
        val mountOut = QazTerminalBuiltins.evaluate(
            context, "mount", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList(),
        )
        assertTrue(mountOut.handled && mountOut.output.contains("/sparse"))

        val bootOut = QazTerminalBuiltins.evaluate(
            context, "boot-chain --run", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList(),
        )
        assertTrue(bootOut.handled && bootOut.output.contains("05-compositor-ipc"))

        val hostOpenOut = QazTerminalBuiltins.evaluate(
            context, "host-open qazdisk --freeform", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList(),
        )
        assertTrue(hostOpenOut.handled)
        val hostAction = hostOpenOut.action as BuiltinAction.HostOpen
        assertEquals(DesktopRoute.LINUX_SUITE, hostAction.route)
        assertEquals(LinuxAppKind.STORAGE, hostAction.linuxApp)
        assertTrue(hostAction.freeform)

        val profileOut = QazTerminalBuiltins.evaluate(
            context, "qaz-profile new py_l4", IsolationTier.TIER_2_TERMINAL_SHELL, "SH", x11, bridge, emptyList(), emptyList(), emptyList(),
        )
        assertTrue(profileOut.handled)
        assertEquals(QazShellProfile.PYTHON_L4, (profileOut.action as BuiltinAction.CreateProfileTab).profile)
    }

    @Test
    fun ansiSgrTruecolorOsc8AndLinkExtractionWork() {
        val raw = "\u001B[1;38;2;56;232;255mHELLO\u001B[0m \u001B]8;;https://qaz.local/docs\u0007Docs\u001B]8;;\u0007"
        val stripped = AnsiTextParser.stripAnsi(raw)
        assertEquals("HELLO Docs", stripped)

        val links = AnsiTextParser.extractLinks(raw)
        assertTrue("https://qaz.local/docs" in links)

        val annotated = AnsiTextParser.parseToAnnotatedString(raw, theme = TerminalColorTheme.NEON_DISTRICT)
        assertTrue(annotated.text.contains("HELLO Docs"))
    }

    @Test
    fun packagesCatalogUpdatesAndLinuxAppsSeedCountWork() = runBlocking {
        val context = appContext()
        val seededPackages = QazPackageCatalog.seededPackageEntities()
        assertEquals(12, seededPackages.size)

        val updates = QazPackageCatalog.availableUpdates(seededPackages)
        assertTrue(updates.isNotEmpty())
        val firstUpdate = updates.first().first
        assertTrue(QazPackageCatalog.hasUpdate(firstUpdate))

        val upgraded = QazPackageCatalog.upgradedEntity(firstUpdate)
        assertFalse(QazPackageCatalog.hasUpdate(upgraded))
        assertTrue(upgraded.isInstalled)

        // Verify all 16 LinuxAppKind tools
        assertEquals(16, LinuxAppKind.entries.size)

        // Verify DB seeding has 12 packages and 16 linux apps
        val db = QazDatabase.get(context)
        QazDatabase.seedDefaultsIfEmpty(db)
        val all = db.desktopAppDao().getAllOnce()
        val pkgCount = all.count { it.category == AppCategory.PACKAGE.name || it.category == AppCategory.X11_APP.name }
        val linuxCount = all.count { it.category == AppCategory.LINUX_APP.name }
        assertEquals(12, pkgCount)
        assertEquals(16, linuxCount)
    }

    @Test
    fun terminalMultiplexToolsAndPackageManagerAndLinuxSuiteCompose() {
        val seeded = QazPackageCatalog.seededPackageEntities()
        val tab1 = TerminalTabUiState("t1", "Shell 1", IsolationTier.TIER_2_TERMINAL_SHELL, "", "READY", "Rootless SH", "$ storage status\nhttps://example.com")
        val tab2 = TerminalTabUiState("t2", "Python L4", IsolationTier.TIER_4_PYTHON_STORAGE, "", "READY", "Rootless SH", "$ pwd\n~")

        var selectedLayout = TerminalSplitLayout.SINGLE
        var broadcastToggled = false
        var cursorCycled = false
        var lineNumbersToggled = false
        var bookmarkLine = -1
        var upgradedAll = false
        var checkedUpdates = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(tab1, tab2),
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
                    splitLayout = selectedLayout,
                    onSelectSplitLayout = { selectedLayout = it },
                    cursorStyle = TerminalCursorStyle.BLOCK,
                    onCycleCursorStyle = { cursorCycled = true },
                    lineNumbersEnabled = false,
                    onToggleLineNumbers = { lineNumbersToggled = true },
                    broadcastMode = false,
                    onToggleBroadcastMode = { broadcastToggled = true },
                    onAddBookmark = { _, line -> bookmarkLine = line },
                )
            }
        }

        composeTestRule.onNodeWithTag("terminal_split_toggle_button").performClick()
        assertEquals(TerminalSplitLayout.SPLIT_HORIZONTAL, selectedLayout)

        composeTestRule.onNodeWithTag("terminal_bookmark_btn").performClick()
        assertTrue(bookmarkLine > 0)

        composeTestRule.onNodeWithTag("terminal_tools_drawer_toggle").performClick()
        composeTestRule.onNodeWithTag("terminal_broadcast_toggle").performClick()
        assertTrue(broadcastToggled)

        composeTestRule.onNodeWithTag("terminal_cursor_btn").performClick()
        assertTrue(cursorCycled)

        composeTestRule.onNodeWithTag("terminal_linenum_btn").performClick()
        assertTrue(lineNumbersToggled)

        composeTestRule.onNodeWithTag("terminal_search_toggle").performClick()
        composeTestRule.onNodeWithTag("terminal_search_regex_toggle").assertIsDisplayed()
    }

    @Test
    fun packageManagerUpdatesAndFiltersCompose() {
        val seeded = QazPackageCatalog.seededPackageEntities()
        var upgradedAll = false
        var checkedUpdates = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                PackageManagerScreen(
                    allApps = seeded,
                    onSetPackageInstalled = { _, _ -> },
                    onTogglePinned = {},
                    onLaunchApp = {},
                    onUpgradeAllPackages = { upgradedAll = true },
                    onCheckUpdates = { checkedUpdates = true },
                )
            }
        }
        composeTestRule.onNodeWithTag("pkg_check_updates_btn").performClick()
        assertTrue(checkedUpdates)
        composeTestRule.onNodeWithTag("pkg_upgrade_all_btn").performClick()
        assertTrue(upgradedAll)
    }

    @Test
    fun linuxSuiteNewQazdiskPanelComposes() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                LinuxAppsSuiteScreen(
                    activeLinuxApp = LinuxAppKind.STORAGE,
                    activeTier = IsolationTier.TIER_4_PYTHON_STORAGE,
                    ptyCount = 2,
                    openWindowCount = 1,
                    isMediaPlaying = false,
                    installedPkgCount = 6,
                    isLinuxDesktopMode = false,
                    onSelectLinuxApp = {},
                    onOpenInVim = { _, _ -> },
                    onRunInTerminal = {},
                    onBackToDesktop = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("linux_panel_qazdisk").assertIsDisplayed()
    }
}
