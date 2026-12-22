package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.engines.VimBufferState
import com.example.qaz.engines.VimEngine
import com.example.qaz.engines.VimFileLanguage
import com.example.qaz.engines.VimRecoveryManager
import com.example.qaz.model.AppCategory
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazPtySession
import com.example.qaz.terminal.QazVtTerminalEmulator
import com.example.qaz.terminal.TerminalSafetyInspector
import com.example.qaz.terminal.TerminalSecretsRedactor
import com.example.qaz.terminal.Utf8StreamDecoder
import com.example.qaz.ui.PythonContainerScreen
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.ui.VimEditorScreen
import com.example.qaz.ui.WorkbenchDiagnosticsAndMirrorDialog
import com.example.qaz.viewmodel.PythonLabUiState
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase75Phase7TerminalWorkbenchTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun vtEmulator_handlesAlternateScreen_cursorMovement_scrollRegion_eraseAndResize() {
        val vt = QazVtTerminalEmulator(columns = 40, rows = 8, maxScrollbackLines = 150)
        vt.feed("primary-line-1\nprimary-line-2")
        assertTrue(vt.snapshotText().contains("primary-line-1"))

        // Hide cursor + enter alternate screen (like vim/top)
        vt.feed("\u001B[?25l\u001B[?1049h")
        assertFalse(vt.cursorVisible)
        assertTrue(vt.isAlternateScreen)

        // Move cursor to row 2, col 3 and write, plus set scroll region rows 2..5
        vt.feed("\u001B[2;3HALT_ROW\u001B[2;5r")
        assertEquals(1..4, vt.scrollRegion())
        assertEquals("  ALT_ROW", vt.viewportLines()[1])

        // Erase line mode 2 clears active cursor row
        vt.feed("\u001B[2K")
        assertEquals("", vt.viewportLines()[1])

        // Exit alternate screen restores primary screen intact
        vt.feed("\u001B[?1049l\u001B[?25h")
        assertFalse(vt.isAlternateScreen)
        assertTrue(vt.cursorVisible)
        assertTrue(vt.snapshotText().contains("primary-line-1"))
        assertTrue(vt.snapshotText().contains("primary-line-2"))

        // Scrollback cap + resize clamping
        vt.configureScrollbackCap(100)
        for (i in 1..140) vt.feed("\nline-$i")
        assertTrue(vt.scrollbackSize() <= 100)

        vt.resize(newColumns = 24, newRows = 6)
        assertEquals(24, vt.columns)
        assertEquals(6, vt.rows)
        assertTrue(vt.cursorRow in 0 until 6)
        assertTrue(vt.cursorCol in 0 until 24)
    }

    @Test
    fun vtEmulator_wideUnicodeCombiningMarksEmojiAndSplitUtf8() {
        assertEquals(2, QazVtTerminalEmulator.displayWidth("漢"))
        assertEquals(2, QazVtTerminalEmulator.displayWidth("가"))
        assertEquals(1, QazVtTerminalEmulator.displayWidth("e\u0301")) // 'e' + combining acute
        assertEquals(2, QazVtTerminalEmulator.displayWidth("🚀"))

        // Split 4-byte emoji UTF-8 across two chunks
        val bytes = "hi 🚀!".toByteArray(Charsets.UTF_8)
        val decoder = Utf8StreamDecoder()
        val splitIndex = 5 // cuts mid-emoji
        val first = decoder.append(bytes.copyOfRange(0, splitIndex))
        val second = decoder.append(bytes.copyOfRange(splitIndex, bytes.size))
        val combined = first + second + decoder.finish()
        assertEquals("hi 🚀!", combined)
    }

    @Test
    fun ptySession_honestFallbackLabelAndCleanClose() {
        val states = mutableListOf<String>()
        val session = QazPtySession(
            onOutput = {},
            onState = { states += it },
        )
        assertTrue(
            session.engineModeLabel.contains("Rootless SH") ||
                session.engineModeLabel.contains("C++20 JNI PTY")
        )
        session.close()
        assertTrue(states.isEmpty() || states.last().isNotBlank())
    }

    @Test
    fun secretsRedactor_and_safetyInspector_coverTokensKeysPathsAndDestructiveCommands() {
        val sample = """
            Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.secretpayload.sig
            export API_KEY=sk-1234567890abcdef1234
            password=hunter2_secret
            path=/data/user/0/com.aistudio.qazgemstone.kxmpzq/files/qaz_home/key.pem
            -----BEGIN RSA PRIVATE KEY-----
            MIIEowIBAAKCAQEAnFakePrivateKeyMaterialHere
            -----END RSA PRIVATE KEY-----
        """.trimIndent()

        val preview = TerminalSecretsRedactor.redact(sample)
        assertTrue(preview.redactionCount >= 5)
        assertFalse(preview.redactedText.contains("eyJhbGciOiJIUzI1NiJ9.secretpayload.sig"))
        assertFalse(preview.redactedText.contains("sk-1234567890abcdef1234"))
        assertFalse(preview.redactedText.contains("hunter2_secret"))
        assertFalse(preview.redactedText.contains("com.aistudio.qazgemstone.kxmpzq"))
        assertFalse(preview.redactedText.contains("MIIEowIBAAKCAQEAnFakePrivateKeyMaterialHere"))
        assertTrue(preview.redactedText.contains("[REDACTED_PRIVATE_KEY_BLOCK]"))

        assertTrue(TerminalSafetyInspector.isMultilinePaste("echo a\necho b"))
        assertFalse(TerminalSafetyInspector.isMultilinePaste("echo single\n"))

        assertTrue(TerminalSafetyInspector.inspectCommand("rm -rf notes").requiresConfirmation)
        assertTrue(TerminalSafetyInspector.inspectCommand("qaz-rescue --reset").requiresConfirmation)
        assertTrue(TerminalSafetyInspector.inspectCommand("chmod 777 script.sh").requiresConfirmation)
        assertFalse(TerminalSafetyInspector.inspectCommand("qaz-probe").requiresConfirmation)
    }

    @Test
    fun pythonContainerEngine_honestRuntimeLabel_cancellation_timeoutAndOutputCap() {
        val root = File(appContext().filesDir, "test_py_root").apply { mkdirs() }
        assertTrue(PythonContainerEngine.RUNTIME_LABEL.contains("Not CPython", ignoreCase = true))

        // Cancel immediately mid-loop
        val cancelFlag = AtomicBoolean(true)
        val canceledRes = PythonContainerEngine.execute(
            script = "i = 0\nwhile i < 100:\n    i += 1\nprint(i)",
            storageRoot = root,
            cancelFlag = cancelFlag,
        )
        assertNotNull(canceledRes.error)
        assertTrue(canceledRes.error!!.contains("cancelled", ignoreCase = true))

        // Timeout limit enforced
        val timeoutRes = PythonContainerEngine.execute(
            script = "x = 0\nwhile True:\n    x += 1",
            storageRoot = root,
            maxSteps = 5_000_000,
            maxElapsedMs = 20L,
        )
        assertNotNull(timeoutRes.error)
        assertTrue(timeoutRes.error!!.contains("TimeoutError"))

        // Clean state after abnormal termination: subsequent valid run succeeds
        val okRes = PythonContainerEngine.execute(
            script = "import math\nprint(int(math.sqrt(81)))",
            storageRoot = root,
        )
        assertNull(okRes.error)
        assertEquals("9\n", okRes.stdout)
    }

    @Test
    fun languageAndWorkbenchEngine_adaptersProbeDiffPatchExportAndPackageTx() {
        val ctx = appContext()
        val adapters = QazLanguageAndWorkbenchEngine.LANGUAGE_ADAPTERS
        assertTrue(adapters.any { it.id == "python" && it.supportsLocalRun && !it.requiresHostBuildForApk })
        assertTrue(adapters.any { it.id == "cpp20" && it.supportsLocalRun && it.requiresHostBuildForApk })
        assertTrue(adapters.any { it.id == "kotlin" && it.supportsSyntax && !it.supportsLocalRun })

        val sampleApp = DesktopAppEntity(
            appId = "pkg_git_cli",
            name = "Git CLI",
            subtitle = "Version control suite",
            category = AppCategory.PACKAGE.name,
            iconKey = "terminal",
            launchTarget = "git --version",
            version = "2.44.0",
            sizeKb = 2048,
            isInstalled = true,
            pinnedToDesktop = true,
            sortOrder = 10,
        )
        val probeText = QazLanguageAndWorkbenchEngine.formatCapabilityProbeText(
            context = ctx,
            ptyCount = 1,
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            x11Running = false,
            allApps = listOf(sampleApp),
        )
        assertTrue(probeText.contains("Not CPython"))
        assertTrue(probeText.contains("not GNU Bash"))
        assertTrue(probeText.contains("installed APK code is immutable"))

        val mirror = QazLanguageAndWorkbenchEngine.BASELINE_MIRROR_FILES.first()
        val modified = mirror.baselineContent + "\n// operator note"
        QazLanguageAndWorkbenchEngine.saveMirrorWorkingCopy(ctx, mirror, modified)
        val diff = QazLanguageAndWorkbenchEngine.computeUnifiedDiff(mirror.path, mirror.baselineContent, modified)
        assertTrue(diff.contains("+ // operator note"))

        val patchFile = QazLanguageAndWorkbenchEngine.exportPatchBundle(ctx, "Phase 7 test", "16.0")
        assertTrue(patchFile.isFile)
        val json = JSONObject(patchFile.readText())
        assertFalse(json.getBoolean("modifiesInstalledApk"))
        assertEquals("16.0", json.getString("targetVersion"))

        val txPreview = QazLanguageAndWorkbenchEngine.previewPackageTransaction(sampleApp, isUpgrade = true)
        assertTrue(txPreview.sha256Digest.length == 16)
        assertTrue(txPreview.canRollback)
    }

    @Test
    fun vimEngine_languagesLocalSymbolsAndRecoveryPersistence() {
        val ctx = appContext()
        VimRecoveryManager.clearRecoverySnapshot(ctx)

        assertEquals(VimFileLanguage.JSON, VimEngine.inferLanguage("config.json"))
        assertEquals(VimFileLanguage.YAML, VimEngine.inferLanguage("pipeline.yaml"))
        assertEquals(VimFileLanguage.XML, VimEngine.inferLanguage("AndroidManifest.xml"))
        assertEquals(VimFileLanguage.MARKDOWN, VimEngine.inferLanguage("README.md"))
        assertEquals(VimFileLanguage.SHELL, VimEngine.inferLanguage("qaz.rc"))
        assertEquals(VimFileLanguage.KOTLIN, VimEngine.inferLanguage("MainActivity.kt"))

        val symbols = VimEngine.extractLocalSymbols(
            lines = listOf(
                "fun computeDigest(seed: String) {",
                "class QazMirrorNode",
                "val activeTier = 3",
            ),
            extraTexts = listOf("# Architecture Header\ndef helper_task():"),
        )
        assertTrue(symbols.contains("computeDigest"))
        assertTrue(symbols.contains("QazMirrorNode"))
        assertTrue(symbols.contains("activeTier"))
        assertTrue(symbols.contains("# Architecture Header"))
        assertTrue(symbols.contains("helper_task"))

        val dirtyState = VimBufferState(
            fileName = "scratch.kt",
            relativePath = "notes/scratch.kt",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            lines = listOf("fun recoveredFn() = 42"),
            dirty = true,
        )
        VimRecoveryManager.saveRecoverySnapshot(ctx, dirtyState)
        val loaded = VimRecoveryManager.loadRecoverySnapshot(ctx)
        assertNotNull(loaded)
        assertEquals("notes/scratch.kt", loaded!!.relativePath)
        assertTrue(loaded.text.contains("recoveredFn"))

        VimRecoveryManager.clearRecoverySnapshot(ctx)
        assertNull(VimRecoveryManager.loadRecoverySnapshot(ctx))
    }

    @Test
    fun terminalWorkspaceScreen_showsHonestShellChip_keymapDialog_safetyModal_andRedactedExportPreview() {
        val tab = TerminalTabUiState(
            sessionId = "s1",
            title = "Main",
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            workingDirectory = "home",
            statusLine = "RUNNING",
            engineLabel = "QAZ Rootless SH Bridge",
            transcript = "Authorization: Bearer secret_token_xyz_1234\nqaz> ok\n",
        )
        var dispatchedCommand: String? = null
        var exportedBody: String? = null
        var savedDeckCsv: String? = null

        composeTestRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(tab),
                    activeTabId = "s1",
                    fontSizeSp = 13,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { cmd, _ -> dispatchedCommand = cmd },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                    onSaveCustomProgrammerKeysCsv = { savedDeckCsv = it },
                    onExportTranscriptBody = { _, body -> exportedBody = body },
                )
            }
        }

        // Honest Android /system/bin/sh label visible
        composeTestRule.onNodeWithTag("terminal_runtime_honesty_chip")
            .assertIsDisplayed()
            .assertTextContains("Not GNU Bash", substring = true)

        // Open Keymap & Custom Deck dialog and save
        composeTestRule.onNodeWithTag("terminal_keymap_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("terminal_keymap_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("terminal_custom_deck_input").performTextReplacement("|,/,~,$")
        composeTestRule.onNodeWithTag("terminal_keymap_save_btn").performClick()
        assertEquals("|,/,~,$", savedDeckCsv)

        // Open Export Preview dialog and confirm redacted export
        composeTestRule.onNodeWithTag("terminal_export_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("terminal_export_preview_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("terminal_export_preview_text")
            .assertTextContains("[REDACTED_TOKEN]", substring = true)
        composeTestRule.onNodeWithTag("terminal_export_confirm_btn").performClick()
        val body = exportedBody!!
        assertTrue(body.contains("[REDACTED_TOKEN]"))
        assertFalse(body.contains("secret_token_xyz_1234"))

        // Destructive command confirmation modal blocks immediate dispatch
        composeTestRule.onNodeWithTag("terminal_command_input").performTextReplacement("rm -rf scratch")
        composeTestRule.onNodeWithTag("terminal_send_button").performClick()
        composeTestRule.onNodeWithTag("terminal_safety_confirm_dialog").assertIsDisplayed()
        assertNull(dispatchedCommand)
        composeTestRule.onNodeWithTag("terminal_safety_confirm_run").performClick()
        assertEquals("rm -rf scratch", dispatchedCommand)
    }

    @Test
    fun pythonUi_rendersBoundaryLabelCancelButtonAndCapabilitiesModal() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                PythonContainerScreen(
                    pythonState = PythonLabUiState(
                        activeScriptName = "demo.py",
                        scriptSource = "print(42)",
                        isRunning = true,
                    ),
                    onLoadScript = {},
                    onUpdateSource = {},
                    onRunScript = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("python_runtime_boundary_label")
            .assertIsDisplayed()
            .assertTextContains("Not CPython", substring = true)
        composeTestRule.onNodeWithTag("python_cancel_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("python_caps_btn").performClick()
        composeTestRule.onNodeWithText("QAZ Python Runtime Boundaries").assertIsDisplayed()
    }

    @Test
    fun vimEditor_rendersBufferTabsRecoveryBannerLanguageBadgeAndExplorerPanel() {
        val buf1 = VimBufferState(
            fileName = "Main.kt",
            relativePath = "notes/Main.kt",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            lines = listOf("fun launchShell() {}"),
            dirty = true,
        )
        val buf2 = VimBufferState(
            fileName = "config.yaml",
            relativePath = "notes/config.yaml",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            lines = listOf("tier: 3"),
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                VimEditorScreen(
                    vimState = buf1,
                    syntaxHighlightEnabled = true,
                    onUpdateText = {},
                    onTransform = {},
                    onExecuteCommand = {},
                    openBuffers = listOf(buf1, buf2),
                    activeBufferIndex = 0,
                    recoveredBannerPath = "notes/Main.kt",
                    workspaceFiles = listOf(IsolationTier.TIER_3_DEV_WORKFLOW to "notes/Main.kt"),
                )
            }
        }

        composeTestRule.onNodeWithTag("vim_recovery_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vim_buffer_tabs_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vim_language_badge_row").assertIsDisplayed()
        composeTestRule.onNodeWithText("Syntax").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vim_explorer_toggle_btn").performClick()
        composeTestRule.onNodeWithTag("vim_explorer_panel").assertIsDisplayed()
    }

    @Test
    fun workbenchMirrorDialog_showsImmutabilityNoticeAndComputesDiff() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                WorkbenchDiagnosticsAndMirrorDialog(
                    ptyCount = 1,
                    bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
                    x11Running = false,
                    allApps = emptyList(),
                    onRunTaskPreset = {},
                    onExportPatchNotice = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("workbench_diagnostics_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wb_tab_mirror").performClick()
        composeTestRule.onNodeWithTag("wb_mirror_apk_immutable_note")
            .assertIsDisplayed()
            .assertTextContains("NEVER alters installed APK", substring = true)
        composeTestRule.onNodeWithTag("wb_mirror_diff_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("wb_mirror_diff_text").performScrollTo().assertIsDisplayed()
    }
}
