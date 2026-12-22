package com.example.qaz.engines

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class QazWindowSizeClass(val label: String) {
    COMPACT("Compact (<600dp)"),
    MEDIUM("Medium (600–839dp)"),
    EXPANDED("Expanded (>=840dp)"),
}

enum class QazDevicePosture(val label: String) {
    FLAT("Flat Handheld / Tablet"),
    HALF_OPENED_BOOK("Foldable Book Posture"),
    HALF_OPENED_TABLETOP("Foldable Tabletop Posture"),
    EXTERNAL_DESKTOP("External Desktop / Windowed"),
}

enum class QazNavigationChrome(val label: String) {
    BOTTOM_NAVIGATION_BAR("NavigationBar (Bottom)"),
    SIDE_NAVIGATION_RAIL("NavigationRail (Side)"),
}

enum class QazCanonicalPattern(val label: String) {
    SINGLE_PANE("Single Pane"),
    SUPPORTING_PANE("Supporting Pane"),
    LIST_DETAIL_TWO_PANE("List-Detail Two-Pane"),
}

data class QazAdaptiveLayoutSpec(
    val widthDp: Int = 412,
    val heightDp: Int = 915,
    val sizeClass: QazWindowSizeClass = QazWindowSizeClass.COMPACT,
    val posture: QazDevicePosture = QazDevicePosture.FLAT,
    val navigationChrome: QazNavigationChrome = QazNavigationChrome.BOTTOM_NAVIGATION_BAR,
    val canonicalPattern: QazCanonicalPattern = QazCanonicalPattern.SINGLE_PANE,
    val maxContentWidthDp: Int = 600,
    val hingeSafeGutterDp: Int = 0,
    val gridColumns: Int = 4,
    val sidePaneRatio: Float = 0f,
)

/**
 * Qphase 41: Adaptive Tablet, Foldable Posture & External Desktop Canonical Layout Engine.
 *
 * Resolves container-width Window Size Classes (Compact / Medium / Expanded) and foldable
 * hinge postures into M3 canonical layouts (`NavigationBar` vs `NavigationRail`,
 * `Single Pane` vs `Supporting Pane` vs `List-Detail`) with hinge-safe gutters.
 */
object QazAdaptiveLayoutPostureEngine {

    private val _activeSpec = MutableStateFlow(resolveLayout(412, 915, QazDevicePosture.FLAT))
    val activeSpec: StateFlow<QazAdaptiveLayoutSpec> = _activeSpec.asStateFlow()

    fun resolveLayout(
        availableWidthDp: Int,
        availableHeightDp: Int,
        posture: QazDevicePosture = QazDevicePosture.FLAT,
        hingeWidthDp: Int = 0,
    ): QazAdaptiveLayoutSpec {
        val w = availableWidthDp.coerceAtLeast(320)
        val h = availableHeightDp.coerceAtLeast(320)

        val sizeClass = when {
            w >= 840 || posture == QazDevicePosture.EXTERNAL_DESKTOP -> QazWindowSizeClass.EXPANDED
            w >= 600 -> QazWindowSizeClass.MEDIUM
            else -> QazWindowSizeClass.COMPACT
        }

        val chrome = when (sizeClass) {
            QazWindowSizeClass.COMPACT -> QazNavigationChrome.BOTTOM_NAVIGATION_BAR
            QazWindowSizeClass.MEDIUM, QazWindowSizeClass.EXPANDED -> QazNavigationChrome.SIDE_NAVIGATION_RAIL
        }

        val pattern = when {
            posture == QazDevicePosture.HALF_OPENED_BOOK -> QazCanonicalPattern.LIST_DETAIL_TWO_PANE
            sizeClass == QazWindowSizeClass.EXPANDED -> QazCanonicalPattern.LIST_DETAIL_TWO_PANE
            sizeClass == QazWindowSizeClass.MEDIUM -> QazCanonicalPattern.SUPPORTING_PANE
            else -> QazCanonicalPattern.SINGLE_PANE
        }

        val hingeGutter = when (posture) {
            QazDevicePosture.HALF_OPENED_BOOK, QazDevicePosture.HALF_OPENED_TABLETOP ->
                hingeWidthDp.coerceAtLeast(24)
            else -> 0
        }

        val columns = when (sizeClass) {
            QazWindowSizeClass.COMPACT -> 4
            QazWindowSizeClass.MEDIUM -> 6
            QazWindowSizeClass.EXPANDED -> 8
        }

        val ratio = when (pattern) {
            QazCanonicalPattern.SINGLE_PANE -> 0f
            QazCanonicalPattern.SUPPORTING_PANE -> 0.34f
            QazCanonicalPattern.LIST_DETAIL_TWO_PANE -> 0.42f
        }

        return QazAdaptiveLayoutSpec(
            widthDp = w,
            heightDp = h,
            sizeClass = sizeClass,
            posture = posture,
            navigationChrome = chrome,
            canonicalPattern = pattern,
            maxContentWidthDp = if (sizeClass == QazWindowSizeClass.COMPACT) w else 1200,
            hingeSafeGutterDp = hingeGutter,
            gridColumns = columns,
            sidePaneRatio = ratio,
        )
    }

    fun applyLayout(
        availableWidthDp: Int,
        availableHeightDp: Int,
        posture: QazDevicePosture = QazDevicePosture.FLAT,
        hingeWidthDp: Int = 0,
    ): QazAdaptiveLayoutSpec {
        val spec = resolveLayout(availableWidthDp, availableHeightDp, posture, hingeWidthDp)
        _activeSpec.value = spec
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "adaptive_layout_apply",
            summary = "Layout -> ${spec.sizeClass.name}/${spec.posture.name} (${spec.navigationChrome.label}, ${spec.canonicalPattern.label})",
            outcome = "OK",
        )
        return spec
    }

    fun reset() {
        _activeSpec.value = resolveLayout(412, 915, QazDevicePosture.FLAT)
    }

    fun formatCliReport(spec: QazAdaptiveLayoutSpec = _activeSpec.value): String = buildString {
        appendLine("=== QAZ ADAPTIVE TABLET, FOLDABLE & DESKTOP LAYOUT ENGINE (Qphase 41) ===")
        appendLine("Viewport : ${spec.widthDp}dp x ${spec.heightDp}dp · Class=${spec.sizeClass.label}")
        appendLine("Posture  : ${spec.posture.label} · HingeGutter=${spec.hingeSafeGutterDp}dp")
        appendLine("Chrome   : ${spec.navigationChrome.label} · Pattern=${spec.canonicalPattern.label}")
        appendLine("Grid     : ${spec.gridColumns} cols · SidePaneRatio=${spec.sidePaneRatio}")
        append("Usage: qaz-layout [status|phone|foldable|tablet|desktop]")
    }
}
