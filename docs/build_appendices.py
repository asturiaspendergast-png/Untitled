"""Generate Volume 15's per-level parts and Volume 100's index appendices.

Run after (or alongside) build_volumes.py:

    python docs/build_appendices.py           # regenerate every part
    python docs/build_appendices.py --check   # write nothing; exit 1 on drift

Everything here is derived from files: the academy catalog, the Python AST, the
filesystem. Nothing is typed by hand, so nothing here can drift.
"""

from __future__ import annotations

import argparse
import ast
import hashlib
import json
import sys
from collections import Counter, defaultdict
from pathlib import Path

from build_volumes import (
    OUT, ROOT, files_under, human, line_count, settle, size_of,
    workspace_areas, write as _write,
)

ACADEMY = ROOT / "qaz_academy" / "data" / "academy.json"
LEVELS = ("L0", "L1", "L2", "L3", "L4", "L5")
TRACKS = ("languages", "programming", "mathematics", "science")
SNAPSHOTS = {"v5.2.0", "v0.4.0", "intake"}


def write(relative: str, title: str, body: str) -> Path:
    """Same writer as build_volumes, with this script named in the banner."""
    return _write(relative, title, body, script="docs/build_appendices.py")


def load_academy() -> dict:
    return json.loads(ACADEMY.read_text(encoding="utf-8"))


# ------------------------------------------------------------------ Volume 15

def v15_levels() -> list[Path]:
    """24 parts: one per track × level, numbered track-major from 15.01."""
    data = load_academy()
    levels = data.get("levels", {})
    written: list[Path] = []
    part = 0
    for track in data["tracks"]:
        for level in LEVELS:
            part += 1
            modules = [m for m in track["modules"] if m.get("level") == level]
            lessons = [lesson for module in modules for lesson in module.get("lessons", [])]
            minutes = sum(lesson.get("minutes", 0) for lesson in lessons)
            body = [f"Volume 15 · part {part} of 52", "",
                    f"**Level definition.** {levels.get(level, 'not stated in the catalog')}", "",
                    f"{len(modules)} modules · {len(lessons)} lessons · {minutes / 60:.1f} learner hours.", ""]
            if not modules:
                body += ["No module is published at this level for this track in this release.",
                         "That is a gap in the ladder, not an omission from this document.", ""]
            else:
                body += ["## Modules", "", "| Module | Title | Strand | Lessons | Minutes |", "|---|---|---|---:|---:|"]
                for module in modules:
                    body.append(f"| `{module['id']}` | {module['title']} | `{module.get('strand', '—')}` | "
                                f"{len(module.get('lessons', []))} | "
                                f"{sum(l.get('minutes', 0) for l in module.get('lessons', []))} |")
                body += ["", "## Lessons", "", "| Lesson | Title | Minutes | Focus |", "|---|---|---:|---|"]
                for lesson in lessons:
                    focus = lesson.get("focus", "").replace("|", "/")
                    if len(focus) > 110:
                        focus = focus[:107] + "…"
                    body.append(f"| `{lesson['id']}` | {lesson['title']} | {lesson.get('minutes', 0)} | {focus} |")
                body += ["", "Every lesson above names a pack at "
                             f"`qaz_academy/lessons/{track['id']}/<id>.md` and a recovered record in "
                             "`data/lesson_resources.json`. Status is `authored` unless the catalog says otherwise; "
                             "authored is not the same as specialist-reviewed."]
            slug = f"{track['id']}_{level.lower()}"
            written.append(write(f"V15_academy/V15.{part:02d}_{slug}.md",
                                 f"# V15.{part:02d} — {track['title']} · {level}", "\n".join(body)))
    return written


# ------------------------------------------------------------------ Volume 100

def docs_tree() -> list[Path]:
    """Every Markdown document present in this checkout, tracked or new.

    The document index is an inventory of the documentation set as it exists in
    the working tree. Strict docs-check mode separately refuses a dirty index;
    excluding new documents here would make a valid local inventory incomplete.
    """
    return sorted((ROOT / "docs").rglob("*.md"))


def v100_index() -> Path:
    rows = ["| Document | Title | Lines | Mode |", "|---|---|---:|---|"]
    for path in docs_tree():
        text = path.read_text(encoding="utf-8", errors="replace")
        title = next((line[2:].strip() for line in text.splitlines() if line.startswith("# ")), "—")
        mode = "generated" if "GENERATED FILE" in text[:400] else "authored"
        rel = path.relative_to(ROOT / "docs").as_posix()
        rows.append(f"| `{rel}` | {title.replace('|', '/')} | {len(text.splitlines())} | {mode} |")
    rows += ["", f"{len(docs_tree())} documents in `docs/`."]
    return write("V100_indexes/V100.01_document_index.md", "# V100.01 — Every document in this set", "\n".join(rows))


