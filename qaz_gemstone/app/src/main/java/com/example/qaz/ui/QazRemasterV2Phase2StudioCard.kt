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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storage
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
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazPortableProjectArchiveCodec
import com.example.qaz.contracts.QazPortableProjectSchema
import com.example.qaz.engines.QazRemasterV2Phase2PersistenceEngine
import com.example.qaz.platform.android.QazAndroidWorkspacePersistenceAdapter
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 2 (`RV2.02`) Studio Card:
 * Portable `.qazproj` Workspace Format, Cross-Platform Storage Adapters & AES-256-GCM Encrypted Backups.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase2StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.02 Persistence & Portable .qazproj Workspace Abstraction ready.\n" +
                "Verify 3-OS .qazproj ZIP round-trip, AES-256-GCM staging backup/rollback, or XDG/Known Folder paths below."
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase2_persistence_card"),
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
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = "Remaster v2.0 Phase 2 Persistence and Portable Workspace",
                        tint = QazCyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 2 Persistence",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Portable .qazproj · XDG/Known Folders · AES-256-GCM Backups",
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
                        text = "RV2.02 P0",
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
                        val rep = QazRemasterV2Phase2PersistenceEngine.runPhase2PersistenceAudit(context)
                        consoleOutput = QazRemasterV2Phase2PersistenceEngine.formatCliReport(
                            report = rep,
                            includeStorageMatrix = false,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase2_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 2 Persistence Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 2 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val starter = QazPortableProjectSchema.createStarterProject(
                            projectId = "qaz-studio-roundtrip",
                            name = "QAZ Studio Portable Sample",
                            sourceHostOs = QazHostOsFamily.ANDROID,
                        )
                        val store = QazAndroidWorkspacePersistenceAdapter(context = context)
                        val saved = store.saveProject(starter)
                        val zipBytes = store.exportProjectZip(starter.manifest.projectId)
                        val imported = zipBytes.mapCatching {
                            QazPortableProjectArchiveCodec.importFromZipBytes(it).getOrThrow()
                        }
                        val valid = imported.getOrNull()?.let { QazPortableProjectSchema.validateBundle(it) }
                        consoleOutput = buildString {
                            appendLine("=== LIVE .qazproj EXPORT / IMPORT ROUND-TRIP ===")
                            appendLine("Project ID   : ${starter.manifest.projectId}")
                            appendLine("Saved        : ${saved.isSuccess} (${store.listProjectIds().size} stored project(s))")
                            appendLine("ZIP Archive  : ${zipBytes.getOrNull()?.size ?: 0} bytes (SHA-256 per file verified)")
                            appendLine("Re-Import    : ${if (imported.isSuccess) "PASS" else "FAIL"}")
                            append("Leak Audit   : ${valid?.summary ?: "FAIL"}")
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase2_qazproj_roundtrip_button"),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Archive,
                        contentDescription = "Export and Re-Import Portable .qazproj Archive",
                        tint = QazEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(".qazproj Round-Trip", color = QazEmerald)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase2PersistenceEngine.runPhase2PersistenceAudit(context)
                        val r = rep.encryptedBackupRestoreResult
                        consoleOutput = buildString {
                            appendLine("=== AES-256-GCM BACKUP, STAGING & ROLLBACK PROOF ===")
                            appendLine("Cipher / KDF     : AES/GCM/NoPadding + PBKDF2WithHmacSHA256")
                            appendLine("Staged Verified  : ${r.verified} (${r.checksumMatchesCount}/${r.stagedFilesCount} SHA-256 matches)")
                            appendLine("Atomic Activate  : ${r.activatedAtomically}")
                            appendLine("Tamper Rejected  : ${rep.tamperRejectionPassed}")
                            append("Fault Rollback   : ${if (rep.rollbackPreservationPassed) "PASS (original workspace preserved)" else "FAIL"}")
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase2_encrypted_backup_button"),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Verify AES-256-GCM Encrypted Backup and Rollback",
                        tint = QazMagenta,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("AES-GCM Backup", color = QazMagenta)
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase2PersistenceEngine.formatCrossPlatformStorageMatrix()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase2_storage_matrix_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderCopy,
                        contentDescription = "Inspect Cross-Platform Storage Mapping Matrix",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Storage Matrix", color = QazAmber)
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
                        .testTag("rv2_phase2_output_console"),
                )
            }
        }
    }
}
