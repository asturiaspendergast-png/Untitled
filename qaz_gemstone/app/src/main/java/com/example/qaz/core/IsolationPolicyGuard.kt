package com.example.qaz.core

import android.content.Context
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import java.io.File
import java.security.MessageDigest

enum class CrossTierOperation {
    COPY,
    MOVE,
    EXPORT_TO_SAF,
    IMPORT_MODEL,
    IMPORT_THEME,
    RESTORE_SNAPSHOT,
}

data class CrossTierDecision(
    val allowed: Boolean,
    val reason: String,
    val sourceCanonical: File? = null,
    val destinationCanonical: File? = null,
)

/**
 * Enforces filesystem isolation across QAZ GEMSTONE's 4 logical workspace tiers.
 * Tiers L1–L4 are app-level logical isolation boundaries and path policies—NOT separate
 * Android users or a hardware hypervisor (Roadmap 451-454).
 */
object IsolationPolicyGuard {

    const val APP_LEVEL_ISOLATION_DISCLOSURE: String =
        "QAZ Tiers L1–L4 provide app-level logical directory isolation and path policy enforcement inside Android's app sandbox—not separate Android OS users or a hardware hypervisor."

    private val encodedTraversalRegex = Regex("""%(?:2e|2f|5c|00|25)""", RegexOption.IGNORE_CASE)

    fun resolveTierRoot(context: Context, tier: IsolationTier): File {
        QazTerminalHome.prepare(context)
        return QazTerminalHome.tierDir(context, tier).canonicalFile
    }

    fun resolveSafePath(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
    ): Result<File> = runCatching {
        if (relativePath.contains('\u0000') || relativePath.any { it.code in 1..31 && it != '\t' }) {
            throw SecurityException("Control/NUL character blocked in path for ${tier.shortTitle}.")
        }
        if (relativePath.contains('\\')) {
            throw SecurityException("Backslash separator blocked in path for ${tier.shortTitle}: $relativePath")
        }
        if (encodedTraversalRegex.containsMatchIn(relativePath)) {
            throw SecurityException("Percent-encoded separator or traversal sequence blocked in ${tier.shortTitle}: $relativePath")
        }

        val root = resolveTierRoot(context, tier)
        val rootPath = root.canonicalPath
        val clean = relativePath.trim().trimStart('/')
        val candidate = if (clean.isEmpty() || clean == ".") root else File(root, clean)

        // Check nearest existing ancestor as well as final canonical target to catch symlink escapes even for new files
        var probe: File? = candidate
        while (probe != null && !probe.exists()) {
            probe = probe.parentFile
        }
        if (probe != null) {
            val ancestorCanonical = probe.canonicalPath
            if (ancestorCanonical != rootPath && !ancestorCanonical.startsWith(rootPath + File.separator)) {
                throw SecurityException("Symlink or ancestor escape blocked outside ${tier.shortTitle}: $relativePath")
            }
        }

        val canonical = candidate.canonicalFile
        val targetPath = canonical.path
        if (targetPath != rootPath && !targetPath.startsWith(rootPath + File.separator)) {
            throw SecurityException("Path traversal blocked outside ${tier.shortTitle}: $relativePath")
        }
        canonical
    }

