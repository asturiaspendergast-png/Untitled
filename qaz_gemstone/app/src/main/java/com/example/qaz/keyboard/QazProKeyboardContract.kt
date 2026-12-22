package com.example.qaz.keyboard

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager

/**
 * Sticky modifier latch state for the QAZ Pro Hacker Keyboard (Update Masterplan 2026-12-16 §3.3).
 */
enum class QazProModifierMode {
    OFF,
    ONE_SHOT,
    LOCKED,
}

enum class QazProModifierKey {
    CTRL,
    ALT,
    SHIFT,
    META,
    FN,
}

enum class QazProLayer {
    QWERTY,
    SYMBOLS,
    FN,
}

/**
 * Negotiated terminal key encoding protocol (§3.4).
 * Modern encodings are emitted ONLY when explicitly negotiated by the running terminal app;
 * ordinary text fields and default sessions remain on `LEGACY_XTERM`.
 */
enum class QazKeyEncodingProtocol(val label: String) {
    LEGACY_XTERM("Legacy xterm"),
    XTERM_MODIFY_OTHER_KEYS("modifyOtherKeys"),
    KITTY_DISAMBIGUATE("Kitty CSI u"),
}

/**
 * Pure Kotlin sticky modifier state machine shared by QazProImeService and unit tests.
 */
data class QazProModifierState(
    val ctrl: QazProModifierMode = QazProModifierMode.OFF,
    val alt: QazProModifierMode = QazProModifierMode.OFF,
    val shift: QazProModifierMode = QazProModifierMode.OFF,
    val meta: QazProModifierMode = QazProModifierMode.OFF,
    val fn: QazProModifierMode = QazProModifierMode.OFF,
) {
    fun modeOf(key: QazProModifierKey): QazProModifierMode = when (key) {
        QazProModifierKey.CTRL -> ctrl
        QazProModifierKey.ALT -> alt
        QazProModifierKey.SHIFT -> shift
        QazProModifierKey.META -> meta
        QazProModifierKey.FN -> fn
    }

    fun isActive(key: QazProModifierKey): Boolean = modeOf(key) != QazProModifierMode.OFF

    /**
     * Tap cycles OFF -> ONE_SHOT -> LOCKED -> OFF so users never need a simultaneous two-finger chord.
     */
    fun cycleTap(key: QazProModifierKey): QazProModifierState {
        val next = when (modeOf(key)) {
            QazProModifierMode.OFF -> QazProModifierMode.ONE_SHOT
            QazProModifierMode.ONE_SHOT -> QazProModifierMode.LOCKED
            QazProModifierMode.LOCKED -> QazProModifierMode.OFF
        }
        return when (key) {
            QazProModifierKey.CTRL -> copy(ctrl = next)
            QazProModifierKey.ALT -> copy(alt = next)
            QazProModifierKey.SHIFT -> copy(shift = next)
            QazProModifierKey.META -> copy(meta = next)
            QazProModifierKey.FN -> copy(fn = next)
        }
    }

    /**
     * Releases ONE_SHOT modifiers after a key stroke while keeping LOCKED modifiers active.
     */
    fun consumeOneShot(): QazProModifierState = copy(
        ctrl = if (ctrl == QazProModifierMode.ONE_SHOT) QazProModifierMode.OFF else ctrl,
        alt = if (alt == QazProModifierMode.ONE_SHOT) QazProModifierMode.OFF else alt,
        shift = if (shift == QazProModifierMode.ONE_SHOT) QazProModifierMode.OFF else shift,
        meta = if (meta == QazProModifierMode.ONE_SHOT) QazProModifierMode.OFF else meta,
        fn = if (fn == QazProModifierMode.ONE_SHOT) QazProModifierMode.OFF else fn,
    )

    fun clearAll(): QazProModifierState = QazProModifierState()

    fun toAndroidMetaState(): Int {
        var flags = 0
        if (ctrl != QazProModifierMode.OFF) flags = flags or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (alt != QazProModifierMode.OFF) flags = flags or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        if (shift != QazProModifierMode.OFF) flags = flags or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        if (meta != QazProModifierMode.OFF) flags = flags or KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
        return flags
    }

    /**
     * Standard xterm / Kitty modifier parameter: `1 + bitmask`
     * (shift=1, alt=2, ctrl=4, super/meta=8). Returns `1` when no modifier is held.
     */
    fun csiModifierParam(): Int {
        var bits = 0
        if (shift != QazProModifierMode.OFF) bits = bits or 1
        if (alt != QazProModifierMode.OFF) bits = bits or 2
        if (ctrl != QazProModifierMode.OFF) bits = bits or 4
        if (meta != QazProModifierMode.OFF) bits = bits or 8
        return 1 + bits
    }

    fun hasProtocolModifiers(): Boolean = csiModifierParam() > 1

    fun statusBadge(): String {
        val parts = mutableListOf<String>()
        fun add(name: String, mode: QazProModifierMode) {
            when (mode) {
                QazProModifierMode.ONE_SHOT -> parts += name
                QazProModifierMode.LOCKED -> parts += "$name[LOCK]"
                QazProModifierMode.OFF -> Unit
            }
        }
        add("CTRL", ctrl)
        add("ALT", alt)
        add("SHIFT", shift)
        add("META", meta)
        add("FN", fn)
        return if (parts.isEmpty()) "READY" else parts.joinToString("+")
    }
}

