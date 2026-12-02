#!/usr/bin/env python3
"""Independent recount of the documentation/ estate.

This verifier deliberately does not import check_estate.py and does not reuse
its regular expressions, tables or scoping decisions. It parses markdown tables
with csv, recognises item IDs by character shape, resolves links with a hand
scanner, and derives anchors with a character loop.

Read-only. Exits non-zero on any divergence from the documented figures.
"""

from __future__ import annotations

import csv
import json
import os
import re
import sys
import urllib.parse
from pathlib import Path

DOC = Path(__file__).resolve().parent.parent
REPO = DOC.parent

EXPECTED = {
    "files": 64,
    "items": 1909,
    "committed": 729,
    "backlog": 1180,
    "projects": 21,
    "volumes": 8,
    "decisions": 22,
    "questions": 76,
    "modules": 121,
    "lessons": 374,
    "hours": 373.2,
    "tests": 1451,
}
BACKLOG_II = {
    "V01.10_OS_BACKLOG_II.md": 110,
    "V02.08_SHELL_BACKLOG_II.md": 70,
    "V03.03_VERA_BACKLOG_II.md": 60,
    "V04.03_QAZ_BACKLOG_II.md": 70,
    "V05.06_PERSONA_MATH_GEM_BACKLOG_II.md": 50,
    "V06.03_ART_BACKLOG_II.md": 50,
    "V07.03_CORPUS_BACKLOG_II.md": 50,
    "V08.05_INFRA_DOCS_BACKLOG_II.md": 60,
}

problems: list[str] = []


def bad(message: str) -> None:
    problems.append(message)


def cells(line: str) -> list[str]:
    stripped = line.strip()
    if not stripped.startswith("|"):
        return []
    body = stripped[1:-1] if stripped.endswith("|") else stripped[1:]
    try:
        return [cell.strip() for cell in next(csv.reader([body], delimiter="|"))]
    except csv.Error:
        return []


def is_item(cell: str) -> bool:
    value = cell.strip().strip("`").strip()
    if len(value) < 6 or "-" not in value or not value[-3:].isdigit():
        return False
    head = value[:-3]
    return all(ch.isupper() or ch.isdigit() or ch == "-" for ch in head)


def is_backlog(value: str) -> bool:
    return re.search(r"-B\d{3}$", value.strip().strip("`")) is not None


def markdown_files() -> list[Path]:
    found: list[Path] = []
    for base, dirs, names in os.walk(DOC):
        dirs[:] = [d for d in dirs if d != "__pycache__"]
        for name in names:
            if name.endswith(".md"):
                found.append(Path(base) / name)
    return sorted(found)


def without_code(text: str) -> str:
    kept: list[str] = []
    fenced = False
    for line in text.splitlines(True):
        if line.lstrip().startswith("```"):
            fenced = not fenced
            continue
        if fenced:
            continue
        out: list[str] = []
        index = 0
        while index < len(line):
            if line[index] == "`":
                closing = line.find("`", index + 1)
                if closing == -1:
                    break
                index = closing + 1
                continue
            out.append(line[index])
            index += 1
        kept.append("".join(out))
    return "".join(kept)


def heading_anchor(text: str) -> str:
    """GitHub-style anchor: drop punctuation, one hyphen per space."""
    cleaned: list[str] = []
    for char in text.strip().lower():
        if char.isalnum() or char in "_-":
            cleaned.append(char)
        elif char == " ":
            cleaned.append("-")
    return "".join(cleaned)


def heading_text(raw: str) -> str:
    text = re.sub(r"!?\[([^\]]*)\]\([^)]*\)", r"\1", raw)
    return text.replace("`", "").replace("**", "").strip()


def anchors_of(path: Path) -> set[str]:
    counts: dict[str, int] = {}
    anchors: set[str] = set()
    for line in path.read_text(encoding="utf-8").splitlines():
        match = re.match(r"^(#{1,6})\s+(.*)$", line)
        if not match:
            continue
        base = heading_anchor(heading_text(match.group(2)))
        seen = counts.get(base, 0)
        anchors.add(base)
        if seen:
            anchors.add(f"{base}-{seen}")
        counts[base] = seen + 1
    return anchors


