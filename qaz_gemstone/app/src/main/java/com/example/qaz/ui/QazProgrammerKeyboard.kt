package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.keyboard.QazProGboardDiscovery
import com.example.qaz.keyboard.QazProSwitchController
import com.example.qaz.terminal.KeyboardLayoutLayer
import com.example.qaz.terminal.KeyboardModifier
import com.example.qaz.terminal.ProgrammerKeyAction
import com.example.qaz.terminal.QazProgrammerKeyboardState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import kotlinx.coroutines.delay

/**
 * Full 5-layer QAZ Programmer Keyboard Deck:
 * - FULL_QWERTY, COMPACT_ONE_HAND, PROGRAMMER_SYMBOLS, NAVIGATION_FN, ACCESSIBILITY_HIGH_CONTRAST
 * - Sticky one-shot / double-tap locked modifiers (CTRL, ALT, SHIFT, FN, CAPS) with live status banner
 * - Dual keycap legends, hold-to-repeat BKSP/arrows, bracket-pair auto-cursor insertion,
 *   horizontal trackpad cursor scrubber, and accessible >= 48dp touch targets.
 */
@Composable
fun QazProgrammerKeyboardDeck(
    state: QazProgrammerKeyboardState,
    onStateChange: (QazProgrammerKeyboardState) -> Unit,
    hasAutocompleteMatch: Boolean,
    onAutocompleteOrTab: () -> Unit,
    onInsertText: (String) -> Unit,
    onBackspace: () -> Unit,
    onForwardDelete: () -> Unit = {},
    onEnter: () -> Unit,
    onSendControlChar: (Int, String) -> Unit,
    onSendVtEscape: (String, String) -> Unit,
    onCursorLeft: () -> Unit,
    onCursorRight: () -> Unit,
    onCursorHome: () -> Unit,
    onCursorEnd: () -> Unit,
    onCursorScrubSteps: (Int) -> Unit,
    onRunQuickCommand: (String) -> Unit,
    compactHeight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val latestState by rememberUpdatedState(state)
    val latestOnStateChange by rememberUpdatedState(onStateChange)
    val latestOnInsertText by rememberUpdatedState(onInsertText)
    val latestOnBackspace by rememberUpdatedState(onBackspace)
    val latestOnForwardDelete by rememberUpdatedState(onForwardDelete)
    val latestOnEnter by rememberUpdatedState(onEnter)
    val latestOnAutocompleteOrTab by rememberUpdatedState(onAutocompleteOrTab)
    val latestOnCursorLeft by rememberUpdatedState(onCursorLeft)
    val latestOnCursorRight by rememberUpdatedState(onCursorRight)
    val latestOnCursorHome by rememberUpdatedState(onCursorHome)
    val latestOnCursorEnd by rememberUpdatedState(onCursorEnd)
    val latestOnCursorScrubSteps by rememberUpdatedState(onCursorScrubSteps)
    val latestOnSendControlChar by rememberUpdatedState(onSendControlChar)
    val latestOnSendVtEscape by rememberUpdatedState(onSendVtEscape)
    val latestOnRunQuickCommand by rememberUpdatedState(onRunQuickCommand)

    val isHighContrast = state.activeLayer == KeyboardLayoutLayer.ACCESSIBILITY_HIGH_CONTRAST
    val surfaceBg = if (isHighContrast) Color(0xFF000000) else QazSurface
    val primaryAccent = if (isHighContrast) Color(0xFFFFEA00) else QazCyan
    val secondaryAccent = if (isHighContrast) Color(0xFF00FFFF) else QazMagenta
    val minKeyHeight = when {
        isHighContrast -> 48.dp
        compactHeight -> 34.dp
        else -> 42.dp
    }
    val stripKeyHeight = when {
        isHighContrast -> 48.dp
        compactHeight -> 30.dp
        else -> 36.dp
    }
    val rowGap = if (compactHeight) 3.dp else 4.dp

    val dispatchKey: (String) -> Unit = { rawKey ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val (action, nextState) = latestState.resolveKeyPress(rawKey)
        latestOnStateChange(nextState)
        when (action) {
            is ProgrammerKeyAction.InsertText -> latestOnInsertText(action.text)
            is ProgrammerKeyAction.Backspace -> latestOnBackspace()
            is ProgrammerKeyAction.ForwardDelete -> latestOnForwardDelete()
            is ProgrammerKeyAction.Enter -> latestOnEnter()
            is ProgrammerKeyAction.Tab -> latestOnAutocompleteOrTab()
            is ProgrammerKeyAction.CursorLeft -> latestOnCursorLeft()
            is ProgrammerKeyAction.CursorRight -> latestOnCursorRight()
            is ProgrammerKeyAction.CursorHome -> latestOnCursorHome()
            is ProgrammerKeyAction.CursorEnd -> latestOnCursorEnd()
            is ProgrammerKeyAction.SendControlChar -> latestOnSendControlChar(action.asciiCode, action.displayChord)
            is ProgrammerKeyAction.SendVtEscape -> latestOnSendVtEscape(action.sequence, action.displayLabel)
            is ProgrammerKeyAction.RunCommand -> latestOnRunQuickCommand(action.command)
        }
    }

    var dragAccumPx by remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val enabledImes = remember(context) { QazProGboardDiscovery.queryEnabledImes(context) }
    val qazImeEnabled = remember(enabledImes, context.packageName) {
        QazProGboardDiscovery.findQazPro(enabledImes, context.packageName) != null
    }
    val gboardEnabled = remember(enabledImes) {
        QazProGboardDiscovery.findGboard(enabledImes) != null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_programmer_keyboard"),
        verticalArrangement = Arrangement.spacedBy(rowGap),
    ) {
        // Native Android IME Handoff Strip (Gboard <-> QAZ Pro Hacker Keyboard)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = (if (qazImeEnabled) QazEmerald else QazAmber).copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, (if (qazImeEnabled) QazEmerald else QazAmber).copy(alpha = 0.55f)),
                modifier = Modifier.testTag("kbd_native_ime_status_chip"),
            ) {
                Text(
                    text = buildString {
                        append(if (qazImeEnabled) "QAZ PRO IME: ON" else "QAZ PRO IME: SETUP")
                        append(if (gboardEnabled) " · GBOARD READY" else "")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = if (qazImeEnabled) QazEmerald else QazAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
            DeckKeyButton(
                label = "Enable QAZ Pro IME",
                testTag = "kbd_enable_native_ime_btn",
                description = "Open Android keyboard settings to enable QAZ Pro Hacker Keyboard",
                selected = !qazImeEnabled,
                locked = false,
                minHeightDp = 48f,
                surfaceColor = surfaceBg,
                accentColor = primaryAccent,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                QazProSwitchController.openSystemInputMethodSettings(context)
            }
            DeckKeyButton(
                label = "Switch Gboard ↔ QAZ",
                testTag = "kbd_switch_native_ime_btn",
                description = "Open Android system input method picker to switch between Gboard and QAZ Pro Keyboard",
                selected = qazImeEnabled,
                locked = false,
                minHeightDp = 48f,
                surfaceColor = surfaceBg,
                accentColor = secondaryAccent,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (!QazProSwitchController.openSystemInputMethodPicker(context)) {
                    QazProSwitchController.openSystemInputMethodSettings(context)
                }
            }
        }

        // Layer Switcher + Sticky Modifier Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KeyboardLayoutLayer.entries.forEach { layer ->
                val selected = state.activeLayer == layer
                DeckKeyButton(
                    label = layer.shortLabel,
                    testTag = "kbd_layer_${layer.id}",
                    description = layer.a11yLabel,
                    selected = selected,
                    locked = false,
                    minHeightDp = stripKeyHeight.value,
                    surfaceColor = surfaceBg,
                    accentColor = primaryAccent,
                ) {
                    latestOnStateChange(latestState.selectLayer(layer))
                }
            }
            KeyboardModifier.entries.forEach { mod ->
                val locked = mod in state.lockedModifiers
                val active = state.isModifierActive(mod)
                val badge = when {
                    locked -> "${mod.label}*"
                    active -> "${mod.label}+"
                    else -> mod.label
                }
                DeckKeyButton(
                    label = badge,
                    testTag = "kbd_mod_${mod.label.lowercase()}",
                    description = "Toggle sticky ${mod.label} modifier",
                    selected = active,
                    locked = locked,
                    minHeightDp = stripKeyHeight.value,
                    surfaceColor = surfaceBg,
                    accentColor = secondaryAccent,
                ) {
                    latestOnStateChange(latestState.toggleStickyModifier(mod))
                }
            }
        }

        val chordSummary = state.activeChordSummary()
        if (chordSummary.isNotEmpty()) {
            Surface(
                color = secondaryAccent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, secondaryAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kbd_modifier_status_banner"),
            ) {
                Text(
                    text = "Active Chord: $chordSummary (* locked · + one-shot)",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryAccent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compactHeight) 2.dp else 4.dp),
                )
            }
        }

        // Core Utility & Quick-Command Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            DeckKeyButton("ESC", "key_esc", "Escape key", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                dispatchKey("ESC")
            }
            DeckKeyButton(if (hasAutocompleteMatch) "TAB*" else "TAB", "key_tab", "Tab / Autocomplete", selected = hasAutocompleteMatch, minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                dispatchKey("TAB")
            }
            DeckKeyButton("CTRL+C", "key_ctrl_c", "Interrupt Ctrl+C", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = QazAmber) {
                latestOnSendControlChar(3, "CTRL+C")
            }
            DeckKeyButton("CTRL+D", "key_ctrl_d", "EOF Ctrl+D", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = QazAmber) {
                latestOnSendControlChar(4, "CTRL+D")
            }
            DeckKeyButton("CTRL+L", "key_ctrl_l", "Clear screen Ctrl+L", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = QazAmber) {
                latestOnSendControlChar(12, "CTRL+L")
            }
            DeckKeyButton("←", "key_cursor_left", "Cursor Left (hold to repeat)", repeatOnHold = true, minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                dispatchKey("←")
            }
            DeckKeyButton("→", "key_cursor_right", "Cursor Right (hold to repeat)", repeatOnHold = true, minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                dispatchKey("→")
            }
            DeckKeyButton("HOME", "key_cursor_home", "Line Start", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                dispatchKey("HOME")
            }
            DeckKeyButton("END", "key_cursor_end", "Line End", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                dispatchKey("END")
            }
            DeckKeyButton("| spawn", "key_pipe_spawn", "Insert visual pipe | spawn", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = QazMagenta) {
                latestOnInsertText(" | spawn ")
            }
            DeckKeyButton("qaz-info", "key_qaz_info", "Run qaz-info", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = QazEmerald) {
                latestOnRunQuickCommand("qaz-info")
            }
            DeckKeyButton("qaz-pkg", "key_qaz_pkg", "Run qaz-pkg list", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                latestOnRunQuickCommand("qaz-pkg list")
            }
            DeckKeyButton("qaz-llm", "key_qaz_llm", "Inspect LLM bridge", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                latestOnRunQuickCommand("qaz-llm")
            }
            DeckKeyButton("VIM", "key_vim", "Open WORKFLOW.md in Vim", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                latestOnRunQuickCommand("vim notes/WORKFLOW.md")
            }
            DeckKeyButton("CLR", "key_clear", "Clear terminal", minHeightDp = stripKeyHeight.value, surfaceColor = surfaceBg, accentColor = primaryAccent) {
                latestOnRunQuickCommand("clear")
            }
        }

        // Active Keyboard Matrix
        when (state.activeLayer) {
            KeyboardLayoutLayer.FULL_QWERTY,
            KeyboardLayoutLayer.ACCESSIBILITY_HIGH_CONTRAST -> {
                val shiftActive = state.isModifierActive(KeyboardModifier.SHIFT) || state.isModifierActive(KeyboardModifier.CAPS)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kbd_qwerty_grid"),
                    verticalArrangement = Arrangement.spacedBy(rowGap),
                ) {
                    QazProgrammerKeyboardState.QWERTY_ROWS.forEachIndexed { rowIdx, rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            rowKeys.forEach { rawKey ->
                                val shiftedSymbol = QazProgrammerKeyboardState.shiftLegendForKey(rawKey)
                                val fnLegend = QazProgrammerKeyboardState.fnLegendForKey(rawKey)
                                val subLegend = when {
                                    state.isModifierActive(KeyboardModifier.FN) && fnLegend != null -> fnLegend
                                    shiftedSymbol != null -> shiftedSymbol
                                    else -> fnLegend
                                }
                                val displayLabel = when {
                                    shiftActive && rawKey.length == 1 && rawKey[0].isLetter() -> rawKey.uppercase()
                                    shiftActive && shiftedSymbol != null -> shiftedSymbol
                                    else -> rawKey
                                }
                                DeckKeyButton(
                                    label = displayLabel,
                                    subLegend = if (shiftActive && shiftedSymbol != null) rawKey else subLegend,
                                    testTag = "kbd_key_${rowIdx}_$rawKey",
                                    description = "Key $displayLabel",
                                    minHeightDp = minKeyHeight.value,
                                    surfaceColor = surfaceBg,
                                    accentColor = primaryAccent,
                                    compactHorizontal = true,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    dispatchKey(rawKey)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DeckKeyButton(
                            label = "BKSP",
                            testTag = "kbd_key_bksp",
                            description = "Backspace (hold to repeat)",
                            repeatOnHold = true,
                            minHeightDp = minKeyHeight.value,
                            surfaceColor = surfaceBg,
                            accentColor = QazAmber,
                            modifier = Modifier.weight(1.35f),
                        ) {
                            dispatchKey("BKSP")
                        }
                        DeckKeyButton(
                            label = "SPACE",
                            testTag = "kbd_key_space",
                            description = "Space bar",
                            minHeightDp = minKeyHeight.value,
                            surfaceColor = surfaceBg,
                            accentColor = primaryAccent,
                            modifier = Modifier.weight(3f),
                        ) {
                            dispatchKey("SPACE")
                        }
                        DeckKeyButton(
                            label = "ENTER",
                            testTag = "kbd_key_enter",
                            description = "Execute command line",
                            minHeightDp = minKeyHeight.value,
                            surfaceColor = surfaceBg,
                            accentColor = QazEmerald,
                            modifier = Modifier.weight(1.5f),
                        ) {
                            dispatchKey("ENTER")
                        }
                    }
                }
            }

            KeyboardLayoutLayer.PROGRAMMER_SYMBOLS -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kbd_symbols_grid"),
                    verticalArrangement = Arrangement.spacedBy(rowGap),
                ) {
                    QazProgrammerKeyboardState.SYMBOL_ROWS.forEachIndexed { rowIdx, rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            rowKeys.forEachIndexed { colIdx, tok ->
                                DeckKeyButton(
                                    label = tok,
                                    testTag = "kbd_sym_${rowIdx}_$colIdx",
                                    description = "Insert symbol $tok",
                                    minHeightDp = minKeyHeight.value,
                                    surfaceColor = surfaceBg,
                                    accentColor = primaryAccent,
                                    compactHorizontal = true,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    dispatchKey(tok)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        QazProgrammerKeyboardState.BRACKET_PAIR_SNIPPETS.forEachIndexed { idx, (pair, _) ->
                            DeckKeyButton(
                                label = pair,
                                subLegend = "pair",
                                testTag = "kbd_pair_$idx",
                                description = "Insert $pair pair",
                                minHeightDp = minKeyHeight.value,
                                surfaceColor = surfaceBg,
                                accentColor = QazEmerald,
                                modifier = Modifier.weight(1f),
                            ) {
                                latestOnInsertText(pair)
                            }
                        }
                    }
                }
            }

            KeyboardLayoutLayer.NAVIGATION_FN -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kbd_nav_fn_grid"),
                    verticalArrangement = Arrangement.spacedBy(rowGap),
                ) {
                    QazProgrammerKeyboardState.NAVIGATION_FN_ROWS.forEachIndexed { rowIdx, rowKeys ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            rowKeys.forEach { keyName ->
                                val isRepeat = keyName == "←" || keyName == "→"
                                DeckKeyButton(
                                    label = keyName,
                                    testTag = "kbd_nav_${rowIdx}_$keyName",
                                    description = "Navigation / Function key $keyName",
                                    repeatOnHold = isRepeat,
                                    minHeightDp = minKeyHeight.value,
                                    surfaceColor = surfaceBg,
                                    accentColor = if (keyName == "ENTER") QazEmerald else primaryAccent,
                                ) {
                                    dispatchKey(keyName)
                                }
                            }
                        }
                    }
                }
            }

            KeyboardLayoutLayer.COMPACT_ONE_HAND -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("terminal_hacker_symbols_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("|", "/", "-", "~", "$", "&", "&&", ">>", "{", "}", "./", "BKSP", "ENTER").forEach { tok ->
                        DeckKeyButton(
                            label = tok,
                            testTag = "key_sym_$tok",
                            description = "Quick symbol $tok",
                            repeatOnHold = tok == "BKSP",
                            minHeightDp = minKeyHeight.value,
                            surfaceColor = surfaceBg,
                            accentColor = when (tok) {
                                "ENTER" -> QazEmerald
                                "BKSP" -> QazAmber
                                else -> primaryAccent
                            },
                        ) {
                            dispatchKey(tok)
                        }
                    }
                }
            }
        }

        // Horizontal Trackpad Cursor Scrubber + Quick Macros
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = surfaceBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = stripKeyHeight)
                    .testTag("kbd_cursor_scrubber")
                    .semantics { contentDescription = "Slide horizontally to move terminal cursor" }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = { dragAccumPx = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                dragAccumPx += dragAmount
                                val stepPx = 18f
                                val steps = (dragAccumPx / stepPx).toInt()
                                if (steps != 0) {
                                    dragAccumPx -= steps * stepPx
                                    latestOnCursorScrubSteps(steps)
                                }
                            },
                        )
                    },
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = "◀  Slide Cursor  ▶",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                state.customMacros.forEachIndexed { idx, (label, cmd) ->
                    DeckKeyButton(
                        label = label,
                        testTag = "kbd_macro_$idx",
                        description = "Run or insert macro $cmd",
                        minHeightDp = stripKeyHeight.value,
                        surfaceColor = surfaceBg,
                        accentColor = if (cmd.trimStart().startsWith("|")) QazMagenta else QazEmerald,
                    ) {
                        if (cmd.trimStart().startsWith("|")) {
                            latestOnInsertText(cmd)
                        } else {
                            latestOnRunQuickCommand(cmd)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckKeyButton(
    label: String,
    testTag: String,
    description: String,
    selected: Boolean = false,
    locked: Boolean = false,
    subLegend: String? = null,
    repeatOnHold: Boolean = false,
    compactHorizontal: Boolean = false,
    minHeightDp: Float = 48f,
    surfaceColor: Color = QazSurface,
    accentColor: Color = QazCyan,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val latestOnClick by rememberUpdatedState(onClick)

    LaunchedEffect(isPressed, repeatOnHold) {
        if (repeatOnHold && isPressed) {
            delay(360L)
            while (true) {
                latestOnClick()
                delay(65L)
            }
        }
    }

    val bgColor = when {
        isPressed -> accentColor.copy(alpha = 0.34f)
        locked -> accentColor.copy(alpha = 0.28f)
        selected -> accentColor.copy(alpha = 0.18f)
        else -> surfaceColor
    }
    val borderColor = when {
        isPressed -> accentColor
        locked -> accentColor
        selected -> accentColor.copy(alpha = 0.85f)
        else -> QazBorder
    }

    val keyShape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .sizeIn(minHeight = minHeightDp.dp)
            .clip(keyShape)
            .background(bgColor)
            .border(
                width = if (selected || locked || isPressed) 1.5.dp else 1.dp,
                color = borderColor,
                shape = keyShape,
            )
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = { latestOnClick() },
            )
            .testTag(testTag)
            .padding(
                horizontal = if (compactHorizontal) 2.dp else 7.dp,
                vertical = if (compactHorizontal) 1.dp else 2.dp,
            ),
    ) {
        if (!subLegend.isNullOrEmpty()) {
            Text(
                text = subLegend,
                fontSize = 8.sp,
                lineHeight = 8.sp,
                fontFamily = JetBrainsMonoFontFamily,
                color = accentColor.copy(alpha = 0.65f),
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 1.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (compactHorizontal) 12.sp else 11.sp,
            ),
            color = if (selected || locked || isPressed) Color.White else accentColor,
            fontWeight = if (selected || locked) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
