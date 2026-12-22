package com.example.qaz.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * 8-way compass + neutral center for the QAZ Touchscreen Analog Joystick / D-Pad controller.
 */
enum class JoystickDirection(val label: String) {
    CENTER("CENTER"),
    UP("N"),
    UP_RIGHT("NE"),
    RIGHT("E"),
    DOWN_RIGHT("SE"),
    DOWN("S"),
    DOWN_LEFT("SW"),
    LEFT("W"),
    UP_LEFT("NW")
}

data class JoystickVector(
    val dx: Float = 0f,
    val dy: Float = 0f,
    val magnitude: Float = 0f,
    val direction: JoystickDirection = JoystickDirection.CENTER
)

/**
 * Pure, unit-testable helper converting pixel drag offsets inside a circular joystick well
 * into a normalized [-1..1] vector and 8-way compass direction with deadzone filtering.
 */
fun resolveJoystickVector(
    offsetX: Float,
    offsetY: Float,
    maxRadius: Float,
    deadzoneFraction: Float = 0.22f
): JoystickVector {
    if (maxRadius <= 0f) return JoystickVector()
    val rawDist = hypot(offsetX, offsetY)
    val clampedDist = rawDist.coerceAtMost(maxRadius)
    val magnitude = (clampedDist / maxRadius).coerceIn(0f, 1f)
    if (magnitude < deadzoneFraction || rawDist <= 0.001f) {
        return JoystickVector(0f, 0f, 0f, JoystickDirection.CENTER)
    }
    val nx = (offsetX / rawDist) * magnitude
    val ny = (offsetY / rawDist) * magnitude
    val angleDeg = Math.toDegrees(atan2(ny.toDouble(), nx.toDouble())).let { deg ->
        if (deg < 0.0) deg + 360.0 else deg
    }
    val direction = when {
        angleDeg >= 337.5 || angleDeg < 22.5 -> JoystickDirection.RIGHT
        angleDeg < 67.5 -> JoystickDirection.DOWN_RIGHT
        angleDeg < 112.5 -> JoystickDirection.DOWN
        angleDeg < 157.5 -> JoystickDirection.DOWN_LEFT
        angleDeg < 202.5 -> JoystickDirection.LEFT
        angleDeg < 247.5 -> JoystickDirection.UP_LEFT
        angleDeg < 292.5 -> JoystickDirection.UP
        else -> JoystickDirection.UP_RIGHT
    }
    return JoystickVector(
        dx = nx.coerceIn(-1f, 1f),
        dy = ny.coerceIn(-1f, 1f),
        magnitude = magnitude,
        direction = direction
    )
}

/**
 * Reusable QAZ Touchscreen Controller with 360-degree analog virtual joystick,
 * switchable 4-way D-Pad mode, and 4 tactile A/B/X/Y action buttons (minimum 48.dp touch targets).
 */
