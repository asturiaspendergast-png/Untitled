package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.core.QazAudioBus
import com.example.qaz.core.QazAudioBusState
import com.example.qaz.core.QazAudioPlayDecision
import com.example.qaz.core.QazSoundEffect
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

private val PREVIEW_CUES: List<Pair<String, QazSoundEffect>> = listOf(
    "Boot Chime" to QazSoundEffect.BOOT_CHIME,
    "File Save" to QazSoundEffect.FILE_SAVE,
    "Model Ready" to QazSoundEffect.MODEL_READY,
    "Companion" to QazSoundEffect.COMPANION_CHIRP,
    "Message" to QazSoundEffect.MESSAGE_CHIME,
    "Terminal Bell" to QazSoundEffect.TERMINAL_BELL,
)

/**
 * Wave 11 (MD-06) — Interactive Multi-Bus Gain/Mute Mixer & 44.1kHz Stereo Authored Sound-Bank Preview Panel.
 */
@Composable
fun QazAudioMixerAndSoundBankSheet(
    audioBusStates: Map<QazAudioBus, QazAudioBusState>,
    accentColor: Color,
    onToggleAudioBusMute: (QazAudioBus) -> Unit,
    onSetAudioBusGain: (QazAudioBus, Float) -> Unit,
    onPreviewAuthoredSoundCue: (QazSoundEffect) -> QazAudioPlayDecision,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastDecision by remember { mutableStateOf<Pair<QazSoundEffect, QazAudioPlayDecision>?>(null) }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_sound_bank_mixer_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = accentColor,
                    )
                    Column {
                        Text(
                            text = "Multi-Bus Mixer & 44.1kHz Stereo Sound Bank",
                            style = MaterialTheme.typography.titleSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Priority preemption (max 4 voices), cooldowns, and transient music ducking",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("qaz_sound_bank_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Multi-Bus Mixer and Sound Bank",
                        tint = QazCoral,
                    )
                }
            }

            // Per-Bus Gain Sliders + Mute Toggles
            QazAudioBus.entries.forEach { bus ->
                val state = audioBusStates[bus] ?: QazAudioBusState(bus, 1.0f, false, 1.0f)
                val isDucked = !state.muted && state.effectiveGain < state.gain - 0.01f
                val busTint = when (bus) {
                    QazAudioBus.MUSIC -> accentColor
                    QazAudioBus.SFX -> QazEmerald
                    QazAudioBus.AMBIENT -> QazViolet
                    QazAudioBus.UI_CUES -> QazCyan
                }
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (state.muted) QazCoral.copy(alpha = 0.5f) else QazBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = { onToggleAudioBusMute(bus) },
                            modifier = Modifier.testTag("qaz_mixer_mute_${bus.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = if (state.muted) {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = if (state.muted) "Unmute ${bus.label}" else "Mute ${bus.label}",
                                tint = if (state.muted) QazCoral else busTint,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = bus.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.muted) QazCoral else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = buildString {
                                        append(if (state.muted) "MUTED" else "${(state.gain * 100f).toInt()}%")
                                        if (isDucked) append(" · DUCKED")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = when {
                                        state.muted -> QazCoral
                                        isDucked -> QazAmber
                                        else -> busTint
                                    },
                                )
                            }
                            Slider(
                                value = state.gain.coerceIn(0f, 1f),
                                onValueChange = { onSetAudioBusGain(bus, it) },
                                enabled = !state.muted,
                                colors = SliderDefaults.colors(
                                    thumbColor = busTint,
                                    activeTrackColor = busTint,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qaz_mixer_gain_${bus.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Authored Stereo SFX Preview Row
            Text(
                text = "Authored Stereo SFX Cues (44.1kHz PCM):",
                style = MaterialTheme.typography.labelMedium,
                color = QazCyan,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PREVIEW_CUES.forEach { (label, effect) ->
                    OutlinedButton(
                        onClick = {
                            val decision = onPreviewAuthoredSoundCue(effect)
                            lastDecision = effect to decision
                        },
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_sfx_preview_${effect.name.lowercase()}"),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            lastDecision?.let { (effect, decision) ->
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (decision.allowed) QazEmerald.copy(alpha = 0.55f) else QazAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_sfx_policy_readout"),
                ) {
                    Text(
                        text = buildString {
                            append(if (decision.allowed) "PLAYED " else "BLOCKED ")
                            append("${effect.label} · bus=${decision.targetBus.label}")
                            append(" · prio=${decision.priority.label}")
                            append(" · gain=${(decision.effectiveGain * 100f).toInt()}%")
                            if (decision.shouldDuckMusic) append(" · ducks MUSIC")
                            append(" (${decision.reason})")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (decision.allowed) QazEmerald else QazAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
