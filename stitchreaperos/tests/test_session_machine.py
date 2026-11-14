"""Tests for the session phase machine and app lifecycle."""
from __future__ import annotations

import tempfile
import unittest
from pathlib import Path

from stitchreaperos.session.apps import AppRegistry, AppSpec
from stitchreaperos.session.machine import SessionMachine
from stitchreaperos.session.state import Phase, SessionState, WindowState
from stitchreaperos.session.store import Store


class FakeApp:
    def __init__(self) -> None:
        self.closed = False

    def close(self) -> None:
        self.closed = True


class TestAppRegistry(unittest.TestCase):
    def test_open_and_close_are_window_scoped(self):
        registry = AppRegistry()
        made = []

        def factory(window):
            app = FakeApp()
            made.append((window.id, app))
            return app

        registry.register(AppSpec("terminal", "Terminal", factory))
        window = WindowState("win-1", "terminal")
        first = registry.open("terminal", window)
        self.assertIs(registry.get("win-1"), first)
        self.assertIs(registry.open("terminal", window), first)
        registry.close("win-1")
        self.assertTrue(first.closed)
        self.assertEqual(registry.running(), [])
        self.assertEqual(made[0][0], "win-1")

    def test_unknown_app_is_rejected(self):
        registry = AppRegistry()
        with self.assertRaises(KeyError):
            registry.open("missing", WindowState("win-1", "missing"))


class TestMachine(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.store = Store(Path(self.tmp.name))
        self.apps = AppRegistry()
        self.made: list[tuple[str, FakeApp]] = []

        def factory(window):
            app = FakeApp()
            self.made.append((window.id, app))
            return app

        self.apps.register(AppSpec("terminal", "Terminal", factory))
        self.apps.register(AppSpec("qaz", "QAZ Academy", factory))
        self.machine = SessionMachine(self.store, self.apps)

    def tearDown(self) -> None:
        self.tmp.cleanup()

    def test_login_opens_a_terminal_and_logout_closes_it_without_losing_geometry(self):
        self.machine.boot_complete()
        self.machine.login()
        self.assertEqual(self.machine.state.phase, Phase.DESKTOP)
        self.assertEqual(self.machine.state.windows[0].app, "terminal")
        self.machine.logout()
        self.assertEqual(self.machine.state.phase, Phase.LOGIN)
        self.assertTrue(self.made[0][1].closed)
        self.machine.login()
        self.assertEqual(self.machine.state.windows[0].x, 244)
        self.assertEqual(len(self.made), 2)

    def test_move_clamps_and_persists_geometry(self):
        self.machine.boot_complete()
        self.machine.login()
        self.machine.move("win-1", -40, 900)
        window = self.machine.state.windows[0]
        self.assertEqual((window.x, window.y), (0, 120))
        saved = self.store.load_session().windows[0]
        self.assertEqual((saved.x, saved.y), (0, 120))

    def test_unknown_profile_is_rejected(self):
        self.machine.boot_complete()
        with self.assertRaises(ValueError):
            self.machine.login("someone-else")
        self.assertEqual(self.machine.state.phase, Phase.LOGIN)

    def test_login_before_boot_is_rejected(self):
        with self.assertRaises(ValueError):
            self.machine.login()

    def test_default_dock_includes_qaz(self):
        self.assertIn("terminal", self.machine.state.dock)
        self.assertIn("qaz", self.machine.state.dock)

    def test_launch_allocates_a_new_window_and_close_removes_it(self):
        self.machine.boot_complete()
        self.machine.login()
        window = self.machine.launch("terminal")
        self.assertNotEqual(window.id, "win-1")
        self.machine.close(window.id)
        self.assertIsNone(self.machine.state.window(window.id))
        self.assertEqual(self.machine.state.last_app, "terminal")

    def test_login_drops_a_restored_window_the_registry_cannot_open(self):
        self.store.save_session(SessionState(
            phase=Phase.LOGIN,
            windows=[
                WindowState("win-1", "terminal"),
                WindowState("win-2", "vera"),
            ],
            last_app="vera",
        ))
        self.machine = SessionMachine(self.store, self.apps)
        self.machine.boot_complete()
        self.machine.login()
        self.assertEqual([window.app for window in self.machine.state.windows], ["terminal"])
        self.assertEqual(self.machine.state.last_app, "terminal")

    def test_shutdown_closes_apps_and_saves_exiting(self):
        self.machine.boot_complete()
        self.machine.login()
        self.machine.shutdown()
        self.assertEqual(self.machine.state.phase, Phase.EXITING)
        self.assertTrue(self.made[0][1].closed)
        self.assertEqual(self.store.load_session().phase, Phase.EXITING)


if __name__ == "__main__":
    unittest.main()
