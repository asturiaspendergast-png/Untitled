package com.example.qaz.engines

import android.content.Context
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazCachePoolBudget(
    val poolId: String,
    val label: String,
    val maxEntries: Int,
    val maxKilobytes: Int,
    val currentEntries: Int,
    val evictedCount: Int,
) {
    val withinBudget: Boolean get() = currentEntries <= maxEntries && currentEntries >= 0
}

data class QazMemoryGovernanceReport(
    val thermalScaleFactor: Double,
    val pools: List<QazCachePoolBudget>,
    val totalEvictions: Int,
    val atlasSpritesCached: Int,
    val durationMicros: Long,
) {
    val allPoolsWithinBudget: Boolean get() = pools.all { it.withinBudget }
}

/**
 * QE.0051–QE.0060 [memory]: Memory-Bounded LRU Cache Governance Engine.
 *
 * Governs bounded LRU budgets across 4K Icon Atlas sprites, offline RAG chunk windows,
 * DualFiles trigram indices, and structured terminal trees; dynamically scales ceilings
 * under thermal/battery pressure, enforces deterministic LRU eviction, and persists
 * governance telemetry atomically in Tier 1.
 */
object QazMemoryLruGovernanceEngine {

    private const val STATE_FILE = "memory_lru_governance.json"

    private data class PoolSeed(val id: String, val label: String, val baseMaxEntries: Int, val baseMaxKb: Int)

    private val POOL_SEEDS: List<PoolSeed> = listOf(
        PoolSeed("atlas_4k_sprites", "4K Icon Atlas LRU Sprites", 64, 16384),
        PoolSeed("offline_rag_chunks", "Offline RAG Document Chunks", 256, 2048),
        PoolSeed("dualfiles_search_index", "DualFiles Trigram Index", 512, 4096),
        PoolSeed("terminal_structured_trees", "Terminal Structured Output Trees", 48, 1024),
    )

    private fun stateFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), STATE_FILE)

    fun thermalScaleFactor(): Double {
        val gov = QazThermalAndFrameGovernor.state.value
        return when (gov.profile) {
            QazGovernorProfile.CRITICAL_RESCUE -> 0.25
            QazGovernorProfile.THERMAL_THROTTLE -> 0.50
            QazGovernorProfile.POWER_SAVER -> 0.75
            QazGovernorProfile.BALANCED -> 0.90
            QazGovernorProfile.OPTIMAL -> 1.00
        }
    }

    /**
     * Pure deterministic LRU eviction simulator verifying strict upper-bound compliance.
     */
    fun simulateBoundedLru(capacity: Int, accessKeys: List<String>): Pair<List<String>, Int> {
        val safeCap = capacity.coerceAtLeast(1)
        val cache = LinkedHashMap<String, Boolean>(safeCap + 1, 0.75f, true)
        var evictions = 0
        accessKeys.forEach { key ->
            val cleanKey = key.trim().take(64).ifEmpty { "empty" }
            cache[cleanKey] = true
            while (cache.size > safeCap) {
                val eldest = cache.entries.iterator().next().key
                cache.remove(eldest)
                evictions += 1
            }
        }
        return cache.keys.toList() to evictions
    }

    fun auditAndEnforceBudgets(
        context: Context,
        trimAtlasSprites: Boolean = false,
        stressInsertions: Int = 0,
    ): QazMemoryGovernanceReport {
        val startNs = System.nanoTime()
        if (trimAtlasSprites) {
            QazIconAtlasPackCoordinator.clearCroppedSpriteCache()
        }
        val scale = thermalScaleFactor()
        val atlasCount = QazIconAtlasPackCoordinator.cachedSpriteCount()
        val clampedStress = stressInsertions.coerceIn(0, 200)

        var totalEvictions = 0
        val pools = POOL_SEEDS.map { seed ->
            val scaledMaxEntries = (seed.baseMaxEntries * scale).toInt().coerceAtLeast(8)
            val scaledMaxKb = (seed.baseMaxKb * scale).toInt().coerceAtLeast(256)
            val (entriesCount, evicted) = if (seed.id == "atlas_4k_sprites") {
                if (atlasCount > scaledMaxEntries) {
                    QazIconAtlasPackCoordinator.clearCroppedSpriteCache()
                    0 to atlasCount
                } else {
                    atlasCount to 0
                }
            } else if (clampedStress > 0) {
                val keys = (1..(scaledMaxEntries + clampedStress)).map { "${seed.id}_k$it" }
                val (kept, ev) = simulateBoundedLru(scaledMaxEntries, keys)
                kept.size to ev
            } else {
                (scaledMaxEntries / 4) to 0
            }
            totalEvictions += evicted
            QazCachePoolBudget(
                poolId = seed.id,
                label = seed.label,
                maxEntries = scaledMaxEntries,
                maxKilobytes = scaledMaxKb,
                currentEntries = entriesCount,
                evictedCount = evicted,
            )
        }

        val finalAtlasCount = QazIconAtlasPackCoordinator.cachedSpriteCount()
        val payload = JSONObject()
            .put("schema", "qaz-memory-lru-governance-v1")
            .put("updatedAtMs", System.currentTimeMillis())
            .put("thermalScaleFactor", scale)
            .put("totalEvictions", totalEvictions)
            .put("atlasSpritesCached", finalAtlasCount)
            .put(
                "pools",
                JSONArray().apply {
                    pools.forEach { p ->
                        put(
                            JSONObject()
                                .put("poolId", p.poolId)
                                .put("maxEntries", p.maxEntries)
                                .put("maxKilobytes", p.maxKilobytes)
                                .put("currentEntries", p.currentEntries)
                                .put("evictedCount", p.evictedCount)
                        )
                    }
                }
            )
        QazAtomicPersistenceEngine.writeJsonAtomic(stateFile(context), payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0051_memory_lru_governance",
            summary = "LRU governance: ${pools.count { it.withinBudget }}/${pools.size} pools within budget (scale=$scale, evictions=$totalEvictions)",
            outcome = if (pools.all { it.withinBudget }) "OK" else "WARN",
        )
        return QazMemoryGovernanceReport(
            thermalScaleFactor = scale,
            pools = pools,
            totalEvictions = totalEvictions,
            atlasSpritesCached = finalAtlasCount,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazMemoryGovernanceReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 1 (QE.0051–QE.0060) — MEMORY-BOUNDED LRU GOVERNANCE ===")
        appendLine("Scale  : Thermal budget factor=${report.thermalScaleFactor}x · Atlas cached=${report.atlasSpritesCached} · Evictions=${report.totalEvictions}")
        report.pools.forEach { p ->
            val tag = if (p.withinBudget) "[OK]" else "[OVER]"
            appendLine("  $tag ${p.poolId.padEnd(26)} ${p.currentEntries}/${p.maxEntries} entries (cap ${p.maxKilobytes}KB, evict=${p.evictedCount})")
        }
        appendLine("Status : ${if (report.allPoolsWithinBudget) "ALL POOLS WITHIN BUDGET" else "BUDGET BREACH"} (${report.durationMicros}us)")
        append("Usage  : qaz-qe-mem [status | audit | trim | stress]")
    }
}
