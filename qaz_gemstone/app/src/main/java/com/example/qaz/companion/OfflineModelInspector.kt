package com.example.qaz.companion

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.StatFs
import com.example.qaz.core.QazCorruptJsonRecovery
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazUntrustedInputGuard
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

data class ModelAccessCheckResult(
    val readable: Boolean,
    val sourceKind: String,
    val detail: String,
)

/**
 * Binary inspection, magic-byte sniffing, streaming GGUF KV parsing, multi-model registry,
 * SAF/staged URI verification, RAM headroom estimation, and loopback model discovery.
 */
object OfflineModelInspector {

    private const val GGUF_MAGIC_LE = 0x46554747 // "GGUF" LE
    private const val GGUF_MAGIC_BE = 0x47475546 // "GGUF" BE
    private const val STREAM_KV_BYTE_BUDGET = 12 * 1024 * 1024L
    private const val MAX_KV_SCAN = 512
    private const val MAX_REGISTRY_MODELS = 16
    private const val MAX_STAGE_BYTES = 512L * 1024L * 1024L
    private val quantRegex = Regex("(Q[2-8]_[0-9A-Z_]+|IQ[1-4]_[A-Z]+|FP?16|BF16|FP?32|INT4|INT8)", RegexOption.IGNORE_CASE)

    fun isOfflineModelFileName(name: String): Boolean {
        val fmt = OfflineModelFormat.fromFileName(name)
        return when (fmt) {
            OfflineModelFormat.GGUF,
            OfflineModelFormat.GGML,
            OfflineModelFormat.ONNX,
            OfflineModelFormat.TFLITE,
            OfflineModelFormat.TASK,
            OfflineModelFormat.LITERTLM,
            OfflineModelFormat.SAFETENSORS,
            OfflineModelFormat.PTE, -> true
            OfflineModelFormat.JSON_MANIFEST -> name.contains("persona", ignoreCase = true) ||
                name.contains("llm", ignoreCase = true) ||
                name.contains("model", ignoreCase = true)
            else -> false
        }
    }

    fun detectQuantizationTag(fileName: String): String? =
        when (val tag = quantRegex.find(fileName)?.value?.uppercase()) {
            "F16" -> "FP16"
            "F32" -> "FP32"
            else -> tag
        }

    fun ggufFileTypeLabel(code: Int): String? = when (code) {
        0 -> "FP32"
        1 -> "FP16"
        2 -> "Q4_0"
        3 -> "Q4_1"
        7 -> "Q8_0"
        8 -> "Q5_0"
        9 -> "Q5_1"
        10 -> "Q2_K"
        11 -> "Q3_K_S"
        12 -> "Q3_K_M"
        13 -> "Q3_K_L"
        14 -> "Q4_K_S"
        15 -> "Q4_K_M"
        16 -> "Q5_K_S"
        17 -> "Q5_K_M"
        18 -> "Q6_K"
        19 -> "IQ2_XXS"
        20 -> "IQ2_XS"
        21 -> "Q2_K_S"
        22 -> "IQ3_XS"
        23 -> "IQ3_XXS"
        24 -> "IQ1_S"
        25 -> "IQ4_NL"
        26 -> "IQ3_S"
        27 -> "IQ3_M"
        28 -> "IQ2_S"
        29 -> "IQ2_M"
        30 -> "IQ4_XS"
        31 -> "IQ1_M"
        32 -> "BF16"
        else -> null
    }

