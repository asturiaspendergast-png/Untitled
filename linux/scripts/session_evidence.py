#!/usr/bin/env python3
"""Validate a G-L4 / minimal-E4 session evidence bundle against V01.15.

Read-only. The bundle is the folder the §10.5 session procedure writes:
``session.md`` plus ten screenshots one per OS-L-037 to OS-L-046 row. This
command checks presence and shape only:

* the seven required ``session.md`` fields are present, non-blank and shaped
  as the contract says (40-hex commit, ISO date, edition/firmware enums, a
  QEMU command that boots ``disk.raw`` with ``-nic none``);
* the bundle field equals the directory name;
* all ten rows are present once, record ``pass`` and carry an observation;
* the ten screenshots exist under their exact names, start with the PNG
  signature and are at least 1,024 bytes;
* no unexpected or case-misnamed ``.png`` file is present.

It cannot tell whether a screenshot shows a desktop, whether the NIC was
really absent or whether the named host exists. It fails closed: a missing
field, row or file is an error naming the field, item or filename.

    python3 scripts/session_evidence.py --bundle ../applications/evidence/<date>-gnome-uefi-e4
    make session-evidence SESSION_BUNDLE=../applications/evidence/<date>-gnome-uefi-e4

Exit 0 only for a complete, well-shaped bundle; 1 for any defect; 2 for a
usage error. No Debian host, VM, display or network is required.
"""

from __future__ import annotations

import argparse
import re
import sys
from datetime import date
from pathlib import Path

ITEMS: tuple[tuple[str, str], ...] = (
    ("OS-L-037", "01-desktop.png"),
    ("OS-L-038", "02-shell.png"),
    ("OS-L-039", "03-gem.png"),
    ("OS-L-040", "04-qaz.png"),
    ("OS-L-041", "05-stitchrip.png"),
    ("OS-L-042", "06-vera.png"),
    ("OS-L-043", "07-files-notes-settings-browser.png"),
    ("OS-L-044", "08-offline.png"),
    ("OS-L-045", "09-journal.png"),
    ("OS-L-046", "10-ss.png"),
)

FIELDS = ("bundle", "host", "commit", "date", "edition", "firmware", "qemu")
EDITIONS = ("gnome", "plasma", "hyprland")
FIRMWARE = ("bios", "uefi")
PNG_MAGIC = b"\x89PNG\r\n\x1a\n"
MIN_SCREENSHOT_BYTES = 1024
COMMIT_RE = re.compile(r"[0-9a-f]{40}")
FIELD_RE = re.compile(r"^- ([a-z][a-z-]*):\s*(.*)$")
ITEM_RE = re.compile(r"^- (OS-L-\d{3}):\s*(pass|fail)\s*\|\s*(.*)$")
STUB_HOSTS = {"unknown", "tbd", "n/a", "-"}


def parse_notes(path: Path, errors: list[str]) -> tuple[dict[str, str], dict[str, tuple[str, str]]]:
    """Split session.md into header fields and item rows."""
    fields: dict[str, str] = {}
    items: dict[str, tuple[str, str]] = {}
    known = {item for item, _ in ITEMS}

    for number, raw in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        line = raw.strip()
        if not line:
            continue
        if line.startswith("- OS-L-"):
            match = ITEM_RE.match(line)
            if not match:
                errors.append(f"session.md:{number}: malformed item row: {line[:80]}")
                continue
            item, result, observed = match.groups()
            if item not in known:
                errors.append(f"session.md:{number}: unknown item {item}")
            elif item in items:
                errors.append(f"session.md:{number}: duplicate row for {item}")
            elif not observed.strip():
                errors.append(f"session.md:{number}: {item} observation is blank")
            else:
                items[item] = (result, observed.strip())
            continue

        match = FIELD_RE.match(line)
        if not match:
            continue
        key, value = match.group(1), match.group(2).strip()
        if key in fields:
            errors.append(f"session.md:{number}: duplicate field {key!r}")
        fields[key] = value

    return fields, items