/**
 * Normalized keybridge output action (§3.4).
 * Never commits raw escape strings as text into ordinary text fields.
 */
sealed class QazProKeyAction {
    data class CommitText(val text: String) : QazProKeyAction()
    data class HardwareKey(
        val keyCode: Int,
        val metaState: Int = 0,
        val terminalBytes: ByteArray = ByteArray(0),
        val displayLabel: String = "",
    ) : QazProKeyAction() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is HardwareKey) return false
            return keyCode == other.keyCode &&
                metaState == other.metaState &&
                terminalBytes.contentEquals(other.terminalBytes) &&
                displayLabel == other.displayLabel
        }

        override fun hashCode(): Int {
            var result = keyCode
            result = 31 * result + metaState
            result = 31 * result + terminalBytes.contentHashCode()
            result = 31 * result + displayLabel.hashCode()
            return result
        }
    }
}

/**
 * Deterministic keybridge chord resolver shared across IME, Terminal & unit tests (§3.3–§3.4).
 */
object QazProKeybridgeResolver {

    fun resolveKey(
        logicalKey: String,
        modifiers: QazProModifierState,
        protocol: QazKeyEncodingProtocol = QazKeyEncodingProtocol.LEGACY_XTERM,
    ): Pair<QazProKeyAction, QazProModifierState> {
        val nextMods = modifiers.consumeOneShot()
        val upper = logicalKey.uppercase()
        val modParam = modifiers.csiModifierParam()
        val hasMod = modParam > 1

        fun csi1ModifiedOrLegacy(letter: Char, legacy: String): ByteArray =
            if (hasMod) "\u001B[1;${modParam}$letter".toByteArray() else legacy.toByteArray()

        fun tildeModifiedOrLegacy(num: Int, legacy: String): ByteArray =
            if (hasMod) "\u001B[${num};${modParam}~".toByteArray() else legacy.toByteArray()

        // Dedicated non-printable & navigation keys (always hardware KeyEvent + negotiated terminal bytes)
        val specialAction: QazProKeyAction.HardwareKey? = when (upper) {
            "ESC" -> {
                val bytes = when (protocol) {
                    QazKeyEncodingProtocol.KITTY_DISAMBIGUATE ->
                        if (hasMod) "\u001B[27;${modParam}u".toByteArray() else "\u001B[27u".toByteArray()
                    else -> byteArrayOf(0x1B)
                }
                QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_ESCAPE, modifiers.toAndroidMetaState(), bytes, "ESC")
            }
            "TAB" -> {
                val bytes = when {
                    protocol == QazKeyEncodingProtocol.KITTY_DISAMBIGUATE && hasMod ->
                        "\u001B[9;${modParam}u".toByteArray()
                    protocol == QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS && hasMod ->
                        "\u001B[27;${modParam};9~".toByteArray()
                    else -> byteArrayOf(0x09)
                }
                QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_TAB, modifiers.toAndroidMetaState(), bytes, "TAB")
            }
            "ENTER" -> {
                val bytes = when {
                    protocol == QazKeyEncodingProtocol.KITTY_DISAMBIGUATE && hasMod ->
                        "\u001B[13;${modParam}u".toByteArray()
                    protocol == QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS && hasMod ->
                        "\u001B[27;${modParam};13~".toByteArray()
                    else -> byteArrayOf(0x0D)
                }
                QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_ENTER, modifiers.toAndroidMetaState(), bytes, "ENTER")
            }
            "BKSP" -> {
                val bytes = when {
                    protocol == QazKeyEncodingProtocol.KITTY_DISAMBIGUATE && hasMod ->
                        "\u001B[127;${modParam}u".toByteArray()
                    protocol == QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS && hasMod ->
                        "\u001B[27;${modParam};127~".toByteArray()
                    else -> byteArrayOf(0x7F)
                }
                QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_DEL, modifiers.toAndroidMetaState(), bytes, "BKSP")
            }
            "DEL" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_FORWARD_DEL, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(3, "\u001B[3~"), "DEL")
            "INS" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_INSERT, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(2, "\u001B[2~"), "INS")
            "UP" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_DPAD_UP, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('A', "\u001B[A"), "UP")
            "DOWN" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_DPAD_DOWN, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('B', "\u001B[B"), "DOWN")
            "RIGHT" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_DPAD_RIGHT, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('C', "\u001B[C"), "RIGHT")
            "LEFT" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_DPAD_LEFT, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('D', "\u001B[D"), "LEFT")
            "HOME" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_MOVE_HOME, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('H', "\u001B[H"), "HOME")
            "END" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_MOVE_END, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('F', "\u001B[F"), "END")
            "PGUP" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_PAGE_UP, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(5, "\u001B[5~"), "PGUP")
            "PGDN" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_PAGE_DOWN, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(6, "\u001B[6~"), "PGDN")
            "F1" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F1, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('P', "\u001BOP"), "F1")
            "F2" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F2, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('Q', "\u001BOQ"), "F2")
            "F3" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F3, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('R', "\u001BOR"), "F3")
            "F4" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F4, modifiers.toAndroidMetaState(), csi1ModifiedOrLegacy('S', "\u001BOS"), "F4")
            "F5" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F5, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(15, "\u001B[15~"), "F5")
            "F6" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F6, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(17, "\u001B[17~"), "F6")
            "F7" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F7, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(18, "\u001B[18~"), "F7")
            "F8" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F8, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(19, "\u001B[19~"), "F8")
            "F9" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F9, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(20, "\u001B[20~"), "F9")
            "F10" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F10, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(21, "\u001B[21~"), "F10")
            "F11" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F11, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(23, "\u001B[23~"), "F11")
            "F12" -> QazProKeyAction.HardwareKey(KeyEvent.KEYCODE_F12, modifiers.toAndroidMetaState(), tildeModifiedOrLegacy(24, "\u001B[24~"), "F12")
            else -> null
        }
        if (specialAction != null) {
            return specialAction to nextMods
        }

        // Ctrl+letter / Ctrl+punctuation control chords (legacy 0x01..0x1F or negotiated Kitty / modifyOtherKeys)
        if (modifiers.isActive(QazProModifierKey.CTRL) && logicalKey.length == 1) {
            val ch = logicalKey[0]
            val keyCode = androidKeyCodeForChar(ch)
            val baseCp = ch.lowercaseChar().code
            val ctrlByte = ctrlByteFor(ch)
            when (protocol) {
                QazKeyEncodingProtocol.KITTY_DISAMBIGUATE -> {
                    val seq = "\u001B[${baseCp};${modParam}u"
                    return QazProKeyAction.HardwareKey(
                        keyCode = keyCode,
                        metaState = modifiers.toAndroidMetaState(),
                        terminalBytes = seq.toByteArray(),
                        displayLabel = "Ctrl+${ch.uppercaseChar()} [kitty]",
                    ) to nextMods
                }
                QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS -> {
                    val cp = if (modifiers.isActive(QazProModifierKey.SHIFT) && ch.isLetter()) {
                        ch.uppercaseChar().code
                    } else {
                        baseCp
                    }
                    val seq = "\u001B[27;${modParam};${cp}~"
                    return QazProKeyAction.HardwareKey(
                        keyCode = keyCode,
                        metaState = modifiers.toAndroidMetaState(),
                        terminalBytes = seq.toByteArray(),
                        displayLabel = "Ctrl+${ch.uppercaseChar()} [mok2]",
                    ) to nextMods
                }
                QazKeyEncodingProtocol.LEGACY_XTERM -> {
                    if (ctrlByte != null) {
                        return QazProKeyAction.HardwareKey(
                            keyCode = keyCode,
                            metaState = modifiers.toAndroidMetaState(),
                            terminalBytes = byteArrayOf(ctrlByte),
                            displayLabel = "Ctrl+${ch.uppercaseChar()}",
                        ) to nextMods
                    }
                }
            }
        }

        // Alt+letter classic escape prefix or negotiated modern sequence
        if (modifiers.isActive(QazProModifierKey.ALT) && logicalKey.length == 1) {
            val ch = logicalKey[0]
            val emittedChar = if (modifiers.isActive(QazProModifierKey.SHIFT)) ch.uppercaseChar() else ch.lowercaseChar()
            val bytes = when (protocol) {
                QazKeyEncodingProtocol.KITTY_DISAMBIGUATE ->
                    "\u001B[${ch.lowercaseChar().code};${modParam}u".toByteArray()
                QazKeyEncodingProtocol.XTERM_MODIFY_OTHER_KEYS ->
                    "\u001B[27;${modParam};${emittedChar.code}~".toByteArray()
                QazKeyEncodingProtocol.LEGACY_XTERM ->
                    byteArrayOf(0x1B, emittedChar.code.toByte())
            }
            return QazProKeyAction.HardwareKey(
                keyCode = androidKeyCodeForChar(ch),
                metaState = modifiers.toAndroidMetaState(),
                terminalBytes = bytes,
                displayLabel = "Alt+$emittedChar",
            ) to nextMods
        }

        // Printable character commit
        val printable = if (logicalKey.length == 1 && logicalKey[0].isLetter()) {
            if (modifiers.isActive(QazProModifierKey.SHIFT)) logicalKey.uppercase() else logicalKey.lowercase()
        } else {
            logicalKey
        }
        return QazProKeyAction.CommitText(printable) to nextMods
    }

    fun ctrlByteFor(ch: Char): Byte? {
        val up = ch.uppercaseChar()
        return when {
            up in 'A'..'Z' -> (up.code - 'A'.code + 1).toByte() // 0x01..0x1A
            ch == '[' -> 0x1B.toByte()
            ch == '\\' -> 0x1C.toByte()
            ch == ']' -> 0x1D.toByte()
            ch == '^' -> 0x1E.toByte()
            ch == '_' -> 0x1F.toByte()
            else -> null
        }
    }

    private fun androidKeyCodeForChar(ch: Char): Int {
        val up = ch.uppercaseChar()
        return when {
            up in 'A'..'Z' -> KeyEvent.KEYCODE_A + (up.code - 'A'.code)
            up in '0'..'9' -> KeyEvent.KEYCODE_0 + (up.code - '0'.code)
            ch == '[' -> KeyEvent.KEYCODE_LEFT_BRACKET
            ch == '\\' -> KeyEvent.KEYCODE_BACKSLASH
            ch == ']' -> KeyEvent.KEYCODE_RIGHT_BRACKET
            ch == '-' || ch == '_' -> KeyEvent.KEYCODE_MINUS
            else -> KeyEvent.KEYCODE_UNKNOWN
        }
    }
}

