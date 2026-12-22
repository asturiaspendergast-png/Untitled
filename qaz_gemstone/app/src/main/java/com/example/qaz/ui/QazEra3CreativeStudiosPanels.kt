package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.qaz.companion.QazHiddenGemsCampaignAndHangarEngine
import com.example.qaz.companion.QazOcarinaLoopAndScaleEngine
import com.example.qaz.companion.QazOcarinaSynthPatch
import com.example.qaz.companion.QazOcarinaTrainerScale
import com.example.qaz.engines.QazSkullGemsEqAndPlaylistEngine
import com.example.qaz.engines.QazSpectrumThermalTier
import com.example.qaz.messenger.QazMessengerEncryptedVaultEngine
import com.example.qaz.messenger.QazVaultChannelTemplate
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * Era III Part 2 (Qphase 26–32): Bubble Ocarina Loop Recorder & Scale Trainer,
 * Hidden GEMS Multi-Stage Campaign & Ship Hangar, SkullGems 10-Band EQ & Offline Playlists,
 * and QAZ Messenger AES-256-GCM Encrypted Local Notes Vault.
 */
@Composable
fun QazEra3CreativeStudiosCard(
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        "Q26–27 Ocarina",
        "Q28–29 Campaign",
        "Q30–31 SkullGems",
        "Q32 Vault",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("era3_creative_studios_card"),
        shape = RoundedCornerShape(16.dp),
        color = QazSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = "Era III Creative Studios",
                    tint = QazMagenta,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Era III · Creative Studios & Encrypted Vault (Q26–32)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazMagenta,
                    )
                    Text(
                        text = "Touch-Only Ocarina Loops · Campaign Hangar · 10-Band EQ · AES-256-GCM Vault",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("era3_creative_tab_$idx"),
                    )
                }
            }

            when (selectedTab) {
                0 -> QazOcarinaLoopTrainerTab()
                1 -> QazHiddenGemsCampaignHangarTab()
                2 -> QazSkullGemsEqPlaylistTab()
                else -> QazMessengerVaultTab()
            }
        }
    }
}

