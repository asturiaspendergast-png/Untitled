package com.example.qaz.engines

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-Kotlin sandboxed Python-subset container runtime for QAZ Level 4 (py-storage).
 * Supports variables, arithmetic/bitwise/power/floor-div expressions, ternary conditions,
 * f-strings, lists/dicts & comprehensions, classes/methods/OOP, lambdas, default params,
 * functions (def), try/except/finally, break/continue/pass, map/filter/zip/enumerate,
 * expanded stdlib modules (math, json, random, datetime, time, hashlib, base64, uuid,
 * statistics, re, csv, collections, itertools), and safe Tier 4 persistent volume I/O.
 */
object PythonContainerEngine {

    data class ExecutionResult(
        val stdout: String,
        val error: String? = null,
        val elapsedMs: Long = 0L,
    )

    const val RUNTIME_LABEL = "QAZ Python-Compatible Subset (Not CPython)"
    const val SAFE_SCRIPT_SUBSET_LABEL = "QAZ Safe Script Subset (Not CPython)"
    const val DEFAULT_TIMEOUT_MS = 3_000L
    const val MAX_OUTPUT_CHARS = 64_000
    private const val MAX_RECURSION_DEPTH = 64

    private data class ExecGuard(
        val startMs: Long,
        val maxElapsedMs: Long,
        val maxOutputChars: Int,
        val cancelFlag: AtomicBoolean?,
    )

    private val currentLineTracker = ThreadLocal<Int>()
    private val execGuardTracker = ThreadLocal<ExecGuard>()

    private fun checkExecLimits(out: StringBuilder) {
        val guard = execGuardTracker.get() ?: return
        if (guard.cancelFlag?.get() == true) {
            error("Execution cancelled by user inside container.")
        }
        if (guard.maxElapsedMs > 0L && (System.currentTimeMillis() - guard.startMs) > guard.maxElapsedMs) {
            error("TimeoutError: exceeded ${guard.maxElapsedMs}ms sandbox limit.")
        }
        if (guard.maxOutputChars > 0 && out.length > guard.maxOutputChars) {
            error("OutputLimitError: stdout exceeded ${guard.maxOutputChars} characters.")
        }
    }

    fun execute(
        script: String,
        storageRoot: File,
        maxSteps: Int = 50_000,
        maxElapsedMs: Long = DEFAULT_TIMEOUT_MS,
        maxOutputChars: Int = MAX_OUTPUT_CHARS,
        cancelFlag: AtomicBoolean? = null,
    ): ExecutionResult {
        val start = System.currentTimeMillis()
        val output = StringBuilder()
        currentLineTracker.set(1)
        execGuardTracker.set(ExecGuard(start, maxElapsedMs, maxOutputChars, cancelFlag))
        return try {
            val lines = script.replace("\r\n", "\n").split("\n")
            val env = mutableMapOf<String, Any?>(
                "QAZ_CONTAINER" to "tier4-py-storage",
                "QAZ_VOLUME_PATH" to storageRoot.absolutePath,
                "QAZ_PY_RUNTIME" to RUNTIME_LABEL,
            )
            val functions = mutableMapOf<String, PyFunc>()
            runBlock(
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
            ExecutionResult(
                stdout = output.toString().ifEmpty { "(program finished with no stdout)" },
                elapsedMs = System.currentTimeMillis() - start,
            )
        } catch (ex: Exception) {
            val failLine = currentLineTracker.get() ?: 0
            val rawMsg = when (ex) {
                is BreakSignal -> "SyntaxError: 'break' outside loop"
                is ContinueSignal -> "SyntaxError: 'continue' not properly in loop"
                else -> ex.message ?: ex.javaClass.simpleName
            }
            val msg = if (failLine > 0 && !rawMsg.startsWith("Traceback")) {
                "Traceback (line $failLine): $rawMsg"
            } else {
                rawMsg
            }
            ExecutionResult(
                stdout = output.toString(),
                error = msg,
                elapsedMs = System.currentTimeMillis() - start,
            )
        } finally {
            currentLineTracker.remove()
            execGuardTracker.remove()
        }
    }

    /**
     * Evaluates a quick REPL expression or statement, optionally loading functions/classes
     * from [contextScript] before running [snippet].
     */
    fun executeRepl(
        snippet: String,
        storageRoot: File,
        contextScript: String = "",
        maxSteps: Int = 25_000,
        maxElapsedMs: Long = DEFAULT_TIMEOUT_MS,
        cancelFlag: AtomicBoolean? = null,
    ): ExecutionResult {
        val start = System.currentTimeMillis()
        val output = StringBuilder()
        currentLineTracker.set(1)
        execGuardTracker.set(ExecGuard(start, maxElapsedMs, MAX_OUTPUT_CHARS, cancelFlag))
        return try {
            val env = mutableMapOf<String, Any?>(
                "QAZ_CONTAINER" to "tier4-py-storage",
                "QAZ_VOLUME_PATH" to storageRoot.absolutePath,
                "QAZ_PY_RUNTIME" to RUNTIME_LABEL,
            )
            val functions = mutableMapOf<String, PyFunc>()
            val budget = intArrayOf(maxSteps)
            if (contextScript.isNotBlank()) {
                val ctxLines = contextScript.replace("\r\n", "\n").split("\n")
                runBlock(ctxLines, 0, ctxLines.size, 0, env, functions, StringBuilder(), storageRoot, budget, 0)
            }
            val trimmed = snippet.trim()
            if (trimmed.isNotEmpty()) {
                val lines = trimmed.replace("\r\n", "\n").split("\n")
                if (lines.size == 1 && !trimmed.endsWith(":") && !isAssignment(trimmed) &&
                    !isAttributeAssignment(trimmed) && !isSubscriptAssignment(trimmed) &&
                    findAugmentedAssignment(trimmed) == null &&
                    !trimmed.startsWith("import ") && !trimmed.startsWith("from ") &&
                    !trimmed.startsWith("assert ") && !trimmed.startsWith("print(")
                ) {
                    val valResult = evalExpr(trimmed, env, functions, output, storageRoot, budget, 0)
                    if (valResult != null && output.isEmpty()) {
                        output.append(formatValue(valResult)).append('\n')
                    } else if (valResult != null) {
                        output.append("=> ").append(formatValue(valResult)).append('\n')
                    }
                } else {
                    runBlock(lines, 0, lines.size, 0, env, functions, output, storageRoot, budget, 0)
                }
            }
            ExecutionResult(
                stdout = output.toString().ifEmpty { "(ok)" },
                elapsedMs = System.currentTimeMillis() - start,
            )
        } catch (ex: Exception) {
            ExecutionResult(
                stdout = output.toString(),
                error = ex.message ?: ex.javaClass.simpleName,
                elapsedMs = System.currentTimeMillis() - start,
            )
        } finally {
            currentLineTracker.remove()
            execGuardTracker.remove()
        }
    }

    internal fun <T> runWithReplGuards(
        maxElapsedMs: Long = DEFAULT_TIMEOUT_MS,
        maxOutputChars: Int = MAX_OUTPUT_CHARS,
        cancelFlag: AtomicBoolean? = null,
        block: () -> T,
    ): T {
        val start = System.currentTimeMillis()
        currentLineTracker.set(1)
        execGuardTracker.set(ExecGuard(start, maxElapsedMs, maxOutputChars, cancelFlag))
        return try {
            block()
        } finally {
            currentLineTracker.remove()
            execGuardTracker.remove()
        }
    }

    internal fun currentFailLine(): Int = currentLineTracker.get() ?: 0

    internal data class PyParam(
        val name: String,
        val defaultExpr: String? = null,
    )

    internal data class PyFunc(
        val params: List<PyParam>,
        val body: List<String>,
    )

    internal data class PyClassDef(
        val name: String,
        val methods: Map<String, PyFunc>,
    )

    internal class PyInstance(
        val classDef: PyClassDef,
        val fields: MutableMap<String, Any?> = linkedMapOf(),
    ) {
        override fun toString(): String = "<${classDef.name} object>"
    }

    internal data class PyLambda(
        val params: List<String>,
        val bodyExpr: String,
    ) {
        override fun toString(): String = "<function <lambda>>"
    }

    internal class ReturnSignal(val value: Any?) : RuntimeException()
    internal class BreakSignal : RuntimeException()
    internal class ContinueSignal : RuntimeException()

    internal fun runBlock(
        lines: List<String>,
        startIdx: Int,
        endIdx: Int,
        expectedIndent: Int,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int = 0,
    ): Int {
        var i = startIdx
        while (i < endIdx) {
            checkExecLimits(out)
            if (--stepBudget[0] <= 0) error("Execution step limit reached inside container.")
            val raw = lines[i]
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                i++
                continue
            }
            if (depth == 0) currentLineTracker.set(i + 1)
            val indent = raw.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) 0 else it }
            if (indent < expectedIndent) return i
            if (indent > expectedIndent) error("IndentationError at line ${i + 1}: $trimmed")

