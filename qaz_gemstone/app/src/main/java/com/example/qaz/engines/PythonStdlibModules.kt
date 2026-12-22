package com.example.qaz.engines

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure-Kotlin standard library module implementations for the QAZ Tier 4 Python container:
 * - random (randint, choice, random, uniform, shuffle, sample, seed)
 * - datetime (now, today, strftime)
 * - time (time, time_ns, monotonic)
 * - hashlib (sha256, md5, sha1, sha512)
 * - base64 (b64encode, b64decode, urlsafe_b64encode, urlsafe_b64decode)
 * - uuid (uuid4)
 * - statistics (mean, median, stdev, variance)
 * - re (search, match, findall, sub, split)
 * - csv (parse, dict_parse, stringify)
 * - collections (Counter, most_common)
 * - itertools (chain, repeat, accumulate, product)
 */
object PythonStdlibModules {

    val supportedModuleNames: Set<String> = setOf(
        "math",
        "json",
        "random",
        "datetime",
        "time",
        "hashlib",
        "base64",
        "uuid",
        "statistics",
        "re",
        "csv",
        "collections",
        "itertools",
    )

    private var seededRng: Random? = null
    private fun rng(): Random = seededRng ?: Random

    fun dispatch(module: String, member: String, args: List<Any?>): Any? = when (module) {
        "random" -> when (member) {
            "seed" -> {
                val s = (args.firstOrNull() as? Number)?.toLong()
                seededRng = if (s != null) Random(s) else null
                null
            }
            "randint" -> {
                val a = (args.getOrNull(0) as? Number)?.toLong() ?: error("random.randint requires integer bounds")
                val b = (args.getOrNull(1) as? Number)?.toLong() ?: error("random.randint requires integer bounds")
                if (b < a) error("ValueError: empty range for randint($a, $b)")
                if (a == b) a else rng().nextLong(a, b + 1L)
            }
            "random" -> rng().nextDouble()
            "uniform" -> {
                val a = (args.getOrNull(0) as? Number)?.toDouble() ?: error("random.uniform requires numeric bounds")
                val b = (args.getOrNull(1) as? Number)?.toDouble() ?: error("random.uniform requires numeric bounds")
                a + (b - a) * rng().nextDouble()
            }
            "choice" -> {
                when (val seq = args.firstOrNull()) {
                    is List<*> -> {
                        if (seq.isEmpty()) error("IndexError: cannot choose from an empty sequence")
                        seq[rng().nextInt(seq.size)]
                    }
                    is String -> {
                        if (seq.isEmpty()) error("IndexError: cannot choose from an empty sequence")
                        seq[rng().nextInt(seq.length)].toString()
                    }
                    else -> error("TypeError: random.choice expects sequence")
                }
            }
            "shuffle" -> {
                @Suppress("UNCHECKED_CAST")
                val list = args.firstOrNull() as? MutableList<Any?> ?: error("TypeError: random.shuffle expects list")
                list.shuffle(rng())
                list
            }
            "sample" -> {
                val seq = (args.getOrNull(0) as? List<*>) ?: (args.getOrNull(0) as? String)?.map { it.toString() }
                    ?: error("TypeError: random.sample expects sequence")
                val k = (args.getOrNull(1) as? Number)?.toInt() ?: error("TypeError: random.sample expects k")
                if (k < 0 || k > seq.size) error("ValueError: Sample larger than population or negative")
                seq.shuffled(rng()).take(k).toMutableList()
            }
            else -> error("AttributeError: random.$member unsupported")
        }

        "datetime" -> when (member) {
            "now", "today" -> SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            "strftime" -> {
                val fmt = args.firstOrNull()?.toString() ?: "%Y-%m-%d %H:%M:%S"
                formatPyStrftime(fmt, Date())
            }
            else -> error("AttributeError: datetime.$member unsupported")
        }

        "time" -> when (member) {
            "time" -> System.currentTimeMillis() / 1000.0
            "time_ns" -> System.currentTimeMillis() * 1_000_000L
            "monotonic" -> System.nanoTime() / 1_000_000_000.0
            else -> error("AttributeError: time.$member unsupported")
        }

        "uuid" -> when (member) {
            "uuid4" -> UUID.randomUUID().toString()
            else -> error("AttributeError: uuid.$member unsupported")
        }

        "hashlib" -> when (member) {
            "sha256" -> digestHex("SHA-256", args.firstOrNull()?.toString().orEmpty())
            "sha512" -> digestHex("SHA-512", args.firstOrNull()?.toString().orEmpty())
            "sha1" -> digestHex("SHA-1", args.firstOrNull()?.toString().orEmpty())
            "md5" -> digestHex("MD5", args.firstOrNull()?.toString().orEmpty())
            else -> error("AttributeError: hashlib.$member unsupported")
        }

        "base64" -> when (member) {
            "b64encode" -> {
                val txt = args.firstOrNull()?.toString().orEmpty()
                Base64.getEncoder().encodeToString(txt.toByteArray(StandardCharsets.UTF_8))
            }
            "b64decode" -> {
                val b64 = args.firstOrNull()?.toString().orEmpty().trim()
                String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8)
            }
            "urlsafe_b64encode" -> {
                val txt = args.firstOrNull()?.toString().orEmpty()
                Base64.getUrlEncoder().withoutPadding().encodeToString(txt.toByteArray(StandardCharsets.UTF_8))
            }
            "urlsafe_b64decode" -> {
                val b64 = args.firstOrNull()?.toString().orEmpty().trim()
                val mod = b64.length % 4
                val padded = if (mod == 0) b64 else b64 + "=".repeat(4 - mod)
                String(Base64.getUrlDecoder().decode(padded), StandardCharsets.UTF_8)
            }
            else -> error("AttributeError: base64.$member unsupported")
        }

