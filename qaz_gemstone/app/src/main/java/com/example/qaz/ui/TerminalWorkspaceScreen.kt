package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.engines.ProjectTaskPreset
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.QazShellProfile
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TerminalCursorStyle
import com.example.qaz.model.TerminalFontFamily
import com.example.qaz.model.TerminalSplitLayout
import com.example.qaz.terminal.AnsiTextParser
import com.example.qaz.terminal.CommandSafetyAssessment
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.terminal.QazProgrammerKeyboardState
import com.example.qaz.terminal.QazTerminalSessionLogger
import com.example.qaz.terminal.TerminalSafetyInspector
import com.example.qaz.viewmodel.TerminalTabUiState
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import com.example.qaz.engines.QazSpatialTerminalWorkspace
import com.example.qaz.engines.SpatialDirection
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.toComposeFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalWorkspaceScreen(
    tabs: List<TerminalTabUiState>,
    activeTabId: String,
    fontSizeSp: Int,
    onCreateTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onRestartTab: (String) -> Unit,
    onSwitchTier: (IsolationTier) -> Unit,
    onSendCommand: (String, String) -> Unit,
    onSendControl: (Int, String) -> Unit,
    onSendTabKey: (String) -> Unit,
    modifier: Modifier = Modifier,
    onCreateTabInTier: ((IsolationTier) -> Unit)? = null,
    workspacePersistedAtMs: Long = 0L,
    workspaceRestored: Boolean = false,
    compactKeyboard: Boolean = false,
    onToggleCompactKeyboard: () -> Unit = {},
    onExportTranscript: (String) -> Unit = {},
    colorTheme: TerminalColorTheme = TerminalColorTheme.NEON_DISTRICT,
    onSelectColorTheme: (TerminalColorTheme) -> Unit = {},
    onAdjustFontSize: (Int) -> Unit = {},
    onRenameTab: (String, String) -> Unit = { _, _ -> },
    splitLayout: TerminalSplitLayout = TerminalSplitLayout.SINGLE,
    onSelectSplitLayout: (TerminalSplitLayout) -> Unit = {},
    cursorStyle: TerminalCursorStyle = TerminalCursorStyle.BLOCK,
    onCycleCursorStyle: () -> Unit = {},
    lineNumbersEnabled: Boolean = false,
    onToggleLineNumbers: () -> Unit = {},
    broadcastMode: Boolean = false,
    onToggleBroadcastMode: () -> Unit = {},
    onSpawnProfileTab: (QazShellProfile) -> Unit = {},
    onAddBookmark: (String, Int) -> Unit = { _, _ -> },
    closedTabsCount: Int = 0,
    onRestoreClosedTab: () -> Unit = {},
    scrollbackCapLines: Int = 2_000,
    onSetScrollbackCap: (Int) -> Unit = {},
    customProgrammerKeysCsv: String = "|,/,\\,-,_,=,:,.,~,(,),[,],{,}",
    onSaveCustomProgrammerKeysCsv: (String) -> Unit = {},
    bridgeStatus: BridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
    x11Running: Boolean = false,
    allApps: List<DesktopAppEntity> = emptyList(),
    onRunTaskPreset: (ProjectTaskPreset) -> Unit = {},
    onExportTranscriptBody: ((String, String) -> Unit)? = null,
    onNotifyMessage: (String) -> Unit = {},
    lineSpacingExtraSp: Int = 2,
    highContrastMode: Boolean = false,
    oneHandedMode: Boolean = false,
    themeMode: com.example.qaz.model.TerminalThemeMode = colorTheme.themeMode,
    onSelectThemeMode: (com.example.qaz.model.TerminalThemeMode) -> Unit = { mode ->
        val nextTheme = if (mode == com.example.qaz.model.TerminalThemeMode.LIGHT) {
            TerminalColorTheme.DAYLIGHT_PAPER
        } else {
            TerminalColorTheme.NEON_DISTRICT
        }
        onSelectColorTheme(nextTheme)
    },
    fontFamily: TerminalFontFamily = TerminalFontFamily.JETBRAINS_MONO,
    onSelectFontFamily: (TerminalFontFamily) -> Unit = {},
    sessionLoggingEnabled: Boolean = true,
    onSetSessionLoggingEnabled: (Boolean) -> Unit = {},
    onExportSessionLog: (String) -> Unit = onExportTranscript,
    onClearSessionLog: (String) -> Unit = {},
) {
    CompositionLocalProvider(
        LocalTerminalLineSpacingExtraSp provides lineSpacingExtraSp.coerceIn(0, 8),
        LocalTerminalHighContrast provides highContrastMode,
        LocalTerminalFontFamily provides fontFamily,
    ) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val adaptiveOneHandedTopPad = if (!oneHandedMode) {
                0.dp
            } else {
                when {
                    maxHeight >= 600.dp -> 48.dp
                    maxHeight >= 520.dp -> 16.dp
                    else -> 0.dp
                }
            }
            TerminalWorkspaceScreenContent(
                tabs = tabs,
                activeTabId = activeTabId,
                fontSizeSp = fontSizeSp,
                onCreateTab = onCreateTab,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onRestartTab = onRestartTab,
                onSwitchTier = onSwitchTier,
                onSendCommand = onSendCommand,
                onSendControl = onSendControl,
                onSendTabKey = onSendTabKey,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = adaptiveOneHandedTopPad),
                onCreateTabInTier = onCreateTabInTier,
                workspacePersistedAtMs = workspacePersistedAtMs,
                workspaceRestored = workspaceRestored,
                compactKeyboard = compactKeyboard,
                onToggleCompactKeyboard = onToggleCompactKeyboard,
                onExportTranscript = onExportTranscript,
                colorTheme = colorTheme,
                onSelectColorTheme = onSelectColorTheme,
                onAdjustFontSize = onAdjustFontSize,
                onRenameTab = onRenameTab,
                splitLayout = splitLayout,
                onSelectSplitLayout = onSelectSplitLayout,
                cursorStyle = cursorStyle,
                onCycleCursorStyle = onCycleCursorStyle,
                lineNumbersEnabled = lineNumbersEnabled,
                onToggleLineNumbers = onToggleLineNumbers,
                broadcastMode = broadcastMode,
                onToggleBroadcastMode = onToggleBroadcastMode,
                onSpawnProfileTab = onSpawnProfileTab,
                onAddBookmark = onAddBookmark,
                closedTabsCount = closedTabsCount,
                onRestoreClosedTab = onRestoreClosedTab,
                scrollbackCapLines = scrollbackCapLines,
                onSetScrollbackCap = onSetScrollbackCap,
                customProgrammerKeysCsv = customProgrammerKeysCsv,
                onSaveCustomProgrammerKeysCsv = onSaveCustomProgrammerKeysCsv,
                bridgeStatus = bridgeStatus,
                x11Running = x11Running,
                allApps = allApps,
                onRunTaskPreset = onRunTaskPreset,
                onExportTranscriptBody = onExportTranscriptBody,
                onNotifyMessage = onNotifyMessage,
                compactViewportHeight = maxHeight < 520.dp,
                themeMode = themeMode,
                onSelectThemeMode = onSelectThemeMode,
                fontFamily = fontFamily,
                onSelectFontFamily = onSelectFontFamily,
                sessionLoggingEnabled = sessionLoggingEnabled,
                onSetSessionLoggingEnabled = onSetSessionLoggingEnabled,
                onExportSessionLog = onExportSessionLog,
                onClearSessionLog = onClearSessionLog,
            )
        }
    }
}

