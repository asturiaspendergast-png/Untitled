package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.engines.QazDiffRowKind
import com.example.qaz.engines.QazDualFilesDiffAndSearchEngine
import com.example.qaz.engines.QazSafWatchdogReport
import com.example.qaz.engines.QazWorkspaceProfileSnapshot
import com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine
import com.example.qaz.engines.VimLintMarker
import com.example.qaz.engines.VimLintSeverity
import com.example.qaz.engines.VimSymbolOutlineItem
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet

/**
 * Qphase 11: Deterministic Workspace Profile Snapshots Card (Save, Diff & 1-Tap Restore).
 */
@Composable
fun QazWorkspaceProfileSnapshotsCard(
    desktopLayoutPreset: String,
    iconPackId: String,
    sceneProfileId: String,
    terminalThemeName: String,
    glassContrastMode: String,
    onApplyRestoredSnapshot: (QazWorkspaceProfileSnapshot) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var snapshotName by remember { mutableStateOf("Cyberdeck Baseline") }
    var snapshots by remember { mutableStateOf(QazWorkspaceProfileSnapshotEngine.listSnapshots(context)) }
    var selectedCompareId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val currentPreview = remember(
        desktopLayoutPreset,
        iconPackId,
        sceneProfileId,
        terminalThemeName,
        glassContrastMode,
        snapshots.size,
    ) {
        QazWorkspaceProfileSnapshotEngine.buildCurrentSnapshot(
            context = context,
            name = "Current Live State",
            desktopLayoutPreset = desktopLayoutPreset,
            iconPackId = iconPackId,
            sceneProfileId = sceneProfileId,
            terminalThemeName = terminalThemeName,
            glassContrastMode = glassContrastMode,
        )
    }

    val compareTarget = snapshots.firstOrNull { it.id == selectedCompareId } ?: snapshots.firstOrNull()
    val diffEntries = remember(compareTarget, currentPreview) {
        if (compareTarget != null) {
            QazWorkspaceProfileSnapshotEngine.diffSnapshots(currentPreview, compareTarget)
        } else {
            emptyList()
        }
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_snapshot_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Workspace Profile Snapshots (Qphase 11)",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Save, diff & 1-tap restore desktop layout, icon pack, Mascot Style, Bubble Ship & terminal theme.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = QazCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "${snapshots.size} saved",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = snapshotName,
                    onValueChange = { snapshotName = it },
                    label = { Text("Snapshot name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qaz_snapshot_name_input"),
                )
                Button(
                    onClick = {
                        val snap = QazWorkspaceProfileSnapshotEngine.buildCurrentSnapshot(
                            context = context,
                            name = snapshotName.ifBlank { "Preset ${snapshots.size + 1}" },
                            desktopLayoutPreset = desktopLayoutPreset,
                            iconPackId = iconPackId,
                            sceneProfileId = sceneProfileId,
                            terminalThemeName = terminalThemeName,
                            glassContrastMode = glassContrastMode,
                        )
                        QazWorkspaceProfileSnapshotEngine.saveSnapshot(context, snap)
                            .onSuccess { saved ->
                                snapshots = QazWorkspaceProfileSnapshotEngine.listSnapshots(context)
                                selectedCompareId = saved.id
                                statusMessage = "Saved '${saved.name}' (${saved.fingerprintSha256.take(8)})"
                            }
                            .onFailure { err ->
                                statusMessage = "Save failed: ${err.message}"
                            }
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_snapshot_save_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = "Save workspace profile snapshot",
                        modifier = Modifier.size(18.dp),
                    )
                    Text(" Save", modifier = Modifier.padding(start = 4.dp))
                }
            }

            if (snapshots.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    snapshots.forEach { snap ->
                        val isSelected = snap.id == compareTarget?.id
                        Surface(
                            color = if (isSelected) QazViolet.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSelected) QazViolet else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { selectedCompareId = snap.id }
                                .testTag("qaz_snapshot_chip_${snap.name.hashCode()}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = snap.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${snap.mascotStyleName} · ${snap.bubbleShipName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (compareTarget != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_snapshot_diff_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Diff vs Live State -> '${compareTarget.name}' (${diffEntries.size} delta)",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazEmerald,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (diffEntries.isEmpty()) {
                            Text(
                                text = "Live workspace matches '${compareTarget.name}' (SHA ${compareTarget.fingerprintSha256.take(8)}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            diffEntries.take(6).forEach { entry ->
                                Text(
                                    text = "Δ ${entry.field}: ${entry.beforeValue} -> ${entry.afterValue}",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = QazAmber,
                                    ),
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    QazWorkspaceProfileSnapshotEngine.restoreSnapshot(context, compareTarget.id)
                                        .onSuccess { restored ->
                                            onApplyRestoredSnapshot(restored)
                                            statusMessage = "Restored '${restored.name}' (Mood preserved)."
                                        }
                                        .onFailure { statusMessage = "Restore error: ${it.message}" }
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("qaz_snapshot_restore_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Restore,
                                    contentDescription = "Restore selected snapshot",
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(" Restore", modifier = Modifier.padding(start = 4.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    QazWorkspaceProfileSnapshotEngine.deleteSnapshot(context, compareTarget.id)
                                    snapshots = QazWorkspaceProfileSnapshotEngine.listSnapshots(context)
                                    selectedCompareId = snapshots.firstOrNull()?.id
                                    statusMessage = "Deleted '${compareTarget.name}'."
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("qaz_snapshot_delete_btn"),
                            ) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = QazEmerald,
                    modifier = Modifier.testTag("qaz_snapshot_status"),
                )
            }
        }
    }
}

/**
 * Qphase 14: SAF Grant Health Watchdog Recovery Banner inside DualFiles.
 */
@Composable
fun QazSafHealthWatchdogBanner(
    report: QazSafWatchdogReport,
    onRegrantSafFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!report.hasIssues) return
    Surface(
        color = QazAmber.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazAmber),
        modifier = modifier
            .fillMaxWidth()
            .testTag("saf_watchdog_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Stale SAF grant warning",
                tint = QazAmber,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SAF Grant Watchdog: ${report.staleCount} stale · ${report.degradedCount} degraded",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazAmber,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = onRegrantSafFolder,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("saf_watchdog_regrant_btn"),
            ) {
                Text("Re-Grant")
            }
        }
    }
}

