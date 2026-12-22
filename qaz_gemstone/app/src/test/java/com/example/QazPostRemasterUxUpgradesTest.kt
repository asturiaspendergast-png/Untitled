package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazCyberdeckThemeMode
import com.example.qaz.model.DesktopRoute
import com.example.qaz.ui.QazCyberdeckQuickLaunchPill
import com.example.qaz.ui.QazGlobalCommandPaletteOverlay
import com.example.qaz.ui.QazLinkHubScreen
import com.example.qaz.ui.VeraBishopCoreAppScreen
import com.example.ui.theme.QazCyberdeckThemeStore
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazPostRemasterUxUpgradesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var appContext: Context

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        QazCyberdeckThemeStore.setThemeMode(appContext, QazCyberdeckThemeMode.NEURAL_GRAPHITE)
    }

    @Test
    fun globalThemeStore_togglesAndPersistsNeuralGraphiteAndHighContrast() {
        var observedBgColor: Color? = null

        composeRule.setContent {
            QazGemstoneTheme {
                observedBgColor = MaterialTheme.colorScheme.background
                Text("Theme probe")
            }
        }
        composeRule.waitForIdle()
        assertEquals(Color(0xFF0A0E17), observedBgColor)

        val toggled = QazCyberdeckThemeStore.toggleThemeMode(appContext)
        assertEquals(QazCyberdeckThemeMode.HIGH_CONTRAST_DECK, toggled)
        composeRule.waitForIdle()
        assertEquals(Color(0xFF000000), observedBgColor)

        // Reset in-memory only and verify hydrate() restores persisted High-Contrast preference
        QazCyberdeckThemeStore.setThemeMode(null, QazCyberdeckThemeMode.NEURAL_GRAPHITE)
        QazCyberdeckThemeStore.hydrate(appContext)
        assertEquals(QazCyberdeckThemeMode.HIGH_CONTRAST_DECK, QazCyberdeckThemeStore.themeMode.value)
    }

    @Test
    fun veraBishopCore_drivesLivePixelCompanionStage_andHonorsReducedMotion() {
        composeRule.setContent {
            QazGemstoneTheme {
                VeraBishopCoreAppScreen(
                    onBackToDesktop = {},
                    onApplyVeraLlmScript = { _, _ -> },
                )
            }
        }

        // Live Pixel Companion stage is visible directly inside Tick Loop
        composeRule.onNodeWithTag("vera_pixel_companion_stage").assertIsDisplayed()
        composeRule.onNodeWithTag("vera_stage_caption_banner").performScrollTo().assertIsDisplayed()

        // Execute Tick #1 -> updates spoken [CC] transcript & viseme state
        composeRule.onNodeWithTag("vera_run_tick_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vera_stage_telemetry_readout")
            .assertTextContains("Viseme AA", substring = true)
        composeRule.onNodeWithTag("vera_stage_caption_banner")
            .assertTextContains("Tick #1", substring = true)

        // Open dedicated Pixel Stage tab and toggle Reduced Motion -> VFX locks to OFF
        composeRule.onNodeWithTag("vera_tab_pixel_stage").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vera_stage_reduced_motion_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vera_stage_telemetry_readout")
            .assertTextContains("VFX OFF", substring = true)
    }

    @Test
    fun qazLinkHub_enforcesLanOnlyGuard_revocation_unauthDeny_andAesGcmSync() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazLinkHubScreen(onBackToDesktop = {})
            }
        }

        composeRule.onNodeWithTag("qaz_link_qr_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("qaz_link_origin_badge")
            .assertTextContains("REMOTE (QAZ LINK)", substring = true)

        // Reject public WAN IP in LAN-only guard
        composeRule.onNodeWithTag("qaz_link_host_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("qaz_link_host_input").performTextInput("8.8.8.8")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_link_lan_guard_status")
            .assertTextContains("LAN GUARD BLOCKED", substring = true)

        // Unauthenticated attack probe is blocked with DENY
        composeRule.onNodeWithTag("qaz_link_probe_unauth_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_link_crypto_output")
            .assertTextContains("DENY", substring = true)

        // Real AES-256-GCM E2E Sync probe passes on-device
        composeRule.onNodeWithTag("qaz_link_probe_aes_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_link_crypto_output")
            .assertTextContains("AES-256-GCM", substring = true)
        composeRule.onNodeWithTag("qaz_link_crypto_output")
            .assertTextContains("Tamper rejected=true", substring = true)

        // Revoke peer -> switches origin badge to LOCAL immediately
        composeRule.onNodeWithTag("qaz_link_revoke_peer_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_link_origin_badge")
            .assertTextContains("LOCAL", substring = true)
    }

    @Test
    fun globalCommandPalette_searchesAndDispatchesWorkspaces_andTogglesTheme() {
        var navigatedRoute: DesktopRoute? = null
        var paletteOpenCount = 0

        composeRule.setContent {
            QazGemstoneTheme {
                QazCyberdeckQuickLaunchPill(onOpenPalette = { paletteOpenCount++ })
                QazGlobalCommandPaletteOverlay(
                    currentRoute = DesktopRoute.DESKTOP,
                    onNavigateRoute = { navigatedRoute = it },
                    onDismiss = {},
                )
            }
        }

        // Toggle global High-Contrast theme from inside the Command Palette
        composeRule.onNodeWithTag("qaz_palette_theme_toggle_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(QazCyberdeckThemeMode.HIGH_CONTRAST_DECK, QazCyberdeckThemeStore.themeMode.value)

        // Search "link" and dispatch QAZ Link Hub
        composeRule.onNodeWithTag("qaz_palette_search_input").performTextInput("link")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qaz_palette_cmd_act_qaz_link").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(DesktopRoute.QAZ_LINK_HUB, navigatedRoute)

        // Also verify 1-tap workspace chip dispatches Vera Bishop Core
        composeRule.onNodeWithTag("qaz_palette_workspace_persona_studio").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(DesktopRoute.VERA_BISHOP_CORE, navigatedRoute)
        assertTrue(paletteOpenCount == 0)
    }
}
