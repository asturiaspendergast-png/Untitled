package com.example.qaz.contracts

/**
 * Unified Python runtime classification shared across Android and Desktop targets (PY-02, PY-04).
 * Never present the QAZ Kotlin compatibility subset as full CPython or claim pip wheel compatibility.
 */
enum class QazPythonBackendKind(val label: String, val isRealCPython: Boolean) {
    CPYTHON_EMBEDDED("Embedded CPython Runtime", isRealCPython = true),
    CPYTHON_HOST("Host Desktop CPython", isRealCPython = true),
    QAZ_COMPATIBILITY_SUBSET("QAZ Python-Compatible Subset (Not CPython)", isRealCPython = false),
    UNAVAILABLE("Python Runtime Unavailable", isRealCPython = false),
}

data class QazPythonRuntimeCapabilities(
    val backendKind: QazPythonBackendKind,
    val runtimeDisplayName: String,
    val interpreterVersion: String,
    val abiTag: String,
    val supportsPipWheels: Boolean,
    val supportsNativeCExtensions: Boolean,
    val supportedModules: List<String>,
    val limitations: List<String>,
)

data class QazPythonExecutionRequest(
    val code: String,
    val workspacePath: String,
    val timeoutMs: Long = 3_000L,
)

data class QazPythonExecutionResponse(
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val elapsedMs: Long,
    val runtimeDisplayName: String,
    val isRealCPython: Boolean,
)

/**
 * Cross-platform provider contract separating shared Python semantics from platform execution engines (PY-02).
 */
interface QazPythonRuntimeProvider {
    fun inspectCapabilities(): QazPythonRuntimeCapabilities
    fun execute(request: QazPythonExecutionRequest): QazPythonExecutionResponse
}
