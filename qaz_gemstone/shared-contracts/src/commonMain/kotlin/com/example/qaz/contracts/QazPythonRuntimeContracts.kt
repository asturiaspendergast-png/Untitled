package com.example.qaz.contracts

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 4 (`RV2.04`):
 * Platform-Neutral CPython 3.12 Runtime, Strict No-Silent-Fallback Router,
 * Scientific Package Compatibility Matrix & Environment Lock Contracts.
 *
 * Lives in `:shared-contracts` (`commonMain`) with ZERO Android/Compose imports.
 * Enforces Remaster Spec §5 & §18:
 *  - Python 3.12 is the canonical cross-platform compatibility baseline.
 *  - Strictly distinguishes `CPython 3.12 — Native/Embedded`, `QAZ Safe Script Subset`, and `Unavailable`.
 *  - NEVER silently falls back to `QAZ Safe Script Subset` when CPython is unavailable or an import fails.
 *  - Truthfully separates Android LiteRT inference from full desktop TensorFlow pip compatibility,
 *    and documents Windows 11 native CPU vs WSL2 GPU (post-TF 2.10).
 */

enum class QazPythonRuntimeMode(
    val displayLabel: String,
    val isRealCPython: Boolean,
) {
    CPYTHON_NATIVE_EMBEDDED("CPython 3.12 — Native/Embedded", true),
    SAFE_SCRIPT_SUBSET("QAZ Safe Script Subset (Not CPython)", false),
    UNAVAILABLE("Unavailable", false),
}

enum class QazPythonPackageSupportState(val badge: String) {
    SUPPORTED("SUPPORTED"),
    AVAILABLE_FROM_INDEX("AVAILABLE_FROM_INDEX"),
    BUILD_REQUIRED("BUILD_REQUIRED"),
    INCOMPATIBLE_ABI("INCOMPATIBLE_ABI"),
    NOT_SUPPORTED_ON_DEVICE("NOT_SUPPORTED_ON_DEVICE"),
    INFERENCE_ADAPTER_ONLY("INFERENCE_ADAPTER_ONLY"),
}

enum class QazPythonTrustBoundary(
    val id: String,
    val label: String,
    val isOsVmIsolation: Boolean = false,
) {
    APP_OWNED_TRUSTED("app_trusted", "App-Owned Trusted Modules", false),
    USER_WORKSPACE_SCRIPT("user_workspace", "User Workspace Scripts", false),
    PROJECT_VENV_THIRD_PARTY("venv_third_party", "Third-Party Project Environment Packages", false),
    UNTRUSTED_IMPORTED_PLUGIN("untrusted_import", "Untrusted Imported Scripts / Plugins (Restricted Mode)", false),
}

enum class QazPythonWorkbenchSurface(val id: String, val label: String) {
    TERMINAL_CLI("terminal_cli", "Terminal CLI"),
    IDE_REPL("ide_repl", "IDE Persistent REPL"),
    TEST_EXPLORER("test_explorer", "pytest / unittest Runner"),
    NOTEBOOK_KERNEL("notebook_kernel", "QAZ Notebook Kernel"),
}

data class QazPythonPackageMatrixRow(
    val packageName: String,
    val pinnedSpec: String,
    val androidState: QazPythonPackageSupportState,
    val windows11State: QazPythonPackageSupportState,
    val linuxState: QazPythonPackageSupportState,
    val androidNote: String,
    val windows11Note: String,
    val linuxNote: String,
) {
    fun stateFor(hostOs: QazHostOsFamily): QazPythonPackageSupportState = when (hostOs) {
        QazHostOsFamily.ANDROID -> androidState
        QazHostOsFamily.WINDOWS_11 -> windows11State
        QazHostOsFamily.LINUX, QazHostOsFamily.MACOS, QazHostOsFamily.UNKNOWN -> linuxState
    }

    fun noteFor(hostOs: QazHostOsFamily): String = when (hostOs) {
        QazHostOsFamily.ANDROID -> androidNote
        QazHostOsFamily.WINDOWS_11 -> windows11Note
        QazHostOsFamily.LINUX, QazHostOsFamily.MACOS, QazHostOsFamily.UNKNOWN -> linuxNote
    }
}

data class QazPythonEnvironmentProfile(
    val envId: String,
    val projectId: String,
    val hostOs: QazHostOsFamily,
    val runtimeMode: QazPythonRuntimeMode,
    val providerKind: String,
    val interpreterPath: String,
    val detectedPythonVersion: String,
    val targetBaselineVersion: String = QazPythonBaselineCatalog.TARGET_PYTHON_BASELINE,
    val abiTag: String,
    val wheelTags: List<String>,
    val venvRootPath: String,
    val isIsolatedVenv: Boolean,
    val pep668RespectsSystemPython: Boolean,
    val sharedSurfaces: Set<QazPythonWorkbenchSurface> = QazPythonWorkbenchSurface.entries.toSet(),
) {
    fun sharesOneInterpreterAcrossWorkbench(): Boolean =
        sharedSurfaces.containsAll(QazPythonWorkbenchSurface.entries)
}

