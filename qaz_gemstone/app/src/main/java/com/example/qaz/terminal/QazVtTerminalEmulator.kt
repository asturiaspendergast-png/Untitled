package com.example.qaz.terminal

import com.example.qaz.keyboard.QazKeyEncodingProtocol
import kotlin.math.max
import kotlin.math.min

enum class QazPromptMarkKind {
    PROMPT_START,
    COMMAND_START,
    COMMAND_EXECUTED,
    COMMAND_FINISHED,
}

data class QazOscPromptMark(
    val kind: QazPromptMarkKind,
    val row: Int,
    val col: Int,
    val exitCode: Int? = null,
    val commandLineHint: String = "",
)

data class QazOscHyperlink(
    val id: String,
    val url: String,
    val row: Int,
)

data class QazScrollbackSearchHit(
    val lineIndex: Int,
    val startCol: Int,
    val endCol: Int,
    val isScrollback: Boolean,
    val lineText: String,
)

enum class QazMouseTrackingMode {
    NONE,
    X10_NORMAL,
    BUTTON_EVENT,
    ANY_EVENT,
}

/**
 * Full-featured VT/ANSI screen buffer emulator supporting primary & alternate screen buffers
 * (`CSI ?1049h/l`, `CSI ?47h/l`), cursor positioning (`H/f/A/B/C/D/E/F/G`), cursor visibility
 * (`?25h/l`), scrolling regions (`CSI top;bot r`), erase-line (`K`) / erase-screen (`J`),
 * configurable scrollback cap, resize clamping, wide Unicode / combining mark cell widths,
 * OSC 133 shell prompt marks, OSC 7 CWD, OSC 8 allowlisted links, OSC 0/2 title sanitizer,
 * DEC `?2004` bracketed paste / `?1004` focus / `?1000-?1006` mouse modes, and negotiated
 * Kitty (`CSI > flags u`) + xterm `modifyOtherKeys` (`CSI > 4 ; mode m`) key encoding.
 */
