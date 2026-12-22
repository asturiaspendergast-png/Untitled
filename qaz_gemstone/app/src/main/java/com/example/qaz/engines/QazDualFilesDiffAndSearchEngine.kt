package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import java.io.File
import java.util.Locale

enum class QazDiffRowKind {
    UNCHANGED,
    ADDED,
    REMOVED,
    MODIFIED,
}

data class QazSideBySideDiffRow(
    val leftLineNum: Int?,
    val leftText: String,
    val rightLineNum: Int?,
    val rightText: String,
    val kind: QazDiffRowKind,
)

data class QazFileDiffResult(
    val leftLabel: String,
    val rightLabel: String,
    val addedCount: Int,
    val removedCount: Int,
    val modifiedCount: Int,
    val unchangedCount: Int,
    val unifiedDiff: String,
    val sideBySideRows: List<QazSideBySideDiffRow>,
)

data class QazTierSearchMatch(
    val tier: IsolationTier,
    val relativePath: String,
    val oneBasedLine: Int,
    val snippet: String,
    val score: Int,
)

data class QazTierSearchIndexStats(
    val indexedFileCount: Int,
    val indexedLineCount: Int,
    val uniqueTokenCount: Int,
    val tiersScanned: List<IsolationTier>,
)

/**
 * Qphase 12 & Qphase 13:
 * - Qphase 12: DualFiles Visual Side-by-Side & Unified Diff Viewer + `.diff` patch export to Tier 3.
 * - Qphase 13: Tier-Scoped Offline Full-Text Search Indexer across Tier 2/3/4 text/code files.
 */
object QazDualFilesDiffAndSearchEngine {

    private const val MAX_LCS_LINES = 600
    private const val MAX_INDEXED_FILE_BYTES = 512L * 1024L
    private const val MAX_INDEXED_FILES_PER_TIER = 250

    private val INDEXABLE_EXTENSIONS = setOf(
        "md", "py", "cpp", "c", "h", "hpp", "json", "txt", "sh", "kt", "kts",
        "toml", "csv", "xml", "diff", "patch", "yaml", "yml", "ini", "cfg", "properties",
    )

    private sealed class DiffOp {
        data class Equal(val leftIdx: Int, val rightIdx: Int, val line: String) : DiffOp()
        data class Delete(val leftIdx: Int, val line: String) : DiffOp()
        data class Insert(val rightIdx: Int, val line: String) : DiffOp()
    }

    // --- Qphase 12: Side-by-Side & Unified Diff Viewer ---

    fun computeFileDiff(
        leftLabel: String,
        leftText: String,
        rightLabel: String,
        rightText: String,
    ): QazFileDiffResult {
        val leftLines = splitNormalizedLines(leftText)
        val rightLines = splitNormalizedLines(rightText)

        val ops = if (leftLines.size <= MAX_LCS_LINES && rightLines.size <= MAX_LCS_LINES) {
            computeLcsOps(leftLines, rightLines)
        } else {
            computeLinewiseFallbackOps(leftLines, rightLines)
        }

        // Build side-by-side paired rows (pairing contiguous delete + insert chunks as MODIFIED)
        val rows = mutableListOf<QazSideBySideDiffRow>()
        var added = 0
        var removed = 0
        var modified = 0
        var unchanged = 0

        var idx = 0
        while (idx < ops.size) {
            when (val op = ops[idx]) {
                is DiffOp.Equal -> {
                    rows += QazSideBySideDiffRow(
                        leftLineNum = op.leftIdx + 1,
                        leftText = op.line,
                        rightLineNum = op.rightIdx + 1,
                        rightText = op.line,
                        kind = QazDiffRowKind.UNCHANGED,
                    )
                    unchanged++
                    idx++
                }
                else -> {
                    val deletes = mutableListOf<DiffOp.Delete>()
                    val inserts = mutableListOf<DiffOp.Insert>()
                    while (idx < ops.size && ops[idx] !is DiffOp.Equal) {
                        when (val inner = ops[idx]) {
                            is DiffOp.Delete -> deletes += inner
                            is DiffOp.Insert -> inserts += inner
                            is DiffOp.Equal -> Unit
                        }
                        idx++
                    }
                    val paired = minOf(deletes.size, inserts.size)
                    for (p in 0 until paired) {
                        rows += QazSideBySideDiffRow(
                            leftLineNum = deletes[p].leftIdx + 1,
                            leftText = deletes[p].line,
                            rightLineNum = inserts[p].rightIdx + 1,
                            rightText = inserts[p].line,
                            kind = QazDiffRowKind.MODIFIED,
                        )
                        modified++
                    }
                    for (d in paired until deletes.size) {
                        rows += QazSideBySideDiffRow(
                            leftLineNum = deletes[d].leftIdx + 1,
                            leftText = deletes[d].line,
                            rightLineNum = null,
                            rightText = "",
                            kind = QazDiffRowKind.REMOVED,
                        )
                        removed++
                    }
                    for (a in paired until inserts.size) {
                        rows += QazSideBySideDiffRow(
                            leftLineNum = null,
                            leftText = "",
                            rightLineNum = inserts[a].rightIdx + 1,
                            rightText = inserts[a].line,
                            kind = QazDiffRowKind.ADDED,
                        )
                        added++
                    }
                }
            }
        }

        val unified = buildString {
            appendLine("--- a/$leftLabel")
            appendLine("+++ b/$rightLabel")
            appendLine("@@ -1,${leftLines.size} +1,${rightLines.size} @@")
            ops.forEach { op ->
                when (op) {
                    is DiffOp.Equal -> appendLine(" ${op.line}")
                    is DiffOp.Delete -> appendLine("-${op.line}")
                    is DiffOp.Insert -> appendLine("+${op.line}")
                }
            }
        }.trimEnd()

        return QazFileDiffResult(
            leftLabel = leftLabel,
            rightLabel = rightLabel,
            addedCount = added,
            removedCount = removed,
            modifiedCount = modified,
            unchangedCount = unchanged,
            unifiedDiff = unified,
            sideBySideRows = rows,
        )
    }

