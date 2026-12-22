package com.example.qaz.companion

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.model.IsolationTier
import java.io.File
import java.security.MessageDigest
import java.util.Locale

data class QazRagChunk(
    val chunkId: String,
    val tier: IsolationTier,
    val relativePath: String,
    val startLine: Int,
    val endLine: Int,
    val content: String,
    val sha256Prefix: String,
)

data class QazRagCitation(
    val tier: IsolationTier,
    val relativePath: String,
    val startLine: Int,
    val endLine: Int,
    val score: Int,
    val excerpt: String,
    val sha256Prefix: String,
) {
    val provenanceTag: String
        get() = "[L${tier.level}:${relativePath}:${startLine}-${endLine}]"
}

data class QazRagRetrievalResult(
    val query: String,
    val scannedFileCount: Int,
    val totalChunkCount: Int,
    val citations: List<QazRagCitation>,
    val groundedContextBlock: String,
)

/**
 * Qphase 16: Local Offline RAG Document Chunking & Provenance Citations.
 *
 * Indexes Tier 3/4 Markdown, Python, C++, JSON, and plain-text documents into bounded overlapping
 * line chunks so QAZ and Vera Bishop responses cite exact local filenames and 1-based line ranges
 * completely offline with zero fabricated citations.
 */
object QazOfflineRagEngine {

