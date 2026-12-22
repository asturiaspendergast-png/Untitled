package com.example.qaz.modular

import com.example.qaz.companion.GemAlienType
import com.example.qaz.companion.QazMoodState
import org.json.JSONArray
import org.json.JSONObject

/**
 * Q-Phase Q15 & Q16:
 * - Q15: System Utilities, Device Telemetry, Power & Accessibility (`Q15.001`–`Q15.015`)
 * - Q16: QAZ Companion, Hidden GEMS Arcade & Creative Applications (`Q16.001`–`Q16.015`)
 */

// ============================================================================
// Q15 — System Utilities, Device Telemetry, Power & Accessibility (Q15.001–Q15.015)
// ============================================================================

enum class QazTelemetryAuthenticityTag(val badge: String) {
    REAL_OS_API("REAL (AUTHORITATIVE OS API)"),
    ESTIMATED_DELTA("ESTIMATED (PROCESS DELTA)"),
    UNAVAILABLE_WITHOUT_ROOT("UNAVAILABLE WITHOUT ROOT (NEVER FABRICATED)"),
    UNSUPPORTED_ON_SURFACE("UNSUPPORTED ON THIS TARGET SURFACE"),
}

data class QazTelemetryMetricSpec(
    val metricId: String,
    val displayTitle: String,
    val androidApiSource: String,
    val authenticityTag: QazTelemetryAuthenticityTag,
    val fallbackLabelWhenUnavailable: String,
)

enum class QazPowerProfileMode(
    val id: String,
    val displayTitle: String,
    val visibleTelemetryRefreshMs: Long,
    val maxInferenceThreads: Int,
    val allowOptionalSparkAnimations: Boolean,
    val tradeoffSummary: String,
) {
    BALANCED(
        id = "balanced",
        displayTitle = "Balanced",
        visibleTelemetryRefreshMs = 3_000L,
        maxInferenceThreads = 4,
        allowOptionalSparkAnimations = true,
        tradeoffSummary = "3s telemetry refresh while visible; 4 CPU inference threads; standard Stage A/B UI feedback.",
    ),
    PERFORMANCE(
        id = "performance",
        displayTitle = "Performance",
        visibleTelemetryRefreshMs = 1_500L,
        maxInferenceThreads = 6,
        allowOptionalSparkAnimations = true,
        tradeoffSummary = "1.5s telemetry refresh while visible; up to 6 CPU inference threads when thermal state is nominal.",
    ),
    BATTERY_SAVER(
        id = "battery_saver",
        displayTitle = "Battery Saver",
        visibleTelemetryRefreshMs = 8_000L,
        maxInferenceThreads = 2,
        allowOptionalSparkAnimations = false,
        tradeoffSummary = "8s telemetry refresh while visible; 2 CPU threads; disables edge-hit sparkles and optional flashes.",
    ),
}

data class QazAccessibilityAndChannelPreferences(
    val reducedMotionEnabled: Boolean = false,
    val highContrastEnabled: Boolean = false,
    val systemAlertSoundsEnabled: Boolean = true,
    val gameAndCompanionSoundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val minimumTouchTargetDp: Int = 48,
) {
    init {
        require(minimumTouchTargetDp >= 48) {
            "Q15.008 Accessibility Requirement: minimumTouchTargetDp must be >= 48dp (got $minimumTouchTargetDp)."
        }
    }
}

object QazTelemetryPowerAndAccessibilityCoordinator {

    /**
     * Q15.001, Q15.002: Authoritative telemetry inventory tagging each metric as real, estimated,
     * or unavailable without root—never fabricating CPU die temperature or unprivileged metrics.
     */
    fun telemetryMetricInventory(): List<QazTelemetryMetricSpec> = listOf(
        QazTelemetryMetricSpec(
            metricId = "ram_avail_total",
            displayTitle = "Available & Total RAM",
            androidApiSource = "ActivityManager.getMemoryInfo(ActivityManager.MemoryInfo)",
            authenticityTag = QazTelemetryAuthenticityTag.REAL_OS_API,
            fallbackLabelWhenUnavailable = "N/A",
        ),
        QazTelemetryMetricSpec(
            metricId = "storage_files_statfs",
            displayTitle = "App Sandbox Free & Total Storage",
            androidApiSource = "StatFs(context.filesDir.absolutePath)",
            authenticityTag = QazTelemetryAuthenticityTag.REAL_OS_API,
            fallbackLabelWhenUnavailable = "N/A",
        ),
        QazTelemetryMetricSpec(
            metricId = "battery_level_and_temp",
            displayTitle = "Battery Charge % & Battery Sensor Temp",
            androidApiSource = "BatteryManager + Intent.ACTION_BATTERY_CHANGED (EXTRA_LEVEL, EXTRA_TEMPERATURE)",
            authenticityTag = QazTelemetryAuthenticityTag.REAL_OS_API,
            fallbackLabelWhenUnavailable = "Unavailable",
        ),
        QazTelemetryMetricSpec(
            metricId = "process_cpu_delta",
            displayTitle = "QAZ App Process CPU Utilization %",
            androidApiSource = "android.os.Process.getElapsedCpuTime() / SystemClock.elapsedRealtime() delta",
            authenticityTag = QazTelemetryAuthenticityTag.ESTIMATED_DELTA,
            fallbackLabelWhenUnavailable = "Sampling...",
        ),
        QazTelemetryMetricSpec(
            metricId = "soc_cpu_die_temperature",
            displayTitle = "Raw SoC / CPU Die Temperature",
            androidApiSource = "Restricted /sys/class/thermal on Android 10+ without root; use PowerManager.currentThermalStatus",
            authenticityTag = QazTelemetryAuthenticityTag.UNAVAILABLE_WITHOUT_ROOT,
            fallbackLabelWhenUnavailable = "Unavailable without root (Using OS Thermal Status)",
        ),
    )

