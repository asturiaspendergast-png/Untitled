package com.example.qaz.core

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.qaz.data.SafWorkspaceRepository
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class FileConflictPolicy(val label: String) {
    OVERWRITE("Overwrite"),
    KEEP_BOTH("Keep Both"),
    SKIP("Skip"),
}

enum class FileTypeFilter(val label: String) {
    ALL("All"),
    CODE("Code"),
    MEDIA("Media"),
    DOCS("Docs"),
    ARCHIVES("Archives"),
}

enum class TransferStatus(val label: String) {
    QUEUED("Queued"),
    RUNNING("Running"),
    DONE("Done"),
    CANCELLED("Cancelled"),
    FAILED("Failed"),
}

enum class SafMountHealthStatus(val label: String, val healthy: Boolean) {
    NO_MOUNT("No SAF Mount Selected", false),
    HEALTHY_RW("SAF Read/Write Active", true),
    HEALTHY_RO("SAF Read-Only Active", true),
    PERMISSION_REVOKED("Permission Revoked — Reselect Folder", false),
    MISSING_ROOT("Folder Missing or Unmounted", false),
}

enum class FilePreviewKind(val label: String) {
    TEXT("Text"),
    STRUCTURED_CODE("Structured Preview"),
    LOG_TAIL("Log Tail"),
    HEX_BINARY("Hex / Binary"),
    MEDIA_METADATA("Media Metadata"),
    ARCHIVE_SUMMARY("Archive Inspector"),
    OVERSIZED_GUARD("Size Guard"),
}

data class StorageBoundaryDescriptor(
    val title: String,
    val scopeBadge: String,
    val policyNote: String,
    val isWritable: Boolean,
    val isSafShared: Boolean,
)

data class SafMountHealthReport(
    val status: SafMountHealthStatus,
    val mountLabel: String,
    val uriSummary: String,
    val recoveryHint: String,
)

data class QazTransferTask(
    val id: String = "tx_${UUID.randomUUID().toString().take(8)}",
    val label: String,
    val sourceBoundary: String,
    val destBoundary: String,
    val bytesTotal: Long = 0L,
    val bytesDone: Long = 0L,
    val status: TransferStatus = TransferStatus.QUEUED,
    val conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
    val error: String? = null,
    val sourceTierLevel: Int? = null,
    val sourceRelPath: String? = null,
    val destTierLevel: Int? = null,
    val destRelPath: String? = null,
)

