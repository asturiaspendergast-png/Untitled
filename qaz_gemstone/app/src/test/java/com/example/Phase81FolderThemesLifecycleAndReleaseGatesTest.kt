package com.example

import android.content.Context
import android.net.ConnectivityManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.TerminalSessionEntity
import com.example.qaz.engines.X11DisplayServer
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.FolderTintFamily
import com.example.qaz.model.IconPackStyle
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.QazFolderThemeRegistry
import com.example.qaz.model.X11AppKind
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.power.AccessibleStatusLevel
import com.example.qaz.power.DisplaySizeClass
import com.example.qaz.power.HeavyOperationKind
import com.example.qaz.power.QazAccessibilityAuditor
import com.example.qaz.power.QazAdaptivePerformanceEngine
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.NetworkConnectivityProbe
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.StorageMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.ui.QazFolderExpandedOverlay
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Verifies Folder Theme Customization (087, 088), Network-Disabled Offline Parity (020),
 * Process/Database Restoration with Indexed Model (028, 032, 033), Near-Full Storage Advisory (034),
 * Responsive Portrait/Landscape Layouts (031, 037), and TalkBack Semantics Audit (039).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase81FolderThemesLifecycleAndReleaseGatesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    @Test
    fun folderIconFamilyAndAmbientTintCustomizationPersistAndRender() {
        val updated = QazFolderThemeRegistry.updateFolder("", "fld_tools") {
            it.copy(iconStyleOverride = IconPackStyle.CLASSIC, ambientWallpaperTint = false)
        }
        val parsed = QazFolderThemeRegistry.forFolder(updated, "fld_tools")
        assertEquals(IconPackStyle.CLASSIC, parsed.iconStyleOverride)
        assertFalse(parsed.ambientWallpaperTint)

        val repo = QazPreferencesRepository(context)
        runBlocking { repo.setFolderThemesJson(updated) }
        val loaded = runBlocking { repo.preferences.first() }
        assertEquals(IconPackStyle.CLASSIC, QazFolderThemeRegistry.forFolder(loaded.folderThemesJson, "fld_tools").iconStyleOverride)

        val folder = DesktopFolderEntity(
            folderId = "fld_tools",
            title = "Dev Tools",
            pageIndex = 0,
            sortOrder = 0,
            tintFamily = FolderTintFamily.FLUID_NEBULA.name,
        )
        val apps = listOf(
            DesktopAppEntity(
                appId = "app_vim",
                name = "Vim IDE",
                subtitle = "Editor",
                category = AppCategory.SYSTEM.name,
                iconKey = "vim",
                launchTarget = DesktopRoute.VIM_EDITOR.name,
                version = "9.1",
                sizeKb = 340,
                isInstalled = true,
                pinnedToDesktop = false,
                sortOrder = 0,
                folderId = "fld_tools",
            ),
        )
        var selectedOverride: IconPackStyle? = IconPackStyle.VITA_HOLO
        var ambientToggleVal = true

        composeRule.setContent {
            QazGemstoneTheme {
                QazFolderExpandedOverlay(
                    folder = folder,
                    childApps = apps,
                    candidateAppsToAdd = emptyList(),
                    useVitaCoins = true,
                    showSubtitles = true,
                    onDismiss = {},
                    onLaunchApp = {},
                    onRemoveAppFromFolder = {},
                    onAddAppToFolder = {},
                    onRenameFolder = {},
                    onSelectTint = {},
                    onMoveToPage = {},
                    onRemoveFolder = {},
                    motionPolicy = MotionPolicySnapshot(reducedMotionRequested = true),
                    folderIconStyleOverride = IconPackStyle.VITA_HOLO,
                    ambientTintEnabled = true,
                    onSelectIconStyleOverride = { selectedOverride = it },
                    onToggleAmbientTint = { ambientToggleVal = it },
                )
            }
        }

        composeRule.onNodeWithTag("folder_ambient_tint_glow", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("folder_icon_style_classic").performClick()
        assertEquals(IconPackStyle.CLASSIC, selectedOverride)
        composeRule.onNodeWithTag("folder_ambient_tint_toggle").performClick()
        assertFalse(ambientToggleVal)
    }

    @Test
    fun offlineDisabledNetworkAndProcessRecreationWithIndexedModelWorkCleanly() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        Shadows.shadowOf(cm).setDefaultNetworkActive(false)
        val netSnap = NetworkConnectivityProbe.read(context, probeLoopback = false)
        assertNotNull(netSnap)

        val builtinRes = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-trust",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "QAZ Rootless SH",
            x11State = X11ServerState(),
            bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
            offlineOnlyMode = true,
        )
        assertTrue(builtinRes.handled)
        assertTrue(builtinRes.output.contains("STRICT ON"))

        // Process death / restore with indexed (not inference-ready) model + active PTY & X11 window
        val indexed = OfflineLlmManifest(
            fileName = "phi-3-mini-q4.gguf",
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = 1024L * 1024L * 512L,
            sha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            isValidHeader = true,
            statusDetail = "GGUF v3",
            importedAtMs = System.currentTimeMillis(),
            safUri = "content://com.example/models/phi-3-mini-q4.gguf",
        )
        val afterUpsert = OfflineModelInspector.upsertRegistry(context, indexed)
        assertTrue(afterUpsert.any { it.fileName == "phi-3-mini-q4.gguf" })
        val restoredRegistry = OfflineModelInspector.loadRegistry(context)
        assertTrue(restoredRegistry.any { it.fileName == "phi-3-mini-q4.gguf" })

        val companionIndexedState = QazCompanionUiState(
            loadedManifest = restoredRegistry.first { it.fileName == "phi-3-mini-q4.gguf" },
            runtimeState = ModelRuntimeState.INDEXED,
            modelRegistry = restoredRegistry,
        )
        assertEquals(ModelRuntimeState.INDEXED, companionIndexedState.runtimeState)

        val x11 = X11DisplayServer()
        try {
            x11.launchWindow(X11AppKind.XDRAW)
            assertTrue(X11AppKind.XDRAW in x11.state.value.activeWindows)
            assertEquals(X11AppKind.XDRAW, x11.state.value.focusedWindow)
        } finally {
            x11.shutdown()
        }

        val db = QazDatabase.get(context)
        runBlocking {
            QazDatabase.seedDefaultsIfEmpty(db)
            db.terminalSessionDao().upsert(
                TerminalSessionEntity(
                    sessionId = "tab_restore_check",
                    title = "Restore Shell",
                    tierLevel = 2,
                    workingDirectory = "",
                    transcriptTail = "ready\n",
                    commandHistory = "pwd",
                    isActive = true,
                    lastUpdatedMs = System.currentTimeMillis(),
                ),
            )
        }
        val restoredTab = runBlocking { db.terminalSessionDao().getAllOnce().firstOrNull { it.sessionId == "tab_restore_check" } }
        assertNotNull(restoredTab)

        // Low-storage & memory advisory check behaves gracefully without crashing (034)
        val lowStorageAdvisory = QazAdaptivePerformanceEngine.evaluatePreloadAdvisory(
            operation = HeavyOperationKind.MODEL_IMPORT_OR_LOAD,
            requiredBytes = 512L * 1024L * 1024L,
            snapshot = DeviceSnapshot(
                memory = MemoryMetrics(deviceAvailableBytes = 256L * 1024L * 1024L),
                storage = StorageMetrics(internalAppVolumeAvailableBytes = 64L * 1024L * 1024L),
                power = PowerThermalMetrics(
                    batteryPercent = 12,
                    thermalState = ThermalState.SEVERE,
                ),
            ),
        )
        assertEquals(AccessibleStatusLevel.CRITICAL, lowStorageAdvisory.level)
        assertTrue(lowStorageAdvisory.requiresWarning)
    }

    @Test
    fun responsivePortraitLandscapeContainersAndTalkBackSemanticsPass() {
        assertEquals(DisplaySizeClass.COMPACT, DisplaySizeClass.fromWidthDp(360))
        assertEquals(DisplaySizeClass.MEDIUM, DisplaySizeClass.fromWidthDp(720))
        assertEquals(DisplaySizeClass.EXPANDED, DisplaySizeClass.fromWidthDp(1024))

        val a11yReport = QazAccessibilityAuditor.audit(
            fontScale = 1.3f,
            densityDpi = 420,
            desktopIconSizeDp = 60,
            terminalFontSizeSp = 13,
            terminalLineSpacingExtraSp = 2,
            reduceTransparency = false,
            highContrastIcons = false,
            colorBlindSafeBadges = true,
        )
        assertTrue("Accessibility scale audit must pass cleanly", a11yReport.passedAll)
        assertTrue(a11yReport.items.any { it.level == AccessibleStatusLevel.OK })

        val folder = DesktopFolderEntity(
            folderId = "fld_a11y",
            title = "System",
            pageIndex = 0,
            sortOrder = 0,
            tintFamily = FolderTintFamily.HOLO_PRISM.name,
        )

        composeRule.setContent {
            QazGemstoneTheme {
                Box(modifier = Modifier.size(width = 480.dp, height = 640.dp)) {
                    QazFolderExpandedOverlay(
                        folder = folder,
                        childApps = emptyList(),
                        candidateAppsToAdd = emptyList(),
                        useVitaCoins = true,
                        showSubtitles = true,
                        onDismiss = {},
                        onLaunchApp = {},
                        onRemoveAppFromFolder = {},
                        onAddAppToFolder = {},
                        onRenameFolder = {},
                        onSelectTint = {},
                        onMoveToPage = {},
                        onRemoveFolder = {},
                        motionPolicy = MotionPolicySnapshot(reducedMotionRequested = true),
                    )
                }
            }
        }

        // Verify TalkBack content descriptions on interactive folder controls (039)
        composeRule.onNodeWithContentDescription("Rename Folder").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add App to Folder").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close Folder").assertIsDisplayed()
    }
}
