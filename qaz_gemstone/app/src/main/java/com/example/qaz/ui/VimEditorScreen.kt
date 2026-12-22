package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.core.QazHapticCue
import com.example.qaz.core.QazHapticsEngine
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.engines.VimBufferState
import com.example.qaz.engines.VimEngine
import com.example.qaz.engines.VimFileLanguage
import com.example.qaz.engines.VimSyntaxTheme
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.VimMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

@Composable
fun VimEditorScreen(
    vimState: VimBufferState,
    syntaxHighlightEnabled: Boolean,
    onUpdateText: (String) -> Unit,
    onTransform: ((VimBufferState) -> VimBufferState) -> Unit,
    onExecuteCommand: (String) -> Unit,
    modifier: Modifier = Modifier,
    openBuffers: List<VimBufferState> = emptyList(),
    activeBufferIndex: Int = 0,
    recoveredBannerPath: String? = null,
    workspaceFiles: List<Pair<IsolationTier, String>> = emptyList(),
    onSwitchBuffer: (Int) -> Unit = {},
    onCloseBuffer: (Int) -> Unit = {},
    onOpenWorkspaceFile: (IsolationTier, String) -> Unit = { _, _ -> },
    onRestoreRecovery: () -> Unit = {},
    onDismissRecovery: () -> Unit = {},
    workspaceRoot: java.io.File? = null,
) {
    var showReplaceBar by remember { mutableStateOf(false) }
    var replaceFindText by remember { mutableStateOf("") }
    var replaceWithText by remember { mutableStateOf("") }
    var showExplorerPanel by remember { mutableStateOf(false) }
    var showOutlineLintPanel by remember { mutableStateOf(false) }
    var showLspDapDrawer by remember { mutableStateOf(false) }
    var diffBaselineText by remember(vimState.relativePath) {
        mutableStateOf(vimState.lines.joinToString("\n"))
    }
    var explorerFilter by remember { mutableStateOf("") }
    var showSplitReference by remember { mutableStateOf(false) }
    var splitRefIndex by remember { mutableStateOf(0) }
    val view = LocalView.current

    LaunchedEffect(vimState.statusMessage) {
        if (vimState.statusMessage.endsWith("written", ignoreCase = true)) {
            diffBaselineText = vimState.lines.joinToString("\n")
            QazHapticsEngine.perform(view, QazHapticCue.FILE_SAVE)
            QazHapticsEngine.announceForAccessibility(view, "Saved ${vimState.relativePath}")
        }
    }

    val detectedLang = remember(vimState.relativePath, vimState.fileName) {
        VimEngine.inferLanguage(vimState.relativePath.ifBlank { vimState.fileName })
    }
    val adapterSpec = remember(detectedLang) {
        QazLanguageAndWorkbenchEngine.LANGUAGE_ADAPTERS.firstOrNull { it.id == detectedLang.adapterId }
    }
    val extractedSymbols = remember(vimState.lines, openBuffers) {
        VimEngine.extractLocalSymbols(
            lines = vimState.lines,
            extraTexts = openBuffers.filter { it.relativePath != vimState.relativePath }.take(4).map { it.lines.joinToString("\n") },
        )
    }
    val symbolOutline = remember(vimState.lines, detectedLang) {
        com.example.qaz.engines.VimSymbolAndLintEngine.extractSymbolOutline(vimState.lines, detectedLang)
    }
    val lintMarkers = remember(vimState.lines, detectedLang) {
        com.example.qaz.engines.VimSymbolAndLintEngine.lintBuffer(vimState.lines, detectedLang)
    }
    val lintByLine = remember(lintMarkers) {
        lintMarkers.groupBy { it.oneBasedLine }.mapValues { (_, list) ->
            list.minByOrNull { it.severity.ordinal }
        }
    }

    val modeColor = when (vimState.mode) {
        VimMode.NORMAL -> QazCyan
        VimMode.INSERT -> QazEmerald
        VimMode.VISUAL -> QazViolet
        VimMode.COMMAND -> QazAmber
    }
    val isReadOnlyTier = vimState.tier.isReadMostly && vimState.safUri == null
    val editorBgColor = when (vimState.syntaxTheme) {
        VimSyntaxTheme.GEMSTONE -> QazTerminalBg
        VimSyntaxTheme.DRACULA -> Color(0xFF161321)
        VimSyntaxTheme.MONOKAI -> Color(0xFF19171C)
        VimSyntaxTheme.SOLARIZED -> Color(0xFF00212B)
    }
    val editorBorderColor = when (vimState.syntaxTheme) {
        VimSyntaxTheme.GEMSTONE -> QazBorder
        VimSyntaxTheme.DRACULA -> Color(0xFFBD93F9).copy(alpha = 0.45f)
        VimSyntaxTheme.MONOKAI -> Color(0xFFF92672).copy(alpha = 0.45f)
        VimSyntaxTheme.SOLARIZED -> Color(0xFF2AA198).copy(alpha = 0.45f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Unsaved Buffer Recovery Banner (Roadmap 335)
        if (!recoveredBannerPath.isNullOrBlank()) {
            Surface(
                color = QazAmber.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vim_recovery_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Unsaved snapshot: $recoveredBannerPath",
                        style = MaterialTheme.typography.labelSmall,
                        color = QazAmber,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onRestoreRecovery,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("vim_recovery_restore_btn"),
                    ) { Text("Restore") }
                    OutlinedButton(
                        onClick = onDismissRecovery,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("vim_recovery_dismiss_btn"),
                    ) { Text("Discard") }
                }
            }
        }

        // Multi-file Open Buffer Tabs (Roadmap 334)
        if (openBuffers.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("vim_buffer_tabs_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                openBuffers.forEachIndexed { idx, buf ->
                    val selected = idx == activeBufferIndex
                    Surface(
                        color = if (selected) QazCyan.copy(alpha = 0.2f) else QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { onSwitchBuffer(idx) }
                            .testTag("vim_buffer_tab_$idx"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = buf.fileName + if (buf.dirty) " [+]" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable { onCloseBuffer(idx) }
                                    .testTag("vim_buffer_tab_close_$idx"),
                            ) {
                                Text(
                                    text = "×",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = QazCoral,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Header Status Bar + Language Capability Badges (Roadmap 329-331, 350)
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = modeColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, modeColor),
                    ) {
                        Text(
                            text = vimState.mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = modeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("vim_mode_badge"),
                        )
                    }

                    if (isReadOnlyTier) {
                        Surface(
                            color = QazCoral.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazCoral.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "L1 READ-ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCoral,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("vim_readonly_badge"),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = vimState.relativePath + if (vimState.dirty) " [+]" else "",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${if (vimState.safUri != null) "Android SAF" else vimState.tier.shortTitle} · ${detectedLang.label} · L${vimState.cursorRow + 1}:${vimState.cursorCol + 1} · ${vimState.syntaxTheme.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    VimChipButton(":w", "vim_save_chip") { onExecuteCommand(":w") }
                    VimChipButton(":wq", "vim_save_quit_chip") { onExecuteCommand(":wq") }
                }

                if (adapterSpec != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("vim_language_badge_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        adapterSpec.badges.forEach { badge ->
                            Surface(
                                color = QazEmerald.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazEmerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = adapterSpec.runtimeEngineName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("vim_language_capability_label"),
                        )
                    }
                }
            }
        }

        // Modal Vim Action Strip + IDE Toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VimChipButton("Tree/Sym", "vim_explorer_toggle_btn") { showExplorerPanel = !showExplorerPanel }
            VimChipButton("Outline/Lint (${lintMarkers.size})", "vim_outline_toggle_btn") { showOutlineLintPanel = !showOutlineLintPanel }
            VimChipButton("LSP/DAP", "vim_toggle_lsp_dap_btn") { showLspDapDrawer = !showLspDapDrawer }
            VimChipButton(if (showSplitReference) "1-Pane" else "Split Ref", "vim_split_ref_btn") { showSplitReference = !showSplitReference }
            VimChipButton("ESC", "vim_esc_btn") { onTransform { VimEngine.exitToNormal(it) } }
            VimChipButton("i", "vim_insert_btn") { onTransform { VimEngine.enterInsert(it) } }
            VimChipButton("a", "vim_append_btn") { onTransform { VimEngine.enterInsert(it, appendAfter = true) } }
            VimChipButton("o", "vim_open_line_btn") { onTransform { VimEngine.enterInsert(it, openNewLineBelow = true) } }
            VimChipButton("v", "vim_visual_btn") { onTransform { VimEngine.enterVisual(it) } }
            VimChipButton("dd", "vim_dd_btn") { onTransform { VimEngine.deleteCurrentLine(it) } }
            VimChipButton("x", "vim_x_btn") { onTransform { VimEngine.deleteCharAtCursor(it) } }
            VimChipButton("yy", "vim_yy_btn") { onTransform { VimEngine.yankCurrentLine(it) } }
            VimChipButton("p", "vim_p_btn") { onTransform { VimEngine.pasteLineBelow(it) } }
            VimChipButton("u", "vim_undo_btn") { onTransform { VimEngine.undo(it) } }
            VimChipButton("Ctrl+R", "vim_redo_btn") { onTransform { VimEngine.redo(it) } }
            VimChipButton("gg", "vim_gg_btn") { onTransform { VimEngine.jumpTop(it) } }
            VimChipButton("G", "vim_G_btn") { onTransform { VimEngine.jumpBottom(it) } }
            VimChipButton("%", "vim_match_bracket_btn") { onTransform { VimEngine.jumpMatchingBracket(it) } }
            VimChipButton("Tab:${vimState.tabWidth}", "vim_tabwidth_btn") { onTransform { VimEngine.toggleTabWidth(it) } }
            VimChipButton("Theme: ${vimState.syntaxTheme.label}", "vim_theme_btn") { onTransform { VimEngine.cycleSyntaxTheme(it) } }
            VimChipButton("s/r", "vim_replace_toggle") { showReplaceBar = !showReplaceBar }
            VimChipButton(":cmd", "vim_colon_btn") { onTransform { VimEngine.enterCommand(it, ":") } }
            VimChipButton("/find", "vim_search_btn") { onTransform { VimEngine.enterCommand(it, "/") } }
        }

        // Collapsible Project File Tree + Local Symbol Search & Autocomplete Chips (Roadmap 332-333)
        if (showExplorerPanel) {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vim_explorer_panel"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = explorerFilter,
                        onValueChange = { explorerFilter = it },
                        placeholder = { Text("Filter workspace files or symbols", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vim_explorer_filter_input"),
                    )
                    val filteredFiles = workspaceFiles.filter { (t, path) ->
                        explorerFilter.isBlank() || path.contains(explorerFilter, ignoreCase = true) || t.shortTitle.contains(explorerFilter, ignoreCase = true)
                    }.take(8)
                    if (filteredFiles.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            filteredFiles.forEach { (t, path) ->
                                VimChipButton("[L${t.level}] ${path.substringAfterLast('/')}", "vim_tree_file_${path.hashCode()}") {
                                    onOpenWorkspaceFile(t, path)
                                }
                            }
                        }
                    }
                    val matchingSymbols = extractedSymbols.filter {
                        explorerFilter.isBlank() || it.contains(explorerFilter, ignoreCase = true)
                    }.take(12)
                    if (matchingSymbols.isNotEmpty()) {
                        Text(
                            text = "Symbols (tap to insert/jump):",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazEmerald,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            matchingSymbols.forEach { sym ->
                                VimChipButton(sym, "vim_symbol_chip_${sym.hashCode()}") {
                                    if (vimState.mode == VimMode.INSERT) {
                                        val clean = sym.removePrefix("# ")
                                        val curText = vimState.lines.joinToString("\n")
                                        onUpdateText(curText + clean)
                                    } else {
                                        onTransform { VimEngine.searchNext(it, sym.removePrefix("# ")) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Qphase 15: Collapsible Symbol Outline & Python/Code Lint Gutter Panel
        if (showOutlineLintPanel) {
            QazVimOutlineAndLintPanel(
                outline = symbolOutline,
                markers = lintMarkers,
                onJumpToLine = { lineNum ->
                    onTransform { VimEngine.jumpToLine(it, lineNum) }
                },
            )
        }

        // Wave 4/9 Interactive LSP Diagnostics, DAP Breakpoint/Step Debugger & Unified Diff Drawer
        if (showLspDapDrawer) {
            val lspLangId = when (detectedLang) {
                VimFileLanguage.PYTHON -> "python"
                VimFileLanguage.KOTLIN -> "kotlin"
                VimFileLanguage.CPP -> "cpp"
                VimFileLanguage.SHELL -> "shell"
                VimFileLanguage.JSON -> "json"
                else -> detectedLang.adapterId.lowercase()
            }
            QazVimLspDapDrawer(
                relativePath = vimState.relativePath.ifBlank { vimState.fileName },
                languageId = lspLangId,
                currentText = vimState.lines.joinToString("\n"),
                baselineText = diffBaselineText,
                cursorOneBasedLine = vimState.cursorRow + 1,
                readOnly = isReadOnlyTier,
                onJumpToLine = { lineNum ->
                    onTransform { VimEngine.jumpToLine(it, lineNum) }
                },
                onInsertSnippet = { snippet ->
                    if (!isReadOnlyTier) {
                        val cur = vimState.lines.joinToString("\n")
                        onUpdateText(if (cur.isEmpty()) snippet else "$cur\n$snippet")
                    }
                },
                onRevertToBaseline = {
                    if (!isReadOnlyTier) {
                        onUpdateText(diffBaselineText)
                    }
                },
                onResetBaseline = {
                    diffBaselineText = vimState.lines.joinToString("\n")
                },
                onDismiss = { showLspDapDrawer = false },
                workspaceRoot = workspaceRoot,
            )
        }

        // Inline Find & Replace Bar
        if (showReplaceBar) {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = replaceFindText,
                        onValueChange = { replaceFindText = it },
                        placeholder = { Text("Find", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vim_replace_find_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = replaceWithText,
                            onValueChange = { replaceWithText = it },
                            placeholder = { Text("Replace", fontSize = 12.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vim_replace_with_input"),
                        )
                        Button(
                            onClick = {
                                onTransform { VimEngine.substituteAll(it, replaceFindText, replaceWithText, global = true) }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("vim_replace_apply_btn"),
                        ) {
                            Text("All")
                        }
                    }
                }
            }
        }

        // Primary Editor Buffer + Optional Split Reference Pane (Roadmap 336)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = editorBgColor,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, editorBorderColor),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
            ) {
                if (vimState.mode == VimMode.INSERT) {
                    OutlinedTextField(
                        value = vimState.lines.joinToString("\n"),
                        onValueChange = onUpdateText,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .testTag("vim_insert_textfield"),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .testTag("vim_normal_buffer"),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        itemsIndexed(vimState.lines) { idx, line ->
                            val isCursorLine = idx == vimState.cursorRow
                            val bgColor = when {
                                isCursorLine && vimState.mode == VimMode.VISUAL -> QazViolet.copy(alpha = 0.25f)
                                isCursorLine -> QazCyan.copy(alpha = 0.14f)
                                else -> Color.Transparent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bgColor, RoundedCornerShape(6.dp))
                                    .clickable {
                                        onTransform { it.copy(cursorRow = idx, cursorCol = 0) }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (vimState.showLineNumbers) {
                                    QazVimGutterLintDot(
                                        severity = lintByLine[idx + 1]?.severity,
                                        modifier = Modifier.padding(end = 3.dp),
                                    )
                                    Text(
                                        text = (idx + 1).toString().padStart(3, ' '),
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                            color = if (isCursorLine) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.width(34.dp),
                                    )
                                }
                                Text(
                                    text = formatSyntaxHighlightedLine(
                                        line = line.ifEmpty { " " },
                                        language = detectedLang,
                                        enabled = syntaxHighlightEnabled,
                                        theme = vimState.syntaxTheme,
                                        defaultColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            if (showSplitReference) {
                val refCandidates = openBuffers.ifEmpty { listOf(vimState) }
                val safeIdx = splitRefIndex.coerceIn(0, (refCandidates.size - 1).coerceAtLeast(0))
                val refBuf = refCandidates[safeIdx]
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(0.75f)
                        .testTag("vim_split_reference_pane"),
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "REF: ${refBuf.fileName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazMagenta,
                                fontWeight = FontWeight.Bold,
                            )
                            if (refCandidates.size > 1) {
                                VimChipButton("Next", "vim_split_next_btn") {
                                    splitRefIndex = (safeIdx + 1) % refCandidates.size
                                }
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            itemsIndexed(refBuf.lines.take(80)) { idx, rLine ->
                                Text(
                                    text = "${idx + 1}: $rLine",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Vim Navigation Pad (h/j/k/l) in NORMAL/VISUAL mode
        if (vimState.mode == VimMode.NORMAL || vimState.mode == VimMode.VISUAL) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VimChipButton("h ←", "vim_h_btn") { onTransform { VimEngine.moveCursor(it, 0, -1) } }
                    VimChipButton("j ↓", "vim_j_btn") { onTransform { VimEngine.moveCursor(it, 1, 0) } }
                    VimChipButton("k ↑", "vim_k_btn") { onTransform { VimEngine.moveCursor(it, -1, 0) } }
                    VimChipButton("l →", "vim_l_btn") { onTransform { VimEngine.moveCursor(it, 0, 1) } }
                }
                Text(
                    text = vimState.statusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }

        // Command / Search Line
        if (vimState.mode == VimMode.COMMAND) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = vimState.commandInput,
                    onValueChange = { cmd -> onTransform { it.copy(commandInput = cmd) } },
                    placeholder = { Text(":w, :wq, :%s/a/b/g, :set ts=2, /search") },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        color = QazAmber,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onExecuteCommand(vimState.commandInput) }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vim_command_input"),
                )
                Button(
                    onClick = { onExecuteCommand(vimState.commandInput) },
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("vim_command_exec_btn"),
                ) {
                    Text("Exec")
                }
            }
        }
    }
}

private fun formatSyntaxHighlightedLine(
    line: String,
    language: VimFileLanguage,
    enabled: Boolean,
    theme: VimSyntaxTheme,
    defaultColor: Color,
): AnnotatedString {
    if (!enabled) return AnnotatedString(line)
    val commentColor: Color
    val keywordColor: Color
    val accentColor: Color
    val stringColor: Color
    when (theme) {
        VimSyntaxTheme.GEMSTONE -> {
            commentColor = QazEmerald
            keywordColor = QazMagenta
            accentColor = QazCyan
            stringColor = QazAmber
        }
        VimSyntaxTheme.DRACULA -> {
            commentColor = Color(0xFF6272A4)
            keywordColor = Color(0xFFFF79C6)
            accentColor = Color(0xFF8BE9FD)
            stringColor = Color(0xFFF1FA8C)
        }
        VimSyntaxTheme.MONOKAI -> {
            commentColor = Color(0xFF75715E)
            keywordColor = Color(0xFFF92672)
            accentColor = Color(0xFF66D9EF)
            stringColor = Color(0xFFE6DB74)
        }
        VimSyntaxTheme.SOLARIZED -> {
            commentColor = Color(0xFF586E75)
            keywordColor = Color(0xFF859900)
            accentColor = Color(0xFF2AA198)
            stringColor = Color(0xFFB58900)
        }
    }
    val trimmed = line.trimStart()
    if (trimmed.startsWith("#") && language != VimFileLanguage.MARKDOWN || trimmed.startsWith("//")) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = commentColor)) { append(line) }
        }
    }
    return buildAnnotatedString {
        when (language) {
            VimFileLanguage.MARKDOWN -> when {
                trimmed.startsWith("#") -> withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) { append(line) }
                trimmed.startsWith("-") || trimmed.startsWith("*") -> withStyle(SpanStyle(color = keywordColor)) { append(line) }
                else -> withStyle(SpanStyle(color = defaultColor)) { append(line) }
            }
            VimFileLanguage.JSON, VimFileLanguage.YAML -> {
                val colonIdx = line.indexOf(':')
                if (colonIdx > 0) {
                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold)) {
                        append(line.substring(0, colonIdx))
                    }
                    withStyle(SpanStyle(color = defaultColor)) { append(":") }
                    withStyle(SpanStyle(color = stringColor)) { append(line.substring(colonIdx + 1)) }
                } else {
                    withStyle(SpanStyle(color = defaultColor)) { append(line) }
                }
            }
            VimFileLanguage.XML -> {
                if (trimmed.startsWith("<")) {
                    withStyle(SpanStyle(color = accentColor)) { append(line) }
                } else {
                    withStyle(SpanStyle(color = defaultColor)) { append(line) }
                }
            }
            else -> {
                val keywords = setOf(
                    "fun", "val", "var", "class", "object", "interface", "def", "import", "from",
                    "return", "if", "elif", "else", "for", "while", "try", "except", "finally",
                    "struct", "int", "auto", "const", "std", "echo", "export", "local",
                )
                var i = 0
                while (i < line.length) {
                    val ch = line[i]
                    if (ch == '"' || ch == '\'') {
                        val q = ch
                        var end = i + 1
                        while (end < line.length && (line[end] != q || line[end - 1] == '\\')) end++
                        if (end < line.length) end++
                        withStyle(SpanStyle(color = stringColor)) { append(line.substring(i, end)) }
                        i = end
                    } else if (ch.isLetter() || ch == '_') {
                        var end = i + 1
                        while (end < line.length && (line[end].isLetterOrDigit() || line[end] == '_')) end++
                        val token = line.substring(i, end)
                        val color = if (token in keywords) keywordColor else defaultColor
                        val weight = if (token in keywords) FontWeight.SemiBold else FontWeight.Normal
                        withStyle(SpanStyle(color = color, fontWeight = weight)) { append(token) }
                        i = end
                    } else {
                        withStyle(SpanStyle(color = defaultColor)) { append(ch) }
                        i++
                    }
                }
            }
        }
    }
}

@Composable
private fun VimChipButton(
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, QazBorder),
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