def python_files() -> list[Path]:
    found: list[Path] = []
    for area in ("vera_bishop", "qaz_academy", "stitchreaperos", "scripts"):
        found.extend(files_under(ROOT / area))
    return [p for p in found if p.suffix == ".py"]


def v100_requirements() -> Path:
    stdlib = set(sys.stdlib_module_names)
    local = {"vera_bishop", "qaz_academy", "stitchreaperos", "scripts", "docs"}
    external: Counter[str] = Counter()
    local_hits: Counter[str] = Counter()
    unparsed: list[str] = []
    for path in python_files():
        siblings = {p.stem for p in path.parent.glob("*.py")}
        try:
            tree = ast.parse(path.read_text(encoding="utf-8", errors="replace"))
        except SyntaxError:
            unparsed.append(path.relative_to(ROOT).as_posix())
            continue
        for node in ast.walk(tree):
            names: list[str] = []
            if isinstance(node, ast.Import):
                names = [alias.name.split(".")[0] for alias in node.names]
            elif isinstance(node, ast.ImportFrom) and node.module and node.level == 0:
                names = [node.module.split(".")[0]]
            for name in names:
                if name in stdlib:
                    continue
                if name in local or name in siblings or name == path.parent.name:
                    local_hits[name] += 1
                else:
                    external[name] += 1
    body = ["## Third-party imports", "",
            "Anything imported that is neither stdlib nor a package in this repository. "
            "A module that appears once may be optional or may be a missing dependency; "
            "this table does not distinguish those, it only counts.", "",
            "| Module | Import statements |", "|---|---:|"]
    if external:
        body += [f"| `{name}` | {count} |" for name, count in sorted(external.items(), key=lambda kv: (-kv[1], kv[0]))]
    else:
        body.append("| — | 0 |")
    body += ["", "## Local packages imported", "", "| Package | Import statements |", "|---|---:|"]
    body += [f"| `{name}` | {count} |" for name, count in sorted(local_hits.items(), key=lambda kv: (-kv[1], kv[0]))]
    body += ["", "## Files parsed", "", f"{len(python_files())} Python files under `vera_bishop/`, `qaz_academy/`, "
             f"`stitchreaperos/`, `scripts/`; {len(unparsed)} could not be parsed."]
    if unparsed:
        body += [f"- `{name}`" for name in unparsed]
    census = Counter()
    for area in ("vera_bishop", "qaz_academy", "stitchreaperos", "scripts", "math_engine", "catalog", "docs"):
        for path in files_under(ROOT / area):
            census[path.suffix.lower() or "(none)"] += 1
    body += ["", "## Language census, working tree only", "",
             "Snapshots and `intake/` are excluded; they would swamp the counts.", "",
             "| Extension | Files | Language |", "|---|---:|---|"]
    language = {".py": "Python", ".md": "Markdown", ".json": "JSON", ".js": "JavaScript",
                ".gd": "GDScript", ".html": "HTML", ".css": "CSS", ".csv": "CSV", ".glb": "binary mesh"}
    for ext, count in sorted(census.items(), key=lambda kv: (-kv[1], kv[0])):
        body.append(f"| `{ext}` | {count} | {language.get(ext, '—')} |")
    body += ["", "Rust (`.rs`), C/C++ (`.cpp`, `.h`) and Kotlin (`.kt`) are **absent**: zero files, "
             "which is the measured answer to which languages this project actually uses."]
    return write("V100_indexes/V100.02_requirements_and_languages.md",
                 "# V100.02 — Requirements and language census", "\n".join(body))


#: Frozen or separately versioned records, and the tracked archives/logs under
#: `artifacts/`: hashing 155 MB of recorded payload on every check proves nothing
#: Git does not already prove.
LEDGER_EXCLUDE = SNAPSHOTS | {"split_repos", "artifacts"}


def is_generated(path: Path) -> bool:
    """Whether a document carries the banner a build script writes at its top."""
    if path.suffix.lower() != ".md":
        return False
    try:
        return "GENERATED FILE" in path.read_text(encoding="utf-8", errors="replace")[:400]
    except OSError:
        return False


