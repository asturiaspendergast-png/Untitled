package com.example.qaz.engines

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.StatFs
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File

data class QazQeWalHealthReport(
    val dbFileName: String,
    val journalMode: String,
    val integrityCheckResult: String,
    val walCheckpointExecuted: Boolean,
    val vacuumCompacted: Boolean,
    val dbSizeBytesAfter: Long,
    val hostFreeBytes: Long,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = journalMode.equals("wal", ignoreCase = true) &&
            integrityCheckResult.equals("ok", ignoreCase = true) &&
            walCheckpointExecuted &&
            vacuumCompacted &&
            hostFreeBytes >= 0L
}

/**
 * QE.0311–QE.0320 [sparse_vfs]: SQLite WAL Sparse Container Compaction & Health Checks Engine.
 *
 * Operates a real SQLite WAL metadata container under Tier 4 (`L4/volumes/qe_sparse_vfs_health.db`),
 * verifies `PRAGMA journal_mode=WAL` and `PRAGMA integrity_check`, runs `PRAGMA wal_checkpoint(TRUNCATE)`
 * and `VACUUM` compaction, probes real host `StatFs` headroom, and persists an atomic health audit.
 */
object QazSparseWalHealthEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-wal-health-v1"
    const val DB_RELATIVE_PATH: String = "volumes/qe_sparse_vfs_health.db"
    private const val AUDIT_FILE = "qe_sparse_wal_health.json"

    private fun dbFile(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), DB_RELATIVE_PATH).apply {
            parentFile?.mkdirs()
        }

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun runWalCompactionAndHealthCheck(context: Context): QazQeWalHealthReport {
        val startNs = System.nanoTime()
        val file = dbFile(context)

        var journalMode = "unknown"
        var integrity = "error"
        var checkpointOk = false
        var vacuumOk = false

        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.rawQuery("PRAGMA journal_mode=WAL", null).use { c ->
                if (c.moveToFirst()) journalMode = c.getString(0).orEmpty()
            }
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS sparse_blocks (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "path TEXT NOT NULL, " +
                    "sha256 TEXT NOT NULL, " +
                    "size_bytes INTEGER NOT NULL, " +
                    "updated_ms INTEGER NOT NULL)",
            )
            // Seed and prune transient block row to exercise WAL write + compaction
            db.execSQL(
                "INSERT INTO sparse_blocks(path, sha256, size_bytes, updated_ms) VALUES(?, ?, ?, ?)",
                arrayOf<Any>("/sparse/health_probe.bin", QazAtomicPersistenceEngine.sha256Hex("probe".toByteArray()), 5, System.currentTimeMillis()),
            )
            db.execSQL("DELETE FROM sparse_blocks WHERE id NOT IN (SELECT id FROM sparse_blocks ORDER BY id DESC LIMIT 16)")

            db.rawQuery("PRAGMA integrity_check", null).use { c ->
                if (c.moveToFirst()) integrity = c.getString(0).orEmpty()
            }

            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { c ->
                if (c.moveToFirst()) {
                    val busy = c.getInt(0)
                    checkpointOk = busy == 0
                }
            }

            db.execSQL("VACUUM")
            vacuumOk = true
        } finally {
            db.close()
        }

        val sizeAfter = file.length().coerceAtLeast(0L)
        val freeBytes = runCatching {
            val stat = StatFs(file.parentFile!!.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("dbFile", file.name)
                .put("journalMode", journalMode)
                .put("integrityCheck", integrity)
                .put("walCheckpointExecuted", checkpointOk)
                .put("vacuumCompacted", vacuumOk)
                .put("dbSizeBytesAfter", sizeAfter)
                .put("hostFreeBytes", freeBytes)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0311_sparse_wal_health",
            summary = "SQLite WAL health: mode=$journalMode, integrity=$integrity, checkpoint=$checkpointOk, vacuum=$vacuumOk, size=${sizeAfter}B",
            outcome = if (integrity.equals("ok", true) && checkpointOk && vacuumOk) "OK" else "WARN",
        )

        return QazQeWalHealthReport(
            dbFileName = file.name,
            journalMode = journalMode,
            integrityCheckResult = integrity,
            walCheckpointExecuted = checkpointOk,
            vacuumCompacted = vacuumOk,
            dbSizeBytesAfter = sizeAfter,
            hostFreeBytes = freeBytes,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeWalHealthReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0311–QE.0320) — SQLITE WAL SPARSE HEALTH ===")
        appendLine("Container  : L4/volumes/${report.dbFileName} · Journal=${report.journalMode.uppercase()} · Integrity=${report.integrityCheckResult.uppercase()}")
        appendLine("Compaction : WAL Truncate Checkpoint=${report.walCheckpointExecuted} · VACUUM=${report.vacuumCompacted} · Size=${report.dbSizeBytesAfter}B")
        appendLine("Headroom   : HostAvailable=${report.hostFreeBytes / (1024L * 1024L)}MB · Status=${if (report.allPassed) "PASS" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-wal [audit | compact]")
    }
}
