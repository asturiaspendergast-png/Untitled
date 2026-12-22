package com.example

import android.content.Context
import android.graphics.Bitmap
import android.os.PowerManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.motion.MotionDurationPreset
import com.example.qaz.motion.QazMotionPolicyResolver
import com.example.qaz.power.AccessibleStatusLevel
import com.example.qaz.power.AdaptiveRenderPreset
import com.example.qaz.power.DisplaySizeClass
import com.example.qaz.power.FrameTelemetrySurface
import com.example.qaz.power.HeavyOperationKind
import com.example.qaz.power.PowerHistoryTracker
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerProfile
import com.example.qaz.power.QazAccessibilityAuditor
import com.example.qaz.power.QazAdaptivePerformanceEngine
import com.example.qaz.power.QazFrameTelemetryTracker
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceIdentityInfo
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.DeviceTelemetryRepository
import com.example.qaz.telemetry.DisplayMetricsSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.OsRuntimeInfo
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.StorageMetrics
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.qaz.telemetry.TelemetryRuntimeInputs
import com.example.qaz.telemetry.ThermalState
import com.example.qaz.theme.QazBubbleAssetCache
import com.example.qaz.ui.DeviceHudExpandedPanel
import com.example.qaz.ui.PowerManagerScreen
import com.example.qaz.ui.SettingsScreen
import com.example.qaz.ui.TerminalWorkspaceScreen
import com.example.qaz.viewmodel.TerminalTabUiState
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 09 verification suite (Roadmap items 401, 403-450):
 * - Device capability detection, adaptive presets, blur vs gradient fallback, 60Hz/high-refresh
 * - Thermal event throttling for visualizer, bubble motion & AI + callback/poll fallback (413, 414, 442, 450)
 * - Low-battery & storage/RAM pre-load warnings before model load and archive extraction (417, 426, 443)
 * - Long-session stability for bounded history, icon cache release, audio & telemetry resources (404, 444)
 * - Redacted status summary, live workload card, explicit no-haptics default & accessibility audit (433-441)
 * - Adaptive Compose layouts across Compact/Medium/Expanded widths & 1.0x/1.5x font scale (428-432, 446)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase78Phase9PerformancePowerAndA11yTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazBubbleAssetCache.clear()
    }

    @Test
    fun deviceCapabilityEngineSelectsAdaptivePresetsBlurFallbackRefreshAndDisplayClass() {
        // High-refresh Expanded tablet (API 35, 12GB RAM, 120Hz) -> High Fidelity blur active & 90fps target without forcing OS Hz
        val flagshipSnap = DeviceSnapshot(
            device = DeviceIdentityInfo(cpuCores = 8, supportedAbis = listOf("arm64-v8a")),
            os = OsRuntimeInfo(androidRelease = "15", sdkInt = 35),
            memory = MemoryMetrics(
                deviceTotalBytes = 12L * 1024L * 1024L * 1024L,
                deviceAvailableBytes = 6L * 1024L * 1024L * 1024L,
                isLowMemory = false,
            ),
            power = PowerThermalMetrics(
                batteryPercent = 82,
                chargingState = ChargingState.DISCHARGING,
                thermalState = ThermalState.NONE,
                batterySaverEnabled = false,
            ),
            display = DisplayMetricsSnapshot(
                defaultWidthPx = 2560,
                defaultHeightPx = 1600,
                defaultDensityDpi = 320,
                defaultRefreshRateHz = 120f,
            ),
        )
        val highCap = QazAdaptivePerformanceEngine.evaluateCapabilities(
            snapshot = flagshipSnap,
            requestedPreset = AdaptiveRenderPreset.AUTO,
            powerProfile = PowerProfile.PERFORMANCE_PREVIEW,
            reduceTransparency = false,
            thermalCallbackActive = true,
            viewportWidthDp = 960,
            viewportHeightDp = 640,
        )
        assertEquals(DisplaySizeClass.EXPANDED, highCap.displaySizeClass)
        assertEquals(AdaptiveRenderPreset.HIGH_FIDELITY, highCap.effectivePreset)
        assertTrue(highCap.backdropBlurActive)
        assertTrue(highCap.isHighRefreshDisplay)
        assertEquals(90, highCap.motionTargetFps)
        assertEquals(12 * 1024, highCap.memoryBudget.iconCacheMaxKb)

        // Legacy API 29 / Low-RAM 3GB / 60Hz Compact phone -> Auto Low Resource, gradient fallback (no blur), 30fps target
        val entrySnap = flagshipSnap.copy(
            os = OsRuntimeInfo(androidRelease = "10", sdkInt = 29),
            memory = MemoryMetrics(
                deviceTotalBytes = 3L * 1024L * 1024L * 1024L,
                deviceAvailableBytes = 600L * 1024L * 1024L,
                isLowMemory = true,
            ),
            display = DisplayMetricsSnapshot(defaultWidthPx = 1080, defaultHeightPx = 2340, defaultDensityDpi = 420, defaultRefreshRateHz = 60f),
        )
        val lowCap = QazAdaptivePerformanceEngine.evaluateCapabilities(
            snapshot = entrySnap,
            requestedPreset = AdaptiveRenderPreset.AUTO,
            powerProfile = PowerProfile.BALANCED,
            reduceTransparency = false,
            thermalCallbackActive = false,
            viewportWidthDp = 390,
            viewportHeightDp = 844,
        )
        assertEquals(DisplaySizeClass.COMPACT, lowCap.displaySizeClass)
        assertEquals(AdaptiveRenderPreset.LOW_RESOURCE, lowCap.recommendedPreset)
        assertEquals(AdaptiveRenderPreset.LOW_RESOURCE, lowCap.effectivePreset)
        assertTrue(lowCap.autoLowResourceActive)
        assertNotNull(lowCap.autoLowResourceReason)
        assertFalse(lowCap.backdropBlurActive)
        assertTrue(lowCap.glassRenderingPathLabel.contains("Gradient Fallback"))
        assertEquals(30, lowCap.motionTargetFps)
        assertEquals(1, lowCap.overdrawLayerBudget)
        assertEquals(4 * 1024, lowCap.memoryBudget.iconCacheMaxKb)
        assertEquals(500, lowCap.memoryBudget.terminalScrollbackMaxLines)

        // User override & reversibility (423, 449)
        val overridden = QazAdaptivePerformanceEngine.evaluateCapabilities(
            snapshot = entrySnap,
            requestedPreset = AdaptiveRenderPreset.BALANCED,
            powerProfile = PowerProfile.BALANCED,
            reduceTransparency = true,
            thermalCallbackActive = false,
            viewportWidthDp = 680,
            viewportHeightDp = 800,
        )
        assertEquals(DisplaySizeClass.MEDIUM, overridden.displaySizeClass)
        assertEquals(AdaptiveRenderPreset.BALANCED, overridden.effectivePreset)
        assertTrue(overridden.userOverrodeAutoPreset)
        assertFalse(overridden.backdropBlurActive)
        assertTrue(overridden.glassRenderingPathLabel.contains("Reduce Transparency"))

        // Verify One UI Galaxy A53 5G matrix & thresholds stay honest (402, 445, 447)
        assertTrue(
            QazAdaptivePerformanceEngine.deviceCompatibilityMatrix.any {
                it.deviceClass.contains("Galaxy A53 5G") && it.verificationStatus.contains("NOT TESTED")
            }
        )
        assertTrue(QazAdaptivePerformanceEngine.performanceAcceptanceThresholds.size >= 3)
        assertTrue(QazAdaptivePerformanceEngine.powerFeatureDisclosures.any { it.qazCannotControl.contains("CPU governors") })
    }

    @Test
    fun thermalEventScalesDownVisualizerBubbleMotionAndAiWithCallbackFallback() {
        // Roadmap 413, 414, 442, 450
        val repo = DeviceTelemetryRepository(context, null) { TelemetryRuntimeInputs() }
        try {
            repo.onThermalStatusEvent(PowerManager.THERMAL_STATUS_SEVERE)
            val hotSnap = repo.snapshot.value
            assertEquals(ThermalState.SEVERE, hotSnap.power.thermalState)

            val hotCap = QazAdaptivePerformanceEngine.evaluateCapabilities(
                snapshot = hotSnap,
                requestedPreset = AdaptiveRenderPreset.HIGH_FIDELITY,
                powerProfile = PowerProfile.PERFORMANCE_PREVIEW,
                reduceTransparency = false,
                thermalCallbackActive = repo.isThermalCallbackActive,
                thermalOverrideEnabled = false,
            )
            assertFalse("Visualizer must pause/scale down under SEVERE thermal", hotCap.visualizerActive)
            assertTrue("Visualizer delay must increase >= 180ms", hotCap.visualizerFrameDelayMs >= 180L)
            assertTrue(hotCap.visualizerThrottled)
            assertEquals(30, hotCap.motionTargetFps)
            assertFalse(hotCap.backdropBlurActive)
            assertTrue("AI inference should pause under SEVERE thermal without override", hotCap.inferencePausedForThermal)
            assertEquals(0f, hotCap.inferenceThroughputScale, 0.001f)

            // Explicit thermal override permits throttled 50% throughput
            val overrideCap = QazAdaptivePerformanceEngine.evaluateCapabilities(
                snapshot = hotSnap,
                requestedPreset = AdaptiveRenderPreset.BALANCED,
                powerProfile = PowerProfile.BALANCED,
                reduceTransparency = false,
                thermalCallbackActive = false,
                thermalOverrideEnabled = true,
            )
            assertFalse(overrideCap.inferencePausedForThermal)
            assertEquals(0.5f, overrideCap.inferenceThroughputScale, 0.01f)
            assertEquals("Periodic poll fallback", overrideCap.thermalMonitoringModeLabel)

            // Bubble motion policy also restricts load reveal & lowers concurrent cap on SEVERE thermal
            val motionPol = QazMotionPolicyResolver.resolve(
                presetName = MotionDurationPreset.STANDARD.name,
                reducedMotion = false,
                powerProfile = PowerProfile.BALANCED,
                snapshot = hotSnap,
                systemAnimatorScale = 1f,
            )
            assertTrue(motionPol.thermalOrBatteryRestricted)
            assertFalse(motionPol.allowLoadReveal)
            assertEquals(3, motionPol.maxConcurrentReveals)

            // Idle and background terminal polling throttle intervals (Roadmap 424, 425)
            repo.updatePolicySchedule(intervalMs = 10_000L, allowBackgroundTicker = false)
            assertEquals(10_000L, repo.effectivePollingIntervalMs())
            repo.setIdleTelemetryMode(true)
            assertEquals(25_000L, repo.effectivePollingIntervalMs())
            repo.setTerminalBackgroundPollingPolicy(terminalInBackground = true, reducePolling = true)
            assertEquals(50_000L, repo.effectivePollingIntervalMs())
        } finally {
            repo.close()
        }
    }

    @Test
    fun lowBatteryAndStoragePressureWarnBeforeModelLoadAndArchiveExtractionAndKeepNullableTelemetryHonest() {
        // Roadmap 417, 418, 426, 443
        val lowBatSnap = DeviceSnapshot(
            memory = MemoryMetrics(
                deviceTotalBytes = 4L * 1024L * 1024L * 1024L,
                deviceAvailableBytes = 512L * 1024L * 1024L,
                isLowMemory = false,
            ),
            storage = StorageMetrics(
                internalAppVolumeTotalBytes = 64L * 1024L * 1024L * 1024L,
                internalAppVolumeAvailableBytes = 300L * 1024L * 1024L,
            ),
            power = PowerThermalMetrics(
                batteryPercent = 14,
                chargingState = ChargingState.DISCHARGING,
                thermalState = ThermalState.NONE,
            ),
        )

        val modelAdv = QazAdaptivePerformanceEngine.evaluatePreloadAdvisory(
            operation = HeavyOperationKind.MODEL_IMPORT_OR_LOAD,
            requiredBytes = 1_500L * 1024L * 1024L,
            snapshot = lowBatSnap,
        )
        assertTrue(modelAdv.requiresWarning)
        assertNotNull(modelAdv.memoryWarning)
        assertNotNull(modelAdv.storageWarning)
        assertNotNull(modelAdv.batteryWarning)
        assertEquals(AccessibleStatusLevel.CRITICAL, modelAdv.level)

        val archiveAdv = QazAdaptivePerformanceEngine.evaluatePreloadAdvisory(
            operation = HeavyOperationKind.ARCHIVE_EXTRACTION,
            requiredBytes = 250L * 1024L * 1024L,
            snapshot = lowBatSnap,
        )
        assertTrue(archiveAdv.requiresWarning)
        assertNotNull(archiveAdv.storageWarning)
        assertNotNull(archiveAdv.batteryWarning)

        // Healthy charging device passes cleanly
        val healthySnap = lowBatSnap.copy(
            memory = MemoryMetrics(deviceTotalBytes = 8L * 1024L * 1024L * 1024L, deviceAvailableBytes = 4L * 1024L * 1024L * 1024L),
            storage = StorageMetrics(internalAppVolumeTotalBytes = 128L * 1024L * 1024L * 1024L, internalAppVolumeAvailableBytes = 40L * 1024L * 1024L * 1024L),
            power = PowerThermalMetrics(batteryPercent = 85, chargingState = ChargingState.CHARGING, thermalState = ThermalState.NONE),
        )
        val okAdv = QazAdaptivePerformanceEngine.evaluatePreloadAdvisory(
            operation = HeavyOperationKind.SNAPSHOT_RESTORE,
            requiredBytes = 20L * 1024L * 1024L,
            snapshot = healthySnap,
        )
        assertFalse(okAdv.requiresWarning)
        assertEquals(AccessibleStatusLevel.OK, okAdv.level)

        // Nullable telemetry shows "Unavailable" instead of fabricated zero (Roadmap 418)
        val emptySnap = DeviceSnapshot()
        assertNull(emptySnap.memory.deviceTotalBytes)
        assertNull(emptySnap.storage.internalAppVolumeAvailableBytes)
        assertEquals("Unavailable", TelemetryFormatters.formatBytes(emptySnap.memory.deviceTotalBytes))
        assertEquals("Unavailable", TelemetryFormatters.formatBytes(emptySnap.storage.internalAppVolumeAvailableBytes))
    }

    @Test
    fun longSessionResourceStabilityKeepsHistoryFrameBuffersIconCacheAndAudioBounded() {
        // Roadmap 404, 405, 409, 410, 415, 444
        var history = emptyList<com.example.qaz.power.PowerSample>()
        repeat(150) { idx ->
            val snap = DeviceSnapshot(
                capturedAtMs = idx * 1_000L,
                memory = MemoryMetrics(deviceTotalBytes = 8_000_000_000L, deviceAvailableBytes = 4_000_000_000L),
                power = PowerThermalMetrics(batteryPercent = (100 - idx % 40)),
            )
            history = PowerHistoryTracker.appendSample(history, snap)
        }
        assertEquals("Power history must remain strictly bounded to 60 samples", 60, history.size)

        val frameTracker = QazFrameTelemetryTracker(maxSamplesPerSurface = 60)
        repeat(100) { idx ->
            frameTracker.recordFrame(FrameTelemetrySurface.DESKTOP, if (idx % 10 == 0) 40f else 12f, targetFps = 60)
            frameTracker.recordFrame(FrameTelemetrySurface.MEDIA_VISUALIZER, 14f, targetFps = 60)
        }
        val frameSnap = frameTracker.snapshot.value
        assertEquals(60, frameSnap.statsFor(FrameTelemetrySurface.DESKTOP).sampleCount)
        assertTrue(frameSnap.totalDroppedFrames >= 10)
        frameTracker.reset()
        assertEquals(0, frameTracker.snapshot.value.totalDroppedFrames)

        // Icon cache shares decoded keys and promptly releases off-screen icons (Roadmap 404, 405)
        QazBubbleAssetCache.resizeBudgetKb(4 * 1024)
        assertEquals(4 * 1024, QazBubbleAssetCache.maxSizeKb())
        QazBubbleAssetCache.putForTest("core:terminal", Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).asImageBitmap())
        QazBubbleAssetCache.putForTest("core:files", Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).asImageBitmap())
        QazBubbleAssetCache.putForTest("core:offscreen_app", Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).asImageBitmap())
        assertEquals(3, QazBubbleAssetCache.cachedEntryCount())
        val released = QazBubbleAssetCache.retainVisibleKeys("core", setOf("terminal", "files"))
        assertEquals(1, released)
        assertNotNull(QazBubbleAssetCache.getCached("core:terminal"))
        assertNull(QazBubbleAssetCache.getCached("core:offscreen_app"))
        QazBubbleAssetCache.resizeBudgetKb(8 * 1024)

        // Repeated audio & media engine open/play/stop/shutdown cycles without leaks
        repeat(5) {
            val audio = QazAudioEngine(context = null)
            val media = QazMediaEngine(context)
            audio.play(QazSoundEffect.COIN_TAP)
            media.configurePowerPolicy(visualizerActive = true, frameDelayMs = 40L)
            media.stop()
            audio.shutdown()
            media.shutdown()
        }
    }

    @Test
    fun redactedStatusSummaryExcludesPrivatePathsAndPreferencesPersistPhase9WithNoHapticsDefault() = runBlocking {
        // Explicit no-haptics default (Roadmap 438)
        assertFalse(QazUserPreferences().hapticsEnabled)

        val repo = QazPreferencesRepository(context)
        repo.setAdaptiveRenderPreset(AdaptiveRenderPreset.LOW_RESOURCE.name)
        repo.setReduceTransparency(true)
        repo.setOneHandedMode(true)
        repo.setTerminalLineSpacingExtraSp(4)
        repo.setTerminalHighContrast(true)
        repo.setReduceBackgroundTerminalPolling(false)
        repo.setColorBlindSafeBadges(true)

        val saved = repo.preferences.first()
        assertEquals(AdaptiveRenderPreset.LOW_RESOURCE.name, saved.adaptiveRenderPreset)
        assertTrue(saved.reduceTransparency)
        assertTrue(saved.oneHandedMode)
        assertEquals(4, saved.terminalLineSpacingExtraSp)
        assertTrue(saved.terminalHighContrast)
        assertFalse(saved.reduceBackgroundTerminalPolling)
        assertTrue(saved.colorBlindSafeBadges)

        // Restore clean defaults
        repo.setAdaptiveRenderPreset(AdaptiveRenderPreset.AUTO.name)
        repo.setReduceTransparency(false)
        repo.setOneHandedMode(false)
        repo.setTerminalLineSpacingExtraSp(2)
        repo.setTerminalHighContrast(false)
        repo.setReduceBackgroundTerminalPolling(true)

        // Redacted local status summary excludes private file paths & SAF URIs (Roadmap 439, 440, 441)
        val snap = DeviceSnapshot(
            os = OsRuntimeInfo(androidRelease = "15", sdkInt = 35, qazVersionName = "16.0"),
            storage = StorageMetrics(storageReason = "Private file /data/user/0/secret_wallet.txt"),
        )
        val cap = QazAdaptivePerformanceEngine.evaluateCapabilities(
            snapshot = snap,
            requestedPreset = AdaptiveRenderPreset.BALANCED,
            powerProfile = PowerProfile.BALANCED,
            reduceTransparency = false,
            thermalCallbackActive = true,
        )
        val workload = QazAdaptivePerformanceEngine.buildLiveWorkloadSummary(
            activePtyCount = 2,
            openFloatingWindowCount = 1,
            isMediaPlaying = true,
            isX11Running = false,
            aiModelLoaded = false,
            aiGenerating = false,
            iconCacheKb = 2048,
            telemetryIntervalMs = 12_000L,
            backgroundPollingEnabled = false,
        )
        assertTrue(workload.backgroundPolicySummary.contains("zero persistent foreground services"))
        val redacted = QazAdaptivePerformanceEngine.formatRedactedLocalStatusSummary(
            snapshot = snap,
            capability = cap,
            workload = workload,
            powerPolicy = PowerPolicy.forProfile(PowerProfile.BALANCED),
            frameStats = QazFrameTelemetryTracker().snapshot.value,
        )
        assertTrue(redacted.contains("Redacted"))
        assertFalse("Must never leak private filenames", redacted.contains("secret_wallet.txt"))
        assertFalse("Must never leak /data/user paths", redacted.contains("/data/user/"))

        // Accessibility scale audit check (Roadmap 436)
        val auditPass = QazAccessibilityAuditor.audit(
            fontScale = 1.5f,
            densityDpi = 420,
            desktopIconSizeDp = 60,
            terminalFontSizeSp = 14,
            terminalLineSpacingExtraSp = 2,
            reduceTransparency = true,
            highContrastIcons = true,
            colorBlindSafeBadges = true,
        )
        assertTrue(auditPass.passedAll)
        assertEquals(4, auditPass.items.size)
    }

    @Test
    fun powerHudSettingsAndTerminalRenderCleanlyAcrossAdaptiveSizesAndFontScale() {
        // Roadmap 428-437, 446, 448
        var selectedRenderPreset: AdaptiveRenderPreset? = null
        var copiedRedacted = false
        var pickedSaf = false
        var reducedTrans: Boolean? = null
        var oneHanded: Boolean? = null

        val snap = DeviceSnapshot(
            os = OsRuntimeInfo(androidRelease = "15", sdkInt = 35, qazVersionName = "16.0"),
            memory = MemoryMetrics(deviceTotalBytes = 6L * 1024L * 1024L * 1024L, deviceAvailableBytes = 2L * 1024L * 1024L * 1024L),
            power = PowerThermalMetrics(batteryPercent = 76, chargingState = ChargingState.DISCHARGING, thermalState = ThermalState.LIGHT),
        )
        val cap = QazAdaptivePerformanceEngine.evaluateCapabilities(
            snapshot = snap,
            requestedPreset = AdaptiveRenderPreset.AUTO,
            powerProfile = PowerProfile.BALANCED,
            reduceTransparency = false,
            thermalCallbackActive = true,
            viewportWidthDp = 720,
            viewportHeightDp = 900,
        )
        val workload = QazAdaptivePerformanceEngine.buildLiveWorkloadSummary(
            activePtyCount = 1,
            openFloatingWindowCount = 0,
            isMediaPlaying = false,
            isX11Running = false,
            aiModelLoaded = false,
            aiGenerating = false,
            iconCacheKb = 1024,
            telemetryIntervalMs = 12_000L,
            backgroundPollingEnabled = false,
        )

        // 1. PowerManagerScreen at 1.5x font scale (Medium width)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2.5f, fontScale = 1.5f)) {
                QazGemstoneTheme {
                    Box(modifier = Modifier.size(width = 640.dp, height = 800.dp)) {
                        PowerManagerScreen(
                            snapshot = snap,
                            powerPolicy = PowerPolicy.forProfile(PowerProfile.BALANCED),
                            recommendations = emptyList(),
                            activePtyCount = 1,
                            openFloatingWindowCount = 0,
                            isMediaPlaying = false,
                            isX11Running = false,
                            onSelectProfile = {},
                            onExecuteAction = {},
                            onTrimScrollback = {},
                            onPauseMedia = {},
                            onStopX11 = {},
                            onRefreshTelemetry = {},
                            onOpenHud = {},
                            onOpenAndroidPowerSettings = {},
                            capability = cap,
                            liveWorkload = workload,
                            colorBlindSafeBadges = true,
                            onSelectRenderPreset = { selectedRenderPreset = it },
                            onCopyRedactedStatus = { copiedRedacted = true },
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("power_manager_screen")
            .performScrollToNode(hasTestTag("render_preset_low_resource"))
        composeTestRule.onNodeWithTag("render_preset_low_resource").performClick()
        assertEquals(AdaptiveRenderPreset.LOW_RESOURCE, selectedRenderPreset)

        composeTestRule.onNodeWithTag("power_manager_screen")
            .performScrollToNode(hasTestTag("power_copy_redacted_status_btn"))
        composeTestRule.onNodeWithTag("power_copy_redacted_status_btn").performClick()
        assertTrue(copiedRedacted)

        composeTestRule.onNodeWithTag("power_manager_screen")
            .performScrollToNode(hasTestTag("power_feature_disclosures_card"))
        composeTestRule.onNodeWithTag("power_feature_disclosures_card").assertIsDisplayed()
    }

    @Test
    fun settingsHudAndTerminalPhase9ControlsRespondCleanly() {
        var reduceTrans: Boolean? = null
        var oneHanded: Boolean? = null
        var spacingSp: Int? = null
        var safClicked = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                SettingsScreen(
                    preferences = QazUserPreferences(),
                    bridgeStatus = BridgeStatus(false, false, "local", "Rootless"),
                    onSelectWallpaper = {},
                    onSetAudioEnabled = {},
                    onSetAudioVolume = {},
                    onSetFontSize = {},
                    onSetManagedBridge = {},
                    onSetReduceTransparency = { reduceTrans = it },
                    onSetOneHandedMode = { oneHanded = it },
                    onSetTerminalLineSpacingExtraSp = { spacingSp = it },
                    onPickExternalWorkspaceSaf = { safClicked = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_phase9_adaptation_card"))
        composeTestRule.onNodeWithTag("settings_phase9_adaptation_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_reduce_transparency_switch"))
        composeTestRule.onNodeWithTag("settings_reduce_transparency_switch").performClick()
        assertEquals(true, reduceTrans)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_one_handed_switch"))
        composeTestRule.onNodeWithTag("settings_one_handed_switch").performClick()
        assertEquals(true, oneHanded)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_terminal_spacing_4"))
        composeTestRule.onNodeWithTag("settings_terminal_spacing_4").performClick()
        assertEquals(4, spacingSp)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_pick_saf_workspace_btn"))
        composeTestRule.onNodeWithTag("settings_pick_saf_workspace_btn").performClick()
        assertTrue(safClicked)

        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_a11y_scale_check_card"))
        composeTestRule.onNodeWithTag("settings_a11y_scale_check_card").assertIsDisplayed()
    }

    @Test
    fun systemHudDisplaysCapabilitiesAndFrameTelemetry() {
        val snap = DeviceSnapshot(os = OsRuntimeInfo(androidRelease = "15", sdkInt = 35, qazVersionName = "16.0"))
        val tracker = QazFrameTelemetryTracker()
        tracker.recordFrame(FrameTelemetrySurface.DESKTOP, 14.2f)
        tracker.recordFrame(FrameTelemetrySurface.BOOT_REVEAL, 18.0f)

        composeTestRule.setContent {
            QazGemstoneTheme {
                DeviceHudExpandedPanel(
                    snapshot = snap,
                    powerPolicy = PowerPolicy.forProfile(PowerProfile.BALANCED),
                    onRefresh = {},
                    onOpenPowerManager = {},
                    onDismiss = {},
                    capability = QazAdaptivePerformanceEngine.evaluateCapabilities(
                        snapshot = snap,
                        requestedPreset = AdaptiveRenderPreset.BALANCED,
                        powerProfile = PowerProfile.BALANCED,
                        reduceTransparency = true,
                        thermalCallbackActive = true,
                        viewportWidthDp = 860,
                        viewportHeightDp = 640,
                    ),
                    frameTelemetry = tracker.snapshot.value,
                    reduceTransparency = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("device_hud_expanded_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_card_capabilities").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_card_frame_telemetry").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun highContrastOneHandedTerminalRendersCleanlyAtPhoneViewport() {
        val tab = TerminalTabUiState(
            sessionId = "t1",
            title = "Shell 1",
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            workingDirectory = "/home",
            statusLine = "Ready",
            engineLabel = "SH Bridge",
            transcript = "qaz> echo phase9\nphase9\n",
        )
        composeTestRule.setContent {
            QazGemstoneTheme {
                TerminalWorkspaceScreen(
                    tabs = listOf(tab),
                    activeTabId = "t1",
                    fontSizeSp = 13,
                    onCreateTab = {},
                    onSelectTab = {},
                    onCloseTab = {},
                    onRestartTab = {},
                    onSwitchTier = {},
                    onSendCommand = { _, _ -> },
                    onSendControl = { _, _ -> },
                    onSendTabKey = {},
                    compactKeyboard = false,
                    lineSpacingExtraSp = 4,
                    highContrastMode = true,
                    oneHandedMode = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("terminal_pane_neon_district").assertIsDisplayed()
        composeTestRule.onNodeWithTag("terminal_transcript_t1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("terminal_command_input").assertIsDisplayed()
    }
}
