package com.example.qaz.core

import android.content.Context
import com.example.BuildConfig
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.data.PluginStateEntity
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.MirrorSourceFile
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class SnapshotRestorePreview(
    val valid: Boolean,
    val formatVersion: String,
    val appVersion: String,
    val roomSchemaVersion: Int,
    val createdAtMs: Long,
    val appRecordCount: Int,
    val folderRecordCount: Int,
    val pluginRecordCount: Int,
    val workspaceFilePaths: List<String>,
    val expectedFileCount: Int,
    val verifiedHashCount: Int,
    val errors: List<String>,
)

data class SnapshotRestoreSummary(
    val appsRestored: Int,
    val foldersRestored: Int,
    val pluginsRestored: Int,
    val workspaceFilesRestored: Int,
    val workspaceFilesSkippedExisting: Int,
    val preferencesRestored: Boolean,
)

enum class MirrorIntegrityState(val label: String) {
    UNCHANGED("Baseline Match"),
    MODIFIED("Modified in Tier 3"),
    MISSING_WORKCOPY("Baseline Default"),
}

data class MirrorIntegrityItem(
    val path: String,
    val language: String,
    val baselineSha256: String,
    val workingSha256: String,
    val state: MirrorIntegrityState,
)

data class MirrorSearchMatch(
    val file: MirrorSourceFile,
    val matchedInPath: Boolean,
    val lineNumber: Int?,
    val snippet: String,
)

data class ProjectIntegrityReport(
    val totalFiles: Int,
    val modifiedCount: Int,
    val unchangedCount: Int,
    val modifiesInstalledApk: Boolean,
    val items: List<MirrorIntegrityItem>,
)

/**
 * Phase 8 Portable Workspace Snapshot Backup/Restore Engine & Expanded Project Mirror Engine.
 * - Workspace Snapshots (.zip) bundle Room metadata, preferences, and Tier 2/3/4 files with SHA-256
 *   verification, schema-version guard, duplicate-path rejection, and pre-restore dry-run preview.
 * - Project Mirror enforces strict read-only APK immutability (edits stay in Tier 3 working copies;
 *   external Gradle build is always required to compile a new APK).
 */
object QazWorkspaceSnapshotAndMirrorEngine {

    const val SNAPSHOT_FORMAT = "qaz-workspace-snapshot-v1"
    const val APK_IMMUTABILITY_NOTICE =
        "Installed APK bytecode is immutable — editing here NEVER alters installed APK. Edits live in Tier 3 mirror_work and require an external Gradle build to produce a new APK."

    val EXTRA_MIRROR_FILES: List<MirrorSourceFile> = listOf(
        MirrorSourceFile(
            path = "settings.gradle.kts",
            language = "Gradle",
            baselineContent = """
                pluginManagement {
                    repositories {
                        google()
                        mavenCentral()
                        gradlePluginPortal()
                    }
                }
                rootProject.name = "QAZ Gemstone"
                include(":app")
            """.trimIndent(),
        ),
        MirrorSourceFile(
            path = "docs/README_MIRROR.md",
            language = "Markdown",
            baselineContent = """
                # QAZ Gemstone Project Mirror

                - Baseline files are read-only representations of installed APK sources.
                - Working edits are persisted inside Tier 3 (`tier3-dev-workflow/mirror_work`).
                - Export `.qazpatch.json` or a full Mirror `.zip` archive to apply in an external Android build.
            """.trimIndent(),
        ),
        MirrorSourceFile(
            path = "app/src/main/cpp/qaz_runtime_bridge.cpp",
            language = "C++",
            baselineContent = """
                // Read-only mirror reference for native GGUF inference bridge contract.
                #include <cstdint>
                namespace qaz::native {
                    struct RuntimeCaps {
                        int32_t maxThreads = 4;
                        int32_t contextTokens = 2048;
                        bool dynamicCodeLoadingAllowed = false;
                    };
                }
            """.trimIndent(),
        ),
    )

    fun allMirrorFiles(): List<MirrorSourceFile> =
        QazLanguageAndWorkbenchEngine.BASELINE_MIRROR_FILES + EXTRA_MIRROR_FILES

    fun sha256Text(text: String): String = sha256Bytes(text.toByteArray(Charsets.UTF_8))

