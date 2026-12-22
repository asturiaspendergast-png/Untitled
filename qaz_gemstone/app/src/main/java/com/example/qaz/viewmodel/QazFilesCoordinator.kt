package com.example.qaz.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.data.SafResult
import com.example.qaz.data.SafWorkspaceRepository
import com.example.qaz.data.VolumeMountDao
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.SafErrorKind
import com.example.qaz.model.SafErrorState
import java.util.UUID

/**
 * Stateless I/O helper for 4-tier container VFS browsing and persistent Android SAF volume operations
 * with explicit typed error propagation.
 */
object QazFilesCoordinator {

    fun listContainer(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
    ): Result<List<FileEntry>> = IsolationPolicyGuard.listDirectory(context, tier, relativePath)

    fun createContainerItem(
        context: Context,
        tier: IsolationTier,
        currentRelPath: String,
        name: String,
        isDirectory: Boolean,
    ): Result<Any> {
        val clean = name.trim().replace("/", "")
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        val rel = if (currentRelPath.isBlank()) clean else "$currentRelPath/$clean"
        return if (isDirectory) {
            IsolationPolicyGuard.createDirectory(context, tier, rel)
        } else {
            IsolationPolicyGuard.writeFileText(context, tier, rel, "")
        }
    }

    fun inspectContainerFile(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
    ): Pair<String, String>? {
        val file = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).getOrNull() ?: return null
        val hash = runCatching { IsolationPolicyGuard.sha256(file) }.getOrDefault("unavailable")
        if (file.name.endsWith(".zip", ignoreCase = true)) {
            val zipSummary = DualFilesExtras.formatZipSummary(file)
            return "${file.name} (${tier.shortTitle})" to "SHA-256: $hash\n\n$zipSummary"
        }
        val bytes = runCatching { file.readBytes().take(2048).toByteArray() }.getOrDefault(ByteArray(0))
        val preview = if (SafWorkspaceRepository.isLikelyBinary(bytes)) {
            "(binary file · ${file.length()} bytes · first 16 bytes: ${bytes.take(16).joinToString(" ") { "%02X".format(it) }})"
        } else {
            runCatching { file.readText().take(2000) }.getOrDefault("(unreadable)")
        }
        return "${file.name} (${tier.shortTitle})" to "SHA-256: $hash\n\n$preview"
    }

    suspend fun mountSafTree(
        context: Context,
        volumeDao: VolumeMountDao,
        uri: Uri,
        targetTier: IsolationTier,
    ): Pair<VolumeMountEntity, Boolean> {
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        var writeGranted = true
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, rwFlags)
        }.onFailure {
            writeGranted = false
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val label = SafWorkspaceRepository.describeTree(context, uri)
        val mount = VolumeMountEntity(
            mountId = "mnt_${UUID.randomUUID().toString().take(8)}",
            label = label,
            targetTier = targetTier.level,
            sourceType = "SAF_TREE",
            uriOrPath = uri.toString(),
            readOnly = !writeGranted,
            autoMount = true,
            createdAtMs = System.currentTimeMillis(),
        )
        volumeDao.upsert(mount)
        return mount to writeGranted
    }

    fun listSafDirectory(
        context: Context,
        mount: VolumeMountEntity?,
        currentDirUri: String? = null,
    ): Triple<Boolean, List<FileEntry>, SafErrorState?> {
        if (mount == null) return Triple(false, emptyList(), null)
        val treeUri = Uri.parse(mount.uriOrPath)
        val dirUri = currentDirUri?.let { Uri.parse(it) }
        return when (val res = SafWorkspaceRepository.listDirectory(context, treeUri, dirUri)) {
            is SafResult.Success -> Triple(true, res.data, null)
            is SafResult.Failure -> Triple(
                res.error.kind != SafErrorKind.PERMISSION_REVOKED,
                emptyList(),
                res.error,
            )
        }
    }

    fun createSafItem(
        context: Context,
        mount: VolumeMountEntity,
        currentDirUri: String?,
        name: String,
        isDirectory: Boolean,
    ): SafResult<Uri> {
        val targetUri = Uri.parse(currentDirUri ?: mount.uriOrPath)
        return SafWorkspaceRepository.createItemSafe(context, targetUri, name, isDirectory)
    }

    fun importSafFileToTier4(context: Context, entry: FileEntry): Result<Unit> = runCatching {
        val uri = Uri.parse(entry.pathOrUri)
        val tier4Target = IsolationPolicyGuard.resolveSafePath(
            context,
            IsolationTier.TIER_4_PYTHON_STORAGE,
            "volumes/${entry.name}",
        ).getOrThrow()
        tier4Target.parentFile?.mkdirs()
        val stream = context.contentResolver.openInputStream(uri)
            ?: error("Unable to read SAF file stream.")
        stream.use { inp ->
            tier4Target.outputStream().use { out -> inp.copyTo(out) }
        }
    }

    fun exportContainerFileToSaf(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        targetDirUri: Uri,
    ): SafResult<Uri> {
        val file = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).getOrElse {
            return SafResult.Failure(SafErrorState(SafErrorKind.NOT_FOUND, it.message ?: "File blocked or missing"))
        }
        val safeName = DualFilesExtras.sanitizeExportFilename(file.name)
        return SafWorkspaceRepository.exportFileToSafDir(context, file, targetDirUri, overrideFileName = safeName)
    }
}
