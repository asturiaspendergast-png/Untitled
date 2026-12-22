package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.qaz.engines.QazX11PlotAndHexEngine
import com.example.qaz.engines.X11ManagedWindow
import com.example.qaz.engines.X11ServerState
import com.example.qaz.engines.X11WmLayoutMode
import com.example.qaz.model.X11AppKind
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun X11DisplayScreen(
    x11State: X11ServerState,
    ptyCount: Int,
    mountCount: Int,
    onToggleServer: () -> Unit,
    onLaunchWindow: (X11AppKind) -> Unit,
    onFocusWindow: (X11AppKind) -> Unit,
    onCloseWindow: (X11AppKind) -> Unit,
    onSpawnWindow: (X11AppKind) -> Unit = onLaunchWindow,
    onFocusWindowById: ((String) -> Unit)? = null,
    onMoveWindow: (String, Float, Float) -> Unit = { _, _, _ -> },
    onResizeWindow: (String, Float, Float) -> Unit = { _, _, _ -> },
    onToggleMinimizeWindow: (String) -> Unit = {},
    onToggleMaximizeWindow: (String) -> Unit = {},
    onToggleShadeWindow: (String) -> Unit = {},
    onCloseWindowById: ((String) -> Unit)? = null,
    onSwitchWorkspace: (Int) -> Unit = {},
    onTileWindows: (Float, Float) -> Unit = { _, _ -> },
    onCascadeWindows: () -> Unit = {},
    onSetFloatLayout: () -> Unit = {},
    onSnapWindow: (String, String, Float, Float) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var showEventLog by rememberSaveable { mutableStateOf(false) }
    var desktopWidthDp by remember { mutableStateOf(640f) }
    var desktopHeightDp by remember { mutableStateOf(420f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // X11 Display Server & Window Manager Top Bar
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QAZ Desktop WM · DISPLAY=${x11State.displayId}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (x11State.serverRunning) QazMagenta else MaterialTheme.colorScheme.onSurface,
                        )
                        val visibleInWs = x11State.windows.count {
                            it.workspace == x11State.activeWorkspace && !it.isMinimized
                        }
                        Text(
                            text = buildString {
                                append(
                                    if (x11State.serverRunning) {
                                        "IPC Stub 127.0.0.1:${x11State.port}"
                                    } else {
                                        "IPC Stub stopped"
                                    },
                                )
                                append(" · WS ${x11State.activeWorkspace}/4")
                                append(" · $visibleInWs visible (${x11State.windows.size} mapped)")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val guiTruth = remember {
                            com.example.qaz.contracts.QazCapabilityTruthRegistry.findById("cap_gui_compat")
                        }
                        Text(
                            text = buildString {
                                if (guiTruth != null) {
                                    append("[${guiTruth.state.label} · ${guiTruth.proofLevel.code}] ")
                                }
                                append(x11State.runtimeClassification)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = QazAmber,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("x11_runtime_truth_label"),
                        )
                    }

                    Button(
                        onClick = onToggleServer,
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("x11_toggle_server_btn"),
                    ) {
                        Icon(
                            imageVector = if (x11State.serverRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (x11State.serverRunning) "Stop X11 Server" else "Start X11 Server",
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (x11State.serverRunning) "Stop" else "Start")
                    }
                }

                // Workspace switcher + WM Layout Mode row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (1..4).forEach { ws ->
                        val isActiveWs = x11State.activeWorkspace == ws
                        val wsCount = x11State.windows.count { it.workspace == ws }
                        Surface(
                            color = if (isActiveWs) QazCyan.copy(alpha = 0.22f) else QazSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isActiveWs) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { onSwitchWorkspace(ws) }
                                .testTag("x11_ws_btn_$ws"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (wsCount > 0) "WS$ws($wsCount)" else "WS$ws",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isActiveWs) QazCyan else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    WmModeChip(
                        label = "Float",
                        selected = x11State.layoutMode == X11WmLayoutMode.FLOATING,
                        onClick = onSetFloatLayout,
                        tag = "x11_wm_float_btn",
                    )
                    WmModeChip(
                        label = "Tile",
                        selected = x11State.layoutMode == X11WmLayoutMode.TILING,
                        onClick = { onTileWindows(desktopWidthDp, desktopHeightDp) },
                        tag = "x11_wm_tile_btn",
                    )
                    WmModeChip(
                        label = "Cascade",
                        selected = x11State.layoutMode == X11WmLayoutMode.CASCADE,
                        onClick = onCascadeWindows,
                        tag = "x11_wm_cascade_btn",
                    )

                    val focusedId = x11State.focusedWindowId
                    if (focusedId != null) {
                        WmModeChip(
                            label = "Snap L",
                            selected = false,
                            onClick = { onSnapWindow(focusedId, "left", desktopWidthDp, desktopHeightDp) },
                            tag = "x11_wm_snap_left_btn",
                        )
                        WmModeChip(
                            label = "Snap R",
                            selected = false,
                            onClick = { onSnapWindow(focusedId, "right", desktopWidthDp, desktopHeightDp) },
                            tag = "x11_wm_snap_right_btn",
                        )
                    }
                }
            }
        }

        // Launch & Spawn X11 Apps Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            X11AppKind.entries.forEach { app ->
                val matchingCount = x11State.windows.count { it.appKind == app }
                val isOpen = matchingCount > 0
                val isFocused = isOpen && x11State.focusedWindow == app
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        color = if (isFocused) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isFocused) QazMagenta else QazBorder),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .clickable {
                                if (isOpen) onFocusWindow(app) else onLaunchWindow(app)
                            }
                            .testTag("x11_app_chip_${app.command}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = when {
                                    matchingCount > 1 -> "${app.command} ($matchingCount)"
                                    isOpen -> app.command
                                    else -> "+ ${app.command}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isFocused) QazMagenta else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (isOpen) {
                        IconButton(
                            onClick = { onSpawnWindow(app) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("x11_spawn_chip_${app.command}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Spawn extra ${app.command} window",
                                tint = QazCyan,
                            )
                        }
                    }
                }
            }
        }

        // Multi-Window X11 Compositor Desktop Canvas
        Surface(
            color = QazTerminalBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.48f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("x11_wm_desktop"),
            ) {
                desktopWidthDp = maxWidth.value
                desktopHeightDp = maxHeight.value

                // Root X11 desktop subtle crosshatch grid
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 32.dp.toPx()
                    val gridColor = QazBorder.copy(alpha = 0.22f)
                    var x = 0f
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                }

                val visibleWindows = remember(x11State.windows, x11State.activeWorkspace) {
                    x11State.windows
                        .filter { it.workspace == x11State.activeWorkspace && !it.isMinimized }
                        .sortedBy { it.zIndex }
                }

                if (visibleWindows.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Workspace ${x11State.activeWorkspace} is clear on DISPLAY=${x11State.displayId}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onLaunchWindow(X11AppKind.XCLOCK) },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("x11_empty_spawn_xclock_btn"),
                        ) {
                            Text("Map xclock here")
                        }
                    }
                } else {
                    visibleWindows.forEach { win ->
                        X11WindowFrame(
                            window = win,
                            isFocused = win.id == x11State.focusedWindowId,
                            desktopWidthDp = maxWidth.value,
                            desktopHeightDp = maxHeight.value,
                            x11State = x11State,
                            ptyCount = ptyCount,
                            mountCount = mountCount,
                            onFocus = {
                                onFocusWindowById?.invoke(win.id) ?: onFocusWindow(win.appKind)
                            },
                            onMove = { newX, newY -> onMoveWindow(win.id, newX, newY) },
                            onResize = { newW, newH -> onResizeWindow(win.id, newW, newH) },
                            onMinimize = { onToggleMinimizeWindow(win.id) },
                            onMaximize = { onToggleMaximizeWindow(win.id) },
                            onShade = { onToggleShadeWindow(win.id) },
                            onClose = {
                                onCloseWindowById?.invoke(win.id) ?: onCloseWindow(win.appKind)
                            },
                        )
                    }
                }
            }
        }

        // Bottom WM Window Taskbar + Event Log Toggle
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("x11_wm_taskbar"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (x11State.windows.isEmpty()) {
                        Text(
                            text = "No mapped clients",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    } else {
                        x11State.windows.forEach { win ->
                            val isFocused = win.id == x11State.focusedWindowId && !win.isMinimized
                            val accent = when {
                                win.isMinimized -> QazAmber
                                isFocused -> QazMagenta
                                else -> QazCyan
                            }
                            Surface(
                                color = if (isFocused) QazMagenta.copy(alpha = 0.18f) else QazSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isFocused) QazMagenta else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable {
                                        if (win.isMinimized) {
                                            onToggleMinimizeWindow(win.id)
                                        } else {
                                            onFocusWindowById?.invoke(win.id) ?: onFocusWindow(win.appKind)
                                        }
                                    }
                                    .testTag("x11_taskbar_item_${win.id}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = buildString {
                                            append("[W${win.workspace}] ${win.appKind.command}")
                                            if (win.isMinimized) append(" (min)")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { showEventLog = !showEventLog },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("x11_log_toggle_btn"),
                ) {
                    Icon(
                        imageVector = if (showEventLog) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = if (showEventLog) "Hide X11 Event Log" else "Show X11 Event Log",
                        tint = QazCyan,
                    )
                }
            }
        }

        if (showEventLog) {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .testTag("x11_event_log"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                ) {
                    x11State.x11Log.forEach { entry ->
                        Text(
                            text = entry,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WmModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        color = if (selected) QazViolet.copy(alpha = 0.24f) else QazSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) QazViolet else QazBorder),
        modifier = Modifier
            .sizeIn(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) QazViolet else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun X11WindowFrame(
    window: X11ManagedWindow,
    isFocused: Boolean,
    desktopWidthDp: Float,
    desktopHeightDp: Float,
    x11State: X11ServerState,
    ptyCount: Int,
    mountCount: Int,
    onFocus: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onShade: () -> Unit,
    onClose: () -> Unit,
) {
    val density = LocalDensity.current.density
    val latestWin by rememberUpdatedState(window)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnResize by rememberUpdatedState(onResize)
    val latestOnFocus by rememberUpdatedState(onFocus)

    val titleBarHeightDp = 50f
    val maxX = (desktopWidthDp - 140f).coerceAtLeast(0f)
    val maxY = (desktopHeightDp - titleBarHeightDp).coerceAtLeast(0f)

    val effectiveX = if (window.isMaximized) 4f else window.xDp.coerceIn(0f, maxX)
    val effectiveY = if (window.isMaximized) 4f else window.yDp.coerceIn(0f, maxY)
    val effectiveWidth = if (window.isMaximized) {
        (desktopWidthDp - 8f).coerceAtLeast(220f)
    } else {
        window.widthDp.coerceAtMost((desktopWidthDp - effectiveX - 4f).coerceAtLeast(220f))
    }
    val effectiveHeight = when {
        window.isShaded -> titleBarHeightDp
        window.isMaximized -> (desktopHeightDp - 8f).coerceAtLeast(180f)
        else -> window.heightDp.coerceAtMost((desktopHeightDp - effectiveY - 4f).coerceAtLeast(160f))
    }

    val borderColor = if (isFocused) QazMagenta else QazBorder
    val titleBg = if (isFocused) QazSurfaceElevated else QazSurface

    Surface(
        color = QazTerminalBg.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (effectiveX * density).roundToInt(),
                    y = (effectiveY * density).roundToInt(),
                )
            }
            .size(width = effectiveWidth.dp, height = effectiveHeight.dp)
            .zIndex(window.zIndex.toFloat())
            .pointerInput(window.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    latestOnFocus()
                }
            }
            .testTag("x11_win_${window.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Draggable X11 WM Titlebar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(titleBarHeightDp.dp)
                        .background(titleBg)
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = { latestOnFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val cur = latestWin
                                    if (!cur.isMaximized) {
                                        val dxDp = dragAmount.x / density
                                        val dyDp = dragAmount.y / density
                                        latestOnMove(cur.xDp + dxDp, cur.yDp + dyDp)
                                    }
                                },
                            )
                        }
                        .padding(start = 10.dp, end = 2.dp)
                        .testTag("x11_win_titlebar_${window.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFocused) QazMagenta else QazCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onShade,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("x11_win_shade_${window.id}"),
                    ) {
                        Icon(
                            imageVector = if (window.isShaded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = if (window.isShaded) "Unshade window" else "Shade window",
                            tint = QazViolet,
                        )
                    }
                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("x11_win_min_${window.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Minimize,
                            contentDescription = "Minimize window",
                            tint = QazAmber,
                        )
                    }
                    IconButton(
                        onClick = onMaximize,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("x11_win_max_${window.id}"),
                    ) {
                        Icon(
                            imageVector = if (window.isMaximized) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                            contentDescription = if (window.isMaximized) "Restore window" else "Maximize window",
                            tint = QazEmerald,
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("x11_win_close_${window.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close window",
                            tint = QazCoral,
                        )
                    }
                }

                if (!window.isShaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                    ) {
                        when (window.appKind) {
                            X11AppKind.XCLOCK -> XClockCanvasWindow()
                            X11AppKind.XSYSMON -> XSysMonCanvasWindow(x11State, ptyCount, mountCount)
                            X11AppKind.XCALC -> XCalcWindow()
                            X11AppKind.XDRAW -> XDrawCanvasWindow()
                            X11AppKind.XPLOT -> XPlotCanvasWindow()
                            X11AppKind.XHEX -> XHexCanvasWindow()
                        }
                    }
                }
            }

            // Bottom-right Resize Handle
            if (!window.isShaded && !window.isMaximized) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp)
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = { latestOnFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val cur = latestWin
                                    val dwDp = dragAmount.x / density
                                    val dhDp = dragAmount.y / density
                                    latestOnResize(cur.widthDp + dwDp, cur.heightDp + dhDp)
                                },
                            )
                        }
                        .testTag("x11_win_resize_${window.id}"),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Canvas(
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp),
                    ) {
                        drawLine(
                            color = QazCyan.copy(alpha = 0.75f),
                            start = Offset(size.width * 0.2f, size.height),
                            end = Offset(size.width, size.height * 0.2f),
                            strokeWidth = 2.5f,
                        )
                        drawLine(
                            color = QazMagenta.copy(alpha = 0.85f),
                            start = Offset(size.width * 0.55f, size.height),
                            end = Offset(size.width, size.height * 0.55f),
                            strokeWidth = 2.5f,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun XClockCanvasWindow() {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            tick++
            delay(1000L)
        }
    }
    val cal = remember(tick) { Calendar.getInstance() }
    val sec = cal.get(Calendar.SECOND)
    val min = cal.get(Calendar.MINUTE)
    val hr = cal.get(Calendar.HOUR)
    val digital = "%02d:%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), min, sec)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(136.dp)
                .testTag("xclock_canvas"),
        ) {
            val radius = size.minDimension * 0.44f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = QazCyan.copy(alpha = 0.25f), radius = radius, center = center, style = Stroke(4f))
            for (i in 0 until 12) {
                val angle = (i * 30.0 - 90.0) * PI / 180.0
                val p1 = Offset(center.x + (radius * 0.84f * cos(angle)).toFloat(), center.y + (radius * 0.84f * sin(angle)).toFloat())
                val p2 = Offset(center.x + (radius * 0.96f * cos(angle)).toFloat(), center.y + (radius * 0.96f * sin(angle)).toFloat())
                drawLine(QazCyan, p1, p2, strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
            val hrAngle = (((hr + min / 60.0) * 30.0) - 90.0) * PI / 180.0
            val minAngle = (((min + sec / 60.0) * 6.0) - 90.0) * PI / 180.0
            val secAngle = ((sec * 6.0) - 90.0) * PI / 180.0

            drawLine(
                color = QazViolet,
                start = center,
                end = Offset(center.x + (radius * 0.52f * cos(hrAngle)).toFloat(), center.y + (radius * 0.52f * sin(hrAngle)).toFloat()),
                strokeWidth = 7f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = QazCyan,
                start = center,
                end = Offset(center.x + (radius * 0.74f * cos(minAngle)).toFloat(), center.y + (radius * 0.74f * sin(minAngle)).toFloat()),
                strokeWidth = 4.5f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = QazMagenta,
                start = center,
                end = Offset(center.x + (radius * 0.85f * cos(secAngle)).toFloat(), center.y + (radius * 0.85f * sin(secAngle)).toFloat()),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round,
            )
            drawCircle(color = QazEmerald, radius = 5f, center = center)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = digital,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = QazCyan,
        )
    }
}

