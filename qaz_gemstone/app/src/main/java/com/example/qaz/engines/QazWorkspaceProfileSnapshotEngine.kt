package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale

/**
 * Qphase 11: Deterministic Workspace Profile Snapshots (Save, Diff & Restore).
 *
 * Captures visual, desktop, icon pack, 4K Atlas Mascot Style & Bubble Ship, Scene Profile,
 * and terminal theme settings into named restore points stored atomically in Tier 1.
 * Restoring a snapshot applies Atlas appearance while strictly preserving runtime Mood invariance.
 */
data class QazWorkspaceProfileSnapshot(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val desktopLayoutPreset: String,
    val iconPackId: String,
    val mascotStyleAssetId: String,
    val mascotStyleName: String,
    val bubbleShipAssetId: String,
    val bubbleShipName: String,
    val sceneProfileId: String,
    val terminalThemeName: String,
    val glassContrastMode: String,
    val notes: String = "",
    val fingerprintSha256: String = "",
)

data class QazSnapshotDiffEntry(
    val field: String,
    val beforeValue: String,
    val afterValue: String,
)

object QazWorkspaceProfileSnapshotEngine {

    private const val SNAPSHOT_DIR = "snapshots"
    private const val SNAPSHOT_FILE = "profile_snapshots.json"
    private const val FORMAT_VERSION = "qaz-profile-snapshots-v1"
    const val MAX_SNAPSHOTS: Int = 32

