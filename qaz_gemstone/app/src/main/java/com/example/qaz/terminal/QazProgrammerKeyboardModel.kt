package com.example.qaz.terminal

/**
 * Pure Kotlin state machine for the QAZ Programmer Keyboard.
 * Supports 5 layout layers, sticky/locked modifiers (CTRL, ALT, SHIFT, FN, CAPS),
 * VT100 escape sequences, ASCII control chords, shifted symbols, and bracket pairs.
 */
enum class KeyboardLayoutLayer(val id: String, val shortLabel: String, val a11yLabel: String) {
    FULL_QWERTY("full_qwerty", "QWERTY", "Full Programmer QWERTY"),
    COMPACT_ONE_HAND("compact_one_hand", "1-Hand", "Compact One-Hand Programmer Deck"),
    PROGRAMMER_SYMBOLS("programmer_symbols", "Syms", "Brackets, Pipes & Operator Symbols"),
    NAVIGATION_FN("navigation_fn", "Nav/Fn", "Arrow Navigation & F1–F12 Function Keys"),
    ACCESSIBILITY_HIGH_CONTRAST("a11y_high_contrast", "Hi-Con", "High-Contrast Large Target Key Deck"),
}

enum class KeyboardModifier(val label: String) {
    CTRL("CTRL"),
    ALT("ALT"),
    SHIFT("SHIFT"),
    FN("FN"),
    CAPS("CAPS"),
}

sealed class ProgrammerKeyAction {
    data class InsertText(val text: String) : ProgrammerKeyAction()
    data class SendControlChar(val asciiCode: Int, val displayChord: String) : ProgrammerKeyAction()
    data class SendVtEscape(val sequence: String, val displayLabel: String) : ProgrammerKeyAction()
    data class RunCommand(val command: String) : ProgrammerKeyAction()
    data object Backspace : ProgrammerKeyAction()
    data object ForwardDelete : ProgrammerKeyAction()
    data object Enter : ProgrammerKeyAction()
    data object Tab : ProgrammerKeyAction()
    data object CursorLeft : ProgrammerKeyAction()
    data object CursorRight : ProgrammerKeyAction()
    data object CursorHome : ProgrammerKeyAction()
    data object CursorEnd : ProgrammerKeyAction()
}

