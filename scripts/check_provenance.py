"""Verify a promoted folder against its recorded PROVENANCE.json.

Three folders now carry promoted work — `dictionary_pack/`, `deliverables/` and
`drive_organization/` — and they were heading for three near-identical verifiers.
That is the duplication `make dupes` exists to name, so this is the one verifier
and each folder keeps a two-line entry point so its documented command still works.

A `PROVENANCE.json` has:

- `files`: `[{path, bytes, sha256}]` — every promoted file, with the digest taken
  at promotion time;
- `absent`: relative names that must **not** be here — the decision written as a
  rule. The delivery screenshots belong in the snapshot, and a check that fails
  when they appear at the root is stronger than a sentence asking nobody to copy
  them.

    python scripts/check_provenance.py dictionary_pack deliverables drive_organization

Nothing is repaired: a mismatch prints both values and the exit status is 1.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
from pathlib import Path


def verify(folder: Path) -> int:
    record = folder / "PROVENANCE.json"
    if not record.is_file():
        print(f"FAIL no provenance at {record}")
        return 1
    provenance = json.loads(record.read_text(encoding="utf-8"))
    entries = provenance.get("files", [])
    failed = 0

    for entry in entries:
        path = folder / entry["path"]
        if not path.is_file():
            print(f"FAIL missing {folder.name}/{entry['path']}")
            failed += 1
            continue
        size = path.stat().st_size
        if size != entry["bytes"]:
            print(f"FAIL size {folder.name}/{entry['path']} — {size} B, recorded {entry['bytes']} B")
            failed += 1
            continue
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        if digest != entry["sha256"]:
            print(f"FAIL hash {folder.name}/{entry['path']} — {digest[:12]}, recorded {entry['sha256'][:12]}")
            failed += 1

    for entry in entries:
        if not entry["path"].endswith(".json"):
            continue
        path = folder / entry["path"]
        if not path.is_file():
            continue
        try:
            json.loads(path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as error:
            print(f"FAIL parse {folder.name}/{entry['path']}: {error}")
            failed += 1

    for name in provenance.get("absent", []):
        for stray in sorted(folder.rglob(name)):
            print(f"FAIL {folder.name}/{stray.relative_to(folder)} is recorded as absent")
            failed += 1

    total = sum(entry["bytes"] for entry in entries)
    print(
        f"{folder.name:<18} {len(entries)} file(s), {total:,} bytes, "
        f"{len(provenance.get('absent', []))} absent rule(s) — {'ok' if not failed else 'FAILED'}"
    )
    return failed


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="verify promoted folders against their hashes")
    parser.add_argument("folders", nargs="+", type=Path)
    options = parser.parse_args(argv)
    failed = sum(verify(folder) for folder in options.folders)
    print(f"RESULT folders={len(options.folders)} failed={failed}")
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
