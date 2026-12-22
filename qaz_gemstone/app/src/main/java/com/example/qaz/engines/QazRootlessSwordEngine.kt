package com.example.qaz.engines

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Rootless Sword — an original, deterministic, turn-based QAZ RPG ported from
 * `QAZ app restructured/qaz_app/rpg.py` in `asturiaspendergast-png/QAZ-GEMSTONE`.
 *
 * Five Spire zones, ten enemies, five bosses, six skills, three quests, QAZ shards,
 * deterministic seeded RNG, five save slots, and a complete Spire ending.
 * Both the standalone Compose app and the `rpg` terminal CLI share this single engine.
 */
data class RpgEnemyTemplate(
    val key: String,
    val name: String,
    val hp: Int,
    val atk: Int,
    val defense: Int,
    val xp: Int,
    val shards: Int,
    val line: String,
)

data class RpgZone(
    val id: String,
    val name: String,
    val blurb: String,
    val requiresZoneId: String?,
    val enemies: List<RpgEnemyTemplate>,
    val boss: RpgEnemyTemplate,
)

data class RpgQuest(
    val id: String,
    val title: String,
    val detail: String,
    val done: Boolean = false,
)

data class RpgSkill(
    val id: String,
    val name: String,
    val spCost: Int,
    val unlockLevel: Int,
    val detail: String,
)

data class RpgPlayer(
    val name: String = "Bladebearer",
    val level: Int = 1,
    val hp: Int = 60,
    val maxHp: Int = 60,
    val sp: Int = 14,
    val maxSp: Int = 14,
    val atk: Int = 10,
    val defense: Int = 3,
    val xp: Int = 0,
    val xpNext: Int = 40,
    val shards: Int = 0,
    val potions: Int = 2,
    val roots: Int = 0,
    val victories: Int = 0,
    val bosses: Int = 0,
)

data class RpgBattle(
    val enemy: RpgEnemyTemplate,
    val enemyHp: Int,
    val enemyMaxHp: Int,
    val turn: Int = 1,
    val guard: Boolean = false,
    val isBoss: Boolean = false,
)

enum class RpgDifficulty(
    val id: String,
    val label: String,
    val enemyHpScale: Double,
    val enemyAtkScale: Double,
    val rewardScale: Double,
) {
    STORY("story", "Story", 0.78, 0.78, 1.15),
    STANDARD("standard", "Standard", 1.0, 1.0, 1.0),
    SPIRE_HARD("hard", "Spire Hard", 1.30, 1.25, 1.35),
}

enum class RpgStatusKind(val label: String) {
    BURN("Burn"),
    ROOT("Root"),
    SILENCE("Silence"),
}

data class RpgStatusEffect(
    val kind: RpgStatusKind,
    val turnsRemaining: Int,
    val magnitude: Int = 4,
)

enum class RpgQuestStatus(val label: String) {
    ACTIVE("ACTIVE"),
    DONE("DONE"),
    FAILED("FAILED"),
}

data class RpgQuestEntry(
    val id: String,
    val title: String,
    val detail: String,
    val status: RpgQuestStatus,
    val rewardPreview: String,
)

enum class RpgGearSlot(val label: String) {
    WEAPON("Weapon"),
    SIGIL("Sigil"),
    CHARM("Charm"),
}

data class RpgGearItem(
    val id: String,
    val name: String,
    val slot: RpgGearSlot,
    val atkBonus: Int,
    val defBonus: Int,
    val detail: String,
)

data class RpgEquipmentLoadout(
    val weaponId: String = "blade-iron",
    val sigilId: String? = null,
    val charmId: String? = null,
)

enum class RpgInventoryFilter(val label: String) {
    ALL("All"),
    HEALING("Healing"),
    GEAR("Gear"),
    RELICS("Relics"),
}

data class RpgInventoryEntry(
    val id: String,
    val name: String,
    val category: RpgInventoryFilter,
    val countText: String,
    val equipped: Boolean = false,
)

data class RpgBossTelegraph(
    val bossName: String,
    val nextMove: String,
    val severity: String,
    val counterHint: String,
)

data class RpgSaveIntegrityResult(
    val slot: Int,
    val ok: Boolean,
    val schemaVersion: Int,
    val checksumHex: String,
    val migratedFromV1: Boolean = false,
    val backupFile: File? = null,
    val recoveredFromCorrupt: Boolean = false,
    val message: String,
)

data class RpgVeraAdviceResult(
    val npcState: VeraNpcState,
    val line: String,
    val logFile: File,
)

data class RpgGameState(
    val seed: Long = QazRootlessSwordEngine.DEFAULT_SEED,
    val rngStep: Long = 0L,
    val player: RpgPlayer = RpgPlayer(),
    val zoneId: String = QazRootlessSwordEngine.ZONES.first().id,
    val battle: RpgBattle? = null,
    val clearedZones: List<String> = emptyList(),
    val log: List<String> = listOf(
        "${QazRootlessSwordEngine.GAME_TITLE} — ${QazRootlessSwordEngine.GAME_SUBTITLE}. The Spire has no roots. Climb it anyway.",
    ),
    val turn: Int = 0,
    val endingReached: Boolean = false,
    val difficulty: RpgDifficulty = RpgDifficulty.STANDARD,
    val ngPlusCycle: Int = 0,
    val visitedZones: List<String> = listOf(QazRootlessSwordEngine.ZONES.first().id),
    val loadout: RpgEquipmentLoadout = RpgEquipmentLoadout(),
    val unlockedGearIds: List<String> = listOf("blade-iron"),
    val statusEffects: List<RpgStatusEffect> = emptyList(),
    val failedQuestIds: List<String> = emptyList(),
    val turnLog: List<String> = emptyList(),
)

data class RpgActionOutcome(
    val ok: Boolean,
    val lines: List<String>,
    val state: RpgGameState,
    val outcomeTag: String = "ok",
    val error: String? = null,
)

object QazRootlessSwordEngine {

    const val GAME_TITLE = "Rootless Sword"
    const val GAME_SUBTITLE = "A QAZ RPG"
    const val GAME_VERSION = "2.00"
    const val SAVE_SCHEMA_VERSION = 2
    const val DEFAULT_SEED = 20261216L
    const val MAX_SLOT = 5
    const val FINAL_ZONE = "rootless-spire"
    const val ENDING_TEXT =
        "The Rootless Crown falls. The blade in your hand remembers every root you bound — " +
            "not as chains, but as names. The Spire lets the morning in."