/**
 * Runtime IME descriptor for Gboard discovery without any hardcoded service component name (§3.6).
 */
data class QazProImeDescriptor(
    val id: String,
    val packageName: String,
    val label: String,
)

object QazProGboardDiscovery {
    const val GBOARD_PACKAGE = "com.google.android.inputmethod.latin"

    fun findGboard(enabledImes: List<QazProImeDescriptor>): QazProImeDescriptor? =
        enabledImes.firstOrNull { it.packageName == GBOARD_PACKAGE }

    fun findQazPro(enabledImes: List<QazProImeDescriptor>, appPackageName: String): QazProImeDescriptor? =
        enabledImes.firstOrNull { it.packageName == appPackageName && it.id.contains("QazProImeService") }

    fun queryEnabledImes(context: Context): List<QazProImeDescriptor> {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return emptyList()
        val pm = context.packageManager
        return runCatching {
            imm.enabledInputMethodList.map { info ->
                QazProImeDescriptor(
                    id = info.id,
                    packageName = info.packageName,
                    label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(info.packageName),
                )
            }
        }.getOrDefault(emptyList())
    }
}

enum class QazProSwitchOutcome {
    SWITCHED_TO_GBOARD,
    CYCLED_NEXT_IME,
    OPENED_SYSTEM_PICKER,
    OPENED_IME_SETTINGS,
}

