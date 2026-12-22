package com.example.qaz.engines

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class QazWindowSnapZone(
    val code: String,
    val label: String,
    val shortcutHint: String,
) {
    LEFT_HALF("left", "Left Half", "Alt+Left"),
    RIGHT_HALF("right", "Right Half", "Alt+Right"),
    TOP_LEFT_QUAD("tl", "Top-Left Quadrant", "Alt+1"),
    TOP_RIGHT_QUAD("tr", "Top-Right Quadrant", "Alt+2"),
    BOTTOM_LEFT_QUAD("bl", "Bottom-Left Quadrant", "Alt+3"),
    BOTTOM_RIGHT_QUAD("br", "Bottom-Right Quadrant", "Alt+4"),
    CENTER_FOCUS("center", "Center Focus", "Alt+C"),
    MAXIMIZED("max", "Maximized", "Alt+Up");

    companion object {
        fun fromToken(raw: String?): QazWindowSnapZone? {
            val q = raw?.trim()?.lowercase()?.replace('-', '_').orEmpty()
            return entries.firstOrNull {
                it.code == q || it.name.lowercase() == q
            }
        }
    }
}

data class QazWindowBoundsDp(
    val xDp: Int,
    val yDp: Int,
    val widthDp: Int,
    val heightDp: Int,
)

data class QazSnappedWindowEntry(
    val windowId: String,
    val title: String,
    val snapZone: QazWindowSnapZone,
    val zOrder: Int,
    val minimized: Boolean = false,
    val boundsDp: QazWindowBoundsDp,
)

/**
 * Qphase 25: Freeform Window Snap Zones, Tiling Shortcuts & Z-Order Deck.
 *
 * Computes exact non-overlapping half/quadrant snap regions for any dynamic container viewport,
 * manages Z-order focus elevation and keyboard cycling, and supports minimize-to-bar pills.
 */
object QazWindowSnapAndDeckEngine {

    private val _deck = MutableStateFlow<List<QazSnappedWindowEntry>>(emptyList())
    val deck: StateFlow<List<QazSnappedWindowEntry>> = _deck.asStateFlow()

    fun computeSnapBounds(
        zone: QazWindowSnapZone,
        viewportWidthDp: Int,
        viewportHeightDp: Int,
        insetPaddingDp: Int = 8,
    ): QazWindowBoundsDp {
        val pad = insetPaddingDp.coerceIn(0, 32)
        val usableW = (viewportWidthDp - pad * 2).coerceAtLeast(200)
        val usableH = (viewportHeightDp - pad * 2).coerceAtLeast(200)
        val halfW = (usableW - pad) / 2
        val halfH = (usableH - pad) / 2

        return when (zone) {
            QazWindowSnapZone.LEFT_HALF -> QazWindowBoundsDp(pad, pad, halfW, usableH)
            QazWindowSnapZone.RIGHT_HALF -> QazWindowBoundsDp(pad + halfW + pad, pad, usableW - halfW - pad, usableH)
            QazWindowSnapZone.TOP_LEFT_QUAD -> QazWindowBoundsDp(pad, pad, halfW, halfH)
            QazWindowSnapZone.TOP_RIGHT_QUAD -> QazWindowBoundsDp(pad + halfW + pad, pad, usableW - halfW - pad, halfH)
            QazWindowSnapZone.BOTTOM_LEFT_QUAD -> QazWindowBoundsDp(pad, pad + halfH + pad, halfW, usableH - halfH - pad)
            QazWindowSnapZone.BOTTOM_RIGHT_QUAD -> QazWindowBoundsDp(pad + halfW + pad, pad + halfH + pad, usableW - halfW - pad, usableH - halfH - pad)
            QazWindowSnapZone.CENTER_FOCUS -> {
                val cw = (usableW * 0.76f).roundToInt()
                val ch = (usableH * 0.78f).roundToInt()
                QazWindowBoundsDp(pad + (usableW - cw) / 2, pad + (usableH - ch) / 2, cw, ch)
            }
            QazWindowSnapZone.MAXIMIZED -> QazWindowBoundsDp(pad, pad, usableW, usableH)
        }
    }