    val ZONES: List<RpgZone> = listOf(
        RpgZone(
            id = "fallen-gate",
            name = "Fallen Gate",
            blurb = "The outer gate of the Rootless Spire. Broken banners and no wind.",
            requiresZoneId = null,
            enemies = listOf(
                RpgEnemyTemplate(
                    key = "rustling-squire",
                    name = "Rustling Squire",
                    hp = 22,
                    atk = 6,
                    defense = 1,
                    xp = 14,
                    shards = 6,
                    line = "A hollow suit of armor held together by ivy.",
                ),
                RpgEnemyTemplate(
                    key = "briar-wisp",
                    name = "Briar Wisp",
                    hp = 18,
                    atk = 7,
                    defense = 0,
                    xp = 14,
                    shards = 6,
                    line = "A knot of thorn-light that hums when it moves.",
                ),
            ),
            boss = RpgEnemyTemplate(
                key = "gate-warden",
                name = "Gate Warden",
                hp = 46,
                atk = 9,
                defense = 2,
                xp = 45,
                shards = 20,
                line = "The first lock of the Spire. Show it the blade.",
            ),
        ),
        RpgZone(
            id = "glass-orchard",
            name = "Glass Orchard",
            blurb = "Trees of clear crystal. Each fruit holds a frozen signal.",
            requiresZoneId = "fallen-gate",
            enemies = listOf(
                RpgEnemyTemplate(
                    key = "crystal-moth",
                    name = "Crystal Moth",
                    hp = 34,
                    atk = 9,
                    defense = 2,
                    xp = 24,
                    shards = 10,
                    line = "Wings like cut glass. It scatters the light and your footing.",
                ),
                RpgEnemyTemplate(
                    key = "mirror-boar",
                    name = "Mirror Boar",
                    hp = 40,
                    atk = 9,
                    defense = 3,
                    xp = 26,
                    shards = 11,
                    line = "It charges what it sees. Make sure it sees you.",
                ),
            ),
            boss = RpgEnemyTemplate(
                key = "orchard-keeper",
                name = "Orchard Keeper",
                hp = 68,
                atk = 12,
                defense = 3,
                xp = 70,
                shards = 30,
                line = "The Keeper prunes anything that grows without permission.",
            ),
        ),
        RpgZone(
            id = "hollow-archive",
            name = "Hollow Archive",
            blurb = "Shelves with no building. Every record you never finished waits here.",
            requiresZoneId = "glass-orchard",
            enemies = listOf(
                RpgEnemyTemplate(
                    key = "index-wraith",
                    name = "Index Wraith",
                    hp = 46,
                    atk = 12,
                    defense = 2,
                    xp = 36,
                    shards = 14,
                    line = "It quotes your own notes back to you, out of order.",
                ),
                RpgEnemyTemplate(
                    key = "ink-golem",
                    name = "Ink Golem",
                    hp = 54,
                    atk = 11,
                    defense = 4,
                    xp = 38,
                    shards = 15,
                    line = "A slow bulk of dried ink and stubborn edits.",
                ),
            ),
            boss = RpgEnemyTemplate(
                key = "archivist-prime",
                name = "Archivist Prime",
                hp = 92,
                atk = 15,
                defense = 4,
                xp = 100,
                shards = 45,
                line = "It keeps the seal you came for. It will cite its reasons.",
            ),
        ),
        RpgZone(
            id = "ember-stair",
            name = "Ember Stair",
            blurb = "A stair of hot stone that climbs past the part of the map that is drawn.",
            requiresZoneId = "hollow-archive",
            enemies = listOf(
                RpgEnemyTemplate(
                    key = "cinder-hound",
                    name = "Cinder Hound",
                    hp = 62,
                    atk = 15,
                    defense = 3,
                    xp = 50,
                    shards = 20,
                    line = "Its footprints stay warm after it turns to face you.",
                ),
                RpgEnemyTemplate(
                    key = "ash-acolyte",
                    name = "Ash Acolyte",
                    hp = 58,
                    atk = 16,
                    defense = 3,
                    xp = 52,
                    shards = 21,
                    line = "It prays to a fire that already went out.",
                ),
            ),
            boss = RpgEnemyTemplate(
                key = "stair-sentinel",
                name = "Stair Sentinel",
                hp = 120,
                atk = 18,
                defense = 5,
                xp = 140,
                shards = 60,
                line = "The last guard before the top. It does not step aside.",
            ),
        ),
        RpgZone(
            id = "rootless-spire",
            name = "Rootless Spire",
            blurb = "The top of the Spire. Nothing holds it up. Nothing holds you back.",
            requiresZoneId = "ember-stair",
            enemies = listOf(
                RpgEnemyTemplate(
                    key = "void-page",
                    name = "Void Page",
                    hp = 78,
                    atk = 19,
                    defense = 4,
                    xp = 70,
                    shards = 28,
                    line = "A blank page with edges sharp enough to cut.",
                ),
                RpgEnemyTemplate(
                    key = "crown-shade",
                    name = "Crown Shade",
                    hp = 88,
                    atk = 18,
                    defense = 5,
                    xp = 74,
                    shards = 30,
                    line = "Your silhouette, wearing a crown you never asked for.",
                ),
            ),
            boss = RpgEnemyTemplate(
                key = "rootless-crown",
                name = "The Rootless Crown",
                hp = 165,
                atk = 22,
                defense = 6,
                xp = 220,
                shards = 100,
                line = "It floats where the top of the Spire should be. It has been waiting for a bearer.",
            ),
        ),
    )

    val ZONE_BY_ID: Map<String, RpgZone> = ZONES.associateBy { it.id }

    val SKILLS: List<RpgSkill> = listOf(
        RpgSkill("attack", "Blade Strike", 0, 1, "A steady cut with the Rootless Sword (12% crit chance)."),
        RpgSkill("sever", "Sever", 4, 1, "A heavy cut: about 1.75x attack."),
        RpgSkill("root", "Root Bind", 3, 1, "Bind a root to heal about 35% of max HP + 4."),
        RpgSkill("guard", "Guard", 0, 1, "Reduce the next hit by 60% and recover 2 SP."),
        RpgSkill("cut", "Glass Cut", 6, 3, "A piercing cut: about 2.1x attack, ignores half defense."),
        RpgSkill("break", "Signal Break", 8, 5, "A finishing cut: about 2.6x attack."),
    )

    val BASE_QUESTS: List<RpgQuest> = listOf(
        RpgQuest("first-root", "Bind the First Root", "Defeat a zone boss and take its root."),
        RpgQuest("archivist-seal", "Recover the Archivist's Seal", "Defeat Archivist Prime in the Hollow Archive."),
        RpgQuest("cut-the-crown", "Cut the Rootless Crown", "Defeat The Rootless Crown at the top of the Spire."),
    )

    val GEAR_CATALOG: List<RpgGearItem> = listOf(
        RpgGearItem("blade-iron", "Rootless Iron Blade", RpgGearSlot.WEAPON, atkBonus = 0, defBonus = 0, detail = "Balanced Spire starter blade."),
        RpgGearItem("blade-glass", "Glass Orchard Edge", RpgGearSlot.WEAPON, atkBonus = 3, defBonus = 0, detail = "Refracted crystal edge (+3 ATK)."),
        RpgGearItem("blade-rootless", "Sovereign Spire Blade", RpgGearSlot.WEAPON, atkBonus = 6, defBonus = 1, detail = "Forged atop the Spire (+6 ATK, +1 DEF)."),
        RpgGearItem("sigil-archive", "Archivist Seal Sigil", RpgGearSlot.SIGIL, atkBonus = 1, defBonus = 3, detail = "Inscribed vellum ward (+1 ATK, +3 DEF)."),
        RpgGearItem("charm-ember", "Ember Step Charm", RpgGearSlot.CHARM, atkBonus = 2, defBonus = 2, detail = "Tempered cinder talisman (+2 ATK, +2 DEF)."),
    )

    fun effectiveAtk(state: RpgGameState): Int =
        state.player.atk + equippedItems(state).sumOf { it.atkBonus }

    fun effectiveDef(state: RpgGameState): Int =
        state.player.defense + equippedItems(state).sumOf { it.defBonus }

    fun equippedItems(state: RpgGameState): List<RpgGearItem> {
        val ids = listOfNotNull(state.loadout.weaponId, state.loadout.sigilId, state.loadout.charmId)
        return ids.mapNotNull { id -> GEAR_CATALOG.firstOrNull { it.id == id } }
    }

