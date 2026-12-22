package com.example.qaz.companion

import android.content.Context
import com.example.qaz.core.BounceWallEdge
import com.example.qaz.core.QazUntrustedInputGuard
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

// ============================================================================
// PHASE 9D — COMPANION ORB PHYSICS & CONTROL REFINEMENT (Tasks 208–219)
// ============================================================================

data class OrbSparkParticle(
    val id: Int,
    val xPx: Float,
    val yPx: Float,
    val vxPxPerSec: Float,
    val vyPxPerSec: Float,
    val colorHex: Long,
    val remainingMs: Long,
)

data class QazCompanionOrbPhysicsConfig(
    val maxSpeedPxPerSec: Float = 1850f,
    val restitutionCoefficient: Float = 0.72f,
    val linearDragPerSec: Float = 1.45f,
    val minSettleSpeedPxPerSec: Float = 45f,
    val edgeFlashDurationMs: Long = 220L,
    val maxActiveSparks: Int = 8,
    val sparkCooldownMs: Long = 160L,
    val reducedMotion: Boolean = false,
    val batterySaver: Boolean = false,
    val paletteEdgeColors: Map<BounceWallEdge, Long> = mapOf(
        BounceWallEdge.LEFT to 0xFF2EE8FFL,
        BounceWallEdge.RIGHT to 0xFFFF3DA5L,
        BounceWallEdge.TOP to 0xFF39E5B6L,
        BounceWallEdge.BOTTOM to 0xFFFFB648L,
    ),
) {
    val allowsParticleAndFlashEffects: Boolean
        get() = !reducedMotion && !batterySaver
}

data class QazCompanionOrbState(
    val xPx: Float = 0f,
    val yPx: Float = 0f,
    val vxPxPerSec: Float = 0f,
    val vyPxPerSec: Float = 0f,
    val isDragging: Boolean = false,
    val isFrozen: Boolean = false,
    val isMoving: Boolean = false,
    val wallBounces: Int = 0,
    val lastBounceEdge: BounceWallEdge = BounceWallEdge.NONE,
    val edgeFlashColorHex: Long? = null,
    val edgeFlashRemainingMs: Long = 0L,
    val activeSparks: List<OrbSparkParticle> = emptyList(),
    val lastSparkBurstAtMs: Long = 0L,
)

/**
 * Deterministic Phase 9D Companion Orb Physics Engine:
 * - Immediate finger drag ownership (`beginDirectDrag` overrides free flight immediately)
 * - Velocity clamping (`maxSpeedPxPerSec`)
 * - Controlled restitution & linear drag deceleration
 * - Clean settle threshold (`minSettleSpeedPxPerSec` prevents endless low-speed drift)
 * - Immediate stop/freeze button & press-and-hold freeze (`freezeImmediately`)
 * - Theme-matched edge flash & rate-limited spark particles (disabled in Reduced Motion / Battery Saver)
 */
object QazCompanionOrbPhysicsEngine {

    fun clampToBounds(
        xPx: Float,
        yPx: Float,
        boundsWidthPx: Float,
        boundsHeightPx: Float,
        orbSizePx: Float,
        safeMarginPx: Float = 14f,
    ): Pair<Float, Float> {
        val minX = safeMarginPx.coerceAtLeast(0f)
        val minY = safeMarginPx.coerceAtLeast(0f)
        val maxX = (boundsWidthPx - orbSizePx - safeMarginPx).coerceAtLeast(minX)
        val maxY = (boundsHeightPx - orbSizePx - safeMarginPx).coerceAtLeast(minY)
        return xPx.coerceIn(minX, maxX) to yPx.coerceIn(minY, maxY)
    }

    /**
     * Gives immediate direct drag ownership to the user's finger, cancelling any active bounce
     * or residual velocity on the very first touch-down frame (Tasks 208, 209).
     */
    fun beginDirectDrag(
        state: QazCompanionOrbState,
        fingerXPx: Float = state.xPx,
        fingerYPx: Float = state.yPx,
    ): QazCompanionOrbState = state.copy(
        xPx = fingerXPx,
        yPx = fingerYPx,
        vxPxPerSec = 0f,
        vyPxPerSec = 0f,
        isDragging = true,
        isMoving = false,
        isFrozen = false,
        lastBounceEdge = BounceWallEdge.NONE,
    )

    fun updateDirectDrag(
        state: QazCompanionOrbState,
        fingerXPx: Float,
        fingerYPx: Float,
        boundsWidthPx: Float,
        boundsHeightPx: Float,
        orbSizePx: Float,
        safeMarginPx: Float = 14f,
    ): QazCompanionOrbState {
        val (cx, cy) = clampToBounds(fingerXPx, fingerYPx, boundsWidthPx, boundsHeightPx, orbSizePx, safeMarginPx)
        return state.copy(
            xPx = cx,
            yPx = cy,
            vxPxPerSec = 0f,
            vyPxPerSec = 0f,
            isDragging = true,
            isMoving = false,
        )
    }

    /**
     * Releases direct drag with clamped release velocity and reduced-motion / settle-threshold
     * compliance (Tasks 210, 211, 215).
     */
    fun releaseDirectDrag(
        state: QazCompanionOrbState,
        releaseVxPxPerSec: Float,
        releaseVyPxPerSec: Float,
        config: QazCompanionOrbPhysicsConfig = QazCompanionOrbPhysicsConfig(),
    ): QazCompanionOrbState {
        if (state.isFrozen || config.reducedMotion || config.batterySaver) {
            return state.copy(
                vxPxPerSec = 0f,
                vyPxPerSec = 0f,
                isDragging = false,
                isMoving = false,
                activeSparks = emptyList(),
                edgeFlashRemainingMs = 0L,
            )
        }
        val rawSpeed = hypot(releaseVxPxPerSec.toDouble(), releaseVyPxPerSec.toDouble()).toFloat()
        if (rawSpeed <= config.minSettleSpeedPxPerSec) {
            return state.copy(
                vxPxPerSec = 0f,
                vyPxPerSec = 0f,
                isDragging = false,
                isMoving = false,
            )
        }
        val scale = if (rawSpeed > config.maxSpeedPxPerSec) config.maxSpeedPxPerSec / rawSpeed else 1f
        return state.copy(
            vxPxPerSec = releaseVxPxPerSec * scale,
            vyPxPerSec = releaseVyPxPerSec * scale,
            isDragging = false,
            isMoving = true,
        )
    }

    /**
     * Immediately halts and freezes the Companion Orb on user command or press-and-hold (Task 212).
     */
    fun freezeImmediately(state: QazCompanionOrbState): QazCompanionOrbState = state.copy(
        vxPxPerSec = 0f,
        vyPxPerSec = 0f,
        isDragging = false,
        isMoving = false,
        isFrozen = true,
        lastBounceEdge = BounceWallEdge.NONE,
        edgeFlashRemainingMs = 0L,
        activeSparks = emptyList(),
    )

    fun unfreeze(state: QazCompanionOrbState): QazCompanionOrbState = state.copy(
        isFrozen = false,
        vxPxPerSec = 0f,
        vyPxPerSec = 0f,
        isMoving = false,
    )

