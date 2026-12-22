package com.example.qaz.engines

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class QazRgbSample(val r: Int, val g: Int, val b: Int)

data class QazNebulaGlassTintToken(
    val dominantHex: String,
    val glassSurfaceAlpha: Float,
    val rimGlowAlpha: Float,
    val blurRadiusDp: Float,
    val textContrastRatio: Double,
    val wcagAaCompliant: Boolean,
)

data class QazNebulaGlassAuditReport(
    val schemaVersion: String,
    val nominalToken: QazNebulaGlassTintToken,
    val thermalScaledToken: QazNebulaGlassTintToken,
    val contrastAaVerified: Boolean,
    val thermalBlurScaledDown: Boolean,
    val reducedMotionDisablesShimmer: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0521–QE.0530 [nebula_glass]: Dynamic Palette Extraction & Nebula Glass Tint Harmony Engine.
 *
 * Extracts dominant accent colors from sprite samples, computes exact WCAG 2.1 contrast ratios
 * against dark Nebula Glass backdrops, and adapts blur/rim opacity for thermal & reduced-motion states.
 */
object QazNebulaGlassHarmonyEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-nebula-glass-v1"
    const val WCAG_AA_TEXT_RATIO: Double = 4.5

    fun relativeLuminance(rgb: QazRgbSample): Double {
        fun linear(channel: Int): Double {
            val s = channel.coerceIn(0, 255) / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(rgb.r) + 0.7152 * linear(rgb.g) + 0.0722 * linear(rgb.b)
    }

    fun contrastRatio(fg: QazRgbSample, bg: QazRgbSample): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun extractDominantAccent(samples: List<QazRgbSample>): QazRgbSample {
        if (samples.isEmpty()) return QazRgbSample(0, 229, 255) // QAZ Cyan fallback
        val vibrant = samples.filter { s ->
            val maxC = max(s.r, max(s.g, s.b))
            val minC = min(s.r, min(s.g, s.b))
            (maxC - minC) >= 40
        }.ifEmpty { samples }
        val avgR = vibrant.map { it.r.coerceIn(0, 255) }.average().toInt()
        val avgG = vibrant.map { it.g.coerceIn(0, 255) }.average().toInt()
        val avgB = vibrant.map { it.b.coerceIn(0, 255) }.average().toInt()
        return QazRgbSample(avgR, avgG, avgB)
    }

    fun harmonizeGlassToken(
        samples: List<QazRgbSample>,
        thermalSeverity: QazThermalSeverityLevel = QazThermalSeverityLevel.NOMINAL,
        reducedMotion: Boolean = false,
    ): QazNebulaGlassTintToken {
        val accent = extractDominantAccent(samples)
        val darkBackdrop = QazRgbSample(12, 16, 28)
        val ratio = contrastRatio(accent, darkBackdrop)
        val blur = when {
            reducedMotion -> 0f
            thermalSeverity == QazThermalSeverityLevel.CRITICAL -> 0f
            thermalSeverity == QazThermalSeverityLevel.SEVERE -> 4f
            thermalSeverity == QazThermalSeverityLevel.MODERATE -> 10f
            else -> 18f
        }
        val surfaceAlpha = if (blur == 0f) 0.94f else 0.78f
        val rimAlpha = if (reducedMotion) 0.35f else 0.65f
        val hex = "#%02X%02X%02X".format(accent.r, accent.g, accent.b)
        return QazNebulaGlassTintToken(
            dominantHex = hex,
            glassSurfaceAlpha = surfaceAlpha,
            rimGlowAlpha = rimAlpha,
            blurRadiusDp = blur,
            textContrastRatio = ratio,
            wcagAaCompliant = ratio >= WCAG_AA_TEXT_RATIO,
        )
    }

    fun runNebulaGlassAudit(): QazNebulaGlassAuditReport {
        val started = System.nanoTime()
        val neonSamples = listOf(
            QazRgbSample(10, 14, 24),   // dark background pixel ignored by vibrancy filter
            QazRgbSample(0, 229, 255),  // QAZ Cyan
            QazRgbSample(48, 240, 255), // QAZ Cyan highlight
        )
        val nominal = harmonizeGlassToken(neonSamples, QazThermalSeverityLevel.NOMINAL, reducedMotion = false)
        val severe = harmonizeGlassToken(neonSamples, QazThermalSeverityLevel.SEVERE, reducedMotion = false)
        val reduced = harmonizeGlassToken(neonSamples, QazThermalSeverityLevel.NOMINAL, reducedMotion = true)

        val contrastOk = nominal.wcagAaCompliant && nominal.textContrastRatio >= WCAG_AA_TEXT_RATIO
        val thermalScaled = severe.blurRadiusDp < nominal.blurRadiusDp
        val reducedOk = reduced.blurRadiusDp == 0f && reduced.rimGlowAlpha < nominal.rimGlowAlpha
        val passed = contrastOk && thermalScaled && reducedOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazNebulaGlassAuditReport(
            schemaVersion = SCHEMA_VERSION,
            nominalToken = nominal,
            thermalScaledToken = severe,
            contrastAaVerified = contrastOk,
            thermalBlurScaledDown = thermalScaled,
            reducedMotionDisablesShimmer = reducedOk,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazNebulaGlassAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0521–QE.0530) — NEBULA GLASS TINT HARMONY ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (PALETTE & WCAG AA VERIFIED)" else "FAIL"}")
        appendLine("Accent    : ${report.nominalToken.dominantHex} · contrast=${"%.2f".format(report.nominalToken.textContrastRatio)}:1 (AA=${report.contrastAaVerified})")
        appendLine("Adaptive  : nominalBlur=${report.nominalToken.blurRadiusDp}dp -> severeBlur=${report.thermalScaledToken.blurRadiusDp}dp · reducedMotionOk=${report.reducedMotionDisablesShimmer}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-nebula [audit]")
    }
}
