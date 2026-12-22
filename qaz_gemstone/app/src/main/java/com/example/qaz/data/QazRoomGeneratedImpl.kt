package com.example.qaz.`data`

import androidx.room.EntityInsertAdapter
import androidx.room.InvalidationTracker
import androidx.room.RoomDatabase
import androidx.room.RoomOpenDelegate
import androidx.room.coroutines.createFlow
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.execSQL
import kotlin.Boolean
import kotlin.Int
import kotlin.Lazy
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL", "ClassName"])
public class QazDatabase_Impl : QazDatabase() {
  private val _terminalSessionDao: Lazy<TerminalSessionDao> = lazy {
    TerminalSessionDao_Impl(this)
  }

  private val _desktopAppDao: Lazy<DesktopAppDao> = lazy {
    DesktopAppDao_Impl(this)
  }

  private val _desktopFolderDao: Lazy<DesktopFolderDao> = lazy {
    DesktopFolderDao_Impl(this)
  }

  private val _volumeMountDao: Lazy<VolumeMountDao> = lazy {
    VolumeMountDao_Impl(this)
  }

  private val _pluginStateDao: Lazy<PluginStateDao> = lazy {
    PluginStateDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(2,
        "f5697a13ec91e9e00982848e63172fae", "8a6b046be9cdcaad07185f3521f5e567") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `terminal_sessions` (`sessionId` TEXT NOT NULL, `title` TEXT NOT NULL, `tierLevel` INTEGER NOT NULL, `workingDirectory` TEXT NOT NULL, `transcriptTail` TEXT NOT NULL, `commandHistory` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `lastUpdatedMs` INTEGER NOT NULL, PRIMARY KEY(`sessionId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `desktop_apps` (`appId` TEXT NOT NULL, `name` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `category` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `launchTarget` TEXT NOT NULL, `version` TEXT NOT NULL, `sizeKb` INTEGER NOT NULL, `isInstalled` INTEGER NOT NULL, `pinnedToDesktop` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `folderId` TEXT, `pageIndex` INTEGER NOT NULL, `gridX` INTEGER NOT NULL, `gridY` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `isDockPinned` INTEGER NOT NULL, PRIMARY KEY(`appId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `desktop_folders` (`folderId` TEXT NOT NULL, `title` TEXT NOT NULL, `tintFamily` TEXT NOT NULL, `pageIndex` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `gridX` INTEGER NOT NULL, `gridY` INTEGER NOT NULL, `createdAtMs` INTEGER NOT NULL, PRIMARY KEY(`folderId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `volume_mounts` (`mountId` TEXT NOT NULL, `label` TEXT NOT NULL, `targetTier` INTEGER NOT NULL, `sourceType` TEXT NOT NULL, `uriOrPath` TEXT NOT NULL, `readOnly` INTEGER NOT NULL, `autoMount` INTEGER NOT NULL, `createdAtMs` INTEGER NOT NULL, PRIMARY KEY(`mountId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `plugin_states` (`pluginId` TEXT NOT NULL, `name` TEXT NOT NULL, `version` TEXT NOT NULL, `description` TEXT NOT NULL, `capabilityScope` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `configSummary` TEXT NOT NULL, PRIMARY KEY(`pluginId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'f5697a13ec91e9e00982848e63172fae')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `terminal_sessions`")
        connection.execSQL("DROP TABLE IF EXISTS `desktop_apps`")
        connection.execSQL("DROP TABLE IF EXISTS `desktop_folders`")
        connection.execSQL("DROP TABLE IF EXISTS `volume_mounts`")
        connection.execSQL("DROP TABLE IF EXISTS `plugin_states`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection):
          RoomOpenDelegate.ValidationResult {
        val _columnsTerminalSessions: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTerminalSessions.put("sessionId", TableInfo.Column("sessionId", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTerminalSessions.put("title", TableInfo.Column("title", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTerminalSessions.put("tierLevel", TableInfo.Column("tierLevel", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTerminalSessions.put("workingDirectory", TableInfo.Column("workingDirectory",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTerminalSessions.put("transcriptTail", TableInfo.Column("transcriptTail", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTerminalSessions.put("commandHistory", TableInfo.Column("commandHistory", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTerminalSessions.put("isActive", TableInfo.Column("isActive", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTerminalSessions.put("lastUpdatedMs", TableInfo.Column("lastUpdatedMs", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTerminalSessions: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTerminalSessions: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTerminalSessions: TableInfo = TableInfo("terminal_sessions",
            _columnsTerminalSessions, _foreignKeysTerminalSessions, _indicesTerminalSessions)
        val _existingTerminalSessions: TableInfo = read(connection, "terminal_sessions")
        if (!_infoTerminalSessions.equals(_existingTerminalSessions)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |terminal_sessions(com.example.qaz.data.TerminalSessionEntity).
              | Expected:
              |""".trimMargin() + _infoTerminalSessions + """
              |
              | Found:
              |""".trimMargin() + _existingTerminalSessions)
        }
        val _columnsDesktopApps: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDesktopApps.put("appId", TableInfo.Column("appId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("subtitle", TableInfo.Column("subtitle", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("category", TableInfo.Column("category", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("iconKey", TableInfo.Column("iconKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("launchTarget", TableInfo.Column("launchTarget", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("version", TableInfo.Column("version", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("sizeKb", TableInfo.Column("sizeKb", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("isInstalled", TableInfo.Column("isInstalled", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("pinnedToDesktop", TableInfo.Column("pinnedToDesktop", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("sortOrder", TableInfo.Column("sortOrder", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("folderId", TableInfo.Column("folderId", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("gridX", TableInfo.Column("gridX", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("gridY", TableInfo.Column("gridY", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("isFavorite", TableInfo.Column("isFavorite", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopApps.put("isDockPinned", TableInfo.Column("isDockPinned", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDesktopApps: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDesktopApps: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoDesktopApps: TableInfo = TableInfo("desktop_apps", _columnsDesktopApps,
            _foreignKeysDesktopApps, _indicesDesktopApps)
        val _existingDesktopApps: TableInfo = read(connection, "desktop_apps")
        if (!_infoDesktopApps.equals(_existingDesktopApps)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |desktop_apps(com.example.qaz.data.DesktopAppEntity).
              | Expected:
              |""".trimMargin() + _infoDesktopApps + """
              |
              | Found:
              |""".trimMargin() + _existingDesktopApps)
        }
        val _columnsDesktopFolders: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDesktopFolders.put("folderId", TableInfo.Column("folderId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopFolders.put("title", TableInfo.Column("title", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopFolders.put("tintFamily", TableInfo.Column("tintFamily", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopFolders.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopFolders.put("sortOrder", TableInfo.Column("sortOrder", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopFolders.put("gridX", TableInfo.Column("gridX", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopFolders.put("gridY", TableInfo.Column("gridY", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDesktopFolders.put("createdAtMs", TableInfo.Column("createdAtMs", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDesktopFolders: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDesktopFolders: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoDesktopFolders: TableInfo = TableInfo("desktop_folders", _columnsDesktopFolders,
            _foreignKeysDesktopFolders, _indicesDesktopFolders)
        val _existingDesktopFolders: TableInfo = read(connection, "desktop_folders")
        if (!_infoDesktopFolders.equals(_existingDesktopFolders)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |desktop_folders(com.example.qaz.data.DesktopFolderEntity).
              | Expected:
              |""".trimMargin() + _infoDesktopFolders + """
              |
              | Found:
              |""".trimMargin() + _existingDesktopFolders)
        }
        val _columnsVolumeMounts: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsVolumeMounts.put("mountId", TableInfo.Column("mountId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVolumeMounts.put("label", TableInfo.Column("label", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVolumeMounts.put("targetTier", TableInfo.Column("targetTier", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsVolumeMounts.put("sourceType", TableInfo.Column("sourceType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVolumeMounts.put("uriOrPath", TableInfo.Column("uriOrPath", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVolumeMounts.put("readOnly", TableInfo.Column("readOnly", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVolumeMounts.put("autoMount", TableInfo.Column("autoMount", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsVolumeMounts.put("createdAtMs", TableInfo.Column("createdAtMs", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysVolumeMounts: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesVolumeMounts: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoVolumeMounts: TableInfo = TableInfo("volume_mounts", _columnsVolumeMounts,
            _foreignKeysVolumeMounts, _indicesVolumeMounts)
        val _existingVolumeMounts: TableInfo = read(connection, "volume_mounts")
        if (!_infoVolumeMounts.equals(_existingVolumeMounts)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |volume_mounts(com.example.qaz.data.VolumeMountEntity).
              | Expected:
              |""".trimMargin() + _infoVolumeMounts + """
              |
              | Found:
              |""".trimMargin() + _existingVolumeMounts)
        }
        val _columnsPluginStates: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPluginStates.put("pluginId", TableInfo.Column("pluginId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPluginStates.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPluginStates.put("version", TableInfo.Column("version", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPluginStates.put("description", TableInfo.Column("description", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPluginStates.put("capabilityScope", TableInfo.Column("capabilityScope", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPluginStates.put("enabled", TableInfo.Column("enabled", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPluginStates.put("configSummary", TableInfo.Column("configSummary", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPluginStates: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPluginStates: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoPluginStates: TableInfo = TableInfo("plugin_states", _columnsPluginStates,
            _foreignKeysPluginStates, _indicesPluginStates)
        val _existingPluginStates: TableInfo = read(connection, "plugin_states")
        if (!_infoPluginStates.equals(_existingPluginStates)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |plugin_states(com.example.qaz.data.PluginStateEntity).
              | Expected:
              |""".trimMargin() + _infoPluginStates + """
              |
              | Found:
              |""".trimMargin() + _existingPluginStates)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "terminal_sessions",
        "desktop_apps", "desktop_folders", "volume_mounts", "plugin_states")
  }

  public override fun clearAllTables() {
    super.performClear(false, "terminal_sessions", "desktop_apps", "desktop_folders",
        "volume_mounts", "plugin_states")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(TerminalSessionDao::class,
        TerminalSessionDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(DesktopAppDao::class, DesktopAppDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(DesktopFolderDao::class, DesktopFolderDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(VolumeMountDao::class, VolumeMountDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(PluginStateDao::class, PluginStateDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override
      fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun terminalSessionDao(): TerminalSessionDao = _terminalSessionDao.value

  public override fun desktopAppDao(): DesktopAppDao = _desktopAppDao.value

  public override fun desktopFolderDao(): DesktopFolderDao = _desktopFolderDao.value

  public override fun volumeMountDao(): VolumeMountDao = _volumeMountDao.value

  public override fun pluginStateDao(): PluginStateDao = _pluginStateDao.value
}

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL", "ClassName"])
public class DesktopAppDao_Impl(
  __db: RoomDatabase,
) : DesktopAppDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDesktopAppEntity: EntityInsertAdapter<DesktopAppEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfDesktopAppEntity = object : EntityInsertAdapter<DesktopAppEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `desktop_apps` (`appId`,`name`,`subtitle`,`category`,`iconKey`,`launchTarget`,`version`,`sizeKb`,`isInstalled`,`pinnedToDesktop`,`sortOrder`,`folderId`,`pageIndex`,`gridX`,`gridY`,`isFavorite`,`isDockPinned`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DesktopAppEntity) {
        statement.bindText(1, entity.appId)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.subtitle)
        statement.bindText(4, entity.category)
        statement.bindText(5, entity.iconKey)
        statement.bindText(6, entity.launchTarget)
        statement.bindText(7, entity.version)
        statement.bindLong(8, entity.sizeKb.toLong())
        val _tmp: Int = if (entity.isInstalled) 1 else 0
        statement.bindLong(9, _tmp.toLong())
        val _tmp_1: Int = if (entity.pinnedToDesktop) 1 else 0
        statement.bindLong(10, _tmp_1.toLong())
        statement.bindLong(11, entity.sortOrder.toLong())
        val _tmpFolderId: String? = entity.folderId
        if (_tmpFolderId == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpFolderId)
        }
        statement.bindLong(13, entity.pageIndex.toLong())
        statement.bindLong(14, entity.gridX.toLong())
        statement.bindLong(15, entity.gridY.toLong())
        val _tmp_2: Int = if (entity.isFavorite) 1 else 0
        statement.bindLong(16, _tmp_2.toLong())
        val _tmp_3: Int = if (entity.isDockPinned) 1 else 0
        statement.bindLong(17, _tmp_3.toLong())
      }
    }
  }

  public override suspend fun upsertAll(apps: List<DesktopAppEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDesktopAppEntity.insert(_connection, apps)
  }

  public override suspend fun upsert(app: DesktopAppEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfDesktopAppEntity.insert(_connection, app)
  }

  private fun readDesktopApps(_stmt: SQLiteStatement): MutableList<DesktopAppEntity> {
    val _columnIndexOfAppId: Int = getColumnIndexOrThrow(_stmt, "appId")
    val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
    val _columnIndexOfSubtitle: Int = getColumnIndexOrThrow(_stmt, "subtitle")
    val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
    val _columnIndexOfIconKey: Int = getColumnIndexOrThrow(_stmt, "iconKey")
    val _columnIndexOfLaunchTarget: Int = getColumnIndexOrThrow(_stmt, "launchTarget")
    val _columnIndexOfVersion: Int = getColumnIndexOrThrow(_stmt, "version")
    val _columnIndexOfSizeKb: Int = getColumnIndexOrThrow(_stmt, "sizeKb")
    val _columnIndexOfIsInstalled: Int = getColumnIndexOrThrow(_stmt, "isInstalled")
    val _columnIndexOfPinnedToDesktop: Int = getColumnIndexOrThrow(_stmt, "pinnedToDesktop")
    val _columnIndexOfSortOrder: Int = getColumnIndexOrThrow(_stmt, "sortOrder")
    val _columnIndexOfFolderId: Int = getColumnIndexOrThrow(_stmt, "folderId")
    val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
    val _columnIndexOfGridX: Int = getColumnIndexOrThrow(_stmt, "gridX")
    val _columnIndexOfGridY: Int = getColumnIndexOrThrow(_stmt, "gridY")
    val _columnIndexOfIsFavorite: Int = getColumnIndexOrThrow(_stmt, "isFavorite")
    val _columnIndexOfIsDockPinned: Int = getColumnIndexOrThrow(_stmt, "isDockPinned")
    val _result: MutableList<DesktopAppEntity> = mutableListOf()
    while (_stmt.step()) {
      val _tmpFolderId: String? = if (_stmt.isNull(_columnIndexOfFolderId)) null else _stmt.getText(_columnIndexOfFolderId)
      val _item = DesktopAppEntity(
        _stmt.getText(_columnIndexOfAppId),
        _stmt.getText(_columnIndexOfName),
        _stmt.getText(_columnIndexOfSubtitle),
        _stmt.getText(_columnIndexOfCategory),
        _stmt.getText(_columnIndexOfIconKey),
        _stmt.getText(_columnIndexOfLaunchTarget),
        _stmt.getText(_columnIndexOfVersion),
        _stmt.getLong(_columnIndexOfSizeKb).toInt(),
        _stmt.getLong(_columnIndexOfIsInstalled).toInt() != 0,
        _stmt.getLong(_columnIndexOfPinnedToDesktop).toInt() != 0,
        _stmt.getLong(_columnIndexOfSortOrder).toInt(),
        _tmpFolderId,
        _stmt.getLong(_columnIndexOfPageIndex).toInt(),
        _stmt.getLong(_columnIndexOfGridX).toInt(),
        _stmt.getLong(_columnIndexOfGridY).toInt(),
        _stmt.getLong(_columnIndexOfIsFavorite).toInt() != 0,
        _stmt.getLong(_columnIndexOfIsDockPinned).toInt() != 0,
      )
      _result.add(_item)
    }
    return _result
  }

  public override fun observeAll(): Flow<List<DesktopAppEntity>> {
    val _sql: String = "SELECT * FROM desktop_apps ORDER BY sortOrder ASC, name ASC"
    return createFlow(__db, false, arrayOf("desktop_apps")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readDesktopApps(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDesktopIcons(): Flow<List<DesktopAppEntity>> {
    val _sql: String =
        "SELECT * FROM desktop_apps WHERE isInstalled = 1 AND pinnedToDesktop = 1 ORDER BY sortOrder ASC, name ASC"
    return createFlow(__db, false, arrayOf("desktop_apps")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readDesktopApps(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllOnce(): List<DesktopAppEntity> {
    val _sql: String = "SELECT * FROM desktop_apps"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readDesktopApps(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setInstallState(
    appId: String,
    installed: Boolean,
    pinned: Boolean,
  ) {
    val _sql: String =
        "UPDATE desktop_apps SET isInstalled = ?, pinnedToDesktop = ? WHERE appId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindLong(1, (if (installed) 1 else 0).toLong())
        _stmt.bindLong(2, (if (pinned) 1 else 0).toLong())
        _stmt.bindText(3, appId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setFolder(appId: String, folderId: String?) {
    val _sql: String = "UPDATE desktop_apps SET folderId = ? WHERE appId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        if (folderId == null) {
          _stmt.bindNull(1)
        } else {
          _stmt.bindText(1, folderId)
        }
        _stmt.bindText(2, appId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearFolderAssignments(folderId: String) {
    val _sql: String = "UPDATE desktop_apps SET folderId = NULL WHERE folderId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindText(1, folderId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setPageIndex(appId: String, pageIndex: Int) {
    val _sql: String = "UPDATE desktop_apps SET pageIndex = ? WHERE appId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindLong(1, pageIndex.toLong())
        _stmt.bindText(2, appId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setFavorite(appId: String, favorite: Boolean) {
    val _sql: String = "UPDATE desktop_apps SET isFavorite = ? WHERE appId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindLong(1, (if (favorite) 1 else 0).toLong())
        _stmt.bindText(2, appId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setDockPinned(appId: String, dockPinned: Boolean) {
    val _sql: String = "UPDATE desktop_apps SET isDockPinned = ? WHERE appId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindLong(1, (if (dockPinned) 1 else 0).toLong())
        _stmt.bindText(2, appId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(appId: String) {
    val _sql: String = "DELETE FROM desktop_apps WHERE appId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindText(1, appId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL", "ClassName"])
public class DesktopFolderDao_Impl(
  __db: RoomDatabase,
) : DesktopFolderDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDesktopFolderEntity: EntityInsertAdapter<DesktopFolderEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfDesktopFolderEntity = object : EntityInsertAdapter<DesktopFolderEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `desktop_folders` (`folderId`,`title`,`tintFamily`,`pageIndex`,`sortOrder`,`gridX`,`gridY`,`createdAtMs`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DesktopFolderEntity) {
        statement.bindText(1, entity.folderId)
        statement.bindText(2, entity.title)
        statement.bindText(3, entity.tintFamily)
        statement.bindLong(4, entity.pageIndex.toLong())
        statement.bindLong(5, entity.sortOrder.toLong())
        statement.bindLong(6, entity.gridX.toLong())
        statement.bindLong(7, entity.gridY.toLong())
        statement.bindLong(8, entity.createdAtMs)
      }
    }
  }

  public override suspend fun upsert(folder: DesktopFolderEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfDesktopFolderEntity.insert(_connection, folder)
  }

  public override suspend fun upsertAll(folders: List<DesktopFolderEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDesktopFolderEntity.insert(_connection, folders)
  }

  private fun readFolders(_stmt: SQLiteStatement): MutableList<DesktopFolderEntity> {
    val _columnIndexOfFolderId: Int = getColumnIndexOrThrow(_stmt, "folderId")
    val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
    val _columnIndexOfTintFamily: Int = getColumnIndexOrThrow(_stmt, "tintFamily")
    val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
    val _columnIndexOfSortOrder: Int = getColumnIndexOrThrow(_stmt, "sortOrder")
    val _columnIndexOfGridX: Int = getColumnIndexOrThrow(_stmt, "gridX")
    val _columnIndexOfGridY: Int = getColumnIndexOrThrow(_stmt, "gridY")
    val _columnIndexOfCreatedAtMs: Int = getColumnIndexOrThrow(_stmt, "createdAtMs")
    val _result: MutableList<DesktopFolderEntity> = mutableListOf()
    while (_stmt.step()) {
      _result.add(
        DesktopFolderEntity(
          _stmt.getText(_columnIndexOfFolderId),
          _stmt.getText(_columnIndexOfTitle),
          _stmt.getText(_columnIndexOfTintFamily),
          _stmt.getLong(_columnIndexOfPageIndex).toInt(),
          _stmt.getLong(_columnIndexOfSortOrder).toInt(),
          _stmt.getLong(_columnIndexOfGridX).toInt(),
          _stmt.getLong(_columnIndexOfGridY).toInt(),
          _stmt.getLong(_columnIndexOfCreatedAtMs),
        )
      )
    }
    return _result
  }

  public override fun observeAll(): Flow<List<DesktopFolderEntity>> {
    val _sql: String =
        "SELECT * FROM desktop_folders ORDER BY pageIndex ASC, sortOrder ASC, title ASC"
    return createFlow(__db, false, arrayOf("desktop_folders")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readFolders(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllOnce(): List<DesktopFolderEntity> {
    val _sql: String =
        "SELECT * FROM desktop_folders ORDER BY pageIndex ASC, sortOrder ASC, title ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readFolders(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(folderId: String) {
    val _sql: String = "DELETE FROM desktop_folders WHERE folderId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindText(1, folderId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAll() {
    val _sql: String = "DELETE FROM desktop_folders"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL", "ClassName"])
public class PluginStateDao_Impl(
  __db: RoomDatabase,
) : PluginStateDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfPluginStateEntity: EntityInsertAdapter<PluginStateEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfPluginStateEntity = object : EntityInsertAdapter<PluginStateEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `plugin_states` (`pluginId`,`name`,`version`,`description`,`capabilityScope`,`enabled`,`configSummary`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PluginStateEntity) {
        statement.bindText(1, entity.pluginId)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.version)
        statement.bindText(4, entity.description)
        statement.bindText(5, entity.capabilityScope)
        statement.bindLong(6, (if (entity.enabled) 1 else 0).toLong())
        statement.bindText(7, entity.configSummary)
      }
    }
  }

  public override suspend fun upsertAll(plugins: List<PluginStateEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPluginStateEntity.insert(_connection, plugins)
  }

  private fun readPlugins(_stmt: SQLiteStatement): MutableList<PluginStateEntity> {
    val _columnIndexOfPluginId: Int = getColumnIndexOrThrow(_stmt, "pluginId")
    val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
    val _columnIndexOfVersion: Int = getColumnIndexOrThrow(_stmt, "version")
    val _columnIndexOfDescription: Int = getColumnIndexOrThrow(_stmt, "description")
    val _columnIndexOfCapabilityScope: Int = getColumnIndexOrThrow(_stmt, "capabilityScope")
    val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
    val _columnIndexOfConfigSummary: Int = getColumnIndexOrThrow(_stmt, "configSummary")
    val _result: MutableList<PluginStateEntity> = mutableListOf()
    while (_stmt.step()) {
      _result.add(
        PluginStateEntity(
          _stmt.getText(_columnIndexOfPluginId),
          _stmt.getText(_columnIndexOfName),
          _stmt.getText(_columnIndexOfVersion),
          _stmt.getText(_columnIndexOfDescription),
          _stmt.getText(_columnIndexOfCapabilityScope),
          _stmt.getLong(_columnIndexOfEnabled).toInt() != 0,
          _stmt.getText(_columnIndexOfConfigSummary),
        )
      )
    }
    return _result
  }

  public override fun observeAll(): Flow<List<PluginStateEntity>> {
    val _sql: String = "SELECT * FROM plugin_states ORDER BY name ASC"
    return createFlow(__db, false, arrayOf("plugin_states")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readPlugins(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllOnce(): List<PluginStateEntity> {
    val _sql: String = "SELECT * FROM plugin_states"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readPlugins(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setEnabled(pluginId: String, enabled: Boolean) {
    val _sql: String = "UPDATE plugin_states SET enabled = ? WHERE pluginId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindLong(1, (if (enabled) 1 else 0).toLong())
        _stmt.bindText(2, pluginId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL", "ClassName"])
public class TerminalSessionDao_Impl(
  __db: RoomDatabase,
) : TerminalSessionDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfTerminalSessionEntity: EntityInsertAdapter<TerminalSessionEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfTerminalSessionEntity = object :
        EntityInsertAdapter<TerminalSessionEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `terminal_sessions` (`sessionId`,`title`,`tierLevel`,`workingDirectory`,`transcriptTail`,`commandHistory`,`isActive`,`lastUpdatedMs`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TerminalSessionEntity) {
        statement.bindText(1, entity.sessionId)
        statement.bindText(2, entity.title)
        statement.bindLong(3, entity.tierLevel.toLong())
        statement.bindText(4, entity.workingDirectory)
        statement.bindText(5, entity.transcriptTail)
        statement.bindText(6, entity.commandHistory)
        statement.bindLong(7, (if (entity.isActive) 1 else 0).toLong())
        statement.bindLong(8, entity.lastUpdatedMs)
      }
    }
  }

  public override suspend fun upsert(session: TerminalSessionEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfTerminalSessionEntity.insert(_connection, session)
  }

  public override suspend fun upsertAll(sessions: List<TerminalSessionEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfTerminalSessionEntity.insert(_connection, sessions)
  }

  private fun readSessions(_stmt: SQLiteStatement): MutableList<TerminalSessionEntity> {
    val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
    val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
    val _columnIndexOfTierLevel: Int = getColumnIndexOrThrow(_stmt, "tierLevel")
    val _columnIndexOfWorkingDirectory: Int = getColumnIndexOrThrow(_stmt, "workingDirectory")
    val _columnIndexOfTranscriptTail: Int = getColumnIndexOrThrow(_stmt, "transcriptTail")
    val _columnIndexOfCommandHistory: Int = getColumnIndexOrThrow(_stmt, "commandHistory")
    val _columnIndexOfIsActive: Int = getColumnIndexOrThrow(_stmt, "isActive")
    val _columnIndexOfLastUpdatedMs: Int = getColumnIndexOrThrow(_stmt, "lastUpdatedMs")
    val _result: MutableList<TerminalSessionEntity> = mutableListOf()
    while (_stmt.step()) {
      _result.add(
        TerminalSessionEntity(
          _stmt.getText(_columnIndexOfSessionId),
          _stmt.getText(_columnIndexOfTitle),
          _stmt.getLong(_columnIndexOfTierLevel).toInt(),
          _stmt.getText(_columnIndexOfWorkingDirectory),
          _stmt.getText(_columnIndexOfTranscriptTail),
          _stmt.getText(_columnIndexOfCommandHistory),
          _stmt.getLong(_columnIndexOfIsActive).toInt() != 0,
          _stmt.getLong(_columnIndexOfLastUpdatedMs),
        )
      )
    }
    return _result
  }

  public override fun observeAll(): Flow<List<TerminalSessionEntity>> {
    val _sql: String = "SELECT * FROM terminal_sessions ORDER BY lastUpdatedMs DESC"
    return createFlow(__db, false, arrayOf("terminal_sessions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readSessions(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllOnce(): List<TerminalSessionEntity> {
    val _sql: String = "SELECT * FROM terminal_sessions ORDER BY lastUpdatedMs DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readSessions(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setActiveSession(activeId: String) {
    val _sql: String =
        "UPDATE terminal_sessions SET isActive = CASE WHEN sessionId = ? THEN 1 ELSE 0 END"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindText(1, activeId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: String) {
    val _sql: String = "DELETE FROM terminal_sessions WHERE sessionId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindText(1, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL", "ClassName"])
public class VolumeMountDao_Impl(
  __db: RoomDatabase,
) : VolumeMountDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfVolumeMountEntity: EntityInsertAdapter<VolumeMountEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfVolumeMountEntity = object : EntityInsertAdapter<VolumeMountEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `volume_mounts` (`mountId`,`label`,`targetTier`,`sourceType`,`uriOrPath`,`readOnly`,`autoMount`,`createdAtMs`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: VolumeMountEntity) {
        statement.bindText(1, entity.mountId)
        statement.bindText(2, entity.label)
        statement.bindLong(3, entity.targetTier.toLong())
        statement.bindText(4, entity.sourceType)
        statement.bindText(5, entity.uriOrPath)
        statement.bindLong(6, (if (entity.readOnly) 1 else 0).toLong())
        statement.bindLong(7, (if (entity.autoMount) 1 else 0).toLong())
        statement.bindLong(8, entity.createdAtMs)
      }
    }
  }

  public override suspend fun upsert(mount: VolumeMountEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfVolumeMountEntity.insert(_connection, mount)
  }

  private fun readMounts(_stmt: SQLiteStatement): MutableList<VolumeMountEntity> {
    val _columnIndexOfMountId: Int = getColumnIndexOrThrow(_stmt, "mountId")
    val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
    val _columnIndexOfTargetTier: Int = getColumnIndexOrThrow(_stmt, "targetTier")
    val _columnIndexOfSourceType: Int = getColumnIndexOrThrow(_stmt, "sourceType")
    val _columnIndexOfUriOrPath: Int = getColumnIndexOrThrow(_stmt, "uriOrPath")
    val _columnIndexOfReadOnly: Int = getColumnIndexOrThrow(_stmt, "readOnly")
    val _columnIndexOfAutoMount: Int = getColumnIndexOrThrow(_stmt, "autoMount")
    val _columnIndexOfCreatedAtMs: Int = getColumnIndexOrThrow(_stmt, "createdAtMs")
    val _result: MutableList<VolumeMountEntity> = mutableListOf()
    while (_stmt.step()) {
      _result.add(
        VolumeMountEntity(
          _stmt.getText(_columnIndexOfMountId),
          _stmt.getText(_columnIndexOfLabel),
          _stmt.getLong(_columnIndexOfTargetTier).toInt(),
          _stmt.getText(_columnIndexOfSourceType),
          _stmt.getText(_columnIndexOfUriOrPath),
          _stmt.getLong(_columnIndexOfReadOnly).toInt() != 0,
          _stmt.getLong(_columnIndexOfAutoMount).toInt() != 0,
          _stmt.getLong(_columnIndexOfCreatedAtMs),
        )
      )
    }
    return _result
  }

  public override fun observeAll(): Flow<List<VolumeMountEntity>> {
    val _sql: String = "SELECT * FROM volume_mounts ORDER BY createdAtMs ASC"
    return createFlow(__db, false, arrayOf("volume_mounts")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readMounts(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllOnce(): List<VolumeMountEntity> {
    val _sql: String = "SELECT * FROM volume_mounts"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        readMounts(_stmt)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(mountId: String) {
    val _sql: String = "DELETE FROM volume_mounts WHERE mountId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.bindText(1, mountId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
