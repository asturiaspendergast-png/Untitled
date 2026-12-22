package com.example.qaz.modular

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class QazPaletteSourceKind(val label: String) {
    MASCOT_STYLE("Mascot Style (Atlas 05)"),
    BUBBLE_SHIP("Bubble Ship (Atlas 06)"),
}

data class QazHarmonizedGlassPalette(
    val sourceKind: QazPaletteSourceKind,
    val sourceAssetId: String,
    val sourceDisplayName: String,
    val primaryAccentArgb: Long,
    val secondaryAccentArgb: Long,
    val glassBorderArgb: Long,
    val ambientAuraArgb: Long,
    val sampledPixelCount: Int,
    val contrastRatioOnDarkSurface: Double,
    val harmonicNote: String,
) {
    val primaryHex: String get() = "#%06X".format(primaryAccentArgb and 0xFFFFFFL)
    val secondaryHex: String get() = "#%06X".format(secondaryAccentArgb and 0xFFFFFFL)
    val borderHex: String get() = "#%06X".format(glassBorderArgb and 0xFFFFFFL)
}

/**
 * Qphase 21: 4K Icon Atlas Dynamic Palette Extraction & Nebula Glass Tint Harmonizer.
 *
 * Extracts dominant high-saturation accent hues directly from decoded 4K Atlas Mascot Style or
 * Bubble Ship sprites (HSV quantization with WCAG-safe dark-glass luminance clamping) to harmonize
 * Nebula Glass borders and ambient aura tints automatically.
 */
object QazAtlasPaletteHarmonizer {

    private const val DEFAULT_CYAN_ARGB = 0xFF2EE8FFL
    private const val DEFAULT_MAGENTA_ARGB = 0xFFFF3DA5L
    private const val DARK_SURFACE_ARGB = 0xFF0A0E1AL

    private val _livePalette = MutableStateFlow(
        buildPaletteFromAccents(
            sourceKind = QazPaletteSourceKind.MASCOT_STYLE,
            assetId = "05_QAZ_MASCOT_STYLE_VARIANTS_25_01",
            displayName = "Classic",
            primaryRgb = DEFAULT_CYAN_ARGB.toInt(),
            secondaryRgb = DEFAULT_MAGENTA_ARGB.toInt(),
            sampledPixels = 0,
            note = "Default Nebula Glass baseline",
        )
    )
    val livePalette: StateFlow<QazHarmonizedGlassPalette> = _livePalette.asStateFlow()

    fun extractFromBitmap(
        bitmap: Bitmap,
        sourceKind: QazPaletteSourceKind,
        assetId: String,
        displayName: String,
    ): QazHarmonizedGlassPalette {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) {
            return buildPaletteFromAccents(
                sourceKind = sourceKind,
                assetId = assetId,
                displayName = displayName,
                primaryRgb = DEFAULT_CYAN_ARGB.toInt(),
                secondaryRgb = DEFAULT_MAGENTA_ARGB.toInt(),
                sampledPixels = 0,
                note = "Fallback Nebula Glass baseline (empty bitmap)",
            )
        }

        // 24 hue bins (15 degrees each) weighted by saturation & value
        val binWeight = DoubleArray(24)
        val binR = DoubleArray(24)
        val binG = DoubleArray(24)
        val binB = DoubleArray(24)
        val hsv = FloatArray(3)

