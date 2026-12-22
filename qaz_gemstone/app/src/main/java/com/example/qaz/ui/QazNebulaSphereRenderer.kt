package com.example.qaz.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.QazIconCatalog
import com.example.qaz.model.QazNebulaGlassSpec
import com.example.qaz.theme.QazBubbleAssetCache
import com.example.qaz.theme.QazThemePackageManager

/**
 * Unified optical glass sphere renderer for QAZ Nebula Glass / Vita Holo Bubble Deck (Phase 03).
 *
 * Layered construction shared across app bubbles and folder orbs:
 * 1) Subtle localized ambient glow (omitted in HIGH_CONTRAST_LOW_GLOW & MONOCHROME) + drop shadow
 * 2) Clear/tinted glass body with subtle internal haze or restrained Carbon Starfield particles
 * 3) Deep indigo/navy inner lens keeping inner artwork legible on bright wallpapers
 * 4) Inner artwork slot (layered PNG medallion, custom SAF bitmap, dynamic monogram, or 2x2 folder cluster)
 * 5) Crisp Fresnel rim dispersion localized to edge + shared upper-left softbox & lower-right bounce dot
 *
 * Zero continuous idle animation loops (static at rest).
 */
@Composable
fun QazNebulaGlassSphere(
    size: Dp,
    materialPreset: GlassMaterialPreset,
    contrastMode: GlassContrastMode = GlassContrastMode.STANDARD,
    primaryAccent: Color = Color(materialPreset.primaryHex),
    secondaryAccent: Color = Color(materialPreset.secondaryHex),
    sphereCoreTint: Color? = null,
    isHighlighted: Boolean = false,
    sheenPhase: Float = -1f,
    rimRefractionShift: Float = 0f,
    sheenReverse: Boolean = false,
    modifier: Modifier = Modifier,
    innerContent: @Composable BoxScope.(innerDiameter: Dp) -> Unit,
) {
    val effectivePrimary = when (contrastMode) {
        GlassContrastMode.MONOCHROME -> Color(0xFFE6ECF5)
        GlassContrastMode.HIGH_CONTRAST_LOW_GLOW -> primaryAccent
        else -> primaryAccent
    }
    val effectiveSecondary = when (contrastMode) {
        GlassContrastMode.MONOCHROME -> Color(0xFF9AA7BD)
        else -> secondaryAccent
    }
    val innerDiameter = size * 0.72f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        // Layer 1-3: Back glass body, haze/particles, and deep indigo inner lens
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawNebulaGlassBackLayers(
                materialPreset = materialPreset,
                contrastMode = contrastMode,
                primary = effectivePrimary,
                secondary = effectiveSecondary,
                sphereCoreTint = sphereCoreTint,
                isHighlighted = isHighlighted,
            )
        }

        // Layer 4: Inner artwork (wrapped existing QAZ medallion PNG, custom SAF bitmap, or folder mini-cluster)
        Box(
            modifier = Modifier
                .size(innerDiameter)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            innerContent(innerDiameter)
        }

        // Layer 5: Localized Fresnel iridescent rim, upper-left softbox reflection, lower-right dot & tap sheen
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawNebulaGlassFrontSpecularLayers(
                materialPreset = materialPreset,
                contrastMode = contrastMode,
                primary = effectivePrimary,
                secondary = effectiveSecondary,
                isHighlighted = isHighlighted,
                sheenPhase = sheenPhase,
                rimRefractionShift = rimRefractionShift,
                sheenReverse = sheenReverse,
            )
        }
    }
}

/**
 * Renders the layered inner medallion PNG (from drawable-nodpi or custom SAF pack via bounded cache)
 * clipped cleanly inside the Nebula Glass inner indigo lens.
 */
@Composable
fun QazLayeredInnerMedallion(
    iconKey: String,
    themeId: String,
    contrastMode: GlassContrastMode,
    diameter: Dp,
    contentDescription: String?,
) {
    val context = LocalContext.current
    val customBitmap = remember(iconKey, themeId) {
        val customFile = QazThemePackageManager.customAssetFile(context, themeId, iconKey)
        if (customFile != null) QazBubbleAssetCache.getOrLoadDrawable(context, iconKey, themeId) else null
    }
    val colorFilter = remember(contrastMode) {
        when (contrastMode) {
            GlassContrastMode.MONOCHROME -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            else -> null
        }
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape),
        )
    } else {
        Image(
            painter = painterResource(id = QazIconCatalog.drawableForKey(iconKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape),
        )
    }
}

