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
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazEncryptedBackupEnvelopeEngine
import com.example.qaz.engines.QazIncrementalWorkspaceSearchEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPortableSnapshotRestoreEngine
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazSoftDeleteTrashLifecycleEngine
import com.example.qaz.engines.QazVisualCodeDiffEngine
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazEvolutionEra4StorageStudioCard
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra4Part2StorageAndSnapshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0351To0360_visualCodeDiff_emitsUnifiedAndSideBySideAndBlocksBinary() {
        val report = QazVisualCodeDiffEngine.runVisualDiffAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.identicalZeroDiffVerified)
        assertTrue(report.unifiedAndSideBySideVerified)
        assertTrue(report.binaryGuardVerified)
        assertEquals(64, report.patchSha256.length)

        val patchFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), report.exportedPatchRelativePath)
        assertTrue(patchFile.isFile)
        assertTrue(patchFile.readText().contains("@@ -1,5 +1,5 @@"))
    }

    @Test
    fun qe0361To0370_incrementalSearchIndex_reusesUnchangedCacheAndExcludesL1AndBinary() {
        val report = QazIncrementalWorkspaceSearchEngine.runSearchIndexAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.queryHitVerified)
        assertTrue(report.incrementalCacheReuseVerified)
        assertTrue(report.binarySkipVerified)
        assertTrue(report.l1ExclusionVerified)
        assertTrue(report.statsIncrementalPass.reusedFromCache >= 1)
    }

    @Test
    fun qe0371To0380_portableSnapshots_verifiesDryRunRestoreAndTamperL1Blocks() {
        val report = QazPortableSnapshotRestoreEngine.runSnapshotLifecycleAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.exportVerified)
        assertTrue(report.dryRunVerified)
        assertTrue(report.restoreRoundTripVerified)
        assertTrue(report.tamperRejectionVerified)
        assertTrue(report.l1TargetBlockedVerified)
        assertEquals(64, report.bundleSha256.length)

        val snapFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), report.exportedRelativePath)
        assertTrue(snapFile.isFile)
    }

    @Test
    fun qe0381To0390_encryptedBackupEnvelope_verifiesAes256GcmAndRejectsTamperOrBadPass() {
        val report = QazEncryptedBackupEnvelopeEngine.runCryptoBackupAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.encryptDecryptRoundTripVerified)
        assertTrue(report.wrongPassphraseRejected)
        assertTrue(report.ciphertextTamperRejected)
        assertTrue(report.weakPassphraseRejected)
        assertEquals(QazEncryptedBackupEnvelopeEngine.PBKDF2_ITERATIONS, report.kdfIterations)

        val envFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), report.exportedRelativePath)
        assertTrue(envFile.isFile)
        assertFalse(envFile.readText().contains("Qaz-Local-Audit-Passphrase-2026!"))
    }

    @Test
    fun qe0391To0400_softDeleteTrashLifecycle_verifiesRestore14DayExpiryAndL1Block() {
        val report = QazSoftDeleteTrashLifecycleEngine.runTrashLifecycleAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.softDeleteVerified)
        assertTrue(report.restoreIntegrityVerified)
        assertTrue(report.expiry14DayPurgeVerified)
        assertTrue(report.l1DeleteGuardVerified)
        assertEquals(14, report.retentionDays)
    }

    @Test
    fun qe0351To0400_cliAndPythonBridge_routeAllFiveCommandsAndPassCompleteEra4Audit() {
        listOf("qaz-qe-diff", "qaz-qe-search", "qaz-qe-snapshot", "qaz-qe-backup", "qaz-qe-trash").forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE4-P2-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-diff audit").output.contains("PASS (VISUAL DIFF VERIFIED)"))
        assertTrue(eval("qaz-qe-search audit").output.contains("PASS (SEARCH INDEX VERIFIED)"))
        assertTrue(eval("qaz-qe-snapshot audit").output.contains("PASS (SNAPSHOTS VERIFIED)"))
        assertTrue(eval("qaz-qe-backup audit").output.contains("PASS (CRYPTO BACKUP VERIFIED)"))
        assertTrue(eval("qaz-qe-trash audit").output.contains("PASS (TRASH LIFECYCLE VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era4_complete_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0301–QE.0400", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 400L)
        assertEquals(true, pyAudit["part1_ok"])
        assertEquals(true, pyAudit["file_diff_ok"])
        assertEquals(true, pyAudit["file_search_ok"])
        assertEquals(true, pyAudit["snapshots_ok"])
        assertEquals(true, pyAudit["crypto_backup_ok"])
        assertEquals(true, pyAudit["trash_recovery_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 400)
    }

    @Test
    fun qe0351To0400_era4StorageStudioCard_switchesToPart2AndExecutesAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra4StorageStudioCard()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qe_era4_storage_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era4_subpart_part2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qe_era4_diff_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_search_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_snapshot_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_backup_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_trash_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qe_era4_output_console").performScrollTo().assertIsDisplayed()
    }
}
