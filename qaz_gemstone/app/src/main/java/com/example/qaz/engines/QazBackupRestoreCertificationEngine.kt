package com.example.qaz.engines

import android.content.Context
import android.util.Base64
import com.example.qaz.core.QazEncryptedBackupEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazBackupRestoreOutcome {
    RESTORED_VERIFIED,
    REJECTED_WRONG_KEY_OR_CORRUPTED,
    REJECTED_UNSUPPORTED_SCHEMA_VERSION,
    REJECTED_CHECKSUM_MISMATCH,
    REJECTED_PATH_TRAVERSAL,
}

data class QazBackupBundleResult(
    val archiveFile: File,
    val schemaVersion: Int,
    val fileCount: Int,
    val safRecordCount: Int,
    val manifestSha256: String,
)

data class QazBackupRestoreReport(
    val outcome: QazBackupRestoreOutcome,
    val restoredFileCount: Int,
    val preservedSafUris: List<String>,
    val revokedSafUris: List<String>,
    val message: String,
)

/**
 * Wave 9 Data Recovery — Backup & Restore Certification Engine (DB-02).
 *
 * Certifies AES-256-GCM encrypted workspace snapshots with per-file SHA-256 verification,
 * schema version guard (preventing incompatible downgrade), path traversal blocking,
 * fail-closed wrong-key/tamper rejection, and non-destructive preservation of revoked SAF URI grants.
 */
object QazBackupRestoreCertificationEngine {

    const val CURRENT_BACKUP_SCHEMA_VERSION = 1

    fun createCertifiedBackup(
        sourceWorkspaceRoot: File,
        archiveOutputFile: File,
        passphrase: String,
        externalSafUris: List<String> = emptyList(),
        schemaVersionOverride: Int = CURRENT_BACKUP_SCHEMA_VERSION,
    ): Result<QazBackupBundleResult> = runCatching {
        val canonicalRoot = sourceWorkspaceRoot.canonicalFile
        require(canonicalRoot.isDirectory) { "Workspace root does not exist: ${canonicalRoot.path}" }

        val files = canonicalRoot.walkTopDown()
            .onEnter { dir -> !dir.name.startsWith(".qaz_backups") && dir.name != ".git" }
            .filter { it.isFile && it.length() <= 2_000_000L }
            .sortedBy { it.path }
            .toList()

        val entriesArr = JSONArray()
        val digestBuilder = StringBuilder()

        files.forEach { file ->
            val rel = file.relativeTo(canonicalRoot).path.replace('\\', '/')
            val rawBytes = file.readBytes()
            val fileHash = QazWorkspaceIdentityRegistry.sha256Hex(rawBytes)
            digestBuilder.append(rel).append(':').append(fileHash).append('\n')
            entriesArr.put(
                JSONObject().apply {
                    put("relativePath", rel)
                    put("sha256", fileHash)
                    put("contentBase64", Base64.encodeToString(rawBytes, Base64.NO_WRAP))
                },
            )
        }

        val safArr = JSONArray()
        externalSafUris.distinct().forEach { uri ->
            safArr.put(uri)
            digestBuilder.append("saf:").append(uri).append('\n')
        }

        val manifestSha256 = QazWorkspaceIdentityRegistry.sha256Hex(digestBuilder.toString())
        val payloadJson = JSONObject().apply {
            put("schemaVersion", schemaVersionOverride)
            put("createdAtMs", System.currentTimeMillis())
            put("manifestSha256", manifestSha256)
            put("files", entriesArr)
            put("externalSafUris", safArr)
        }.toString()

        val encryptedBytes = QazEncryptedBackupEngine.encrypt(
            plaintext = payloadJson.toByteArray(Charsets.UTF_8),
            passphrase = passphrase,
        ).getOrThrow()

        archiveOutputFile.parentFile?.mkdirs()
        archiveOutputFile.writeBytes(encryptedBytes)

        QazBackupBundleResult(
            archiveFile = archiveOutputFile,
            schemaVersion = schemaVersionOverride,
            fileCount = files.size,
            safRecordCount = safArr.length(),
            manifestSha256 = manifestSha256,
        )
    }

