package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.engines.QazDiffRowKind
import com.example.qaz.engines.QazDualFilesDiffAndSearchEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazSafGrantWatchdog
import com.example.qaz.engines.QazSafMountHealthStatus
import com.example.qaz.engines.QazWorkspaceProfileSnapshotEngine
import com.example.qaz.engines.VimFileLanguage
import com.example.qaz.engines.VimLintSeverity
import com.example.qaz.engines.VimSymbolAndLintEngine
import com.example.qaz.engines.VimSymbolKind
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazDualFilesDiffAndSearchDialog
import com.example.qaz.ui.QazSafHealthWatchdogBanner
import com.example.qaz.ui.QazVimOutlineAndLintPanel
import com.example.qaz.ui.QazWorkspaceProfileSnapshotsCard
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
 * Era II Part 1 (Qphase 11–15) Verification Suite:
 * - Qphase 11: Deterministic Workspace Profile Snapshots (Save, Diff & 1-Tap Restore + Mood invariance)
 * - Qphase 12: DualFiles Visual Side-by-Side & Unified Diff Viewer + `.diff` export to Tier 3
 * - Qphase 13: Tier-Scoped Full-Text Search Indexer across Tier 2/3/4
 * - Qphase 14: SAF Grant Health Watchdog & 1-Tap Stale-URI Re-Grant Flow
 * - Qphase 15: QAZ Vim Symbol Outline & Python/Code Safety Lint Gutter
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class Qphase11To15Era2StorageAndEditorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_2_TERMINAL_SHELL).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW).mkdirs()
        QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).mkdirs()
        QazWorkspaceProfileSnapshotEngine.storageFile(context).delete()
    }

    private fun evalTerminal(
        cmd: String,
        tier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
        mounts: List<VolumeMountEntity> = emptyList(),
    ) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = cmd,
        activeTier = tier,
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
        volumeMounts = mounts,
    )

    @Test
    fun qphase11WorkspaceProfileSnapshotsSaveDiffRestoreAndPreserveMoodInvariance() {
        assertNotNull(QazCommandRegistry.find("qaz-snapshot"))

        // Set initial Atlas appearance + specific runtime Mood
        QazIconAtlasPackCoordinator.setGlobalMascotStyle(context, "05_QAZ_MASCOT_STYLE_VARIANTS_25_02", "Cyberpunk")
        QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(context, "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_02", "Fighter")
        QazIconAtlasPackCoordinator.setGlobalRuntimeMood(context, "04_QAZ_MASCOT_EXPRESSIONS_25_03", "Excited")

        val snapA = QazWorkspaceProfileSnapshotEngine.buildCurrentSnapshot(
            context = context,
            name = "CyberDeck Alpha",
            desktopLayoutPreset = "NEON_CANVAS",
            iconPackId = "NEBULA_GLASS_MEDALLION",
            terminalThemeName = "NEON_DISTRICT",
        )
        assertTrue(QazWorkspaceProfileSnapshotEngine.saveSnapshot(context, snapA).isSuccess)

        // Mutate Atlas appearance & layout
        QazIconAtlasPackCoordinator.setGlobalMascotStyle(context, "05_QAZ_MASCOT_STYLE_VARIANTS_25_04", "Gearpunk")
        QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(context, "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_10", "Cruiser")
        val snapB = QazWorkspaceProfileSnapshotEngine.buildCurrentSnapshot(
            context = context,
            name = "Gearpunk Rescue",
            desktopLayoutPreset = "RESCUE_STATUS",
            iconPackId = "RESCUE_UTILITY",
            terminalThemeName = "AMBER_RESCUE",
        )
        assertTrue(QazWorkspaceProfileSnapshotEngine.saveSnapshot(context, snapB).isSuccess)

        val diffs = QazWorkspaceProfileSnapshotEngine.diffSnapshots(snapA, snapB)
        assertTrue("Expected at least 5 field deltas", diffs.size >= 5)
        assertTrue(diffs.any { it.field == "Mascot Style" && it.beforeValue == "Cyberpunk" && it.afterValue == "Gearpunk" })
        assertTrue(diffs.any { it.field == "Bubble Ship" && it.beforeValue == "Fighter" && it.afterValue == "Cruiser" })

        // Restore Alpha via CLI and confirm Mascot Style + Bubble Ship reverted while Mood stayed Excited!
        val cliRestore = evalTerminal("qaz-snapshot restore CyberDeck Alpha")
        assertTrue(cliRestore.handled)
        assertTrue(cliRestore.output.contains("Restored workspace profile 'CyberDeck Alpha'"))

        val liveAfter = QazIconAtlasPackCoordinator.syncPersistedAppearanceAndMood(context)
        assertEquals("Cyberpunk", liveAfter.selectedMascotStyleName)
        assertEquals("Fighter", liveAfter.selectedBubbleShipName)
        assertEquals("Excited", liveAfter.activeMoodExpressionName)
    }

    @Test
    fun qphase12VisualSideBySideAndUnifiedDiffComputesExactDeltasAndExportsPatch() {
        val left = "alpha = 1\nbeta = 2\ngamma = 3\nold_only = true"
        val right = "alpha = 1\nbeta = 20\ngamma = 3\nnew_added = 99"

        val diff = QazDualFilesDiffAndSearchEngine.computeFileDiff("v1.py", left, "v2.py", right)
        assertEquals(2, diff.unchangedCount)
        assertEquals(2, diff.modifiedCount) // beta modified + old_only/new_added paired
        assertTrue(diff.unifiedDiff.contains("--- a/v1.py"))
        assertTrue(diff.unifiedDiff.contains("+++ b/v2.py"))
        assertTrue(diff.unifiedDiff.contains("-beta = 2"))
        assertTrue(diff.unifiedDiff.contains("+beta = 20"))
        assertTrue(diff.sideBySideRows.any { it.kind == QazDiffRowKind.MODIFIED && it.leftText == "beta = 2" && it.rightText == "beta = 20" })

        val patchFile = QazDualFilesDiffAndSearchEngine.exportDiffPatch(context, diff, "qphase12_test")
        assertTrue(patchFile.isFile)
        assertTrue(patchFile.name.endsWith(".diff"))
        assertTrue(patchFile.readText().contains("+beta = 20"))
    }

    @Test
    fun qphase13TierScopedFullTextSearchIndexesAcrossTiersAndReturnsLineMatches() {
        assertNotNull(QazCommandRegistry.find("qaz-search"))

        val t3File = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "notes/era2_probe.md")
        t3File.parentFile?.mkdirs()
        t3File.writeText("# Nebula Index\nLine two has nebula_trigram_token_777 inside Tier 3.\n", Charsets.UTF_8)

        val t4File = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "scripts/era2_probe.py")
        t4File.parentFile?.mkdirs()
        t4File.writeText("def probe():\n    return 'nebula_trigram_token_777'\n", Charsets.UTF_8)

        val (stats, matches) = QazDualFilesDiffAndSearchEngine.indexAndSearchTiers(
            context = context,
            query = "nebula_trigram_token_777",
        )
        assertTrue(stats.indexedFileCount >= 2)
        assertEquals(2, matches.size)
        assertTrue(matches.any { it.tier == IsolationTier.TIER_3_DEV_WORKFLOW && it.oneBasedLine == 2 })
        assertTrue(matches.any { it.tier == IsolationTier.TIER_4_PYTHON_STORAGE && it.oneBasedLine == 2 })

        val cli = evalTerminal("qaz-search nebula_trigram_token_777 L4")
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("era2_probe.py:2"))
        assertFalse(cli.output.contains("era2_probe.md"))
    }

    @Test
    fun qphase14SafGrantHealthWatchdogDetectsHealthyStaleAndDegradedMounts() {
        assertNotNull(QazCommandRegistry.find("qaz-saf"))

        val mounts = listOf(
            VolumeMountEntity("m1", "Healthy Docs", 4, "SAF", "content://com.android.externalstorage.documents/tree/primary%3ADocs", readOnly = false, autoMount = true, createdAtMs = 1L),
            VolumeMountEntity("m2", "Revoked SD", 4, "SAF", "content://com.android.externalstorage.documents/tree/SDCARD%3ARevoked", readOnly = false, autoMount = true, createdAtMs = 2L),
            VolumeMountEntity("m3", "Degraded RO", 3, "SAF", "content://com.android.externalstorage.documents/tree/primary%3AReadOnly", readOnly = false, autoMount = true, createdAtMs = 3L),
            VolumeMountEntity("m4", "Local Tier", 3, "INTERNAL", "/tier3", readOnly = false, autoMount = true, createdAtMs = 4L),
        )
        val persisted = mapOf(
            "content://com.android.externalstorage.documents/tree/primary%3ADocs" to (true to true),
            "content://com.android.externalstorage.documents/tree/primary%3AReadOnly" to (true to false),
        )

        val report = QazSafGrantWatchdog.evaluateMounts(mounts, persisted)
        assertEquals(3, report.checkedSafCount)
        assertEquals(1, report.healthyCount)
        assertEquals(1, report.staleCount)
        assertEquals(1, report.degradedCount)
        assertTrue(report.hasIssues)
        assertEquals(QazSafMountHealthStatus.HEALTHY, report.items.first { it.mountId == "m1" }.status)
        assertEquals(QazSafMountHealthStatus.STALE_OR_REVOKED, report.items.first { it.mountId == "m2" }.status)
        assertEquals(QazSafMountHealthStatus.READ_ONLY_DEGRADED, report.items.first { it.mountId == "m3" }.status)

        val cli = evalTerminal("qaz-saf audit", mounts = mounts)
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("QAZ SAF GRANT HEALTH WATCHDOG"))
    }

    @Test
    fun qphase15VimSymbolOutlineAndPythonLintGutterDetectSymbolsAndSafetyIssues() {
        assertNotNull(QazCommandRegistry.find("qaz-outline"))

        val pyLines = listOf(
            "import numpy",
            "class NebulaAgent:",
            "    def compute(self, x)",
            "        try:",
            "            return eval(x)",
            "        except:",
            "            return (1 + 2",
        )
        val outline = VimSymbolAndLintEngine.extractSymbolOutline(pyLines, VimFileLanguage.PYTHON)
        assertEquals(2, outline.size)
        assertEquals("NebulaAgent", outline[0].name)
        assertEquals(VimSymbolKind.CLASS, outline[0].kind)
        assertEquals(2, outline[0].oneBasedLine)
        assertEquals("compute", outline[1].name)
        assertEquals(VimSymbolKind.FUNCTION, outline[1].kind)
        assertEquals(3, outline[1].oneBasedLine)

        val markers = VimSymbolAndLintEngine.lintBuffer(pyLines, VimFileLanguage.PYTHON)
        assertTrue("Expected blocked import warning", markers.any { it.ruleId == "QAZ-PY-002" && it.oneBasedLine == 1 })
        assertTrue("Expected missing colon error on def", markers.any { it.ruleId == "QAZ-PY-004" && it.oneBasedLine == 3 })
        assertTrue("Expected eval() error", markers.any { it.ruleId == "QAZ-PY-001" && it.oneBasedLine == 5 && it.severity == VimLintSeverity.ERROR })
        assertTrue("Expected bare except warning", markers.any { it.ruleId == "QAZ-PY-003" && it.oneBasedLine == 6 })
        assertTrue("Expected unclosed bracket error", markers.any { it.ruleId == "QAZ-LINT-002" && it.oneBasedLine == 7 })

        // Verify terminal qaz-outline command on real Tier 3 file
        val pyFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "lint_demo.py")
        pyFile.writeText(pyLines.joinToString("\n"), Charsets.UTF_8)
        val cli = evalTerminal("qaz-outline lint_demo.py", tier = IsolationTier.TIER_3_DEV_WORKFLOW)
        assertTrue(cli.handled)
        assertTrue(cli.output.contains("NebulaAgent"))
        assertTrue(cli.output.contains("QAZ-PY-001"))

        // Era I (10) + Era II Part 1 (5) + Step 50 (1) = 16 completed phases
        assertTrue(QazPhaseMasterplanCatalog.completedQphaseCount() >= 16)
    }

    @Test
    fun qphase11To15ComposePanelsRenderSnapshotsWatchdogBannerAndVimOutline() {
        var regrantClicked = false
        var jumpedLine = -1
        val staleReport = QazSafGrantWatchdog.evaluateMounts(
            mounts = listOf(
                VolumeMountEntity("stale1", "External USB", 4, "SAF", "content://stale/uri", false, true, 1L),
            ),
            persistedPermissions = emptyMap(),
        )
        val outline = VimSymbolAndLintEngine.extractSymbolOutline(
            listOf("def launch_nebula():", "    return 42"),
            VimFileLanguage.PYTHON,
        )
        val markers = VimSymbolAndLintEngine.lintBuffer(
            listOf("def launch_nebula():", "    return eval('1')"),
            VimFileLanguage.PYTHON,
        )

        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Column {
                    QazWorkspaceProfileSnapshotsCard(
                        desktopLayoutPreset = "NEON_CANVAS",
                        iconPackId = "NEBULA_GLASS_MEDALLION",
                        sceneProfileId = "ARCADE_NEBULA",
                        terminalThemeName = "NEON_DISTRICT",
                        glassContrastMode = "STANDARD",
                    )
                    QazSafHealthWatchdogBanner(
                        report = staleReport,
                        onRegrantSafFolder = { regrantClicked = true },
                    )
                    QazVimOutlineAndLintPanel(
                        outline = outline,
                        markers = markers,
                        onJumpToLine = { jumpedLine = it },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("qaz_snapshot_save_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qaz_snapshot_diff_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("saf_watchdog_regrant_btn").performClick()
        assertTrue("Re-Grant CTA must invoke callback", regrantClicked)

        composeTestRule.onNodeWithTag("vim_outline_item_launch_nebula").performClick()
        assertEquals(1, jumpedLine)
        composeTestRule.onNodeWithTag("vim_lint_item_2_QAZ-PY-001").assertIsDisplayed()
    }

    @Test
    fun qphase12And13DualFilesDiffAndSearchDialogSwitchesTabsAndExportsPatch() {
        composeTestRule.setContent {
            QazGemstoneTheme {
                com.example.qaz.ui.QazDualFilesDiffAndSearchBody(
                    initialLeftLabel = "a.py",
                    initialLeftText = "x = 1\ny = 2",
                    initialRightLabel = "b.py",
                    initialRightText = "x = 1\ny = 3",
                    onOpenInVim = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dualfiles_tier_search_input").assertIsDisplayed()

        // Switch to Visual Diff tab, toggle Unified mode, and export .diff patch
        composeTestRule.onNodeWithTag("era2_tab_diff").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dualfiles_diff_result_view").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dualfiles_diff_mode_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dualfiles_diff_export_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Exported L3/patches/", substring = true).assertIsDisplayed()
    }
}
