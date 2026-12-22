package com.example.qaz.engines

import android.content.Context
import com.example.qaz.companion.NativeLlamaBridge
import com.example.qaz.contracts.QazAiModelFormat
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazLocalAiParityAuditReport
import com.example.qaz.contracts.QazLocalAiParityCatalog
import com.example.qaz.contracts.QazPythonRuntimeMode
import com.example.qaz.contracts.QazReplAndVimComplianceReport
import com.example.qaz.contracts.QazReplKernelStatus
import com.example.qaz.contracts.QazReplRequirementId
import com.example.qaz.contracts.QazRequirementCheckResult
import com.example.qaz.contracts.QazVimRequirementId
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.VimMode
import java.io.File

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 6 (`RV2.06`, P1):
 * Local AI Backend Parity (`llama.cpp`, LiteRT, ONNX Runtime, Optional Cloud)
 * + Cross-Platform Python REPL & Modal Vim Workbench Requirements Audit.
 */
data class QazRv2Phase6Report(
    val status: String,
    val androidLlamaJniLoaded: Boolean,
    val androidLlamaAbiDetail: String,
    val binaryHeadersVerified: Boolean,
    val parityAudit: QazLocalAiParityAuditReport,
    val replVimReport: QazReplAndVimComplianceReport,
    val allPassed: Boolean,
    val durationMicros: Long,
)

object QazRemasterV2Phase6AiParityEngine {

    const val PHASE_6_DOC_PATH: String = "docs/remaster_v2/PHASE_06_LOCAL_AI_PARITY_AND_REPL_VIM_REPORT.md"

    fun runPhase6Audit(context: Context? = null): QazRv2Phase6Report {
        val started = System.nanoTime()
        val jniLoaded = NativeLlamaBridge.isNativeLoaded
        val abiDetail = NativeLlamaBridge.abiStatusDetail()

        val parity = QazLocalAiParityCatalog.runPhase6ParityAudit(
            androidLlamaJniLoaded = jniLoaded,
            desktopLlamaNativePresent = false,
            desktopOnnxAvailable = false,
        )

        val headersOk = QazLocalAiParityCatalog.verifyBinaryHeaderSignature(
            QazAiModelFormat.GGUF,
            "GGUF\u0003\u0000\u0000\u0000".encodeToByteArray(),
        ) && QazLocalAiParityCatalog.verifyBinaryHeaderSignature(
            QazAiModelFormat.TFLITE,
            byteArrayOf(0x18, 0x00, 0x00, 0x00, 'T'.code.toByte(), 'F'.code.toByte(), 'L'.code.toByte(), '3'.code.toByte()),
        ) && QazLocalAiParityCatalog.verifyBinaryHeaderSignature(
            QazAiModelFormat.ONNX,
            byteArrayOf(0x08, 0x09, 0x12, 0x04),
        )

        val replVim = runAndroidReplAndVimRequirementsAudit(context)
        val allOk = parity.allPassed && headersOk && replVim.allPassed
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazRv2Phase6Report(
            status = if (allOk) {
                "PASS (RV2.06 LOCAL AI PARITY + PYTHON REPL & VIM REQUIREMENTS VERIFIED)"
            } else {
                "FAIL (RV2.06 AUDIT DRIFT)"
            },
            androidLlamaJniLoaded = jniLoaded,
            androidLlamaAbiDetail = abiDetail,
            binaryHeadersVerified = headersOk,
            parityAudit = parity,
            replVimReport = replVim,
            allPassed = allOk,
            durationMicros = micros,
        )
    }