    fun restoreCertifiedBackup(
        context: Context,
        archiveFile: File,
        destinationWorkspaceRoot: File,
        passphrase: String,
    ): QazBackupRestoreReport {
        if (!archiveFile.isFile) {
            return QazBackupRestoreReport(
                outcome = QazBackupRestoreOutcome.REJECTED_WRONG_KEY_OR_CORRUPTED,
                restoredFileCount = 0,
                preservedSafUris = emptyList(),
                revokedSafUris = emptyList(),
                message = "Backup archive file not found: ${archiveFile.name}",
            )
        }

        val decryptedResult = QazEncryptedBackupEngine.decrypt(archiveFile.readBytes(), passphrase)
        if (decryptedResult.isFailure) {
            return QazBackupRestoreReport(
                outcome = QazBackupRestoreOutcome.REJECTED_WRONG_KEY_OR_CORRUPTED,
                restoredFileCount = 0,
                preservedSafUris = emptyList(),
                revokedSafUris = emptyList(),
                message = "Decryption failed (wrong passphrase or tampered ciphertext): ${decryptedResult.exceptionOrNull()?.message}",
            )
        }

        val json = runCatching { JSONObject(String(decryptedResult.getOrThrow(), Charsets.UTF_8)) }.getOrNull()
            ?: return QazBackupRestoreReport(
                outcome = QazBackupRestoreOutcome.REJECTED_WRONG_KEY_OR_CORRUPTED,
                restoredFileCount = 0,
                preservedSafUris = emptyList(),
                revokedSafUris = emptyList(),
                message = "Decrypted backup payload is not valid JSON.",
            )

        val schemaVersion = json.optInt("schemaVersion", -1)
        if (schemaVersion <= 0 || schemaVersion > CURRENT_BACKUP_SCHEMA_VERSION) {
            return QazBackupRestoreReport(
                outcome = QazBackupRestoreOutcome.REJECTED_UNSUPPORTED_SCHEMA_VERSION,
                restoredFileCount = 0,
                preservedSafUris = emptyList(),
                revokedSafUris = emptyList(),
                message = "Unsupported backup schemaVersion=$schemaVersion (max supported=$CURRENT_BACKUP_SCHEMA_VERSION).",
            )
        }

        val declaredManifestHash = json.optString("manifestSha256", "")
        val filesArr = json.optJSONArray("files") ?: JSONArray()
        val safArr = json.optJSONArray("externalSafUris") ?: JSONArray()

        // Stage and verify every entry BEFORE writing to destination (fail-closed)
        val stagedEntries = mutableListOf<Pair<String, ByteArray>>()
        val digestBuilder = StringBuilder()
        for (i in 0 until filesArr.length()) {
            val item = filesArr.optJSONObject(i) ?: continue
            val relPath = item.optString("relativePath").trim().replace('\\', '/')
            if (relPath.isEmpty() || relPath.startsWith("/") || relPath.contains("..")) {
                return QazBackupRestoreReport(
                    outcome = QazBackupRestoreOutcome.REJECTED_PATH_TRAVERSAL,
                    restoredFileCount = 0,
                    preservedSafUris = emptyList(),
                    revokedSafUris = emptyList(),
                    message = "Rejected unsafe path traversal entry inside backup: $relPath",
                )
            }
            val expectedHash = item.optString("sha256", "")
            val decoded = runCatching { Base64.decode(item.optString("contentBase64", ""), Base64.DEFAULT) }.getOrNull()
                ?: return QazBackupRestoreReport(
                    outcome = QazBackupRestoreOutcome.REJECTED_CHECKSUM_MISMATCH,
                    restoredFileCount = 0,
                    preservedSafUris = emptyList(),
                    revokedSafUris = emptyList(),
                    message = "Corrupted base64 payload for $relPath",
                )
            val actualHash = QazWorkspaceIdentityRegistry.sha256Hex(decoded)
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                return QazBackupRestoreReport(
                    outcome = QazBackupRestoreOutcome.REJECTED_CHECKSUM_MISMATCH,
                    restoredFileCount = 0,
                    preservedSafUris = emptyList(),
                    revokedSafUris = emptyList(),
                    message = "SHA-256 mismatch for $relPath during restore verification.",
                )
            }
            digestBuilder.append(relPath).append(':').append(actualHash).append('\n')
            stagedEntries += relPath to decoded
        }

        val safUris = mutableListOf<String>()
        for (i in 0 until safArr.length()) {
            val uri = safArr.optString(i).trim()
            if (uri.isNotEmpty()) {
                safUris += uri
                digestBuilder.append("saf:").append(uri).append('\n')
            }
        }

        val computedManifestHash = QazWorkspaceIdentityRegistry.sha256Hex(digestBuilder.toString())
        if (!computedManifestHash.equals(declaredManifestHash, ignoreCase = true)) {
            return QazBackupRestoreReport(
                outcome = QazBackupRestoreOutcome.REJECTED_CHECKSUM_MISMATCH,
                restoredFileCount = 0,
                preservedSafUris = emptyList(),
                revokedSafUris = emptyList(),
                message = "Backup manifest SHA-256 verification failed.",
            )
        }

        // Write verified entries into destination root
        val canonicalDest = destinationWorkspaceRoot.apply { mkdirs() }.canonicalFile
        stagedEntries.forEach { (relPath, bytes) ->
            val out = QazUnifiedToolBroker.resolveScopedFile(canonicalDest, relPath).getOrThrow()
            out.parentFile?.mkdirs()
            out.writeBytes(bytes)
        }

        // Preserve external SAF URIs and classify any revoked grants honestly
        val revoked = safUris.filterNot { SkullGemsLibraryStore.checkSafUriReadable(context, it) }

        return QazBackupRestoreReport(
            outcome = QazBackupRestoreOutcome.RESTORED_VERIFIED,
            restoredFileCount = stagedEntries.size,
            preservedSafUris = safUris,
            revokedSafUris = revoked,
            message = "Restored ${stagedEntries.size} verified file(s); preserved ${safUris.size} SAF URI record(s) (${revoked.size} revoked).",
        )
    }
}
