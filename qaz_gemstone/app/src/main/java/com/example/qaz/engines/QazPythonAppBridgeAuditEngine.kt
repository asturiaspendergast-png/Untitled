package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazBridgeBindingCheck(
    val moduleName: String,
    val passed: Boolean,
    val invariantSummary: String,
)

data class QazPythonAppBridgeAuditReport(
    val checks: List<QazBridgeBindingCheck>,
    val failClosedUnknownRejected: Boolean,
    val auditFile: File,
    val durationMicros: Long,
) {
    val passedCount: Int get() = checks.count { it.passed }
    val allPassed: Boolean get() = checks.size == 6 && checks.all { it.passed } && failClosedUnknownRejected
}

/**
 * QE.0131–QE.0140 [python_bridge]: App-Bridge Module Bindings Audit Engine.
 *
 * Contract-verifies all 6 QAZ app-native Python bridge modules (`qaz_atlas`, `qaz_ocarina`,
 * `qaz_gems`, `qaz_desktop`, `qaz_phase`, `qaz_telemetry`), confirming Mascot Style vs Mood
 * orthogonality, zero raw Ocarina audio persistence, Hidden GEMS desktop isolation,
 * Mobile vs Desktop Mode boundary, and fail-closed unknown attribute rejection.
 */
object QazPythonAppBridgeAuditEngine {

    private const val AUDIT_FILE = "qe_python_app_bridge_audit.json"

