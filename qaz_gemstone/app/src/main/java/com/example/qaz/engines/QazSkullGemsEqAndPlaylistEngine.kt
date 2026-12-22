package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class QazParametricEqPreset(
    val id: String,
    val name: String,
    val bandGainsDb: List<Float>, // 10 ISO bands: 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz
    val isBuiltIn: Boolean = true,
)

enum class QazSpectrumThermalTier(val fpsCap: Int, val label: String) {
    COOL(30, "Cool (30 fps live FFT)"),
    MODERATE(15, "Moderate (15 fps throttled)"),
    SEVERE(0, "Severe (0 fps static bars — thermal guard)"),
}

data class QazOfflinePlaylistTrack(
    val trackId: String,
    val title: String,
    val uriOrPath: String,
    val durationMs: Long = 180_000L,
    val favorite: Boolean = false,
)

data class QazOfflinePlaylistQueueState(
    val playlistName: String = "Nebula Mix",
    val tracks: List<QazOfflinePlaylistTrack> = emptyList(),
    val currentTrackIndex: Int = 0,
    val resumePositionMs: Long = 0L,
)

data class QazSkullGemsStudioState(
    val activeEqPresetId: String = "cyberdeck_bass",
    val bandGainsDb: List<Float> = listOf(4.5f, 3.5f, 2.0f, 0.0f, -1.0f, 0.5f, 2.0f, 3.0f, 3.5f, 2.5f),
    val customPresets: List<QazParametricEqPreset> = emptyList(),
    val spectrumThermalTier: QazSpectrumThermalTier = QazSpectrumThermalTier.COOL,
    val queue: QazOfflinePlaylistQueueState = QazOfflinePlaylistQueueState(),
)

/**
 * Qphase 30 & Qphase 31: SkullGems 10-Band Parametric EQ, Thermal-Throttled Spectrum Governor,
 * and Smart Offline Playlist Builder (`.m3u` + `.json` persistence with resume position & favorites).
 */
object QazSkullGemsEqAndPlaylistEngine {

    val ISO_10_BAND_LABELS: List<String> = listOf(
        "31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz",
    )

    val BUILT_IN_PRESETS: List<QazParametricEqPreset> = listOf(
        QazParametricEqPreset("flat", "Flat Reference", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        QazParametricEqPreset("cyberdeck_bass", "Cyberdeck Bass", listOf(4.5f, 3.5f, 2.0f, 0f, -1.0f, 0.5f, 2.0f, 3.0f, 3.5f, 2.5f)),
        QazParametricEqPreset("acoustic_studio", "Acoustic Studio", listOf(1.0f, 1.5f, 1.0f, 0.5f, 0f, 1.0f, 2.0f, 2.5f, 2.0f, 1.0f)),
        QazParametricEqPreset("vocal_clarity", "Vocal Clarity", listOf(-2.0f, -1.5f, -0.5f, 1.5f, 3.0f, 3.5f, 2.5f, 1.0f, 0f, -0.5f)),
        QazParametricEqPreset("late_night", "Late Night", listOf(-3.0f, -1.5f, 0.5f, 1.5f, 1.5f, 1.0f, 0f, -1.5f, -2.5f, -3.5f)),
    )

    private const val EQ_STORE_REL_PATH = "audio/skullgems_eq_state.json"
    private const val PLAYLIST_SUBDIR = "music/playlists"

    private val _state = MutableStateFlow(QazSkullGemsStudioState())
    val state: StateFlow<QazSkullGemsStudioState> = _state.asStateFlow()

    fun allPresets(current: QazSkullGemsStudioState = _state.value): List<QazParametricEqPreset> =
        BUILT_IN_PRESETS + current.customPresets

    fun applyPreset(context: Context, presetIdOrName: String): QazSkullGemsStudioState {
        val cur = loadEqAndQueueState(context)
        val match = allPresets(cur).firstOrNull {
            it.id.equals(presetIdOrName.trim(), ignoreCase = true) ||
                it.name.equals(presetIdOrName.trim(), ignoreCase = true)
        } ?: BUILT_IN_PRESETS.first()
        val next = cur.copy(
            activeEqPresetId = match.id,
            bandGainsDb = match.bandGainsDb.map { it.coerceIn(-12f, 12f) },
        )
        saveEqAndQueueState(context, next)
        _state.value = next
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "skullgems_eq_preset",
            summary = "Applied 10-band EQ preset '${match.name}' (FFT=${next.spectrumThermalTier.fpsCap}fps)",
            outcome = "OK",
        )
        return next
    }

    fun setBandGain(context: Context, bandIndex: Int, gainDb: Float): QazSkullGemsStudioState {
        val idx = bandIndex.coerceIn(0, 9)
        val cur = loadEqAndQueueState(context)
        val bands = cur.bandGainsDb.toMutableList()
        while (bands.size < 10) bands.add(0f)
        bands[idx] = gainDb.coerceIn(-12f, 12f)
        val next = cur.copy(activeEqPresetId = "custom_live", bandGainsDb = bands)
        saveEqAndQueueState(context, next)
        _state.value = next
        return next
    }

