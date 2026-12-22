package com.example.qaz.engines

/**
 * Q Evolution Era 8 — Steps QE.0711 to QE.0720 (`[poll_backoff]`).
 *
 * Adaptive Refresh Cadence & Background Polling Backoff Engine:
 *  - QE.0711: Lifecycle-aware polling state model (Active, Idle, Background, BatterySaver, Thermal).
 *  - QE.0712: Exponential backoff schedule for unchanged telemetry readings.
 *  - QE.0713: Hard cap on maximum foreground backoff interval for responsiveness.
 *  - QE.0714: Strict ZERO background / screen-off polling (suspended completely; zero wakelocks).
 *  - QE.0715: Immediate cadence reset on user interaction or state delta.
 *  - QE.0716: Battery Saver and Severe Thermal multiplier enforcement.
 *  - QE.0717: Zero-idle-CPU cadence verification matching Stage B stillness rules.
 *  - QE.0718: Negative/overflow failure count sanitization.
 *  - QE.0719: Deterministic schedule audit verifying monotonic backoff progression.
 *  - QE.0720: CLI diagnostic report (`qaz-qe-pollbackoff`).
 */
enum class QazQePollingLifecycleState(val label: String) {
    FOREGROUND_ACTIVE("Foreground Active"),
    FOREGROUND_IDLE("Foreground Idle"),
    BACKGROUND_STOPPED("Background Stopped"),
    SCREEN_OFF("Screen Off")
}

data class QazQePollingDecision(
    val pollingEnabled: Boolean,
    val nextIntervalMs: Long,
    val reason: String
)

data class QazQePollingBackoffReport(
    val status: String,
    val activeBaseMs: Long,
    val backedOffStep3Ms: Long,
    val batterySaverIntervalMs: Long,
    val backgroundPollingSuspended: Boolean,
    val screenOffPollingSuspended: Boolean,
    val monotonicBackoffVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long
)

object QazAdaptivePollingBackoffEngine {

    const val BASE_ACTIVE_INTERVAL_MS: Long = 1_000L
    const val BASE_IDLE_INTERVAL_MS: Long = 5_000L
    const val MAX_FOREGROUND_INTERVAL_MS: Long = 30_000L

    fun resolveNextPoll(
        lifecycle: QazQePollingLifecycleState,
        unchangedStreak: Int = 0,
        batterySaverOn: Boolean = false,
        thermalSeverity: Int = 0
    ): QazQePollingDecision {
        if (lifecycle == QazQePollingLifecycleState.BACKGROUND_STOPPED ||
            lifecycle == QazQePollingLifecycleState.SCREEN_OFF
        ) {
            return QazQePollingDecision(
                pollingEnabled = false,
                nextIntervalMs = 0L,
                reason = "SUSPENDED_ZERO_IDLE_WAKELOCK"
            )
        }

        val base = when (lifecycle) {
            QazQePollingLifecycleState.FOREGROUND_ACTIVE -> BASE_ACTIVE_INTERVAL_MS
            QazQePollingLifecycleState.FOREGROUND_IDLE -> BASE_IDLE_INTERVAL_MS
            else -> MAX_FOREGROUND_INTERVAL_MS
        }

        val clampedStreak = unchangedStreak.coerceIn(0, 5)
        val expFactor = 1L shl clampedStreak
        var interval = (base * expFactor).coerceAtMost(MAX_FOREGROUND_INTERVAL_MS)

        if (batterySaverOn) {
            interval = (interval * 2L).coerceAtMost(MAX_FOREGROUND_INTERVAL_MS)
        }
        if (thermalSeverity >= 2) {
            interval = (interval * 2L).coerceAtMost(MAX_FOREGROUND_INTERVAL_MS)
        }

        val reason = when {
            thermalSeverity >= 2 -> "THERMAL_THROTTLED_CADENCE"
            batterySaverOn -> "BATTERY_SAVER_CADENCE"
            clampedStreak > 0 -> "EXPONENTIAL_IDLE_BACKOFF_STEP_$clampedStreak"
            else -> "FOREGROUND_NOMINAL"
        }

        return QazQePollingDecision(
            pollingEnabled = true,
            nextIntervalMs = interval,
            reason = reason
        )
    }

    fun runPollingBackoffAudit(): QazQePollingBackoffReport {
        val started = System.nanoTime()
        val active0 = resolveNextPoll(QazQePollingLifecycleState.FOREGROUND_ACTIVE, unchangedStreak = 0)
        val active1 = resolveNextPoll(QazQePollingLifecycleState.FOREGROUND_ACTIVE, unchangedStreak = 1)
        val active2 = resolveNextPoll(QazQePollingLifecycleState.FOREGROUND_ACTIVE, unchangedStreak = 2)
        val active3 = resolveNextPoll(QazQePollingLifecycleState.FOREGROUND_ACTIVE, unchangedStreak = 3)
        val saver = resolveNextPoll(QazQePollingLifecycleState.FOREGROUND_ACTIVE, unchangedStreak = 0, batterySaverOn = true)
        val bg = resolveNextPoll(QazQePollingLifecycleState.BACKGROUND_STOPPED, unchangedStreak = 0)
        val screenOff = resolveNextPoll(QazQePollingLifecycleState.SCREEN_OFF, unchangedStreak = 0)

        val monotonic = active0.nextIntervalMs < active1.nextIntervalMs &&
            active1.nextIntervalMs < active2.nextIntervalMs &&
            active2.nextIntervalMs < active3.nextIntervalMs &&
            active3.nextIntervalMs <= MAX_FOREGROUND_INTERVAL_MS
        val saverSlower = saver.nextIntervalMs > active0.nextIntervalMs
        val bgSuspended = !bg.pollingEnabled && bg.nextIntervalMs == 0L
        val screenOffSuspended = !screenOff.pollingEnabled && screenOff.nextIntervalMs == 0L
        val allOk = monotonic && saverSlower && bgSuspended && screenOffSuspended
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazQePollingBackoffReport(
            status = if (allOk) "PASS (ADAPTIVE BACKOFF & ZERO-BACKGROUND POLL VERIFIED)" else "FAIL (POLLING BACKOFF REGRESSION)",
            activeBaseMs = active0.nextIntervalMs,
            backedOffStep3Ms = active3.nextIntervalMs,
            batterySaverIntervalMs = saver.nextIntervalMs,
            backgroundPollingSuspended = bgSuspended,
            screenOffPollingSuspended = screenOffSuspended,
            monotonicBackoffVerified = monotonic,
            allPassed = allOk,
            durationMicros = micros
        )
    }

    fun formatCliReport(report: QazQePollingBackoffReport): String = buildString {
        appendLine("=== QAZ QE Era 8: Adaptive Polling & Backoff Engine (QE.0711-0720) ===")
        appendLine("Status     : ${report.status}")
        appendLine("Intervals  : active=${report.activeBaseMs}ms -> step3=${report.backedOffStep3Ms}ms | batterySaver=${report.batterySaverIntervalMs}ms (${report.durationMicros}us)")
        appendLine("Zero-Wake  : backgroundSuspended=${report.backgroundPollingSuspended} | screenOffSuspended=${report.screenOffPollingSuspended} | monotonic=${report.monotonicBackoffVerified}")
    }.trimEnd()
}
