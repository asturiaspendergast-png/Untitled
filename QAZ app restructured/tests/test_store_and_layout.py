"""Store catalog, version and layout parity tests."""
from __future__ import annotations

import json
import re
import unittest
from pathlib import Path

from support import APP_ROOT, RuntimeCase

from qaz_app.paths import app_version
from qaz_app.store import APPS, LAYOUT_MODES, SECTIONS, Store, StoreError

WEB_DIR = APP_ROOT / "qaz_app" / "web"


class VersionTests(unittest.TestCase):
    def test_version_file_is_1_00(self) -> None:
        self.assertEqual((APP_ROOT / "VERSION").read_text(encoding="utf-8").strip(), "1.00")
        self.assertEqual(app_version(), "1.00")

    def test_rpg_and_store_versions_are_1_00(self) -> None:
        from qaz_app.rpg import GAME_VERSION

        self.assertEqual(GAME_VERSION, "1.00")


class StoreTests(RuntimeCase):
    def test_catalog_lists_every_app_once(self) -> None:
        catalog = self.runtime.store.catalog()
        self.assertEqual(catalog["name"], "QAZ Store")
        self.assertEqual(catalog["version"], "1.00")
        ids = [app["id"] for app in catalog["apps"]]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertEqual(set(ids), {"rpg", "academy", "math", "terminal", "qaz-ai", "vera-ai", "calculator"})
        for section in catalog["sections"]:
            self.assertTrue(section["apps"], f"section {section['id']} is empty")
        self.assertEqual({section["id"] for section in catalog["sections"]}, {section["id"] for section in SECTIONS})

    def test_required_apps_are_present(self) -> None:
        catalog = self.runtime.store.catalog()
        names = {app["id"]: app for app in catalog["apps"]}
        self.assertEqual(names["rpg"]["name"], "Rootless Sword")
        self.assertEqual(names["rpg"]["section"], "games")
        self.assertEqual(names["academy"]["section"], "learn")
        self.assertEqual(names["math"]["section"], "learn")
        self.assertIn("QAZ", names["qaz-ai"]["name"])
        self.assertIn("Vera Bishop", names["vera-ai"]["name"])

    def test_mobile_and_desktop_get_the_same_apps(self) -> None:
        store = self.runtime.store
        desktop = store.apps_for_layout("desktop")
        mobile = store.apps_for_layout("mobile")
        auto = store.apps_for_layout("auto")
        self.assertEqual(desktop, mobile)
        self.assertEqual(desktop, auto)
        self.assertEqual([app["id"] for app in desktop], [app["id"] for app in store.apps()])
        with self.assertRaises(StoreError):
            store.apps_for_layout("tablet")

    def test_open_and_recent(self) -> None:
        opened = self.runtime.store.open("rpg")
        self.assertTrue(opened["ok"])
        self.assertEqual(opened["app"]["id"], "rpg")
        self.assertEqual(self.runtime.store.recent()[0]["id"], "rpg")
        self.runtime.store.open("academy")
        self.assertEqual([app["id"] for app in self.runtime.store.recent()], ["academy", "rpg"])
        with self.assertRaises(StoreError):
            self.runtime.store.open("nope")

    def test_layout_metadata_is_shared(self) -> None:
        layout = self.runtime.store.catalog()["layout"]
        self.assertEqual(layout["modes"], list(LAYOUT_MODES))
        self.assertEqual(layout["window_class"], "qaz-window")
        self.assertEqual(layout["nav_class"], "qaz-rail")
        self.assertTrue(layout["same_registry"])

    def test_snapshot_contains_every_subapp(self) -> None:
        snap = self.runtime.snapshot()
        self.assertEqual(snap["version"], "1.00")
        self.assertNotIn("error", snap["academy"])
        stats = snap["academy"]["stats"]
        self.assertEqual(stats["tracks"], 4)
        self.assertEqual(stats["lessons"], sum(track["lessons"] for track in snap["academy"]["tracks"]))
        self.assertEqual(stats["modules"], sum(track["modules"] for track in snap["academy"]["tracks"]))
        self.assertGreaterEqual(stats["lessons"], 300)
        self.assertEqual(snap["math"]["summary"]["subject_count"], 33)
        self.assertEqual(snap["rpg"]["game"], "Rootless Sword")
        self.assertEqual(len(snap["terminal_commands"]), 17)
        json.dumps(snap)  # must be JSON-serializable for the API