def check_fields(
    fields: dict[str, str], bundle: Path, errors: list[str]
) -> None:
    for name in FIELDS:
        if name not in fields:
            errors.append(f"session.md: missing required field {name!r}")
        elif not fields[name]:
            errors.append(f"session.md: blank required field {name!r}")

    if fields.get("bundle") and fields["bundle"] != bundle.name:
        errors.append(
            f"session.md: bundle field {fields['bundle']!r} does not match "
            f"directory name {bundle.name!r}"
        )

    host = fields.get("host", "").strip()
    if host and host.lower() in STUB_HOSTS:
        errors.append(f"session.md: host field is a placeholder: {host!r}")
    elif host and len(host) > 200:
        errors.append("session.md: host field is longer than 200 characters")

    commit = fields.get("commit", "")
    if commit and not COMMIT_RE.fullmatch(commit):
        errors.append("session.md: commit field is not a full 40-character lowercase hex SHA")

    stamp = fields.get("date", "")
    if stamp:
        try:
            if len(stamp) != 10:
                raise ValueError
            date.fromisoformat(stamp)
        except ValueError:
            errors.append(f"session.md: date field is not YYYY-MM-DD: {stamp!r}")

    if fields.get("edition") and fields["edition"] not in EDITIONS:
        errors.append(
            f"session.md: edition {fields['edition']!r} is not one of {', '.join(EDITIONS)}"
        )
    if fields.get("firmware") and fields["firmware"] not in FIRMWARE:
        errors.append(
            f"session.md: firmware {fields['firmware']!r} is not one of {', '.join(FIRMWARE)}"
        )

    qemu = fields.get("qemu", "")
    if qemu:
        for needle in ("qemu-system-x86_64", "-nic none", "disk.raw"):
            if needle not in qemu:
                errors.append(f"session.md: qemu field does not contain {needle!r}")


def check_items(items: dict[str, tuple[str, str]], errors: list[str]) -> None:
    for item, _ in ITEMS:
        if item not in items:
            errors.append(f"session.md: no row for {item}")
            continue
        result, _observed = items[item]
        if result != "pass":
            errors.append(f"session.md: {item} records {result!r}, not 'pass'")


def check_screenshots(bundle: Path, errors: list[str]) -> None:
    expected = {name: item for item, name in ITEMS}
    for item, name in ITEMS:
        path = bundle / name
        if not path.is_file():
            errors.append(f"missing screenshot for {item}: {name}")
            continue
        data = path.read_bytes()
        if not data.startswith(PNG_MAGIC):
            errors.append(f"{name}: not a PNG (bad signature) for {item}")
        elif len(data) < MIN_SCREENSHOT_BYTES:
            errors.append(
                f"{name}: {len(data)} bytes, below the {MIN_SCREENSHOT_BYTES}-byte minimum for {item}"
            )

    for path in sorted(bundle.iterdir()):
        if path.suffix.lower() != ".png" or path.name in expected:
            continue
        lowered = path.name.lower()
        if lowered in expected:
            errors.append(
                f"misnamed screenshot {path.name}: expected {lowered} for {expected[lowered]}"
            )
        else:
            errors.append(f"unexpected screenshot {path.name} (not in the V01.15 contract)")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Validate a G-L4 session evidence bundle.")
    parser.add_argument("--bundle", required=True, type=Path, help="session evidence directory")
    args = parser.parse_args(argv)

    bundle = args.bundle
    if not bundle.is_dir():
        print(f"session-evidence: bundle not found: {bundle}", file=sys.stderr)
        return 1

    errors: list[str] = []
    notes = bundle / "session.md"
    fields: dict[str, str] = {}
    items: dict[str, tuple[str, str]] = {}
    if not notes.is_file():
        errors.append("bundle: missing session.md")
    elif not notes.stat().st_size:
        errors.append("bundle: session.md is empty")
    else:
        fields, items = parse_notes(notes, errors)
        check_fields(fields, bundle, errors)
        check_items(items, errors)

    check_screenshots(bundle, errors)

    if errors:
        print(f"session-evidence: FAIL ({len(errors)} problem(s)): {bundle}", file=sys.stderr)
        for problem in errors:
            print(f"  - {problem}", file=sys.stderr)
        return 1

    passing = sum(1 for result, _ in items.values() if result == "pass")
    print(
        f"session-evidence: ok ({passing}/{len(ITEMS)} items pass, "
        f"{len(ITEMS)}/{len(ITEMS)} screenshots, {len(FIELDS)}/{len(FIELDS)} fields; "
        f"bundle={bundle.name})"
    )
    print(
        "session-evidence: shape only — screenshot truth, offline state and the "
        "host run are not verified."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
