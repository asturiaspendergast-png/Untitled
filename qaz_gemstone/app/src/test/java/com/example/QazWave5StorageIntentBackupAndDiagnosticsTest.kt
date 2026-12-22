package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.engines.QazBackupRestoreCertificationEngine
import com.example.qaz.engines.QazBackupRestoreOutcome
import com.example.qaz.engines.QazDiagnosticsBundleExporter
import com.example.qaz.engines.QazInboundIntentAction
import com.example.qaz.engines.QazInboundIntentRouter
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
class QazWave5StorageIntentBackupAndDiagnosticsTest {

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `FM-01 atomicSaveWithBackup writes verified sha256, creates backup, detects conflict, and blocks traversal`() {
        val ws = File(appContext().cacheDir, "qaz_wave5_ws_${System.nanoTime()}").apply { mkdirs() }
        try {
            val first = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                workspaceRoot = ws,
                relativePath = "src/main.py",
                content = "print('v1')\n",
            ).getOrThrow()

            assertFalse(first.conflictDetected)
            assertEquals("main.py", first.identity.displayName)
            assertEquals(QazWorkspaceIdentityRegistry.sha256Hex("print('v1')\n"), first.identity.sha256Hex)

            val second = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                workspaceRoot = ws,
                relativePath = "src/main.py",
                content = "print('v2')\n",
                expectedPriorSha256 = "0000000000000000000000000000000000000000000000000000000000000000",
            ).getOrThrow()

            assertTrue("Expected conflict when prior SHA-256 differs", second.conflictDetected)
            val backupFile = requireNotNull(second.backupFile) { "Expected .qaz_backups/*.bak file on overwrite" }
            assertTrue(backupFile.isFile)
            assertEquals("print('v1')\n", backupFile.readText())
            assertEquals("print('v2')\n", File(ws, "src/main.py").readText())

