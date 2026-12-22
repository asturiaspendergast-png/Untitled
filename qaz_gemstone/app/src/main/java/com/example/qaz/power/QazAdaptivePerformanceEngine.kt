package com.example.qaz.power

import android.os.Build
import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.TelemetryFormatters
import com.example.qaz.telemetry.ThermalState
import java.util.Locale

/**
 * Adaptive rendering presets (Roadmap 403, 423, 449).
 * Every preset is 100% reversible and never modifies user files, apps, or desktop layout.
 */
enum class AdaptiveRenderPreset(
    val displayName: String,
    val shortBadge: String,
    val description: String,
    val overdrawLayerBudget: Int,
    val targetMotionFps: Int,
) {
    AUTO(
        displayName = "Auto (Device-Adaptive)",
        shortBadge = "AUTO",
        description = "Selects Low Resource, Balanced, or High Fidelity from live RAM, thermal, battery, and display capability.",
        overdrawLayerBudget = 2,
        targetMotionFps = 60,
    ),
    LOW_RESOURCE(
        displayName = "Low Resource",
        shortBadge = "LOW",
        description = "Gradient glass fallback, 1-layer panels, 30 fps motion target, throttled visualizer & tight memory caps.",
        overdrawLayerBudget = 1,
        targetMotionFps = 30,
    ),
    BALANCED(
        displayName = "Balanced",
        shortBadge = "BAL",
        description = "Standard translucent gradients with guarded blur on API 31+, 60 fps motion target, balanced memory caps.",
        overdrawLayerBudget = 2,
        targetMotionFps = 60,
    ),
    HIGH_FIDELITY(
        displayName = "High Fidelity",
        shortBadge = "HIGH",
        description = "Full Nebula Glass polish and up to 90 fps adaptive motion where display & thermal headroom allow.",
        overdrawLayerBudget = 3,
        targetMotionFps = 90,
    ),
    ;

    companion object {
        fun fromNameOrDefault(name: String?): AdaptiveRenderPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Window width size classes for compact, medium, and expanded adaptive layouts (Roadmap 401, 428, 429).
 */
enum class DisplaySizeClass(val label: String, val widthRangeLabel: String, val recommendedColumns: Int) {
    COMPACT("Compact", "< 600 dp (Phone Portrait)", 4),
    MEDIUM("Medium", "600–839 dp (Foldable / Small Tablet)", 5),
    EXPANDED("Expanded", ">= 840 dp (Tablet / Desktop)", 7),
    ;

    companion object {
        fun fromWidthDp(widthDp: Int): DisplaySizeClass = when {
            widthDp >= 840 -> EXPANDED
            widthDp >= 600 -> MEDIUM
            else -> COMPACT
        }
    }
}

/**
 * Reasons a module's workload or fidelity is reduced/paused due to memory, thermal, or battery constraints (Roadmap 416).
 */
data class ModuleReductionNotice(
    val moduleName: String,
    val status: String,
    val reason: String,
    val level: AccessibleStatusLevel,
)

/**
 * Deterministic per-module memory budgets derived from device RAM and active rendering preset (Roadmap 415).
 */
data class QazMemoryBudget(
    val iconCacheMaxKb: Int,
    val terminalScrollbackMaxLines: Int,
    val mediaBufferMaxKb: Int,
    val aiContextMaxTokens: Int,
    val activePreset: AdaptiveRenderPreset,
    val rationale: String,
)

/**
 * Device-capability-driven rendering, layout, thermal, and workload profile (Roadmap 401, 406–408, 411, 413–416, 419, 423, 428, 430).
 */
data class DeviceCapabilityProfile(
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val androidRelease: String = Build.VERSION.RELEASE ?: "Unknown",
    val supportedAbis: List<String> = emptyList(),
    val cpuCores: Int? = null,
    val totalRamBytes: Long? = null,
    val availableRamBytes: Long? = null,
    val isLowMemory: Boolean? = null,
    val displayWidthDp: Int = 390,
    val displayHeightDp: Int = 844,
    val densityDpi: Int? = null,
    val displaySizeClass: DisplaySizeClass = DisplaySizeClass.COMPACT,
    val refreshRateHz: Float? = null,
    val isHighRefreshDisplay: Boolean = false,
    val requestedPreset: AdaptiveRenderPreset = AdaptiveRenderPreset.AUTO,
    val recommendedPreset: AdaptiveRenderPreset = AdaptiveRenderPreset.BALANCED,
    val effectivePreset: AdaptiveRenderPreset = AdaptiveRenderPreset.BALANCED,
    val autoLowResourceActive: Boolean = false,
    val autoLowResourceReason: String? = null,
    val userOverrodeAutoPreset: Boolean = false,
    val backdropBlurSupportedByOs: Boolean = false,
    val backdropBlurActive: Boolean = false,
    val glassRenderingPathLabel: String = "Translucent Gradient Fallback",
    val overdrawLayerBudget: Int = 2,
    val reduceTransparencyActive: Boolean = false,
    val motionTargetFps: Int = 60,
    val visualizerActive: Boolean = true,
    val visualizerFrameDelayMs: Long = 40L,
    val visualizerThrottled: Boolean = false,
    val visualizerThrottleReason: String? = null,
    val inferenceThroughputScale: Float = 1.0f,
    val inferencePausedForThermal: Boolean = false,
    val inferenceThermalReason: String? = null,
    val thermalCallbackActive: Boolean = false,
    val thermalMonitoringModeLabel: String = "Periodic poll fallback",
    val memoryBudget: QazMemoryBudget = QazMemoryBudget(
        iconCacheMaxKb = 8 * 1024,
        terminalScrollbackMaxLines = 2_000,
        mediaBufferMaxKb = 4 * 1024,
        aiContextMaxTokens = 1_536,
        activePreset = AdaptiveRenderPreset.BALANCED,
        rationale = "Balanced default budget",
    ),
    val reductionNotices: List<ModuleReductionNotice> = emptyList(),
    val runtimeFeatureSupport: Map<String, String> = emptyMap(),
)

enum class HeavyOperationKind(val label: String) {
    MODEL_IMPORT_OR_LOAD("Offline AI Model Load / Import"),
    MEDIA_LARGE_LOAD("Large Media Asset Load"),
    ARCHIVE_EXTRACTION("Archive Extraction"),
    SNAPSHOT_RESTORE("Workspace Snapshot Restore"),
}

/**
 * Pre-load memory, storage pressure, and low-battery advisory (Roadmap 417, 426, 443).
 */
data class PreloadAdvisory(
    val operation: HeavyOperationKind,
    val level: AccessibleStatusLevel,
    val requiresWarning: Boolean,
    val memoryWarning: String? = null,
    val storageWarning: String? = null,
    val batteryWarning: String? = null,
    val summary: String,
)

/**
 * Live per-module QAZ workload row (Roadmap 440, 441).
 */
data class QazModuleWorkloadRow(
    val moduleName: String,
    val active: Boolean,
    val cpuEstimate: String,
    val memoryEstimate: String,
    val audioUsage: String,
    val statusLevel: AccessibleStatusLevel,
    val detail: String,
)

data class LiveWorkloadSummary(
    val rows: List<QazModuleWorkloadRow> = emptyList(),
    val activeModuleCount: Int = 0,
    val backgroundPolicySummary: String = "Safe Foreground-Only Policy: zero persistent background services without an explicit user task.",
)

/**
 * Structured device compatibility matrix & performance thresholds (Roadmap 402, 445, 447).
 */
data class DeviceCompatibilityRow(
    val deviceClass: String,
    val expectedBehavior: String,
    val blurAndGlassPath: String,
    val verificationStatus: String,
)

data class PerformanceThresholdSpec(
    val deviceClass: String,
    val targetDesktopFps: Int,
    val maxP95FrameMs: Float,
    val maxIconCacheMb: Int,
    val measurementEvidence: String,
)

data class PowerFeatureDisclosure(
    val featureTitle: String,
    val qazCanControl: String,
    val qazCannotControl: String,
)

object QazAdaptivePerformanceEngine {

    const val LOW_RAM_THRESHOLD_BYTES = 4L * 1024L * 1024L * 1024L // 4 GiB
    const val LOW_STORAGE_WARNING_BYTES = 512L * 1024L * 1024L // 512 MiB
    const val LOW_BATTERY_WARNING_PERCENT = 20

    /**
     * Device compatibility matrix contrasting Samsung One UI (including Galaxy A53 5G)
     * with baseline Android emulator / AOSP behavior (Roadmap 402, 445).
     */
    val deviceCompatibilityMatrix: List<DeviceCompatibilityRow> = listOf(
        DeviceCompatibilityRow(
            deviceClass = "Samsung One UI (Galaxy A53 5G · Mid-Range 120Hz)",
            expectedBehavior = "Dynamic refresh switching (60/120Hz) & aggressive One UI background sleeping; QAZ observes display refresh without forcing a device-wide Hz lock.",
            blurAndGlassPath = "API 31+ RenderEffect eligible under Balanced/High Fidelity; drops cleanly to translucent gradient on Moderate/Severe thermal or Low Resource.",
            verificationStatus = "NOT TESTED on physical Galaxy A53 5G hardware — thresholds prepared for hardware profiling.",
        ),
        DeviceCompatibilityRow(
            deviceClass = "Baseline Android Emulator / AOSP (API 33–36)",
            expectedBehavior = "60 Hz software/SwiftShader composition, simulated battery/thermal intents, Robolectric JVM + Compose test harness verified.",
            blurAndGlassPath = "Translucent gradient fallback preferred under Low Resource or Reduce Transparency to keep overdraw <= 2 layers.",
            verificationStatus = "VERIFIED in automated Robolectric & Compose test suite.",
        ),
        DeviceCompatibilityRow(
            deviceClass = "Foldables & Tablets (Medium 600–839dp / Expanded >=840dp)",
            expectedBehavior = "Adapts column density, side-by-side panels, and resizable multi-window insets dynamically via BoxWithConstraints.",
            blurAndGlassPath = "Capability-gated per window size & RAM class without hardcoded phone dimensions.",
            verificationStatus = "VERIFIED across Compact, Medium, and Expanded Compose layout tests.",
        ),
    )

    /**
     * Performance acceptance thresholds per device class (Roadmap 402, 447).
     */
    val performanceAcceptanceThresholds: List<PerformanceThresholdSpec> = listOf(
        PerformanceThresholdSpec(
            deviceClass = "Low-RAM / Entry Handheld (<= 4 GB RAM)",
            targetDesktopFps = 30,
            maxP95FrameMs = 33.3f,
            maxIconCacheMb = 4,
            measurementEvidence = "Automated unit/budget cap verified (4 MB icon LRU, 500-line scrollback); on-device trace pending.",
        ),
        PerformanceThresholdSpec(
            deviceClass = "Mid-Range 60/120Hz (Galaxy A53 5G Class, 6–8 GB RAM)",
            targetDesktopFps = 60,
            maxP95FrameMs = 16.7f,
            maxIconCacheMb = 8,
            measurementEvidence = "NOT TESTED on physical Galaxy A53 5G; adaptive cap & thermal step-down verified in JVM tests.",
        ),
        PerformanceThresholdSpec(
            deviceClass = "High-Memory Tablet / Flagship (>= 8 GB RAM)",
            targetDesktopFps = 90,
            maxP95FrameMs = 11.1f,
            maxIconCacheMb = 12,
            measurementEvidence = "Adaptive 90 fps motion cap (never forces OS Hz) & 12 MB budget verified in JVM tests.",
        ),
    )

    /**
     * Honest per-feature power explanations including explicit OS limits (Roadmap 422, 448).
     */
    val powerFeatureDisclosures: List<PowerFeatureDisclosure> = listOf(
        PowerFeatureDisclosure(
            featureTitle = "App-Local Power Profiles & Adaptive Render Presets",
            qazCanControl = "Adjusts QAZ telemetry polling interval, SkullGems visualizer cadence, glass layer depth, motion frame-rate targets, and icon/scrollback memory caps.",
            qazCannotControl = "Cannot alter Linux CPU governors, kernel frequencies, GPU clocks, or Android's system-wide Battery Saver toggle.",
        ),
        PowerFeatureDisclosure(
            featureTitle = "Thermal & Low-Battery Throttling",
            qazCanControl = "Subscribes to PowerManager thermal callbacks (API 29+) with periodic-poll fallback to step down QAZ animations, visualizer FPS, and local AI token throughput.",
            qazCannotControl = "Cannot override SoC thermal throttling or read proprietary vendor thermal zones blocked by SELinux.",
        ),
        PowerFeatureDisclosure(
            featureTitle = "QAZ Workload & Cache Trimming",
            qazCanControl = "Trims QAZ shell scrollback, evicts off-screen QAZ icon bitmaps, pauses SkullGems audio, and stops QAZ's loopback X11 host.",
            qazCannotControl = "Cannot kill other installed Android apps, clear other apps' memory, or inspect other apps' private processes.",
        ),
        PowerFeatureDisclosure(
            featureTitle = "Background Work & Telemetry Polling",
            qazCanControl = "Pauses nonessential telemetry on background/idle and reduces background terminal polling when configured; runs zero persistent foreground services.",
            qazCannotControl = "Cannot exempt QAZ from Android Doze/App Standby without explicit user action inside Android System Settings.",
        ),
    )

    fun evaluateCapabilities(
        snapshot: DeviceSnapshot,
        requestedPreset: AdaptiveRenderPreset,
        powerProfile: PowerProfile,
        reduceTransparency: Boolean,
        thermalCallbackActive: Boolean,
        thermalOverrideEnabled: Boolean = false,
        viewportWidthDp: Int? = null,
        viewportHeightDp: Int? = null,
    ): DeviceCapabilityProfile {
        val densityScale = (snapshot.display.defaultDensityDpi ?: 420).coerceAtLeast(120) / 160f
        val derivedWidthDp = viewportWidthDp
            ?: snapshot.display.defaultWidthPx?.let { (it / densityScale).toInt().coerceAtLeast(320) }
            ?: 390
        val derivedHeightDp = viewportHeightDp
            ?: snapshot.display.defaultHeightPx?.let { (it / densityScale).toInt().coerceAtLeast(480) }
            ?: 844
        val sizeClass = DisplaySizeClass.fromWidthDp(derivedWidthDp)

        val refreshHz = snapshot.display.defaultRefreshRateHz
        val highRefresh = refreshHz != null && refreshHz >= 85f

        val totalRam = snapshot.memory.deviceTotalBytes
        val availRam = snapshot.memory.deviceAvailableBytes
        val lowMemFlag = snapshot.memory.isLowMemory == true
        val thermal = snapshot.power.thermalState
        val batterySaver = snapshot.power.batterySaverEnabled == true
        val batPct = snapshot.power.batteryPercent
        val charging = snapshot.power.chargingState == ChargingState.CHARGING ||
            snapshot.power.chargingState == ChargingState.FULL
        val lowBattery = batPct != null && batPct <= 15 && !charging

        val lowResourceReasons = mutableListOf<String>()
        if (powerProfile == PowerProfile.LOW_RESOURCE) lowResourceReasons += "Low Resource power profile active"
        if (lowMemFlag) lowResourceReasons += "Android reported low-memory state"
        if (totalRam != null && totalRam in 1L..LOW_RAM_THRESHOLD_BYTES) {
            lowResourceReasons += "Device RAM <= 4 GB (${TelemetryFormatters.formatBytes(totalRam)})"
        }
        if (availRam != null && availRam in 1L..(768L * 1024L * 1024L)) {
            lowResourceReasons += "Available RAM below 768 MB (${TelemetryFormatters.formatBytes(availRam)})"
        }
        if (thermal in setOf(ThermalState.SEVERE, ThermalState.CRITICAL, ThermalState.EMERGENCY, ThermalState.SHUTDOWN)) {
            lowResourceReasons += "Thermal state is ${thermal.label}"
        }
        if (batterySaver) lowResourceReasons += "Android Battery Saver is ON"
        if (lowBattery) lowResourceReasons += "Battery at ${batPct}% and discharging"

        val recommendedPreset = when {
            lowResourceReasons.isNotEmpty() -> AdaptiveRenderPreset.LOW_RESOURCE
            totalRam != null && totalRam >= 8L * 1024L * 1024L * 1024L &&
                thermal == ThermalState.NONE &&
                powerProfile == PowerProfile.PERFORMANCE_PREVIEW -> AdaptiveRenderPreset.HIGH_FIDELITY
            else -> AdaptiveRenderPreset.BALANCED
        }

        val effectivePreset = if (requestedPreset == AdaptiveRenderPreset.AUTO) {
            recommendedPreset
        } else {
            requestedPreset
        }
        val userOverrodeAuto = requestedPreset != AdaptiveRenderPreset.AUTO && requestedPreset != recommendedPreset
        val autoLowResourceActive = requestedPreset == AdaptiveRenderPreset.AUTO &&
            recommendedPreset == AdaptiveRenderPreset.LOW_RESOURCE

        val sdkInt = snapshot.os.sdkInt
        val blurSupportedByOs = sdkInt >= Build.VERSION_CODES.S // API 31+ RenderEffect
        val severeThermal = thermal in setOf(ThermalState.SEVERE, ThermalState.CRITICAL, ThermalState.EMERGENCY, ThermalState.SHUTDOWN)
        val moderateThermal = thermal == ThermalState.MODERATE || severeThermal
        val backdropBlurActive = blurSupportedByOs &&
            !reduceTransparency &&
            effectivePreset != AdaptiveRenderPreset.LOW_RESOURCE &&
            !moderateThermal

        val glassPathLabel = when {
            reduceTransparency -> "Opaque High-Legibility Surface (Reduce Transparency ON)"
            backdropBlurActive -> "Live Backdrop Blur (API $sdkInt RenderEffect)"
            !blurSupportedByOs -> "Translucent Gradient Fallback (API $sdkInt < 31)"
            effectivePreset == AdaptiveRenderPreset.LOW_RESOURCE -> "Translucent Gradient Fallback (Low Resource)"
            moderateThermal -> "Translucent Gradient Fallback (Thermal Protection)"
            else -> "Translucent Gradient Fallback"
        }

        val overdrawBudget = when {
            reduceTransparency -> 1
            effectivePreset == AdaptiveRenderPreset.LOW_RESOURCE -> 1
            moderateThermal -> 1
            else -> effectivePreset.overdrawLayerBudget
        }

        // Adaptive motion FPS target respects display Hz without forcing system refresh rate (Roadmap 411, 430)
        val displayCapFps = when {
            refreshHz == null -> 60
            refreshHz >= 85f -> 90
            else -> 60
        }
        val motionTargetFps = when {
            severeThermal || batterySaver || effectivePreset == AdaptiveRenderPreset.LOW_RESOURCE -> 30
            moderateThermal -> 45
            else -> effectivePreset.targetMotionFps.coerceAtMost(displayCapFps)
        }

        // Media visualizer throttling under thermal/battery pressure (Roadmap 413, 442)
        val basePolicy = PowerPolicy.forProfile(powerProfile)
        val vizThrottleReason = when {
            severeThermal -> "Throttled: Thermal state is ${thermal.label}"
            batterySaver -> "Throttled: Android Battery Saver is ON"
            effectivePreset == AdaptiveRenderPreset.LOW_RESOURCE -> "Throttled: Low Resource render preset"
            moderateThermal -> "Reduced cadence: Thermal state is ${thermal.label}"
            lowBattery -> "Reduced cadence: Battery <= 15% discharging"
            else -> null
        }
        val visualizerActive = when {
            severeThermal -> false
            effectivePreset == AdaptiveRenderPreset.LOW_RESOURCE && !basePolicy.previewRefreshEnabled -> false
            else -> basePolicy.previewRefreshEnabled
        }
        val visualizerDelayMs = when {
            severeThermal -> 180L
            batterySaver || effectivePreset == AdaptiveRenderPreset.LOW_RESOURCE -> maxOf(basePolicy.visualizerDelayMs, 120L)
            moderateThermal || lowBattery -> maxOf(basePolicy.visualizerDelayMs, 85L)
            effectivePreset == AdaptiveRenderPreset.HIGH_FIDELITY && highRefresh -> minOf(basePolicy.visualizerDelayMs, 24L)
            else -> basePolicy.visualizerDelayMs
        }

        // AI local inference thermal throttling / pause with explicit override (Roadmap 414)
        val inferencePausedForThermal = severeThermal && !thermalOverrideEnabled
        val inferenceThroughputScale = when {
            inferencePausedForThermal -> 0f
            severeThermal && thermalOverrideEnabled -> 0.5f
            moderateThermal -> 0.65f
            batterySaver || effectivePreset == AdaptiveRenderPreset.LOW_RESOURCE -> 0.75f
            else -> 1.0f
        }
        val inferenceThermalReason = when {
            inferencePausedForThermal -> "Inference paused due to ${thermal.label} thermal status (user override available)."
            severeThermal && thermalOverrideEnabled -> "Thermal override active: running at 50% token rate under ${thermal.label} pressure."
            moderateThermal -> "Token generation throttled to 65% due to ${thermal.label} thermal status."
            batterySaver -> "Token generation capped at 75% while Android Battery Saver is active."
            else -> null
        }

        val memoryBudget = computeMemoryBudget(effectivePreset, totalRam, availRam)
        val notices = mutableListOf<ModuleReductionNotice>()
        if (!backdropBlurActive && blurSupportedByOs) {
            notices += ModuleReductionNotice(
                moduleName = "Backdrop Blur",
                status = "Fallback Gradient",
                reason = glassPathLabel,
                level = AccessibleStatusLevel.INFO,
            )
        }
        if (vizThrottleReason != null) {
            notices += ModuleReductionNotice(
                moduleName = "SkullGems Visualizer",
                status = if (visualizerActive) "${visualizerDelayMs}ms cadence" else "Paused",
                reason = vizThrottleReason,
                level = if (severeThermal) AccessibleStatusLevel.WARN else AccessibleStatusLevel.INFO,
            )
        }
        if (inferenceThermalReason != null) {
            notices += ModuleReductionNotice(
                moduleName = "Offline AI Runtime",
                status = if (inferencePausedForThermal) "Paused" else "${(inferenceThroughputScale * 100).toInt()}% rate",
                reason = inferenceThermalReason,
                level = if (inferencePausedForThermal) AccessibleStatusLevel.CRITICAL else AccessibleStatusLevel.WARN,
            )
        }
        if (lowMemFlag || (availRam != null && availRam in 1L..(768L * 1024L * 1024L))) {
            notices += ModuleReductionNotice(
                moduleName = "Memory Budget",
                status = "${memoryBudget.iconCacheMaxKb / 1024} MB icons · ${memoryBudget.terminalScrollbackMaxLines} lines",
                reason = "Reduced caps active because available RAM is constrained (${TelemetryFormatters.formatBytes(availRam)}).",
                level = AccessibleStatusLevel.WARN,
            )
        }

        val featureSupport = linkedMapOf(
            "Android Version" to "Android ${snapshot.os.androidRelease ?: "Unknown"} (API $sdkInt)",
            "CPU ABIs" to snapshot.device.supportedAbis.ifEmpty { listOf("Unavailable") }.joinToString(", "),
            "Display Mode" to "${sizeClass.label} (${derivedWidthDp}×${derivedHeightDp}dp @ ${TelemetryFormatters.formatRefreshHz(refreshHz)})",
            "Live Backdrop Blur" to if (backdropBlurActive) "Active (API 31+ RenderEffect)" else glassPathLabel,
            "Thermal Listener" to if (thermalCallbackActive) "PowerManager Callback (API 29+)" else "Periodic Poll Fallback",
            "Native PTY JNI" to if (snapshot.health.nativePtyLoaded) "Loaded (libqazpty.so)" else "SH Bridge Fallback",
            "SAF Scoped Storage" to "Enabled (${snapshot.storage.safActiveGrantCount} active grants)",
        )

        return DeviceCapabilityProfile(
            sdkInt = sdkInt,
            androidRelease = snapshot.os.androidRelease ?: "Unknown",
            supportedAbis = snapshot.device.supportedAbis,
            cpuCores = snapshot.device.cpuCores,
            totalRamBytes = totalRam,
            availableRamBytes = availRam,
            isLowMemory = snapshot.memory.isLowMemory,
            displayWidthDp = derivedWidthDp,
            displayHeightDp = derivedHeightDp,
            densityDpi = snapshot.display.defaultDensityDpi,
            displaySizeClass = sizeClass,
            refreshRateHz = refreshHz,
            isHighRefreshDisplay = highRefresh,
            requestedPreset = requestedPreset,
            recommendedPreset = recommendedPreset,
            effectivePreset = effectivePreset,
            autoLowResourceActive = autoLowResourceActive,
            autoLowResourceReason = lowResourceReasons.takeIf { it.isNotEmpty() }?.joinToString(" · "),
            userOverrodeAutoPreset = userOverrodeAuto,
            backdropBlurSupportedByOs = blurSupportedByOs,
            backdropBlurActive = backdropBlurActive,
            glassRenderingPathLabel = glassPathLabel,
            overdrawLayerBudget = overdrawBudget,
            reduceTransparencyActive = reduceTransparency,
            motionTargetFps = motionTargetFps,
            visualizerActive = visualizerActive,
            visualizerFrameDelayMs = visualizerDelayMs,
            visualizerThrottled = vizThrottleReason != null,
            visualizerThrottleReason = vizThrottleReason,
            inferenceThroughputScale = inferenceThroughputScale,
            inferencePausedForThermal = inferencePausedForThermal,
            inferenceThermalReason = inferenceThermalReason,
            thermalCallbackActive = thermalCallbackActive,
            thermalMonitoringModeLabel = if (thermalCallbackActive) "Live callback (API 29+)" else "Periodic poll fallback",
            memoryBudget = memoryBudget,
            reductionNotices = notices,
            runtimeFeatureSupport = featureSupport,
        )
    }

    fun computeMemoryBudget(
        preset: AdaptiveRenderPreset,
        totalRamBytes: Long?,
        availableRamBytes: Long?,
    ): QazMemoryBudget {
        val constrainedRam = (totalRamBytes != null && totalRamBytes in 1L..LOW_RAM_THRESHOLD_BYTES) ||
            (availableRamBytes != null && availableRamBytes in 1L..(1024L * 1024L * 1024L))
        return when {
            preset == AdaptiveRenderPreset.LOW_RESOURCE || constrainedRam -> QazMemoryBudget(
                iconCacheMaxKb = 4 * 1024,
                terminalScrollbackMaxLines = 500,
                mediaBufferMaxKb = 2 * 1024,
                aiContextMaxTokens = 512,
                activePreset = preset,
                rationale = if (constrainedRam) "Constrained RAM budget active" else "Low Resource preset caps",
            )
            preset == AdaptiveRenderPreset.HIGH_FIDELITY -> QazMemoryBudget(
                iconCacheMaxKb = 12 * 1024,
                terminalScrollbackMaxLines = 4_000,
                mediaBufferMaxKb = 8 * 1024,
                aiContextMaxTokens = 3_072,
                activePreset = preset,
                rationale = "High Fidelity preset caps",
            )
            else -> QazMemoryBudget(
                iconCacheMaxKb = 8 * 1024,
                terminalScrollbackMaxLines = 2_000,
                mediaBufferMaxKb = 4 * 1024,
                aiContextMaxTokens = 1_536,
                activePreset = preset,
                rationale = "Balanced device budget",
            )
        }
    }

    /**
     * Evaluates memory, storage, and battery safety before starting heavy model/media/archive/restore work
     * (Roadmap 417, 426, 443).
     */
    fun evaluatePreloadAdvisory(
        operation: HeavyOperationKind,
        requiredBytes: Long,
        snapshot: DeviceSnapshot,
    ): PreloadAdvisory {
        val availRam = snapshot.memory.deviceAvailableBytes
        val availStorage = snapshot.storage.internalAppVolumeAvailableBytes
        val batPct = snapshot.power.batteryPercent
        val charging = snapshot.power.chargingState == ChargingState.CHARGING ||
            snapshot.power.chargingState == ChargingState.FULL
        val thermal = snapshot.power.thermalState

        val ramNeed = when (operation) {
            HeavyOperationKind.MODEL_IMPORT_OR_LOAD -> (requiredBytes * 1.25).toLong().coerceAtLeast(128L * 1024L * 1024L)
            HeavyOperationKind.MEDIA_LARGE_LOAD -> (requiredBytes / 2).coerceAtLeast(32L * 1024L * 1024L)
            else -> 64L * 1024L * 1024L
        }
        val memoryWarning = when {
            snapshot.memory.isLowMemory == true ->
                "Low memory flag active; loading ${TelemetryFormatters.formatBytes(requiredBytes)} may trigger OS eviction."
            availRam != null && ramNeed > availRam ->
                "Estimated RAM need (${TelemetryFormatters.formatBytes(ramNeed)}) exceeds available RAM (${TelemetryFormatters.formatBytes(availRam)})."
            else -> null
        }

        val storageMargin = requiredBytes + LOW_STORAGE_WARNING_BYTES
        val storageWarning = when {
            availStorage != null && availStorage < storageMargin ->
                "Storage pressure: ${TelemetryFormatters.formatBytes(availStorage)} free vs ${TelemetryFormatters.formatBytes(requiredBytes)} needed (+512 MB safety headroom)."
            else -> null
        }

        val batteryWarning = when {
            batPct != null && batPct <= LOW_BATTERY_WARNING_PERCENT && !charging ->
                "Low battery warning (${batPct}% discharging): connect power before starting ${operation.label}."
            snapshot.power.batterySaverEnabled == true && !charging ->
                "Android Battery Saver is enabled while discharging; ${operation.label} may run slowly or drain remaining charge."
            thermal in setOf(ThermalState.SEVERE, ThermalState.CRITICAL, ThermalState.EMERGENCY) ->
                "High thermal state (${thermal.label}): starting ${operation.label} may cause thermal throttling."
            else -> null
        }

        val warnings = listOfNotNull(memoryWarning, storageWarning, batteryWarning)
        val level = when {
            memoryWarning != null || storageWarning != null -> AccessibleStatusLevel.CRITICAL
            batteryWarning != null -> AccessibleStatusLevel.WARN
            else -> AccessibleStatusLevel.OK
        }
        val summary = if (warnings.isEmpty()) {
            "${operation.label}: pre-flight memory, storage, and battery checks passed."
        } else {
            "${operation.label} warning: ${warnings.joinToString(" | ")}"
        }
        return PreloadAdvisory(
            operation = operation,
            level = level,
            requiresWarning = warnings.isNotEmpty(),
            memoryWarning = memoryWarning,
            storageWarning = storageWarning,
            batteryWarning = batteryWarning,
            summary = summary,
        )
    }

    /**
     * Builds the live QAZ module workload summary card (Roadmap 440, 441).
     */
    fun buildLiveWorkloadSummary(
        activePtyCount: Int,
        openFloatingWindowCount: Int,
        isMediaPlaying: Boolean,
        isX11Running: Boolean,
        aiModelLoaded: Boolean,
        aiGenerating: Boolean,
        iconCacheKb: Int,
        telemetryIntervalMs: Long,
        backgroundPollingEnabled: Boolean,
    ): LiveWorkloadSummary {
        val rows = listOf(
            QazModuleWorkloadRow(
                moduleName = "Terminal / PTY Shells",
                active = activePtyCount > 0,
                cpuEstimate = if (activePtyCount > 0) "Low (${activePtyCount} shell${if (activePtyCount == 1) "" else "s"})" else "Idle",
                memoryEstimate = "${(activePtyCount * 4).coerceAtLeast(1)} MB est.",
                audioUsage = "None",
                statusLevel = if (activePtyCount > 3) AccessibleStatusLevel.WARN else if (activePtyCount > 0) AccessibleStatusLevel.OK else AccessibleStatusLevel.IDLE,
                detail = "$activePtyCount active session(s)",
            ),
            QazModuleWorkloadRow(
                moduleName = "SkullGems Media & Visualizer",
                active = isMediaPlaying,
                cpuEstimate = if (isMediaPlaying) "Moderate (DSP + Viz)" else "Idle",
                memoryEstimate = if (isMediaPlaying) "6 MB est." else "1 MB",
                audioUsage = if (isMediaPlaying) "Active Audio Focus" else "Released",
                statusLevel = if (isMediaPlaying) AccessibleStatusLevel.OK else AccessibleStatusLevel.IDLE,
                detail = if (isMediaPlaying) "Audio playback active" else "Stopped / Paused",
            ),
            QazModuleWorkloadRow(
                moduleName = "Offline AI Runtime",
                active = aiModelLoaded || aiGenerating,
                cpuEstimate = when {
                    aiGenerating -> "High (Generating)"
                    aiModelLoaded -> "Standby (Loaded)"
                    else -> "Idle"
                },
                memoryEstimate = if (aiModelLoaded) "Model resident" else "0 MB",
                audioUsage = "None",
                statusLevel = when {
                    aiGenerating -> AccessibleStatusLevel.WARN
                    aiModelLoaded -> AccessibleStatusLevel.INFO
                    else -> AccessibleStatusLevel.IDLE
                },
                detail = when {
                    aiGenerating -> "Active local inference"
                    aiModelLoaded -> "Model loaded in memory"
                    else -> "No model loaded"
                },
            ),
            QazModuleWorkloadRow(
                moduleName = "Desktop & Icon Cache",
                active = true,
                cpuEstimate = if (openFloatingWindowCount > 0) "Low ($openFloatingWindowCount floating)" else "Static Idle",
                memoryEstimate = String.format(Locale.US, "%.1f MB LRU", iconCacheKb / 1024.0f),
                audioUsage = "UI Cues only",
                statusLevel = AccessibleStatusLevel.OK,
                detail = "Shared icon LRU cache ($iconCacheKb KB)",
            ),
            QazModuleWorkloadRow(
                moduleName = "X11 Loopback Host & Telemetry",
                active = isX11Running,
                cpuEstimate = if (isX11Running) "Low (Loopback :0)" else "Ticker ${telemetryIntervalMs / 1000}s",
                memoryEstimate = if (isX11Running) "3 MB est." else "< 1 MB",
                audioUsage = "None",
                statusLevel = if (isX11Running) AccessibleStatusLevel.INFO else AccessibleStatusLevel.IDLE,
                detail = "X11=${if (isX11Running) "ON" else "OFF"} · BG poll=${if (backgroundPollingEnabled) "ON" else "OFF"}",
            ),
        )
        return LiveWorkloadSummary(
            rows = rows,
            activeModuleCount = rows.count { it.active },
            backgroundPolicySummary = if (backgroundPollingEnabled) {
                "Background diagnostics ticker enabled by profile; zero persistent foreground services."
            } else {
                "Safe Foreground-Only Policy: zero persistent foreground services; telemetry pauses on background."
            },
        )
    }

    /**
     * Generates a copyable local status summary strictly redacted of private file paths,
     * filenames, SAF URIs, and personal identifiers (Roadmap 439).
     */
    fun formatRedactedLocalStatusSummary(
        snapshot: DeviceSnapshot,
        capability: DeviceCapabilityProfile,
        workload: LiveWorkloadSummary,
        powerPolicy: PowerPolicyConfig,
        frameStats: FrameTelemetrySnapshot,
    ): String {
        val ramTotal = TelemetryFormatters.formatBytes(snapshot.memory.deviceTotalBytes)
        val ramFree = TelemetryFormatters.formatBytes(snapshot.memory.deviceAvailableBytes)
        val storageFree = TelemetryFormatters.formatBytes(snapshot.storage.internalAppVolumeAvailableBytes)
        val bat = snapshot.power.batteryPercent?.let { "$it%" } ?: "Unavailable"
        return buildString {
            appendLine("=== QAZ Local Status Summary (Redacted · No Private Paths) ===")
            appendLine("App: QAZ Gemstone ${snapshot.os.qazVersionName} | Android ${capability.androidRelease} (API ${capability.sdkInt})")
            appendLine("ABIs: ${capability.supportedAbis.ifEmpty { listOf("Unavailable") }.joinToString(", ")} | Cores: ${capability.cpuCores ?: "Unavailable"}")
            appendLine("Display: ${capability.displaySizeClass.label} (${capability.displayWidthDp}x${capability.displayHeightDp}dp) @ ${TelemetryFormatters.formatRefreshHz(capability.refreshRateHz)}")
            appendLine("Render Preset: ${capability.effectivePreset.displayName} (Requested=${capability.requestedPreset.shortBadge}) | Glass: ${capability.glassRenderingPathLabel}")
            appendLine("Power Profile: ${powerPolicy.profile.displayName} | Battery: $bat (${snapshot.power.chargingState.label}) | Thermal: ${snapshot.power.thermalState.label} [${capability.thermalMonitoringModeLabel}]")
            appendLine("Memory: $ramFree free / $ramTotal total | Storage Free: $storageFree | Budgets: icons=${capability.memoryBudget.iconCacheMaxKb / 1024}MB, scrollback=${capability.memoryBudget.terminalScrollbackMaxLines}L")
            appendLine("Frame Telemetry: Dropped=${frameStats.totalDroppedFrames} | Desktop p95=${String.format(Locale.US, "%.1f", frameStats.statsFor(FrameTelemetrySurface.DESKTOP).p95FrameMs)}ms | Viz p95=${String.format(Locale.US, "%.1f", frameStats.statsFor(FrameTelemetrySurface.MEDIA_VISUALIZER).p95FrameMs)}ms")
            appendLine("Active Modules (${workload.activeModuleCount}): ${workload.rows.filter { it.active }.joinToString(", ") { it.moduleName }.ifBlank { "Idle" }}")
            appendLine("Privacy: Private file names, directory paths, SAF URIs, and device serials are excluded.")
        }.trim()
    }
}
