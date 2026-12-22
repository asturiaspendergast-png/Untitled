package com.example.qaz.engines

import android.content.Context
import com.example.qaz.contracts.QazDeveloperWorkbenchAuditReport
import com.example.qaz.contracts.QazDeveloperWorkbenchEngine
import com.example.qaz.contracts.QazWasmValidationResult
import com.example.qaz.contracts.QazWorkbenchExtensionId

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 9 (`RV2.09`, P2):
 * Developer Workbench Expansion — Permissioned LSP/DAP, Git UI & Project Templates,
 * Jupyter `.ipynb` Import/Export & Data/Plot Inspector, Optional SSH/SFTP/WSL2/Docker
 * Connectors, and Zero-DCL `.qazplugin` Manifest + Sandboxed WASM PoC.
 */
data class QazRv2Phase9WorkbenchReport(
    val status: String,
    val workbenchAudit: QazDeveloperWorkbenchAuditReport,
    val wasmPocEvaluation: QazWasmValidationResult,
    val exportedIpynbBytes: Int,
    val allPassed: Boolean,
    val durationMicros: Long,
)

object QazRemasterV2Phase9WorkbenchEngine {

    const val PHASE_9_DOC_PATH: String = "docs/remaster_v2/PHASE_09_DEVELOPER_WORKBENCH_REPORT.md"

    fun runPhase9Audit(context: Context? = null): QazRv2Phase9WorkbenchReport {
        val started = System.nanoTime()
        val audit = QazDeveloperWorkbenchEngine.runPhase9WorkbenchAudit()
        val sampleNb = QazDeveloperWorkbenchEngine.buildSampleNotebook()
        val exportedJson = QazDeveloperWorkbenchEngine.exportIpynbJson(sampleNb)
        val wasmRes = QazDeveloperWorkbenchEngine.validateAndEvaluateWasmPoc(
            QazDeveloperWorkbenchEngine.buildSampleWasmPocBinary(19, 23)
        )
        val allOk = audit.allPassed && wasmRes.valid && wasmRes.pocResultValue == 42 && exportedJson.isNotEmpty()
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazRv2Phase9WorkbenchReport(
            status = if (allOk) {
                "PASS (RV2.09 DEVELOPER WORKBENCH EXPANSION — LSP/DAP, GIT, .IPYNB, REMOTE & ZERO-DCL WASM VERIFIED)"
            } else {
                "FAIL (RV2.09 DEVELOPER WORKBENCH AUDIT DRIFT)"
            },
            workbenchAudit = audit,
            wasmPocEvaluation = wasmRes,
            exportedIpynbBytes = exportedJson.toByteArray(Charsets.UTF_8).size,
            allPassed = allOk,
            durationMicros = micros,
        )
    }

    fun formatLspAndDapSummary(): String = buildString {
        appendLine("=== PERMISSIONED LSP 3.17 & DAP ADAPTERS (RV2.09) ===")
        QazDeveloperWorkbenchEngine.DEFAULT_LSP_SERVERS.forEach { lsp ->
            appendLine("  • [LSP:${lsp.languageId}] ${lsp.serverName} (${lsp.transport}) | scope=${lsp.permissionScope} | optional=${lsp.optional}")
        }
        QazDeveloperWorkbenchEngine.DEFAULT_DAP_ADAPTERS.forEach { dap ->
            appendLine("  • [DAP:${dap.languageId}] ${dap.adapterId} | state=${dap.state.label} | breakpoints=${dap.breakpoints.size} | scope=${dap.permissionScope}")
        }
    }.trimEnd()

    fun formatGitAndTemplatesSummary(): String = buildString {
        appendLine("=== GIT WORKBENCH UI & PORTABLE .QAZPROJ TEMPLATES (RV2.09) ===")
        val sampleEntries = QazDeveloperWorkbenchEngine.parseGitStatusPorcelain(
            "M  src/main.py\n?? notebooks/explore.ipynb\nA  qaz-project.json\n"
        )
        appendLine("Porcelain Parser : ${sampleEntries.size} sample entries decoded cleanly (M/??/A)")
        QazDeveloperWorkbenchEngine.PROJECT_TEMPLATES.forEach { tpl ->
            appendLine("  • ${tpl.templateId} (${tpl.primaryLanguage}) — ${tpl.title} [${tpl.defaultFiles.size} files]")
        }
    }.trimEnd()

