package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

data class QazPythonExecutionBudget(
    val thermalProfile: String,
    val maxSteps: Int,
    val maxElapsedMs: Long,
    val maxOutputChars: Int,
)

data class QazPythonBudgetProfileReport(
    val activeBudget: QazPythonExecutionBudget,
    val nominalWorkloadPassed: Boolean,
    val nominalElapsedMicros: Long,
    val runawayLoopHalted: Boolean,
    val runawayErrorDetail: String,
    val cooperativeCancelHalted: Boolean,
    val exportedProfileFile: File?,
) {
    val allPassed: Boolean
        get() = nominalWorkloadPassed && runawayLoopHalted && cooperativeCancelHalted
}

/**
 * QE.0141–QE.0150 [python_budget]: Deterministic Execution Budget & Step Profiling Engine.
 *
 * Computes thermal-governed Python execution step, wall-clock timeout, and stdout caps from
 * [QazThermalAndFrameGovernor], benchmarks a nominal pure-Python computation inside
 * [PythonContainerEngine], verifies runaway-loop termination and cooperative cancellation,
 * and exports a JSON profile to `L3/reports/qe_python_budget_profile.json`.
 */
object QazPythonBudgetProfilerEngine {

    private const val STATE_FILE = "qe_python_budget_profile.json"

    private fun stateFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), STATE_FILE)

    fun resolveThermalBudget(): QazPythonExecutionBudget {
        val gov = QazThermalAndFrameGovernor.state.value
        return when (gov.profile) {
            QazGovernorProfile.CRITICAL_RESCUE -> QazPythonExecutionBudget(gov.profile.label, maxSteps = 10_000, maxElapsedMs = 1_000L, maxOutputChars = 16_000)
            QazGovernorProfile.THERMAL_THROTTLE -> QazPythonExecutionBudget(gov.profile.label, maxSteps = 20_000, maxElapsedMs = 1_500L, maxOutputChars = 32_000)
            QazGovernorProfile.POWER_SAVER -> QazPythonExecutionBudget(gov.profile.label, maxSteps = 30_000, maxElapsedMs = 2_000L, maxOutputChars = 48_000)
            QazGovernorProfile.BALANCED -> QazPythonExecutionBudget(gov.profile.label, maxSteps = 45_000, maxElapsedMs = 2_500L, maxOutputChars = 64_000)
            QazGovernorProfile.OPTIMAL -> QazPythonExecutionBudget(gov.profile.label, maxSteps = 50_000, maxElapsedMs = 3_000L, maxOutputChars = 64_000)
        }
    }

    fun runBudgetProfileAndDrills(
        context: Context,
        exportReport: Boolean = true,
    ): QazPythonBudgetProfileReport {
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).apply { mkdirs() }
        val budget = resolveThermalBudget()

        // 1. Nominal deterministic workload
        val nominalScript = """
            total = 0
            for i in range(1, 51):
                total = total + i
            print(total)
        """.trimIndent()
        val t0 = System.nanoTime()
        val nominalRes = PythonContainerEngine.execute(
            script = nominalScript,
            storageRoot = tier4,
            maxSteps = budget.maxSteps,
            maxElapsedMs = budget.maxElapsedMs,
            maxOutputChars = budget.maxOutputChars,
        )
        val nominalMicros = ((System.nanoTime() - t0) / 1_000L).coerceAtLeast(1L)
        val nominalOk = nominalRes.error == null && nominalRes.stdout.trim() == "1275"

        // 2. Runaway loop step-ceiling drill (tight step ceiling = 400 so test completes in <5ms)
        val runawayScript = """
            x = 0
            while x >= 0:
                x = x + 1
        """.trimIndent()
        val runawayRes = PythonContainerEngine.execute(
            script = runawayScript,
            storageRoot = tier4,
            maxSteps = 400,
            maxElapsedMs = 1_000L,
            maxOutputChars = 4_096,
        )
        val runawayHalted = !runawayRes.error.isNullOrBlank()

        // 3. Cooperative cancel drill
        val cancelFlag = AtomicBoolean(true)
        val cancelRes = PythonContainerEngine.execute(
            script = "for i in range(100):\n    print(i)",
            storageRoot = tier4,
            maxSteps = 5_000,
            maxElapsedMs = 1_000L,
            maxOutputChars = 4_096,
            cancelFlag = cancelFlag,
        )
        val cancelHalted = !cancelRes.error.isNullOrBlank()

        val payload = JSONObject()
            .put("schema", "qaz-qe-python-budget-profile-v1")
            .put("profiledAtMs", System.currentTimeMillis())
            .put("thermalProfile", budget.thermalProfile)
            .put("maxSteps", budget.maxSteps)
            .put("maxElapsedMs", budget.maxElapsedMs)
            .put("maxOutputChars", budget.maxOutputChars)
            .put("nominalWorkloadPassed", nominalOk)
            .put("nominalElapsedMicros", nominalMicros)
            .put("runawayLoopHalted", runawayHalted)
            .put("cooperativeCancelHalted", cancelHalted)
        QazAtomicPersistenceEngine.writeJsonAtomic(stateFile(context), payload)

        val exported = if (exportReport) {
            val reportsDir = File(
                QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
                "reports",
            ).apply { mkdirs() }
            val f = File(reportsDir, "qe_python_budget_profile.json")
            QazAtomicPersistenceEngine.writeJsonAtomic(f, payload)
            f
        } else {
            null
        }

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0141_python_budget_profile",
            summary = "Python budget (${budget.thermalProfile}): cap=${budget.maxSteps} steps · nominal=$nominalOk · runawayHalted=$runawayHalted · cancel=$cancelHalted",
            outcome = if (nominalOk && runawayHalted && cancelHalted) "OK" else "WARN",
        )
        return QazPythonBudgetProfileReport(
            activeBudget = budget,
            nominalWorkloadPassed = nominalOk,
            nominalElapsedMicros = nominalMicros,
            runawayLoopHalted = runawayHalted,
            runawayErrorDetail = runawayRes.error ?: "none",
            cooperativeCancelHalted = cancelHalted,
            exportedProfileFile = exported,
        )
    }

    fun formatCliReport(report: QazPythonBudgetProfileReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0141–QE.0150) — PYTHON EXECUTION BUDGET & PROFILER ===")
        appendLine("Budget  : Thermal=${report.activeBudget.thermalProfile} · maxSteps=${report.activeBudget.maxSteps} · timeout=${report.activeBudget.maxElapsedMs}ms · stdoutCap=${report.activeBudget.maxOutputChars}c")
        appendLine("Checks  : NominalSum1..50=${report.nominalWorkloadPassed} (${report.nominalElapsedMicros}us) · RunawayHalted=${report.runawayLoopHalted} · CancelHalted=${report.cooperativeCancelHalted}")
        appendLine("Guard   : ${report.runawayErrorDetail.take(120)}")
        report.exportedProfileFile?.let { appendLine("Export  : L3/reports/${it.name}") }
        appendLine("Status  : ${if (report.allPassed) "PASS (EXECUTION BUDGET LOCKED)" else "WARN"}")
        append("Usage   : qaz-qe-pybudget [profile | drill-runaway | status]")
    }
}
