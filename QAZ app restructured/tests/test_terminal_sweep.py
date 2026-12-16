"""Terminal sweep: every declared command runs and the core flows work."""
from __future__ import annotations

import shutil
import unittest

from support import RuntimeCase

from qaz_app.terminal import COMMAND_TABLE, TerminalError, safe_calc


class CalcTests(unittest.TestCase):
    def test_arithmetic(self) -> None:
        self.assertEqual(safe_calc("2 + 2 * 3"), 8)
        self.assertEqual(safe_calc("(2 + 2) * 3"), 12)
        self.assertEqual(safe_calc("2^5"), 32)
        self.assertEqual(safe_calc("7 // 2"), 3)
        self.assertEqual(safe_calc("sqrt(144)"), 12)
        self.assertAlmostEqual(safe_calc("sin(pi / 2)"), 1.0)
        self.assertEqual(safe_calc("-3 + 10"), 7)

    def test_refuses_unsafe_input(self) -> None:
        for bad in (
            "__import__('os').system('echo hi')",
            "open('/etc/passwd').read()",
            "(lambda: 1)()",
            "1 if True else 2",
            "x + 1",
            "9 ** 10000000",
            "sqrt(-4)",
            "1 / 0",
            "eval('1+1')",
        ):
            with self.subTest(bad=bad):
                with self.assertRaises((TerminalError, ZeroDivisionError, ValueError, OverflowError)):
                    safe_calc(bad)

    def test_empty_expression(self) -> None:
        with self.assertRaises(TerminalError):
            safe_calc("   ")


