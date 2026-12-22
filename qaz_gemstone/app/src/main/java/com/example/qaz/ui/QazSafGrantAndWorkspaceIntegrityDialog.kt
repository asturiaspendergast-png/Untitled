package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.engines.QazWorkspaceIdentityRegistry
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

/**
 * Wave 13 (FM-01, FM-03) — Persisted SAF Grant Audit & Atomic Workspace Integrity Verification Dialog.
 *
 * Audits live ContentResolver persisted URI permissions non-destructively and verifies
 * atomic write + `.qaz_backups` + SHA-256 integrity inside the active logical workspace tier.
 */
@Composable
fun QazSafGrantAndWorkspaceIntegrityDialog(
    activeTier: IsolationTier,
    onRegrantSafFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var auditRevision by remember { mutableIntStateOf(0) }
    var integrityStatus by remember { mutableStateOf<String?>(null) }

    val safGrants = remember(context, auditRevision) {
        QazWorkspaceIdentityRegistry.auditPersistedSafGrants(context)
    }
    val revokedCount = safGrants.count { !it.readableNow }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        modifier = Modifier.testTag("dualfiles_saf_integrity_dialog"),
        title = {
            Text(
                text = "SAF Grant Audit & Workspace Integrity (FM-01/03)",
                color = QazCyan,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (revokedCount == 0) QazEmerald.copy(alpha = 0.6f) else QazAmber),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Persisted SAF Grants: ${safGrants.size} · Revoked/Unreadable: $revokedCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (revokedCount == 0) QazEmerald else QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Zero broad storage permissions (READ_EXTERNAL_STORAGE / MANAGE_EXTERNAL_STORAGE). Revoked grants are preserved non-destructively until re-granted.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (safGrants.isEmpty()) {
                    Text(
                        text = "No persisted Android SAF URI grants held yet. Use 'Mount Folder (SAF)' when you want to attach external folders.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    safGrants.take(10).forEach { grant ->
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (grant.readableNow) QazBorder else QazCoral.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = grant.uriString,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (grant.readableNow) QazCyan else QazCoral,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Read=${grant.isReadPermission} · Write=${grant.isWritePermission} · ReadableNow=${grant.readableNow}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (grant.readableNow) QazEmerald else QazAmber,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { auditRevision += 1 },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("dualfiles_saf_reaudit_btn"),
                    ) {
                        Text("Re-Audit SAF", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val targetTier = if (activeTier.isReadMostly) IsolationTier.TIER_4_PYTHON_STORAGE else activeTier
                            val root = IsolationPolicyGuard.resolveTierRoot(context, targetTier)
                            val writeRes = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                                workspaceRoot = root,
                                relativePath = ".qaz_integrity_probe.txt",
                                content = "qaz-atomic-probe-tier-${targetTier.level}\n",
                            )
                            integrityStatus = writeRes.fold(
                                onSuccess = { res ->
                                    "PASS (${targetTier.name}): sha256=${res.identity.sha256Hex?.take(14)}… · backup=${res.backupFile != null} · conflict=${res.conflictDetected}"
                                },
                                onFailure = { err ->
                                    "Integrity probe blocked: ${err.message}"
                                },
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("dualfiles_atomic_verify_btn"),
                    ) {
                        Text("Verify Atomic SHA", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    }
                }

                integrityStatus?.let { status ->
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dualfiles_atomic_verify_status"),
                    ) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazEmerald,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (revokedCount > 0) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRegrantSafFolder()
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("dualfiles_saf_regrant_action_btn"),
                ) {
                    Text("Re-Grant SAF", color = QazAmber)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("dualfiles_saf_integrity_close_btn"),
            ) {
                Text("Close")
            }
        },
    )
}
