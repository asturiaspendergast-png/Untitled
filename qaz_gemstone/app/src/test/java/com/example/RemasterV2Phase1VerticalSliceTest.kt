package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazSharedContractsModuleMarker
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase1VerticalSliceEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazRemasterV2Phase1StudioCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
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
class RemasterV2Phase1VerticalSliceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun rv2Phase1AuditVerifiesSharedKmpModuleAndroidCoordinatorAndHonestUnbuiltDisclosures() {
        assertEquals(":shared-contracts", QazSharedContractsModuleMarker.MODULE_PATH)

        val rep = QazRemasterV2Phase1VerticalSliceEngine.runPhase1VerticalSliceAudit(context)
        assertTrue(rep.allPassed)
        assertTrue(rep.androidIdentityPreserved)
        assertTrue(rep.sharedContractsVerified)
        assertTrue(rep.androidCoordinatorStorageOk)
        assertTrue(rep.honestUnbuiltSubsystemsCount >= 2)
        assertEquals(QazHostOsFamily.ANDROID, rep.workspaceState.runtimeInfo.osFamily)

        // Confirm RV2.01 is marked completed in the 12-phase roadmap
        val phase1 = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.01" }
        assertTrue(phase1.completed)
    }

    @Test
    fun rv2Phase1CliAndPythonBridgePass() {
        assertNotNull(QazCommandRegistry.find("qaz-rv2-phase1"))

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase1",
            listOf("qaz-rv2-phase1", "workspace"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS"))
        assertTrue(cli.output.contains(":shared-contracts"))
        assertTrue(cli.output.contains(":desktop-app"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase1_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
        assertEquals(":shared-contracts", pyMap["shared_module"])
        assertEquals(":desktop-app", pyMap["desktop_module"])
    }

    @Test
    fun rv2Phase1StudioCardRendersAndUpdatesConsole() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRemasterV2Phase1StudioCard()
            }
        }

        composeRule.onNodeWithTag("rv2_phase1_vertical_slice_card").assertIsDisplayed()
        composeRule.onNodeWithTag("rv2_phase1_audit_button").performClick()
        composeRule.onNodeWithTag("rv2_phase1_output_console").assertTextContains("PASS", substring = true)

        composeRule.onNodeWithTag("rv2_phase1_shared_coord_button").performClick()
        composeRule.onNodeWithTag("rv2_phase1_output_console").assertTextContains("RV2.01", substring = true)

        composeRule.onNodeWithTag("rv2_phase1_paths_button").performClick()
        composeRule.onNodeWithTag("rv2_phase1_output_console").assertTextContains("L4_PYTHON_STORAGE", substring = true)
    }
}
