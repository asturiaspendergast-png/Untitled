package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.qaz.core.BoosterAttackMode
import com.example.qaz.core.QazBubblePhysicsEngine
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.UiLayoutMode
import com.example.qaz.ui.JoystickDirection
import com.example.qaz.ui.QazLoginScreen
import com.example.qaz.ui.QazRootlessSwordAppScreen
import com.example.qaz.ui.QazStoreAppScreen
import com.example.qaz.ui.QazTouchGamepadController
import com.example.qaz.ui.resolveJoystickVector
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class QazStoreBounceJoystickAndLoginTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bouncePhysics_15PercentAfter20_scalesBouncesAlienHpAndBoosterModes() {
        val p20 = QazBubblePhysicsEngine.computeBounceDifficultyProfile(20)
        val p35 = QazBubblePhysicsEngine.computeBounceDifficultyProfile(35)
        val p50 = QazBubblePhysicsEngine.computeBounceDifficultyProfile(50)
        val p65 = QazBubblePhysicsEngine.computeBounceDifficultyProfile(65)
        val p80 = QazBubblePhysicsEngine.computeBounceDifficultyProfile(80)
        val p95 = QazBubblePhysicsEngine.computeBounceDifficultyProfile(95)

        assertEquals(0, p20.extraBounceTiers)
        assertEquals(1, p35.extraBounceTiers)
        assertEquals(2, p50.extraBounceTiers)
        assertEquals(3, p65.extraBounceTiers)
        assertEquals(4, p80.extraBounceTiers)
        assertEquals(5, p95.extraBounceTiers)

        // Stronger launch power guarantees more bounces & harder multi-HP faster aliens
        assertTrue(p35.guaranteedMinBounces > p20.guaranteedMinBounces)
        assertTrue(p95.guaranteedMinBounces > p50.guaranteedMinBounces)
        assertTrue(p95.restitution > p20.restitution)
        assertTrue(p95.dragPerSec < p20.dragPerSec)
        assertEquals(1, p20.alienMaxHp)
        assertEquals(6, p95.alienMaxHp)
        assertTrue(p95.alienSpeedMultiplier > p20.alienSpeedMultiplier)

        // Every 4 bounces alternates rapid 360-degree rotational shooting and extra laser blast
        assertEquals(4, QazBubblePhysicsEngine.BOOSTER_TRIGGER_BOUNCES)
        assertEquals(BoosterAttackMode.ROTATIONAL_RAPID, QazBubblePhysicsEngine.boosterModeForCycle(1))
        assertEquals(BoosterAttackMode.EXTRA_LASER_BLAST, QazBubblePhysicsEngine.boosterModeForCycle(2))
        assertEquals(BoosterAttackMode.ROTATIONAL_RAPID, QazBubblePhysicsEngine.boosterModeForCycle(3))
        assertEquals(BoosterAttackMode.EXTRA_LASER_BLAST, QazBubblePhysicsEngine.boosterModeForCycle(4))
    }

    @Test
    fun touchGamepad_resolveJoystickVector_8DirectionsDeadzoneAndButtons() {
        assertEquals(JoystickDirection.CENTER, resolveJoystickVector(4f, 4f, 50f).direction)
        assertEquals(JoystickDirection.RIGHT, resolveJoystickVector(45f, 0f, 50f).direction)
        assertEquals(JoystickDirection.LEFT, resolveJoystickVector(-45f, 0f, 50f).direction)
        assertEquals(JoystickDirection.UP, resolveJoystickVector(0f, -45f, 50f).direction)
        assertEquals(JoystickDirection.DOWN, resolveJoystickVector(0f, 45f, 50f).direction)
        assertEquals(JoystickDirection.UP_RIGHT, resolveJoystickVector(35f, -35f, 50f).direction)
        assertEquals(JoystickDirection.DOWN_LEFT, resolveJoystickVector(-35f, 35f, 50f).direction)

        var pressedA = false
        var pressedDpadUp = false
        composeRule.setContent {
            QazGemstoneTheme {
                QazTouchGamepadController(
                    onDirectionTriggered = { if (it == JoystickDirection.UP) pressedDpadUp = true },
                    onActionA = { pressedA = true },
                )
            }
        }
        composeRule.onNodeWithTag("qaz_touch_gamepad").assertIsDisplayed()
        composeRule.onNodeWithTag("gamepad_joystick").assertIsDisplayed()
        composeRule.onNodeWithTag("gamepad_btn_a").performClick()
        assertTrue(pressedA)

        composeRule.onNodeWithTag("gamepad_mode_toggle").performClick()
        composeRule.onNodeWithTag("gamepad_dpad").assertIsDisplayed()
        composeRule.onNodeWithTag("gamepad_dpad_up").performClick()
        assertTrue(pressedDpadUp)
    }

    @Test
    fun rootlessSword_sandboxShellConsoleAnimatedStageAndGamepad_work() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRootlessSwordAppScreen(onBackToDesktop = {})
            }
        }
        composeRule.onNodeWithTag("rpg_sandbox_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("rpg_animated_stage").assertIsDisplayed()

        // Open isolated Tier 4 sandbox sub-shell and run `explore` directly
        composeRule.onNodeWithTag("rpg_sandbox_console_toggle").performClick()
        composeRule.onNodeWithTag("rpg_sandbox_console").assertIsDisplayed()
        composeRule.onNodeWithTag("rpg_sandbox_cmd_input").performTextInput("explore")
        composeRule.onNodeWithTag("rpg_sandbox_cmd_run").performClick()
        composeRule.onNodeWithTag("rpg_sandbox_console_toggle").performClick()
        composeRule.onNodeWithTag("rpg_battle_card").assertIsDisplayed()

        // Toggle touchscreen joystick gamepad deck
        composeRule.onNodeWithTag("rpg_gamepad_toggle").performClick()
        composeRule.onNodeWithTag("qaz_touch_gamepad").assertIsDisplayed()
    }

    @Test
    fun qazStore_downloadActivateLaunchAndMasterRoadmapTab_work() {
        var launchedRoute: DesktopRoute? = null
        composeRule.setContent {
            QazGemstoneTheme {
                QazStoreAppScreen(
                    onBackToDesktop = {},
                    onLaunchRoute = { launchedRoute = it },
                )
            }
        }
        composeRule.onNodeWithTag("qaz_store_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("store_hero_banner").assertIsDisplayed()

        // Download & Activate Rootless Sword inside QAZ Store, then launch it
        composeRule.onNodeWithTag("store_activate_rpg").performScrollTo().performClick()
        composeRule.onNodeWithTag("store_launch_rpg").performScrollTo().performClick()
        assertEquals(DesktopRoute.QAZ_ROOTLESS_SWORD, launchedRoute)

        // Inspect updated Master Roadmap Phase Plan tab
        composeRule.onNodeWithTag("store_tab_roadmap").performClick()
        composeRule.onNodeWithTag("store_roadmap_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("roadmap_phase_0").assertIsDisplayed()
    }

    @Test
    fun loginScreen_stitchReaperOsStyleAndUnlockCallback_work() {
        var unlockedName: String? = null
        var unlockedLayout: UiLayoutMode? = null
        var unlockedTier: IsolationTier? = null

        composeRule.setContent {
            QazGemstoneTheme {
                QazLoginScreen(
                    initialOperatorName = "operator",
                    initialLayoutMode = UiLayoutMode.AUTO,
                    initialTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                    onUnlockSession = { name, layout, tier ->
                        unlockedName = name
                        unlockedLayout = layout
                        unlockedTier = tier
                    },
                    onReplayBoot = {},
                )
            }
        }

        composeRule.onNodeWithTag("stitchreaper_profile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("stitchreaper_login_title").assertIsDisplayed()
        composeRule.onNodeWithTag("stitchreaper_local_profile_note").assertIsDisplayed()
        composeRule.onNodeWithTag("login_preset_developer").performClick()
        composeRule.onNodeWithTag("login_layout_linux_desktop").performClick()
        composeRule.onNodeWithTag("login_tier_3").performClick()
        composeRule.onNodeWithTag("login_unlock_button").performScrollTo().performClick()

        assertEquals("developer", unlockedName)
        assertEquals(UiLayoutMode.LINUX_DESKTOP, unlockedLayout)
        assertEquals(IsolationTier.TIER_3_DEV_WORKFLOW, unlockedTier)
    }
}