    /**
     * Advances one physics frame with wall reflection, palette edge flash, rate-limited sparks,
     * deterministic friction deceleration, and settle threshold cutoff (Tasks 210–216).
     */
    fun stepFrame(
        state: QazCompanionOrbState,
        dtSec: Float,
        boundsWidthPx: Float,
        boundsHeightPx: Float,
        orbSizePx: Float,
        safeMarginPx: Float = 14f,
        config: QazCompanionOrbPhysicsConfig = QazCompanionOrbPhysicsConfig(),
        nowMs: Long = System.currentTimeMillis(),
    ): QazCompanionOrbState {
        if (state.isDragging || state.isFrozen || config.reducedMotion || config.batterySaver) {
            val (cx, cy) = clampToBounds(state.xPx, state.yPx, boundsWidthPx, boundsHeightPx, orbSizePx, safeMarginPx)
            return state.copy(
                xPx = cx,
                yPx = cy,
                vxPxPerSec = 0f,
                vyPxPerSec = 0f,
                isMoving = false,
                activeSparks = if (config.allowsParticleAndFlashEffects) state.activeSparks else emptyList(),
                edgeFlashRemainingMs = 0L,
            )
        }

        val dt = dtSec.coerceIn(0.001f, 0.05f)
        val dtMs = (dt * 1000f).toLong().coerceAtLeast(1L)
        val minX = safeMarginPx.coerceAtLeast(0f)
        val minY = safeMarginPx.coerceAtLeast(0f)
        val maxX = (boundsWidthPx - orbSizePx - safeMarginPx).coerceAtLeast(minX)
        val maxY = (boundsHeightPx - orbSizePx - safeMarginPx).coerceAtLeast(minY)

        var nextX = state.xPx + state.vxPxPerSec * dt
        var nextY = state.yPx + state.vyPxPerSec * dt
        var nextVx = state.vxPxPerSec
        var nextVy = state.vyPxPerSec
        var bounces = state.wallBounces
        var hitEdge = BounceWallEdge.NONE
        val restitution = config.restitutionCoefficient.coerceIn(0.35f, 0.92f)

        if (nextX <= minX) {
            nextX = minX
            if (nextVx < 0f) {
                nextVx = -nextVx * restitution
                bounces++
                hitEdge = BounceWallEdge.LEFT
            }
        } else if (nextX >= maxX) {
            nextX = maxX
            if (nextVx > 0f) {
                nextVx = -nextVx * restitution
                bounces++
                hitEdge = BounceWallEdge.RIGHT
            }
        }

        if (nextY <= minY) {
            nextY = minY
            if (nextVy < 0f) {
                nextVy = -nextVy * restitution
                bounces++
                hitEdge = BounceWallEdge.TOP
            }
        } else if (nextY >= maxY) {
            nextY = maxY
            if (nextVy > 0f) {
                nextVy = -nextVy * restitution
                bounces++
                hitEdge = BounceWallEdge.BOTTOM
            }
        }

        val damping = (1f - config.linearDragPerSec.coerceIn(0.2f, 6f) * dt).coerceIn(0.55f, 0.995f)
        nextVx *= damping
        nextVy *= damping

        val speed = hypot(nextVx.toDouble(), nextVy.toDouble()).toFloat()
        val stillMoving = speed > config.minSettleSpeedPxPerSec
        if (!stillMoving) {
            nextVx = 0f
            nextVy = 0f
        } else if (speed > config.maxSpeedPxPerSec) {
            val scale = config.maxSpeedPxPerSec / speed
            nextVx *= scale
            nextVy *= scale
        }

        // Advance existing sparks
        val updatedSparks = state.activeSparks.mapNotNull { sp ->
            val rem = sp.remainingMs - dtMs
            if (rem <= 0L) null
            else sp.copy(
                xPx = sp.xPx + sp.vxPxPerSec * dt,
                yPx = sp.yPx + sp.vyPxPerSec * dt,
                remainingMs = rem,
            )
        }.toMutableList()

        var flashColor = state.edgeFlashColorHex
        var flashRem = (state.edgeFlashRemainingMs - dtMs).coerceAtLeast(0L)
        var lastBurstMs = state.lastSparkBurstAtMs

        if (hitEdge != BounceWallEdge.NONE && config.allowsParticleAndFlashEffects) {
            val edgeColor = config.paletteEdgeColors[hitEdge] ?: 0xFF2EE8FFL
            flashColor = edgeColor
            flashRem = config.edgeFlashDurationMs
            if (nowMs - lastBurstMs >= config.sparkCooldownMs) {
                lastBurstMs = nowMs
                val availableSlots = (config.maxActiveSparks - updatedSparks.size).coerceAtLeast(0)
                val spawnCount = availableSlots.coerceAtMost(3)
                for (i in 0 until spawnCount) {
                    val dirSign = if (i % 2 == 0) 1f else -1f
                    updatedSparks += OrbSparkParticle(
                        id = (nowMs.toInt() xor (bounces * 31 + i)),
                        xPx = nextX + orbSizePx * 0.5f,
                        yPx = nextY + orbSizePx * 0.5f,
                        vxPxPerSec = (-nextVx * 0.25f) + dirSign * (90f + i * 35f),
                        vyPxPerSec = (-nextVy * 0.25f) - (80f + i * 40f),
                        colorHex = edgeColor,
                        remainingMs = 180L,
                    )
                }
            }
        }

        return state.copy(
            xPx = nextX,
            yPx = nextY,
            vxPxPerSec = nextVx,
            vyPxPerSec = nextVy,
            isMoving = stillMoving,
            wallBounces = bounces,
            lastBounceEdge = hitEdge,
            edgeFlashColorHex = if (flashRem > 0L) flashColor else null,
            edgeFlashRemainingMs = flashRem,
            activeSparks = updatedSparks.take(config.maxActiveSparks),
            lastSparkBurstAtMs = lastBurstMs,
        )
    }
}

/**
 * Validated four-tap gesture detector for the QAZ Companion Orb (Task 177, 217).
 * Resets immediately if a drag or long-press occurs so normal drags never false-trigger
 * Hidden GEMS Mode.
 */
class FourTapOrbGestureDetector(
    private val requiredTaps: Int = 4,
    private val maxWindowMs: Long = 1400L,
) {
    private val tapTimestamps = ArrayDeque<Long>()

    fun recordTap(timestampMs: Long, wasDraggedOrLongPressed: Boolean = false): Boolean {
        if (wasDraggedOrLongPressed) {
            reset()
            return false
        }
        while (tapTimestamps.isNotEmpty() && timestampMs - tapTimestamps.first() > maxWindowMs) {
            tapTimestamps.removeFirst()
        }
        tapTimestamps.addLast(timestampMs)
        if (tapTimestamps.size >= requiredTaps) {
            tapTimestamps.clear()
            return true
        }
        return false
    }

    fun currentTapCount(nowMs: Long): Int {
        while (tapTimestamps.isNotEmpty() && nowMs - tapTimestamps.first() > maxWindowMs) {
            tapTimestamps.removeFirst()
        }
        return tapTimestamps.size
    }

    fun reset() {
        tapTimestamps.clear()
    }
}

// ============================================================================
// PHASE 9C — QAZ MOOD ICON & ANIMATED PERSONA PACKS (Tasks 196–207)
// ============================================================================

enum class QazGraphicalEyeStyle {
    CALM_ORBS,
    CRESCENT_ARC,
    STAR_SPARK,
    WIDE_RING,
    FOCUSED_SLANT,
    SOFT_DROOP,
    AEGIS_VISOR,
    NOVA_GLEAM,
}

enum class QazGraphicalMouthStyle {
    GENTLE_CURVE,
    BRIGHT_SMILE,
    OPEN_CHEER,
    ROUND_O,
    TIGHT_WAVE,
    LOW_ARC,
    GUARD_LINE,
    VICTORY_GRIN,
}

/**
 * Eight required graphical mood expressions (Tasks 196, 198, 200).
 * Rendered via vector geometry (`QazGraphicalEyeStyle`, `QazGraphicalMouthStyle`, `browAngleDeg`,
 * `auraColorHex`), never ASCII text strings.
 */
enum class QazMoodState(
    val id: String,
    val displayTitle: String,
    val accessibleDescription: String,
    val eyeStyle: QazGraphicalEyeStyle,
    val mouthStyle: QazGraphicalMouthStyle,
    val browAngleDeg: Float,
    val auraColorHex: Long,
) {
    NEUTRAL(
        id = "neutral",
        displayTitle = "Neutral",
        accessibleDescription = "QAZ mascot with calm cyan optical orbs and balanced expression",
        eyeStyle = QazGraphicalEyeStyle.CALM_ORBS,
        mouthStyle = QazGraphicalMouthStyle.GENTLE_CURVE,
        browAngleDeg = 0f,
        auraColorHex = 0xFF2EE8FFL,
    ),
    HAPPY(
        id = "happy",
        displayTitle = "Happy",
        accessibleDescription = "QAZ mascot with warm crescent eyes and bright smile",
        eyeStyle = QazGraphicalEyeStyle.CRESCENT_ARC,
        mouthStyle = QazGraphicalMouthStyle.BRIGHT_SMILE,
        browAngleDeg = -4f,
        auraColorHex = 0xFF39E5B6L,
    ),
    EXCITED(
        id = "excited",
        displayTitle = "Excited",
        accessibleDescription = "QAZ mascot with sparkling star pupils and radiant magenta glow",
        eyeStyle = QazGraphicalEyeStyle.STAR_SPARK,
        mouthStyle = QazGraphicalMouthStyle.OPEN_CHEER,
        browAngleDeg = -8f,
        auraColorHex = 0xFFFF3DA5L,
    ),
    SURPRISED(
        id = "surprised",
        displayTitle = "Surprised",
        accessibleDescription = "QAZ mascot with wide ring optics and alert amber aura",
        eyeStyle = QazGraphicalEyeStyle.WIDE_RING,
        mouthStyle = QazGraphicalMouthStyle.ROUND_O,
        browAngleDeg = -12f,
        auraColorHex = 0xFFFFB648L,
    ),
    FRUSTRATED(
        id = "frustrated",
        displayTitle = "Frustrated",
        accessibleDescription = "QAZ mascot with angled focus brows and coral alert rim",
        eyeStyle = QazGraphicalEyeStyle.FOCUSED_SLANT,
        mouthStyle = QazGraphicalMouthStyle.TIGHT_WAVE,
        browAngleDeg = 14f,
        auraColorHex = 0xFFFF5E7EL,
    ),
    DISAPPOINTED(
        id = "disappointed",
        displayTitle = "Disappointed",
        accessibleDescription = "QAZ mascot with soft lowered optics and cool indigo rim",
        eyeStyle = QazGraphicalEyeStyle.SOFT_DROOP,
        mouthStyle = QazGraphicalMouthStyle.LOW_ARC,
        browAngleDeg = -10f,
        auraColorHex = 0xFF7094FFL,
    ),
    SHIELDED(
        id = "shielded",
        displayTitle = "Shielded",
        accessibleDescription = "QAZ mascot surrounded by hexagonal emerald aegis barrier",
        eyeStyle = QazGraphicalEyeStyle.AEGIS_VISOR,
        mouthStyle = QazGraphicalMouthStyle.GUARD_LINE,
        browAngleDeg = 6f,
        auraColorHex = 0xFF39E5B6L,
    ),
    CELEBRATING(
        id = "celebrating",
        displayTitle = "Celebrating",
        accessibleDescription = "QAZ mascot with nova gleam optics and golden celebration crest",
        eyeStyle = QazGraphicalEyeStyle.NOVA_GLEAM,
        mouthStyle = QazGraphicalMouthStyle.VICTORY_GRIN,
        browAngleDeg = -6f,
        auraColorHex = 0xFFFFD166L,
    );

    companion object {
        fun fromIdOrDefault(id: String?): QazMoodState =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
                ?: NEUTRAL
    }
}

enum class QazPersonaAssetFormat(val extension: String, val isAnimated: Boolean) {
    BUILT_IN_VECTOR("vector", false),
    STATIC_PNG("png", false),
    STATIC_WEBP("webp", false),
    ANIMATED_GIF("gif", true),
    ANIMATED_WEBP("webp", true),
    LOTTIE_JSON("json", true),
}

data class QazPersonaAssetPack(
    val packId: String,
    val displayName: String,
    val format: QazPersonaAssetFormat,
    val fileSizeBytes: Long,
    val frameCount: Int = 1,
    val maxDimensionPx: Int = 256,
    val loopCooldownMs: Long = 1800L,
    val creator: String = "QAZ GEMSTONE Original Studio",
    val license: String = "QAZ Project Original Asset License",
)

