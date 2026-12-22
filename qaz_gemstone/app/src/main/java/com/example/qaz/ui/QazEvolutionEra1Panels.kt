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
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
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
import com.example.qaz.engines.QazAtomicPersistenceEngine
import com.example.qaz.engines.QazBootRecoveryVerificationEngine
import com.example.qaz.engines.QazCanonicalTierContainmentEngine
import com.example.qaz.engines.QazContractBoundaryGuardEngine
import com.example.qaz.engines.QazCoroutineCancellationEngine
import com.example.qaz.engines.QazErrorTelemetryRedactionEngine
import com.example.qaz.engines.QazMemoryLruGovernanceEngine
import com.example.qaz.engines.QazOfflineFirstPolicyEngine
import com.example.qaz.engines.QazStateFlowInvariantEngine
import com.example.qaz.engines.QazThermalAndFrameGovernor
import com.example.qaz.engines.QazVersionProgressionGateEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import java.util.Locale

private enum class QazEra1SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0001–0050"),
    PART_2("part2", "Part 2 · 0051–0100"),
}

/**
 * Q Evolution Era 1 (QE.0001–QE.0100 — 100% Complete): Core Architecture & Zero-Defect Foundations.
 *
 * Exposes all 10 Era 1 foundational pillars via a compact 2-part switcher:
 *  - Part 1 (QE.0001–0050): StateFlow Invariants, Canonical Tier Containment, Error Redaction,
 *    Deterministic Boot Cert, Atomic JSONL Persistence.
 *  - Part 2 (QE.0051–0100): Memory-Bounded LRU Governance, Coroutine Cancellation Discipline,
 *    Platform-Neutral Contract Boundaries, Monotonic Version Gates, Strict Offline-First Policy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra1FoundationsCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val governor by QazThermalAndFrameGovernor.state.collectAsState()
    var activePart by remember { mutableStateOf(QazEra1SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 1 COMPLETE (QE.0001–QE.0100 · 10/10 pillars) · Switch between Part 1 & Part 2 checks below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era1_foundations_card"),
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
                        imageVector = Icons.Outlined.Architecture,
                        contentDescription = "Q Evolution Era 1 Core Foundations",
                        tint = QazCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 1 · Core Foundations (QE.0001–0100)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 Era 1 pillars complete · Thermal: ${governor.profile.label} (${governor.visualizerFpsCap}fps cap)",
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
                        text = "100/1000 QE",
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
                QazEra1SubPart.entries.forEach { part ->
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
                            .testTag("qe_era1_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = QazEmerald,
                        ),
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activePart == QazEra1SubPart.PART_1) {
                    Button(
                        onClick = {
                            QazStateFlowInvariantEngine.recordTransition(
                                context = context,
                                streamId = "desktop_shell_state",
                                fromState = "MOBILE_MODE",
                                toState = "DESKTOP_MODE",
                            )
                            val rep = QazStateFlowInvariantEngine.auditInvariants(context)
                            consoleOutput = "QE.0001–0010 StateFlow: ${rep.registeredContracts} contracts · " +
                                "${rep.recordedTransitions} transitions · ${rep.violationCount} violations · " +
                                "cap=${rep.thermalCadenceCapHz}Hz (${rep.auditDurationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_flow_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Outlined.Memory, contentDescription = "Audit StateFlow Invariants", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Audit Flows")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazCanonicalTierContainmentEngine.runAdversarialProbeSuite(context)
                            consoleOutput = "QE.0011–0020 Containment: ${rep.adversarialCasesBlocked}/${rep.totalAdversarialCases} attacks blocked · " +
                                "${rep.validTierCasesAllowed}/${rep.totalValidTierCases} L1–L4 valid (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_contain_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = "Probe Canonical Tier Containment", tint = QazEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Probe Tiers", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazErrorTelemetryRedactionEngine.runSelfTest(context)
                            consoleOutput = "QE.0021–0030 Redaction: ${rep.vectorsClean}/${rep.vectorsTested} clean · " +
                                "${rep.totalSecretHitsRedacted} secrets masked · ${rep.persistedEventsCount} JSONL records"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_redact_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = "Test Error Telemetry Redaction", tint = QazAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Redaction", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val cert = QazBootRecoveryVerificationEngine.verifyAndSealCertificate(context)
                            consoleOutput = "QE.0031–0040 Boot Cert: ${cert.passedCount}/${cert.checkpoints.size} stages PASSED · " +
                                "sha=${cert.certificateSha256.take(12)}… (${cert.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_boot_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.HealthAndSafety, contentDescription = "Verify Deterministic Boot Recovery", tint = QazMagenta, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Verify Boot", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val bench = QazAtomicPersistenceEngine.runSelfTestAndBenchmark(context, iterations = 10)
                            consoleOutput = "QE.0041–0050 Atomic I/O: ${bench.iterations} writes · " +
                                "avg=${"%.1f".format(Locale.US, bench.avgWriteMicros)}us · " +
                                "quarantine=${bench.corruptionRecoveryPassed} · rotated=${bench.rotationPassed}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_persist_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Storage, contentDescription = "Benchmark Atomic JSONL Persistence", tint = QazCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bench Atomic I/O", color = QazCyan)
                    }
                } else {
                    Button(
                        onClick = {
                            val rep = QazMemoryLruGovernanceEngine.auditAndEnforceBudgets(context, stressInsertions = 32)
                            consoleOutput = "QE.0051–0060 Memory LRU: ${rep.pools.count { it.withinBudget }}/${rep.pools.size} pools OK · " +
                                "scale=${rep.thermalScaleFactor}x · evictions=${rep.totalEvictions} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_mem_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazEmerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Outlined.Speed, contentDescription = "Audit Memory-Bounded LRU Caches", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Audit LRU")
                    }

                    OutlinedButton(
                        onClick = {
                            val res = QazCoroutineCancellationEngine.runCancellationDisciplineAudit(context)
                            consoleOutput = "QE.0061–0070 Coroutines: cancel=${res.cooperativeCancelVerified} · " +
                                "ceiling=${res.timeoutCeilingEnforced} · noGlobal=${res.globalScopeRejected} · cap=${res.thermalConcurrencyCap}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_jobs_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Bolt, contentDescription = "Drill Coroutine Cancellation Discipline", tint = QazCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Drill Jobs", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazContractBoundaryGuardEngine.verifyContractBoundaries(context)
                            consoleOutput = "QE.0071–0080 Contracts: ${rep.checkedVectors} vectors OK · " +
                                "fwdCompat=${rep.unknownFieldForwardCompatPassed} · majorReject=${rep.majorVersionRejectionPassed} · sha=${rep.deterministicDigestSha256.take(10)}…"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_contracts_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.DataObject, contentDescription = "Verify Platform-Neutral Contract Boundaries", tint = QazAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Verify Contracts", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazVersionProgressionGateEngine.runProgressionGateAudit(context)
                            consoleOutput = "QE.0081–0090 Version Gate: ${rep.currentVersionLabel} · " +
                                "floor>=24=${rep.monotonicFloorVerified} · downgradeBlocked=${rep.downgradeRejected}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_version_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Verified, contentDescription = "Verify Monotonic Version Progression Gate", tint = QazMagenta, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gate Version", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazOfflineFirstPolicyEngine.runPolicyEnforcementAudit(context)
                            consoleOutput = "QE.0091–0100 Policy: ${rep.passedCount}/${rep.checks.size} invariants PASSED · " +
                                "loopback=${rep.loopbackAllowed} · extBlocked=${rep.externalHostBlocked}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era1_policy_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Outlined.Policy, contentDescription = "Audit Strict Offline-First Policy", tint = QazEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enforce Policy", color = QazEmerald)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era1_output_console"),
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
