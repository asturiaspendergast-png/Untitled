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
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TableChart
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
import com.example.qaz.engines.QazNotebookCellDiffEngine
import com.example.qaz.engines.QazPythonAppBridgeAuditEngine
import com.example.qaz.engines.QazPythonAstLintEngine
import com.example.qaz.engines.QazPythonBudgetProfilerEngine
import com.example.qaz.engines.QazPythonCryptoRecipeEngine
import com.example.qaz.engines.QazPythonStdlibParityEngine
import com.example.qaz.engines.QazPythonTabularDataEngine
import com.example.qaz.engines.QazPythonTestRunnerEngine
import com.example.qaz.engines.QazPythonTextPipelineEngine
import com.example.qaz.engines.QazThermalAndFrameGovernor
import com.example.qaz.engines.QazTier4PackageResolverEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import java.util.Locale

private enum class QazEra2SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0101–0150"),
    PART_2("part2", "Part 2 · 0151–0200"),
}

/**
 * Q Evolution Era 2 (QE.0101–QE.0200 — 100% Complete): QAZ Python Runtime & Developer Tooling.
 *
 * Exposes all 10 Era 2 pillars via a compact 2-part switcher:
 *  - Part 1 (QE.0101–0150): Stdlib Parity, Tier 4 Package Resolver, Notebook Cell Diff,
 *    App-Bridge Bindings, Thermal Execution Budget Profiler.
 *  - Part 2 (QE.0151–0200): AST Syntax & Security Lint, Dataframe-Lite Tabular Transforms,
 *    Crypto/Hashing Recipes, ReDoS-Safe Text/Log Pipeline, Reproducible Python Test Runner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra2PythonStudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val governor by QazThermalAndFrameGovernor.state.collectAsState()
    var activePart by remember { mutableStateOf(QazEra2SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 2 COMPLETE (QE.0101–QE.0200 · 10/10 Python Runtime pillars) · Switch between Part 1 & Part 2 tools below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era2_python_studio_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.45f)),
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
                        imageVector = Icons.Outlined.Code,
                        contentDescription = "Q Evolution Era 2 Python Runtime Studio",
                        tint = QazAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 2 · Python Runtime & Tooling (QE.0101–0200)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 Era 2 pillars complete · Thermal: ${governor.profile.label} · Budget: ${QazPythonBudgetProfilerEngine.resolveThermalBudget().maxSteps} steps",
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
                        text = "200/1000 QE",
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
                QazEra2SubPart.entries.forEach { part ->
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
                            .testTag("qe_era2_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazAmber.copy(alpha = 0.22f),
                            selectedLabelColor = QazAmber,
                        ),
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activePart == QazEra2SubPart.PART_1) {
                    Button(
                        onClick = {
                            val rep = QazPythonStdlibParityEngine.runParityAudit(context)
                            consoleOutput = "QE.0101–0110 Stdlib Parity: ${rep.passedCount}/${rep.vectors.size} vectors PASSED " +
                                "(edge ${rep.edgeCasesPassed}/${rep.edgeCasesTotal}) · ${rep.manifestModulesVerified}/${rep.totalManifestModules} assets verified (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_stdlib_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Outlined.Terminal, contentDescription = "Audit Python Stdlib Parity", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Audit Stdlib")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazTier4PackageResolverEngine.runPackageResolverAudit(context)
                            consoleOutput = "QE.0111–0120 Tier 4 Packages: ${rep.localPackagesFound.size} local pkg(s) · " +
                                "${rep.adversarialImportsBlocked}/${rep.adversarialImportsTotal} attacks blocked · cycleGuard=${rep.cycleDetectionVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_pkg_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.FolderZip, contentDescription = "Audit Tier 4 Virtual Package Resolver", tint = QazCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resolve Pkgs", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazNotebookCellDiffEngine.executeAndDiffStarterNotebook(context, exportMarkdown = true)
                            consoleOutput = "QE.0121–0130 Notebook Diff: ${rep.cellsSucceeded}/${rep.cellsExecuted} code cells OK · " +
                                "${rep.changedCellCount} delta(s) · export=${rep.exportedDiffFile?.name ?: "none"} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_nb_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = "Run Notebook Cell Diff", tint = QazEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Diff Notebook", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPythonAppBridgeAuditEngine.runBridgeBindingsAudit(context)
                            consoleOutput = "QE.0131–0140 App Bridges: ${rep.passedCount}/${rep.checks.size} modules PASSED · " +
                                "failClosed=${rep.failClosedUnknownRejected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_bridge_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Extension, contentDescription = "Verify Python App Bridges", tint = QazMagenta, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Verify Bridges", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPythonBudgetProfilerEngine.runBudgetProfileAndDrills(context, exportReport = true)
                            consoleOutput = "QE.0141–0150 Budget Profiler: cap=${rep.activeBudget.maxSteps} steps · " +
                                "nominal=${rep.nominalWorkloadPassed} (${rep.nominalElapsedMicros}us) · runawayHalted=${rep.runawayLoopHalted} · cancel=${rep.cooperativeCancelHalted}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_budget_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Speed, contentDescription = "Profile Python Execution Budget", tint = QazCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Profile Budget", color = QazCyan)
                    }
                } else {
                    Button(
                        onClick = {
                            val rep = QazPythonAstLintEngine.runSelfTestAudit(context)
                            consoleOutput = "QE.0151–0160 AST Lint: clean=${rep.cleanSnippetPassed} · syntax=${rep.syntaxErrorCaught} · " +
                                "sandbox=${rep.sandboxCallCaught} · secret=${rep.secretLiteralCaught} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_ast_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazEmerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Outlined.BugReport, contentDescription = "Audit Python AST Diagnostics", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lint AST")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPythonTabularDataEngine.runTabularTransformAudit(context, exportCsv = true)
                            consoleOutput = "QE.0161–0170 Tabular Data: ${rep.inputRows}->${rep.filteredRows} rows · " +
                                "mean=${"%.1f".format(Locale.US, rep.aggregate.mean)} · jsonRT=${rep.jsonRoundTripMatches} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_data_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.TableChart, contentDescription = "Run Tabular CSV/JSON Transform", tint = QazCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Tabular", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPythonCryptoRecipeEngine.runCryptoRecipeSelfTest(context)
                            consoleOutput = "QE.0171–0180 Crypto Recipes: sha256=${rep.sha256KnownAnswerPassed} · sha512=${rep.sha512KnownAnswerPassed} · " +
                                "aesGcm=${rep.aes256GcmRoundTripPassed} · tamperBlocked=${rep.aes256GcmTamperRejected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_crypto_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = "Verify Cryptographic Recipes", tint = QazAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Verify Crypto", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPythonTextPipelineEngine.runTextPipelineAudit(context)
                            consoleOutput = "QE.0181–0190 Text Pipeline: ${rep.linesProcessed} lines · " +
                                "${rep.secretsRedacted} secret(s) redacted · redosBlocked=${rep.unsafeRegexRejected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_text_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.TextSnippet, contentDescription = "Audit Regex and Log Parsing Pipeline", tint = QazMagenta, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Parse Logs", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPythonTestRunnerEngine.runSuite(context, exportMarkdown = true)
                            consoleOutput = "QE.0191–0200 Python Tests: ${rep.passedCount}/${rep.outcomes.size} PASSED · " +
                                "sha=${rep.runFingerprintSha256.take(12)}… · export=${rep.exportedReportFile?.name ?: "none"} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era2_test_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.FactCheck, contentDescription = "Run Reproducible Python Test Suite", tint = QazEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run PyTests", color = QazEmerald)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era2_output_console"),
                shape = RoundedCornerShape(10.dp),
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
