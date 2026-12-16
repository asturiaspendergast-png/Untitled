"""QAZ Store — one catalog that both the mobile and desktop layouts share.

The store owns the app list, the sections, the version and the recent list.
The Android-style layout and the desktop layout render the same entries from
this catalog; neither layout has its own copy.
"""
from __future__ import annotations

from typing import Any

from .paths import app_version

SECTIONS: tuple[dict[str, str], ...] = (
    {"id": "games", "title": "Games", "note": "Interactive QAZ worlds."},
    {"id": "learn", "title": "Learn", "note": "Academy lessons and the math generator."},
    {"id": "build", "title": "Build", "note": "The QAZ terminal."},
    {"id": "companion", "title": "Companion", "note": "Two personas, two separate memory scopes."},
    {"id": "tools", "title": "Tools", "note": "Quick utilities."},
)

APPS: tuple[dict[str, Any], ...] = (
    {
        "id": "rpg",
        "name": "Rootless Sword",
        "section": "games",
        "tagline": "A QAZ RPG: bind five roots, cut the Rootless Crown.",
        "detail": "An original turn-based RPG built for QAZ Store. Five zones, five bosses, skills, saves and an ending.",
        "terminal_command": "rpg",
        "accent": "violet",
        "badge": "RPG",
    },
    {
        "id": "academy",
        "name": "QAZ Academy",
        "section": "learn",
        "tagline": "The full academy catalog, read in place.",
        "detail": "Search lessons and open full packs from the real qaz_academy package.",
        "terminal_command": "academy",
        "accent": "cyan",
        "badge": "LEARN",
    },
    {
        "id": "math",
        "name": "Math Generator",
        "section": "learn",
        "tagline": "Practice problems from the real math_engine templates.",
        "detail": "Every subject in the workbook catalog, with steps and answers from generator_v3.js.",
        "terminal_command": "math",
        "accent": "amber",
        "badge": "MATH",
    },
    {
        "id": "terminal",
        "name": "QAZ Terminal",
        "section": "build",
        "tagline": "One prompt for the store, the files and both personas.",
        "detail": "A full command sweep over every app in QAZ Store. Type help to see the registry.",
        "terminal_command": "help",
        "accent": "green",
        "badge": "SHELL",
    },
    {
        "id": "qaz-ai",
        "name": "QAZ AI",
        "section": "companion",
        "tagline": "The teaching persona, wired to the real qaz_persona session.",
        "detail": "Each turn returns the move, the reason, the citation and the refusal state.",
        "terminal_command": "qaz",
        "accent": "cyan",
        "badge": "AI",
    },
    {
        "id": "vera-ai",
        "name": "Vera Bishop AI",
        "section": "companion",
        "tagline": "The archivist persona, wired to the real vera_bishop core.",
        "detail": "Answers come from the Vera front router and tools. Ticks run the real Vera loop.",
        "terminal_command": "vera",
        "accent": "magenta",
        "badge": "AI",
    },
    {
        "id": "calculator",
        "name": "QAZ Calculator",
        "section": "tools",
        "tagline": "A safe expression calculator.",
        "detail": "Arithmetic, powers, roots and common functions with an allow-list parser.",
        "terminal_command": "calc",
        "accent": "amber",
        "badge": "UTIL",
    },
)

APP_IDS = tuple(app["id"] for app in APPS)
LAYOUT_MODES = ("mobile", "desktop")


class StoreError(ValueError):
    """An unknown app or section."""


class Store:
    """The QAZ Store catalog and its recent list."""

    def __init__(self, runtime: Any = None) -> None:
        self.runtime = runtime
        self._recent: list[str] = []
        self._opened: list[str] = []

    @property
    def version(self) -> str:
        return app_version()

    def apps(self) -> list[dict[str, Any]]:
        return [dict(app) for app in APPS]

    def sections(self) -> list[dict[str, Any]]:
        rows = []
        for section in SECTIONS:
            apps = [dict(app) for app in APPS if app["section"] == section["id"]]
            rows.append({**section, "apps": apps})
        return rows

    def apps_for_layout(self, mode: str) -> list[dict[str, Any]]:
        """Return the app list for a layout.

        Mobile and desktop get the same list in the same order. That is the
        parity rule: the layouts may place the dock at the bottom or on the
        left, but they never show a different app set.
        """
        key = (mode or "auto").strip().casefold()
        if key not in ("auto", "mobile", "desktop"):
            raise StoreError(f"unknown layout mode {mode!r}")
        return self.apps()

    def get(self, app_id: str) -> dict[str, Any]:
        key = (app_id or "").strip().casefold()
        for app in APPS:
            if app["id"] == key:
                return dict(app)
        raise StoreError(f"unknown app {app_id!r}; use 'store' to see the ids")

    def open(self, app_id: str) -> dict[str, Any]:
        app = self.get(app_id)
        self._recent = [item for item in self._recent if item != app["id"]]
        self._recent.insert(0, app["id"])
        self._recent = self._recent[:6]
        if app["id"] not in self._opened:
            self._opened.append(app["id"])
        return {"ok": True, "app": app, "recent": list(self._recent)}

    def recent(self) -> list[dict[str, Any]]:
        return [self.get(app_id) for app_id in self._recent]

    def catalog(self) -> dict[str, Any]:
        return {
            "name": "QAZ Store",
            "version": self.version,
            "unified": True,
            "layout": {
                "modes": list(LAYOUT_MODES),
                "default": "auto",
                "window_class": "qaz-window",
                "nav_class": "qaz-rail",
                "same_registry": True,
            },
            "sections": self.sections(),
            "apps": self.apps(),
            "recent": self.recent(),
        }