    fun sha256Bytes(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    // --- Portable Workspace Snapshot Backup & Restore (372-375, 399-400) ---

    suspend fun createWorkspaceSnapshot(
        context: Context,
        db: QazDatabase,
        prefs: QazUserPreferences,
        includeWorkspaceFiles: Boolean = true,
        outputFile: File? = null,
    ): Result<File> = runCatching {
        val backupsDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "backups").apply {
            mkdirs()
        }
        val stamp = System.currentTimeMillis()
        val destZip = outputFile ?: File(backupsDir, "qaz_workspace_snapshot_$stamp.zip")
        destZip.parentFile?.mkdirs()

        val apps = db.desktopAppDao().getAllOnce()
        val folders = db.desktopFolderDao().getAllOnce()
        val plugins = db.pluginStateDao().getAllOnce()
        val mounts = db.volumeMountDao().getAllOnce()

        val roomJson = JSONObject().apply {
            put("schemaVersion", QazDatabase.SCHEMA_VERSION)
            put("desktop_apps", JSONArray().apply {
                apps.forEach { a ->
                    put(
                        JSONObject().apply {
                            put("appId", a.appId)
                            put("name", a.name)
                            put("subtitle", a.subtitle)
                            put("category", a.category)
                            put("iconKey", a.iconKey)
                            put("launchTarget", a.launchTarget)
                            put("version", a.version)
                            put("sizeKb", a.sizeKb)
                            put("isInstalled", a.isInstalled)
                            put("pinnedToDesktop", a.pinnedToDesktop)
                            put("sortOrder", a.sortOrder)
                            put("folderId", a.folderId ?: JSONObject.NULL)
                            put("pageIndex", a.pageIndex)
                            put("gridX", a.gridX)
                            put("gridY", a.gridY)
                            put("isFavorite", a.isFavorite)
                            put("isDockPinned", a.isDockPinned)
                        }
                    )
                }
            })
            put("desktop_folders", JSONArray().apply {
                folders.forEach { f ->
                    put(
                        JSONObject().apply {
                            put("folderId", f.folderId)
                            put("title", f.title)
                            put("tintFamily", f.tintFamily)
                            put("pageIndex", f.pageIndex)
                            put("sortOrder", f.sortOrder)
                            put("gridX", f.gridX)
                            put("gridY", f.gridY)
                            put("createdAtMs", f.createdAtMs)
                        }
                    )
                }
            })
            put("plugin_states", JSONArray().apply {
                plugins.forEach { p ->
                    put(
                        JSONObject().apply {
                            put("pluginId", p.pluginId)
                            put("name", p.name)
                            put("description", p.description)
                            put("version", p.version)
                            put("capabilityScope", p.capabilityScope)
                            put("enabled", p.enabled)
                            put("configSummary", p.configSummary)
                        }
                    )
                }
            })
            put("volume_mounts_meta", JSONArray().apply {
                mounts.forEach { m ->
                    put(
                        JSONObject().apply {
                            put("mountId", m.mountId)
                            put("label", m.label)
                            put("targetTier", m.targetTier)
                            put("readOnly", m.readOnly)
                        }
                    )
                }
            })
        }

        val prefsJson = JSONObject().apply {
            put("wallpaperFamily", prefs.wallpaperFamily)
            put("activeThemePackId", prefs.activeThemePackId)
            put("glassMaterialPreset", prefs.glassMaterialPreset)
            put("glassContrastMode", prefs.glassContrastMode)
            put("desktopIconDensity", prefs.desktopIconDensity)
            put("desktopIconSizeDp", prefs.desktopIconSizeDp)
            put("cleanDesktopMode", prefs.cleanDesktopMode)
            put("hideDesktopSubtitles", prefs.hideDesktopSubtitles)
            put("terminalFontSizeSp", prefs.terminalFontSizeSp)
            put("terminalColorTheme", prefs.terminalColorTheme)
            put("terminalSplitLayout", prefs.terminalSplitLayout)
            put("audioEnabled", prefs.audioEnabled)
            put("audioVolume", prefs.audioVolume.toDouble())
            put("quietModeEnabled", prefs.quietModeEnabled)
            put("reducedMotionEnabled", prefs.reducedMotionEnabled)
            put("hiddenAppIdsCsv", prefs.hiddenAppIdsCsv)
            put("powerProfile", prefs.powerProfile)
            put("operatorProfile", prefs.operatorProfile)
        }

        val payloadEntries = linkedMapOf<String, ByteArray>()
        payloadEntries["room_export.json"] = roomJson.toString(2).toByteArray(Charsets.UTF_8)
        payloadEntries["preferences_export.json"] = prefsJson.toString(2).toByteArray(Charsets.UTF_8)

        if (includeWorkspaceFiles) {
            listOf(
                IsolationTier.TIER_2_TERMINAL_SHELL,
                IsolationTier.TIER_3_DEV_WORKFLOW,
                IsolationTier.TIER_4_PYTHON_STORAGE,
            ).forEach { tier ->
                val tierRoot = QazTerminalHome.tierDir(context, tier)
                if (tierRoot.isDirectory) {
                    collectWorkspaceFiles(tierRoot, tierRoot, tier, payloadEntries)
                }
            }
        }

        val hashesObj = JSONObject()
        payloadEntries.forEach { (path, bytes) ->
            hashesObj.put(path, sha256Bytes(bytes))
        }

        val manifestJson = JSONObject().apply {
            put("format", SNAPSHOT_FORMAT)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("roomSchemaVersion", QazDatabase.SCHEMA_VERSION)
            put("createdAtMs", stamp)
            put("fileCount", payloadEntries.size)
            put("appCount", apps.size)
            put("folderCount", folders.size)
            put("pluginCount", plugins.size)
            put("sha256", hashesObj)
        }

        val temp = File(destZip.parentFile, ".${destZip.name}.tmp_${System.nanoTime()}")
        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(temp))).use { zos ->
                fun putBytes(path: String, data: ByteArray) {
                    zos.putNextEntry(ZipEntry(path))
                    zos.write(data)
                    zos.closeEntry()
                }
                putBytes("snapshot_manifest.json", manifestJson.toString(2).toByteArray(Charsets.UTF_8))
                payloadEntries.forEach { (path, data) -> putBytes(path, data) }
            }
            if (destZip.exists()) destZip.delete()
            if (!temp.renameTo(destZip)) {
                temp.copyTo(destZip, overwrite = true)
                temp.delete()
            }
            QazFileOperationsEngine.recordOperationHistory(
                context,
                FileOperationHistoryEntry(
                    operation = "SNAPSHOT_BACKUP",
                    summary = "Exported workspace snapshot (${payloadEntries.size} entries)",
                    sourceBoundary = "QAZ Room + Prefs + L2/L3/L4",
                    destBoundary = "L4/backups/${destZip.name}",
                ),
            )
            destZip
        } catch (t: Throwable) {
            temp.delete()
            throw t
        }
    }

    private fun collectWorkspaceFiles(
        root: File,
        current: File,
        tier: IsolationTier,
        out: MutableMap<String, ByteArray>,
    ) {
        val children = current.listFiles()?.sortedBy { it.name } ?: return
        for (child in children) {
            if (out.size >= 180) return
            if (child.name == ".qaz_trash" || child.name == "backups" || child.name.endsWith(".gguf")) continue
            if (child.isDirectory) {
                collectWorkspaceFiles(root, child, tier, out)
            } else if (child.isFile && child.length() <= 2L * 1024L * 1024L) {
                val rel = child.relativeTo(root).path.replace('\\', '/')
                val entryPath = "workspace/tier${tier.level}/$rel"
                if (QazFileOperationsEngine.isSafeArchiveEntryPath(entryPath)) {
                    out[entryPath] = child.readBytes()
                }
            }
        }
    }

    fun preflightWorkspaceSnapshot(zipFile: File): SnapshotRestorePreview {
        val archiveCheck = QazFileOperationsEngine.preflightZipArchive(zipFile)
        val errors = archiveCheck.errors.toMutableList()
        if (!zipFile.isFile) {
            return SnapshotRestorePreview(
                valid = false,
                formatVersion = "unknown",
                appVersion = "unknown",
                roomSchemaVersion = 0,
                createdAtMs = 0L,
                appRecordCount = 0,
                folderRecordCount = 0,
                pluginRecordCount = 0,
                workspaceFilePaths = emptyList(),
                expectedFileCount = 0,
                verifiedHashCount = 0,
                errors = errors.ifEmpty { listOf("Snapshot archive missing.") },
            )
        }

        val entries = linkedMapOf<String, ByteArray>()
        runCatching {
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory && QazFileOperationsEngine.isSafeArchiveEntryPath(entry.name)) {
                        entries[entry.name] = zis.readBytes()
                    }
                    zis.closeEntry()
                }
            }
        }.onFailure { errors += "Failed reading snapshot zip: ${it.message}" }

        val manifestBytes = entries["snapshot_manifest.json"]
        if (manifestBytes == null) {
            errors += "Missing snapshot_manifest.json."
            return SnapshotRestorePreview(
                valid = false,
                formatVersion = "missing",
                appVersion = "unknown",
                roomSchemaVersion = 0,
                createdAtMs = 0L,
                appRecordCount = 0,
                folderRecordCount = 0,
                pluginRecordCount = 0,
                workspaceFilePaths = emptyList(),
                expectedFileCount = 0,
                verifiedHashCount = 0,
                errors = errors,
            )
        }

        var format = ""
        var appVer = ""
        var schemaVer = 0
        var createdAt = 0L
        var expectedCount = 0
        var verifiedHashes = 0
        var appCount = 0
        var folderCount = 0
        var pluginCount = 0

        runCatching {
            val m = JSONObject(String(manifestBytes, Charsets.UTF_8))
            format = m.optString("format", "")
            appVer = m.optString("appVersion", "unknown")
            schemaVer = m.optInt("roomSchemaVersion", 0)
            createdAt = m.optLong("createdAtMs", 0L)
            expectedCount = m.optInt("fileCount", 0)
            appCount = m.optInt("appCount", 0)
            folderCount = m.optInt("folderCount", 0)
            pluginCount = m.optInt("pluginCount", 0)

            if (format != SNAPSHOT_FORMAT) {
                errors += "Unsupported snapshot format: '$format' (expected '$SNAPSHOT_FORMAT')."
            }
            if (schemaVer <= 0 || schemaVer > QazDatabase.SCHEMA_VERSION) {
                errors += "Incompatible Room schema version $schemaVer (app supports <= ${QazDatabase.SCHEMA_VERSION})."
            }
            val actualPayloadCount = entries.keys.count { it != "snapshot_manifest.json" }
            if (expectedCount != actualPayloadCount) {
                errors += "Expected $expectedCount payload file(s), found $actualPayloadCount."
            }
            val hashObj = m.optJSONObject("sha256")
            if (hashObj == null) {
                errors += "Manifest missing sha256 verification table."
            } else {
                val keys = hashObj.keys()
                while (keys.hasNext()) {
                    val path = keys.next()
                    val expectedHash = hashObj.optString(path, "")
                    val actualBytes = entries[path]
                    if (actualBytes == null) {
                        errors += "Missing payload entry referenced in manifest: $path"
                    } else if (sha256Bytes(actualBytes) != expectedHash) {
                        errors += "SHA-256 mismatch for $path (file corrupted or modified)."
                    } else {
                        verifiedHashes++
                    }
                }
            }
        }.onFailure { errors += "Invalid snapshot_manifest.json: ${it.message}" }

        val workspacePaths = entries.keys.filter { it.startsWith("workspace/") }.sorted()

        return SnapshotRestorePreview(
            valid = errors.isEmpty(),
            formatVersion = format,
            appVersion = appVer,
            roomSchemaVersion = schemaVer,
            createdAtMs = createdAt,
            appRecordCount = appCount,
            folderRecordCount = folderCount,
            pluginRecordCount = pluginCount,
            workspaceFilePaths = workspacePaths,
            expectedFileCount = expectedCount,
            verifiedHashCount = verifiedHashes,
            errors = errors,
        )
    }

    suspend fun restoreWorkspaceSnapshot(
        context: Context,
        db: QazDatabase,
        prefsRepo: QazPreferencesRepository,
        zipFile: File,
        overwriteExistingFiles: Boolean = false,
    ): Result<SnapshotRestoreSummary> = runCatching {
        val preview = preflightWorkspaceSnapshot(zipFile)
        require(preview.valid) { preview.errors.joinToString("; ") }

        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory && QazFileOperationsEngine.isSafeArchiveEntryPath(entry.name)) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
            }
        }

        var appsRestored = 0
        var foldersRestored = 0
        var pluginsRestored = 0
        entries["room_export.json"]?.let { bytes ->
            val room = JSONObject(String(bytes, Charsets.UTF_8))
            val foldersArr = room.optJSONArray("desktop_folders") ?: JSONArray()
            val folders = buildList {
                for (i in 0 until foldersArr.length()) {
                    val o = foldersArr.getJSONObject(i)
                    add(
                        DesktopFolderEntity(
                            folderId = o.getString("folderId"),
                            title = o.getString("title"),
                            tintFamily = o.optString("tintFamily", "HOLO_PRISM"),
                            pageIndex = o.optInt("pageIndex", 0),
                            sortOrder = o.optInt("sortOrder", 0),
                            gridX = o.optInt("gridX", -1),
                            gridY = o.optInt("gridY", -1),
                            createdAtMs = o.optLong("createdAtMs", 0L),
                        )
                    )
                }
            }
            if (folders.isNotEmpty()) {
                db.desktopFolderDao().deleteAll()
                db.desktopFolderDao().upsertAll(folders)
                foldersRestored = folders.size
            }

            val appsArr = room.optJSONArray("desktop_apps") ?: JSONArray()
            val apps = buildList {
                for (i in 0 until appsArr.length()) {
                    val o = appsArr.getJSONObject(i)
                    val fid = if (o.isNull("folderId")) null else o.optString("folderId").takeIf { it.isNotBlank() }
                    add(
                        DesktopAppEntity(
                            appId = o.getString("appId"),
                            name = o.getString("name"),
                            subtitle = o.optString("subtitle", ""),
                            category = o.getString("category"),
                            iconKey = o.getString("iconKey"),
                            launchTarget = o.getString("launchTarget"),
                            version = o.optString("version", "1.0"),
                            sizeKb = o.optInt("sizeKb", 64),
                            isInstalled = o.optBoolean("isInstalled", true),
                            pinnedToDesktop = o.optBoolean("pinnedToDesktop", false),
                            sortOrder = o.optInt("sortOrder", 50),
                            folderId = fid,
                            pageIndex = o.optInt("pageIndex", 0),
                            gridX = o.optInt("gridX", -1),
                            gridY = o.optInt("gridY", -1),
                            isFavorite = o.optBoolean("isFavorite", false),
                            isDockPinned = o.optBoolean("isDockPinned", false),
                        )
                    )
                }
            }
            if (apps.isNotEmpty()) {
                db.desktopAppDao().upsertAll(apps)
                appsRestored = apps.size
            }

            val pluginsArr = room.optJSONArray("plugin_states") ?: JSONArray()
            val plugins = buildList {
                for (i in 0 until pluginsArr.length()) {
                    val o = pluginsArr.getJSONObject(i)
                    add(
                        PluginStateEntity(
                            pluginId = o.getString("pluginId"),
                            name = o.getString("name"),
                            version = o.optString("version", "1.0"),
                            description = o.optString("description", ""),
                            capabilityScope = o.optString("capabilityScope", "Declarative QAZ Hook"),
                            enabled = o.optBoolean("enabled", false),
                            configSummary = o.optString("configSummary", "Restored from snapshot"),
                        )
                    )
                }
            }
            if (plugins.isNotEmpty()) {
                db.pluginStateDao().upsertAll(plugins)
                pluginsRestored = plugins.size
            }
        }

        var prefsRestored = false
        entries["preferences_export.json"]?.let { bytes ->
            val p = JSONObject(String(bytes, Charsets.UTF_8))
            prefsRepo.applySnapshotPreferences(
                wallpaperFamily = p.optString("wallpaperFamily", "midnight"),
                activeThemePackId = p.optString("activeThemePackId", "core_glass_gemstone"),
                glassMaterialPreset = p.optString("glassMaterialPreset", "HOLO_PRISM"),
                glassContrastMode = p.optString("glassContrastMode", "STANDARD"),
                desktopIconDensity = p.optString("desktopIconDensity", "BALANCED"),
                desktopIconSizeDp = p.optInt("desktopIconSizeDp", 60),
                cleanDesktopMode = p.optBoolean("cleanDesktopMode", false),
                hideDesktopSubtitles = p.optBoolean("hideDesktopSubtitles", false),
                terminalFontSizeSp = p.optInt("terminalFontSizeSp", 12),
                terminalColorTheme = p.optString("terminalColorTheme", "NEON_DISTRICT"),
                hiddenAppIdsCsv = p.optString("hiddenAppIdsCsv", ""),
                powerProfile = p.optString("powerProfile", "BALANCED"),
                operatorProfile = p.optString("operatorProfile", "OPERATOR"),
            )
            prefsRestored = true
        }

        var filesRestored = 0
        var filesSkipped = 0
        entries.filterKeys { it.startsWith("workspace/tier") }.forEach { (path, data) ->
            val afterPrefix = path.removePrefix("workspace/tier")
            val slashIdx = afterPrefix.indexOf('/')
            if (slashIdx <= 0) return@forEach
            val tierLevel = afterPrefix.substring(0, slashIdx).toIntOrNull() ?: return@forEach
            val relPath = afterPrefix.substring(slashIdx + 1)
            val tier = IsolationTier.fromLevel(tierLevel)
            if (tier.isReadMostly) return@forEach
            val target = IsolationPolicyGuard.resolveSafePath(context, tier, relPath).getOrNull() ?: return@forEach
            if (target.exists() && !overwriteExistingFiles) {
                filesSkipped++
            } else {
                target.parentFile?.mkdirs()
                target.writeBytes(data)
                filesRestored++
            }
        }

        QazFileOperationsEngine.recordOperationHistory(
            context,
            FileOperationHistoryEntry(
                operation = "SNAPSHOT_RESTORE",
                summary = "Restored $appsRestored apps, $foldersRestored folders, $filesRestored files (skipped $filesSkipped)",
                sourceBoundary = zipFile.name,
                destBoundary = "QAZ Room + Prefs + Workspace",
            ),
        )

        SnapshotRestoreSummary(
            appsRestored = appsRestored,
            foldersRestored = foldersRestored,
            pluginsRestored = pluginsRestored,
            workspaceFilesRestored = filesRestored,
            workspaceFilesSkippedExisting = filesSkipped,
            preferencesRestored = prefsRestored,
        )
    }

    // --- Expanded Project Mirror (376-386) ---

    fun searchMirrorTree(context: Context, query: String): List<MirrorSearchMatch> {
        val needle = query.trim().lowercase(Locale.US)
        val files = allMirrorFiles()
        if (needle.isEmpty()) {
            return files.map { MirrorSearchMatch(it, true, null, "${it.language} · ${it.path}") }
        }
        return buildList {
            files.forEach { file ->
                val pathHit = file.path.lowercase(Locale.US).contains(needle) ||
                    file.language.lowercase(Locale.US).contains(needle)
                val content = QazLanguageAndWorkbenchEngine.readMirrorWorkingCopy(context, file)
                val lines = content.replace("\r\n", "\n").split('\n')
                val firstLineIdx = lines.indexOfFirst { it.lowercase(Locale.US).contains(needle) }
                if (pathHit || firstLineIdx >= 0) {
                    val snippet = if (firstLineIdx >= 0) lines[firstLineIdx].trim().take(80) else "${file.language} · ${file.path}"
                    add(
                        MirrorSearchMatch(
                            file = file,
                            matchedInPath = pathHit,
                            lineNumber = if (firstLineIdx >= 0) firstLineIdx + 1 else null,
                            snippet = snippet,
                        )
                    )
                }
            }
        }
    }

    fun formatMirrorSyntaxPreview(file: MirrorSourceFile, content: String): String {
        val lines = content.replace("\r\n", "\n").split('\n')
        return buildString {
            appendLine("${file.path} · ${file.language} · ${lines.size} lines")
            appendLine(APK_IMMUTABILITY_NOTICE)
            appendLine("─".repeat(44))
            lines.forEachIndexed { idx, line ->
                appendLine(String.format(Locale.US, "%3d │ %s", idx + 1, line))
            }
        }.trimEnd()
    }

    fun computeProjectIntegrityReport(context: Context): ProjectIntegrityReport {
        val items = allMirrorFiles().map { file ->
            val baseHash = sha256Text(file.baselineContent)
            val safeRel = file.path.replace("..", "").trimStart('/')
            val workFile = File(QazLanguageAndWorkbenchEngine.mirrorWorkDir(context), safeRel)
            val workingContent = if (workFile.isFile) workFile.readText() else file.baselineContent
            val workHash = sha256Text(workingContent)
            val state = when {
                !workFile.isFile -> MirrorIntegrityState.MISSING_WORKCOPY
                workHash == baseHash -> MirrorIntegrityState.UNCHANGED
                else -> MirrorIntegrityState.MODIFIED
            }
            MirrorIntegrityItem(
                path = file.path,
                language = file.language,
                baselineSha256 = baseHash.take(16),
                workingSha256 = workHash.take(16),
                state = state,
            )
        }
        val modified = items.count { it.state == MirrorIntegrityState.MODIFIED }
        return ProjectIntegrityReport(
            totalFiles = items.size,
            modifiedCount = modified,
            unchangedCount = items.size - modified,
            modifiesInstalledApk = false,
            items = items,
        )
    }

    fun exportMirrorArchive(
        context: Context,
        subfolderPrefix: String? = null,
    ): Result<File> = runCatching {
        val cleanPrefix = subfolderPrefix?.trim()?.trimStart('/')?.takeIf { it.isNotEmpty() }
        val selected = allMirrorFiles().filter { file ->
            cleanPrefix == null || file.path.startsWith(cleanPrefix)
        }
        require(selected.isNotEmpty()) { "No Project Mirror files match prefix '$cleanPrefix'." }

        val exportDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "exports").apply {
            mkdirs()
        }
        val stamp = System.currentTimeMillis()
        val slug = cleanPrefix?.replace('/', '_')?.replace('.', '_') ?: "full"
        val destZip = File(exportDir, "qaz_mirror_${slug}_$stamp.zip")
        val manifestObj = JSONObject().apply {
            put("format", "qaz-project-mirror-archive-v1")
            put("createdAtMs", stamp)
            put("subfolderFilter", cleanPrefix ?: "*")
            put("fileCount", selected.size)
            put("modifiesInstalledApk", false)
            put("externalBuildRequired", true)
            put("notice", APK_IMMUTABILITY_NOTICE)
        }
        ZipOutputStream(BufferedOutputStream(FileOutputStream(destZip))).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestObj.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            selected.forEach { file ->
                val text = QazLanguageAndWorkbenchEngine.readMirrorWorkingCopy(context, file)
                zos.putNextEntry(ZipEntry(file.path))
                zos.write(text.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        QazFileOperationsEngine.recordOperationHistory(
            context,
            FileOperationHistoryEntry(
                operation = "MIRROR_EXPORT_ZIP",
                summary = "Exported ${selected.size} mirror file(s) (${cleanPrefix ?: "full tree"})",
                sourceBoundary = "Tier 3 Project Mirror",
                destBoundary = "L3/exports/${destZip.name}",
            ),
        )
        destZip
    }

    fun exportStagedPatchBundle(
        context: Context,
        authorNote: String,
        targetVersion: String,
        selectedPaths: Set<String>? = null,
    ): File {
        val patchesDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "patches").apply {
            mkdirs()
        }
        val changedArray = JSONArray()
        val combinedDiff = StringBuilder()
        allMirrorFiles().forEach { base ->
            if (selectedPaths != null && base.path !in selectedPaths) return@forEach
            val current = QazLanguageAndWorkbenchEngine.readMirrorWorkingCopy(context, base)
            if (current != base.baselineContent) {
                val diff = QazLanguageAndWorkbenchEngine.computeUnifiedDiff(base.path, base.baselineContent, current)
                combinedDiff.appendLine(diff).appendLine()
                changedArray.put(
                    JSONObject().apply {
                        put("path", base.path)
                        put("language", base.language)
                        put("baselineSha256", sha256Text(base.baselineContent))
                        put("workingSha256", sha256Text(current))
                        put("diff", diff)
                    }
                )
            }
        }
        val stamp = System.currentTimeMillis()
        val manifest = JSONObject().apply {
            put("format", "qaz-patch-bundle-v1")
            put("targetVersion", targetVersion.ifBlank { BuildConfig.VERSION_NAME })
            put("authorNote", authorNote.ifBlank { "Operator patch set" })
            put("createdAtMs", stamp)
            put("modifiesInstalledApk", false)
            put("externalBuildRequired", true)
            put("notice", APK_IMMUTABILITY_NOTICE)
            put("changedFiles", changedArray)
            put("unifiedDiff", combinedDiff.toString().trim())
        }
        val outFile = File(patchesDir, "qaz_patch_$stamp.qazpatch.json")
        outFile.writeText(manifest.toString(2))
        QazFileOperationsEngine.recordOperationHistory(
            context,
            FileOperationHistoryEntry(
                operation = "MIRROR_EXPORT_PATCH",
                summary = "Staged patch bundle (${changedArray.length()} changed file(s))",
                sourceBoundary = "Tier 3 Project Mirror",
                destBoundary = "L3/patches/${outFile.name}",
            ),
        )
        return outFile
    }
}
