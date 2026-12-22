package com.example.qaz.engines

import java.io.File

data class QazProposedPatch(
    val patchId: String,
    val relativePath: String,
    val rationale: String,
    val baseSha256: String?,
    val proposedContent: String,
    val unifiedDiff: String,
    val addedLines: Int,
    val removedLines: Int,
)

data class QazAppliedPatchReceipt(
    val patchId: String,
    val relativePath: String,
    val priorContent: String?,
    val priorSha256: String?,
    val appliedSha256: String,
    val backupFile: File?,
    val appliedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Wave 4 Workspace & Git Safety — Reviewable Patch Diff, Staged Approval & Atomic Undo Engine (ID-05).
 *
 * Ensures every IDE refactor, defensive remediation, or AI-proposed edit produces an inspectable
 * unified diff, verifies baseline SHA-256 against concurrent disk edits, applies atomically via
 * [QazWorkspaceIdentityRegistry.atomicSaveWithBackup], and supports verified 1-tap rollback.
 */
object QazPatchDiffAndUndoEngine {

    fun buildUnifiedDiff(
        relativePath: String,
        originalText: String,
        proposedText: String,
    ): Triple<String, Int, Int> {
        val normOld = originalText.removeSuffix("\n")
        val normNew = proposedText.removeSuffix("\n")
        val oldLines = if (normOld.isEmpty()) emptyList() else normOld.lines()
        val newLines = if (normNew.isEmpty()) emptyList() else normNew.lines()
        val maxLen = maxOf(oldLines.size, newLines.size)
        var added = 0
        var removed = 0
        val body = StringBuilder()
        body.appendLine("--- a/$relativePath")
        body.appendLine("+++ b/$relativePath")
        body.appendLine("@@ -1,${oldLines.size} +1,${newLines.size} @@")

        for (i in 0 until maxLen) {
            val oldLine = oldLines.getOrNull(i)
            val newLine = newLines.getOrNull(i)
            when {
                oldLine == newLine && oldLine != null -> body.appendLine(" $oldLine")
                else -> {
                    if (oldLine != null) {
                        body.appendLine("-$oldLine")
                        removed++
                    }
                    if (newLine != null) {
                        body.appendLine("+$newLine")
                        added++
                    }
                }
            }
        }
        return Triple(body.toString().trimEnd(), added, removed)
    }

    fun stagePatch(
        workspaceRoot: File,
        relativePath: String,
        proposedContent: String,
        rationale: String,
    ): Result<QazProposedPatch> = runCatching {
        val target = QazUnifiedToolBroker.resolveScopedFile(workspaceRoot, relativePath).getOrThrow()
        val existingText = if (target.isFile) target.readText(Charsets.UTF_8) else ""
        val baseHash = if (target.isFile) QazWorkspaceIdentityRegistry.sha256Hex(existingText) else null
        val (diff, added, removed) = buildUnifiedDiff(relativePath, existingText, proposedContent)
        QazProposedPatch(
            patchId = "patch_${QazWorkspaceIdentityRegistry.sha256Hex("$relativePath:$proposedContent").take(10)}",
            relativePath = relativePath,
            rationale = rationale,
            baseSha256 = baseHash,
            proposedContent = proposedContent,
            unifiedDiff = diff,
            addedLines = added,
            removedLines = removed,
        )
    }

    fun applyApprovedPatch(
        workspaceRoot: File,
        patch: QazProposedPatch,
        userApproved: Boolean,
    ): Result<QazAppliedPatchReceipt> = runCatching {
        require(userApproved) { "Refusing to apply patch ${patch.patchId} without explicit user approval." }
        val target = QazUnifiedToolBroker.resolveScopedFile(workspaceRoot, patch.relativePath).getOrThrow()
        val priorContent = if (target.isFile) target.readText(Charsets.UTF_8) else null
        val priorHash = priorContent?.let { QazWorkspaceIdentityRegistry.sha256Hex(it) }

        if (patch.baseSha256 != null && priorHash != null && !patch.baseSha256.equals(priorHash, ignoreCase = true)) {
            error("Patch conflict: ${patch.relativePath} changed on disk since diff preview was staged.")
        }

        val save = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
            workspaceRoot = workspaceRoot,
            relativePath = patch.relativePath,
            content = patch.proposedContent,
            expectedPriorSha256 = patch.baseSha256,
        ).getOrThrow()

        QazAppliedPatchReceipt(
            patchId = patch.patchId,
            relativePath = patch.relativePath,
            priorContent = priorContent,
            priorSha256 = priorHash,
            appliedSha256 = save.identity.sha256Hex.orEmpty(),
            backupFile = save.backupFile,
        )
    }

    fun undoAppliedPatch(
        workspaceRoot: File,
        receipt: QazAppliedPatchReceipt,
    ): Result<String> = runCatching {
        val target = QazUnifiedToolBroker.resolveScopedFile(workspaceRoot, receipt.relativePath).getOrThrow()
        if (receipt.priorContent == null) {
            if (target.exists()) target.delete()
            "Removed newly created file ${receipt.relativePath} (undo ${receipt.patchId})."
        } else {
            val save = QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                workspaceRoot = workspaceRoot,
                relativePath = receipt.relativePath,
                content = receipt.priorContent,
                expectedPriorSha256 = receipt.appliedSha256,
            ).getOrThrow()
            require(save.identity.sha256Hex.equals(receipt.priorSha256, ignoreCase = true)) {
                "Undo verification failed for ${receipt.relativePath}"
            }
            "Restored ${receipt.relativePath} to prior verified SHA-256 ${receipt.priorSha256?.take(12)}."
        }
    }
}
