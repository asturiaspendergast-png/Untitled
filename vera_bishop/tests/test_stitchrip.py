"""Vera inside StitchRIP: the shell is the host, not a mock."""
from __future__ import annotations

import io
import tempfile
import unittest
from pathlib import Path

from vera_bishop.limbs import stitchrip

try:
    from stitchreaperos.terminal.shell import Shell
except Exception:  # pragma: no cover - only when the host is absent
    Shell = None  # type: ignore[assignment]


@unittest.skipIf(Shell is None, "StitchReaperOS is not installed")
class TestStitchRipBinding(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.out = io.StringIO()
        self.err = io.StringIO()
        self.shell = Shell(
            out=self.out,
            err=self.err,
            banner=False,
            interactive=False,
            home=Path(self.tmp.name),
            boot_enabled=False,
        )
        self.session = stitchrip.install(self.shell, Path(self.tmp.name) / "codex")

    def run_line(self, line: str) -> tuple[int, str]:
        self.out.seek(0)
        self.out.truncate(0)
        status = self.shell.execute(line)
        return status, self.out.getvalue()

    def test_the_builtin_is_registered_once(self):
        self.assertTrue(stitchrip.register())
        self.assertTrue(stitchrip.register())
        from stitchreaperos.terminal.commands import COMMANDS
        self.assertIn("vera", COMMANDS)

    def test_session_is_lazy(self):
        self.assertFalse(self.session.opened)
        self.assertFalse((Path(self.tmp.name) / "codex").exists())

    def test_status_names_her(self):
        status, text = self.run_line("vera status")
        self.assertEqual(status, 0)
        self.assertIn("Vera Bishop", text)
        self.assertIn("tick", text)

    def test_status_shows_what_she_is_thinking_about(self):
        self.run_line("vera tick 2")
        status, text = self.run_line("vera status")
        self.assertEqual(status, 0)
        self.assertIn("thinking", text)
        self.assertNotIn("(quiet)", text)

    def test_tick_runs_the_loop(self):
        status, text = self.run_line("vera tick 2")
        self.assertEqual(status, 0)
        self.assertIn("ran 2 tick(s)", text)
        self.assertEqual(self.session.loop.tick_count, 2)
        self.assertIn("mood", text)

    def test_note_is_written_and_recalled(self):
        status, text = self.run_line("vera note the kettle is warm")
        self.assertEqual(status, 0)
        self.assertIn("noted as", text)
        status, text = self.run_line("vera recall kettle")
        self.assertEqual(status, 0)
        self.assertIn("kettle is warm", text)

    def test_hold_sets_the_tilt_and_the_next_tick_reads_it(self):
        status, text = self.run_line("vera hold kettle 10")
        self.assertEqual(status, 0)
        self.assertIn("holding 'kettle'", text)
        self.assertIn("1.25×", text)
        status, text = self.run_line("vera tick 1")
        self.assertEqual(status, 0)
        status, text = self.run_line("vera status")
        self.assertEqual(status, 0)
        self.assertIn("tilt", text)
        self.assertIn("kettle×1.25", text)

    def test_look_and_mood_answer_from_state(self):
        status, text = self.run_line("vera look")
        self.assertEqual(status, 0)
        self.assertIn("senses:", text)
        status, text = self.run_line("vera mood")
        self.assertEqual(status, 0)
        self.assertIn("ocean", text)
        self.assertIn("bond", text)

    def test_why_needs_a_tick(self):
        status, text = self.run_line("vera why")
        self.assertEqual(status, 0)
        self.assertIn("has not ticked", text)
        self.run_line("vera tick 1")
        status, text = self.run_line("vera why")
        self.assertEqual(status, 0)
        self.assertIn("möbius", text)

    def test_unknown_subcommand_fails_with_usage(self):
        status, text = self.run_line("vera dance")
        self.assertEqual(status, 2)
        self.assertIn("unknown subcommand", text)
        self.assertIn("vera tick", text)

    def test_help_lists_every_subcommand(self):
        status, text = self.run_line("vera help")
        self.assertEqual(status, 0)
        for word in ("status", "tick", "look", "mood", "recall", "why", "note"):
            self.assertIn(word, text)

    def test_alias_reaches_the_same_command(self):
        status, text = self.run_line("bishop status")
        self.assertEqual(status, 0)
        self.assertIn("Vera Bishop", text)

    def test_no_network_and_no_subprocess_in_the_limb(self):
        source = Path(stitchrip.__file__).read_text(encoding="utf-8")
        for forbidden in ("import socket", "import requests", "import urllib",
                          "import subprocess", "import http"):
            self.assertNotIn(forbidden, source)


if __name__ == "__main__":
    unittest.main()