        "statistics" -> {
            val nums = (args.firstOrNull() as? List<*>)
                ?.mapNotNull { (it as? Number)?.toDouble() }
                ?: error("TypeError: statistics.$member expects list of numbers")
            if (nums.isEmpty()) error("StatisticsError: $member requires at least one data point")
            when (member) {
                "mean" -> nums.average()
                "median" -> {
                    val sorted = nums.sorted()
                    val mid = sorted.size / 2
                    if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
                }
                "variance" -> {
                    if (nums.size < 2) error("StatisticsError: variance requires at least two data points")
                    val avg = nums.average()
                    nums.sumOf { (it - avg).pow(2) } / (nums.size - 1)
                }
                "stdev" -> {
                    if (nums.size < 2) error("StatisticsError: stdev requires at least two data points")
                    val avg = nums.average()
                    val sumSq = nums.sumOf { (it - avg).pow(2) }
                    sqrt(sumSq / (nums.size - 1))
                }
                else -> error("AttributeError: statistics.$member unsupported")
            }
        }

        "re" -> when (member) {
            "search" -> {
                val pattern = args.getOrNull(0)?.toString() ?: error("re.search requires pattern and string")
                val text = args.getOrNull(1)?.toString() ?: error("re.search requires pattern and string")
                Regex(pattern).find(text)?.value
            }
            "match" -> {
                val pattern = args.getOrNull(0)?.toString() ?: error("re.match requires pattern and string")
                val text = args.getOrNull(1)?.toString() ?: error("re.match requires pattern and string")
                Regex(pattern).matchAt(text, 0)?.value
            }
            "findall" -> {
                val pattern = args.getOrNull(0)?.toString() ?: error("re.findall requires pattern and string")
                val text = args.getOrNull(1)?.toString() ?: error("re.findall requires pattern and string")
                Regex(pattern).findAll(text).map { it.value }.toMutableList()
            }
            "sub" -> {
                val pattern = args.getOrNull(0)?.toString() ?: error("re.sub requires pattern, repl, string")
                val repl = args.getOrNull(1)?.toString() ?: ""
                val text = args.getOrNull(2)?.toString() ?: error("re.sub requires pattern, repl, string")
                Regex(pattern).replace(text, repl)
            }
            "split" -> {
                val pattern = args.getOrNull(0)?.toString() ?: error("re.split requires pattern and string")
                val text = args.getOrNull(1)?.toString() ?: error("re.split requires pattern and string")
                Regex(pattern).split(text).toMutableList()
            }
            else -> error("AttributeError: re.$member unsupported")
        }

        "csv" -> when (member) {
            "parse" -> {
                val text = args.firstOrNull()?.toString().orEmpty()
                parseCsvRows(text).map { it.toMutableList() }.toMutableList()
            }
            "dict_parse" -> {
                val text = args.firstOrNull()?.toString().orEmpty()
                val rows = parseCsvRows(text)
                if (rows.isEmpty()) mutableListOf<Any?>()
                else {
                    val headers = rows.first()
                    rows.drop(1).map { row ->
                        val obj = linkedMapOf<Any?, Any?>()
                        headers.forEachIndexed { idx, col ->
                            obj[col] = row.getOrElse(idx) { "" }
                        }
                        obj
                    }.toMutableList()
                }
            }
            "stringify" -> {
                val rawRows = args.firstOrNull() as? List<*> ?: error("TypeError: csv.stringify expects list of rows")
                rawRows.joinToString("\n") { row ->
                    val cells = (row as? List<*>) ?: listOf(row)
                    cells.joinToString(",") { cell ->
                        val s = cell?.toString().orEmpty()
                        if (s.contains(',') || s.contains('"') || s.contains('\n')) {
                            "\"" + s.replace("\"", "\"\"") + "\""
                        } else s
                    }
                }
            }
            else -> error("AttributeError: csv.$member unsupported")
        }

