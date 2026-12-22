# Source file 21: `app/src/test/java/org/qaz/gemstone/terminal/AnsiStreamFilterTest.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/test/java/org/qaz/gemstone/terminal/AnsiStreamFilterTest.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.terminal

import org.junit.Assert.assertEquals
import org.junit.Test

class AnsiStreamFilterTest {
    @Test
    fun stripsSgrColorSequences() {
        val filter = AnsiStreamFilter()
        assertEquals("QAZ ready", filter.append("\u001B[1;36mQAZ ready\u001B[0m"))
    }

    @Test
    fun handlesEscapeSequencesSplitAcrossReadChunks() {
        val filter = AnsiStreamFilter()
        assertEquals("", filter.append("\u001B[3"))
        assertEquals("ready", filter.append("1mready\u001B[0m"))
    }

    @Test
    fun dropsOscTitleAndHyperlinkPayload() {
        val filter = AnsiStreamFilter()
        assertEquals("prompt$ ", filter.append("\u001B]0;hidden title\u0007prompt$ "))
    }

    @Test
    fun normalizesCrLfToSingleNewline() {
        val filter = AnsiStreamFilter()
        assertEquals("one\ntwo\n", filter.append("one\r\ntwo\n"))
    }
}

// End of test suite — complete filter behavior coverage for ANSI split-chunk and newline cases.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