data class FileOperationHistoryEntry(
    val id: String = "op_${UUID.randomUUID().toString().take(8)}",
    val operation: String,
    val summary: String,
    val sourceBoundary: String,
    val destBoundary: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class QazTrashItem(
    val id: String,
    val originalTierLevel: Int,
    val originalRelPath: String,
    val displayName: String,
    val trashedAtMs: Long,
    val retentionDays: Int = 14,
    val sizeBytes: Long,
    val isDirectory: Boolean,
)

data class BatchUndoRecord(
    val operation: String,
    val description: String,
    val trashIds: List<String> = emptyList(),
    val movedPairs: List<Pair<Pair<Int, String>, Pair<Int, String>>> = emptyList(),
    val createdTargets: List<Pair<Int, String>> = emptyList(),
)

data class ArchivePreflightReport(
    val valid: Boolean,
    val entryCount: Int,
    val totalUncompressedBytes: Long,
    val duplicatePaths: List<String>,
    val unsafePaths: List<String>,
    val manifestChecked: Boolean,
    val manifestExpectedCount: Int?,
    val errors: List<String>,
    val entries: List<Pair<String, Long>>,
)

data class SafeFilePreviewResult(
    val title: String,
    val body: String,
    val kind: FilePreviewKind,
    val byteSize: Long,
    val truncated: Boolean,
)

data class QazFileBookmark(
    val id: String = "bm_${UUID.randomUUID().toString().take(8)}",
    val label: String,
    val isSaf: Boolean,
    val tierLevel: Int,
    val pathOrUri: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class TierQuotaInfo(
    val tier: IsolationTier,
    val usedBytes: Long,
    val budgetBytes: Long,
    val fileCount: Int,
) {
    val usageFraction: Float
        get() = if (budgetBytes <= 0L) 0f else (usedBytes.toFloat() / budgetBytes.toFloat()).coerceIn(0f, 1f)
}

/**
 * Phase 8 Files, SAF, Transfer, Archive, Trash, Preview & Quota Engine.
 * Enforces strict isolation boundaries, streaming checksums, zip-bomb/traversal guards,
 * soft-delete retention, and honest Android SAF storage reporting.
 */
object QazFileOperationsEngine {

    const val MAX_PREVIEW_BYTES: Long = 512L * 1024L
    const val MAX_ARCHIVE_ENTRIES: Int = 500
    const val MAX_ARCHIVE_UNCOMPRESSED_BYTES: Long = 50L * 1024L * 1024L
    const val MAX_ARCHIVE_EXPANSION_RATIO: Double = 100.0
    const val DEFAULT_TRASH_RETENTION_DAYS: Int = 14
    private const val STREAM_BUFFER_BYTES = 32 * 1024

    private val TIER_SOFT_BUDGETS_BYTES = mapOf(
        IsolationTier.TIER_1_SANDBOX_ROOT to 32L * 1024L * 1024L,
        IsolationTier.TIER_2_TERMINAL_SHELL to 64L * 1024L * 1024L,
        IsolationTier.TIER_3_DEV_WORKFLOW to 128L * 1024L * 1024L,
        IsolationTier.TIER_4_PYTHON_STORAGE to 512L * 1024L * 1024L,
    )

    private val CODE_EXTENSIONS = setOf(
        "kt", "kts", "java", "py", "sh", "c", "cpp", "h", "hpp", "js", "ts",
        "json", "xml", "yaml", "yml", "toml", "gradle", "css", "html", "sql",
    )
    private val MEDIA_EXTENSIONS = setOf(
        "png", "jpg", "jpeg", "webp", "gif", "bmp", "mp3", "wav", "ogg", "flac", "mp4", "mkv", "webm",
    )
    private val DOC_EXTENSIONS = setOf("md", "txt", "log", "csv", "ini", "cfg", "conf", "pdf", "rst")
    private val ARCHIVE_EXTENSIONS = setOf("zip", "gz", "tar", "tgz", "qazpatch", "gguf")

    fun describeContainerBoundary(tier: IsolationTier, relativePath: String): StorageBoundaryDescriptor {
        val loc = if (relativePath.isBlank()) "/" else "/$relativePath"
        return StorageBoundaryDescriptor(
            title = "App-Private ${tier.shortTitle} · $loc",
            scopeBadge = if (tier.isReadMostly) "PRIVATE · READ-MOSTLY" else "PRIVATE · SANDBOX R/W",
            policyNote = if (tier.isReadMostly) {
                "Protected app-private tier (${tier.dirName}); direct writes blocked by QAZ guard."
            } else {
                "App-private sandbox (${tier.dirName}); isolated from Android shared storage."
            },
            isWritable = !tier.isReadMostly,
            isSafShared = false,
        )
    }

    fun describeSafBoundary(mount: VolumeMountEntity?, hasValidGrant: Boolean, subPath: String): StorageBoundaryDescriptor {
        if (mount == null) {
            return StorageBoundaryDescriptor(
                title = "Android SAF Shared Storage · Unmounted",
                scopeBadge = "SAF · NO GRANT",
                policyNote = "Zero broad storage permissions. Mount a folder via Android Document Tree picker.",
                isWritable = false,
                isSafShared = true,
            )
        }
        val pathNote = if (subPath.isBlank()) mount.label else "${mount.label}/$subPath"
        val badge = when {
            !hasValidGrant -> "SAF · PERMISSION REVOKED"
            mount.readOnly -> "SAF · READ-ONLY"
            else -> "SAF · USER-GRANTED R/W"
        }
        return StorageBoundaryDescriptor(
            title = "Android SAF · $pathNote",
            scopeBadge = badge,
            policyNote = "User-granted Document Tree URI (managed by Android SAF, never MANAGE_EXTERNAL_STORAGE).",
            isWritable = hasValidGrant && !mount.readOnly,
            isSafShared = true,
        )
    }

    fun inspectSafMountHealth(context: Context, mount: VolumeMountEntity?): SafMountHealthReport {
        if (mount == null) {
            return SafMountHealthReport(
                status = SafMountHealthStatus.NO_MOUNT,
                mountLabel = "None",
                uriSummary = "No SAF folder mounted",
                recoveryHint = "Tap Mount SAF to grant access to an Android folder via system picker.",
            )
        }
        val uri = runCatching { Uri.parse(mount.uriOrPath) }.getOrNull()
            ?: return SafMountHealthReport(
                status = SafMountHealthStatus.MISSING_ROOT,
                mountLabel = mount.label,
                uriSummary = mount.uriOrPath.take(48),
                recoveryHint = "Stored mount URI is malformed. Unmount and pick the folder again.",
            )
        val granted = SafWorkspaceRepository.hasValidGrant(context, uri)
        if (!granted) {
            return SafMountHealthReport(
                status = SafMountHealthStatus.PERMISSION_REVOKED,
                mountLabel = mount.label,
                uriSummary = mount.uriOrPath.take(48),
                recoveryHint = "Android revoked the persisted URI permission. Tap Re-Grant SAF or Unmount.",
            )
        }
        val rootDoc = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull()
        if (rootDoc == null || !rootDoc.exists() || !rootDoc.canRead()) {
            return SafMountHealthReport(
                status = SafMountHealthStatus.MISSING_ROOT,
                mountLabel = mount.label,
                uriSummary = mount.uriOrPath.take(48),
                recoveryHint = "Mounted folder is unavailable or removed on device. Re-Grant SAF or Unmount.",
            )
        }
        val canWrite = rootDoc.canWrite() && !mount.readOnly
        return SafMountHealthReport(
            status = if (canWrite) SafMountHealthStatus.HEALTHY_RW else SafMountHealthStatus.HEALTHY_RO,
            mountLabel = mount.label,
            uriSummary = mount.uriOrPath.take(48),
            recoveryHint = if (canWrite) {
                "Persisted SAF read/write grant is healthy."
            } else {
                "Persisted SAF grant is read-only. Re-pick with write permission to export/edit."
            },
        )
    }

    fun resolveDestinationFile(
        targetDir: File,
        fileName: String,
        policy: FileConflictPolicy,
    ): File? {
        val cleanName = fileName.trim().ifEmpty { "untitled" }
        val direct = File(targetDir, cleanName)
        if (!direct.exists()) return direct
        return when (policy) {
            FileConflictPolicy.OVERWRITE -> direct
            FileConflictPolicy.SKIP -> null
            FileConflictPolicy.KEEP_BOTH -> {
                val dotIdx = cleanName.lastIndexOf('.')
                val stem = if (dotIdx > 0) cleanName.substring(0, dotIdx) else cleanName
                val ext = if (dotIdx > 0) cleanName.substring(dotIdx) else ""
                var idx = 1
                var candidate = File(targetDir, "$stem ($idx)$ext")
                while (candidate.exists() && idx < 500) {
                    idx++
                    candidate = File(targetDir, "$stem ($idx)$ext")
                }
                candidate
            }
        }
    }

    fun computeStreamingSha256(
        input: InputStream,
        cancelFlag: AtomicBoolean? = null,
        onProgress: ((Long) -> Unit)? = null,
    ): Result<String> = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        var total = 0L
        BufferedInputStream(input, STREAM_BUFFER_BYTES).use { bis ->
            while (true) {
                if (cancelFlag?.get() == true) error("Checksum cancelled")
                val read = bis.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
                total += read
                onProgress?.invoke(total)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun copyFileStreaming(
        source: File,
        dest: File,
        cancelFlag: AtomicBoolean? = null,
        onProgress: ((Long) -> Unit)? = null,
    ): Result<Long> = runCatching {
        require(source.exists() && source.isFile) { "Source file missing: ${source.name}" }
        dest.parentFile?.mkdirs()
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        var copied = 0L
        val temp = File(dest.parentFile, ".${dest.name}.tmp_${System.nanoTime()}")
        try {
            FileInputStream(source).use { fis ->
                FileOutputStream(temp).use { fos ->
                    while (true) {
                        if (cancelFlag?.get() == true) error("Transfer cancelled")
                        val read = fis.read(buffer)
                        if (read < 0) break
                        fos.write(buffer, 0, read)
                        copied += read
                        onProgress?.invoke(copied)
                    }
                    fos.fd.sync()
                }
            }
            if (dest.exists()) dest.delete()
            if (!temp.renameTo(dest)) {
                temp.copyTo(dest, overwrite = true)
                temp.delete()
            }
            copied
        } catch (t: Throwable) {
            temp.delete()
            throw t
        }
    }

    // --- History ---

    private fun historyFile(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "files/history.json").apply {
            parentFile?.mkdirs()
        }

    fun recordOperationHistory(context: Context, entry: FileOperationHistoryEntry) {
        runCatching {
            val current = loadOperationHistory(context).toMutableList()
            current.add(0, entry)
            val trimmed = current.take(100)
            val arr = JSONArray()
            trimmed.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("operation", item.operation)
                        put("summary", item.summary)
                        put("sourceBoundary", item.sourceBoundary)
                        put("destBoundary", item.destBoundary)
                        put("timestampMs", item.timestampMs)
                    }
                )
            }
            historyFile(context).writeText(arr.toString(2))
        }
    }

    fun loadOperationHistory(context: Context): List<FileOperationHistoryEntry> {
        val f = historyFile(context)
        if (!f.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        FileOperationHistoryEntry(
                            id = obj.optString("id", "op_$i"),
                            operation = obj.optString("operation", "OP"),
                            summary = obj.optString("summary", ""),
                            sourceBoundary = obj.optString("sourceBoundary", ""),
                            destBoundary = obj.optString("destBoundary", ""),
                            timestampMs = obj.optLong("timestampMs", 0L),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun clearOperationHistory(context: Context) {
        runCatching { historyFile(context).writeText("[]") }
    }

    // --- Soft-delete Trash with Retention Rules ---

    private fun trashRoot(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), ".qaz_trash").apply {
            mkdirs()
        }

    private fun trashManifestFile(context: Context): File = File(trashRoot(context), "trash_manifest.json")

    fun listTrash(context: Context): List<QazTrashItem> {
        val mf = trashManifestFile(context)
        if (!mf.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(mf.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        QazTrashItem(
                            id = o.optString("id"),
                            originalTierLevel = o.optInt("originalTierLevel", 3),
                            originalRelPath = o.optString("originalRelPath"),
                            displayName = o.optString("displayName"),
                            trashedAtMs = o.optLong("trashedAtMs", 0L),
                            retentionDays = o.optInt("retentionDays", DEFAULT_TRASH_RETENTION_DAYS),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            isDirectory = o.optBoolean("isDirectory", false),
                        )
                    )
                }
            }.sortedByDescending { it.trashedAtMs }
        }.getOrDefault(emptyList())
    }

    private fun saveTrashManifest(context: Context, items: List<QazTrashItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("originalTierLevel", item.originalTierLevel)
                    put("originalRelPath", item.originalRelPath)
                    put("displayName", item.displayName)
                    put("trashedAtMs", item.trashedAtMs)
                    put("retentionDays", item.retentionDays)
                    put("sizeBytes", item.sizeBytes)
                    put("isDirectory", item.isDirectory)
                }
            )
        }
        trashManifestFile(context).writeText(arr.toString(2))
    }

    fun moveToTrash(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        retentionDays: Int = DEFAULT_TRASH_RETENTION_DAYS,
    ): Result<QazTrashItem> = runCatching {
        require(!tier.isReadMostly) { "Read-mostly ${tier.shortTitle} blocks trashing files." }
        val src = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).getOrThrow()
        require(src.exists()) { "Item not found: $relativePath" }
        val id = "trash_${UUID.randomUUID().toString().take(10)}"
        val payloadDir = File(trashRoot(context), "items").apply { mkdirs() }
        val payloadTarget = File(payloadDir, id)
        val sizeBytes = if (src.isDirectory) {
            calculateDirectorySizeCancellable(src).getOrDefault(0L to 0).first
        } else {
            src.length()
        }
        val moved = src.renameTo(payloadTarget)
        if (!moved) {
            src.copyRecursively(payloadTarget, overwrite = true)
            src.deleteRecursively()
        }
        val item = QazTrashItem(
            id = id,
            originalTierLevel = tier.level,
            originalRelPath = relativePath,
            displayName = src.name,
            trashedAtMs = System.currentTimeMillis(),
            retentionDays = retentionDays.coerceIn(1, 90),
            sizeBytes = sizeBytes,
            isDirectory = payloadTarget.isDirectory,
        )
        val updated = listTrash(context) + item
        saveTrashManifest(context, updated)
        recordOperationHistory(
            context,
            FileOperationHistoryEntry(
                operation = "TRASH",
                summary = "Trashed ${item.displayName} (retains ${item.retentionDays}d)",
                sourceBoundary = "${tier.shortTitle}/$relativePath",
                destBoundary = "L4/.qaz_trash/${item.id}",
            ),
        )
        item
    }

    fun restoreFromTrash(
        context: Context,
        trashId: String,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
    ): Result<String> = runCatching {
        val all = listTrash(context)
        val item = all.firstOrNull { it.id == trashId } ?: error("Trash item not found: $trashId")
        val tier = IsolationTier.fromLevel(item.originalTierLevel)
        require(!tier.isReadMostly) { "Target tier ${tier.shortTitle} is read-mostly." }
        val payload = File(File(trashRoot(context), "items"), item.id)
        require(payload.exists()) { "Trash payload missing for ${item.displayName}" }
        val requestedDest = IsolationPolicyGuard.resolveSafePath(context, tier, item.originalRelPath).getOrThrow()
        val parent = requestedDest.parentFile ?: error("Missing parent directory")
        parent.mkdirs()
        val dest = resolveDestinationFile(parent, requestedDest.name, conflictPolicy)
            ?: error("Skipped restore: ${requestedDest.name} already exists")
        if (dest.exists() && conflictPolicy == FileConflictPolicy.OVERWRITE) {
            dest.deleteRecursively()
        }
        val moved = payload.renameTo(dest)
        if (!moved) {
            payload.copyRecursively(dest, overwrite = true)
            payload.deleteRecursively()
        }
        saveTrashManifest(context, all.filterNot { it.id == trashId })
        recordOperationHistory(
            context,
            FileOperationHistoryEntry(
                operation = "RESTORE",
                summary = "Restored ${dest.name} to ${tier.shortTitle}",
                sourceBoundary = "L4/.qaz_trash/${item.id}",
                destBoundary = "${tier.shortTitle}/${item.originalRelPath}",
            ),
        )
        dest.name
    }

    fun purgeExpiredTrash(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val all = listTrash(context)
        val retained = mutableListOf<QazTrashItem>()
        var purged = 0
        all.forEach { item ->
            val expiryMs = item.trashedAtMs + item.retentionDays * 86_400_000L
            if (nowMs >= expiryMs) {
                File(File(trashRoot(context), "items"), item.id).deleteRecursively()
                purged++
            } else {
                retained += item
            }
        }
        if (purged > 0) saveTrashManifest(context, retained)
        return purged
    }

    fun emptyTrash(context: Context): Int {
        val all = listTrash(context)
        File(trashRoot(context), "items").deleteRecursively()
        saveTrashManifest(context, emptyList())
        return all.size
    }

    // --- Batch Operations + Undo ---

    fun batchCopyOrMove(
        context: Context,
        sourceTier: IsolationTier,
        sourceRelPaths: List<String>,
        destTier: IsolationTier,
        destRelDir: String,
        move: Boolean,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
    ): Result<BatchUndoRecord> = runCatching {
        require(!destTier.isReadMostly) { "Destination ${destTier.shortTitle} is read-mostly." }
        if (move) require(!sourceTier.isReadMostly) { "Source ${sourceTier.shortTitle} is read-mostly." }
        val destDir = IsolationPolicyGuard.resolveSafePath(context, destTier, destRelDir).getOrThrow()
        destDir.mkdirs()
        val movedPairs = mutableListOf<Pair<Pair<Int, String>, Pair<Int, String>>>()
        val createdTargets = mutableListOf<Pair<Int, String>>()
        val tierRoot = QazTerminalHome.tierDir(context, destTier).canonicalFile

        sourceRelPaths.forEach { rel ->
            val src = IsolationPolicyGuard.resolveSafePath(context, sourceTier, rel).getOrThrow()
            if (!src.exists()) return@forEach
            val resolved = resolveDestinationFile(destDir, src.name, conflictPolicy) ?: return@forEach
            if (resolved.canonicalPath == src.canonicalPath) return@forEach
            if (resolved.exists() && conflictPolicy == FileConflictPolicy.OVERWRITE) {
                resolved.deleteRecursively()
            }
            if (move) {
                if (!src.renameTo(resolved)) {
                    src.copyRecursively(resolved, overwrite = true)
                    src.deleteRecursively()
                }
                val newRel = resolved.canonicalFile.relativeTo(tierRoot).path.replace('\\', '/')
                movedPairs += (sourceTier.level to rel) to (destTier.level to newRel)
            } else {
                if (src.isDirectory) {
                    src.copyRecursively(resolved, overwrite = true)
                } else {
                    copyFileStreaming(src, resolved).getOrThrow()
                }
                val newRel = resolved.canonicalFile.relativeTo(tierRoot).path.replace('\\', '/')
                createdTargets += destTier.level to newRel
            }
        }
        val op = if (move) "BATCH_MOVE" else "BATCH_COPY"
        val count = if (move) movedPairs.size else createdTargets.size
        recordOperationHistory(
            context,
            FileOperationHistoryEntry(
                operation = op,
                summary = "${if (move) "Moved" else "Copied"} $count item(s) (${conflictPolicy.label})",
                sourceBoundary = sourceTier.shortTitle,
                destBoundary = "${destTier.shortTitle}/${destRelDir.ifBlank { "" }}",
            ),
        )
        BatchUndoRecord(
            operation = op,
            description = "${if (move) "Move" else "Copy"} $count item(s)",
            movedPairs = movedPairs,
            createdTargets = createdTargets,
        )
    }

    fun batchTrash(
        context: Context,
        tier: IsolationTier,
        relPaths: List<String>,
    ): Result<BatchUndoRecord> = runCatching {
        val ids = mutableListOf<String>()
        relPaths.forEach { rel ->
            moveToTrash(context, tier, rel).onSuccess { ids += it.id }
        }
        BatchUndoRecord(
            operation = "BATCH_TRASH",
            description = "Trash ${ids.size} item(s)",
            trashIds = ids,
        )
    }

    fun batchRenameWithPrefix(
        context: Context,
        tier: IsolationTier,
        relPaths: List<String>,
        prefix: String,
    ): Result<BatchUndoRecord> = runCatching {
        require(!tier.isReadMostly) { "${tier.shortTitle} is read-mostly." }
        val cleanPrefix = prefix.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        require(cleanPrefix.isNotEmpty()) { "Prefix cannot be empty" }
        val movedPairs = mutableListOf<Pair<Pair<Int, String>, Pair<Int, String>>>()
        val root = QazTerminalHome.tierDir(context, tier).canonicalFile
        relPaths.forEach { rel ->
            val src = IsolationPolicyGuard.resolveSafePath(context, tier, rel).getOrThrow()
            if (!src.exists()) return@forEach
            val parent = src.parentFile ?: return@forEach
            val target = resolveDestinationFile(parent, "${cleanPrefix}${src.name}", FileConflictPolicy.KEEP_BOTH)
                ?: return@forEach
            if (src.renameTo(target)) {
                val newRel = target.canonicalFile.relativeTo(root).path.replace('\\', '/')
                movedPairs += (tier.level to rel) to (tier.level to newRel)
            }
        }
        recordOperationHistory(
            context,
            FileOperationHistoryEntry(
                operation = "BATCH_RENAME",
                summary = "Renamed ${movedPairs.size} item(s) with prefix '$cleanPrefix'",
                sourceBoundary = tier.shortTitle,
                destBoundary = tier.shortTitle,
            ),
        )
        BatchUndoRecord(
            operation = "BATCH_RENAME",
            description = "Rename ${movedPairs.size} item(s)",
            movedPairs = movedPairs,
        )
    }

    fun undoBatchOperation(context: Context, undo: BatchUndoRecord): Result<Int> = runCatching {
        var reversed = 0
        undo.trashIds.forEach { id ->
            if (restoreFromTrash(context, id, FileConflictPolicy.KEEP_BOTH).isSuccess) reversed++
        }
        undo.movedPairs.reversed().forEach { (orig, current) ->
            val origTier = IsolationTier.fromLevel(orig.first)
            val curTier = IsolationTier.fromLevel(current.first)
            val curFile = IsolationPolicyGuard.resolveSafePath(context, curTier, current.second).getOrNull()
            val origFile = IsolationPolicyGuard.resolveSafePath(context, origTier, orig.second).getOrNull()
            if (curFile != null && origFile != null && curFile.exists()) {
                origFile.parentFile?.mkdirs()
                if (curFile.renameTo(origFile)) {
                    reversed++
                } else if (runCatching { curFile.copyRecursively(origFile, overwrite = true); curFile.deleteRecursively() }.isSuccess) {
                    reversed++
                }
            }
        }
        undo.createdTargets.forEach { (tierLevel, rel) ->
            val target = IsolationPolicyGuard.resolveSafePath(context, IsolationTier.fromLevel(tierLevel), rel).getOrNull()
            if (target != null && target.exists() && target.deleteRecursively()) reversed++
        }
        reversed
    }

    // --- Hardened Archive Create, Preflight & Safe Extract ---

    fun isSafeArchiveEntryPath(entryName: String): Boolean {
        if (entryName.isBlank()) return false
        if (entryName.contains('\u0000') || entryName.contains('\\')) return false
        if (entryName.startsWith("/") || entryName.startsWith("~")) return false
        val segments = entryName.split('/')
        if (segments.any { it == ".." }) return false
        if (entryName.contains(':')) return false
        return true
    }

    fun createZipArchive(
        sources: List<Pair<File, String>>,
        destZip: File,
        cancelFlag: AtomicBoolean? = null,
    ): Result<File> = runCatching {
        destZip.parentFile?.mkdirs()
        val temp = File(destZip.parentFile, ".${destZip.name}.tmp_${System.nanoTime()}")
        try {
            val buffer = ByteArray(STREAM_BUFFER_BYTES)
            ZipOutputStream(BufferedOutputStream(FileOutputStream(temp))).use { zos ->
                fun writeEntry(file: File, entryPath: String) {
                    if (cancelFlag?.get() == true) error("Archive creation cancelled")
                    val normalized = entryPath.trimStart('/').replace('\\', '/')
                    if (!isSafeArchiveEntryPath(normalized)) error("Unsafe archive path: $normalized")
                    if (file.isDirectory) {
                        val dirPath = if (normalized.endsWith("/")) normalized else "$normalized/"
                        zos.putNextEntry(ZipEntry(dirPath))
                        zos.closeEntry()
                        file.listFiles()?.sortedBy { it.name }?.forEach { child ->
                            writeEntry(child, "$dirPath${child.name}")
                        }
                    } else if (file.isFile) {
                        zos.putNextEntry(ZipEntry(normalized))
                        FileInputStream(file).use { fis ->
                            while (true) {
                                if (cancelFlag?.get() == true) error("Archive creation cancelled")
                                val r = fis.read(buffer)
                                if (r < 0) break
                                zos.write(buffer, 0, r)
                            }
                        }
                        zos.closeEntry()
                    }
                }
                sources.forEach { (file, relName) -> writeEntry(file, relName) }
            }
            if (destZip.exists()) destZip.delete()
            if (!temp.renameTo(destZip)) {
                temp.copyTo(destZip, overwrite = true)
                temp.delete()
            }
            destZip
        } catch (t: Throwable) {
            temp.delete()
            throw t
        }
    }

    fun preflightZipArchive(
        zipFile: File,
        maxEntries: Int = MAX_ARCHIVE_ENTRIES,
        maxUncompressedBytes: Long = MAX_ARCHIVE_UNCOMPRESSED_BYTES,
        cancelFlag: AtomicBoolean? = null,
    ): ArchivePreflightReport {
        if (!zipFile.exists() || !zipFile.isFile) {
            return ArchivePreflightReport(
                valid = false,
                entryCount = 0,
                totalUncompressedBytes = 0L,
                duplicatePaths = emptyList(),
                unsafePaths = emptyList(),
                manifestChecked = false,
                manifestExpectedCount = null,
                errors = listOf("Archive file does not exist."),
                entries = emptyList(),
            )
        }
        val seen = mutableSetOf<String>()
        val duplicates = mutableListOf<String>()
        val unsafe = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val collected = mutableListOf<Pair<String, Long>>()
        var entryCount = 0
        var totalBytes = 0L
        var manifestText: String? = null
        val buffer = ByteArray(8192)
        val compressedArchiveBytes = zipFile.length().coerceAtLeast(1L)

        runCatching {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                while (true) {
                    if (cancelFlag?.get() == true) {
                        errors += "Archive preflight cancelled."
                        break
                    }
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > maxEntries) {
                        errors += "Archive exceeds entry limit ($maxEntries entries)."
                        break
                    }
                    val name = entry.name
                    if (!isSafeArchiveEntryPath(name)) {
                        unsafe += name
                    }
                    val normalized = name.split('/').filter { it.isNotEmpty() && it != "." }.joinToString("/")
                    if (!seen.add(normalized)) {
                        duplicates += normalized
                    }
                    var entryBytes = 0L
                    val captureManifest = (name == "manifest.json" || name == "snapshot_manifest.json")
                    val manifestBuilder = if (captureManifest) StringBuilder() else null
                    while (true) {
                        if (cancelFlag?.get() == true) {
                            errors += "Archive preflight cancelled."
                            break
                        }
                        val r = zis.read(buffer)
                        if (r < 0) break
                        entryBytes += r
                        totalBytes += r
                        if (manifestBuilder != null && manifestBuilder.length < 131_072) {
                            manifestBuilder.append(String(buffer, 0, r, Charsets.UTF_8))
                        }
                        if (totalBytes > maxUncompressedBytes) {
                            errors += "Archive exceeds uncompressed limit (${maxUncompressedBytes / (1024 * 1024)} MB)."
                            break
                        }
                        if (totalBytes > 1024L * 1024L) {
                            val ratio = totalBytes.toDouble() / compressedArchiveBytes.toDouble()
                            if (ratio > MAX_ARCHIVE_EXPANSION_RATIO) {
                                errors += "Suspicious zip compression ratio (${String.format(Locale.US, "%.1f", ratio)}x); possible zip bomb."
                                break
                            }
                        }
                    }
                    if (manifestBuilder != null) {
                        manifestText = manifestBuilder.toString()
                    }
                    if (collected.size < 60) {
                        collected += name to entryBytes
                    }
                    zis.closeEntry()
                    if (errors.isNotEmpty()) break
                }
            }
        }.onFailure { err ->
            errors += "Corrupt or unreadable ZIP stream: ${err.message}"
        }

        if (unsafe.isNotEmpty()) errors += "Path traversal or unsafe entry paths blocked: ${unsafe.take(3).joinToString()}"
        if (duplicates.isNotEmpty()) errors += "Duplicate archive entry paths rejected: ${duplicates.take(3).joinToString()}"

        var manifestChecked = false
        var expectedCount: Int? = null
        val capturedManifest = manifestText
        if (capturedManifest != null) {
            manifestChecked = true
            runCatching {
                val obj = JSONObject(capturedManifest)
                if (obj.has("fileCount")) {
                    val count = obj.getInt("fileCount")
                    expectedCount = count
                    val actualNonManifestFiles = seen.count {
                        it != "manifest.json" && it != "snapshot_manifest.json" && !it.endsWith("/")
                    }
                    if (count > 0 && actualNonManifestFiles < count) {
                        errors += "Manifest expects $count file(s) but archive contains $actualNonManifestFiles."
                    }
                }
            }.onFailure {
                errors += "Manifest JSON inside archive is invalid: ${it.message}"
            }
        }

        return ArchivePreflightReport(
            valid = errors.isEmpty(),
            entryCount = entryCount,
            totalUncompressedBytes = totalBytes,
            duplicatePaths = duplicates,
            unsafePaths = unsafe,
            manifestChecked = manifestChecked,
            manifestExpectedCount = expectedCount,
            errors = errors,
            entries = collected,
        )
    }

    fun extractZipArchiveSafe(
        zipFile: File,
        destDir: File,
        conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
        cancelFlag: AtomicBoolean? = null,
    ): Result<Int> = runCatching {
        val preflight = preflightZipArchive(zipFile, cancelFlag = cancelFlag)
        require(preflight.valid) { preflight.errors.joinToString("; ") }
        destDir.mkdirs()
        val canonicalDest = destDir.canonicalFile
        var extracted = 0
        val buffer = ByteArray(STREAM_BUFFER_BYTES)

        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            while (true) {
                if (cancelFlag?.get() == true) error("Archive extraction cancelled")
                val entry = zis.nextEntry ?: break
                val rawTarget = File(canonicalDest, entry.name)
                val canonicalTarget = rawTarget.canonicalFile
                require(
                    canonicalTarget.path == canonicalDest.path ||
                        canonicalTarget.path.startsWith(canonicalDest.path + File.separator)
                ) { "Blocked Zip-Slip traversal: ${entry.name}" }

                if (entry.isDirectory) {
                    canonicalTarget.mkdirs()
                } else {
                    canonicalTarget.parentFile?.mkdirs()
                    val finalTarget = resolveDestinationFile(canonicalTarget.parentFile!!, canonicalTarget.name, conflictPolicy)
                    if (finalTarget != null) {
                        FileOutputStream(finalTarget).use { fos ->
                            while (true) {
                                if (cancelFlag?.get() == true) error("Archive extraction cancelled")
                                val r = zis.read(buffer)
                                if (r < 0) break
                                fos.write(buffer, 0, r)
                            }
                        }
                        extracted++
                    }
                }
                zis.closeEntry()
            }
        }
        extracted
    }

    // --- Safe Previews: Bounded Log Tail, Syntax Preview, Media Guard, Hex/ASCII ---

    fun readBoundedLogTail(
        file: File,
        maxLines: Int = 120,
        maxBytes: Long = 64_000L,
    ): String {
        if (!file.isFile) return "(File missing)"
        val length = file.length()
        val readStart = (length - maxBytes).coerceAtLeast(0L)
        val raw = RandomAccessFile(file, "r").use { raf ->
            raf.seek(readStart)
            val bytes = ByteArray((length - readStart).toInt().coerceAtLeast(0))
            raf.readFully(bytes)
            String(bytes, Charsets.UTF_8)
        }
        val lines = raw.replace("\r\n", "\n").split('\n')
        val sliced = if (lines.size > maxLines) lines.takeLast(maxLines) else lines
        val header = buildString {
            append("Log Tail · ${file.name} (${formatBytes(length)})")
            if (readStart > 0L || lines.size > maxLines) {
                append(" · showing last ${sliced.size} lines")
            }
        }
        return "$header\n${"─".repeat(44)}\n${sliced.joinToString("\n")}"
    }

    fun formatHexAsciiPreview(bytes: ByteArray, maxBytes: Int = 1024): String {
        val count = minOf(bytes.size, maxBytes)
        return buildString {
            appendLine("Read-Only Hex + ASCII Preview ($count / ${bytes.size} bytes)")
            appendLine("Offset    00 01 02 03 04 05 06 07  08 09 0A 0B 0C 0D 0E 0F  ASCII")
            var offset = 0
            while (offset < count) {
                append(String.format(Locale.US, "%08X  ", offset))
                val ascii = StringBuilder()
                for (i in 0 until 16) {
                    if (offset + i < count) {
                        val b = bytes[offset + i].toInt() and 0xFF
                        append(String.format(Locale.US, "%02X ", b))
                        ascii.append(if (b in 32..126) b.toChar() else '.')
                    } else {
                        append("   ")
                        ascii.append(' ')
                    }
                    if (i == 7) append(' ')
                }
                append(" ").appendLine(ascii)
                offset += 16
            }
        }.trimEnd()
    }

    fun buildSafeFilePreview(
        file: File,
        preferHex: Boolean = false,
        preferLogTail: Boolean = false,
    ): SafeFilePreviewResult {
        val size = if (file.isFile) file.length() else 0L
        val ext = file.extension.lowercase(Locale.US)

        if (preferLogTail || ext == "log") {
            return SafeFilePreviewResult(
                title = "${file.name} (Log Tail)",
                body = readBoundedLogTail(file),
                kind = FilePreviewKind.LOG_TAIL,
                byteSize = size,
                truncated = size > 64_000L,
            )
        }

        if (ext == "zip") {
            val report = preflightZipArchive(file)
            val body = buildString {
                appendLine("ZIP Archive Preflight · ${report.entryCount} entries · ${formatBytes(report.totalUncompressedBytes)} uncompressed")
                appendLine("Integrity: ${if (report.valid) "SAFE — Ready to extract" else "BLOCKED — ${report.errors.joinToString("; ")}"}")
                report.entries.take(30).forEach { (name, sz) ->
                    appendLine("• $name (${formatBytes(sz)})")
                }
            }.trimEnd()
            return SafeFilePreviewResult(
                title = "${file.name} (Archive)",
                body = body,
                kind = FilePreviewKind.ARCHIVE_SUMMARY,
                byteSize = size,
                truncated = report.entryCount > 30,
            )
        }

        if (ext in MEDIA_EXTENSIONS && !preferHex) {
            val sha = runCatching {
                FileInputStream(file).use { computeStreamingSha256(it).getOrDefault("unavailable") }
            }.getOrDefault("unavailable")
            val body = buildString {
                appendLine("Media Asset Metadata Preview (Safe Size-Guarded Inspector)")
                appendLine("File: ${file.name}")
                appendLine("Format: .${ext.uppercase(Locale.US)}")
                appendLine("Size: ${formatBytes(size)} (Ceiling: ${formatBytes(MAX_PREVIEW_BYTES)})")
                appendLine("SHA-256: ${sha.take(24)}…")
                appendLine("Status: ${if (size > MAX_PREVIEW_BYTES) "Above inline decode ceiling — inspect via Hex or export safely." else "Within safe inline preview budget."}")
            }.trimEnd()
            return SafeFilePreviewResult(
                title = "${file.name} (Media)",
                body = body,
                kind = FilePreviewKind.MEDIA_METADATA,
                byteSize = size,
                truncated = size > MAX_PREVIEW_BYTES,
            )
        }

        val sampleBytes = runCatching {
            FileInputStream(file).use { fis ->
                val cap = minOf(size, 4096L).toInt().coerceAtLeast(0)
                val buf = ByteArray(cap)
                var read = 0
                while (read < cap) {
                    val r = fis.read(buf, read, cap - read)
                    if (r < 0) break
                    read += r
                }
                buf.copyOf(read)
            }
        }.getOrDefault(ByteArray(0))

        val looksBinary = preferHex || sampleBytes.any { it == 0.toByte() }
        if (looksBinary) {
            return SafeFilePreviewResult(
                title = "${file.name} (Hex)",
                body = formatHexAsciiPreview(sampleBytes, maxBytes = 1024),
                kind = FilePreviewKind.HEX_BINARY,
                byteSize = size,
                truncated = size > 1024L,
            )
        }

        if (size > MAX_PREVIEW_BYTES) {
            return SafeFilePreviewResult(
                title = "${file.name} (Size Guard)",
                body = "File size (${formatBytes(size)}) exceeds the ${formatBytes(MAX_PREVIEW_BYTES)} inline preview ceiling.\n\n" +
                    readBoundedLogTail(file, maxLines = 40, maxBytes = 16_384L),
                kind = FilePreviewKind.OVERSIZED_GUARD,
                byteSize = size,
                truncated = true,
            )
        }

        val rawText = runCatching { file.readText() }.getOrDefault("(Unable to decode UTF-8 text)")
        val formatted = when (ext) {
            "json" -> runCatching {
                val trimmed = rawText.trim()
                if (trimmed.startsWith("{")) {
                    val obj = JSONObject(trimmed)
                    "JSON Object · ${obj.length()} top-level keys\n${"─".repeat(40)}\n${obj.toString(2)}"
                } else if (trimmed.startsWith("[")) {
                    val arr = JSONArray(trimmed)
                    "JSON Array · ${arr.length()} items\n${"─".repeat(40)}\n${arr.toString(2)}"
                } else rawText
            }.getOrDefault(rawText)
            "xml", "yaml", "yml", "md", "kt", "kts", "py", "cpp", "c", "h", "sh" -> {
                val lines = rawText.replace("\r\n", "\n").split('\n')
                val numbered = lines.take(250).mapIndexed { idx, line ->
                    String.format(Locale.US, "%3d │ %s", idx + 1, line)
                }.joinToString("\n")
                "Syntax Preview (${ext.uppercase(Locale.US)}) · ${lines.size} lines\n${"─".repeat(40)}\n$numbered"
            }
            else -> rawText
        }

        val kind = if (ext in CODE_EXTENSIONS || ext == "md") FilePreviewKind.STRUCTURED_CODE else FilePreviewKind.TEXT
        return SafeFilePreviewResult(
            title = file.name,
            body = formatted.take(20_000),
            kind = kind,
            byteSize = size,
            truncated = formatted.length > 20_000,
        )
    }

    // --- Bookmarks ---

    private fun bookmarksFile(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "files/bookmarks.json").apply {
            parentFile?.mkdirs()
        }

    fun loadBookmarks(context: Context): List<QazFileBookmark> {
        val f = bookmarksFile(context)
        if (!f.isFile) {
            return listOf(
                QazFileBookmark("bm_default_l3", "L3 Notes", false, 3, "notes", 0L),
                QazFileBookmark("bm_default_l4", "L4 Python", false, 4, "scripts", 0L),
            )
        }
        return runCatching {
            val arr = JSONArray(f.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        QazFileBookmark(
                            id = o.optString("id", "bm_$i"),
                            label = o.optString("label", "Bookmark"),
                            isSaf = o.optBoolean("isSaf", false),
                            tierLevel = o.optInt("tierLevel", 3),
                            pathOrUri = o.optString("pathOrUri", ""),
                            createdAtMs = o.optLong("createdAtMs", 0L),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmark(context: Context, bookmark: QazFileBookmark): List<QazFileBookmark> {
        val existing = loadBookmarks(context).filterNot {
            it.isSaf == bookmark.isSaf && it.tierLevel == bookmark.tierLevel && it.pathOrUri == bookmark.pathOrUri
        }
        val updated = (listOf(bookmark) + existing).take(16)
        writeBookmarks(context, updated)
        return updated
    }

    fun removeBookmark(context: Context, bookmarkId: String): List<QazFileBookmark> {
        val updated = loadBookmarks(context).filterNot { it.id == bookmarkId }
        writeBookmarks(context, updated)
        return updated
    }

    private fun writeBookmarks(context: Context, items: List<QazFileBookmark>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { b ->
                arr.put(
                    JSONObject().apply {
                        put("id", b.id)
                        put("label", b.label)
                        put("isSaf", b.isSaf)
                        put("tierLevel", b.tierLevel)
                        put("pathOrUri", b.pathOrUri)
                        put("createdAtMs", b.createdAtMs)
                    }
                )
            }
            bookmarksFile(context).writeText(arr.toString(2))
        }
    }

    // --- Filters, Cancellable Folder Size & Tier Quotas ---

    fun matchesFilter(entry: FileEntry, filter: FileTypeFilter, showHidden: Boolean): Boolean {
        if (!showHidden && entry.name.startsWith(".")) return false
        if (entry.isDirectory || filter == FileTypeFilter.ALL) return true
        val ext = entry.name.substringAfterLast('.', "").lowercase(Locale.US)
        return when (filter) {
            FileTypeFilter.ALL -> true
            FileTypeFilter.CODE -> ext in CODE_EXTENSIONS
            FileTypeFilter.MEDIA -> ext in MEDIA_EXTENSIONS
            FileTypeFilter.DOCS -> ext in DOC_EXTENSIONS
            FileTypeFilter.ARCHIVES -> ext in ARCHIVE_EXTENSIONS
        }
    }

    fun calculateDirectorySizeCancellable(
        dir: File,
        cancelFlag: AtomicBoolean? = null,
    ): Result<Pair<Long, Int>> = runCatching {
        if (!dir.exists()) return@runCatching 0L to 0
        if (dir.isFile) return@runCatching dir.length() to 1
        var totalBytes = 0L
        var itemCount = 0
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            if (cancelFlag?.get() == true) error("Folder size calculation cancelled")
            val cur = stack.removeLast()
            val children = cur.listFiles() ?: continue
            for (child in children) {
                if (cancelFlag?.get() == true) error("Folder size calculation cancelled")
                itemCount++
                if (child.isDirectory) {
                    stack.addLast(child)
                } else {
                    totalBytes += child.length()
                }
            }
        }
        totalBytes to itemCount
    }

    fun evaluateTierQuotas(context: Context): List<TierQuotaInfo> {
        return IsolationTier.entries.map { tier ->
            val root = QazTerminalHome.tierDir(context, tier)
            val (bytes, count) = calculateDirectorySizeCancellable(root).getOrDefault(0L to 0)
            TierQuotaInfo(
                tier = tier,
                usedBytes = bytes,
                budgetBytes = TIER_SOFT_BUDGETS_BYTES[tier] ?: (64L * 1024L * 1024L),
                fileCount = count,
            )
        }
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
