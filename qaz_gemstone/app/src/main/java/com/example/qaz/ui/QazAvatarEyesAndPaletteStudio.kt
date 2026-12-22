package com.example.qaz.ui

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qaz.engines.QazAnimeEyeCell
import com.example.qaz.engines.QazAnimePersonaTarget
import com.example.qaz.engines.QazAvatarEyesCatalog
import com.example.qaz.engines.QazAvatarVisualStore
import com.example.qaz.engines.QazStitchReaperPaletteBoard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
private fun rememberDecodedDrawableBitmap(drawableRes: Int): ImageBitmap? {
    val context = LocalContext.current
    return remember(drawableRes) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            BitmapFactory.decodeResource(context.resources, drawableRes, opts)?.asImageBitmap()
        }.getOrNull()
    }
}

/**
 * Renders one custom anime eye cell `(row, col)` sliced directly from the 14x12 reference chart
 * (`R.drawable.img_avatar_anime_eyes_chart`) with optional animated eyelid blink and specular shimmer.
 */
@Composable
fun QazLiveAnimeEyeBadge(
    cell: QazAnimeEyeCell,
    personaLabel: String,
    accentColor: Color,
    animateBlink: Boolean = true,
    width: Dp = 84.dp,
    height: Dp = 54.dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val chartBitmap = rememberDecodedDrawableBitmap(R.drawable.img_avatar_anime_eyes_chart)
    val infiniteTransition = rememberInfiniteTransition(label = "anime_eye_blink")
    val blinkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink_phase",
    )

    // Quick natural blink near end of each 4.2s cycle
    val lidClosure = if (!animateBlink) {
        0f
    } else {
        when {
            blinkPhase in 0.90f..0.94f -> ((blinkPhase - 0.90f) / 0.04f).coerceIn(0f, 1f)
            blinkPhase in 0.94f..0.98f -> (1f - ((blinkPhase - 0.94f) / 0.04f)).coerceIn(0f, 1f)
            else -> 0f
        }
    }
    val sparklePulse = if (animateBlink) {
        (0.55f + 0.45f * sin(blinkPhase * 2f * PI.toFloat())).coerceIn(0.2f, 1f)
    } else {
        0.65f
    }

    val shape = RoundedCornerShape(14.dp)
    val clickableModifier = if (onClick != null) {
        modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(width = width, height = height)
            .clip(shape)
            .border(1.5.dp, Brush.linearGradient(listOf(accentColor, QazMagenta.copy(alpha = 0.85f))), shape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .size(width = width, height = height)
            .clip(shape)
            .border(1.5.dp, Brush.linearGradient(listOf(accentColor, QazMagenta.copy(alpha = 0.85f))), shape)
    }

    Box(
        modifier = clickableModifier.semantics {
            contentDescription = "$personaLabel custom anime eye ${cell.humanLabel}"
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = Color(0xFF0A0E17))
            if (chartBitmap != null && chartBitmap.width > 0 && chartBitmap.height > 0) {
                val cellW = chartBitmap.width.toFloat() / QazAnimeEyeCell.COLS
                val cellH = chartBitmap.height.toFloat() / QazAnimeEyeCell.ROWS
                // Trim 4% inset on each edge to cleanly exclude grid border lines
                val trimX = cellW * 0.04f
                val trimY = cellH * 0.045f
                val srcX = (cell.safeCol * cellW + trimX).roundToInt().coerceIn(0, chartBitmap.width - 1)
                val srcY = (cell.safeRow * cellH + trimY).roundToInt().coerceIn(0, chartBitmap.height - 1)
                val srcW = (cellW - trimX * 2f).roundToInt().coerceIn(1, chartBitmap.width - srcX)
                val srcH = (cellH - trimY * 2f).roundToInt().coerceIn(1, chartBitmap.height - srcY)

                drawImage(
                    image = chartBitmap,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                )
            } else {
                // Vector fallback if bitmap decoding is unavailable in headless renderers
                drawCircle(color = accentColor.copy(alpha = 0.55f), radius = size.minDimension * 0.34f)
                drawCircle(color = Color(0xFF0A0E17), radius = size.minDimension * 0.14f)
            }

            // Specular highlight shimmer
            drawCircle(
                color = Color.White.copy(alpha = 0.35f * sparklePulse),
                radius = size.minDimension * 0.075f,
                center = Offset(size.width * 0.36f, size.height * 0.36f),
            )

            // Animated upper/lower eyelid sweep during blink
            if (lidClosure > 0.01f) {
                val upperH = size.height * 0.58f * lidClosure
                val lowerH = size.height * 0.44f * lidClosure
                drawRect(
                    color = Color(0xFF101524),
                    topLeft = Offset.Zero,
                    size = Size(size.width, upperH),
                )
                drawRect(
                    color = Color(0xFF101524),
                    topLeft = Offset(0f, size.height - lowerH),
                    size = Size(size.width, lowerH),
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.85f),
                    start = Offset(0f, upperH),
                    end = Offset(size.width, upperH),
                    strokeWidth = 2.2f,
                )
            }
        }
    }
}

