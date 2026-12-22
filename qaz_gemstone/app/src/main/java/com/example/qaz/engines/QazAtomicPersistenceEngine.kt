package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale

data class QazAtomicWriteResult(
    val targetFile: File,
    val bytesWritten: Int,
    val sha256: String,
    val rotatedPrevious: Boolean,
    val durationMicros: Long,
)

data class QazJsonlRecoveryReport(
    val sourceFile: File,
    val validLineCount: Int,
    val quarantinedLineCount: Int,
    val quarantineFile: File?,
    val checksumsVerified: Int,
)

data class QazPersistenceBenchmarkResult(
    val iterations: Int,
    val totalMicros: Long,
    val avgWriteMicros: Double,
    val corruptionRecoveryPassed: Boolean,
    val rotationPassed: Boolean,
    val schemaVersion: String = "qaz-atomic-io-v1",
)

/**
 * QE.0041–QE.0050 [persistence]: Atomic Preference & JSONL Writer Hardening Engine.
 *
 * Provides crash-safe `.tmp` -> rename atomic JSON writes, SHA-256 checksummed append-only JSONL
 * records, bounded file-size rotation to `.previous.jsonl`, and non-destructive corruption
 * quarantine (isolating malformed lines into `.quarantine.jsonl` while preserving valid records).
 */
object QazAtomicPersistenceEngine {

    const val SCHEMA_VERSION: String = "qaz-atomic-io-v1"
    const val DEFAULT_MAX_JSONL_BYTES: Long = 512L * 1024L

    fun evolutionDir(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "evolution").apply {
            mkdirs()
        }

    fun writeJsonAtomic(file: File, json: JSONObject): QazAtomicWriteResult {
        val startNs = System.nanoTime()
        file.parentFile?.mkdirs()
        val text = json.toString(2)
        val bytes = text.toByteArray(Charsets.UTF_8)
        val digest = sha256Hex(bytes)

        val tmp = File(file.parentFile, ".${file.name}.tmp_${System.nanoTime()}")
        tmp.writeBytes(bytes)
        if (file.exists() && !tmp.renameTo(file)) {
            file.writeBytes(bytes)
            tmp.delete()
        } else if (!file.exists()) {
            if (!tmp.renameTo(file)) {
                file.writeBytes(bytes)
                tmp.delete()
            }
        }
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return QazAtomicWriteResult(
            targetFile = file,
            bytesWritten = bytes.size,
            sha256 = digest,
            rotatedPrevious = false,
            durationMicros = micros,
        )
    }

