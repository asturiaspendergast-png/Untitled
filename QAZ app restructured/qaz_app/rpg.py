"""Rootless Sword — a QAZ RPG that runs inside QAZ Store.

This is an original, deterministic, turn-based RPG written for QAZ. No earlier
"Rootless Sword" source was found in the workspace, GitHub, Drive or Notion, so
the game is built from scratch with QAZ themes: the Rootless Spire, shard
currency, a blade that binds roots, and five zones with a boss at the top.

Every rule lives here and is covered by tests. The terminal app and the unified
web GUI both call this same engine.
"""
from __future__ import annotations

import copy
import json
import random
from pathlib import Path
from typing import Any

GAME_TITLE = "Rootless Sword"
GAME_SUBTITLE = "A QAZ RPG"
GAME_VERSION = "1.00"
DEFAULT_SEED = 20261216
MAX_SLOT = 5

ZONES: tuple[dict[str, Any], ...] = (
    {
        "id": "fallen-gate",
        "name": "Fallen Gate",
        "blurb": "The outer gate of the Rootless Spire. Broken banners and no wind.",
        "requires": None,
        "enemies": (
            {
                "key": "rustling-squire",
                "name": "Rustling Squire",
                "hp": 22,
                "atk": 6,
                "defense": 1,
                "xp": 14,
                "shards": 6,
                "line": "A hollow suit of armor held together by ivy.",
            },
            {
                "key": "briar-wisp",
                "name": "Briar Wisp",
                "hp": 18,
                "atk": 7,
                "defense": 0,
                "xp": 14,
                "shards": 6,
                "line": "A knot of thorn-light that hums when it moves.",
            },
        ),
        "boss": {
            "key": "gate-warden",
            "name": "Gate Warden",
            "hp": 46,
            "atk": 9,
            "defense": 2,
            "xp": 45,
            "shards": 20,
            "line": "The first lock of the Spire. Show it the blade.",
        },
    },
    {
        "id": "glass-orchard",
        "name": "Glass Orchard",
        "blurb": "Trees of clear crystal. Each fruit holds a frozen signal.",
        "requires": "fallen-gate",
        "enemies": (
            {
                "key": "crystal-moth",
                "name": "Crystal Moth",
                "hp": 34,
                "atk": 9,
                "defense": 2,
                "xp": 24,
                "shards": 10,
                "line": "Wings like cut glass. It scatters the light and your footing.",
            },
            {
                "key": "mirror-boar",
                "name": "Mirror Boar",
                "hp": 40,
                "atk": 9,
                "defense": 3,
                "xp": 26,
                "shards": 11,
                "line": "It charges what it sees. Make sure it sees you.",
            },
        ),
        "boss": {
            "key": "orchard-keeper",
            "name": "Orchard Keeper",
            "hp": 68,
            "atk": 12,
            "defense": 3,
            "xp": 70,
            "shards": 30,
            "line": "The Keeper prunes anything that grows without permission.",
        },
    },
    {
        "id": "hollow-archive",
        "name": "Hollow Archive",
        "blurb": "Shelves with no building. Every record you never finished waits here.",
        "requires": "glass-orchard",
        "enemies": (
            {
                "key": "index-wraith",
                "name": "Index Wraith",
                "hp": 46,
                "atk": 12,
                "defense": 2,
                "xp": 36,
                "shards": 14,
                "line": "It quotes your own notes back to you, out of order.",
            },
            {
                "key": "ink-golem",
                "name": "Ink Golem",
                "hp": 54,
                "atk": 11,
                "defense": 4,
                "xp": 38,
                "shards": 15,
                "line": "A slow bulk of dried ink and stubborn edits.",
            },
        ),
        "boss": {
            "key": "archivist-prime",
            "name": "Archivist Prime",
            "hp": 92,
            "atk": 15,
            "defense": 4,
            "xp": 100,
            "shards": 45,
            "line": "It keeps the seal you came for. It will cite its reasons.",
        },
    },
    {
        "id": "ember-stair",
        "name": "Ember Stair",
        "blurb": "A stair of hot stone that climbs past the part of the map that is drawn.",
        "requires": "hollow-archive",
        "enemies": (
            {
                "key": "cinder-hound",
                "name": "Cinder Hound",
                "hp": 62,
                "atk": 15,
                "defense": 3,
                "xp": 50,
                "shards": 20,
                "line": "Its footprints stay warm after it turns to face you.",
            },
            {
                "key": "ash-acolyte",
                "name": "Ash Acolyte",
                "hp": 58,
                "atk": 16,
                "defense": 3,
                "xp": 52,
                "shards": 21,
                "line": "It prays to a fire that already went out.",
            },
        ),
        "boss": {
            "key": "stair-sentinel",
            "name": "Stair Sentinel",
            "hp": 120,
            "atk": 18,
            "defense": 5,
            "xp": 140,
            "shards": 60,
            "line": "The last guard before the top. It does not step aside.",
        },
    },
    {
        "id": "rootless-spire",
        "name": "Rootless Spire",
        "blurb": "The top of the Spire. Nothing holds it up. Nothing holds you back.",
        "requires": "ember-stair",
        "enemies": (
            {
                "key": "void-page",
                "name": "Void Page",
                "hp": 78,
                "atk": 19,
                "defense": 4,
                "xp": 70,
                "shards": 28,
                "line": "A blank page with edges sharp enough to cut.",
            },
            {
                "key": "crown-shade",
                "name": "Crown Shade",
                "hp": 88,
                "atk": 18,
                "defense": 5,
                "xp": 74,
                "shards": 30,
                "line": "Your silhouette, wearing a crown you never asked for.",
            },
        ),
        "boss": {
            "key": "rootless-crown",
            "name": "The Rootless Crown",
            "hp": 165,
            "atk": 22,
            "defense": 6,
            "xp": 220,
            "shards": 100,
            "line": "It floats where the top of the Spire should be. It has been waiting for a bearer.",
        },
    },
)