fun DrawScope.drawNebulaGlassBackLayers(
    materialPreset: GlassMaterialPreset,
    contrastMode: GlassContrastMode,
    primary: Color,
    secondary: Color,
    sphereCoreTint: Color? = null,
    isHighlighted: Boolean = false,
) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h / 2f)
    val r = minOf(w, h) * QazNebulaGlassSpec.OUTER_RADIUS_FRACTION

    // Soft ambient halo omitted in low-glow / reduced / monochrome accessibility modes
    if (contrastMode == GlassContrastMode.STANDARD) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = if (isHighlighted) 0.42f else 0.22f),
                    secondary.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = c,
                radius = r * 1.18f,
            ),
            radius = r * 1.18f,
            center = c,
        )
    }

    // Contact shadow underneath sphere
    drawCircle(
        color = Color.Black.copy(alpha = if (contrastMode == GlassContrastMode.HIGH_CONTRAST_LOW_GLOW) 0.58f else 0.40f),
        radius = r * 1.02f,
        center = Offset(c.x, c.y + h * 0.042f),
    )

    // Clear spherical outer body with subtle radial refraction
    val bodyCore = sphereCoreTint ?: Color(0xAA081430)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = materialPreset.bodyTopAlpha),
                bodyCore,
                Color(0xDD050B1D),
            ),
            center = Offset(w * 0.34f, h * 0.30f),
            radius = r * 1.42f,
        ),
        radius = r,
        center = c,
    )

    // Internal refractive haze (Holo Prism / Pearl Frost / Fluid Nebula)
    if (materialPreset.hasNebulaHaze && contrastMode == GlassContrastMode.STANDARD) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondary.copy(alpha = materialPreset.hazeStrength * 0.55f),
                    primary.copy(alpha = materialPreset.hazeStrength * 0.28f),
                    Color.Transparent,
                ),
                center = Offset(c.x + r * 0.22f, c.y + r * 0.18f),
                radius = r * 0.85f,
            ),
            radius = r * 0.92f,
            center = c,
        )
    }

    // Deep indigo / navy inner lens behind the icon medallion for wallpaper-independent contrast (103)
    val lensColor = when (contrastMode) {
        GlassContrastMode.HIGH_CONTRAST_LOW_GLOW, GlassContrastMode.MONOCHROME -> Color(0xF0050A18)
        else -> Color(0xFF060E27).copy(alpha = materialPreset.lensAlpha)
    }
    drawCircle(
        color = lensColor,
        radius = r * QazNebulaGlassSpec.INNER_LENS_FRACTION,
        center = c,
    )

    // Optional suspended star specks for Carbon Starfield & Fluid Nebula (static at rest)
    if (materialPreset.hasParticles && contrastMode == GlassContrastMode.STANDARD) {
        val specks = listOf(
            Triple(0.28f, 0.26f, 0.018f),
            Triple(0.70f, 0.24f, 0.014f),
            Triple(0.75f, 0.64f, 0.016f),
            Triple(0.24f, 0.68f, 0.013f),
            Triple(0.56f, 0.19f, 0.012f),
        )
        specks.forEach { (fx, fy, fr) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = (w * fr).coerceAtLeast(1.0f),
                center = Offset(w * fx, h * fy),
            )
        }
    }
}

