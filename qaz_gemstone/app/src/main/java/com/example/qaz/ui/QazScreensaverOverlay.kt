package com.example.qaz.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.example.BuildConfig
import com.example.R
import com.example.qaz.core.BounceWallEdge
import com.example.qaz.core.BubblePhysicsState
import com.example.qaz.core.QazBubblePhysicsEngine
import com.example.qaz.core.SlingshotCharge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Full-screen Android-style Build/Kernel Easter Egg Screensaver Arena.
 * Features perpetual 4-wall bouncing, direct slingshot pullback with live 00..100 power meter,
 * digital clock, wall bounce counter, and edge neon impact flashes.
 */
@Composable
fun QazScreensaverOverlay(
    onExit: () -> Unit,
    onBounceImpact: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler { onExit() }

    val density = LocalDensity.current
    val bubbleSizeDp = 76.dp
    val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
    val edgeMarginPx = with(density) { 12.dp.toPx() }
    val maxPullPx = with(density) { 170.dp.toPx() }

    var clockText by remember {
        mutableStateOf(SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()))
    }
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
        while (true) {
            clockText = formatter.format(Date())
            delay(1000L)
        }
    }

    val kernelVersion = remember {
        val osVer = System.getProperty("os.version") ?: "6.1-qaz"
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        "Linux $osVer · $abi"
    }

    Surface(
        color = Color(0xFF040711),
        modifier = modifier
            .fillMaxSize()
            .testTag("qaz_screensaver_overlay"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boundsWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(bubbleSizePx + edgeMarginPx * 2)
            val boundsHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(bubbleSizePx + edgeMarginPx * 2)

            var paused by remember { mutableStateOf(false) }
            var physics by remember {
                mutableStateOf(
                    BubblePhysicsState(
                        xPx = ((boundsWidthPx - bubbleSizePx) * 0.5f).coerceAtLeast(edgeMarginPx),
                        yPx = ((boundsHeightPx - bubbleSizePx) * 0.5f).coerceAtLeast(edgeMarginPx),
                        vxPxPerSec = 380f,
                        vyPxPerSec = -310f,
                        wallBounces = 0,
                        isMoving = true,
                    ),
                )
            }
            var isCharging by remember { mutableStateOf(false) }
            var anchorPx by remember { mutableStateOf(Offset.Zero) }
            var pullDelta by remember { mutableStateOf(Offset.Zero) }
            var lastFlashEdge by remember { mutableStateOf(BounceWallEdge.NONE) }
            var lastFlashTimeMs by remember { mutableLongStateOf(0L) }
            var activePower by remember { mutableIntStateOf(24) }

            val currentBoundsW by rememberUpdatedState(boundsWidthPx)
            val currentBoundsH by rememberUpdatedState(boundsHeightPx)
            val currentPaused by rememberUpdatedState(paused)
            val currentOnBounce by rememberUpdatedState(onBounceImpact)
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                        paused = true
                        isCharging = false
                        pullDelta = Offset.Zero
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(boundsWidthPx, boundsHeightPx) {
                val maxX = (boundsWidthPx - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                val maxY = (boundsHeightPx - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                val cx = physics.xPx.coerceIn(edgeMarginPx, maxX)
                val cy = physics.yPx.coerceIn(edgeMarginPx, maxY)
                if (cx != physics.xPx || cy != physics.yPx) {
                    physics = physics.copy(xPx = cx, yPx = cy)
                }
            }

            LaunchedEffect(paused, isCharging) {
                if (paused || isCharging) return@LaunchedEffect
                var prevNanos = 0L
                while (!currentPaused && !isCharging) {
                    withFrameNanos { nanos ->
                        if (prevNanos != 0L) {
                            val dt = (nanos - prevNanos) / 1_000_000_000f
                            val next = QazBubblePhysicsEngine.stepBouncePhysics(
                                state = physics,
                                dtSec = dt,
                                boundsWidthPx = currentBoundsW,
                                boundsHeightPx = currentBoundsH,
                                bubbleSizePx = bubbleSizePx,
                                edgeMarginPx = edgeMarginPx,
                                perpetualScreensaver = true,
                            )
                            if (next.lastBounceEdge != BounceWallEdge.NONE) {
                                lastFlashEdge = next.lastBounceEdge
                                lastFlashTimeMs = System.currentTimeMillis()
                                currentOnBounce(activePower)
                            }
                            physics = next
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

            val charge: SlingshotCharge = remember(isCharging, pullDelta, maxPullPx) {
                if (!isCharging) SlingshotCharge()
                else QazBubblePhysicsEngine.calculateSlingshotCharge(
                    pullDxPx = pullDelta.x,
                    pullDyPx = pullDelta.y,
                    maxPullPx = maxPullPx,
                )
            }
            val displayedPower = if (isCharging) charge.powerPercent else activePower
            val formattedPower = "%02d".format(displayedPower.coerceIn(0, 100))
            val speedPxPerSec = hypot(physics.vxPxPerSec.toDouble(), physics.vyPxPerSec.toDouble()).roundToInt()

            // Cosmic background grid + neon wall flashes + slingshot aim vector
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bgBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0E1B33), Color(0xFF050814)),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * 0.75f,
                )
                drawRect(brush = bgBrush)

                // Subtle starfield / grid lines
                val step = 72.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(
                        color = QazCyan.copy(alpha = 0.05f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = QazMagenta.copy(alpha = 0.05f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    y += step
                }

                // Neon wall flash on bounce
                if (lastFlashEdge != BounceWallEdge.NONE) {
                    val strokeW = 12.dp.toPx()
                    when (lastFlashEdge) {
                        BounceWallEdge.LEFT -> drawLine(QazCyan, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = strokeW)
                        BounceWallEdge.RIGHT -> drawLine(QazMagenta, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = strokeW)
                        BounceWallEdge.TOP -> drawLine(QazEmerald, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = strokeW)
                        BounceWallEdge.BOTTOM -> drawLine(QazAmber, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = strokeW)
                        BounceWallEdge.NONE -> Unit
                    }
                }

                // Slingshot band + dashed launch preview
                if (isCharging && charge.pullDistancePx >= 6f) {
                    val half = bubbleSizePx / 2f
                    val anchorCenter = Offset(anchorPx.x + half, anchorPx.y + half)
                    val pulledCenter = anchorCenter + pullDelta
                    val meterColor = when {
                        charge.powerPercent >= 75 -> QazCoral
                        charge.powerPercent >= 40 -> QazAmber
                        else -> QazCyan
                    }
                    drawLine(
                        color = meterColor.copy(alpha = 0.92f),
                        start = anchorCenter,
                        end = pulledCenter,
                        strokeWidth = 5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = meterColor.copy(alpha = 0.45f),
                        radius = 12.dp.toPx(),
                        center = anchorCenter,
                    )
                    val aimEnd = Offset(
                        anchorCenter.x - pullDelta.x * 2.1f,
                        anchorCenter.y - pullDelta.y * 2.1f,
                    )
                    drawLine(
                        color = QazEmerald.copy(alpha = 0.85f),
                        start = anchorCenter,
                        end = aimEnd,
                        strokeWidth = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                    )
                }
            }

            // Center-top ambient clock & Easter Egg Build/Kernel badge
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 18.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = QazCyan.copy(alpha = 0.9f),
                )
                Surface(
                    color = QazSurface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, QazBorder),
                ) {
                    Text(
                        text = "QAZ-GEMSTONE ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · $kernelVersion",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                Text(
                    text = "Grab & pull QAZ back to charge 00–100 and launch wall-bounces",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                )
            }

            val drawX = if (isCharging) {
                (anchorPx.x + pullDelta.x).coerceIn(0f, (boundsWidthPx - bubbleSizePx).coerceAtLeast(0f))
            } else {
                physics.xPx
            }
            val drawY = if (isCharging) {
                (anchorPx.y + pullDelta.y).coerceIn(0f, (boundsHeightPx - bubbleSizePx).coerceAtLeast(0f))
            } else {
                physics.yPx
            }

            // Floating mini 00..100 power meter directly above bubble while stretching
            if (isCharging) {
                val meterColor = when {
                    charge.powerPercent >= 75 -> QazCoral
                    charge.powerPercent >= 40 -> QazAmber
                    else -> QazCyan
                }
                val meterX = (drawX - 8f).coerceIn(8f, (boundsWidthPx - 140f).coerceAtLeast(8f))
                val meterY = (drawY - with(density) { 44.dp.toPx() }).coerceAtLeast(8f)
                Surface(
                    color = QazTerminalBg.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, meterColor),
                    shadowElevation = 6.dp,
                    modifier = Modifier.offset { IntOffset(meterX.roundToInt(), meterY.roundToInt()) },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "PWR ${charge.formattedMeter}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                            ),
                            color = meterColor,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Box(
                            modifier = Modifier
                                .width(68.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(Color(0xFF1D273B))
                                drawRect(
                                    color = meterColor,
                                    size = size.copy(width = size.width * (charge.powerPercent / 100f)),
                                )
                            }
                        }
                    }
                }
            }

            // Stretchable / Slingshot QAZ Bubble
            Surface(
                color = QazTerminalBg.copy(alpha = 0.92f),
                shape = CircleShape,
                border = BorderStroke(
                    width = if (isCharging) 3.dp else 2.5.dp,
                    brush = Brush.linearGradient(
                        if (isCharging) listOf(QazAmber, QazCoral)
                        else listOf(QazCyan, QazMagenta),
                    ),
                ),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .offset { IntOffset(drawX.roundToInt(), drawY.roundToInt()) }
                    .size(bubbleSizeDp)
                    .graphicsLayer {
                        if (isCharging && charge.pullDistancePx >= 4f) {
                            rotationZ = charge.aimAngleDeg
                            scaleX = charge.stretchScaleX
                            scaleY = charge.stretchScaleY
                        }
                    }
                    .clip(CircleShape)
                    .pointerInput(currentBoundsW, currentBoundsH) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startX = physics.xPx
                            val startY = physics.yPx
                            anchorPx = Offset(startX, startY)
                            pullDelta = Offset.Zero
                            isCharging = true
                            physics = physics.copy(vxPxPerSec = 0f, vyPxPerSec = 0f)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    val releaseCharge = QazBubblePhysicsEngine.calculateSlingshotCharge(
                                        pullDxPx = pullDelta.x,
                                        pullDyPx = pullDelta.y,
                                        maxPullPx = maxPullPx,
                                    )
                                    isCharging = false
                                    pullDelta = Offset.Zero
                                    if (releaseCharge.powerPercent > 0) {
                                        activePower = releaseCharge.powerPercent
                                        paused = false
                                        currentOnBounce(releaseCharge.powerPercent)
                                        physics = BubblePhysicsState(
                                            xPx = startX,
                                            yPx = startY,
                                            vxPxPerSec = releaseCharge.launchVxPxPerSec,
                                            vyPxPerSec = releaseCharge.launchVyPxPerSec,
                                            wallBounces = physics.wallBounces,
                                            isMoving = true,
                                        )
                                    } else {
                                        physics = physics.copy(
                                            vxPxPerSec = 360f,
                                            vyPxPerSec = -290f,
                                            isMoving = true,
                                        )
                                    }
                                    break
                                }
                                val delta = change.position - change.previousPosition
                                val nextPull = pullDelta + delta
                                val d = hypot(nextPull.x.toDouble(), nextPull.y.toDouble()).toFloat()
                                pullDelta = if (d > maxPullPx) {
                                    Offset(nextPull.x * (maxPullPx / d), nextPull.y * (maxPullPx / d))
                                } else nextPull
                                change.consume()
                            }
                        }
                    }
                    .testTag("screensaver_qaz_bubble"),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.qaz_companion_avatar),
                    contentDescription = "Slingshot QAZ Screensaver Bubble",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .graphicsLayer {
                            if (isCharging && charge.pullDistancePx >= 4f) {
                                rotationZ = -charge.aimAngleDeg
                            }
                        }
                        .clip(CircleShape),
                )
            }

            // Bottom Telemetry & Controls HUD
            Surface(
                color = QazSurface.copy(alpha = 0.86f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Bounces: ${physics.wallBounces} · Speed: $speedPxPerSec px/s",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (displayedPower >= 75) QazCoral else QazCyan),
                            modifier = Modifier.testTag("screensaver_power_meter"),
                        ) {
                            Text(
                                text = "PWR $formattedPower",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (displayedPower >= 75) QazCoral else QazCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val angle = Random.nextDouble(0.0, Math.PI * 2.0)
                                val pwr = Random.nextInt(45, 98)
                                val speed = QazBubblePhysicsEngine.MIN_LAUNCH_SPEED_PX +
                                    (QazBubblePhysicsEngine.MAX_LAUNCH_SPEED_PX - QazBubblePhysicsEngine.MIN_LAUNCH_SPEED_PX) * (pwr / 100f)
                                activePower = pwr
                                paused = false
                                physics = physics.copy(
                                    vxPxPerSec = (cos(angle) * speed).toFloat(),
                                    vyPxPerSec = (sin(angle) * speed).toFloat(),
                                    isMoving = true,
                                )
                                currentOnBounce(pwr)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = Color(0xFF04101B)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("screensaver_pulse_btn"),
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Pulse", maxLines = 1, modifier = Modifier.padding(start = 4.dp))
                        }

                        OutlinedButton(
                            onClick = { paused = !paused },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("screensaver_pause_btn"),
                        ) {
                            Icon(
                                imageVector = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(if (paused) "Resume" else "Pause", maxLines = 1, modifier = Modifier.padding(start = 4.dp))
                        }

                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("screensaver_exit_btn"),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Exit", maxLines = 1, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
    }
}
