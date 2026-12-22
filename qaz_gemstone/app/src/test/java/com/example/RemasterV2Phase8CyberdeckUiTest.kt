package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazAdaptiveFormFactor
import com.example.qaz.contracts.QazCyberdeckThemeMode
import com.example.qaz.contracts.QazCyberdeckWorkspaceId
import com.example.qaz.contracts.QazNeuralCyberdeckDesignSystem
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase8CyberdeckUiEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.platform.android.QazAndroidHostPlatformBundle
import com.example.qaz.ui.QazRemasterV2Phase8StudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Remaster v2.0 Phase 8 (`RV2.08`) Robolectric Verification Suite:
 * "QAZ Neural Cyberdeck" Shared Design Tokens, WCAG 2.1 Contrast, 10 Workspaces,
 * Mobile/Foldable-DeX/Desktop Adaptive Layouts, Ctrl+K Fuzzy Command Palette & A11y Gates.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemasterV2Phase8CyberdeckUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phase8EngineVerifiesTokensWcag10WorkspacesAdaptiveLayoutsAndPalette() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = QazRemasterV2Phase8CyberdeckUiEngine.runPhase8Audit(context)

        assertTrue("Phase 8 Cyberdeck UI audit must pass: ${report.status}", report.allPassed)
        assertEquals(10, report.uiAudit.workspaceCount)
        assertEquals(10, QazCyberdeckWorkspaceId.entries.size)
        assertTrue(report.uiAudit.wcagContrastPassed)
        assertTrue(report.uiAudit.primaryTextContrastRatio >= 7.0)
        assertTrue(report.uiAudit.secondaryTextContrastRatio >= 4.5)
        assertTrue(report.uiAudit.highContrastPrimaryRatio >= 15.0)
        assertTrue(report.uiAudit.adaptiveFormFactorsVerified)
        assertTrue(report.uiAudit.commandPaletteSearchVerified)
        assertTrue(report.uiAudit.accessibilityPolicyPassed)
        assertTrue(report.paletteEntriesCount >= 16)

        assertEquals(QazAdaptiveFormFactor.COMPACT_MOBILE, report.mobileLayout.formFactor)
        assertEquals(QazAdaptiveFormFactor.MEDIUM_TABLET_DEX, report.tabletDexLayout.formFactor)
        assertEquals(QazAdaptiveFormFactor.EXPANDED_DESKTOP, report.desktopLayout.formFactor)

        val highContrast = QazNeuralCyberdeckDesignSystem.tokensFor(QazCyberdeckThemeMode.HIGH_CONTRAST_DECK)
        assertTrue(
            QazNeuralCyberdeckDesignSystem.computeContrastRatio(
                highContrast.primaryTextArgb,
                highContrast.foundationBgArgb,
            ) >= 15.0
        )

        // Verify fuzzy command palette hits real QAZ subsystems
        val vimHits = QazNeuralCyberdeckDesignSystem.searchCommandPalette("vim")
        assertTrue("Fuzzy palette must match Vim editor/REPL entry", vimHits.isNotEmpty())
        val llamaHits = QazNeuralCyberdeckDesignSystem.searchCommandPalette("llama")
        assertTrue("Fuzzy palette must match local AI llama.cpp entry", llamaHits.isNotEmpty())
    }

    @Test
    fun phase8CliPythonBridgeAndroidBundleAndRoadmapReflectRv208Complete() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-rv2-phase8",
            parts = listOf("qaz-rv2-phase8", "full"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS (RV2.08 QAZ NEURAL CYBERDECK"))
        assertTrue(cli.output.contains("10 CORE WORKSPACES"))
        assertTrue(cli.output.contains("WCAG 2.1"))

        val paletteCli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-cyberdeck",
            parts = listOf("qaz-cyberdeck", "palette", "godot"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(paletteCli)
        assertTrue(paletteCli!!.handled)
        assertTrue(paletteCli.output.contains("GLOBAL COMMAND PALETTE"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase8_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals("RV2.08", pyMap!!["phase"])
        assertEquals(10L, pyMap["workspaces"])
        assertEquals(true, pyMap["wcag_contrast_ok"])
        assertEquals(true, pyMap["adaptive_ok"])
        assertEquals(true, pyMap["palette_ok"])
        assertEquals(true, pyMap["a11y_ok"])
        assertEquals(true, pyMap["all_passed"])

        val p8Phase = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.08" }
        assertTrue("RV2.08 must be marked completed on Remaster v2.0 roadmap", p8Phase.completed)

        val bundle = QazAndroidHostPlatformBundle(context)
        val cards = bundle.subsystemAdapter.inspectSubsystems()
        assertTrue(cards.any { it.subsystemId == "neural_cyberdeck_ui" })
    }

    @Test
    fun phase8StudioCardSupportsFuzzyPaletteAdaptiveViewportsHighContrastAndAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazRemasterV2Phase8StudioCard()
                }
            }
        }
        composeRule.onNodeWithTag("rv2_phase8_cyberdeck_card").assertIsDisplayed()

        // Search Ctrl+K fuzzy palette
        composeRule.onNodeWithTag("rv2_phase8_palette_input").performScrollTo().performTextInput("vim")
        composeRule.onNodeWithTag("rv2_phase8_palette_results").assertIsDisplayed()

        // Switch adaptive viewport to Desktop 1280dp & toggle High Contrast
        composeRule.onNodeWithTag("rv2_phase8_viewport_1280").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase8_layout_summary").assertTextContains("Desktop", substring = true)
        composeRule.onNodeWithTag("rv2_phase8_high_contrast_chip").performScrollTo().performClick()

        // Run interactive Phase 8 audits
        composeRule.onNodeWithTag("rv2_phase8_audit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase8_output_console").assertTextContains("PASS (RV2.08", substring = true)

        composeRule.onNodeWithTag("rv2_phase8_workspaces_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase8_output_console").assertTextContains("10 CORE WORKSPACES", substring = true)

        composeRule.onNodeWithTag("rv2_phase8_a11y_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase8_output_console").assertTextContains("WCAG 2.1", substring = true)
    }
}
