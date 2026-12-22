package com.example.qaz.contracts

/**
 * QAZ GEMSTONE Remaster Specification v2.0 — Phase 3 (`RV2.03`):
 * Shared Platform-Neutral Terminal Session, Backend Mode Honesty & Programmer Keymap Contracts.
 *
 * Lives in `:shared-contracts` (`commonMain`) with ZERO Android/Compose/OS-API imports.
 * Enforces Remaster Spec §4 & §18:
 *  - Never label a pipe-backed stream shell as `NATIVE_PTY`.
 *  - Separate Terminal Renderer/Scrollback, Session Manager, PTY/Process Adapter, and Keymap layers.
 *  - Provide full 6-layout Programmer Keyboard model + sticky modifiers + multi-key VT chord encoding.
 */

enum class QazTerminalBackendMode(val badge: String, val isTruePty: Boolean) {
    NATIVE_PTY("PTY", true),
    PIPE_SHELL_FALLBACK("PIPE SHELL", false),
    BUILT_IN_SAFE_MODE("BUILT-IN SAFE MODE", false),
}

enum class QazTerminalSplitMode(val id: String, val label: String) {
    SINGLE("single", "Single Pane"),
    HORIZONTAL("horizontal", "Horizontal Split"),
    VERTICAL("vertical", "Vertical Split"),
}

data class QazTerminalShellProfile(
    val id: String,
    val displayName: String,
    val executablePath: String,
    val defaultArgs: List<String>,
    val osFamily: QazHostOsFamily,
    val isDefault: Boolean = false,
    val requiresWsl2: Boolean = false,
)

data class QazTerminalSize(
    val columns: Int,
    val rows: Int,
) {
    fun normalized(): QazTerminalSize = QazTerminalSize(
        columns = columns.coerceIn(20, 240),
        rows = rows.coerceIn(6, 120),
    )
}

data class QazTerminalSessionDiagnostics(
    val sessionId: String,
    val tabIndex: Int,
    val paneId: String,
    val hostOs: QazHostOsFamily,
    val backendMode: QazTerminalBackendMode,
    val shellPath: String,
    val workingDirectory: String,
    val pid: Long,
    val size: QazTerminalSize,
    val isAlive: Boolean,
    val exitCode: Int?,
    val scrollbackLineCount: Int,
    val lastError: String? = null,
) {
    fun formatStatusLine(): String = buildString {
        append("[${backendMode.badge}] ")
        append("id=$sessionId pane=$paneId shell=$shellPath cwd=$workingDirectory ")
        append("pid=$pid ${size.columns}x${size.rows} alive=$isAlive")
        if (exitCode != null) append(" exit=$exitCode")
        if (!lastError.isNullOrBlank()) append(" err=$lastError")
    }
}

data class QazTerminalBackendDescriptor(
    val hostOs: QazHostOsFamily,
    val backendMode: QazTerminalBackendMode,
    val nativeLibraryName: String,
    val nativeLibraryAvailable: Boolean,
    val supportsResizeSignal: Boolean,
    val supportsCtrlCInterrupt: Boolean,
    val discoveredShells: List<QazTerminalShellProfile>,
    val disclosure: String,
)

/**
 * Bounded scrollback ring buffer preventing UI stalls/OOM on high-volume terminal output (Spec §4.3).
 */
class QazTerminalScrollbackBuffer(
    val maxLines: Int = 2000,
) {
    private val lines = ArrayDeque<String>(minOf(maxLines, 256))

    fun appendChunk(text: String) {
        if (text.isEmpty()) return
        val split = text.replace("\r\n", "\n").split('\n')
        for (line in split) {
            if (lines.size >= maxLines) {
                lines.removeFirst()
            }
            lines.addLast(line)
        }
    }

    fun snapshot(): List<String> = lines.toList()

    fun lineCount(): Int = lines.size

    fun search(query: String, ignoreCase: Boolean = true): List<Pair<Int, String>> {
        if (query.isEmpty()) return emptyList()
        return lines.mapIndexedNotNull { idx, line ->
            if (line.contains(query, ignoreCase = ignoreCase)) idx to line else null
        }
    }

    fun exportTranscript(): String = lines.joinToString("\n")

    fun clear() {
        lines.clear()
    }
}