    /**
     * Explicit allowlist cross-tier policy evaluator that FAILS CLOSED whenever any path,
     * symlink, boundary, or operation cannot be verified (Roadmap 452, 454).
     */
    fun evaluateCrossTierOperation(
        context: Context,
        sourceTier: IsolationTier?,
        sourceRelPath: String?,
        destinationTier: IsolationTier?,
        destinationRelPath: String?,
        operation: CrossTierOperation?,
        allowTier1Override: Boolean = false,
    ): CrossTierDecision {
        if (operation == null || sourceTier == null || sourceRelPath == null) {
            return CrossTierDecision(false, "Fail-closed: missing operation, source tier, or source path.")
        }
        val src = resolveSafePath(context, sourceTier, sourceRelPath).getOrElse { err ->
            return CrossTierDecision(false, "Fail-closed source blocked: ${err.message}")
        }
        if (operation == CrossTierOperation.EXPORT_TO_SAF) {
            if (sourceTier == IsolationTier.TIER_1_SANDBOX_ROOT && !allowTier1Override) {
                return CrossTierDecision(false, "Fail-closed: direct export from protected L1 Sandbox Root requires override.")
            }
            return CrossTierDecision(
                allowed = true,
                reason = "Allowed: ${sourceTier.shortTitle} -> user-selected SAF destination (explicit consent required).",
                sourceCanonical = src,
            )
        }
        if (destinationTier == null || destinationRelPath == null) {
            return CrossTierDecision(false, "Fail-closed: destination tier or path missing for $operation.")
        }
        val dst = resolveSafePath(context, destinationTier, destinationRelPath).getOrElse { err ->
            return CrossTierDecision(false, "Fail-closed destination blocked: ${err.message}")
        }
        if (destinationTier.isReadMostly && !allowTier1Override) {
            return CrossTierDecision(false, "Fail-closed: destination ${destinationTier.shortTitle} is read-mostly protected root.")
        }
        if (operation == CrossTierOperation.MOVE && sourceTier.isReadMostly && !allowTier1Override) {
            return CrossTierDecision(false, "Fail-closed: cannot move files out of protected ${sourceTier.shortTitle}.")
        }
        if (QazUntrustedInputGuard.isProhibitedDynamicCodeFile(dst.name)) {
            return CrossTierDecision(false, "Fail-closed: dynamic code binary extension blocked (${dst.name}).")
        }
        val allowedPair = when (operation) {
            CrossTierOperation.COPY, CrossTierOperation.MOVE ->
                destinationTier in setOf(
                    IsolationTier.TIER_2_TERMINAL_SHELL,
                    IsolationTier.TIER_3_DEV_WORKFLOW,
                    IsolationTier.TIER_4_PYTHON_STORAGE,
                ) || allowTier1Override
            CrossTierOperation.IMPORT_MODEL ->
                destinationTier == IsolationTier.TIER_4_PYTHON_STORAGE
            CrossTierOperation.IMPORT_THEME ->
                destinationTier in setOf(IsolationTier.TIER_3_DEV_WORKFLOW, IsolationTier.TIER_4_PYTHON_STORAGE)
            CrossTierOperation.RESTORE_SNAPSHOT ->
                destinationTier in setOf(
                    IsolationTier.TIER_2_TERMINAL_SHELL,
                    IsolationTier.TIER_3_DEV_WORKFLOW,
                    IsolationTier.TIER_4_PYTHON_STORAGE,
                )
            CrossTierOperation.EXPORT_TO_SAF -> true
        }
        return if (allowedPair) {
            CrossTierDecision(
                allowed = true,
                reason = "Allowed $operation: ${sourceTier.shortTitle} -> ${destinationTier.shortTitle}.",
                sourceCanonical = src,
                destinationCanonical = dst,
            )
        } else {
            CrossTierDecision(false, "Fail-closed: $operation from ${sourceTier.shortTitle} to ${destinationTier.shortTitle} is not on the allowlist.")
        }
    }

    fun listDirectory(
        context: Context,
        tier: IsolationTier,
        relativePath: String = "",
    ): Result<List<FileEntry>> = resolveSafePath(context, tier, relativePath).mapCatching { dir ->
        if (!dir.exists() || !dir.isDirectory) return@mapCatching emptyList()
        val root = resolveTierRoot(context, tier)
        (dir.listFiles() ?: emptyArray())
            .map { file ->
                val rel = file.canonicalFile.relativeTo(root).path
                FileEntry(
                    name = file.name,
                    pathOrUri = rel,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isFile) file.length() else null,
                    isSaf = false,
                    lastModifiedMs = file.lastModified(),
                )
            }
            .sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun readFileText(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
    ): Result<String> = resolveSafePath(context, tier, relativePath).mapCatching { file ->
        if (!file.exists() || !file.isFile) {
            throw IllegalArgumentException("File not found in ${tier.shortTitle}: $relativePath")
        }
        file.readText(Charsets.UTF_8)
    }

    fun writeFileText(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        content: String,
        allowTier1Override: Boolean = false,
    ): Result<File> = resolveSafePath(context, tier, relativePath).mapCatching { file ->
        if (tier.isReadMostly && !allowTier1Override) {
            throw SecurityException("Write denied: ${tier.shortTitle} is read-only sandbox root.")
        }
        if (QazUntrustedInputGuard.isProhibitedDynamicCodeFile(file.name)) {
            throw SecurityException("Write denied: dynamic executable files (${file.name}) are blocked in workspace storage.")
        }
        file.parentFile?.mkdirs()
        file.writeText(content, Charsets.UTF_8)
        file
    }

    fun createDirectory(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        allowTier1Override: Boolean = false,
    ): Result<File> = resolveSafePath(context, tier, relativePath).mapCatching { dir ->
        if (tier.isReadMostly && !allowTier1Override) {
            throw SecurityException("Mkdir denied: ${tier.shortTitle} is read-only sandbox root.")
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw IllegalStateException("Could not create directory: $relativePath")
        }
        dir
    }

    fun deleteEntry(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        allowTier1Override: Boolean = false,
    ): Result<Boolean> = resolveSafePath(context, tier, relativePath).mapCatching { target ->
        if (tier.isReadMostly && !allowTier1Override) {
            throw SecurityException("Delete denied: ${tier.shortTitle} is read-only sandbox root.")
        }
        val root = resolveTierRoot(context, tier)
        if (target == root) {
            throw SecurityException("Cannot delete tier root directory.")
        }
        target.deleteRecursively()
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