    /**
     * Resolves model format using filename extension first, then magic-byte & MIME sniffing
     * when SAF providers strip extensions (e.g. "document" or "100042") or wrap binaries in octet-stream.
     */
    fun sniffFormat(
        fileName: String,
        headerBytes: ByteArray,
        mimeType: String? = null,
    ): OfflineModelFormat {
        val byName = OfflineModelFormat.fromFileName(fileName)
        if (byName != OfflineModelFormat.UNKNOWN) return byName

        if (headerBytes.size >= 4) {
            val leMagic = ByteBuffer.wrap(headerBytes, 0, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (leMagic == GGUF_MAGIC_LE || leMagic == GGUF_MAGIC_BE) {
                return OfflineModelFormat.GGUF
            }
            val ascii4 = String(headerBytes, 0, 4, Charsets.US_ASCII)
            if (ascii4 == "ggml" || ascii4 == "ggmf" || ascii4 == "ggjt") {
                return OfflineModelFormat.GGML
            }
            if (headerBytes[0] == 0x50.toByte() && headerBytes[1] == 0x4B.toByte() &&
                headerBytes[2] == 0x03.toByte() && headerBytes[3] == 0x04.toByte()
            ) {
                return if (fileName.contains("litert", ignoreCase = true)) {
                    OfflineModelFormat.LITERTLM
                } else {
                    OfflineModelFormat.TASK
                }
            }
        }
        if (headerBytes.size >= 8 &&
            headerBytes[4] == 'T'.code.toByte() &&
            headerBytes[5] == 'F'.code.toByte() &&
            headerBytes[6] == 'L'.code.toByte() &&
            headerBytes[7] == '3'.code.toByte()
        ) {
            return OfflineModelFormat.TFLITE
        }
        if (headerBytes.size >= 16) {
            val stLen = ByteBuffer.wrap(headerBytes, 0, 8).order(ByteOrder.LITTLE_ENDIAN).long
            if (stLen in 2L..8_000_000L && headerBytes[8] == '{'.code.toByte()) {
                return OfflineModelFormat.SAFETENSORS
            }
        }
        val trimmed = headerBytes.toString(Charsets.UTF_8).trimStart()
        if ((trimmed.startsWith("{") && runCatching { JSONObject(trimmed) }.isSuccess) ||
            mimeType?.contains("json", ignoreCase = true) == true
        ) {
            return OfflineModelFormat.JSON_MANIFEST
        }
        if (mimeType?.contains("onnx", ignoreCase = true) == true ||
            (headerBytes.size >= 16 && headerBytes[0] == 0x08.toByte() && (headerBytes[1].toInt() and 0xFF) in 1..20)
        ) {
            return OfflineModelFormat.ONNX
        }
        return OfflineModelFormat.UNKNOWN
    }

    fun inspectModelHeader(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String = "",
        nowMs: Long = System.currentTimeMillis(),
        isSampledFingerprint: Boolean = false,
        mimeType: String? = null,
        hasPersistableGrant: Boolean = false,
        sourceType: String = "SAF",
        streamOpener: (() -> InputStream?)? = null,
    ): OfflineLlmManifest {
        if (QazUntrustedInputGuard.isProhibitedDynamicCodeFile(fileName)) {
            return OfflineLlmManifest(
                fileName = fileName,
                format = OfflineModelFormat.UNKNOWN,
                fileSizeBytes = fileSizeBytes,
                sha256 = sha256,
                isValidHeader = false,
                isSampledFingerprint = isSampledFingerprint,
                statusDetail = "Blocked prohibited dynamic code binary \"$fileName\" (.so/.dex/.jar/.apk loading from user storage is strictly forbidden).",
                importedAtMs = nowMs,
                safUri = safUri,
                hasPersistableUriGrant = hasPersistableGrant,
                sourceType = sourceType,
            )
        }
        val format = sniffFormat(fileName, headerBytes, mimeType)
        val estRamMb = estimateRamMb(fileSizeBytes, format)
        return when (format) {
            OfflineModelFormat.GGUF -> inspectGguf(
                fileName = fileName,
                headerBytes = headerBytes,
                fileSizeBytes = fileSizeBytes,
                sha256 = sha256,
                safUri = safUri,
                nowMs = nowMs,
                isSampledFingerprint = isSampledFingerprint,
                hasPersistableGrant = hasPersistableGrant,
                sourceType = sourceType,
                estRamMb = estRamMb,
                streamOpener = streamOpener,
            )
            OfflineModelFormat.GGML -> parseGgml(
                fileName, headerBytes, fileSizeBytes, sha256, safUri, nowMs,
                isSampledFingerprint, hasPersistableGrant, sourceType, estRamMb,
            )
            OfflineModelFormat.TFLITE -> parseTflite(
                fileName, headerBytes, fileSizeBytes, sha256, safUri, nowMs,
                isSampledFingerprint, hasPersistableGrant, sourceType, estRamMb,
            )
            OfflineModelFormat.TASK, OfflineModelFormat.LITERTLM -> parseZipModelBundle(
                format, fileName, headerBytes, fileSizeBytes, sha256, safUri, nowMs,
                isSampledFingerprint, hasPersistableGrant, sourceType, estRamMb,
            )
            OfflineModelFormat.SAFETENSORS -> parseSafetensors(
                fileName, headerBytes, fileSizeBytes, sha256, safUri, nowMs,
                isSampledFingerprint, hasPersistableGrant, sourceType, estRamMb,
            )
            OfflineModelFormat.ONNX -> parseOnnx(
                fileName, headerBytes, fileSizeBytes, sha256, safUri, nowMs,
                isSampledFingerprint, hasPersistableGrant, sourceType, estRamMb,
            )
            OfflineModelFormat.PTE -> parsePte(
                fileName, headerBytes, fileSizeBytes, sha256, safUri, nowMs,
                isSampledFingerprint, hasPersistableGrant, sourceType, estRamMb,
            )
            OfflineModelFormat.JSON_MANIFEST -> parseJsonManifest(
                fileName, headerBytes, fileSizeBytes, sha256, safUri, nowMs,
                isSampledFingerprint, hasPersistableGrant, sourceType,
            )
            OfflineModelFormat.BIN -> {
                val valid = fileSizeBytes > 0L && headerBytes.isNotEmpty()
                OfflineLlmManifest(
                    fileName = fileName,
                    format = format,
                    fileSizeBytes = fileSizeBytes,
                    sha256 = sha256,
                    isValidHeader = valid,
                    isSampledFingerprint = isSampledFingerprint,
                    statusDetail = if (valid) {
                        "Raw weights binary indexed (${formatSize(fileSizeBytes)}). Pair with a local runtime or 127.0.0.1 server."
                    } else {
                        "Empty weights binary."
                    },
                    importedAtMs = nowMs,
                    safUri = safUri,
                    hasPersistableUriGrant = hasPersistableGrant,
                    sourceType = sourceType,
                    estimatedRamMb = estRamMb,
                )
            }
            OfflineModelFormat.UNKNOWN -> OfflineLlmManifest(
                fileName = fileName,
                format = format,
                fileSizeBytes = fileSizeBytes,
                sha256 = sha256,
                isValidHeader = false,
                isSampledFingerprint = isSampledFingerprint,
                statusDetail = "Unrecognized model format for \"$fileName\". Supported: .gguf, .ggml, .tflite, .task, .litertlm, .onnx, .safetensors, .pte, .json, .bin.",
                importedAtMs = nowMs,
                safUri = safUri,
                hasPersistableUriGrant = hasPersistableGrant,
                sourceType = sourceType,
            )
        }
    }

    private fun inspectGguf(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
        estRamMb: Long?,
        streamOpener: (() -> InputStream?)?,
    ): OfflineLlmManifest {
        if (headerBytes.size < 24) {
            return OfflineLlmManifest(
                fileName = fileName,
                format = OfflineModelFormat.GGUF,
                fileSizeBytes = fileSizeBytes,
                sha256 = sha256,
                isValidHeader = false,
                isSampledFingerprint = isSampledFingerprint,
                statusDetail = "Truncated GGUF file (expected >= 24 byte header, got ${headerBytes.size}).",
                importedAtMs = nowMs,
                safUri = safUri,
                hasPersistableUriGrant = hasPersistableGrant,
                sourceType = sourceType,
                estimatedRamMb = estRamMb,
            )
        }
        val firstFourLe = ByteBuffer.wrap(headerBytes, 0, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val order = when (firstFourLe) {
            GGUF_MAGIC_LE -> {
                val verLe = ByteBuffer.wrap(headerBytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                val verBe = ByteBuffer.wrap(headerBytes, 4, 4).order(ByteOrder.BIG_ENDIAN).int
                if (verLe !in 1..4 && verBe in 1..4) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN
            }
            GGUF_MAGIC_BE -> ByteOrder.BIG_ENDIAN
            else -> {
                return OfflineLlmManifest(
                    fileName = fileName,
                    format = OfflineModelFormat.GGUF,
                    fileSizeBytes = fileSizeBytes,
                    sha256 = sha256,
                    isValidHeader = false,
                    isSampledFingerprint = isSampledFingerprint,
                    statusDetail = "Invalid GGUF magic header (expected 'GGUF' 0x46554747).",
                    importedAtMs = nowMs,
                    safUri = safUri,
                    hasPersistableUriGrant = hasPersistableGrant,
                    sourceType = sourceType,
                    estimatedRamMb = estRamMb,
                )
            }
        }

        // First try streaming directly if provided (handles 3 MB+ vocab arrays cleanly), else parse headerBytes
        var parsed = streamOpener?.invoke()?.use { stream ->
            parseGgufFromStream(stream, order)
        }
        if (parsed == null) {
            parsed = ByteArrayInputStream(headerBytes).use { parseGgufFromStream(it, order) }
        }

        val version = parsed?.version ?: 0
        val tensorCount = parsed?.tensorCount ?: 0L
        val kvCount = parsed?.kvCount ?: 0L
        val versionOk = version in 1..4 && tensorCount >= 0 && kvCount >= 0
        val quantHint = parsed?.fileTypeLabel ?: detectQuantizationTag(fileName)
        val architecture = parsed?.architecture
        val modelName = parsed?.modelName
        val contextLength = parsed?.contextLength

        val detail = if (versionOk) {
            buildString {
                append("GGUF v$version verified · $tensorCount tensors · $kvCount KVs")
                if (!architecture.isNullOrBlank()) append(" · arch=$architecture")
                if (quantHint != null) append(" · quant=$quantHint")
                if (contextLength != null) append(" · ctx=$contextLength")
                if (parsed?.chatTemplatePresent == true) append(" · chat-template=ready")
                append(". Ready for 127.0.0.1 daemon or offline NPC mode.")
            }
        } else {
            "GGUF header version v$version is outside expected v1..v4 bounds."
        }

        return OfflineLlmManifest(
            fileName = fileName,
            format = OfflineModelFormat.GGUF,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = versionOk,
            ggufVersion = version,
            tensorCount = tensorCount,
            kvCount = kvCount,
            architecture = architecture,
            modelDisplayName = modelName,
            contextLength = contextLength,
            quantizationHint = quantHint,
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = detail,
            importedAtMs = nowMs,
            safUri = safUri,
            tokenizerModel = parsed?.tokenizerModel,
            chatTemplatePresent = parsed?.chatTemplatePresent == true,
            chatTemplatePreview = parsed?.chatTemplatePreview,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = estRamMb,
        )
    }

    private data class GgufParsedMeta(
        val version: Int,
        val tensorCount: Long,
        val kvCount: Long,
        val architecture: String? = null,
        val modelName: String? = null,
        val contextLength: Long? = null,
        val fileTypeLabel: String? = null,
        val tokenizerModel: String? = null,
        val chatTemplatePresent: Boolean = false,
        val chatTemplatePreview: String? = null,
    )

    private class BoundedReader(raw: InputStream, private val byteOrder: ByteOrder, private val maxBytes: Long) {
        private val input = BufferedInputStream(raw, 16384)
        var consumed: Long = 0L
            private set

        fun remainingBudget(): Long = (maxBytes - consumed).coerceAtLeast(0L)

        fun readExact(len: Int): ByteArray? {
            if (len < 0 || len.toLong() > maxBytes - consumed) return null
            val out = ByteArray(len)
            var off = 0
            while (off < len) {
                val r = input.read(out, off, len - off)
                if (r <= 0) return null
                off += r
            }
            consumed += len
            return out
        }

        fun skipExact(len: Long): Boolean {
            if (len < 0L || len > maxBytes - consumed) return false
            var left = len
            val scratch = ByteArray(8192)
            while (left > 0) {
                val r = input.read(scratch, 0, minOf(scratch.size.toLong(), left).toInt())
                if (r <= 0) return false
                left -= r
                consumed += r
            }
            return true
        }

        fun readInt(): Int? {
            val b = readExact(4) ?: return null
            return ByteBuffer.wrap(b).order(byteOrder).int
        }

        fun readLong(): Long? {
            val b = readExact(8) ?: return null
            return ByteBuffer.wrap(b).order(byteOrder).long
        }

        fun readGgufString(maxLen: Int = 16384): String? {
            val len = readLong() ?: return null
            if (len < 0L || len > maxLen.toLong()) return null
            val bytes = readExact(len.toInt()) ?: return null
            return bytes.toString(Charsets.UTF_8)
        }

        fun skipGgufString(): Boolean {
            val len = readLong() ?: return false
            if (len < 0L || len > 1_048_576L) return false
            return skipExact(len)
        }

        fun skipGgufValue(valueType: Int, depth: Int = 0): Boolean {
            if (depth > 3) return false
            return when (valueType) {
                0, 1, 7 -> skipExact(1)
                2, 3 -> skipExact(2)
                4, 5, 6 -> skipExact(4)
                10, 11, 12 -> skipExact(8)
                8 -> skipGgufString()
                9 -> {
                    val elemType = readInt() ?: return false
                    val count = readLong() ?: return false
                    if (count < 0L || count > 2_000_000L) return false
                    val fixedSize = when (elemType) {
                        0, 1, 7 -> 1L
                        2, 3 -> 2L
                        4, 5, 6 -> 4L
                        10, 11, 12 -> 8L
                        else -> -1L
                    }
                    if (fixedSize > 0L) {
                        val rem = remainingBudget()
                        if (count > rem / fixedSize) return false
                        val total = count * fixedSize
                        skipExact(total)
                    } else if (elemType == 8 || elemType == 9) {
                        for (j in 0 until count) {
                            if (remainingBudget() < 8L) return false
                            if (!skipGgufValue(elemType, depth + 1)) return false
                        }
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    private fun parseGgufFromStream(stream: InputStream, order: ByteOrder): GgufParsedMeta? {
        val r = BoundedReader(stream, order, STREAM_KV_BYTE_BUDGET)
        val magic = r.readInt() ?: return null
        if (magic != GGUF_MAGIC_LE && magic != GGUF_MAGIC_BE) return null
        val version = r.readInt() ?: return null
        val tensorCount = r.readLong() ?: return null
        val kvCount = r.readLong() ?: return null
        if (version !in 1..4 || tensorCount < 0L || tensorCount > 10_000_000L || kvCount < 0L || kvCount > 10_000_000L) {
            return GgufParsedMeta(version = version, tensorCount = tensorCount, kvCount = kvCount)
        }

        var architecture: String? = null
        var modelName: String? = null
        var contextLength: Long? = null
        var fileTypeLabel: String? = null
        var tokenizerModel: String? = null
        var chatTemplatePresent = false
        var chatTemplatePreview: String? = null

        val scanCount = minOf(kvCount, MAX_KV_SCAN.toLong()).toInt()
        for (i in 0 until scanCount) {
            if (r.remainingBudget() < 12L) break
            val key = r.readGgufString(4096) ?: break
            val valueType = r.readInt() ?: break
            when (valueType) {
                8 -> {
                    if (key == "tokenizer.chat_template") {
                        chatTemplatePresent = true
                        // Read bounded passive text only; never execute template content as code (Roadmap 275)
                        val tpl = r.readGgufString(8192)
                        if (tpl != null) {
                            chatTemplatePreview = tpl
                        } else {
                            break
                        }
                    } else {
                        val strVal = r.readGgufString(8192) ?: break
                        when (key) {
                            "general.architecture" -> architecture = strVal
                            "general.name" -> modelName = strVal
                            "tokenizer.ggml.model" -> tokenizerModel = strVal
                        }
                    }
                }
                4 -> {
                    val u32 = (r.readInt() ?: break).toLong() and 0xFFFFFFFFL
                    if (key.endsWith(".context_length")) contextLength = u32
                    if (key == "general.file_type") fileTypeLabel = ggufFileTypeLabel(u32.toInt())
                }
                5 -> {
                    val i32 = r.readInt() ?: break
                    if (key.endsWith(".context_length") && i32 > 0) contextLength = i32.toLong()
                    if (key == "general.file_type" && i32 >= 0) fileTypeLabel = ggufFileTypeLabel(i32)
                }
                10 -> {
                    val u64 = r.readLong() ?: break
                    if (key.endsWith(".context_length") && u64 > 0L) contextLength = u64
                }
                11 -> {
                    val i64 = r.readLong() ?: break
                    if (key.endsWith(".context_length") && i64 > 0L) contextLength = i64
                }
                else -> {
                    if (!r.skipGgufValue(valueType)) break
                }
            }
        }

        return GgufParsedMeta(
            version = version,
            tensorCount = tensorCount,
            kvCount = kvCount,
            architecture = architecture,
            modelName = modelName,
            contextLength = contextLength,
            fileTypeLabel = fileTypeLabel,
            tokenizerModel = tokenizerModel,
            chatTemplatePresent = chatTemplatePresent,
            chatTemplatePreview = chatTemplatePreview,
        )
    }

    private fun parseGgml(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
        estRamMb: Long?,
    ): OfflineLlmManifest {
        val ascii = if (headerBytes.size >= 4) String(headerBytes, 0, 4, Charsets.US_ASCII) else ""
        val valid = headerBytes.size >= 8 && (ascii == "ggml" || ascii == "ggmf" || ascii == "ggjt")
        val ver = if (headerBytes.size >= 8) {
            ByteBuffer.wrap(headerBytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        } else null
        return OfflineLlmManifest(
            fileName = fileName,
            format = OfflineModelFormat.GGML,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = valid,
            ggufVersion = ver,
            quantizationHint = detectQuantizationTag(fileName),
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = if (valid) {
                "Legacy GGML ($ascii v${ver ?: 1}) indexed (${formatSize(fileSizeBytes)}). Convert to GGUF or serve via compatible local llama.cpp daemon."
            } else {
                "Invalid GGML magic header."
            },
            importedAtMs = nowMs,
            safUri = safUri,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = estRamMb,
        )
    }

    private fun parseTflite(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
        estRamMb: Long?,
    ): OfflineLlmManifest {
        val valid = headerBytes.size >= 8 &&
            headerBytes[4] == 'T'.code.toByte() &&
            headerBytes[5] == 'F'.code.toByte() &&
            headerBytes[6] == 'L'.code.toByte() &&
            headerBytes[7] == '3'.code.toByte()
        return OfflineLlmManifest(
            fileName = fileName,
            format = OfflineModelFormat.TFLITE,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = valid,
            architecture = "litert-flatbuffer",
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = if (valid) {
                "Valid TFL3 FlatBuffer verified (${formatSize(fileSizeBytes)}). Ready for LiteRT / local model bridge."
            } else {
                "Invalid TFLite header (missing TFL3 magic at offset 4). Model cannot be bound."
            },
            importedAtMs = nowMs,
            safUri = safUri,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = estRamMb,
        )
    }

    private fun parseZipModelBundle(
        format: OfflineModelFormat,
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
        estRamMb: Long?,
    ): OfflineLlmManifest {
        val isZipMagic = headerBytes.size >= 4 &&
            headerBytes[0] == 0x50.toByte() &&
            headerBytes[1] == 0x4B.toByte()
        val entries = mutableListOf<String>()
        var unsafeEntryFound: String? = null
        if (isZipMagic) {
            runCatching {
                ZipInputStream(ByteArrayInputStream(headerBytes)).use { zis ->
                    while (entries.size < 24) {
                        val e = zis.nextEntry ?: break
                        val name = e.name
                        if (name.contains("..") || name.startsWith("/") || name.contains("\\") ||
                            QazUntrustedInputGuard.isProhibitedDynamicCodeFile(name)
                        ) {
                            unsafeEntryFound = name
                            break
                        }
                        entries += name
                    }
                }
            }
        }
        val hasTflite = entries.any { it.endsWith(".tflite", ignoreCase = true) || it.contains("WEIGHTS", ignoreCase = true) }
        val hasTok = entries.any { it.contains("tokenizer", ignoreCase = true) || it.contains("spiece", ignoreCase = true) }
        val valid = isZipMagic && fileSizeBytes > 32L && unsafeEntryFound == null
        return OfflineLlmManifest(
            fileName = fileName,
            format = format,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = valid,
            tensorCount = entries.size.takeIf { it > 0 }?.toLong(),
            architecture = if (format == OfflineModelFormat.TASK) "mediapipe-llm-task" else "litert-lm",
            quantizationHint = detectQuantizationTag(fileName),
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = if (valid) {
                buildString {
                    append("${format.label} ZIP verified (${formatSize(fileSizeBytes)}")
                    if (entries.isNotEmpty()) append(", ${entries.size} entries sampled")
                    if (hasTflite) append(", TFLite graph detected")
                    if (hasTok) append(", tokenizer bundled")
                    append(").")
                }
            } else {
                "Invalid or truncated ${format.extension.uppercase()} bundle (missing ZIP PK header)."
            },
            importedAtMs = nowMs,
            safUri = safUri,
            tokenizerModel = if (hasTok) "bundled" else null,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = estRamMb,
        )
    }

    private fun parseSafetensors(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
        estRamMb: Long?,
    ): OfflineLlmManifest {
        if (headerBytes.size < 16) {
            return OfflineLlmManifest(
                fileName = fileName,
                format = OfflineModelFormat.SAFETENSORS,
                fileSizeBytes = fileSizeBytes,
                sha256 = sha256,
                isValidHeader = false,
                isSampledFingerprint = isSampledFingerprint,
                statusDetail = "Truncated Safetensors file.",
                importedAtMs = nowMs,
                safUri = safUri,
                hasPersistableUriGrant = hasPersistableGrant,
                sourceType = sourceType,
                estimatedRamMb = estRamMb,
            )
        }
        val headerLen = ByteBuffer.wrap(headerBytes, 0, 8).order(ByteOrder.LITTLE_ENDIAN).long
        val availJson = minOf(headerLen, (headerBytes.size - 8).toLong()).toInt().coerceAtLeast(0)
        val rawSlice = String(headerBytes, 8, availJson, Charsets.UTF_8)
        val jsonObj = if (headerLen in 2L..64_000_000L && headerLen <= headerBytes.size - 8 &&
            QazUntrustedInputGuard.validateJsonDepthAndSize(rawSlice, maxBytes = 512 * 1024, maxDepth = 12).isSuccess
        ) {
            runCatching { JSONObject(rawSlice) }.getOrNull()
        } else {
            null
        }
        val validHeaderStart = headerLen in 2L..64_000_000L && rawSlice.trimStart().startsWith("{") &&
            (headerLen > headerBytes.size - 8 || jsonObj != null)
        val valid = if (jsonObj != null) true else validHeaderStart
        val tensorKeys = jsonObj?.keys()?.asSequence()?.filter { it != "__metadata__" }?.toList().orEmpty()
        val metaObj = jsonObj?.optJSONObject("__metadata__")
        val arch = metaObj?.optString("format")?.takeIf { it.isNotBlank() }
            ?: metaObj?.optString("architecture")?.takeIf { it.isNotBlank() }
            ?: "safetensors"
        val dtypeTag = tensorKeys.firstOrNull()?.let { k ->
            jsonObj?.optJSONObject(k)?.optString("dtype")?.takeIf { it.isNotBlank() }
        } ?: detectQuantizationTag(fileName)

        return OfflineLlmManifest(
            fileName = fileName,
            format = OfflineModelFormat.SAFETENSORS,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = valid,
            tensorCount = tensorKeys.size.takeIf { it > 0 }?.toLong(),
            architecture = arch,
            quantizationHint = dtypeTag,
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = if (valid) {
                buildString {
                    append("Safetensors verified (${formatSize(fileSizeBytes)}, header ${headerLen} B")
                    if (tensorKeys.isNotEmpty()) append(", ${tensorKeys.size} tensors")
                    if (dtypeTag != null) append(", dtype=$dtypeTag")
                    append("). Convert to GGUF or load via local inference server.")
                }
            } else {
                "Invalid Safetensors header."
            },
            importedAtMs = nowMs,
            safUri = safUri,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = estRamMb,
        )
    }

    private fun parseOnnx(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
        estRamMb: Long?,
    ): OfflineLlmManifest {
        val valid = headerBytes.size >= 4 && fileSizeBytes > 16L
        val irVer = if (headerBytes.size >= 2 && headerBytes[0] == 0x08.toByte()) {
            (headerBytes[1].toInt() and 0x7F).takeIf { it in 1..30 }
        } else null
        return OfflineLlmManifest(
            fileName = fileName,
            format = OfflineModelFormat.ONNX,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = valid,
            ggufVersion = irVer,
            architecture = "onnx-protobuf",
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = if (valid) {
                "ONNX protobuf container indexed (${formatSize(fileSizeBytes)}${irVer?.let { ", IR v$it" }.orEmpty()}). Connect a local 127.0.0.1 runtime."
            } else {
                "Empty or truncated ONNX file."
            },
            importedAtMs = nowMs,
            safUri = safUri,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = estRamMb,
        )
    }

    private fun parsePte(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
        estRamMb: Long?,
    ): OfflineLlmManifest {
        val valid = headerBytes.size >= 8 && fileSizeBytes > 32L
        return OfflineLlmManifest(
            fileName = fileName,
            format = OfflineModelFormat.PTE,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = valid,
            architecture = "executorch",
            quantizationHint = detectQuantizationTag(fileName),
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = if (valid) {
                "PyTorch ExecuTorch (.pte) program indexed (${formatSize(fileSizeBytes)})."
            } else {
                "Empty or truncated .pte binary."
            },
            importedAtMs = nowMs,
            safUri = safUri,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = estRamMb,
        )
    }

    private fun parseJsonManifest(
        fileName: String,
        headerBytes: ByteArray,
        fileSizeBytes: Long,
        sha256: String,
        safUri: String,
        nowMs: Long,
        isSampledFingerprint: Boolean,
        hasPersistableGrant: Boolean,
        sourceType: String,
    ): OfflineLlmManifest {
        val raw = headerBytes.toString(Charsets.UTF_8).trim()
        val guardResult = QazUntrustedInputGuard.validateJsonDepthAndSize(
            raw = raw,
            maxBytes = 512 * 1024,
            maxDepth = QazUntrustedInputGuard.DEFAULT_MAX_JSON_DEPTH,
        )
        val parsed = if (guardResult.isSuccess) runCatching { JSONObject(raw) }.getOrNull() else null
        val valid = parsed != null
        val displayName = parsed?.optString("name")?.takeIf { it.isNotBlank() }
            ?: parsed?.optString("persona")?.takeIf { it.isNotBlank() }
        val arch = parsed?.optString("architecture")?.takeIf { it.isNotBlank() }
            ?: parsed?.optString("engine")?.takeIf { it.isNotBlank() }
        val ctxLen = if (parsed?.has("context_length") == true) parsed.optLong("context_length") else null
        val greeting = parsed?.optString("greeting")?.takeIf { it.isNotBlank() }
        val ruleCount = parsed?.optJSONArray("rules")?.length() ?: 0
        return OfflineLlmManifest(
            fileName = fileName,
            format = OfflineModelFormat.JSON_MANIFEST,
            fileSizeBytes = fileSizeBytes,
            sha256 = sha256,
            isValidHeader = valid,
            architecture = arch,
            modelDisplayName = displayName,
            contextLength = ctxLen,
            quantizationHint = "JSON-Rules",
            isSampledFingerprint = isSampledFingerprint,
            statusDetail = if (valid) {
                buildString {
                    append("Valid JSON adapter manifest verified")
                    if (ruleCount > 0) append(" ($ruleCount offline rule(s) active)")
                    append(" for QAZ local bridge.")
                }
            } else {
                "Invalid JSON syntax in model manifest."
            },
            importedAtMs = nowMs,
            safUri = safUri,
            personaGreeting = greeting,
            hasPersistableUriGrant = hasPersistableGrant,
            sourceType = sourceType,
            estimatedRamMb = 1L,
        )
    }

    fun estimateRamMb(fileSizeBytes: Long, format: OfflineModelFormat): Long? {
        if (fileSizeBytes <= 0L) return null
        if (format == OfflineModelFormat.JSON_MANIFEST || format == OfflineModelFormat.UNKNOWN) return 1L
        val mb = ((fileSizeBytes * 1.2) / (1024.0 * 1024.0)).toLong()
        return mb.coerceAtLeast(1L)
    }

    fun buildRamAdvisory(manifest: OfflineLlmManifest?, availableRamBytes: Long?): String? {
        if (manifest == null || availableRamBytes == null || availableRamBytes <= 0L) return null
        if (manifest.format == OfflineModelFormat.JSON_MANIFEST) return null
        val estMb = manifest.estimatedRamMb ?: estimateRamMb(manifest.fileSizeBytes, manifest.format) ?: return null
        val availMb = (availableRamBytes / (1024L * 1024L)).coerceAtLeast(1L)
        return when {
            estMb > availMb -> "RAM Advisory: ~${estMb} MB needed vs ${availMb} MB free — keep in metadata/127.0.0.1 offload mode."
            estMb > (availMb * 3L) / 4L -> "Tight RAM Margin: ~${estMb} MB est. / ${availMb} MB available."
            else -> "Memory Fit OK: ~${estMb} MB est. / ${availMb} MB available."
        }
    }

    fun registryFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), "companion")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "llm_registry.json")
    }

    fun manifestKey(manifest: OfflineLlmManifest): String {
        val idPart = manifest.safUri.ifBlank { manifest.fileName }
        return "$idPart|${manifest.sha256.take(16)}"
    }

    fun loadRegistry(context: Context): List<OfflineLlmManifest> {
        val file = registryFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            val out = mutableListOf<OfflineLlmManifest>()
            for (i in 0 until arr.length()) {
                manifestFromJson(arr.getJSONObject(i))?.let { out.add(it) }
            }
            out
        } catch (err: Throwable) {
            QazCorruptJsonRecovery.quarantineIfCorrupt(
                file = file,
                component = "OfflineModelInspector",
                detail = "Corrupt llm_registry.json quarantined: ${err.message}",
            )
            emptyList()
        }
    }

    fun upsertRegistry(context: Context, manifest: OfflineLlmManifest): List<OfflineLlmManifest> {
        val existing = loadRegistry(context).toMutableList()
        val key = manifestKey(manifest)
        existing.removeAll { manifestKey(it) == key || (it.safUri.isNotBlank() && it.safUri == manifest.safUri) }
        existing.add(0, manifest)
        val trimmed = existing.take(MAX_REGISTRY_MODELS)
        saveRegistry(context, trimmed)
        return trimmed
    }

    fun removeFromRegistry(context: Context, manifest: OfflineLlmManifest): List<OfflineLlmManifest> {
        val key = manifestKey(manifest)
        val updated = loadRegistry(context).filterNot { manifestKey(it) == key }
        saveRegistry(context, updated)
        return updated
    }

    /**
     * Deletes a selected model's staged Tier 4 copy (if present) and removes it from the registry (Roadmap 474).
     */
    fun deleteSelectedModelAndStage(context: Context, manifest: OfflineLlmManifest): List<OfflineLlmManifest> {
        manifest.localStagedPath?.takeIf { it.isNotBlank() }?.let { stagedPath ->
            val stagedFile = File(stagedPath).canonicalFile
            val tier4Root = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).canonicalFile
            val foundryRoot = StarterModelStorage.modelsDir(context).canonicalFile
            if (stagedFile.path.startsWith(tier4Root.path + File.separator) ||
                stagedFile.path.startsWith(foundryRoot.path + File.separator)
            ) {
                runCatching { stagedFile.delete() }
            }
        }
        return removeFromRegistry(context, manifest)
    }

    /**
     * Deletes all indexed model manifests and staged Tier 4 / Foundry app-managed model weight files (Roadmap 474).
     */
    fun clearAllRegistryAndStagedModels(context: Context): Int {
        var deletedCount = 0
        val existing = loadRegistry(context)
        existing.forEach { m ->
            m.localStagedPath?.takeIf { it.isNotBlank() }?.let { path ->
                val f = File(path).canonicalFile
                val tier4Root = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).canonicalFile
                val foundryRoot = StarterModelStorage.modelsDir(context).canonicalFile
                if ((f.path.startsWith(tier4Root.path + File.separator) ||
                        f.path.startsWith(foundryRoot.path + File.separator)) && f.delete()
                ) {
                    deletedCount += 1
                }
            }
        }
        val stagedDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "staged_models")
        if (stagedDir.isDirectory) {
            stagedDir.listFiles()?.forEach { child ->
                if (child.deleteRecursively()) deletedCount += 1
            }
        }
        val foundryModelsDir = StarterModelStorage.modelsDir(context)
        if (foundryModelsDir.isDirectory) {
            foundryModelsDir.listFiles()?.forEach { child ->
                if (child.deleteRecursively()) deletedCount += 1
            }
        }
        StarterModelDownloadCoordinator.saveJobs(context, emptyList())
        saveRegistry(context, emptyList())
        return deletedCount + existing.size
    }

    fun toggleArchiveInRegistry(context: Context, manifest: OfflineLlmManifest): List<OfflineLlmManifest> {
        val key = manifestKey(manifest)
        val updated = loadRegistry(context).map { item ->
            if (manifestKey(item) == key) item.copy(archived = !item.archived) else item
        }
        saveRegistry(context, updated)
        return updated
    }

    private fun saveRegistry(context: Context, items: List<OfflineLlmManifest>) {
        val arr = JSONArray()
        items.forEach { arr.put(manifestToJson(it)) }
        atomicWriteText(registryFile(context), arr.toString(2))
    }

    fun verifyManifestAccess(context: Context, manifest: OfflineLlmManifest?): ModelAccessCheckResult {
        if (manifest == null) {
            return ModelAccessCheckResult(false, "NONE", "No active model loaded.")
        }
        val stagedPath = manifest.localStagedPath
        if (!stagedPath.isNullOrBlank()) {
            val f = File(stagedPath)
            if (f.isFile && f.canRead()) {
                return ModelAccessCheckResult(true, "STAGED", "Tier 4 staged copy readable (${formatSize(f.length())}).")
            }
        }
        val raw = manifest.safUri.trim()
        if (raw.isEmpty()) {
            return ModelAccessCheckResult(false, "EMPTY", "Manifest has no bound URI or file path.")
        }
        if (raw.startsWith("/") || raw.startsWith("file://")) {
            val path = if (raw.startsWith("file://")) Uri.parse(raw).path.orEmpty() else raw
            val f = File(path)
            return if (f.isFile && f.canRead()) {
                ModelAccessCheckResult(true, "WORKSPACE", "Workspace file readable (${formatSize(f.length())}).")
            } else {
                ModelAccessCheckResult(false, "WORKSPACE", "Workspace file missing or moved: $path")
            }
        }
        if (raw.startsWith("content://")) {
            val uri = Uri.parse(raw)
            val cr = context.contentResolver
            val persisted = runCatching {
                cr.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
            }.getOrDefault(false)
            val canOpen = runCatching {
                cr.openAssetFileDescriptor(uri, "r")?.use { true }
                    ?: cr.openInputStream(uri)?.use { true }
                    ?: false
            }.getOrDefault(false)
            return if (canOpen) {
                ModelAccessCheckResult(
                    readable = true,
                    sourceKind = if (persisted) "SAF_PERSISTENT" else "SAF_TEMPORARY",
                    detail = if (persisted) {
                        "SAF document URI verified with persistent permission."
                    } else {
                        "SAF URI currently readable (temporary grant — Stage to Tier 4 for offline persistence)."
                    },
                )
            } else {
                ModelAccessCheckResult(
                    readable = false,
                    sourceKind = "SAF_EXPIRED",
                    detail = "SAF access to \"${manifest.fileName}\" expired or was moved. Tap Import to re-select it.",
                )
            }
        }
        return ModelAccessCheckResult(false, "UNKNOWN", "Unsupported model path scheme: $raw")
    }

    data class ModelIntegrityRecheckResult(
        val verified: Boolean,
        val recomputedHash: String?,
        val detail: String,
        val observedFileSizeBytes: Long? = null,
        val observedLastModifiedMs: Long? = null,
        val checkedAtMs: Long = System.currentTimeMillis(),
    )

    data class ModelIntegrityDriftCheck(
        val needsRescan: Boolean,
        val reason: String? = null,
        val observedFileSizeBytes: Long? = null,
        val observedLastModifiedMs: Long? = null,
    )

    fun resolveManifestLocalFile(manifest: OfflineLlmManifest?): File? {
        if (manifest == null) return null
        val stagedFile = manifest.localStagedPath?.let { File(it) }?.takeIf { it.isFile && it.canRead() }
        if (stagedFile != null) return stagedFile
        val raw = manifest.safUri.trim()
        return when {
            raw.startsWith("file://") -> File(Uri.parse(raw).path.orEmpty()).takeIf { it.isFile && it.canRead() }
            raw.startsWith("/") -> File(raw).takeIf { it.isFile && it.canRead() }
            else -> null
        }
    }

    /**
     * Checks whether a registered model requires an integrity rescan because its registry flag is stale
     * or its size / modification timestamp changed on disk (Roadmap 100).
     */
    fun detectOnDiskDriftOrStale(manifest: OfflineLlmManifest?): ModelIntegrityDriftCheck {
        if (manifest == null) {
            return ModelIntegrityDriftCheck(needsRescan = false, reason = null)
        }
        if (manifest.integrityStale) {
            val file = resolveManifestLocalFile(manifest)
            return ModelIntegrityDriftCheck(
                needsRescan = true,
                reason = "Registry integrity flag is marked stale; digest rescan required before load.",
                observedFileSizeBytes = file?.length(),
                observedLastModifiedMs = file?.lastModified(),
            )
        }
        val file = resolveManifestLocalFile(manifest)
        if (file != null) {
            val actualSize = file.length()
            val actualMtime = file.lastModified()
            if (manifest.fileSizeBytes > 0L && actualSize != manifest.fileSizeBytes) {
                return ModelIntegrityDriftCheck(
                    needsRescan = true,
                    reason = "Model byte size changed on disk (expected ${manifest.fileSizeBytes}, found $actualSize).",
                    observedFileSizeBytes = actualSize,
                    observedLastModifiedMs = actualMtime,
                )
            }
            if (manifest.fileLastModifiedMs != null && actualMtime != manifest.fileLastModifiedMs) {
                return ModelIntegrityDriftCheck(
                    needsRescan = true,
                    reason = "Model file modification timestamp changed on disk; recomputing SHA-256 before load.",
                    observedFileSizeBytes = actualSize,
                    observedLastModifiedMs = actualMtime,
                )
            }
        }
        return ModelIntegrityDriftCheck(
            needsRescan = false,
            reason = null,
            observedFileSizeBytes = file?.length(),
            observedLastModifiedMs = file?.lastModified(),
        )
    }

    /**
     * Recomputes SHA-256 / sampled fingerprint from the active model file before load or after copy (Roadmap 100, 297).
     */
    fun recheckManifestIntegrity(
        context: Context,
        manifest: OfflineLlmManifest?,
    ): ModelIntegrityRecheckResult {
        val checkedAt = System.currentTimeMillis()
        if (manifest == null) {
            return ModelIntegrityRecheckResult(false, null, "No model manifest registered.", checkedAtMs = checkedAt)
        }
        val sourceFile = resolveManifestLocalFile(manifest)
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        if (sourceFile != null) {
            val actualSize = sourceFile.length()
            val actualMtime = sourceFile.lastModified()
            if (manifest.fileSizeBytes > 0L && actualSize != manifest.fileSizeBytes) {
                return ModelIntegrityRecheckResult(
                    verified = false,
                    recomputedHash = null,
                    detail = "Integrity mismatch: expected ${formatSize(manifest.fileSizeBytes)} but file is ${formatSize(actualSize)}.",
                    observedFileSizeBytes = actualSize,
                    observedLastModifiedMs = actualMtime,
                    checkedAtMs = checkedAt,
                )
            }
            if (manifest.isSampledFingerprint) {
                val headBuf = ByteArray(minOf(actualSize, 524_288L).toInt())
                sourceFile.inputStream().use { ins ->
                    var off = 0
                    while (off < headBuf.size) {
                        val r = ins.read(headBuf, off, headBuf.size - off)
                        if (r <= 0) break
                        off += r
                    }
                    digest.update(headBuf, 0, off)
                }
                digest.update("size:$actualSize".toByteArray(Charsets.UTF_8))
            } else {
                sourceFile.inputStream().use { ins ->
                    val buf = ByteArray(16_384)
                    while (true) {
                        val r = ins.read(buf)
                        if (r <= 0) break
                        digest.update(buf, 0, r)
                    }
                }
            }
        } else if (manifest.safUri.startsWith("content://")) {
            val ins = openManifestStream(context, manifest)
                ?: return ModelIntegrityRecheckResult(false, null, "SAF URI is not readable for integrity recheck.")
            ins.use { stream ->
                if (manifest.isSampledFingerprint) {
                    val head = ByteArray(524_288)
                    var off = 0
                    while (off < head.size) {
                        val r = stream.read(head, off, head.size - off)
                        if (r <= 0) break
                        off += r
                    }
                    digest.update(head, 0, off)
                    digest.update("size:${manifest.fileSizeBytes}".toByteArray(Charsets.UTF_8))
                } else {
                    val buf = ByteArray(16_384)
                    while (true) {
                        val r = stream.read(buf)
                        if (r <= 0) break
                        digest.update(buf, 0, r)
                    }
                }
            }
        } else {
            return ModelIntegrityRecheckResult(false, null, "Model file missing or unreadable for integrity check.")
        }

        val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
        val matches = actualHash.equals(manifest.sha256, ignoreCase = true)
        return ModelIntegrityRecheckResult(
            verified = matches,
            recomputedHash = actualHash,
            detail = if (matches) {
                "Integrity verified (${if (manifest.isSampledFingerprint) "Sampled FP" else "SHA-256"} ${actualHash.take(12)}… matches)."
            } else {
                "Integrity MISMATCH: expected ${manifest.sha256.take(12)}…, got ${actualHash.take(12)}…. Re-import or re-stage model."
            },
            observedFileSizeBytes = sourceFile?.length(),
            observedLastModifiedMs = sourceFile?.lastModified(),
            checkedAtMs = checkedAt,
        )
    }

    fun stageManifestToTier4(
        context: Context,
        manifest: OfflineLlmManifest,
        cancelFlag: java.util.concurrent.atomic.AtomicBoolean? = null,
        forceCopy: Boolean = false,
    ): Result<OfflineLlmManifest> = runCatching {
        // Prevent duplicate full model copy when an existing persistent SAF URI or staged file is already readable (Roadmap 296)
        if (!forceCopy) {
            val access = verifyManifestAccess(context, manifest)
            if (access.readable && (access.sourceKind == "STAGED" || access.sourceKind == "SAF_PERSISTENT")) {
                return@runCatching manifest.copy(
                    statusDetail = "Skipped duplicate copy: ${access.detail}",
                )
            }
        }

        val tier4Models = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "models").apply {
            mkdirs()
        }
        val safeName = manifest.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "model_${System.currentTimeMillis()}.bin" }
        val target = File(tier4Models, safeName)
        val partFile = File(tier4Models, "$safeName.staging.part")

