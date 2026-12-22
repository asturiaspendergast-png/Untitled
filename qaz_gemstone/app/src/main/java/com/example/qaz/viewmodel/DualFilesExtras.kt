package com.example.qaz.viewmodel

import android.content.Context
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import java.io.File
import java.util.zip.ZipInputStream

data class ZipArchiveReport(
    val entryCount: Int,
    val totalUncompressedBytes: Long,
    val entries: List<Pair<String, Long>>,
)

/**
 * Pure helper utilities for DualFiles:
 * - Safe filename sanitization before SAF export
 * - Read-only ZIP archive entry inspection
 * - Bounded container file duplication within writable isolation tiers
 */
object DualFilesExtras {

    private val UNSAFE_CHARS_REGEX = Regex("[/:*?\"<>|\\\\\\u0000-\\u001F]")

    fun sanitizeExportFilename(name: String): String {
        val cleaned = name.trim()
            .replace(UNSAFE_CHARS_REGEX, "_")
            .trimStart('.')
            .trim()
        return cleaned.ifEmpty { "exported_file" }
    }

    fun inspectZipEntries(file: File, maxEntries: Int = 40): Result<ZipArchiveReport> = runCatching {
        require(file.exists() && file.isFile) { "Archive file missing" }
        val collected = mutableListOf<Pair<String, Long>>()
        var count = 0
        var totalSize = 0L
        ZipInputStream(file.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                count += 1
                val sz = if (entry.size >= 0L) entry.size else 0L
                totalSize += sz
                if (collected.size < maxEntries) {
                    collected.add(entry.name to sz)
                }
                zis.closeEntry()
            }
        }
        ZipArchiveReport(
            entryCount = count,
            totalUncompressedBytes = totalSize,
            entries = collected,
        )
    }

    fun formatZipSummary(file: File): String {
        return inspectZipEntries(file).fold(
            onSuccess = { report ->
                buildString {
                    appendLine("ZIP Archive Inspector · ${report.entryCount} entries · ${report.totalUncompressedBytes} B uncompressed")
                    if (report.entries.isEmpty()) {
                        appendLine("(empty archive)")
                    } else {
                        report.entries.forEach { (name, sz) ->
                            appendLine("• $name ($sz B)")
                        }
                        if (report.entryCount > report.entries.size) {
                            appendLine("… and ${report.entryCount - report.entries.size} more")
                        }
                    }
                }.trimEnd()
            },
            onFailure = { err ->
                "Unable to inspect ZIP archive: ${err.message}"
            },
        )
    }

    fun duplicateContainerFile(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
    ): Result<String> = runCatching {
        require(!tier.isReadMostly) { "Read-mostly ${tier.shortTitle} blocks file duplication." }
        val src = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).getOrThrow()
        require(src.exists() && src.isFile) { "Source file does not exist: $relativePath" }
        val parent = src.parentFile ?: error("Missing parent directory")
        val name = src.name
        val dotIdx = name.lastIndexOf('.')
        val stem = if (dotIdx > 0) name.substring(0, dotIdx) else name
        val ext = if (dotIdx > 0) name.substring(dotIdx) else ""
        var candidate = File(parent, "${stem}_copy$ext")
        var idx = 2
        while (candidate.exists() && idx <= 99) {
            candidate = File(parent, "${stem}_copy_$idx$ext")
            idx++
        }
        require(!candidate.exists()) { "Too many duplicates of $name" }
        src.inputStream().use { inp ->
            candidate.outputStream().use { out -> inp.copyTo(out) }
        }
        val relParent = relativePath.substringBeforeLast('/', "")
        if (relParent.isEmpty()) candidate.name else "$relParent/${candidate.name}"
    }
}