data class QazPythonDispatchDecision(
    val requestedMode: QazPythonRuntimeMode,
    val selectedMode: QazPythonRuntimeMode,
    val allowedToExecute: Boolean,
    val silentFallbackBlocked: Boolean,
    val reason: String,
)

data class QazPythonLockPackageEntry(
    val name: String,
    val version: String,
    val wheelTag: String,
    val sha256PlaceholderOrVerified: String,
    val verifiedOnHost: Boolean,
)

data class QazPyprojectManifest(
    val projectName: String,
    val requiresPython: String = ">=3.12,<3.13",
    val dependencies: List<String>,
    val devDependencies: List<String> = listOf("ruff>=0.6.0", "pytest>=8.3.0"),
) {
    fun renderToml(): String = buildString {
        appendLine("[project]")
        appendLine("name = \"$projectName\"")
        appendLine("version = \"0.1.0\"")
        appendLine("requires-python = \"$requiresPython\"")
        appendLine("dependencies = [")
        dependencies.forEach { dep -> appendLine("    \"$dep\",") }
        appendLine("]")
        appendLine()
        appendLine("[project.optional-dependencies]")
        appendLine("dev = [")
        devDependencies.forEach { dep -> appendLine("    \"$dep\",") }
        appendLine("]")
        appendLine()
        appendLine("[tool.qaz]")
        appendLine("baseline_python = \"3.12\"")
        appendLine("silent_subset_fallback = false")
    }.trimEnd()
}

data class QazPythonCompatibilityDoctorReport(
    val hostOs: QazHostOsFamily,
    val runtimeMode: QazPythonRuntimeMode,
    val providerKind: String,
    val detectedVersion: String,
    val baselineTarget: String,
    val abiTag: String,
    val wheelTags: List<String>,
    val pep668SafeVenvOnly: Boolean,
    val tensorflowPolicySummary: String,
    val packageRows: List<QazPythonPackageMatrixRow>,
)

/**
 * Enforces Remaster Spec §5.1 & §18 Rule 6:
 * NEVER silently fall back to `QAZ Safe Script Subset` when CPython is unavailable or fails an import.
 */
object QazPythonRuntimeRouter {

    fun evaluateDispatch(
        requestedMode: QazPythonRuntimeMode,
        cpythonAvailable: Boolean,
        cpythonImportError: String? = null,
    ): QazPythonDispatchDecision = when (requestedMode) {
        QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED -> {
            if (!cpythonAvailable) {
                QazPythonDispatchDecision(
                    requestedMode = requestedMode,
                    selectedMode = QazPythonRuntimeMode.UNAVAILABLE,
                    allowedToExecute = false,
                    silentFallbackBlocked = true,
                    reason = "CPython 3.12 runtime is unavailable on this host; silent fallback to QAZ Safe Script Subset is prohibited (Spec §5.1).",
                )
            } else if (!cpythonImportError.isNullOrBlank()) {
                QazPythonDispatchDecision(
                    requestedMode = requestedMode,
                    selectedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
                    allowedToExecute = false,
                    silentFallbackBlocked = true,
                    reason = "CPython raised '$cpythonImportError'; silent fallback to QAZ Safe Script Subset is prohibited (Spec §5.1).",
                )
            } else {
                QazPythonDispatchDecision(
                    requestedMode = requestedMode,
                    selectedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
                    allowedToExecute = true,
                    silentFallbackBlocked = false,
                    reason = "CPython native/embedded runtime verified and active.",
                )
            }
        }

        QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET -> QazPythonDispatchDecision(
            requestedMode = requestedMode,
            selectedMode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET,
            allowedToExecute = true,
            silentFallbackBlocked = false,
            reason = "Explicitly selected QAZ Safe Script Subset (Not CPython) restricted evaluator.",
        )

        QazPythonRuntimeMode.UNAVAILABLE -> QazPythonDispatchDecision(
            requestedMode = requestedMode,
            selectedMode = QazPythonRuntimeMode.UNAVAILABLE,
            allowedToExecute = false,
            silentFallbackBlocked = true,
            reason = "Requested runtime mode is UNAVAILABLE.",
        )
    }
}

object QazPythonBaselineCatalog {

    const val TARGET_PYTHON_BASELINE: String = "3.12"
    const val CHAQUOPY_ANDROID_MIN_API: Int = 24
    const val CHAQUOPY_TARGET_VERSION: String = "17.2"

