package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import com.example.qaz.companion.OfflineModelInspector
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.core.FileConflictPolicy
import com.example.qaz.core.FileTypeFilter
import com.example.qaz.core.QazFileBookmark
import com.example.qaz.core.QazFileOperationsEngine
import com.example.qaz.core.TransferStatus
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import com.example.qaz.viewmodel.FilesBrowserUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

private enum class DualFilesSort(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Date"),
    ;

    fun next(): DualFilesSort = when (this) {
        NAME -> SIZE
        SIZE -> DATE
        DATE -> NAME
    }
}

private fun filterAndSortEntries(
    entries: List<FileEntry>,
    query: String,
    sort: DualFilesSort,
    typeFilter: FileTypeFilter = FileTypeFilter.ALL,
    showHidden: Boolean = true,
): List<FileEntry> {
    val q = query.trim()
    val filtered = entries.filter { entry ->
        QazFileOperationsEngine.matchesFilter(entry, typeFilter, showHidden) &&
            (q.isEmpty() || entry.name.contains(q, ignoreCase = true))
    }
    return when (sort) {
        DualFilesSort.NAME -> filtered.sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        DualFilesSort.SIZE -> filtered.sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenByDescending { it.sizeBytes ?: 0L })
        DualFilesSort.DATE -> filtered.sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenByDescending { it.lastModifiedMs })
    }
}

