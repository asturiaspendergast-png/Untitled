package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazCorruptJsonRecovery
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.VimMode
import org.json.JSONObject
import java.io.File

enum class VimSyntaxTheme(val label: String) {
    GEMSTONE("Gemstone"),
    DRACULA("Dracula"),
    MONOKAI("Monokai"),
    SOLARIZED("Solarized"),
}

enum class VimFileLanguage(val label: String, val adapterId: String) {
    KOTLIN("Kotlin", "kotlin"),
    PYTHON("Python", "python"),
    CPP("C++20", "cpp20"),
    SHELL("Shell", "shell"),
    JSON("JSON", "structured_config"),
    YAML("YAML", "structured_config"),
    XML("XML", "structured_config"),
    MARKDOWN("Markdown", "markdown"),
    PLAIN("Plain", "markdown"),
}

data class VimBufferState(
    val fileName: String = "untitled.txt",
    val tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    val relativePath: String = "notes/WORKFLOW.md",
    val safUri: String? = null,
    val lines: List<String> = listOf(""),
    val cursorRow: Int = 0,
    val cursorCol: Int = 0,
    val mode: VimMode = VimMode.NORMAL,
    val commandInput: String = "",
    val statusMessage: String = "\"notes/WORKFLOW.md\" — NORMAL",
    val showLineNumbers: Boolean = true,
    val dirty: Boolean = false,
    val yankRegister: String = "",
    val searchQuery: String = "",
    val undoStack: List<List<String>> = emptyList(),
    val redoStack: List<List<String>> = emptyList(),
    val tabWidth: Int = 4,
    val autoIndent: Boolean = true,
    val syntaxTheme: VimSyntaxTheme = VimSyntaxTheme.GEMSTONE,
)

/**
 * Pure Kotlin modal Vim editor engine supporting NORMAL, INSERT, VISUAL, and COMMAND modes,
 * undo/redo stacks, auto-indent, syntax theme selection, and `:%s/old/new/g` substitution.
 */
object VimEngine {

    fun openText(
        fileName: String,
        relativePath: String,
        tier: IsolationTier,
        content: String,
        safUri: String? = null,
    ): VimBufferState {
        val split = content.replace("\r\n", "\n").split("\n")
        val lines = if (split.isEmpty()) listOf("") else split
        return VimBufferState(
            fileName = fileName,
            tier = tier,
            relativePath = relativePath,
            safUri = safUri,
            lines = lines,
            cursorRow = 0,
            cursorCol = 0,
            mode = VimMode.NORMAL,
            statusMessage = "\"$relativePath\" ${lines.size}L loaded",
            dirty = false,
        )
    }

    fun enterInsert(state: VimBufferState, appendAfter: Boolean = false, openNewLineBelow: Boolean = false): VimBufferState {
        if (openNewLineBelow) {
            val mutable = state.lines.toMutableList()
            val curLine = mutable.getOrElse(state.cursorRow) { "" }
            val indentPrefix = if (state.autoIndent) curLine.takeWhile { it == ' ' || it == '\t' } else ""
            val insertAt = (state.cursorRow + 1).coerceIn(0, mutable.size)
            mutable.add(insertAt, indentPrefix)
            return state.withUndoSnapshot().copy(
                lines = mutable,
                cursorRow = insertAt,
                cursorCol = indentPrefix.length,
                mode = VimMode.INSERT,
                dirty = true,
                statusMessage = "-- INSERT --",
            )
        }
        val lineLen = state.lines.getOrElse(state.cursorRow) { "" }.length
        val col = if (appendAfter) (state.cursorCol + 1).coerceAtMost(lineLen) else state.cursorCol.coerceAtMost(lineLen)
        return state.copy(mode = VimMode.INSERT, cursorCol = col, statusMessage = "-- INSERT --")
    }

    fun exitToNormal(state: VimBufferState): VimBufferState {
        val lineLen = state.lines.getOrElse(state.cursorRow) { "" }.length
        val clampedCol = state.cursorCol.coerceIn(0, (lineLen - 1).coerceAtLeast(0))
        return state.copy(mode = VimMode.NORMAL, cursorCol = clampedCol, commandInput = "", statusMessage = "-- NORMAL --")
    }