private val LocalTerminalLineSpacingExtraSp = compositionLocalOf { 2 }
private val LocalTerminalHighContrast = compositionLocalOf { false }
private val LocalTerminalFontFamily = compositionLocalOf { TerminalFontFamily.JETBRAINS_MONO }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TerminalWorkspaceScreenContent(
    tabs: List<TerminalTabUiState>,
    activeTabId: String,
    fontSizeSp: Int,
    onCreateTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onRestartTab: (String) -> Unit,
    onSwitchTier: (IsolationTier) -> Unit,
    onSendCommand: (String, String) -> Unit,
    onSendControl: (Int, String) -> Unit,
    onSendTabKey: (String) -> Unit,
    modifier: Modifier = Modifier,
    onCreateTabInTier: ((IsolationTier) -> Unit)? = null,
    workspacePersistedAtMs: Long = 0L,
    workspaceRestored: Boolean = false,
    compactKeyboard: Boolean = false,
    onToggleCompactKeyboard: () -> Unit = {},
    onExportTranscript: (String) -> Unit = {},
    colorTheme: TerminalColorTheme = TerminalColorTheme.NEON_DISTRICT,
    onSelectColorTheme: (TerminalColorTheme) -> Unit = {},
    onAdjustFontSize: (Int) -> Unit = {},
    onRenameTab: (String, String) -> Unit = { _, _ -> },
    splitLayout: TerminalSplitLayout = TerminalSplitLayout.SINGLE,
    onSelectSplitLayout: (TerminalSplitLayout) -> Unit = {},
    cursorStyle: TerminalCursorStyle = TerminalCursorStyle.BLOCK,
    onCycleCursorStyle: () -> Unit = {},
    lineNumbersEnabled: Boolean = false,
    onToggleLineNumbers: () -> Unit = {},
    broadcastMode: Boolean = false,
    onToggleBroadcastMode: () -> Unit = {},
    onSpawnProfileTab: (QazShellProfile) -> Unit = {},
    onAddBookmark: (String, Int) -> Unit = { _, _ -> },
    closedTabsCount: Int = 0,
    onRestoreClosedTab: () -> Unit = {},
    scrollbackCapLines: Int = 2_000,
    onSetScrollbackCap: (Int) -> Unit = {},
    customProgrammerKeysCsv: String = "|,/,\\,-,_,=,:,.,~,(,),[,],{,}",
    onSaveCustomProgrammerKeysCsv: (String) -> Unit = {},
    bridgeStatus: BridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
    x11Running: Boolean = false,
    allApps: List<DesktopAppEntity> = emptyList(),
    onRunTaskPreset: (ProjectTaskPreset) -> Unit = {},
    onExportTranscriptBody: ((String, String) -> Unit)? = null,
    onNotifyMessage: (String) -> Unit = {},
    compactViewportHeight: Boolean = false,
    themeMode: com.example.qaz.model.TerminalThemeMode = colorTheme.themeMode,
    onSelectThemeMode: (com.example.qaz.model.TerminalThemeMode) -> Unit = { mode ->
        val nextTheme = if (mode == com.example.qaz.model.TerminalThemeMode.LIGHT) {
            TerminalColorTheme.DAYLIGHT_PAPER
        } else {
            TerminalColorTheme.NEON_DISTRICT
        }
        onSelectColorTheme(nextTheme)
    },
    fontFamily: TerminalFontFamily = TerminalFontFamily.JETBRAINS_MONO,
    onSelectFontFamily: (TerminalFontFamily) -> Unit = {},
    sessionLoggingEnabled: Boolean = true,
    onSetSessionLoggingEnabled: (Boolean) -> Unit = {},
    onExportSessionLog: (String) -> Unit = onExportTranscript,
    onClearSessionLog: (String) -> Unit = {},
) {
    val activeTab = tabs.firstOrNull { it.sessionId == activeTabId } ?: tabs.firstOrNull()
    var commandText by rememberSaveable { mutableStateOf("") }
    var commandTfv by remember { mutableStateOf(TextFieldValue(commandText, TextRange(commandText.length))) }
    var effectiveSplitLayout by rememberSaveable { mutableStateOf(splitLayout) }
    var effectiveCursorStyle by rememberSaveable { mutableStateOf(cursorStyle) }
    var effectiveLineNumbers by rememberSaveable { mutableStateOf(lineNumbersEnabled) }
    var effectiveBroadcast by rememberSaveable { mutableStateOf(broadcastMode) }
    var effectiveHackerProKeyboard by rememberSaveable { mutableStateOf(compactKeyboard) }
    var spatialCanvasMode by rememberSaveable { mutableStateOf(false) }
    var imeInfoDialogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(splitLayout) { effectiveSplitLayout = splitLayout }
    LaunchedEffect(cursorStyle) { effectiveCursorStyle = cursorStyle }
    LaunchedEffect(lineNumbersEnabled) { effectiveLineNumbers = lineNumbersEnabled }
    LaunchedEffect(broadcastMode) { effectiveBroadcast = broadcastMode }
    LaunchedEffect(compactKeyboard) { effectiveHackerProKeyboard = compactKeyboard }

    var deckExpanded by rememberSaveable { mutableStateOf(true) }
    var customSymbolsExpanded by rememberSaveable { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchRegexEnabled by rememberSaveable { mutableStateOf(false) }
    var reverseSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var reverseSearchQuery by rememberSaveable { mutableStateOf("") }
    var paletteOpen by remember { mutableStateOf(false) }
    var renameDialogOpen by remember { mutableStateOf(false) }
    var exportPreviewOpen by remember { mutableStateOf(false) }
    var sessionLogDialogOpen by remember { mutableStateOf(false) }
    var keymapDialogOpen by remember { mutableStateOf(false) }
    var docsDialogOpen by remember { mutableStateOf(false) }
    var workbenchDialogOpen by remember { mutableStateOf(false) }
    var execSessionDialogOpen by remember { mutableStateOf(false) }
    var pendingPasteText by remember { mutableStateOf<String?>(null) }
    var pendingSafetyAssessment by remember { mutableStateOf<CommandSafetyAssessment?>(null) }
    var pendingSafetyCommand by remember { mutableStateOf("") }
    var pendingSafetySessionId by remember { mutableStateOf("") }
    var toolsDrawerExpanded by rememberSaveable { mutableStateOf(false) }
    var themeMenuExpanded by remember { mutableStateOf(false) }
    var fontMenuExpanded by remember { mutableStateOf(false) }
    var profileMenuExpanded by remember { mutableStateOf(false) }
    var historyCursor by rememberSaveable { mutableIntStateOf(-1) }
    var dragAccumPx by remember { mutableFloatStateOf(0f) }
    var programmerKeyboardState by remember { mutableStateOf(QazProgrammerKeyboardState()) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val currentView = LocalView.current
    val localContext = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val dismissNativeSoftKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        runCatching {
            val imm = localContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(currentView.windowToken, 0)
        }
    }

    val activateHackerProKeyboard: (Boolean) -> Unit = { enable ->
        val changed = effectiveHackerProKeyboard != enable
        effectiveHackerProKeyboard = enable
        if (enable) {
            deckExpanded = true
            dismissNativeSoftKeyboard()
        }
        if (changed) {
            onToggleCompactKeyboard()
        }
    }

    LaunchedEffect(effectiveHackerProKeyboard) {
        if (effectiveHackerProKeyboard) {
            dismissNativeSoftKeyboard()
        }
    }

    val setCommandInput: (String) -> Unit = { next ->
        commandText = next
        commandTfv = TextFieldValue(next, TextRange(next.length))
    }
    val moveCursorTo: (Int) -> Unit = { target ->
        val safe = target.coerceIn(0, commandTfv.text.length)
        commandTfv = commandTfv.copy(selection = TextRange(safe))
    }
    val insertAtCursor: (String) -> Unit = { snippet ->
        val cur = commandTfv.text
        val start = minOf(commandTfv.selection.start, commandTfv.selection.end).coerceIn(0, cur.length)
        val end = maxOf(commandTfv.selection.start, commandTfv.selection.end).coerceIn(0, cur.length)
        val next = cur.substring(0, start) + snippet + cur.substring(end)
        val isAutoPair = snippet in setOf("()", "[]", "{}", "\"\"", "''")
        val nextCursor = if (isAutoPair) start + 1 else start + snippet.length
        commandText = next
        commandTfv = TextFieldValue(next, TextRange(nextCursor))
    }
    val deleteAtCursor: () -> Unit = {
        val cur = commandTfv.text
        val start = minOf(commandTfv.selection.start, commandTfv.selection.end).coerceIn(0, cur.length)
        val end = maxOf(commandTfv.selection.start, commandTfv.selection.end).coerceIn(0, cur.length)
        if (start != end) {
            val next = cur.substring(0, start) + cur.substring(end)
            commandText = next
            commandTfv = TextFieldValue(next, TextRange(start))
        } else if (start > 0) {
            val next = cur.substring(0, start - 1) + cur.substring(start)
            commandText = next
            commandTfv = TextFieldValue(next, TextRange(start - 1))
        }
    }
    val deleteForwardAtCursor: () -> Unit = {
        val cur = commandTfv.text
        val start = minOf(commandTfv.selection.start, commandTfv.selection.end).coerceIn(0, cur.length)
        val end = maxOf(commandTfv.selection.start, commandTfv.selection.end).coerceIn(0, cur.length)
        if (start != end) {
            val next = cur.substring(0, start) + cur.substring(end)
            commandText = next
            commandTfv = TextFieldValue(next, TextRange(start))
        } else if (start < cur.length) {
            val next = cur.substring(0, start) + cur.substring(start + 1)
            commandText = next
            commandTfv = TextFieldValue(next, TextRange(start))
        }
    }
    val handleControlChord: (Int, String) -> Unit = { ascii, sid ->
        val cur = commandTfv.text
        val pos = commandTfv.selection.start.coerceIn(0, cur.length)
        when (ascii) {
            1 -> moveCursorTo(0) // Ctrl+A: Home
            5 -> moveCursorTo(cur.length) // Ctrl+E: End
            11 -> { // Ctrl+K: Kill to end of line
                val next = cur.substring(0, pos)
                commandText = next
                commandTfv = TextFieldValue(next, TextRange(pos))
            }
            21 -> { // Ctrl+U: Kill to start of line
                val next = cur.substring(pos)
                commandText = next
                commandTfv = TextFieldValue(next, TextRange(0))
            }
            23 -> { // Ctrl+W: Delete previous word
                val before = cur.substring(0, pos).trimEnd()
                val cutIdx = before.lastIndexOf(' ').let { if (it < 0) 0 else it + 1 }
                val next = cur.substring(0, cutIdx) + cur.substring(pos)
                commandText = next
                commandTfv = TextFieldValue(next, TextRange(cutIdx))
            }
            18 -> reverseSearchExpanded = !reverseSearchExpanded // Ctrl+R
            3 -> { // Ctrl+C: Interrupt & clear current prompt line
                setCommandInput("")
                onSendControl(3, sid)
            }
            12 -> { // Ctrl+L: Clear terminal
                onSendControl(12, sid)
            }
            else -> onSendControl(ascii, sid)
        }
    }
    val submitCommandGuarded: (String, String, Boolean) -> Unit = { rawCmd, sid, clearInput ->
        val assessment = TerminalSafetyInspector.inspectCommand(rawCmd)
        if (assessment.requiresConfirmation) {
            pendingSafetyAssessment = assessment
            pendingSafetyCommand = rawCmd
            pendingSafetySessionId = sid
        } else {
            onSendCommand(rawCmd, sid)
        }
        if (clearInput) {
            commandText = ""
            commandTfv = TextFieldValue("", TextRange.Zero)
            historyCursor = -1
        }
    }

    val autocompleteCatalog = remember { QazCommandRegistry.autocompleteCatalog() }
    val autocompleteMatches = remember(commandText, autocompleteCatalog) {
        val q = commandText.trim()
        if (q.isEmpty()) {
            emptyList()
        } else {
            autocompleteCatalog
                .filter { it.startsWith(q, ignoreCase = true) || it.contains(q, ignoreCase = true) }
                .take(7)
        }
    }

    val reverseHistoryMatches = remember(activeTab?.history, reverseSearchQuery) {
        val hist = activeTab?.history.orEmpty().reversed()
        val q = reverseSearchQuery.trim()
        if (q.isEmpty()) hist.take(6) else hist.filter { it.contains(q, ignoreCase = true) }.take(6)
    }

    val searchMatchingLines = remember(activeTab?.transcript, searchQuery, searchRegexEnabled) {
        val q = searchQuery.trim()
        val raw = AnsiTextParser.stripAnsi(activeTab?.transcript.orEmpty())
        if (q.isEmpty() || raw.isEmpty()) {
            emptyList()
        } else if (searchRegexEnabled) {
            val regex = runCatching { Regex(q, RegexOption.IGNORE_CASE) }.getOrNull()
            if (regex != null) raw.lines().filter { regex.containsMatchIn(it) }
            else raw.lines().filter { it.contains(q, ignoreCase = true) }
        } else {
            raw.lines().filter { it.contains(q, ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Tab Strip + Profile Launcher + New Tab + Restart
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = tab.sessionId == activeTab?.sessionId
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else QazSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else QazBorder,
                        ),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable { onSelectTab(tab.sessionId) }
                            .testTag("terminal_tab_${tab.sessionId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${tab.title} · L${tab.tier.level}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            if (selected) {
                                IconButton(
                                    onClick = { renameDialogOpen = true },
                                    modifier = Modifier.size(48.dp).testTag("terminal_rename_tab_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Rename ${tab.title}",
                                        tint = QazCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onCloseTab(tab.sessionId) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close ${tab.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { profileMenuExpanded = true },
                    modifier = Modifier.size(48.dp).testTag("terminal_profile_btn"),
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = "Open Profile Tab", tint = QazMagenta)
                }
                DropdownMenu(
                    expanded = profileMenuExpanded,
                    onDismissRequest = { profileMenuExpanded = false },
                ) {
                    QazShellProfile.entries.forEach { profile ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("${profile.title} · L${profile.tier.level}", fontWeight = FontWeight.Bold)
                                    Text(profile.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            },
                            onClick = {
                                profileMenuExpanded = false
                                onSpawnProfileTab(profile)
                            },
                            modifier = Modifier.testTag("terminal_profile_item_${profile.id}"),
                        )
                    }
                }
            }

            IconButton(
                onClick = onCreateTab,
                modifier = Modifier.size(48.dp).testTag("terminal_new_tab_button"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Terminal Tab", tint = QazCyan)
            }
            if (activeTab != null) {
                IconButton(
                    onClick = { onRestartTab(activeTab.sessionId) },
                    modifier = Modifier.size(48.dp).testTag("terminal_restart_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Restart PTY Session", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Single-Row Scrollable Shell Utility Action Bar (keeps terminal output height spacious on phones)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            IconButton(
                onClick = { paletteOpen = true },
                modifier = Modifier.size(48.dp).testTag("terminal_palette_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Open Command Palette", tint = QazCyan)
            }
            IconButton(
                onClick = { reverseSearchExpanded = !reverseSearchExpanded },
                modifier = Modifier.size(48.dp).testTag("terminal_reverse_search_btn"),
            ) {
                Icon(
                    Icons.Default.History,
                    contentDescription = "Reverse History Search (Ctrl+R)",
                    tint = if (reverseSearchExpanded) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { searchExpanded = !searchExpanded },
                modifier = Modifier.size(48.dp).testTag("terminal_search_toggle"),
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search Transcript",
                    tint = if (searchExpanded) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { toolsDrawerExpanded = !toolsDrawerExpanded },
                modifier = Modifier.size(48.dp).testTag("terminal_tools_drawer_toggle"),
            ) {
                Icon(
                    Icons.Default.Build,
                    contentDescription = "Toggle Terminal Tools Rail",
                    tint = if (toolsDrawerExpanded) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (tabs.size >= 2) {
                IconButton(
                    onClick = {
                        val next = when (effectiveSplitLayout) {
                            TerminalSplitLayout.SINGLE -> TerminalSplitLayout.SPLIT_HORIZONTAL
                            TerminalSplitLayout.SPLIT_HORIZONTAL -> TerminalSplitLayout.SPLIT_VERTICAL
                            TerminalSplitLayout.SPLIT_VERTICAL ->
                                if (tabs.size >= 3) TerminalSplitLayout.QUAD_GRID else TerminalSplitLayout.SINGLE
                            TerminalSplitLayout.QUAD_GRID -> TerminalSplitLayout.SINGLE
                        }
                        effectiveSplitLayout = next
                        onSelectSplitLayout(next)
                    },
                    modifier = Modifier.size(48.dp).testTag("terminal_split_toggle_button"),
                ) {
                    Icon(
                        Icons.Default.ViewColumn,
                        contentDescription = "Cycle Multiplex Split View",
                        tint = if (effectiveSplitLayout != TerminalSplitLayout.SINGLE) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (activeTab != null) {
                IconButton(
                    onClick = {
                        val lineCount = activeTab.transcript.lines().size
                        onAddBookmark(activeTab.sessionId, lineCount)
                    },
                    modifier = Modifier.size(48.dp).testTag("terminal_bookmark_btn"),
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Bookmark Output Line", tint = QazAmber)
                }
                IconButton(
                    onClick = { exportPreviewOpen = true },
                    modifier = Modifier.size(48.dp).testTag("terminal_export_btn"),
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = "Preview & Export Secrets-Safe Transcript", tint = QazEmerald)
                }
                IconButton(
                    onClick = { sessionLogDialogOpen = true },
                    modifier = Modifier.size(48.dp).testTag("terminal_session_log_btn"),
                ) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = "Session Input/Output Log File & Export",
                        tint = if (sessionLoggingEnabled) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        spatialCanvasMode = !spatialCanvasMode
                        if (spatialCanvasMode) deckExpanded = false
                    },
                    modifier = Modifier.size(48.dp).testTag("terminal_spatial_toggle_btn"),
                ) {
                    Icon(
                        Icons.Default.AccountTree,
                        contentDescription = "Toggle Spatial 2D Terminal Canvas",
                        tint = if (spatialCanvasMode) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        activateHackerProKeyboard(!effectiveHackerProKeyboard)
                    },
                    modifier = Modifier.size(48.dp).testTag("terminal_ime_toggle"),
                ) {
                    Icon(
                        Icons.Default.KeyboardHide,
                        contentDescription = "Toggle QAZ Hacker-Pro Keyboard / Suppress Native IME",
                        tint = if (effectiveHackerProKeyboard) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (closedTabsCount > 0) {
                IconButton(
                    onClick = onRestoreClosedTab,
                    modifier = Modifier.size(48.dp).testTag("terminal_restore_tab_btn"),
                ) {
                    Icon(Icons.Default.Restore, contentDescription = "Restore Closed Tab ($closedTabsCount)", tint = QazAmber)
                }
            }
            IconButton(
                onClick = { keymapDialogOpen = true },
                modifier = Modifier.testTag("terminal_keymap_btn"),
            ) {
                Icon(Icons.Default.Keyboard, contentDescription = "Keymap, Custom Deck & Scrollback", tint = QazCyan)
            }
            IconButton(
                onClick = { docsDialogOpen = true },
                modifier = Modifier.testTag("terminal_docs_btn"),
            ) {
                Icon(Icons.Default.School, contentDescription = "Offline Docs & Lessons", tint = QazEmerald)
            }
            IconButton(
                onClick = { workbenchDialogOpen = true },
                modifier = Modifier.testTag("terminal_workbench_btn"),
            ) {
                Icon(Icons.Default.DeveloperBoard, contentDescription = "Workbench Probe, Tasks & Source Mirror", tint = QazMagenta)
            }
            IconButton(
                onClick = { execSessionDialogOpen = true },
                modifier = Modifier.testTag("terminal_exec_sessions_btn"),
            ) {
                Icon(Icons.Default.AccountTree, contentDescription = "Execution Sessions & Terminal Backend Inspector", tint = QazAmber)
            }
        }

        // Sleek Cyberdeck Terminal Banner Header + Color Theme & Font Controls
        Surface(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(colorTheme.borderHex).copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_terminal_cyberdeck_banner),
                    contentDescription = "QAZ Cyberdeck Shell Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                if (colorTheme.isLightMode) {
                                    listOf(Color(0xECF7F9FC), Color(0xDCF0F4FA), Color(0xECE6ECF5))
                                } else {
                                    listOf(Color(0xD90A0D18), Color(0x990D1224), Color(0xCC0A0D18))
                                }
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val splitBadge = if (effectiveSplitLayout != TerminalSplitLayout.SINGLE) " · ${effectiveSplitLayout.label}" else ""
                        val broadcastBadge = if (effectiveBroadcast) " · BCAST" else ""
                        Text(
                            text = "QAZ CYBERDECK · ${activeTab?.tier?.shortTitle ?: "L2 Shell"}$splitBadge$broadcastBadge",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color(colorTheme.commandHex),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        val cwdLabel = activeTab?.workingDirectory?.takeIf { it.isNotBlank() }?.let { "~/$it" } ?: "~"
                        Text(
                            text = "/system/bin/sh (Not GNU Bash) · cwd=$cwdLabel · cur=${effectiveCursorStyle.glyph} · cap=${scrollbackCapLines}L",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                            color = Color(colorTheme.promptHex),
                            maxLines = 1,
                            modifier = Modifier.testTag("terminal_runtime_honesty_chip"),
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {

                    // Light / Dark Mode Theme Selector Pill
                    Surface(
                        color = Color(colorTheme.headerBgHex).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(colorTheme.borderHex).copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("terminal_theme_mode_selector"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val isDarkActive = themeMode == com.example.qaz.model.TerminalThemeMode.DARK && !colorTheme.isLightMode
                            val isLightActive = themeMode == com.example.qaz.model.TerminalThemeMode.LIGHT || colorTheme.isLightMode
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp))
                                    .background(
                                        if (isDarkActive) Color(colorTheme.accentHex).copy(alpha = 0.24f) else Color.Transparent
                                    )
                                    .clickable { onSelectThemeMode(com.example.qaz.model.TerminalThemeMode.DARK) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("terminal_theme_dark_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Dark",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDarkActive) Color(colorTheme.accentHex) else Color(colorTheme.defaultTextHex),
                                    fontWeight = if (isDarkActive) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp))
                                    .background(
                                        if (isLightActive) Color(colorTheme.accentHex).copy(alpha = 0.24f) else Color.Transparent
                                    )
                                    .clickable { onSelectThemeMode(com.example.qaz.model.TerminalThemeMode.LIGHT) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("terminal_theme_light_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Light",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLightActive) Color(colorTheme.accentHex) else Color(colorTheme.defaultTextHex),
                                    fontWeight = if (isLightActive) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }

                    // Inline Font Size A- / A+
                    Surface(
                        color = Color(colorTheme.headerBgHex).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(colorTheme.borderHex).copy(alpha = 0.5f)),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { onAdjustFontSize(-1) }
                            .testTag("terminal_font_dec"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                            Text("A-", style = MaterialTheme.typography.labelSmall, color = Color(colorTheme.defaultTextHex), fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        color = Color(colorTheme.headerBgHex).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(colorTheme.borderHex).copy(alpha = 0.5f)),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { onAdjustFontSize(+1) }
                            .testTag("terminal_font_inc"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                            Text("A+", style = MaterialTheme.typography.labelSmall, color = Color(colorTheme.defaultTextHex), fontWeight = FontWeight.Bold)
                        }
                    }

                    // Font Family Selector Pill + Dropdown
                    Box {
                        Surface(
                            color = Color(colorTheme.headerBgHex).copy(alpha = 0.9f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(colorTheme.borderHex).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { fontMenuExpanded = true }
                                .testTag("terminal_font_family_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TextFields,
                                    contentDescription = "Terminal Font Family",
                                    tint = Color(colorTheme.commandHex),
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${fontFamily.shortLabel} · ${fontSizeSp}sp",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily.toComposeFontFamily()),
                                    color = Color(colorTheme.commandHex),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = fontMenuExpanded,
                            onDismissRequest = { fontMenuExpanded = false },
                        ) {
                            TerminalFontFamily.entries.forEach { entry ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (entry == fontFamily) "${entry.label} ✓" else entry.label,
                                            fontFamily = entry.toComposeFontFamily(),
                                            fontWeight = if (entry == fontFamily) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        fontMenuExpanded = false
                                        onSelectFontFamily(entry)
                                    },
                                    modifier = Modifier.testTag("terminal_font_item_${entry.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    // Color Theme Picker Pill + Dropdown
                    Box {
                        Surface(
                            color = Color(colorTheme.headerBgHex).copy(alpha = 0.9f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(colorTheme.accentHex).copy(alpha = 0.7f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { themeMenuExpanded = true }
                                .testTag("terminal_theme_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Terminal Color Theme",
                                    tint = Color(colorTheme.accentHex),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = colorTheme.label.substringBefore(' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(colorTheme.accentHex),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = themeMenuExpanded,
                            onDismissRequest = { themeMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (!colorTheme.isLightMode) "Mode: Dark Mode ✓" else "Switch to Dark Mode",
                                        fontWeight = if (!colorTheme.isLightMode) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    themeMenuExpanded = false
                                    onSelectThemeMode(com.example.qaz.model.TerminalThemeMode.DARK)
                                },
                                modifier = Modifier.testTag("terminal_mode_item_dark"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (colorTheme.isLightMode) "Mode: Light Mode ✓" else "Switch to Light Mode",
                                        fontWeight = if (colorTheme.isLightMode) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    themeMenuExpanded = false
                                    onSelectThemeMode(com.example.qaz.model.TerminalThemeMode.LIGHT)
                                },
                                modifier = Modifier.testTag("terminal_mode_item_light"),
                            )
                            TerminalColorTheme.entries.forEach { entry ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(entry.backgroundHex)),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(entry.promptHex)),
                                            )
                                            Text(
                                                text = if (entry == colorTheme) "${entry.label} ✓" else entry.label,
                                                fontWeight = if (entry == colorTheme) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        }
                                    },
                                    onClick = {
                                        themeMenuExpanded = false
                                        onSelectColorTheme(entry)
                                    },
                                    modifier = Modifier.testTag("terminal_theme_item_${entry.name.lowercase()}"),
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        // Ctrl+R Reverse History Search Bar
        AnimatedVisibility(visible = reverseSearchExpanded) {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = reverseSearchQuery,
                        onValueChange = { reverseSearchQuery = it },
                        placeholder = { Text("(reverse-i-search) Filter command history...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("terminal_reverse_search_input"),
                    )
                    if (reverseHistoryMatches.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            reverseHistoryMatches.forEach { histCmd ->
                                Surface(
                                    color = QazAmber.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.45f)),
                                    modifier = Modifier.clickable {
                                        setCommandInput(histCmd)
                                        reverseSearchExpanded = false
                                    },
                                ) {
                                    Text(
                                        text = histCmd,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = QazAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Transcript Search Bar (Substring + Regex)
        AnimatedVisibility(visible = searchExpanded) {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    if (searchRegexEnabled) "Regex pattern (case-insensitive)..." else "Filter transcript lines...",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("terminal_search_input"),
                        )
                        Surface(
                            color = if (searchRegexEnabled) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (searchRegexEnabled) QazMagenta else QazBorder),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { searchRegexEnabled = !searchRegexEnabled }
                                .testTag("terminal_search_regex_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = ".*",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (searchRegexEnabled) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = "${searchMatchingLines.size} hit(s)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (searchMatchingLines.isNotEmpty()) QazEmerald else QazAmber,
                            modifier = Modifier.testTag("terminal_search_count"),
                        )
                    }
                    if (searchMatchingLines.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            searchMatchingLines.take(4).forEach { hit ->
                                Text(
                                    text = hit.trim().take(90),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = QazCyan,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Terminal Tools & Multiplex Rail
        if (activeTab != null) {
            AnimatedVisibility(visible = toolsDrawerExpanded) {
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("terminal_tools_drawer"),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Multiplex Layout · Session Controls · CLI Utilities",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazMagenta,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TerminalSplitLayout.entries.forEach { layout ->
                                val selected = effectiveSplitLayout == layout
                                ExtraKeyChip(
                                    label = layout.label,
                                    testTag = "terminal_layout_${layout.name.lowercase()}",
                                    selected = selected,
                                ) {
                                    effectiveSplitLayout = layout
                                    onSelectSplitLayout(layout)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ExtraKeyChip(
                                label = if (effectiveBroadcast) "Broadcast ON" else "Broadcast OFF",
                                testTag = "terminal_broadcast_toggle",
                                selected = effectiveBroadcast,
                            ) {
                                effectiveBroadcast = !effectiveBroadcast
                                onToggleBroadcastMode()
                            }
                            ExtraKeyChip(
                                label = "Cursor ${effectiveCursorStyle.glyph}",
                                testTag = "terminal_cursor_btn",
                            ) {
                                val next = when (effectiveCursorStyle) {
                                    TerminalCursorStyle.BLOCK -> TerminalCursorStyle.BEAM
                                    TerminalCursorStyle.BEAM -> TerminalCursorStyle.UNDERLINE
                                    TerminalCursorStyle.UNDERLINE -> TerminalCursorStyle.BLOCK
                                }
                                effectiveCursorStyle = next
                                onCycleCursorStyle()
                            }
                            ExtraKeyChip(
                                label = if (effectiveLineNumbers) "Lines ON" else "Lines OFF",
                                testTag = "terminal_linenum_btn",
                                selected = effectiveLineNumbers,
                            ) {
                                effectiveLineNumbers = !effectiveLineNumbers
                                onToggleLineNumbers()
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ExtraKeyChip("storage status", "tool_storage_status") { onSendCommand("storage status", activeTab.sessionId) }
                            ExtraKeyChip("mount", "tool_mount") { onSendCommand("mount", activeTab.sessionId) }
                            ExtraKeyChip("boot-chain", "tool_boot_chain") { onSendCommand("boot-chain --run", activeTab.sessionId) }
                            ExtraKeyChip("qaz-pkg check", "tool_pkg_check") { onSendCommand("qaz-pkg check", activeTab.sessionId) }
                            ExtraKeyChip("qaz-net", "tool_qaz_net") { onSendCommand("qaz-net", activeTab.sessionId) }
                            ExtraKeyChip("qaz-stat", "tool_qaz_stat") { onSendCommand("qaz-stat", activeTab.sessionId) }
                            ExtraKeyChip("ping localhost", "tool_qaz_ping") { onSendCommand("qaz-ping 127.0.0.1:11434", activeTab.sessionId) }
                            ExtraKeyChip("llm scan", "tool_llm_scan") { onSendCommand("qaz-llm scan", activeTab.sessionId) }
                            ExtraKeyChip("llm starter", "tool_llm_starter") { onSendCommand("qaz-llm starter", activeTab.sessionId) }
                            ExtraKeyChip("grep WORKFLOW", "tool_grep_workflow") { onSendCommand("grep WORKFLOW", activeTab.sessionId) }
                            ExtraKeyChip("py hello", "tool_py_hello") { onSendCommand("python notebooks/hello_container.py", activeTab.sessionId) }
                            ExtraKeyChip("qaz-rescue", "tool_qaz_rescue") { onSendCommand("qaz-rescue", activeTab.sessionId) }
                        }
                    }
                }
            }
        }

        // 4-Tier Workspace Manager (deferred on short split-screen heights to keep transcript spacious)
        if (activeTab != null && !compactViewportHeight) {
            WorkspaceManager(
                activeTier = activeTab.tier,
                onSelectTier = onSwitchTier,
                terminalTabs = tabs,
                initiallyExpanded = false,
                headerSummary = "${activeTab.engineLabel} · ${activeTab.statusLine}",
                onSpawnTabInTier = onCreateTabInTier,
                workspacePersistedAtMs = workspacePersistedAtMs,
                workspaceRestored = workspaceRestored,
            )
        }

        // Transcript Output Area (Multiplexed Single / Dual H / Dual V / Quad Grid)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val activeLayout = if (tabs.size < 2) TerminalSplitLayout.SINGLE else effectiveSplitLayout
            if (activeTab != null && spatialCanvasMode) {
                QazSpatialTerminalCanvasPanel(
                    activeTier = activeTab.tier,
                    onRunCommandOnActiveTab = { cmd ->
                        submitCommandGuarded(cmd, activeTab.sessionId, false)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (activeTab != null) {
                val otherTabs = tabs.filter { it.sessionId != activeTab.sessionId }
                val secondTab = otherTabs.getOrNull(0) ?: activeTab
                val thirdTab = otherTabs.getOrNull(1)
                val fourthTab = otherTabs.getOrNull(2)
                when (activeLayout) {
                    TerminalSplitLayout.SINGLE -> {
                        TerminalTranscriptPane(
                            tab = activeTab,
                            isFocused = true,
                            fontSizeSp = fontSizeSp,
                            colorTheme = colorTheme,
                            cursorStyle = effectiveCursorStyle,
                            lineNumbersEnabled = effectiveLineNumbers,
                            onFocusPane = { onSelectTab(activeTab.sessionId) },
                            onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                            onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", activeTab.sessionId) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    TerminalSplitLayout.SPLIT_HORIZONTAL -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TerminalTranscriptPane(
                                tab = activeTab,
                                isFocused = true,
                                fontSizeSp = fontSizeSp,
                                colorTheme = colorTheme,
                                cursorStyle = effectiveCursorStyle,
                                lineNumbersEnabled = effectiveLineNumbers,
                                onFocusPane = { onSelectTab(activeTab.sessionId) },
                                onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", activeTab.sessionId) },
                                modifier = Modifier.weight(1f).fillMaxSize(),
                            )
                            TerminalTranscriptPane(
                                tab = secondTab,
                                isFocused = secondTab.sessionId == activeTab.sessionId,
                                fontSizeSp = fontSizeSp,
                                colorTheme = colorTheme,
                                cursorStyle = effectiveCursorStyle,
                                lineNumbersEnabled = effectiveLineNumbers,
                                onFocusPane = { onSelectTab(secondTab.sessionId) },
                                onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", secondTab.sessionId) },
                                modifier = Modifier.weight(1f).fillMaxSize(),
                            )
                        }
                    }
                    TerminalSplitLayout.SPLIT_VERTICAL -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TerminalTranscriptPane(
                                tab = activeTab,
                                isFocused = true,
                                fontSizeSp = fontSizeSp,
                                colorTheme = colorTheme,
                                cursorStyle = effectiveCursorStyle,
                                lineNumbersEnabled = effectiveLineNumbers,
                                onFocusPane = { onSelectTab(activeTab.sessionId) },
                                onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", activeTab.sessionId) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                            TerminalTranscriptPane(
                                tab = secondTab,
                                isFocused = secondTab.sessionId == activeTab.sessionId,
                                fontSizeSp = fontSizeSp,
                                colorTheme = colorTheme,
                                cursorStyle = effectiveCursorStyle,
                                lineNumbersEnabled = effectiveLineNumbers,
                                onFocusPane = { onSelectTab(secondTab.sessionId) },
                                onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", secondTab.sessionId) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    }
                    TerminalSplitLayout.QUAD_GRID -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TerminalTranscriptPane(
                                    tab = activeTab,
                                    isFocused = true,
                                    fontSizeSp = fontSizeSp,
                                    colorTheme = colorTheme,
                                    cursorStyle = effectiveCursorStyle,
                                    lineNumbersEnabled = effectiveLineNumbers,
                                    onFocusPane = { onSelectTab(activeTab.sessionId) },
                                    onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                    onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", activeTab.sessionId) },
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                )
                                TerminalTranscriptPane(
                                    tab = secondTab,
                                    isFocused = false,
                                    fontSizeSp = fontSizeSp,
                                    colorTheme = colorTheme,
                                    cursorStyle = effectiveCursorStyle,
                                    lineNumbersEnabled = effectiveLineNumbers,
                                    onFocusPane = { onSelectTab(secondTab.sessionId) },
                                    onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                    onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", secondTab.sessionId) },
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                )
                            }
                            if (thirdTab != null) {
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TerminalTranscriptPane(
                                        tab = thirdTab,
                                        isFocused = false,
                                        fontSizeSp = fontSizeSp,
                                        colorTheme = colorTheme,
                                        cursorStyle = effectiveCursorStyle,
                                        lineNumbersEnabled = effectiveLineNumbers,
                                        onFocusPane = { onSelectTab(thirdTab.sessionId) },
                                        onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                        onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", thirdTab.sessionId) },
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                    )
                                    val bottomRight = fourthTab ?: thirdTab
                                    TerminalTranscriptPane(
                                        tab = bottomRight,
                                        isFocused = false,
                                        fontSizeSp = fontSizeSp,
                                        colorTheme = colorTheme,
                                        cursorStyle = effectiveCursorStyle,
                                        lineNumbersEnabled = effectiveLineNumbers,
                                        onFocusPane = { onSelectTab(bottomRight.sessionId) },
                                        onCopyOutput = { clipboard.setText(AnnotatedString(it)) },
                                        onRunLinkProbe = { url -> onSendCommand("qaz-curl $url", bottomRight.sessionId) },
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Command Autocomplete Chips
        if (autocompleteMatches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("terminal_autocomplete_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                autocompleteMatches.forEach { suggestion ->
                    Surface(
                        color = QazCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { setCommandInput(suggestion) },
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Collapsible Programmer / Hacker Key Deck + Full Built-In QAZ Hacker-Pro Keyboard
        if (activeTab != null) {
            // Clear Mode Switcher Pill Row: Hacker-Pro KB (zero-permission in-app) vs System KB (Gboard) + Spatial Canvas + IME Info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExtraKeyChip(
                    label = if (effectiveHackerProKeyboard) "Hacker-Pro KB*" else "Hacker-Pro KB",
                    testTag = "terminal_hacker_pro_mode_chip",
                    selected = effectiveHackerProKeyboard,
                ) {
                    activateHackerProKeyboard(true)
                }
                ExtraKeyChip(
                    label = if (!effectiveHackerProKeyboard) "System KB*" else "System KB",
                    testTag = "terminal_restore_ime_chip",
                    selected = !effectiveHackerProKeyboard,
                ) {
                    activateHackerProKeyboard(false)
                }
                ExtraKeyChip(
                    label = if (spatialCanvasMode) "Spatial 2D*" else "Spatial 2D",
                    testTag = "terminal_spatial_mode_chip",
                    selected = spatialCanvasMode,
                ) {
                    val nextSpatial = !spatialCanvasMode
                    spatialCanvasMode = nextSpatial
                    if (nextSpatial) {
                        // The spatial canvas needs the transcript area; collapse the key deck on entry.
                        deckExpanded = false
                    }
                }
                if (effectiveHackerProKeyboard) {
                    ExtraKeyChip(
                        label = if (deckExpanded) "Hide Keys" else "Show Keys",
                        testTag = "terminal_deck_toggle",
                        selected = deckExpanded,
                    ) {
                        deckExpanded = !deckExpanded
                    }
                }
                ExtraKeyChip(
                    label = "IME Info",
                    testTag = "terminal_ime_info_chip",
                    selected = false,
                ) {
                    imeInfoDialogOpen = true
                }
            }

            if (effectiveHackerProKeyboard) {
                // Live interactive command line bar + QAZ Hacker-Pro Keyboard (suppresses native Gboard with zero permissions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = QazSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, QazCyan.copy(alpha = 0.78f)),
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .clickable {
                                deckExpanded = true
                                dismissNativeSoftKeyboard()
                            }
                            .testTag("terminal_qaz_kbd_preview"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val cursorPos = commandTfv.selection.start.coerceIn(0, commandTfv.text.length)
                            val before = commandTfv.text.substring(0, cursorPos)
                            val after = commandTfv.text.substring(cursorPos)
                            Text(
                                text = "$ $before▌$after",
                                style = TextStyle(
                                    fontFamily = fontFamily.toComposeFontFamily(),
                                    fontSize = 13.sp,
                                    color = if (commandTfv.text.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else QazCyan,
                                ),
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text.orEmpty()
                                    if (clip.isNotEmpty()) {
                                        if (TerminalSafetyInspector.isMultilinePaste(clip)) {
                                            pendingPasteText = clip
                                        } else {
                                            insertAtCursor(clip)
                                        }
                                    }
                                },
                                modifier = Modifier.size(48.dp).testTag("terminal_hacker_paste_btn"),
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Paste into prompt", tint = QazCyan, modifier = Modifier.size(18.dp))
                            }
                            if (commandTfv.text.isNotEmpty()) {
                                IconButton(
                                    onClick = { setCommandInput("") },
                                    modifier = Modifier.size(48.dp).testTag("terminal_hacker_clear_btn"),
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear prompt", tint = QazAmber, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            submitCommandGuarded(commandTfv.text, activeTab.sessionId, true)
                        },
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("terminal_send_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run Command")
                    }
                }
                AnimatedVisibility(visible = deckExpanded) {
                    QazProgrammerKeyboardDeck(
                        state = programmerKeyboardState,
                        onStateChange = { programmerKeyboardState = it },
                        hasAutocompleteMatch = autocompleteMatches.isNotEmpty(),
                        onAutocompleteOrTab = {
                            val match = autocompleteMatches.firstOrNull()
                            if (match != null && commandText.trim() != match.trim()) {
                                setCommandInput(match)
                            } else {
                                onSendTabKey(activeTab.sessionId)
                            }
                        },
                        onInsertText = { text -> insertAtCursor(text) },
                        onBackspace = { deleteAtCursor() },
                        onForwardDelete = { deleteForwardAtCursor() },
                        onEnter = { submitCommandGuarded(commandTfv.text, activeTab.sessionId, true) },
                        onSendControlChar = { ascii, _ -> handleControlChord(ascii, activeTab.sessionId) },
                        onSendVtEscape = { seq, label ->
                            when (seq) {
                                "\u001B[A" -> {
                                    val history = activeTab.history
                                    if (history.isNotEmpty()) {
                                        val nextIdx = if (historyCursor <= 0) history.lastIndex else historyCursor - 1
                                        historyCursor = nextIdx
                                        setCommandInput(history[nextIdx])
                                    }
                                }
                                "\u001B[B" -> {
                                    val history = activeTab.history
                                    if (history.isNotEmpty() && historyCursor in 0 until history.lastIndex) {
                                        val nextIdx = historyCursor + 1
                                        historyCursor = nextIdx
                                        setCommandInput(history[nextIdx])
                                    } else {
                                        historyCursor = -1
                                        setCommandInput("")
                                    }
                                }
                                "\u001B[D" -> moveCursorTo(commandTfv.selection.start - 1)
                                "\u001B[C" -> moveCursorTo(commandTfv.selection.start + 1)
                                "\u001B[H" -> moveCursorTo(0)
                                "\u001B[F" -> moveCursorTo(commandTfv.text.length)
                                "\u001B[3~" -> deleteForwardAtCursor()
                                "\u001Bh" -> {
                                    spatialCanvasMode = true
                                    QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.LEFT)
                                }
                                "\u001Bj" -> {
                                    spatialCanvasMode = true
                                    QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.DOWN)
                                }
                                "\u001Bk" -> {
                                    spatialCanvasMode = true
                                    QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.UP)
                                }
                                "\u001Bl" -> {
                                    spatialCanvasMode = true
                                    QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.RIGHT)
                                }
                                "\u001B" -> onSendControl(27, activeTab.sessionId)
                                else -> onNotifyMessage("Sent $label")
                            }
                        },
                        onCursorLeft = { moveCursorTo(commandTfv.selection.start - 1) },
                        onCursorRight = { moveCursorTo(commandTfv.selection.start + 1) },
                        onCursorHome = { moveCursorTo(0) },
                        onCursorEnd = { moveCursorTo(commandTfv.text.length) },
                        onCursorScrubSteps = { steps -> moveCursorTo(commandTfv.selection.start + steps) },
                        onRunQuickCommand = { cmd -> submitCommandGuarded(cmd, activeTab.sessionId, false) },
                        compactHeight = compactViewportHeight,
                    )
                }
            } else {
                AnimatedVisibility(visible = deckExpanded) {
                    val customSymbols = remember(customProgrammerKeysCsv) {
                        customProgrammerKeysCsv
                            .split(',')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct()
                            .ifEmpty { listOf("|", "/", "-", "~", "$", "(", ")", "{", "}") }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ExtraKeyChip("QAZ Kbd", "key_qaz_kbd_open", selected = false) {
                                activateHackerProKeyboard(true)
                            }
                            ExtraKeyChip("| spawn", "key_pipe_spawn_strip") { insertAtCursor(" | spawn ") }
                            ExtraKeyChip("ESC", "key_esc") { onSendControl(27, activeTab.sessionId) }
                            ExtraKeyChip("TAB", "key_tab") {
                                val match = autocompleteMatches.firstOrNull()
                                if (match != null && commandText.trim() != match.trim()) {
                                    setCommandInput(match)
                                } else {
                                    onSendTabKey(activeTab.sessionId)
                                }
                            }
                            ExtraKeyChip("CTRL+C", "key_ctrl_c") { onSendControl(3, activeTab.sessionId) }
                            ExtraKeyChip("CTRL+D", "key_ctrl_d") { onSendControl(4, activeTab.sessionId) }
                            ExtraKeyChip(if (customSymbolsExpanded) "Syms*" else "Syms", "key_syms_toggle", selected = customSymbolsExpanded) {
                                customSymbolsExpanded = !customSymbolsExpanded
                            }
                            ExtraKeyChip("←", "key_cursor_left") { moveCursorTo(commandTfv.selection.start - 1) }
                            ExtraKeyChip("→", "key_cursor_right") { moveCursorTo(commandTfv.selection.start + 1) }
                            ExtraKeyChip("HOME", "key_cursor_home") { moveCursorTo(0) }
                            ExtraKeyChip("END", "key_cursor_end") { moveCursorTo(commandTfv.text.length) }
                            ExtraKeyChip("help", "key_help") { submitCommandGuarded("help", activeTab.sessionId, false) }
                            ExtraKeyChip("qaz-probe", "key_qaz_probe") { submitCommandGuarded("qaz-probe", activeTab.sessionId, false) }
                            ExtraKeyChip("qaz-pkg", "key_qaz_pkg") { submitCommandGuarded("qaz-pkg list", activeTab.sessionId, false) }
                            ExtraKeyChip("qaz-llm", "key_qaz_llm") { submitCommandGuarded("qaz-llm", activeTab.sessionId, false) }
                            ExtraKeyChip("VIM", "key_vim") { submitCommandGuarded("vim notes/WORKFLOW.md", activeTab.sessionId, false) }
                            ExtraKeyChip("CLR", "key_clear") { submitCommandGuarded("clear", activeTab.sessionId, false) }
                        }
                        if (customSymbolsExpanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("terminal_hacker_symbols_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = QazCyan.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .pointerInput(commandText) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { dragAccumPx = 0f },
                                                onHorizontalDrag = { _, dragAmount ->
                                                    dragAccumPx += dragAmount
                                                    val steps = (dragAccumPx / 18f).toInt()
                                                    if (steps != 0) {
                                                        moveCursorTo(commandTfv.selection.start + steps)
                                                        dragAccumPx -= steps * 18f
                                                    }
                                                },
                                            )
                                        }
                                        .testTag("terminal_cursor_pad"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                        Text("⇄ Trackpad", style = MaterialTheme.typography.labelSmall, color = QazCyan, fontWeight = FontWeight.Bold)
                                    }
                                }
                                customSymbols.forEachIndexed { idx, tok ->
                                    ExtraKeyChip(tok, "key_sym_${idx}_$tok") {
                                        insertAtCursor(tok)
                                    }
                                }
                            }
                        }
                    }
                }

                // Native IME Command Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = {
                            val history = activeTab.history
                            if (history.isNotEmpty()) {
                                val nextIdx = if (historyCursor <= 0) history.lastIndex else historyCursor - 1
                                historyCursor = nextIdx
                                setCommandInput(history[nextIdx])
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("terminal_history_button"),
                    ) {
                        Icon(Icons.Default.History, contentDescription = "Recall Previous Command", tint = MaterialTheme.colorScheme.primary)
                    }

                    OutlinedTextField(
                        value = commandTfv,
                        onValueChange = { nextTfv ->
                            if (TerminalSafetyInspector.isMultilinePaste(nextTfv.text)) {
                                pendingPasteText = nextTfv.text
                            } else {
                                commandTfv = nextTfv
                                commandText = nextTfv.text
                            }
                        },
                        placeholder = {
                            Text(
                                text = stringResource(id = R.string.terminal_default_hint),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = fontFamily.toComposeFontFamily(),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                submitCommandGuarded(commandTfv.text, activeTab.sessionId, true)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when {
                                    ev.isCtrlPressed && ev.key == Key.T -> {
                                        onCreateTab()
                                        true
                                    }
                                    ev.isCtrlPressed && ev.key == Key.W -> {
                                        onCloseTab(activeTab.sessionId)
                                        true
                                    }
                                    ev.isCtrlPressed && ev.key == Key.F -> {
                                        searchExpanded = !searchExpanded
                                        true
                                    }
                                    ev.isCtrlPressed && ev.key == Key.R -> {
                                        reverseSearchExpanded = !reverseSearchExpanded
                                        true
                                    }
                                    ev.isCtrlPressed && ev.key == Key.B -> {
                                        effectiveBroadcast = !effectiveBroadcast
                                        onToggleBroadcastMode()
                                        true
                                    }
                                    ev.key == Key.DirectionUp -> {
                                        val history = activeTab.history
                                        if (history.isNotEmpty()) {
                                            val nextIdx = if (historyCursor <= 0) history.lastIndex else historyCursor - 1
                                            historyCursor = nextIdx
                                            setCommandInput(history[nextIdx])
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    ev.key == Key.DirectionDown -> {
                                        val history = activeTab.history
                                        if (history.isNotEmpty() && historyCursor in 0 until history.lastIndex) {
                                            val nextIdx = historyCursor + 1
                                            historyCursor = nextIdx
                                            setCommandInput(history[nextIdx])
                                        } else {
                                            historyCursor = -1
                                            setCommandInput("")
                                        }
                                        true
                                    }
                                    ev.isAltPressed && ev.key == Key.H -> {
                                        spatialCanvasMode = true
                                        QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.LEFT)
                                        true
                                    }
                                    ev.isAltPressed && ev.key == Key.J -> {
                                        spatialCanvasMode = true
                                        QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.DOWN)
                                        true
                                    }
                                    ev.isAltPressed && ev.key == Key.K -> {
                                        spatialCanvasMode = true
                                        QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.UP)
                                        true
                                    }
                                    ev.isAltPressed && ev.key == Key.L -> {
                                        spatialCanvasMode = true
                                        QazSpatialTerminalWorkspace.controller.jumpDirection(SpatialDirection.RIGHT)
                                        true
                                    }
                                    else -> false
                                }
                            }
                            .testTag("terminal_command_input"),
                    )

                    Button(
                        onClick = {
                            submitCommandGuarded(commandTfv.text, activeTab.sessionId, true)
                        },
                        modifier = Modifier.height(52.dp).testTag("terminal_send_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run Command")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run")
                    }
                }
            }
        }
    }

    if (paletteOpen && activeTab != null) {
        TerminalCommandPaletteDialog(
            onInsertCommand = { setCommandInput(it) },
            onRunCommand = { submitCommandGuarded(it, activeTab.sessionId, false) },
            onDismiss = { paletteOpen = false },
        )
    }

    if (renameDialogOpen && activeTab != null) {
        TerminalRenameTabDialog(
            initialTitle = activeTab.title,
            onConfirm = { newTitle -> onRenameTab(activeTab.sessionId, newTitle) },
            onDismiss = { renameDialogOpen = false },
        )
    }

    if (exportPreviewOpen && activeTab != null) {
        TerminalSecretsExportPreviewDialog(
            rawTranscript = activeTab.transcript,
            onConfirmExport = { chosenText ->
                val handler = onExportTranscriptBody
                if (handler != null) {
                    handler(activeTab.sessionId, chosenText)
                } else {
                    onExportTranscript(activeTab.sessionId)
                }
            },
            onDismiss = { exportPreviewOpen = false },
        )
    }

    if (sessionLogDialogOpen && activeTab != null) {
        TerminalSessionLogDialog(
            tab = activeTab,
            loggingEnabled = sessionLoggingEnabled,
            onSetLoggingEnabled = onSetSessionLoggingEnabled,
            onExportLog = {
                onExportSessionLog(activeTab.sessionId)
                sessionLogDialogOpen = false
            },
            onClearLog = {
                onClearSessionLog(activeTab.sessionId)
            },
            onCopyLog = { logText ->
                clipboard.setText(AnnotatedString(logText))
                onNotifyMessage("Copied session log to clipboard")
            },
            onDismiss = { sessionLogDialogOpen = false },
        )
    }

    if (keymapDialogOpen) {
        TerminalKeymapAndDeckDialog(
            currentKeysCsv = customProgrammerKeysCsv,
            scrollbackCapLines = scrollbackCapLines,
            onSaveKeysCsv = onSaveCustomProgrammerKeysCsv,
            onCycleScrollbackCap = onSetScrollbackCap,
            onDismiss = { keymapDialogOpen = false },
        )
    }

    if (docsDialogOpen && activeTab != null) {
        TerminalOfflineDocsAndLessonsDialog(
            onRunExampleCommand = { cmd -> submitCommandGuarded(cmd, activeTab.sessionId, false) },
            onDismiss = { docsDialogOpen = false },
        )
    }

    if (workbenchDialogOpen) {
        WorkbenchDiagnosticsAndMirrorDialog(
            ptyCount = tabs.size,
            bridgeStatus = bridgeStatus,
            x11Running = x11Running,
            allApps = allApps,
            onRunTaskPreset = onRunTaskPreset,
            onExportPatchNotice = onNotifyMessage,
            onDismiss = { workbenchDialogOpen = false },
        )
    }

    if (execSessionDialogOpen) {
        QazExecutionSessionInspectorDialog(
            onDismiss = { execSessionDialogOpen = false },
        )
    }

    val pasted = pendingPasteText
    if (pasted != null && activeTab != null) {
        TerminalMultilinePasteDialog(
            pastedText = pasted,
            onPasteLines = { safeJoined -> setCommandInput(safeJoined) },
            onDismiss = { pendingPasteText = null },
        )
    }

    val safety = pendingSafetyAssessment
    if (safety != null) {
        TerminalSafetyConfirmDialog(
            assessment = safety,
            onConfirmRun = {
                val sid = pendingSafetySessionId.ifBlank { activeTab?.sessionId.orEmpty() }
                if (sid.isNotBlank() && pendingSafetyCommand.isNotBlank()) {
                    onSendCommand(pendingSafetyCommand, sid)
                }
                pendingSafetyCommand = ""
                pendingSafetySessionId = ""
            },
            onDismiss = {
                pendingSafetyAssessment = null
                pendingSafetyCommand = ""
                pendingSafetySessionId = ""
            },
        )
    }

    if (imeInfoDialogOpen) {
        AlertDialog(
            onDismissRequest = { imeInfoDialogOpen = false },
            modifier = Modifier.testTag("terminal_ime_info_dialog"),
            title = {
                Text(
                    text = "QAZ Hacker-Pro Keyboard Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = QazCyan,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "No extra Android permissions are required to use QAZ Hacker-Pro Keyboard inside QAZ Terminal.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "• Tap 'Hacker-Pro KB' in the terminal bar to switch immediately from the native system keyboard to QAZ's built-in 5-layer programmer deck (QWERTY, Symbols, Nav/Fn, Ctrl/Alt/Shift/Fn chords, | spawn, cursor scrubber, and macros).\n• Native soft keyboards are automatically dismissed while Hacker-Pro KB is active.\n• Tap 'System KB' anytime to switch back to your device keyboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        imeInfoDialogOpen = false
                        activateHackerProKeyboard(true)
                    },
                    modifier = Modifier.testTag("terminal_ime_activate_hacker_btn"),
                ) {
                    Text("Use Hacker-Pro KB")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        imeInfoDialogOpen = false
                        runCatching {
                            localContext.startActivity(
                                Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }.onFailure {
                            onNotifyMessage("Device keyboard settings unavailable on this form factor")
                        }
                    },
                    modifier = Modifier.testTag("terminal_ime_open_settings_btn"),
                ) {
                    Text("Android Keyboard Settings")
                }
            },
        )
    }
}

@Composable
private fun TerminalTranscriptPane(
    tab: TerminalTabUiState,
    isFocused: Boolean,
    fontSizeSp: Int,
    colorTheme: TerminalColorTheme,
    cursorStyle: TerminalCursorStyle,
    lineNumbersEnabled: Boolean,
    onFocusPane: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onRunLinkProbe: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(tab.transcript.length) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val lineSpacingExtraSp = LocalTerminalLineSpacingExtraSp.current
    val highContrast = LocalTerminalHighContrast.current
    val defaultColor = if (highContrast) Color(0xFFFFFFFF) else Color(colorTheme.defaultTextHex)
    val rawText = tab.transcript.ifBlank { "Starting ${tab.engineLabel}..." }
    val displaySource = remember(rawText, lineNumbersEnabled) {
        if (!lineNumbersEnabled) {
            rawText
        } else {
            val lines = rawText.split('\n')
            val width = lines.size.toString().length.coerceAtLeast(2)
            lines.mapIndexed { idx, line -> "${(idx + 1).toString().padStart(width)} │ $line" }.joinToString("\n")
        }
    }
    val coloredTranscript = remember(displaySource, defaultColor, colorTheme) {
        AnsiTextParser.parseToAnnotatedString(displaySource, defaultColor, colorTheme)
    }
    val extractedLinks = remember(rawText) { AnsiTextParser.extractLinks(rawText) }

    Surface(
        color = if (highContrast) Color(0xFF000000) else Color(colorTheme.backgroundHex),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isFocused || highContrast) 2.dp else 1.dp,
            color = if (highContrast) QazCyan else if (isFocused) Color(colorTheme.borderHex).copy(alpha = 0.85f) else Color(colorTheme.borderHex).copy(alpha = 0.35f),
        ),
        modifier = modifier
            .clickable { onFocusPane() }
            .testTag("terminal_pane_${colorTheme.name.lowercase()}"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(colorTheme.headerBgHex).copy(alpha = 0.88f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val bookmarkNote = if (tab.bookmarks.isNotEmpty()) " · ★${tab.bookmarks.size}" else ""
                Text(
                    text = "${tab.title} · ${tab.tier.shortTitle} · ${colorTheme.label}$bookmarkNote",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(colorTheme.commandHex),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val exitOk = tab.lastExitCode == 0
                    Text(
                        text = if (exitOk) "OK" else "EXIT ${tab.lastExitCode}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                        color = if (exitOk) QazEmerald else QazCoral,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Output",
                        tint = Color(colorTheme.promptHex),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onCopyOutput(AnsiTextParser.stripAnsi(rawText)) }
                            .testTag("terminal_copy_output_${tab.sessionId}"),
                    )
                }
            }
            if (extractedLinks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .background(Color(colorTheme.headerBgHex).copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    extractedLinks.forEach { url ->
                        Surface(
                            color = QazCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { onRunLinkProbe(url) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = QazCyan, modifier = Modifier.size(12.dp))
                                Text(
                                    text = url.take(36),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                    color = QazCyan,
                                )
                            }
                        }
                    }
                }
            }
            SelectionContainer(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val activeFontFamily = LocalTerminalFontFamily.current.toComposeFontFamily()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = coloredTranscript,
                        style = TextStyle(
                            fontFamily = activeFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp + 3 + lineSpacingExtraSp).sp,
                        ),
                        modifier = Modifier.testTag("terminal_transcript_${tab.sessionId}"),
                    )
                    Text(
                        text = "qaz:L${tab.tier.level}> ${cursorStyle.glyph}",
                        style = TextStyle(
                            fontFamily = activeFontFamily,
                            fontSize = fontSizeSp.sp,
                            color = Color(colorTheme.promptHex),
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TerminalSessionLogDialog(
    tab: TerminalTabUiState,
    loggingEnabled: Boolean,
    onSetLoggingEnabled: (Boolean) -> Unit,
    onExportLog: () -> Unit,
    onClearLog: () -> Unit,
    onCopyLog: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var refreshNonce by remember { mutableIntStateOf(0) }
    val metadata = remember(tab.sessionId, tab.transcript.length, refreshNonce) {
        QazTerminalSessionLogger.getSessionMetadata(
            context = context,
            sessionId = tab.sessionId,
            tabTitle = tab.title,
            tier = tab.tier,
        )
    }
    val logContent = remember(tab.sessionId, tab.transcript.length, refreshNonce) {
        val recorded = QazTerminalSessionLogger.readSessionLog(
            context = context,
            sessionId = tab.sessionId,
            maxChars = 16_000,
        )
        if (recorded.isNotBlank()) {
            recorded
        } else {
            buildString {
                appendLine("# QAZ Terminal Session Log (${tab.title} · L${tab.tier.level})")
                if (tab.history.isNotEmpty()) {
                    appendLine("# Command History (${tab.history.size}):")
                    tab.history.forEachIndexed { idx, cmd ->
                        appendLine("  ${idx + 1}. [INPUT] $ $cmd")
                    }
                    appendLine()
                }
                appendLine("# Output Transcript:")
                append(AnsiTextParser.stripAnsi(tab.transcript))
            }
        }
    }
    val activeFontFamily = LocalTerminalFontFamily.current.toComposeFontFamily()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("terminal_session_log_dialog"),
        title = {
            Text(
                text = "Terminal Session Log Utility · ${tab.title}",
                style = MaterialTheme.typography.titleMedium,
                color = QazCyan,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Record Input/Output History to Local File",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "File: ${metadata.fileName} (${metadata.byteSize} bytes · ${metadata.entryCount} entries)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("terminal_log_file_info"),
                        )
                    }
                    Switch(
                        checked = loggingEnabled,
                        onCheckedChange = onSetLoggingEnabled,
                        modifier = Modifier.testTag("terminal_log_recording_switch"),
                    )
                }

                Surface(
                    color = Color(0xFF0A0E18),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                ) {
                    SelectionContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp),
                        ) {
                            Text(
                                text = logContent,
                                style = TextStyle(
                                    fontFamily = activeFontFamily,
                                    fontSize = 11.sp,
                                    color = QazCyan,
                                ),
                                modifier = Modifier.testTag("terminal_log_preview_text"),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onCopyLog(logContent) },
                        modifier = Modifier.weight(1f).testTag("terminal_log_copy_btn"),
                    ) {
                        Text("Copy Log")
                    }
                    OutlinedButton(
                        onClick = {
                            onClearLog()
                            refreshNonce++
                        },
                        modifier = Modifier.weight(1f).testTag("terminal_log_clear_btn"),
                    ) {
                        Text("Clear File")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onExportLog,
                modifier = Modifier.testTag("terminal_log_export_btn"),
            ) {
                Text("Export Session Log")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("terminal_log_close_btn"),
            ) {
                Text("Close")
            }
        },
    )
}

@Composable
private fun ExtraKeyChip(
    label: String,
    testTag: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else QazSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else QazBorder),
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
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
