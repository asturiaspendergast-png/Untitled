package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qaz.core.BounceWallEdge
import com.example.qaz.core.BubblePhysicsState
import com.example.qaz.core.QazBubblePhysicsEngine
import com.example.qaz.core.SlingshotCharge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

import androidx.compose.material.icons.filled.SportsEsports
import com.example.qaz.core.BoosterAttackMode
import com.example.qaz.core.BounceDifficultyProfile

private data class ArenaAlienInvader(
    val id: Int,
    val xPx: Float,
    val yPx: Float,
    val vxPxPerSec: Float,
    val phase: Float,
    val accentHex: Long,
    val hp: Int = 1,
    val maxHp: Int = 1,
    val armorTier: Int = 0,
    val hitFlashMs: Long = 0L,
    val vaporizedMs: Long = 0L,
)

private data class ArenaLaserBeam(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorHex: Long,
    val remainingMs: Long,
    val thicknessDp: Float = 4f,
)

private fun spawnScaledAlienWave(
    profile: BounceDifficultyProfile,
    waveBase: Int,
    boundsWidthPx: Float,
    boundsHeightPx: Float,
    edgeMarginPx: Float,
): List<ArenaAlienInvader> {
    val count = profile.alienCount.coerceIn(3, 5)
    val palette = listOf(0xFF39E5B6L, 0xFFFF3DA5L, 0xFF2EE8FFL, 0xFFFFB648L, 0xFFB85CFFL)
    val baseSpeed = 62f * profile.alienSpeedMultiplier
    return List(count) { idx ->
        val fracX = (0.16f + idx * (0.68f / (count - 1).coerceAtLeast(1))).coerceIn(0.14f, 0.86f)
        val fracY = 0.14f + (idx % 3) * 0.11f
        ArenaAlienInvader(
            id = waveBase + idx,
            xPx = (boundsWidthPx * fracX).coerceIn(
                edgeMarginPx + 26f,
                (boundsWidthPx - edgeMarginPx - 26f).coerceAtLeast(edgeMarginPx + 26f),
            ),
            yPx = (boundsHeightPx * fracY).coerceIn(
                edgeMarginPx + 34f,
                (boundsHeightPx * 0.56f).coerceAtLeast(edgeMarginPx + 34f),
            ),
            vxPxPerSec = if (idx % 2 == 0) baseSpeed else -baseSpeed * 0.94f,
            phase = idx * 1.35f,
            accentHex = palette[(idx + profile.extraBounceTiers) % palette.size],
            hp = profile.alienMaxHp,
            maxHp = profile.alienMaxHp,
            armorTier = profile.extraBounceTiers,
        )
    }
}

private fun pointToSegmentDistancePx(
    px: Float,
    py: Float,
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 0.0001f) return hypot((px - x1).toDouble(), (py - y1).toDouble()).toFloat()
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = x1 + t * dx
    val projY = y1 + t * dy
    return hypot((px - projX).toDouble(), (py - projY).toDouble()).toFloat()
}

/**
 * Interactive QAZ Companion bubble arena layered over the desktop:
 * - Tap to open QAZ Companion.
 * - Lock toggle pins the bubble to its placed position (defaults to lower right).
 * - When unlocked: drag freely to reposition (flick to bounce), OR hold & pull back
 *   to stretch QAZ's icon with a 00..100 mini power meter and shoot her bouncing off screen walls.
 */
