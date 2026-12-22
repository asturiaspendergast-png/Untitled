package com.example.qaz.engines

import org.json.JSONArray
import org.json.JSONObject

enum class QazOutputStructureKind(val label: String) {
    JSON_OBJECT("JSON Object"),
    JSON_ARRAY("JSON Array"),
    CSV_TABLE("CSV Table"),
    KEY_VALUE_REPORT("Key-Value Report"),
    PLAIN_TEXT("Plain Text"),
}

data class QazStructuredTreeNode(
    val path: String,
    val key: String,
    val valuePreview: String,
    val depth: Int,
    val isContainer: Boolean,
)

data class QazStructuredTable(
    val headers: List<String>,
    val rows: List<List<String>>,
)

data class QazStructuredOutputResult(
    val kind: QazOutputStructureKind,
    val summary: String,
    val treeNodes: List<QazStructuredTreeNode> = emptyList(),
    val table: QazStructuredTable? = null,
    val formattedText: String,
) {
    val isStructured: Boolean get() = kind != QazOutputStructureKind.PLAIN_TEXT
}

/**
 * Qphase 09: Structured Terminal & Python Output Inspector.
 *
 * Automatically classifies JSON objects/arrays, CSV datasets, and key-value telemetry outputs
 * into collapsible node trees and aligned tables for both Terminal (`qaz-inspect`) and Python IDE UI.
 */
object QazStructuredOutputInspector {

