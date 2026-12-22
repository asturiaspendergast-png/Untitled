package com.example.qaz.companion

import com.example.qaz.engines.QazUnifiedToolBroker
import com.example.qaz.engines.QazWorkspaceIdentityRegistry
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

data class QazContextCitation(
    val relativePath: String,
    val startLine: Int,
    val endLine: Int,
    val fileSha256: String,
    val score: Int,
    val redactedSnippet: String,
)

data class QazExcludedFileRecord(
    val relativePath: String,
    val reason: String,
)

data class QazWorkspaceContextBundle(
    val query: String,
    val workspaceRootPath: String,
    val citations: List<QazContextCitation>,
    val excludedFiles: List<QazExcludedFileRecord>,
    val totalCharsUsed: Int,
    val maxContextChars: Int,
    val redactionsApplied: Int,
    val promptSafeContextBlock: String,
)

data class QazUserMemoryEntry(
    val id: String,
    val workspaceKey: String,
    val note: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Wave 3/9 AI Context Governance — Workspace-Scoped Retrieval, Secret Exclusions,
 * Provenance Citations, Context Budgets, and User-Controlled Memory (AI-05 / Roadmap §4).
 *
 * Guarantees secret files (`.env*`, `*.key`, `*.pem`, `*.jks`, `*secret*`, `*credential*`)
 * are excluded before indexing and every retrieved snippet is scrubbed via [QazUnifiedToolBroker.redactSecrets].
 */
object QazWorkspaceContextRetrievalEngine {

    const val MAX_INDEXABLE_FILE_BYTES: Long = 128L * 1024L

    private val EXCLUDED_DIRS = setOf(
        ".git",
        ".gradle",
        "build",
        "node_modules",
        ".qaz_backups",
        ".qaz_trash",
        "__pycache__",
        ".idea",
    )

    private val BINARY_OR_WEIGHT_EXTENSIONS = setOf(
        "gguf", "ggml", "onnx", "tflite", "safetensors", "pte",
        "so", "dex", "jar", "apk", "aab", "zip", "tar", "gz",
        "png", "jpg", "jpeg", "webp", "gif", "ico",
        "wav", "mp3", "ogg", "flac", "m4a", "mp4", "pdf", "db", "db-wal", "db-shm",
    )

    private val SECRET_EXTENSIONS = setOf("pem", "key", "p12", "pfx", "jks", "keystore")

    private val memoryEntries = CopyOnWriteArrayList<QazUserMemoryEntry>()

    fun putUserMemory(workspaceKey: String, id: String, rawNote: String): QazUserMemoryEntry {
        val redacted = QazUnifiedToolBroker.redactSecrets(rawNote.trim().take(400))
        val entry = QazUserMemoryEntry(
            id = id.trim().ifBlank { "mem_${System.currentTimeMillis() % 100_000}" },
            workspaceKey = workspaceKey.trim().ifBlank { "default" },
            note = redacted,
        )
        memoryEntries.removeAll { it.id == entry.id && it.workspaceKey == entry.workspaceKey }
        memoryEntries.add(entry)
        return entry
    }

    fun listUserMemory(workspaceKey: String? = null): List<QazUserMemoryEntry> =
        if (workspaceKey.isNullOrBlank()) memoryEntries.toList()
        else memoryEntries.filter { it.workspaceKey == workspaceKey }

    fun removeUserMemory(id: String): Boolean = memoryEntries.removeAll { it.id == id }

    fun clearUserMemory(workspaceKey: String? = null) {
        if (workspaceKey.isNullOrBlank()) memoryEntries.clear()
        else memoryEntries.removeAll { it.workspaceKey == workspaceKey }
    }

    fun exclusionReasonFor(relativePath: String, fileSizeBytes: Long, ignorePatterns: Set<String> = emptySet()): String? {
        val normalized = relativePath.replace('\\', '/')
        val segments = normalized.split('/').filter { it.isNotBlank() }
        val fileName = segments.lastOrNull()?.lowercase().orEmpty()
        val ext = fileName.substringAfterLast('.', "")

        if (segments.any { it in EXCLUDED_DIRS }) return "EXCLUDED_DIR"
        if (fileName == ".env" || fileName.startsWith(".env.")) return "SECRET_ENV_FILE"
        if (fileName == "local.properties") return "LOCAL_PROPERTIES_EXCLUDED"
        if (ext in SECRET_EXTENSIONS) return "SECRET_KEY_MATERIAL"
        if (fileName.startsWith("id_rsa") || fileName.startsWith("id_ed25519")) return "SSH_PRIVATE_KEY"
        if (fileName.contains("secret") || fileName.contains("credential") || fileName.contains("token")) {
            return "SECRET_FILENAME_POLICY"
        }
        if (ext in BINARY_OR_WEIGHT_EXTENSIONS) return "BINARY_OR_MEDIA_ASSET"
        if (fileSizeBytes > MAX_INDEXABLE_FILE_BYTES) return "EXCEEDS_MAX_FILE_SIZE"
        if (ignorePatterns.any { pat -> pat.isNotBlank() && (normalized.contains(pat) || fileName == pat) }) {
            return "WORKSPACE_IGNORE_RULE"
        }
        return null
    }

    fun retrieveContext(
        workspaceRoot: File,
        query: String,
        maxContextChars: Int = 3600,
        maxCitations: Int = 6,
        workspaceMemoryKey: String? = null,
    ): QazWorkspaceContextBundle {
        val canonicalRoot = workspaceRoot.canonicalFile
        val ignoreFile = File(canonicalRoot, ".qazignore")
        val ignorePatterns = if (ignoreFile.isFile) {
            ignoreFile.readLines(Charsets.UTF_8)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .toSet()
        } else {
            emptySet()
        }

        val queryTerms = query.lowercase()
            .split(Regex("[^a-z0-9_]+"))
            .filter { it.length >= 2 }
            .distinct()

        val excluded = mutableListOf<QazExcludedFileRecord>()
        val candidates = mutableListOf<QazContextCitation>()
        var redactionCount = 0

        if (canonicalRoot.isDirectory) {
            canonicalRoot.walkTopDown()
                .onEnter { dir -> dir == canonicalRoot || dir.name !in EXCLUDED_DIRS }
                .filter { it.isFile }
                .sortedBy { it.path }
                .forEach { file ->
                    val rel = file.relativeTo(canonicalRoot).path.replace('\\', '/')
                    val excl = exclusionReasonFor(rel, file.length(), ignorePatterns)
                    if (excl != null) {
                        excluded += QazExcludedFileRecord(rel, excl)
                        return@forEach
                    }
                    val rawText = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return@forEach
                    if (rawText.indexOf('\u0000') >= 0) {
                        excluded += QazExcludedFileRecord(rel, "BINARY_NUL_DETECTED")
                        return@forEach
                    }
                    val lines = rawText.lines()
                    val fileHash = QazWorkspaceIdentityRegistry.sha256Hex(rawText)

                    // Score each line window (up to 12 lines around the strongest hit)
                    var bestLineIdx = -1
                    var bestScore = 0
                    val pathBonus = queryTerms.count { rel.lowercase().contains(it) } * 3

                    lines.forEachIndexed { idx, line ->
                        val lower = line.lowercase()
                        val hits = queryTerms.count { lower.contains(it) }
                        val lineScore = hits * 4 + if (hits > 0) pathBonus else 0
                        if (lineScore > bestScore) {
                            bestScore = lineScore
                            bestLineIdx = idx
                        }
                    }

                    if (bestScore == 0 && pathBonus > 0) {
                        bestScore = pathBonus
                        bestLineIdx = 0
                    }

                    if (bestScore > 0 && bestLineIdx >= 0) {
                        val startIdx = (bestLineIdx - 2).coerceAtLeast(0)
                        val endIdx = (bestLineIdx + 7).coerceAtMost(lines.lastIndex)
                        val rawSnippet = lines.subList(startIdx, endIdx + 1).joinToString("\n")
                        val scrubbed = QazUnifiedToolBroker.redactSecrets(rawSnippet)
                        if (scrubbed != rawSnippet) redactionCount++
                        candidates += QazContextCitation(
                            relativePath = rel,
                            startLine = startIdx + 1,
                            endLine = endIdx + 1,
                            fileSha256 = fileHash,
                            score = bestScore,
                            redactedSnippet = scrubbed,
                        )
                    }
                }
        }

        val ranked = candidates.sortedWith(
            compareByDescending<QazContextCitation> { it.score }.thenBy { it.relativePath },
        )

        val selected = mutableListOf<QazContextCitation>()
        val budget = maxContextChars.coerceIn(256, 24_000)
        val promptBlock = StringBuilder()

        val memories = if (!workspaceMemoryKey.isNullOrBlank()) listUserMemory(workspaceMemoryKey) else emptyList()
        if (memories.isNotEmpty()) {
            promptBlock.appendLine("# User-Controlled Workspace Memory")
            memories.forEach { m ->
                promptBlock.appendLine("- [${m.id}] ${m.note}")
            }
            promptBlock.appendLine()
        }

        for (item in ranked) {
            if (selected.size >= maxCitations) break
            val formatted = buildString {
                appendLine("### Citation: ${item.relativePath}:${item.startLine}-${item.endLine} (sha256=${item.fileSha256.take(12)})")
                appendLine(item.redactedSnippet)
                appendLine()
            }
            if (promptBlock.length + formatted.length > budget && selected.isNotEmpty()) break
            promptBlock.append(formatted.take((budget - promptBlock.length).coerceAtLeast(0)))
            selected += item
        }

        val finalBlock = QazUnifiedToolBroker.redactSecrets(promptBlock.toString().trimEnd())
        return QazWorkspaceContextBundle(
            query = query,
            workspaceRootPath = canonicalRoot.path,
            citations = selected,
            excludedFiles = excluded,
            totalCharsUsed = finalBlock.length,
            maxContextChars = budget,
            redactionsApplied = redactionCount,
            promptSafeContextBlock = finalBlock,
        )
    }
}
