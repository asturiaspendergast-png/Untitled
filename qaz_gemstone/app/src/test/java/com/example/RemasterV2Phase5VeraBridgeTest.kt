package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazIsolatedPersonaMemoryLedger
import com.example.qaz.contracts.QazMemoryPromotionStatus
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.contracts.QazPersonaMemoryRecord
import com.example.qaz.contracts.QazPersonaProvenance
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase5VeraBridgeEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazRemasterV2Phase5StudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class RemasterV2Phase5VeraBridgeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun rv2Phase5AuditVerifiesOfflineBridgeLlmSeparationScopeIsolationAndHonestMissingAssets() {
        val rep = QazRemasterV2Phase5VeraBridgeEngine.runPhase5VeraBridgeAudit(context)
        assertTrue(rep.allPassed)
        assertEquals("1.0.0", rep.bridgeContractVersion)
        assertTrue(rep.offlineDeterministicTickPassed)
        assertTrue(rep.llmFaultIsolationPassed)
        assertTrue(rep.llmAutoPromotionBlockedPassed)
        assertTrue(rep.dualPersonaIsolationPassed)
        assertTrue(rep.crashRecoveryRestorePassed)
        assertTrue(rep.rehydrationAudit.manifestDrivenOnly)
        assertFalse(rep.rehydrationAudit.godotAssetsPresent)
        assertFalse(rep.sampleEnvelope.avatarFrame.renderedVisualVerified)

        // Direct negative check: LLM_PROPOSED_OUTPUT cannot auto-promote into verified memory
        val ledger = QazIsolatedPersonaMemoryLedger()
        val decision = ledger.evaluateAndAppend(
            targetPersona = QazPersonaId.VERA_BISHOP,
            candidate = QazPersonaMemoryRecord(
                recordId = "neg-llm",
                personaId = QazPersonaId.VERA_BISHOP,
                scopeId = QazPersonaId.VERA_BISHOP.memoryScopeId,
                content = "Unverified model guess",
                provenance = QazPersonaProvenance.LLM_PROPOSED_OUTPUT,
                verifiedByPersona = false,
                timestampEpochMs = 42L,
            ),
            explicitPersonaVerification = false,
        )
        assertEquals(QazMemoryPromotionStatus.REJECTED_UNVERIFIED_LLM_OUTPUT, decision.status)

        // Confirm RV2.05 marked complete in both roadmap trackers
        val phase5 = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.05" }
        assertTrue(phase5.completed)
        assertTrue(QazMasterRoadmapCatalog.PHASES.any { it.code.startsWith("RV2.05") && it.status == "COMPLETE" })
    }

    @Test
    fun rv2Phase5CliAndPythonBridgePass() {
        assertNotNull(QazCommandRegistry.find("qaz-rv2-phase5"))
        assertNotNull(QazCommandRegistry.find("qaz-vera-bridge"))

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase5",
            listOf("qaz-rv2-phase5", "rehydrate"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS"))
        assertTrue(cli.output.contains("rehydrate_vera_bishop.py"))
        assertTrue(cli.output.contains("0 Godot"))

        val isoCli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase5",
            listOf("qaz-rv2-phase5", "isolation"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(isoCli)
        assertTrue(isoCli!!.output.contains("LLM Auto-Promote  : BLOCKED (true)"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase5_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
        assertEquals("RV2.05", pyMap["phase"])
        assertEquals(true, pyMap["llm_auto_promote_blocked"])
        assertEquals(true, pyMap["qaz_vera_isolated"])
        assertEquals(false, pyMap["godot_assets_present"])
    }

    @Test
    fun rv2Phase5StudioCardRendersAndRunsInteractiveChecks() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRemasterV2Phase5StudioCard()
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rv2_phase5_vera_card").assertIsDisplayed()

        composeRule.onNodeWithTag("rv2_phase5_audit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase5_output_console").assertTextContains("PASS", substring = true)

        composeRule.onNodeWithTag("rv2_phase5_rehydrate_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase5_output_console").assertTextContains("rehydrate_vera_bishop.py", substring = true)

        composeRule.onNodeWithTag("rv2_phase5_tick_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase5_output_console").assertTextContains("UNAVAILABLE", substring = true)

        composeRule.onNodeWithTag("rv2_phase5_isolation_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase5_output_console").assertTextContains("BLOCKED", substring = true)
    }
}