fun DrawScope.drawNebulaGlassFrontSpecularLayers(
    materialPreset: GlassMaterialPreset,
    contrastMode: GlassContrastMode,
    primary: Color,
    secondary: Color,
    isHighlighted: Boolean = false,
    sheenPhase: Float = -1f,
    rimRefractionShift: Float = 0f,
    sheenReverse: Boolean = false,
) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h / 2f)
    val r = minOf(w, h) * QazNebulaGlassSpec.OUTER_RADIUS_FRACTION
    val strokeW = when {
        isHighlighted -> (w * 0.055f).coerceAtLeast(3.0f)
        contrastMode == GlassContrastMode.REDUCED_DETAIL -> 1.6f
        else -> (w * 0.042f).coerceAtLeast(2.2f)
    }

    // Localized Fresnel rim dispersion (with optional brief Load Reveal refraction shift; static at rest)
    val baseRimColors = when (contrastMode) {
        GlassContrastMode.MONOCHROME -> listOf(
            Color.White.copy(alpha = 0.92f),
            Color(0xFFB5C0D0),
            Color(0xFF4F5A6E),
            Color.White.copy(alpha = 0.92f),
        )
        GlassContrastMode.HIGH_CONTRAST_LOW_GLOW -> listOf(
            Color.White.copy(alpha = 0.96f),
            primary,
            Color.White.copy(alpha = 0.96f),
        )
        GlassContrastMode.REDUCED_DETAIL -> listOf(
            primary.copy(alpha = 0.85f),
            secondary.copy(alpha = 0.85f),
            primary.copy(alpha = 0.85f),
        )
        else -> listOf(
            primary.copy(alpha = materialPreset.rimAlpha),
            Color(0xD939E5B6), // teal dispersion band
            secondary.copy(alpha = materialPreset.rimAlpha),
            Color(0xD9FF4DB8), // restrained magenta lower dispersion
            Color(0xFFEAF6FF),
            primary.copy(alpha = materialPreset.rimAlpha),
        )
    }
    val rimColors = if (rimRefractionShift > 0.01f && baseRimColors.size >= 4) {
        val shift = ((rimRefractionShift * baseRimColors.size).toInt()) % baseRimColors.size
        List(baseRimColors.size) { idx -> baseRimColors[(idx + shift) % baseRimColors.size] }
    } else {
        baseRimColors
    }
    drawCircle(
        brush = Brush.sweepGradient(colors = rimColors, center = c),
        radius = r,
        center = c,
        style = Stroke(width = strokeW),
    )

    if (contrastMode != GlassContrastMode.REDUCED_DETAIL) {
        // Fine inner Fresnel rim refraction ring
        drawCircle(
            color = Color.White.copy(alpha = if (isHighlighted) 0.44f else 0.24f),
            radius = r * 0.91f,
            center = c,
            style = Stroke(width = if (isHighlighted) 1.6f else 1.0f),
        )

        // Shared upper-left white softbox reflection signature (105)
        drawArc(
            color = Color(materialPreset.highlightHex).copy(alpha = 0.82f),
            startAngle = QazNebulaGlassSpec.UPPER_LEFT_SOFTBOX_START_DEG,
            sweepAngle = QazNebulaGlassSpec.UPPER_LEFT_SOFTBOX_SWEEP_DEG,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.84f, c.y - r * 0.84f),
            size = Size(r * 1.68f, r * 1.68f),
            style = Stroke(width = (w * 0.042f).coerceAtLeast(1.8f), cap = StrokeCap.Round),
        )

        // Subtle secondary specular bounce dot in opposite lower-right quadrant (106)
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = (w * 0.026f).coerceAtLeast(1.6f),
            center = Offset(c.x + r * QazNebulaGlassSpec.LOWER_RIGHT_BOUNCE_X, c.y + r * QazNebulaGlassSpec.LOWER_RIGHT_BOUNCE_Y),
        )
    }

    // Stage A (broad diagonal) or Stage B (reverse specular path) sweep — strictly inactive at rest
    if (sheenPhase in -0.4f..1.4f) {
        val sx = if (sheenReverse) (1f - sheenPhase) * w else sheenPhase * w
        val syStart = if (sheenReverse) h else 0f
        val syEnd = if (sheenReverse) 0f else h
        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (sheenReverse) 0.40f else 0.32f),
                    (if (sheenReverse) secondary else primary).copy(alpha = 0.28f),
                    Color.Transparent,
                ),
                start = Offset(sx - w * 0.28f, syStart),
                end = Offset(sx + w * 0.28f, syEnd),
            ),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = true,
            topLeft = Offset(c.x - r * 0.88f, c.y - r * 0.88f),
            size = Size(r * 1.76f, r * 1.76f),
        )
    }
}