        val estimatedBytes = manifest.fileSizeBytes
        if (estimatedBytes > MAX_STAGE_BYTES) {
            error("Model (${formatSize(estimatedBytes)}) exceeds 512 MB in-app staging cap. Keep using persistent SAF URI.")
        }
        val availableBytes = runCatching { StatFs(tier4Models.absolutePath).availableBytes }
            .getOrDefault(0L)
            .let { if (it > 0L) it else tier4Models.usableSpace }
        val resumeOffset = if (partFile.exists() && partFile.length() in 1L until estimatedBytes.coerceAtLeast(1L)) {
            partFile.length()
        } else {
            partFile.delete()
            0L
        }
        val remainingNeeded = (estimatedBytes - resumeOffset).coerceAtLeast(0L)
        if (estimatedBytes > 0L && availableBytes < remainingNeeded + 64L * 1024L * 1024L) {
            error("Insufficient Tier 4 storage (${formatSize(availableBytes)} free; need ${formatSize(remainingNeeded + 64L * 1024L * 1024L)}).")
        }

        val inputStream = openManifestStream(context, manifest)
            ?: error("Unable to open source stream for staging.")
        var copied = resumeOffset
        inputStream.use { input ->
            if (resumeOffset > 0L) {
                var toSkip = resumeOffset
                val skipScratch = ByteArray(16_384)
                while (toSkip > 0L) {
                    if (cancelFlag?.get() == true) {
                        error("Staging cancelled by operator (resumable partial kept at ${formatSize(copied)}).")
                    }
                    val skipped = input.read(skipScratch, 0, minOf(skipScratch.size.toLong(), toSkip).toInt())
                    if (skipped <= 0) {
                        // Source stream shorter than partial; restart fresh
                        partFile.delete()
                        copied = 0L
                        break
                    }
                    toSkip -= skipped
                }
            }
            FileOutputStream(partFile, copied > 0L).use { output ->
                val buf = ByteArray(32768)
                while (true) {
                    if (cancelFlag?.get() == true) {
                        error("Staging cancelled by operator at ${formatSize(copied)} (can resume later).")
                    }
                    val r = input.read(buf)
                    if (r <= 0) break
                    copied += r
                    if (copied > MAX_STAGE_BYTES) {
                        partFile.delete()
                        error("Stream exceeded 512 MB staging cap; aborting copy.")
                    }
                    output.write(buf, 0, r)
                }
            }
        }
        if (copied <= 0L) {
            partFile.delete()
            error("Source stream returned 0 bytes during staging.")
        }
        if (target.exists()) target.delete()
        if (!partFile.renameTo(target)) {
            partFile.copyTo(target, overwrite = true)
            partFile.delete()
        }
        val candidate = manifest.copy(
            localStagedPath = target.absolutePath,
            sourceType = "STAGED",
            statusDetail = "Staged safely into Tier 4 models/${target.name} (${formatSize(copied)}).",
        )
        // Post-copy integrity recheck (Roadmap 297)
        val recheck = recheckManifestIntegrity(context, candidate)
        if (!recheck.verified) {
            target.delete()
            error("Post-copy integrity check failed: ${recheck.detail}")
        }
        val verifiedManifest = candidate.copy(
            integrityStale = false,
            lastVerifiedAtMs = recheck.checkedAtMs,
            fileLastModifiedMs = target.lastModified(),
            statusDetail = "Staged & verified in Tier 4 models/${target.name} (${formatSize(copied)}). ${recheck.detail}",
        )
        upsertRegistry(context, verifiedManifest)
        LocalLlmBridge.saveManifest(context, verifiedManifest)
        verifiedManifest
    }

    private fun openManifestStream(context: Context, manifest: OfflineLlmManifest): InputStream? {
        val raw = manifest.safUri.trim()
        return when {
            raw.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(raw))
            raw.startsWith("file://") -> File(Uri.parse(raw).path.orEmpty()).takeIf { it.isFile }?.inputStream()
            raw.startsWith("/") -> File(raw).takeIf { it.isFile }?.inputStream()
            else -> null
        }
    }

    fun resolveContentLength(cr: ContentResolver, uri: Uri, columnSize: Long): Long {
        if (columnSize > 0L) return columnSize
        return runCatching {
            cr.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length.takeIf { it > 0L }
            }
        }.getOrNull() ?: -1L
    }

    fun fetchLoopbackModels(serverUrl: String): Result<List<String>> = runCatching {
        if (!LocalLlmBridge.isLoopbackUrl(serverUrl)) {
            error("Non-loopback URL blocked.")
        }
        val cleanBase = serverUrl.trimEnd('/')
        val collected = linkedSetOf<String>()
        runCatching {
            val conn = (URL("$cleanBase/api/tags").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 1200
                readTimeout = 1500
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = readBoundedResponseUtf8(conn.inputStream, 256 * 1024)
                    val models = JSONObject(body).optJSONArray("models")
                    if (models != null) {
                        for (i in 0 until models.length()) {
                            models.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { collected.add(it) }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        runCatching {
            val conn = (URL("$cleanBase/v1/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 1200
                readTimeout = 1500
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = readBoundedResponseUtf8(conn.inputStream, 256 * 1024)
                    val data = JSONObject(body).optJSONArray("data")
                    if (data != null) {
                        for (i in 0 until data.length()) {
                            data.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() }?.let { collected.add(it) }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        collected.toList()
    }

    private fun readBoundedResponseUtf8(input: InputStream, maxBytes: Int): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        while (total < maxBytes) {
            val r = input.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (r <= 0) break
            out.write(buf, 0, r)
            total += r
        }
        return out.toString(Charsets.UTF_8.name())
    }

    fun manifestToJson(manifest: OfflineLlmManifest): JSONObject = JSONObject().apply {
        put("fileName", manifest.fileName)
        put("format", manifest.format.name)
        put("fileSizeBytes", manifest.fileSizeBytes)
        put("sha256", manifest.sha256)
        put("isValidHeader", manifest.isValidHeader)
        manifest.ggufVersion?.let { put("ggufVersion", it) }
        manifest.tensorCount?.let { put("tensorCount", it) }
        manifest.kvCount?.let { put("kvCount", it) }
        manifest.architecture?.let { put("architecture", it) }
        manifest.modelDisplayName?.let { put("modelDisplayName", it) }
        manifest.contextLength?.let { put("contextLength", it) }
        manifest.quantizationHint?.let { put("quantizationHint", it) }
        put("isSampledFingerprint", manifest.isSampledFingerprint)
        put("statusDetail", manifest.statusDetail)
        put("importedAtMs", manifest.importedAtMs)
        put("safUri", manifest.safUri)
        manifest.personaGreeting?.let { put("personaGreeting", it) }
        manifest.tokenizerModel?.let { put("tokenizerModel", it) }
        put("chatTemplatePresent", manifest.chatTemplatePresent)
        manifest.chatTemplatePreview?.let { put("chatTemplatePreview", it) }
        put("hasPersistableUriGrant", manifest.hasPersistableUriGrant)
        manifest.localStagedPath?.let { put("localStagedPath", it) }
        put("sourceType", manifest.sourceType)
        manifest.estimatedRamMb?.let { put("estimatedRamMb", it) }
        put("archived", manifest.archived)
        manifest.licenseAcceptedAtMs?.let { put("licenseAcceptedAtMs", it) }
        manifest.sourceRepository?.let { put("sourceRepository", it) }
        manifest.pinnedRevision?.let { put("pinnedRevision", it) }
        manifest.licenseName?.let { put("licenseName", it) }
        manifest.installLifecycleState?.let { put("installLifecycleState", it) }
        put("integrityStale", manifest.integrityStale)
        manifest.lastVerifiedAtMs?.let { put("lastVerifiedAtMs", it) }
        manifest.fileLastModifiedMs?.let { put("fileLastModifiedMs", it) }
    }

    fun manifestFromJson(obj: JSONObject): OfflineLlmManifest? = runCatching {
        OfflineLlmManifest(
            fileName = obj.getString("fileName"),
            format = OfflineModelFormat.entries.firstOrNull { it.name == obj.optString("format") }
                ?: OfflineModelFormat.UNKNOWN,
            fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
            sha256 = obj.optString("sha256", ""),
            isValidHeader = obj.optBoolean("isValidHeader", false),
            ggufVersion = if (obj.has("ggufVersion")) obj.getInt("ggufVersion") else null,
            tensorCount = if (obj.has("tensorCount")) obj.getLong("tensorCount") else null,
            kvCount = if (obj.has("kvCount")) obj.getLong("kvCount") else null,
            architecture = obj.optString("architecture").takeIf { it.isNotBlank() },
            modelDisplayName = obj.optString("modelDisplayName").takeIf { it.isNotBlank() },
            contextLength = if (obj.has("contextLength")) obj.getLong("contextLength") else null,
            quantizationHint = obj.optString("quantizationHint").takeIf { it.isNotBlank() },
            isSampledFingerprint = obj.optBoolean("isSampledFingerprint", false),
            statusDetail = obj.optString("statusDetail", ""),
            importedAtMs = obj.optLong("importedAtMs", 0L),
            safUri = obj.optString("safUri", ""),
            personaGreeting = obj.optString("personaGreeting").takeIf { it.isNotBlank() },
            tokenizerModel = obj.optString("tokenizerModel").takeIf { it.isNotBlank() },
            chatTemplatePresent = obj.optBoolean("chatTemplatePresent", false),
            chatTemplatePreview = obj.optString("chatTemplatePreview").takeIf { it.isNotBlank() },
            hasPersistableUriGrant = obj.optBoolean("hasPersistableUriGrant", false),
            localStagedPath = obj.optString("localStagedPath").takeIf { it.isNotBlank() },
            sourceType = obj.optString("sourceType", "SAF"),
            estimatedRamMb = if (obj.has("estimatedRamMb")) obj.getLong("estimatedRamMb") else null,
            archived = obj.optBoolean("archived", false),
            licenseAcceptedAtMs = if (obj.has("licenseAcceptedAtMs")) obj.getLong("licenseAcceptedAtMs") else null,
            sourceRepository = obj.optString("sourceRepository").takeIf { it.isNotBlank() },
            pinnedRevision = obj.optString("pinnedRevision").takeIf { it.isNotBlank() },
            licenseName = obj.optString("licenseName").takeIf { it.isNotBlank() },
            installLifecycleState = obj.optString("installLifecycleState").takeIf { it.isNotBlank() },
            integrityStale = obj.optBoolean("integrityStale", false),
            lastVerifiedAtMs = if (obj.has("lastVerifiedAtMs")) obj.getLong("lastVerifiedAtMs") else null,
            fileLastModifiedMs = if (obj.has("fileLastModifiedMs")) obj.getLong("fileLastModifiedMs") else null,
        )
    }.getOrNull()

    fun atomicWriteText(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }
}