    fun equipGear(state: RpgGameState, gearId: String): RpgActionOutcome {
        val clean = gearId.trim().lowercase(Locale.US)
        val item = GEAR_CATALOG.firstOrNull { it.id == clean }
            ?: return errorOutcome(state, "unknown gear '$gearId'")
        if (clean !in state.unlockedGearIds) {
            return errorOutcome(state, "${item.name} is not unlocked yet (clear zone bosses to earn gear)")
        }
        val nextLoadout = when (item.slot) {
            RpgGearSlot.WEAPON -> state.loadout.copy(weaponId = item.id)
            RpgGearSlot.SIGIL -> state.loadout.copy(sigilId = item.id)
            RpgGearSlot.CHARM -> state.loadout.copy(charmId = item.id)
        }
        val next = state.copy(
            loadout = nextLoadout,
            log = appendLog(state.log, "Equipped ${item.name} (+${item.atkBonus} ATK, +${item.defBonus} DEF)."),
        )
        return RpgActionOutcome(
            ok = true,
            lines = listOf("Equipped ${item.name} (ATK ${effectiveAtk(next)}, DEF ${effectiveDef(next)})."),
            state = next,
            outcomeTag = "equipped",
        )
    }

    fun filteredInventory(state: RpgGameState, filter: RpgInventoryFilter): List<RpgInventoryEntry> {
        val all = buildList {
            add(
                RpgInventoryEntry(
                    id = "potion",
                    name = "Spire Potion (+32 HP)",
                    category = RpgInventoryFilter.HEALING,
                    countText = "x${state.player.potions}",
                ),
            )
            add(
                RpgInventoryEntry(
                    id = "qaz-shard",
                    name = "QAZ Resonance Shards",
                    category = RpgInventoryFilter.RELICS,
                    countText = "${state.player.shards} shards",
                ),
            )
            add(
                RpgInventoryEntry(
                    id = "bound-roots",
                    name = "Bound Spire Roots",
                    category = RpgInventoryFilter.RELICS,
                    countText = "${state.player.roots}/5 roots",
                ),
            )
            val eqIds = setOfNotNull(state.loadout.weaponId, state.loadout.sigilId, state.loadout.charmId)
            GEAR_CATALOG.filter { it.id in state.unlockedGearIds }.forEach { gear ->
                add(
                    RpgInventoryEntry(
                        id = gear.id,
                        name = gear.name,
                        category = RpgInventoryFilter.GEAR,
                        countText = "+${gear.atkBonus} ATK / +${gear.defBonus} DEF",
                        equipped = gear.id in eqIds,
                    ),
                )
            }
        }
        return if (filter == RpgInventoryFilter.ALL) all else all.filter { it.category == filter }
    }

    fun questsWithStatusAndRewards(state: RpgGameState): List<RpgQuestEntry> = BASE_QUESTS.map { q ->
        val status = when {
            q.id in state.failedQuestIds -> RpgQuestStatus.FAILED
            q.id == "first-root" && state.clearedZones.isNotEmpty() -> RpgQuestStatus.DONE
            q.id == "archivist-seal" && "hollow-archive" in state.clearedZones -> RpgQuestStatus.DONE
            q.id == "cut-the-crown" && FINAL_ZONE in state.clearedZones -> RpgQuestStatus.DONE
            else -> RpgQuestStatus.ACTIVE
        }
        val reward = when (q.id) {
            "first-root" -> "Unlock Glass Orchard Edge (+3 ATK) + 20 QAZ shards"
            "archivist-seal" -> "Unlock Archivist Seal Sigil (+3 DEF) + 45 QAZ shards"
            "cut-the-crown" -> "Unlock Sovereign Spire Blade (+6 ATK) + NG+ Mode"
            else -> "15 QAZ shards"
        }
        RpgQuestEntry(
            id = q.id,
            title = q.title,
            detail = q.detail,
            status = status,
            rewardPreview = reward,
        )
    }

    fun isZoneUnlocked(state: RpgGameState, zoneId: String): Boolean {
        val zone = ZONE_BY_ID[zoneId] ?: return false
        val req = zone.requiresZoneId
        return req == null || req in state.clearedZones
    }

    fun isZoneCleared(state: RpgGameState, zoneId: String): Boolean = zoneId in state.clearedZones

    fun questsFor(state: RpgGameState): List<RpgQuest> = BASE_QUESTS.map { q ->
        val done = when (q.id) {
            "first-root" -> state.clearedZones.isNotEmpty()
            "archivist-seal" -> "hollow-archive" in state.clearedZones
            "cut-the-crown" -> FINAL_ZONE in state.clearedZones
            else -> false
        }
        q.copy(done = done)
    }

    fun zoneFor(state: RpgGameState, zoneId: String? = null): RpgZone? = ZONE_BY_ID[zoneId ?: state.zoneId]

    fun newGame(
        name: String = "Bladebearer",
        seed: Long = DEFAULT_SEED,
        difficulty: RpgDifficulty = RpgDifficulty.STANDARD,
    ): RpgGameState {
        val clean = name.trim().take(24).ifBlank { "Bladebearer" }
        val startZone = ZONES.first()
        return RpgGameState(
            seed = seed,
            rngStep = 0L,
            player = RpgPlayer(name = clean),
            zoneId = startZone.id,
            battle = null,
            clearedZones = emptyList(),
            log = listOf("$clean takes up the Rootless Sword at ${startZone.name} (${difficulty.label})."),
            turn = 0,
            endingReached = false,
            difficulty = difficulty,
            visitedZones = listOf(startZone.id),
        )
    }

    fun setDifficulty(state: RpgGameState, difficulty: RpgDifficulty): RpgActionOutcome {
        val line = "Difficulty switched to ${difficulty.label} (HP x${difficulty.enemyHpScale}, ATK x${difficulty.enemyAtkScale})."
        return RpgActionOutcome(
            ok = true,
            lines = listOf(line),
            state = state.copy(difficulty = difficulty, log = appendLog(state.log, line)),
            outcomeTag = "difficulty",
        )
    }

    fun startNewGamePlus(state: RpgGameState): RpgActionOutcome {
        if (!state.endingReached && FINAL_ZONE !in state.clearedZones) {
            return errorOutcome(state, "New Game+ unlocks after clearing $FINAL_ZONE and reaching the Spire ending")
        }
        if (state.battle != null) {
            return errorOutcome(state, "finish the active battle before starting New Game+")
        }
        val nextCycle = state.ngPlusCycle + 1
        val startZone = ZONES.first()
        val refreshedPlayer = state.player.copy(hp = state.player.maxHp, sp = state.player.maxSp)
        val line = "New Game+ Cycle $nextCycle begun! Gear, stats, and ${refreshedPlayer.shards} shards carried forward."
        return RpgActionOutcome(
            ok = true,
            lines = listOf(line),
            state = state.copy(
                player = refreshedPlayer,
                zoneId = startZone.id,
                battle = null,
                clearedZones = emptyList(),
                endingReached = false,
                ngPlusCycle = nextCycle,
                visitedZones = listOf(startZone.id),
                statusEffects = emptyList(),
                log = appendLog(state.log, line),
            ),
            outcomeTag = "ng_plus",
        )
    }

    fun travel(state: RpgGameState, targetZoneId: String): RpgActionOutcome {
        if (state.battle != null) {
            return errorOutcome(state, "finish the battle first (or flee)")
        }
        val clean = targetZoneId.trim().lowercase(Locale.US)
        val zone = ZONE_BY_ID[clean]
            ?: ZONES.firstOrNull { it.name.equals(targetZoneId.trim(), ignoreCase = true) }
            ?: return errorOutcome(state, "unknown zone '$targetZoneId'; use 'rpg zones'")
        if (!isZoneUnlocked(state, zone.id)) {
            val reqName = ZONE_BY_ID[zone.requiresZoneId]?.name ?: zone.requiresZoneId
            return errorOutcome(state, "${zone.name} is locked; clear $reqName first")
        }
        val visited = (state.visitedZones + zone.id).distinct()
        val line = "Traveled to ${zone.name}. ${zone.blurb}"
        return RpgActionOutcome(
            ok = true,
            lines = listOf(line),
            state = state.copy(zoneId = zone.id, visitedZones = visited, log = appendLog(state.log, line)),
            outcomeTag = "traveled",
        )
    }