@Composable
fun QazMovableCompanionBubbleArena(
    locked: Boolean,
    savedXFrac: Float,
    savedYFrac: Float,
    onOpenCompanion: () -> Unit,
    onToggleLock: () -> Unit,
    onSavePosition: (Float, Float) -> Unit,
    onBounceImpact: (Int) -> Unit,
    modifier: Modifier = Modifier,
    mascotConfig: com.example.qaz.model.QazFloatingMascotConfig = com.example.qaz.model.QazFloatingMascotConfig(locked = locked),
    reduceMotionActive: Boolean = false,
    batterySaverActive: Boolean = false,
    onFourTapHiddenGems: () -> Unit = {},
    companionMood: com.example.qaz.companion.QazMoodState = com.example.qaz.companion.QazMoodState.NEUTRAL,
) {
    val density = LocalDensity.current
    val bubbleSizeDp = 56.dp
    val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
    val edgeMarginPx = with(density) { 14.dp.toPx() }
    val maxPullPx = with(density) { 130.dp.toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val boundsWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(bubbleSizePx + edgeMarginPx * 2)
        val boundsHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(bubbleSizePx + edgeMarginPx * 2)

        var physics by remember {
            val (initX, initY) = QazBubblePhysicsEngine.fractionToPositionPx(
                xFrac = savedXFrac,
                yFrac = savedYFrac,
                boundsWidthPx = boundsWidthPx,
                boundsHeightPx = boundsHeightPx,
                bubbleSizePx = bubbleSizePx,
                edgeMarginPx = edgeMarginPx,
            )
            mutableStateOf(BubblePhysicsState(xPx = initX, yPx = initY))
        }
        var isDragging by remember { mutableStateOf(false) }
        var isSlingshotCharging by remember { mutableStateOf(false) }
        var slingshotAnchorPx by remember { mutableStateOf(Offset.Zero) }
        var slingshotPullDelta by remember { mutableStateOf(Offset.Zero) }
        var lastFlashEdge by remember { mutableStateOf(BounceWallEdge.NONE) }
        var lastFlashTimeMs by remember { mutableLongStateOf(0L) }
        var lastLaunchPower by remember { mutableStateOf(50) }
        var activeSparks by remember { mutableStateOf<List<com.example.qaz.companion.OrbSparkParticle>>(emptyList()) }
        var lastSparkBurstAtMs by remember { mutableLongStateOf(0L) }
        var nextSparkId by remember { mutableStateOf(0) }
        var bounceChainCount by remember { mutableStateOf(0) }
        var currentRunBounces by remember { mutableStateOf(0) }
        var activeBounceProfile by remember {
            mutableStateOf(QazBubblePhysicsEngine.computeBounceDifficultyProfile(50))
        }
        var boosterCycleCount by remember { mutableStateOf(0) }
        var activeBoosterMode by remember { mutableStateOf<BoosterAttackMode?>(null) }
        var boosterRemainingMs by remember { mutableLongStateOf(0L) }
        var rotationalSweepDeg by remember { mutableStateOf(0f) }
        var rotationalShotCooldownMs by remember { mutableLongStateOf(0L) }
        var shockwaveRadiusPx by remember { mutableStateOf(0f) }
        var showGamepadOverlay by remember { mutableStateOf(false) }
        var gamepadAimVector by remember { mutableStateOf(JoystickVector()) }
        var invadingAliens by remember { mutableStateOf<List<ArenaAlienInvader>>(emptyList()) }
        var activeLaserBeams by remember { mutableStateOf<List<ArenaLaserBeam>>(emptyList()) }
        var laserFlashBannerMs by remember { mutableLongStateOf(0L) }
        var alienWaveCounter by remember { mutableStateOf(0) }
        val fourTapDetector = remember {
            com.example.qaz.companion.FourTapOrbGestureDetector(requiredTaps = 4, maxWindowMs = 1400L)
        }
        val currentOnFourTapHiddenGems by rememberUpdatedState(onFourTapHiddenGems)

        val currentLocked by rememberUpdatedState(locked)
        val currentBoundsW by rememberUpdatedState(boundsWidthPx)
        val currentBoundsH by rememberUpdatedState(boundsHeightPx)
        val currentOnSavePos by rememberUpdatedState(onSavePosition)
        val currentOnBounce by rememberUpdatedState(onBounceImpact)
        val currentMascotConfig by rememberUpdatedState(
            mascotConfig.copy(
                locked = locked,
                reduceMotionActive = reduceMotionActive,
                batterySaverActive = batterySaverActive,
            )
        )
        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                    val wasActive = isDragging || isSlingshotCharging || physics.isMoving
                    isDragging = false
                    isSlingshotCharging = false
                    slingshotPullDelta = Offset.Zero
                    if (physics.isMoving) {
                        physics = physics.copy(vxPxPerSec = 0f, vyPxPerSec = 0f, isMoving = false)
                    }
                    if (wasActive) {
                        val (fx, fy) = QazBubblePhysicsEngine.positionPxToFraction(
                            xPx = physics.xPx,
                            yPx = physics.yPx,
                            boundsWidthPx = currentBoundsW,
                            boundsHeightPx = currentBoundsH,
                            bubbleSizePx = bubbleSizePx,
                            edgeMarginPx = edgeMarginPx,
                        )
                        currentOnSavePos(fx, fy)
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        // Sync saved position when idle and not moving/dragging, or re-clamp if bounds shrunk
        LaunchedEffect(savedXFrac, savedYFrac, boundsWidthPx, boundsHeightPx, locked) {
            if (!physics.isMoving && !isDragging && !isSlingshotCharging) {
                val (nx, ny) = QazBubblePhysicsEngine.fractionToPositionPx(
                    xFrac = savedXFrac,
                    yFrac = savedYFrac,
                    boundsWidthPx = boundsWidthPx,
                    boundsHeightPx = boundsHeightPx,
                    bubbleSizePx = bubbleSizePx,
                    edgeMarginPx = edgeMarginPx,
                )
                physics = physics.copy(xPx = nx, yPx = ny)
            } else {
                val (cx, cy) = com.example.qaz.model.QazFloatingMascotController.clampToSafeBounds(
                    xPx = physics.xPx,
                    yPx = physics.yPx,
                    boundsWidthPx = boundsWidthPx,
                    boundsHeightPx = boundsHeightPx,
                    bubbleSizePx = bubbleSizePx,
                    safeMarginPx = edgeMarginPx,
                )
                if (cx != physics.xPx || cy != physics.yPx) {
                    physics = physics.copy(xPx = cx, yPx = cy)
                }
            }
        }

        // Elastic wall-bounce integration loop (damped reflection settling to rest; stops immediately under Reduced Motion / Battery Saver)
        LaunchedEffect(physics.isMoving, reduceMotionActive, batterySaverActive) {
            if (!physics.isMoving) return@LaunchedEffect
            if (reduceMotionActive || batterySaverActive) {
                activeSparks = emptyList()
                val settled = com.example.qaz.model.QazFloatingMascotController.stepDampedBounce(
                    state = physics,
                    dtSec = 0.016f,
                    boundsWidthPx = currentBoundsW,
                    boundsHeightPx = currentBoundsH,
                    bubbleSizePx = bubbleSizePx,
                    safeMarginPx = edgeMarginPx,
                    config = currentMascotConfig.copy(reduceMotionActive = true, batterySaverActive = batterySaverActive),
                )
                physics = settled
                val (fx, fy) = QazBubblePhysicsEngine.positionPxToFraction(
                    xPx = settled.xPx,
                    yPx = settled.yPx,
                    boundsWidthPx = currentBoundsW,
                    boundsHeightPx = currentBoundsH,
                    bubbleSizePx = bubbleSizePx,
                    edgeMarginPx = edgeMarginPx,
                )
                currentOnSavePos(fx, fy)
                return@LaunchedEffect
            }
            if (invadingAliens.isEmpty()) {
                alienWaveCounter += 1
                invadingAliens = spawnScaledAlienWave(
                    profile = activeBounceProfile,
                    waveBase = alienWaveCounter * 10,
                    boundsWidthPx = currentBoundsW,
                    boundsHeightPx = currentBoundsH,
                    edgeMarginPx = edgeMarginPx,
                )
            }
            var prevNanos = 0L
            while (physics.isMoving) {
                withFrameNanos { nanos ->
                    if (prevNanos != 0L) {
                        val dt = ((nanos - prevNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                        val profile = activeBounceProfile
                        val needsMoreBounces = currentRunBounces < profile.guaranteedMinBounces
                        val minCruise = if (needsMoreBounces) {
                            390f + profile.extraBounceTiers * 75f
                        } else {
                            0f
                        }
                        val next = com.example.qaz.model.QazFloatingMascotController.stepDampedBounce(
                            state = physics,
                            dtSec = dt,
                            boundsWidthPx = currentBoundsW,
                            boundsHeightPx = currentBoundsH,
                            bubbleSizePx = bubbleSizePx,
                            safeMarginPx = edgeMarginPx,
                            config = currentMascotConfig,
                            restitutionOverride = profile.restitution,
                            dragPerSecOverride = profile.dragPerSec,
                            minimumCruiseSpeedPx = minCruise,
                        )
                        val dtMs = (dt * 1000f).roundToInt().toLong().coerceAtLeast(1L)
                        val cx = next.xPx + bubbleSizePx / 2f
                        val cy = next.yPx + bubbleSizePx / 2f

                        var updatedSparks = activeSparks.mapNotNull { spark ->
                            val rem = spark.remainingMs - dtMs
                            if (rem <= 0L) null
                            else spark.copy(
                                xPx = spark.xPx + spark.vxPxPerSec * dt,
                                yPx = spark.yPx + spark.vyPxPerSec * dt,
                                remainingMs = rem,
                            )
                        }
                        var updatedLasers = activeLaserBeams.mapNotNull { beam ->
                            val rem = beam.remainingMs - dtMs
                            if (rem <= 0L) null else beam.copy(remainingMs = rem)
                        }
                        var updatedAliens = invadingAliens.mapNotNull { alien ->
                            if (alien.vaporizedMs > 0L) {
                                val nextVap = alien.vaporizedMs - dtMs
                                if (nextVap <= 0L) null else alien.copy(vaporizedMs = nextVap)
                            } else {
                                var nx = alien.xPx + alien.vxPxPerSec * dt
                                var nvx = alien.vxPxPerSec
                                val minAx = edgeMarginPx + 24f
                                val maxAx = (currentBoundsW - edgeMarginPx - 24f).coerceAtLeast(minAx + 1f)
                                if (nx <= minAx) {
                                    nx = minAx
                                    nvx = kotlin.math.abs(nvx)
                                } else if (nx >= maxAx) {
                                    nx = maxAx
                                    nvx = -kotlin.math.abs(nvx)
                                }
                                val weaveAmp = 0.50f + alien.armorTier * 0.22f
                                alien.copy(
                                    xPx = nx,
                                    yPx = (alien.yPx + sin(alien.phase + dt * 3.4f) * weaveAmp)
                                        .coerceIn(edgeMarginPx + 26f, (currentBoundsH * 0.65f).coerceAtLeast(edgeMarginPx + 32f)),
                                    vxPxPerSec = nvx,
                                    phase = alien.phase + dt * (3.5f + alien.armorTier * 0.55f),
                                    hitFlashMs = (alien.hitFlashMs - dtMs).coerceAtLeast(0L),
                                )
                            }
                        }

                        // Active Booster Attack Bubble tick (rapid 360° rotational shooting OR shockwave expansion)
                        if (boosterRemainingMs > 0L) {
                            boosterRemainingMs = (boosterRemainingMs - dtMs).coerceAtLeast(0L)
                            if (shockwaveRadiusPx > 0f) {
                                shockwaveRadiusPx += dt * 760f
                                if (shockwaveRadiusPx > currentBoundsW.coerceAtLeast(currentBoundsH) * 0.9f) {
                                    shockwaveRadiusPx = 0f
                                }
                            }
                            if (activeBoosterMode == BoosterAttackMode.ROTATIONAL_RAPID) {
                                rotationalSweepDeg = (rotationalSweepDeg + dt * 420f) % 360f
                                rotationalShotCooldownMs -= dtMs
                                if (rotationalShotCooldownMs <= 0L) {
                                    rotationalShotCooldownMs = 85L
                                    val rayLen = hypot(currentBoundsW.toDouble(), currentBoundsH.toDouble()).toFloat() * 0.72f
                                    val newRays = mutableListOf<ArenaLaserBeam>()
                                    val rayAngles = listOf(
                                        rotationalSweepDeg,
                                        (rotationalSweepDeg + 120f) % 360f,
                                        (rotationalSweepDeg + 240f) % 360f,
                                    )
                                    val rayColors = listOf(0xFFFFB648L, 0xFFFF3DA5L, 0xFF2EE8FFL)
                                    rayAngles.forEachIndexed { rIdx, deg ->
                                        val rad = Math.toRadians(deg.toDouble())
                                        val ex = cx + (cos(rad) * rayLen).toFloat()
                                        val ey = cy + (sin(rad) * rayLen).toFloat()
                                        newRays += ArenaLaserBeam(
                                            startX = cx,
                                            startY = cy,
                                            endX = ex,
                                            endY = ey,
                                            colorHex = rayColors[rIdx % rayColors.size],
                                            remainingMs = 150L,
                                            thicknessDp = 3.2f,
                                        )
                                        // Hit check along rotating beam
                                        updatedAliens = updatedAliens.map { alien ->
                                            if (alien.vaporizedMs <= 0L &&
                                                pointToSegmentDistancePx(alien.xPx, alien.yPx, cx, cy, ex, ey) <= 32f
                                            ) {
                                                val nextHp = alien.hp - 1
                                                if (nextHp <= 0) alien.copy(hp = 0, vaporizedMs = 260L, hitFlashMs = 160L)
                                                else alien.copy(hp = nextHp, hitFlashMs = 160L)
                                            } else alien
                                        }
                                    }
                                    updatedLasers = (updatedLasers + newRays).takeLast(18)
                                }
                            }
                            if (boosterRemainingMs <= 0L) {
                                activeBoosterMode = null
                                shockwaveRadiusPx = 0f
                            }
                        }

                        if (next.lastBounceEdge != BounceWallEdge.NONE) {
                            val nowMs = System.currentTimeMillis()
                            lastFlashEdge = next.lastBounceEdge
                            lastFlashTimeMs = nowMs
                            bounceChainCount += 1
                            currentRunBounces += 1

                            if (bounceChainCount >= QazBubblePhysicsEngine.BOOSTER_TRIGGER_BOUNCES) {
                                bounceChainCount = 0
                                boosterCycleCount += 1
                                val chosenMode = QazBubblePhysicsEngine.boosterModeForCycle(boosterCycleCount)
                                activeBoosterMode = chosenMode
                                boosterRemainingMs = if (chosenMode == BoosterAttackMode.ROTATIONAL_RAPID) 1900L else 1350L
                                rotationalShotCooldownMs = 0L
                                shockwaveRadiusPx = bubbleSizePx * 0.7f
                                laserFlashBannerMs = nowMs
                                currentOnBounce(100)

                                // Respawn a scaled alien wave if previously cleared so booster attacks always have targets
                                val liveTargets = updatedAliens.filter { it.vaporizedMs <= 0L }.ifEmpty {
                                    alienWaveCounter += 1
                                    val freshWave = spawnScaledAlienWave(
                                        profile = profile,
                                        waveBase = alienWaveCounter * 10,
                                        boundsWidthPx = currentBoundsW,
                                        boundsHeightPx = currentBoundsH,
                                        edgeMarginPx = edgeMarginPx,
                                    )
                                    updatedAliens = freshWave
                                    freshWave
                                }

                                if (chosenMode == BoosterAttackMode.EXTRA_LASER_BLAST) {
                                    val emitterOffset = bubbleSizePx * 0.18f
                                    val blastDamage = 2 + (profile.extraBounceTiers / 2)
                                    val newBeams = mutableListOf<ArenaLaserBeam>()
                                    val explosionSparks = mutableListOf<com.example.qaz.companion.OrbSparkParticle>()
                                    liveTargets.forEachIndexed { idx, alien ->
                                        // Overcharged twin + core extra laser blast
                                        newBeams += ArenaLaserBeam(
                                            startX = cx - emitterOffset,
                                            startY = cy - emitterOffset * 0.35f,
                                            endX = alien.xPx,
                                            endY = alien.yPx,
                                            colorHex = 0xFF2EE8FFL,
                                            remainingMs = 480L,
                                            thicknessDp = 5.5f,
                                        )
                                        newBeams += ArenaLaserBeam(
                                            startX = cx + emitterOffset,
                                            startY = cy - emitterOffset * 0.35f,
                                            endX = alien.xPx,
                                            endY = alien.yPx,
                                            colorHex = 0xFFFF3DA5L,
                                            remainingMs = 480L,
                                            thicknessDp = 5.5f,
                                        )
                                        newBeams += ArenaLaserBeam(
                                            startX = cx,
                                            startY = cy,
                                            endX = alien.xPx,
                                            endY = alien.yPx,
                                            colorHex = 0xFFFFEA00L,
                                            remainingMs = 420L,
                                            thicknessDp = 3.2f,
                                        )
                                        for (s in 0 until 6) {
                                            val ang = (s * 60.0) * Math.PI / 180.0
                                            nextSparkId += 1
                                            explosionSparks += com.example.qaz.companion.OrbSparkParticle(
                                                id = nextSparkId + idx * 10 + s,
                                                xPx = alien.xPx,
                                                yPx = alien.yPx,
                                                vxPxPerSec = (cos(ang) * 240.0).toFloat(),
                                                vyPxPerSec = (sin(ang) * 240.0).toFloat(),
                                                colorHex = if (s % 2 == 0) 0xFF2EE8FFL else 0xFFFF3DA5L,
                                                remainingMs = 360L,
                                            )
                                        }
                                    }
                                    updatedLasers = (updatedLasers + newBeams).takeLast(18)
                                    updatedSparks = (updatedSparks + explosionSparks).takeLast(24)
                                    updatedAliens = updatedAliens.map { alien ->
                                        if (alien.vaporizedMs > 0L) alien
                                        else {
                                            val remHp = alien.hp - blastDamage
                                            if (remHp <= 0) alien.copy(hp = 0, vaporizedMs = 280L, hitFlashMs = 200L)
                                            else alien.copy(hp = remHp, hitFlashMs = 200L)
                                        }
                                    }
                                } else {
                                    // Rotational rapid burst ignition sparks around booster bubble
                                    val burstSparks = (0 until 8).map { s ->
                                        val ang = (s * 45.0) * Math.PI / 180.0
                                        nextSparkId += 1
                                        com.example.qaz.companion.OrbSparkParticle(
                                            id = nextSparkId,
                                            xPx = cx,
                                            yPx = cy,
                                            vxPxPerSec = (cos(ang) * 220.0).toFloat(),
                                            vyPxPerSec = (sin(ang) * 220.0).toFloat(),
                                            colorHex = if (s % 2 == 0) 0xFFFFB648L else 0xFFFF3DA5L,
                                            remainingMs = 320L,
                                        )
                                    }
                                    updatedSparks = (updatedSparks + burstSparks).takeLast(24)
                                }
                            } else {
                                currentOnBounce(lastLaunchPower)
                                if (nowMs - lastSparkBurstAtMs >= 160L) {
                                    lastSparkBurstAtMs = nowMs
                                    val edgeHex = when (next.lastBounceEdge) {
                                        BounceWallEdge.LEFT -> 0xFF2EE8FFL
                                        BounceWallEdge.RIGHT -> 0xFFFF3DA5L
                                        BounceWallEdge.TOP -> 0xFF39E5B6L
                                        BounceWallEdge.BOTTOM -> 0xFFFFB648L
                                        BounceWallEdge.NONE -> companionMood.auraColorHex
                                    }
                                    val dirs = listOf(
                                        -140f to -140f,
                                        140f to -140f,
                                        -140f to 140f,
                                        140f to 140f,
                                    )
                                    val fresh = dirs.mapIndexed { idx, (vx, vy) ->
                                        nextSparkId += 1
                                        com.example.qaz.companion.OrbSparkParticle(
                                            id = nextSparkId + idx,
                                            xPx = cx,
                                            yPx = cy,
                                            vxPxPerSec = vx,
                                            vyPxPerSec = vy,
                                            colorHex = edgeHex,
                                            remainingMs = 260L,
                                        )
                                    }
                                    updatedSparks = (updatedSparks + fresh).takeLast(16)
                                }
                            }
                        }
                        activeSparks = updatedSparks
                        activeLaserBeams = updatedLasers
                        invadingAliens = updatedAliens
                        physics = next
                        if (!next.isMoving) {
                            activeSparks = emptyList()
                            activeLaserBeams = emptyList()
                            invadingAliens = emptyList()
                            bounceChainCount = 0
                            currentRunBounces = 0
                            activeBoosterMode = null
                            boosterRemainingMs = 0L
                            shockwaveRadiusPx = 0f
                            val (fx, fy) = QazBubblePhysicsEngine.positionPxToFraction(
                                xPx = next.xPx,
                                yPx = next.yPx,
                                boundsWidthPx = currentBoundsW,
                                boundsHeightPx = currentBoundsH,
                                bubbleSizePx = bubbleSizePx,
                                edgeMarginPx = edgeMarginPx,
                            )
                            currentOnSavePos(fx, fy)
                        }
                    }
                    prevNanos = nanos
                }
            }
        }

        LaunchedEffect(lastFlashTimeMs) {
            if (lastFlashEdge != BounceWallEdge.NONE) {
                delay(260L)
                lastFlashEdge = BounceWallEdge.NONE
            }
        }

        val charge: SlingshotCharge = remember(isSlingshotCharging, slingshotPullDelta, maxPullPx) {
            if (!isSlingshotCharging) SlingshotCharge()
            else QazBubblePhysicsEngine.calculateSlingshotCharge(
                pullDxPx = slingshotPullDelta.x,
                pullDyPx = slingshotPullDelta.y,
                maxPullPx = maxPullPx,
            )
        }

        // Wall-impact edge flash + slingshot elastic band vector overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (lastFlashEdge != BounceWallEdge.NONE && !reduceMotionActive && !batterySaverActive) {
                val strokeW = 10.dp.toPx()
                when (lastFlashEdge) {
                    BounceWallEdge.LEFT -> drawLine(QazCyan, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = strokeW)
                    BounceWallEdge.RIGHT -> drawLine(QazMagenta, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = strokeW)
                    BounceWallEdge.TOP -> drawLine(QazEmerald, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = strokeW)
                    BounceWallEdge.BOTTOM -> drawLine(QazAmber, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = strokeW)
                    BounceWallEdge.NONE -> Unit
                }
            }

            if (!reduceMotionActive && !batterySaverActive && activeSparks.isNotEmpty()) {
                val sparkRadius = 3.5.dp.toPx()
                activeSparks.forEach { spark ->
                    val alpha = (spark.remainingMs / 260f).coerceIn(0.15f, 1f)
                    drawCircle(
                        color = Color(spark.colorHex).copy(alpha = alpha),
                        radius = sparkRadius,
                        center = Offset(spark.xPx, spark.yPx),
                    )
                }
            }

            // Render invading neon alien saucers with armored shield rings & HP bars
            if (!reduceMotionActive && !batterySaverActive && invadingAliens.isNotEmpty()) {
                val rAlien = 14.dp.toPx()
                invadingAliens.forEach { alien ->
                    val alpha = if (alien.vaporizedMs > 0L) (alien.vaporizedMs / 280f).coerceIn(0.1f, 1f) else 0.96f
                    val alienColor = if (alien.hitFlashMs > 0L) Color.White else Color(alien.accentHex)
                    val c = Offset(alien.xPx, alien.yPx)
                    // Outer neon shield aura (scales with armor tier)
                    drawCircle(
                        color = alienColor.copy(alpha = alpha * 0.28f),
                        radius = rAlien * (1.45f + alien.armorTier * 0.10f),
                        center = c,
                    )
                    if (alien.armorTier >= 1) {
                        drawCircle(
                            color = QazAmber.copy(alpha = alpha * 0.72f),
                            radius = rAlien * 1.28f,
                            center = c,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = (1.5f + alien.armorTier * 0.35f).dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
                            ),
                        )
                    }
                    // Saucer dome & hull
                    drawCircle(
                        color = Color(0xFF0B1020).copy(alpha = alpha),
                        radius = rAlien,
                        center = c,
                    )
                    drawCircle(
                        color = alienColor.copy(alpha = alpha),
                        radius = rAlien,
                        center = c,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                    )
                    // Glowing alien twin eyes
                    drawCircle(
                        color = Color(0xFFFFEA00).copy(alpha = alpha),
                        radius = 2.6.dp.toPx(),
                        center = Offset(c.x - 4.5.dp.toPx(), c.y - 1.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0xFFFFEA00).copy(alpha = alpha),
                        radius = 2.6.dp.toPx(),
                        center = Offset(c.x + 4.5.dp.toPx(), c.y - 1.dp.toPx()),
                    )
                    // Mini HP bar above armored aliens
                    if (alien.maxHp > 1 && alien.vaporizedMs <= 0L) {
                        val barW = 28.dp.toPx()
                        val barH = 3.5.dp.toPx()
                        val left = c.x - barW / 2f
                        val top = c.y - rAlien - 8.dp.toPx()
                        val hpFrac = (alien.hp.toFloat() / alien.maxHp.toFloat()).coerceIn(0f, 1f)
                        drawRect(
                            color = Color(0xFF141B2D).copy(alpha = 0.9f),
                            topLeft = Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(barW, barH),
                        )
                        drawRect(
                            color = if (hpFrac > 0.5f) QazEmerald else QazCoral,
                            topLeft = Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(barW * hpFrac, barH),
                        )
                    }
                }
            }

            // Render Booster Attack Bubble glowing aura & shockwave around QAZ every 4 bounces
            if (!reduceMotionActive && !batterySaverActive && activeBoosterMode != null && boosterRemainingMs > 0L) {
                val center = Offset(physics.xPx + bubbleSizePx / 2f, physics.yPx + bubbleSizePx / 2f)
                val boosterColor = if (activeBoosterMode == BoosterAttackMode.ROTATIONAL_RAPID) QazAmber else QazCyan
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            boosterColor.copy(alpha = 0.52f),
                            QazMagenta.copy(alpha = 0.25f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = bubbleSizePx * 1.15f,
                    ),
                    radius = bubbleSizePx * 1.15f,
                    center = center,
                )
                drawCircle(
                    color = boosterColor.copy(alpha = 0.92f),
                    radius = bubbleSizePx * 0.78f,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), rotationalSweepDeg),
                    ),
                )
                if (shockwaveRadiusPx > 0f) {
                    drawCircle(
                        color = boosterColor.copy(alpha = 0.45f),
                        radius = shockwaveRadiusPx,
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
                    )
                }
            }

            // Render neon lasers (360° rapid rotational shots or extra laser blast)
            if (!reduceMotionActive && !batterySaverActive && activeLaserBeams.isNotEmpty()) {
                activeLaserBeams.forEach { beam ->
                    val alpha = (beam.remainingMs / 480f).coerceIn(0.15f, 1f)
                    val beamColor = Color(beam.colorHex)
                    val start = Offset(beam.startX, beam.startY)
                    val end = Offset(beam.endX, beam.endY)
                    drawLine(
                        color = beamColor.copy(alpha = alpha * 0.45f),
                        start = start,
                        end = end,
                        strokeWidth = (beam.thicknessDp * 2.1f).dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = beamColor.copy(alpha = alpha),
                        start = start,
                        end = end,
                        strokeWidth = beam.thicknessDp.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White.copy(alpha = alpha * 0.92f),
                        start = start,
                        end = end,
                        strokeWidth = (beam.thicknessDp * 0.4f).dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            if (isSlingshotCharging && charge.pullDistancePx >= 6f) {
                val half = bubbleSizePx / 2f
                val anchorCenter = Offset(slingshotAnchorPx.x + half, slingshotAnchorPx.y + half)
                val pulledCenter = anchorCenter + slingshotPullDelta
                val meterColor = when {
                    charge.powerPercent >= 75 -> QazCoral
                    charge.powerPercent >= 40 -> QazAmber
                    else -> QazCyan
                }
                drawLine(
                    color = meterColor.copy(alpha = 0.9f),
                    start = anchorCenter,
                    end = pulledCenter,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = meterColor.copy(alpha = 0.5f),
                    radius = 10.dp.toPx(),
                    center = anchorCenter,
                )
            }
        }

        // Visual position (follows pullback during slingshot charge)
        val drawX = if (isSlingshotCharging) {
            (slingshotAnchorPx.x + slingshotPullDelta.x).coerceIn(0f, (boundsWidthPx - bubbleSizePx).coerceAtLeast(0f))
        } else {
            physics.xPx
        }
        val drawY = if (isSlingshotCharging) {
            (slingshotAnchorPx.y + slingshotPullDelta.y).coerceIn(0f, (boundsHeightPx - bubbleSizePx).coerceAtLeast(0f))
        } else {
            physics.yPx
        }

        // Density-safe 00..100 Power Meter + Tier/Bounce/Booster HUD
        val showMeter = isSlingshotCharging || (physics.isMoving && !reduceMotionActive && !batterySaverActive)
        if (showMeter) {
            val previewProfile = remember(charge.powerPercent) {
                QazBubblePhysicsEngine.computeBounceDifficultyProfile(charge.powerPercent)
            }
            val boosterActive = activeBoosterMode != null && boosterRemainingMs > 0L
            val meterColor = when {
                isSlingshotCharging && charge.powerPercent >= 75 -> QazCoral
                isSlingshotCharging && charge.powerPercent >= 40 -> QazAmber
                isSlingshotCharging -> QazCyan
                boosterActive && activeBoosterMode == BoosterAttackMode.ROTATIONAL_RAPID -> QazAmber
                boosterActive -> QazMagenta
                else -> QazCyan
            }
            val meterWidthPx = with(density) { 142.dp.toPx() }
            val meterHeightPx = with(density) { 44.dp.toPx() }
            val marginPx = with(density) { 10.dp.toPx() }
            val meterX = (drawX + (bubbleSizePx - meterWidthPx) / 2f)
                .coerceIn(marginPx, (boundsWidthPx - meterWidthPx - marginPx).coerceAtLeast(marginPx))
            val aboveY = drawY - meterHeightPx - with(density) { 8.dp.toPx() }
            val belowY = drawY + bubbleSizePx + with(density) { 8.dp.toPx() }
            val meterY = if (aboveY >= marginPx) aboveY else belowY.coerceAtMost((boundsHeightPx - meterHeightPx - marginPx).coerceAtLeast(marginPx))
            val fillFrac = if (isSlingshotCharging) {
                (charge.powerPercent / 100f).coerceIn(0f, 1f)
            } else if (boosterActive) {
                1f
            } else {
                (bounceChainCount / 4f).coerceIn(0f, 1f)
            }
            Surface(
                color = QazTerminalBg.copy(alpha = 0.94f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, meterColor),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .offset { IntOffset(meterX.roundToInt(), meterY.roundToInt()) }
                    .testTag("qaz_bubble_power_meter"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = when {
                            isSlingshotCharging -> "PWR ${charge.formattedMeter} · +${previewProfile.extraBounceTiers}T"
                            boosterActive -> activeBoosterMode?.hudLabel ?: "BOOSTER!"
                            else -> "BNC $currentRunBounces · BST $bounceChainCount/4"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                        ),
                        color = meterColor,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(Color(0xFF1D273B))
                            drawRect(
                                color = meterColor,
                                size = size.copy(width = size.width * fillFrac),
                            )
                        }
                    }
                }
            }
        }

        // Movable & Stretchable QAZ Coin + Lock Badge
        Box(
            modifier = Modifier
                .offset { IntOffset(drawX.roundToInt(), drawY.roundToInt()) },
        ) {
            val orbContext = LocalContext.current
            val orbAppearance by com.example.qaz.modular.QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
            val orbStyleBitmap = remember(orbAppearance.selectedMascotStyleAssetId) {
                com.example.qaz.modular.QazIconAtlasPackCoordinator.decodeCroppedIconById(
                    context = orbContext,
                    assetId = orbAppearance.selectedMascotStyleAssetId,
                    outputSizePx = 128,
                )
            }
            Surface(
                color = QazTerminalBg.copy(alpha = 0.88f),
                shape = CircleShape,
                border = BorderStroke(
                    width = if (isSlingshotCharging) 2.5.dp else 2.dp,
                    brush = Brush.linearGradient(
                        if (isSlingshotCharging) listOf(QazAmber, QazCoral)
                        else listOf(Color(companionMood.auraColorHex), QazMagenta),
                    ),
                ),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(bubbleSizeDp)
                    .graphicsLayer {
                        if (isSlingshotCharging && charge.pullDistancePx >= 4f) {
                            rotationZ = charge.aimAngleDeg
                            scaleX = charge.stretchScaleX
                            scaleY = charge.stretchScaleY
                        }
                    }
                    .clip(CircleShape)
                    .clickable {
                        if (!isDragging && !isSlingshotCharging) {
                            if (physics.isMoving) {
                                physics = physics.copy(vxPxPerSec = 0f, vyPxPerSec = 0f, isMoving = false)
                            }
                            val triggered = fourTapDetector.recordTap(System.currentTimeMillis())
                            if (triggered) {
                                currentOnFourTapHiddenGems()
                            } else {
                                onOpenCompanion()
                            }
                        }
                    }
                    .pointerInput(currentLocked, currentBoundsW, currentBoundsH) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (physics.isMoving) {
                                physics = physics.copy(vxPxPerSec = 0f, vyPxPerSec = 0f, isMoving = false)
                            }
                            if (currentLocked) return@awaitEachGesture

                            val downUptimeMs = down.uptimeMillis
                            val startX = physics.xPx
                            val startY = physics.yPx
                            var totalDrag = Offset.Zero
                            var modeDecided = false
                            var longHoldSlingshot = false
                            var dragMoving = false
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    // Pointer released
                                    if (longHoldSlingshot) {
                                        fourTapDetector.reset()
                                        val releaseCharge = QazBubblePhysicsEngine.calculateSlingshotCharge(
                                            pullDxPx = slingshotPullDelta.x,
                                            pullDyPx = slingshotPullDelta.y,
                                            maxPullPx = maxPullPx,
                                        )
                                        isSlingshotCharging = false
                                        slingshotPullDelta = Offset.Zero
                                        if (releaseCharge.powerPercent > 0) {
                                            lastLaunchPower = releaseCharge.powerPercent
                                            activeBounceProfile = QazBubblePhysicsEngine.computeBounceDifficultyProfile(releaseCharge.powerPercent)
                                            currentRunBounces = 0
                                            bounceChainCount = 0
                                            boosterCycleCount = 0
                                            activeBoosterMode = null
                                            boosterRemainingMs = 0L
                                            invadingAliens = emptyList()
                                            currentOnBounce(releaseCharge.powerPercent)
                                            physics = BubblePhysicsState(
                                                xPx = startX,
                                                yPx = startY,
                                                vxPxPerSec = releaseCharge.launchVxPxPerSec,
                                                vyPxPerSec = releaseCharge.launchVyPxPerSec,
                                                wallBounces = physics.wallBounces,
                                                isMoving = true,
                                            )
                                        }
                                    } else if (dragMoving) {
                                        fourTapDetector.reset()
                                        isDragging = false
                                        val vel = velocityTracker.calculateVelocity()
                                        val speed = hypot(vel.x.toDouble(), vel.y.toDouble()).toFloat()
                                        if (speed > 260f) {
                                            val flickPower = ((speed / 2400f) * 100f).roundToInt().coerceIn(10, 100)
                                            lastLaunchPower = flickPower
                                            activeBounceProfile = QazBubblePhysicsEngine.computeBounceDifficultyProfile(flickPower)
                                            currentRunBounces = 0
                                            bounceChainCount = 0
                                            boosterCycleCount = 0
                                            activeBoosterMode = null
                                            boosterRemainingMs = 0L
                                            invadingAliens = emptyList()
                                            physics = physics.copy(
                                                vxPxPerSec = vel.x.coerceIn(-2400f, 2400f),
                                                vyPxPerSec = vel.y.coerceIn(-2400f, 2400f),
                                                isMoving = true,
                                            )
                                        } else {
                                            val (fx, fy) = QazBubblePhysicsEngine.positionPxToFraction(
                                                xPx = physics.xPx,
                                                yPx = physics.yPx,
                                                boundsWidthPx = currentBoundsW,
                                                boundsHeightPx = currentBoundsH,
                                                bubbleSizePx = bubbleSizePx,
                                                edgeMarginPx = edgeMarginPx,
                                            )
                                            currentOnSavePos(fx, fy)
                                        }
                                    }
                                    break
                                }

                                val delta = change.position - change.previousPosition
                                totalDrag += delta
                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                if (!modeDecided) {
                                    val movedDist = hypot(totalDrag.x.toDouble(), totalDrag.y.toDouble()).toFloat()
                                    val heldMs = change.uptimeMillis - downUptimeMs
                                    if (heldMs >= 240L) {
                                        modeDecided = true
                                        longHoldSlingshot = true
                                        isSlingshotCharging = true
                                        slingshotAnchorPx = Offset(startX, startY)
                                        slingshotPullDelta = if (movedDist > maxPullPx && movedDist > 0f) {
                                            Offset(totalDrag.x * (maxPullPx / movedDist), totalDrag.y * (maxPullPx / movedDist))
                                        } else totalDrag
                                        physics = physics.copy(isMoving = false, vxPxPerSec = 0f, vyPxPerSec = 0f)
                                        change.consume()
                                    } else if (movedDist > touchSlop) {
                                        modeDecided = true
                                        dragMoving = true
                                        isDragging = true
                                        physics = physics.copy(isMoving = false, vxPxPerSec = 0f, vyPxPerSec = 0f)
                                        change.consume()
                                    }
                                } else {
                                    change.consume()
                                    if (longHoldSlingshot) {
                                        val nextPull = slingshotPullDelta + delta
                                        val d = hypot(nextPull.x.toDouble(), nextPull.y.toDouble()).toFloat()
                                        slingshotPullDelta = if (d > maxPullPx) {
                                            Offset(nextPull.x * (maxPullPx / d), nextPull.y * (maxPullPx / d))
                                        } else nextPull
                                    } else if (dragMoving) {
                                        val minX = edgeMarginPx
                                        val minY = edgeMarginPx
                                        val maxX = (currentBoundsW - bubbleSizePx - edgeMarginPx).coerceAtLeast(minX)
                                        val maxY = (currentBoundsH - bubbleSizePx - edgeMarginPx).coerceAtLeast(minY)
                                        physics = physics.copy(
                                            xPx = (physics.xPx + delta.x).coerceIn(minX, maxX),
                                            yPx = (physics.yPx + delta.y).coerceIn(minY, maxY),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    .testTag("qaz_companion_fab"),
            ) {
                val orbDesc = if (locked) {
                    "Open QAZ Companion (${orbAppearance.selectedMascotStyleName}, Locked)"
                } else {
                    "Open QAZ Companion (${orbAppearance.selectedMascotStyleName}, Drag or Hold & Pull to Shoot)"
                }
                if (orbStyleBitmap != null) {
                    Image(
                        bitmap = orbStyleBitmap.asImageBitmap(),
                        contentDescription = orbDesc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .graphicsLayer {
                                if (isSlingshotCharging && charge.pullDistancePx >= 4f) {
                                    rotationZ = -charge.aimAngleDeg
                                }
                            }
                            .clip(CircleShape),
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.qaz_companion_avatar),
                        contentDescription = orbDesc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .graphicsLayer {
                                if (isSlingshotCharging && charge.pullDistancePx >= 4f) {
                                    rotationZ = -charge.aimAngleDeg
                                }
                            }
                            .clip(CircleShape),
                    )
                }
            }

            // Lock / Unlock Pin Pill (48dp touch area wrapping compact 24dp badge)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-16).dp, y = 10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleLock)
                    .testTag("qaz_bubble_lock_toggle"),
            ) {
                Surface(
                    color = if (locked) QazAmber.copy(alpha = 0.94f) else QazSurface.copy(alpha = 0.94f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (locked) QazAmber else QazCyan.copy(alpha = 0.85f)),
                    modifier = Modifier.size(24.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = if (locked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = if (locked) "Unlock QAZ bubble" else "Lock QAZ bubble",
                            tint = if (locked) Color(0xFF0A0F1A) else QazCyan,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            // Touchscreen Gamepad Toggle Pill (48dp touch area on bottom-end of orb)
            if (!locked) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 16.dp, y = 10.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { showGamepadOverlay = !showGamepadOverlay }
                        .testTag("qaz_bubble_gamepad_toggle"),
                ) {
                    Surface(
                        color = if (showGamepadOverlay) QazMagenta.copy(alpha = 0.94f) else QazSurface.copy(alpha = 0.94f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (showGamepadOverlay) QazMagenta else QazCyan.copy(alpha = 0.85f)),
                        modifier = Modifier.size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = if (showGamepadOverlay) "Hide Arena Joystick Controller" else "Show Arena Joystick Controller",
                                tint = if (showGamepadOverlay) Color(0xFF0A0F1A) else QazMagenta,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            // Graphical Phase 9C Mood Jewel Pip (top-right edge; no ASCII text or HP/SP clutter outside arcade)
            Surface(
                color = QazTerminalBg.copy(alpha = 0.94f),
                shape = CircleShape,
                border = BorderStroke(1.5.dp, Color(companionMood.auraColorHex)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(16.dp)
                    .testTag("qaz_bubble_mood_pip"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.size(8.dp)) {
                        drawCircle(color = Color(companionMood.auraColorHex))
                    }
                }
            }
        }

        // Optional Touchscreen Analog Joystick Controller for launching & steering QAZ in the Bubble Arena
        if (showGamepadOverlay && !locked) {
            QazTouchGamepadController(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 72.dp),
                title = "QAZ BOUNCE ARENA · T+${activeBounceProfile.extraBounceTiers} (${activeBounceProfile.threatLabel})",
                labelA = "LAUNCH",
                labelB = "STOP",
                labelX = "360°",
                labelY = "LASER",
                accentPrimary = QazCyan,
                accentSecondary = QazMagenta,
                onVectorChanged = { vec -> gamepadAimVector = vec },
                onActionA = {
                    val dirX = if (gamepadAimVector.magnitude > 0.2f) gamepadAimVector.dx else -0.7f
                    val dirY = if (gamepadAimVector.magnitude > 0.2f) gamepadAimVector.dy else -0.7f
                    val pwr = (35 + (gamepadAimVector.magnitude * 65f).roundToInt()).coerceIn(35, 100)
                    lastLaunchPower = pwr
                    activeBounceProfile = QazBubblePhysicsEngine.computeBounceDifficultyProfile(pwr)
                    currentRunBounces = 0
                    bounceChainCount = 0
                    invadingAliens = emptyList()
                    val speed = QazBubblePhysicsEngine.MIN_LAUNCH_SPEED_PX +
                        (QazBubblePhysicsEngine.MAX_LAUNCH_SPEED_PX - QazBubblePhysicsEngine.MIN_LAUNCH_SPEED_PX) * (pwr / 100f)
                    physics = physics.copy(
                        vxPxPerSec = dirX * speed,
                        vyPxPerSec = dirY * speed,
                        isMoving = true,
                    )
                },
                onActionB = {
                    physics = physics.copy(vxPxPerSec = 0f, vyPxPerSec = 0f, isMoving = false)
                },
                onActionX = {
                    activeBoosterMode = BoosterAttackMode.ROTATIONAL_RAPID
                    boosterRemainingMs = 1900L
                    rotationalShotCooldownMs = 0L
                    shockwaveRadiusPx = bubbleSizePx * 0.7f
                    if (!physics.isMoving) {
                        physics = physics.copy(vxPxPerSec = 520f, vyPxPerSec = -480f, isMoving = true)
                    }
                },
                onActionY = {
                    activeBoosterMode = BoosterAttackMode.EXTRA_LASER_BLAST
                    boosterRemainingMs = 1350L
                    shockwaveRadiusPx = bubbleSizePx * 0.7f
                    bounceChainCount = 3
                    if (!physics.isMoving) {
                        physics = physics.copy(vxPxPerSec = -560f, vyPxPerSec = -520f, isMoving = true)
                    }
                },
            )
        }
    }
}
