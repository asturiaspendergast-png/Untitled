package com.example.qaz.engines

import com.example.qaz.model.IsolationTier

data class QazRagDocumentChunk(
    val chunkId: String,
    val tier: IsolationTier,
    val relativePath: String,
    val startLine: Int,
    val endLine: Int,
    val content: String,
) {
    val citationLabel: String
        get() = "L${tier.level}:$relativePath:$startLine-$endLine"
}

data class QazRagSearchHit(
    val chunk: QazRagDocumentChunk,
    val score: Double,
    val matchedTerms: List<String>,
)

data class QazOfflineRagAuditReport(
    val schemaVersion: String,
    val chunkCount: Int,
    val topCitation: String,
    val lineRangeCitationVerified: Boolean,
    val l1SandboxBlocked: Boolean,
    val traversalBlocked: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0471–QE.0480 [local_rag]: Offline RAG Document Chunking & File-Line Citations Engine.
 *
 * Splits Tier 2–4 local files into overlapping line-numbered chunks with deterministic lexical
 * retrieval and strict `L<tier>:<path>:<start>-<end>` provenance citations while blocking L1 & traversal.
 */
object QazOfflineRagCitationEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-local-rag-v1"
    private val TOKEN_REGEX = Regex("[a-z0-9_]+")

    fun chunkDocument(
        tier: IsolationTier,
        relativePath: String,
        content: String,
        windowLines: Int = 8,
        strideLines: Int = 5,
    ): Result<List<QazRagDocumentChunk>> {
        if (tier == IsolationTier.TIER_1_SANDBOX_ROOT) {
            return Result.failure(SecurityException("Tier 1 sandbox root is excluded from RAG indexing"))
        }
        if (relativePath.isBlank() || relativePath.contains("..") || relativePath.startsWith("/")) {
            return Result.failure(SecurityException("Path traversal or absolute path blocked: $relativePath"))
        }
        val safeWindow = windowLines.coerceIn(2, 64)
        val safeStride = strideLines.coerceIn(1, safeWindow)
        val lines = content.replace("\r\n", "\n").split('\n')
        if (lines.isEmpty()) return Result.success(emptyList())

        val chunks = mutableListOf<QazRagDocumentChunk>()
        var idx = 0
        var chunkSeq = 0
        while (idx < lines.size) {
            val endExclusive = (idx + safeWindow).coerceAtMost(lines.size)
            val slice = lines.subList(idx, endExclusive).joinToString("\n").trim()
            if (slice.isNotEmpty()) {
                chunkSeq += 1
                chunks += QazRagDocumentChunk(
                    chunkId = "${tier.level}_${relativePath}_$chunkSeq",
                    tier = tier,
                    relativePath = relativePath,
                    startLine = idx + 1,
                    endLine = endExclusive,
                    content = slice,
                )
            }
            if (endExclusive >= lines.size) break
            idx += safeStride
        }
        return Result.success(chunks)
    }

    fun retrieveTopHits(
        chunks: List<QazRagDocumentChunk>,
        query: String,
        limit: Int = 4,
    ): List<QazRagSearchHit> {
        val queryTerms = TOKEN_REGEX.findAll(query.lowercase()).map { it.value }.filter { it.length >= 2 }.toSet()
        if (queryTerms.isEmpty() || chunks.isEmpty()) return emptyList()

        return chunks.mapNotNull { chunk ->
            val docTokens = TOKEN_REGEX.findAll(chunk.content.lowercase()).map { it.value }.toList()
            if (docTokens.isEmpty()) return@mapNotNull null
            val matched = mutableListOf<String>()
            var rawHits = 0
            queryTerms.forEach { qt ->
                val count = docTokens.count { it == qt }
                if (count > 0) {
                    matched += qt
                    rawHits += count
                }
            }
            if (matched.isEmpty()) return@mapNotNull null
            val coverage = matched.size.toDouble() / queryTerms.size.toDouble()
            val tfScore = rawHits.toDouble() / (docTokens.size.toDouble() + 8.0)
            QazRagSearchHit(
                chunk = chunk,
                score = (coverage * 2.0) + tfScore,
                matchedTerms = matched.sorted(),
            )
        }.sortedWith(compareByDescending<QazRagSearchHit> { it.score }.thenBy { it.chunk.citationLabel })
            .take(limit.coerceIn(1, 20))
    }

    fun runOfflineRagAudit(): QazOfflineRagAuditReport {
        val started = System.nanoTime()
        val l1Blocked = chunkDocument(IsolationTier.TIER_1_SANDBOX_ROOT, "secrets.json", "token=abc").isFailure
        val traversalBlocked = chunkDocument(IsolationTier.TIER_3_DEV_WORKFLOW, "../../etc/passwd", "root:x:0:0").isFailure

        val sampleDoc = """
            # QAZ Gemstone Architecture Notes
            Line 2: Tier 1 is the read-mostly sandbox root.
            Line 3: Tier 2 runs the rootless terminal shell workspace.
            Line 4: Tier 3 stores developer workflows and Vim buffers.
            Line 5: Tier 4 stores Python notebooks and offline GGUF models.
            Line 6: Offline RAG cites exact file and line ranges.
            Line 7: Zero cloud LLM calls are permitted in offline mode.
            Line 8: AES-256-GCM secures local encrypted workspace backups.
        """.trimIndent()

        val chunks = chunkDocument(IsolationTier.TIER_3_DEV_WORKFLOW, "notes/ARCHITECTURE.md", sampleDoc, windowLines = 4, strideLines = 3)
            .getOrDefault(emptyList())
        val hits = retrieveTopHits(chunks, "offline GGUF models citations", limit = 2)
        val top = hits.firstOrNull()
        val citationOk = top != null &&
            top.chunk.citationLabel.startsWith("L3:notes/ARCHITECTURE.md:") &&
            top.chunk.startLine >= 1 &&
            top.chunk.endLine >= top.chunk.startLine

        val passed = l1Blocked && traversalBlocked && chunks.size >= 2 && citationOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazOfflineRagAuditReport(
            schemaVersion = SCHEMA_VERSION,
            chunkCount = chunks.size,
            topCitation = top?.chunk?.citationLabel ?: "none",
            lineRangeCitationVerified = citationOk,
            l1SandboxBlocked = l1Blocked,
            traversalBlocked = traversalBlocked,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazOfflineRagAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 5 (QE.0471–QE.0480) — OFFLINE RAG & FILE-LINE CITATIONS ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (RAG CITATIONS & GUARDS VERIFIED)" else "FAIL"}")
        appendLine("Index     : chunks=${report.chunkCount} · topCitation=${report.topCitation} · citationOk=${report.lineRangeCitationVerified}")
        appendLine("Guards    : l1SandboxBlocked=${report.l1SandboxBlocked} · traversalBlocked=${report.traversalBlocked}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-ragidx [audit]")
    }
}
