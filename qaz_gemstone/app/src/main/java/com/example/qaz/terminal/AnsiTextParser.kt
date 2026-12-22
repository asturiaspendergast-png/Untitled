package com.example.qaz.terminal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.example.qaz.model.TerminalColorTheme
import com.example.ui.theme.QazMuted
import com.example.ui.theme.QazText

/**
 * Parses ANSI SGR escape sequences (`\u001b[...m` including bold, dim, italic,
 * underline, inverse, strikethrough, 16-color, 256-color, 24-bit RGB foreground/background),
 * OSC-8 hyperlinks (`\u001b]8;;URL\u0007LABEL\u001b]8;;\u0007`), and QAZ semantic tokens.
 */
object AnsiTextParser {

    private val sgrRegex = Regex("""\u001B\[([0-9;]*)m""")
    private val osc8Regex = Regex("""\u001B\]8;;([^\u0007\u001B]*)(?:\u0007|\u001B\\)(.*?)\u001B\]8;;(?:\u0007|\u001B\\)""")
    private val anyEscapeRegex = Regex("""\u001B\[[0-9;]*[a-zA-Z]|\u001B\]8;;[^\u0007\u001B]*(?:\u0007|\u001B\\)""")
    private val inlineTokenRegex = Regex("""(https?://\S+|127\.0\.0\.1(?::\d+)?|\[L[1-4]\]|\[(?:PASS|WARN|FAIL|SPARSE|BRIDGE|UPDATE|UPGRADE|OK|CLEAN)\])""")

    fun stripAnsi(raw: String): String {
        if (!raw.contains('\u001B')) return raw
        return anyEscapeRegex.replace(raw, "")
    }

    fun extractLinks(raw: String): List<String> {
        val urls = linkedSetOf<String>()
        osc8Regex.findAll(raw).forEach { m ->
            val u = m.groupValues[1].trim()
            if (u.startsWith("http://") || u.startsWith("https://")) urls += u
        }
        Regex("""https?://[^\s\)\]\>"']+""").findAll(stripAnsi(raw)).forEach { m ->
            urls += m.value.trimEnd('.', ',', ';')
        }
        return urls.toList().take(8)
    }

    fun parseToAnnotatedString(
        raw: String,
        defaultColor: Color = QazText,
        theme: TerminalColorTheme = TerminalColorTheme.NEON_DISTRICT,
    ): AnnotatedString {
        if (raw.isEmpty()) return AnnotatedString("")
        val resolvedDefault = if (theme == TerminalColorTheme.NEON_DISTRICT && defaultColor != QazText) {
            defaultColor
        } else {
            Color(theme.defaultTextHex)
        }
        return buildAnnotatedString {
            val lines = raw.split('\n')
            lines.forEachIndexed { lineIdx, line ->
                if (!line.contains('\u001B')) {
                    appendSemanticLine(line, resolvedDefault, theme)
                } else {
                    appendEscapedLine(line, resolvedDefault, theme)
                }
                if (lineIdx < lines.lastIndex) append('\n')
            }
        }
    }

    private fun AnnotatedString.Builder.appendSemanticLine(
        line: String,
        defaultColor: Color,
        theme: TerminalColorTheme,
    ) {
        val promptColor = Color(theme.promptHex)
        val cmdColor = Color(theme.commandHex)
        val accentColor = Color(theme.accentHex)
        val errColor = Color(theme.errorHex)
        val warnColor = Color(theme.warningHex)
        when {
            line.startsWith("$ ") || line.startsWith("qaz$ ") || line.startsWith("qaz:") -> {
                val promptEnd = line.indexOf('$').let { if (it >= 0) it + 1 else 0 }
                if (promptEnd > 0) {
                    pushStyle(SpanStyle(color = promptColor, fontWeight = FontWeight.Bold))
                    append(line.substring(0, promptEnd))
                    pop()
                    pushStyle(SpanStyle(color = cmdColor, fontWeight = FontWeight.SemiBold))
                    append(line.substring(promptEnd))
                    pop()
                } else {
                    pushStyle(SpanStyle(color = promptColor, fontWeight = FontWeight.SemiBold))
                    append(line)
                    pop()
                }
            }
            line.startsWith("===") && line.endsWith("===") -> {
                pushStyle(SpanStyle(color = cmdColor, fontWeight = FontWeight.Bold))
                append(line)
                pop()
            }
            line.startsWith("Error:") || line.contains("[Session inactive") || line.contains("PROHIBITED") || line.contains("[FAIL]") -> {
                pushStyle(SpanStyle(color = errColor, fontWeight = FontWeight.Medium))
                append(line)
                pop()
            }
            line.startsWith("[Restored") || line.startsWith("[Switched") || line.startsWith("[Tier") || line.startsWith("[Theme") || line.startsWith("[Profile") -> {
                pushStyle(SpanStyle(color = accentColor))
                append(line)
                pop()
            }
            line.contains("[installed]") || line.contains("[ON ]") || line.contains("[OK ") || line.contains("[PASS]") -> {
                pushStyle(SpanStyle(color = promptColor))
                append(line)
                pop()
            }
            line.contains("[available]") || line.contains("[OFF]") || line.contains("[WARN]") || line.contains("[UPDATE]") -> {
                pushStyle(SpanStyle(color = warnColor))
                append(line)
                pop()
            }
            else -> appendInlineHighlights(line, defaultColor, cmdColor, accentColor, warnColor, promptColor, errColor)
        }
    }

