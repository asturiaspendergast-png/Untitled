#!/usr/bin/env python3
"""Print the current evidence level for every Linux phase.

Read-only. A level is derived from an artifact, never from an assertion:

* L0 is E1 when the recipe, docs and test suite are present;
* L1 is E2 only when an ISO exists in ``dist/``;
* L2 is E3 only when ``build/smoke/smoke.json`` records a live boot;
* L3 is E3 only when it records an install and a first boot;
* L4 is E4 only when ``applications/evidence/`` holds a dated bundle with
  ``session.md`` and the ten screenshots — presence, not a promoted run;
* L6 is E2 only when a payload ``.deb`` exists.

Everything else is E0 until its own artifact is recorded. The command always
exits 0: it reports the level, it does not promote it.

    python3 scripts/evidence.py
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass
from pathlib import Path

from session_evidence import FIRMWARE, ITEMS, MIN_SCREENSHOT_BYTES, PNG_MAGIC

LINUX = Path(__file__).resolve().parents[1]
EDITIONS = ("gnome", "plasma", "hyprland")
E4_BUNDLE = re.compile(
    rf"^\d{{4}}-\d{{2}}-\d{{2}}-({'|'.join(EDITIONS)})"
    rf"-({'|'.join(FIRMWARE)})-e4$"
)


@dataclass(frozen=True)
class Phase:
    name: str
    scope: str
    level: str
    basis: str


def _version(root: Path) -> str:
    try:
        return (root / "VERSION").read_text(encoding="utf-8").strip()
    except OSError:
        return "unknown"


def _host_state() -> str:
    try:
        sys.path.insert(0, str(Path(__file__).resolve().parent))
        from build import missing_prerequisites  # noqa: PLC0415 - local sibling

        missing = missing_prerequisites()
    except Exception:  # noqa: BLE001 - a report must not fail on host probing
        return "unknown"
    return "ready" if not missing else "blocked: " + ", ".join(missing)


def _build_notes(root: Path) -> list[Path]:
    directory = root / "docs" / "builds"
    if not directory.is_dir():
        return []
    return sorted(path for path in directory.glob("*.md") if path.name != "README.md")


def _iso_state(root: Path, version: str) -> tuple[int, int, int]:
    images = checksums = 0
    for edition in EDITIONS:
        image = root / "dist" / f"stitchreaperos-linux-{edition}-{version}-amd64.iso"
        if image.is_file():
            images += 1
        if image.with_suffix(image.suffix + ".sha256").is_file():
            checksums += 1
    return images, checksums, len(_build_notes(root))


def _phase_ok(cell: dict, phase: str) -> bool:
    phases = cell.get("phases")
    if not isinstance(phases, dict):
        return False
    entry = phases.get(phase)
    return isinstance(entry, dict) and entry.get("status") == "ok"


def _read_smoke(path: Path) -> tuple[str, list[dict]] | None:
    if not path.is_file():
        return None
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return "unreadable", []
    cells = data.get("cells")
    if not isinstance(cells, list):
        return "unreadable", []
    return "ok", [cell for cell in cells if isinstance(cell, dict)]


def _matrix(cells: list[dict]) -> dict[tuple[str, str], dict]:
    """One cell per expected edition/firmware pair; duplicates cannot pad a gate."""
    expected = {(edition, firmware) for edition in EDITIONS for firmware in ("bios", "uefi")}
    found: dict[tuple[str, str], dict] = {}
    for cell in cells:
        key = (cell.get("edition"), cell.get("firmware"))
        if key in expected:
            found[key] = cell
    return found


def _l0(root: Path) -> Phase:
    required = (
        "README.md",
        "TODO.md",
        "VERSION",
        "requirements-browser.txt",
        "docs/builds/README.md",
        "tests/test_linux_tree.py",
    )
    missing = [name for name in required if not (root / name).exists()]
    if missing:
        return Phase("L0", "Truth and freeze", "E0", "missing: " + ", ".join(missing))
    return Phase(
        "L0",
        "Truth and freeze",
        "E1",
        "recipe, docs and test suite present",
    )


def _l1(root: Path, version: str) -> Phase:
    images, checksums, notes = _iso_state(root, version)
    host = _host_state()
    basis = f"{images}/3 ISOs, {checksums}/3 checksums, {notes} build note(s); host {host}"
    if not images:
        return Phase("L1", "Build host and first ISO", "E0", basis)
    if images == 3 and checksums == 3 and notes:
        return Phase("L1", "Build host and first ISO", "E2", basis + "; G-L1 met")
    return Phase("L1", "Build host and first ISO", "E2", basis)


def _l2(smoke: Path) -> Phase:
    observed = _read_smoke(smoke)
    if observed is None:
        return Phase("L2", "Boot matrix", "E0", f"{smoke} absent; no boot artifact")
    state, cells = observed
    if state != "ok":
        return Phase("L2", "Boot matrix", "E0", f"{smoke} unreadable")
    matrix = _matrix(cells)
    live = sum(_phase_ok(cell, "live") for cell in matrix.values())
    basis = f"{live}/6 expected live cells ok"
    if live == 6:
        basis += "; G-L2 met"
    return Phase("L2", "Boot matrix", "E3" if live else "E0", basis)


def _l3(smoke: Path) -> Phase:
    observed = _read_smoke(smoke)
    if observed is None:
        return Phase("L3", "Offline install and first boot", "E0", f"{smoke} absent")
    state, cells = observed
    if state != "ok":
        return Phase("L3", "Offline install and first boot", "E0", f"{smoke} unreadable")
    matrix = _matrix(cells)
    install = sum(_phase_ok(cell, "install") for cell in matrix.values())
    firstboot = sum(_phase_ok(cell, "firstboot") for cell in matrix.values())
    basis = f"{install}/6 installs, {firstboot}/6 first boots ok"
    if install == 6 and firstboot == 6:
        basis += "; G-L3 met"
    level = "E3" if install and firstboot else "E0"
    return Phase("L3", "Offline install and first boot", level, basis)


def _bundle_problems(bundle: Path) -> list[str]:
    """Name the artifacts a session bundle is missing or not a screenshot."""
    problems: list[str] = []
    notes = bundle / "session.md"
    if not notes.is_file() or not notes.stat().st_size:
        problems.append("session.md")
    for _item, name in ITEMS:
        path = bundle / name
        try:
            data = path.read_bytes()
        except OSError:
            problems.append(name)
            continue
        if not data.startswith(PNG_MAGIC) or len(data) < MIN_SCREENSHOT_BYTES:
            problems.append(name)
    return problems


def _e4_bundles(root: Path) -> list[Path]:
    directory = root.parent / "applications" / "evidence"
    try:
        entries = list(directory.iterdir())
    except OSError:
        return []
    return sorted(
        path
        for path in entries
        if path.is_dir() and E4_BUNDLE.fullmatch(path.name)
    )


def _l4(root: Path) -> Phase:
    candidates = _e4_bundles(root)
    complete = [path for path in candidates if not _bundle_problems(path)]
    if not complete:
        basis = (
            f"{len(candidates)} dated E4 bundle(s) under applications/evidence, "
            "none complete"
        )
        return Phase("L4", "Session and payload proof", "E0", basis)
    newest = complete[-1]
    basis = (
        f"{newest.name}: session.md + {len(ITEMS)}/{len(ITEMS)} screenshots; "
        "artifact presence only"
    )
    return Phase("L4", "Session and payload proof", "E4", basis)


def phases(root: Path, smoke: Path) -> list[Phase]:
    version = _version(root)
    debs = sorted((root / "dist").glob("*.deb")) if (root / "dist").is_dir() else []
    return [
        _l0(root),
        _l1(root, version),
        _l2(smoke),
        _l3(smoke),
        _l4(root),
        Phase("L5", "Branding and session quality", "E0", "manual screenshots not recorded"),
        Phase(
            "L6",
            "Payload packaging and maintenance",
            "E2" if debs else "E0",
            f"{len(debs)} payload .deb(s)" if debs else "no payload .deb built",
        ),
        Phase("L7", "Hardware, security, accessibility", "E0", "named hardware matrix absent"),
        Phase("L8", "Release 0.1.0", "E0", "no signed release or rebuild record"),
        Phase("L9", "Post-release and base upgrade", "E0", "maintenance window not started"),
    ]


def render(rows: list[Phase], root: Path, smoke: Path) -> str:
    lines = [
        "StitchReaperOS Linux — evidence levels",
        "Read-only: each level is derived from an artifact; a missing artifact is E0.",
        f"Version {_version(root)} · smoke {smoke}",
        "",
        f"{'Phase':<6} {'Scope':<36} {'Level':<6} Basis",
    ]
    for row in rows:
        lines.append(f"{row.name:<6} {row.scope:<36} {row.level:<6} {row.basis}")
    lines += [
        "",
        "Next gate: G-L1 — three ISOs and checksums on a Debian 13.8 amd64 root host.",
        "No claim above the level shown here is supported by this report.",
    ]
    return "\n".join(lines)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--root", type=Path, default=LINUX, help="Linux track root")
    parser.add_argument(
        "--smoke",
        type=Path,
        default=None,
        help="smoke.json path (default: <root>/build/smoke/smoke.json)",
    )
    args = parser.parse_args(argv)
    root = args.root.resolve()
    smoke = (args.smoke or root / "build" / "smoke" / "smoke.json").resolve()
    print(render(phases(root, smoke), root, smoke))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
