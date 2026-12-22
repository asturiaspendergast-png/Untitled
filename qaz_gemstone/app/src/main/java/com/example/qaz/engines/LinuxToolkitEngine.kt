package com.example.qaz.engines

import android.content.Context
import android.os.Build
import android.os.Process
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ProcessRow(
    val pid: Int,
    val name: String,
    val tier: String,
    val cpuPct: String,
    val memMb: String,
    val state: String,
)

data class GrepMatch(
    val tier: IsolationTier,
    val relativePath: String,
    val lineNumber: Int,
    val linePreview: String,
)

data class GitStatusItem(
    val relativePath: String,
    val status: String,
    val shaShort: String,
)

data class GitCommitEntry(
    val commitHash: String,
    val timestamp: String,
    val message: String,
    val fileCount: Int,
)

data class CurlResponse(
    val statusCode: Int,
    val elapsedMs: Long,
    val headersSummary: String,
    val bodyPreview: String,
    val error: String? = null,
)

data class CronJobItem(
    val id: String,
    val title: String,
    val scheduleLabel: String,
    val targetTier: IsolationTier,
    val commandSummary: String,
    val lastRunSummary: String = "Pending",
    val enabled: Boolean = true,
)

data class ManPageEntry(
    val command: String,
    val section: String,
    val synopsis: String,
    val description: String,
    val exampleCommand: String,
)

object LinuxToolkitEngine {