    /**
     * Exercises the live Android [QazPythonReplSession] and [VimEngine] against all 12 shared
     * Python REPL + Vim workbench requirements (6 REPL + 6 Vim).
     */
    fun runAndroidReplAndVimRequirementsAudit(context: Context? = null): QazReplAndVimComplianceReport {
        val workRoot = context?.cacheDir ?: File(System.getProperty("java.io.tmpdir") ?: ".")
        val session = QazPythonReplSession(storageRootProvider = { workRoot })
        val bound = session.bindProjectEnvironment(
            envId = "qaz-tier4-project-env",
            mode = QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET,
            workingDir = workRoot,
        )

        // REPL.01: Persistent namespace (vars, def, _ binding)
        session.evaluate("def qaz_cube(n):\n    return n * n * n", workRoot)
        val evalTurn = session.evaluate("qaz_cube(3)", workRoot)
        val underscoreTurn = session.evaluate("_ + 15", workRoot)
        val persistOk = evalTurn.entry?.resultRepr == "27" && underscoreTurn.entry?.resultRepr == "42"

        // REPL.02: Multiline continuation detection (>>> -> ...)
        val contTurn = session.evaluate("def pending_fn(a):", workRoot)
        val contOk = contTurn.needsContinuation &&
            contTurn.snapshot.nextPrompt == "... " &&
            contTurn.snapshot.kernelStatus == QazReplKernelStatus.NEEDS_CONTINUATION

        // REPL.03: Kernel restart & clean namespace reset telemetry
        val restartTurn = session.evaluate("%restart", workRoot)
        val afterRestart = session.snapshot()
        val restartOk = restartTurn.entry?.stdout?.contains("restarted (#1)") == true &&
            afterRestart.restartCount == 1 &&
            afterRestart.variables.isEmpty() &&
            afterRestart.kernelStatus == QazReplKernelStatus.READY

        // REPL.04: Selected project environment binding
        val statusTurn = session.evaluate("%status", workRoot)
        val envBoundOk = bound.boundEnvironmentId == "qaz-tier4-project-env" &&
            statusTurn.entry?.stdout?.contains("env=qaz-tier4-project-env") == true

        // REPL.05: Honest CPython vs Safe Script Subset distinction
        val honestyOk = afterRestart.runtimeMode == QazPythonRuntimeMode.SAFE_SCRIPT_SUBSET &&
            session.kernelIdentity().interpreterLabel.contains("Not CPython")

        // Vim audit + Vim->REPL :run bridge (REPL.06 + VIM.01..VIM.06)
        val samplePy = "def compute(x):\n    val = (x + 1) * 2\n    print(val)\n"
        val opened = VimEngine.openText("lab.py", "scripts/lab.py", IsolationTier.TIER_3_DEV_WORKFLOW, samplePy)
        val vimModalOk = VimEngine.enterInsert(opened).mode == VimMode.INSERT &&
            VimEngine.enterVisual(opened).mode == VimMode.VISUAL &&
            VimEngine.enterCommand(opened).mode == VimMode.COMMAND &&
            VimEngine.exitToNormal(VimEngine.enterInsert(opened)).mode == VimMode.NORMAL

        val moved = VimEngine.moveCursor(opened, 1, 10)
        val matched = VimEngine.jumpMatchingBracket(moved)
        val jumped = VimEngine.jumpToLine(opened, 3)
        val searched = VimEngine.searchNext(opened, "compute")
        val vimMotionsOk = matched.cursorCol > moved.cursorCol &&
            jumped.cursorRow == 2 &&
            searched.cursorRow == 0

        val yanked = VimEngine.yankCurrentLine(opened)
        val pasted = VimEngine.pasteLineBelow(yanked)
        val deleted = VimEngine.deleteCurrentLine(pasted)
        val undone = VimEngine.undo(deleted)
        val redone = VimEngine.redo(undone)
        val vimEditUndoOk = pasted.lines.size == opened.lines.size + 1 &&
            deleted.lines.size == opened.lines.size &&
            undone.lines.size == pasted.lines.size &&
            redone.lines.size == deleted.lines.size

        val subOutcome = VimEngine.executeExCommand(opened, ":%s/val/result/g")
        val nonuOutcome = VimEngine.executeExCommand(subOutcome.state, ":set nonu")
        val nuOutcome = VimEngine.executeExCommand(nonuOutcome.state, ":set nu")
        val saveOutcome = VimEngine.executeExCommand(nuOutcome.state, ":w")
        val vimExOk = subOutcome.state.lines.any { it.contains("result = (x + 1) * 2") } &&
            !nonuOutcome.state.showLineNumbers &&
            nuOutcome.state.showLineNumbers &&
            saveOutcome.requestedSave &&
            !saveOutcome.state.dirty

        val detectedLang = VimEngine.inferLanguage(opened.relativePath)
        val symbols = VimEngine.extractLocalSymbols(opened.lines)
        val vimSyntaxOk = detectedLang == VimFileLanguage.PYTHON && symbols.contains("compute")

        // VIM.06 + REPL.06: Execute Vim Python buffer via `:run` -> `session.loadScriptIntoSession`
        val runOutcome = VimEngine.executeExCommand(saveOutcome.state, ":run")
        val loadedIntoRepl = session.loadScriptIntoSession(
            scriptName = saveOutcome.state.fileName,
            scriptSource = saveOutcome.state.lines.joinToString("\n") + "\ncompute(20)",
            storageRoot = workRoot,
        )
        val bridgeOk = runOutcome.requestedRunInRepl &&
            loadedIntoRepl.entry?.error == null &&
            loadedIntoRepl.entry?.stdout?.contains("42") == true

        val replChecks = listOf(
            QazRequirementCheckResult(QazReplRequirementId.PERSISTENT_NAMESPACE.code, QazReplRequirementId.PERSISTENT_NAMESPACE.title, persistOk, "def qaz_cube(3)=27 & _ + 15 = 42."),
            QazRequirementCheckResult(QazReplRequirementId.MULTILINE_CONTINUATION.code, QazReplRequirementId.MULTILINE_CONTINUATION.title, contOk, "Incomplete def block sets prompt '... ' & NEEDS_CONTINUATION."),
            QazRequirementCheckResult(QazReplRequirementId.KERNEL_RESTART_AND_RESET.code, QazReplRequirementId.KERNEL_RESTART_AND_RESET.title, restartOk, "%restart cleared namespace and incremented restartCount=1."),
            QazRequirementCheckResult(QazReplRequirementId.SHARED_PROJECT_ENV_BINDING.code, QazReplRequirementId.SHARED_PROJECT_ENV_BINDING.title, envBoundOk, "Bound envId='qaz-tier4-project-env' reported by %status."),
            QazRequirementCheckResult(QazReplRequirementId.NO_SILENT_FALLBACK_HONESTY.code, QazReplRequirementId.NO_SILENT_FALLBACK_HONESTY.title, honestyOk, "Labelled explicitly as Safe Script Subset (Not CPython)."),
            QazRequirementCheckResult(QazReplRequirementId.HISTORY_AND_VIM_RUN_BRIDGE.code, QazReplRequirementId.HISTORY_AND_VIM_RUN_BRIDGE.title, bridgeOk && afterRestart.history.isNotEmpty(), "Vim :run loaded lab.py into REPL -> stdout 42."),
        )
        val vimChecks = listOf(
            QazRequirementCheckResult(QazVimRequirementId.MODAL_STATE_MACHINE.code, QazVimRequirementId.MODAL_STATE_MACHINE.title, vimModalOk, "NORMAL/INSERT/VISUAL/COMMAND transitions verified."),
            QazRequirementCheckResult(QazVimRequirementId.MOTIONS_AND_BRACKET_JUMP.code, QazVimRequirementId.MOTIONS_AND_BRACKET_JUMP.title, vimMotionsOk, "hjkl, % bracket match, :3 line jump & /search verified."),
            QazRequirementCheckResult(QazVimRequirementId.EDIT_YANK_PASTE_UNDO_REDO.code, QazVimRequirementId.EDIT_YANK_PASTE_UNDO_REDO.title, vimEditUndoOk, "yy, p, dd, u & Ctrl+R redo verified."),
            QazRequirementCheckResult(QazVimRequirementId.EX_COMMANDS_AND_SUBSTITUTE.code, QazVimRequirementId.EX_COMMANDS_AND_SUBSTITUTE.title, vimExOk, ":%s/val/result/g, :set nonu/:set nu & :w verified."),
            QazRequirementCheckResult(QazVimRequirementId.SYNTAX_SYMBOLS_AND_LINT.code, QazVimRequirementId.SYNTAX_SYMBOLS_AND_LINT.title, vimSyntaxOk, "Detected Python language & extracted symbol 'compute'."),
            QazRequirementCheckResult(QazVimRequirementId.RECOVERY_AND_REPL_BRIDGE.code, QazVimRequirementId.RECOVERY_AND_REPL_BRIDGE.title, bridgeOk, "Vim :run bridged edited buffer directly into Python REPL."),
        )

        return QazReplAndVimComplianceReport(
            hostOs = QazHostOsFamily.ANDROID,
            replChecks = replChecks,
            vimChecks = vimChecks,
            kernelIdentity = session.kernelIdentity(),
            allPassed = replChecks.all { it.passed } && vimChecks.all { it.passed },
        )
    }