    fun enterVisual(state: VimBufferState): VimBufferState =
        state.copy(mode = VimMode.VISUAL, statusMessage = "-- VISUAL LINE --")

    fun enterCommand(state: VimBufferState, prefix: String = ":"): VimBufferState =
        state.copy(mode = VimMode.COMMAND, commandInput = prefix, statusMessage = "")

    fun moveCursor(state: VimBufferState, dRow: Int, dCol: Int): VimBufferState {
        val newRow = (state.cursorRow + dRow).coerceIn(0, (state.lines.size - 1).coerceAtLeast(0))
        val targetLen = state.lines.getOrElse(newRow) { "" }.length
        val maxCol = if (state.mode == VimMode.INSERT) targetLen else (targetLen - 1).coerceAtLeast(0)
        val newCol = (state.cursorCol + dCol).coerceIn(0, maxCol)
        return state.copy(cursorRow = newRow, cursorCol = newCol)
    }

    fun jumpTop(state: VimBufferState): VimBufferState = state.copy(cursorRow = 0, cursorCol = 0, statusMessage = "Top")

    fun jumpBottom(state: VimBufferState): VimBufferState =
        state.copy(cursorRow = (state.lines.size - 1).coerceAtLeast(0), cursorCol = 0, statusMessage = "Bottom")

    fun jumpToLine(state: VimBufferState, oneBasedLine: Int): VimBufferState {
        val targetRow = (oneBasedLine - 1).coerceIn(0, (state.lines.size - 1).coerceAtLeast(0))
        return state.copy(cursorRow = targetRow, cursorCol = 0, statusMessage = "Line ${targetRow + 1}")
    }

    fun jumpMatchingBracket(state: VimBufferState): VimBufferState {
        val line = state.lines.getOrElse(state.cursorRow) { "" }
        if (line.isEmpty()) return state
        val col = state.cursorCol.coerceIn(0, line.lastIndex)
        val pairs = mapOf('(' to ')', '[' to ']', '{' to '}')
        val revPairs = mapOf(')' to '(', ']' to '[', '}' to '{')
        val startIdx = (col..line.lastIndex).firstOrNull { line[it] in pairs || line[it] in revPairs } ?: return state
        val openOrClose = line[startIdx]

        if (openOrClose in pairs) {
            val target = pairs[openOrClose]!!
            var depth = 0
            for (r in state.cursorRow until state.lines.size) {
                val rowText = state.lines[r]
                val cStart = if (r == state.cursorRow) startIdx else 0
                for (c in cStart until rowText.length) {
                    when (rowText[c]) {
                        openOrClose -> depth++
                        target -> {
                            depth--
                            if (depth == 0) {
                                return state.copy(cursorRow = r, cursorCol = c, statusMessage = "Match '$target' at L${r + 1}:${c + 1}")
                            }
                        }
                    }
                }
            }
        } else if (openOrClose in revPairs) {
            val target = revPairs[openOrClose]!!
            var depth = 0
            for (r in state.cursorRow downTo 0) {
                val rowText = state.lines[r]
                val cEnd = if (r == state.cursorRow) startIdx else rowText.lastIndex
                for (c in cEnd downTo 0) {
                    when (rowText[c]) {
                        openOrClose -> depth++
                        target -> {
                            depth--
                            if (depth == 0) {
                                return state.copy(cursorRow = r, cursorCol = c, statusMessage = "Match '$target' at L${r + 1}:${c + 1}")
                            }
                        }
                    }
                }
            }
        }
        return state.copy(statusMessage = "No matching bracket for '$openOrClose'")
    }

