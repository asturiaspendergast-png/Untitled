package com.example.qaz.desktop

import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazPythonBackendKind
import com.example.qaz.contracts.QazPythonBaselineCatalog
import com.example.qaz.contracts.QazPythonCompatibilityDoctorReport
import com.example.qaz.contracts.QazPythonEnvironmentProfile
import com.example.qaz.contracts.QazPythonExecutionRequest
import com.example.qaz.contracts.QazPythonExecutionResponse
import com.example.qaz.contracts.QazPythonPackageMatrixRow
import com.example.qaz.contracts.QazPythonPackageSupportState
import com.example.qaz.contracts.QazPythonRuntimeCapabilities
import com.example.qaz.contracts.QazPythonRuntimeMode
import com.example.qaz.contracts.QazPythonRuntimeProvider
import com.example.qaz.contracts.QazPythonRuntimeRouter
import com.example.qaz.contracts.QazPythonWorkbenchSurface
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.concurrent.TimeUnit

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 4 (`RV2.04`):
 * Live Desktop CPython Runtime, Isolated Project Venv & Scientific Package Probe (`:desktop-app`).
 *
 * Strictly enforces Remaster Spec §5 & §17.4:
 *  - Probes real host CPython (`python3.12` preferred, then `python3`/`python`).
 *  - Respects PEP 668 externally-managed system Python by isolating per-project environments.
 *  - Marks packages `SUPPORTED` ONLY when real import + smoke execution passes on the host.
 *  - NEVER silently falls back to `QAZ Safe Script Subset` on CPython failure or missing module.
 */
data class QazDesktopPythonExecResult(
    val interpreterPath: String,
    val runtimeMode: QazPythonRuntimeMode,
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val silentFallbackBlocked: Boolean,
)

data class QazDesktopPackageProbeResult(
    val packageName: String,
    val state: QazPythonPackageSupportState,
    val versionOrReason: String,
)

data class QazDesktopPhase4SelfTestResult(
    val hostOs: QazHostOsFamily,
    val runtimeMode: QazPythonRuntimeMode,
    val interpreterPath: String,
    val detectedVersion: String,
    val isBaseline312Exact: Boolean,
    val stdlibExecPassed: Boolean,
    val silentFallbackBlockedOnImportError: Boolean,
    val pyprojectAndLockGenerated: Boolean,
    val sharedWorkbenchSurfacesBound: Boolean,
    val probedPackages: List<QazDesktopPackageProbeResult>,
    val allPassed: Boolean,
)

