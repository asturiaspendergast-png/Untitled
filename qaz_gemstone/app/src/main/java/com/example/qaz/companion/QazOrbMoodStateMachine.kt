package com.example.qaz.companion

import android.content.Context
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class QazOrbChoreographyState(
    val displayTitle: String,
    val atlasMoodAssetId: String,
    val atlasMoodName: String,
    val coreMood: QazMoodState,
    val pulseCadenceMs: Long,
    val allowsContinuousAnimationWhenSettled: Boolean,
) {
    IDLE(
        displayTitle = "Idle (Zero-CPU Still)",
        atlasMoodAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_01",
        atlasMoodName = "Normal",
        coreMood = QazMoodState.NEUTRAL,
        pulseCadenceMs = 0L,
        allowsContinuousAnimationWhenSettled = false,
    ),
    FOCUSED(
        displayTitle = "Focused",
        atlasMoodAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_09",
        atlasMoodName = "Focused",
        coreMood = QazMoodState.NEUTRAL,
        pulseCadenceMs = 0L,
        allowsContinuousAnimationWhenSettled = false,
    ),
    CODING(
        displayTitle = "Coding / Terminal",
        atlasMoodAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_02",
        atlasMoodName = "Happy",
        coreMood = QazMoodState.HAPPY,
        pulseCadenceMs = 1200L,
        allowsContinuousAnimationWhenSettled = false,
    ),
    MUSIC(
        displayTitle = "SkullGems Audio",
        atlasMoodAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_03",
        atlasMoodName = "Excited",
        coreMood = QazMoodState.EXCITED,
        pulseCadenceMs = 650L,
        allowsContinuousAnimationWhenSettled = true,
    ),
    ARCADE_VICTORY(
        displayTitle = "Hidden GEMS Victory",
        atlasMoodAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_15",
        atlasMoodName = "Victory",
        coreMood = QazMoodState.CELEBRATING,
        pulseCadenceMs = 500L,
        allowsContinuousAnimationWhenSettled = false,
    ),
    THERMAL_WARNING(
        displayTitle = "Thermal Throttle Guard",
        atlasMoodAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_06",
        atlasMoodName = "Surprised",
        coreMood = QazMoodState.SURPRISED,
        pulseCadenceMs = 0L,
        allowsContinuousAnimationWhenSettled = false,
    ),
    SHIELDED(
        displayTitle = "Aegis Shielded",
        atlasMoodAssetId = "04_QAZ_MASCOT_EXPRESSIONS_25_14",
        atlasMoodName = "Shielded",
        coreMood = QazMoodState.SHIELDED,
        pulseCadenceMs = 900L,
        allowsContinuousAnimationWhenSettled = false,
    );

    companion object {
        fun fromToken(raw: String?): QazOrbChoreographyState? {
            val needle = raw?.trim()?.lowercase()?.replace('-', '_').orEmpty()
            return entries.firstOrNull {
                it.name.lowercase() == needle ||
                    it.atlasMoodName.lowercase() == needle ||
                    it.displayTitle.lowercase().contains(needle) && needle.length >= 3
            }
        }
    }
}

data class QazOrbChoreographySnapshot(
    val currentState: QazOrbChoreographyState = QazOrbChoreographyState.IDLE,
    val previousState: QazOrbChoreographyState? = null,
    val reducedMotionEnabled: Boolean = false,
    val thermalThrottleActive: Boolean = false,
    val effectivePulseCadenceMs: Long = 0L,
    val isConsumingIdleCpu: Boolean = false,
    val preservedMascotStyleAssetId: String = "05_QAZ_MASCOT_STYLE_VARIANTS_25_01",
    val transitionReason: String = "Initialized in zero-CPU idle state",
    val transitionCount: Int = 0,
)

/**
 * Qphase 23: QAZ Companion Orb Mood State Machine & Event Choreography.
 *
 * Unifies idle, focused, coding, music, arcade-victory, thermal-warning, and shielded transitions
 * mapped onto Atlas 04 mood expressions while strictly preserving Mascot Style invariance,
 * reduced-motion compliance, and zero idle CPU spin when settled.
 */
object QazOrbMoodStateMachine {

    private val _state = MutableStateFlow(QazOrbChoreographySnapshot())
    val state: StateFlow<QazOrbChoreographySnapshot> = _state.asStateFlow()

