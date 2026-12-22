package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.OcarinaOctave
import com.example.qaz.companion.OcarinaScaleMode
import com.example.qaz.companion.OcarinaTimbre
import com.example.qaz.companion.QazBubbleOcarinaEngine
import com.example.qaz.companion.QazBubbleOcarinaState
import com.example.qaz.model.QazIconPackId
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-screen interactive QAZ Bubble Ocarina Studio instrument (Phase 9E Upgrade).
 *
 * Preserves all privacy & security invariants:
 * - Touch-Only Mode active by default (zero `RECORD_AUDIO` permission needed).
 * - Opt-in Microphone Breath computes only short-lived local amplitude envelope in RAM.
 * - Phrase recording captures symbolic note metadata (`OcarinaRecordedNote`) only; 0 raw audio files persisted.
 */
@Composable
fun QazBubbleOcarinaOverlay(
    reducedMotion: Boolean,
    audioEnabled: Boolean,
    activeIconPack: QazIconPackId = QazIconPackId.NEBULA_GLASS_MEDALLION,
    onPlayOcarinaTone: (
        frequencyHz: Float,
        breathIntensity: Float,
        timbre: OcarinaTimbre,
        durationMs: Int,
        vibratoEnabled: Boolean,
    ) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        com.example.qaz.modular.QazIconAtlasPackCoordinator.syncPersistedAppearanceAndMood(context)
    }
    val atlasAppearance by com.example.qaz.modular.QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
    val selectedStyleEntry = remember(atlasAppearance.selectedMascotStyleAssetId) {
        runCatching {
            com.example.qaz.modular.QazIconAtlasPackCoordinator.getOrLoadAtlasCatalog(context).second
                .firstOrNull { it.assetId == atlasAppearance.selectedMascotStyleAssetId }
        }.getOrNull()
    }
    var ocarinaState by remember { mutableStateOf(QazBubbleOcarinaState()) }
    var simulatedBreathLevel by rememberSaveable { mutableFloatStateOf(0.76f) }
    var isReplayingPhrase by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(onBack = onClose)

    val holes = remember(ocarinaState.scaleMode) {
        QazBubbleOcarinaEngine.holesForScale(ocarinaState.scaleMode)
    }
    val activeMelody = remember(ocarinaState.practicePhraseIndex) {
        QazBubbleOcarinaEngine.activeMelody(ocarinaState)
    }
    val expectedNote = activeMelody.notes[ocarinaState.practiceStepIndex.mod(activeMelody.notes.size)]
    val timbreColor = Color(ocarinaState.timbre.accentHex)

    fun fireHole(holeId: String) {
        val next = QazBubbleOcarinaEngine.triggerTouchNote(ocarinaState, holeId)
        ocarinaState = next
        com.example.qaz.modular.QazIconAtlasPackCoordinator.applyGameplayEventToMoodAndFx(
            context = context,
            eventKind = "ocarina_note",
        )
        if (audioEnabled) {
            val intensity = if (next.breathConfig.microphoneBreathEnabled) {
                next.currentBreathIntensity.coerceAtLeast(0.45f)
            } else {
                0.86f
            }
            onPlayOcarinaTone(
                next.activeFrequencyHz,
                intensity,
                next.timbre,
                next.sustainDurationMs,
                next.vibratoEnabled,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF2050814))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("qaz_bubble_ocarina_studio_overlay"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header Bar
                Surface(
                    color = QazTerminalBg.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, timbreColor.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QazAtlasCroppedSpriteAvatar(
                                entry = selectedStyleEntry,
                                borderColor = timbreColor,
                                size = 42.dp,
                                testTagId = "ocarina_studio_mascot_style_sprite",
                            )
                            Column {
                                Text(
                                    text = "QAZ Bubble Ocarina Studio · ${atlasAppearance.selectedMascotStyleName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = timbreColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = ocarinaState.statusBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("studio_ocarina_status_banner"),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (ocarinaState.micIndicatorVisible) {
                                Surface(
                                    color = QazAmber.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazAmber),
                                    modifier = Modifier.testTag("studio_ocarina_mic_badge"),
                                ) {
                                    Text(
                                        text = "MIC ENV ONLY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazAmber,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("studio_ocarina_close_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Bubble Ocarina Studio",
                                    tint = QazCoral,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                // Sculpted Ceramic/Glass Ocarina Acoustic Chamber Canvas
                OcarinaVesselAcousticCanvas(
                    state = ocarinaState,
                    activeColor = Color(
                        holes.firstOrNull { it.holeId == ocarinaState.activeHoleId }?.colorHex
                            ?: ocarinaState.timbre.accentHex,
                    ),
                    packRimColor = Color(activeIconPack.rimGlowHex),
                    reducedMotion = reducedMotion,
                )

                // Tactile Bubble Note Holes Vessel Deck
                Surface(
                    color = QazSurface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Finger Holes · ${ocarinaState.scaleMode.label} (${ocarinaState.octave.label})",
                                style = MaterialTheme.typography.labelLarge,
                                color = QazCyan,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "0 Audio Files Stored",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = QazEmerald,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            holes.forEach { hole ->
                                val isPlaying = ocarinaState.activeHoleId == hole.holeId
                                val isTarget = hole.noteName.equals(expectedNote, ignoreCase = true)
                                val holeColor = Color(hole.colorHex)
                                Surface(
                                    onClick = { fireHole(hole.holeId) },
                                    color = if (isPlaying) holeColor.copy(alpha = 0.34f) else QazTerminalBg,
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        width = if (isPlaying || isTarget) 2.5.dp else 1.2.dp,
                                        color = if (isTarget && !isPlaying) QazEmerald else holeColor,
                                    ),
                                    modifier = Modifier
                                        .size(62.dp)
                                        .semantics {
                                            contentDescription = "Play Ocarina note ${hole.noteName} ${hole.solfegeLabel}"
                                        }
                                        .testTag("studio_ocarina_hole_${hole.holeId}"),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(4.dp),
                                    ) {
                                        Text(
                                            text = hole.noteName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = holeColor,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = hole.solfegeLabel.substringBefore(" ·"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isTarget) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        // Timbre Selector
                        Text(
                            text = "Instrument Timbre",
                            style = MaterialTheme.typography.labelMedium,
                            color = timbreColor,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OcarinaTimbre.entries.forEach { timbre ->
                                val selected = ocarinaState.timbre == timbre
                                val chipColor = Color(timbre.accentHex)
                                Surface(
                                    onClick = { ocarinaState = QazBubbleOcarinaEngine.selectTimbre(ocarinaState, timbre) },
                                    color = if (selected) chipColor.copy(alpha = 0.22f) else QazTerminalBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) chipColor else QazBorder),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("studio_ocarina_timbre_${timbre.name.lowercase()}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = timbre.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) chipColor else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = timbre.badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        // Scale + Octave Selectors
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OcarinaScaleMode.entries.forEach { scale ->
                                val selected = ocarinaState.scaleMode == scale
                                Surface(
                                    onClick = { ocarinaState = QazBubbleOcarinaEngine.selectScaleMode(ocarinaState, scale) },
                                    color = if (selected) QazMagenta.copy(alpha = 0.20f) else QazTerminalBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("studio_ocarina_scale_${scale.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                        Text(
                                            text = scale.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OcarinaOctave.entries.forEach { oct ->
                                val selected = ocarinaState.octave == oct
                                Surface(
                                    onClick = { ocarinaState = QazBubbleOcarinaEngine.selectOctave(ocarinaState, oct) },
                                    color = if (selected) QazCyan.copy(alpha = 0.22f) else QazTerminalBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("studio_ocarina_octave_${oct.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                        Text(
                                            text = oct.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        // Vibrato & Sustain Shaping
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sustain Envelope: ${ocarinaState.sustainDurationMs} ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazCyan,
                                )
                                Slider(
                                    value = ocarinaState.sustainDurationMs.toFloat(),
                                    onValueChange = { ms ->
                                        ocarinaState = QazBubbleOcarinaEngine.setSustainDuration(ocarinaState, ms.toInt())
                                    },
                                    valueRange = 160f..440f,
                                    modifier = Modifier.testTag("studio_ocarina_sustain_slider"),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Vibrato", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                                Switch(
                                    checked = ocarinaState.vibratoEnabled,
                                    onCheckedChange = { enabled ->
                                        ocarinaState = QazBubbleOcarinaEngine.setVibratoEnabled(ocarinaState, enabled)
                                    },
                                    modifier = Modifier.testTag("studio_ocarina_vibrato_switch"),
                                )
                            }
                        }
                    }
                }

                // Guided Song Tutor + Symbolic Phrase Sequencer
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            GuidedSongTutorCard(
                                ocarinaState = ocarinaState,
                                expectedNote = expectedNote,
                                onSwitchMelody = {
                                    ocarinaState = QazBubbleOcarinaEngine.cyclePracticeMelody(ocarinaState)
                                },
                                onPlayCue = {
                                    val cueHole = QazBubbleOcarinaEngine.holesForScale(ocarinaState.scaleMode)
                                        .firstOrNull { it.noteName.equals(expectedNote, ignoreCase = true) }
                                        ?: QazBubbleOcarinaEngine.bubbleHoles.firstOrNull { it.noteName.equals(expectedNote, ignoreCase = true) }
                                        ?: holes.first()
                                    fireHole(cueHole.holeId)
                                },
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            SymbolicPhraseRecorderCard(
                                ocarinaState = ocarinaState,
                                isReplayingPhrase = isReplayingPhrase,
                                onToggleRecord = {
                                    ocarinaState = QazBubbleOcarinaEngine.togglePhraseRecording(ocarinaState)
                                },
                                onReplayPhrase = {
                                    if (!isReplayingPhrase && ocarinaState.recordedNotes.isNotEmpty()) {
                                        isReplayingPhrase = true
                                        coroutineScope.launch {
                                            val notesToPlay = ocarinaState.recordedNotes.toList()
                                            for (item in notesToPlay) {
                                                if (!isReplayingPhrase) break
                                                ocarinaState = ocarinaState.copy(
                                                    activeHoleId = item.holeId,
                                                    activeFrequencyHz = item.frequencyHz,
                                                    pulseSequenceId = ocarinaState.pulseSequenceId + 1,
                                                    statusBanner = "Replaying symbolic note ${item.noteName} (${item.timbre.label})",
                                                )
                                                if (audioEnabled) {
                                                    onPlayOcarinaTone(
                                                        item.frequencyHz,
                                                        item.breathIntensity,
                                                        item.timbre,
                                                        item.durationMs,
                                                        ocarinaState.vibratoEnabled,
                                                    )
                                                }
                                                delay(240L)
                                            }
                                            isReplayingPhrase = false
                                        }
                                    }
                                },
                                onClear = {
                                    isReplayingPhrase = false
                                    ocarinaState = QazBubbleOcarinaEngine.clearRecordedPhrase(ocarinaState)
                                },
                            )
                        }
                    }
                } else {
                    GuidedSongTutorCard(
                        ocarinaState = ocarinaState,
                        expectedNote = expectedNote,
                        onSwitchMelody = {
                            ocarinaState = QazBubbleOcarinaEngine.cyclePracticeMelody(ocarinaState)
                        },
                        onPlayCue = {
                            val cueHole = QazBubbleOcarinaEngine.holesForScale(ocarinaState.scaleMode)
                                .firstOrNull { it.noteName.equals(expectedNote, ignoreCase = true) }
                                ?: QazBubbleOcarinaEngine.bubbleHoles.firstOrNull { it.noteName.equals(expectedNote, ignoreCase = true) }
                                ?: holes.first()
                            fireHole(cueHole.holeId)
                        },
                    )
                    SymbolicPhraseRecorderCard(
                        ocarinaState = ocarinaState,
                        isReplayingPhrase = isReplayingPhrase,
                        onToggleRecord = {
                            ocarinaState = QazBubbleOcarinaEngine.togglePhraseRecording(ocarinaState)
                        },
                        onReplayPhrase = {
                            if (!isReplayingPhrase && ocarinaState.recordedNotes.isNotEmpty()) {
                                isReplayingPhrase = true
                                coroutineScope.launch {
                                    val notesToPlay = ocarinaState.recordedNotes.toList()
                                    for (item in notesToPlay) {
                                        if (!isReplayingPhrase) break
                                        ocarinaState = ocarinaState.copy(
                                            activeHoleId = item.holeId,
                                            activeFrequencyHz = item.frequencyHz,
                                            pulseSequenceId = ocarinaState.pulseSequenceId + 1,
                                            statusBanner = "Replaying symbolic note ${item.noteName} (${item.timbre.label})",
                                        )
                                        if (audioEnabled) {
                                            onPlayOcarinaTone(
                                                item.frequencyHz,
                                                item.breathIntensity,
                                                item.timbre,
                                                item.durationMs,
                                                ocarinaState.vibratoEnabled,
                                            )
                                        }
                                        delay(240L)
                                    }
                                    isReplayingPhrase = false
                                }
                            }
                        },
                        onClear = {
                            isReplayingPhrase = false
                            ocarinaState = QazBubbleOcarinaEngine.clearRecordedPhrase(ocarinaState)
                        },
                    )
                }

                // Opt-In Local Breath Envelope Privacy Panel
                Surface(
                    color = QazTerminalBg.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_ocarina_breath_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Opt-In Breath Envelope Control (Off by Default)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = QazAmber,
                                )
                                Text(
                                    text = "Touch-Only needs 0 permissions. RAM envelope buffers are zeroed immediately (${ocarinaState.rawAudioFilesPersistedCount} raw files stored).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = ocarinaState.breathConfig.microphoneBreathEnabled,
                                onCheckedChange = { optIn ->
                                    ocarinaState = QazBubbleOcarinaEngine.setMicrophoneBreathControl(
                                        state = ocarinaState,
                                        userOptIn = optIn,
                                        permissionGranted = optIn,
                                    )
                                },
                                modifier = Modifier.testTag("studio_ocarina_breath_switch"),
                            )
                        }

                        if (ocarinaState.breathConfig.microphoneBreathEnabled) {
                            LinearProgressIndicator(
                                progress = { ocarinaState.currentBreathIntensity.coerceIn(0f, 1f) },
                                color = QazAmber,
                                trackColor = QazSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .testTag("studio_ocarina_breath_meter"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Slider(
                                    value = simulatedBreathLevel,
                                    onValueChange = { level ->
                                        simulatedBreathLevel = level
                                        val amplitude = (level * 22_000f).toInt().coerceIn(0, 28_000).toShort()
                                        val ramSamples = ShortArray(128) { amplitude }
                                        val env = QazBubbleOcarinaEngine.computeInMemoryBreathEnvelope(
                                            pcmBuffer = ramSamples,
                                            config = ocarinaState.breathConfig,
                                            previousIntensity = ocarinaState.currentBreathIntensity,
                                        )
                                        ocarinaState = ocarinaState.copy(currentBreathIntensity = env)
                                    },
                                    valueRange = 0.05f..1.0f,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(
                                    onClick = {
                                        val amplitude = (simulatedBreathLevel * 22_000f).toInt().coerceIn(800, 28_000).toShort()
                                        val ramSamples = ShortArray(128) { amplitude }
                                        val env = QazBubbleOcarinaEngine.computeInMemoryBreathEnvelope(
                                            pcmBuffer = ramSamples,
                                            config = ocarinaState.breathConfig,
                                            previousIntensity = ocarinaState.currentBreathIntensity,
                                        )
                                        val next = ocarinaState.copy(
                                            currentBreathIntensity = env,
                                            pulseSequenceId = ocarinaState.pulseSequenceId + 1,
                                        )
                                        ocarinaState = next
                                        val freq = next.activeFrequencyHz.takeIf { it > 60f } ?: 523.25f
                                        if (audioEnabled) {
                                            onPlayOcarinaTone(
                                                freq,
                                                env.coerceAtLeast(0.35f),
                                                next.timbre,
                                                next.sustainDurationMs,
                                                next.vibratoEnabled,
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("studio_ocarina_pulse_breath_btn"),
                                ) {
                                    Text("Pulse Breath", color = QazAmber)
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun OcarinaVesselAcousticCanvas(
    state: QazBubbleOcarinaState,
    activeColor: Color,
    packRimColor: Color,
    reducedMotion: Boolean,
) {
    val rippleProgress = remember { Animatable(0f) }
    LaunchedEffect(state.pulseSequenceId, reducedMotion) {
        if (state.pulseSequenceId > 0 && !reducedMotion) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 480))
        } else {
            rippleProgress.snapTo(0f)
        }
    }

    Surface(
        color = Color(0xFF040814),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, packRimColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Sculpted QAZ Bubble Ocarina acoustic vessel showing resonance for ${state.timbre.label}"
            }
            .testTag("studio_ocarina_chamber_canvas"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val centerY = h * 0.52f

                // Ambient nebula core behind ocarina chamber
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeColor.copy(alpha = 0.22f),
                            packRimColor.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.54f, centerY),
                        radius = w * 0.45f,
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.54f, centerY),
                )

                // Sculpted Teardrop Bubble Ocarina Vessel Silhouette
                val shellPath = Path().apply {
                    moveTo(w * 0.08f, centerY - h * 0.09f) // Mouthpiece top
                    lineTo(w * 0.22f, centerY - h * 0.14f)
                    cubicTo(
                        w * 0.36f, centerY - h * 0.42f,
                        w * 0.78f, centerY - h * 0.40f,
                        w * 0.90f, centerY,
                    )
                    cubicTo(
                        w * 0.78f, centerY + h * 0.40f,
                        w * 0.36f, centerY + h * 0.42f,
                        w * 0.22f, centerY + h * 0.14f,
                    )
                    lineTo(w * 0.08f, centerY + h * 0.09f) // Mouthpiece bottom
                    close()
                }
                drawPath(
                    path = shellPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0E1B32),
                            activeColor.copy(alpha = 0.26f),
                            Color(0xFF102240),
                        ),
                        start = Offset(w * 0.1f, 0f),
                        end = Offset(w * 0.9f, h),
                    ),
                )
                drawPath(
                    path = shellPath,
                    color = activeColor.copy(alpha = 0.85f),
                    style = Stroke(width = 3f),
                )

                // Resonant ripple rings when triggered
                val ripple = rippleProgress.value
                if (ripple > 0f && state.activeFrequencyHz > 0f) {
                    val rippleRadius = h * (0.14f + 0.36f * ripple)
                    drawCircle(
                        color = activeColor.copy(alpha = (1f - ripple) * 0.72f),
                        radius = rippleRadius,
                        center = Offset(w * 0.56f, centerY),
                        style = Stroke(width = 3.2f),
                    )
                }

                // Live harmonic waveform inside vessel
                val wavePath = Path()
                val startX = w * 0.24f
                val endX = w * 0.85f
                val amp = if (state.activeFrequencyHz > 0f) {
                    h * (0.07f + 0.11f * state.currentBreathIntensity.coerceIn(0.2f, 1f))
                } else {
                    h * 0.025f
                }
                val cycles = if (state.activeFrequencyHz > 0f) {
                    (state.activeFrequencyHz / 240f).coerceIn(2f, 7f)
                } else {
                    2f
                }
                val phaseOffset = (state.pulseSequenceId * 0.65f)
                val segments = 48
                for (i in 0..segments) {
                    val frac = i / segments.toFloat()
                    val x = startX + (endX - startX) * frac
                    val envelope = sin(PI * frac).toFloat()
                    val y = centerY + sin((frac * cycles * 2f * PI.toFloat()) + phaseOffset) * amp * envelope
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                drawPath(
                    path = wavePath,
                    color = activeColor,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round),
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = Color(0xAA070E1E),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, activeColor.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = if (state.activeFrequencyHz > 0f) {
                            "${"%.1f".format(state.activeFrequencyHz)} Hz · ${state.timbre.badgeText}"
                        } else {
                            "${state.timbre.label} · Ready"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = activeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedSongTutorCard(
    ocarinaState: QazBubbleOcarinaState,
    expectedNote: String,
    onSwitchMelody: () -> Unit,
    onPlayCue: () -> Unit,
) {
    val melody = QazBubbleOcarinaEngine.activeMelody(ocarinaState)
    val currentStep = ocarinaState.practiceStepIndex.mod(melody.notes.size)
    Surface(
        color = QazTerminalBg.copy(alpha = 0.88f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_ocarina_tutor_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Guided Song Tutor · ${melody.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = QazEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = melody.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${ocarinaState.practiceAccuracyPercent}% · Clears ${ocarinaState.practiceCompletedCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazAmber,
                )
            }

            // Visual Step Note Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                melody.notes.forEachIndexed { idx, note ->
                    val completed = idx < currentStep
                    val isCurrent = idx == currentStep
                    val pillColor = when {
                        isCurrent -> QazEmerald
                        completed -> QazCyan
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        color = when {
                            isCurrent -> QazEmerald.copy(alpha = 0.24f)
                            completed -> QazCyan.copy(alpha = 0.16f)
                            else -> QazSurface
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, pillColor),
                    ) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = pillColor,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = ocarinaState.lastPracticeFeedback,
                style = MaterialTheme.typography.labelSmall,
                color = QazCyan,
                modifier = Modifier.testTag("studio_ocarina_tutor_feedback"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onSwitchMelody,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("studio_ocarina_switch_melody_btn"),
                ) {
                    Text("Switch Song", color = QazCyan)
                }
                Button(
                    onClick = onPlayCue,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("studio_ocarina_play_cue_btn"),
                ) {
                    Text("Play Cue ($expectedNote)")
                }
            }
        }
    }
}

@Composable
private fun SymbolicPhraseRecorderCard(
    ocarinaState: QazBubbleOcarinaState,
    isReplayingPhrase: Boolean,
    onToggleRecord: () -> Unit,
    onReplayPhrase: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        color = QazTerminalBg.copy(alpha = 0.88f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.50f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_ocarina_recorder_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Symbolic Phrase Sequencer",
                    style = MaterialTheme.typography.labelLarge,
                    color = QazMagenta,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${ocarinaState.recordedNotes.size}/32 notes · 0 audio files",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = QazEmerald,
                )
            }

            Text(
                text = if (ocarinaState.recordedNotes.isEmpty()) {
                    "Tap Record Notes, then tap Ocarina holes to capture a symbolic note pattern in memory."
                } else {
                    "Recorded Pattern: ${ocarinaState.recordedNotes.joinToString(" · ") { it.noteName }}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("studio_ocarina_recorded_stream"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onToggleRecord,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("studio_ocarina_record_btn"),
                ) {
                    Icon(
                        imageVector = if (ocarinaState.isRecordingPhrase) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                        contentDescription = null,
                        tint = if (ocarinaState.isRecordingPhrase) QazCoral else QazMagenta,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (ocarinaState.isRecordingPhrase) "Stop" else "Record",
                        color = if (ocarinaState.isRecordingPhrase) QazCoral else QazMagenta,
                    )
                }
                Button(
                    onClick = onReplayPhrase,
                    enabled = ocarinaState.recordedNotes.isNotEmpty() && !isReplayingPhrase,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("studio_ocarina_replay_btn"),
                ) {
                    Icon(
                        imageVector = if (isReplayingPhrase) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isReplayingPhrase) "Playing..." else "Replay")
                }
                OutlinedButton(
                    onClick = onClear,
                    enabled = ocarinaState.recordedNotes.isNotEmpty() || ocarinaState.isRecordingPhrase,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("studio_ocarina_clear_rec_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Clear recorded phrase",
                        tint = QazCoral,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
