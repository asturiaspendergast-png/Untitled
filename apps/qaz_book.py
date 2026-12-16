"""QAZ Book — read the Juniper's Breeze rebuild in place.

The manuscript stays in ``split_repos/qaz-persona/juniper_breeze``. This app
only indexes and reads those files; it never copies or writes them.

    python3 -m apps.qaz_book list
    python3 -m apps.qaz_book read v1-01
    python3 -m apps.qaz_book search "Emily"
    python3 -m apps.qaz_book list --json
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
BOOK_ROOT = ROOT / "split_repos" / "qaz-persona" / "juniper_breeze"

# Explicit order. The filename alone is not trusted: Chapter One ships with the
# prologue in one file, and Volume Two uses a different prefix.
VOLUMES: dict[str, dict[str, Any]] = {
    "volume-1": {
        "title": "Volume One — Juniper's Breeze",
        "files": [
            ("v1-01", "PROLOGUE_AND_CHAPTER_ONE.md"),
            ("v1-02", "CHAPTER_TWO.md"),
            ("v1-03", "CHAPTER_THREE.md"),
            ("v1-04", "CHAPTER_FOUR.md"),
            ("v1-05", "CHAPTER_FIVE.md"),
            ("v1-06", "CHAPTER_SIX.md"),
            ("v1-07", "CHAPTER_SEVEN.md"),
            ("v1-08", "CHAPTER_EIGHT.md"),
            ("v1-09", "CHAPTER_NINE.md"),
            ("v1-10", "CHAPTER_TEN.md"),
        ],
    },
    "volume-2": {
        "title": "Volume Two — the dark-web descent",
        "files": [
            ("v2-01", "VOLUME_2_CHAPTER_ONE.md"),
            ("v2-02", "VOLUME_2_CHAPTER_TWO.md"),
            ("v2-03", "VOLUME_2_CHAPTER_THREE.md"),
            ("v2-04", "VOLUME_2_CHAPTER_FOUR.md"),
            ("v2-05", "VOLUME_2_CHAPTER_FIVE.md"),
            ("v2-06", "VOLUME_2_CHAPTER_SIX.md"),
            ("v2-07", "VOLUME_2_CHAPTER_SEVEN.md"),
            ("v2-08", "VOLUME_2_CHAPTER_EIGHT.md"),
            ("v2-09", "VOLUME_2_CHAPTER_NINE.md"),
            ("v2-10", "VOLUME_2_CHAPTER_TEN.md"),
            ("v2-11", "VOLUME_2_CHAPTER_ELEVEN.md"),
            ("v2-12", "VOLUME_2_CHAPTER_TWELVE.md"),
            ("v2-13", "VOLUME_2_CHAPTER_THIRTEEN.md"),
        ],
    },
    "volume-3": {
        "title": "Volume Three — the erased cohort",
        "files": [
            ("v3-01", "VOLUME_3_CHAPTER_ONE.md"),
            ("v3-02", "VOLUME_3_CHAPTER_TWO.md"),
            ("v3-03", "VOLUME_3_CHAPTER_THREE.md"),
            ("v3-04", "VOLUME_3_CHAPTER_FOUR.md"),
        ],
    },
}

EXTRAS = (
    ("series-bible", "JUNIPERS_BREEZE_SERIES_BIBLE.md"),
    ("volume-1-rebuild", "VOLUME_1_REBUILD.md"),
    ("volume-2-spine", "VOLUME_2_SPINE.md"),
    ("volume-3-spine", "VOLUME_3_SPINE.md"),
    ("educational-design", "EDUCATIONAL_DESIGN.md"),
    ("readme", "README.md"),
)

HEADING = re.compile(r"^\s*#\s+(.+?)\s*$", re.MULTILINE)
WORD = re.compile(r"[A-Za-z0-9']+")


class BookError(ValueError):
    """A chapter that cannot be read without guessing."""


def _title(path: Path) -> str:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError:
        return path.stem.replace("_", " ").title()
    match = HEADING.search(text)
    if match:
        return match.group(1).strip()
    return path.stem.replace("_", " ").title()


def _inside(path: Path) -> Path:
    resolved = path.resolve()
    if not resolved.is_relative_to(BOOK_ROOT.resolve()):
        raise BookError("chapter path escapes the book directory")
    return resolved


def chapters() -> list[dict[str, Any]]:
    """Return every ordered chapter with its real file facts."""
    rows: list[dict[str, Any]] = []
    for volume_id, volume in VOLUMES.items():
        for chapter_id, filename in volume["files"]:
            path = _inside(BOOK_ROOT / filename)
            if not path.is_file():
                continue
            text = path.read_text(encoding="utf-8")
            rows.append(
                {
                    "id": chapter_id,
                    "volume": volume_id,
                    "volume_title": volume["title"],
                    "title": _title(path),
                    "file": filename,
                    "bytes": len(text.encode("utf-8")),
                    "words": len(WORD.findall(text)),
                }
            )
    return rows


def extras() -> list[dict[str, Any]]:
    rows = []
    for extra_id, filename in EXTRAS:
        path = _inside(BOOK_ROOT / filename)
        if path.is_file():
            rows.append({"id": extra_id, "title": _title(path), "file": filename})
    return rows


def read(chapter_id: str) -> dict[str, Any]:
    """Return one chapter's text. The ID must be in the declared order."""
    for row in chapters():
        if row["id"] == chapter_id:
            path = _inside(BOOK_ROOT / row["file"])
            return {**row, "text": path.read_text(encoding="utf-8")}
    raise BookError(f"unknown chapter: {chapter_id}")


