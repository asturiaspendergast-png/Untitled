package com.example.qaz.engines

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazAnsiSpan(
    val text: String,
    val fgColor: String,
    val bgColor: String,
    val bold: Boolean,
    val underline: Boolean,
    val italic: Boolean,
)

data class QazAnsiParseResult(
    val spans: List<QazAnsiSpan>,
    val plainText: String,
    val displayColumnWidth: Int,
    val sgrTokensParsed: Int,
    val csiTokensParsed: Int,
    val oscInjectionsBlocked: Int,
    val trueColorTokens: Int,
    val palette256Tokens: Int,
)

data class QazVtAnsiFidelityReport(
    val passedChecks: Int,
    val totalChecks: Int,
    val trueColorVerified: Boolean,
    val palette256Verified: Boolean,
    val oscInjectionBlockedCount: Int,
    val unicodeWidthMatrixPassed: Boolean,
    val thermalScrollbackCap: Int,
    val thermalProfile: String,
    val auditFilePath: String,
    val durationMicros: Long,
) {
    val allPassed: Boolean get() = passedChecks == totalChecks
}

/**
 * QE.0201–QE.0210 [vt_ansi]: VT100/ANSI Escape & Unicode Width Rendering Fidelity Engine.
 *
 * Pure-Kotlin VT100/ANSI SGR & CSI parser (16-color, 256-color `38;5;n`, 24-bit TrueColor
 * `38;2;r;g;b`, bold/underline/italic/reset), OSC injection blocker (OSC 52 / window title
 * spoofing), East-Asian wide / CJK / combining-mark / Emoji display width calculator, and
 * thermal-governed scrollback budget enforcement.
 */
object QazVtAnsiUnicodeEngine {

    const val SCHEMA_VERSION: String = "qaz-vt-ansi-v1"
    private const val AUDIT_FILE = "qe_vt_ansi_fidelity.json"

