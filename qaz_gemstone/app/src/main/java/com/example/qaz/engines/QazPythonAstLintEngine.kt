package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazPyLintSeverity {
    ERROR,
    WARNING,
    INFO,
}

data class QazPyAstDiagnostic(
    val ruleId: String,
    val line: Int,
    val severity: QazPyLintSeverity,
    val message: String,
)

data class QazPyAstAnalysisResult(
    val lineCount: Int,
    val symbolCount: Int,
    val diagnostics: List<QazPyAstDiagnostic>,
    val durationMicros: Long,
) {
    val errorCount: Int get() = diagnostics.count { it.severity == QazPyLintSeverity.ERROR }
    val warningCount: Int get() = diagnostics.count { it.severity == QazPyLintSeverity.WARNING }
    val clean: Boolean get() = errorCount == 0
}

data class QazPyAstSelfTestReport(
    val cleanSnippetPassed: Boolean,
    val syntaxErrorCaught: Boolean,
    val sandboxCallCaught: Boolean,
    val secretLiteralCaught: Boolean,
    val auditFile: File,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = cleanSnippetPassed && syntaxErrorCaught && sandboxCallCaught && secretLiteralCaught
}

/**
 * QE.0151–QE.0160 [python_ast]: AST-Aware Python Syntax Diagnostics & Lint Rules Engine.
 *
 * Performs pure-Kotlin structural syntax and security linting over Python source:
 * unbalanced delimiters/quotes, missing block colons, mixed tab/space indentation,
 * prohibited dynamic execution calls (`eval`, `exec`, `ctypes`, `subprocess`, `__import__`),
 * and hardcoded secret tokens, with bounded line limits and atomic Tier 1 audit persistence.
 */
object QazPythonAstLintEngine {

    private const val AUDIT_FILE = "qe_python_ast_lint.json"
    private const val MAX_LINES = 5_000

