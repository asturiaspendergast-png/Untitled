package com.example.qaz.motion

import android.content.Context
import android.provider.Settings
import com.example.qaz.power.PowerProfile
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.ThermalState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Formalized two-stage bubble motion lifecycle (Roadmap 151, 156, 193).
 * Resting bubbles stay permanently in [IDLE] with zero continuous animations.
 */
enum class MotionStage(val label: String) {
    IDLE("Static Rest"),
    LOAD_REVEAL("Stage A · Load Reveal"),
    INTERACTION_RESPONSE("Stage B · Interaction"),
}

/**
 * Shared semantic motion event registry across desktop bubbles, folders, and windows (Roadmap 193).
 */
enum class MotionEventId(val semanticId: String, val stage: MotionStage, val label: String) {
    DESKTOP_LOAD_REVEAL("motion.desktop.load_reveal", MotionStage.LOAD_REVEAL, "Desktop Load Reveal"),
    BUBBLE_SINGLE_TAP("motion.bubble.single_tap", MotionStage.INTERACTION_RESPONSE, "Single-Tap Coin Spin"),
    BUBBLE_DOUBLE_TAP("motion.bubble.double_tap", MotionStage.INTERACTION_RESPONSE, "Double-Tap Float Launch"),
    BUBBLE_LONG_PRESS("motion.bubble.long_press", MotionStage.INTERACTION_RESPONSE, "Long-Press Options Pulse"),
    BUBBLE_DRAG_LIFT("motion.bubble.drag_lift", MotionStage.INTERACTION_RESPONSE, "Drag Lift"),
    BUBBLE_DRAG_SETTLE("motion.bubble.drag_settle", MotionStage.INTERACTION_RESPONSE, "Drag Drop Spring Settle"),
    BUBBLE_FOCUS_HIGHLIGHT("motion.bubble.focus_highlight", MotionStage.INTERACTION_RESPONSE, "Pointer / Keyboard Focus"),
    FOLDER_OPEN("motion.folder.open", MotionStage.INTERACTION_RESPONSE, "Folder Orb Expand"),
    FOLDER_CLOSE("motion.folder.close", MotionStage.INTERACTION_RESPONSE, "Folder Orb Contract"),
}

/**
 * Configurable animation duration presets (Roadmap 173).
 */
enum class MotionDurationPreset(val label: String, val durationMultiplier: Float) {
    OFF("Off", 0f),
    REDUCED("Reduced", 0.55f),
    STANDARD("Standard", 1.0f),
    SHOWCASE("Showcase", 1.35f),
    ;

    companion object {
        fun fromNameOrDefault(name: String?): MotionDurationPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: STANDARD
    }
}

/**
 * Effective motion policy computed from user preferences, reduced-motion toggle, thermal/power state,
 * and Android's system animator duration scale (Roadmap 171-173, 199-200).
 */
data class MotionPolicySnapshot(
    val preset: MotionDurationPreset = MotionDurationPreset.STANDARD,
    val reducedMotionRequested: Boolean = false,
    val systemAnimatorScale: Float = 1f,
    val thermalOrBatteryRestricted: Boolean = false,
    val maxConcurrentReveals: Int = MAX_CONCURRENT_REVEALS,
) {
    val isMotionOff: Boolean
        get() = preset == MotionDurationPreset.OFF || systemAnimatorScale <= 0.001f

    val isReducedMotion: Boolean
        get() = isMotionOff || reducedMotionRequested || preset == MotionDurationPreset.REDUCED

    val allowLoadReveal: Boolean
        get() = !isMotionOff && !thermalOrBatteryRestricted

    val effectiveDurationScale: Float
        get() = if (isMotionOff) 0f else (preset.durationMultiplier * systemAnimatorScale).coerceIn(0f, 2f)

    fun scaledDurationMs(baseMs: Int): Int {
        if (isMotionOff) return 0
        return (baseMs * effectiveDurationScale).toInt().coerceIn(40, 1_200)
    }

    /**
     * Bounded stagger delay so densely populated desktops never spawn an unbounded burst
     * of concurrent reveal animations (Roadmap 153, 199).
     */
    fun revealDelayMs(index: Int): Int {
        if (!allowLoadReveal) return 0
        val cappedSlot = index.coerceAtLeast(0) % maxConcurrentReveals.coerceAtLeast(1)
        val groupWave = (index.coerceAtLeast(0) / maxConcurrentReveals.coerceAtLeast(1)).coerceAtMost(2)
        val baseDelay = cappedSlot * 28 + groupWave * 55
        return (baseDelay * effectiveDurationScale).toInt().coerceAtMost(320)
    }

    companion object {
        const val MAX_CONCURRENT_REVEALS = 6
    }
}

