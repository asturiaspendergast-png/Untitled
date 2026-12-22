package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazCellDiffStatus {
    UNCHANGED,
    ADDED,
    REMOVED,
    SOURCE_MODIFIED,
    OUTPUT_MODIFIED,
}

data class QazNotebookCellDiffEntry(
    val cellId: String,
    val kind: QazNotebookCellKind,
    val status: QazCellDiffStatus,
    val beforeDigest: String,
    val afterDigest: String,
    val summary: String,
)

data class QazNotebookExecutionDiffReport(
    val notebookName: String,
    val cellsExecuted: Int,
    val cellsSucceeded: Int,
    val diffs: List<QazNotebookCellDiffEntry>,
    val exportedDiffFile: File?,
    val durationMicros: Long,
) {
    val changedCellCount: Int get() = diffs.count { it.status != QazCellDiffStatus.UNCHANGED }
    val allPassed: Boolean get() = cellsExecuted > 0 && cellsSucceeded == cellsExecuted && diffs.isNotEmpty()
}

/**
 * QE.0121–QE.0130 [python_nb]: Interactive Notebook Cell Execution & Diffing Engine.
 *
 * Computes deterministic SHA-256 source/output fingerprints for every `.qaznb.json` cell,
 * executes cells via [QazPythonNotebookEngine], produces structured cell-level diffs
 * (`UNCHANGED`, `ADDED`, `REMOVED`, `SOURCE_MODIFIED`, `OUTPUT_MODIFIED`), persists snapshot
 * state atomically in Tier 1, and exports readable Markdown diff reports to `L3/reports/`.
 */
object QazNotebookCellDiffEngine {

    private const val SNAPSHOT_FILE = "qe_notebook_diff_snapshot.json"

