package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazPythonTestCase(
    val id: String,
    val title: String,
    val script: String,
    val expectedStdout: String,
)

data class QazPythonTestCaseOutcome(
    val id: String,
    val title: String,
    val passed: Boolean,
    val actualStdout: String,
    val error: String?,
    val elapsedMicros: Long,
)

data class QazPythonTestSuiteReport(
    val outcomes: List<QazPythonTestCaseOutcome>,
    val runFingerprintSha256: String,
    val exportedReportFile: File?,
    val durationMicros: Long,
) {
    val passedCount: Int get() = outcomes.count { it.passed }
    val failedCount: Int get() = outcomes.count { !it.passed }
    val allPassed: Boolean get() = outcomes.isNotEmpty() && failedCount == 0
}

/**
 * QE.0191–QE.0200 [python_test]: Reproducible Python Test Runner & Assertion Reports Engine.
 *
 * Executes deterministic Python unit test cases inside [PythonContainerEngine] under
 * thermal-governed step ceilings, validates exact assertion outputs, computes a SHA-256
 * run fingerprint, persists test history atomically in Tier 1, and exports a Markdown
 * assertion report to `L3/reports/qe_python_test_report.md`.
 */
object QazPythonTestRunnerEngine {

    private const val LEDGER_FILE = "qe_python_test_runner.json"

    val BUILTIN_REPRODUCIBLE_SUITE: List<QazPythonTestCase> = listOf(
        QazPythonTestCase(
            id = "PYT-01",
            title = "Arithmetic & loop accumulation",
            script = "s = 0\nfor i in range(1, 11):\n    s = s + i\nprint(s)",
            expectedStdout = "55",
        ),
        QazPythonTestCase(
            id = "PYT-02",
            title = "Function recursion & return contract",
            script = "def fact(n):\n    if n <= 1:\n        return 1\n    return n * fact(n - 1)\nprint(fact(6))",
            expectedStdout = "720",
        ),
        QazPythonTestCase(
            id = "PYT-03",
            title = "QAZ stdlib math & hashlib integration",
            script = "import qaz_math, qaz_hashlib\nprint(qaz_math.gcd(84, 36), len(qaz_hashlib.sha256('QAZ')))",
            expectedStdout = "12 64",
        ),
        QazPythonTestCase(
            id = "PYT-04",
            title = "List comprehension & filtering",
            script = "evens = [x * x for x in range(1, 7) if x % 2 == 0]\nprint(evens)",
            expectedStdout = "[4, 16, 36]",
        ),
        QazPythonTestCase(
            id = "PYT-05",
            title = "Exception try/except recovery",
            script = "try:\n    x = 1 / 0\nexcept:\n    print('RECOVERED')",
            expectedStdout = "RECOVERED",
        ),
    )

    private fun ledgerFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), LEDGER_FILE)

    fun runSuite(
        context: Context,
        cases: List<QazPythonTestCase> = BUILTIN_REPRODUCIBLE_SUITE,
        exportMarkdown: Boolean = true,
    ): QazPythonTestSuiteReport {
        val suiteStartNs = System.nanoTime()
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).apply { mkdirs() }
        val budget = QazPythonBudgetProfilerEngine.resolveThermalBudget()

        val outcomes = cases.map { tc ->
            val t0 = System.nanoTime()
            val exec = PythonContainerEngine.execute(
                script = tc.script,
                storageRoot = tier4,
                maxSteps = budget.maxSteps,
                maxElapsedMs = budget.maxElapsedMs,
                maxOutputChars = budget.maxOutputChars,
            )
            val micros = ((System.nanoTime() - t0) / 1_000L).coerceAtLeast(1L)
            val actual = exec.stdout.trim()
            val ok = exec.error.isNullOrBlank() && actual == tc.expectedStdout.trim()
            QazPythonTestCaseOutcome(
                id = tc.id,
                title = tc.title,
                passed = ok,
                actualStdout = actual,
                error = exec.error,
                elapsedMicros = micros,
            )
        }

        val canonicalSummary = outcomes.joinToString("|") { "${it.id}:${it.passed}:${it.actualStdout}" }
        val fingerprint = QazAtomicPersistenceEngine.sha256Hex(canonicalSummary.toByteArray(Charsets.UTF_8))

        val payload = JSONObject()
            .put("schema", "qaz-qe-python-test-runner-v1")
            .put("executedAtMs", System.currentTimeMillis())
            .put("passedCount", outcomes.count { it.passed })
            .put("totalCount", outcomes.size)
            .put("runFingerprintSha256", fingerprint)
            .put(
                "cases",
                JSONArray().apply {
                    outcomes.forEach { o ->
                        put(
                            JSONObject()
                                .put("id", o.id)
                                .put("title", o.title)
                                .put("passed", o.passed)
                                .put("actualStdout", o.actualStdout)
                                .put("error", o.error ?: "")
                                .put("elapsedMicros", o.elapsedMicros)
                        )
                    }
                }
            )
        QazAtomicPersistenceEngine.writeJsonAtomic(ledgerFile(context), payload)

        val mdFile = if (exportMarkdown) {
            val reportsDir = File(
                QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
                "reports",
            ).apply { mkdirs() }
            val f = File(reportsDir, "qe_python_test_report.md")
            val md = buildString {
                appendLine("# QAZ Reproducible Python Test Runner Report (`QE.0191`–`QE.0200`)")
                appendLine()
                appendLine("- Passed: `${outcomes.count { it.passed }} / ${outcomes.size}`")
                appendLine("- Fingerprint SHA-256: `$fingerprint`")
                appendLine()
                outcomes.forEach { o ->
                    val status = if (o.passed) "PASS" else "FAIL"
                    appendLine("- **[$status]** `${o.id}` — ${o.title} (`${o.elapsedMicros}us`, out=`${o.actualStdout}`)")
                }
            }
            QazAtomicPersistenceEngine.writeTextAtomic(f, md)
            f
        } else {
            null
        }

        val totalMicros = ((System.nanoTime() - suiteStartNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0191_python_test_runner",
            summary = "Python test runner: ${outcomes.count { it.passed }}/${outcomes.size} PASSED · sha=${fingerprint.take(12)}…",
            outcome = if (outcomes.all { it.passed }) "OK" else "WARN",
        )
        return QazPythonTestSuiteReport(
            outcomes = outcomes,
            runFingerprintSha256 = fingerprint,
            exportedReportFile = mdFile,
            durationMicros = totalMicros,
        )
    }

    fun formatCliReport(report: QazPythonTestSuiteReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0191–QE.0200) — REPRODUCIBLE PYTHON TEST RUNNER ===")
        appendLine("Result : ${report.passedCount}/${report.outcomes.size} PASSED (${report.failedCount} failed) · sha=${report.runFingerprintSha256.take(16)}… (${report.durationMicros}us)")
        report.outcomes.forEach { o ->
            val tag = if (o.passed) "[PASS]" else "[FAIL]"
            appendLine("  $tag ${o.id} — ${o.title} (${o.elapsedMicros}us, out='${o.actualStdout}')")
        }
        report.exportedReportFile?.let { appendLine("Export : L3/reports/${it.name}") }
        append("Usage  : qaz-qe-pytest [run | audit | export]")
    }
}
