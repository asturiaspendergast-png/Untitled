# Source file 12: `app/src/main/java/org/qaz/gemstone/terminal/NativePty.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/terminal/NativePty.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.terminal

/**
 * QAZ-owned JNI API for Android's native PTY implementation.
 * The child process is Android's platform /system/bin/sh and inherits this app's UID.
 * No Termux app, package, service, daemon, or library is used.
 */
internal object NativePty {
    init {
        System.loadLibrary("qazpty")
    }

    external fun nativeOpen(
        shellPath: String,
        homePath: String,
        rcPath: String,
        term: String,
        columns: Int,
        rows: Int,
    ): Long

    /** Returns null when the PTY reaches EOF; an empty array means poll timeout. */
    external fun nativeRead(handle: Long, maxBytes: Int, timeoutMs: Int): ByteArray?

    external fun nativeWrite(handle: Long, bytes: ByteArray): Int
    external fun nativeResize(handle: Long, columns: Int, rows: Int): Boolean
    external fun nativeStop(handle: Long)
    /** Stops/reaps the child, closes the PTY and returns its exit code. */
    external fun nativeFinish(handle: Long): Int
}

// End of file — complete JNI declaration for the QAZ-owned Android PTY bridge.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
