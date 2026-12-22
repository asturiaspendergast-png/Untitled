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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazWorkspaceSnapshotAndMirrorEngine
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.engines.ProjectTaskPreset
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.terminal.CommandSafetyAssessment
import com.example.qaz.terminal.QazCmdOrigin
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.terminal.TerminalSecretsRedactor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

@Composable
fun TerminalSecretsExportPreviewDialog(
    rawTranscript: String,
    onConfirmExport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val redaction = remember(rawTranscript) { TerminalSecretsRedactor.redact(rawTranscript) }
    var useRedacted by remember { mutableStateOf(true) }
    val preview = if (useRedacted) redaction.redactedText else rawTranscript

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        title = { Text("Secrets-Safe Transcript Export", color = QazEmerald) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("terminal_export_preview_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (redaction.redactionCount > 0) {
                            "Redacted ${redaction.redactionCount} item(s): ${redaction.categoriesMatched.joinToString()}"
                        } else {
                            "No tokens, keys, or host package paths detected."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (redaction.redactionCount > 0) QazAmber else QazEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = useRedacted,
                        onCheckedChange = { useRedacted = it },
                        modifier = Modifier.testTag("terminal_export_redact_switch"),
                    )
                }
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = preview.takeLast(1400).ifBlank { "(empty transcript)" },
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                        modifier = Modifier
                            .padding(8.dp)
                            .testTag("terminal_export_preview_text"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmExport(preview); onDismiss() },
                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("terminal_export_confirm_btn"),
            ) { Text(if (useRedacted) "Export Redacted" else "Export Raw") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) { Text("Cancel") }
        },
    )
}

@Composable
fun TerminalMultilinePasteDialog(
    pastedText: String,
    onPasteLines: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val lines = remember(pastedText) { pastedText.replace("\r\n", "\n").lines() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        title = { Text("Multi-Line Paste Guard (${lines.size} lines)", color = QazAmber) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("terminal_multiline_paste_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Confirm multi-line shell input before dispatching to the terminal:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = pastedText.take(1000),
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val joined = lines.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("; ")
                    onPasteLines(joined)
                    onDismiss()
                },
                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("terminal_multiline_paste_confirm"),
            ) { Text("Paste Safely") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) { Text("Cancel") }
        },
    )
}

@Composable
fun TerminalSafetyConfirmDialog(
    assessment: CommandSafetyAssessment,
    onConfirmRun: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        title = { Text("Confirm ${assessment.riskBadge}", color = QazCoral) },
        text = {
            Column(
                modifier = Modifier.testTag("terminal_safety_confirm_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = assessment.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazCoral.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = assessment.targetPreview,
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = QazCoral),
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRun(); onDismiss() },
                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("terminal_safety_confirm_run"),
            ) { Text("Run Anyway") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("terminal_safety_cancel"),
            ) { Text("Abort") }
        },
    )
}

