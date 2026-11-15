"""Generate the tree and file-index volumes from the working tree.

Deterministic by construction: sorted paths, no timestamps, no absolute paths.
Run from anywhere:

    python docs/build_volumes.py           # regenerate every part
    python docs/build_volumes.py --check   # write nothing; exit 1 on drift

Writes:
    docs/volumes/V03_trees/V03.01..06_*.md
    docs/volumes/V04_files/V04.01..08_*.md

The numbers in these volumes are the only numbers the estate has that cannot
drift, because they are recomputed from the tracked files every time. If a figure
here disagrees with a hand-written document, this one is right. Ignored and
untracked working-tree state is deliberately invisible: a clean checkout must
produce the same volumes as the machine that generated them.

``--check`` is what makes that claim testable rather than asserted: it renders
every part in memory, compares it byte for byte with what is on disk, and
reports the parts that are stale. It writes nothing, so running it can never
produce the difference it is complaining about — which is exactly what happened
before this flag existed, when ``--check`` regenerated the tree and returned 0
whether or not anything on disk still matched.
"""

from __future__ import annotations

import argparse
import fnmatch
import os
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "docs" / "volumes"
HEADER = (
    "> **GENERATED FILE — do not edit by hand.**\n"
    "> Produced by `{script}`; regenerate the whole set with `make docs`.\n"
    "> Counts are recomputed from Git-tracked files, so a disagreement with a\n"
    "> hand-written document is a defect in the hand-written document.\n"
)

SKIP = {".git", "__pycache__", "node_modules", ".pytest_cache", ".mypy_cache", ".ruff_cache"}

#: Generated output rebuilt on demand. A census is of the tree, not its artefacts,
#: and counting this made `make docs-check` fail as soon as `make export` had run.
DERIVED = {"build"}

#: Derived or ignored material that must not become evidence merely because it is
#: present in the worktree. Tracked artifacts stay in the ledger; these paths are
#: clean-clone/dependency caches, ignored downloads, generated boot frames, and the
#: untracked release bundle.
EXCLUDED = (
    "Untitled_everything_*.zip",
    "artifacts/.audit_deps",
    "artifacts/ci_clean_clone",
    "artifacts/verify/downloaded",
    "artifacts/verify/part*.md",
    "artifacts/verify/parts*.psv",
    "drive_dl",
    "vera_bishop/limbs/godot_project/os/assets/boot",
)

def _tracked_paths() -> set[str] | None:
    """Every path in Git's index, or ``None`` when this is not a checkout."""
    try:
        result = subprocess.run(
            ["git", "-C", str(ROOT), "ls-files", "-z", "--cached"],
            check=True,
            capture_output=True,
        )
    except (OSError, subprocess.CalledProcessError):
        return None
    return {
        item.decode("utf-8", "surrogateescape")
        for item in result.stdout.split(b"\0")
        if item
    }


#: The release census is a census of source, not of local scratch state.
TRACKED = _tracked_paths()
TRACKED_DIRS = set() if TRACKED is None else {
    "/".join(path.split("/")[:index])
    for path in TRACKED
    for index in range(1, path.count("/") + 1)
}


#: Set by :func:`set_writing`. ``--check`` turns every write off.
WRITE = True
#: Every part rendered this run, so check mode can compare without writing.
_RENDERED: list[tuple[Path, str]] = []


#: Files that exist only while a tool is running. Counting them makes a generated
#: inventory change with every read: SQLite writes ``-wal``/``-shm`` beside a
#: database, and a rebuild leaves its log and pid behind.
TRANSIENT_SUFFIXES = ("-wal", "-shm", "-journal", ".log", ".pid")


def is_transient(path: Path) -> bool:
    return path.name.endswith(TRANSIENT_SUFFIXES)


def is_excluded(path: Path) -> bool:
    """Whether *path* is derived/ignored material rather than evidence."""
    try:
        relative = path.relative_to(ROOT).as_posix()
    except ValueError:
        return False
    return any(
        fnmatch.fnmatch(relative, pattern)
        or relative == pattern
        or relative.startswith(pattern.rstrip("/") + "/")
        for pattern in EXCLUDED
    )


