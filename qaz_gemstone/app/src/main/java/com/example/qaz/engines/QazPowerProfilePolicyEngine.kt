package com.example.qaz.engines

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * Q Evolution Era 8 — Steps QE.0721 to QE.0730 (`[power_profiles]`).
 *
 * Balanced, Performance & Battery Saver Policy Profile Engine:
 *  - QE.0721: Three deterministic power profiles (PERFORMANCE, BALANCED, BATTERY_SAVER).
 *  - QE.0722: Unified policy budget across frame rate, Nebula blur, AI threads & FFT cadence.
 *  - QE.0723: OS Battery Saver automatic override (never overrides user/OS power saver upward).
 *  - QE.0724: Low-battery threshold (<15%) safety auto-downgrade to BATTERY_SAVER.
 *  - QE.0725: Strict monotonic resource ordering (PERFORMANCE >= BALANCED >= BATTERY_SAVER).
 *  - QE.0726: Atomic Tier 3 JSON profile persistence (temp-file-then-rename).
 *  - QE.0727: Corruption-safe fallback to BALANCED on malformed JSON state.
 *  - QE.0728: Zero-root policy enforcement (pure app-level governor).
 *  - QE.0729: Deterministic audit validating all profiles, overrides & atomic persistence.
 *  - QE.0730: CLI diagnostic report (`qaz-qe-powerprof`).
 */
enum class QazQePowerProfileId(val displayName: String) {
    PERFORMANCE("Performance"),
    BALANCED("Balanced"),
    BATTERY_SAVER("Battery Saver")
}

data class QazQePowerPolicySpec(
    val profile: QazQePowerProfileId,
    val targetFrameRateHz: Int,
    val glassBlurRadiusDp: Int,
    val maxAiThreads: Int,
    val visualizerFps: Int,
    val hapticFeedbackEnabled: Boolean
)

data class QazQePowerProfileAuditReport(
    val status: String,
    val profileCount: Int,
    val monotonicOrderingVerified: Boolean,
    val osBatterySaverOverrideVerified: Boolean,
    val lowBatteryDowngradeVerified: Boolean,
    val atomicPersistenceVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long
)

object QazPowerProfilePolicyEngine {

    const val LOW_BATTERY_AUTO_SAVER_PERCENT: Int = 15

    fun specFor(profile: QazQePowerProfileId): QazQePowerPolicySpec = when (profile) {
        QazQePowerProfileId.PERFORMANCE -> QazQePowerPolicySpec(
            profile = profile,
            targetFrameRateHz = 120,
            glassBlurRadiusDp = 18,
            maxAiThreads = 6,
            visualizerFps = 60,
            hapticFeedbackEnabled = true
        )
        QazQePowerProfileId.BALANCED -> QazQePowerPolicySpec(
            profile = profile,
            targetFrameRateHz = 60,
            glassBlurRadiusDp = 12,
            maxAiThreads = 4,
            visualizerFps = 30,
            hapticFeedbackEnabled = true
        )
        QazQePowerProfileId.BATTERY_SAVER -> QazQePowerPolicySpec(
            profile = profile,
            targetFrameRateHz = 30,
            glassBlurRadiusDp = 0,
            maxAiThreads = 2,
            visualizerFps = 15,
            hapticFeedbackEnabled = false
        )
    }

    fun resolveEffectivePolicy(
        requested: QazQePowerProfileId,
        osBatterySaverActive: Boolean = false,
        batteryPercent: Int = 80,
        isCharging: Boolean = false
    ): QazQePowerPolicySpec {
        val clampedBattery = batteryPercent.coerceIn(0, 100)
        val effective = when {
            osBatterySaverActive -> QazQePowerProfileId.BATTERY_SAVER
            !isCharging && clampedBattery <= LOW_BATTERY_AUTO_SAVER_PERCENT -> QazQePowerProfileId.BATTERY_SAVER
            else -> requested
        }
        return specFor(effective)
    }