    fun inspect(rawOutput: String): QazStructuredOutputResult {
        val trimmed = rawOutput.trim()
        if (trimmed.isEmpty()) {
            return QazStructuredOutputResult(
                kind = QazOutputStructureKind.PLAIN_TEXT,
                summary = "Empty output",
                formattedText = "",
            )
        }

        // 1. Try JSON Object or JSON Array
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            val parsed = runCatching { JSONObject(trimmed) }.getOrNull()
            if (parsed != null) {
                val nodes = mutableListOf<QazStructuredTreeNode>()
                flattenJsonObject("$", parsed, 0, nodes)
                return QazStructuredOutputResult(
                    kind = QazOutputStructureKind.JSON_OBJECT,
                    summary = "JSON Object · ${parsed.length()} top-level key(s) · ${nodes.size} node(s)",
                    treeNodes = nodes,
                    formattedText = formatTreeText(nodes),
                )
            }
        }
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            val parsed = runCatching { JSONArray(trimmed) }.getOrNull()
            if (parsed != null) {
                val nodes = mutableListOf<QazStructuredTreeNode>()
                flattenJsonArray("$", parsed, 0, nodes)
                return QazStructuredOutputResult(
                    kind = QazOutputStructureKind.JSON_ARRAY,
                    summary = "JSON Array · ${parsed.length()} item(s) · ${nodes.size} node(s)",
                    treeNodes = nodes,
                    formattedText = formatTreeText(nodes),
                )
            }
        }

        // 2. Try CSV Table (>= 2 lines, consistent >= 2 comma-separated columns)
        val lines = trimmed.replace("\r\n", "\n").lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size >= 2 && lines.first().contains(',')) {
            val parsedRows = lines.map { parseCsvLine(it) }
            val colCount = parsedRows.first().size
            if (colCount >= 2 && parsedRows.all { it.size == colCount }) {
                val table = QazStructuredTable(headers = parsedRows.first(), rows = parsedRows.drop(1))
                return QazStructuredOutputResult(
                    kind = QazOutputStructureKind.CSV_TABLE,
                    summary = "CSV Table · ${table.headers.size} column(s) × ${table.rows.size} row(s)",
                    table = table,
                    formattedText = formatAlignedTable(table),
                )
            }
        }

        // 3. Try Key-Value lines (e.g. "Key : Value" reports)
        val kvPairs = lines.mapNotNull { line ->
            val colon = line.indexOf(':')
            if (colon in 1..32 && !line.startsWith("===") && !line.startsWith("---")) {
                line.substring(0, colon).trim() to line.substring(colon + 1).trim()
            } else null
        }
        if (kvPairs.size >= 3 && kvPairs.size >= lines.size / 2) {
            val nodes = kvPairs.mapIndexed { idx, (k, v) ->
                QazStructuredTreeNode(path = "$.$idx.$k", key = k, valuePreview = v, depth = 0, isContainer = false)
            }
            return QazStructuredOutputResult(
                kind = QazOutputStructureKind.KEY_VALUE_REPORT,
                summary = "Key-Value Report · ${nodes.size} field(s)",
                treeNodes = nodes,
                formattedText = formatTreeText(nodes),
            )
        }

        return QazStructuredOutputResult(
            kind = QazOutputStructureKind.PLAIN_TEXT,
            summary = "Plain Text · ${lines.size} line(s)",
            formattedText = trimmed,
        )
    }

    fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i += 2
                }
                ch == '"' -> {
                    inQuotes = !inQuotes
                    i++
                }
                ch == ',' && !inQuotes -> {
                    result += cur.toString().trim()
                    cur.clear()
                    i++
                }
                else -> {
                    cur.append(ch)
                    i++
                }
            }
        }
        result += cur.toString().trim()
        return result
    }

    fun formatAlignedTable(table: QazStructuredTable): String {
        val allRows = listOf(table.headers) + table.rows
        val widths = table.headers.indices.map { col ->
            allRows.maxOfOrNull { row -> row.getOrNull(col)?.length ?: 0 }?.coerceAtMost(36) ?: 4
        }
        val sep = widths.joinToString("-+-", prefix = "+-", postfix = "-+") { "-".repeat(it) }
        fun fmtRow(row: List<String>): String = widths.indices.joinToString(" | ", prefix = "| ", postfix = " |") { col ->
            (row.getOrNull(col) ?: "").take(36).padEnd(widths[col])
        }
        return buildString {
            appendLine(sep)
            appendLine(fmtRow(table.headers))
            appendLine(sep)
            table.rows.forEach { appendLine(fmtRow(it)) }
            append(sep)
        }
    }

    private fun formatTreeText(nodes: List<QazStructuredTreeNode>): String = buildString {
        nodes.forEach { node ->
            val indent = "  ".repeat(node.depth)
            val marker = if (node.isContainer) "▸" else "•"
            appendLine("$indent$marker ${node.key}: ${node.valuePreview}")
        }
    }.trimEnd()

    private fun flattenJsonObject(
        prefix: String,
        obj: JSONObject,
        depth: Int,
        out: MutableList<QazStructuredTreeNode>,
    ) {
        if (depth > 5 || out.size >= 160) return
        val keys = obj.keys()
        while (keys.hasNext() && out.size < 160) {
            val k = keys.next()
            val v = obj.opt(k)
            val path = "$prefix.$k"
            if (v == null || v === JSONObject.NULL) {
                out += QazStructuredTreeNode(path, k, "null", depth, isContainer = false)
            } else if (v is JSONObject) {
                out += QazStructuredTreeNode(path, k, "{${v.length()} keys}", depth, isContainer = true)
                flattenJsonObject(path, v, depth + 1, out)
            } else if (v is JSONArray) {
                out += QazStructuredTreeNode(path, k, "[${v.length()} items]", depth, isContainer = true)
                flattenJsonArray(path, v, depth + 1, out)
            } else {
                out += QazStructuredTreeNode(path, k, v.toString(), depth, isContainer = false)
            }
        }
    }

    private fun flattenJsonArray(
        prefix: String,
        arr: JSONArray,
        depth: Int,
        out: MutableList<QazStructuredTreeNode>,
    ) {
        if (depth > 5 || out.size >= 160) return
        for (i in 0 until arr.length()) {
            if (out.size >= 160) break
            val v = arr.opt(i)
            val path = "$prefix[$i]"
            if (v == null || v === JSONObject.NULL) {
                out += QazStructuredTreeNode(path, "[$i]", "null", depth, isContainer = false)
            } else if (v is JSONObject) {
                out += QazStructuredTreeNode(path, "[$i]", "{${v.length()} keys}", depth, isContainer = true)
                flattenJsonObject(path, v, depth + 1, out)
            } else if (v is JSONArray) {
                out += QazStructuredTreeNode(path, "[$i]", "[${v.length()} items]", depth, isContainer = true)
                flattenJsonArray(path, v, depth + 1, out)
            } else {
                out += QazStructuredTreeNode(path, "[$i]", v.toString(), depth, isContainer = false)
            }
        }
    }
}