class TerminalSweepTests(RuntimeCase):
    seed = 7

    def test_every_command_sample_runs(self) -> None:
        names = [entry["name"] for entry in COMMAND_TABLE]
        self.assertEqual(len(names), len(set(names)))
        self.assertEqual(
            set(names),
            {
                "help", "clear", "version", "status", "store", "open", "calc", "qaz", "vera",
                "personas", "vera-tick", "rpg", "academy", "math", "history", "whoami", "echo",
            },
        )
        for entry in COMMAND_TABLE:
            with self.subTest(command=entry["name"]):
                result = self.runtime.terminal.run(entry["sample"])
                self.assertTrue(result["ok"], f"{entry['name']} failed: {result.get('output')} {result.get('error')}")
        self.runtime.personas.ask_vera("12 km/h to m/s")

    def test_help_lists_every_command(self) -> None:
        result = self.runtime.terminal.run("help")
        self.assertTrue(result["ok"])
        for entry in COMMAND_TABLE:
            self.assertIn(entry["name"], result["output"])
        detail = self.runtime.terminal.run("help rpg")
        self.assertIn("usage: rpg", detail["output"])

    def test_unknown_command_and_aliases(self) -> None:
        bad = self.runtime.terminal.run("frobnicate")
        self.assertFalse(bad["ok"])
        self.assertIn("unknown command", bad["output"])
        self.assertTrue(self.runtime.terminal.run("ver")["ok"])
        self.assertTrue(self.runtime.terminal.run("apps")["ok"])
        self.assertTrue(self.runtime.terminal.run("ai")["ok"])
        self.assertTrue(self.runtime.terminal.run("?")["ok"])
        self.assertTrue(self.runtime.terminal.run("cls")["clear"])

    def test_version_and_status_show_1_00(self) -> None:
        version = self.runtime.terminal.run("version")
        self.assertIn("QAZ Store 1.00", version["output"])
        self.assertIn("Rootless Sword 1.00", version["output"])
        self.assertIn("QAZ Academy", version["output"])
        self.assertIn("Math Generator", version["output"])
        status = self.runtime.terminal.run("status")
        self.assertIn("QAZ Store 1.00", status["output"])
        self.assertIn("Rootless Sword", status["output"])
        self.assertIn("scopes", self.runtime.terminal.run("personas")["output"])

    def test_store_and_open(self) -> None:
        store = self.runtime.terminal.run("store")
        for app_id in ("rpg", "academy", "math", "terminal", "qaz-ai", "vera-ai", "calculator"):
            self.assertIn(app_id, store["output"])
        self.assertTrue(self.runtime.terminal.run("store learn")["ok"])
        self.assertFalse(self.runtime.terminal.run("store nowhere")["ok"])
        opened = self.runtime.terminal.run("open academy")
        self.assertTrue(opened["ok"])
        self.assertEqual(opened["open_app"], "academy")
        self.assertFalse(self.runtime.terminal.run("open nowhere")["ok"])
        self.assertFalse(self.runtime.terminal.run("open")["ok"])

    def test_calc_command(self) -> None:
        result = self.runtime.terminal.run("calc 2 + 2 * 3")
        self.assertTrue(result["ok"])
        self.assertIn("= 8", result["output"])
        self.assertFalse(self.runtime.terminal.run("calc __import__('os')")["ok"])
        self.assertFalse(self.runtime.terminal.run("calc")["ok"])

    def test_qaz_and_vera_commands(self) -> None:
        qaz = self.runtime.terminal.run("qaz What is a fraction?")
        self.assertTrue(qaz["ok"], qaz.get("output"))
        self.assertIn("move", qaz["output"])
        self.assertIn("scope", qaz["output"])
        self.assertTrue(qaz["data"]["text"])
        vera = self.runtime.terminal.run("vera 12 km/h to m/s")
        self.assertTrue(vera["ok"], vera.get("output"))
        self.assertIn("Vera Bishop", vera["output"])
        self.assertIn("scope", vera["output"])
        self.assertIn("route", vera["output"])
        self.assertFalse(self.runtime.terminal.run("qaz")["ok"])
        self.assertFalse(self.runtime.terminal.run("vera")["ok"])
        personas = self.runtime.terminal.run("personas")
        self.assertIn("qaz-persona", personas["output"])
        self.assertIn("vera-bishop", personas["output"])

    def test_vera_tick_command(self) -> None:
        result = self.runtime.terminal.run("vera-tick 1")
        self.assertTrue(result["ok"], result.get("output"))
        self.assertIn("ticked 1 time", result["output"])
        self.assertEqual(len(result["data"]["reports"]), 1)
        self.assertFalse(self.runtime.terminal.run("vera-tick many")["ok"])

    def test_rpg_command_flow(self) -> None:
        self.assertTrue(self.runtime.terminal.run("rpg new Tester")["ok"])
        self.assertIn("Tester", self.runtime.terminal.run("rpg status")["output"])
        zones = self.runtime.terminal.run("rpg zones")
        self.assertIn("fallen-gate", zones["output"])
        locked = self.runtime.terminal.run("rpg travel glass-orchard")
        self.assertFalse(locked["ok"])
        self.assertIn("locked", locked["output"])
        explore = self.runtime.terminal.run("rpg explore")
        self.assertTrue(explore["ok"])
        self.assertIsNotNone(explore["data"]["state"]["battle"])
        # Attack until the fight ends.
        for _ in range(80):
            state = self.runtime.rpg.state()
            if not state["battle"]:
                break
            hit = self.runtime.terminal.run("rpg attack")
            self.assertTrue(hit["ok"], hit.get("output"))
        self.assertIsNone(self.runtime.rpg.state()["battle"])
        saved = self.runtime.terminal.run("rpg save 2")
        self.assertTrue(saved["ok"])
        self.assertIn("slot 2", saved["output"])
        self.assertIn("2", self.runtime.terminal.run("rpg saves")["output"])
        self.assertTrue(self.runtime.terminal.run("rpg new Other")["ok"])
        loaded = self.runtime.terminal.run("rpg load 2")
        self.assertTrue(loaded["ok"], loaded.get("output"))
        self.assertIn("Tester", loaded["output"])
        self.assertFalse(self.runtime.terminal.run("rpg travel nowhere")["ok"])
        self.assertFalse(self.runtime.terminal.run("rpg dance")["ok"])
        self.assertTrue(self.runtime.terminal.run("rpg help")["ok"])
        self.assertFalse(self.runtime.terminal.run("rpg attack")["ok"])  # no battle

    def test_academy_command(self) -> None:
        expected = self.runtime.academy.summary()["stats"]
        stats = self.runtime.terminal.run("academy stats")
        self.assertTrue(stats["ok"], stats.get("output"))
        self.assertIn(f"{expected['lessons']} lessons", stats["output"])
        self.assertIn(f"{expected['modules']} modules", stats["output"])
        self.assertIn("4 tracks", stats["output"])
        search = self.runtime.terminal.run("academy search place value")
        self.assertTrue(search["ok"])
        self.assertIn("MATH-L0-01-01", search["output"])
        lesson = self.runtime.terminal.run("academy lesson MATH-L0-01-01")
        self.assertTrue(lesson["ok"], lesson.get("output"))
        self.assertIn("Place Value", lesson["output"])
        self.assertFalse(self.runtime.terminal.run("academy lesson NOPE-1")["ok"])
        self.assertFalse(self.runtime.terminal.run("academy search")["ok"])
        self.assertTrue(self.runtime.terminal.run("academy tracks")["ok"])

    def test_math_command(self) -> None:
        summary = self.runtime.terminal.run("math summary")
        self.assertTrue(summary["ok"])
        self.assertIn("33 subjects", summary["output"])
        listing = self.runtime.terminal.run("math list")
        self.assertTrue(listing["ok"])
        self.assertIn("1. ", listing["output"])
        subject = self.runtime.math.subjects()[0]
        if shutil.which("node") is None:
            self.skipTest("node is not installed")
        gen = self.runtime.terminal.run(f"math gen {subject} easy 2")
        self.assertTrue(gen["ok"], gen.get("output"))
        self.assertEqual(len(gen["data"]["problems"]), 2)
        self.assertIn("Answer:", gen["output"])
        quoted = self.runtime.terminal.run(f'math gen "{subject}" hard 1')
        self.assertTrue(quoted["ok"], quoted.get("output"))
        self.assertFalse(self.runtime.terminal.run("math gen")["ok"])
        self.assertFalse(self.runtime.terminal.run(f"math gen {subject} easy banana")["ok"])
        self.assertFalse(self.runtime.terminal.run("math dance")["ok"])
        self.assertTrue(self.runtime.terminal.run("math help")["ok"])

    def test_history_whoami_echo_and_length(self) -> None:
        self.runtime.terminal.run("echo hello qaz")
        history = self.runtime.terminal.run("history")
        self.assertIn("echo hello qaz", history["output"])
        who = self.runtime.terminal.run("whoami")
        self.assertIn("qaz-persona", who["output"])
        self.assertIn("vera-bishop", who["output"])
        self.assertFalse(self.runtime.terminal.run("")["ok"])
        self.assertFalse(self.runtime.terminal.run("echo " + "x" * 5000)["ok"])


if __name__ == "__main__":
    unittest.main()