def scan_links(path: Path, text: str):
    index = 0
    while True:
        start = text.find("](", index)
        if start == -1:
            return
        depth = 1
        cursor = start + 2
        while cursor < len(text) and depth:
            if text[cursor] == "(":
                depth += 1
            elif text[cursor] == ")":
                depth -= 1
            cursor += 1
        if depth:
            return
        yield text[start + 2 : cursor - 1].strip()
        index = cursor


def check_links() -> tuple[int, int]:
    total = with_fragment = 0
    cache: dict[Path, set[str]] = {}
    for path in markdown_files():
        text = without_code(path.read_text(encoding="utf-8"))
        for target in scan_links(path, text):
            if target.startswith("<") and target.endswith(">"):
                target = target[1:-1]
            if target.startswith(("http://", "https://", "mailto:", "tel:")):
                continue
            total += 1
            address, _, fragment = target.partition("#")
            address = urllib.parse.unquote(address)
            if address:
                resolved = (path.parent / address).resolve()
            else:
                resolved = path.resolve()
            if not resolved.exists():
                bad(f"{path.relative_to(DOC)}: dead link {target!r}")
                continue
            if not fragment:
                continue
            with_fragment += 1
            fragment = urllib.parse.unquote(fragment)
            if resolved.suffix != ".md":
                bad(f"{path.relative_to(DOC)}: fragment on non-markdown {target!r}")
                continue
            if resolved not in cache:
                cache[resolved] = anchors_of(resolved)
            if fragment not in cache[resolved]:
                bad(f"{path.relative_to(DOC)}: no heading for {target!r}")
    return total, with_fragment


def count_items() -> tuple[int, int, dict[str, int]]:
    total = backlog = 0
    per_backlog: dict[str, int] = {}
    for path in markdown_files():
        file_items = 0
        for line in path.read_text(encoding="utf-8").splitlines():
            row = cells(line)
            if row and is_item(row[0]):
                file_items += 1
                if is_backlog(row[0]):
                    backlog += 1
        total += file_items
        if path.name in BACKLOG_II:
            per_backlog[path.name] = file_items
    return total, backlog, per_backlog


def check_volume_counts() -> int:
    """Every volume file: marker == rows == its 02_INDEX cell."""
    index_rows: dict[str, str] = {}
    for line in (DOC / "02_INDEX.md").read_text(encoding="utf-8").splitlines():
        row = cells(line)
        if len(row) >= 3 and row[0].strip("`").endswith(".md"):
            index_rows[row[0].strip("`")] = row[-1]
    checked = 0
    for path in sorted((DOC / "volumes").glob("*/*.md")):
        text = path.read_text(encoding="utf-8")
        rows = sum(1 for line in text.splitlines() if (row := cells(line)) and is_item(row[0]))
        marker = re.search(r"<!--\s*items:\s*(\d+)\s*-->", text)
        cell = index_rows.get(path.name)
        if cell is None:
            bad(f"{path.name}: absent from 02_INDEX")
            continue
        if marker:
            checked += 1
            if int(marker.group(1)) != rows:
                bad(f"{path.name}: marker {marker.group(1)} != {rows} rows")
            if cell.strip("*") != marker.group(1):
                bad(f"{path.name}: index {cell} != marker {marker.group(1)}")
        elif re.fullmatch(r"\d[\d,]*", cell.strip("*")):
            bad(f"{path.name}: index states {cell} but the file has no marker")
    return checked


def check_seam_risk_counts() -> tuple[int, int]:
    """Count the numbered contracts and risk rows, then check 02_INDEX."""
    text = (DOC / "06_CONTRACTS_AND_RISKS.md").read_text(encoding="utf-8")
    contracts = len(re.findall(r"(?m)^## \d+\. .*\bcontract\b\s*$", text))
    risks = sum(1 for line in text.splitlines() if re.match(r"\| R\d+", line))
    stated: dict[str, int] = {}
    for line in (DOC / "02_INDEX.md").read_text(encoding="utf-8").splitlines():
        row = cells(line)
        if len(row) >= 2 and row[0].strip() in {"Seams", "Risks"}:
            stated[row[0].strip()] = int(row[1].strip("*"))
    if stated.get("Seams") != contracts:
        bad(f"02_INDEX Seams={stated.get('Seams')} but {contracts} contracts exist")
    if stated.get("Risks") != risks:
        bad(f"02_INDEX Risks={stated.get('Risks')} but {risks} risk rows exist")
    return contracts, risks