/**
 * Shared cross-platform shell discovery policy (Spec §4.2).
 */
object QazShellDiscoveryPolicy {

    fun discoverProfiles(
        osFamily: QazHostOsFamily,
        envShell: String? = null,
        availableExecutables: Set<String> = emptySet(),
    ): List<QazTerminalShellProfile> = when (osFamily) {
        QazHostOsFamily.ANDROID -> listOf(
            QazTerminalShellProfile(
                id = "android_sh",
                displayName = "Android Platform Shell (/system/bin/sh)",
                executablePath = "/system/bin/sh",
                defaultArgs = listOf("-i"),
                osFamily = QazHostOsFamily.ANDROID,
                isDefault = true,
            ),
        )

        QazHostOsFamily.WINDOWS_11 -> {
            val candidates = listOf(
                QazTerminalShellProfile("win_pwsh7", "PowerShell 7 (pwsh)", "pwsh.exe", listOf("-NoLogo"), QazHostOsFamily.WINDOWS_11),
                QazTerminalShellProfile("win_ps5", "Windows PowerShell 5.1", "powershell.exe", listOf("-NoLogo"), QazHostOsFamily.WINDOWS_11),
                QazTerminalShellProfile("win_cmd", "Command Prompt (cmd.exe)", "cmd.exe", emptyList(), QazHostOsFamily.WINDOWS_11),
            )
            val filtered = if (availableExecutables.isEmpty()) {
                candidates
            } else {
                candidates.filter { c ->
                    availableExecutables.any { it.endsWith(c.executablePath, ignoreCase = true) || it.equals(c.executablePath, ignoreCase = true) }
                }.ifEmpty { listOf(candidates.last()) }
            }
            filtered.mapIndexed { idx, profile -> profile.copy(isDefault = idx == 0) }
        }

        QazHostOsFamily.LINUX, QazHostOsFamily.MACOS, QazHostOsFamily.UNKNOWN -> {
            val ordered = mutableListOf<QazTerminalShellProfile>()
            val envTrimmed = envShell?.trim().orEmpty()
            if (envTrimmed.startsWith("/") && (availableExecutables.isEmpty() || envTrimmed in availableExecutables)) {
                ordered += QazTerminalShellProfile(
                    id = "env_shell",
                    displayName = "User Shell ($envTrimmed)",
                    executablePath = envTrimmed,
                    defaultArgs = listOf("-i"),
                    osFamily = osFamily,
                )
            }
            val standard = listOf(
                Triple("posix_bash", "GNU Bash", "/bin/bash"),
                Triple("posix_usr_bash", "GNU Bash (/usr/bin/bash)", "/usr/bin/bash"),
                Triple("posix_zsh", "Z Shell (zsh)", "/bin/zsh"),
                Triple("posix_fish", "Fish Shell", "/usr/bin/fish"),
                Triple("posix_sh", "POSIX /bin/sh", "/bin/sh"),
            )
            for ((id, label, path) in standard) {
                if (ordered.any { it.executablePath == path }) continue
                if (availableExecutables.isEmpty() || path in availableExecutables) {
                    ordered += QazTerminalShellProfile(
                        id = id,
                        displayName = label,
                        executablePath = path,
                        defaultArgs = listOf("-i"),
                        osFamily = osFamily,
                    )
                }
            }
            val finalList = ordered.ifEmpty {
                listOf(
                    QazTerminalShellProfile(
                        id = "posix_sh_fallback",
                        displayName = "POSIX /bin/sh",
                        executablePath = "/bin/sh",
                        defaultArgs = emptyList(),
                        osFamily = osFamily,
                    )
                )
            }
            finalList.mapIndexed { idx, profile -> profile.copy(isDefault = idx == 0) }
        }
    }
}

