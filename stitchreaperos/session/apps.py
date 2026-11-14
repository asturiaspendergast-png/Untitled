"""Application registry and window-scoped app lifecycle."""
from __future__ import annotations

from dataclasses import dataclass
from typing import Callable, Protocol

from .state import WindowState


class App(Protocol):
    def close(self) -> None:
        ...


@dataclass(frozen=True, slots=True)
class AppSpec:
    id: str
    title: str
    factory: Callable[[WindowState], App]


class AppRegistry:
    """Register app factories and own every open app by window id."""

    def __init__(self) -> None:
        self._specs: dict[str, AppSpec] = {}
        self._open: dict[str, App] = {}

    def register(self, spec: AppSpec) -> None:
        if spec.id in self._specs:
            raise ValueError(f"app already registered: {spec.id}")
        self._specs[spec.id] = spec

    def has(self, app_id: str) -> bool:
        return app_id in self._specs

    def open(self, app_id: str, window: WindowState) -> App:
        existing = self._open.get(window.id)
        if existing is not None:
            return existing
        spec = self._specs[app_id]
        app = spec.factory(window)
        self._open[window.id] = app
        return app

    def close(self, window_id: str) -> None:
        app = self._open.pop(window_id, None)
        if app is not None:
            app.close()

    def close_all(self) -> None:
        for window_id in list(self._open):
            self.close(window_id)

    def get(self, window_id: str) -> App | None:
        return self._open.get(window_id)

    def running(self) -> list[str]:
        return list(self._open)
