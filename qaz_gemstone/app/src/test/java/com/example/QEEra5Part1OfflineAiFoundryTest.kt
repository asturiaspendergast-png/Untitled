package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.engines.QazGgufHeaderQuantPlannerEngine
import com.example.qaz.engines.QazLlamaHandleState
import com.example.qaz.engines.QazLlamaJniLifecycleEngine
import com.example.qaz.engines.QazLoopbackSseIsolationEngine
import com.example.qaz.engines.QazModelFoundryPinEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPromptTemplateFamily
import com.example.qaz.engines.QazPromptTemplateFidelityEngine
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQuantFitVerdict
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra5AiStudioCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra5Part1OfflineAiFoundryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0401To0410_llamaJniLifecycle_verifiesAbiTransitionsDoubleFreeAndZeroDcl() {
        val report = QazLlamaJniLifecycleEngine.runLifecycleAndAbiAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.validTransitionVerified)
        assertTrue(report.doubleFreeBlocked)
        assertTrue(report.invalidHandleRejected)
        assertTrue(report.contextCeilingEnforced)
        assertTrue(report.threadCeilingEnforced)
        assertTrue(report.abiAssessment.zeroDclVerified)
        assertTrue(
            QazLlamaJniLifecycleEngine.transitionState(
                QazLlamaHandleState.RELEASED,
                QazLlamaHandleState.LOADED,
            ).isFailure,
        )
    }

    @Test
    fun qe0411To0420_loopbackSseIsolation_allowsLoopbackBlocksExternalSsrfAndParsesSse() {
        val report = QazLoopbackSseIsolationEngine.runLoopbackAndSseAudit()
        assertTrue(report.allPassed)
        assertTrue(report.loopbackHostsAllowed)
        assertTrue(report.externalHostsBlocked)
        assertTrue(report.ssrfMetadataBlocked)
        assertTrue(report.userinfoSmugglingBlocked)
        assertTrue(report.sseStreamingVerified)

        assertTrue(QazLoopbackSseIsolationEngine.validateEndpointUrl("http://127.0.0.1:11434/v1/models").allowed)
        assertFalse(QazLoopbackSseIsolationEngine.validateEndpointUrl("https://api.example.com/v1/chat").allowed)
        assertFalse(QazLoopbackSseIsolationEngine.validateEndpointUrl("http://127.0.0.1@evil.test/v1").allowed)
    }

    @Test
    fun qe0421To0430_modelFoundryPins_enforcesFailClosedCatalogAndTamperRejection() {
        val report = QazModelFoundryPinEngine.runFoundryPinAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.catalogEntryCount >= 3)
        assertTrue(report.failClosedPinPolicyVerified)
        assertTrue(report.zeroBundledWeightsInApk)
        assertTrue(report.exactDigestAccepted)
        assertTrue(report.tamperMismatchRejected)
        assertFalse(QazModelFoundryPinEngine.isValidSha256Pin("PIN_REQUIRED_64_HEX_SHA256"))
    }

    @Test
    fun qe0431To0440_ggufHeaderQuantPlanner_parsesHeaderDetectsDriftAndPlansRamFit() {
        val report = QazGgufHeaderQuantPlannerEngine.runGgufInspectorAudit()
        assertTrue(report.allPassed)
        assertTrue(report.validHeaderParsed)
        assertTrue(report.badMagicRejected)
        assertTrue(report.truncatedHeaderRejected)
        assertTrue(report.driftRescanDetected)

        val hugePlan = QazGgufHeaderQuantPlannerEngine.planQuantizationFit("F16", 7.0, 8192, 4096L)
        assertEquals(QazQuantFitVerdict.EXCEEDS_BUDGET, hugePlan.verdict)
    }

    @Test
    fun qe0441To0450_promptTemplateFidelity_formatsAllFourFamiliesAndEscapesControlTokens() {
        val report = QazPromptTemplateFidelityEngine.runTemplateFidelityAudit()
        assertTrue(report.allPassed)
        assertTrue(report.chatMlFidelityOk)
        assertTrue(report.zephyrFidelityOk)
        assertTrue(report.phi3FidelityOk)
        assertTrue(report.llama3FidelityOk)
        assertTrue(report.controlTokenInjectionNeutralized)

        assertEquals(
            QazPromptTemplateFamily.PHI3,
            QazPromptTemplateFidelityEngine.detectTemplateForModelName("Phi-3-mini-4k-instruct.gguf"),
        )
        assertEquals(
            QazPromptTemplateFamily.ZEPHYR,
            QazPromptTemplateFidelityEngine.detectTemplateForModelName("TinyLlama-1.1B-Chat.gguf"),
        )
    }

    @Test
    fun qe0401To0450_cliAndPythonBridge_routeAllFiveCommandsAndPassEra5Part1Audit() {
        listOf(
            "qaz-qe-llamajni",
            "qaz-qe-loopback",
            "qaz-qe-foundry",
            "qaz-qe-gguf",
            "qaz-qe-prompttpl",
        ).forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE5-P1-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-llamajni audit").output.contains("PASS (JNI CONTRACT VERIFIED)"))
        assertTrue(eval("qaz-qe-loopback audit").output.contains("PASS (LOOPBACK ISOLATED)"))
        assertTrue(eval("qaz-qe-loopback check http://127.0.0.1:8080/v1").output.contains("[ALLOW]"))
        assertTrue(eval("qaz-qe-loopback check https://cloud.example/v1").output.contains("[BLOCK]"))
        assertTrue(eval("qaz-qe-foundry audit").output.contains("PASS (FAIL-CLOSED PINS VERIFIED)"))
        assertTrue(eval("qaz-qe-gguf audit").output.contains("PASS (GGUF PARSER & PLANNER VERIFIED)"))
        assertTrue(eval("qaz-qe-prompttpl audit").output.contains("PASS (ALL 4 TEMPLATES VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era5_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0401–QE.0450", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 450L)
        assertEquals(true, pyAudit["llama_jni_ok"])
        assertEquals(true, pyAudit["loopback_ai_ok"])
        assertEquals(true, pyAudit["model_foundry_ok"])
        assertEquals(true, pyAudit["gguf_inspect_ok"])
        assertEquals(true, pyAudit["prompt_tpl_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 450)
    }

    @Test
    fun qe0401To0450_era5AiStudioCard_rendersAndExecutesAllFivePart1Actions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra5AiStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era5_ai_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era5_llamajni_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era5_loopback_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era5_foundry_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era5_gguf_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era5_prompttpl_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era5_output_console").performScrollTo().assertIsDisplayed()
    }
}
