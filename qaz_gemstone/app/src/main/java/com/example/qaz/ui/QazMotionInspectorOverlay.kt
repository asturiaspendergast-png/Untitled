package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.motion.MotionDiagnosticsState
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * Developer overlay for inspecting live two-stage bubble animation state,
 * last duration, and dropped-frame telemetry (Roadmap 194, 195).
 */
@Composable
fun QazMotionInspectorOverlay(
    diagnostics: MotionDiagnosticsState,
    policy: MotionPolicySnapshot,
    onToggleRecordDroppedFrames: (Boolean) -> Unit,
    onResetDroppedFrames: () -> Unit,
    onRecordFrameDelta: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(diagnostics.recordDroppedFrames) {
        if (!diagnostics.recordDroppedFrames) return@LaunchedEffect
        var prevNanos = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (prevNanos != 0L) {
                val deltaMs = (now - prevNanos) / 1_000_000f
                onRecordFrameDelta(deltaMs)
            }
            prevNanos = now
        }
    }

    Surface(
        color = QazSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("motion_inspector_overlay"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Motion Inspector · ${diagnostics.activeStage.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazMagenta,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("motion_inspector_close_btn"),
                ) {
                    Text("Hide", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
            }
            Text(
                text = "Preset: ${policy.preset.label} · Scale: ${"%.2f".format(policy.effectiveDurationScale)}x · " +
                    "Reduced: ${policy.isReducedMotion} · Cap: ${policy.maxConcurrentReveals}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Last: ${diagnostics.lastEvent?.semanticId ?: "none"} (${diagnostics.lastDurationMs}ms) · " +
                    "Done: ${diagnostics.completedEventCount} · Cancel: ${diagnostics.cancelledEventCount}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = QazCyan,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Drop Counter: ${diagnostics.droppedFrameCount} (last ${"%.1f".format(diagnostics.lastFrameDeltaMs)}ms)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (diagnostics.droppedFrameCount > 0) QazAmber else QazEmerald,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = diagnostics.recordDroppedFrames,
                    onCheckedChange = onToggleRecordDroppedFrames,
                    modifier = Modifier.testTag("motion_inspector_drop_switch"),
                )
                OutlinedButton(
                    onClick = onResetDroppedFrames,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("motion_inspector_reset_btn"),
                ) {
                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * First-run sound preference prompt letting the operator pick Full Sound, Quiet UI,
 * or Silent Boot right away (Roadmap 190).
 */
@Composable
fun QazFirstRunSoundPromptCard(
    onEnableFullSound: () -> Unit,
    onEnableQuietUi: () -> Unit,
    onEnableSilentBoot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazSurface.copy(alpha = 0.90f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.60f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("desktop_sound_onboarding_prompt"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "UI Sound:",
                style = MaterialTheme.typography.labelSmall,
                color = QazEmerald,
                fontWeight = FontWeight.Bold,
            )
            Button(
                onClick = onEnableFullSound,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("sound_prompt_full_btn"),
            ) {
                Text("Full", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onEnableQuietUi,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                border = BorderStroke(1.dp, QazCyan),
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("sound_prompt_quiet_btn"),
            ) {
                Text("Quiet", style = MaterialTheme.typography.labelSmall, color = QazCyan)
            }
            OutlinedButton(
                onClick = onEnableSilentBoot,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("sound_prompt_silent_boot_btn"),
            ) {
                Text("No Boot", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
