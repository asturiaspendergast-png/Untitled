package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.contracts.QazHostOsFamily
import com.example.qaz.contracts.QazPortableProjectSchema
import com.example.qaz.engines.QazMasterRoadmapCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazRemasterV2BaselineAuditEngine
import com.example.qaz.engines.QazRemasterV2Phase2PersistenceEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.platform.android.QazAndroidWorkspacePersistenceAdapter
import com.example.qaz.terminal.QazCommandRegistry
import com.example.qaz.ui.QazRemasterV2Phase2StudioCard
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
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-420dpi")
class RemasterV2Phase2PersistenceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun rv2Phase2PersistenceAuditVerifiesCrossPlatformQazprojAesGcmBackupAndMigrations() {
        val rep = QazRemasterV2Phase2PersistenceEngine.runPhase2PersistenceAudit(context)
        assertTrue(rep.allPassed)
        assertTrue(rep.crossPlatformRoundTripPassed)
        assertTrue(rep.exportedArchiveBytes > 100)
        assertTrue(rep.leakAndTraversalGuardsPassed)
        assertTrue(rep.encryptedBackupRestoreResult.verified)
        assertTrue(rep.encryptedBackupRestoreResult.activatedAtomically)
        assertTrue(rep.tamperRejectionPassed)
        assertTrue(rep.rollbackPreservationPassed)
        assertTrue(rep.xdgAndKnownFoldersIntegrityPassed)
        assertTrue(rep.forwardOnlyMigrationVerified)
        assertEquals(QazHostOsFamily.ANDROID, rep.adapterReport.hostOs)
        assertEquals(2, rep.adapterReport.schemaVersion)

        // Confirm RV2.02 is marked completed in both Remaster v2.0 roadmap and QAZ Store catalog
        val phase2 = QazRemasterV2BaselineAuditEngine.REMASTER_V2_PHASES.first { it.code == "RV2.02" }
        assertTrue(phase2.completed)
        assertTrue(QazMasterRoadmapCatalog.PHASES.any { it.code.startsWith("RV2.02") && it.status == "COMPLETE" })
    }

    @Test
    fun androidWorkspacePersistenceAdapterSavesExportsAndDeletesProjects() {
        val tempDir = Files.createTempDirectory("qaz_android_adapter_test_").toFile()
        try {
            val adapter = QazAndroidWorkspacePersistenceAdapter(context = context, overrideRootDir = tempDir)
            val bundle = QazPortableProjectSchema.createStarterProject(
                projectId = "android-persisted-app",
                name = "Android Persisted App",
                sourceHostOs = QazHostOsFamily.ANDROID,
            )
            assertTrue(adapter.saveProject(bundle).isSuccess)
            assertEquals(listOf("android-persisted-app"), adapter.listProjectIds())

            val zip = adapter.exportProjectZip("android-persisted-app").getOrThrow()
            assertTrue(zip.isNotEmpty())

            val loaded = adapter.loadProject("android-persisted-app").getOrThrow()
            assertEquals(bundle.files, loaded.files)

            assertTrue(adapter.deleteProject("android-persisted-app"))
            assertTrue(adapter.listProjectIds().isEmpty())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun rv2Phase2CliAndPythonBridgePass() {
        assertNotNull(QazCommandRegistry.find("qaz-rv2-phase2"))
        assertNotNull(QazCommandRegistry.find("qazproj"))

        val cli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qaz-rv2-phase2",
            listOf("qaz-rv2-phase2", "paths"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(cli)
        assertTrue(cli!!.handled)
        assertTrue(cli.output.contains("PASS"))
        assertTrue(cli.output.contains("XDG_DATA_HOME"))
        assertTrue(cli.output.contains("AES-256-GCM"))

        val backupCli = QazEraTerminalDispatcher.tryEvaluate(
            context,
            "qazproj",
            listOf("qazproj", "backup"),
            IsolationTier.TIER_2_TERMINAL_SHELL,
        )
        assertNotNull(backupCli)
        assertTrue(backupCli!!.output.contains("Rollback Preserved: true"))

        val pyMap = QazPythonModuleCatalog.dispatch("qaz_phase", "rv2_phase2_audit", emptyList(), context) as? Map<*, *>
        assertNotNull(pyMap)
        assertEquals(true, pyMap!!["all_passed"])
        assertEquals("RV2.02", pyMap["phase"])
        assertEquals(true, pyMap["round_trip_3os_ok"])
        assertEquals(true, pyMap["rollback_safe"])
    }

    @Test
    fun rv2Phase2StudioCardRendersAndRunsInteractiveChecks() {
        composeRule.setContent {
            QazGemstoneTheme {
                QazRemasterV2Phase2StudioCard()
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("rv2_phase2_persistence_card").assertIsDisplayed()

        composeRule.onNodeWithTag("rv2_phase2_audit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase2_output_console").assertTextContains("PASS", substring = true)

        composeRule.onNodeWithTag("rv2_phase2_qazproj_roundtrip_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase2_output_console").assertTextContains("qaz-studio-roundtrip", substring = true)

        composeRule.onNodeWithTag("rv2_phase2_encrypted_backup_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase2_output_console").assertTextContains("AES/GCM/NoPadding", substring = true)

        composeRule.onNodeWithTag("rv2_phase2_storage_matrix_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rv2_phase2_output_console").assertTextContains("XDG_DATA_HOME", substring = true)
    }
}
