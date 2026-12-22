# Source file 15: `app/src/main/java/org/qaz/gemstone/terminal/Utf8StreamDecoder.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/terminal/Utf8StreamDecoder.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.terminal

import java.io.Closeable
import java.nio.charset.StandardCharsets

/**
 * Decodes PTY byte chunks without corrupting a UTF-8 code point split across reads.
 * Invalid byte sequences use the standard UTF-8 replacement character.
 */
class Utf8StreamDecoder : Closeable {
    private var pending = ByteArray(0)
    private var finished = false

    @Synchronized
    fun append(bytes: ByteArray): String {
        check(!finished) { "UTF-8 decoder is already finished." }
        if (bytes.isEmpty() && pending.isEmpty()) return ""
        val merged = ByteArray(pending.size + bytes.size)
        pending.copyInto(merged)
        bytes.copyInto(merged, destinationOffset = pending.size)

        val safeLength = completePrefixLength(merged)
        pending = merged.copyOfRange(safeLength, merged.size)
        return if (safeLength == 0) "" else String(merged, 0, safeLength, StandardCharsets.UTF_8)
    }

    /** Flush a final incomplete sequence using UTF-8's replacement behavior. */
    @Synchronized
    fun finish(): String {
        if (finished) return ""
        finished = true
        val tail = String(pending, StandardCharsets.UTF_8)
        pending = ByteArray(0)
        return tail
    }

    override fun close() {
        finish()
    }

    private fun completePrefixLength(bytes: ByteArray): Int {
        if (bytes.isEmpty()) return 0
        var leadIndex = bytes.lastIndex
        while (leadIndex >= 0 && isContinuation(bytes[leadIndex])) leadIndex--

        // A suffix containing continuation bytes but no lead byte is malformed;
        // pass it to String so the platform emits replacement characters.
        if (leadIndex < 0) return bytes.size

        val expected = sequenceLength(bytes[leadIndex])
        if (expected <= 1) return bytes.size
        val available = bytes.size - leadIndex
        return if (available < expected) leadIndex else bytes.size
    }

    private fun isContinuation(value: Byte): Boolean = (value.toInt() and 0xC0) == 0x80

    private fun sequenceLength(value: Byte): Int {
        val unsigned = value.toInt() and 0xFF
        return when {
            unsigned and 0x80 == 0 -> 1
            unsigned and 0xE0 == 0xC0 -> 2
            unsigned and 0xF0 == 0xE0 -> 3
            unsigned and 0xF8 == 0xF0 -> 4
            else -> 1
        }
    }
}

// End of file — complete incremental UTF-8 decoder for arbitrary PTY byte chunk boundaries.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