/**
 * Interactive StitchReaper OS Animated 9-Frame Terminal & UEFI/BIOS Palette Board Player.
 */
@Composable
fun QazAnimatedStitchReaperPalettePlayer(
    board: QazStitchReaperPaletteBoard,
    isPlaying: Boolean,
    speedMultiplier: Float,
    onTogglePlaying: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectBoard: (QazStitchReaperPaletteBoard) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeFrameIndex by rememberSaveable { mutableIntStateOf(0) }
    val spriteSheet = if (board.isAnimatedSpriteSheet) {
        rememberDecodedDrawableBitmap(board.drawableRes)
    } else {
        null
    }

    LaunchedEffect(board, isPlaying, speedMultiplier) {
        if (board.isAnimatedSpriteSheet && isPlaying) {
            val frameDelayMs = (444f / speedMultiplier.coerceIn(0.5f, 2.0f)).roundToInt().toLong().coerceAtLeast(180L)
            while (true) {
                delay(frameDelayMs)
                activeFrameIndex = (activeFrameIndex + 1) % QazAvatarEyesCatalog.ANIMATION_FRAMES.size
            }
        }
    }

    val currentFrame = QazAvatarEyesCatalog.ANIMATION_FRAMES[activeFrameIndex.coerceIn(0, 8)]
    val accent = Color(board.accentHex)

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.25.dp, accent.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("stitchreaper_palette_board_player"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "StitchReaper OS Animated Palette Boards",
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = board.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = board.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Palette board switcher strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QazStitchReaperPaletteBoard.entries.forEach { candidate ->
                    val selected = candidate == board
                    val candAccent = Color(candidate.accentHex)
                    Surface(
                        color = if (selected) candAccent.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) candAccent else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { onSelectBoard(candidate) }
                            .testTag("palette_board_btn_${candidate.id}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = candidate.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) candAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Live Viewport (Animated 9-frame sprite slicer OR crisp full-res UEFI/BIOS/Terminal board)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.52f)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                    .background(Color(0xFF04070D))
                    .testTag("palette_board_viewport"),
            ) {
                if (board.isAnimatedSpriteSheet) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics {
                                contentDescription = "StitchReaper OS animated terminal Frame ${currentFrame.frameNumber} of 9: ${currentFrame.title}"
                            },
                    ) {
                        drawRect(Color(0xFF04070D))
                        if (spriteSheet != null && spriteSheet.width > 0 && spriteSheet.height > 0) {
                            val bounds = currentFrame.normalizedCropBounds()
                            val sx = (bounds[0] * spriteSheet.width).roundToInt().coerceIn(0, spriteSheet.width - 1)
                            val sy = (bounds[1] * spriteSheet.height).roundToInt().coerceIn(0, spriteSheet.height - 1)
                            val ex = (bounds[2] * spriteSheet.width).roundToInt().coerceIn(sx + 1, spriteSheet.width)
                            val ey = (bounds[3] * spriteSheet.height).roundToInt().coerceIn(sy + 1, spriteSheet.height)
                            drawImage(
                                image = spriteSheet,
                                srcOffset = IntOffset(sx, sy),
                                srcSize = IntSize(ex - sx, ey - sy),
                                dstOffset = IntOffset.Zero,
                                dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                            )
                        }
                    }
                } else {
                    Image(
                        painter = painterResource(id = board.drawableRes),
                        contentDescription = "${board.title} — ${board.tagline}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Bottom HUD overlay pill
                Surface(
                    color = Color(0xCC060B14),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = if (board.isAnimatedSpriteSheet) {
                            "Frame ${currentFrame.frameNumber}/9 (${currentFrame.timestampLabel}) · ${currentFrame.title}"
                        } else {
                            "${board.title} · ${board.badge}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (board.isAnimatedSpriteSheet) {
                // Playback controls & 9-frame scrubber
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onTogglePlaying,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("palette_anim_play_pause_btn"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause 9-frame StitchReaper animation" else "Play 9-frame StitchReaper animation",
                            tint = accent,
                        )
                    }
                    listOf(0.5f to "0.5x", 1.0f to "1x", 2.0f to "2x").forEach { (speed, label) ->
                        val active = kotlin.math.abs(speedMultiplier - speed) < 0.05f
                        Surface(
                            color = if (active) accent.copy(alpha = 0.22f) else QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) accent else QazBorder),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { onSelectSpeed(speed) }
                                .testTag("palette_anim_speed_${label}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }

                // Frame scrubber 1..9
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    QazAvatarEyesCatalog.ANIMATION_FRAMES.forEachIndexed { idx, frame ->
                        val active = idx == activeFrameIndex
                        Surface(
                            color = if (active) accent.copy(alpha = 0.28f) else QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) accent else QazBorder),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { activeFrameIndex = idx }
                                .testTag("palette_anim_frame_${frame.frameNumber}"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "F${frame.frameNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = frame.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full Virtual Anime Avatar Custom Eyes (168 eyes = 14x12 grid) & Animated StitchReaper OS
 * Palette Boards Studio — shared by QAZ Companion and Vera Bishop Core with independent saved eyes.
 */
@Composable
fun QazAvatarEyesAndPaletteStudioCard(
    initialPersona: QazAnimePersonaTarget = QazAnimePersonaTarget.QAZ,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        QazAvatarVisualStore.hydrateIfNeeded(context)
    }
    val visualState by QazAvatarVisualStore.state.collectAsState()
    var activePersona by rememberSaveable(initialPersona) { mutableStateOf(initialPersona) }
    var selectedGridRow by rememberSaveable { mutableIntStateOf(0) }
    var showFullChartRows by rememberSaveable { mutableStateOf(false) }

    val activeEye = visualState.eyeFor(activePersona)
    val activeAccent = Color(activePersona.accentHex)

    Surface(
        color = QazSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(QazCyan, QazMagenta, QazEmerald))),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_avatar_eyes_palette_studio"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = QazCyan, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = "QAZ & Vera Anime Avatar Eyes + Palette Studio",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "168 custom anime eyes (14×12 sheet) · 4 StitchReaper OS animated boards",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = { QazAvatarVisualStore.resetDefaults(context) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("avatar_studio_reset_btn"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset avatar eyes and palette board to defaults", tint = QazAmber)
                }
            }

            // Twin Live Persona Eye Selector Cards (QAZ vs Vera Bishop)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazAnimePersonaTarget.entries.forEach { persona ->
                    val selected = persona == activePersona
                    val pAccent = Color(persona.accentHex)
                    val pEye = visualState.eyeFor(persona)
                    Surface(
                        color = if (selected) pAccent.copy(alpha = 0.16f) else QazSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) pAccent else QazBorder),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 76.dp)
                            .clickable {
                                activePersona = persona
                                selectedGridRow = pEye.safeRow
                            }
                            .testTag("avatar_persona_select_${persona.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QazLiveAnimeEyeBadge(
                                cell = pEye,
                                personaLabel = persona.displayName,
                                accentColor = pAccent,
                                animateBlink = visualState.blinkAnimationEnabled,
                                width = 62.dp,
                                height = 42.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = persona.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = pAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = QazAvatarEyesCatalog.presetNameFor(pEye),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = pEye.humanLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Blink Animation Toggle + Curated Presets Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = activeAccent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Editing ${activePersona.displayName} Eyes · Blink FX",
                        style = MaterialTheme.typography.labelMedium,
                        color = activeAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Switch(
                    checked = visualState.blinkAnimationEnabled,
                    onCheckedChange = { QazAvatarVisualStore.setBlinkEnabled(context, it) },
                    modifier = Modifier.testTag("avatar_eyes_blink_switch"),
                )
            }

            // Curated quick presets strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazAvatarEyesCatalog.CURATED_PRESETS.forEach { preset ->
                    val isCurrent = activeEye.safeRow == preset.cell.safeRow && activeEye.safeCol == preset.cell.safeCol
                    Surface(
                        color = if (isCurrent) activeAccent.copy(alpha = 0.2f) else QazSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (isCurrent) 1.6.dp else 1.dp, if (isCurrent) activeAccent else QazBorder),
                        modifier = Modifier
                            .sizeIn(minWidth = 88.dp, minHeight = 76.dp)
                            .clickable {
                                QazAvatarVisualStore.selectEye(context, activePersona, preset.cell)
                                selectedGridRow = preset.cell.safeRow
                            }
                            .testTag("eye_preset_${preset.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            QazLiveAnimeEyeBadge(
                                cell = preset.cell,
                                personaLabel = preset.name,
                                accentColor = if (isCurrent) activeAccent else QazBorder,
                                animateBlink = false,
                                width = 68.dp,
                                height = 44.dp,
                            )
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) activeAccent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Full 14x12 (168-Eye) Chart Browser by Row
            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Full 168-Eye Reference Chart (Row ${selectedGridRow + 1}/12)",
                            style = MaterialTheme.typography.labelMedium,
                            color = activeAccent,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { showFullChartRows = !showFullChartRows }
                                .testTag("avatar_eye_grid_toggle_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = if (showFullChartRows) "Compact Row" else "Browse All 12 Rows",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent,
                                )
                            }
                        }
                    }

                    // Row selector chips R1..R12
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        for (row in 0 until QazAnimeEyeCell.ROWS) {
                            val isSelectedRow = row == selectedGridRow
                            Surface(
                                color = if (isSelectedRow) activeAccent.copy(alpha = 0.25f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSelectedRow) activeAccent else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable { selectedGridRow = row }
                                    .testTag("eye_chart_row_${row + 1}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = "R${row + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (isSelectedRow) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isSelectedRow) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    val rowsToRender = if (showFullChartRows) {
                        (0 until QazAnimeEyeCell.ROWS).toList()
                    } else {
                        listOf(selectedGridRow.coerceIn(0, QazAnimeEyeCell.ROWS - 1))
                    }

                    rowsToRender.forEach { rowIdx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (colIdx in 0 until QazAnimeEyeCell.COLS) {
                                val candidate = QazAnimeEyeCell(rowIdx, colIdx)
                                val isChosen = activeEye.safeRow == rowIdx && activeEye.safeCol == colIdx
                                Box(
                                    modifier = Modifier
                                        .sizeIn(minWidth = 58.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (isChosen) 2.dp else 1.dp,
                                            color = if (isChosen) activeAccent else QazBorder.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clickable {
                                            QazAvatarVisualStore.selectEye(context, activePersona, candidate)
                                        }
                                        .testTag("eye_cell_${rowIdx}_${colIdx}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    QazLiveAnimeEyeBadge(
                                        cell = candidate,
                                        personaLabel = "${activePersona.displayName} option",
                                        accentColor = if (isChosen) activeAccent else Color.Transparent,
                                        animateBlink = false,
                                        width = 58.dp,
                                        height = 42.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Animated StitchReaper OS Palette Boards Showcase
            QazAnimatedStitchReaperPalettePlayer(
                board = visualState.activePaletteBoard,
                isPlaying = visualState.palettePlaybackPlaying,
                speedMultiplier = visualState.paletteSpeedMultiplier,
                onTogglePlaying = { QazAvatarVisualStore.setPalettePlaying(context, !visualState.palettePlaybackPlaying) },
                onSelectSpeed = { QazAvatarVisualStore.setPaletteSpeed(context, it) },
                onSelectBoard = { QazAvatarVisualStore.selectPaletteBoard(context, it) },
            )
        }
    }
}
