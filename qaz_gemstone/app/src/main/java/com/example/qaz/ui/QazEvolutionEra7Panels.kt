package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazGemsCombatDirectorEngine
import com.example.qaz.engines.QazGemsHangarLoadoutEngine
import com.example.qaz.engines.QazGemsWorkspaceIsolationEngine
import com.example.qaz.engines.QazMessengerEncryptedVaultEngine
import com.example.qaz.engines.QazOcarinaBreathEnvelopeEngine
import com.example.qaz.engines.QazOcarinaPcmSynthEngine
import com.example.qaz.engines.QazOcarinaStudioLooperEngine
import com.example.qaz.engines.QazOrbDampedPhysicsEngine
import com.example.qaz.engines.QazSkullGemsDspPlaylistEngine
import com.example.qaz.engines.QazX11VectorAppletSuiteEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private enum class QazEra7SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0601–0650"),
    PART_2("part2", "Part 2 · 0651–0700"),
}

/**
 * Q Evolution Era 7 (QE.0601–QE.0700 — 100% Complete): Hidden GEMS Arcade, Bubble Ocarina,
 * SkullGems & Creative Suites.
 *
 * Exposes all 10 interactive Era 7 workspace isolation, shuttle combat, hangar loadouts,
 * Companion Orb physics, touch-first PCM ocarina synth, 4-track looper & scale trainer,
 * zero-disk opt-in breath envelope, SkullGems 10-band EQ & queue, offline AES-256-GCM
 * Messenger vault, and native 6-applet X11 vector suite audits with 48dp touch targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra7CreativeArcadeStudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activePart by remember { mutableStateOf(QazEra7SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 7 100% complete (QE.0601–QE.0700 · 10/10 Arcade, Ocarina, SkullGems & Creative pillars) · Run any audit below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era7_creative_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = "Q Evolution Era 7 Hidden GEMS Arcade and Creative Suites",
                        tint = QazMagenta,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 7 · Hidden GEMS, Ocarina & Creative (QE.0601–0700)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 pillars complete · Isolated Arcade, Orb Physics, PCM Ocarina, SkullGems EQ, Vault & X11",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazMagenta.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "700/1000 QE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazMagenta,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazEra7SubPart.entries.forEach { part ->
                    val selected = activePart == part
                    FilterChip(
                        selected = selected,
                        onClick = { activePart = part },
                        label = { Text(part.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazMagenta.copy(alpha = 0.22f),
                            selectedLabelColor = QazMagenta,
                        ),
                    )
                }
            }

            if (activePart == QazEra7SubPart.PART_1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazGemsWorkspaceIsolationEngine.runGemsIsolationAudit(context)
                            consoleOutput = "QE.0601–0610 GEMS Isolation: virtualClone=${rep.virtualCloneIsolated} · " +
                                "realUntouched=${rep.realWorkspaceUntouched} · writeBlocked=${rep.realStorageMutationBlocked} · " +
                                "restoreOk=${rep.cleanExitRestoresSnapshot} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_gemsiso_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazMagenta,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = "Audit Hidden GEMS Zero-Mutation Workspace Isolation",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("GEMS Isolation")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazGemsCombatDirectorEngine.runCombatDirectorAudit()
                            consoleOutput = "QE.0611–0620 Combat Director: collision=${rep.collisionDetectionVerified} · " +
                                "bossPhases=${rep.bossPhaseProgressionVerified} · waves=${rep.waveDirectorScalingVerified} · " +
                                "flashCaps=${rep.flashAndEntityCapsVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_gemscombat_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SportsEsports,
                            contentDescription = "Audit Shuttle Combat Physics and Boss Phase Choreography",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Combat Physics", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazGemsHangarLoadoutEngine.runHangarLoadoutAudit(context)
                            consoleOutput = "QE.0621–0630 Ship Hangar: ships=${rep.catalogShipCount} · " +
                                "gemsGuard=${rep.insufficientGemsBlocked} · unlockEquip=${rep.unlockAndEquipVerified} · " +
                                "atomicSave=${rep.atomicPersistenceVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_gemshangar_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RocketLaunch,
                            contentDescription = "Audit 4K Atlas Bubble Ship Hangar Loadouts and GEM Ledger",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ship Hangar", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazOrbDampedPhysicsEngine.runOrbPhysicsAudit()
                            consoleOutput = "QE.0631–0640 Orb Physics: 4BounceLaser=${rep.wallBounceAnd4BounceTriggerVerified} · " +
                                "dragCapture=${rep.instantDragCaptureZerosVelocity} · sleep0Hz=${rep.dampedSleepStillnessVerified} · " +
                                "boundsOk=${rep.boundsContainmentVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_orbphys_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Audit Companion Orb Damped Bounce Physics and Instant Capture",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Orb Physics", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazOcarinaPcmSynthEngine.runOcarinaSynthAudit()
                            consoleOutput = "QE.0641–0650 Ocarina PCM: timbres=${rep.timbreCount} · " +
                                "zeroClip=${rep.zeroClippingVerified} · adsr=${rep.adsrAttackReleaseVerified} · " +
                                "deterministic=${rep.deterministicPcmVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_ocsynth_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = "Audit Bubble Ocarina Touch-First PCM Synthesis",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ocarina PCM", color = QazCyan)
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazOcarinaStudioLooperEngine.runOcarinaStudioAudit(context)
                            consoleOutput = "QE.0651–0660 Ocarina Studio: scales=${rep.supportedScales} · tracks=${rep.trackCount} @ ${rep.bpm}BPM · " +
                                "accuracy=${rep.practiceAccuracyPercent}% · atomicIO=${rep.atomicRoundTripVerified} · zeroMic=${rep.zeroMicRequired}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_ocstudio_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazMagenta,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QueueMusic,
                            contentDescription = "Audit Bubble Ocarina Scale Trainer and 4-Track Looper",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ocarina Looper")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazOcarinaBreathEnvelopeEngine.runBreathEnvelopeAudit(context)
                            consoleOutput = "QE.0661–0670 Breath Privacy: optInBlock=${rep.blockedWithoutOptIn} · " +
                                "squelch=${rep.silenceSquelched} · peak=${"%.2f".format(rep.breathPeakEnvelope)} · " +
                                "zeroDiskAudio=${rep.zeroAudioFilesOnDisk} · ramScrub=${rep.bufferZeroizedAfterRead}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_ocbreath_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Air,
                            contentDescription = "Audit Opt-In Zero-Disk Breath Envelope Controller",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Breath Gate", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazSkullGemsDspPlaylistEngine.runSkullGemsDspAudit(context)
                            consoleOutput = "QE.0671–0680 SkullGems DSP: bands=${rep.eqBandCount} · clamp=+${rep.clampedPeakDb}dB · " +
                                "hz=${rep.nominalRefreshHz}->${rep.thermalThrottledHz} · traversalBlock=${rep.traversalRejected} · " +
                                "queueIO=${rep.playlistRoundTripVerified}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_skullgems_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Equalizer,
                            contentDescription = "Audit SkullGems 10-Band Parametric EQ and Offline Queue",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("SkullGems EQ", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazMessengerEncryptedVaultEngine.runMessengerVaultAudit(context)
                            consoleOutput = "QE.0681–0690 Messenger Vault: channels=${rep.localChannelCount} · " +
                                "aesGcm=${rep.encryptionRoundTripOk} · tamperBlock=${rep.tamperRejected} · " +
                                "redact=${rep.secretRedactionOk} · offlineOnly=${rep.offlineOnlyVerified}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_messenger_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Audit Offline Messenger and AES-256-GCM Notes Vault",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Vault Notes", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazX11VectorAppletSuiteEngine.runX11SuiteAudit()
                            consoleOutput = "QE.0691–0700 X11 Applets: count=${rep.appletCount}/6 · xcalc=${rep.xcalcResult} · " +
                                "div0Guard=${rep.xcalcDivZeroGuarded} · xplot=${rep.xplotPointCount}pts · " +
                                "zeroXServer=${rep.zeroExternalXServer}"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era7_x11suite_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = "Audit Native 6-Applet Compose X11 Vector Suite",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("X11 Suite", color = QazCyan)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era7_output_console"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = consoleOutput,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}
