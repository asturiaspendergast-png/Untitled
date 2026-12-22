package com.example.qaz.engines

import com.example.qaz.contracts.QazPythonExecutionRequest
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazLanguageCapabilityRow(
    val languageId: String,
    val displayName: String,
    val runtimeProviderLabel: String,
    val canEditAndHighlight: Boolean,
    val canStaticValidate: Boolean,
    val canExecuteLocally: Boolean,
    val hasLspServer: Boolean,
    val hasDapDebugger: Boolean,
    val platformDisclosure: String,
)

enum class QazTestCaseStatus(val label: String) {
    PASSED("PASS"),
    FAILED("FAIL"),
    SKIPPED("SKIP"),
}

data class QazWorkspaceTestCaseResult(
    val id: String,
    val filePath: String,
    val kind: String,
    val status: QazTestCaseStatus,
    val elapsedMs: Long,
    val detail: String,
    val stdout: String = "",
)

data class QazWorkspaceTestRunReport(
    val workspaceRoot: String,
    val sessionId: String,
    val taskId: String,
    val totalDiscovered: Int,
    val passedCount: Int,
    val failedCount: Int,
    val skippedCount: Int,
    val totalElapsedMs: Long,
    val results: List<QazWorkspaceTestCaseResult>,
)

/**
 * Wave 4 — Multi-Language IDE Toolchain Capability Matrix & Workspace Test Runner (ID-03, ID-04).
 *
 * Never claims a compiler, LSP server, or DAP debugger is present when only editor/syntax support exists.
 * Routes every workspace test run through [QazExecutionSessionManager] with structured pass/fail reporting.
 */
object QazIdeToolchainAndTestRunner {

    private val pythonProvider = AndroidQazPythonRuntimeProvider()

    fun languageCapabilityMatrix(): List<QazLanguageCapabilityRow> = listOf(
        QazLanguageCapabilityRow(
            languageId = "python",
            displayName = "Python",
            runtimeProviderLabel = pythonProvider.inspectCapabilities().runtimeDisplayName,
            canEditAndHighlight = true,
            canStaticValidate = true,
            canExecuteLocally = true,
            hasLspServer = false,
            hasDapDebugger = false,
            platformDisclosure = "Runs QAZ pure-Kotlin Python subset locally; CPython 3.12+, pip wheels, and DAP debugger are not bundled in this APK.",
        ),
        QazLanguageCapabilityRow(
            languageId = "kotlin_java",
            displayName = "Kotlin / Java",
            runtimeProviderLabel = "QAZ Editor + Static Hardening Check",
            canEditAndHighlight = true,
            canStaticValidate = true,
            canExecuteLocally = false,
            hasLspServer = false,
            hasDapDebugger = false,
            platformDisclosure = "Editing, diffing, and static security checks run on-device; JDK/kotlinc compilation requires desktop host or CI.",
        ),
        QazLanguageCapabilityRow(
            languageId = "cpp",
            displayName = "C / C++",
            runtimeProviderLabel = "QAZ Editor + Static Safety Check",
            canEditAndHighlight = true,
            canStaticValidate = true,
            canExecuteLocally = false,
            hasLspServer = false,
            hasDapDebugger = false,
            platformDisclosure = "No on-device clang/LLVM compiler or LLDB debugger bundled; syntax/static inspection only.",
        ),
        QazLanguageCapabilityRow(
            languageId = "shell",
            displayName = "Shell (sh)",
            runtimeProviderLabel = QazExecutionSessionManager.inspectActiveTerminalBackend().displayLabel,
            canEditAndHighlight = true,
            canStaticValidate = true,
            canExecuteLocally = true,
            hasLspServer = false,
            hasDapDebugger = false,
            platformDisclosure = "Executes under Android app UID sandbox; pipe fallback lacks full PTY job control when libqazpty.so is absent.",
        ),
        QazLanguageCapabilityRow(
            languageId = "config_data",
            displayName = "JSON / XML / Config",
            runtimeProviderLabel = "Strict Local Parser & Defensive Hardening",
            canEditAndHighlight = true,
            canStaticValidate = true,
            canExecuteLocally = true,
            hasLspServer = false,
            hasDapDebugger = false,
            platformDisclosure = "Strict offline JSON parsing and manifest hardening checks run directly inside authorized workspace roots.",
        ),
    )

    fun capabilityForLanguage(languageId: String): QazLanguageCapabilityRow? =
        languageCapabilityMatrix().firstOrNull { it.languageId.equals(languageId, ignoreCase = true) }

