package com.example.qaz.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.core.BridgeStatus
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.model.IsolationTier
import com.example.qaz.viewmodel.PythonLabUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PythonContainerScreen(
    pythonState: PythonLabUiState,
    onLoadScript: (String) -> Unit,
    onUpdateSource: (String) -> Unit,
    onRunScript: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateScript: (String) -> Unit = {},
    onClearStdout: () -> Unit = {},
    onToggleVolumes: () -> Unit = {},
    onInspectVolume: (String) -> Unit = {},
    onUpdateReplInput: (String) -> Unit = {},
    onRunRepl: () -> Unit = {},
    onCancelScript: () -> Unit = {},
    onExportScript: () -> Unit = {},
    onSetReplMode: (Boolean) -> Unit = {},
    onLoadScriptIntoRepl: () -> Unit = {},
    onResetRepl: () -> Unit = {},
    onClearReplEntries: () -> Unit = {},
    onToggleReplMultiLine: () -> Unit = {},
    onNavigateReplHistory: (Int) -> Unit = {},
) {
    var showNewScriptDialog by rememberSaveable { mutableStateOf(false) }
    var showCapabilitiesDialog by rememberSaveable { mutableStateOf(false) }
    var showQazModulesDialog by rememberSaveable { mutableStateOf(false) }
    var showEra1WorkbenchDialog by rememberSaveable { mutableStateOf(false) }
    var showStructuredStdout by rememberSaveable { mutableStateOf(false) }
    var newScriptName by rememberSaveable { mutableStateOf("scratch_lab.py") }
    var isReplMode by rememberSaveable { mutableStateOf(pythonState.replModeActive) }
    var localMultiLine by rememberSaveable { mutableStateOf(pythonState.replMultiLineMode) }

    androidx.compose.runtime.LaunchedEffect(pythonState.replModeActive) {
        isReplMode = pythonState.replModeActive
    }
    androidx.compose.runtime.LaunchedEffect(pythonState.replMultiLineMode) {
        localMultiLine = pythonState.replMultiLineMode
    }

    if (showEra1WorkbenchDialog) {
        QazEra1WorkbenchDialog(
            activeScriptName = pythonState.activeScriptName,
            activeScriptSource = pythonState.scriptSource,
            onDismiss = { showEra1WorkbenchDialog = false },
        )
    }

    if (showQazModulesDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showQazModulesDialog = false },
            containerColor = QazSurface,
            title = { Text("QAZ Python Modules & Qphase Lab", color = QazCyan) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazPythonAndPhaseStudioPanel(
                        initialTab = 0,
                        onLoadIntoEditor = { _, source ->
                            onUpdateSource(source)
                            showQazModulesDialog = false
                        },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showQazModulesDialog = false },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("python_qaz_modules_close_btn"),
                ) { Text("Close") }
            },
        )
    }

    if (showCapabilitiesDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCapabilitiesDialog = false },
            containerColor = QazSurface,
            title = { Text("QAZ Python Runtime Boundaries", color = QazEmerald) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QazPythonRuntimeContractCard()
                    Text(
                        text = com.example.qaz.engines.PythonContainerEngine.RUNTIME_LABEL,
                        style = MaterialTheme.typography.titleSmall,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Limits: 50,000 steps · depth 64 · 3,000ms timeout · 64KB stdout cap · User Cancel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Supported Stdlib (${com.example.qaz.engines.QazLanguageAndWorkbenchEngine.PYTHON_SUPPORTED_MODULES.size}):",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazEmerald,
                    )
                    Text(
                        text = com.example.qaz.engines.QazLanguageAndWorkbenchEngine.PYTHON_SUPPORTED_MODULES.joinToString(", "),
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                    )
                    Text(
                        text = "Unsupported C-Extension 3P Packages:",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazCoral,
                    )
                    Text(
                        text = com.example.qaz.engines.QazLanguageAndWorkbenchEngine.PYTHON_UNSUPPORTED_3P_PACKAGES.joinToString(", "),
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazCoral),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showCapabilitiesDialog = false },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("python_caps_close_btn"),
                ) { Text("Close") }
            },
        )
    }

    if (showNewScriptDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNewScriptDialog = false },
            containerColor = QazSurface,
            title = { Text("New Tier 4 Python Script", color = QazEmerald) },
            text = {
                OutlinedTextField(
                    value = newScriptName,
                    onValueChange = { newScriptName = it },
                    label = { Text("Filename (.py)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("python_new_script_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateScript(newScriptName)
                        showNewScriptDialog = false
                    },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("python_create_script_confirm"),
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showNewScriptDialog = false },
                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    val lineCount = pythonState.scriptSource.count { it == '\n' } + 1

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isReplMode) {
                                "Level 4 · Interactive Python REPL"
                            } else {
                                "Level 4 · Python IDE (${pythonState.activeScriptName})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = QazEmerald,
                        )
                        Text(
                            text = "${com.example.qaz.engines.PythonContainerEngine.RUNTIME_LABEL} · $lineCount lines · ${pythonState.volumeFiles.size} vol",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("python_runtime_boundary_label"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!isReplMode) {
                            OutlinedButton(
                                onClick = {
                                    isReplMode = false
                                    onSetReplMode(false)
                                },
                                border = BorderStroke(1.5.dp, QazEmerald),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_mode_editor_btn"),
                            ) {
                                Text("Editor", color = QazEmerald, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    isReplMode = true
                                    onSetReplMode(true)
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_mode_repl_btn"),
                            ) {
                                Text("REPL", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    isReplMode = false
                                    onSetReplMode(false)
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_mode_editor_btn"),
                            ) {
                                Text("Editor", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = {
                                    isReplMode = true
                                    onSetReplMode(true)
                                },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_mode_repl_btn"),
                            ) {
                                Text("REPL", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { showQazModulesDialog = true },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("python_qaz_modules_btn"),
                    ) {
                        Text("QAZ Modules", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                    }
                    OutlinedButton(
                        onClick = { showEra1WorkbenchDialog = true },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("python_notebooks_btn"),
                    ) {
                        Text("Notebooks", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    }
                    OutlinedButton(
                        onClick = { showCapabilitiesDialog = true },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("python_caps_btn"),
                    ) {
                        Text("Caps", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onToggleVolumes,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("python_volumes_toggle"),
                    ) {
                        Text(if (pythonState.showVolumesPanel) "Hide Vol" else "Volumes", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!isReplMode) {
                        OutlinedButton(
                            onClick = onExportScript,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("python_export_btn"),
                        ) {
                            Text("Export", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { showNewScriptDialog = true },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("python_new_script_btn"),
                        ) {
                            Text("+ New", style = MaterialTheme.typography.labelSmall)
                        }
                        if (pythonState.isRunning) {
                            OutlinedButton(
                                onClick = onCancelScript,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("python_cancel_button"),
                            ) {
                                Text("Stop", color = QazCoral, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onRunScript,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("python_run_button"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Run Python Script")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run")
                            }
                        }
                    }
                }

                if (!isReplMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pythonState.availableScripts.forEach { name ->
                            val selected = name == pythonState.activeScriptName
                            Surface(
                                color = if (selected) QazEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { onLoadScript(name) },
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                onUpdateSource(
                                    """
                                    # Write & read persistent Tier 4 container volume
                                    write_vol("sensor_log.txt", "QAZ-Tier4-Volume-OK")
                                    print("Saved to volume:", read_vol("sensor_log.txt"))
                                    print("Volume entries:", list_vol())
                                    """.trimIndent() + "\n"
                                )
                            },
                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                        ) {
                            Text("Volume Sample", style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                onUpdateSource(
                                    """
                                    # Lambdas, comprehensions & OOP class demo
                                    class PacketStats:
                                        def __init__(self, tag, samples):
                                            self.tag = tag
                                            self.samples = samples
                                        def summary(self):
                                            scaled = [x ** 2 for x in self.samples if x > 0]
                                            lbl = {i: v for i, v in enumerate(scaled)}
                                            return f"{self.tag}: sum={sum(scaled)}, map={lbl}"

                                    stat = PacketStats("qaz-net", [2, -1, 4, 6])
                                    print(stat.summary())
                                    doubled = map(lambda n: n * 2, [1, 3, 5])
                                    print("Doubled:", doubled)
                                    """.trimIndent() + "\n"
                                )
                            },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("python_template_oop_btn"),
                        ) {
                            Text("OOP + Lambda", style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = {
                                onUpdateSource(
                                    """
                                    import hashlib, base64, collections, statistics
                                    payload = "QAZ-GEMSTONE-ZERO-TRUST"
                                    token = base64.b64encode(payload)
                                    digest = hashlib.sha256(payload)
                                    counts = collections.Counter(["L1", "L2", "L4", "L4", "L3", "L4"])
                                    nums = [12, 18, 22, 29, 34]
                                    print("b64:", token, "->", base64.b64decode(token))
                                    print("sha256:", digest[:24])
                                    print("top tier:", collections.most_common(counts, 2))
                                    print("mean/stdev:", round(statistics.mean(nums), 2), round(statistics.stdev(nums), 2))
                                    """.trimIndent() + "\n"
                                )
                            },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("python_template_stdlib_btn"),
                        ) {
                            Text("Stdlib Crypto/Stats", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (pythonState.showVolumesPanel) {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("python_volumes_panel"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tier 4 Persistent Volumes (${pythonState.volumeFiles.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazCyan,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (pythonState.volumeFiles.isEmpty()) {
                            Text("No volume files yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            pythonState.volumeFiles.forEach { vf ->
                                OutlinedButton(
                                    onClick = { onInspectVolume(vf) },
                                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                                ) {
                                    Text(vf, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    if (!pythonState.volumePreview.isNullOrBlank()) {
                        Text(
                            text = pythonState.volumePreview,
                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface),
                        )
                    }
                }
            }
        }

        if (isReplMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("python_repl_console"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Interactive REPL Session Inspector & Controls
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("python_repl_inspector"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "SESSION · ${pythonState.replVariables.size} vars · ${pythonState.replFunctions.size} defs · ${pythonState.replClasses.size} classes",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                                modifier = Modifier.testTag("python_repl_vars_summary"),
                            )
                            Text(
                                text = "In [${pythonState.replEntries.size + 1}]",
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazEmerald),
                            )
                        }

                        if (pythonState.replVariables.isNotEmpty() || pythonState.replFunctions.isNotEmpty() || pythonState.replClasses.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                pythonState.replVariables.forEach { (k, v) ->
                                    Surface(
                                        color = QazTerminalBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.45f)),
                                    ) {
                                        Text(
                                            text = "$k = $v",
                                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazEmerald),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                pythonState.replFunctions.forEach { fn ->
                                    Surface(
                                        color = QazTerminalBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                                    ) {
                                        Text(
                                            text = "def $fn",
                                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazCyan),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                pythonState.replClasses.forEach { cls ->
                                    Surface(
                                        color = QazTerminalBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                    ) {
                                        Text(
                                            text = "class $cls",
                                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = onLoadScriptIntoRepl,
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_repl_load_script_btn"),
                            ) {
                                Text("Load ${pythonState.activeScriptName}", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                            }
                            OutlinedButton(
                                onClick = {
                                    localMultiLine = !localMultiLine
                                    onToggleReplMultiLine()
                                },
                                border = BorderStroke(1.dp, if (localMultiLine) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_repl_multiline_btn"),
                            ) {
                                Text(
                                    text = if (localMultiLine) "Multi-line ON" else "Multi-line",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (localMultiLine) QazCyan else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            OutlinedButton(
                                onClick = onClearReplEntries,
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_repl_clear_btn"),
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onResetRepl,
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_repl_reset_btn"),
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                            }
                        }
                    }
                }

                // REPL Transcript
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (pythonState.replEntries.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                                .testTag("python_repl_transcript"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Python 3.12 · Stateful Tier-4 Interactive REPL",
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = QazEmerald),
                            )
                            Text(
                                text = "Variables, def functions, classes, imports, and `_` last output persist across turns. Try a starter expression or type below:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val starters = listOf(
                                    "def fib(n)" to "def fib(n):\n    return n if n <= 1 else fib(n - 1) + fib(n - 2)\n[fib(i) for i in range(8)]",
                                    "lambda + map" to "nums = [2, 4, 6, 8]\nmap(lambda x: x * x, nums)",
                                    "sha256('qaz')" to "import hashlib\nhashlib.sha256('qaz-gemstone')",
                                    "volume write" to "write_vol('repl_note.txt', 'QAZ-REPL-PERSIST')\nread_vol('repl_note.txt')",
                                )
                                starters.forEach { (label, code) ->
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateReplInput(code)
                                            onRunRepl()
                                        },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                    }
                                }
                            }
                        }
                    } else {
                        val replListState = rememberLazyListState()
                        androidx.compose.runtime.LaunchedEffect(pythonState.replEntries.size) {
                            if (pythonState.replEntries.isNotEmpty()) {
                                replListState.scrollToItem(pythonState.replEntries.lastIndex)
                            }
                        }
                        LazyColumn(
                            state = replListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .testTag("python_repl_transcript"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(pythonState.replEntries, key = { it.index }) { entry ->
                                Surface(
                                    color = QazSurface.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (entry.error != null) QazCoral.copy(alpha = 0.7f) else QazBorder.copy(alpha = 0.65f),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "In [${entry.index}]:",
                                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazCyan, fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                text = "${entry.elapsedMs}ms",
                                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant),
                                            )
                                        }
                                        Text(
                                            text = entry.code,
                                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                                        )
                                        if (entry.stdout.isNotBlank()) {
                                            Text(
                                                text = entry.stdout,
                                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant),
                                            )
                                        }
                                        if (entry.resultRepr != null) {
                                            Text(
                                                text = "Out[${entry.index}]: ${entry.resultRepr}",
                                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = QazEmerald, fontWeight = FontWeight.Medium),
                                            )
                                        }
                                        if (entry.error != null) {
                                            Text(
                                                text = "Error: ${entry.error}",
                                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = QazCoral),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // REPL Command Input Dock
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Prompt: ${pythonState.replPrompt.trimEnd()}  ·  History (${pythonState.replHistory.size})",
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazEmerald),
                                modifier = Modifier.testTag("python_repl_prompt"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onNavigateReplHistory(-1) },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("python_repl_history_prev_btn"),
                                ) {
                                    Text("Prev", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onNavigateReplHistory(1) },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("python_repl_history_next_btn"),
                                ) {
                                    Text("Next", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = pythonState.replInput,
                                onValueChange = onUpdateReplInput,
                                placeholder = {
                                    Text(
                                        "${pythonState.replPrompt}Enter Python expression, def, or block",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                singleLine = !localMultiLine,
                                minLines = if (localMultiLine) 3 else 1,
                                maxLines = if (localMultiLine) 6 else 1,
                                textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("python_repl_input"),
                            )
                            Button(
                                onClick = onRunRepl,
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_repl_eval_btn"),
                            ) {
                                Text("Eval")
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.05f),
            ) {
                OutlinedTextField(
                    value = pythonState.scriptSource,
                    onValueChange = onUpdateSource,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .testTag("python_source_input"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = pythonState.replInput,
                    onValueChange = onUpdateReplInput,
                    placeholder = { Text(">>> Quick Python REPL (e.g. 2**10, hashlib.sha256('qaz'))", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("python_repl_input"),
                )
                Button(
                    onClick = onRunRepl,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("python_repl_eval_btn"),
                ) {
                    Text("Eval")
                }
            }

            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (pythonState.error != null) QazCoral else QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.85f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val structured = androidx.compose.runtime.remember(pythonState.stdout) {
                        com.example.qaz.engines.QazStructuredOutputInspector.inspect(pythonState.stdout)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (showStructuredStdout && structured.isStructured) {
                                "STRUCTURED · ${structured.kind.label} · ${pythonState.elapsedMs}ms"
                            } else {
                                "TIER 4 STDOUT · ${pythonState.elapsedMs}ms"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (structured.isStructured) {
                                OutlinedButton(
                                    onClick = { showStructuredStdout = !showStructuredStdout },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("python_stdout_structured_toggle"),
                                ) {
                                    Text(
                                        text = if (showStructuredStdout) "Raw" else structured.kind.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazEmerald,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onClearStdout,
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("python_clear_output_btn"),
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text(
                        text = if (showStructuredStdout && structured.isStructured) {
                            "${structured.summary}\n${structured.formattedText}"
                        } else {
                            pythonState.stdout
                        },
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.testTag("python_stdout_text"),
                    )
                    if (pythonState.error != null) {
                        Text(
                            text = "Error: ${pythonState.error}",
                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = QazCoral),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SystemVolumesScreen(
    activeTier: IsolationTier,
    engineLabel: String,
    volumeMounts: List<VolumeMountEntity>,
    bridgeStatus: BridgeStatus,
    onSelectTier: (IsolationTier) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val cppDiag = androidx.compose.runtime.remember { org.qaz.gemstone.terminal.NativePty.queryDiagnostics() }
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Kernel Interface & Container Architecture", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                    Text("PTY Engine: $engineLabel", style = MaterialTheme.typography.bodySmall)
                    Text("Native Runtime: ${cppDiag.cppStandard} · ${cppDiag.abi} (${cppDiag.pointerBits}-bit · ${cppDiag.hardwareCores} cores · ${cppDiag.pageSizeBytes}B page)", style = MaterialTheme.typography.bodySmall, color = QazEmerald, modifier = Modifier.testTag("system_cpp_diag_text"))
                    Text("Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · ABI ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Privilege Mode: ${bridgeStatus.activeIdentity}", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    Text("External Bindings: Standalone QAZ (Zero Termux / Zero tmux)", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
            }
        }

        items(IsolationTier.entries, key = { it.level }) { tier ->
            val accent = tierAccentColor(tier)
            val active = tier == activeTier
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (active) accent else QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTier(tier) },
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tier.shortTitle, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                        Text(if (active) "ACTIVE" else tier.dirName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(tier.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Persistent Volume Mounts (${volumeMounts.size})", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
                    if (volumeMounts.isEmpty()) {
                        Text("No SAF external mounts bound yet. Use Files -> Mount Android Folder.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        volumeMounts.forEach { m ->
                            Text("• [L${m.targetTier}] ${m.label} (${m.sourceType})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
