package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class QazChainOperator(val symbol: String) {
    NONE(""),
    AND("&&"),
    OR("||"),
    SEQ(";"),
}

data class QazRedirectSpec(
    val append: Boolean,
    val targetPath: String,
)

data class QazPipelineGroup(
    val stages: List<List<String>>,
    val redirect: QazRedirectSpec?,
    val linkFromPrev: QazChainOperator,
)

data class QazPipelineExecutionResult(
    val commandLine: String,
    val exitCode: Int,
    val stdout: String,
    val groupsEvaluated: Int,
    val stagesExecuted: Int,
    val redirectedPath: String?,
    val blockedReason: String?,
) {
    val succeeded: Boolean get() = exitCode == 0 && blockedReason == null
}

data class QazPipelineAuditReport(
    val passedChecks: Int,
    val totalChecks: Int,
    val pipeChainVerified: Boolean,
    val shortCircuitVerified: Boolean,
    val redirectContainmentVerified: Boolean,
    val stageCapGuardVerified: Boolean,
    val durationMicros: Long,
) {
    val allPassed: Boolean get() = passedChecks == totalChecks
}

/**
 * QE.0221–QE.0230 [term_pipes]: UNIX Pipe, Redirection & Exit-Code Chaining Semantics Engine.
 *
 * Parses and evaluates bounded UNIX pipelines (`|`), logical chains (`&&`, `||`, `;`), and
 * canonical-tier file redirection (`>`, `>>`) with strict POSIX exit-code propagation, stage cap
 * enforcement (`<= 8` stages), and L1-protected canonical containment validation.
 */
object QazShellPipelineSemanticsEngine {

    const val SCHEMA_VERSION: String = "qaz-shell-pipes-v1"
    const val MAX_PIPELINE_STAGES: Int = 8
    private const val AUDIT_FILE = "qe_shell_pipeline_audit.json"

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun parseCommandLine(line: String): Result<List<QazPipelineGroup>> {
        val tokens = tokenize(line).getOrElse { return Result.failure(it) }
        if (tokens.isEmpty()) return Result.failure(IllegalArgumentException("Empty command line"))

        val groups = mutableListOf<QazPipelineGroup>()
        var currentStages = mutableListOf<MutableList<String>>()
        var currentArgs = mutableListOf<String>()
        var currentRedirect: QazRedirectSpec? = null
        var pendingOp = QazChainOperator.NONE
        var totalStageCount = 0

        fun flushGroup(nextOp: QazChainOperator): Result<Unit> {
            if (currentArgs.isNotEmpty()) {
                currentStages += currentArgs
                currentArgs = mutableListOf()
            }
            if (currentStages.isEmpty()) {
                return Result.failure(IllegalArgumentException("Empty command segment before operator"))
            }
            totalStageCount += currentStages.size
            if (totalStageCount > MAX_PIPELINE_STAGES) {
                return Result.failure(IllegalArgumentException("Pipeline exceeds max $MAX_PIPELINE_STAGES stages"))
            }
            groups += QazPipelineGroup(
                stages = currentStages.map { it.toList() },
                redirect = currentRedirect,
                linkFromPrev = pendingOp,
            )
            currentStages = mutableListOf()
            currentRedirect = null
            pendingOp = nextOp
            return Result.success(Unit)
        }

        var i = 0
        while (i < tokens.size) {
            when (val tok = tokens[i]) {
                "|" -> {
                    if (currentArgs.isEmpty()) {
                        return Result.failure(IllegalArgumentException("Unexpected pipe '|' with empty stage"))
                    }
                    currentStages += currentArgs
                    currentArgs = mutableListOf()
                }
                "&&" -> flushGroup(QazChainOperator.AND).getOrElse { return Result.failure(it) }
                "||" -> flushGroup(QazChainOperator.OR).getOrElse { return Result.failure(it) }
                ";" -> flushGroup(QazChainOperator.SEQ).getOrElse { return Result.failure(it) }
                ">", ">>" -> {
                    if (i + 1 >= tokens.size) {
                        return Result.failure(IllegalArgumentException("Missing redirection target after '$tok'"))
                    }
                    val target = tokens[i + 1]
                    if (target in setOf("|", "&&", "||", ";", ">", ">>")) {
                        return Result.failure(IllegalArgumentException("Invalid redirection target '$target'"))
                    }
                    currentRedirect = QazRedirectSpec(append = tok == ">>", targetPath = target)
                    i++
                }
                else -> currentArgs += tok
            }
            i++
        }
        flushGroup(QazChainOperator.NONE).getOrElse { return Result.failure(it) }
        return Result.success(groups)
    }