    private fun AnnotatedString.Builder.appendInlineHighlights(
        line: String,
        defaultColor: Color,
        cmdColor: Color,
        accentColor: Color,
        warnColor: Color,
        promptColor: Color,
        errColor: Color,
    ) {
        val matches = inlineTokenRegex.findAll(line).toList()
        if (matches.isEmpty()) {
            pushStyle(SpanStyle(color = defaultColor))
            append(line)
            pop()
            return
        }
        var cursor = 0
        for (m in matches) {
            if (m.range.first > cursor) {
                pushStyle(SpanStyle(color = defaultColor))
                append(line.substring(cursor, m.range.first))
                pop()
            }
            val token = m.value
            val color = when {
                token.startsWith("http") -> cmdColor
                token.startsWith("127.0.0.1") -> warnColor
                token == "[PASS]" || token == "[OK]" || token == "[CLEAN]" -> promptColor
                token == "[WARN]" || token == "[UPDATE]" -> warnColor
                token == "[FAIL]" -> errColor
                token == "[SPARSE]" || token == "[BRIDGE]" || token == "[UPGRADE]" -> cmdColor
                else -> accentColor
            }
            pushStyle(
                SpanStyle(
                    color = color,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (token.startsWith("http")) TextDecoration.Underline else TextDecoration.None,
                )
            )
            append(token)
            pop()
            cursor = m.range.last + 1
        }
        if (cursor < line.length) {
            pushStyle(SpanStyle(color = defaultColor))
            append(line.substring(cursor))
            pop()
        }
    }

    private fun AnnotatedString.Builder.appendEscapedLine(
        line: String,
        defaultColor: Color,
        theme: TerminalColorTheme,
    ) {
        val oscMatches = osc8Regex.findAll(line).toList()
        if (oscMatches.isEmpty()) {
            appendSgrLine(line, defaultColor, theme)
            return
        }
        var cursor = 0
        for (m in oscMatches) {
            if (m.range.first > cursor) {
                appendSgrLine(line.substring(cursor, m.range.first), defaultColor, theme)
            }
            val url = m.groupValues[1].trim()
            val label = m.groupValues[2].ifEmpty { url }
            if (url.isNotEmpty()) {
                pushStringAnnotation(tag = "URL", annotation = url)
                pushStyle(
                    SpanStyle(
                        color = Color(theme.commandHex),
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                    )
                )
                append(label)
                pop()
                pop()
            } else {
                append(label)
            }
            cursor = m.range.last + 1
        }
        if (cursor < line.length) {
            appendSgrLine(line.substring(cursor), defaultColor, theme)
        }
    }

