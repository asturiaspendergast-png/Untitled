#!/usr/bin/env python3
"""Diagnose a StitchReaperOS payload and name the fix.

``status`` answers “is it healthy?”. ``doctor`` answers “what is broken, and
what do I run next?”. It runs the same payload checks as ``status`` plus a
config check for the migration manifest, then prints one concrete fix per
failure. No network, root or display is required.

    stitchreaperos doctor                 # installed payload
    python3 scripts/doctor.py --root ...  # staged payload

Exit 0 only when every check passes.
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path, PurePosixPath

sys.path.insert(0, str(Path(__file__).resolve().parent))

import status  # noqa: E402

REINSTALL = (
    "reinstall the payload: sudo apt install --reinstall "
    "./stitchreaperos-linux_<version>_all.deb"
)


def _config(root: Path) -> status.Check:
    """Check manifest shape, not the path this copy happens to run from.

    A staged payload is exercised from ``build/<edition>/.../opt/stitchreaperos``
    while its manifest correctly declares the installed ``/opt/stitchreaperos``.
    Only an invalid declaration is a fault.
    """
    migration = status._json(root / "MIGRATION.json")
    if not migration:
        return status.Check("config", False, "MIGRATION.json missing or invalid")
    if migration.get("schema") != 1:
        return status.Check(
            "config", False, f"MIGRATION.json schema {migration.get('schema')!r}, expected 1"
        )
    declared = migration.get("payload_root")
    if not isinstance(declared, str) or not declared:
        return status.Check("config", False, "MIGRATION.json has no payload_root")
    path = PurePosixPath(declared)
    if not path.is_absolute() or path.as_posix() != declared or ".." in path.parts:
        return status.Check(
            "config", False, f"payload_root {declared!r} is not an absolute, normalised path"
        )
    targets = []
    for entry in migration.get("entries", []):
        target = entry.get("target") if isinstance(entry, dict) else None
        if not isinstance(target, str) or not target:
            return status.Check("config", False, "MIGRATION.json entry has no target")
        if PurePosixPath(target).is_absolute() or ".." in PurePosixPath(target).parts:
            return status.Check(
                "config", False, f"target {target!r} escapes or is absolute"
            )
        targets.append(target)
    duplicates = sorted({target for target in targets if targets.count(target) > 1})
    if duplicates:
        return status.Check(
            "config",
            False,
            "duplicate payload targets: " + ", ".join(duplicates),
        )
    return status.Check(
        "config", True, f"payload_root {declared}; {len(targets)} unique targets"
    )


def _fix(row: status.Check) -> tuple[str, str]:
    """Return a one-line cause and the next command for one failed check."""
    detail = row.detail.lower()
    if row.name == "config":
        return (
            "the migration manifest is malformed or repeats a target",
            "re-stage the payload or reinstall it; MIGRATION.json is generated, not hand-edited",
        )
    if row.name == "payload":
        return ("the payload files are incomplete or version-mismatched", REINSTALL)
    if row.name == "host":
        if "missing" in detail or "could not run" in detail:
            return ("the local host files are missing or unreadable", REINSTALL)
        return (
            "the local host is stopped or failing its own state check",
            "systemctl --user start stitchreaperos-host.service; "
            "journalctl --user -u stitchreaperos-host.service -n 40",
        )
    if row.name == "catalog":
        if "missing or invalid" in detail or "no tracks" in detail:
            return ("the QAZ catalog is missing or unreadable", REINSTALL)
        return (
            "the host and the catalog files disagree",
            "systemctl --user restart stitchreaperos-host.service; "
            "then re-run stitchreaperos doctor",
        )
    return (
        "this payload component is missing or invalid",
        REINSTALL,
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Diagnose a StitchReaperOS payload.")
    parser.add_argument("command", nargs="?", default="doctor", choices=("doctor",))
    parser.add_argument("--root", type=Path, default=None, help="payload root")
    args = parser.parse_args(argv)
    root = (args.root or status._default_root()).resolve()

    print(f"StitchReaperOS doctor — {root}")
    rows = [*status.checks(root), _config(root)]
    for row in rows:
        print(f"  {row.name:<9} {'ok' if row.ok else 'FAIL':<4} {row.detail}")

    failures = [row for row in rows if not row.ok]
    if not failures:
        print("diagnosis: no fault found")
        print("next: stitchreaperos status")
        return 0

    print("diagnosis:")
    for row in failures:
        cause, fix = _fix(row)
        print(f"  {row.name:<9} {cause}")
        print(f"  {'':<9} fix: {fix}")
    print(
        f"next: {len(failures)} failure{'s' if len(failures) != 1 else ''} — "
        "apply the fixes in listed order, then re-run `stitchreaperos doctor`."
    )
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
