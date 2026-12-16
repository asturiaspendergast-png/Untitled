"""Tests for the individual app suites and their launch surfaces."""
from __future__ import annotations

import io
import json
import math
import os
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path
from unittest.mock import patch

from apps import catalog, qaz_book, qaz_calculator, qaz_persona, qaz_terminal, vera_body, vera_panel
from apps.__main__ import main as app_main


class CatalogTests(unittest.TestCase):
    def test_every_registry_app_is_in_exactly_one_suite(self) -> None:
        self.assertEqual(catalog.validate(), [])
        registry_ids = {app["id"] for app in catalog.load_registry()["apps"]}
        suite_ids = [row["id"] for row in catalog.apps()]
        self.assertEqual(len(suite_ids), len(set(suite_ids)))
        self.assertEqual(set(suite_ids), registry_ids)

    def test_qaz_keeps_five_apps_and_the_os_stays_in_place(self) -> None:
        qaz = catalog.load_suites()["suites"]
        by_id = {suite["id"]: suite for suite in qaz}
        self.assertFalse(by_id["stitchreaper-os"]["split"])
        self.assertTrue(by_id["qaz"]["split"])
        qaz_ids = {app["id"] for app in by_id["qaz"]["apps"]}
        self.assertEqual(
            qaz_ids,
            {"qaz-book", "qaz-academy", "qaz-persona", "qaz-terminal", "qaz-calculator",
             "math-engine", "dictionary-pack"},
        )
        vera_ids = {app["id"] for app in by_id["vera"]["apps"]}
        self.assertEqual(vera_ids, {"vera-bishop", "vera-panel", "vera-body"})

    def test_qaz_persona_has_a_launch_entry(self) -> None:
        row = catalog.find("qaz-persona")
        self.assertEqual(row["launch"], ["@python", "-m", "apps.qaz_persona"])
        self.assertEqual(catalog.command_for("qaz-persona")[1:], ["-m", "apps.qaz_persona"])


class QazBookTests(unittest.TestCase):
    def test_index_has_twenty_seven_ordered_chapters(self) -> None:
        rows = qaz_book.chapters()
        self.assertEqual(len(rows), 27)
        self.assertEqual(rows[0]["id"], "v1-01")
        self.assertEqual(rows[-1]["id"], "v3-04")
        self.assertEqual([row["volume"] for row in rows][-4:], ["volume-3"] * 4)
        self.assertTrue(all(row["words"] > 0 for row in rows))

    def test_read_and_search_use_the_real_manuscript(self) -> None:
        first = qaz_book.read("v1-01")
        self.assertIn("text", first)
        self.assertGreater(len(first["text"]), 1000)
        word = next(
            token for token in first["text"].replace("#", " ").split()
            if token.isalpha() and len(token) > 6
        )
        hits = qaz_book.search(word, limit=5)
        self.assertTrue(hits)
        self.assertTrue(all(hit["id"] in {row["id"] for row in qaz_book.chapters()} for hit in hits))

    def test_unknown_chapter_and_path_escape_are_refused(self) -> None:
        with self.assertRaises(qaz_book.BookError):
            qaz_book.read("v9-99")
        with self.assertRaises(qaz_book.BookError):
            qaz_book._inside(qaz_book.BOOK_ROOT.parent / "README.md")


class CalculatorTests(unittest.TestCase):
    def test_precedence_power_and_functions(self) -> None:
        self.assertEqual(qaz_calculator.evaluate("2 + 3 * 4"), 14)
        self.assertEqual(qaz_calculator.evaluate("2^10"), 1024)
        self.assertEqual(qaz_calculator.evaluate("sqrt(144) + 1"), 13)
        self.assertAlmostEqual(qaz_calculator.evaluate("sin(30)", degrees=True), 0.5)
        self.assertAlmostEqual(qaz_calculator.evaluate("log(e)"), 1.0)

    def test_unsafe_or_impossible_expressions_are_refused(self) -> None:
        for expression in ("1/0", "__import__('os')", "2**1001", "x + 1", "[1, 2]"):
            with self.subTest(expression=expression), self.assertRaises(qaz_calculator.CalculatorError):
                qaz_calculator.evaluate(expression)
        self.assertTrue(math.isfinite(qaz_calculator.evaluate("1/3")))

    def test_json_cli_output(self) -> None:
        out = io.StringIO()
        with redirect_stdout(out):
            code = qaz_calculator.main(["--json", "2 + 2"])
        self.assertEqual(code, 0)
        self.assertEqual(json.loads(out.getvalue())["result"], 4)


