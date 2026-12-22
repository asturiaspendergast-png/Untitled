package com.example.qaz.engines

import android.content.Context
import org.json.JSONObject
import java.io.File

data class QazParsedLogRecord(
    val lineNumber: Int,
    val level: String,
    val fields: Map<String, String>,
    val redactedLine: String,
)

data class QazTextPipelineReport(
    val linesProcessed: Int,
    val levelHistogram: Map<String, Int>,
    val secretsRedacted: Int,
    val unsafeRegexRejected: Boolean,
    val records: List<QazParsedLogRecord>,
    val auditFile: File,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = linesProcessed > 0 && unsafeRegexRejected && records.none { it.redactedLine.contains("secret_live_token") }
}

/**
 * QE.0181–QE.0190 [python_text]: Regex, Text-Stream & Log-Parsing Pipeline Helpers Engine.
 *
 * Parses structured log streams (`[INFO]`/`[WARN]`/`[ERROR]` + `key=value` tokens),
 * applies ReDoS-safe regex validation (rejecting catastrophic nested quantifiers and
 * oversized patterns), automatically masks sensitive secrets via
 * [QazErrorTelemetryRedactionEngine], and persists stream metrics atomically to Tier 1.
 */
object QazPythonTextPipelineEngine {

    private const val AUDIT_FILE = "qe_python_text_pipeline.json"
    private const val MAX_STREAM_LINES = 2_000
    private const val MAX_PATTERN_CHARS = 256

    private val LEVEL_REGEX = Regex("""\[(DEBUG|INFO|WARN|WARNING|ERROR|FATAL)]""")
    private val KV_REGEX = Regex("""([A-Za-z_][A-Za-z0-9_]*)=([^\s,;]+)""")
    private val REDOS_HEURISTIC = Regex("""\(([^()]*[+*][^()]*)\)[+*]""")

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun validateSafeRegex(pattern: String): Pair<Boolean, String> {
        val trimmed = pattern.trim()
        return when {
            trimmed.isEmpty() -> false to "Empty regex pattern rejected"
            trimmed.length > MAX_PATTERN_CHARS -> false to "Regex exceeds $MAX_PATTERN_CHARS character ceiling"
            REDOS_HEURISTIC.containsMatchIn(trimmed) -> false to "Catastrophic nested quantifier (ReDoS risk) rejected"
            else -> runCatching {
                Regex(trimmed)
                true to "Safe regex compiled cleanly"
            }.getOrElse { false to "Invalid regex syntax: ${it.message}" }
        }
    }

    fun parseLogStream(rawLog: String): Triple<List<QazParsedLogRecord>, Map<String, Int>, Int> {
        val lines = rawLog.replace("\r\n", "\n")
            .split("\n")
            .take(MAX_STREAM_LINES)
            .filter { it.isNotBlank() }

        val histogram = linkedMapOf<String, Int>()
        var totalRedactions = 0
        val records = lines.mapIndexed { idx, rawLine ->
            val (redacted, hits) = QazErrorTelemetryRedactionEngine.redactStructuredText(rawLine)
            totalRedactions += hits
            val level = LEVEL_REGEX.find(redacted)?.groupValues?.get(1) ?: "INFO"
            histogram[level] = (histogram[level] ?: 0) + 1
            val kv = linkedMapOf<String, String>()
            KV_REGEX.findAll(redacted).forEach { m ->
                kv[m.groupValues[1]] = m.groupValues[2]
            }
            QazParsedLogRecord(
                lineNumber = idx + 1,
                level = level,
                fields = kv,
                redactedLine = redacted,
            )
        }
        return Triple(records, histogram, totalRedactions)
    }

    fun runTextPipelineAudit(context: Context, sampleOverride: String? = null): QazTextPipelineReport {
        val startNs = System.nanoTime()
        val sample = sampleOverride?.takeIf { it.isNotBlank() } ?: """
            [INFO] boot stage=L1 latency_ms=12 mode=rootless
            [WARN] saf_check grant=stale retries=1
            [ERROR] auth_probe Bearer secret_live_token_4422 user=dev@qaz.local
            [INFO] python_exec module=qaz_math status=OK
        """.trimIndent()

        val (records, hist, redactions) = parseLogStream(sample)
        val (redosAllowed, _) = validateSafeRegex("(a+)+$")
        val unsafeRejected = !redosAllowed

        val file = auditFile(context)
        val payload = JSONObject()
            .put("schema", "qaz-qe-python-text-pipeline-v1")
            .put("auditedAtMs", System.currentTimeMillis())
            .put("linesProcessed", records.size)
            .put("secretsRedacted", redactions)
            .put("unsafeRegexRejected", unsafeRejected)
            .put("histogram", JSONObject(hist as Map<*, *>))
        QazAtomicPersistenceEngine.writeJsonAtomic(file, payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0181_text_log_pipeline",
            summary = "Text pipeline: ${records.size} lines parsed · $redactions secret(s) redacted · redosBlocked=$unsafeRejected",
            outcome = if (records.isNotEmpty() && unsafeRejected) "OK" else "WARN",
        )
        return QazTextPipelineReport(
            linesProcessed = records.size,
            levelHistogram = hist,
            secretsRedacted = redactions,
            unsafeRegexRejected = unsafeRejected,
            records = records,
            auditFile = file,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazTextPipelineReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0181–QE.0190) — REGEX & LOG-PARSING PIPELINE ===")
        appendLine("Stream : ${report.linesProcessed} lines parsed · Histogram=${report.levelHistogram} · SecretsRedacted=${report.secretsRedacted}")
        appendLine("Safety : ReDoS nested quantifier blocked=${report.unsafeRegexRejected} (${report.durationMicros}us)")
        appendLine("Status : ${if (report.allPassed) "PASS (TEXT PIPELINE VERIFIED)" else "WARN"}")
        append("Usage  : qaz-qe-pytext [audit | check-regex <pattern>]")
    }
}