class QazVtTerminalEmulator(
    columns: Int = 80,
    rows: Int = 24,
    maxScrollbackLines: Int = 2_000,
) {
    var columns: Int = columns.coerceIn(20, 240)
        private set
    var rows: Int = rows.coerceIn(6, 120)
        private set
    var maxScrollbackLines: Int = maxScrollbackLines.coerceIn(100, 20_000)
        private set

    var cursorRow: Int = 0
        private set
    var cursorCol: Int = 0
        private set
    var cursorVisible: Boolean = true
        private set
    var isAlternateScreen: Boolean = false
        private set

    var windowTitle: String = ""
        private set
    var currentWorkingDir: String = "~"
        private set
    var bracketedPasteEnabled: Boolean = false
        private set
    var focusReportingEnabled: Boolean = false
        private set
    var mouseTrackingMode: QazMouseTrackingMode = QazMouseTrackingMode.NONE
        private set
    var sgrMouseFormatEnabled: Boolean = false
        private set
    var kittyFlags: Int = 0
        private set
    var modifyOtherKeysMode: Int = 0
        private set
    var truncatedOscCount: Int = 0
        private set
    var rejectedHyperlinkCount: Int = 0
        private set
    var lastClipboardWriteRequest: String? = null
        private set
    var activeHyperlink: QazOscHyperlink? = null
        private set

    private val _oscPromptMarks: MutableList<QazOscPromptMark> = mutableListOf()
    val oscPromptMarks: List<QazOscPromptMark> get() = _oscPromptMarks

    private val _oscHyperlinks: MutableList<QazOscHyperlink> = mutableListOf()
    val oscHyperlinks: List<QazOscHyperlink> get() = _oscHyperlinks

    private val kittyFlagsStack: ArrayDeque<Int> = ArrayDeque()
    private val pendingResponses: ArrayDeque<String> = ArrayDeque()

    private var scrollTop: Int = 0
    private var scrollBottom: Int = this.rows - 1
    private var savedCursorPrimary: Pair<Int, Int> = 0 to 0
    private var savedCursorEsc: Pair<Int, Int> = 0 to 0

    private var primaryGrid: MutableList<StringBuilder> = MutableList(this.rows) { StringBuilder() }
    private var alternateGrid: MutableList<StringBuilder> = MutableList(this.rows) { StringBuilder() }
    private val primaryScrollback: ArrayDeque<String> = ArrayDeque()

    private val csiBuffer = StringBuilder()
    private val oscBuffer = StringBuilder()
    private var oscOverflowed = false
    private var parseState = ParseState.TEXT

    private enum class ParseState { TEXT, ESC, CSI, OSC, OSC_ESC }

    fun configureScrollbackCap(lines: Int) {
        maxScrollbackLines = lines.coerceIn(100, 20_000)
        while (primaryScrollback.size > maxScrollbackLines) {
            primaryScrollback.removeFirst()
        }
    }

    fun resize(newColumns: Int, newRows: Int) {
        val nextCols = newColumns.coerceIn(20, 240)
        val nextRows = newRows.coerceIn(6, 120)
        resizeGrid(primaryGrid, nextRows)
        resizeGrid(alternateGrid, nextRows)
        columns = nextCols
        rows = nextRows
        scrollTop = 0
        scrollBottom = rows - 1
        cursorRow = cursorRow.coerceIn(0, rows - 1)
        cursorCol = cursorCol.coerceIn(0, columns - 1)
    }

    private fun resizeGrid(grid: MutableList<StringBuilder>, targetRows: Int) {
        while (grid.size < targetRows) grid.add(StringBuilder())
        while (grid.size > targetRows) {
            if (grid === primaryGrid && grid.isNotEmpty()) {
                pushScrollback(grid.removeAt(0).toString())
            } else {
                grid.removeAt(grid.lastIndex)
            }
        }
    }

    private fun activeGrid(): MutableList<StringBuilder> =
        if (isAlternateScreen) alternateGrid else primaryGrid

    private fun pushScrollback(line: String) {
        if (isAlternateScreen) return
        primaryScrollback.addLast(line)
        while (primaryScrollback.size > maxScrollbackLines) {
            primaryScrollback.removeFirst()
        }
    }

    fun feed(text: String) {
        for (ch in text) {
            when (parseState) {
                ParseState.TEXT -> handleTextChar(ch)
                ParseState.ESC -> when (ch) {
                    '[' -> {
                        csiBuffer.clear()
                        parseState = ParseState.CSI
                    }
                    ']' -> {
                        oscBuffer.clear()
                        oscOverflowed = false
                        parseState = ParseState.OSC
                    }
                    '7' -> {
                        savedCursorEsc = cursorRow to cursorCol
                        parseState = ParseState.TEXT
                    }
                    '8' -> {
                        cursorRow = savedCursorEsc.first.coerceIn(0, rows - 1)
                        cursorCol = savedCursorEsc.second.coerceIn(0, columns - 1)
                        parseState = ParseState.TEXT
                    }
                    else -> parseState = ParseState.TEXT
                }
                ParseState.CSI -> {
                    if (ch.code in 0x40..0x7E) {
                        executeCsi(csiBuffer.toString(), ch)
                        csiBuffer.clear()
                        parseState = ParseState.TEXT
                    } else if (csiBuffer.length < 48) {
                        csiBuffer.append(ch)
                    }
                }
                ParseState.OSC -> {
                    when (ch) {
                        '\u0007' -> finishOscSequence()
                        '\u001B' -> parseState = ParseState.OSC_ESC
                        else -> if (!oscOverflowed) {
                            if (oscBuffer.length < MAX_OSC_LENGTH) {
                                oscBuffer.append(ch)
                            } else {
                                oscOverflowed = true
                            }
                        }
                    }
                }
                ParseState.OSC_ESC -> {
                    if (ch == '\\') {
                        finishOscSequence()
                    } else {
                        parseState = ParseState.OSC
                    }
                }
            }
        }
    }

    private fun finishOscSequence() {
        if (oscOverflowed) {
            truncatedOscCount++
        } else {
            executeOsc(oscBuffer.toString())
        }
        oscBuffer.clear()
        oscOverflowed = false
        parseState = ParseState.TEXT
    }

    private fun executeOsc(rawOsc: String) {
        val sepIdx = rawOsc.indexOf(';')
        if (sepIdx <= 0) return
        val code = rawOsc.substring(0, sepIdx).toIntOrNull() ?: return
        val payload = rawOsc.substring(sepIdx + 1)

        when (code) {
            0, 2 -> {
                windowTitle = sanitizeTerminalTitle(payload)
            }
            7 -> {
                val sanitized = sanitizeWorkingDirectory(payload)
                if (sanitized.isNotEmpty()) {
                    currentWorkingDir = sanitized
                }
            }
            8 -> {
                val linkSep = payload.indexOf(';')
                if (linkSep < 0) return
                val paramsPart = payload.substring(0, linkSep)
                val urlPart = payload.substring(linkSep + 1).trim()
                if (urlPart.isEmpty()) {
                    activeHyperlink = null
                } else if (isAllowedHyperlinkScheme(urlPart)) {
                    val id = paramsPart.split(':')
                        .firstOrNull { it.startsWith("id=") }
                        ?.removePrefix("id=")
                        ?.let { sanitizeTerminalTitle(it, maxLen = 40) }
                        .orEmpty()
                    val link = QazOscHyperlink(
                        id = id,
                        url = sanitizeControlAndBidi(urlPart).take(256),
                        row = cursorRow,
                    )
                    activeHyperlink = link
                    if (_oscHyperlinks.size >= MAX_HYPERLINKS) _oscHyperlinks.removeAt(0)
                    _oscHyperlinks.add(link)
                } else {
                    rejectedHyperlinkCount++
                }
            }
            52 -> {
                // Fail closed on OSC 52 reads ('?'); only queue sanitized write previews for explicit confirmation.
                val clipSep = payload.indexOf(';')
                if (clipSep < 0) return
                val data = payload.substring(clipSep + 1).trim()
                if (data.isNotEmpty() && data != "?") {
                    lastClipboardWriteRequest = sanitizeControlAndBidi(data).take(256)
                }
            }
            133 -> {
                val parts = payload.split(';')
                val tag = parts.firstOrNull()?.trim().orEmpty()
                val kind = when (tag) {
                    "A" -> QazPromptMarkKind.PROMPT_START
                    "B" -> QazPromptMarkKind.COMMAND_START
                    "C" -> QazPromptMarkKind.COMMAND_EXECUTED
                    "D" -> QazPromptMarkKind.COMMAND_FINISHED
                    else -> null
                } ?: return
                val exitCode = if (kind == QazPromptMarkKind.COMMAND_FINISHED) {
                    parts.getOrNull(1)?.toIntOrNull()
                } else {
                    null
                }
                val hint = sanitizeControlAndBidi(activeGrid()[cursorRow].toString()).trim().take(120)
                if (_oscPromptMarks.size >= MAX_PROMPT_MARKS) _oscPromptMarks.removeAt(0)
                _oscPromptMarks.add(
                    QazOscPromptMark(
                        kind = kind,
                        row = cursorRow,
                        col = cursorCol,
                        exitCode = exitCode,
                        commandLineHint = hint,
                    )
                )
            }
        }
    }

    private fun handleTextChar(ch: Char) {
        when (ch) {
            '\u001B' -> parseState = ParseState.ESC
            '\r' -> cursorCol = 0
            '\n' -> lineFeed()
            '\b' -> cursorCol = (cursorCol - 1).coerceAtLeast(0)
            '\t' -> {
                val nextStop = ((cursorCol / 8) + 1) * 8
                cursorCol = nextStop.coerceAtMost(columns - 1)
            }
            else -> if (ch.code >= 0x20 && ch != '\u007F') {
                writePrintableChar(ch)
            }
        }
    }

    private fun stringIndexForColumn(rowBuf: StringBuilder, targetCol: Int): Pair<Int, Int> {
        var col = 0
        var idx = 0
        while (idx < rowBuf.length && col < targetCol) {
            val w = charDisplayWidth(rowBuf[idx])
            col += w
            idx++
        }
        return idx to col
    }

    private fun writePrintableChar(ch: Char) {
        val width = charDisplayWidth(ch)
        if (width > 0 && cursorCol + width > columns) {
            cursorCol = 0
            lineFeed()
        }
        val rowBuf = activeGrid()[cursorRow]
        if (width == 0) {
            val (idx, colReached) = stringIndexForColumn(rowBuf, cursorCol)
            while (rowBuf.length < idx) rowBuf.append(' ')
            if (colReached >= cursorCol && idx <= rowBuf.length) {
                rowBuf.insert(idx, ch)
            }
            return
        }

        val (idx, colReached) = stringIndexForColumn(rowBuf, cursorCol)
        if (colReached < cursorCol) {
            repeat(cursorCol - colReached) { rowBuf.append(' ') }
            rowBuf.append(ch)
        } else {
            // Skip any combining marks attached at current index? Base char is at idx.
            if (idx < rowBuf.length) {
                val existingWidth = charDisplayWidth(rowBuf[idx]).coerceAtLeast(1)
                rowBuf.setCharAt(idx, ch)
                if (width > existingWidth && idx + 1 < rowBuf.length && charDisplayWidth(rowBuf[idx + 1]) == 1) {
                    rowBuf.deleteCharAt(idx + 1)
                } else if (existingWidth > width) {
                    rowBuf.insert(idx + 1, ' ')
                }
            } else {
                rowBuf.append(ch)
            }
        }
        cursorCol = (cursorCol + width).coerceAtMost(columns)
    }

    private fun lineFeed() {
        if (cursorRow == scrollBottom) {
            scrollUpRegion(1)
        } else if (cursorRow < rows - 1) {
            cursorRow++
        }
    }

    private fun scrollUpRegion(count: Int) {
        val grid = activeGrid()
        val top = scrollTop.coerceIn(0, rows - 1)
        val bottom = scrollBottom.coerceIn(top, rows - 1)
        repeat(count.coerceAtLeast(1)) {
            val evicted = grid.removeAt(top).toString()
            if (top == 0 && !isAlternateScreen) pushScrollback(evicted)
            grid.add(bottom, StringBuilder())
        }
    }

    private fun executeCsi(rawParams: String, finalCh: Char) {
        if (rawParams.startsWith(">")) {
            val cleanGt = rawParams.drop(1)
            val gtParams = if (cleanGt.isEmpty()) emptyList() else cleanGt.split(';').map { it.toIntOrNull() ?: 0 }
            when (finalCh) {
                'u' -> {
                    val pushFlags = (gtParams.firstOrNull() ?: 1).coerceIn(0, 31)
                    if (kittyFlagsStack.size >= 16) kittyFlagsStack.removeFirst()
                    kittyFlagsStack.addLast(kittyFlags)
                    kittyFlags = pushFlags
                }
                'm' -> {
                    if (gtParams.firstOrNull() == 4) {
                        modifyOtherKeysMode = if (gtParams.size >= 2) gtParams[1].coerceIn(0, 2) else 0
                    }
                }
            }
            return
        }

        if (rawParams.startsWith("<")) {
            if (finalCh == 'u') {
                val popCount = (rawParams.drop(1).toIntOrNull() ?: 1).coerceIn(1, 16)
                repeat(popCount) {
                    kittyFlags = if (kittyFlagsStack.isNotEmpty()) kittyFlagsStack.removeLast() else 0
                }
            }
            return
        }

        if (rawParams.startsWith("=")) {
            if (finalCh == 'u') {
                val eqParams = rawParams.drop(1).split(';').mapNotNull { it.toIntOrNull() }
                val flags = (eqParams.getOrNull(0) ?: 0).coerceIn(0, 31)
                val mode = eqParams.getOrNull(1) ?: 1
                kittyFlags = when (mode) {
                    2 -> kittyFlags or flags
                    3 -> kittyFlags and flags.inv()
                    else -> flags
                }
            }
            return
        }

        val isPrivate = rawParams.startsWith("?")
        if (isPrivate && finalCh == 'u' && rawParams == "?") {
            pendingResponses.addLast("\u001B[?${kittyFlags}u")
            return
        }

        val clean = if (isPrivate) rawParams.drop(1) else rawParams
        val params = if (clean.isEmpty()) emptyList() else clean.split(';').map { it.toIntOrNull() ?: 0 }

        if (isPrivate) {
            val enable = when (finalCh) {
                'h' -> true
                'l' -> false
                else -> return
            }
            for (code in params) {
                when (code) {
                    1049, 47 -> {
                        if (enable && !isAlternateScreen) {
                            savedCursorPrimary = cursorRow to cursorCol
                            isAlternateScreen = true
                            alternateGrid = MutableList(rows) { StringBuilder() }
                            cursorRow = 0
                            cursorCol = 0
                            scrollTop = 0
                            scrollBottom = rows - 1
                        } else if (!enable && isAlternateScreen) {
                            isAlternateScreen = false
                            cursorRow = savedCursorPrimary.first.coerceIn(0, rows - 1)
                            cursorCol = savedCursorPrimary.second.coerceIn(0, columns - 1)
                            scrollTop = 0
                            scrollBottom = rows - 1
                        }
                    }
                    25 -> cursorVisible = enable
                    2004 -> bracketedPasteEnabled = enable
                    1004 -> focusReportingEnabled = enable
                    1000 -> if (enable) {
                        mouseTrackingMode = QazMouseTrackingMode.X10_NORMAL
                    } else if (mouseTrackingMode == QazMouseTrackingMode.X10_NORMAL) {
                        mouseTrackingMode = QazMouseTrackingMode.NONE
                    }
                    1002 -> if (enable) {
                        mouseTrackingMode = QazMouseTrackingMode.BUTTON_EVENT
                    } else if (mouseTrackingMode == QazMouseTrackingMode.BUTTON_EVENT) {
                        mouseTrackingMode = QazMouseTrackingMode.NONE
                    }
                    1003 -> if (enable) {
                        mouseTrackingMode = QazMouseTrackingMode.ANY_EVENT
                    } else if (mouseTrackingMode == QazMouseTrackingMode.ANY_EVENT) {
                        mouseTrackingMode = QazMouseTrackingMode.NONE
                    }
                    1006 -> sgrMouseFormatEnabled = enable
                }
            }
            return
        }

        val p1 = params.getOrElse(0) { 0 }
        val p2 = params.getOrElse(1) { 0 }
        when (finalCh) {
            'A' -> cursorRow = (cursorRow - max(1, p1)).coerceAtLeast(scrollTop)
            'B' -> cursorRow = (cursorRow + max(1, p1)).coerceAtMost(scrollBottom)
            'C' -> cursorCol = (cursorCol + max(1, p1)).coerceAtMost(columns - 1)
            'D' -> cursorCol = (cursorCol - max(1, p1)).coerceAtLeast(0)
            'E' -> {
                cursorRow = (cursorRow + max(1, p1)).coerceAtMost(scrollBottom)
                cursorCol = 0
            }
            'F' -> {
                cursorRow = (cursorRow - max(1, p1)).coerceAtLeast(scrollTop)
                cursorCol = 0
            }
            'G' -> cursorCol = (max(1, p1) - 1).coerceIn(0, columns - 1)
            'H', 'f' -> {
                val targetRow = (max(1, p1) - 1).coerceIn(0, rows - 1)
                val targetCol = (max(1, p2) - 1).coerceIn(0, columns - 1)
                cursorRow = targetRow
                cursorCol = targetCol
            }
            'r' -> {
                val top = (if (p1 <= 0) 1 else p1) - 1
                val bottom = (if (p2 <= 0) rows else p2) - 1
                if (top < bottom && top in 0 until rows && bottom in 0 until rows) {
                    scrollTop = top
                    scrollBottom = bottom
                    cursorRow = scrollTop
                    cursorCol = 0
                } else {
                    scrollTop = 0
                    scrollBottom = rows - 1
                }
            }
            'K' -> eraseInLine(p1)
            'J' -> eraseInDisplay(p1)
            's' -> savedCursorEsc = cursorRow to cursorCol
            'u' -> {
                cursorRow = savedCursorEsc.first.coerceIn(0, rows - 1)
                cursorCol = savedCursorEsc.second.coerceIn(0, columns - 1)
            }
            '@' -> {
                val count = max(1, p1).coerceAtMost(columns - cursorCol)
                val rowBuf = activeGrid()[cursorRow]
                val (idx, colReached) = stringIndexForColumn(rowBuf, cursorCol)
                if (colReached >= cursorCol && count > 0) {
                    rowBuf.insert(idx, " ".repeat(count))
                    while (displayWidth(rowBuf.toString()) > columns && rowBuf.isNotEmpty()) {
                        rowBuf.deleteCharAt(rowBuf.lastIndex)
                    }
                }
            }
            'P' -> {
                val count = max(1, p1)
                val rowBuf = activeGrid()[cursorRow]
                val (idx, _) = stringIndexForColumn(rowBuf, cursorCol)
                var removedCols = 0
                while (idx < rowBuf.length && removedCols < count) {
                    removedCols += charDisplayWidth(rowBuf[idx]).coerceAtLeast(1)
                    rowBuf.deleteCharAt(idx)
                }
            }
        }
    }

    private fun eraseInLine(mode: Int) {
        val rowBuf = activeGrid()[cursorRow]
        when (mode) {
            0 -> {
                val (idx, _) = stringIndexForColumn(rowBuf, cursorCol)
                if (idx < rowBuf.length) rowBuf.setLength(idx)
            }
            1 -> {
                val (endIdx, _) = stringIndexForColumn(rowBuf, cursorCol + 1)
                val end = min(endIdx, rowBuf.length)
                for (i in 0 until end) rowBuf.setCharAt(i, ' ')
            }
            2 -> rowBuf.clear()
        }
    }

    private fun eraseInDisplay(mode: Int) {
        val grid = activeGrid()
        when (mode) {
            0 -> {
                eraseInLine(0)
                for (r in (cursorRow + 1) until rows) grid[r].clear()
            }
            1 -> {
                eraseInLine(1)
                for (r in 0 until cursorRow) grid[r].clear()
            }
            2, 3 -> {
                for (r in 0 until rows) grid[r].clear()
                if (mode == 3 && !isAlternateScreen) primaryScrollback.clear()
            }
        }
    }

    fun viewportLines(): List<String> = activeGrid().map { it.toString() }

    fun scrollbackSize(): Int = primaryScrollback.size

    fun scrollRegion(): IntRange = scrollTop..scrollBottom

    fun snapshotText(): String = activeGrid()
        .dropLastWhile { it.isEmpty() }
        .joinToString("\n") { it.toString() }

    fun activeKeyEncodingProtocol(): QazKeyEncodingProtocol = when {
        kittyFlags > 0 -> QazKeyEncodingProtocol.KITTY_DISAMBIGUATE
        modifyOtherKeysMode >= 2 -> QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS
        else -> QazKeyEncodingProtocol.LEGACY_XTERM
    }

    fun formatPastePayload(rawText: String): String {
        if (!bracketedPasteEnabled) return rawText
        val safe = rawText.replace("\u001B[201~", "")
        return "\u001B[200~$safe\u001B[201~"
    }

    fun jumpToPrompt(beforeMarkIndex: Int = _oscPromptMarks.size, previous: Boolean = true): QazOscPromptMark? {
        if (_oscPromptMarks.isEmpty()) return null
        val prompts = _oscPromptMarks.withIndex().filter { it.value.kind == QazPromptMarkKind.PROMPT_START }
        if (prompts.isEmpty()) return null
        return if (previous) {
            prompts.lastOrNull { it.index < beforeMarkIndex }?.value ?: prompts.first().value
        } else {
            prompts.firstOrNull { it.index > beforeMarkIndex }?.value ?: prompts.last().value
        }
    }

    fun searchScrollback(
        query: String,
        ignoreCase: Boolean = true,
        maxHits: Int = 200,
    ): List<QazScrollbackSearchHit> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        val hits = mutableListOf<QazScrollbackSearchHit>()
        val scrollList = if (isAlternateScreen) emptyList() else primaryScrollback.toList()
        val allLines = scrollList.map { true to it } + activeGrid().map { false to it.toString() }
        for ((lineIdx, entry) in allLines.withIndex()) {
            val (isScroll, text) = entry
            var searchFrom = 0
            while (searchFrom <= text.length - needle.length) {
                val found = text.indexOf(needle, startIndex = searchFrom, ignoreCase = ignoreCase)
                if (found < 0) break
                hits += QazScrollbackSearchHit(
                    lineIndex = lineIdx,
                    startCol = found,
                    endCol = found + needle.length,
                    isScrollback = isScroll,
                    lineText = text,
                )
                if (hits.size >= maxHits) return hits
                searchFrom = found + needle.length.coerceAtLeast(1)
            }
        }
        return hits
    }

    fun drainResponses(): List<String> {
        val out = mutableListOf<String>()
        while (pendingResponses.isNotEmpty()) {
            out += pendingResponses.removeFirst()
        }
        return out
    }

    fun protocolSummary(): String = buildString {
        append("KeyEncoding=${activeKeyEncodingProtocol().label} (kittyFlags=$kittyFlags, mok=$modifyOtherKeysMode)")
        append(" | ?2004=${if (bracketedPasteEnabled) "ON" else "OFF"}")
        append(" | ?1004=${if (focusReportingEnabled) "ON" else "OFF"}")
        append(" | Mouse=${mouseTrackingMode.name}(sgr=$sgrMouseFormatEnabled)")
        append(" | CWD=$currentWorkingDir")
        if (windowTitle.isNotBlank()) append(" | Title=$windowTitle")
        append(" | Marks=${_oscPromptMarks.size} | Links=${_oscHyperlinks.size}")
    }

    companion object {
        const val MAX_OSC_LENGTH = 512
        const val MAX_TITLE_LENGTH = 120
        const val MAX_PROMPT_MARKS = 500
        const val MAX_HYPERLINKS = 250

        fun sanitizeControlAndBidi(raw: String): String {
            val out = StringBuilder(raw.length)
            for (ch in raw) {
                val code = ch.code
                val isC0 = code in 0x00..0x1F
                val isC1 = code in 0x7F..0x9F
                val isBidi = code in 0x202A..0x202E || code in 0x2066..0x2069 || code == 0x200E || code == 0x200F
                if (!isC0 && !isC1 && !isBidi) {
                    out.append(ch)
                }
            }
            return out.toString()
        }

        fun sanitizeTerminalTitle(raw: String, maxLen: Int = MAX_TITLE_LENGTH): String =
            sanitizeControlAndBidi(raw).trim().take(maxLen)

        fun sanitizeWorkingDirectory(raw: String): String {
            val clean = sanitizeControlAndBidi(raw).trim()
            if (clean.isEmpty()) return ""
            val pathOnly = if (clean.startsWith("file://", ignoreCase = true)) {
                val afterScheme = clean.removePrefix("file://").removePrefix("FILE://")
                val slashIdx = afterScheme.indexOf('/')
                if (slashIdx >= 0) afterScheme.substring(slashIdx) else "/"
            } else {
                clean
            }
            return pathOnly.take(256)
        }

        fun isAllowedHyperlinkScheme(url: String): Boolean {
            val clean = sanitizeControlAndBidi(url).trim()
            if (clean.isEmpty()) return false
            val lower = clean.lowercase()
            return lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("qaz://")
        }

        fun charDisplayWidth(ch: Char): Int {
            val code = ch.code
            val type = Character.getType(ch)
            if (type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                code == 0x200D || // ZWJ
                code in 0xFE00..0xFE0F // variation selectors
            ) {
                return 0
            }
            if (code in 0x1100..0x115F ||
                code in 0x2E80..0x9FFF ||
                code in 0xAC00..0xD7AF ||
                code in 0xF900..0xFAFF ||
                code in 0xFE10..0xFE6F ||
                code in 0xFF00..0xFF60 ||
                code in 0xFFE0..0xFFE6
            ) {
                return 2
            }
            return 1
        }

        fun displayWidth(text: String): Int {
            var total = 0
            var i = 0
            while (i < text.length) {
                val cp = text.codePointAt(i)
                val charCount = Character.charCount(cp)
                if (charCount == 2) {
                    // Supplemental emoji / wide plane outside BMP (skip modifier/ZWJ zero-width)
                    total += if (cp in 0x1F3FB..0x1F3FF) 0 else 2
                } else {
                    total += charDisplayWidth(text[i])
                }
                i += charCount
            }
            return total
        }
    }
}

