package com.example.qaz.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazAvatarActivityState
import com.example.qaz.contracts.QazAvatarRenderMode
import com.example.qaz.contracts.QazAvatarRigContract
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.contracts.QazVfxQualityPreset
import com.example.ui.theme.LocalQazCyberdeckTokens
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive Renderer-Neutral Pixel Companion & 39-Bone Rig Stage (`RV2.07` + Vera Core Upgrade).
 *
 * Driven directly by `QazAvatarRigContract.buildStateFrame(...)` and `resolveEffectiveVfx(...)`,
 * reacting live to Vera Bishop's cognitive ticks, Möbius verifications, and VeraCodex spells,
 * while strictly honoring Reduced Motion (zero idle animation/particles) and live `[CC]` captions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazVeraPixelCompanionStage(
    personaId: QazPersonaId,
    activityState: QazAvatarActivityState,
    captionTranscript: String,
    reducedMotion: Boolean,
    captionsEnabled: Boolean,
    showFullControls: Boolean,
    onSelectPersona: (QazPersonaId) -> Unit,
    onSelectActivityState: (QazAvatarActivityState) -> Unit,
    onToggleReducedMotion: () -> Unit,
    onToggleCaptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalQazCyberdeckTokens.current
    val viseme = remember(activityState) {
        when (activityState) {
            QazAvatarActivityState.SPEAKING -> "AA"
            QazAvatarActivityState.EXPLAINING -> "EE"
            QazAvatarActivityState.CELEBRATING -> "OH"
            QazAvatarActivityState.THINKING -> "IH"
            QazAvatarActivityState.ERROR -> "MBP"
            else -> "SIL"
        }
    }

    val liveFrame = remember(personaId, activityState, viseme) {
        QazAvatarRigContract.buildStateFrame(
            personaId = personaId,
            requestedMode = QazAvatarRenderMode.MOBILE_3D,
            activityState = activityState,
            externalGlbAvailable = false,
            lowMemoryMode = false,
            viseme = viseme,
        )
    }

    val effectiveVfx = remember(reducedMotion) {
        QazAvatarRigContract.resolveEffectiveVfx(
            requested = QazVfxQualityPreset.BALANCED,
            reducedMotionEnabled = reducedMotion,
            thermalThrottled = false,
        )
    }

    // Subtle breathing / orbital phase — strictly frozen at 0f when Reduced Motion is ON
    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "vera_pixel_stage")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "vera_pixel_phase",
        )
        animated
    }

    val isVera = personaId == QazPersonaId.VERA_BISHOP
    val primaryAccent = if (isVera) Color(tokens.statusPassEmeraldArgb) else Color(tokens.accentCyanArgb)
    val secondaryAccent = if (isVera) Color(tokens.accentCyanArgb) else Color(tokens.accentVioletArgb)
    val stateAccent = when (activityState) {
        QazAvatarActivityState.ERROR -> Color(tokens.statusErrorCoralArgb)
        QazAvatarActivityState.THINKING, QazAvatarActivityState.WAITING -> Color(tokens.statusWarnAmberArgb)
        QazAvatarActivityState.CELEBRATING -> Color(tokens.accentMagentaArgb)
        QazAvatarActivityState.SPEAKING, QazAvatarActivityState.EXPLAINING -> primaryAccent
        else -> secondaryAccent
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vera_pixel_companion_stage"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, stateAccent.copy(alpha = 0.72f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Stage Header + Persona Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Face,
                        contentDescription = "Live Pixel Companion Stage",
                        tint = primaryAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (isVera) "Vera Bishop · Live Pixel Stage" else "QAZ · Live Pixel Stage",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${liveFrame.activeMode.label} · ${activityState.label} · Rig v${liveFrame.contractVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = stateAccent,
                        )
                    }
                }

                // Persona Switch Chip (48dp touch target)
                FilterChip(
                    selected = !isVera,
                    onClick = {
                        onSelectPersona(
                            if (isVera) QazPersonaId.QAZ else QazPersonaId.VERA_BISHOP,
                        )
                    },
                    label = { Text(if (isVera) "Switch: QAZ" else "Switch: Vera") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vera_stage_persona_switch_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QazViolet.copy(alpha = 0.24f),
                        selectedLabelColor = QazCyan,
                    ),
                )
            }

            // Responsive Pixel Companion + 39-Bone Skeleton + Möbius Halo Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (showFullControls) 176.dp else 136.dp)
                    .testTag("vera_pixel_companion_canvas"),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerX = w * 0.34f
                    val centerY = h * 0.52f
                    val unit = (minOf(w * 0.48f, h) / 16f).coerceAtLeast(4f)
                    val bobPx = if (reducedMotion) 0f else sin(phase * 2.0 * PI).toFloat() * (unit * 0.35f)
                    val jawOpen = liveFrame.facialChannels["jaw_open"] ?: 0f
                    val browRaise = liveFrame.facialChannels["brow_raise"] ?: 0f
                    val smile = liveFrame.facialChannels["lip_smile"] ?: 0f

                    // Deep Cyberdeck Stage Backdrop
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(tokens.foundationBgArgb),
                                Color(tokens.surfaceElevatedArgb),
                                Color(tokens.foundationBgArgb),
                            ),
                        ),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    )

                    // Subtle perspective cyber-grid lines
                    val gridColor = primaryAccent.copy(alpha = 0.12f)
                    var gx = unit * 2f
                    while (gx < w) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                        gx += unit * 2f
                    }
                    var gy = unit * 2f
                    while (gy < h) {
                        drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                        gy += unit * 2f
                    }

                    // Botanical / Prism Möbius Halo Ring behind Pixel Companion
                    if (effectiveVfx != QazVfxQualityPreset.OFF) {
                        val ringRadius = unit * 5.6f
                        drawCircle(
                            color = stateAccent.copy(alpha = 0.28f),
                            radius = ringRadius,
                            center = Offset(centerX, centerY + bobPx),
                            style = Stroke(width = 2.2f),
                        )
                        // Orbiting Möbius / Gemstone telemetry sparks
                        val orbitAngle = phase * 2.0 * PI
                        for (idx in 0 until 4) {
                            val a = orbitAngle + idx * (PI / 2.0)
                            val px = centerX + cos(a).toFloat() * ringRadius
                            val py = centerY + bobPx + sin(a).toFloat() * (ringRadius * 0.62f)
                            drawRect(
                                color = if (idx % 2 == 0) primaryAccent else secondaryAccent,
                                topLeft = Offset(px - unit * 0.35f, py - unit * 0.35f),
                                size = Size(unit * 0.7f, unit * 0.7f),
                            )
                        }
                    }

                    // Helper to paint crisp pixel-art blocks anchored to (centerX, centerY + bobPx)
                    fun pxRect(col: Float, row: Float, cw: Float, rh: Float, color: Color) {
                        drawRect(
                            color = color,
                            topLeft = Offset(centerX + col * unit, centerY + bobPx + row * unit),
                            size = Size(cw * unit, rh * unit),
                        )
                    }

                    // Cyber-Hood & Cloak Shoulders (Vera Emerald Botanical / QAZ Deep Indigo)
                    val hoodDark = if (isVera) Color(0xFF0A3327) else Color(0xFF151E3E)
                    val hoodMid = if (isVera) Color(0xFF135E45) else Color(0xFF283A73)
                    val hoodTrim = primaryAccent
                    val hairColor = if (isVera) Color(0xFF1F2B28) else Color(0xFF1A1736)
                    val skinBase = if (isVera) Color(0xFFF3D5C2) else Color(0xFFE7ECF8)

                    // Shoulders / Tunic
                    pxRect(-4.5f, 3.0f, 9.0f, 3.5f, hoodDark)
                    pxRect(-3.5f, 3.0f, 7.0f, 2.5f, hoodMid)
                    pxRect(-1.0f, 3.5f, 2.0f, 1.2f, hoodTrim) // Emblem clasp

                    // Hood Crown & Outer Frame
                    pxRect(-4.5f, -5.0f, 9.0f, 8.2f, hoodDark)
                    pxRect(-4.0f, -4.5f, 8.0f, 1.0f, hoodTrim)
                    pxRect(-3.8f, -3.5f, 7.6f, 6.4f, hoodMid)

                    // Botanical Leaf Crown / QAZ Gemstone Crest
                    pxRect(-2.0f, -5.8f, 1.4f, 1.0f, secondaryAccent)
                    pxRect(0.6f, -5.8f, 1.4f, 1.0f, secondaryAccent)
                    pxRect(-0.7f, -6.2f, 1.4f, 1.2f, stateAccent)

                    // Face & Hair Bangs
                    pxRect(-3.0f, -2.6f, 6.0f, 5.2f, skinBase)
                    pxRect(-3.2f, -3.0f, 6.4f, 1.3f, hairColor)
                    pxRect(-3.4f, -2.0f, 0.9f, 4.4f, hairColor)
                    pxRect(2.5f, -2.0f, 0.9f, 4.4f, hairColor)

                    // Expressive Brows (react to FACS brow_raise / ERROR)
                    val browOffsetY = if (activityState == QazAvatarActivityState.ERROR) 0.25f else -browRaise * 0.45f
                    pxRect(-2.3f, -1.35f + browOffsetY, 1.7f, 0.35f, hairColor)
                    pxRect(0.6f, -1.35f + browOffsetY, 1.7f, 0.35f, hairColor)

                    // Luminous Anime Pixel Eyes (blinks subtly when not Reduced Motion)
                    val isBlinking = !reducedMotion && phase > 0.94f
                    val eyeColor = if (activityState == QazAvatarActivityState.ERROR) QazCoral else primaryAccent
                    if (isBlinking) {
                        pxRect(-2.2f, -0.2f, 1.6f, 0.35f, hairColor)
                        pxRect(0.6f, -0.2f, 1.6f, 0.35f, hairColor)
                    } else {
                        pxRect(-2.2f, -0.7f, 1.6f, 1.4f, Color(0xFF0A0E17))
                        pxRect(0.6f, -0.7f, 1.6f, 1.4f, Color(0xFF0A0E17))
                        pxRect(-2.0f, -0.5f, 1.2f, 1.0f, eyeColor)
                        pxRect(0.8f, -0.5f, 1.2f, 1.0f, eyeColor)
                        // Specular star highlights
                        pxRect(-1.9f, -0.5f, 0.45f, 0.45f, Color.White)
                        pxRect(0.9f, -0.5f, 0.45f, 0.45f, Color.White)
                    }

                    // Live Viseme Mouth (driven by QazAvatarRigContract jaw_open & lip_smile)
                    val mouthHeight = (0.35f + jawOpen * 0.95f).coerceIn(0.35f, 1.35f)
                    val mouthWidth = if (smile > 0.4f) 2.2f else 1.6f
                    val mouthColor = if (jawOpen > 0.2f) Color(0xFF2B1322) else Color(0xFF5A3736)
                    pxRect(-mouthWidth / 2f, 1.25f, mouthWidth, mouthHeight, mouthColor)
                    if (jawOpen > 0.35f) {
                        pxRect(-mouthWidth * 0.3f, 1.35f, mouthWidth * 0.6f, mouthHeight * 0.45f, stateAccent.copy(alpha = 0.85f))
                    }

                    // Right-Side Live 39-Bone Rig Schematic & FACS Channel Meters
                    val rigLeft = w * 0.62f
                    val rigTop = h * 0.14f
                    val rigWidth = w * 0.34f
                    val rigHeight = h * 0.72f
                    drawRoundRect(
                        color = Color(tokens.surfaceArgb).copy(alpha = 0.86f),
                        topLeft = Offset(rigLeft, rigTop),
                        size = Size(rigWidth, rigHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                    drawRoundRect(
                        color = secondaryAccent.copy(alpha = 0.45f),
                        topLeft = Offset(rigLeft, rigTop),
                        size = Size(rigWidth, rigHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.2f),
                    )

                    // Mini 39-bone articulated spine/arms/head diagram
                    val skelCx = rigLeft + rigWidth * 0.30f
                    val headY = rigTop + rigHeight * 0.22f
                    val chestY = rigTop + rigHeight * 0.44f
                    val pelvisY = rigTop + rigHeight * 0.68f
                    val footY = rigTop + rigHeight * 0.88f
                    val boneLine = secondaryAccent.copy(alpha = 0.88f)
                    drawLine(boneLine, Offset(skelCx, headY), Offset(skelCx, pelvisY), strokeWidth = 2.5f)
                    drawLine(boneLine, Offset(skelCx - 16f, chestY + 6f), Offset(skelCx + 16f, chestY + 6f), strokeWidth = 2.2f)
                    drawLine(boneLine, Offset(skelCx, pelvisY), Offset(skelCx - 10f, footY), strokeWidth = 2.2f)
                    drawLine(boneLine, Offset(skelCx, pelvisY), Offset(skelCx + 10f, footY), strokeWidth = 2.2f)
                    listOf(
                        Offset(skelCx, headY),
                        Offset(skelCx, chestY),
                        Offset(skelCx, pelvisY),
                        Offset(skelCx - 16f, chestY + 6f),
                        Offset(skelCx + 16f, chestY + 6f),
                    ).forEach { joint ->
                        drawCircle(color = stateAccent, radius = 3.2f, center = joint)
                    }

                    // Live FACS Channel Activity Bars on right half of telemetry inset
                    val barLeft = rigLeft + rigWidth * 0.56f
                    val barMaxW = (rigWidth * 0.36f).coerceAtLeast(16f)
                    val channels = listOf(
                        "jaw" to jawOpen,
                        "sm" to smile,
                        "br" to browRaise,
                        "vis" to (QazAvatarRigContract.VISEME_MAP[liveFrame.activeViseme] ?: 0f),
                    )
                    channels.forEachIndexed { idx, (_, value) ->
                        val by = rigTop + rigHeight * (0.20f + idx * 0.19f)
                        drawRoundRect(
                            color = Color(tokens.foundationBgArgb),
                            topLeft = Offset(barLeft, by),
                            size = Size(barMaxW, 7.dp.toPx()),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        drawRoundRect(
                            color = if (idx == 0) primaryAccent else stateAccent,
                            topLeft = Offset(barLeft, by),
                            size = Size((barMaxW * value.coerceIn(0.08f, 1f)), 7.dp.toPx()),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                }
            }

            // Live 39-Bone & VFX Telemetry Strip (merged semantics for crisp screen-reader & test access)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("vera_stage_telemetry_readout"),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f),
                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "39 Bones · Viseme ${liveFrame.activeViseme} · VFX ${effectiveVfx.id.uppercase()} · Cap ${liveFrame.targetFpsCap}fps",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = primaryAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Spoken [CC] Captions Transcript Strip (A11y Policy)
            if (captionsEnabled) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("vera_stage_caption_banner"),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(tokens.foundationBgArgb),
                    border = BorderStroke(1.dp, secondaryAccent.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ClosedCaption,
                            contentDescription = "Spoken Companion Captions",
                            tint = secondaryAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "[CC] $captionTranscript",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Interactive Activity-State & Accessibility Controls (all >= 48dp touch targets)
            if (showFullControls) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        QazAvatarActivityState.IDLE,
                        QazAvatarActivityState.LISTENING,
                        QazAvatarActivityState.THINKING,
                        QazAvatarActivityState.SPEAKING,
                        QazAvatarActivityState.CELEBRATING,
                        QazAvatarActivityState.ERROR,
                    ).forEach { candidate ->
                        FilterChip(
                            selected = activityState == candidate,
                            onClick = { onSelectActivityState(candidate) },
                            label = { Text(candidate.id.replaceFirstChar { it.uppercase() }) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vera_stage_state_${candidate.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryAccent.copy(alpha = 0.22f),
                                selectedLabelColor = primaryAccent,
                            ),
                        )
                    }

                    FilterChip(
                        selected = reducedMotion,
                        onClick = onToggleReducedMotion,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AccessibilityNew,
                                contentDescription = "Toggle Reduced Motion",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(if (reducedMotion) "Reduced Motion ON" else "Reduced Motion") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vera_stage_reduced_motion_chip"),
                    )

                    FilterChip(
                        selected = captionsEnabled,
                        onClick = onToggleCaptions,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.ClosedCaption,
                                contentDescription = "Toggle Companion Captions",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(if (captionsEnabled) "Captions ON" else "Captions OFF") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vera_stage_captions_chip"),
                    )
                }
            }
        }
    }
}
