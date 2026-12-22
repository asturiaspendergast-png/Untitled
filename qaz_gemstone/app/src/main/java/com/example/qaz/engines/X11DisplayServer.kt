package com.example.qaz.engines

import com.example.qaz.model.X11AppKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.ceil
import kotlin.math.sqrt

enum class X11WmLayoutMode(val label: String) {
    FLOATING("Float"),
    TILING("Tile"),
    CASCADE("Cascade"),
}

data class X11ManagedWindow(
    val id: String,
    val appKind: X11AppKind,
    val title: String,
    val workspace: Int = 1,
    val xDp: Float = 16f,
    val yDp: Float = 16f,
    val widthDp: Float = 300f,
    val heightDp: Float = 250f,
    val zIndex: Int = 1,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val isShaded: Boolean = false,
)

private fun defaultXclockWindow(): X11ManagedWindow = X11ManagedWindow(
    id = "win_xclock_1",
    appKind = X11AppKind.XCLOCK,
    title = X11AppKind.XCLOCK.windowTitle,
    workspace = 1,
    xDp = 16f,
    yDp = 16f,
    widthDp = 300f,
    heightDp = 296f,
    zIndex = 1,
)

data class X11ServerState(
    val displayId: String = ":0",
    val port: Int = 6000,
    val serverRunning: Boolean = false,
    val activeWindows: List<X11AppKind> = listOf(X11AppKind.XCLOCK),
    val focusedWindow: X11AppKind = X11AppKind.XCLOCK,
    val windows: List<X11ManagedWindow> = listOf(defaultXclockWindow()),
    val focusedWindowId: String? = "win_xclock_1",
    val activeWorkspace: Int = 1,
    val layoutMode: X11WmLayoutMode = X11WmLayoutMode.FLOATING,
    val runtimeClassification: String = "QAZ-Native Compose Desktop & Localhost IPC Stub (Not X11 Binary Protocol)",
    val x11Log: List<String> = listOf("QAZWM Native Desktop & Localhost IPC Stub ready on DISPLAY=:0 (Simulated X11 Surface)"),
)

/**
 * QAZ-native Compose multi-window Desktop Window Manager (`QAZWM`) with a localhost
 * line-oriented IPC stub on 127.0.0.1:6000 (or ephemeral fallback if busy).
 *
 * Truth classification (GX-01): Windows are QAZ Jetpack Compose applets rather than
 * external binary X11 protocol clients or a nested Wayland/Xwayland compositor.
 */
class X11DisplayServer {
    private val _state = MutableStateFlow(X11ServerState())
    val state: StateFlow<X11ServerState> = _state.asStateFlow()

