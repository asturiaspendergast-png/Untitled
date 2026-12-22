package com.example.qaz.engines

import android.content.Context
import androidx.annotation.DrawableRes
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persona target for custom virtual anime avatar eye customization.
 * QAZ and Vera Bishop maintain strictly independent eye selections.
 */
enum class QazAnimePersonaTarget(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val accentHex: Long,
) {
    QAZ(
        id = "qaz",
        displayName = "QAZ",
        subtitle = "Cyberdeck AI Companion",
        accentHex = 0xFF00E5FF,
    ),
    VERA_BISHOP(
        id = "vera_bishop",
        displayName = "Vera Bishop",
        subtitle = "Botanical Codex Archivist",
        accentHex = 0xFF00E676,
    ),
}

/**
 * Coordinates into the 14x12 (168-eye) custom anime eyes reference chart
 * (`R.drawable.img_avatar_anime_eyes_chart`).
 */
data class QazAnimeEyeCell(
    val row: Int,
    val col: Int,
) {
    val safeRow: Int get() = row.coerceIn(0, ROWS - 1)
    val safeCol: Int get() = col.coerceIn(0, COLS - 1)
    val index: Int get() = safeRow * COLS + safeCol
    val humanLabel: String get() = "R${safeRow + 1}·C${safeCol + 1} (#${index + 1})"

    companion object {
        const val COLS = 14
        const val ROWS = 12
        const val TOTAL_EYES = COLS * ROWS // 168

        fun fromIndex(index: Int): QazAnimeEyeCell {
            val clamped = index.coerceIn(0, TOTAL_EYES - 1)
            return QazAnimeEyeCell(row = clamped / COLS, col = clamped % COLS)
        }
    }
}

data class QazAnimeEyePreset(
    val id: String,
    val name: String,
    val cell: QazAnimeEyeCell,
    val recommendedFor: QazAnimePersonaTarget,
)

/**
 * Individual frame metadata & normalized crop rectangle inside the 3x3
 * StitchReaper OS 9-frame animated terminal sheet (`R.drawable.img_stitchreaper_anim_9frames`).
 */
data class QazStitchReaperAnimFrame(
    val frameNumber: Int, // 1..9
    val timestampLabel: String,
    val title: String,
    val gridRow: Int,
    val gridCol: Int,
) {
    /**
     * Normalized [left, top, right, bottom] inside the 1536x1024 9-frame contact sheet
     * tightly framing the glowing cyan terminal monitor panel (excluding text captions).
     */
    fun normalizedCropBounds(): FloatArray {
        val left = when (gridCol) {
            0 -> 0.005f
            1 -> 0.337f
            else -> 0.671f
        }
        val right = when (gridCol) {
            0 -> 0.329f
            1 -> 0.663f
            else -> 0.995f
        }
        val top = when (gridRow) {
            0 -> 0.006f
            1 -> 0.338f
            else -> 0.667f
        }
        val bottom = when (gridRow) {
            0 -> 0.304f
            1 -> 0.634f
            else -> 0.944f
        }
        return floatArrayOf(left, top, right, bottom)
    }
}

/**
 * Owner-supplied StitchReaper OS visual palette boards bundled in `res/drawable-nodpi/`.
 */
enum class QazStitchReaperPaletteBoard(
    val id: String,
    val title: String,
    val badge: String,
    val tagline: String,
    val accentHex: Long,
    @DrawableRes val drawableRes: Int,
    val isAnimatedSpriteSheet: Boolean = false,
) {
    ANIMATED_9FRAME_TERMINAL(
        id = "anim_9frame_terminal",
        title = "StitchReaper 9-Frame Loop",
        badge = "ANIM 4.0s",
        tagline = "9-frame live terminal boot, glitch, neofetch & stats sequence",
        accentHex = 0xFF00E5FF,
        drawableRes = R.drawable.img_stitchreaper_anim_9frames,
        isAnimatedSpriteSheet = true,
    ),
    TERMINAL_NEOFETCH_CYAN(
        id = "terminal_neofetch_cyan",
        title = "Terminal Neofetch Cyan",
        badge = "REAPER-DARK",
        tagline = "BUILD / CREATE / REAP · StitchReaper OS 1.0 Wayland shell palette",
        accentHex = 0xFF18FFFF,
        drawableRes = R.drawable.img_stitchreaper_terminal_welcome,
    ),
    UEFI_VIOLET_REAPER(
        id = "uefi_violet_reaper",
        title = "UEFI v1.0.0 Violet Reaper",
        badge = "UEFI 1.0",
        tagline = "STITCH · BUILD · REAP · REPEAT · Obsidian-violet cyberdeck firmware",
        accentHex = 0xFF9E6BFF,
        drawableRes = R.drawable.img_stitchreaper_uefi_violet,
    ),
    BIOS_COBALT_FIRMWARE(
        id = "bios_cobalt_firmware",
        title = "BIOS v0.3.0 Cobalt Setup",
        badge = "BIOS 0.3",
        tagline = "BUILD WITHOUT LIMITS · Deep cobalt-cyan hardware setup console",
        accentHex = 0xFF2979FF,
        drawableRes = R.drawable.img_stitchreaper_bios_cobalt,
    ),
    ;

    companion object {
        fun fromId(id: String?): QazStitchReaperPaletteBoard =
            entries.firstOrNull { it.id == id } ?: ANIMATED_9FRAME_TERMINAL
    }
}