    fun fastTravel(state: RpgGameState, targetZoneId: String): RpgActionOutcome {
        if (state.battle != null) {
            return errorOutcome(state, "cannot fast-travel during battle")
        }
        val clean = targetZoneId.trim().lowercase(Locale.US)
        val zone = ZONE_BY_ID[clean] ?: return errorOutcome(state, "unknown zone '$targetZoneId'")
        if (zone.id !in state.visitedZones && !isZoneUnlocked(state, zone.id)) {
            return errorOutcome(state, "fast-travel locked: visit or unlock ${zone.name} first")
        }
        if (zone.id !in state.visitedZones) {
            return errorOutcome(state, "fast-travel requires prior visit to ${zone.name}")
        }
        val line = "Fast-traveled to visited zone ${zone.name}."
        return RpgActionOutcome(
            ok = true,
            lines = listOf(line),
            state = state.copy(zoneId = zone.id, log = appendLog(state.log, line)),
            outcomeTag = "fast_traveled",
        )
    }

    fun bossTelegraphFor(state: RpgGameState): RpgBossTelegraph? {
        val battle = state.battle ?: return null
        if (!battle.isBoss) return null
        return when (battle.turn % 3) {
            0 -> RpgBossTelegraph(
                bossName = battle.enemy.name,
                nextMove = "Seismic Cleave (Heavy strike + Root/Silence risk)",
                severity = "HIGH",
                counterHint = "Use Guard (+2 SP, cuts hit by 60%) or heal above 50% HP.",
            )
            1 -> RpgBossTelegraph(
                bossName = battle.enemy.name,
                nextMove = "Cinder Flare (Moderate strike + Burn status)",
                severity = "MEDIUM",
                counterHint = "Strike with Glass Cut or keep Root Bind ready.",
            )
            else -> RpgBossTelegraph(
                bossName = battle.enemy.name,
                nextMove = "Spire Feint (Light probe strike)",
                severity = "LOW",
                counterHint = "Safe window for Sever or Signal Break burst.",
            )
        }
    }

    fun applyStatusEffect(state: RpgGameState, effect: RpgStatusEffect): RpgGameState {
        val filtered = state.statusEffects.filterNot { it.kind == effect.kind }
        return state.copy(statusEffects = filtered + effect)
    }

    fun explore(state: RpgGameState): RpgActionOutcome {
        if (state.battle != null) {
            return errorOutcome(state, "a battle is already active")
        }
        val zone = zoneFor(state) ?: return errorOutcome(state, "invalid zone")
        val rng = seededRng(state.seed, state.rngStep)
        val template = zone.enemies[rng.nextInt(zone.enemies.size)]
        return startBattle(state.copy(rngStep = state.rngStep + 1), template, isBoss = false)
    }

    fun challengeBoss(state: RpgGameState): RpgActionOutcome {
        if (state.battle != null) {
            return errorOutcome(state, "a battle is already active")
        }
        val zone = zoneFor(state) ?: return errorOutcome(state, "invalid zone")
        if (!isZoneUnlocked(state, zone.id)) {
            return errorOutcome(state, "${zone.name} is locked")
        }
        return startBattle(state, zone.boss, isBoss = true)
    }

    fun restAtCamp(state: RpgGameState): RpgActionOutcome {
        if (state.battle != null) {
            return errorOutcome(state, "cannot rest during an active battle")
        }
        val p = state.player
        val restoredHp = p.maxHp - p.hp
        val restoredSp = p.maxSp - p.sp
        val nextPlayer = p.copy(hp = p.maxHp, sp = p.maxSp)
        val line = "You rest beside a quiet Spire brazier (+$restoredHp HP, +$restoredSp SP)."
        return RpgActionOutcome(
            ok = true,
            lines = listOf(line),
            state = state.copy(player = nextPlayer, log = appendLog(state.log, line)),
            outcomeTag = "rested",
        )
    }