data class RedactedExportPreview(
    val redactedText: String,
    val redactionCount: Int,
    val categoriesMatched: List<String>,
)

/**
 * Redacts credentials, tokens, private PEM keys, and host package filesystem prefixes
 * before exporting terminal transcripts (Roadmap 312).
 */
object TerminalSecretsRedactor {

    private data class Rule(val label: String, val regex: Regex, val replacement: String)

    private val RULES = listOf(
        Rule("Bearer Token", Regex("""(?i)Bearer\s+[A-Za-z0-9\-._~+/]+=*"""), "Bearer [REDACTED_TOKEN]"),
        Rule("API Key", Regex("""\b(?:sk-[A-Za-z0-9_-]{12,}|AIza[0-9A-Za-z\-_]{20,}|ghp_[A-Za-z0-9]{20,})\b"""), "[REDACTED_API_KEY]"),
        Rule("Private Key Block", Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z ]*PRIVATE KEY-----"""), "[REDACTED_PRIVATE_KEY_BLOCK]"),
        Rule("Secret Assignment", Regex("""(?i)\b(password|passwd|secret|api_key|apikey|token|auth_token)\s*[:=]\s*([^\s'"]+|'[^']*'|"[^"]*")"""), "$1=[REDACTED]"),
        Rule("Private App Path", Regex("""/data/(?:user/\d+|data)/[a-zA-Z0-9._-]+"""), "/data/[REDACTED_APP_SANDBOX]"),
    )

