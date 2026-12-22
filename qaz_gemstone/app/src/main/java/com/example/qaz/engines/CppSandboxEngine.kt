package com.example.qaz.engines

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin sandboxed C++20 subset runner and static safety analyzer for QAZ Level 3/4.
 * Zero dynamic native loading (DCL) — safe under Google Play Creator Program rules.
 */
object CppSandboxEngine {

    data class ExecutionResult(
        val stdout: String,
        val exitCode: Int = 0,
        val error: String? = null,
        val elapsedMs: Long = 0L,
        val safetyWarnings: List<String> = emptyList(),
    )

    private const val MAX_RECURSION_DEPTH = 64
    private val TYPE_PREFIX_REGEX = Regex(
        """^(?:(?:const|constexpr|static|unsigned|signed)\s+)*(?:long\s+long|long\s+double|std::string|std::size_t|size_t|uint64_t|int64_t|uint32_t|int32_t|int|long|double|float|bool|char|auto|void)(?:\s*[&*])?\s+(.+)$"""
    )
    private val VECTOR_DECL_REGEX = Regex(
        """^(?:const\s+)?(?:std::)?vector\s*<[^>]+>\s+([a-zA-Z_][a-zA-Z0-9_]*)\s*(?:=\s*(.+))?$"""
    )

    private data class CppFunc(
        val name: String,
        val params: List<String>,
        val body: String,
    )

    private data class CppStructDef(
        val name: String,
        val fields: List<Pair<String, String>>,
    )

    private class CppStructInstance(
        val typeName: String,
        val fields: MutableMap<String, Any?> = linkedMapOf(),
    ) {
        override fun toString(): String = "$typeName{${fields.entries.joinToString(", ") { "${it.key}=${formatVal(it.value)}" }}}"
    }

    private class ReturnSignal(val value: Any?) : RuntimeException()
    private class BreakSignal : RuntimeException()
    private class ContinueSignal : RuntimeException()

    fun analyzeSafety(source: String): List<String> {
        val warnings = mutableListOf<String>()
        val lines = source.replace("\r\n", "\n").split('\n')
        lines.forEachIndexed { idx, raw ->
            val line = raw.trim()
            val ln = idx + 1
            if (line.startsWith("//")) return@forEachIndexed
            if (Regex("""\b(gets|strcpy|strcat|sprintf|vsprintf)\s*\(""").containsMatchIn(line)) {
                warnings += "Line $ln [HIGH]: Unbounded C string function detected; prefer std::string or snprintf."
            }
            if (Regex("""\bsystem\s*\(""").containsMatchIn(line)) {
                warnings += "Line $ln [CRIT]: Shell invocation via system() is unsafe inside sandboxed builds."
            }
            if (Regex("""\b(malloc|calloc|realloc)\s*\(""").containsMatchIn(line)) {
                warnings += "Line $ln [WARN]: Raw heap allocation; prefer std::vector or std::unique_ptr (RAII)."
            }
            if (Regex("""\breinterpret_cast\s*<""").containsMatchIn(line)) {
                warnings += "Line $ln [INFO]: reinterpret_cast reduces type safety; audit alignment and aliasing."
            }
        }
        return warnings
    }

    fun execute(source: String, maxSteps: Int = 50_000): ExecutionResult {
        val start = System.currentTimeMillis()
        val output = StringBuilder()
        val warnings = analyzeSafety(source)
        return try {
            val cleaned = stripComments(source)
            val defines = mutableMapOf<String, String>()
            val topLevelTokens = preprocessLines(cleaned, defines)
            val env = mutableMapOf<String, Any?>(
                "__cplusplus" to 202002L,
                "__QAZ_HEX" to false,
            )
            val structs = mutableMapOf<String, CppStructDef>()
            val functions = mutableMapOf<String, CppFunc>()
            val topStmts = mutableListOf<String>()

            parseTopLevel(topLevelTokens, structs, functions, topStmts)
            val budget = intArrayOf(maxSteps)
            var exitCode = 0

            topStmts.forEach { stmt ->
                execStatement(stmt, env, structs, functions, output, budget, 0)
            }

            val mainFn = functions["main"]
            if (mainFn != null) {
                val res = try {
                    execBlock(mainFn.body, env.toMutableMap(), structs, functions, output, budget, 1)
                    0L
                } catch (ret: ReturnSignal) {
                    (ret.value as? Number)?.toLong() ?: 0L
                }
                exitCode = res.toInt()
            } else if (topStmts.isEmpty() && functions.isNotEmpty()) {
                error("Linker error: undefined reference to `main()`")
            }

            ExecutionResult(
                stdout = output.toString().ifEmpty { "(C++20 program exited with code $exitCode)" },
                exitCode = exitCode,
                error = null,
                elapsedMs = System.currentTimeMillis() - start,
                safetyWarnings = warnings,
            )
        } catch (ex: Exception) {
            ExecutionResult(
                stdout = output.toString(),
                exitCode = 1,
                error = ex.message ?: ex.javaClass.simpleName,
                elapsedMs = System.currentTimeMillis() - start,
                safetyWarnings = warnings,
            )
        }
    }

