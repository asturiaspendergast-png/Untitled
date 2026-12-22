package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class QazPortableProjectAndBackupTest {

    @Test
    fun portableProjectRoundTripsAcrossAndroidWindowsAndLinuxWithoutPathLeakage() {
        val starter = QazPortableProjectSchema.createStarterProject(
            projectId = "qaz-cross-os-demo",
            name = "QAZ Cross OS Demo",
            sourceHostOs = QazHostOsFamily.ANDROID,
        )
        assertTrue(QazPortableProjectSchema.validateBundle(starter).valid)

        val zipBytes = QazPortableProjectArchiveCodec.exportToZipBytes(starter).getOrThrow()
        val imported = QazPortableProjectArchiveCodec.importFromZipBytes(zipBytes).getOrThrow()

        assertEquals(starter.manifest.projectId, imported.manifest.projectId)
        assertEquals(starter.manifest.name, imported.manifest.name)
        assertEquals(starter.manifest.createdByHostOs, imported.manifest.createdByHostOs)
        assertEquals(starter.runConfig, imported.runConfig)
        assertEquals(starter.taskPresets, imported.taskPresets)
        assertEquals(starter.files, imported.files)
        assertEquals(starter.files.size, imported.manifest.assetSha256.size)

        val tempDir = Files.createTempDirectory("qazproj_dir_roundtrip_").toFile()
        try {
            val exportedDir = QazPortableProjectArchiveCodec.exportToDirectory(imported, tempDir).getOrThrow()
            assertTrue(File(exportedDir, "qaz-project.json").isFile)
            assertTrue(File(exportedDir, ".qaz/run-config.json").isFile)
            assertTrue(File(exportedDir, "src/main.py").isFile)

            val fromDir = QazPortableProjectArchiveCodec.importFromDirectory(exportedDir).getOrThrow()
            assertEquals(starter.files, fromDir.files)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun portableValidatorRejectsAbsolutePathsTraversalAndSecrets() {
        val starter = QazPortableProjectSchema.createStarterProject()

        val androidPathLeak = starter.copy(
            files = starter.files + ("src/leak.py" to "DB='/data/user/0/com.example/files/qaz.db'\n"),
        )
        assertFalse(QazPortableProjectSchema.validateBundle(androidPathLeak).valid)
        assertTrue(QazPortableProjectArchiveCodec.exportToZipBytes(androidPathLeak).isFailure)

        val windowsPathLeak = starter.copy(
            files = starter.files + ("src/win.py" to "CFG=r'C:\\Users\\Alice\\QazGemstone'\n"),
        )
        assertFalse(QazPortableProjectSchema.validateBundle(windowsPathLeak).valid)

        val secretFile = starter.copy(
            files = starter.files + (".env" to "API_KEY=AIzaSyExampleSecretValue12345678901"),
        )
        assertFalse(QazPortableProjectSchema.validateBundle(secretFile).valid)

        val traversalPath = starter.copy(
            files = starter.files + ("../outside.txt" to "escaped"),
        )
        assertFalse(QazPortableProjectSchema.validateBundle(traversalPath).valid)

        // Direct ZipSlip crafted archive must be rejected on import
        val maliciousZip = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("../../evil.sh"))
                zos.write("echo nope".toByteArray())
                zos.closeEntry()
            }
            baos.toByteArray()
        }
        assertTrue(QazPortableProjectArchiveCodec.importFromZipBytes(maliciousZip).isFailure)
    }

    @Test
    fun encryptedBackupVerifiesStagingDetectsTamperingAndRollsBackCleanly() {
        val tempRoot = Files.createTempDirectory("qaz_encrypted_backup_test_").toFile()
        try {
            val passphrase = "correct-horse-cyberdeck".toCharArray()
            val payload = mapOf(
                "projects/demo.txt" to "hello qaz encrypted backup".toByteArray(),
                "metadata/schema.txt" to "schemaVersion=2".toByteArray(),
            )
            val artifact = QazEncryptedWorkspaceBackupCodec.createEncryptedBackup(
                backupId = "bak-test-01",
                passphrase = passphrase,
                appVersionName = "Beta_Version 1.0",
                appVersionCode = 28,
                databaseVersion = 2,
                sourceHostOs = QazHostOsFamily.LINUX,
                categories = listOf(QazBackupCategory.PROJECTS, QazBackupCategory.DATABASE_METADATA),
                files = payload,
            ).getOrThrow()

            val stagingDir = File(tempRoot, "staging")
            val targetDir = File(tempRoot, "workspace")
            val rollbackDir = File(tempRoot, "rollback")

            // Seed original file to verify rollback preservation
            val existingFile = File(targetDir, "existing_user_data.txt").apply {
                parentFile?.mkdirs()
                writeText("must-survive-rollback")
            }

            // Simulate activation failure -> rollback restores original workspace
            val rollbackResult = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = artifact,
                passphrase = passphrase,
                stagingDir = stagingDir,
                targetWorkspaceDir = targetDir,
                rollbackDir = rollbackDir,
                simulatePostStageFailure = true,
            )
            assertTrue(rollbackResult.verified)
            assertTrue(rollbackResult.rolledBack)
            assertFalse(rollbackResult.activatedAtomically)
            assertTrue(existingFile.isFile)
            assertEquals("must-survive-rollback", existingFile.readText())

            // Full atomic restore succeeds
            val okResult = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = artifact,
                passphrase = passphrase,
                stagingDir = stagingDir,
                targetWorkspaceDir = targetDir,
                rollbackDir = rollbackDir,
                simulatePostStageFailure = false,
            )
            assertTrue(okResult.verified)
            assertTrue(okResult.activatedAtomically)
            assertEquals(2, okResult.checksumMatchesCount)
            assertEquals("hello qaz encrypted backup", File(targetDir, "projects/demo.txt").readText())

            // Wrong passphrase fails closed
            val badPass = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = artifact,
                passphrase = "wrong-passphrase-999".toCharArray(),
                stagingDir = stagingDir,
                targetWorkspaceDir = File(tempRoot, "bad_pass_ws"),
                rollbackDir = File(tempRoot, "bad_pass_rb"),
            )
            assertFalse(badPass.verified)
            assertFalse(badPass.activatedAtomically)

            // Tampered ciphertext fails closed
            val tampered = artifact.copy(ciphertextBase64 = artifact.ciphertextBase64.reversed())
            val tamperedRes = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = tampered,
                passphrase = passphrase,
                stagingDir = stagingDir,
                targetWorkspaceDir = File(tempRoot, "tamper_ws"),
                rollbackDir = File(tempRoot, "tamper_rb"),
            )
            assertFalse(tamperedRes.verified)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
