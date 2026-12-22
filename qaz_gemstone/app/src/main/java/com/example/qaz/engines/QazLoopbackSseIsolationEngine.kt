package com.example.qaz.engines

import java.net.URI

data class QazLoopbackUrlValidation(
    val url: String,
    val allowed: Boolean,
    val normalizedHost: String,
    val port: Int,
    val reason: String,
)

data class QazSseParseResult(
    val chunks: List<String>,
    val assembledText: String,
    val receivedDoneMarker: Boolean,
    val malformedLineCount: Int,
)

data class QazLoopbackSseAuditReport(
    val schemaVersion: String,
    val loopbackHostsAllowed: Boolean,
    val externalHostsBlocked: Boolean,
    val ssrfMetadataBlocked: Boolean,
    val userinfoSmugglingBlocked: Boolean,
    val sseStreamingVerified: Boolean,
    val assembledPreview: String,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0411–QE.0420 [loopback_ai]: Loopback 127.0.0.1 Bridge Isolation & SSE Streaming Engine.
 *
 * Strictly restricts local LLM HTTP/SSE endpoints to loopback interfaces (127.0.0.1, localhost, ::1),
 * blocks LAN/cloud/SSRF/userinfo smuggling URLs, and parses OpenAI/Ollama SSE streams deterministically.
 */
object QazLoopbackSseIsolationEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-loopback-sse-v1"
    private val ALLOWED_LOOPBACK_HOSTS = setOf("127.0.0.1", "localhost", "::1", "[::1]")
    private val ALLOWED_SCHEMES = setOf("http", "https")

    fun validateEndpointUrl(rawUrl: String): QazLoopbackUrlValidation {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return QazLoopbackUrlValidation(trimmed, false, "", -1, "Empty endpoint URL")
        }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return QazLoopbackUrlValidation(trimmed, false, "", -1, "Malformed URI syntax")
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme !in ALLOWED_SCHEMES) {
            return QazLoopbackUrlValidation(trimmed, false, uri.host.orEmpty(), uri.port, "Disallowed scheme '$scheme'")
        }
        if (!uri.rawUserInfo.isNullOrEmpty() || trimmed.contains("@")) {
            return QazLoopbackUrlValidation(trimmed, false, uri.host.orEmpty(), uri.port, "Userinfo '@' smuggling blocked")
        }
        val host = uri.host?.lowercase().orEmpty()
        if (host !in ALLOWED_LOOPBACK_HOSTS) {
            return QazLoopbackUrlValidation(trimmed, false, host, uri.port, "Non-loopback host '$host' blocked by offline-only policy")
        }
        val effectivePort = if (uri.port == -1) (if (scheme == "https") 443 else 80) else uri.port
        if (effectivePort !in 1..65535) {
            return QazLoopbackUrlValidation(trimmed, false, host, effectivePort, "Port out of valid range 1..65535")
        }
        return QazLoopbackUrlValidation(trimmed, true, host, effectivePort, "Verified loopback endpoint ($host:$effectivePort)")
    }

    fun parseSseStream(rawStream: String): QazSseParseResult {
        val chunks = mutableListOf<String>()
        var doneSeen = false
        var malformed = 0
        val contentRegex = Regex("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
        val responseRegex = Regex("\"response\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")

        rawStream.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith(":")) return@forEach
            if (!line.startsWith("data:")) {
                if (line.startsWith("{")) {
                    val m = responseRegex.find(line) ?: contentRegex.find(line)
                    if (m != null) chunks += unescapeJson(m.groupValues[1])
                    else malformed++
                }
                return@forEach
            }
            val payload = line.removePrefix("data:").trim()
            if (payload == "[DONE]") {
                doneSeen = true
                return@forEach
            }
            val match = contentRegex.find(payload) ?: responseRegex.find(payload)
            if (match != null) {
                chunks += unescapeJson(match.groupValues[1])
            } else {
                malformed++
            }
        }
        return QazSseParseResult(
            chunks = chunks,
            assembledText = chunks.joinToString(""),
            receivedDoneMarker = doneSeen,
            malformedLineCount = malformed,
        )
    }

    private fun unescapeJson(s: String): String = s
        .replace("\\n", "\n")
        .replace("\\t", "\t")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")

    fun runLoopbackAndSseAudit(): QazLoopbackSseAuditReport {
        val started = System.nanoTime()

        val loopbackAllowed = listOf(
            "http://127.0.0.1:11434/v1/chat/completions",
            "http://localhost:8080/completion",
            "http://[::1]:1234/v1/models",
        ).all { validateEndpointUrl(it).allowed }

        val externalBlocked = listOf(
            "https://api.openai.com/v1/chat/completions",
            "http://192.168.1.50:11434/v1/models",
            "http://0.0.0.0:11434/v1/models",
            "file:///etc/passwd",
        ).all { !validateEndpointUrl(it).allowed }

        val ssrfBlocked = listOf(
            "http://169.254.169.254/latest/meta-data/",
            "http://10.0.0.1:8080/v1/models",
        ).all { !validateEndpointUrl(it).allowed }

        val userinfoBlocked = !validateEndpointUrl("http://127.0.0.1@evil.example:11434/v1/models").allowed

        val sampleSse = """
            data: {"choices":[{"delta":{"content":"QAZ "}}]}

            data: {"choices":[{"delta":{"content":"Gemstone "}}]}

            data: {"choices":[{"delta":{"content":"offline SSE OK"}}]}

            data: [DONE]
        """.trimIndent()
        val parsed = parseSseStream(sampleSse)
        val sseOk = parsed.assembledText == "QAZ Gemstone offline SSE OK" &&
            parsed.receivedDoneMarker &&
            parsed.malformedLineCount == 0

        val passed = loopbackAllowed && externalBlocked && ssrfBlocked && userinfoBlocked && sseOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazLoopbackSseAuditReport(
            schemaVersion = SCHEMA_VERSION,
            loopbackHostsAllowed = loopbackAllowed,
            externalHostsBlocked = externalBlocked,
            ssrfMetadataBlocked = ssrfBlocked,
            userinfoSmugglingBlocked = userinfoBlocked,
            sseStreamingVerified = sseOk,
            assembledPreview = parsed.assembledText,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazLoopbackSseAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 5 (QE.0411–QE.0420) — LOOPBACK 127.0.0.1 & SSE BRIDGE ===")
        appendLine("Schema      : ${report.schemaVersion}")
        appendLine("Status      : ${if (report.allPassed) "PASS (LOOPBACK ISOLATED)" else "FAIL"}")
        appendLine("Guards      : loopbackAllowed=${report.loopbackHostsAllowed} · externalBlocked=${report.externalHostsBlocked} · ssrfBlocked=${report.ssrfMetadataBlocked} · userinfoBlocked=${report.userinfoSmugglingBlocked}")
        appendLine("SSE Stream  : verified=${report.sseStreamingVerified} · assembled=\"${report.assembledPreview}\"")
        append("Duration    : ${report.durationMicros}us · Usage: qaz-qe-loopback [audit|check <url>]")
    }
}