    val APP_BRIDGE_MODULES: List<String> = listOf(
        "qaz_atlas",
        "qaz_ocarina",
        "qaz_gems",
        "qaz_desktop",
        "qaz_phase",
        "qaz_telemetry",
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun runBridgeBindingsAudit(context: Context): QazPythonAppBridgeAuditReport {
        val startNs = System.nanoTime()
        val checks = mutableListOf<QazBridgeBindingCheck>()

        // 1. qaz_atlas
        val atlasCheck = runCatching {
            val status = QazPythonModuleCatalog.dispatch("qaz_atlas", "status", emptyList(), context) as Map<*, *>
            val families = QazPythonModuleCatalog.dispatch("qaz_atlas", "families", emptyList(), context) as List<*>
            val styles = QazPythonModuleCatalog.dispatch("qaz_atlas", "list_styles", emptyList(), context) as List<*>
            val ok = status["sheets"] == 7L &&
                status["entries"] == 190L &&
                status["orthogonal_mood_vs_style"] == true &&
                families.size == 5 &&
                styles.isNotEmpty()
            QazBridgeBindingCheck(
                moduleName = "qaz_atlas",
                passed = ok,
                invariantSummary = "7 sheets / 190 entries · orthogonal mood vs style=${status["orthogonal_mood_vs_style"]} · ${styles.size} styles",
            )
        }.getOrElse { QazBridgeBindingCheck("qaz_atlas", false, "Error: ${it.message}") }
        checks += atlasCheck

        // 2. qaz_ocarina
        val ocarinaCheck = runCatching {
            val notes = QazPythonModuleCatalog.dispatch("qaz_ocarina", "notes", emptyList(), context) as List<*>
            val privacy = QazPythonModuleCatalog.dispatch("qaz_ocarina", "privacy_contract", emptyList(), context) as Map<*, *>
            val c5Hz = (QazPythonModuleCatalog.dispatch("qaz_ocarina", "note_hz", listOf("c5"), context) as Number).toDouble()
            val ok = notes.isNotEmpty() &&
                privacy["touch_only_default"] == true &&
                privacy["stored_raw_audio_files"] == 0L &&
                c5Hz in 500.0..540.0
            QazBridgeBindingCheck(
                moduleName = "qaz_ocarina",
                passed = ok,
                invariantSummary = "${notes.size} notes · touchOnly=${privacy["touch_only_default"]} · storedRawAudio=${privacy["stored_raw_audio_files"]}",
            )
        }.getOrElse { QazBridgeBindingCheck("qaz_ocarina", false, "Error: ${it.message}") }
        checks += ocarinaCheck

        // 3. qaz_gems
        val gemsCheck = runCatching {
            val rules = QazPythonModuleCatalog.dispatch("qaz_gems", "rules", emptyList(), context) as Map<*, *>
            val aliens = QazPythonModuleCatalog.dispatch("qaz_gems", "alien_families", emptyList(), context) as List<*>
            val ok = rules["capture_threshold_hits"] == 5L &&
                rules["mutates_real_desktop_shortcuts"] == false &&
                rules["hud_restricted_to_gameplay"] == true &&
                aliens.size == 4
            QazBridgeBindingCheck(
                moduleName = "qaz_gems",
                passed = ok,
                invariantSummary = "5-hit capture · mutatesRealDesktop=${rules["mutates_real_desktop_shortcuts"]} · ${aliens.size} alien families",
            )
        }.getOrElse { QazBridgeBindingCheck("qaz_gems", false, "Error: ${it.message}") }
        checks += gemsCheck

        // 4. qaz_desktop
        val desktopCheck = runCatching {
            val presets = QazPythonModuleCatalog.dispatch("qaz_desktop", "presets", emptyList(), context) as List<*>
            val packs = QazPythonModuleCatalog.dispatch("qaz_desktop", "icon_packs", emptyList(), context) as List<*>
            val modeRules = QazPythonModuleCatalog.dispatch("qaz_desktop", "mode_rules", emptyList(), context) as Map<*, *>
            val ok = presets.size >= 3 &&
                packs.size >= 4 &&
                modeRules["mobile_default"] == true &&
                modeRules["movable_grid_icons_in_desktop_only"] == true
            QazBridgeBindingCheck(
                moduleName = "qaz_desktop",
                passed = ok,
                invariantSummary = "${presets.size} presets · ${packs.size} icon packs · desktopOnlyDrag=${modeRules["movable_grid_icons_in_desktop_only"]}",
            )
        }.getOrElse { QazBridgeBindingCheck("qaz_desktop", false, "Error: ${it.message}") }
        checks += desktopCheck

        // 5. qaz_phase
        val phaseCheck = runCatching {
            val summary = QazPythonModuleCatalog.dispatch("qaz_phase", "summary", emptyList(), context) as Map<*, *>
            val ok = summary["qphase_completed"] == 50L &&
                (summary["q_evolution_completed_steps"] as? Number)?.toLong()?.let { it >= 100L } == true
            QazBridgeBindingCheck(
                moduleName = "qaz_phase",
                passed = ok,
                invariantSummary = "Qphase=${summary["qphase_completed"]}/50 · QE steps=${summary["q_evolution_completed_steps"]}/1000",
            )
        }.getOrElse { QazBridgeBindingCheck("qaz_phase", false, "Error: ${it.message}") }
        checks += phaseCheck

        // 6. qaz_telemetry
        val telemetryCheck = runCatching {
            val ver = QazPythonModuleCatalog.dispatch("qaz_telemetry", "version_check", emptyList(), context) as Map<*, *>
            val mem = QazPythonModuleCatalog.dispatch("qaz_telemetry", "memory_mb", emptyList(), context) as Map<*, *>
            val disclosure = QazPythonModuleCatalog.dispatch("qaz_telemetry", "honest_disclosure", emptyList(), context).toString()
            val ok = ver["passed"] == true &&
                (mem["max_mb"] as? Number)?.toLong()?.let { it > 0L } == true &&
                disclosure.contains("UNAVAILABLE")
            QazBridgeBindingCheck(
                moduleName = "qaz_telemetry",
                passed = ok,
                invariantSummary = "versionPassed=${ver["passed"]} · honestDisclosure=true",
            )
        }.getOrElse { QazBridgeBindingCheck("qaz_telemetry", false, "Error: ${it.message}") }
        checks += telemetryCheck

        val unknownRejected = runCatching {
            QazPythonModuleCatalog.dispatch("qaz_atlas", "mutate_private_state", emptyList(), context)
        }.isFailure

        val file = auditFile(context)
        val payload = JSONObject()
            .put("schema", "qaz-qe-python-app-bridge-v1")
            .put("auditedAtMs", System.currentTimeMillis())
            .put("failClosedUnknownRejected", unknownRejected)
            .put(
                "checks",
                JSONArray().apply {
                    checks.forEach { c ->
                        put(
                            JSONObject()
                                .put("module", c.moduleName)
                                .put("passed", c.passed)
                                .put("summary", c.invariantSummary)
                        )
                    }
                }
            )
        QazAtomicPersistenceEngine.writeJsonAtomic(file, payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0131_app_bridge_audit",
            summary = "App bridges: ${checks.count { it.passed }}/${checks.size} modules PASSED · unknownRejected=$unknownRejected",
            outcome = if (checks.all { it.passed } && unknownRejected) "OK" else "WARN",
        )
        return QazPythonAppBridgeAuditReport(
            checks = checks,
            failClosedUnknownRejected = unknownRejected,
            auditFile = file,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazPythonAppBridgeAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0131–QE.0140) — APP-BRIDGE MODULE BINDINGS ===")
        appendLine("Result   : ${report.passedCount}/${report.checks.size} bridges PASSED · Fail-closed=${report.failClosedUnknownRejected} (${report.durationMicros}us)")
        report.checks.forEach { c ->
            val tag = if (c.passed) "[PASS]" else "[FAIL]"
            appendLine("  $tag ${c.moduleName.padEnd(14)} — ${c.invariantSummary}")
        }
        append("Usage    : qaz-qe-pybridge [audit | status]")
    }
}
