package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import java.io.File
import java.util.Locale

data class QazX11PlotSeries(
    val title: String,
    val labels: List<String>,
    val values: List<Double>,
    val minValue: Double,
    val maxValue: Double,
    val meanValue: Double,
)

data class QazX11HexLine(
    val offsetHex: String,
    val hexBytes: String,
    val asciiPreview: String,
)

data class QazX11HexInspection(
    val sourceName: String,
    val totalBytes: Int,
    val detectedMagic: String,
    val lines: List<QazX11HexLine>,
)

/**
 * Qphase 33: X11 Vector Applet Expansion (`xplot` Data Grapher & `xhex` Binary Inspector).
 *
 * Parses numeric CSV/space-separated series for pure-Canvas vector plotting on DISPLAY=:0,
 * and inspects workspace files or byte buffers as paginated hex/ASCII rows with magic-byte detection.
 */
object QazX11PlotAndHexEngine {

    private const val MAX_HEX_BYTES = 4096

    fun parsePlotSeries(rawCsvOrNumbers: String, title: String = "xplot Series"): QazX11PlotSeries {
        val labels = mutableListOf<String>()
        val values = mutableListOf<Double>()

        val lines = rawCsvOrNumbers.replace("\r\n", "\n").split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }

        lines.forEachIndexed { idx, line ->
            val parts = line.split(',', ';', '\t').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size == 2 && parts[0].toDoubleOrNull() == null && parts[1].toDoubleOrNull() != null) {
                labels += parts[0]
                values += parts[1].toDouble()
            } else if (parts.size >= 2) {
                parts.forEach { tok ->
                    tok.toDoubleOrNull()?.let { v ->
                        labels += "x${values.size + 1}"
                        values += v
                    }
                }
            } else {
                line.split(Regex("\\s+")).forEach { tok ->
                    tok.toDoubleOrNull()?.let { v ->
                        labels += "x${values.size + 1}"
                        values += v
                    }
                }
            }
        }

        val safeValues = if (values.isEmpty()) listOf(0.0) else values
        val safeLabels = if (labels.size == safeValues.size) labels else safeValues.indices.map { "x${it + 1}" }
        val minV = safeValues.minOrNull() ?: 0.0
        val maxV = safeValues.maxOrNull() ?: 0.0
        val meanV = safeValues.average()

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "x11_xplot_parse",
            summary = "xplot '$title': ${safeValues.size} pts (min=${"%.2f".format(minV)}, max=${"%.2f".format(maxV)})",
            outcome = "OK",
        )
        return QazX11PlotSeries(
            title = title,
            labels = safeLabels,
            values = safeValues,
            minValue = minV,
            maxValue = maxV,
            meanValue = meanV,
        )
    }

    fun renderAsciiSparkline(series: QazX11PlotSeries): String {
        val blocks = charArrayOf('▁', '▂', '▃', '▄', '▅', '▆', '▇', '█')
        val span = (series.maxValue - series.minValue).takeIf { it > 1e-9 } ?: 1.0
        return series.values.joinToString("") { v ->
            val norm = ((v - series.minValue) / span).coerceIn(0.0, 1.0)
            blocks[(norm * (blocks.lastIndex)).toInt().coerceIn(0, blocks.lastIndex)].toString()
        }
    }

    fun inspectBytes(sourceName: String, bytes: ByteArray, maxBytes: Int = 256): QazX11HexInspection {
        val limit = minOf(bytes.size, maxBytes.coerceIn(16, MAX_HEX_BYTES))
        val magic = detectMagicSignature(bytes)
        val rows = mutableListOf<QazX11HexLine>()
        var offset = 0
        while (offset < limit) {
            val end = minOf(offset + 16, limit)
            val slice = bytes.copyOfRange(offset, end)
            val hex = slice.joinToString(" ") { "%02X".format(it) }.padEnd(16 * 3 - 1, ' ')
            val ascii = slice.map { b ->
                val v = b.toInt() and 0xFF
                if (v in 32..126) v.toChar() else '.'
            }.joinToString("")
            rows += QazX11HexLine(
                offsetHex = "%08X".format(offset),
                hexBytes = hex,
                asciiPreview = ascii,
            )
            offset += 16
        }
        return QazX11HexInspection(
            sourceName = sourceName,
            totalBytes = bytes.size,
            detectedMagic = magic,
            lines = rows,
        )
    }

    fun inspectTierFile(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
        maxBytes: Int = 256,
    ): Result<QazX11HexInspection> {
        val file = IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).getOrElse {
            return Result.failure(it)
        }
        if (!file.isFile) {
            return Result.failure(IllegalArgumentException("File not found in L${tier.level}: $relativePath"))
        }
        val bytes = file.inputStream().use { input ->
            val cap = minOf(file.length(), MAX_HEX_BYTES.toLong()).toInt().coerceAtLeast(0)
            val buf = ByteArray(cap)
            var readTotal = 0
            while (readTotal < cap) {
                val n = input.read(buf, readTotal, cap - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            if (readTotal == cap) buf else buf.copyOf(readTotal)
        }
        return Result.success(inspectBytes(relativePath, bytes, maxBytes))
    }

    fun detectMagicSignature(bytes: ByteArray): String {
        if (bytes.size >= 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            val b3 = bytes[3].toInt() and 0xFF
            if (b0 == 0x47 && b1 == 0x47 && b2 == 0x55 && b3 == 0x46) return "GGUF Model Binary"
            if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return "PNG Image"
            if (b0 == 0x50 && b1 == 0x4B && b2 == 0x03 && b3 == 0x04) return "ZIP Archive"
            if (b0 == 0x7F && b1 == 0x45 && b2 == 0x4C && b3 == 0x46) return "ELF Binary"
        }
        if (bytes.size >= 15) {
            val head = String(bytes.copyOfRange(0, 15), Charsets.US_ASCII)
            if (head == "SQLite format 3") return "SQLite3 Database"
        }
        val trimmed = runCatching { String(bytes, Charsets.UTF_8).trimStart() }.getOrDefault("")
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return "JSON Document"
        return "UTF-8 Text / Raw Binary"
    }

    fun formatPlotCliReport(series: QazX11PlotSeries): String = buildString {
        appendLine("=== QAZ X11 xplot VECTOR DATA GRAPHER (Qphase 33 · DISPLAY=:0) ===")
        appendLine("Series : ${series.title} · Points=${series.values.size}")
        appendLine(
            "Stats  : min=${String.format(Locale.US, "%.2f", series.minValue)} · " +
                "max=${String.format(Locale.US, "%.2f", series.maxValue)} · " +
                "mean=${String.format(Locale.US, "%.2f", series.meanValue)}"
        )
        appendLine("Plot   : ${renderAsciiSparkline(series)}")
        append("Usage: qaz-xplot <v1,v2,v3,...>")
    }

    fun formatHexCliReport(inspection: QazX11HexInspection): String = buildString {
        appendLine("=== QAZ X11 xhex BINARY INSPECTOR (Qphase 33 · DISPLAY=:0) ===")
        appendLine("Target : ${inspection.sourceName} · ${inspection.totalBytes} B · Magic=${inspection.detectedMagic}")
        inspection.lines.take(12).forEach { row ->
            appendLine("  ${row.offsetHex}: ${row.hexBytes} | ${row.asciiPreview}")
        }
        append("Usage: qaz-xhex <relative_file_or_sample_text>")
    }
}
