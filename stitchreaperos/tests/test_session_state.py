"""Tests for the session snapshot that Godot renders and the store persists."""
from __future__ import annotations

import unittest

from stitchreaperos.session.state import Phase, SessionState, WindowState


class TestWindowState(unittest.TestCase):
    def test_round_trip_preserves_geometry_and_app(self):
        window = WindowState("win-1", "terminal", 300, 120, 900, 560, 2)
        self.assertEqual(WindowState.from_dict(window.to_dict()), window)

    def test_clamping_keeps_the_window_usable_and_on_screen(self):
        window = WindowState("win-1", "terminal", -20, 700, 2000, 100, 1)
        clamped = window.clamped(1280, 720)
        self.assertEqual((clamped.w, clamped.h), (1280, 200))
        self.assertEqual((clamped.x, clamped.y), (0, 520))

    def test_defaults_fill_missing_fields(self):
        window = WindowState.from_dict({"id": "win-2", "app": "terminal"})
        self.assertEqual((window.x, window.y, window.w, window.h), (244, 92, 960, 600))


class TestSessionState(unittest.TestCase):
    def test_payload_is_the_desktop_contract(self):
        state = SessionState(
            phase=Phase.DESKTOP,
            windows=[WindowState("win-1", "terminal", 244, 92, 960, 600, 1)],
        )
        payload = state.payload()
        self.assertEqual(payload["phase"], "desktop")
        self.assertEqual(payload["profile"], "default")
        self.assertEqual(payload["windows"][0]["app"], "terminal")
        self.assertEqual(payload["dock"], ["terminal", "qaz"])
        self.assertNotIn("schema", payload)

    def test_unknown_schema_is_rejected(self):
        with self.assertRaises(ValueError):
            SessionState.from_dict({"schema": 99, "windows": []})

    def test_window_lookup_returns_none_for_unknown_id(self):
        state = SessionState(windows=[WindowState("win-1", "terminal")])
        self.assertEqual(state.window("win-1").app, "terminal")
        self.assertIsNone(state.window("missing"))


if __name__ == "__main__":
    unittest.main()
