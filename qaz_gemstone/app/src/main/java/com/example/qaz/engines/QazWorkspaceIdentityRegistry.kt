package com.example.qaz.engines

import android.content.Context
import android.net.Uri
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import java.io.File
import java.security.MessageDigest

/**
 * Canonical storage provider taxonomy shared across Files, IDE, Terminal, Python, AI, and Media (FM-01).
 */
enum class QazStorageProviderKind(val label: String) {
    APP_PRIVATE_TIER("App-Private Logical Tier (L1-L4)"),
    SAF_DOCUMENT_TREE("Android SAF Persisted Grant"),
    ROOTFS_STAGED_BRIDGE("Staged Rootless Userland Bridge"),
    REMOTE_PAIRED_WORKSPACE("Paired Remote Host Workspace"),
}

data class QazWorkspaceFileIdentity(
    val stableId: String,
    val displayName: String,
    val canonicalPathOrUri: String,
    val provider: QazStorageProviderKind,
    val tierLevel: Int? = null,
    val sha256Hex: String? = null,
    val sizeBytes: Long = 0L,
    val readable: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

data class QazAtomicSaveResult(
    val identity: QazWorkspaceFileIdentity,
    val backupFile: File? = null,
    val conflictDetected: Boolean = false,
)

data class QazSafGrantAuditEntry(
    val uriString: String,
    val isReadPermission: Boolean,
    val isWritePermission: Boolean,
    val readableNow: Boolean,
)

/**
 * Wave 5/6 Storage Contract — Unified Workspace File Identity, Atomic Save & SAF Grant Audit (FM-01, FM-03).
 */
object QazWorkspaceIdentityRegistry {

    fun identifyTierFile(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
    ): Result<QazWorkspaceFileIdentity> = runCatching {
        val resolved = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).getOrThrow()
        val exists = resolved.isFile
        val bytes = if (exists && resolved.length() <= 4_000_000L) resolved.readBytes() else null
        QazWorkspaceFileIdentity(
            stableId = "tier${tier.level}::${sha256Hex(resolved.canonicalPath).take(16)}",
            displayName = resolved.name,
            canonicalPathOrUri = resolved.canonicalPath,
            provider = QazStorageProviderKind.APP_PRIVATE_TIER,
            tierLevel = tier.level,
            sha256Hex = bytes?.let { sha256Hex(it) },
            sizeBytes = if (exists) resolved.length() else 0L,
            readable = exists && resolved.canRead(),
            updatedAtMs = if (exists) resolved.lastModified() else System.currentTimeMillis(),
        )
    }

    fun identifySafUri(
        context: Context,
        uri: Uri,
        displayName: String,
    ): QazWorkspaceFileIdentity {
        val uriStr = uri.toString()
        val readable = SkullGemsLibraryStore.checkSafUriReadable(context, uriStr)
        return QazWorkspaceFileIdentity(
            stableId = "saf::${sha256Hex(uriStr).take(16)}",
            displayName = displayName.ifBlank { uri.lastPathSegment ?: "document" },
            canonicalPathOrUri = uriStr,
            provider = QazStorageProviderKind.SAF_DOCUMENT_TREE,
            tierLevel = null,
            sha256Hex = null,
            sizeBytes = 0L,
            readable = readable,
        )
    }

    /**
     * Atomically writes UTF-8 text inside an authorized workspace root via temp file + backup + SHA-256 verification.
     * Detects concurrent modification conflicts when `expectedPriorSha256` does not match disk state.
     */
    fun atomicSaveWithBackup(
        workspaceRoot: File,
        relativePath: String,
        content: String,
        expectedPriorSha256: String? = null,
    ): Result<QazAtomicSaveResult> = runCatching {
        val target = QazUnifiedToolBroker.resolveScopedFile(workspaceRoot, relativePath).getOrThrow()
        target.parentFile?.mkdirs()

        var backupFile: File? = null
        var conflict = false
        if (target.isFile) {
            val existingBytes = target.readBytes()
            val existingHash = sha256Hex(existingBytes)
            if (expectedPriorSha256 != null && !expectedPriorSha256.equals(existingHash, ignoreCase = true)) {
                conflict = true
            }
            val backupDir = File(workspaceRoot.canonicalFile, ".qaz_backups").apply { mkdirs() }
            backupFile = File(backupDir, "${target.name}.${System.currentTimeMillis()}.bak").apply {
                writeBytes(existingBytes)
            }
        }

        val payloadBytes = content.toByteArray(Charsets.UTF_8)
        val tmpFile = File(target.parentFile, ".${target.name}.${System.nanoTime()}.tmp")
        tmpFile.writeBytes(payloadBytes)
        if (!tmpFile.renameTo(target)) {
            target.writeBytes(payloadBytes)
            tmpFile.delete()
        }

        val verifiedHash = sha256Hex(target.readBytes())
        require(verifiedHash == sha256Hex(payloadBytes)) {
            "Post-write SHA-256 verification mismatch for ${target.name}"
        }

        QazAtomicSaveResult(
            identity = QazWorkspaceFileIdentity(
                stableId = "ws::${sha256Hex(target.canonicalPath).take(16)}",
                displayName = target.name,
                canonicalPathOrUri = target.canonicalPath,
                provider = QazStorageProviderKind.APP_PRIVATE_TIER,
                sha256Hex = verifiedHash,
                sizeBytes = target.length(),
                readable = target.canRead(),
                updatedAtMs = target.lastModified(),
            ),
            backupFile = backupFile,
            conflictDetected = conflict,
        )
    }

    /**
     * Audits all Android ContentResolver persisted SAF grants so UI/diagnostics can report revoked URIs cleanly (FM-03).
     */
    fun auditPersistedSafGrants(context: Context): List<QazSafGrantAuditEntry> {
        val grants = runCatching { context.contentResolver.persistedUriPermissions }.getOrDefault(emptyList())
        return grants.map { perm ->
            val uriStr = perm.uri.toString()
            QazSafGrantAuditEntry(
                uriString = uriStr,
                isReadPermission = perm.isReadPermission,
                isWritePermission = perm.isWritePermission,
                readableNow = SkullGemsLibraryStore.checkSafUriReadable(context, uriStr),
            )
        }
    }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