data class QazPersonaAssetValidationResult(
    val valid: Boolean,
    val pack: QazPersonaAssetPack,
    val fallbackApplied: Boolean,
    val reason: String,
)

/**
 * Validates static and animated QAZ Mood Icon persona packs against size, frame-count,
 * dimension, and non-executable security bounds, falling back cleanly to the built-in
 * original vector pack when an invalid file is supplied (Tasks 197, 199, 202–207).
 */
object QazMoodIconRegistry {

    const val MAX_ASSET_BYTES: Long = 2L * 1024L * 1024L // 2 MB
    const val MAX_ANIMATION_FRAMES: Int = 60
    const val MAX_DIMENSION_PX: Int = 512

    val builtInPacks: List<QazPersonaAssetPack> = listOf(
        QazPersonaAssetPack(
            packId = "qaz_nebula_vector_core",
            displayName = "QAZ Nebula Vector Core (Default)",
            format = QazPersonaAssetFormat.BUILT_IN_VECTOR,
            fileSizeBytes = 24_576L,
            frameCount = 1,
            maxDimensionPx = 256,
        ),
        QazPersonaAssetPack(
            packId = "qaz_holo_prism_animated",
            displayName = "QAZ Holo Prism Pulse (Animated WebP)",
            format = QazPersonaAssetFormat.ANIMATED_WEBP,
            fileSizeBytes = 148_000L,
            frameCount = 24,
            maxDimensionPx = 256,
            loopCooldownMs = 2200L,
        ),
        QazPersonaAssetPack(
            packId = "qaz_starlight_chibi_gif",
            displayName = "QAZ Starlight Shuttle Crest (GIF)",
            format = QazPersonaAssetFormat.ANIMATED_GIF,
            fileSizeBytes = 184_320L,
            frameCount = 20,
            maxDimensionPx = 256,
            loopCooldownMs = 2400L,
        ),
        QazPersonaAssetPack(
            packId = "qaz_aegis_lottie_rig",
            displayName = "QAZ Aegis Geometric Rig (Lottie JSON)",
            format = QazPersonaAssetFormat.LOTTIE_JSON,
            fileSizeBytes = 64_000L,
            frameCount = 30,
            maxDimensionPx = 256,
            loopCooldownMs = 2000L,
        ),
    )

    fun defaultFallbackPack(): QazPersonaAssetPack = builtInPacks.first()

    /**
     * Enforces that HP/SP bars are ONLY visible on the QAZ Mood Icon while Hidden GEMS gameplay
     * is active (Task 201).
     */
    fun shouldShowGameplayVitalsOnOrb(hiddenGemsState: HiddenGemsState): Boolean =
        when (hiddenGemsState) {
            HiddenGemsState.HOME_BASE,
            HiddenGemsState.SHUTTLE_ACTIVE,
            HiddenGemsState.RESCUE_MISSION,
            HiddenGemsState.PAUSED -> true
            HiddenGemsState.LOCKED,
            HiddenGemsState.AVAILABLE,
            HiddenGemsState.COMPLETE -> false
        }

    fun validateCustomAsset(
        fileName: String,
        bytes: ByteArray,
        declaredFrameCount: Int = 1,
        declaredMaxDimensionPx: Int = 256,
    ): QazPersonaAssetValidationResult {
        val fallback = defaultFallbackPack()
        val cleanName = fileName.trim()
        if (cleanName.isEmpty() || QazUntrustedInputGuard.isProhibitedDynamicCodeFile(cleanName)) {
            return QazPersonaAssetValidationResult(
                valid = false,
                pack = fallback,
                fallbackApplied = true,
                reason = "Rejected prohibited or executable file extension ($cleanName).",
            )
        }
        if (bytes.isEmpty() || bytes.size.toLong() > MAX_ASSET_BYTES) {
            return QazPersonaAssetValidationResult(
                valid = false,
                pack = fallback,
                fallbackApplied = true,
                reason = "Rejected asset size (${bytes.size} B); must be 1..$MAX_ASSET_BYTES B.",
            )
        }
        if (declaredFrameCount !in 1..MAX_ANIMATION_FRAMES) {
            return QazPersonaAssetValidationResult(
                valid = false,
                pack = fallback,
                fallbackApplied = true,
                reason = "Rejected frame count ($declaredFrameCount); max allowed is $MAX_ANIMATION_FRAMES.",
            )
        }
        if (declaredMaxDimensionPx !in 16..MAX_DIMENSION_PX) {
            return QazPersonaAssetValidationResult(
                valid = false,
                pack = fallback,
                fallbackApplied = true,
                reason = "Rejected dimension (${declaredMaxDimensionPx}px); max allowed is ${MAX_DIMENSION_PX}px.",
            )
        }

        val lower = cleanName.lowercase()
        val format = when {
            lower.endsWith(".png") -> {
                val pngMagic = bytes.size >= 8 &&
                    bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
                    bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
                if (!pngMagic) {
                    return QazPersonaAssetValidationResult(false, fallback, true, "Corrupt PNG magic header.")
                }
                QazPersonaAssetFormat.STATIC_PNG
            }
            lower.endsWith(".gif") -> {
                val header = bytes.take(6).toByteArray().toString(Charsets.US_ASCII)
                if (header != "GIF89a" && header != "GIF87a") {
                    return QazPersonaAssetValidationResult(false, fallback, true, "Corrupt GIF magic header.")
                }
                QazPersonaAssetFormat.ANIMATED_GIF
            }
            lower.endsWith(".webp") -> {
                val isRiffWebp = bytes.size >= 12 &&
                    bytes.sliceArray(0..3).toString(Charsets.US_ASCII) == "RIFF" &&
                    bytes.sliceArray(8..11).toString(Charsets.US_ASCII) == "WEBP"
                if (!isRiffWebp) {
                    return QazPersonaAssetValidationResult(false, fallback, true, "Corrupt WebP RIFF header.")
                }
                if (declaredFrameCount > 1) QazPersonaAssetFormat.ANIMATED_WEBP else QazPersonaAssetFormat.STATIC_WEBP
            }
            lower.endsWith(".json") -> {
                val rawJson = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull().orEmpty()
                val check = QazUntrustedInputGuard.validateJsonDepthAndSize(rawJson, maxBytes = 512 * 1024, maxDepth = 16)
                if (check.isFailure) {
                    return QazPersonaAssetValidationResult(
                        valid = false,
                        pack = fallback,
                        fallbackApplied = true,
                        reason = "Invalid Lottie JSON structure: ${check.exceptionOrNull()?.message}",
                    )
                }
                QazPersonaAssetFormat.LOTTIE_JSON
            }
            else -> {
                return QazPersonaAssetValidationResult(
                    valid = false,
                    pack = fallback,
                    fallbackApplied = true,
                    reason = "Unsupported mood icon format ($cleanName).",
                )
            }
        }

        val acceptedPack = QazPersonaAssetPack(
            packId = "custom_${cleanName.substringBeforeLast('.').lowercase().replace(Regex("[^a-z0-9_]+"), "_")}",
            displayName = cleanName.substringBeforeLast('.'),
            format = format,
            fileSizeBytes = bytes.size.toLong(),
            frameCount = declaredFrameCount,
            maxDimensionPx = declaredMaxDimensionPx,
        )
        return QazPersonaAssetValidationResult(
            valid = true,
            pack = acceptedPack,
            fallbackApplied = false,
            reason = "Validated ${format.name} pack (${bytes.size} B, $declaredFrameCount frames).",
        )
    }
}

// ============================================================================
// PHASE 9B — HIDDEN GEMS MODE: QAZ SHUTTLE ARCADE (Tasks 174–195)
// ============================================================================

enum class GemAlienType(
    val displayTitle: String,
    val baseHp: Int,
    val description: String,
    val primaryColorHex: Long,
) {
    BUBBLE_FRY_SWARM(
        displayTitle = "Bubble-Fry Swarm",
        baseHp = 2,
        description = "Fast luminescent micro-bubble cluster that nibbles planet shields.",
        primaryColorHex = 0xFF2EE8FFL,
    ),
    PRISM_RAY(
        displayTitle = "Prism Ray",
        baseHp = 3,
        description = "Refractive diamond glider that sweeps across orbital lanes.",
        primaryColorHex = 0xFFFF3DA5L,
    ),
    LANTERN_DRIFTER(
        displayTitle = "Lantern Drifter",
        baseHp = 4,
        description = "Bioluminescent deep-space drifter that casts capture rings.",
        primaryColorHex = 0xFFFFB648L,
    ),
    CROWN_JELLYFISH_BOSS(
        displayTitle = "Crown Jellyfish Sovereign (Boss)",
        baseHp = 12,
        description = "High-energy nebula sovereign guarding captured decorative app planets.",
        primaryColorHex = 0xFFB85CFFL,
    ),
}

enum class HiddenGemsState(val badgeLabel: String) {
    LOCKED("LOCKED"),
    AVAILABLE("ELIGIBLE · READY TO LAUNCH"),
    HOME_BASE("HOME BASE"),
    SHUTTLE_ACTIVE("SHUTTLE ACTIVE"),
    RESCUE_MISSION("RESCUE MISSION"),
    PAUSED("PAUSED"),
    COMPLETE("VICTORY · SECTOR CLEAR"),
}

/**
 * Decorative game-only planet representation of an app icon inside the isolated Hidden GEMS
 * virtual workspace (Tasks 174, 180, 182–187).
 * Never holds a live Room entity reference and never mutates real QAZ or Android shortcuts.
 */
data class GameOnlyAppPlanet(
    val gameObjectId: String,
    val displayLabel: String,
    val accentColorHex: Long = 0xFF2EE8FFL,
    val captureHits: Int = 0,
    val captured: Boolean = false,
    val rescuedCount: Int = 0,
) {
    init {
        require(gameObjectId.isNotBlank()) { "GameOnlyAppPlanet gameObjectId must not be blank." }
        require(captureHits in 0..5) { "GameOnlyAppPlanet captureHits must be in 0..5 (got $captureHits)." }
    }
}

