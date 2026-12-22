package com.example.qaz.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import com.example.R

enum class WallpaperAspectTarget(
    val label: String,
    val aspectRatio: Float,
) {
    PORTRAIT_PHONE("Portrait 9:19.5", 9f / 19.5f),
    LANDSCAPE_16_9("Landscape 16:9", 16f / 9f),
    TABLET_16_10("Tablet 16:10", 16f / 10f),
    EXPANDED_4_3("Expanded 4:3", 4f / 3f),
}

enum class WallpaperContrastPreset(val label: String, val scrimAlpha: Float, val backdropHex: Long) {
    DARK_DEFAULT("Dark Wallpaper", 0.30f, 0xFF070A12L),
    BRIGHT_DAYLIGHT("Bright Screen", 0.56f, 0xFFCBD8ECL),
    HIGH_CONTRAST("High Contrast", 0.72f, 0xFF03050AL),
}

data class WallpaperAssetMetadata(
    val id: String,
    val title: String,
    @param:DrawableRes val drawableRes: Int,
    val widthPx: Int,
    val heightPx: Int,
    val resolutionTierLabel: String, // Full HD vs HD (never mislabeled 4K unless authored at 3840x2160)
    val focalX: Float, // -1f..1f horizontal focal bias
    val focalY: Float, // -1f..1f vertical focal bias
    val calmDarkTopAlpha: Float,
    val calmDarkBottomAlpha: Float,
)

data class WallpaperCropSpec(
    val metadata: WallpaperAssetMetadata,
    val alignment: Alignment,
    val topScrimAlpha: Float,
    val middleScrimAlpha: Float,
    val bottomScrimAlpha: Float,
)

/**
 * Aspect-aware focal-point crop engine (Roadmap 135, 136, 137, 139, 150).
 * Honestly tags 1920x1080 assets as Full HD and 1279x720 assets as HD (never claims native 4K).
 */
object QazWallpaperCropEngine {

    val catalog: List<WallpaperAssetMetadata> = listOf(
        WallpaperAssetMetadata(
            id = "midnight",
            title = "Midnight Signal",
            drawableRes = R.drawable.qaz_wallpaper_midnight,
            widthPx = 1920,
            heightPx = 1080,
            resolutionTierLabel = "Full HD 1920×1080",
            focalX = 0.0f,
            focalY = -0.10f,
            calmDarkTopAlpha = 0.36f,
            calmDarkBottomAlpha = 0.48f,
        ),
        WallpaperAssetMetadata(
            id = "classic",
            title = "Classic Neon",
            drawableRes = R.drawable.qaz_wallpaper_classic,
            widthPx = 1920,
            heightPx = 1080,
            resolutionTierLabel = "Full HD 1920×1080",
            focalX = 0.0f,
            focalY = -0.05f,
            calmDarkTopAlpha = 0.38f,
            calmDarkBottomAlpha = 0.50f,
        ),
        WallpaperAssetMetadata(
            id = "neon_fuji",
            title = "Neon District Fuji",
            drawableRes = R.drawable.qaz_wallpaper_neon_fuji,
            widthPx = 1279,
            heightPx = 720,
            resolutionTierLabel = "HD 1279×720",
            focalX = 0.06f,
            focalY = -0.18f,
            calmDarkTopAlpha = 0.42f,
            calmDarkBottomAlpha = 0.54f,
        ),
        WallpaperAssetMetadata(
            id = "neon_cat",
            title = "QAZ & Companion Cat",
            drawableRes = R.drawable.qaz_wallpaper_neon_cat,
            widthPx = 1279,
            heightPx = 720,
            resolutionTierLabel = "HD 1279×720",
            focalX = -0.12f,
            focalY = -0.12f,
            calmDarkTopAlpha = 0.40f,
            calmDarkBottomAlpha = 0.52f,
        ),
        WallpaperAssetMetadata(
            id = "neon_district",
            title = "Neon District Remaster",
            drawableRes = R.drawable.img_neon_district_remaster_1797381375840,
            widthPx = 1920,
            heightPx = 1080,
            resolutionTierLabel = "Full HD Remaster",
            focalX = 0.0f,
            focalY = -0.06f,
            calmDarkTopAlpha = 0.34f,
            calmDarkBottomAlpha = 0.46f,
        ),
    )

    fun metadataFor(wallpaperFamily: String): WallpaperAssetMetadata =
        catalog.firstOrNull { it.id.equals(wallpaperFamily, ignoreCase = true) } ?: catalog.first()

    fun targetForViewport(widthDp: Float, heightDp: Float): WallpaperAspectTarget {
        if (widthDp <= 0f || heightDp <= 0f) return WallpaperAspectTarget.PORTRAIT_PHONE
        val ratio = widthDp / heightDp
        return when {
            ratio < 0.85f -> WallpaperAspectTarget.PORTRAIT_PHONE
            ratio < 1.45f -> WallpaperAspectTarget.EXPANDED_4_3
            ratio < 1.68f -> WallpaperAspectTarget.TABLET_16_10
            else -> WallpaperAspectTarget.LANDSCAPE_16_9
        }
    }

    fun cropFor(
        wallpaperFamily: String,
        target: WallpaperAspectTarget,
        contrastMode: GlassContrastMode = GlassContrastMode.STANDARD,
    ): WallpaperCropSpec {
        val meta = metadataFor(wallpaperFamily)
        val sourceRatio = meta.widthPx.toFloat() / meta.heightPx.toFloat()
        val biasX = when {
            target.aspectRatio < sourceRatio -> (meta.focalX * 0.85f).coerceIn(-0.9f, 0.9f)
            else -> (meta.focalX * 0.35f).coerceIn(-0.9f, 0.9f)
        }
        val biasY = when {
            target == WallpaperAspectTarget.PORTRAIT_PHONE -> (meta.focalY - 0.08f).coerceIn(-0.9f, 0.9f)
            else -> meta.focalY.coerceIn(-0.9f, 0.9f)
        }
        val scrimBoost = when (contrastMode) {
            GlassContrastMode.HIGH_CONTRAST_LOW_GLOW, GlassContrastMode.MONOCHROME -> 0.22f
            else -> 0.0f
        }
        return WallpaperCropSpec(
            metadata = meta,
            alignment = BiasAlignment(biasX, biasY),
            topScrimAlpha = (meta.calmDarkTopAlpha + scrimBoost).coerceAtMost(0.76f),
            middleScrimAlpha = (0.16f + scrimBoost).coerceAtMost(0.58f),
            bottomScrimAlpha = (meta.calmDarkBottomAlpha + scrimBoost).coerceAtMost(0.82f),
        )
    }
}