    private val _history = MutableStateFlow<List<String>>(emptyList())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    fun transitionTo(
        context: Context,
        target: QazOrbChoreographyState,
        reason: String = "Operator or subsystem trigger",
        reducedMotion: Boolean = _state.value.reducedMotionEnabled,
        thermalThrottle: Boolean = _state.value.thermalThrottleActive,
    ): QazOrbChoreographySnapshot {
        val prior = _state.value
        val effectiveTarget = if (thermalThrottle && target == QazOrbChoreographyState.MUSIC) {
            QazOrbChoreographyState.THERMAL_WARNING
        } else {
            target
        }

        // Capture Mascot Style before mood update to enforce orthogonal invariance
        val styleBefore = QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.value.selectedMascotStyleAssetId
        val updatedAtlas = QazIconAtlasPackCoordinator.setGlobalRuntimeMood(
            context = context,
            moodAssetId = effectiveTarget.atlasMoodAssetId,
            moodExpressionName = effectiveTarget.atlasMoodName,
        )
        check(updatedAtlas.selectedMascotStyleAssetId == styleBefore) {
            "Mood state machine invariant violated: Mascot Style changed during mood transition."
        }

        val effectivePulseMs = when {
            reducedMotion || thermalThrottle -> 0L
            effectiveTarget == QazOrbChoreographyState.IDLE -> 0L
            else -> effectiveTarget.pulseCadenceMs
        }
        val consumesIdleCpu = effectivePulseMs > 0L && effectiveTarget.allowsContinuousAnimationWhenSettled

        val next = QazOrbChoreographySnapshot(
            currentState = effectiveTarget,
            previousState = prior.currentState,
            reducedMotionEnabled = reducedMotion,
            thermalThrottleActive = thermalThrottle,
            effectivePulseCadenceMs = effectivePulseMs,
            isConsumingIdleCpu = consumesIdleCpu,
            preservedMascotStyleAssetId = updatedAtlas.selectedMascotStyleAssetId,
            transitionReason = reason,
            transitionCount = prior.transitionCount + 1,
        )
        _state.value = next

        val traceLine = "#${next.transitionCount} ${prior.currentState.name} -> ${effectiveTarget.name} (${effectiveTarget.atlasMoodName}, pulse=${effectivePulseMs}ms, idleCpu=$consumesIdleCpu)"
        _history.value = (listOf(traceLine) + _history.value).take(24)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.COMPANION,
            action = "orb_mood_transition",
            summary = traceLine,
            outcome = if (effectiveTarget == QazOrbChoreographyState.THERMAL_WARNING) "WARN" else "OK",
        )
        return next
    }

    fun settleToIdle(
        context: Context,
        reducedMotion: Boolean = _state.value.reducedMotionEnabled,
    ): QazOrbChoreographySnapshot = transitionTo(
        context = context,
        target = QazOrbChoreographyState.IDLE,
        reason = "Settled to zero-idle-CPU stillness",
        reducedMotion = reducedMotion,
        thermalThrottle = false,
    )

    fun resetForTest() {
        _state.value = QazOrbChoreographySnapshot()
        _history.value = emptyList()
    }

    fun formatCliReport(snapshot: QazOrbChoreographySnapshot = _state.value): String = buildString {
        appendLine("=== QAZ COMPANION ORB MOOD STATE MACHINE (Qphase 23) ===")
        appendLine("State      : ${snapshot.currentState.name} (${snapshot.currentState.displayTitle})")
        appendLine("Atlas Mood : ${snapshot.currentState.atlasMoodName} [${snapshot.currentState.atlasMoodAssetId}]")
        appendLine("Style Lock : Preserved Mascot Style [${snapshot.preservedMascotStyleAssetId}] (orthogonal invariant)")
        appendLine("Power/Motion: ReducedMotion=${snapshot.reducedMotionEnabled} · ThermalGuard=${snapshot.thermalThrottleActive} · Pulse=${snapshot.effectivePulseCadenceMs}ms · IdleCPU=${snapshot.isConsumingIdleCpu}")
        appendLine("Reason     : ${snapshot.transitionReason} (transitions=${snapshot.transitionCount})")
        append("Usage: qaz-orb-state [status|idle|focused|coding|music|arcade_victory|thermal_warning|shielded] [--reduced-motion|--thermal]")
    }
}
