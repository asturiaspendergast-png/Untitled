#!/usr/bin/env python3
"""Prove the documentation/ estate is internally consistent and self-contained.

Read-only. ``make estate-check`` runs this after ``plan-check`` and
``docs-check``. It exits 0 only when:

  * every markdown link in documentation/ resolves, including its #fragment;
  * every volume file is complete: balanced code fences, no heading without a
    body, no stub token, no unterminated final table row; and every markdown
    file in the set stays at or below the 64,000-byte filing guard;
  * every volume file's ``<!-- items: N -->`` marker equals its actual rows and
    the count printed in 02_INDEX.md, and the eight second-pack volumes total
    110/70/60/70/50/50/50/60;
  * the computed totals equal the verified figures (1,909 items = 729 committed
    + 1,180 backlog; 21 projects; 8 volumes; 22 decisions; 76 research
    questions; 121 modules; 374 lessons; 373.2 learner hours; 1,451 tests), and
    every quoted claim agrees with them;
  * every superseded planning layer carries a banner naming
    00_MASTER_PLAN.md, states no live Debian pin below 13.8, and labels any
    priority table historical;
  * the master plan, gates, next steps and V01 volumes tell one Linux-first,
    fusion-later story.

Usage: python3 documentation/tools/check_estate.py
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPO = ROOT.parent
INDEX = ROOT / "02_INDEX.md"
DECISIONS = ROOT / "05_DECISIONS.md"
RESEARCH = ROOT / "03_RESEARCH_PROTOCOL.md"

EXPECTED = {
    "files": 65,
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

#: Filing guard for one markdown file. A file above this must be split inside
#: its existing volume, never truncated (02_INDEX.md §2.1).
MAX_FILE_BYTES = 64_000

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

# Planning layers kept as dated history. Each must point at the master plan.
SUPERSEDED = (
    "MASTER_ROADMAP.md",
    "docs/000_START_HERE.md",
    "docs/stitchreaperos/05_ROADMAP.md",
    "applications/unstarted/README.md",
    "linux/TODO.md",
    "ue5/README.md",
    ".qaz_import/QAZ_3.0_MASTER_PLAN.md",
    ".qaz_import/QAZ_3.0_MASTER_ROADMAP.md",
)
SUPERSEDED_MARKERS = (
    "historical",
    "superseded",
    "not a competing plan",
    "not the planning authority",
)

#: A Debian 13 point release written as such. Only 13.8 may be the live pin; an
#: older point release is acceptable only as previous/historical context.
POINT_RELEASE_RE = re.compile(r"Debian\s+13\.(\d{1,2})(?![\d.])")
HISTORICAL_PIN_WORDS = (
    "previous",
    "prior",
    "replaces",
    "supersede",
    "historical",
    "advanced from",
    "the pin was",
)


def historical_pin(lines: list[str], index: int) -> bool:
    """Whether a point-release mention is stated as past, not as the live pin."""
    window = " ".join(lines[max(0, index - 3) : index + 4]).lower()
    return any(word in window for word in HISTORICAL_PIN_WORDS)

ID_RE = re.compile(r"^[A-Z]{2,3}(?:-[A-Z]{1,2})?(?:-B)?-?\d{3}$")
MARKER_RE = re.compile(r"<!--\s*items:\s*(\d+)\s*-->")
FENCE_RE = re.compile(r"```.*?```", re.DOTALL)
INLINE_CODE_RE = re.compile(r"`[^`\n]*`")
LINK_RE = re.compile(
    r"!?\[[^\]]*\]\(\s*(<[^>]+>|[^)\s]+)(?:\s+[\"'][^\"']*[\"'])?\s*\)"
)
SKIP_PREFIXES = ("http://", "https://", "mailto:", "tel:", "#")

# Current-figure claim shapes. Historical changelog rows use different wording
# ("totals refreshed to ...", "580-item ... backlog") and do not match.
# Global totals are checked wherever they are claimed. Catalog units are checked
# only in documents that state the catalog total; other files legitimately count
# local things (20 review lessons, 87 maths bridges).
CLAIMS = (
    (re.compile(r"(\d[\d,]*)\s+tracked items\b"), "items"),
    (re.compile(r"(\d[\d,]*)\s+numbered items\b"), "items"),
    (re.compile(r"(\d[\d,]*)\s+committed items\b"), "committed"),
    (re.compile(r"(\d[\d,]*)\s+backlog (?:ideas|items)\b"), "backlog"),
    (re.compile(r"(\d+)\s+research questions\b"), "questions"),
    (re.compile(r"(\d[\d,]*)\s+tracked test functions\b"), "tests"),
    (re.compile(r"(\d+)\s+projects\b"), "projects"),
)
CATALOG_CLAIMS = (
    (re.compile(r"(\d+)\s+modules\b"), "modules"),
    (re.compile(r"(\d+)\s+lessons\b"), "lessons"),
    (re.compile(r"(\d+(?:\.\d+)?)\s+learner hours\b"), "hours"),
)
TOTAL_DOCS = {
    "00_MASTER_PLAN.md",
    "01_PROJECT_REGISTER.md",
    "02_INDEX.md",
    "README.md",
    "volumes/V04_QAZ_ACADEMY/V04.00_ROADMAP.md",
    "volumes/V08_INFRA_RELEASE_DOCS/V08.00_OVERVIEW.md",
    "volumes/V08_INFRA_RELEASE_DOCS/V08.04_DOCS_ROADMAP.md",
}
SLASH_RE = re.compile(
    r"(\d+) files/(\d[\d,]*) items/(\d+) volumes/(\d+) projects"
)


def fail(errors: list[str], message: str) -> None:
    errors.append(message)


def number(text: str) -> int:
    return int(text.replace(",", "").strip("*"))


def md_files() -> list[Path]:
    return sorted(ROOT.rglob("*.md"))


def check_sizes(errors: list[str]) -> tuple[int, Path, int]:
    """Every markdown file stays inside the 64,000-byte filing guard."""
    files = md_files()
    largest = max(files, key=lambda path: path.stat().st_size)
    largest_bytes = largest.stat().st_size
    for path in files:
        size = path.stat().st_size
        if size > MAX_FILE_BYTES:
            fail(
                errors,
                f"{path.relative_to(ROOT)}: {size} bytes exceeds the "
                f"{MAX_FILE_BYTES:,}-byte filing guard; split it, do not truncate",
            )
    return len(files), largest.relative_to(ROOT), largest_bytes


def item_ids(text: str) -> list[str]:
    ids: list[str] = []
    for line in text.splitlines():
        stripped = line.strip()
        if not stripped.startswith("|"):
            continue
        cells = [cell.strip().strip("`") for cell in stripped.strip("|").split("|")]
        if cells and ID_RE.match(cells[0]):
            ids.append(cells[0])
    return ids


def strip_code(text: str) -> str:
    return INLINE_CODE_RE.sub("", FENCE_RE.sub("", text))


def slugify(text: str) -> str:
    text = re.sub(r"<[^>]+>", "", text)
    text = re.sub(r"!?\[([^\]]*)\]\([^)]*\)", r"\1", text)
    text = text.strip().lower()
    text = re.sub(r"[^\w\s-]", "", text)
    # GitHub turns each space into one hyphen; an em dash therefore leaves two.
    return re.sub(r"\s", "-", text)


def headings(path: Path) -> set[str]:
    seen: dict[str, int] = {}
    anchors: set[str] = set()
    for line in path.read_text(encoding="utf-8").splitlines():
        match = re.match(r"^(#{1,6})\s+(.*)$", line)
        if not match:
            continue
        base = slugify(match.group(2))
        count = seen.get(base, 0)
        anchors.add(base)
        if count:
            anchors.add(f"{base}-{count}")
        seen[base] = count + 1
    return anchors


def check_links(errors: list[str]) -> tuple[int, int]:
    total = anchored = 0
    anchor_cache: dict[Path, set[str]] = {}
    for path in md_files():
        text = strip_code(path.read_text(encoding="utf-8"))
        for raw in LINK_RE.findall(text):
            link = raw.strip().strip("<>")
            if link.startswith(SKIP_PREFIXES):
                continue
            total += 1
            target, _, fragment = link.partition("#")
            resolved = (path.parent / (target or path.name)).resolve()
            if not resolved.exists():
                fail(errors, f"{path.relative_to(ROOT)}: broken link '{link}'")
                continue
            if not fragment:
                continue
            anchored += 1
            if resolved.suffix.lower() != ".md":
                fail(
                    errors,
                    f"{path.relative_to(ROOT)}: anchor on non-markdown link '{link}'",
                )
                continue
            if resolved not in anchor_cache:
                anchor_cache[resolved] = headings(resolved)
            if fragment not in anchor_cache[resolved]:
                fail(
                    errors,
                    f"{path.relative_to(ROOT)}: link '{link}' has no matching heading",
                )
    return total, anchored


def index_counts() -> dict[str, str]:
    """The per-file item cell from 02_INDEX.md, keyed by file name."""
    counts: dict[str, str] = {}
    for line in INDEX.read_text(encoding="utf-8").splitlines():
        if not line.strip().startswith("|"):
            continue
        cells = [cell.strip() for cell in line.strip().strip("|").split("|")]
        if len(cells) < 3:
            continue
        name = cells[0].strip("`")
        if not name.endswith(".md"):
            continue
        counts[name] = cells[-1]
    return counts


def check_volumes(errors: list[str]) -> tuple[int, int, int, dict[str, int]]:
    volume_dirs = sorted(p for p in (ROOT / "volumes").glob("V*") if p.is_dir())
    files = 0
    items = 0
    backlog = 0
    backlog_actual: dict[str, int] = {}
    stated = index_counts()
    for volume in volume_dirs:
        volume_md = sorted(volume.glob("*.md"))
        if not volume_md:
            fail(errors, f"{volume.relative_to(ROOT)}: volume has no markdown files")
            continue
        for path in volume_md:
            files += 1
            rel = path.relative_to(ROOT)
            text = path.read_text(encoding="utf-8")
            ids = item_ids(text)
            items += len(ids)
            backlog += sum(1 for item in ids if "-B" in item)
            marker = MARKER_RE.search(text)
            if path.name not in stated:
                fail(errors, f"{rel}: no row in 02_INDEX.md")
            elif marker:
                declared = int(marker.group(1))
                if declared != len(ids):
                    fail(
                        errors,
                        f"{rel}: marker says {declared} items, table has {len(ids)}",
                    )
                if number(stated[path.name]) != declared:
                    fail(
                        errors,
                        f"{rel}: 02_INDEX says {stated[path.name]}, marker says {declared}",
                    )
            elif ids:
                fail(errors, f"{rel}: {len(ids)} item rows but no items marker")
            elif re.fullmatch(r"\d[\d,]*", stated[path.name].strip("*")):
                fail(
                    errors,
                    f"{rel}: no items marker but 02_INDEX states {stated[path.name]}",
                )

            if text.count("```") % 2:
                fail(errors, f"{rel}: unbalanced code fences")
            lines = text.splitlines()
            nonempty = [i for i, line in enumerate(lines) if line.strip()]
            if not nonempty:
                fail(errors, f"{rel}: file is empty")
                continue
            last = lines[nonempty[-1]].rstrip()
            if last.startswith("|") and not last.endswith("|"):
                fail(errors, f"{rel}:{nonempty[-1] + 1}: final table row is unterminated")
            for index, line in enumerate(lines):
                heading = re.match(r"^(#{1,6})\s", line)
                if not heading:
                    continue
                level = len(heading.group(1))
                following = index + 1
                while following < len(lines) and not lines[following].strip():
                    following += 1
                if following >= len(lines):
                    fail(errors, f"{rel}:{index + 1}: heading with no body: {line[:60]}")
                    continue
                nxt = re.match(r"^(#{1,6})\s", lines[following])
                if nxt and len(nxt.group(1)) <= level:
                    fail(
                        errors,
                        f"{rel}:{index + 1}: section has no body: {line[:60]}",
                    )
            if re.search(r"\b(TBD|FIXME|TODO:)\b", strip_code(text)):
                fail(errors, f"{rel}: contains a stub token (TBD/FIXME/TODO:)")

    for name, expected in BACKLOG_II.items():
        matches = list(ROOT.glob(f"volumes/*/{name}"))
        if len(matches) != 1:
            fail(errors, f"{name}: expected exactly one backlog II volume, found {len(matches)}")
            continue
        rows = len(item_ids(matches[0].read_text(encoding="utf-8")))
        backlog_actual[name] = rows
        if rows != expected:
            fail(errors, f"{name}: has {rows} rows; documented total is {expected}")
    if len(volume_dirs) != EXPECTED["volumes"]:
        fail(
            errors,
            f"volumes: found {len(volume_dirs)}, expected {EXPECTED['volumes']}",
        )
    return files, items, backlog, backlog_actual


def research_questions() -> int:
    count = 0
    for path in ROOT.glob("volumes/*/*RESEARCH*.md"):
        for line in path.read_text(encoding="utf-8").splitlines():
            if re.match(r"\| R-[A-Z]{2,3}-Q\d+", line):
                count += 1
    for line in RESEARCH.read_text(encoding="utf-8").splitlines():
        if re.match(r"\| R-X-\d+", line):
            count += 1
    return count


def catalog_totals(errors: list[str]) -> dict[str, float]:
    try:
        catalog = json.loads(
            (REPO / "qaz_academy" / "data" / "academy.json").read_text(encoding="utf-8")
        )
        modules = sum(len(track.get("modules", [])) for track in catalog["tracks"])
        lessons = sum(
            len(module.get("lessons", []))
            for track in catalog["tracks"]
            for module in track.get("modules", [])
        )
        minutes = sum(
            lesson.get("minutes", 0)
            for track in catalog["tracks"]
            for module in track.get("modules", [])
            for lesson in module.get("lessons", [])
        )
    except (OSError, ValueError, KeyError, TypeError) as error:
        fail(errors, f"qaz_academy/data/academy.json: {error}")
        return {}
    matrix = REPO / "docs" / "volumes" / "V100_indexes" / "V100.05_test_matrix.md"
    try:
        text = matrix.read_text(encoding="utf-8")
    except OSError as error:
        fail(errors, f"{matrix.relative_to(REPO)}: {error}")
        return {}
    match = re.search(
        r"\| \*\*total\*\* \| \*\*\d[\d,]*\*\* \| \*\*(\d[\d,]*)\*\*", text
    )
    if not match:
        fail(errors, f"{matrix.relative_to(REPO)}: no test total; run make docs")
        return {}
    return {
        "modules": modules,
        "lessons": lessons,
        "hours": round(minutes / 60, 1),
        "tests": number(match.group(1)),
    }


def check_counts(errors: list[str]) -> dict[str, object]:
    files = len(md_files())
    projects = sum(
        1
        for line in (ROOT / "01_PROJECT_REGISTER.md")
        .read_text(encoding="utf-8")
        .splitlines()
        if re.match(r"^\|\s*\*\*[A-Z][A-Z0-9-]+\*\*\s*\|", line)
    )
    volumes = len([p for p in (ROOT / "volumes").glob("V*") if p.is_dir()])
    decisions = sum(
        1
        for line in DECISIONS.read_text(encoding="utf-8").splitlines()
        if re.match(r"^## D-\d{3}\b", line)
    )
    questions = research_questions()
    computed = {
        "files": files,
        "projects": projects,
        "volumes": volumes,
        "decisions": decisions,
        "questions": questions,
    }
    computed.update(catalog_totals(errors))

    for key, expected in EXPECTED.items():
        if key in computed and computed[key] != expected:
            fail(errors, f"{key}: computed {computed[key]}, expected {expected}")

    # The 02_INDEX count table must state each verified figure.
    index_text = INDEX.read_text(encoding="utf-8")
    section = re.search(
        r"(?ms)^## 2\. Counts\s*$\n(.*?)(?=^## |\Z)", index_text
    )
    if not section:
        fail(errors, "02_INDEX.md: no '## 2. Counts' section")
    else:
        risks_text = (ROOT / "06_CONTRACTS_AND_RISKS.md").read_text(encoding="utf-8")
        computed["risks"] = len(
            [line for line in risks_text.splitlines() if re.match(r"^\| R\d+", line)]
        )
        computed["seams"] = len(
            re.findall(r"(?m)^## \d+\. .*contract\s*$", risks_text)
        )
        table = {
            "Markdown files in this set": "files",
            "Committed roadmap items": "committed",
            "Backlog embellishment items": "backlog",
            "Total numbered items": "items",
            "Decisions": "decisions",
            "Risks": "risks",
            "Seams": "seams",
            "Volumes": "volumes",
            "Research questions": "questions",
        }
        found = set()
        for line in section.group(1).splitlines():
            if not line.strip().startswith("|"):
                continue
            cells = [c.strip() for c in line.strip().strip("|").split("|")]
            if len(cells) < 2:
                continue
            label = cells[0].strip("*")
            key = table.get(label)
            if not key:
                continue
            found.add(key)
            value = number(cells[1].replace("*", ""))
            expected = computed.get(key, EXPECTED.get(key))
            if value != expected:
                fail(
                    errors,
                    f"02_INDEX.md: {label} says {value}, expected {expected}",
                )
        for key, label in (
            ("files", "Markdown files in this set"),
            ("committed", "Committed roadmap items"),
            ("backlog", "Backlog embellishment items"),
            ("items", "Total numbered items"),
            ("decisions", "Decisions"),
            ("risks", "Risks"),
            ("seams", "Seams"),
            ("volumes", "Volumes"),
            ("questions", "Research questions"),
        ):
            if key not in found:
                fail(errors, f"02_INDEX.md: count table omits '{label}'")

    # Quoted claims anywhere in the set must agree with the computed figures.
    for path in md_files():
        rel = path.relative_to(ROOT)
        catalog_doc = str(rel) in TOTAL_DOCS
        for lineno, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            patterns = CLAIMS + (CATALOG_CLAIMS if catalog_doc else ())
            for pattern, key in patterns:
                for raw in pattern.findall(line):
                    value = float(raw.replace(",", "")) if "." in raw else number(raw)
                    expected = EXPECTED[key]
                    if value != expected:
                        fail(
                            errors,
                            f"{rel}:{lineno}: claims {raw} {key}, expected {expected}",
                        )
            for match in SLASH_RE.finditer(line):
                for raw, key in zip(match.groups(), ("files", "items", "volumes", "projects")):
                    value = number(raw)
                    if value != EXPECTED[key]:
                        fail(
                            errors,
                            f"{rel}:{lineno}: '{raw}' {key}, expected {EXPECTED[key]}",
                        )

    # The current split must appear as 729 committed + 1,180 backlog together.
    split = re.compile(r"1,909[^\n]*729 committed[^\n]*1,180 backlog")
    if not split.search(index_text):
        master = (ROOT / "00_MASTER_PLAN.md").read_text(encoding="utf-8")
        if not split.search(master):
            fail(errors, "no document states '1,909 ... 729 committed, 1,180 backlog'")

    total = EXPECTED["items"]
    computed["items"] = total
    computed["committed"] = EXPECTED["committed"]
    computed["backlog"] = EXPECTED["backlog"]
    return computed


def check_superseded(errors: list[str]) -> int:
    checked = 0
    for rel in SUPERSEDED:
        path = REPO / rel
        if not path.exists():
            fail(errors, f"{rel}: superseded layer is missing")
            continue
        checked += 1
        text = path.read_text(encoding="utf-8")
        head = "\n".join(text.splitlines()[:15]).lower()
        if "documentation/00_master_plan.md" not in head:
            fail(errors, f"{rel}: banner does not name documentation/00_MASTER_PLAN.md")
        if not any(marker in head for marker in SUPERSEDED_MARKERS):
            fail(errors, f"{rel}: banner does not mark the file historical/superseded")
        lines = text.splitlines()
        for index, line in enumerate(lines):
            if historical_pin(lines, index):
                continue
            for match in POINT_RELEASE_RE.finditer(line):
                if match.group(1) != "8":
                    fail(
                        errors,
                        f"{rel}:{index + 1}: still states {match.group(0)} as the live "
                        "Debian pin (current is 13.8)",
                    )
        for lineno, line in enumerate(text.splitlines(), 1):
            if re.match(r"^\|\s*(Design\s+)?Priority\s*\|", line, re.IGNORECASE):
                if "historical" not in line.lower():
                    fail(
                        errors,
                        f"{rel}:{lineno}: priority table is not labelled historical",
                    )
    return checked


def check_checklists(errors: list[str]) -> None:
    register = (ROOT / "01_PROJECT_REGISTER.md").read_text(encoding="utf-8")
    projects = {
        match.group(1)
        for match in re.finditer(
            r"^\|\s*\*\*([A-Z][A-Z0-9-]+)\*\*\s*\|", register, re.MULTILINE
        )
    }
    checklist = (ROOT / "08_PROJECT_CHECKLISTS.md").read_text(encoding="utf-8")
    listed = {
        match.group(1)
        for match in re.finditer(
            r"^##\s*([A-Z][A-Z0-9-]+)\s+—\s+", checklist, re.MULTILINE
        )
    }
    for project in sorted(projects - listed):
        fail(errors, f"08_PROJECT_CHECKLISTS.md: no checklist for {project}")
    for project in sorted(listed - projects):
        fail(errors, f"08_PROJECT_CHECKLISTS.md: {project} is not a registered project")


def check_changelog(errors: list[str]) -> None:
    text = (ROOT / "00_MASTER_PLAN.md").read_text(encoding="utf-8")
    section = re.search(r"(?ms)^## 8\. Change log\s*$(.*)\Z", text)
    if not section:
        fail(errors, "00_MASTER_PLAN.md: no '## 8. Change log' section")
        return
    versions = [
        (int(major), int(minor))
        for major, minor in re.findall(
            r"^\| \d{4}-\d{2}-\d{2} \| v(\d+)\.(\d+)", section.group(1), re.MULTILINE
        )
    ]
    if versions != sorted(versions):
        fail(errors, "00_MASTER_PLAN.md: change-log rows are not in version order")


def check_os_fusion(errors: list[str]) -> None:
    master = (ROOT / "00_MASTER_PLAN.md").read_text(encoding="utf-8")
    gates = (ROOT / "04_GATES.md").read_text(encoding="utf-8")
    next_steps = (ROOT / "07_NEXT_STEPS.md").read_text(encoding="utf-8")
    overview = (ROOT / "volumes/V01_OPERATING_SYSTEMS/V01.00_OVERVIEW.md").read_text(
        encoding="utf-8"
    )
    fusion = (ROOT / "volumes/V01_OPERATING_SYSTEMS/V01.05_FUSION_LATER.md").read_text(
        encoding="utf-8"
    )

    for needle, label in (
        ("Linux is the first track", "master plan names Linux as the first track"),
        ("Fusion waits for Linux", "master plan defers fusion until Linux"),
    ):
        if needle not in master:
            fail(errors, f"00_MASTER_PLAN.md: missing '{needle}' ({label})")

    priority_rows = {}
    for line in master.splitlines():
        match = re.match(r"^\|\s*\*\*(P[0-4])\*\*\s*\|\s*(.*?)\s*\|", line)
        if match:
            priority_rows[match.group(1)] = match.group(2)
    if "Linux" not in priority_rows.get("P0", ""):
        fail(errors, "00_MASTER_PLAN.md: P0 row is not Linux")
    if "Android" not in priority_rows.get("P3", "") or "Windows" not in priority_rows.get(
        "P3", ""
    ):
        fail(errors, "00_MASTER_PLAN.md: P3 row does not hold Android and Windows")
    if "Fusion" not in priority_rows.get("P4", ""):
        fail(errors, "00_MASTER_PLAN.md: P4 row is not fusion")

    project_rows = [
        line
        for line in gates.splitlines()
        if re.match(r"^\|\s*(OS-LINUX|OS-ANDROID|OS-WINDOWS|OS-FUSION)\s*\|", line)
    ]
    if not project_rows or "OS-LINUX" not in project_rows[0]:
        fail(errors, "04_GATES.md: the per-project table does not start with OS-LINUX")

    first_step = re.search(r"(?m)^## Step 1\b.*$", next_steps)
    if not first_step or "Linux" not in first_step.group(0):
        fail(errors, "07_NEXT_STEPS.md: Step 1 is not the Linux build host")

    for needle in ("Linux is at E4", "one other track"):
        if needle not in fusion:
            fail(errors, f"V01.05: fusion precondition missing '{needle}'")

    if "**Priority: P0.**" not in overview:
        fail(errors, "V01.00: the operations volume is not marked P0")

    os_blocks = {
        "V01.04_OS_WINDOWS_ROADMAP.md": "P3",
        "V01.09_OS_ANDROID_ROADMAP.md": "P3",
    }
    for name, expected in os_blocks.items():
        path = ROOT / "volumes" / "V01_OPERATING_SYSTEMS" / name
        head = "\n".join(path.read_text(encoding="utf-8").splitlines()[:5])
        if not re.search(rf"\*\*Priority:\*\*\s*{expected}\b", head):
            fail(errors, f"{name}: priority is not {expected} (Linux-first ruling)")
        if "Linux" not in head:
            fail(errors, f"{name}: the opening does not defer to Linux")


def check_pin(errors: list[str]) -> None:
    """Only 13.8 may be the live point pin; older point releases are history."""
    for path in md_files():
        if path.name == "05_DECISIONS.md":
            continue
        lines = path.read_text(encoding="utf-8").splitlines()
        for index, line in enumerate(lines):
            if historical_pin(lines, index):
                continue
            if re.search(r"\b13\.7\b", line):
                fail(
                    errors,
                    f"{path.relative_to(ROOT)}:{index + 1}: Debian 13.7 appears outside previous/historical context",
                )
            for match in POINT_RELEASE_RE.finditer(line):
                if match.group(1) != "8":
                    fail(
                        errors,
                        f"{path.relative_to(ROOT)}:{index + 1}: {match.group(0)} appears "
                        "outside previous/historical context (current pin is 13.8)",
                    )
    for name in (
        "00_MASTER_PLAN.md",
        "04_GATES.md",
        "07_NEXT_STEPS.md",
        "README.md",
        "volumes/V01_OPERATING_SYSTEMS/V01.01_DISTRO_RECOMMENDATION.md",
        "volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md",
        "volumes/V01_OPERATING_SYSTEMS/V01.08_BUILD_HOST_RUNBOOK.md",
    ):
        if "13.8" not in (ROOT / name).read_text(encoding="utf-8"):
            fail(errors, f"{name}: does not state the current Debian 13.8 pin")


def main() -> int:
    errors: list[str] = []
    links, anchored = check_links(errors)
    size_files, largest, largest_bytes = check_sizes(errors)
    files, items, backlog, backlog_actual = check_volumes(errors)
    computed = check_counts(errors)
    superseded = check_superseded(errors)
    check_checklists(errors)
    check_changelog(errors)
    check_os_fusion(errors)
    check_pin(errors)

    total_files = len(md_files())
    if total_files != EXPECTED["files"]:
        fail(errors, f"files: {total_files}, expected {EXPECTED['files']}")
    if items != EXPECTED["items"]:
        fail(errors, f"items: {items}, expected {EXPECTED['items']}")
    if backlog != EXPECTED["backlog"]:
        fail(errors, f"backlog items: {backlog}, expected {EXPECTED['backlog']}")
    if items - backlog != EXPECTED["committed"]:
        fail(
            errors,
            f"committed items: {items - backlog}, expected {EXPECTED['committed']}",
        )

    if errors:
        print(f"FAIL estate-check ({len(errors)} problem(s))")
        for error in errors:
            print(f"  - {error}")
        return 1

    print(
        f"PASS links: {links} internal links resolve ({anchored} with anchors)"
    )
    print(
        f"PASS sizes: {size_files} files within the {MAX_FILE_BYTES:,}-byte guard "
        f"(largest {largest}, {largest_bytes:,} bytes)"
    )
    backlog_sum = sum(backlog_actual.values())
    backlog_sequence = "/".join(str(backlog_actual.get(name, 0)) for name in BACKLOG_II)
    print(
        "PASS volumes: "
        f"{EXPECTED['volumes']} volumes, {files} volume files ({len(md_files())} total), "
        f"backlog II {backlog_sum}/{sum(BACKLOG_II.values())} ({backlog_sequence})"
    )
    print(
        "PASS counts: "
        f"{items} items = {items - backlog} committed + {backlog} backlog; "
        f"{computed['projects']} projects; {computed['volumes']} volumes; "
        f"{computed['decisions']} decisions; {computed['questions']} questions; "
        f"{computed['modules']:.0f} modules; {computed['lessons']:.0f} lessons; "
        f"{computed['hours']:.1f} hours; {computed['tests']} tests"
    )
    print(
        f"PASS superseded: {superseded} layers banner-ed; no live sub-13.8 pin "
        "or unlabelled priority table"
    )
    print("PASS os-fusion: Linux-first, separate tracks, fusion after E4/E3")
    print("OK estate-check")
    return 0


if __name__ == "__main__":
    sys.exit(main())
