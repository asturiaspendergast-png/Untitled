#!/usr/bin/env python3
"""Check the StitchReaper launcher contract on a staged applications tree.

Every shipped launcher must carry a stable ``X-StitchReaper-Id``. The nine
primary surfaces must be present exactly once, and no two launchers may share an
id. The same contract is asserted by ``tests/test_launcher_contract.py``.

    make launcher-contract
    python3 scripts/launcher_contract.py --applications <dir>

Exit 0 only when the contract holds. No root, display or network is required.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
PRIMARY_IDS = (
    "shell",
    "terminal",
    "gem",
    "academy",
    "vera",
    "files",
    "notes",
    "settings",
    "browser",
)
ID_RE = re.compile(r"^[a-z][a-z0-9-]*$")
REQUIRED_KEYS = ("Type", "Name", "Exec", "Categories", "X-StitchReaper-Id")


def parse_entry(path: Path) -> dict[str, str]:
    fields: dict[str, str] = {}
    in_entry = False
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line == "[Desktop Entry]":
            in_entry = True
            continue
        if not in_entry or not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        fields[key] = value
    return fields


def check(
    directory: Path, *, require_primary: bool = True
) -> tuple[list[str], list[tuple[str, str, str]]]:
    errors: list[str] = []
    rows: list[tuple[str, str, str]] = []
    seen: dict[str, str] = {}
    paths = sorted(Path(directory).glob("*.desktop"))
    if not paths:
        return [f"no desktop entries under {directory}"], rows
    for path in paths:
        fields = parse_entry(path)
        missing = [key for key in REQUIRED_KEYS if not fields.get(key)]
        if missing:
            errors.append(f"{path.name}: missing {', '.join(missing)}")
            continue
        surface = fields["X-StitchReaper-Id"]
        if not ID_RE.match(surface):
            errors.append(f"{path.name}: invalid X-StitchReaper-Id {surface!r}")
        if surface in seen:
            errors.append(
                f"{path.name}: duplicate X-StitchReaper-Id {surface!r} (also {seen[surface]})"
            )
        seen[surface] = path.name
        rows.append((surface, path.name, fields["Name"]))
    if require_primary:
        missing = [surface for surface in PRIMARY_IDS if surface not in seen]
        if missing:
            errors.append("missing primary surfaces: " + ", ".join(missing))
    return errors, sorted(rows)


def default_applications() -> Path:
    return (
        LINUX
        / "build"
        / "gnome"
        / "config"
        / "includes.chroot"
        / "usr"
        / "share"
        / "applications"
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check the StitchReaper launcher contract.")
    parser.add_argument(
        "--applications",
        type=Path,
        default=default_applications(),
        help="staged usr/share/applications directory",
    )
    parser.add_argument(
        "--no-require-primary",
        action="store_true",
        help="check keys and uniqueness only (source subsets)",
    )
    args = parser.parse_args(argv)

    errors, rows = check(args.applications, require_primary=not args.no_require_primary)
    for surface, name, label in rows:
        print(f"  {surface:<16} {name:<40} {label}")
    if errors:
        for error in errors:
            print(f"launcher contract: {error}", file=sys.stderr)
        print(f"launcher contract: {len(errors)} error(s)", file=sys.stderr)
        return 1
    primary = 0 if args.no_require_primary else len(PRIMARY_IDS)
    print(f"launcher contract: ok ({len(rows)} launchers, {primary} primary surfaces)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
