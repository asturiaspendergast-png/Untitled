package com.example.qaz.engines

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.SkullGemsSkin
import com.example.qaz.model.VisualizerStyle
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CustomEqPreset(
    val name: String,
    val bands10Db: List<Float>,
)

data class M3uEntry(
    val pathOrUri: String,
    val title: String,
    val artist: String,
    val durationSec: Int,
)

data class PersistedSafTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
    val bitrateLabel: String,
    val codecMime: String,
    val safUri: String,
)

data class PersistedSkullGemsState(
    val favoriteIds: Set<String> = emptySet(),
    val recentIds: List<String> = emptyList(),
    val customPresets: List<CustomEqPreset> = emptyList(),
    val importedTracks: List<PersistedSafTrack> = emptyList(),
    val skin: SkullGemsSkin = SkullGemsSkin.GEMSTONE_NEON,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SPECTRUM_BARS,
    val lastTrackId: String? = null,
    val lastPositionSec: Float = 0f,
    val tenBandMode: Boolean = false,
)

/**
 * Persistence, M3U/M3U8 playlist parser/exporter, and Android output-route inspection
 * for SkullGems QAZ Music Player v1.0.
 */
object SkullGemsLibraryStore {

    private fun storeFile(context: Context): File? = runCatching {
        val root = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        File(root, "audio/skullgems_library.json").apply { parentFile?.mkdirs() }
    }.getOrNull()