    fun deleteCurrentLine(state: VimBufferState): VimBufferState {
        val mutable = state.lines.toMutableList()
        val deleted = mutable.getOrElse(state.cursorRow) { "" }
        if (mutable.size <= 1) {
            mutable[0] = ""
        } else {
            mutable.removeAt(state.cursorRow)
        }
        val newRow = state.cursorRow.coerceIn(0, mutable.lastIndex)
        return state.withUndoSnapshot().copy(
            lines = mutable,
            cursorRow = newRow,
            cursorCol = 0,
            yankRegister = deleted,
            dirty = true,
            statusMessage = "1 line deleted (dd)",
        )
    }

    fun deleteCharAtCursor(state: VimBufferState): VimBufferState {
        val current = state.lines.getOrElse(state.cursorRow) { "" }
        if (current.isEmpty() || state.cursorCol >= current.length) return state
        val updated = current.removeRange(state.cursorCol, state.cursorCol + 1)
        val mutable = state.lines.toMutableList()
        mutable[state.cursorRow] = updated
        val newCol = state.cursorCol.coerceIn(0, (updated.length - 1).coerceAtLeast(0))
        return state.withUndoSnapshot().copy(
            lines = mutable,
            cursorCol = newCol,
            dirty = true,
            statusMessage = "Deleted char (x)",
        )
    }

    fun yankCurrentLine(state: VimBufferState): VimBufferState {
        val line = state.lines.getOrElse(state.cursorRow) { "" }
        return state.copy(yankRegister = line, statusMessage = "1 line yanked (yy)")
    }

    fun pasteLineBelow(state: VimBufferState): VimBufferState {
        if (state.yankRegister.isEmpty() && state.lines.isEmpty()) return state
        val mutable = state.lines.toMutableList()
        val insertAt = (state.cursorRow + 1).coerceIn(0, mutable.size)
        mutable.add(insertAt, state.yankRegister)
        return state.withUndoSnapshot().copy(
            lines = mutable,
            cursorRow = insertAt,
            cursorCol = 0,
            dirty = true,
            statusMessage = "Pasted line (p)",
        )
    }

    fun undo(state: VimBufferState): VimBufferState {
        if (state.undoStack.isEmpty()) {
            return state.copy(statusMessage = "Already at oldest change")
        }
        val previous = state.undoStack.last()
        val newRow = state.cursorRow.coerceIn(0, (previous.size - 1).coerceAtLeast(0))
        return state.copy(
            lines = previous,
            cursorRow = newRow,
            cursorCol = 0,
            undoStack = state.undoStack.dropLast(1),
            redoStack = (state.redoStack + listOf(state.lines)).takeLast(25),
            dirty = true,
            statusMessage = "Undone",
        )
    }

    fun redo(state: VimBufferState): VimBufferState {
        if (state.redoStack.isEmpty()) {
            return state.copy(statusMessage = "Already at newest change")
        }
        val nextLines = state.redoStack.last()
        val newRow = state.cursorRow.coerceIn(0, (nextLines.size - 1).coerceAtLeast(0))
        return state.copy(
            lines = nextLines,
            cursorRow = newRow,
            cursorCol = 0,
            undoStack = (state.undoStack + listOf(state.lines)).takeLast(25),
            redoStack = state.redoStack.dropLast(1),
            dirty = true,
            statusMessage = "Redone (Ctrl+R)",
        )
    }

    fun toggleTabWidth(state: VimBufferState): VimBufferState {
        val next = if (state.tabWidth == 4) 2 else 4
        return state.copy(tabWidth = next, statusMessage = "Tab width set to $next spaces")
    }

    fun cycleSyntaxTheme(state: VimBufferState): VimBufferState {
        val all = VimSyntaxTheme.entries
        val next = all[(all.indexOf(state.syntaxTheme) + 1) % all.size]
        return state.copy(syntaxTheme = next, statusMessage = "Syntax theme: ${next.label}")
    }

