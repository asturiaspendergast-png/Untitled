package com.example.qaz.viewmodel

import android.content.Context
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazHybridStorageEngine
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.QazPackageCatalog
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.engines.QazSecDevWorkbench
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.QazShellProfile
import com.example.qaz.model.X11AppKind
import com.example.qaz.terminal.QazCommandRegistry
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale

data class RedirectionSpec(
    val commandBody: String,
    val targetRelPath: String?,
    val append: Boolean,
)

/**
 * UNIX pipeline (`|`) + output redirection (`>` / `>>`) engine and bridge/storage/pkg-update
 * command handlers for QAZ Gemstone Terminal.
 */
object QazTerminalPipelineEngine {

    fun splitPipelineStages(rawCmd: String): List<String> {
        val trimmed = rawCmd.trim()
        if (trimmed.isEmpty()) return emptyList()
        val stages = mutableListOf<String>()
        val sb = StringBuilder()
        var inSingle = false
        var inDouble = false
        var i = 0
        while (i < trimmed.length) {
            val c = trimmed[i]
            when {
                c == '\'' && !inDouble -> {
                    inSingle = !inSingle
                    sb.append(c)
                }
                c == '"' && !inSingle -> {
                    inDouble = !inDouble
                    sb.append(c)
                }
                !inSingle && !inDouble && c == '|' -> {
                    if (i + 1 < trimmed.length && trimmed[i + 1] == '|') {
                        sb.append("||")
                        i++
                    } else {
                        val s = sb.toString().trim()
                        if (s.isNotEmpty()) stages += s
                        sb.clear()
                    }
                }
                else -> sb.append(c)
            }
            i++
        }
        val tail = sb.toString().trim()
        if (tail.isNotEmpty()) stages += tail
        return stages
    }

    fun extractRedirection(stage: String): RedirectionSpec {
        var inSingle = false
        var inDouble = false
        var splitAt = -1
        var isAppend = false
        var i = 0
        while (i < stage.length) {
            val c = stage[i]
            when {
                c == '\'' && !inDouble -> inSingle = !inSingle
                c == '"' && !inSingle -> inDouble = !inDouble
                !inSingle && !inDouble && c == '>' -> {
                    splitAt = i
                    isAppend = i + 1 < stage.length && stage[i + 1] == '>'
                    break
                }
            }
            i++
        }
        if (splitAt < 0) return RedirectionSpec(stage, null, false)
        val cmdBody = stage.substring(0, splitAt).trim()
        val target = stage.substring(splitAt + if (isAppend) 2 else 1).trim().trim('"', '\'')
        return if (target.isBlank()) {
            RedirectionSpec(stage, null, false)
        } else {
            RedirectionSpec(cmdBody, target, isAppend)
        }
    }

    fun joinRel(cwd: String, target: String?): String {
        val clean = target?.trim().orEmpty()
        if (clean.isEmpty() || clean == ".") return cwd
        if (clean == "~" || clean == "/") return ""
        val combined = if (clean.startsWith("/")) {
            clean.trimStart('/')
        } else if (cwd.isEmpty()) {
            clean
        } else {
            "$cwd/$clean"
        }
        val stack = ArrayDeque<String>()
        for (seg in combined.split('/')) {
            when {
                seg.isEmpty() || seg == "." -> Unit
                seg == ".." -> if (stack.isNotEmpty()) stack.removeLast() else return "../$combined"
                else -> stack.addLast(seg)
            }
        }
        return stack.joinToString("/")
    }

    fun writeRedirectedOutput(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        targetPath: String,
        content: String,
        append: Boolean,
    ): Result<String> {
        val cleanContent = content.trim('\n') + "\n"
        if (targetPath.startsWith("/sparse")) {
            val b = QazHybridStorageEngine.backend(context)
            val existing = if (append) b.readText(targetPath).getOrDefault("") else ""
            return b.writeText(targetPath, existing + cleanContent).map { it.path }
        }
        val rel = joinRel(cwd, targetPath)
        return IsolationPolicyGuard.resolveSafePath(context, tier, rel).mapCatching { file ->
            if (tier.isReadMostly) throw SecurityException("Write denied: ${tier.shortTitle} is read-only sandbox root.")
            file.parentFile?.mkdirs()
            if (append && file.exists()) {
                file.appendText(cleanContent, Charsets.UTF_8)
            } else {
                file.writeText(cleanContent, Charsets.UTF_8)
            }
            rel
        }
    }

