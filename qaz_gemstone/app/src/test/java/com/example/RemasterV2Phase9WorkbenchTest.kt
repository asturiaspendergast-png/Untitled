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
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazDeveloperWorkbenchEngine
import com.example.qaz.contracts.QazPluginManifest
import com.example.qaz.contracts.QazPluginTier
import com.example.qaz.contracts.QazWorkbenchExtensionId
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase9WorkbenchEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.platform.android.QazAndroidHostPlatformBundle
import com.example.qaz.ui.QazRemasterV2Phase9StudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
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

/**
 * Remaster v2.0 Phase 9 (`RV2.09`, P2) Robolectric Verification Suite:
 * Developer Workbench Expansion — Independently Permissioned & Optional LSP/DAP,
 * Git UI & Templates, Jupyter .ipynb Round-Trip, SSH/WSL2/Docker Connectors,
 * and Zero-DCL .qazplugin + Sandboxed WASM PoC.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemasterV2Phase9WorkbenchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun phase9EngineVerifiesOptionalExtensionsIpynbZeroDclAndWasmPoc() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = QazRemasterV2Phase9WorkbenchEngine.runPhase9Audit(context)

        assertTrue("Phase 9 Developer Workbench audit must pass: ${report.status}", report.allPassed)
        assertEquals(6, report.workbenchAudit.extensionsCount)
        assertTrue(report.workbenchAudit.allExtensionsOptionalAndPermissioned)
        assertTrue(report.workbenchAudit.coreIntactWhenAllExtensionsDisabled)
        assertTrue(report.workbenchAudit.gitPorcelainParserVerified)
        assertTrue(report.workbenchAudit.ipynbRoundTripVerified)
        assertTrue(report.workbenchAudit.remoteConnectorsSecureByDefault)
        assertTrue(report.workbenchAudit.pluginDclBlockedVerified)
        assertTrue(report.workbenchAudit.wasmBinaryPocVerified)
        assertEquals(42, report.wasmPocEvaluation.pocResultValue)

        // Explicitly confirm .dex DCL is rejected
        val dexAttempt = QazDeveloperWorkbenchEngine.validatePluginManifest(
            QazPluginManifest(
                pluginId = "blocked.dex.plugin",
                version = "1.0.0",
                author = "Test",
                license = "MIT",
                minContractVersion = "1.0.0",
                tier = QazPluginTier.TIER_2_WASM_SANDBOX,
                requestedCapabilities = listOf("ui.panel"),
                payloadFileName = "classes.dex",
                sha256Hex = "c".repeat(64),
                maxMemoryKb = 2048,
                maxFuelInstructions = 100_000L,
            )
        )
        assertFalse("Zero-DCL policy must block .dex plugins", dexAttempt.accepted)
    }

    @Test
    fun phase9CliPythonBridgeAndroidBundleAndRoadmapReflectRv209Complete() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context = context,
            head = "qaz-rv2-phase9",
            parts = listOf("qaz-rv2-phase9", "full"),
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS (RV2.09 DEVELOPER WORKBENCH EXPANSION"))
        assertTrue(cli.output.contains("NBFORMAT 4.5"))
        assertTrue(cli.output.contains("ZERO-DCL"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase9_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals("RV2.09", pyMap!!["phase"])
        assertEquals(6L, pyMap["extensions"])
        assertEquals(true, pyMap["core_intact_zero_ext"])
        assertEquals(true, pyMap["ipynb_ok"])
        assertEquals(true, pyMap["zero_dcl_ok"])
        assertEquals(42L, pyMap["wasm_poc_value"])
        assertEquals(true, pyMap["all_passed"])

        val p9Phase = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.09" }
        assertTrue("RV2.09 must be marked completed on Remaster v2.0 roadmap", p9Phase.completed)

        val bundle = QazAndroidHostPlatformBundle(context)
        val cards = bundle.subsystemAdapter.inspectSubsystems()
        assertTrue(cards.any { it.subsystemId == "developer_workbench_lsp" })
        assertTrue(cards.any { it.subsystemId == "qaz_link_lan_sync" })
    }

    @Test
    fun phase9StudioCardSupportsExtensionOptionalityTogglesAndWorkbenchAudits() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazRemasterV2Phase9StudioCard()
                }
            }
        }
        composeRule.onNodeWithTag("rv2_phase9_workbench_card").assertIsDisplayed()

        // Toggle off LSP and WASM extensions and verify core remains 100% operational
        composeRule.onNodeWithTag("rv2_phase9_ext_${QazWorkbenchExtensionId.LSP_CLIENT.id}")
            .performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase9_ext_${QazWorkbenchExtensionId.WASM_PLUGIN_SANDBOX.id}")
            .performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase9_core_isolation_banner")
            .assertTextContains("4/6", substring = true)
            .assertTextContains("Zero Breakage", substring = true)

        // Run interactive Phase 9 audits
        composeRule.onNodeWithTag("rv2_phase9_audit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase9_output_console").assertTextContains("PASS (RV2.09", substring = true)

        composeRule.onNodeWithTag("rv2_phase9_ipynb_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase9_output_console").assertTextContains("NBFORMAT 4.5", substring = true)

        composeRule.onNodeWithTag("rv2_phase9_wasm_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("rv2_phase9_output_console").assertTextContains("pocResult=42", substring = true)
    }
}
