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
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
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
import com.example.qaz.engines.QazArchiveZipSlipGuardEngine
import com.example.qaz.engines.QazDualFilesBatchUndoEngine
import com.example.qaz.engines.QazEncryptedBackupEnvelopeEngine
import com.example.qaz.engines.QazIncrementalWorkspaceSearchEngine
import com.example.qaz.engines.QazPortableSnapshotRestoreEngine
import com.example.qaz.engines.QazSafGrantHealthEngine
import com.example.qaz.engines.QazSoftDeleteTrashLifecycleEngine
import com.example.qaz.engines.QazSparseWalHealthEngine
import com.example.qaz.engines.QazTierQuotaBoundaryEngine
import com.example.qaz.engines.QazVisualCodeDiffEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private enum class QazEra4SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0301–0350"),
    PART_2("part2", "Part 2 · 0351–0400"),
}

/**
 * Q Evolution Era 4 (QE.0301–QE.0400 — 100% Complete): Hybrid Storage, DualFiles, SAF & Snapshots.
 *
 * Exposes all 10 interactive Era 4 storage, diff, search, snapshot, encrypted backup, and Trash
 * recovery engines with 48dp touch targets and a Part 1 / Part 2 switcher.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra4StorageStudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activePart by remember { mutableStateOf(QazEra4SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 4 100% complete (QE.0301–QE.0400 · 10/10 Hybrid Storage & Snapshot pillars) · Run any interactive audit below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era4_storage_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.45f)),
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
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = "Q Evolution Era 4 Hybrid Storage Studio",
                        tint = QazEmerald,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 4 · Hybrid Storage & Snapshots (QE.0301–0400)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 pillars complete · L1–L4, WAL, SAF, Diff, Search, Snapshots, AES-GCM & 14d Trash",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "400/1000 QE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazEra4SubPart.entries.forEach { part ->
                    val selected = activePart == part
                    FilterChip(
                        selected = selected,
                        onClick = { activePart = part },
                        label = { Text(part.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = QazEmerald,
                        ),
                    )
                }
            }

            if (activePart == QazEra4SubPart.PART_1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazTierQuotaBoundaryEngine.runTierQuotaAudit(context)
                            consoleOutput = "QE.0301–0310 L1–L4 Quotas: disjoint=${rep.allRootsDisjoint} · " +
                                "withinQuota=${rep.allWithinQuota} · L1Guard=${rep.l1WriteGuardVerified} · " +
                                "used=${rep.totalUsedBytes / 1024}KB (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_tierquota_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazEmerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = "Audit L1 to L4 Tier Isolation and Quotas",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("L1–L4 Quotas")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazSparseWalHealthEngine.runWalCompactionAndHealthCheck(context)
                            consoleOutput = "QE.0311–0320 SQLite WAL: mode=${rep.journalMode.uppercase()} · " +
                                "integrity=${rep.integrityCheckResult} · checkpoint=${rep.walCheckpointExecuted} · " +
                                "vacuum=${rep.vacuumCompacted} · size=${rep.dbSizeBytesAfter}B (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_wal_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = "Run SQLite WAL Compaction and Integrity Check",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("SQLite WAL", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazDualFilesBatchUndoEngine.runBatchAndUndoAudit(context)
                            consoleOutput = "QE.0321–0330 DualFiles Undo: copy=${rep.copyVerified} · " +
                                "undoCopy=${rep.undoCopyVerified} · move+undo=${rep.moveAndUndoVerified} · " +
                                "L1Block=${rep.l1ProtectionVerified} · traversalBlock=${rep.traversalBlockedVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_dualops_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "Audit DualFiles Batch Ops and Undo Stack",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("DualFiles Undo", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazSafGrantHealthEngine.runSafHealthAudit(context)
                            consoleOutput = "QE.0331–0340 SAF Health: live=${rep.livePersistedGrantCount} grants · " +
                                "zeroBroadPerms=${rep.zeroBroadStoragePermissionsVerified} · " +
                                "classifier=${rep.fixtureClassificationVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_saf_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderShared,
                            contentDescription = "Audit SAF Document Tree Grants",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("SAF Watchdog", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazArchiveZipSlipGuardEngine.runArchiveGuardAudit(context)
                            consoleOutput = "QE.0341–0350 Archive Guard: clean=${rep.cleanArchivePassed} · " +
                                "zipSlipBlocked=${rep.zipSlipTraversalBlocked} · dclBlocked=${rep.dclExecutableBlocked} · " +
                                "bombBlocked=${rep.zipBombRatioBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_zipguard_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Archive,
                            contentDescription = "Audit Archive Zip-Slip and Bomb Preflight Guard",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Archive Guard", color = QazEmerald)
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
                            val rep = QazVisualCodeDiffEngine.runVisualDiffAudit(context)
                            consoleOutput = "QE.0351–0360 Visual Diff: identical=${rep.identicalZeroDiffVerified} · " +
                                "unified+sideBySide=${rep.unifiedAndSideBySideVerified} · binGuard=${rep.binaryGuardVerified} · " +
                                "patch=L3/${rep.exportedPatchRelativePath} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_diff_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazEmerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
                            contentDescription = "Run Visual Unified and Side-by-Side Diff Audit",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Visual Diff")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazIncrementalWorkspaceSearchEngine.runSearchIndexAudit(context)
                            consoleOutput = "QE.0361–0370 Search Index: files=${rep.statsFirstPass.indexedFiles} · " +
                                "pass2Reused=${rep.statsIncrementalPass.reusedFromCache} · hit=${rep.queryHitVerified} · " +
                                "binSkip=${rep.binarySkipVerified} · L1Excluded=${rep.l1ExclusionVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_search_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Audit Incremental Workspace Search Index",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Search Index", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazPortableSnapshotRestoreEngine.runSnapshotLifecycleAudit(context)
                            consoleOutput = "QE.0371–0380 Snapshots: export=${rep.exportVerified} · " +
                                "dryRun=${rep.dryRunVerified} · restore=${rep.restoreRoundTripVerified} · " +
                                "tamperBlock=${rep.tamperRejectionVerified} · L1Block=${rep.l1TargetBlockedVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_snapshot_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Audit Portable Workspace Snapshot Export and Dry-Run Restore",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Snapshots", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazEncryptedBackupEnvelopeEngine.runCryptoBackupAudit(context)
                            consoleOutput = "QE.0381–0390 AES-256-GCM Backup: roundTrip=${rep.encryptDecryptRoundTripVerified} · " +
                                "wrongPassBlock=${rep.wrongPassphraseRejected} · tamperBlock=${rep.ciphertextTamperRejected} · " +
                                "kdf=${rep.kdfIterations} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_backup_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Audit AES-256-GCM Encrypted Backup Envelopes",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("AES Backup", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazSoftDeleteTrashLifecycleEngine.runTrashLifecycleAudit(context)
                            consoleOutput = "QE.0391–0400 14d Trash: softDelete=${rep.softDeleteVerified} · " +
                                "restoreSHA=${rep.restoreIntegrityVerified} · 14dPurge=${rep.expiry14DayPurgeVerified} · " +
                                "L1Block=${rep.l1DeleteGuardVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era4_trash_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Audit 14-Day Soft-Delete Trash Recovery Lifecycle",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("14d Trash", color = QazEmerald)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era4_output_console"),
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
