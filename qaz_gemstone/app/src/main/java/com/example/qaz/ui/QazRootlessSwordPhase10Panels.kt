package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazRootlessSwordEngine
import com.example.qaz.engines.RpgDifficulty
import com.example.qaz.engines.RpgGameState
import com.example.qaz.engines.RpgInventoryFilter
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import java.io.File

private val HubObsidian = Color(0xFF090612)
private val HubSurface = Color(0xFF1B1430)
private val HubCard = Color(0xFF130E22)
private val HubGold = Color(0xFFE6C27A)
private val HubAmethyst = Color(0xFFB388FF)
private val HubCrimson = Color(0xFFFF5C7C)

/**
 * Phase 10 Wave C Hub & Gear Panel for Rootless Sword RPG (`F1551–F1750`).
 * Houses difficulty scaling, New Game+, equipment loadout, inventory filters,
 * fast-travel between visited zones, QAZ shard economy summary, checksummed save
 * verification/recovery/locking/JSON export, last-10-turns transcript, and
 * Pilot 3 Vera Tutor NPC state-machine dialogue hooks.
 */
@Composable
fun QazRootlessSwordWaveCHubTab(
    gameState: RpgGameState,
    saveRootDir: File,
    onStateUpdated: (RpgGameState, String) -> Unit,
    onLogFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var invFilter by rememberSaveable { mutableStateOf(RpgInventoryFilter.ALL) }
    var slot1Locked by remember(saveRootDir) {
        mutableStateOf(QazRootlessSwordEngine.isSlotLocked(saveRootDir, 1))
    }
    var saveOpsOutput by remember { mutableStateOf<String?>(null) }
    var veraAdviceText by remember { mutableStateOf<String?>(null) }

    val equippedIds = remember(gameState.loadout) {
        setOf(gameState.loadout.weaponId, gameState.loadout.sigilId, gameState.loadout.charmId)
    }
    val filteredItems = remember(gameState, invFilter) {
        QazRootlessSwordEngine.filteredInventory(gameState, invFilter)
    }
    val lastTurns = remember(gameState.turnLog, gameState.log) {
        QazRootlessSwordEngine.last10Turns(gameState)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rpg_wave_c_hub_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Difficulty Selector + New Game+
        Surface(
            color = HubSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HubGold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("rpg_difficulty_card"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Difficulty & New Game+ (Cycle NG+${gameState.ngPlusCycle})",
                    style = MaterialTheme.typography.titleSmall,
                    color = HubGold,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RpgDifficulty.entries.forEach { diff ->
                        val active = diff == gameState.difficulty
                        Surface(
                            color = if (active) HubGold.copy(alpha = 0.24f) else HubCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) HubGold else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable {
                                    val outcome = QazRootlessSwordEngine.setDifficulty(gameState, diff)
                                    onStateUpdated(outcome.state, outcome.lines.lastOrNull() ?: "Difficulty set to ${diff.label}")
                                }
                                .testTag("rpg_difficulty_${diff.id}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = "${diff.label} (${diff.enemyHpScale}x HP)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) HubGold else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        val outcome = QazRootlessSwordEngine.startNewGamePlus(gameState)
                        onStateUpdated(outcome.state, outcome.error ?: outcome.lines.lastOrNull() ?: "NG+ checked")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QazMagenta, contentColor = HubObsidian),
                    modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("rpg_ng_plus_btn"),
                ) {
                    Text(
                        text = if (gameState.endingReached) "Launch New Game+ (Cycle ${gameState.ngPlusCycle + 1})" else "New Game+ (Clear Ending First)",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Equipment Loadout & Inventory Filter
        Surface(
            color = HubSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("rpg_equipment_card"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Equipment Loadout (ATK ${QazRootlessSwordEngine.effectiveAtk(gameState)} · DEF ${QazRootlessSwordEngine.effectiveDef(gameState)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = QazCyan,
                    fontWeight = FontWeight.Bold,
                )
                QazRootlessSwordEngine.GEAR_CATALOG.forEach { gear ->
                    val unlocked = gear.id in gameState.unlockedGearIds
                    val isEquipped = gear.id in equippedIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${gear.name} [${gear.slot.label}] (+${gear.atkBonus} ATK / +${gear.defBonus} DEF)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(gear.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = {
                                val outcome = QazRootlessSwordEngine.equipGear(gameState, gear.id)
                                onStateUpdated(outcome.state, outcome.error ?: outcome.lines.lastOrNull() ?: "Equipped ${gear.name}")
                            },
                            enabled = unlocked && !isEquipped,
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("rpg_equip_${gear.id}"),
                        ) {
                            Text(if (isEquipped) "Equipped" else if (unlocked) "Equip" else "Locked")
                        }
                    }
                }

                // Inventory Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RpgInventoryFilter.entries.forEach { filter ->
                        val active = filter == invFilter
                        Surface(
                            color = if (active) QazEmerald.copy(alpha = 0.2f) else HubCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) QazEmerald else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .clickable { invFilter = filter }
                                .testTag("rpg_inv_filter_${filter.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(filter.label, style = MaterialTheme.typography.labelSmall, color = if (active) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                filteredItems.forEach { item ->
                    Text(
                        text = "• ${item.name} [${item.category}] — ${item.countText}${if (item.equipped) " (EQUIPPED)" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Fast Travel & Shard Economy
        Surface(
            color = HubSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HubAmethyst.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("rpg_shard_economy_card"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Fast Travel & QAZ Shard Economy", style = MaterialTheme.typography.titleSmall, color = HubAmethyst, fontWeight = FontWeight.Bold)
                Text(
                    text = "Shards: ${gameState.player.shards} · Roots Bound: ${gameState.player.roots}/5 · Visited Zones: ${gameState.visitedZones.size}/5 · Reward Scale: ${gameState.difficulty.rewardScale}x",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = HubGold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    gameState.visitedZones.forEach { zId ->
                        OutlinedButton(
                            onClick = {
                                val outcome = QazRootlessSwordEngine.fastTravel(gameState, zId)
                                onStateUpdated(outcome.state, outcome.error ?: outcome.lines.lastOrNull() ?: "Fast-traveled to $zId")
                            },
                            modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("rpg_fast_travel_$zId"),
                        ) {
                            Text(zId)
                        }
                    }
                }
            }
        }

        // Checksummed Save Integrity, Recovery, Lock & JSON Export (Slot 1)
        Surface(
            color = HubSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("rpg_save_integrity_card"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Slot 1 Checksum, Lock & Recovery (${if (slot1Locked) "LOCKED" else "UNLOCKED"})",
                    style = MaterialTheme.typography.titleSmall,
                    color = QazEmerald,
                    fontWeight = FontWeight.Bold,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val saved = QazRootlessSwordEngine.saveToSlotWithChecksum(saveRootDir, 1, gameState)
                            val verified = saved.fold(
                                onSuccess = { res ->
                                    val loadCheck = QazRootlessSwordEngine.loadFromSlotVerified(saveRootDir, 1)
                                    loadCheck.fold(
                                        onSuccess = { (_, integrity) ->
                                            "Slot 1 SHA-256 VERIFIED (${integrity.checksumHex.take(12)}...) · schema v${integrity.schemaVersion}"
                                        },
                                        onFailure = { err -> "Verify failed: ${err.message}" },
                                    )
                                },
                                onFailure = { err -> "Save blocked: ${err.message}" },
                            )
                            saveOpsOutput = verified
                            onLogFeedback(verified)
                        },
                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_verify_slot_1"),
                    ) {
                        Text("Save & Verify")
                    }
                    OutlinedButton(
                        onClick = {
                            val recovered = QazRootlessSwordEngine.recoverCorruptedSlot(saveRootDir, 1)
                            recovered.fold(
                                onSuccess = { (restored, integrity) ->
                                    val msg = "Recovered Slot 1: ${integrity.message}"
                                    saveOpsOutput = msg
                                    onStateUpdated(restored, msg)
                                },
                                onFailure = { err ->
                                    val msg = "Recovery info: ${err.message}"
                                    saveOpsOutput = msg
                                    onLogFeedback(msg)
                                },
                            )
                        },
                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_recover_slot_1"),
                    ) {
                        Text("Recover")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val nextLock = !slot1Locked
                            QazRootlessSwordEngine.setSlotLocked(saveRootDir, 1, nextLock)
                            slot1Locked = QazRootlessSwordEngine.isSlotLocked(saveRootDir, 1)
                            val msg = "Slot 1 lock state: ${if (slot1Locked) "LOCKED" else "UNLOCKED"}"
                            saveOpsOutput = msg
                            onLogFeedback(msg)
                        },
                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_lock_slot_1"),
                    ) {
                        Text(if (slot1Locked) "Unlock Slot 1" else "Lock Slot 1")
                    }
                    OutlinedButton(
                        onClick = {
                            val json = QazRootlessSwordEngine.exportSaveJson(gameState, 1)
                            saveOpsOutput = "Exported Slot 1 (${json.length} chars): ${json.take(160)}..."
                            onLogFeedback("Exported Slot 1 JSON (${json.length} bytes)")
                        },
                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("rpg_export_slot_1"),
                    ) {
                        Text("Export JSON")
                    }
                }
                saveOpsOutput?.let { out ->
                    Text(
                        text = out,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazCyan,
                        modifier = Modifier.testTag("rpg_save_ops_output"),
                    )
                }
            }
        }

        // Last 10 Turns Combat Transcript
        Surface(
            color = HubCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazBorder),
            modifier = Modifier.fillMaxWidth().testTag("rpg_last_10_turns_card"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Last 10 Turns Combat Transcript", style = MaterialTheme.typography.titleSmall, color = HubGold, fontWeight = FontWeight.Bold)
                if (lastTurns.isEmpty()) {
                    Text("No combat turns recorded yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    lastTurns.forEachIndexed { idx, line ->
                        Text(
                            text = "${idx + 1}. $line",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Pilot 3: Vera Tutor NPC Dialogue State Machine
        Surface(
            color = HubSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().testTag("rpg_vera_npc_card"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("P9 Pilot 3 · Vera Tutor NPC Advisor", style = MaterialTheme.typography.titleSmall, color = QazAmber, fontWeight = FontWeight.Bold)
                Button(
                    onClick = {
                        val res = QazRootlessSwordEngine.veraNpcAdvice(gameState, saveRootDir)
                        veraAdviceText = "[${res.npcState.name}] ${res.line}\nLogged: ${res.logFile.name}"
                        onLogFeedback("Vera NPC [${res.npcState.name}]: ${res.line}")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = QazAmber, contentColor = HubObsidian),
                    modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("rpg_vera_advice_btn"),
                ) {
                    Text("Ask Vera Tutor NPC", fontWeight = FontWeight.Bold)
                }
                veraAdviceText?.let { advice ->
                    Text(
                        text = advice,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazCyan,
                        modifier = Modifier.testTag("rpg_vera_advice_output"),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
