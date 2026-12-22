package com.example.qaz.engines

enum class QazQeWindowSizeClass(val label: String) {
    COMPACT("Compact (<600dp)"),
    MEDIUM("Medium (600–839dp)"),
    EXPANDED("Expanded (>=840dp)"),
}

enum class QazNavigationChromeType(val label: String) {
    BOTTOM_NAVIGATION_BAR("NavigationBar"),
    SIDE_NAVIGATION_RAIL("NavigationRail"),
    PERMANENT_DRAWER_AND_RAIL("NavigationRail + Supporting Pane"),
}

enum class QazCanonicalPaneLayout(val label: String) {
    SINGLE_COLUMN("Single Pane"),
    DUAL_LIST_DETAIL("List-Detail Two-Pane"),
    SUPPORTING_PANE_DEX("Supporting Pane / DeX Multi-Column"),
}

enum class QazAdaptiveAspectProfile(val label: String) {
    POCKET_COMPACT("Pocket / Compact"),
    TALL_PORTRAIT("Tall Portrait"),
    BALANCED_NEAR_SQUARE("Balanced / Near-Square"),
    LANDSCAPE_MOBILE("Landscape Mobile"),
    TABLET_FOLDABLE("Tablet / Foldable"),
    DESKTOP_DEX("Desktop / DeX"),
    ULTRAWIDE("Ultrawide"),
    SHORT_HEIGHT("Short-Height Split"),
}

data class QazAdaptiveLayoutPlan(
    val widthDp: Int,
    val heightDp: Int,
    val fontScale: Float,
    val foldableHingePresent: Boolean,
    val sizeClass: QazQeWindowSizeClass,
    val navChrome: QazNavigationChromeType,
    val paneLayout: QazCanonicalPaneLayout,
    val maxContentWidthDp: Int,
    val minTouchTargetDp: Int,
    val hingeAvoidanceGutterDp: Int,
    val aspectRatio: Float = widthDp.toFloat() / heightDp.coerceAtLeast(1).toFloat(),
    val aspectProfile: QazAdaptiveAspectProfile = QazAdaptiveAspectProfile.TALL_PORTRAIT,
    val shortHeightConstrained: Boolean = heightDp < 520,
    val recommendsLinuxDesktopShell: Boolean = sizeClass != QazQeWindowSizeClass.COMPACT,
    val layoutRationale: String = "",
)

data class QazAdaptiveLayoutAuditReport(
    val schemaVersion: String,
    val compactPlan: QazAdaptiveLayoutPlan,
    val mediumPlan: QazAdaptiveLayoutPlan,
    val expandedPlan: QazAdaptiveLayoutPlan,
    val foldableHingeProtected: Boolean,
    val touchTarget48DpEnforced: Boolean,
    val fontScale2xSafe: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long,
)

/**
 * QE.0581–QE.0590 & Global Standard AD-01/AD-02/AD-04:
 * Canonical Adaptive Compact/Medium/Expanded, Aspect-Ratio, Short-Height & Foldable/DeX Controller.
 *
 * Maps live container dimensions (not static screen assumptions) into Material 3 WindowSizeClasses,
 * aspect-ratio adaptive modifiers, short-height split guards, canonical NavigationBar/NavigationRail
 * chrome, List-Detail panes, hinge gutters, and 48dp touch targets.
 */
object QazAdaptiveLayoutFormFactorEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-adaptive-ui-v2"
    const val MIN_TOUCH_TARGET_DP: Int = 48
    const val SHORT_HEIGHT_THRESHOLD_DP: Int = 520

    fun resolveLayoutPlan(
        widthDp: Int,
        heightDp: Int,
        fontScale: Float = 1.0f,
        foldableHingePresent: Boolean = false,
        dexPointerActive: Boolean = false,
    ): QazAdaptiveLayoutPlan {
        val safeW = widthDp.coerceAtLeast(320)
        val safeH = heightDp.coerceAtLeast(280)
        val safeFont = fontScale.coerceIn(0.85f, 2.5f)
        val ratio = safeW.toFloat() / safeH.toFloat()
        val shortHeight = safeH < SHORT_HEIGHT_THRESHOLD_DP

        val sizeClass = when {
            safeW < 600 -> QazQeWindowSizeClass.COMPACT
            safeW < 840 -> QazQeWindowSizeClass.MEDIUM
            else -> QazQeWindowSizeClass.EXPANDED
        }

        val aspectProfile = when {
            shortHeight && safeW < 600 -> QazAdaptiveAspectProfile.SHORT_HEIGHT
            shortHeight && safeW >= 600 -> QazAdaptiveAspectProfile.LANDSCAPE_MOBILE
            ratio >= 1.75f && safeW >= 1000 && safeH >= 540 -> QazAdaptiveAspectProfile.ULTRAWIDE
            dexPointerActive && sizeClass == QazQeWindowSizeClass.EXPANDED -> QazAdaptiveAspectProfile.DESKTOP_DEX
            foldableHingePresent || sizeClass == QazQeWindowSizeClass.EXPANDED -> QazAdaptiveAspectProfile.TABLET_FOLDABLE
            sizeClass == QazQeWindowSizeClass.MEDIUM && ratio in 0.85f..1.18f -> QazAdaptiveAspectProfile.BALANCED_NEAR_SQUARE
            sizeClass == QazQeWindowSizeClass.MEDIUM && ratio > 1.18f -> QazAdaptiveAspectProfile.LANDSCAPE_MOBILE
            ratio < 0.70f && safeW < 400 -> QazAdaptiveAspectProfile.POCKET_COMPACT
            ratio < 0.85f -> QazAdaptiveAspectProfile.TALL_PORTRAIT
            else -> QazAdaptiveAspectProfile.BALANCED_NEAR_SQUARE
        }

        val navChrome = when (sizeClass) {
            QazQeWindowSizeClass.COMPACT -> QazNavigationChromeType.BOTTOM_NAVIGATION_BAR
            QazQeWindowSizeClass.MEDIUM -> QazNavigationChromeType.SIDE_NAVIGATION_RAIL
            QazQeWindowSizeClass.EXPANDED -> if (dexPointerActive || aspectProfile == QazAdaptiveAspectProfile.ULTRAWIDE) {
                QazNavigationChromeType.PERMANENT_DRAWER_AND_RAIL
            } else {
                QazNavigationChromeType.SIDE_NAVIGATION_RAIL
            }
        }
        val paneLayout = when {
            sizeClass == QazQeWindowSizeClass.COMPACT -> QazCanonicalPaneLayout.SINGLE_COLUMN
            safeFont >= 1.85f && sizeClass == QazQeWindowSizeClass.MEDIUM -> QazCanonicalPaneLayout.SINGLE_COLUMN
            sizeClass == QazQeWindowSizeClass.EXPANDED && (dexPointerActive || aspectProfile == QazAdaptiveAspectProfile.ULTRAWIDE) ->
                QazCanonicalPaneLayout.SUPPORTING_PANE_DEX
            else -> QazCanonicalPaneLayout.DUAL_LIST_DETAIL
        }
        val maxContentW = when {
            sizeClass == QazQeWindowSizeClass.COMPACT -> safeW
            aspectProfile == QazAdaptiveAspectProfile.ULTRAWIDE -> 760
            else -> 600
        }
        val hingeGutter = if (foldableHingePresent) 24 else 0
        val recommendsDesktop = dexPointerActive ||
            sizeClass != QazQeWindowSizeClass.COMPACT ||
            (ratio >= 1.25f && safeW >= 560)
        val ratioStr = String.format(java.util.Locale.US, "%.2f", ratio)
        val rationale = "${safeW}x${safeH}dp (ratio $ratioStr) -> ${sizeClass.name}/${aspectProfile.label} · ${navChrome.label} · ${paneLayout.label}" +
            if (shortHeight) " · compact-height guard" else ""

        return QazAdaptiveLayoutPlan(
            widthDp = safeW,
            heightDp = safeH,
            fontScale = safeFont,
            foldableHingePresent = foldableHingePresent,
            sizeClass = sizeClass,
            navChrome = navChrome,
            paneLayout = paneLayout,
            maxContentWidthDp = maxContentW,
            minTouchTargetDp = MIN_TOUCH_TARGET_DP,
            hingeAvoidanceGutterDp = hingeGutter,
            aspectRatio = ratio,
            aspectProfile = aspectProfile,
            shortHeightConstrained = shortHeight,
            recommendsLinuxDesktopShell = recommendsDesktop,
            layoutRationale = rationale,
        )
    }

    fun runAdaptiveLayoutAudit(): QazAdaptiveLayoutAuditReport {
        val started = System.nanoTime()
        val compact = resolveLayoutPlan(widthDp = 412, heightDp = 915)
        val medium = resolveLayoutPlan(widthDp = 720, heightDp = 900, foldableHingePresent = true)
        val expanded = resolveLayoutPlan(widthDp = 1280, heightDp = 800, dexPointerActive = true)
        val font2x = resolveLayoutPlan(widthDp = 640, heightDp = 900, fontScale = 2.0f)

        val compactOk = compact.sizeClass == QazQeWindowSizeClass.COMPACT && compact.navChrome == QazNavigationChromeType.BOTTOM_NAVIGATION_BAR
        val mediumOk = medium.sizeClass == QazQeWindowSizeClass.MEDIUM && medium.navChrome == QazNavigationChromeType.SIDE_NAVIGATION_RAIL
        val expandedOk = expanded.sizeClass == QazQeWindowSizeClass.EXPANDED && expanded.paneLayout == QazCanonicalPaneLayout.SUPPORTING_PANE_DEX
        val hingeOk = medium.hingeAvoidanceGutterDp >= 24 && compact.hingeAvoidanceGutterDp == 0
        val touchOk = listOf(compact, medium, expanded, font2x).all { it.minTouchTargetDp >= MIN_TOUCH_TARGET_DP }
        val font2xOk = font2x.paneLayout == QazCanonicalPaneLayout.SINGLE_COLUMN && font2x.minTouchTargetDp >= MIN_TOUCH_TARGET_DP

        val passed = compactOk && mediumOk && expandedOk && hingeOk && touchOk && font2xOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazAdaptiveLayoutAuditReport(
            schemaVersion = SCHEMA_VERSION,
            compactPlan = compact,
            mediumPlan = medium,
            expandedPlan = expanded,
            foldableHingeProtected = hingeOk,
            touchTarget48DpEnforced = touchOk,
            fontScale2xSafe = font2xOk,
            allPassed = passed,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazAdaptiveLayoutAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 6 (QE.0581–QE.0590) — ADAPTIVE FOLDABLE & DEX LAYOUTS ===")
        appendLine("Schema    : ${report.schemaVersion}")
        appendLine("Status    : ${if (report.allPassed) "PASS (COMPACT/MEDIUM/EXPANDED/DEX VERIFIED)" else "FAIL"}")
        appendLine("Classes   : compact=${report.compactPlan.navChrome.label} · medium=${report.mediumPlan.navChrome.label} · expanded=${report.expandedPlan.paneLayout.label}")
        appendLine("Profiles  : compact=${report.compactPlan.aspectProfile.label} · medium=${report.mediumPlan.aspectProfile.label} · expanded=${report.expandedPlan.aspectProfile.label}")
        appendLine("Safety    : hingeGutter=${report.foldableHingeProtected} · touch48dp=${report.touchTarget48DpEnforced} · font2xSafe=${report.fontScale2xSafe}")
        append("Duration  : ${report.durationMicros}us · Usage: qaz-qe-adaptive [audit|plan <widthDp> <heightDp>]")
    }
}
