package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazAccessibilityAuditEngine
import com.example.qaz.engines.QazAdaptiveLayoutPostureEngine
import com.example.qaz.engines.QazBootloaderTierRepairEngine
import com.example.qaz.engines.QazCanonicalPattern
import com.example.qaz.engines.QazDevicePosture
import com.example.qaz.engines.QazFuzzyCommandPaletteEngine
import com.example.qaz.engines.QazInteractiveDocsWikiEngine
import com.example.qaz.engines.QazNavigationChrome
import com.example.qaz.engines.QazPaletteDomain
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPluginHealthStatus
import com.example.qaz.engines.QazPluginQuotaAndQuarantineEngine
import com.example.qaz.engines.QazWindowSizeClass
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEra4UxAndRecoveryCard
import com.example.qaz.viewmodel.QazTerminalBuiltins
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
import java.io.File

/**
 * Era IV Part 2 (Qphase 39–44) Verification Suite (Completes Era IV 100%):
 * - Qphase 39: Global Fuzzy Command Palette (Ctrl+K) & Hardware Shortcut Sheet
 * - Qphase 40: WCAG 2.1 Accessibility Semantic & Dynamic Font-Scale Auditor
 * - Qphase 41: Adaptive Tablet, Foldable Posture & External Desktop Canonical Layouts
 * - Qphase 42: Declarative Plugin Sandbox Quota Monitor, Auto-Quarantine & 1-Tap Rollback
 * - Qphase 43: Interactive Offline Documentation Wiki & Guided Drills
 * - Qphase 44: Bootloader Recovery Diagnostics Suite with Non-Destructive Tier Repair
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase39To44Era4UxAndRecoveryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        IsolationTier.entries.forEach { QazTerminalHome.tierDir(context, it).mkdirs() }
        QazAdaptiveLayoutPostureEngine.reset()
        QazPluginQuotaAndQuarantineEngine.resetForTest(context)
        QazInteractiveDocsWikiEngine.clearDrillsForTest(context)
    }

    private fun evalTerminal(cmd: String) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = cmd,
        activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        engineLabel = "QAZ-Test",
        x11State = X11ServerState(),
        bridgeStatus = BridgeStatus(
            optInEnabled = false,
            bridgePaired = false,
            activeIdentity = "QAZ Rootless SH",
            detail = "Rootless app-UID sandbox",
        ),
        allApps = emptyList(),
        plugins = emptyList(),
        volumeMounts = emptyList(),
    )

    @Test
    fun qphase39FuzzyCommandPaletteSearchesAcrossAllDomainsAndShortcutSheet() {
        assertNotNull(QazCommandRegistry.find("qaz-cmd"))
        assertTrue(QazFuzzyCommandPaletteEngine.shortcutSheet.any { it.chord == "Ctrl+K" })

        val pyMatches = QazFuzzyCommandPaletteEngine.search("qaz_atlas")
        assertTrue(pyMatches.any { it.domain == QazPaletteDomain.PYTHON_MODULE && it.title == "qaz_atlas" })

        val cliMatches = QazFuzzyCommandPaletteEngine.search("qaz-fim")
        assertTrue(cliMatches.any { it.domain == QazPaletteDomain.COMMAND && it.title == "qaz-fim" })

        val appMatches = QazFuzzyCommandPaletteEngine.search("ocarina")
        assertTrue(appMatches.any { it.domain == QazPaletteDomain.APP })

        val cli = evalTerminal("qaz-cmd shortcuts")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("Ctrl+K"))
    }

    @Test
    fun qphase40AccessibilityAuditorComputesRealWcagContrastAndExportsJson() {
        assertNotNull(QazCommandRegistry.find("qaz-a11y"))

        // Black on white must be exactly 21.0:1
        val bw = QazAccessibilityAuditEngine.contrastRatio(0xFF000000L, 0xFFFFFFFFL)
        assertEquals(21.0, bw, 0.05)

        val reportAt2x = QazAccessibilityAuditEngine.runAudit(fontScale = 2.0f)
        assertTrue(reportAt2x.allPassed)
        assertEquals(7, reportAt2x.passedCount)

        // Sub-48dp touch target must fail the A11Y-TOUCH-48 rule
        val badTouch = QazAccessibilityAuditEngine.runAudit(observedMinTouchDp = 36)
        assertFalse(badTouch.allPassed)
        assertTrue(badTouch.items.any { it.checkId == "A11Y-TOUCH-48" && !it.passed })

        val exported = QazAccessibilityAuditEngine.exportAuditReport(context, reportAt2x)
        assertTrue(exported.isFile)
        assertTrue(exported.readText().contains("qaz.a11y.audit.v1"))

        val cli = evalTerminal("qaz-a11y audit 2.0")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("7/7 checks PASSED"))
    }

    @Test
    fun qphase41AdaptiveLayoutResolvesPhoneFoldableAndExpandedCanonicalLayouts() {
        assertNotNull(QazCommandRegistry.find("qaz-layout"))

        val phone = QazAdaptiveLayoutPostureEngine.resolveLayout(412, 915, QazDevicePosture.FLAT)
        assertEquals(QazWindowSizeClass.COMPACT, phone.sizeClass)
        assertEquals(QazNavigationChrome.BOTTOM_NAVIGATION_BAR, phone.navigationChrome)
        assertEquals(QazCanonicalPattern.SINGLE_PANE, phone.canonicalPattern)
        assertEquals(0, phone.hingeSafeGutterDp)

        val foldable = QazAdaptiveLayoutPostureEngine.applyLayout(720, 840, QazDevicePosture.HALF_OPENED_BOOK, 28)
        assertEquals(QazWindowSizeClass.MEDIUM, foldable.sizeClass)
        assertEquals(QazNavigationChrome.SIDE_NAVIGATION_RAIL, foldable.navigationChrome)
        assertEquals(QazCanonicalPattern.LIST_DETAIL_TWO_PANE, foldable.canonicalPattern)
        assertEquals(28, foldable.hingeSafeGutterDp)

        val cli = evalTerminal("qaz-layout desktop")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("NavigationRail"))
        assertTrue(cli.output.contains("List-Detail Two-Pane"))
    }

    @Test
    fun qphase42PluginQuotaMonitorQuarantinesBreachesAndSupportsOneTapRollback() {
        assertNotNull(QazCommandRegistry.find("qaz-plugin-guard"))
        val targetId = "qaz.theme.nebula_shader"

        val breached = QazPluginQuotaAndQuarantineEngine.recordExecutionTelemetry(
            context = context,
            pluginId = targetId,
            stepsUsed = 12_000,
            memoryKb = 8_192,
            execMs = 95L,
            crashed = true,
            version = "1.2.0-beta",
        ).getOrThrow()
        assertEquals(QazPluginHealthStatus.QUARANTINED, breached.status)
        assertEquals(1, breached.crashCount)

        val rolledBack = QazPluginQuotaAndQuarantineEngine.rollbackAndRelease(context, targetId).getOrThrow()
        assertEquals(QazPluginHealthStatus.ROLLED_BACK, rolledBack.status)
        assertEquals("1.0.0", rolledBack.activeVersion)

        val cli = evalTerminal("qaz-plugin-guard status")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("Zero-DCL Sandbox Enforced"))
    }

    @Test
    fun qphase43And44OfflineWikiDrillsAndNonDestructiveBootloaderTierRepairWorkEndToEnd() {
        assertNotNull(QazCommandRegistry.find("qaz-wiki"))
        assertNotNull(QazCommandRegistry.find("qaz-repair"))

        val searchHits = QazInteractiveDocsWikiEngine.search("AES-256-GCM")
        assertTrue(searchHits.any { it.id == "secdev_fim_and_backups" })
        val done = QazInteractiveDocsWikiEngine.markDrillCompleted(context, "doctrine")
        assertTrue("doctrine" in done)
        assertTrue("doctrine" in QazInteractiveDocsWikiEngine.completedDrillIds(context))

        val wikiCli = evalTerminal("qaz-wiki read doctrine")
        assertTrue(wikiCli.handled)
        assertTrue(wikiCli.output.contains("qaz-trust"))

        // Qphase 44: place both a real user file and an orphan .tmp artifact in L3
        val l3 = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        val userFile = File(l3, "important_user_script.py").apply { writeText("print('keep me')") }
        val staleTmp = File(l3, "stale_lock.tmp").apply { writeText("orphan") }

        val preAudit = QazBootloaderTierRepairEngine.auditTier(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertFalse(preAudit.healthy)
        assertEquals(1, preAudit.orphanTmpFiles)

        val repair = QazBootloaderTierRepairEngine.repairTier(context, IsolationTier.TIER_3_DEV_WORKFLOW)
        assertTrue(repair.userFilesPreserved)
        assertEquals(1, repair.removedOrphanTmpCount)
        assertTrue(userFile.isFile)
        assertFalse(staleTmp.exists())

        val marker = QazBootloaderTierRepairEngine.writeSafePreferenceResetMarker(context)
        assertTrue(marker.isFile)

        // Ensure secret redaction on exported recovery log
        val bundle = QazBootloaderTierRepairEngine.exportRedactedRecoveryLog(
            context = context,
            extraContext = "Authorization: Bearer super_secret_token_999",
        )
        val logText = bundle.exportedLogFile!!.readText()
        assertFalse(logText.contains("super_secret_token_999"))

        val repairCli = evalTerminal("qaz-repair status")
        assertTrue(repairCli.handled)
        assertTrue(repairCli.output.contains("BOOTLOADER RECOVERY TIER-BY-TIER REPAIR SUITE"))

        // Masterplan progress check: 44 core features (Era I–IV 100% complete) + Step 50 = 45/50
        assertTrue(QazPhaseMasterplanCatalog.completedQphaseCount() >= 45)
    }

    @Test
    fun era4UxAndRecoveryCardRendersAllSixTabsInteractively() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                QazEra4UxAndRecoveryCard()
            }
        }

        composeTestRule.onNodeWithTag("era4_ux_recovery_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era4_fuzzy_results_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("era4_shortcuts_toggle_btn").performClick()
        composeTestRule.onNodeWithTag("era4_shortcut_sheet_list").assertIsDisplayed()

        // Tab 1: A11y Auditor
        composeTestRule.onNodeWithTag("era4_p2_tab_1").performClick()
        composeTestRule.onNodeWithTag("era4_a11y_scale_20").performClick()
        composeTestRule.onNodeWithTag("era4_a11y_summary_text").assertIsDisplayed()

        // Tab 2: Adaptive Layouts
        composeTestRule.onNodeWithTag("era4_p2_tab_2").performClick()
        composeTestRule.onNodeWithTag("era4_layout_foldable_btn").performClick()
        composeTestRule.onNodeWithTag("era4_layout_state_text").assertIsDisplayed()

        // Tab 3: Plugin Quarantine
        composeTestRule.onNodeWithTag("era4_p2_tab_3").performClick()
        composeTestRule.onNodeWithTag("era4_plugin_trip_btn").performClick()
        composeTestRule.onNodeWithTag("era4_plugin_rollback_btn").performClick()
        composeTestRule.onNodeWithTag("era4_plugin_status_text").assertIsDisplayed()

        // Tab 4: Offline Wiki
        composeTestRule.onNodeWithTag("era4_p2_tab_4").performClick()
        composeTestRule.onNodeWithTag("era4_wiki_complete_drill_btn").performClick()
        composeTestRule.onNodeWithTag("era4_wiki_progress_text").assertIsDisplayed()

        // Tab 5: Bootloader Repair
        composeTestRule.onNodeWithTag("era4_p2_tab_5").performClick()
        composeTestRule.onNodeWithTag("era4_repair_l3_btn").performClick()
        composeTestRule.onNodeWithTag("era4_repair_export_btn").performClick()
        composeTestRule.onNodeWithTag("era4_repair_status_text").assertIsDisplayed()
    }
}
