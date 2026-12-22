package com.example

import android.app.Application
import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazComplianceAndSbomCatalog
import com.example.qaz.core.QazCrashAndErrorRecorder
import com.example.qaz.core.QazDiagnosticsBundleExporter
import com.example.qaz.core.QazHybridStorageEngine
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.engines.VimRecoveryManager
import com.example.qaz.engines.X11ServerState
import com.example.qaz.messenger.QazMessengerStore
import com.example.qaz.messenger.QazStickerPackEngine
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.IsolationTier
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.terminal.QazVtTerminalEmulator
import com.example.qaz.theme.QazThemePackageManager
import com.example.qaz.ui.FreeformWindowStage
import com.example.qaz.ui.QazThemeStudioOverlay
import com.example.qaz.ui.SettingsScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.qaz.viewmodel.QazWindowManagerHelper
import com.example.ui.theme.QazGemstoneTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase76Phases1To7HardeningAndUpgradesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun corruptJsonRecovery_quarantinesMalformedStateAcrossLlmMessengerStickersAndVim() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)

        // 1. LocalLlmBridge manifest & chat history
        val llmManifest = LocalLlmBridge.manifestFile(ctx).apply {
            parentFile?.mkdirs()
            writeText("{ broken json")
        }
        assertNull(LocalLlmBridge.loadManifest(ctx))
        assertFalse(llmManifest.exists())
        assertTrue(llmManifest.parentFile?.listFiles()?.any { it.name.startsWith("${llmManifest.name}.corrupt.") } == true)

        val llmChat = LocalLlmBridge.chatFile(ctx).apply {
            parentFile?.mkdirs()
            writeText("[[[corrupt")
        }
        val greeting = LocalLlmBridge.loadChatHistory(ctx)
        assertTrue(greeting.isNotEmpty())
        assertFalse(llmChat.exists())

        // 2. OfflineModelInspector registry
        val registryFile = OfflineModelInspector.registryFile(ctx).apply {
            parentFile?.mkdirs()
            writeText("{not-an-array")
        }
        assertTrue(OfflineModelInspector.loadRegistry(ctx).isEmpty())
        assertFalse(registryFile.exists())

        // 3. Messenger channels.json
        val channelsFile = QazMessengerStore.storeFile(ctx).apply {
            parentFile?.mkdirs()
            writeText("not-json-array")
        }
        val fallbackChannels = QazMessengerStore.loadOrSeed(ctx)
        assertTrue(fallbackChannels.isNotEmpty())
        assertFalse(channelsFile.exists())

        // 4. Sticker packs JSON
        val stickerFile = QazStickerPackEngine.stateFile(ctx).apply {
            parentFile?.mkdirs()
            writeText("{invalid-object")
        }
        val fallbackStickerState = QazStickerPackEngine.loadState(ctx)
        assertTrue(fallbackStickerState.favoriteIds.isNotEmpty())
        assertFalse(stickerFile.exists())

        // 5. Vim recovery snapshot JSON
        val vimRecFile = File(QazTerminalHome.tierDir(ctx, IsolationTier.TIER_3_DEV_WORKFLOW), ".qaz_vim_recovery.json").apply {
            parentFile?.mkdirs()
            writeText("{corrupt_vim")
        }
        assertNull(VimRecoveryManager.loadRecoverySnapshot(ctx))
        assertFalse(vimRecFile.exists())
    }

    @Test
    fun crashAndErrorRecorder_enforcesConsent_sanitizesSecretsAndClears() {
        val ctx = appContext()
        QazCrashAndErrorRecorder.clearConsentedErrors(ctx)

        val secretThrow = IllegalStateException(
            "Bearer eyJhbGciOiJIUzI1NiJ9.secretpayload.sig for admin@example.com at /data/user/0/com.aistudio.qazgemstone.kxmpzq/files/key.pem"
        )

        // Consent OFF -> returns false and persists nothing
        assertFalse(
            QazCrashAndErrorRecorder.recordConsentedError(
                context = ctx,
                consentGranted = false,
                component = "OfflineBridge",
                throwable = secretThrow,
            )
        )
        assertTrue(QazCrashAndErrorRecorder.loadConsentedErrors(ctx).isEmpty())

        // Consent ON -> persists redacted error
        assertTrue(
            QazCrashAndErrorRecorder.recordConsentedError(
                context = ctx,
                consentGranted = true,
                component = "OfflineBridge",
                throwable = secretThrow,
            )
        )
        val saved = QazCrashAndErrorRecorder.loadConsentedErrors(ctx)
        assertEquals(1, saved.size)
        val msg = saved.first().message
        assertFalse(msg.contains("secretpayload"))
        assertFalse(msg.contains("admin@example.com"))
        assertFalse(msg.contains("/data/user/0/"))
        assertTrue(msg.contains("<redacted-email>"))
        assertTrue(msg.contains("[REDACTED_APP_SANDBOX]") || msg.contains("<app-private>"))

        QazCrashAndErrorRecorder.clearConsentedErrors(ctx)
        assertTrue(QazCrashAndErrorRecorder.loadConsentedErrors(ctx).isEmpty())
    }

    @Test
    fun diagnosticsBundleExporter_andSbomCatalog_omitChatsAndReportAccurateInventory() {
        val ctx = appContext()
        val prefs = QazUserPreferences(errorReportingConsent = false, desktopIconSizeDp = 72)
        val bridge = ManagedBridgeAdapter.inspectStatus(false)
        val snapshot = DeviceSnapshot()

        val (healthy, detail) = QazDiagnosticsBundleExporter.validateWorkspaceArchive(ctx)
        assertTrue(healthy)
        assertTrue(detail.contains("L1"))
        assertTrue(detail.contains("L4"))

        val bundle = QazDiagnosticsBundleExporter.buildBundleJson(
            context = ctx,
            preferences = prefs,
            deviceSnapshot = snapshot,
            ptyCount = 2,
            bridgeStatus = bridge,
            x11Running = false,
            activeModelSummary = "phi-3-mini-4k-instruct-q4_k_m.gguf",
            allApps = emptyList(),
            plugins = emptyList(),
        )
        assertFalse(bundle.getBoolean("chatTranscriptsIncluded"))
        assertEquals(BuildConfig.VERSION_NAME, bundle.getString("versionName"))
        assertEquals(BuildConfig.VERSION_CODE, bundle.getInt("versionCode"))
        assertEquals(72, bundle.getJSONObject("workspace").getInt("desktopIconSizeDp"))

        assertEquals(2, QazComplianceAndSbomCatalog.permissionAudit.size)
        assertTrue(QazComplianceAndSbomCatalog.permissionAudit.any { it.permission == "android.permission.INTERNET" })
        assertTrue(QazComplianceAndSbomCatalog.permissionAudit.any { it.permission == "android.permission.ACCESS_NETWORK_STATE" })
        assertEquals(12, QazComplianceAndSbomCatalog.sbomEntries.size)
        assertTrue(QazComplianceAndSbomCatalog.sbomEntries.any { it.coordinate.contains("llama.cpp") })

        val exportedPath = QazDiagnosticsBundleExporter.exportBundle(
            context = ctx,
            preferences = prefs,
            deviceSnapshot = snapshot,
            ptyCount = 1,
            bridgeStatus = bridge,
            x11Running = false,
            activeModelSummary = "none",
            allApps = emptyList(),
            plugins = emptyList(),
        ).getOrThrow()
        assertTrue(exportedPath.startsWith("diagnostics/qaz_diagnostics_"))
    }

    @Test
    fun vtEmulator_supportsDecscDecrc_csiSaveRestore_insertDeleteChars_andWideCombiningWidth() {
        val vt = QazVtTerminalEmulator(columns = 20, rows = 4)

        // DECSC / DECRC (ESC 7 / ESC 8)
        vt.feed("ABC")
        vt.feed("\u001B7")
        vt.feed("\nXYZ")
        vt.feed("\u001B8")
        assertEquals(0, vt.cursorRow)
        assertEquals(3, vt.cursorCol)
        vt.feed("D")
        assertTrue(vt.viewportLines()[0].startsWith("ABCD"))

        // CSI s / CSI u cursor save/restore + CSI @ (insert chars) + CSI P (delete chars)
        vt.feed("\u001B[2;1Hhello")
        vt.feed("\u001B[2;2H\u001B[s")
        vt.feed("\u001B[2;5H")
        vt.feed("\u001B[u")
        vt.feed("\u001B[2@") // insert 2 spaces at index 1 ("h  ello")
        assertTrue(vt.viewportLines()[1].startsWith("h  ello"))
        vt.feed("\u001B[2;2H\u001B[2P") // delete 2 chars back ("hello")
        assertTrue(vt.viewportLines()[1].startsWith("hello"))

        // Wide CJK advances cursor by 2 columns, combining mark adds 0 width
        vt.feed("\u001B[3;1H中")
        assertEquals(2, vt.cursorCol)
        vt.feed("e\u0301")
        assertEquals(3, vt.cursorCol)
    }

    @Test
    fun hybridStorageEngine_supportsMvChmodAndClosedGuards() {
        val ctx = appContext()
        QazHybridStorageEngine.shutdownAll()
        val backend = QazHybridStorageEngine.backend(ctx)

        backend.mkdir("/mv_dir").getOrThrow()
        backend.writeText("/mv_dir/alpha.txt", "gemstone-data").getOrThrow()

        val renamed = backend.rename("/mv_dir/alpha.txt", "/mv_dir/beta.txt").getOrThrow()
        assertEquals("/mv_dir/beta.txt", renamed.path)
        assertNull(backend.stat("/mv_dir/alpha.txt"))
        assertEquals("gemstone-data", backend.readText("/mv_dir/beta.txt").getOrThrow())

        val chmodRes = backend.chmod("/mv_dir/beta.txt", 0b111101101).getOrThrow() // 0755
        assertEquals(0b111101101, chmodRes.mode)

        backend.closeContainer()
        val postClose = backend.writeText("/mv_dir/fail.txt", "nope")
        assertTrue(postClose.isFailure)
        assertTrue(postClose.exceptionOrNull() is IllegalStateException)

        QazHybridStorageEngine.shutdownAll()
    }

    @Test
    fun terminalBuiltins_andPipeline_supportRedactStorageAndDiagSbomCommands() {
        val ctx = appContext()
        val bridge = ManagedBridgeAdapter.inspectStatus(false)
        val x11 = X11ServerState()

        val redactOutcome = QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "echo sk-ant-secret1234567890abcdef | qaz-redact",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(redactOutcome.handled)
        assertFalse(redactOutcome.output.contains("sk-ant-secret1234567890abcdef"))

        val sbomOutcome = QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-sbom",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(sbomOutcome.handled)
        assertTrue(sbomOutcome.output.contains("PERMISSION AUDIT & SBOM INVENTORY"))

        val diagStatus = QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-diag status",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(diagStatus.handled)
        assertTrue(diagStatus.output.contains("QAZ DIAGNOSTICS & ARCHIVE INTEGRITY"))

        val diagExport = QazTerminalBuiltins.evaluate(
            context = ctx,
            cmd = "qaz-diag export",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = x11,
            bridgeStatus = bridge,
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(diagExport.handled)
        assertEquals(BuiltinAction.DiagnosticsCommand("export"), diagExport.action)
    }

    @Test
    fun unifiedDiff_usesLcsHunksForInsertedAndDeletedLines() {
        val before = "line1\nline2\nline3\nline4\nline5"
        val after = "line1\ninserted\nline2\nline4\nline5"
        val diff = QazLanguageAndWorkbenchEngine.computeUnifiedDiff("sample.kt", before, after)

        assertTrue(diff.contains("--- a/sample.kt"))
        assertTrue(diff.contains("+++ b/sample.kt"))
        assertTrue(diff.contains("@@ -"))
        assertTrue(diff.contains("+ inserted"))
        assertTrue(diff.contains("- line3"))
        assertTrue(diff.contains("  line5"))
    }

    @Test
    fun windowManagerHelper_groupsMinimizesAndRestoresRelatedWindows() {
        var windows = QazWindowManagerHelper.openOrFocus(emptyList(), DesktopRoute.TERMINAL).first
        windows = QazWindowManagerHelper.openOrFocus(windows, DesktopRoute.VIM_EDITOR).first
        windows = QazWindowManagerHelper.openOrFocus(windows, DesktopRoute.MEDIA_PLAYER).first

        windows = QazWindowManagerHelper.setGroup(windows, "win_TERMINAL", "Dev")
        windows = QazWindowManagerHelper.setGroup(windows, "win_VIM_EDITOR", "Dev")
        windows = QazWindowManagerHelper.setGroup(windows, "win_MEDIA_PLAYER", "Media")

        windows = QazWindowManagerHelper.minimizeGroup(windows, "Dev")
        assertTrue(windows.first { it.id == "win_TERMINAL" }.isMinimized)
        assertTrue(windows.first { it.id == "win_VIM_EDITOR" }.isMinimized)
        assertFalse(windows.first { it.id == "win_MEDIA_PLAYER" }.isMinimized)

        windows = QazWindowManagerHelper.restoreGroup(windows, "Dev")
        assertFalse(windows.first { it.id == "win_TERMINAL" }.isMinimized)
        assertFalse(windows.first { it.id == "win_VIM_EDITOR" }.isMinimized)
    }

    @Test
    fun settingsScreen_rendersIconScalePills_errorConsentAndExpandableSbomCard() {
        var selectedSize = 60
        var consentState = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                SettingsScreen(
                    preferences = QazUserPreferences(desktopIconSizeDp = selectedSize, errorReportingConsent = consentState),
                    bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
                    onSelectWallpaper = {},
                    onSetAudioEnabled = {},
                    onSetAudioVolume = {},
                    onSetFontSize = {},
                    onSetManagedBridge = {},
                    onSetDesktopIconSizeDp = { selectedSize = it },
                    onSetErrorReportingConsent = { consentState = it },
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_icon_size_48"))
        composeTestRule.onNodeWithTag("settings_icon_size_48").assertIsDisplayed().performClick()
        assertEquals(48, selectedSize)
        composeTestRule.onNodeWithTag("settings_icon_size_72").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_error_consent_switch"))
        composeTestRule.onNodeWithTag("settings_error_consent_switch").assertIsDisplayed().performClick()
        assertTrue(consentState)

        composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_view_sbom_btn"))
        composeTestRule.onNodeWithTag("settings_view_sbom_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_sbom_audit_card"))
        composeTestRule.onNodeWithTag("settings_sbom_audit_card").assertIsDisplayed()
    }

    @Test
    fun themeStudioOverlay_showsAllSixMaterialComparisonStrip() {
        val themes = QazThemePackageManager.builtInThemes
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazThemeStudioOverlay(
                    availableThemes = themes,
                    activeThemeId = themes.first().themeId,
                    activePreset = GlassMaterialPreset.HOLO_PRISM,
                    activeContrastMode = GlassContrastMode.STANDARD,
                    activeWallpaperFamily = "midnight",
                    onApplySelection = { _, _, _, _ -> },
                    onPickCustomIconSaf = {},
                    onPickThemeArchiveSaf = {},
                    onExportThemeSaf = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("theme_studio_lazy_column").performScrollToNode(hasTestTag("theme_studio_all_materials_strip"))
        composeTestRule.onNodeWithTag("theme_studio_all_materials_strip").assertIsDisplayed()
        GlassMaterialPreset.entries.forEach { preset ->
            composeTestRule.onNodeWithTag("theme_studio_compare_${preset.name.lowercase()}").performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun freeformWindowStage_rendersRecentTrayWithGroupAndRestoreChips() {
        var windows = QazWindowManagerHelper.openOrFocus(emptyList(), DesktopRoute.TERMINAL).first
        windows = QazWindowManagerHelper.openOrFocus(windows, DesktopRoute.VIM_EDITOR).first
        windows = QazWindowManagerHelper.setGroup(windows, "win_TERMINAL", "Dev")
        windows = QazWindowManagerHelper.setGroup(windows, "win_VIM_EDITOR", "Dev")
        windows = windows.map { if (it.id == "win_VIM_EDITOR") it.copy(isMinimized = true) else it }

        composeTestRule.setContent {
            QazGemstoneTheme {
                FreeformWindowStage(
                    floatingWindows = windows,
                    focusedWindowId = "win_TERMINAL",
                    activeWorkspaceTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                    onFocusWindow = {},
                    onMinimizeWindow = {},
                    onToggleMaximizeWindow = {},
                    onMoveWindow = { _, _, _, _, _ -> },
                    onResizeWindow = { _, _, _, _, _ -> },
                    onSnapWindow = { _, _, _, _ -> },
                    onCloseWindow = {},
                    onSetWindowTierOverride = { _, _ -> },
                    onCascadeWindows = {},
                    onTileWindows = { _, _ -> },
                    backdropContent = { Text("Desktop") },
                    windowContent = { Text(it.title) },
                )
            }
        }

        composeTestRule.onNodeWithTag("window_recent_tray").assertIsDisplayed()
        composeTestRule.onNodeWithTag("window_group_chip_dev").assertIsDisplayed()
        composeTestRule.onNodeWithTag("window_restore_chip_win_VIM_EDITOR").assertIsDisplayed()
    }
}