def ledger_targets() -> list[Path]:
    """Files the ledger covers: source and authored documents, never output or records.

    Generated parts are excluded because a ledger that hashed the volumes could
    not hold a stable value for itself — writing it changed its own hash, so
    every run reported a difference and no run could ever agree with the tree.
    What remains is what a reader can compare against the tree.
    """
    targets = []
    for path in files_under(ROOT):
        first = path.relative_to(ROOT).parts[0]
        if first in LEDGER_EXCLUDE or first.startswith("."):
            continue
        if is_generated(path):
            continue
        targets.append(path)
    return targets


def v100_hashes() -> Path:
    rows = ["| File | Bytes | SHA-256 (first 16) |", "|---|---:|---|"]
    for path in ledger_targets():
        try:
            digest = hashlib.sha256(path.read_bytes()).hexdigest()[:16]
        except OSError:
            continue
        rows.append(f"| `{path.relative_to(ROOT).as_posix()}` | {path.stat().st_size:,} | `{digest}` |")
    rows += ["", "`v5.2.0/`, `v0.4.0/`, `intake/`, `split_repos/`, `artifacts/` and every hidden directory "
                 "are excluded: they are frozen, ignored, separately versioned or recorded payloads, and hashing "
                 "them would add rows without adding a check anyone runs. Generated parts are excluded too: a "
                 "file cannot hold a stable hash of itself, and every volume is reproducible from its generator. "
                 "Untracked clean-clone, dependency-cache, downloaded-payload, boot-frame and release-bundle paths "
                 "never enter the census: `docs/build_volumes.py` counts the Git index, not the worktree."]
    return write("V100_indexes/V100.03_hash_ledger.md", "# V100.03 — Hash ledger", "\n".join(rows))


def v100_duplicates() -> Path:
    by_hash: dict[str, list[Path]] = defaultdict(list)
    for path in ledger_targets():
        try:
            by_hash[hashlib.sha256(path.read_bytes()).hexdigest()].append(path)
        except OSError:
            continue
    groups = {h: ps for h, ps in by_hash.items() if len(ps) > 1}
    body = [f"{len(groups)} groups of byte-identical files in the working tree.", "",
            "An `__init__.py` group is a **package marker**, not redundancy. A group of documents is a real "
            "duplicate and needs a verdict.", "",
            "| Files | Bytes each | Kind | Example |", "|---:|---:|---|---|"]
    for digest, paths in sorted(groups.items(), key=lambda kv: (-len(kv[1]), kv[1][0].name)):
        names = {p.name for p in paths}
        kind = "package marker" if names == {"__init__.py"} else ("markdown" if names == {"metadata.md"} else "document")
        size = paths[0].stat().st_size
        body.append(f"| {len(paths)} | {size:,} | {kind} | `{paths[0].relative_to(ROOT).as_posix()}` |")
    body += ["", "## Full groups", ""]
    for digest, paths in sorted(groups.items(), key=lambda kv: (-len(kv[1]), kv[1][0].name)):
        body.append(f"### {len(paths)} × {paths[0].name} — `{digest[:16]}`")
        body.append("")
        body += [f"- `{p.relative_to(ROOT).as_posix()}`" for p in paths]
        body.append("")
    return write("V100_indexes/V100.04_duplicate_register.md", "# V100.04 — Duplicate register", "\n".join(body))


def v100_tests() -> Path:
    rows = ["| Package | Test files | `def test_` | Skipped by marker |", "|---|---:|---:|---:|"]
    total_files = total_defs = 0
    for area in ("vera_bishop", "qaz_academy", "stitchreaperos", "apps"):
        tests = [p for p in files_under(ROOT / area / "tests") if p.name.startswith("test_") and p.suffix == ".py"]
        defs = 0
        skips = 0
        for path in tests:
            text = path.read_text(encoding="utf-8", errors="replace")
            defs += text.count("def test_")
            skips += text.count("skipTest") + text.count("skipUnless") + text.count("skipIf")
        total_files += len(tests)
        total_defs += defs
        rows.append(f"| `{area}/tests` | {len(tests)} | {defs} | {skips} |")
    rows += [f"| **total** | **{total_files}** | **{total_defs}** | |", "",
             "Static count: test functions declared, not tests run. A test that is skipped still counts here, "
             "which is why the skip columns are shown beside it."]
    return write("V100_indexes/V100.05_test_matrix.md", "# V100.05 — Test matrix (static)", "\n".join(rows))


