package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.FileConflictPolicy
import com.example.qaz.core.FilePreviewKind
import com.example.qaz.core.FileTypeFilter
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.MirrorIntegrityState
import com.example.qaz.core.QazFileOperationsEngine
import com.example.qaz.core.QazPluginGovernanceEngine
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazWorkspaceSnapshotAndMirrorEngine
import com.example.qaz.core.SafMountHealthStatus
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.data.PluginStateEntity
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.model.AppCategory
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.DualFilesScreen
import com.example.qaz.ui.PackageManagerScreen
import com.example.qaz.ui.PluginManagerScreen
import com.example.qaz.ui.QazAppLibraryOverlay
import com.example.qaz.ui.WorkbenchDiagnosticsAndMirrorDialog
import com.example.qaz.viewmodel.FilesBrowserUiState
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class Phase77Phase8FilesMirrorAndExtensionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    // --- 397: SAF Mount Health, Revocation & Storage Boundary Tests ---

    @Test
    fun safMountHealth_reportsNoMountAndRevokedPermissionClearly() {
        val ctx = appContext()
        val noMount = QazFileOperationsEngine.inspectSafMountHealth(ctx, null)
        assertEquals(SafMountHealthStatus.NO_MOUNT, noMount.status)
        assertFalse(noMount.status.healthy)

        val fakeMount = VolumeMountEntity(
            mountId = "mnt_revoked",
            label = "USB_Projects",
            targetTier = 4,
            sourceType = "SAF_TREE",
            uriOrPath = "content://com.android.externalstorage.documents/tree/primary%3AProjects",
            readOnly = false,
            autoMount = true,
            createdAtMs = 1L,
        )
        val revoked = QazFileOperationsEngine.inspectSafMountHealth(ctx, fakeMount)
        assertEquals(SafMountHealthStatus.PERMISSION_REVOKED, revoked.status)
        assertTrue(revoked.recoveryHint.contains("Re-Grant", ignoreCase = true))

        val boundary = QazFileOperationsEngine.describeSafBoundary(fakeMount, hasValidGrant = false, subPath = "docs")
        assertTrue(boundary.isSafShared)
        assertFalse(boundary.isWritable)
        assertTrue(boundary.scopeBadge.contains("REVOKED"))
    }

    // --- 355-360, 366, 369-371: Conflict Policies, Batch Ops + Undo, Trash Retention, Streaming Checksum, Quotas ---

    @Test
    fun conflictPolicy_trashRetention_batchOpsAndUndo_workReliably() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)
        val l3 = QazTerminalHome.tierDir(ctx, IsolationTier.TIER_3_DEV_WORKFLOW)
        val testDir = File(l3, "phase8_unit").apply { mkdirs() }
        val existing = File(testDir, "report.txt").apply { writeText("original") }

        assertNull(QazFileOperationsEngine.resolveDestinationFile(testDir, "report.txt", FileConflictPolicy.SKIP))
        assertEquals(existing.name, QazFileOperationsEngine.resolveDestinationFile(testDir, "report.txt", FileConflictPolicy.OVERWRITE)?.name)
        val kept = QazFileOperationsEngine.resolveDestinationFile(testDir, "report.txt", FileConflictPolicy.KEEP_BOTH)
        assertEquals("report (1).txt", kept?.name)

        // Batch rename + undo
        val renameUndo = QazFileOperationsEngine.batchRenameWithPrefix(
            ctx,
            IsolationTier.TIER_3_DEV_WORKFLOW,
            listOf("phase8_unit/report.txt"),
            "p8_",
        ).getOrThrow()
        assertTrue(File(testDir, "p8_report.txt").exists())
        assertFalse(existing.exists())

        val restoredCount = QazFileOperationsEngine.undoBatchOperation(ctx, renameUndo).getOrThrow()
        assertEquals(1, restoredCount)
        assertTrue(existing.exists())

        // Soft delete to Trash & restore
        val trashed = QazFileOperationsEngine.moveToTrash(ctx, IsolationTier.TIER_3_DEV_WORKFLOW, "phase8_unit/report.txt").getOrThrow()
        assertFalse(existing.exists())
        assertTrue(QazFileOperationsEngine.listTrash(ctx).any { it.id == trashed.id })

        val restoredName = QazFileOperationsEngine.restoreFromTrash(ctx, trashed.id, FileConflictPolicy.OVERWRITE).getOrThrow()
        assertEquals("report.txt", restoredName)
        assertTrue(existing.exists())

        // Retention expiry purge check (advance clock by 15 days)
        val trashed2 = QazFileOperationsEngine.moveToTrash(ctx, IsolationTier.TIER_3_DEV_WORKFLOW, "phase8_unit/report.txt", retentionDays = 14).getOrThrow()
        val purged = QazFileOperationsEngine.purgeExpiredTrash(ctx, nowMs = trashed2.trashedAtMs + 15L * 86_400_000L)
        assertTrue(purged >= 1)
        assertFalse(QazFileOperationsEngine.listTrash(ctx).any { it.id == trashed2.id })

        // Quotas & History
        val quotas = QazFileOperationsEngine.evaluateTierQuotas(ctx)
        assertEquals(4, quotas.size)
        assertTrue(QazFileOperationsEngine.loadOperationHistory(ctx).isNotEmpty())
    }

    // --- 358, 361-365, 398, 400: Archive Security, Preflight, Streaming Checksum & Safe Previews ---

    @Test
    fun archivePreflight_blocksTraversalDuplicatesLimitsAndManifestMismatch() {
        val ctx = appContext()
        val tmpDir = File(ctx.cacheDir, "phase8_archive_tests").apply { deleteRecursively(); mkdirs() }

        // 1) Path traversal zip
        val evilZip = File(tmpDir, "traversal.zip")
        ZipOutputStream(FileOutputStream(evilZip)).use { zos ->
            zos.putNextEntry(ZipEntry("../escape.txt"))
            zos.write("bad".toByteArray())
            zos.closeEntry()
        }
        val traversalReport = QazFileOperationsEngine.preflightZipArchive(evilZip)
        assertFalse(traversalReport.valid)
        assertTrue(traversalReport.unsafePaths.isNotEmpty())
        assertTrue(QazFileOperationsEngine.extractZipArchiveSafe(evilZip, File(tmpDir, "out_evil")).isFailure)

        // 2) Duplicate entry zip (canonical collision: notes.txt vs ./notes.txt)
        val dupZip = File(tmpDir, "dup.zip")
        ZipOutputStream(FileOutputStream(dupZip)).use { zos ->
            zos.putNextEntry(ZipEntry("notes.txt"))
            zos.write("v1".toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("./notes.txt"))
            zos.write("v2".toByteArray())
            zos.closeEntry()
        }
        val dupReport = QazFileOperationsEngine.preflightZipArchive(dupZip)
        assertFalse(dupReport.valid)
        assertTrue(dupReport.duplicatePaths.contains("notes.txt"))

        // 3) Manifest expected file count mismatch (400)
        val mismatchZip = File(tmpDir, "manifest_mismatch.zip")
        ZipOutputStream(FileOutputStream(mismatchZip)).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(JSONObject().put("fileCount", 5).toString().toByteArray())
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("only_one.txt"))
            zos.write("hello".toByteArray())
            zos.closeEntry()
        }
        val mismatchReport = QazFileOperationsEngine.preflightZipArchive(mismatchZip)
        assertFalse(mismatchReport.valid)
        assertTrue(mismatchReport.manifestChecked)
        assertEquals(5, mismatchReport.manifestExpectedCount)

        // 4) Valid archive create + extract
        val srcA = File(tmpDir, "a.txt").apply { writeText("alpha") }
        val srcB = File(tmpDir, "b.json").apply { writeText("{\"k\":1}") }
        val cleanZip = File(tmpDir, "clean.zip")
        QazFileOperationsEngine.createZipArchive(listOf(srcA to "a.txt", srcB to "b.json"), cleanZip).getOrThrow()
        val extractDir = File(tmpDir, "extracted")
        val extractedCount = QazFileOperationsEngine.extractZipArchiveSafe(cleanZip, extractDir).getOrThrow()
        assertEquals(2, extractedCount)
        assertEquals("alpha", File(extractDir, "a.txt").readText())

        // 5) Streaming SHA-256 & cancellation
        val okSha = QazFileOperationsEngine.computeStreamingSha256(ByteArrayInputStream("qaz-gemstone".toByteArray())).getOrThrow()
        assertEquals(64, okSha.length)
        val cancelledFlag = AtomicBoolean(true)
        assertTrue(QazFileOperationsEngine.computeStreamingSha256(ByteArrayInputStream("qaz".toByteArray()), cancelledFlag).isFailure)

        // 6) Safe Previews: JSON structured, Binary Hex, Oversized Guard, Bounded Log Tail
        val jsonPreview = QazFileOperationsEngine.buildSafeFilePreview(srcB)
        assertEquals(FilePreviewKind.STRUCTURED_CODE, jsonPreview.kind)
        assertTrue(jsonPreview.body.contains("JSON Object"))

        val binFile = File(tmpDir, "blob.bin").apply { writeBytes(byteArrayOf(0x00, 0x41, 0x42, 0x7F, 0x00, 0x51)) }
        val hexPreview = QazFileOperationsEngine.buildSafeFilePreview(binFile)
        assertEquals(FilePreviewKind.HEX_BINARY, hexPreview.kind)
        assertTrue(hexPreview.body.contains("00 41 42"))

        val hugeText = File(tmpDir, "huge.txt").apply { writeText("A".repeat(600_000)) }
        val guardPreview = QazFileOperationsEngine.buildSafeFilePreview(hugeText)
        assertEquals(FilePreviewKind.OVERSIZED_GUARD, guardPreview.kind)
        assertTrue(guardPreview.truncated)

        val logFile = File(tmpDir, "runtime.log").apply {
            writeText((1..200).joinToString("\n") { "line-$it ok" })
        }
        val logPreview = QazFileOperationsEngine.buildSafeFilePreview(logFile)
        assertEquals(FilePreviewKind.LOG_TAIL, logPreview.kind)
        assertTrue(logPreview.body.contains("line-200 ok"))
    }

    // --- 372-375, 399-400: Portable Workspace Snapshot Backup & Clean-Install Recovery Drill ---

    @Test
    fun workspaceSnapshot_cleanInstallRecoveryDrill_andSchemaGuard() = runBlocking {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)
        val db = Room.inMemoryDatabaseBuilder(ctx, QazDatabase::class.java).allowMainThreadQueries().build()
        val prefsRepo = QazPreferencesRepository(ctx)

        try {
            QazDatabase.seedDefaultsIfEmpty(db)
            val customFolder = DesktopFolderEntity(
                folderId = "fld_recovery_drill",
                title = "Recovery Ops",
                tintFamily = "HOLO_PRISM",
                pageIndex = 1,
                sortOrder = 9,
                gridX = 2,
                gridY = 1,
                createdAtMs = 12345L,
            )
            db.desktopFolderDao().upsert(customFolder)
            val l3File = File(QazTerminalHome.tierDir(ctx, IsolationTier.TIER_3_DEV_WORKFLOW), "drill_note.md").apply {
                writeText("# Snapshot Drill Verified")
            }
            val sourcePrefs = QazUserPreferences(
                wallpaperFamily = "aurora",
                activeThemePackId = "cyber_jade_prism",
                desktopIconSizeDp = 64,
                hiddenAppIdsCsv = "pkg_cmatrix",
            )

            val snapZip = File(ctx.cacheDir, "recovery_drill_snapshot.zip")
            QazWorkspaceSnapshotAndMirrorEngine.createWorkspaceSnapshot(
                context = ctx,
                db = db,
                prefs = sourcePrefs,
                includeWorkspaceFiles = true,
                outputFile = snapZip,
            ).getOrThrow()

            // Dry-run preflight preview
            val preview = QazWorkspaceSnapshotAndMirrorEngine.preflightWorkspaceSnapshot(snapZip)
            assertTrue("Snapshot preflight errors: ${preview.errors}", preview.valid)
            assertEquals(QazDatabase.SCHEMA_VERSION, preview.roomSchemaVersion)
            assertTrue(preview.workspaceFilePaths.any { it.endsWith("drill_note.md") })

            // Simulate clean install: wipe DB folders, delete workspace file, reset prefs
            db.desktopFolderDao().deleteAll()
            l3File.delete()
            prefsRepo.setWallpaper("midnight")
            assertFalse(l3File.exists())
            assertTrue(db.desktopFolderDao().getAllOnce().isEmpty())

            // Restore from snapshot
            val summary = QazWorkspaceSnapshotAndMirrorEngine.restoreWorkspaceSnapshot(
                context = ctx,
                db = db,
                prefsRepo = prefsRepo,
                zipFile = snapZip,
                overwriteExistingFiles = false,
            ).getOrThrow()

            assertTrue(summary.foldersRestored >= 1)
            assertTrue(summary.workspaceFilesRestored >= 1)
            assertTrue(l3File.exists())
            assertEquals("# Snapshot Drill Verified", l3File.readText())
            assertTrue(db.desktopFolderDao().getAllOnce().any { it.folderId == "fld_recovery_drill" && it.gridX == 2 })
            assertEquals("aurora", prefsRepo.preferences.first().wallpaperFamily)
            assertEquals("pkg_cmatrix", prefsRepo.preferences.first().hiddenAppIdsCsv)

            // No silent overwrite check: modify file locally, re-restore with overwriteExistingFiles = false
            l3File.writeText("LOCAL_EDIT_MUST_SURVIVE")
            val summaryNoClobber = QazWorkspaceSnapshotAndMirrorEngine.restoreWorkspaceSnapshot(
                context = ctx,
                db = db,
                prefsRepo = prefsRepo,
                zipFile = snapZip,
                overwriteExistingFiles = false,
            ).getOrThrow()
            assertTrue(summaryNoClobber.workspaceFilesSkippedExisting >= 1)
            assertEquals("LOCAL_EDIT_MUST_SURVIVE", l3File.readText())

            // Future schema version rejection check
            val badSchemaZip = File(ctx.cacheDir, "future_schema_snapshot.zip")
            ZipOutputStream(FileOutputStream(badSchemaZip)).use { zos ->
                val badManifest = JSONObject()
                    .put("format", QazWorkspaceSnapshotAndMirrorEngine.SNAPSHOT_FORMAT)
                    .put("appVersion", "99.0")
                    .put("roomSchemaVersion", 99)
                    .put("fileCount", 0)
                    .put("sha256", JSONObject())
                zos.putNextEntry(ZipEntry("snapshot_manifest.json"))
                zos.write(badManifest.toString().toByteArray())
                zos.closeEntry()
            }
            val badPreview = QazWorkspaceSnapshotAndMirrorEngine.preflightWorkspaceSnapshot(badSchemaZip)
            assertFalse(badPreview.valid)
            assertTrue(badPreview.errors.any { it.contains("schema version", ignoreCase = true) })
        } finally {
            db.close()
        }
    }

    // --- 376-386: Project Mirror Search, Integrity Report, Archive & Patch Immutability ---

    @Test
    fun projectMirror_searchIntegrityArchiveAndPatch_enforceApkImmutability() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)
        val target = QazWorkspaceSnapshotAndMirrorEngine.allMirrorFiles().first()
        val modified = target.baselineContent + "\n// Phase 8 mirror edit"
        QazLanguageAndWorkbenchEngine.saveMirrorWorkingCopy(ctx, target, modified)

        val searchHits = QazWorkspaceSnapshotAndMirrorEngine.searchMirrorTree(ctx, "Phase 8 mirror edit")
        assertTrue(searchHits.any { it.file.path == target.path && it.lineNumber != null })

        val integrity = QazWorkspaceSnapshotAndMirrorEngine.computeProjectIntegrityReport(ctx)
        assertFalse(integrity.modifiesInstalledApk)
        assertTrue(integrity.modifiedCount >= 1)
        assertEquals(MirrorIntegrityState.MODIFIED, integrity.items.first { it.path == target.path }.state)

        val mirrorZip = QazWorkspaceSnapshotAndMirrorEngine.exportMirrorArchive(ctx, subfolderPrefix = "docs/").getOrThrow()
        assertTrue(mirrorZip.isFile)
        val zipCheck = QazFileOperationsEngine.preflightZipArchive(mirrorZip)
        assertTrue(zipCheck.valid)

        val patchFile = QazWorkspaceSnapshotAndMirrorEngine.exportStagedPatchBundle(ctx, "Phase 8 note", "16.0")
        val patchJson = JSONObject(patchFile.readText())
        assertEquals(false, patchJson.getBoolean("modifiesInstalledApk"))
        assertEquals(true, patchJson.getBoolean("externalBuildRequired"))
        assertEquals("Phase 8 note", patchJson.getString("authorNote"))
    }

    // --- 387-396: Shortcut Validation, Provenance & Plugin Governance ---

    @Test
    fun shortcutValidator_andPluginGovernance_enforceSecurityBoundaries() {
        val ctx = appContext()
        QazTerminalHome.prepare(ctx)

        assertTrue(QazPluginGovernanceEngine.validateShortcutTarget("https://developer.android.com").valid)
        assertTrue(QazPluginGovernanceEngine.validateShortcutTarget("geo:37.7749,-122.4194").valid)
        assertTrue(QazPluginGovernanceEngine.validateShortcutTarget("mailto:ops@example.com").valid)
        assertFalse(QazPluginGovernanceEngine.validateShortcutTarget("javascript:alert(1)").valid)
        assertFalse(QazPluginGovernanceEngine.validateShortcutTarget("file:///etc/passwd").valid)
        assertFalse(QazPluginGovernanceEngine.validateShortcutTarget("content://secret/provider").valid)
        assertFalse(QazPluginGovernanceEngine.validateShortcutTarget("intent://malicious").valid)

        val plugin = PluginStateEntity(
            pluginId = "plg_audio_hud",
            name = "Audio HUD",
            version = "1.2",
            description = "HUD visualizer",
            capabilityScope = "HUD",
            enabled = false,
            configSummary = "default",
        )
        val manifest = QazPluginGovernanceEngine.manifestFor(plugin)
        assertTrue(manifest.isDeclarativeQazOwned)
        assertFalse(manifest.dynamicCodeLoading)
        assertTrue(manifest.signatureVerified)

        QazPluginGovernanceEngine.savePluginRollbackSnapshot(ctx, listOf(plugin))
        assertEquals(false, QazPluginGovernanceEngine.loadPluginRollbackSnapshot(ctx)["plg_audio_hud"])

        QazPluginGovernanceEngine.recordPluginEvent(ctx, plugin.pluginId, plugin.name, "ENABLE", true, "Verified")
        assertTrue(QazPluginGovernanceEngine.loadPluginEvents(ctx).any { it.pluginId == "plg_audio_hud" && it.allowed })

        val samplePkg = DesktopAppEntity(
            appId = "pkg_htop",
            name = "htop",
            subtitle = "Process viewer",
            category = AppCategory.PACKAGE.name,
            iconKey = "terminal",
            launchTarget = "HTOP",
            version = "3.3.0",
            sizeKb = 240,
            isInstalled = true,
            pinnedToDesktop = true,
            sortOrder = 10,
        )
        val prov = QazPluginGovernanceEngine.inspectPackageProvenance(samplePkg)
        assertTrue(prov.zeroDynamicCodeLoading)
        assertEquals(24, prov.manifestSha256.length)
    }

    // --- Compose UI Verification for Phase 8 Surfaces ---

    @Test
    fun phase8Ui_dualFilesAppLibraryPluginsProvenanceAndMirror_renderAndInteract() {
        val sampleApps = listOf(
            DesktopAppEntity("sys_terminal", "Terminal", "Shell", AppCategory.SYSTEM.name, "terminal", "TERMINAL", "1.0", 120, true, true, 1),
            DesktopAppEntity("pkg_cmatrix", "cmatrix", "Matrix rain", AppCategory.PACKAGE.name, "terminal", "CMATRIX", "2.0", 90, false, false, 2),
            DesktopAppEntity("and_maps", "Maps", "Navigation", AppCategory.ANDROID_SHORTCUT.name, "android", "INTENT:geo:0,0", "1.0", 2, true, true, 3),
        )
        val samplePlugins = listOf(
            PluginStateEntity("plg_audio_hud", "Audio HUD", "1.2", "HUD audio pulse", "HUD", false, "default"),
        )
        var approvedEnable = false
        var activeView by mutableIntStateOf(0)

        composeRule.setContent {
            QazGemstoneTheme {
                when (activeView) {
                    0 -> DualFilesScreen(
                        filesState = FilesBrowserUiState(
                            activeTier = IsolationTier.TIER_3_DEV_WORKFLOW,
                            containerEntries = listOf(
                                FileEntry("notes.md", "notes.md", false, 512L, isSaf = false, lastModifiedMs = 100L),
                            ),
                        ),
                        volumeMounts = emptyList(),
                        onSelectTier = {},
                        onOpenContainerDir = {},
                        onNavigateUp = {},
                        onRefreshContainer = {},
                        onCreateContainerItem = { _, _ -> },
                        onDeleteContainerItem = {},
                        onInspectContainerFile = {},
                        onDismissPreview = {},
                        onOpenInVim = { _, _ -> },
                        onRunPythonInTerminal = { _, _ -> },
                        onPickSafFolder = {},
                        onSelectMount = {},
                        onRefreshSaf = {},
                        onCreateSafItem = { _, _ -> },
                        onDeleteSafItem = {},
                        onOpenSafInVim = {},
                        onImportSafToTier4 = {},
                        onUnmountVolume = {},
                    )
                    1 -> QazAppLibraryOverlay(
                        allApps = sampleApps,
                        folders = emptyList(),
                        onDismiss = {},
                        onLaunchApp = {},
                        onToggleFavorite = {},
                        onToggleDockPin = {},
                        onToggleDesktopPin = {},
                        onAssignFolder = { _, _ -> },
                        hiddenAppIds = setOf("pkg_cmatrix"),
                    )
                    2 -> PluginManagerScreen(
                        plugins = samplePlugins,
                        onTogglePlugin = { _, en -> if (en) approvedEnable = true },
                    )
                    3 -> PackageManagerScreen(
                        allApps = sampleApps,
                        onSetPackageInstalled = { _, _ -> },
                        onTogglePinned = {},
                        onLaunchApp = {},
                    )
                    else -> WorkbenchDiagnosticsAndMirrorDialog(
                        ptyCount = 1,
                        bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
                        x11Running = false,
                        allApps = sampleApps,
                        onRunTaskPreset = {},
                        onExportPatchNotice = {},
                        onDismiss = {},
                    )
                }
            }
        }

        // Verify DualFiles Phase 8 boundary banner + snapshot dialog
        composeRule.onNodeWithTag("files_vfs_boundary_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("files_open_snapshots_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("files_snapshot_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        // Verify App Library state filters & capability badges
        composeRule.runOnIdle { activeView = 1 }
        composeRule.onNodeWithTag("app_library_state_hidden").performScrollTo().performClick()
        composeRule.onNodeWithTag("app_library_row_pkg_cmatrix").assertIsDisplayed()
        composeRule.onNodeWithTag("app_library_state_all").performScrollTo().performClick()
        composeRule.onNodeWithTag("app_library_filter_android").performScrollTo().performClick()
        composeRule.onNodeWithTag("app_lib_cap_and_maps", useUnmergedTree = true).assertIsDisplayed()

        // Verify Plugin Manager governance review dialog before enabling
        composeRule.runOnIdle { activeView = 2 }
        composeRule.onNodeWithTag("plugin_governance_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("plugin_switch_plg_audio_hud").performClick()
        composeRule.onNodeWithTag("plugin_enable_review_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("plugin_confirm_enable_btn").performClick()
        assertTrue(approvedEnable)

        // Verify Package Provenance dialog
        composeRule.runOnIdle { activeView = 3 }
        composeRule.onNodeWithTag("pkg_provenance_pkg_cmatrix").performClick()
        composeRule.onNodeWithTag("pkg_provenance_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        // Verify Mirror tab search + integrity panel + export controls
        composeRule.runOnIdle { activeView = 4 }
        composeRule.onNodeWithTag("wb_tab_mirror").performClick()
        composeRule.onNodeWithTag("wb_mirror_search_input").performTextInput("settings")
        composeRule.onNodeWithTag("wb_mirror_mode_integrity").performScrollTo().performClick()
        composeRule.onNodeWithTag("wb_mirror_integrity_panel").assertIsDisplayed()
    }
}
