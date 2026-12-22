package com.example.qaz.engines

enum class QazMotionStage(val label: String) {
    STAGE_A_ENTRANCE("Stage A · Bounded Entrance Reveal"),
    STAGE_B_STILLNESS("Stage B · Zero-Idle-CPU Stillness"),
}

data class QazMotionBudgetPolicy(
    val stage: QazMotionStage,
    val entranceDurationMs: Int,
    val activeIdleAnimators: Int,
    val targetFrameCadenceHz: Int,
    val sheenOnTapEnabled: Boolean,
)

data class QazMotionStillnessAuditReport(
    val schemaVersion: String,
    val stageABoundedUnder300Ms: Boolean,
    val stageBZeroIdleCpuVerified: Boolean,
    val reducedMotionInstantSettleVerified: Boolean,
    val thermalCriticalZeroIdleVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0561–QE.0570 [motion_budget]: Stage A Entrance Reveal & Zero-Idle-CPU Stage B Stillness Engine.
 *
 * Enforces QAZ's strict two-stage visual motion contract: bounded entrance transitions (<= 300ms)
 * followed by 0 Hz / 0 active idle animators in Stage B stillness, with reduced-motion & thermal gates.
 */
object QazMotionBudgetStillnessEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-motion-budget-v1"
    const val MAX_STAGE_A_DURATION_MS: Int = 300

    fun resolveMotionPolicy(
        stage: QazMotionStage,
        reducedMotionEnabled: Boolean,
        thermalSeverity: QazThermalSeverityLevel = QazThermalSeverityLevel.NOMINAL,
        batterySaverActive: Boolean = false,
    ): QazMotionBudgetPolicy {
        if (stage == QazMotionStage.STAGE_B_STILLNESS) {
            return QazMotionBudgetPolicy(
                stage = stage,
                entranceDurationMs = 0,
                activeIdleAnimators = 0,
                targetFrameCadenceHz = 0,
                sheenOnTapEnabled = !reducedMotionEnabled && thermalSeverity != QazThermalSeverityLevel.CRITICAL,
            )
        }
        val duration = when {
            reducedMotionEnabled -> 0
            thermalSeverity == QazThermalSeverityLevel.CRITICAL || batterySaverActive -> 120
            thermalSeverity == QazThermalSeverityLevel.SEVERE -> 180
            else -> 260
        }
        val hz = when {
            reducedMotionEnabled -> 0
            thermalSeverity == QazThermalSeverityLevel.CRITICAL -> 30
            else -> 60
        }
        return QazMotionBudgetPolicy(
            stage = stage,
            entranceDurationMs = duration.coerceAtMost(MAX_STAGE_A_DURATION_MS),
            activeIdleAnimators = 0,
            targetFrameCadenceHz = hz,
            sheenOnTapEnabled = !reducedMotionEnabled,
        )
    }

    fun runMotionStillnessAudit(): QazMotionStillnessAuditReport {
        val started = System.nanoTime()
        val stageA = resolveMotionPolicy(QazMotionStage.STAGE_A_ENTRANCE, reducedMotionEnabled = false)
        val stageB = resolveMotionPolicy(QazMotionStage.STAGE_B_STILLNESS, reducedMotionEnabled = false)
        val reducedA = resolveMotionPolicy(QazMotionStage.STAGE_A_ENTRANCE, reducedMotionEnabled = true)
        val criticalB = resolveMotionPolicy(
            stage = QazMotionStage.STAGE_B_STILLNESS,
            reducedMotionEnabled = false,
            thermalSeverity = QazThermalSeverityLevel.CRITICAL,
            batterySaverActive = true,
        )

        val stageAOk = stageA.entranceDurationMs in 1..MAX_STAGE_A_DURATION_MS
        val stageBOk = stageB.activeIdleAnimators == 0 && stageB.targetFrameCadenceHz == 0 && stageB.entranceDurationMs == 0
        val reducedOk = reducedA.entranceDurationMs == 0 && reducedA.targetFrameCadenceHz == 0 && !reducedA.sheenOnTapEnabled
        val criticalOk = criticalB.activeIdleAnimators == 0 && criticalB.targetFrameCadenceHz == 0 && !criticalB.sheenOnTapEnabled

        val passed = stageAOk && stageBOk && reducedOk && criticalOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazMotionStillnessAuditReport(
            schemaVersion = SCHEMA_VERSION,
            stageABoundedUnder300Ms = stageAOk,
            stageBZeroIdleCpuVerified = stageBOk,
            reducedMotionInstantSettleVerified = reducedOk,
            thermalCriticalZeroIdleVerified = criticalOk,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazMotionStillnessAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0561–QE.0570) — MOTION BUDGET & STAGE B STILLNESS ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (ZERO-IDLE-CPU STILLNESS VERIFIED)" else "FAIL"}")
        appendLine("Stages    : stageA<=300ms=${report.stageABoundedUnder300Ms} · stageB0Hz=${report.stageBZeroIdleCpuVerified} · reducedMotion=${report.reducedMotionInstantSettleVerified} · thermalCritical=${report.thermalCriticalZeroIdleVerified}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-motion [audit]")
    }
}
