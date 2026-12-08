"""Session diagnostics: is the endpoint real, and what fixes it.

``session --doctor`` is the answer to "the desktop will not connect". It reads
the same endpoint a client reads, checks the owner, permissions and liveness,
and names one fix per failure. It never starts, restarts or deletes anything.
"""
from __future__ import annotations

import json
import os
import socket
import stat
from dataclasses import dataclass
from pathlib import Path

from .store import Store


@dataclass(frozen=True, slots=True)
class Check:
    state: str  # "ok" | "warn" | "fail"
    label: str
    detail: str = ""
    hint: str = ""


def _pid_alive(pid: int) -> bool:
    if pid <= 0:
        return False
    try:
        os.kill(pid, 0)
    except ProcessLookupError:
        return False
    except PermissionError:
        return True
    except OSError:
        return False
    return True


def diagnose(home: Path | None = None, *, connect: bool = True) -> list[Check]:
    """Every check a client should make before blaming the protocol."""
    store = Store(home)
    checks: list[Check] = []

    if not store.home.exists():
        checks.append(Check(
            "fail", "session home", f"{store.home} is missing",
            "start stitch-session once; it creates the home with mode 700"))
        return checks
    home_mode = stat.S_IMODE(store.home.stat().st_mode)
    checks.append(Check(
        "ok" if home_mode & 0o077 == 0 else "warn",
        "session home", f"{store.home} ({home_mode:04o})",
        "" if home_mode & 0o077 == 0 else f"chmod 700 {store.home}"))

    path = store.endpoint_path
    if not path.exists():
        checks.append(Check(
            "fail", "endpoint", f"{path} is missing",
            "start stitch-session; it writes the endpoint on startup"))
        return checks
    endpoint_mode = stat.S_IMODE(path.stat().st_mode)
    checks.append(Check(
        "ok" if endpoint_mode == 0o600 else "fail",
        "endpoint permissions", f"{endpoint_mode:04o}",
        "" if endpoint_mode == 0o600 else f"chmod 600 {path}"))

    try:
        data = json.loads(path.read_text(encoding="utf-8"))
        port = int(data["port"])
        token = str(data["token"])
        pid = int(data["pid"])
    except (OSError, ValueError, KeyError, TypeError) as exc:
        checks.append(Check(
            "fail", "endpoint contents", f"unreadable: {exc}",
            f"delete {path} and restart stitch-session"))
        return checks
    checks.append(Check("ok", "endpoint", f"127.0.0.1:{port} pid {pid}"))
    if token:
        checks.append(Check("ok", "token", f"{len(token)} characters"))
    else:
        checks.append(Check(
            "fail", "token", "empty",
            f"delete {path} and restart stitch-session"))

    if _pid_alive(pid):
        checks.append(Check("ok", "process", f"pid {pid} is alive"))
    else:
        checks.append(Check(
            "fail", "process", f"pid {pid} is not running",
            f"delete {path} and restart stitch-session"))

    if connect and 0 < port < 65536:
        try:
            with socket.create_connection(("127.0.0.1", port), timeout=0.5):
                pass
        except OSError as exc:
            checks.append(Check(
                "fail", "socket", f"127.0.0.1:{port} refused: {exc.strerror or exc}",
                "start stitch-session, or delete the stale endpoint first"))
        else:
            checks.append(Check(
                "ok", "socket", f"127.0.0.1:{port} accepts connections"))
    return checks


def report_lines(checks: list[Check]) -> list[str]:
    """Plain report; a failure always carries its fix."""
    lines: list[str] = []
    for check in checks:
        marker = {"ok": "ok", "warn": "warn", "fail": "FAIL"}.get(check.state, "?")
        line = f"{marker:<4}  {check.label:<20}  {check.detail}"
        lines.append(line.rstrip())
        if check.hint:
            lines.append(f"      fix: {check.hint}")
    return lines


def failed(checks: list[Check]) -> bool:
    return any(check.state == "fail" for check in checks)