    fun openOrSnapWindow(
        windowId: String,
        title: String,
        zone: QazWindowSnapZone = QazWindowSnapZone.CENTER_FOCUS,
        viewportWidthDp: Int = 960,
        viewportHeightDp: Int = 640,
    ): QazSnappedWindowEntry {
        val cleanId = windowId.trim()
        val current = _deck.value
        val nextZ = (current.maxOfOrNull { it.zOrder } ?: 0) + 1
        val bounds = computeSnapBounds(zone, viewportWidthDp, viewportHeightDp)
        val entry = QazSnappedWindowEntry(
            windowId = cleanId,
            title = title.trim().ifEmpty { cleanId },
            snapZone = zone,
            zOrder = nextZ,
            minimized = false,
            boundsDp = bounds,
        )
        val updated = current.filterNot { it.windowId == cleanId } + entry
        _deck.value = updated.sortedBy { it.zOrder }

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "window_snap",
            summary = "Snapped '${entry.title}' -> ${zone.label} (${bounds.widthDp}x${bounds.heightDp}dp @ ${bounds.xDp},${bounds.yDp}, z=${entry.zOrder})",
            outcome = "OK",
        )
        return entry
    }

    fun minimizeWindow(windowId: String): QazSnappedWindowEntry? {
        val current = _deck.value
        val match = current.firstOrNull { it.windowId.equals(windowId.trim(), ignoreCase = true) } ?: return null
        val updated = match.copy(minimized = true)
        _deck.value = current.map { if (it.windowId == updated.windowId) updated else it }
        return updated
    }

    fun restoreWindow(windowId: String): QazSnappedWindowEntry? {
        val current = _deck.value
        val match = current.firstOrNull { it.windowId.equals(windowId.trim(), ignoreCase = true) } ?: return null
        val nextZ = (current.maxOfOrNull { it.zOrder } ?: 0) + 1
        val updated = match.copy(minimized = false, zOrder = nextZ)
        _deck.value = current.map { if (it.windowId == updated.windowId) updated else it }.sortedBy { it.zOrder }
        return updated
    }

    fun cycleFocusNext(): QazSnappedWindowEntry? {
        val visible = _deck.value.filterNot { it.minimized }.sortedBy { it.zOrder }
        if (visible.isEmpty()) return null
        val target = visible.first() // lowest Z rises to top
        return restoreWindow(target.windowId)
    }

    fun closeWindow(windowId: String): Boolean {
        val before = _deck.value
        val after = before.filterNot { it.windowId.equals(windowId.trim(), ignoreCase = true) }
        _deck.value = after
        return after.size < before.size
    }

    fun resetForTest() {
        _deck.value = emptyList()
    }

    fun formatCliReport(entries: List<QazSnappedWindowEntry> = _deck.value): String = buildString {
        appendLine("=== QAZ WINDOW SNAP ZONES & Z-ORDER DECK (Qphase 25) ===")
        val top = entries.filterNot { it.minimized }.maxByOrNull { it.zOrder }
        appendLine("Windows: ${entries.size} total · ${entries.count { it.minimized }} minimized · Focused=${top?.title ?: "None"}")
        if (entries.isEmpty()) {
            appendLine("  (Deck empty — snap a window with `qaz-snap snap <id> <left|right|tl|tr|bl|br|center|max>`)")
        } else {
            entries.sortedByDescending { it.zOrder }.forEach { w ->
                val stateTag = if (w.minimized) "MINIMIZED" else "z=${w.zOrder}"
                appendLine("  • [${w.windowId}] ${w.title} · ${w.snapZone.label} (${w.boundsDp.xDp},${w.boundsDp.yDp} ${w.boundsDp.widthDp}x${w.boundsDp.heightDp}dp) · $stateTag")
            }
        }
        append("Usage: qaz-snap [list|snap <id> <left|right|tl|tr|bl|br|center|max>|min <id>|restore <id>|cycle|close <id>]")
    }
}
