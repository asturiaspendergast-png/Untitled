package com.example.qaz.viewmodel

import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind

internal object QazWindowManagerHelper {

    fun openOrFocus(
        windows: List<FloatingWindowState>,
        route: DesktopRoute,
        linuxApp: LinuxAppKind? = null,
        title: String? = null,
    ): Pair<List<FloatingWindowState>, FloatingWindowState> {
        val windowId = if (route == DesktopRoute.LINUX_SUITE && linuxApp != null) {
            "win_${route.name}_${linuxApp.name}"
        } else {
            "win_${route.name}"
        }
        val topZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        val existing = windows.firstOrNull { it.id == windowId }
        if (existing != null) {
            val focused = existing.copy(isMinimized = false, zIndex = topZ)
            return windows.map { if (it.id == windowId) focused else it } to focused
        }
        val offsetStep = (windows.size % 5) * 26f
        val newTitle = title ?: if (route == DesktopRoute.LINUX_SUITE && linuxApp != null) {
            linuxApp.title
        } else {
            route.title
        }
        val defaultWidth = when (route) {
            DesktopRoute.TERMINAL, DesktopRoute.VIM_EDITOR -> 440f
            DesktopRoute.MEDIA_PLAYER, DesktopRoute.POWER_MANAGER -> 415f
            DesktopRoute.FILES, DesktopRoute.LINUX_SUITE -> 430f
            else -> 380f
        }
        val defaultHeight = when (route) {
            DesktopRoute.MEDIA_PLAYER, DesktopRoute.POWER_MANAGER -> 420f
            DesktopRoute.TERMINAL, DesktopRoute.FILES, DesktopRoute.LINUX_SUITE -> 360f
            else -> 330f
        }
        val created = FloatingWindowState(
            id = windowId,
            route = route,
            linuxApp = linuxApp,
            title = newTitle,
            xDp = 18f + offsetStep,
            yDp = 12f + offsetStep * 0.75f,
            widthDp = defaultWidth,
            heightDp = defaultHeight,
            zIndex = topZ,
            isMinimized = false,
            isMaximized = false,
        )
        return (windows + created) to created
    }

    fun focus(windows: List<FloatingWindowState>, id: String): List<FloatingWindowState> {
        val topZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        return windows.map {
            if (it.id == id) it.copy(isMinimized = false, zIndex = topZ) else it
        }
    }

    fun cascade(windows: List<FloatingWindowState>): List<FloatingWindowState> {
        return windows.mapIndexed { idx, win ->
            val step = (idx % 5) * 28f
            win.copy(
                xDp = 16f + step,
                yDp = 12f + step,
                widthDp = 390f,
                heightDp = 330f,
                isMinimized = false,
                isMaximized = false,
                zIndex = idx + 1,
            )
        }
    }

    fun tileVisible(
        windows: List<FloatingWindowState>,
        stageWidthDp: Float,
        stageHeightDp: Float,
    ): List<FloatingWindowState> {
        val visible = windows.filterNot { it.isMinimized }
        if (visible.isEmpty()) return windows
        val cols = if (visible.size >= 2 && stageWidthDp >= 500f) 2 else 1
        val rows = ((visible.size + cols - 1) / cols).coerceAtLeast(1)
        val cellW = ((stageWidthDp - 12f * (cols + 1)) / cols).coerceAtLeast(240f)
        val cellH = ((stageHeightDp - 10f * (rows + 1)) / rows).coerceAtLeast(200f)

        val map = mutableMapOf<String, FloatingWindowState>()
        visible.forEachIndexed { idx, win ->
            val col = idx % cols
            val row = idx / cols
            map[win.id] = win.copy(
                xDp = 12f + col * (cellW + 12f),
                yDp = 10f + row * (cellH + 10f),
                widthDp = cellW,
                heightDp = cellH,
                isMaximized = false,
            )
        }
        return windows.map { map[it.id] ?: it }
    }

    fun snapWithLayout(
        windows: List<FloatingWindowState>,
        layout: com.example.qaz.core.Win11SnapZoneLayout,
        stageWidthDp: Float,
        stageHeightDp: Float,
    ): List<FloatingWindowState> {
        val visible = windows.filterNot { it.isMinimized }
        if (visible.isEmpty()) return windows
        val usableW = (stageWidthDp - 16f).coerceAtLeast(240f)
        val usableH = (stageHeightDp - 16f).coerceAtLeast(200f)
        val gutter = 8f
        val updated = mutableMapOf<String, FloatingWindowState>()
        visible.forEachIndexed { idx, win ->
            val zone = com.example.qaz.core.QazWindows11SupportEngine.computeSnapZoneBounds(
                layout = layout,
                zoneIndex = idx % layout.zoneCount.coerceAtLeast(1),
            )
            val zoneW = (usableW * zone.widthFraction - gutter).coerceAtLeast(220f)
            val zoneH = (usableH * zone.heightFraction - gutter).coerceAtLeast(180f)
            val zoneX = (8f + usableW * zone.xFraction).coerceIn(4f, (stageWidthDp - zoneW).coerceAtLeast(4f))
            val zoneY = (8f + usableH * zone.yFraction).coerceIn(4f, (stageHeightDp - zoneH).coerceAtLeast(4f))
            updated[win.id] = win.copy(
                xDp = zoneX,
                yDp = zoneY,
                widthDp = zoneW,
                heightDp = zoneH,
                isMaximized = false,
                isMinimized = false,
            )
        }
        return windows.map { updated[it.id] ?: it }
    }

    fun snapHalf(
        win: FloatingWindowState,
        leftHalf: Boolean,
        stageWidthDp: Float,
        stageHeightDp: Float,
    ): FloatingWindowState {
        val halfW = ((stageWidthDp - 18f) / 2f).coerceAtLeast(220f)
        return win.copy(
            xDp = if (leftHalf) 6f else halfW + 12f,
            yDp = 6f,
            widthDp = halfW,
            heightDp = (stageHeightDp - 12f).coerceAtLeast(220f),
            isMaximized = false,
            isMinimized = false,
        )
    }

    fun setTierOverride(
        windows: List<FloatingWindowState>,
        windowId: String,
        tier: IsolationTier,
    ): List<FloatingWindowState> = windows.map {
        if (it.id == windowId) it.copy(tierOverride = tier) else it
    }

    fun setGroup(
        windows: List<FloatingWindowState>,
        windowId: String,
        groupTag: String,
    ): List<FloatingWindowState> {
        val clean = groupTag.trim().ifEmpty { "Workspace" }
        return windows.map {
            if (it.id == windowId) it.copy(groupTag = clean) else it
        }
    }

    fun minimizeGroup(
        windows: List<FloatingWindowState>,
        groupTag: String,
    ): List<FloatingWindowState> = windows.map {
        if (it.groupTag.equals(groupTag, ignoreCase = true)) it.copy(isMinimized = true) else it
    }

    fun restoreGroup(
        windows: List<FloatingWindowState>,
        groupTag: String,
    ): List<FloatingWindowState> {
        var nextZ = (windows.maxOfOrNull { it.zIndex } ?: 0) + 1
        return windows.map { win ->
            if (win.groupTag.equals(groupTag, ignoreCase = true)) {
                win.copy(isMinimized = false, zIndex = nextZ++)
            } else win
        }
    }
}