/**
 * Native Android switching controller (§3.2, §3.6).
 * Strictly follows Android's non-root IME security boundaries:
 * - Active IME can call `switchInputMethod(gboardId)` or `switchToNextInputMethod(false)`.
 * - Ordinary app opens `InputMethodManager.showInputMethodPicker()` or `Settings.ACTION_INPUT_METHOD_SETTINGS`.
 */
class QazProSwitchController(
    private val switchToImeId: (String) -> Boolean,
    private val shouldOfferNextIme: () -> Boolean,
    private val switchToNextIme: (Boolean) -> Boolean,
    private val showSystemPicker: () -> Boolean,
    private val openImeSettings: () -> Boolean,
) {
    var customSwitcherButtonVisible: Boolean = true
        private set

    fun onCustomImeSwitcherButtonRequestedVisible(visible: Boolean) {
        customSwitcherButtonVisible = visible
    }

    fun switchToGboardOrFallback(enabledImes: List<QazProImeDescriptor>): QazProSwitchOutcome {
        val gboard = QazProGboardDiscovery.findGboard(enabledImes)
        if (gboard != null && switchToImeId(gboard.id)) {
            return QazProSwitchOutcome.SWITCHED_TO_GBOARD
        }
        if (showSystemPicker()) {
            return QazProSwitchOutcome.OPENED_SYSTEM_PICKER
        }
        openImeSettings()
        return QazProSwitchOutcome.OPENED_IME_SETTINGS
    }

    fun handleGlobeKey(): QazProSwitchOutcome {
        if (shouldOfferNextIme() && switchToNextIme(false)) {
            return QazProSwitchOutcome.CYCLED_NEXT_IME
        }
        if (showSystemPicker()) {
            return QazProSwitchOutcome.OPENED_SYSTEM_PICKER
        }
        openImeSettings()
        return QazProSwitchOutcome.OPENED_IME_SETTINGS
    }

    companion object {
        fun buildImeSettingsIntent(): Intent =
            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        fun openSystemInputMethodPicker(context: Context): Boolean {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
            return runCatching {
                imm.showInputMethodPicker()
                true
            }.getOrDefault(false)
        }

        fun openSystemInputMethodSettings(context: Context): Boolean =
            runCatching {
                context.startActivity(buildImeSettingsIntent())
                true
            }.getOrDefault(false)
    }
}