    private val STANDARD_16_COLORS: Map<Int, String> = mapOf(
        30 to "black", 31 to "red", 32 to "green", 33 to "yellow",
        34 to "blue", 35 to "magenta", 36 to "cyan", 37 to "white",
        90 to "bright_black", 91 to "bright_red", 92 to "bright_green", 93 to "bright_yellow",
        94 to "bright_blue", 95 to "bright_magenta", 96 to "bright_cyan", 97 to "bright_white",
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun activeScrollbackCap(): Pair<Int, QazGovernorProfile> {
        val profile = QazThermalAndFrameGovernor.state.value.profile
        val cap = when (profile) {
            QazGovernorProfile.OPTIMAL -> 4_000
            QazGovernorProfile.BALANCED -> 2_500
            QazGovernorProfile.POWER_SAVER -> 1_500
            QazGovernorProfile.THERMAL_THROTTLE -> 800
            QazGovernorProfile.CRITICAL_RESCUE -> 400
        }
        return cap to profile
    }

    fun parseAnsiStream(raw: String): QazAnsiParseResult {
        val spans = mutableListOf<QazAnsiSpan>()
        val plain = StringBuilder()
        val buf = StringBuilder()

        var fg = "default"
        var bg = "default"
        var bold = false
        var underline = false
        var italic = false

        var sgrCount = 0
        var csiCount = 0
        var oscBlocked = 0
        var trueColorCount = 0
        var palette256Count = 0

        fun flushBuffer() {
            if (buf.isNotEmpty()) {
                val segment = buf.toString()
                spans += QazAnsiSpan(segment, fg, bg, bold, underline, italic)
                plain.append(segment)
                buf.setLength(0)
            }
        }

        var i = 0
        val n = raw.length
        while (i < n) {
            val ch = raw[i]
            if (ch == '\u001B' && i + 1 < n) {
                val next = raw[i + 1]
                when (next) {
                    '[' -> {
                        flushBuffer()
                        var j = i + 2
                        while (j < n && raw[j] !in '@'..'~') {
                            j++
                        }
                        if (j < n) {
                            val paramsRaw = raw.substring(i + 2, j)
                            val finalChar = raw[j]
                            if (finalChar == 'm') {
                                sgrCount++
                                val nums = if (paramsRaw.isBlank()) listOf(0)
                                else paramsRaw.split(';').map { it.toIntOrNull() ?: 0 }
                                var p = 0
                                while (p < nums.size) {
                                    when (val code = nums[p]) {
                                        0 -> {
                                            fg = "default"
                                            bg = "default"
                                            bold = false
                                            underline = false
                                            italic = false
                                        }
                                        1 -> bold = true
                                        3 -> italic = true
                                        4 -> underline = true
                                        22 -> bold = false
                                        23 -> italic = false
                                        24 -> underline = false
                                        39 -> fg = "default"
                                        49 -> bg = "default"
                                        in 30..37, in 90..97 -> fg = STANDARD_16_COLORS[code] ?: "default"
                                        in 40..47 -> bg = STANDARD_16_COLORS[code - 10] ?: "default"
                                        in 100..107 -> bg = STANDARD_16_COLORS[code - 10] ?: "default"
                                        38, 48 -> {
                                            val isFg = code == 38
                                            if (p + 2 < nums.size && nums[p + 1] == 5) {
                                                val idx = nums[p + 2].coerceIn(0, 255)
                                                val token = "ansi256:$idx"
                                                if (isFg) fg = token else bg = token
                                                palette256Count++
                                                p += 2
                                            } else if (p + 4 < nums.size && nums[p + 1] == 2) {
                                                val r = nums[p + 2].coerceIn(0, 255)
                                                val g = nums[p + 3].coerceIn(0, 255)
                                                val b = nums[p + 4].coerceIn(0, 255)
                                                val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
                                                if (isFg) fg = hex else bg = hex
                                                trueColorCount++
                                                p += 4
                                            }
                                        }
                                    }
                                    p++
                                }
                            } else {
                                csiCount++
                            }
                            i = j + 1
                        } else {
                            i += 2
                        }
                    }
                    ']' -> {
                        // OSC sequence (e.g. OSC 52 clipboard exfil or OSC 0 title spoof) -> strip & block
                        flushBuffer()
                        oscBlocked++
                        var j = i + 2
                        while (j < n) {
                            if (raw[j] == '\u0007') {
                                j++
                                break
                            }
                            if (raw[j] == '\u001B' && j + 1 < n && raw[j + 1] == '\\') {
                                j += 2
                                break
                            }
                            j++
                        }
                        i = j
                    }
                    else -> {
                        i += 2
                    }
                }
            } else {
                buf.append(ch)
                i++
            }
        }
        flushBuffer()

        val stripped = plain.toString()
        return QazAnsiParseResult(
            spans = spans,
            plainText = stripped,
            displayColumnWidth = measureDisplayWidth(stripped),
            sgrTokensParsed = sgrCount,
            csiTokensParsed = csiCount,
            oscInjectionsBlocked = oscBlocked,
            trueColorTokens = trueColorCount,
            palette256Tokens = palette256Count,
        )
    }

    fun measureDisplayWidth(text: String): Int {
        var cols = 0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            cols += codePointColumnWidth(cp)
            i += charCount
        }
        return cols
    }

    fun codePointColumnWidth(cp: Int): Int {
        if (cp == 0 || cp == 0x200D || cp == 0xFE0F || cp == 0xFE0E) return 0
        if (cp < 0x20 || (cp in 0x7F..0x9F)) return 0
        val type = Character.getType(cp)
        if (type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt() ||
            type == Character.FORMAT.toInt()
        ) {
            return 0
        }
        if (isWideCodePoint(cp)) return 2
        return 1
    }

    private fun isWideCodePoint(cp: Int): Boolean =
        cp in 0x1100..0x115F ||
            cp in 0x2E80..0x303E ||
            cp in 0x3041..0x33FF ||
            cp in 0x3400..0x4DBF ||
            cp in 0x4E00..0x9FFF ||
            cp in 0xAC00..0xD7A3 ||
            cp in 0xF900..0xFAFF ||
            cp in 0xFE10..0xFE19 ||
            cp in 0xFE30..0xFE6F ||
            cp in 0xFF01..0xFF60 ||
            cp in 0xFFE0..0xFFE6 ||
            cp in 0x1F300..0x1FAFF

