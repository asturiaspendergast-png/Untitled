"""QAZ Academy as an inside app of QAZ Store.

The app reads the real ``qaz_academy`` package in place. It adds no second
curriculum and no copied lesson body.
"""
from __future__ import annotations

import importlib
from typing import Any

from .paths import Workspace, expose_sources, source_version


class AcademyAppError(RuntimeError):
    """The academy catalog could not answer."""


class AcademyApp:
    """Thin adapter over the real ``qaz_academy`` package."""

    def __init__(self, workspace: Workspace) -> None:
        self.workspace = workspace
        expose_sources(workspace)
        self._module: Any = None
        self._academy: Any = None

    def module(self) -> Any:
        if self._module is None:
            try:
                self._module = importlib.import_module("qaz_academy")
            except Exception as error:
                raise AcademyAppError(f"cannot import qaz_academy: {error}") from error
        return self._module

    def academy(self) -> Any:
        if self._academy is None:
            try:
                self._academy = self.module().load_catalog()
            except Exception as error:
                raise AcademyAppError(f"cannot load the academy catalog: {error}") from error
        return self._academy

    def summary(self) -> dict[str, Any]:
        academy = self.academy()
        version = getattr(academy, "version", None) or source_version(self.workspace.academy_root / "qaz_academy")
        tracks = []
        for track in academy.tracks:
            tracks.append(
                {
                    "id": track.id,
                    "title": track.title,
                    "modules": len(track.modules),
                    "lessons": len(list(track.lessons())),
                }
            )
        return {
            "title": getattr(academy, "title", "QAZ Academy"),
            "version": version or "unknown",
            "released": getattr(academy, "released", None),
            "stats": academy.stats(),
            "tracks": tracks,
        }

    def tracks(self) -> list[dict[str, Any]]:
        return self.summary()["tracks"]

    def search(
        self,
        query: str,
        track: str | None = None,
        level: str | None = None,
        top: int = 5,
    ) -> list[dict[str, Any]]:
        text = (query or "").strip()
        if not text:
            raise AcademyAppError("give a search query")
        try:
            limit = max(1, min(int(top), 25))
        except (TypeError, ValueError) as error:
            raise AcademyAppError("top must be a number from 1 to 25") from error
        try:
            results = self.academy().search(text, track=(track or None), level=(level or None))
        except Exception as error:
            raise AcademyAppError(f"academy search failed: {error}") from error
        return list(results)[:limit]

    def lesson(self, lesson_id: str) -> dict[str, Any]:
        key = (lesson_id or "").strip().upper()
        if not key:
            raise AcademyAppError("give a lesson id")
        academy = self.academy()
        lessons = academy.lesson_map()
        lesson = lessons.get(key)
        if lesson is None:
            raise AcademyAppError(f"unknown lesson id {lesson_id!r}")
        try:
            track_title = academy.track_for(key).title
        except Exception:
            track_title = None
        try:
            module_title = academy.module_for(key).title
        except Exception:
            module_title = None
        try:
            prerequisites = academy.prerequisites(key)
        except Exception:
            prerequisites = []
        data = lesson.to_dict()
        data["track_title"] = track_title
        data["module_title"] = module_title
        data["prerequisites"] = prerequisites
        return data
