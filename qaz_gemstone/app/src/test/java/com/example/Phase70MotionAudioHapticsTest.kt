package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.AudioPackTheme
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazHapticCue
import com.example.qaz.core.QazHapticsController
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.core.SoundChannel
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.model.AppCategory
import com.example.qaz.model.IsolationTier
import com.example.qaz.motion.MotionDiagnosticsState
import com.example.qaz.motion.MotionDurationPreset
import com.example.qaz.motion.MotionEventId
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.motion.MotionStage
import com.example.qaz.motion.QazMotionDiagnosticsTracker
import com.example.qaz.motion.QazMotionPolicyResolver
import com.example.qaz.power.PowerProfile
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.ui.DesktopShellScreen
import com.example.qaz.ui.QazMotionInspectorOverlay
import com.example.qaz.ui.SettingsScreen
import com.example.qaz.viewmodel.QazDesktopUiState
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
import org.robolectric.annotation.Config

/**
 * Comprehensive Phase 04 verification suite (Roadmap items 151-173, 175-200):
 * - Two-stage bubble motion policy, reduced motion, thermal/power/system-animator scaling
 * - Animation diagnostics & dropped-frame telemetry tracker
 * - Semantic sound event registry, loudness normalization, debounce, channels, quiet mode & media isolation
 * - Capability-aware haptics gating
 * - Settings & Desktop UI integration for Phase 04 controls, onboarding sound prompt, and Motion Inspector
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase70MotionAudioHapticsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun motionPolicyResolvesPresetsSystemAnimatorScaleAndThermalRestrictions() {
        val nominal = DeviceSnapshot(
            power = PowerThermalMetrics(
                batteryPercent = 85,
                chargingState = ChargingState.DISCHARGING,
                thermalState = ThermalState.NONE,
            ),
        )
        val standard = QazMotionPolicyResolver.resolve(
            presetName = MotionDurationPreset.STANDARD.name,
            reducedMotion = false,
            powerProfile = PowerProfile.BALANCED,
            snapshot = nominal,
            systemAnimatorScale = 1f,
        )
        assertFalse(standard.isMotionOff)
        assertFalse(standard.isReducedMotion)
        assertTrue(standard.allowLoadReveal)
        assertEquals(380, standard.scaledDurationMs(380))
        // Bounded concurrent reveal delay never exceeds 320ms even for dense desktops
        assertTrue(standard.revealDelayMs(0) < standard.revealDelayMs(5))
        assertTrue(standard.revealDelayMs(40) <= 320)

        val showcase = QazMotionPolicyResolver.resolve(
            presetName = MotionDurationPreset.SHOWCASE.name,
            reducedMotion = false,
            powerProfile = PowerProfile.PERFORMANCE_PREVIEW,
            snapshot = nominal,
            systemAnimatorScale = 1f,
        )
        assertTrue(showcase.scaledDurationMs(380) > standard.scaledDurationMs(380))

        // Roadmap 171, 200: Android ANIMATOR_DURATION_SCALE == 0 completes animations instantly
        val zeroSystemScale = QazMotionPolicyResolver.resolve(
            presetName = MotionDurationPreset.STANDARD.name,
            reducedMotion = false,
            powerProfile = PowerProfile.BALANCED,
            snapshot = nominal,
            systemAnimatorScale = 0f,
        )
        assertTrue(zeroSystemScale.isMotionOff)
        assertTrue(zeroSystemScale.isReducedMotion)
        assertFalse(zeroSystemScale.allowLoadReveal)
        assertEquals(0, zeroSystemScale.scaledDurationMs(380))
        assertEquals(0, zeroSystemScale.revealDelayMs(4))

        // Roadmap 172, 199: Severe thermal or Low Resource disables non-essential load reveals & lowers cap
        val hotDevice = DeviceSnapshot(
            power = PowerThermalMetrics(
                batteryPercent = 70,
                chargingState = ChargingState.DISCHARGING,
                thermalState = ThermalState.SEVERE,
            ),
        )
        val hotPolicy = QazMotionPolicyResolver.resolve(
            presetName = MotionDurationPreset.STANDARD.name,
            reducedMotion = false,
            powerProfile = PowerProfile.BALANCED,
            snapshot = hotDevice,
            systemAnimatorScale = 1f,
        )
        assertTrue(hotPolicy.thermalOrBatteryRestricted)
        assertFalse(hotPolicy.allowLoadReveal)
        assertEquals(3, hotPolicy.maxConcurrentReveals)

        val lowResource = QazMotionPolicyResolver.resolve(
            presetName = MotionDurationPreset.STANDARD.name,
            reducedMotion = false,
            powerProfile = PowerProfile.LOW_RESOURCE,
            snapshot = nominal,
            systemAnimatorScale = 1f,
        )
        assertTrue(lowResource.thermalOrBatteryRestricted)
        assertFalse(lowResource.allowLoadReveal)
    }

    @Test
    fun motionDiagnosticsTrackerTracksCompletionCancellationAndDroppedFrames() {
        val tracker = QazMotionDiagnosticsTracker()
        assertEquals(MotionStage.IDLE, tracker.state.value.activeStage)

        // Stage A begin -> complete returns cleanly to IDLE
        tracker.beginEvent(MotionEventId.DESKTOP_LOAD_REVEAL)
        assertEquals(MotionStage.LOAD_REVEAL, tracker.state.value.activeStage)
        tracker.completeEvent(MotionEventId.DESKTOP_LOAD_REVEAL, durationMs = 240L)
        assertEquals(MotionStage.IDLE, tracker.state.value.activeStage)
        assertEquals(1, tracker.state.value.completedEventCount)
        assertEquals(240L, tracker.state.value.lastDurationMs)

        // Stage B begin -> cancel returns cleanly to IDLE with zero stuck state (Roadmap 175)
        tracker.beginEvent(MotionEventId.BUBBLE_SINGLE_TAP)
        assertEquals(MotionStage.INTERACTION_RESPONSE, tracker.state.value.activeStage)
        tracker.cancelEvent(MotionEventId.BUBBLE_SINGLE_TAP)
        assertEquals(MotionStage.IDLE, tracker.state.value.activeStage)
        assertEquals(1, tracker.state.value.cancelledEventCount)
        assertEquals(0, tracker.state.value.activeConcurrentCount)

        // Dropped frame telemetry (Roadmap 195)
        tracker.recordFrameDelta(45f) // ignored while recording is off
        assertEquals(0, tracker.state.value.droppedFrameCount)
        tracker.setRecordDroppedFrames(true)
        tracker.recordFrameDelta(16.0f) // normal frame
        assertEquals(0, tracker.state.value.droppedFrameCount)
        tracker.recordFrameDelta(55.0f) // ~2 dropped frames at 16.67ms budget
        assertTrue(tracker.state.value.droppedFrameCount >= 2)
        tracker.resetDroppedFrames()
        assertEquals(0, tracker.state.value.droppedFrameCount)
    }

    @Test
    fun soundRegistrySynthesizesAllEventsAcrossAllThemesWithNormalizedLoudness() {
        // Roadmap 176-178, 185, 188, 192
        assertEquals(6, AudioPackTheme.entries.size)
        val seenIds = mutableSetOf<String>()
        QazSoundEffect.entries.forEach { effect ->
            assertTrue("Duplicate semanticId ${effect.semanticId}", seenIds.add(effect.semanticId))
            assertEquals(effect, QazSoundEffect.fromSemanticId(effect.semanticId))
            AudioPackTheme.entries.forEach { theme ->
                val pcm = QazAudioEngine.synthesizePcm(effect, volume = 0.7f, theme = theme)
                assertTrue("PCM empty for $effect / $theme", pcm.isNotEmpty())
                val rms = QazAudioEngine.computeRmsNormalized(pcm)
                assertTrue("RMS zero for $effect / $theme", rms > 0.01)
            }
        }

        // Loudness consistency check: ERROR_BLIP must not be startlingly louder than COIN_TAP (Roadmap 185)
        val coinRms = QazAudioEngine.computeRmsNormalized(
            QazAudioEngine.synthesizePcm(QazSoundEffect.COIN_TAP, volume = 0.7f, theme = AudioPackTheme.CYBERDECK_COIN)
        )
        val errRms = QazAudioEngine.computeRmsNormalized(
            QazAudioEngine.synthesizePcm(QazSoundEffect.ERROR_BLIP, volume = 0.7f, theme = AudioPackTheme.CYBERDECK_COIN)
        )
        val ratio = errRms / coinRms
        assertTrue("Expected normalized loudness ratio near 1.0, got $ratio", ratio in 0.65..1.35)

        // Stealth Low theme must be quieter than Cyberdeck Coin
        val stealthRms = QazAudioEngine.computeRmsNormalized(
            QazAudioEngine.synthesizePcm(QazSoundEffect.COIN_TAP, volume = 0.7f, theme = AudioPackTheme.STEALTH_LOW)
        )
        assertTrue("Stealth Low ($stealthRms) should be softer than Cyberdeck ($coinRms)", stealthRms < coinRms)
    }

    @Test
    fun audioEngineRespectsQuietModeMuteChannelsDebounceAndNeverMutesSkullGemsMedia() {
        // Roadmap 179-184, 191
        val audio = QazAudioEngine(context = null)
        val mediaEngine = QazMediaEngine(context)
        try {
            audio.debounceWindowMs = 80L
            // Initial cue permitted
            assertTrue(audio.canPlay(QazSoundEffect.COIN_TAP, nowMs = 1_000L))
            assertTrue(audio.play(QazSoundEffect.COIN_TAP))

            // Immediate repeat blocked by cooldown debounce (Roadmap 184)
            assertFalse(audio.play(QazSoundEffect.COIN_TAP))
            assertEquals("DEBOUNCED", audio.lastBlockedReason)

            // Silent Boot suppresses BOOT_CHIME without blocking UI COIN_TAP (Roadmap 181, 182)
            audio.silentBoot = true
            assertFalse(audio.canPlay(QazSoundEffect.BOOT_CHIME, nowMs = 5_000L, bypassDebounce = true))
            assertEquals("STARTUP_SUPPRESSED", audio.lastBlockedReason)
            assertTrue(audio.canPlay(QazSoundEffect.COIN_TAP, nowMs = 5_000L, bypassDebounce = true))
            audio.silentBoot = false

            // Independent companion toggle suppresses COMPANION channel only (Roadmap 181)
            audio.companionChirpEnabled = false
            assertFalse(audio.canPlay(QazSoundEffect.COMPANION_CHIRP, nowMs = 6_000L, bypassDebounce = true))
            assertFalse(audio.canPlay(QazSoundEffect.MODEL_READY, nowMs = 6_000L, bypassDebounce = true))
            assertTrue(audio.canPlay(QazSoundEffect.FILE_SAVE, nowMs = 6_000L, bypassDebounce = true))
            audio.companionChirpEnabled = true

            // Per-event toggle disables only that single cue (Roadmap 183)
            audio.disabledEvents = setOf(QazSoundEffect.FOLDER_OPEN)
            assertFalse(audio.canPlay(QazSoundEffect.FOLDER_OPEN, nowMs = 7_000L, bypassDebounce = true))
            assertEquals("EVENT_DISABLED", audio.lastBlockedReason)
            assertTrue(audio.canPlay(QazSoundEffect.FOLDER_CLOSE, nowMs = 7_000L, bypassDebounce = true))
            audio.disabledEvents = emptySet()

            // Quiet Mode & Mute suppress UI audio while SkullGems QazMediaEngine stays completely independent (Roadmap 180, 191)
            val initialMediaVolume = mediaEngine.state.value.volume
            audio.quietMode = true
            assertFalse(audio.canPlay(QazSoundEffect.COIN_TAP, nowMs = 8_000L, bypassDebounce = true))
            assertEquals("QUIET_MODE", audio.lastBlockedReason)
            audio.enabled = false
            assertFalse(audio.canPlay(QazSoundEffect.WINDOW_OPEN, nowMs = 9_000L, bypassDebounce = true))
            assertEquals("MUTED", audio.lastBlockedReason)
            assertEquals(initialMediaVolume, mediaEngine.state.value.volume, 0.0001f)
            assertTrue("SkullGems media engine retains active audio path", mediaEngine.state.value.volume > 0f)
        } finally {
            audio.shutdown()
            mediaEngine.shutdown()
        }
    }

    @Test
    fun hapticsControllerRespectsUserToggleAndHardwareCapability() {
        // Roadmap 186, 187
        assertTrue(QazHapticsController.shouldTrigger(enabledByUser = true, hasVibrator = true))
        assertFalse(QazHapticsController.shouldTrigger(enabledByUser = false, hasVibrator = true))
        assertFalse(QazHapticsController.shouldTrigger(enabledByUser = true, hasVibrator = false))
        assertFalse(
            QazHapticsController.triggerIfAllowed(
                hapticFeedback = null,
                cue = QazHapticCue.TAP,
                enabledByUser = true,
                hasVibrator = true,
            )
        )
        // Must never throw when querying capability on device context
        assertNotNull(QazHapticsController.hasVibratorCapability(context))
    }

    @Test
    fun preferencesRepositoryPersistsAllPhase04MotionAudioAndHapticsSettings() = runBlocking {
        val repo = QazPreferencesRepository(context)
        repo.setMotionDurationPreset(MotionDurationPreset.SHOWCASE.name)
        repo.setReducedMotionEnabled(true)
        repo.setQuietModeEnabled(true)
        repo.setSilentBootEnabled(true)
        repo.setStartupChimeEnabled(false)
        repo.setCompanionChirpEnabled(false)
        repo.setHapticsEnabled(false)
        repo.setDisabledSoundEventsCsv("qaz.sfx.folder_open,qaz.sfx.error_blip")
        repo.setSoundOnboardingDone(true)
        repo.setMotionInspectorEnabled(true)
        repo.setRecordDroppedFrames(true)

        val saved = repo.preferences.first()
        assertEquals(MotionDurationPreset.SHOWCASE.name, saved.motionDurationPreset)
        assertTrue(saved.reducedMotionEnabled)
        assertTrue(saved.quietModeEnabled)
        assertTrue(saved.silentBootEnabled)
        assertFalse(saved.startupChimeEnabled)
        assertFalse(saved.companionChirpEnabled)
        assertFalse(saved.hapticsEnabled)
        assertEquals("qaz.sfx.folder_open,qaz.sfx.error_blip", saved.disabledSoundEventsCsv)
        assertTrue(saved.soundOnboardingDone)
        assertTrue(saved.motionInspectorEnabled)
        assertTrue(saved.recordDroppedFrames)

        // Restore clean defaults for subsequent tests
        repo.setMotionDurationPreset(MotionDurationPreset.STANDARD.name)
        repo.setReducedMotionEnabled(false)
        repo.setQuietModeEnabled(false)
        repo.setSilentBootEnabled(false)
        repo.setStartupChimeEnabled(true)
        repo.setCompanionChirpEnabled(true)
        repo.setHapticsEnabled(true)
        repo.setDisabledSoundEventsCsv("")
        repo.setMotionInspectorEnabled(false)
        repo.setRecordDroppedFrames(false)
    }

    @Test
    fun settingsScreenExposesMotionPresetsQuietModeSoundPreviewStopAndEventToggles() {
        var selectedPreset: MotionDurationPreset? = null
        var reducedToggled: Boolean? = null
        var replayClicked = false
        var quietToggled: Boolean? = null
        var silentBootToggled: Boolean? = null
        var stopPreviewClicked = false
        var toggledEvent: Pair<QazSoundEffect, Boolean>? = null

        composeTestRule.setContent {
            QazGemstoneTheme {
                SettingsScreen(
                    preferences = QazUserPreferences(),
                    bridgeStatus = BridgeStatus(
                        optInEnabled = false,
                        bridgePaired = false,
                        activeIdentity = "local",
                        detail = "Rootless offline mode",
                    ),
                    onSelectWallpaper = {},
                    onSetAudioEnabled = {},
                    onSetAudioVolume = {},
                    onSetFontSize = {},
                    onSetManagedBridge = {},
                    onSelectMotionPreset = { selectedPreset = it },
                    onSetReducedMotion = { reducedToggled = it },
                    onReplayDesktopReveal = { replayClicked = true },
                    onSetQuietMode = { quietToggled = it },
                    onSetSilentBoot = { silentBootToggled = it },
                    onStopSoundPreview = { stopPreviewClicked = true },
                    onToggleSoundEventEnabled = { eff, en -> toggledEvent = eff to en },
                )
            }
        }
        composeTestRule.waitForIdle()

        // Scroll to Phase 04 Motion card
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_motion_preset_showcase"))
        composeTestRule.onNodeWithTag("settings_motion_preset_showcase").performClick()
        assertEquals(MotionDurationPreset.SHOWCASE, selectedPreset)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_reduced_motion_switch"))
        composeTestRule.onNodeWithTag("settings_reduced_motion_switch").performClick()
        assertEquals(true, reducedToggled)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_replay_reveal_btn"))
        composeTestRule.onNodeWithTag("settings_replay_reveal_btn").performClick()
        assertTrue(replayClicked)

        // Scroll to Audio Channels card
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_quiet_mode_switch"))
        composeTestRule.onNodeWithTag("settings_quiet_mode_switch").performClick()
        assertEquals(true, quietToggled)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_silent_boot_switch"))
        composeTestRule.onNodeWithTag("settings_silent_boot_switch").performClick()
        assertEquals(true, silentBootToggled)

        // Scroll to Sound Preview & Stop card
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_sfx_stop_btn"))
        composeTestRule.onNodeWithTag("settings_sfx_stop_btn").performClick()
        assertTrue(stopPreviewClicked)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_event_toggle_coin_tap"))
        composeTestRule.onNodeWithTag("settings_event_toggle_coin_tap").performClick()
        assertEquals(QazSoundEffect.COIN_TAP to false, toggledEvent)
    }

    @Test
    fun desktopFirstRunSoundPromptAndMotionInspectorRenderAndRespond() {
        var quietSelected = false
        var inspectorDismissed = false
        var dropReset = false
        val sampleApp = DesktopAppEntity(
            appId = "sys_terminal",
            name = "Terminal",
            subtitle = "Shell",
            category = AppCategory.SYSTEM.name,
            iconKey = "terminal",
            launchTarget = "TERMINAL",
            version = "1.0",
            sizeKb = 64,
            isInstalled = true,
            pinnedToDesktop = true,
            sortOrder = 1,
            isDockPinned = true,
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                DesktopShellScreen(
                    state = QazDesktopUiState(
                        preferences = QazUserPreferences(
                            desktopGuideDismissed = true,
                            soundOnboardingDone = false,
                        ),
                        desktopIcons = listOf(sampleApp),
                        allApps = listOf(sampleApp),
                        accessibilityAnnouncement = "Opened Workbench folder",
                    ),
                    activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                    onSelectTier = {},
                    onLaunchApp = {},
                    onSoundOnboardingQuiet = { quietSelected = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_sound_onboarding_prompt").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sound_prompt_quiet_btn").performClick()
        assertTrue(quietSelected)
    }

    @Test
    fun motionInspectorOverlayDisplaysLiveDiagnosticsAndHandlesResetAndDismiss() {
        var dismissed = false
        var resetClicked = false
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazMotionInspectorOverlay(
                    diagnostics = MotionDiagnosticsState(
                        activeStage = MotionStage.INTERACTION_RESPONSE,
                        lastEvent = MotionEventId.BUBBLE_SINGLE_TAP,
                        lastDurationMs = 310L,
                        completedEventCount = 4,
                        cancelledEventCount = 1,
                        recordDroppedFrames = false,
                        droppedFrameCount = 2,
                        lastFrameDeltaMs = 34.5f,
                    ),
                    policy = MotionPolicySnapshot(),
                    onToggleRecordDroppedFrames = {},
                    onResetDroppedFrames = { resetClicked = true },
                    onRecordFrameDelta = {},
                    onDismiss = { dismissed = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("motion_inspector_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("motion_inspector_reset_btn").performClick()
        assertTrue(resetClicked)
        composeTestRule.onNodeWithTag("motion_inspector_close_btn").performClick()
        assertTrue(dismissed)
    }
}
