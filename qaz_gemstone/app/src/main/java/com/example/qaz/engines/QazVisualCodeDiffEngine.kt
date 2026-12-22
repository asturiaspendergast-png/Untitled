package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File
import kotlin.math.max

enum class QazQeDiffOp(val prefix: String) {
    EQUAL(" "),
    ADDED("+"),
    REMOVED("-"),
}

data class QazQeDiffLine(
    val op: QazQeDiffOp,
    val leftLineNumber: Int?,
    val rightLineNumber: Int?,
    val text: String,
)

data class QazQeSideBySideRow(
    val leftLineNumber: Int?,
    val leftText: String,
    val rightLineNumber: Int?,
    val rightText: String,
    val status: String,
)

data class QazQeDiffResult(
    val allowed: Boolean,
    val blockReason: String?,
    val addedLines: Int,
    val removedLines: Int,
    val unchangedLines: Int,
    val unifiedPatch: String,
    val sideBySideRows: List<QazQeSideBySideRow>,
    val patchSha256: String,
)

data class QazQeDiffAuditReport(
    val identicalZeroDiffVerified: Boolean,
    val unifiedAndSideBySideVerified: Boolean,
    val binaryGuardVerified: Boolean,
    val exportedPatchRelativePath: String,
    val patchSha256: String,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = identicalZeroDiffVerified &&
            unifiedAndSideBySideVerified &&
            binaryGuardVerified &&
            patchSha256.length == 64
}

/**
 * QE.0351–QE.0360 [file_diff]: Visual Unified & Side-by-Side Text/Code Diffing Engine.
 *
 * Computes deterministic LCS line diffs, emits both standard unified `.diff` patches and aligned
 * side-by-side rows, rejects NUL-byte binary payloads and oversized line counts, and exports
 * checksummed patch files into Tier 3 (`L3/patches/`).
 */
object QazVisualCodeDiffEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-visual-diff-v1"
    const val MAX_DIFF_LINES: Int = 2000
    const val EXPORT_PATCH_RELATIVE_PATH: String = "patches/qe_visual_diff_audit.diff"
    private const val AUDIT_FILE = "qe_visual_code_diff_audit.json"

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun computeDiff(
        leftLabel: String,
        rightLabel: String,
        leftContent: String,
        rightContent: String,
    ): QazQeDiffResult {
        if (leftContent.indexOf('\u0000') >= 0 || rightContent.indexOf('\u0000') >= 0) {
            return QazQeDiffResult(
                allowed = false,
                blockReason = "Binary NUL-byte payload rejected by text diff engine",
                addedLines = 0,
                removedLines = 0,
                unchangedLines = 0,
                unifiedPatch = "",
                sideBySideRows = emptyList(),
                patchSha256 = "",
            )
        }
        val leftLines = if (leftContent.isEmpty()) emptyList() else leftContent.replace("\r\n", "\n").split('\n')
        val rightLines = if (rightContent.isEmpty()) emptyList() else rightContent.replace("\r\n", "\n").split('\n')
        if (leftLines.size > MAX_DIFF_LINES || rightLines.size > MAX_DIFF_LINES) {
            return QazQeDiffResult(
                allowed = false,
                blockReason = "Line count exceeds cap ($MAX_DIFF_LINES lines per side)",
                addedLines = 0,
                removedLines = 0,
                unchangedLines = 0,
                unifiedPatch = "",
                sideBySideRows = emptyList(),
                patchSha256 = "",
            )
        }

        val ops = buildLcsDiffLines(leftLines, rightLines)
        val added = ops.count { it.op == QazQeDiffOp.ADDED }
        val removed = ops.count { it.op == QazQeDiffOp.REMOVED }
        val unchanged = ops.count { it.op == QazQeDiffOp.EQUAL }

        val unified = buildString {
            appendLine("--- $leftLabel")
            appendLine("+++ $rightLabel")
            if (added > 0 || removed > 0) {
                appendLine("@@ -1,${leftLines.size} +1,${rightLines.size} @@")
                ops.forEach { line ->
                    appendLine("${line.op.prefix}${line.text}")
                }
            }
        }

        val sideBySide = buildSideBySide(ops)
        val sha = QazAtomicPersistenceEngine.sha256Hex(unified.toByteArray(Charsets.UTF_8))

        return QazQeDiffResult(
            allowed = true,
            blockReason = null,
            addedLines = added,
            removedLines = removed,
            unchangedLines = unchanged,
            unifiedPatch = unified,
            sideBySideRows = sideBySide,
            patchSha256 = sha,
        )
    }

    private fun buildLcsDiffLines(a: List<String>, b: List<String>): List<QazQeDiffLine> {
        val m = a.size
        val n = b.size
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in m - 1 downTo 0) {
            for (j in n - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    max(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }
        val out = mutableListOf<QazQeDiffLine>()
        var i = 0
        var j = 0
        while (i < m && j < n) {
            when {
                a[i] == b[j] -> {
                    out += QazQeDiffLine(QazQeDiffOp.EQUAL, i + 1, j + 1, a[i])
                    i++
                    j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    out += QazQeDiffLine(QazQeDiffOp.REMOVED, i + 1, null, a[i])
                    i++
                }
                else -> {
                    out += QazQeDiffLine(QazQeDiffOp.ADDED, null, j + 1, b[j])
                    j++
                }
            }
        }
        while (i < m) {
            out += QazQeDiffLine(QazQeDiffOp.REMOVED, i + 1, null, a[i])
            i++
        }
        while (j < n) {
            out += QazQeDiffLine(QazQeDiffOp.ADDED, null, j + 1, b[j])
            j++
        }
        return out
    }

    private fun buildSideBySide(ops: List<QazQeDiffLine>): List<QazQeSideBySideRow> {
        val rows = mutableListOf<QazQeSideBySideRow>()
        var idx = 0
        while (idx < ops.size) {
            val cur = ops[idx]
            if (cur.op == QazQeDiffOp.EQUAL) {
                rows += QazQeSideBySideRow(cur.leftLineNumber, cur.text, cur.rightLineNumber, cur.text, "EQUAL")
                idx++
            } else {
                val removedRun = mutableListOf<QazQeDiffLine>()
                val addedRun = mutableListOf<QazQeDiffLine>()
                while (idx < ops.size && ops[idx].op != QazQeDiffOp.EQUAL) {
                    if (ops[idx].op == QazQeDiffOp.REMOVED) removedRun += ops[idx] else addedRun += ops[idx]
                    idx++
                }
                val pairCount = max(removedRun.size, addedRun.size)
                for (k in 0 until pairCount) {
                    val l = removedRun.getOrNull(k)
                    val r = addedRun.getOrNull(k)
                    val status = when {
                        l != null && r != null -> "MODIFIED"
                        l != null -> "REMOVED"
                        else -> "ADDED"
                    }
                    rows += QazQeSideBySideRow(
                        leftLineNumber = l?.leftLineNumber,
                        leftText = l?.text.orEmpty(),
                        rightLineNumber = r?.rightLineNumber,
                        rightText = r?.text.orEmpty(),
                        status = status,
                    )
                }
            }
        }
        return rows
    }

    fun runVisualDiffAudit(context: Context): QazQeDiffAuditReport {
        val startNs = System.nanoTime()

        val same = computeDiff("a.kt", "a.kt", "val x = 1\nval y = 2", "val x = 1\nval y = 2")
        val sameOk = same.allowed && same.addedLines == 0 && same.removedLines == 0 && same.unchangedLines == 2

        val leftCode = """
            package qaz.demo
            fun compute(a: Int): Int {
                val factor = 2
                return a * factor
            }
        """.trimIndent()
        val rightCode = """
            package qaz.demo
            fun compute(a: Int, bias: Int = 1): Int {
                val factor = 3
                return (a * factor) + bias
            }
        """.trimIndent()
        val diff = computeDiff("a/compute.kt", "b/compute.kt", leftCode, rightCode)
        val diffOk = diff.allowed &&
            diff.addedLines == 3 &&
            diff.removedLines == 3 &&
            diff.unifiedPatch.contains("@@ -1,5 +1,5 @@") &&
            diff.sideBySideRows.any { it.status == "MODIFIED" } &&
            diff.sideBySideRows.any { it.status == "EQUAL" }

        val binBlocked = !computeDiff("a.bin", "b.bin", "abc\u0000def", "abc").allowed

        val patchFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), EXPORT_PATCH_RELATIVE_PATH)
        QazAtomicPersistenceEngine.writeTextAtomic(patchFile, diff.unifiedPatch)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("identicalZeroDiffVerified", sameOk)
                .put("unifiedAndSideBySideVerified", diffOk)
                .put("binaryGuardVerified", binBlocked)
                .put("exportedPatch", EXPORT_PATCH_RELATIVE_PATH)
                .put("patchSha256", diff.patchSha256)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0351_visual_diff_audit",
            summary = "Visual Diff audit: same=$sameOk, diff=$diffOk, binGuard=$binBlocked, sha=${diff.patchSha256.take(12)}",
            outcome = if (sameOk && diffOk && binBlocked) "OK" else "WARN",
        )

        return QazQeDiffAuditReport(
            identicalZeroDiffVerified = sameOk,
            unifiedAndSideBySideVerified = diffOk,
            binaryGuardVerified = binBlocked,
            exportedPatchRelativePath = EXPORT_PATCH_RELATIVE_PATH,
            patchSha256 = diff.patchSha256,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeDiffAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0351–QE.0360) — VISUAL UNIFIED & SIDE-BY-SIDE DIFF ===")
        appendLine("Checks     : ZeroDiffIdentical=${report.identicalZeroDiffVerified} · Unified+SideBySide=${report.unifiedAndSideBySideVerified} · BinaryNulGuard=${report.binaryGuardVerified}")
        appendLine("Export     : L3/${report.exportedPatchRelativePath} (sha=${report.patchSha256.take(12)}…)")
        appendLine("Status     : ${if (report.allPassed) "PASS (VISUAL DIFF VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-diff [audit]")
    }
}
