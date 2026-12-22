# Source file 22: `app/src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.terminal

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.charset.StandardCharsets

class Utf8StreamDecoderTest {
    @Test
    fun preservesMultibyteCodePointSplitAcrossReads() {
        val decoder = Utf8StreamDecoder()
        val encoded = "QAZ 日本語 🌃".toByteArray(StandardCharsets.UTF_8)
        val split = encoded.indexOfFirst { (it.toInt() and 0x80) != 0 } + 2
        val first = decoder.append(encoded.copyOfRange(0, split))
        val second = decoder.append(encoded.copyOfRange(split, encoded.size))
        assertEquals("QAZ ", first)
        assertEquals("日本語 🌃", second)
        assertEquals("", decoder.finish())
    }

    @Test
    fun flushesAnIncompleteTrailingSequenceAsReplacement() {
        val decoder = Utf8StreamDecoder()
        assertEquals("", decoder.append(byteArrayOf(0xE3.toByte(), 0x81.toByte())))
        assertEquals("\uFFFD", decoder.finish())
    }

    @Test
    fun emptyReadsDoNotChangeState() {
        val decoder = Utf8StreamDecoder()
        assertEquals("plain", decoder.append("plain".toByteArray(StandardCharsets.UTF_8)))
        assertEquals("", decoder.append(byteArrayOf()))
        assertEquals("", decoder.finish())
    }
}

// End of test suite — complete UTF-8 split-boundary and final-flush coverage.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
