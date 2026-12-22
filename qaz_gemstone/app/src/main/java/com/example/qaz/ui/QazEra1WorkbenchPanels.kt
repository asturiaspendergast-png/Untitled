package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qaz.engines.QazNotebookCellKind
import com.example.qaz.engines.QazPyDepKind
import com.example.qaz.engines.QazPythonDependencyGraphEngine
import com.example.qaz.engines.QazPythonNotebookEngine
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.engines.QazTraceReplayReport
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

/**
 * Qphase 06, 07 & 10: Interactive Tier 4 Python Notebook Cells, Dependency Graph & SHA-256
 * Verifier, and Unified Subsystem Event Bus Trace Replay Studio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEra1WorkbenchPanel(
    activeScriptName: String,
    activeScriptSource: String,
    initialTab: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var notebook by remember(context) {
        mutableStateOf(
            QazPythonNotebookEngine.loadNotebook(
                context,
                QazPythonNotebookEngine.DEFAULT_NOTEBOOK_NAME,
            )
        )
    }
    var exportedMarkdown by rememberSaveable { mutableStateOf("") }
    var replayReport by remember { mutableStateOf<QazTraceReplayReport?>(null) }
    val busEvents by QazSubsystemEventBus.events.collectAsStateWithLifecycle()

    val depReport = remember(context, activeScriptName, activeScriptSource, activeTab) {
        if (activeTab == 1) {
            QazPythonDependencyGraphEngine.analyzeSource(context, activeScriptName, activeScriptSource)
        } else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_era1_workbench_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 3-tab selector: Notebooks | Dep Graph | Event Bus
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple(0, "Notebooks", "qaz_era1_tab_notebooks"),
                Triple(1, "Dep Graph", "qaz_era1_tab_depgraph"),
                Triple(2, "Event Bus (${busEvents.size})", "qaz_era1_tab_bus"),
            ).forEach { (idx, label, tag) ->
                val selected = activeTab == idx
                Surface(
                    onClick = { activeTab = idx },
                    color = if (selected) QazCyan.copy(alpha = 0.22f) else QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag(tag),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                // Qphase 07: Interactive Tier 4 Python Notebook Cells
                Text(
                    text = "${notebook.title} (${notebook.cells.size} cells · Tier 4 .qaznb.json)",
                    style = MaterialTheme.typography.labelMedium,
                    color = QazEmerald,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = {
                            notebook = QazPythonNotebookEngine.runAllCells(context, notebook)
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_nb_run_all_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run All Notebook Cells")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run All")
                    }
                    OutlinedButton(
                        onClick = {
                            notebook = QazPythonNotebookEngine.addCell(notebook, QazNotebookCellKind.CODE)
                            QazPythonNotebookEngine.saveNotebook(context, notebook)
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_nb_add_code_btn"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Code Cell")
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("+ Code")
                    }
                    OutlinedButton(
                        onClick = {
                            notebook = QazPythonNotebookEngine.addCell(notebook, QazNotebookCellKind.MARKDOWN)
                            QazPythonNotebookEngine.saveNotebook(context, notebook)
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_nb_add_md_btn"),
                    ) {
                        Text("+ Markdown")
                    }
                    OutlinedButton(
                        onClick = {
                            exportedMarkdown = QazPythonNotebookEngine.exportToMarkdown(notebook)
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_nb_export_md_btn"),
                    ) {
                        Text("Export .md")
                    }
                }

                notebook.cells.forEach { cell ->
                    val isCode = cell.kind == QazNotebookCellKind.CODE
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isCode) QazEmerald.copy(alpha = 0.5f) else QazCyan.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qaz_nb_cell_${cell.id}"),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isCode) "CODE [${cell.executionCount}] · ${cell.id}" else "MARKDOWN · ${cell.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCode) QazEmerald else QazCyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (isCode) {
                                    OutlinedButton(
                                        onClick = {
                                            notebook = QazPythonNotebookEngine.runCell(context, notebook, cell.id)
                                        },
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .testTag("qaz_nb_run_${cell.id}"),
                                    ) {
                                        Text("Run", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = cell.source,
                                onValueChange = { updatedText ->
                                    val nextCells = notebook.cells.map {
                                        if (it.id == cell.id) it.copy(source = updatedText) else it
                                    }
                                    notebook = notebook.copy(cells = nextCells)
                                },
                                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (cell.stdout.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qaz_nb_stdout_${cell.id}"),
                                ) {
                                    Text(
                                        text = cell.stdout.trimEnd(),
                                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazEmerald),
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            }
                            if (!cell.error.isNullOrBlank()) {
                                Text(
                                    text = "Error: ${cell.error}",
                                    style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazCoral),
                                )
                            }
                        }
                    }
                }

                if (exportedMarkdown.isNotBlank()) {
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .testTag("qaz_nb_markdown_export_box"),
                    ) {
                        Text(
                            text = exportedMarkdown,
                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = QazAmber),
                            modifier = Modifier
                                .padding(8.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                }
            }

            1 -> {
                // Qphase 06: Python Tier 4 Dependency Graph & SHA-256 Verifier
                depReport?.let { rep ->
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (rep.cleanAndPlaySafe) QazEmerald else QazCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qaz_dep_graph_panel"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Bundled QAZ .py SHA-256: ${rep.bundledIntegrity.verifiedCount}/${rep.bundledIntegrity.totalModules} Verified",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (rep.bundledIntegrity.allVerified) QazEmerald else QazCoral,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Script: $activeScriptName · Imports: ${rep.totalEdges} · Blocked 3P: ${rep.blocked3pCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = QazCyan,
                            )
                            val node = rep.analyzedNodes.firstOrNull()
                            if (node != null && node.imports.isNotEmpty()) {
                                node.imports.forEach { edge ->
                                    val accent = when (edge.kind) {
                                        QazPyDepKind.QAZ_BUNDLED_MODULE -> QazEmerald
                                        QazPyDepKind.STDLIB_SUBSET -> QazCyan
                                        QazPyDepKind.TIER4_LOCAL_SCRIPT -> QazAmber
                                        QazPyDepKind.UNSUPPORTED_3P_BLOCKED -> QazCoral
                                        QazPyDepKind.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Text(
                                        text = "├── ${edge.targetModule} [${edge.kind.badge}] ${edge.verifiedSha256Prefix} — ${edge.note}",
                                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = accent),
                                    )
                                }
                            } else {
                                Text(
                                    text = "No imports detected in $activeScriptName yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                // Qphase 10: Unified Subsystem Event Bus & Deterministic Trace Replay
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = {
                            replayReport = QazSubsystemEventBus.replayDeterministic()
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_bus_replay_btn"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Run Deterministic Trace Replay")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Replay SHA-256")
                    }
                    OutlinedButton(
                        onClick = {
                            QazSubsystemEventBus.clear()
                            replayReport = null
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_bus_clear_btn"),
                    ) {
                        Text("Clear Ring")
                    }
                }

                replayReport?.let { rep ->
                    Surface(
                        color = QazEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qaz_bus_replay_box"),
                    ) {
                        Text(
                            text = "Deterministic Replay · events=${rep.eventCount} (ok=${rep.okCount}, err=${rep.errorCount})\nsha256=${rep.deterministicDigestSha256.take(32)}",
                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = QazEmerald),
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }

                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .testTag("qaz_bus_events_list"),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (busEvents.isEmpty()) {
                            Text(
                                text = "No subsystem events yet. Run a notebook cell, macro, or qaz-py command.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            busEvents.takeLast(20).reversed().forEach { ev ->
                                Text(
                                    text = "#${ev.seq} [${ev.domain.tag}] ${ev.action} (${ev.outcome}) — ${ev.summary}",
                                    style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = QazCyan),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QazEra1WorkbenchDialog(
    activeScriptName: String,
    activeScriptSource: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QazSurface,
        title = { Text("QAZ Notebooks, Dep Graph & Event Bus", color = QazCyan) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                QazEra1WorkbenchPanel(
                    activeScriptName = activeScriptName,
                    activeScriptSource = activeScriptSource,
                    initialTab = 0,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("python_notebooks_close_btn"),
            ) {
                Text("Close")
            }
        },
    )
}
