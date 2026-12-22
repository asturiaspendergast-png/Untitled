package com.example.qaz.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qaz.core.QazBootCrashReport
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import kotlinx.coroutines.delay

/**
 * Clean, single-layer StitchReaper OS bootloader splash overlay:
 * - Uses the studio-clean `stitchreaper_os_logo` artwork blended seamlessly into a matching
 *   obsidian-black radial backdrop (eliminating the misaligned duplicate Canvas octagon and
 *   jagged cutout edge artifacts).
 * - Replaces the unclipped oversized sweep box with a precision-aligned bootloader progress
 *   bar featuring a compact, strictly clipped specular spark inside the filled bar only.
 * - Respects [MotionPolicySnapshot] and consumes pointer touches so underlying desktop UI
 *   never overlaps or receives accidental taps while booting.
 */
@Composable
fun StitchReaperBootOverlay(
    onDismissBoot: () -> Unit,
    autoFinishMs: Long = 2600L,
    motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    pendingCrashReport: QazBootCrashReport? = null,
    onBootTerminal: () -> Unit = {},
    onClearPendingCrash: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val hasCrash = pendingCrashReport != null
    val entranceAlpha = remember { Animatable(if (motionPolicy.isMotionOff) 1f else 0f) }
    val entranceScale = remember { Animatable(if (motionPolicy.isMotionOff) 1f else 0.94f) }

    LaunchedEffect(motionPolicy.isMotionOff) {
        if (motionPolicy.isMotionOff) {
            entranceAlpha.snapTo(1f)
            entranceScale.snapTo(1f)
        } else {
            entranceAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            entranceScale.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }

    val barGlintProgress = if (!motionPolicy.isReducedMotion) {
        val infinite = rememberInfiniteTransition(label = "boot_bar_glint")
        val value by infinite.animateFloat(
            initialValue = -0.25f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "bar_glint_x",
        )
        value
    } else {
        -1f
    }

    var bootProgress by remember { mutableFloatStateOf(if (hasCrash) 1f else 0.06f) }
    LaunchedEffect(autoFinishMs, hasCrash) {
        if (hasCrash) {
            // Hold bootloader screen on crash so Recovery Terminal is prioritized and never skipped
            bootProgress = 1f
            return@LaunchedEffect
        }
        if (autoFinishMs <= 0L) return@LaunchedEffect
        val steps = 32
        val stepDelay = (autoFinishMs / steps).coerceAtLeast(24L)
        for (i in 1..steps) {
            delay(stepDelay)
            bootProgress = (i.toFloat() / steps).coerceIn(0f, 1f)
        }
        onDismissBoot()
    }

    val stageLabel = if (hasCrash) {
        "[RECOVERY] Crash Log Detected — Terminal Prioritized"
    } else {
        when {
            bootProgress < 0.28f -> "[1/4] Mounting 4-Tier Sandbox"
            bootProgress < 0.56f -> "[2/4] Initializing Rootless Shell"
            bootProgress < 0.84f -> "[3/4] Loading Nebula Glass Deck"
            else -> "[4/4] Starting QAZ Desktop"
        }
    }
    val pct = (bootProgress * 100f).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
            .testTag("stitchreaper_boot_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle atmospheric radial depth behind the logo (pure black perimeter so logo edges vanish seamlessly)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = minOf(size.width, size.height) * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A1D3A).copy(alpha = 0.42f),
                        Color(0xFF030712).copy(alpha = 0.20f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width / 2f, size.height * 0.40f),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(size.width / 2f, size.height * 0.40f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .graphicsLayer {
                    alpha = entranceAlpha.value
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Clean 16:9 StitchReaper OS emblem with soft edge vignette (compact in crash recovery so priority terminal button stays above the fold)
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (hasCrash) 0.56f else 0.90f)
                    .widthIn(max = if (hasCrash) 210.dp else 360.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .testTag("stitchreaper_crest_transparent"),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.stitchreaper_os_logo),
                    contentDescription = "StitchReaper OS Emblem",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                // Edge feather vignette melts rectangular boundary cleanly into obsidian black
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val outerRadius = maxOf(size.width, size.height) * 0.58f
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.92f),
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = outerRadius,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (hasCrash) 8.dp else 14.dp))

            Text(
                text = "STITCHREAPER OS · QAZ GEMSTONE",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = QazCyan,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (!hasCrash) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Rootless 4-Tier Linux Shell · Offline Local Workbench",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazAmber.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(if (hasCrash) 10.dp else 22.dp))

            // Precision-aligned bootloader progress readout + compact strictly-clipped bar
            Column(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .fillMaxWidth(0.84f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stageLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("boot_stage_label"),
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(QazSurface.copy(alpha = 0.92f))
                        .testTag("boot_progress_bar"),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val fillWidth = (size.width * bootProgress.coerceIn(0f, 1f)).coerceAtLeast(0f)
                        if (fillWidth > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = if (hasCrash) listOf(QazCoral, QazAmber) else listOf(QazCyan, QazEmerald),
                                    startX = 0f,
                                    endX = size.width,
                                ),
                                topLeft = Offset.Zero,
                                size = Size(fillWidth, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            )
                            // Compact, restrained specular glint strictly contained inside the filled track
                            if (barGlintProgress in -0.25f..1.25f && fillWidth > 16f) {
                                val sparkWidth = minOf(28.dp.toPx(), fillWidth * 0.45f)
                                val sparkX = (barGlintProgress * fillWidth) - sparkWidth / 2f
                                val clampedStart = sparkX.coerceIn(0f, (fillWidth - sparkWidth).coerceAtLeast(0f))
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.55f),
                                            Color.Transparent,
                                        ),
                                        startX = clampedStart,
                                        endX = clampedStart + sparkWidth,
                                    ),
                                    topLeft = Offset(clampedStart, 0f),
                                    size = Size(sparkWidth, size.height),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                )
                            }
                        }
                    }
                }
            }

            if (pendingCrashReport != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = QazCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, QazCoral.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boot_crash_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "CRASH LOG DETECTED · RECOVERY BOOTLOADER",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazCoral,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${pendingCrashReport.source}: ${pendingCrashReport.exceptionClass.substringAfterLast('.')}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = pendingCrashReport.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Recovery Terminal prioritized for diagnostics & file management.",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (hasCrash) 10.dp else 18.dp))

            if (hasCrash) {
                // Prioritized Recovery Terminal option loaded FIRST when a crash log is detected
                Surface(
                    color = QazCyan.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, QazCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onBootTerminal)
                        .testTag("boot_recovery_terminal_btn"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = "Boot Recovery Terminal (Priority) ▸",
                            style = MaterialTheme.typography.labelLarge,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = QazSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismissBoot)
                            .testTag("boot_skip_btn"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = "Continue to Desktop",
                                style = MaterialTheme.typography.labelMedium,
                                color = QazCyan,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Surface(
                        color = QazSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCoral.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onClearPendingCrash)
                            .testTag("boot_clear_crash_btn"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = "Clear Crash Flag",
                                style = MaterialTheme.typography.labelMedium,
                                color = QazCoral,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    Surface(
                        color = QazSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.68f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismissBoot)
                            .testTag("boot_skip_btn"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = "Enter Desktop ▸",
                                style = MaterialTheme.typography.labelLarge,
                                color = QazEmerald,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Surface(
                        color = QazSurface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.68f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onBootTerminal)
                            .testTag("boot_terminal_btn"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = "Boot Terminal ▸",
                                style = MaterialTheme.typography.labelLarge,
                                color = QazAmber,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