    fun evaluate(
        context: Context,
        commandLine: String,
        activeTier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        allowFileWrite: Boolean = true,
    ): QazPipelineExecutionResult {
        val groups = parseCommandLine(commandLine).getOrElse { err ->
            return QazPipelineExecutionResult(
                commandLine = commandLine,
                exitCode = 2,
                stdout = "",
                groupsEvaluated = 0,
                stagesExecuted = 0,
                redirectedPath = null,
                blockedReason = err.message ?: "Parse error",
            )
        }

        var lastExit = 0
        var groupsRun = 0
        var stagesRun = 0
        val aggregateOut = StringBuilder()
        var lastRedirectPath: String? = null

        for (group in groups) {
            val shouldRun = when (group.linkFromPrev) {
                QazChainOperator.NONE, QazChainOperator.SEQ -> true
                QazChainOperator.AND -> lastExit == 0
                QazChainOperator.OR -> lastExit != 0
            }
            if (!shouldRun) continue

            groupsRun++
            var stream = ""
            var groupExit = 0
            for (stage in group.stages) {
                stagesRun++
                val (code, out) = evalBuiltinStage(stage, stream)
                groupExit = code
                stream = out
            }
            lastExit = groupExit

            val redir = group.redirect
            if (redir != null) {
                if (activeTier == IsolationTier.TIER_1_SANDBOX_ROOT) {
                    return QazPipelineExecutionResult(
                        commandLine = commandLine,
                        exitCode = 126,
                        stdout = "",
                        groupsEvaluated = groupsRun,
                        stagesExecuted = stagesRun,
                        redirectedPath = null,
                        blockedReason = "Redirection into Tier 1 (L1) sandbox root is prohibited",
                    )
                }
                val containment = QazCanonicalTierContainmentEngine.evaluatePath(
                    context = context,
                    tier = activeTier,
                    rawRelativePath = redir.targetPath,
                    recordAudit = true,
                )
                if (!containment.allowed || containment.canonicalPath == null) {
                    return QazPipelineExecutionResult(
                        commandLine = commandLine,
                        exitCode = 126,
                        stdout = "",
                        groupsEvaluated = groupsRun,
                        stagesExecuted = stagesRun,
                        redirectedPath = null,
                        blockedReason = containment.blockReason ?: "Containment policy rejected redirection path",
                    )
                }
                if (allowFileWrite) {
                    val outFile = File(QazTerminalHome.tierDir(context, activeTier), redir.targetPath)
                    val merged = if (redir.append && outFile.isFile) {
                        outFile.readText(Charsets.UTF_8) + stream
                    } else {
                        stream
                    }
                    QazAtomicPersistenceEngine.writeTextAtomic(outFile, merged)
                    lastRedirectPath = redir.targetPath
                }
            } else if (stream.isNotEmpty()) {
                if (aggregateOut.isNotEmpty() && !aggregateOut.endsWith("\n")) {
                    aggregateOut.append("\n")
                }
                aggregateOut.append(stream)
            }
        }

        return QazPipelineExecutionResult(
            commandLine = commandLine,
            exitCode = lastExit,
            stdout = aggregateOut.toString(),
            groupsEvaluated = groupsRun,
            stagesExecuted = stagesRun,
            redirectedPath = lastRedirectPath,
            blockedReason = null,
        )
    }

    fun runPipelineAudit(context: Context): QazPipelineAuditReport {
        val startNs = System.nanoTime()
        var passed = 0
        val total = 5

        // 1. Multi-stage pipe transformation
        val pipeRes = evaluate(context, "echo \"qaz gemstone\" | upper | wc")
        val pipeOk = pipeRes.succeeded && pipeRes.stdout.contains("words=2") && pipeRes.stagesExecuted == 3
        if (pipeOk) passed++

        // 2. && and || exit-code short-circuiting
        val andSkip = evaluate(context, "false && echo skipped || echo recovered")
        val shortCircuitOk = andSkip.succeeded && andSkip.stdout.trim() == "recovered" && andSkip.groupsEvaluated == 2
        if (shortCircuitOk) passed++

        // 3. Valid Tier 3 redirection + append
        val writeRes = evaluate(context, "echo \"line1\" > reports/qe_pipe_probe.txt && echo \"line2\" >> reports/qe_pipe_probe.txt")
        val probeFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "reports/qe_pipe_probe.txt")
        val writeOk = writeRes.succeeded && probeFile.isFile && probeFile.readText().contains("line2")
        if (writeOk) passed++

        // 4. Traversal & Tier 1 overwrite containment block
        val escapeBlocked = evaluate(context, "echo hacked > ../../etc/passwd").blockedReason != null
        val tier1Blocked = evaluate(
            context = context,
            commandLine = "echo hacked > evolution/corrupt.json",
            activeTier = IsolationTier.TIER_1_SANDBOX_ROOT,
        ).blockedReason != null
        val containmentOk = escapeBlocked && tier1Blocked
        if (containmentOk) passed++