class LayoutParityTests(unittest.TestCase):
    """The two layouts must share one DOM, one registry and one window shell."""

    @classmethod
    def setUpClass(cls) -> None:
        cls.html = (WEB_DIR / "index.html").read_text(encoding="utf-8")
        cls.css = (WEB_DIR / "app.css").read_text(encoding="utf-8")
        cls.js = (WEB_DIR / "app.js").read_text(encoding="utf-8")

    def test_one_shell_and_one_window(self) -> None:
        self.assertEqual(self.html.count('id="qaz-rail"'), 1)
        self.assertEqual(self.html.count('id="qaz-window"'), 1)
        self.assertEqual(self.html.count('id="qaz-home"'), 1)
        self.assertEqual(self.html.count('id="window-body"'), 1)
        self.assertEqual(self.html.count('id="layout-select"'), 1)
        self.assertIn('href="/static/app.css"', self.html)
        self.assertIn('src="/static/app.js"', self.html)
        for option in ("auto", "desktop", "mobile"):
            self.assertIn(f'value="{option}"', self.html)

    def test_css_switches_layout_without_a_second_tree(self) -> None:
        self.assertIn('.qaz-shell {', self.css)
        self.assertIn('body[data-layout="mobile"] .qaz-rail', self.css)
        self.assertIn('body[data-layout="mobile"] .qaz-shell', self.css)
        self.assertIn('body[data-layout="auto"] .qaz-shell', self.css)
        self.assertIn("@media (max-width: 800px)", self.css)
        # The rail is the only element that moves: left column on desktop, dock on mobile.
        self.assertIn("grid-template-areas:", self.css)
        self.assertIn('"rail main"', self.css)
        self.assertIn('"top" "main" "status" "rail"', self.css)

    def test_one_client_renders_every_app(self) -> None:
        for app_id in ("rpg", "academy", "math", "terminal", "qaz-ai", "vera-ai", "calculator"):
            self.assertIn(f'"{app_id}"', self.js)
        for fn in ("renderTerminal", "renderRpg", "renderAcademy", "renderMath", "renderPersona", "renderCalculator", "renderWindow"):
            self.assertIn(f"function {fn}", self.js)
        # The terminal and the store use the same window-body path.
        self.assertIn("function renderWindow", self.js)
        self.assertIn('if (id === "terminal") renderTerminal(body)', self.js)
        self.assertIn('else if (id === "rpg") renderRpg(body)', self.js)
        # No HTML injection: every dynamic string goes through text nodes.
        self.assertNotIn("innerHTML", self.js)
        self.assertNotIn("outerHTML", self.js)
        self.assertNotIn("insertAdjacentHTML", self.js)
        self.assertNotIn("document.write", self.js)

    def test_client_uses_the_same_api_surface(self) -> None:
        for endpoint in (
            "/api/state",
            "/api/terminal",
            "/api/personas/ask",
            "/api/vera/tick",
            "/api/rpg/action",
            "/api/rpg/travel",
            "/api/rpg/boss",
            "/api/rpg/explore",
            "/api/rpg/new",
            "/api/rpg/save",
            "/api/rpg/load",
            "/api/academy/search",
            "/api/academy/lesson",
            "/api/math/generate",
            "/api/calc",
        ):
            self.assertIn(endpoint, self.js)

    def test_layout_persists_only_the_mode(self) -> None:
        self.assertIn("localStorage.getItem(\"qaz-layout\")", self.js)
        self.assertIn("localStorage.setItem(\"qaz-layout\"", self.js)
        self.assertIn("document.body.dataset.layout", self.js)

    def test_css_has_no_second_mobile_registry(self) -> None:
        # The app list is rendered by app.js from /api/state, never hardcoded in HTML.
        for app_id in ("qaz-ai", "vera-ai"):
            self.assertNotIn(app_id, self.html)
        self.assertIsNone(re.search(r"\.mobile-[a-z]+-\{", self.css))


if __name__ == "__main__":
    unittest.main()