    fun storageFile(context: Context): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT), SNAPSHOT_DIR)
        dir.mkdirs()
        return File(dir, SNAPSHOT_FILE)
    }

    fun computeFingerprint(snapshot: QazWorkspaceProfileSnapshot): String {
        val canonical = listOf(
            snapshot.desktopLayoutPreset,
            snapshot.iconPackId,
            snapshot.mascotStyleAssetId,
            snapshot.mascotStyleName,
            snapshot.bubbleShipAssetId,
            snapshot.bubbleShipName,
            snapshot.sceneProfileId,
            snapshot.terminalThemeName,
            snapshot.glassContrastMode,
        ).joinToString("|")
        return MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun buildCurrentSnapshot(
        context: Context,
        name: String,
        desktopLayoutPreset: String = "NEON_CANVAS",
        iconPackId: String = "NEBULA_GLASS_MEDALLION",
        sceneProfileId: String = "DEEP_NEBULA",
        terminalThemeName: String = "NEON_DISTRICT",
        glassContrastMode: String = "STANDARD",
        notes: String = "",
        createdAtMs: Long = System.currentTimeMillis(),
    ): QazWorkspaceProfileSnapshot {
        val cleanName = sanitizeName(name)
        val atlasState = QazIconAtlasPackCoordinator.syncPersistedAppearanceAndMood(context)
        val id = "snap_${cleanName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')}_${createdAtMs % 100000}"
        val draft = QazWorkspaceProfileSnapshot(
            id = id,
            name = cleanName,
            createdAtMs = createdAtMs,
            desktopLayoutPreset = desktopLayoutPreset.trim().ifEmpty { "NEON_CANVAS" },
            iconPackId = iconPackId.trim().ifEmpty { "NEBULA_GLASS_MEDALLION" },
            mascotStyleAssetId = atlasState.selectedMascotStyleAssetId,
            mascotStyleName = atlasState.selectedMascotStyleName,
            bubbleShipAssetId = atlasState.selectedBubbleShipAssetId,
            bubbleShipName = atlasState.selectedBubbleShipName,
            sceneProfileId = sceneProfileId.trim().ifEmpty { "DEEP_NEBULA" },
            terminalThemeName = terminalThemeName.trim().ifEmpty { "NEON_DISTRICT" },
            glassContrastMode = glassContrastMode.trim().ifEmpty { "STANDARD" },
            notes = notes.trim().take(180),
        )
        return draft.copy(fingerprintSha256 = computeFingerprint(draft))
    }

    fun listSnapshots(context: Context): List<QazWorkspaceProfileSnapshot> {
        val file = storageFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("snapshots") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val raw = QazWorkspaceProfileSnapshot(
                        id = o.optString("id", "snap_$i"),
                        name = o.optString("name", "Snapshot $i"),
                        createdAtMs = o.optLong("createdAtMs", 0L),
                        desktopLayoutPreset = o.optString("desktopLayoutPreset", "NEON_CANVAS"),
                        iconPackId = o.optString("iconPackId", "NEBULA_GLASS_MEDALLION"),
                        mascotStyleAssetId = o.optString("mascotStyleAssetId", "05_QAZ_MASCOT_STYLE_VARIANTS_25_01"),
                        mascotStyleName = o.optString("mascotStyleName", "Classic"),
                        bubbleShipAssetId = o.optString("bubbleShipAssetId", "06_QAZ_BUBBLE_SHIP_TRANSFORMATIONS_20_01"),
                        bubbleShipName = o.optString("bubbleShipName", "Ship"),
                        sceneProfileId = o.optString("sceneProfileId", "DEEP_NEBULA"),
                        terminalThemeName = o.optString("terminalThemeName", "NEON_DISTRICT"),
                        glassContrastMode = o.optString("glassContrastMode", "STANDARD"),
                        notes = o.optString("notes", ""),
                    )
                    val storedFp = o.optString("fingerprintSha256", "")
                    add(raw.copy(fingerprintSha256 = storedFp.ifBlank { computeFingerprint(raw) }))
                }
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveSnapshot(
        context: Context,
        snapshot: QazWorkspaceProfileSnapshot,
    ): Result<QazWorkspaceProfileSnapshot> = runCatching {
        val normalized = snapshot.copy(
            name = sanitizeName(snapshot.name),
            fingerprintSha256 = computeFingerprint(snapshot),
        )
        val existing = listSnapshots(context)
            .filterNot { it.id == normalized.id || it.name.equals(normalized.name, ignoreCase = true) }
        val updated = (listOf(normalized) + existing).take(MAX_SNAPSHOTS)
        writeAtomic(context, updated)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "snapshot_save",
            summary = "Saved workspace profile '${normalized.name}' (${normalized.fingerprintSha256.take(10)})",
            outcome = "OK",
        )
        normalized
    }

    fun findSnapshot(context: Context, idOrName: String): QazWorkspaceProfileSnapshot? {
        val needle = idOrName.trim()
        if (needle.isEmpty()) return null
        val all = listSnapshots(context)
        return all.firstOrNull { it.id.equals(needle, ignoreCase = true) }
            ?: all.firstOrNull { it.name.equals(needle, ignoreCase = true) }
    }

    fun deleteSnapshot(context: Context, idOrName: String): Boolean {
        val target = findSnapshot(context, idOrName) ?: return false
        val remaining = listSnapshots(context).filterNot { it.id == target.id }
        writeAtomic(context, remaining)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "snapshot_delete",
            summary = "Deleted workspace profile '${target.name}'",
            outcome = "OK",
        )
        return true
    }

    fun diffSnapshots(
        before: QazWorkspaceProfileSnapshot,
        after: QazWorkspaceProfileSnapshot,
    ): List<QazSnapshotDiffEntry> {
        val fields = listOf(
            Triple("Desktop Layout", before.desktopLayoutPreset, after.desktopLayoutPreset),
            Triple("Icon Pack", before.iconPackId, after.iconPackId),
            Triple("Mascot Style", before.mascotStyleName, after.mascotStyleName),
            Triple("Mascot Asset ID", before.mascotStyleAssetId, after.mascotStyleAssetId),
            Triple("Bubble Ship", before.bubbleShipName, after.bubbleShipName),
            Triple("Bubble Ship Asset ID", before.bubbleShipAssetId, after.bubbleShipAssetId),
            Triple("Scene Profile", before.sceneProfileId, after.sceneProfileId),
            Triple("Terminal Theme", before.terminalThemeName, after.terminalThemeName),
            Triple("Glass Contrast", before.glassContrastMode, after.glassContrastMode),
        )
        return fields.mapNotNull { (label, a, b) ->
            if (a != b) QazSnapshotDiffEntry(label, a, b) else null
        }
    }

    /**
     * Restores a saved profile snapshot into live Atlas state (Mascot Style + Bubble Ship) while
     * strictly preserving the current runtime Mood expression, and returns the snapshot so UI/DataStore
     * callers can apply desktop layout, icon pack, scene, terminal theme, and glass contrast.
     */
    fun restoreSnapshot(
        context: Context,
        idOrName: String,
    ): Result<QazWorkspaceProfileSnapshot> = runCatching {
        val snap = findSnapshot(context, idOrName)
            ?: error("Workspace profile snapshot '$idOrName' not found.")
        QazIconAtlasPackCoordinator.setGlobalMascotStyle(
            context = context,
            styleAssetId = snap.mascotStyleAssetId,
            styleName = snap.mascotStyleName,
        )
        QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(
            context = context,
            shipAssetId = snap.bubbleShipAssetId,
            shipName = snap.bubbleShipName,
        )
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "snapshot_restore",
            summary = "Restored profile '${snap.name}' (layout=${snap.desktopLayoutPreset}, mascot=${snap.mascotStyleName}, ship=${snap.bubbleShipName})",
            outcome = "OK",
        )
        snap
    }

    fun formatSnapshotList(snapshots: List<QazWorkspaceProfileSnapshot>): String = buildString {
        appendLine("=== QAZ WORKSPACE PROFILE SNAPSHOTS (Qphase 11 · ${snapshots.size}/$MAX_SNAPSHOTS) ===")
        if (snapshots.isEmpty()) {
            appendLine("  (No saved profile snapshots yet)")
        } else {
            snapshots.forEach { s ->
                appendLine(
                    "  • ${s.name.padEnd(18)} │ layout=${s.desktopLayoutPreset} │ pack=${s.iconPackId} │ " +
                        "mascot=${s.mascotStyleName} │ ship=${s.bubbleShipName} │ sha=${s.fingerprintSha256.take(8)}"
                )
            }
        }
        append("Usage: qaz-snapshot [ls | save <name> | diff <a> <b> | restore <name> | del <name>]")
    }

    fun formatDiffReport(
        leftName: String,
        rightName: String,
        diffs: List<QazSnapshotDiffEntry>,
    ): String = buildString {
        appendLine("=== PROFILE DIFF: $leftName -> $rightName (${diffs.size} change(s)) ===")
        if (diffs.isEmpty()) {
            appendLine("  (Identical — zero profile differences)")
        } else {
            diffs.forEach { d ->
                appendLine("  Δ ${d.field.padEnd(20)}: ${d.beforeValue}  ->  ${d.afterValue}")
            }
        }
    }.trimEnd()

    private fun writeAtomic(context: Context, list: List<QazWorkspaceProfileSnapshot>) {
        val file = storageFile(context)
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("createdAtMs", s.createdAtMs)
                    put("desktopLayoutPreset", s.desktopLayoutPreset)
                    put("iconPackId", s.iconPackId)
                    put("mascotStyleAssetId", s.mascotStyleAssetId)
                    put("mascotStyleName", s.mascotStyleName)
                    put("bubbleShipAssetId", s.bubbleShipAssetId)
                    put("bubbleShipName", s.bubbleShipName)
                    put("sceneProfileId", s.sceneProfileId)
                    put("terminalThemeName", s.terminalThemeName)
                    put("glassContrastMode", s.glassContrastMode)
                    put("notes", s.notes)
                    put("fingerprintSha256", s.fingerprintSha256)
                }
            )
        }
        val payload = JSONObject().apply {
            put("format", FORMAT_VERSION)
            put("count", list.size)
            put("snapshots", arr)
        }.toString(2)

        val tmp = File(file.parentFile, ".${file.name}.tmp_${System.nanoTime()}")
        tmp.writeText(payload, Charsets.UTF_8)
        if (file.exists()) file.delete()
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }

    private fun sanitizeName(raw: String): String =
        raw.trim().replace(Regex("[\\r\\n\\t]+"), " ").take(42).ifEmpty { "Workspace Preset" }
}
