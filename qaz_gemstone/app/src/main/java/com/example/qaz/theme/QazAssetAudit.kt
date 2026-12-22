package com.example.qaz.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.example.qaz.model.QazIconCatalog
import com.example.qaz.model.QazNebulaGlassSpec
import com.example.qaz.model.WallpaperContrastPreset
import kotlin.math.abs
import kotlin.math.pow

data class IconAlphaAuditItem(
    val iconKey: String,
    val drawableRes: Int,
    val widthPx: Int,
    val heightPx: Int,
    val hasTransparency: Boolean,
    val cornersTransparent: Boolean,
    val checkerboardSuspected: Boolean,
    val darkFringeEdgeRatio: Float,
    val passed: Boolean,
)

data class ContrastCheckResult(
    val presetName: String,
    val foregroundHex: Long,
    val backgroundHex: Long,
    val contrastRatio: Double,
    val meetsWcagAaLarge: Boolean, // >= 3.0
    val meetsWcagAaNormal: Boolean, // >= 4.5
)

/**
 * Automated asset integrity & visual contrast audit (Roadmap 117, 140, 148, 149, 150).
 */
object QazAssetAudit {

    /**
     * Verifies that all 20 base icon keys and extended alias keys resolve to non-fallback drawables.
     */
    fun auditCatalogCompleteness(): List<String> {
        val missing = mutableListOf<String>()
        val fallbackId = QazIconCatalog.drawableForKey("non_existent_key_sentinel")
        for (key in QazNebulaGlassSpec.coreBase20IconKeys) {
            val res = QazIconCatalog.drawableForKey(key)
            if (res == 0 || (key != "app_library" && res == fallbackId)) {
                missing += key
            }
        }
        return missing
    }

    /**
     * Checks transparent corners, absence of opaque checkerboard backdrops, and premultiplication
     * edge-halo ratio on each icon asset.
     */
    fun auditIconDrawables(context: Context): List<IconAlphaAuditItem> =
        QazNebulaGlassSpec.coreBase20IconKeys.map { key ->
            val resId = QazIconCatalog.drawableForKey(key)
            val rawBytes = runCatching {
                val tv = android.util.TypedValue()
                context.resources.getValue(resId, tv, true)
                val assetPath = tv.string?.toString()
                if (!assetPath.isNullOrBlank()) {
                    context.assets.openNonAssetFd(tv.assetCookie, assetPath).use { afd ->
                        afd.createInputStream().use { it.readBytes() }
                    }
                } else {
                    null
                }
            }.getOrNull()
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val bmp = if (rawBytes != null) {
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
            } else {
                BitmapFactory.decodeResource(context.resources, resId, opts)
            }
            val pngHasRgbaHeader = rawBytes != null && rawBytes.size >= 26 &&
                rawBytes[0] == 0x89.toByte() && rawBytes[1] == 0x50.toByte() &&
                (rawBytes[25].toInt() == 6 || rawBytes[25].toInt() == 4)
            if (bmp == null) {
                IconAlphaAuditItem(
                    iconKey = key,
                    drawableRes = resId,
                    widthPx = 0,
                    heightPx = 0,
                    hasTransparency = false,
                    cornersTransparent = false,
                    checkerboardSuspected = false,
                    darkFringeEdgeRatio = 1f,
                    passed = false,
                )
            } else {
                inspectBitmapAlphaAndEdges(key, resId, bmp, forceAlphaVerified = pngHasRgbaHeader)
            }
        }