@Composable
private fun XSysMonCanvasWindow(
    x11State: X11ServerState,
    ptyCount: Int,
    mountCount: Int,
) {
    val runtime = Runtime.getRuntime()
    val usedMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)).toInt()
    val maxMb = (runtime.maxMemory() / (1024 * 1024)).toInt().coerceAtLeast(1)
    val heapRatio = (usedMb.toFloat() / maxMb.toFloat()).coerceIn(0.05f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("KERNEL & QAZWM TELEMETRY (DISPLAY=:0)", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
        TelemetryBar("JVM Heap Memory", "$usedMb MB / $maxMb MB", heapRatio, QazCyan)
        TelemetryBar("Active PTY Sessions", "$ptyCount / 4", (ptyCount / 4f).coerceIn(0.1f, 1f), QazViolet)
        TelemetryBar("X11 Mapped Windows", "${x11State.windows.size} (WS ${x11State.activeWorkspace})", (x11State.windows.size / 6f).coerceIn(0.1f, 1f), QazMagenta)
        TelemetryBar("Mounted SAF Volumes", "$mountCount active", (mountCount / 4f).coerceIn(0.08f, 1f), QazEmerald)
    }
}

@Composable
private fun TelemetryBar(label: String, valueText: String, fraction: Float, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = barColor)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            drawRoundRect(color = QazBorder.copy(alpha = 0.4f), size = size)
            drawRoundRect(
                color = barColor,
                size = androidx.compose.ui.geometry.Size(size.width * fraction, size.height),
            )
        }
    }
}