    fun battleAction(state: RpgGameState, action: String): RpgActionOutcome {
        val choice = action.trim().lowercase(Locale.US)
        val battle = state.battle ?: return errorOutcome(state, "no battle is active; use explore or boss")
        var player = state.player
        var nextBattle = battle
        val enemy = battle.enemy
        val lines = mutableListOf<String>()
        var step = state.rngStep
        val rng = seededRng(state.seed, step)
        step += 1

        val rooted = state.statusEffects.any { it.kind == RpgStatusKind.ROOT && it.turnsRemaining > 0 }
        val silenced = state.statusEffects.any { it.kind == RpgStatusKind.SILENCE && it.turnsRemaining > 0 }
        val burnEffect = state.statusEffects.firstOrNull { it.kind == RpgStatusKind.BURN && it.turnsRemaining > 0 }
        val atkValue = effectiveAtk(state)
        val defValue = effectiveDef(state)

        when (choice) {
            "flee" -> {
                if (rooted) {
                    return errorOutcome(state, "you are ROOTED and cannot flee this turn")
                }
                if (battle.isBoss) {
                    lines += "The boss blocks the way. There is no running from this one."
                } else if (rng.nextDouble() < 0.65) {
                    val fledLine = "You slip away from ${enemy.name}."
                    lines += fledLine
                    return RpgActionOutcome(
                        ok = true,
                        lines = lines,
                        state = state.copy(
                            rngStep = step,
                            battle = null,
                            statusEffects = emptyList(),
                            log = appendLog(state.log, fledLine),
                            turnLog = (state.turnLog + "T${state.turn + 1}: flee -> escaped ${enemy.name}").takeLast(40),
                        ),
                        outcomeTag = "fled",
                    )
                } else {
                    lines += "You try to flee, but the way is cut off."
                }
            }
            "guard" -> {
                nextBattle = nextBattle.copy(guard = true)
                player = player.copy(sp = (player.sp + 2).coerceAtMost(player.maxSp))
                lines += "You raise a guard and steady your breath (+2 SP)."
            }
            "potion" -> {
                if (player.potions <= 0) return errorOutcome(state, "no potions left")
                if (player.hp >= player.maxHp) return errorOutcome(state, "you are already at full HP")
                val healed = (player.maxHp - player.hp).coerceAtMost(32)
                player = player.copy(potions = player.potions - 1, hp = player.hp + healed)
                lines += "You drink a potion and recover $healed HP."
            }
            "attack", "sever", "root", "cut", "break" -> {
                if (silenced && choice in setOf("sever", "root", "cut", "break")) {
                    return errorOutcome(state, "you are SILENCED and cannot cast SP skill '$choice'")
                }
                when (choice) {
                    "root" -> {
                        if (player.sp < 3) return errorOutcome(state, "not enough SP for Root Bind (needs 3)")
                        val healed = (player.maxHp - player.hp).coerceAtMost((player.maxHp * 0.35).toInt() + 4)
                        player = player.copy(sp = player.sp - 3, hp = player.hp + healed)
                        lines += "Root Bind: green light knits your wounds (+$healed HP)."
                    }
                    "sever" -> {
                        if (player.sp < 4) return errorOutcome(state, "not enough SP for Sever (needs 4)")
                        player = player.copy(sp = player.sp - 4)
                        val dmg = (floor(atkValue * 1.75).toInt() + rng.nextInt(5) - enemy.defense).coerceAtLeast(1)
                        val rem = (nextBattle.enemyHp - dmg).coerceAtLeast(0)
                        nextBattle = nextBattle.copy(enemyHp = rem)
                        lines += "Sever hits ${enemy.name} for $dmg damage ($rem/${nextBattle.enemyMaxHp} HP left)."
                    }
                    "cut" -> {
                        if (player.level < 3) return errorOutcome(state, "Glass Cut unlocks at level 3")
                        if (player.sp < 6) return errorOutcome(state, "not enough SP for Glass Cut (needs 6)")
                        player = player.copy(sp = player.sp - 6)
                        val dmg = (floor(atkValue * 2.1).toInt() + rng.nextInt(6) - (enemy.defense / 2)).coerceAtLeast(1)
                        val rem = (nextBattle.enemyHp - dmg).coerceAtLeast(0)
                        nextBattle = nextBattle.copy(enemyHp = rem)
                        lines += "Glass Cut hits ${enemy.name} for $dmg damage ($rem/${nextBattle.enemyMaxHp} HP left)."
                    }
                    "break" -> {
                        if (player.level < 5) return errorOutcome(state, "Signal Break unlocks at level 5")
                        if (player.sp < 8) return errorOutcome(state, "not enough SP for Signal Break (needs 8)")
                        player = player.copy(sp = player.sp - 8)
                        val dmg = (floor(atkValue * 2.6).toInt() + rng.nextInt(7) - enemy.defense).coerceAtLeast(1)
                        val rem = (nextBattle.enemyHp - dmg).coerceAtLeast(0)
                        nextBattle = nextBattle.copy(enemyHp = rem)
                        lines += "Signal Break hits ${enemy.name} for $dmg damage ($rem/${nextBattle.enemyMaxHp} HP left)."
                    }
                    else -> {
                        var dmg = (atkValue + rng.nextInt(4) - enemy.defense).coerceAtLeast(1)
                        var label = "Blade Strike"
                        if (rng.nextDouble() < 0.12) {
                            dmg = (dmg * 1.5).toInt() + 1
                            label = "Blade Strike (critical)"
                        }
                        val rem = (nextBattle.enemyHp - dmg).coerceAtLeast(0)
                        nextBattle = nextBattle.copy(enemyHp = rem)
                        lines += "$label hits ${enemy.name} for $dmg damage ($rem/${nextBattle.enemyMaxHp} HP left)."
                    }
                }
            }
            else -> return errorOutcome(
                state,
                "unknown battle action '$action'; use attack, sever, root, cut, break, guard, potion or flee",
            )
        }

        val turnSummary = "T${state.turn + 1}: $choice vs ${enemy.name} (${nextBattle.enemyHp}/${nextBattle.enemyMaxHp} HP)"

        // Enemy defeated?
        if (nextBattle.enemyHp <= 0) {
            return resolveVictory(
                state.copy(
                    rngStep = step,
                    player = player,
                    battle = nextBattle,
                    statusEffects = emptyList(),
                    turn = state.turn + 1,
                    turnLog = (state.turnLog + "$turnSummary -> victory").takeLast(40),
                ),
                lines,
                rng,
            )
        }

        // Enemy turn
        var raw = (enemy.atk + rng.nextInt(3) - defValue).coerceAtLeast(1)
        if (nextBattle.guard) {
            val guardFactor = if (rooted) 0.7 else 0.4
            raw = (raw * guardFactor).toInt().coerceAtLeast(1)
            nextBattle = nextBattle.copy(guard = false)
            lines += "${enemy.name} strikes your guard for $raw damage${if (rooted) " (Root weakened guard)" else ""}."
        } else {
            lines += "${enemy.name} hits you for $raw damage."
        }
        player = player.copy(hp = player.hp - raw)

        // Apply active Burn DoT
        var nextStatuses = state.statusEffects.mapNotNull { eff ->
            if (eff.kind == RpgStatusKind.BURN) {
                player = player.copy(hp = player.hp - eff.magnitude)
                lines += "Burn scorches you for ${eff.magnitude} damage."
            }
            val remTurns = eff.turnsRemaining - 1
            if (remTurns > 0) eff.copy(turnsRemaining = remTurns) else null
        }
        // Occasional enemy status inflection (deterministic from RNG)
        if (battle.isBoss && nextStatuses.none { it.kind == RpgStatusKind.BURN } && rng.nextDouble() < 0.25) {
            nextStatuses = nextStatuses + RpgStatusEffect(RpgStatusKind.BURN, turnsRemaining = 2, magnitude = 4)
            lines += "${enemy.name} inflicts Burn (4 dmg for 2 turns)!"
        } else if (burnEffect != null && nextStatuses.none { it.kind == RpgStatusKind.BURN }) {
            lines += "Burn fades."
        }

        nextBattle = nextBattle.copy(turn = nextBattle.turn + 1)
        val nextTurn = state.turn + 1

        if (player.hp <= 0) {
            val lost = (player.shards * 0.1).toInt()
            val wakeHp = (player.maxHp / 2).coerceAtLeast(1)
            player = player.copy(shards = player.shards - lost, hp = wakeHp)
            val lossPart = if (lost > 0) " and lose $lost shards" else ""
            lines += "You fall. You wake at ${player.hp} HP$lossPart."
            return RpgActionOutcome(
                ok = true,
                lines = lines,
                state = state.copy(
                    rngStep = step,
                    player = player,
                    battle = null,
                    turn = nextTurn,
                    statusEffects = emptyList(),
                    log = appendLog(state.log, lines),
                    turnLog = (state.turnLog + "$turnSummary -> defeat").takeLast(40),
                ),
                outcomeTag = "defeat",
            )
        }

        return RpgActionOutcome(
            ok = true,
            lines = lines,
            state = state.copy(
                rngStep = step,
                player = player,
                battle = nextBattle,
                turn = nextTurn,
                statusEffects = nextStatuses,
                log = appendLog(state.log, lines),
                turnLog = (state.turnLog + turnSummary).takeLast(40),
            ),
            outcomeTag = "ongoing",
        )
    }

    private fun startBattle(state: RpgGameState, template: RpgEnemyTemplate, isBoss: Boolean): RpgActionOutcome {
        val bonus = state.player.level - 1
        val ngMult = 1.0 + state.ngPlusCycle * 0.45
        val hpScaled = ((template.hp + bonus * 4) * state.difficulty.enemyHpScale * ngMult).roundToInt().coerceAtLeast(10)
        val atkScaled = ((template.atk + bonus) * state.difficulty.enemyAtkScale * (1.0 + state.ngPlusCycle * 0.25)).roundToInt().coerceAtLeast(3)
        val scaled = template.copy(
            hp = hpScaled,
            atk = atkScaled,
            xp = (template.xp * state.difficulty.rewardScale).roundToInt().coerceAtLeast(1),
            shards = (template.shards * state.difficulty.rewardScale).roundToInt().coerceAtLeast(1),
        )
        val battle = RpgBattle(
            enemy = scaled,
            enemyHp = scaled.hp,
            enemyMaxHp = scaled.hp,
            turn = 1,
            guard = false,
            isBoss = isBoss,
        )
        val line = "${scaled.name} appears. ${scaled.line}"
        return RpgActionOutcome(
            ok = true,
            lines = listOf(line),
            state = state.copy(battle = battle, statusEffects = emptyList(), log = appendLog(state.log, line)),
            outcomeTag = if (isBoss) "boss_battle" else "battle",
        )
    }

