package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class QazHashChainBlock(
    val blockIndex: Int,
    val timestampEpochMs: Long,
    val tierLevel: Int,
    val prevBlockHash: String,
    val fileCount: Int,
    val fileDigests: Map<String, String>,
    val blockHash: String,
)

data class QazFimVerificationReport(
    val chainIntact: Boolean,
    val blockCount: Int,
    val addedFiles: List<String>,
    val modifiedFiles: List<String>,
    val removedFiles: List<String>,
    val diagnostics: List<String>,
) {
    val hasDrift: Boolean
        get() = !chainIntact || addedFiles.isNotEmpty() || modifiedFiles.isNotEmpty() || removedFiles.isNotEmpty()
}

/**
 * Qphase 35: SecDev Offline File Integrity Monitor & Tamper-Evident SHA-256 Hash Chain Ledger.
 *
 * Seals workspace directories into linked SHA-256 chain blocks stored atomically in Tier 1,
 * detecting both file drift (added/modified/removed) and historical ledger tampering.
 */
object QazSecDevHashChainEngine {

    private const val STORE_REL_PATH = "secdev/integrity_hash_chain.json"
    private const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    fun sealDirectorySnapshot(
        context: Context,
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    ): QazHashChainBlock {
        val existing = loadChain(context)
        val prevHash = existing.lastOrNull()?.blockHash ?: GENESIS_HASH
        val digests = computeTierDigests(context, tier)
        val now = System.currentTimeMillis()
        val index = existing.size
        val blockHash = computeBlockHash(index, now, tier.level, prevHash, digests)

        val block = QazHashChainBlock(
            blockIndex = index,
            timestampEpochMs = now,
            tierLevel = tier.level,
            prevBlockHash = prevHash,
            fileCount = digests.size,
            fileDigests = digests,
            blockHash = blockHash,
        )
        saveChain(context, existing + block)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "secdev_fim_seal",
            summary = "Sealed FIM hash chain block #$index (L${tier.level}, ${digests.size} files, sha=${blockHash.take(12)}…)",
            outcome = "OK",
        )
        return block
    }

    fun verifyAgainstLatestBlock(
        context: Context,
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    ): QazFimVerificationReport {
        val chain = loadChain(context)
        val diagnostics = mutableListOf<String>()
        var chainIntact = true

        // 1. Verify full chain cryptographic link continuity
        var expectedPrev = GENESIS_HASH
        chain.forEachIndexed { idx, block ->
            if (block.blockIndex != idx) {
                chainIntact = false
                diagnostics += "Block index discontinuity at #$idx (found ${block.blockIndex})"
            }
            if (block.prevBlockHash != expectedPrev) {
                chainIntact = false
                diagnostics += "Broken prevBlockHash link at block #$idx"
            }
            val recomputed = computeBlockHash(
                block.blockIndex,
                block.timestampEpochMs,
                block.tierLevel,
                block.prevBlockHash,
                block.fileDigests,
            )
            if (recomputed != block.blockHash) {
                chainIntact = false
                diagnostics += "Tampered block hash at block #$idx"
            }
            expectedPrev = block.blockHash
        }

        val latestForTier = chain.lastOrNull { it.tierLevel == tier.level }
        if (latestForTier == null) {
            return QazFimVerificationReport(
                chainIntact = chainIntact,
                blockCount = chain.size,
                addedFiles = emptyList(),
                modifiedFiles = emptyList(),
                removedFiles = emptyList(),
                diagnostics = diagnostics + "No baseline block sealed yet for L${tier.level}.",
            )
        }

        val current = computeTierDigests(context, tier)
        val baseline = latestForTier.fileDigests
        val added = current.keys.filter { it !in baseline }.sorted()
        val removed = baseline.keys.filter { it !in current }.sorted()
        val modified = current.keys.filter { it in baseline && current[it] != baseline[it] }.sorted()

        return QazFimVerificationReport(
            chainIntact = chainIntact,
            blockCount = chain.size,
            addedFiles = added,
            modifiedFiles = modified,
            removedFiles = removed,
            diagnostics = diagnostics,
        )
    }

    fun loadChain(context: Context): List<QazHashChainBlock> {
        val file = storeFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dObj = o.optJSONObject("fileDigests") ?: JSONObject()
                    val map = mutableMapOf<String, String>()
                    val keys = dObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        map[k] = dObj.optString(k)
                    }
                    add(
                        QazHashChainBlock(
                            blockIndex = o.optInt("blockIndex", i),
                            timestampEpochMs = o.optLong("timestampEpochMs", 0L),
                            tierLevel = o.optInt("tierLevel", 3),
                            prevBlockHash = o.optString("prevBlockHash"),
                            fileCount = o.optInt("fileCount", map.size),
                            fileDigests = map,
                            blockHash = o.optString("blockHash"),
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun clearChainForTest(context: Context) {
        saveChain(context, emptyList())
    }

    fun storeFile(context: Context): File {
        val root = QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        val target = File(root, STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    fun formatCliReport(report: QazFimVerificationReport, tier: IsolationTier): String = buildString {
        appendLine("=== QAZ SECDEV OFFLINE FILE INTEGRITY HASH CHAIN (Qphase 35) ===")
        appendLine("Scope  : L${tier.level} · ChainBlocks=${report.blockCount} · ChainIntact=${report.chainIntact} · Drift=${report.hasDrift}")
        appendLine("Delta  : +${report.addedFiles.size} added · ~${report.modifiedFiles.size} modified · -${report.removedFiles.size} removed")
        report.modifiedFiles.take(5).forEach { appendLine("  [MODIFIED] $it") }
        report.addedFiles.take(5).forEach { appendLine("  [ADDED]    $it") }
        report.removedFiles.take(5).forEach { appendLine("  [REMOVED]  $it") }
        report.diagnostics.forEach { appendLine("  [NOTE]     $it") }
        append("Usage: qaz-fim [seal|verify|chain]")
    }

    private fun computeTierDigests(context: Context, tier: IsolationTier): Map<String, String> {
        val root = QazTerminalHome.tierDir(context, tier)
        if (!root.isDirectory) return emptyMap()
        val out = sortedMapOf<String, String>()
        root.walkTopDown()
            .onEnter { it.name != ".qaz_trash" && it.name != "backups" }
            .filter { it.isFile && it.length() <= 512 * 1024 }
            .take(150)
            .forEach { file ->
                val rel = file.relativeTo(root).path.replace('\\', '/')
                out[rel] = sha256Bytes(runCatching { file.readBytes() }.getOrDefault(ByteArray(0)))
            }
        return out
    }

    private fun computeBlockHash(
        index: Int,
        timestampMs: Long,
        tierLevel: Int,
        prevHash: String,
        digests: Map<String, String>,
    ): String {
        val canonical = buildString {
            append("$index|$timestampMs|$tierLevel|$prevHash|")
            digests.toSortedMap().forEach { (k, v) -> append("$k=$v;") }
        }
        return sha256Bytes(canonical.toByteArray(Charsets.UTF_8))
    }

    private fun sha256Bytes(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun saveChain(context: Context, blocks: List<QazHashChainBlock>) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val arr = JSONArray()
        blocks.forEach { b ->
            val dObj = JSONObject()
            b.fileDigests.toSortedMap().forEach { (k, v) -> dObj.put(k, v) }
            arr.put(
                JSONObject()
                    .put("blockIndex", b.blockIndex)
                    .put("timestampEpochMs", b.timestampEpochMs)
                    .put("tierLevel", b.tierLevel)
                    .put("prevBlockHash", b.prevBlockHash)
                    .put("fileCount", b.fileCount)
                    .put("fileDigests", dObj)
                    .put("blockHash", b.blockHash)
            )
        }
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
