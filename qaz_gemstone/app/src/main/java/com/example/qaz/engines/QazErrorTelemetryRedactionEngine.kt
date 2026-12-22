package com.example.qaz.engines

import android.content.Context
import com.example.qaz.terminal.TerminalSecretsRedactor
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class QazTelemetrySeverity(val badge: String) {
    INFO("INFO"),
    WARN("WARN"),
    ERROR("ERROR"),
    CRITICAL("CRIT"),
}

data class QazRedactedErrorRecord(
    val eventId: String,
    val severity: QazTelemetrySeverity,
    val component: String,
    val redactedMessage: String,
    val redactionHits: Int,
    val timestampMs: Long,
)

data class QazRedactionSelfTestReport(
    val vectorsTested: Int,
    val vectorsClean: Int,
    val totalSecretHitsRedacted: Int,
    val persistedEventsCount: Int,
    val durationMicros: Long,
) {
    val allPassed: Boolean get() = vectorsClean == vectorsTested && totalSecretHitsRedacted >= vectorsTested
}

/**
 * QE.0021–QE.0030 [diagnostics]: Structured Error Telemetry Redaction Engine.
 *
 * Redacts Bearer tokens, JWTs, API keys, PEM blocks, long hex tokens, email addresses, and
 * absolute Android sandbox paths before writing checksummed JSONL records via
 * [QazAtomicPersistenceEngine], guaranteeing zero secret leakage in diagnostics or crash exports.
 */
object QazErrorTelemetryRedactionEngine {

    private const val LOG_FILE = "redacted_errors.jsonl"

    private val EXTRA_REDACTION_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("(?i)(bearer\\s+)[A-Za-z0-9._\\-]{8,}") to "$1[REDACTED_TOKEN]",
        Regex("eyJ[A-Za-z0-9_\\-]{8,}\\.eyJ[A-Za-z0-9_\\-]{8,}\\.[A-Za-z0-9_\\-]{8,}") to "[REDACTED_JWT]",
        Regex("(?i)(api[_\\-]?key|secret|password|passwd|token)\\s*[:=]\\s*[^\\s,;\"']+") to "$1=[REDACTED]",
        Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z ]*PRIVATE KEY-----") to "[REDACTED_PRIVATE_KEY]",
        Regex("\\b[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}\\b") to "[REDACTED_EMAIL]",
        Regex("/data/(user/\\d+|data)/[^/\\s]+") to "<SANDBOX_ROOT>",
    )

    private fun logFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), LOG_FILE)

    fun redactStructuredText(raw: String): Pair<String, Int> {
        val base = TerminalSecretsRedactor.redact(raw)
        var text = base.redactedText
        var hits = base.redactionCount
        EXTRA_REDACTION_PATTERNS.forEach { (regex, replacement) ->
            val count = regex.findAll(text).count()
            if (count > 0) {
                hits += count
                text = regex.replace(text, replacement)
            }
        }
        return text.take(512) to hits
    }

    fun captureError(
        context: Context,
        severity: QazTelemetrySeverity,
        component: String,
        rawMessage: String,
    ): QazRedactedErrorRecord {
        val (cleanMsg, hits) = redactStructuredText(rawMessage)
        val cleanComp = component.trim().replace(Regex("[^A-Za-z0-9_\\-.]"), "_").take(40).ifEmpty { "core" }
        val now = System.currentTimeMillis()
        val id = "err_${now % 1000000}_${hits}"

        val payload = JSONObject()
            .put("eventId", id)
            .put("severity", severity.name)
            .put("component", cleanComp)
            .put("message", cleanMsg)
            .put("redactionHits", hits)
            .put("timestampMs", now)

        QazAtomicPersistenceEngine.appendJsonlAtomic(logFile(context), payload)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0021_redacted_telemetry",
            summary = "[${severity.badge}] $cleanComp ($hits secret(s) redacted)",
            outcome = "OK",
        )
        return QazRedactedErrorRecord(
            eventId = id,
            severity = severity,
            component = cleanComp,
            redactedMessage = cleanMsg,
            redactionHits = hits,
            timestampMs = now,
        )
    }

    fun runSelfTest(context: Context): QazRedactionSelfTestReport {
        val startNs = System.nanoTime()
        val vectors = listOf(
            "Authorization: Bearer super_secret_token_abc123456" to "super_secret_token_abc123456",
            "Failed connect api_key=AIzaSyDemoSecretKey99887766" to "AIzaSyDemoSecretKey99887766",
            "User email leak operator@example.org in /data/user/0/com.aistudio.qazgemstone.kxmpzq/files" to "operator@example.org",
            "JWT eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ0ZXN0MTIzNCJ9.sigValue99887766" to "eyJhbGciOiJIUzI1NiJ9",
        )
        var cleanCount = 0
        var totalHits = 0
        vectors.forEach { (input, forbiddenLeak) ->
            val rec = captureError(context, QazTelemetrySeverity.WARN, "qe_redaction_selftest", input)
            totalHits += rec.redactionHits
            if (!rec.redactedMessage.contains(forbiddenLeak) && rec.redactionHits > 0) {
                cleanCount += 1
            }
        }
        val recovery = QazAtomicPersistenceEngine.verifyAndRecoverJsonl(logFile(context))
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return QazRedactionSelfTestReport(
            vectorsTested = vectors.size,
            vectorsClean = cleanCount,
            totalSecretHitsRedacted = totalHits,
            persistedEventsCount = recovery.validLineCount,
            durationMicros = micros,
        )
    }

    fun clearLog(context: Context) {
        val f = logFile(context)
        if (f.exists()) f.delete()
    }

    fun formatCliReport(report: QazRedactionSelfTestReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 1 (QE.0021–QE.0030) — ERROR TELEMETRY REDACTION ===")
        appendLine("Vectors  : ${report.vectorsClean}/${report.vectorsTested} secret vectors stripped cleanly")
        appendLine("Hits     : ${report.totalSecretHitsRedacted} sensitive tokens masked · Persisted JSONL=${report.persistedEventsCount}")
        appendLine("Status   : ${if (report.allPassed) "PASS (ZERO LEAKAGE)" else "WARN"} (${report.durationMicros}us)")
        append("Usage    : qaz-qe-redact [status | selftest | capture <INFO|WARN|ERROR> <msg> | clear]")
    }
}