    fun redact(raw: String): RedactedExportPreview {
        var text = raw
        var count = 0
        val matched = linkedSetOf<String>()
        for (rule in RULES) {
            val matches = rule.regex.findAll(text).count()
            if (matches > 0) {
                count += matches
                matched += rule.label
                text = rule.regex.replace(text, rule.replacement)
            }
        }
        val sharedRedacted = com.example.qaz.contracts.QazSecretRedactor.redact(text)
        if (sharedRedacted != text) {
            count += 1
            matched += "Shared KMP Secret Pattern"
            text = sharedRedacted
        }
        return RedactedExportPreview(
            redactedText = text,
            redactionCount = count,
            categoriesMatched = matched.toList(),
        )
    }
}

data class CommandSafetyAssessment(
    val requiresConfirmation: Boolean,
    val reason: String,
    val riskBadge: String,
    val targetPreview: String,
)

/**
 * Detects destructive shell/builtin invocations and multi-line clipboard pastes so users get
 * an explicit confirmation preview before execution (Roadmap 318-319).
 */
object TerminalSafetyInspector {

    fun isMultilinePaste(text: String): Boolean {
        val normalized = text.replace("\r\n", "\n").trimEnd('\n')
        return normalized.contains('\n')
    }

    fun inspectCommand(rawCommand: String): CommandSafetyAssessment {
        val trimmed = rawCommand.trim()
        val lower = trimmed.lowercase()
        return when {
            lower == "qaz-rescue --reset" || lower.contains("qaz-rescue --reset") -> CommandSafetyAssessment(
                requiresConfirmation = true,
                reason = "Resets workspace tier caches and rebuilds environment directories.",
                riskBadge = "RESET WORKSPACE",
                targetPreview = trimmed,
            )
            Regex("""\brm\s+.*(?:-rf|-fr|-r|\s+/)""").containsMatchIn(lower) || lower.startsWith("rm ") -> CommandSafetyAssessment(
                requiresConfirmation = true,
                reason = "Deletes files or directories inside the active isolation tier.",
                riskBadge = "DELETE TARGET",
                targetPreview = trimmed,
            )
            lower.startsWith("pkg-remove ") -> CommandSafetyAssessment(
                requiresConfirmation = true,
                reason = "Uninstalls a desktop package record from your workspace.",
                riskBadge = "UNINSTALL PKG",
                targetPreview = trimmed.removePrefix("pkg-remove ").trim(),
            )
            Regex("""(?:^|\s)dd\s+.*of=""").containsMatchIn(lower) -> CommandSafetyAssessment(
                requiresConfirmation = true,
                reason = "Raw block/file write via dd can overwrite existing files.",
                riskBadge = "RAW WRITE",
                targetPreview = trimmed,
            )
            Regex("""\bchmod\s+777\b""").containsMatchIn(lower) -> CommandSafetyAssessment(
                requiresConfirmation = true,
                reason = "World-writable permissions (777) weaken sandbox file boundaries.",
                riskBadge = "PERMISSIONS",
                targetPreview = trimmed,
            )
            else -> CommandSafetyAssessment(
                requiresConfirmation = false,
                reason = "",
                riskBadge = "",
                targetPreview = trimmed,
            )
        }
    }
}
