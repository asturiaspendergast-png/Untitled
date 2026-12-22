package com.example.qaz.engines

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class QazGovernorProfile(val label: String) {
    OPTIMAL("Optimal Nebula"),
    BALANCED("Balanced"),
    POWER_SAVER("Power Saver"),
    THERMAL_THROTTLE("Thermal Throttle"),
    CRITICAL_RESCUE("Critical Rescue"),
}

data class QazPerformanceBudgetState(
    val profile: QazGovernorProfile = QazGovernorProfile.OPTIMAL,
    val glassBlurRadiusDp: Int = 20,
    val visualizerFpsCap: Int = 30,
    val aiInferenceThreads: Int = 4,
    val reducedMotionEnforced: Boolean = false,
    val batteryPercent: Int = 85,
    val charging: Boolean = false,
    val thermalLevel: Int = 0, // 0=NONE, 1=LIGHT, 2=MODERATE, 3=SEVERE, 4=CRITICAL
    val frameJankMs: Double = 11.2,
    val reason: String = "Nominal thermal headroom & smooth frame timing.",
)

/**
 * Qphase 37: Real-Time Thermal, Battery & Frame-Jank Budget Governor.
 *
 * Dynamically scales Nebula Glass blur radius, SkullGems FFT visualizer frame cap,
 * local AI inference thread concurrency, and Reduced Motion enforcement based on
 * deterministic thermal level, battery state, and observed frame duration.
 */
object QazThermalAndFrameGovernor {

    private val _state = MutableStateFlow(QazPerformanceBudgetState())
    val state: StateFlow<QazPerformanceBudgetState> = _state.asStateFlow()

    fun evaluateAndApply(
        batteryPercent: Int,
        isCharging: Boolean,
        thermalLevel: Int,
        observedFrameMs: Double,
    ): QazPerformanceBudgetState {
        val clampedBattery = batteryPercent.coerceIn(0, 100)
        val clampedThermal = thermalLevel.coerceIn(0, 4)
        val clampedFrameMs = observedFrameMs.coerceIn(4.0, 250.0)

        val next = when {
            clampedThermal >= 4 || (clampedBattery <= 10 && !isCharging) -> QazPerformanceBudgetState(
                profile = QazGovernorProfile.CRITICAL_RESCUE,
                glassBlurRadiusDp = 0,
                visualizerFpsCap = 0,
                aiInferenceThreads = 1,
                reducedMotionEnforced = true,
                batteryPercent = clampedBattery,
                charging = isCharging,
                thermalLevel = clampedThermal,
                frameJankMs = clampedFrameMs,
                reason = "Critical thermal/battery threshold — blur & FFT paused, single-thread AI safety mode.",
            )
            clampedThermal == 3 || clampedFrameMs >= 34.0 -> QazPerformanceBudgetState(
                profile = QazGovernorProfile.THERMAL_THROTTLE,
                glassBlurRadiusDp = 6,
                visualizerFpsCap = 12,
                aiInferenceThreads = 2,
                reducedMotionEnforced = true,
                batteryPercent = clampedBattery,
                charging = isCharging,
                thermalLevel = clampedThermal,
                frameJankMs = clampedFrameMs,
                reason = "Severe thermal or frame-jank (>34ms) detected — trimming glass blur & FFT cadence.",
            )
            clampedBattery <= 20 && !isCharging -> QazPerformanceBudgetState(
                profile = QazGovernorProfile.POWER_SAVER,
                glassBlurRadiusDp = 8,
                visualizerFpsCap = 15,
                aiInferenceThreads = 2,
                reducedMotionEnforced = false,
                batteryPercent = clampedBattery,
                charging = isCharging,
                thermalLevel = clampedThermal,
                frameJankMs = clampedFrameMs,
                reason = "Low battery (<20% on battery) — conserving GPU & CPU thread budget.",
            )
            clampedThermal == 2 || clampedFrameMs >= 22.0 -> QazPerformanceBudgetState(
                profile = QazGovernorProfile.BALANCED,
                glassBlurRadiusDp = 14,
                visualizerFpsCap = 24,
                aiInferenceThreads = 3,
                reducedMotionEnforced = false,
                batteryPercent = clampedBattery,
                charging = isCharging,
                thermalLevel = clampedThermal,
                frameJankMs = clampedFrameMs,
                reason = "Moderate load — balanced blur & 24 FPS visualizer budget.",
            )
            else -> QazPerformanceBudgetState(
                profile = QazGovernorProfile.OPTIMAL,
                glassBlurRadiusDp = 20,
                visualizerFpsCap = 30,
                aiInferenceThreads = 4,
                reducedMotionEnforced = false,
                batteryPercent = clampedBattery,
                charging = isCharging,
                thermalLevel = clampedThermal,
                frameJankMs = clampedFrameMs,
                reason = "Nominal thermal headroom & smooth frame timing.",
            )
        }

        _state.value = next
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "governor_apply",
            summary = "Governor -> ${next.profile.label} (blur=${next.glassBlurRadiusDp}dp, fft=${next.visualizerFpsCap}fps, aiThreads=${next.aiInferenceThreads})",
            outcome = "OK",
        )
        return next
    }

    fun reset() {
        _state.value = QazPerformanceBudgetState()
    }

    fun formatCliReport(s: QazPerformanceBudgetState = _state.value): String = buildString {
        appendLine("=== QAZ REAL-TIME THERMAL, BATTERY & FRAME-JANK GOVERNOR (Qphase 37) ===")
        appendLine("Profile : ${s.profile.label} · ReducedMotion=${s.reducedMotionEnforced}")
        appendLine("Inputs  : Battery=${s.batteryPercent}% (charging=${s.charging}) · ThermalLevel=${s.thermalLevel}/4 · Frame=${String.format(Locale.US, "%.1f", s.frameJankMs)}ms")
        appendLine("Budgets : GlassBlur=${s.glassBlurRadiusDp}dp · VisualizerCap=${s.visualizerFpsCap} FPS · AIThreads=${s.aiInferenceThreads}")
        appendLine("Policy  : ${s.reason}")
        append("Usage: qaz-governor [status|cool|warm|throttle|rescue|eval <bat%> <thermal0..4> <frameMs>]")
    }
}