data class GemAlienEntity(
    val alienId: String,
    val type: GemAlienType,
    val hp: Int = type.baseHp,
    val maxHp: Int = type.baseHp,
    val targetPlanetId: String? = null,
)

data class HiddenGemsSession(
    val state: HiddenGemsState = HiddenGemsState.LOCKED,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val sp: Int = 100,
    val maxSp: Int = 100,
    val shieldActive: Boolean = false,
    val score: Int = 0,
    val wave: Int = 1,
    val planets: List<GameOnlyAppPlanet> = emptyList(),
    val aliens: List<GemAlienEntity> = emptyList(),
    val bossDefeated: Boolean = false,
    val reducedMotion: Boolean = false,
    val soundEnabled: Boolean = true,
    val activeMood: QazMoodState = QazMoodState.NEUTRAL,
    val statusBanner: String = "Hidden GEMS Mode unlocks when desktop occupancy >= 80% or >= 18 shortcuts.",
    val selectedAlienId: String? = null,
    val selectedPlanetId: String? = null,
    val overdriveCharge: Int = 0,
    val totalDefeatedAliens: Int = 0,
    val lastPulseTargetId: String? = null,
)

/**
 * Pure, isolated Phase 9B Hidden GEMS Shuttle Arcade engine.
 * Operates exclusively on `GameOnlyAppPlanet` objects inside the virtual Hidden GEMS workspace
 * and never mutates real `DesktopAppEntity` or Android launcher shortcuts.
 */
object HiddenGemsArcadeEngine {

    private const val SESSION_DIR_NAME = "hidden-gems"
    private const val SESSION_FILE_NAME = "hidden-gems-session.json"

    private val planetPalette = listOf(
        0xFF2EE8FFL,
        0xFFFF3DA5L,
        0xFF39E5B6L,
        0xFFFFB648L,
        0xFFB85CFFL,
        0xFF7094FFL,
    )

    /**
     * Evaluates crowded-desktop eligibility without ever auto-launching the game (Tasks 175, 176).
     */
    fun isHiddenGemsEligible(
        userEnabledFeature: Boolean,
        occupancyFraction: Float,
        shortcutCount: Int,
        minimumShortcutCount: Int = 18,
    ): Boolean {
        if (!userEnabledFeature) return false
        val safeOccupancy = occupancyFraction.coerceIn(0f, 1f)
        return safeOccupancy >= 0.80f || shortcutCount >= minimumShortcutCount
    }

    /**
     * Updates session eligibility between `LOCKED` and `AVAILABLE` while preserving any active
     * gameplay session and never auto-starting `HOME_BASE` or `SHUTTLE_ACTIVE` (Task 176).
     */
    fun syncEligibilityWithoutAutoLaunch(
        session: HiddenGemsSession,
        userEnabledFeature: Boolean,
        occupancyFraction: Float,
        shortcutCount: Int,
        minimumShortcutCount: Int = 18,
    ): HiddenGemsSession {
        val eligible = isHiddenGemsEligible(
            userEnabledFeature = userEnabledFeature,
            occupancyFraction = occupancyFraction,
            shortcutCount = shortcutCount,
            minimumShortcutCount = minimumShortcutCount,
        )
        return when (session.state) {
            HiddenGemsState.LOCKED, HiddenGemsState.AVAILABLE -> {
                if (eligible) {
                    session.copy(
                        state = HiddenGemsState.AVAILABLE,
                        statusBanner = "Hidden GEMS Ready ($shortcutCount shortcuts · ${(occupancyFraction * 100).toInt()}% occupancy). Tap Launch or 4-tap QAZ Orb.",
                    )
                } else {
                    session.copy(
                        state = HiddenGemsState.LOCKED,
                        statusBanner = "Requires user toggle ON + >= 80% desktop occupancy or >= $minimumShortcutCount shortcuts (current: $shortcutCount).",
                    )
                }
            }
            else -> session
        }
    }

