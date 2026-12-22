package com.example.qaz.terminal

/**
 * Stateful ANSI/VT stream filter for line-oriented and SGR-aware QAZ terminal output.
 */
class AnsiStreamFilter {
    private enum class State { TEXT, ESCAPE, CSI, OSC, OSC_ESCAPE }

    private var state = State.TEXT
    private var previousWasCarriageReturn = false
    private val csiBuffer = StringBuilder()

    var clearRequested: Boolean = false
        private set

    fun consumeClearFlag(): Boolean {
        val requested = clearRequested
        clearRequested = false
        return requested
    }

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
                    character == '\b' -> {
                        if (output.isNotEmpty() && output.last() != '\n') {
                            output.deleteCharAt(output.lastIndex)
                        }
                    }
                    character.code >= 0x20 && character != '\u007F' -> {
                        previousWasCarriageReturn = false
                        output.append(character)
                    }
                }
                State.ESCAPE -> {
                    state = when (character) {
                        '[' -> {
                            csiBuffer.clear()
                            State.CSI
                        }
                        ']' -> State.OSC
                        else -> State.TEXT
                    }
                }
                State.CSI -> {
                    if (character.code in 0x40..0x7E) {
                        if (character == 'J' && (csiBuffer.toString() == "2" || csiBuffer.toString() == "3")) {
                            clearRequested = true
                            output.clear()
                        }
                        csiBuffer.clear()
                        state = State.TEXT
                    } else if (csiBuffer.length < 32) {
                        csiBuffer.append(character)
                    }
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
