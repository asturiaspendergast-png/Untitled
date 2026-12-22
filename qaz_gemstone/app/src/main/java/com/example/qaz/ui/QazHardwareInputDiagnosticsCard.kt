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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazHardwareShortcutAction
import com.example.qaz.engines.QazInputAndPostureObserver
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private data class ShortcutProbeSpec(
    val id: String,
    val label: String,
    val key: Key,
    val ctrl: Boolean,
    val shift: Boolean,
)

/**
 * Wave 16 Interactive Surface — Live Hardware Input, Pointer/Stylus Discovery &
 * External Keyboard Shortcut Verifier (AD-05, UX-03).
 */
@Composable
fun QazHardwareInputDiagnosticsCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var liveInput by remember(context) {
        mutableStateOf(QazInputAndPostureObserver.inspectInputDevices(context))
    }
    var lastProbeSummary by remember {
        mutableStateOf("Tap any hardware shortcut below to verify deterministic shell dispatch.")
    }

    val probes = remember {
        listOf(
            ShortcutProbeSpec("ctrl_k", "Ctrl+K", Key.K, ctrl = true, shift = false),
            ShortcutProbeSpec("ctrl_shift_t", "Ctrl+Shift+T", Key.T, ctrl = true, shift = true),
            ShortcutProbeSpec("ctrl_shift_l", "Ctrl+Shift+L", Key.L, ctrl = true, shift = true),
            ShortcutProbeSpec("ctrl_2", "Ctrl+2", Key.Two, ctrl = true, shift = false),
            ShortcutProbeSpec("ctrl_4", "Ctrl+4", Key.Four, ctrl = true, shift = false),
            ShortcutProbeSpec("esc", "Esc", Key.Escape, ctrl = false, shift = false),
        )
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_hw_input_diagnostics_card"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hardware Input & Shortcut Inspector",
                        style = MaterialTheme.typography.titleSmall,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Read-only Android InputManager discovery (zero extra permissions) + external shortcut verifier.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = {
                        liveInput = QazInputAndPostureObserver.inspectInputDevices(context)
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_hw_input_refresh_btn"),
                ) {
                    Text("Refresh", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InputCapabilityPill(
                    label = if (liveInput.hasHardwareKeyboard) "HW KEYBOARD: YES" else "HW KEYBOARD: NO",
                    active = liveInput.hasHardwareKeyboard,
                    testTag = "qaz_hw_input_kb_pill",
                )
                InputCapabilityPill(
                    label = if (liveInput.hasPointerOrMouse) "POINTER/DEX: YES" else "POINTER/DEX: NO",
                    active = liveInput.hasPointerOrMouse,
                    testTag = "qaz_hw_input_pointer_pill",
                )
                InputCapabilityPill(
                    label = if (liveInput.hasStylus) "STYLUS: YES" else "STYLUS: NO",
                    active = liveInput.hasStylus,
                    testTag = "qaz_hw_input_stylus_pill",
                )
            }

            Text(
                text = "Active Mode: ${liveInput.keyboardNavigationHint}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = QazAmber,
                modifier = Modifier.testTag("qaz_hw_input_hint_text"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                probes.forEach { probe ->
                    OutlinedButton(
                        onClick = {
                            val resolved = QazInputAndPostureObserver.resolveShortcut(
                                key = probe.key,
                                isCtrlPressed = probe.ctrl,
                                isShiftPressed = probe.shift,
                            )
                            lastProbeSummary = "${probe.label} -> ${formatHardwareShortcutAction(resolved)}"
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_hw_shortcut_probe_${probe.id}"),
                    ) {
                        Text(
                            text = probe.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazMagenta,
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qaz_hw_input_shortcut_result"),
            ) {
                Text(
                    text = lastProbeSummary,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazEmerald,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun InputCapabilityPill(
    label: String,
    active: Boolean,
    testTag: String,
) {
    val accent = if (active) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        color = accent.copy(alpha = if (active) 0.18f else 0.08f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

internal fun formatHardwareShortcutAction(action: QazHardwareShortcutAction): String = when (action) {
    QazHardwareShortcutAction.ToggleCommandPalette -> "ToggleCommandPalette (Ctrl+K Deck)"
    QazHardwareShortcutAction.ToggleThemeMode -> "ToggleThemeMode (Contrast/Theme)"
    QazHardwareShortcutAction.OpenQazLink -> "OpenQazLink (Encrypted Sync Hub)"
    QazHardwareShortcutAction.DismissOverlay -> "DismissOverlay (Close Modal/Drawer)"
    is QazHardwareShortcutAction.JumpWorkspace -> "JumpWorkspace(${action.route.name})"
    QazHardwareShortcutAction.None -> "None"
}
