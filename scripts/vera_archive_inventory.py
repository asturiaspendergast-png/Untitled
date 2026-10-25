#!/usr/bin/env python3
"""Inventory every archive in the repo: what is inside it, and what is a copy.

The recovered material arrived as ~50 zip files under several directory trees.
Reading them by hand produces the impression of hundreds of scattered scripts.
This tool answers, mechanically and repeatably, the only questions that matter
before any of it can be integrated:

* how many python files are there **in total**, and how many are **distinct**;
* which archives are the same tree under a different name (content signature);
* which modules are real code and which are interface stubs;
* which archives are corrupt, and which python version produced the bytecode.

Nothing is extracted, moved or executed. The archives are read only, and the
output is a single generated JSON file so `--check` can prove it is current.

Usage:
    python3 scripts/vera_archive_inventory.py            # write the JSON
    python3 scripts/vera_archive_inventory.py --check    # verify it is current
    python3 scripts/vera_archive_inventory.py --root .   # scan somewhere else
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
import zipfile
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUTDIR = ROOT / "catalog" / "metadata" / "vera_archive"
OUTFILE = OUTDIR / "inventory.json"
SCHEMA = 1

SKIP_DIRS = {".git", "node_modules", "__pycache__", ".pytest_cache"}

MODEL_SUFFIXES = (
    ".glb", ".gltf", ".fbx", ".obj", ".blend", ".vrm",
    ".dae", ".stl", ".3dm", ".usdz", ".mtl", ".abc",
)

#: CPython bytecode magic -> interpreter version. Only the ones that appear.
MAGIC = {
    3495: "3.11",
    3531: "3.12",
    3571: "3.13",
    3600: "3.14",
}

#: A module with this few code lines, or one that raises NotImplementedError,
#: is an interface declaration rather than an implementation.
STUB_LINES = 3

_COMMENT_OR_BLANK = re.compile(r"^\s*(?:#.*)?$")


def discover(root: Path) -> list[Path]:
    """Every .zip under root, in a stable order, skipping dependency trees."""
    found: list[Path] = []
    for path in root.rglob("*.zip"):
        parts = set(path.relative_to(root).parts)
        if parts & SKIP_DIRS:
            continue
        if path.is_file():
            found.append(path)
    return sorted(found, key=lambda p: str(p.relative_to(root)))


def code_lines(source: str) -> int:
    return sum(1 for line in source.splitlines() if not _COMMENT_OR_BLANK.match(line))


def magic_version(blob: bytes) -> str | None:
    if len(blob) < 4:
        return None
    return MAGIC.get(int.from_bytes(blob[:2], "little"))


def tree_signature(names: list[str]) -> str | None:
    """A stable fingerprint of an archive's file *layout*, ignoring its root.

    Two archives that ship the same kernel under `vera/` and
    `VERA_BISHOP_BUILD_211_RUNTIME_KERNEL/` share a signature, which is how a
    rename hides a duplicate.
    """
    if not names:
        return None
    stripped = []
    for name in names:
        parts = name.split("/")
        stripped.append("/".join(parts[1:]) if len(parts) > 1 else name)
    digest = hashlib.sha256("\n".join(sorted(stripped)).encode("utf-8"))
    return digest.hexdigest()[:16]


def read_archive(path: Path, root: Path) -> dict:
    rel = str(path.relative_to(root))
    record: dict = {
        "path": rel,
        "corrupt": False,
        "error": None,
        "entries": 0,
        "python": 0,
        "distinct_python": 0,
        "stub_python": 0,
        "code_lines": 0,
        "bytecode": 0,
        "bytecode_versions": [],
        "model_files": 0,
        "pdfs": 0,
        "texts": 0,
        "tree_signature": None,
    }
    try:
        archive = zipfile.ZipFile(path)
    except Exception as exc:  # a truncated or renamed file, not a zip
        record["corrupt"] = True
        record["error"] = f"{type(exc).__name__}: {exc}"
        return record

    with archive:
        names = [n for n in archive.namelist() if not n.endswith("/")]
        record["entries"] = len(names)
        record["tree_signature"] = tree_signature(names)

        hashes: set[str] = set()
        versions: Counter[str] = Counter()
        for name in names:
            lower = name.lower()
            if lower.endswith(MODEL_SUFFIXES):
                record["model_files"] += 1
            elif lower.endswith(".pdf"):
                record["pdfs"] += 1
            elif lower.endswith((".txt", ".md")):
                record["texts"] += 1

            if lower.endswith(".pyc"):
                record["bytecode"] += 1
                try:
                    version = magic_version(archive.read(name)[:4])
                except Exception:
                    version = None
                versions[version or "unknown"] += 1
                continue

            if not lower.endswith(".py"):
                continue

            try:
                blob = archive.read(name)
            except Exception:
                continue
            record["python"] += 1
            hashes.add(hashlib.sha256(blob).hexdigest())
            source = blob.decode("utf-8", "replace")
            lines = code_lines(source)
            record["code_lines"] += lines
            if "NotImplementedError" in source or lines <= STUB_LINES:
                record["stub_python"] += 1

        record["distinct_python"] = len(hashes)
        record["bytecode_versions"] = sorted(versions)
    return record


def build(root: Path) -> dict:
    archives = [read_archive(path, root) for path in discover(root)]

    # Content-level duplication: the same file text appearing in many archives.
    contents: dict[str, list[str]] = defaultdict(list)
    python_entries = 0
    for path in discover(root):
        try:
            archive = zipfile.ZipFile(path)
        except Exception:
            continue
        with archive:
            for name in archive.namelist():
                if not name.lower().endswith(".py"):
                    continue
                try:
                    blob = archive.read(name)
                except Exception:
                    continue
                python_entries += 1
                contents[hashlib.sha256(blob).hexdigest()].append(
                    f"{path.relative_to(root)}::{name}"
                )

    by_tree: dict[str, list[str]] = defaultdict(list)
    for record in archives:
        if record["tree_signature"]:
            by_tree[record["tree_signature"]].append(record["path"])

    duplicate_trees = [
        {"signature": sig, "archives": sorted(paths)}
        for sig, paths in sorted(by_tree.items())
        if len(paths) > 1
    ]

    valid = [a for a in archives if not a["corrupt"]]
    return {
        "schema": SCHEMA,
        "generated_by": "scripts/vera_archive_inventory.py",
        "archives_total": len(archives),
        "archives_readable": len(valid),
        "archives_corrupt": sorted(a["path"] for a in archives if a["corrupt"]),
        "python_entries": python_entries,
        "distinct_python": len(contents),
        "duplication_factor": round(python_entries / len(contents), 2) if contents else 0.0,
        "stub_python": sum(a["stub_python"] for a in valid),
        "code_lines_total": sum(a["code_lines"] for a in valid),
        "model_files_total": sum(a["model_files"] for a in valid),
        "bytecode_total": sum(a["bytecode"] for a in valid),
        "duplicate_trees": duplicate_trees,
        "distinct_trees": len(by_tree),
        "archives": archives,
    }


def render(data: dict) -> str:
    return json.dumps(data, indent=2, sort_keys=True, ensure_ascii=False) + "\n"


def summarise(data: dict, out=sys.stdout) -> None:
    print(f"archives            : {data['archives_readable']} readable, "
          f"{len(data['archives_corrupt'])} corrupt", file=out)
    print(f"python entries      : {data['python_entries']}", file=out)
    print(f"distinct python     : {data['distinct_python']}", file=out)
    print(f"duplication factor  : {data['duplication_factor']}x", file=out)
    print(f"stub-like modules   : {data['stub_python']}", file=out)
    print(f"code lines (summed) : {data['code_lines_total']:,}", file=out)
    print(f"distinct trees      : {data['distinct_trees']}", file=out)
    print(f"model files         : {data['model_files_total']}", file=out)
    print("", file=out)
    print(f"{'archive':<58} {'py':>4} {'uniq':>5} {'stub':>5} {'lines':>6}", file=out)
    for record in sorted(data["archives"], key=lambda r: r["path"]):
        label = Path(record["path"]).name
        if record["corrupt"]:
            print(f"{label:<58} {'CORRUPT':>4}  {record['error'][:40]}", file=out)
            continue
        print(f"{label:<58} {record['python']:>4} {record['distinct_python']:>5} "
              f"{record['stub_python']:>5} {record['code_lines']:>6}", file=out)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Inventory the recovered Vera archives.")
    parser.add_argument("--root", default=str(ROOT), help="directory to scan (default: repo root)")
    parser.add_argument("--check", action="store_true", help="verify the JSON is current")
    parser.add_argument("--quiet", action="store_true", help="write the file without printing a summary")
    args = parser.parse_args(argv)

    data = build(Path(args.root).resolve())
    body = render(data)

    if args.check:
        if not OUTFILE.exists():
            print(f"error: {OUTFILE.relative_to(ROOT)} does not exist", file=sys.stderr)
            return 1
        if OUTFILE.read_text(encoding="utf-8") != body:
            print(f"stale: {OUTFILE.relative_to(ROOT)} — re-run without --check", file=sys.stderr)
            return 1
        summarise(data, sys.stderr)
        print(f"{OUTFILE.relative_to(ROOT)} is current", file=sys.stderr)
        return 0

    OUTDIR.mkdir(parents=True, exist_ok=True)
    OUTFILE.write_text(body, encoding="utf-8")
    if not args.quiet:
        summarise(data)
        print(f"\nwrote {OUTFILE.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
