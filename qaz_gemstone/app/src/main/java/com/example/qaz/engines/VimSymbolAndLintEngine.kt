package com.example.qaz.engines

enum class VimSymbolKind(val badge: String) {
    FUNCTION("fn"),
    CLASS("cls"),
    OBJECT("obj"),
    HEADING("H#"),
    MACRO("def"),
}

data class VimSymbolOutlineItem(
    val name: String,
    val kind: VimSymbolKind,
    val oneBasedLine: Int,
    val signature: String,
)

enum class VimLintSeverity(val badge: String) {
    ERROR("ERR"),
    WARNING("WARN"),
    INFO("INFO"),
}

data class VimLintMarker(
    val oneBasedLine: Int,
    val severity: VimLintSeverity,
    val ruleId: String,
    val message: String,
)

/**
 * Qphase 15: QAZ Vim Symbol Outline, Bracket Matching Helper & Python/Code Lint Gutter Engine.
 *
 * Fully offline, zero external LSP required:
 * - Extracts structured navigable symbols (`def`, `class`, `fun`, `object`, `interface`, `struct`, Markdown headings)
 *   with exact 1-based line numbers for 1-tap jump-to-line in VimEditorScreen.
 * - Produces line-indexed safety & syntax lint markers for the Vim gutter (unbalanced brackets,
 *   missing Python header colons, dangerous `eval`/`exec`, unsupported native C-extension imports,
 *   bare `except:`, mixed tab/space indentation, and hardcoded secret literals).
 */
object VimSymbolAndLintEngine {