data class QazAvatarVisualState(
    val qazEye: QazAnimeEyeCell = QazAvatarEyesCatalog.DEFAULT_QAZ_EYE,
    val veraEye: QazAnimeEyeCell = QazAvatarEyesCatalog.DEFAULT_VERA_EYE,
    val activePaletteBoard: QazStitchReaperPaletteBoard = QazStitchReaperPaletteBoard.ANIMATED_9FRAME_TERMINAL,
    val blinkAnimationEnabled: Boolean = true,
    val palettePlaybackPlaying: Boolean = true,
    val paletteSpeedMultiplier: Float = 1.0f,
) {
    fun eyeFor(target: QazAnimePersonaTarget): QazAnimeEyeCell = when (target) {
        QazAnimePersonaTarget.QAZ -> qazEye
        QazAnimePersonaTarget.VERA_BISHOP -> veraEye
    }
}

object QazAvatarEyesCatalog {

    val DEFAULT_QAZ_EYE = QazAnimeEyeCell(row = 0, col = 1)        // Luminous Cyber Sapphire
    val DEFAULT_VERA_EYE = QazAnimeEyeCell(row = 0, col = 5)       // Botanical Emerald Dragon-Slit

    val CURATED_PRESETS: List<QazAnimeEyePreset> = listOf(
        QazAnimeEyePreset("cyber_sapphire", "Cyber Sapphire", QazAnimeEyeCell(0, 1), QazAnimePersonaTarget.QAZ),
        QazAnimeEyePreset("amethyst_heart", "Amethyst Heart", QazAnimeEyeCell(0, 13), QazAnimePersonaTarget.QAZ),
        QazAnimeEyePreset("nebula_slit", "Nebula Cat-Slit", QazAnimeEyeCell(4, 5), QazAnimePersonaTarget.QAZ),
        QazAnimeEyePreset("neon_circuit", "Neon Circuit", QazAnimeEyeCell(1, 11), QazAnimePersonaTarget.QAZ),
        QazAnimeEyePreset("violet_starlight", "Violet Star", QazAnimeEyeCell(2, 9), QazAnimePersonaTarget.QAZ),
        QazAnimeEyePreset("emerald_dragon", "Emerald Dragon", QazAnimeEyeCell(0, 5), QazAnimePersonaTarget.VERA_BISHOP),
        QazAnimeEyePreset("crimson_heart", "Crimson Heart", QazAnimeEyeCell(3, 7), QazAnimePersonaTarget.VERA_BISHOP),
        QazAnimeEyePreset("solar_gold", "Solar Gold", QazAnimeEyeCell(0, 10), QazAnimePersonaTarget.VERA_BISHOP),
        QazAnimeEyePreset("jade_star", "Jade Compass", QazAnimeEyeCell(6, 2), QazAnimePersonaTarget.VERA_BISHOP),
        QazAnimeEyePreset("void_cobalt", "Void Cobalt", QazAnimeEyeCell(9, 7), QazAnimePersonaTarget.VERA_BISHOP),
        QazAnimeEyePreset("rose_heart", "Rose Heart", QazAnimeEyeCell(6, 13), QazAnimePersonaTarget.QAZ),
        QazAnimeEyePreset("celestial_prism", "Celestial Prism", QazAnimeEyeCell(11, 9), QazAnimePersonaTarget.VERA_BISHOP),
    )

    val ANIMATION_FRAMES: List<QazStitchReaperAnimFrame> = listOf(
        QazStitchReaperAnimFrame(1, "0.0s", "Initial Frame", 0, 0),
        QazStitchReaperAnimFrame(2, "0.5s", "Logo Glitch & Background Code", 0, 1),
        QazStitchReaperAnimFrame(3, "1.0s", "Type Command", 0, 2),
        QazStitchReaperAnimFrame(4, "1.5s", "Neofetch Output Appearing", 1, 0),
        QazStitchReaperAnimFrame(5, "2.0s", "Full Reveal", 1, 1),
        QazStitchReaperAnimFrame(6, "2.5s", "Steady State", 1, 2),
        QazStitchReaperAnimFrame(7, "3.0s", "Terminal Activity", 2, 0),
        QazStitchReaperAnimFrame(8, "3.5s", "System Stats Update", 2, 1),
        QazStitchReaperAnimFrame(9, "4.0s", "Loop Ready", 2, 2),
    )