    fun exportDiffPatch(
        context: Context,
        diffResult: QazFileDiffResult,
        customName: String? = null,
    ): File {
        val patchesDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "patches")
        patchesDir.mkdirs()
        val slug = (customName?.takeIf { it.isNotBlank() }
            ?: "${diffResult.leftLabel.substringAfterLast('/')}_vs_${diffResult.rightLabel.substringAfterLast('/')}")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(56)
        val fileName = if (slug.endsWith(".diff")) slug else "${slug}_${System.currentTimeMillis() % 100000}.diff"
        val out = File(patchesDir, fileName)
        val tmp = File(patchesDir, ".$fileName.tmp_${System.nanoTime()}")
        tmp.writeText(diffResult.unifiedDiff + "\n", Charsets.UTF_8)
        if (out.exists()) out.delete()
        if (!tmp.renameTo(out)) {
            tmp.copyTo(out, overwrite = true)
            tmp.delete()
        }
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "diff_export",
            summary = "Exported patch L3/patches/${out.name} (+${diffResult.addedCount} -${diffResult.removedCount} ~${diffResult.modifiedCount})",
            outcome = "OK",
        )
        return out
    }

    // --- Qphase 13: Tier-Scoped Full-Text Search Indexer ---

    fun indexAndSearchTiers(
        context: Context,
        query: String,
        tiers: List<IsolationTier> = listOf(
            IsolationTier.TIER_2_TERMINAL_SHELL,
            IsolationTier.TIER_3_DEV_WORKFLOW,
            IsolationTier.TIER_4_PYTHON_STORAGE,
        ),
        maxResults: Int = 50,
    ): Pair<QazTierSearchIndexStats, List<QazTierSearchMatch>> {
        val normalizedQuery = query.trim().lowercase(Locale.US)
        val queryTokens = tokenize(normalizedQuery)
        val queryTrigrams = trigrams(normalizedQuery)

        val uniqueTokens = HashSet<String>()
        var fileCount = 0
        var lineCount = 0
        val matches = mutableListOf<QazTierSearchMatch>()

        tiers.distinct().forEach { tier ->
            val root = QazTerminalHome.tierDir(context, tier)
            if (!root.isDirectory) return@forEach
            val files = collectIndexableFiles(root)
            files.forEach { file ->
                fileCount++
                val relPath = file.relativeTo(root).path.replace('\\', '/')
                val relLower = relPath.lowercase(Locale.US)
                val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return@forEach
                val lines = raw.replace("\r\n", "\n").split('\n')
                lineCount += lines.size

                var fileHits = 0
                lines.forEachIndexed { idx, line ->
                    val lower = line.lowercase(Locale.US)
                    tokenize(lower).forEach { tok ->
                        if (uniqueTokens.size < 20_000) uniqueTokens += tok
                    }
                    if (normalizedQuery.isEmpty() || fileHits >= 4) return@forEachIndexed

                    var score = 0
                    if (lower.contains(normalizedQuery)) {
                        score += 100
                    } else if (queryTokens.isNotEmpty() && queryTokens.all { lower.contains(it) }) {
                        score += 70
                    } else if (queryTrigrams.size >= 2) {
                        val lineTri = trigrams(lower)
                        val overlap = queryTrigrams.count { it in lineTri }
                        if (overlap * 100 / queryTrigrams.size >= 75) {
                            score += 40 + overlap
                        }
                    }

                    if (score > 0) {
                        if (relLower.contains(normalizedQuery)) score += 20
                        fileHits++
                        matches += QazTierSearchMatch(
                            tier = tier,
                            relativePath = relPath,
                            oneBasedLine = idx + 1,
                            snippet = line.trim().take(120),
                            score = score,
                        )
                    }
                }

                // Path-only hit when no line content matched
                if (normalizedQuery.isNotEmpty() && fileHits == 0 && relLower.contains(normalizedQuery)) {
                    matches += QazTierSearchMatch(
                        tier = tier,
                        relativePath = relPath,
                        oneBasedLine = 1,
                        snippet = "[Filename match] $relPath",
                        score = 55,
                    )
                }
            }
        }

        val sorted = matches
            .sortedWith(compareByDescending<QazTierSearchMatch> { it.score }.thenBy { it.tier.level }.thenBy { it.relativePath }.thenBy { it.oneBasedLine })
            .take(maxResults.coerceIn(1, 200))

        val stats = QazTierSearchIndexStats(
            indexedFileCount = fileCount,
            indexedLineCount = lineCount,
            uniqueTokenCount = uniqueTokens.size,
            tiersScanned = tiers.distinct(),
        )
        if (normalizedQuery.isNotEmpty()) {
            QazSubsystemEventBus.publish(
                domain = QazEventDomain.TERMINAL,
                action = "tier_search",
                summary = "Indexed ${stats.indexedFileCount} files across ${tiers.joinToString(",") { "L${it.level}" }}; ${sorted.size} hit(s) for '$normalizedQuery'",
                outcome = "OK",
            )
        }
        return stats to sorted
    }

    fun formatSearchReport(
        query: String,
        stats: QazTierSearchIndexStats,
        matches: List<QazTierSearchMatch>,
    ): String = buildString {
        val tiersStr = stats.tiersScanned.joinToString("/") { "L${it.level}" }
        appendLine("=== QAZ TIER-SCOPED FULL-TEXT SEARCH (Qphase 13 · $tiersStr) ===")
        appendLine("Query  : '$query' · Indexed ${stats.indexedFileCount} files (${stats.indexedLineCount} lines · ${stats.uniqueTokenCount} unique tokens)")
        appendLine("Matches: ${matches.size}")
        if (matches.isEmpty()) {
            appendLine("  (No matches found in $tiersStr)")
        } else {
            matches.take(30).forEach { m ->
                appendLine("  [L${m.tier.level}] ${m.relativePath}:${m.oneBasedLine}  │ ${m.snippet}")
            }
        }
        append("Usage: qaz-search <query> [L2|L3|L4|ALL]")
    }

    private fun collectIndexableFiles(root: File): List<File> {
        val out = mutableListOf<File>()
        fun walk(dir: File) {
            if (out.size >= MAX_INDEXED_FILES_PER_TIER) return
            val children = dir.listFiles()?.sortedBy { it.name } ?: return
            for (child in children) {
                if (out.size >= MAX_INDEXED_FILES_PER_TIER) return
                if (child.name == ".qaz_trash" || child.name == "backups") continue
                if (child.isDirectory) {
                    walk(child)
                } else if (child.isFile && child.length() <= MAX_INDEXED_FILE_BYTES) {
                    val ext = child.extension.lowercase(Locale.US)
                    if (ext in INDEXABLE_EXTENSIONS || child.name.startsWith("README")) {
                        out += child
                    }
                }
            }
        }
        walk(root)
        return out
    }

    private fun tokenize(text: String): List<String> =
        text.split(Regex("[^a-z0-9_]+")).filter { it.length >= 2 }

    private fun trigrams(text: String): Set<String> {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.length < 3) return emptySet()
        val set = HashSet<String>(clean.length)
        for (i in 0..clean.length - 3) {
            set += clean.substring(i, i + 3)
        }
        return set
    }

    private fun splitNormalizedLines(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        return text.replace("\r\n", "\n").split('\n')
    }

    private fun computeLcsOps(a: List<String>, b: List<String>): List<DiffOp> {
        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }
        val ops = mutableListOf<DiffOp>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                a[i] == b[j] -> {
                    ops += DiffOp.Equal(i, j, a[i])
                    i++; j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    ops += DiffOp.Delete(i, a[i])
                    i++
                }
                else -> {
                    ops += DiffOp.Insert(j, b[j])
                    j++
                }
            }
        }
        while (i < n) {
            ops += DiffOp.Delete(i, a[i]); i++
        }
        while (j < m) {
            ops += DiffOp.Insert(j, b[j]); j++
        }
        return ops
    }

    private fun computeLinewiseFallbackOps(a: List<String>, b: List<String>): List<DiffOp> {
        val ops = mutableListOf<DiffOp>()
        val maxLen = maxOf(a.size, b.size)
        for (k in 0 until maxLen) {
            val left = a.getOrNull(k)
            val right = b.getOrNull(k)
            when {
                left != null && right != null && left == right -> ops += DiffOp.Equal(k, k, left)
                left != null && right != null -> {
                    ops += DiffOp.Delete(k, left)
                    ops += DiffOp.Insert(k, right)
                }
                left != null -> ops += DiffOp.Delete(k, left)
                right != null -> ops += DiffOp.Insert(k, right)
            }
        }
        return ops
    }
}