    private val PY_DEF_REGEX = Regex("""^\s*(?:async\s+)?def\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(([^)]*)\)""")
    private val PY_CLASS_REGEX = Regex("""^\s*class\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val KT_FUN_REGEX = Regex("""^\s*(?:suspend\s+|private\s+|internal\s+|public\s+|override\s+|inline\s+)*fun\s+(?:<[^>]+>\s*)?([A-Za-z_][A-Za-z0-9_]*)\s*\(""")
    private val KT_TYPE_REGEX = Regex("""^\s*(?:private\s+|internal\s+|public\s+|sealed\s+|data\s+|enum\s+|abstract\s+)*(class|object|interface)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val CPP_STRUCT_REGEX = Regex("""^\s*(?:typedef\s+)?(struct|class|namespace)\s+([A-Za-z_][A-Za-z0-9_:]*)""")
    private val CPP_DEFINE_REGEX = Regex("""^\s*#define\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val SH_FUNC_REGEX = Regex("""^\s*(?:function\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*\(\)\s*\{""")
    private val MD_HEADING_REGEX = Regex("""^\s{0,3}(#{1,3})\s+(.+)$""")

    private val SECRET_REGEX = Regex("""(AIza[0-9A-Za-z_\-]{20,}|Bearer\s+[A-Za-z0-9._\-]{16,}|-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----)""")
    private val PY_DANGEROUS_CALL_REGEX = Regex("""\b(eval|exec|compile|__import__)\s*\(""")
    private val PY_BLOCKED_IMPORT_REGEX = Regex("""^\s*(?:import|from)\s+(numpy|pandas|torch|tensorflow|scipy|requests|subprocess|pip)\b""")
    private val PY_BARE_EXCEPT_REGEX = Regex("""^\s*except\s*:""")
    private val PY_HEADER_REGEX = Regex("""^\s*(def|class|if|elif|else|for|while|try|except|finally|with)\b.*""")

    fun extractSymbolOutline(
        lines: List<String>,
        language: VimFileLanguage,
    ): List<VimSymbolOutlineItem> {
        val out = mutableListOf<VimSymbolOutlineItem>()
        lines.forEachIndexed { idx, raw ->
            val lineNum = idx + 1
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            when (language) {
                VimFileLanguage.PYTHON -> {
                    PY_CLASS_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[1], VimSymbolKind.CLASS, lineNum, trimmed.take(64))
                    } ?: PY_DEF_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[1], VimSymbolKind.FUNCTION, lineNum, trimmed.take(64))
                    }
                }
                VimFileLanguage.KOTLIN -> {
                    KT_TYPE_REGEX.find(raw)?.let { m ->
                        val kind = if (m.groupValues[1] == "object") VimSymbolKind.OBJECT else VimSymbolKind.CLASS
                        out += VimSymbolOutlineItem(m.groupValues[2], kind, lineNum, trimmed.take(64))
                    } ?: KT_FUN_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[1], VimSymbolKind.FUNCTION, lineNum, trimmed.take(64))
                    }
                }
                VimFileLanguage.CPP -> {
                    CPP_STRUCT_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[2], VimSymbolKind.CLASS, lineNum, trimmed.take(64))
                    } ?: CPP_DEFINE_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[1], VimSymbolKind.MACRO, lineNum, trimmed.take(64))
                    }
                }
                VimFileLanguage.SHELL -> {
                    SH_FUNC_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[1], VimSymbolKind.FUNCTION, lineNum, trimmed.take(64))
                    }
                }
                VimFileLanguage.MARKDOWN -> {
                    MD_HEADING_REGEX.find(raw)?.let { m ->
                        val level = m.groupValues[1].length
                        val title = m.groupValues[2].trim().take(48)
                        out += VimSymbolOutlineItem(title, VimSymbolKind.HEADING, lineNum, "H$level $title")
                    }
                }
                else -> {
                    // Generic fallback for plain/json/yaml: recognize Markdown headings or def/fun/class
                    MD_HEADING_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[2].trim().take(48), VimSymbolKind.HEADING, lineNum, trimmed.take(64))
                    } ?: PY_DEF_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[1], VimSymbolKind.FUNCTION, lineNum, trimmed.take(64))
                    } ?: KT_FUN_REGEX.find(raw)?.let { m ->
                        out += VimSymbolOutlineItem(m.groupValues[1], VimSymbolKind.FUNCTION, lineNum, trimmed.take(64))
                    }
                }
            }
        }
        return out.take(120)
    }

    fun lintBuffer(
        lines: List<String>,
        language: VimFileLanguage,
    ): List<VimLintMarker> {
        val markers = mutableListOf<VimLintMarker>()
        val openStack = ArrayDeque<Pair<Char, Int>>()
        val matching = mapOf(')' to '(', ']' to '[', '}' to '{')

        lines.forEachIndexed { idx, raw ->
            val lineNum = idx + 1
            val trimmed = raw.trim()
            val strippedComment = stripInlineComment(raw, language)

            // 1. Secret / credential leak check (all languages)
            if (SECRET_REGEX.containsMatchIn(raw)) {
                markers += VimLintMarker(
                    oneBasedLine = lineNum,
                    severity = VimLintSeverity.ERROR,
                    ruleId = "QAZ-LINT-001",
                    message = "Potential hardcoded secret or private key detected — move to secure config.",
                )
            }

            // 2. Bracket balance scan (skip strings)
            var inSingle = false
            var inDouble = false
            var escaped = false
            for (ch in strippedComment) {
                if (escaped) {
                    escaped = false
                    continue
                }
                if (ch == '\\') {
                    escaped = true
                    continue
                }
                if (ch == '\'' && !inDouble) {
                    inSingle = !inSingle
                    continue
                }
                if (ch == '"' && !inSingle) {
                    inDouble = !inDouble
                    continue
                }
                if (inSingle || inDouble) continue
                when (ch) {
                    '(', '[', '{' -> openStack.addLast(ch to lineNum)
                    ')', ']', '}' -> {
                        val expected = matching[ch]
                        if (openStack.isEmpty() || openStack.last().first != expected) {
                            markers += VimLintMarker(
                                oneBasedLine = lineNum,
                                severity = VimLintSeverity.ERROR,
                                ruleId = "QAZ-LINT-002",
                                message = "Unmatched closing bracket '$ch'.",
                            )
                        } else {
                            openStack.removeLast()
                        }
                    }
                }
            }

            // 3. Python-specific safety & syntax lint checks
            if (language == VimFileLanguage.PYTHON && trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                val leading = raw.takeWhile { it == ' ' || it == '\t' }
                if ('\t' in leading && ' ' in leading) {
                    markers += VimLintMarker(
                        oneBasedLine = lineNum,
                        severity = VimLintSeverity.WARNING,
                        ruleId = "QAZ-LINT-003",
                        message = "Mixed tabs and spaces in indentation.",
                    )
                }

                PY_DANGEROUS_CALL_REGEX.find(strippedComment)?.let { m ->
                    markers += VimLintMarker(
                        oneBasedLine = lineNum,
                        severity = VimLintSeverity.ERROR,
                        ruleId = "QAZ-PY-001",
                        message = "Dynamic execution '${m.groupValues[1]}()' is blocked in QAZ offline Python sandbox.",
                    )
                }

                PY_BLOCKED_IMPORT_REGEX.find(strippedComment)?.let { m ->
                    val mod = m.groupValues[1]
                    val alt = when (mod) {
                        "numpy", "scipy" -> "qaz_math / qaz_statistics"
                        "pandas" -> "qaz_csv / qaz_statistics"
                        "requests" -> "offline-first qaz_json (no cloud calls)"
                        "subprocess" -> "QAZ Terminal builtins / qaz_os"
                        else -> "bundled qaz_* modules (qaz-py ls)"
                    }
                    markers += VimLintMarker(
                        oneBasedLine = lineNum,
                        severity = VimLintSeverity.WARNING,
                        ruleId = "QAZ-PY-002",
                        message = "Module '$mod' is unavailable offline — use $alt.",
                    )
                }

                if (PY_BARE_EXCEPT_REGEX.containsMatchIn(strippedComment)) {
                    markers += VimLintMarker(
                        oneBasedLine = lineNum,
                        severity = VimLintSeverity.WARNING,
                        ruleId = "QAZ-PY-003",
                        message = "Bare 'except:' catches system exits — prefer 'except Exception:'.",
                    )
                }

                val codePart = strippedComment.trimEnd()
                if (PY_HEADER_REGEX.matches(codePart) &&
                    !codePart.endsWith(":") &&
                    !codePart.endsWith("\\") &&
                    !codePart.endsWith("(") &&
                    !codePart.endsWith(",") &&
                    !codePart.startsWith("if ") // skip inline ternary checks if no unmatched header; check cleanly below
                ) {
                    val kw = PY_HEADER_REGEX.find(codePart)?.groupValues?.getOrNull(1).orEmpty()
                    if (kw in setOf("def", "class", "elif", "else", "for", "while", "try", "except", "finally", "with")) {
                        markers += VimLintMarker(
                            oneBasedLine = lineNum,
                            severity = VimLintSeverity.ERROR,
                            ruleId = "QAZ-PY-004",
                            message = "Python '$kw' block header appears to be missing a trailing ':'.",
                        )
                    }
                } else if (codePart.startsWith("if ") && !codePart.contains(" else ") && !codePart.endsWith(":") && !codePart.endsWith("\\") && !codePart.endsWith("(")) {
                    markers += VimLintMarker(
                        oneBasedLine = lineNum,
                        severity = VimLintSeverity.ERROR,
                        ruleId = "QAZ-PY-004",
                        message = "Python 'if' statement appears to be missing a trailing ':'.",
                    )
                }
            }

            if (raw.contains("TODO") || raw.contains("FIXME")) {
                markers += VimLintMarker(
                    oneBasedLine = lineNum,
                    severity = VimLintSeverity.INFO,
                    ruleId = "QAZ-LINT-005",
                    message = "Open TODO/FIXME note on line $lineNum.",
                )
            }
        }

        // Report remaining unclosed brackets
        openStack.forEach { (openCh, openLine) ->
            markers += VimLintMarker(
                oneBasedLine = openLine,
                severity = VimLintSeverity.ERROR,
                ruleId = "QAZ-LINT-002",
                message = "Unclosed opening bracket '$openCh' opened on line $openLine.",
            )
        }

        return markers
            .distinctBy { Triple(it.oneBasedLine, it.ruleId, it.message) }
            .sortedWith(compareBy<VimLintMarker> { it.oneBasedLine }.thenBy { it.severity.ordinal })
            .take(120)
    }

    fun formatOutlineAndLintReport(
        fileLabel: String,
        language: VimFileLanguage,
        outline: List<VimSymbolOutlineItem>,
        markers: List<VimLintMarker>,
    ): String = buildString {
        appendLine("=== QAZ VIM OUTLINE & LINT REPORT (Qphase 15 · $fileLabel · ${language.label}) ===")
        appendLine("Symbols (${outline.size}):")
        if (outline.isEmpty()) {
            appendLine("  (No structured symbols detected)")
        } else {
            outline.take(30).forEach { s ->
                appendLine("  L${s.oneBasedLine.toString().padStart(3, ' ')} [${s.kind.badge.padEnd(3)}] ${s.name}")
            }
        }
        val errCount = markers.count { it.severity == VimLintSeverity.ERROR }
        val warnCount = markers.count { it.severity == VimLintSeverity.WARNING }
        appendLine("Lint Gutter (${markers.size} · $errCount ERR, $warnCount WARN):")
        if (markers.isEmpty()) {
            appendLine("  [PASS] Zero syntax or safety lint issues.")
        } else {
            markers.take(30).forEach { m ->
                appendLine("  L${m.oneBasedLine.toString().padStart(3, ' ')} [${m.severity.badge.padEnd(4)}] ${m.ruleId}: ${m.message}")
            }
        }
    }.trimEnd()

    private fun stripInlineComment(raw: String, language: VimFileLanguage): String {
        val commentPrefix = when (language) {
            VimFileLanguage.PYTHON, VimFileLanguage.SHELL, VimFileLanguage.YAML -> "#"
            VimFileLanguage.KOTLIN, VimFileLanguage.CPP -> "//"
            else -> return raw
        }
        var inSingle = false
        var inDouble = false
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\'' && !inDouble) inSingle = !inSingle
            else if (ch == '"' && !inSingle) inDouble = !inDouble
            else if (!inSingle && !inDouble && raw.startsWith(commentPrefix, i)) {
                return raw.substring(0, i)
            }
            i++
        }
        return raw
    }
}