@Composable
fun DualFilesScreen(
    filesState: FilesBrowserUiState,
    volumeMounts: List<VolumeMountEntity>,
    onSelectTier: (IsolationTier) -> Unit,
    onOpenContainerDir: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onRefreshContainer: () -> Unit,
    onCreateContainerItem: (String, Boolean) -> Unit,
    onDeleteContainerItem: (FileEntry) -> Unit,
    onInspectContainerFile: (FileEntry) -> Unit,
    onDismissPreview: () -> Unit,
    onOpenInVim: (IsolationTier, String) -> Unit,
    onRunPythonInTerminal: (IsolationTier, String) -> Unit,
    onPickSafFolder: (IsolationTier) -> Unit,
    onSelectMount: (String) -> Unit,
    onRefreshSaf: () -> Unit,
    onCreateSafItem: (String, Boolean) -> Unit,
    onDeleteSafItem: (FileEntry) -> Unit,
    onOpenSafInVim: (FileEntry) -> Unit,
    onImportSafToTier4: (FileEntry) -> Unit,
    onUnmountVolume: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateSafDir: (FileEntry) -> Unit = {},
    onNavigateSafUp: () -> Unit = {},
    onRenameSafItem: (FileEntry, String) -> Unit = { _, _ -> },
    onExportContainerToSaf: (FileEntry) -> Unit = {},
    onRegrantSafFolder: () -> Unit = {},
    onDuplicateContainerFile: (FileEntry) -> Unit = {},
    onLoadOfflineModel: (FileEntry, Boolean) -> Unit = { _, _ -> },
    onToggleShowHidden: () -> Unit = {},
    onSetFileTypeFilter: (FileTypeFilter) -> Unit = {},
    onSetConflictPolicy: (FileConflictPolicy) -> Unit = {},
    onToggleSelectFile: (String) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onBatchCopyToTier: (IsolationTier) -> Unit = {},
    onBatchMoveToTier: (IsolationTier) -> Unit = {},
    onBatchTrashSelected: () -> Unit = {},
    onBatchRenameSelected: (String) -> Unit = {},
    onUndoBatch: () -> Unit = {},
    onCreateArchiveFromSelected: (String) -> Unit = {},
    onExtractArchive: (FileEntry) -> Unit = {},
    onInspectHex: (FileEntry) -> Unit = {},
    onInspectLogTail: (FileEntry) -> Unit = {},
    onInspectChecksum: (FileEntry) -> Unit = {},
    onCancelTransfer: (String) -> Unit = {},
    onRetryTransfer: (String) -> Unit = {},
    onAddBookmark: () -> Unit = {},
    onOpenBookmark: (QazFileBookmark) -> Unit = {},
    onRemoveBookmark: (String) -> Unit = {},
    onRestoreTrash: (String) -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    onClearHistory: () -> Unit = {},
    onOpenTerminalHere: () -> Unit = {},
    onCalculateFolderSize: () -> Unit = {},
    onCreateSnapshot: () -> Unit = {},
    onPreviewSnapshot: (String) -> Unit = {},
    onDismissSnapshotPreview: () -> Unit = {},
    onApplySnapshotRestore: (Boolean) -> Unit = {},
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf<Pair<Boolean, Boolean>?>(null) } // (isSaf, isDir)
    var createInput by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var mountTier by remember { mutableStateOf(IsolationTier.TIER_4_PYTHON_STORAGE) }
    var vfsSearch by rememberSaveable { mutableStateOf("") }
    var safSearch by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(DualFilesSort.NAME) }
    var showTrashDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showQuotasDialog by remember { mutableStateOf(false) }
    var showSnapshotDialog by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var showBatchZipDialog by remember { mutableStateOf(false) }
    var showEra2ToolsDialog by remember { mutableStateOf(false) }
    var showSafIntegrityDialog by remember { mutableStateOf(false) }
    val hasActiveSafMount = filesState.selectedMountId != null && filesState.safHasValidGrant
    val localContext = androidx.compose.ui.platform.LocalContext.current
    val safWatchdogReport = remember(volumeMounts, filesState.safHasValidGrant) {
        com.example.qaz.engines.QazSafGrantWatchdog.auditLiveMounts(localContext, volumeMounts)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        val wide = maxWidth >= 720.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Qphase 14: SAF Grant Health Watchdog 1-Tap Recovery Banner
            QazSafHealthWatchdogBanner(
                report = safWatchdogReport,
                onRegrantSafFolder = onRegrantSafFolder,
            )

            // Qphase 12 & 13: Compact Tier Search & Visual Diff Launcher Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SAF Health: ${safWatchdogReport.healthyCount}/${safWatchdogReport.checkedSafCount} ok",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (safWatchdogReport.hasIssues) QazAmber else QazEmerald,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { showSafIntegrityDialog = true },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("dualfiles_saf_integrity_btn"),
                    ) {
                        Text("SAF & SHA", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { showEra2ToolsDialog = true },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("dualfiles_era2_tools_btn"),
                    ) {
                        Text("Search & Diff", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (!wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaneSwitchTab(
                        label = "Linux 4-Tier VFS",
                        selected = selectedTab == 0,
                        testTag = "files_tab_vfs",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 0 },
                    )
                    PaneSwitchTab(
                        label = "Android SAF (${volumeMounts.size})",
                        selected = selectedTab == 1,
                        testTag = "files_tab_saf",
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 1 },
                    )
                }
            }

            if (wide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContainerVfsPane(
                        filesState = filesState,
                        canExportToSaf = hasActiveSafMount,
                        searchQuery = vfsSearch,
                        onSearchQueryChange = { vfsSearch = it },
                        sortMode = sortMode,
                        onCycleSort = { sortMode = sortMode.next() },
                        onSelectTier = onSelectTier,
                        onOpenDir = onOpenContainerDir,
                        onNavigateUp = onNavigateUp,
                        onRefresh = onRefreshContainer,
                        onRequestCreate = { isDir ->
                            createInput = ""
                            showCreateDialog = false to isDir
                        },
                        onDelete = onDeleteContainerItem,
                        onInspect = onInspectContainerFile,
                        onOpenInVim = { entry -> onOpenInVim(filesState.activeTier, entry.pathOrUri) },
                        onRunPython = { entry -> onRunPythonInTerminal(filesState.activeTier, entry.pathOrUri) },
                        onExportToSaf = onExportContainerToSaf,
                        onDuplicate = onDuplicateContainerFile,
                        onLoadModel = { entry -> onLoadOfflineModel(entry, false) },
                        onToggleShowHidden = onToggleShowHidden,
                        onSetFileTypeFilter = onSetFileTypeFilter,
                        onSetConflictPolicy = onSetConflictPolicy,
                        onToggleSelectFile = onToggleSelectFile,
                        onClearSelection = onClearSelection,
                        onBatchCopyToTier = onBatchCopyToTier,
                        onBatchMoveToTier = onBatchMoveToTier,
                        onBatchTrashSelected = onBatchTrashSelected,
                        onRequestBatchRename = { showBatchRenameDialog = true },
                        onRequestBatchZip = { showBatchZipDialog = true },
                        onUndoBatch = onUndoBatch,
                        onExtractArchive = onExtractArchive,
                        onCancelTransfer = onCancelTransfer,
                        onRetryTransfer = onRetryTransfer,
                        onAddBookmark = onAddBookmark,
                        onOpenBookmark = onOpenBookmark,
                        onOpenTrash = { showTrashDialog = true },
                        onOpenHistory = { showHistoryDialog = true },
                        onOpenQuotas = { showQuotasDialog = true },
                        onOpenSnapshots = { showSnapshotDialog = true },
                        onOpenTerminalHere = onOpenTerminalHere,
                        onCalculateFolderSize = onCalculateFolderSize,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (filesState.selectedPaths.isNotEmpty() && hasActiveSafMount) QazEmerald else QazBorder),
                        modifier = Modifier
                            .width(72.dp)
                            .testTag("files_landscape_transfer_dock"),
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "DROP",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedButton(
                                onClick = {
                                    val firstSel = filesState.containerEntries.firstOrNull {
                                        !it.isDirectory && it.pathOrUri in filesState.selectedPaths
                                    }
                                    if (firstSel != null) onExportContainerToSaf(firstSel)
                                },
                                enabled = hasActiveSafMount && filesState.selectedPaths.isNotEmpty(),
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("files_landscape_drop_to_saf"),
                            ) {
                                Text("→SAF", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    val firstSafFile = filesState.safEntries.firstOrNull { !it.isDirectory }
                                    if (firstSafFile != null) onImportSafToTier4(firstSafFile)
                                },
                                enabled = filesState.safEntries.any { !it.isDirectory },
                                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("files_landscape_drop_to_l4"),
                            ) {
                                Text("←L4", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    AndroidSafPane(
                        filesState = filesState,
                        volumeMounts = volumeMounts,
                        mountTier = mountTier,
                        searchQuery = safSearch,
                        onSearchQueryChange = { safSearch = it },
                        sortMode = sortMode,
                        onChangeMountTier = { mountTier = it },
                        onPickSafFolder = { onPickSafFolder(mountTier) },
                        onSelectMount = onSelectMount,
                        onRefreshSaf = onRefreshSaf,
                        onNavigateSafDir = onNavigateSafDir,
                        onNavigateSafUp = onNavigateSafUp,
                        onRequestCreate = { isDir ->
                            createInput = ""
                            showCreateDialog = true to isDir
                        },
                        onRequestRename = { entry ->
                            renameInput = entry.name
                            renameTarget = entry
                        },
                        onDeleteSafItem = onDeleteSafItem,
                        onOpenSafInVim = onOpenSafInVim,
                        onImportSafToTier4 = onImportSafToTier4,
                        onUnmountVolume = onUnmountVolume,
                        onRegrantSafFolder = onRegrantSafFolder,
                        onLoadModel = { entry -> onLoadOfflineModel(entry, true) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                }
            } else if (selectedTab == 0) {
                ContainerVfsPane(
                    filesState = filesState,
                    canExportToSaf = hasActiveSafMount,
                    searchQuery = vfsSearch,
                    onSearchQueryChange = { vfsSearch = it },
                    sortMode = sortMode,
                    onCycleSort = { sortMode = sortMode.next() },
                    onSelectTier = onSelectTier,
                    onOpenDir = onOpenContainerDir,
                    onNavigateUp = onNavigateUp,
                    onRefresh = onRefreshContainer,
                    onRequestCreate = { isDir ->
                        createInput = ""
                        showCreateDialog = false to isDir
                    },
                    onDelete = onDeleteContainerItem,
                    onInspect = onInspectContainerFile,
                    onOpenInVim = { entry -> onOpenInVim(filesState.activeTier, entry.pathOrUri) },
                    onRunPython = { entry -> onRunPythonInTerminal(filesState.activeTier, entry.pathOrUri) },
                    onExportToSaf = onExportContainerToSaf,
                    onDuplicate = onDuplicateContainerFile,
                    onLoadModel = { entry -> onLoadOfflineModel(entry, false) },
                    onToggleShowHidden = onToggleShowHidden,
                    onSetFileTypeFilter = onSetFileTypeFilter,
                    onSetConflictPolicy = onSetConflictPolicy,
                    onToggleSelectFile = onToggleSelectFile,
                    onClearSelection = onClearSelection,
                    onBatchCopyToTier = onBatchCopyToTier,
                    onBatchMoveToTier = onBatchMoveToTier,
                    onBatchTrashSelected = onBatchTrashSelected,
                    onRequestBatchRename = { showBatchRenameDialog = true },
                    onRequestBatchZip = { showBatchZipDialog = true },
                    onUndoBatch = onUndoBatch,
                    onExtractArchive = onExtractArchive,
                    onCancelTransfer = onCancelTransfer,
                    onRetryTransfer = onRetryTransfer,
                    onAddBookmark = onAddBookmark,
                    onOpenBookmark = onOpenBookmark,
                    onOpenTrash = { showTrashDialog = true },
                    onOpenHistory = { showHistoryDialog = true },
                    onOpenQuotas = { showQuotasDialog = true },
                    onOpenSnapshots = { showSnapshotDialog = true },
                    onOpenTerminalHere = onOpenTerminalHere,
                    onCalculateFolderSize = onCalculateFolderSize,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            } else {
                AndroidSafPane(
                    filesState = filesState,
                    volumeMounts = volumeMounts,
                    mountTier = mountTier,
                    searchQuery = safSearch,
                    onSearchQueryChange = { safSearch = it },
                    sortMode = sortMode,
                    onChangeMountTier = { mountTier = it },
                    onPickSafFolder = { onPickSafFolder(mountTier) },
                    onSelectMount = onSelectMount,
                    onRefreshSaf = onRefreshSaf,
                    onNavigateSafDir = onNavigateSafDir,
                    onNavigateSafUp = onNavigateSafUp,
                    onRequestCreate = { isDir ->
                        createInput = ""
                        showCreateDialog = true to isDir
                    },
                    onRequestRename = { entry ->
                        renameInput = entry.name
                        renameTarget = entry
                    },
                    onDeleteSafItem = onDeleteSafItem,
                    onOpenSafInVim = onOpenSafInVim,
                    onImportSafToTier4 = onImportSafToTier4,
                    onUnmountVolume = onUnmountVolume,
                    onRegrantSafFolder = onRegrantSafFolder,
                    onLoadModel = { entry -> onLoadOfflineModel(entry, true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }

    if (filesState.previewTitle != null && filesState.previewBody != null) {
        val targetEntry = filesState.containerEntries.firstOrNull { it.pathOrUri == filesState.previewTargetRelPath }
        AlertDialog(
            onDismissRequest = onDismissPreview,
            modifier = Modifier.testTag("files_preview_dialog"),
            title = { Text("${filesState.previewTitle} [${filesState.previewKind.label}]") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (targetEntry != null) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onInspectContainerFile(targetEntry) },
                                modifier = Modifier.testTag("preview_mode_text"),
                            ) { Text("Text", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { onInspectLogTail(targetEntry) },
                                modifier = Modifier.testTag("preview_mode_logtail"),
                            ) { Text("Log Tail", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { onInspectHex(targetEntry) },
                                modifier = Modifier.testTag("preview_mode_hex"),
                            ) { Text("Hex", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { onInspectChecksum(targetEntry) },
                                modifier = Modifier.testTag("preview_mode_sha256"),
                            ) { Text("SHA-256", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    Text(
                        text = filesState.previewBody,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissPreview) { Text("Close") }
            },
        )
    }

    if (showTrashDialog) {
        FilesTrashDialog(
            items = filesState.trashItems,
            onRestore = onRestoreTrash,
            onEmptyTrash = onEmptyTrash,
            onDismiss = { showTrashDialog = false },
        )
    }
    if (showHistoryDialog) {
        FilesHistoryDialog(
            history = filesState.operationHistory,
            onClearHistory = onClearHistory,
            onDismiss = { showHistoryDialog = false },
        )
    }
    if (showQuotasDialog) {
        FilesTierQuotasDialog(
            quotas = filesState.tierQuotas,
            onDismiss = { showQuotasDialog = false },
        )
    }
    if (showSnapshotDialog || filesState.snapshotPreview != null) {
        FilesSnapshotBackupRestoreDialog(
            availableSnapshots = filesState.availableSnapshots,
            snapshotPreview = filesState.snapshotPreview,
            onCreateSnapshot = onCreateSnapshot,
            onPreviewSnapshot = onPreviewSnapshot,
            onDismissPreview = onDismissSnapshotPreview,
            onApplyRestore = onApplySnapshotRestore,
            onDismiss = {
                showSnapshotDialog = false
                onDismissSnapshotPreview()
            },
        )
    }
    if (showBatchRenameDialog) {
        FilesBatchInputDialog(
            title = "Batch Prefix Rename (${filesState.selectedPaths.size} items)",
            hint = "Filename prefix (e.g. v2_)",
            confirmLabel = "Rename",
            initialValue = "qaz_",
            onConfirm = onBatchRenameSelected,
            onDismiss = { showBatchRenameDialog = false },
        )
    }
    if (showBatchZipDialog) {
        FilesBatchInputDialog(
            title = "Create ZIP Archive (${filesState.selectedPaths.size} items)",
            hint = "Archive filename",
            confirmLabel = "Create ZIP",
            initialValue = "workspace_bundle.zip",
            onConfirm = onCreateArchiveFromSelected,
            onDismiss = { showBatchZipDialog = false },
        )
    }
    if (showEra2ToolsDialog) {
        val selectedFiles = filesState.selectedPaths.toList()
        val leftPath = selectedFiles.getOrNull(0)
        val rightPath = selectedFiles.getOrNull(1)
        val leftText = remember(leftPath, filesState.activeTier) {
            leftPath?.let { rel ->
                com.example.qaz.core.IsolationPolicyGuard.resolveSafePath(localContext, filesState.activeTier, rel)
                    .getOrNull()?.takeIf { it.isFile && it.length() <= 128_000 }?.readText()
            } ?: "# QAZ Baseline\nversion = 24.0\nmode = offline\n"
        }
        val rightText = remember(rightPath, filesState.activeTier) {
            rightPath?.let { rel ->
                com.example.qaz.core.IsolationPolicyGuard.resolveSafePath(localContext, filesState.activeTier, rel)
                    .getOrNull()?.takeIf { it.isFile && it.length() <= 128_000 }?.readText()
            } ?: "# QAZ Updated\nversion = 24.0\nmode = offline_hardened\n"
        }
        QazDualFilesDiffAndSearchDialog(
            initialLeftLabel = leftPath ?: "baseline.txt",
            initialLeftText = leftText,
            initialRightLabel = rightPath ?: "updated.txt",
            initialRightText = rightText,
            onOpenInVim = onOpenInVim,
            onDismiss = { showEra2ToolsDialog = false },
        )
    }

    if (showSafIntegrityDialog) {
        QazSafGrantAndWorkspaceIntegrityDialog(
            activeTier = filesState.activeTier,
            onRegrantSafFolder = onRegrantSafFolder,
            onDismiss = { showSafIntegrityDialog = false },
        )
    }

    val createReq = showCreateDialog
    if (createReq != null) {
        val (isSaf, isDir) = createReq
        AlertDialog(
            onDismissRequest = { showCreateDialog = null },
            title = { Text(if (isDir) "New Folder" else "New File") },
            text = {
                OutlinedTextField(
                    value = createInput,
                    onValueChange = { createInput = it },
                    placeholder = { Text(if (isDir) "workspace_dir" else "notes.txt") },
                    singleLine = true,
                    modifier = Modifier.testTag("files_create_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isSaf) onCreateSafItem(createInput, isDir)
                        else onCreateContainerItem(createInput, isDir)
                        showCreateDialog = null
                    },
                    modifier = Modifier.testTag("files_create_confirm_button"),
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = null }) { Text("Cancel") }
            },
        )
    }

    val targetToRename = renameTarget
    if (targetToRename != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename SAF Item") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    modifier = Modifier.testTag("saf_rename_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameSafItem(targetToRename, renameInput)
                        renameTarget = null
                    },
                    modifier = Modifier.testTag("saf_rename_confirm_btn"),
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ContainerVfsPane(
    filesState: FilesBrowserUiState,
    canExportToSaf: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortMode: DualFilesSort,
    onCycleSort: () -> Unit,
    onSelectTier: (IsolationTier) -> Unit,
    onOpenDir: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onRequestCreate: (Boolean) -> Unit,
    onDelete: (FileEntry) -> Unit,
    onInspect: (FileEntry) -> Unit,
    onOpenInVim: (FileEntry) -> Unit,
    onRunPython: (FileEntry) -> Unit,
    onExportToSaf: (FileEntry) -> Unit,
    onDuplicate: (FileEntry) -> Unit,
    onLoadModel: (FileEntry) -> Unit,
    onToggleShowHidden: () -> Unit,
    onSetFileTypeFilter: (FileTypeFilter) -> Unit,
    onSetConflictPolicy: (FileConflictPolicy) -> Unit,
    onToggleSelectFile: (String) -> Unit,
    onClearSelection: () -> Unit,
    onBatchCopyToTier: (IsolationTier) -> Unit,
    onBatchMoveToTier: (IsolationTier) -> Unit,
    onBatchTrashSelected: () -> Unit,
    onRequestBatchRename: () -> Unit,
    onRequestBatchZip: () -> Unit,
    onUndoBatch: () -> Unit,
    onExtractArchive: (FileEntry) -> Unit,
    onCancelTransfer: (String) -> Unit,
    onRetryTransfer: (String) -> Unit,
    onAddBookmark: () -> Unit,
    onOpenBookmark: (QazFileBookmark) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenQuotas: () -> Unit,
    onOpenSnapshots: () -> Unit,
    onOpenTerminalHere: () -> Unit,
    onCalculateFolderSize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IsolationTier.entries.forEach { tier ->
                    val selected = tier == filesState.activeTier
                    val accent = tierAccentColor(tier)
                    Surface(
                        color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) accent else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { onSelectTier(tier) }
                            .testTag("files_tier_${tier.level}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Text(
                                text = "L${tier.level} ${tier.codeName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onNavigateUp,
                    enabled = filesState.currentRelativePath.isNotEmpty(),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Parent Folder", tint = QazCyan)
                }
                Text(
                    text = filesState.statusNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onRequestCreate(false) },
                    modifier = Modifier.size(48.dp).testTag("files_vfs_new_file_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = "New Container File", tint = QazEmerald)
                }
                IconButton(
                    onClick = { onRequestCreate(true) },
                    modifier = Modifier.size(48.dp).testTag("files_vfs_new_dir_btn"),
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = "New Container Folder", tint = QazCyan)
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Container Files", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val boundary = remember(filesState.activeTier, filesState.currentRelativePath) {
                QazFileOperationsEngine.describeContainerBoundary(filesState.activeTier, filesState.currentRelativePath)
            }
            Surface(
                color = if (boundary.isWritable) QazCyan.copy(alpha = 0.10f) else QazAmber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (boundary.isWritable) QazCyan.copy(alpha = 0.45f) else QazAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("files_vfs_boundary_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = filesState.folderSizeSummary?.let { "${boundary.title} · $it" } ?: boundary.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (boundary.isWritable) QazCyan else QazAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = boundary.scopeBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (boundary.isWritable) QazEmerald else QazAmber,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val quickActions: List<Triple<String, String, () -> Unit>> = listOf(
                    Triple("Snapshots", "files_open_snapshots_btn", onOpenSnapshots),
                    Triple("Trash (${filesState.trashItems.size})", "files_open_trash_btn", onOpenTrash),
                    Triple("Terminal", "files_open_terminal_here_btn", onOpenTerminalHere),
                    Triple("Bookmark", "files_add_bookmark_btn", onAddBookmark),
                    Triple("History", "files_open_history_btn", onOpenHistory),
                    Triple("Quotas", "files_open_quotas_btn", onOpenQuotas),
                    Triple("Size", "files_folder_size_btn", onCalculateFolderSize),
                )
                quickActions.forEach { (label, tag, action) ->
                    Surface(
                        color = QazTerminalBg.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (tag == "files_open_snapshots_btn") QazEmerald.copy(alpha = 0.6f) else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable(onClick = action)
                            .testTag(tag),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tag == "files_open_snapshots_btn") QazEmerald else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Surface(
                    color = QazAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable {
                            val next = when (filesState.conflictPolicy) {
                                FileConflictPolicy.KEEP_BOTH -> FileConflictPolicy.OVERWRITE
                                FileConflictPolicy.OVERWRITE -> FileConflictPolicy.SKIP
                                FileConflictPolicy.SKIP -> FileConflictPolicy.KEEP_BOTH
                            }
                            onSetConflictPolicy(next)
                        }
                        .testTag("files_conflict_policy_chip"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(
                            text = "Conflict: ${filesState.conflictPolicy.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                        )
                    }
                }
                FileTypeFilter.entries.forEach { tf ->
                    val active = filesState.fileTypeFilter == tf
                    Surface(
                        color = if (active) QazCyan.copy(alpha = 0.22f) else QazTerminalBg.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) QazCyan else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { onSetFileTypeFilter(tf) }
                            .testTag("files_type_filter_${tf.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(
                                text = tf.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Surface(
                    color = if (filesState.showHiddenFiles) QazAmber.copy(alpha = 0.22f) else QazTerminalBg.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (filesState.showHiddenFiles) QazAmber else QazBorder),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable(onClick = onToggleShowHidden)
                        .testTag("files_hidden_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(
                            text = if (filesState.showHiddenFiles) "Hidden: ON" else "Hidden: OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (filesState.showHiddenFiles) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (filesState.bookmarks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("files_bookmarks_strip"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filesState.bookmarks.forEach { bm ->
                        Surface(
                            color = QazTerminalBg.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { onOpenBookmark(bm) }
                                .testTag("files_bookmark_${bm.id}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text(
                                    text = "★ ${bm.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazAmber,
                                )
                            }
                        }
                    }
                }
            }

            if (filesState.selectedPaths.isNotEmpty() || filesState.lastBatchUndo != null) {
                Surface(
                    color = QazEmerald.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("files_batch_action_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (filesState.selectedPaths.isNotEmpty()) {
                            Text(
                                "${filesState.selectedPaths.size} selected",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = QazEmerald,
                            )
                            TextButton(onClick = { onBatchCopyToTier(IsolationTier.TIER_4_PYTHON_STORAGE) }) {
                                Text("Copy->L4", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = { onBatchMoveToTier(IsolationTier.TIER_4_PYTHON_STORAGE) }) {
                                Text("Move->L4", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = onRequestBatchRename) {
                                Text("Rename", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = onRequestBatchZip) {
                                Text("Zip", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = onBatchTrashSelected) {
                                Text("Trash", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                            }
                            TextButton(onClick = onClearSelection) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (filesState.lastBatchUndo != null) {
                            OutlinedButton(
                                onClick = onUndoBatch,
                                modifier = Modifier.testTag("files_batch_undo_btn"),
                            ) {
                                Text("Undo ${filesState.lastBatchUndo.description}", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                            }
                        }
                    }
                }
            }

            if (filesState.transferQueue.isNotEmpty()) {
                val latestTx = filesState.transferQueue.first()
                Surface(
                    color = QazTerminalBg.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier.fillMaxWidth().testTag("files_transfer_queue_bar"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "[${latestTx.status.label}] ${latestTx.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = when (latestTx.status) {
                                TransferStatus.DONE -> QazEmerald
                                TransferStatus.FAILED, TransferStatus.CANCELLED -> QazCoral
                                else -> QazCyan
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (latestTx.status == TransferStatus.RUNNING || latestTx.status == TransferStatus.QUEUED) {
                            TextButton(onClick = { onCancelTransfer(latestTx.id) }) {
                                Text("Cancel", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                            }
                        } else if (latestTx.status == TransferStatus.FAILED || latestTx.status == TransferStatus.CANCELLED) {
                            TextButton(onClick = { onRetryTransfer(latestTx.id) }) {
                                Text("Retry", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Filter container files...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("files_vfs_search_input"),
                )
                OutlinedButton(
                    onClick = onCycleSort,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("files_sort_chip"),
                ) {
                    Icon(Icons.Default.SortByAlpha, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(sortMode.label, style = MaterialTheme.typography.labelSmall)
                }
            }

            val visibleContainerEntries = remember(
                filesState.containerEntries,
                searchQuery,
                sortMode,
                filesState.fileTypeFilter,
                filesState.showHiddenFiles,
            ) {
                filterAndSortEntries(
                    entries = filesState.containerEntries,
                    query = searchQuery,
                    sort = sortMode,
                    typeFilter = filesState.fileTypeFilter,
                    showHidden = filesState.showHiddenFiles,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(visibleContainerEntries, key = { it.pathOrUri }) { entry ->
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.58f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = entry.isDirectory) { onOpenDir(entry.pathOrUri) },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = entry.pathOrUri in filesState.selectedPaths,
                                    onCheckedChange = { onToggleSelectFile(entry.pathOrUri) },
                                    modifier = Modifier.size(32.dp).testTag("files_select_${entry.name}"),
                                )
                                Icon(
                                    imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                    contentDescription = entry.name,
                                    tint = if (entry.isDirectory) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${entry.name} · ${if (entry.isDirectory) "Dir" else QazFileOperationsEngine.formatBytes(entry.sizeBytes ?: 0L)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!entry.isDirectory) {
                                    if (entry.name.endsWith(".zip", ignoreCase = true) && !filesState.activeTier.isReadMostly) {
                                        IconButton(
                                            onClick = { onExtractArchive(entry) },
                                            modifier = Modifier.size(40.dp).testTag("files_extract_${entry.name}"),
                                        ) {
                                            Icon(Icons.Default.Unarchive, contentDescription = "Extract ZIP safely", tint = QazAmber)
                                        }
                                    }
                                    if (OfflineModelInspector.isOfflineModelFileName(entry.name)) {
                                        IconButton(
                                            onClick = { onLoadModel(entry) },
                                            modifier = Modifier.size(48.dp).testTag("files_load_llm_${entry.name}"),
                                        ) {
                                            Icon(Icons.Default.Memory, contentDescription = "Load in QAZ AI Bridge", tint = QazEmerald)
                                        }
                                    }
                                    if (entry.name.endsWith(".py")) {
                                        IconButton(onClick = { onRunPython(entry) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.Code, contentDescription = "Run Python Script", tint = QazEmerald)
                                        }
                                    }
                                    IconButton(onClick = { onOpenInVim(entry) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit in Vim", tint = QazCyan)
                                    }
                                    if (canExportToSaf) {
                                        IconButton(
                                            onClick = { onExportToSaf(entry) },
                                            modifier = Modifier.size(48.dp).testTag("files_export_saf_${entry.name}"),
                                        ) {
                                            Icon(Icons.Default.UploadFile, contentDescription = "Export to Active SAF Folder", tint = QazAmber)
                                        }
                                    }
                                    IconButton(onClick = { onInspect(entry) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Info, contentDescription = "Preview / Inspect File", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (!filesState.activeTier.isReadMostly) {
                                    if (!entry.isDirectory) {
                                        IconButton(
                                            onClick = { onDuplicate(entry) },
                                            modifier = Modifier.size(48.dp).testTag("files_duplicate_${entry.name}"),
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", tint = QazEmerald)
                                        }
                                    }
                                    IconButton(onClick = { onDelete(entry) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Move to Trash", tint = QazCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidSafPane(
    filesState: FilesBrowserUiState,
    volumeMounts: List<VolumeMountEntity>,
    mountTier: IsolationTier,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortMode: DualFilesSort,
    onChangeMountTier: (IsolationTier) -> Unit,
    onPickSafFolder: () -> Unit,
    onSelectMount: (String) -> Unit,
    onRefreshSaf: () -> Unit,
    onNavigateSafDir: (FileEntry) -> Unit,
    onNavigateSafUp: () -> Unit,
    onRequestCreate: (Boolean) -> Unit,
    onRequestRename: (FileEntry) -> Unit,
    onDeleteSafItem: (FileEntry) -> Unit,
    onOpenSafInVim: (FileEntry) -> Unit,
    onImportSafToTier4: (FileEntry) -> Unit,
    onUnmountVolume: (String) -> Unit,
    onRegrantSafFolder: () -> Unit,
    onLoadModel: (FileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val activeMount = volumeMounts.firstOrNull { it.mountId == filesState.selectedMountId }
            val safSubPath = filesState.safBreadcrumbs.joinToString("/") { it.first }
            val safBoundary = remember(activeMount, filesState.safHasValidGrant, safSubPath) {
                QazFileOperationsEngine.describeSafBoundary(activeMount, filesState.safHasValidGrant, safSubPath)
            }
            Surface(
                color = if (safBoundary.isWritable) QazEmerald.copy(alpha = 0.12f) else QazAmber.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (safBoundary.isWritable) QazEmerald.copy(alpha = 0.55f) else QazAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("files_saf_boundary_banner"),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = safBoundary.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (safBoundary.isWritable) QazEmerald else QazAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = safBoundary.scopeBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (safBoundary.isWritable) QazEmerald else QazAmber,
                        )
                    }
                    Text(
                        text = filesState.safMountHealth?.let { "${it.status.label}: ${it.recoveryHint}" } ?: safBoundary.policyNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onPickSafFolder,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("saf_mount_folder_button"),
                ) {
                    Icon(Icons.Default.Storage, contentDescription = "Mount Folder")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mount Android Folder")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(IsolationTier.TIER_2_TERMINAL_SHELL, IsolationTier.TIER_3_DEV_WORKFLOW, IsolationTier.TIER_4_PYTHON_STORAGE).forEach { t ->
                        val active = t == mountTier
                        OutlinedButton(
                            onClick = { onChangeMountTier(t) },
                            border = BorderStroke(1.dp, if (active) QazEmerald else QazBorder),
                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                        ) {
                            Text("L${t.level}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (volumeMounts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    volumeMounts.forEach { mount ->
                        val selected = mount.mountId == filesState.selectedMountId
                        Surface(
                            color = if (selected) QazEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { onSelectMount(mount.mountId) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${mount.label} (L${mount.targetTier})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Unmount ${mount.label}",
                                    tint = QazCoral,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onUnmountVolume(mount.mountId) },
                                )
                            }
                        }
                    }
                }
            }

            val err = filesState.safError
            if (err != null) {
                Surface(
                    color = QazCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saf_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(err.kind.title, style = MaterialTheme.typography.labelMedium, color = QazCoral, fontWeight = FontWeight.Bold)
                            Text(err.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (err.recoverableRegrant) {
                            OutlinedButton(onClick = onRegrantSafFolder) {
                                Text("Re-authorize", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                            }
                        }
                    }
                }
            }

            if (filesState.selectedMountId != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .testTag("saf_breadcrumb_bar"),
                    ) {
                        IconButton(
                            onClick = onNavigateSafUp,
                            enabled = filesState.safBreadcrumbs.size > 1,
                            modifier = Modifier.size(48.dp).testTag("saf_up_btn"),
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "SAF Parent Directory", tint = QazEmerald)
                        }
                        val pathLabel = filesState.safBreadcrumbs.joinToString(" / ") { it.second }.ifEmpty {
                            if (filesState.safHasValidGrant) "SAF Root (Active)" else "SAF Root"
                        }
                        Text(
                            text = pathLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (filesState.safHasValidGrant) QazEmerald else QazAmber,
                            maxLines = 1,
                        )
                    }
                    Row {
                        IconButton(onClick = { onRequestCreate(false) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = "New SAF File", tint = QazEmerald)
                        }
                        IconButton(onClick = { onRequestCreate(true) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = "New SAF Folder", tint = QazCyan)
                        }
                        IconButton(onClick = onRefreshSaf, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh SAF", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (filesState.selectedMountId != null) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Filter SAF entries...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("files_saf_search_input"),
                )
            }

            val visibleSafEntries = remember(filesState.safEntries, searchQuery, sortMode) {
                filterAndSortEntries(filesState.safEntries, searchQuery, sortMode)
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (volumeMounts.isEmpty()) {
                    item {
                        Text(
                            text = "No external Android folders mounted yet. Tap \"Mount Android Folder\" to bind a persistent SAF volume across sessions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                items(visibleSafEntries, key = { it.pathOrUri }) { entry ->
                    Surface(
                        color = QazTerminalBg.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = entry.isDirectory) { onNavigateSafDir(entry) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                contentDescription = entry.name,
                                tint = if (entry.isDirectory) QazEmerald else MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (entry.isDirectory) "SAF Folder · tap to open" else "${entry.sizeBytes ?: 0} B",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!entry.isDirectory) {
                                if (OfflineModelInspector.isOfflineModelFileName(entry.name)) {
                                    IconButton(
                                        onClick = { onLoadModel(entry) },
                                        modifier = Modifier.size(48.dp).testTag("files_saf_load_llm_${entry.name}"),
                                    ) {
                                        Icon(Icons.Default.Memory, contentDescription = "Load in QAZ AI Bridge", tint = QazEmerald)
                                    }
                                }
                                IconButton(onClick = { onOpenSafInVim(entry) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Open SAF file in Vim", tint = QazCyan)
                                }
                                IconButton(onClick = { onImportSafToTier4(entry) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.Download, contentDescription = "Copy to Tier 4", tint = QazEmerald)
                                }
                            }
                            IconButton(
                                onClick = { onRequestRename(entry) },
                                modifier = Modifier.size(48.dp).testTag("saf_rename_btn_${entry.name}"),
                            ) {
                                Icon(Icons.Default.DriveFileRenameOutline, contentDescription = "Rename SAF item", tint = QazAmber)
                            }
                            IconButton(onClick = { onDeleteSafItem(entry) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete SAF item", tint = QazCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaneSwitchTab(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else QazSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else QazBorder),
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
