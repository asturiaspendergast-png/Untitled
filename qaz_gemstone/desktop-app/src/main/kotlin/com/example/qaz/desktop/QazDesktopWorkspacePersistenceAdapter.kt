package com.example.qaz.desktop

import com.example.qaz.contracts.QazBackupCategory
import com.example.qaz.contracts.QazEncryptedBackupArtifact
import com.example.qaz.contracts.QazEncryptedWorkspaceBackupCodec
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazPersistenceAdapterReport
import com.example.qaz.contracts.QazPortableProjectArchiveCodec
import com.example.qaz.contracts.QazPortableProjectBundle
import com.example.qaz.contracts.QazPortableProjectManifest
import com.example.qaz.contracts.QazPortableProjectSchema
import com.example.qaz.contracts.QazPortableWorkspaceStore
import com.example.qaz.contracts.QazRestoreVerificationResult
import java.io.File
import java.nio.file.Files

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 2 (`RV2.02`):
 * Desktop Portable Workspace & Encrypted Backup Persistence Adapter (`:desktop-app`).
 *
 * Persists `.qazproj` workspaces beneath Windows 11 Known Folders (`%USERPROFILE%\QazGemstone`)
 * or Linux XDG persistent data (`$XDG_DATA_HOME/qaz-gemstone`) — never under `XDG_CACHE_HOME`
 * or Android `/data/user/0/...` paths.
 */