@Composable
fun QazTouchGamepadController(
    modifier: Modifier = Modifier,
    title: String = "QAZ TOUCH CONTROLLER",
    labelA: String = "A",
    labelB: String = "B",
    labelX: String = "X",
    labelY: String = "Y",
    accentPrimary: Color = MaterialTheme.colorScheme.primary,
    accentSecondary: Color = MaterialTheme.colorScheme.tertiary,
    onVectorChanged: (JoystickVector) -> Unit = {},
    onDirectionTriggered: (JoystickDirection) -> Unit = {},
    onActionA: () -> Unit = {},
    onActionB: () -> Unit = {},
    onActionX: () -> Unit = {},
    onActionY: () -> Unit = {}
) {
    var useDpadMode by remember { mutableStateOf(false) }
    var stickOffset by remember { mutableStateOf(Offset.Zero) }
    var currentVector by remember { mutableStateOf(JoystickVector()) }
    var lastTriggeredDirection by remember { mutableStateOf(JoystickDirection.CENTER) }

    val density = LocalDensity.current
    val maxRadiusPx = with(density) { 42.dp.toPx() }
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_touch_gamepad"),
        shape = RoundedCornerShape(18.dp),
        color = surfaceColor.copy(alpha = 0.94f),
        tonalElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, accentPrimary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DIR:${currentVector.direction.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = accentSecondary,
                        modifier = Modifier.testTag("gamepad_direction_readout")
                    )
                    TextButton(
                        onClick = {
                            useDpadMode = !useDpadMode
                            stickOffset = Offset.Zero
                            currentVector = JoystickVector()
                            lastTriggeredDirection = JoystickDirection.CENTER
                            onVectorChanged(currentVector)
                        },
                        modifier = Modifier.testTag("gamepad_mode_toggle")
                    ) {
                        Text(
                            text = if (useDpadMode) "STICK" else "D-PAD",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!useDpadMode) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .testTag("gamepad_joystick")
                            .semantics { contentDescription = "Virtual analog directional joystick" }
                            .pointerInput(maxRadiusPx) {
                                detectDragGestures(
                                    onDragEnd = {
                                        stickOffset = Offset.Zero
                                        currentVector = JoystickVector()
                                        lastTriggeredDirection = JoystickDirection.CENTER
                                        onVectorChanged(currentVector)
                                    },
                                    onDragCancel = {
                                        stickOffset = Offset.Zero
                                        currentVector = JoystickVector()
                                        lastTriggeredDirection = JoystickDirection.CENTER
                                        onVectorChanged(currentVector)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val nextRaw = stickOffset + dragAmount
                                        val dist = hypot(nextRaw.x, nextRaw.y)
                                        stickOffset = if (dist > maxRadiusPx && dist > 0f) {
                                            Offset(
                                                nextRaw.x / dist * maxRadiusPx,
                                                nextRaw.y / dist * maxRadiusPx
                                            )
                                        } else {
                                            nextRaw
                                        }
                                        val resolved = resolveJoystickVector(
                                            stickOffset.x,
                                            stickOffset.y,
                                            maxRadiusPx
                                        )
                                        currentVector = resolved
                                        onVectorChanged(resolved)
                                        if (resolved.direction != JoystickDirection.CENTER &&
                                            resolved.direction != lastTriggeredDirection
                                        ) {
                                            lastTriggeredDirection = resolved.direction
                                            onDirectionTriggered(resolved.direction)
                                        }
                                    }
                                )
                            }
                            .pointerInput(maxRadiusPx) {
                                detectTapGestures { tapOffset ->
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val delta = tapOffset - center
                                    val resolved = resolveJoystickVector(delta.x, delta.y, maxRadiusPx)
                                    currentVector = resolved
                                    onVectorChanged(resolved)
                                    if (resolved.direction != JoystickDirection.CENTER) {
                                        onDirectionTriggered(resolved.direction)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerRadius = size.minDimension / 2f - 4f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentPrimary.copy(alpha = 0.20f),
                                        Color.Black.copy(alpha = 0.50f)
                                    ),
                                    center = center,
                                    radius = outerRadius
                                ),
                                radius = outerRadius,
                                center = center
                            )
                            drawCircle(
                                color = accentPrimary.copy(alpha = 0.65f),
                                radius = outerRadius,
                                center = center,
                                style = Stroke(width = 2.5f)
                            )
                            drawCircle(
                                color = outlineColor.copy(alpha = 0.45f),
                                radius = outerRadius * 0.55f,
                                center = center,
                                style = Stroke(width = 1.5f)
                            )
                            // Crosshair guides
                            drawLine(
                                color = accentPrimary.copy(alpha = 0.28f),
                                start = Offset(center.x - outerRadius * 0.7f, center.y),
                                end = Offset(center.x + outerRadius * 0.7f, center.y),
                                strokeWidth = 1.5f
                            )
                            drawLine(
                                color = accentPrimary.copy(alpha = 0.28f),
                                start = Offset(center.x, center.y - outerRadius * 0.7f),
                                end = Offset(center.x, center.y + outerRadius * 0.7f),
                                strokeWidth = 1.5f
                            )
                            // Thumb knob
                            val knobCenter = Offset(center.x + stickOffset.x, center.y + stickOffset.y)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentSecondary,
                                        accentPrimary
                                    ),
                                    center = knobCenter,
                                    radius = 24.dp.toPx()
                                ),
                                radius = 20.dp.toPx(),
                                center = knobCenter
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.75f),
                                radius = 20.dp.toPx(),
                                center = knobCenter,
                                style = Stroke(width = 2f)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.testTag("gamepad_dpad")
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                val vec = JoystickVector(0f, -1f, 1f, JoystickDirection.UP)
                                currentVector = vec
                                onVectorChanged(vec)
                                onDirectionTriggered(JoystickDirection.UP)
                            },
                            modifier = Modifier.testTag("gamepad_dpad_up"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = accentPrimary.copy(alpha = 0.22f)
                            )
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move Up")
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    val vec = JoystickVector(-1f, 0f, 1f, JoystickDirection.LEFT)
                                    currentVector = vec
                                    onVectorChanged(vec)
                                    onDirectionTriggered(JoystickDirection.LEFT)
                                },
                                modifier = Modifier.testTag("gamepad_dpad_left"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = accentPrimary.copy(alpha = 0.22f)
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Move Left")
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    val vec = JoystickVector(1f, 0f, 1f, JoystickDirection.RIGHT)
                                    currentVector = vec
                                    onVectorChanged(vec)
                                    onDirectionTriggered(JoystickDirection.RIGHT)
                                },
                                modifier = Modifier.testTag("gamepad_dpad_right"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = accentPrimary.copy(alpha = 0.22f)
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Move Right")
                            }
                        }
                        FilledTonalIconButton(
                            onClick = {
                                val vec = JoystickVector(0f, 1f, 1f, JoystickDirection.DOWN)
                                currentVector = vec
                                onVectorChanged(vec)
                                onDirectionTriggered(JoystickDirection.DOWN)
                            },
                            modifier = Modifier.testTag("gamepad_dpad_down"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = accentPrimary.copy(alpha = 0.22f)
                            )
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move Down")
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Diamond ABXY cluster with >= 48.dp touch targets
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GamepadActionButton(
                        code = "Y",
                        label = labelY,
                        color = accentSecondary,
                        testTag = "gamepad_btn_y",
                        onClick = onActionY
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GamepadActionButton(
                            code = "X",
                            label = labelX,
                            color = MaterialTheme.colorScheme.secondary,
                            testTag = "gamepad_btn_x",
                            onClick = onActionX
                        )
                        GamepadActionButton(
                            code = "B",
                            label = labelB,
                            color = MaterialTheme.colorScheme.error,
                            testTag = "gamepad_btn_b",
                            onClick = onActionB
                        )
                    }
                    GamepadActionButton(
                        code = "A",
                        label = labelA,
                        color = accentPrimary,
                        testTag = "gamepad_btn_a",
                        onClick = onActionA
                    )
                }
            }
        }
    }
}

@Composable
private fun GamepadActionButton(
    code: String,
    label: String,
    color: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .testTag(testTag)
            .semantics { contentDescription = "Controller button $code: $label" },
        shape = CircleShape,
        color = color.copy(alpha = 0.22f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, color)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(2.dp)
        ) {
            Text(
                text = code,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label.take(6),
                fontSize = 8.sp,
                maxLines = 1,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
