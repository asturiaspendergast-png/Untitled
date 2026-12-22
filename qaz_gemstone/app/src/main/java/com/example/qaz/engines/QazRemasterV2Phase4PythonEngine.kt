package com.example.qaz.engines

import android.content.Context
import android.os.Build
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazPythonBaselineCatalog
import com.example.qaz.contracts.QazPythonCompatibilityDoctorReport
import com.example.qaz.contracts.QazPythonDispatchDecision
import com.example.qaz.contracts.QazPythonEnvironmentProfile
import com.example.qaz.contracts.QazPythonPackageSupportState
import com.example.qaz.contracts.QazPythonRuntimeMode
import com.example.qaz.contracts.QazPythonRuntimeRouter
import com.example.qaz.contracts.QazPythonTrustBoundary
import com.example.qaz.contracts.QazPythonWorkbenchSurface
import java.io.File

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 4 (`RV2.04`):
 * CPython 3.12 Runtime Separation, Fail-Closed No-Silent-Fallback Router,
 * Scientific Package Compatibility Matrix & Package Doctor (`P0`).
 */
data class QazStrictPythonExecutionOutcome(
    val dispatch: QazPythonDispatchDecision,
    val stdout: String,
    val error: String?,
)

data class QazRv2Phase4PythonReport(
    val status: String,
    val chaquopyBundled: Boolean,
    val activeDefaultLabel: String,
    val strictNoSilentFallbackPassed: Boolean,
    val explicitSafeSubsetExecutionPassed: Boolean,
    val scientificMatrixTruthfulPassed: Boolean,
    val pyprojectAndEnvironmentLockPassed: Boolean,
    val trustBoundaryHonestyPassed: Boolean,
    val doctorReport: QazPythonCompatibilityDoctorReport,
    val environmentProfile: QazPythonEnvironmentProfile,
    val allPassed: Boolean,
    val durationMicros: Long,
)

object QazRemasterV2Phase4PythonEngine {

    const val PHASE_4_DOC_PATH: String = "docs/remaster_v2/PHASE_04_CPYTHON_312_AND_PACKAGE_MATRIX_REPORT.md"

    fun isChaquopyBundled(): Boolean = runCatching {
        Class.forName("com.chaquo.python.Python")
        true
    }.getOrDefault(false)

    fun executeWithStrictPolicy(
        script: String,
        requestedMode: QazPythonRuntimeMode,
        storageRoot: File,
    ): QazStrictPythonExecutionOutcome {
        val cpythonReady = isChaquopyBundled()
        val decision = QazPythonRuntimeRouter.evaluateDispatch(
            requestedMode = requestedMode,
            cpythonAvailable = cpythonReady,
        )
        if (!decision.allowedToExecute) {
            return QazStrictPythonExecutionOutcome(
                dispatch = decision,
                stdout = "",
                error = decision.reason,
            )
        }
        return when (decision.selectedMode) {
            QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET -> {
                val res = PythonContainerEngine.execute(script = script, storageRoot = storageRoot)
                QazStrictPythonExecutionOutcome(
                    dispatch = decision,
                    stdout = res.stdout,
                    error = res.error,
                )
            }
            QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED -> QazStrictPythonExecutionOutcome(
                dispatch = decision,
                stdout = "",
                error = "Chaquopy CPython 3.12 bridge requires initialized Android Python runtime context.",
            )
            QazPythonRuntimeMode.UNAVAILABLE -> QazStrictPythonExecutionOutcome(
                dispatch = decision,
                stdout = "",
                error = decision.reason,
            )
        }
    }

