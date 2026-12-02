#!/usr/bin/env python3
"""One-command health report for a StitchReaperOS payload.

Covers the host service, the QAZ catalog, Vera, QAZ Academy, StitchRIP and the
payload versions. It runs the real host ``--check`` path, so a healthy result
means the staged payload can answer its own state request without a browser.

    stitchreaperos status                 # installed payload
    stitchreaperos status --json          # machine-readable report
    python3 scripts/status.py --root ...  # staged payload

Both outputs are derived from the same ``checks()`` rows, so they cannot
disagree. Exit 0 only when every check passes. No network, root or display is
required.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

DEFAULT_ROOT = Path("/opt/stitchreaperos")
VERSION_RE = re.compile(r'^__version__\s*=\s*["\']([^"\']+)["\']', re.MULTILINE)


@dataclass(frozen=True)
class Check:
    name: str
    ok: bool
    detail: str
    version: str | None = None


TOOL_ROLES = {
    "payload": "payload",
    "host": "session",
    "catalog": "content",
    "vera": "app",
    "qaz": "app",
    "stitchrip": "terminal",
}


def _text(path: Path) -> str | None:
    try:
        return path.read_text(encoding="utf-8").strip()
    except OSError:
        return None


def _json(path: Path) -> dict | None:
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return None
    return data if isinstance(data, dict) else None


def _host_state(root: Path) -> tuple[dict | None, str]:
    host = root / "desktop" / "host.py"
    if not host.is_file():
        return None, "desktop/host.py missing"
    env = os.environ.copy()
    env["PYTHONPATH"] = str(root)
    try:
        result = subprocess.run(
            [sys.executable, str(host), "--check"],
            cwd=root,
            env=env,
            capture_output=True,
            text=True,
            timeout=30,
        )
    except (OSError, subprocess.TimeoutExpired) as error:
        return None, f"host check could not run: {error}"
    if result.returncode != 0:
        detail = (result.stderr or result.stdout).strip().splitlines()
        return None, f"host check exited {result.returncode}: {detail[-1] if detail else 'no output'}"
    try:
        state = json.loads(result.stdout)
    except json.JSONDecodeError:
        return None, "host check returned invalid JSON"
    return (state, "ok") if isinstance(state, dict) else (None, "host check returned no object")


def _payload(root: Path) -> Check:
    version = _text(root / "LINUX_VERSION")
    migration = _json(root / "MIGRATION.json")
    if not version:
        return Check("payload", False, "LINUX_VERSION missing")
    if not migration:
        return Check("payload", False, "MIGRATION.json missing or invalid", version)
    entries = migration.get("entries")
    if migration.get("schema") != 1 or not isinstance(entries, list) or not entries:
        return Check("payload", False, "MIGRATION.json has no schema-1 entries", version)
    if migration.get("version") != version:
        return Check(
            "payload",
            False,
            f"OS {version} but migration version {migration.get('version')!r}",
            version,
        )
    missing = []
    for entry in entries:
        target = entry.get("target") if isinstance(entry, dict) else None
        if not isinstance(target, str) or not target or not (root / target).exists():
            missing.append(str(target))
    if missing:
        return Check(
            "payload",
            False,
            "missing targets: " + ", ".join(missing),
            version,
        )
    return Check(
        "payload",
        True,
        f"OS {version}; {len(entries)} payload entries",
        version,
    )


def _catalog(root: Path, state: dict | None) -> Check:
    academy = _json(root / "qaz_academy" / "data" / "academy.json")
    site = root / "qaz_academy" / "site" / "index.html"
    if not academy:
        return Check("catalog", False, "qaz_academy/data/academy.json missing or invalid")
    if not site.is_file():
        return Check("catalog", False, "qaz_academy/site/index.html missing")
    tracks = academy.get("tracks")
    if not isinstance(tracks, list):
        return Check("catalog", False, "academy.json has no tracks")
    modules = [module for track in tracks for module in track.get("modules", [])]
    lessons = [lesson for module in modules for lesson in module.get("lessons", [])]
    if not tracks or not modules or not lessons:
        return Check("catalog", False, "academy.json is missing tracks, modules or lessons")
    catalog_version = academy.get("version")
    version = str(catalog_version) if catalog_version else None
    if state is not None:
        served = state.get("catalog", {})
        if not served.get("available"):
            return Check(
                "catalog", False, "host reports the catalog unavailable", version
            )
        actual = (served.get("tracks"), served.get("modules"), served.get("lessons"))
        expected = (len(tracks), len(modules), len(lessons))
        if actual != expected:
            return Check(
                "catalog", False, f"host sees {actual}, files contain {expected}", version
            )
    return Check(
        "catalog",
        True,
        f"{len(tracks)} tracks, {len(modules)} modules, {len(lessons)} lessons; "
        f"catalog {catalog_version}",
        version,
    )


def _versioned(
    name: str,
    root: Path,
    package: str,
    entry: str,
    state: dict | None,
) -> Check:
    version = _text(root / package / "VERSION")
    if not version:
        return Check(name, False, f"{package}/VERSION missing")
    if not (root / package / entry).is_file():
        return Check(name, False, f"{package}/{entry} missing", version)
    if state is not None:
        declared = state.get("packages", {}).get(package)
        if declared != version:
            return Check(
                name, False, f"files {version}, host reports {declared!r}", version
            )
    return Check(name, True, version, version)


def _stitchrip(root: Path) -> Check:
    init = root / "stitchreaperos" / "__init__.py"
    text = _text(init)
    if text is None:
        return Check("stitchrip", False, "stitchreaperos/__init__.py missing")
    match = VERSION_RE.search(text)
    if not match:
        return Check("stitchrip", False, "stitchreaperos/__init__.py has no __version__")
    version = match.group(1)
    if not (root / "stitchreaperos" / "terminal" / "__main__.py").is_file():
        return Check(
            "stitchrip", False, "stitchreaperos/terminal/__main__.py missing", version
        )
    return Check("stitchrip", True, version, version)


def _default_root() -> Path:
    beside_script = Path(__file__).resolve().parent
    if (beside_script / "desktop" / "host.py").is_file():
        return beside_script
    return DEFAULT_ROOT


def checks(root: Path) -> list[Check]:
    state, host_detail = _host_state(root)
    host_version = None
    if state is not None:
        app = state.get("app", {})
        host_version = app.get("desktop_version") or None
        host_detail = (
            f"{app.get('name', 'host')} "
            f"{app.get('desktop_version', '')}; "
            f"python {state.get('host', {}).get('python', 'unknown')}"
        )
    return [
        _payload(root),
        Check("host", state is not None, host_detail, host_version),
        _catalog(root, state),
        _versioned("vera", root, "vera_bishop", "leaves/stitchrip.py", state),
        _versioned("qaz", root, "qaz_academy", "__init__.py", state),
        _stitchrip(root),
    ]


def report(root: Path, rows: list[Check]) -> dict:
    """Build the stable JSON document shared with the human output."""
    healthy = all(row.ok for row in rows)
    return {
        "schema": 1,
        "command": "status",
        "root": str(root),
        "healthy": healthy,
        "summary": {
            "total": len(rows),
            "ok": sum(1 for row in rows if row.ok),
            "failed": sum(1 for row in rows if not row.ok),
        },
        "checks": [
            {
                "name": row.name,
                "ok": row.ok,
                "detail": row.detail,
                "version": row.version,
            }
            for row in rows
        ],
        "tools": [
            {
                "name": row.name,
                "role": TOOL_ROLES.get(row.name, "component"),
                "version": row.version,
                "ok": row.ok,
            }
            for row in rows
        ],
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Report StitchReaperOS payload health.")
    parser.add_argument("command", nargs="?", default="status", choices=("status",))
    parser.add_argument("--root", type=Path, default=None, help="payload root")
    parser.add_argument(
        "--json",
        action="store_true",
        help="emit the machine-readable report instead of the human summary",
    )
    args = parser.parse_args(argv)
    root = (args.root or _default_root()).resolve()

    rows = checks(root)
    healthy = all(row.ok for row in rows)
    if args.json:
        print(json.dumps(report(root, rows), indent=2))
        return 0 if healthy else 1

    print(f"StitchReaperOS status — {root}")
    for row in rows:
        print(f"  {row.name:<9} {'ok' if row.ok else 'FAIL':<4} {row.detail}")
    print(f"status: {'healthy' if healthy else 'unhealthy'}")
    return 0 if healthy else 1


if __name__ == "__main__":
    raise SystemExit(main())