enum class QazProLayoutPosture(
    val id: String,
    val displayName: String,
    val shortLabel: String,
) {
    STANDARD_QWERTY("standard", "Standard QWERTY", "Standard"),
    ONE_HANDED_LEFT("one-handed-left", "One-Handed Left", "1H Left"),
    ONE_HANDED_RIGHT("one-handed-right", "One-Handed Right", "1H Right"),
    SPLIT_TABLET("split-tablet", "Split Tablet", "Split");

    companion object {
        fun fromId(id: String?): QazProLayoutPosture =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
                ?: STANDARD_QWERTY
    }
}

/**
 * Deterministic P4 layout coverage & collision audit report (§3.8, P4-01, P4-02, P4-05).
 */
data class QazProValidationReport(
    val passed: Boolean,
    val letterCount: Int,
    val digitCount: Int,
    val modifierCount: Int,
    val arrowCount: Int,
    val functionKeyCount: Int,
    val navigationKeyCount: Int,
    val missingSymbols: List<String>,
    val duplicateConflicts: List<String>,
) {
    fun formatSummary(): String = buildString {
        appendLine("COVERAGE STATUS   : ${if (passed) "PASS" else "FAIL"}")
        appendLine("Letters (a-z)     : $letterCount / 26")
        appendLine("Digits (0-9)      : $digitCount / 10")
        appendLine("Modifiers         : $modifierCount / 5 (CTRL, ALT, SHIFT, META, FN)")
        appendLine("Arrows            : $arrowCount / 4 (LEFT, DOWN, UP, RIGHT)")
        appendLine("Fn Cluster        : $functionKeyCount / 12 (F1..F12)")
        appendLine("Navigation        : $navigationKeyCount / 8 (ESC, TAB, HOME, END, PGUP, PGDN, INS, DEL)")
        appendLine("Duplicate Clashes : ${duplicateConflicts.size}")
        if (missingSymbols.isNotEmpty()) {
            appendLine("Missing           : ${missingSymbols.joinToString(", ")}")
        }
        if (duplicateConflicts.isNotEmpty()) {
            appendLine("Conflicts         : ${duplicateConflicts.joinToString(", ")}")
        }
    }
}