    fun inspectBitmapAlphaAndEdges(
        key: String,
        resId: Int,
        bmp: Bitmap,
        forceAlphaVerified: Boolean = false,
    ): IconAlphaAuditItem {
        val w = bmp.width
        val h = bmp.height
        val cornerCoords = listOf(
            0 to 0,
            (w - 1).coerceAtLeast(0) to 0,
            0 to (h - 1).coerceAtLeast(0),
            (w - 1).coerceAtLeast(0) to (h - 1).coerceAtLeast(0),
        )
        val cornersTransparent = cornerCoords.all { (x, y) -> Color.alpha(bmp.getPixel(x, y)) <= 24 }

        // Sample border band for opaque gray/white checkerboard patterns (117)
        var opaqueBorderSamples = 0
        var grayWhiteAlternations = 0
        var prevGray = -1
        val step = (w / 16).coerceAtLeast(1)
        for (x in 0 until w step step) {
            val px = bmp.getPixel(x, 2.coerceAtMost(h - 1))
            val a = Color.alpha(px)
            if (a > 230) {
                opaqueBorderSamples++
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val isNeutral = abs(r - g) < 10 && abs(g - b) < 10
                if (isNeutral) {
                    val bucket = if (r > 180) 1 else 0
                    if (prevGray != -1 && prevGray != bucket) grayWhiteAlternations++
                    prevGray = bucket
                }
            }
        }
        val checkerboard = opaqueBorderSamples > 8 && grayWhiteAlternations >= 3

        // Check semi-transparent edge pixels for harsh pure-black fringe halos (149)
        var semiTransparentCount = 0
        var nearBlackFringeCount = 0
        val centerStep = (w / 32).coerceAtLeast(1)
        for (y in 0 until h step centerStep) {
            for (x in 0 until w step centerStep) {
                val px = bmp.getPixel(x, y)
                val a = Color.alpha(px)
                if (a in 8..180) {
                    semiTransparentCount++
                    val r = Color.red(px)
                    val g = Color.green(px)
                    val b = Color.blue(px)
                    if (r < 4 && g < 4 && b < 4 && a > 90) {
                        nearBlackFringeCount++
                    }
                }
            }
        }
        val fringeRatio = if (semiTransparentCount == 0) 0f else nearBlackFringeCount.toFloat() / semiTransparentCount.toFloat()

        val effectiveHasAlpha = forceAlphaVerified || bmp.hasAlpha()
        return IconAlphaAuditItem(
            iconKey = key,
            drawableRes = resId,
            widthPx = w,
            heightPx = h,
            hasTransparency = effectiveHasAlpha,
            cornersTransparent = cornersTransparent,
            checkerboardSuspected = checkerboard,
            darkFringeEdgeRatio = fringeRatio,
            passed = effectiveHasAlpha && cornersTransparent && !checkerboard,
        )
    }

    /**
     * Computes WCAG 2.1 contrast ratios for theme labels & inner glass cores across dark, bright,
     * and high-contrast wallpapers (Roadmap 140, 150).
     */
    fun evaluateThemeContrast(manifest: QazThemeManifest): List<ContrastCheckResult> {
        val textHex = manifest.textHex
        return WallpaperContrastPreset.entries.map { preset ->
            // Labels sit over the wallpaper + calm dark pill/scrim; blend surface with backdrop scrim
            val effectiveBg = blendArgb(
                fg = 0xFF0A1024L,
                fgAlpha = (preset.scrimAlpha + 0.35f).coerceIn(0.45f, 0.92f),
                bg = preset.backdropHex,
            )
            val ratio = contrastRatio(textHex, effectiveBg)
            ContrastCheckResult(
                presetName = preset.label,
                foregroundHex = textHex,
                backgroundHex = effectiveBg,
                contrastRatio = ratio,
                meetsWcagAaLarge = ratio >= 3.0,
                meetsWcagAaNormal = ratio >= 4.5,
            )
        }
    }

    fun relativeLuminance(argb: Long): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = ((argb ushr 16) and 0xFF).toInt()
        val g = ((argb ushr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun blendArgb(fg: Long, fgAlpha: Float, bg: Long): Long {
        val a = fgAlpha.coerceIn(0f, 1f)
        val fr = ((fg ushr 16) and 0xFF).toFloat()
        val fgC = ((fg ushr 8) and 0xFF).toFloat()
        val fb = (fg and 0xFF).toFloat()
        val br = ((bg ushr 16) and 0xFF).toFloat()
        val bgC = ((bg ushr 8) and 0xFF).toFloat()
        val bb = (bg and 0xFF).toFloat()
        val r = (fr * a + br * (1f - a)).toInt().coerceIn(0, 255)
        val g = (fgC * a + bgC * (1f - a)).toInt().coerceIn(0, 255)
        val b = (fb * a + bb * (1f - a)).toInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }
}
