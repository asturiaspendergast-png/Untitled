package com.example.qaz.desktop

import com.example.qaz.contracts.QazIsolatedPersonaMemoryLedger
import com.example.qaz.contracts.QazMemoryPromotionStatus
import com.example.qaz.contracts.QazPersonaBridgeProtocol
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.contracts.QazPersonaMemoryRecord
import com.example.qaz.contracts.QazPersonaProvenance
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 5 (`RV2.05`):
 * Live Desktop Kotlin/Python Bridge Runner for `persona/vera_bishop` & `scripts/rehydrate_vera_bishop.py`.
 *
 * Executes real CPython subprocesses over versioned JSON stdin/stdout with zero OS/JVM handles
 * exposed to Python, verifying:
 *  1. `scripts/rehydrate_vera_bishop.py --self-test` (manifest mapping, SHA-256 preservation,
 *     duplicate collision & missing entry detection, zero in-place source mutation).
 *  2. `persona/vera_bishop/bridge_protocol.py --self-test` (offline deterministic tick,
 *     `llm_route_status = UNAVAILABLE`, unverified LLM memory promotion blocked).
 *  3. `python3 -m unittest discover -s persona/vera_bishop/tests` passes on host CPython.
 *  4. QAZ vs Vera isolated memory ledger & crash-recovery snapshot restore.
 */
data class QazDesktopPhase5VeraSelfTestResult(
    val pythonInterpreter: String,
    val rehydratorSelfTestPassed: Boolean,
    val pythonBridgeSelfTestPassed: Boolean,
    val pythonUnittestSuitePassed: Boolean,
    val kotlinBridgeIsolationPassed: Boolean,
    val honestMissingArchiveDisclosed: Boolean,
    val allPassed: Boolean,
    val summary: String,
)

class QazDesktopVeraBridgeRunner(
    private val envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
) {
    private val pythonProvider = QazDesktopPythonRuntimeProvider(envSnapshot)

    private fun locateRepoRoot(): File {
        var cursor: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(5) {
            val dir = cursor ?: return@repeat
            if (File(dir, "scripts/rehydrate_vera_bishop.py").isFile &&
                File(dir, "persona/vera_bishop/bridge_protocol.py").isFile
            ) {
                return dir
            }
            cursor = dir.parentFile
        }
        return File(System.getProperty("user.dir") ?: ".").absoluteFile
    }

    fun runLivePhase5SelfTest(): QazDesktopPhase5VeraSelfTestResult {
        val repoRoot = locateRepoRoot()
        val foundPy = pythonProvider.discoverInterpreter()
        val interpreter = foundPy?.first ?: "UNAVAILABLE"

        val rehydratorScript = File(repoRoot, "scripts/rehydrate_vera_bishop.py")
        val bridgeScript = File(repoRoot, "persona/vera_bishop/bridge_protocol.py")
        val personaDir = File(repoRoot, "persona")
        val testsDir = File(repoRoot, "persona/vera_bishop/tests")

        val rehydratorOk = if (foundPy != null && rehydratorScript.isFile) {
            val (code, out) = runPython(interpreter, listOf("-I", rehydratorScript.absolutePath, "--self-test"), repoRoot)
            code == 0 && out.contains("\"self_test_passed\": true") && out.contains("\"duplicate_collisions_count\": 1")
        } else {
            false
        }

        val bridgeOk = if (foundPy != null && bridgeScript.isFile) {
            val (code, out) = runPython(interpreter, listOf("-I", bridgeScript.absolutePath, "--self-test"), repoRoot)
            code == 0 &&
                out.contains("\"contract_version\": \"1.0.0\"") &&
                out.contains("\"llm_route_status\": \"UNAVAILABLE\"") &&
                out.contains("REJECTED_UNVERIFIED_LLM_OUTPUT")
        } else {
            false
        }

        val unittestOk = if (foundPy != null && testsDir.isDirectory) {
            val (code, out) = runPython(
                interpreter = interpreter,
                args = listOf("-m", "unittest", "discover", "-s", testsDir.absolutePath, "-t", personaDir.absolutePath),
                workDir = repoRoot,
                extraEnv = mapOf("PYTHONPATH" to personaDir.absolutePath),
            )
            code == 0 && out.contains("OK")
        } else {
            false
        }

        // Verify shared Kotlin isolation + crash recovery ledger
        val ledger = QazIsolatedPersonaMemoryLedger()
        val tick = QazPersonaBridgeProtocol.runDeterministicTick(
            personaId = QazPersonaId.VERA_BISHOP,
            sessionId = "desktop-p5",
            eventId = "ev-p5-1",
            userInput = "Run offline bridge check",
            llmConnected = false,
            llmProposedReply = "Unverified model guess",
            llmProviderError = "Local LLM disconnected",
            ledger = ledger,
        )
        val crossWrite = ledger.evaluateAndAppend(
            targetPersona = QazPersonaId.QAZ,
            candidate = QazPersonaMemoryRecord(
                recordId = "cross-1",
                personaId = QazPersonaId.VERA_BISHOP,
                scopeId = QazPersonaId.VERA_BISHOP.memoryScopeId,
                content = "Vera private",
                provenance = QazPersonaProvenance.USER_OBSERVATION,
                verifiedByPersona = false,
                timestampEpochMs = 1L,
            ),
        )
        val kotlinIsolationOk = tick.contractVersion == QazPersonaBridgeProtocol.CONTRACT_VERSION &&
            tick.llmRouteStatus.contains("DEGRADED_LLM_FAULT") &&
            crossWrite.status == QazMemoryPromotionStatus.REJECTED_SCOPE_MISMATCH &&
            ledger.recordsFor(QazPersonaId.VERA_BISHOP).size == 1 &&
            ledger.recordsFor(QazPersonaId.QAZ).isEmpty()

        val rehydAudit = QazPersonaBridgeProtocol.auditWorkspaceRehydrationState()
        val honestMissingOk = !rehydAudit.godotAssetsPresent && rehydAudit.missingExternalAssetsCount > 0

        val allOk = rehydratorOk && bridgeOk && unittestOk && kotlinIsolationOk && honestMissingOk
        return QazDesktopPhase5VeraSelfTestResult(
            pythonInterpreter = interpreter,
            rehydratorSelfTestPassed = rehydratorOk,
            pythonBridgeSelfTestPassed = bridgeOk,
            pythonUnittestSuitePassed = unittestOk,
            kotlinBridgeIsolationPassed = kotlinIsolationOk,
            honestMissingArchiveDisclosed = honestMissingOk,
            allPassed = allOk,
            summary = "py=$interpreter | rehydrator=$rehydratorOk | pyBridge=$bridgeOk | unittest=$unittestOk | isolation=$kotlinIsolationOk",
        )
    }

    private fun runPython(
        interpreter: String,
        args: List<String>,
        workDir: File,
        extraEnv: Map<String, String> = emptyMap(),
    ): Pair<Int, String> = runCatching {
        val pb = ProcessBuilder(listOf(interpreter) + args).apply {
            directory(workDir)
            redirectErrorStream(true)
            environment()["PYTHONUTF8"] = "1"
            extraEnv.forEach { (k, v) -> environment()[k] = v }
        }
        val proc = pb.start()
        val output = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        val finished = proc.waitFor(10, TimeUnit.SECONDS)
        if (!finished) {
            proc.destroyForcibly()
            return 124 to output
        }
        proc.exitValue() to output
    }.getOrElse { ex ->
        1 to (ex.message ?: ex.javaClass.simpleName)
    }
}
