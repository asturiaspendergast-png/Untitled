package com.example

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.qaz.core.BubblePhysicsState
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.QazDesktopLayoutPreset
import com.example.qaz.model.QazDesktopRailConfig
import com.example.qaz.model.QazFloatingMascotConfig
import com.example.qaz.model.QazFloatingMascotController
import com.example.qaz.model.QazFloatingMascotGesture
import com.example.qaz.model.QazIconPackId
import com.example.qaz.model.QazIconPackRegistry
import com.example.qaz.model.QazWorkspaceBarEntry
import com.example.qaz.model.QazWorkspaceMode
import com.example.qaz.model.UiLayoutMode
import com.example.qaz.ui.DesktopShellScreen
import com.example.qaz.ui.QazDesktopLauncherRail
import com.example.qaz.ui.QazDesktopPresetAndPackBar
import com.example.qaz.ui.QazDesktopStatusPanel
import com.example.qaz.ui.QazMovableCompanionBubbleArena
import com.example.qaz.ui.QazWorkspaceBar
import com.example.qaz.viewmodel.QazDesktopUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Automated verification for Addendum — Phase 7: QAZ Desktop Mode, Visual Identity & Floating Mascot
 * (Roadmap items 113–143).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase07AddendumDesktopModeAndBrandingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun resolveRepoRoot(): File {
        val candidates = listOf(File("."), File(".."))
        return candidates.firstOrNull { File(it, "app/build.gradle.kts").exists() }?.canonicalFile
            ?: File(".").canonicalFile
    }

    @Test
    fun `test113_to_119_terminology_registry_asset_provenance_and_branding_linter`() {
        val root = resolveRepoRoot()
        val terminologyDoc = File(root, "docs/QAZ_TERMINOLOGY_REGISTRY.md")
        val provenanceDoc = File(root, "docs/ASSET_PROVENANCE_REGISTER.md")
        val noticesDoc = File(root, "THIRD_PARTY_NOTICES.md")
        val linterScript = File(root, "scripts/check_branding_assets.py")

        assertTrue("docs/QAZ_TERMINOLOGY_REGISTRY.md must exist (113)", terminologyDoc.exists())
        assertTrue("docs/ASSET_PROVENANCE_REGISTER.md must exist (116)", provenanceDoc.exists())
        assertTrue("THIRD_PARTY_NOTICES.md must exist (114, 115)", noticesDoc.exists())
        assertTrue("scripts/check_branding_assets.py must exist (119)", linterScript.exists())

        val termText = terminologyDoc.readText()
        assertTrue(termText.contains("QAZ Glass Medallion Pack"))
        assertTrue(termText.contains("QAZ Neon Outline Glyph Pack"))
        assertTrue(termText.contains("QAZ Rescue Utility Pack"))
        assertTrue(termText.contains("QAZ Signature Pack"))
        assertTrue(termText.contains("QAZ Workspace Bar"))
        assertTrue(termText.contains("Duplicate check: `1001048805.png` is byte-identical to `1001048804.png`"))

        val noticesText = noticesDoc.readText()
        assertTrue(noticesText.contains("ggml-org/llama.cpp"))
        assertTrue(noticesText.contains("HuggingFaceTB/SmolLM2-360M-Instruct-GGUF"))
        assertTrue(noticesText.contains("tensorblock/TinyLlama-1.1B-Chat-v1.0-GGUF"))
        assertTrue(noticesText.contains("microsoft/Phi-3-mini-4k-instruct-gguf"))
        assertTrue(noticesText.contains("Inter"))
        assertTrue(noticesText.contains("JetBrains Mono"))
        assertTrue(noticesText.contains("Space Grotesk"))

        // Execute automated branding & asset provenance linter directly
        val proc = ProcessBuilder("python3", linterScript.absolutePath)
            .directory(root)
            .redirectErrorStream(true)
            .start()
        val output = proc.inputStream.bufferedReader().readText()
        val exitCode = proc.waitFor()
        assertEquals("Branding & asset provenance linter failed:\n$output", 0, exitCode)
        assertTrue(output.contains("[PASS] Branding & asset provenance lint clean"))
    }

    @Test
    fun `test120_to_122_mobile_vs_desktop_mode_boundary_and_ordinary_icon_non_draggability`() {
        // 120-122: Mobile Mode disables ordinary icon dragging and desktop edit mode; QAZ floating mascot remains movable
        assertFalse(QazWorkspaceMode.MOBILE_MODE.ordinaryIconsDraggable)
        assertTrue(QazWorkspaceMode.MOBILE_MODE.mascotDraggableInApp)
        assertFalse(QazWorkspaceMode.MOBILE_MODE.requestsSystemOverlayPermission)
        assertTrue(QazWorkspaceMode.QAZ_DESKTOP_MODE.ordinaryIconsDraggable)
        assertTrue(QazWorkspaceMode.QAZ_DESKTOP_MODE.mascotDraggableInApp)
        assertFalse(QazWorkspaceMode.QAZ_DESKTOP_MODE.requestsSystemOverlayPermission)

        assertEquals(
            QazWorkspaceMode.MOBILE_MODE,
            QazWorkspaceMode.fromUiLayoutMode(UiLayoutMode.ANDROID_PORTRAIT, isWideViewport = true),
        )
        assertEquals(
            QazWorkspaceMode.QAZ_DESKTOP_MODE,
            QazWorkspaceMode.fromUiLayoutMode(UiLayoutMode.LINUX_DESKTOP, isWideViewport = false),
        )
        assertEquals(
            QazWorkspaceMode.MOBILE_MODE,
            QazWorkspaceMode.fromUiLayoutMode(UiLayoutMode.AUTO, isWideViewport = false),
        )
        assertEquals(
            QazWorkspaceMode.QAZ_DESKTOP_MODE,
            QazWorkspaceMode.fromUiLayoutMode(UiLayoutMode.AUTO, isWideViewport = true),
        )

        val sampleApps = listOf(
            DesktopAppEntity(
                appId = "sys_terminal",
                name = "Terminal",
                subtitle = "Rootless Shell",
                category = AppCategory.SYSTEM.name,
                iconKey = "terminal",
                launchTarget = DesktopRoute.TERMINAL.name,
                version = "17.0",
                sizeKb = 2048,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 0,
            ),
        )
        val uiState = QazDesktopUiState(desktopIcons = sampleApps, allApps = sampleApps)
        var isMobile by mutableStateOf(true)

        composeTestRule.setContent {
            MaterialTheme {
                DesktopShellScreen(
                    state = uiState,
                    activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                    onSelectTier = {},
                    onLaunchApp = {},
                    onSpawnTabInTier = {},
                    isMobileMode = isMobile,
                )
            }
        }

        // In Mobile Mode (isMobileMode = true), desktop_edit_mode_btn must NOT be exposed
        assertEquals(
            0,
            composeTestRule.onAllNodesWithTag("desktop_edit_mode_btn").fetchSemanticsNodes().size,
        )

        // Switching to QAZ Desktop Mode exposes desktop_edit_mode_btn
        composeTestRule.runOnIdle { isMobile = false }
        composeTestRule.onNodeWithTag("desktop_edit_mode_btn").assertExists()
    }

    @Test
    fun `test123_to_132_desktop_layout_presets_rail_config_and_workspace_bar`() {
        // 123-128: Verify all 3 reference layout presets never stack all reference panels simultaneously
        assertEquals(3, QazDesktopLayoutPreset.entries.size)
        assertFalse(QazDesktopLayoutPreset.NEON_CANVAS.rightStatusPanelVisibleByDefault)
        assertFalse(QazDesktopLayoutPreset.GLASS_MEDALLION.rightStatusPanelVisibleByDefault)
        assertTrue(QazDesktopLayoutPreset.RESCUE_STATUS.rightStatusPanelVisibleByDefault)
        assertEquals(
            QazIconPackId.NEON_OUTLINE_GLYPH,
            QazDesktopLayoutPreset.NEON_CANVAS.recommendedIconPack,
        )
        assertEquals(
            QazIconPackId.NEBULA_GLASS_MEDALLION,
            QazDesktopLayoutPreset.GLASS_MEDALLION.recommendedIconPack,
        )
        assertEquals(
            QazIconPackId.RESCUE_UTILITY,
            QazDesktopLayoutPreset.RESCUE_STATUS.recommendedIconPack,
        )

        // 125: Left Quick-Launch Rail pin/hide/reorder JSON round-trip
        val defaultRail = QazDesktopRailConfig()
        assertEquals(11, defaultRail.visibleItems().size)
        val customized = defaultRail
            .toggleCategoryVisible("applications")
            .moveCategory("files", delta = -1)
        val restored = QazDesktopRailConfig.fromJsonOrDefault(customized.toJsonString())
        assertEquals(10, restored.visibleItems().size)
        assertEquals("files", restored.visibleItems().first().categoryId)
        assertFalse(restored.visibleItems().any { it.categoryId == "applications" })
    }

    @Test
    fun `test133_to_138_four_independent_qaz_icon_packs_and_manifest_validator`() {
        // 133-138: All 4 packs must pass manifest validation with identical 23 semantic roles and non-empty accessible labels
        assertEquals(4, QazIconPackId.entries.size)
        val expectedRoles = QazIconPackRegistry.SEMANTIC_ROLE_IDS.toSet()
        assertEquals(23, expectedRoles.size)

        QazIconPackId.entries.forEach { packId ->
            val manifest = QazIconPackRegistry.manifestFor(packId)
            val validation = QazIconPackRegistry.validateManifest(manifest)
            assertTrue("Pack ${packId.packId} failed validation: ${validation.summary}", validation.isValid)
            assertEquals(expectedRoles, manifest.roleBindings.keys)
            manifest.roleBindings.values.forEach { binding ->
                assertTrue(binding.accessibleLabel.isNotBlank())
                assertTrue(binding.monochromeGlyphCode.isNotBlank())
            }
        }

        // 136: Switching icon packs preserves identical semantic role IDs and accessible labels across all 4 packs
        val neonTerm = QazIconPackRegistry.manifestFor(QazIconPackId.NEON_OUTLINE_GLYPH).roleBindings["terminal"]!!
        val glassTerm = QazIconPackRegistry.manifestFor(QazIconPackId.NEBULA_GLASS_MEDALLION).roleBindings["terminal"]!!
        val rescueTerm = QazIconPackRegistry.manifestFor(QazIconPackId.RESCUE_UTILITY).roleBindings["terminal"]!!
        val sigTerm = QazIconPackRegistry.manifestFor(QazIconPackId.QAZ_SIGNATURE).roleBindings["terminal"]!!
        assertEquals(neonTerm.semanticId, glassTerm.semanticId)
        assertEquals(neonTerm.accessibleLabel, glassTerm.accessibleLabel)
        assertEquals(neonTerm.accessibleLabel, rescueTerm.accessibleLabel)
        assertEquals(neonTerm.accessibleLabel, sigTerm.accessibleLabel)

        // 137: Incomplete manifest fails closed with clear diagnostics
        val brokenManifest = QazIconPackRegistry.manifestFor(QazIconPackId.NEON_OUTLINE_GLYPH).copy(
            roleBindings = QazIconPackRegistry.manifestFor(QazIconPackId.NEON_OUTLINE_GLYPH)
                .roleBindings
                .filterKeys { it != "terminal" && it != "rescue" },
        )
        val brokenValidation = QazIconPackRegistry.validateManifest(brokenManifest)
        assertFalse(brokenValidation.isValid)
        assertTrue(brokenValidation.summary.contains("terminal"))
        assertTrue(brokenValidation.summary.contains("rescue"))
    }

    @Test
    fun `test139_to_143_floating_mascot_damped_bounce_reduced_motion_and_gesture_priority`() {
        val unlockedCfg = QazFloatingMascotConfig(locked = false, wallDamping = 0.68f)
        val lockedCfg = QazFloatingMascotConfig(locked = true, wallDamping = 0.68f)

        // 141: Gesture classification
        assertEquals(
            QazFloatingMascotGesture.TAP_OPEN_COMPANION,
            QazFloatingMascotController.resolveGesture(isDragExceededSlop = false, isLongPress = false, isDoubleTap = false, config = unlockedCfg),
        )
        assertEquals(
            QazFloatingMascotGesture.DOUBLE_TAP_FLOURISH,
            QazFloatingMascotController.resolveGesture(isDragExceededSlop = false, isLongPress = false, isDoubleTap = true, config = unlockedCfg),
        )
        assertEquals(
            QazFloatingMascotGesture.DRAG_MOVE,
            QazFloatingMascotController.resolveGesture(isDragExceededSlop = true, isLongPress = false, isDoubleTap = false, config = unlockedCfg),
        )
        assertEquals(
            QazFloatingMascotGesture.LONG_PRESS_CUSTOMIZE,
            QazFloatingMascotController.resolveGesture(isDragExceededSlop = false, isLongPress = true, isDoubleTap = false, config = unlockedCfg),
        )
        // When locked, dragging does not move the mascot; single tap still opens QAZ Companion
        assertEquals(
            QazFloatingMascotGesture.TAP_OPEN_COMPANION,
            QazFloatingMascotController.resolveGesture(isDragExceededSlop = true, isLongPress = false, isDoubleTap = false, config = lockedCfg),
        )

        // 140-141: Damped bounce settles cleanly to rest (isMoving == false) within bounded simulation steps
        var state = QazFloatingMascotController.onDragRelease(
            currentState = BubblePhysicsState(xPx = 300f, yPx = 240f),
            releaseVxPxPerSec = 1400f,
            releaseVyPxPerSec = -1100f,
            boundsWidthPx = 420f,
            boundsHeightPx = 680f,
            bubbleSizePx = 56f,
            safeMarginPx = 14f,
            config = unlockedCfg,
        )
        assertTrue(state.isMoving)
        var steps = 0
        while (state.isMoving && steps < 400) {
            state = QazFloatingMascotController.stepDampedBounce(
                state = state,
                dtSec = 0.016f,
                boundsWidthPx = 420f,
                boundsHeightPx = 680f,
                bubbleSizePx = 56f,
                safeMarginPx = 14f,
                config = unlockedCfg,
            )
            steps++
        }
        assertFalse("Mascot must settle to rest (isMoving = false), not bounce perpetually", state.isMoving)
        assertTrue("Mascot should reflect off at least one wall before settling", state.wallBounces >= 1)

        // 142: Reduced Motion and Battery Saver immediately settle release inertia
        val reducedRelease = QazFloatingMascotController.onDragRelease(
            currentState = BubblePhysicsState(xPx = 180f, yPx = 220f),
            releaseVxPxPerSec = 1600f,
            releaseVyPxPerSec = 1200f,
            boundsWidthPx = 420f,
            boundsHeightPx = 680f,
            bubbleSizePx = 56f,
            safeMarginPx = 14f,
            config = unlockedCfg.copy(reduceMotionActive = true),
        )
        assertFalse(reducedRelease.isMoving)
        assertEquals(0f, reducedRelease.vxPxPerSec, 0.001f)

        val batterySaverStep = QazFloatingMascotController.stepDampedBounce(
            state = BubblePhysicsState(xPx = 180f, yPx = 220f, vxPxPerSec = 900f, vyPxPerSec = 900f, isMoving = true),
            dtSec = 0.016f,
            boundsWidthPx = 420f,
            boundsHeightPx = 680f,
            bubbleSizePx = 56f,
            safeMarginPx = 14f,
            config = unlockedCfg.copy(batterySaverActive = true),
        )
        assertFalse(batterySaverStep.isMoving)

        // 140: Safe viewport clamping across orientation/split-screen resize
        val (clampedX, clampedY) = QazFloatingMascotController.clampToSafeBounds(
            xPx = 920f,
            yPx = 740f,
            boundsWidthPx = 360f,
            boundsHeightPx = 480f,
            bubbleSizePx = 56f,
            safeMarginPx = 14f,
        )
        assertEquals(290f, clampedX, 0.5f)
        assertEquals(410f, clampedY, 0.5f)
    }

    @Test
    fun `test125_to_136_compose_preset_switcher_independent_pack_rail_status_panel_and_workspace_bar`() {
        var selectedPreset by mutableStateOf(QazDesktopLayoutPreset.NEON_CANVAS)
        var selectedPack by mutableStateOf(QazIconPackId.NEON_OUTLINE_GLYPH)
        var statusVisible by mutableStateOf(false)
        var launchedRoute by mutableStateOf<DesktopRoute?>(null)
        val uiState = QazDesktopUiState()

        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                ) {
                    androidx.compose.foundation.layout.Column(
                        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    ) {
                        QazDesktopPresetAndPackBar(
                            activePreset = selectedPreset,
                            activeIconPack = selectedPack,
                            onSelectPreset = { preset ->
                                selectedPreset = preset
                                statusVisible = preset.rightStatusPanelVisibleByDefault
                            },
                            onSelectIconPack = { selectedPack = it },
                        )
                        androidx.compose.foundation.layout.Row(
                            modifier = androidx.compose.ui.Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            QazDesktopLauncherRail(
                                railConfig = QazDesktopRailConfig(),
                                iconPack = selectedPack,
                                compactMode = true,
                                highContrast = false,
                                reducedGloss = false,
                                onUpdateRailConfig = {},
                                onLaunchRoute = { launchedRoute = it },
                            )
                            if (statusVisible) {
                                QazDesktopStatusPanel(
                                    preset = selectedPreset,
                                    iconPack = selectedPack,
                                    deviceSnapshot = uiState.deviceSnapshot,
                                    activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                                    activePtyCount = 2,
                                    onRunRescue = {},
                                    onOpenHud = {},
                                    onOpenPowerManager = {},
                                    onOpenPackageManager = {},
                                    onOpenThemeStudio = {},
                                )
                            }
                        }
                        QazWorkspaceBar(
                            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                            activePreset = selectedPreset,
                            iconPack = selectedPack,
                            entries = listOf(
                                QazWorkspaceBarEntry(
                                    route = DesktopRoute.TERMINAL,
                                    label = "Terminal",
                                    semanticIconId = "terminal",
                                    isPinned = true,
                                    isActiveDestination = true,
                                    openWindowIds = listOf("win_1"),
                                ),
                            ),
                            deviceSnapshot = uiState.deviceSnapshot,
                            audioEnabled = true,
                            highContrast = false,
                            reducedGloss = false,
                            onLauncherClick = {},
                            onSelectEntry = {},
                            onToggleAudio = {},
                            onCascadeWindows = {},
                            onTileWindows = {},
                            openWindowCount = 1,
                        )
                    }
                    QazMovableCompanionBubbleArena(
                        locked = false,
                        savedXFrac = 0.9f,
                        savedYFrac = 0.9f,
                        onOpenCompanion = {},
                        onToggleLock = {},
                        onSavePosition = { _, _ -> },
                        onBounceImpact = {},
                        reduceMotionActive = true,
                    )
                }
            }
        }

        // Verify Preset & Pack bar, Launcher Rail, Workspace Bar, and Floating Mascot are displayed
        composeTestRule.onNodeWithTag("qaz_desktop_preset_pack_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_desktop_launcher_rail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_workspace_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_companion_fab").assertIsDisplayed()

        // Switch preset to RESCUE_STATUS -> Right Status/Rescue panel becomes visible
        composeTestRule.onNodeWithTag("qaz_preset_chip_rescue_status").performScrollTo().performClick()
        composeTestRule.runOnIdle {
            assertEquals(QazDesktopLayoutPreset.RESCUE_STATUS, selectedPreset)
            assertTrue(statusVisible)
        }
        composeTestRule.onNodeWithTag("qaz_desktop_status_panel").assertExists()

        // Switch icon pack independently (RESCUE_STATUS preset + QAZ_SIGNATURE icon pack)
        composeTestRule.onNodeWithTag("qaz_pack_chip_qaz_signature_brand").performScrollTo().performClick()
        composeTestRule.runOnIdle {
            assertEquals(QazDesktopLayoutPreset.RESCUE_STATUS, selectedPreset)
            assertEquals(QazIconPackId.QAZ_SIGNATURE, selectedPack)
        }

        // Launch Terminal from Left Quick-Launch Rail
        composeTestRule.onNodeWithTag("qaz_rail_item_terminal").performClick()
        composeTestRule.runOnIdle {
            assertEquals(DesktopRoute.TERMINAL, launchedRoute)
        }
    }
}
