package vera.host.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import vera.host.HostServer
import vera.host.HostService
import java.io.File
import kotlin.concurrent.thread

/**
 * The phone half of vera-host/1.
 *
 * It serves a read-only view of the app's **private** storage on 127.0.0.1 and
 * shows the address and capability report on screen. It does not touch
 * /sdcard: one root versus two stores (A02/A07) is undecided, and a build that
 * silently picked one would be answering the owner's question for them.
 */
class MainActivity : Activity() {
    private var server: HostServer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = File(filesDir, "vera").apply { mkdirs() }
        val seed = File(root, "README.md")
        if (!seed.exists()) {
            seed.writeText("# Vera host storage\n\nThis directory is the root this host serves.\n")
        }

        val title = TextView(this).apply {
            text = "VERA HOST 1"
            textSize = 18f
            setTextColor(Color.parseColor("#111111"))
            typeface = Typeface.MONOSPACE
            setPadding(40, 40, 40, 16)
        }
        val body = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#1b1b1b"))
            typeface = Typeface.MONOSPACE
            gravity = Gravity.START
            setPadding(40, 8, 40, 40)
        }

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(title)
            addView(body)
        }
        setContentView(ScrollView(this).apply { addView(column) })

        val service = HostService(root, "android-${Build.VERSION.RELEASE}")
        val host = HostServer(service, 0)

        body.text = runCatching {
            val port = host.bind()
            server = host
            // The port is ephemeral, so it is announced rather than guessed:
            // `android_probe --device` reads this line through adb to forward.
            Log.i("VeraHost", "listening=$port root=${root.path}")
            thread(isDaemon = true, name = "vera-host") { host.acceptLoop() }

            val caps = service.handle("CAPS").removePrefix("OK ")
            val lines = buildList {
                add("listening  127.0.0.1:$port")
                add("root       app-private (filesDir/vera)")
                add("write      false — v1 is read-only")
                add("")
                add("caps:")
                caps.split(';').forEach { add("  $it") }
                add("")
                add("try: PING · CAPS · LIST · STAT README.md · READ README.md")
            }
            lines.joinToString("\n")
        }.getOrElse { failure ->
            Log.e("VeraHost", "did not start", failure)
            "host did not start: ${failure.javaClass.simpleName}: ${failure.message}"
        }
    }

    override fun onDestroy() {
        server?.close()
        server = null
        super.onDestroy()
    }
}