    private fun resolveVictory(state: RpgGameState, preLines: MutableList<String>, rng: Random): RpgActionOutcome {
        val battle = state.battle!!
        val enemy = battle.enemy
        var player = state.player
        val lines = preLines
        lines += "${enemy.name} falls."
        player = player.copy(
            xp = player.xp + enemy.xp,
            shards = player.shards + enemy.shards,
            victories = player.victories + 1,
        )
        lines += "+${enemy.xp} XP, +${enemy.shards} QAZ shards."

        var cleared = state.clearedZones
        var unlockedGear = state.unlockedGearIds
        if (battle.isBoss) {
            player = player.copy(bosses = player.bosses + 1)
            val zoneId = state.zoneId
            if (zoneId !in cleared) {
                cleared = cleared + zoneId
                player = player.copy(roots = player.roots + 1)
                lines += "Root bound. ${enemy.name} drops a root (${player.roots}/5)."
                val rewardGearId = when (zoneId) {
                    "fallen-gate" -> "blade-glass"
                    "hollow-archive" -> "sigil-archive"
                    "ember-stair" -> "charm-ember"
                    FINAL_ZONE -> "blade-rootless"
                    else -> null
                }
                if (rewardGearId != null && rewardGearId !in unlockedGear) {
                    unlockedGear = unlockedGear + rewardGearId
                    val gearName = GEAR_CATALOG.firstOrNull { it.id == rewardGearId }?.name ?: rewardGearId
                    lines += "Gear unlocked: $gearName."
                }
            } else {
                lines += "This root is already bound. The Spire remembers."
            }
            val idx = ZONES.indexOfFirst { it.id == zoneId }
            if (idx >= 0 && idx + 1 < ZONES.size) {
                val nextZone = ZONES[idx + 1]
                if (nextZone.requiresZoneId == zoneId) {
                    lines += "New zone unlocked: ${nextZone.name}."
                }
            }
            if (zoneId == FINAL_ZONE) {
                lines += "All five zones are clear."
            }
            if (rng.nextDouble() < 0.6) {
                player = player.copy(potions = player.potions + 1)
                lines += "You find a potion beside the boss."
            }
        } else if (rng.nextDouble() < 0.22) {
            player = player.copy(potions = player.potions + 1)
            lines += "You find a potion on the way down."
        }

        // Level-up loop
        while (player.xp >= player.xpNext) {
            val nextLevel = player.level + 1
            val nextMaxHp = player.maxHp + 14
            val nextMaxSp = player.maxSp + 5
            player = player.copy(
                xp = player.xp - player.xpNext,
                level = nextLevel,
                xpNext = 40 + (nextLevel - 1) * 40,
                maxHp = nextMaxHp,
                hp = (player.hp + 14).coerceAtMost(nextMaxHp),
                maxSp = nextMaxSp,
                sp = (player.sp + 5).coerceAtMost(nextMaxSp),
                atk = player.atk + 3,
                defense = player.defense + 2,
            )
            lines += "Level ${player.level}! Max HP ${player.maxHp}, attack ${player.atk}, defense ${player.defense}."
            if (player.level == 3) lines += "Skill unlocked: Glass Cut (6 SP)."
            if (player.level == 5) lines += "Skill unlocked: Signal Break (8 SP)."
        }

        var ending = state.endingReached
        if (state.zoneId == FINAL_ZONE && FINAL_ZONE in cleared && !ending) {
            ending = true
            lines += ENDING_TEXT
        }

        return RpgActionOutcome(
            ok = true,
            lines = lines,
            state = state.copy(
                player = player,
                battle = null,
                clearedZones = cleared,
                unlockedGearIds = unlockedGear,
                endingReached = ending,
                log = appendLog(state.log, lines),
            ),
            outcomeTag = "victory",
        )
    }

    // ---- Save / Load (5 slots) ---------------------------------------------

    fun toJson(state: RpgGameState, slot: Int): String {
        val p = state.player
        val root = JSONObject()
        root.put("game", GAME_TITLE)
        root.put("version", GAME_VERSION)
        root.put("schemaVersion", SAVE_SCHEMA_VERSION)
        root.put("checksumAlgorithm", "SHA-256")
        root.put("slot", slot)
        root.put("seed", state.seed)
        root.put("rngStep", state.rngStep)
        root.put("zoneId", state.zoneId)
        root.put("turn", state.turn)
        root.put("endingReached", state.endingReached)
        root.put("difficulty", state.difficulty.id)
        root.put("ngPlusCycle", state.ngPlusCycle)
        root.put("visitedZones", JSONArray(state.visitedZones))
        root.put("unlockedGearIds", JSONArray(state.unlockedGearIds))
        root.put(
            "loadout",
            JSONObject().apply {
                put("weaponId", state.loadout.weaponId)
                put("sigilId", state.loadout.sigilId ?: JSONObject.NULL)
                put("charmId", state.loadout.charmId ?: JSONObject.NULL)
            },
        )
        root.put(
            "statusEffects",
            JSONArray().apply {
                state.statusEffects.forEach { eff ->
                    put(
                        JSONObject()
                            .put("kind", eff.kind.name)
                            .put("turns", eff.turnsRemaining)
                            .put("magnitude", eff.magnitude),
                    )
                }
            },
        )
        root.put("failedQuestIds", JSONArray(state.failedQuestIds))
        root.put("turnLog", JSONArray(state.turnLog.takeLast(40)))
        root.put(
            "player",
            JSONObject().apply {
                put("name", p.name)
                put("level", p.level)
                put("hp", p.hp)
                put("maxHp", p.maxHp)
                put("sp", p.sp)
                put("maxSp", p.maxSp)
                put("atk", p.atk)
                put("defense", p.defense)
                put("xp", p.xp)
                put("xpNext", p.xpNext)
                put("shards", p.shards)
                put("potions", p.potions)
                put("roots", p.roots)
                put("victories", p.victories)
                put("bosses", p.bosses)
            },
        )
        root.put("clearedZones", JSONArray(state.clearedZones))
        root.put("log", JSONArray(state.log.takeLast(80)))
        state.battle?.let { b ->
            root.put(
                "battle",
                JSONObject().apply {
                    put("enemyKey", b.enemy.key)
                    put("enemyName", b.enemy.name)
                    put("enemyHp", b.enemyHp)
                    put("enemyMaxHp", b.enemyMaxHp)
                    put("enemyAtk", b.enemy.atk)
                    put("enemyDef", b.enemy.defense)
                    put("enemyXp", b.enemy.xp)
                    put("enemyShards", b.enemy.shards)
                    put("enemyLine", b.enemy.line)
                    put("turn", b.turn)
                    put("guard", b.guard)
                    put("isBoss", b.isBoss)
                },
            )
        }
        return root.toString(2)
    }

