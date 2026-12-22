package com.example.qaz.platform.android

import android.content.Context
import com.example.BuildConfig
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
import java.io.File

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 2 (`RV2.02`):
 * Android Room/App-Private & SAF-Compatible Portable Workspace Persistence Adapter.
 *
 * Wraps Android app-private workspace storage (`filesDir/qaz_workspace/projects`) alongside
 * Android Room v2 (`qaz_gemstone_workspace.db`, forward-only `MIGRATION_1_2` — zero destructive
 * fallback) behind the shared `QazPortableWorkspaceStore` contract from `:shared-contracts`.
 */
class QazAndroidWorkspacePersistenceAdapter(
    private val context: Context? = null,
    private val overrideRootDir: File? = null,
) : QazPortableWorkspaceStore {

    private val hostBundle = QazAndroidHostPlatformBundle(context = context, isDesktopModeActive = false)
    private val directoryMap = hostBundle.directoryAdapter.resolveDirectoryMap()

    private val workspaceRootDir: File
        get() = overrideRootDir
            ?: context?.let { File(it.filesDir, "qaz_workspace") }
            ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp", "qaz_android_portable_workspace")

    private val projectsDir: File
        get() = File(workspaceRootDir, "projects")

    override fun hostOs(): QazHostOsFamily = QazHostOsFamily.ANDROID

    override fun describePersistenceAdapter(): QazPersistenceAdapterReport = QazPersistenceAdapterReport(
        hostOs = QazHostOsFamily.ANDROID,
        adapterKind = "Android Room v2 (MIGRATION_1_2) + App-Private/SAF .qazproj Store",
        schemaVersion = QazPortableProjectSchema.CURRENT_PERSISTENCE_SCHEMA_VERSION,
        forwardOnlyMigrations = QazPortableProjectSchema.FORWARD_ONLY_MIGRATIONS,
        workspaceRootPath = workspaceRootDir.absolutePath,
        l4PythonStoragePath = directoryMap.logicalTiers["L4_PYTHON_STORAGE"].orEmpty(),
        storageIntegrityPassed = directoryMap.satisfiesStorageIntegrity(QazHostOsFamily.ANDROID),
        storedProjectCount = listProjectIds().size,
    )

    override fun listProjectIds(): List<String> {
        val dir = projectsDir
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isDirectory && File(it, "qaz-project.json").isFile }
            ?.map { it.name.removeSuffix(".qazproj") }
            ?.sorted()
            ?: emptyList()
    }

    override fun saveProject(bundle: QazPortableProjectBundle): Result<QazPortableProjectManifest> = runCatching {
        val validation = QazPortableProjectSchema.validateBundle(bundle)
        require(validation.valid) { "Android .qazproj save rejected: ${validation.summary}" }
        val targetDir = File(projectsDir, "${bundle.manifest.projectId}.qazproj")
        QazPortableProjectArchiveCodec.exportToDirectory(bundle, targetDir).getOrThrow()
        loadProject(bundle.manifest.projectId).getOrThrow().manifest
    }

    override fun loadProject(projectId: String): Result<QazPortableProjectBundle> = runCatching {
        require(Regex("""^[a-z0-9][a-z0-9._-]{2,63}$""").matches(projectId)) {
            "Invalid projectId '$projectId'"
        }
        val targetDir = File(projectsDir, "$projectId.qazproj")
        QazPortableProjectArchiveCodec.importFromDirectory(targetDir).getOrThrow()
    }

    override fun deleteProject(projectId: String): Boolean {
        if (!Regex("""^[a-z0-9][a-z0-9._-]{2,63}$""").matches(projectId)) return false
        val targetDir = File(projectsDir, "$projectId.qazproj")
        return targetDir.exists() && targetDir.deleteRecursively()
    }

    fun exportProjectZip(projectId: String): Result<ByteArray> = runCatching {
        val bundle = loadProject(projectId).getOrThrow()
        QazPortableProjectArchiveCodec.exportToZipBytes(bundle).getOrThrow()
    }

    fun importProjectZip(zipBytes: ByteArray): Result<QazPortableProjectManifest> = runCatching {
        val bundle = QazPortableProjectArchiveCodec.importFromZipBytes(zipBytes).getOrThrow()
        saveProject(bundle).getOrThrow()
    }

    fun createEncryptedWorkspaceBackup(
        backupId: String,
        passphrase: CharArray,
    ): Result<QazEncryptedBackupArtifact> = runCatching {
        val payload = linkedMapOf<String, ByteArray>()
        listProjectIds().forEach { id ->
            payload["projects/$id.qazproj.zip"] = exportProjectZip(id).getOrThrow()
        }
        payload["metadata/room_schema.txt"] = buildString {
            appendLine("database=qaz_gemstone_workspace.db")
            appendLine("roomVersion=${QazPortableProjectSchema.CURRENT_PERSISTENCE_SCHEMA_VERSION}")
            appendLine("migrations=MIGRATION_1_2(forward_only_non_destructive)")
            appendLine("appVersionCode=${BuildConfig.VERSION_CODE}")
        }.toByteArray()

        QazEncryptedWorkspaceBackupCodec.createEncryptedBackup(
            backupId = backupId,
            passphrase = passphrase,
            appVersionName = BuildConfig.CANONICAL_VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            databaseVersion = QazPortableProjectSchema.CURRENT_PERSISTENCE_SCHEMA_VERSION,
            sourceHostOs = QazHostOsFamily.ANDROID,
            categories = listOf(
                QazBackupCategory.PROJECTS,
                QazBackupCategory.DATABASE_METADATA,
            ),
            files = payload,
        ).getOrThrow()
    }
}
