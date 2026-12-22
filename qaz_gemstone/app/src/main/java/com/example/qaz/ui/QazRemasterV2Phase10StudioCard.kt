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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.SyncLock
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazLinkCapabilityScope
import com.example.qaz.engines.QazRemasterV2Phase10QazLinkEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 10 (`RV2.10`, P2) Studio Card:
 * QAZ Link Phone-to-Desktop LAN QR Pairing, Revocable Capability Scopes,
 * Offline-Only Mode Toggle & AES-256-GCM End-to-End Encrypted Workspace Sync.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase10StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var grantedScopes by remember {
        mutableStateOf(
            setOf(
                QazLinkCapabilityScope.READ_STATUS_ONLY,
                QazLinkCapabilityScope.WORKSPACE_SYNC_FILES,
                QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL,
            )
        )
    }
    var peerRevoked by remember { mutableStateOf(false) }
    var offlineModeOnly by remember { mutableStateOf(false) }
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.10 QAZ Link & E2E Encrypted Sync ready.\n" +
                "Generate an ephemeral LAN-only QR pairing ticket, toggle scopes/revocation/offline mode, or run the AES-256-GCM & mutual-auth audit below."
        )
    }

    val livePosture = remember(grantedScopes, peerRevoked, offlineModeOnly) {
        QazRemasterV2Phase10QazLinkEngine.evaluateSessionPosture(
            grantedScopes = grantedScopes,
            peerRevoked = peerRevoked,
            offlineModeOnly = offlineModeOnly,
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase10_qazlink_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.55f)),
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
                        imageVector = Icons.Outlined.PhonelinkLock,
                        contentDescription = "Remaster v2.0 Phase 10 QAZ Link and Encrypted Sync",
                        tint = QazViolet,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 10 QAZ Link & E2E Sync",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "LAN QR Pairing · HMAC Mutual Auth · Revocable Scopes · AES-256-GCM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazViolet.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.10 P2",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazViolet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Capability Scopes + Revoke & Offline-Only Toggles (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    QazLinkCapabilityScope.REMOTE_PYTHON_KERNEL to "Python Kernel",
                    QazLinkCapabilityScope.REMOTE_MODEL_INFERENCE to "Local AI",
                    QazLinkCapabilityScope.WORKSPACE_SYNC_FILES to "E2E Sync",
                    QazLinkCapabilityScope.REMOTE_AVATAR_RENDER to "Avatar Render",
                ).forEach { (scope, label) ->
                    val active = scope in grantedScopes
                    FilterChip(
                        selected = active,
                        onClick = {
                            grantedScopes = if (active) grantedScopes - scope else grantedScopes + scope
                        },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rv2_phase10_scope_${scope.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazCyan.copy(alpha = 0.22f),
                            selectedLabelColor = QazCyan,
                        ),
                    )
                }

                FilterChip(
                    selected = peerRevoked,
                    onClick = { peerRevoked = !peerRevoked },
                    label = { Text(if (peerRevoked) "Peer REVOKED" else "Revoke Peer") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase10_revoke_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QazCoral.copy(alpha = 0.24f),
                        selectedLabelColor = QazCoral,
                    ),
                )

                FilterChip(
                    selected = offlineModeOnly,
                    onClick = { offlineModeOnly = !offlineModeOnly },
                    label = { Text(if (offlineModeOnly) "Offline-Only ON" else "Offline-Only") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase10_offline_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = QazEmerald.copy(alpha = 0.22f),
                        selectedLabelColor = QazEmerald,
                    ),
                )
            }

            // Live Execution Origin & Authorization Posture Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("rv2_phase10_posture_banner"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, if (peerRevoked) QazCoral.copy(alpha = 0.55f) else QazCyan.copy(alpha = 0.40f)),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = livePosture,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (peerRevoked) QazCoral else QazEmerald,
                    )
                    Text(
                        text = "LAN/loopback-only default · Zero unauthenticated HTTP/PTY ports · Secrets/models excluded from default sync.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Action Buttons (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazRemasterV2Phase10QazLinkEngine.runPhase10Audit(context)
                        consoleOutput = QazRemasterV2Phase10QazLinkEngine.formatCliReport(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase10_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 10 QAZ Link Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 10 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val (ticket, uri) = QazRemasterV2Phase10QazLinkEngine.generateEphemeralLanQrTicket()
                        consoleOutput = buildString {
                            appendLine("=== EPHEMERAL LAN-ONLY QR PAIRING TICKET ===")
                            appendLine("Pairing ID : ${ticket.pairingId} | Host=${ticket.hostEndpoint}:${ticket.port} (LAN-only=${ticket.lanOnlyEnforced})")
                            appendLine("Fingerprint: ${ticket.hostFingerprintSha256.take(16)}… | TTL=120s")
                            append("QR URI     : ${uri.take(96)}…")
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase10_qr_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = "Generate Ephemeral LAN QR Pairing Ticket",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("LAN QR Ticket", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val rep = QazRemasterV2Phase10QazLinkEngine.runPhase10Audit(context)
                        consoleOutput = QazRemasterV2Phase10QazLinkEngine.formatCryptoAndSecuritySummary(rep)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase10_crypto_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Verify HMAC-SHA256 Mutual Auth and AES-256-GCM Encryption",
                        tint = QazAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("HMAC & AES-GCM", color = QazAmber)
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase10QazLinkEngine.formatSyncExclusionAndConflictSummary()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase10_sync_button"),
                    border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SyncLock,
                        contentDescription = "Inspect Sync Secret Exclusions and Conflict Resolution",
                        tint = QazViolet,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Sync & Conflicts", color = QazViolet)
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
                        .testTag("rv2_phase10_output_console"),
                )
            }
        }
    }
}
