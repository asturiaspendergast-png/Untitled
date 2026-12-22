package com.example.qaz.keyboard

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline Theme Packs for QAZ Pro Hacker Keyboard (Update Masterplan §3.7 / §6.3 / F0190–F0217).
 * Includes Hacker Dark, High Contrast, OLED Black, plus StitchReaper Violet & Cobalt firmware palettes.
 */
enum class QazProThemePack(
    val id: String,
    val displayName: String,
    val bgHex: String,
    val keyBgHex: String,
    val accentBgHex: String,
    val highlightBgHex: String,
    val lockedBgHex: String,
    val activeBgHex: String,
    val borderHex: String,
    val accentBorderHex: String,
    val highlightBorderHex: String,
    val textHex: String,
    val accentTextHex: String,
    val highlightTextHex: String,
    val lockedTextHex: String,
) {
    HACKER_DARK(
        id = "hacker-dark",
        displayName = "Hacker Dark",
        bgHex = "#070B14",
        keyBgHex = "#0F1726",
        accentBgHex = "#141E30",
        highlightBgHex = "#1C3B4E",
        lockedBgHex = "#00E5FF",
        activeBgHex = "#2A3E63",
        borderHex = "#23304A",
        accentBorderHex = "#B388FF",
        highlightBorderHex = "#00E5FF",
        textHex = "#E6F1FF",
        accentTextHex = "#C6A4FF",
        highlightTextHex = "#00E5FF",
        lockedTextHex = "#070B14",
    ),
    HIGH_CONTRAST(
        id = "high-contrast",
        displayName = "High Contrast",
        bgHex = "#000000",
        keyBgHex = "#121212",
        accentBgHex = "#1E1E1E",
        highlightBgHex = "#FFD600",
        lockedBgHex = "#FFFFFF",
        activeBgHex = "#00E5FF",
        borderHex = "#FFFFFF",
        accentBorderHex = "#FFD600",
        highlightBorderHex = "#FFFFFF",
        textHex = "#FFFFFF",
        accentTextHex = "#FFD600",
        highlightTextHex = "#000000",
        lockedTextHex = "#000000",
    ),
    OLED_BLACK(
        id = "oled-black",
        displayName = "OLED Black",
        bgHex = "#000000",
        keyBgHex = "#05070B",
        accentBgHex = "#0B101A",
        highlightBgHex = "#0E2430",
        lockedBgHex = "#00E5FF",
        activeBgHex = "#182A44",
        borderHex = "#1B2538",
        accentBorderHex = "#7C4DFF",
        highlightBorderHex = "#00E5FF",
        textHex = "#E2ECFF",
        accentTextHex = "#B388FF",
        highlightTextHex = "#00E5FF",
        lockedTextHex = "#000000",
    ),
    STITCHREAPER_VIOLET(
        id = "stitchreaper-violet",
        displayName = "StitchReaper Violet",
        bgHex = "#090616",
        keyBgHex = "#130D29",
        accentBgHex = "#1F1442",
        highlightBgHex = "#341B69",
        lockedBgHex = "#E040FB",
        activeBgHex = "#4B2696",
        borderHex = "#392466",
        accentBorderHex = "#E040FB",
        highlightBorderHex = "#00E5FF",
        textHex = "#F3E8FF",
        accentTextHex = "#E040FB",
        highlightTextHex = "#00E5FF",
        lockedTextHex = "#090616",
    ),
    STITCHREAPER_COBALT(
        id = "stitchreaper-cobalt",
        displayName = "StitchReaper Cobalt",
        bgHex = "#040A18",
        keyBgHex = "#0A1730",
        accentBgHex = "#0F244A",
        highlightBgHex = "#153A75",
        lockedBgHex = "#38BDF8",
        activeBgHex = "#1D4E99",
        borderHex = "#1E3A6E",
        accentBorderHex = "#38BDF8",
        highlightBorderHex = "#7DD3FC",
        textHex = "#E0F2FE",
        accentTextHex = "#7DD3FC",
        highlightTextHex = "#38BDF8",
        lockedTextHex = "#040A18",
    );

    companion object {
        fun fromId(id: String?): QazProThemePack =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
                ?: HACKER_DARK
    }
}