    fun canAcceptPipeStdin(head: String): Boolean = when (head.lowercase(Locale.US)) {
        "grep", "wc", "head", "tail", "sort", "uniq", "cut", "tr", "tee",
        "base64", "qaz-b64", "qaz-jq", "jq", "qaz-csv", "qaz-inspect", "inspect", "qaz-hash", "hash",
        "sha256sum", "qaz-jwt", "qaz-lint", "qaz-redact", "cat" -> true
        else -> QazLinuxPosixCommandSuite.canAcceptPipeStdin(head.lowercase(Locale.US))
    }

    private fun tokenizeStageArgs(raw: String): List<String> {
        val tokens = mutableListOf<String>()
        val cur = StringBuilder()
        var inSingle = false
        var inDouble = false
        var hasToken = false
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            when {
                c == '\'' && !inDouble -> {
                    inSingle = !inSingle
                    hasToken = true
                }
                c == '"' && !inSingle -> {
                    inDouble = !inDouble
                    hasToken = true
                }
                c == '\\' && !inSingle && i + 1 < raw.length -> {
                    cur.append(raw[++i])
                    hasToken = true
                }
                c.isWhitespace() && !inSingle && !inDouble -> {
                    if (hasToken) {
                        tokens += cur.toString()
                        cur.clear()
                        hasToken = false
                    }
                }
                else -> {
                    cur.append(c)
                    hasToken = true
                }
            }
            i++
        }
        if (hasToken) tokens += cur.toString()
        return tokens
    }

    fun evaluateFilterStage(
        context: Context,
        tier: IsolationTier,
        cwd: String,
        stageCmd: String,
        stdinText: String,
        upstreamCommand: String = "",
    ): BuiltinOutcome {
        val parts = tokenizeStageArgs(stageCmd.trim())
        val head = parts.firstOrNull()?.lowercase(Locale.US) ?: return BuiltinOutcome(false)
        val args = parts.drop(1)
        val rawLines = stdinText.trimEnd('\n').split('\n').let {
            if (it.size == 1 && it[0].isEmpty()) emptyList() else it
        }

        return when (head) {
            "cat" -> {
                val numbered = args.any { it == "-n" }
                val out = if (numbered) {
                    rawLines.mapIndexed { i, line -> "${(i + 1).toString().padStart(5)}  $line" }.joinToString("\n")
                } else {
                    rawLines.joinToString("\n")
                }
                BuiltinOutcome(handled = true, output = "\n$out\n")
            }
            "grep" -> {
                val invert = args.any { it.startsWith("-") && it.contains('v') }
                val countOnly = args.any { it.startsWith("-") && it.contains('c') }
                val pattern = args.filterNot { it.startsWith("-") }.joinToString(" ").trim().trim('"', '\'')
                if (pattern.isEmpty()) {
                    return BuiltinOutcome(handled = true, output = "\ngrep: missing search pattern\n")
                }
                val matched = rawLines.filter { line ->
                    val hit = line.contains(pattern, ignoreCase = true)
                    if (invert) !hit else hit
                }
                val out = if (countOnly) "${matched.size}" else matched.joinToString("\n")
                BuiltinOutcome(handled = true, output = if (out.isEmpty()) "\n" else "\n$out\n")
            }
            "wc" -> {
                val lineFlag = args.contains("-l")
                val wordFlag = args.contains("-w")
                val byteFlag = args.contains("-c") || args.contains("-m")
                val lineCount = rawLines.size
                val words = stdinText.split(Regex("\\s+")).count { it.isNotBlank() }
                val bytes = stdinText.toByteArray(Charsets.UTF_8).size
                val text = when {
                    lineFlag && !wordFlag && !byteFlag -> "$lineCount"
                    wordFlag && !lineFlag && !byteFlag -> "$words"
                    byteFlag && !lineFlag && !wordFlag -> "$bytes"
                    else -> "  lines=$lineCount  words=$words  bytes=$bytes"
                }
                BuiltinOutcome(handled = true, output = "\n$text\n")
            }
            "head", "tail" -> {
                val nIdx = args.indexOf("-n")
                val limit = if (nIdx >= 0 && nIdx + 1 < args.size) args[nIdx + 1].toIntOrNull()?.coerceIn(1, 200) ?: 15 else 15
                val slice = if (head == "tail") rawLines.takeLast(limit) else rawLines.take(limit)
                BuiltinOutcome(handled = true, output = "\n${slice.joinToString("\n")}\n")
            }
            "sort" -> {
                val flags = args.filter { it.startsWith("-") }.joinToString("")
                val reverse = flags.contains('r')
                val unique = flags.contains('u')
                val numeric = flags.contains('n')
                val cmp = if (numeric) {
                    compareBy<String> {
                        it.trim().takeWhile { ch -> ch == '-' || ch == '.' || ch.isDigit() }.toDoubleOrNull() ?: Double.MAX_VALUE
                    }.thenBy { it }
                } else {
                    compareBy<String> { it }
                }
                var out = rawLines.sortedWith(cmp)
                if (unique) out = out.distinct()
                if (reverse) out = out.reversed()
                BuiltinOutcome(handled = true, output = "\n${out.joinToString("\n")}\n")
            }
            "uniq" -> {
                val showCount = args.any { it.startsWith("-") && it.contains('c') }
                val ignoreCase = args.any { it.startsWith("-") && it.contains('i') }
                val out = mutableListOf<String>()
                var cur: String? = null
                var cnt = 0
                fun flush() {
                    val v = cur ?: return
                    out += if (showCount) "${cnt.toString().padStart(5)} $v" else v
                }
                for (line in rawLines) {
                    val same = cur != null && (if (ignoreCase) cur.equals(line, true) else cur == line)
                    if (same) cnt++ else {
                        flush()
                        cur = line
                        cnt = 1
                    }
                }
                flush()
                BuiltinOutcome(handled = true, output = "\n${out.joinToString("\n")}\n")
            }
            "cut" -> evaluateCut(args, rawLines)
            "tr" -> evaluateTr(args, stdinText)
            "tee" -> {
                val append = args.any { it == "-a" || it == "--append" }
                val target = args.firstOrNull { !it.startsWith("-") }
                    ?: return BuiltinOutcome(handled = true, output = "\nUsage: tee [-a] <file|/sparse/file>\n")
                val writeRes = writeRedirectedOutput(context, tier, cwd, target, stdinText, append)
                writeRes.fold(
                    onSuccess = { BuiltinOutcome(handled = true, output = "\n${rawLines.joinToString("\n")}\n") },
                    onFailure = { BuiltinOutcome(handled = true, output = "\ntee: ${it.message}\n") },
                )
            }
            "base64" -> {
                val decode = args.any { it == "-d" || it == "--decode" }
                val cleanText = rawLines.joinToString("\n")
                val res = runCatching {
                    if (decode) {
                        String(Base64.getDecoder().decode(cleanText.replace(Regex("\\s+"), "")), Charsets.UTF_8)
                    } else {
                        Base64.getEncoder().encodeToString(cleanText.toByteArray(Charsets.UTF_8))
                    }
                }
                BuiltinOutcome(
                    handled = true,
                    output = res.fold(onSuccess = { "\n$it\n" }, onFailure = { "\nbase64: ${it.message}\n" }),
                )
            }
            "qaz-b64" -> {
                val mode = args.firstOrNull() ?: "enc"
                BuiltinOutcome(handled = true, output = "\n${QazSecDevWorkbench.base64Transform(mode, rawLines.joinToString("\n"))}\n")
            }
            "qaz-jq", "jq" -> {
                val t = rawLines.joinToString("\n").trim()
                val res = runCatching {
                    when {
                        t.startsWith("{") -> JSONObject(t).toString(2)
                        t.startsWith("[") -> JSONArray(t).toString(2)
                        else -> error("Piped stdin is not a valid JSON object/array")
                    }
                }
                BuiltinOutcome(
                    handled = true,
                    output = res.fold(onSuccess = { "\n$it\n" }, onFailure = { "\n$head: ${it.message}\n" }),
                )
            }
            "qaz-inspect", "inspect" -> {
                val res = com.example.qaz.engines.QazStructuredOutputInspector.inspect(rawLines.joinToString("\n"))
                BuiltinOutcome(
                    handled = true,
                    output = "\n[${res.kind.label}] ${res.summary}\n${res.formattedText}\n",
                )
            }
            "qaz-csv" -> {
                val rows = rawLines.map { it.trim() }.filter { it.isNotEmpty() }.take(40)
                    .map { line -> line.split(',').map { it.trim().trim('"') } }
                if (rows.isEmpty()) return BuiltinOutcome(handled = true, output = "\nqaz-csv: empty stdin\n")
                val cols = rows.maxOf { it.size }
                val widths = IntArray(cols) { c -> rows.maxOf { r -> r.getOrElse(c) { "" }.length }.coerceIn(3, 28) }
                val sep = "+" + widths.joinToString("+") { "-".repeat(it + 2) } + "+"
                val table = buildString {
                    appendLine(sep)
                    rows.forEachIndexed { rIdx, row ->
                        val fmt = (0 until cols).joinToString("|") { c -> " " + row.getOrElse(c) { "" }.take(widths[c]).padEnd(widths[c]) + " " }
                        appendLine("|$fmt|")
                        if (rIdx == 0) appendLine(sep)
                    }
                    appendLine(sep)
                }
                BuiltinOutcome(handled = true, output = "\n$table")
            }
            "qaz-hash", "hash" -> {
                val alg = args.firstOrNull()?.lowercase(Locale.US) ?: "sha256"
                BuiltinOutcome(handled = true, output = "\n${QazSecDevWorkbench.computeHash(alg, rawLines.joinToString("\n"))}\n")
            }
            "sha256sum" -> {
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawLines.joinToString("\n").toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                BuiltinOutcome(handled = true, output = "\n$digest  -\n")
            }
            "qaz-jwt" -> BuiltinOutcome(handled = true, output = "\n${QazSecDevWorkbench.inspectJwt(rawLines.joinToString("").trim())}\n")
            "qaz-lint" -> {
                val warnings = mutableListOf<String>()
                rawLines.forEachIndexed { idx, line ->
                    val low = line.lowercase(Locale.US)
                    if ("password=" in low || "api_key=" in low || "sk_live_" in low || "begin private key" in low) {
                        warnings += "  L${idx + 1} [SECRET] Potential credential literal detected"
                    }
                    if ("rm -rf /" in low) warnings += "  L${idx + 1} [DANGER] Destructive shell pattern"
                }
                val out = if (warnings.isEmpty()) "[PASS] Stdin lint clean (${rawLines.size} line(s))." else warnings.joinToString("\n")
                BuiltinOutcome(handled = true, output = "\n$out\n")
            }
            "qaz-redact" -> {
                val redaction = com.example.qaz.terminal.TerminalSecretsRedactor.redact(stdinText)
                BuiltinOutcome(handled = true, output = "\n${redaction.redactedText.trimEnd()}\n")
            }
            else -> QazLinuxPosixCommandSuite.evaluatePipeFilter(
                context = context,
                head = head,
                args = args,
                stdin = stdinText,
                activeTier = tier,
                normalizedCwd = cwd,
                upstreamCommand = upstreamCommand,
            ) ?: BuiltinOutcome(handled = false)
        }
    }

    fun evaluateCut(args: List<String>, lines: List<String>): BuiltinOutcome {
        var delim = "\t"
        var fieldSpec = ""
        var i = 0
        while (i < args.size) {
            val a = args[i]
            when {
                a.startsWith("-d") && a.length > 2 -> delim = a.substring(2)
                a == "-d" && i + 1 < args.size -> {
                    delim = args[++i]
                }
                a.startsWith("-f") && a.length > 2 -> fieldSpec = a.substring(2)
                a == "-f" && i + 1 < args.size -> {
                    fieldSpec = args[++i]
                }
            }
            i++
        }
        val fields = fieldSpec.split(',').mapNotNull { it.trim().toIntOrNull()?.minus(1) }.filter { it >= 0 }
        if (fields.isEmpty()) {
            return BuiltinOutcome(handled = true, output = "\nUsage: cut -d<delim> -f<1-based[,...]> [file]\n")
        }
        val out = lines.joinToString("\n") { line ->
            val cols = line.split(delim)
            fields.joinToString(delim) { idx -> cols.getOrElse(idx) { "" } }
        }
        return BuiltinOutcome(handled = true, output = "\n$out\n")
    }

    fun evaluateTr(args: List<String>, inputText: String): BuiltinOutcome {
        if (args.size < 2) {
            return BuiltinOutcome(handled = true, output = "\nUsage: tr <from|[:lower:]> <to|[:upper:]>\n")
        }
        val fromArg = args[0]
        val toArg = args[1]
        val clean = inputText.trim('\n')
        val out = when {
            (fromArg == "a-z" || fromArg == "[:lower:]") && (toArg == "A-Z" || toArg == "[:upper:]") -> clean.uppercase(Locale.US)
            (fromArg == "A-Z" || fromArg == "[:upper:]") && (toArg == "a-z" || toArg == "[:lower:]") -> clean.lowercase(Locale.US)
            else -> {
                val sb = StringBuilder(clean.length)
                for (ch in clean) {
                    val idx = fromArg.indexOf(ch)
                    sb.append(if (idx >= 0) toArg.getOrElse(idx) { toArg.lastOrNull() ?: ch } else ch)
                }
                sb.toString()
            }
        }
        return BuiltinOutcome(handled = true, output = "\n$out\n")
    }

    fun evaluateStorageCommand(context: Context, args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "status"
        val b = QazHybridStorageEngine.backend(context)
        return when (sub) {
            "status", "--boot-check", "probe" -> {
                val probe = QazHybridStorageEngine.probeHybridStorage(context)
                BuiltinOutcome(handled = true, output = "\n${probe.summary}\n")
            }
            "flush" -> {
                val res = b.flush()
                BuiltinOutcome(
                    handled = true,
                    output = res.fold(
                        onSuccess = { "\n[SPARSE] WAL checkpoint complete ($it)\n" },
                        onFailure = { "\nstorage flush: ${it.message}\n" },
                    ),
                )
            }
            "resize" -> {
                val gb = args.getOrNull(1)?.toDoubleOrNull()
                    ?: return BuiltinOutcome(handled = true, output = "\nUsage: storage resize <ceiling_gb> (e.g. storage resize 8.0)\n")
                val res = b.setCeilingGb(gb)
                BuiltinOutcome(
                    handled = true,
                    output = res.fold(
                        onSuccess = { "\n[SPARSE] Sparse container ceiling updated to ${String.format(Locale.US, "%.2f", gb)} GB ($it bytes)\n" },
                        onFailure = { "\nstorage resize: ${it.message}\n" },
                    ),
                )
            }
            "ls" -> {
                val path = args.getOrNull(1) ?: "/"
                val res = b.listdir(path)
                BuiltinOutcome(
                    handled = true,
                    output = res.fold(
                        onSuccess = { nodes ->
                            if (nodes.isEmpty()) "\n/sparse${path.trimEnd('/')}: (empty)\n"
                            else "\n=== /sparse${if (path == "/") "" else path} ===\n" +
                                nodes.joinToString("\n") { n ->
                                    val t = if (n.isDir) "dir " else "file"
                                    "  $t  ${n.sizeBytes.toString().padStart(8)} B  ${n.name}${if (n.isDir) "/" else ""}"
                                } + "\n"
                        },
                        onFailure = { "\nstorage ls: ${it.message}\n" },
                    ),
                )
            }
            "cat" -> {
                val path = args.getOrNull(1)
                    ?: return BuiltinOutcome(handled = true, output = "\nUsage: storage cat </sparse/path>\n")
                val res = b.readText(path)
                BuiltinOutcome(
                    handled = true,
                    output = res.fold(onSuccess = { "\n$it\n" }, onFailure = { "\nstorage cat: ${it.message}\n" }),
                )
            }
            "write" -> {
                val path = args.getOrNull(1)
                val body = args.drop(2).joinToString(" ").trim().trim('"', '\'')
                if (path.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: storage write </sparse/path> <content>\n")
                } else {
                    val res = b.writeText(path, body)
                    BuiltinOutcome(
                        handled = true,
                        output = res.fold(
                            onSuccess = { "\n[SPARSE] Wrote ${it.sizeBytes} B to /sparse${it.path}\n" },
                            onFailure = { "\nstorage write: ${it.message}\n" },
                        ),
                    )
                }
            }
            "mkdir" -> {
                val path = args.getOrNull(1)
                    ?: return BuiltinOutcome(handled = true, output = "\nUsage: storage mkdir </sparse/dir>\n")
                BuiltinOutcome(
                    handled = true,
                    output = b.mkdir(path).fold(
                        onSuccess = { "\n[SPARSE] Created directory /sparse${it.path}\n" },
                        onFailure = { "\nstorage mkdir: ${it.message}\n" },
                    ),
                )
            }
            "rm" -> {
                val path = args.getOrNull(1)
                    ?: return BuiltinOutcome(handled = true, output = "\nUsage: storage rm </sparse/path>\n")
                BuiltinOutcome(
                    handled = true,
                    output = b.remove(path).fold(
                        onSuccess = { removed -> if (removed) "\n[SPARSE] Removed $path\n" else "\nstorage rm: '$path' not found\n" },
                        onFailure = { "\nstorage rm: ${it.message}\n" },
                    ),
                )
            }
            "mv", "rename" -> {
                val src = args.getOrNull(1)
                val dst = args.getOrNull(2)
                if (src.isNullOrBlank() || dst.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: storage mv </sparse/src> </sparse/dst>\n")
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = b.rename(src, dst).fold(
                            onSuccess = { "\n[SPARSE] Moved $src -> /sparse${it.path}\n" },
                            onFailure = { "\nstorage mv: ${it.message}\n" },
                        ),
                    )
                }
            }
            "chmod" -> {
                val octalStr = args.getOrNull(1)
                val path = args.getOrNull(2)
                val parsed = octalStr?.toIntOrNull(8)
                if (parsed == null || path.isNullOrBlank()) {
                    BuiltinOutcome(handled = true, output = "\nUsage: storage chmod <octal_mode> </sparse/path> (e.g. storage chmod 750 /sparse/home/run.sh)\n")
                } else {
                    BuiltinOutcome(
                        handled = true,
                        output = b.chmod(path, parsed).fold(
                            onSuccess = { "\n[SPARSE] Mode ${Integer.toOctalString(it.mode)} applied to /sparse${it.path}\n" },
                            onFailure = { "\nstorage chmod: ${it.message}\n" },
                        ),
                    )
                }
            }
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: storage [status|--boot-check|resize <GB>|flush|ls [path]|cat <path>|write <path> <txt>|mkdir <path>|mv <src> <dst>|chmod <octal> <path>|rm <path>]\n",
            )
        }
    }

    fun evaluateBootChainCommand(
        context: Context,
        activeTier: IsolationTier,
        args: List<String>,
    ): BuiltinOutcome {
        val stages = QazHybridStorageEngine.runBootChain(context, activeTier)
        val listOnly = args.contains("--list")
        val out = buildString {
            appendLine(if (listOnly) "\n=== QAZ STAGED BOOT PLAN (5 STAGES) ===" else "\n=== QAZ BOOT-CHAIN VERIFICATION (${stages.size}/5 STAGES) ===")
            stages.forEach { st ->
                appendLine("  [${st.status}] ${st.id.padEnd(20)} ${st.label} (${st.elapsedMs}ms)")
                appendLine("         ${st.detail}")
            }
        }
        return BuiltinOutcome(handled = true, output = out)
    }

    fun evaluateHostOpenCommand(args: List<String>): BuiltinOutcome {
        val target = args.firstOrNull { !it.startsWith("-") }
            ?: return BuiltinOutcome(handled = true, output = "\nUsage: host-open <route|linux-app|x11-app> [--freeform]\n")
        val freeform = args.any { it == "--freeform" }
        val q = target.lowercase(Locale.US)
        val linuxApp = LinuxAppKind.entries.firstOrNull {
            it.command.equals(q, true) || it.name.equals(q, true)
        }
        if (linuxApp != null) {
            return BuiltinOutcome(
                handled = true,
                output = "\n[BRIDGE] Opening ${linuxApp.title} (${if (freeform) "floating window" else "active pane"})...\n",
                action = BuiltinAction.HostOpen(route = DesktopRoute.LINUX_SUITE, linuxApp = linuxApp, freeform = freeform),
            )
        }
        val x11App = X11AppKind.entries.firstOrNull {
            it.command.equals(q, true) || it.name.equals(q, true)
        }
        if (x11App != null) {
            return BuiltinOutcome(
                handled = true,
                output = "\n[BRIDGE] Mapping ${x11App.command} onto X11 DISPLAY=:0...\n",
                action = BuiltinAction.LaunchX11(x11App),
            )
        }
        val route = when (q) {
            "files", "vfs" -> DesktopRoute.FILES
            "vim" -> DesktopRoute.VIM_EDITOR
            "python", "py" -> DesktopRoute.PYTHON_CONTAINER
            "pkg", "qaz-pkg", "packages" -> DesktopRoute.PACKAGE_MANAGER
            "plugins" -> DesktopRoute.PLUGIN_MANAGER
            "system", "volumes" -> DesktopRoute.SYSTEM_VOLUMES
            "settings" -> DesktopRoute.SETTINGS
            "media", "skullgems", "amp" -> DesktopRoute.MEDIA_PLAYER
            "power", "hud" -> DesktopRoute.POWER_MANAGER
            "messenger", "msg" -> DesktopRoute.MESSENGER
            "companion", "llm", "ai" -> DesktopRoute.QAZ_COMPANION
            "academy", "qaz-academy" -> DesktopRoute.QAZ_ACADEMY
            "math", "math-engine", "qaz-math" -> DesktopRoute.QAZ_MATH_ENGINE
            "persona", "qaz-persona" -> DesktopRoute.QAZ_PERSONA_STUDIO
            "vera", "vera-bishop", "qaz-vera" -> DesktopRoute.VERA_BISHOP_CORE
            "rpg", "rootless-sword", "qaz-rpg" -> DesktopRoute.QAZ_ROOTLESS_SWORD
            "store", "qaz-store", "roadmap" -> DesktopRoute.QAZ_STORE
            "keyboard", "qaz-pro-keyboard", "qaz-keyboard", "ime" -> DesktopRoute.QAZ_PRO_KEYBOARD
            "link", "qaz-link", "qazlink", "sync" -> DesktopRoute.QAZ_LINK_HUB
            "x11" -> DesktopRoute.X11_DISPLAY
            "linux" -> DesktopRoute.LINUX_SUITE
            "desktop", "home" -> DesktopRoute.DESKTOP
            else -> DesktopRoute.entries.firstOrNull { it.name.equals(q, true) || it.title.equals(q, true) }
        }
        if (route == null) {
            return BuiltinOutcome(handled = true, output = "\nhost-open: unknown target '$target'. Try `store`, `keyboard`, `rpg`, `academy`, `math`, `persona`, `vera`, `qazdisk`, `files`, `power`, `media`, or `companion`.\n")
        }
        return BuiltinOutcome(
            handled = true,
            output = "\n[BRIDGE] Opening ${route.title}...\n",
            action = BuiltinAction.HostOpen(route = route, linuxApp = null, freeform = freeform),
        )
    }

    fun evaluateProfileCommand(args: List<String>): BuiltinOutcome {
        val sub = args.firstOrNull()?.lowercase(Locale.US) ?: "list"
        if (sub == "list") {
            val out = buildString {
                appendLine("\n=== QAZ SHELL PROFILES ===")
                QazShellProfile.entries.forEach { p ->
                    appendLine("  ${p.id.padEnd(10)} L${p.tier.level}  ${p.title.padEnd(13)} — ${p.subtitle} (init: `${p.initCommand}`)")
                }
                append("Usage: qaz-profile new <id> (e.g. `qaz-profile new dev_l3`)\n")
            }
            return BuiltinOutcome(handled = true, output = out)
        }
        val targetId = if (sub == "new") args.getOrNull(1).orEmpty() else sub
        val matched = QazShellProfile.entries.firstOrNull {
            it.id.equals(targetId, true) || it.name.equals(targetId, true) || it.title.equals(targetId, true)
        } ?: return BuiltinOutcome(
            handled = true,
            output = "\nqaz-profile: unknown profile '$targetId'. Run `qaz-profile list`.\n",
        )
        return BuiltinOutcome(
            handled = true,
            output = "\n[Profile] Spawning new tab '${matched.title}' in ${matched.tier.shortTitle}...\n",
            action = BuiltinAction.CreateProfileTab(matched),
        )
    }

    fun evaluatePkgExtended(parts: List<String>, allApps: List<DesktopAppEntity>): BuiltinOutcome {
        val sub = parts.getOrNull(1)?.lowercase(Locale.US) ?: "list"
        val pkgArg = parts.drop(2).joinToString(" ").trim()
        val packageApps = allApps.filter { it.category != AppCategory.SYSTEM.name && it.category != AppCategory.ANDROID_SHORTCUT.name }
        return when (sub) {
            "list" -> {
                val listing = packageApps.joinToString("\n") { app ->
                    val status = if (app.isInstalled) "[installed]" else "[available]"
                    val catalog = QazPackageCatalog.findEntry(app.appId)
                    val upd = if (catalog != null && QazPackageCatalog.hasUpdate(app)) {
                        " [UPDATE -> v${catalog.latestVersion}]"
                    } else ""
                    "  ${app.name.padEnd(14)} v${app.version.padEnd(7)} $status$upd — ${app.subtitle}"
                }
                BuiltinOutcome(handled = true, output = "\n=== QAZ PACKAGES (${packageApps.size}) ===\n$listing\n")
            }
            "check", "update" -> {
                val updates = QazPackageCatalog.availableUpdates(allApps)
                val out = if (updates.isEmpty()) {
                    "\nqaz-pkg: All ${packageApps.size} desktop packages are up to date.\n"
                } else {
                    buildString {
                        appendLine("\n=== QAZ REPOSITORY CHECK (${updates.size} update(s) available) ===")
                        updates.forEach { (app, spec) ->
                            val stateTag = if (app.isInstalled) "[installed]" else "[available]"
                            appendLine("  [UPDATE] ${app.name.padEnd(13)} v${app.version} -> v${spec.latestVersion} $stateTag · ${spec.changelog}")
                        }
                        append("Run `qaz-pkg upgrade --all` or `qaz-pkg upgrade <name>` to apply.\n")
                    }
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "upgrade" -> {
                if (pkgArg.isEmpty() || pkgArg == "--all" || pkgArg == "-a") {
                    val updates = QazPackageCatalog.availableUpdates(allApps).map { it.first }
                    if (updates.isEmpty()) {
                        BuiltinOutcome(handled = true, output = "\nqaz-pkg: Everything is already at latest version.\n")
                    } else {
                        BuiltinOutcome(
                            handled = true,
                            output = "\n[UPGRADE] Upgrading ${updates.size} package(s) to latest catalog release...\n",
                            action = BuiltinAction.UpgradePackages(updates),
                        )
                    }
                } else {
                    val match = allApps.firstOrNull {
                        it.name.equals(pkgArg, ignoreCase = true) || it.appId.equals(pkgArg, ignoreCase = true)
                    }
                    val spec = match?.let { QazPackageCatalog.findEntry(it.appId) }
                    when {
                        match == null -> BuiltinOutcome(handled = true, output = "\nqaz-pkg upgrade: package '$pkgArg' not found.\n")
                        spec == null || !QazPackageCatalog.hasUpdate(match) ->
                            BuiltinOutcome(handled = true, output = "\nqaz-pkg: ${match.name} v${match.version} is already up to date.\n")
                        else -> BuiltinOutcome(
                            handled = true,
                            output = "\n[UPGRADE] Updating ${match.name} v${match.version} -> v${spec.latestVersion}...\n",
                            action = BuiltinAction.UpgradePackages(listOf(match)),
                        )
                    }
                }
            }
            "info" -> {
                val match = allApps.firstOrNull {
                    it.name.equals(pkgArg, ignoreCase = true) || it.appId.equals(pkgArg, ignoreCase = true)
                } ?: return BuiltinOutcome(handled = true, output = "\nUsage: qaz-pkg info <package-name>\n")
                val spec = QazPackageCatalog.findEntry(match.appId)
                val out = buildString {
                    appendLine("\n=== PACKAGE: ${match.name} (${match.appId}) ===")
                    appendLine("Category  : ${match.category}")
                    appendLine("Installed : ${match.isInstalled} · Version: v${match.version} · Size: ${match.sizeKb} KB")
                    if (spec != null) {
                        appendLine("Latest    : v${spec.latestVersion} (${spec.latestSizeKb} KB)")
                        appendLine("Changelog : ${spec.changelog}")
                    }
                    append("Summary   : ${match.subtitle}\n")
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "search" -> {
                if (pkgArg.isBlank()) return BuiltinOutcome(handled = true, output = "\nUsage: qaz-pkg search <keyword>\n")
                val matches = packageApps.filter {
                    it.name.contains(pkgArg, true) || it.subtitle.contains(pkgArg, true) || it.appId.contains(pkgArg, true)
                }
                val out = if (matches.isEmpty()) {
                    "\nqaz-pkg search: no packages match '$pkgArg'.\n"
                } else {
                    "\n=== qaz-pkg search '$pkgArg' (${matches.size}) ===\n" +
                        matches.joinToString("\n") { "  ${it.name.padEnd(14)} v${it.version} — ${it.subtitle}" } + "\n"
                }
                BuiltinOutcome(handled = true, output = out)
            }
            "install", "remove" -> {
                val match = allApps.firstOrNull {
                    it.name.equals(pkgArg, ignoreCase = true) || it.appId.equals(pkgArg, ignoreCase = true)
                }
                if (match == null) {
                    BuiltinOutcome(handled = true, output = "\nqaz-pkg: package '$pkgArg' not found.\n")
                } else {
                    val install = sub == "install"
                    BuiltinOutcome(
                        handled = true,
                        output = "\nqaz-pkg: ${if (install) "installed & pinned" else "removed"} ${match.name}.\n",
                        action = BuiltinAction.SetPackage(match, install),
                    )
                }
            }
            else -> BuiltinOutcome(
                handled = true,
                output = "\nUsage: qaz-pkg [list|check|update|upgrade [name|--all]|info <name>|search <q>|install <name>|remove <name>]\n",
            )
        }
    }
}