/**
 * Canonical action-ID tables shared by QazProImeService and P4 validator so every required key
 * exists across QWERTY / Symbols / Fn layers with zero per-layer action collisions.
 */
object QazProLayoutValidator {

    val TERMINAL_ROW_ACTIONS: List<String> = listOf(
        "ESC", "MOD_CTRL", "MOD_ALT", "TAB", "LEFT", "DOWN", "UP", "RIGHT", "SWITCH_GBOARD",
    )

    val BOTTOM_ROW_ACTIONS: List<String> = listOf(
        "LAYER_FN", "LAYER_SYMBOLS", "SWITCH_NEXT", " ", "/", "ENTER",
    )

    val QWERTY_LAYER_ROWS: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("MOD_SHIFT", "z", "x", "c", "v", "b", "n", "m", "BKSP"),
    )

    val SYMBOLS_LAYER_ROWS: List<List<String>> = listOf(
        listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")"),
        listOf("~", "`", "-", "_", "=", "+", "[", "]", "{", "}"),
        listOf("|", "\\", "=>", ":", ";", "'", "\"", "<", ">", "?"),
        listOf("LAYER_QWERTY", ",", ".", "&&", "||", "->", "BKSP"),
    )

    val FN_LAYER_ROWS: List<List<String>> = listOf(
        (1..6).map { "F$it" },
        (7..12).map { "F$it" },
        listOf("HOME", "END", "PGUP", "PGDN", "INS", "DEL"),
        listOf("MOD_META", "MACRO_1", "MACRO_2", "MACRO_3", "MACRO_4"),
    )

    fun canonicalLayerMap(): Map<QazProLayer, List<List<String>>> = mapOf(
        QazProLayer.QWERTY to listOf(TERMINAL_ROW_ACTIONS) + QWERTY_LAYER_ROWS + listOf(BOTTOM_ROW_ACTIONS),
        QazProLayer.SYMBOLS to listOf(TERMINAL_ROW_ACTIONS) + SYMBOLS_LAYER_ROWS + listOf(BOTTOM_ROW_ACTIONS),
        QazProLayer.FN to listOf(TERMINAL_ROW_ACTIONS) + FN_LAYER_ROWS + listOf(BOTTOM_ROW_ACTIONS),
    )

    fun validateAll(
        layers: Map<QazProLayer, List<List<String>>> = canonicalLayerMap(),
    ): QazProValidationReport {
        val duplicateConflicts = mutableListOf<String>()
        val allActions = mutableSetOf<String>()

        layers.forEach { (layer, rows) ->
            val seen = mutableSetOf<String>()
            rows.flatten().forEach { actionId ->
                allActions += actionId
                if (!seen.add(actionId)) {
                    duplicateConflicts += "${layer.name}:$actionId"
                }
            }
        }

        val requiredLetters = ('a'..'z').map { it.toString() }
        val requiredDigits = ('0'..'9').map { it.toString() }
        val requiredModifiers = listOf("MOD_CTRL", "MOD_ALT", "MOD_SHIFT", "MOD_META", "LAYER_FN")
        val requiredArrows = listOf("LEFT", "DOWN", "UP", "RIGHT")
        val requiredFn = (1..12).map { "F$it" }
        val requiredNav = listOf("ESC", "TAB", "HOME", "END", "PGUP", "PGDN", "INS", "DEL")

        val letterCount = requiredLetters.count { it in allActions }
        val digitCount = requiredDigits.count { it in allActions }
        val modifierCount = requiredModifiers.count { it in allActions }
        val arrowCount = requiredArrows.count { it in allActions }
        val functionKeyCount = requiredFn.count { it in allActions }
        val navigationKeyCount = requiredNav.count { it in allActions }

        val missing = buildList {
            requiredLetters.filterNot { it in allActions }.forEach { add("letter:$it") }
            requiredDigits.filterNot { it in allActions }.forEach { add("digit:$it") }
            requiredModifiers.filterNot { it in allActions }.forEach { add("modifier:$it") }
            requiredArrows.filterNot { it in allActions }.forEach { add("arrow:$it") }
            requiredFn.filterNot { it in allActions }.forEach { add("fn:$it") }
            requiredNav.filterNot { it in allActions }.forEach { add("nav:$it") }
        }

        val passed = missing.isEmpty() && duplicateConflicts.isEmpty()
        return QazProValidationReport(
            passed = passed,
            letterCount = letterCount,
            digitCount = digitCount,
            modifierCount = modifierCount,
            arrowCount = arrowCount,
            functionKeyCount = functionKeyCount,
            navigationKeyCount = navigationKeyCount,
            missingSymbols = missing,
            duplicateConflicts = duplicateConflicts,
        )
    }
}

