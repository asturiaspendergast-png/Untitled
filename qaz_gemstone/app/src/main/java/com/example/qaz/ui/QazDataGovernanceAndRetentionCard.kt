package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Storage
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
import com.example.qaz.engines.QazDataClass
import com.example.qaz.engines.QazDatabaseSchemaAndRetentionCertifier
import com.example.qaz.engines.QazEphemeralPurgeReceipt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import java.io.File

/**
 * Wave 12 (DB-01, SEC-01) — Room v2 Schema Certification, Non-Destructive Migration Audit,
 * 6-Class Data Retention Taxonomy, and Safe Ephemeral Cache Purge Card inside Settings.
 */
@Composable
fun QazDataGovernanceAndRetentionCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val certReport = remember { QazDatabaseSchemaAndRetentionCertifier.certifySchemaAndRetention() }
    var showRetentionClasses by rememberSaveable { mutableStateOf(false) }
    var schemaExportStatus by remember { mutableStateOf<String?>(null) }
    var purgeReceipt by remember { mutableStateOf<QazEphemeralPurgeReceipt?>(null) }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (certReport.passed) QazEmerald.copy(alpha = 0.6f) else QazAmber),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_data_governance_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = null,
                    tint = QazEmerald,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Data Integrity, Room v${certReport.schemaVersion} Schema & Retention (DB-01)",
                        style = MaterialTheme.typography.titleSmall,
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Non-destructive MIGRATION_1_2 verified · Secrets isolated from plaintext Room tables",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Status: ${if (certReport.passed) "CERTIFIED PASS" else "CHECK REQUIRED"} · Tables: ${certReport.tableCount} · SHA-256: ${certReport.schemaSha256Hex.take(16)}…",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazCyan,
                    )
                    certReport.notes.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val exportDir = File(context.filesDir, "diagnostics")
                        val res = QazDatabaseSchemaAndRetentionCertifier.writeSchemaSnapshotFile(exportDir)
                        schemaExportStatus = res.fold(
                            onSuccess = { f -> "Exported ${f.name} (${f.length()} bytes, sha256=${certReport.schemaSha256Hex.take(12)}…)" },
                            onFailure = { err -> "Schema export failed: ${err.message}" },
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_export_schema_json_btn"),
                ) {
                    Text("Export Schema JSON", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        purgeReceipt = QazDatabaseSchemaAndRetentionCertifier.purgeEphemeralCaches(context.cacheDir)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_purge_ephemeral_cache_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.CleaningServices,
                        contentDescription = null,
                        tint = QazAmber,
                    )
                    Text("  Purge Caches", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                }
            }

            schemaExportStatus?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = QazEmerald,
                    modifier = Modifier.testTag("settings_schema_export_status"),
                )
            }

            purgeReceipt?.let { receipt ->
                Text(
                    text = "Ephemeral cache purge: deleted ${receipt.deletedFiles} file(s), reclaimed ${receipt.reclaimedBytes} B, preserved ${receipt.preservedProtectedPaths} protected DB/backup file(s).",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = QazCyan,
                    modifier = Modifier.testTag("settings_purge_receipt_text"),
                )
            }

            OutlinedButton(
                onClick = { showRetentionClasses = !showRetentionClasses },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("settings_toggle_retention_classes_btn"),
            ) {
                Text(
                    text = if (showRetentionClasses) "Hide 6 Data-Class Retention Boundaries" else "Inspect 6 Data-Class Retention Boundaries",
                    color = QazCyan,
                )
            }

            if (showRetentionClasses) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QazDataClass.entries.forEach { dc ->
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (dc.encryptedAtRestRequired) QazCoral.copy(alpha = 0.5f) else QazBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${dc.label} · Retention: ${dc.defaultRetentionDays?.let { "${it}d" } ?: "User-controlled"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (dc.encryptedAtRestRequired) QazCoral else QazEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = dc.storageBoundary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "EncryptedAtRestRequired=${dc.encryptedAtRestRequired} · PlaintextExportable=${dc.exportableInPlaintext} · UserPurgeable=${dc.userPurgeable}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = QazAmber,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