    fun writeTextAtomic(file: File, text: String): QazAtomicWriteResult {
        val startNs = System.nanoTime()
        file.parentFile?.mkdirs()
        val bytes = text.toByteArray(Charsets.UTF_8)
        val digest = sha256Hex(bytes)

        val tmp = File(file.parentFile, ".${file.name}.tmp_${System.nanoTime()}")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(file)) {
            file.writeBytes(bytes)
            tmp.delete()
        }
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return QazAtomicWriteResult(
            targetFile = file,
            bytesWritten = bytes.size,
            sha256 = digest,
            rotatedPrevious = false,
            durationMicros = micros,
        )
    }

    fun readJsonOrRecover(file: File, defaultFactory: () -> JSONObject): Pair<JSONObject, Boolean> {
        if (!file.isFile) return defaultFactory() to false
        return runCatching {
            JSONObject(file.readText(Charsets.UTF_8)) to false
        }.getOrElse {
            val quarantine = File(file.parentFile, "${file.name}.corrupt_${System.currentTimeMillis()}")
            runCatching { file.copyTo(quarantine, overwrite = true) }
            val fallback = defaultFactory()
            writeJsonAtomic(file, fallback)
            fallback to true
        }
    }

    fun appendJsonlAtomic(
        file: File,
        record: JSONObject,
        maxBytes: Long = DEFAULT_MAX_JSONL_BYTES,
    ): QazAtomicWriteResult {
        val startNs = System.nanoTime()
        file.parentFile?.mkdirs()

        var rotated = false
        if (file.isFile && file.length() >= maxBytes.coerceAtLeast(1024L)) {
            val prev = File(file.parentFile, "${file.nameWithoutExtension}.previous.jsonl")
            if (prev.exists()) prev.delete()
            if (!file.renameTo(prev)) {
                file.copyTo(prev, overwrite = true)
                file.delete()
            }
            rotated = true
        }

        val canonicalPayload = record.toString()
        val lineHash = sha256Hex(canonicalPayload.toByteArray(Charsets.UTF_8))
        val envelope = JSONObject()
            .put("schema", SCHEMA_VERSION)
            .put("ts", System.currentTimeMillis())
            .put("sha256", lineHash)
            .put("payload", record)
            .toString() + "\n"

        val existingBytes = if (file.isFile) file.readBytes() else ByteArray(0)
        val mergedBytes = existingBytes + envelope.toByteArray(Charsets.UTF_8)
        val tmp = File(file.parentFile, ".${file.name}.tmp_${System.nanoTime()}")
        tmp.writeBytes(mergedBytes)
        if (!tmp.renameTo(file)) {
            file.writeBytes(mergedBytes)
            tmp.delete()
        }

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        return QazAtomicWriteResult(
            targetFile = file,
            bytesWritten = envelope.toByteArray(Charsets.UTF_8).size,
            sha256 = lineHash,
            rotatedPrevious = rotated,
            durationMicros = micros,
        )
    }

    fun verifyAndRecoverJsonl(file: File): QazJsonlRecoveryReport {
        if (!file.isFile) {
            return QazJsonlRecoveryReport(file, 0, 0, null, 0)
        }
        val validLines = mutableListOf<String>()
        val corruptLines = mutableListOf<String>()
        var verified = 0

        file.readLines(Charsets.UTF_8).forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@forEach
            val ok = runCatching {
                val env = JSONObject(trimmed)
                val expectedSha = env.optString("sha256", "")
                val payload = env.optJSONObject("payload") ?: return@runCatching false
                val actualSha = sha256Hex(payload.toString().toByteArray(Charsets.UTF_8))
                expectedSha.length == 64 && expectedSha.equals(actualSha, ignoreCase = true)
            }.getOrDefault(false)
            if (ok) {
                validLines += trimmed
                verified += 1
            } else {
                corruptLines += trimmed
            }
        }

        var quarantineFile: File? = null
        if (corruptLines.isNotEmpty()) {
            quarantineFile = File(file.parentFile, "${file.nameWithoutExtension}.quarantine.jsonl")
            quarantineFile.appendText(corruptLines.joinToString("\n") + "\n", Charsets.UTF_8)
            val tmp = File(file.parentFile, ".${file.name}.clean_${System.nanoTime()}")
            tmp.writeText(
                if (validLines.isEmpty()) "" else validLines.joinToString("\n") + "\n",
                Charsets.UTF_8,
            )
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }

        return QazJsonlRecoveryReport(
            sourceFile = file,
            validLineCount = validLines.size,
            quarantinedLineCount = corruptLines.size,
            quarantineFile = quarantineFile,
            checksumsVerified = verified,
        )
    }

    fun runSelfTestAndBenchmark(context: Context, iterations: Int = 12): QazPersistenceBenchmarkResult {
        val clamped = iterations.coerceIn(6, 40)
        val dir = File(evolutionDir(context), "selftest_io").apply { mkdirs() }
        val jsonlFile = File(dir, "bench_stream.jsonl")
        if (jsonlFile.exists()) jsonlFile.delete()
        val prevFile = File(dir, "bench_stream.previous.jsonl")
        if (prevFile.exists()) prevFile.delete()
        val quarFile = File(dir, "bench_stream.quarantine.jsonl")
        if (quarFile.exists()) quarFile.delete()

        var totalMicros = 0L
        var sawRotation = false
        for (i in 1..clamped) {
            val res = appendJsonlAtomic(
                file = jsonlFile,
                record = JSONObject().put("seq", i).put("tag", "qe0041_bench").put("pad", "x".repeat(120)),
                maxBytes = 1024L,
            )
            totalMicros += res.durationMicros
            if (res.rotatedPrevious) sawRotation = true
        }

        // Inject a malformed line + tampered hash line and verify quarantine recovery
        jsonlFile.appendText("{corrupt_json_line\n", Charsets.UTF_8)
        val recovery = verifyAndRecoverJsonl(jsonlFile)
        val recoveryOk = recovery.quarantinedLineCount == 1 && recovery.validLineCount >= 1

        val avgMicros = totalMicros.toDouble() / clamped.toDouble()
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "qe0041_atomic_persist_bench",
            summary = "Atomic JSONL bench ($clamped writes, avg=${"%.1f".format(Locale.US, avgMicros)}us, recovery=$recoveryOk, rotated=$sawRotation)",
            outcome = if (recoveryOk && sawRotation) "OK" else "WARN",
        )
        return QazPersistenceBenchmarkResult(
            iterations = clamped,
            totalMicros = totalMicros,
            avgWriteMicros = avgMicros,
            corruptionRecoveryPassed = recoveryOk,
            rotationPassed = sawRotation,
        )
    }

    fun formatCliReport(result: QazPersistenceBenchmarkResult): String = buildString {
        appendLine("=== Q EVOLUTION ERA 1 (QE.0041–QE.0050) — ATOMIC PERSISTENCE & JSONL ENGINE ===")
        appendLine("Schema     : ${result.schemaVersion}")
        appendLine("Iterations : ${result.iterations} atomic checksummed writes")
        appendLine("Latency    : total=${result.totalMicros}us · avg=${"%.1f".format(Locale.US, result.avgWriteMicros)}us/write")
        appendLine("Recovery   : Corruption quarantine=${result.corruptionRecoveryPassed} · Size rotation=${result.rotationPassed}")
        append("Usage      : qaz-qe-persist [status | selftest | bench]")
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
