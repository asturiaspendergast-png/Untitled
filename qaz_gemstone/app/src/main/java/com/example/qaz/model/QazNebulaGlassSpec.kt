package com.example.qaz.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazViolet

/**
 * Canonical visual specification & material system for QAZ GEMSTONE (Phase 03):
 * QAZ Nebula Glass / Vita Holo Bubble Deck.
 *
 * Keeps shared spherical geometry, dark indigo inner lens (legible over bright wallpapers),
 * cyan/teal/violet/magenta Fresnel rim dispersion localized to the outer edge,
 * upper-left softbox specular reflection + smaller opposite lower bounce dot,
 * and strict semantic color discipline (amber/gold reserved for diagnostics/rescue/power/updates).
 */
object QazNebulaGlassSpec {
    const val SPEC_NAME = "QAZ Nebula Glass / Vita Holo Bubble Deck"
    const val SPEC_VERSION = "1.0.0"

    // Shared optical geometry constants across every icon & folder bubble
    const val OUTER_RADIUS_FRACTION = 0.46f
    const val INNER_LENS_FRACTION = 0.77f
    const val UPPER_LEFT_SOFTBOX_START_DEG = 205f
    const val UPPER_LEFT_SOFTBOX_SWEEP_DEG = 72f
    const val LOWER_RIGHT_BOUNCE_X = 0.56f
    const val LOWER_RIGHT_BOUNCE_Y = 0.62f

    // Canonical 20 base semantic icon keys matching res/drawable-nodpi/qaz_icon_*.png
    val coreBase20IconKeys: List<String> = listOf(
        "ai_lab",
        "app_library",
        "browser",
        "developer",
        "devices",
        "diagnostics",
        "files",
        "games",
        "help",
        "home",
        "learning",
        "media",
        "network",
        "power",
        "rescue",
        "settings",
        "storage",
        "system",
        "terminal",
        "updates",
    )

    val extendedAliasKeys: List<String> = listOf(
        "qaz_companion",
        "messenger",
        "android_apps",
        "music",
    )
}

enum class GlassMaterialPreset(
    val label: String,
    val description: String,
    val bodyTopAlpha: Float,
    val lensAlpha: Float,
    val rimAlpha: Float,
    val primaryHex: Long,
    val secondaryHex: Long,
    val highlightHex: Long,
    val hasParticles: Boolean,
    val hasNebulaHaze: Boolean,
    val hazeStrength: Float,
) {
    CLEAR_LENS(
        label = "Clear Lens",
        description = "Crystal transparent outer shell with deep navy core & cool edge",
        bodyTopAlpha = 0.24f,
        lensAlpha = 0.76f,
        rimAlpha = 0.88f,
        primaryHex = 0xFF70D8FFL,
        secondaryHex = 0xFF4C8CFFFFL,
        highlightHex = 0xFFFFFFFFL,
        hasParticles = false,
        hasNebulaHaze = false,
        hazeStrength = 0.14f,
    ),
    HOLO_PRISM(
        label = "Holo Prism",
        description = "Iridescent cyan, teal, violet & magenta Fresnel rim dispersion",
        bodyTopAlpha = 0.30f,
        lensAlpha = 0.78f,
        rimAlpha = 0.96f,
        primaryHex = 0xFF2EE8FFL,
        secondaryHex = 0xFFB85CFFFFL,
        highlightHex = 0xFFE8FAFFL,
        hasParticles = false,
        hasNebulaHaze = true,
        hazeStrength = 0.22f,
    ),
    PEARL_FROST(
        label = "Pearl Frost",
        description = "Soft milky optical frost with pastel pink/violet rim",
        bodyTopAlpha = 0.36f,
        lensAlpha = 0.72f,
        rimAlpha = 0.86f,
        primaryHex = 0xFFF4B6FFL,
        secondaryHex = 0xFF9384FFFFL,
        highlightHex = 0xFFFFF4FFL,
        hasParticles = false,
        hasNebulaHaze = true,
        hazeStrength = 0.32f,
    ),
    CARBON_STARFIELD(
        label = "Carbon Starfield",
        description = "Dark smoke glass with restrained crisp star specks & silver bevel",
        bodyTopAlpha = 0.38f,
        lensAlpha = 0.88f,
        rimAlpha = 0.90f,
        primaryHex = 0xFF9CE0FFL,
        secondaryHex = 0xFF7888B8L,
        highlightHex = 0xFFE6F0FFL,
        hasParticles = true,
        hasNebulaHaze = false,
        hazeStrength = 0.16f,
    ),
    FLUID_NEBULA(
        label = "Fluid Nebula",
        description = "Suspended refractive nebula cloud, deep blue core & fine light trails",
        bodyTopAlpha = 0.32f,
        lensAlpha = 0.80f,
        rimAlpha = 0.92f,
        primaryHex = 0xFF39E5B6L,
        secondaryHex = 0xFF3A86FFL,
        highlightHex = 0xFFD9FFF5L,
        hasParticles = true,
        hasNebulaHaze = true,
        hazeStrength = 0.30f,
    ),
    AMBER_SIGNAL(
        label = "Amber Signal",
        description = "Clear optical glass with high-visibility amber & coral warning accents",
        bodyTopAlpha = 0.28f,
        lensAlpha = 0.82f,
        rimAlpha = 0.94f,
        primaryHex = 0xFFFFB648L,
        secondaryHex = 0xFFFF6E54L,
        highlightHex = 0xFFFFF3DBL,
        hasParticles = false,
        hasNebulaHaze = true,
        hazeStrength = 0.20f,
    );

    companion object {
        fun fromNameOrDefault(name: String?): GlassMaterialPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: HOLO_PRISM
    }
}