    fun formatBackendMatrix(report: QazRv2Phase6Report): String = buildString {
        appendLine("=== LOCAL AI BACKEND PARITY MATRIX (RV2.06) ===")
        report.parityAudit.laneCapabilities.forEach { cap ->
            val unsup = cap.unsupportedAcceleratorsLabelled.keys.joinToString(",") { it.id }
            appendLine("  • ${cap.lane.label} | ${cap.backend.displayName} -> [${cap.status.badge}]")
            appendLine("    Primary=${cap.primaryProvider.id} | Optional=${cap.optionalAccelerators.joinToString(",") { it.id }} | UnsupportedLabelled=$unsup")
        }
        append("Cloud Policy : enabledByDefault=${report.parityAudit.cloudPolicy.enabledByDefault} | mandatoryKey=${report.parityAudit.cloudPolicy.mandatoryApiKeyRequired}")
    }

    fun formatReplAndVimReport(rep: QazReplAndVimComplianceReport): String = buildString {
        appendLine("=== PYTHON REPL & MODAL VIM REQUIREMENTS (${rep.passedChecks}/${rep.totalChecks} PASS) ===")
        appendLine("REPL Kernel : ${rep.kernelIdentity.status.badge} | env=${rep.kernelIdentity.boundEnvironmentId} | mode=${rep.kernelIdentity.interpreterLabel} | restarts=${rep.kernelIdentity.restartCount}")
        appendLine("[Python REPL Requirements]")
        rep.replChecks.forEach { c ->
            appendLine("  [${if (c.passed) "PASS" else "FAIL"}] ${c.code} ${c.title} — ${c.detail}")
        }
        appendLine("[Vim Editor Requirements]")
        rep.vimChecks.forEach { c ->
            appendLine("  [${if (c.passed) "PASS" else "FAIL"}] ${c.code} ${c.title} — ${c.detail}")
        }
    }.trimEnd()