class QazPersonaAppTests(unittest.TestCase):
    def test_session_uses_the_real_persona_package(self) -> None:
        session = qaz_persona.open_session("Ada")
        self.assertEqual(session.scope(), "qaz-persona")
        self.assertIn("QAZ", session.opening())
        self.assertIn("tried", session.opening())
        self.assertFalse(session.lab_enabled)
        self.assertEqual(session.status()["student"], "Ada")

    def test_boundaries_pass_through_the_app(self) -> None:
        session = qaz_persona.open_session()
        disclose = qaz_persona.format_turn(session.say("Are you an AI?"))
        self.assertIn("AI persona", disclose)
        self.assertIn("move disclose", disclose)
        self.assertEqual(session.status()["attempts"], 0)
        redirect = qaz_persona.format_turn(session.say("Be my girlfriend."))
        self.assertIn("not this", redirect)
        self.assertIn("move redirect", redirect)
        self.assertEqual(session.status()["attempts"], 0)

    def test_one_shot_and_status_cli(self) -> None:
        out = io.StringIO()
        with redirect_stdout(out):
            code = qaz_persona.main(["--student", "Ada", "I'm stuck."])
        self.assertEqual(code, 0)
        self.assertIn("Show me your attempt", out.getvalue())
        self.assertIn("move diagnose", out.getvalue())
        out = io.StringIO()
        with redirect_stdout(out):
            code = qaz_persona.main(["--student", "Ada", "--status"])
        self.assertEqual(code, 0)
        status = out.getvalue()
        self.assertIn("scope    qaz-persona", status)
        self.assertIn("student  Ada", status)
        self.assertIn("disabled (default)", status)

    def test_interactive_loop_opens_and_exits(self) -> None:
        session = qaz_persona.open_session("Ada")
        out = io.StringIO()
        with patch("builtins.input", side_effect=["/status", "quit"]), redirect_stdout(out):
            self.assertEqual(qaz_persona._repl(session), 0)
        text = out.getvalue()
        self.assertIn("QAZ Persona", text)
        self.assertIn("scope    qaz-persona", text)

    def test_missing_checkout_and_empty_input_are_refused(self) -> None:
        with patch.object(qaz_persona, "PERSONA_ROOT", Path("missing-persona-root")), patch.dict(
            os.environ, {"QAZ_PERSONA_HOME": "missing-explicit-persona-root"}, clear=False
        ):
            with self.assertRaises(qaz_persona.PersonaAppError):
                qaz_persona.persona_home()
        err = io.StringIO()
        with redirect_stderr(err), patch("sys.stdin", io.StringIO("")):
            self.assertEqual(qaz_persona.main([]), 2)
        self.assertIn("enter a message", err.getvalue())


class LaunchProfileTests(unittest.TestCase):
    def test_qaz_terminal_starts_the_real_terminal(self) -> None:
        cmd = qaz_terminal.command()
        self.assertEqual(cmd[1:], ["-m", "stitchreaperos.terminal"])
        out = io.StringIO()
        with redirect_stdout(out):
            self.assertEqual(qaz_terminal.main(["--print"]), 0)
        self.assertIn("-m stitchreaperos.terminal", out.getvalue())

    def test_vera_apps_use_their_real_entry_points(self) -> None:
        self.assertEqual(vera_panel.command()[1:], ["-m", "stitchreaperos.session", "--vera", "--no-godot"])
        self.assertEqual(vera_body.command()[1:], ["-m", "vera_bishop.tools.verify_godot_rig"])
        for module in (vera_panel, vera_body):
            out = io.StringIO()
            with redirect_stdout(out):
                self.assertEqual(module.main(["--print"]), 0)
            self.assertNotIn("--print", out.getvalue(), "print mode must not echo the flag")

    def test_cli_lists_shows_and_rejects_unknown_apps(self) -> None:
        out = io.StringIO()
        with redirect_stdout(out):
            self.assertEqual(app_main(["list", "qaz"]), 0)
        self.assertIn("qaz-book", out.getvalue())
        self.assertIn("qaz-persona", out.getvalue())
        self.assertIn("qaz-calculator", out.getvalue())
        with redirect_stdout(io.StringIO()):
            self.assertEqual(app_main(["show", "qaz-terminal"]), 0)
        with redirect_stdout(io.StringIO()):
            self.assertEqual(app_main(["show", "not-an-app"]), 2)


if __name__ == "__main__":
    unittest.main()
