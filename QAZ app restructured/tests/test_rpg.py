"""Rootless Sword engine tests: rules, determinism, saves, and a full clear."""
from __future__ import annotations

import json
import unittest

from support import RuntimeCase

from qaz_app.rpg import GAME_TITLE, GAME_VERSION, ZONES, RpgError, RootlessSword


def play_bot(game: RootlessSword, max_steps: int = 12000) -> int:
    """A deterministic bot that clears the whole game using its real rules.

    It rests in cleared zones with Guard + Root Bind, stocks potions from normal
    fights, and uses its strongest unlocked skill on bosses.
    """
    steps = 0
    while steps < max_steps:
        if game.ending:
            return steps
        state = game.state()
        player = state["player"]
        battle = state["battle"]
        ratio = player["hp"] / player["max_hp"]
        skills = {skill["id"]: skill for skill in state["skills"]}
        if battle is None:
            if state["zone"]["cleared"]:
                nxt = next((z for z in state["zones"] if z["unlocked"] and not z["cleared"]), None)
                if nxt is None:
                    return steps
                game.travel(nxt["id"])
            elif ratio < 0.7 or player["potions"] == 0:
                cleared = [z for z in state["zones"] if z["cleared"]]
                target = cleared[0]["id"] if cleared else None
                if target and target != state["zone"]["id"]:
                    game.travel(target)
                game.explore()
            else:
                game.challenge_boss()
            steps += 1
            continue
        boss = battle["boss"]
        if boss and ratio < 0.45 and player["potions"] > 0:
            choice = "potion"
        elif ratio < 0.62:
            choice = "root" if player["sp"] >= 3 else "guard"
        elif boss:
            if skills["break"]["unlocked"] and player["sp"] >= 8:
                choice = "break"
            elif skills["cut"]["unlocked"] and player["sp"] >= 6:
                choice = "cut"
            elif player["sp"] >= 4:
                choice = "sever"
            else:
                choice = "attack"
        elif ratio < 0.8:
            choice = "root" if player["sp"] >= 3 else "guard"
        elif player["sp"] >= 4:
            choice = "sever"
        else:
            choice = "attack"
        game.action(choice)
        steps += 1
    return steps