def is_tracked(path: Path) -> bool:
    """Whether *path* is in the index; without Git, keep the old filesystem census."""
    if TRACKED is None:
        return True
    try:
        relative = path.relative_to(ROOT).as_posix()
    except ValueError:
        return True
    return relative in TRACKED


def has_tracked_content(path: Path) -> bool:
    """Whether a file or any file below a directory is tracked."""
    if TRACKED is None:
        return True
    if path.is_file():
        return is_tracked(path)
    try:
        relative = path.relative_to(ROOT).as_posix().rstrip("/")
    except ValueError:
        return True
    return relative in TRACKED_DIRS


def files_under(base: Path, *, include_transient: bool = True):
    """Every tracked file under *base*, sorted, skipping caches and derived paths."""
    for dirpath, dirnames, filenames in os.walk(base):
        dirnames[:] = sorted(d for d in dirnames if d not in SKIP)
        if Path(dirpath).resolve() == ROOT.resolve():
            dirnames[:] = [d for d in dirnames if d not in DERIVED]
        dirnames[:] = [
            d for d in dirnames
            if not is_excluded(Path(dirpath) / d)
            and has_tracked_content(Path(dirpath) / d)
        ]
        for name in sorted(filenames):
            path = Path(dirpath) / name
            if not path.is_file():
                continue
            if not is_tracked(path):
                continue
            if is_excluded(path):
                continue
            if not include_transient and is_transient(path):
                continue
            yield path


def count_files(directory: Path, *, include_transient: bool = True) -> int:
    return sum(1 for _ in files_under(directory, include_transient=include_transient))


def size_of(paths) -> int:
    total = 0
    for path in paths:
        try:
            total += path.stat().st_size
        except OSError:
            pass
    return total


def human(n: int) -> str:
    if n < 1024:
        return f"{n:,} B"
    value = float(n)
    for unit in ("KB", "MB", "GB"):
        value /= 1024.0
        if value < 1024 or unit == "GB":
            return f"{value:,.1f} {unit}"
    return f"{value:.1f} GB"


def line_count(path: Path) -> int:
    try:
        return len(path.read_text(encoding="utf-8", errors="replace").splitlines())
    except OSError:
        return 0


def first_heading(path: Path) -> str:
    try:
        for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.startswith("# "):
                return line[2:].strip()
    except OSError:
        pass
    return "—"


def render_tree(base: Path, depth: int = 3, prefix: str = "") -> list[str]:
    out: list[str] = []
    try:
        entries = list(os.scandir(base))
    except OSError:
        return out
    entries = [e for e in entries if e.name not in SKIP and e.name not in DERIVED
               and not e.name.startswith(".") and not is_excluded(Path(e.path))
               and has_tracked_content(Path(e.path))]
    entries.sort(key=lambda e: (not e.is_dir(), e.name.lower()))
    for index, entry in enumerate(entries):
        last = index == len(entries) - 1
        connector = "└── " if last else "├── "
        if entry.is_dir():
            out.append(f"{prefix}{connector}{entry.name}/  ({count_files(Path(entry.path))} files)")
            if depth > 1:
                out.extend(render_tree(Path(entry.path), depth - 1, prefix + ("    " if last else "│   ")))
        else:
            out.append(f"{prefix}{connector}{entry.name}")
    return out


def compose(relative: str, title: str, body: str,
            script: str = "docs/build_volumes.py") -> tuple[Path, str]:
    """The exact bytes one part should contain, without touching the disk."""
    path = OUT / relative
    return path, f"{title}\n\n{HEADER.format(script=script)}\n{body.rstrip()}\n"


def write(relative: str, title: str, body: str, script: str = "docs/build_volumes.py") -> Path:
    """Render one part and, unless ``--check`` is in force, write it."""
    path, text = compose(relative, title, body, script)
    _RENDERED.append((path, text))
    if WRITE:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
    return path