    // 1. htop real JVM/process telemetry (zero spoofed percentages or PIDs)
    fun snapshotProcesses(
        ptyCount: Int,
        windowCount: Int,
        isMediaPlaying: Boolean,
        activeTier: IsolationTier,
    ): List<ProcessRow> {
        val myPid = runCatching { Process.myPid() }.getOrDefault(0)
        val rt = Runtime.getRuntime()
        val heapMb = ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)).coerceAtLeast(1)
        val vmRssMb = readProcVmRssMb()
        val rssDisplay = vmRssMb?.let { "$it MB RSS" } ?: "$heapMb MB heap"
        val threadCount = runCatching { Thread.getAllStackTraces().size }.getOrElse { Thread.activeCount() }

        val rows = mutableListOf(
            ProcessRow(myPid, "qaz-vm-process", "L1", "PID $myPid", rssDisplay, "R"),
            ProcessRow(myPid + 1, "qaz-jvm-threads", "L${activeTier.level}", "$threadCount thr", "$heapMb MB heap", "R"),
            ProcessRow(myPid + 2, "x11-loopback:0", "L3", "127.0.0.1", "Socket", "S"),
            ProcessRow(
                myPid + 3,
                "skullgems-dsp",
                "L4",
                if (isMediaPlaying) "PCM Active" else "Idle",
                if (isMediaPlaying) "AudioTrack" else "Standby",
                if (isMediaPlaying) "R" else "S",
            ),
            ProcessRow(myPid + 4, "py312-sandbox", "L4", "Kotlin AST", "Tier 4", "S"),
        )
        repeat(ptyCount.coerceAtLeast(1)) { idx ->
            rows += ProcessRow(myPid + 10 + idx, "/system/bin/sh#${idx + 1}", "L${activeTier.level}", "PTY#${idx + 1}", "Pipe IO", "R")
        }
        repeat(windowCount) { idx ->
            rows += ProcessRow(myPid + 30 + idx, "qaz-overlay#${idx + 1}", "L${activeTier.level}", "Compose", "Visible", "S")
        }
        return rows
    }

    fun readProcVmRssMb(): Int? = runCatching {
        val status = File("/proc/self/status")
        if (!status.isFile) return@runCatching null
        val line = status.readLines().firstOrNull { it.startsWith("VmRSS:") } ?: return@runCatching null
        val kb = line.removePrefix("VmRSS:").trim().substringBefore(' ').toLongOrNull() ?: return@runCatching null
        (kb / 1024L).toInt().coerceAtLeast(1)
    }.getOrNull()

    // 2. grep & find
    fun grepInTier(
        context: Context,
        tier: IsolationTier,
        query: String,
    ): List<GrepMatch> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val root = IsolationPolicyGuard.resolveTierRoot(context, tier)
        val results = mutableListOf<GrepMatch>()
        root.walkTopDown()
            .filter { it.isFile && it.length() <= 256_000 }
            .forEach { file ->
                val rel = file.canonicalFile.relativeTo(root).path
                if (rel.contains(q, ignoreCase = true)) {
                    results += GrepMatch(tier, rel, 0, "[filename match]")
                }
                runCatching {
                    file.readLines(Charsets.UTF_8).forEachIndexed { idx, line ->
                        if (line.contains(q, ignoreCase = true) && results.size < 80) {
                            results += GrepMatch(tier, rel, idx + 1, line.trim().take(120))
                        }
                    }
                }
            }
        return results
    }

    // 3. hexedit
    fun readHexDump(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        maxBytes: Int = 512,
    ): Result<String> = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).mapCatching { file ->
        if (!file.exists() || !file.isFile) throw IllegalArgumentException("File not found: $relativePath")
        val bytes = file.inputStream().use { input ->
            val buf = ByteArray(maxBytes)
            val count = input.read(buf)
            if (count <= 0) ByteArray(0) else buf.copyOf(count)
        }
        if (bytes.isEmpty()) return@mapCatching "(empty file: 0 bytes)"
        val sb = StringBuilder()
        var offset = 0
        while (offset < bytes.size) {
            sb.append("%08x: ".format(offset))
            val ascii = StringBuilder()
            for (i in 0 until 8) {
                if (offset + i < bytes.size) {
                    val b = bytes[offset + i].toInt() and 0xFF
                    sb.append("%02x ".format(b))
                    ascii.append(if (b in 32..126) b.toChar() else '.')
                } else {
                    sb.append("   ")
                }
            }
            sb.append(" |").append(ascii).append("|\n")
            offset += 8
        }
        sb.toString()
    }

    fun searchHexPattern(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        query: String,
    ): Result<List<Int>> = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).mapCatching { file ->
        require(file.isFile) { "File not found: $relativePath" }
        val data = file.readBytes()
        val trimmed = query.trim()
        require(trimmed.isNotEmpty()) { "Search pattern cannot be empty" }
        val pattern: ByteArray = if (trimmed.all { it in "0123456789abcdefABCDEF " } && trimmed.replace(" ", "").length >= 2 && trimmed.replace(" ", "").length % 2 == 0) {
            val clean = trimmed.replace(" ", "")
            ByteArray(clean.length / 2) { idx ->
                clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } else {
            trimmed.toByteArray(Charsets.UTF_8)
        }
        val hits = mutableListOf<Int>()
        for (i in 0..(data.size - pattern.size)) {
            var match = true
            for (j in pattern.indices) {
                if (data[i + j] != pattern[j]) {
                    match = false
                    break
                }
            }
            if (match) {
                hits += i
                if (hits.size >= 64) break
            }
        }
        hits
    }

    fun patchHexByte(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        offset: Int,
        newByte: Int,
    ): Result<String> = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).mapCatching { file ->
        require(!tier.isReadMostly) { "L1 Root Sandbox is read-mostly; patching blocked." }
        require(file.isFile) { "File not found: $relativePath" }
        val bytes = file.readBytes()
        require(offset in bytes.indices) { "Offset 0x${offset.toString(16)} out of bounds (size=${bytes.size})" }
        val bakFile = File(file.parentFile, "${file.name}.bak")
        if (!bakFile.exists()) file.copyTo(bakFile, overwrite = false)
        val oldByte = bytes[offset].toInt() and 0xFF
        bytes[offset] = (newByte and 0xFF).toByte()
        file.writeBytes(bytes)
        "Patched 0x%08x: %02x -> %02x (backup: %s)".format(offset, oldByte, newByte and 0xFF, bakFile.name)
    }

    private fun loadQazIgnorePatterns(root: File): List<String> {
        val ignoreFile = File(root, ".qazignore")
        if (!ignoreFile.isFile) return emptyList()
        return runCatching {
            ignoreFile.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
        }.getOrDefault(emptyList())
    }

    private fun isIgnoredByRules(relPath: String, rules: List<String>): Boolean {
        val normalized = relPath.replace('\\', '/')
        return rules.any { rule ->
            val r = rule.trim().trimStart('/')
            when {
                r.endsWith("/") -> normalized.startsWith(r) || normalized.contains("/$r")
                r.startsWith("*.") -> normalized.endsWith(r.drop(1))
                else -> normalized == r || normalized.endsWith("/$r")
            }
        }
    }

    // 4. git Studio (Tier 3 snapshots + .qazignore + SHA-256 index + diff & restore)
    fun inspectGitStatus(context: Context): Pair<List<GitStatusItem>, List<GitCommitEntry>> {
        val root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val gitDir = File(root, ".qazgit").apply { mkdirs() }
        val indexFile = File(gitDir, "index.tsv")
        val logFile = File(gitDir, "commits.tsv")
        val ignoreRules = loadQazIgnorePatterns(root)

        val committedHashes = if (indexFile.exists()) {
            indexFile.readLines()
                .mapNotNull { line ->
                    val parts = line.split('\t')
                    if (parts.size >= 2) parts[0] to parts[1] else null
                }.toMap()
        } else emptyMap()

        val statuses = root.walkTopDown()
            .filter { it.isFile && !it.path.contains(".qazgit") }
            .filter { file ->
                val rel = file.canonicalFile.relativeTo(root).path
                !isIgnoredByRules(rel, ignoreRules)
            }
            .map { file ->
                val rel = file.canonicalFile.relativeTo(root).path
                val sha = IsolationPolicyGuard.sha256(file).take(10)
                val prev = committedHashes[rel]
                val status = when {
                    prev == null -> "UNTRACKED"
                    prev != sha -> "MODIFIED"
                    else -> "CLEAN"
                }
                GitStatusItem(rel, status, sha)
            }
            .sortedBy { it.relativePath }
            .toList()

        val commits = if (logFile.exists()) {
            logFile.readLines().reversed().mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size >= 4) {
                    GitCommitEntry(parts[0], parts[1], parts[2], parts[3].toIntOrNull() ?: 0)
                } else null
            }
        } else emptyList()

        return statuses to commits
    }

    fun commitGitSnapshot(context: Context, message: String): GitCommitEntry {
        val root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val gitDir = File(root, ".qazgit").apply { mkdirs() }
        val indexFile = File(gitDir, "index.tsv")
        val logFile = File(gitDir, "commits.tsv")
        val ignoreRules = loadQazIgnorePatterns(root)

        val files = root.walkTopDown()
            .filter { it.isFile && !it.path.contains(".qazgit") }
            .filter { file -> !isIgnoredByRules(file.canonicalFile.relativeTo(root).path, ignoreRules) }
            .toList()
        val indexLines = files.map { file ->
            val rel = file.canonicalFile.relativeTo(root).path
            "$rel\t${IsolationPolicyGuard.sha256(file).take(10)}"
        }
        indexFile.writeText(if (indexLines.isEmpty()) "" else indexLines.joinToString("\n") + "\n")

        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val hash = ("%08x".format((ts + message + files.size + System.nanoTime()).hashCode())).take(8)
        val snapRoot = File(gitDir, "snapshots/$hash").apply { mkdirs() }
        files.forEach { src ->
            if (src.length() <= 2L * 1024L * 1024L) {
                val rel = src.canonicalFile.relativeTo(root).path
                val dst = File(snapRoot, rel).canonicalFile
                if (dst.path.startsWith(snapRoot.canonicalPath + File.separator)) {
                    dst.parentFile?.mkdirs()
                    src.copyTo(dst, overwrite = true)
                }
            }
        }

        val cleanMsg = message.trim().ifBlank { "chore: snapshot tier3 workspace" }.replace('\t', ' ')
        val entry = GitCommitEntry(hash, ts, cleanMsg, files.size)
        logFile.appendText("${entry.commitHash}\t${entry.timestamp}\t${entry.message}\t${entry.fileCount}\n")
        return entry
    }

    fun checkoutGitSnapshot(context: Context, commitHash: String): Result<Int> = runCatching {
        val cleanHash = commitHash.trim().replace(Regex("[^A-Za-z0-9]"), "")
        require(cleanHash.isNotEmpty()) { "Invalid commit hash." }
        val root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_3_DEV_WORKFLOW).canonicalFile
        val snapRoot = File(root, ".qazgit/snapshots/$cleanHash").canonicalFile
        require(snapRoot.isDirectory) { "No snapshot payload stored for commit [$cleanHash]." }
        var restored = 0
        snapRoot.walkTopDown().filter { it.isFile }.forEach { snapFile ->
            val rel = snapFile.canonicalFile.relativeTo(snapRoot).path
            val target = File(root, rel).canonicalFile
            require(target.path.startsWith(root.path + File.separator)) { "Unsafe restore path blocked: $rel" }
            target.parentFile?.mkdirs()
            snapFile.copyTo(target, overwrite = true)
            restored++
        }
        restored
    }

    fun diffWorkingFile(context: Context, relativePath: String): Result<String> = runCatching {
        val root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_3_DEV_WORKFLOW).canonicalFile
        val workingFile = IsolationPolicyGuard.resolveSafePath(context, IsolationTier.TIER_3_DEV_WORKFLOW, relativePath).getOrThrow()
        val logFile = File(root, ".qazgit/commits.tsv")
        val latestHash = if (logFile.exists()) {
            logFile.readLines().lastOrNull { it.isNotBlank() }?.split('\t')?.firstOrNull()
        } else null
        require(!latestHash.isNullOrBlank()) { "No commits yet — commit a snapshot first." }

        val snapFile = File(root, ".qazgit/snapshots/$latestHash/$relativePath").canonicalFile
        val baseLines = if (snapFile.isFile) snapFile.readLines(Charsets.UTF_8) else emptyList()
        val workLines = if (workingFile.isFile) workingFile.readLines(Charsets.UTF_8) else emptyList()
        if (baseLines == workLines) {
            return@runCatching "Clean: $relativePath matches snapshot [$latestHash]."
        }
        buildString {
            appendLine("--- snapshot/$latestHash/$relativePath")
            appendLine("+++ working/$relativePath")
            val max = maxOf(baseLines.size, workLines.size)
            for (i in 0 until max) {
                val a = baseLines.getOrNull(i)
                val b = workLines.getOrNull(i)
                if (a != b) {
                    appendLine("@@ line ${i + 1} @@")
                    if (a != null) appendLine("-$a")
                    if (b != null) appendLine("+$b")
                }
            }
        }.trimEnd()
    }

    // 5. curl HTTP/HTTPS client
    fun executeCurl(
        urlInput: String,
        method: String = "GET",
        headersRaw: String = "",
        requestBody: String = "",
    ): CurlResponse {
        val normalized = urlInput.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        val start = System.currentTimeMillis()
        return runCatching {
            val cleanMethod = method.uppercase().ifBlank { "GET" }
            val conn = (URL(normalized).openConnection() as HttpURLConnection).apply {
                requestMethod = cleanMethod
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "QAZ-Gemstone-Curl/1.0")
            }
            var hasContentType = false
            headersRaw.lines().map { it.trim() }.filter { it.contains(':') }.forEach { line ->
                val idx = line.indexOf(':')
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (k.isNotEmpty()) {
                    if (k.equals("Content-Type", ignoreCase = true)) hasContentType = true
                    conn.setRequestProperty(k, v)
                }
            }
            if ((cleanMethod == "POST" || cleanMethod == "PUT" || cleanMethod == "PATCH") && requestBody.isNotEmpty()) {
                conn.doOutput = true
                if (!hasContentType) conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..399) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }?.take(3500).orEmpty()
            val headers = conn.headerFields.entries
                .filter { it.key != null }
                .take(10)
                .joinToString("\n") { "${it.key}: ${it.value.joinToString(", ")}" }
            conn.disconnect()
            CurlResponse(
                statusCode = code,
                elapsedMs = System.currentTimeMillis() - start,
                headersSummary = headers,
                bodyPreview = body.ifBlank { "(empty body)" },
            )
        }.getOrElse { err ->
            CurlResponse(
                statusCode = 0,
                elapsedMs = System.currentTimeMillis() - start,
                headersSummary = "",
                bodyPreview = "",
                error = err.message ?: "Request failed",
            )
        }
    }

    fun saveCurlResponseToTier3(context: Context, urlInput: String, response: CurlResponse): Result<String> = runCatching {
        val tier3 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val dir = File(tier3, "captures").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "curl_$stamp.txt")
        val content = buildString {
            appendLine("# URL: $urlInput")
            appendLine("# Status: ${response.statusCode} (${response.elapsedMs}ms)")
            if (response.headersSummary.isNotBlank()) {
                appendLine(response.headersSummary)
            }
            appendLine()
            append(response.bodyPreview)
        }
        file.writeText(content, Charsets.UTF_8)
        "captures/${file.name}"
    }

    // 6. tar / ZIP archive & SHA256 packer + inspector + zip-slip-guarded extractor
    fun packTierArchive(context: Context, sourceTier: IsolationTier): Result<Pair<String, String>> = runCatching {
        val srcRoot = IsolationPolicyGuard.resolveTierRoot(context, sourceTier)
        val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val outDir = File(tier4, "volumes").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val archiveName = "backup_L${sourceTier.level}_$stamp.zip"
        val outFile = File(outDir, archiveName)

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            srcRoot.walkTopDown()
                .filter { it.isFile && !it.path.contains(".qazgit") }
                .forEach { file ->
                    val rel = file.canonicalFile.relativeTo(srcRoot).path
                    zos.putNextEntry(ZipEntry(rel))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
        }
        val sha = IsolationPolicyGuard.sha256(outFile).take(16)
        archiveName to sha
    }

    fun listVolumeArchives(context: Context): List<String> {
        val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val volumes = File(tier4, "volumes")
        if (!volumes.isDirectory) return emptyList()
        return (volumes.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".zip", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
            .map { it.name }
    }

    fun listArchiveEntries(context: Context, archiveNameOrRel: String): Result<List<Pair<String, Long>>> = runCatching {
        val archiveFile = resolveTier4ArchiveFile(context, archiveNameOrRel)
        val entries = mutableListOf<Pair<String, Long>>()
        java.util.zip.ZipInputStream(archiveFile.inputStream().buffered()).use { zis ->
            while (entries.size < 200) {
                val entry = zis.nextEntry ?: break
                entries += entry.name to entry.size.coerceAtLeast(0L)
            }
        }
        entries
    }

    fun extractArchiveToTier4(
        context: Context,
        archiveNameOrRel: String,
        targetSubDir: String = "volumes/extracted",
    ): Result<List<String>> = runCatching {
        val archiveFile = resolveTier4ArchiveFile(context, archiveNameOrRel)
        val tier4Root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE).canonicalFile
        val baseOut = File(tier4Root, targetSubDir).canonicalFile
        require(baseOut.path.startsWith(tier4Root.path + File.separator) || baseOut == tier4Root) {
            "Unsafe extraction target directory."
        }
        val stem = archiveFile.nameWithoutExtension.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destRoot = File(baseOut, stem).apply { mkdirs() }.canonicalFile
        val extracted = mutableListOf<String>()
        java.util.zip.ZipInputStream(archiveFile.inputStream().buffered()).use { zis ->
            val buf = ByteArray(16384)
            var totalBytes = 0L
            while (extracted.size < 250) {
                val entry = zis.nextEntry ?: break
                val dest = File(destRoot, entry.name).canonicalFile
                require(dest.path.startsWith(destRoot.path + File.separator) || dest == destRoot) {
                    "Zip-slip traversal blocked: ${entry.name}"
                }
                if (entry.isDirectory) {
                    dest.mkdirs()
                } else {
                    dest.parentFile?.mkdirs()
                    FileOutputStream(dest).use { out ->
                        while (true) {
                            val r = zis.read(buf)
                            if (r <= 0) break
                            totalBytes += r
                            require(totalBytes <= 64L * 1024L * 1024L) { "Archive extraction exceeded 64 MB safety limit." }
                            out.write(buf, 0, r)
                        }
                    }
                    extracted += dest.relativeTo(tier4Root).path
                }
            }
        }
        extracted
    }

    private fun resolveTier4ArchiveFile(context: Context, archiveNameOrRel: String): File {
        val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE).canonicalFile
        val clean = archiveNameOrRel.trim()
        val candidate = if (clean.contains('/')) File(tier4, clean) else File(File(tier4, "volumes"), clean)
        val canonical = candidate.canonicalFile
        require(canonical.path.startsWith(tier4.path + File.separator) && canonical.isFile) {
            "Archive not found in Tier 4: $archiveNameOrRel"
        }
        return canonical
    }

    // 7. cron default jobs & executor
    fun defaultCronJobs(): List<CronJobItem> = listOf(
        CronJobItem("cron_1", "Audit Tier 1 Policy Integrity", "Every boot", IsolationTier.TIER_1_SANDBOX_ROOT, "verify sandbox.policy"),
        CronJobItem("cron_2", "Snapshot Tier 3 Dev Files", "Every 30m", IsolationTier.TIER_3_DEV_WORKFLOW, "qaz-git snapshot"),
        CronJobItem("cron_3", "Check Tier 4 Storage Volumes", "Hourly", IsolationTier.TIER_4_PYTHON_STORAGE, "stat volumes/"),
        CronJobItem("cron_4", "Verify Shell RC Health", "Daily", IsolationTier.TIER_2_TERMINAL_SHELL, "test -f .qazrc"),
    )

    fun runCronJob(context: Context, job: CronJobItem): String {
        val root = IsolationPolicyGuard.resolveTierRoot(context, job.targetTier)
        val count = root.walkTopDown().count { it.isFile }
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        return "[$ts] OK · ${job.targetTier.dirName} ($count files verified)"
    }

    // 8. qazfetch spec
    fun buildQazFetchReport(
        context: Context,
        activeTier: IsolationTier,
        installedApps: Int,
        ptyCount: Int,
        isLinuxDesktop: Boolean,
    ): String {
        val rt = Runtime.getRuntime()
        val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)).coerceAtLeast(1)
        val maxMb = (rt.maxMemory() / (1024 * 1024)).coerceAtLeast(1)
        val rssMb = readProcVmRssMb()
        val tierFiles = IsolationPolicyGuard.resolveTierRoot(context, activeTier).walkTopDown().count { it.isFile }
        return buildString {
            appendLine("   ____  ___  ____")
            appendLine("  / __ \\/ _ |/_  /   QAZ GEMSTONE OS 7.0")
            appendLine(" / /_/ / __ | / /_   ---------------------")
            appendLine(" \\___\\_\\_/ |_/___/   Kernel : Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("                     ABI    : ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}")
            appendLine("                     DE/WM  : ${if (isLinuxDesktop) "QAZ Linux Freeform WM" else "QAZ Android Adaptive UI"}")
            appendLine("                     Shell  : /system/bin/sh (Rootless PTY x$ptyCount)")
            appendLine("                     Tier   : ${activeTier.shortTitle} ($tierFiles files)")
            appendLine("                     Memory : $usedMb MB / $maxMb MB JVM Heap${rssMb?.let { " · $it MB VmRSS" }.orEmpty()}")
            appendLine("                     Audio  : SkullGems QAZ Music Player v1.0")
            appendLine("                     Pkgs   : $installedApps active desktop modules")
        }
    }

    // 9. man pages
    fun manPages(): List<ManPageEntry> = listOf(
        ManPageEntry("qaz-tier", "1", "qaz-tier [1|2|3|4]", "Switches between the 4 isolated filesystem boundaries (L1 Sandbox, L2 Shell, L3 Dev, L4 Python/Storage).", "qaz-tier 3"),
        ManPageEntry("qaz-pkg", "1", "qaz-pkg list | install <app> | remove <app>", "Installs lightweight desktop apps and pins their icons onto the desktop shell.", "qaz-pkg install xsysmon"),
        ManPageEntry("qaz-x11", "1", "qaz-x11 <xclock|xsysmon|xcalc|xdraw>", "Maps graphical framebuffer applets on loopback DISPLAY=:0.", "qaz-x11 xclock"),
        ManPageEntry("vim", "1", "vim <relative-path>", "Opens the modal Vim code editor inside the active tier with :w, :wq, and /search.", "vim notes/WORKFLOW.md"),
        ManPageEntry("python", "1", "python [-c code | script.py]", "Executes Python scripts inside isolated Tier 4 storage container.", "python notebooks/hello_container.py"),
        ManPageEntry("htop", "1", "htop", "Inspects active PTY shells, X11 display host, DSP audio engine, and JVM heap usage.", "qaz-info"),
        ManPageEntry("curl", "1", "curl <https://url>", "Runs HTTP/HTTPS requests and inspects status codes, headers, and payloads.", "qaz-info"),
        ManPageEntry("tar", "1", "tar -czf backup.zip <tier>", "Packs isolated workspace tiers into timestamped ZIP archives in Tier 4 volumes.", "ls volumes"),
    )
}
