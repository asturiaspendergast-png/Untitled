#!/usr/bin/env python3
"""Put a pull into intake/ and leave the census current.

``intake/`` is git-ignored raw Drive material, but five generated pages count
it: V03.01 and V03.06 draw its tree, V04.01 and V04.07 its files and bytes, and
V100.08 its share of the size census. A pull that writes intake by hand
therefore leaves ``make docs-check`` failing on pages nobody edited, and the
failure names the generator rather than the cause.

This is the one path that writes intake files, and it finishes by regenerating
the volumes, so a pull cannot leave the census behind it.

    python3 scripts/intake_import.py --label drive_pull_2026-11-02 --archive a.zip b.zip
    python3 scripts/intake_import.py --label scratch --archive x.zip --no-docs

Extraction keeps the archive's own relative paths under ``intake/<label>/``,
so a restored file sits where the package says it does. Re-importing the same
archive is a no-op: byte-identical files are counted, not rewritten.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import subprocess
import sys
import zipfile
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
INTAKE = ROOT / "intake"

#: Carried by packages for the benefit of the archiver, never by the project.
SKIP_PARTS = {"__MACOSX", "__pycache__", ".pytest_cache"}
SKIP_NAMES = {".DS_Store", "Thumbs.db", "desktop.ini"}


def junk(name: str) -> bool:
    parts = Path(name).parts
    if any(part in SKIP_PARTS for part in parts):
        return True
    base = parts[-1] if parts else name
    return base in SKIP_NAMES or base.endswith((".pyc", ".pyo"))


def safe(name: str) -> str:
    """Refuse an archive entry that would land outside the label directory."""
    if name.startswith("/") or ".." in Path(name).parts:
        raise SystemExit(f"refusing to extract outside intake/: {name}")
    return name


def digest(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def import_archive(path: Path, target: Path) -> dict:
    """Write one archive under ``target``; report what was new, same or skipped."""
    record = {
        "archive": path.name,
        "sha256": digest(path.read_bytes()),
        "entries": 0,
        "extracted": 0,
        "same": 0,
        "overwritten": 0,
        "skipped": 0,
        "bytes": 0,
    }
    with zipfile.ZipFile(path) as archive:
        for info in sorted(archive.infolist(), key=lambda item: item.filename):
            if info.is_dir():
                continue
            record["entries"] += 1
            if junk(info.filename):
                record["skipped"] += 1
                continue
            data = archive.read(info)
            destination = target / safe(info.filename)
            if destination.exists():
                if destination.read_bytes() == data:
                    record["same"] += 1
                    continue
                record["overwritten"] += 1
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(data)
            record["extracted"] += 1
            record["bytes"] += len(data)
    return record


def write_record(label: str, records: list[dict]) -> Path:
    audit = INTAKE / label / "_audit"
    audit.mkdir(parents=True, exist_ok=True)
    record_path = audit / "import.json"
    payload = {
        "imported": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "label": label,
        "archives": records,
        "totals": {
            key: sum(record[key] for record in records)
            for key in ("entries", "extracted", "same", "overwritten", "skipped", "bytes")
        },
    }
    record_path.write_text(json.dumps(payload, indent=1, sort_keys=True) + "\n", encoding="utf-8")
    return record_path


def refresh_census() -> int:
    """Regenerate the volumes, then name the pages the pull moved."""
    run = subprocess.run([sys.executable, str(ROOT / "docs" / "build_all.py")], cwd=ROOT)
    if run.returncode:
        return run.returncode
    changed = subprocess.run(
        ["git", "diff", "--name-only", "--", "docs"],
        cwd=ROOT,
        capture_output=True,
        text=True,
    )
    pages = [line for line in changed.stdout.splitlines() if line.strip()]
    if pages:
        print(f"\ncensus current, {len(pages)} page(s) differ from HEAD — commit them with the pull record:")
        for page in pages:
            print(f"  {page}")
    else:
        print("\ncensus current, no page changed")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Extract a pull into intake/ and refresh the census.")
    parser.add_argument("--label", required=True, help="directory under intake/, e.g. drive_pull_2026-11-02")
    parser.add_argument("--archive", nargs="+", required=True, help="one or more zip archives")
    parser.add_argument("--no-docs", action="store_true", help="skip the census regeneration")
    args = parser.parse_args(argv)

    if "/" in args.label or ".." in Path(args.label).parts:
        print(f"label must be one directory name: {args.label}", file=sys.stderr)
        return 2

    archives = [Path(item) for item in args.archive]
    missing = [str(path) for path in archives if not path.is_file()]
    if missing:
        print(f"no such archive: {', '.join(missing)}", file=sys.stderr)
        return 2

    target = INTAKE / args.label
    target.mkdir(parents=True, exist_ok=True)

    records = []
    for path in archives:
        record = import_archive(path, target)
        records.append(record)
        print(
            f"{record['archive']}: {record['entries']} entries, "
            f"{record['extracted']} written, {record['same']} already identical, "
            f"{record['overwritten']} replaced, {record['skipped']} skipped"
        )

    record_path = write_record(args.label, records)
    totals = {key: sum(record[key] for record in records) for key in ("extracted", "same", "bytes")}
    print(f"\n{record_path.relative_to(ROOT)}: {totals['extracted']} new, {totals['same']} unchanged, {totals['bytes']} bytes")

    if args.no_docs:
        print("\ncensus not touched (--no-docs); run make docs before make check")
        return 0
    return refresh_census()


if __name__ == "__main__":
    raise SystemExit(main())