def set_writing(enabled: bool) -> None:
    """Turn disk writes on or off. ``--check`` turns them off."""
    global WRITE
    WRITE = bool(enabled)


def drift() -> list[tuple[Path, str]]:
    """Every rendered part that does not match its file on disk, with the reason."""
    stale: list[tuple[Path, str]] = []
    for path, text in _RENDERED:
        try:
            on_disk = path.read_text(encoding="utf-8")
        except OSError:
            stale.append((path, "missing"))
            continue
        if on_disk != text:
            stale.append((path, "differs"))
    return stale


def report(written: list[Path]) -> int:
    """Compare every rendered part against the disk. Writes nothing."""
    relative = [path.relative_to(ROOT).as_posix() for path in written]
    stale = drift()
    for path, why in stale:
        print(f"{why:>8}  {path.relative_to(ROOT).as_posix()}")
    if stale:
        print(f"{len(stale)} of {len(relative)} parts are not what the generator would write.")
        print("Regenerate with `python docs/build_volumes.py` (or build_appendices.py).")
        return 1
    print(f"{len(relative)} parts current; nothing written")
    return 0


def settle(generate, *, check: bool, passes: int = 4) -> int:
    """Run ``generate`` until a pass changes nothing, then report.

    Two of the parts count ``docs/`` itself, so the first pass necessarily
    describes the tree as it stood *before* those parts were written. A second
    pass describes the tree they are now part of. The loop is bounded because a
    generator that does not converge should say so rather than spin.
    """
    if check:
        set_writing(False)
        _RENDERED.clear()
        return report(generate())

    stale: list[tuple[Path, str]] = []
    for attempt in range(1, passes + 1):
        set_writing(True)
        _RENDERED.clear()
        written = generate()
        # Compare against a *fresh* render of the tree the write just produced.
        # Comparing with what was written would compare a string to itself.
        set_writing(False)
        _RENDERED.clear()
        generate()
        stale = drift()
        if not stale:
            plural = "es" if attempt > 1 else ""
            print(f"wrote {len(written)} files in {attempt} pass{plural}")
            return 0

    set_writing(True)
    for path, why in stale:
        print(f"{why:>8}  {path.relative_to(ROOT).as_posix()}")
    print(f"not stable after {passes} passes: a generated part still disagrees with its input")
    return 1


# --------------------------------------------------------------------------- V03

