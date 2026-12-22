package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.core.QazAudioBus
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.data.QazPackageCatalog
import com.example.qaz.engines.QazDefensiveScopeEngine
import com.example.qaz.engines.QazExecutionSessionManager
import com.example.qaz.engines.QazManagedTaskStatus
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazProcessProvenance
import com.example.qaz.engines.QazTerminalBackendKind
import com.example.qaz.engines.QazToolActionKind
import com.example.qaz.engines.QazToolExecutionStatus
import com.example.qaz.engines.QazToolRequest
import com.example.qaz.engines.QazUnifiedToolBroker
import com.example.qaz.engines.X11DisplayServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave2ExecutionSecurityAndAudioMixerTest {

    private lateinit var context: Context
    private lateinit var workspaceDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazExecutionSessionManager.resetForTest()
        QazUnifiedToolBroker.resetForTest()
        workspaceDir = File(context.cacheDir, "qaz_wave2_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        QazExecutionSessionManager.resetForTest()
        QazUnifiedToolBroker.resetForTest()
        workspaceDir.deleteRecursively()
    }

    @Test
    fun executionManagerReportsPipeShellHonestlyAndCancelsSessionTasks() {
        val pipeBackend = QazExecutionSessionManager.inspectActiveTerminalBackend(nativePtyLoaded = false)
        assertEquals(QazTerminalBackendKind.PIPE_SHELL_FALLBACK, pipeBackend)
        assertFalse(pipeBackend.supportsInteractiveTty)
        assertFalse(pipeBackend.supportsSigwinchResize)
        assertFalse(pipeBackend.supportsJobControl)

        val ptyBackend = QazExecutionSessionManager.inspectActiveTerminalBackend(nativePtyLoaded = true)
        assertEquals(QazTerminalBackendKind.NATIVE_PTY_SO, ptyBackend)
        assertTrue(ptyBackend.supportsInteractiveTty)
        assertTrue(ptyBackend.supportsJobControl)

        val session = QazExecutionSessionManager.openSession(
            label = "Build Session",
            workingDir = workspaceDir,
            backend = pipeBackend,
        )
        var cancelHookCalled = false
        val virtualJob = QazExecutionSessionManager.submitTask(
            sessionId = session.sessionId,
            commandSummary = "run-lint",
            workingDirPath = workspaceDir.absolutePath,
            provenance = QazProcessProvenance.QAZ_MANAGED_JOB,
            measuredOsPid = 9999L, // Must be stripped for QAZ_MANAGED_JOB (TR-04)
            onCancel = { cancelHookCalled = true },
        )
        assertNull("QAZ managed jobs must never invent OS PIDs", virtualJob.osPid)

        val realProcess = QazExecutionSessionManager.submitTask(
            sessionId = session.sessionId,
            commandSummary = "/system/bin/sh",
            workingDirPath = workspaceDir.absolutePath,
            provenance = QazProcessProvenance.MEASURED_OS_PROCESS,
            measuredOsPid = 4321L,
        )
        assertEquals(4321L, realProcess.osPid)

        QazExecutionSessionManager.closeSession(session.sessionId, exitCode = 0)
        assertTrue("Closing parent session must invoke cancellation hook", cancelHookCalled)
        assertTrue(QazExecutionSessionManager.listTasks(activeOnly = true).isEmpty())
        val updatedVirtual = QazExecutionSessionManager.listTasks().first { it.taskId == virtualJob.taskId }
        assertEquals(QazManagedTaskStatus.CANCELLED, updatedVirtual.status)
    }

    @Test
    fun unifiedToolBrokerEnforcesApprovalTokenScopeGuardAndSecretRedaction() {
        val secretSample = "sk-TestSyntheticSecretToken99887766"
        val sourceFile = File(workspaceDir, "app_config.txt").apply {
            writeText("mode=local\napi_key=$secretSample\n")
        }

        // Read-only succeeds immediately with secret redaction
        val readDecision = QazUnifiedToolBroker.submit(
            QazToolRequest(
                action = QazToolActionKind.READ_WORKSPACE_FILE,
                workspaceRoot = workspaceDir,
                relativeTargetPath = "app_config.txt",
            ),
        )
        assertEquals(QazToolExecutionStatus.EXECUTED, readDecision.status)
        assertFalse(readDecision.outputPayload.orEmpty().contains(secretSample))
        assertTrue(readDecision.outputPayload.orEmpty().contains("[REDACTED"))

        // Traversal and protected L1 targets are rejected fail-closed
        val escapeDecision = QazUnifiedToolBroker.submit(
            QazToolRequest(
                action = QazToolActionKind.APPLY_PATCH,
                workspaceRoot = workspaceDir,
                relativeTargetPath = "../outside.txt",
                proposedContent = "bad",
            ),
        )
        assertEquals(QazToolExecutionStatus.DENIED_OUT_OF_SCOPE, escapeDecision.status)

        val l1Decision = QazUnifiedToolBroker.submit(
            QazToolRequest(
                action = QazToolActionKind.APPLY_PATCH,
                workspaceRoot = workspaceDir,
                relativeTargetPath = "tier1/system.conf",
                proposedContent = "bad",
            ),
        )
        assertEquals(QazToolExecutionStatus.DENIED_OUT_OF_SCOPE, l1Decision.status)

        // Mutating APPLY_PATCH requires explicit approval token and creates backup
        val staged = QazUnifiedToolBroker.submit(
            QazToolRequest(
                action = QazToolActionKind.APPLY_PATCH,
                workspaceRoot = workspaceDir,
                relativeTargetPath = "app_config.txt",
                proposedContent = "mode=hardened\napi_key=$secretSample\n",
            ),
        )
        assertEquals(QazToolExecutionStatus.PENDING_APPROVAL, staged.status)
        assertNotNull(staged.approvalToken)
        assertTrue(staged.dryRunDiffPreview.orEmpty().contains("+mode=hardened"))
        assertFalse(staged.dryRunDiffPreview.orEmpty().contains(secretSample))
        // Disk remains untouched before approval
        assertTrue(sourceFile.readText().contains("mode=local"))

        // Wrong token fails closed
        val badApproval = QazUnifiedToolBroker.approveAndExecute(staged.requestId, "appr_wrong_token")
        assertEquals(QazToolExecutionStatus.DENIED_UNAPPROVED, badApproval.status)
        assertTrue(sourceFile.readText().contains("mode=local"))

        // Valid single-use token executes and creates reversible backup
        val approved = QazUnifiedToolBroker.approveAndExecute(staged.requestId, staged.approvalToken!!)
        assertEquals(QazToolExecutionStatus.EXECUTED, approved.status)
        assertTrue(sourceFile.readText().contains("mode=hardened"))
        assertNotNull(approved.backupPath)
        assertTrue(File(approved.backupPath!!).isFile)

        // Audit log contains zero raw secrets
        assertTrue(QazUnifiedToolBroker.auditLog().none { it.redactedSummary.contains(secretSample) })
    }

    @Test
    fun defensiveScopeEngineEnforcesScopeManifestAndDetectsHardeningFixtures() {
        val manifest = QazDefensiveScopeEngine.createManifest(
            workspaceId = "ws_defensive_test",
            authorizedRoots = listOf(workspaceDir),
        )
        assertTrue(QazDefensiveScopeEngine.verifyManifest(manifest))
        assertFalse(QazDefensiveScopeEngine.verifyManifest(manifest.copy(workspaceId = "tampered")))

        // Host guard allows loopback only, rejects external remote targets
        assertTrue(QazDefensiveScopeEngine.isTargetHostAuthorized(manifest, "127.0.0.1:8080"))
        assertTrue(QazDefensiveScopeEngine.isTargetHostAuthorized(manifest, "localhost"))
        assertFalse(QazDefensiveScopeEngine.isTargetHostAuthorized(manifest, "example.com"))
        assertFalse(QazDefensiveScopeEngine.isTargetHostAuthorized(manifest, "8.8.8.8"))

        // Out-of-scope directory rejected
        val externalDir = File(context.cacheDir, "qaz_unauthorized_${System.nanoTime()}").apply { mkdirs() }
        try {
            val rejected = QazDefensiveScopeEngine.runStaticHardeningScan(manifest, externalDir)
            assertFalse(rejected.scopeVerified)
            assertNotNull(rejected.rejectedReason)
        } finally {
            externalDir.deleteRecursively()
        }

        // Seed synthetic local defensive fixtures inside authorized workspace
        val syntheticToken = "ghp_SyntheticFixtureToken1234567890abcd"
        File(workspaceDir, "Fixture.kt").writeText(
            """
            const val TOKEN = "$syntheticToken"
            const val ENDPOINT = "http://insecure.example.test/api"
            val loader = DexClassLoader("/tmp/x.dex", "/tmp", null, null)
            """.trimIndent(),
        )
        File(workspaceDir, "AndroidManifest.xml").writeText(
            """<application android:debuggable="true" android:usesCleartextTraffic="true" />""",
        )

        val report = QazDefensiveScopeEngine.runStaticHardeningScan(manifest, workspaceDir)
        assertTrue(report.scopeVerified)
        assertEquals(2, report.filesScanned)
        val ruleIds = report.findings.map { it.ruleId }.toSet()
        assertTrue("Expected secret finding", "SEC-SECRET-001" in ruleIds)
        assertTrue("Expected cleartext finding", "SEC-CLEARTEXT-003" in ruleIds)
        assertTrue("Expected DCL finding", "SEC-DCL-004" in ruleIds)
        assertTrue("Expected manifest finding", "SEC-MANIFEST-005" in ruleIds)

        val markdown = QazDefensiveScopeEngine.exportRedactedMarkdownReport(report)
        assertFalse("Redacted report must never leak raw secret token", markdown.contains(syntheticToken))
        assertTrue(markdown.contains("SEC-SECRET-001"))
    }

    @Test
    fun mediaEnginePersistsImportedSafTracksAcrossRestartWithoutDroppingRevokedUris() {
        val engine1 = QazMediaEngine(context)
        engine1.clearCustomTracks()
        val testUri = Uri.parse("content://com.example.qaz.test.provider/audio/demo_session.ogg")
        engine1.addSafAudioTrack(testUri, "demo_session.ogg", autoPlay = false)
        assertTrue(engine1.state.value.playlist.any { it.safUri == testUri.toString() })
        engine1.shutdown()

        // Simulate app restart with fresh engine instance
        val engine2 = QazMediaEngine(context)
        val restored = engine2.state.value.playlist.firstOrNull { it.safUri == testUri.toString() }
        assertNotNull("Imported SAF track must survive engine restart", restored)
        assertTrue(
            "Revoked/unreadable URI should be flagged honestly without dropping track",
            restored!!.artist.contains("URI Grant Revoked") || restored.bitrateLabel.contains("URI Revoked"),
        )
        engine2.clearCustomTracks()
        engine2.shutdown()
    }

    @Test
    fun audioEngineMultiBusMixerIsolatesMutesAndDucksMusicBus() {
        val engine = QazAudioEngine(context = null)
        engine.debounceWindowMs = 0L

        assertEquals(1.0f, engine.effectiveGainFor(QazAudioBus.MUSIC), 0.001f)
        assertTrue(engine.canPlay(QazSoundEffect.COIN_TAP, bypassDebounce = true))
        assertTrue(engine.canPlay(QazSoundEffect.COMPANION_CHIRP, bypassDebounce = true))

        // Muting UI_CUES blocks UI effects while keeping SFX/COMPANION active
        engine.setBusMuted(QazAudioBus.UI_CUES, true)
        assertFalse(engine.canPlay(QazSoundEffect.COIN_TAP, bypassDebounce = true))
        assertEquals("BUS_MUTED_UI_CUES", engine.lastBlockedReason)
        assertTrue(engine.canPlay(QazSoundEffect.COMPANION_CHIRP, bypassDebounce = true))

        // Focus ducking attenuates MUSIC bus only
        engine.setBusGain(QazAudioBus.MUSIC, 0.8f)
        engine.setMusicDuckingActive(true, duckFactor = 0.25f)
        assertEquals(0.20f, engine.effectiveGainFor(QazAudioBus.MUSIC), 0.01f)
        assertEquals(1.0f, engine.effectiveGainFor(QazAudioBus.SFX), 0.001f)
        assertEquals(4, engine.mixerSnapshot().size)
        engine.shutdown()
    }

    @Test
    fun simulatedX11AndPackageCatalogSurfacesExposeHonestRuntimeClassifications() {
        val x11 = X11DisplayServer()
        assertTrue(x11.state.value.runtimeClassification.contains("Not X11 Binary Protocol"))
        assertTrue(QazPackageCatalog.RUNTIME_TRUTH_BANNER.contains("SIMULATED CATALOG"))
        assertFalse(QazCapabilityTruthRegistry.hasUnverifiedL4Claims())
    }
}
