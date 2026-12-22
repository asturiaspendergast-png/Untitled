package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazQeStdoutFormat(val label: String) {
    JSON_OBJECT("JSON Object"),
    JSON_ARRAY("JSON Array"),
    CSV_TABLE("CSV Table"),
    KEY_VALUE("Key=Value Stream"),
    PLAIN_TEXT("Plain Text"),
}

data class QazQeStdoutViewResult(
    val detectedFormat: QazQeStdoutFormat,
    val renderedView: String,
    val rowOrNodeCount: Int,
    val truncated: Boolean,
)

data class QazQeStdoutAuditReport(
    val jsonTreeVerified: Boolean,
    val csvTableVerified: Boolean,
    val keyValueVerified: Boolean,
    val rowCeilingGuardVerified: Boolean,
    val malformedFallbackVerified: Boolean,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = jsonTreeVerified &&
            csvTableVerified &&
            keyValueVerified &&
            rowCeilingGuardVerified &&
            malformedFallbackVerified
}

/**
 * QE.0271–QE.0280 [term_inspect]: Structured JSON/CSV Stdout Inspection Views Engine.
 *
 * Auto-detects JSON objects/arrays, CSV tables, and key=value streams in terminal stdout,
 * rendering bounded collapsible-path JSON trees and aligned ASCII tables with deterministic row
 * and nesting-depth ceilings (`MAX_TABLE_ROWS = 200`, `MAX_JSON_DEPTH = 12`).
 */
object QazStructuredStdoutViewEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-stdout-view-v1"
    const val MAX_TABLE_ROWS: Int = 200
    const val MAX_JSON_DEPTH: Int = 12
    private const val AUDIT_FILE = "qe_structured_stdout_audit.json"

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun inspectStdout(raw: String): QazQeStdoutViewResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return QazQeStdoutViewResult(QazQeStdoutFormat.PLAIN_TEXT, "(empty stdout)", 0, false)
        }

        // 1. JSON Object
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            val parsed = runCatching { JSONObject(trimmed) }.getOrNull()
            if (parsed != null) {
                val lines = mutableListOf<String>()
                var truncated = false
                fun walkValue(prefix: String, value: Any?, depth: Int) {
                    if (depth > MAX_JSON_DEPTH) {
                        truncated = true
                        lines += "$prefix -> [max-depth-$MAX_JSON_DEPTH]"
                        return
                    }
                    when (value) {
                        is JSONObject -> {
                            val keys = value.keys().asSequence().toList().sorted()
                            for (k in keys) {
                                if (lines.size >= MAX_TABLE_ROWS) {
                                    truncated = true
                                    return
                                }
                                val path = if (prefix.isEmpty()) k else "$prefix.$k"
                                walkValue(path, value.opt(k), depth + 1)
                            }
                        }
                        is JSONArray -> {
                            for (i in 0 until value.length()) {
                                if (lines.size >= MAX_TABLE_ROWS) {
                                    truncated = true
                                    return
                                }
                                walkValue("$prefix[$i]", value.opt(i), depth + 1)
                            }
                        }
                        else -> lines += "$prefix = $value"
                    }
                }
                walkValue("", parsed, 0)
                return QazQeStdoutViewResult(
                    detectedFormat = QazQeStdoutFormat.JSON_OBJECT,
                    renderedView = lines.joinToString("\n"),
                    rowOrNodeCount = lines.size,
                    truncated = truncated,
                )
            }
        }

        // 2. JSON Array
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            val arr = runCatching { JSONArray(trimmed) }.getOrNull()
            if (arr != null) {
                val limit = arr.length().coerceAtMost(MAX_TABLE_ROWS)
                val out = (0 until limit).map { i -> "[$i] = ${arr.opt(i)}" }
                return QazQeStdoutViewResult(
                    detectedFormat = QazQeStdoutFormat.JSON_ARRAY,
                    renderedView = out.joinToString("\n"),
                    rowOrNodeCount = limit,
                    truncated = arr.length() > MAX_TABLE_ROWS,
                )
            }
        }

        // 3. CSV Table (>= 2 lines with consistent comma columns >= 2)
        val nonEmptyLines = trimmed.lines().filter { it.isNotBlank() }
        if (nonEmptyLines.size >= 2 && nonEmptyLines.first().contains(",")) {
            val header = nonEmptyLines.first().split(",").map { it.trim() }
            if (header.size >= 2) {
                val dataLines = nonEmptyLines.drop(1)
                val truncated = dataLines.size > MAX_TABLE_ROWS
                val rows = dataLines.take(MAX_TABLE_ROWS).map { l ->
                    l.split(",").map { it.trim() }
                }
                if (rows.all { it.size == header.size }) {
                    val widths = header.indices.map { col ->
                        maxOf(header[col].length, rows.maxOfOrNull { it[col].length } ?: 0).coerceAtMost(28)
                    }
                    val rendered = buildString {
                        appendLine(header.indices.joinToString(" | ") { i -> header[i].take(28).padEnd(widths[i]) })
                        appendLine(widths.joinToString("-+-") { "-".repeat(it) })
                        rows.forEach { r ->
                            appendLine(r.indices.joinToString(" | ") { i -> r[i].take(28).padEnd(widths[i]) })
                        }
                    }.trimEnd()
                    return QazQeStdoutViewResult(
                        detectedFormat = QazQeStdoutFormat.CSV_TABLE,
                        renderedView = rendered,
                        rowOrNodeCount = rows.size,
                        truncated = truncated,
                    )
                }
            }
        }

        // 4. Key=Value stream
        if (nonEmptyLines.all { it.contains("=") && it.substringBefore("=").trim().isNotEmpty() }) {
            val pairs = nonEmptyLines.take(MAX_TABLE_ROWS).map {
                val k = it.substringBefore("=").trim()
                val v = it.substringAfter("=").trim()
                "$k : $v"
            }
            return QazQeStdoutViewResult(
                detectedFormat = QazQeStdoutFormat.KEY_VALUE,
                renderedView = pairs.joinToString("\n"),
                rowOrNodeCount = pairs.size,
                truncated = nonEmptyLines.size > MAX_TABLE_ROWS,
            )
        }

        return QazQeStdoutViewResult(
            detectedFormat = QazQeStdoutFormat.PLAIN_TEXT,
            renderedView = trimmed.take(4096),
            rowOrNodeCount = nonEmptyLines.size,
            truncated = trimmed.length > 4096,
        )
    }

    fun runStdoutInspectionAudit(context: Context): QazQeStdoutAuditReport {
        val startNs = System.nanoTime()

        val jsonView = inspectStdout("""{"app":"QAZ","era":3,"pillars":["vt","mux","pipes"]}""")
        val jsonOk = jsonView.detectedFormat == QazQeStdoutFormat.JSON_OBJECT &&
            jsonView.renderedView.contains("app = QAZ") &&
            jsonView.renderedView.contains("pillars[1] = mux")

        val csvView = inspectStdout("pillar,steps,status\nvt_ansi,10,PASS\nterm_mux,10,PASS")
        val csvOk = csvView.detectedFormat == QazQeStdoutFormat.CSV_TABLE &&
            csvView.rowOrNodeCount == 2 &&
            csvView.renderedView.contains("vt_ansi")

        val kvView = inspectStdout("mode=offline\nversion=24.0\nrootless=true")
        val kvOk = kvView.detectedFormat == QazQeStdoutFormat.KEY_VALUE && kvView.rowOrNodeCount == 3

        val bigCsv = buildString {
            appendLine("id,val")
            for (i in 1..(MAX_TABLE_ROWS + 25)) appendLine("$i,row_$i")
        }
        val capped = inspectStdout(bigCsv)
        val capOk = capped.truncated && capped.rowOrNodeCount == MAX_TABLE_ROWS

        val malformed = inspectStdout("{not valid json")
        val fallbackOk = malformed.detectedFormat == QazQeStdoutFormat.PLAIN_TEXT

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("jsonTreeVerified", jsonOk)
                .put("csvTableVerified", csvOk)
                .put("keyValueVerified", kvOk)
                .put("rowCeilingGuardVerified", capOk)
                .put("malformedFallbackVerified", fallbackOk)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "qe0271_term_inspect_audit",
            summary = "Stdout inspector audit: json=$jsonOk, csv=$csvOk, kv=$kvOk, capGuard=$capOk, fallback=$fallbackOk",
            outcome = if (jsonOk && csvOk && kvOk && capOk && fallbackOk) "OK" else "WARN",
        )

        return QazQeStdoutAuditReport(
            jsonTreeVerified = jsonOk,
            csvTableVerified = csvOk,
            keyValueVerified = kvOk,
            rowCeilingGuardVerified = capOk,
            malformedFallbackVerified = fallbackOk,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeStdoutAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0271–QE.0280) — STRUCTURED STDOUT INSPECTOR ===")
        appendLine("Views      : JSONTree=${report.jsonTreeVerified} · CSVTable=${report.csvTableVerified} · KeyValue=${report.keyValueVerified}")
        appendLine("Safety     : RowCap($MAX_TABLE_ROWS)=${report.rowCeilingGuardVerified} · MalformedFallback=${report.malformedFallbackVerified}")
        appendLine("Status     : ${if (report.allPassed) "PASS (INSPECTOR VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-inspect [audit | view <raw_json_or_csv>]")
    }
}