data class QazProgrammerKeyboardState(
    val activeLayer: KeyboardLayoutLayer = KeyboardLayoutLayer.FULL_QWERTY,
    val activeModifiers: Set<KeyboardModifier> = emptySet(),
    val lockedModifiers: Set<KeyboardModifier> = emptySet(),
    val customMacros: List<Pair<String, String>> = defaultMacros(),
) {
    fun isModifierActive(mod: KeyboardModifier): Boolean =
        mod in activeModifiers || mod in lockedModifiers

    fun toggleStickyModifier(mod: KeyboardModifier): QazProgrammerKeyboardState {
        if (mod == KeyboardModifier.CAPS) {
            val nextLocked = if (mod in lockedModifiers) lockedModifiers - mod else lockedModifiers + mod
            return copy(lockedModifiers = nextLocked)
        }
        return when {
            mod in lockedModifiers -> copy(lockedModifiers = lockedModifiers - mod, activeModifiers = activeModifiers - mod)
            mod in activeModifiers -> copy(activeModifiers = activeModifiers - mod, lockedModifiers = lockedModifiers + mod)
            else -> copy(activeModifiers = activeModifiers + mod)
        }
    }

    fun releaseOneShotModifiers(): QazProgrammerKeyboardState =
        if (activeModifiers.isEmpty()) this else copy(activeModifiers = emptySet())

    fun selectLayer(layer: KeyboardLayoutLayer): QazProgrammerKeyboardState = copy(activeLayer = layer)

    fun activeChordSummary(): String {
        val parts = KeyboardModifier.entries.mapNotNull { mod ->
            when {
                mod in lockedModifiers -> "${mod.label}*"
                mod in activeModifiers -> "${mod.label}+"
                else -> null
            }
        }
        return parts.joinToString(" · ")
    }

    fun resolveKeyPress(rawKey: String): Pair<ProgrammerKeyAction, QazProgrammerKeyboardState> {
        val ctrl = isModifierActive(KeyboardModifier.CTRL)
        val alt = isModifierActive(KeyboardModifier.ALT)
        val shift = isModifierActive(KeyboardModifier.SHIFT) || isModifierActive(KeyboardModifier.CAPS)
        val fn = isModifierActive(KeyboardModifier.FN)

        val action: ProgrammerKeyAction = when {
            rawKey == "ESC" -> ProgrammerKeyAction.SendControlChar(27, "ESC")
            rawKey == "TAB" -> ProgrammerKeyAction.Tab
            rawKey == "BKSP" -> ProgrammerKeyAction.Backspace
            rawKey == "DEL" -> ProgrammerKeyAction.ForwardDelete
            rawKey == "ENTER" -> ProgrammerKeyAction.Enter
            rawKey == "SPACE" -> ProgrammerKeyAction.InsertText(" ")
            rawKey == "←" || rawKey == "LEFT" -> ProgrammerKeyAction.CursorLeft
            rawKey == "→" || rawKey == "RIGHT" -> ProgrammerKeyAction.CursorRight
            rawKey == "↑" || rawKey == "UP" -> ProgrammerKeyAction.SendVtEscape("\u001B[A", "UP")
            rawKey == "↓" || rawKey == "DOWN" -> ProgrammerKeyAction.SendVtEscape("\u001B[B", "DOWN")
            rawKey == "HOME" -> ProgrammerKeyAction.CursorHome
            rawKey == "END" -> ProgrammerKeyAction.CursorEnd
            rawKey == "PGUP" -> ProgrammerKeyAction.SendVtEscape("\u001B[5~", "PGUP")
            rawKey == "PGDN" -> ProgrammerKeyAction.SendVtEscape("\u001B[6~", "PGDN")
            rawKey == "INS" -> ProgrammerKeyAction.SendVtEscape("\u001B[2~", "INS")
            rawKey.startsWith("F") && rawKey.drop(1).toIntOrNull() in 1..12 -> {
                val fNum = rawKey.drop(1).toInt()
                val vt = when (fNum) {
                    1 -> "\u001BOP"
                    2 -> "\u001BOQ"
                    3 -> "\u001BOR"
                    4 -> "\u001BOS"
                    5 -> "\u001B[15~"
                    6 -> "\u001B[17~"
                    7 -> "\u001B[18~"
                    8 -> "\u001B[19~"
                    9 -> "\u001B[20~"
                    10 -> "\u001B[21~"
                    11 -> "\u001B[23~"
                    else -> "\u001B[24~"
                }
                ProgrammerKeyAction.SendVtEscape(vt, rawKey)
            }
            ctrl && rawKey.length == 1 && rawKey[0].uppercaseChar() in 'A'..'Z' -> {
                val upper = rawKey[0].uppercaseChar()
                val code = upper.code - 'A'.code + 1
                ProgrammerKeyAction.SendControlChar(code, "CTRL+$upper")
            }
            alt && rawKey.length == 1 -> {
                ProgrammerKeyAction.SendVtEscape("\u001B${rawKey.lowercase()}", "ALT+${rawKey.uppercase()}")
            }
            fn && rawKey.length == 1 && rawKey[0] in '0'..'9' -> {
                val fIdx = if (rawKey[0] == '0') 10 else rawKey[0].digitToInt()
                return resolveKeyPress("F$fIdx")
            }
            rawKey.length == 1 && rawKey[0].isLetter() -> {
                val ch = if (shift) rawKey.uppercase() else rawKey.lowercase()
                ProgrammerKeyAction.InsertText(ch)
            }
            shift && SHIFT_SYMBOL_MAP.containsKey(rawKey) -> {
                ProgrammerKeyAction.InsertText(SHIFT_SYMBOL_MAP.getValue(rawKey))
            }
            else -> ProgrammerKeyAction.InsertText(rawKey)
        }
        return action to releaseOneShotModifiers()
    }

    companion object {
        private val SHIFT_SYMBOL_MAP = mapOf(
            "1" to "!", "2" to "@", "3" to "#", "4" to "$", "5" to "%",
            "6" to "^", "7" to "&", "8" to "*", "9" to "(", "0" to ")",
            "-" to "_", "=" to "+", "[" to "{", "]" to "}", "\\" to "|",
            ";" to ":", "'" to "\"", "," to "<", "." to ">", "/" to "?",
            "`" to "~",
        )

        val QWERTY_ROWS: List<List<String>> = listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "-"),
            listOf("z", "x", "c", "v", "b", "n", "m", "/", ".", "_"),
        )

        val SYMBOL_ROWS: List<List<String>> = listOf(
            listOf("(", ")", "[", "]", "{", "}", "<", ">", "|", "\\"),
            listOf("~", "`", "$", "&", "&&", "||", "!", "=", "==", "!="),
            listOf(":", ";", "'", "\"", "+", "-", "*", "/", "%", "^"),
        )

        val NAVIGATION_FN_ROWS: List<List<String>> = listOf(
            listOf("ESC", "TAB", "HOME", "↑", "END", "PGUP", "INS", "DEL"),
            listOf("F1", "F2", "F3", "←", "↓", "→", "PGDN", "ENTER"),
            listOf("F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12"),
        )

        fun shiftLegendForKey(rawKey: String): String? = SHIFT_SYMBOL_MAP[rawKey]

        fun fnLegendForKey(rawKey: String): String? = when {
            rawKey == "0" -> "F10"
            rawKey.length == 1 && rawKey[0] in '1'..'9' -> "F$rawKey"
            else -> null
        }

        val BRACKET_PAIR_SNIPPETS: List<Pair<String, Int>> = listOf(
            "()" to 1,
            "{}" to 1,
            "[]" to 1,
            "\"\"" to 1,
            "''" to 1,
        )

        fun defaultMacros(): List<Pair<String, String>> = listOf(
            "ls -la" to "ls -la",
            "pwd" to "pwd",
            "qaz-info" to "qaz-info",
            "| spawn" to " | spawn ",
            "qaz-pkg" to "qaz-pkg list",
            "clear" to "clear",
        )
    }
}
