package com.example.qaz.desktop

import com.example.qaz.contracts.QazAdaptiveFormFactor
import com.example.qaz.contracts.QazCyberdeckThemeMode
import com.example.qaz.contracts.QazCyberdeckUiAuditReport
import com.example.qaz.contracts.QazNeuralCyberdeckDesignSystem

data class QazDesktopPhase8SelfTestResult(
    val allPassed: Boolean,
    val uiAudit: QazCyberdeckUiAuditReport,
    val desktopFourPaneResolved: Boolean,
    val paletteQueryCountVerified: Int,
    val highContrastTokensVerified: Boolean,
    val summary: String,
)

/**
 * Remaster v2.0 Phase 8 (`RV2.08`) Desktop Neural Cyberdeck UI/UX Verification Runner.
 *
 * Verifies shared Neural Graphite & High-Contrast tokens, WCAG contrast ratios, 4-zone expanded
 * desktop layout geometry, all 10 core workspaces, and live fuzzy Ctrl+K command palette queries.
 */
class QazDesktopCyberdeckUiRunner {

    fun runLivePhase8SelfTest(): QazDesktopPhase8SelfTestResult {
        val audit = QazNeuralCyberdeckDesignSystem.runPhase8CyberdeckAudit()
        val desktopLayout = QazNeuralCyberdeckDesignSystem.resolveAdaptiveLayout(1280)
        val fourPaneOk = desktopLayout.formFactor == QazAdaptiveFormFactor.EXPANDED_DESKTOP &&
            desktopLayout.showNavRail &&
            desktopLayout.showRightInspectorPane &&
            desktopLayout.showBottomOutputPane

        val hcTokens = QazNeuralCyberdeckDesignSystem.tokensFor(QazCyberdeckThemeMode.HIGH_CONTRAST_DECK)
        val hcOk = QazNeuralCyberdeckDesignSystem.computeContrastRatio(hcTokens.primaryTextArgb, hcTokens.foundationBgArgb) >= 20.0

        val queries = listOf("terminal", "python", "vera", "llama", "godot", "qazproj")
        val verifiedQueries = queries.count { q ->
            QazNeuralCyberdeckDesignSystem.searchCommandPalette(q).isNotEmpty()
        }

        val allOk = audit.allPassed && fourPaneOk && hcOk && verifiedQueries == queries.size
        val summary = "tokens=v${audit.tokenVersion} | wcag=${"%.1f".format(audit.primaryTextContrastRatio)}:1 | " +
            "workspaces=${audit.workspaceCount} | desktop4Pane=$fourPaneOk | paletteQueries=$verifiedQueries/${queries.size}"

        return QazDesktopPhase8SelfTestResult(
            allPassed = allOk,
            uiAudit = audit,
            desktopFourPaneResolved = fourPaneOk,
            paletteQueryCountVerified = verifiedQueries,
            highContrastTokensVerified = hcOk,
            summary = summary,
        )
    }
}
