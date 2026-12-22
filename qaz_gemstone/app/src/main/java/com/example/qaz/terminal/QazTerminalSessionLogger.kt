package com.example.qaz.terminal

import android.content.Context
import android.net.Uri
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import java.io.File
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class TerminalSessionLogMetadata(
    val sessionId: String,
    val logFileName: String,
    val localFilePath: String,
    val sizeBytes: Long,
    val lineCount: Int,
    val entryCount: Int,
    val lastModifiedMs: Long,
) {
    val fileName: String get() = logFileName
    val byteSize: Long get() = sizeBytes
}

data class TerminalLogExportResult(
    val success: Boolean,
    val sessionId: String,
    val exportedLocalFile: File,
    val exportedLocalFilePath: String,
    val tier3RelativePath: String,
    val exportedText: String,
    val lineCount: Int,
    val sizeBytes: Long,
    val message: String,
)

/**
 * Thread-safe terminal session logging utility that records input commands, control signals,
 * and output history to local files on disk and allows users to inspect, clear, and export session logs.
 */
object QazTerminalSessionLogger {
    private val fileLock = Any()
    private const val LOGS_DIR_NAME = "terminal_session_logs"
    private const val EXPORTS_SUBDIR_NAME = "exports"
    private const val MAX_LOG_FILE_BYTES = 512 * 1024L // 512 KB bounded rolling log per session

    private fun logsRootDir(context: Context): File =
        File(context.filesDir, LOGS_DIR_NAME).apply { mkdirs() }

    private fun exportsDir(context: Context): File =
        File(logsRootDir(context), EXPORTS_SUBDIR_NAME).apply { mkdirs() }

