# Source file 13: `app/src/main/java/org/qaz/gemstone/terminal/QazPtySession.kt`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/java/org/qaz/gemstone/terminal/QazPtySession.kt`
- **Source type:** `kotlin`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```kotlin
package org.qaz.gemstone.terminal

import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** A lifecycle-managed interactive shell session backed by QAZ's native PTY. */
class QazPtySession(
    private val onOutput: (String) -> Unit,
    private val onState: (String) -> Unit,
) : Closeable {
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "qaz-gemstone-pty").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val handle = AtomicLong(0L)
    private val nativeLock = Any()
    private val utf8Decoder = Utf8StreamDecoder()
    private val started = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    fun start(home: File, columns: Int = 100, rows: Int = 30) {
        if (!started.compareAndSet(false, true)) return
        postState("STARTING")
        worker.execute {
            var sessionHandle = 0L
            try {
                check(home.isDirectory) { "QAZ terminal home is not available." }
                val rcFile = File(home, ".qazrc")
                check(rcFile.isFile) { "QAZ shell startup file is missing." }
                synchronized(nativeLock) {
                    sessionHandle = NativePty.nativeOpen(
                        shellPath = ANDROID_SHELL,
                        homePath = home.absolutePath,
                        rcPath = rcFile.absolutePath,
                        term = "dumb",
                        columns = columns,
                        rows = rows,
                    )
                    check(sessionHandle != 0L) { "Native PTY did not return a session." }
                    handle.set(sessionHandle)
                    if (closed.get()) NativePty.nativeStop(sessionHandle)
                }
                postState("RUNNING · Android app UID · no root")

                while (!closed.get()) {
                    val chunk = synchronized(nativeLock) {
                        if (handle.get() != sessionHandle) null
                        else NativePty.nativeRead(sessionHandle, READ_BUFFER_BYTES, READ_TIMEOUT_MS)
                    } ?: break
                    if (chunk.isNotEmpty()) {
                        val text = utf8Decoder.append(chunk)
                        if (text.isNotEmpty()) mainHandler.post { onOutput(text) }
                    }
                }
            } catch (exception: Exception) {
                postState("ERROR · ${exception.message ?: exception.javaClass.simpleName}")
            } finally {
                val decodedTail = utf8Decoder.finish()
                if (decodedTail.isNotEmpty()) mainHandler.post { onOutput(decodedTail) }
                if (sessionHandle != 0L) {
                    val exitCode = try {
                        synchronized(nativeLock) {
                            handle.compareAndSet(sessionHandle, 0L)
                            NativePty.nativeFinish(sessionHandle)
                        }
                    } catch (_: Exception) {
                        -1
                    }
                    if (closed.get()) postState("STOPPED") else postState("EXITED · code $exitCode")
                }
            }
        }
    }

    fun sendLine(line: String): Boolean = write((line + "\n").toByteArray(StandardCharsets.UTF_8))

    fun sendControl(asciiCode: Int): Boolean {
        if (asciiCode !in 0..31) return false
        return write(byteArrayOf(asciiCode.toByte()))
    }

    fun sendTab(): Boolean = write(byteArrayOf('\t'.code.toByte()))

    fun resize(columns: Int, rows: Int): Boolean {
        synchronized(nativeLock) {
            val current = handle.get()
            return current != 0L && NativePty.nativeResize(current, columns.coerceIn(20, 240), rows.coerceIn(8, 120))
        }
    }

    private fun write(bytes: ByteArray): Boolean {
        synchronized(nativeLock) {
            val current = handle.get()
            if (current == 0L || closed.get()) return false
            return NativePty.nativeWrite(current, bytes) == bytes.size
        }
    }

    fun stop() {
        synchronized(nativeLock) {
            val current = handle.get()
            if (current != 0L) NativePty.nativeStop(current)
        }
    }

    private fun postState(value: String) {
        mainHandler.post { onState(value) }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        stop()
        worker.shutdown()
    }

    companion object {
        private const val ANDROID_SHELL = "/system/bin/sh"
        private const val READ_BUFFER_BYTES = 8192
        private const val READ_TIMEOUT_MS = 120
    }
}

// End of file — complete rootless session controller; no third-party terminal runtime is required.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