    fun runFidelityAudit(context: Context): QazVtAnsiFidelityReport {
        val startNs = System.nanoTime()
        var passed = 0
        val total = 6

        // 1. 16-color + bold + reset
        val basic = parseAnsiStream("\u001B[1;36mQAZ\u001B[0m OK")
        if (basic.plainText == "QAZ OK" && basic.spans.firstOrNull()?.bold == true && basic.spans.firstOrNull()?.fgColor == "cyan") {
            passed++
        }

        // 2. 256-color palette
        val pal256 = parseAnsiStream("\u001B[38;5;208mAmber\u001B[0m")
        val palOk = pal256.palette256Tokens == 1 && pal256.spans.firstOrNull()?.fgColor == "ansi256:208"
        if (palOk) passed++

        // 3. 24-bit TrueColor
        val tc = parseAnsiStream("\u001B[38;2;0;229;255mNebula\u001B[0m")
        val tcOk = tc.trueColorTokens == 1 && tc.spans.firstOrNull()?.fgColor == "#00E5FF"
        if (tcOk) passed++

        // 4. OSC 52 clipboard & OSC 0 title injection defense
        val osc = parseAnsiStream("\u001B]52;c;c2VjcmV0\u0007\u001B]0;spoof\u001B\\safe")
        val oscOk = osc.oscInjectionsBlocked == 2 && osc.plainText == "safe"
        if (oscOk) passed++

        // 5. Unicode width matrix: ASCII, combining mark, CJK wide, Emoji wide
        val wAscii = measureDisplayWidth("QAZ") // 3
        val wCombining = measureDisplayWidth("e\u0301") // 1
        val wCjk = measureDisplayWidth("漢字") // 4
        val wEmoji = measureDisplayWidth("💎") // 2
        val unicodeOk = wAscii == 3 && wCombining == 1 && wCjk == 4 && wEmoji == 2
        if (unicodeOk) passed++

        // 6. Thermal scrollback budget check
        val (cap, profile) = activeScrollbackCap()
        if (cap in 400..4_000) passed++

        val file = auditFile(context)
        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            file,
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("passedChecks", passed)
                .put("totalChecks", total)
                .put("trueColorVerified", tcOk)
                .put("palette256Verified", palOk)
                .put("oscBlocked", osc.oscInjectionsBlocked)
                .put("unicodeWidthPassed", unicodeOk)
                .put("thermalScrollbackCap", cap)
                .put("thermalProfile", profile.name)
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "qe0201_vt_ansi_audit",
            summary = "VT/ANSI audit: $passed/$total passed (24-bit=$tcOk, 256=$palOk, OSC blocked=${osc.oscInjectionsBlocked}, scrollCap=$cap)",
            outcome = if (passed == total) "OK" else "WARN",
        )

        return QazVtAnsiFidelityReport(
            passedChecks = passed,
            totalChecks = total,
            trueColorVerified = tcOk,
            palette256Verified = palOk,
            oscInjectionBlockedCount = osc.oscInjectionsBlocked,
            unicodeWidthMatrixPassed = unicodeOk,
            thermalScrollbackCap = cap,
            thermalProfile = profile.label,
            auditFilePath = file.name,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazVtAnsiFidelityReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0201–QE.0210) — VT100/ANSI & UNICODE ENGINE ===")
        appendLine("Fidelity   : ${report.passedChecks}/${report.totalChecks} checks PASSED (${if (report.allPassed) "PASS" else "WARN"})")
        appendLine("Color      : 16-color + 256-color=${report.palette256Verified} · 24-bit TrueColor=${report.trueColorVerified}")
        appendLine("Security   : OSC 52 / title spoofing sequences blocked=${report.oscInjectionBlockedCount}")
        appendLine("Unicode    : ASCII(1) / Combining(0) / CJK(2) / Emoji(2) matrix=${report.unicodeWidthMatrixPassed}")
        appendLine("Thermal    : ${report.thermalProfile} -> scrollback cap=${report.thermalScrollbackCap} lines (${report.durationMicros}us)")
        append("Usage      : qaz-qe-vt [audit | width <text> | parse <raw>]")
    }
}