ZONE_BY_ID = {zone["id"]: zone for zone in ZONES}
FINAL_ZONE = "rootless-spire"
ENDING_TEXT = (
    "The Rootless Crown falls. The blade in your hand remembers every root you bound — "
    "not as chains, but as names. The Spire lets the morning in."
)

QUESTS: tuple[dict[str, Any], ...] = (
    {
        "id": "first-root",
        "title": "Bind the First Root",
        "detail": "Defeat a zone boss and take its root.",
    },
    {
        "id": "archivist-seal",
        "title": "Recover the Archivist's Seal",
        "detail": "Defeat Archivist Prime in the Hollow Archive.",
    },
    {
        "id": "cut-the-crown",
        "title": "Cut the Rootless Crown",
        "detail": "Defeat The Rootless Crown at the top of the Spire.",
    },
)

SKILLS: tuple[dict[str, Any], ...] = (
    {
        "id": "attack",
        "name": "Blade Strike",
        "cost": 0,
        "level": 1,
        "detail": "A steady cut with the Rootless Sword.",
    },
    {
        "id": "sever",
        "name": "Sever",
        "cost": 4,
        "level": 1,
        "detail": "A heavy cut: about 1.75x attack.",
    },
    {
        "id": "root",
        "name": "Root Bind",
        "cost": 3,
        "level": 1,
        "detail": "Bind a root to heal about 35% of max HP.",
    },
    {
        "id": "guard",
        "name": "Guard",
        "cost": 0,
        "level": 1,
        "detail": "Reduce the next hit by 60% and recover 2 SP.",
    },
    {
        "id": "cut",
        "name": "Glass Cut",
        "cost": 6,
        "level": 3,
        "detail": "A piercing cut: about 2.1x attack, ignores half defense.",
    },
    {
        "id": "break",
        "name": "Signal Break",
        "cost": 8,
        "level": 5,
        "detail": "A finishing cut: about 2.6x attack.",
    },
)


class RpgError(ValueError):
    """An action the RPG refuses."""


def _new_player(name: str) -> dict[str, Any]:
    clean = (name or "").strip()[:24] or "Bladebearer"
    return {
        "name": clean,
        "level": 1,
        "hp": 60,
        "max_hp": 60,
        "sp": 14,
        "max_sp": 14,
        "atk": 10,
        "defense": 3,
        "xp": 0,
        "xp_next": 40,
        "shards": 0,
        "potions": 2,
        "roots": 0,
        "victories": 0,
        "bosses": 0,
    }


