package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.engines.QazAccessibilityAndPseudoLocaleEngine
import com.example.qaz.engines.QazExecutionSessionManager
import com.example.qaz.engines.QazManagedTaskStatus
import com.example.qaz.engines.QazProcessProvenance
import com.example.qaz.engines.QazTerminalBackendKind
import com.example.qaz.engines.QazWorkspaceIdentityRegistry
import com.example.qaz.model.IsolationTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.io.path.createTempDirectory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave13SessionsSafAndA11ySurfacesTest {

    @Test
    fun executionSessionManagerSeparatesOsPidsFromQazJobsAndCancelsCleanly() {
        QazExecutionSessionManager.resetForTest()
        val tempRoot = createTempDirectory("qaz_wave13_exec_").toFile()
        try {
            val backend = QazExecutionSessionManager.inspectActiveTerminalBackend(nativePtyLoaded = false)
            assertEquals(QazTerminalBackendKind.PIPE_SHELL_FALLBACK, backend)
            assertFalse(backend.supportsInteractiveTty)

            val session = QazExecutionSessionManager.openSession(
                label = "Wave 13 Shell",
                workingDir = tempRoot,
                backend = backend,
            )
            var cancelHookInvoked = false
            val managedJob = QazExecutionSessionManager.submitTask(
                sessionId = session.sessionId,
                commandSummary = "ide-check",
                workingDirPath = tempRoot.path,
                provenance = QazProcessProvenance.QAZ_MANAGED_JOB,
                measuredOsPid = 99999L, // MUST be stripped for QAZ_MANAGED_JOB
                onCancel = { cancelHookInvoked = true },
            )
            assertNull("QAZ_MANAGED_JOB must never carry a synthetic OS PID", managedJob.osPid)

            val osJob = QazExecutionSessionManager.submitTask(
                sessionId = session.sessionId,
                commandSummary = "/system/bin/sh -c true",
                workingDirPath = tempRoot.path,
                provenance = QazProcessProvenance.MEASURED_OS_PROCESS,
                measuredOsPid = 4242L,
            )
            assertEquals(4242L, osJob.osPid)

            val snapRunning = QazExecutionSessionManager.snapshot(nativePtyLoaded = false)
            assertEquals(1, snapRunning.openSessionCount)
            assertEquals(2, snapRunning.runningTaskCount)
            assertEquals(1, snapRunning.measuredOsProcessCount)
            assertEquals(1, snapRunning.qazManagedJobCount)

            val cancelled = QazExecutionSessionManager.cancelTask(managedJob.taskId, "User pressed Stop")
            assertEquals(QazManagedTaskStatus.CANCELLED, cancelled?.status)
            assertTrue(cancelHookInvoked)

            QazExecutionSessionManager.closeSession(session.sessionId, exitCode = 0)
            val cleaned = QazExecutionSessionManager.cleanupClosed()
            assertTrue(cleaned >= 3) // 1 closed session + 2 finished/cancelled tasks
        } finally {
            QazExecutionSessionManager.resetForTest()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun workspaceIdentityAtomicSaveDetectsConflictsCreatesBackupsAndAuditsSafGrants() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val safGrants = QazWorkspaceIdentityRegistry.auditPersistedSafGrants(context)
        assertTrue("SAF grant audit should succeed safely even when empty", safGrants.isEmpty())

        val tier4Root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        tier4Root.mkdirs()
        val probeRel = "wave13_atomic_test.txt"
        val probeFile = File(tier4Root, probeRel)
        try {
            val first = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                workspaceRoot = tier4Root,
                relativePath = probeRel,
                content = "version-one\n",
            ).getOrThrow()
            assertFalse(first.conflictDetected)
            assertEquals(64, first.identity.sha256Hex?.length)

            val second = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                workspaceRoot = tier4Root,
                relativePath = probeRel,
                content = "version-two\n",
                expectedPriorSha256 = "0000000000000000000000000000000000000000000000000000000000000000",
            ).getOrThrow()
            assertTrue("Stale expectedPriorSha256 must flag conflictDetected", second.conflictDetected)
            assertTrue("Overwriting an existing file must create a backup snapshot", second.backupFile?.isFile == true)
            second.backupFile?.delete()
        } finally {
            probeFile.delete()
        }
    }

    @Test
    fun accessibilityAndPseudoLocaleAuditPassesAllFiveChecksAndPreservesPlaceholders() {
        val audit = QazAccessibilityAndPseudoLocaleEngine.runAccessibilityAndLocaleAudit()
        assertTrue(audit.passed)
        assertEquals(5, audit.totalCount)
        assertEquals(5, audit.passedCount)
        assertEquals(48, audit.minTouchTargetDp)

        val preview = QazAccessibilityAndPseudoLocaleEngine.pseudoLocalize("Export %d files ({tier})")
        assertTrue(preview.contains("%d"))
        assertTrue(preview.contains("{tier}"))
        assertTrue(preview.length > "Export %d files ({tier})".length)
    }
}
