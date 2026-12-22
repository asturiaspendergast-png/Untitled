package com.example.qaz.desktop

import com.example.qaz.contracts.QazDeveloperWorkbenchAuditReport
import com.example.qaz.contracts.QazDeveloperWorkbenchEngine
import com.example.qaz.contracts.QazWorkbenchExtensionId
import java.io.File
import java.nio.file.Files

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 9 (`RV2.09`) Desktop Developer Workbench Runner.
 *
 * Performs real host PATH discovery for optional external dev tools (`git`, `ssh`, `docker`,
 * `podman`, `wsl.exe`), executes a real disk `.ipynb` export/import round-trip, validates
 * fuel-bounded WASM PoC + zero-DCL enforcement, and verifies core stability with all extensions off.
 */
data class QazDesktopPhase9SelfTestResult(
    val workbenchAudit: QazDeveloperWorkbenchAuditReport,
    val discoveredHostTools: Map<String, Boolean>,
    val ipynbDiskRoundTripPassed: Boolean,
    val wasmPocResult: Int?,
    val coreIntactWithZeroExtensions: Boolean,
    val allPassed: Boolean,
    val summary: String,
)

class QazDesktopDeveloperWorkbenchRunner {

    private fun isExecutableOnPath(binaryName: String): Boolean {
        val pathEnv = System.getenv("PATH").orEmpty()
        if (pathEnv.isBlank()) return false
        val dirs = pathEnv.split(File.pathSeparatorChar)
        val isWin = System.getProperty("os.name").orEmpty().lowercase().contains("win")
        val candidates = if (isWin && !binaryName.endsWith(".exe")) {
            listOf(binaryName, "$binaryName.exe")
        } else {
            listOf(binaryName)
        }
        return dirs.any { dir ->
            candidates.any { bin ->
                val f = File(dir, bin)
                f.isFile && f.canExecute()
            }
        }
    }

    fun runLivePhase9SelfTest(): QazDesktopPhase9SelfTestResult {
        val audit = QazDeveloperWorkbenchEngine.runPhase9WorkbenchAudit()
        val hostTools = linkedMapOf(
            "git" to isExecutableOnPath("git"),
            "ssh" to isExecutableOnPath("ssh"),
            "docker" to isExecutableOnPath("docker"),
            "podman" to isExecutableOnPath("podman"),
            "wsl" to isExecutableOnPath("wsl.exe"),
        )

        // Real disk .ipynb export/import round-trip
        val tempDir = Files.createTempDirectory("qaz_phase9_ipynb_").toFile()
        val ipynbOk = try {
            val sample = QazDeveloperWorkbenchEngine.buildSampleNotebook()
            val nbFile = File(tempDir, "phase9_check.ipynb")
            nbFile.writeText(QazDeveloperWorkbenchEngine.exportIpynbJson(sample), Charsets.UTF_8)
            val parsed = QazDeveloperWorkbenchEngine.importIpynbJson(nbFile.readText(Charsets.UTF_8))
            parsed != null &&
                parsed.title == sample.title &&
                parsed.cells.size == sample.cells.size &&
                parsed.cells[1].outputText == "20.0"
        } finally {
            tempDir.deleteRecursively()
        }

        // Fuel-bounded WASM v1 PoC evaluation
        val wasmEval = QazDeveloperWorkbenchEngine.validateAndEvaluateWasmPoc(
            QazDeveloperWorkbenchEngine.buildSampleWasmPocBinary(19, 23)
        )
        val coreZeroExt = QazDeveloperWorkbenchEngine.verifyCoreIntactWithExtensions(emptySet()) &&
            QazDeveloperWorkbenchEngine.verifyCoreIntactWithExtensions(QazWorkbenchExtensionId.entries.toSet())

        val allOk = audit.allPassed && ipynbOk && wasmEval.valid && wasmEval.pocResultValue == 42 && coreZeroExt
        val availableTools = hostTools.filterValues { it }.keys.ifEmpty { setOf("none") }.joinToString(",")
        return QazDesktopPhase9SelfTestResult(
            workbenchAudit = audit,
            discoveredHostTools = hostTools,
            ipynbDiskRoundTripPassed = ipynbOk,
            wasmPocResult = wasmEval.pocResultValue,
            coreIntactWithZeroExtensions = coreZeroExt,
            allPassed = allOk,
            summary = "extensions=${audit.extensionsCount}/6 optional | lsp=${audit.lspServersConfigured} dap=${audit.dapAdaptersConfigured} | " +
                "ipynbDisk=$ipynbOk | wasmPoc=${wasmEval.pocResultValue} | hostTools=[$availableTools]",
        )
    }
}
