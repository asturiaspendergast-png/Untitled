# Source file 11: `app/src/main/java/org/qaz/gemstone/terminal/AnsiStreamFilter.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/terminal/AnsiStreamFilter.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.terminal

/**
 * Stateful display filter for the first QAZ terminal renderer.
 * It removes ANSI CSI/OSC styling/control sequences but keeps printable output.
 * Full VT100/xterm screen emulation is a separate upcoming milestone.
 */
class AnsiStreamFilter {
    private enum class State { TEXT, ESCAPE, CSI, OSC, OSC_ESCAPE }

    private var state = State.TEXT
    private var previousWasCarriageReturn = false

    fun append(input: String): String {
        val output = StringBuilder(input.length)
        for (character in input) {
            when (state) {
                State.TEXT -> when {
                    character == '\u001B' -> state = State.ESCAPE
                    character == '\r' -> {
                        output.append('\n')
                        previousWasCarriageReturn = true
                    }
                    character == '\n' && previousWasCarriageReturn -> previousWasCarriageReturn = false
                    character == '\n' -> output.append(character)
                    character == '\t' -> output.append(character)
                    character == '\b' -> Unit
                    character.code >= 0x20 && character != '\u007F' -> {
                        previousWasCarriageReturn = false
                        output.append(character)
                    }
                }
                State.ESCAPE -> {
                    state = when (character) {
                        '[' -> State.CSI
                        ']' -> State.OSC
                        else -> State.TEXT
                    }
                }
                State.CSI -> {
                    if (character.code in 0x40..0x7E) state = State.TEXT
                }
                State.OSC -> {
                    if (character == '\u0007') state = State.TEXT
                    else if (character == '\u001B') state = State.OSC_ESCAPE
                }
                State.OSC_ESCAPE -> state = if (character == '\\') State.TEXT else State.OSC
            }
        }
        return output.toString()
    }
}

// End of file — complete streaming ANSI escape filter for line-oriented QAZ output.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
