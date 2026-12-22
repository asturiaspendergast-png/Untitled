package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazDefensiveLabRunResult
import com.example.qaz.engines.QazPackageTransactionOutcome
import com.example.qaz.engines.QazSyntheticDefensiveLab
import com.example.qaz.engines.QazVerifiedPackageTransactionEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import java.io.File

/**
 * Wave 12 (LN-03, LN-04, PY-05, CY-03) — Interactive Verified SHA-256 Package Transaction,
 * Offline Rollback, CycloneDX 1.5 SBOM Export & Isolated Synthetic Defensive Lab Panel.
 */
@Composable
fun QazVerifiedSupplyChainAndLabCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var txSummary by remember { mutableStateOf<String?>(null) }
    var sbomPath by remember { mutableStateOf<String?>(null) }
    var canRollback by remember { mutableStateOf(false) }
    var labResult by remember { mutableStateOf<QazDefensiveLabRunResult?>(null) }

    val repoDir = remember(context) { File(context.filesDir, "qaz_verified_pkg_repo") }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pkg_verified_supply_chain_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("pkg_verified_supply_chain_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = QazEmerald,
                    )
                    Column {
                        Text(
                            text = "Verified SHA-256 Packages, SBOM & Defensive Lab",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Real app-private SHA-256 staging, CycloneDX 1.5 SBOM, and isolated synthetic remediation lab",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = if (expanded) "Hide" else "Open",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val v1 = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                                packageId = "qaz-sec-utils",
                                version = "1.0.0",
                                licenseSpdx = "Apache-2.0",
                                sourceProvenance = "qaz-offline-verified",
                                payloadContent = "def verify_sha():\n    return 'v1.0.0'\n",
                            )
                            val v2 = QazVerifiedPackageTransactionEngine.createSignedDescriptor(
                                packageId = "qaz-sec-utils",
                                version = "1.1.0",
                                licenseSpdx = "Apache-2.0",
                                sourceProvenance = "qaz-offline-verified",
                                payloadContent = "def verify_sha():\n    return 'v1.1.0'\n",
                            )
                            val tampered = v2.copy(payloadContent = "print('tampered')")
                            val r1 = QazVerifiedPackageTransactionEngine.installOrUpgrade(repoDir, v1)
                            val r2 = QazVerifiedPackageTransactionEngine.installOrUpgrade(repoDir, v2)
                            val rTamper = QazVerifiedPackageTransactionEngine.installOrUpgrade(repoDir, tampered)
                            val sbomFile = QazVerifiedPackageTransactionEngine.exportCycloneDxSbom(repoDir)
                            canRollback = r2.outcome == QazPackageTransactionOutcome.UPGRADED_VERIFIED
                            sbomPath = sbomFile.name
                            txSummary = buildString {
                                appendLine("1. Install v1.0.0 : ${r1.outcome.name}")
                                appendLine("2. Upgrade v1.1.0 : ${r2.outcome.name}")
                                appendLine("3. Tamper Check   : ${rTamper.outcome.name}")
                                append("4. CycloneDX 1.5  : ${sbomFile.name} (${sbomFile.length()} bytes)")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("pkg_verified_tx_run_btn"),
                    ) {
                        Text("Verify & Export SBOM", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val rb = QazVerifiedPackageTransactionEngine.rollbackToCachedVersion(
                                repoRoot = repoDir,
                                packageId = "qaz-sec-utils",
                                targetVersion = "1.0.0",
                            )
                            val sbomFile = QazVerifiedPackageTransactionEngine.exportCycloneDxSbom(repoDir)
                            sbomPath = sbomFile.name
                            txSummary = "${rb.outcome.name}: ${rb.message}\nSBOM refreshed: ${sbomFile.name}"
                        },
                        enabled = canRollback,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("pkg_verified_tx_rollback_btn"),
                    ) {
                        Text("Rollback v1.0.0", style = MaterialTheme.typography.labelSmall)
                    }
                }

                txSummary?.let { summary ->
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pkg_verified_tx_report"),
                    ) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazEmerald,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val labRoot = QazSyntheticDefensiveLab.resolveLabRoot(context)
                        labResult = QazSyntheticDefensiveLab.runFullDetectRemediateRetestCycle(labRoot)
                    },
                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .testTag("pkg_defensive_lab_run_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = QazViolet,
                    )
                    Text(
                        text = "  Run Isolated Synthetic Defensive Lab (Detect -> Patch -> Retest)",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazViolet,
                    )
                }

                labResult?.let { res ->
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pkg_defensive_lab_report"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Lab Manifest: ${res.manifestId} · Findings: ${res.initialFindingsCount} -> ${res.remediatedFindingsCount} · Patches: ${res.appliedPatchesCount} · Reset: ${if (res.resetVerified) "VERIFIED" else "PENDING"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (res.remediatedFindingsCount == 0) QazEmerald else QazAmber,
                            )
                            Text(
                                text = res.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                sbomPath?.let { fileName ->
                    Text(
                        text = "Latest CycloneDX 1.5 SBOM artifact: $fileName (pure-text app-private repo, zero dynamic native loading).",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                    )
                }
            }
        }
    }
}
