package com.example.qaz.engines

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong

enum class QazEventDomain(val tag: String) {
    TERMINAL("terminal"),
    PYTHON("python"),
    NOTEBOOK("notebook"),
    MACRO("macro"),
    ATLAS("atlas"),
    OCARINA("ocarina"),
    COMPANION("companion"),
    ARCADE("arcade"),
    SYSTEM("system"),
}

data class QazSubsystemEvent(
    val seq: Long,
    val timestampMs: Long,
    val domain: QazEventDomain,
    val action: String,
    val summary: String,
    val outcome: String = "OK",
)

data class QazTraceReplayReport(
    val eventCount: Int,
    val domainCounts: Map<String, Int>,
    val okCount: Int,
    val errorCount: Int,
    val deterministicDigestSha256: String,
)

/**
 * Qphase 10: Unified Subsystem Event Bus & Deterministic Trace Replay.
 *
 * Bounded in-memory ring buffer (`MAX_EVENTS = 256`) capturing redacted telemetry across
 * Terminal, Python, Notebooks, Macros, Atlas, Ocarina, Companion, Arcade, and System domains.
 */
object QazSubsystemEventBus {

    const val MAX_EVENTS: Int = 256

    private val seqGen = AtomicLong(0L)
    private val lock = Any()
    private val ring = ArrayDeque<QazSubsystemEvent>(MAX_EVENTS)

    private val _events = MutableStateFlow<List<QazSubsystemEvent>>(emptyList())
    val events: StateFlow<List<QazSubsystemEvent>> = _events.asStateFlow()

    fun publish(
        domain: QazEventDomain,
        action: String,
        summary: String,
        outcome: String = "OK",
        timestampMs: Long = System.currentTimeMillis(),
    ): QazSubsystemEvent {
        val redactedSummary = redactSensitive(summary).take(240)
        val event = QazSubsystemEvent(
            seq = seqGen.incrementAndGet(),
            timestampMs = timestampMs,
            domain = domain,
            action = action.trim().ifEmpty { "event" }.take(64),
            summary = redactedSummary,
            outcome = outcome.trim().ifEmpty { "OK" }.take(24),
        )
        synchronized(lock) {
            if (ring.size >= MAX_EVENTS) ring.removeFirst()
            ring.addLast(event)
            _events.value = ring.toList()
        }
        return event
    }

    fun snapshot(domain: QazEventDomain? = null, limit: Int = MAX_EVENTS): List<QazSubsystemEvent> {
        val all = synchronized(lock) { ring.toList() }
        val filtered = if (domain == null) all else all.filter { it.domain == domain }
        return if (limit <= 0) emptyList() else filtered.takeLast(limit)
    }

    fun clear() {
        synchronized(lock) {
            ring.clear()
            _events.value = emptyList()
        }
    }

    fun exportTraceJson(domain: QazEventDomain? = null): String {
        val list = snapshot(domain)
        val arr = JSONArray()
        list.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("seq", ev.seq)
                    put("timestampMs", ev.timestampMs)
                    put("domain", ev.domain.tag)
                    put("action", ev.action)
                    put("summary", ev.summary)
                    put("outcome", ev.outcome)
                }
            )
        }
        return JSONObject().apply {
            put("format", "qaz-subsystem-trace-v1")
            put("count", list.size)
            put("events", arr)
        }.toString(2)
    }

    fun replayDeterministic(traceEvents: List<QazSubsystemEvent> = snapshot()): QazTraceReplayReport {
        val counts = linkedMapOf<String, Int>()
        var ok = 0
        var err = 0
        val canonical = StringBuilder()
        traceEvents.forEach { ev ->
            counts[ev.domain.tag] = (counts[ev.domain.tag] ?: 0) + 1
            if (ev.outcome.equals("OK", ignoreCase = true) || ev.outcome.equals("PASS", ignoreCase = true)) ok++ else err++
            canonical.append(ev.domain.tag).append('|')
                .append(ev.action).append('|')
                .append(ev.outcome).append('|')
                .append(ev.summary).append('\n')
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toString().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return QazTraceReplayReport(
            eventCount = traceEvents.size,
            domainCounts = counts,
            okCount = ok,
            errorCount = err,
            deterministicDigestSha256 = digest,
        )
    }

    fun formatStatusReport(domainFilter: String? = null, tailCount: Int = 12): String {
        val filter = domainFilter?.let { raw ->
            QazEventDomain.entries.firstOrNull { it.tag.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
        }
        val list = snapshot(filter, tailCount.coerceIn(1, MAX_EVENTS))
        val replay = replayDeterministic(snapshot(filter))
        return buildString {
            appendLine("=== QAZ SUBSYSTEM EVENT BUS (Qphase 10 · Ring ${snapshot().size}/$MAX_EVENTS) ===")
            if (filter != null) appendLine("Filter : ${filter.tag}")
            appendLine("Replay : events=${replay.eventCount} · ok=${replay.okCount} · err=${replay.errorCount} · sha256=${replay.deterministicDigestSha256.take(16)}")
            if (list.isEmpty()) {
                appendLine("  (No events recorded yet)")
            } else {
                list.forEach { ev ->
                    appendLine("  #${ev.seq.toString().padStart(3, '0')} [${ev.domain.tag.padEnd(9)}] ${ev.action} (${ev.outcome}) — ${ev.summary}")
                }
            }
            append("Commands: qaz-bus status | qaz-bus tail <N> | qaz-bus filter <domain> | qaz-bus export | qaz-bus replay | qaz-bus clear")
        }
    }

    private fun redactSensitive(raw: String): String = raw
        .replace(Regex("Bearer\\s+[A-Za-z0-9._\\-]+"), "Bearer [REDACTED]")
        .replace(Regex("AIza[0-9A-Za-z_\\-]{16,}"), "[REDACTED_KEY]")
        .replace(Regex("(?i)(api[_-]?key|token|password|secret)\\s*[:=]\\s*\\S+"), "$1=[REDACTED]")
}
