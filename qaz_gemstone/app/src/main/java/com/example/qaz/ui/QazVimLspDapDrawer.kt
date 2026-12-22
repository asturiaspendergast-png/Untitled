package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.engines.QazDapSessionController
import com.example.qaz.engines.QazIdeToolchainAndTestRunner
import com.example.qaz.engines.QazLspProtocolAdapter
import com.example.qaz.engines.QazLspSeverity
import com.example.qaz.engines.QazPatchDiffAndUndoEngine
import com.example.qaz.engines.QazTestCaseStatus
import com.example.qaz.engines.QazWorkspaceTestRunReport
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazViolet
import java.io.File

private enum class VimIdeDrawerTab(val label: String, val tag: String) {
    LSP("LSP", "vim_ide_tab_lsp"),
    DAP("DAP", "vim_ide_tab_dap"),
    DIFF("Diff", "vim_ide_tab_diff"),
    TESTS("Tests", "vim_ide_tab_tests"),
}

/**
 * Interactive in-editor LSP Diagnostics, DAP Breakpoint/Step Debugger, and Reviewable Unified Diff
 * drawer wired directly into [VimEditorScreen] (ID-01, ID-02, ID-05).
 */
@Composable
fun QazVimLspDapDrawer(
    relativePath: String,
    languageId: String,
    currentText: String,
    baselineText: String,
    cursorOneBasedLine: Int,
    readOnly: Boolean,
    onJumpToLine: (Int) -> Unit,
    onInsertSnippet: (String) -> Unit,
    onRevertToBaseline: () -> Unit,
    onResetBaseline: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    workspaceRoot: File? = null,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(VimIdeDrawerTab.LSP) }
    var testRunReport by remember { mutableStateOf<QazWorkspaceTestRunReport?>(null) }
    val toolchainMatrix = remember { QazIdeToolchainAndTestRunner.languageCapabilityMatrix() }
    val lspAdapter = remember { QazLspProtocolAdapter() }
    val lspInit = remember(lspAdapter) { lspAdapter.initialize("workspace://qaz") }
    val docUri = remember(relativePath) { "file:///${relativePath.ifBlank { "scratch.py" }}" }

    val lspDiagnostics = remember(docUri, languageId, currentText) {
        lspAdapter.didOpen(docUri, languageId, currentText)
        lspAdapter.diagnostics(docUri)
    }
    val lspSymbols = remember(docUri, languageId, currentText) {
        lspAdapter.documentSymbols(docUri)
    }
    val lspCompletions = remember(docUri, languageId, currentText) {
        lspAdapter.completions(docUri, "").take(8)
    }

    val dapController = remember(docUri) { QazDapSessionController() }
    var dapBreakpoints by remember(docUri) { mutableStateOf(emptySet<Int>()) }
    var dapSnapshot by remember(docUri) { mutableStateOf(dapController.snapshot()) }

    LaunchedEffect(docUri) {
        dapBreakpoints = emptySet()
        dapSnapshot = dapController.snapshot()
    }

    val diffTriple = remember(relativePath, baselineText, currentText) {
        QazPatchDiffAndUndoEngine.buildUnifiedDiff(
            relativePath = relativePath.ifBlank { "buffer" },
            originalText = baselineText,
            proposedText = currentText,
        )
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("vim_lsp_dap_drawer"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VimIdeDrawerTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val badgeCount = when (tab) {
                        VimIdeDrawerTab.LSP -> lspDiagnostics.size
                        VimIdeDrawerTab.DAP -> dapBreakpoints.size
                        VimIdeDrawerTab.DIFF -> diffTriple.second + diffTriple.third
                        VimIdeDrawerTab.TESTS -> testRunReport?.totalDiscovered ?: toolchainMatrix.size
                    }
                    Surface(
                        onClick = { activeTab = tab },
                        color = if (selected) QazCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag(tab.tag),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${tab.label} ($badgeCount)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("vim_lsp_dap_close_btn"),
                ) {
                    Text("Close")
                }
            }

            when (activeTab) {
                VimIdeDrawerTab.LSP -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = lspInit.runtimeTruthNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("vim_lsp_truth_notice"),
                        )
                        if (lspDiagnostics.isEmpty()) {
                            Text(
                                text = "LSP JSON-RPC 2.0: 0 diagnostics for $languageId buffer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = QazEmerald,
                                modifier = Modifier.testTag("vim_lsp_clean_status"),
                            )
                        } else {
                            lspDiagnostics.forEachIndexed { idx, diag ->
                                val sevColor = when (diag.severity) {
                                    QazLspSeverity.ERROR -> QazCoral
                                    QazLspSeverity.WARNING -> QazAmber
                                    QazLspSeverity.INFORMATION -> QazCyan
                                    QazLspSeverity.HINT -> QazViolet
                                }
                                Surface(
                                    onClick = { onJumpToLine(diag.line) },
                                    color = sevColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, sevColor.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("vim_lsp_diag_$idx"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "[${diag.severity.label}] ${diag.code} · Line ${diag.line}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = sevColor,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = diag.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        if (lspSymbols.isNotEmpty()) {
                            Text(
                                text = "LSP Document Symbols:",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                lspSymbols.forEachIndexed { idx, sym ->
                                    OutlinedButton(
                                        onClick = { onJumpToLine(sym.line) },
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("vim_lsp_sym_$idx"),
                                    ) {
                                        Text("${sym.kind}: ${sym.name} (L${sym.line})", fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        if (lspCompletions.isNotEmpty() && !readOnly) {
                            Text(
                                text = "LSP Completions (tap to insert):",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazEmerald,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                lspCompletions.forEachIndexed { idx, comp ->
                                    OutlinedButton(
                                        onClick = { onInsertSnippet(comp.label) },
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("vim_lsp_comp_$idx"),
                                    ) {
                                        Text(comp.label, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                VimIdeDrawerTab.DAP -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "DAP State: ${dapSnapshot.state.label} · Line ${dapSnapshot.currentLine} · Event: ${dapSnapshot.lastProtocolEvent}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            modifier = Modifier.testTag("vim_dap_status_label"),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Button(
                                onClick = {
                                    dapController.setBreakpoints(dapBreakpoints)
                                    dapSnapshot = dapController.launch(
                                        scriptName = relativePath.ifBlank { "script.py" },
                                        sourceCode = currentText,
                                        stopOnEntry = true,
                                    )
                                    onJumpToLine(dapSnapshot.currentLine)
                                },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("vim_dap_launch_btn"),
                            ) {
                                Text("Launch")
                            }
                            OutlinedButton(
                                onClick = {
                                    val updated = if (cursorOneBasedLine in dapBreakpoints) {
                                        dapBreakpoints - cursorOneBasedLine
                                    } else {
                                        dapBreakpoints + cursorOneBasedLine
                                    }
                                    dapBreakpoints = dapController.setBreakpoints(updated)
                                    dapSnapshot = dapController.snapshot()
                                },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("vim_dap_bp_btn"),
                            ) {
                                Text(if (cursorOneBasedLine in dapBreakpoints) "Clear BP L$cursorOneBasedLine" else "Set BP L$cursorOneBasedLine")
                            }
                            OutlinedButton(
                                onClick = {
                                    dapSnapshot = dapController.stepOver()
                                    onJumpToLine(dapSnapshot.currentLine)
                                },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("vim_dap_step_btn"),
                            ) {
                                Text("Step")
                            }
                            OutlinedButton(
                                onClick = {
                                    dapSnapshot = dapController.continueExecution()
                                    onJumpToLine(dapSnapshot.currentLine)
                                },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("vim_dap_continue_btn"),
                            ) {
                                Text("Continue")
                            }
                            OutlinedButton(
                                onClick = { dapSnapshot = dapController.terminate() },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("vim_dap_terminate_btn"),
                            ) {
                                Text("Stop")
                            }
                        }

                        if (dapSnapshot.localVariables.isNotEmpty()) {
                            Text(
                                text = "Locals: " + dapSnapshot.localVariables.joinToString(" | ") { "${it.name}:${it.type}=${it.value}" },
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = QazEmerald,
                                modifier = Modifier.testTag("vim_dap_locals_text"),
                            )
                        }
                        if (dapSnapshot.consoleOutput.isNotEmpty()) {
                            Text(
                                text = "Console:\n" + dapSnapshot.consoleOutput.joinToString("\n"),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("vim_dap_console_text"),
                            )
                        }
                    }
                }

                VimIdeDrawerTab.DIFF -> {
                    val (unifiedDiff, added, removed) = diffTriple
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "+$added / -$removed lines vs baseline",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (added == 0 && removed == 0) QazEmerald else QazAmber,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vim_diff_summary_label"),
                            )
                            OutlinedButton(
                                onClick = onResetBaseline,
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("vim_diff_reset_baseline_btn"),
                            ) {
                                Text("Mark Clean")
                            }
                            if (!readOnly && (added > 0 || removed > 0)) {
                                Button(
                                    onClick = onRevertToBaseline,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("vim_diff_revert_btn"),
                                ) {
                                    Text("Revert")
                                }
                            }
                        }

                        unifiedDiff.lines().take(28).forEach { line ->
                            val lineColor = when {
                                line.startsWith("+") && !line.startsWith("+++") -> QazEmerald
                                line.startsWith("-") && !line.startsWith("---") -> QazCoral
                                line.startsWith("@@") -> QazViolet
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = line,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = lineColor,
                            )
                        }
                    }
                }

                VimIdeDrawerTab.TESTS -> {
                    val effectiveRoot = remember(workspaceRoot, context) {
                        workspaceRoot ?: IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
                    }
                    val failedPaths = testRunReport?.results
                        ?.filter { it.status == QazTestCaseStatus.FAILED && it.filePath != "." }
                        ?.map { it.filePath }
                        ?.toSet()
                        .orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    testRunReport = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(effectiveRoot)
                                },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("vim_tests_run_all_btn"),
                            ) {
                                Text("Run Checks")
                            }
                            if (failedPaths.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        testRunReport = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(
                                            workspaceRoot = effectiveRoot,
                                            selectedRelativePaths = failedPaths,
                                        )
                                    },
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("vim_tests_rerun_failed_btn"),
                                ) {
                                    Text("Rerun Failed (${failedPaths.size})")
                                }
                            }
                        }

                        val report = testRunReport
                        if (report != null) {
                            Text(
                                text = "Results: ${report.passedCount} PASS · ${report.failedCount} FAIL · ${report.skippedCount} SKIP (${report.totalElapsedMs}ms)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (report.failedCount == 0) QazEmerald else QazCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("vim_tests_summary_label"),
                            )
                            report.results.forEachIndexed { idx, item ->
                                val statusColor = when (item.status) {
                                    QazTestCaseStatus.PASSED -> QazEmerald
                                    QazTestCaseStatus.FAILED -> QazCoral
                                    QazTestCaseStatus.SKIPPED -> QazAmber
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("vim_test_result_$idx"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "[${item.status.label}] ${item.kind} · ${item.filePath} (${item.elapsedMs}ms)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = item.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Honest Per-Language Toolchain Matrix:",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        toolchainMatrix.forEachIndexed { idx, row ->
                            Text(
                                text = "• ${row.displayName}: ${row.runtimeProviderLabel} (exec=${row.canExecuteLocally}) — ${row.platformDisclosure}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("vim_toolchain_row_$idx"),
                            )
                        }
                    }
                }
            }
        }
    }
}
