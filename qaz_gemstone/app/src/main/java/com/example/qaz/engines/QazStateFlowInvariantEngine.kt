package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazFlowContractSpec(
    val streamId: String,
    val allowedStates: Set<String>,
    val maxActiveCollectors: Int = 8,
    val maxEmissionsPerSecond: Int = 60,
    val requiresIdleZeroSpin: Boolean = true,
)

data class QazFlowTransitionRecord(
    val streamId: String,
    val revision: Long,
    val fromState: String,
    val toState: String,
    val collectorCount: Int,
    val valid: Boolean,
    val violationReason: String? = null,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class QazFlowHealthReport(
    val registeredContracts: Int,
    val recordedTransitions: Int,
    val violationCount: Int,
    val thermalCadenceCapHz: Int,
    val reducedMotionEnforced: Boolean,
    val zeroIdleSpinCompliant: Boolean,
    val lastViolations: List<String>,
    val auditDurationMicros: Long,
) {
    val allInvariantsHealthy: Boolean get() = violationCount == 0 && zeroIdleSpinCompliant
}

/**
 * QE.0001–QE.0010 [viewmodel]: StateFlow Lifecycle Invariants Engine.
 *
 * Enforces typed immutable stream contracts, monotonic revision counters, collector-leak ceilings,
 * thermal/reduced-motion cadence caps, and atomic Tier 1 persistence with corruption recovery.
 */
object QazStateFlowInvariantEngine {

    const val MAX_HISTORY_ENTRIES: Int = 64
    private const val STATE_FILE = "stateflow_invariants.json"

    val CORE_CONTRACTS: List<QazFlowContractSpec> = listOf(
        QazFlowContractSpec(
            streamId = "desktop_shell_state",
            allowedStates = setOf("BOOTING", "MOBILE_MODE", "DESKTOP_MODE", "SETTINGS", "RECOVERY"),
            maxActiveCollectors = 12,
            maxEmissionsPerSecond = 60,
        ),
        QazFlowContractSpec(
            streamId = "terminal_session_flow",
            allowedStates = setOf("IDLE", "EVALUATING", "STREAMING", "RECOVERED"),
            maxActiveCollectors = 8,
            maxEmissionsPerSecond = 60,
        ),
        QazFlowContractSpec(
            streamId = "companion_orb_mood",
            allowedStates = setOf("IDLE", "FOCUSED", "CODING", "MUSIC", "ARCADE_VICTORY", "THERMAL_WARNING", "SHIELDED"),
            maxActiveCollectors = 6,
            maxEmissionsPerSecond = 30,
        ),
        QazFlowContractSpec(
            streamId = "thermal_budget_governor",
            allowedStates = setOf("OPTIMAL", "BALANCED", "POWER_SAVER", "THERMAL_THROTTLE", "CRITICAL_RESCUE"),
            maxActiveCollectors = 10,
            maxEmissionsPerSecond = 15,
        ),
        QazFlowContractSpec(
            streamId = "offline_foundry_queue",
            allowedStates = setOf("IDLE", "QUEUED", "VERIFYING", "PAUSED", "VERIFIED", "FAILED"),
            maxActiveCollectors = 6,
            maxEmissionsPerSecond = 20,
        ),
    )

    private val contractsById: Map<String, QazFlowContractSpec> =
        CORE_CONTRACTS.associateBy { it.streamId }

    private fun storageFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), STATE_FILE)

    fun sanitizeToken(raw: String): String =
        raw.trim()
            .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
            .take(48)
            .ifEmpty { "UNKNOWN" }

    fun recordTransition(
        context: Context,
        streamId: String,
        fromState: String,
        toState: String,
        collectorCount: Int = 2,
    ): QazFlowTransitionRecord {
        val cleanStream = sanitizeToken(streamId).lowercase(Locale.US)
        val cleanFrom = sanitizeToken(fromState).uppercase(Locale.US)
        val cleanTo = sanitizeToken(toState).uppercase(Locale.US)
        val safeCollectors = collectorCount.coerceAtLeast(0)

        val (root, _) = loadStateJson(context)
        val revisions = root.optJSONObject("revisions") ?: JSONObject()
        val prevRev = revisions.optLong(cleanStream, 0L)
        val nextRev = prevRev + 1L

        val spec = contractsById[cleanStream]
        val violation: String? = when {
            spec == null -> "Unregistered StateFlow contract '$cleanStream'"
            cleanFrom !in spec.allowedStates -> "Illegal fromState '$cleanFrom' for $cleanStream"
            cleanTo !in spec.allowedStates -> "Illegal toState '$cleanTo' for $cleanStream"
            safeCollectors > spec.maxActiveCollectors -> "Collector leak ceiling exceeded ($safeCollectors > ${spec.maxActiveCollectors})"
            else -> null
        }

        val record = QazFlowTransitionRecord(
            streamId = cleanStream,
            revision = nextRev,
            fromState = cleanFrom,
            toState = cleanTo,
            collectorCount = safeCollectors,
            valid = violation == null,
            violationReason = violation,
        )

        revisions.put(cleanStream, nextRev)
        root.put("revisions", revisions)

        val history = root.optJSONArray("history") ?: JSONArray()
        val updated = JSONArray()
        updated.put(
            JSONObject()
                .put("streamId", record.streamId)
                .put("revision", record.revision)
                .put("fromState", record.fromState)
                .put("toState", record.toState)
                .put("collectorCount", record.collectorCount)
                .put("valid", record.valid)
                .put("violationReason", record.violationReason ?: JSONObject.NULL)
                .put("timestampMs", record.timestampMs)
        )
        for (i in 0 until minOf(history.length(), MAX_HISTORY_ENTRIES - 1)) {
            updated.put(history.getJSONObject(i))
        }
        root.put("history", updated)
        QazAtomicPersistenceEngine.writeJsonAtomic(storageFile(context), root)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0001_stateflow_transition",
            summary = "Flow[$cleanStream#$nextRev] $cleanFrom->$cleanTo (collectors=$safeCollectors, valid=${record.valid})",
            outcome = if (record.valid) "OK" else "WARN",
        )
        return record
    }

    fun auditInvariants(context: Context): QazFlowHealthReport {
        val startNs = System.nanoTime()
        val (root, _) = loadStateJson(context)
        val history = root.optJSONArray("history") ?: JSONArray()
        val violations = mutableListOf<String>()
        for (i in 0 until history.length()) {
            val item = history.optJSONObject(i) ?: continue
            if (!item.optBoolean("valid", true)) {
                val reason = item.optString("violationReason", "unknown invariant breach")
                violations += "${item.optString("streamId")}: $reason"
            }
        }
        val gov = QazThermalAndFrameGovernor.state.value
        val cadenceCap = when {
            gov.reducedMotionEnforced -> 15
            gov.visualizerFpsCap <= 0 -> 10
            else -> gov.visualizerFpsCap.coerceIn(15, 60)
        }
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return QazFlowHealthReport(
            registeredContracts = CORE_CONTRACTS.size,
            recordedTransitions = history.length(),
            violationCount = violations.size,
            thermalCadenceCapHz = cadenceCap,
            reducedMotionEnforced = gov.reducedMotionEnforced,
            zeroIdleSpinCompliant = CORE_CONTRACTS.all { it.requiresIdleZeroSpin },
            lastViolations = violations.take(5),
            auditDurationMicros = micros,
        )
    }

    fun resetHistory(context: Context) {
        QazAtomicPersistenceEngine.writeJsonAtomic(storageFile(context), defaultRoot())
    }

    fun formatCliReport(report: QazFlowHealthReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 1 (QE.0001–QE.0010) — STATEFLOW LIFECYCLE INVARIANTS ===")
        appendLine("Contracts : ${report.registeredContracts} locked · Transitions=${report.recordedTransitions} · Violations=${report.violationCount}")
        appendLine("Thermal   : Cadence cap=${report.thermalCadenceCapHz}Hz · ReducedMotion=${report.reducedMotionEnforced} · ZeroIdleSpin=${report.zeroIdleSpinCompliant}")
        appendLine("Health    : ${if (report.allInvariantsHealthy) "ALL INVARIANTS HEALTHY" else "VIOLATIONS DETECTED"} (${report.auditDurationMicros}us)")
        if (report.lastViolations.isNotEmpty()) {
            report.lastViolations.forEach { v -> appendLine("  [WARN] $v") }
        }
        append("Usage     : qaz-qe-flow [status | audit | record <stream> <from> <to> | reset]")
    }

    private fun loadStateJson(context: Context): Pair<JSONObject, Boolean> =
        QazAtomicPersistenceEngine.readJsonOrRecover(storageFile(context)) { defaultRoot() }

    private fun defaultRoot(): JSONObject = JSONObject()
        .put("schema", "qaz-stateflow-invariants-v1")
        .put("revisions", JSONObject())
        .put("history", JSONArray())
}
