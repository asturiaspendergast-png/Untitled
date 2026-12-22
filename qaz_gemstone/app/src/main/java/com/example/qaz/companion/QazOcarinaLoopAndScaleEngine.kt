package com.example.qaz.companion

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.model.IsolationTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln

enum class QazOcarinaSynthPatch(
    val id: String,
    val displayName: String,
    val harmonicWeights: List<Float>,
    val attackMs: Int,
    val releaseMs: Int,
) {
    CERAMIC_VESSEL("ceramic", "Ceramic Vessel", listOf(1.0f, 0.25f, 0.08f), 18, 140),
    CRYSTAL_GLASS("crystal", "Crystal Glass", listOf(1.0f, 0.45f, 0.22f, 0.12f), 10, 260),
    NEBULA_SYNTH("nebula", "Nebula Synth", listOf(1.0f, 0.60f, 0.35f, 0.18f), 25, 220),
    STARLIGHT_CHIME("chime", "Starlight Chime", listOf(1.0f, 0.30f, 0.55f, 0.15f), 6, 380),
    VOID_FLUTE("void_flute", "Void Flute", listOf(1.0f, 0.15f, 0.05f), 32, 180),
    SOLAR_BELL("solar_bell", "Solar Bell", listOf(1.0f, 0.50f, 0.40f, 0.25f), 8, 420);

    companion object {
        fun fromId(raw: String?): QazOcarinaSynthPatch =
            entries.firstOrNull {
                it.id.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: CERAMIC_VESSEL
    }
}

data class QazOcarinaLoopNoteEvent(
    val trackIndex: Int, // 1..3
    val stepIndex: Int,  // 0..15
    val noteName: String,
    val frequencyHz: Float,
    val patchId: String,
    val velocity: Float = 0.85f,
)

data class QazOcarinaLoopSession(
    val sessionName: String = "Nebula Sketch",
    val bpm: Int = 108,
    val activeTrack: Int = 1,
    val activePatch: QazOcarinaSynthPatch = QazOcarinaSynthPatch.CRYSTAL_GLASS,
    val events: List<QazOcarinaLoopNoteEvent> = emptyList(),
    val touchOnlyNoMicVerified: Boolean = true,
    val rawAudioFilesPersisted: Int = 0,
)

enum class QazOcarinaTrainerScale(
    val id: String,
    val displayName: String,
    val notes: List<Pair<String, Float>>,
) {
    MAJOR_PENTATONIC(
        "pentatonic",
        "Major Pentatonic",
        listOf("C5" to 523.25f, "D5" to 587.33f, "E5" to 659.25f, "G5" to 783.99f, "A5" to 880.00f, "C6" to 1046.50f),
    ),
    DORIAN_MYSTIC(
        "dorian",
        "Dorian Mystic",
        listOf("D5" to 587.33f, "E5" to 659.25f, "F5" to 698.46f, "G5" to 783.99f, "A5" to 880.00f, "B5" to 987.77f, "C6" to 1046.50f),
    ),
    NEBULA_CHROMATIC(
        "chromatic",
        "Nebula Chromatic",
        listOf("C5" to 523.25f, "C#5" to 554.37f, "D5" to 587.33f, "D#5" to 622.25f, "E5" to 659.25f, "F5" to 698.46f),
    ),
    HIRAJOSHI_GLASS(
        "hirajoshi",
        "Hirajoshi Glass",
        listOf("C5" to 523.25f, "D5" to 587.33f, "Eb5" to 622.25f, "G5" to 783.99f, "Ab5" to 830.61f, "C6" to 1046.50f),
    );

    companion object {
        fun fromId(raw: String?): QazOcarinaTrainerScale =
            entries.firstOrNull {
                it.id.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: MAJOR_PENTATONIC
    }
}

data class QazScaleDrillEvaluation(
    val scale: QazOcarinaTrainerScale,
    val targetNote: String,
    val targetHz: Float,
    val playedNote: String,
    val playedHz: Float,
    val centsDelta: Int,
    val hit: Boolean,
    val nextStepIndex: Int,
    val streakCount: Int,
    val accuracyPct: Int,
)

/**
 * Qphase 26 & Qphase 27: QAZ Bubble Ocarina Multi-Track Loop Recorder, Synth Patch Bank,
 * Scale Trainer & Offline Pattern Exporter.
 *
 * Strictly Touch-Only by default: persists only symbolic JSON/text note sequences inside Tier 4
 * (`0` raw audio files persisted, zero unauthorized microphone capture).
 */
object QazOcarinaLoopAndScaleEngine {

    private const val LOOPS_SUBDIR = "ocarina/loops"
    private const val PATTERNS_SUBDIR = "ocarina/patterns"

    private val _session = MutableStateFlow(QazOcarinaLoopSession())
    val session: StateFlow<QazOcarinaLoopSession> = _session.asStateFlow()

    private var drillStepIndex = 0
    private var drillAttempts = 0
    private var drillHits = 0
    private var drillStreak = 0

    fun recordTouchNote(
        noteName: String,
        frequencyHz: Float,
        trackIndex: Int = _session.value.activeTrack,
        stepIndex: Int = (_session.value.events.count { it.trackIndex == trackIndex }) % 16,
        patch: QazOcarinaSynthPatch = _session.value.activePatch,
    ): QazOcarinaLoopSession {
        val safeTrack = trackIndex.coerceIn(1, 3)
        val safeStep = stepIndex.coerceIn(0, 15)
        val event = QazOcarinaLoopNoteEvent(
            trackIndex = safeTrack,
            stepIndex = safeStep,
            noteName = noteName.trim().uppercase(Locale.US),
            frequencyHz = frequencyHz.coerceIn(120f, 3200f),
            patchId = patch.id,
        )
        val cur = _session.value
        val updated = cur.copy(
            activeTrack = safeTrack,
            activePatch = patch,
            events = cur.events.filterNot { it.trackIndex == safeTrack && it.stepIndex == safeStep } + event,
            touchOnlyNoMicVerified = true,
            rawAudioFilesPersisted = 0,
        )
        _session.value = updated
        return updated
    }

    fun selectTrackAndPatch(trackIndex: Int, patch: QazOcarinaSynthPatch): QazOcarinaLoopSession {
        val updated = _session.value.copy(
            activeTrack = trackIndex.coerceIn(1, 3),
            activePatch = patch,
        )
        _session.value = updated
        return updated
    }

    fun clearSession(sessionName: String = "Nebula Sketch", bpm: Int = 108): QazOcarinaLoopSession {
        val fresh = QazOcarinaLoopSession(sessionName = sessionName, bpm = bpm.coerceIn(60, 200))
        _session.value = fresh
        return fresh
    }

    fun saveLoopJson(context: Context, session: QazOcarinaLoopSession = _session.value): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), LOOPS_SUBDIR)
        dir.mkdirs()
        val slug = session.sessionName.lowercase(Locale.US).replace(Regex("[^a-z0-9_-]+"), "_").ifBlank { "loop" }
        val target = File(dir, "$slug.qazloop.json")
        val arr = JSONArray()
        session.events.sortedWith(compareBy<QazOcarinaLoopNoteEvent> { it.trackIndex }.thenBy { it.stepIndex }).forEach { e ->
            arr.put(
                JSONObject()
                    .put("trackIndex", e.trackIndex)
                    .put("stepIndex", e.stepIndex)
                    .put("noteName", e.noteName)
                    .put("frequencyHz", e.frequencyHz.toDouble())
                    .put("patchId", e.patchId)
                    .put("velocity", e.velocity.toDouble())
            )
        }
        val root = JSONObject()
            .put("schema", "qaz.ocarina.loop.v1")
            .put("sessionName", session.sessionName)
            .put("bpm", session.bpm)
            .put("touchOnlyNoMicVerified", true)
            .put("rawAudioFilesPersisted", 0)
            .put("events", arr)
        target.writeText(root.toString(2), Charsets.UTF_8)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.OCARINA,
            action = "ocarina_loop_save",
            summary = "Saved symbolic Ocarina loop '${target.name}' (${session.events.size} notes, 0 raw audio files)",
            outcome = "OK",
        )
        return target
    }

    fun loadLoopJson(file: File): QazOcarinaLoopSession? = runCatching {
        val root = JSONObject(file.readText(Charsets.UTF_8))
        val arr = root.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    QazOcarinaLoopNoteEvent(
                        trackIndex = o.optInt("trackIndex", 1).coerceIn(1, 3),
                        stepIndex = o.optInt("stepIndex", 0).coerceIn(0, 15),
                        noteName = o.optString("noteName", "C5"),
                        frequencyHz = o.optDouble("frequencyHz", 523.25).toFloat(),
                        patchId = o.optString("patchId", QazOcarinaSynthPatch.CERAMIC_VESSEL.id),
                        velocity = o.optDouble("velocity", 0.85).toFloat(),
                    )
                )
            }
        }
        val loaded = QazOcarinaLoopSession(
            sessionName = root.optString("sessionName", file.nameWithoutExtension),
            bpm = root.optInt("bpm", 108),
            events = events,
            touchOnlyNoMicVerified = true,
            rawAudioFilesPersisted = 0,
        )
        _session.value = loaded
        loaded
    }.getOrNull()

    fun evaluateScaleStep(
        scale: QazOcarinaTrainerScale,
        playedNote: String,
        playedHz: Float,
    ): QazScaleDrillEvaluation {
        val idx = drillStepIndex % scale.notes.size
        val (targetNote, targetHz) = scale.notes[idx]
        val cents = if (playedHz > 0f && targetHz > 0f) {
            ((1200.0 * ln((playedHz / targetHz).toDouble())) / ln(2.0)).toInt()
        } else {
            999
        }
        val hit = playedNote.equals(targetNote, ignoreCase = true) || abs(cents) <= 25
        drillAttempts++
        if (hit) {
            drillHits++
            drillStreak++
            drillStepIndex = (idx + 1) % scale.notes.size
        } else {
            drillStreak = 0
        }
        val accuracy = if (drillAttempts > 0) (drillHits * 100) / drillAttempts else 0
        return QazScaleDrillEvaluation(
            scale = scale,
            targetNote = targetNote,
            targetHz = targetHz,
            playedNote = playedNote.uppercase(Locale.US),
            playedHz = playedHz,
            centsDelta = cents,
            hit = hit,
            nextStepIndex = drillStepIndex,
            streakCount = drillStreak,
            accuracyPct = accuracy,
        )
    }

    fun resetScaleTrainer() {
        drillStepIndex = 0
        drillAttempts = 0
        drillHits = 0
        drillStreak = 0
    }

    fun exportScaleAndLoopPattern(
        context: Context,
        scale: QazOcarinaTrainerScale,
        session: QazOcarinaLoopSession = _session.value,
    ): File {
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), PATTERNS_SUBDIR)
        dir.mkdirs()
        val outFile = File(dir, "${scale.id}_pattern.txt")
        val notation = buildString {
            appendLine("# QAZ Bubble Ocarina Offline Pattern Export (Qphase 27)")
            appendLine("Scale : ${scale.displayName} (${scale.notes.joinToString(" - ") { "${it.first}(${it.second}Hz)" }})")
            appendLine("Loop  : ${session.sessionName} @ ${session.bpm} BPM · ${session.events.size} symbolic notes · 0 raw audio files")
            (1..3).forEach { track ->
                val row = (0 until 16).joinToString(" ") { step ->
                    session.events.firstOrNull { it.trackIndex == track && it.stepIndex == step }?.noteName?.padEnd(3) ?: "..."
                }
                appendLine("Track $track: $row")
            }
        }
        outFile.writeText(notation, Charsets.UTF_8)
        return outFile
    }

    fun formatCliReport(session: QazOcarinaLoopSession = _session.value): String = buildString {
        appendLine("=== QAZ BUBBLE OCARINA LOOP RECORDER & SCALE TRAINER (Qphase 26–27) ===")
        appendLine("Session : ${session.sessionName} · ${session.bpm} BPM · Active Track=${session.activeTrack}/3 · Patch=${session.activePatch.displayName}")
        appendLine("Privacy : Touch-Only=${session.touchOnlyNoMicVerified} · Raw Audio Persisted=${session.rawAudioFilesPersisted}")
        appendLine("Notes   : ${session.events.size} recorded step(s) across 3 tracks · Patches=${QazOcarinaSynthPatch.entries.size} · Scales=${QazOcarinaTrainerScale.entries.size}")
        append("Usage: qaz-ocarina-studio [status|rec <note> <hz> [track]|patch <id>|save|scale <pentatonic|dorian|chromatic|hirajoshi> [note hz]|export <scale>]")
    }
}