    fun saveCustomPreset(context: Context, name: String): QazSkullGemsStudioState {
        val cleanName = name.trim().take(28).ifEmpty { "Custom Curve" }
        val id = cleanName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")
        val cur = loadEqAndQueueState(context)
        val preset = QazParametricEqPreset(id = id, name = cleanName, bandGainsDb = cur.bandGainsDb, isBuiltIn = false)
        val next = cur.copy(
            activeEqPresetId = id,
            customPresets = cur.customPresets.filterNot { it.id == id } + preset,
        )
        saveEqAndQueueState(context, next)
        _state.value = next
        return next
    }

    fun setSpectrumThermalTier(context: Context, tier: QazSpectrumThermalTier): QazSkullGemsStudioState {
        val cur = loadEqAndQueueState(context)
        val next = cur.copy(spectrumThermalTier = tier)
        saveEqAndQueueState(context, next)
        _state.value = next
        return next
    }

    fun addTrackToQueue(
        context: Context,
        title: String,
        uriOrPath: String,
        durationMs: Long = 180_000L,
    ): QazSkullGemsStudioState {
        val cur = loadEqAndQueueState(context)
        val track = QazOfflinePlaylistTrack(
            trackId = "trk_${cur.queue.tracks.size + 1}",
            title = title.trim().ifEmpty { uriOrPath.substringAfterLast('/') },
            uriOrPath = uriOrPath.trim(),
            durationMs = durationMs.coerceAtLeast(1_000L),
        )
        val next = cur.copy(queue = cur.queue.copy(tracks = cur.queue.tracks + track))
        saveEqAndQueueState(context, next)
        _state.value = next
        return next
    }

    fun toggleFavoriteTrack(context: Context, trackId: String): QazSkullGemsStudioState {
        val cur = loadEqAndQueueState(context)
        val nextTracks = cur.queue.tracks.map {
            if (it.trackId == trackId) it.copy(favorite = !it.favorite) else it
        }
        val next = cur.copy(queue = cur.queue.copy(tracks = nextTracks))
        saveEqAndQueueState(context, next)
        _state.value = next
        return next
    }

    fun updateResumePosition(context: Context, trackIndex: Int, positionMs: Long): QazSkullGemsStudioState {
        val cur = loadEqAndQueueState(context)
        val safeIdx = if (cur.queue.tracks.isEmpty()) 0 else trackIndex.coerceIn(0, cur.queue.tracks.lastIndex)
        val next = cur.copy(
            queue = cur.queue.copy(
                currentTrackIndex = safeIdx,
                resumePositionMs = positionMs.coerceAtLeast(0L),
            ),
        )
        saveEqAndQueueState(context, next)
        _state.value = next
        return next
    }

