package vera.host

import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * vera-host/1 — path rules.
 *
 * A path is relative to the root, uses `/` only, and may not climb. Rule 5 is
 * the one that matters: resolution is canonical, so a symlink pointing outside
 * the root is caught by comparing the target, not the string.
 */
object HostPaths {
    const val MAX_LENGTH = 255

    class BadPath(val reason: String) : Exception(reason)

    fun normalize(rel: String): String {
        if (rel.isEmpty()) throw BadPath("empty")
        if (rel.length > MAX_LENGTH) throw BadPath("too-long")
        if (rel.indexOf('\u0000') >= 0) throw BadPath("nul")
        if (rel.startsWith("/")) throw BadPath("absolute")
        if (rel.contains('\\')) throw BadPath("backslash")
        val segments = rel.split('/')
        for (segment in segments) {
            if (segment.isEmpty()) throw BadPath("empty-segment")
            if (segment == ".") throw BadPath("dot-segment")
            if (segment == "..") throw BadPath("dotdot")
        }
        return segments.joinToString("/")
    }

    fun resolve(root: File, rel: String): File {
        val clean = normalize(rel)
        val base = root.canonicalFile
        val target = File(base, clean).canonicalFile
        if (target != base && !target.path.startsWith(base.path + File.separator)) {
            throw BadPath("escapes-root")
        }
        return target
    }
}

/** vera-host/1 — the five verbs, and honest errors for everything else. */
class HostService(private val root: File, private val platform: String) {
    companion object {
        const val MAX_READ = 65536
        const val PROTOCOL = "vera-host/1"
    }

    fun handle(line: String): String {
        val request = line.trim()
        if (request.isEmpty()) return "ERR E_EMPTY empty request"
        val verb = request.substringBefore(' ').uppercase()
        val argument = if (request.contains(' ')) request.substringAfter(' ').trim() else ""
        return try {
            when (verb) {
                "PING" -> "OK pong"
                "CAPS" -> caps()
                "LIST" -> list(argument)
                "STAT" -> stat(argument)
                "READ" -> read(argument)
                else -> "ERR E_UNSUPPORTED $verb"
            }
        } catch (bad: HostPaths.BadPath) {
            "ERR E_BADPATH ${bad.reason}"
        } catch (missing: NoSuchFileException) {
            "ERR E_NOENT ${missing.path}"
        } catch (other: Exception) {
            "ERR E_INTERNAL ${other.javaClass.simpleName}"
        }
    }

    private fun caps(): String = buildString {
        append("OK platform=").append(escape(platform))
        append(";read=true;write=false;sensors=none;root=app-private")
        append(";protocol=").append(PROTOCOL)
    }

    private fun list(argument: String): String {
        val target = if (argument.isEmpty()) root.canonicalFile else HostPaths.resolve(root, argument)
        if (!target.exists()) throw NoSuchFileException(argument)
        if (!target.isDirectory) return "ERR E_NOTDIR ${escape(argument)}"
        val entries = target.listFiles()?.sortedBy { it.name.lowercase() } ?: emptyList()
        val records = entries.joinToString("|") { entry ->
            val kind = if (entry.isDirectory) "dir" else "file"
            val size = if (entry.isDirectory) 0L else entry.length()
            "${escape(entry.name)}:$kind:$size"
        }
        return if (records.isEmpty()) "OK count=0" else "OK count=${entries.size}|$records"
    }

    private fun stat(argument: String): String {
        if (argument.isEmpty()) throw HostPaths.BadPath("empty")
        val target = HostPaths.resolve(root, argument)
        if (!target.exists()) throw NoSuchFileException(argument)
        val kind = if (target.isDirectory) "dir" else "file"
        val size = if (target.isDirectory) 0L else target.length()
        return "OK type=$kind;size=$size"
    }

    private fun read(argument: String): String {
        if (argument.isEmpty()) throw HostPaths.BadPath("empty")
        val target = HostPaths.resolve(root, argument)
        if (!target.exists()) throw NoSuchFileException(argument)
        if (target.isDirectory) return "ERR E_ISDIR ${escape(argument)}"
        val size = target.length()
        if (size > MAX_READ) return "ERR E_TOOBIG $size"
        val bytes = target.readBytes()
        return "OK size=${bytes.size};hex=${hex(bytes)}"
    }

    private fun hex(bytes: ByteArray): String {
        val digits = "0123456789abcdef"
        val out = StringBuilder(bytes.size * 2)
        for (byte in bytes) {
            val value = byte.toInt() and 0xff
            out.append(digits[value ushr 4]).append(digits[value and 0x0f])
        }
        return out.toString()
    }

    /** Escape the separators so a file name can never break the framing. */
    fun escape(value: String): String {
        val out = StringBuilder(value.length)
        for (character in value) {
            when {
                character == '%' -> out.append("%25")
                character == '|' -> out.append("%7C")
                character == ':' -> out.append("%3A")
                character == ';' -> out.append("%3B")
                character.code < 0x20 || character.code == 0x7f -> out.append("%").append(String.format("%02X", character.code))
                else -> out.append(character)
            }
        }
        return out.toString()
    }
}

class NoSuchFileException(val path: String) : Exception("no such path: $path")

/** Loopback only. A host that binds 0.0.0.0 is a different, unreviewed thing. */
class HostServer(private val service: HostService, private val port: Int = 0) : AutoCloseable {
    private val running = AtomicBoolean(true)
    private var socket: ServerSocket? = null

    fun bind(): Int {
        val server = ServerSocket()
        server.reuseAddress = true
        server.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), port))
        socket = server
        return server.localPort
    }

    fun acceptLoop() {
        val server = socket ?: return
        while (running.get()) {
            val client = try {
                server.accept()
            } catch (closed: Exception) {
                break
            }
            client.use { handle(it) }
        }
    }

    fun handle(client: Socket) {
        val reader = client.getInputStream().bufferedReader(Charsets.UTF_8)
        val writer = client.getOutputStream().bufferedWriter(Charsets.UTF_8)
        while (true) {
            val line = reader.readLine() ?: break
            writer.write(service.handle(line))
            writer.write("\n")
            writer.flush()
        }
    }

    override fun close() {
        running.set(false)
        socket?.close()
    }
}
