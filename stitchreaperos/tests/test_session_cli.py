"""Tests for the session launcher without requiring Godot on this host."""
from __future__ import annotations

import unittest
from pathlib import Path

from stitchreaperos.session.__main__ import godot_command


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


if __name__ == "__main__":
    unittest.main()
