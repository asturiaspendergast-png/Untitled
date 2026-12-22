package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazDapSessionController
import com.example.qaz.engines.QazDapSessionState
import com.example.qaz.engines.QazLspProtocolAdapter
import com.example.qaz.engines.QazLspSeverity
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazPatchDiffAndUndoEngine
import com.example.qaz.engines.QazSyntheticDefensiveLab
import com.example.qaz.engines.QazWorkspaceIdentityRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave6LspDapDiffLabAndSourceWavTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `ID-01 QazLspProtocolAdapter speaks JSON-RPC 2_0 initialize, diagnostics, symbols, completions, and hover`() {
        val lsp = QazLspProtocolAdapter()
        val init = lsp.initialize("file:///workspace")
        assertTrue(lsp.isInitialized())
        assertTrue(init.rawJsonRpcResponse.contains("\"jsonrpc\":\"2.0\""))
        assertTrue("diagnosticProvider" in init.capabilities)
        assertTrue(init.runtimeTruthNotice.contains("not bundled"))

        val uri = "file:///workspace/app.py"
        lsp.didOpen(
            uri,
            "python",
            "def broken(x)\n    return eval(x\n",
        )
        val diags = lsp.diagnostics(uri)
        assertTrue("Expected PY001 missing colon", diags.any { it.code == "PY001" && it.severity == QazLspSeverity.ERROR })
        assertTrue("Expected PY-SEC-01 eval warning", diags.any { it.code == "PY-SEC-01" })
        assertTrue("Expected SYN001 unbalanced parens", diags.any { it.code == "SYN001" })

        lsp.didChange(uri, "def compute_gain(x):\n    return x + 1\n")
        assertTrue("Clean Python file should have zero diagnostics", lsp.diagnostics(uri).isEmpty())

        val syms = lsp.documentSymbols(uri)
        assertEquals(listOf("compute_gain"), syms.map { it.name })
        assertTrue(lsp.completions(uri, "comp").any { it.label == "compute_gain" })
        assertNotNull(lsp.hover(uri, "compute_gain"))
    }

    @Test
    fun `ID-02 QazDapSessionController executes breakpoints, stepOver, locals inspection, and clean terminate`() {
        val dap = QazDapSessionController("dap_unit_test")
        val script = """
            # comment line
            a = 10
            b = a + 5
            print(b)
        """.trimIndent()

        val entry = dap.launch("calc.py", script, stopOnEntry = true)
        assertEquals(QazDapSessionState.PAUSED_STEP, entry.state)
        assertEquals(2, entry.currentLine)

        val verified = dap.setBreakpoints(setOf(3))
        assertEquals(setOf(3), verified)

        val atBp = dap.continueExecution()
        assertEquals(QazDapSessionState.PAUSED_BREAKPOINT, atBp.state)
        assertEquals(3, atBp.currentLine)
        assertEquals(1, atBp.stackFrames.size)
        assertEquals("10", atBp.localVariables.first { it.name == "a" }.value)

        val afterStep = dap.stepOver()
        assertEquals(QazDapSessionState.PAUSED_STEP, afterStep.state)
        assertEquals(4, afterStep.currentLine)
        assertEquals("15", afterStep.localVariables.first { it.name == "b" }.value)

        val finished = dap.continueExecution()
        assertEquals(QazDapSessionState.TERMINATED, finished.state)
        assertEquals(listOf("15"), finished.consoleOutput)
    }

    @Test
    fun `ID-05 QazPatchDiffAndUndoEngine enforces approval, detects conflicts, applies atomically, and undoes cleanly`() {
        val ws = File(appContext().cacheDir, "qaz_wave6_patch_${System.nanoTime()}").apply { mkdirs() }
        try {
            val file = File(ws, "hello.py").apply { writeText("x = 1\n") }
            val originalHash = QazWorkspaceIdentityRegistry.sha256Hex(file.readBytes())

            val patch = QazPatchDiffAndUndoEngine.stagePatch(
                workspaceRoot = ws,
                relativePath = "hello.py",
                proposedContent = "x = 2\nprint(x)\n",
                rationale = "Increment x and log",
            ).getOrThrow()

            assertTrue(patch.unifiedDiff.contains("-x = 1"))
            assertTrue(patch.unifiedDiff.contains("+x = 2"))
            assertEquals(2, patch.addedLines)
            assertEquals(1, patch.removedLines)

            // Unapproved patch must fail closed
            assertTrue(
                QazPatchDiffAndUndoEngine.applyApprovedPatch(ws, patch, userApproved = false).isFailure,
            )

            // Approved patch writes verified content
            val receipt = QazPatchDiffAndUndoEngine.applyApprovedPatch(ws, patch, userApproved = true).getOrThrow()
            assertEquals("x = 2\nprint(x)\n", file.readText())

            // Undo restores exact prior bytes and SHA-256
            val undoMsg = QazPatchDiffAndUndoEngine.undoAppliedPatch(ws, receipt).getOrThrow()
            assertTrue(undoMsg.contains("Restored"))
            assertEquals("x = 1\n", file.readText())
            assertEquals(originalHash, QazWorkspaceIdentityRegistry.sha256Hex(file.readBytes()))
        } finally {
            ws.deleteRecursively()
        }
    }

    @Test
    fun `CY-03 QazSyntheticDefensiveLab runs isolated detect-remediate-retest cycle and resets cleanly`() {
        val labRoot = File(appContext().cacheDir, "qaz_wave6_lab_${System.nanoTime()}").apply { mkdirs() }
        try {
            val result = QazSyntheticDefensiveLab.runFullDetectRemediateRetestCycle(
                labRoot = labRoot,
                resetAfterVerification = true,
            )
            assertTrue("Expected >= 3 synthetic findings initially, got ${result.initialFindingsCount}", result.initialFindingsCount >= 3)
            assertEquals("Expected 0 findings after remediation", 0, result.remediatedFindingsCount)
            assertEquals(3, result.appliedPatchesCount)
            assertTrue("Expected lab reset to restore initial fixtures cleanly", result.resetVerified)
        } finally {
            labRoot.deleteRecursively()
        }
    }

    @Test
    fun `MD-07 bounceCurrentTrackToWav copies verified RIFF WAVE source bytes and rejects encoded non-WAV imports without synth fallback`() {
        val ctx = appContext()
        val tmpDir = File(ctx.cacheDir, "qaz_wave6_wav_${System.nanoTime()}").apply { mkdirs() }
        val engine = QazMediaEngine(ctx)
        try {
            // 1. Valid minimal RIFF/WAVE header + payload
            val wavBytes = ByteArray(64)
            "RIFF".toByteArray(Charsets.US_ASCII).copyInto(wavBytes, 0)
            "WAVE".toByteArray(Charsets.US_ASCII).copyInto(wavBytes, 8)
            for (i in 12 until 64) wavBytes[i] = (i and 0x7F).toByte()
            val srcWav = File(tmpDir, "imported_sample.wav").apply { writeBytes(wavBytes) }

            engine.addSafAudioTrack(Uri.fromFile(srcWav), "imported_sample.wav", autoPlay = false)
            engine.selectTrackIndex(engine.state.value.playlist.lastIndex)
            val exportedWav = engine.bounceCurrentTrackToWav().getOrThrow()
            assertTrue(exportedWav.name.startsWith("source_copy_"))
            assertEquals(
                QazWorkspaceIdentityRegistry.sha256Hex(wavBytes),
                QazWorkspaceIdentityRegistry.sha256Hex(exportedWav.readBytes()),
            )

            // 2. Non-WAV encoded OGG file must fail honestly without substituting synthetic audio
            val fakeOgg = File(tmpDir, "imported_song.ogg").apply { writeBytes("OggS0123456789payload".toByteArray()) }
            engine.addSafAudioTrack(Uri.fromFile(fakeOgg), "imported_song.ogg", autoPlay = false)
            engine.selectTrackIndex(engine.state.value.playlist.lastIndex)
            val oggExport = engine.bounceCurrentTrackToWav()
            assertTrue("Encoded OGG must not silently render synth WAV", oggExport.isFailure)
            assertTrue(oggExport.exceptionOrNull()?.message.orEmpty().contains("synthetic substitution disabled"))
        } finally {
            engine.shutdown()
            tmpDir.deleteRecursively()
        }
    }
}