    fun substituteAll(
        state: VimBufferState,
        pattern: String,
        replacement: String,
        global: Boolean = true,
        ignoreCase: Boolean = false,
    ): VimBufferState {
        if (pattern.isEmpty()) {
            return state.copy(mode = VimMode.NORMAL, statusMessage = "Empty search pattern")
        }
        val regex = runCatching {
            val opts = if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
            Regex(pattern, opts)
        }.getOrElse {
            Regex(Regex.escape(pattern), if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet())
        }
        var totalHits = 0
        var changedLines = 0
        val updated = state.lines.map { line ->
            val matches = regex.findAll(line).count()
            if (matches == 0) {
                line
            } else {
                changedLines++
                if (global) {
                    totalHits += matches
                    regex.replace(line, Regex.escapeReplacement(replacement))
                } else {
                    totalHits++
                    regex.replaceFirst(line, Regex.escapeReplacement(replacement))
                }
            }
        }
        if (totalHits == 0) {
            return state.copy(
                mode = VimMode.NORMAL,
                commandInput = "",
                statusMessage = "Pattern not found: $pattern",
            )
        }
        return state.withUndoSnapshot().copy(
            lines = updated,
            mode = VimMode.NORMAL,
            commandInput = "",
            dirty = true,
            statusMessage = "$totalHits substitution(s) on $changedLines line(s)",
        )
    }

    fun parseSubstituteCommand(cmdWithoutColon: String): SubstituteCommand? {
        if (!cmdWithoutColon.startsWith("%s") && !cmdWithoutColon.startsWith("s")) return null
        val rest = if (cmdWithoutColon.startsWith("%s")) cmdWithoutColon.removePrefix("%s") else cmdWithoutColon.removePrefix("s")
        if (rest.isEmpty()) return null
        val delim = rest[0]
        val body = rest.substring(1)
        val parts = mutableListOf<String>()
        val cur = StringBuilder()
        var i = 0
        while (i < body.length) {
            val c = body[i]
            if (c == '\\' && i + 1 < body.length && body[i + 1] == delim) {
                cur.append(delim)
                i += 2
            } else if (c == delim && parts.size < 2) {
                parts += cur.toString()
                cur.clear()
                i++
            } else {
                cur.append(c)
                i++
            }
        }
        parts += cur.toString()
        if (parts.size < 2) return null
        val flags = parts.getOrElse(2) { "" }
        return SubstituteCommand(
            pattern = parts[0],
            replacement = parts[1],
            global = 'g' in flags || flags.isEmpty(),
            ignoreCase = 'i' in flags,
        )
    }

    data class SubstituteCommand(
        val pattern: String,
        val replacement: String,
        val global: Boolean,
        val ignoreCase: Boolean,
    )

    fun replaceTextFromEditor(state: VimBufferState, rawText: String): VimBufferState {
        val nextLines = rawText.replace("\r\n", "\n").split("\n").ifEmpty { listOf("") }
        val clampedRow = state.cursorRow.coerceIn(0, nextLines.lastIndex)
        return state.withUndoSnapshot().copy(
            lines = nextLines,
            cursorRow = clampedRow,
            dirty = true,
        )
    }

    fun searchNext(state: VimBufferState, query: String): VimBufferState {
        if (query.isBlank()) return state
        val total = state.lines.size
        for (offset in 1..total) {
            val idx = (state.cursorRow + offset) % total
            val col = state.lines[idx].indexOf(query, ignoreCase = true)
            if (col >= 0) {
                return state.copy(
                    cursorRow = idx,
                    cursorCol = col,
                    mode = VimMode.NORMAL,
                    searchQuery = query,
                    statusMessage = "Match \"$query\" at L${idx + 1}:${col + 1}",
                )
            }
        }
        return state.copy(mode = VimMode.NORMAL, searchQuery = query, statusMessage = "Pattern not found: $query")
    }