    /**
     * Creates decorative `GameOnlyAppPlanet` copies from display labels only, using isolated
     * `"gem_planet_<index>"` IDs so live shortcut records are never referenced or modified (Task 182).
     */
    fun buildDecorativePlanets(displayLabels: List<String>, maxPlanets: Int = 8): List<GameOnlyAppPlanet> {
        val source = displayLabels.map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("Terminal Nebula", "DualFiles Orbit", "Vera Star", "SkullGems Pulsar", "Vim Station", "Foundry Core") }
        return source.take(maxPlanets.coerceIn(1, 16)).mapIndexed { idx, label ->
            GameOnlyAppPlanet(
                gameObjectId = "gem_planet_${idx + 1}",
                displayLabel = label.take(28),
                accentColorHex = planetPalette[idx % planetPalette.size],
                captureHits = 0,
                captured = false,
                rescuedCount = 0,
            )
        }
    }

    /**
     * Pure five-hit capture meter operation on a `GameOnlyAppPlanet` (Task 183).
     * Never receives or modifies a real `DesktopAppEntity`.
     */
    fun applyAlienCaptureHit(planet: GameOnlyAppPlanet): GameOnlyAppPlanet {
        if (planet.captured) return planet
        val nextHits = (planet.captureHits + 1).coerceAtMost(5)
        return planet.copy(
            captureHits = nextHits,
            captured = nextHits >= 5,
        )
    }

    /**
     * Docks at Hidden GEMS Home Base so the operator can inspect decorative App Planets,
     * tune loadout, and manually begin the Shuttle sortie (Tasks 178, 180).
     */
    fun enterHomeBase(
        currentSession: HiddenGemsSession,
        decorativeLabels: List<String>,
        reducedMotion: Boolean = currentSession.reducedMotion,
        soundEnabled: Boolean = currentSession.soundEnabled,
    ): HiddenGemsSession {
        val planets = buildDecorativePlanets(decorativeLabels)
        return HiddenGemsSession(
            state = HiddenGemsState.HOME_BASE,
            hp = 100,
            maxHp = 100,
            sp = 100,
            maxSp = 100,
            shieldActive = false,
            score = currentSession.score,
            wave = 1,
            planets = planets,
            aliens = emptyList(),
            bossDefeated = false,
            reducedMotion = reducedMotion,
            soundEnabled = soundEnabled,
            activeMood = QazMoodState.NEUTRAL,
            selectedPlanetId = planets.firstOrNull()?.gameObjectId,
            overdriveCharge = 0,
            totalDefeatedAliens = currentSession.totalDefeatedAliens,
            statusBanner = "Home Base Ready: ${planets.size} decorative App Planets orbited. Press Launch Sortie to engage Wave 1.",
        )
    }

    fun beginSortieFromHomeBase(session: HiddenGemsSession): HiddenGemsSession {
        val planets = session.planets.ifEmpty { buildDecorativePlanets(emptyList()) }
        val aliens = session.aliens.ifEmpty { spawnWaveAliens(wave = 1, planets = planets) }
        return session.copy(
            state = HiddenGemsState.SHUTTLE_ACTIVE,
            wave = session.wave.coerceIn(1, 3),
            planets = planets,
            aliens = aliens,
            selectedAlienId = aliens.firstOrNull()?.alienId,
            selectedPlanetId = session.selectedPlanetId ?: planets.firstOrNull()?.gameObjectId,
            activeMood = QazMoodState.EXCITED,
            statusBanner = "Shuttle launched from Home Base! Wave ${session.wave.coerceIn(1, 3)} hostiles detected.",
        )
    }

    fun selectTargetAlien(session: HiddenGemsSession, alienId: String): HiddenGemsSession {
        val exists = session.aliens.any { it.alienId == alienId }
        if (!exists) return session
        val target = session.aliens.first { it.alienId == alienId }
        return session.copy(
            selectedAlienId = alienId,
            statusBanner = "Targeting ${target.type.displayTitle} (${target.hp}/${target.maxHp} HP).",
        )
    }

    fun selectTargetPlanet(session: HiddenGemsSession, planetId: String): HiddenGemsSession {
        val planet = session.planets.firstOrNull { it.gameObjectId == planetId } ?: return session
        return session.copy(
            selectedPlanetId = planet.gameObjectId,
            statusBanner = "Inspecting decorative planet ${planet.displayLabel} (${planet.captureHits}/5 capture hits).",
        )
    }

    /**
     * Launches the isolated Hidden GEMS virtual workspace on explicit user command (4-tap orb
     * gesture or accessible Launch button) (Tasks 177, 178, 180).
     */
    fun launchWorkspace(
        currentSession: HiddenGemsSession,
        decorativeLabels: List<String>,
        reducedMotion: Boolean = currentSession.reducedMotion,
        soundEnabled: Boolean = currentSession.soundEnabled,
    ): HiddenGemsSession {
        val planets = buildDecorativePlanets(decorativeLabels)
        val initialAliens = spawnWaveAliens(wave = 1, planets = planets)
        return HiddenGemsSession(
            state = HiddenGemsState.SHUTTLE_ACTIVE,
            hp = 100,
            maxHp = 100,
            sp = 100,
            maxSp = 100,
            shieldActive = false,
            score = 0,
            wave = 1,
            planets = planets,
            aliens = initialAliens,
            bossDefeated = false,
            reducedMotion = reducedMotion,
            soundEnabled = soundEnabled,
            activeMood = QazMoodState.EXCITED,
            selectedAlienId = initialAliens.firstOrNull()?.alienId,
            selectedPlanetId = planets.firstOrNull()?.gameObjectId,
            overdriveCharge = 0,
            totalDefeatedAliens = 0,
            statusBanner = "QAZ Shuttle launched in isolated Hidden GEMS workspace! Defend ${planets.size} decorative App Planets.",
        )
    }

    fun restartMission(
        session: HiddenGemsSession,
        decorativeLabels: List<String> = session.planets.map { it.displayLabel },
    ): HiddenGemsSession = launchWorkspace(
        currentSession = session,
        decorativeLabels = decorativeLabels,
        reducedMotion = session.reducedMotion,
        soundEnabled = session.soundEnabled,
    )

    fun spawnWaveAliens(wave: Int, planets: List<GameOnlyAppPlanet>): List<GemAlienEntity> {
        val firstPlanetId = planets.firstOrNull()?.gameObjectId
        val secondPlanetId = planets.getOrNull(1)?.gameObjectId ?: firstPlanetId
        return when {
            wave <= 1 -> listOf(
                GemAlienEntity("alien_w1_1", GemAlienType.BUBBLE_FRY_SWARM, targetPlanetId = firstPlanetId),
                GemAlienEntity("alien_w1_2", GemAlienType.PRISM_RAY, targetPlanetId = secondPlanetId),
            )
            wave == 2 -> listOf(
                GemAlienEntity("alien_w2_1", GemAlienType.PRISM_RAY, targetPlanetId = firstPlanetId),
                GemAlienEntity("alien_w2_2", GemAlienType.LANTERN_DRIFTER, targetPlanetId = secondPlanetId),
            )
            else -> listOf(
                GemAlienEntity("alien_boss_crown", GemAlienType.CROWN_JELLYFISH_BOSS, targetPlanetId = firstPlanetId),
                GemAlienEntity("alien_escort_fry", GemAlienType.BUBBLE_FRY_SWARM, targetPlanetId = secondPlanetId),
            )
        }
    }

    /**
     * Simulates an alien capture strike against a target `GameOnlyAppPlanet` inside the virtual
     * Hidden GEMS arena (Tasks 183–185).
     */
    fun stepAlienCaptureStrike(
        session: HiddenGemsSession,
        targetPlanetId: String? = session.selectedPlanetId
            ?.takeIf { id -> session.planets.any { it.gameObjectId == id && !it.captured } }
            ?: session.planets.firstOrNull { !it.captured }?.gameObjectId,
    ): HiddenGemsSession {
        if (session.state != HiddenGemsState.SHUTTLE_ACTIVE && session.state != HiddenGemsState.RESCUE_MISSION) {
            return session
        }
        if (session.shieldActive) {
            return session.copy(
                shieldActive = false,
                activeMood = QazMoodState.SHIELDED,
                lastPulseTargetId = null,
                statusBanner = "Aegis Shield absorbed alien capture beam! 0 planet hits taken.",
            )
        }
        val updatedPlanets = session.planets.map { p ->
            if (p.gameObjectId == targetPlanetId) applyAlienCaptureHit(p) else p
        }
        val anyCaptured = updatedPlanets.any { it.captured }
        val nextHp = (session.hp - 6).coerceAtLeast(10)
        val nextState = if (anyCaptured) HiddenGemsState.RESCUE_MISSION else HiddenGemsState.SHUTTLE_ACTIVE
        val nextMood = when {
            anyCaptured -> QazMoodState.SURPRISED
            nextHp < 40 -> QazMoodState.FRUSTRATED
            else -> QazMoodState.NEUTRAL
        }
        return session.copy(
            state = nextState,
            hp = nextHp,
            planets = updatedPlanets,
            activeMood = nextMood,
            lastPulseTargetId = null,
            statusBanner = if (anyCaptured) {
                "RESCUE MISSION: Decorative App Planet captured (5/5 hits)! Defeat captor or Crown Boss to restore."
            } else {
                "Alien wave struck planet shield! Fire Starlight Pulse to clear sector."
            },
        )
    }

    /**
     * Fires QAZ's Starlight Shuttle pulse at the focused (or lead) alien/boss; defeating captors
     * or the Crown Jellyfish Boss rescues captured decorative planets (Tasks 185, 186, 188).
     */
    fun fireShuttlePulse(
        session: HiddenGemsSession,
        damage: Int = 3,
    ): HiddenGemsSession {
        if (session.state != HiddenGemsState.SHUTTLE_ACTIVE && session.state != HiddenGemsState.RESCUE_MISSION) {
            return session
        }
        val currentAliens = session.aliens.toMutableList()
        if (currentAliens.isEmpty()) {
            return advanceWaveOrComplete(session)
        }
        val targetIndex = session.selectedAlienId
            ?.let { id -> currentAliens.indexOfFirst { it.alienId == id } }
            ?.takeIf { it >= 0 }
            ?: 0
        val target = currentAliens[targetIndex]
        val remainingHp = (target.hp - damage.coerceAtLeast(1)).coerceAtLeast(0)
        val gainedScore: Int
        val bossJustDefeated: Boolean
        if (remainingHp == 0) {
            currentAliens.removeAt(targetIndex)
            bossJustDefeated = target.type == GemAlienType.CROWN_JELLYFISH_BOSS
            gainedScore = if (bossJustDefeated) 500 else 120
        } else {
            currentAliens[targetIndex] = target.copy(hp = remainingHp)
            bossJustDefeated = false
            gainedScore = 30
        }

        val rescuedPlanets = if (remainingHp == 0) {
            session.planets.map { p ->
                if (bossJustDefeated || p.gameObjectId == target.targetPlanetId || p.captured) {
                    p.copy(
                        captureHits = 0,
                        captured = false,
                        rescuedCount = if (p.captured) p.rescuedCount + 1 else p.rescuedCount,
                    )
                } else p
            }
        } else {
            session.planets
        }

        val nextSp = (session.sp + 10).coerceAtMost(session.maxSp)
        val nextCharge = (session.overdriveCharge + 25).coerceAtMost(100)
        val defeatedDelta = if (remainingHp == 0) 1 else 0
        val updated = session.copy(
            score = session.score + gainedScore,
            sp = nextSp,
            planets = rescuedPlanets,
            aliens = currentAliens,
            bossDefeated = session.bossDefeated || bossJustDefeated,
            activeMood = if (bossJustDefeated) QazMoodState.CELEBRATING else QazMoodState.HAPPY,
            selectedAlienId = currentAliens.firstOrNull()?.alienId,
            overdriveCharge = nextCharge,
            totalDefeatedAliens = session.totalDefeatedAliens + defeatedDelta,
            lastPulseTargetId = target.alienId,
            statusBanner = when {
                bossJustDefeated -> "Crown Jellyfish Sovereign defeated! All decorative App Planets rescued!"
                remainingHp == 0 -> "Cleared ${target.type.displayTitle}! Decorative App Planet shields restored."
                else -> "Hit ${target.type.displayTitle} (${remainingHp}/${target.maxHp} HP remaining)."
            },
        )
        return if (currentAliens.isEmpty()) advanceWaveOrComplete(updated) else updated
    }

    /**
     * Starlight Overdrive Nova: consumes 100% Overdrive Charge (free SP) OR 50 SP to deal 6 damage
     * to every active alien in the wave, repair +1 capture hit on non-captured planets, and heal +12 HP.
     */
    fun activateOverdriveNova(session: HiddenGemsSession): HiddenGemsSession {
        if (session.state != HiddenGemsState.SHUTTLE_ACTIVE && session.state != HiddenGemsState.RESCUE_MISSION) {
            return session
        }
        val usingCharge = session.overdriveCharge >= 100
        if (!usingCharge && session.sp < 50) {
            return session.copy(
                activeMood = QazMoodState.DISAPPOINTED,
                statusBanner = "Need 100% Nova Charge or 50 SP for Starlight Nova.",
            )
        }
        var defeatedCount = 0
        var bossJustDefeated = false
        val survivingAliens = session.aliens.mapNotNull { alien ->
            val rem = (alien.hp - 6).coerceAtLeast(0)
            if (rem == 0) {
                defeatedCount += 1
                if (alien.type == GemAlienType.CROWN_JELLYFISH_BOSS) bossJustDefeated = true
                null
            } else {
                alien.copy(hp = rem)
            }
        }
        val repairedPlanets = session.planets.map { p ->
            when {
                bossJustDefeated || (defeatedCount > 0 && p.captured) -> p.copy(
                    captureHits = 0,
                    captured = false,
                    rescuedCount = if (p.captured) p.rescuedCount + 1 else p.rescuedCount,
                )
                !p.captured && p.captureHits > 0 -> p.copy(captureHits = p.captureHits - 1)
                else -> p
            }
        }
        val nextHp = (session.hp + 12).coerceAtMost(session.maxHp)
        val nextSp = if (usingCharge) session.sp else (session.sp - 50).coerceAtLeast(0)
        val nextCharge = if (usingCharge) 0 else session.overdriveCharge
        val updated = session.copy(
            hp = nextHp,
            sp = nextSp,
            score = session.score + 180 + (defeatedCount * 90),
            planets = repairedPlanets,
            aliens = survivingAliens,
            bossDefeated = session.bossDefeated || bossJustDefeated,
            selectedAlienId = survivingAliens.firstOrNull()?.alienId,
            overdriveCharge = nextCharge,
            totalDefeatedAliens = session.totalDefeatedAliens + defeatedCount,
            lastPulseTargetId = session.aliens.firstOrNull()?.alienId,
            activeMood = if (bossJustDefeated) QazMoodState.CELEBRATING else QazMoodState.EXCITED,
            statusBanner = "Starlight Nova unleashed! Swept ${session.aliens.size} targets & repaired Shuttle (+12 HP).",
        )
        return if (survivingAliens.isEmpty()) advanceWaveOrComplete(updated) else updated
    }

    /**
     * Consumes 35 SP to deploy QAZ's Aegis Shield and repair 1 hit on all non-captured planets (Task 187).
     */
    fun activateAegisShield(session: HiddenGemsSession): HiddenGemsSession {
        if (session.sp < 35) {
            return session.copy(
                activeMood = QazMoodState.DISAPPOINTED,
                statusBanner = "Insufficient SP (${session.sp}/35) for Aegis Shield.",
            )
        }
        val repaired = session.planets.map { p ->
            if (!p.captured && p.captureHits > 0) p.copy(captureHits = p.captureHits - 1) else p
        }
        return session.copy(
            sp = (session.sp - 35).coerceAtLeast(0),
            shieldActive = true,
            planets = repaired,
            activeMood = QazMoodState.SHIELDED,
            statusBanner = "Aegis Shield deployed! Next alien strike is blocked and planet shields repaired +1.",
        )
    }

    private fun advanceWaveOrComplete(session: HiddenGemsSession): HiddenGemsSession {
        if (session.bossDefeated || session.wave >= 3) {
            val restoredPlanets = session.planets.map { p ->
                p.copy(
                    captureHits = 0,
                    captured = false,
                    rescuedCount = if (p.captured) p.rescuedCount + 1 else p.rescuedCount,
                )
            }
            return session.copy(
                state = HiddenGemsState.COMPLETE,
                planets = restoredPlanets,
                aliens = emptyList(),
                bossDefeated = true,
                activeMood = QazMoodState.CELEBRATING,
                statusBanner = "VICTORY! Sector cleared & all decorative App Planets restored. Real desktop shortcuts untouched.",
            )
        }
        val nextWave = session.wave + 1
        val nextAliens = spawnWaveAliens(nextWave, session.planets)
        val hasCaptured = session.planets.any { it.captured }
        return session.copy(
            state = if (hasCaptured) HiddenGemsState.RESCUE_MISSION else HiddenGemsState.SHUTTLE_ACTIVE,
            wave = nextWave,
            aliens = nextAliens,
            activeMood = QazMoodState.EXCITED,
            statusBanner = "Wave $nextWave incoming (${nextAliens.first().type.displayTitle})!",
        )
    }

    fun pauseSession(session: HiddenGemsSession): HiddenGemsSession =
        if (session.state == HiddenGemsState.SHUTTLE_ACTIVE || session.state == HiddenGemsState.RESCUE_MISSION || session.state == HiddenGemsState.HOME_BASE) {
            session.copy(
                state = HiddenGemsState.PAUSED,
                activeMood = QazMoodState.NEUTRAL,
                statusBanner = "Hidden GEMS paused. Resume anytime or Exit to return to normal QAZ desktop.",
            )
        } else session

    fun resumeSession(session: HiddenGemsSession): HiddenGemsSession =
        if (session.state == HiddenGemsState.PAUSED) {
            val anyCaptured = session.planets.any { it.captured }
            session.copy(
                state = if (anyCaptured) HiddenGemsState.RESCUE_MISSION else HiddenGemsState.SHUTTLE_ACTIVE,
                activeMood = QazMoodState.EXCITED,
                statusBanner = "Resumed Wave ${session.wave}.",
            )
        } else session

    fun exitToNormalDesktop(
        session: HiddenGemsSession,
        isStillEligible: Boolean = true,
    ): HiddenGemsSession = session.copy(
        state = if (isStillEligible) HiddenGemsState.AVAILABLE else HiddenGemsState.LOCKED,
        aliens = emptyList(),
        shieldActive = false,
        activeMood = QazMoodState.NEUTRAL,
        statusBanner = "Exited Hidden GEMS Mode cleanly. Live desktop shortcuts remain 100% unchanged.",
    )

    fun saveSession(context: Context, session: HiddenGemsSession): Result<File> = runCatching {
        val dir = File(context.applicationContext.filesDir, SESSION_DIR_NAME)
        check(dir.exists() || dir.mkdirs()) { "Cannot create hidden-gems directory." }
        val file = File(dir, SESSION_FILE_NAME)
        val planetsArr = JSONArray().apply {
            session.planets.forEach { p ->
                put(
                    JSONObject()
                        .put("gameObjectId", p.gameObjectId)
                        .put("displayLabel", p.displayLabel)
                        .put("accentColorHex", p.accentColorHex)
                        .put("captureHits", p.captureHits)
                        .put("captured", p.captured)
                        .put("rescuedCount", p.rescuedCount)
                )
            }
        }
        val root = JSONObject()
            .put("state", session.state.name)
            .put("hp", session.hp)
            .put("sp", session.sp)
            .put("shieldActive", session.shieldActive)
            .put("score", session.score)
            .put("wave", session.wave)
            .put("bossDefeated", session.bossDefeated)
            .put("activeMood", session.activeMood.id)
            .put("statusBanner", session.statusBanner)
            .put("overdriveCharge", session.overdriveCharge)
            .put("totalDefeatedAliens", session.totalDefeatedAliens)
            .put("planets", planetsArr)
        file.writeText(root.toString(2), Charsets.UTF_8)
        file
    }

    fun loadSession(context: Context): HiddenGemsSession? = runCatching {
        val file = File(File(context.applicationContext.filesDir, SESSION_DIR_NAME), SESSION_FILE_NAME)
        if (!file.isFile) return null
        val raw = file.readText(Charsets.UTF_8)
        QazUntrustedInputGuard.validateJsonDepthAndSize(raw, maxBytes = 128 * 1024, maxDepth = 8).getOrThrow()
        val root = JSONObject(raw)
        val state = HiddenGemsState.entries.firstOrNull { it.name == root.optString("state") }
            ?: HiddenGemsState.AVAILABLE
        val planetsArr = root.optJSONArray("planets") ?: JSONArray()
        val planets = buildList {
            for (i in 0 until planetsArr.length()) {
                val o = planetsArr.optJSONObject(i) ?: continue
                add(
                    GameOnlyAppPlanet(
                        gameObjectId = o.optString("gameObjectId", "gem_planet_${i + 1}"),
                        displayLabel = o.optString("displayLabel", "Planet ${i + 1}"),
                        accentColorHex = o.optLong("accentColorHex", 0xFF2EE8FFL),
                        captureHits = o.optInt("captureHits", 0).coerceIn(0, 5),
                        captured = o.optBoolean("captured", false),
                        rescuedCount = o.optInt("rescuedCount", 0),
                    )
                )
            }
        }
        val wave = root.optInt("wave", 1).coerceIn(1, 3)
        val restoredAliens = if (state == HiddenGemsState.SHUTTLE_ACTIVE || state == HiddenGemsState.RESCUE_MISSION || state == HiddenGemsState.PAUSED) {
            spawnWaveAliens(wave, planets)
        } else emptyList()
        HiddenGemsSession(
            state = state,
            hp = root.optInt("hp", 100).coerceIn(0, 100),
            sp = root.optInt("sp", 100).coerceIn(0, 100),
            shieldActive = root.optBoolean("shieldActive", false),
            score = root.optInt("score", 0),
            wave = wave,
            planets = planets,
            aliens = restoredAliens,
            bossDefeated = root.optBoolean("bossDefeated", false),
            activeMood = QazMoodState.fromIdOrDefault(root.optString("activeMood")),
            statusBanner = root.optString("statusBanner", "Restored Hidden GEMS session."),
            selectedAlienId = restoredAliens.firstOrNull()?.alienId,
            selectedPlanetId = planets.firstOrNull()?.gameObjectId,
            overdriveCharge = root.optInt("overdriveCharge", 0).coerceIn(0, 100),
            totalDefeatedAliens = root.optInt("totalDefeatedAliens", 0).coerceAtLeast(0),
        )
    }.getOrNull()
}

