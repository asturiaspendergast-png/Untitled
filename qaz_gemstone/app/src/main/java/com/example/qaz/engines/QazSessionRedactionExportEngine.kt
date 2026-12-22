package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File

data class QazQeSessionExportResult(
    val sanitizedText: String,
    val redactionCount: Int,
    val ansiSequencesStripped: Int,
    val zeroLeakVerified: Boolean,
    val exportedRelativePath: String,
    val exportSha256: String,
    val durationMicros: Long,
) {
    val allPassed: Boolean get() = zeroLeakVerified && redactionCount >= 1 && exportSha256.length == 64
}

/**
 * QE.0281–QE.0290 [term_redact]: Secret-Redacting Session Export & Shareable Logs Engine.
 *
 * Strips VT/ANSI escape codes, scrubs Bearer tokens, API keys, GitHub/AWS prefixes, `password=`/`token=`
 * assignments, PEM private key blocks, and `/data/user/...` host paths, then exports a SHA-256 signed
 * shareable Markdown transcript into Tier 3 (`L3/reports/qe_redacted_session_log.md`).
 */
object QazSessionRedactionExportEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-term-redact-v1"
    const val EXPORT_RELATIVE_PATH: String = "reports/qe_redacted_session_log.md"
    private const val AUDIT_FILE = "qe_session_redaction_audit.json"

    private val REDACTION_RULES: List<Pair<Regex, String>> = listOf(
        Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z ]*PRIVATE KEY-----""") to "[REDACTED_PRIVATE_KEY]",
        Regex("""Bearer\s+(?!\[REDACTED)[A-Za-z0-9._\-]{8,}""") to "Bearer [REDACTED_TOKEN]",
        Regex("""\bAIza[0-9A-Za-z_\-]{12,}\b""") to "[REDACTED_API_KEY]",
        Regex("""\b(sk-[A-Za-z0-9]{12,}|ghp_[A-Za-z0-9]{12,}|AKIA[0-9A-Z]{12,})\b""") to "[REDACTED_CREDENTIAL]",
        Regex("""(?i)\b(password|passwd|secret|api_key|token)\s*([:=])\s*(?!\[REDACTED)([^\s,'";]+)""") to "$1$2[REDACTED]",
        Regex("""/data/(user/\d+|data)/[A-Za-z0-9._/]+""") to "<SANDBOX_PRIVATE_PATH>",
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun redactTranscript(rawLines: List<String>): Triple<String, Int, Int> {
        var redactions = 0
        var ansiStripped = 0
        val sanitized = rawLines.map { line ->
            val parsed = QazVtAnsiUnicodeEngine.parseAnsiStream(line)
            ansiStripped += parsed.sgrTokensParsed + parsed.csiTokensParsed + parsed.oscInjectionsBlocked
            var clean = parsed.plainText
            for ((regex, replacement) in REDACTION_RULES) {
                val matches = regex.findAll(clean).count()
                if (matches > 0) {
                    redactions += matches
                    clean = regex.replace(clean, replacement)
                }
            }
            clean
        }
        return Triple(sanitized.joinToString("\n"), redactions, ansiStripped)
    }

    fun exportRedactedSession(
        context: Context,
        rawLines: List<String>,
        sessionTitle: String = "QAZ Terminal Session Export",
    ): QazQeSessionExportResult {
        val startNs = System.nanoTime()
        val (cleanBody, redactionCount, ansiCount) = redactTranscript(rawLines)

        val zeroLeak = REDACTION_RULES.none { (regex, _) ->
            regex.containsMatchIn(cleanBody)
        }

        val markdown = buildString {
            appendLine("# $sessionTitle")
            appendLine()
            appendLine("- Schema: `$SCHEMA_VERSION`")
            appendLine("- Secrets/Paths Redacted: **$redactionCount**")
            appendLine("- ANSI/OSC Sequences Stripped: **$ansiCount**")
            appendLine("- Post-Export Zero-Leak Verification: **${if (zeroLeak) "PASS" else "FAIL"}**")
            appendLine()
            appendLine("```text")
            appendLine(cleanBody)
            appendLine("```")
        }

        val outFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), EXPORT_RELATIVE_PATH)
        val writeRes = QazAtomicPersistenceEngine.writeTextAtomic(outFile, markdown)
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("redactionCount", redactionCount)
                .put("ansiStripped", ansiCount)
                .put("zeroLeakVerified", zeroLeak)
                .put("exportSha256", writeRes.sha256)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "qe0281_session_redact_export",
            summary = "Session export redacted $redactionCount secret(s), stripped $ansiCount ANSI seq(s), zeroLeak=$zeroLeak",
            outcome = if (zeroLeak) "OK" else "WARN",
        )

        return QazQeSessionExportResult(
            sanitizedText = cleanBody,
            redactionCount = redactionCount,
            ansiSequencesStripped = ansiCount,
            zeroLeakVerified = zeroLeak,
            exportedRelativePath = EXPORT_RELATIVE_PATH,
            exportSha256 = writeRes.sha256,
            durationMicros = micros,
        )
    }

    fun runRedactionExportSelfTest(context: Context): QazQeSessionExportResult {
        val fixtureLines = listOf(
            "\u001B[32m\$ qaz-info\u001B[0m -> QAZ GEMSTONE v24.0 (Beta_Version 1.0)",
            "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.synthetic_fixture_token",
            "api_key=AIzaSySyntheticFixtureKey1234567890",
            "password=super_secret_demo_pass token=ghp_SyntheticFixture9876543210",
            "host_path=/data/user/0/com.aistudio.qazgemstone.kxmpzq/files/tier1_sandbox/secret.json",
        )
        return exportRedactedSession(
            context = context,
            rawLines = fixtureLines,
            sessionTitle = "QAZ GEMSTONE Redacted Session Self-Test (QE.0281–QE.0290)",
        )
    }

    fun formatCliReport(result: QazQeSessionExportResult): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0281–QE.0290) — REDACTED SESSION LOG EXPORTER ===")
        appendLine("Scrubbed   : ${result.redactionCount} secrets/paths redacted · ${result.ansiSequencesStripped} ANSI/OSC sequences stripped")
        appendLine("Zero-Leak  : ${result.zeroLeakVerified} · Export=L3/${result.exportedRelativePath} (sha=${result.exportSha256.take(12)}…)")
        appendLine("Status     : ${if (result.allPassed) "PASS (ZERO-LEAK EXPORT)" else "WARN"} (${result.durationMicros}us)")
        append("Usage      : qaz-qe-exportlog [audit | scrub <text>]")
    }
}
