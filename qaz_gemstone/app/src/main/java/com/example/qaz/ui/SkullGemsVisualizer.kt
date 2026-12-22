package com.example.qaz.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.qaz.engines.MediaPlayerUiState
import com.example.qaz.engines.MediaTrack
import com.example.qaz.model.VisualizerStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SkullGemsAlbumArtDisc(
    track: MediaTrack?,
    isPlaying: Boolean,
    positionSec: Float,
    beatEnergy: Float,
    accent: Color,
    secondary: Color,
    modifier: Modifier = Modifier,
) {
    val angleDeg = if (isPlaying) {
        ((positionSec * (track?.tempoBpm ?: 120) / 60f) * 45f) % 360f
    } else 0f

    val bitmap = remember(track?.id, track?.albumArtBytes) {
        track?.albumArtBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    if (bitmap != null) {
        Surface(
            shape = CircleShape,
            border = BorderStroke((1.5f + beatEnergy * 2f).dp, Brush.sweepGradient(listOf(accent, secondary, accent))),
            modifier = modifier.size(50.dp),
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = track?.title ?: "Album Art",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .rotate(angleDeg),
            )
        }
    } else {
        Canvas(modifier = modifier.size(50.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.44f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = (0.28f + beatEnergy * 0.35f).coerceIn(0f, 0.7f)), Color.Transparent),
                    center = c,
                    radius = r * 1.35f,
                ),
                radius = r * 1.28f,
                center = c,
            )
            rotate(degrees = angleDeg, pivot = c) {
                val oct = Path().apply {
                    for (k in 0..5) {
                        val rad = (k * 60.0) * PI / 180.0
                        val pt = Offset(c.x + (r * cos(rad)).toFloat(), c.y + (r * sin(rad)).toFloat())
                        if (k == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
                drawPath(oct, brush = Brush.linearGradient(listOf(accent, QazViolet, secondary)))
                drawPath(oct, color = Color.White.copy(alpha = 0.65f), style = Stroke(width = 2f))
                drawCircle(QazTerminalBg, radius = r * 0.32f, center = c)
                drawCircle(QazEmerald.copy(alpha = 0.9f), radius = r * 0.16f, center = c)
            }
        }
    }
}

