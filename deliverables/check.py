"""Verify the five promoted terminal delivery records — and one decision.

V06.04 M-2 recommended promoting the five documents while leaving the boot frames
and terminal screenshots in the snapshot: they are release evidence, and the root
has no delivery folder that would give them a home.

This check holds both halves of that decision. The documents must match their
recorded hashes, and no ``stitchreaperos/`` image tree may appear here without the
decision being revisited — a rule that costs nothing now and prevents a silent
backslide into "the images got copied somewhere unreviewed".

    python deliverables/check.py     # exit 0 when the record and the decision hold
"""
from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent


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
        size = path.stat().st_size
        if size != entry["bytes"]:
            print(f"FAIL size {entry['path']} — {size} B, recorded {entry['bytes']} B")
            failed += 1
            continue
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        if digest != entry["sha256"]:
            print(f"FAIL hash {entry['path']} — {digest[:12]}, recorded {entry['sha256'][:12]}")
            failed += 1

    for stray in sorted(HERE.rglob("stitchreaperos")):
        print(f"FAIL {stray.relative_to(HERE)} belongs in the snapshot, not at the root")
        failed += 1

    total = sum(entry["bytes"] for entry in entries)
    print(f"deliverables {HERE}")
    print(f"  documents {len(entries)}   bytes {total:,}")
    print(f"  images    left in the snapshot, as V06.04 recommends")
    print(f"RESULT failed={failed}")
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