/**
 * Offline-only user preferences for QAZ Pro Hacker Keyboard (§3.7).
 * Key sound strictly defaults to OFF (`false`); haptics are optional (`true` by default);
 * macros M1–M4 are stored locally with zero network telemetry.
 */
data class QazProKeyboardPrefs(
    val themePack: QazProThemePack = QazProThemePack.HACKER_DARK,
    val hapticsEnabled: Boolean = true,
    val keySoundEnabled: Boolean = false,
    val largeKeyMode: Boolean = false,
    val hardwareModifierBarEnabled: Boolean = true,
    val macro1: String = DEFAULT_MACRO_1,
    val macro2: String = DEFAULT_MACRO_2,
    val macro3: String = DEFAULT_MACRO_3,
    val macro4: String = DEFAULT_MACRO_4,
    val layoutPosture: QazProLayoutPosture = QazProLayoutPosture.STANDARD_QWERTY,
) {
    fun macroForSlot(slot: Int): String = when (slot) {
        1 -> macro1
        2 -> macro2
        3 -> macro3
        4 -> macro4
        else -> ""
    }

    fun keyHeightDp(): Int = if (largeKeyMode) 54 else 48

    companion object {
        const val DEFAULT_MACRO_1 = "neofetch"
        const val DEFAULT_MACRO_2 = "ls -la"
        const val DEFAULT_MACRO_3 = "store"
        const val DEFAULT_MACRO_4 = "version"
        const val MAX_MACRO_LENGTH = 96
    }
}

/**
 * Offline SharedPreferences-backed configuration store shared live by `QazProImeService`
 * and `QazProKeyboardStudioScreen`.
 */
object QazProKeyboardSettingsStore {

    private const val PREFS_NAME = "qaz_pro_ime_prefs"
    private const val KEY_THEME_PACK = "theme_pack"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SOUND = "key_sound_enabled"
    private const val KEY_LARGE_KEY = "large_key_mode"
    private const val KEY_HW_MOD_BAR = "hardware_mod_bar_enabled"
    private const val KEY_MACRO_1 = "macro_1"
    private const val KEY_MACRO_2 = "macro_2"
    private const val KEY_MACRO_3 = "macro_3"
    private const val KEY_MACRO_4 = "macro_4"
    private const val KEY_LAYOUT_POSTURE = "layout_posture"

    /**
     * Long-press alternate symbol map on number & letter keys (Update Masterplan §3.3).
     */
    val LONG_PRESS_SYMBOLS: Map<String, String> = mapOf(
        "1" to "!",
        "2" to "@",
        "3" to "#",
        "4" to "$",
        "5" to "%",
        "6" to "^",
        "7" to "&",
        "8" to "*",
        "9" to "(",
        "0" to ")",
        "q" to "~",
        "w" to "`",
        "e" to "|",
        "r" to "\\",
        "t" to "/",
        "y" to "<",
        "u" to ">",
        "i" to "[",
        "o" to "]",
        "p" to "}",
        "a" to "-",
        "s" to "_",
        "d" to "=",
        "f" to "+",
        "g" to ":",
        "h" to ";",
        "j" to "'",
        "k" to "\"",
        "l" to "{",
        " " to ".",
    )

    private val _state = MutableStateFlow(QazProKeyboardPrefs())
    val state: StateFlow<QazProKeyboardPrefs> = _state.asStateFlow()

    @Volatile
    private var hydrated: Boolean = false

    fun hydrate(context: Context): QazProKeyboardPrefs {
        if (!hydrated) {
            val loaded = readSnapshot(context)
            _state.value = loaded
            hydrated = true
        }
        return _state.value
    }

