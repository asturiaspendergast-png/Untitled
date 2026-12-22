package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.FoundryMemoryVerdict
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazPersonaCatalog
import com.example.qaz.companion.StarterDownloadJob
import com.example.qaz.companion.StarterInstallLifecycleState
import com.example.qaz.companion.StarterModelEntry
import com.example.qaz.companion.StarterModelInstaller
import com.example.qaz.companion.StarterModelStorage
import com.example.qaz.companion.StarterPinStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

/**
 * Beginner Starter Model Installation Center ("AI Model Foundry") inside QAZ Companion (Roadmap 065-085).
 * Displays reviewed bundled catalog cards, storage reserve vs separate RAM readiness,
 * per-model license & one-time network consent, DownloadManager progress/cancel, verification status,
 * manual SAF import fallback, and removal / export actions.
 */
@Composable
fun QazModelFoundryPanel(
    companionState: QazCompanionUiState,
    strictOfflineOnlyMode: Boolean,
    availableRamBytes: Long?,
    onRefreshFoundry: () -> Unit,
    onStartDownload: (StarterModelEntry, Boolean) -> Unit,
    onCancelDownload: (String) -> Unit,
    onSelectInstalledModel: (OfflineLlmManifest) -> Unit,
    onLoadRuntime: () -> Unit,
    onSelectPersona: (String) -> Unit,
    onExportModel: (OfflineLlmManifest) -> Unit,
    onRemoveModel: (OfflineLlmManifest) -> Unit,
    onPickManualSafModel: () -> Unit,
    onSelectTaskerFeature: (com.example.qaz.companion.QazAiTaskerFeatureId) -> Unit = {},
    onSelectTaskerFolder: (com.example.qaz.companion.QazAiTaskerFolderId?) -> Unit = {},
    onExecuteTaskerCollaboration: (
        com.example.qaz.companion.QazAiTaskerFeatureId,
        String,
        String,
        String,
        String,
    ) -> Unit = { _, _, _, _, _ -> },
    onSendToQazChat: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
) {
    val context = LocalContext.current
    val foundry = companionState.foundryState
    var pendingConsentEntry by remember { mutableStateOf<StarterModelEntry?>(null) }

    Surface(
        color = QazTerminalBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, QazCyan.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_model_foundry_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (scrollable) {
                        Modifier
                            .heightIn(max = 540.dp)
                            .verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    },
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI MODEL FOUNDRY · BEGINNER STARTER CENTER",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Guided GGUF setup · No terminal commands or server URLs required",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRefreshFoundry,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("foundry_refresh_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh AI Model Foundry Catalog & Storage",
                        tint = QazCyan,
                    )
                }
            }

            // Explicit Internet Download vs Offline Inference Disclosure (Roadmap 066, 071)
            Surface(
                color = QazSurface.copy(alpha = 0.8f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("foundry_network_disclosure"),
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Offline-First Policy Notice",
                        tint = QazEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = buildString {
                            append("Opt-in downloads only: QAZ never downloads weights on launch. ")
                            append("Downloading a starter file uses HTTPS once via Android DownloadManager; once installed, ")
                            append("local GGUF inference runs completely offline. ")
                            append(
                                if (strictOfflineOnlyMode) {
                                    "Strict Offline-Only Mode stays ENABLED afterward."
                                } else {
                                    "Download permission stays scoped solely to the selected model."
                                },
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Storage & Uninstall Retention Summary (Roadmap 072, 074, 085)
            Surface(
                color = QazSurface.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("foundry_storage_summary"),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = QazAmber, modifier = Modifier.size(15.dp))
                        Text(
                            text = "App-Specific Model Storage: ${OfflineModelInspector.formatSize(foundry.freeStorageBytes)} free (+256 MB safety reserve enforced)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazAmber,
                        )
                    }
                    Text(
                        text = StarterModelStorage.UNINSTALL_RETENTION_WARNING,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!foundry.lastFoundryNotice.isNullOrBlank()) {
                Text(
                    text = foundry.lastFoundryNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = QazCyan,
                    modifier = Modifier.testTag("foundry_last_notice"),
                )
            }

            if (!foundry.catalogLoadError.isNullOrBlank()) {
                Surface(
                    color = QazCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazCoral),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = foundry.catalogLoadError,
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCoral,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            if (foundry.catalogModels.isNotEmpty() && foundry.catalogModels.none { it.isDownloadEnabled }) {
                Surface(
                    color = QazAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("foundry_draft_pin_banner"),
                ) {
                    Text(
                        text = "Fail-Closed Catalog Guard (${foundry.catalogStatus}): Remote downloads are disabled until each row has an immutable 40-char commit SHA, 64-hex SHA-256, and exact byte size. Use Manual SAF Import below for local GGUFs.",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazAmber,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            // Starter Model Cards (SmolLM2, TinyLlama, Phi-3)
            foundry.catalogModels.forEach { entry ->
                val activeJob = foundry.activeDownloads[entry.id]
                val installedManifest = companionState.modelRegistry.firstOrNull { reg ->
                    !reg.archived && (
                        reg.fileName.equals(entry.filename, ignoreCase = true) ||
                            (entry.pinStatus == StarterPinStatus.PINNED_READY && reg.sha256.equals(entry.sha256, ignoreCase = true))
                        )
                }
                val isCurrentlySelected = installedManifest != null &&
                    companionState.loadedManifest?.let {
                        OfflineModelInspector.manifestKey(it) == OfflineModelInspector.manifestKey(installedManifest)
                    } == true

                FoundryStarterModelCard(
                    entry = entry,
                    activeJob = activeJob,
                    installedManifest = installedManifest,
                    isCurrentlySelected = isCurrentlySelected,
                    isRuntimeResident = companionState.isRuntimeResident,
                    activePersonaId = companionState.activePersonaId,
                    freeStorageBytes = foundry.freeStorageBytes,
                    availableRamBytes = availableRamBytes,
                    storageCheckProvider = { bytes ->
                        StarterModelStorage.checkStorageForModel(
                            context = context,
                            expectedModelBytes = bytes,
                            availableBytesOverride = foundry.freeStorageBytes,
                        )
                    },
                    onClickInstall = { pendingConsentEntry = entry },
                    onCancelDownload = { onCancelDownload(entry.id) },
                    onSelectInstalledModel = { manifest -> onSelectInstalledModel(manifest) },
                    onLoadRuntime = onLoadRuntime,
                    onSelectPersona = onSelectPersona,
                    onExportModel = { manifest -> onExportModel(manifest) },
                    onRemoveModel = { manifest -> onRemoveModel(manifest) },
                )
            }

            // Manual SAF Import Fallback (Roadmap 084)
            Surface(
                color = QazSurface.copy(alpha = 0.72f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("foundry_manual_saf_card"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = QazMagenta,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manual Offline SAF Import Fallback",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazMagenta,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Already transferred a GGUF offline? Pick it directly via Android SAF with license confirmation and bounded header verification.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onPickManualSafModel,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("foundry_manual_saf_btn"),
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Pick Local Model via SAF", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pick Local", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // QAZ AI Tasker · 9 Capabilities organized in Folders & Small Icons with External AI Collaborators
            QazAiTaskerPanel(
                selectedFeature = companionState.activeTaskerFeature,
                selectedFolder = companionState.activeTaskerFolder,
                lastCollaborationResult = companionState.lastTaskerResult,
                onSelectFeature = onSelectTaskerFeature,
                onSelectFolder = onSelectTaskerFolder,
                onExecuteCollaboration = onExecuteTaskerCollaboration,
                onSendToQazChat = onSendToQazChat,
            )
        }
    }

    val consentEntry = pendingConsentEntry
    if (consentEntry != null) {
        QazFoundryInstallConsentDialog(
            entry = consentEntry,
            strictOfflineOnlyMode = strictOfflineOnlyMode,
            onConfirmDownload = { allowMetered ->
                pendingConsentEntry = null
                onStartDownload(consentEntry, allowMetered)
            },
            onDismiss = { pendingConsentEntry = null },
        )
    }
}

@Composable
private fun FoundryStarterModelCard(
    entry: StarterModelEntry,
    activeJob: StarterDownloadJob?,
    installedManifest: OfflineLlmManifest?,
    isCurrentlySelected: Boolean,
    isRuntimeResident: Boolean,
    activePersonaId: String,
    freeStorageBytes: Long,
    availableRamBytes: Long?,
    storageCheckProvider: (Long) -> com.example.qaz.companion.FoundryStorageCheck,
    onClickInstall: () -> Unit,
    onCancelDownload: () -> Unit,
    onSelectInstalledModel: (OfflineLlmManifest) -> Unit,
    onLoadRuntime: () -> Unit,
    onSelectPersona: (String) -> Unit,
    onExportModel: (OfflineLlmManifest) -> Unit,
    onRemoveModel: (OfflineLlmManifest) -> Unit,
) {
    val storageCheck = remember(entry.id, entry.effectiveSizeBytes, freeStorageBytes) {
        storageCheckProvider(entry.effectiveSizeBytes)
    }
    val memoryAssessment = remember(entry.id, availableRamBytes) {
        StarterModelInstaller.assessMemoryForCatalogEntry(entry, availableRamBytes)
    }

    val borderColor = when {
        installedManifest != null -> QazEmerald.copy(alpha = 0.75f)
        activeJob != null -> QazCyan
        entry.isRecommendedFirstInstall -> QazCyan.copy(alpha = 0.75f)
        else -> QazCyan.copy(alpha = 0.35f)
    }

    Surface(
        color = QazSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("foundry_card_${entry.id}"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.tier,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.isRecommendedFirstInstall) QazEmerald else QazAmber,
                    )
                }
                val badgeText = when {
                    installedManifest?.integrityStale == true -> "Integrity Stale"
                    isCurrentlySelected && isRuntimeResident -> StarterInstallLifecycleState.RUNTIME_READY.label
                    installedManifest != null -> StarterInstallLifecycleState.INDEXED.label
                    activeJob != null -> activeJob.lifecycleState.label
                    entry.isDownloadEnabled -> "Ready to Install"
                    else -> "Pin Required"
                }
                val badgeColor = when {
                    installedManifest?.integrityStale == true -> QazCoral
                    installedManifest != null -> QazEmerald
                    activeJob != null -> QazCyan
                    entry.isDownloadEnabled -> QazCyan
                    else -> QazAmber
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = "File: ${entry.filename} · ${entry.quantization} · ${OfflineModelInspector.formatSize(entry.effectiveSizeBytes)} · Ctx: ${entry.deviceDefaultContext} (max ${entry.modelCardMaxContext})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = entry.attributionNote,
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.isCommunityQuantization) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Separate Storage Check Row (Roadmap 072)
            Text(
                text = storageCheck.summary,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (storageCheck.hasEnoughSpace) QazEmerald else QazCoral,
                modifier = Modifier.testTag("foundry_storage_check_${entry.id}"),
            )
            storageCheck.recoveryGuidance?.let { guide ->
                Text(
                    text = guide,
                    style = MaterialTheme.typography.labelSmall,
                    color = QazCoral,
                )
            }

            // Separate Memory Fit Assessment Row (Roadmap 073)
            val memColor = when (memoryAssessment.verdict) {
                FoundryMemoryVerdict.SAFE_TO_LOAD_NOW -> QazEmerald
                FoundryMemoryVerdict.LOADABLE_REDUCED_CONTEXT -> QazAmber
                FoundryMemoryVerdict.INSTALLED_CANNOT_SAFELY_LOAD_NOW -> QazCoral
                FoundryMemoryVerdict.UNKNOWN_MEMORY -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("foundry_memory_check_${entry.id}"),
            ) {
                Icon(Icons.Default.Memory, contentDescription = null, tint = memColor, modifier = Modifier.size(14.dp))
                Text(
                    text = "RAM: ${memoryAssessment.verdict.badgeLabel} · ${memoryAssessment.explanation}",
                    style = MaterialTheme.typography.labelSmall,
                    color = memColor,
                )
            }

            if (activeJob != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { activeJob.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("foundry_progress_${entry.id}"),
                        color = QazCyan,
                        trackColor = QazTerminalBg,
                        gapSize = 0.dp,
                    )
                    Text(
                        text = "${activeJob.transferStatus.label} · ${OfflineModelInspector.formatSize(activeJob.bytesDownloaded)} / ${OfflineModelInspector.formatSize(activeJob.totalBytes)} (${activeJob.progressPercent}%)" +
                            (activeJob.reasonDetail?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                    )
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("foundry_cancel_btn_${entry.id}"),
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = "Cancel Download", tint = QazCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel & Remove Partial", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                    }
                }
            } else if (installedManifest != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isCurrentlySelected) {
                        Button(
                            onClick = { onSelectInstalledModel(installedManifest) },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("foundry_activate_btn_${entry.id}"),
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Set Active for QAZ", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Button(
                            onClick = onLoadRuntime,
                            enabled = memoryAssessment.safeToLoadNow && !isRuntimeResident,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("foundry_load_btn_${entry.id}"),
                        ) {
                            Text(
                                if (isRuntimeResident) "Runtime Ready" else "Load Runtime",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onSelectPersona(QazPersonaCatalog.ID_QAZ) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("foundry_use_qaz_${entry.id}"),
                    ) {
                        val isQaz = activePersonaId == QazPersonaCatalog.ID_QAZ
                        Text(
                            text = if (isQaz) "QAZ (Active)" else "Use with QAZ",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                        )
                    }
                    OutlinedButton(
                        onClick = { onSelectPersona(QazPersonaCatalog.ID_VERA_BISHOP) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("foundry_use_vera_${entry.id}"),
                    ) {
                        val isVera = activePersonaId == QazPersonaCatalog.ID_VERA_BISHOP
                        Text(
                            text = if (isVera) "Vera (Active)" else "Use with Vera",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazMagenta,
                        )
                    }
                    OutlinedButton(
                        onClick = { onExportModel(installedManifest) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("foundry_export_btn_${entry.id}"),
                    ) {
                        Text("Export", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                    }
                    OutlinedButton(
                        onClick = { onRemoveModel(installedManifest) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("foundry_remove_btn_${entry.id}"),
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Model", tint = QazCoral, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                    }
                }
            } else {
                val canInstall = entry.isDownloadEnabled && storageCheck.hasEnoughSpace
                Button(
                    onClick = onClickInstall,
                    enabled = canInstall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .testTag("foundry_install_btn_${entry.id}"),
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = "Install ${entry.displayName}", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            !entry.isDownloadEnabled -> "Install Disabled (Release Pin Required)"
                            !storageCheck.hasEnoughSpace -> "Install Blocked (Insufficient Storage)"
                            else -> "Install ${entry.displayName}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                entry.pinValidationReason?.let { pinMsg ->
                    Text(
                        text = pinMsg,
                        style = MaterialTheme.typography.labelSmall,
                        color = QazAmber,
                        modifier = Modifier.testTag("foundry_pin_reason_${entry.id}"),
                    )
                }
            }
        }
    }
}

/**
 * Pre-download per-model license acceptance + scoped one-time HTTPS network authorization dialog
 * with Wi-Fi / unmetered default and explicit metered-data opt-in (Roadmap 066, 070, 071, 076).
 */
@Composable
fun QazFoundryInstallConsentDialog(
    entry: StarterModelEntry,
    strictOfflineOnlyMode: Boolean,
    onConfirmDownload: (allowMeteredData: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var licenseAccepted by remember(entry.id, entry.revision) { mutableStateOf(false) }
    var networkAuthorizedOnce by remember(entry.id, entry.revision) { mutableStateOf(false) }
    var allowMeteredData by remember(entry.id, entry.revision) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Authorize Starter Model Download")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .testTag("foundry_consent_dialog"),
            ) {
                Text(
                    text = "${entry.displayName} (${OfflineModelInspector.formatSize(entry.effectiveSizeBytes)}, ${entry.quantization})",
                    style = MaterialTheme.typography.titleSmall,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = entry.attributionNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (entry.isCommunityQuantization) QazAmber else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Pinned Commit: ${entry.revision}\nSHA-256: ${entry.sha256}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (strictOfflineOnlyMode) {
                    Text(
                        text = "Strict Offline-Only Mode is active. Confirming below grants a one-time HTTPS DownloadManager transfer ONLY for this GGUF file without disabling global offline mode or enabling cloud inference.",
                        style = MaterialTheme.typography.bodySmall,
                        color = QazEmerald,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .clickable { licenseAccepted = !licenseAccepted },
                ) {
                    Checkbox(
                        checked = licenseAccepted,
                        onCheckedChange = { licenseAccepted = it },
                        modifier = Modifier.testTag("foundry_consent_license_checkbox"),
                    )
                    Text(
                        text = "I accept the ${entry.license} license & attribution terms.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .clickable { networkAuthorizedOnce = !networkAuthorizedOnce },
                ) {
                    Checkbox(
                        checked = networkAuthorizedOnce,
                        onCheckedChange = { networkAuthorizedOnce = it },
                        modifier = Modifier.testTag("foundry_consent_network_checkbox"),
                    )
                    Text(
                        text = "Authorize one-time HTTPS download to app-specific storage; keep local generation offline.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .clickable { allowMeteredData = !allowMeteredData },
                ) {
                    Checkbox(
                        checked = allowMeteredData,
                        onCheckedChange = { allowMeteredData = it },
                        modifier = Modifier.testTag("foundry_consent_metered_checkbox"),
                    )
                    Text(
                        text = "Allow mobile / metered data (default is Wi-Fi / unmetered only; roaming stays blocked).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDownload(allowMeteredData) },
                enabled = licenseAccepted && networkAuthorizedOnce && entry.isDownloadEnabled,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("foundry_consent_confirm_btn"),
            ) {
                Text("Download & Verify")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}