    fun exportPlaylistM3uAndJson(context: Context, playlistName: String = _state.value.queue.playlistName): Pair<File, File> {
        val cur = loadEqAndQueueState(context)
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), PLAYLIST_SUBDIR)
        dir.mkdirs()
        val slug = playlistName.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_-]+"), "_").ifEmpty { "nebula_mix" }

        val m3uFile = File(dir, "$slug.m3u")
        val m3uBody = buildString {
            appendLine("#EXTM3U")
            appendLine("#PLAYLIST:${playlistName.ifBlank { "Nebula Mix" }}")
            cur.queue.tracks.forEach { t ->
                val sec = (t.durationMs / 1000L).coerceAtLeast(1L)
                appendLine("#EXTINF:$sec,${t.title}")
                appendLine(t.uriOrPath)
            }
        }
        m3uFile.writeText(m3uBody, Charsets.UTF_8)

        val jsonFile = File(dir, "$slug.qazpl.json")
        val tracksArr = JSONArray()
        cur.queue.tracks.forEach { t ->
            tracksArr.put(
                JSONObject()
                    .put("trackId", t.trackId)
                    .put("title", t.title)
                    .put("uriOrPath", t.uriOrPath)
                    .put("durationMs", t.durationMs)
                    .put("favorite", t.favorite)
            )
        }
        val plRoot = JSONObject()
            .put("schema", "qaz.skullgems.playlist.v1")
            .put("playlistName", playlistName)
            .put("currentTrackIndex", cur.queue.currentTrackIndex)
            .put("resumePositionMs", cur.queue.resumePositionMs)
            .put("tracks", tracksArr)
        jsonFile.writeText(plRoot.toString(2), Charsets.UTF_8)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "skullgems_playlist_export",
            summary = "Exported offline playlist '$slug' (.m3u + .qazpl.json, ${cur.queue.tracks.size} track(s))",
            outcome = "OK",
        )
        return m3uFile to jsonFile
    }

    fun loadEqAndQueueState(context: Context): QazSkullGemsStudioState {
        val file = eqStoreFile(context)
        if (!file.isFile) return _state.value
        val loaded = runCatching {
            val o = JSONObject(file.readText(Charsets.UTF_8))
            val bandsArr = o.optJSONArray("bandGainsDb") ?: JSONArray()
            val bands = (0 until 10).map { i -> bandsArr.optDouble(i, 0.0).toFloat().coerceIn(-12f, 12f) }
            val customArr = o.optJSONArray("customPresets") ?: JSONArray()
            val customs = buildList {
                for (i in 0 until customArr.length()) {
                    val po = customArr.optJSONObject(i) ?: continue
                    val pb = po.optJSONArray("bandGainsDb") ?: JSONArray()
                    add(
                        QazParametricEqPreset(
                            id = po.optString("id"),
                            name = po.optString("name"),
                            bandGainsDb = (0 until 10).map { idx -> pb.optDouble(idx, 0.0).toFloat() },
                            isBuiltIn = false,
                        )
                    )
                }
            }
            val qObj = o.optJSONObject("queue") ?: JSONObject()
            val tArr = qObj.optJSONArray("tracks") ?: JSONArray()
            val tracks = buildList {
                for (i in 0 until tArr.length()) {
                    val to = tArr.optJSONObject(i) ?: continue
                    add(
                        QazOfflinePlaylistTrack(
                            trackId = to.optString("trackId"),
                            title = to.optString("title"),
                            uriOrPath = to.optString("uriOrPath"),
                            durationMs = to.optLong("durationMs", 180_000L),
                            favorite = to.optBoolean("favorite", false),
                        )
                    )
                }
            }
            val thermal = QazSpectrumThermalTier.entries.firstOrNull { it.name == o.optString("spectrumThermalTier") }
                ?: QazSpectrumThermalTier.COOL
            QazSkullGemsStudioState(
                activeEqPresetId = o.optString("activeEqPresetId", "cyberdeck_bass"),
                bandGainsDb = bands,
                customPresets = customs,
                spectrumThermalTier = thermal,
                queue = QazOfflinePlaylistQueueState(
                    playlistName = qObj.optString("playlistName", "Nebula Mix"),
                    tracks = tracks,
                    currentTrackIndex = qObj.optInt("currentTrackIndex", 0),
                    resumePositionMs = qObj.optLong("resumePositionMs", 0L),
                ),
            )
        }.getOrElse { QazSkullGemsStudioState() }
        _state.value = loaded
        return loaded
    }

    fun resetForTest(context: Context) {
        val fresh = QazSkullGemsStudioState()
        saveEqAndQueueState(context, fresh)
        _state.value = fresh
    }

    fun formatCliReport(state: QazSkullGemsStudioState): String = buildString {
        appendLine("=== SKULLGEMS 10-BAND PARAMETRIC EQ & PLAYLIST STUDIO (Qphase 30–31) ===")
        appendLine("EQ Preset : ${state.activeEqPresetId} · Custom=${state.customPresets.size} · Spectrum=${state.spectrumThermalTier.label}")
        appendLine("10-Band   : ${ISO_10_BAND_LABELS.zip(state.bandGainsDb).joinToString(" ") { (f, g) -> "$f:${"%+.1f".format(g)}" }}")
        appendLine("Queue     : '${state.queue.playlistName}' · ${state.queue.tracks.size} track(s) · Favorites=${state.queue.tracks.count { it.favorite }} · Resume=#${state.queue.currentTrackIndex}@${state.queue.resumePositionMs}ms")
        append("Usage: qaz-eq [status|preset <flat|cyberdeck_bass|acoustic_studio|vocal_clarity|late_night>|save <name>|thermal <cool|moderate|severe>|add <title> <path>|export <name>]")
    }

    private fun eqStoreFile(context: Context): File {
        val root = QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        val target = File(root, EQ_STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    private fun saveEqAndQueueState(context: Context, state: QazSkullGemsStudioState) {
        val target = eqStoreFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val customArr = JSONArray()
        state.customPresets.forEach { p ->
            customArr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("bandGainsDb", JSONArray(p.bandGainsDb.map { it.toDouble() }))
            )
        }
        val tracksArr = JSONArray()
        state.queue.tracks.forEach { t ->
            tracksArr.put(
                JSONObject()
                    .put("trackId", t.trackId)
                    .put("title", t.title)
                    .put("uriOrPath", t.uriOrPath)
                    .put("durationMs", t.durationMs)
                    .put("favorite", t.favorite)
            )
        }
        val root = JSONObject()
            .put("activeEqPresetId", state.activeEqPresetId)
            .put("bandGainsDb", JSONArray(state.bandGainsDb.map { it.toDouble() }))
            .put("customPresets", customArr)
            .put("spectrumThermalTier", state.spectrumThermalTier.name)
            .put(
                "queue",
                JSONObject()
                    .put("playlistName", state.queue.playlistName)
                    .put("currentTrackIndex", state.queue.currentTrackIndex)
                    .put("resumePositionMs", state.queue.resumePositionMs)
                    .put("tracks", tracksArr),
            )
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
