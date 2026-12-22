package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazTabularFrame(
    val columns: List<String>,
    val rows: List<Map<String, String>>,
)

data class QazColumnAggregate(
    val column: String,
    val numericCount: Int,
    val sum: Double,
    val min: Double,
    val max: Double,
    val mean: Double,
)

data class QazTabularTransformAuditReport(
    val inputRows: Int,
    val filteredRows: Int,
    val aggregate: QazColumnAggregate,
    val jsonRoundTripMatches: Boolean,
    val exportedCsvFile: File?,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = inputRows > 0 && filteredRows > 0 && aggregate.numericCount == filteredRows && jsonRoundTripMatches
}

/**
 * QE.0161–QE.0170 [python_data]: Dataframe-Lite CSV/JSON Tabular Transforms in Pure Kotlin.
 *
 * Provides bounded, deterministic CSV and JSON array parsing, row filtering, sorting,
 * column projection, numeric aggregation (`count`/`sum`/`min`/`max`/`mean`), and atomic
 * CSV export to `L3/reports/qe_tabular_transform.csv` with strict row/column ceilings.
 */
object QazPythonTabularDataEngine {

    private const val MAX_ROWS = 5_000
    private const val MAX_COLUMNS = 64
    private const val AUDIT_FILE = "qe_python_tabular_data.json"

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun parseCsv(rawCsv: String): QazTabularFrame {
        val lines = rawCsv.replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        require(lines.isNotEmpty()) { "CSV input is empty" }
        require(lines.size - 1 <= MAX_ROWS) { "CSV exceeds $MAX_ROWS row ceiling" }

        val headers = splitCsvLine(lines.first()).map { it.trim() }
        require(headers.isNotEmpty() && headers.size <= MAX_COLUMNS) { "Invalid CSV header count: ${headers.size}" }

        val rows = lines.drop(1).map { line ->
            val values = splitCsvLine(line)
            linkedMapOf<String, String>().apply {
                headers.forEachIndexed { idx, col ->
                    put(col, values.getOrNull(idx)?.trim().orEmpty())
                }
            }
        }
        return QazTabularFrame(columns = headers, rows = rows)
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i += 1
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out += cur.toString()
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i += 1
        }
        out += cur.toString()
        return out
    }

    fun filterRows(frame: QazTabularFrame, predicate: (Map<String, String>) -> Boolean): QazTabularFrame =
        frame.copy(rows = frame.rows.filter(predicate))

    fun sortByNumeric(frame: QazTabularFrame, column: String, descending: Boolean = false): QazTabularFrame {
        val sorted = if (descending) {
            frame.rows.sortedByDescending { it[column]?.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY }
        } else {
            frame.rows.sortedBy { it[column]?.toDoubleOrNull() ?: Double.POSITIVE_INFINITY }
        }
        return frame.copy(rows = sorted)
    }

    fun selectColumns(frame: QazTabularFrame, columns: List<String>): QazTabularFrame {
        val keep = columns.filter { it in frame.columns }
        val projected = frame.rows.map { row ->
            linkedMapOf<String, String>().apply {
                keep.forEach { col -> put(col, row[col].orEmpty()) }
            }
        }
        return QazTabularFrame(columns = keep, rows = projected)
    }

    fun aggregateNumeric(frame: QazTabularFrame, column: String): QazColumnAggregate {
        val nums = frame.rows.mapNotNull { it[column]?.toDoubleOrNull() }
        if (nums.isEmpty()) {
            return QazColumnAggregate(column, 0, 0.0, 0.0, 0.0, 0.0)
        }
        val sum = nums.sum()
        return QazColumnAggregate(
            column = column,
            numericCount = nums.size,
            sum = sum,
            min = nums.min(),
            max = nums.max(),
            mean = sum / nums.size.toDouble(),
        )
    }

    fun toCsv(frame: QazTabularFrame): String = buildString {
        appendLine(frame.columns.joinToString(","))
        frame.rows.forEach { row ->
            appendLine(
                frame.columns.joinToString(",") { col ->
                    val raw = row[col].orEmpty()
                    if (raw.contains(',') || raw.contains('"')) "\"${raw.replace("\"", "\"\"")}\"" else raw
                },
            )
        }
    }.trimEnd()

    fun toJsonArray(frame: QazTabularFrame): JSONArray = JSONArray().apply {
        frame.rows.forEach { row ->
            val obj = JSONObject()
            frame.columns.forEach { col -> obj.put(col, row[col].orEmpty()) }
            put(obj)
        }
    }

    fun fromJsonArray(rawJson: String): QazTabularFrame {
        val arr = JSONArray(rawJson)
        require(arr.length() <= MAX_ROWS) { "JSON table exceeds $MAX_ROWS row ceiling" }
        val colSet = LinkedHashSet<String>()
        val rows = mutableListOf<Map<String, String>>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val map = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                colSet.add(k)
                map[k] = obj.optString(k, "")
            }
            rows += map
        }
        return QazTabularFrame(columns = colSet.toList(), rows = rows)
    }

    fun runTabularTransformAudit(
        context: Context,
        exportCsv: Boolean = true,
    ): QazTabularTransformAuditReport {
        val startNs = System.nanoTime()
        val sampleCsv = """
            module,era,latency_us,status
            qaz_math,1,120,PASS
            qaz_hashlib,1,180,PASS
            qaz_json,2,240,PASS
            qaz_atlas,2,90,PASS
            qaz_broken,2,999,SKIP
        """.trimIndent()

        val parsed = parseCsv(sampleCsv)
        val filtered = filterRows(parsed) { it["status"] == "PASS" }
        val sorted = sortByNumeric(filtered, "latency_us", descending = false)
        val projected = selectColumns(sorted, listOf("module", "era", "latency_us"))
        val agg = aggregateNumeric(projected, "latency_us")

        val roundTripped = fromJsonArray(toJsonArray(projected).toString())
        val jsonOk = roundTripped.rows.size == projected.rows.size &&
            roundTripped.rows.firstOrNull()?.get("module") == "qaz_atlas"

        val exported = if (exportCsv) {
            val reportsDir = File(
                QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
                "reports",
            ).apply { mkdirs() }
            val f = File(reportsDir, "qe_tabular_transform.csv")
            QazAtomicPersistenceEngine.writeTextAtomic(f, toCsv(projected))
            f
        } else {
            null
        }

        val payload = JSONObject()
            .put("schema", "qaz-qe-python-tabular-v1")
            .put("auditedAtMs", System.currentTimeMillis())
            .put("inputRows", parsed.rows.size)
            .put("filteredRows", projected.rows.size)
            .put("meanLatencyUs", agg.mean)
            .put("jsonRoundTripMatches", jsonOk)
        QazAtomicPersistenceEngine.writeJsonAtomic(auditFile(context), payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0161_tabular_transform",
            summary = "Tabular frame: ${parsed.rows.size}->${projected.rows.size} rows · mean=${"%.1f".format(Locale.US, agg.mean)}us · jsonRT=$jsonOk",
            outcome = if (jsonOk && projected.rows.size == 4) "OK" else "WARN",
        )
        return QazTabularTransformAuditReport(
            inputRows = parsed.rows.size,
            filteredRows = projected.rows.size,
            aggregate = agg,
            jsonRoundTripMatches = jsonOk,
            exportedCsvFile = exported,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazTabularTransformAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0161–QE.0170) — DATAFRAME-LITE TABULAR TRANSFORMS ===")
        appendLine("Rows   : Input=${report.inputRows} -> Filtered/Sorted=${report.filteredRows} · JSON round-trip=${report.jsonRoundTripMatches}")
        appendLine("Stats  : ${report.aggregate.column} count=${report.aggregate.numericCount} min=${report.aggregate.min} max=${report.aggregate.max} mean=${"%.1f".format(Locale.US, report.aggregate.mean)}")
        report.exportedCsvFile?.let { appendLine("Export : L3/reports/${it.name}") }
        appendLine("Status : ${if (report.allPassed) "PASS (TABULAR PIPELINE VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage  : qaz-qe-pydata [audit | demo | export]")
    }
}