class RpgTests(RuntimeCase):
    seed = 12345

    def test_new_game_state_shape(self) -> None:
        state = self.runtime.rpg.new_game("Aya", seed=99)
        self.assertEqual(state["game"], GAME_TITLE)
        self.assertEqual(state["version"], GAME_VERSION)
        self.assertEqual(state["player"]["name"], "Aya")
        self.assertEqual(state["player"]["hp"], state["player"]["max_hp"])
        self.assertEqual(state["zone"]["id"], "fallen-gate")
        self.assertEqual(len(state["zones"]), 5)
        self.assertEqual(len(state["quests"]), 3)
        self.assertEqual(len(state["skills"]), 6)
        self.assertEqual([z["id"] for z in state["zones"]], [z["id"] for z in ZONES])
        self.assertEqual(state["zones"][0]["unlocked"], True)
        self.assertFalse(state["zones"][1]["unlocked"])

    def test_same_seed_same_fight(self) -> None:
        a = RootlessSword(seed=4242, state_dir=self.state_dir)
        b = RootlessSword(seed=4242, state_dir=self.state_dir)
        a.explore()
        b.explore()
        self.assertEqual(a.state()["battle"], b.state()["battle"])
        self.assertEqual(a.action("attack")["lines"], b.action("attack")["lines"])

    def test_travel_rules(self) -> None:
        game = self.runtime.rpg
        game.new_game("Tester")
        with self.assertRaises(RpgError):
            game.travel("glass-orchard")
        with self.assertRaises(RpgError):
            game.travel("nowhere")
        game.travel("fallen-gate")  # current zone is allowed

    def test_battle_guards(self) -> None:
        game = self.runtime.rpg
        game.new_game("Tester", seed=5)
        with self.assertRaises(RpgError):
            game.action("attack")
        with self.assertRaises(RpgError):
            game.action("dance")
        game.explore()
        with self.assertRaises(RpgError):
            game.explore()
        with self.assertRaises(RpgError):
            game.travel("fallen-gate")
        with self.assertRaises(RpgError):
            game.action("cut")  # locked at level 1
        with self.assertRaises(RpgError):
            game.action("break")
        with self.assertRaises(RpgError):
            game.action("dance")
        # Potions are refused at full HP and are not consumed.
        potions = game.state()["player"]["potions"]
        with self.assertRaises(RpgError):
            game.action("potion")
        self.assertEqual(game.state()["player"]["potions"], potions)

    def test_guard_and_root_bind(self) -> None:
        game = self.runtime.rpg
        game.new_game("Tester", seed=8)
        game.explore()
        game.player["hp"] = 30
        before = game.state()["player"]
        self.assertGreaterEqual(before["sp"], 3)
        game.action("root")
        after = game.state()["player"]
        self.assertLessEqual(after["sp"], before["sp"] - 3)
        self.assertGreater(after["hp"], 30)
        guard = game.action("guard")
        self.assertTrue(guard["ok"])
        self.assertEqual(guard["outcome"], "ongoing")

    def test_skills_unlock_with_level(self) -> None:
        game = self.runtime.rpg
        game.new_game("Tester")
        game.player["level"] = 3
        skills = {skill["id"]: skill for skill in game.state()["skills"]}
        self.assertTrue(skills["cut"]["unlocked"])
        self.assertFalse(skills["break"]["unlocked"])
        game.player["level"] = 5
        skills = {skill["id"]: skill for skill in game.state()["skills"]}
        self.assertTrue(skills["break"]["unlocked"])

    def test_save_and_load_roundtrip(self) -> None:
        game = self.runtime.rpg
        game.new_game("Saver", seed=77)
        game.explore()
        game.action("attack")
        game.action("attack")
        snapshot = game.state()
        saved = game.save(1)
        self.assertEqual(saved["slot"], 1)
        self.assertTrue((self.state_dir / "rpg" / "rootless-sword-slot-1.json").is_file())
        self.assertEqual(game.saves(), [1])
        game.new_game("Other", seed=1)
        self.assertNotEqual(game.state()["player"]["name"], "Saver")
        loaded = game.load(1)
        self.assertEqual(loaded["slot"], 1)
        after = game.state()
        self.assertEqual(after["player"], snapshot["player"])
        self.assertEqual(after["zone"]["id"], snapshot["zone"]["id"])
        self.assertEqual(after["battle"], snapshot["battle"])
        self.assertEqual(after["log"][:-1], snapshot["log"])
        with self.assertRaises(RpgError):
            game.save(0)
        with self.assertRaises(RpgError):
            game.save(6)
        with self.assertRaises(RpgError):
            game.save("first")
        with self.assertRaises(RpgError):
            game.load(4)
        bad = self.state_dir / "rpg" / "rootless-sword-slot-3.json"
        bad.write_text(json.dumps({"game": "Not Rootless Sword"}), encoding="utf-8")
        with self.assertRaises(RpgError):
            game.load(3)

    def test_full_playthrough_reaches_the_ending(self) -> None:
        game = RootlessSword(seed=12345, state_dir=self.state_dir)
        game.new_game("Bot", seed=12345)
        steps = play_bot(game)
        state = game.state()
        self.assertTrue(state["ending"], f"bot did not finish in {steps} steps: {state['zone']} {state['player']}")
        self.assertEqual(state["player"]["roots"], 5)
        self.assertEqual(state["player"]["bosses"], 5)
        self.assertTrue(all(zone["cleared"] for zone in state["zones"]))
        self.assertTrue(all(quest["done"] for quest in state["quests"]))
        self.assertGreater(state["player"]["level"], 1)
        self.assertIn("Rootless Crown falls", game.status_text())
        # An ending save round-trips.
        game.save(5)
        loaded = RootlessSword(seed=1, state_dir=self.state_dir)
        loaded.load(5)
        self.assertTrue(loaded.state()["ending"])
        self.assertEqual(loaded.state()["player"]["roots"], 5)

    def test_playthrough_is_deterministic(self) -> None:
        first = RootlessSword(seed=31337, state_dir=self.state_dir)
        first.new_game("D1", seed=31337)
        play_bot(first, max_steps=200)
        second = RootlessSword(seed=31337, state_dir=self.state_dir)
        second.new_game("D1", seed=31337)
        play_bot(second, max_steps=200)
        self.assertEqual(first.state()["player"], second.state()["player"])
        self.assertEqual(first.state()["zone"]["id"], second.state()["zone"]["id"])


if __name__ == "__main__":
    unittest.main()