/**
 * Qphase 12 & Qphase 13: DualFiles Visual Side-by-Side/Unified Diff & Tier-Scoped Full-Text Search Modal.
 */
@Composable
fun QazDualFilesDiffAndSearchDialog(
    initialLeftLabel: String,
    initialLeftText: String,
    initialRightLabel: String,
    initialRightText: String,
    onOpenInVim: (IsolationTier, String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dualfiles_era2_tools_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
                    contentDescription = "DualFiles Search and Diff Tools",
                    tint = QazCyan,
                )
                Text(
                    text = "Tier Search & Visual Diff (Q12–13)",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
        text = {
            QazDualFilesDiffAndSearchBody(
                initialLeftLabel = initialLeftLabel,
                initialLeftText = initialLeftText,
                initialRightLabel = initialRightLabel,
                initialRightText = initialRightText,
                onOpenInVim = { tier, rel ->
                    onOpenInVim(tier, rel)
                    onDismiss()
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) { Text("Close") }
        },
    )
}

@Composable
fun QazDualFilesDiffAndSearchBody(
    initialLeftLabel: String,
    initialLeftText: String,
    initialRightLabel: String,
    initialRightText: String,
    onOpenInVim: (IsolationTier, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Tier Search, 1 = Visual Diff

    // Qphase 13 Search state
    var query by remember { mutableStateOf("QAZ") }
    var selectedTierFilter by remember { mutableStateOf<IsolationTier?>(null) }
    val tiersToScan = remember(selectedTierFilter) {
        if (selectedTierFilter != null) listOf(selectedTierFilter!!)
        else listOf(
            IsolationTier.TIER_2_TERMINAL_SHELL,
            IsolationTier.TIER_3_DEV_WORKFLOW,
            IsolationTier.TIER_4_PYTHON_STORAGE,
        )
    }
    var searchResult by remember(query, tiersToScan) {
        mutableStateOf(QazDualFilesDiffAndSearchEngine.indexAndSearchTiers(context, query, tiersToScan))
    }

    // Qphase 12 Diff state
    var leftText by remember { mutableStateOf(initialLeftText) }
    var rightText by remember { mutableStateOf(initialRightText) }
    var sideBySideMode by remember { mutableStateOf(true) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    val diffResult = remember(leftText, rightText) {
        QazDualFilesDiffAndSearchEngine.computeFileDiff(
            leftLabel = initialLeftLabel,
            leftText = leftText,
            rightLabel = initialRightLabel,
            rightText = rightText,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { activeTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("era2_tab_search"),
                    ) { Text("Tier Search") }
                    OutlinedButton(
                        onClick = { activeTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("era2_tab_diff"),
                    ) { Text("Visual Diff") }
                }

                if (activeTab == 0) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            searchResult = QazDualFilesDiffAndSearchEngine.indexAndSearchTiers(context, it, tiersToScan)
                        },
                        label = { Text("Search across L2 / L3 / L4 code & notes") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dualfiles_tier_search_input"),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val chips = listOf<Pair<String, IsolationTier?>>(
                            "ALL" to null,
                            "L2" to IsolationTier.TIER_2_TERMINAL_SHELL,
                            "L3" to IsolationTier.TIER_3_DEV_WORKFLOW,
                            "L4" to IsolationTier.TIER_4_PYTHON_STORAGE,
                        )
                        chips.forEach { (label, tier) ->
                            val selected = selectedTierFilter == tier
                            Surface(
                                color = if (selected) QazCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .clickable {
                                        selectedTierFilter = tier
                                        val nextTiers = if (tier != null) listOf(tier) else listOf(
                                            IsolationTier.TIER_2_TERMINAL_SHELL,
                                            IsolationTier.TIER_3_DEV_WORKFLOW,
                                            IsolationTier.TIER_4_PYTHON_STORAGE,
                                        )
                                        searchResult = QazDualFilesDiffAndSearchEngine.indexAndSearchTiers(context, query, nextTiers)
                                    },
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    val (stats, matches) = searchResult
                    Text(
                        text = "Indexed ${stats.indexedFileCount} files (${stats.uniqueTokenCount} tokens) · ${matches.size} match(es)",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazEmerald,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .testTag("dualfiles_search_results_list"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(matches.take(25)) { m ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, QazBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenInVim(m.tier, m.relativePath)
                                    },
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "[L${m.tier.level}] ${m.relativePath}:${m.oneBasedLine}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazCyan,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = m.snippet,
                                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "+${diffResult.addedCount}  -${diffResult.removedCount}  ~${diffResult.modifiedCount}",
                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = QazEmerald,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { sideBySideMode = !sideBySideMode },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("dualfiles_diff_mode_toggle"),
                            ) {
                                Text(if (sideBySideMode) "Unified" else "Side-by-Side", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = {
                                    val exported = QazDualFilesDiffAndSearchEngine.exportDiffPatch(context, diffResult)
                                    exportStatus = "Exported L3/patches/${exported.name}"
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("dualfiles_diff_export_btn"),
                            ) {
                                Text("Export .diff", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = leftText,
                            onValueChange = { leftText = it },
                            label = { Text("A: ${initialLeftLabel.take(16)}") },
                            maxLines = 3,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = rightText,
                            onValueChange = { rightText = it },
                            label = { Text("B: ${initialRightLabel.take(16)}") },
                            maxLines = 3,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Surface(
                        color = Color(0xFF0A0F1A),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .testTag("dualfiles_diff_result_view"),
                    ) {
                        if (sideBySideMode) {
                            LazyColumn(
                                modifier = Modifier.padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                items(diffResult.sideBySideRows.take(120)) { row ->
                                    val rowColor = when (row.kind) {
                                        QazDiffRowKind.ADDED -> QazEmerald.copy(alpha = 0.16f)
                                        QazDiffRowKind.REMOVED -> QazCoral.copy(alpha = 0.16f)
                                        QazDiffRowKind.MODIFIED -> QazAmber.copy(alpha = 0.16f)
                                        QazDiffRowKind.UNCHANGED -> Color.Transparent
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowColor, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "${row.leftLineNum ?: " "}│ ${row.leftText}",
                                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                            color = if (row.kind == QazDiffRowKind.REMOVED) QazCoral else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${row.rightLineNum ?: " "}│ ${row.rightText}",
                                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                            color = if (row.kind == QazDiffRowKind.ADDED) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(modifier = Modifier.padding(8.dp)) {
                                items(diffResult.unifiedDiff.lines().take(140)) { uLine ->
                                    val color = when {
                                        uLine.startsWith("+") && !uLine.startsWith("+++") -> QazEmerald
                                        uLine.startsWith("-") && !uLine.startsWith("---") -> QazCoral
                                        uLine.startsWith("@@") -> QazCyan
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Text(
                                        text = uLine,
                                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                        color = color,
                                    )
                                }
                            }
                        }
                    }

                    if (!exportStatus.isNullOrBlank()) {
                        Text(
                            text = exportStatus.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = QazEmerald,
                            modifier = Modifier.testTag("dualfiles_diff_export_status"),
                        )
                    }
                }
    }
}

/**
 * Qphase 15: Collapsible Vim Symbol Outline & Python/Code Lint Gutter Panel.
 */
@Composable
fun QazVimOutlineAndLintPanel(
    outline: List<VimSymbolOutlineItem>,
    markers: List<VimLintMarker>,
    onJumpToLine: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val errCount = markers.count { it.severity == VimLintSeverity.ERROR }
    val warnCount = markers.count { it.severity == VimLintSeverity.WARNING }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (errCount > 0) QazCoral.copy(alpha = 0.65f) else QazViolet.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("vim_outline_lint_panel"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Outline (${outline.size}) & Lint Gutter ($errCount ERR · $warnCount WARN)",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (outline.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    outline.take(24).forEach { sym ->
                        Surface(
                            color = QazViolet.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 40.dp)
                                .clickable { onJumpToLine(sym.oneBasedLine) }
                                .testTag("vim_outline_item_${sym.name}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${sym.kind.badge} ${sym.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = ":${sym.oneBasedLine}",
                                    style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                    color = QazCyan,
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "No structured functions, classes, or headings in this buffer.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (markers.isEmpty()) {
                Text(
                    text = "[PASS] Lint gutter clean — zero syntax or sandbox safety warnings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = QazEmerald,
                    modifier = Modifier.testTag("vim_lint_clean_label"),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    markers.take(6).forEach { m ->
                        val tint = when (m.severity) {
                            VimLintSeverity.ERROR -> QazCoral
                            VimLintSeverity.WARNING -> QazAmber
                            VimLintSeverity.INFO -> QazCyan
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tint.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                .clickable { onJumpToLine(m.oneBasedLine) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("vim_lint_item_${m.oneBasedLine}_${m.ruleId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(tint, CircleShape),
                            )
                            Text(
                                text = "L${m.oneBasedLine} [${m.ruleId}] ${m.message}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact colored gutter dot rendered beside a line number in VimEditorScreen when that line has a lint marker.
 */
@Composable
fun QazVimGutterLintDot(
    severity: VimLintSeverity?,
    modifier: Modifier = Modifier,
) {
    val color = when (severity) {
        VimLintSeverity.ERROR -> QazCoral
        VimLintSeverity.WARNING -> QazAmber
        VimLintSeverity.INFO -> QazCyan
        null -> Color.Transparent
    }
    Box(
        modifier = modifier
            .size(7.dp)
            .background(color, CircleShape),
    )
}