    private fun stripComments(src: String): String {
        val out = StringBuilder(src.length)
        var i = 0
        var quote: Char? = null
        while (i < src.length) {
            val ch = src[i]
            if (quote != null) {
                out.append(ch)
                if (ch == quote && (i == 0 || src[i - 1] != '\\')) quote = null
                i++
                continue
            }
            if (ch == '"' || ch == '\'') {
                quote = ch
                out.append(ch)
                i++
                continue
            }
            if (ch == '/' && i + 1 < src.length && src[i + 1] == '/') {
                while (i < src.length && src[i] != '\n') i++
                continue
            }
            if (ch == '/' && i + 1 < src.length && src[i + 1] == '*') {
                i += 2
                while (i + 1 < src.length && !(src[i] == '*' && src[i + 1] == '/')) i++
                i += 2
                continue
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }

    private fun preprocessLines(src: String, defines: MutableMap<String, String>): String {
        val out = StringBuilder()
        for (raw in src.split('\n')) {
            val t = raw.trim()
            when {
                t.startsWith("#include") -> Unit
                t.startsWith("#pragma") -> Unit
                t.startsWith("#define ") -> {
                    val rest = t.removePrefix("#define ").trim()
                    val sp = rest.indexOfFirst { it.isWhitespace() }
                    if (sp > 0) {
                        defines[rest.substring(0, sp).trim()] = rest.substring(sp + 1).trim()
                    }
                }
                t.startsWith("using namespace ") -> Unit
                else -> {
                    var line = raw
                    defines.forEach { (k, v) ->
                        line = line.replace(Regex("""\b${Regex.escape(k)}\b"""), v)
                    }
                    out.append(line).append('\n')
                }
            }
        }
        return out.toString()
    }

    private fun parseTopLevel(
        code: String,
        structs: MutableMap<String, CppStructDef>,
        functions: MutableMap<String, CppFunc>,
        topStmts: MutableList<String>,
    ) {
        val units = splitTopLevelBlocksOrStatements(code)
        for (unit in units) {
            val t = unit.trim()
            if (t.isEmpty()) continue
            if (t.startsWith("struct ") && t.contains("{") && t.endsWith("}")) {
                val name = t.removePrefix("struct ").substringBefore('{').trim()
                val body = t.substringAfter('{').substringBeforeLast('}')
                val fields = body.split(';')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapNotNull { decl ->
                        val parts = decl.split(Regex("\\s+")).filter { it.isNotEmpty() }
                        if (parts.size >= 2) {
                            val fieldName = parts.last().trimEnd(';')
                            val defVal = decl.substringAfter('=', "").trim()
                            fieldName to defVal
                        } else null
                    }
                structs[name] = CppStructDef(name, fields)
                continue
            }
            val fnMatch = Regex("""^[a-zA-Z_][a-zA-Z0-9_:<>\s\*&]*\s+([a-zA-Z_][a-zA-Z0-9_]*)\s*\(([^)]*)\)\s*\{([\s\S]*)\}$""").matchEntire(t)
            if (fnMatch != null) {
                val name = fnMatch.groupValues[1]
                val rawParams = fnMatch.groupValues[2].trim()
                val body = fnMatch.groupValues[3]
                val params = if (rawParams.isEmpty() || rawParams == "void") {
                    emptyList()
                } else {
                    splitTopLevelArgs(rawParams).map { p ->
                        p.trim().substringAfterLast(' ').trimStart('&', '*')
                    }
                }
                functions[name] = CppFunc(name, params, body)
                continue
            }
            topStmts += t.removeSuffix(";").trim()
        }
    }

    private fun splitTopLevelBlocksOrStatements(code: String): List<String> {
        val items = mutableListOf<String>()
        val cur = StringBuilder()
        var paren = 0
        var brace = 0
        var quote: Char? = null
        var i = 0
        while (i < code.length) {
            val ch = code[i]
            if (quote != null) {
                cur.append(ch)
                if (ch == quote && (i == 0 || code[i - 1] != '\\')) quote = null
                i++
                continue
            }
            when (ch) {
                '"', '\'' -> {
                    quote = ch
                    cur.append(ch)
                }
                '(' -> { paren++; cur.append(ch) }
                ')' -> { paren--; cur.append(ch) }
                '{' -> { brace++; cur.append(ch) }
                '}' -> {
                    brace--
                    cur.append(ch)
                    if (brace == 0 && paren == 0) {
                        val trimmed = cur.toString().trim()
                        val nextNonWs = nextNonWhitespaceChar(code, i + 1)
                        val isControlFollow = (trimmed.startsWith("if ") || trimmed.startsWith("if(")) &&
                            code.substring(i + 1).trimStart().startsWith("else")
                        val isStructSemi = (trimmed.startsWith("struct ") && nextNonWs == ';')
                        if (!isControlFollow && !isStructSemi) {
                            items += trimmed
                            cur.clear()
                        }
                    }
                }
                ';' -> {
                    if (paren == 0 && brace == 0) {
                        val s = cur.toString().trim()
                        if (s.isNotEmpty()) items += s
                        cur.clear()
                    } else {
                        cur.append(ch)
                    }
                }
                else -> cur.append(ch)
            }
            i++
        }
        val tail = cur.toString().trim()
        if (tail.isNotEmpty()) items += tail
        return items
    }

    private fun nextNonWhitespaceChar(s: String, start: Int): Char? {
        for (idx in start until s.length) {
            if (!s[idx].isWhitespace()) return s[idx]
        }
        return null
    }

    private fun execBlock(
        blockCode: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ) {
        val statements = splitTopLevelBlocksOrStatements(blockCode)
        for (rawStmt in statements) {
            if (--budget[0] <= 0) error("Execution step limit reached inside C++20 sandbox.")
            execStatement(rawStmt, env, structs, functions, out, budget, depth)
        }
    }

    private fun execStatement(
        rawStmt: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ) {
        val stmt = rawStmt.trim().removeSuffix(";").trim()
        if (stmt.isEmpty()) return

        when {
            stmt == "break" -> throw BreakSignal()
            stmt == "continue" -> throw ContinueSignal()
            stmt == "return" -> throw ReturnSignal(null)
            stmt.startsWith("return ") -> {
                val valExpr = stmt.removePrefix("return ").trim()
                throw ReturnSignal(evalExpr(valExpr, env, structs, functions, out, budget, depth))
            }
            stmt.startsWith("{") && stmt.endsWith("}") -> {
                execBlock(stmt.substring(1, stmt.length - 1), env.toMutableMap(), structs, functions, out, budget, depth)
            }
            stmt.startsWith("if") && (stmt.getOrNull(2) == ' ' || stmt.getOrNull(2) == '(') -> {
                execIfChain(stmt, env, structs, functions, out, budget, depth)
            }
            stmt.startsWith("for") && (stmt.getOrNull(3) == ' ' || stmt.getOrNull(3) == '(') -> {
                execForLoop(stmt, env, structs, functions, out, budget, depth)
            }
            stmt.startsWith("while") && (stmt.getOrNull(5) == ' ' || stmt.getOrNull(5) == '(') -> {
                execWhileLoop(stmt, env, structs, functions, out, budget, depth)
            }
            stmt.startsWith("std::cout") || stmt.startsWith("cout") -> {
                execCout(stmt, env, structs, functions, out, budget, depth)
            }
            else -> execSimpleStatement(stmt, env, structs, functions, out, budget, depth)
        }
    }

    private fun execCout(
        stmt: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ) {
        val parts = splitTopLevelStreamOps(stmt)
        for (part in parts.drop(1)) {
            val tok = part.trim()
            when (tok) {
                "std::endl", "endl" -> out.append('\n')
                "std::hex", "hex" -> env["__QAZ_HEX"] = true
                "std::dec", "dec" -> env["__QAZ_HEX"] = false
                else -> {
                    val v = evalExpr(tok, env, structs, functions, out, budget, depth)
                    val hexMode = env["__QAZ_HEX"] == true
                    if (hexMode && (v is Long || v is Int)) {
                        out.append((v as Number).toLong().toString(16))
                    } else {
                        out.append(formatVal(v))
                    }
                }
            }
        }
    }

    private fun execIfChain(
        stmt: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ) {
        var remaining = stmt.trim()
        while (remaining.isNotEmpty()) {
            when {
                remaining.startsWith("if") -> {
                    val (cond, afterCond) = extractParenBlock(remaining.removePrefix("if").trimStart())
                    val (thenBody, rest) = extractBraceOrSingleStmt(afterCond.trimStart())
                    if (isTruthy(evalExpr(cond, env, structs, functions, out, budget, depth))) {
                        execStatement(thenBody, env, structs, functions, out, budget, depth)
                        return
                    }
                    remaining = rest.trimStart()
                    if (remaining.startsWith("else")) {
                        remaining = remaining.removePrefix("else").trimStart()
                    } else {
                        return
                    }
                }
                else -> {
                    execStatement(remaining, env, structs, functions, out, budget, depth)
                    return
                }
            }
        }
    }

    private fun execWhileLoop(
        stmt: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ) {
        val (cond, afterCond) = extractParenBlock(stmt.removePrefix("while").trimStart())
        val (body, _) = extractBraceOrSingleStmt(afterCond.trimStart())
        while (isTruthy(evalExpr(cond, env, structs, functions, out, budget, depth))) {
            if (--budget[0] <= 0) error("C++20 while-loop step budget exceeded.")
            try {
                execStatement(body, env, structs, functions, out, budget, depth)
            } catch (_: ContinueSignal) {
                continue
            } catch (_: BreakSignal) {
                break
            }
        }
    }

    private fun execForLoop(
        stmt: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ) {
        val (header, afterHeader) = extractParenBlock(stmt.removePrefix("for").trimStart())
        val (body, _) = extractBraceOrSingleStmt(afterHeader.trimStart())
        val semiParts = splitByTopLevelChar(header, ';')
        if (semiParts.size == 1) {
            val colonIdx = findTopLevelChar(header, ':')
            if (colonIdx <= 0) error("SyntaxError in range-based for($header)")
            val lhs = header.substring(0, colonIdx).trim()
            val varName = lhs.split(Regex("\\s+")).last().trimStart('&', '*')
            val rangeExpr = header.substring(colonIdx + 1).trim()
            val items = (evalExpr(rangeExpr, env, structs, functions, out, budget, depth) as? List<*>)
                ?: error("Range-for expects std::vector or brace list")
            for (item in items) {
                if (--budget[0] <= 0) error("C++20 range-for step budget exceeded.")
                env[varName] = item
                try {
                    execStatement(body, env, structs, functions, out, budget, depth)
                } catch (_: ContinueSignal) {
                    continue
                } catch (_: BreakSignal) {
                    break
                }
            }
            return
        }
        val loopEnv = env.toMutableMap()
        val initPart = semiParts.getOrNull(0)?.trim().orEmpty()
        val condPart = semiParts.getOrNull(1)?.trim().orEmpty()
        val stepPart = semiParts.getOrNull(2)?.trim().orEmpty()
        if (initPart.isNotEmpty()) execSimpleStatement(initPart, loopEnv, structs, functions, out, budget, depth)
        while (condPart.isEmpty() || isTruthy(evalExpr(condPart, loopEnv, structs, functions, out, budget, depth))) {
            if (--budget[0] <= 0) error("C++20 for-loop step budget exceeded.")
            try {
                execStatement(body, loopEnv, structs, functions, out, budget, depth)
            } catch (_: ContinueSignal) {
                // proceed to step
            } catch (_: BreakSignal) {
                break
            }
            if (stepPart.isNotEmpty()) execSimpleStatement(stepPart, loopEnv, structs, functions, out, budget, depth)
        }
        // Propagate mutations to outer variables declared before loop
        env.keys.forEach { k -> if (loopEnv.containsKey(k)) env[k] = loopEnv[k] }
    }

    private fun execSimpleStatement(
        stmt: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ) {
        val vecMatch = VECTOR_DECL_REGEX.matchEntire(stmt)
        if (vecMatch != null) {
            val varName = vecMatch.groupValues[1]
            val rhs = vecMatch.groupValues[2].trim()
            env[varName] = if (rhs.isEmpty()) mutableListOf<Any?>() else {
                val evaluated = evalExpr(rhs, env, structs, functions, out, budget, depth)
                (evaluated as? List<*>)?.toMutableList() ?: mutableListOf(evaluated)
            }
            return
        }

        // Struct variable declaration e.g. Point p = {3, 4}; or Point p;
        val firstTok = stmt.substringBefore(' ').trim()
        if (structs.containsKey(firstTok)) {
            val structDef = structs[firstTok]!!
            val rest = stmt.removePrefix(firstTok).trim()
            val eqIdx = findTopLevelChar(rest, '=')
            val varName = if (eqIdx > 0) rest.substring(0, eqIdx).trim() else rest.trim()
            val inst = CppStructInstance(firstTok)
            structDef.fields.forEach { (fn, defExpr) ->
                inst.fields[fn] = if (defExpr.isNotEmpty()) evalExpr(defExpr, env, structs, functions, out, budget, depth) else 0L
            }
            if (eqIdx > 0) {
                val rhs = rest.substring(eqIdx + 1).trim()
                if (rhs.startsWith("{") && rhs.endsWith("}")) {
                    val vals = splitTopLevelArgs(rhs.substring(1, rhs.length - 1)).map {
                        evalExpr(it, env, structs, functions, out, budget, depth)
                    }
                    structDef.fields.forEachIndexed { idx, (fn, _) ->
                        if (idx < vals.size) inst.fields[fn] = vals[idx]
                    }
                }
            }
            env[varName] = inst
            return
        }

        val typeMatch = TYPE_PREFIX_REGEX.matchEntire(stmt)
        if (typeMatch != null) {
            val declBody = typeMatch.groupValues[1].trim()
            val eqIdx = findTopLevelChar(declBody, '=')
            if (eqIdx > 0) {
                val varName = declBody.substring(0, eqIdx).trim()
                val rhs = declBody.substring(eqIdx + 1).trim()
                env[varName] = evalExpr(rhs, env, structs, functions, out, budget, depth)
            } else {
                env[declBody] = 0L
            }
            return
        }

        if (stmt.endsWith("++") || stmt.startsWith("++")) {
            val vName = stmt.removePrefix("++").removeSuffix("++").trim()
            val cur = (env[vName] as? Number)?.toLong() ?: error("Undefined variable '$vName'")
            env[vName] = cur + 1L
            return
        }
        if (stmt.endsWith("--") || stmt.startsWith("--")) {
            val vName = stmt.removePrefix("--").removeSuffix("--").trim()
            val cur = (env[vName] as? Number)?.toLong() ?: error("Undefined variable '$vName'")
            env[vName] = cur - 1L
            return
        }

        for (op in listOf("+=", "-=", "*=", "/=", "%=")) {
            val idx = findTopLevelOperator(stmt, op)
            if (idx > 0) {
                val lhs = stmt.substring(0, idx).trim()
                val rhsVal = evalExpr(stmt.substring(idx + op.length), env, structs, functions, out, budget, depth)
                val cur = env[lhs] ?: error("Undefined variable '$lhs'")
                env[lhs] = applyBinaryMath(cur, rhsVal, op.first().toString())
                return
            }
        }

        val eqIdx = findTopLevelChar(stmt, '=')
        if (eqIdx > 0 && stmt.getOrNull(eqIdx + 1) != '=' && stmt.getOrNull(eqIdx - 1) !in listOf('!', '<', '>')) {
            val lhs = stmt.substring(0, eqIdx).trim()
            val rhs = evalExpr(stmt.substring(eqIdx + 1), env, structs, functions, out, budget, depth)
            if (lhs.contains('.')) {
                val obj = env[lhs.substringBefore('.')] as? CppStructInstance
                    ?: error("Invalid struct target '$lhs'")
                obj.fields[lhs.substringAfter('.')] = rhs
            } else if (lhs.endsWith("]") && lhs.contains('[')) {
                val targetName = lhs.substringBefore('[').trim()
                val idx = (evalExpr(lhs.substringAfter('[').substringBeforeLast(']'), env, structs, functions, out, budget, depth) as Number).toInt()
                @Suppress("UNCHECKED_CAST")
                val list = env[targetName] as? MutableList<Any?> ?: error("Target '$targetName' is not a mutable vector")
                list[idx] = rhs
            } else {
                env[lhs] = rhs
            }
            return
        }

        evalExpr(stmt, env, structs, functions, out, budget, depth)
    }

    private fun evalExpr(
        rawExpr: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ): Any? {
        val expr = rawExpr.trim()
        if (expr == "true") return true
        if (expr == "false") return false
        if (expr == "nullptr" || expr == "NULL") return null

        if (expr.startsWith("(") && expr.endsWith(")") && isBalanced(expr, '(', ')')) {
            return evalExpr(expr.substring(1, expr.length - 1), env, structs, functions, out, budget, depth)
        }
        if (expr.startsWith("{") && expr.endsWith("}") && isBalanced(expr, '{', '}')) {
            val inner = expr.substring(1, expr.length - 1).trim()
            if (inner.isEmpty()) return mutableListOf<Any?>()
            return splitTopLevelArgs(inner).map { evalExpr(it, env, structs, functions, out, budget, depth) }.toMutableList()
        }
        if (expr.startsWith("\"") && expr.endsWith("\"") && expr.length >= 2) {
            return expr.substring(1, expr.length - 1).replace("\\n", "\n").replace("\\t", "\t")
        }
        if (expr.startsWith("'") && expr.endsWith("'") && expr.length >= 3) {
            return expr.substring(1, expr.length - 1).replace("\\n", "\n").replace("\\t", "\t")
        }

        // Ternary cond ? a : b
        val qIdx = findTopLevelChar(expr, '?')
        if (qIdx > 0) {
            val afterQ = expr.substring(qIdx + 1)
            val cIdx = findTopLevelChar(afterQ, ':')
            if (cIdx > 0) {
                val cond = isTruthy(evalExpr(expr.substring(0, qIdx), env, structs, functions, out, budget, depth))
                return evalExpr(if (cond) afterQ.substring(0, cIdx) else afterQ.substring(cIdx + 1), env, structs, functions, out, budget, depth)
            }
        }

        val orIdx = findTopLevelOperator(expr, "||")
        if (orIdx > 0) {
            val l = evalExpr(expr.substring(0, orIdx), env, structs, functions, out, budget, depth)
            return isTruthy(l) || isTruthy(evalExpr(expr.substring(orIdx + 2), env, structs, functions, out, budget, depth))
        }
        val andIdx = findTopLevelOperator(expr, "&&")
        if (andIdx > 0) {
            val l = evalExpr(expr.substring(0, andIdx), env, structs, functions, out, budget, depth)
            return isTruthy(l) && isTruthy(evalExpr(expr.substring(andIdx + 2), env, structs, functions, out, budget, depth))
        }
        if (expr.startsWith("!") && !expr.startsWith("!=")) {
            return !isTruthy(evalExpr(expr.substring(1), env, structs, functions, out, budget, depth))
        }

        for (op in listOf("==", "!=", ">=", "<=", ">", "<")) {
            val idx = findTopLevelComparison(expr, op)
            if (idx > 0) {
                val l = evalExpr(expr.substring(0, idx), env, structs, functions, out, budget, depth)
                val r = evalExpr(expr.substring(idx + op.length), env, structs, functions, out, budget, depth)
                return compareCpp(l, r, op)
            }
        }

        val addOp = findTopLevelOperatorRight(expr, setOf('+', '-'))
        if (addOp != null && addOp.first > 0) {
            val l = evalExpr(expr.substring(0, addOp.first), env, structs, functions, out, budget, depth)
            val r = evalExpr(expr.substring(addOp.first + 1), env, structs, functions, out, budget, depth)
            return applyBinaryMath(l, r, addOp.second.toString())
        }

        val mulOp = findTopLevelOperatorRight(expr, setOf('*', '/', '%'))
        if (mulOp != null && mulOp.first > 0) {
            val l = evalExpr(expr.substring(0, mulOp.first), env, structs, functions, out, budget, depth)
            val r = evalExpr(expr.substring(mulOp.first + 1), env, structs, functions, out, budget, depth)
            return applyBinaryMath(l, r, mulOp.second.toString())
        }

        if (expr.startsWith("-") && expr.length > 1) {
            val v = evalExpr(expr.substring(1), env, structs, functions, out, budget, depth) as Number
            return if (v is Double) -v else -v.toLong()
        }

        // Indexing vec[i] / str[i]
        if (expr.endsWith("]") && expr.contains('[')) {
            val openIdx = expr.lastIndexOf('[')
            val target = evalExpr(expr.substring(0, openIdx), env, structs, functions, out, budget, depth)
            val idx = (evalExpr(expr.substring(openIdx + 1, expr.length - 1), env, structs, functions, out, budget, depth) as Number).toInt()
            return when (target) {
                is List<*> -> target[idx]
                is String -> target[idx].toString()
                else -> error("Target is not indexable")
            }
        }

        // Function / std:: / method call
        if (expr.endsWith(")") && expr.contains('(')) {
            val openIdx = expr.indexOf('(')
            val targetCall = expr.substring(0, openIdx).trim()
            val rawArgs = expr.substring(openIdx + 1, expr.length - 1)
            return invokeCppCall(targetCall, rawArgs, env, structs, functions, out, budget, depth)
        }

        // Struct member field read e.g. p.x
        if (expr.contains('.')) {
            val obj = env[expr.substringBefore('.')] as? CppStructInstance
            if (obj != null) return obj.fields[expr.substringAfter('.')]
        }

        if (expr.startsWith("0x", true)) expr.substring(2).toLongOrNull(16)?.let { return it }
        expr.removeSuffix("LL").removeSuffix("ll").removeSuffix("L").removeSuffix("l").toLongOrNull()?.let { return it }
        expr.removeSuffix("f").removeSuffix("F").toDoubleOrNull()?.let { return it }
        if (env.containsKey(expr)) return env[expr]
        error("Undeclared identifier '$expr'")
    }

    @Suppress("UNCHECKED_CAST")
    private fun invokeCppCall(
        targetCall: String,
        rawArgs: String,
        env: MutableMap<String, Any?>,
        structs: Map<String, CppStructDef>,
        functions: Map<String, CppFunc>,
        out: StringBuilder,
        budget: IntArray,
        depth: Int,
    ): Any? {
        if (targetCall == "std::sort" || targetCall == "sort") {
            val argTokens = splitTopLevelArgs(rawArgs)
            val targetVar = argTokens.firstOrNull()?.substringBefore('.')?.trim().orEmpty()
            val vec = env[targetVar] as? MutableList<Any?> ?: error("std::sort expects vector")
            vec.sortWith { a, b -> compareDynamic(a, b) }
            return null
        }
        if (targetCall == "std::reverse" || targetCall == "reverse") {
            val argTokens = splitTopLevelArgs(rawArgs)
            val targetVar = argTokens.firstOrNull()?.substringBefore('.')?.trim().orEmpty()
            val vec = env[targetVar] as? MutableList<Any?> ?: error("std::reverse expects vector")
            vec.reverse()
            return null
        }
        if (targetCall == "std::accumulate" || targetCall == "accumulate") {
            val argTokens = splitTopLevelArgs(rawArgs)
            val targetVar = argTokens.firstOrNull()?.substringBefore('.')?.trim().orEmpty()
            val vec = env[targetVar] as? List<*> ?: error("std::accumulate expects vector")
            val init = evalExpr(argTokens.getOrNull(2) ?: "0", env, structs, functions, out, budget, depth)
            var acc = (init as? Number)?.toDouble() ?: 0.0
            var anyDouble = init is Double
            for (item in vec) {
                val n = item as? Number ?: 0L
                if (n is Double) anyDouble = true
                acc += n.toDouble()
            }
            return if (anyDouble) acc else acc.toLong()
        }

        val args = if (rawArgs.isBlank()) emptyList() else splitTopLevelArgs(rawArgs).map {
            evalExpr(it, env, structs, functions, out, budget, depth)
        }

        if (targetCall.contains('.')) {
            val objName = targetCall.substringBefore('.')
            val method = targetCall.substringAfter('.')
            val obj = env[objName] ?: error("Undefined variable '$objName'")
            return when (obj) {
                is MutableList<*> -> when (method) {
                    "push_back" -> { (obj as MutableList<Any?>).add(args.firstOrNull()); null }
                    "pop_back" -> { val m = obj as MutableList<Any?>; if (m.isNotEmpty()) m.removeAt(m.lastIndex); null }
                    "size" -> obj.size.toLong()
                    "empty" -> obj.isEmpty()
                    "front" -> obj.firstOrNull()
                    "back" -> obj.lastOrNull()
                    "clear" -> { (obj as MutableList<Any?>).clear(); null }
                    else -> error("vector has no member '$method'")
                }
                is String -> when (method) {
                    "size", "length" -> obj.length.toLong()
                    "empty" -> obj.isEmpty()
                    else -> error("string has no member '$method'")
                }
                else -> error("Unsupported method '$targetCall'")
            }
        }

        val cleanName = targetCall.removePrefix("std::")
        when (cleanName) {
            "format" -> {
                var tmpl = args.firstOrNull()?.toString().orEmpty()
                for (a in args.drop(1)) {
                    tmpl = tmpl.replaceFirst("{}", formatVal(a))
                }
                return tmpl
            }
            "to_string" -> return formatVal(args.firstOrNull())
            "stoi" -> return args.firstOrNull()?.toString()?.trim()?.toLongOrNull() ?: 0L
            "min" -> {
                val a = args.getOrNull(0) as Number; val b = args.getOrNull(1) as Number
                return if (a.toDouble() <= b.toDouble()) a else b
            }
            "max" -> {
                val a = args.getOrNull(0) as Number; val b = args.getOrNull(1) as Number
                return if (a.toDouble() >= b.toDouble()) a else b
            }
            "clamp" -> {
                val v = (args.getOrNull(0) as Number).toDouble()
                val lo = (args.getOrNull(1) as Number).toDouble()
                val hi = (args.getOrNull(2) as Number).toDouble()
                val c = v.coerceIn(lo, hi)
                return if (args.all { it is Long }) c.toLong() else c
            }
            "abs" -> { val n = args.first() as Number; return if (n is Double) abs(n) else abs(n.toLong()) }
            "sqrt" -> return sqrt((args.first() as Number).toDouble())
            "pow" -> return (args[0] as Number).toDouble().pow((args[1] as Number).toDouble())
            "sin" -> return sin((args.first() as Number).toDouble())
            "cos" -> return cos((args.first() as Number).toDouble())
            "floor" -> return floor((args.first() as Number).toDouble())
            "ceil" -> return ceil((args.first() as Number).toDouble())
        }

        val fn = functions[targetCall] ?: error("Undefined function '$targetCall'")
        if (depth >= MAX_RECURSION_DEPTH) error("Recursion depth limit exceeded")
        val fnEnv = mutableMapOf<String, Any?>()
        fn.params.forEachIndexed { idx, p -> fnEnv[p] = args.getOrNull(idx) }
        return try {
            execBlock(fn.body, fnEnv, structs, functions, out, budget, depth + 1)
            null
        } catch (ret: ReturnSignal) {
            ret.value
        }
    }

    private fun applyBinaryMath(l: Any?, r: Any?, op: String): Any = when (op) {
        "+" -> if (l is String || r is String) formatVal(l) + formatVal(r)
        else if (l is Double || r is Double) (l as Number).toDouble() + (r as Number).toDouble()
        else (l as Number).toLong() + (r as Number).toLong()
        "-" -> if (l is Double || r is Double) (l as Number).toDouble() - (r as Number).toDouble()
        else (l as Number).toLong() - (r as Number).toLong()
        "*" -> if (l is Double || r is Double) (l as Number).toDouble() * (r as Number).toDouble()
        else (l as Number).toLong() * (r as Number).toLong()
        "/" -> {
            val denom = r as Number
            val y = denom.toDouble()
            if (y == 0.0) error("Division by zero")
            if (l is Double || denom is Double) (l as Number).toDouble() / y else (l as Number).toLong() / denom.toLong()
        }
        "%" -> (l as Number).toLong() % (r as Number).toLong()
        else -> error("Unsupported operator '$op'")
    }

    private fun compareCpp(l: Any?, r: Any?, op: String): Boolean = when (op) {
        "==" -> l == r || (l is Number && r is Number && l.toDouble() == r.toDouble())
        "!=" -> !compareCpp(l, r, "==")
        ">" -> compareDynamic(l, r) > 0
        "<" -> compareDynamic(l, r) < 0
        ">=" -> compareDynamic(l, r) >= 0
        "<=" -> compareDynamic(l, r) <= 0
        else -> false
    }

    private fun compareDynamic(a: Any?, b: Any?): Int = when {
        a is Number && b is Number -> a.toDouble().compareTo(b.toDouble())
        else -> formatVal(a).compareTo(formatVal(b))
    }

    private fun isTruthy(v: Any?): Boolean = when (v) {
        null -> false
        is Boolean -> v
        is Number -> v.toDouble() != 0.0
        is String -> v.isNotEmpty()
        is Collection<*> -> v.isNotEmpty()
        else -> true
    }

    private fun formatVal(v: Any?): String = when (v) {
        null -> "nullptr"
        is Boolean -> if (v) "true" else "false"
        is List<*> -> "{" + v.joinToString(", ") { formatVal(it) } + "}"
        else -> v.toString()
    }

    private fun extractParenBlock(s: String): Pair<String, String> {
        val open = s.indexOf('(')
        if (open < 0) error("Expected '(' in control header")
        var depth = 0
        var quote: Char? = null
        for (i in open until s.length) {
            val ch = s[i]
            if (quote != null) {
                if (ch == quote && s[i - 1] != '\\') quote = null
                continue
            }
            if (ch == '"' || ch == '\'') quote = ch
            else if (ch == '(') depth++
            else if (ch == ')') {
                depth--
                if (depth == 0) return s.substring(open + 1, i) to s.substring(i + 1)
            }
        }
        error("Unclosed '('")
    }

    private fun extractBraceOrSingleStmt(s: String): Pair<String, String> {
        val t = s.trimStart()
        if (t.startsWith("{")) {
            var depth = 0
            var quote: Char? = null
            for (i in t.indices) {
                val ch = t[i]
                if (quote != null) {
                    if (ch == quote && t[i - 1] != '\\') quote = null
                    continue
                }
                if (ch == '"' || ch == '\'') quote = ch
                else if (ch == '{') depth++
                else if (ch == '}') {
                    depth--
                    if (depth == 0) return t.substring(0, i + 1) to t.substring(i + 1)
                }
            }
        }
        val semi = findTopLevelChar(t, ';')
        return if (semi >= 0) t.substring(0, semi + 1) to t.substring(semi + 1) else t to ""
    }

    private fun isBalanced(s: String, open: Char, close: Char): Boolean {
        var d = 0
        var q: Char? = null
        for (i in s.indices) {
            val ch = s[i]
            if (q != null) {
                if (ch == q && (i == 0 || s[i - 1] != '\\')) q = null
                continue
            }
            if (ch == '"' || ch == '\'') q = ch
            else if (ch == open) d++
            else if (ch == close) {
                d--
                if (d == 0 && i < s.lastIndex) return false
            }
        }
        return d == 0
    }

    private fun findTopLevelChar(s: String, target: Char): Int {
        var p = 0; var b = 0; var br = 0; var q: Char? = null
        for (i in s.indices) {
            val ch = s[i]
            if (q != null) { if (ch == q && (i == 0 || s[i - 1] != '\\')) q = null; continue }
            when (ch) {
                '"', '\'' -> q = ch
                '(' -> p++; ')' -> p--; '[' -> b++; ']' -> b--; '{' -> br++; '}' -> br--
                target -> if (p == 0 && b == 0 && br == 0) return i
            }
        }
        return -1
    }

    private fun splitByTopLevelChar(s: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        var start = 0; var p = 0; var b = 0; var br = 0; var q: Char? = null
        for (i in s.indices) {
            val ch = s[i]
            if (q != null) { if (ch == q && (i == 0 || s[i - 1] != '\\')) q = null; continue }
            when (ch) {
                '"', '\'' -> q = ch
                '(' -> p++; ')' -> p--; '[' -> b++; ']' -> b--; '{' -> br++; '}' -> br--
                sep -> if (p == 0 && b == 0 && br == 0) { out += s.substring(start, i); start = i + 1 }
            }
        }
        out += s.substring(start)
        return out
    }

    private fun splitTopLevelArgs(input: String): List<String> =
        splitByTopLevelChar(input, ',').map { it.trim() }.filter { it.isNotEmpty() }

    private fun splitTopLevelStreamOps(input: String): List<String> {
        val out = mutableListOf<String>()
        var start = 0; var p = 0; var b = 0; var br = 0; var q: Char? = null
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (q != null) { if (ch == q && (i == 0 || input[i - 1] != '\\')) q = null; i++; continue }
            when (ch) {
                '"', '\'' -> q = ch
                '(' -> p++; ')' -> p--; '[' -> b++; ']' -> b--; '{' -> br++; '}' -> br--
                '<' -> if (p == 0 && b == 0 && br == 0 && i + 1 < input.length && input[i + 1] == '<') {
                    out += input.substring(start, i).trim()
                    i += 2
                    start = i
                    continue
                }
            }
            i++
        }
        out += input.substring(start).trim()
        return out
    }

    private fun findTopLevelOperator(expr: String, op: String): Int {
        var p = 0; var b = 0; var br = 0; var q: Char? = null
        var i = 0
        while (i <= expr.length - op.length) {
            val ch = expr[i]
            if (q != null) { if (ch == q && (i == 0 || expr[i - 1] != '\\')) q = null; i++; continue }
            when (ch) {
                '"', '\'' -> q = ch
                '(' -> p++; ')' -> p--; '[' -> b++; ']' -> b--; '{' -> br++; '}' -> br--
                else -> if (p == 0 && b == 0 && br == 0 && expr.startsWith(op, i)) return i
            }
            i++
        }
        return -1
    }

    private fun findTopLevelComparison(expr: String, op: String): Int = findTopLevelOperator(expr, op)

    private fun findTopLevelOperatorRight(expr: String, ops: Set<Char>): Pair<Int, Char>? {
        var p = 0; var b = 0; var br = 0; var q: Char? = null
        for (i in expr.length - 1 downTo 1) {
            val ch = expr[i]
            if (q != null) { if (ch == q && expr[i - 1] != '\\') q = null; continue }
            when (ch) {
                '"', '\'' -> q = ch
                ')' -> p++; '(' -> p--; ']' -> b++; '[' -> b--; '}' -> br++; '{' -> br--
                in ops -> if (p == 0 && b == 0 && br == 0) return i to ch
            }
        }
        return null
    }
}