    private val BLOCK_PREFIX_REGEX = Regex("""^(def|class|if|elif|else|for|while|try|except|finally|with)\b.*""")
    private val SYMBOL_DEF_REGEX = Regex("""^(def|class)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val DANGEROUS_CALL_REGEX = Regex("""\b(eval|exec|__import__|ctypes|subprocess|os\.system)\s*\(?""")
    private val SECRET_LITERAL_REGEX = Regex("""(?i)(api_key|secret_key|password|bearer)\s*=\s*["'][^"']{8,}["']""")

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun analyzeSource(source: String): QazPyAstAnalysisResult {
        val startNs = System.nanoTime()
        val lines = source.replace("\r\n", "\n").split("\n")
        val diagnostics = mutableListOf<QazPyAstDiagnostic>()

        if (lines.size > MAX_LINES) {
            diagnostics += QazPyAstDiagnostic(
                ruleId = "PY-BOUND-001",
                line = MAX_LINES,
                severity = QazPyLintSeverity.ERROR,
                message = "Source exceeds bounded $MAX_LINES line analysis limit",
            )
            val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
            return QazPyAstAnalysisResult(lines.size, 0, diagnostics, micros)
        }

        val delimiterStack = ArrayDeque<Pair<Char, Int>>()
        var symbols = 0

        lines.forEachIndexed { idx, rawLine ->
            val lineNum = idx + 1
            if (rawLine.startsWith("\t") || (rawLine.startsWith(" ") && rawLine.takeWhile { it == ' ' || it == '\t' }.contains('\t'))) {
                diagnostics += QazPyAstDiagnostic(
                    ruleId = "PY-INDENT-001",
                    line = lineNum,
                    severity = QazPyLintSeverity.WARNING,
                    message = "Mixed tabs/spaces indentation; use 4 spaces",
                )
            }

            val stripped = stripLineComment(rawLine).trim()
            if (stripped.isEmpty()) return@forEachIndexed

            if (SYMBOL_DEF_REGEX.containsMatchIn(stripped)) {
                symbols += 1
            }

            // Missing colon on single-line block headers
            if (BLOCK_PREFIX_REGEX.matches(stripped) &&
                !stripped.endsWith(":") &&
                !stripped.endsWith("\\") &&
                !stripped.contains(" if ") // skip ternary inline expressions
            ) {
                val kw = stripped.substringBefore(' ').substringBefore('(').substringBefore(':')
                if (kw in setOf("def", "class", "if", "elif", "else", "for", "while", "try", "except", "finally", "with")) {
                    diagnostics += QazPyAstDiagnostic(
                        ruleId = "PY-SYNTAX-001",
                        line = lineNum,
                        severity = QazPyLintSeverity.ERROR,
                        message = "Block statement '$kw' is missing a trailing ':'",
                    )
                }
            }

            // Sandbox security rule
            val badCall = DANGEROUS_CALL_REGEX.find(stripped)
            if (badCall != null) {
                diagnostics += QazPyAstDiagnostic(
                    ruleId = "PY-SEC-001",
                    line = lineNum,
                    severity = QazPyLintSeverity.ERROR,
                    message = "Prohibited sandbox call '${badCall.groupValues[1]}' blocked under QAZ policy",
                )
            }

            // Hardcoded secret rule
            if (SECRET_LITERAL_REGEX.containsMatchIn(stripped)) {
                diagnostics += QazPyAstDiagnostic(
                    ruleId = "PY-SEC-002",
                    line = lineNum,
                    severity = QazPyLintSeverity.WARNING,
                    message = "Possible hardcoded credential literal detected; use redacted runtime config",
                )
            }

            // Delimiter balance scan (ignoring string contents)
            var inSingle = false
            var inDouble = false
            var escaped = false
            for (ch in stripped) {
                if (escaped) {
                    escaped = false
                    continue
                }
                if (ch == '\\' && (inSingle || inDouble)) {
                    escaped = true
                    continue
                }
                when {
                    ch == '\'' && !inDouble -> inSingle = !inSingle
                    ch == '"' && !inSingle -> inDouble = !inDouble
                    !inSingle && !inDouble -> when (ch) {
                        '(', '[', '{' -> delimiterStack.addLast(ch to lineNum)
                        ')', ']', '}' -> {
                            val expectedOpen = when (ch) {
                                ')' -> '('
                                ']' -> '['
                                else -> '{'
                            }
                            if (delimiterStack.isEmpty() || delimiterStack.last().first != expectedOpen) {
                                diagnostics += QazPyAstDiagnostic(
                                    ruleId = "PY-SYNTAX-002",
                                    line = lineNum,
                                    severity = QazPyLintSeverity.ERROR,
                                    message = "Unmatched closing delimiter '$ch'",
                                )
                            } else {
                                delimiterStack.removeLast()
                            }
                        }
                    }
                }
            }
            if (inSingle || inDouble) {
                diagnostics += QazPyAstDiagnostic(
                    ruleId = "PY-SYNTAX-003",
                    line = lineNum,
                    severity = QazPyLintSeverity.ERROR,
                    message = "Unterminated string literal",
                )
            }
        }

        while (delimiterStack.isNotEmpty()) {
            val (openCh, openLine) = delimiterStack.removeLast()
            diagnostics += QazPyAstDiagnostic(
                ruleId = "PY-SYNTAX-002",
                line = openLine,
                severity = QazPyLintSeverity.ERROR,
                message = "Unclosed delimiter '$openCh'",
            )
        }

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return QazPyAstAnalysisResult(
            lineCount = lines.size,
            symbolCount = symbols,
            diagnostics = diagnostics,
            durationMicros = micros,
        )
    }

    private fun stripLineComment(line: String): String {
        var inSingle = false
        var inDouble = false
        var escaped = false
        for (i in line.indices) {
            val ch = line[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && (inSingle || inDouble)) {
                escaped = true
                continue
            }
            when {
                ch == '\'' && !inDouble -> inSingle = !inSingle
                ch == '"' && !inSingle -> inDouble = !inDouble
                ch == '#' && !inSingle && !inDouble -> return line.substring(0, i)
            }
        }
        return line
    }

    fun runSelfTestAudit(context: Context): QazPyAstSelfTestReport {
        val startNs = System.nanoTime()
        val cleanRes = analyzeSource(
            """
            import qaz_math
            def compute(a, b):
                return qaz_math.gcd(a, b)
            print(compute(144, 60))
            """.trimIndent(),
        )
        val syntaxRes = analyzeSource(
            """
            def broken(a, b)
                return (a + b
            """.trimIndent(),
        )
        val sandboxRes = analyzeSource("eval('1+1')\nimport subprocess\n")
        val secretRes = analyzeSource("api_key = \"super_secret_token_999\"\n")

        val cleanOk = cleanRes.clean && cleanRes.symbolCount == 1
        val syntaxCaught = syntaxRes.diagnostics.any { it.ruleId == "PY-SYNTAX-001" } &&
            syntaxRes.diagnostics.any { it.ruleId == "PY-SYNTAX-002" }
        val sandboxCaught = sandboxRes.diagnostics.any { it.ruleId == "PY-SEC-001" }
        val secretCaught = secretRes.diagnostics.any { it.ruleId == "PY-SEC-002" }

        val file = auditFile(context)
        val payload = JSONObject()
            .put("schema", "qaz-qe-python-ast-lint-v1")
            .put("auditedAtMs", System.currentTimeMillis())
            .put("cleanSnippetPassed", cleanOk)
            .put("syntaxErrorCaught", syntaxCaught)
            .put("sandboxCallCaught", sandboxCaught)
            .put("secretLiteralCaught", secretCaught)
            .put(
                "rules",
                JSONArray(listOf("PY-BOUND-001", "PY-INDENT-001", "PY-SYNTAX-001", "PY-SYNTAX-002", "PY-SYNTAX-003", "PY-SEC-001", "PY-SEC-002")),
            )
        QazAtomicPersistenceEngine.writeJsonAtomic(file, payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0151_python_ast_lint",
            summary = "AST lint: clean=$cleanOk syntax=$syntaxCaught sandbox=$sandboxCaught secret=$secretCaught",
            outcome = if (cleanOk && syntaxCaught && sandboxCaught && secretCaught) "OK" else "WARN",
        )
        return QazPyAstSelfTestReport(
            cleanSnippetPassed = cleanOk,
            syntaxErrorCaught = syntaxCaught,
            sandboxCallCaught = sandboxCaught,
            secretLiteralCaught = secretCaught,
            auditFile = file,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazPyAstSelfTestReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0151–QE.0160) — AST SYNTAX DIAGNOSTICS & LINT ===")
        appendLine("Checks : CleanOK=${report.cleanSnippetPassed} · SyntaxCaught=${report.syntaxErrorCaught} · SandboxBlocked=${report.sandboxCallCaught} · SecretFlagged=${report.secretLiteralCaught}")
        appendLine("Status : ${if (report.allPassed) "PASS (AST LINT RULES VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage  : qaz-qe-pyast [audit | lint <code>]")
    }
}
