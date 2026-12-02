#!/usr/bin/env python3
"""Check that retired planners are never presented as current authority.

Every Markdown file outside ``documentation/`` that names a retired planner must
carry a historical marker in its first 20 lines. The current planning set is the
one documented exemption: it has to name what it supersedes in order to retire
it, and it is not itself historical.

Frozen snapshots and imports are skipped because they are evidence, not live
guidance. Exit 0 only when no live file is unmarked.

    python3 scripts/check_retired_refs.py
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MARKERS = ("historical", "superseded", "not the planning authority")
EXEMPT = "documentation/"
SKIP = (
    "intake/",
    "artifacts/",
    "v0.4.0/",
    "v5.2.0/",
    "split_repos/",
    "archive_extract/",
    "linux/build/",
    "linux/dist/",
    ".git/",
)
RETIRED = {
    "MASTER_ROADMAP.md": re.compile(r"(?<![A-Za-z0-9_])MASTER_ROADMAP\.md"),
    "v5.3.0": re.compile(r"v5\.3\.0"),
    "linux/TODO": re.compile(r"linux/TODO"),
    "applications/unstarted": re.compile(r"applications/unstarted"),
    "RATIFICATION_2026-10-25": re.compile(r"RATIFICATION_2026-10-25"),
    "NEXT_30.md": re.compile(r"(?<![A-Za-z0-9_])NEXT_30\.md"),
    "VERA_PRIORITIES": re.compile(r"VERA_PRIORITIES"),
}


def main() -> int:
    marked = exempt = 0
    unmarked: list[tuple[Path, list[str]]] = []
    scanned = 0

    for path in sorted(ROOT.rglob("*.md")):
        rel = path.relative_to(ROOT).as_posix()
        if rel.startswith(SKIP):
            continue
        scanned += 1
        text = path.read_text(encoding="utf-8", errors="replace")
        hits = [name for name, pattern in RETIRED.items() if pattern.search(text)]
        if not hits:
            continue
        if rel.startswith(EXEMPT):
            exempt += 1
            continue
        head = "\n".join(text.splitlines()[:20]).lower()
        if any(marker in head for marker in MARKERS):
            marked += 1
        else:
            unmarked.append((path.relative_to(ROOT), hits))

    print(
        f"scanned={scanned} marked={marked} exempt={exempt} unmarked={len(unmarked)}"
    )
    for path, hits in unmarked:
        print(f"  UNMARKED {path}: {', '.join(hits)}")
    if unmarked:
        print("Add a historical banner linking documentation/00_MASTER_PLAN.md.")
    return 1 if unmarked else 0


if __name__ == "__main__":
    sys.exit(main())
