package com.example.qaz.engines

import android.os.Build
import com.example.qaz.contracts.QazPythonBackendKind
import com.example.qaz.contracts.QazPythonExecutionRequest
import com.example.qaz.contracts.QazPythonExecutionResponse
import com.example.qaz.contracts.QazPythonRuntimeCapabilities
import com.example.qaz.contracts.QazPythonRuntimeProvider
import java.io.File

/**
 * Android platform implementation of [QazPythonRuntimeProvider] backed by [PythonContainerEngine].
 *
 * Truth guarantee (PY-04): Explicitly discloses `QAZ_COMPATIBILITY_SUBSET`, `supportsPipWheels = false`,
 * and `supportsNativeCExtensions = false` until a verified Android CPython runtime is wired and tested.
 */
class AndroidQazPythonRuntimeProvider : QazPythonRuntimeProvider {

    override fun inspectCapabilities(): QazPythonRuntimeCapabilities {
        val primaryAbi = Build.SUPPORTED_ABIS?.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: System.getProperty("os.arch")?.takeIf { it.isNotBlank() }
            ?: "jvm-test"
        return QazPythonRuntimeCapabilities(
            backendKind = QazPythonBackendKind.QAZ_COMPATIBILITY_SUBSET,
            runtimeDisplayName = PythonContainerEngine.RUNTIME_LABEL,
            interpreterVersion = "qaz-subset-1.0 (not CPython)",
            abiTag = primaryAbi,
            supportsPipWheels = false,
            supportsNativeCExtensions = false,
            supportedModules = listOf(
                "math", "json", "random", "datetime", "time", "hashlib", "base64", "uuid",
                "statistics", "re", "csv", "collections", "itertools",
                "qaz_os", "qaz_net", "qaz_crypto", "qaz_matrix", "qaz_plot", "qaz_shell",
            ),
            limitations = listOf(
                "Runs deterministic pure-Kotlin evaluator rather than CPython.",
                "pip wheel installation and native C/C++ extensions (NumPy/SciPy/PyTorch) are unavailable.",
                "Execution is bounded by timeout, step budget, and app-private Tier 4 workspace scope.",
            ),
        )
    }

    override fun execute(request: QazPythonExecutionRequest): QazPythonExecutionResponse {
        val root = File(request.workspacePath).apply { if (!exists()) mkdirs() }
        val result = PythonContainerEngine.execute(
            script = request.code,
            storageRoot = root,
            maxElapsedMs = request.timeoutMs.coerceIn(250L, 15_000L),
        )
        return QazPythonExecutionResponse(
            stdout = result.stdout,
            stderr = result.error.orEmpty(),
            exitCode = if (result.error == null) 0 else 1,
            elapsedMs = result.elapsedMs,
            runtimeDisplayName = PythonContainerEngine.RUNTIME_LABEL,
            isRealCPython = false,
        )
    }
}