// ============================================================================
// PHASE 9E — QAZ BUBBLE OCARINA (Tasks 220–230)
// ============================================================================

enum class OcarinaOctave(val label: String, val semitoneShift: Int, val freqMultiplier: Float) {
    LOW("Low Octave (-1)", -12, 0.5f),
    STANDARD("Standard Octave (0)", 0, 1.0f),
    HIGH("Crystal Octave (+1)", 12, 2.0f),
}

enum class OcarinaTimbre(
    val label: String,
    val badgeText: String,
    val accentHex: Long,
) {
    CERAMIC_VESSEL("Ceramic Vessel", "Warm Clay", 0xFF2EE8FFL),
    CRYSTAL_GLASS("Crystal Glass", "Prism Bell", 0xFF39E5B6L),
    NEBULA_SYNTH("Nebula Synth", "Cosmic Lead", 0xFFB85CFFL),
    STARLIGHT_CHIME("Starlight Chime", "Celestial Harp", 0xFFFFB648L),
}

enum class OcarinaScaleMode(
    val label: String,
    val description: String,
) {
    PENTATONIC_CELESTIAL("Celestial 6", "6-hole C5–C6 pure pentatonic"),
    MAJOR_IONIAN("Ionian 8", "8-hole full C5–C6 major vessel"),
    DORIAN_MYSTIC("Mystic 8", "8-hole D5–D6 cosmic dorian"),
}

data class OcarinaBubbleHole(
    val holeId: String,
    val noteName: String,
    val solfegeLabel: String,
    val baseFreqHz: Float,
    val colorHex: Long,
)

data class OcarinaPracticeMelody(
    val id: String,
    val title: String,
    val subtitle: String,
    val notes: List<String>,
    val recommendedScale: OcarinaScaleMode = OcarinaScaleMode.PENTATONIC_CELESTIAL,
)

data class OcarinaRecordedNote(
    val holeId: String,
    val noteName: String,
    val frequencyHz: Float,
    val octave: OcarinaOctave,
    val timbre: OcarinaTimbre,
    val breathIntensity: Float,
    val durationMs: Int,
)

data class BreathControlConfig(
    val microphoneBreathEnabled: Boolean = false,
    val noiseFloorDb: Float = -42f,
    val sensitivityGain: Float = 1.0f,
    val smoothingAlpha: Float = 0.35f,
)