    private fun AnnotatedString.Builder.appendSgrLine(
        line: String,
        defaultColor: Color,
        theme: TerminalColorTheme,
    ) {
        var curColor = defaultColor
        var curBg: Color = Color.Unspecified
        var curWeight = FontWeight.Normal
        var curStyle = FontStyle.Normal
        var isUnderline = false
        var isStrikethrough = false
        var isDim = false
        var isInverse = false
        var lastEnd = 0

        fun emitSegment(segment: String) {
            if (segment.isEmpty()) return
            val effectiveFgBase = if (isDim) curColor.copy(alpha = 0.68f) else curColor
            val fg = if (isInverse) {
                if (curBg != Color.Unspecified) curBg else Color(theme.backgroundHex)
            } else {
                effectiveFgBase
            }
            val bg = if (isInverse) effectiveFgBase else curBg
            val decoration = when {
                isUnderline && isStrikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                isUnderline -> TextDecoration.Underline
                isStrikethrough -> TextDecoration.LineThrough
                else -> TextDecoration.None
            }
            pushStyle(
                SpanStyle(
                    color = fg,
                    background = bg,
                    fontWeight = curWeight,
                    fontStyle = curStyle,
                    textDecoration = decoration,
                )
            )
            append(segment)
            pop()
        }

        for (match in sgrRegex.findAll(line)) {
            if (match.range.first > lastEnd) {
                emitSegment(line.substring(lastEnd, match.range.first))
            }
            val codes = match.groupValues[1].split(';').mapNotNull { it.toIntOrNull() }
            if (codes.isEmpty() || 0 in codes) {
                curColor = defaultColor
                curBg = Color.Unspecified
                curWeight = FontWeight.Normal
                curStyle = FontStyle.Normal
                isUnderline = false
                isStrikethrough = false
                isDim = false
                isInverse = false
            } else {
                var idx = 0
                while (idx < codes.size) {
                    when (val code = codes[idx]) {
                        1 -> curWeight = FontWeight.Bold
                        2 -> isDim = true
                        3 -> curStyle = FontStyle.Italic
                        4 -> isUnderline = true
                        7 -> isInverse = true
                        9 -> isStrikethrough = true
                        22 -> {
                            curWeight = FontWeight.Normal
                            isDim = false
                        }
                        23 -> curStyle = FontStyle.Normal
                        24 -> isUnderline = false
                        27 -> isInverse = false
                        29 -> isStrikethrough = false
                        30 -> curColor = QazMuted
                        31, 91 -> curColor = Color(theme.errorHex)
                        32, 92 -> curColor = Color(theme.promptHex)
                        33, 93 -> curColor = Color(theme.warningHex)
                        34, 94 -> curColor = Color(0xFF69A8FF)
                        35, 95 -> curColor = Color(theme.accentHex)
                        36, 96 -> curColor = Color(theme.commandHex)
                        37, 97 -> curColor = Color(theme.defaultTextHex)
                        39 -> curColor = defaultColor
                        40 -> curBg = Color(0xFF10131C)
                        41, 101 -> curBg = Color(theme.errorHex).copy(alpha = 0.28f)
                        42, 102 -> curBg = Color(theme.promptHex).copy(alpha = 0.24f)
                        43, 103 -> curBg = Color(theme.warningHex).copy(alpha = 0.26f)
                        44, 104 -> curBg = Color(0xFF2855A8).copy(alpha = 0.35f)
                        45, 105 -> curBg = Color(theme.accentHex).copy(alpha = 0.26f)
                        46, 106 -> curBg = Color(theme.commandHex).copy(alpha = 0.24f)
                        47, 107 -> curBg = Color(theme.defaultTextHex).copy(alpha = 0.2f)
                        49 -> curBg = Color.Unspecified
                        38, 48 -> {
                            val isBg = code == 48
                            val mode = codes.getOrNull(idx + 1)
                            if (mode == 5) {
                                val paletteIdx = codes.getOrNull(idx + 2)
                                if (paletteIdx != null) {
                                    val c = xterm256Color(paletteIdx)
                                    if (isBg) curBg = c else curColor = c
                                }
                                idx += 2
                            } else if (mode == 2) {
                                val r = codes.getOrNull(idx + 2)
                                val g = codes.getOrNull(idx + 3)
                                val b = codes.getOrNull(idx + 4)
                                if (r != null && g != null && b != null) {
                                    val c = Color(
                                        red = r.coerceIn(0, 255),
                                        green = g.coerceIn(0, 255),
                                        blue = b.coerceIn(0, 255),
                                    )
                                    if (isBg) curBg = c else curColor = c
                                }
                                idx += 4
                            }
                        }
                    }
                    idx++
                }
            }
            lastEnd = match.range.last + 1
        }
        if (lastEnd < line.length) {
            emitSegment(line.substring(lastEnd))
        }
    }

    private fun xterm256Color(index: Int): Color {
        val c = index.coerceIn(0, 255)
        return when {
            c < 16 -> {
                val std = intArrayOf(
                    0x000000, 0xCD3131, 0x0DBC79, 0xE5E510,
                    0x2472C8, 0xBC3FBC, 0x11A8CD, 0xE5E5E5,
                    0x666666, 0xF14C4C, 0x23D18B, 0xF5F543,
                    0x3B8EEA, 0xD670D6, 0x29B8DB, 0xFFFFFF,
                )
                Color(0xFF000000L or std[c].toLong())
            }
            c < 232 -> {
                val n = c - 16
                val rIdx = n / 36
                val gIdx = (n % 36) / 6
                val bIdx = n % 6
                fun comp(v: Int) = if (v == 0) 0 else 55 + v * 40
                Color(red = comp(rIdx), green = comp(gIdx), blue = comp(bIdx))
            }
            else -> {
                val gray = 8 + (c - 232) * 10
                Color(red = gray, green = gray, blue = gray)
            }
        }
    }
}