def count_projects() -> int:
    text = (DOC / "01_PROJECT_REGISTER.md").read_text(encoding="utf-8")
    section = text.split("## 1. Register", 1)[1].split("\n## ", 1)[0]
    seen: set[str] = set()
    for line in section.splitlines():
        row = cells(line)
        if not row:
            continue
        first = row[0].strip()
        if first.startswith("**") and first.endswith("**"):
            seen.add(first.strip("*"))
    return len(seen)


def count_volumes() -> int:
    return sum(
        1
        for entry in (DOC / "volumes").iterdir()
        if entry.is_dir() and any(entry.glob("*.md"))
    )


def count_decisions() -> int:
    text = (DOC / "05_DECISIONS.md").read_text(encoding="utf-8")
    numbers = {
        int(match.group(1))
        for match in re.finditer(r"(?m)^## D-(\d{3})\b", text)
    }
    return len(numbers)


def count_questions() -> int:
    total = 0
    for path in (DOC / "volumes").glob("*/*RESEARCH*.md"):
        for line in path.read_text(encoding="utf-8").splitlines():
            row = cells(line)
            if row and re.fullmatch(r"R-[A-Z]{2,3}-Q\d+", row[0].strip()):
                total += 1
    for line in (DOC / "03_RESEARCH_PROTOCOL.md").read_text(encoding="utf-8").splitlines():
        row = cells(line)
        if row and re.fullmatch(r"R-X-\d+", row[0].strip()):
            total += 1
    return total


def count_catalog() -> dict[str, float]:
    catalog = json.loads(
        (REPO / "qaz_academy" / "data" / "academy.json").read_text(encoding="utf-8")
    )
    modules = 0
    lessons = 0
    minutes = 0
    for track in catalog.get("tracks", []):
        for module in track.get("modules", []):
            modules += 1
            for lesson in module.get("lessons", []):
                lessons += 1
                minutes += lesson.get("minutes", 0)
    matrix = (REPO / "docs/volumes/V100_indexes/V100.05_test_matrix.md").read_text(
        encoding="utf-8"
    )
    tests = None
    for line in matrix.splitlines():
        row = cells(line)
        if row and row[0].strip("*").lower() == "total":
            tests = int(row[2].strip("*").replace(",", ""))
            break
    if tests is None:
        bad("V100.05: no total row")
        tests = 0
    return {
        "modules": modules,
        "lessons": lessons,
        "hours": round(minutes / 60, 1),
        "tests": tests,
    }


def structural_checks() -> None:
    for path in markdown_files():
        rel = path.relative_to(DOC)
        text = path.read_text(encoding="utf-8")
        lines = text.splitlines()
        clean = without_code(text)
        for token in ("TBD", "FIXME", "TODO:"):
            if re.search(rf"\b{token}", clean):
                bad(f"{rel}: stub token {token}")

        filled = [number for number, line in enumerate(lines) if line.strip()]
        if not filled:
            bad(f"{rel}: empty")
            continue
        last = lines[filled[-1]]
        if last.strip().startswith("|") and not last.strip().endswith("|"):
            bad(f"{rel}: ends mid-table: {last.strip()[:70]}")

        for number, line in enumerate(lines):
            level = len(line) - len(line.lstrip("#"))
            if level == 0 or level > 6 or not line[level:].startswith(" "):
                continue
            following = number + 1
            while following < len(lines) and not lines[following].strip():
                following += 1
            if following >= len(lines):
                bad(f"{rel}: heading at EOF: {line[:60]}")
                continue
            nxt = lines[following]
            nlevel = len(nxt) - len(nxt.lstrip("#"))
            if 0 < nlevel <= level and nxt[nlevel:].startswith(" "):
                bad(f"{rel}: empty section: {line[:60]}")

        # The last table block must be a complete table, not a severed row.
        block: list[str] = []
        blocks: list[list[str]] = []
        for line in lines:
            if line.strip().startswith("|"):
                block.append(line)
            elif block:
                blocks.append(block)
                block = []
        if block:
            blocks.append(block)
        if blocks:
            final = blocks[-1]
            if len(final) >= 2:
                widths = {row.strip().count("|") for row in final}
                if len(widths) > 1:
                    bad(f"{rel}: final table has inconsistent column counts {widths}")
            separator = final[1] if len(final) > 1 else ""
            if len(final) > 2 and not re.fullmatch(r"\|[\s:|-]+\|?", separator.strip()):
                bad(f"{rel}: final table has no separator row")


