package vera.host

import java.io.File

/**
 * A desktop host: the same service and server the APK runs, pointed at a
 * directory instead of app-private storage. This is what the Python probe
 * talks to, so the wire is tested against the real implementation rather than
 * a mock that agrees with itself.
 *
 * usage: JvmHostKt <port> <root>
 */
fun main(args: Array<String>) {
    val port = args.getOrNull(0)?.toIntOrNull() ?: 8787
    val root = File(args.getOrNull(1) ?: "build/android/jvm-root").canonicalFile
    root.mkdirs()
    val server = HostServer(HostService(root, "jvm"), port)
    val bound = server.bind()
    println("LISTENING $bound")
    System.out.flush()
    server.acceptLoop()
}