    private const val MAX_FILE_BYTES = 256L * 1024L
    private const val MAX_FILES_PER_TIER = 120
    private val RAG_EXTENSIONS = setOf("md", "py", "txt", "json", "cpp", "h", "hpp", "kt", "sh", "csv")
    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "are", "was", "were",
        "have", "has", "not", "but", "you", "your", "can", "how", "what", "why",
    )

    fun chunkLines(
        tier: IsolationTier,
        relativePath: String,
        lines: List<String>,
        chunkSizeLines: Int = 12,
        overlapLines: Int = 3,
    ): List<QazRagChunk> {
        if (lines.isEmpty()) return emptyList()
        val safeChunkSize = chunkSizeLines.coerceIn(4, 40)
        val safeStep = (safeChunkSize - overlapLines.coerceIn(0, safeChunkSize / 2)).coerceAtLeast(1)
        val chunks = mutableListOf<QazRagChunk>()
        var startIdx = 0
        var chunkIdx = 0
        while (startIdx < lines.size) {
            val endIdxExclusive = minOf(lines.size, startIdx + safeChunkSize)
            val slice = lines.subList(startIdx, endIdxExclusive).joinToString("\n").trim()
            if (slice.isNotEmpty()) {
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(slice.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                    .take(10)
                chunks += QazRagChunk(
                    chunkId = "L${tier.level}:$relativePath#$chunkIdx",
                    tier = tier,
                    relativePath = relativePath,
                    startLine = startIdx + 1,
                    endLine = endIdxExclusive,
                    content = slice,
                    sha256Prefix = digest,
                )
                chunkIdx++
            }
            if (endIdxExclusive >= lines.size) break
            startIdx += safeStep
        }
        return chunks
    }

    fun retrieveCitations(
        context: Context,
        query: String,
        tiers: List<IsolationTier> = listOf(
            IsolationTier.TIER_3_DEV_WORKFLOW,
            IsolationTier.TIER_4_PYTHON_STORAGE,
        ),
        selectedRelativePaths: Set<String>? = null,
        maxChunks: Int = 5,
    ): QazRagRetrievalResult {
        val cleanQuery = query.trim()
        val queryLower = cleanQuery.lowercase(Locale.US)
        val queryTokens = tokenize(queryLower)

        var scannedFiles = 0
        val allChunks = mutableListOf<QazRagChunk>()

        tiers.distinct().forEach { tier ->
            val root = QazTerminalHome.tierDir(context, tier)
            if (!root.isDirectory) return@forEach
            val files = collectRagFiles(root)
            files.forEach { file ->
                val rel = file.relativeTo(root).path.replace('\\', '/')
                if (selectedRelativePaths != null && rel !in selectedRelativePaths) return@forEach
                val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return@forEach
                scannedFiles++
                val lines = raw.replace("\r\n", "\n").split('\n')
                allChunks += chunkLines(tier, rel, lines)
            }
        }

        val scored = if (queryLower.isEmpty()) {
            emptyList()
        } else {
            allChunks.mapNotNull { chunk ->
                val bodyLower = chunk.content.lowercase(Locale.US)
                val pathLower = chunk.relativePath.lowercase(Locale.US)
                var score = 0
                if (bodyLower.contains(queryLower)) score += 120
                if (pathLower.contains(queryLower)) score += 35

                var matchedTokens = 0
                queryTokens.forEach { tok ->
                    if (bodyLower.contains(tok)) {
                        matchedTokens++
                        score += 22
                    }
                    if (pathLower.contains(tok)) {
                        score += 10
                    }
                }
                if (queryTokens.isNotEmpty() && matchedTokens == queryTokens.size) {
                    score += 30
                }
                if (score <= 0) return@mapNotNull null

                QazRagCitation(
                    tier = chunk.tier,
                    relativePath = chunk.relativePath,
                    startLine = chunk.startLine,
                    endLine = chunk.endLine,
                    score = score,
                    excerpt = chunk.content.replace('\n', ' ').replace(Regex("\\s+"), " ").take(180),
                    sha256Prefix = chunk.sha256Prefix,
                )
            }
                .sortedWith(compareByDescending<QazRagCitation> { it.score }.thenBy { it.tier.level }.thenBy { it.relativePath }.thenBy { it.startLine })
                .take(maxChunks.coerceIn(1, 20))
        }

        val groundedBlock = buildGroundedContextBlock(cleanQuery, scored)
        if (cleanQuery.isNotEmpty()) {
            QazSubsystemEventBus.publish(
                domain = QazEventDomain.COMPANION,
                action = "rag_retrieve",
                summary = "Offline RAG scanned $scannedFiles files (${allChunks.size} chunks) -> ${scored.size} citation(s) for '$cleanQuery'",
                outcome = "OK",
            )
        }
        return QazRagRetrievalResult(
            query = cleanQuery,
            scannedFileCount = scannedFiles,
            totalChunkCount = allChunks.size,
            citations = scored,
            groundedContextBlock = groundedBlock,
        )
    }

    fun buildGroundedContextBlock(
        query: String,
        citations: List<QazRagCitation>,
    ): String = buildString {
        appendLine("### QAZ OFFLINE RAG PROVENANCE CONTEXT (Qphase 16)")
        appendLine("Query: ${query.ifBlank { "(empty)" }}")
        if (citations.isEmpty()) {
            appendLine("Citations: NONE (no matching local Tier 3/4 document chunks found — do not fabricate sources).")
        } else {
            citations.forEachIndexed { idx, c ->
                appendLine("${idx + 1}. ${c.provenanceTag} (score=${c.score}, sha=${c.sha256Prefix})")
                appendLine("   ${c.excerpt}")
            }
        }
    }.trimEnd()

    fun formatCliReport(result: QazRagRetrievalResult): String = buildString {
        appendLine("=== QAZ LOCAL OFFLINE RAG ENGINE (Qphase 16 · Zero Cloud Calls) ===")
        appendLine("Query  : '${result.query}'")
        appendLine("Corpus : ${result.scannedFileCount} local file(s) · ${result.totalChunkCount} bounded line chunk(s)")
        appendLine("Hits   : ${result.citations.size}")
        if (result.citations.isEmpty()) {
            appendLine("  (No matching Tier 3/4 chunks — honest zero-citation result)")
        } else {
            result.citations.forEach { c ->
                appendLine("  • ${c.provenanceTag} [score=${c.score} · sha=${c.sha256Prefix}]")
                appendLine("    \"${c.excerpt}\"")
            }
        }
        append("Usage: qaz-rag <query> [L3|L4|ALL]")
    }

    private fun collectRagFiles(root: File): List<File> {
        val out = mutableListOf<File>()
        fun walk(dir: File) {
            if (out.size >= MAX_FILES_PER_TIER) return
            val children = dir.listFiles()?.sortedBy { it.name } ?: return
            for (child in children) {
                if (out.size >= MAX_FILES_PER_TIER) return
                if (child.name == ".qaz_trash" || child.name == "backups") continue
                if (child.isDirectory) {
                    walk(child)
                } else if (child.isFile && child.length() <= MAX_FILE_BYTES) {
                    if (child.extension.lowercase(Locale.US) in RAG_EXTENSIONS || child.name.startsWith("README")) {
                        out += child
                    }
                }
            }
        }
        walk(root)
        return out
    }

    private fun tokenize(text: String): List<String> =
        text.split(Regex("[^a-z0-9_]+"))
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .distinct()
}
