"""The session snapshot: one phase, one profile, and the windows to restore.

This module is deliberately data-only. ``machine.py`` owns transitions and app
lifecycle; ``store.py`` owns the JSON files. Keeping the wire and disk shape in
one place is what lets the Python service be the authority and Godot a view.
"""
from __future__ import annotations

from dataclasses import dataclass, field, replace
from enum import Enum
from typing import Any

SCHEMA_VERSION = 1
DESKTOP_WIDTH = 1280
DESKTOP_HEIGHT = 720
MIN_WINDOW_WIDTH = 320
MIN_WINDOW_HEIGHT = 200


class Phase(str, Enum):
    BOOTING = "booting"
    LOGIN = "login"
    DESKTOP = "desktop"
    EXITING = "exiting"


@dataclass(slots=True)
class WindowState:
    id: str
    app: str
    x: int = 244
    y: int = 92
    w: int = 960
    h: int = 600
    z: int = 1

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "app": self.app,
            "x": self.x,
            "y": self.y,
            "w": self.w,
            "h": self.h,
            "z": self.z,
        }

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "WindowState":
        if not isinstance(data, dict):
            raise ValueError("window must be an object")
        try:
            window = cls(
                id=str(data["id"]),
                app=str(data["app"]),
                x=int(data.get("x", 244)),
                y=int(data.get("y", 92)),
                w=int(data.get("w", 960)),
                h=int(data.get("h", 600)),
                z=int(data.get("z", 1)),
            )
        except (KeyError, TypeError, ValueError) as exc:
            raise ValueError("invalid window") from exc
        return window

    def clamped(self, desktop_w: int = DESKTOP_WIDTH,
                desktop_h: int = DESKTOP_HEIGHT) -> "WindowState":
        width = max(MIN_WINDOW_WIDTH, min(int(self.w), desktop_w))
        height = max(MIN_WINDOW_HEIGHT, min(int(self.h), desktop_h))
        x = max(0, min(int(self.x), desktop_w - width))
        y = max(0, min(int(self.y), desktop_h - height))
        return replace(self, x=x, y=y, w=width, h=height)


@dataclass(slots=True)
class SessionState:
    phase: Phase = Phase.BOOTING
    profile: str = "default"
    windows: list[WindowState] = field(default_factory=list)
    dock: list[str] = field(default_factory=lambda: ["terminal", "qaz"])
    last_app: str = "terminal"

    def to_dict(self) -> dict[str, Any]:
        return {
            "schema": SCHEMA_VERSION,
            **self.payload(),
        }

    def payload(self) -> dict[str, Any]:
        """The state object Godot receives; no storage-only schema field."""
        return {
            "phase": self.phase.value,
            "profile": self.profile,
            "windows": [window.to_dict() for window in self.windows],
            "dock": list(self.dock),
            "last_app": self.last_app,
        }

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "SessionState":
        if not isinstance(data, dict):
            raise ValueError("session must be an object")
        if data.get("schema") != SCHEMA_VERSION:
            raise ValueError("unsupported schema")
        raw_windows = data.get("windows", [])
        if not isinstance(raw_windows, list):
            raise ValueError("windows must be a list")
        try:
            phase = Phase(str(data.get("phase", Phase.BOOTING.value)))
        except ValueError as exc:
            raise ValueError("unknown phase") from exc
        windows = [WindowState.from_dict(window) for window in raw_windows]
        dock = data.get("dock", ["terminal", "qaz"])
        if not isinstance(dock, list):
            raise ValueError("dock must be a list")
        return cls(
            phase=phase,
            profile=str(data.get("profile", "default")),
            windows=windows,
            dock=[str(item) for item in dock],
            last_app=str(data.get("last_app", "terminal")),
        )

    def window(self, window_id: str) -> WindowState | None:
        for window in self.windows:
            if window.id == window_id:
                return window
        return None