    fun fromJson(json: String): Result<RpgGameState> = runCatching {
        val root = JSONObject(json)
        require(root.optString("game") == GAME_TITLE) { "not a Rootless Sword save" }
        val zoneId = root.getString("zoneId")
        require(zoneId in ZONE_BY_ID) { "unknown zone '$zoneId'" }
        val po = root.getJSONObject("player")
        val player = RpgPlayer(
            name = po.getString("name"),
            level = po.getInt("level"),
            hp = po.getInt("hp"),
            maxHp = po.getInt("maxHp"),
            sp = po.getInt("sp"),
            maxSp = po.getInt("maxSp"),
            atk = po.getInt("atk"),
            defense = po.getInt("defense"),
            xp = po.getInt("xp"),
            xpNext = po.getInt("xpNext"),
            shards = po.getInt("shards"),
            potions = po.getInt("potions"),
            roots = po.getInt("roots"),
            victories = po.getInt("victories"),
            bosses = po.getInt("bosses"),
        )
        val clearedArr = root.optJSONArray("clearedZones") ?: JSONArray()
        val cleared = buildList {
            for (i in 0 until clearedArr.length()) {
                val id = clearedArr.optString(i)
                if (id in ZONE_BY_ID) add(id)
            }
        }
        val visitedArr = root.optJSONArray("visitedZones") ?: JSONArray()
        val visited = buildList {
            for (i in 0 until visitedArr.length()) {
                val id = visitedArr.optString(i)
                if (id in ZONE_BY_ID) add(id)
            }
        }.ifEmpty { (listOf(ZONES.first().id, zoneId) + cleared).distinct() }
        val gearArr = root.optJSONArray("unlockedGearIds") ?: JSONArray()
        val unlockedGear = buildList {
            for (i in 0 until gearArr.length()) {
                val id = gearArr.optString(i)
                if (GEAR_CATALOG.any { it.id == id }) add(id)
            }
        }.ifEmpty { listOf("blade-iron") }
        val loadoutObj = root.optJSONObject("loadout")
        val loadout = if (loadoutObj != null) {
            RpgEquipmentLoadout(
                weaponId = loadoutObj.optString("weaponId", "blade-iron").ifBlank { "blade-iron" },
                sigilId = loadoutObj.optString("sigilId").takeIf { it.isNotBlank() && it != "null" },
                charmId = loadoutObj.optString("charmId").takeIf { it.isNotBlank() && it != "null" },
            )
        } else {
            RpgEquipmentLoadout()
        }
        val statusArr = root.optJSONArray("statusEffects") ?: JSONArray()
        val statuses = buildList {
            for (i in 0 until statusArr.length()) {
                val o = statusArr.optJSONObject(i) ?: continue
                val kind = RpgStatusKind.entries.firstOrNull { it.name == o.optString("kind") } ?: continue
                val turns = o.optInt("turns", 1).coerceAtLeast(1)
                add(RpgStatusEffect(kind, turns, o.optInt("magnitude", 4)))
            }
        }
        val failedArr = root.optJSONArray("failedQuestIds") ?: JSONArray()
        val failedQuests = buildList {
            for (i in 0 until failedArr.length()) {
                val id = failedArr.optString(i)
                if (id.isNotBlank()) add(id)
            }
        }
        val turnLogArr = root.optJSONArray("turnLog") ?: JSONArray()
        val turnLog = buildList {
            for (i in 0 until turnLogArr.length()) add(turnLogArr.optString(i))
        }
        val logArr = root.optJSONArray("log") ?: JSONArray()
        val log = buildList {
            for (i in 0 until logArr.length()) add(logArr.optString(i))
        }
        val battleObj = root.optJSONObject("battle")
        val battle = battleObj?.let { b ->
            RpgBattle(
                enemy = RpgEnemyTemplate(
                    key = b.getString("enemyKey"),
                    name = b.getString("enemyName"),
                    hp = b.getInt("enemyMaxHp"),
                    atk = b.getInt("enemyAtk"),
                    defense = b.getInt("enemyDef"),
                    xp = b.getInt("enemyXp"),
                    shards = b.getInt("enemyShards"),
                    line = b.optString("enemyLine"),
                ),
                enemyHp = b.getInt("enemyHp"),
                enemyMaxHp = b.getInt("enemyMaxHp"),
                turn = b.optInt("turn", 1),
                guard = b.optBoolean("guard", false),
                isBoss = b.optBoolean("isBoss", false),
            )
        }
        val diffId = root.optString("difficulty", RpgDifficulty.STANDARD.id)
        val difficulty = RpgDifficulty.entries.firstOrNull { it.id == diffId } ?: RpgDifficulty.STANDARD
        RpgGameState(
            seed = root.optLong("seed", DEFAULT_SEED),
            rngStep = root.optLong("rngStep", 0L),
            player = player,
            zoneId = zoneId,
            battle = battle,
            clearedZones = cleared,
            log = log,
            turn = root.optInt("turn", 0),
            endingReached = root.optBoolean("endingReached", false),
            difficulty = difficulty,
            ngPlusCycle = root.optInt("ngPlusCycle", 0),
            visitedZones = visited,
            loadout = loadout,
            unlockedGearIds = unlockedGear,
            statusEffects = statuses,
            failedQuestIds = failedQuests,
            turnLog = turnLog,
        )
    }

