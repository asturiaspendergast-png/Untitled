"""Tests for the session launcher without requiring Godot on this host."""
from __future__ import annotations

import io
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

from stitchreaperos.session.__main__ import _parser, godot_command, main
from stitchreaperos.session.server import SessionServer


class TestCli(unittest.TestCase):
    def test_godot_targets_the_os_scene(self):
        command = godot_command("/usr/bin/godot", Path("/repo/game"))
        self.assertEqual(command, [
            "/usr/bin/godot", "--path", "/repo/game",
            "res://os/scenes/session.tscn",
        ])

    def test_godot_scene_can_be_overridden(self):
        command = godot_command("/usr/bin/godot", Path("/repo/game"),
                                "res://main.tscn")
        self.assertEqual(command[-1], "res://main.tscn")

    def test_vera_panel_is_opt_in(self):
        self.assertFalse(_parser().parse_args([]).vera)
        self.assertTrue(_parser().parse_args(["--vera"]).vera)
        three_d = _parser().parse_args(["--vera-3d"])
        self.assertTrue(three_d.vera_3d)
        self.assertFalse(three_d.vera)


class TestDoctorCli(unittest.TestCase):
    def test_doctor_is_opt_in(self):
        self.assertFalse(_parser().parse_args([]).doctor)
        self.assertTrue(_parser().parse_args(["--doctor"]).doctor)

    def test_a_missing_home_exits_nonzero_with_a_fix(self):
        with tempfile.TemporaryDirectory() as folder:
            home = Path(folder) / "missing"
            out = io.StringIO()
            with redirect_stdout(out):
                code = main(["--doctor", "--home", str(home)])
            self.assertEqual(code, 1)
            self.assertIn("stitch-session", out.getvalue())

    def test_a_live_session_exits_zero(self):
        with tempfile.TemporaryDirectory() as folder:
            server = SessionServer(Path(folder), skip_boot=True)
            server.start()
            try:
                out = io.StringIO()
                with redirect_stdout(out):
                    code = main(["--doctor", "--home", folder])
                self.assertEqual(code, 0, out.getvalue())
                self.assertIn("socket", out.getvalue())
            finally:
                server.stop()


if __name__ == "__main__":
    unittest.main()
