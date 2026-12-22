package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.engines.QazEvolutionRemasterEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionRemasterHubCard
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QE00FullAppRemasterGateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe00_fullRemasterAudit_passesAllFiveCriteriaAndUnlocksQE0001() {
        val report = QazEvolutionRemasterEngine.runFullRemasterAudit(
            context = context,
            autoSealSnapshotIfMissing = true,
            extractedCliCommandCount = QazEraTerminalDispatcher.SUPPORTED_PRIMARY_COMMANDS.size,
        )

        assertEquals(5, report.criteria.size)
        assertTrue(
            "Expected all 5 QE.00 criteria to pass, got: ${report.criteria.filterNot { it.passed }}",
            report.allPassed,
        )
        assertTrue(report.qe0001Unlocked)
        assertEquals(0, report.cachedAtlasSprites)
        assertEquals(QazEvolutionRemasterEngine.BASELINE_SNAPSHOT_NAME, report.sealedSnapshotName)
        assertEquals(64, report.reportSha256.length)
        assertNotNull(report.reportFile)
        assertTrue(report.reportFile!!.isFile)

        // Confirm baseline snapshot persisted in Tier 1
        val savedSnap = QazWorkspaceProfileSnapshotEngine.findSnapshot(
            context,
            QazEvolutionRemasterEngine.BASELINE_SNAPSHOT_NAME,
        )
        assertNotNull("Expected QE.00 baseline snapshot to be persisted", savedSnap)
        assertTrue(savedSnap!!.notes.contains(QazEvolutionRemasterEngine.WORKSPACE_SNAPSHOT_SCHEMA))
    }

    @Test
    fun qe00_trimCacheAndSealSnapshot_reportCleanZeroCacheAndValidSha256() {
        val trim = QazEvolutionRemasterEngine.trimRuntimeCachesAndCheckIdle(context)
        assertEquals(0, trim.spritesRemainingAfter)
        assertTrue(trim.atlasSheetsVerified >= 7)
        assertTrue(trim.atlasEntriesVerified >= 127)
        assertTrue(trim.zeroIdleCpuReady)

        val sealed = QazEvolutionRemasterEngine.sealPreEvolutionSnapshot(context)
        assertEquals(QazEvolutionRemasterEngine.WORKSPACE_SNAPSHOT_SCHEMA, sealed.snapshotSchema)
        assertEquals(64, sealed.snapshotFingerprintSha256.length)
        assertEquals(64, sealed.evidencePackSha256.length)
        assertTrue(sealed.reportFile.isFile)
    }

    @Test
    fun qe00_modularEraTerminalDispatcher_routesRemasterAndEra2To5CommandsCleanly() {
        assertNotNull(QazCommandRegistry.find("qaz-remaster"))
        assertNotNull(QazCommandRegistry.find("remaster"))
        assertTrue(QazEraTerminalDispatcher.SUPPORTED_PRIMARY_COMMANDS.size >= 33)

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(
                optInEnabled = false,
                bridgePaired = false,
                activeIdentity = "rootless",
                detail = "QE.00 test",
            ),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        val remasterAudit = eval("qaz-remaster audit")
        assertTrue(remasterAudit.handled)
        assertTrue(remasterAudit.output.contains("QE.0001 UNLOCKED=true"))

        val remasterTrim = eval("qaz-remaster trim-cache")
        assertTrue(remasterTrim.handled)
        assertTrue(remasterTrim.output.contains("Trimmed 4K Atlas LRU cache"))

        val remasterSeal = eval("qaz-remaster seal-snapshot")
        assertTrue(remasterSeal.handled)
        assertTrue(remasterSeal.output.contains("qaz-workspace-snapshot-v1"))

        // Spot-check delegated Era II–V commands still route cleanly through QazTerminalBuiltins
        assertTrue(eval("qaz-persona-lab list").output.contains("REGRESSION FIXTURES"))
        assertTrue(eval("qaz-palette status").handled)
        assertTrue(eval("qaz-fim verify").handled)
        assertTrue(eval("qaz-evidence").output.contains("SHA-256"))

        // Verify qaz-evolution remaster catalog status marks QE.00 COMPLETE
        val evoRemaster = QazPhaseMasterplanCatalog.formatQEvolutionReport("remaster")
        assertTrue(evoRemaster.contains("[COMPLETE]"))
        assertTrue(evoRemaster.contains("QE.0001 UNLOCKED"))
        assertTrue(evoRemaster.contains("[x] QE.00.01"))
    }

    @Test
    fun qe00_remasterHubCard_rendersControlsRunsAuditAndSwitchesEraStudioTabs() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionRemasterHubCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe00_remaster_hub_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe00_run_audit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe00_criteria_list").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("qe00_trim_cache_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe00_seal_snapshot_button").performScrollTo().performClick()

        // Switch between Era III, Era IV, and Era V on-demand Studio tabs
        composeRule.onNodeWithTag("qe00_studio_tab_era3").performScrollTo().performClick()
        composeRule.onNodeWithTag("era3_atlas_desktop_studio_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("qe00_studio_tab_era4").performScrollTo().performClick()
        composeRule.onNodeWithTag("era4_toolchains_security_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("qe00_studio_tab_era5").performScrollTo().performClick()
        composeRule.onNodeWithTag("era5_crossplatform_evolution_card").performScrollTo().assertIsDisplayed()
    }
}
