package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.terminal.QazCommandRegistry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale

data class QazBenchmarkMetric(
    val id: String,
    val label: String,
    val durationMs: Double,
    val budgetMs: Double,
    val operationsCount: Int,
) {
    val withinBudget: Boolean get() = durationMs <= budgetMs
}

data class QazPerformanceBenchmarkRun(
    val runEpochMs: Long,
    val metrics: List<QazBenchmarkMetric>,
    val totalDurationMs: Double,
    val exportedReportFile: File?,
) {
    val allWithinBudget: Boolean get() = metrics.all { it.withinBudget }
}

/**
 * Qphase 48: Automated Performance Regression Benchmark Harness.
 *
 * Executes repeatable wall-clock (`System.nanoTime()`) local benchmarks across 4K Atlas
 * crop-grid evaluation, fuzzy terminal command search, QAZ Python math/hash primitives,
 * and SHA-256 integrity hashing, storing history atomically in Tier 1 and exporting to Tier 3.
 */
object QazPerformanceBenchmarkHarness {

    private const val BASELINE_REL_PATH = "benchmarks/perf_baselines.json"

    fun runBenchmarks(context: Context, exportToTier3: Boolean = true): QazPerformanceBenchmarkRun {
        val metrics = mutableListOf<QazBenchmarkMetric>()

        // 1. 4K Atlas Catalog & Crop Math Benchmark
        val atlasStart = System.nanoTime()
        val (_, entries) = QazIconAtlasPackCoordinator.loadBundledAtlasCatalog(context)
        val atlasCount = entries.size.coerceAtLeast(1)
        val atlasMs = (System.nanoTime() - atlasStart) / 1_000_000.0
        metrics += QazBenchmarkMetric(
            id = "bench_atlas_catalog",
            label = "4K Atlas 190-Entry Catalog Load",
            durationMs = atlasMs,
            budgetMs = 500.0,
            operationsCount = atlasCount,
        )

        // 2. Global Fuzzy Command Palette & Registry Benchmark (50 queries)
        val fuzzyStart = System.nanoTime()
        val queries = listOf("fim", "qaz", "ocarina", "atlas", "repair", "a11y", "py", "snap", "vault", "gov")
        var fuzzyHits = 0
        repeat(5) {
            queries.forEach { q ->
                fuzzyHits += QazFuzzyCommandPaletteEngine.search(q, limit = 8).size
                fuzzyHits += QazCommandRegistry.apropos(q).size
            }
        }
        val fuzzyMs = (System.nanoTime() - fuzzyStart) / 1_000_000.0
        metrics += QazBenchmarkMetric(
            id = "bench_terminal_fuzzy",
            label = "Fuzzy Palette & Registry (50 queries)",
            durationMs = fuzzyMs,
            budgetMs = 400.0,
            operationsCount = fuzzyHits.coerceAtLeast(50),
        )

        // 3. QAZ Python 18-Module Self-Test Suite Benchmark
        val pyStart = System.nanoTime()
        val selfTest = QazPythonModuleCatalog.runAllModuleSelfTests(context)
        val pyMs = (System.nanoTime() - pyStart) / 1_000_000.0
        metrics += QazBenchmarkMetric(
            id = "bench_python_stdlib",
            label = "QAZ Python 18-Module Suite Self-Test",
            durationMs = pyMs,
            budgetMs = 600.0,
            operationsCount = selfTest.totalChecks.coerceAtLeast(1),
        )

        // 4. SHA-256 Digest Throughput Benchmark (64 KB x 32 blocks)
        val hashStart = System.nanoTime()
        val block = ByteArray(64 * 1024) { (it and 0xFF).toByte() }
        val md = MessageDigest.getInstance("SHA-256")
        repeat(32) { md.digest(block) }
        val hashMs = (System.nanoTime() - hashStart) / 1_000_000.0
        metrics += QazBenchmarkMetric(
            id = "bench_sha256_2mb",
            label = "SHA-256 Integrity Digest (2 MB)",
            durationMs = hashMs,
            budgetMs = 350.0,
            operationsCount = 32,
        )

        val now = System.currentTimeMillis()
        val totalMs = metrics.sumOf { it.durationMs }
        val payloadJson = buildRunJson(now, totalMs, metrics)
        persistBaselineHistory(context, payloadJson)

        val exported = if (exportToTier3) {
            val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "reports").apply { mkdirs() }
            File(dir, "perf_benchmarks.json").apply { writeText(payloadJson.toString(2), Charsets.UTF_8) }
        } else {
            null
        }

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "perf_benchmark_run",
            summary = "Benchmarks done in ${String.format(Locale.US, "%.1f", totalMs)}ms (${metrics.count { it.withinBudget }}/${metrics.size} within budget)",
            outcome = if (metrics.all { it.withinBudget }) "OK" else "WARN",
        )
        return QazPerformanceBenchmarkRun(
            runEpochMs = now,
            metrics = metrics,
            totalDurationMs = totalMs,
            exportedReportFile = exported,
        )
    }

    fun baselineHistoryCount(context: Context): Int {
        val f = baselineFile(context)
        if (!f.isFile) return 0
        return runCatching { JSONArray(f.readText(Charsets.UTF_8)).length() }.getOrDefault(0)
    }

    fun formatCliReport(run: QazPerformanceBenchmarkRun): String = buildString {
        appendLine("=== QAZ AUTOMATED PERFORMANCE BENCHMARK HARNESS (Qphase 48) ===")
        appendLine("Total  : ${String.format(Locale.US, "%.2f", run.totalDurationMs)} ms · WithinBudget=${run.allWithinBudget}")
        run.metrics.forEach { m ->
            val tag = if (m.withinBudget) "[PASS]" else "[OVER]"
            appendLine(
                "  $tag ${m.label}: ${String.format(Locale.US, "%.2f", m.durationMs)}ms " +
                    "(budget ${String.format(Locale.US, "%.0f", m.budgetMs)}ms, ops=${m.operationsCount})"
            )
        }
        run.exportedReportFile?.let { appendLine("Export : L3/reports/${it.name}") }
        append("Usage: qaz-bench [run|history]")
    }

    private fun buildRunJson(now: Long, totalMs: Double, metrics: List<QazBenchmarkMetric>): JSONObject =
        JSONObject()
            .put("schema", "qaz.perf.benchmark.v1")
            .put("runEpochMs", now)
            .put("totalDurationMs", totalMs)
            .put("allWithinBudget", metrics.all { it.withinBudget })
            .put(
                "metrics",
                JSONArray().apply {
                    metrics.forEach { m ->
                        put(
                            JSONObject()
                                .put("id", m.id)
                                .put("label", m.label)
                                .put("durationMs", m.durationMs)
                                .put("budgetMs", m.budgetMs)
                                .put("withinBudget", m.withinBudget)
                                .put("operationsCount", m.operationsCount)
                        )
                    }
                }
            )

    private fun baselineFile(context: Context): File {
        val f = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), BASELINE_REL_PATH)
        f.parentFile?.mkdirs()
        return f
    }

    private fun persistBaselineHistory(context: Context, entry: JSONObject) {
        val target = baselineFile(context)
        val existing = if (target.isFile) {
            runCatching { JSONArray(target.readText(Charsets.UTF_8)) }.getOrElse { JSONArray() }
        } else {
            JSONArray()
        }
        val capped = JSONArray()
        val startIdx = (existing.length() - 19).coerceAtLeast(0)
        for (i in startIdx until existing.length()) {
            capped.put(existing.get(i))
        }
        capped.put(entry)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(capped.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
