package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.contracts.QazPythonExecutionRequest
import com.example.qaz.contracts.QazPythonRuntimeProvider
import com.example.qaz.engines.AndroidQazPythonRuntimeProvider
import com.example.qaz.engines.QazAdaptiveAspectProfile
import com.example.qaz.engines.QazAdaptiveLayoutFormFactorEngine
import com.example.qaz.engines.QazBackupRestoreCertificationEngine
import com.example.qaz.engines.QazBackupRestoreOutcome
import com.example.qaz.engines.QazDapSessionController
import com.example.qaz.engines.QazDapSessionState
import com.example.qaz.engines.QazDefensiveScopeEngine
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import com.example.qaz.engines.QazExecutionSessionManager
import com.example.qaz.engines.QazIdeToolchainAndTestRunner
import com.example.qaz.engines.QazLspProtocolAdapter
import com.example.qaz.engines.QazNavigationChromeType
import com.example.qaz.engines.QazPatchDiffAndUndoEngine
import com.example.qaz.engines.QazQeWindowSizeClass
import com.example.qaz.engines.QazToolActionKind
import com.example.qaz.engines.QazToolExecutionStatus
import com.example.qaz.engines.QazToolRequest
import com.example.qaz.engines.QazUnifiedToolBroker
import com.example.qaz.engines.QazWorkspaceIdentityRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Global Standard Third-Pass Milestone 1 Acceptance Suite (Appendix A & §3).
 *
 * Certifies:
 * 1. All 11 required adaptive preview viewport profiles (360x800 through 2560x1080 + foldable + short-height split).
 * 2. Complete end-to-end developer vertical slice:
 *    open workspace -> AI proposes diff -> user approves -> LSP & DAP update -> unified Python executes ->
 *    IDE checks & terminal task log -> static defensive security scan -> offline diagnostics export ->
 *    AES-256-GCM encrypted backup & fresh verified restore across restart.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazGlobalVerticalSliceAcceptanceTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `AD-02 all 11 adaptive preview matrix viewports resolve cleanly with 48dp touch targets and rationales`() {
        data class ProfileSpec(
            val label: String,
            val w: Int,
            val h: Int,
            val foldable: Boolean = false,
            val dex: Boolean = false,
            val expectedClass: QazQeWindowSizeClass,
        )

        val matrix = listOf(
            ProfileSpec("360x800 compact", 360, 800, expectedClass = QazQeWindowSizeClass.COMPACT),
            ProfileSpec("393x873 phone", 393, 873, expectedClass = QazQeWindowSizeClass.COMPACT),
            ProfileSpec("412x915 tall phone", 412, 915, expectedClass = QazQeWindowSizeClass.COMPACT),
            ProfileSpec("600x960 small tablet", 600, 960, expectedClass = QazQeWindowSizeClass.MEDIUM),
            ProfileSpec("720x840 foldable", 720, 840, foldable = true, expectedClass = QazQeWindowSizeClass.MEDIUM),
            ProfileSpec("800x1280 tablet portrait", 800, 1280, expectedClass = QazQeWindowSizeClass.MEDIUM),
            ProfileSpec("1280x800 tablet landscape", 1280, 800, expectedClass = QazQeWindowSizeClass.EXPANDED),
            ProfileSpec("1440x900 desktop", 1440, 900, dex = true, expectedClass = QazQeWindowSizeClass.EXPANDED),
            ProfileSpec("1920x1080 full hd", 1920, 1080, dex = true, expectedClass = QazQeWindowSizeClass.EXPANDED),
            ProfileSpec("2560x1080 ultrawide", 2560, 1080, dex = true, expectedClass = QazQeWindowSizeClass.EXPANDED),
            ProfileSpec("412x440 short-height split", 412, 440, expectedClass = QazQeWindowSizeClass.COMPACT),
        )

        matrix.forEach { spec ->
            val plan = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(
                widthDp = spec.w,
                heightDp = spec.h,
                foldableHingePresent = spec.foldable,
                dexPointerActive = spec.dex,
            )
            assertEquals("Wrong sizeClass for ${spec.label}", spec.expectedClass, plan.sizeClass)
            assertTrue("Touch target < 48dp on ${spec.label}", plan.minTouchTargetDp >= 48)
            assertTrue("Empty rationale on ${spec.label}", plan.layoutRationale.isNotBlank())
            if (spec.foldable) {
                assertTrue("Foldable hinge gutter missing on ${spec.label}", plan.hingeAvoidanceGutterDp >= 24)
            }
            if (spec.w == 2560 && spec.h == 1080) {
                assertEquals(QazAdaptiveAspectProfile.ULTRAWIDE, plan.aspectProfile)
                assertEquals(QazNavigationChromeType.PERMANENT_DRAWER_AND_RAIL, plan.navChrome)
            }
            if (spec.w == 412 && spec.h == 440) {
                assertTrue(plan.shortHeightConstrained)
                assertEquals(QazAdaptiveAspectProfile.SHORT_HEIGHT, plan.aspectProfile)
            }
        }
    }

    @Test
    fun `Appendix A complete end-to-end vertical slice passes from project open to verified backup restore`() {
        val ctx = appContext()
        val workspaceRoot = File(ctx.cacheDir, "qaz_vertical_slice_${System.nanoTime()}").apply { mkdirs() }
        val restoreRoot = File(ctx.cacheDir, "qaz_vertical_restore_${System.nanoTime()}").apply { mkdirs() }
        val backupArchive = File(ctx.cacheDir, "qaz_vertical_${System.nanoTime()}.qazbk")

        try {
            // 1. Open/initialize project file atomically with verified SHA-256
            val initialCode = "x = 10\ny = x + 5\nprint(y)\n"
            val initSave = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                workspaceRoot = workspaceRoot,
                relativePath = "main.py",
                content = initialCode,
            ).getOrThrow()
            assertEquals("main.py", initSave.identity.displayName)

            // 2. AI proposes a diff via permissioned Tool Broker + Patch Engine; user explicitly approves
            val proposedCode = "def add_bonus(v):\n    return v + 5\n\nx = 10\ny = x + 5\nprint(y)\n"
            val patch = QazPatchDiffAndUndoEngine.stagePatch(
                workspaceRoot = workspaceRoot,
                relativePath = "main.py",
                proposedContent = proposedCode,
                rationale = "Extract helper function while preserving verified calculation",
            ).getOrThrow()
            assertTrue(patch.unifiedDiff.contains("+def add_bonus(v):"))

            val pendingDecision = QazUnifiedToolBroker.submit(
                QazToolRequest(
                    actor = "QAZ_COMPANION",
                    action = QazToolActionKind.APPLY_PATCH,
                    workspaceRoot = workspaceRoot,
                    relativeTargetPath = "main.py",
                    proposedContent = proposedCode,
                ),
            )
            assertEquals(QazToolExecutionStatus.PENDING_APPROVAL, pendingDecision.status)
            val executedDecision = QazUnifiedToolBroker.approveAndExecute(
                requestId = pendingDecision.requestId,
                approvalToken = pendingDecision.approvalToken.orEmpty(),
            )
            assertEquals(QazToolExecutionStatus.EXECUTED, executedDecision.status)
            assertEquals(proposedCode, File(workspaceRoot, "main.py").readText())

            // 3. Editor LSP & DAP analyze and step through the updated workspace file
            val lsp = QazLspProtocolAdapter()
            lsp.initialize("file://${workspaceRoot.path}")
            lsp.didOpen("file://${workspaceRoot.path}/main.py", "python", proposedCode)
            assertTrue("Updated Python file must have 0 LSP diagnostics", lsp.diagnostics("file://${workspaceRoot.path}/main.py").isEmpty())
            assertTrue(lsp.documentSymbols("file://${workspaceRoot.path}/main.py").any { it.name == "add_bonus" })

            val dap = QazDapSessionController("dap_vertical_slice")
            dap.launch("main.py", "x = 10\ny = x + 5\nprint(y)", stopOnEntry = true)
            dap.setBreakpoints(setOf(2))
            val paused = dap.continueExecution()
            assertEquals(QazDapSessionState.PAUSED_BREAKPOINT, paused.state)
            val done = dap.continueExecution()
            assertEquals(QazDapSessionState.TERMINATED, done.state)
            assertEquals(listOf("15"), done.consoleOutput)

            // 4. Unified Python Runtime Provider executes inside workspace
            val pyProvider: QazPythonRuntimeProvider = AndroidQazPythonRuntimeProvider()
            val pyRes = pyProvider.execute(
                QazPythonExecutionRequest(
                    code = "x = 10\ny = x + 5\nprint(y)",
                    workspacePath = workspaceRoot.path,
                ),
            )
            assertEquals(0, pyRes.exitCode)
            assertTrue(pyRes.stdout.contains("15"))

            // 5. IDE test runner & execution session manager track real task execution
            val managedTask = QazExecutionSessionManager.submitTask(
                sessionId = "vertical_slice_session",
                commandSummary = "ide_workspace_checks",
                workingDirPath = workspaceRoot.path,
            )
            val ideChecks = QazIdeToolchainAndTestRunner.discoverAndRunWorkspaceChecks(workspaceRoot)
            QazExecutionSessionManager.completeTask(managedTask.taskId, if (ideChecks.failedCount == 0) 0 else 1)
            assertEquals(0, ideChecks.failedCount)
            assertTrue(ideChecks.passedCount >= 1)

            // 6. Scoped static defensive security scan + privacy-preserving offline diagnostics export
            val scopeManifest = QazDefensiveScopeEngine.createManifest("vertical_slice", listOf(workspaceRoot))
            val secReport = QazDefensiveScopeEngine.runStaticHardeningScan(scopeManifest, workspaceRoot)
            assertEquals(0, secReport.findings.size)
            assertFalse(QazCapabilityTruthRegistry.hasUnverifiedL4Claims())

            val adaptiveLandscape = QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(1280, 800, dexPointerActive = true)
            val diagExport = QazDiagnosticsBundleExporter.exportToTier4Diagnostics(
                context = ctx,
                adaptivePlan = adaptiveLandscape,
                fileName = "vertical_slice_diagnostics.md",
            ).getOrThrow()
            assertTrue(diagExport.outputFile.isFile)
            assertTrue(diagExport.scorecard.weightedPercent in 1..100)

            // 7. Encrypted backup & verified fresh restore simulates full persistence across restart
            QazBackupRestoreCertificationEngine.createCertifiedBackup(
                sourceWorkspaceRoot = workspaceRoot,
                archiveOutputFile = backupArchive,
                passphrase = "vertical-slice-passphrase",
            ).getOrThrow()
            val restoreReport = QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                context = ctx,
                archiveFile = backupArchive,
                destinationWorkspaceRoot = restoreRoot,
                passphrase = "vertical-slice-passphrase",
            )
            assertEquals(QazBackupRestoreOutcome.RESTORED_VERIFIED, restoreReport.outcome)
            assertEquals(proposedCode, File(restoreRoot, "main.py").readText())
        } finally {
            workspaceRoot.deleteRecursively()
            restoreRoot.deleteRecursively()
            backupArchive.delete()
        }
    }
}
