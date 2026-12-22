package com.example.qaz.companion

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import com.example.qaz.core.QazCorruptJsonRecovery
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class StarterDownloadTransferStatus(val label: String) {
    PENDING("Queued"),
    RUNNING("Downloading"),
    PAUSED("Paused (waiting for network/Wi-Fi)"),
    SUCCESSFUL("Downloaded · Ready to Verify"),
    FAILED("Transfer Failed"),
    CANCELLED("Cancelled"),
    UNKNOWN("Checking Status"),
}

data class StarterDownloadJob(
    val downloadId: Long,
    val modelId: String,
    val displayName: String,
    val repository: String,
    val revision: String,
    val filename: String,
    val sourceUrl: String,
    val expectedSha256: String,
    val expectedBytes: Long,
    val tempFilePath: String,
    val allowMetered: Boolean,
    val licenseName: String,
    val licenseAcceptedAtMs: Long,
    val oneTimeNetworkAuthorizedAtMs: Long,
    val startedAtMs: Long,
    val lifecycleState: StarterInstallLifecycleState = StarterInstallLifecycleState.DOWNLOADING,
    val transferStatus: StarterDownloadTransferStatus = StarterDownloadTransferStatus.PENDING,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = expectedBytes,
    val reasonDetail: String? = null,
) {
    val progressFraction: Float
        get() {
            val denom = when {
                totalBytes > 0L -> totalBytes
                expectedBytes > 0L -> expectedBytes
                else -> return 0f
            }
            return (bytesDownloaded.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

data class DownloadEnqueueSpec(
    val url: String,
    val title: String,
    val description: String,
    val tempDestinationFile: File,
    val allowMetered: Boolean,
    val allowRoaming: Boolean = false,
)

data class DownloadQuerySnapshot(
    val downloadId: Long,
    val status: StarterDownloadTransferStatus,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val localUri: String? = null,
    val reasonDetail: String? = null,
)

/**
 * Abstraction over Android DownloadManager so unit & Robolectric tests can verify safe defaults,
 * cancellation, reattachment across process restart, and progress polling deterministically.
 */
interface StarterDownloadBackend {
    fun enqueue(context: Context, spec: DownloadEnqueueSpec): Result<Long>
    fun query(context: Context, downloadId: Long): DownloadQuerySnapshot?
    fun remove(context: Context, downloadId: Long): Int
}

object AndroidDownloadManagerBackend : StarterDownloadBackend {

    override fun enqueue(context: Context, spec: DownloadEnqueueSpec): Result<Long> = runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: error("Android DownloadManager service unavailable.")
        val uri = Uri.parse(spec.url)
        require(uri.scheme == "https") { "Only HTTPS downloads are allowed." }
        spec.tempDestinationFile.parentFile?.mkdirs()
        if (spec.tempDestinationFile.exists()) {
            spec.tempDestinationFile.delete()
        }

        val request = DownloadManager.Request(uri).apply {
            setTitle(spec.title)
            setDescription(spec.description)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setAllowedOverRoaming(spec.allowRoaming)
            setAllowedOverMetered(spec.allowMetered)
            setAllowedNetworkTypes(
                if (spec.allowMetered) {
                    DownloadManager.Request.NETWORK_WIFI or DownloadManager.Request.NETWORK_MOBILE
                } else {
                    DownloadManager.Request.NETWORK_WIFI
                },
            )
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                setVisibleInDownloadsUi(false)
            }
            val extModelsDir = context.getExternalFilesDir(StarterModelStorage.MODELS_DIR_NAME)
            if (extModelsDir != null &&
                spec.tempDestinationFile.parentFile?.canonicalFile == extModelsDir.canonicalFile
            ) {
                setDestinationInExternalFilesDir(
                    context,
                    StarterModelStorage.MODELS_DIR_NAME,
                    spec.tempDestinationFile.name,
                )
            } else {
                setDestinationUri(Uri.fromFile(spec.tempDestinationFile))
            }
        }
        dm.enqueue(request)
    }

    override fun query(context: Context, downloadId: Long): DownloadQuerySnapshot? {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
        val q = DownloadManager.Query().setFilterById(downloadId)
        return dm.query(q)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
            val localUriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)

            val rawStatus = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
            val downloaded = if (bytesIdx >= 0) cursor.getLong(bytesIdx).coerceAtLeast(0L) else 0L
            val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
            val reasonCode = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else 0
            val localUri = if (localUriIdx >= 0) cursor.getString(localUriIdx) else null

            val mappedStatus = when (rawStatus) {
                DownloadManager.STATUS_PENDING -> StarterDownloadTransferStatus.PENDING
                DownloadManager.STATUS_RUNNING -> StarterDownloadTransferStatus.RUNNING
                DownloadManager.STATUS_PAUSED -> StarterDownloadTransferStatus.PAUSED
                DownloadManager.STATUS_SUCCESSFUL -> StarterDownloadTransferStatus.SUCCESSFUL
                DownloadManager.STATUS_FAILED -> StarterDownloadTransferStatus.FAILED
                else -> StarterDownloadTransferStatus.UNKNOWN
            }
            val reasonText = when (mappedStatus) {
                StarterDownloadTransferStatus.PAUSED -> describePauseReason(reasonCode)
                StarterDownloadTransferStatus.FAILED -> describeFailureReason(reasonCode)
                else -> null
            }
            DownloadQuerySnapshot(
                downloadId = downloadId,
                status = mappedStatus,
                bytesDownloaded = downloaded,
                totalBytes = total,
                localUri = localUri,
                reasonDetail = reasonText,
            )
        }
    }

    override fun remove(context: Context, downloadId: Long): Int {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return 0
        return runCatching { dm.remove(downloadId) }.getOrDefault(0)
    }

    private fun describePauseReason(code: Int): String = when (code) {
        DownloadManager.PAUSED_WAITING_FOR_NETWORK -> "Waiting for network connection"
        DownloadManager.PAUSED_QUEUED_FOR_WIFI -> "Waiting for unmetered Wi-Fi (mobile data disabled)"
        DownloadManager.PAUSED_WAITING_TO_RETRY -> "Waiting to retry transfer"
        else -> "Paused ($code)"
    }

    private fun describeFailureReason(code: Int): String = when (code) {
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Insufficient storage space reported by DownloadManager"
        DownloadManager.ERROR_HTTP_DATA_ERROR -> "HTTP transport error during download"
        DownloadManager.ERROR_CANNOT_RESUME -> "Server did not allow resume"
        DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Too many HTTP redirects"
        DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Unexpected HTTP response code"
        else -> "DownloadManager error ($code)"
    }
}

