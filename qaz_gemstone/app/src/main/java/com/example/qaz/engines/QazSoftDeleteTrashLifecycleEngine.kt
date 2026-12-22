package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazQeTrashEntry(
    val entryId: String,
    val originalTier: IsolationTier,
    val originalRelativePath: String,
    val trashFileName: String,
    val sha256: String,
    val sizeBytes: Long,
    val deletedAtMs: Long,
    val expiresAtMs: Long,
)

data class QazQeTrashAuditReport(
    val softDeleteVerified: Boolean,
    val restoreIntegrityVerified: Boolean,
    val expiry14DayPurgeVerified: Boolean,
    val l1DeleteGuardVerified: Boolean,
    val activeTrashCount: Int,
    val retentionDays: Int,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = softDeleteVerified &&
            restoreIntegrityVerified &&
            expiry14DayPurgeVerified &&
            l1DeleteGuardVerified
}

/**
 * QE.0391–QE.0400 [trash_recovery]: 14-Day Soft-Delete Trash Lifecycle & Recovery Engine.
 *
 * Moves deleted files from writable tiers (`L2`–`L4`) into a contained `L3/.qaz_trash/` vault
 * with SHA-256 digests and an atomic Tier 1 manifest (`qe_trash_manifest.json`), enabling exact
 * 1-tap restore within 14 days and deterministic automatic expiry purging after 14 days.
 */
object QazSoftDeleteTrashLifecycleEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-trash-v1"
    const val RETENTION_DAYS: Int = 14
    const val RETENTION_MS: Long = RETENTION_DAYS.toLong() * 24L * 60L * 60L * 1000L
    private const val MANIFEST_FILE = "qe_trash_manifest.json"
    private const val TRASH_SUBDIR = ".qaz_trash"

    private fun manifestFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), MANIFEST_FILE)

    private fun trashDir(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), TRASH_SUBDIR).apply { mkdirs() }

    fun moveToTrash(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<QazQeTrashEntry> {
        if (tier == IsolationTier.TIER_1_SANDBOX_ROOT) {
            return Result.failure(SecurityException("Tier 1 (L1) system files cannot be moved to Trash"))
        }
        val check = QazCanonicalTierContainmentEngine.evaluatePath(context, tier, relativePath, recordAudit = true)
        if (!check.allowed) {
            return Result.failure(SecurityException(check.blockReason ?: "Unsafe Trash path rejected"))
        }
        val src = File(QazTerminalHome.tierDir(context, tier), relativePath)
        if (!src.isFile) {
            return Result.failure(IllegalArgumentException("File not found for Trash: $relativePath"))
        }

        val bytes = src.readBytes()
        val sha = QazAtomicPersistenceEngine.sha256Hex(bytes)
        val id = "trash_${System.nanoTime()}"
        val vaultName = "$id.blob"
        val vaultFile = File(trashDir(context), vaultName)
        vaultFile.writeBytes(bytes)
        src.delete()

        val entry = QazQeTrashEntry(
            entryId = id,
            originalTier = tier,
            originalRelativePath = relativePath,
            trashFileName = vaultName,
            sha256 = sha,
            sizeBytes = bytes.size.toLong(),
            deletedAtMs = nowMs,
            expiresAtMs = nowMs + RETENTION_MS,
        )
        val entries = loadManifest(context) + entry
        persistManifest(context, entries)
        return Result.success(entry)
    }

    fun restoreFromTrash(context: Context, entryId: String): Result<QazQeTrashEntry> {
        val entries = loadManifest(context)
        val targetEntry = entries.firstOrNull { it.entryId == entryId }
            ?: return Result.failure(IllegalArgumentException("Trash entry '$entryId' not found"))
        val vaultFile = File(trashDir(context), targetEntry.trashFileName)
        if (!vaultFile.isFile) {
            return Result.failure(IllegalStateException("Trash payload missing for '$entryId'"))
        }
        val bytes = vaultFile.readBytes()
        val actualSha = QazAtomicPersistenceEngine.sha256Hex(bytes)
        if (actualSha != targetEntry.sha256) {
            return Result.failure(SecurityException("Trash payload SHA-256 mismatch on restore"))
        }

        val dst = File(QazTerminalHome.tierDir(context, targetEntry.originalTier), targetEntry.originalRelativePath)
        dst.parentFile?.mkdirs()
        dst.writeBytes(bytes)
        vaultFile.delete()
        persistManifest(context, entries.filterNot { it.entryId == entryId })
        return Result.success(targetEntry)
    }

    fun purgeExpiredEntries(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        val entries = loadManifest(context)
        val (expired, active) = entries.partition { it.expiresAtMs <= nowMs }
        expired.forEach { e ->
            File(trashDir(context), e.trashFileName).delete()
        }
        if (expired.isNotEmpty()) {
            persistManifest(context, active)
        }
        return expired.size
    }

    fun loadManifest(context: Context): List<QazQeTrashEntry> {
        val (root, _) = QazAtomicPersistenceEngine.readJsonOrRecover(manifestFile(context)) {
            JSONObject().put("schema", SCHEMA_VERSION).put("entries", JSONArray())
        }
        val arr = root.optJSONArray("entries") ?: return emptyList()
        val out = mutableListOf<QazQeTrashEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val tier = runCatching { IsolationTier.valueOf(o.optString("originalTier")) }.getOrNull() ?: continue
            out += QazQeTrashEntry(
                entryId = o.optString("entryId"),
                originalTier = tier,
                originalRelativePath = o.optString("originalRelativePath"),
                trashFileName = o.optString("trashFileName"),
                sha256 = o.optString("sha256"),
                sizeBytes = o.optLong("sizeBytes", 0L),
                deletedAtMs = o.optLong("deletedAtMs", 0L),
                expiresAtMs = o.optLong("expiresAtMs", 0L),
            )
        }
        return out
    }

    fun runTrashLifecycleAudit(context: Context): QazQeTrashAuditReport {
        val startNs = System.nanoTime()
        val now = System.currentTimeMillis()
        val l3 = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)

        // 1. Soft-delete & restore with SHA-256 check
        val relA = "trash_probe/recoverable_doc.md"
        val payloadA = "# Recoverable QAZ Document\nTimestamp=$now\n"
        val fileA = File(l3, relA)
        QazAtomicPersistenceEngine.writeTextAtomic(fileA, payloadA)

        val trashedA = moveToTrash(context, IsolationTier.TIER_3_DEV_WORKFLOW, relA, nowMs = now).getOrNull()
        val softDeleteOk = trashedA != null && !fileA.exists() && File(trashDir(context), trashedA.trashFileName).isFile

        val restoredA = trashedA?.let { restoreFromTrash(context, it.entryId).isSuccess } == true
        val restoreOk = restoredA && fileA.isFile && fileA.readText(Charsets.UTF_8) == payloadA

        // 2. 14-day expiry purge drill (create entry backdated 15 days ago -> must purge cleanly)
        val relOld = "trash_probe/expired_15d_doc.md"
        val fileOld = File(l3, relOld)
        QazAtomicPersistenceEngine.writeTextAtomic(fileOld, "Expired payload\n")
        val fifteenDaysAgo = now - (15L * 24L * 60L * 60L * 1000L)
        val oldEntry = moveToTrash(context, IsolationTier.TIER_3_DEV_WORKFLOW, relOld, nowMs = fifteenDaysAgo).getOrNull()
        val purgedCount = purgeExpiredEntries(context, nowMs = now)
        val expiryOk = oldEntry != null &&
            purgedCount >= 1 &&
            loadManifest(context).none { it.entryId == oldEntry.entryId } &&
            !File(trashDir(context), oldEntry.trashFileName).exists()

        // 3. Tier 1 protection check
        val l1Blocked = moveToTrash(context, IsolationTier.TIER_1_SANDBOX_ROOT, "protected.json").isFailure

        val activeCount = loadManifest(context).size
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0391_trash_lifecycle_audit",
            summary = "Trash 14d audit: softDelete=$softDeleteOk, restore=$restoreOk, expiryPurge=$expiryOk, l1Guard=$l1Blocked",
            outcome = if (softDeleteOk && restoreOk && expiryOk && l1Blocked) "OK" else "WARN",
        )

        return QazQeTrashAuditReport(
            softDeleteVerified = softDeleteOk,
            restoreIntegrityVerified = restoreOk,
            expiry14DayPurgeVerified = expiryOk,
            l1DeleteGuardVerified = l1Blocked,
            activeTrashCount = activeCount,
            retentionDays = RETENTION_DAYS,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeTrashAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0391–QE.0400) — 14-DAY SOFT-DELETE TRASH LIFECYCLE ===")
        appendLine("Lifecycle  : SoftDelete=${report.softDeleteVerified} · RestoreSHA256=${report.restoreIntegrityVerified} · 14dExpiryPurge=${report.expiry14DayPurgeVerified}")
        appendLine("Guards     : L1DeleteBlock=${report.l1DeleteGuardVerified} · Retention=${report.retentionDays}d · ActiveItems=${report.activeTrashCount}")
        appendLine("Status     : ${if (report.allPassed) "PASS (TRASH LIFECYCLE VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-trash [audit | list | purge]")
    }

    private fun persistManifest(context: Context, entries: List<QazQeTrashEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("entryId", e.entryId)
                    .put("originalTier", e.originalTier.name)
                    .put("originalRelativePath", e.originalRelativePath)
                    .put("trashFileName", e.trashFileName)
                    .put("sha256", e.sha256)
                    .put("sizeBytes", e.sizeBytes)
                    .put("deletedAtMs", e.deletedAtMs)
                    .put("expiresAtMs", e.expiresAtMs),
            )
        }
        QazAtomicPersistenceEngine.writeJsonAtomic(
            manifestFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("retentionDays", RETENTION_DAYS)
                .put("entries", arr)
                .put("updatedAtMs", System.currentTimeMillis()),
        )
    }
}