/**
 * Snapshot of active editor & clipboard privacy posture for P6–P8 hardening (§3.5, §3.7).
 */
data class QazProPrivacyInspection(
    val isPasswordField: Boolean = false,
    val noPersonalizedLearning: Boolean = true,
    val writingToolsAllowed: Boolean = false,
    val sensitiveClipboardMasked: Boolean = false,
    val badgeLabel: String = "OFFLINE · NO LOGGING",
)

/**
 * Privacy guardrails for QAZ Pro IME (§3.5, §3.7, F0403–F0450):
 * - Password-field detection hides long-press hints & disables learning.
 * - Honors `IME_FLAG_NO_PERSONALIZED_LEARNING`.
 * - Honors Android 16 `EditorInfo.isWritingToolsEnabled()` so AI writing tools never rewrite passwords or terminals.
 * - Masks sensitive clipboard previews via `ClipDescription.EXTRA_IS_SENSITIVE`.
 */
object QazProInputPrivacyPolicy {
    private const val EXTRA_IS_SENSITIVE_COMPAT = "android.content.extra.IS_SENSITIVE"

    fun isPasswordField(editorInfo: EditorInfo?): Boolean {
        val inputType = editorInfo?.inputType ?: return false
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (klass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    fun requestsNoPersonalizedLearning(editorInfo: EditorInfo?): Boolean {
        val options = editorInfo?.imeOptions ?: return true
        return (options and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
    }

    fun isWritingToolsAllowed(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null || isPasswordField(editorInfo)) return false
        if (requestsNoPersonalizedLearning(editorInfo)) return false
        val isTextClass = (editorInfo.inputType and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT
        if (!isTextClass) return false
        return if (Build.VERSION.SDK_INT >= 36) {
            runCatching { editorInfo.isWritingToolsEnabled }.getOrDefault(false)
        } else {
            false
        }
    }

    fun isClipboardEntrySensitive(description: ClipDescription?): Boolean {
        val extras = description?.extras ?: return false
        val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ClipDescription.EXTRA_IS_SENSITIVE
        } else {
            EXTRA_IS_SENSITIVE_COMPAT
        }
        return extras.getBoolean(key, false)
    }

    fun inspectEditorPrivacy(
        editorInfo: EditorInfo?,
        clipDescription: ClipDescription? = null,
    ): QazProPrivacyInspection {
        val password = isPasswordField(editorInfo)
        val noLearning = requestsNoPersonalizedLearning(editorInfo)
        val writingTools = isWritingToolsAllowed(editorInfo)
        val sensitiveClip = isClipboardEntrySensitive(clipDescription)
        val badge = when {
            password -> "PRIVATE FIELD · NO PREVIEW"
            sensitiveClip -> "SENSITIVE CLIP MASKED"
            noLearning -> "OFFLINE · NO LEARNING"
            else -> "OFFLINE · NO LOGGING"
        }
        return QazProPrivacyInspection(
            isPasswordField = password,
            noPersonalizedLearning = noLearning,
            writingToolsAllowed = writingTools,
            sensitiveClipboardMasked = sensitiveClip,
            badgeLabel = badge,
        )
    }
}