    fun loadState(context: Context): PersistedSkullGemsState {
        val file = storeFile(context) ?: return PersistedSkullGemsState()
        if (!file.isFile) return PersistedSkullGemsState()
        return runCatching {
            val json = JSONObject(file.readText())
            val favs = json.optJSONArray("favoriteIds")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
            } ?: emptySet()
            val recents = json.optJSONArray("recentIds")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            } ?: emptyList()
            val presets = json.optJSONArray("customPresets")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) return@mapNotNull null
                    val bandsArr = obj.optJSONArray("bands10Db")
                    val bands = if (bandsArr != null) {
                        (0 until 10).map { b -> bandsArr.optDouble(b, 0.0).toFloat().coerceIn(-12f, 12f) }
                    } else List(10) { 0f }
                    CustomEqPreset(name, bands)
                }
            } ?: emptyList()
            val importedTracks = json.optJSONArray("importedTracks")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val safUri = obj.optString("safUri").trim()
                    if (safUri.isEmpty()) return@mapNotNull null
                    PersistedSafTrack(
                        id = obj.optString("id").ifBlank { "saf_restored_$idx" },
                        title = obj.optString("title").ifBlank { "Imported Audio ${idx + 1}" },
                        artist = obj.optString("artist").ifBlank { "Local Media" },
                        album = obj.optString("album").ifBlank { "Imported Queue" },
                        durationSec = obj.optInt("durationSec", 0).coerceAtLeast(0),
                        bitrateLabel = obj.optString("bitrateLabel").ifBlank { "SAF Audio" },
                        codecMime = obj.optString("codecMime").ifBlank { "audio/*" },
                        safUri = safUri,
                    )
                }
            } ?: emptyList()
            val skinName = json.optString("skin")
            val vizName = json.optString("visualizerStyle")
            PersistedSkullGemsState(
                favoriteIds = favs,
                recentIds = recents,
                customPresets = presets,
                importedTracks = importedTracks,
                skin = SkullGemsSkin.entries.firstOrNull { it.name == skinName } ?: SkullGemsSkin.GEMSTONE_NEON,
                visualizerStyle = VisualizerStyle.entries.firstOrNull { it.name == vizName } ?: VisualizerStyle.SPECTRUM_BARS,
                lastTrackId = json.optString("lastTrackId").takeIf { it.isNotBlank() },
                lastPositionSec = json.optDouble("lastPositionSec", 0.0).toFloat().coerceAtLeast(0f),
                tenBandMode = json.optBoolean("tenBandMode", false),
            )
        }.getOrDefault(PersistedSkullGemsState())
    }

    fun saveState(context: Context, state: PersistedSkullGemsState) {
        val file = storeFile(context) ?: return
        runCatching {
            val obj = JSONObject().apply {
                put("favoriteIds", JSONArray(state.favoriteIds.toList()))
                put("recentIds", JSONArray(state.recentIds.take(25)))
                put("skin", state.skin.name)
                put("visualizerStyle", state.visualizerStyle.name)
                put("lastTrackId", state.lastTrackId ?: "")
                put("lastPositionSec", state.lastPositionSec.toDouble())
                put("tenBandMode", state.tenBandMode)
                val presetsArr = JSONArray()
                state.customPresets.forEach { preset ->
                    presetsArr.put(
                        JSONObject().apply {
                            put("name", preset.name)
                            put("bands10Db", JSONArray(preset.bands10Db.map { it.toDouble() }))
                        }
                    )
                }
                put("customPresets", presetsArr)
                val importedArr = JSONArray()
                state.importedTracks.take(250).forEach { track ->
                    importedArr.put(
                        JSONObject().apply {
                            put("id", track.id)
                            put("title", track.title)
                            put("artist", track.artist)
                            put("album", track.album)
                            put("durationSec", track.durationSec)
                            put("bitrateLabel", track.bitrateLabel)
                            put("codecMime", track.codecMime)
                            put("safUri", track.safUri)
                        }
                    )
                }
                put("importedTracks", importedArr)
            }
            file.writeText(obj.toString(2))
        }
    }

    /**
     * Checks whether a persisted SAF or file URI still has an active read grant or readable file
     * without throwing or dropping the user's queued track record (AUD-011 / MD-05).
     */
    fun checkSafUriReadable(context: Context, uriString: String): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val path = uri.path ?: return false
            return File(path).let { it.isFile && it.canRead() && it.length() > 0L }
        }
        val hasPersistedGrant = runCatching {
            context.contentResolver.persistedUriPermissions.any {
                it.isReadPermission && it.uri == uri
            }
        }.getOrDefault(false)
        if (hasPersistedGrant) return true
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream -> stream.read() >= 0 } ?: false
        }.getOrDefault(false)
    }

    fun parseM3u(rawText: String): List<M3uEntry> {
        val lines = rawText.replace("\r\n", "\n").lines()
        val entries = mutableListOf<M3uEntry>()
        var pendingDur = 180
        var pendingArtist = "Playlist Import"
        var pendingTitle = ""

        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTM3U", ignoreCase = true)) continue
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val payload = line.substringAfter(':', "")
                val commaIdx = payload.indexOf(',')
                if (commaIdx >= 0) {
                    pendingDur = payload.substring(0, commaIdx).trim().toIntOrNull()?.coerceAtLeast(1) ?: 180
                    val meta = payload.substring(commaIdx + 1).trim()
                    if (meta.contains(" - ")) {
                        pendingArtist = meta.substringBefore(" - ").trim().ifBlank { "Playlist Import" }
                        pendingTitle = meta.substringAfter(" - ").trim()
                    } else {
                        pendingTitle = meta
                    }
                }
                continue
            }
            if (line.startsWith("#")) continue
            val resolvedTitle = pendingTitle.ifBlank {
                line.substringAfterLast('/').substringBeforeLast('.').ifBlank { "Track ${entries.size + 1}" }
            }
            entries += M3uEntry(
                pathOrUri = line,
                title = resolvedTitle,
                artist = pendingArtist,
                durationSec = pendingDur,
            )
            pendingDur = 180
            pendingArtist = "Playlist Import"
            pendingTitle = ""
        }
        return entries
    }

    fun exportM3u(tracks: List<MediaTrack>, playlistName: String = "SkullGems Queue"): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#PLAYLIST:$playlistName")
        tracks.forEach { track ->
            appendLine("#EXTINF:${track.durationSec},${track.artist} - ${track.title}")
            appendLine(track.safUri ?: "qaz-synth://${track.id}/${track.genre.name.lowercase()}")
        }
    }

    fun saveM3uToTier4(context: Context, tracks: List<MediaTrack>, fileName: String = "skullgems_queue.m3u8"): Result<File> = runCatching {
        val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val dir = File(tier4, "audio").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, safeName)
        file.writeText(exportM3u(tracks))
        file
    }

    fun inspectOutputRouteLabel(context: Context): String {
        val am = runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
            ?: return "Device Speaker"
        val outputs = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull()
            ?: return "Device Speaker"

        outputs.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }?.let { dev ->
            val name = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
            return "BT · $name"
        }
        outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }?.let { dev ->
            val name = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Wired/USB"
            return "Wired · $name"
        }
        return "Speaker · 22.05kHz/Stereo"
    }
}