    fun sanitizeSessionId(sessionId: String): String =
        sessionId.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "default_session" }

    fun getSessionLogFile(context: Context, sessionId: String): File {
        val safeId = sanitizeSessionId(sessionId)
        return File(logsRootDir(context), "session_${safeId}.log")
    }

    private fun isoTimestamp(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(nowMs))
    }

    fun recordInput(
        context: Context,
        sessionId: String,
        tabTitle: String = "Shell",
        tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        command: String,
    ): File {
        val cleanedCmd = command.trimEnd('\r', '\n')
        val entry = "[${isoTimestamp()}] [INPUT] [${tier.shortTitle}] [$tabTitle] $ $cleanedCmd\n"
        return appendEntry(context, sessionId, tabTitle, tier, entry)
    }

    fun recordOutput(
        context: Context,
        sessionId: String,
        tabTitle: String = "Shell",
        tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        outputText: String,
    ): File {
        val stripped = AnsiTextParser.stripAnsi(outputText).replace("\r\n", "\n")
        val file = getSessionLogFile(context, sessionId)
        if (stripped.isBlank()) return file
        val ts = isoTimestamp()
        val formatted = buildString {
            stripped.lines().forEach { line ->
                if (line.isNotBlank()) {
                    appendLine("[$ts] [OUTPUT] [${tier.shortTitle}] $line")
                }
            }
        }
        return if (formatted.isNotEmpty()) {
            appendEntry(context, sessionId, tabTitle, tier, formatted)
        } else {
            file
        }
    }

    fun recordControlSignal(
        context: Context,
        sessionId: String,
        tabTitle: String = "Shell",
        tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        signalLabel: String,
    ): File {
        val entry = "[${isoTimestamp()}] [SIGNAL] [${tier.shortTitle}] [$tabTitle] $signalLabel\n"
        return appendEntry(context, sessionId, tabTitle, tier, entry)
    }

    private fun appendEntry(
        context: Context,
        sessionId: String,
        tabTitle: String,
        tier: IsolationTier,
        text: String,
    ): File {
        synchronized(fileLock) {
            val file = getSessionLogFile(context, sessionId)
            runCatching {
                if (!file.exists()) {
                    val header = buildString {
                        appendLine("# ================================================================")
                        appendLine("# QAZ GEMSTONE TERMINAL SESSION LOG")
                        appendLine("# Session ID : $sessionId")
                        appendLine("# Title      : $tabTitle")
                        appendLine("# Tier       : ${tier.shortTitle} (Level ${tier.level})")
                        appendLine("# Created    : ${isoTimestamp()}")
                        appendLine("# ================================================================")
                    }
                    file.writeText(header, StandardCharsets.UTF_8)
                } else if (file.length() > MAX_LOG_FILE_BYTES) {
                    val tail = file.readText(StandardCharsets.UTF_8).takeLast((MAX_LOG_FILE_BYTES / 2).toInt())
                    file.writeText("# [Rolled session log tail]\n$tail", StandardCharsets.UTF_8)
                }
                file.appendText(text, StandardCharsets.UTF_8)

                // Mirror live session log to Tier 3 VFS logs/sessions/
                val safeId = sanitizeSessionId(sessionId)
                IsolationPolicyGuard.writeFileText(
                    context = context,
                    tier = IsolationTier.TIER_3_DEV_WORKFLOW,
                    relativePath = "logs/sessions/session_${safeId}.log",
                    content = file.readText(StandardCharsets.UTF_8),
                )
            }
            return file
        }
    }

    fun readSessionLog(
        context: Context,
        sessionId: String,
        fallbackTranscript: String = "",
        maxChars: Int = 64_000,
    ): String {
        synchronized(fileLock) {
            val file = getSessionLogFile(context, sessionId)
            if (file.isFile) {
                val content = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrDefault("")
                if (content.isNotBlank()) return content.takeLast(maxChars)
            }
            return if (fallbackTranscript.isNotBlank()) {
                ("# QAZ Terminal Session Transcript Snapshot ($sessionId)\n" +
                    AnsiTextParser.stripAnsi(fallbackTranscript)).takeLast(maxChars)
            } else {
                ""
            }
        }
    }

    fun getSessionMetadata(
        context: Context,
        sessionId: String,
        tabTitle: String = "Shell",
        tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
    ): TerminalSessionLogMetadata {
        synchronized(fileLock) {
            val file = getSessionLogFile(context, sessionId)
            val exists = file.isFile
            val content = if (exists) runCatching { file.readText(StandardCharsets.UTF_8) }.getOrDefault("") else ""
            val lines = if (content.isBlank()) emptyList() else content.lines()
            val entryCount = lines.count { line ->
                line.contains("[INPUT]") || line.contains("[OUTPUT]") || line.contains("[SIGNAL]")
            }
            return TerminalSessionLogMetadata(
                sessionId = sessionId,
                logFileName = file.name,
                localFilePath = file.absolutePath,
                sizeBytes = if (exists) file.length() else 0L,
                lineCount = lines.size,
                entryCount = entryCount,
                lastModifiedMs = if (exists) file.lastModified() else 0L,
            )
        }
    }

    fun listSessionLogs(context: Context): List<TerminalSessionLogMetadata> {
        synchronized(fileLock) {
            val files = logsRootDir(context).listFiles { f -> f.isFile && f.name.endsWith(".log") } ?: emptyArray()
            return files.sortedByDescending { it.lastModified() }.map { file ->
                val sid = file.name.removePrefix("session_").removeSuffix(".log")
                val content = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrDefault("")
                val lines = if (content.isBlank()) emptyList() else content.lines()
                val entries = lines.count { line ->
                    line.contains("[INPUT]") || line.contains("[OUTPUT]") || line.contains("[SIGNAL]")
                }
                TerminalSessionLogMetadata(
                    sessionId = sid,
                    logFileName = file.name,
                    localFilePath = file.absolutePath,
                    sizeBytes = file.length(),
                    lineCount = lines.size,
                    entryCount = entries,
                    lastModifiedMs = file.lastModified(),
                )
            }
        }
    }

    fun clearSessionLog(
        context: Context,
        sessionId: String,
        tabTitle: String = "Shell",
        tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
    ) {
        synchronized(fileLock) {
            runCatching {
                val file = getSessionLogFile(context, sessionId)
                if (file.exists()) file.delete()
                val safeId = sanitizeSessionId(sessionId)
                IsolationPolicyGuard.resolveSafePath(
                    context = context,
                    tier = IsolationTier.TIER_3_DEV_WORKFLOW,
                    relativePath = "logs/sessions/session_${safeId}.log",
                ).getOrNull()?.takeIf { it.exists() }?.delete()
            }
        }
    }

    fun exportSessionLog(
        context: Context,
        sessionId: String,
        tabTitle: String = "Shell",
        tier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        fallbackTranscript: String = "",
        commandHistory: List<String> = emptyList(),
        targetSafUri: Uri? = null,
    ): TerminalLogExportResult {
        synchronized(fileLock) {
            val safeId = sanitizeSessionId(sessionId)
            val nowMs = System.currentTimeMillis()
            val body = readSessionLog(context, sessionId, fallbackTranscript)
            val exportContent = buildString {
                appendLine("# ================================================================")
                appendLine("# QAZ GEMSTONE TERMINAL SESSION EXPORT")
                appendLine("# Exported At : ${isoTimestamp(nowMs)}")
                appendLine("# Session ID  : $sessionId ($tabTitle · ${tier.shortTitle})")
                appendLine("# History Cmds: ${commandHistory.size}")
                appendLine("# ================================================================")
                if (commandHistory.isNotEmpty()) {
                    appendLine("# --- Command Input History ---")
                    commandHistory.forEachIndexed { idx, cmd ->
                        appendLine("# [${idx + 1}] $cmd")
                    }
                    appendLine("# -----------------------------")
                }
                appendLine(body)
            }

            val exportFileName = "terminal_session_${safeId}_${nowMs}.log"
            val exportedLocalFile = File(exportsDir(context), exportFileName)
            val tier3RelPath = "logs/$exportFileName"

            val outcome = runCatching {
                exportedLocalFile.writeText(exportContent, StandardCharsets.UTF_8)
                IsolationPolicyGuard.writeFileText(
                    context = context,
                    tier = IsolationTier.TIER_3_DEV_WORKFLOW,
                    relativePath = tier3RelPath,
                    content = exportContent,
                ).getOrThrow()

                if (targetSafUri != null) {
                    context.contentResolver.openOutputStream(targetSafUri)?.use { out ->
                        out.write(exportContent.toByteArray(StandardCharsets.UTF_8))
                        out.flush()
                    }
                }
            }

            return if (outcome.isSuccess) {
                TerminalLogExportResult(
                    success = true,
                    sessionId = sessionId,
                    exportedLocalFile = exportedLocalFile,
                    exportedLocalFilePath = exportedLocalFile.absolutePath,
                    tier3RelativePath = tier3RelPath,
                    exportedText = exportContent,
                    lineCount = exportContent.lines().size,
                    sizeBytes = exportedLocalFile.length(),
                    message = "Exported session log to Tier 3 ($tier3RelPath)",
                )
            } else {
                TerminalLogExportResult(
                    success = false,
                    sessionId = sessionId,
                    exportedLocalFile = exportedLocalFile,
                    exportedLocalFilePath = exportedLocalFile.absolutePath,
                    tier3RelativePath = tier3RelPath,
                    exportedText = exportContent,
                    lineCount = 0,
                    sizeBytes = 0L,
                    message = "Session log export failed: ${outcome.exceptionOrNull()?.message}",
                )
            }
        }
    }
}
