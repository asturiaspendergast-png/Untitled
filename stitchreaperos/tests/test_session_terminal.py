"""Tests for the real PTY adapter and the Godot terminal frame wire format."""
from __future__ import annotations

import sys
import tempfile
import time
import unittest
from pathlib import Path

from stitchreaperos.session.frames import encode_terminal_frame
from stitchreaperos.session.state import WindowState
from stitchreaperos.session.terminal_app import (
    TERMINAL_COLS,
    TERMINAL_ROWS,
    TerminalApp,
    session_command,
)
from stitchreaperos.terminal.screen import Screen


class TestFrameEncoder(unittest.TestCase):
    def test_first_frame_and_diff(self):
        screen = Screen(3, 8)
        screen.write("alpha")
        first, snapshot = encode_terminal_frame("win-1", screen)
        self.assertTrue(first["dirty"][0][1][0][0].startswith("alpha"))
        self.assertEqual(first["cursor"]["col"], 5)

        screen.move(1, 0)
        screen.write("beta")
        second, _ = encode_terminal_frame("win-1", screen, snapshot)
        self.assertEqual([row[0] for row in second["dirty"]], [1])
        self.assertTrue(second["dirty"][0][1][0][0].startswith("beta"))

    def test_resize_forces_a_full_frame(self):
        screen = Screen(3, 8)
        screen.write("alpha")
        _first, snapshot = encode_terminal_frame("win-1", screen)
        screen.resize(4, 8)
        second, _ = encode_terminal_frame("win-1", screen, snapshot)
        self.assertEqual(len(second["dirty"]), 4)

    def test_wide_character_keeps_its_base_cell(self):
        screen = Screen(2, 6)
        screen.write("字")
        frame, _ = encode_terminal_frame("win-1", screen)
        text = "".join(run[0] for row in frame["dirty"] for run in row[1])
        self.assertIn("字", text)

    def test_blank_row_is_an_empty_run_list(self):
        screen = Screen(2, 4)
        frame, _ = encode_terminal_frame("win-1", screen)
        self.assertEqual(frame["dirty"][0][1], [])


class TestTerminalApp(unittest.TestCase):
    def app(self, command, tmp, window=None):
        return TerminalApp(
            window or WindowState("win-1", "terminal", 244, 92, 960, 600, 1),
            home=Path(tmp),
            command=command,
        )

    def test_real_child_text_reaches_the_frame(self):
        frame = None
        with tempfile.TemporaryDirectory() as folder:
            app = self.app([sys.executable, "-c", "print('ready')"], folder)
            try:
                for _ in range(100):
                    if app.pump():
                        break
                    time.sleep(0.02)
                frame, _ = app.frame()
            finally:
                app.close()
        self.assertIsNotNone(frame)
        text = "".join(run[0] for row in frame["dirty"] for run in row[1])
        self.assertIn("ready", text)
        self.assertEqual((frame["rows"], frame["cols"]), (TERMINAL_ROWS, TERMINAL_COLS))

    def test_input_reaches_the_child(self):
        text = ""
        with tempfile.TemporaryDirectory() as folder:
            app = self.app([
                sys.executable, "-c",
                "import sys; print('ready', flush=True); print('got:' + sys.stdin.readline().strip(), flush=True)",
            ], folder)
            try:
                app.write(b"stitch\n")
                for _ in range(100):
                    if app.pump():
                        frame, _ = app.frame()
                        text = "".join(run[0] for row in frame["dirty"] for run in row[1])
                        if "got:stitch" in text:
                            break
                    time.sleep(0.02)
            finally:
                app.close()
        self.assertIn("got:stitch", text)

    def test_terminal_home_is_passed_to_the_child(self):
        text = ""
        with tempfile.TemporaryDirectory() as folder:
            app = self.app([
                sys.executable, "-c",
                "import os; print(os.environ.get('STITCHRIP_HOME'))",
            ], folder)
            try:
                for _ in range(100):
                    if app.pump():
                        frame, _ = app.frame()
                        text = "".join(run[0] for row in frame["dirty"] for run in row[1])
                        if "terminal" in text:
                            break
                    time.sleep(0.02)
            finally:
                app.close()
        self.assertIn(str(Path(folder) / "terminal"), text)

    def test_default_command_skips_the_boot_chain(self):
        self.assertEqual(session_command()[-1], "--no-boot")

    def test_close_asks_the_child_to_exit_and_reports_clean_status(self):
        with tempfile.TemporaryDirectory() as folder:
            app = self.app([
                sys.executable, "-c",
                "import sys; sys.stdin.readline(); raise SystemExit(0)",
            ], folder)
            result = app.close()
        self.assertEqual(result["exit_status"], 0)
        self.assertTrue(result["clean"])
        self.assertEqual(result["method"], "exit")

    def test_close_terminates_a_stubborn_child_and_reports_not_clean(self):
        with tempfile.TemporaryDirectory() as folder:
            app = self.app([sys.executable, "-c", "import time; time.sleep(30)"], folder)
            result = app.close()
        self.assertIsNotNone(app.session.poll())
        self.assertFalse(result["clean"])
        self.assertNotEqual(result["exit_status"], 0)
        self.assertEqual(result["method"], "terminated")


if __name__ == "__main__":
    unittest.main()
