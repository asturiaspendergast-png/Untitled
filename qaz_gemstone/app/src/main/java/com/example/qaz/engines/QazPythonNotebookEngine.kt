package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazNotebookCellKind(val id: String) {
    MARKDOWN("markdown"),
    CODE("code"),
}

data class QazNotebookCell(
    val id: String,
    val kind: QazNotebookCellKind,
    val source: String,
    val stdout: String = "",
    val error: String? = null,
    val executionCount: Int = 0,
    val elapsedMs: Long = 0L,
)

data class QazNotebookDocument(
    val name: String,
    val title: String,
    val cells: List<QazNotebookCell>,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Qphase 07: Interactive Tier 4 Python Notebook Cells (Code + Markdown).
 *
 * Persists `.qaznb.json` notebooks inside Tier 4 `notebooks/`, executes ordered cells with shared
 * prior-cell context via `PythonContainerEngine`, and exports clean Markdown reports.
 */
object QazPythonNotebookEngine {

    const val NOTEBOOK_EXTENSION = ".qaznb.json"
    const val DEFAULT_NOTEBOOK_NAME = "qaz_starter$NOTEBOOK_EXTENSION"

    fun notebooksDir(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "notebooks").apply { mkdirs() }

    fun safeNotebookFileName(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("""[^A-Za-z0-9._\-]"""), "_")
            .replace("..", "_")
            .trimStart('.')
            .ifEmpty { "untitled" }
        return if (cleaned.endsWith(NOTEBOOK_EXTENSION, ignoreCase = true)) cleaned else "$cleaned$NOTEBOOK_EXTENSION"
    }

    fun defaultStarterNotebook(): QazNotebookDocument = QazNotebookDocument(
        name = DEFAULT_NOTEBOOK_NAME,
        title = "QAZ Tier 4 Interactive Notebook",
        cells = listOf(
            QazNotebookCell(
                id = "cell_1",
                kind = QazNotebookCellKind.MARKDOWN,
                source = "# QAZ GEMSTONE Interactive Notebook\nRuns offline inside Tier 4 with all 18 `qaz_*` methodology modules.",
            ),
            QazNotebookCell(
                id = "cell_2",
                kind = QazNotebookCellKind.CODE,
                source = "import qaz_math, qaz_hashlib\nbase_gcd = qaz_math.gcd(144, 60)\ndigest = qaz_hashlib.sha256('QAZ-NOTEBOOK')\nprint('GCD:', base_gcd, 'SHA256:', digest[:16])",
            ),
            QazNotebookCell(
                id = "cell_3",
                kind = QazNotebookCellKind.CODE,
                source = "import qaz_phase, qaz_atlas\nprint('Scaled GCD x10:', base_gcd * 10)\nprint('Phase:', qaz_phase.summary())\nprint('Atlas:', qaz_atlas.status())",
            ),
        ),
    )

    fun listNotebooks(context: Context): List<String> {
        val dir = notebooksDir(context)
        val existing = dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(NOTEBOOK_EXTENSION, ignoreCase = true) }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()
        if (existing.isEmpty()) {
            saveNotebook(context, defaultStarterNotebook())
            return listOf(DEFAULT_NOTEBOOK_NAME)
        }
        return existing
    }

    fun loadNotebook(context: Context, name: String): QazNotebookDocument {
        val safeName = safeNotebookFileName(name)
        val file = File(notebooksDir(context), safeName)
        if (!file.isFile) {
            return if (safeName == DEFAULT_NOTEBOOK_NAME) {
                defaultStarterNotebook().also { saveNotebook(context, it) }
            } else {
                QazNotebookDocument(
                    name = safeName,
                    title = safeName.removeSuffix(NOTEBOOK_EXTENSION),
                    cells = listOf(
                        QazNotebookCell("cell_1", QazNotebookCellKind.MARKDOWN, "# ${safeName.removeSuffix(NOTEBOOK_EXTENSION)}"),
                        QazNotebookCell("cell_2", QazNotebookCellKind.CODE, "import qaz_sys\nprint(qaz_sys.verify_version())"),
                    ),
                )
            }
        }
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val cellsArr = root.optJSONArray("cells") ?: JSONArray()
            val cells = (0 until cellsArr.length()).map { idx ->
                val obj = cellsArr.getJSONObject(idx)
                val kind = if (obj.optString("kind") == QazNotebookCellKind.MARKDOWN.id) {
                    QazNotebookCellKind.MARKDOWN
                } else {
                    QazNotebookCellKind.CODE
                }
                QazNotebookCell(
                    id = obj.optString("id", "cell_${idx + 1}"),
                    kind = kind,
                    source = obj.optString("source", ""),
                    stdout = obj.optString("stdout", ""),
                    error = obj.optString("error", "").ifBlank { null },
                    executionCount = obj.optInt("executionCount", 0),
                    elapsedMs = obj.optLong("elapsedMs", 0L),
                )
            }
            QazNotebookDocument(
                name = safeName,
                title = root.optString("title", safeName.removeSuffix(NOTEBOOK_EXTENSION)),
                cells = cells,
                updatedAtMs = root.optLong("updatedAtMs", file.lastModified()),
            )
        }.getOrElse { defaultStarterNotebook() }
    }

    fun saveNotebook(context: Context, doc: QazNotebookDocument): File {
        val safeName = safeNotebookFileName(doc.name)
        val outFile = File(notebooksDir(context), safeName)
        val arr = JSONArray()
        doc.cells.forEach { cell ->
            arr.put(
                JSONObject().apply {
                    put("id", cell.id)
                    put("kind", cell.kind.id)
                    put("source", cell.source)
                    put("stdout", cell.stdout)
                    put("error", cell.error ?: "")
                    put("executionCount", cell.executionCount)
                    put("elapsedMs", cell.elapsedMs)
                }
            )
        }
        val root = JSONObject().apply {
            put("format", "qaz-notebook-v1")
            put("name", safeName)
            put("title", doc.title)
            put("updatedAtMs", System.currentTimeMillis())
            put("cells", arr)
        }
        val tmp = File(outFile.parentFile, "$safeName.tmp")
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(outFile)) {
            outFile.writeText(root.toString(2), Charsets.UTF_8)
            tmp.delete()
        }
        return outFile
    }

    fun runCell(
        context: Context,
        doc: QazNotebookDocument,
        cellId: String,
    ): QazNotebookDocument {
        val idx = doc.cells.indexOfFirst { it.id == cellId }
        if (idx < 0) return doc
        val target = doc.cells[idx]
        if (target.kind != QazNotebookCellKind.CODE) return doc

        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val priorContext = doc.cells.subList(0, idx)
            .filter { it.kind == QazNotebookCellKind.CODE }
            .joinToString("\n\n") { it.source }

        val exec = PythonContainerEngine.executeRepl(
            snippet = target.source,
            storageRoot = tier4,
            contextScript = priorContext,
        )
        val updatedCell = target.copy(
            stdout = exec.stdout,
            error = exec.error,
            executionCount = target.executionCount + 1,
            elapsedMs = exec.elapsedMs,
        )
        val updatedDoc = doc.copy(
            cells = doc.cells.toMutableList().apply { set(idx, updatedCell) },
            updatedAtMs = System.currentTimeMillis(),
        )
        saveNotebook(context, updatedDoc)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.NOTEBOOK,
            action = "run_cell",
            summary = "${doc.name}#${target.id} (${exec.elapsedMs}ms)",
            outcome = if (exec.error == null) "OK" else "ERROR",
        )
        return updatedDoc
    }

    fun runAllCells(context: Context, doc: QazNotebookDocument): QazNotebookDocument {
        var current = doc
        doc.cells.filter { it.kind == QazNotebookCellKind.CODE }.forEach { cell ->
            current = runCell(context, current, cell.id)
        }
        return current
    }

    fun addCell(
        doc: QazNotebookDocument,
        kind: QazNotebookCellKind,
        initialSource: String = if (kind == QazNotebookCellKind.MARKDOWN) "## Notes" else "print('Cell ready')",
    ): QazNotebookDocument {
        val nextId = "cell_${doc.cells.size + 1}_${System.currentTimeMillis() % 1000}"
        return doc.copy(
            cells = doc.cells + QazNotebookCell(id = nextId, kind = kind, source = initialSource),
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    fun exportToMarkdown(doc: QazNotebookDocument): String = buildString {
        appendLine("# ${doc.title}")
        appendLine()
        doc.cells.forEachIndexed { idx, cell ->
            if (cell.kind == QazNotebookCellKind.MARKDOWN) {
                appendLine(cell.source.trim())
                appendLine()
            } else {
                appendLine("<!-- Cell ${idx + 1}: ${cell.id} (runs=${cell.executionCount}) -->")
                appendLine("```python")
                appendLine(cell.source.trimEnd())
                appendLine("```")
                if (cell.stdout.isNotBlank()) {
                    appendLine("**Output (${cell.elapsedMs}ms):**")
                    appendLine("```text")
                    appendLine(cell.stdout.trimEnd())
                    appendLine("```")
                }
                if (!cell.error.isNullOrBlank()) {
                    appendLine("**Error:** `${cell.error}`")
                }
                appendLine()
            }
        }
    }.trimEnd()
}
