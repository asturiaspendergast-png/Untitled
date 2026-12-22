package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.companion.QazOrbChoreographyState
import com.example.qaz.companion.QazOrbMoodStateMachine
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazVirtualDesktopSpacesEngine
import com.example.qaz.engines.QazWindowSnapAndDeckEngine
import com.example.qaz.engines.QazWindowSnapZone
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazAtlasCropInspectorEngine
import com.example.qaz.modular.QazAtlasPaletteHarmonizer
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.modular.QazPaletteSourceKind
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEra3AtlasAndDesktopStudioCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Era III Part 1 (Qphase 21–25) Verification Suite:
 * - Qphase 21: 4K Icon Atlas Dynamic Palette Extraction & Nebula Glass Tint Harmonizer
 * - Qphase 22: 4K Icon Atlas Custom Pack Inspector & Crop Verification Overlay
 * - Qphase 23: QAZ Companion Orb Mood State Machine & Event Choreography
 * - Qphase 24: Desktop Mode Multi-Workspace Virtual Desktops (Spaces 1–4)
 * - Qphase 25: Freeform Window Snap Zones, Tiling Shortcuts & Z-Order Deck
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase21To25Era3AtlasAndDesktopTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT).mkdirs()
        QazAtlasCropInspectorEngine.clearRoleSpriteOverrides()
        QazOrbMoodStateMachine.resetForTest()
        QazVirtualDesktopSpacesEngine.resetToDefaults(context)
        QazWindowSnapAndDeckEngine.resetForTest()
    }

    private fun evalTerminal(cmd: String) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = cmd,
        activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        engineLabel = "QAZ-Test",
        x11State = X11ServerState(),
        bridgeStatus = BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "QAZ Rootless SH",
            detail = "Rootless app-UID sandbox",
        ),
        allApps = emptyList(),
        plugins = emptyList(),
        volumeMounts = emptyList(),
    )

    @Test
    fun qphase21DynamicPaletteExtractorHarmonizesDominantHuesAndReadability() {
        assertNotNull(QazCommandRegistry.find("qaz-palette"))

        // Synthetic high-saturation cyan + magenta sprite bitmap
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) {
            for (x in 0 until 64) {
                val color = if (x < 40) AndroidColor.rgb(20, 235, 255) else AndroidColor.rgb(255, 45, 165)
                bmp.setPixel(x, y, color)
            }
        }
        val extracted = QazAtlasPaletteHarmonizer.extractFromBitmap(
            bitmap = bmp,
            sourceKind = QazPaletteSourceKind.MASCOT_STYLE,
            assetId = "05_QAZ_MASCOT_STYLE_VARIANTS_25_02",
            displayName = "Cyberpunk",
        )
        assertTrue(extracted.sampledPixelCount > 100)
        assertTrue(extracted.contrastRatioOnDarkSurface >= 4.5)
        assertNotEquals(extracted.primaryHex, extracted.secondaryHex)

        val liveFromAtlas = QazAtlasPaletteHarmonizer.harmonizeFromActiveAtlas(context, QazPaletteSourceKind.BUBBLE_SHIP)
        assertEquals(QazPaletteSourceKind.BUBBLE_SHIP, liveFromAtlas.sourceKind)
        assertTrue(liveFromAtlas.primaryHex.startsWith("#"))

        val cli = evalTerminal("qaz-palette mascot")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("DYNAMIC PALETTE HARMONIZER"))
    }

    @Test
    fun qphase22AtlasCropInspectorAudits190SpritesAndEnforcesFamilySeparationOnOverrides() {
        assertNotNull(QazCommandRegistry.find("qaz-atlas-inspect"))

        val families = QazAtlasCropInspectorEngine.auditAllFamilies(context)
        assertEquals(5, families.size)
        assertEquals(190, families.sumOf { it.entryCount })
        assertEquals(190, families.sumOf { it.cropCleanCount })
        assertEquals(190, families.sumOf { it.zeroApkBadgeCount })

        val single = QazAtlasCropInspectorEngine.inspectSpriteById(context, "05_QAZ_MASCOT_STYLE_VARIANTS_25_01")
        assertNotNull(single)
        assertTrue(single!!.cropExcludesBottomLabel)
        assertTrue(single.zeroApkBadgeConfirmed)

        // Valid app-role override succeeds
        val okOverride = QazAtlasCropInspectorEngine.setRoleSpriteOverride(
            context,
            "terminal_workbench",
            "01_QAZ_CORE_LEGACY_AND_CROSS_PLATFORM_45_23",
        )
        assertTrue(okOverride.isSuccess)

        // Gameplay combat FX cannot override an app role icon (family separation invariant)
        val badOverride = QazAtlasCropInspectorEngine.setRoleSpriteOverride(
            context,
            "terminal_workbench",
            "07_QAZ_LASER_BLAST_IMPACT_EFFECTS_20_01",
        )
        assertTrue(badOverride.isFailure)

        val cli = evalTerminal("qaz-atlas-inspect audit")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("190 total sprites"))
    }

    @Test
    fun qphase23OrbMoodStateMachinePreservesMascotStyleAndEnforcesZeroIdleCpu() {
        assertNotNull(QazCommandRegistry.find("qaz-orb-state"))

        // Lock Mascot Style to Cyberpunk before driving moods
        QazIconAtlasPackCoordinator.setGlobalMascotStyle(context, "05_QAZ_MASCOT_STYLE_VARIANTS_25_02", "Cyberpunk")

        val musicState = QazOrbMoodStateMachine.transitionTo(context, QazOrbChoreographyState.MUSIC, "Playback active")
        assertEquals(QazOrbChoreographyState.MUSIC, musicState.currentState)
        assertEquals("05_QAZ_MASCOT_STYLE_VARIANTS_25_02", musicState.preservedMascotStyleAssetId)
        assertTrue(musicState.effectivePulseCadenceMs > 0L)

        // Reduced motion MUST force 0ms pulse and zero idle CPU
        val reduced = QazOrbMoodStateMachine.transitionTo(
            context,
            QazOrbChoreographyState.MUSIC,
            "Reduced motion check",
            reducedMotion = true,
        )
        assertEquals(0L, reduced.effectivePulseCadenceMs)
        assertFalse(reduced.isConsumingIdleCpu)

        // Thermal throttle downgrades MUSIC -> THERMAL_WARNING with 0ms pulse
        val thermal = QazOrbMoodStateMachine.transitionTo(
            context,
            QazOrbChoreographyState.MUSIC,
            "Thermal climb",
            thermalThrottle = true,
        )
        assertEquals(QazOrbChoreographyState.THERMAL_WARNING, thermal.currentState)
        assertEquals(0L, thermal.effectivePulseCadenceMs)

        // Settling to IDLE consumes zero idle CPU and preserves Cyberpunk Mascot Style
        val idle = QazOrbMoodStateMachine.settleToIdle(context)
        assertEquals(QazOrbChoreographyState.IDLE, idle.currentState)
        assertFalse(idle.isConsumingIdleCpu)
        assertEquals(
            "05_QAZ_MASCOT_STYLE_VARIANTS_25_02",
            QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.value.selectedMascotStyleAssetId,
        )

        val cli = evalTerminal("qaz-orb-state arcade_victory")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("ARCADE_VICTORY"))
    }

    @Test
    fun qphase24VirtualDesktopSpacesPersistFourIndependentSpaces() {
        assertNotNull(QazCommandRegistry.find("qaz-space"))

        val initial = QazVirtualDesktopSpacesEngine.loadState(context)
        assertEquals(4, initial.spaces.size)
        assertEquals(1, initial.activeSpaceIndex)

        QazVirtualDesktopSpacesEngine.switchSpace(context, 3)
        QazVirtualDesktopSpacesEngine.renameSpace(context, 3, "Synth & Arcade")
        QazVirtualDesktopSpacesEngine.pinAppToSpace(context, 3, "custom_synth")

        val reloaded = QazVirtualDesktopSpacesEngine.loadState(context)
        assertEquals(3, reloaded.activeSpaceIndex)
        assertEquals("Synth & Arcade", reloaded.activeSpace.label)
        assertTrue("custom_synth" in reloaded.activeSpace.pinnedAppIds)
        // Space 1 remains strictly independent
        assertFalse("custom_synth" in reloaded.spaces.first { it.spaceIndex == 1 }.pinnedAppIds)

        val cli = evalTerminal("qaz-space switch 2")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("Active Space: #2"))
    }

    @Test
    fun qphase25WindowSnapZonesComputeNonOverlappingBoundsAndManageZOrderDeck() {
        assertNotNull(QazCommandRegistry.find("qaz-snap"))

        val left = QazWindowSnapAndDeckEngine.computeSnapBounds(QazWindowSnapZone.LEFT_HALF, 1000, 600, insetPaddingDp = 8)
        val right = QazWindowSnapAndDeckEngine.computeSnapBounds(QazWindowSnapZone.RIGHT_HALF, 1000, 600, insetPaddingDp = 8)
        assertTrue("Left and right halves must not overlap", left.xDp + left.widthDp < right.xDp)

        val tl = QazWindowSnapAndDeckEngine.computeSnapBounds(QazWindowSnapZone.TOP_LEFT_QUAD, 1000, 600, insetPaddingDp = 8)
        val br = QazWindowSnapAndDeckEngine.computeSnapBounds(QazWindowSnapZone.BOTTOM_RIGHT_QUAD, 1000, 600, insetPaddingDp = 8)
        assertTrue(tl.xDp + tl.widthDp < br.xDp)
        assertTrue(tl.yDp + tl.heightDp < br.yDp)

        val w1 = QazWindowSnapAndDeckEngine.openOrSnapWindow("term", "Terminal", QazWindowSnapZone.LEFT_HALF)
        val w2 = QazWindowSnapAndDeckEngine.openOrSnapWindow("vim", "Vim IDE", QazWindowSnapZone.RIGHT_HALF)
        assertTrue(w2.zOrder > w1.zOrder)

        val cycled = QazWindowSnapAndDeckEngine.cycleFocusNext()
        assertEquals("term", cycled?.windowId)
        assertTrue(cycled!!.zOrder > w2.zOrder)

        val min = QazWindowSnapAndDeckEngine.minimizeWindow("term")
        assertTrue(min?.minimized == true)

        val cli = evalTerminal("qaz-snap snap companion tr")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("Top-Right Quadrant"))

        // Era I (10) + Era II (10) + Era III Part 1 (5) + Step 50 (1) = 26 completed phases
        assertTrue(QazPhaseMasterplanCatalog.completedQphaseCount() >= 26)
    }

    @Test
    fun qphase21To25ComposeStudioCardNavigatesAllFiveEra3TabsCleanly() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazEra3AtlasAndDesktopStudioCard()
            }
        }

        // Tab 0: Q21 Dynamic Palette Harmonizer
        composeTestRule.onNodeWithTag("era3_atlas_desktop_studio_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era3_palette_sync_ship_btn").performClick()
        composeTestRule.onNodeWithTag("era3_palette_hex_label").assertIsDisplayed()

        // Tab 1: Q22 4K Atlas Crop Inspector
        composeTestRule.onNodeWithTag("era3_studio_tab_1").performClick()
        composeTestRule.onNodeWithTag("era3_crop_audit_btn").performClick()
        composeTestRule.onNodeWithTag("era3_crop_audit_summary").assertIsDisplayed()

        // Tab 2: Q23 Companion Orb Mood State Machine
        composeTestRule.onNodeWithTag("era3_studio_tab_2").performClick()
        composeTestRule.onNodeWithTag("era3_orb_state_coding").performClick()
        composeTestRule.onNodeWithTag("era3_orb_status_label").assertIsDisplayed()

        // Tab 3: Q24 Virtual Desktop Spaces 1–4
        composeTestRule.onNodeWithTag("era3_studio_tab_3").performClick()
        composeTestRule.onNodeWithTag("era3_space_chip_2").performClick()
        composeTestRule.onNodeWithTag("era3_active_space_label").assertIsDisplayed()

        // Tab 4: Q25 Window Snap Zones & Z-Order Deck
        composeTestRule.onNodeWithTag("era3_studio_tab_4").performClick()
        composeTestRule.onNodeWithTag("era3_snap_btn_left").performClick()
        composeTestRule.onNodeWithTag("era3_snap_btn_right").performClick()
        composeTestRule.onNodeWithTag("era3_snap_cycle_btn").performClick()
        composeTestRule.onNodeWithTag("era3_snap_summary_label").assertIsDisplayed()
    }
}