@Composable
fun ModernMusicVisualizerCanvas(
    mediaState: MediaPlayerUiState,
    accent: Color = QazCyan,
    secondary: Color = QazMagenta,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val bars = mediaState.spectrumBars
        val peaks = mediaState.peakHoldBars

        when (mediaState.visualizerStyle) {
            VisualizerStyle.SPECTRUM_BARS -> {
                val count = bars.size.coerceAtLeast(1)
                val slotW = w / count
                val barW = (slotW * 0.68f).coerceAtLeast(3f)
                bars.forEachIndexed { idx, amp ->
                    val barH = (amp * (h * 0.84f)).coerceAtLeast(4f)
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = h - barH - 4f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(secondary, accent, QazEmerald)),
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    val peakAmp = peaks.getOrElse(idx) { amp }.coerceAtLeast(amp)
                    val peakY = (h - (peakAmp * (h * 0.84f)) - 7f).coerceIn(2f, h - 5f)
                    drawRect(
                        color = QazAmber,
                        topLeft = Offset(x, peakY),
                        size = Size(barW, 3.5f),
                    )
                }
            }

            VisualizerStyle.NEON_WAVE -> {
                val samples = mediaState.waveformSamples
                val path = Path()
                val echoPath = Path()
                val midY = h / 2f
                samples.forEachIndexed { idx, s ->
                    val x = (idx.toFloat() / (samples.size - 1).coerceAtLeast(1)) * w
                    val y = midY + s * (h * 0.42f)
                    val echoY = midY - s * (h * 0.24f)
                    if (idx == 0) {
                        path.moveTo(x, y)
                        echoPath.moveTo(x, echoY)
                    } else {
                        path.lineTo(x, y)
                        echoPath.lineTo(x, echoY)
                    }
                }
                drawLine(QazBorder.copy(alpha = 0.4f), Offset(0f, midY), Offset(w, midY), strokeWidth = 1.5f)
                drawPath(echoPath, color = secondary.copy(alpha = 0.28f), style = Stroke(width = 2.5f))
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(accent, QazViolet, secondary)),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round),
                )
            }

            VisualizerStyle.RADIAL_PULSE -> {
                val center = Offset(w / 2f, h / 2f)
                val baseR = minOf(w, h) * (0.20f + mediaState.beatEnergy * 0.05f)
                drawCircle(
                    color = accent.copy(alpha = 0.30f),
                    radius = baseR * (0.9f + mediaState.vuLeft * 0.4f),
                    center = center,
                    style = Stroke(3f),
                )
                bars.forEachIndexed { idx, amp ->
                    val angle = (idx.toDouble() / bars.size) * 2.0 * PI
                    val r1 = baseR
                    val r2 = baseR + amp * (minOf(w, h) * 0.28f)
                    val start = Offset(center.x + (r1 * cos(angle)).toFloat(), center.y + (r1 * sin(angle)).toFloat())
                    val end = Offset(center.x + (r2 * cos(angle)).toFloat(), center.y + (r2 * sin(angle)).toFloat())
                    drawLine(
                        color = if (idx % 2 == 0) accent else secondary,
                        start = start,
                        end = end,
                        strokeWidth = 4f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            VisualizerStyle.DUAL_VU -> {
                val leftRatio = mediaState.vuLeft
                val rightRatio = mediaState.vuRight
                val barH = h * 0.24f
                drawRoundRect(QazBorder.copy(alpha = 0.35f), Offset(12f, h * 0.16f), Size(w - 24f, barH), CornerRadius(6f, 6f))
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(QazEmerald, accent, QazAmber)),
                    topLeft = Offset(12f, h * 0.16f),
                    size = Size((w - 24f) * leftRatio, barH),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(QazBorder.copy(alpha = 0.35f), Offset(12f, h * 0.56f), Size(w - 24f, barH), CornerRadius(6f, 6f))
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(QazViolet, secondary, QazAmber)),
                    topLeft = Offset(12f, h * 0.56f),
                    size = Size((w - 24f) * rightRatio, barH),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }

            VisualizerStyle.HOLOGRAPHIC_RIBBON -> {
                val layers = listOf(
                    Triple(accent, 0.35f, 1.0f),
                    Triple(secondary, 0.50f, -0.8f),
                    Triple(QazEmerald, 0.65f, 0.6f),
                )
                layers.forEach { (col, baseYRatio, scale) ->
                    val path = Path()
                    val baseY = h * baseYRatio
                    bars.forEachIndexed { idx, amp ->
                        val x = (idx.toFloat() / (bars.size - 1).coerceAtLeast(1)) * w
                        val y = baseY - (amp - 0.3f) * h * 0.42f * scale
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = col.copy(alpha = 0.85f), style = Stroke(width = 4f, cap = StrokeCap.Round))
                }
            }

            VisualizerStyle.STARFIELD_FFT -> {
                val center = Offset(w / 2f, h / 2f)
                val maxR = minOf(w, h) * 0.48f
                bars.forEachIndexed { idx, amp ->
                    val theta = (idx * 2.39996) + mediaState.positionSec * 0.9
                    val dist = (0.18f + amp * 0.82f) * maxR
                    val pt = Offset(center.x + (dist * cos(theta)).toFloat(), center.y + (dist * sin(theta)).toFloat())
                    val dotR = 3f + amp * 7f
                    val col = when (idx % 3) {
                        0 -> accent
                        1 -> secondary
                        else -> QazAmber
                    }
                    drawLine(col.copy(alpha = 0.35f), center, pt, strokeWidth = 1.6f)
                    drawCircle(col, radius = dotR, center = pt)
                }
            }

            VisualizerStyle.PRISM_MANDALA -> {
                val center = Offset(w / 2f, h / 2f)
                val r = minOf(w, h) * 0.40f
                val petals = 8
                val rot = mediaState.positionSec * 0.7f
                val path = Path()
                for (i in 0..petals) {
                    val idx = i % petals
                    val amp = bars.getOrElse(idx * 3) { 0.3f }
                    val a = (idx.toDouble() / petals) * 2.0 * PI + rot
                    val pr = r * (0.45f + amp * 0.65f)
                    val pt = Offset(center.x + (pr * cos(a)).toFloat(), center.y + (pr * sin(a)).toFloat())
                    if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                path.close()
                drawPath(
                    path,
                    brush = Brush.sweepGradient(listOf(accent, secondary, QazAmber, QazViolet, accent), center = center),
                    style = Stroke(width = 4f),
                )
                drawCircle(QazEmerald.copy(alpha = 0.3f), radius = r * (0.25f + mediaState.vuLeft * 0.35f), center = center)
            }

            VisualizerStyle.SPECTROGRAM_WATERFALL -> {
                val rows = mediaState.spectrogramHistory.ifEmpty { listOf(bars) }
                val rowH = h / rows.size.coerceAtLeast(1)
                rows.forEachIndexed { rIdx, rowBars ->
                    val cols = rowBars.size.coerceAtLeast(1)
                    val cellW = w / cols
                    rowBars.forEachIndexed { cIdx, amp ->
                        val c = when {
                            amp > 0.75f -> QazAmber
                            amp > 0.48f -> secondary
                            amp > 0.25f -> accent
                            else -> QazViolet.copy(alpha = 0.35f)
                        }
                        drawRect(
                            color = c.copy(alpha = (0.25f + amp * 0.75f).coerceIn(0.15f, 1f)),
                            topLeft = Offset(cIdx * cellW, rIdx * rowH),
                            size = Size(cellW + 0.5f, rowH + 0.5f),
                        )
                    }
                }
            }

            VisualizerStyle.NEON_MATRIX -> {
                val cols = bars.size.coerceAtLeast(1)
                val cellW = w / cols
                val maxRows = 10
                val cellH = h / maxRows
                bars.forEachIndexed { cIdx, amp ->
                    val litRows = (amp * maxRows).toInt().coerceIn(1, maxRows)
                    for (r in 0 until litRows) {
                        val y = h - (r + 1) * cellH + 1f
                        val isPeak = r == litRows - 1
                        val blockColor = when {
                            isPeak -> Color.White.copy(alpha = 0.92f)
                            r >= maxRows * 0.7f -> secondary
                            r >= maxRows * 0.4f -> accent
                            else -> QazEmerald
                        }
                        drawRoundRect(
                            color = blockColor.copy(alpha = 0.85f),
                            topLeft = Offset(cIdx * cellW + 2f, y),
                            size = Size((cellW - 4f).coerceAtLeast(2f), (cellH - 3f).coerceAtLeast(2f)),
                            cornerRadius = CornerRadius(2f, 2f),
                        )
                    }
                }
            }

            VisualizerStyle.LISSAJOUS_SCOPE -> {
                // X-Y Stereo Phase Goniometer
                val center = Offset(w / 2f, h / 2f)
                val rx = w * 0.38f
                val ry = h * 0.40f
                drawLine(QazBorder.copy(alpha = 0.4f), Offset(center.x, 4f), Offset(center.x, h - 4f), strokeWidth = 1f)
                drawLine(QazBorder.copy(alpha = 0.4f), Offset(8f, center.y), Offset(w - 8f, center.y), strokeWidth = 1f)
                drawCircle(QazBorder.copy(alpha = 0.35f), radius = minOf(rx, ry), center = center, style = Stroke(1.2f))

                val samples = mediaState.waveformSamples
                val path = Path()
                samples.forEachIndexed { idx, sL ->
                    val sR = samples[(idx + 4) % samples.size.coerceAtLeast(1)]
                    val mid = (sL + sR) * 0.5f
                    val side = (sL - sR) * 0.5f
                    val px = center.x + side * rx * (1f + mediaState.vuRight * 0.6f)
                    val py = center.y - mid * ry * (1f + mediaState.vuLeft * 0.6f)
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    brush = Brush.sweepGradient(listOf(QazEmerald, accent, secondary, QazEmerald), center = center),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round),
                )
            }

            VisualizerStyle.BEAT_TUNNEL -> {
                // Synthwave Warp Perspective Tunnel
                val center = Offset(w / 2f, h / 2f)
                val maxR = minOf(w, h) * 0.52f
                val phaseOffset = (mediaState.positionSec * 2.2f) % 1f
                for (ring in 0..6) {
                    val norm = ((ring.toFloat() + phaseOffset) / 7f)
                    val r = maxR * norm * (0.88f + mediaState.beatEnergy * 0.35f)
                    val poly = Path().apply {
                        for (k in 0..7) {
                            val a = (k * 45.0 + ring * 8.0) * PI / 180.0
                            val x = center.x + (r * 1.25f * cos(a)).toFloat()
                            val y = center.y + (r * 0.85f * sin(a)).toFloat()
                            if (k == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    val col = if (ring % 2 == 0) accent else secondary
                    drawPath(poly, color = col.copy(alpha = (0.25f + norm * 0.65f).coerceIn(0f, 1f)), style = Stroke(2.6f))
                }
            }

            VisualizerStyle.VINYL_ORBIT -> {
                // Classic Google Play Music Vinyl Platter + Orbiting Harmonic Satellites
                val center = Offset(w / 2f, h / 2f)
                val discR = minOf(w, h) * 0.36f
                drawCircle(Color.Black.copy(alpha = 0.65f), radius = discR, center = center)
                for (g in 1..4) {
                    drawCircle(
                        color = QazBorder.copy(alpha = 0.45f),
                        radius = discR * (0.4f + g * 0.13f),
                        center = center,
                        style = Stroke(1.2f),
                    )
                }
                drawCircle(Brush.linearGradient(listOf(accent, secondary)), radius = discR * 0.34f, center = center)
                drawCircle(QazTerminalBg, radius = discR * 0.08f, center = center)
                bars.take(12).forEachIndexed { idx, amp ->
                    val a = (idx / 12.0) * 2.0 * PI + mediaState.positionSec * 1.4
                    val orbitR = discR * (1.08f + amp * 0.35f)
                    val sat = Offset(center.x + (orbitR * cos(a)).toFloat(), center.y + (orbitR * sin(a)).toFloat())
                    drawCircle(if (idx % 2 == 0) accent else secondary, radius = 3f + amp * 5f, center = sat)
                }
            }
        }
    }
}

@Composable
fun FullscreenVisualizerDialog(
    mediaState: MediaPlayerUiState,
    accent: Color,
    secondary: Color,
    onCycleStyle: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = QazTerminalBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, accent),
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .testTag("media_fullscreen_viz_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaState.currentTrack?.title ?: "SkullGems Visualizer Stage",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                        val channelTag = if (mediaState.lastAnalysisFrame.isMonoSource) "MONO" else "STEREO"
                        Text(
                            text = "${mediaState.visualizerStyle.label} · ${mediaState.rmsDbFs.toInt()} dBFS RMS · $channelTag · ${mediaState.analysisStatus.label} (tap stage)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazEmerald,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close Fullscreen Visualizer", tint = secondary)
                    }
                }
                ModernMusicVisualizerCanvas(
                    mediaState = mediaState,
                    accent = accent,
                    secondary = secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(QazSurface.copy(alpha = 0.55f))
                        .clickable { onCycleStyle() },
                )
            }
        }
    }
}
