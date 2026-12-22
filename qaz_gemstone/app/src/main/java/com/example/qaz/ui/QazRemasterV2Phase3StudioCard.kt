package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazProgrammerKeymapModel
import com.example.qaz.contracts.QazProgrammerModifier
import com.example.qaz.engines.QazRemasterV2Phase3TerminalEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 3 (`RV2.03`) Studio Card:
 * Multi-Platform Terminal PTY Backends (Android / Linux / Win11 ConPTY) & 6-Layout Programmer Keyboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase3StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.03 Multi-Platform Terminal & 6-Layout Programmer Keyboard ready.\n" +
                "Verify honest PTY vs PIPE SHELL modes, CMake 3-OS split (Android/UNIX/Win32 ConPTY), or VT chord encoding below."
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase3_terminal_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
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
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = "Remaster v2.0 Phase 3 Multi-Platform Terminal and Programmer Keyboard",
                        tint = QazEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 3 Terminal & Keyboard",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Android PTY · Linux POSIX · Win11 ConPTY · 6-Layout Keymap",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.03 P0",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazRemasterV2Phase3TerminalEngine.runPhase3TerminalAudit(context)
                        consoleOutput = QazRemasterV2Phase3TerminalEngine.formatCliReport(
                            report = rep,
                            includeMatrix = false,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase3_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 3 Terminal and Keyboard Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 3 Audit")
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase3TerminalEngine.formatBackendMatrix()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase3_backends_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = "Inspect 3-OS Native PTY Backend Matrix",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("3-OS PTY Matrix", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase3TerminalEngine.formatProgrammerKeyboardSummary()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase3_keymap_button"),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Keyboard,
                        contentDescription = "Inspect 6-Layout Programmer Keyboard Model",
                        tint = QazMagenta,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("6-Layout Keymap", color = QazMagenta)
                }

                OutlinedButton(
                    onClick = {
                        val ctrlC = QazProgrammerKeymapModel.encodeChord("c", setOf(QazProgrammerModifier.CTRL))
                        val ctrlD = QazProgrammerKeymapModel.encodeChord("d", setOf(QazProgrammerModifier.CTRL))
                        val altLeft = QazProgrammerKeymapModel.encodeChord("LEFT", setOf(QazProgrammerModifier.ALT))
                        val f12 = QazProgrammerKeymapModel.encodeChord("F12", emptySet())
                        consoleOutput = buildString {
                            appendLine("=== LIVE PROGRAMMER CHORD & VT ENCODER TEST ===")
                            appendLine("Ctrl+C   -> 0x${ctrlC[0].code.toString(16).padStart(2, '0').uppercase()} (SIGINT)")
                            appendLine("Ctrl+D   -> 0x${ctrlD[0].code.toString(16).padStart(2, '0').uppercase()} (EOF)")
                            appendLine("Alt+Left -> ${altLeft.replace("\u001B", "ESC")}")
                            append("F12      -> ${f12.replace("\u001B", "ESC")}")
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase3_chord_test_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = "Run Programmer VT Chord Encoder Test",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Test VT Chords", color = QazAmber)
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
                        .testTag("rv2_phase3_output_console"),
                )
            }
        }
    }
}
