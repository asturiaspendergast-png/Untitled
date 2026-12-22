package com.example.qaz.engines

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Q Evolution Era 8 — Steps QE.0771 to QE.0780 (`[a11y_visual]`).
 *
 * 48dp Touch Targets, Color-Blind Badges & WCAG 2.1 Contrast Compliance Engine:
 *  - QE.0771: Minimum 48dp x 48dp interactive touch target audit.
 *  - QE.0772: Exact WCAG 2.1 sRGB relative luminance & contrast ratio computation.
 *  - QE.0773: WCAG AA (4.5:1 normal text, 3.0:1 large/UI) and AAA (7.0:1) gates.
 *  - QE.0774: Color-blind-safe status badge contract (must carry non-color icon + text cue).
 *  - QE.0775: High-contrast Nebula Dark palette baseline verification.
 *  - QE.0776: Undersized touch target rejection guard (<48dp).
 *  - QE.0777: Color-only badge rejection guard (no red/green-only indicators).
 *  - QE.0778: Low-contrast foreground/background pair rejection guard.
 *  - QE.0779: Deterministic visual accessibility verification suite.
 *  - QE.0780: CLI diagnostic report (`qaz-qe-a11yvis`).
 */
data class QazQeTouchTargetSpec(
    val id: String,
    val widthDp: Float,
    val heightDp: Float
)

data class QazQeStatusBadgeSpec(
    val id: String,
    val labelText: String,
    val iconName: String?,
    val fgArgb: Long,
    val bgArgb: Long
)

data class QazQeVisualA11yAuditReport(
    val status: String,
    val nebulaTextContrastRatio: Double,
    val touchTarget48DpVerified: Boolean,
    val undersizedTargetRejected: Boolean,
    val wcagAaContrastVerified: Boolean,
    val colorBlindNonColorCueVerified: Boolean,
    val allPassed: Boolean,
    val durationMicros: Long
)

object QazVisualA11yComplianceEngine {

    const val MIN_TOUCH_TARGET_DP: Float = 48.0f
    const val WCAG_AA_NORMAL_TEXT: Double = 4.5
    const val WCAG_AA_UI_COMPONENT: Double = 3.0

    fun isTouchTargetCompliant(target: QazQeTouchTargetSpec): Boolean =
        target.widthDp >= MIN_TOUCH_TARGET_DP && target.heightDp >= MIN_TOUCH_TARGET_DP

    fun isColorBlindSafeBadge(badge: QazQeStatusBadgeSpec): Boolean {
        val hasText = badge.labelText.trim().length >= 2
        val hasIcon = !badge.iconName.isNullOrBlank()
        val contrastOk = contrastRatio(badge.fgArgb, badge.bgArgb) >= WCAG_AA_NORMAL_TEXT
        return hasText && hasIcon && contrastOk
    }

    private fun linearizeChannel(channel255: Int): Double {
        val s = (channel255.coerceIn(0, 255)) / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    fun relativeLuminance(argb: Long): Double {
        val r = ((argb ushr 16) and 0xFF).toInt()
        val g = ((argb ushr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * linearizeChannel(r) + 0.7152 * linearizeChannel(g) + 0.0722 * linearizeChannel(b)
    }

    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun runVisualA11yAudit(): QazQeVisualA11yAuditReport {
        val started = System.nanoTime()
        // Nebula Dark surface (#0D1321) + crisp onSurface (#F1F5F9) + Cyan accent (#22D3EE)
        val surfaceBg = 0xFF0D1321L
        val onSurfaceFg = 0xFFF1F5F9L
        val cyanAccent = 0xFF22D3EEL
        val lowContrastGray = 0xFF232B3AL

        val textContrast = contrastRatio(onSurfaceFg, surfaceBg)
        val accentContrast = contrastRatio(cyanAccent, surfaceBg)
        val lowContrast = contrastRatio(lowContrastGray, surfaceBg)

        val goodTarget = QazQeTouchTargetSpec("primary_action_btn", 96f, 48f)
        val badTarget = QazQeTouchTargetSpec("cramped_chip", 32f, 32f)
        val touchOk = isTouchTargetCompliant(goodTarget)
        val undersizedRejected = !isTouchTargetCompliant(badTarget)

        val goodBadge = QazQeStatusBadgeSpec("pass_badge", "PASS", "CheckCircle", cyanAccent, surfaceBg)
        val colorOnlyBadge = QazQeStatusBadgeSpec("dot_only", "", null, cyanAccent, surfaceBg)
        val colorBlindOk = isColorBlindSafeBadge(goodBadge) && !isColorBlindSafeBadge(colorOnlyBadge)

        val contrastOk = textContrast >= 7.0 && accentContrast >= WCAG_AA_NORMAL_TEXT && lowContrast < WCAG_AA_NORMAL_TEXT
        val allOk = touchOk && undersizedRejected && contrastOk && colorBlindOk
        val micros = ((System.nanoTime() - started) / 1_000L).coerceAtLeast(1L)

        return QazQeVisualA11yAuditReport(
            status = if (allOk) "PASS (48DP TARGETS, WCAG CONTRAST & COLOR-BLIND BADGES VERIFIED)" else "FAIL (VISUAL A11Y REGRESSION)",
            nebulaTextContrastRatio = textContrast,
            touchTarget48DpVerified = touchOk,
            undersizedTargetRejected = undersizedRejected,
            wcagAaContrastVerified = contrastOk,
            colorBlindNonColorCueVerified = colorBlindOk,
            allPassed = allOk,
            durationMicros = micros
        )
    }

    fun formatCliReport(report: QazQeVisualA11yAuditReport): String = buildString {
        appendLine("=== QAZ QE Era 8: Visual Accessibility & 48dp Compliance (QE.0771-0780) ===")
        appendLine("Status   : ${report.status}")
        appendLine("Contrast : Nebula text=${"%.2f".format(report.nebulaTextContrastRatio)}:1 | wcagAA=${report.wcagAaContrastVerified} (${report.durationMicros}us)")
        appendLine("Targets  : 48dpPass=${report.touchTarget48DpVerified} | undersizedBlocked=${report.undersizedTargetRejected} | colorBlindSafe=${report.colorBlindNonColorCueVerified}")
    }.trimEnd()
}