enum class GlassContrastMode(
    val label: String,
    val description: String,
) {
    STANDARD(
        label = "Standard",
        description = "Full QAZ Nebula Glass depth, Fresnel rim & softbox reflections",
    ),
    HIGH_CONTRAST_LOW_GLOW(
        label = "High Contrast",
        description = "Low-glow opaque dark lens & crisp high-contrast rim for bright screens",
    ),
    REDUCED_DETAIL(
        label = "Reduced Detail",
        description = "Clean crisp vector glyph & minimal rim for small quick-action controls",
    ),
    MONOCHROME(
        label = "Monochrome",
        description = "High-contrast grayscale silhouette for accessibility contrast modes",
    );

    companion object {
        fun fromNameOrDefault(name: String?): GlassContrastMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: STANDARD
    }
}

data class SemanticPaletteEntry(
    val primary: Color,
    val secondary: Color,
    val moduleGroup: String,
    val preferredMaterial: GlassMaterialPreset,
)

/**
 * Semantic module color mapping (Roadmap 124 & 125).
 * Amber/gold tones are reserved strictly for diagnostics, warning, rescue, power, and updates.
 */
object QazSemanticPaletteMap {

    fun paletteFor(iconKey: String): SemanticPaletteEntry = when (iconKey) {
        "terminal" -> SemanticPaletteEntry(QazCyan, QazViolet, "Terminal", GlassMaterialPreset.HOLO_PRISM)
        "developer" -> SemanticPaletteEntry(QazEmerald, QazCyan, "Developer", GlassMaterialPreset.CARBON_STARFIELD)
        "files", "storage" -> SemanticPaletteEntry(Color(0xFF38B6FF), QazEmerald, "Files", GlassMaterialPreset.CLEAR_LENS)
        "system", "devices", "settings", "home" -> SemanticPaletteEntry(Color(0xFF66C7FF), Color(0xFF6F84FF), "System", GlassMaterialPreset.CLEAR_LENS)
        "power" -> SemanticPaletteEntry(QazCoral, QazAmber, "Power", GlassMaterialPreset.AMBER_SIGNAL)
        "diagnostics", "rescue", "updates" -> SemanticPaletteEntry(QazAmber, QazCoral, "Diagnostics & Rescue", GlassMaterialPreset.AMBER_SIGNAL)
        "media", "music", "games" -> SemanticPaletteEntry(QazMagenta, QazViolet, "Media", GlassMaterialPreset.FLUID_NEBULA)
        "learning", "help" -> SemanticPaletteEntry(QazEmerald, Color(0xFF6CE5B1), "Learning", GlassMaterialPreset.PEARL_FROST)
        "ai_lab", "qaz_companion" -> SemanticPaletteEntry(QazViolet, QazCyan, "AI & Companion", GlassMaterialPreset.FLUID_NEBULA)
        "network", "browser", "messenger" -> SemanticPaletteEntry(QazCyan, QazEmerald, "Network & Social", GlassMaterialPreset.HOLO_PRISM)
        "android_apps" -> SemanticPaletteEntry(QazEmerald, Color(0xFF3A86FF), "Android Apps", GlassMaterialPreset.CLEAR_LENS)
        else -> SemanticPaletteEntry(QazCyan, QazViolet, "Utility", GlassMaterialPreset.CLEAR_LENS)
    }

    fun isWarningAmberKey(iconKey: String): Boolean =
        iconKey in setOf("diagnostics", "rescue", "updates", "power")
}