    private fun snapshotFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), SNAPSHOT_FILE)

    fun digestCell(cell: QazNotebookCell): String {
        val raw = "${cell.id}|${cell.kind.id}|${cell.source}|${cell.stdout}|${cell.error.orEmpty()}"
        return QazAtomicPersistenceEngine.sha256Hex(raw.toByteArray(Charsets.UTF_8)).take(16)
    }

    fun diffDocuments(
        before: QazNotebookDocument,
        after: QazNotebookDocument,
    ): List<QazNotebookCellDiffEntry> {
        val beforeMap = before.cells.associateBy { it.id }
        val afterMap = after.cells.associateBy { it.id }
        val orderedIds = LinkedHashSet<String>().apply {
            before.cells.forEach { add(it.id) }
            after.cells.forEach { add(it.id) }
        }
        return orderedIds.map { id ->
            val b = beforeMap[id]
            val a = afterMap[id]
            when {
                b == null && a != null -> QazNotebookCellDiffEntry(
                    cellId = id,
                    kind = a.kind,
                    status = QazCellDiffStatus.ADDED,
                    beforeDigest = "none",
                    afterDigest = digestCell(a),
                    summary = "Added ${a.kind.id} cell (${a.source.lines().size} lines)",
                )
                b != null && a == null -> QazNotebookCellDiffEntry(
                    cellId = id,
                    kind = b.kind,
                    status = QazCellDiffStatus.REMOVED,
                    beforeDigest = digestCell(b),
                    afterDigest = "none",
                    summary = "Removed ${b.kind.id} cell",
                )
                b != null && a != null -> {
                    val bd = digestCell(b)
                    val ad = digestCell(a)
                    val status = when {
                        b.source != a.source -> QazCellDiffStatus.SOURCE_MODIFIED
                        b.stdout != a.stdout || b.error != a.error -> QazCellDiffStatus.OUTPUT_MODIFIED
                        else -> QazCellDiffStatus.UNCHANGED
                    }
                    val detail = when (status) {
                        QazCellDiffStatus.SOURCE_MODIFIED -> "Source changed (${b.source.length} -> ${a.source.length} chars)"
                        QazCellDiffStatus.OUTPUT_MODIFIED -> "Output updated (${b.stdout.length} -> ${a.stdout.length} chars)"
                        else -> "Unchanged ($ad)"
                    }
                    QazNotebookCellDiffEntry(id, a.kind, status, bd, ad, detail)
                }
                else -> error("Unreachable empty cell diff state for id=$id")
            }
        }
    }

    fun executeAndDiffStarterNotebook(
        context: Context,
        exportMarkdown: Boolean = true,
    ): QazNotebookExecutionDiffReport {
        val startNs = System.nanoTime()
        val baseline = QazPythonNotebookEngine.defaultStarterNotebook()
        val executed = QazPythonNotebookEngine.runAllCells(context, baseline)

        val codeCells = executed.cells.filter { it.kind == QazNotebookCellKind.CODE }
        val succeeded = codeCells.count { it.error.isNullOrBlank() && it.stdout.isNotBlank() }
        val diffs = diffDocuments(baseline, executed)

        val snapJson = JSONObject()
            .put("schema", "qaz-qe-notebook-diff-v1")
            .put("notebookName", executed.name)
            .put("executedAtMs", System.currentTimeMillis())
            .put("cellsExecuted", codeCells.size)
            .put("cellsSucceeded", succeeded)
            .put(
                "diffs",
                JSONArray().apply {
                    diffs.forEach { d ->
                        put(
                            JSONObject()
                                .put("cellId", d.cellId)
                                .put("kind", d.kind.id)
                                .put("status", d.status.name)
                                .put("beforeDigest", d.beforeDigest)
                                .put("afterDigest", d.afterDigest)
                        )
                    }
                }
            )
        QazAtomicPersistenceEngine.writeJsonAtomic(snapshotFile(context), snapJson)

        val mdFile = if (exportMarkdown) {
            val reportsDir = File(
                QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
                "reports",
            ).apply { mkdirs() }
            val f = File(reportsDir, "qe_notebook_diff.md")
            val md = buildString {
                appendLine("# QAZ Notebook Cell Execution & Diff Report (`QE.0121`–`QE.0130`)")
                appendLine()
                appendLine("- Notebook: `${executed.name}`")
                appendLine("- Code Cells Executed: `$succeeded / ${codeCells.size}` succeeded")
                appendLine()
                diffs.forEach { d ->
                    appendLine("- `${d.cellId}` (`${d.kind.id}`) -> **${d.status.name}**: ${d.summary} (`${d.beforeDigest}` -> `${d.afterDigest}`)")
                }
            }
            QazAtomicPersistenceEngine.writeTextAtomic(f, md)
            f
        } else {
            null
        }

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.NOTEBOOK,
            action = "qe0121_notebook_cell_diff",
            summary = "Notebook diff (${executed.name}): $succeeded/${codeCells.size} cells OK, ${diffs.count { it.status != QazCellDiffStatus.UNCHANGED }} cell delta(s)",
            outcome = if (succeeded == codeCells.size) "OK" else "WARN",
        )
        return QazNotebookExecutionDiffReport(
            notebookName = executed.name,
            cellsExecuted = codeCells.size,
            cellsSucceeded = succeeded,
            diffs = diffs,
            exportedDiffFile = mdFile,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazNotebookExecutionDiffReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0121–QE.0130) — NOTEBOOK CELL EXECUTION & DIFF ===")
        appendLine("Notebook : ${report.notebookName} · Code cells=${report.cellsSucceeded}/${report.cellsExecuted} OK · Deltas=${report.changedCellCount}")
        report.diffs.forEach { d ->
            appendLine("  [${d.status.name.padEnd(15)}] ${d.cellId} (${d.kind.id}): ${d.summary}")
        }
        report.exportedDiffFile?.let { appendLine("Export   : L3/reports/${it.name}") }
        appendLine("Status   : ${if (report.allPassed) "PASS (NOTEBOOK DIFF VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage    : qaz-qe-pynb [audit | diff]")
    }
}
