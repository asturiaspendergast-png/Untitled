package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BounceWallEdge
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.BubblePhysicsState
import com.example.qaz.core.QazBubblePhysicsEngine
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazMovableCompanionBubbleArena
import com.example.qaz.ui.QazScreensaverOverlay
import com.example.qaz.ui.SettingsScreen
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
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
class Phase74BubbleSlingshotAndScreensaverTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun slingshotChargeComputesZeroToHundredMeterAndInverseLaunchVector() {
        val zero = QazBubblePhysicsEngine.calculateSlingshotCharge(1f, 1f, maxPullPx = 200f)
        assertEquals(0, zero.powerPercent)
        assertEquals("00", zero.formattedMeter)
        assertEquals(0f, zero.launchVxPxPerSec, 0.01f)

        val half = QazBubblePhysicsEngine.calculateSlingshotCharge(-100f, 0f, maxPullPx = 200f)
        assertEquals(50, half.powerPercent)
        assertEquals("50", half.formattedMeter)
        assertTrue("Expected positive X velocity when pulled left", half.launchVxPxPerSec > 0f)
        assertTrue("Expected horizontal stretch > 1", half.stretchScaleX > 1f)
        assertTrue("Expected vertical squash < 1", half.stretchScaleY < 1f)

        val full = QazBubblePhysicsEngine.calculateSlingshotCharge(0f, 300f, maxPullPx = 200f)
        assertEquals(100, full.powerPercent)
        assertEquals("100", full.formattedMeter)
        assertTrue("Expected upward launch when pulled down", full.launchVyPxPerSec < -2000f)
    }

    @Test
    fun physicsBouncesOffAllFourWallsAndRespectsPerpetualScreensaverMode() {
        // Left wall hit
        val leftHit = QazBubblePhysicsEngine.stepBouncePhysics(
            state = BubblePhysicsState(xPx = 14f, yPx = 100f, vxPxPerSec = -600f, vyPxPerSec = 0f, isMoving = true),
            dtSec = 0.02f,
            boundsWidthPx = 500f,
            boundsHeightPx = 800f,
            bubbleSizePx = 56f,
            edgeMarginPx = 12f,
            perpetualScreensaver = false,
        )
        assertEquals(BounceWallEdge.LEFT, leftHit.lastBounceEdge)
        assertEquals(1, leftHit.wallBounces)
        assertTrue(leftHit.vxPxPerSec > 0f)

        // Right wall hit
        val rightHit = QazBubblePhysicsEngine.stepBouncePhysics(
            state = BubblePhysicsState(xPx = 431f, yPx = 100f, vxPxPerSec = 600f, vyPxPerSec = 0f, isMoving = true),
            dtSec = 0.02f,
            boundsWidthPx = 500f,
            boundsHeightPx = 800f,
            bubbleSizePx = 56f,
            edgeMarginPx = 12f,
            perpetualScreensaver = false,
        )
        assertEquals(BounceWallEdge.RIGHT, rightHit.lastBounceEdge)
        assertTrue(rightHit.vxPxPerSec < 0f)

        // Top & bottom wall hits
        val topHit = QazBubblePhysicsEngine.stepBouncePhysics(
            state = BubblePhysicsState(xPx = 200f, yPx = 13f, vxPxPerSec = 0f, vyPxPerSec = -500f, isMoving = true),
            dtSec = 0.02f,
            boundsWidthPx = 500f,
            boundsHeightPx = 800f,
            bubbleSizePx = 56f,
            edgeMarginPx = 12f,
            perpetualScreensaver = false,
        )
        assertEquals(BounceWallEdge.TOP, topHit.lastBounceEdge)
        assertTrue(topHit.vyPxPerSec > 0f)

        val bottomHit = QazBubblePhysicsEngine.stepBouncePhysics(
            state = BubblePhysicsState(xPx = 200f, yPx = 731f, vxPxPerSec = 0f, vyPxPerSec = 500f, isMoving = true),
            dtSec = 0.02f,
            boundsWidthPx = 500f,
            boundsHeightPx = 800f,
            bubbleSizePx = 56f,
            edgeMarginPx = 12f,
            perpetualScreensaver = false,
        )
        assertEquals(BounceWallEdge.BOTTOM, bottomHit.lastBounceEdge)
        assertTrue(bottomHit.vyPxPerSec < 0f)

        // Desktop mode settles at low speed; screensaver mode stays moving perpetually
        val settledDesktop = QazBubblePhysicsEngine.stepBouncePhysics(
            state = BubblePhysicsState(xPx = 200f, yPx = 200f, vxPxPerSec = 10f, vyPxPerSec = 10f, isMoving = true),
            dtSec = 0.04f,
            boundsWidthPx = 500f,
            boundsHeightPx = 800f,
            bubbleSizePx = 56f,
            perpetualScreensaver = false,
        )
        assertFalse(settledDesktop.isMoving)

        val cruisingScreensaver = QazBubblePhysicsEngine.stepBouncePhysics(
            state = BubblePhysicsState(xPx = 200f, yPx = 200f, vxPxPerSec = 10f, vyPxPerSec = 10f, isMoving = true),
            dtSec = 0.04f,
            boundsWidthPx = 500f,
            boundsHeightPx = 800f,
            bubbleSizePx = 56f,
            perpetualScreensaver = true,
        )
        assertTrue(cruisingScreensaver.isMoving)

        // Fraction conversion round-trip
        val (px, py) = QazBubblePhysicsEngine.fractionToPositionPx(0.25f, 0.75f, 500f, 800f, 56f, 14f)
        val (fx, fy) = QazBubblePhysicsEngine.positionPxToFraction(px, py, 500f, 800f, 56f, 14f)
        assertEquals(0.25f, fx, 0.01f)
        assertEquals(0.75f, fy, 0.01f)
    }

    @Test
    fun terminalBuiltinAndRegistryExposeScreensaverCommand() {
        val context = appContext()
        val specs = QazCommandRegistry.specs
        assertTrue(specs.any { it.name == "qaz-screensaver" && "screensaver" in it.aliases })

        val outcome1 = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "screensaver",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "Rootless SH", "Ready"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(outcome1.handled)
        assertEquals(BuiltinAction.LaunchScreensaver, outcome1.action)

        val outcome2 = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = "qaz-screensaver",
            activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
            engineLabel = "Rootless SH",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "Rootless SH", "Ready"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )
        assertTrue(outcome2.handled)
        assertEquals(BuiltinAction.LaunchScreensaver, outcome2.action)
    }

    @Test
    fun movableBubbleArenaDisplaysLockAndSlingshotPowerMeter() {
        var lockToggled = 0
        var openCalls = 0
        composeTestRule.setContent {
            QazGemstoneTheme {
                Box(modifier = Modifier.size(400.dp, 600.dp)) {
                    QazMovableCompanionBubbleArena(
                        locked = false,
                        savedXFrac = 0.85f,
                        savedYFrac = 0.85f,
                        onOpenCompanion = { openCalls++ },
                        onToggleLock = { lockToggled++ },
                        onSavePosition = { _, _ -> },
                        onBounceImpact = {},
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("qaz_companion_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_bubble_lock_toggle").assertIsDisplayed().performClick()
        assertEquals(1, lockToggled)

        composeTestRule.onNodeWithTag("qaz_companion_fab").performClick()
        assertEquals(1, openCalls)

        // Hold >=240ms then pull to engage slingshot power meter
        composeTestRule.onNodeWithTag("qaz_companion_fab").performTouchInput {
            down(center)
            advanceEventTime(320L)
            moveBy(Offset(-90f, -60f))
        }
        composeTestRule.onNodeWithTag("qaz_bubble_power_meter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qaz_companion_fab").performTouchInput { up() }
    }

    @Test
    fun settingsBuildAndKernelEasterEggTriggersScreensaverAfterFiveTaps() {
        var screensaverOpens = 0
        var lockUpdates = 0
        val hints = mutableListOf<String>()

        composeTestRule.setContent {
            QazGemstoneTheme {
                SettingsScreen(
                    preferences = QazUserPreferences(),
                    bridgeStatus = BridgeStatus(false, false, "Rootless SH", "Ready"),
                    onSelectWallpaper = {},
                    onSetAudioEnabled = {},
                    onSetAudioVolume = {},
                    onSetFontSize = {},
                    onSetManagedBridge = {},
                    onToggleCompanionBubbleLock = { lockUpdates++ },
                    onOpenScreensaverMode = { screensaverOpens++ },
                    onShowEasterEggHint = { hints += it },
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_bubble_lock_switch"))
        composeTestRule.onNodeWithTag("settings_bubble_lock_switch").performClick()
        assertEquals(1, lockUpdates)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_build_version_row"))
        repeat(4) {
            composeTestRule.onNodeWithTag("settings_build_version_row").performClick()
        }
        assertEquals(4, hints.size)
        assertEquals(0, screensaverOpens)

        composeTestRule.onNodeWithTag("settings_build_version_row").performClick()
        assertEquals(1, screensaverOpens)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_kernel_version_row"))
        repeat(5) {
            composeTestRule.onNodeWithTag("settings_kernel_version_row").performClick()
        }
        assertEquals(2, screensaverOpens)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_launch_screensaver_btn"))
        composeTestRule.onNodeWithTag("settings_launch_screensaver_btn").performClick()
        assertEquals(3, screensaverOpens)
    }

    @Test
    fun screensaverOverlayRendersControlsAndHandlesSlingshotAndExit() {
        var exits = 0
        var bounceSounds = 0
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazScreensaverOverlay(
                    onExit = { exits++ },
                    onBounceImpact = { bounceSounds++ },
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithTag("qaz_screensaver_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("screensaver_power_meter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("screensaver_pulse_btn").performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        assertTrue(bounceSounds >= 1)

        composeTestRule.onNodeWithTag("screensaver_pause_btn").performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("screensaver_qaz_bubble").performTouchInput {
            down(center)
            moveBy(Offset(80f, 80f))
            up()
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithTag("screensaver_exit_btn").performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        assertEquals(1, exits)
    }
}