    fun sha256Hex(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun isSlotLocked(stateDir: File, slot: Int): Boolean =
        File(File(stateDir, "rpg"), "rootless-sword-slot-$slot.lock").isFile

    fun setSlotLocked(stateDir: File, slot: Int, locked: Boolean): Result<Boolean> = runCatching {
        require(slot in 1..MAX_SLOT) { "slot must be a number from 1 to $MAX_SLOT" }
        val rpgDir = File(stateDir, "rpg").apply { mkdirs() }
        val lockFile = File(rpgDir, "rootless-sword-slot-$slot.lock")
        if (locked) {
            lockFile.writeText("locked", Charsets.UTF_8)
        } else if (lockFile.exists()) {
            lockFile.delete()
        }
        isSlotLocked(stateDir, slot)
    }

    fun saveToSlotWithChecksum(stateDir: File, slot: Int, state: RpgGameState): Result<RpgSaveIntegrityResult> = runCatching {
        require(slot in 1..MAX_SLOT) { "slot must be a number from 1 to $MAX_SLOT" }
        if (isSlotLocked(stateDir, slot)) {
            throw SecurityException("Save slot $slot is locked against overwrites")
        }
        val rpgDir = File(stateDir, "rpg").apply { mkdirs() }
        val file = File(rpgDir, "rootless-sword-slot-$slot.json")
        val checksumFile = File(rpgDir, "rootless-sword-slot-$slot.json.sha256")
        val payload = toJson(state, slot)
        val digest = sha256Hex(payload)
        if (file.isFile) {
            File(rpgDir, "rootless-sword-slot-$slot.bak").writeText(file.readText(Charsets.UTF_8), Charsets.UTF_8)
        }
        file.writeText(payload, Charsets.UTF_8)
        checksumFile.writeText(digest, Charsets.UTF_8)
        RpgSaveIntegrityResult(
            slot = slot,
            ok = true,
            schemaVersion = SAVE_SCHEMA_VERSION,
            checksumHex = digest,
            message = "Saved slot $slot v$SAVE_SCHEMA_VERSION with SHA-256 ${digest.take(12)}…",
        )
    }

    fun loadFromSlotVerified(stateDir: File, slot: Int): Result<Pair<RpgGameState, RpgSaveIntegrityResult>> = runCatching {
        require(slot in 1..MAX_SLOT) { "slot must be a number from 1 to $MAX_SLOT" }
        val rpgDir = File(stateDir, "rpg")
        val file = File(rpgDir, "rootless-sword-slot-$slot.json")
        require(file.isFile) { "slot $slot has no save yet" }
        val rawText = file.readText(Charsets.UTF_8)
        val checksumFile = File(rpgDir, "rootless-sword-slot-$slot.json.sha256")
        val actualDigest = sha256Hex(rawText)
        if (checksumFile.isFile) {
            val expectedDigest = checksumFile.readText(Charsets.UTF_8).trim().lowercase(Locale.US)
            check(expectedDigest == actualDigest) {
                "Save slot $slot SHA-256 mismatch (expected ${expectedDigest.take(12)}, got ${actualDigest.take(12)})"
            }
        }
        val jsonObj = JSONObject(rawText)
        val schemaVersion = jsonObj.optInt("schemaVersion", 1)
        val versionStr = jsonObj.optString("version", "1.00")
        val parsed = fromJson(rawText).getOrThrow()
        var migrated = false
        var bakFile: File? = null
        var finalDigest = actualDigest
        if (schemaVersion < SAVE_SCHEMA_VERSION || versionStr == "1.00") {
            val v1Bak = File(rpgDir, "rootless-sword-slot-$slot.json.v1.bak")
            v1Bak.writeText(rawText, Charsets.UTF_8)
            val upgradedPayload = toJson(parsed, slot)
            finalDigest = sha256Hex(upgradedPayload)
            file.writeText(upgradedPayload, Charsets.UTF_8)
            checksumFile.writeText(finalDigest, Charsets.UTF_8)
            migrated = true
            bakFile = v1Bak
        }
        val report = RpgSaveIntegrityResult(
            slot = slot,
            ok = true,
            schemaVersion = SAVE_SCHEMA_VERSION,
            checksumHex = finalDigest,
            migratedFromV1 = migrated,
            backupFile = bakFile,
            message = if (migrated) {
                "Migrated v1 -> v$SAVE_SCHEMA_VERSION (backup: ${bakFile?.name}); SHA-256 ${finalDigest.take(12)}…"
            } else {
                "Verified slot $slot v$SAVE_SCHEMA_VERSION SHA-256 ${finalDigest.take(12)}…"
            },
        )
        parsed to report
    }

    fun recoverCorruptedSlot(stateDir: File, slot: Int): Result<Pair<RpgGameState, RpgSaveIntegrityResult>> = runCatching {
        require(slot in 1..MAX_SLOT) { "slot must be a number from 1 to $MAX_SLOT" }
        val rpgDir = File(stateDir, "rpg").apply { mkdirs() }
        val v1Bak = File(rpgDir, "rootless-sword-slot-$slot.json.v1.bak")
        val bak = File(rpgDir, "rootless-sword-slot-$slot.bak")
        val candidateText = listOf(bak, v1Bak).firstOrNull { it.isFile }?.readText(Charsets.UTF_8)
        val recoveredState = candidateText?.let { fromJson(it).getOrNull() }
            ?: newGame().copy(log = listOf("Corrupted save slot $slot recovered to safe baseline state."))
        val locked = isSlotLocked(stateDir, slot)
        if (locked) {
            throw SecurityException("Cannot recover locked save slot $slot without unlocking")
        }
        val saved = saveToSlotWithChecksum(stateDir, slot, recoveredState).getOrThrow()
        recoveredState to saved.copy(
            recoveredFromCorrupt = true,
            backupFile = listOf(bak, v1Bak).firstOrNull { it.isFile },
            message = "Recovered slot $slot cleanly (checksum ${saved.checksumHex.take(12)}…)",
        )
    }

    fun exportSaveJson(state: RpgGameState, slot: Int): String = toJson(state, slot)

    fun importSaveJson(stateDir: File, slot: Int, json: String): Result<Pair<RpgGameState, RpgSaveIntegrityResult>> = runCatching {
        val parsed = fromJson(json).getOrThrow()
        val integrity = saveToSlotWithChecksum(stateDir, slot, parsed).getOrThrow()
        parsed to integrity
    }

    fun last10Turns(state: RpgGameState): List<String> = state.turnLog.takeLast(10)

    fun exportLast10TurnsLog(state: RpgGameState): String = buildString {
        appendLine("=== ROOTLESS SWORD LAST 10 TURNS (${state.player.name} · ${state.difficulty.label} · NG+${state.ngPlusCycle}) ===")
        val turns = last10Turns(state)
        if (turns.isEmpty()) {
            appendLine("(No combat turns recorded yet)")
        } else {
            turns.forEach { appendLine("  - $it") }
        }
    }.trimEnd()

    fun veraNpcAdvice(state: RpgGameState, saveRootDir: File): RpgVeraAdviceResult {
        val npcState = when {
            state.endingReached -> VeraNpcState.POST_VICTORY
            state.player.hp <= (state.player.maxHp * 0.35).toInt() -> VeraNpcState.LOW_HP_WARN
            state.battle?.isBoss == true -> VeraNpcState.BOSS_TELEGRAPH
            !isZoneUnlocked(state, FINAL_ZONE) && state.zoneId != ZONES.first().id -> VeraNpcState.EXPLORE_TIP
            state.turn == 0 -> VeraNpcState.GREETING
            else -> VeraNpcState.EXPLORE_TIP
        }
        val zoneName = zoneFor(state)?.name ?: state.zoneId
        val dialogue = QazStorageProvenanceAndPilotsEngine.nextVeraNpcDialogue(
            state = npcState,
            zoneName = zoneName,
            hpPercent = ((state.player.hp * 100) / state.player.maxHp.coerceAtLeast(1)),
        )
        saveRootDir.mkdirs()
        val logFile = File(saveRootDir, "npc_log.jsonl")
        val row = JSONObject()
            .put("npcState", npcState.name)
            .put("zoneId", state.zoneId)
            .put("hp", state.player.hp)
            .put("maxHp", state.player.maxHp)
            .put("line", dialogue.line)
            .toString()
        logFile.appendText(row + "\n", Charsets.UTF_8)
        return RpgVeraAdviceResult(npcState = npcState, line = dialogue.line, logFile = logFile)
    }

    fun saveToSlot(stateDir: File, slot: Int, state: RpgGameState): Result<File> = runCatching {
        saveToSlotWithChecksum(stateDir, slot, state).getOrThrow()
        File(File(stateDir, "rpg"), "rootless-sword-slot-$slot.json")
    }

    fun loadFromSlot(stateDir: File, slot: Int): Result<RpgGameState> =
        loadFromSlotVerified(stateDir, slot).map { it.first }

    fun listSavedSlots(stateDir: File): List<Int> {
        val rpgDir = File(stateDir, "rpg")
        if (!rpgDir.isDirectory) return emptyList()
        return (1..MAX_SLOT).filter { File(rpgDir, "rootless-sword-slot-$it.json").isFile }
    }

    fun formatStatusText(state: RpgGameState): String {
        val p = state.player
        val zone = zoneFor(state) ?: ZONES.first()
        return buildString {
            appendLine("$GAME_TITLE — $GAME_SUBTITLE (v$GAME_VERSION)")
            appendLine("${p.name} · Lv ${p.level} · HP ${p.hp}/${p.maxHp} · SP ${p.sp}/${p.maxSp}")
            appendLine("ATK ${p.atk} · DEF ${p.defense} · XP ${p.xp}/${p.xpNext} · QAZ shards ${p.shards} · Potions ${p.potions} · Roots ${p.roots}/5")
            appendLine("Zone: ${zone.name} (${if (isZoneCleared(state, zone.id)) "cleared" else "open"})")
            if (state.battle != null) {
                val b = state.battle
                appendLine("Battle: ${b.enemy.name} ${b.enemyHp}/${b.enemyMaxHp} HP${if (b.isBoss) " · BOSS" else ""}")
            } else {
                appendLine("Battle: none")
            }
            appendLine(
                "Zones: " + ZONES.joinToString(", ") { z ->
                    val mark = when {
                        isZoneCleared(state, z.id) -> "x"
                        isZoneUnlocked(state, z.id) -> "o"
                        else -> "-"
                    }
                    "${z.name}[$mark]"
                },
            )
            questsFor(state).forEach { q ->
                appendLine("Quest ${q.id}: ${q.title} — ${if (q.done) "DONE" else "active"}")
            }
            if (state.endingReached) {
                appendLine(ENDING_TEXT)
            }
        }.trimEnd()
    }

    private fun seededRng(seed: Long, step: Long): Random =
        Random(seed xor (step * 6364136223846793005L + 1442695040888963407L))

    private fun errorOutcome(state: RpgGameState, message: String): RpgActionOutcome =
        RpgActionOutcome(ok = false, lines = listOf("error: $message"), state = state, outcomeTag = "error", error = message)

    private fun appendLog(log: List<String>, line: String): List<String> = (log + line).takeLast(120)

    private fun appendLog(log: List<String>, lines: List<String>): List<String> = (log + lines).takeLast(120)
}