    fun formatIpynbRoundTripSummary(): String {
        val sample = QazDeveloperWorkbenchEngine.buildSampleNotebook()
        val json = QazDeveloperWorkbenchEngine.exportIpynbJson(sample)
        val roundTripped = QazDeveloperWorkbenchEngine.importIpynbJson(json)
        return buildString {
            appendLine("=== JUPYTER .IPYNB (NBFORMAT 4.5) & PLOT INSPECTOR (RV2.09) ===")
            appendLine("Notebook : ${sample.title} | Kernel=${sample.kernelDisplayName} | Env=${sample.boundProjectEnvId}")
            appendLine("Payload  : ${json.toByteArray(Charsets.UTF_8).size} bytes exported -> re-imported=${roundTripped != null}")
            if (roundTripped != null) {
                appendLine("Cells    : ${roundTripped.cells.size} preserved | codeExecCount=${roundTripped.cells[1].executionCount} | stdout='${roundTripped.cells[1].outputText}'")
                append("Plots    : Matplotlib-first display_data preserved=${roundTripped.cells[1].hasMatplotlibFigure} | coreOptional=true")
            }
        }
    }

    fun formatRemoteConnectorsSummary(): String = buildString {
        appendLine("=== OPTIONAL REMOTE CONNECTORS (SSH/SFTP, WSL2, DOCKER/PODMAN) ===")
        QazDeveloperWorkbenchEngine.DEFAULT_REMOTE_CONNECTORS.forEach { c ->
            appendLine(
                "  • [${c.kind.id}] ${c.kind.label} (${c.kind.supportedOsSummary})\n" +
                    "    knownHostPinning=${c.requiresKnownHostPinning} | plaintextSecrets=${c.storesPlaintextCredentials} | defaultEnabled=${c.enabledByDefault}"
            )
        }
    }.trimEnd()

    fun formatPluginsAndWasmSummary(report: QazRv2Phase9WorkbenchReport): String = buildString {
        val w = report.wasmPocEvaluation
        appendLine("=== ZERO-DCL EXTENSION SDK & SANDBOXED WASM PoC (RV2.09) ===")
        appendLine("Tiers    : Tier 1 Declarative UI · Tier 2 Sandboxed WASM · Tier 3 Named-Env Python (Consent)")
        appendLine("Zero-DCL : .dex/.jar/.so/.dll/.exe/.apk blocked=${report.workbenchAudit.pluginDclBlockedVerified}")
        appendLine("WASM PoC : ${w.diagnostic}")
        append("ExitGate : coreIntactWhenAll6ExtensionsDisabled=${report.workbenchAudit.coreIntactWhenAllExtensionsDisabled}")
    }

    fun formatCliReport(
        report: QazRv2Phase9WorkbenchReport,
        includeAllSections: Boolean = false,
    ): String = buildString {
        val a = report.workbenchAudit
        appendLine("=== QAZ GEMSTONE REMASTER v2.0 — PHASE 9 DEVELOPER WORKBENCH (RV2.09) ===")
        appendLine("Status   : ${report.status}")
        appendLine(
            "Modules  : ${a.extensionsCount}/6 Optional & Permissioned | CoreIntactWith0Extensions=${a.coreIntactWhenAllExtensionsDisabled}"
        )
        appendLine(
            "Features : LSP=${a.lspServersConfigured} | DAP=${a.dapAdaptersConfigured} | Templates=${a.projectTemplatesCount} | " +
                "Git=${a.gitPorcelainParserVerified} | .ipynb=${a.ipynbRoundTripVerified} (${report.exportedIpynbBytes}B)"
        )
        appendLine(
            "Security : RemotePinning=${a.remoteConnectorsSecureByDefault} | ZeroDCL=${a.pluginDclBlockedVerified} | " +
                "WasmPoC=${a.wasmBinaryPocVerified} (19+23=${report.wasmPocEvaluation.pocResultValue}) (${report.durationMicros}us)"
        )
        if (includeAllSections) {
            appendLine()
            appendLine(formatLspAndDapSummary())
            appendLine()
            appendLine(formatGitAndTemplatesSummary())
            appendLine()
            appendLine(formatIpynbRoundTripSummary())
            appendLine()
            appendLine(formatRemoteConnectorsSummary())
            appendLine()
            appendLine(formatPluginsAndWasmSummary(report))
        }
        append("Docs     : $PHASE_9_DOC_PATH · Next -> RV2.10 (QAZ Link Phone-to-Desktop Pairing & Encrypted Sync)")
    }.trimEnd()

    fun evaluateActiveExtensions(enabled: Set<QazWorkbenchExtensionId>): String {
        val coreOk = QazDeveloperWorkbenchEngine.verifyCoreIntactWithExtensions(enabled)
        return "Active Workbench Extensions: ${enabled.size}/${QazWorkbenchExtensionId.entries.size} · " +
            "Core QAZ Operational=${if (coreOk) "YES (Zero Breakage)" else "CHECK"}"
    }
}
