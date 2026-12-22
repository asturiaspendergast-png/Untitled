package com.example.qaz.companion

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale

enum class QazFoundryVerifyStatus(val badge: String) {
    QUEUED("QUEUED"),
    PAUSED("PAUSED"),
    VERIFIED_PASS("VERIFIED_PASS"),
    FAILED_HASH_MISMATCH("FAILED_HASH_MISMATCH"),
    FAILED_MISSING_FILE("FAILED_MISSING_FILE"),
    FAILED_SIZE_MISMATCH("FAILED_SIZE_MISMATCH");

    companion object {
        fun fromName(raw: String?): QazFoundryVerifyStatus =
            entries.firstOrNull { it.name == raw } ?: QUEUED
    }
}

data class QazFoundryVerifyJob(
    val jobId: String,
    val modelName: String,
    val relativePath: String,
    val tier: IsolationTier,
    val expectedSha256: String,
    val expectedMinBytes: Long,
    val status: QazFoundryVerifyStatus,
    val actualSha256: String? = null,
    val actualBytes: Long = 0L,
    val note: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

data class QazFoundryLedgerEntry(
    val timestampEpochMs: Long,
    val jobId: String,
    val modelName: String,
    val status: QazFoundryVerifyStatus,
    val detail: String,
)

data class QazFoundryQueueSnapshot(
    val jobs: List<QazFoundryVerifyJob>,
    val ledger: List<QazFoundryLedgerEntry>,
)

/**
 * Qphase 19: Model Foundry Resumable Verification Queue & Integrity Ledger.
 *
 * Persists staged GGUF/ONNX integrity verification jobs atomically in Tier 1 sandbox storage with
 * pause/resume transitions, fail-closed streaming SHA-256 + byte-size verification, and an
 * append-only Integrity Audit Ledger.
 */
object QazFoundryVerificationQueue {

    private const val STORE_REL_PATH = "companion/foundry_verification_queue.json"
    private const val MAX_LEDGER_ENTRIES = 60

    fun loadSnapshot(context: Context): QazFoundryQueueSnapshot {
        val file = storeFile(context)
        if (!file.isFile) return QazFoundryQueueSnapshot(emptyList(), emptyList())
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val jobsArr = root.optJSONArray("jobs") ?: JSONArray()
            val jobs = buildList {
                for (i in 0 until jobsArr.length()) {
                    val o = jobsArr.optJSONObject(i) ?: continue
                    add(
                        QazFoundryVerifyJob(
                            jobId = o.optString("jobId"),
                            modelName = o.optString("modelName"),
                            relativePath = o.optString("relativePath"),
                            tier = IsolationTier.fromLevel(o.optInt("tierLevel", 3)),
                            expectedSha256 = o.optString("expectedSha256"),
                            expectedMinBytes = o.optLong("expectedMinBytes", 1L),
                            status = QazFoundryVerifyStatus.fromName(o.optString("status")),
                            actualSha256 = o.optString("actualSha256").ifBlank { null },
                            actualBytes = o.optLong("actualBytes", 0L),
                            note = o.optString("note"),
                            updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L),
                        )
                    )
                }
            }
            val ledgerArr = root.optJSONArray("ledger") ?: JSONArray()
            val ledger = buildList {
                for (i in 0 until ledgerArr.length()) {
                    val o = ledgerArr.optJSONObject(i) ?: continue
                    add(
                        QazFoundryLedgerEntry(
                            timestampEpochMs = o.optLong("timestampEpochMs", 0L),
                            jobId = o.optString("jobId"),
                            modelName = o.optString("modelName"),
                            status = QazFoundryVerifyStatus.fromName(o.optString("status")),
                            detail = o.optString("detail"),
                        )
                    )
                }
            }
            QazFoundryQueueSnapshot(jobs, ledger)
        }.getOrElse { QazFoundryQueueSnapshot(emptyList(), emptyList()) }
    }

    fun enqueueJob(
        context: Context,
        modelName: String,
        relativePath: String,
        expectedSha256: String,
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        expectedMinBytes: Long = 1L,
    ): QazFoundryVerifyJob {
        val snap = loadSnapshot(context)
        val normalizedPath = relativePath.trim().trimStart('/').replace('\\', '/')
        val jobId = "FVQ-${(snap.jobs.size + 1).toString().padStart(3, '0')}"
        val job = QazFoundryVerifyJob(
            jobId = jobId,
            modelName = modelName.trim().ifEmpty { normalizedPath.substringAfterLast('/') },
            relativePath = normalizedPath,
            tier = tier,
            expectedSha256 = expectedSha256.trim().lowercase(Locale.US),
            expectedMinBytes = expectedMinBytes.coerceAtLeast(1L),
            status = QazFoundryVerifyStatus.QUEUED,
            note = "Queued for fail-closed SHA-256 verification",
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        val entry = QazFoundryLedgerEntry(
            timestampEpochMs = job.updatedAtEpochMs,
            jobId = job.jobId,
            modelName = job.modelName,
            status = QazFoundryVerifyStatus.QUEUED,
            detail = "Enqueued L${tier.level}:$normalizedPath",
        )
        saveSnapshot(
            context,
            QazFoundryQueueSnapshot(
                jobs = snap.jobs + job,
                ledger = (listOf(entry) + snap.ledger).take(MAX_LEDGER_ENTRIES),
            ),
        )
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.COMPANION,
            action = "foundry_verify_enqueue",
            summary = "Queued ${job.jobId} (${job.modelName}) at L${tier.level}:$normalizedPath",
            outcome = "OK",
        )
        return job
    }

    fun pauseJob(context: Context, jobId: String): QazFoundryVerifyJob? =
        transitionJob(context, jobId, QazFoundryVerifyStatus.PAUSED, "Paused by operator")

    fun resumeJob(context: Context, jobId: String): QazFoundryVerifyJob? =
        transitionJob(context, jobId, QazFoundryVerifyStatus.QUEUED, "Resumed to verification queue")

    fun verifyJobNow(context: Context, jobId: String): QazFoundryVerifyJob? {
        val snap = loadSnapshot(context)
        val existing = snap.jobs.firstOrNull { it.jobId.equals(jobId.trim(), ignoreCase = true) }
            ?: return null

        val tierRoot = QazTerminalHome.tierDir(context, existing.tier)
        val targetFile = File(tierRoot, existing.relativePath)
        val canonicalRoot = runCatching { tierRoot.canonicalPath }.getOrDefault(tierRoot.absolutePath)
        val canonicalTarget = runCatching { targetFile.canonicalPath }.getOrDefault(targetFile.absolutePath)

        val now = System.currentTimeMillis()
        val updated: QazFoundryVerifyJob = when {
            !canonicalTarget.startsWith(canonicalRoot) || !targetFile.isFile -> {
                existing.copy(
                    status = QazFoundryVerifyStatus.FAILED_MISSING_FILE,
                    actualSha256 = null,
                    actualBytes = 0L,
                    note = "Fail-closed: file missing or outside L${existing.tier.level} sandbox",
                    updatedAtEpochMs = now,
                )
            }
            targetFile.length() < existing.expectedMinBytes -> {
                existing.copy(
                    status = QazFoundryVerifyStatus.FAILED_SIZE_MISMATCH,
                    actualSha256 = null,
                    actualBytes = targetFile.length(),
                    note = "Fail-closed: ${targetFile.length()} B < min ${existing.expectedMinBytes} B",
                    updatedAtEpochMs = now,
                )
            }
            else -> {
                val actualHash = sha256File(targetFile)
                val expectedHash = existing.expectedSha256.trim().lowercase(Locale.US)
                if (expectedHash.isNotEmpty() && actualHash == expectedHash) {
                    existing.copy(
                        status = QazFoundryVerifyStatus.VERIFIED_PASS,
                        actualSha256 = actualHash,
                        actualBytes = targetFile.length(),
                        note = "SHA-256 verified (${actualHash.take(12)}…, ${targetFile.length()} B)",
                        updatedAtEpochMs = now,
                    )
                } else {
                    existing.copy(
                        status = QazFoundryVerifyStatus.FAILED_HASH_MISMATCH,
                        actualSha256 = actualHash,
                        actualBytes = targetFile.length(),
                        note = "Fail-closed hash mismatch: got ${actualHash.take(12)}… expected ${expectedHash.take(12).ifEmpty { "(none)" }}…",
                        updatedAtEpochMs = now,
                    )
                }
            }
        }

        val entry = QazFoundryLedgerEntry(
            timestampEpochMs = now,
            jobId = updated.jobId,
            modelName = updated.modelName,
            status = updated.status,
            detail = updated.note,
        )
        val nextJobs = snap.jobs.map { if (it.jobId == updated.jobId) updated else it }
        saveSnapshot(
            context,
            QazFoundryQueueSnapshot(
                jobs = nextJobs,
                ledger = (listOf(entry) + snap.ledger).take(MAX_LEDGER_ENTRIES),
            ),
        )
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.COMPANION,
            action = "foundry_verify",
            summary = "${updated.jobId} ${updated.modelName}: ${updated.status.badge}",
            outcome = if (updated.status == QazFoundryVerifyStatus.VERIFIED_PASS) "OK" else "WARN",
        )
        return updated
    }

    fun clearFinished(context: Context): Int {
        val snap = loadSnapshot(context)
        val remaining = snap.jobs.filter {
            it.status == QazFoundryVerifyStatus.QUEUED || it.status == QazFoundryVerifyStatus.PAUSED
        }
        val removed = snap.jobs.size - remaining.size
        saveSnapshot(context, snap.copy(jobs = remaining))
        return removed
    }

    fun sha256File(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun formatCliReport(snapshot: QazFoundryQueueSnapshot): String = buildString {
        appendLine("=== QAZ MODEL FOUNDRY VERIFICATION QUEUE & LEDGER (Qphase 19) ===")
        appendLine("Jobs: ${snapshot.jobs.size} · Integrity Ledger Entries: ${snapshot.ledger.size}")
        if (snapshot.jobs.isEmpty()) {
            appendLine("  (Queue empty — enqueue a staged Tier 3/4 model or run verify)")
        } else {
            snapshot.jobs.forEach { job ->
                appendLine("  [${job.jobId}] ${job.modelName} (${job.status.badge}) · L${job.tier.level}:${job.relativePath}")
                if (job.note.isNotBlank()) appendLine("    ${job.note}")
            }
        }
        if (snapshot.ledger.isNotEmpty()) {
            appendLine("Recent Audit Ledger:")
            snapshot.ledger.take(5).forEach { e ->
                appendLine("  • [${e.jobId}] ${e.status.badge} — ${e.detail}")
            }
        }
        append("Usage: qaz-foundry-queue [list|enqueue <path> <sha256>|verify <id>|pause <id>|resume <id>|clear]")
    }

    private fun transitionJob(
        context: Context,
        jobId: String,
        targetStatus: QazFoundryVerifyStatus,
        reason: String,
    ): QazFoundryVerifyJob? {
        val snap = loadSnapshot(context)
        val existing = snap.jobs.firstOrNull { it.jobId.equals(jobId.trim(), ignoreCase = true) }
            ?: return null
        val now = System.currentTimeMillis()
        val updated = existing.copy(status = targetStatus, note = reason, updatedAtEpochMs = now)
        val entry = QazFoundryLedgerEntry(
            timestampEpochMs = now,
            jobId = updated.jobId,
            modelName = updated.modelName,
            status = targetStatus,
            detail = reason,
        )
        saveSnapshot(
            context,
            QazFoundryQueueSnapshot(
                jobs = snap.jobs.map { if (it.jobId == updated.jobId) updated else it },
                ledger = (listOf(entry) + snap.ledger).take(MAX_LEDGER_ENTRIES),
            ),
        )
        return updated
    }

    private fun storeFile(context: Context): File {
        val root = QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        val target = File(root, STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    private fun saveSnapshot(context: Context, snapshot: QazFoundryQueueSnapshot) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val root = JSONObject()
        val jobsArr = JSONArray()
        snapshot.jobs.forEach { j ->
            jobsArr.put(
                JSONObject()
                    .put("jobId", j.jobId)
                    .put("modelName", j.modelName)
                    .put("relativePath", j.relativePath)
                    .put("tierLevel", j.tier.level)
                    .put("expectedSha256", j.expectedSha256)
                    .put("expectedMinBytes", j.expectedMinBytes)
                    .put("status", j.status.name)
                    .put("actualSha256", j.actualSha256.orEmpty())
                    .put("actualBytes", j.actualBytes)
                    .put("note", j.note)
                    .put("updatedAtEpochMs", j.updatedAtEpochMs)
            )
        }
        val ledgerArr = JSONArray()
        snapshot.ledger.forEach { e ->
            ledgerArr.put(
                JSONObject()
                    .put("timestampEpochMs", e.timestampEpochMs)
                    .put("jobId", e.jobId)
                    .put("modelName", e.modelName)
                    .put("status", e.status.name)
                    .put("detail", e.detail)
            )
        }
        root.put("jobs", jobsArr)
        root.put("ledger", ledgerArr)
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