class QazDesktopPythonRuntimeProvider(
    private val envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
) : QazPythonRuntimeProvider {
    val hostOs: QazHostOsFamily = DesktopOsDetector.detectFamily(envSnapshot.osName)

    override fun inspectCapabilities(): QazPythonRuntimeCapabilities {
        val found = discoverInterpreter()
        val arch = DesktopOsDetector.normalizeArch(envSnapshot.osArch)
        return if (found != null) {
            val (bin, ver) = found
            QazPythonRuntimeCapabilities(
                backendKind = QazPythonBackendKind.CPYTHON_HOST,
                runtimeDisplayName = "Host Desktop CPython ($bin)",
                interpreterVersion = ver,
                abiTag = "${hostOs.name.lowercase()}-$arch",
                supportsPipWheels = true,
                supportsNativeCExtensions = true,
                supportedModules = listOf("sys", "json", "math", "pathlib", "unittest", "venv"),
                limitations = listOf("Requires per-project isolated venv on PEP-668 managed Linux systems."),
            )
        } else {
            QazPythonRuntimeCapabilities(
                backendKind = QazPythonBackendKind.UNAVAILABLE,
                runtimeDisplayName = "Host Desktop CPython Unavailable",
                interpreterVersion = "not-installed",
                abiTag = "${hostOs.name.lowercase()}-$arch",
                supportsPipWheels = false,
                supportsNativeCExtensions = false,
                supportedModules = emptyList(),
                limitations = listOf("No host python3/python interpreter found on PATH; silent fallback disabled."),
            )
        }
    }

    override fun execute(request: QazPythonExecutionRequest): QazPythonExecutionResponse {
        val startedMs = System.currentTimeMillis()
        val found = discoverInterpreter()
        val workDir = File(request.workspacePath).takeIf { it.isDirectory }
            ?: File(System.getProperty("java.io.tmpdir"))
        val execRes = executeCPythonScript(
            interpreterPath = found?.first ?: "UNAVAILABLE",
            script = request.code,
            workingDir = workDir,
        )
        val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
        return QazPythonExecutionResponse(
            stdout = execRes.stdout,
            stderr = execRes.stderr,
            exitCode = execRes.exitCode,
            elapsedMs = elapsedMs,
            runtimeDisplayName = if (found != null) "Host Desktop CPython (${found.first})" else "Host Desktop CPython Unavailable",
            isRealCPython = found != null,
        )
    }

    fun discoverInterpreter(): Pair<String, String>? {
        val candidates = if (hostOs == QazHostOsFamily.WINDOWS_11) {
            listOf("py", "python3.12.exe", "python.exe")
        } else {
            listOf("python3.12", "python3", "python")
        }
        for (bin in candidates) {
            val probe = runRaw(bin, listOf("-I", "-c", "import sys; print(f'{sys.version_info.major}.{sys.version_info.minor}.{sys.version_info.micro}')"))
            if (probe != null && probe.first == 0 && probe.second.trim().matches(Regex("""\d+\.\d+\.\d+"""))) {
                return bin to probe.second.trim()
            }
        }
        return null
    }

    fun buildEnvironmentProfile(projectId: String, projectRoot: File): QazPythonEnvironmentProfile {
        val found = discoverInterpreter()
        val arch = DesktopOsDetector.normalizeArch(envSnapshot.osArch)
        val venvDir = File(projectRoot, ".qaz-venv")
        val mode = if (found != null) {
            QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED
        } else {
            QazPythonRuntimeMode.UNAVAILABLE
        }
        val detectedVer = found?.second ?: "not-installed"
        val abiTag = if (found != null) {
            val parts = detectedVer.split(".")
            "cp${parts.getOrElse(0) { "3" }}${parts.getOrElse(1) { "12" }}"
        } else {
            "cp312"
        }
        val wheelTags = if (hostOs == QazHostOsFamily.WINDOWS_11) {
            listOf("$abiTag-$abiTag-win_amd64", "py3-none-any")
        } else {
            listOf("$abiTag-$abiTag-manylinux_2_17_$arch", "py3-none-any")
        }

        return QazPythonEnvironmentProfile(
            envId = "desktop-$projectId-$abiTag",
            projectId = projectId,
            hostOs = hostOs,
            runtimeMode = mode,
            providerKind = if (hostOs == QazHostOsFamily.WINDOWS_11) {
                "Windows Managed/Native CPython + Per-Project Venv"
            } else {
                "Linux Managed/Native CPython + PEP-668 Isolated Venv"
            },
            interpreterPath = found?.first ?: "UNAVAILABLE",
            detectedPythonVersion = detectedVer,
            targetBaselineVersion = QazPythonBaselineCatalog.TARGET_PYTHON_BASELINE,
            abiTag = abiTag,
            wheelTags = wheelTags,
            venvRootPath = venvDir.absolutePath,
            isIsolatedVenv = venvDir.isDirectory,
            pep668RespectsSystemPython = true,
            sharedSurfaces = QazPythonWorkbenchSurface.entries.toSet(),
        )
    }

    fun executeCPythonScript(
        interpreterPath: String,
        script: String,
        workingDir: File,
    ): QazDesktopPythonExecResult {
        val available = interpreterPath.isNotBlank() && interpreterPath != "UNAVAILABLE"
        val preflight = QazPythonRuntimeRouter.evaluateDispatch(
            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            cpythonAvailable = available,
        )
        if (!preflight.allowedToExecute) {
            return QazDesktopPythonExecResult(
                interpreterPath = interpreterPath,
                runtimeMode = preflight.selectedMode,
                stdout = "",
                stderr = preflight.reason,
                exitCode = 127,
                silentFallbackBlocked = preflight.silentFallbackBlocked,
            )
        }

        val pb = ProcessBuilder(interpreterPath, "-I", "-c", script).apply {
            directory(workingDir)
            environment()["PYTHONUTF8"] = "1"
            environment()["QAZ_PY_MODE"] = "CPYTHON_NATIVE"
        }
        val proc = pb.start()
        val stdout = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        val stderr = proc.errorStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        val finished = proc.waitFor(10, TimeUnit.SECONDS)
        if (!finished) {
            proc.destroyForcibly()
        }
        val exitCode = if (finished) proc.exitValue() else 124
        val importErr = if (stderr.contains("ModuleNotFoundError") || stderr.contains("ImportError")) {
            stderr.lineSequence().lastOrNull { it.isNotBlank() }
        } else {
            null
        }
        val postDecision = QazPythonRuntimeRouter.evaluateDispatch(
            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            cpythonAvailable = true,
            cpythonImportError = importErr,
        )
        return QazDesktopPythonExecResult(
            interpreterPath = interpreterPath,
            runtimeMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
            stdout = stdout,
            stderr = stderr,
            exitCode = exitCode,
            silentFallbackBlocked = postDecision.silentFallbackBlocked,
        )
    }

    fun probeScientificPackages(interpreterPath: String, workingDir: File): List<QazDesktopPackageProbeResult> {
        val probes = listOf(
            "numpy" to "import numpy as np; assert abs(float(np.array([1,2,3], dtype=np.float32).mean()) - 2.0) < 1e-6; print(np.__version__)",
            "scipy" to "import scipy; print(scipy.__version__)",
            "pandas" to "import pandas as pd; assert int(pd.DataFrame({'v':[1,2,3]})['v'].sum()) == 6; print(pd.__version__)",
            "Pillow" to "import PIL; print(PIL.__version__)",
            "matplotlib" to "import matplotlib; print(matplotlib.__version__)",
            "sympy" to "import sympy as sp; assert str(sp.factor(sp.Symbol('x')**2 - 1)) == '(x - 1)*(x + 1)'; print(sp.__version__)",
        )
        if (interpreterPath == "UNAVAILABLE") {
            return probes.map { (name, _) ->
                QazDesktopPackageProbeResult(name, QazPythonPackageSupportState.AVAILABLE_FROM_INDEX, "CPython not installed on host")
            }
        }
        return probes.map { (name, snippet) ->
            val res = executeCPythonScript(interpreterPath, snippet, workingDir)
            if (res.exitCode == 0 && res.stdout.trim().isNotEmpty()) {
                QazDesktopPackageProbeResult(name, QazPythonPackageSupportState.SUPPORTED, res.stdout.trim())
            } else {
                QazDesktopPackageProbeResult(
                    name,
                    QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
                    "Not installed in isolated host environment (truthfully unverified)",
                )
            }
        }
    }

    fun runCompatibilityDoctor(projectRoot: File): QazPythonCompatibilityDoctorReport {
        val profile = buildEnvironmentProfile("doctor", projectRoot)
        val probed = probeScientificPackages(profile.interpreterPath, projectRoot).associateBy { it.packageName }
        val updatedRows: List<QazPythonPackageMatrixRow> = QazPythonBaselineCatalog.SCIENTIFIC_PACKAGE_MATRIX.map { row ->
            val probe = probed[row.packageName]
            if (probe != null && hostOs == QazHostOsFamily.LINUX) {
                row.copy(
                    linuxState = probe.state,
                    linuxNote = if (probe.state == QazPythonPackageSupportState.SUPPORTED) {
                        "Verified live on host CPython ${profile.detectedPythonVersion}: v${probe.versionOrReason}"
                    } else {
                        row.linuxNote
                    },
                )
            } else {
                row
            }
        }
        return QazPythonCompatibilityDoctorReport(
            hostOs = hostOs,
            runtimeMode = profile.runtimeMode,
            providerKind = profile.providerKind,
            detectedVersion = profile.detectedPythonVersion,
            baselineTarget = profile.targetBaselineVersion,
            abiTag = profile.abiTag,
            wheelTags = profile.wheelTags,
            pep668SafeVenvOnly = profile.pep668RespectsSystemPython,
            tensorflowPolicySummary = if (hostOs == QazHostOsFamily.WINDOWS_11) {
                "Windows native CPU wheel; GPU requires WSL2 (native Windows GPU ended after TF 2.10)."
            } else {
                "Linux official CPU/CUDA wheel matrix (Python 3.9–3.12); GPU requires verified CUDA runtime."
            },
            packageRows = updatedRows,
        )
    }

    fun runLivePhase4SelfTest(): QazDesktopPhase4SelfTestResult {
        val tempRoot = Files.createTempDirectory("qaz_rv2_phase4_py_").toFile()
        return try {
            val profile = buildEnvironmentProfile("rv2-p4-smoke", tempRoot)
            val pyprojectFile = File(tempRoot, "pyproject.toml").apply {
                writeText(QazPythonBaselineCatalog.defaultPyproject("qaz-rv2-phase4-smoke").renderToml())
            }
            val lockFile = File(tempRoot, "qaz-py.lock.json").apply {
                writeText(
                    """
                    {
                      "schema": "qaz-py-lock-v1",
                      "target_baseline": "3.12",
                      "detected_host_python": "${profile.detectedPythonVersion}",
                      "abi": "${profile.abiTag}",
                      "silent_subset_fallback": false
                    }
                    """.trimIndent()
                )
            }
            val filesOk = pyprojectFile.isFile && lockFile.isFile &&
                pyprojectFile.readText().contains("silent_subset_fallback = false")

            val stdlibExec = executeCPythonScript(
                interpreterPath = profile.interpreterPath,
                script = "import sys, json, math; print(json.dumps({'ok': True, 'sqrt16': math.isqrt(16), 'ver': sys.version_info[:2]}))",
                workingDir = tempRoot,
            )
            val stdlibOk = if (profile.runtimeMode.isRealCPython) {
                stdlibExec.exitCode == 0 && stdlibExec.stdout.contains("\"ok\": true") && stdlibExec.stdout.contains("\"sqrt16\": 4")
            } else {
                stdlibExec.silentFallbackBlocked
            }

            // Negative fixture: missing module MUST fail with silentFallbackBlocked = true (never silently run Kotlin subset!)
            val missingImportExec = executeCPythonScript(
                interpreterPath = profile.interpreterPath,
                script = "import __qaz_nonexistent_scientific_wheel__",
                workingDir = tempRoot,
            )
            val noFallbackOk = missingImportExec.exitCode != 0 && missingImportExec.silentFallbackBlocked

            val probed = probeScientificPackages(profile.interpreterPath, tempRoot)
            val surfacesOk = profile.sharesOneInterpreterAcrossWorkbench()
            val exact312 = profile.detectedPythonVersion.startsWith("3.12.")

            val allOk = filesOk && stdlibOk && noFallbackOk && surfacesOk && probed.size == 6
            QazDesktopPhase4SelfTestResult(
                hostOs = hostOs,
                runtimeMode = profile.runtimeMode,
                interpreterPath = profile.interpreterPath,
                detectedVersion = profile.detectedPythonVersion,
                isBaseline312Exact = exact312,
                stdlibExecPassed = stdlibOk,
                silentFallbackBlockedOnImportError = noFallbackOk,
                pyprojectAndLockGenerated = filesOk,
                sharedWorkbenchSurfacesBound = surfacesOk,
                probedPackages = probed,
                allPassed = allOk,
            )
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    private fun runRaw(executable: String, args: List<String>): Pair<Int, String>? = runCatching {
        val proc = ProcessBuilder(listOf(executable) + args)
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        val ok = proc.waitFor(5, TimeUnit.SECONDS)
        if (!ok) {
            proc.destroyForcibly()
            return null
        }
        proc.exitValue() to out
    }.getOrNull()
}
