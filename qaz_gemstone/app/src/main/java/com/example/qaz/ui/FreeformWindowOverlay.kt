package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.qaz.core.TierProtectionPolicy
import com.example.qaz.model.IsolationTier
import com.example.qaz.viewmodel.FloatingWindowState
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg

/**
 * Multi-window freeform stage: renders desktop backdrop plus any open,
 * non-minimized floating windows simultaneously with independent drag, resize,
 * snap, z-order focus, and per-window protection tier overrides.
 */
@Composable
fun FreeformWindowStage(
    floatingWindows: List<FloatingWindowState>,
    focusedWindowId: String?,
    activeWorkspaceTier: IsolationTier,
    onFocusWindow: (String) -> Unit,
    onMinimizeWindow: (String) -> Unit,
    onToggleMaximizeWindow: (String) -> Unit,
    onMoveWindow: (windowId: String, deltaXDp: Float, deltaYDp: Float, maxW: Float, maxH: Float) -> Unit,
    onResizeWindow: (windowId: String, deltaWDp: Float, deltaHDp: Float, maxW: Float, maxH: Float) -> Unit,
    onSnapWindow: (windowId: String, leftHalf: Boolean, stageW: Float, stageH: Float) -> Unit,
    onCloseWindow: (String) -> Unit,
    onSetWindowTierOverride: (String, IsolationTier) -> Unit,
    onCascadeWindows: () -> Unit,
    onTileWindows: (Float, Float) -> Unit,
    backdropContent: @Composable () -> Unit,
    windowContent: @Composable (FloatingWindowState) -> Unit,
    modifier: Modifier = Modifier,
    onSetWindowGroup: (String, String) -> Unit = { _, _ -> },
    onMinimizeWindowGroup: (String) -> Unit = {},
    onRestoreWindowGroup: (String) -> Unit = {},
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("freeform_window_stage"),
    ) {
        val stageWidthDp = maxWidth.value.coerceAtLeast(300f)
        val stageHeightDp = maxHeight.value.coerceAtLeast(260f)
        val density = LocalDensity.current.density

        backdropContent()

        val visibleWindows = floatingWindows.filterNot { it.isMinimized }.sortedBy { it.zIndex }
        visibleWindows.forEach { win ->
            val focused = win.id == focusedWindowId || win.id == visibleWindows.lastOrNull()?.id
            val effectiveTier = win.tierOverride ?: TierProtectionPolicy.recommendedTierFor(win.route, win.linuxApp)
            val accent = tierAccentColor(effectiveTier)

            val winWidthDp = if (win.isMaximized) (stageWidthDp - 8f) else win.widthDp.coerceIn(250f, (stageWidthDp - 8f).coerceAtLeast(250f))
            val winHeightDp = if (win.isMaximized) (stageHeightDp - 8f) else win.heightDp.coerceIn(210f, (stageHeightDp - 8f).coerceAtLeast(210f))
            val winXDp = if (win.isMaximized) 4f else win.xDp.coerceIn(0f, (stageWidthDp - winWidthDp).coerceAtLeast(0f))
            val winYDp = if (win.isMaximized) 4f else win.yDp.coerceIn(0f, (stageHeightDp - winHeightDp).coerceAtLeast(0f))

            var windowMenuOpen by remember(win.id) { mutableStateOf(false) }

            Surface(
                color = QazSurface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(if (focused) 1.6.dp else 1.dp, if (focused) accent else QazBorder),
                shadowElevation = if (focused) 14.dp else 4.dp,
                modifier = Modifier
                    .offset(x = winXDp.dp, y = winYDp.dp)
                    .width(winWidthDp.dp)
                    .height(winHeightDp.dp)
                    .zIndex(win.zIndex.toFloat())
                    .pointerInput(win.id, focused) {
                        if (!focused) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                onFocusWindow(win.id)
                            }
                        }
                    }
                    .testTag("floating_window_${win.id}"),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Draggable Title Bar with Dropdown Menu & Window Actions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (focused) accent.copy(alpha = 0.2f) else QazTerminalBg.copy(alpha = 0.85f))
                                .pointerInput(win.id, stageWidthDp, stageHeightDp) {
                                    detectDragGestures(
                                        onDragStart = { onFocusWindow(win.id) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            onMoveWindow(
                                                win.id,
                                                dragAmount.x / density,
                                                dragAmount.y / density,
                                                stageWidthDp,
                                                stageHeightDp,
                                            )
                                        },
                                    )
                                }
                                .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                .testTag("floating_titlebar_${win.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Drag ${win.title} window",
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )

                            Surface(
                                color = accent.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            ) {
                                Text(
                                    text = "L${effectiveTier.level}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }

                            Text(
                                text = win.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )

                            // Window Dropdown Menu
                            Box {
                                Surface(
                                    color = QazTerminalBg.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .sizeIn(minWidth = 38.dp, minHeight = 40.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            onFocusWindow(win.id)
                                            windowMenuOpen = true
                                        }
                                        .testTag("floating_menu_btn_${win.id}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Icon(Icons.Default.ExpandMore, contentDescription = "Window options menu", tint = QazCyan, modifier = Modifier.size(16.dp))
                                    }
                                }

                                DropdownMenu(
                                    expanded = windowMenuOpen,
                                    onDismissRequest = { windowMenuOpen = false },
                                    containerColor = QazSurfaceElevated,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Snap Left Half") },
                                        onClick = {
                                            windowMenuOpen = false
                                            onSnapWindow(win.id, true, stageWidthDp, stageHeightDp)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Snap Right Half") },
                                        onClick = {
                                            windowMenuOpen = false
                                            onSnapWindow(win.id, false, stageWidthDp, stageHeightDp)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Tile All Visible Windows") },
                                        onClick = {
                                            windowMenuOpen = false
                                            onTileWindows(stageWidthDp, stageHeightDp)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Cascade All Windows") },
                                        onClick = {
                                            windowMenuOpen = false
                                            onCascadeWindows()
                                        },
                                    )
                                    HorizontalDivider()
                                    IsolationTier.entries.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text("Pin Window Tier -> L${t.level} (${t.codeName})") },
                                            onClick = {
                                                windowMenuOpen = false
                                                onSetWindowTierOverride(win.id, t)
                                            },
                                        )
                                    }
                                    HorizontalDivider()
                                    listOf("Workspace", "Dev", "Media").forEach { grp ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (win.groupTag == grp) "Group: $grp (Active)" else "Assign Group -> $grp"
                                                )
                                            },
                                            onClick = {
                                                windowMenuOpen = false
                                                onSetWindowGroup(win.id, grp)
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Minimize Group (${win.groupTag})") },
                                        onClick = {
                                            windowMenuOpen = false
                                            onMinimizeWindowGroup(win.groupTag)
                                        },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Minimize Window") },
                                        onClick = {
                                            windowMenuOpen = false
                                            onMinimizeWindow(win.id)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Close Window", color = QazCoral) },
                                        onClick = {
                                            windowMenuOpen = false
                                            onCloseWindow(win.id)
                                        },
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onMinimizeWindow(win.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("floating_min_btn_${win.id}"),
                            ) {
                                Icon(Icons.Default.Minimize, contentDescription = "Minimize ${win.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onToggleMaximizeWindow(win.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("floating_max_btn_${win.id}"),
                            ) {
                                Icon(Icons.Default.CropSquare, contentDescription = "Maximize or restore ${win.title}", tint = QazCyan, modifier = Modifier.size(15.dp))
                            }
                            IconButton(
                                onClick = { onCloseWindow(win.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("floating_close_btn_${win.id}"),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close ${win.title}", tint = QazCoral, modifier = Modifier.size(16.dp))
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = QazBorder.copy(alpha = 0.7f))

                        // Active App Body Content
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(QazTerminalBg.copy(alpha = 0.35f)),
                        ) {
                            windowContent(win)
                        }
                    }

                    // Bottom-Right Resize Grip (when not maximized)
                    if (!win.isMaximized) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(48.dp)
                                .clip(RoundedCornerShape(topStart = 10.dp))
                                .background(accent.copy(alpha = 0.22f))
                                .pointerInput(win.id, stageWidthDp, stageHeightDp) {
                                    detectDragGestures(
                                        onDragStart = { onFocusWindow(win.id) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            onResizeWindow(
                                                win.id,
                                                dragAmount.x / density,
                                                dragAmount.y / density,
                                                stageWidthDp,
                                                stageHeightDp,
                                            )
                                        },
                                    )
                                }
                                .testTag("floating_resize_${win.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenWith,
                                contentDescription = "Resize ${win.title}",
                                tint = accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        if (floatingWindows.isNotEmpty()) {
            val grouped = floatingWindows.groupBy { it.groupTag }
            val topZ = (floatingWindows.maxOfOrNull { it.zIndex } ?: 1) + 2f
            Surface(
                color = QazSurfaceElevated.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 8.dp, end = 48.dp)
                    .zIndex(topZ)
                    .testTag("window_recent_tray"),
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    grouped.forEach { (grpName, wins) ->
                        val anyVisible = wins.any { !it.isMinimized }
                        Surface(
                            color = if (anyVisible) QazCyan.copy(alpha = 0.16f) else QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (anyVisible) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (anyVisible) onMinimizeWindowGroup(grpName) else onRestoreWindowGroup(grpName)
                                }
                                .testTag("window_group_chip_${grpName.lowercase()}"),
                        ) {
                            Text(
                                text = "$grpName (${wins.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (anyVisible) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                    floatingWindows.filter { it.isMinimized }.forEach { minWin ->
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onFocusWindow(minWin.id) }
                                .testTag("window_restore_chip_${minWin.id}"),
                        ) {
                            Text(
                                text = "Restore ${minWin.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
