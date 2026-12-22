package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazEncryptedBackupEngine
import com.example.qaz.core.QazManifestSecurityAuditor
import com.example.qaz.core.QazPrivacyAndReleaseCatalog
import com.example.qaz.core.QazSecurityAuditEntry
import com.example.qaz.core.WirelessDebugAuthorization
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.power.AccessibleStatusLevel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * Phase 10 Settings Card 1: Offline-Only Mode, Confirmed Local AI Data Deletion,
 * Encrypted Local Backup, and Pre-Export Privacy Consent (Roadmap 451, 456, 459, 471, 473, 474, 495).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPhase10SecurityControlsCard(
    preferences: QazUserPreferences,
    activeModelName: String?,
    onSetOfflineOnlyMode: (Boolean) -> Unit,
    onDeleteSelectedModel: () -> Unit,
    onDeleteAllLocalAiData: () -> Unit,
    onExportEncryptedBackup: (String) -> Unit,
    onExportSupportBundleWithNotice: () -> Unit,
    wirelessDebugAuth: WirelessDebugAuthorization = WirelessDebugAuthorization(),
    onAuthorizeWirelessRemoteDebug: (wifi: Boolean, bluetooth: Boolean, remoteTerminal: Boolean) -> Unit = { _, _, _ -> },
    onRevokeWirelessRemoteDebug: () -> Unit = {},
    onOpenWirelessSystemSettings: (String) -> Unit = {},
    onTriggerCrashRecoveryDrill: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var confirmDeleteModel by remember { mutableStateOf(false) }
    var confirmWipeAllAi by remember { mutableStateOf(false) }
    var showExportNoticeDialog by remember { mutableStateOf(false) }
    var showEncryptedBackupDialog by remember { mutableStateOf(false) }
    var backupPassphrase by remember { mutableStateOf("") }
    var showWirelessAuthDialog by remember { mutableStateOf(false) }
    var scopeWifi by remember { mutableStateOf(true) }
    var scopeBluetooth by remember { mutableStateOf(true) }
    var scopeRemoteTerminal by remember { mutableStateOf(true) }
    var confirmSessionAuth by remember { mutableStateOf(false) }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_phase10_security_controls_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Security, Offline-Only & AI Data Controls",
                    style = MaterialTheme.typography.titleMedium,
                    color = QazCyan,
                    modifier = Modifier.weight(1f),
                )
                QazAccessibleStatusPill(
                    level = if (preferences.offlineOnlyMode) AccessibleStatusLevel.OK else AccessibleStatusLevel.INFO,
                    detail = if (preferences.offlineOnlyMode) "Offline-Only" else "Local-First",
                    colorBlindSafeBadges = preferences.colorBlindSafeBadges,
                )
            }

            Text(
                text = IsolationPolicyGuard.APP_LEVEL_ISOLATION_DISCLOSURE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Strict Offline-Only Operation Mode (Default)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Blocks outbound non-loopback network commands (qaz-curl/dns/tls/audit/ping) while keeping 127.0.0.1 loopback active. Dynamic .so/.dex/.jar files are always blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = preferences.offlineOnlyMode,
                    onCheckedChange = onSetOfflineOnlyMode,
                    modifier = Modifier.testTag("settings_offline_only_switch"),
                )
            }

            HorizontalDivider(color = QazBorder.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wireless, Bluetooth & Remote Debug Release",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (wirelessDebugAuth.authorized) QazAmber else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${wirelessDebugAuth.statusBadgeLabel()} · Unlocks Wi-Fi, Bluetooth & remote terminal debugging only while active and explicitly authorized inside this session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = wirelessDebugAuth.authorized,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            scopeWifi = true
                            scopeBluetooth = true
                            scopeRemoteTerminal = true
                            confirmSessionAuth = false
                            showWirelessAuthDialog = true
                        } else {
                            onRevokeWirelessRemoteDebug()
                        }
                    },
                    modifier = Modifier.testTag("settings_wireless_debug_switch"),
                )
            }

            if (wirelessDebugAuth.authorized) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (wirelessDebugAuth.wifiDebugEnabled) {
                        OutlinedButton(
                            onClick = { onOpenWirelessSystemSettings("WIFI") },
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("settings_open_wifi_btn"),
                        ) {
                            Text("Wi-Fi Settings", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                        OutlinedButton(
                            onClick = { onOpenWirelessSystemSettings("DEV_WIRELESS") },
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("settings_open_wireless_adb_btn"),
                        ) {
                            Text("Wireless ADB Dev", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                        }
                    }
                    if (wirelessDebugAuth.bluetoothDebugEnabled) {
                        OutlinedButton(
                            onClick = { onOpenWirelessSystemSettings("BLUETOOTH") },
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("settings_open_bt_btn"),
                        ) {
                            Text("Bluetooth Settings", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                        }
                    }
                    OutlinedButton(
                        onClick = onRevokeWirelessRemoteDebug,
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("settings_revoke_wireless_debug_btn"),
                    ) {
                        Text("Lock / Revoke Release", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                    }
                }
            }

            HorizontalDivider(color = QazBorder.copy(alpha = 0.45f))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onTriggerCrashRecoveryDrill,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_test_boot_recovery_btn"),
                ) {
                    Text("Test Bootloader Crash Recovery", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                }
                OutlinedButton(
                    onClick = { showExportNoticeDialog = true },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_phase10_support_bundle_btn"),
                ) {
                    Text("Support Bundle (Redacted)", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                }
                OutlinedButton(
                    onClick = { showEncryptedBackupDialog = true },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_phase10_encrypted_backup_btn"),
                ) {
                    Text("Encrypted Backup (AES-GCM)", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
                OutlinedButton(
                    onClick = { confirmDeleteModel = true },
                    enabled = !activeModelName.isNullOrBlank(),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_delete_selected_model_btn"),
                ) {
                    Text(
                        text = if (activeModelName != null) "Delete Model (${activeModelName.take(14)})" else "Delete Selected Model",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazAmber,
                    )
                }
                OutlinedButton(
                    onClick = { confirmWipeAllAi = true },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("settings_delete_all_ai_data_btn"),
                ) {
                    Text("Delete All Local AI Data", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                }
            }
        }
    }

    if (showWirelessAuthDialog) {
        val anyScopeSelected = scopeWifi || scopeBluetooth || scopeRemoteTerminal
        AlertDialog(
            onDismissRequest = { showWirelessAuthDialog = false },
            title = { Text("Authorize Wireless & Remote Debug Release", color = QazAmber) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "This session-scoped release unlocks selected wireless/remote debugging commands while keeping workspace tier canonical/symlink checks and .so/.dex/.jar blocking permanently enforced.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = scopeWifi,
                            onCheckedChange = { scopeWifi = it },
                            modifier = Modifier.testTag("scope_wifi_debug_chk"),
                        )
                        Text("Wi-Fi & Wireless ADB Debugging (qaz-wireless)", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = scopeBluetooth,
                            onCheckedChange = { scopeBluetooth = it },
                            modifier = Modifier.testTag("scope_bt_debug_chk"),
                        )
                        Text("Bluetooth Hardware Debugging (qaz-bt-debug)", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = scopeRemoteTerminal,
                            onCheckedChange = { scopeRemoteTerminal = it },
                            modifier = Modifier.testTag("scope_remote_terminal_chk"),
                        )
                        Text("Remote Terminal Commands (qaz-remote/curl/dns/tls/audit)", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(color = QazBorder.copy(alpha = 0.45f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = confirmSessionAuth,
                            onCheckedChange = { confirmSessionAuth = it },
                            modifier = Modifier.testTag("confirm_wireless_auth_chk"),
                        )
                        Text(
                            "I explicitly authorize this wireless/remote debug release for the current in-app session.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = QazCyan,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmSessionAuth && anyScopeSelected,
                    onClick = {
                        showWirelessAuthDialog = false
                        onAuthorizeWirelessRemoteDebug(scopeWifi, scopeBluetooth, scopeRemoteTerminal)
                    },
                    modifier = Modifier.testTag("confirm_authorize_wireless_debug_btn"),
                ) {
                    Text("Authorize Release")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWirelessAuthDialog = false }) { Text("Cancel") }
            },
            modifier = Modifier.testTag("dialog_authorize_wireless_debug"),
        )
    }

    if (confirmDeleteModel) {
        AlertDialog(
            onDismissRequest = { confirmDeleteModel = false },
            title = { Text("Delete Selected Model?", color = QazAmber) },
            text = {
                Text(
                    "Removes \"${activeModelName ?: "active model"}\" from the local registry and deletes any Tier 4 staged copy. Original user files outside QAZ are never modified.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteModel = false
                        onDeleteSelectedModel()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QazCoral),
                    modifier = Modifier.testTag("confirm_delete_selected_model_btn"),
                ) {
                    Text("Delete Model")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteModel = false }) { Text("Cancel") }
            },
            modifier = Modifier.testTag("dialog_confirm_delete_model"),
        )
    }

    if (confirmWipeAllAi) {
        AlertDialog(
            onDismissRequest = { confirmWipeAllAi = false },
            title = { Text("Delete All Local AI Data?", color = QazCoral) },
            text = {
                Text(
                    "Permanently deletes all indexed model manifests, Tier 4 staged model weights, QAZ Companion chat history, memory notes, and inference logs stored inside QAZ.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmWipeAllAi = false
                        onDeleteAllLocalAiData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QazCoral),
                    modifier = Modifier.testTag("confirm_delete_all_ai_btn"),
                ) {
                    Text("Wipe All AI Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipeAllAi = false }) { Text("Cancel") }
            },
            modifier = Modifier.testTag("dialog_confirm_wipe_all_ai"),
        )
    }

    if (showExportNoticeDialog) {
        val notice = remember { QazPrivacyAndReleaseCatalog.describeExternalExport("SUPPORT_BUNDLE") }
        AlertDialog(
            onDismissRequest = { showExportNoticeDialog = false },
            title = { Text(notice.title, color = QazEmerald) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Destination: ${notice.destinationBoundary}", style = MaterialTheme.typography.bodySmall)
                    Text("Included: ${notice.includedData}", style = MaterialTheme.typography.bodySmall, color = QazCyan)
                    Text("Excluded by Default: ${notice.excludedByDefault}", style = MaterialTheme.typography.bodySmall, color = QazAmber)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExportNoticeDialog = false
                        onExportSupportBundleWithNotice()
                    },
                    modifier = Modifier.testTag("confirm_export_support_bundle_btn"),
                ) {
                    Text("Export Support Bundle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportNoticeDialog = false }) { Text("Cancel") }
            },
            modifier = Modifier.testTag("dialog_external_export_notice"),
        )
    }

    if (showEncryptedBackupDialog) {
        val cryptoMeta = remember { QazEncryptedBackupEngine.metadata() }
        val exportNotice = remember { QazPrivacyAndReleaseCatalog.describeExternalExport("ENCRYPTED_BACKUP") }
        AlertDialog(
            onDismissRequest = { showEncryptedBackupDialog = false },
            title = { Text(exportNotice.title, color = QazCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${cryptoMeta.cipherSuite} · ${cryptoMeta.kdf}", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    Text(cryptoMeta.keyHandlingNotice, style = MaterialTheme.typography.bodySmall)
                    Text("Excluded: ${exportNotice.excludedByDefault}", style = MaterialTheme.typography.bodySmall, color = QazAmber)
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Passphrase (min 8 chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("encrypted_backup_passphrase_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = backupPassphrase.length >= 8,
                    onClick = {
                        val phrase = backupPassphrase
                        backupPassphrase = ""
                        showEncryptedBackupDialog = false
                        onExportEncryptedBackup(phrase)
                    },
                    modifier = Modifier.testTag("confirm_encrypted_backup_btn"),
                ) {
                    Text("Encrypt & Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupPassphrase = ""
                    showEncryptedBackupDialog = false
                }) { Text("Cancel") }
            },
            modifier = Modifier.testTag("dialog_encrypted_backup"),
        )
    }
}

private enum class TrustCenterSheetKind(val title: String) {
    PRIVACY("Privacy & Stored Data Inventory"),
    OFFLINE_MATRIX("Offline Capability Matrix"),
    AUDIT_TRAIL("Security Audit Trail"),
    KNOWN_ISSUES("Known Issues & Verification Truth"),
    RECOVERY_GUIDES("Recovery & Model Troubleshooting"),
    RELEASE_MANIFEST("Release Manifest & Compliance Gates"),
}

/**
 * Phase 10 Settings Card 2: Privacy Screen, Offline Capability Matrix, Security Audit Trail,
 * Known Issues, Recovery/Model Troubleshooting Guides & Release Manifest (Roadmap 455, 458, 469, 475, 476, 491, 496-499).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPhase10TrustCenterCard(
    auditEntries: List<QazSecurityAuditEntry>,
    onClearAuditTrail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeSheet by remember { mutableStateOf<TrustCenterSheetKind?>(null) }
    val manifestAudit = remember(context) { QazManifestSecurityAuditor.auditInstalledPackage(context) }
    val releaseManifest = remember { QazPrivacyAndReleaseCatalog.buildReleaseReadinessManifest() }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_phase10_trust_center_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Privacy, Trust Center & Release Guides",
                style = MaterialTheme.typography.titleMedium,
                color = QazMagenta,
            )
            Text(
                text = "Manifest audit: ${if (manifestAudit.passed) "PASS" else "CHECK"} · Audit events: ${auditEntries.size} · No Termux/tmux · Rootless · v${releaseManifest.versionName} (${releaseManifest.versionCode}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { activeSheet = TrustCenterSheetKind.PRIVACY },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("trust_btn_privacy"),
                ) { Text("Privacy Inventory", style = MaterialTheme.typography.labelSmall, color = QazEmerald) }

                OutlinedButton(
                    onClick = { activeSheet = TrustCenterSheetKind.OFFLINE_MATRIX },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("trust_btn_offline_matrix"),
                ) { Text("Offline Matrix", style = MaterialTheme.typography.labelSmall, color = QazCyan) }

                OutlinedButton(
                    onClick = { activeSheet = TrustCenterSheetKind.AUDIT_TRAIL },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("trust_btn_audit_trail"),
                ) { Text("Audit Trail (${auditEntries.size})", style = MaterialTheme.typography.labelSmall, color = QazAmber) }

                OutlinedButton(
                    onClick = { activeSheet = TrustCenterSheetKind.KNOWN_ISSUES },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("trust_btn_known_issues"),
                ) { Text("Known Issues", style = MaterialTheme.typography.labelSmall, color = QazAmber) }

                OutlinedButton(
                    onClick = { activeSheet = TrustCenterSheetKind.RECOVERY_GUIDES },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("trust_btn_recovery"),
                ) { Text("Recovery & Model Guide", style = MaterialTheme.typography.labelSmall, color = QazCyan) }

                OutlinedButton(
                    onClick = { activeSheet = TrustCenterSheetKind.RELEASE_MANIFEST },
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("trust_btn_release"),
                ) { Text("Release & Native Audit", style = MaterialTheme.typography.labelSmall, color = QazMagenta) }
            }
        }
    }

    val sheet = activeSheet
    if (sheet != null) {
        AlertDialog(
            onDismissRequest = { activeSheet = null },
            title = { Text(sheet.title, color = QazCyan) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (sheet) {
                        TrustCenterSheetKind.PRIVACY -> {
                            QazPrivacyAndReleaseCatalog.privacyInventory.forEach { item ->
                                Text(item.category, style = MaterialTheme.typography.labelLarge, color = QazEmerald)
                                Text("Location: ${item.storageLocation}", style = MaterialTheme.typography.bodySmall)
                                Text("Retention: ${item.retentionPolicy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Control: ${item.userControl}", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                HorizontalDivider(color = QazBorder.copy(alpha = 0.5f))
                            }
                        }
                        TrustCenterSheetKind.OFFLINE_MATRIX -> {
                            QazPrivacyAndReleaseCatalog.offlineCapabilityMatrix.forEach { row ->
                                Text(
                                    "${if (row.worksWithAllNetworksDisabled) "[OFFLINE OK]" else "[NET]"} ${row.module}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = QazCyan,
                                )
                                Text("Network: ${row.networkRequirement}", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                                Text(row.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                HorizontalDivider(color = QazBorder.copy(alpha = 0.5f))
                            }
                        }
                        TrustCenterSheetKind.AUDIT_TRAIL -> {
                            if (auditEntries.isEmpty()) {
                                Text("No security audit events recorded yet.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                auditEntries.asReversed().take(25).forEach { e ->
                                    Text("[${e.category.label}] ${e.outcome}", style = MaterialTheme.typography.labelMedium, color = QazAmber)
                                    Text(e.detail, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
                                    HorizontalDivider(color = QazBorder.copy(alpha = 0.4f))
                                }
                            }
                        }
                        TrustCenterSheetKind.KNOWN_ISSUES -> {
                            QazPrivacyAndReleaseCatalog.knownIssues.forEach { ki ->
                                Text("${ki.id}: ${ki.title}", style = MaterialTheme.typography.labelLarge, color = QazAmber)
                                Text("Source: ${ki.sourceStatus}", style = MaterialTheme.typography.bodySmall)
                                Text("Runtime: ${ki.runtimeStatus}", style = MaterialTheme.typography.bodySmall, color = QazCoral)
                                HorizontalDivider(color = QazBorder.copy(alpha = 0.4f))
                            }
                        }
                        TrustCenterSheetKind.RECOVERY_GUIDES -> {
                            Text("Recovery Playbooks", style = MaterialTheme.typography.titleSmall, color = QazCyan)
                            QazPrivacyAndReleaseCatalog.recoveryPlaybooks.forEach { pb ->
                                Text(pb.title, style = MaterialTheme.typography.labelLarge, color = QazEmerald)
                                Text("Symptom: ${pb.symptom}", style = MaterialTheme.typography.bodySmall)
                                pb.steps.forEachIndexed { idx, step ->
                                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                HorizontalDivider(color = QazBorder.copy(alpha = 0.4f))
                            }
                            Text("Offline Model Pipeline Guide (5 Stages)", style = MaterialTheme.typography.titleSmall, color = QazMagenta)
                            QazPrivacyAndReleaseCatalog.modelTroubleshootingStages.forEach { st ->
                                Text("${st.stageNumber}. ${st.stageName}", style = MaterialTheme.typography.labelLarge, color = QazCyan)
                                Text(st.whatItDoes, style = MaterialTheme.typography.bodySmall)
                                Text("Fix: ${st.commonFix}", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                            }
                        }
                        TrustCenterSheetKind.RELEASE_MANIFEST -> {
                            Text("Package: ${releaseManifest.applicationId}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
                            Text("Version: ${releaseManifest.versionName} (code ${releaseManifest.versionCode}) · API ${releaseManifest.minSdk}–${releaseManifest.targetSdk} · Room v${releaseManifest.roomSchemaVersion}", style = MaterialTheme.typography.bodySmall)
                            Text("ABIs: ${releaseManifest.supportedAbis.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            Text("Manifest Audit: ${manifestAudit.summary}", style = MaterialTheme.typography.bodySmall, color = if (manifestAudit.passed) QazEmerald else QazCoral)
                            Text("No Termux/tmux: ENFORCED · Rootless: ENFORCED", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                            Text("Hardware Gate: ${releaseManifest.physicalDeviceGateStatus}", style = MaterialTheme.typography.bodySmall, color = QazAmber)
                            Text("Signing Gate: ${releaseManifest.releaseSigningGateStatus}", style = MaterialTheme.typography.bodySmall, color = QazAmber)
                            HorizontalDivider(color = QazBorder.copy(alpha = 0.4f))
                            Text("Native Library Audit", style = MaterialTheme.typography.labelLarge, color = QazCyan)
                            QazPrivacyAndReleaseCatalog.nativeLibraryAudit.forEach { lib ->
                                Text("${lib.libraryName} (${lib.license})", style = MaterialTheme.typography.labelMedium)
                                Text("ABIs: ${lib.abiCoverage}", style = MaterialTheme.typography.bodySmall)
                                Text("Status: ${lib.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeSheet = null }) { Text("Close") }
            },
            dismissButton = if (sheet == TrustCenterSheetKind.AUDIT_TRAIL && auditEntries.isNotEmpty()) {
                {
                    TextButton(
                        onClick = {
                            onClearAuditTrail()
                        },
                        modifier = Modifier.testTag("trust_clear_audit_btn"),
                    ) { Text("Clear Audit", color = QazCoral) }
                }
            } else null,
            modifier = Modifier.testTag("trust_center_dialog_${sheet.name.lowercase()}"),
        )
    }
}
