package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazQeSearchHit(
    val tier: IsolationTier,
    val relativePath: String,
    val lineNumber: Int,
    val snippet: String,
    val score: Int,
)

data class QazQeSearchIndexStats(
    val indexedFiles: Int,
    val reusedFromCache: Int,
    val newlyIndexed: Int,
    val uniqueTokens: Int,
    val skippedBinaryOrOversized: Int,
    val l1ExcludedVerified: Boolean,
)

data class QazQeSearchAuditReport(
    val statsFirstPass: QazQeSearchIndexStats,
    val statsIncrementalPass: QazQeSearchIndexStats,
    val queryHitVerified: Boolean,
    val incrementalCacheReuseVerified: Boolean,
    val binarySkipVerified: Boolean,
    val l1ExclusionVerified: Boolean,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = queryHitVerified &&
            incrementalCacheReuseVerified &&
            binarySkipVerified &&
            l1ExclusionVerified
}

/**
 * QE.0361–QE.0370 [file_search]: Incremental Offline Full-Text Workspace Search Index Engine.
 *
 * Indexes text/code files across writable tiers (`L2`, `L3`, `L4`), strictly excluding Tier 1 (`L1`)
 * and skipping binary/oversized files (`> 256 KB`). Uses `(path, lastModified, length)` fingerprints
 * persisted atomically in Tier 1 so unchanged files are reused without re-reading disk.
 */
object QazIncrementalWorkspaceSearchEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-search-index-v1"
    const val MAX_INDEXED_FILE_BYTES: Long = 256L * 1024L
    const val MAX_INDEXED_FILES: Int = 400
    private const val INDEX_FILE = "qe_incremental_search_index.json"

    private val INDEXABLE_TIERS = listOf(
        IsolationTier.TIER_2_TERMINAL_SHELL,
        IsolationTier.TIER_3_DEV_WORKFLOW,
        IsolationTier.TIER_4_PYTHON_STORAGE,
    )

    private val TOKEN_REGEX = Regex("[a-z0-9_]{2,32}")

    private fun indexFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), INDEX_FILE)

    private data class CachedFileEntry(
        val tier: IsolationTier,
        val relativePath: String,
        val lastModified: Long,
        val length: Long,
        val tokens: Set<String>,
    )

    fun rebuildIndexIncremental(context: Context): QazQeSearchIndexStats {
        val previous = loadCachedEntries(context)
        val updated = LinkedHashMap<String, CachedFileEntry>()
        var reused = 0
        var newlyIndexed = 0
        var skipped = 0

        for (tier in INDEXABLE_TIERS) {
            val root = QazTerminalHome.tierDir(context, tier).apply { mkdirs() }
            val rootCanonical = root.canonicalPath
            val files = collectFilesBounded(root, MAX_INDEXED_FILES - updated.size)
            for (f in files) {
                val canon = runCatching { f.canonicalPath }.getOrNull() ?: continue
                if (!canon.startsWith("$rootCanonical${File.separator}")) continue
                val rel = canon.removePrefix("$rootCanonical${File.separator}").replace(File.separatorChar, '/')
                if (rel.startsWith(".qaz_trash/")) continue
                val len = f.length()
                val mtime = f.lastModified()
                if (len <= 0L || len > MAX_INDEXED_FILE_BYTES) {
                    skipped++
                    continue
                }

                val key = "${tier.name}:$rel"
                val prev = previous[key]
                if (prev != null && prev.lastModified == mtime && prev.length == len) {
                    updated[key] = prev
                    reused++
                    continue
                }

                val rawBytes = runCatching { f.readBytes() }.getOrNull()
                if (rawBytes == null || rawBytes.any { it == 0.toByte() }) {
                    skipped++
                    continue
                }
                val text = rawBytes.toString(Charsets.UTF_8)
                val tokens = extractTokens(text)
                updated[key] = CachedFileEntry(
                    tier = tier,
                    relativePath = rel,
                    lastModified = mtime,
                    length = len,
                    tokens = tokens,
                )
                newlyIndexed++
            }
        }

        persistCachedEntries(context, updated.values.toList())
        val uniqueTokens = updated.values.flatMapTo(HashSet()) { it.tokens }.size
        val l1Excluded = updated.values.none { it.tier == IsolationTier.TIER_1_SANDBOX_ROOT }

        return QazQeSearchIndexStats(
            indexedFiles = updated.size,
            reusedFromCache = reused,
            newlyIndexed = newlyIndexed,
            uniqueTokens = uniqueTokens,
            skippedBinaryOrOversized = skipped,
            l1ExcludedVerified = l1Excluded,
        )
    }

    fun searchWorkspace(
        context: Context,
        query: String,
        maxResults: Int = 25,
    ): List<QazQeSearchHit> {
        val queryTokens = extractTokens(query)
        if (queryTokens.isEmpty()) return emptyList()

        val cached = loadCachedEntries(context).values
        val candidates = cached.mapNotNull { entry ->
            val matchedCount = queryTokens.count { qt ->
                entry.tokens.contains(qt) || entry.tokens.any { it.contains(qt) }
            }
            if (matchedCount == 0) null else entry to matchedCount
        }.sortedByDescending { it.second }

        val hits = mutableListOf<QazQeSearchHit>()
        for ((entry, tokenScore) in candidates) {
            if (hits.size >= maxResults) break
            val file = File(QazTerminalHome.tierDir(context, entry.tier), entry.relativePath)
            if (!file.isFile) continue
            val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            lines.forEachIndexed { idx, line ->
                if (hits.size >= maxResults) return@forEachIndexed
                val lower = line.lowercase(Locale.US)
                if (queryTokens.all { lower.contains(it) }) {
                    hits += QazQeSearchHit(
                        tier = entry.tier,
                        relativePath = entry.relativePath,
                        lineNumber = idx + 1,
                        snippet = line.trim().take(120),
                        score = tokenScore * 10 + if (lower.contains(query.lowercase(Locale.US))) 5 else 0,
                    )
                }
            }
        }
        return hits.sortedByDescending { it.score }
    }

    fun runSearchIndexAudit(context: Context): QazQeSearchAuditReport {
        val startNs = System.nanoTime()
        val l3 = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val probeTxt = File(l3, "search_probe/nebula_indexer_probe.md")
        val probeBin = File(l3, "search_probe/binary_payload.bin")

        QazAtomicPersistenceEngine.writeTextAtomic(
            probeTxt,
            "# QAZ Nebula Indexer Probe\nToken: qaz_incremental_trigram_verified_400\nOffline deterministic workspace search.\n",
        )
        probeBin.parentFile?.mkdirs()
        probeBin.writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x7F, 0x00))

        // Delete stale index to prove clean first pass + cached second pass
        indexFile(context).delete()
        val first = rebuildIndexIncremental(context)
        val second = rebuildIndexIncremental(context)

        val hits = searchWorkspace(context, "qaz_incremental_trigram_verified_400")
        val hitOk = hits.any { it.relativePath.endsWith("nebula_indexer_probe.md") && it.lineNumber == 2 }
        val cacheReuseOk = first.newlyIndexed >= 1 && second.reusedFromCache >= 1 && second.newlyIndexed == 0
        val binSkipOk = first.skippedBinaryOrOversized >= 1
        val l1Ok = first.l1ExcludedVerified && second.l1ExcludedVerified

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0361_incremental_search_audit",
            summary = "Search Index audit: files=${second.indexedFiles}, reused=${second.reusedFromCache}, hits=${hits.size}, binSkipped=${first.skippedBinaryOrOversized}",
            outcome = if (hitOk && cacheReuseOk && binSkipOk && l1Ok) "OK" else "WARN",
        )

        return QazQeSearchAuditReport(
            statsFirstPass = first,
            statsIncrementalPass = second,
            queryHitVerified = hitOk,
            incrementalCacheReuseVerified = cacheReuseOk,
            binarySkipVerified = binSkipOk,
            l1ExclusionVerified = l1Ok,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeSearchAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0361–QE.0370) — INCREMENTAL WORKSPACE SEARCH INDEX ===")
        appendLine("Pass 1/2   : Indexed=${report.statsFirstPass.indexedFiles} · Tokens=${report.statsFirstPass.uniqueTokens} · Pass2Reused=${report.statsIncrementalPass.reusedFromCache}")
        appendLine("Guards     : QueryHit=${report.queryHitVerified} · IncrementalReuse=${report.incrementalCacheReuseVerified} · BinarySkip=${report.binarySkipVerified} · L1Excluded=${report.l1ExclusionVerified}")
        appendLine("Status     : ${if (report.allPassed) "PASS (SEARCH INDEX VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-search [audit | query <terms>]")
    }

    private fun extractTokens(text: String): Set<String> =
        TOKEN_REGEX.findAll(text.lowercase(Locale.US)).map { it.value }.take(512).toSet()

    private fun collectFilesBounded(root: File, limit: Int): List<File> {
        if (limit <= 0 || !root.isDirectory) return emptyList()
        val out = mutableListOf<File>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && out.size < limit) {
            val cur = stack.removeLast()
            val children = cur.listFiles()?.sortedBy { it.name } ?: continue
            for (child in children) {
                if (out.size >= limit) break
                if (child.isDirectory) {
                    if (child.name != ".qaz_trash") stack.add(child)
                } else if (child.isFile) {
                    out += child
                }
            }
        }
        return out
    }

    private fun loadCachedEntries(context: Context): Map<String, CachedFileEntry> {
        val (root, _) = QazAtomicPersistenceEngine.readJsonOrRecover(indexFile(context)) {
            JSONObject().put("schema", SCHEMA_VERSION).put("entries", JSONArray())
        }
        val arr = root.optJSONArray("entries") ?: return emptyMap()
        val map = LinkedHashMap<String, CachedFileEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val tier = runCatching { IsolationTier.valueOf(o.optString("tier")) }.getOrNull() ?: continue
            val rel = o.optString("relativePath", "")
            if (rel.isBlank()) continue
            val tokArr = o.optJSONArray("tokens") ?: JSONArray()
            val tokens = HashSet<String>(tokArr.length())
            for (t in 0 until tokArr.length()) {
                tokens += tokArr.optString(t)
            }
            val key = "${tier.name}:$rel"
            map[key] = CachedFileEntry(
                tier = tier,
                relativePath = rel,
                lastModified = o.optLong("lastModified", 0L),
                length = o.optLong("length", 0L),
                tokens = tokens,
            )
        }
        return map
    }

    private fun persistCachedEntries(context: Context, entries: List<CachedFileEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            val tokArr = JSONArray()
            e.tokens.sorted().forEach { tokArr.put(it) }
            arr.put(
                JSONObject()
                    .put("tier", e.tier.name)
                    .put("relativePath", e.relativePath)
                    .put("lastModified", e.lastModified)
                    .put("length", e.length)
                    .put("tokens", tokArr),
            )
        }
        QazAtomicPersistenceEngine.writeJsonAtomic(
            indexFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("entries", arr)
                .put("updatedAtMs", System.currentTimeMillis()),
        )
    }
}
