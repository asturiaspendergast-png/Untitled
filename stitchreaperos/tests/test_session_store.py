"""Tests for the owner-only profile/session store."""
from __future__ import annotations

import json
import stat
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.session.state import SessionState, WindowState
from stitchreaperos.session.store import Store


class TestStore(unittest.TestCase):
    def test_first_session_has_a_private_home_and_private_file(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder) / "home")
            store.save_session(SessionState(windows=[
                WindowState("win-1", "terminal", 244, 92, 960, 600, 1)
            ]))
            self.assertEqual(stat.S_IMODE(store.home.stat().st_mode), 0o700)
            self.assertEqual(stat.S_IMODE((store.home / "session.json").stat().st_mode), 0o600)
            self.assertFalse(list(store.home.glob("session.json.tmp")))
            self.assertEqual(store.load_session().windows[0].x, 244)

    def test_corrupt_session_is_quarantined(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder))
            store.ensure()
            (store.home / "session.json").write_text("{broken", encoding="utf-8")
            loaded = store.load_session()
            self.assertEqual(loaded.windows, [])
            self.assertTrue(list(store.home.glob("session.json.corrupt-*")))

    def test_unknown_schema_is_quarantined(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder))
            store.ensure()
            (store.home / "session.json").write_text(
                json.dumps({"schema": 99, "windows": []}), encoding="utf-8")
            self.assertEqual(store.load_session().windows, [])
            self.assertTrue(list(store.home.glob("session.json.corrupt-*")))

    def test_profile_mark_login_writes_timestamp(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder))
            store.mark_login()
            profile = store.load_profile()
            self.assertEqual(profile.name, "default")
            self.assertIsNotNone(profile.last_login)
            self.assertTrue(profile.created_at)
            stored = json.loads((store.home / "profile.json").read_text(encoding="utf-8"))
            self.assertEqual(stored["name"], "default")
            self.assertEqual(stored["last_login"], profile.last_login)

    def test_endpoint_lives_under_the_home(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder))
            self.assertEqual(store.endpoint_path, Path(folder) / "session.endpoint")


if __name__ == "__main__":
    unittest.main()
