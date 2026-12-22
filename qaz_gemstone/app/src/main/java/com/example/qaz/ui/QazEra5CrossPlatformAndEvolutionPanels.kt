package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazContractSerializationSuite
import com.example.qaz.engines.QazDesktopPackagingSpecGenerator
import com.example.qaz.engines.QazDesktopTargetPlatform
import com.example.qaz.engines.QazPerformanceBenchmarkHarness
import com.example.qaz.engines.QazPerformanceBenchmarkRun
import com.example.qaz.engines.QazPreEvolutionEvidencePack
import com.example.qaz.engines.QazPreEvolutionEvidencePackEngine
import com.example.qaz.engines.QazPwaSignedPairingProtocolEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import java.util.Locale

/**
 * Era V (Qphase 45–49 · Completes 50/50 Masterplan) Cross-Platform, Benchmarking & Pre-Evolution Studio Card.
 */
@Composable
fun QazEra5CrossPlatformAndEvolutionCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Q45 Contracts",
        "Q46 Desktop Pkg",
        "Q47 PWA Pair",
        "Q48 Benchmarks",
        "Q49 Evidence Pack",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("era5_crossplatform_evolution_card"),
        shape = RoundedCornerShape(22.dp),
        color = QazSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "Era V Cross-Platform and Pre-Evolution",
                    tint = QazEmerald,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Era V · Cross-Platform & QE.00 Readiness",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Qphase 45–49: Pure Contracts, Win11/Linux Packaging, Signed PWA Pair, Benchmarks & Pre-Evolution Pack",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("era5_tab_$idx"),
                    )
                }
            }

            when (selectedTab) {
                0 -> Era5ContractsPane()
                1 -> Era5DesktopPackagingPane(context)
                2 -> Era5PwaSignedPairingPane()
                3 -> Era5BenchmarksPane(context)
                else -> Era5PreEvolutionEvidencePane(context)
            }
        }
    }
}

@Composable
private fun Era5ContractsPane() {
    var result by remember { mutableStateOf(QazContractSerializationSuite.runSelfCompatibilitySuite()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = "Contract compatibility", tint = QazEmerald, modifier = Modifier.size(18.dp))
            Text("Platform-Neutral Contract Serialization (Android-Free)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = { result = QazContractSerializationSuite.runSelfCompatibilitySuite() },
            modifier = Modifier.heightIn(min = 48.dp).testTag("era5_contracts_run_btn"),
        ) {
            Text("Run Forward-Compatibility Suite")
        }
        Text(
            text = "Status=${if (result.passed) "PASSED" else "FAILED"} · Vectors=${result.checkedVectors} · 0 Android imports",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = if (result.passed) QazEmerald else QazCoral,
            modifier = Modifier.testTag("era5_contracts_result_text"),
        )
    }
}

@Composable
private fun Era5DesktopPackagingPane(context: android.content.Context) {
    var target by remember { mutableStateOf(QazDesktopTargetPlatform.WINDOWS_11) }
    val spec = remember(target) { QazDesktopPackagingSpecGenerator.generateSpec(target) }
    var exportedMsg by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Computer, contentDescription = "Desktop packaging", tint = QazCyan, modifier = Modifier.size(18.dp))
            Text("Windows 11 & Linux Packaging Spec Generator", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QazDesktopTargetPlatform.entries.forEach { p ->
                FilterChip(
                    selected = target == p,
                    onClick = { target = p },
                    label = { Text(p.id) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            Button(
                onClick = {
                    val files = QazDesktopPackagingSpecGenerator.exportAllSpecs(context)
                    exportedMsg = "Exported ${files.size} manifests -> L3/reports/packaging/"
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era5_pkg_export_btn"),
            ) { Text("Export Specs") }
        }
        Text(
            text = "${spec.platform.label} (${spec.platform.packageFormat}) · PTY=${spec.ptyAdapterContract} · SHA=${spec.manifestSha256.take(16)}…",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = QazCyan,
            modifier = Modifier.testTag("era5_pkg_spec_text"),
        )
        exportedMsg?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = QazEmerald, modifier = Modifier.testTag("era5_pkg_export_text"))
        }
    }
}

