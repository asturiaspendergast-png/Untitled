package com.example.qaz.engines

import android.content.Context
import org.json.JSONObject
import java.io.File

data class QazCustomThemePack(
    val packId: String,
    val name: String,
    val primaryHex: String,
    val secondaryHex: String,
    val surfaceHex: String,
    val onSurfaceHex: String,
    val sha256: String = "",
)

data class QazThemeContrastAudit(
    val primaryOnSurfaceRatio: Double,
    val textOnSurfaceRatio: Double,
    val wcagAaPassed: Boolean,
    val wcagAaaTextPassed: Boolean,
)

data class QazThemeStudioAuditReport(
    val schemaVersion: String,
    val contrastAudit: QazThemeContrastAudit,
    val exportImportRoundTripVerified: Boolean,
    val malformedHexRejected: Boolean,
    val tamperChecksumRejected: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0571–QE.0580 [theme_studio]: Theme Studio Contrast Auditing & Custom Pack Import/Export Engine.
 *
 * Audits WCAG 2.1 AA/AAA color contrast ratios across theme packs, validates `#RRGGBB` hex inputs,
 * signs exported JSON envelopes with SHA-256 integrity digests, and rejects tampered packs.
 */
object QazThemeStudioContrastPackEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-theme-studio-v1"
    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun parseHexColor(hex: String): Result<QazRgbSample> {
        val trimmed = hex.trim()
        if (!HEX_COLOR_REGEX.matches(trimmed)) {
            return Result.failure(IllegalArgumentException("Invalid #RRGGBB color: '$hex'"))
        }
        val r = trimmed.substring(1, 3).toInt(16)
        val g = trimmed.substring(3, 5).toInt(16)
        val b = trimmed.substring(5, 7).toInt(16)
        return Result.success(QazRgbSample(r, g, b))
    }

    fun auditPackContrast(pack: QazCustomThemePack): Result<QazThemeContrastAudit> {
        val primary = parseHexColor(pack.primaryHex).getOrElse { return Result.failure(it) }
        val surface = parseHexColor(pack.surfaceHex).getOrElse { return Result.failure(it) }
        val onSurface = parseHexColor(pack.onSurfaceHex).getOrElse { return Result.failure(it) }
        val primaryRatio = QazNebulaGlassHarmonyEngine.contrastRatio(primary, surface)
        val textRatio = QazNebulaGlassHarmonyEngine.contrastRatio(onSurface, surface)
        return Result.success(
            QazThemeContrastAudit(
                primaryOnSurfaceRatio = primaryRatio,
                textOnSurfaceRatio = textRatio,
                wcagAaPassed = primaryRatio >= 4.5 && textRatio >= 4.5,
                wcagAaaTextPassed = textRatio >= 7.0,
            ),
        )
    }

    private fun computePackDigest(pack: QazCustomThemePack): String {
        val canonical = "${SCHEMA_VERSION}|${pack.packId}|${pack.name}|${pack.primaryHex.uppercase()}|${pack.secondaryHex.uppercase()}|${pack.surfaceHex.uppercase()}|${pack.onSurfaceHex.uppercase()}"
        return QazModelFoundryPinEngine.sha256Hex(canonical.toByteArray(Charsets.UTF_8))
    }

    fun exportPackJson(pack: QazCustomThemePack): Result<String> {
        auditPackContrast(pack).getOrElse { return Result.failure(it) }
        parseHexColor(pack.secondaryHex).getOrElse { return Result.failure(it) }
        val digest = computePackDigest(pack)
        val json = JSONObject().apply {
            put("schema", SCHEMA_VERSION)
            put("packId", pack.packId)
            put("name", pack.name)
            put("primaryHex", pack.primaryHex.uppercase())
            put("secondaryHex", pack.secondaryHex.uppercase())
            put("surfaceHex", pack.surfaceHex.uppercase())
            put("onSurfaceHex", pack.onSurfaceHex.uppercase())
            put("sha256", digest)
        }
        return Result.success(json.toString(2))
    }

    fun importPackJson(rawJson: String): Result<QazCustomThemePack> = runCatching {
        val obj = JSONObject(rawJson)
        require(obj.optString("schema") == SCHEMA_VERSION) { "Unsupported theme pack schema" }
        val pack = QazCustomThemePack(
            packId = obj.getString("packId"),
            name = obj.getString("name"),
            primaryHex = obj.getString("primaryHex"),
            secondaryHex = obj.getString("secondaryHex"),
            surfaceHex = obj.getString("surfaceHex"),
            onSurfaceHex = obj.getString("onSurfaceHex"),
            sha256 = obj.getString("sha256"),
        )
        parseHexColor(pack.primaryHex).getOrThrow()
        parseHexColor(pack.secondaryHex).getOrThrow()
        parseHexColor(pack.surfaceHex).getOrThrow()
        parseHexColor(pack.onSurfaceHex).getOrThrow()
        val expected = computePackDigest(pack)
        if (!expected.equals(pack.sha256, ignoreCase = true)) {
            throw SecurityException("Theme pack SHA-256 mismatch (tampered envelope)")
        }
        pack
    }

    fun runThemeStudioAudit(context: Context): QazThemeStudioAuditReport {
        val started = System.nanoTime()
        val neonPack = QazCustomThemePack(
            packId = "qaz_neon_district",
            name = "QAZ Neon District",
            primaryHex = "#00E5FF",
            secondaryHex = "#FF40B4",
            surfaceHex = "#0B1020",
            onSurfaceHex = "#F1F5FF",
        )
        val contrast = auditPackContrast(neonPack).getOrThrow()
        val exported = exportPackJson(neonPack).getOrThrow()

        val dir = File(context.filesDir, "tier1_sandbox_root/theme_packs").apply { mkdirs() }
        val file = File(dir, "qaz_qe6_theme_audit.json")
        file.writeText(exported, Charsets.UTF_8)
        val imported = importPackJson(file.readText(Charsets.UTF_8)).getOrNull()
        file.delete()

        val roundTripOk = imported != null && imported.packId == neonPack.packId && imported.sha256.length == 64
        val badHexBlocked = parseHexColor("not-a-color").isFailure && parseHexColor("#12345").isFailure
        val tamperedJson = exported.replace("#00E5FF", "#00E5FE")
        val tamperBlocked = importPackJson(tamperedJson).isFailure

        val passed = contrast.wcagAaPassed && contrast.wcagAaaTextPassed && roundTripOk && badHexBlocked && tamperBlocked
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazThemeStudioAuditReport(
            schemaVersion = SCHEMA_VERSION,
            contrastAudit = contrast,
            exportImportRoundTripVerified = roundTripOk,
            malformedHexRejected = badHexBlocked,
            tamperChecksumRejected = tamperBlocked,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazThemeStudioAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0571–QE.0580) — THEME STUDIO & CONTRAST PACKS ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (WCAG AAA & SHA-256 PACK VERIFIED)" else "FAIL"}")
        appendLine("Contrast  : primary=${"%.2f".format(report.contrastAudit.primaryOnSurfaceRatio)}:1 · text=${"%.2f".format(report.contrastAudit.textOnSurfaceRatio)}:1 · AA=${report.contrastAudit.wcagAaPassed} · AAA=${report.contrastAudit.wcagAaaTextPassed}")
        appendLine("Envelope  : roundTrip=${report.exportImportRoundTripVerified} · badHexBlocked=${report.malformedHexRejected} · tamperBlocked=${report.tamperChecksumRejected}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-themestudio [audit]")
    }
}
