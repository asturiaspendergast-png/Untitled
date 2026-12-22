package com.example

import android.content.Context
import androidx.compose.ui.input.key.Key
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.engines.QazBackupRestoreCertificationEngine
import com.example.qaz.engines.QazBackupRestoreOutcome
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import com.example.qaz.engines.QazHardwareShortcutAction
import com.example.qaz.engines.QazInputAndPostureObserver
import com.example.qaz.engines.QazMediaDspAndSoakCertifier
import com.example.qaz.model.DesktopRoute
import com.example.qaz.ui.formatHardwareShortcutAction
import java.io.File
import kotlin.io.path.createTempDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave16BackupDiagnosticsDspAndInputUiTest {

    @Test
    fun certifiedBackupRestoresVerifiedAndRejectsWrongPassphraseFailClosed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceDir = createTempDirectory("qaz_wave16_bk_src_").toFile()
        val destDir = createTempDirectory("qaz_wave16_bk_dst_").toFile()
        val badDestDir = createTempDirectory("qaz_wave16_bk_bad_").toFile()
        val archive = File(sourceDir, ".qaz_backups/snapshot.qazenc")
        try {
            File(sourceDir, "notes/plan.md").apply {
                parentFile?.mkdirs()
                writeText("QAZ Wave 16 verified snapshot payload\n")
            }

            val created = QazBackupRestoreCertificationEngine.createCertifiedBackup(
                sourceWorkspaceRoot = sourceDir,
                archiveOutputFile = archive,
                passphrase = "CorrectHorseBattery99!",
            ).getOrThrow()

            assertEquals(1, created.fileCount)
            assertEquals(QazBackupRestoreCertificationEngine.CURRENT_BACKUP_SCHEMA_VERSION, created.schemaVersion)
            assertTrue(created.manifestSha256.length == 64)
            assertTrue(archive.isFile)

            val restored = QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                context = context,
                archiveFile = archive,
                destinationWorkspaceRoot = destDir,
                passphrase = "CorrectHorseBattery99!",
            )
            assertEquals(QazBackupRestoreOutcome.RESTORED_VERIFIED, restored.outcome)
            assertEquals(1, restored.restoredFileCount)
            assertEquals(
                "QAZ Wave 16 verified snapshot payload\n",
                File(destDir, "notes/plan.md").readText(),
            )

            val rejected = QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                context = context,
                archiveFile = archive,
                destinationWorkspaceRoot = badDestDir,
                passphrase = "WrongPassphrase!!",
            )
            assertEquals(QazBackupRestoreOutcome.REJECTED_WRONG_KEY_OR_CORRUPTED, rejected.outcome)
            assertEquals(0, rejected.restoredFileCount)
            assertFalse(File(badDestDir, "notes/plan.md").exists())
        } finally {
            sourceDir.deleteRecursively()
            destDir.deleteRecursively()
            badDestDir.deleteRecursively()
        }
    }

    @Test
    fun diagnosticsExporterComputesEvidenceScorecardAndRedactsSecrets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(QazCapabilityTruthRegistry.hasUnverifiedL4Claims())

        val exported = QazDiagnosticsBundleExporter.exportToTier4Diagnostics(
            context = context,
            extraNotes = "Debug note with secret sk-ant-api03-SECRETTOKENVALUE1234567890",
            fileName = "wave16_test_diag.md",
        ).getOrThrow()

        assertTrue(exported.outputFile.isFile)
        assertEquals(8, exported.scorecard.dimensions.size)
        assertTrue(exported.scorecard.weightedPercent in 1..100)
        assertFalse(
            "Exported diagnostics markdown must redact bearer/API tokens",
            exported.redactedMarkdown.contains("SECRETTOKENVALUE1234567890"),
        )
        assertTrue(exported.redactedMarkdown.contains("Weighted Readiness Scorecard"))
    }

    @Test
    fun skullGemsDspAndRealFftSoakCertifierPassesEndToEnd() {
        val scratch = createTempDirectory("qaz_wave16_soak_").toFile()
        try {
            val report = QazMediaDspAndSoakCertifier.runFullCertification(scratchRoot = scratch)
            assertTrue("Reference 440Hz/4000Hz FFT must pass", report.spectral.passed)
            assertTrue("All 4 synth DSP effects must mutate PCM", report.dspMutation.allEffectsAlterSignal)
            assertTrue("24-cycle latency soak must stay within budget", report.soak.passed)
            assertTrue("Full media/soak certification must pass", report.allPassed)
        } finally {
            scratch.deleteRecursively()
        }
    }

    @Test
    fun hardwareInputObserverAndShortcutVerifierResolveDeterministically() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val input = QazInputAndPostureObserver.inspectInputDevices(context)
        assertTrue(input.keyboardNavigationHint.isNotBlank())

        assertEquals(
            QazHardwareShortcutAction.ToggleCommandPalette,
            QazInputAndPostureObserver.resolveShortcut(Key.K, isCtrlPressed = true, isShiftPressed = false),
        )
        assertEquals(
            QazHardwareShortcutAction.ToggleThemeMode,
            QazInputAndPostureObserver.resolveShortcut(Key.T, isCtrlPressed = true, isShiftPressed = true),
        )
        assertEquals(
            QazHardwareShortcutAction.OpenQazLink,
            QazInputAndPostureObserver.resolveShortcut(Key.L, isCtrlPressed = true, isShiftPressed = true),
        )
        assertEquals(
            QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.TERMINAL),
            QazInputAndPostureObserver.resolveShortcut(Key.Two, isCtrlPressed = true, isShiftPressed = false),
        )
        assertEquals(
            QazHardwareShortcutAction.DismissOverlay,
            QazInputAndPostureObserver.resolveShortcut(Key.Escape, isCtrlPressed = false, isShiftPressed = false),
        )
        assertTrue(
            formatHardwareShortcutAction(QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.VIM_EDITOR))
                .contains("VIM_EDITOR"),
        )
    }
}
