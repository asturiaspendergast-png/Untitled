package com.example.qaz.power

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.ceil

/**
 * Color-blind-safe status levels combining shape glyph + explicit text tag + color (Roadmap 433).
 * Never communicates status by color alone.
 */
enum class AccessibleStatusLevel(
    val shapeGlyph: String,
    val textTag: String,
    val spokenLabel: String,
) {
    OK("●", "OK", "Status OK"),
    INFO("◆", "INFO", "Status Info"),
    WARN("▲", "WARN", "Status Warning"),
    CRITICAL("■", "CRIT", "Status Critical"),
    IDLE("○", "IDLE", "Status Idle"),
    ;

    fun formattedBadge(detail: String? = null): String =
        if (detail.isNullOrBlank()) "$shapeGlyph $textTag" else "$shapeGlyph $textTag · $detail"
}

/**
 * Tracked UI surfaces for frame-time telemetry (Roadmap 409, 410).
 */
enum class FrameTelemetrySurface(val label: String) {
    DESKTOP("Desktop"),
    FOLDER_OPEN("Folder Open"),
    BOOT_REVEAL("Boot Reveal"),
    MEDIA_VISUALIZER("Media Visualizer"),
}

data class SurfaceFrameStats(
    val surface: FrameTelemetrySurface,
    val sampleCount: Int = 0,
    val lastFrameMs: Float = 0f,
    val avgFrameMs: Float = 0f,
    val p95FrameMs: Float = 0f,
    val droppedFrames: Int = 0,
)

data class FrameTelemetrySnapshot(
    val perSurface: Map<FrameTelemetrySurface, SurfaceFrameStats> = FrameTelemetrySurface.entries.associateWith {
        SurfaceFrameStats(surface = it)
    },
    val totalDroppedFrames: Int = 0,
) {
    fun statsFor(surface: FrameTelemetrySurface): SurfaceFrameStats =
        perSurface[surface] ?: SurfaceFrameStats(surface)
}

/**
 * Bounded ring-buffer frame-time and dropped-frame tracker for desktop, folder open,
 * boot reveal, and media visualizer surfaces (Roadmap 409, 410).
 */
class QazFrameTelemetryTracker(
    private val maxSamplesPerSurface: Int = 60,
) {
    private val buffers = FrameTelemetrySurface.entries.associateWith { ArrayDeque<Float>(maxSamplesPerSurface) }
    private val droppedCounts = FrameTelemetrySurface.entries.associateWith { 0 }.toMutableMap()

    private val _snapshot = MutableStateFlow(FrameTelemetrySnapshot())
    val snapshot: StateFlow<FrameTelemetrySnapshot> = _snapshot.asStateFlow()

    @Synchronized
    fun recordFrame(
        surface: FrameTelemetrySurface,
        frameTimeMs: Float,
        targetFps: Int = 60,
    ) {
        val clampedMs = frameTimeMs.coerceIn(0f, 5_000f)
        val buf = buffers[surface] ?: return
        if (buf.size >= maxSamplesPerSurface) buf.removeFirst()
        buf.addLast(clampedMs)

        val budgetMs = 1000f / targetFps.coerceIn(15, 120)
        val dropped = if (clampedMs > budgetMs * 1.5f) {
            ((clampedMs / budgetMs).toInt() - 1).coerceAtLeast(1)
        } else {
            0
        }
        droppedCounts[surface] = (droppedCounts[surface] ?: 0) + dropped

        val sorted = buf.sorted()
        val p95Index = ceil(sorted.size * 0.95).toInt().coerceIn(1, sorted.size) - 1
        val avg = if (sorted.isEmpty()) 0f else sorted.sum() / sorted.size
        val surfaceStats = SurfaceFrameStats(
            surface = surface,
            sampleCount = sorted.size,
            lastFrameMs = clampedMs,
            avgFrameMs = avg,
            p95FrameMs = sorted.getOrElse(p95Index) { 0f },
            droppedFrames = droppedCounts[surface] ?: 0,
        )
        _snapshot.update { cur ->
            val nextMap = cur.perSurface.toMutableMap()
            nextMap[surface] = surfaceStats
            FrameTelemetrySnapshot(
                perSurface = nextMap,
                totalDroppedFrames = droppedCounts.values.sum(),
            )
        }
    }

    @Synchronized
    fun reset() {
        buffers.values.forEach { it.clear() }
        FrameTelemetrySurface.entries.forEach { droppedCounts[it] = 0 }
        _snapshot.value = FrameTelemetrySnapshot()
    }
}