            when {
                trimmed.startsWith("import ") || trimmed.startsWith("from ") -> {
                    i++
                }
                trimmed.startsWith("class ") && trimmed.endsWith(":") -> {
                    val classHeader = trimmed.removePrefix("class ").removeSuffix(":").trim()
                    val className = classHeader.substringBefore('(').trim()
                    val blockEnd = findBlockEnd(lines, i + 1, endIdx, indent)
                    val classBody = dedentBlock(lines.subList(i + 1, blockEnd))
                    val methods = parseClassMethods(classBody)
                    env[className] = PyClassDef(className, methods)
                    i = blockEnd
                }
                trimmed.startsWith("def ") && trimmed.endsWith(":") -> {
                    val sig = trimmed.removePrefix("def ").removeSuffix(":").trim()
                    val openParen = sig.indexOf('(')
                    val closeParen = sig.lastIndexOf(')')
                    if (openParen <= 0 || closeParen < openParen) error("SyntaxError in def at line ${i + 1}")
                    val fnName = sig.substring(0, openParen).trim()
                    val params = parseParamList(sig.substring(openParen + 1, closeParen))
                    val blockEnd = findBlockEnd(lines, i + 1, endIdx, indent)
                    val body = dedentBlock(lines.subList(i + 1, blockEnd))
                    functions[fnName] = PyFunc(params, body)
                    i = blockEnd
                }
                trimmed == "break" -> throw BreakSignal()
                trimmed == "continue" -> throw ContinueSignal()
                trimmed == "return" || trimmed.startsWith("return ") -> {
                    val expr = trimmed.removePrefix("return").trim()
                    val v = if (expr.isEmpty()) null else evalExpr(expr, env, functions, out, storageRoot, stepBudget, depth)
                    throw ReturnSignal(v)
                }
                trimmed == "pass" -> {
                    i++
                }
                trimmed == "try:" -> {
                    i = executeTryBlock(lines, i, endIdx, indent, env, functions, out, storageRoot, stepBudget, depth)
                }
                trimmed.startsWith("assert ") -> {
                    val body = trimmed.removePrefix("assert ").trim()
                    val commaIdx = findTopLevelChar(body, ',')
                    val condExpr = if (commaIdx >= 0) body.substring(0, commaIdx).trim() else body
                    val msgExpr = if (commaIdx >= 0) body.substring(commaIdx + 1).trim() else null
                    val ok = isTruthy(evalExpr(condExpr, env, functions, out, storageRoot, stepBudget, depth))
                    if (!ok) {
                        val msg = if (!msgExpr.isNullOrEmpty()) {
                            formatValue(evalExpr(msgExpr, env, functions, out, storageRoot, stepBudget, depth))
                        } else {
                            condExpr
                        }
                        error("AssertionError: $msg")
                    }
                    i++
                }
                trimmed.startsWith("if ") && trimmed.endsWith(":") -> {
                    var branchIdx = i
                    var executed = false
                    while (branchIdx < endIdx) {
                        val bTrim = lines[branchIdx].trim()
                        val bIndent = lines[branchIdx].indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                        if (bIndent != indent) break
                        val condResult = when {
                            bTrim.startsWith("if ") && branchIdx == i && bTrim.endsWith(":") ->
                                isTruthy(evalExpr(bTrim.removePrefix("if ").removeSuffix(":"), env, functions, out, storageRoot, stepBudget, depth))
                            bTrim.startsWith("elif ") && bTrim.endsWith(":") ->
                                !executed && isTruthy(evalExpr(bTrim.removePrefix("elif ").removeSuffix(":"), env, functions, out, storageRoot, stepBudget, depth))
                            bTrim == "else:" -> !executed
                            else -> break
                        }
                        val blockEnd = findBlockEnd(lines, branchIdx + 1, endIdx, indent)
                        if (condResult) {
                            val childIndent = firstIndent(lines, branchIdx + 1, blockEnd)
                            if (childIndent != null) {
                                runBlock(lines, branchIdx + 1, blockEnd, childIndent, env, functions, out, storageRoot, stepBudget, depth)
                            }
                            executed = true
                        }
                        branchIdx = blockEnd
                    }
                    i = branchIdx
                }
                trimmed.startsWith("for ") && trimmed.contains(" in ") && trimmed.endsWith(":") -> {
                    val header = trimmed.removePrefix("for ").removeSuffix(":")
                    val inPos = header.indexOf(" in ")
                    val varSpec = header.substring(0, inPos).trim()
                    val iterExpr = header.substring(inPos + 4).trim()
                    val iterable = toList(evalExpr(iterExpr, env, functions, out, storageRoot, stepBudget, depth))
                    val blockEnd = findBlockEnd(lines, i + 1, endIdx, indent)
                    val childIndent = firstIndent(lines, i + 1, blockEnd)
                    val targetVars = if (varSpec.contains(',')) {
                        varSpec.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    } else {
                        emptyList()
                    }
                    if (childIndent != null) {
                        for (item in iterable) {
                            if (targetVars.isNotEmpty()) {
                                val unpacked = toList(item)
                                targetVars.forEachIndexed { idx, name ->
                                    env[name] = unpacked.getOrNull(idx)
                                }
                            } else {
                                env[varSpec] = item
                            }
                            try {
                                runBlock(lines, i + 1, blockEnd, childIndent, env, functions, out, storageRoot, stepBudget, depth)
                            } catch (_: ContinueSignal) {
                                continue
                            } catch (_: BreakSignal) {
                                break
                            }
                        }
                    }
                    i = blockEnd
                }
                trimmed.startsWith("while ") && trimmed.endsWith(":") -> {
                    val condExpr = trimmed.removePrefix("while ").removeSuffix(":")
                    val blockEnd = findBlockEnd(lines, i + 1, endIdx, indent)
                    val childIndent = firstIndent(lines, i + 1, blockEnd)
                    while (isTruthy(evalExpr(condExpr, env, functions, out, storageRoot, stepBudget, depth))) {
                        checkExecLimits(out)
                        if (--stepBudget[0] <= 0) error("While-loop step budget exceeded.")
                        if (childIndent != null) {
                            try {
                                runBlock(lines, i + 1, blockEnd, childIndent, env, functions, out, storageRoot, stepBudget, depth)
                            } catch (_: ContinueSignal) {
                                continue
                            } catch (_: BreakSignal) {
                                break
                            }
                        }
                    }
                    i = blockEnd
                }
                findAugmentedAssignment(trimmed) != null -> {
                    val (lhs, op, rhs) = findAugmentedAssignment(trimmed)!!
                    val rhsVal = evalExpr(rhs, env, functions, out, storageRoot, stepBudget, depth)
                    val applyOp: (Any?, Any?) -> Any = { cur, operand ->
                        when (op) {
                            "+=" -> addValues(cur, operand)
                            "-=" -> subValues(cur, operand)
                            "*=" -> mulDivValues(cur, operand, "*")
                            "/=" -> mulDivValues(cur, operand, "/")
                            "//=" -> mulDivValues(cur, operand, "//")
                            "%=" -> mulDivValues(cur, operand, "%")
                            "**=" -> mulDivValues(cur, operand, "**")
                            else -> cur ?: 0L
                        }
                    }
                    if (lhs.contains('.')) {
                        val objName = lhs.substringBefore('.').trim()
                        val attrName = lhs.substringAfter('.').trim()
                        val inst = env[objName] as? PyInstance
                            ?: error("AttributeError: '$objName' is not a class instance")
                        val curVal = inst.fields[attrName]
                            ?: error("AttributeError: '${inst.classDef.name}' object has no attribute '$attrName'")
                        inst.fields[attrName] = applyOp(curVal, rhsVal)
                    } else {
                        val curVal = env[lhs] ?: error("NameError: '$lhs' is not defined")
                        env[lhs] = applyOp(curVal, rhsVal)
                    }
                    i++
                }
                isAttributeAssignment(trimmed) -> {
                    val eqIdx = findTopLevelChar(trimmed, '=')
                    val lhs = trimmed.substring(0, eqIdx).trim()
                    val rhs = trimmed.substring(eqIdx + 1).trim()
                    val objName = lhs.substringBefore('.').trim()
                    val attrName = lhs.substringAfter('.').trim()
                    val inst = env[objName] as? PyInstance
                        ?: error("AttributeError: '$objName' is not a class instance")
                    inst.fields[attrName] = evalExpr(rhs, env, functions, out, storageRoot, stepBudget, depth)
                    i++
                }
                isSubscriptAssignment(trimmed) -> {
                    val eqIdx = findTopLevelChar(trimmed, '=')
                    val lhs = trimmed.substring(0, eqIdx).trim()
                    val rhs = trimmed.substring(eqIdx + 1).trim()
                    val openIdx = lhs.indexOf('[')
                    val targetName = lhs.substring(0, openIdx).trim()
                    val keyExpr = lhs.substring(openIdx + 1, lhs.length - 1)
                    val key = evalExpr(keyExpr, env, functions, out, storageRoot, stepBudget, depth)
                    val value = evalExpr(rhs, env, functions, out, storageRoot, stepBudget, depth)
                    val container = env[targetName]
                    @Suppress("UNCHECKED_CAST")
                    when (container) {
                        is MutableMap<*, *> -> (container as MutableMap<Any?, Any?>)[key] = value
                        is MutableList<*> -> {
                            val rawIdx = (key as? Number)?.toInt() ?: error("List index must be numeric")
                            val idx = if (rawIdx < 0) container.size + rawIdx else rawIdx
                            if (idx !in container.indices) error("IndexError: list index out of range")
                            (container as MutableList<Any?>)[idx] = value
                        }
                        else -> error("Object '$targetName' does not support item assignment")
                    }
                    i++
                }
                isAssignment(trimmed) -> {
                    val eqIdx = findTopLevelChar(trimmed, '=')
                    val name = trimmed.substring(0, eqIdx).trim()
                    val expr = trimmed.substring(eqIdx + 1).trim()
                    env[name] = evalExpr(expr, env, functions, out, storageRoot, stepBudget, depth)
                    i++
                }
                else -> {
                    evalExpr(trimmed, env, functions, out, storageRoot, stepBudget, depth)
                    i++
                }
            }
        }
        return i
    }

    private fun executeTryBlock(
        lines: List<String>,
        tryIdx: Int,
        endIdx: Int,
        indent: Int,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int,
    ): Int {
        val tryBlockEnd = findBlockEnd(lines, tryIdx + 1, endIdx, indent)
        val tryChildIndent = firstIndent(lines, tryIdx + 1, tryBlockEnd)

        data class ExceptClause(val bindVar: String?, val start: Int, val end: Int)
        val exceptClauses = mutableListOf<ExceptClause>()
        var finallyClause: Pair<Int, Int>? = null

        var scan = tryBlockEnd
        while (scan < endIdx) {
            val sTrim = lines[scan].trim()
            if (sTrim.isEmpty() || sTrim.startsWith("#")) {
                scan++
                continue
            }
            val sIndent = lines[scan].indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            if (sIndent != indent) break
            if (sTrim == "except:" || (sTrim.startsWith("except ") && sTrim.endsWith(":"))) {
                val bEnd = findBlockEnd(lines, scan + 1, endIdx, indent)
                val asPos = sTrim.indexOf(" as ")
                val bindVar = if (asPos > 0) {
                    sTrim.substring(asPos + 4).removeSuffix(":").trim().takeIf { it.isNotEmpty() }
                } else null
                exceptClauses += ExceptClause(bindVar, scan + 1, bEnd)
                scan = bEnd
            } else if (sTrim == "finally:") {
                val bEnd = findBlockEnd(lines, scan + 1, endIdx, indent)
                finallyClause = (scan + 1) to bEnd
                scan = bEnd
                break
            } else {
                break
            }
        }

        if (exceptClauses.isEmpty() && finallyClause == null) {
            error("SyntaxError: expected 'except' or 'finally' block after 'try'")
        }

        try {
            try {
                if (tryChildIndent != null) {
                    runBlock(lines, tryIdx + 1, tryBlockEnd, tryChildIndent, env, functions, out, storageRoot, stepBudget, depth)
                }
            } catch (ret: ReturnSignal) {
                throw ret
            } catch (ex: Exception) {
                val clause = exceptClauses.firstOrNull()
                if (clause != null) {
                    if (clause.bindVar != null) {
                        val rawMsg = ex.message ?: ex.javaClass.simpleName
                        env[clause.bindVar] = rawMsg.removePrefix("AssertionError: ")
                    }
                    val exIndent = firstIndent(lines, clause.start, clause.end)
                    if (exIndent != null) {
                        runBlock(lines, clause.start, clause.end, exIndent, env, functions, out, storageRoot, stepBudget, depth)
                    }
                } else {
                    throw ex
                }
            }
        } finally {
            if (finallyClause != null) {
                val finIndent = firstIndent(lines, finallyClause.first, finallyClause.second)
                if (finIndent != null) {
                    runBlock(lines, finallyClause.first, finallyClause.second, finIndent, env, functions, out, storageRoot, stepBudget, depth)
                }
            }
        }
        return scan
    }

    internal fun findAugmentedAssignment(line: String): Triple<String, String, String>? {
        for (op in listOf("**=", "//=", "+=", "-=", "*=", "/=", "%=")) {
            val idx = findTopLevelOperator(line, op)
            if (idx > 0) {
                val lhs = line.substring(0, idx).trim()
                if (lhs.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)?"))) {
                    val rhs = line.substring(idx + op.length).trim()
                    return Triple(lhs, op, rhs)
                }
            }
        }
        return null
    }

    internal fun isAssignment(line: String): Boolean {
        val eqIdx = findTopLevelChar(line, '=')
        if (eqIdx <= 0) return false
        if (eqIdx + 1 < line.length && line[eqIdx + 1] == '=') return false
        val prev = line[eqIdx - 1]
        if (prev in listOf('!', '<', '>', '+', '-', '*', '/', '%')) return false
        val lhs = line.substring(0, eqIdx).trim()
        return lhs.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*"))
    }

    internal fun isAttributeAssignment(line: String): Boolean {
        val eqIdx = findTopLevelChar(line, '=')
        if (eqIdx <= 0) return false
        if (eqIdx + 1 < line.length && line[eqIdx + 1] == '=') return false
        val prev = line[eqIdx - 1]
        if (prev in listOf('!', '<', '>', '+', '-', '*', '/', '%')) return false
        val lhs = line.substring(0, eqIdx).trim()
        return lhs.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*\\.[a-zA-Z_][a-zA-Z0-9_]*"))
    }

    internal fun isSubscriptAssignment(line: String): Boolean {
        val eqIdx = findTopLevelChar(line, '=')
        if (eqIdx <= 0) return false
        if (eqIdx + 1 < line.length && line[eqIdx + 1] == '=') return false
        val prev = line[eqIdx - 1]
        if (prev in listOf('!', '<', '>', '+', '-', '*', '/', '%')) return false
        val lhs = line.substring(0, eqIdx).trim()
        return lhs.endsWith("]") && lhs.contains("[") &&
            lhs.substringBefore('[').trim().matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*"))
    }

    private fun parseParamList(raw: String): List<PyParam> {
        if (raw.isBlank()) return emptyList()
        return splitTopLevelArgs(raw).mapNotNull { token ->
            val trimmed = token.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val eqIdx = findTopLevelChar(trimmed, '=')
            if (eqIdx > 0) {
                PyParam(
                    name = trimmed.substring(0, eqIdx).trim(),
                    defaultExpr = trimmed.substring(eqIdx + 1).trim(),
                )
            } else {
                PyParam(name = trimmed, defaultExpr = null)
            }
        }
    }

    private fun parseClassMethods(lines: List<String>): Map<String, PyFunc> {
        val methods = linkedMapOf<String, PyFunc>()
        var idx = 0
        while (idx < lines.size) {
            val t = lines[idx].trim()
            if (t.isEmpty() || t.startsWith("#")) {
                idx++
                continue
            }
            val ind = lines[idx].indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            if (t.startsWith("def ") && t.endsWith(":")) {
                val sig = t.removePrefix("def ").removeSuffix(":").trim()
                val openParen = sig.indexOf('(')
                val closeParen = sig.lastIndexOf(')')
                if (openParen > 0 && closeParen >= openParen) {
                    val name = sig.substring(0, openParen).trim()
                    val params = parseParamList(sig.substring(openParen + 1, closeParen))
                    val blockEnd = findBlockEnd(lines, idx + 1, lines.size, ind)
                    val body = dedentBlock(lines.subList(idx + 1, blockEnd))
                    methods[name] = PyFunc(params, body)
                    idx = blockEnd
                    continue
                }
            }
            idx++
        }
        return methods
    }

    private fun findBlockEnd(lines: List<String>, start: Int, limit: Int, parentIndent: Int): Int {
        var idx = start
        while (idx < limit) {
            val t = lines[idx].trim()
            if (t.isNotEmpty() && !t.startsWith("#")) {
                val ind = lines[idx].indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                if (ind <= parentIndent) break
            }
            idx++
        }
        return idx
    }

    private fun firstIndent(lines: List<String>, start: Int, end: Int): Int? {
        for (idx in start until end) {
            val t = lines[idx].trim()
            if (t.isNotEmpty() && !t.startsWith("#")) {
                return lines[idx].indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            }
        }
        return null
    }

    private fun dedentBlock(block: List<String>): List<String> {
        val minIndent = block.filter { it.trim().isNotEmpty() }
            .minOfOrNull { it.indexOfFirst { ch -> !ch.isWhitespace() }.coerceAtLeast(0) } ?: 0
        return block.map { if (it.length >= minIndent) it.substring(minIndent) else it }
    }

    internal fun evalExpr(
        rawExpr: String,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int = 0,
    ): Any? {
        val expr = rawExpr.trim()
        if (expr == "True") return true
        if (expr == "False") return false
        if (expr == "None") return null
        if (expr == "math.pi") return PI
        if (expr == "math.e") return kotlin.math.E

        // Parenthesized expression wrapper e.g. (1 + 2)
        if (expr.startsWith("(") && expr.endsWith(")") && isBalancedOuterBrackets(expr, '(', ')')) {
            return evalExpr(expr.substring(1, expr.length - 1), env, functions, out, storageRoot, stepBudget, depth)
        }

        // f-string literal: f"..." or f'...'
        if ((expr.startsWith("f\"") && expr.endsWith("\"") && noInnerUnescapedQuote(expr.substring(1), '"')) ||
            (expr.startsWith("f'") && expr.endsWith("'") && noInnerUnescapedQuote(expr.substring(1), '\''))
        ) {
            val body = expr.substring(2, expr.length - 1)
            return evalFString(body, env, functions, out, storageRoot, stepBudget, depth)
        }

        // String literal
        if ((expr.startsWith("\"") && expr.endsWith("\"") && noInnerUnescapedQuote(expr, '"')) ||
            (expr.startsWith("'") && expr.endsWith("'") && noInnerUnescapedQuote(expr, '\''))
        ) {
            return expr.substring(1, expr.length - 1)
                .replace("\\n", "\n")
                .replace("\\t", "\t")
        }

        // Lambda expression: lambda x, y: expr
        if (expr.startsWith("lambda ") || expr.startsWith("lambda:")) {
            val colonIdx = findTopLevelChar(expr, ':')
            if (colonIdx > 0) {
                val rawParams = expr.substring(6, colonIdx).trim()
                val params = if (rawParams.isEmpty()) emptyList() else rawParams.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                val bodyExpr = expr.substring(colonIdx + 1).trim()
                return PyLambda(params, bodyExpr)
            }
        }

        // Ternary conditional expression: true_val if cond else false_val
        val elseIdx = findTopLevelOperator(expr, " else ")
        if (elseIdx > 0) {
            val beforeElse = expr.substring(0, elseIdx)
            val ifIdx = findTopLevelOperator(beforeElse, " if ")
            if (ifIdx > 0) {
                val trueExpr = beforeElse.substring(0, ifIdx).trim()
                val condExpr = beforeElse.substring(ifIdx + 4).trim()
                val falseExpr = expr.substring(elseIdx + 6).trim()
                val cond = isTruthy(evalExpr(condExpr, env, functions, out, storageRoot, stepBudget, depth))
                return evalExpr(if (cond) trueExpr else falseExpr, env, functions, out, storageRoot, stepBudget, depth)
            }
        }

        // Dict literal or dict comprehension: {k: v for var in iter (if cond)}
        if (expr.startsWith("{") && expr.endsWith("}") && isBalancedOuterBrackets(expr, '{', '}')) {
            val inner = expr.substring(1, expr.length - 1).trim()
            val map = linkedMapOf<Any?, Any?>()
            if (inner.isEmpty()) return map
            val forIdx = findTopLevelOperator(inner, " for ")
            if (forIdx > 0) {
                return evalDictComprehension(inner, forIdx, env, functions, out, storageRoot, stepBudget, depth)
            }
            for (pairStr in splitTopLevelArgs(inner)) {
                val colonIdx = findTopLevelChar(pairStr, ':')
                if (colonIdx <= 0) error("SyntaxError in dict literal: $pairStr")
                val k = evalExpr(pairStr.substring(0, colonIdx), env, functions, out, storageRoot, stepBudget, depth)
                val v = evalExpr(pairStr.substring(colonIdx + 1), env, functions, out, storageRoot, stepBudget, depth)
                map[k] = v
            }
            return map
        }

        // List literal or list comprehension: [expr for var in iter (if cond)]
        if (expr.startsWith("[") && expr.endsWith("]") && isBalancedOuterBrackets(expr, '[', ']')) {
            val inner = expr.substring(1, expr.length - 1).trim()
            if (inner.isEmpty()) return mutableListOf<Any?>()
            val forIdx = findTopLevelOperator(inner, " for ")
            if (forIdx > 0) {
                return evalListComprehension(inner, forIdx, env, functions, out, storageRoot, stepBudget, depth)
            }
            return splitTopLevelArgs(inner).map { evalExpr(it, env, functions, out, storageRoot, stepBudget, depth) }.toMutableList()
        }

        // Boolean 'or'
        val orIdx = findTopLevelOperator(expr, " or ")
        if (orIdx > 0) {
            val left = evalExpr(expr.substring(0, orIdx), env, functions, out, storageRoot, stepBudget, depth)
            return if (isTruthy(left)) left else evalExpr(expr.substring(orIdx + 4), env, functions, out, storageRoot, stepBudget, depth)
        }

        // Boolean 'and'
        val andIdx = findTopLevelOperator(expr, " and ")
        if (andIdx > 0) {
            val left = evalExpr(expr.substring(0, andIdx), env, functions, out, storageRoot, stepBudget, depth)
            return if (!isTruthy(left)) left else evalExpr(expr.substring(andIdx + 5), env, functions, out, storageRoot, stepBudget, depth)
        }

        // Unary 'not '
        if (expr.startsWith("not ")) {
            return !isTruthy(evalExpr(expr.removePrefix("not "), env, functions, out, storageRoot, stepBudget, depth))
        }

        // Comparisons & membership
        for (op in listOf("==", "!=", ">=", "<=", ">", "<")) {
            val idx = findTopLevelComparisonOperator(expr, op)
            if (idx > 0) {
                val left = evalExpr(expr.substring(0, idx), env, functions, out, storageRoot, stepBudget, depth)
                val right = evalExpr(expr.substring(idx + op.length), env, functions, out, storageRoot, stepBudget, depth)
                return compareValues(left, right, op)
            }
        }
        val notInIdx = findTopLevelOperator(expr, " not in ")
        if (notInIdx > 0) {
            val item = evalExpr(expr.substring(0, notInIdx), env, functions, out, storageRoot, stepBudget, depth)
            val container = evalExpr(expr.substring(notInIdx + 8), env, functions, out, storageRoot, stepBudget, depth)
            return !containsMember(container, item)
        }
        val inIdx = findTopLevelOperator(expr, " in ")
        if (inIdx > 0) {
            val item = evalExpr(expr.substring(0, inIdx), env, functions, out, storageRoot, stepBudget, depth)
            val container = evalExpr(expr.substring(inIdx + 4), env, functions, out, storageRoot, stepBudget, depth)
            return containsMember(container, item)
        }

        // Bitwise OR |, XOR ^, AND &, shifts << >>
        val bitOrIdx = findTopLevelOperatorRight(expr, listOf("|"))
        if (bitOrIdx != null) {
            val (idx, _) = bitOrIdx
            if (idx > 0) {
                val left = (evalExpr(expr.substring(0, idx), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                    ?: error("TypeError: bitwise '|' requires integer operands")
                val right = (evalExpr(expr.substring(idx + 1), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                    ?: error("TypeError: bitwise '|' requires integer operands")
                return left or right
            }
        }
        val bitXorIdx = findTopLevelOperatorRight(expr, listOf("^"))
        if (bitXorIdx != null) {
            val (idx, _) = bitXorIdx
            if (idx > 0) {
                val left = (evalExpr(expr.substring(0, idx), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                    ?: error("TypeError: bitwise '^' requires integer operands")
                val right = (evalExpr(expr.substring(idx + 1), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                    ?: error("TypeError: bitwise '^' requires integer operands")
                return left xor right
            }
        }
        val bitAndIdx = findTopLevelOperatorRight(expr, listOf("&"))
        if (bitAndIdx != null) {
            val (idx, _) = bitAndIdx
            if (idx > 0) {
                val left = (evalExpr(expr.substring(0, idx), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                    ?: error("TypeError: bitwise '&' requires integer operands")
                val right = (evalExpr(expr.substring(idx + 1), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                    ?: error("TypeError: bitwise '&' requires integer operands")
                return left and right
            }
        }
        val shiftIdx = findTopLevelShiftRight(expr)
        if (shiftIdx != null) {
            val (idx, op) = shiftIdx
            if (idx > 0) {
                val left = (evalExpr(expr.substring(0, idx), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                    ?: error("TypeError: shift '$op' requires integer operands")
                val right = (evalExpr(expr.substring(idx + 2), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toInt()
                    ?: error("TypeError: shift '$op' requires integer count")
                return if (op == "<<") left shl right else left shr right
            }
        }

        // + and - (ignore leading unary minus by requiring index > 0 in findTopLevelOperatorRight)
        val addIdx = findTopLevelOperatorRight(expr, listOf("+", "-"))
        if (addIdx != null) {
            val (idx, op) = addIdx
            if (idx > 0) {
                val left = evalExpr(expr.substring(0, idx), env, functions, out, storageRoot, stepBudget, depth)
                val right = evalExpr(expr.substring(idx + 1), env, functions, out, storageRoot, stepBudget, depth)
                return if (op == "+") addValues(left, right) else subValues(left, right)
            }
        }

        // *, /, //, %
        val doubleSlash = findTopLevelDoubleOpRight(expr, "//")
        if (doubleSlash > 0) {
            val left = evalExpr(expr.substring(0, doubleSlash), env, functions, out, storageRoot, stepBudget, depth)
            val right = evalExpr(expr.substring(doubleSlash + 2), env, functions, out, storageRoot, stepBudget, depth)
            return mulDivValues(left, right, "//")
        }
        val mulIdx = findTopLevelSingleMulDivRight(expr)
        if (mulIdx != null) {
            val (idx, op) = mulIdx
            if (idx > 0) {
                val left = evalExpr(expr.substring(0, idx), env, functions, out, storageRoot, stepBudget, depth)
                val right = evalExpr(expr.substring(idx + 1), env, functions, out, storageRoot, stepBudget, depth)
                return mulDivValues(left, right, op)
            }
        }
        // ** right-associative exponentiation
        val powIdx = findTopLevelDoubleOpRight(expr, "**")
        if (powIdx > 0) {
            val left = evalExpr(expr.substring(0, powIdx), env, functions, out, storageRoot, stepBudget, depth)
            val right = evalExpr(expr.substring(powIdx + 2), env, functions, out, storageRoot, stepBudget, depth)
            return mulDivValues(left, right, "**")
        }
        // Unary - / ~ / +
        if (expr.startsWith("-") && expr.length > 1) {
            val v = evalExpr(expr.substring(1), env, functions, out, storageRoot, stepBudget, depth)
            return when (v) {
                is Long -> -v
                is Double -> -v
                is Number -> -v.toDouble()
                else -> error("TypeError: bad operand type for unary -")
            }
        }
        if (expr.startsWith("~") && expr.length > 1) {
            val v = (evalExpr(expr.substring(1), env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toLong()
                ?: error("TypeError: bad operand type for unary ~")
            return v.inv()
        }

        // Indexing / Slicing: targetExpr[expr] or targetExpr[start:stop(:step)]
        if (expr.endsWith("]") && expr.contains("[")) {
            val openIdx = findMatchingOpenBracketFromRight(expr)
            if (openIdx > 0) {
                val targetExpr = expr.substring(0, openIdx).trim()
                val idxExpr = expr.substring(openIdx + 1, expr.length - 1)
                val target = evalExpr(targetExpr, env, functions, out, storageRoot, stepBudget, depth)
                val sliceColon = findTopLevelChar(idxExpr, ':')
                if (sliceColon >= 0) {
                    return evalSlice(target, idxExpr, env, functions, out, storageRoot, stepBudget, depth)
                }
                val keyVal = evalExpr(idxExpr, env, functions, out, storageRoot, stepBudget, depth)
                return when (target) {
                    is Map<*, *> -> {
                        if (target.containsKey(keyVal)) target[keyVal]
                        else error("KeyError: ${formatValue(keyVal)}")
                    }
                    is List<*> -> {
                        val rawIdx = (keyVal as? Number)?.toInt() ?: error("Index must be numeric")
                        val index = if (rawIdx < 0) target.size + rawIdx else rawIdx
                        if (index !in target.indices) error("IndexError: list index out of range")
                        target[index]
                    }
                    is String -> {
                        val rawIdx = (keyVal as? Number)?.toInt() ?: error("Index must be numeric")
                        val index = if (rawIdx < 0) target.length + rawIdx else rawIdx
                        if (index !in target.indices) error("IndexError: string index out of range")
                        target[index].toString()
                    }
                    else -> error("Object '$targetExpr' is not subscriptable")
                }
            }
        }

        // String literal method call e.g. ",".join(items)
        if (expr.endsWith(")") && (expr.startsWith("\"") || expr.startsWith("'"))) {
            val dotCall = parseLiteralMethodCall(expr)
            if (dotCall != null) {
                val (literalStr, methodName, argStr) = dotCall
                val args = if (argStr.isBlank()) emptyList() else splitTopLevelArgs(argStr).map {
                    evalExpr(it, env, functions, out, storageRoot, stepBudget, depth)
                }
                return invokeStringMethod(literalStr, methodName, args)
            }
        }

        // Function or dotted method/module call: name(args) or obj.method(args)
        if (expr.endsWith(")") && expr.contains("(")) {
            val openIdx = expr.indexOf('(')
            val fnName = expr.substring(0, openIdx).trim()
            if (fnName.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)?"))) {
                val argStr = expr.substring(openIdx + 1, expr.length - 1)
                if (fnName == "print") {
                    val rawArgs = if (argStr.isBlank()) emptyList() else splitTopLevelArgs(argStr)
                    var sep = " "
                    var end = "\n"
                    val positional = mutableListOf<Any?>()
                    for (rawArg in rawArgs) {
                        val eqIdx = findTopLevelChar(rawArg, '=')
                        val isKwarg = eqIdx > 0 &&
                            rawArg.getOrNull(eqIdx + 1) != '=' &&
                            rawArg.getOrNull(eqIdx - 1) !in listOf('!', '<', '>')
                        if (isKwarg) {
                            val kwName = rawArg.substring(0, eqIdx).trim()
                            val kwExpr = rawArg.substring(eqIdx + 1).trim()
                            val kwVal = evalExpr(kwExpr, env, functions, out, storageRoot, stepBudget, depth)
                            when (kwName) {
                                "sep" -> sep = formatValue(kwVal)
                                "end" -> end = formatValue(kwVal)
                                else -> positional.add(evalExpr(rawArg, env, functions, out, storageRoot, stepBudget, depth))
                            }
                        } else {
                            positional.add(evalExpr(rawArg, env, functions, out, storageRoot, stepBudget, depth))
                        }
                    }
                    out.append(positional.joinToString(sep) { formatValue(it) }).append(end)
                    checkExecLimits(out)
                    return null
                }
                val args = if (argStr.isBlank()) emptyList() else splitTopLevelArgs(argStr).map {
                    evalExpr(it, env, functions, out, storageRoot, stepBudget, depth)
                }
                if (fnName.contains('.')) {
                    return invokeDottedCall(fnName, args, env, functions, out, storageRoot, stepBudget, depth)
                }
                return invokeFunction(fnName, args, env, functions, out, storageRoot, stepBudget, depth)
            }
        }

        // Instance attribute read: obj.field
        if (expr.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*\\.[a-zA-Z_][a-zA-Z0-9_]*"))) {
            val objName = expr.substringBefore('.')
            val attrName = expr.substringAfter('.')
            val inst = env[objName] as? PyInstance
            if (inst != null) {
                if (inst.fields.containsKey(attrName)) return inst.fields[attrName]
                error("AttributeError: '${inst.classDef.name}' object has no attribute '$attrName'")
            }
        }

        // Number (including 0x hex and 0b binary literals)
        if (expr.startsWith("0x", ignoreCase = true)) {
            expr.substring(2).toLongOrNull(16)?.let { return it }
        }
        if (expr.startsWith("0b", ignoreCase = true)) {
            expr.substring(2).toLongOrNull(2)?.let { return it }
        }
        expr.toLongOrNull()?.let { return it }
        expr.toDoubleOrNull()?.let { return it }

        // Variable lookup
        if (env.containsKey(expr)) return env[expr]
        if (functions.containsKey(expr)) return functions[expr]
        error("NameError: '$expr' is not defined")
    }

    private fun evalDictComprehension(
        inner: String,
        forIdx: Int,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int,
    ): MutableMap<Any?, Any?> {
        val kvExpr = inner.substring(0, forIdx).trim()
        val colonIdx = findTopLevelChar(kvExpr, ':')
        if (colonIdx <= 0) error("SyntaxError in dict comprehension: $inner")
        val keyExpr = kvExpr.substring(0, colonIdx).trim()
        val valExpr = kvExpr.substring(colonIdx + 1).trim()
        val afterFor = inner.substring(forIdx + 5).trim()
        val inIdx = findTopLevelOperator(afterFor, " in ")
        if (inIdx <= 0) error("SyntaxError in dict comprehension: $inner")
        val varSpec = afterFor.substring(0, inIdx).trim()
        val rest = afterFor.substring(inIdx + 4).trim()
        val ifIdx = findTopLevelOperator(rest, " if ")
        val iterExpr = if (ifIdx >= 0) rest.substring(0, ifIdx).trim() else rest
        val filterExpr = if (ifIdx >= 0) rest.substring(ifIdx + 4).trim() else null

        val iterable = toList(evalExpr(iterExpr, env, functions, out, storageRoot, stepBudget, depth))
        val targetVars = if (varSpec.contains(',')) varSpec.split(',').map { it.trim() } else emptyList()
        val result = linkedMapOf<Any?, Any?>()
        for (elem in iterable) {
            if (--stepBudget[0] <= 0) error("Dict comprehension step budget exceeded.")
            if (targetVars.isNotEmpty()) {
                val unpacked = toList(elem)
                targetVars.forEachIndexed { idx, vn -> env[vn] = unpacked.getOrNull(idx) }
            } else {
                env[varSpec] = elem
            }
            val include = if (filterExpr == null) true else isTruthy(
                evalExpr(filterExpr, env, functions, out, storageRoot, stepBudget, depth)
            )
            if (include) {
                val k = evalExpr(keyExpr, env, functions, out, storageRoot, stepBudget, depth)
                val v = evalExpr(valExpr, env, functions, out, storageRoot, stepBudget, depth)
                result[k] = v
            }
        }
        return result
    }

    private fun evalListComprehension(
        inner: String,
        forIdx: Int,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int,
    ): MutableList<Any?> {
        val itemExpr = inner.substring(0, forIdx).trim()
        val afterFor = inner.substring(forIdx + 5).trim()
        val inIdx = findTopLevelOperator(afterFor, " in ")
        if (inIdx <= 0) error("SyntaxError in list comprehension: $inner")
        val varName = afterFor.substring(0, inIdx).trim()
        val rest = afterFor.substring(inIdx + 4).trim()
        val ifIdx = findTopLevelOperator(rest, " if ")
        val iterExpr = if (ifIdx >= 0) rest.substring(0, ifIdx).trim() else rest
        val filterExpr = if (ifIdx >= 0) rest.substring(ifIdx + 4).trim() else null

        val iterable = toList(evalExpr(iterExpr, env, functions, out, storageRoot, stepBudget, depth))
        val hadPrev = env.containsKey(varName)
        val prevVal = env[varName]
        val result = mutableListOf<Any?>()
        try {
            for (elem in iterable) {
                if (--stepBudget[0] <= 0) error("Comprehension step budget exceeded.")
                env[varName] = elem
                val include = if (filterExpr == null) true else isTruthy(
                    evalExpr(filterExpr, env, functions, out, storageRoot, stepBudget, depth)
                )
                if (include) {
                    result += evalExpr(itemExpr, env, functions, out, storageRoot, stepBudget, depth)
                }
            }
        } finally {
            if (hadPrev) env[varName] = prevVal else env.remove(varName)
        }
        return result
    }

    private fun evalSlice(
        target: Any?,
        sliceSpec: String,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int,
    ): Any {
        val parts = sliceSpec.split(":")
        val length = when (target) {
            is List<*> -> target.size
            is String -> target.length
            else -> error("Object is not sliceable")
        }
        val step = parts.getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() }?.let {
            (evalExpr(it, env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toInt()
                ?: error("Slice step must be numeric")
        } ?: 1
        if (step == 0) error("ValueError: slice step cannot be zero")

        fun normBound(raw: String?, defaultPos: Int, defaultNeg: Int): Int {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return if (step > 0) defaultPos else defaultNeg
            var idx = (evalExpr(trimmed, env, functions, out, storageRoot, stepBudget, depth) as? Number)?.toInt()
                ?: error("Slice index must be numeric")
            if (idx < 0) idx += length
            return if (step > 0) idx.coerceIn(0, length) else idx.coerceIn(-1, length - 1)
        }

        val start = normBound(parts.getOrNull(0), 0, length - 1)
        val stop = normBound(parts.getOrNull(1), length, -1)

        val indices = mutableListOf<Int>()
        var cur = start
        if (step > 0) {
            while (cur < stop && indices.size <= length) {
                if (cur in 0 until length) indices += cur
                cur += step
            }
        } else {
            while (cur > stop && indices.size <= length) {
                if (cur in 0 until length) indices += cur
                cur += step
            }
        }

        return when (target) {
            is List<*> -> indices.map { target[it] }.toMutableList()
            is String -> buildString { indices.forEach { append(target[it]) } }
            else -> emptyList<Any?>()
        }
    }

    private fun parseLiteralMethodCall(expr: String): Triple<String, String, String>? {
        val quote = expr[0]
        var idx = 1
        while (idx < expr.length) {
            if (expr[idx] == quote && expr[idx - 1] != '\\') break
            idx++
        }
        if (idx >= expr.length - 1 || expr[idx + 1] != '.') return null
        val literal = expr.substring(1, idx)
        val rest = expr.substring(idx + 2)
        val openIdx = rest.indexOf('(')
        if (openIdx <= 0 || !rest.endsWith(")")) return null
        val methodName = rest.substring(0, openIdx).trim()
        val argStr = rest.substring(openIdx + 1, rest.length - 1)
        return Triple(literal, methodName, argStr)
    }

    private fun containsMember(container: Any?, item: Any?): Boolean = when (container) {
        is List<*> -> container.any { compareValues(it, item, "==") }
        is Map<*, *> -> container.keys.any { compareValues(it, item, "==") }
        is String -> container.contains(item?.toString().orEmpty())
        else -> false
    }

    private fun evalFString(
        template: String,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int = 0,
    ): String {
        val sb = StringBuilder()
        var idx = 0
        while (idx < template.length) {
            val ch = template[idx]
            if (ch == '{') {
                if (idx + 1 < template.length && template[idx + 1] == '{') {
                    sb.append('{')
                    idx += 2
                    continue
                }
                var braceDepth = 1
                var end = idx + 1
                while (end < template.length && braceDepth > 0) {
                    when (template[end]) {
                        '{' -> braceDepth++
                        '}' -> braceDepth--
                    }
                    if (braceDepth > 0) end++
                }
                if (braceDepth != 0) error("SyntaxError: unclosed '{' in f-string")
                val innerExpr = template.substring(idx + 1, end).trim()
                val value = evalExpr(innerExpr, env, functions, out, storageRoot, stepBudget, depth)
                sb.append(formatValue(value))
                idx = end + 1
            } else if (ch == '}' && idx + 1 < template.length && template[idx + 1] == '}') {
                sb.append('}')
                idx += 2
            } else {
                sb.append(ch)
                idx++
            }
        }
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    private fun invokeDottedCall(
        dotted: String,
        args: List<Any?>,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int,
    ): Any? {
        val targetName = dotted.substringBefore('.')
        val member = dotted.substringAfter('.')
        when (targetName) {
            "math" -> return when (member) {
                "sqrt" -> sqrt((args.firstOrNull() as? Number)?.toDouble() ?: error("math.sqrt requires number"))
                "sin" -> sin((args.firstOrNull() as? Number)?.toDouble() ?: error("math.sin requires number"))
                "cos" -> cos((args.firstOrNull() as? Number)?.toDouble() ?: error("math.cos requires number"))
                "tan" -> tan((args.firstOrNull() as? Number)?.toDouble() ?: error("math.tan requires number"))
                "atan2" -> {
                    val y = (args.getOrNull(0) as? Number)?.toDouble() ?: error("math.atan2 requires 2 numbers")
                    val x = (args.getOrNull(1) as? Number)?.toDouble() ?: error("math.atan2 requires 2 numbers")
                    atan2(y, x)
                }
                "log" -> {
                    val x = (args.getOrNull(0) as? Number)?.toDouble() ?: error("math.log requires number")
                    val base = (args.getOrNull(1) as? Number)?.toDouble()
                    if (base != null) ln(x) / ln(base) else ln(x)
                }
                "log10" -> log10((args.firstOrNull() as? Number)?.toDouble() ?: error("math.log10 requires number"))
                "exp" -> exp((args.firstOrNull() as? Number)?.toDouble() ?: error("math.exp requires number"))
                "radians" -> Math.toRadians((args.firstOrNull() as? Number)?.toDouble() ?: error("math.radians requires number"))
                "degrees" -> Math.toDegrees((args.firstOrNull() as? Number)?.toDouble() ?: error("math.degrees requires number"))
                "gcd" -> {
                    var a = abs((args.getOrNull(0) as? Number)?.toLong() ?: error("math.gcd requires 2 ints"))
                    var b = abs((args.getOrNull(1) as? Number)?.toLong() ?: error("math.gcd requires 2 ints"))
                    while (b != 0L) { val t = a % b; a = b; b = t }
                    a
                }
                "factorial" -> {
                    val n = (args.firstOrNull() as? Number)?.toLong() ?: error("math.factorial requires int")
                    if (n < 0 || n > 20) error("ValueError: factorial arg out of range (0..20)")
                    var acc = 1L
                    for (k in 2L..n) acc *= k
                    acc
                }
                "abs", "fabs" -> abs((args.firstOrNull() as? Number)?.toDouble() ?: error("math.fabs requires number"))
                "floor" -> floor((args.firstOrNull() as? Number)?.toDouble() ?: error("math.floor requires number")).toLong()
                "ceil" -> ceil((args.firstOrNull() as? Number)?.toDouble() ?: error("math.ceil requires number")).toLong()
                "pow" -> {
                    val a = (args.getOrNull(0) as? Number)?.toDouble() ?: error("math.pow requires 2 numbers")
                    val b = (args.getOrNull(1) as? Number)?.toDouble() ?: error("math.pow requires 2 numbers")
                    a.pow(b)
                }
                else -> error("AttributeError: math.$member unsupported")
            }
            "json" -> return when (member) {
                "dumps" -> toJsonText(args.firstOrNull())
                "loads" -> parseJsonText(args.firstOrNull()?.toString() ?: error("json.loads requires string"))
                else -> error("AttributeError: json.$member unsupported")
            }
            "random", "datetime", "time", "uuid", "hashlib", "base64", "statistics", "re", "csv", "collections", "itertools" ->
                return PythonStdlibModules.dispatch(targetName, member, args)
            in QazPythonModuleCatalog.QAZ_MODULE_NAMES ->
                return QazPythonModuleCatalog.dispatch(targetName, member, args)
        }

        val obj = env[targetName] ?: error("NameError: '$targetName' is not defined")
        if (obj is PyInstance) {
            val method = obj.classDef.methods[member]
                ?: error("AttributeError: '${obj.classDef.name}' object has no method '$member'")
            return invokePyFunc(method, listOf(obj) + args, env, functions, out, storageRoot, stepBudget, depth)
        }
        return when (obj) {
            is MutableList<*> -> when (member) {
                "append" -> {
                    (obj as MutableList<Any?>).add(args.firstOrNull())
                    null
                }
                "extend" -> {
                    (obj as MutableList<Any?>).addAll(toList(args.firstOrNull()))
                    null
                }
                "insert" -> {
                    val m = obj as MutableList<Any?>
                    val idx = ((args.getOrNull(0) as? Number)?.toInt() ?: 0).coerceIn(0, m.size)
                    m.add(idx, args.getOrNull(1))
                    null
                }
                "remove" -> {
                    val m = obj as MutableList<Any?>
                    val target = args.firstOrNull()
                    val idx = m.indexOfFirst { compareValues(it, target, "==") }
                    if (idx < 0) error("ValueError: list.remove(x): x not in list")
                    m.removeAt(idx)
                    null
                }
                "clear" -> { (obj as MutableList<Any?>).clear(); null }
                "reverse" -> { (obj as MutableList<Any?>).reverse(); null }
                "sort" -> { (obj as MutableList<Any?>).sortWith { a, b -> compareDynamic(a, b) }; null }
                "copy" -> (obj as MutableList<Any?>).toMutableList()
                "index" -> {
                    val target = args.firstOrNull()
                    val idx = obj.indexOfFirst { compareValues(it, target, "==") }
                    if (idx < 0) error("ValueError: item is not in list")
                    idx.toLong()
                }
                "count" -> {
                    val target = args.firstOrNull()
                    obj.count { compareValues(it, target, "==") }.toLong()
                }
                "pop" -> {
                    val m = obj as MutableList<Any?>
                    if (m.isEmpty()) error("IndexError: pop from empty list")
                    val rawIdx = (args.firstOrNull() as? Number)?.toInt() ?: (m.size - 1)
                    val idx = if (rawIdx < 0) m.size + rawIdx else rawIdx
                    if (idx !in m.indices) error("IndexError: pop index out of range")
                    m.removeAt(idx)
                }
                else -> error("AttributeError: list has no method '$member'")
            }
            is MutableMap<*, *> -> when (member) {
                "keys" -> obj.keys.toMutableList()
                "values" -> obj.values.toMutableList()
                "items" -> obj.entries.map { mutableListOf(it.key, it.value) }.toMutableList()
                "get" -> obj[args.getOrNull(0)] ?: args.getOrNull(1)
                "pop" -> {
                    val key = args.getOrNull(0)
                    val m = obj as MutableMap<Any?, Any?>
                    if (m.containsKey(key)) m.remove(key) else if (args.size >= 2) args[1] else error("KeyError: $key")
                }
                "update" -> {
                    val other = args.firstOrNull() as? Map<*, *> ?: error("TypeError: dict.update expects dict")
                    (obj as MutableMap<Any?, Any?>).putAll(other)
                    null
                }
                "setdefault" -> {
                    val key = args.getOrNull(0)
                    val m = obj as MutableMap<Any?, Any?>
                    if (!m.containsKey(key)) m[key] = args.getOrNull(1)
                    m[key]
                }
                "clear" -> { (obj as MutableMap<Any?, Any?>).clear(); null }
                else -> error("AttributeError: dict has no method '$member'")
            }
            is String -> invokeStringMethod(obj, member, args)
            else -> error("AttributeError: '${obj::class.simpleName}' has no method '$member'")
        }
    }

    private fun invokeStringMethod(target: String, member: String, args: List<Any?>): Any = when (member) {
        "upper" -> target.uppercase()
        "lower" -> target.lowercase()
        "title" -> target.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        "strip" -> target.trim()
        "startswith" -> target.startsWith(args.firstOrNull()?.toString().orEmpty())
        "endswith" -> target.endsWith(args.firstOrNull()?.toString().orEmpty())
        "find" -> target.indexOf(args.firstOrNull()?.toString().orEmpty()).toLong()
        "count" -> {
            val sub = args.firstOrNull()?.toString().orEmpty()
            if (sub.isEmpty()) (target.length + 1).toLong() else target.windowed(sub.length, 1).count { it == sub }.toLong()
        }
        "isdigit" -> target.isNotEmpty() && target.all { it.isDigit() }
        "isalpha" -> target.isNotEmpty() && target.all { it.isLetter() }
        "replace" -> {
            val old = args.getOrNull(0)?.toString() ?: ""
            val new = args.getOrNull(1)?.toString() ?: ""
            target.replace(old, new)
        }
        "join" -> {
            val items = toList(args.firstOrNull())
            items.joinToString(target) { formatValue(it) }
        }
        "split" -> {
            val sep = args.firstOrNull()?.toString()
            (if (sep == null) target.trim().split(Regex("\\s+")) else target.split(sep)).toMutableList()
        }
        else -> error("AttributeError: str has no method '$member'")
    }

    private fun invokeCallable(
        callable: Any?,
        args: List<Any?>,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int,
    ): Any? = when (callable) {
        is PyLambda -> {
            if (depth >= MAX_RECURSION_DEPTH) error("RecursionError: maximum recursion depth ($MAX_RECURSION_DEPTH) exceeded")
            val localEnv = env.toMutableMap()
            callable.params.forEachIndexed { idx, p -> localEnv[p] = args.getOrNull(idx) }
            evalExpr(callable.bodyExpr, localEnv, functions, out, storageRoot, stepBudget, depth + 1)
        }
        is PyFunc -> invokePyFunc(callable, args, env, functions, out, storageRoot, stepBudget, depth)
        is PyClassDef -> {
            val inst = PyInstance(callable)
            callable.methods["__init__"]?.let { initFn ->
                invokePyFunc(initFn, listOf(inst) + args, env, functions, out, storageRoot, stepBudget, depth)
            }
            inst
        }
        else -> error("TypeError: object '${formatValue(callable)}' is not callable")
    }

    private fun invokePyFunc(
        userFn: PyFunc,
        args: List<Any?>,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int,
    ): Any? {
        if (depth >= MAX_RECURSION_DEPTH) {
            error("RecursionError: maximum recursion depth ($MAX_RECURSION_DEPTH) exceeded")
        }
        val localEnv = env.toMutableMap()
        userFn.params.forEachIndexed { idx, p ->
            localEnv[p.name] = if (idx < args.size) {
                args[idx]
            } else if (p.defaultExpr != null) {
                evalExpr(p.defaultExpr, env, functions, out, storageRoot, stepBudget, depth + 1)
            } else {
                null
            }
        }
        return try {
            runBlock(userFn.body, 0, userFn.body.size, 0, localEnv, functions, out, storageRoot, stepBudget, depth + 1)
            null
        } catch (ret: ReturnSignal) {
            ret.value
        }
    }

    private fun invokeFunction(
        name: String,
        args: List<Any?>,
        env: MutableMap<String, Any?>,
        functions: MutableMap<String, PyFunc>,
        out: StringBuilder,
        storageRoot: File,
        stepBudget: IntArray,
        depth: Int = 0,
    ): Any? {
        when (name) {
            "print" -> {
                out.append(args.joinToString(" ") { formatValue(it) }).append('\n')
                return null
            }
            "len" -> return when (val v = args.firstOrNull()) {
                is Collection<*> -> v.size.toLong()
                is String -> v.length.toLong()
                is Map<*, *> -> v.size.toLong()
                else -> 0L
            }
            "range" -> {
                val start = if (args.size >= 2) (args[0] as Number).toLong() else 0L
                val stop = if (args.size >= 2) (args[1] as Number).toLong() else (args.firstOrNull() as? Number)?.toLong() ?: 0L
                val step = if (args.size >= 3) (args[2] as Number).toLong() else 1L
                if (step == 0L) error("ValueError: range() arg 3 must not be zero")
                return if (step > 0) (start until stop step step).toMutableList()
                else (start downTo (stop + 1L) step -step).toMutableList()
            }
            "enumerate" -> {
                val list = toList(args.firstOrNull())
                val startIdx = (args.getOrNull(1) as? Number)?.toLong() ?: 0L
                return list.mapIndexed { idx, v -> mutableListOf<Any?>(startIdx + idx, v) }.toMutableList()
            }
            "zip" -> {
                val lists = args.map { toList(it) }
                if (lists.isEmpty()) return mutableListOf<Any?>()
                val minSize = lists.minOf { it.size }
                return (0 until minSize).map { idx ->
                    lists.map { it[idx] }.toMutableList()
                }.toMutableList()
            }
            "map" -> {
                val fn = args.getOrNull(0)
                val seq = toList(args.getOrNull(1))
                return seq.map { elem -> invokeCallable(fn, listOf(elem), env, functions, out, storageRoot, stepBudget, depth) }.toMutableList()
            }
            "filter" -> {
                val fn = args.getOrNull(0)
                val seq = toList(args.getOrNull(1))
                return seq.filter { elem ->
                    if (fn == null) isTruthy(elem)
                    else isTruthy(invokeCallable(fn, listOf(elem), env, functions, out, storageRoot, stepBudget, depth))
                }.toMutableList()
            }
            "reversed" -> return toList(args.firstOrNull()).reversed().toMutableList()
            "any" -> return toList(args.firstOrNull()).any { isTruthy(it) }
            "all" -> return toList(args.firstOrNull()).all { isTruthy(it) }
            "bool" -> return isTruthy(args.firstOrNull())
            "list" -> return toList(args.firstOrNull()).toMutableList()
            "sum" -> {
                val list = toList(args.firstOrNull())
                return list.sumOf { (it as? Number)?.toDouble() ?: 0.0 }.let {
                    if (it % 1.0 == 0.0) it.toLong() else it
                }
            }
            "min" -> {
                val list = if (args.size == 1 && args[0] is List<*>) toList(args[0]) else args
                return list.minWithOrNull { a, b -> compareDynamic(a, b) }
            }
            "max" -> {
                val list = if (args.size == 1 && args[0] is List<*>) toList(args[0]) else args
                return list.maxWithOrNull { a, b -> compareDynamic(a, b) }
            }
            "sorted" -> {
                val list = toList(args.firstOrNull())
                return list.sortedWith { a, b -> compareDynamic(a, b) }.toMutableList()
            }
            "abs" -> {
                val n = args.firstOrNull() as? Number ?: error("abs requires numeric argument")
                return if (n is Double || n is Float) abs(n.toDouble()) else abs(n.toLong())
            }
            "round" -> {
                val n = args.firstOrNull() as? Number ?: error("round requires numeric argument")
                val ndigits = (args.getOrNull(1) as? Number)?.toInt()
                return if (ndigits == null) {
                    n.toDouble().roundToLong()
                } else {
                    val scale = 10.0.pow(ndigits)
                    (n.toDouble() * scale).roundToLong() / scale
                }
            }
            "isinstance" -> {
                val obj = args.getOrNull(0)
                val target = args.getOrNull(1)
                return when (target) {
                    is PyClassDef -> obj is PyInstance && obj.classDef.name == target.name
                    is String -> when (target.lowercase()) {
                        "int" -> obj is Long || obj is Int
                        "float" -> obj is Double || obj is Float
                        "str" -> obj is String
                        "bool" -> obj is Boolean
                        "list" -> obj is List<*>
                        "dict" -> obj is Map<*, *>
                        else -> false
                    }
                    else -> false
                }
            }
            "str" -> return formatValue(args.firstOrNull())
            "int" -> return when (val v = args.firstOrNull()) {
                is Number -> v.toLong()
                is String -> {
                    val base = (args.getOrNull(1) as? Number)?.toInt() ?: 10
                    val s = v.trim()
                    when {
                        s.startsWith("0x", true) -> s.substring(2).toLongOrNull(16) ?: 0L
                        s.startsWith("0b", true) -> s.substring(2).toLongOrNull(2) ?: 0L
                        else -> s.toLongOrNull(base) ?: 0L
                    }
                }
                else -> 0L
            }
            "float" -> return (args.firstOrNull() as? Number)?.toDouble() ?: args.firstOrNull()?.toString()?.toDoubleOrNull() ?: 0.0
            "hex" -> {
                val n = (args.firstOrNull() as? Number)?.toLong() ?: error("TypeError: hex() expects integer")
                return if (n < 0) "-0x" + (-n).toString(16) else "0x" + n.toString(16)
            }
            "bin" -> {
                val n = (args.firstOrNull() as? Number)?.toLong() ?: error("TypeError: bin() expects integer")
                return if (n < 0) "-0b" + (-n).toString(2) else "0b" + n.toString(2)
            }
            "ord" -> {
                val s = args.firstOrNull()?.toString() ?: error("TypeError: ord() expects character")
                if (s.length != 1) error("TypeError: ord() expected a character of length 1")
                return s[0].code.toLong()
            }
            "chr" -> {
                val code = (args.firstOrNull() as? Number)?.toInt() ?: error("TypeError: chr() expects integer")
                return code.toChar().toString()
            }
            "dict" -> return linkedMapOf<Any?, Any?>()
            "type" -> return when (val v = args.firstOrNull()) {
                null -> "<class 'NoneType'>"
                is Boolean -> "<class 'bool'>"
                is Long, is Int -> "<class 'int'>"
                is Double, is Float -> "<class 'float'>"
                is String -> "<class 'str'>"
                is List<*> -> "<class 'list'>"
                is Map<*, *> -> "<class 'dict'>"
                is PyInstance -> "<class '${v.classDef.name}'>"
                is PyLambda -> "<class 'function'>"
                else -> "<class 'object'>"
            }
            "list_vol" -> return (storageRoot.listFiles()?.map { it.name } ?: emptyList<String>()).toMutableList()
            "write_vol" -> {
                val fileName = args.getOrNull(0)?.toString()?.trim()?.replace("/", "_") ?: error("write_vol requires filename")
                val data = args.getOrNull(1)?.toString() ?: ""
                val file = File(storageRoot, "volumes/$fileName").canonicalFile
                check(file.path.startsWith(storageRoot.canonicalPath)) { "Volume write blocked outside Tier 4" }
                file.parentFile?.mkdirs()
                file.writeText(data)
                return data.length.toLong()
            }
            "read_vol" -> {
                val fileName = args.getOrNull(0)?.toString()?.trim()?.replace("/", "_") ?: error("read_vol requires filename")
                val file = File(storageRoot, "volumes/$fileName").canonicalFile
                check(file.path.startsWith(storageRoot.canonicalPath)) { "Volume read blocked outside Tier 4" }
                return if (file.isFile) file.readText() else ""
            }
        }
        val envCallable = env[name]
        if (envCallable is PyLambda || envCallable is PyClassDef || envCallable is PyFunc) {
            return invokeCallable(envCallable, args, env, functions, out, storageRoot, stepBudget, depth)
        }
        val userFn = functions[name] ?: error("NameError: function '$name' is not defined")
        return invokePyFunc(userFn, args, env, functions, out, storageRoot, stepBudget, depth)
    }

    private fun toJsonText(v: Any?): String = when (v) {
        null -> "null"
        is Boolean -> v.toString()
        is Number -> v.toString()
        is String -> JSONObject.quote(v)
        is Map<*, *> -> {
            val obj = JSONObject()
            v.forEach { (k, value) -> obj.put(k?.toString() ?: "null", toJsonCompat(value)) }
            obj.toString()
        }
        is List<*> -> {
            val arr = JSONArray()
            v.forEach { arr.put(toJsonCompat(it)) }
            arr.toString()
        }
        else -> JSONObject.quote(v.toString())
    }

    private fun toJsonCompat(v: Any?): Any? = when (v) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().also { obj ->
            v.forEach { (k, value) -> obj.put(k?.toString() ?: "null", toJsonCompat(value)) }
        }
        is List<*> -> JSONArray().also { arr ->
            v.forEach { arr.put(toJsonCompat(it)) }
        }
        else -> v
    }

    private fun parseJsonText(raw: String): Any? {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("{") -> jsonObjToMap(JSONObject(trimmed))
            trimmed.startsWith("[") -> jsonArrToList(JSONArray(trimmed))
            trimmed == "null" -> null
            trimmed == "true" -> true
            trimmed == "false" -> false
            trimmed.toLongOrNull() != null -> trimmed.toLong()
            trimmed.toDoubleOrNull() != null -> trimmed.toDouble()
            else -> trimmed.trim('"')
        }
    }

    private fun jsonObjToMap(obj: JSONObject): MutableMap<Any?, Any?> {
        val out = linkedMapOf<Any?, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = fromJsonCompat(obj.get(k))
        }
        return out
    }

    private fun jsonArrToList(arr: JSONArray): MutableList<Any?> {
        val out = mutableListOf<Any?>()
        for (i in 0 until arr.length()) {
            out.add(fromJsonCompat(arr.get(i)))
        }
        return out
    }

    private fun fromJsonCompat(v: Any?): Any? = when (v) {
        null, JSONObject.NULL -> null
        is JSONObject -> jsonObjToMap(v)
        is JSONArray -> jsonArrToList(v)
        is Int -> v.toLong()
        else -> v
    }

    private fun compareDynamic(a: Any?, b: Any?): Int = when {
        a is Number && b is Number -> a.toDouble().compareTo(b.toDouble())
        else -> formatValue(a).compareTo(formatValue(b))
    }

    private fun noInnerUnescapedQuote(expr: String, quote: Char): Boolean {
        var inString = false
        for (idx in expr.indices) {
            if (expr[idx] == quote && (idx == 0 || expr[idx - 1] != '\\')) {
                if (idx == 0) inString = true
                else if (idx == expr.lastIndex) return inString
                else return false
            }
        }
        return false
    }

    private fun isBalancedOuterBrackets(expr: String, open: Char, close: Char): Boolean {
        var depth = 0
        var quote: Char? = null
        for (idx in expr.indices) {
            val ch = expr[idx]
            if (quote != null) {
                if (ch == quote && (idx == 0 || expr[idx - 1] != '\\')) quote = null
                continue
            }
            if (ch == '\'' || ch == '"') {
                quote = ch
                continue
            }
            if (ch == open) depth++
            else if (ch == close) {
                depth--
                if (depth == 0 && idx < expr.lastIndex) return false
            }
        }
        return depth == 0
    }

    private fun findMatchingOpenBracketFromRight(expr: String): Int {
        var depth = 0
        var quote: Char? = null
        for (idx in expr.lastIndex downTo 0) {
            val ch = expr[idx]
            if (quote != null) {
                if (ch == quote && (idx == 0 || expr[idx - 1] != '\\')) quote = null
                continue
            }
            if (ch == '\'' || ch == '"') {
                quote = ch
                continue
            }
            if (ch == ']') depth++
            else if (ch == '[') {
                depth--
                if (depth == 0) return idx
            }
        }
        return -1
    }

    private fun findTopLevelChar(input: String, target: Char): Int {
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        for (i in input.indices) {
            val ch = input[i]
            if (quote != null) {
                if (ch == quote && (i == 0 || input[i - 1] != '\\')) quote = null
                continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                '(' -> paren++
                ')' -> paren--
                '[' -> bracket++
                ']' -> bracket--
                '{' -> brace++
                '}' -> brace--
                target -> if (paren == 0 && bracket == 0 && brace == 0) return i
            }
        }
        return -1
    }

    private fun splitTopLevelArgs(input: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        for (i in input.indices) {
            val ch = input[i]
            when {
                quote != null -> {
                    cur.append(ch)
                    if (ch == quote && (i == 0 || input[i - 1] != '\\')) quote = null
                }
                ch == '\'' || ch == '"' -> {
                    quote = ch
                    cur.append(ch)
                }
                ch == '(' -> { paren++; cur.append(ch) }
                ch == ')' -> { paren--; cur.append(ch) }
                ch == '[' -> { bracket++; cur.append(ch) }
                ch == ']' -> { bracket--; cur.append(ch) }
                ch == '{' -> { brace++; cur.append(ch) }
                ch == '}' -> { brace--; cur.append(ch) }
                ch == ',' && paren == 0 && bracket == 0 && brace == 0 -> {
                    result.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        if (cur.isNotBlank()) result.add(cur.toString().trim())
        return result
    }

    private fun findTopLevelOperator(expr: String, op: String): Int {
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        var i = 0
        while (i <= expr.length - op.length) {
            val ch = expr[i]
            if (quote != null) {
                if (ch == quote && (i == 0 || expr[i - 1] != '\\')) quote = null
                i++; continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                '(' -> paren++
                ')' -> paren--
                '[' -> bracket++
                ']' -> bracket--
                '{' -> brace++
                '}' -> brace--
                else -> if (paren == 0 && bracket == 0 && brace == 0 && expr.startsWith(op, i)) return i
            }
            i++
        }
        return -1
    }

    private fun findTopLevelOperatorRight(expr: String, ops: List<String>): Pair<Int, String>? {
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        for (i in expr.length - 1 downTo 1) {
            val ch = expr[i]
            if (quote != null) {
                if (ch == quote && expr[i - 1] != '\\') quote = null
                continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                ')' -> paren++
                '(' -> paren--
                ']' -> bracket++
                '[' -> bracket--
                '}' -> brace++
                '{' -> brace--
                else -> if (paren == 0 && bracket == 0 && brace == 0) {
                    val s = ch.toString()
                    if (s in ops) return i to s
                }
            }
        }
        return null
    }

    private fun findTopLevelComparisonOperator(expr: String, op: String): Int {
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        var i = 0
        while (i <= expr.length - op.length) {
            val ch = expr[i]
            if (quote != null) {
                if (ch == quote && (i == 0 || expr[i - 1] != '\\')) quote = null
                i++; continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                '(' -> paren++
                ')' -> paren--
                '[' -> bracket++
                ']' -> bracket--
                '{' -> brace++
                '}' -> brace--
                else -> if (paren == 0 && bracket == 0 && brace == 0 && expr.startsWith(op, i)) {
                    val isShiftConflict = (op == "<" && (expr.startsWith("<<", i) || (i > 0 && expr[i - 1] == '<'))) ||
                        (op == ">" && (expr.startsWith(">>", i) || (i > 0 && expr[i - 1] == '>')))
                    if (!isShiftConflict) return i
                }
            }
            i++
        }
        return -1
    }

    private fun findTopLevelShiftRight(expr: String): Pair<Int, String>? {
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        var i = expr.length - 2
        while (i >= 1) {
            val ch = expr[i + 1]
            if (quote != null) {
                if (ch == quote && expr[i] != '\\') quote = null
                i--
                continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                ')' -> paren++
                '(' -> paren--
                ']' -> bracket++
                '[' -> bracket--
                '}' -> brace++
                '{' -> brace--
                '>' -> if (paren == 0 && bracket == 0 && brace == 0 && expr[i] == '>') return i to ">>"
                '<' -> if (paren == 0 && bracket == 0 && brace == 0 && expr[i] == '<') return i to "<<"
            }
            i--
        }
        return null
    }

    private fun addValues(a: Any?, b: Any?): Any = when {
        a is String || b is String -> formatValue(a) + formatValue(b)
        a is Double || b is Double -> (a as Number).toDouble() + (b as Number).toDouble()
        a is Number && b is Number -> a.toLong() + b.toLong()
        a is List<*> && b is List<*> -> a + b
        else -> error("Unsupported '+' operand types")
    }

    private fun subValues(a: Any?, b: Any?): Any = when {
        a is Double || b is Double -> (a as Number).toDouble() - (b as Number).toDouble()
        a is Number && b is Number -> a.toLong() - b.toLong()
        else -> error("Unsupported '-' operand types")
    }

    private fun findTopLevelDoubleOpRight(expr: String, op: String): Int {
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        var i = expr.length - op.length
        while (i >= 1) {
            val ch = expr[i + 1]
            if (quote != null) {
                if (ch == quote && expr[i] != '\\') quote = null
                i--
                continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                ')' -> paren++
                '(' -> paren--
                ']' -> bracket++
                '[' -> bracket--
                '}' -> brace++
                '{' -> brace--
                else -> if (paren == 0 && bracket == 0 && brace == 0 && expr.startsWith(op, i)) return i
            }
            i--
        }
        return -1
    }

    private fun findTopLevelSingleMulDivRight(expr: String): Pair<Int, String>? {
        var paren = 0
        var bracket = 0
        var brace = 0
        var quote: Char? = null
        for (i in expr.length - 1 downTo 1) {
            val ch = expr[i]
            if (quote != null) {
                if (ch == quote && expr[i - 1] != '\\') quote = null
                continue
            }
            when (ch) {
                '\'', '"' -> quote = ch
                ')' -> paren++
                '(' -> paren--
                ']' -> bracket++
                '[' -> bracket--
                '}' -> brace++
                '{' -> brace--
                '*' -> if (paren == 0 && bracket == 0 && brace == 0 && expr[i - 1] != '*' && expr.getOrNull(i + 1) != '*') return i to "*"
                '/' -> if (paren == 0 && bracket == 0 && brace == 0 && expr[i - 1] != '/' && expr.getOrNull(i + 1) != '/') return i to "/"
                '%' -> if (paren == 0 && bracket == 0 && brace == 0) return i to "%"
            }
        }
        return null
    }

    private fun mulDivValues(a: Any?, b: Any?, op: String): Any {
        if (op == "*" && a is String && b is Number) {
            return a.repeat(b.toInt().coerceIn(0, 1024))
        }
        if (op == "*" && a is List<*> && b is Number) {
            val reps = b.toInt().coerceIn(0, 1024)
            return MutableList(reps) { a }.flatten().toMutableList()
        }
        val x = (a as? Number)?.toDouble() ?: error("Numeric operand expected")
        val y = (b as? Number)?.toDouble() ?: error("Numeric operand expected")
        return when (op) {
            "*" -> if (a is Long && b is Long) a * b else x * y
            "/" -> {
                if (y == 0.0) error("ZeroDivisionError: division by zero")
                x / y
            }
            "//" -> {
                if (y == 0.0) error("ZeroDivisionError: integer division by zero")
                floor(x / y).toLong()
            }
            "**" -> if (a is Long && b is Long && b >= 0) x.pow(y).toLong() else x.pow(y)
            "%" -> {
                if (y == 0.0) error("ZeroDivisionError: integer modulo by zero")
                if (a is Long && b is Long) a % b else x % y
            }
            else -> 0L
        }
    }

    private fun compareValues(a: Any?, b: Any?, op: String): Boolean {
        return when (op) {
            "==" -> a == b || ((a is Number && b is Number) && a.toDouble() == b.toDouble())
            "!=" -> !compareValues(a, b, "==")
            ">" -> ((a as Number).toDouble() > (b as Number).toDouble())
            "<" -> ((a as Number).toDouble() < (b as Number).toDouble())
            ">=" -> ((a as Number).toDouble() >= (b as Number).toDouble())
            "<=" -> ((a as Number).toDouble() <= (b as Number).toDouble())
            else -> false
        }
    }

    private fun isTruthy(v: Any?): Boolean = when (v) {
        null -> false
        is Boolean -> v
        is Number -> v.toDouble() != 0.0
        is String -> v.isNotEmpty()
        is Collection<*> -> v.isNotEmpty()
        is Map<*, *> -> v.isNotEmpty()
        else -> true
    }

    private fun toList(v: Any?): List<Any?> = when (v) {
        is List<*> -> v
        is String -> v.map { it.toString() }
        is Map<*, *> -> v.keys.toList()
        else -> emptyList()
    }

    internal fun formatValue(v: Any?): String = when (v) {
        null -> "None"
        is Boolean -> if (v) "True" else "False"
        is List<*> -> "[" + v.joinToString(", ") { formatValue(it) } + "]"
        is Map<*, *> -> "{" + v.entries.joinToString(", ") { "${formatValue(it.key)}: ${formatValue(it.value)}" } + "}"
        else -> v.toString()
    }
}