@Composable
private fun XCalcWindow() {
    var display by rememberSaveable { mutableStateOf("0") }
    var pendingOp by rememberSaveable { mutableStateOf<String?>(null) }
    var acc by rememberSaveable { mutableStateOf(0.0) }
    var resetNext by rememberSaveable { mutableStateOf(false) }

    fun pressDigit(d: String) {
        display = if (resetNext || display == "0") {
            resetNext = false
            if (d == ".") "0." else d
        } else {
            if (d == "." && display.contains(".")) display else display + d
        }
    }

    fun applyOp(nextOp: String?) {
        val current = display.toDoubleOrNull() ?: 0.0
        val result = when (pendingOp) {
            "+" -> acc + current
            "-" -> acc - current
            "*" -> acc * current
            "/" -> if (current == 0.0) 0.0 else acc / current
            else -> current
        }
        acc = result
        display = if (result % 1.0 == 0.0) result.toLong().toString() else "%.4f".format(result).trimEnd('0').trimEnd('.')
        pendingOp = nextOp
        resetNext = true
    }

    val rows = listOf(
        listOf("7", "8", "9", "/"),
        listOf("4", "5", "6", "*"),
        listOf("1", "2", "3", "-"),
        listOf("C", "0", "=", "+"),
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, QazCyan),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = display,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = QazCyan,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("xcalc_display"),
            )
        }

        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { key ->
                    OutlinedButton(
                        onClick = {
                            when (key) {
                                "C" -> {
                                    display = "0"
                                    acc = 0.0
                                    pendingOp = null
                                }
                                "+", "-", "*", "/" -> applyOp(key)
                                "=" -> applyOp(null)
                                else -> pressDigit(key)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .sizeIn(minHeight = 48.dp),
                    ) {
                        Text(key, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private data class DrawStroke(val color: Color, val points: List<Offset>)

@Composable
private fun XDrawCanvasWindow() {
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activeColor by remember { mutableStateOf(QazCyan) }
    val palette = listOf(QazCyan, QazMagenta, QazEmerald, QazAmber, Color.White)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                palette.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .clickable { activeColor = swatch },
                    )
                }
            }
            OutlinedButton(
                onClick = { strokes.clear() },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("Clear")
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(QazTerminalBg, RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            strokes.add(DrawStroke(activeColor, listOf(start)))
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val lastIdx = strokes.lastIndex
                            if (lastIdx >= 0) {
                                val last = strokes[lastIdx]
                                strokes[lastIdx] = last.copy(points = last.points + change.position)
                            }
                        },
                    )
                }
                .testTag("xdraw_canvas"),
        ) {
            strokes.forEach { stroke ->
                if (stroke.points.size >= 2) {
                    val path = Path().apply {
                        moveTo(stroke.points.first().x, stroke.points.first().y)
                        stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path = path, color = stroke.color, style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

@Composable
private fun XPlotCanvasWindow() {
    var rawSeries by rememberSaveable { mutableStateOf("12, 18, 15, 27, 34, 29, 41, 38") }
    val series = remember(rawSeries) { QazX11PlotAndHexEngine.parsePlotSeries(rawSeries, "xplot Telemetry") }
    val sparkline = remember(series) { QazX11PlotAndHexEngine.renderAsciiSparkline(series) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(
                onClick = { rawSeries = "12, 18, 15, 27, 34, 29, 41, 38" },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("Telemetry")
            }
            OutlinedButton(
                onClick = { rawSeries = "0, 5, 9, 10, 7, 2, -4, -9, -10, -5, 0" },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("Sine Wave")
            }
            OutlinedButton(
                onClick = { rawSeries = "2, 4, 8, 16, 32, 64, 128" },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("Exp 2^n")
            }
        }

        OutlinedTextField(
            value = rawSeries,
            onValueChange = { rawSeries = it },
            singleLine = true,
            label = { Text("CSV / Space Series", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("xplot_input"),
        )

        Text(
            text = "pts=${series.values.size} · min=${String.format(Locale.US, "%.1f", series.minValue)} · max=${String.format(Locale.US, "%.1f", series.maxValue)} · $sparkline",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = QazEmerald,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("xplot_stats"),
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("xplot_canvas")
                .background(QazSurface, RoundedCornerShape(10.dp))
                .padding(8.dp),
        ) {
            val vals = series.values
            val minV = series.minValue
            val span = (series.maxValue - minV).takeIf { it > 1e-9 } ?: 1.0
            val count = vals.size.coerceAtLeast(1)

            // Reference axis grid
            for (g in 1..3) {
                val gy = size.height * (g / 4f)
                drawLine(QazBorder.copy(alpha = 0.35f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            }

            if (count == 1) {
                val pt = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = QazCyan, radius = 7f, center = pt)
            } else {
                val points = vals.mapIndexed { idx, v ->
                    val x = (idx.toFloat() / (count - 1).toFloat()) * size.width
                    val norm = ((v - minV) / span).toFloat().coerceIn(0f, 1f)
                    val y = size.height - norm * size.height
                    Offset(x, y)
                }
                val path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path = path, color = QazCyan, style = Stroke(width = 4f, cap = StrokeCap.Round))
                points.forEach { pt ->
                    drawCircle(color = QazMagenta, radius = 5f, center = pt)
                }
            }
        }
    }
}

@Composable
private fun XHexCanvasWindow() {
    var payloadText by rememberSaveable { mutableStateOf("QAZWM::DISPLAY=:0") }
    var sampleBytes by remember { mutableStateOf(payloadText.toByteArray(Charsets.UTF_8)) }
    val inspection = remember(sampleBytes) { QazX11PlotAndHexEngine.inspectBytes("xhex-buffer", sampleBytes, 128) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val text = "QAZWM::DISPLAY=:0"
                    payloadText = text
                    sampleBytes = text.toByteArray(Charsets.UTF_8)
                },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("UTF-8")
            }
            OutlinedButton(
                onClick = {
                    payloadText = "\\x7FELF QAZ"
                    sampleBytes = byteArrayOf(0x7F, 0x45, 0x4C, 0x46, 0x02, 0x01, 0x01, 0x00, 0x51, 0x41, 0x5A)
                },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("ELF Header")
            }
            OutlinedButton(
                onClick = {
                    payloadText = "PNG"
                    sampleBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
                },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("PNG Magic")
            }
            OutlinedButton(
                onClick = {
                    payloadText = "GGUF"
                    sampleBytes = byteArrayOf(0x47, 0x47, 0x55, 0x46, 0x03, 0x00, 0x00, 0x00)
                },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text("GGUF")
            }
        }

        OutlinedTextField(
            value = payloadText,
            onValueChange = {
                payloadText = it
                sampleBytes = it.toByteArray(Charsets.UTF_8)
            },
            singleLine = true,
            label = { Text("UTF-8 Payload", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("xhex_input"),
        )

        Text(
            text = "Magic: ${inspection.detectedMagic} · ${inspection.totalBytes} B",
            style = MaterialTheme.typography.labelSmall,
            color = QazAmber,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("xhex_magic_badge"),
        )

        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("xhex_dump_view"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                inspection.lines.forEach { row ->
                    Text(
                        text = "${row.offsetHex}: ${row.hexBytes} | ${row.asciiPreview}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazCyan,
                    )
                }
            }
        }
    }
}
