package com.example

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.qaz.core.AndroidQuickTileStatus
import com.example.qaz.engines.QazErrorTelemetryRedactionEngine
import com.example.qaz.engines.QazLinuxXdgPackagingEngine
import com.example.qaz.engines.QazPersonaMemoryAndLinuxGateEngine
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.ui.QazGlassQuickShade
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave22PersonaRedactionPackagingAndTouchTargetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun personaMemoryAndTelemetryRedactorsInheritSharedKmpPatterns() {
        val rawPayload = buildString {
            append("gh=github_pat_11ABCDEF1234567890_secretToken99 ")
            append("slack=xoxb-1234567890-abcdef123456 ")
            append("aws=AKIAIOSFODNN7EXAMPLE ")
            append("client_secret=super_hidden_oauth_secret ")
            append("email=operator@example.org ssn=123-45-6789")
        }

        val (personaRedacted, wasRedacted) = QazPersonaMemoryAndLinuxGateEngine.redactSensitiveMemory(rawPayload)
        assertTrue(wasRedacted)
        assertFalse(personaRedacted.contains("github_pat_11ABCDEF1234567890_secretToken99"))
        assertFalse(personaRedacted.contains("xoxb-1234567890-abcdef123456"))
        assertFalse(personaRedacted.contains("AKIAIOSFODNN7EXAMPLE"))
        assertFalse(personaRedacted.contains("super_hidden_oauth_secret"))
        assertFalse(personaRedacted.contains("operator@example.org"))
        assertFalse(personaRedacted.contains("123-45-6789"))

        val (telemetryRedacted, hits) = QazErrorTelemetryRedactionEngine.redactStructuredText(rawPayload)
        assertTrue("Expected telemetry redactor hits > 0", hits > 0)
        assertFalse(telemetryRedacted.contains("github_pat_11ABCDEF1234567890_secretToken99"))
        assertFalse(telemetryRedacted.contains("xoxb-1234567890-abcdef123456"))
        assertFalse(telemetryRedacted.contains("AKIAIOSFODNN7EXAMPLE"))
        assertFalse(telemetryRedacted.contains("super_hidden_oauth_secret"))
        assertFalse(telemetryRedacted.contains("operator@example.org"))
    }

    @Test
    fun linuxXdgPackagingDefaultsMatchCanonicalVersion31() {
        val expectedVersion = BuildConfig.VERSION_NAME
        val desktopEntry = QazLinuxXdgPackagingEngine.generateDesktopEntry()
        val debControl = QazLinuxXdgPackagingEngine.generateDebControl()
        val rpmSpec = QazLinuxXdgPackagingEngine.generateRpmSpecHeader()
        val audit = QazLinuxXdgPackagingEngine.runLinuxPkgAudit()

        assertTrue(audit.allPassed)
        assertTrue(desktopEntry.contains("Version=$expectedVersion"))
        assertTrue(debControl.contains("Version: $expectedVersion-1"))
        assertTrue(rpmSpec.contains("Version:        $expectedVersion"))
    }

    @Test
    fun glassQuickShadeControlsMeet48dpMinimumTouchTargets() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazGlassQuickShade(
                    state = QazDesktopUiState(),
                    tileStatus = AndroidQuickTileStatus(),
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
                    onOpenTerminal = {},
                    onMediaPlayPause = {},
                    onMediaNext = {},
                )
            }
        }

        composeRule.onNodeWithTag("shade_close_btn")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("shade_switch_linux_btn")
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("shade_power_hud_btn")
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("shade_media_play_pause")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("shade_media_next")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("shade_audio_mute_btn")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }
}
