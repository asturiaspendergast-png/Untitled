package com.example.qaz.engines

import com.example.qaz.contracts.QazPythonRuntimeMode
import com.example.qaz.contracts.QazReplKernelIdentity
import com.example.qaz.contracts.QazReplKernelStatus
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

data class PythonReplEntry(
    val index: Int,
    val prompt: String,
    val code: String,
    val stdout: String = "",
    val resultRepr: String? = null,
    val error: String? = null,
    val elapsedMs: Long = 0L,
)

data class PythonReplSnapshot(
    val entries: List<PythonReplEntry> = emptyList(),
    val variables: Map<String, String> = emptyMap(),
    val functions: List<String> = emptyList(),
    val classes: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val nextPrompt: String = ">>> ",
    val kernelStatus: QazReplKernelStatus = QazReplKernelStatus.READY,
    val boundEnvironmentId: String = "tier4-safe-subset",
    val runtimeMode: QazPythonRuntimeMode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET,
    val restartCount: Int = 0,
)

data class PythonReplTurnResult(
    val entry: PythonReplEntry?,
    val snapshot: PythonReplSnapshot,
    val needsContinuation: Boolean = false,
)

/**
 * Persistent stateful Python REPL session layered on top of [PythonContainerEngine].
 * Retains variables, `_` last-expression binding, user-defined `def` functions,
 * `class` definitions, imports, and command history across consecutive evaluations.
 */
