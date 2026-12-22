package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.AndroidQuickTileStatus
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.VimEngine
import com.example.qaz.engines.VimSyntaxTheme
import com.example.qaz.engines.X11ServerState
import com.example.qaz.messenger.QazMessengerStore
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.power.PowerHistoryTracker
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerProfile
import com.example.qaz.power.PowerSample
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.terminal.AnsiTextParser
import com.example.qaz.ui.DualFilesScreen
import com.example.qaz.ui.EmoticonCategory
import com.example.qaz.ui.MessengerScreen
import com.example.qaz.ui.PowerManagerScreen
import com.example.qaz.ui.QazCompanionScreen
import com.example.qaz.ui.QazEmoticonCatalog
import com.example.qaz.ui.QazGlassQuickShade
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.ui.VimEditorScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.DualFilesExtras
import com.example.qaz.viewmodel.FilesBrowserUiState
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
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
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase64ComprehensiveUpgradesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    @Test
    fun pythonTier4ModulesExceptionsComprehensionsSlicingAndRecursionGuardWork() {
        val tier4Dir = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val script = """
            import random
            import hashlib
            import statistics
            import re
            import datetime

            nums = [1, 2, 3, 4, 5]
            evens_sq = [x * x for x in nums if x % 2 == 0]
            assert len(evens_sq) == 2 and evens_sq[0] == 4, "list comp failed"

            rev = nums[::-1]
            assert rev[0] == 5 and rev[-1] == 1, "slice failed"

            total = 10
            total += 5
            total -= 3
            assert total == 12, "aug assign failed"

            pairs = [[1, "a"], [2, "b"]]
            acc = []
            for k, v in pairs:
                acc.append(f"{k}:{v}")

            caught = ""
            fin_hit = False
            try:
                assert 1 == 2, "boom"
            except Exception as err:
                caught = str(err)
            finally:
                fin_hit = True

            digest = hashlib.sha256("qaz")
            mean_val = statistics.mean([10, 20, 30])
            found = re.findall("[0-9]+", "v12_b34")
            rnd = random.randint(1, 3)
            now_s = datetime.now()
            print(f"comp={evens_sq}|acc={','.join(acc)}|caught={caught}|fin={fin_hit}|sha={len(digest)}|mean={mean_val}|re={','.join(found)}|rnd={rnd}|dt={len(now_s) > 0}")
        """.trimIndent()

        val result = PythonContainerEngine.execute(script = script, storageRoot = tier4Dir)
        assertNull("Expected clean run, got error: ${result.error}", result.error)
        assertTrue(result.stdout.contains("comp=[4, 16]"))
        assertTrue(result.stdout.contains("acc=1:a,2:b"))
        assertTrue(result.stdout.contains("caught=boom"))
        assertTrue(result.stdout.contains("fin=True"))
        assertTrue(result.stdout.contains("sha=64"))
        assertTrue(result.stdout.contains("mean=20.0"))
        assertTrue(result.stdout.contains("re=12,34"))
        assertTrue(result.stdout.contains("dt=True"))

        val overflowScript = """
            def inf(n):
                return inf(n + 1)
            inf(1)
        """.trimIndent()
        val overflowRes = PythonContainerEngine.execute(script = overflowScript, storageRoot = tier4Dir)
        assertNotNull("Expected recursion guard error", overflowRes.error)
    }

    @Test
    fun vimEngineRedoTabWidthThemesAndSubstituteWork() {
        val loaded = VimEngine.openText(
            fileName = "main.py",
            relativePath = "scripts/main.py",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            content = "    def foo():\n    return foo",
        )
        val afterIndent = VimEngine.enterInsert(loaded, openNewLineBelow = true)
        assertEquals("    ", afterIndent.lines[1])

        val undone = VimEngine.undo(afterIndent)
        assertEquals(2, undone.lines.size)
        val redone = VimEngine.redo(undone)
        assertEquals(3, redone.lines.size)

        val toggledTab = VimEngine.toggleTabWidth(redone)
        assertEquals(2, toggledTab.tabWidth)
        val nextTheme = VimEngine.cycleSyntaxTheme(toggledTab)
        assertEquals(VimSyntaxTheme.DRACULA, nextTheme.syntaxTheme)

        val cmd = VimEngine.parseSubstituteCommand("%s/foo/bar/g")
        assertNotNull(cmd)
        val replaced = VimEngine.substituteAll(loaded, cmd!!.pattern, cmd.replacement, cmd.global, cmd.ignoreCase)
        assertTrue(replaced.lines.all { !it.contains("foo") && it.contains("bar") })

        composeTestRule.setContent {
            QazGemstoneTheme {
                VimEditorScreen(
                    vimState = loaded.copy(tier = IsolationTier.TIER_1_SANDBOX_ROOT, safUri = null),
                    syntaxHighlightEnabled = true,
                    onUpdateText = {},
                    onTransform = {},
                    onExecuteCommand = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("vim_readonly_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vim_redo_btn").assertExists()
        composeTestRule.onNodeWithTag("vim_tabwidth_btn").assertExists()
        composeTestRule.onNodeWithTag("vim_theme_btn").assertExists()
        composeTestRule.onNodeWithTag("vim_replace_toggle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("vim_replace_find_input").assertIsDisplayed()
    }

    @Test
    fun ansi256TrueColorBuiltinsAndTerminalControlsWork() {
        val styled = AnsiTextParser.parseToAnnotatedString(
            raw = "\u001b[38;5;196mRED256\u001b[0m \u001b[38;2;12;240;180mTRUE\u001b[0m [L4] https://example.org",
            theme = TerminalColorTheme.NEON_DISTRICT,
        )
        assertTrue(styled.text.contains("RED256"))
        assertTrue(styled.text.contains("TRUE"))
        assertTrue(styled.spanStyles.size >= 4)

        val tier = IsolationTier.TIER_3_DEV_WORKFLOW
        val x11 = X11ServerState()
        val bridge = ManagedBridgeAdapter.inspectStatus(false)

        IsolationPolicyGuard.writeFileText(context, tier, "sample_p64.json", "{\"a\":1,\"b\":[2,3]}")
        IsolationPolicyGuard.writeFileText(context, tier, "sample_p64.csv", "col1,col2\nalpha,42")

        val jqRes = QazTerminalBuiltins.evaluate(context, "qaz-jq sample_p64.json", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(jqRes.output.contains("\"a\": 1"))
        val csvRes = QazTerminalBuiltins.evaluate(context, "qaz-csv sample_p64.csv", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(csvRes.output.contains("col1") && csvRes.output.contains("alpha"))
        val whichRes = QazTerminalBuiltins.evaluate(context, "which qaz-jq", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(whichRes.output.contains("QAZ Gemstone shell builtin"))
        val uptimeRes = QazTerminalBuiltins.evaluate(context, "uptime", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(uptimeRes.output.contains("Device Uptime"))
        val dateRes = QazTerminalBuiltins.evaluate(context, "date -u", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertTrue(dateRes.output.contains("Z"))
        val llmAsk = QazTerminalBuiltins.evaluate(context, "qaz-llm ask status", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.AskOfflineLlm("status"), llmAsk.action)
        val llmProbe = QazTerminalBuiltins.evaluate(context, "qaz-llm probe 8080", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.ProbeLoopbackLlm("http://127.0.0.1:8080"), llmProbe.action)
        val ampEq = QazTerminalBuiltins.evaluate(context, "qaz-amp eq synthwave", tier, "SH", x11, bridge, emptyList(), emptyList(), emptyList())
        assertEquals(BuiltinAction.SkullGemsControl("eq", "synthwave"), ampEq.action)

        IsolationPolicyGuard.deleteEntry(context, tier, "sample_p64.json")
        IsolationPolicyGuard.deleteEntry(context, tier, "sample_p64.csv")

        var renamedTo = ""
        val tab = TerminalTabUiState(
            sessionId = "tab1",
            title = "Shell 1",
            tier = tier,
            workingDirectory = "",
            statusLine = "READY",
            engineLabel = "SH",
            transcript = "$ qaz-info",
            history = listOf("qaz-info", "qaz-jq sample.json"),
        )
        composeTestRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(tab),
                    activeTabId = "tab1",
                    fontSizeSp = 13,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { _, _ -> },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                    onRenameTab = { _, title -> renamedTo = title },
                )
            }
        }
        composeTestRule.onNodeWithTag("terminal_reverse_search_btn").performClick()
        composeTestRule.onNodeWithTag("terminal_reverse_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("terminal_palette_btn").performClick()
        composeTestRule.onNodeWithTag("terminal_palette_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("terminal_palette_close").performClick()
        composeTestRule.onNodeWithTag("terminal_rename_tab_btn").performClick()
        composeTestRule.onNodeWithTag("terminal_rename_tab_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("terminal_rename_tab_input").performTextClearance()
        composeTestRule.onNodeWithTag("terminal_rename_tab_input").performTextInput("Shell 1_build")
        composeTestRule.onNodeWithTag("terminal_rename_tab_save").performClick()
        assertEquals("Shell 1_build", renamedTo)
    }

    @Test
    fun emoticonsMessengerReactionsExportAndGlassShadeWork() {
        assertEquals(24, QazEmoticonCatalog.items.size)
        EmoticonCategory.entries.forEach { cat ->
            assertTrue("Category $cat should have items", QazEmoticonCatalog.byCategory(cat).isNotEmpty())
        }

        val channels = QazMessengerStore.loadOrSeed(context)
        assertTrue(channels.any { it.id == "ch_dev_builds" })
        assertTrue(channels.any { it.id == "ch_skullgems" })

        val ch = channels.first()
        val msgId = ch.messages.first().id
        val reacted = QazMessengerStore.toggleReaction(channels, ch.id, msgId, "gem")
        assertEquals(1, reacted.first().messages.first().reactions["gem"])

        val exportRel = QazMessengerStore.exportChannelMarkdown(context, reacted.first()).getOrThrow()
        assertTrue(exportRel.startsWith("chats/"))
        val exportedFile = IsolationPolicyGuard.resolveSafePath(context, IsolationTier.TIER_3_DEV_WORKFLOW, exportRel).getOrThrow()
        assertTrue(exportedFile.exists())
        exportedFile.delete()

        var reactedTag = ""
        var exportedId = ""
        composeTestRule.setContent {
            QazGemstoneTheme {
                MessengerScreen(
                    messengerState = com.example.qaz.messenger.MessengerUiState(channels = reacted, activeChannelId = ch.id),
                    onToggleReaction = { _, _, key -> reactedTag = key },
                    onExportChannel = { id -> exportedId = id },
                )
            }
        }
        composeTestRule.onNodeWithTag("messenger_search_toggle").performClick()
        composeTestRule.onNodeWithTag("messenger_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("messenger_search_toggle").performClick()
        composeTestRule.onNodeWithTag("messenger_export_md_btn").performClick()
        assertEquals(ch.id, exportedId)
        composeTestRule.onNodeWithTag("messenger_react_${msgId}_gem").performScrollTo().performClick()
        assertEquals("gem", reactedTag)
    }

    @Test
    fun glassShadeQuickTilesAndMiniSkullGemsWork() {
        var termClicked = false
        var playClicked = false
        val hotState = QazDesktopUiState(
            deviceSnapshot = DeviceSnapshot(
                power = PowerThermalMetrics(batteryPercent = 77, thermalState = ThermalState.MODERATE)
            ),
        )
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazGlassQuickShade(
                    state = hotState,
                    tileStatus = AndroidQuickTileStatus(
                        networkLabel = "Wi-Fi",
                        isWifiConnected = true,
                        isCellularConnected = false,
                        bluetoothEnabled = true,
                        batteryPercent = 77,
                        batterySaverOn = false,
                    ),
                    tierMode = TierSelectionMode.AUTO,
                    onSelectTierMode = {},
                    onSelectLayoutMode = {},
                    onLaunchQuickTile = {},
                    onSelectOperatorProfile = {},
                    onSelectPowerProfile = {},
                    onToggleAudio = {},
                    onSetAudioVolume = {},
                    onOpenPowerManager = {},
                    onCollapse = {},
                    onPinAndroidTemplate = {},
                    onAddCustomShortcut = { _, _ -> },
                    onRemoveShortcut = {},
                    onLaunchAndroidTarget = { _, _ -> },
                    onOpenTerminal = { termClicked = true },
                    onMediaPlayPause = { playClicked = true },
                )
            }
        }
        composeTestRule.onNodeWithTag("shade_close_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shade_thermal_warn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shade_mini_skullgems").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("shade_media_play_pause").performScrollTo().performClick()
        assertTrue(playClicked)
        composeTestRule.onNodeWithTag("quick_tile_terminal").performScrollTo().performClick()
        assertTrue(termClicked)
    }

    @Test
    fun powerHistorySparklineAndActionsWork() {
        var samples = emptyList<PowerSample>()
        repeat(65) { i ->
            val snap = DeviceSnapshot(
                capturedAtMs = i.toLong(),
                memory = MemoryMetrics(deviceTotalBytes = 1000L, deviceAvailableBytes = 400L, jvmUsedBytes = 50L, jvmMaxBytes = 100L),
                power = PowerThermalMetrics(batteryPercent = (90 - (i % 20)), thermalState = ThermalState.NONE),
            )
            samples = PowerHistoryTracker.appendSample(samples, snap)
        }
        assertEquals(PowerHistoryTracker.MAX_SAMPLES, samples.size)

        val diagRel = PowerHistoryTracker.exportDiagnosticsJson(
            context = context,
            snapshot = DeviceSnapshot(),
            powerPolicy = PowerPolicy.forProfile(PowerProfile.BALANCED),
            activePtyCount = 2,
            historyCount = samples.size,
        ).getOrThrow()
        assertTrue(diagRel.startsWith("volumes/diagnostics/"))
        val diagFile = IsolationPolicyGuard.resolveSafePath(context, IsolationTier.TIER_4_PYTHON_STORAGE, diagRel).getOrThrow()
        assertTrue(diagFile.exists())
        diagFile.delete()

        val tempCache = File(context.cacheDir, "phase64_idle_tmp.bin").apply { writeText("12345") }
        val freed = PowerHistoryTracker.trimAppIdleCaches(context)
        assertTrue(freed >= 5L && !tempCache.exists())

        composeTestRule.setContent {
            QazGemstoneTheme {
                PowerManagerScreen(
                    snapshot = DeviceSnapshot(),
                    powerPolicy = PowerPolicy.forProfile(PowerProfile.BALANCED),
                    recommendations = emptyList(),
                    activePtyCount = 1,
                    openFloatingWindowCount = 0,
                    isMediaPlaying = false,
                    isX11Running = false,
                    onSelectProfile = {},
                    onExecuteAction = {},
                    onTrimScrollback = {},
                    onPauseMedia = {},
                    onStopX11 = {},
                    onRefreshTelemetry = {},
                    onOpenHud = {},
                    onOpenAndroidPowerSettings = {},
                    powerHistory = samples,
                )
            }
        }
        composeTestRule.onNodeWithTag("power_manager_screen").performScrollToNode(hasTestTag("power_sparkline_card"))
        composeTestRule.onNodeWithTag("power_sparkline_card").assertExists()
        composeTestRule.onNodeWithTag("power_manager_screen").performScrollToNode(hasTestTag("power_profile_selector"))
        composeTestRule.onNodeWithTag("power_compare_toggle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("power_manager_screen").performScrollToNode(hasTestTag("power_actions_card"))
        composeTestRule.onNodeWithTag("power_action_trim_cache").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("power_export_json_btn").performScrollTo().assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp")
    fun dualFilesSanitizeDuplicateZipInspectAndUiWork() {
        assertEquals("a_b_c.txt", DualFilesExtras.sanitizeExportFilename("a/b:c.txt"))
        val tier3 = IsolationTier.TIER_3_DEV_WORKFLOW
        IsolationPolicyGuard.writeFileText(context, tier3, "notes/dup_src.txt", "hello")
        val dupRel = DualFilesExtras.duplicateContainerFile(context, tier3, "notes/dup_src.txt").getOrThrow()
        assertEquals("notes/dup_src_copy.txt", dupRel)
        val zipFile = IsolationPolicyGuard.resolveSafePath(context, tier3, "notes/sample_p64.zip").getOrThrow()
        ZipOutputStream(zipFile.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("inside.txt"))
            zos.write("zip_payload".toByteArray())
            zos.closeEntry()
        }
        val zipReport = DualFilesExtras.inspectZipEntries(zipFile).getOrThrow()
        assertEquals(1, zipReport.entryCount)
        assertEquals("inside.txt", zipReport.entries.first().first)
        IsolationPolicyGuard.deleteEntry(context, tier3, "notes/dup_src.txt")
        IsolationPolicyGuard.deleteEntry(context, tier3, dupRel)
        zipFile.delete()

        composeTestRule.setContent {
            QazGemstoneTheme {
                DualFilesScreen(
                    filesState = FilesBrowserUiState(
                        activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
                        containerEntries = listOf(FileEntry("script.py", "script.py", false, 42L, isSaf = false)),
                    ),
                    volumeMounts = emptyList(),
                    onSelectTier = {},
                    onOpenContainerDir = {},
                    onNavigateUp = {},
                    onRefreshContainer = {},
                    onCreateContainerItem = { _, _ -> },
                    onDeleteContainerItem = {},
                    onInspectContainerFile = {},
                    onDismissPreview = {},
                    onOpenInVim = { _, _ -> },
                    onRunPythonInTerminal = { _, _ -> },
                    onPickSafFolder = {},
                    onSelectMount = {},
                    onRefreshSaf = {},
                    onCreateSafItem = { _, _ -> },
                    onDeleteSafItem = {},
                    onOpenSafInVim = {},
                    onImportSafToTier4 = {},
                    onUnmountVolume = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("files_vfs_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("files_sort_chip").performClick()
        composeTestRule.onNodeWithTag("files_duplicate_script.py").assertIsDisplayed()
    }

    @Test
    fun companionInterpolationSearchExportAndInspectWork() {
        val personaJson = """
            {
              "name": "QAZ Phase64",
              "greeting": "Gemstone core online!",
              "rules": [
                { "match": "status", "reply": "Tier={tier} Track={track} PTYs={pty_count} Model={model}" }
              ]
            }
        """.trimIndent()
        val parsedManifest = LocalLlmBridge.parseModelHeader(
            fileName = "persona.json",
            headerBytes = personaJson.toByteArray(),
            fileSizeBytes = personaJson.length.toLong(),
            sha256 = "abc",
        )
        assertEquals("Gemstone core online!", parsedManifest.personaGreeting)
        val interp = LocalLlmBridge.evaluateJsonRulesText(
            jsonText = personaJson,
            prompt = "status",
            contextTokens = mapOf("tier" to "L4", "track" to "Neon", "pty_count" to "3", "model" to "QAZ Phase64"),
        )
        assertEquals("Tier=L4 Track=Neon PTYs=3 Model=QAZ Phase64", interp)

        var exportedComp = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazCompanionScreen(
                    companionState = QazCompanionUiState(
                        loadedManifest = OfflineLlmManifest(
                            fileName = "persona.json",
                            format = OfflineModelFormat.JSON_MANIFEST,
                            fileSizeBytes = 128L,
                            sha256 = "deadbeef",
                            isValidHeader = true,
                            statusDetail = "OK",
                            importedAtMs = 1L,
                            safUri = "file:///persona.json",
                            personaGreeting = "Gemstone core online!",
                        ),
                    ),
                    onExportChat = { exportedComp = true },
                )
            }
        }
        composeTestRule.onNodeWithTag("companion_search_toggle").performClick()
        composeTestRule.onNodeWithTag("companion_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("companion_export_md_btn").performClick()
        assertTrue(exportedComp)
        composeTestRule.onNodeWithTag("companion_inspect_model_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("companion_inspect_dialog").assertIsDisplayed()
    }
}