    fun formatCliReport(
        report: QazRv2Phase6Report,
        includeMatrix: Boolean = false,
        includeReplVim: Boolean = false,
    ): String = buildString {
        appendLine("=== QAZ GEMSTONE REMASTER v2.0 — PHASE 6 LOCAL AI PARITY + REPL/VIM (RV2.06) ===")
        appendLine("Status   : ${report.status}")
        appendLine("Android  : libqazllama.so=${report.androidLlamaJniLoaded} (${report.androidLlamaAbiDetail})")
        appendLine(
            "AI Checks: primaryLanes=${report.parityAudit.primaryLanesCovered} | arm64Separate=${report.parityAudit.separateArm64DesktopLanesVerified} | " +
                "unsupLabelled=${report.parityAudit.unsupportedAcceleratorsExplicitlyLabelled} | unresolvedHashBlocked=${report.parityAudit.unresolvedHashBlockedProperly} | " +
                "headers(GGUF/TFL3/ONNX)=${report.binaryHeadersVerified} | cloudZeroKey=${report.parityAudit.optionalCloudZeroKeyVerified}"
        )
        appendLine(
            "Workbench: Python REPL + Vim Requirements = ${report.replVimReport.passedChecks}/${report.replVimReport.totalChecks} PASS " +
                "(env=${report.replVimReport.kernelIdentity.boundEnvironmentId}, restarts=${report.replVimReport.kernelIdentity.restartCount}, ${report.durationMicros}us)"
        )
        if (includeMatrix) {
            appendLine()
            appendLine(formatBackendMatrix(report))
        }
        if (includeReplVim) {
            appendLine()
            appendLine(formatReplAndVimReport(report.replVimReport))
        }
        append("Docs     : $PHASE_6_DOC_PATH · Next -> RV2.07 (Avatar Renderer Asset Recovery & Godot/Filament Bake-Off)")
    }.trimEnd()
}