def v03_trees() -> list[Path]:
    written: list[Path] = []

    sections = ["docs", "catalog", "qaz_academy", "vera_bishop", "stitchreaperos", "scripts",
                "math_engine", "deliverables", "archive_extract", "vera_src", "artifacts",
                "drive_dl", "intake", "v5.2.0", "v0.4.0"]
    tracked_files = list(files_under(ROOT))
    root_files = [p for p in tracked_files if p.parent == ROOT]
    top_dirs = sorted({
        p.relative_to(ROOT).parts[0]
        for p in tracked_files
        if p.parent != ROOT
    })
    visible = [ROOT / name for name in top_dirs
               if not name.startswith(".") and name not in DERIVED
               and not is_excluded(ROOT / name)]
    hidden = [ROOT / name for name in top_dirs
              if name.startswith(".") and not is_excluded(ROOT / name)]
    body = [f"Tracked working tree root: {len(root_files)} files, {len(visible)} visible "
            f"directories, {len(hidden)} hidden directories.", "", "```text"]
    for name in sections:
        path = ROOT / name
        if is_excluded(path):
            continue
        count = count_files(path)
        if count == 0:
            body.append(f"{name}/  (absent from the tracked tree)")
            continue
        body.append(f"{name}/  ({count} files)")
        body.extend(render_tree(path, depth=1, prefix=""))
    body.append("```")
    body += ["", "## Hidden directories", "", "| Directory | Files | Role |", "|---|---:|---|",
             f"| `.archive-staging/` | {count_files(ROOT / '.archive-staging')} | frozen 2026-10-24 archive |",
             f"| `.qaz_import/` | {count_files(ROOT / '.qaz_import')} | undecided staging (H05) |",
             f"| `.drive_refs/` | {count_files(ROOT / '.drive_refs')} | snapshot-only Drive extracts |",
             f"| `split_repos/` | {count_files(ROOT / 'split_repos')} | four independent repositories |"]
    written.append(write("V03_trees/V03.01_working_tree.md", "# V03.01 — The working tree", "\n".join(body)))

    body = ["```text", "vera_bishop/", *render_tree(ROOT / "vera_bishop", depth=3), "```"]
    body += ["", "Five markdown files in the whole package: `README.md`, `CHANGELOG.md`, `TREE.md`,",
             "`docs/MEMORY.md`, `docs/BODY.md`. Everything else is code, tests, assets or tools."]
    written.append(write("V03_trees/V03.02_vera_package_tree.md", "# V03.02 — `vera_bishop/`", "\n".join(body)))

    tracks = {t: count_files(ROOT / "qaz_academy" / "lessons" / t)
              for t in ("languages", "mathematics", "programming", "science")}
    body = ["```text", "qaz_academy/", *render_tree(ROOT / "qaz_academy", depth=2), "```", "",
            "## Lesson packs by track", "", "| Track | Packs |", "|---|---:|"]
    body += [f"| `{t}` | {n} |" for t, n in tracks.items()]
    body += [f"| **total** | **{sum(tracks.values())}** |", "",
             "The packs dominate the package by file count and are generated or hand-authored",
             "per the 13-part standard; they are data, not documentation."]
    written.append(write("V03_trees/V03.03_academy_tree.md", "# V03.03 — `qaz_academy/`", "\n".join(body)))

    body = ["```text", "stitchreaperos/", *render_tree(ROOT / "stitchreaperos", depth=3), "```"]
    written.append(write("V03_trees/V03.04_terminal_tree.md", "# V03.04 — `stitchreaperos/`", "\n".join(body)))

    docs = sorted((ROOT / "catalog").rglob("*.md"))
    body = ["```text", "catalog/", *render_tree(ROOT / "catalog", depth=2), "```", "",
            "## Every control document", "", "| Document | Lines | Title |", "|---|---:|---|"]
    for doc in docs:
        rel = doc.relative_to(ROOT).as_posix()
        body.append(f"| `{rel}` | {line_count(doc)} | {first_heading(doc)} |")
    body += ["", f"Total: {len(docs)} documents, {sum(line_count(d) for d in docs):,} lines."]
    written.append(write("V03_trees/V03.05_catalog_tree.md", "# V03.05 — `catalog/`", "\n".join(body)))

    body = ["## Frozen snapshots", "", "```text", "v5.2.0/", *render_tree(ROOT / "v5.2.0", depth=2), "```", "",
            "```text", "v0.4.0/", *render_tree(ROOT / "v0.4.0", depth=2), "```", "",
            "## Raw intake", "", "```text", "intake/", *render_tree(ROOT / "intake", depth=2), "```", "",
            "Snapshots are immutable by rule; `intake/` is git-ignored raw Drive material "
            "and is therefore absent from a clean tracked checkout."]
    written.append(write("V03_trees/V03.06_snapshots_and_intake.md", "# V03.06 — Snapshots and intake", "\n".join(body)))
    return written


# --------------------------------------------------------------------------- V04

def workspace_areas() -> list[str]:
    return sorted({
        p.relative_to(ROOT).parts[0]
        for p in files_under(ROOT)
        if p.parent != ROOT
        and not p.relative_to(ROOT).parts[0].startswith(".")
        and p.relative_to(ROOT).parts[0] != "split_repos"
        and p.relative_to(ROOT).parts[0] not in DERIVED
        and not is_excluded(p)
    })