    /**
     * Truthful per-platform package matrix (Remaster Spec §5.4 & §5.5).
     * Never advertises `SUPPORTED` until exact wheel/build tests pass on the named target!
     */
    val SCIENTIFIC_PACKAGE_MATRIX: List<QazPythonPackageMatrixRow> = listOf(
        QazPythonPackageMatrixRow(
            packageName = "numpy",
            pinnedSpec = "numpy>=1.26,<2.2",
            androidState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Chaquopy Android wheel candidate (arm64-v8a/x86_64); requires Chaquopy 3.12 build & device smoke before SUPPORTED.",
            windows11Note = "Standard CPython 3.12 win_amd64 wheel in isolated project venv.",
            linuxNote = "Standard CPython 3.12 manylinux wheel in isolated project venv.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "scipy",
            pinnedSpec = "scipy>=1.13,<1.15",
            androidState = QazPythonPackageSupportState.BUILD_REQUIRED,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Requires verified Chaquopy Android Fortran/BLAS wheel for Python 3.12 ABI before advertising SUPPORTED.",
            windows11Note = "Standard CPython 3.12 wheel via project venv resolver.",
            linuxNote = "Standard CPython 3.12 manylinux wheel via project venv resolver.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "pandas",
            pinnedSpec = "pandas>=2.2,<2.3",
            androidState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Requires verified Android numpy + dateutil/pytz transitive wheels under Chaquopy 3.12.",
            windows11Note = "Standard CPython 3.12 wheel in isolated project venv.",
            linuxNote = "Standard CPython 3.12 manylinux wheel in isolated project venv.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "Pillow",
            pinnedSpec = "Pillow>=10.4,<12.0",
            androidState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Chaquopy Android wheel candidate; verify libjpeg/zlib native wheel on ABI.",
            windows11Note = "Standard CPython 3.12 wheel.",
            linuxNote = "Standard CPython 3.12 manylinux wheel.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "matplotlib",
            pinnedSpec = "matplotlib>=3.9,<3.10",
            androidState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Non-interactive Agg PNG export backend first; verify wheel size budget on mobile.",
            windows11Note = "Desktop Agg/GUI backend selectable inside project venv.",
            linuxNote = "Desktop Agg/GUI backend selectable inside project venv.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "sympy",
            pinnedSpec = "sympy>=1.13,<1.14",
            androidState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Pure-Python wheel (py3-none-any); strong mobile candidate once Chaquopy 3.12 is bundled.",
            windows11Note = "Pure-Python wheel (py3-none-any).",
            linuxNote = "Pure-Python wheel (py3-none-any).",
        ),
        QazPythonPackageMatrixRow(
            packageName = "scikit-learn",
            pinnedSpec = "scikit-learn>=1.5,<1.6",
            androidState = QazPythonPackageSupportState.BUILD_REQUIRED,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Later mobile tier due to native SciPy/Cython/OpenMP wheel constraints.",
            windows11Note = "Standard CPython 3.12 desktop wheel.",
            linuxNote = "Standard CPython 3.12 manylinux wheel.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "tensorflow",
            pinnedSpec = "tensorflow>=2.17,<2.19",
            androidState = QazPythonPackageSupportState.INFERENCE_ADAPTER_ONLY,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Do NOT promise pip install tensorflow on Android; use Google LiteRT CompiledModel runtime for on-device .tflite inference.",
            windows11Note = "Native Windows CPU wheel supported; GPU training/inference requires WSL2 (native Windows GPU ended after TF 2.10).",
            linuxNote = "Official Linux CPU/CUDA wheel matrix (Python 3.9–3.12); verify CUDA driver before GPU claims.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "torch",
            pinnedSpec = "torch>=2.4,<2.6",
            androidState = QazPythonPackageSupportState.NOT_SUPPORTED_ON_DEVICE,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Do NOT promise full desktop PyTorch training on Android; use ONNX Runtime / ExecuTorch inference adapters.",
            windows11Note = "Desktop CPU/CUDA wheel depending on host GPU driver.",
            linuxNote = "Desktop CPU/CUDA/ROCm wheel depending on host GPU driver.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "onnxruntime",
            pinnedSpec = "onnxruntime>=1.19,<1.21",
            androidState = QazPythonPackageSupportState.INFERENCE_ADAPTER_ONLY,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "Mobile inference via Android AAR (CPU/XNNPACK/NNAPI); verify per ABI.",
            windows11Note = "Desktop CPU + DirectML/CUDA execution providers when verified.",
            linuxNote = "Desktop CPU + CUDA execution providers when verified.",
        ),
        QazPythonPackageMatrixRow(
            packageName = "jupyter",
            pinnedSpec = "jupyterlab>=4.2,<5.0",
            androidState = QazPythonPackageSupportState.INFERENCE_ADAPTER_ONLY,
            windows11State = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            linuxState = QazPythonPackageSupportState.AVAILABLE_FROM_INDEX,
            androidNote = "QAZ native .ipynb cell UI runs locally without requiring a heavy Jupyter server daemon on phone.",
            windows11Note = "Optional full Jupyter kernel/server inside project venv.",
            linuxNote = "Optional full Jupyter kernel/server inside project venv.",
        ),
    )

    fun defaultPyproject(projectName: String = "qaz-scientific-workspace"): QazPyprojectManifest =
        QazPyprojectManifest(
            projectName = projectName,
            requiresPython = ">=3.12,<3.13",
            dependencies = listOf("numpy>=1.26,<2.2", "sympy>=1.13,<1.14", "pandas>=2.2,<2.3"),
        )
}