class RootlessSword:
    """The complete game state machine for Rootless Sword."""

    def __init__(self, seed: int | None = None, state_dir: Path | None = None) -> None:
        self.state_dir = Path(state_dir) if state_dir else None
        self.seed = DEFAULT_SEED if seed is None else int(seed)
        self.rng = random.Random(self.seed)
        self.player = _new_player("Bladebearer")
        self.zone_id = ZONES[0]["id"]
        self.battle: dict[str, Any] | None = None
        self.cleared: list[str] = []
        self.log: list[str] = []
        self.turn = 0
        self.ending = False
        self._note(f"{GAME_TITLE} — {GAME_SUBTITLE}. The Spire has no roots. Climb it anyway.")

    # ---- helpers ---------------------------------------------------------------

    def _note(self, line: str) -> None:
        self.log.append(line)
        if len(self.log) > 200:
            self.log = self.log[-200:]

    def _zone(self, zone_id: str | None = None) -> dict[str, Any]:
        key = zone_id or self.zone_id
        zone = ZONE_BY_ID.get(key)
        if zone is None:
            raise RpgError(f"unknown zone {key!r}; use 'rpg zones'")
        return zone

    def unlocked(self, zone_id: str) -> bool:
        zone = ZONE_BY_ID.get(zone_id)
        if zone is None:
            return False
        requires = zone["requires"]
        return requires is None or requires in self.cleared

    def cleared_zone(self, zone_id: str) -> bool:
        return zone_id in self.cleared

    def _quest_done(self, quest_id: str) -> bool:
        if quest_id == "first-root":
            return len(self.cleared) >= 1
        if quest_id == "archivist-seal":
            return "hollow-archive" in self.cleared
        if quest_id == "cut-the-crown":
            return FINAL_ZONE in self.cleared
        return False

    def _quests(self) -> list[dict[str, Any]]:
        rows = []
        for quest in QUESTS:
            done = self._quest_done(quest["id"])
            rows.append({**quest, "done": done, "state": "done" if done else "active"})
        return rows

    def _skills(self) -> list[dict[str, Any]]:
        return [
            {**skill, "unlocked": self.player["level"] >= skill["level"]}
            for skill in SKILLS
        ]

    def _scale_enemy(self, template: dict[str, Any]) -> dict[str, Any]:
        bonus = self.player["level"] - 1
        enemy = copy.deepcopy(template)
        enemy["hp"] = int(enemy["hp"]) + bonus * 4
        enemy["atk"] = int(enemy["atk"]) + bonus
        return enemy

    def _start_battle(self, template: dict[str, Any], boss: bool) -> list[str]:
        enemy = self._scale_enemy(template)
        self.battle = {
            "enemy": enemy,
            "enemy_hp": enemy["hp"],
            "enemy_max_hp": enemy["hp"],
            "turn": 1,
            "guard": False,
            "boss": boss,
        }
        lines = [f"{enemy['name']} appears. {enemy['line']}"]
        self._note(lines[0])
        return lines

    def _level_up(self) -> list[str]:
        lines: list[str] = []
        while self.player["xp"] >= self.player["xp_next"]:
            self.player["xp"] -= self.player["xp_next"]
            self.player["level"] += 1
            self.player["xp_next"] = 40 + (self.player["level"] - 1) * 40
            self.player["max_hp"] += 14
            self.player["hp"] = min(self.player["max_hp"], self.player["hp"] + 14)
            self.player["max_sp"] += 5
            self.player["sp"] = min(self.player["max_sp"], self.player["sp"] + 5)
            self.player["atk"] += 3
            self.player["defense"] += 2
            lines.append(f"Level {self.player['level']}! Max HP {self.player['max_hp']}, attack {self.player['atk']}, defense {self.player['defense']}.")
            if self.player["level"] == 3:
                lines.append("Skill unlocked: Glass Cut (6 SP).")
            elif self.player["level"] == 5:
                lines.append("Skill unlocked: Signal Break (8 SP).")
        return lines

    # ---- public game actions ---------------------------------------------------

    def new_game(self, name: str = "Bladebearer", seed: int | None = None) -> dict[str, Any]:
        if seed is not None:
            self.seed = int(seed)
        self.rng = random.Random(self.seed)
        self.player = _new_player(name)
        self.zone_id = ZONES[0]["id"]
        self.battle = None
        self.cleared = []
        self.log = []
        self.turn = 0
        self.ending = False
        self._note(f"{self.player['name']} takes up the Rootless Sword at {ZONES[0]['name']}.")
        return self.state()

    def travel(self, zone_id: str) -> dict[str, Any]:
        if self.battle is not None:
            raise RpgError("finish the battle first (or flee)")
        zone = self._zone(zone_id)
        if not self.unlocked(zone["id"]):
            requires = ZONE_BY_ID[zone["requires"]]["name"]
            raise RpgError(f"{zone['name']} is locked; clear {requires} first")
        self.zone_id = zone["id"]
        lines = [f"Traveled to {zone['name']}. {zone['blurb']}"]
        self._note(lines[0])
        return {"ok": True, "lines": lines, "state": self.state()}

    def explore(self) -> dict[str, Any]:
        if self.battle is not None:
            raise RpgError("a battle is already active")
        zone = self._zone()
        template = self.rng.choice(zone["enemies"])
        lines = self._start_battle(template, boss=False)
        return {"ok": True, "lines": lines, "state": self.state()}

    def challenge_boss(self) -> dict[str, Any]:
        if self.battle is not None:
            raise RpgError("a battle is already active")
        zone = self._zone()
        if not self.unlocked(zone["id"]):
            raise RpgError(f"{zone['name']} is locked")
        lines = self._start_battle(zone["boss"], boss=True)
        return {"ok": True, "lines": lines, "state": self.state()}

    def action(self, action: str) -> dict[str, Any]:
        choice = (action or "").strip().casefold()
        battle = self.battle
        if battle is None:
            raise RpgError("no battle is active; use explore or boss")
        enemy = battle["enemy"]
        player = self.player
        lines: list[str] = []
        outcome = "ongoing"

        if choice == "flee":
            if battle["boss"]:
                lines.append("The boss blocks the way. There is no running from this one.")
            elif self.rng.random() < 0.65:
                lines.append(f"You slip away from {enemy['name']}.")
                self._note(lines[-1])
                self.battle = None
                return {"ok": True, "lines": lines, "outcome": "fled", "state": self.state()}
            else:
                lines.append("You try to flee, but the way is cut off.")
        elif choice == "guard":
            battle["guard"] = True
            player["sp"] = min(player["max_sp"], player["sp"] + 2)
            lines.append("You raise a guard and steady your breath (+2 SP).")
        elif choice == "potion":
            if player["potions"] <= 0:
                raise RpgError("no potions left")
            if player["hp"] >= player["max_hp"]:
                raise RpgError("you are already at full HP")
            player["potions"] -= 1
            healed = min(player["max_hp"] - player["hp"], 32)
            player["hp"] += healed
            lines.append(f"You drink a potion and recover {healed} HP.")
        elif choice in ("attack", "sever", "root", "cut", "break"):
            lines.extend(self._player_move(choice, enemy, battle))
        else:
            raise RpgError(f"unknown battle action {action!r}; use attack, sever, root, cut, break, guard, potion or flee")

        # Enemy defeated?
        if battle["enemy_hp"] <= 0:
            lines.extend(self._victory(battle))
            return {"ok": True, "lines": lines, "outcome": "victory", "state": self.state()}

        # Enemy turn.
        raw = max(1, enemy["atk"] + self.rng.randint(0, 2) - player["defense"])
        if battle["guard"]:
            raw = max(1, int(raw * 0.4))
            battle["guard"] = False
            lines.append(f"{enemy['name']} strikes your guard for {raw} damage.")
        else:
            lines.append(f"{enemy['name']} hits you for {raw} damage.")
        player["hp"] -= raw
        battle["turn"] += 1
        self.turn += 1

        if player["hp"] <= 0:
            # A fall is a setback, not a wipe: you wake at half health minus a
            # tenth of your shards. The game never deletes your progress.
            lost = int(player["shards"] * 0.1)
            player["shards"] -= lost
            player["hp"] = max(1, player["max_hp"] // 2)
            lines.append(f"You fall. You wake at {player['hp']} HP{(' and lose ' + str(lost) + ' shards') if lost else ''}.")
            self._note(lines[-1])
            self.battle = None
            return {"ok": True, "lines": lines, "outcome": "defeat", "state": self.state()}

        for line in lines:
            self._note(line)
        return {"ok": True, "lines": lines, "outcome": outcome, "state": self.state()}

    def _player_move(self, choice: str, enemy: dict[str, Any], battle: dict[str, Any]) -> list[str]:
        player = self.player
        lines: list[str] = []
        if choice == "root":
            if player["sp"] < 3:
                raise RpgError("not enough SP for Root Bind (needs 3)")
            player["sp"] -= 3
            healed = min(player["max_hp"] - player["hp"], int(player["max_hp"] * 0.35) + 4)
            player["hp"] += healed
            lines.append(f"Root Bind: green light knits your wounds (+{healed} HP).")
            return lines
        if choice == "sever":
            if player["sp"] < 4:
                raise RpgError("not enough SP for Sever (needs 4)")
            player["sp"] -= 4
            damage = max(1, int(player["atk"] * 1.75) + self.rng.randint(0, 4) - enemy["defense"])
            label = "Sever"
        elif choice == "cut":
            if player["level"] < 3:
                raise RpgError("Glass Cut unlocks at level 3")
            if player["sp"] < 6:
                raise RpgError("not enough SP for Glass Cut (needs 6)")
            player["sp"] -= 6
            damage = max(1, int(player["atk"] * 2.1) + self.rng.randint(0, 5) - enemy["defense"] // 2)
            label = "Glass Cut"
        elif choice == "break":
            if player["level"] < 5:
                raise RpgError("Signal Break unlocks at level 5")
            if player["sp"] < 8:
                raise RpgError("not enough SP for Signal Break (needs 8)")
            player["sp"] -= 8
            damage = max(1, int(player["atk"] * 2.6) + self.rng.randint(0, 6) - enemy["defense"])
            label = "Signal Break"
        else:
            damage = max(1, player["atk"] + self.rng.randint(0, 3) - enemy["defense"])
            label = "Blade Strike"
            if self.rng.random() < 0.12:
                damage = int(damage * 1.5) + 1
                label = "Blade Strike (critical)"
        battle["enemy_hp"] = max(0, battle["enemy_hp"] - damage)
        lines.append(f"{label} hits {enemy['name']} for {damage} damage ({battle['enemy_hp']}/{battle['enemy_max_hp']} HP left).")
        return lines

    def _victory(self, battle: dict[str, Any]) -> list[str]:
        enemy = battle["enemy"]
        player = self.player
        lines = [f"{enemy['name']} falls."]
        player["xp"] += int(enemy["xp"])
        player["shards"] += int(enemy["shards"])
        player["victories"] += 1
        lines.append(f"+{enemy['xp']} XP, +{enemy['shards']} QAZ shards.")
        if battle["boss"]:
            player["bosses"] += 1
            zone_id = self.zone_id
            if zone_id not in self.cleared:
                self.cleared.append(zone_id)
                player["roots"] += 1
                lines.append(f"Root bound. {enemy['name']} drops a root ({player['roots']}/5).")
            else:
                lines.append("This root is already bound. The Spire remembers.")
            self._unlock_note(zone_id, lines)
        else:
            if self.rng.random() < 0.22:
                player["potions"] += 1
                lines.append("You find a potion on the way down.")
        if battle["boss"] and self.rng.random() < 0.6:
            player["potions"] += 1
            lines.append("You find a potion beside the boss.")
        lines.extend(self._level_up())
        self.battle = None
        if self.zone_id == FINAL_ZONE and FINAL_ZONE in self.cleared and not self.ending:
            self.ending = True
            lines.append(ENDING_TEXT)
        for line in lines:
            self._note(line)
        return lines

    def _unlock_note(self, zone_id: str, lines: list[str]) -> None:
        order = [zone["id"] for zone in ZONES]
        index = order.index(zone_id)
        if index + 1 < len(order):
            next_zone = ZONE_BY_ID[order[index + 1]]
            if next_zone["requires"] == zone_id:
                lines.append(f"New zone unlocked: {next_zone['name']}.")
        if zone_id == FINAL_ZONE:
            lines.append("All five zones are clear.")

    # ---- save / load -----------------------------------------------------------

    def _save_dir(self) -> Path | None:
        if self.state_dir is None:
            return None
        path = self.state_dir / "rpg"
        path.mkdir(parents=True, exist_ok=True)
        return path

    def _slot_file(self, slot: int) -> Path:
        directory = self._save_dir()
        if directory is None:
            raise RpgError("this game has no save directory")
        return directory / f"rootless-sword-slot-{int(slot)}.json"

    def _parse_slot(self, slot: Any) -> int:
        try:
            number = int(slot)
        except (TypeError, ValueError) as error:
            raise RpgError(f"slot must be a number from 1 to {MAX_SLOT}") from error
        if number < 1 or number > MAX_SLOT:
            raise RpgError(f"slot must be a number from 1 to {MAX_SLOT}")
        return number

    def save(self, slot: Any = 1) -> dict[str, Any]:
        number = self._parse_slot(slot)
        path = self._slot_file(number)
        version, internal, gauss = self.rng.getstate()
        payload = {
            "game": GAME_TITLE,
            "version": GAME_VERSION,
            "slot": number,
            "seed": self.seed,
            "rng": [version, list(internal), gauss],
            "player": copy.deepcopy(self.player),
            "zone_id": self.zone_id,
            "battle": copy.deepcopy(self.battle),
            "cleared": list(self.cleared),
            "log": list(self.log[-100:]),
            "turn": self.turn,
            "ending": self.ending,
        }
        path.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")
        return {"ok": True, "slot": number, "path": str(path), "text": f"Saved to slot {number}."}

    def load(self, slot: Any = 1) -> dict[str, Any]:
        number = self._parse_slot(slot)
        path = self._slot_file(number)
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, ValueError) as error:
            raise RpgError(f"cannot load slot {number}: {error}") from error
        if not isinstance(data, dict) or data.get("game") != GAME_TITLE:
            raise RpgError(f"slot {number} is not a Rootless Sword save")
        try:
            version, internal, gauss = data["rng"]
            self.rng = random.Random()
            self.rng.setstate((int(version), tuple(int(value) for value in internal), gauss))
            self.player = copy.deepcopy(data["player"])
            self.zone_id = str(data["zone_id"])
            if self.zone_id not in ZONE_BY_ID:
                raise ValueError("unknown zone")
            self.battle = copy.deepcopy(data.get("battle"))
            self.cleared = [str(item) for item in data.get("cleared", []) if item in ZONE_BY_ID]
            self.log = [str(item) for item in data.get("log", [])][-200:]
            self.turn = int(data.get("turn", 0))
            self.ending = bool(data.get("ending", False))
            self.seed = int(data.get("seed", DEFAULT_SEED))
        except (KeyError, TypeError, ValueError) as error:
            raise RpgError(f"slot {number} is damaged: {error}") from error
        self._note(f"Loaded slot {number}.")
        return {"ok": True, "slot": number, "text": f"Loaded slot {number}.", "state": self.state()}

    def saves(self) -> list[int]:
        directory = self._save_dir()
        if directory is None:
            return []
        found = []
        for slot in range(1, MAX_SLOT + 1):
            if (directory / f"rootless-sword-slot-{slot}.json").is_file():
                found.append(slot)
        return found

    # ---- views -----------------------------------------------------------------

    def state(self) -> dict[str, Any]:
        zone = self._zone()
        zones = []
        for item in ZONES:
            zones.append(
                {
                    "id": item["id"],
                    "name": item["name"],
                    "blurb": item["blurb"],
                    "unlocked": self.unlocked(item["id"]),
                    "cleared": self.cleared_zone(item["id"]),
                    "boss_name": item["boss"]["name"],
                }
            )
        return {
            "game": GAME_TITLE,
            "subtitle": GAME_SUBTITLE,
            "version": GAME_VERSION,
            "player": copy.deepcopy(self.player),
            "zone": {
                "id": zone["id"],
                "name": zone["name"],
                "blurb": zone["blurb"],
                "unlocked": self.unlocked(zone["id"]),
                "cleared": self.cleared_zone(zone["id"]),
            },
            "zones": zones,
            "battle": copy.deepcopy(self.battle),
            "quests": self._quests(),
            "skills": self._skills(),
            "log": self.log[-40:],
            "ending": self.ending,
            "saves": self.saves(),
        }

    def status_text(self) -> str:
        player = self.player
        zone = self._zone()
        lines = [
            f"{GAME_TITLE} — {GAME_SUBTITLE} (v{GAME_VERSION})",
            f"{player['name']} · Lv {player['level']} · HP {player['hp']}/{player['max_hp']} · SP {player['sp']}/{player['max_sp']}",
            f"ATK {player['atk']} · DEF {player['defense']} · XP {player['xp']}/{player['xp_next']} · QAZ shards {player['shards']} · Potions {player['potions']} · Roots {player['roots']}/5",
            f"Zone: {zone['name']} ({'cleared' if self.cleared_zone(zone['id']) else 'open'})",
        ]
        if self.battle:
            enemy = self.battle["enemy"]
            lines.append(
                f"Battle: {enemy['name']} {self.battle['enemy_hp']}/{self.battle['enemy_max_hp']} HP"
                + (" · BOSS" if self.battle["boss"] else "")
            )
        else:
            lines.append("Battle: none")
        lines.append("Zones: " + ", ".join(f"{z['name']}[{'x' if self.cleared_zone(z['id']) else ('o' if self.unlocked(z['id']) else '-')}]" for z in ZONES))
        for quest in self._quests():
            lines.append(f"Quest {quest['id']}: {quest['title']} — {'DONE' if quest['done'] else 'active'}")
        if self.ending:
            lines.append(ENDING_TEXT)
        return "\n".join(lines)
