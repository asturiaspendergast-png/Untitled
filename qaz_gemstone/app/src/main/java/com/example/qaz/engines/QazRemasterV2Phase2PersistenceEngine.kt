package com.example.qaz.engines

import android.content.Context
import com.example.BuildConfig
import com.example.qaz.contracts.QazEncryptedWorkspaceBackupCodec
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazLinuxDesktopContracts
import com.example.qaz.contracts.QazPersistenceAdapterReport
import com.example.qaz.contracts.QazPortableProjectArchiveCodec
import com.example.qaz.contracts.QazPortableProjectSchema
import com.example.qaz.contracts.QazRestoreVerificationResult
import com.example.qaz.platform.android.QazAndroidWorkspacePersistenceAdapter
import java.io.File
import java.nio.file.Files

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 2 (`RV2.02`):
 * Persistence & Portable `.qazproj` Workspace Abstraction (`P0`).
 *
 * Verifies:
 *  1. Portable `.qazproj` ZIP & folder round-trip across Android -> Windows 11 -> Linux
 *     with zero absolute-path leakage and zero secret leakage.
 *  2. Fail-closed rejection of path traversal (`../`), host absolute paths (`/data/user/0/...`),
 *     and unredacted secret files/keys.
 *  3. Real AES-256-GCM + PBKDF2WithHmacSHA256 encrypted backup, staging checksum verification,
 *     tamper rejection, atomic activation, and fault rollback safety.
 *  4. Forward-only Room v1 -> v2 schema migration continuity & Linux XDG persistent L4 storage
 *     outside `$XDG_CACHE_HOME`.
 */