@Composable
fun TerminalKeymapAndDeckDialog(
    currentKeysCsv: String,
    scrollbackCapLines: Int,
    onSaveKeysCsv: (String) -> Unit,
    onCycleScrollbackCap: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var draftKeys by remember(currentKeysCsv) { mutableStateOf(currentKeysCsv) }
    val presets = listOf(500, 2000, 5000, 10000)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        title = { Text("Keymap, Custom Deck & Scrollback", color = QazCyan) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("terminal_keymap_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Hardware Shortcuts (Active)", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                Text(
                    text = "Ctrl+T New Tab · Ctrl+W Close Tab · Ctrl+F Find · Ctrl+R History Search · Ctrl+B Broadcast · Up/Down History",
                    style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Scrollback Cap ($scrollbackCapLines lines)", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { cap ->
                        OutlinedButton(
                            onClick = { onCycleScrollbackCap(cap) },
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("terminal_scrollback_cap_$cap"),
                        ) {
                            Text(if (cap == scrollbackCapLines) "${cap}*" else "$cap", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text("Custom Programmer Key Deck (comma-separated):", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                OutlinedTextField(
                    value = draftKeys,
                    onValueChange = { draftKeys = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth().testTag("terminal_custom_deck_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveKeysCsv(draftKeys); onDismiss() },
                modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("terminal_keymap_save_btn"),
            ) { Text("Save Deck") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) { Text("Close") }
        },
    )
}

@Composable
fun TerminalOfflineDocsAndLessonsDialog(
    onRunExampleCommand: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Docs, 1 = Lessons
    var filter by remember { mutableStateOf("") }
    var originFilter by remember { mutableStateOf<QazCmdOrigin?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        title = { Text("QAZ Offline Reference & Lessons", color = QazCyan) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .testTag("terminal_docs_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { tab = 0 },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("docs_tab_reference"),
                    ) { Text(if (tab == 0) "Commands*" else "Commands") }
                    OutlinedButton(
                        onClick = { tab = 1 },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("docs_tab_lessons"),
                    ) { Text(if (tab == 1) "Lessons (5)*" else "Lessons (5)") }
                }

                if (tab == 0) {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("Filter commands or examples...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("docs_search_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(onClick = { originFilter = null }, modifier = Modifier.sizeIn(minHeight = 40.dp)) {
                            Text("All")
                        }
                        QazCmdOrigin.entries.forEach { origin ->
                            OutlinedButton(onClick = { originFilter = origin }, modifier = Modifier.sizeIn(minHeight = 40.dp)) {
                                Text(origin.label)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QazCommandRegistry.specs
                            .filter { (originFilter == null || it.origin == originFilter) }
                            .filter { filter.isBlank() || it.name.contains(filter, true) || it.summary.contains(filter, true) }
                            .take(25)
                            .forEach { spec ->
                                Surface(
                                    color = QazTerminalBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, QazBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${spec.name} · [${spec.origin.label}]", style = MaterialTheme.typography.labelMedium, color = QazEmerald, fontWeight = FontWeight.Bold)
                                            Text(spec.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        OutlinedButton(
                                            onClick = { onRunExampleCommand(spec.example); onDismiss() },
                                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                                        ) { Text("Run") }
                                    }
                                }
                            }
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QazLanguageAndWorkbenchEngine.LESSONS.forEach { lesson ->
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, QazBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${lesson.title} (${lesson.level})", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                                    Text(lesson.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "$ ${lesson.exampleCommand}",
                                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazAmber),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Button(
                                            onClick = { onRunExampleCommand(lesson.exampleCommand); onDismiss() },
                                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("lesson_try_${lesson.id}"),
                                        ) { Text("Try It") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text("Close") }
        },
    )
}

@Composable
fun WorkbenchDiagnosticsAndMirrorDialog(
    ptyCount: Int,
    bridgeStatus: BridgeStatus,
    x11Running: Boolean,
    allApps: List<DesktopAppEntity>,
    onRunTaskPreset: (ProjectTaskPreset) -> Unit,
    onExportPatchNotice: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var section by remember { mutableIntStateOf(0) } // 0=Probe & Matrix, 1=Tasks, 2=Source Mirror & Patch
    val probeRows = remember(ptyCount, x11Running, allApps.size) {
        QazLanguageAndWorkbenchEngine.probeWorkbenchCapabilities(context, ptyCount, bridgeStatus, x11Running, allApps)
    }
    val allMirrors = remember { QazWorkspaceSnapshotAndMirrorEngine.allMirrorFiles() }
    var mirrorSearch by remember { mutableStateOf("") }
    val matchedMirrors = remember(mirrorSearch) {
        QazWorkspaceSnapshotAndMirrorEngine.searchMirrorTree(context, mirrorSearch)
    }
    var selectedMirrorPath by remember { mutableStateOf(allMirrors.first().path) }
    val selectedMirror = allMirrors.firstOrNull { it.path == selectedMirrorPath } ?: allMirrors.first()
    var editableCopy by remember(selectedMirrorPath) {
        mutableStateOf(QazLanguageAndWorkbenchEngine.readMirrorWorkingCopy(context, selectedMirror))
    }
    var mirrorViewMode by remember { mutableIntStateOf(0) } // 0=Edit, 1=Diff, 2=Syntax Preview, 3=Integrity
    var patchAuthorNote by remember { mutableStateOf("Operator working copy patch") }
    var patchTargetVersion by remember { mutableStateOf(BuildConfig.VERSION_NAME) }

    AlertDialog(
        onDismissRequest = onDismiss,
        // Fixed window width avoids wrap-content dialog remeasure loops when search results change.
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        containerColor = QazSurface,
        title = { Text("QAZ Workbench · Probe, Tasks & Source Mirror", color = QazCyan) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .testTag("workbench_diagnostics_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(onClick = { section = 0 }, modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("wb_tab_probe")) {
                        Text(if (section == 0) "Probe*" else "Probe", maxLines = 1)
                    }
                    OutlinedButton(onClick = { section = 1 }, modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("wb_tab_tasks")) {
                        Text(if (section == 1) "Tasks*" else "Tasks", maxLines = 1)
                    }
                    OutlinedButton(onClick = { section = 2 }, modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("wb_tab_mirror")) {
                        Text(if (section == 2) "Mirror*" else "Mirror", maxLines = 1)
                    }
                }

                when (section) {
                    0 -> Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        probeRows.forEach { row ->
                            Surface(color = QazTerminalBg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("${row.component}: ${row.status}", style = MaterialTheme.typography.labelMedium, color = if (row.availableOnDevice) QazEmerald else QazAmber, fontWeight = FontWeight.Bold)
                                    Text(row.boundaryNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.heightIn(min = 4.dp))
                        Text("On-Device vs Host Environment", style = MaterialTheme.typography.labelMedium, color = QazCyan)
                        QazLanguageAndWorkbenchEngine.DEVICE_VS_HOST_MATRIX.forEach { m ->
                            Text(
                                text = "• ${m.workflow}: ${if (m.runsOnPhone) "Phone" else "Host Only"} — ${m.detail}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    1 -> Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QazLanguageAndWorkbenchEngine.DEFAULT_TASK_PRESETS.forEach { preset ->
                            Surface(color = QazTerminalBg, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${preset.label} (L${preset.tier.level} · cwd=${preset.workingDir})", style = MaterialTheme.typography.labelMedium, color = QazEmerald, fontWeight = FontWeight.Bold)
                                        Text(preset.command, style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazCyan))
                                    }
                                    Button(
                                        onClick = { onRunTaskPreset(preset); onDismiss() },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("wb_run_${preset.id}"),
                                    ) { Text("Run") }
                                }
                            }
                        }
                    }

                    else -> Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = QazWorkspaceSnapshotAndMirrorEngine.APK_IMMUTABILITY_NOTICE,
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                            modifier = Modifier.testTag("wb_mirror_apk_immutable_note"),
                        )
                        OutlinedTextField(
                            value = mirrorSearch,
                            onValueChange = { mirrorSearch = it },
                            placeholder = { Text("Search mirror paths & file content...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("wb_mirror_search_input"),
                        )
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchedMirrors.forEach { match ->
                                val isSel = match.file.path == selectedMirror.path
                                Surface(
                                    color = if (isSel) QazCyan.copy(alpha = 0.2f) else QazTerminalBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isSel) QazCyan else QazBorder),
                                    modifier = Modifier.clickable {
                                        selectedMirrorPath = match.file.path
                                        if (mirrorViewMode == 1) mirrorViewMode = 0
                                    }.testTag("wb_mirror_file_${match.file.path.substringAfterLast('/')}"),
                                ) {
                                    val label = match.file.path.substringAfterLast('/') + (match.lineNumber?.let { ":$it" } ?: "")
                                    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Edit", "Diff", "Preview", "Integrity").forEachIndexed { idx, lbl ->
                                OutlinedButton(
                                    onClick = {
                                        if (idx == 1 || idx == 3) {
                                            QazLanguageAndWorkbenchEngine.saveMirrorWorkingCopy(context, selectedMirror, editableCopy)
                                        }
                                        mirrorViewMode = idx
                                    },
                                    modifier = Modifier.sizeIn(minHeight = 40.dp).testTag("wb_mirror_mode_${lbl.lowercase()}"),
                                ) {
                                    Text(if (mirrorViewMode == idx) "$lbl*" else lbl, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        when (mirrorViewMode) {
                            1 -> Surface(color = QazTerminalBg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = QazLanguageAndWorkbenchEngine.computeUnifiedDiff(selectedMirror.path, selectedMirror.baselineContent, editableCopy),
                                    style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                                    modifier = Modifier.padding(8.dp).testTag("wb_mirror_diff_text"),
                                )
                            }
                            2 -> Surface(color = QazTerminalBg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = QazWorkspaceSnapshotAndMirrorEngine.formatMirrorSyntaxPreview(selectedMirror, editableCopy),
                                    style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                                    modifier = Modifier.padding(8.dp).testTag("wb_mirror_syntax_preview"),
                                )
                            }
                            3 -> {
                                val report = remember(editableCopy, selectedMirrorPath) {
                                    QazWorkspaceSnapshotAndMirrorEngine.computeProjectIntegrityReport(context)
                                }
                                Surface(color = QazTerminalBg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, QazBorder), modifier = Modifier.fillMaxWidth().testTag("wb_mirror_integrity_panel")) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "Integrity: ${report.modifiedCount} modified / ${report.totalFiles} tracked · APK immutable",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = QazEmerald,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        report.items.forEach { item ->
                                            Text(
                                                "• ${item.path} [${item.state.label}] sha=${item.workingSha256}",
                                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                                color = if (item.state == com.example.qaz.core.MirrorIntegrityState.MODIFIED) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            else -> OutlinedTextField(
                                value = editableCopy,
                                onValueChange = { editableCopy = it },
                                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp, max = 110.dp).testTag("wb_mirror_editor"),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = patchAuthorNote,
                                onValueChange = { patchAuthorNote = it },
                                label = { Text("Author Note") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f).testTag("wb_mirror_author_note"),
                            )
                            OutlinedTextField(
                                value = patchTargetVersion,
                                onValueChange = { patchTargetVersion = it },
                                label = { Text("Target Ver") },
                                singleLine = true,
                                modifier = Modifier.weight(0.6f).testTag("wb_mirror_target_ver"),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    QazLanguageAndWorkbenchEngine.saveMirrorWorkingCopy(context, selectedMirror, editableCopy)
                                    mirrorViewMode = 1
                                },
                                modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("wb_mirror_diff_btn"),
                            ) { Text(if (mirrorViewMode == 1) "Saved · Diff" else "Save & Diff", maxLines = 1) }
                            OutlinedButton(
                                onClick = {
                                    QazLanguageAndWorkbenchEngine.saveMirrorWorkingCopy(context, selectedMirror, editableCopy)
                                    QazWorkspaceSnapshotAndMirrorEngine.exportMirrorArchive(context)
                                        .onSuccess { zip ->
                                            onExportPatchNotice("Exported Mirror ZIP: ${zip.name} (external build required)")
                                            onDismiss()
                                        }
                                        .onFailure { err ->
                                            onExportPatchNotice("Mirror export failed: ${err.message}")
                                        }
                                },
                                modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("wb_mirror_export_zip_btn"),
                            ) { Text("Export ZIP", maxLines = 1) }
                            Button(
                                onClick = {
                                    QazLanguageAndWorkbenchEngine.saveMirrorWorkingCopy(context, selectedMirror, editableCopy)
                                    val bundle = QazWorkspaceSnapshotAndMirrorEngine.exportStagedPatchBundle(
                                        context = context,
                                        authorNote = patchAuthorNote,
                                        targetVersion = patchTargetVersion,
                                    )
                                    onExportPatchNotice("Exported patch bundle: ${bundle.name}")
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("wb_mirror_export_patch_btn"),
                            ) { Text("Export Patch", maxLines = 1) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text("Done") }
        },
    )
}
