package com.example.qaz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.qaz.core.QazAudioBus
import com.example.qaz.core.QazAudioBusState
import com.example.qaz.core.QazAudioPlayDecision
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.engines.AmbientNoiseBed
import com.example.qaz.engines.AudioAnalysisStatus
import com.example.qaz.engines.EqPreset
import com.example.qaz.engines.MediaPlayerUiState
import com.example.qaz.engines.VisualizerPowerTier
import com.example.qaz.model.RepeatMode
import com.example.qaz.model.SkullGemsLibraryTab
import com.example.qaz.model.SkullGemsSkin
import com.example.qaz.model.VisualizerStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

@Composable
fun MediaPlayerScreen(
    mediaState: MediaPlayerUiState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onSeekTo: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetVisualizerStyle: (VisualizerStyle) -> Unit,
    onSetRepeatMode: (RepeatMode) -> Unit,
    onToggleShuffle: () -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onToggleEqPanel: () -> Unit,
    onTogglePlaylistPanel: () -> Unit,
    onPickSafAudio: () -> Unit,
    onClearCustomTracks: () -> Unit,
    modifier: Modifier = Modifier,
    onPickSafAudioMulti: () -> Unit = {},
    onPickSafAudioFolder: () -> Unit = {},
    onOpenCodecCodex: () -> Unit = {},
    onCloseCodecCodex: () -> Unit = {},
    onRemoveTrack: (Int) -> Unit = {},
    onSetBassBoost: (Float) -> Unit = {},
    onSetReverbMix: (Float) -> Unit = {},
    onMarkLoopA: () -> Unit = {},
    onMarkLoopB: () -> Unit = {},
    onClearAbLoop: () -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit = {},
    onMoveTrack: (Int, Int) -> Unit = { _, _ -> },
    onSelectSkin: (SkullGemsSkin) -> Unit = {},
    onSelectLibraryTab: (SkullGemsLibraryTab) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onToggleTenBandEq: () -> Unit = {},
    onUpdateEq10Band: (Int, Float) -> Unit = { _, _ -> },
    onSaveCustomEqPreset: (String) -> Unit = {},
    onApplyCustomEqPreset: (String) -> Unit = {},
    onToggleEqAutoGain: () -> Unit = {},
    onSetStereoBalance: (Float) -> Unit = {},
    onToggleMonoFoldDown: () -> Unit = {},
    onSetBitcrushMix: (Float) -> Unit = {},
    onSetAmbientBed: (AmbientNoiseBed) -> Unit = {},
    onPlayNextTrack: (Int) -> Unit = {},
    onDeduplicateQueue: () -> Unit = {},
    onBounceWav: () -> Unit = {},
    onExportM3u: () -> Unit = {},
    onImportM3u: () -> Unit = {},
    onSelectVisualizerPowerTier: (VisualizerPowerTier) -> Unit = {},
    audioBusStates: Map<QazAudioBus, QazAudioBusState> = emptyMap(),
    onToggleAudioBusMute: (QazAudioBus) -> Unit = {},
    onSetAudioBusGain: (QazAudioBus, Float) -> Unit = { _, _ -> },
    onPreviewAuthoredSoundCue: (QazSoundEffect) -> QazAudioPlayDecision? = { null },
    onExportCodecReport: () -> Unit = {},
    onRetryFailedTrack: () -> Unit = {},
    onDismissFailure: () -> Unit = {},
) {
    val track = mediaState.currentTrack
    var openMenu by remember { mutableStateOf<String?>(null) }
    var soundBankSheetOpen by rememberSaveable { mutableStateOf(false) }
    var dspLabSheetOpen by rememberSaveable { mutableStateOf(false) }
    var queueFilter by rememberSaveable { mutableStateOf("") }
    var fullscreenVizOpen by rememberSaveable { mutableStateOf(false) }
    var savePresetDialogOpen by rememberSaveable { mutableStateOf(false) }
    var newPresetName by rememberSaveable { mutableStateOf("My SkullGems EQ") }
    var libraryFilterMode by rememberSaveable { mutableStateOf("All") }
    var codecFilter by rememberSaveable { mutableStateOf("All") }

    val skinAccent = Color(mediaState.skin.accentHex)
    val skinSecondary = Color(mediaState.skin.secondaryHex)
    val skinPanel = Color(mediaState.skin.panelHex)
    val isFav = track != null && track.id in mediaState.favoriteIds

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // SkullGems Studio Dropdown Menu Bar + Skin Picker + Multi-Bus Mixer + Codec Codex Trigger
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, skinAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    MenuChip("Media ▾", "media_menu_media", accent = skinAccent) { openMenu = "media" }
                    DropdownMenu(
                        expanded = openMenu == "media",
                        onDismissRequest = { openMenu = null },
                        containerColor = QazSurfaceElevated,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open Single Audio (SAF)") },
                            leadingIcon = { Icon(Icons.Default.AudioFile, contentDescription = null, tint = skinAccent) },
                            onClick = { openMenu = null; onPickSafAudio() },
                            modifier = Modifier.testTag("media_menu_open_saf"),
                        )
                        DropdownMenuItem(
                            text = { Text("Open Multiple Audio Files (SAF)") },
                            leadingIcon = { Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = QazEmerald) },
                            onClick = { openMenu = null; onPickSafAudioMulti() },
                            modifier = Modifier.testTag("media_menu_open_multi"),
                        )
                        DropdownMenuItem(
                            text = { Text("Import Music Folder Tree (SAF)") },
                            leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = QazAmber) },
                            onClick = { openMenu = null; onPickSafAudioFolder() },
                            modifier = Modifier.testTag("media_menu_open_folder"),
                        )
                        DropdownMenuItem(
                            text = { Text("Bounce Track to 16-bit WAV") },
                            onClick = { openMenu = null; onBounceWav() },
                        )
                        DropdownMenuItem(
                            text = { Text("Import M3U / M3U8 Playlist (SAF)") },
                            onClick = { openMenu = null; onImportM3u() },
                            modifier = Modifier.testTag("media_menu_import_m3u"),
                        )
                        DropdownMenuItem(
                            text = { Text("Export Queue as M3U8") },
                            onClick = { openMenu = null; onExportM3u() },
                        )
                        DropdownMenuItem(
                            text = { Text("Reset 10-Genre Synth Library") },
                            onClick = { openMenu = null; onClearCustomTracks() },
                        )
                    }
                }

                Box {
                    MenuChip("Playback ▾", "media_menu_playback", accent = skinAccent) { openMenu = "playback" }
                    DropdownMenu(
                        expanded = openMenu == "playback",
                        onDismissRequest = { openMenu = null },
                        containerColor = QazSurfaceElevated,
                    ) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            DropdownMenuItem(
                                text = { Text("Speed ${spd}x") },
                                trailingIcon = if (mediaState.playbackSpeed == spd) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = skinAccent) }
                                } else null,
                                onClick = { openMenu = null; onSetSpeed(spd) },
                            )
                        }
                        RepeatMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text("Repeat: ${mode.label}") },
                                trailingIcon = if (mediaState.repeatMode == mode) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = QazEmerald) }
                                } else null,
                                onClick = { openMenu = null; onSetRepeatMode(mode) },
                            )
                        }
                    }
                }

                Box {
                    MenuChip("Visualizer ▾", "media_menu_viz", accent = skinSecondary) { openMenu = "viz" }
                    DropdownMenu(
                        expanded = openMenu == "viz",
                        onDismissRequest = { openMenu = null },
                        containerColor = QazSurfaceElevated,
                    ) {
                        VisualizerStyle.entries.forEach { style ->
                            DropdownMenuItem(
                                text = { Text(style.label) },
                                leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = skinSecondary) },
                                trailingIcon = if (mediaState.visualizerStyle == style) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = skinSecondary) }
                                } else null,
                                onClick = { openMenu = null; onSetVisualizerStyle(style) },
                                modifier = Modifier.testTag("media_viz_option_${style.name.lowercase()}"),
                            )
                        }
                        VisualizerPowerTier.entries.forEach { tier ->
                            DropdownMenuItem(
                                text = { Text("Power: ${tier.label}") },
                                trailingIcon = if (mediaState.visualizerPowerTier == tier) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = QazEmerald) }
                                } else null,
                                onClick = { openMenu = null; onSelectVisualizerPowerTier(tier) },
                                modifier = Modifier.testTag("media_viz_power_${tier.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box {
                    MenuChip("Mixer ▾", "media_menu_mixer", accent = QazEmerald) { openMenu = "mixer" }
                    DropdownMenu(
                        expanded = openMenu == "mixer",
                        onDismissRequest = { openMenu = null },
                        containerColor = QazSurfaceElevated,
                    ) {
                        QazAudioBus.entries.forEach { bus ->
                            val busState = audioBusStates[bus]
                            val muted = busState?.muted ?: false
                            val pct = ((busState?.effectiveGain ?: 1f) * 100f).toInt()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (muted) "${bus.label}: MUTED" else "${bus.label}: ${pct}%",
                                        color = if (muted) QazCoral else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = { onToggleAudioBusMute(bus) },
                                modifier = Modifier.testTag("media_mixer_bus_${bus.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box {
                    MenuChip("EQ Preset ▾", "media_menu_eq", accent = QazViolet) { openMenu = "eq" }
                    DropdownMenu(
                        expanded = openMenu == "eq",
                        onDismissRequest = { openMenu = null },
                        containerColor = QazSurfaceElevated,
                    ) {
                        EqPreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.label) },
                                trailingIcon = if (mediaState.activePresetName == preset.label) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = QazViolet) }
                                } else null,
                                onClick = { openMenu = null; onApplyEqPreset(preset) },
                            )
                        }
                        mediaState.customEqPresets.forEach { custom ->
                            DropdownMenuItem(
                                text = { Text("★ ${custom.name}") },
                                trailingIcon = if (mediaState.activePresetName == custom.name) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = QazAmber) }
                                } else null,
                                onClick = { openMenu = null; onApplyCustomEqPreset(custom.name) },
                            )
                        }
                    }
                }

                Box {
                    MenuChip("Skin ▾", "media_menu_skin", accent = QazAmber) { openMenu = "skin" }
                    DropdownMenu(
                        expanded = openMenu == "skin",
                        onDismissRequest = { openMenu = null },
                        containerColor = QazSurfaceElevated,
                    ) {
                        SkullGemsSkin.entries.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.label) },
                                leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = Color(s.accentHex)) },
                                trailingIcon = if (mediaState.skin == s) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = Color(s.accentHex)) }
                                } else null,
                                onClick = { openMenu = null; onSelectSkin(s) },
                            )
                        }
                    }
                }

                MenuChip("Sound Bank", "media_menu_sound_bank", accent = skinSecondary) {
                    soundBankSheetOpen = !soundBankSheetOpen
                    if (soundBankSheetOpen) dspLabSheetOpen = false
                }

                MenuChip("DSP Lab", "media_menu_dsp_lab", accent = QazAmber) {
                    dspLabSheetOpen = !dspLabSheetOpen
                    if (dspLabSheetOpen) soundBankSheetOpen = false
                }

                MenuChip("Codec Codex", "media_menu_codec", accent = QazEmerald) {
                    onOpenCodecCodex()
                }
            }
        }

        if (soundBankSheetOpen) {
            QazAudioMixerAndSoundBankSheet(
                audioBusStates = audioBusStates,
                accentColor = skinAccent,
                onToggleAudioBusMute = onToggleAudioBusMute,
                onSetAudioBusGain = onSetAudioBusGain,
                onPreviewAuthoredSoundCue = { effect ->
                    onPreviewAuthoredSoundCue(effect) ?: QazAudioPlayDecision(
                        allowed = false,
                        reason = "Audio engine unavailable",
                        priority = com.example.qaz.core.QazSoundPriority.LOW,
                        targetBus = QazAudioBus.UI_CUES,
                        effectiveGain = 0f,
                        shouldDuckMusic = false,
                    )
                },
                onDismiss = { soundBankSheetOpen = false },
            )
        }

        if (dspLabSheetOpen) {
            QazMediaDspAndSoakSheet(
                accentColor = skinAccent,
                onDismiss = { dspLabSheetOpen = false },
            )
        }

        // SkullGems QAZ Music Player v1.0 Header Banner + Mode Switcher
        Surface(
            color = skinPanel,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, skinSecondary.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("skullgems_header_banner"),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.brand_qaz_studio_records_crest),
                            contentDescription = "QAZ Studio Records Inc. Official Crest",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("skullgems_qaz_studio_records_crest"),
                        )
                        Text(
                            text = "SKULLGEMS QAZ MUSIC PLAYER",
                            style = MaterialTheme.typography.labelMedium,
                            color = skinAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Surface(
                        color = skinSecondary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, skinSecondary),
                    ) {
                        Text(
                            text = "v1.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = skinSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                        )
                    }
                }

                // Play Music-inspired View Switcher (Deck / Library / Queue)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkullGemsLibraryTab.entries.forEach { tab ->
                        val selected = mediaState.libraryTab == tab
                        Surface(
                            color = if (selected) skinAccent.copy(alpha = 0.2f) else QazSurface.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) skinAccent else QazBorder),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .clickable { onSelectLibraryTab(tab) }
                                .testTag("media_tab_${tab.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 3.dp)) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) skinAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }

        mediaState.lastPlaybackFailure?.let { failure ->
            Surface(
                color = QazCoral.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("skullgems_playback_failure_banner"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Playback Failed: ${failure.trackTitle} (${failure.reason})",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazCoral,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = failure.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onRetryFailedTrack,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("skullgems_retry_failed_btn"),
                        ) {
                            Text("Retry Track", color = skinAccent, fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = onPickSafAudio,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Reselect File", color = QazEmerald)
                        }
                        TextButton(
                            onClick = onDismissFailure,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Dismiss", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        mediaState.lastImportNotice?.takeIf { it.isNotBlank() }?.let { notice ->
            Surface(
                color = QazEmerald.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("skullgems_import_notice"),
            ) {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.labelSmall,
                    color = QazEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Google Play Music-style Library Browser View (when LIBRARY tab selected)
        if (mediaState.libraryTab == SkullGemsLibraryTab.LIBRARY) {
            Surface(
                color = skinPanel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, skinAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("media_library_browser"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("All", "Favorites", "Recent", "Genres").forEach { mode ->
                            val sel = libraryFilterMode == mode
                            SmallImportBadge(
                                label = if (mode == "Favorites") "★ Favorites (${mediaState.favoriteIds.size})" else mode,
                                accent = if (sel) skinAccent else QazBorder,
                                tag = "media_lib_filter_${mode.lowercase()}",
                            ) { libraryFilterMode = mode }
                        }
                    }

                    val libraryItems = when (libraryFilterMode) {
                        "Favorites" -> mediaState.playlist.withIndex().filter { it.value.id in mediaState.favoriteIds }
                        "Recent" -> mediaState.recentTrackIds.mapNotNull { rid ->
                            mediaState.playlist.withIndex().firstOrNull { it.value.id == rid }
                        }
                        "Genres" -> mediaState.playlist.withIndex().sortedBy { it.value.genre.label }
                        else -> mediaState.playlist.withIndex().toList()
                    }
                    if (libraryItems.isEmpty()) {
                        Text(
                            text = "No tracks match \"$libraryFilterMode\" yet. Tap ★ on any track or press Play!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    } else {
                        libraryItems.forEach { (origIdx, item) ->
                            val fav = item.id in mediaState.favoriteIds
                            Surface(
                                color = QazSurface.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (origIdx == mediaState.currentIndex) skinAccent else QazBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTrack(origIdx) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodyMedium, color = skinAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.artist} · ${item.album} · ${item.genre.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onToggleFavorite(item.id) }, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = if (fav) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Toggle Favorite",
                                            tint = if (fav) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // SkullGems Main Deck Card
        if (mediaState.libraryTab != SkullGemsLibraryTab.QUEUE) {
            Surface(
                color = skinPanel,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, skinAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkullGemsAlbumArtDisc(
                            track = track,
                            isPlaying = mediaState.isPlaying,
                            positionSec = mediaState.positionSec,
                            beatEnergy = mediaState.beatEnergy,
                            accent = skinAccent,
                            secondary = skinSecondary,
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "No Track Loaded",
                                style = MaterialTheme.typography.titleMedium,
                                color = skinAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("media_track_title"),
                            )
                            Text(
                                text = "${track?.artist ?: "QAZ"} · ${track?.album ?: ""} · ${mediaState.visualizerStyle.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (track != null) {
                            IconButton(
                                onClick = { onToggleFavorite(track.id) },
                                modifier = Modifier.size(48.dp).testTag("media_favorite_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Favorite Track",
                                    tint = if (isFav) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        ) {
                            val posStr = formatSec(mediaState.positionSec.toInt())
                            val durStr = formatSec(track?.durationSec ?: 0)
                            Text(
                                text = "$posStr / $durStr",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = QazEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // 12-Mode Real-Time Canvas Visualizer + Fullscreen Trigger
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ModernMusicVisualizerCanvas(
                            mediaState = mediaState,
                            accent = skinAccent,
                            secondary = skinSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(QazSurface.copy(alpha = 0.45f))
                                .clickable {
                                    val styles = VisualizerStyle.entries
                                    val next = styles[(styles.indexOf(mediaState.visualizerStyle) + 1) % styles.size]
                                    onSetVisualizerStyle(next)
                                }
                                .testTag("media_visualizer_canvas"),
                        )
                        IconButton(
                            onClick = { fullscreenVizOpen = true },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(48.dp)
                                .testTag("media_fullscreen_viz_btn"),
                        ) {
                            Icon(
                                Icons.Default.Fullscreen,
                                contentDescription = "Fullscreen Visualizer",
                                tint = skinAccent.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Text(
                        text = mediaState.statusLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = QazAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val channelLabel = if (mediaState.lastAnalysisFrame.isMonoSource) "MONO" else "STEREO"
                    val analysisTone = when (mediaState.analysisStatus) {
                        AudioAnalysisStatus.REAL_PCM_FFT -> QazEmerald
                        AudioAnalysisStatus.PCM_TAP_UNAVAILABLE_FOR_MEDIAPLAYER -> QazAmber
                        AudioAnalysisStatus.STOPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(
                        text = "${mediaState.analysisStatus.label} · ${mediaState.rmsDbFs.toInt()} dBFS RMS · $channelLabel · ${mediaState.dspCapabilities.summary}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = analysisTone,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("media_truth_analysis_strip"),
                    )

                    val totalDur = (track?.durationSec ?: 100).coerceAtLeast(1).toFloat()
                    Box(modifier = Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
                        Slider(
                            value = mediaState.positionSec.coerceIn(0f, totalDur),
                            onValueChange = onSeekTo,
                            valueRange = 0f..totalDur,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("media_seek_slider"),
                        )
                    }

                    // Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onPrevTrack,
                                modifier = Modifier.size(48.dp).testTag("media_prev_btn"),
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Track", tint = skinAccent)
                            }
                            Surface(
                                onClick = onTogglePlayPause,
                                color = if (mediaState.isPlaying) skinSecondary.copy(alpha = 0.24f) else skinAccent.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (mediaState.isPlaying) skinSecondary else skinAccent),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("media_play_pause_btn"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                                        tint = if (mediaState.isPlaying) skinSecondary else skinAccent,
                                    )
                                }
                            }
                            IconButton(
                                onClick = onStop,
                                modifier = Modifier.size(48.dp).testTag("media_stop_btn"),
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = onNextTrack,
                                modifier = Modifier.size(48.dp).testTag("media_next_btn"),
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = skinAccent)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Default.Shuffle,
                                    contentDescription = "Toggle Shuffle",
                                    tint = if (mediaState.shuffleEnabled) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val next = RepeatMode.entries[(RepeatMode.entries.indexOf(mediaState.repeatMode) + 1) % RepeatMode.entries.size]
                                    onSetRepeatMode(next)
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Default.Repeat,
                                    contentDescription = "Cycle Repeat Mode",
                                    tint = if (mediaState.repeatMode != RepeatMode.OFF) skinAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Gain Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "VOL ${(mediaState.volume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(64.dp),
                        )
                        Slider(
                            value = mediaState.volume,
                            onValueChange = onSetVolume,
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${mediaState.playbackSpeed}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazViolet,
                        )
                    }

                    // A-B Loop, Sleep Timer & Bounce Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val loopA = mediaState.loopA
                        val loopB = mediaState.loopB
                        val loopAActive = loopA != null
                        val loopBActive = loopB != null
                        SmallImportBadge(
                            label = if (loopA != null) "A ${formatSec(loopA.toInt())}" else "Mark A",
                            accent = if (loopAActive) QazEmerald else skinAccent,
                            tag = "media_loop_a_btn",
                            onClick = onMarkLoopA,
                        )
                        SmallImportBadge(
                            label = if (loopB != null) "B ${formatSec(loopB.toInt())}" else "Mark B",
                            accent = if (loopBActive) skinSecondary else skinAccent,
                            tag = "media_loop_b_btn",
                            onClick = onMarkLoopB,
                        )
                        if (loopAActive || loopBActive) {
                            SmallImportBadge("Clear A-B", QazCoral, "media_loop_clear_btn", onClearAbLoop)
                        }
                        Box {
                            val sleepLabel = mediaState.sleepRemainingSec?.let { "Sleep ${formatSec(it)}" } ?: "Sleep Off"
                            Surface(
                                color = if (mediaState.sleepRemainingSec != null) QazAmber.copy(alpha = 0.2f) else QazSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (mediaState.sleepRemainingSec != null) QazAmber else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { openMenu = "sleep" }
                                    .testTag("media_sleep_timer_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = "Sleep Timer", tint = QazAmber, modifier = Modifier.size(14.dp))
                                    Text(sleepLabel, style = MaterialTheme.typography.labelSmall, color = QazAmber)
                                }
                            }
                            DropdownMenu(
                                expanded = openMenu == "sleep",
                                onDismissRequest = { openMenu = null },
                                containerColor = QazSurfaceElevated,
                            ) {
                                listOf(null to "Off", 10 to "10 min", 25 to "25 min", 45 to "45 min").forEach { (mins, lbl) ->
                                    DropdownMenuItem(
                                        text = { Text("Sleep: $lbl") },
                                        onClick = { openMenu = null; onSetSleepTimer(mins) },
                                    )
                                }
                            }
                        }
                        SmallImportBadge("Bounce WAV", QazEmerald, "media_bounce_wav_btn", onBounceWav)
                    }
                }
            }
        }

        // Collapsible Winamp 5/10-Band Equalizer & Spatial DSP Panel
        if (mediaState.libraryTab == SkullGemsLibraryTab.DECK) {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .clickable(onClick = onToggleEqPanel)
                            .testTag("media_eq_panel_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Equalizer, contentDescription = "Equalizer", tint = QazViolet)
                            Text(
                                text = "SKULLGEMS ${if (mediaState.tenBandMode) "10-BAND" else "5-BAND"} DSP EQ · ${mediaState.activePresetName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = QazViolet,
                            )
                        }
                        Icon(
                            imageVector = if (mediaState.eqExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Equalizer Panel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = mediaState.eqExpanded) {
                        val labels5 = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
                        val labels10 = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
                        val activeLabels = if (mediaState.tenBandMode) labels10 else labels5
                        val activeGains = if (mediaState.tenBandMode) mediaState.eqBands10Db else mediaState.eqBandsDb

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SmallImportBadge(
                                    label = if (mediaState.tenBandMode) "Mode: 10-Band" else "Mode: 5-Band",
                                    accent = QazViolet,
                                    tag = "media_eq_band_mode_btn",
                                    onClick = onToggleTenBandEq,
                                )
                                SmallImportBadge(
                                    label = if (mediaState.eqAutoGainEnabled) "Auto-Gain: ON" else "Auto-Gain: OFF",
                                    accent = if (mediaState.eqAutoGainEnabled) QazEmerald else QazBorder,
                                    tag = "media_eq_autogain_btn",
                                    onClick = onToggleEqAutoGain,
                                )
                                SmallImportBadge(
                                    label = if (mediaState.monoFoldDown) "Mono: ON" else "Stereo",
                                    accent = if (mediaState.monoFoldDown) QazAmber else skinAccent,
                                    tag = "media_mono_btn",
                                    onClick = onToggleMonoFoldDown,
                                )
                                SmallImportBadge(
                                    label = "Save Preset",
                                    accent = skinAccent,
                                    tag = "media_save_preset_btn",
                                    onClick = { savePresetDialogOpen = true },
                                )
                            }

                            activeLabels.forEachIndexed { idx, hz ->
                                val gain = activeGains.getOrElse(idx) { 0f }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(hz, style = MaterialTheme.typography.labelSmall, color = skinAccent, modifier = Modifier.width(48.dp))
                                    Slider(
                                        value = gain,
                                        onValueChange = { if (mediaState.tenBandMode) onUpdateEq10Band(idx, it) else onUpdateEqBand(idx, it) },
                                        valueRange = -12f..12f,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${if (gain >= 0) "+" else ""}${gain.toInt()}dB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazAmber,
                                        modifier = Modifier.width(42.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Bass", style = MaterialTheme.typography.labelSmall, color = skinSecondary, modifier = Modifier.width(48.dp))
                                Slider(
                                    value = mediaState.bassBoost,
                                    onValueChange = onSetBassBoost,
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f).testTag("media_bass_slider"),
                                )
                                Text(
                                    text = "${(mediaState.bassBoost * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = skinSecondary,
                                    modifier = Modifier.width(42.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Reverb", style = MaterialTheme.typography.labelSmall, color = QazEmerald, modifier = Modifier.width(48.dp))
                                Slider(
                                    value = mediaState.reverbMix,
                                    onValueChange = onSetReverbMix,
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f).testTag("media_reverb_slider"),
                                )
                                Text(
                                    text = "${(mediaState.reverbMix * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazEmerald,
                                    modifier = Modifier.width(42.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Pan L/R", style = MaterialTheme.typography.labelSmall, color = skinAccent, modifier = Modifier.width(48.dp))
                                Slider(
                                    value = mediaState.stereoBalance,
                                    onValueChange = onSetStereoBalance,
                                    valueRange = -1f..1f,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (kotlin.math.abs(mediaState.stereoBalance) < 0.08f) "CTR" else "${(mediaState.stereoBalance * 100).toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = skinAccent,
                                    modifier = Modifier.width(42.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Crunch", style = MaterialTheme.typography.labelSmall, color = QazCoral, modifier = Modifier.width(48.dp))
                                Slider(
                                    value = mediaState.bitcrushMix,
                                    onValueChange = onSetBitcrushMix,
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${(mediaState.bitcrushMix * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QazCoral,
                                    modifier = Modifier.width(42.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AmbientNoiseBed.entries.forEach { bed ->
                                    SmallImportBadge(
                                        label = bed.label,
                                        accent = if (mediaState.ambientBed == bed) QazEmerald else QazBorder,
                                        tag = "media_bed_${bed.name.lowercase()}",
                                        onClick = { onSetAmbientBed(bed) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Playlist Queue Panel with Multi-File, Folder Import, Play Next, M3U & Deduplication
        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .clickable(onClick = onTogglePlaylistPanel)
                        .testTag("media_playlist_panel_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Playlist", tint = QazEmerald)
                        Text(
                            text = "QUEUE (${mediaState.playlist.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazEmerald,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SmallImportBadge("+ File", skinAccent, "media_add_saf_btn", onPickSafAudio)
                        SmallImportBadge("+ Multi", QazEmerald, "media_add_multi_btn", onPickSafAudioMulti)
                        SmallImportBadge("+ Folder", QazAmber, "media_add_folder_btn", onPickSafAudioFolder)
                        Icon(
                            imageVector = if (mediaState.playlistExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Playlist Panel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AnimatedVisibility(visible = mediaState.playlistExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SmallImportBadge("Export M3U8", QazEmerald, "media_export_m3u_btn", onExportM3u)
                            SmallImportBadge("Dedupe", QazViolet, "media_dedupe_queue_btn", onDeduplicateQueue)
                        }
                        OutlinedTextField(
                            value = queueFilter,
                            onValueChange = { queueFilter = it },
                            placeholder = { Text("Filter queue tracks, artists, or genre...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("media_queue_filter_input"),
                        )
                        val filterTrim = queueFilter.trim()
                        mediaState.playlist.forEachIndexed { idx, item ->
                            val matchesFilter = filterTrim.isEmpty() ||
                                item.title.contains(filterTrim, ignoreCase = true) ||
                                item.artist.contains(filterTrim, ignoreCase = true) ||
                                item.genre.label.contains(filterTrim, ignoreCase = true)
                            if (!matchesFilter) return@forEachIndexed
                            val active = idx == mediaState.currentIndex
                            val fav = item.id in mediaState.favoriteIds
                            Surface(
                                color = if (active) skinAccent.copy(alpha = 0.16f) else QazTerminalBg.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (active) skinAccent else QazBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { onSelectTrack(idx) }
                                    .testTag("media_playlist_item_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "${idx + 1}. ${item.title}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                color = if (active) skinAccent else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Surface(
                                                color = QazViolet.copy(alpha = 0.18f),
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = if (item.safUri != null) item.codecMime.substringAfter('/').uppercase() else item.genre.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = QazViolet,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${item.artist} · ${item.bitrateLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = formatSec(item.durationSec),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (active) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    IconButton(
                                        onClick = { onToggleFavorite(item.id) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (fav) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Favorite ${item.title}",
                                            tint = if (fav) QazAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    if (!active && mediaState.playlist.size > 1) {
                                        SmallImportBadge("Next", skinSecondary, "media_play_next_$idx") {
                                            onPlayNextTrack(idx)
                                        }
                                    }
                                    if (mediaState.playlist.size > 1) {
                                        IconButton(
                                            onClick = { onMoveTrack(idx, -1) },
                                            enabled = idx > 0,
                                            modifier = Modifier.size(48.dp).testTag("media_move_up_$idx"),
                                        ) {
                                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = skinAccent, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onMoveTrack(idx, +1) },
                                            enabled = idx < mediaState.playlist.lastIndex,
                                            modifier = Modifier.size(48.dp).testTag("media_move_down_$idx"),
                                        ) {
                                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = skinAccent, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onRemoveTrack(idx) },
                                            modifier = Modifier.size(48.dp).testTag("media_remove_track_$idx"),
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove ${item.title}", tint = QazCoral, modifier = Modifier.size(18.dp))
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

    if (fullscreenVizOpen) {
        FullscreenVisualizerDialog(
            mediaState = mediaState,
            accent = skinAccent,
            secondary = skinSecondary,
            onCycleStyle = {
                val styles = VisualizerStyle.entries
                val next = styles[(styles.indexOf(mediaState.visualizerStyle) + 1) % styles.size]
                onSetVisualizerStyle(next)
            },
            onDismiss = { fullscreenVizOpen = false },
        )
    }

    if (savePresetDialogOpen) {
        AlertDialog(
            onDismissRequest = { savePresetDialogOpen = false },
            title = { Text("Save Custom 10-Band EQ Preset") },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCustomEqPreset(newPresetName)
                        savePresetDialogOpen = false
                    }
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { savePresetDialogOpen = false }) { Text("Cancel") }
            },
        )
    }

    if (mediaState.codecDialogOpen) {
        AlertDialog(
            onDismissRequest = onCloseCodecCodex,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = QazEmerald)
                    Text("SkullGems Codec Codex", modifier = Modifier.testTag("media_codec_dialog"))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("All", "Supported", "Lossless", "Lossy").forEach { cat ->
                            SmallImportBadge(
                                label = cat,
                                accent = if (codecFilter == cat) skinAccent else QazBorder,
                                tag = "codec_filter_${cat.lowercase()}",
                            ) { codecFilter = cat }
                        }
                    }
                    val filteredCodecs = mediaState.codecCodex.filter { c ->
                        when (codecFilter) {
                            "Supported" -> c.supportedByDevice
                            "Lossless" -> c.category.equals("Lossless", true) || c.category.equals("Uncompressed", true)
                            "Lossy" -> c.category.equals("Lossy", true)
                            else -> true
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredCodecs, key = { it.mimeType }) { codec ->
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (codec.supportedByDevice) QazEmerald.copy(alpha = 0.55f) else QazBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(codec.formatName, style = MaterialTheme.typography.labelMedium, color = skinAccent, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${if (codec.supportedByDevice) "SUPPORTED" else "LIMITED"} · ${if (codec.hardwareAccelerated) "HW" else "SW"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (codec.supportedByDevice) QazEmerald else QazAmber,
                                        )
                                    }
                                    Text("${codec.mimeType} · ${codec.extensions}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = skinSecondary)
                                    Text("${codec.sampleRatesSummary} · ${codec.bitrateSummary}", style = MaterialTheme.typography.labelSmall, color = QazViolet)
                                    Text(codec.decodersSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(codec.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onExportCodecReport) { Text("Export Report") }
            },
            confirmButton = {
                TextButton(onClick = onCloseCodecCodex, modifier = Modifier.testTag("media_codec_close_btn")) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun SmallImportBadge(
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .sizeIn(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        }
    }
}

@Composable
private fun MenuChip(
    label: String,
    testTag: String,
    accent: Color = Color(0xFF23D6FFL),
    onClick: () -> Unit,
) {
    Surface(
        color = QazTerminalBg.copy(alpha = 0.55f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = accent)
        }
    }
}

private fun formatSec(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val mins = s / 60
    val rem = s % 60
    return "%02d:%02d".format(mins, rem)
}