def superseded_checks() -> None:
    layers = (
        "MASTER_ROADMAP.md",
        "docs/000_START_HERE.md",
        "docs/stitchreaperos/05_ROADMAP.md",
        "applications/unstarted/README.md",
        "linux/TODO.md",
        "ue5/README.md",
    )
    for rel in layers:
        path = REPO / rel
        if not path.exists():
            bad(f"{rel}: missing")
            continue
        text = path.read_text(encoding="utf-8")
        opening = "\n".join(text.splitlines()[:15]).lower()
        if "documentation/00_master_plan.md" not in opening:
            bad(f"{rel}: no plan banner")
        if not any(
            word in opening
            for word in ("historical", "superseded", "not a competing plan")
        ):
            bad(f"{rel}: banner not marked historical")
        lines = text.splitlines()
        for index, line in enumerate(lines):
            window = " ".join(lines[max(0, index - 3) : index + 4]).lower()
            if any(
                word in window
                for word in (
                    "previous",
                    "prior",
                    "replaces",
                    "supersede",
                    "historical",
                    "advanced from",
                    "the pin was",
                )
            ):
                continue
            match = re.search(r"Debian\s+13\.(\d{1,2})(?![\d.])", line)
            if match and match.group(1) != "8":
                bad(f"{rel}:{index + 1}: {match.group(0)} is a live pin below 13.8")
        for number, line in enumerate(text.splitlines(), 1):
            if re.match(r"^\|\s*(Design\s+)?Priority\s*\|", line, re.I):
                if "historical" not in line.lower():
                    bad(f"{rel}:{number}: unlabelled priority table")


def story_checks() -> None:
    master = (DOC / "00_MASTER_PLAN.md").read_text(encoding="utf-8")
    gates = (DOC / "04_GATES.md").read_text(encoding="utf-8")
    steps = (DOC / "07_NEXT_STEPS.md").read_text(encoding="utf-8")
    overview = (DOC / "volumes/V01_OPERATING_SYSTEMS/V01.00_OVERVIEW.md").read_text(
        encoding="utf-8"
    )
    windows = (DOC / "volumes/V01_OPERATING_SYSTEMS/V01.04_OS_WINDOWS_ROADMAP.md").read_text(
        encoding="utf-8"
    )
    android = (DOC / "volumes/V01_OPERATING_SYSTEMS/V01.09_OS_ANDROID_ROADMAP.md").read_text(
        encoding="utf-8"
    )
    fusion = (DOC / "volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md").read_text(
        encoding="utf-8"
    )
    for needle in ("Linux is the first track", "Fusion waits for Linux"):
        if needle not in master:
            bad(f"00_MASTER_PLAN.md: missing {needle!r}")
    for label, expected in (("P0", "Linux"), ("P3", "Android"), ("P4", "Fusion")):
        row = next(
            (line for line in master.splitlines() if line.startswith(f"| **{label}**")),
            "",
        )
        if expected not in row:
            bad(f"00_MASTER_PLAN.md: {label} row does not name {expected}")
    first_project = next(
        (
            line
            for line in gates.splitlines()
            if line.startswith(("| OS-LINUX", "| OS-ANDROID", "| OS-WINDOWS"))
        ),
        "",
    )
    if not first_project.startswith("| OS-LINUX"):
        bad("04_GATES.md: project gate table does not start with OS-LINUX")
    if "Debian 13.8" not in gates:
        bad("04_GATES.md: no 13.8 gate")
    step1 = next((line for line in steps.splitlines() if line.startswith("## Step 1")), "")
    if "Linux" not in step1 or "13.8" not in steps:
        bad("07_NEXT_STEPS.md: Step 1 is not the Debian 13.8 Linux host")
    if "**Priority: P0.**" not in overview or "Debian 13.8" not in overview:
        bad("V01.00: OS volume priority or base missing")
    for name, text in (("V01.04", windows), ("V01.09", android)):
        if "**Priority:** P3" not in text or "Linux" not in text:
            bad(f"{name}: not P3-behind-Linux")
    for needle in ("Linux is at E4", "one other track"):
        if needle not in fusion:
            bad(f"V01.05: missing fusion precondition {needle!r}")