            val traversal = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                workspaceRoot = ws,
                relativePath = "../escape.txt",
                content = "blocked",
            )
            assertTrue("Path traversal must fail closed", traversal.isFailure)
        } finally {
            ws.deleteRecursively()
        }
    }

    @Test
    fun `FM-02 QazInboundIntentRouter routes audio, m3u8, python share text, and rejects unsafe schemes`() {
        val ctx = appContext()

        val audioIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://com.example.docs/track_01.flac"), "audio/flac")
        }
        val audioAction = QazInboundIntentRouter.parseIntent(ctx, audioIntent)
        assertTrue(audioAction is QazInboundIntentAction.OpenAudioUri)
        assertEquals("track_01.flac", (audioAction as QazInboundIntentAction.OpenAudioUri).displayName)

        val m3uIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://com.example.docs/night_mix.m3u8"), "audio/x-mpegurl")
        }
        val m3uAction = QazInboundIntentRouter.parseIntent(ctx, m3uIntent)
        assertTrue(m3uAction is QazInboundIntentAction.ImportM3uPlaylist)

        val pyShareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "synth_helper")
            putExtra(Intent.EXTRA_TEXT, "def hello():\n    print('qaz')\n")
        }
        val pyAction = QazInboundIntentRouter.parseIntent(ctx, pyShareIntent)
        assertTrue(pyAction is QazInboundIntentAction.ImportSharedCodeOrText)
        val imported = pyAction as QazInboundIntentAction.ImportSharedCodeOrText
        assertTrue(imported.openInPythonLab)
        assertEquals("synth_helper.py", imported.fileName)

        val unsafeIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("javascript:alert(1)")
        }
        val unsafeAction = QazInboundIntentRouter.parseIntent(ctx, unsafeIntent)
        assertTrue(unsafeAction is QazInboundIntentAction.Ignored)
    }

    @Test
    fun `DB-02 certified backup restores verified bytes, rejects wrong key or tamper or future schema, and preserves revoked SAF URIs`() {
        val ctx = appContext()
        val base = File(ctx.cacheDir, "qaz_wave5_backup_${System.nanoTime()}").apply { mkdirs() }
        try {
            val srcRoot = File(base, "src").apply { mkdirs() }
            File(srcRoot, "notes/readme.md").apply {
                parentFile?.mkdirs()
                writeText("QAZ certified workspace backup payload")
            }
            val archive = File(base, "workspace.qazbk")
            val revokedSaf = "content://com.android.externalstorage.documents/document/primary%3AMusic%2Frevoked.ogg"

            val bundle = QazBackupRestoreCertificationEngine.createCertifiedBackup(
                sourceWorkspaceRoot = srcRoot,
                archiveOutputFile = archive,
                passphrase = "qaz-cert-passphrase-2026",
                externalSafUris = listOf(revokedSaf),
            ).getOrThrow()

            assertEquals(1, bundle.fileCount)
            assertEquals(1, bundle.safRecordCount)
            assertTrue(archive.isFile)

            // 1. Fresh restore succeeds with exact bytes & preserves revoked SAF URI honestly
            val freshDest = File(base, "restored_fresh")
            val okReport = QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                context = ctx,
                archiveFile = archive,
                destinationWorkspaceRoot = freshDest,
                passphrase = "qaz-cert-passphrase-2026",
            )
            assertEquals(QazBackupRestoreOutcome.RESTORED_VERIFIED, okReport.outcome)
            assertEquals(1, okReport.restoredFileCount)
            assertEquals("QAZ certified workspace backup payload", File(freshDest, "notes/readme.md").readText())
            assertEquals(listOf(revokedSaf), okReport.preservedSafUris)
            assertEquals(listOf(revokedSaf), okReport.revokedSafUris)

            // 2. Wrong passphrase fails closed
            val wrongKeyReport = QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                context = ctx,
                archiveFile = archive,
                destinationWorkspaceRoot = File(base, "restored_wrong_key"),
                passphrase = "wrong-passphrase-999",
            )
            assertEquals(QazBackupRestoreOutcome.REJECTED_WRONG_KEY_OR_CORRUPTED, wrongKeyReport.outcome)
            assertEquals(0, wrongKeyReport.restoredFileCount)

            // 3. Tampered ciphertext fails closed
            val tamperedFile = File(base, "tampered.qazbk")
            val tamperedBytes = archive.readBytes().copyOf()
            tamperedBytes[tamperedBytes.lastIndex] = (tamperedBytes[tamperedBytes.lastIndex].toInt() xor 0xFF).toByte()
            tamperedFile.writeBytes(tamperedBytes)
            val tamperedReport = QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                context = ctx,
                archiveFile = tamperedFile,
                destinationWorkspaceRoot = File(base, "restored_tampered"),
                passphrase = "qaz-cert-passphrase-2026",
            )
            assertEquals(QazBackupRestoreOutcome.REJECTED_WRONG_KEY_OR_CORRUPTED, tamperedReport.outcome)

            // 4. Unsupported future schema version fails closed
            val futureArchive = File(base, "future_schema.qazbk")
            QazBackupRestoreCertificationEngine.createCertifiedBackup(
                sourceWorkspaceRoot = srcRoot,
                archiveOutputFile = futureArchive,
                passphrase = "qaz-cert-passphrase-2026",
                schemaVersionOverride = QazBackupRestoreCertificationEngine.CURRENT_BACKUP_SCHEMA_VERSION + 5,
            ).getOrThrow()
            val futureReport = QazBackupRestoreCertificationEngine.restoreCertifiedBackup(
                context = ctx,
                archiveFile = futureArchive,
                destinationWorkspaceRoot = File(base, "restored_future"),
                passphrase = "qaz-cert-passphrase-2026",
            )
            assertEquals(QazBackupRestoreOutcome.REJECTED_UNSUPPORTED_SCHEMA_VERSION, futureReport.outcome)
        } finally {
            base.deleteRecursively()
        }
    }

    @Test
    fun `OPS-01 offline diagnostics exporter computes weighted scorecard, redacts secrets, and writes Tier 4 report`() {
        val ctx = appContext()
        val secretSample = "sk-test-1234567890abcdefghijklmnop"
        val exported = QazDiagnosticsBundleExporter.exportToTier4Diagnostics(
            context = ctx,
            extraNotes = "Operator note containing leaked token=$secretSample and bearer Bearer abcdef1234567890xyz",
            fileName = "wave5_test_diagnostics.md",
        ).getOrThrow()

        assertEquals(8, exported.scorecard.dimensions.size)
        assertEquals(100, exported.scorecard.dimensions.sumOf { it.weight })
        assertTrue(exported.scorecard.weightedPercent in 1..100)
        assertTrue(exported.outputFile.isFile)
        assertFalse("Secret token must be redacted from diagnostics export", exported.redactedMarkdown.contains(secretSample))
        assertTrue(exported.redactedMarkdown.contains("Offline Local Export Only"))
        assertTrue(exported.redactedMarkdown.contains("Weighted Readiness Scorecard"))
    }
}
