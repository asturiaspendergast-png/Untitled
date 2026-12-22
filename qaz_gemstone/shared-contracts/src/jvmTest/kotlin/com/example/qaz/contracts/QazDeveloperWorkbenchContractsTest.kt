package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QazDeveloperWorkbenchContractsTest {

    @Test
    fun phase9WorkbenchAuditPassesAndAllExtensionsAreOptional() {
        val audit = QazDeveloperWorkbenchEngine.runPhase9WorkbenchAudit()
        assertTrue("Phase 9 workbench audit must pass", audit.allPassed)
        assertEquals(6, audit.extensionsCount)
        assertTrue(audit.allExtensionsOptionalAndPermissioned)
        assertTrue(audit.coreIntactWhenAllExtensionsDisabled)
        assertTrue(audit.gitPorcelainParserVerified)
        assertTrue(audit.ipynbRoundTripVerified)
        assertTrue(audit.remoteConnectorsSecureByDefault)
        assertTrue(audit.pluginDclBlockedVerified)
        assertTrue(audit.wasmBinaryPocVerified)
    }

    @Test
    fun ipynbExportImportPreservesCellsExecutionCountsOutputsAndKernelMetadata() {
        val nb = QazDeveloperWorkbenchEngine.buildSampleNotebook()
        val json = QazDeveloperWorkbenchEngine.exportIpynbJson(nb)
        assertTrue(json.contains("\"nbformat\":4"))
        assertTrue(json.contains("\"qaz_project_env\":\"proj-sci-env-01\""))

        val roundTripped = QazDeveloperWorkbenchEngine.importIpynbJson(json)
        assertNotNull(roundTripped)
        assertEquals(nb.title, roundTripped!!.title)
        assertEquals(nb.kernelName, roundTripped.kernelName)
        assertEquals(2, roundTripped.cells.size)
        assertEquals(1, roundTripped.cells[1].executionCount)
        assertEquals("20.0", roundTripped.cells[1].outputText)
        assertTrue(roundTripped.cells[1].hasMatplotlibFigure)
    }

    @Test
    fun pluginValidatorBlocksNativeDclAndUnsupportedCapabilitiesWhileAcceptingWasmPoc() {
        val sha = "b".repeat(64)
        val blockedSo = QazDeveloperWorkbenchEngine.validatePluginManifest(
            QazPluginManifest(
                pluginId = "native.so.attempt",
                version = "1.0.0",
                author = "Untrusted",
                license = "MIT",
                minContractVersion = "1.0.0",
                tier = QazPluginTier.TIER_2_WASM_SANDBOX,
                requestedCapabilities = listOf("shell.root"),
                payloadFileName = "libhack.so",
                sha256Hex = sha,
                maxMemoryKb = 1024,
                maxFuelInstructions = 50_000L,
            )
        )
        assertFalse("Native .so DCL must be rejected", blockedSo.accepted)
        assertTrue(blockedSo.rejectedReasons.any { it.contains("Zero-DCL") })

        val wasmRes = QazDeveloperWorkbenchEngine.validateAndEvaluateWasmPoc(
            QazDeveloperWorkbenchEngine.buildSampleWasmPocBinary(15, 27)
        )
        assertTrue("Valid WASM v1 PoC must pass", wasmRes.valid)
        assertEquals(42, wasmRes.pocResultValue)
    }

    @Test
    fun lspDiagnosticsJsonRpcAndGitPorcelainParsingWorkDeterministically() {
        val rpc = QazDeveloperWorkbenchEngine.formatLspDiagnosticsJsonRpc(
            uri = "file:///workspace/src/main.py",
            diagnostics = listOf(
                QazLspDiagnostic("file:///workspace/src/main.py", 10, 4, QazLspSeverity.WARNING, "pylsp", "Unused import")
            ),
        )
        assertTrue(rpc.contains("\"jsonrpc\":\"2.0\""))
        assertTrue(rpc.contains("textDocument/publishDiagnostics"))

        val entries = QazDeveloperWorkbenchEngine.parseGitStatusPorcelain(" M README.md\nD  old.py\n?? new.ipynb\n")
        assertEquals(3, entries.size)
        assertEquals(QazGitFileStatus.MODIFIED, entries[0].worktreeStatus)
        assertEquals(QazGitFileStatus.DELETED, entries[1].indexStatus)
        assertEquals(QazGitFileStatus.UNTRACKED, entries[2].worktreeStatus)
    }
}