/**
 * Shared Programmer/Hacker Keyboard model across Android IME, in-app dock, and Desktop touch/a11y (Spec §4.4).
 */
enum class QazProgrammerKeyboardLayout(
    val id: String,
    val displayName: String,
    val minKeyHeightDp: Int,
) {
    QWERTY_FULL("qwerty_full", "Full QWERTY", 48),
    COMPACT_ONE_HAND("compact_one_hand", "Compact One-Hand", 48),
    PROGRAMMER_SYMBOLS("programmer_symbols", "Programmer Symbols", 48),
    NAVIGATION_FUNCTION("navigation_function", "Navigation & F1–F12", 48),
    FLOATING_TABLET("floating_tablet", "Floating Tablet / Foldable", 48),
    ACCESSIBILITY_LARGE("accessibility_large", "Accessibility High-Contrast", 56),
}

enum class QazProgrammerModifier(val label: String) {
    CTRL("CTRL"),
    ALT("ALT"),
    SHIFT("SHIFT"),
    FN("FN"),
    CAPS("CAPS"),
}

enum class QazModifierLatchState {
    OFF,
    ONE_SHOT,
    LOCKED,
}

data class QazProgrammerKeySpec(
    val id: String,
    val label: String,
    val output: String,
    val longPressOutput: String? = null,
    val layout: QazProgrammerKeyboardLayout,
    val isModifier: Boolean = false,
    val isRepeatable: Boolean = false,
)

data class QazProgrammerMacroSnippet(
    val id: String,
    val label: String,
    val commandText: String,
    val submitEnter: Boolean = false,
)

data class QazProgrammerKeyboardWorkflowAudit(
    val allSixLayoutsPresent: Boolean,
    val hasIndentationAndTab: Boolean,
    val hasBracketsAndQuotes: Boolean,
    val hasEscapeAndInterrupt: Boolean,
    val hasArrowHistoryAndNav: Boolean,
    val hasFunctionKeysF1ToF12: Boolean,
    val ctrlCSequenceOk: Boolean,
    val altArrowSequenceOk: Boolean,
    val passed: Boolean,
)

object QazProgrammerKeymapModel {

    val DEFAULT_MACROS: List<QazProgrammerMacroSnippet> = listOf(
        QazProgrammerMacroSnippet("macro_ls", "ls -la", "ls -la", submitEnter = true),
        QazProgrammerMacroSnippet("macro_git_status", "git status", "git status", submitEnter = true),
        QazProgrammerMacroSnippet("macro_py_ver", "python3 --version", "python3 --version", submitEnter = true),
        QazProgrammerMacroSnippet("macro_clear", "clear", "\u000C", submitEnter = false),
        QazProgrammerMacroSnippet("macro_indent4", "4-Space", "    ", submitEnter = false),
    )

