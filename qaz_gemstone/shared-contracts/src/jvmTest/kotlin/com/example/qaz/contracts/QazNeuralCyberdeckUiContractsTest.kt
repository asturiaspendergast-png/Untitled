package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazNeuralCyberdeckUiContractsTest {

    @Test
    fun phase8CyberdeckAuditPassesContrastAdaptiveWorkspacesAndPalette() {
        val report = QazNeuralCyberdeckDesignSystem.runPhase8CyberdeckAudit()
        assertTrue(report.allPassed)
        assertTrue(report.wcagContrastPassed)
        assertEquals(10, report.workspaceCount)
        assertTrue(report.allTenWorkspacesWired)
        assertTrue(report.adaptiveFormFactorsVerified)
        assertTrue(report.commandPaletteSearchVerified)
        assertTrue(report.accessibilityPolicyPassed)
        assertTrue(report.primaryTextContrastRatio >= 10.0)
        assertTrue(report.secondaryTextContrastRatio >= 4.5)
        assertTrue(report.highContrastPrimaryRatio >= 20.0)
    }

    @Test
    fun adaptiveLayoutResolverSwitchesCleanlyAcrossCompactMediumAndExpanded() {
        val phone = QazNeuralCyberdeckDesignSystem.resolveAdaptiveLayout(390)
        assertEquals(QazAdaptiveFormFactor.COMPACT_MOBILE, phone.formFactor)
        assertTrue(phone.showBottomBar)
        assertFalse(phone.showNavRail)

        val tablet = QazNeuralCyberdeckDesignSystem.resolveAdaptiveLayout(768)
        assertEquals(QazAdaptiveFormFactor.MEDIUM_TABLET_DEX, tablet.formFactor)
        assertTrue(tablet.showNavRail)
        assertFalse(tablet.showBottomOutputPane)

        val desktop = QazNeuralCyberdeckDesignSystem.resolveAdaptiveLayout(1440)
        assertEquals(QazAdaptiveFormFactor.EXPANDED_DESKTOP, desktop.formFactor)
        assertTrue(desktop.showNavRail)
        assertTrue(desktop.showRightInspectorPane)
        assertTrue(desktop.showBottomOutputPane)
    }
}
