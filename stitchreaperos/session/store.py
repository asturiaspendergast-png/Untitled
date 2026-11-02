"""Owner-only profile and session storage.

The store is intentionally boring: one JSON file per concern, atomic replacement,
and a quarantine path for corrupt input. Atomicity matters because a crash during
logout must not leave a half-written window list that the next login trusts.
"""
from __future__ import annotations

import json
import os
import time
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

from .state import Phase, SessionState


def _now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


@dataclass(slots=True)
class Profile:
    name: str = "default"
    created_at: str = ""
    last_login: str | None = None

    def to_dict(self) -> dict[str, Any]:
        return {
            "name": self.name,
            "created_at": self.created_at,
            "last_login": self.last_login,
        }

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Profile":
        if not isinstance(data, dict):
            raise ValueError("profile must be an object")
        return cls(
            name=str(data.get("name", "default")),
            created_at=str(data.get("created_at", "")),
            last_login=str(data["last_login"]) if data.get("last_login") is not None else None,
        )


class Store:
    """Read and write ``profile.json`` and ``session.json`` under one home."""

    def __init__(self, home: Path | None = None) -> None:
        if home is None:
            home = Path(os.environ.get("STITCHREAPEROS_HOME", "~/.stitchreaperos"))
        self.home = Path(home).expanduser()

    @property
    def profile_path(self) -> Path:
        return self.home / "profile.json"

    @property
    def session_path(self) -> Path:
        return self.home / "session.json"

    @property
    def endpoint_path(self) -> Path:
        return self.home / "session.endpoint"

    def ensure(self) -> None:
        self.home.mkdir(mode=0o700, parents=True, exist_ok=True)
        try:
            self.home.chmod(0o700)
        except OSError:
            pass

    def _quarantine(self, path: Path) -> None:
        stamp = int(time.time())
        target = path.with_name(f"{path.name}.corrupt-{stamp}")
        counter = 1
        while target.exists():
            target = path.with_name(f"{path.name}.corrupt-{stamp}-{counter}")
            counter += 1
        try:
            path.replace(target)
        except OSError:
            pass

    def _load(self, path: Path) -> dict[str, Any] | None:
        if not path.exists():
            return None
        try:
            value = json.loads(path.read_text(encoding="utf-8"))
            if not isinstance(value, dict):
                raise ValueError("not an object")
            return value
        except (OSError, UnicodeDecodeError, json.JSONDecodeError, ValueError):
            self._quarantine(path)
            return None

    def _write(self, path: Path, value: dict[str, Any]) -> None:
        self.ensure()
        temp = path.with_name(path.name + ".tmp")
        try:
            temp.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")
            os.replace(temp, path)
            path.chmod(0o600)
        finally:
            if temp.exists():
                try:
                    temp.unlink()
                except OSError:
                    pass

    def load_profile(self) -> Profile:
        data = self._load(self.profile_path)
        if data is None:
            return Profile(created_at=_now())
        try:
            return Profile.from_dict(data)
        except ValueError:
            self._quarantine(self.profile_path)
            return Profile(created_at=_now())

    def save_profile(self, profile: Profile) -> None:
        if not profile.created_at:
            profile = Profile(profile.name, _now(), profile.last_login)
        self._write(self.profile_path, profile.to_dict())

    def load_session(self) -> SessionState:
        data = self._load(self.session_path)
        if data is None:
            return SessionState()
        try:
            return SessionState.from_dict(data)
        except ValueError:
            self._quarantine(self.session_path)
            return SessionState(phase=Phase.BOOTING)

    def save_session(self, state: SessionState) -> None:
        self._write(self.session_path, state.to_dict())

    def mark_login(self) -> None:
        profile = self.load_profile()
        if not profile.created_at:
            profile.created_at = _now()
        profile.last_login = _now()
        self.save_profile(profile)