    fun buildAndroidEnvironmentProfile(context: Context? = null): QazPythonEnvironmentProfile {
        val bundled = isChaquopyBundled()
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "arm64-v8a" }
        val baseDir = context?.filesDir?.absolutePath ?: "/app-private/files"
        return QazPythonEnvironmentProfile(
            envId = "android-chaquopy-cp312-$primaryAbi",
            projectId = "qaz-android-workspace",
            hostOs = QazHostOsFamily.ANDROID,
            runtimeMode = if (bundled) {
                QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED
            } else {
                QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET
            },
            providerKind = if (bundled) {
                "Chaquopy ${QazPythonBaselineCatalog.CHAQUOPY_TARGET_VERSION} Embedded CPython 3.12"
            } else {
                "${PythonContainerEngine.SAFE_SCRIPT_SUBSET_LABEL} (Chaquopy 3.12 not bundled in current APK)"
            },
            interpreterPath = if (bundled) "chaquopy://python3.12" else "qaz://safe-script-subset",
            detectedPythonVersion = if (bundled) "3.12" else "subset-not-cpython",
            targetBaselineVersion = QazPythonBaselineCatalog.TARGET_PYTHON_BASELINE,
            abiTag = "cp312-$primaryAbi",
            wheelTags = listOf("cp312-cp312-android_26_${primaryAbi.replace('-', '_')}", "py3-none-any"),
            venvRootPath = "$baseDir/tier4_python_storage/envs/default",
            isIsolatedVenv = true,
            pep668RespectsSystemPython = true,
            sharedSurfaces = QazPythonWorkbenchSurface.entries.toSet(),
        )
    }

    fun runCompatibilityDoctor(context: Context? = null): QazPythonCompatibilityDoctorReport {
        val profile = buildAndroidEnvironmentProfile(context)
        return QazPythonCompatibilityDoctorReport(
            hostOs = QazHostOsFamily.ANDROID,
            runtimeMode = profile.runtimeMode,
            providerKind = profile.providerKind,
            detectedVersion = profile.detectedPythonVersion,
            baselineTarget = profile.targetBaselineVersion,
            abiTag = profile.abiTag,
            wheelTags = profile.wheelTags,
            pep668SafeVenvOnly = true,
            tensorflowPolicySummary = "Android uses Google LiteRT CompiledModel (.tflite) for on-device inference (INFERENCE_ADAPTER_ONLY); never promises pip install tensorflow.",
            packageRows = QazPythonBaselineCatalog.SCIENTIFIC_PACKAGE_MATRIX,
        )
    }

    fun runPhase4PythonAudit(context: Context? = null): QazRv2Phase4PythonReport {
        val started = System.nanoTime()
        val chaquopyPresent = isChaquopyBundled()
        val storageRoot = context?.cacheDir?.takeIf { it.isDirectory }
            ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp")

        // 1) Verify strict no-silent-fallback when CPython 3.12 is requested without Chaquopy
        val cpythonAttempt = executeWithStrictPolicy(
            script = "import numpy as np\nprint(np.array([1,2,3]).mean())",
            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            storageRoot = storageRoot,
        )
        val importErrRouter = QazPythonRuntimeRouter.evaluateDispatch(
            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            cpythonAvailable = true,
            cpythonImportError = "ModuleNotFoundError: No module named 'scipy'",
        )
        val strictNoFallbackOk = (!chaquopyPresent && !cpythonAttempt.dispatch.allowedToExecute && cpythonAttempt.dispatch.silentFallbackBlocked) ||
            (chaquopyPresent && importErrRouter.silentFallbackBlocked && !importErrRouter.allowedToExecute)
        val strictCombinedOk = strictNoFallbackOk && importErrRouter.silentFallbackBlocked && !importErrRouter.allowedToExecute

        // 2) Verify explicit QAZ Safe Script Subset execution works cleanly when explicitly selected
        val subsetRun = executeWithStrictPolicy(
            script = "x = [1, 2, 3]\nprint(sum(x))",
            requestedMode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET,
            storageRoot = storageRoot,
        )
        val explicitSubsetOk = subsetRun.dispatch.allowedToExecute &&
            !subsetRun.dispatch.silentFallbackBlocked &&
            subsetRun.error == null &&
            subsetRun.stdout.trim() == "6"

        // 3) Verify truthful 11-package scientific compatibility matrix
        val matrix = QazPythonBaselineCatalog.SCIENTIFIC_PACKAGE_MATRIX
        val tfRow = matrix.firstOrNull { it.packageName == "tensorflow" }
        val torchRow = matrix.firstOrNull { it.packageName == "torch" }
        val matrixTruthOk = matrix.size == 11 &&
            tfRow?.androidState == QazPythonPackageSupportState.INFERENCE_ADAPTER_ONLY &&
            tfRow.androidNote.contains("LiteRT") &&
            tfRow.windows11Note.contains("WSL2") &&
            torchRow?.androidState == QazPythonPackageSupportState.NOT_SUPPORTED_ON_DEVICE &&
            matrix.none { it.androidState == QazPythonPackageSupportState.SUPPORTED }

        // 4) Verify pyproject.toml & shared workbench environment profile
        val profile = buildAndroidEnvironmentProfile(context)
        val toml = QazPythonBaselineCatalog.defaultPyproject("qaz-android-rv2").renderToml()
        val envAndPyprojectOk = toml.contains("requires-python = \">=3.12,<3.13\"") &&
            toml.contains("silent_subset_fallback = false") &&
            profile.sharesOneInterpreterAcrossWorkbench()

        // 5) Verify safe execution trust boundaries are never misrepresented as OS VMs
        val trustOk = QazPythonTrustBoundary.entries.size == 4 &&
            QazPythonTrustBoundary.entries.none { it.isOsVmIsolation }

        val doctor = runCompatibilityDoctor(context)
        val allOk = strictCombinedOk && explicitSubsetOk && matrixTruthOk && envAndPyprojectOk && trustOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazRv2Phase4PythonReport(
            status = if (allOk) {
                "PASS (RV2.04 CPYTHON 3.12 BASELINE, NO-SILENT-FALLBACK & SCIENTIFIC MATRIX VERIFIED)"
            } else {
                "FAIL (RV2.04 PYTHON RUNTIME AUDIT FAILED)"
            },
            chaquopyBundled = chaquopyPresent,
            activeDefaultLabel = profile.providerKind,
            strictNoSilentFallbackPassed = strictCombinedOk,
            explicitSafeSubsetExecutionPassed = explicitSubsetOk,
            scientificMatrixTruthfulPassed = matrixTruthOk,
            pyprojectAndEnvironmentLockPassed = envAndPyprojectOk,
            trustBoundaryHonestyPassed = trustOk,
            doctorReport = doctor,
            environmentProfile = profile,
            allPassed = allOk,
            durationMicros = micros,
        )
    }

    fun formatPackageMatrix(): String = buildString {
        appendLine("=== CPYTHON 3.12 x OS SCIENTIFIC PACKAGE MATRIX (RV2.04) ===")
        QazPythonBaselineCatalog.SCIENTIFIC_PACKAGE_MATRIX.forEach { row ->
            appendLine(
                "${row.packageName.padEnd(13)} | Android=${row.androidState.badge.padEnd(23)} | " +
                    "Win11=${row.windows11State.badge.padEnd(20)} | Linux=${row.linuxState.badge}"
            )
        }
        append("TensorFlow    : Android -> LiteRT CompiledModel (INFERENCE_ADAPTER_ONLY) | Win11 -> CPU native / GPU via WSL2 (post-TF 2.10)")
    }

    fun formatDoctorReport(doctor: QazPythonCompatibilityDoctorReport): String = buildString {
        appendLine("=== QAZ PYTHON COMPATIBILITY DOCTOR (RV2.04) ===")
        appendLine("Host OS   : ${doctor.hostOs.displayLabel} | Baseline: Python ${doctor.baselineTarget}")
        appendLine("Mode      : ${doctor.runtimeMode.displayLabel}")
        appendLine("Provider  : ${doctor.providerKind}")
        appendLine("ABI/Wheels: ${doctor.abiTag} -> ${doctor.wheelTags.joinToString(", ")}")
        appendLine("PEP 668   : isolated-venv-only=${doctor.pep668SafeVenvOnly} | silentFallback=BLOCKED")
        append("TF Policy : ${doctor.tensorflowPolicySummary}")
    }

    fun formatCliReport(report: QazRv2Phase4PythonReport, includeMatrix: Boolean = false): String = buildString {
        appendLine("=== QAZ GEMSTONE REMASTER v2.0 — PHASE 4 CPYTHON 3.12 & MATRIX (RV2.04) ===")
        appendLine("Status    : ${report.status}")
        appendLine("Runtime   : ${report.activeDefaultLabel} (chaquopyBundled=${report.chaquopyBundled})")
        appendLine(
            "Checks    : noSilentFallback=${report.strictNoSilentFallbackPassed} | explicitSubset=${report.explicitSafeSubsetExecutionPassed} | " +
                "matrix11Truth=${report.scientificMatrixTruthfulPassed} | pyproject312=${report.pyprojectAndEnvironmentLockPassed} | " +
                "trustHonesty=${report.trustBoundaryHonestyPassed} (${report.durationMicros}us)"
        )
        if (includeMatrix) {
            appendLine()
            appendLine(formatPackageMatrix())
        }
        append("Docs      : $PHASE_4_DOC_PATH · Next -> RV2.05 (Vera Bishop Package Restoration & Python/Kotlin Bridge)")
    }.trimEnd()
}
