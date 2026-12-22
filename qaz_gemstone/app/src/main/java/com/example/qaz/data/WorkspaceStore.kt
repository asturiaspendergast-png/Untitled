package com.example.qaz.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.qaz.model.FileEntry
import com.example.qaz.model.SafErrorKind
import com.example.qaz.model.SafErrorState
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.charset.StandardCharsets

sealed class SafResult<out T> {
    data class Success<T>(val data: T) : SafResult<T>()
    data class Failure(val error: SafErrorState) : SafResult<Nothing>()
}

/**
 * Storage Access Framework (SAF) persistent workspace helper supporting
 * nested directory browsing, typed error reporting, binary safety checks,
 * rename, delete, and bidirectional container import/export.
 */
object SafWorkspaceRepository {

    fun describeTree(context: Context, treeUri: Uri): String {
        val tree = DocumentFile.fromTreeUri(context, treeUri)
        return tree?.name ?: "Mounted SAF Volume"
    }

    fun resolveDisplayName(context: Context, documentUri: Uri): String {
        val doc = DocumentFile.fromSingleUri(context, documentUri)
        return doc?.name
            ?: documentUri.lastPathSegment?.substringAfterLast('/')
            ?: "Local File"
    }

    fun hasValidGrant(context: Context, treeUri: Uri): Boolean {
        val persisted = context.contentResolver.persistedUriPermissions
        return persisted.any { it.uri == treeUri && it.isReadPermission }
    }

    fun listTopLevel(context: Context, treeUri: Uri, limit: Int = 80): List<FileEntry> {
        return when (val res = listDirectory(context, treeUri, currentDirUri = null, limit = limit)) {
            is SafResult.Success -> res.data
            is SafResult.Failure -> emptyList()
        }
    }

    fun listDirectory(
        context: Context,
        treeUri: Uri,
        currentDirUri: Uri? = null,
        limit: Int = 120,
    ): SafResult<List<FileEntry>> {
        if (!hasValidGrant(context, treeUri)) {
            return SafResult.Failure(
                SafErrorState(
                    kind = SafErrorKind.PERMISSION_REVOKED,
                    message = "Persistent SAF read permission was revoked or expired for this volume.",
                    recoverableRegrant = true,
                )
            )
        }
        return try {
            val targetDoc = if (currentDirUri != null) {
                DocumentFile.fromTreeUri(context, currentDirUri) ?: DocumentFile.fromSingleUri(context, currentDirUri)
            } else {
                DocumentFile.fromTreeUri(context, treeUri)
            }
            if (targetDoc == null || !targetDoc.exists()) {
                return SafResult.Failure(
                    SafErrorState(
                        kind = SafErrorKind.NOT_FOUND,
                        message = "Selected SAF directory is no longer available.",
                        recoverableRegrant = true,
                    )
                )
            }
            val entries = targetDoc.listFiles()
                .take(limit.coerceIn(1, 250))
                .map { file ->
                    FileEntry(
                        name = file.name ?: "Unnamed item",
                        pathOrUri = file.uri.toString(),
                        isDirectory = file.isDirectory,
                        sizeBytes = if (file.isFile) file.length() else null,
                        isSaf = true,
                        lastModifiedMs = file.lastModified(),
                    )
                }
                .sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
            SafResult.Success(entries)
        } catch (sec: SecurityException) {
            SafResult.Failure(
                SafErrorState(
                    kind = SafErrorKind.PERMISSION_REVOKED,
                    message = sec.message ?: "Android denied access to this SAF folder.",
                    recoverableRegrant = true,
                )
            )
        } catch (t: Throwable) {
            SafResult.Failure(
                SafErrorState(
                    kind = SafErrorKind.IO_FAILURE,
                    message = t.message ?: "Failed to read SAF directory.",
                )
            )
        }
    }