def check_unit_claims() -> int:
    """Every 'N modules/lessons/hours' claim is global, or a verified local count."""
    bridge = math_bridge()
    allowed_local = {
        ("V05.01_BACKLOG.md", 87, "lessons"),
        ("V05.02_RESEARCH.md", 87, "lessons"),
        ("V05.04_MATH_ROADMAP.md", 87, "lessons"),
        # A question selecting the 20 riskiest catalog lessons, not a total.
        ("V04.02_RESEARCH.md", 20, "lessons"),
    }
    totals = {"modules": 121, "lessons": 374, "learner hours": 373.2}
    for path in markdown_files():
        rel = path.relative_to(DOC)
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            for match in re.finditer(
                r"(\d+(?:\.\d+)?)\s+(modules|lessons|learner hours)\b", line
            ):
                raw, unit = match.group(1), match.group(2)
                value = float(raw)
                if value == totals[unit]:
                    continue
                if (path.name, value, unit) in allowed_local:
                    continue
                bad(f"{rel}:{number}: local claim {raw} {unit} is not verified")
    if bridge != 87:
        bad(f"math bridge has {bridge} mappings; the 87-lesson claims would be false")
    return bridge


def math_bridge() -> int:
    bridge = json.loads(
        (REPO / "math_engine/src/qaz_math_bridge.json").read_text(encoding="utf-8")
    )
    return len(bridge.get("mappings", []))


def main() -> int:
    files = len(markdown_files())
    items, backlog, per_backlog = count_items()
    projects = count_projects()
    volumes = count_volumes()
    decisions = count_decisions()
    questions = count_questions()
    seams, risks = check_seam_risk_counts()
    catalog = count_catalog()
    links, fragments = check_links()
    volume_counts = check_volume_counts()
    structural_checks()
    superseded_checks()
    story_checks()
    bridge = check_unit_claims()

    derived = {
        "files": files,
        "items": items,
        "committed": items - backlog,
        "backlog": backlog,
        "projects": projects,
        "volumes": volumes,
        "decisions": decisions,
        "questions": questions,
        "modules": catalog["modules"],
        "lessons": catalog["lessons"],
        "hours": catalog["hours"],
        "tests": catalog["tests"],
    }
    for key, expected in EXPECTED.items():
        if derived[key] != expected:
            bad(f"{key}: derived {derived[key]}, documented {expected}")
    for name, expected in BACKLOG_II.items():
        actual = per_backlog.get(name, 0)
        if actual != expected:
            bad(f"{name}: {actual} rows, documented {expected}")
    if bridge != 87:
        bad(f"math bridge: {bridge} mappings, '87 lessons' claims would be wrong")

    if problems:
        print(f"INDEPENDENT RECOUNT: FAIL ({len(problems)} problem(s))")
        for problem in problems:
            print(f"  - {problem}")
        return 1

    print(
        "INDEPENDENT RECOUNT: OK "
        f"files={files} items={items} committed={items - backlog} backlog={backlog}"
    )
    print(
        "  backlog II: "
        + " ".join(f"{name.split('_')[0]}={per_backlog[name]}" for name in BACKLOG_II)
    )
    print(
        f"  projects={projects} volumes={volumes} decisions={decisions} "
        f"questions={questions} modules={catalog['modules']} lessons={catalog['lessons']} "
        f"hours={catalog['hours']} tests={catalog['tests']} math_bridge={bridge} "
        f"volume_counts={volume_counts} seams={seams} risks={risks}"
    )
    print(f"  links={links} fragments={fragments} structural=clean superseded=clean story=clean")
    return 0


if __name__ == "__main__":
    sys.exit(main())