def v04_files() -> list[Path]:
    written: list[Path] = []

    rows = []
    for area in workspace_areas():
        paths = list(files_under(ROOT / area))
        exts: dict[str, int] = {}
        for path in paths:
            exts[path.suffix.lower()] = exts.get(path.suffix.lower(), 0) + 1
        rows.append((area, len(paths), size_of(paths), exts))

    body = ["| Area | Files | Size | md | py | json | js | html |", "|---|---:|---:|---:|---:|---:|---:|---:|"]
    total_files = total_bytes = 0
    for area, count, size, exts in rows:
        total_files += count
        total_bytes += size
        body.append(f"| `{area}/` | {count:,} | {human(size)} | {exts.get('.md', 0)} | {exts.get('.py', 0)} | "
                    f"{exts.get('.json', 0)} | {exts.get('.js', 0)} | {exts.get('.html', 0)} |")
    body += [f"| **total** | **{total_files:,}** | **{human(total_bytes)}** | | | | | |", "",
             "Counts exclude `.git`, `__pycache__` and other caches. Sizes are file bytes on disk;",
             "they are not git object sizes and not compressed sizes."]
    written.append(write("V04_files/V04.01_summary_by_area.md", "# V04.01 — Summary by area", "\n".join(body)))

    def table(base_name: str, title: str, relative: str) -> Path:
        base = ROOT / base_name
        paths = list(files_under(base))
        rows = ["| File | Bytes | Lines |", "|---|---:|---:|"]
        for path in paths:
            rel = path.relative_to(base).as_posix()
            rows.append(f"| `{rel}` | {path.stat().st_size:,} | {line_count(path)} |")
        rows += ["", f"{len(paths)} files, {human(size_of(paths))}."]
        return write(relative, title, "\n".join(rows))

    written.append(table("vera_bishop", "# V04.02 — Every file in `vera_bishop/`",
                         "V04_files/V04.02_vera_bishop.md"))

    academy = ROOT / "qaz_academy"
    lesson_files = list(files_under(academy / "lessons"))
    lesson_set = set(lesson_files)
    other = [p for p in files_under(academy) if p not in lesson_set]
    body = ["## Lesson packs", "", "| Track | Files | Size |", "|---|---:|---:|"]
    for track in ("languages", "mathematics", "programming", "science"):
        track_dir = academy / "lessons" / track
        files = list(files_under(track_dir)) if track_dir.exists() else []
        body.append(f"| `{track}` | {len(files)} | {human(size_of(files))} |")
    body += [f"| **total** | **{len(lesson_files)}** | **{human(size_of(lesson_files))}** |", "",
             "## Everything else", "", "| File | Bytes | Lines |", "|---|---:|---:|"]
    for path in other:
        rel = path.relative_to(academy).as_posix()
        body.append(f"| `{rel}` | {path.stat().st_size:,} | {line_count(path)} |")
    body += ["", f"{len(other)} non-lesson files, {human(size_of(other))}."]
    written.append(write("V04_files/V04.03_qaz_academy.md", "# V04.03 — `qaz_academy/`", "\n".join(body)))

    written.append(table("stitchreaperos", "# V04.04 — Every file in `stitchreaperos/`",
                         "V04_files/V04.04_stitchreaperos.md"))

    body = []
    for area in ("scripts", "math_engine", "catalog"):
        paths = list(files_under(ROOT / area))
        body += [f"## `{area}/` — {len(paths)} files, {human(size_of(paths))}", "",
                 "| File | Bytes | Lines |", "|---|---:|---:|"]
        for path in paths:
            rel = path.relative_to(ROOT / area).as_posix()
            body.append(f"| `{rel}` | {path.stat().st_size:,} | {line_count(path)} |")
        body.append("")
    written.append(write("V04_files/V04.05_scripts_math_catalog.md",
                         "# V04.05 — `scripts/`, `math_engine/`, `catalog/`", "\n".join(body)))

    body = ["| Snapshot | Files | Size | md | py | Top-level directories |", "|---|---:|---:|---:|---:|---|"]
    for snap in ("v5.2.0", "v0.4.0"):
        base = ROOT / snap
        paths = list(files_under(base))
        md = sum(1 for p in paths if p.suffix == ".md")
        py = sum(1 for p in paths if p.suffix == ".py")
        dirs = sorted(p.name for p in base.iterdir() if p.is_dir() and not p.name.startswith("."))
        body.append(f"| `{snap}/` | {len(paths):,} | {human(size_of(paths))} | {md} | {py} | {', '.join(dirs)} |")
    body += ["", "Both snapshots carry the same zip and its checksum at their root. Neither is edited",
             "after release; a fix lands in the working tree or in a new snapshot."]
    written.append(write("V04_files/V04.06_snapshots.md", "# V04.06 — The frozen snapshots", "\n".join(body)))

    ignored = ["intake", "artifacts", ".archive-staging", "split_repos", ".qaz_import",
               ".drive_refs"]
    body = ["| Path | Files | Size | Git state |", "|---|---:|---:|---|"]
    states = {"intake": "ignored", "artifacts": "partly ignored", ".archive-staging": "ignored",
              "split_repos": "ignored (own remotes)", ".qaz_import": "untracked, undecided",
              ".drive_refs": "snapshot-only"}
    for name in ignored:
        paths = list(files_under(ROOT / name, include_transient=False))
        if not paths:
            body.append(f"| `{name}/` | 0 | — | absent from the tracked tree |")
            continue
        body.append(f"| `{name}/` | {len(paths):,} | {human(size_of(paths))} | {states.get(name, '—')} |")
    body += ["", "These roots hold ignored or separately versioned material. Counts here cover",
             "tracked files only, so a clean checkout can reproduce this table. Derived/cache roots are omitted."]
    written.append(write("V04_files/V04.07_ignored_areas.md", "# V04.07 — Ignored and untracked areas", "\n".join(body)))

    root_paths = {p.relative_to(ROOT).as_posix() for p in files_under(ROOT)}
    groups: dict[str, list[tuple[str, str]]] = {}
    for path in files_under(ROOT / "v5.2.0"):
        rel = path.relative_to(ROOT / "v5.2.0").as_posix()
        target = ROOT / rel
        if rel in root_paths:
            status = "same size" if target.stat().st_size == path.stat().st_size else "size differs"
        else:
            status = "missing at root"
        if status != "same size":
            area = rel.split("/")[0] if "/" in rel else "(files at snapshot root)"
            groups.setdefault(area, []).append((rel, status))
    body = ["A file that exists in the frozen `v5.2.0/` snapshot but not at the root is either",
            "deliberately retired or **not yet migrated**. This table counts both; the listing below",
            "names them so the difference can be decided one group at a time.", "",
            "| Snapshot area | Files not identical at root | Missing | Size differs |", "|---|---:|---:|---:|"]
    for area in sorted(groups):
        rows = groups[area]
        missing = sum(1 for _, s in rows if s == "missing at root")
        body.append(f"| `{area}/` | {len(rows)} | {missing} | {len(rows) - missing} |")
    body += ["", "## Missing at root", ""]
    for area in sorted(groups):
        missing = [rel for rel, s in groups[area] if s == "missing at root"]
        if not missing:
            continue
        body += [f"### `{area}/` — {len(missing)} missing", ""]
        shown = missing if len(missing) <= 25 else missing[:25]
        body += [f"- `{rel}`" for rel in shown]
        if len(missing) > len(shown):
            body.append(f"- … and {len(missing) - len(shown)} more in this area")
        body.append("")
    written.append(write("V04_files/V04.08_migration_gaps.md",
                         "# V04.08 — What the snapshot holds that the root does not", "\n".join(body)))
    return written


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate the V03 and V04 volumes.")
    parser.add_argument(
        "--check", action="store_true",
        help="write nothing; exit 1 if any part on disk differs from what would be generated",
    )
    args = parser.parse_args(argv)
    return settle(lambda: v03_trees() + v04_files(), check=args.check)


if __name__ == "__main__":
    raise SystemExit(main())