@Composable
private fun Era5PwaSignedPairingPane() {
    var session by remember { mutableStateOf(QazPwaSignedPairingProtocolEngine.currentSession()) }
    var verifyMsg by remember { mutableStateOf("Opt-in local-only loopback pairing is disabled by default.") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.CloudOff, contentDescription = "Local PWA pairing", tint = QazMagenta, modifier = Modifier.size(18.dp))
            Text("Browser PWA Signed Local-Pairing Protocol (Read-Only)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    session = QazPwaSignedPairingProtocolEngine.startOptInSession()
                    val req = QazPwaSignedPairingProtocolEngine.signLocalRequest("http://127.0.0.1:4173", "/mirror/status")
                    val first = QazPwaSignedPairingProtocolEngine.verifyAndServeMirror(req)
                    val replay = QazPwaSignedPairingProtocolEngine.verifyAndServeMirror(req)
                    verifyMsg = "Fresh=${first.accepted}, ReplayBlocked=${!replay.accepted} (${session.sessionId})"
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era5_pwa_selftest_btn"),
            ) { Text("Start & Verify HMAC") }
            OutlinedButton(
                onClick = {
                    QazPwaSignedPairingProtocolEngine.revokeSession()
                    session = QazPwaSignedPairingProtocolEngine.currentSession()
                    verifyMsg = "Session revoked & nonces purged."
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("era5_pwa_revoke_btn"),
            ) { Text("Revoke") }
        }
        Text(
            text = "Enabled=${session.pairingEnabled} · ReadOnly=${session.readOnlyEnforced} · $verifyMsg",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = if (session.pairingEnabled) QazEmerald else QazAmber,
            modifier = Modifier.testTag("era5_pwa_status_text"),
        )
    }
}

@Composable
private fun Era5BenchmarksPane(context: android.content.Context) {
    var lastRun by remember { mutableStateOf<QazPerformanceBenchmarkRun?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Speed, contentDescription = "Performance benchmarks", tint = QazAmber, modifier = Modifier.size(18.dp))
            Text("Automated Performance Regression Benchmarks", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = { lastRun = QazPerformanceBenchmarkHarness.runBenchmarks(context) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("era5_bench_run_btn"),
        ) { Text("Run Benchmarks") }
        lastRun?.let { run ->
            Text(
                text = "Total=${String.format(Locale.US, "%.1f", run.totalDurationMs)}ms · " +
                    "WithinBudget=${run.allWithinBudget} · Checks=${run.metrics.size}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (run.allWithinBudget) QazEmerald else QazAmber,
                modifier = Modifier.testTag("era5_bench_result_text"),
            )
        }
    }
}

@Composable
private fun Era5PreEvolutionEvidencePane(context: android.content.Context) {
    var pack by remember { mutableStateOf<QazPreEvolutionEvidencePack?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Verified, contentDescription = "Pre-evolution evidence pack", tint = QazEmerald, modifier = Modifier.size(18.dp))
            Text("Pre-Evolution Hygiene & Signed Evidence Pack (QE.00 Gate)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = { pack = QazPreEvolutionEvidencePackEngine.generateEvidencePack(context) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("era5_evidence_generate_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = Color(0xFF04131A)),
        ) { Text("Seal Pre-Evolution Evidence Pack") }
        pack?.let { p ->
            Text(
                text = "Closure=${p.completedQphaseCount}/${p.totalQphaseCount} · QE.00 Ready=${p.readyForQEvolution00Remaster} · SHA=${p.evidenceSha256.take(16)}…",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (p.readyForQEvolution00Remaster) QazEmerald else QazAmber,
                modifier = Modifier.testTag("era5_evidence_result_text"),
            )
        }
    }
}
