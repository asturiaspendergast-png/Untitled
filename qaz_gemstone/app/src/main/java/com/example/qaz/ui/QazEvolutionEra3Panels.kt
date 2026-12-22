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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.Terminal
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
import androidx.compose.runtime.collectAsState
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
import com.example.qaz.engines.QazCommandIntrospectionEngine
import com.example.qaz.engines.QazCpp20SafetyDiagnosticsEngine
import com.example.qaz.engines.QazHardwareInputErgonomicsEngine
import com.example.qaz.engines.QazParameterizedMacroRecipeEngine
import com.example.qaz.engines.QazSessionRedactionExportEngine
import com.example.qaz.engines.QazShellPipelineSemanticsEngine
import com.example.qaz.engines.QazStructuredStdoutViewEngine
import com.example.qaz.engines.QazTerminalMuxSessionEngine
import com.example.qaz.engines.QazThermalAndFrameGovernor
import com.example.qaz.engines.QazVimMultiBufferMarksEngine
import com.example.qaz.engines.QazVtAnsiUnicodeEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private enum class QazEra3SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0201–0250"),
    PART_2("part2", "Part 2 · 0251–0300"),
}

/**
 * Q Evolution Era 3 (QE.0201–QE.0300 — 100% Complete): Terminal Shell, VT/ANSI & Developer Workbench.
 *
 * Exposes all 10 Era 3 pillars via a compact 2-part switcher with 48dp touch targets:
 *  - Part 1 (QE.0201–0250): VT100/ANSI & Unicode, Native Terminal Mux, UNIX Pipes & Redirection,
 *    Parameterized Macro Recipes, Command Introspection & Man Pages.
 *  - Part 2 (QE.0251–0300): Vim Multi-Buffer & Marks, C++20 Safety Diagnostics, Structured Stdout
 *    Views, Secret-Redacting Session Export, Hardware Keyboard & Pointer Ergonomics.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra3TerminalWorkbenchCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val governor by QazThermalAndFrameGovernor.state.collectAsState()
    val (scrollCap, _) = QazVtAnsiUnicodeEngine.activeScrollbackCap()
    var activePart by remember { mutableStateOf(QazEra3SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 3 COMPLETE (QE.0201–QE.0300 · 10/10 Terminal Workbench pillars) · Switch between Part 1 & Part 2 tools below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era3_terminal_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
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
                        contentDescription = "Q Evolution Era 3 Terminal Workbench",
                        tint = QazCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 3 · Terminal Workbench (QE.0201–0300)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 Era 3 pillars complete · Thermal: ${governor.profile.label} · Scrollback cap: $scrollCap lines",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "300/1000 QE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Compact 2-part selector
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QazEra3SubPart.entries.forEach { part ->
                    val selected = activePart == part
                    FilterChip(
                        selected = selected,
                        onClick = { activePart = part },
                        label = {
                            Text(
                                text = part.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazCyan.copy(alpha = 0.22f),
                            selectedLabelColor = QazCyan,
                        ),
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activePart == QazEra3SubPart.PART_1) {
                    Button(
                        onClick = {
                            val rep = QazVtAnsiUnicodeEngine.runFidelityAudit(context)
                            consoleOutput = "QE.0201–0210 VT/ANSI: ${rep.passedChecks}/${rep.totalChecks} PASSED · " +
                                "TrueColor=${rep.trueColorVerified} · OSC blocked=${rep.oscInjectionBlockedCount} · " +
                                "Unicode=${rep.unicodeWidthMatrixPassed} · cap=${rep.thermalScrollbackCap} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_vt_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = "Audit VT100 ANSI and Unicode Width",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("VT/ANSI Audit")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazTerminalMuxSessionEngine.runMuxAudit(context)
                            consoleOutput = "QE.0211–0220 Native Mux: ${rep.tabCount}/${rep.maxTabsCeiling} tabs · " +
                                "${rep.totalPaneCount} panes (cap ${rep.maxPanesPerTabCeiling}/tab) · " +
                                "roundTrip=${rep.persistenceRoundTripPassed} · ceilingGuard=${rep.ceilingGuardPassed} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_mux_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dashboard,
                            contentDescription = "Audit Multi-Pane Terminal Mux",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Terminal Mux", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazShellPipelineSemanticsEngine.runPipelineAudit(context)
                            consoleOutput = "QE.0221–0230 UNIX Pipes: ${rep.passedChecks}/${rep.totalChecks} PASSED · " +
                                "pipes=${rep.pipeChainVerified} · shortCircuit=${rep.shortCircuitVerified} · " +
                                "L1/traversal guard=${rep.redirectContainmentVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_pipes_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountTree,
                            contentDescription = "Audit UNIX Pipe and Redirection Semantics",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Pipe Semantics", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazParameterizedMacroRecipeEngine.runMacroAudit(context)
                            consoleOutput = "QE.0231–0240 Macro Recipes: ${rep.builtInRecipeCount} built-in + ${rep.customRecipeCount} custom · " +
                                "expansion=${rep.expansionVerified} · injectionGuard=${rep.injectionGuardVerified} · " +
                                "stepCap=${rep.stepCapGuardVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_macros_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = "Audit Parameterized Macro Recipes",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Macro Recipes", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazCommandIntrospectionEngine.runIntrospectionAudit(context)
                            consoleOutput = "QE.0241–0250 CLI Docs: ${rep.totalRegisteredCommands} cmds · ${rep.totalAliases} aliases · " +
                                "groups=${rep.groupsCovered}/${rep.totalGroups} · dupes=${rep.duplicatePrimaryNames.size} · " +
                                "manual=L3/${rep.manualRelativePath} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_man_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = "Audit CLI Registry and Export Manual",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("CLI Man & Docs", color = QazCyan)
                    }
                } else {
                    Button(
                        onClick = {
                            val rep = QazVimMultiBufferMarksEngine.runVimIdeAudit(context)
                            consoleOutput = "QE.0251–0260 Vim IDE: ${rep.marksPersistedCount} marks · ${rep.symbolsExtractedCount} symbols · " +
                                "modal=${rep.modalTransitionsVerified} · brackets=${rep.bracketBalanceVerified} · " +
                                "containment=${rep.containmentGuardVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_vim_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = "Audit Vim Multi-Buffer Marks and Outline",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Vim IDE Audit")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazCpp20SafetyDiagnosticsEngine.runSafetyDiagnosticsAudit(context)
                            consoleOutput = "QE.0261–0270 C++20 Sandbox: clean=${rep.cleanProjectPassed} · UB caught=${rep.ubUnsafeCallsCaught} · " +
                                "zeroDCL=${rep.dclShellExecBlocked} · cycleGuard=${rep.includeCycleDetected} · " +
                                "report=L3/${rep.exportedReportFile} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_cpp_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = "Audit C++20 Safety Diagnostics",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("C++20 Safety", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazStructuredStdoutViewEngine.runStdoutInspectionAudit(context)
                            consoleOutput = "QE.0271–0280 Stdout Views: JSON=${rep.jsonTreeVerified} · CSV=${rep.csvTableVerified} · " +
                                "KV=${rep.keyValueVerified} · rowCap=${rep.rowCeilingGuardVerified} · " +
                                "fallback=${rep.malformedFallbackVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_inspect_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TableView,
                            contentDescription = "Audit Structured Stdout Inspection Views",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Stdout Views", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazSessionRedactionExportEngine.runRedactionExportSelfTest(context)
                            consoleOutput = "QE.0281–0290 Redact Export: ${rep.redactionCount} secrets scrubbed · " +
                                "${rep.ansiSequencesStripped} ANSI stripped · zeroLeak=${rep.zeroLeakVerified} · " +
                                "L3/${rep.exportedRelativePath} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_redact_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PrivacyTip,
                            contentDescription = "Export Secret-Redacted Terminal Log",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Redact Export", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazHardwareInputErgonomicsEngine.runInputErgonomicsAudit(context)
                            consoleOutput = "QE.0291–0300 Input Ergonomics: ${rep.totalBindings} chords · conflicts=${rep.conflictCount} · " +
                                "touchFloor=${rep.minTouchTargetDp}dp · hover=${rep.pointerHoverReady} · " +
                                "focusRing=${rep.focusRingAccessibilityReady} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era3_keys_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Keyboard,
                            contentDescription = "Audit Hardware Keyboard and Pointer Ergonomics",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Key Ergonomics", color = QazCyan)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era3_output_console"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = consoleOutput,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}
