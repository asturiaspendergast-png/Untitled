package com.example.qaz.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.FolderTintFamily
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.X11AppKind

@Database(
    entities = [
        TerminalSessionEntity::class,
        DesktopAppEntity::class,
        DesktopFolderEntity::class,
        VolumeMountEntity::class,
        PluginStateEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class QazDatabase : RoomDatabase() {
    abstract fun terminalSessionDao(): TerminalSessionDao
    abstract fun desktopAppDao(): DesktopAppDao
    abstract fun desktopFolderDao(): DesktopFolderDao
    abstract fun volumeMountDao(): VolumeMountDao
    abstract fun pluginStateDao(): PluginStateDao

    companion object {
        const val SCHEMA_VERSION = 2

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE desktop_apps ADD COLUMN folderId TEXT")
                db.execSQL("ALTER TABLE desktop_apps ADD COLUMN pageIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE desktop_apps ADD COLUMN gridX INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE desktop_apps ADD COLUMN gridY INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE desktop_apps ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE desktop_apps ADD COLUMN isDockPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS desktop_folders (
                        folderId TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        tintFamily TEXT NOT NULL DEFAULT 'HOLO_PRISM',
                        pageIndex INTEGER NOT NULL DEFAULT 0,
                        sortOrder INTEGER NOT NULL DEFAULT 0,
                        gridX INTEGER NOT NULL DEFAULT -1,
                        gridY INTEGER NOT NULL DEFAULT -1,
                        createdAtMs INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: QazDatabase? = null

        fun get(context: Context): QazDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QazDatabase::class.java,
                    "qaz_gemstone_workspace.db",
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }

        suspend fun seedDefaultsIfEmpty(db: QazDatabase) {
            val existingApps = db.desktopAppDao().getAllOnce()
            val existingAppIds = existingApps.map { it.appId }.toSet()
            val defaultsById = defaultDesktopApps().associateBy { it.appId }
            val missingApps = defaultDesktopApps().filter { it.appId !in existingAppIds }
            if (missingApps.isNotEmpty()) {
                db.desktopAppDao().upsertAll(missingApps)
            }

            val currentMedia = existingApps.firstOrNull { it.appId == "sys_media" }
            if (currentMedia != null && (currentMedia.name != "SkullGems" || currentMedia.version != "1.0")) {
                db.desktopAppDao().upsert(
                    currentMedia.copy(
                        name = "SkullGems",
                        subtitle = "QAZ Music Player v1.0",
                        version = "1.0",
                    )
                )
            }
            val currentLinuxSuite = existingApps.firstOrNull { it.appId == "sys_linux_suite" }
            if (currentLinuxSuite != null && currentLinuxSuite.subtitle != "16 GNU/QAZ Tools") {
                db.desktopAppDao().upsert(
                    currentLinuxSuite.copy(subtitle = "16 GNU/QAZ Tools")
                )
            }

            val existingFolders = db.desktopFolderDao().getAllOnce()
            if (existingFolders.isEmpty()) {
                db.desktopFolderDao().upsertAll(defaultDesktopFolders())
                // Apply default folder & dock layout for upgraded v1->v2 rows without clobbering custom rows
                val refreshedApps = db.desktopAppDao().getAllOnce()
                val upgraded = refreshedApps.mapNotNull { current ->
                    val def = defaultsById[current.appId] ?: return@mapNotNull null
                    if (current.folderId == null && !current.isDockPinned && current.pageIndex == 0) {
                        current.copy(
                            folderId = def.folderId,
                            pageIndex = def.pageIndex,
                            isDockPinned = def.isDockPinned,
                        )
                    } else null
                }
                if (upgraded.isNotEmpty()) {
                    db.desktopAppDao().upsertAll(upgraded)
                }
            } else {
                val existingFolderIds = existingFolders.map { it.folderId }.toSet()
                val missingFolders = defaultDesktopFolders().filter { it.folderId !in existingFolderIds }
                if (missingFolders.isNotEmpty()) {
                    db.desktopFolderDao().upsertAll(missingFolders)
                }
            }

            val existingPluginIds = db.pluginStateDao().getAllOnce().map { it.pluginId }.toSet()
            val missingPlugins = defaultPlugins().filter { it.pluginId !in existingPluginIds }
            if (missingPlugins.isNotEmpty()) {
                db.pluginStateDao().upsertAll(missingPlugins)
            }
        }

        suspend fun resetDesktopLayoutToDefaults(db: QazDatabase) {
            db.desktopFolderDao().deleteAll()
            db.desktopFolderDao().upsertAll(defaultDesktopFolders())

            val defaultsById = defaultDesktopApps().associateBy { it.appId }
            val existingApps = db.desktopAppDao().getAllOnce()
            val updated = existingApps.map { current ->
                val def = defaultsById[current.appId]
                if (def != null) {
                    current.copy(
                        pinnedToDesktop = def.pinnedToDesktop,
                        sortOrder = def.sortOrder,
                        folderId = def.folderId,
                        pageIndex = def.pageIndex,
                        gridX = -1,
                        gridY = -1,
                        isDockPinned = def.isDockPinned,
                    )
                } else {
                    current.copy(
                        folderId = null,
                        pageIndex = if (current.category == AppCategory.ANDROID_SHORTCUT.name) 1 else 0,
                        gridX = -1,
                        gridY = -1,
                    )
                }
            }
            val existingIds = existingApps.map { it.appId }.toSet()
            val missingDefaults = defaultDesktopApps().filter { it.appId !in existingIds }
            db.desktopAppDao().upsertAll(updated + missingDefaults)
        }

        fun defaultDesktopFolders(nowMs: Long = 1700000000000L): List<DesktopFolderEntity> = listOf(
            DesktopFolderEntity(
                folderId = "fld_workbench",
                title = "Workbench",
                tintFamily = FolderTintFamily.HOLO_PRISM.name,
                pageIndex = 0,
                sortOrder = 1,
                createdAtMs = nowMs,
            ),
            DesktopFolderEntity(
                folderId = "fld_system",
                title = "System",
                tintFamily = FolderTintFamily.CLEAR_LENS.name,
                pageIndex = 0,
                sortOrder = 2,
                createdAtMs = nowMs + 1,
            ),
            DesktopFolderEntity(
                folderId = "fld_media",
                title = "Media",
                tintFamily = FolderTintFamily.FLUID_NEBULA.name,
                pageIndex = 0,
                sortOrder = 3,
                createdAtMs = nowMs + 2,
            ),
            DesktopFolderEntity(
                folderId = "fld_companion",
                title = "Companion",
                tintFamily = FolderTintFamily.PEARL_FROST.name,
                pageIndex = 0,
                sortOrder = 4,
                createdAtMs = nowMs + 3,
            ),
            DesktopFolderEntity(
                folderId = "fld_ai_foundry",
                title = "QAZ AI Foundry",
                tintFamily = FolderTintFamily.HOLO_PRISM.name,
                pageIndex = 0,
                sortOrder = 5,
                createdAtMs = nowMs + 5,
            ),
            DesktopFolderEntity(
                folderId = "fld_tools",
                title = "CLI Tools",
                tintFamily = FolderTintFamily.CARBON_STARFIELD.name,
                pageIndex = 1,
                sortOrder = 1,
                createdAtMs = nowMs + 4,
            ),
        )

        private fun defaultDesktopApps(): List<DesktopAppEntity> = listOf(
            DesktopAppEntity(
                appId = "sys_terminal",
                name = "Terminal",
                subtitle = "GEMSTONE PTY",
                category = AppCategory.SYSTEM.name,
                iconKey = "terminal",
                launchTarget = DesktopRoute.TERMINAL.name,
                version = "0.4.0",
                sizeKb = 420,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 1,
                folderId = null,
                pageIndex = 0,
                isDockPinned = true,
            ),
            DesktopAppEntity(
                appId = "sys_files",
                name = "Files",
                subtitle = "VFS + SAF Mounts",
                category = AppCategory.SYSTEM.name,
                iconKey = "files",
                launchTarget = DesktopRoute.FILES.name,
                version = "0.4.0",
                sizeKb = 280,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 2,
                folderId = null,
                pageIndex = 0,
                isDockPinned = true,
            ),
            DesktopAppEntity(
                appId = "sys_vim",
                name = "Vim Editor",
                subtitle = "Modal code editor",
                category = AppCategory.SYSTEM.name,
                iconKey = "developer",
                launchTarget = DesktopRoute.VIM_EDITOR.name,
                version = "9.1-qaz",
                sizeKb = 340,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 3,
                folderId = "fld_workbench",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_x11",
                name = "X11 Server",
                subtitle = "Display :0 host",
                category = AppCategory.SYSTEM.name,
                iconKey = "devices",
                launchTarget = DesktopRoute.X11_DISPLAY.name,
                version = "1.21-qaz",
                sizeKb = 510,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 4,
                folderId = "fld_workbench",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_python",
                name = "Python Lab",
                subtitle = "Tier 4 Container",
                category = AppCategory.SYSTEM.name,
                iconKey = "ai_lab",
                launchTarget = DesktopRoute.PYTHON_CONTAINER.name,
                version = "3.12-sub",
                sizeKb = 640,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 5,
                folderId = "fld_workbench",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_pkg",
                name = "qaz-pkg",
                subtitle = "Desktop packages",
                category = AppCategory.SYSTEM.name,
                iconKey = "app_library",
                launchTarget = DesktopRoute.PACKAGE_MANAGER.name,
                version = "0.4.0",
                sizeKb = 190,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 6,
                folderId = "fld_system",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_plugins",
                name = "Plugins",
                subtitle = "System modules",
                category = AppCategory.SYSTEM.name,
                iconKey = "network",
                launchTarget = DesktopRoute.PLUGIN_MANAGER.name,
                version = "0.4.0",
                sizeKb = 150,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 7,
                folderId = "fld_system",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_system",
                name = "System",
                subtitle = "Tiers & Volumes",
                category = AppCategory.SYSTEM.name,
                iconKey = "system",
                launchTarget = DesktopRoute.SYSTEM_VOLUMES.name,
                version = "0.4.0",
                sizeKb = 120,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 8,
                folderId = "fld_system",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_android_apps",
                name = "Shortcuts",
                subtitle = "Android intents",
                category = AppCategory.SYSTEM.name,
                iconKey = "browser",
                launchTarget = DesktopRoute.ANDROID_SHORTCUTS.name,
                version = "0.4.0",
                sizeKb = 95,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 9,
                folderId = null,
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_settings",
                name = "Settings",
                subtitle = "Audio & Bridge",
                category = AppCategory.SYSTEM.name,
                iconKey = "settings",
                launchTarget = DesktopRoute.SETTINGS.name,
                version = "0.4.0",
                sizeKb = 110,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 10,
                folderId = "fld_system",
                pageIndex = 0,
            ),
        ) + QazPackageCatalog.seededPackageEntities() + listOf(
            DesktopAppEntity(
                appId = "sys_media",
                name = "SkullGems",
                subtitle = "QAZ Music Player v1.0",
                category = AppCategory.SYSTEM.name,
                iconKey = "media",
                launchTarget = DesktopRoute.MEDIA_PLAYER.name,
                version = "1.0",
                sizeKb = 480,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 11,
                folderId = "fld_media",
                pageIndex = 0,
                isDockPinned = true,
            ),
            DesktopAppEntity(
                appId = "sys_linux_suite",
                name = "Linux Suite",
                subtitle = "16 GNU/QAZ Tools",
                category = AppCategory.SYSTEM.name,
                iconKey = "developer",
                launchTarget = DesktopRoute.LINUX_SUITE.name,
                version = "1.0.0",
                sizeKb = 520,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 12,
                folderId = "fld_workbench",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_power",
                name = "Power Manager",
                subtitle = "Profiles & HUD",
                category = AppCategory.SYSTEM.name,
                iconKey = "power",
                launchTarget = DesktopRoute.POWER_MANAGER.name,
                version = "5.1.0",
                sizeKb = 160,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 13,
                folderId = "fld_system",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_messenger",
                name = "Messenger",
                subtitle = "Channels & Emotes",
                category = AppCategory.SYSTEM.name,
                iconKey = "messenger",
                launchTarget = DesktopRoute.MESSENGER.name,
                version = "5.2.0",
                sizeKb = 185,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 14,
                folderId = "fld_companion",
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_qaz_companion",
                name = "QAZ NPC",
                subtitle = "Companion & LLM",
                category = AppCategory.SYSTEM.name,
                iconKey = "qaz_companion",
                launchTarget = DesktopRoute.QAZ_COMPANION.name,
                version = "5.2.0",
                sizeKb = 240,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 15,
                folderId = "fld_companion",
                pageIndex = 0,
                isDockPinned = true,
            ),
            DesktopAppEntity(
                appId = "sys_qaz_academy",
                name = "QAZ Academy",
                subtitle = "4 Tracks · 120 Modules",
                category = AppCategory.SYSTEM.name,
                iconKey = "learning",
                launchTarget = DesktopRoute.QAZ_ACADEMY.name,
                version = "1.0.0",
                sizeKb = 310,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 16,
                folderId = null,
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_qaz_math_engine",
                name = "QAZ Math",
                subtitle = "33 Workbooks & Solvers",
                category = AppCategory.SYSTEM.name,
                iconKey = "developer",
                launchTarget = DesktopRoute.QAZ_MATH_ENGINE.name,
                version = "3.0.0",
                sizeKb = 285,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 17,
                folderId = null,
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_qaz_persona",
                name = "QAZ Persona",
                subtitle = "Tutor & AI LLM Script",
                category = AppCategory.SYSTEM.name,
                iconKey = "ai_lab",
                launchTarget = DesktopRoute.QAZ_PERSONA_STUDIO.name,
                version = "1.0.0",
                sizeKb = 215,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 18,
                folderId = null,
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_vera_bishop",
                name = "Vera Bishop",
                subtitle = "7 Laws & Möbius Core",
                category = AppCategory.SYSTEM.name,
                iconKey = "diagnostics",
                launchTarget = DesktopRoute.VERA_BISHOP_CORE.name,
                version = "1.0.0",
                sizeKb = 260,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 19,
                folderId = null,
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_rootless_sword",
                name = "Rootless Sword",
                subtitle = "QAZ RPG · 5 Spire Roots",
                category = AppCategory.SYSTEM.name,
                iconKey = "games",
                launchTarget = DesktopRoute.QAZ_ROOTLESS_SWORD.name,
                version = "1.00",
                sizeKb = 245,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 20,
                folderId = null,
                pageIndex = 0,
            ),
            DesktopAppEntity(
                appId = "sys_qaz_store",
                name = "QAZ Store",
                subtitle = "Sandbox Apps & Roadmap",
                category = AppCategory.SYSTEM.name,
                iconKey = "app_library",
                launchTarget = DesktopRoute.QAZ_STORE.name,
                version = com.example.qaz.engines.QazVersionRegistry.storeVersion(),
                sizeKb = 210,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 21,
                folderId = null,
                pageIndex = 0,
                isDockPinned = true,
            ),
            DesktopAppEntity(
                appId = "sys_qaz_pro_keyboard",
                name = "QAZ Pro Keyboard",
                subtitle = "Hacker IME, Themes & Macros",
                category = AppCategory.SYSTEM.name,
                iconKey = "terminal",
                launchTarget = DesktopRoute.QAZ_PRO_KEYBOARD.name,
                version = com.example.qaz.engines.QazVersionRegistry.keyboardVersion(),
                sizeKb = 185,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 22,
                folderId = null,
                pageIndex = 0,
            ),
        ) + LinuxAppKind.entries.mapIndexed { idx, app ->
            DesktopAppEntity(
                appId = app.id,
                name = app.command,
                subtitle = app.subtitle,
                category = AppCategory.LINUX_APP.name,
                iconKey = app.iconKey,
                launchTarget = app.name,
                version = "1.0-qaz",
                sizeKb = 110 + (idx * 18),
                isInstalled = true,
                pinnedToDesktop = idx < 4,
                sortOrder = 30 + idx,
                folderId = if (idx < 4) "fld_workbench" else "fld_tools",
                pageIndex = if (idx < 4) 0 else 1,
            )
        } + listOf(
            DesktopAppEntity(
                appId = "foundry_hub",
                name = "QAZ AI Foundry",
                subtitle = "Model Hub & AI Tasker",
                category = AppCategory.SYSTEM.name,
                iconKey = "ai_lab",
                launchTarget = "FOUNDRY_TASKER:HUB",
                version = "1.0-qaz",
                sizeKb = 320,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 50,
                folderId = "fld_ai_foundry",
                pageIndex = 0,
            ),
        ) + com.example.qaz.companion.QazAiTaskerFeatureId.entries.mapIndexed { idx, feat ->
            DesktopAppEntity(
                appId = feat.desktopAppId,
                name = feat.title,
                subtitle = feat.externalCollaboratorModels.first(),
                category = AppCategory.SYSTEM.name,
                iconKey = feat.desktopIconKey,
                launchTarget = "FOUNDRY_TASKER:${feat.featureKey}",
                version = "1.0-qaz",
                sizeKb = 140 + (idx * 12),
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 51 + idx,
                folderId = "fld_ai_foundry",
                pageIndex = 0,
            )
        }

        fun defaultPlugins(): List<PluginStateEntity> = listOf(
            PluginStateEntity(
                pluginId = "plg_audio_hud",
                name = "Cyberdeck Audio Synth",
                version = "1.0.0",
                description = "Synthesizes UI chimes, window clicks, and terminal bell tones via AudioTrack.",
                capabilityScope = "AUDIO_FEEDBACK",
                enabled = true,
                configSummary = "Sample rate 22.05kHz · Non-blocking",
            ),
            PluginStateEntity(
                pluginId = "plg_ansi_prompt",
                name = "Gemstone Prompt Enhancer",
                version = "1.1.0",
                description = "Injects active isolation tier badge and working directory into shell prompts.",
                capabilityScope = "SHELL_PROMPT",
                enabled = true,
                configSummary = "Format: [L{tier}] {cwd}$",
            ),
            PluginStateEntity(
                pluginId = "plg_x11_loopback",
                name = "X11 Loopback Socket Bridge",
                version = "0.9.2",
                description = "Exposes local TCP loopback port 6000 (DISPLAY=:0) for local X11 draw events.",
                capabilityScope = "LOOPBACK_X11",
                enabled = true,
                configSummary = "127.0.0.1:6000 · Framebuffer host",
            ),
            PluginStateEntity(
                pluginId = "plg_vim_syntax",
                name = "Vim Syntax & Gutter Pack",
                version = "1.0.4",
                description = "Adds keyword highlighting for Python, Shell, Kotlin, and Markdown in Vim.",
                capabilityScope = "EDITOR_UI",
                enabled = true,
                configSummary = "Line numbers + auto-indent active",
            ),
            PluginStateEntity(
                pluginId = "plg_saf_automount",
                name = "Persistent SAF Auto-Mounter",
                version = "1.0.0",
                description = "Re-verifies persistent Android SAF volume URI permissions on desktop boot.",
                capabilityScope = "STORAGE_MOUNT",
                enabled = true,
                configSummary = "Boot verification enabled",
            ),
        )
    }
}
