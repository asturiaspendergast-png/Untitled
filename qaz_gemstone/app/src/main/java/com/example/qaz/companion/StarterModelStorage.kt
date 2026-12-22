package com.example.qaz.companion

import android.content.Context
import android.net.Uri
import android.os.StatFs
import com.example.qaz.core.QazUntrustedInputGuard
import java.io.File

data class FoundryStorageCheck(
    val modelsDirPath: String,
    val usesExternalFilesDir: Boolean,
    val requiredModelBytes: Long,
    val safetyReserveBytes: Long,
    val totalRequiredBytes: Long,
    val availableBytes: Long,
    val hasEnoughSpace: Boolean,
    val summary: String,
    val recoveryGuidance: String? = null,
)

/**
 * Canonical app-specific storage layout, disk reserve checks, quarantine, atomic placement,
 * removal, and optional SAF export for starter GGUF models (Roadmap 072, 074, 082, 085).
 * Never requires broad shared storage permissions.
 */
object StarterModelStorage {

    const val MODELS_DIR_NAME = "models"
    const val SAFETY_RESERVE_BYTES: Long = 256L * 1024L * 1024L
    const val UNINSTALL_RETENTION_WARNING: String =
        "App-managed models are stored inside app-specific storage (files/models) so QAZ needs no broad storage permissions. Uninstalling QAZ removes these downloaded weights unless you export a backup first."

    fun modelsDir(context: Context): File {
        val base = context.getExternalFilesDir(MODELS_DIR_NAME) ?: File(context.filesDir, MODELS_DIR_NAME)
        if (!base.exists()) base.mkdirs()
        return base
    }

    fun usesExternalAppDir(context: Context): Boolean =
        context.getExternalFilesDir(MODELS_DIR_NAME) != null

    fun quarantineDir(context: Context): File {
        val q = File(modelsDir(context), ".quarantine")
        if (!q.exists()) q.mkdirs()
        return q
    }

    fun safeModelFilename(filename: String): String {
        val clean = filename.trim()
        require(clean.isNotEmpty()) { "Empty model filename." }
        require(!clean.contains("..") && !clean.contains("/") && !clean.contains("\\")) {
            "Path traversal not allowed in model filename: $filename"
        }
        require(!QazUntrustedInputGuard.isProhibitedDynamicCodeFile(clean)) {
            "Dynamic executable files (.so/.dex/.jar/.apk) are strictly blocked from model storage: $filename"
        }
        return clean.replace(Regex("[^A-Za-z0-9._-]"), "_")
    }

