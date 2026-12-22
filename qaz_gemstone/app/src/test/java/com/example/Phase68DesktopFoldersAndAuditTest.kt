package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopIconDensity
import com.example.qaz.model.FolderTintFamily
import com.example.qaz.model.IsolationTier
import com.example.qaz.ui.DesktopShellScreen
import com.example.qaz.ui.QazAppLibraryOverlay
import com.example.qaz.ui.QazFolderExpandedOverlay
import com.example.qaz.ui.QazVitaFolderBubble
import com.example.qaz.viewmodel.DesktopUndoEntry
import com.example.qaz.viewmodel.QazDesktopUiState
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase68DesktopFoldersAndAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
    }

    @Test
    fun buildConfigAndSchemaVersionMatchCanonicalIdentity() {
        assertEquals("com.aistudio.qazgemstone.kxmpzq", BuildConfig.APPLICATION_ID)
        assertTrue("Clean reset versionCode must remain >= 1", BuildConfig.VERSION_CODE >= 1)
        assertTrue("versionName must be non-blank", BuildConfig.VERSION_NAME.isNotBlank())
        assertEquals(2, QazDatabase.SCHEMA_VERSION)
    }

    @Test
    fun manifestAndSourcesEnforceNoTermuxAndLeastPrivilegePermissions() {
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        val prohibitedPerms = listOf(
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.QUERY_ALL_PACKAGES",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.BIND_ACCESSIBILITY_SERVICE",
        )
        prohibitedPerms.forEach { perm ->
            assertFalse("Prohibited permission found in manifest: $perm", perms.contains(perm))
        }

        val repoRoot = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "app/build.gradle.kts").exists() }
        if (repoRoot != null) {
            val gradleText = File(repoRoot, "app/build.gradle.kts").readText()
            assertFalse(gradleText.contains("com.termux", ignoreCase = true))
            assertFalse(gradleText.contains("tmux", ignoreCase = true))

            val mainDir = File(repoRoot, "app/src/main")
            val prohibitedIdentifiers = listOf("com.termux", "org.tmux", "termux-app", "termux-exec", "libtmux")
            mainDir.walkTopDown()
                .filter { it.isFile && it.extension in setOf("kt", "java", "cpp", "h", "xml") }
                .forEach { src ->
                    val body = src.readText()
                    prohibitedIdentifiers.forEach { bad ->
                        assertFalse("Found prohibited identifier '$bad' in ${src.name}", body.contains(bad, ignoreCase = true))
                    }
                }
        }
    }

    @Test
    fun roomMigration1To2PreservesUserAppsAndSeedsVitaFolders() = runBlocking {
        val dbFile = File(context.cacheDir, "qaz_migration_v1_v2_test.db")
        if (dbFile.exists()) dbFile.delete()

        // Create legacy v1 schema database matching pre-Phase-02 Room v1 tables
        val legacyDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        legacyDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS terminal_sessions (
                sessionId TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                tierLevel INTEGER NOT NULL,
                workingDirectory TEXT NOT NULL,
                transcriptTail TEXT NOT NULL,
                commandHistory TEXT NOT NULL,
                isActive INTEGER NOT NULL,
                lastUpdatedMs INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacyDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS desktop_apps (
                appId TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                subtitle TEXT NOT NULL,
                category TEXT NOT NULL,
                iconKey TEXT NOT NULL,
                launchTarget TEXT NOT NULL,
                version TEXT NOT NULL,
                sizeKb INTEGER NOT NULL,
                isInstalled INTEGER NOT NULL,
                pinnedToDesktop INTEGER NOT NULL,
                sortOrder INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacyDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS volume_mounts (
                mountId TEXT NOT NULL PRIMARY KEY,
                label TEXT NOT NULL,
                targetTier INTEGER NOT NULL,
                sourceType TEXT NOT NULL,
                uriOrPath TEXT NOT NULL,
                readOnly INTEGER NOT NULL,
                autoMount INTEGER NOT NULL,
                createdAtMs INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacyDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS plugin_states (
                pluginId TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                version TEXT NOT NULL,
                description TEXT NOT NULL,
                capabilityScope TEXT NOT NULL,
                enabled INTEGER NOT NULL,
                configSummary TEXT NOT NULL
            )
            """.trimIndent()
        )
        legacyDb.execSQL(
            """
            INSERT INTO desktop_apps (appId, name, subtitle, category, iconKey, launchTarget, version, sizeKb, isInstalled, pinnedToDesktop, sortOrder)
            VALUES ('usr_custom_blog', 'My Blog', 'Custom Web Shortcut', 'ANDROID_SHORTCUT', 'browser', 'https://example.org', '1.0', 0, 1, 1, 99)
            """.trimIndent()
        )
        legacyDb.version = 1
        legacyDb.close()

        val migratedDb = Room.databaseBuilder(context, QazDatabase::class.java, dbFile.absolutePath)
            .addMigrations(QazDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            QazDatabase.seedDefaultsIfEmpty(migratedDb)
            val apps = migratedDb.desktopAppDao().getAllOnce()
            val folders = migratedDb.desktopFolderDao().getAllOnce()

            val custom = apps.firstOrNull { it.appId == "usr_custom_blog" }
            assertNotNull("Custom user shortcut must survive v1->v2 migration", custom)
            assertEquals("My Blog", custom?.name)
            assertTrue(custom?.pinnedToDesktop == true)

            assertTrue(folders.any { it.folderId == "fld_workbench" && it.title == "Workbench" })
            assertTrue(folders.any { it.folderId == "fld_system" && it.title == "System" })
            assertTrue(folders.any { it.folderId == "fld_media" && it.title == "Media" })
            assertTrue(folders.any { it.folderId == "fld_companion" && it.title == "Companion" })
            assertTrue(folders.any { it.folderId == "fld_tools" && it.pageIndex == 1 })

            val dockPinned = apps.filter { it.isDockPinned }.map { it.appId }.toSet()
            assertTrue(dockPinned.containsAll(setOf("sys_terminal", "sys_files", "sys_media", "sys_qaz_companion")))

            // Reset layout should restore defaults while keeping custom user shortcut intact
            migratedDb.desktopFolderDao().deleteById("fld_workbench")
            QazDatabase.resetDesktopLayoutToDefaults(migratedDb)
            val restoredFolders = migratedDb.desktopFolderDao().getAllOnce()
            val restoredApps = migratedDb.desktopAppDao().getAllOnce()
            assertTrue(restoredFolders.any { it.folderId == "fld_workbench" })
            assertNotNull(restoredApps.firstOrNull { it.appId == "usr_custom_blog" })
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun preferencesRepositoryPersistsDesktopDensityCleanModeAndRecents() = runBlocking {
        val repo = QazPreferencesRepository(context)
        repo.setDesktopIconDensity(DesktopIconDensity.SPACIOUS.name)
        repo.setCleanDesktopMode(true)
        repo.setHideDesktopSubtitles(true)
        repo.setDesktopGuideDismissed(true)
        repo.setRecentAppIds(listOf("sys_terminal", "sys_media", "sys_files"))

        val prefs = repo.preferences.first()
        assertEquals(DesktopIconDensity.SPACIOUS.name, prefs.desktopIconDensity)
        assertTrue(prefs.cleanDesktopMode)
        assertTrue(prefs.hideDesktopSubtitles)
        assertTrue(prefs.desktopGuideDismissed)
        assertEquals("sys_terminal,sys_media,sys_files", prefs.recentAppIdsCsv)

        // Reset clean flags so subsequent UI tests start cleanly
        repo.setCleanDesktopMode(false)
        repo.setHideDesktopSubtitles(false)
        repo.setDesktopIconDensity(DesktopIconDensity.BALANCED.name)
    }

    @Test
    fun vitaFolderBubbleDisplaysMiniClusterOverflowBadgeAndOpens() {
        val folder = DesktopFolderEntity(
            folderId = "fld_test",
            title = "Workbench",
            tintFamily = FolderTintFamily.HOLO_PRISM.name,
            pageIndex = 0,
            sortOrder = 1,
        )
        val children = (1..6).map { idx ->
            sampleApp(id = "app_$idx", name = "Tool $idx", folderId = "fld_test", sortOrder = idx)
        }
        var opened = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazVitaFolderBubble(
                    folder = folder,
                    childApps = children,
                    onOpenFolder = { opened = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_folder_fld_test").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Workbench folder, 6 apps").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_overflow_fld_test", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("+2", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_folder_fld_test").performClick()
        assertTrue(opened)
    }

    @Test
    fun expandedFolderOverlaySupportsRenameMoveOutAndRemove() {
        val folder = DesktopFolderEntity(
            folderId = "fld_workbench",
            title = "Workbench",
            tintFamily = FolderTintFamily.HOLO_PRISM.name,
            pageIndex = 0,
            sortOrder = 1,
        )
        val vimApp = sampleApp(id = "sys_vim", name = "Vim Editor", folderId = "fld_workbench", sortOrder = 1)
        val candidate = sampleApp(id = "sys_python", name = "Python Lab", folderId = null, sortOrder = 2)

        var renamedTo = ""
        var movedOutId = ""
        var removedFolder = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazFolderExpandedOverlay(
                    folder = folder,
                    childApps = listOf(vimApp),
                    candidateAppsToAdd = listOf(candidate),
                    useVitaCoins = true,
                    showSubtitles = true,
                    onDismiss = {},
                    onLaunchApp = {},
                    onRemoveAppFromFolder = { movedOutId = it.appId },
                    onAddAppToFolder = {},
                    onRenameFolder = { renamedTo = it },
                    onSelectTint = {},
                    onMoveToPage = {},
                    onRemoveFolder = { removedFolder = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("folder_expanded_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("folder_rename_btn").performClick()
        composeTestRule.onNodeWithTag("folder_rename_input").performTextReplacement("Dev Deck")
        composeTestRule.onNodeWithTag("folder_rename_save_btn").performClick()
        assertEquals("Dev Deck", renamedTo)

        composeTestRule.onNodeWithTag("folder_move_out_sys_vim").performClick()
        assertEquals("sys_vim", movedOutId)

        composeTestRule.onNodeWithTag("folder_remove_btn").performClick()
        assertTrue(removedFolder)
    }

    @Test
    fun appLibraryOverlaySearchesFiltersAndTogglesFavoriteAndDock() {
        val vim = sampleApp(id = "sys_vim", name = "Vim Editor", folderId = "fld_workbench", sortOrder = 1)
        val androidMail = DesktopAppEntity(
            appId = "android_mail",
            name = "Email App",
            subtitle = "Android Intent",
            category = AppCategory.ANDROID_SHORTCUT.name,
            iconKey = "mail",
            launchTarget = "android.intent.action.MAIN",
            version = "1.0",
            sizeKb = 0,
            isInstalled = true,
            pinnedToDesktop = true,
            sortOrder = 2,
        )
        var favToggledId = ""
        var dockToggledId = ""

        composeTestRule.setContent {
            QazGemstoneTheme {
                QazAppLibraryOverlay(
                    allApps = listOf(vim, androidMail),
                    folders = emptyList(),
                    onDismiss = {},
                    onLaunchApp = {},
                    onToggleFavorite = { favToggledId = it.appId },
                    onToggleDockPin = { dockToggledId = it.appId },
                    onToggleDesktopPin = {},
                    onAssignFolder = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_library_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("ANDROID").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_lib_fav_sys_vim").performClick()
        composeTestRule.onNodeWithTag("app_lib_dock_sys_vim").performClick()
        assertEquals("sys_vim", favToggledId)
        assertEquals("sys_vim", dockToggledId)

        composeTestRule.onNodeWithTag("app_library_search_input").performTextInput("Email")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_library_row_android_mail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_library_row_sys_vim").assertDoesNotExist()
    }

    @Test
    fun desktopShellSupportsPagesSearchEditModeDockRecentsAndUndo() {
        val fldWorkbench = DesktopFolderEntity("fld_workbench", "Workbench", FolderTintFamily.HOLO_PRISM.name, 0, 1)
        val fldTools = DesktopFolderEntity("fld_tools", "CLI Tools", FolderTintFamily.CARBON_STARFIELD.name, 1, 1)
        val terminal = sampleApp("sys_terminal", "Terminal", null, 1, isDockPinned = true)
        val vim = sampleApp("sys_vim", "Vim Editor", "fld_workbench", 2)
        val htop = sampleApp("linux_htop", "htop", "fld_tools", 3)

        var uiState by mutableStateOf(
            QazDesktopUiState(
                preferences = QazUserPreferences(desktopGuideDismissed = false, cleanDesktopMode = false),
                desktopIcons = listOf(terminal, vim, htop),
                allApps = listOf(terminal, vim, htop),
                desktopFolders = listOf(fldWorkbench, fldTools),
                activeDesktopPage = 0,
                recentAppIds = listOf("sys_terminal"),
                desktopUndoEntry = DesktopUndoEntry("Move Vim Editor", emptyList(), emptyList()),
            )
        )
        var undoCalled = false

        composeTestRule.setContent {
            QazGemstoneTheme {
                DesktopShellScreen(
                    state = uiState,
                    activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                    onSelectTier = {},
                    onLaunchApp = {},
                    onSelectPage = { uiState = uiState.copy(activeDesktopPage = it) },
                    onSearchQueryChange = { uiState = uiState.copy(desktopSearchQuery = it) },
                    onToggleEditMode = { uiState = uiState.copy(desktopEditMode = !uiState.desktopEditMode) },
                    onUndo = { undoCalled = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("desktop_first_run_guide").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_page_tabs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_dock_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_dock_item_sys_terminal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_recent_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_undo_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_folder_fld_workbench").assertIsDisplayed()

        // Undo action
        composeTestRule.onNodeWithTag("desktop_undo_btn").performClick()
        assertTrue(undoCalled)

        // Switch page to Tools (page 1)
        composeTestRule.onNodeWithTag("desktop_page_tab_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, uiState.activeDesktopPage)
        composeTestRule.onNodeWithTag("desktop_folder_fld_tools").assertIsDisplayed()

        // Toggle Edit Mode
        composeTestRule.onNodeWithTag("desktop_edit_mode_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_edit_mode_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_reset_layout_btn").assertIsDisplayed()

        // Search across pages/folders
        composeTestRule.onNodeWithTag("desktop_search_input").performTextInput("Vim")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_search_results").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_search_app_sys_vim").assertIsDisplayed()
    }

    @Test
    fun desktopShellHandlesEmptyDefaultPopulatedAndFolderRichLayouts() {
        // Roadmap 100: verify empty, default, populated, and folder-rich desktop layouts render cleanly.
        val emptyState = QazDesktopUiState(
            preferences = QazUserPreferences(desktopGuideDismissed = true, soundOnboardingDone = true),
            desktopRevealCompleted = true,
            desktopIcons = emptyList(),
            allApps = emptyList(),
            desktopFolders = emptyList(),
        )
        val defaultFolders = listOf(
            DesktopFolderEntity("fld_workbench", "Workbench", FolderTintFamily.HOLO_PRISM.name, 0, 1),
            DesktopFolderEntity("fld_media", "Media", FolderTintFamily.FLUID_NEBULA.name, 0, 2),
        )
        val defaultApps = listOf(
            sampleApp("sys_terminal", "Terminal", null, 1, isDockPinned = true),
            sampleApp("sys_vim", "Vim Editor", "fld_workbench", 2),
            sampleApp("sys_media", "SkullGems", "fld_media", 3, isDockPinned = true),
        )
        val populatedApps = (1..12).map { i ->
            sampleApp("pop_app_$i", "App $i", null, i, isDockPinned = i <= 4)
        }
        val richFolders = (1..6).map { f ->
            DesktopFolderEntity("fld_rich_$f", "Deck $f", FolderTintFamily.entries[f % FolderTintFamily.entries.size].name, 0, f)
        }
        val richChildren = richFolders.flatMapIndexed { idx, folder ->
            (1..3).map { c ->
                sampleApp("rich_${idx}_$c", "Module $idx.$c", folder.folderId, idx * 10 + c)
            }
        }

        var currentState by mutableStateOf(emptyState)
        composeTestRule.setContent {
            QazGemstoneTheme {
                DesktopShellScreen(
                    state = currentState,
                    activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
                    onSelectTier = {},
                    onLaunchApp = {},
                )
            }
        }

        // 1. Empty desktop layout
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_page_tabs").assertIsDisplayed()

        // 2. Default desktop layout (folders + loose app + dock)
        currentState = emptyState.copy(
            desktopIcons = defaultApps,
            allApps = defaultApps,
            desktopFolders = defaultFolders,
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_folder_fld_workbench").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_dock_item_sys_terminal").assertIsDisplayed()

        // 3. Populated desktop layout (12 loose bubbles)
        currentState = emptyState.copy(
            desktopIcons = populatedApps,
            allApps = populatedApps,
            desktopFolders = emptyList(),
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_icon_pop_app_1").assertIsDisplayed()

        // 4. Folder-rich desktop layout (6 folders with 3 children each)
        currentState = emptyState.copy(
            desktopIcons = richChildren,
            allApps = richChildren,
            desktopFolders = richFolders,
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("desktop_folder_fld_rich_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_folder_fld_rich_4").assertIsDisplayed()
    }

    private fun sampleApp(
        id: String,
        name: String,
        folderId: String?,
        sortOrder: Int,
        isDockPinned: Boolean = false,
    ) = DesktopAppEntity(
        appId = id,
        name = name,
        subtitle = "$name module",
        category = AppCategory.SYSTEM.name,
        iconKey = "developer",
        launchTarget = "TERMINAL",
        version = "1.0",
        sizeKb = 128,
        isInstalled = true,
        pinnedToDesktop = true,
        sortOrder = sortOrder,
        folderId = folderId,
        pageIndex = 0,
        isDockPinned = isDockPinned,
    )
}
