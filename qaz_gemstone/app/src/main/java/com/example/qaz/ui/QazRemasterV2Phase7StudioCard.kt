package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazAvatarActivityState
import com.example.qaz.contracts.QazAvatarRenderMode
import com.example.qaz.contracts.QazAvatarRigContract
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.contracts.QazVfxQualityPreset
import com.example.qaz.engines.QazRemasterV2Phase7AvatarBakeoffEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 7 (`RV2.07`) Studio Card:
 * Live Renderer-Neutral Pixel Companion / 39-Bone Rig Canvas Preview,
 * External Asset Recovery Audit, and Honest Godot 4.x vs Filament Bake-Off Gate.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase7StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeState by remember { mutableStateOf(QazAvatarActivityState.IDLE) }
    var reducedMotion by remember { mutableStateOf(false) }
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.07 Avatar Rig Contract v1.0.0 & Godot/Filament Bake-Off Gate ready.\n" +
                "Live Pixel Companion fallback active (0 external Godot/.glb assets on disk). Tap a state chip or run an audit below."
        )
    }

    val liveFrame = remember(activeState) {
        QazAvatarRigContract.buildStateFrame(
            personaId = QazPersonaId.VERA_BISHOP,
            requestedMode = QazAvatarRenderMode.MOBILE_3D,
            activityState = activeState,
            externalGlbAvailable = false,
            lowMemoryMode = false,
            viseme = when (activeState) {
                QazAvatarActivityState.SPEAKING -> "AA"
                QazAvatarActivityState.EXPLAINING -> "EE"
                QazAvatarActivityState.CELEBRATING -> "OH"
                else -> "SIL"
            },
        )
    }
    val effectiveVfx = remember(reducedMotion) {
        QazAvatarRigContract.resolveEffectiveVfx(
            requested = QazVfxQualityPreset.BALANCED,
            reducedMotionEnabled = reducedMotion,
            thermalThrottled = false,
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase7_avatar_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                        contentDescription = "Remaster v2.0 Phase 7 Avatar Rig and Renderer Bake-Off",
                        tint = QazCyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 7 Avatar Bake-Off",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "39-Bone Rig v1.0.0 · Pixel Fallback · Godot 4.x vs Filament",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.07 P1",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Live Renderer-Neutral Pixel Companion + 39-Bone Skeleton Preview Surface
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rv2_phase7_pixel_preview_canvas"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "LIVE PIXEL FALLBACK · ${liveFrame.activityState.label.uppercase()} · viseme=${liveFrame.activeViseme}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazCyan,
                        )
                        Text(
                            text = "VFX=${effectiveVfx.id.uppercase()} · 0 .GLB",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazAmber,
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                    ) {
                        val bgBrush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0B1324), Color(0xFF151E38), Color(0xFF0D1629)),
                        )
                        drawRoundRect(
                            brush = bgBrush,
                            cornerRadius = CornerRadius(18f, 18f),
                            size = size,
                        )
                        // Left: Pixel Companion Portrait consuming live QazAvatarStateFrame
                        val faceCenter = Offset(size.width * 0.25f, size.height * 0.50f)
                        val faceR = size.height * 0.32f
                        val accent = when (liveFrame.activityState) {
                            QazAvatarActivityState.CELEBRATING -> QazEmerald
                            QazAvatarActivityState.SPEAKING -> QazMagenta
                            QazAvatarActivityState.THINKING -> QazAmber
                            QazAvatarActivityState.ERROR -> Color(0xFFFF6B6B)
                            else -> QazCyan
                        }
                        if (effectiveVfx != QazVfxQualityPreset.OFF) {
                            drawCircle(
                                color = accent.copy(alpha = 0.18f),
                                radius = faceR * 1.32f,
                                center = faceCenter,
                            )
                        }
                        drawCircle(
                            color = accent.copy(alpha = 0.85f),
                            radius = faceR,
                            center = faceCenter,
                            style = Stroke(width = 3f),
                        )
                        val gazeX = liveFrame.gazeTargetNormalized.first * faceR * 0.22f
                        val gazeY = -liveFrame.gazeTargetNormalized.second * faceR * 0.20f
                        val eyeH = (1f - liveFrame.blinkWeight * 0.7f) * faceR * 0.16f
                        drawOval(
                            color = accent,
                            topLeft = Offset(faceCenter.x - faceR * 0.42f + gazeX, faceCenter.y - faceR * 0.24f + gazeY),
                            size = Size(faceR * 0.24f, eyeH.coerceAtLeast(3f)),
                        )
                        drawOval(
                            color = accent,
                            topLeft = Offset(faceCenter.x + faceR * 0.18f + gazeX, faceCenter.y - faceR * 0.24f + gazeY),
                            size = Size(faceR * 0.24f, eyeH.coerceAtLeast(3f)),
                        )
                        val jawOpen = liveFrame.facialChannels["jaw_open"] ?: 0.0f
                        val mouthW = faceR * (0.48f + (liveFrame.facialChannels["lip_smile"] ?: 0f) * 0.25f)
                        val mouthH = (faceR * 0.08f + jawOpen * faceR * 0.34f).coerceAtLeast(3f)
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(faceCenter.x - mouthW / 2f, faceCenter.y + faceR * 0.22f),
                            size = Size(mouthW, mouthH),
                            cornerRadius = CornerRadius(6f, 6f),
                        )

                        // Right: 39-Bone Rig Telemetry Silhouette (Root -> Pelvis -> Spine -> Head + Arms/Legs)
                        val rigX = size.width * 0.70f
                        val topY = size.height * 0.16f
                        val botY = size.height * 0.86f
                        val h = botY - topY
                        val headPt = Offset(rigX, topY + h * 0.10f)
                        val chestPt = Offset(rigX, topY + h * 0.34f)
                        val pelvisPt = Offset(rigX, topY + h * 0.56f)
                        val lHand = Offset(rigX - size.width * 0.11f, topY + h * 0.52f)
                        val rHand = Offset(rigX + size.width * 0.11f, topY + h * 0.52f)
                        val lFoot = Offset(rigX - size.width * 0.06f, botY)
                        val rFoot = Offset(rigX + size.width * 0.06f, botY)

                        val boneColor = QazViolet.copy(alpha = 0.90f)
                        drawLine(boneColor, headPt, chestPt, strokeWidth = 3f)
                        drawLine(boneColor, chestPt, pelvisPt, strokeWidth = 3f)
                        drawLine(boneColor, chestPt, lHand, strokeWidth = 2.5f)
                        drawLine(boneColor, chestPt, rHand, strokeWidth = 2.5f)
                        drawLine(boneColor, pelvisPt, lFoot, strokeWidth = 2.5f)
                        drawLine(boneColor, pelvisPt, rFoot, strokeWidth = 2.5f)
                        listOf(headPt, chestPt, pelvisPt, lHand, rHand, lFoot, rFoot).forEach { pt ->
                            drawCircle(color = QazCyan, radius = 4.5f, center = pt)
                        }
                    }
                }
            }

            // State Stream Switcher + Reduced Motion Toggle (48dp touch targets)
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
                ).forEach { st ->
                    FilterChip(
                        selected = activeState == st,
                        onClick = { activeState = st },
                        label = { Text(st.id.uppercase()) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rv2_phase7_state_${st.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazCyan.copy(alpha = 0.22f),
                            selectedLabelColor = QazCyan,
                        ),
                    )
                }
                FilterChip(
                    selected = reducedMotion,
                    onClick = { reducedMotion = !reducedMotion },
                    label = { Text(if (reducedMotion) "VFX: OFF" else "Reduce Motion") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase7_reduced_motion_chip"),
                )
            }

            // Phase 7 Action Buttons (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazRemasterV2Phase7AvatarBakeoffEngine.runPhase7Audit(context)
                        consoleOutput = QazRemasterV2Phase7AvatarBakeoffEngine.formatCliReport(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase7_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 7 Avatar Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 7 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase7AvatarBakeoffEngine.runPhase7Audit(context)
                        consoleOutput = QazRemasterV2Phase7AvatarBakeoffEngine.formatRigAndFacsSummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase7_rig_button"),
                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccessibilityNew,
                        contentDescription = "Inspect 39-Bone Avatar Rig and FACS Channels",
                        tint = QazViolet,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("39-Bone Rig & FACS", color = QazViolet)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase7AvatarBakeoffEngine.runPhase7Audit(context)
                        consoleOutput = QazRemasterV2Phase7AvatarBakeoffEngine.formatBakeoffSummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase7_bakeoff_button"),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Compare,
                        contentDescription = "Inspect Godot vs Filament Renderer Bake-Off Gate",
                        tint = QazEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Godot vs Filament", color = QazEmerald)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase7AvatarBakeoffEngine.runPhase7Audit(context)
                        consoleOutput = QazRemasterV2Phase7AvatarBakeoffEngine.formatAssetRecoverySummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase7_assets_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOff,
                        contentDescription = "Inspect Missing External Godot and GLB Asset Recovery Status",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Asset Recovery", color = QazAmber)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = consoleOutput,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .testTag("rv2_phase7_output_console"),
                )
            }
        }
    }
}