class QazDesktopWorkspacePersistenceAdapter(
    private val envSnapshot: DesktopHostEnvironmentSnapshot = DesktopHostEnvironmentSnapshot(),
    private val overrideRootDir: File? = null,
) : QazPortableWorkspaceStore {

    private val directoryAdapter = DesktopWorkspaceDirectoryAdapter(envSnapshot)
    private val resolvedDirMap = directoryAdapter.resolveDirectoryMap()
    private val osFamily: QazHostOsFamily = DesktopOsDetector.detectFamily(envSnapshot.osName)

    private val projectsRootDir: File
        get() = File(overrideRootDir ?: File(resolvedDirMap.persistentProjectsDir), "projects")

    private val backupsRootDir: File
        get() = File(overrideRootDir ?: File(resolvedDirMap.persistentProjectsDir), "backups")

    override fun hostOs(): QazHostOsFamily = osFamily

    override fun describePersistenceAdapter(): QazPersistenceAdapterReport = QazPersistenceAdapterReport(
        hostOs = osFamily,
        adapterKind = when (osFamily) {
            QazHostOsFamily.WINDOWS_11 -> "Desktop KnownFolders + Portable .qazproj Index (Windows 11)"
            QazHostOsFamily.LINUX -> "Desktop XDG_DATA_HOME + Portable .qazproj Index (Linux)"
            else -> "Desktop JVM Portable .qazproj Store"
        },
        schemaVersion = QazPortableProjectSchema.CURRENT_PERSISTENCE_SCHEMA_VERSION,
        forwardOnlyMigrations = QazPortableProjectSchema.FORWARD_ONLY_MIGRATIONS,
        workspaceRootPath = (overrideRootDir?.absolutePath ?: resolvedDirMap.persistentProjectsDir),
        l4PythonStoragePath = resolvedDirMap.logicalTiers["L4_PYTHON_STORAGE"].orEmpty(),
        storageIntegrityPassed = resolvedDirMap.satisfiesStorageIntegrity(osFamily),
        storedProjectCount = listProjectIds().size,
    )

    override fun listProjectIds(): List<String> {
        val dir = projectsRootDir
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isDirectory && File(it, "qaz-project.json").isFile }
            ?.map { it.name.removeSuffix(".qazproj") }
            ?.sorted()
            ?: emptyList()
    }

    override fun saveProject(bundle: QazPortableProjectBundle): Result<QazPortableProjectManifest> = runCatching {
        val validation = QazPortableProjectSchema.validateBundle(bundle)
        require(validation.valid) { "Desktop save rejected: ${validation.summary}" }
        val targetDir = File(projectsRootDir, "${bundle.manifest.projectId}.qazproj")
        QazPortableProjectArchiveCodec.exportToDirectory(bundle, targetDir).getOrThrow()
        loadProject(bundle.manifest.projectId).getOrThrow().manifest
    }

    override fun loadProject(projectId: String): Result<QazPortableProjectBundle> = runCatching {
        require(Regex("""^[a-z0-9][a-z0-9._-]{2,63}$""").matches(projectId)) {
            "Invalid projectId '$projectId'"
        }
        val targetDir = File(projectsRootDir, "$projectId.qazproj")
        QazPortableProjectArchiveCodec.importFromDirectory(targetDir).getOrThrow()
    }

    override fun deleteProject(projectId: String): Boolean {
        if (!Regex("""^[a-z0-9][a-z0-9._-]{2,63}$""").matches(projectId)) return false
        val targetDir = File(projectsRootDir, "$projectId.qazproj")
        return targetDir.exists() && targetDir.deleteRecursively()
    }

    fun exportProjectArchiveBytes(projectId: String): Result<ByteArray> = runCatching {
        val bundle = loadProject(projectId).getOrThrow()
        QazPortableProjectArchiveCodec.exportToZipBytes(bundle).getOrThrow()
    }

    fun importProjectArchiveBytes(zipBytes: ByteArray): Result<QazPortableProjectManifest> = runCatching {
        val bundle = QazPortableProjectArchiveCodec.importFromZipBytes(zipBytes).getOrThrow()
        saveProject(bundle).getOrThrow()
    }

    fun createWorkspaceBackup(
        backupId: String,
        passphrase: CharArray,
        appVersionName: String = "Beta_Version 1.0",
        appVersionCode: Int = 31,
    ): Result<QazEncryptedBackupArtifact> = runCatching {
        val files = linkedMapOf<String, ByteArray>()
        listProjectIds().forEach { id ->
            val zipBytes = exportProjectArchiveBytes(id).getOrThrow()
            files["projects/$id.qazproj.zip"] = zipBytes
        }
        files["metadata/schema_version.txt"] =
            "schema=${QazPortableProjectSchema.CURRENT_PERSISTENCE_SCHEMA_VERSION}\nhost=${osFamily.id}\n".toByteArray()

        QazEncryptedWorkspaceBackupCodec.createEncryptedBackup(
            backupId = backupId,
            passphrase = passphrase,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            databaseVersion = QazPortableProjectSchema.CURRENT_PERSISTENCE_SCHEMA_VERSION,
            sourceHostOs = osFamily,
            categories = listOf(QazBackupCategory.PROJECTS, QazBackupCategory.DATABASE_METADATA),
            files = files,
        ).getOrThrow()
    }

    /**
     * Executes a hermetic Phase 2 desktop self-test in a disposable temporary directory:
     * creates a starter `.qazproj`, exports/imports ZIP bytes, encrypts an AES-256-GCM backup,
     * verifies staging restore + rollback safety, and cleans up all temp files.
     */
    fun runHermeticPhase2SelfTest(): DesktopPhase2SelfTestResult {
        val tempRoot = Files.createTempDirectory("qaz_rv2_phase2_desktop_").toFile()
        return try {
            val tempAdapter = QazDesktopWorkspacePersistenceAdapter(
                envSnapshot = envSnapshot,
                overrideRootDir = tempRoot,
            )
            val starter = QazPortableProjectSchema.createStarterProject(
                projectId = "desktop-portable-check",
                name = "Desktop Portable Check",
                sourceHostOs = osFamily,
            )
            tempAdapter.saveProject(starter).getOrThrow()
            val zipBytes = tempAdapter.exportProjectArchiveBytes(starter.manifest.projectId).getOrThrow()
            val reimported = QazPortableProjectArchiveCodec.importFromZipBytes(zipBytes).getOrThrow()
            val roundTripOk = reimported.manifest.projectId == starter.manifest.projectId &&
                reimported.files == starter.files

            val pass = "qaz-desktop-rv2-pass".toCharArray()
            val backup = tempAdapter.createWorkspaceBackup("desktop-bak-01", pass).getOrThrow()
            val stageDir = File(tempRoot, "staging")
            val restoreTarget = File(tempRoot, "restored")
            val rollbackDir = File(tempRoot, "rollback")
            val restoreRes = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = backup,
                passphrase = pass,
                stagingDir = stageDir,
                targetWorkspaceDir = restoreTarget,
                rollbackDir = rollbackDir,
            )
            val rollbackRes = QazEncryptedWorkspaceBackupCodec.verifyAndRestoreWithStaging(
                artifact = backup,
                passphrase = pass,
                stagingDir = stageDir,
                targetWorkspaceDir = restoreTarget,
                rollbackDir = rollbackDir,
                simulatePostStageFailure = true,
            )
            DesktopPhase2SelfTestResult(
                passed = roundTripOk && restoreRes.verified && restoreRes.activatedAtomically && rollbackRes.rolledBack,
                roundTripOk = roundTripOk,
                archiveSizeBytes = zipBytes.size,
                restoreResult = restoreRes,
                rollbackPreserved = rollbackRes.rolledBack && File(restoreTarget, "metadata/schema_version.txt").isFile,
            )
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}

data class DesktopPhase2SelfTestResult(
    val passed: Boolean,
    val roundTripOk: Boolean,
    val archiveSizeBytes: Int,
    val restoreResult: QazRestoreVerificationResult,
    val rollbackPreserved: Boolean,
)