        val stepX = max(1, width / 32)
        val stepY = max(1, height / 32)
        var sampled = 0

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val px = bitmap.getPixel(x, y)
                val alpha = AndroidColor.alpha(px)
                if (alpha >= 180) {
                    sampled++
                    val r = AndroidColor.red(px)
                    val g = AndroidColor.green(px)
                    val b = AndroidColor.blue(px)
                    AndroidColor.RGBToHSV(r, g, b, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    // Ignore near-black, pure-white, and desaturated grays so accents pop
                    if (sat >= 0.28f && value >= 0.25f) {
                        val bin = ((hsv[0] / 15f).toInt()).coerceIn(0, 23)
                        val weight = (sat * sat * value).toDouble()
                        binWeight[bin] += weight
                        binR[bin] += r * weight
                        binG[bin] += g * weight
                        binB[bin] += b * weight
                    }
                }
                x += stepX
            }
            y += stepY
        }

        val rankedBins = (0 until 24)
            .filter { binWeight[it] > 0.0 }
            .sortedByDescending { binWeight[it] }

        val primaryRgb = if (rankedBins.isNotEmpty()) {
            val b0 = rankedBins[0]
            clampForDarkGlassReadability(
                r = (binR[b0] / binWeight[b0]).toInt(),
                g = (binG[b0] / binWeight[b0]).toInt(),
                b = (binB[b0] / binWeight[b0]).toInt(),
            )
        } else {
            deterministicHueAccentForId(assetId, offsetDeg = 0f)
        }

        // Choose secondary accent at least 2 hue bins (~30 deg) away from primary
        val secondaryBin = if (rankedBins.isNotEmpty()) {
            val primaryBin = rankedBins[0]
            rankedBins.drop(1).firstOrNull { candidate ->
                val dist = min((candidate - primaryBin + 24) % 24, (primaryBin - candidate + 24) % 24)
                dist >= 2
            }
        } else {
            null
        }

        val secondaryRgb = if (secondaryBin != null) {
            clampForDarkGlassReadability(
                r = (binR[secondaryBin] / binWeight[secondaryBin]).toInt(),
                g = (binG[secondaryBin] / binWeight[secondaryBin]).toInt(),
                b = (binB[secondaryBin] / binWeight[secondaryBin]).toInt(),
            )
        } else {
            rotateHue(primaryRgb, 110f)
        }

        val note = if (rankedBins.isNotEmpty()) {
            "Extracted live from ${width}x${height} cropped 4K Atlas sprite ($sampled opaque samples)"
        } else {
            "Harmonized deterministically for $displayName (low-chroma sprite fallback)"
        }

        return buildPaletteFromAccents(
            sourceKind = sourceKind,
            assetId = assetId,
            displayName = displayName,
            primaryRgb = primaryRgb,
            secondaryRgb = secondaryRgb,
            sampledPixels = sampled,
            note = note,
        )
    }

    fun harmonizeFromActiveAtlas(
        context: Context,
        sourceKind: QazPaletteSourceKind = QazPaletteSourceKind.MASCOT_STYLE,
        applyToLiveState: Boolean = true,
    ): QazHarmonizedGlassPalette {
        val state = QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.value
        val (assetId, displayName) = when (sourceKind) {
            QazPaletteSourceKind.MASCOT_STYLE -> state.selectedMascotStyleAssetId to state.selectedMascotStyleName
            QazPaletteSourceKind.BUBBLE_SHIP -> state.selectedBubbleShipAssetId to state.selectedBubbleShipName
        }

        val bitmap = QazIconAtlasPackCoordinator.decodeCroppedIconById(
            context = context,
            assetId = assetId,
            outputSizePx = 96,
            stripRedGuideRim = true,
        )
        val palette = if (bitmap != null) {
            extractFromBitmap(bitmap, sourceKind, assetId, displayName)
        } else {
            val primary = deterministicHueAccentForId(assetId, 0f)
            buildPaletteFromAccents(
                sourceKind = sourceKind,
                assetId = assetId,
                displayName = displayName,
                primaryRgb = primary,
                secondaryRgb = rotateHue(primary, 110f),
                sampledPixels = 0,
                note = "Deterministic hue harmonization for $displayName",
            )
        }

        if (applyToLiveState) {
            _livePalette.value = palette
            QazSubsystemEventBus.publish(
                domain = QazEventDomain.ATLAS,
                action = "palette_harmonize",
                summary = "Harmonized Nebula Glass from ${sourceKind.label} '${palette.sourceDisplayName}' -> ${palette.primaryHex} / ${palette.secondaryHex}",
                outcome = "OK",
            )
        }
        return palette
    }

    fun contrastRatio(foregroundArgb: Long, backgroundArgb: Long): Double {
        val l1 = relativeLuminance(foregroundArgb.toInt())
        val l2 = relativeLuminance(backgroundArgb.toInt())
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    fun formatCliReport(palette: QazHarmonizedGlassPalette): String = buildString {
        appendLine("=== QAZ 4K ATLAS DYNAMIC PALETTE HARMONIZER (Qphase 21) ===")
        appendLine("Source   : ${palette.sourceKind.label} -> ${palette.sourceDisplayName} [${palette.sourceAssetId}]")
        appendLine("Accents  : Primary=${palette.primaryHex} · Secondary=${palette.secondaryHex} · GlassBorder=${palette.borderHex}")
        appendLine("Contrast : ${"%.2f".format(palette.contrastRatioOnDarkSurface)}:1 on Nebula dark surface · Sampled=${palette.sampledPixelCount} px")
        appendLine("Note     : ${palette.harmonicNote}")
        append("Usage: qaz-palette [sync|mascot|ship|status]")
    }

    private fun buildPaletteFromAccents(
        sourceKind: QazPaletteSourceKind,
        assetId: String,
        displayName: String,
        primaryRgb: Int,
        secondaryRgb: Int,
        sampledPixels: Int,
        note: String,
    ): QazHarmonizedGlassPalette {
        val primaryArgb = (0xFF000000L or (primaryRgb.toLong() and 0xFFFFFFL))
        val secondaryArgb = (0xFF000000L or (secondaryRgb.toLong() and 0xFFFFFFL))
        val glassBorderArgb = (0xB8000000L or (primaryRgb.toLong() and 0xFFFFFFL))
        val ambientAuraArgb = (0x44000000L or (secondaryRgb.toLong() and 0xFFFFFFL))
        val ratio = contrastRatio(primaryArgb, DARK_SURFACE_ARGB)
        return QazHarmonizedGlassPalette(
            sourceKind = sourceKind,
            sourceAssetId = assetId,
            sourceDisplayName = displayName,
            primaryAccentArgb = primaryArgb,
            secondaryAccentArgb = secondaryArgb,
            glassBorderArgb = glassBorderArgb,
            ambientAuraArgb = ambientAuraArgb,
            sampledPixelCount = sampledPixels,
            contrastRatioOnDarkSurface = ratio,
            harmonicNote = note,
        )
    }

    private fun clampForDarkGlassReadability(r: Int, g: Int, b: Int): Int {
        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255), hsv)
        hsv[1] = hsv[1].coerceIn(0.45f, 0.92f)
        hsv[2] = hsv[2].coerceIn(0.72f, 0.98f)
        return AndroidColor.HSVToColor(hsv)
    }

    private fun rotateHue(rgb: Int, degrees: Float): Int {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(rgb, hsv)
        hsv[0] = (hsv[0] + degrees) % 360f
        if (hsv[0] < 0f) hsv[0] += 360f
        hsv[1] = hsv[1].coerceIn(0.50f, 0.90f)
        hsv[2] = hsv[2].coerceIn(0.74f, 0.96f)
        return AndroidColor.HSVToColor(hsv)
    }

    private fun deterministicHueAccentForId(assetId: String, offsetDeg: Float): Int {
        val hash = assetId.hashCode().toLong() and 0x7FFFFFFFL
        val hue = ((hash % 360L).toFloat() + offsetDeg) % 360f
        return AndroidColor.HSVToColor(floatArrayOf(hue, 0.72f, 0.92f))
    }

    private fun relativeLuminance(rgb: Int): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel(AndroidColor.red(rgb))
        val g = channel(AndroidColor.green(rgb))
        val b = channel(AndroidColor.blue(rgb))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}