    fun presetNameFor(cell: QazAnimeEyeCell): String =
        CURATED_PRESETS.firstOrNull { it.cell.safeRow == cell.safeRow && it.cell.safeCol == cell.safeCol }?.name
            ?: "Custom Eye ${cell.humanLabel}"
}

/**
 * Process-wide reactive store with SharedPreferences persistence for QAZ & Vera custom anime eyes
 * and StitchReaper OS animated palette boards.
 */
object QazAvatarVisualStore {
    private const val PREFS_NAME = "qaz_avatar_eyes_and_palette_prefs"
    private const val KEY_QAZ_EYE_INDEX = "qaz_eye_index"
    private const val KEY_VERA_EYE_INDEX = "vera_eye_index"
    private const val KEY_PALETTE_BOARD_ID = "active_palette_board_id"
    private const val KEY_BLINK_ENABLED = "blink_animation_enabled"
    private const val KEY_PLAYBACK_PLAYING = "palette_playback_playing"
    private const val KEY_PLAYBACK_SPEED = "palette_playback_speed"

    private val _state = MutableStateFlow(QazAvatarVisualState())
    val state: StateFlow<QazAvatarVisualState> = _state.asStateFlow()

    @Volatile
    private var hydrated = false

    fun hydrateIfNeeded(context: Context) {
        if (hydrated) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val qazIdx = prefs.getInt(KEY_QAZ_EYE_INDEX, QazAvatarEyesCatalog.DEFAULT_QAZ_EYE.index)
        val veraIdx = prefs.getInt(KEY_VERA_EYE_INDEX, QazAvatarEyesCatalog.DEFAULT_VERA_EYE.index)
        val boardId = prefs.getString(KEY_PALETTE_BOARD_ID, QazStitchReaperPaletteBoard.ANIMATED_9FRAME_TERMINAL.id)
        val blink = prefs.getBoolean(KEY_BLINK_ENABLED, true)
        val playing = prefs.getBoolean(KEY_PLAYBACK_PLAYING, true)
        val speed = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f).coerceIn(0.5f, 2.0f)
        _state.value = QazAvatarVisualState(
            qazEye = QazAnimeEyeCell.fromIndex(qazIdx),
            veraEye = QazAnimeEyeCell.fromIndex(veraIdx),
            activePaletteBoard = QazStitchReaperPaletteBoard.fromId(boardId),
            blinkAnimationEnabled = blink,
            palettePlaybackPlaying = playing,
            paletteSpeedMultiplier = speed,
        )
        hydrated = true
    }

    fun selectEye(context: Context, target: QazAnimePersonaTarget, cell: QazAnimeEyeCell) {
        val safeCell = QazAnimeEyeCell(cell.safeRow, cell.safeCol)
        val updated = when (target) {
            QazAnimePersonaTarget.QAZ -> _state.value.copy(qazEye = safeCell)
            QazAnimePersonaTarget.VERA_BISHOP -> _state.value.copy(veraEye = safeCell)
        }
        _state.value = updated
        hydrated = true
        persist(context, updated)
    }

    fun selectPaletteBoard(context: Context, board: QazStitchReaperPaletteBoard) {
        val updated = _state.value.copy(activePaletteBoard = board)
        _state.value = updated
        hydrated = true
        persist(context, updated)
    }

    fun setBlinkEnabled(context: Context, enabled: Boolean) {
        val updated = _state.value.copy(blinkAnimationEnabled = enabled)
        _state.value = updated
        hydrated = true
        persist(context, updated)
    }

    fun setPalettePlaying(context: Context, playing: Boolean) {
        val updated = _state.value.copy(palettePlaybackPlaying = playing)
        _state.value = updated
        hydrated = true
        persist(context, updated)
    }

    fun setPaletteSpeed(context: Context, speedMultiplier: Float) {
        val clamped = speedMultiplier.coerceIn(0.5f, 2.0f)
        val updated = _state.value.copy(paletteSpeedMultiplier = clamped)
        _state.value = updated
        hydrated = true
        persist(context, updated)
    }

    fun resetDefaults(context: Context) {
        val defaults = QazAvatarVisualState()
        _state.value = defaults
        hydrated = true
        persist(context, defaults)
    }

    internal fun resetForTest() {
        hydrated = false
        _state.value = QazAvatarVisualState()
    }

    private fun persist(context: Context, value: QazAvatarVisualState) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_QAZ_EYE_INDEX, value.qazEye.index)
            .putInt(KEY_VERA_EYE_INDEX, value.veraEye.index)
            .putString(KEY_PALETTE_BOARD_ID, value.activePaletteBoard.id)
            .putBoolean(KEY_BLINK_ENABLED, value.blinkAnimationEnabled)
            .putBoolean(KEY_PLAYBACK_PLAYING, value.palettePlaybackPlaying)
            .putFloat(KEY_PLAYBACK_SPEED, value.paletteSpeedMultiplier)
            .apply()
    }
}