class QazPythonReplSession(
    private val storageRootProvider: (() -> File)? = null,
) {
    private val lock = Any()
    private val env = linkedMapOf<String, Any?>()
    private val functions = linkedMapOf<String, PythonContainerEngine.PyFunc>()
    private val entries = mutableListOf<PythonReplEntry>()
    private val history = mutableListOf<String>()
    private var nextCellIndex = 1
    private var initializedRootPath: String? = null
    private var boundEnvironmentId: String = "tier4-safe-subset"
    private var runtimeMode: QazPythonRuntimeMode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET
    private var restartCount: Int = 0
    private var lastKernelStatus: QazReplKernelStatus = QazReplKernelStatus.READY

    private fun ensureBaseEnv(storageRoot: File) {
        if (initializedRootPath != storageRoot.absolutePath) {
            env.putIfAbsent("QAZ_CONTAINER", "tier4-py-storage")
            env["QAZ_VOLUME_PATH"] = storageRoot.absolutePath
            env.putIfAbsent("QAZ_PY_RUNTIME", PythonContainerEngine.RUNTIME_LABEL)
            env["QAZ_BOUND_ENV_ID"] = boundEnvironmentId
            initializedRootPath = storageRoot.absolutePath
        }
    }

    fun bindProjectEnvironment(
        envId: String,
        mode: QazPythonRuntimeMode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET,
        workingDir: File? = null,
    ): QazReplKernelIdentity = synchronized(lock) {
        val cleanId = envId.trim().ifBlank { "tier4-safe-subset" }
        boundEnvironmentId = cleanId
        runtimeMode = mode
        env["QAZ_BOUND_ENV_ID"] = cleanId
        workingDir?.let { ensureBaseEnv(it) }
        kernelIdentityLocked()
    }

    fun kernelIdentity(): QazReplKernelIdentity = synchronized(lock) { kernelIdentityLocked() }

    private fun kernelIdentityLocked(): QazReplKernelIdentity = QazReplKernelIdentity(
        boundEnvironmentId = boundEnvironmentId,
        runtimeMode = runtimeMode,
        interpreterLabel = if (runtimeMode == QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET) {
            PythonContainerEngine.SAFE_SCRIPT_SUBSET_LABEL
        } else {
            runtimeMode.displayLabel
        },
        workingDirectory = initializedRootPath ?: ".",
        status = lastKernelStatus,
        restartCount = restartCount,
    )

    fun isIncompleteBlock(rawCode: String): Boolean {
        val normalized = rawCode.replace("\r\n", "\n")
        val trimmedEnd = normalized.trimEnd()
        if (trimmedEnd.isEmpty()) return false

        var parenDepth = 0
        var bracketDepth = 0
        var braceDepth = 0
        var inSingle = false
        var inDouble = false
        var i = 0
        while (i < normalized.length) {
            val ch = normalized[i]
            val prev = if (i > 0) normalized[i - 1] else '\u0000'
            when {
                inSingle -> if (ch == '\'' && prev != '\\') inSingle = false
                inDouble -> if (ch == '"' && prev != '\\') inDouble = false
                ch == '#' -> {
                    val nl = normalized.indexOf('\n', i)
                    if (nl < 0) break else { i = nl + 1; continue }
                }
                ch == '\'' -> inSingle = true
                ch == '"' -> inDouble = true
                ch == '(' -> parenDepth++
                ch == ')' -> parenDepth = (parenDepth - 1).coerceAtLeast(0)
                ch == '[' -> bracketDepth++
                ch == ']' -> bracketDepth = (bracketDepth - 1).coerceAtLeast(0)
                ch == '{' -> braceDepth++
                ch == '}' -> braceDepth = (braceDepth - 1).coerceAtLeast(0)
            }
            i++
        }
        if (inSingle || inDouble || parenDepth > 0 || bracketDepth > 0 || braceDepth > 0) {
            return true
        }
        val lines = normalized.split('\n')
        val nonEmptyLines = lines.filter { it.trim().isNotEmpty() && !it.trim().startsWith("#") }
        if (nonEmptyLines.size == 1 && nonEmptyLines.first().trim().endsWith(":")) {
            return true
        }
        return false
    }

    fun evaluate(
        rawCode: String,
        storageRoot: File = storageRootProvider?.invoke() ?: File("."),
        maxSteps: Int = 25_000,
        maxElapsedMs: Long = PythonContainerEngine.DEFAULT_TIMEOUT_MS,
        cancelFlag: AtomicBoolean? = null,
    ): PythonReplTurnResult = synchronized(lock) {
        ensureBaseEnv(storageRoot)
        val trimmed = rawCode.replace("\r\n", "\n").trim()
        if (trimmed.isEmpty()) {
            return@synchronized PythonReplTurnResult(
                entry = null,
                snapshot = snapshotLocked(),
                needsContinuation = false,
            )
        }

        if (isIncompleteBlock(rawCode)) {
            lastKernelStatus = QazReplKernelStatus.NEEDS_CONTINUATION
            return@synchronized PythonReplTurnResult(
                entry = null,
                snapshot = snapshotLocked(nextPrompt = "... "),
                needsContinuation = true,
            )
        }
        lastKernelStatus = QazReplKernelStatus.READY

        if (history.lastOrNull() != trimmed) {
            history.add(trimmed)
            if (history.size > 200) history.removeAt(0)
        }

        // Session meta-commands
        when (trimmed.lowercase()) {
            "clear", "cls", "%clear" -> {
                entries.clear()
                return@synchronized PythonReplTurnResult(
                    entry = null,
                    snapshot = snapshotLocked(),
                )
            }
            "reset", "%reset", "restart", "%restart", "restart()" -> {
                val isRestart = trimmed.lowercase().contains("restart")
                resetLocked(storageRoot, incrementRestart = isRestart)
                val entry = PythonReplEntry(
                    index = nextCellIndex++,
                    prompt = ">>> ",
                    code = trimmed,
                    stdout = if (isRestart) {
                        "Python REPL kernel restarted (#$restartCount) · env=$boundEnvironmentId · ${runtimeMode.displayLabel}."
                    } else {
                        "Python REPL namespace reset (Tier 4 container clean)."
                    },
                )
                entries.add(entry)
                return@synchronized PythonReplTurnResult(entry = entry, snapshot = snapshotLocked())
            }
            "status", "%status", "status()" -> {
                val id = kernelIdentityLocked()
                val entry = PythonReplEntry(
                    index = nextCellIndex++,
                    prompt = ">>> ",
                    code = trimmed,
                    stdout = "kernel=${id.status.badge} | env=${id.boundEnvironmentId} | mode=${id.interpreterLabel} | restarts=${id.restartCount} | cwd=${id.workingDirectory}",
                )
                entries.add(entry)
                return@synchronized PythonReplTurnResult(entry = entry, snapshot = snapshotLocked())
            }
            "help", "help()" -> {
                val helpMsg = buildString {
                    appendLine("QAZ Tier-4 Interactive Python REPL (${PythonContainerEngine.SAFE_SCRIPT_SUBSET_LABEL})")
                    appendLine("• Persistent variables, def functions, class definitions & `_` last result")
                    appendLine("• Built-in modules: math, json, random, datetime, time, hashlib, base64, uuid, statistics, re, csv, collections, itertools")
                    appendLine("• Tier-4 volumes: write_vol(name, text), read_vol(name), list_vol()")
                    appendLine("• Session helpers: vars(), dir(), %status, %restart, clear, reset")
                }.trimEnd()
                val entry = PythonReplEntry(
                    index = nextCellIndex++,
                    prompt = ">>> ",
                    code = trimmed,
                    stdout = helpMsg,
                )
                entries.add(entry)
                return@synchronized PythonReplTurnResult(entry = entry, snapshot = snapshotLocked())
            }
            "vars()", "%vars" -> {
                val summary = formatVarsSummaryLocked()
                val entry = PythonReplEntry(
                    index = nextCellIndex++,
                    prompt = ">>> ",
                    code = trimmed,
                    stdout = summary,
                )
                entries.add(entry)
                return@synchronized PythonReplTurnResult(entry = entry, snapshot = snapshotLocked())
            }
            "dir()", "%dir" -> {
                val names = (env.keys + functions.keys).distinct().sorted()
                val repr = "[" + names.joinToString(", ") { "'$it'" } + "]"
                val entry = PythonReplEntry(
                    index = nextCellIndex++,
                    prompt = ">>> ",
                    code = trimmed,
                    resultRepr = repr,
                )
                entries.add(entry)
                return@synchronized PythonReplTurnResult(entry = entry, snapshot = snapshotLocked())
            }
        }

        val start = System.currentTimeMillis()
        val output = StringBuilder()
        var resultRepr: String? = null
        var errorText: String? = null
        val cellIndex = nextCellIndex++

        try {
            PythonContainerEngine.runWithReplGuards(maxElapsedMs = maxElapsedMs, cancelFlag = cancelFlag) {
                val budget = intArrayOf(maxSteps)
                val lines = trimmed.split('\n')
                val singleExprCandidate = lines.size == 1 &&
                    !trimmed.endsWith(":") &&
                    !trimmed.startsWith("#") &&
                    !PythonContainerEngine.isAssignment(trimmed) &&
                    !PythonContainerEngine.isAttributeAssignment(trimmed) &&
                    !PythonContainerEngine.isSubscriptAssignment(trimmed) &&
                    PythonContainerEngine.findAugmentedAssignment(trimmed) == null &&
                    !trimmed.startsWith("import ") &&
                    !trimmed.startsWith("from ") &&
                    !trimmed.startsWith("assert ") &&
                    !trimmed.startsWith("def ") &&
                    !trimmed.startsWith("class ") &&
                    !trimmed.startsWith("for ") &&
                    !trimmed.startsWith("while ") &&
                    !trimmed.startsWith("if ") &&
                    !trimmed.startsWith("try:") &&
                    !trimmed.startsWith("return ") &&
                    !trimmed.startsWith("break") &&
                    !trimmed.startsWith("continue") &&
                    !trimmed.startsWith("pass")

                if (singleExprCandidate) {
                    val value = PythonContainerEngine.evalExpr(
                        rawExpr = trimmed,
                        env = env,
                        functions = functions,
                        out = output,
                        storageRoot = storageRoot,
                        stepBudget = budget,
                        depth = 0,
                    )
                    if (value != null) {
                        env["_"] = value
                        resultRepr = PythonContainerEngine.formatValue(value)
                    }
                } else {
                    PythonContainerEngine.runBlock(
                        lines = lines,
                        startIdx = 0,
                        endIdx = lines.size,
                        expectedIndent = 0,
                        env = env,
                        functions = functions,
                        out = output,
                        storageRoot = storageRoot,
                        stepBudget = budget,
                        depth = 0,
                    )
                }
            }
        } catch (ex: Exception) {
            val rawMsg = when (ex) {
                is PythonContainerEngine.BreakSignal -> "SyntaxError: 'break' outside loop"
                is PythonContainerEngine.ContinueSignal -> "SyntaxError: 'continue' not properly in loop"
                is PythonContainerEngine.ReturnSignal -> "SyntaxError: 'return' outside function"
                else -> ex.message ?: ex.javaClass.simpleName
            }
            val failLine = PythonContainerEngine.currentFailLine()
            errorText = if (failLine > 1 && !rawMsg.startsWith("Traceback")) {
                "Traceback (line $failLine): $rawMsg"
            } else {
                rawMsg
            }
        }

        val elapsed = System.currentTimeMillis() - start
        val entry = PythonReplEntry(
            index = cellIndex,
            prompt = if (trimmed.contains('\n')) "... " else ">>> ",
            code = trimmed,
            stdout = output.toString().trimEnd('\n'),
            resultRepr = resultRepr,
            error = errorText,
            elapsedMs = elapsed,
        )
        entries.add(entry)
        if (entries.size > 120) entries.removeAt(0)

        return@synchronized PythonReplTurnResult(
            entry = entry,
            snapshot = snapshotLocked(),
            needsContinuation = false,
        )
    }

    fun loadScriptIntoSession(
        scriptName: String,
        scriptSource: String,
        storageRoot: File = storageRootProvider?.invoke() ?: File("."),
        maxSteps: Int = 50_000,
    ): PythonReplTurnResult = synchronized(lock) {
        ensureBaseEnv(storageRoot)
        val start = System.currentTimeMillis()
        val output = StringBuilder()
        var errorText: String? = null
        val cellIndex = nextCellIndex++
        try {
            PythonContainerEngine.runWithReplGuards {
                val lines = scriptSource.replace("\r\n", "\n").split("\n")
                PythonContainerEngine.runBlock(
                    lines = lines,
                    startIdx = 0,
                    endIdx = lines.size,
                    expectedIndent = 0,
                    env = env,
                    functions = functions,
                    out = output,
                    storageRoot = storageRoot,
                    stepBudget = intArrayOf(maxSteps),
                    depth = 0,
                )
            }
        } catch (ex: Exception) {
            errorText = ex.message ?: ex.javaClass.simpleName
        }
        val stdoutStr = buildString {
            appendLine("# Loaded script '$scriptName' into interactive REPL session")
            val body = output.toString().trimEnd('\n')
            if (body.isNotBlank()) appendLine(body)
        }.trimEnd('\n')
        val entry = PythonReplEntry(
            index = cellIndex,
            prompt = ">>> ",
            code = "%load $scriptName",
            stdout = stdoutStr,
            error = errorText,
            elapsedMs = System.currentTimeMillis() - start,
        )
        entries.add(entry)
        return@synchronized PythonReplTurnResult(entry = entry, snapshot = snapshotLocked())
    }

    fun restartKernel(storageRoot: File = storageRootProvider?.invoke() ?: File(".")): PythonReplSnapshot = synchronized(lock) {
        resetLocked(storageRoot, incrementRestart = true)
        snapshotLocked()
    }

    fun reset(storageRoot: File = storageRootProvider?.invoke() ?: File(".")): PythonReplSnapshot = synchronized(lock) {
        resetLocked(storageRoot, incrementRestart = false)
        snapshotLocked()
    }

    fun snapshot(): PythonReplSnapshot = synchronized(lock) {
        snapshotLocked()
    }

    private fun resetLocked(storageRoot: File, incrementRestart: Boolean = false) {
        if (incrementRestart) {
            lastKernelStatus = QazReplKernelStatus.RESTARTING
            restartCount++
        }
        env.clear()
        functions.clear()
        entries.clear()
        initializedRootPath = null
        nextCellIndex = 1
        ensureBaseEnv(storageRoot)
        lastKernelStatus = QazReplKernelStatus.READY
    }

    private fun formatVarsSummaryLocked(): String {
        val userVars = env.filterKeys { !it.startsWith("QAZ_") }
        val lines = mutableListOf<String>()
        if (userVars.isEmpty() && functions.isEmpty()) {
            lines.add("(namespace empty)")
        } else {
            userVars.forEach { (k, v) ->
                val tag = if (v is PythonContainerEngine.PyClassDef) "class ${v.name}" else PythonContainerEngine.formatValue(v)
                lines.add("$k = $tag")
            }
            functions.forEach { (name, fn) ->
                lines.add("def $name(${fn.params.joinToString(", ") { it.name }})")
            }
        }
        return lines.joinToString("\n")
    }

    private fun snapshotLocked(nextPrompt: String = ">>> "): PythonReplSnapshot {
        val varMap = linkedMapOf<String, String>()
        val classList = mutableListOf<String>()
        env.forEach { (k, v) ->
            when {
                k.startsWith("QAZ_") -> Unit
                v is PythonContainerEngine.PyClassDef -> classList.add(v.name)
                else -> varMap[k] = PythonContainerEngine.formatValue(v).take(72)
            }
        }
        val fnList = functions.entries.map { (name, fn) ->
            "$name(${fn.params.joinToString(", ") { it.name }})"
        }
        return PythonReplSnapshot(
            entries = entries.toList(),
            variables = varMap,
            functions = fnList,
            classes = classList,
            history = history.toList(),
            nextPrompt = nextPrompt,
            kernelStatus = lastKernelStatus,
            boundEnvironmentId = boundEnvironmentId,
            runtimeMode = runtimeMode,
            restartCount = restartCount,
        )
    }

    fun formatCliTurnOutput(turn: PythonReplTurnResult): String {
        val e = turn.entry ?: return if (turn.needsContinuation) "... (incomplete block — add body lines)" else ""
        return buildString {
            if (e.stdout.isNotBlank()) appendLine(e.stdout)
            if (e.resultRepr != null) appendLine("Out[${e.index}]: ${e.resultRepr}")
            if (e.error != null) appendLine("ERROR: ${e.error}")
            if (e.stdout.isBlank() && e.resultRepr == null && e.error == null) {
                append("(ok · ${e.elapsedMs}ms)")
            }
        }.trimEnd()
    }
}

object QazPythonReplRuntime {
    val defaultSession: QazPythonReplSession = QazPythonReplSession()
}
