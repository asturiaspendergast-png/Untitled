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
import com.example.qaz.engines.QazArchiveZipSlipGuardEngine
import com.example.qaz.engines.QazDualFilesBatchUndoEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazQeDualFileOpType
import com.example.qaz.engines.QazQeSafGrantStatus
import com.example.qaz.engines.QazSafGrantHealthEngine
import com.example.qaz.engines.QazSparseWalHealthEngine
import com.example.qaz.engines.QazTierQuotaBoundaryEngine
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class QEEra4Part1StorageAndSafTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: android.content.Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun qe0301To0310_tierQuotaBoundaries_verifiesDisjointRootsQuotasAndL1WriteProtection() {
        val report = QazTierQuotaBoundaryEngine.runTierQuotaAudit(context)
        assertTrue(report.allPassed)
        assertEquals(IsolationTier.entries.size, report.tiers.size)
        assertTrue(report.allRootsDisjoint)
        assertTrue(report.allWithinQuota)
        assertTrue(report.l1WriteGuardVerified)
        assertFalse(QazTierQuotaBoundaryEngine.isUserWritable(IsolationTier.TIER_1_SANDBOX_ROOT))
        assertTrue(QazTierQuotaBoundaryEngine.isUserWritable(IsolationTier.TIER_3_DEV_WORKFLOW))
    }

    @Test
    fun qe0311To0320_sparseWalHealth_verifiesRealSqliteWalIntegrityCheckpointAndVacuum() {
        val report = QazSparseWalHealthEngine.runWalCompactionAndHealthCheck(context)
        assertTrue(report.allPassed)
        assertEquals("wal", report.journalMode.lowercase())
        assertEquals("ok", report.integrityCheckResult.lowercase())
        assertTrue(report.walCheckpointExecuted)
        assertTrue(report.vacuumCompacted)
        assertTrue(report.dbSizeBytesAfter > 0L)
        assertTrue(report.hostFreeBytes >= 0L)
    }

    @Test
    fun qe0321To0330_dualFilesBatchUndo_verifiesCopyMoveUndoL1AndTraversalGuards() {
        val report = QazDualFilesBatchUndoEngine.runBatchAndUndoAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.copyVerified)
        assertTrue(report.undoCopyVerified)
        assertTrue(report.moveAndUndoVerified)
        assertTrue(report.l1ProtectionVerified)
        assertTrue(report.traversalBlockedVerified)

        val blockedL1 = QazDualFilesBatchUndoEngine.executeOp(
            context = context,
            opType = QazQeDualFileOpType.COPY,
            sourceTier = IsolationTier.TIER_1_SANDBOX_ROOT,
            sourceRelPath = "secret.json",
            destTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            destRelPath = "leaked.json",
        )
        assertTrue(blockedL1.isFailure)
    }

    @Test
    fun qe0331To0340_safGrantHealth_classifiesStatusesAndVerifiesZeroBroadStoragePerms() {
        val report = QazSafGrantHealthEngine.runSafHealthAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.zeroBroadStoragePermissionsVerified)
        assertTrue(report.fixtureClassificationVerified)

        assertEquals(
            QazQeSafGrantStatus.HEALTHY_RW,
            QazSafGrantHealthEngine.classifyGrant("content://com.android.externalstorage.documents/tree/primary%3AQAZ", true, true, true).status,
        )
        assertEquals(
            QazQeSafGrantStatus.DEGRADED_READ_ONLY,
            QazSafGrantHealthEngine.classifyGrant("content://com.android.externalstorage.documents/tree/primary%3AQAZ", true, false, true).status,
        )
        assertEquals(
            QazQeSafGrantStatus.STALE_OR_REVOKED,
            QazSafGrantHealthEngine.classifyGrant("content://com.android.externalstorage.documents/tree/primary%3AQAZ", false, false, false).status,
        )
        assertEquals(
            QazQeSafGrantStatus.INVALID_SCHEME,
            QazSafGrantHealthEngine.classifyGrant("file:///sdcard/QAZ", true, true, true).status,
        )
    }

    @Test
    fun qe0341To0350_archiveZipSlipGuard_allowsCleanZipAndBlocksSlipDclAndBombs() {
        val report = QazArchiveZipSlipGuardEngine.runArchiveGuardAudit(context)
        assertTrue(report.allPassed)
        assertTrue(report.cleanArchivePassed)
        assertTrue(report.zipSlipTraversalBlocked)
        assertTrue(report.dclExecutableBlocked)
        assertTrue(report.zipBombRatioBlocked)
        assertEquals(64, report.cleanManifestSha256.length)

        val absoluteSlip = QazArchiveZipSlipGuardEngine.buildSyntheticZip(listOf("/etc/hosts" to "127.0.0.1".toByteArray()))
        assertFalse(QazArchiveZipSlipGuardEngine.preflightZipBytes(absoluteSlip).allowed)
    }

    @Test
    fun qe0301To0350_cliAndPythonBridge_routeAllFiveCommandsAndPassEra4Part1Audit() {
        listOf("qaz-qe-tierquota", "qaz-qe-wal", "qaz-qe-dualops", "qaz-qe-saf", "qaz-qe-zipguard").forEach { cmd ->
            assertNotNull("Missing registry spec for $cmd", QazCommandRegistry.find(cmd))
        }

        fun eval(cmd: String) = QazTerminalBuiltins.evaluate(
            context = context,
            cmd = cmd,
            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
            engineLabel = "QAZ-QE4-P1-Test",
            x11State = X11ServerState(),
            bridgeStatus = BridgeStatus(false, false, "rootless", "test"),
            allApps = emptyList(),
            plugins = emptyList(),
            volumeMounts = emptyList(),
        )

        assertTrue(eval("qaz-qe-tierquota audit").output.contains("PASS (L1–L4 ISOLATED)"))
        assertTrue(eval("qaz-qe-wal audit").output.contains("Status=PASS"))
        assertTrue(eval("qaz-qe-dualops audit").output.contains("PASS (DUALFILES VERIFIED)"))
        assertTrue(eval("qaz-qe-saf audit").output.contains("PASS (SAF POLICY COMPLIANT)"))
        assertTrue(eval("qaz-qe-zipguard audit").output.contains("PASS (ARCHIVE GUARD VERIFIED)"))

        val pyAudit = QazPythonModuleCatalog.dispatch("qaz_phase", "qe_era4_part1_audit", emptyList(), context) as Map<*, *>
        assertEquals(true, pyAudit["all_passed"])
        assertEquals("QE.0301–QE.0350", pyAudit["scope"])
        assertTrue((pyAudit["completed_steps"] as Number).toLong() >= 350L)
        assertEquals(true, pyAudit["tier_isolation_ok"])
        assertEquals(true, pyAudit["sparse_vfs_ok"])
        assertEquals(true, pyAudit["dual_files_ok"])
        assertEquals(true, pyAudit["saf_grants_ok"])
        assertEquals(true, pyAudit["archive_guard_ok"])
        assertTrue(QazPhaseMasterplanCatalog.COMPLETED_EVOLUTION_STEPS >= 350)
    }

    @Test
    fun qe0301To0350_era4StorageStudioCard_rendersAndExecutesAllFiveActions() {
        composeRule.setContent {
            QazGemstoneTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    QazEvolutionEra4StorageStudioCard()
                }
            }
        }

        composeRule.onNodeWithTag("qe_era4_storage_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qe_era4_tierquota_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_wal_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_dualops_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_saf_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_zipguard_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("qe_era4_output_console").performScrollTo().assertIsDisplayed()
    }
}