@Composable
private fun QazOcarinaLoopTrainerTab() {
    val context = LocalContext.current
    val session by QazOcarinaLoopAndScaleEngine.session.collectAsState()
    var activeScaleId by rememberSaveable { mutableStateOf(QazOcarinaTrainerScale.MAJOR_PENTATONIC.id) }
    var statusMsg by remember { mutableStateOf("Touch-Only · 0 raw audio files persisted") }
    val scale = QazOcarinaTrainerScale.fromId(activeScaleId)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_ocarina_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                QazOcarinaSynthPatch.CERAMIC_VESSEL,
                QazOcarinaSynthPatch.CRYSTAL_GLASS,
                QazOcarinaSynthPatch.NEBULA_SYNTH,
                QazOcarinaSynthPatch.STARLIGHT_CHIME,
            ).forEach { patch ->
                FilterChip(
                    selected = session.activePatch == patch,
                    onClick = { QazOcarinaLoopAndScaleEngine.selectTrackAndPatch(session.activeTrack, patch) },
                    label = { Text(patch.displayName, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era3_ocarina_patch_${patch.id}"),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val (note, hz) = scale.notes[session.events.size % scale.notes.size]
                    val next = QazOcarinaLoopAndScaleEngine.recordTouchNote(note, hz)
                    val eval = QazOcarinaLoopAndScaleEngine.evaluateScaleStep(scale, note, hz)
                    statusMsg = "Recorded $note (${next.events.size} steps) · Drill ${eval.accuracyPct}% (streak ${eval.streakCount})"
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_ocarina_record_btn"),
            ) {
                Text("Record Touch Step")
            }
            OutlinedButton(
                onClick = {
                    val loopFile = QazOcarinaLoopAndScaleEngine.saveLoopJson(context)
                    val patFile = QazOcarinaLoopAndScaleEngine.exportScaleAndLoopPattern(context, scale)
                    statusMsg = "Saved ${loopFile.name} & ${patFile.name} (0 raw audio)"
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_ocarina_save_btn"),
            ) {
                Text("Save & Export")
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QazOcarinaTrainerScale.entries.forEach { sc ->
                FilterChip(
                    selected = activeScaleId == sc.id,
                    onClick = { activeScaleId = sc.id },
                    label = { Text(sc.displayName, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era3_ocarina_scale_${sc.id}"),
                )
            }
        }
        Text(
            text = statusMsg,
            style = MaterialTheme.typography.labelSmall,
            color = QazCyan,
            modifier = Modifier.testTag("era3_ocarina_status"),
        )
    }
}

@Composable
private fun QazHiddenGemsCampaignHangarTab() {
    val context = LocalContext.current
    val state by QazHiddenGemsCampaignAndHangarEngine.state.collectAsState()
    var feedback by remember { mutableStateOf("Isolated from real desktop apps · Offline GEM Ledger") }
    val currentStage = QazHiddenGemsCampaignAndHangarEngine.CAMPAIGN_STAGES
        .firstOrNull { it.stageNumber == state.currentStage }
        ?: QazHiddenGemsCampaignAndHangarEngine.CAMPAIGN_STAGES.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_campaign_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.SportsEsports, contentDescription = "Hidden GEMS Campaign Stage", tint = QazCyan)
                    Text(
                        text = "${currentStage.sectorName} · Boss: ${currentStage.bossName}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
                    )
                }
                Text(
                    text = "Offline GEMs: ${state.offlineGemBalance} · Cleared: ${state.highestClearedStage}/5 · Ship: ${state.equippedShipUnlockId}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = QazEmerald,
                    modifier = Modifier.testTag("era3_campaign_summary"),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val next = QazHiddenGemsCampaignAndHangarEngine.recordStageClear(context, currentStage.stageNumber)
                    feedback = "Cleared Stage ${currentStage.stageNumber} (+${currentStage.gemReward} GEMs -> ${next.offlineGemBalance})"
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_campaign_clear_btn"),
            ) {
                Icon(Icons.Outlined.RocketLaunch, contentDescription = "Record stage clear")
                Text("Clear Stage", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    val res = QazHiddenGemsCampaignAndHangarEngine.unlockAndEquipCosmetic(context, "ship_fighter")
                    feedback = res.fold(
                        onSuccess = { "Equipped Starlight Fighter · GEMs=${it.offlineGemBalance}" },
                        onFailure = { it.message ?: "Insufficient GEMs" },
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_hangar_equip_btn"),
            ) {
                Text("Equip Fighter")
            }
        }
        Text(
            text = feedback,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("era3_campaign_feedback"),
        )
    }
}

@Composable
private fun QazSkullGemsEqPlaylistTab() {
    val context = LocalContext.current
    val state by QazSkullGemsEqAndPlaylistEngine.state.collectAsState()
    var exportStatus by remember { mutableStateOf("10-Band ISO Parametric EQ · .m3u + .qazpl.json offline queues") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_skullgems_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QazSkullGemsEqAndPlaylistEngine.BUILT_IN_PRESETS.forEach { preset ->
                FilterChip(
                    selected = state.activeEqPresetId == preset.id,
                    onClick = { QazSkullGemsEqAndPlaylistEngine.applyPreset(context, preset.id) },
                    label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era3_eq_preset_${preset.id}"),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    QazSkullGemsEqAndPlaylistEngine.addTrackToQueue(
                        context = context,
                        title = "Nebula Signal #${state.queue.tracks.size + 1}",
                        uriOrPath = "L4/music/nebula_${state.queue.tracks.size + 1}.wav",
                    )
                    val (m3u, json) = QazSkullGemsEqAndPlaylistEngine.exportPlaylistM3uAndJson(context)
                    exportStatus = "Exported ${m3u.name} & ${json.name} (${state.queue.tracks.size + 1} tracks)"
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_playlist_export_btn"),
            ) {
                Icon(Icons.Outlined.Equalizer, contentDescription = "Add track and export playlist")
                Text("Add & Export M3U", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    val nextTier = when (state.spectrumThermalTier) {
                        QazSpectrumThermalTier.COOL -> QazSpectrumThermalTier.MODERATE
                        QazSpectrumThermalTier.MODERATE -> QazSpectrumThermalTier.SEVERE
                        QazSpectrumThermalTier.SEVERE -> QazSpectrumThermalTier.COOL
                    }
                    QazSkullGemsEqAndPlaylistEngine.setSpectrumThermalTier(context, nextTier)
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_eq_thermal_btn"),
            ) {
                Text("FFT: ${state.spectrumThermalTier.fpsCap}fps")
            }
        }
        Text(
            text = "${state.activeEqPresetId} · ${state.spectrumThermalTier.label} · $exportStatus",
            style = MaterialTheme.typography.labelSmall,
            color = QazAmber,
            modifier = Modifier.testTag("era3_skullgems_status"),
        )
    }
}

@Composable
private fun QazMessengerVaultTab() {
    val context = LocalContext.current
    var selectedTemplateId by rememberSaveable { mutableStateOf(QazVaultChannelTemplate.QPHASE_AUDIT.id) }
    var passphrase by rememberSaveable { mutableStateOf("nebula-vault-2026") }
    var noteBody by rememberSaveable { mutableStateOf("Verified offline AES-256-GCM engineering log.") }
    var entries by remember { mutableStateOf(QazMessengerEncryptedVaultEngine.listMetadata(context)) }
    var vaultStatus by remember { mutableStateOf("AES-256-GCM + PBKDF2WithHmacSHA256 · Zero cloud sync") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("era3_vault_tab_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QazVaultChannelTemplate.entries.forEach { tpl ->
                FilterChip(
                    selected = selectedTemplateId == tpl.id,
                    onClick = {
                        selectedTemplateId = tpl.id
                        noteBody = tpl.scaffoldMarkdown
                    },
                    label = { Text(tpl.title, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("era3_vault_tpl_${tpl.id}"),
                )
            }
        }
        OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("Vault Passphrase (6+ chars)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era3_vault_pass_input"),
        )
        OutlinedTextField(
            value = noteBody,
            onValueChange = { noteBody = it },
            label = { Text("Private Note Content") },
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era3_vault_body_input"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val tpl = QazVaultChannelTemplate.fromId(selectedTemplateId)
                    val res = QazMessengerEncryptedVaultEngine.addEncryptedNote(
                        context = context,
                        passphrase = passphrase,
                        channelTitle = tpl.title,
                        body = noteBody,
                        template = tpl,
                    )
                    entries = QazMessengerEncryptedVaultEngine.listMetadata(context)
                    vaultStatus = res.fold(
                        onSuccess = { "Encrypted [${it.noteId}] (${entries.size} total)" },
                        onFailure = { it.message ?: "Encryption error" },
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_vault_encrypt_btn"),
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = "Encrypt note into local vault")
                Text("Encrypt Note", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    val latest = entries.lastOrNull()
                    vaultStatus = if (latest == null) {
                        "No encrypted notes yet."
                    } else {
                        QazMessengerEncryptedVaultEngine.exportDecryptedMarkdown(context, latest.noteId, passphrase)
                            .fold(
                                onSuccess = { "Decrypted & exported -> ${it.name}" },
                                onFailure = { "Decrypt failed: wrong passphrase or tampered GCM tag" },
                            )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 48.dp)
                    .testTag("era3_vault_export_btn"),
            ) {
                Text("Decrypt & Export")
            }
        }
        Text(
            text = vaultStatus,
            style = MaterialTheme.typography.labelSmall,
            color = if (vaultStatus.startsWith("Decrypt failed")) QazCoral else QazEmerald,
            modifier = Modifier.testTag("era3_vault_status"),
        )
    }
}