    fun readSnapshot(context: Context): QazProKeyboardPrefs {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return QazProKeyboardPrefs(
            themePack = QazProThemePack.fromId(prefs.getString(KEY_THEME_PACK, null)),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            keySoundEnabled = prefs.getBoolean(KEY_SOUND, false),
            largeKeyMode = prefs.getBoolean(KEY_LARGE_KEY, false),
            hardwareModifierBarEnabled = prefs.getBoolean(KEY_HW_MOD_BAR, true),
            macro1 = sanitizeMacro(prefs.getString(KEY_MACRO_1, QazProKeyboardPrefs.DEFAULT_MACRO_1)),
            macro2 = sanitizeMacro(prefs.getString(KEY_MACRO_2, QazProKeyboardPrefs.DEFAULT_MACRO_2)),
            macro3 = sanitizeMacro(prefs.getString(KEY_MACRO_3, QazProKeyboardPrefs.DEFAULT_MACRO_3)),
            macro4 = sanitizeMacro(prefs.getString(KEY_MACRO_4, QazProKeyboardPrefs.DEFAULT_MACRO_4)),
            layoutPosture = QazProLayoutPosture.fromId(prefs.getString(KEY_LAYOUT_POSTURE, null)),
        )
    }

    fun setThemePack(context: Context, pack: QazProThemePack) {
        update(context) { it.copy(themePack = pack) }
    }

    fun setLayoutPosture(context: Context, posture: QazProLayoutPosture) {
        update(context) { it.copy(layoutPosture = posture) }
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        update(context) { it.copy(hapticsEnabled = enabled) }
    }

    fun setKeySoundEnabled(context: Context, enabled: Boolean) {
        update(context) { it.copy(keySoundEnabled = enabled) }
    }

    fun setLargeKeyMode(context: Context, enabled: Boolean) {
        update(context) { it.copy(largeKeyMode = enabled) }
    }

    fun setHardwareModifierBarEnabled(context: Context, enabled: Boolean) {
        update(context) { it.copy(hardwareModifierBarEnabled = enabled) }
    }

    fun setMacro(context: Context, slot: Int, rawValue: String) {
        val clean = sanitizeMacro(rawValue)
        update(context) { current ->
            when (slot) {
                1 -> current.copy(macro1 = clean)
                2 -> current.copy(macro2 = clean)
                3 -> current.copy(macro3 = clean)
                4 -> current.copy(macro4 = clean)
                else -> current
            }
        }
    }

    fun resetDefaults(context: Context) {
        val defaults = QazProKeyboardPrefs()
        _state.value = defaults
        hydrated = true
        persist(context, defaults)
    }

    internal fun resetForTest() {
        hydrated = false
        _state.value = QazProKeyboardPrefs()
    }

    private fun update(context: Context, transform: (QazProKeyboardPrefs) -> QazProKeyboardPrefs) {
        val base = if (hydrated) _state.value else readSnapshot(context)
        val next = transform(base)
        _state.value = next
        hydrated = true
        persist(context, next)
    }

    private fun persist(context: Context, prefsData: QazProKeyboardPrefs) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_PACK, prefsData.themePack.id)
            .putBoolean(KEY_HAPTICS, prefsData.hapticsEnabled)
            .putBoolean(KEY_SOUND, prefsData.keySoundEnabled)
            .putBoolean(KEY_LARGE_KEY, prefsData.largeKeyMode)
            .putBoolean(KEY_HW_MOD_BAR, prefsData.hardwareModifierBarEnabled)
            .putString(KEY_MACRO_1, prefsData.macro1)
            .putString(KEY_MACRO_2, prefsData.macro2)
            .putString(KEY_MACRO_3, prefsData.macro3)
            .putString(KEY_MACRO_4, prefsData.macro4)
            .putString(KEY_LAYOUT_POSTURE, prefsData.layoutPosture.id)
            .apply()
    }

    fun sanitizeMacro(raw: String?): String =
        raw.orEmpty()
            .replace("\r", "")
            .replace("\n", " ")
            .take(QazProKeyboardPrefs.MAX_MACRO_LENGTH)
}
