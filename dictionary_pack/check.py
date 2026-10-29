"""Verify the promoted dictionary pack against its recorded provenance.

The pack lived only inside two snapshots until 2026-10-29 (V06.04 M-1, H-3).
Promotion is worth nothing if the copy silently drifts, so the hashes of the
eight files are recorded in ``PROVENANCE.json`` and checked here.

    python dictionary_pack/check.py     # exit 0 when every byte matches

No network, no dependency, and nothing is repaired: a mismatch is reported with
both values so a person can decide which side moved.
"""
from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent


def sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main() -> int:
    provenance_path = HERE / "PROVENANCE.json"
    if not provenance_path.is_file():
        print(f"FAIL no provenance at {provenance_path}")
        return 1
    provenance = json.loads(provenance_path.read_text(encoding="utf-8"))
    entries = provenance["files"]
    failed = 0

    for entry in entries:
        path = HERE / entry["path"]
        if not path.is_file():
            print(f"FAIL missing {entry['path']}")
            failed += 1
            continue
        size, digest = path.stat().st_size, sha256(path)
        if size != entry["bytes"]:
            print(f"FAIL size {entry['path']} — {size} B, recorded {entry['bytes']} B")
            failed += 1
        elif digest != entry["sha256"]:
            print(f"FAIL hash {entry['path']} — {digest[:12]}, recorded {entry['sha256'][:12]}")
            failed += 1

    for entry in entries:
        if not entry["path"].endswith(".json"):
            continue
        path = HERE / entry["path"]
        if not path.is_file():
            continue
        try:
            json.loads(path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as error:
            print(f"FAIL parse {entry['path']}: {error}")
            failed += 1

    total = sum(entry["bytes"] for entry in entries)
    print(f"pack      {HERE}")
    print(f"  files   {len(entries)}   bytes {total:,}")
    print(f"  source  {provenance.get('source', 'unknown')}")
    print(f"RESULT failed={failed}")
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
