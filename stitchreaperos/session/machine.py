"""The session machine: phase transitions and the one open app per window.

Godot does not decide whether login succeeded or which apps are running. It
sends intents; this class validates the phase, updates the snapshot, and saves
it through the store.
"""
from __future__ import annotations

from .apps import AppRegistry
from .state import Phase, SessionState, WindowState
from .store import Store

#: Ceiling on simultaneously open windows. A desktop that accepts unbounded
#: windows is a memory attack with a launcher, so exhaustion is a named refusal.
MAX_WINDOWS = 32

VERA_PANEL_GEOMETRY = (80, 42, 620, 650)


class WindowLimitError(ValueError):
    """The desktop already has as many windows as it will accept."""


class SessionMachine:
    def __init__(self, store: Store, apps: AppRegistry, *, max_windows: int = MAX_WINDOWS) -> None:
        self.store = store
        self.apps = apps
        self.max_windows = max(1, int(max_windows))
        self._state = store.load_session()
        self._state.phase = Phase.BOOTING
        for app in ("terminal", "qaz"):
            if app not in self._state.dock:
                self._state.dock.append(app)

    @property
    def state(self) -> SessionState:
        return self._state

    def payload(self) -> dict:
        return self._state.payload()

    def _save(self) -> None:
        self.store.save_session(self._state)

    def boot_complete(self) -> None:
        if self._state.phase is not Phase.BOOTING:
            raise ValueError("boot_complete is only valid while booting")
        self._state.phase = Phase.LOGIN
        self._save()

    def login(self, profile: str = "default") -> None:
        if self._state.phase is not Phase.LOGIN:
            raise ValueError("login is only valid at the login screen")
        configured = self.store.load_profile().name
        if profile != configured:
            raise ValueError("unknown profile")
        self._state.profile = profile
        self._state.phase = Phase.DESKTOP
        available = [
            window for window in self._state.windows if self.apps.has(window.app)
        ]
        if len(available) != len(self._state.windows):
            self._state.windows = available
            self._state.last_app = available[-1].app if available else "terminal"
        for window in available:
            self.apps.open(window.app, window)
        if not available:
            self.launch("terminal")
        self._save()
        self.store.mark_login()

    def launch(self, app: str) -> WindowState:
        if self._state.phase is not Phase.DESKTOP:
            raise ValueError("apps can only launch from the desktop")
        if len(self._state.windows) >= self.max_windows:
            raise WindowLimitError(
                f"the desktop is limited to {self.max_windows} windows")
        used = {window.id for window in self._state.windows}
        number = 1
        while f"win-{number}" in used:
            number += 1
        if app == "vera":
            x, y, w, h = VERA_PANEL_GEOMETRY
            window = WindowState(f"win-{number}", app, x=x, y=y, w=w, h=h).clamped()
        else:
            window = WindowState(f"win-{number}", app).clamped()
        self.apps.open(app, window)
        self._state.windows.append(window)
        self._state.last_app = app
        self._save()
        return window

    def move(self, window_id: str, x: int, y: int) -> None:
        """Save a drag-end position, clamped to the desktop."""
        if self._state.phase is not Phase.DESKTOP:
            raise ValueError("windows can only move from the desktop")
        window = self._state.window(window_id)
        if window is None:
            raise ValueError("unknown window")
        window.x = int(x)
        window.y = int(y)
        clamped = window.clamped()
        window.x = clamped.x
        window.y = clamped.y
        self._save()

    def resize(self, window_id: str, x: int, y: int, w: int, h: int) -> None:
        """Save a resize-end geometry, clamped to the desktop."""
        if self._state.phase is not Phase.DESKTOP:
            raise ValueError("windows can only resize from the desktop")
        window = self._state.window(window_id)
        if window is None:
            raise ValueError("unknown window")
        window.x = int(x)
        window.y = int(y)
        window.w = int(w)
        window.h = int(h)
        clamped = window.clamped()
        window.x = clamped.x
        window.y = clamped.y
        window.w = clamped.w
        window.h = clamped.h
        self._save()

    def close(self, window_id: str) -> dict[str, object] | None:
        if self._state.phase is not Phase.DESKTOP:
            raise ValueError("windows can only close from the desktop")
        window = self._state.window(window_id)
        if window is None:
            raise ValueError("unknown window")
        result = self.apps.close(window_id)
        self._state.windows = [
            item for item in self._state.windows if item.id != window_id
        ]
        if self._state.windows:
            self._state.last_app = self._state.windows[-1].app
        self._save()
        return result

    def logout(self) -> None:
        if self._state.phase is not Phase.DESKTOP:
            raise ValueError("logout is only valid from the desktop")
        self.apps.close_all()
        self._state.phase = Phase.LOGIN
        self._save()

    def shutdown(self) -> None:
        self.apps.close_all()
        self._state.phase = Phase.EXITING
        self._save()