    val PROGRAMMER_SYMBOL_KEYS: List<QazProgrammerKeySpec> = listOf(
        QazProgrammerKeySpec("sym_lparen", "(", "(", ")", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_rparen", ")", ")", "(", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_lbrack", "[", "[", "]", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_rbrack", "]", "]", "[", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_lbrace", "{", "{", "}", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_rbrace", "}", "}", "{", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_slash", "/", "/", "\\", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_bslash", "\\", "\\", "/", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_pipe", "|", "|", "&", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_amp", "&", "&", "&&", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_semi", ";", ";", ":", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_squote", "'", "'", "\"", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_dquote", "\"", "\"", "'", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_btick", "`", "`", "~", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_tilde", "~", "~", "`", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_lt", "<", "<", "<=", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_gt", ">", ">", ">=", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_eq", "=", "=", "==", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_dash", "-", "-", "_", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
        QazProgrammerKeySpec("sym_under", "_", "_", "-", QazProgrammerKeyboardLayout.PROGRAMMER_SYMBOLS),
    )

    val CONTROL_AND_NAV_KEYS: List<QazProgrammerKeySpec> = listOf(
        QazProgrammerKeySpec("key_esc", "ESC", "\u001B", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_tab", "TAB", "\t", "    ", QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_up", "UP", "\u001B[A", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION, isRepeatable = true),
        QazProgrammerKeySpec("key_down", "DOWN", "\u001B[B", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION, isRepeatable = true),
        QazProgrammerKeySpec("key_right", "RIGHT", "\u001B[C", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION, isRepeatable = true),
        QazProgrammerKeySpec("key_left", "LEFT", "\u001B[D", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION, isRepeatable = true),
        QazProgrammerKeySpec("key_home", "HOME", "\u001B[H", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_end", "END", "\u001B[F", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_pgup", "PGUP", "\u001B[5~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_pgdn", "PGDN", "\u001B[6~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_ins", "INS", "\u001B[2~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_del", "DEL", "\u001B[3~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION, isRepeatable = true),
        QazProgrammerKeySpec("key_bs", "BS", "\u007F", null, QazProgrammerKeyboardLayout.QWERTY_FULL, isRepeatable = true),
        QazProgrammerKeySpec("key_enter", "ENTER", "\n", null, QazProgrammerKeyboardLayout.QWERTY_FULL),
        QazProgrammerKeySpec("key_space", "SPACE", " ", null, QazProgrammerKeyboardLayout.QWERTY_FULL),
    )

    val FUNCTION_KEYS_F1_F12: List<QazProgrammerKeySpec> = listOf(
        QazProgrammerKeySpec("key_f1", "F1", "\u001BOP", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f2", "F2", "\u001BOQ", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f3", "F3", "\u001BOR", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f4", "F4", "\u001BOS", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f5", "F5", "\u001B[15~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f6", "F6", "\u001B[17~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f7", "F7", "\u001B[18~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f8", "F8", "\u001B[19~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f9", "F9", "\u001B[20~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f10", "F10", "\u001B[21~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f11", "F11", "\u001B[23~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
        QazProgrammerKeySpec("key_f12", "F12", "\u001B[24~", null, QazProgrammerKeyboardLayout.NAVIGATION_FUNCTION),
    )

    fun nextLatchState(current: QazModifierLatchState): QazModifierLatchState = when (current) {
        QazModifierLatchState.OFF -> QazModifierLatchState.ONE_SHOT
        QazModifierLatchState.ONE_SHOT -> QazModifierLatchState.LOCKED
        QazModifierLatchState.LOCKED -> QazModifierLatchState.OFF
    }

    fun releaseOneShotModifiers(
        modifiers: Map<QazProgrammerModifier, QazModifierLatchState>,
    ): Map<QazProgrammerModifier, QazModifierLatchState> = modifiers.mapValues { (_, state) ->
        if (state == QazModifierLatchState.ONE_SHOT) QazModifierLatchState.OFF else state
    }

    /**
     * Encodes multi-key chords into standard VT/ANSI byte sequences (Spec §4.4).
     */
    fun encodeChord(
        key: String,
        activeModifiers: Set<QazProgrammerModifier>,
    ): String {
        val ctrl = QazProgrammerModifier.CTRL in activeModifiers
        val alt = QazProgrammerModifier.ALT in activeModifiers
        val shift = QazProgrammerModifier.SHIFT in activeModifiers
        val upper = key.uppercase()

        // Arrow keys with Alt/Ctrl/Shift xterm modifier parameters
        val arrowFinal = when (upper) {
            "UP" -> 'A'
            "DOWN" -> 'B'
            "RIGHT" -> 'C'
            "LEFT" -> 'D'
            else -> null
        }
        if (arrowFinal != null) {
            val modParam = 1 + (if (shift) 1 else 0) + (if (alt) 2 else 0) + (if (ctrl) 4 else 0)
            return if (modParam == 1) "\u001B[$arrowFinal" else "\u001B[1;${modParam}$arrowFinal"
        }

        // Single ASCII letter + CTRL -> C0 control byte (Ctrl+A=0x01 .. Ctrl+Z=0x1A)
        if (ctrl && key.length == 1) {
            val ch = key[0].uppercaseChar()
            if (ch in 'A'..'Z') {
                val ctrlChar = (ch.code - 'A'.code + 1).toChar()
                return if (alt) "\u001B$ctrlChar" else ctrlChar.toString()
            }
            if (ch == '[') return "\u001B"
            if (ch == '\\') return "\u001C"
            if (ch == ']') return "\u001D"
        }

        // Alt + printable key -> ESC prefix
        if (alt && key.length == 1) {
            val base = if (shift) key.uppercase() else key
            return "\u001B$base"
        }

        // Named special keys
        return when (upper) {
            "ESC" -> "\u001B"
            "TAB" -> if (shift) "\u001B[Z" else "\t"
            "HOME" -> "\u001B[H"
            "END" -> "\u001B[F"
            "PGUP" -> "\u001B[5~"
            "PGDN" -> "\u001B[6~"
            "INS" -> "\u001B[2~"
            "DEL" -> "\u001B[3~"
            "ENTER" -> "\n"
            "BS", "BACKSPACE" -> "\u007F"
            else -> FUNCTION_KEYS_F1_F12.firstOrNull { it.label == upper }?.output
                ?: if (shift && key.length == 1) key.uppercase() else key
        }
    }

    fun verifyMobileWorkflowCoverage(): QazProgrammerKeyboardWorkflowAudit {
        val layoutsOk = QazProgrammerKeyboardLayout.entries.size == 6 &&
            QazProgrammerKeyboardLayout.entries.all { it.minKeyHeightDp >= 48 }
        val symOutputs = PROGRAMMER_SYMBOL_KEYS.map { it.output }.toSet()
        val navLabels = CONTROL_AND_NAV_KEYS.map { it.label }.toSet()

        val hasIndentTab = "TAB" in navLabels && DEFAULT_MACROS.any { it.commandText == "    " }
        val hasBracketsQuotes = listOf("(", ")", "[", "]", "{", "}", "'", "\"", "`").all { it in symOutputs }
        val ctrlC = encodeChord("c", setOf(QazProgrammerModifier.CTRL))
        val hasEscAndInt = "ESC" in navLabels && ctrlC == "\u0003"
        val hasArrowsNav = listOf("UP", "DOWN", "LEFT", "RIGHT", "HOME", "END", "PGUP", "PGDN", "INS", "DEL").all { it in navLabels }
        val hasFKeys = FUNCTION_KEYS_F1_F12.size == 12
        val altLeft = encodeChord("LEFT", setOf(QazProgrammerModifier.ALT))
        val altRight = encodeChord("RIGHT", setOf(QazProgrammerModifier.ALT))
        val altArrowsOk = altLeft == "\u001B[1;3D" && altRight == "\u001B[1;3C"

        val passed = layoutsOk && hasIndentTab && hasBracketsQuotes && hasEscAndInt && hasArrowsNav && hasFKeys && altArrowsOk
        return QazProgrammerKeyboardWorkflowAudit(
            allSixLayoutsPresent = layoutsOk,
            hasIndentationAndTab = hasIndentTab,
            hasBracketsAndQuotes = hasBracketsQuotes,
            hasEscapeAndInterrupt = hasEscAndInt,
            hasArrowHistoryAndNav = hasArrowsNav,
            hasFunctionKeysF1ToF12 = hasFKeys,
            ctrlCSequenceOk = ctrlC == "\u0003",
            altArrowSequenceOk = altArrowsOk,
            passed = passed,
        )
    }
}