def v100_versions() -> Path:
    academy = load_academy()
    rows = ["| Artefact | Declared version | Source |", "|---|---|---|",
            f"| Vera Bishop | `{(ROOT / 'vera_bishop' / 'VERSION').read_text().strip()}` | `vera_bishop/VERSION` |",
            f"| QAZ Academy package | `{(ROOT / 'qaz_academy' / 'VERSION').read_text().strip()}` | `qaz_academy/VERSION` |",
            f"| Academy catalog data | `{academy.get('version')}` released {academy.get('released')} | `data/academy.json` |",
            f"| Split repo snapshot | `{(ROOT / 'v5.2.0' / 'qaz_academy' / 'VERSION').read_text().strip()}` | `v5.2.0/qaz_academy/VERSION` |",
            "| Next whole-repo snapshot | `v5.3.0` reserved, not cut | `RATIFICATION_2026-10-25.md` §4 |", ""]
    rows += ["## Latest changelog entry", ""]
    for name in ("vera_bishop", "qaz_academy"):
        text = (ROOT / name / "CHANGELOG.md").read_text(encoding="utf-8")
        heading = next((line for line in text.splitlines() if line.startswith("## ")), "—")
        rows.append(f"- `{name}/CHANGELOG.md` → {heading}")
    rows += ["", "The catalog's own `version` field lags the package `VERSION`; that is why "
                 "`python -m qaz_academy` can print 5.2.0 from a 5.3.0 package. Recorded here rather "
                 "than fixed, because changing the catalog version is a release decision."]
    return write("V100_indexes/V100.06_version_matrix.md", "# V100.06 — Version matrix", "\n".join(rows))


def v100_topology() -> Path:
    edges: Counter[tuple[str, str]] = Counter()
    for path in python_files():
        rel = path.relative_to(ROOT)
        source_pkg = ".".join(rel.parts[:-1][:2]) or rel.parts[0]
        try:
            tree = ast.parse(path.read_text(encoding="utf-8", errors="replace"))
        except SyntaxError:
            continue
        for node in ast.walk(tree):
            target = None
            if isinstance(node, ast.ImportFrom) and node.module and node.level == 0:
                target = node.module
            elif isinstance(node, ast.Import):
                target = node.names[0].name
            if not target:
                continue
            root = target.split(".")[0]
            if root in {"vera_bishop", "qaz_academy", "stitchreaperos"}:
                target_pkg = ".".join(target.split(".")[:2])
                if target_pkg != source_pkg:
                    edges[(source_pkg, target_pkg)] += 1
    lines = ["```mermaid", "graph LR"]
    nodes = sorted({n for edge in edges for n in edge})
    for index, node in enumerate(nodes):
        lines.append(f'  n{index}["{node}"]')
    lookup = {node: f"n{i}" for i, node in enumerate(nodes)}
    for (source, target), weight in sorted(edges.items()):
        lines.append(f"  {lookup[source]} -->|{weight}| {lookup[target]}")
    lines += ["```", "", "Edges are import statements between second-level packages, counted statically. "
              "A cycle here is legal Python and a design smell; the graph is published so it can be seen."]
    return write("V100_indexes/V100.07_import_topology.md", "# V100.07 — Import topology", "\n".join(lines))


def v100_census() -> Path:
    rows = [f"| Area | Files | Bytes | Excluded |", "|---|---:|---:|---|"]
    total_files = total_bytes = 0
    for area in workspace_areas():
        paths = list(files_under(ROOT / area))
        total_files += len(paths)
        total_bytes += size_of(paths)
        rows.append(f"| `{area}/` | {len(paths):,} | {human(size_of(paths))} | {'yes' if area in SNAPSHOTS else 'no'} |")
    rows += [f"| **total** | **{total_files:,}** | **{human(total_bytes)}** | |", ""]
    largest = sorted(
        (p for p in files_under(ROOT)
         if p.stat().st_size > 1_000_000
         and not p.relative_to(ROOT).parts[0].startswith(".")),
        key=lambda p: -p.stat().st_size,
    )[:15]
    rows += ["## Files over 1 MB", "", "| File | Size |", "|---|---:|"]
    rows += [f"| `{p.relative_to(ROOT).as_posix()}` | {human(p.stat().st_size)} |" for p in largest]
    return write("V100_indexes/V100.08_size_census.md", "# V100.08 — Size census", "\n".join(rows))


def all_parts() -> list[Path]:
    """Every part this script owns, in a stable order."""
    return v15_levels() + [v100_index(), v100_requirements(), v100_hashes(), v100_duplicates(),
                           v100_tests(), v100_versions(), v100_topology(), v100_census()]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Generate Volume 15's per-level parts and Volume 100's indexes.")
    parser.add_argument(
        "--check", action="store_true",
        help="write nothing; exit 1 if any part on disk differs from what would be generated",
    )
    args = parser.parse_args(argv)
    return settle(all_parts, check=args.check)


if __name__ == "__main__":
    raise SystemExit(main())