    fun isLikelyBinary(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val sampleLen = bytes.size.coerceAtMost(2048)
        var nonPrintable = 0
        for (i in 0 until sampleLen) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return true
            if (b < 0x09 || (b in 0x0E..0x1F && b != 0x1B)) {
                nonPrintable++
            }
        }
        return nonPrintable > (sampleLen * 0.15)
    }

    fun readTextFileSafe(context: Context, documentUri: Uri, maxBytes: Int = 512_000): SafResult<String> {
        return try {
            val raw = context.contentResolver.openInputStream(documentUri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    val allowed = (maxBytes - total).coerceAtMost(read)
                    if (allowed > 0) {
                        out.write(buf, 0, allowed)
                        total += allowed
                    }
                    if (total >= maxBytes) break
                }
                out.toByteArray()
            } ?: return SafResult.Failure(
                SafErrorState(SafErrorKind.NOT_FOUND, "Unable to open SAF document input stream.")
            )

            if (isLikelyBinary(raw)) {
                return SafResult.Failure(
                    SafErrorState(
                        kind = SafErrorKind.BINARY_FILE,
                        message = "File appears to be binary (${raw.size} B). Copy to Tier 4 or open in hexedit instead of text Vim.",
                    )
                )
            }
            SafResult.Success(String(raw, StandardCharsets.UTF_8))
        } catch (sec: SecurityException) {
            SafResult.Failure(
                SafErrorState(SafErrorKind.PERMISSION_REVOKED, sec.message ?: "SAF read permission denied.", recoverableRegrant = true)
            )
        } catch (fnf: FileNotFoundException) {
            SafResult.Failure(SafErrorState(SafErrorKind.NOT_FOUND, fnf.message ?: "SAF file missing."))
        } catch (io: IOException) {
            SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, io.message ?: "SAF I/O read failure."))
        }
    }

    fun readTextFile(context: Context, documentUri: Uri, maxBytes: Int = 512_000): String {
        return when (val res = readTextFileSafe(context, documentUri, maxBytes)) {
            is SafResult.Success -> res.data
            is SafResult.Failure -> error(res.error.message)
        }
    }

    fun writeTextFileSafe(context: Context, documentUri: Uri, content: String): SafResult<Unit> {
        return try {
            val stream = context.contentResolver.openOutputStream(documentUri, "wt")
                ?: return SafResult.Failure(
                    SafErrorState(SafErrorKind.READ_ONLY, "Provider does not allow write access to this document.")
                )
            stream.use {
                it.write(content.toByteArray(StandardCharsets.UTF_8))
                it.flush()
            }
            SafResult.Success(Unit)
        } catch (sec: SecurityException) {
            SafResult.Failure(
                SafErrorState(SafErrorKind.PERMISSION_REVOKED, sec.message ?: "Write permission revoked.", recoverableRegrant = true)
            )
        } catch (uoe: UnsupportedOperationException) {
            SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, uoe.message ?: "Read-only SAF provider."))
        } catch (io: IOException) {
            SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, io.message ?: "Failed writing to SAF file."))
        }
    }

    fun writeTextFile(context: Context, documentUri: Uri, content: String) {
        when (val res = writeTextFileSafe(context, documentUri, content)) {
            is SafResult.Success -> Unit
            is SafResult.Failure -> error(res.error.message)
        }
    }

    fun createItemSafe(
        context: Context,
        targetDirUri: Uri,
        name: String,
        isDirectory: Boolean,
        initialContent: String = "",
    ): SafResult<Uri> {
        val clean = name.trim().replace("/", "_")
        if (clean.isEmpty()) {
            return SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, "Name cannot be empty."))
        }
        return try {
            val dir = DocumentFile.fromTreeUri(context, targetDirUri)
                ?: return SafResult.Failure(SafErrorState(SafErrorKind.NOT_FOUND, "Target SAF folder unavailable.", recoverableRegrant = true))
            if (!dir.canWrite()) {
                return SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, "SAF folder grant is read-only. Re-mount with write access.", recoverableRegrant = true))
            }
            val existing = dir.findFile(clean)
            if (existing != null) {
                return SafResult.Failure(SafErrorState(SafErrorKind.NAME_COLLISION, "\"$clean\" already exists in this SAF folder."))
            }
            if (isDirectory) {
                val created = dir.createDirectory(clean)
                    ?: return SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, "Provider refused folder creation."))
                SafResult.Success(created.uri)
            } else {
                val created = dir.createFile("text/plain", clean)
                    ?: return SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, "Provider refused file creation."))
                if (initialContent.isNotEmpty()) {
                    val writeRes = writeTextFileSafe(context, created.uri, initialContent)
                    if (writeRes is SafResult.Failure) return writeRes
                }
                SafResult.Success(created.uri)
            }
        } catch (sec: SecurityException) {
            SafResult.Failure(SafErrorState(SafErrorKind.PERMISSION_REVOKED, sec.message ?: "SAF write permission denied.", recoverableRegrant = true))
        } catch (t: Throwable) {
            SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, t.message ?: "Unable to create SAF item."))
        }
    }

    fun renameDocumentSafe(context: Context, documentUri: Uri, newName: String): SafResult<Unit> {
        val clean = newName.trim().replace("/", "_")
        if (clean.isEmpty()) {
            return SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, "New name cannot be empty."))
        }
        return try {
            val doc = DocumentFile.fromSingleUri(context, documentUri)
                ?: return SafResult.Failure(SafErrorState(SafErrorKind.NOT_FOUND, "Document not found."))
            if (doc.renameTo(clean)) {
                SafResult.Success(Unit)
            } else {
                SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, "Provider denied rename to \"$clean\"."))
            }
        } catch (sec: SecurityException) {
            SafResult.Failure(SafErrorState(SafErrorKind.PERMISSION_REVOKED, sec.message ?: "Rename permission denied.", recoverableRegrant = true))
        } catch (t: Throwable) {
            SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, t.message ?: "Rename failed."))
        }
    }

    fun deleteDocumentSafe(context: Context, documentUri: Uri): SafResult<Unit> {
        return try {
            val doc = DocumentFile.fromSingleUri(context, documentUri)
                ?: return SafResult.Failure(SafErrorState(SafErrorKind.NOT_FOUND, "SAF item no longer exists."))
            if (doc.delete()) {
                SafResult.Success(Unit)
            } else {
                SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, "Provider refused deletion (read-only or non-empty)."))
            }
        } catch (sec: SecurityException) {
            SafResult.Failure(SafErrorState(SafErrorKind.PERMISSION_REVOKED, sec.message ?: "Delete permission denied.", recoverableRegrant = true))
        } catch (t: Throwable) {
            SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, t.message ?: "Delete failed."))
        }
    }

    fun exportFileToSafDir(
        context: Context,
        sourceFile: File,
        targetDirUri: Uri,
        overrideFileName: String? = null,
    ): SafResult<Uri> {
        if (!sourceFile.exists() || !sourceFile.isFile) {
            return SafResult.Failure(SafErrorState(SafErrorKind.NOT_FOUND, "Source container file missing."))
        }
        return try {
            val dir = DocumentFile.fromTreeUri(context, targetDirUri)
                ?: return SafResult.Failure(SafErrorState(SafErrorKind.NOT_FOUND, "Target SAF folder unavailable.", recoverableRegrant = true))
            val exportName = overrideFileName?.takeIf { it.isNotBlank() } ?: sourceFile.name
            val existing = dir.findFile(exportName)
            val targetDoc = existing ?: dir.createFile("application/octet-stream", exportName)
                ?: return SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, "SAF folder refused file export."))
            context.contentResolver.openOutputStream(targetDoc.uri, "wt")?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                out.flush()
            } ?: return SafResult.Failure(SafErrorState(SafErrorKind.READ_ONLY, "Unable to write exported SAF stream."))
            SafResult.Success(targetDoc.uri)
        } catch (sec: SecurityException) {
            SafResult.Failure(SafErrorState(SafErrorKind.PERMISSION_REVOKED, sec.message ?: "Export permission denied.", recoverableRegrant = true))
        } catch (t: Throwable) {
            SafResult.Failure(SafErrorState(SafErrorKind.IO_FAILURE, t.message ?: "Export failed."))
        }
    }

    fun createTextFile(context: Context, treeUri: Uri, fileName: String, initialContent: String): Uri? {
        return when (val res = createItemSafe(context, treeUri, fileName, isDirectory = false, initialContent = initialContent)) {
            is SafResult.Success -> res.data
            is SafResult.Failure -> null
        }
    }

    fun createDirectory(context: Context, treeUri: Uri, dirName: String): Boolean {
        return createItemSafe(context, treeUri, dirName, isDirectory = true) is SafResult.Success
    }

    fun deleteDocument(context: Context, documentUri: Uri): Boolean {
        return deleteDocumentSafe(context, documentUri) is SafResult.Success
    }
}
