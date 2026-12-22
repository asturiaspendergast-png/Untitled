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
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazApkSizeAbiR8AuditEngine
import com.example.qaz.engines.QazCodeHygieneAndScriptGuardEngine
import com.example.qaz.engines.QazComposeRecompositionAuditEngine
import com.example.qaz.engines.QazDesktopPackagingSpecGenerator
import com.example.qaz.engines.QazDesktopTargetPlatform
import com.example.qaz.engines.QazE2eAcceptanceGateEngine
import com.example.qaz.engines.QazFailClosedPreflightCiEngine
import com.example.qaz.engines.QazRecursiveRoadmapSynthesisEngine
import com.example.qaz.engines.QazReleaseManifestChecksumEngine
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRollbackPlaybookAndSupportBundleEngine
import com.example.qaz.engines.QazSbomAndLicenseComplianceEngine
import com.example.qaz.engines.QazStartupFrameMemoryBenchEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private enum class QazEra10SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0901–0950"),
    PART_2("part2", "Part 2 · 0951–1000"),
}

/**
 * Q Evolution Era 10 (QE.0901–QE.1000 — 100% Complete, 1000/1000 Q Evolution Steps):
 * Hardening, Benchmarking, Release Governance & Recursive Evolution.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra10HardeningStudioCard(
    modifier: Modifier = Modifier,
) {
    var activePart by remember { mutableStateOf(QazEra10SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 10 COMPLETE (QE.0901–QE.1000 · 1000/1000 Q Evolution steps done) · QE.1000 hands off to Remaster v2.0 Phase 0.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era10_hardening_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.50f)),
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
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = "Q Evolution Era 10 Hardening Benchmarking and Release Governance Studio",
                        tint = QazEmerald,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 10 · Hardening, Release & QE.1000 (QE.0901–1000)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 pillars complete · Benchmarks, Preflight CI, SBOM, Rollback & QE.1000 Gate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazEmerald.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "1000/1000 QE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazEra10SubPart.entries.forEach { part ->
                    val selected = activePart == part
                    FilterChip(
                        selected = selected,
                        onClick = { activePart = part },
                        label = { Text(part.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = QazEmerald,
                        ),
                    )
                }
            }

            if (activePart == QazEra10SubPart.PART_1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazStartupFrameMemoryBenchEngine.runPerfBenchAudit()
                            consoleOutput = "QE.0901–0910 Perf Bench: heap=${rep.heapUsedMb}/${rep.heapMaxMb}MB · " +
                                "metrics=${rep.results.size} · regDetect=${rep.regressionDetected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_perfbench_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazEmerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Speed,
                            contentDescription = "Run Repeatable Startup Frame and Memory Benchmark Audit",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Perf Bench")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazComposeRecompositionAuditEngine.runComposePerfAudit()
                            consoleOutput = "QE.0911–0920 Compose Perf: screens=${rep.verdicts.size} · " +
                                "zeroIdleSpin=${rep.zeroIdleSpinVerified} · stormDetect=${rep.stormDetected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_composeperf_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoGraph,
                            contentDescription = "Audit Compose Recomposition Stability and Zero Idle Spin",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Compose Perf", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazCodeHygieneAndScriptGuardEngine.runCodeHygieneAudit()
                            consoleOutput = "QE.0921–0930 Hygiene: strictScript=${rep.strictScriptVerified} · " +
                                "dclBlocked=${rep.dclCallBlocked} · secretBlocked=${rep.hardcodedKeyBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_hygiene_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Build,
                            contentDescription = "Audit Script Hardening Code Hygiene and Zero DCL",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Code Hygiene", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazApkSizeAbiR8AuditEngine.runApkSizeAbiR8Audit()
                            consoleOutput = "QE.0931–0940 APK/ABI/R8: ${rep.applicationId} v${rep.versionName}(vc${rep.versionCode}) · " +
                                "weightsBlocked=${rep.bundledWeightsBlocked} · oversizeBlocked=${rep.oversizeArtifactBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_apkaudit_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Android,
                            contentDescription = "Audit APK AAB Size Budget ABI Splits and R8 Keep Rules",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("APK & R8", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazFailClosedPreflightCiEngine.runPreflightAudit()
                            consoleOutput = "QE.0941–0950 Preflight CI: liveOk=${rep.liveBaselinePassed} · " +
                                "negBlocked=${rep.negativeFixturesBlockedCount}/${rep.negativeFixturesTotalCount} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_preflight_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = "Run Fail Closed Preflight CI and Negative Security Fixtures",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Preflight CI", color = QazCyan)
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazSbomAndLicenseComplianceEngine.runSbomAudit()
                            consoleOutput = "QE.0951–0960 SBOM: items=${rep.componentCount} · bundled=${rep.bundledComponentCount} · " +
                                "unknownBlocked=${rep.unknownLicenseBlocked} · sha=${rep.sbomSha256.take(16)}… (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_sbom_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazEmerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Gavel,
                            contentDescription = "Audit SBOM Third Party Notices and Model Licenses",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("SBOM & Licenses")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazReleaseManifestChecksumEngine.runReleaseManifestAudit()
                            consoleOutput = "QE.0961–0970 Rel Manifest: v${rep.versionName}(vc${rep.versionCode}) · " +
                                "reproducible=${rep.reproducibleChecksumVerified} · honestUnbuilt=${rep.honestUnbuiltStatusVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_relmanifest_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory,
                            contentDescription = "Audit Per Platform Release Manifests and SHA 256 Checksums",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Rel Manifest", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazRollbackPlaybookAndSupportBundleEngine.runRollbackAndBundleAudit()
                            consoleOutput = "QE.0971–0980 Rollback: steps=${rep.rollbackStepCount} · " +
                                "redacted=${rep.secretsRedactedVerified} · zeroUpload=${rep.zeroAutoUploadVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_rollback_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Audit Redacted Support Bundle and Atomic Rollback Playbook",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Rollback Ops", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazE2eAcceptanceGateEngine.runE2eGateAudit()
                            consoleOutput = "QE.0981–0990 E2E Gates: unitTested=${rep.unitTestedCount}/${rep.gates.size} · " +
                                "a53HonestNotTested=${rep.physicalHardwareHonestNotTested} · prematureBlocked=${rep.prematureReleaseBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_e2egates_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                            contentDescription = "Audit End to End Robolectric JVM and Physical Device Acceptance Gates",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("E2E Gates", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazRecursiveRoadmapSynthesisEngine.runRecursivePlanAudit()
                            consoleOutput = "QE.0991–1000 QE.1000 Gate: ${rep.handoff.completedEvolutionSteps}/${rep.handoff.totalEvolutionSteps} COMPLETE · " +
                                "handoff -> ${rep.handoff.openingGateId} (${rep.handoff.totalNextPhases} Remaster v2.0 phases) (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era10_nextplan_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.65f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RocketLaunch,
                            contentDescription = "Verify QE 1000 Recursive Next Era Roadmap Synthesis Gate",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("QE.1000 Plan", color = QazEmerald)
                    }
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
                        .padding(10.dp)
                        .testTag("qe_era10_output_console"),
                )
            }
        }
    }
}

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 0 (`RV2.00`): Baseline, Inventory & Release Truth Studio Card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase0StudioCard(
    modifier: Modifier = Modifier,
) {
    var consoleOutput by remember {
        mutableStateOf(
            "Remaster v2.0 Phase 0 (RV2.00) COMPLETE · Version vc28/28.0 reconciled · XDG L4 data fixed · Ready for Phase 1 (KMP Shared Contracts).",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase0_baseline_card"),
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
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = "QAZ GEMSTONE Remaster v2.0 Phase 0 Baseline Inventory and Release Truth",
                        tint = QazCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 · Phase 0 Baseline & Release Truth (RV2.00)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Cross-Platform Cyberdeck Roadmap (Android · Windows 11 · Linux)",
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
                        text = "RV2.00 P0",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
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
                        val rep = QazRemasterV2BaselineAuditEngine.runPhase0BaselineAudit()
                        consoleOutput = QazRemasterV2BaselineAuditEngine.formatCliReport(rep, showMatrix = false)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase0_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 0 Baseline Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 0 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2BaselineAuditEngine.runPhase0BaselineAudit()
                        consoleOutput = QazRemasterV2BaselineAuditEngine.formatCliReport(rep, showMatrix = true)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase0_matrix_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TableChart,
                        contentDescription = "Show Honest Per Platform Maturity Matrix",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Maturity Matrix", color = QazAmber)
                }

                OutlinedButton(
                    onClick = {
                        val linux = QazDesktopPackagingSpecGenerator.generateSpec(QazDesktopTargetPlatform.LINUX_DEBIAN)
                        val l4 = linux.pathMappings["L4_PYTHON_STORAGE"].orEmpty()
                        consoleOutput = "RV2.00 P0 Truth Fixes:\n" +
                            "  • Linux L4 Python: $l4 (moved out of XDG_CACHE_HOME)\n" +
                            "  • Python Evaluator: ${PythonContainerEngine.SAFE_SCRIPT_SUBSET_LABEL}\n" +
                            "  • Spec Artifact Status: SPEC_ONLY_NOT_BUILT (honest packaging disclosure)"
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase0_truth_button"),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                        contentDescription = "Inspect XDG Persistent Data and Python Subset Truth Fixes",
                        tint = QazEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("XDG & Python Truth", color = QazEmerald)
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = buildString {
                            appendLine("Remaster v2.0 12-Phase Roadmap:")
                            QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.forEach { p ->
                                val mark = if (p.completed) "[x]" else "[ ]"
                                appendLine("  $mark ${p.code} (${p.priority}) ${p.title}")
                            }
                        }.trimEnd()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase0_roadmap_button"),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RocketLaunch,
                        contentDescription = "View Remaster v2.0 12 Phase Roadmap",
                        tint = QazMagenta,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("12-Phase Plan", color = QazMagenta)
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
                        .padding(10.dp)
                        .testTag("rv2_phase0_output_console"),
                )
            }
        }
    }
}