object QazMotionPolicyResolver {
    fun readSystemAnimatorScale(context: Context): Float {
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
    }

    fun resolve(
        presetName: String,
        reducedMotion: Boolean,
        powerProfile: PowerProfile,
        snapshot: DeviceSnapshot,
        systemAnimatorScale: Float = 1f,
    ): MotionPolicySnapshot {
        val preset = MotionDurationPreset.fromNameOrDefault(presetName)
        val batteryPct = snapshot.power.batteryPercent
        val isCharging = snapshot.power.chargingState == com.example.qaz.telemetry.ChargingState.CHARGING ||
            snapshot.power.chargingState == com.example.qaz.telemetry.ChargingState.FULL
        val lowResourceOrHot =
            powerProfile == PowerProfile.LOW_RESOURCE ||
                snapshot.power.batterySaverEnabled == true ||
                snapshot.power.thermalState == ThermalState.SEVERE ||
                snapshot.power.thermalState == ThermalState.CRITICAL ||
                (batteryPct != null && batteryPct in 1..15 && !isCharging)
        return MotionPolicySnapshot(
            preset = preset,
            reducedMotionRequested = reducedMotion,
            systemAnimatorScale = systemAnimatorScale.coerceAtLeast(0f),
            thermalOrBatteryRestricted = lowResourceOrHot,
            maxConcurrentReveals = if (lowResourceOrHot) 3 else MotionPolicySnapshot.MAX_CONCURRENT_REVEALS,
        )
    }
}

/**
 * Developer inspection snapshot & dropped-frame recorder for Phase 04 diagnostics (Roadmap 194, 195).
 */
data class MotionDiagnosticsState(
    val activeStage: MotionStage = MotionStage.IDLE,
    val lastEvent: MotionEventId? = null,
    val lastDurationMs: Long = 0L,
    val completedEventCount: Int = 0,
    val cancelledEventCount: Int = 0,
    val recordDroppedFrames: Boolean = false,
    val droppedFrameCount: Int = 0,
    val lastFrameDeltaMs: Float = 0f,
    val activeConcurrentCount: Int = 0,
)

class QazMotionDiagnosticsTracker {
    private val _state = MutableStateFlow(MotionDiagnosticsState())
    val state: StateFlow<MotionDiagnosticsState> = _state.asStateFlow()

    fun beginEvent(event: MotionEventId) {
        _state.update { s ->
            s.copy(
                activeStage = event.stage,
                lastEvent = event,
                activeConcurrentCount = (s.activeConcurrentCount + 1).coerceAtMost(MotionPolicySnapshot.MAX_CONCURRENT_REVEALS),
            )
        }
    }

    fun completeEvent(event: MotionEventId, durationMs: Long) {
        _state.update { s ->
            val nextActive = (s.activeConcurrentCount - 1).coerceAtLeast(0)
            s.copy(
                activeStage = if (nextActive == 0) MotionStage.IDLE else s.activeStage,
                lastEvent = event,
                lastDurationMs = durationMs.coerceAtLeast(0L),
                completedEventCount = s.completedEventCount + 1,
                activeConcurrentCount = nextActive,
            )
        }
    }

    fun cancelEvent(event: MotionEventId) {
        _state.update { s ->
            val nextActive = (s.activeConcurrentCount - 1).coerceAtLeast(0)
            s.copy(
                activeStage = if (nextActive == 0) MotionStage.IDLE else s.activeStage,
                lastEvent = event,
                cancelledEventCount = s.cancelledEventCount + 1,
                activeConcurrentCount = nextActive,
            )
        }
    }

    fun setRecordDroppedFrames(enabled: Boolean) {
        _state.update { it.copy(recordDroppedFrames = enabled) }
    }

    fun recordFrameDelta(deltaMs: Float, targetBudgetMs: Float = 16.67f) {
        _state.update { s ->
            if (!s.recordDroppedFrames) return@update s
            val dropped = if (deltaMs > targetBudgetMs * 1.5f) {
                ((deltaMs / targetBudgetMs).toInt() - 1).coerceAtLeast(1)
            } else {
                0
            }
            s.copy(
                lastFrameDeltaMs = deltaMs,
                droppedFrameCount = s.droppedFrameCount + dropped,
            )
        }
    }

    fun resetDroppedFrames() {
        _state.update { it.copy(droppedFrameCount = 0, lastFrameDeltaMs = 0f) }
    }
}
