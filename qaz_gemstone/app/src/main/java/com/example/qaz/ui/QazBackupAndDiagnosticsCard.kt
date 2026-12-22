package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.engines.QazBackupBundleResult
import com.example.qaz.engines.QazBackupRestoreCertificationEngine
import com.example.qaz.engines.QazBackupRestoreOutcome
import com.example.qaz.engines.QazBackupRestoreReport
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import com.example.qaz.engines.QazDiagnosticsExportResult
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Wave 16 Interactive Surface — Weighted Readiness Scorecard, Redacted Offline Diagnostics Export
 * (OPS-01), and AES-256-GCM Certified Backup & Restore Verification (DB-02).
 */
@Composable
fun QazBackupAndDiagnosticsCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val scorecard = remember { QazDiagnosticsBundleExporter.computeWeightedReadinessScorecard() }
    var showScorecardBreakdown by rememberSaveable { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<QazDiagnosticsExportResult?>(null) }
    var showDiagnosticsPreview by rememberSaveable { mutableStateOf(false) }

    var backupPassphrase by rememberSaveable { mutableStateOf("") }
    var lastBackup by remember { mutableStateOf<QazBackupBundleResult?>(null) }
    var lastRestoreReport by remember { mutableStateOf<QazBackupRestoreReport?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_backup_diagnostics_card"),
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
                Text(
                    text = "Readiness Scorecard & Certified Backup",
                    style = MaterialTheme.typography.titleMedium,
                    color = QazViolet,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    color = QazCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCyan),
                    modifier = Modifier.testTag("settings_readiness_score_badge"),
                ) {
                    Text(
                        text = "${scorecard.weightedPercent}% · L0-L3",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = "Evidence-derived readiness from QazCapabilityTruthRegistry proof levels (zero hype), offline secret-redacted diagnostics export, and AES-256-GCM SHA-256 certified workspace snapshots.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Section 1: Readiness Scorecard & Redacted Diagnostics Bundle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showScorecardBreakdown = !showScorecardBreakdown },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_toggle_scorecard_btn"),
                ) {
                    Text(
                        text = if (showScorecardBreakdown) "Hide Scorecard" else "Scorecard (${scorecard.dimensions.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                    )
                }
                Button(
                    enabled = !isBusy,
                    onClick = {
                        isBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                QazDiagnosticsBundleExporter.exportToTier4Diagnostics(
                                    context = context,
                                    extraNotes = "Initiated from Settings Readiness & Certified Backup card.",
                                )
                            }
                            result.onSuccess { exported ->
                                exportResult = exported
                                showDiagnosticsPreview = true
                                statusMessage = "Exported redacted offline diagnostics (${exported.redactedMarkdown.length} chars) to ${exported.outputFile.name}."
                            }.onFailure { err ->
                                statusMessage = "Diagnostics export failed: ${err.message}"
                            }
                            isBusy = false
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_export_redacted_diagnostics_btn"),
                ) {
                    Text("Export Redacted MD", style = MaterialTheme.typography.labelSmall)
                }
            }

            OutlinedButton(
                enabled = !isBusy,
                onClick = {
                    isBusy = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            QazDiagnosticsBundleExporter.exportDeterministicSbomAndPolicyAudit(context)
                        }
                        result.onSuccess { sbomRes ->
                            statusMessage = "CycloneDX 1.5 SBOM (${sbomRes.auditReport.sbomComponentsCount} components) exported to ${sbomRes.outputFile.name} · Policy=${if (sbomRes.auditReport.allHardeningChecksPassed) "PASS" else "REVIEW"} (prohibited=${sbomRes.auditReport.privacyAudit.prohibitedCreatorPermissionsFound.size}, sensitive=${sbomRes.auditReport.privacyAudit.sensitiveStoragePermissionsFound.size})"
                        }.onFailure { err ->
                            statusMessage = "SBOM & policy audit failed: ${err.message}"
                        }
                        isBusy = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("settings_export_sbom_audit_btn"),
            ) {
                Text("Export CycloneDX SBOM & Policy Audit", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
            }

            AnimatedVisibility(visible = showScorecardBreakdown) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_readiness_scorecard_list"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        scorecard.dimensions.forEach { dim ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dim.name} (${dim.weight}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = dim.evidenceNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${dim.scoreOutOf5}/5",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (dim.scoreOutOf5 >= 4) QazEmerald else QazAmber,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            if (showDiagnosticsPreview && exportResult != null) {
                val preview = exportResult!!.redactedMarkdown.take(640)
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_redacted_diagnostics_preview"),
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
                                text = "Redacted Local Report (${exportResult!!.outputFile.name})",
                                style = MaterialTheme.typography.labelMedium,
                                color = QazEmerald,
                            )
                            OutlinedButton(
                                onClick = { showDiagnosticsPreview = false },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("settings_hide_diagnostics_preview_btn"),
                            ) {
                                Text("Hide", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            text = preview,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Section 2: AES-256-GCM Certified Workspace Backup & Restore Drill (DB-02)
            Text(
                text = "AES-256-GCM Certified Backup & Restore Verification (DB-02)",
                style = MaterialTheme.typography.labelLarge,
                color = QazAmber,
                fontWeight = FontWeight.SemiBold,
            )

            OutlinedTextField(
                value = backupPassphrase,
                onValueChange = { backupPassphrase = it },
                label = { Text("Backup Passphrase (>= 8 chars, never stored)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_certified_backup_passphrase_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    enabled = !isBusy && backupPassphrase.length >= 8,
                    onClick = {
                        isBusy = true
                        val phrase = backupPassphrase
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                val tier4 = IsolationPolicyGuard.resolveTierRoot(
                                    context,
                                    IsolationTier.TIER_4_PYTHON_STORAGE,
                                ).apply { mkdirs() }
                                val archive = File(tier4, ".qaz_backups/qaz_certified_snapshot.qazenc")
                                QazBackupRestoreCertificationEngine.createCertifiedBackup(
                                    sourceWorkspaceRoot = tier4,
                                    archiveOutputFile = archive,
                                    passphrase = phrase,
                                )
                            }
                            res.onSuccess { bundle ->
                                lastBackup = bundle
                                lastRestoreReport = null
                                statusMessage = "Certified backup v${bundle.schemaVersion}: ${bundle.fileCount} file(s), manifest ${bundle.manifestSha256.take(12)}..."
                            }.onFailure { err ->
                                statusMessage = "Certified backup failed: ${err.message}"
                            }
                            isBusy = false
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_create_certified_backup_btn"),
                ) {
                    Text("Create Backup", style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    enabled = !isBusy && lastBackup != null && backupPassphrase.length >= 8,
                    onClick = {
                        val archive = lastBackup?.archiveFile ?: return@OutlinedButton
                        val phrase = backupPassphrase
                        isBusy = true
                        scope.launch {
                            val report = withContext(Dispatchers.IO) {
                                val tier4 = IsolationPolicyGuard.resolveTierRoot(
                                    context,
                                    IsolationTier.TIER_4_PYTHON_STORAGE,
                                )
                                val staging = File(tier4, ".qaz_backups/restore_verify_staging").apply {
                                    deleteRecursively()
                                    mkdirs()
                                }
                                QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                                    context = context,
                                    archiveFile = archive,
                                    destinationWorkspaceRoot = staging,
                                    passphrase = phrase,
                                )
                            }
                            lastRestoreReport = report
                            statusMessage = "${report.outcome.name}: ${report.message}"
                            isBusy = false
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_verify_certified_restore_btn"),
                ) {
                    Text("Verify Restore", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                }
            }

            OutlinedButton(
                enabled = !isBusy && lastBackup != null,
                onClick = {
                    val archive = lastBackup?.archiveFile ?: return@OutlinedButton
                    isBusy = true
                    scope.launch {
                        val report = withContext(Dispatchers.IO) {
                            val tier4 = IsolationPolicyGuard.resolveTierRoot(
                                context,
                                IsolationTier.TIER_4_PYTHON_STORAGE,
                            )
                            val staging = File(tier4, ".qaz_backups/wrong_key_staging").apply {
                                deleteRecursively()
                                mkdirs()
                            }
                            QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                                context = context,
                                archiveFile = archive,
                                destinationWorkspaceRoot = staging,
                                passphrase = "${backupPassphrase}_WRONG_KEY_CHECK",
                            )
                        }
                        lastRestoreReport = report
                        statusMessage = "Fail-closed check -> ${report.outcome.name}: ${report.message}"
                        isBusy = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("settings_verify_wrong_key_reject_btn"),
            ) {
                Text("Run Wrong-Key Fail-Closed Check", style = MaterialTheme.typography.labelSmall, color = QazCoral)
            }

            statusMessage?.let { msg ->
                val accent = when (lastRestoreReport?.outcome) {
                    QazBackupRestoreOutcome.RESTORED_VERIFIED -> QazEmerald
                    QazBackupRestoreOutcome.REJECTED_WRONG_KEY_OR_CORRUPTED -> QazAmber
                    null -> QazCyan
                    else -> QazCoral
                }
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_backup_diagnostics_status"),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = accent,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}