    /**
     * Q15.003, Q15.004, Q15.010: Computes adaptive telemetry refresh interval.
     * When the screen/HUD is not visible (`isScreenVisible == false`), background polling stops completely (`0L`).
     */
    fun computeAdaptiveTelemetryIntervalMs(
        isScreenVisible: Boolean,
        powerProfile: QazPowerProfileMode,
        osBatterySaverActive: Boolean = false,
    ): Long {
        if (!isScreenVisible) {
            return 0L // Zero background polling when screen is not visible (Q15.003, Q15.010)
        }
        val effectiveProfile = if (osBatterySaverActive) QazPowerProfileMode.BATTERY_SAVER else powerProfile
        return effectiveProfile.visibleTelemetryRefreshMs
    }

    /**
     * Q15.011: Independently evaluates whether a sound event should play based on channel separation.
     * A user can disable game/companion sounds while keeping important system alerts active.
     */
    fun shouldPlaySoundOnChannel(
        isSystemAlert: Boolean,
        prefs: QazAccessibilityAndChannelPreferences,
    ): Boolean = if (isSystemAlert) {
        prefs.systemAlertSoundsEnabled
    } else {
        prefs.gameAndCompanionSoundsEnabled
    }
}

// ============================================================================
// Q16 — QAZ Companion, Hidden GEMS Arcade & Creative Applications (Q16.001–Q16.015)
// ============================================================================

enum class QazTransformableIconVariant(
    val id: String,
    val displayTitle: String,
    val fallbackReadableGlyph: String,
) {
    MASCOT_ORB("mascot_orb", "QAZ Mascot Orb", "QAZ"),
    SHUTTLE("shuttle", "QAZ Nebula Shuttle", "SHTL"),
    SHIELD("shield", "QAZ Aegis Shield", "SHLD"),
    POWERED_UP("powered_up", "QAZ Overdrive Pulsar", "PWR+"),
    DAMAGED_MOOD("damaged_mood", "QAZ Rescue Alert", "ALRT"),
}

enum class QazGameEventKind {
    PLAYER_HIT,
    SHIELD_GAINED,
    BOOSTER_GAINED,
    BOOSTER_LOST,
    PLANET_RECOVERED,
    BOSS_VICTORY,
}

data class QazAlienBossSpec(
    val bossId: String,
    val displayTitle: String,
    val alienFamily: GemAlienType,
    val maxHp: Int,
    val phaseCount: Int,
    val telegraphDescription: String,
    val nonGraphicDefeatAnimation: String,
)

data class QazGemLedgerAchievement(
    val achievementId: String,
    val title: String,
    val description: String,
    val cosmeticUnlockId: String,
    val unlocked: Boolean = false,
    val interferesWithAppFunctionality: Boolean = false,
)

object QazHiddenGemsOcarinaAndGemLedgerCoordinator {

    const val SHUTTLE_MODE_REQUIRED_TAPS: Int = 4

    /**
     * Q16.002: Validates explicit 4-tap Shuttle Mode activation with user disable/cancel controls
     * and an accessible single-action button alternative.
     */
    fun canActivateShuttleMode(
        gestureEnabledByUser: Boolean,
        consecutiveOrbTapCount: Int,
        accessibleAlternativeButtonClicked: Boolean,
        cancelledByUser: Boolean,
    ): Boolean {
        if (cancelledByUser) return false
        if (accessibleAlternativeButtonClicked) return true
        return gestureEnabledByUser && consecutiveOrbTapCount >= SHUTTLE_MODE_REQUIRED_TAPS
    }