data class QazBubbleOcarinaState(
    val activeHoleId: String? = null,
    val activeFrequencyHz: Float = 0f,
    val octave: OcarinaOctave = OcarinaOctave.STANDARD,
    val breathConfig: BreathControlConfig = BreathControlConfig(microphoneBreathEnabled = false),
    val currentBreathIntensity: Float = 0f,
    val micPermissionGranted: Boolean = false,
    val micIndicatorVisible: Boolean = false,
    val performedNotesHistory: List<String> = emptyList(),
    val practicePhraseIndex: Int = 0,
    val rawAudioFilesPersistedCount: Int = 0,
    val statusBanner: String = "Touch-Only Mode active by default (no microphone permission required).",
    val timbre: OcarinaTimbre = OcarinaTimbre.CERAMIC_VESSEL,
    val scaleMode: OcarinaScaleMode = OcarinaScaleMode.PENTATONIC_CELESTIAL,
    val vibratoEnabled: Boolean = true,
    val sustainDurationMs: Int = 260,
    val practiceStepIndex: Int = 0,
    val practiceHits: Int = 0,
    val practiceAttempts: Int = 0,
    val practiceCompletedCount: Int = 0,
    val lastPracticeFeedback: String = "Tap the emerald target bubble to follow the melody.",
    val isRecordingPhrase: Boolean = false,
    val recordedNotes: List<OcarinaRecordedNote> = emptyList(),
    val pulseSequenceId: Int = 0,
) {
    val practiceAccuracyPercent: Int
        get() = if (practiceAttempts <= 0) 100 else ((practiceHits * 100f) / practiceAttempts).toInt().coerceIn(0, 100)
}

/**
 * Original QAZ Bubble Ocarina synthesizer & opt-in local-only breath envelope processor
 * (Phase 9E — Tasks 220–230).
 *
 * Privacy & Security Invariants:
 * - Touch-only note playing works out of the box with `microphoneBreathEnabled = false`.
 * - Microphone breath control is strictly opt-in, shows a visible indicator when active,
 *   computes only a short-lived scalar amplitude envelope (`0f..1f`) in memory, and
 *   NEVER records or writes raw audio files to disk (`rawAudioFilesPersistedCount == 0`).
 * - Phrase recording captures symbolic note metadata (`OcarinaRecordedNote`) in memory only.
 */
object QazBubbleOcarinaEngine {

    val bubbleHoles: List<OcarinaBubbleHole> = listOf(
        OcarinaBubbleHole("hole_c5", "C5", "Do · Cyan Bubble", 523.25f, 0xFF2EE8FFL),
        OcarinaBubbleHole("hole_d5", "D5", "Re · Emerald Bubble", 587.33f, 0xFF39E5B6L),
        OcarinaBubbleHole("hole_e5", "E5", "Mi · Amber Bubble", 659.25f, 0xFFFFB648L),
        OcarinaBubbleHole("hole_g5", "G5", "Sol · Magenta Bubble", 783.99f, 0xFFFF3DA5L),
        OcarinaBubbleHole("hole_a5", "A5", "La · Violet Bubble", 880.00f, 0xFFB85CFFL),
        OcarinaBubbleHole("hole_c6", "C6", "High Do · Starlight", 1046.50f, 0xFFFFD166L),
    )

    private val extraScaleHoles: List<OcarinaBubbleHole> = listOf(
        OcarinaBubbleHole("hole_f5", "F5", "Fa · Sapphire Bubble", 698.46f, 0xFF56CFE1L),
        OcarinaBubbleHole("hole_b5", "B5", "Ti · Rose Quartz", 987.77f, 0xFFFF6B9DL),
        OcarinaBubbleHole("hole_d6", "D6", "High Re · Aurora", 1174.66f, 0xFF7BF1A8L),
    )

    private val allHolesById: Map<String, OcarinaBubbleHole> =
        (bubbleHoles + extraScaleHoles).associateBy { it.holeId }

    fun holesForScale(scaleMode: OcarinaScaleMode): List<OcarinaBubbleHole> = when (scaleMode) {
        OcarinaScaleMode.PENTATONIC_CELESTIAL -> bubbleHoles
        OcarinaScaleMode.MAJOR_IONIAN -> listOfNotNull(
            allHolesById["hole_c5"],
            allHolesById["hole_d5"],
            allHolesById["hole_e5"],
            allHolesById["hole_f5"],
            allHolesById["hole_g5"],
            allHolesById["hole_a5"],
            allHolesById["hole_b5"],
            allHolesById["hole_c6"],
        )
        OcarinaScaleMode.DORIAN_MYSTIC -> listOfNotNull(
            allHolesById["hole_d5"],
            allHolesById["hole_e5"],
            allHolesById["hole_f5"],
            allHolesById["hole_g5"],
            allHolesById["hole_a5"],
            allHolesById["hole_b5"],
            allHolesById["hole_c6"],
            allHolesById["hole_d6"],
        )
    }

    val catalogMelodies: List<OcarinaPracticeMelody> = listOf(
        OcarinaPracticeMelody(
            id = "nebula_dawn",
            title = "Nebula Dawn Cadence",
            subtitle = "Rising starfield pentatonic motif",
            notes = listOf("C5", "E5", "G5", "A5", "G5"),
            recommendedScale = OcarinaScaleMode.PENTATONIC_CELESTIAL,
        ),
        OcarinaPracticeMelody(
            id = "starlight_shuttle",
            title = "Starlight Shuttle Hymn",
            subtitle = "Bright bridge departure call",
            notes = listOf("E5", "G5", "C6", "A5", "G5", "E5"),
            recommendedScale = OcarinaScaleMode.PENTATONIC_CELESTIAL,
        ),
        OcarinaPracticeMelody(
            id = "calm_sanctuary",
            title = "Calm Sanctuary Lullaby",
            subtitle = "Gentle glass vessel breath flow",
            notes = listOf("C5", "D5", "E5", "D5", "C5"),
            recommendedScale = OcarinaScaleMode.PENTATONIC_CELESTIAL,
        ),
        OcarinaPracticeMelody(
            id = "celestial_horizon",
            title = "Celestial Horizon Fanfare",
            subtitle = "8-hole Ionian ascension sequence",
            notes = listOf("C5", "E5", "F5", "G5", "B5", "C6"),
            recommendedScale = OcarinaScaleMode.MAJOR_IONIAN,
        ),
        OcarinaPracticeMelody(
            id = "aegis_rescue",
            title = "Aegis Rescue Motif",
            subtitle = "Dorian signal beacon across Hidden GEMS sector",
            notes = listOf("D5", "F5", "A5", "C6", "D6", "A5"),
            recommendedScale = OcarinaScaleMode.DORIAN_MYSTIC,
        ),
    )

    val practiceMelodies: List<Pair<String, List<String>>> =
        catalogMelodies.map { it.title to it.notes }

    fun activeMelody(state: QazBubbleOcarinaState): OcarinaPracticeMelody =
        catalogMelodies[state.practicePhraseIndex.mod(catalogMelodies.size)]

    /**
     * Triggers an ocarina bubble note directly from touch input without requiring microphone access (Task 221).
     */
    fun triggerTouchNote(
        state: QazBubbleOcarinaState,
        holeId: String,
    ): QazBubbleOcarinaState {
        val hole = allHolesById[holeId]
            ?: holesForScale(state.scaleMode).firstOrNull()
            ?: bubbleHoles.first()
        val freq = hole.baseFreqHz * state.octave.freqMultiplier
        val updatedHistory = (state.performedNotesHistory + hole.noteName).takeLast(16)
        val effectiveBreath = if (state.breathConfig.microphoneBreathEnabled && state.micPermissionGranted) {
            state.currentBreathIntensity.coerceAtLeast(0.65f)
        } else {
            0.78f
        }

        val melody = activeMelody(state)
        val notes = melody.notes
        val safeStep = state.practiceStepIndex.mod(notes.size)
        val expectedNote = notes[safeStep]
        val hitTarget = hole.noteName.equals(expectedNote, ignoreCase = true)
        val completedCycle = hitTarget && (safeStep + 1 >= notes.size)
        val nextStep = if (hitTarget) (safeStep + 1) % notes.size else safeStep
        val nextFeedback = when {
            completedCycle -> "Completed ${melody.title}! (${state.practiceHits + 1}/${state.practiceAttempts + 1} accurate)"
            hitTarget -> "Nice! Hit $expectedNote -> Next: ${notes[nextStep]}"
            else -> "Expected $expectedNote (played ${hole.noteName})"
        }

        val updatedRecorded = if (state.isRecordingPhrase) {
            (state.recordedNotes + OcarinaRecordedNote(
                holeId = hole.holeId,
                noteName = hole.noteName,
                frequencyHz = freq,
                octave = state.octave,
                timbre = state.timbre,
                breathIntensity = effectiveBreath,
                durationMs = state.sustainDurationMs.coerceIn(160, 480),
            )).takeLast(32)
        } else {
            state.recordedNotes
        }

        return state.copy(
            activeHoleId = hole.holeId,
            activeFrequencyHz = freq,
            currentBreathIntensity = effectiveBreath,
            performedNotesHistory = updatedHistory,
            rawAudioFilesPersistedCount = 0,
            practiceStepIndex = nextStep,
            practiceHits = state.practiceHits + if (hitTarget) 1 else 0,
            practiceAttempts = state.practiceAttempts + 1,
            practiceCompletedCount = state.practiceCompletedCount + if (completedCycle) 1 else 0,
            lastPracticeFeedback = nextFeedback,
            recordedNotes = updatedRecorded,
            pulseSequenceId = state.pulseSequenceId + 1,
            statusBanner = "Playing ${hole.noteName} · ${state.timbre.label} (${"%.1f".format(freq)} Hz · ${state.octave.label})",
        )
    }

    fun releaseTouchNote(state: QazBubbleOcarinaState): QazBubbleOcarinaState = state.copy(
        activeHoleId = null,
        activeFrequencyHz = 0f,
        currentBreathIntensity = if (state.breathConfig.microphoneBreathEnabled) state.currentBreathIntensity else 0f,
    )

    fun selectOctave(state: QazBubbleOcarinaState, octave: OcarinaOctave): QazBubbleOcarinaState =
        state.copy(
            octave = octave,
            statusBanner = "Switched to ${octave.label}.",
        )