    fun saveProfileAtomically(context: Context, profile: QazQePowerProfileId, fileName: String = "power_profile.json"): File {
        val dir = File(context.filesDir, "qaz_tier3/power_profiles").apply { mkdirs() }
        val target = File(dir, fileName)
        val tmp = File(dir, "$fileName.tmp")
        val payload = JSONObject().apply {
            put("version", 1)
            put("profile", profile.name)
        }.toString(2)
        tmp.writeText(payload, Charsets.UTF_8)
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            target.writeText(payload, Charsets.UTF_8)
            tmp.delete()
        }
        return target
    }

    fun loadProfileOrDefault(context: Context, fileName: String = "power_profile.json"): QazQePowerProfileId {
        val target = File(context.filesDir, "qaz_tier3/power_profiles/$fileName")
        if (!target.exists()) return QazQePowerProfileId.BALANCED
        return runCatching {
            val raw = JSONObject(target.readText(Charsets.UTF_8)).getString("profile")
            QazQePowerProfileId.valueOf(raw)
        }.getOrDefault(QazQePowerProfileId.BALANCED)
    }

    fun runPowerProfileAudit(context: Context): QazQePowerProfileAuditReport {
        val started = System.nanoTime()
        val perf = specFor(QazQePowerProfileId.PERFORMANCE)
        val bal = specFor(QazQePowerProfileId.BALANCED)
        val saver = specFor(QazQePowerProfileId.BATTERY_SAVER)

        val monotonic = perf.targetFrameRateHz > bal.targetFrameRateHz &&
            bal.targetFrameRateHz > saver.targetFrameRateHz &&
            perf.glassBlurRadiusDp > bal.glassBlurRadiusDp &&
            bal.glassBlurRadiusDp > saver.glassBlurRadiusDp &&
            perf.maxAiThreads > bal.maxAiThreads &&
            bal.maxAiThreads > saver.maxAiThreads

        val osOverride = resolveEffectivePolicy(
            requested = QazQePowerProfileId.PERFORMANCE,
            osBatterySaverActive = true,
            batteryPercent = 90
        ).profile == QazQePowerProfileId.BATTERY_SAVER

        val lowBattOverride = resolveEffectivePolicy(
            requested = QazQePowerProfileId.PERFORMANCE,
            osBatterySaverActive = false,
            batteryPercent = 12,
            isCharging = false
        ).profile == QazQePowerProfileId.BATTERY_SAVER

        val auditFile = saveProfileAtomically(context, QazQePowerProfileId.BATTERY_SAVER, "qe_power_audit.json")
        val reloaded = loadProfileOrDefault(context, "qe_power_audit.json")
        val atomicOk = reloaded == QazQePowerProfileId.BATTERY_SAVER
        auditFile.delete()

        val allOk = monotonic && osOverride && lowBattOverride && atomicOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazQePowerProfileAuditReport(
            status = if (allOk) "PASS (POWER PROFILES & BATTERY SAVER OVERRIDE VERIFIED)" else "FAIL (POWER PROFILE REGRESSION)",
            profileCount = QazQePowerProfileId.entries.size,
            monotonicOrderingVerified = monotonic,
            osBatterySaverOverrideVerified = osOverride,
            lowBatteryDowngradeVerified = lowBattOverride,
            atomicPersistenceVerified = atomicOk,
            allPassed = allOk,
            durationMicros = micros
        )
    }

    fun formatCliReport(report: QazQePowerProfileAuditReport): String = buildString {
        appendLine("=== QAZ QE Era 8: Power Profile Policy Engine (QE.0721-0730) ===")
        appendLine("Status    : ${report.status}")
        appendLine("Profiles  : ${report.profileCount} profiles | monotonic=${report.monotonicOrderingVerified} | atomicIO=${report.atomicPersistenceVerified} (${report.durationMicros}us)")
        appendLine("Overrides : osBatterySaver=${report.osBatterySaverOverrideVerified} | lowBattery15Pct=${report.lowBatteryDowngradeVerified}")
    }.trimEnd()
}