/**
 * Coordinates DownloadManager enqueue, persistence across app restarts, live progress polling,
 * and clean user cancellation for starter GGUF models (Roadmap 074-079).
 */
object StarterModelDownloadCoordinator {

    @Volatile
    var backend: StarterDownloadBackend = AndroidDownloadManagerBackend

    fun stateFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "companion")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "starter_downloads.json")
    }

    fun loadJobs(context: Context): List<StarterDownloadJob> {
        val file = stateFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    jobFromJson(arr.optJSONObject(i) ?: continue)?.let { add(it) }
                }
            }
        }.getOrElse { err ->
            QazCorruptJsonRecovery.quarantineIfCorrupt(
                file = file,
                component = "StarterModelDownloadCoordinator",
                detail = "Corrupt starter_downloads.json quarantined: ${err.message}",
            )
            emptyList()
        }
    }

    fun saveJobs(context: Context, jobs: List<StarterDownloadJob>) {
        val arr = JSONArray()
        jobs.forEach { arr.put(jobToJson(it)) }
        OfflineModelInspector.atomicWriteText(stateFile(context), arr.toString(2))
    }

    fun upsertJob(context: Context, job: StarterDownloadJob): List<StarterDownloadJob> {
        val next = loadJobs(context).filterNot { it.modelId == job.modelId }.toMutableList()
        next.add(0, job)
        saveJobs(context, next)
        return next
    }

    fun removeJob(context: Context, modelId: String): List<StarterDownloadJob> {
        val next = loadJobs(context).filterNot { it.modelId == modelId }
        saveJobs(context, next)
        return next
    }

    fun enqueueModelDownload(
        context: Context,
        entry: StarterModelEntry,
        allowMetered: Boolean,
        licenseAcceptedAtMs: Long,
        oneTimeNetworkAuthorizedAtMs: Long,
    ): Result<StarterDownloadJob> = runCatching {
        require(entry.isDownloadEnabled) {
            entry.pinValidationReason ?: "Selected starter model is not pinned for download."
        }
        val url = entry.resolvedDownloadUrl
            ?: error("Starter catalog did not produce a verified HTTPS URL for ${entry.displayName}.")
        require(StarterModelCatalog.verifyUrlMatchesEntry(entry, url)) {
            "Rejected unapproved download URL."
        }
        val expectedBytes = entry.exactSizeBytes
            ?: error("Exact byte size missing for ${entry.displayName}.")
        val tempFile = StarterModelStorage.tempDownloadFile(context, entry.id)
        val spec = DownloadEnqueueSpec(
            url = url,
            title = "QAZ Model Foundry · ${entry.displayName}",
            description = "${entry.filename} (${OfflineModelInspector.formatSize(expectedBytes)})",
            tempDestinationFile = tempFile,
            allowMetered = allowMetered,
            allowRoaming = false,
        )
        val downloadId = backend.enqueue(context, spec).getOrThrow()
        val job = StarterDownloadJob(
            downloadId = downloadId,
            modelId = entry.id,
            displayName = entry.displayName,
            repository = entry.repository,
            revision = entry.revision,
            filename = entry.filename,
            sourceUrl = url,
            expectedSha256 = entry.sha256,
            expectedBytes = expectedBytes,
            tempFilePath = tempFile.absolutePath,
            allowMetered = allowMetered,
            licenseName = entry.license,
            licenseAcceptedAtMs = licenseAcceptedAtMs,
            oneTimeNetworkAuthorizedAtMs = oneTimeNetworkAuthorizedAtMs,
            startedAtMs = System.currentTimeMillis(),
            lifecycleState = StarterInstallLifecycleState.DOWNLOADING,
            transferStatus = StarterDownloadTransferStatus.PENDING,
            bytesDownloaded = 0L,
            totalBytes = expectedBytes,
            reasonDetail = if (allowMetered) "Wi-Fi + mobile data allowed for this download" else "Wi-Fi / unmetered default",
        )
        upsertJob(context, job)
        job
    }

    /**
     * Reattaches or updates all persisted DownloadManager jobs after process restart or periodic UI poll.
     */
    fun refreshJobsFromSystem(context: Context): List<StarterDownloadJob> {
        val current = loadJobs(context)
        if (current.isEmpty()) return emptyList()
        val updated = current.map { job ->
            if (job.lifecycleState == StarterInstallLifecycleState.VERIFYING ||
                job.lifecycleState == StarterInstallLifecycleState.INSTALLED ||
                job.lifecycleState == StarterInstallLifecycleState.ERROR
            ) {
                return@map job
            }
            val snap = backend.query(context, job.downloadId)
            if (snap == null) {
                val tempExists = File(job.tempFilePath).let { it.isFile && it.length() == job.expectedBytes }
                if (tempExists) {
                    job.copy(
                        transferStatus = StarterDownloadTransferStatus.SUCCESSFUL,
                        bytesDownloaded = job.expectedBytes,
                        totalBytes = job.expectedBytes,
                    )
                } else {
                    job.copy(
                        lifecycleState = StarterInstallLifecycleState.ERROR,
                        transferStatus = StarterDownloadTransferStatus.FAILED,
                        reasonDetail = "DownloadManager entry no longer exists. Tap Retry Download.",
                    )
                }
            } else {
                val nextTempPath = snap.localUri
                    ?.takeIf { it.startsWith("file://") }
                    ?.let { Uri.parse(it).path }
                    ?.takeIf { it.isNotBlank() && File(it).exists() }
                    ?: job.tempFilePath
                val nextLifecycle = when (snap.status) {
                    StarterDownloadTransferStatus.FAILED -> StarterInstallLifecycleState.ERROR
                    else -> StarterInstallLifecycleState.DOWNLOADING
                }
                job.copy(
                    tempFilePath = nextTempPath,
                    lifecycleState = nextLifecycle,
                    transferStatus = snap.status,
                    bytesDownloaded = snap.bytesDownloaded,
                    totalBytes = if (snap.totalBytes > 0L) snap.totalBytes else job.expectedBytes,
                    reasonDetail = snap.reasonDetail ?: job.reasonDetail,
                )
            }
        }
        saveJobs(context, updated)
        return updated
    }

    fun cancelDownload(context: Context, modelId: String): StarterDownloadJob? {
        val existing = loadJobs(context).firstOrNull { it.modelId == modelId }
        if (existing != null) {
            backend.remove(context, existing.downloadId)
            StarterModelStorage.deleteOrQuarantineFailedFile(context, File(existing.tempFilePath))
        } else {
            StarterModelStorage.deleteOrQuarantineFailedFile(
                context,
                StarterModelStorage.tempDownloadFile(context, modelId),
            )
        }
        removeJob(context, modelId)
        return existing
    }

    private fun jobToJson(job: StarterDownloadJob): JSONObject = JSONObject().apply {
        put("downloadId", job.downloadId)
        put("modelId", job.modelId)
        put("displayName", job.displayName)
        put("repository", job.repository)
        put("revision", job.revision)
        put("filename", job.filename)
        put("sourceUrl", job.sourceUrl)
        put("expectedSha256", job.expectedSha256)
        put("expectedBytes", job.expectedBytes)
        put("tempFilePath", job.tempFilePath)
        put("allowMetered", job.allowMetered)
        put("licenseName", job.licenseName)
        put("licenseAcceptedAtMs", job.licenseAcceptedAtMs)
        put("oneTimeNetworkAuthorizedAtMs", job.oneTimeNetworkAuthorizedAtMs)
        put("startedAtMs", job.startedAtMs)
        put("lifecycleState", job.lifecycleState.name)
        put("transferStatus", job.transferStatus.name)
        put("bytesDownloaded", job.bytesDownloaded)
        put("totalBytes", job.totalBytes)
        job.reasonDetail?.let { put("reasonDetail", it) }
    }

    private fun jobFromJson(obj: JSONObject): StarterDownloadJob? = runCatching {
        StarterDownloadJob(
            downloadId = obj.getLong("downloadId"),
            modelId = obj.getString("modelId"),
            displayName = obj.optString("displayName", obj.getString("modelId")),
            repository = obj.getString("repository"),
            revision = obj.getString("revision"),
            filename = obj.getString("filename"),
            sourceUrl = obj.getString("sourceUrl"),
            expectedSha256 = obj.getString("expectedSha256"),
            expectedBytes = obj.getLong("expectedBytes"),
            tempFilePath = obj.getString("tempFilePath"),
            allowMetered = obj.optBoolean("allowMetered", false),
            licenseName = obj.optString("licenseName", ""),
            licenseAcceptedAtMs = obj.optLong("licenseAcceptedAtMs", 0L),
            oneTimeNetworkAuthorizedAtMs = obj.optLong("oneTimeNetworkAuthorizedAtMs", 0L),
            startedAtMs = obj.optLong("startedAtMs", 0L),
            lifecycleState = StarterInstallLifecycleState.entries.firstOrNull {
                it.name == obj.optString("lifecycleState")
            } ?: StarterInstallLifecycleState.DOWNLOADING,
            transferStatus = StarterDownloadTransferStatus.entries.firstOrNull {
                it.name == obj.optString("transferStatus")
            } ?: StarterDownloadTransferStatus.UNKNOWN,
            bytesDownloaded = obj.optLong("bytesDownloaded", 0L),
            totalBytes = obj.optLong("totalBytes", obj.getLong("expectedBytes")),
            reasonDetail = obj.optString("reasonDetail").takeIf { it.isNotBlank() },
        )
    }.getOrNull()
}