    fun inferLanguage(fileNameOrPath: String): VimFileLanguage {
        val ext = fileNameOrPath.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "kt", "kts" -> VimFileLanguage.KOTLIN
            "py" -> VimFileLanguage.PYTHON
            "cpp", "cc", "cxx", "c", "h", "hpp" -> VimFileLanguage.CPP
            "sh", "bash", "rc" -> VimFileLanguage.SHELL
            "json" -> VimFileLanguage.JSON
            "yml", "yaml" -> VimFileLanguage.YAML
            "xml" -> VimFileLanguage.XML
            "md", "markdown" -> VimFileLanguage.MARKDOWN
            else -> VimFileLanguage.PLAIN
        }
    }

    /**
     * Scans active buffer and sibling workspace files to build deterministic local autocomplete
     * and jump-to-symbol candidates without external LSP dependencies (Roadmap 332).
     */
    fun extractLocalSymbols(lines: List<String>, extraTexts: List<String> = emptyList()): List<String> {
        val allLines = lines + extraTexts.flatMap { it.replace("\r\n", "\n").split('\n') }
        val symbols = linkedSetOf<String>()
        val declRegex = Regex("""^\s*(?:suspend\s+|private\s+|internal\s+|public\s+|override\s+)*(?:fun|class|object|interface|data\s+class|enum\s+class|def|struct|val|var|const\s+val|function)\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val defineRegex = Regex("""^\s*#define\s+([A-Za-z_][A-Za-z0-9_]*)""")
        val mdRegex = Regex("""^\s{0,3}#{1,3}\s+(.+)$""")
        val jsonKeyRegex = Regex("""^\s*"([A-Za-z0-9_.-]{2,40})"\s*:""")
        for (raw in allLines) {
            declRegex.find(raw)?.groupValues?.getOrNull(1)?.let { symbols += it }
            defineRegex.find(raw)?.groupValues?.getOrNull(1)?.let { symbols += it }
            mdRegex.find(raw)?.groupValues?.getOrNull(1)?.trim()?.take(36)?.let { symbols += "# $it" }
            jsonKeyRegex.find(raw)?.groupValues?.getOrNull(1)?.let { symbols += it }
        }
        return symbols.toList().take(80)
    }

    data class VimExCommandOutcome(
        val state: VimBufferState,
        val requestedSave: Boolean = false,
        val requestedClose: Boolean = false,
        val requestedRunInRepl: Boolean = false,
    )

    /**
     * Unified deterministic Ex-command evaluator supporting `:w`, `:q`, `:q!`, `:wq`,
     * `:set nu` / `:set nonu`, `:set ts=2` / `:set ts=4`, `:<line>`, `:%s/old/new/gi`,
     * `/search`, and `:run` (send active Python buffer directly to the bound REPL session).
     */
    fun executeExCommand(state: VimBufferState, rawCommand: String): VimExCommandOutcome {
        val trimmed = rawCommand.trim()
        if (trimmed.startsWith("/")) {
            return VimExCommandOutcome(state = searchNext(state, trimmed.removePrefix("/")))
        }
        val cmd = trimmed.removePrefix(":").trim()
        return when {
            cmd == "w" -> VimExCommandOutcome(
                state = state.copy(mode = VimMode.NORMAL, commandInput = "", dirty = false, statusMessage = "\"${state.relativePath}\" written"),
                requestedSave = true,
            )
            cmd == "q" -> if (state.dirty) {
                VimExCommandOutcome(
                    state = state.copy(mode = VimMode.NORMAL, commandInput = "", statusMessage = "E37: No write since last change (use :q! or :wq)"),
                )
            } else {
                VimExCommandOutcome(
                    state = state.copy(mode = VimMode.NORMAL, commandInput = "", statusMessage = "Closed ${state.relativePath}"),
                    requestedClose = true,
                )
            }
            cmd == "q!" -> VimExCommandOutcome(
                state = state.copy(mode = VimMode.NORMAL, commandInput = "", dirty = false, statusMessage = "Force closed ${state.relativePath}"),
                requestedClose = true,
            )
            cmd == "wq" || cmd == "x" -> VimExCommandOutcome(
                state = state.copy(mode = VimMode.NORMAL, commandInput = "", dirty = false, statusMessage = "\"${state.relativePath}\" written & closed"),
                requestedSave = true,
                requestedClose = true,
            )
            cmd == "set nu" || cmd == "set number" -> VimExCommandOutcome(
                state = state.copy(showLineNumbers = true, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Line numbers ON (:set nu)"),
            )
            cmd == "set nonu" || cmd == "set nonumber" -> VimExCommandOutcome(
                state = state.copy(showLineNumbers = false, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Line numbers OFF (:set nonu)"),
            )
            cmd == "set ts=2" || cmd == "set tabstop=2" -> VimExCommandOutcome(
                state = state.copy(tabWidth = 2, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Tab width set to 2 spaces"),
            )
            cmd == "set ts=4" || cmd == "set tabstop=4" -> VimExCommandOutcome(
                state = state.copy(tabWidth = 4, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Tab width set to 4 spaces"),
            )
            cmd == "run" || cmd == "pyrun" -> VimExCommandOutcome(
                state = state.copy(mode = VimMode.NORMAL, commandInput = "", statusMessage = "Sending '${state.fileName}' to Python REPL (:run)"),
                requestedRunInRepl = true,
            )
            cmd.toIntOrNull() != null -> VimExCommandOutcome(
                state = jumpToLine(state.copy(mode = VimMode.NORMAL, commandInput = ""), cmd.toInt()),
            )
            else -> {
                val sub = parseSubstituteCommand(cmd)
                if (sub != null) {
                    VimExCommandOutcome(
                        state = substituteAll(
                            state = state,
                            pattern = sub.pattern,
                            replacement = sub.replacement,
                            global = sub.global,
                            ignoreCase = sub.ignoreCase,
                        ),
                    )
                } else {
                    VimExCommandOutcome(
                        state = state.copy(mode = VimMode.NORMAL, commandInput = "", statusMessage = "E492: Not an editor command: :$cmd"),
                    )
                }
            }
        }
    }

    private fun VimBufferState.withUndoSnapshot(): VimBufferState =
        copy(
            undoStack = (undoStack + listOf(lines)).takeLast(25),
            redoStack = emptyList(),
        )
}

data class VimRecoverySnapshot(
    val fileName: String,
    val relativePath: String,
    val tier: IsolationTier,
    val safUri: String?,
    val text: String,
    val savedAtMs: Long,
)

/**
 * Unsaved Vim buffer recovery log persisted under Tier 3 so interruptions never lose unsaved edits (Roadmap 335).
 */
object VimRecoveryManager {
    private const val RECOVERY_FILE = ".qaz_vim_recovery.json"

    private fun recoveryFile(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), RECOVERY_FILE)

    fun saveRecoverySnapshot(context: Context, state: VimBufferState) {
        if (!state.dirty) return
        val file = recoveryFile(context)
        file.parentFile?.mkdirs()
        val json = JSONObject().apply {
            put("fileName", state.fileName)
            put("relativePath", state.relativePath)
            put("tierLevel", state.tier.level)
            put("safUri", state.safUri ?: JSONObject.NULL)
            put("text", state.lines.joinToString("\n"))
            put("savedAtMs", System.currentTimeMillis())
        }
        file.writeText(json.toString())
    }

    fun loadRecoverySnapshot(context: Context): VimRecoverySnapshot? {
        val file = recoveryFile(context)
        if (!file.isFile) return null
        return try {
            val obj = JSONObject(file.readText())
            VimRecoverySnapshot(
                fileName = obj.optString("fileName", "untitled.txt"),
                relativePath = obj.optString("relativePath", "notes/WORKFLOW.md"),
                tier = IsolationTier.fromLevel(obj.optInt("tierLevel", 3)),
                safUri = if (obj.isNull("safUri")) null else obj.optString("safUri").takeIf { it.isNotBlank() },
                text = obj.optString("text", ""),
                savedAtMs = obj.optLong("savedAtMs", 0L),
            )
        } catch (err: Throwable) {
            QazCorruptJsonRecovery.quarantineIfCorrupt(
                file = file,
                component = "VimRecoveryManager",
                detail = "Corrupt .qaz_vim_recovery.json quarantined: ${err.message}",
            )
            null
        }
    }

    fun clearRecoverySnapshot(context: Context) {
        val file = recoveryFile(context)
        if (file.isFile) file.delete()
    }
}
