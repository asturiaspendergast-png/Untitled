package com.example.qaz.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "terminal_sessions")
data class TerminalSessionEntity(
    @PrimaryKey val sessionId: String,
    val title: String,
    val tierLevel: Int,
    val workingDirectory: String,
    val transcriptTail: String,
    val commandHistory: String,
    val isActive: Boolean,
    val lastUpdatedMs: Long,
)

@Entity(tableName = "desktop_apps")
data class DesktopAppEntity(
    @PrimaryKey val appId: String,
    val name: String,
    val subtitle: String,
    val category: String,
    val iconKey: String,
    val launchTarget: String,
    val version: String,
    val sizeKb: Int,
    val isInstalled: Boolean,
    val pinnedToDesktop: Boolean,
    val sortOrder: Int,
    val folderId: String? = null,
    val pageIndex: Int = 0,
    val gridX: Int = -1,
    val gridY: Int = -1,
    val isFavorite: Boolean = false,
    val isDockPinned: Boolean = false,
)

@Entity(tableName = "desktop_folders")
data class DesktopFolderEntity(
    @PrimaryKey val folderId: String,
    val title: String,
    val tintFamily: String = "HOLO_PRISM",
    val pageIndex: Int = 0,
    val sortOrder: Int = 0,
    val gridX: Int = -1,
    val gridY: Int = -1,
    val createdAtMs: Long = 0L,
)

@Entity(tableName = "volume_mounts")
data class VolumeMountEntity(
    @PrimaryKey val mountId: String,
    val label: String,
    val targetTier: Int,
    val sourceType: String,
    val uriOrPath: String,
    val readOnly: Boolean,
    val autoMount: Boolean,
    val createdAtMs: Long,
)

@Entity(tableName = "plugin_states")
data class PluginStateEntity(
    @PrimaryKey val pluginId: String,
    val name: String,
    val version: String,
    val description: String,
    val capabilityScope: String,
    val enabled: Boolean,
    val configSummary: String,
)

@Dao
interface TerminalSessionDao {
    @Query("SELECT * FROM terminal_sessions ORDER BY lastUpdatedMs DESC")
    fun observeAll(): Flow<List<TerminalSessionEntity>>

    @Query("SELECT * FROM terminal_sessions ORDER BY lastUpdatedMs DESC")
    suspend fun getAllOnce(): List<TerminalSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: TerminalSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<TerminalSessionEntity>)

    @Query("UPDATE terminal_sessions SET isActive = CASE WHEN sessionId = :activeId THEN 1 ELSE 0 END")
    suspend fun setActiveSession(activeId: String)

    @Query("DELETE FROM terminal_sessions WHERE sessionId = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DesktopAppDao {
    @Query("SELECT * FROM desktop_apps ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<DesktopAppEntity>>

    @Query("SELECT * FROM desktop_apps WHERE isInstalled = 1 AND pinnedToDesktop = 1 ORDER BY sortOrder ASC, name ASC")
    fun observeDesktopIcons(): Flow<List<DesktopAppEntity>>

    @Query("SELECT * FROM desktop_apps")
    suspend fun getAllOnce(): List<DesktopAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<DesktopAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: DesktopAppEntity)

    @Query("UPDATE desktop_apps SET isInstalled = :installed, pinnedToDesktop = :pinned WHERE appId = :appId")
    suspend fun setInstallState(appId: String, installed: Boolean, pinned: Boolean)

    @Query("UPDATE desktop_apps SET folderId = :folderId WHERE appId = :appId")
    suspend fun setFolder(appId: String, folderId: String?)

    @Query("UPDATE desktop_apps SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderAssignments(folderId: String)

    @Query("UPDATE desktop_apps SET pageIndex = :pageIndex WHERE appId = :appId")
    suspend fun setPageIndex(appId: String, pageIndex: Int)

    @Query("UPDATE desktop_apps SET isFavorite = :favorite WHERE appId = :appId")
    suspend fun setFavorite(appId: String, favorite: Boolean)

    @Query("UPDATE desktop_apps SET isDockPinned = :dockPinned WHERE appId = :appId")
    suspend fun setDockPinned(appId: String, dockPinned: Boolean)

    @Query("DELETE FROM desktop_apps WHERE appId = :appId")
    suspend fun deleteById(appId: String)
}

@Dao
interface DesktopFolderDao {
    @Query("SELECT * FROM desktop_folders ORDER BY pageIndex ASC, sortOrder ASC, title ASC")
    fun observeAll(): Flow<List<DesktopFolderEntity>>

    @Query("SELECT * FROM desktop_folders ORDER BY pageIndex ASC, sortOrder ASC, title ASC")
    suspend fun getAllOnce(): List<DesktopFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: DesktopFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(folders: List<DesktopFolderEntity>)

    @Query("DELETE FROM desktop_folders WHERE folderId = :folderId")
    suspend fun deleteById(folderId: String)

    @Query("DELETE FROM desktop_folders")
    suspend fun deleteAll()
}

@Dao
interface VolumeMountDao {
    @Query("SELECT * FROM volume_mounts ORDER BY createdAtMs ASC")
    fun observeAll(): Flow<List<VolumeMountEntity>>

    @Query("SELECT * FROM volume_mounts")
    suspend fun getAllOnce(): List<VolumeMountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mount: VolumeMountEntity)

    @Query("DELETE FROM volume_mounts WHERE mountId = :mountId")
    suspend fun deleteById(mountId: String)
}

@Dao
interface PluginStateDao {
    @Query("SELECT * FROM plugin_states ORDER BY name ASC")
    fun observeAll(): Flow<List<PluginStateEntity>>

    @Query("SELECT * FROM plugin_states")
    suspend fun getAllOnce(): List<PluginStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(plugins: List<PluginStateEntity>)

    @Query("UPDATE plugin_states SET enabled = :enabled WHERE pluginId = :pluginId")
    suspend fun setEnabled(pluginId: String, enabled: Boolean)
}
