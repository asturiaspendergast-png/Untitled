package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazQeDualFileOpType(val id: String) {
    COPY("copy"),
    MOVE("move"),
    RENAME("rename"),
}

data class QazQeDualUndoEntry(
    val opId: String,
    val opType: QazQeDualFileOpType,
    val sourceTier: IsolationTier,
    val sourcePath: String,
    val destTier: IsolationTier,
    val destPath: String,
    val timestampMs: Long,
)

data class QazQeDualBatchAuditReport(
    val copyVerified: Boolean,
    val undoCopyVerified: Boolean,
    val moveAndUndoVerified: Boolean,
    val l1ProtectionVerified: Boolean,
    val traversalBlockedVerified: Boolean,
    val undoStackDepth: Int,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = copyVerified &&
            undoCopyVerified &&
            moveAndUndoVerified &&
            l1ProtectionVerified &&
            traversalBlockedVerified
}

/**
 * QE.0321–QE.0330 [dual_files]: DualFiles Dual-Pane Workflows, Batch Ops & Undo Stack Engine.
 *
 * Executes canonical-contained `COPY`, `MOVE`, and `RENAME` file operations across writable
 * tiers (`L2`–`L4`), blocks Tier 1 mutations and traversal attacks, and maintains an atomic
 * Tier 1 undo stack (`<= 32` entries) with deterministic 1-tap rollback.
 */
object QazDualFilesBatchUndoEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-dualops-v1"
    const val MAX_BATCH_ITEMS: Int = 64
    const val MAX_UNDO_DEPTH: Int = 32
    private const val UNDO_FILE = "qe_dualfiles_undo_stack.json"

    private fun undoFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), UNDO_FILE)

    fun executeOp(
        context: Context,
        opType: QazQeDualFileOpType,
        sourceTier: IsolationTier,
        sourceRelPath: String,
        destTier: IsolationTier,
        destRelPath: String,
    ): Result<QazQeDualUndoEntry> {
        if (sourceTier == IsolationTier.TIER_1_SANDBOX_ROOT || destTier == IsolationTier.TIER_1_SANDBOX_ROOT) {
            return Result.failure(SecurityException("DualFiles batch operations cannot mutate Tier 1 (L1) system root"))
        }
        val srcCheck = QazCanonicalTierContainmentEngine.evaluatePath(context, sourceTier, sourceRelPath, recordAudit = true)
        if (!srcCheck.allowed || srcCheck.canonicalPath == null) {
            return Result.failure(SecurityException(srcCheck.blockReason ?: "Source path containment violation"))
        }
        val dstCheck = QazCanonicalTierContainmentEngine.evaluatePath(context, destTier, destRelPath, recordAudit = true)
        if (!dstCheck.allowed || dstCheck.canonicalPath == null) {
            return Result.failure(SecurityException(dstCheck.blockReason ?: "Destination path containment violation"))
        }

        val srcFile = File(QazTerminalHome.tierDir(context, sourceTier), sourceRelPath)
        val dstFile = File(QazTerminalHome.tierDir(context, destTier), destRelPath)
        if (!srcFile.isFile) {
            return Result.failure(IllegalArgumentException("Source file does not exist: $sourceRelPath"))
        }
        dstFile.parentFile?.mkdirs()

        when (opType) {
            QazQeDualFileOpType.COPY -> srcFile.copyTo(dstFile, overwrite = true)
            QazQeDualFileOpType.MOVE, QazQeDualFileOpType.RENAME -> {
                if (!srcFile.renameTo(dstFile)) {
                    srcFile.copyTo(dstFile, overwrite = true)
                    srcFile.delete()
                }
            }
        }

        val entry = QazQeDualUndoEntry(
            opId = "op_${System.nanoTime()}",
            opType = opType,
            sourceTier = sourceTier,
            sourcePath = sourceRelPath,
            destTier = destTier,
            destPath = destRelPath,
            timestampMs = System.currentTimeMillis(),
        )
        val stack = loadUndoStack(context).takeLast(MAX_UNDO_DEPTH - 1) + entry
        persistUndoStack(context, stack)
        return Result.success(entry)
    }

    fun undoLastOperation(context: Context): Result<QazQeDualUndoEntry> {
        val stack = loadUndoStack(context)
        val last = stack.lastOrNull()
            ?: return Result.failure(IllegalStateException("Undo stack is empty"))

        val srcFile = File(QazTerminalHome.tierDir(context, last.sourceTier), last.sourcePath)
        val dstFile = File(QazTerminalHome.tierDir(context, last.destTier), last.destPath)

        when (last.opType) {
            QazQeDualFileOpType.COPY -> {
                if (dstFile.isFile) dstFile.delete()
            }
            QazQeDualFileOpType.MOVE, QazQeDualFileOpType.RENAME -> {
                if (dstFile.isFile) {
                    srcFile.parentFile?.mkdirs()
                    if (!dstFile.renameTo(srcFile)) {
                        dstFile.copyTo(srcFile, overwrite = true)
                        dstFile.delete()
                    }
                }
            }
        }

        persistUndoStack(context, stack.dropLast(1))
        return Result.success(last)
    }

    fun loadUndoStack(context: Context): List<QazQeDualUndoEntry> {
        val (root, _) = QazAtomicPersistenceEngine.readJsonOrRecover(undoFile(context)) {
            JSONObject().put("schema", SCHEMA_VERSION).put("entries", JSONArray())
        }
        val arr = root.optJSONArray("entries") ?: return emptyList()
        val out = mutableListOf<QazQeDualUndoEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val type = QazQeDualFileOpType.entries.firstOrNull { it.id == o.optString("opType") } ?: continue
            val sTier = runCatching { IsolationTier.valueOf(o.optString("sourceTier")) }.getOrNull() ?: continue
            val dTier = runCatching { IsolationTier.valueOf(o.optString("destTier")) }.getOrNull() ?: continue
            out += QazQeDualUndoEntry(
                opId = o.optString("opId", "op_$i"),
                opType = type,
                sourceTier = sTier,
                sourcePath = o.optString("sourcePath", ""),
                destTier = dTier,
                destPath = o.optString("destPath", ""),
                timestampMs = o.optLong("timestampMs", 0L),
            )
        }
        return out
    }

    fun runBatchAndUndoAudit(context: Context): QazQeDualBatchAuditReport {
        val startNs = System.nanoTime()
        val srcRel = "dualops_probe/source_note.txt"
        val copyRel = "dualops_probe/copied_note.txt"
        val movedRel = "dualops_probe/moved_note.txt"

        val srcFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), srcRel)
        QazAtomicPersistenceEngine.writeTextAtomic(srcFile, "QAZ DualFiles Probe Payload\n")
        val copyFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), copyRel)
        val movedFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), movedRel)
        if (copyFile.exists()) copyFile.delete()
        if (movedFile.exists()) movedFile.delete()

        // 1. Cross-tier L3 -> L4 COPY + Undo
        val copyRes = executeOp(
            context, QazQeDualFileOpType.COPY,
            IsolationTier.TIER_3_DEV_WORKFLOW, srcRel,
            IsolationTier.TIER_4_PYTHON_STORAGE, copyRel,
        )
        val copyOk = copyRes.isSuccess && copyFile.isFile
        val undoCopyOk = undoLastOperation(context).isSuccess && !copyFile.exists()

        // 2. Intra-tier L3 MOVE + Undo
        val moveRes = executeOp(
            context, QazQeDualFileOpType.MOVE,
            IsolationTier.TIER_3_DEV_WORKFLOW, srcRel,
            IsolationTier.TIER_3_DEV_WORKFLOW, movedRel,
        )
        val movedOk = moveRes.isSuccess && movedFile.isFile && !srcFile.exists()
        val undoMoveOk = undoLastOperation(context).isSuccess && srcFile.isFile && !movedFile.exists()
        val moveAndUndoOk = movedOk && undoMoveOk

        // 3. L1 mutation guard + traversal guard
        val l1Blocked = executeOp(
            context, QazQeDualFileOpType.COPY,
            IsolationTier.TIER_3_DEV_WORKFLOW, srcRel,
            IsolationTier.TIER_1_SANDBOX_ROOT, "evolution/illegal.txt",
        ).isFailure
        val traversalBlocked = executeOp(
            context, QazQeDualFileOpType.COPY,
            IsolationTier.TIER_3_DEV_WORKFLOW, srcRel,
            IsolationTier.TIER_3_DEV_WORKFLOW, "../../escape.txt",
        ).isFailure

        val depth = loadUndoStack(context).size
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0321_dualfiles_batch_audit",
            summary = "DualFiles batch/undo audit: copy=$copyOk, undoCopy=$undoCopyOk, moveUndo=$moveAndUndoOk, l1Guard=$l1Blocked",
            outcome = if (copyOk && undoCopyOk && moveAndUndoOk && l1Blocked && traversalBlocked) "OK" else "WARN",
        )

        return QazQeDualBatchAuditReport(
            copyVerified = copyOk,
            undoCopyVerified = undoCopyOk,
            moveAndUndoVerified = moveAndUndoOk,
            l1ProtectionVerified = l1Blocked,
            traversalBlockedVerified = traversalBlocked,
            undoStackDepth = depth,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeDualBatchAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0321–QE.0330) — DUALFILES BATCH & UNDO ENGINE ===")
        appendLine("Workflows  : CopyL3->L4=${report.copyVerified} · UndoCopy=${report.undoCopyVerified} · Move+Undo=${report.moveAndUndoVerified}")
        appendLine("Guards     : L1WriteBlock=${report.l1ProtectionVerified} · TraversalBlock=${report.traversalBlockedVerified} · UndoDepth=${report.undoStackDepth}/$MAX_UNDO_DEPTH")
        appendLine("Status     : ${if (report.allPassed) "PASS (DUALFILES VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-dualops [audit | stack | undo]")
    }

    private fun persistUndoStack(context: Context, stack: List<QazQeDualUndoEntry>) {
        val arr = JSONArray()
        stack.takeLast(MAX_UNDO_DEPTH).forEach { e ->
            arr.put(
                JSONObject()
                    .put("opId", e.opId)
                    .put("opType", e.opType.id)
                    .put("sourceTier", e.sourceTier.name)
                    .put("sourcePath", e.sourcePath)
                    .put("destTier", e.destTier.name)
                    .put("destPath", e.destPath)
                    .put("timestampMs", e.timestampMs),
            )
        }
        QazAtomicPersistenceEngine.writeJsonAtomic(
            undoFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("entries", arr)
                .put("updatedAtMs", System.currentTimeMillis()),
        )
    }
}
