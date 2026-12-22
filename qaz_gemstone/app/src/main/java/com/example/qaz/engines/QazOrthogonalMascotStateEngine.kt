package com.example.qaz.engines

enum class QazMascotRuntimeMood(val id: String) {
    CALM("mood_calm"),
    CURIOUS("mood_curious"),
    FOCUSED("mood_focused"),
    ALERT("mood_alert"),
    CELEBRATING("mood_celebrating"),
}

enum class QazMascotStyleVariant(val id: String) {
    CLASSIC("style_classic"),
    CYBERPUNK("style_cyberpunk"),
    GEARPUNK("style_gearpunk"),
    HOLOGRAM("style_hologram"),
    MECHA_PILOT("style_mecha_pilot"),
}

enum class QazBubbleShipForm(val id: String) {
    STANDARD_ORB("ship_standard_orb"),
    INTERCEPTOR("ship_interceptor"),
    QUANTUM_CRUISER("ship_quantum_cruiser"),
    NOVA_PHOENIX("ship_nova_phoenix"),
}

enum class QazCombatFxOverlay(val id: String) {
    NONE("fx_none"),
    TWIN_LASER("fx_twin_laser"),
    PLASMA_SHIELD("fx_plasma_shield"),
    SHOCKWAVE_RING("fx_shockwave_ring"),
}

data class QazOrthogonalAvatarState(
    val mascotStyle: QazMascotStyleVariant = QazMascotStyleVariant.CLASSIC,
    val runtimeMood: QazMascotRuntimeMood = QazMascotRuntimeMood.CALM,
    val bubbleShipForm: QazBubbleShipForm = QazBubbleShipForm.STANDARD_ORB,
    val combatFx: QazCombatFxOverlay = QazCombatFxOverlay.NONE,
    val arcadeSessionActive: Boolean = false,
)

data class QazOrthogonalMascotAuditReport(
    val schemaVersion: String,
    val moodPreservesStyleVerified: Boolean,
    val stylePreservesMoodVerified: Boolean,
    val shipChangePreservesBothVerified: Boolean,
    val combatFxBlockedOutsideArcade: Boolean,
    val combatFxAllowedInArcade: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0511–QE.0520 [atlas_state]: Orthogonal Mascot Style, Mood, Bubble Ship & FX State Engine.
 *
 * Guarantees strict independence between Atlas 04 (runtime mood), Atlas 05 (user-selected mascot style),
 * Atlas 06 (Bubble Ship form), and Atlas 07 (arcade-only Combat FX overlays).
 */
object QazOrthogonalMascotStateEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-atlas-state-v1"

    fun applyRuntimeMood(state: QazOrthogonalAvatarState, newMood: QazMascotRuntimeMood): QazOrthogonalAvatarState =
        state.copy(runtimeMood = newMood)

    fun selectMascotStyle(state: QazOrthogonalAvatarState, newStyle: QazMascotStyleVariant): QazOrthogonalAvatarState =
        state.copy(mascotStyle = newStyle)

    fun selectBubbleShip(state: QazOrthogonalAvatarState, newShip: QazBubbleShipForm): QazOrthogonalAvatarState =
        state.copy(bubbleShipForm = newShip)

    fun triggerCombatFx(state: QazOrthogonalAvatarState, fx: QazCombatFxOverlay): QazOrthogonalAvatarState {
        if (!state.arcadeSessionActive) {
            return state.copy(combatFx = QazCombatFxOverlay.NONE)
        }
        return state.copy(combatFx = fx)
    }

    fun exitArcade(state: QazOrthogonalAvatarState): QazOrthogonalAvatarState =
        state.copy(arcadeSessionActive = false, combatFx = QazCombatFxOverlay.NONE)

    fun runOrthogonalStateAudit(): QazOrthogonalMascotAuditReport {
        val started = System.nanoTime()

        val initial = QazOrthogonalAvatarState(
            mascotStyle = QazMascotStyleVariant.CYBERPUNK,
            runtimeMood = QazMascotRuntimeMood.CALM,
            bubbleShipForm = QazBubbleShipForm.INTERCEPTOR,
            combatFx = QazCombatFxOverlay.NONE,
            arcadeSessionActive = false,
        )

        val afterMood = applyRuntimeMood(initial, QazMascotRuntimeMood.ALERT)
        val moodPreservesStyle = afterMood.mascotStyle == QazMascotStyleVariant.CYBERPUNK &&
            afterMood.bubbleShipForm == QazBubbleShipForm.INTERCEPTOR &&
            afterMood.runtimeMood == QazMascotRuntimeMood.ALERT

        val afterStyle = selectMascotStyle(afterMood, QazMascotStyleVariant.HOLOGRAM)
        val stylePreservesMood = afterStyle.runtimeMood == QazMascotRuntimeMood.ALERT &&
            afterStyle.mascotStyle == QazMascotStyleVariant.HOLOGRAM

        val afterShip = selectBubbleShip(afterStyle, QazBubbleShipForm.NOVA_PHOENIX)
        val shipPreservesBoth = afterShip.mascotStyle == QazMascotStyleVariant.HOLOGRAM &&
            afterShip.runtimeMood == QazMascotRuntimeMood.ALERT &&
            afterShip.bubbleShipForm == QazBubbleShipForm.NOVA_PHOENIX

        val idleFxAttempt = triggerCombatFx(afterShip, QazCombatFxOverlay.TWIN_LASER)
        val fxBlockedIdle = idleFxAttempt.combatFx == QazCombatFxOverlay.NONE

        val inArcade = afterShip.copy(arcadeSessionActive = true)
        val arcadeFx = triggerCombatFx(inArcade, QazCombatFxOverlay.TWIN_LASER)
        val afterExit = exitArcade(arcadeFx)
        val fxAllowedArcade = arcadeFx.combatFx == QazCombatFxOverlay.TWIN_LASER &&
            afterExit.combatFx == QazCombatFxOverlay.NONE

        val passed = moodPreservesStyle && stylePreservesMood && shipPreservesBoth && fxBlockedIdle && fxAllowedArcade
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazOrthogonalMascotAuditReport(
            schemaVersion = SCHEMA_VERSION,
            moodPreservesStyleVerified = moodPreservesStyle,
            stylePreservesMoodVerified = stylePreservesMood,
            shipChangePreservesBothVerified = shipPreservesBoth,
            combatFxBlockedOutsideArcade = fxBlockedIdle,
            combatFxAllowedInArcade = fxAllowedArcade,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazOrthogonalMascotAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0511–QE.0520) — ORTHOGONAL MASCOT & FX STATE ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (4-AXIS ORTHOGONALITY VERIFIED)" else "FAIL"}")
        appendLine("Axes      : moodKeepsStyle=${report.moodPreservesStyleVerified} · styleKeepsMood=${report.stylePreservesMoodVerified} · shipKeepsBoth=${report.shipChangePreservesBothVerified}")
        appendLine("Arcade FX : idleBlocked=${report.combatFxBlockedOutsideArcade} · arcadeAllowed=${report.combatFxAllowedInArcade}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-atlasstate [audit]")
    }
}