    private val running = AtomicBoolean(false)
    private val socketLock = Any()
    private val stateLock = Any()
    private var nextWindowSeq = 2
    private var lastViewportWidthDp = 640f
    private var lastViewportHeightDp = 420f
    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "qaz-x11-display").apply { isDaemon = true }
    }

    fun startLoopbackServer() {
        if (!running.compareAndSet(false, true)) return
        runCatching {
            executor.execute {
                try {
                    val socket = runCatching {
                        ServerSocket(6000, 8, InetAddress.getByName("127.0.0.1"))
                    }.getOrElse {
                        ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
                    }
                    synchronized(socketLock) {
                        if (!running.get()) {
                            runCatching { socket.close() }
                            return@execute
                        }
                        serverSocket = socket
                    }
                    val boundPort = socket.localPort
                    synchronized(stateLock) {
                        _state.value = _state.value.copy(serverRunning = true, port = boundPort)
                    }
                    appendLog("X11 loopback socket listening on 127.0.0.1:$boundPort (DISPLAY=:0)")

                    while (running.get() && !socket.isClosed) {
                        val client = runCatching { socket.accept() }.getOrNull() ?: break
                        val remote = client.remoteSocketAddress?.toString() ?: "local"
                        appendLog("X11 client connected: $remote")
                        runCatching {
                            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                            val line = reader.readLine()
                            if (!line.isNullOrBlank()) {
                                appendLog("X11 event: ${line.take(64)}")
                            }
                            client.close()
                        }
                    }
                } catch (ex: Exception) {
                    appendLog("X11 server notice: ${ex.message ?: "loopback stopped"}")
                } finally {
                    synchronized(socketLock) {
                        runCatching { serverSocket?.close() }
                        serverSocket = null
                    }
                    synchronized(stateLock) {
                        _state.value = _state.value.copy(serverRunning = false)
                    }
                    running.set(false)
                }
            }
        }.onFailure {
            running.set(false)
        }
    }

    fun stopLoopbackServer() {
        running.set(false)
        synchronized(socketLock) {
            runCatching { serverSocket?.close() }
            serverSocket = null
        }
        synchronized(stateLock) {
            _state.value = _state.value.copy(serverRunning = false)
        }
        appendLog("X11 loopback socket stopped.")
    }

    fun launchWindow(app: X11AppKind, allowDuplicate: Boolean = false): X11ManagedWindow {
        val result: X11ManagedWindow
        val logMsg: String
        synchronized(stateLock) {
            val cur = _state.value
            val existing = if (!allowDuplicate) cur.windows.firstOrNull { it.appKind == app } else null
            if (existing != null) {
                val maxZ = (cur.windows.maxOfOrNull { it.zIndex } ?: 0) + 1
                val updated = cur.windows.map { win ->
                    if (win.id == existing.id) {
                        win.copy(isMinimized = false, zIndex = maxZ)
                    } else {
                        win
                    }
                }
                result = updated.first { it.id == existing.id }
                _state.value = syncDerivedState(
                    cur.copy(
                        windows = updated,
                        focusedWindowId = result.id,
                        activeWorkspace = result.workspace,
                    ),
                )
                logMsg = "X11 window raised: ${result.id} (${app.command}) on WS ${result.workspace}"
            } else {
                val ws = cur.activeWorkspace
                val wsCount = cur.windows.count { it.workspace == ws }
                val step = (wsCount % 6) * 26f
                val maxZ = (cur.windows.maxOfOrNull { it.zIndex } ?: 0) + 1
                val id = "win_${app.command}_${nextWindowSeq++}"
                val newWin = X11ManagedWindow(
                    id = id,
                    appKind = app,
                    title = app.windowTitle,
                    workspace = ws,
                    xDp = 16f + step,
                    yDp = 16f + step,
                    widthDp = 300f,
                    heightDp = 296f,
                    zIndex = maxZ,
                )
                val withAdded = cur.windows + newWin
                val laidOut = when (cur.layoutMode) {
                    X11WmLayoutMode.TILING -> applyTilingToList(
                        windows = withAdded,
                        workspace = ws,
                        containerWidthDp = lastViewportWidthDp,
                        containerHeightDp = lastViewportHeightDp,
                    )
                    X11WmLayoutMode.CASCADE -> applyCascadeToList(withAdded, ws)
                    X11WmLayoutMode.FLOATING -> withAdded
                }
                result = laidOut.first { it.id == id }
                _state.value = syncDerivedState(
                    cur.copy(
                        windows = laidOut,
                        focusedWindowId = id,
                    ),
                )
                logMsg = "X11 window mapped: $id (${app.command}) on DISPLAY=${cur.displayId} WS $ws"
            }
        }
        appendLog(logMsg)
        return result
    }

    fun focusWindow(app: X11AppKind) {
        val targetId: String? = synchronized(stateLock) {
            val cur = _state.value
            val candidate = cur.windows.lastOrNull { it.appKind == app && it.workspace == cur.activeWorkspace }
                ?: cur.windows.lastOrNull { it.appKind == app }
            candidate?.id
        }
        if (targetId != null) {
            focusWindowById(targetId)
        } else {
            launchWindow(app, allowDuplicate = false)
        }
    }

    fun focusWindowById(windowId: String) {
        var raisedWin: X11ManagedWindow? = null
        synchronized(stateLock) {
            val cur = _state.value
            val target = cur.windows.firstOrNull { it.id == windowId } ?: return
            val maxZ = (cur.windows.maxOfOrNull { it.zIndex } ?: 0) + 1
            val updated = cur.windows.map { win ->
                if (win.id == windowId) {
                    win.copy(zIndex = maxZ, isMinimized = false).also { raisedWin = it }
                } else {
                    win
                }
            }
            _state.value = syncDerivedState(
                cur.copy(
                    windows = updated,
                    focusedWindowId = windowId,
                    activeWorkspace = target.workspace,
                ),
            )
        }
        raisedWin?.let { appendLog("QAZWM focus: ${it.id} (${it.appKind.command}) z=${it.zIndex}") }
    }

    fun moveWindow(windowId: String, xDp: Float, yDp: Float) {
        synchronized(stateLock) {
            val cur = _state.value
            val maxZ = (cur.windows.maxOfOrNull { it.zIndex } ?: 0) + 1
            val updated = cur.windows.map { win ->
                if (win.id == windowId) {
                    win.copy(
                        xDp = xDp.coerceIn(0f, 1600f),
                        yDp = yDp.coerceIn(0f, 1600f),
                        isMaximized = false,
                        zIndex = maxZ,
                    )
                } else {
                    win
                }
            }
            _state.value = syncDerivedState(
                cur.copy(
                    windows = updated,
                    focusedWindowId = windowId,
                    layoutMode = if (cur.layoutMode == X11WmLayoutMode.TILING) X11WmLayoutMode.FLOATING else cur.layoutMode,
                ),
            )
        }
    }

    fun resizeWindow(windowId: String, widthDp: Float, heightDp: Float) {
        synchronized(stateLock) {
            val cur = _state.value
            val updated = cur.windows.map { win ->
                if (win.id == windowId) {
                    win.copy(
                        widthDp = widthDp.coerceIn(220f, 1400f),
                        heightDp = heightDp.coerceIn(160f, 1000f),
                        isMaximized = false,
                        isShaded = false,
                    )
                } else {
                    win
                }
            }
            _state.value = syncDerivedState(
                cur.copy(
                    windows = updated,
                    layoutMode = if (cur.layoutMode == X11WmLayoutMode.TILING) X11WmLayoutMode.FLOATING else cur.layoutMode,
                ),
            )
        }
    }

    fun toggleMinimizeWindow(windowId: String) {
        var logMsg: String? = null
        synchronized(stateLock) {
            val cur = _state.value
            val target = cur.windows.firstOrNull { it.id == windowId } ?: return
            val nextMin = !target.isMinimized
            val maxZ = (cur.windows.maxOfOrNull { it.zIndex } ?: 0) + 1
            val updated = cur.windows.map { win ->
                if (win.id == windowId) {
                    win.copy(
                        isMinimized = nextMin,
                        zIndex = if (!nextMin) maxZ else win.zIndex,
                    )
                } else {
                    win
                }
            }
            val nextFocusId = if (nextMin && cur.focusedWindowId == windowId) {
                updated
                    .filter { it.workspace == cur.activeWorkspace && !it.isMinimized }
                    .maxByOrNull { it.zIndex }
                    ?.id
            } else if (!nextMin) {
                windowId
            } else {
                cur.focusedWindowId
            }
            _state.value = syncDerivedState(
                cur.copy(
                    windows = updated,
                    focusedWindowId = nextFocusId,
                    activeWorkspace = if (!nextMin) target.workspace else cur.activeWorkspace,
                ),
            )
            logMsg = "QAZWM ${if (nextMin) "minimized" else "restored"}: ${target.id}"
        }
        logMsg?.let(::appendLog)
    }

    fun toggleMaximizeWindow(windowId: String) {
        var logMsg: String? = null
        synchronized(stateLock) {
            val cur = _state.value
            val target = cur.windows.firstOrNull { it.id == windowId } ?: return
            val nextMax = !target.isMaximized
            val maxZ = (cur.windows.maxOfOrNull { it.zIndex } ?: 0) + 1
            val updated = cur.windows.map { win ->
                if (win.id == windowId) {
                    win.copy(
                        isMaximized = nextMax,
                        isMinimized = false,
                        isShaded = if (nextMax) false else win.isShaded,
                        zIndex = maxZ,
                    )
                } else {
                    win
                }
            }
            _state.value = syncDerivedState(
                cur.copy(
                    windows = updated,
                    focusedWindowId = windowId,
                ),
            )
            logMsg = "QAZWM ${if (nextMax) "maximized" else "unmaximized"}: ${target.id}"
        }
        logMsg?.let(::appendLog)
    }

    fun toggleShadeWindow(windowId: String) {
        var logMsg: String? = null
        synchronized(stateLock) {
            val cur = _state.value
            val target = cur.windows.firstOrNull { it.id == windowId } ?: return
            val nextShaded = !target.isShaded
            val updated = cur.windows.map { win ->
                if (win.id == windowId) {
                    win.copy(
                        isShaded = nextShaded,
                        isMaximized = if (nextShaded) false else win.isMaximized,
                    )
                } else {
                    win
                }
            }
            _state.value = syncDerivedState(cur.copy(windows = updated))
            logMsg = "QAZWM ${if (nextShaded) "shaded" else "unshaded"}: ${target.id}"
        }
        logMsg?.let(::appendLog)
    }

    fun snapWindow(
        windowId: String,
        side: String,
        containerWidthDp: Float = lastViewportWidthDp,
        containerHeightDp: Float = lastViewportHeightDp,
    ) {
        val safeW = containerWidthDp.coerceAtLeast(300f)
        val safeH = containerHeightDp.coerceAtLeast(240f)
        val pad = 8f
        val halfW = ((safeW - pad * 3f) / 2f).coerceAtLeast(180f)
        val fullH = (safeH - pad * 2f).coerceAtLeast(180f)
        val isRight = side.equals("right", ignoreCase = true)
        val targetX = if (isRight) pad * 2f + halfW else pad
        synchronized(stateLock) {
            lastViewportWidthDp = safeW
            lastViewportHeightDp = safeH
            val cur = _state.value
            val maxZ = (cur.windows.maxOfOrNull { it.zIndex } ?: 0) + 1
            val updated = cur.windows.map { win ->
                if (win.id == windowId) {
                    win.copy(
                        xDp = targetX,
                        yDp = pad,
                        widthDp = halfW,
                        heightDp = fullH,
                        isMaximized = false,
                        isMinimized = false,
                        isShaded = false,
                        zIndex = maxZ,
                    )
                } else {
                    win
                }
            }
            _state.value = syncDerivedState(
                cur.copy(
                    windows = updated,
                    focusedWindowId = windowId,
                    layoutMode = X11WmLayoutMode.FLOATING,
                ),
            )
        }
        appendLog("QAZWM snapped $windowId -> ${if (isRight) "right" else "left"}")
    }

    fun closeWindow(app: X11AppKind) {
        synchronized(stateLock) {
            val cur = _state.value
            val remaining = cur.windows.filterNot { it.appKind == app }
            val nextFocusId = remaining
                .filter { it.workspace == cur.activeWorkspace && !it.isMinimized }
                .maxByOrNull { it.zIndex }
                ?.id
                ?: remaining.maxByOrNull { it.zIndex }?.id
            _state.value = syncDerivedState(
                cur.copy(
                    windows = remaining,
                    focusedWindowId = nextFocusId,
                ),
            )
        }
        appendLog("X11 window unmapped: ${app.command}")
    }

    fun closeWindowById(windowId: String) {
        var closedApp: X11AppKind? = null
        synchronized(stateLock) {
            val cur = _state.value
            closedApp = cur.windows.firstOrNull { it.id == windowId }?.appKind
            val remaining = cur.windows.filterNot { it.id == windowId }
            val nextFocusId = if (cur.focusedWindowId == windowId) {
                remaining
                    .filter { it.workspace == cur.activeWorkspace && !it.isMinimized }
                    .maxByOrNull { it.zIndex }
                    ?.id
                    ?: remaining.maxByOrNull { it.zIndex }?.id
            } else {
                cur.focusedWindowId
            }
            _state.value = syncDerivedState(
                cur.copy(
                    windows = remaining,
                    focusedWindowId = nextFocusId,
                ),
            )
        }
        appendLog("QAZWM closed window $windowId (${closedApp?.command ?: "unknown"})")
    }

    fun switchWorkspace(workspace: Int) {
        val targetWs = workspace.coerceIn(1, 4)
        synchronized(stateLock) {
            val cur = _state.value
            val nextFocus = cur.windows
                .filter { it.workspace == targetWs && !it.isMinimized }
                .maxByOrNull { it.zIndex }
                ?.id
            _state.value = syncDerivedState(
                cur.copy(
                    activeWorkspace = targetWs,
                    focusedWindowId = nextFocus ?: cur.focusedWindowId,
                ),
            )
        }
        appendLog("QAZWM workspace -> WS $targetWs")
    }

    fun setLayoutMode(
        mode: X11WmLayoutMode,
        containerWidthDp: Float = lastViewportWidthDp,
        containerHeightDp: Float = lastViewportHeightDp,
    ) {
        when (mode) {
            X11WmLayoutMode.TILING -> tileWorkspace(containerWidthDp, containerHeightDp)
            X11WmLayoutMode.CASCADE -> cascadeWorkspace()
            X11WmLayoutMode.FLOATING -> {
                synchronized(stateLock) {
                    _state.value = _state.value.copy(layoutMode = X11WmLayoutMode.FLOATING)
                }
                appendLog("QAZWM layout -> Float")
            }
        }
    }

    fun tileWorkspace(
        containerWidthDp: Float = lastViewportWidthDp,
        containerHeightDp: Float = lastViewportHeightDp,
    ) {
        val safeW = containerWidthDp.coerceAtLeast(300f)
        val safeH = containerHeightDp.coerceAtLeast(240f)
        synchronized(stateLock) {
            lastViewportWidthDp = safeW
            lastViewportHeightDp = safeH
            val cur = _state.value
            val tiled = applyTilingToList(
                windows = cur.windows,
                workspace = cur.activeWorkspace,
                containerWidthDp = safeW,
                containerHeightDp = safeH,
            )
            _state.value = syncDerivedState(
                cur.copy(
                    windows = tiled,
                    layoutMode = X11WmLayoutMode.TILING,
                ),
            )
        }
        appendLog("QAZWM tiled WS ${_state.value.activeWorkspace} (${safeW.toInt()}x${safeH.toInt()}dp)")
    }

    fun cascadeWorkspace() {
        synchronized(stateLock) {
            val cur = _state.value
            val cascaded = applyCascadeToList(cur.windows, cur.activeWorkspace)
            _state.value = syncDerivedState(
                cur.copy(
                    windows = cascaded,
                    layoutMode = X11WmLayoutMode.CASCADE,
                ),
            )
        }
        appendLog("QAZWM cascaded WS ${_state.value.activeWorkspace}")
    }

    fun formatWindowManagerSummary(): String {
        val s = _state.value
        val activeCount = s.windows.count { it.workspace == s.activeWorkspace && !it.isMinimized }
        return buildString {
            appendLine("=== QAZWM X11 WINDOW MANAGER · DISPLAY=${s.displayId} ===")
            appendLine("Server    : ${if (s.serverRunning) "RUNNING 127.0.0.1:${s.port}" else "STOPPED"}")
            appendLine("Workspace : WS ${s.activeWorkspace}/4 · Layout=${s.layoutMode.label} · Visible=$activeCount/${s.windows.size}")
            if (s.windows.isEmpty()) {
                appendLine("Windows   : (none)")
            } else {
                s.windows.sortedBy { it.zIndex }.forEach { w ->
                    val flags = buildList {
                        if (w.id == s.focusedWindowId) add("FOCUSED")
                        if (w.isMinimized) add("MIN")
                        if (w.isMaximized) add("MAX")
                        if (w.isShaded) add("SHADED")
                    }.joinToString(",").ifEmpty { "NORMAL" }
                    appendLine(
                        "  ${w.id} [${w.appKind.command}] ws=${w.workspace} " +
                            "geom=${w.xDp.toInt()},${w.yDp.toInt()} ${w.widthDp.toInt()}x${w.heightDp.toInt()} " +
                            "z=${w.zIndex} ($flags)",
                    )
                }
            }
            append("Subcommands: status|list|spawn <app>|focus <app|id>|tile|cascade|float|ws <1..4>|min <id|app>|max <id|app>|shade <id|app>|snap <left|right>|close <id|app>")
        }
    }

    private fun applyTilingToList(
        windows: List<X11ManagedWindow>,
        workspace: Int,
        containerWidthDp: Float,
        containerHeightDp: Float,
    ): List<X11ManagedWindow> {
        val visibleIds = windows
            .filter { it.workspace == workspace && !it.isMinimized }
            .sortedBy { it.zIndex }
            .map { it.id }
        if (visibleIds.isEmpty()) return windows

        val pad = 8f
        val cols = if (containerWidthDp < 420f) 1 else ceil(sqrt(visibleIds.size.toDouble())).toInt().coerceAtLeast(1)
        val rows = ceil(visibleIds.size.toDouble() / cols.toDouble()).toInt().coerceAtLeast(1)
        val tileW = ((containerWidthDp - pad * (cols + 1)) / cols).coerceAtLeast(220f)
        val tileH = ((containerHeightDp - pad * (rows + 1)) / rows).coerceAtLeast(170f)

        val placementById = visibleIds.mapIndexed { idx, id ->
            val col = idx % cols
            val row = idx / cols
            val x = pad + col * (tileW + pad)
            val y = pad + row * (tileH + pad)
            id to (x to y)
        }.toMap()

        return windows.map { win ->
            val pos = placementById[win.id]
            if (pos != null) {
                win.copy(
                    xDp = pos.first,
                    yDp = pos.second,
                    widthDp = tileW,
                    heightDp = tileH,
                    isMaximized = false,
                    isShaded = false,
                )
            } else {
                win
            }
        }
    }

    private fun applyCascadeToList(
        windows: List<X11ManagedWindow>,
        workspace: Int,
    ): List<X11ManagedWindow> {
        val visibleIds = windows
            .filter { it.workspace == workspace && !it.isMinimized }
            .sortedBy { it.zIndex }
            .map { it.id }
        if (visibleIds.isEmpty()) return windows

        val baseZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        val posById = visibleIds.mapIndexed { idx, id ->
            val offset = 14f + (idx % 6) * 28f
            id to Triple(offset, offset, baseZ + idx)
        }.toMap()

        return windows.map { win ->
            val target = posById[win.id]
            if (target != null) {
                win.copy(
                    xDp = target.first,
                    yDp = target.second,
                    widthDp = 300f,
                    heightDp = 296f,
                    zIndex = target.third,
                    isMaximized = false,
                    isShaded = false,
                )
            } else {
                win
            }
        }
    }

    private fun syncDerivedState(candidate: X11ServerState): X11ServerState {
        val distinctKinds = candidate.windows.map { it.appKind }.distinct()
        val focusedWin = candidate.windows.firstOrNull { it.id == candidate.focusedWindowId }
            ?: candidate.windows.filter { it.workspace == candidate.activeWorkspace && !it.isMinimized }.maxByOrNull { it.zIndex }
            ?: candidate.windows.lastOrNull()
        return candidate.copy(
            activeWindows = distinctKinds,
            focusedWindow = focusedWin?.appKind ?: X11AppKind.XCLOCK,
            focusedWindowId = focusedWin?.id,
        )
    }

    private fun appendLog(msg: String) {
        synchronized(stateLock) {
            _state.value = _state.value.copy(x11Log = (_state.value.x11Log + msg).takeLast(32))
        }
    }

    fun shutdown() {
        stopLoopbackServer()
        executor.shutdownNow()
    }
}