        "collections" -> when (member) {
            "Counter" -> {
                val items = when (val raw = args.firstOrNull()) {
                    is List<*> -> raw
                    is String -> raw.map { it.toString() }
                    is Map<*, *> -> raw.keys.toList()
                    else -> emptyList()
                }
                val counts = linkedMapOf<Any?, Any?>()
                for (item in items) {
                    counts[item] = ((counts[item] as? Number)?.toLong() ?: 0L) + 1L
                }
                counts
            }
            "most_common" -> {
                val map = args.getOrNull(0) as? Map<*, *> ?: error("collections.most_common expects Counter dict")
                val n = (args.getOrNull(1) as? Number)?.toInt() ?: map.size
                map.entries
                    .sortedByDescending { (it.value as? Number)?.toLong() ?: 0L }
                    .take(n.coerceAtLeast(0))
                    .map { mutableListOf(it.key, it.value) }
                    .toMutableList()
            }
            else -> error("AttributeError: collections.$member unsupported")
        }

        "itertools" -> when (member) {
            "chain" -> {
                val out = mutableListOf<Any?>()
                args.forEach { arg ->
                    when (arg) {
                        is List<*> -> out.addAll(arg)
                        is String -> arg.forEach { out.add(it.toString()) }
                        else -> if (arg != null) out.add(arg)
                    }
                }
                out
            }
            "repeat" -> {
                val v = args.getOrNull(0)
                val n = ((args.getOrNull(1) as? Number)?.toInt() ?: 1).coerceIn(0, 1000)
                MutableList(n) { v }
            }
            "accumulate" -> {
                val seq = (args.firstOrNull() as? List<*>) ?: error("itertools.accumulate expects list")
                val out = mutableListOf<Any?>()
                var acc = 0.0
                var hasFloat = false
                for (elem in seq) {
                    val num = elem as? Number ?: error("itertools.accumulate expects numeric items")
                    if (num is Double || num is Float) hasFloat = true
                    acc += num.toDouble()
                    out.add(if (hasFloat || acc % 1.0 != 0.0) acc else acc.toLong())
                }
                out
            }
            "product" -> {
                val a = (args.getOrNull(0) as? List<*>) ?: error("itertools.product expects two lists")
                val b = (args.getOrNull(1) as? List<*>) ?: error("itertools.product expects two lists")
                val out = mutableListOf<Any?>()
                for (x in a) {
                    for (y in b) {
                        if (out.size >= 4096) break
                        out.add(mutableListOf(x, y))
                    }
                }
                out
            }
            else -> error("AttributeError: itertools.$member unsupported")
        }

        else -> error("ModuleError: unknown module '$module'")
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        if (text.isBlank()) return emptyList()
        return text.replace("\r\n", "\n")
            .split("\n")
            .filter { it.isNotEmpty() }
            .map { line ->
                val cells = mutableListOf<String>()
                val sb = StringBuilder()
                var inQuotes = false
                var idx = 0
                while (idx < line.length) {
                    val ch = line[idx]
                    when {
                        ch == '"' && inQuotes && idx + 1 < line.length && line[idx + 1] == '"' -> {
                            sb.append('"')
                            idx++
                        }
                        ch == '"' -> inQuotes = !inQuotes
                        ch == ',' && !inQuotes -> {
                            cells += sb.toString().trim()
                            sb.clear()
                        }
                        else -> sb.append(ch)
                    }
                    idx++
                }
                cells += sb.toString().trim()
                cells
            }
    }

    private fun digestHex(alg: String, text: String): String =
        MessageDigest.getInstance(alg)
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun formatPyStrftime(pyFmt: String, date: Date): String {
        val mapped = pyFmt
            .replace("%Y", "yyyy")
            .replace("%y", "yy")
            .replace("%m", "MM")
            .replace("%d", "dd")
            .replace("%H", "HH")
            .replace("%M", "mm")
            .replace("%S", "ss")
        return SimpleDateFormat(mapped, Locale.US).format(date)
    }
}