    fun selectTimbre(state: QazBubbleOcarinaState, timbre: OcarinaTimbre): QazBubbleOcarinaState =
        state.copy(
            timbre = timbre,
            statusBanner = "Timbre tuned to ${timbre.label} (${timbre.badgeText}).",
        )

    fun selectScaleMode(state: QazBubbleOcarinaState, scaleMode: OcarinaScaleMode): QazBubbleOcarinaState =
        state.copy(
            scaleMode = scaleMode,
            statusBanner = "Scale set to ${scaleMode.label} (${holesForScale(scaleMode).size} holes).",
        )

    fun setVibratoEnabled(state: QazBubbleOcarinaState, enabled: Boolean): QazBubbleOcarinaState =
        state.copy(
            vibratoEnabled = enabled,
            statusBanner = if (enabled) "Gentle harmonic vibrato enabled." else "Pure steady-pitch tone enabled.",
        )

    fun setSustainDuration(state: QazBubbleOcarinaState, durationMs: Int): QazBubbleOcarinaState =
        state.copy(
            sustainDurationMs = durationMs.coerceIn(160, 480),
        )

    fun cyclePracticeMelody(state: QazBubbleOcarinaState): QazBubbleOcarinaState {
        val nextIdx = (state.practicePhraseIndex + 1) % catalogMelodies.size
        val nextMelody = catalogMelodies[nextIdx]
        return state.copy(
            practicePhraseIndex = nextIdx,
            practiceStepIndex = 0,
            scaleMode = nextMelody.recommendedScale,
            lastPracticeFeedback = "Loaded ${nextMelody.title} — tap ${nextMelody.notes.first()}",
            statusBanner = "Practice Melody: ${nextMelody.title} (${nextMelody.recommendedScale.label})",
        )
    }

    fun togglePhraseRecording(state: QazBubbleOcarinaState): QazBubbleOcarinaState {
        val nextRecording = !state.isRecordingPhrase
        return state.copy(
            isRecordingPhrase = nextRecording,
            rawAudioFilesPersistedCount = 0,
            statusBanner = if (nextRecording) {
                "Recording symbolic notes in memory only (0 raw audio files)."
            } else {
                "Captured ${state.recordedNotes.size} symbolic note(s) ready for replay."
            },
        )
    }

    fun clearRecordedPhrase(state: QazBubbleOcarinaState): QazBubbleOcarinaState =
        state.copy(
            isRecordingPhrase = false,
            recordedNotes = emptyList(),
            rawAudioFilesPersistedCount = 0,
            statusBanner = "Cleared symbolic phrase buffer (0 audio files stored).",
        )

    /**
     * Enables or disables opt-in Microphone Breath Control. If permission is denied or toggled off,
     * falls back cleanly to Touch-Only Mode (Tasks 222, 223, 226).
     */
    fun setMicrophoneBreathControl(
        state: QazBubbleOcarinaState,
        userOptIn: Boolean,
        permissionGranted: Boolean,
    ): QazBubbleOcarinaState {
        val active = userOptIn && permissionGranted
        return state.copy(
            breathConfig = state.breathConfig.copy(microphoneBreathEnabled = active),
            micPermissionGranted = permissionGranted,
            micIndicatorVisible = active,
            currentBreathIntensity = if (active) state.currentBreathIntensity else 0f,
            rawAudioFilesPersistedCount = 0,
            statusBanner = when {
                active -> "Opt-In Breath Control ACTIVE (local envelope only · 0 audio files saved)."
                userOptIn && !permissionGranted -> "Microphone permission not granted — Touch-Only Ocarina remains 100% playable."
                else -> "Touch-Only Mode active (Microphone Breath Control OFF)."
            },
        )
    }

    /**
     * Computes a short-lived scalar breath intensity (`0f..1f`) from in-memory PCM samples
     * with noise-floor gating and exponential smoothing, then immediately zeroes the buffer
     * so no raw audio is retained (Tasks 224, 225, 227).
     */
    fun computeInMemoryBreathEnvelope(
        pcmBuffer: ShortArray,
        config: BreathControlConfig,
        previousIntensity: Float = 0f,
    ): Float {
        if (!config.microphoneBreathEnabled || pcmBuffer.isEmpty()) return 0f
        var sumSquares = 0.0
        for (sample in pcmBuffer) {
            val norm = sample / 32768.0
            sumSquares += norm * norm
        }
        // Immediately wipe temporary PCM sample buffer in memory
        pcmBuffer.fill(0)

        val rms = sqrt(sumSquares / max(1, pcmBuffer.size)).toFloat()
        if (rms <= 1e-5f) return 0f
        val db = (20.0 * log10(rms.toDouble())).toFloat()
        val floor = config.noiseFloorDb.coerceIn(-70f, -15f)
        if (db <= floor) {
            val decayed = previousIntensity * (1f - config.smoothingAlpha.coerceIn(0.1f, 0.9f))
            return if (decayed < 0.03f) 0f else decayed
        }
        val normalized = ((db - floor) / (-floor)) * config.sensitivityGain.coerceIn(0.4f, 2.5f)
        val clamped = normalized.coerceIn(0f, 1f)
        val alpha = config.smoothingAlpha.coerceIn(0.1f, 0.9f)
        return (previousIntensity * (1f - alpha) + clamped * alpha).coerceIn(0f, 1f)
    }
}

// ============================================================================
// FIVE OPTIONAL PHASE 9 RESERVE ADDITIONS (ADD-01 .. ADD-05)
// ============================================================================

enum class QazWorkspaceSceneProfile(
    val id: String,
    val title: String,
    val description: String,
    val recommendedPreset: String,
    val reducedMotion: Boolean,
    val quietAudio: Boolean,
    val highContrast: Boolean,
) {
    STUDY_SANCTUARY(
        id = "study_sanctuary",
        title = "Study Sanctuary",
        description = "Calm glass contrast, quiet UI chimes, and steady Companion Orb.",
        recommendedPreset = "GLASS_MEDALLION",
        reducedMotion = true,
        quietAudio = true,
        highContrast = false,
    ),
    TERMINAL_FOCUS(
        id = "terminal_focus",
        title = "Terminal Focus",
        description = "High-legibility command workspace with crisp outline glyphs.",
        recommendedPreset = "NEON_CANVAS",
        reducedMotion = false,
        quietAudio = true,
        highContrast = true,
    ),
    ARCADE_NEBULA(
        id = "arcade_nebula",
        title = "Arcade Nebula",
        description = "Full holographic animations, tactile synth cues, and Hidden GEMS readiness.",
        recommendedPreset = "NEON_CANVAS",
        reducedMotion = false,
        quietAudio = false,
        highContrast = false,
    ),
    CALM_NIGHT(
        id = "calm_night",
        title = "Calm Night",
        description = "Low-glare ambient palette with flash suppression and zero spark particles.",
        recommendedPreset = "GLASS_MEDALLION",
        reducedMotion = true,
        quietAudio = true,
        highContrast = false,
    ),
    HIGH_CONTRAST_RESCUE(
        id = "high_contrast_rescue",
        title = "High Contrast Rescue",
        description = "Maximum border contrast, large utility badges, and zero decorative motion.",
        recommendedPreset = "RESCUE_STATUS",
        reducedMotion = true,
        quietAudio = false,
        highContrast = true,
    ),
}

data class GemLedgerAchievement(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
)

data class DesktopArrangementProposal(
    val proposalId: String,
    val summary: String,
    val groupedByCategory: Map<String, List<String>>,
    val canUndo: Boolean = true,
)

object QazBetaFeatureReserveCatalog {

    fun evaluateGemLedgerAchievements(
        versionAuditPassed: Boolean,
        orbWallBounces: Int,
        hiddenGemsRescuedPlanets: Int,
        ocarinaNotesPlayed: Int,
    ): List<GemLedgerAchievement> = listOf(
        GemLedgerAchievement(
            id = "gem_beta_1_0_verified",
            title = "Beta_Version 1.0 Pioneer",
            description = "Verified canonical Beta_Version 1.0 (versionCode 21) release integrity.",
            unlocked = versionAuditPassed,
        ),
        GemLedgerAchievement(
            id = "gem_orb_navigator",
            title = "Orbital Physics Navigator",
            description = "Guided the QAZ Companion Orb through 3+ controlled wall bounces.",
            unlocked = orbWallBounces >= 3,
        ),
        GemLedgerAchievement(
            id = "gem_planet_guardian",
            title = "Decorative Planet Guardian",
            description = "Rescued a decorative App Planet in Hidden GEMS Mode without touching real shortcuts.",
            unlocked = hiddenGemsRescuedPlanets >= 1,
        ),
        GemLedgerAchievement(
            id = "gem_bubble_harmonic",
            title = "Bubble Ocarina Harmonic",
            description = "Played 5+ notes on the QAZ Bubble Ocarina in Touch-Only or Breath Mode.",
            unlocked = ocarinaNotesPlayed >= 5,
        ),
    )

    /**
     * Generates a non-destructive preview proposal for tidying desktop shortcuts by category
     * without mutating any shortcuts unless the user explicitly applies it (ADD-05).
     */
    fun buildArrangementPreview(shortcutTitles: List<String>): DesktopArrangementProposal {
        val clean = shortcutTitles.map { it.trim() }.filter { it.isNotEmpty() }
        val grouped = clean.groupBy { title ->
            val lower = title.lowercase()
            when {
                "term" in lower || "vim" in lower || "python" in lower || "shell" in lower -> "Terminal & Dev"
                "ai" in lower || "qaz" in lower || "vera" in lower || "foundry" in lower -> "QAZ AI Foundry"
                "file" in lower || "mount" in lower || "volume" in lower -> "Storage & Files"
                else -> "Workspace Utilities"
            }
        }
        return DesktopArrangementProposal(
            proposalId = "tidy_preview_${clean.size}",
            summary = "Preview-only grouping of ${clean.size} shortcuts into ${grouped.size} semantic clusters (Undo snapshot ready).",
            groupedByCategory = grouped,
            canUndo = true,
        )
    }
}
