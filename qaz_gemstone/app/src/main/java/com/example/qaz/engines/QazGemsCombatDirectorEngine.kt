package com.example.qaz.engines

import kotlin.math.hypot

enum class QazQeBossPhase(val label: String, val fireIntervalMs: Long) {
    PATROL("Phase 1 · Orbital Patrol", 900L),
    SHIELD_SPIN("Phase 2 · Prism Shield Spin", 650L),
    BARRAGE("Phase 3 · Core Nova Barrage", 420L),
    DEFEATED("Defeated", Long.MAX_VALUE),
}

data class QazQeCombatEntity(
    val id: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val hp: Int,
)

data class QazQeWaveDirective(
    val waveNumber: Int,
    val invaderCount: Int,
    val bossSpawned: Boolean,
    val maxActiveProjectiles: Int,
    val flashIntensityCap: Float,
)

data class QazGemsCombatAuditReport(
    val schemaVersion: String,
    val collisionDetectionVerified: Boolean,
    val bossPhaseProgressionVerified: Boolean,
    val waveDirectorScalingVerified: Boolean,
    val flashAndEntityCapsVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0611–QE.0620 [gems_combat]: Shuttle Combat Physics, Boss Phase Choreography & Wave Director Engine.
 *
 * Pure deterministic collision detection, boss phase state transitions, thermal/entity-bounded wave
 * spawning, and reduced-motion / photosensitive flash-intensity capping for Hidden GEMS.
 */
object QazGemsCombatDirectorEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-gems-combat-v1"
    const val MAX_ENTITY_POOL: Int = 48
    const val MAX_SAFE_FLASH_INTENSITY: Float = 0.65f

    fun circlesCollide(a: QazQeCombatEntity, b: QazQeCombatEntity): Boolean {
        val dist = hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble())
        return dist <= (a.radius + b.radius).toDouble()
    }

    fun resolveBossPhase(currentHp: Int, maxHp: Int): QazQeBossPhase {
        if (currentHp <= 0 || maxHp <= 0) return QazQeBossPhase.DEFEATED
        val ratio = currentHp.toDouble() / maxHp.toDouble()
        return when {
            ratio > 0.65 -> QazQeBossPhase.PATROL
            ratio > 0.30 -> QazQeBossPhase.SHIELD_SPIN
            else -> QazQeBossPhase.BARRAGE
        }
    }

    fun buildWaveDirective(
        waveNumber: Int,
        reducedMotion: Boolean = false,
        thermalSeverity: QazThermalSeverityLevel = QazThermalSeverityLevel.NOMINAL,
    ): QazQeWaveDirective {
        val safeWave = waveNumber.coerceIn(1, 50)
        val rawInvaders = (4 + safeWave * 2).coerceAtMost(24)
        val thermalCap = when (thermalSeverity) {
            QazThermalSeverityLevel.CRITICAL -> 10
            QazThermalSeverityLevel.SEVERE -> 16
            else -> MAX_ENTITY_POOL
        }
        val flashCap = if (reducedMotion) 0.25f else MAX_SAFE_FLASH_INTENSITY
        return QazQeWaveDirective(
            waveNumber = safeWave,
            invaderCount = rawInvaders.coerceAtMost(thermalCap),
            bossSpawned = safeWave % 3 == 0,
            maxActiveProjectiles = thermalCap,
            flashIntensityCap = flashCap,
        )
    }

    fun runCombatDirectorAudit(): QazGemsCombatAuditReport {
        val started = System.nanoTime()

        val laser = QazQeCombatEntity("laser_1", 200f, 200f, 10f, 1)
        val invaderHit = QazQeCombatEntity("inv_1", 215f, 200f, 18f, 3)
        val invaderMiss = QazQeCombatEntity("inv_2", 340f, 200f, 18f, 3)
        val collisionOk = circlesCollide(laser, invaderHit) && !circlesCollide(laser, invaderMiss)

        val p1 = resolveBossPhase(100, 100)
        val p2 = resolveBossPhase(50, 100)
        val p3 = resolveBossPhase(20, 100)
        val p4 = resolveBossPhase(0, 100)
        val bossOk = p1 == QazQeBossPhase.PATROL &&
            p2 == QazQeBossPhase.SHIELD_SPIN &&
            p3 == QazQeBossPhase.BARRAGE &&
            p4 == QazQeBossPhase.DEFEATED

        val w1 = buildWaveDirective(1)
        val w3 = buildWaveDirective(3)
        val wCrit = buildWaveDirective(12, reducedMotion = true, thermalSeverity = QazThermalSeverityLevel.CRITICAL)
        val waveOk = !w1.bossSpawned && w3.bossSpawned && w3.invaderCount > w1.invaderCount
        val capsOk = w1.flashIntensityCap <= MAX_SAFE_FLASH_INTENSITY &&
            wCrit.flashIntensityCap <= 0.25f &&
            wCrit.maxActiveProjectiles <= 10

        val passed = collisionOk && bossOk && waveOk && capsOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazGemsCombatAuditReport(
            schemaVersion = SCHEMA_VERSION,
            collisionDetectionVerified = collisionOk,
            bossPhaseProgressionVerified = bossOk,
            waveDirectorScalingVerified = waveOk,
            flashAndEntityCapsVerified = capsOk,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazGemsCombatAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 7 (QE.0611–QE.0620) — GEMS COMBAT & BOSS DIRECTOR ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (COMBAT PHYSICS & BOSS PHASES VERIFIED)" else "FAIL"}")
        appendLine("Checks    : collision=${report.collisionDetectionVerified} · bossPhases=${report.bossPhaseProgressionVerified} · waveDirector=${report.waveDirectorScalingVerified} · caps=${report.flashAndEntityCapsVerified}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-gemscombat [audit|wave <1..50>]")
    }
}