        // 5. Stage cap (>8 stages) rejected
        val overCap = "echo a | upper | lower | upper | lower | upper | lower | upper | lower"
        val capBlocked = evaluate(context, overCap).blockedReason != null
        if (capBlocked) passed++

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("passedChecks", passed)
                .put("totalChecks", total)
                .put("pipeChainVerified", pipeOk)
                .put("shortCircuitVerified", shortCircuitOk)
                .put("redirectContainmentVerified", containmentOk)
                .put("stageCapGuardVerified", capBlocked)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "qe0221_term_pipes_audit",
            summary = "Shell pipeline audit: $passed/$total passed (pipes=$pipeOk, shortCircuit=$shortCircuitOk, containment=$containmentOk, capGuard=$capBlocked)",
            outcome = if (passed == total) "OK" else "WARN",
        )

        return QazPipelineAuditReport(
            passedChecks = passed,
            totalChecks = total,
            pipeChainVerified = pipeOk,
            shortCircuitVerified = shortCircuitOk,
            redirectContainmentVerified = containmentOk,
            stageCapGuardVerified = capBlocked,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazPipelineAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0221–QE.0230) — UNIX PIPES & REDIRECTION ENGINE ===")
        appendLine("Semantics  : ${report.passedChecks}/${report.totalChecks} checks PASSED (${if (report.allPassed) "PASS" else "WARN"})")
        appendLine("Pipes      : Multi-stage '|' pipeline=${report.pipeChainVerified} · Stage ceiling=$MAX_PIPELINE_STAGES (guard=${report.stageCapGuardVerified})")
        appendLine("Chaining   : POSIX exit-code && / || / ; short-circuit=${report.shortCircuitVerified}")
        appendLine("Security   : Traversal + L1 overwrite redirect block=${report.redirectContainmentVerified} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-pipes [audit | eval <pipeline>]")
    }

    private fun evalBuiltinStage(stage: List<String>, stdin: String): Pair<Int, String> {
        val cmd = stage.firstOrNull()?.lowercase(Locale.US).orEmpty()
        val args = stage.drop(1)
        return when (cmd) {
            "echo" -> 0 to (args.joinToString(" ") + "\n")
            "true" -> 0 to ""
            "false" -> 1 to ""
            "upper" -> 0 to stdin.uppercase(Locale.US)
            "lower" -> 0 to stdin.lowercase(Locale.US)
            "trim" -> 0 to stdin.trim()
            "wc" -> {
                val lines = if (stdin.isEmpty()) 0 else stdin.trimEnd('\n').split('\n').size
                val words = stdin.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                val bytes = stdin.toByteArray(Charsets.UTF_8).size
                0 to "lines=$lines words=$words bytes=$bytes\n"
            }
            "grep" -> {
                val needle = args.firstOrNull().orEmpty()
                val matched = stdin.lines().filter { it.isNotEmpty() && it.contains(needle, ignoreCase = true) }
                if (matched.isEmpty()) 1 to "" else 0 to (matched.joinToString("\n") + "\n")
            }
            "head" -> {
                val count = args.firstOrNull()?.toIntOrNull()?.coerceIn(1, 50) ?: 5
                val out = stdin.lines().take(count).joinToString("\n")
                0 to (out + "\n")
            }
            else -> 127 to "qaz-pipes: unknown builtin stage '$cmd'\n"
        }
    }

    private fun tokenize(line: String): Result<List<String>> {
        val tokens = mutableListOf<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (quote != null) {
                if (ch == quote) {
                    quote = null
                } else {
                    cur.append(ch)
                }
                i++
                continue
            }
            when {
                ch == '"' || ch == '\'' -> {
                    quote = ch
                    i++
                }
                ch.isWhitespace() -> {
                    if (cur.isNotEmpty()) {
                        tokens += cur.toString()
                        cur.setLength(0)
                    }
                    i++
                }
                ch == '&' && i + 1 < line.length && line[i + 1] == '&' -> {
                    if (cur.isNotEmpty()) { tokens += cur.toString(); cur.setLength(0) }
                    tokens += "&&"
                    i += 2
                }
                ch == '|' && i + 1 < line.length && line[i + 1] == '|' -> {
                    if (cur.isNotEmpty()) { tokens += cur.toString(); cur.setLength(0) }
                    tokens += "||"
                    i += 2
                }
                ch == '>' && i + 1 < line.length && line[i + 1] == '>' -> {
                    if (cur.isNotEmpty()) { tokens += cur.toString(); cur.setLength(0) }
                    tokens += ">>"
                    i += 2
                }
                ch == '|' || ch == ';' || ch == '>' -> {
                    if (cur.isNotEmpty()) { tokens += cur.toString(); cur.setLength(0) }
                    tokens += ch.toString()
                    i++
                }
                else -> {
                    cur.append(ch)
                    i++
                }
            }
        }
        if (quote != null) {
            return Result.failure(IllegalArgumentException("Unclosed quote ($quote) in command line"))
        }
        if (cur.isNotEmpty()) tokens += cur.toString()
        return Result.success(tokens)
    }
}
