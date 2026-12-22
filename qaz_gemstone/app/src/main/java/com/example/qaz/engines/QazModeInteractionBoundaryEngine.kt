package com.example.qaz.engines

enum class QazShellInteractionMode(val label: String) {
    MOBILE_COMPACT("Mobile Shell"),
    DESKTOP_FREEFORM("QAZ Desktop Mode"),
}

enum class QazOrbGestureEvent {
    SINGLE_TAP,
    DOUBLE_TAP,
    DRAG_START,
    POINTER_HOVER,
    SECONDARY_CLICK,
}

enum class QazOrbGestureResolution {
    PLAY_GLOSS_SHEEN_ONLY,
    LAUNCH_APPLICATION,
    OVERRIDE_INERTIA_AND_DRAG,
    SHOW_HOVER_HALO,
    OPEN_CONTEXT_MENU,
    IGNORED_IN_MOBILE_MODE,
}

data class QazModeBoundaryAuditReport(
    val schemaVersion: String,
    val singleTapSheenOnlyVerified: Boolean,
    val doubleTapLaunchesVerified: Boolean,
    val dragOverridesInertiaVerified: Boolean,
    val desktopHoverAndContextAllowed: Boolean,
    val mobileBlocksFreeformLeakage: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0531–QE.0540 [mode_boundary]: Mobile vs QAZ Desktop Mode Interaction Boundary Engine.
 *
 * Strictly enforces touch/pointer gesture semantics across Mobile Shell and QAZ Desktop Mode:
 * single-tap sheen, double-tap activation, immediate drag inertia override, and mode isolation.
 */
object QazModeInteractionBoundaryEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-mode-boundary-v1"

    fun resolveGesture(
        mode: QazShellInteractionMode,
        gesture: QazOrbGestureEvent,
        inertiaVelocityPxPerSec: Float = 0f,
    ): Pair<QazOrbGestureResolution, Float> = when (gesture) {
        QazOrbGestureEvent.SINGLE_TAP -> QazOrbGestureResolution.PLAY_GLOSS_SHEEN_ONLY to inertiaVelocityPxPerSec
        QazOrbGestureEvent.DOUBLE_TAP -> QazOrbGestureResolution.LAUNCH_APPLICATION to 0f
        QazOrbGestureEvent.DRAG_START -> QazOrbGestureResolution.OVERRIDE_INERTIA_AND_DRAG to 0f
        QazOrbGestureEvent.POINTER_HOVER -> {
            if (mode == QazShellInteractionMode.DESKTOP_FREEFORM) {
                QazOrbGestureResolution.SHOW_HOVER_HALO to inertiaVelocityPxPerSec
            } else {
                QazOrbGestureResolution.IGNORED_IN_MOBILE_MODE to inertiaVelocityPxPerSec
            }
        }
        QazOrbGestureEvent.SECONDARY_CLICK -> {
            if (mode == QazShellInteractionMode.DESKTOP_FREEFORM) {
                QazOrbGestureResolution.OPEN_CONTEXT_MENU to inertiaVelocityPxPerSec
            } else {
                QazOrbGestureResolution.IGNORED_IN_MOBILE_MODE to inertiaVelocityPxPerSec
            }
        }
    }

    fun allowFreeformWindowSpawn(mode: QazShellInteractionMode): Boolean =
        mode == QazShellInteractionMode.DESKTOP_FREEFORM

    fun runModeBoundaryAudit(): QazModeBoundaryAuditReport {
        val started = System.nanoTime()

        val (singleRes, _) = resolveGesture(QazShellInteractionMode.MOBILE_COMPACT, QazOrbGestureEvent.SINGLE_TAP, 120f)
        val (doubleRes, doubleVel) = resolveGesture(QazShellInteractionMode.MOBILE_COMPACT, QazOrbGestureEvent.DOUBLE_TAP, 120f)
        val (dragRes, dragVel) = resolveGesture(QazShellInteractionMode.MOBILE_COMPACT, QazOrbGestureEvent.DRAG_START, 480f)

        val (deskHover, _) = resolveGesture(QazShellInteractionMode.DESKTOP_FREEFORM, QazOrbGestureEvent.POINTER_HOVER)
        val (deskMenu, _) = resolveGesture(QazShellInteractionMode.DESKTOP_FREEFORM, QazOrbGestureEvent.SECONDARY_CLICK)
        val (mobMenu, _) = resolveGesture(QazShellInteractionMode.MOBILE_COMPACT, QazOrbGestureEvent.SECONDARY_CLICK)

        val singleOk = singleRes == QazOrbGestureResolution.PLAY_GLOSS_SHEEN_ONLY
        val doubleOk = doubleRes == QazOrbGestureResolution.LAUNCH_APPLICATION && doubleVel == 0f
        val dragOk = dragRes == QazOrbGestureResolution.OVERRIDE_INERTIA_AND_DRAG && dragVel == 0f
        val deskOk = deskHover == QazOrbGestureResolution.SHOW_HOVER_HALO &&
            deskMenu == QazOrbGestureResolution.OPEN_CONTEXT_MENU &&
            allowFreeformWindowSpawn(QazShellInteractionMode.DESKTOP_FREEFORM)
        val mobileClean = mobMenu == QazOrbGestureResolution.IGNORED_IN_MOBILE_MODE &&
            !allowFreeformWindowSpawn(QazShellInteractionMode.MOBILE_COMPACT)

        val passed = singleOk && doubleOk && dragOk && deskOk && mobileClean
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazModeBoundaryAuditReport(
            schemaVersion = SCHEMA_VERSION,
            singleTapSheenOnlyVerified = singleOk,
            doubleTapLaunchesVerified = doubleOk,
            dragOverridesInertiaVerified = dragOk,
            desktopHoverAndContextAllowed = deskOk,
            mobileBlocksFreeformLeakage = mobileClean,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazModeBoundaryAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0531–QE.0540) — MOBILE VS DESKTOP MODE BOUNDARY ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (INTERACTION BOUNDARIES VERIFIED)" else "FAIL"}")
        appendLine("Gestures  : singleTapSheen=${report.singleTapSheenOnlyVerified} · doubleTapLaunch=${report.doubleTapLaunchesVerified} · dragKillsInertia=${report.dragOverridesInertiaVerified}")
        appendLine("Modes     : desktopPointerOk=${report.desktopHoverAndContextAllowed} · mobileIsolated=${report.mobileBlocksFreeformLeakage}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-modebound [audit]")
    }
}