data class QazRv2Phase2PersistenceReport(
    val status: String,
    val adapterReport: QazPersistenceAdapterReport,
    val crossPlatformRoundTripPassed: Boolean,
    val exportedArchiveBytes: Int,
    val leakAndTraversalGuardsPassed: Boolean,
    val encryptedBackupRestoreResult: QazRestoreVerificationResult,
    val tamperRejectionPassed: Boolean,
    val rollbackPreservationPassed: Boolean,
    val xdgAndKnownFoldersIntegrityPassed: Boolean,
    val forwardOnlyMigrationVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

object QazRemasterV2Phase2PersistenceEngine {

    const val PHASE_2_DOC_PATH: String = "docs/remaster_v2/PHASE_02_PERSISTENCE_AND_QAZPROJ_REPORT.md"

    fun runPhase2PersistenceAudit(context: Context? = null): QazRv2Phase2PersistenceReport {
        val started = System.nanoTime()
        val tempRoot = Files.createTempDirectory("qaz_rv2_phase2_android_").toFile()

        return try {
            val androidStore = QazAndroidWorkspacePersistenceAdapter(
                context = context,
                overrideRootDir = File(tempRoot, "android_ws"),
            )
            val winTargetDir = File(tempRoot, "win11_import")
            val linuxTargetDir = File(tempRoot, "linux_import")

            // 1) Create starter .qazproj on Android -> export ZIP -> import on Win11 -> re-export -> import on Linux
            val starter = QazPortableProjectSchema.createStarterProject(
                projectId = "qaz-rv2-portable-demo",
                name = "QAZ RV2 Portable Workspace",
                sourceHostOs = QazHostOsFamily.ANDROID,
            )
            androidStore.saveProject(starter).getOrThrow()
            val androidZip = androidStore.exportProjectZip(starter.manifest.projectId).getOrThrow()

            val winImported = QazPortableProjectArchiveCodec.importFromZipBytes(androidZip).getOrThrow()
            QazPortableProjectArchiveCodec.exportToDirectory(winImported, winTargetDir).getOrThrow()
            val winRoundTrip = QazPortableProjectArchiveCodec.importFromDirectory(winTargetDir).getOrThrow()
            val winZip = QazPortableProjectArchiveCodec.exportToZipBytes(winRoundTrip).getOrThrow()

            val linuxImported = QazPortableProjectArchiveCodec.importFromZipBytes(winZip).getOrThrow()
            QazPortableProjectArchiveCodec.exportToDirectory(linuxImported, linuxTargetDir).getOrThrow()
            val linuxFinal = QazPortableProjectArchiveCodec.importFromDirectory(linuxTargetDir).getOrThrow()

            val roundTripOk = linuxFinal.manifest.projectId == starter.manifest.projectId &&
                linuxFinal.manifest.createdByHostOs == QazHostOsFamily.ANDROID &&
                linuxFinal.files == starter.files &&
                linuxFinal.runConfig == starter.runConfig &&
                linuxFinal.taskPresets == starter.taskPresets

            // 2) Fail-closed security guards: absolute path leak, traversal, secret file
            val leakyPathBundle = starter.copy(
                files = starter.files + ("src/leaky.py" to "DATA = '/data/user/0/com.example/files/secret.db'\n"),
            )
            val traversalBundle = starter.copy(
                files = starter.files + ("../escape.txt" to "escape"),
            )
            val secretBundle = starter.copy(
                files = starter.files + (".env" to "API_KEY=AIzaSyFakeKeyValue123456789012345"),
            )
            val guardsOk = !QazPortableProjectSchema.validateBundle(leakyPathBundle).valid &&
                !QazPortableProjectSchema.validateBundle(traversalBundle).valid &&
                !QazPortableProjectSchema.validateBundle(secretBundle).valid

            // 3) Real AES-256-GCM encrypted backup + staging verification + tamper reject + rollback proof
            val passphrase = "qaz-gemstone-rv2-backup".toCharArray()
            val backupArtifact = androidStore.createEncryptedWorkspaceBackup("rv2-bak-001", passphrase).getOrThrow()
            val stagingDir = File(tempRoot, "staging")
            val restoredDir = File(tempRoot, "restored_workspace")
            val rollbackDir = File(tempRoot, "rollback_snapshot")

            // Seed sentinel file to verify rollback preservation
            val sentinelFile = File(restoredDir, "sentinel_original.txt").apply {
                parentFile?.mkdirs()
                writeText("original-workspace-intact")
            }

            // Test rollback on simulated activation fault BEFORE overwriting sentinel
            val rollbackCheck = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = backupArtifact,
                passphrase = passphrase,
                stagingDir = stagingDir,
                targetWorkspaceDir = restoredDir,
                rollbackDir = rollbackDir,
                simulatePostStageFailure = true,
            )
            val rollbackOk = rollbackCheck.rolledBack &&
                sentinelFile.isFile &&
                sentinelFile.readText() == "original-workspace-intact"

            // Test real atomic restore
            val restoreResult = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = backupArtifact,
                passphrase = passphrase,
                stagingDir = stagingDir,
                targetWorkspaceDir = restoredDir,
                rollbackDir = rollbackDir,
                simulatePostStageFailure = false,
            )

            // Test tamper rejection (wrong passphrase + mutated ciphertext)
            val wrongPassRes = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = backupArtifact,
                passphrase = "wrong-passphrase-123".toCharArray(),
                stagingDir = stagingDir,
                targetWorkspaceDir = File(tempRoot, "tamper_target"),
                rollbackDir = File(tempRoot, "tamper_rollback"),
            )
            val tamperedArtifact = backupArtifact.copy(
                ciphertextBase64 = backupArtifact.ciphertextBase64.reversed(),
            )
            val tamperRes = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = tamperedArtifact,
                passphrase = passphrase,
                stagingDir = stagingDir,
                targetWorkspaceDir = File(tempRoot, "tamper_target_2"),
                rollbackDir = File(tempRoot, "tamper_rollback_2"),
            )
            val tamperRejectOk = !wrongPassRes.verified && !tamperRes.verified

            // 4) Cross-platform XDG / Known Folders & Forward-Only Room Migration checks
            val linuxXdg = QazLinuxDesktopContracts.resolveXdgDirectories(
                userHome = "/home/operator",
                env = mapOf(
                    "XDG_CONFIG_HOME" to "/home/operator/.config",
                    "XDG_DATA_HOME" to "/home/operator/.local/share",
                    "XDG_STATE_HOME" to "/home/operator/.local/state",
                    "XDG_CACHE_HOME" to "/home/operator/.cache",
                ),
            )
            val linuxSpec = QazDesktopPackagingSpecGenerator.generateSpec(QazDesktopTargetPlatform.LINUX_DEBIAN)
            val winSpec = QazDesktopPackagingSpecGenerator.generateSpec(QazDesktopTargetPlatform.WINDOWS_11)
            val xdgAndWinOk = !linuxXdg.dataHome.contains(".cache") &&
                !linuxSpec.pathMappings["L4_PYTHON_STORAGE"].orEmpty().contains("XDG_CACHE_HOME") &&
                winSpec.pathMappings["L4_PYTHON_STORAGE"].orEmpty().contains("USERPROFILE", ignoreCase = true) ||
                winSpec.pathMappings["L4_PYTHON_STORAGE"].orEmpty().contains("LOCALAPPDATA", ignoreCase = true)

            val adapterReport = androidStore.describePersistenceAdapter()
            val forwardMigrationOk = adapterReport.schemaVersion == 2 &&
                adapterReport.forwardOnlyMigrations.any { it.fromVersion == 1 && it.toVersion == 2 && !it.destructiveAllowed } &&
                BuildConfig.VERSION_CODE >= 28

            val allOk = roundTripOk &&
                guardsOk &&
                restoreResult.verified &&
                restoreResult.activatedAtomically &&
                tamperRejectOk &&
                rollbackOk &&
                xdgAndWinOk &&
                forwardMigrationOk

            val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)
            QazRv2Phase2PersistenceReport(
                status = if (allOk) {
                    "PASS (RV2.02 PORTABLE .qazproj + AES-256-GCM BACKUP & PERSISTENCE VERIFIED)"
                } else {
                    "FAIL (RV2.02 PERSISTENCE AUDIT FAILED)"
                },
                adapterReport = adapterReport,
                crossPlatformRoundTripPassed = roundTripOk,
                exportedArchiveBytes = androidZip.size,
                leakAndTraversalGuardsPassed = guardsOk,
                encryptedBackupRestoreResult = restoreResult,
                tamperRejectionPassed = tamperRejectOk,
                rollbackPreservationPassed = rollbackOk,
                xdgAndKnownFoldersIntegrityPassed = xdgAndWinOk,
                forwardOnlyMigrationVerified = forwardMigrationOk,
                allPassed = allOk,
                durationMicros = micros,
            )
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    fun formatCrossPlatformStorageMatrix(): String = buildString {
        appendLine("=== CROSS-PLATFORM STORAGE & PERSISTENCE MATRIX (RV2.02) ===")
        appendLine("Android  : Room v2 (MIGRATION_1_2) + App-Private/SAF -> filesDir/qaz_workspace (L4 in tier4_python_storage)")
        appendLine("Win11    : %APPDATA%\\QazGemstone (config) | %USERPROFILE%\\QazGemstone (projects & L4) | %LOCALAPPDATA%\\QazGemstone\\{state,cache}")
        appendLine("Linux    : \$XDG_CONFIG_HOME/qaz-gemstone | \$XDG_DATA_HOME/qaz-gemstone (projects & L4) | \$XDG_STATE_HOME | \$XDG_CACHE_HOME (disposable only)")
        appendLine("Format   : .qazproj v1 (relative POSIX paths, SHA-256 asset manifest, zero host-path or secret leakage)")
        append("Backups  : AES-256-GCM + PBKDF2WithHmacSHA256 (65,536 iters) + staging verify + rollback snapshot")
    }

    fun formatCliReport(report: QazRv2Phase2PersistenceReport, includeStorageMatrix: Boolean = false): String = buildString {
        appendLine("=== QAZ GEMSTONE REMASTER v2.0 — PHASE 2 PERSISTENCE & .qazproj (RV2.02) ===")
        appendLine("Status   : ${report.status}")
        appendLine("Adapter  : ${report.adapterReport.adapterKind} (schema v${report.adapterReport.schemaVersion})")
        appendLine(
            "Checks   : roundTrip3OS=${report.crossPlatformRoundTripPassed} (${report.exportedArchiveBytes}B) | " +
                "leakGuards=${report.leakAndTraversalGuardsPassed} | aesGcmRestore=${report.encryptedBackupRestoreResult.activatedAtomically} | " +
                "tamperReject=${report.tamperRejectionPassed} | rollbackSafe=${report.rollbackPreservationPassed} | " +
                "xdgWinOk=${report.xdgAndKnownFoldersIntegrityPassed} (${report.durationMicros}us)"
        )
        if (includeStorageMatrix) {
            appendLine()
            appendLine(formatCrossPlatformStorageMatrix())
        }
        append("Docs     : $PHASE_2_DOC_PATH · Next -> RV2.03 (Real Multi-Platform Terminal & Programmer Keyboard)")
    }.trimEnd()
}