def search(query: str, limit: int = 40) -> list[dict[str, Any]]:
    """Find a literal, case-insensitive term and return coordinates only."""
    needle = query.strip().lower()
    if not needle:
        raise BookError("search needs a term")
    if limit < 1:
        raise BookError("limit must be positive")
    hits: list[dict[str, Any]] = []
    for row in chapters():
        path = _inside(BOOK_ROOT / row["file"])
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            if needle in line.lower():
                hits.append({"id": row["id"], "title": row["title"], "line": number})
                if len(hits) >= limit:
                    return hits
    return hits


def _print_list(payload: list[dict[str, Any]], as_json: bool) -> None:
    if as_json:
        print(json.dumps(payload, indent=2))
        return
    volume = ""
    for row in payload:
        if row["volume"] != volume:
            volume = row["volume"]
            print(f"\n{row['volume_title']}")
        print(f"  {row['id']:<8} {row['title']:<44} {row['words']:>6} words")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Read the Juniper's Breeze rebuild.")
    sub = parser.add_subparsers(dest="command")

    list_cmd = sub.add_parser("list", help="list chapters or extra documents")
    list_cmd.add_argument("--json", action="store_true")
    list_cmd.add_argument("--extras", action="store_true")

    read_cmd = sub.add_parser("read", help="print one chapter")
    read_cmd.add_argument("chapter")
    read_cmd.add_argument("--json", action="store_true")

    search_cmd = sub.add_parser("search", help="find a term and print line numbers")
    search_cmd.add_argument("query")
    search_cmd.add_argument("--limit", type=int, default=40)
    search_cmd.add_argument("--json", action="store_true")

    args = parser.parse_args(argv)
    if args.command is None:
        parser.print_help()
        return 0

    try:
        if args.command == "list":
            if args.extras:
                payload = extras()
                if args.json:
                    print(json.dumps(payload, indent=2))
                else:
                    for row in payload:
                        print(f"  {row['id']:<18} {row['title']}")
            else:
                payload = chapters()
                _print_list(payload, args.json)
            return 0
        if args.command == "read":
            payload = read(args.chapter)
            if args.json:
                print(json.dumps(payload, indent=2))
            else:
                print(f"# {payload['title']}  ({payload['id']})\n")
                print(payload["text"])
            return 0
        if args.command == "search":
            payload = search(args.query, args.limit)
            if args.json:
                print(json.dumps(payload, indent=2))
            else:
                for row in payload:
                    print(f"{row['id']}:{row['line']}  {row['title']}")
            return 0
    except BookError as error:
        print(f"qaz-book: {error}", file=sys.stderr)
        return 2
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