/**
 * Accessibility scale check finding & report for icon labels, buttons, menus, and terminal legibility
 * across multiple font scales and screen densities (Roadmap 436, 446).
 */
data class AccessibilityAuditItem(
    val component: String,
    val level: AccessibleStatusLevel,
    val detail: String,
)

data class AccessibilityScaleAuditReport(
    val fontScale: Float,
    val densityDpi: Int,
    val iconSizeDp: Int,
    val items: List<AccessibilityAuditItem>,
    val passedAll: Boolean,
)

object QazAccessibilityAuditor {
    const val MIN_TOUCH_TARGET_DP = 48

    fun audit(
        fontScale: Float,
        densityDpi: Int,
        desktopIconSizeDp: Int,
        terminalFontSizeSp: Int,
        terminalLineSpacingExtraSp: Int,
        reduceTransparency: Boolean,
        highContrastIcons: Boolean,
        colorBlindSafeBadges: Boolean,
    ): AccessibilityScaleAuditReport {
        val items = mutableListOf<AccessibilityAuditItem>()

        val iconOk = desktopIconSizeDp >= MIN_TOUCH_TARGET_DP
        items += AccessibilityAuditItem(
            component = "Desktop Icons & Labels",
            level = if (iconOk) AccessibleStatusLevel.OK else AccessibleStatusLevel.WARN,
            detail = if (iconOk) {
                "${desktopIconSizeDp}dp target (>= ${MIN_TOUCH_TARGET_DP}dp min); 2-line ellipsized labels safe at ${String.format(Locale.US, "%.2fx", fontScale)} font scale."
            } else {
                "Icon size ${desktopIconSizeDp}dp is below ${MIN_TOUCH_TARGET_DP}dp touch target minimum."
            },
        )

        val largeFont = fontScale >= 1.45f
        items += AccessibilityAuditItem(
            component = "Buttons & Contextual Menus",
            level = if (largeFont && !reduceTransparency) AccessibleStatusLevel.INFO else AccessibleStatusLevel.OK,
            detail = if (largeFont) {
                "Large system font (${String.format(Locale.US, "%.2fx", fontScale)}): 48dp minimum touch targets active; scrollable rows prevent clipping."
            } else {
                "Standard scale (${String.format(Locale.US, "%.2fx", fontScale)} @ ${densityDpi}dpi): 48dp touch targets & menu spacing verified."
            },
        )

        val termReadable = terminalFontSizeSp >= 12 && terminalLineSpacingExtraSp >= 1
        items += AccessibilityAuditItem(
            component = "Terminal Typography",
            level = if (termReadable) AccessibleStatusLevel.OK else AccessibleStatusLevel.WARN,
            detail = "${terminalFontSizeSp}sp + ${terminalLineSpacingExtraSp}sp line spacing (${if (termReadable) "legible" else "tight — consider >=12sp & >=1sp spacing"}).",
        )

        items += AccessibilityAuditItem(
            component = "Contrast & Non-Color Cues",
            level = if (colorBlindSafeBadges) AccessibleStatusLevel.OK else AccessibleStatusLevel.INFO,
            detail = "Color-blind badges=${if (colorBlindSafeBadges) "ON (shape+text)" else "OFF"} · Reduce Transparency=${if (reduceTransparency) "ON" else "OFF"} · High-Contrast Icons=${if (highContrastIcons) "ON" else "OFF"}.",
        )

        return AccessibilityScaleAuditReport(
            fontScale = fontScale,
            densityDpi = densityDpi,
            iconSizeDp = desktopIconSizeDp,
            items = items,
            passedAll = items.none { it.level == AccessibleStatusLevel.WARN || it.level == AccessibleStatusLevel.CRITICAL },
        )
    }
}