    fun tempDownloadFile(context: Context, modelId: String): File {
        val safeId = modelId.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "starter_model" }
        val candidate = File(modelsDir(context), "$safeId.download.part")
        requireCanonicalChild(modelsDir(context), candidate)
        return candidate
    }

    fun canonicalModelFile(context: Context, filename: String): File {
        val safe = safeModelFilename(filename)
        val candidate = File(modelsDir(context), safe)
        requireCanonicalChild(modelsDir(context), candidate)
        return candidate
    }

    fun isInsideModelsDir(context: Context, file: File): Boolean {
        val root = modelsDir(context).canonicalFile
        val canon = file.canonicalFile
        return canon.path.startsWith(root.path + File.separator)
    }

    fun availableFreeBytes(dir: File): Long {
        if (!dir.exists()) dir.mkdirs()
        return runCatching { StatFs(dir.absolutePath).availableBytes }
            .getOrDefault(0L)
            .let { if (it > 0L) it else dir.usableSpace.coerceAtLeast(0L) }
    }

    fun checkStorageForModel(
        context: Context,
        expectedModelBytes: Long,
        availableBytesOverride: Long? = null,
        reserveBytes: Long = SAFETY_RESERVE_BYTES,
    ): FoundryStorageCheck {
        val dir = modelsDir(context)
        val avail = availableBytesOverride ?: availableFreeBytes(dir)
        val modelBytes = expectedModelBytes.coerceAtLeast(0L)
        val totalReq = modelBytes + reserveBytes
        val ok = avail >= totalReq && modelBytes > 0L
        val summary = buildString {
            append("Disk: need ")
            append(OfflineModelInspector.formatSize(modelBytes))
            append(" + ")
            append(OfflineModelInspector.formatSize(reserveBytes))
            append(" reserve = ")
            append(OfflineModelInspector.formatSize(totalReq))
            append(" · ")
            append(OfflineModelInspector.formatSize(avail))
            append(" free")
        }
        val guidance = if (!ok) {
            val shortfall = (totalReq - avail).coerceAtLeast(0L)
            "Insufficient storage (${OfflineModelInspector.formatSize(shortfall)} short). Remove an unused model from AI Model Foundry / Model Registry or free device space before downloading."
        } else {
            null
        }
        return FoundryStorageCheck(
            modelsDirPath = dir.absolutePath,
            usesExternalFilesDir = usesExternalAppDir(context),
            requiredModelBytes = modelBytes,
            safetyReserveBytes = reserveBytes,
            totalRequiredBytes = totalReq,
            availableBytes = avail,
            hasEnoughSpace = ok,
            summary = summary,
            recoveryGuidance = guidance,
        )
    }

    /**
     * Atomically installs a verified temporary file to its canonical model path inside app-specific models dir.
     * Never installs if the source file contains a prohibited executable extension or escapes canonical bounds.
     */
    fun atomicInstallVerifiedFile(
        context: Context,
        verifiedTempFile: File,
        canonicalFilename: String,
    ): Result<File> = runCatching {
        val root = modelsDir(context)
        requireCanonicalChild(root, verifiedTempFile)
        require(verifiedTempFile.isFile && verifiedTempFile.length() > 0L) {
            "Verified source file is missing or empty."
        }
        val target = canonicalModelFile(context, canonicalFilename)
        if (target.exists() && target.canonicalFile != verifiedTempFile.canonicalFile) {
            target.delete()
        }
        if (verifiedTempFile.canonicalFile != target.canonicalFile) {
            if (!verifiedTempFile.renameTo(target)) {
                verifiedTempFile.inputStream().use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 65_536)
                        output.fd.sync()
                    }
                }
                verifiedTempFile.delete()
            }
        }
        requireCanonicalChild(root, target)
        target
    }

    /**
     * Quarantines or deletes failed/corrupt files so they can never be discovered or loaded as active models.
     */
    fun deleteOrQuarantineFailedFile(
        context: Context,
        file: File?,
        keepQuarantineSample: Boolean = false,
    ) {
        if (file == null || !file.exists()) return
        val root = modelsDir(context)
        if (runCatching { requireCanonicalChild(root, file) }.isFailure) return
        if (keepQuarantineSample) {
            val qFile = File(quarantineDir(context), "${file.name}.failed.${System.currentTimeMillis()}")
            if (!file.renameTo(qFile)) {
                file.delete()
            }
        } else {
            file.delete()
        }
    }

    /**
     * Removes only the model weight file managed inside app-specific storage without touching chats or workspaces.
     */
    fun deleteManagedModelFile(context: Context, filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        val target = File(filePath)
        if (!target.exists()) return false
        return if (isInsideModelsDir(context, target)) {
            runCatching { target.delete() }.getOrDefault(false)
        } else {
            false
        }
    }

    /**
     * Exports a verified local model file to a user-selected SAF CreateDocument URI.
     */
    fun exportModelToSafUri(
        context: Context,
        manifest: OfflineLlmManifest,
        destinationUri: Uri,
    ): Result<Long> = runCatching {
        val localPath = manifest.localStagedPath?.takeIf { it.isNotBlank() }
            ?: manifest.safUri.takeIf { it.startsWith("/") || it.startsWith("file://") }?.let { raw ->
                if (raw.startsWith("file://")) Uri.parse(raw).path else raw
            }
            ?: error("Only locally stored or staged model files can be exported.")
        val sourceFile = File(localPath)
        require(sourceFile.isFile && sourceFile.canRead()) {
            "Local model file missing on disk: ${sourceFile.name}"
        }
        require(!QazUntrustedInputGuard.isProhibitedDynamicCodeFile(sourceFile.name)) {
            "Refusing to export prohibited binary type."
        }
        var totalWritten = 0L
        context.contentResolver.openOutputStream(destinationUri, "w")?.use { out ->
            sourceFile.inputStream().use { input ->
                val buf = ByteArray(65_536)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    totalWritten += read
                }
                out.flush()
            }
        } ?: error("Unable to open SAF export destination URI.")
        totalWritten
    }

    private fun requireCanonicalChild(root: File, candidate: File) {
        val rootCanon = root.canonicalFile
        val candCanon = candidate.canonicalFile
        require(candCanon.path.startsWith(rootCanon.path + File.separator)) {
            "Path escapes app-specific models directory: ${candCanon.path}"
        }
    }
}