    /**
     * Q16.007: Four distinct alien bosses including the large Crown Jellyfish Sovereign boss
     * with deterministic phases, telegraphs, and cartoon non-graphic defeat animations.
     */
    fun alienBossCatalog(): List<QazAlienBossSpec> = listOf(
        QazAlienBossSpec(
            bossId = "boss_1_bubble_leviathan",
            displayTitle = "Bubble Reef Leviathan",
            alienFamily = GemAlienType.BUBBLE_FRY_SWARM,
            maxHp = 8,
            phaseCount = 2,
            telegraphDescription = "Double cyan ring expansion 800ms before bubble wave.",
            nonGraphicDefeatAnimation = "Dissolves into harmless rainbow soap sparkles.",
        ),
        QazAlienBossSpec(
            bossId = "boss_2_neon_ray_vanguard",
            displayTitle = "Prism Ray Vanguard",
            alienFamily = GemAlienType.PRISM_RAY,
            maxHp = 10,
            phaseCount = 2,
            telegraphDescription = "Amber lantern blink 650ms before dash.",
            nonGraphicDefeatAnimation = "Folds into origami starlight and warps away.",
        ),
        QazAlienBossSpec(
            bossId = "boss_3_prism_nautilus",
            displayTitle = "Lantern Drifter Warden",
            alienFamily = GemAlienType.LANTERN_DRIFTER,
            maxHp = 10,
            phaseCount = 3,
            telegraphDescription = "Spiral shell refraction pulse before shield rotation.",
            nonGraphicDefeatAnimation = "Pops into floating musical notes and gemstone confetti.",
        ),
        QazAlienBossSpec(
            bossId = "boss_4_crown_jellyfish_sovereign",
            displayTitle = "Crown Jellyfish Sovereign (Final Boss)",
            alienFamily = GemAlienType.CROWN_JELLYFISH_BOSS,
            maxHp = 12,
            phaseCount = 3,
            telegraphDescription = "Three-ring violet dome telegraph before color-field capture beam.",
            nonGraphicDefeatAnimation = "Releases captured decorative app-planets and ascends as a peaceful nebula aurora.",
        ),
    )

    /**
     * Q16.009: In-game HP and SP text bars are displayed ONLY while the game is active;
     * normal desktop icon mode stays completely free of game HUD overlays.
     */
    fun shouldRenderInGameHpSpHud(isDesktopInNormalMode: Boolean, isHiddenGemsGameplayActive: Boolean): Boolean =
        !isDesktopInNormalMode && isHiddenGemsGameplayActive

    /**
     * Q16.010, Q14.014: Deterministic mapping from actual game events to expressive QAZ mood states.
     */
    fun mapGameEventToMood(event: QazGameEventKind): QazMoodState = when (event) {
        QazGameEventKind.PLAYER_HIT -> QazMoodState.SURPRISED
        QazGameEventKind.SHIELD_GAINED -> QazMoodState.SHIELDED
        QazGameEventKind.BOOSTER_GAINED -> QazMoodState.EXCITED
        QazGameEventKind.BOOSTER_LOST -> QazMoodState.FRUSTRATED
        QazGameEventKind.PLANET_RECOVERED -> QazMoodState.HAPPY
        QazGameEventKind.BOSS_VICTORY -> QazMoodState.CELEBRATING
    }

    /**
     * Q16.015: Local-only GEM Ledger achievements and cosmetic unlocks with reset/export
     * and zero pay-to-win mechanics or external account requirements.
     */
    class LocalGemLedgerVault {
        private val entries = linkedMapOf(
            "gem_first_ocarina_melody" to QazGemLedgerAchievement(
                achievementId = "gem_first_ocarina_melody",
                title = "Resonant Vessel",
                description = "Play 5 touch notes on the QAZ Bubble Ocarina.",
                cosmeticUnlockId = "cosmetic_crystal_ocarina_sheen",
            ),
            "gem_first_planet_rescue" to QazGemLedgerAchievement(
                achievementId = "gem_first_planet_rescue",
                title = "Nebula Rescuer",
                description = "Recover a captured decorative App Planet in Hidden GEMS.",
                cosmeticUnlockId = "cosmetic_shuttle_aurora_trail",
            ),
            "gem_jellyfish_sovereign_clear" to QazGemLedgerAchievement(
                achievementId = "gem_jellyfish_sovereign_clear",
                title = "Crown Jellyfish Harmonizer",
                description = "Complete a sector against the Crown Jellyfish Sovereign.",
                cosmeticUnlockId = "cosmetic_nebula_crown_medallion",
            ),
        )

        fun unlock(achievementId: String): Boolean {
            val current = entries[achievementId] ?: return false
            entries[achievementId] = current.copy(unlocked = true)
            return true
        }

        fun resetAll() {
            for ((k, v) in entries) {
                entries[k] = v.copy(unlocked = false)
            }
        }

        fun snapshot(): List<QazGemLedgerAchievement> = entries.values.toList()

        fun exportJson(): String {
            val arr = JSONArray()
            entries.values.forEach { a ->
                arr.put(
                    JSONObject()
                        .put("achievementId", a.achievementId)
                        .put("title", a.title)
                        .put("cosmeticUnlockId", a.cosmeticUnlockId)
                        .put("unlocked", a.unlocked)
                        .put("interferesWithAppFunctionality", false)
                )
            }
            return JSONObject()
                .put("schema", "qaz.gem.ledger.v1")
                .put("localOnly", true)
                .put("requiresExternalAccount", false)
                .put("payToWinMechanics", false)
                .put("achievements", arr)
                .toString(2)
        }
    }
}
