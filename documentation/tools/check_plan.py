#!/usr/bin/env python3
"""Verify the planning set in documentation/.

Read-only. Exits 0 only when:
  * every .md file is listed in 02_INDEX.md,
  * every volume appears and every project appears once, with exactly one roadmap each,
  * every checklist/backlog file declares a count that matches its table,
  * every item ID is unique across the whole set,
  * every relative markdown link resolves,
  * every file with item rows carries an <!-- items: N --> marker.

Usage: python3 documentation/tools/check_plan.py
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
INDEX = ROOT / "02_INDEX.md"
ID_RE = re.compile(r"^[A-Z]{2,3}(?:-[A-Z]{1,2})?(?:-B)?-?\d{3}$")
MARKER_RE = re.compile(r"<!--\s*items:\s*(\d+)\s*-->")
LINK_RE = re.compile(r"\[[^\]]*\]\(([^)]+)\)")
PROJECT_ROW_RE = re.compile(r"^\|\s*\*\*([A-Z][A-Z0-9-]+)\*\*\s*\|", re.MULTILINE)
VOLUME_MAP_RE = re.compile(
    r"<!--\s*project-volume-map:start\s*-->(.*?)<!--\s*project-volume-map:end\s*-->",
    re.DOTALL,
)
SKIP_LINK_PREFIXES = ("http://", "https://", "mailto:", "#")


def item_ids(text: str) -> list[str]:
    """Return the first cell of every table row whose first cell is an item ID."""
    ids: list[str] = []
    for line in text.splitlines():
        stripped = line.strip()
        if not stripped.startswith("|"):
            continue
        cells = [cell.strip().strip("`") for cell in stripped.strip("|").split("|")]
        if cells and ID_RE.match(cells[0]):
            ids.append(cells[0])
    return ids


def main() -> int:
    errors: list[str] = []

    if not INDEX.exists():
        print("FAIL: 02_INDEX.md is missing")
        return 1
    index_text = INDEX.read_text(encoding="utf-8")

    files = sorted(ROOT.rglob("*.md"))
    per_file: dict[Path, list[str]] = {}
    seen: dict[str, list[Path]] = {}

    for path in files:
        rel = path.relative_to(ROOT)
        text = path.read_text(encoding="utf-8")
        ids = item_ids(text)
        per_file[rel] = ids

        for item in ids:
            seen.setdefault(item, []).append(rel)

        marker = MARKER_RE.search(text)
        if marker:
            declared = int(marker.group(1))
            if declared != len(ids):
                errors.append(
                    f"{rel}: declares {declared} items but the table has {len(ids)}"
                )
        elif ids:
            errors.append(f"{rel}: has {len(ids)} item rows but no '<!-- items: N -->' marker")

        if path.name != "02_INDEX.md" and path.name not in index_text:
            errors.append(f"{rel}: not listed in 02_INDEX.md")

        for raw in LINK_RE.findall(text):
            link = raw.strip()
            if link.startswith(SKIP_LINK_PREFIXES):
                continue
            target = link.split("#", 1)[0]
            if not target:
                continue
            resolved = (path.parent / target).resolve()
            if not resolved.exists():
                errors.append(f"{rel}: broken relative link '{link}'")

    for item, where in sorted(seen.items()):
        if len(where) > 1:
            joined = ", ".join(str(p) for p in where)
            errors.append(f"duplicate item ID {item}: {joined}")

    volumes = sorted(
        p for p in (ROOT / "volumes").glob("V*") if p.is_dir()
    )
    if not volumes:
        errors.append("no volume directories under documentation/volumes")
    for volume in volumes:
        if not any(volume.glob("*.md")):
            errors.append(f"{volume.relative_to(ROOT)}: volume has no markdown files")

    map_match = VOLUME_MAP_RE.search(index_text)
    if not map_match:
        errors.append("02_INDEX.md: project-volume-map markers are missing")
    else:
        expected_volumes = {volume.name for volume in volumes}
        seen_volumes: set[str] = set()
        seen_projects: dict[str, int] = {}
        seen_pairs: set[tuple[str, str]] = set()
        for line in map_match.group(1).splitlines():
            if not line.strip().startswith("|"):
                continue
            cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
            if len(cells) < 3 or cells[0].lower() == "volume":
                continue
            if set(cells[0]) <= {"-", ":"}:
                continue
            volume = cells[0].strip("`")
            seen_volumes.add(volume)
            if volume not in expected_volumes:
                errors.append(f"02_INDEX.md: unknown volume in project map: {volume}")

            projects = [item.strip() for item in cells[1].split(",") if item.strip()]
            if len(projects) != 1:
                errors.append(
                    f"02_INDEX.md: {volume} row lists {len(projects)} projects; expected one"
                )
                continue
            project = projects[0]
            if not re.fullmatch(r"[A-Z][A-Z0-9-]+", project):
                errors.append(f"02_INDEX.md: invalid project ID {project!r}")
                continue
            pair = (volume, project)
            if pair in seen_pairs:
                errors.append(f"02_INDEX.md: duplicate project-volume row: {volume}/{project}")
            seen_pairs.add(pair)
            seen_projects[project] = seen_projects.get(project, 0) + 1

            links = [link.strip() for link in LINK_RE.findall(cells[2])]
            if len(links) != 1:
                errors.append(
                    f"02_INDEX.md: {project} has {len(links)} roadmap links; expected one"
                )
            for link in links:
                target = link.split("#", 1)[0]
                if not target.startswith(f"volumes/{volume}/"):
                    errors.append(
                        f"02_INDEX.md: {project} roadmap does not point into {volume}: {link}"
                    )
                if not (INDEX.parent / target).resolve().exists():
                    errors.append(f"02_INDEX.md: {project} roadmap is missing: {link}")

        register_text = (ROOT / "01_PROJECT_REGISTER.md").read_text(encoding="utf-8")
        register_projects = PROJECT_ROW_RE.findall(register_text)
        if len(register_projects) != len(set(register_projects)):
            errors.append("01_PROJECT_REGISTER.md: duplicate project IDs")
        for volume in expected_volumes:
            if volume not in seen_volumes:
                errors.append(f"02_INDEX.md: volume {volume} has no project row")
        for project in register_projects:
            if seen_projects.get(project, 0) != 1:
                errors.append(
                    f"02_INDEX.md: project {project} appears {seen_projects.get(project, 0)} times; expected once"
                )
        for project in sorted(set(seen_projects) - set(register_projects)):
            errors.append(f"02_INDEX.md: project {project} is not in 01_PROJECT_REGISTER.md")

    if errors:
        print(f"FAIL ({len(errors)} problem(s))")
        for error in errors:
            print(f"  - {error}")
        return 1

    total = sum(len(ids) for ids in per_file.values())
    backlog = sum(1 for item in seen if "-B" in item)
    committed = total - backlog
    print(
        f"OK files={len(files)} items={total} committed={committed} backlog={backlog} "
        f"volumes={len(volumes)} projects={len(register_projects)}"
    )
    for rel in sorted(per_file):
        ids = per_file[rel]
        if ids:
            print(f"  {rel}: {len(ids)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
