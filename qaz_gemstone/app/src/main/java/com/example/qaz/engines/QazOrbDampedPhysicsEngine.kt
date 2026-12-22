package com.example.qaz.engines

import kotlin.math.abs
import kotlin.math.hypot

data class QazQeOrbPhysicsBody(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float = 36f,
    val bounceCount: Int = 0,
    val twinLaserReady: Boolean = false,
    val isSleeping: Boolean = false,
)

data class QazOrbPhysicsAuditReport(
    val schemaVersion: String,
    val wallBounceAnd4BounceTriggerVerified: Boolean,
    val instantDragCaptureZerosVelocity: Boolean,
    val dampedSleepStillnessVerified: Boolean,
    val boundsContainmentVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0631–QE.0640 [orb_physics]: Companion Orb Damped Drag/Bounce Physics & Instant Capture Engine.
 *
 * Simulates deterministic wall rebounds (including the 4-bounce twin-laser trigger), immediate
 * inertia capture on pointer grab, and velocity sleep damping for Stage B 0Hz stillness.
 */
object QazOrbDampedPhysicsEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-orb-physics-v1"
    const val SLEEP_SPEED_THRESHOLD: Float = 8f
    const val LASER_TRIGGER_BOUNCES: Int = 4

    fun stepBody(
        body: QazQeOrbPhysicsBody,
        dtSeconds: Float,
        arenaWidth: Float,
        arenaHeight: Float,
        dampingPerStep: Float = 0.96f,
        restitution: Float = 0.85f,
    ): QazQeOrbPhysicsBody {
        val dt = dtSeconds.coerceIn(0.001f, 0.05f)
        var nx = body.x + body.vx * dt
        var ny = body.y + body.vy * dt
        var nvx = body.vx * dampingPerStep
        var nvy = body.vy * dampingPerStep
        var bounces = body.bounceCount
        val r = body.radius

        if (nx - r < 0f) {
            nx = r
            nvx = abs(nvx) * restitution
            bounces += 1
        } else if (nx + r > arenaWidth) {
            nx = (arenaWidth - r).coerceAtLeast(r)
            nvx = -abs(nvx) * restitution
            bounces += 1
        }
        if (ny - r < 0f) {
            ny = r
            nvy = abs(nvy) * restitution
            bounces += 1
        } else if (ny + r > arenaHeight) {
            ny = (arenaHeight - r).coerceAtLeast(r)
            nvy = -abs(nvy) * restitution
            bounces += 1
        }

        val speed = hypot(nvx.toDouble(), nvy.toDouble()).toFloat()
        val sleeping = speed < SLEEP_SPEED_THRESHOLD
        if (sleeping) {
            nvx = 0f
            nvy = 0f
        }
        return body.copy(
            x = nx,
            y = ny,
            vx = nvx,
            vy = nvy,
            bounceCount = bounces,
            twinLaserReady = bounces >= LASER_TRIGGER_BOUNCES,
            isSleeping = sleeping,
        )
    }

    fun captureByPointer(body: QazQeOrbPhysicsBody, pointerX: Float, pointerY: Float, arenaWidth: Float, arenaHeight: Float): QazQeOrbPhysicsBody {
        val r = body.radius
        return body.copy(
            x = pointerX.coerceIn(r, (arenaWidth - r).coerceAtLeast(r)),
            y = pointerY.coerceIn(r, (arenaHeight - r).coerceAtLeast(r)),
            vx = 0f,
            vy = 0f,
            isSleeping = true,
        )
    }

    fun runOrbPhysicsAudit(): QazOrbPhysicsAuditReport {
        val started = System.nanoTime()
        val width = 400f
        val height = 400f

        var orb = QazQeOrbPhysicsBody(x = 200f, y = 200f, vx = 950f, vy = 820f, radius = 32f)
        repeat(60) {
            orb = stepBody(orb, dtSeconds = 0.016f, arenaWidth = width, arenaHeight = height, dampingPerStep = 0.995f, restitution = 0.95f)
        }
        val fourBounceOk = orb.bounceCount >= LASER_TRIGGER_BOUNCES && orb.twinLaserReady
        val boundsOk = orb.x in orb.radius..(width - orb.radius) && orb.y in orb.radius..(height - orb.radius)

        val captured = captureByPointer(orb, pointerX = 180f, pointerY = 220f, arenaWidth = width, arenaHeight = height)
        val instantCaptureOk = captured.vx == 0f && captured.vy == 0f && captured.isSleeping

        var slowOrb = QazQeOrbPhysicsBody(x = 200f, y = 200f, vx = 60f, vy = 40f, radius = 32f)
        repeat(80) {
            slowOrb = stepBody(slowOrb, dtSeconds = 0.016f, arenaWidth = width, arenaHeight = height, dampingPerStep = 0.90f)
        }
        val sleepOk = slowOrb.isSleeping && slowOrb.vx == 0f && slowOrb.vy == 0f

        val passed = fourBounceOk && instantCaptureOk && sleepOk && boundsOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazOrbPhysicsAuditReport(
            schemaVersion = SCHEMA_VERSION,
            wallBounceAnd4BounceTriggerVerified = fourBounceOk,
            instantDragCaptureZerosVelocity = instantCaptureOk,
            dampedSleepStillnessVerified = sleepOk,
            boundsContainmentVerified = boundsOk,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazOrbPhysicsAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 7 (QE.0631–QE.0640) — COMPANION ORB DAMPED PHYSICS ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (4-BOUNCE, CAPTURE & SLEEP VERIFIED)" else "FAIL"}")
        appendLine("Checks    : 4bounceTrigger=${report.wallBounceAnd4BounceTriggerVerified} · instantCapture=${report.instantDragCaptureZerosVelocity} · dampedSleep=${report.dampedSleepStillnessVerified} · bounds=${report.boundsContainmentVerified}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-orbphys [audit]")
    }
}