    /**
     * Discovers and runs bounded local verification checks inside `workspaceRoot`:
     * - Executes `test_*.py` / `*_test.py` via [AndroidQazPythonRuntimeProvider].
     * - Validates `.json` files strictly.
     * - Runs [QazDefensiveScopeEngine] static hardening checks on workspace files.
     */
    fun discoverAndRunWorkspaceChecks(
        workspaceRoot: File,
        selectedRelativePaths: Set<String>? = null,
    ): QazWorkspaceTestRunReport {
        val started = System.currentTimeMillis()
        val canonicalRoot = workspaceRoot.canonicalFile
        val session = QazExecutionSessionManager.openSession(
            label = "IDE Test Explorer",
            workingDir = canonicalRoot,
        )
        val task = QazExecutionSessionManager.submitTask(
            sessionId = session.sessionId,
            commandSummary = "ide-workspace-checks (${canonicalRoot.name})",
            workingDirPath = canonicalRoot.path,
            provenance = QazProcessProvenance.QAZ_MANAGED_JOB,
        )

        val results = mutableListOf<QazWorkspaceTestCaseResult>()

        val discoveredFiles = if (canonicalRoot.isDirectory) {
            canonicalRoot.walkTopDown()
                .onEnter { dir -> !dir.name.startsWith(".qaz_backups") && dir.name != "build" && dir.name != ".git" }
                .filter { it.isFile }
                .sortedBy { it.path }
                .toList()
        } else {
            emptyList()
        }

        val filteredFiles = discoveredFiles.filter { file ->
            if (selectedRelativePaths.isNullOrEmpty()) true
            else file.relativeTo(canonicalRoot).path.replace('\\', '/') in selectedRelativePaths
        }

        // 1. Run discovered Python subset test scripts (`test_*.py` or `*_test.py`)
        filteredFiles
            .filter {
                it.extension.equals("py", ignoreCase = true) &&
                    (it.name.startsWith("test_", ignoreCase = true) || it.name.endsWith("_test.py", ignoreCase = true))
            }
            .forEach { pyTestFile ->
                val rel = pyTestFile.relativeTo(canonicalRoot).path.replace('\\', '/')
                val t0 = System.currentTimeMillis()
                val exec = pythonProvider.execute(
                    QazPythonExecutionRequest(
                        code = pyTestFile.readText(),
                        workspacePath = canonicalRoot.path,
                        timeoutMs = 3_000L,
                    ),
                )
                val passed = exec.exitCode == 0 && !exec.stdout.contains("ASSERTION_FAILED", ignoreCase = true)
                results += QazWorkspaceTestCaseResult(
                    id = "py::$rel",
                    filePath = rel,
                    kind = "Python Subset Test",
                    status = if (passed) QazTestCaseStatus.PASSED else QazTestCaseStatus.FAILED,
                    elapsedMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L),
                    detail = if (passed) {
                        "Executed via ${exec.runtimeDisplayName}"
                    } else {
                        exec.stderr.ifBlank { "Python test script failed." }
                    },
                    stdout = exec.stdout.take(400),
                )
            }

        // 2. Strictly validate discovered `.json` files
        filteredFiles
            .filter { it.extension.equals("json", ignoreCase = true) }
            .forEach { jsonFile ->
                val rel = jsonFile.relativeTo(canonicalRoot).path.replace('\\', '/')
                val t0 = System.currentTimeMillis()
                val parseResult = runCatching {
                    val trimmed = jsonFile.readText().trim()
                    if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
                }
                results += QazWorkspaceTestCaseResult(
                    id = "json::$rel",
                    filePath = rel,
                    kind = "JSON Schema Syntax",
                    status = if (parseResult.isSuccess) QazTestCaseStatus.PASSED else QazTestCaseStatus.FAILED,
                    elapsedMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L),
                    detail = if (parseResult.isSuccess) {
                        "Valid JSON document"
                    } else {
                        parseResult.exceptionOrNull()?.message ?: "Malformed JSON"
                    },
                )
            }

        // 3. Run scoped static defensive hardening check across workspace
        val scopeManifest = QazDefensiveScopeEngine.createManifest(
            workspaceId = "ide_test_${canonicalRoot.name}",
            authorizedRoots = listOf(canonicalRoot),
        )
        val tSec = System.currentTimeMillis()
        val secReport = QazDefensiveScopeEngine.runStaticHardeningScan(scopeManifest, canonicalRoot)
        val blockingSec = secReport.findings.count { it.severity == QazFindingSeverity.CRITICAL || it.severity == QazFindingSeverity.HIGH }
        results += QazWorkspaceTestCaseResult(
            id = "security::static_hardening",
            filePath = ".",
            kind = "Defensive Static Hardening",
            status = if (secReport.scopeVerified && blockingSec == 0) QazTestCaseStatus.PASSED else QazTestCaseStatus.FAILED,
            elapsedMs = (System.currentTimeMillis() - tSec).coerceAtLeast(1L),
            detail = if (blockingSec == 0) {
                "Scanned ${secReport.filesScanned} file(s); 0 HIGH/CRITICAL findings"
            } else {
                "Detected $blockingSec HIGH/CRITICAL finding(s) across ${secReport.filesScanned} file(s)"
            },
        )

        val passed = results.count { it.status == QazTestCaseStatus.PASSED }
        val failed = results.count { it.status == QazTestCaseStatus.FAILED }
        val skipped = results.count { it.status == QazTestCaseStatus.SKIPPED }
        val totalElapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)

        QazExecutionSessionManager.completeTask(
            taskId = task.taskId,
            exitCode = if (failed == 0) 0 else 1,
            stdoutTail = "IDE checks complete: $passed passed, $failed failed, $skipped skipped",
        )
        QazExecutionSessionManager.closeSession(session.sessionId, exitCode = if (failed == 0) 0 else 1)

        return QazWorkspaceTestRunReport(
            workspaceRoot = canonicalRoot.path,
            sessionId = session.sessionId,
            taskId = task.taskId,
            totalDiscovered = results.size,
            passedCount = passed,
            failedCount = failed,
            skippedCount = skipped,
            totalElapsedMs = totalElapsed,
            results = results,
        )
    }
}
