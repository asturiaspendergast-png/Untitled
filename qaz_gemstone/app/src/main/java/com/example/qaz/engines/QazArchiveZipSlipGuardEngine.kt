package com.example.qaz.engines

import android.content.Context
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class QazQeZipPreflightResult(
    val allowed: Boolean,
    val entryCount: Int,
    val totalCompressedBytes: Long,
    val totalUncompressedBytes: Long,
    val maxCompressionRatio: Double,
    val manifestSha256: String,
    val violations: List<String>,
)

data class QazQeZipGuardAuditReport(
    val cleanArchivePassed: Boolean,
    val zipSlipTraversalBlocked: Boolean,
    val dclExecutableBlocked: Boolean,
    val zipBombRatioBlocked: Boolean,
    val cleanManifestSha256: String,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = cleanArchivePassed &&
            zipSlipTraversalBlocked &&
            dclExecutableBlocked &&
            zipBombRatioBlocked &&
            cleanManifestSha256.length == 64
}

/**
 * QE.0341–QE.0350 [archive_guard]: ZIP/Archive Zip-Slip, Bomb-Ratio & Manifest Preflight Engine.
 *
 * Scans ZIP byte streams prior to extraction, rejecting Zip-Slip path traversals (`..`, absolute
 * roots, backslashes, NUL bytes), executable DCL payloads (`.so`, `.dex`, `.jar`, `.apk`), entry
 * count floods (`> 256`), uncompressed size overflows (`> 32 MB`), and decompression bomb ratios
 * (`> 100x`), while producing a deterministic SHA-256 entry manifest for safe archives.
 */
object QazArchiveZipSlipGuardEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-zipguard-v1"
    const val MAX_ENTRY_COUNT: Int = 256
    const val MAX_TOTAL_UNCOMPRESSED_BYTES: Long = 32L * 1024L * 1024L
    const val MAX_COMPRESSION_RATIO: Double = 100.0
    private const val AUDIT_FILE = "qe_archive_zipguard_audit.json"

    private val PROHIBITED_EXTENSIONS = setOf(".so", ".dex", ".jar", ".apk", ".oat", ".odex")

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun preflightZipBytes(zipBytes: ByteArray): QazQeZipPreflightResult {
        val violations = mutableListOf<String>()
        val manifestLines = mutableListOf<String>()
        var entryCount = 0
        var totalCompressed = 0L
        var totalUncompressed = 0L
        var maxRatio = 1.0

        val buf = ByteArray(4096)
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ENTRY_COUNT) {
                    violations += "Entry count exceeds cap ($MAX_ENTRY_COUNT)"
                    break
                }
                val name = entry.name
                val lower = name.lowercase(Locale.US)
                when {
                    name.isBlank() -> violations += "Blank ZIP entry name rejected"
                    name.contains('\u0000') -> violations += "NUL byte in ZIP entry '$name'"
                    name.startsWith("/") || name.startsWith("\\") -> violations += "Absolute path Zip-Slip rejected: '$name'"
                    name.contains("\\") -> violations += "Backslash Zip-Slip separator rejected: '$name'"
                    name.split('/').any { it == ".." } -> violations += "Parent traversal (..) Zip-Slip rejected: '$name'"
                    PROHIBITED_EXTENSIONS.any { lower.endsWith(it) } -> violations += "Prohibited DCL/executable entry rejected: '$name'"
                }

                var entryUncompressed = 0L
                val entryBytesOut = ByteArrayOutputStream()
                while (true) {
                    val read = zis.read(buf)
                    if (read <= 0) break
                    entryUncompressed += read.toLong()
                    totalUncompressed += read.toLong()
                    if (totalUncompressed > MAX_TOTAL_UNCOMPRESSED_BYTES) {
                        violations += "Uncompressed archive size exceeds ${MAX_TOTAL_UNCOMPRESSED_BYTES / (1024L * 1024L)}MB cap"
                        break
                    }
                    if (entryBytesOut.size() < 65_536) {
                        entryBytesOut.write(buf, 0, read)
                    }
                }

                val comp = entry.compressedSize.coerceAtLeast(1L)
                totalCompressed += comp
                val ratio = entryUncompressed.toDouble() / comp.toDouble()
                if (ratio > maxRatio) maxRatio = ratio
                if (entryUncompressed >= 4096L && ratio > MAX_COMPRESSION_RATIO) {
                    violations += "Decompression bomb ratio (${String.format(Locale.US, "%.1f", ratio)}x > ${MAX_COMPRESSION_RATIO}x) on '$name'"
                }

                val entryHash = QazAtomicPersistenceEngine.sha256Hex(entryBytesOut.toByteArray()).take(16)
                manifestLines += "$name|$entryUncompressed|$entryHash"

                zis.closeEntry()
                if (totalUncompressed > MAX_TOTAL_UNCOMPRESSED_BYTES) break
                entry = zis.nextEntry
            }
        }

        val manifestSha = QazAtomicPersistenceEngine.sha256Hex(
            manifestLines.sorted().joinToString("\n").toByteArray(Charsets.UTF_8),
        )
        return QazQeZipPreflightResult(
            allowed = violations.isEmpty() && entryCount >= 1,
            entryCount = entryCount,
            totalCompressedBytes = totalCompressed,
            totalUncompressedBytes = totalUncompressed,
            maxCompressionRatio = maxRatio,
            manifestSha256 = manifestSha,
            violations = violations,
        )
    }

    fun buildSyntheticZip(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            entries.forEach { (name, data) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    fun runArchiveGuardAudit(context: Context): QazQeZipGuardAuditReport {
        val startNs = System.nanoTime()

        // 1. Clean safe workspace archive
        val cleanZip = buildSyntheticZip(
            listOf(
                "notes/README.md" to "# QAZ Archive Probe\n".toByteArray(),
                "scripts/helper.py" to "def add(a, b): return a + b\n".toByteArray(),
            ),
        )
        val cleanRes = preflightZipBytes(cleanZip)
        val cleanOk = cleanRes.allowed && cleanRes.entryCount == 2

        // 2. Zip-Slip traversal attack
        val slipZip = buildSyntheticZip(listOf("../../etc/passwd" to "root:x:0:0".toByteArray()))
        val slipBlocked = !preflightZipBytes(slipZip).allowed

        // 3. Prohibited DCL payload (.dex)
        val dclZip = buildSyntheticZip(listOf("payload/classes.dex" to ByteArray(64) { 0x42 }))
        val dclBlocked = !preflightZipBytes(dclZip).allowed

        // 4. Zip-Bomb high compression ratio (256 KB of zeros compresses to ~300 bytes -> >800x ratio)
        val bombZip = buildSyntheticZip(listOf("bomb/zeros.txt" to ByteArray(256 * 1024) { '0'.code.toByte() }))
        val bombBlocked = !preflightZipBytes(bombZip).allowed

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("cleanArchivePassed", cleanOk)
                .put("zipSlipBlocked", slipBlocked)
                .put("dclBlocked", dclBlocked)
                .put("zipBombBlocked", bombBlocked)
                .put("cleanManifestSha256", cleanRes.manifestSha256)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0341_archive_zipguard_audit",
            summary = "Archive Guard audit: clean=$cleanOk, zipSlipBlocked=$slipBlocked, dclBlocked=$dclBlocked, bombBlocked=$bombBlocked",
            outcome = if (cleanOk && slipBlocked && dclBlocked && bombBlocked) "OK" else "WARN",
        )

        return QazQeZipGuardAuditReport(
            cleanArchivePassed = cleanOk,
            zipSlipTraversalBlocked = slipBlocked,
            dclExecutableBlocked = dclBlocked,
            zipBombRatioBlocked = bombBlocked,
            cleanManifestSha256 = cleanRes.manifestSha256,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeZipGuardAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 4 (QE.0341–QE.0350) — ARCHIVE ZIP-SLIP & BOMB GUARD ===")
        appendLine("Preflight  : CleanArchive=${report.cleanArchivePassed} (sha=${report.cleanManifestSha256.take(12)}…)")
        appendLine("Defenses   : ZipSlipBlocked=${report.zipSlipTraversalBlocked} · ZeroDCL(.dex)Blocked=${report.dclExecutableBlocked} · BombRatio(>100x)Blocked=${report.zipBombRatioBlocked}")
        appendLine("Status     : ${if (report.allPassed) "PASS (ARCHIVE GUARD VERIFIED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-zipguard [audit]")
    }
}
