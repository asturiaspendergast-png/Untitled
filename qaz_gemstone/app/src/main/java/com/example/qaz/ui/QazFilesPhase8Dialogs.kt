package com.example.qaz.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.core.FileOperationHistoryEntry
import com.example.qaz.core.QazFileOperationsEngine
import com.example.qaz.core.QazTrashItem
import com.example.qaz.core.SnapshotRestorePreview
import com.example.qaz.core.TierQuotaInfo
import com.example.ui.theme.QazAmber as QazAccentAmber
import com.example.ui.theme.QazCoral as QazAccentPink
import com.example.ui.theme.QazCyan as QazAccentCyan
import com.example.ui.theme.QazEmerald as QazAccentEmerald
import com.example.ui.theme.QazMuted as QazTextMuted
import com.example.ui.theme.QazSurface as QazSurfaceGlass
import com.example.ui.theme.QazText as QazTextPrimary

@Composable
fun FilesTrashDialog(
    items: List<QazTrashItem>,
    onRestore: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("files_trash_dialog"),
        title = {
            Text(
                "Files Trash (${items.size})",
                fontWeight = FontWeight.Bold,
                color = QazTextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Soft-deleted Tier 2/3/4 items are held for 14 days before automatic purge. Restore returns items using your active conflict policy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QazTextMuted,
                )
                if (items.isEmpty()) {
                    Text(
                        "Trash is empty.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = QazTextMuted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .testTag("files_trash_list"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(QazSurfaceGlass.copy(alpha = 0.7f))
                                    .border(1.dp, QazAccentAmber.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.displayName,
                                        fontWeight = FontWeight.SemiBold,
                                        color = QazTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "L${item.originalTierLevel}/${item.originalRelPath} · ${QazFileOperationsEngine.formatBytes(item.sizeBytes)} · ${item.retentionDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = { onRestore(item.id) },
                                    modifier = Modifier.testTag("trash_restore_${item.id}"),
                                ) {
                                    Text("Restore", color = QazAccentEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (items.isNotEmpty()) {
                Button(
                    onClick = onEmptyTrash,
                    colors = ButtonDefaults.buttonColors(containerColor = QazAccentPink),
                    modifier = Modifier.testTag("files_empty_trash_button"),
                ) {
                    Text("Empty Trash")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun FilesHistoryDialog(
    history: List<FileOperationHistoryEntry>,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("files_history_dialog"),
        title = {
            Text("File Operation History (${history.size})", fontWeight = FontWeight.Bold, color = QazTextPrimary)
        },
        text = {
            if (history.isEmpty()) {
                Text(
                    "No recorded file transfers, archives, or trash actions yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QazTextMuted,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .testTag("files_history_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(history, key = { it.id }) { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(QazSurfaceGlass.copy(alpha = 0.65f))
                                .padding(8.dp),
                        ) {
                            Text(
                                "${entry.operation} · ${entry.summary}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = QazAccentCyan,
                            )
                            Text(
                                "${entry.sourceBoundary} -> ${entry.destBoundary}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazTextMuted,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (history.isNotEmpty()) {
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("files_clear_history_button"),
                ) {
                    Text("Clear Log", color = QazAccentAmber)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun FilesTierQuotasDialog(
    quotas: List<TierQuotaInfo>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("files_quotas_dialog"),
        title = {
            Text("Storage Quotas & Boundaries", fontWeight = FontWeight.Bold, color = QazTextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Soft workspace budgets for app-private tiers. Android shared storage (SAF mounts) is managed directly by Android OS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QazTextMuted,
                )
                quotas.forEach { q ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(QazSurfaceGlass.copy(alpha = 0.65f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${q.tier.shortTitle} (${q.fileCount} items)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = QazTextPrimary,
                            )
                            Text(
                                "${QazFileOperationsEngine.formatBytes(q.usedBytes)} / ${QazFileOperationsEngine.formatBytes(q.budgetBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazAccentCyan,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { q.usageFraction },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = if (q.usageFraction > 0.85f) QazAccentPink else QazAccentEmerald,
                            trackColor = Color.White.copy(alpha = 0.12f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
fun FilesSnapshotBackupRestoreDialog(
    availableSnapshots: List<String>,
    snapshotPreview: SnapshotRestorePreview?,
    onCreateSnapshot: () -> Unit,
    onPreviewSnapshot: (String) -> Unit,
    onDismissPreview: () -> Unit,
    onApplyRestore: (overwriteExisting: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var overwriteExisting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("files_snapshot_dialog"),
        title = {
            Text("Portable Workspace Snapshots", fontWeight = FontWeight.Bold, color = QazTextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Bundles Room desktop layout, folders, plugins, theme preferences, and Tier 2/3/4 files into a SHA-256 verified ZIP snapshot.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QazTextMuted,
                )
                Button(
                    onClick = onCreateSnapshot,
                    modifier = Modifier.fillMaxWidth().testTag("create_workspace_snapshot_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = QazAccentCyan),
                ) {
                    Text("Create Workspace Snapshot (.zip)", color = Color.Black, fontWeight = FontWeight.Bold)
                }

                if (snapshotPreview != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(QazSurfaceGlass.copy(alpha = 0.85f))
                            .border(
                                1.dp,
                                if (snapshotPreview.valid) QazAccentEmerald else QazAccentPink,
                                RoundedCornerShape(10.dp),
                            )
                            .padding(10.dp)
                            .testTag("snapshot_restore_preview_card"),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            if (snapshotPreview.valid) "Preflight Verified — Ready to Restore" else "Preflight Blocked",
                            fontWeight = FontWeight.Bold,
                            color = if (snapshotPreview.valid) QazAccentEmerald else QazAccentPink,
                        )
                        Text(
                            "Format: ${snapshotPreview.formatVersion} · Schema v${snapshotPreview.roomSchemaVersion} · App v${snapshotPreview.appVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazTextPrimary,
                        )
                        Text(
                            "Records: ${snapshotPreview.appRecordCount} apps · ${snapshotPreview.folderRecordCount} folders · ${snapshotPreview.pluginRecordCount} plugins",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazTextMuted,
                        )
                        Text(
                            "Verified SHA-256 entries: ${snapshotPreview.verifiedHashCount} / ${snapshotPreview.expectedFileCount} (${snapshotPreview.workspaceFilePaths.size} workspace files)",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazTextMuted,
                        )
                        if (snapshotPreview.errors.isNotEmpty()) {
                            snapshotPreview.errors.forEach { err ->
                                Text("• $err", style = MaterialTheme.typography.labelSmall, color = QazAccentPink)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = overwriteExisting,
                                    onCheckedChange = { overwriteExisting = it },
                                    modifier = Modifier.testTag("snapshot_overwrite_checkbox"),
                                )
                                Text(
                                    "Overwrite existing workspace files (unchecked keeps existing files intact)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazTextPrimary,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApplyRestore(overwriteExisting) },
                                    modifier = Modifier.testTag("snapshot_apply_restore_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = QazAccentEmerald),
                                ) {
                                    Text("Restore Snapshot", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = onDismissPreview) {
                                    Text("Cancel Preview")
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        "Saved Snapshots in Tier 4 backups/ (${availableSnapshots.size}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = QazTextPrimary,
                    )
                    if (availableSnapshots.isEmpty()) {
                        Text(
                            "No snapshots created yet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazTextMuted,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(availableSnapshots, key = { it }) { snapName ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(QazSurfaceGlass.copy(alpha = 0.6f))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        snapName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = QazTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = { onPreviewSnapshot(snapName) },
                                        modifier = Modifier.testTag("snapshot_preview_$snapName"),
                                    ) {
                                        Text("Preview", color = QazAccentCyan, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun FilesBatchInputDialog(
    title: String,
    hint: String,
    confirmLabel: String,
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, color = QazTextPrimary) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                label = { Text(hint) },
                modifier = Modifier.fillMaxWidth().testTag("files_batch_input_field"),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (input.isNotBlank()) onConfirm(input.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("files_batch_confirm_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
