package com.example.qaz.terminal

import android.os.Handler
import android.os.Looper
import com.example.qaz.contracts.QazTerminalBackendMode
import com.example.qaz.engines.QazExecutionSessionManager
import com.example.qaz.engines.QazTerminalBackendKind
import org.qaz.gemstone.terminal.NativePty
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * QAZ-owned interactive PTY/Shell session controller.
 * Prefers QAZ's C++20 native PTY (libqazpty.so) when packaged by NDK; otherwise runs
 * QAZ's rootless /system/bin/sh ProcessBuilder stream bridge under the app UID.
 * Zero Termux or tmux dependency.
 */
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
    private val writeLock = Any()
    private val utf8Decoder = Utf8StreamDecoder()
    private val started = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    @Volatile
    private var process: Process? = null

    @Volatile
    private var processIn: OutputStream? = null

    @Volatile
    private var managedSessionId: String? = null

    val backendKind: QazTerminalBackendKind
        get() = QazExecutionSessionManager.inspectActiveTerminalBackend(NativePty.isNativeLoaded)

    val backendMode: QazTerminalBackendMode
        get() = backendKind.contractMode

    val engineModeLabel: String
        get() = if (NativePty.isNativeLoaded) {
            "[PTY] C++20 JNI PTY (forkpty)"
        } else {
            "[PIPE SHELL] QAZ Rootless SH Bridge"
        }

    fun start(
        home: File,
        rcFile: File,
        workingDir: File = home,
        columns: Int = 100,
        rows: Int = 30,
    ) {
        if (closed.get() || !started.compareAndSet(false, true)) return
        managedSessionId = QazExecutionSessionManager.openSession(
            label = "QazPtySession",
            workingDir = if (workingDir.isDirectory) workingDir else home,
            backend = backendKind,
        ).sessionId
        postState("STARTING")
        runCatching {
            worker.execute {
                if (closed.get()) return@execute
                if (NativePty.isNativeLoaded) {
                    runNativePty(home, rcFile, columns, rows)
                } else {
                    runProcessBridge(home, rcFile, workingDir)
                }
            }
        }
    }

    private fun runNativePty(home: File, rcFile: File, columns: Int, rows: Int) {
        var sessionHandle = 0L
        try {
            check(home.isDirectory) { "QAZ terminal home is not available." }
            check(rcFile.isFile) { "QAZ shell startup file is missing." }
            synchronized(nativeLock) {
                sessionHandle = NativePty.nativeOpen(
                    shellPath = ANDROID_SHELL,
                    homePath = home.absolutePath,
                    rcPath = rcFile.absolutePath,
                    term = "xterm-256color",
                    columns = columns,
                    rows = rows,
                )
                check(sessionHandle != 0L) { "Native PTY did not return a session." }
                handle.set(sessionHandle)
                if (closed.get()) NativePty.nativeStop(sessionHandle)
            }
            postState("RUNNING · C++20 PTY · App UID")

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

    private fun runProcessBridge(home: File, rcFile: File, workingDir: File) {
        var proc: Process? = null
        try {
            check(home.isDirectory) { "QAZ terminal home is not available." }
            val pb = ProcessBuilder(ANDROID_SHELL)
            pb.directory(if (workingDir.isDirectory) workingDir else home)
            pb.redirectErrorStream(true)
            val env = pb.environment()
            env["HOME"] = home.absolutePath
            env["QAZ_HOME"] = home.absolutePath
            env["TMPDIR"] = File(home, "tmp").apply { mkdirs() }.absolutePath
            env["PATH"] = "/system/bin:/system/xbin"
            env["TERM"] = "xterm-256color"
            env["ENV"] = rcFile.absolutePath
            env["QAZ_PLATFORM"] = "android"
            env["QAZ_TERMINAL"] = "GEMSTONE"
            env["LANG"] = "C.UTF-8"

            proc = pb.start()
            process = proc
            processIn = proc.outputStream
            postState("RUNNING · Rootless SH · App UID")

            // Source .qazrc on startup cleanly
            if (rcFile.isFile) {
                writeRaw(". \"${rcFile.absolutePath}\"\n")
            }

            val stream: InputStream = proc.inputStream
            val buffer = ByteArray(READ_BUFFER_BYTES)
            while (!closed.get()) {
                val read = stream.read(buffer)
                if (read < 0) break
                if (read > 0) {
                    val text = utf8Decoder.append(buffer.copyOf(read))
                    if (text.isNotEmpty()) mainHandler.post { onOutput(text) }
                }
            }
        } catch (exception: Exception) {
            postState("ERROR · ${exception.message ?: exception.javaClass.simpleName}")
        } finally {
            val tail = utf8Decoder.finish()
            if (tail.isNotEmpty()) mainHandler.post { onOutput(tail) }
            val exitCode = runCatching { proc?.waitFor() ?: -1 }.getOrDefault(-1)
            processIn = null
            process = null
            if (closed.get()) postState("STOPPED") else postState("EXITED · code $exitCode")
        }
    }

    fun sendLine(line: String): Boolean = writeRaw(line + "\n")

    fun sendControl(asciiCode: Int): Boolean {
        if (asciiCode !in 0..31) return false
        if (!NativePty.isNativeLoaded && asciiCode == 3) {
            // Reset line / signal feedback in stream bridge
            return writeRaw("\n")
        }
        return writeBytes(byteArrayOf(asciiCode.toByte()))
    }

    fun sendTab(): Boolean = writeBytes(byteArrayOf('\t'.code.toByte()))

    fun resize(columns: Int, rows: Int): Boolean {
        if (!NativePty.isNativeLoaded) return true
        synchronized(nativeLock) {
            val current = handle.get()
            return current != 0L && NativePty.nativeResize(current, columns.coerceIn(20, 240), rows.coerceIn(8, 120))
        }
    }

    private fun writeRaw(text: String): Boolean = writeBytes(text.toByteArray(StandardCharsets.UTF_8))

    private fun writeBytes(bytes: ByteArray): Boolean {
        if (closed.get()) return false
        if (NativePty.isNativeLoaded) {
            synchronized(nativeLock) {
                val current = handle.get()
                if (current == 0L) return false
                return NativePty.nativeWrite(current, bytes) == bytes.size
            }
        } else {
            synchronized(writeLock) {
                val out = processIn ?: return false
                return try {
                    out.write(bytes)
                    out.flush()
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    fun stop() {
        if (NativePty.isNativeLoaded) {
            synchronized(nativeLock) {
                val current = handle.get()
                if (current != 0L) NativePty.nativeStop(current)
            }
        } else {
            runCatching { processIn?.close() }
            val proc = process
            if (proc != null) {
                runCatching {
                    proc.destroy()
                    if (proc.isAlive) proc.destroyForcibly()
                }
            }
        }
    }

    private fun postState(value: String) {
        mainHandler.post {
            if (!closed.get() || value == "STOPPED") {
                onState(value)
            }
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        managedSessionId?.let { QazExecutionSessionManager.closeSession(it) }
        managedSessionId = null
        stop()
        worker.shutdownNow()
    }

    companion object {
        private const val ANDROID_SHELL = "/system/bin/sh"
        private const val READ_BUFFER_BYTES = 8192
        private const val READ_TIMEOUT_MS = 120
    }
}
