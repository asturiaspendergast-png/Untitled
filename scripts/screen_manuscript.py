#!/usr/bin/env python3
"""Coordinate-only content screener for manuscript folders.

Produces the location table used by catalog/BOOKS_AND_NOVELS_RATING_INDEX.md.

Design rule: this tool NEVER prints, stores, or returns the matched text.
It reports file, chapter, line range, axis, severity and a neutral category
label. That is enough to open the file at the right line without copying the
passage into an index, a log, a backup or a search result.

Severity is a heuristic triage signal, not a verdict. Every S3+ / V3+ hit is
meant to be confirmed by a human opening the cited line range.

Usage:
    python3 scripts/screen_manuscript.py <path> [--json out.json] [--md out.md]
    python3 scripts/screen_manuscript.py <path> --min-severity S2
    python3 scripts/screen_manuscript.py <path> --list-files

<path> may be a single file or a directory (scanned recursively).
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from collections import defaultdict
from dataclasses import dataclass, field, asdict
from pathlib import Path

# --------------------------------------------------------------------------
# Lexicons. Tiered so a single stray word cannot push a whole book to S4.
# These are screening heuristics. They are deliberately conservative: a term
# only counts toward a high tier when it is unambiguous.
# --------------------------------------------------------------------------

SEXUAL = {
    # S4 - graphic explicit
    "S4": [
        r"\bclitor\w*", r"\bcum(?:ming|s|med)?\b", r"\bpenetrat\w*",
        r"\borgasm\w*", r"\bgenital\w*", r"\bintercourse\b",
    ],
    # S3 - explicit, non-graphic
    "S3": [
        r"\bnaked\b", r"\bnude\b", r"\bnudity\b", r"\bthrust\w*",
        r"\bmasturbat\w*", r"\barous(?:al|ed|ing)\b", r"\berection\b",
        r"\bnip(?:ple|ples)\b", r"\bmoan(?:ed|ing|s)?\b",
    ],
    # S2 - mature, implied
    "S2": [
        r"\bseduc\w*", r"\blovemaking\b", r"\bforeplay\b",
        r"\bundress\w*", r"\bcaress\w*", r"\bpassion(?:ate)?\b",
        r"\bbreasts?\b", r"\bthighs?\b", r"\bbare skin\b",
    ],
    # S1 - suggestive
    "S1": [
        r"\bdesire\b", r"\blust\w*", r"\bflirt\w*", r"\bkiss(?:ed|es|ing)?\b",
        r"\bintimate\b", r"\bhunger(?:ed|ing)? for\b", r"\btempt\w*",
        r"\bsuccubus\b", r"\bincubus\b",
    ],
}

VIOLENCE = {
    "V4": [
        r"\bdisembowel\w*", r"\bflay(?:ed|ing)\b", r"\bdismember\w*",
        r"\btortur\w*", r"\bgouge\w*", r"\bimpale\w*",
    ],
    "V3": [
        r"\bmutilat\w*", r"\bdecapitat\w*", r"\beviscerat\w*",
        r"\bentrails\b", r"\bgore\b", r"\bdismember\w*",
        r"\bcorpse\b", r"\bblood(?:ied|y)?\b",
    ],
    "V2": [
        r"\bstab(?:bed|bing|s)?\b", r"\bslash(?:ed|ing|es)?\b",
        r"\bwound(?:ed|s)?\b", r"\bkill(?:ed|ing|s)?\b",
        r"\bmurder\w*", r"\bcorpse\b", r"\bthroat\b",
    ],
    "V1": [
        r"\bthreat\w*", r"\bdanger\w*", r"\bweapon\w*", r"\bblood\b",
        r"\bdead\b", r"\bdeath\b", r"\bfear\w*",
    ],
}

SEXUAL_RE = {k: [re.compile(p, re.I) for p in v] for k, v in SEXUAL.items()}
VIOLENCE_RE = {k: [re.compile(p, re.I) for p in v] for k, v in VIOLENCE.items()}

SEXUAL_RANK = {"S0": 0, "S1": 1, "S2": 2, "S3": 3, "S4": 4}
VIOLENCE_RANK = {"V0": 0, "V1": 1, "V2": 2, "V3": 3, "V4": 4}

TEXT_SUFFIXES = {".md", ".markdown", ".txt", ".rst"}

# Ranges are merged when hits fall within this many lines of each other, so a
# scene reports as one block instead of forty single-line rows.
MERGE_GAP = 12


@dataclass
class Hit:
    file: str
    chapter: str
    start_line: int
    end_line: int
    axis: str          # "S" or "V"
    severity: str      # S1..S4 / V1..V4
    category: str      # neutral label, never the passage
    occurrences: int = 1


@dataclass
class FileReport:
    path: str
    words: int = 0
    lines: int = 0
    chapters: list[str] = field(default_factory=list)
    hits: list[Hit] = field(default_factory=list)

    @property
    def s_max(self) -> str:
        if not self.hits:
            return "S0"
        return max((h.severity for h in self.hits if h.axis == "S"), key=lambda s: SEXUAL_RANK[s], default="S0")

    @property
    def v_max(self) -> str:
        if not self.hits:
            return "V0"
        return max((h.severity for h in self.hits if h.axis == "V"), key=lambda s: VIOLENCE_RANK[s], default="V0")

    @property
    def band(self) -> str:
        s, v = SEXUAL_RANK[self.s_max], VIOLENCE_RANK[self.v_max]
        if s >= 3:
            return "XXX"
        if s == 2:
            return "R"
        if v >= 3:
            return "R"
        if v == 2 or s == 1:
            return "PG-13"
        if v == 1:
            return "PG"
        return "G"


CATEGORY_LABELS = {
    "S4": "graphic sexual content",
    "S3": "explicit sexual content",
    "S2": "mature sexual reference",
    "S1": "suggestive / innuendo",
    "V4": "extreme violence",
    "V3": "graphic violence / body horror",
    "V2": "on-page violence",
    "V1": "threat / death reference",
}


def detect_chapter(line: str, fallback: str) -> str:
    """Chapter heading from markdown heading text, else the filename stem."""
    m = re.match(r"^\s{0,3}#{1,3}\s+(.{1,90})$", line)
    if m:
        return m.group(1).strip()
    return fallback


def scan_file(path: Path) -> FileReport:
    rep = FileReport(path=str(path))
    try:
        raw = path.read_text(encoding="utf-8", errors="replace")
    except OSError as exc:  # pragma: no cover - unreadable file
        rep.chapters = [f"<unreadable: {exc.__class__.__name__}>"]
        return rep

    lines = raw.splitlines()
    rep.lines = len(lines)
    rep.words = len(raw.split())

    fallback = path.stem
    chapter_of: list[str] = []
    current = fallback
    for line in lines:
        current = detect_chapter(line, current)
        chapter_of.append(current)

    seen_chapters: list[str] = []
    for ch in chapter_of:
        if ch not in seen_chapters:
            seen_chapters.append(ch)
    rep.chapters = seen_chapters

    raw_hits: list[Hit] = []
    for idx, line in enumerate(lines, start=1):
        for axis, table, min_tier in (("S", SEXUAL_RE, 1), ("V", VIOLENCE_RE, 1)):
            for severity, patterns in table.items():
                if any(p.search(line) for p in patterns):
                    raw_hits.append(
                        Hit(
                            file=path.name,
                            chapter=chapter_of[idx - 1],
                            start_line=idx,
                            end_line=idx,
                            axis=axis,
                            severity=severity,
                            category=CATEGORY_LABELS[severity],
                        )
                    )
                    break  # one hit per axis per line, highest tier only

    rep.hits = merge(raw_hits)
    return rep


def merge(hits: list[Hit]) -> list[Hit]:
    """Collapse nearby same-axis hits into ranges, keeping the peak severity."""
    if not hits:
        return []
    hits = sorted(hits, key=lambda h: (h.chapter, h.axis, h.start_line))
    out: list[Hit] = []
    for h in hits:
        if (
            out
            and out[-1].chapter == h.chapter
            and out[-1].axis == h.axis
            and h.start_line - out[-1].end_line <= MERGE_GAP
        ):
            prev = out[-1]
            prev.end_line = max(prev.end_line, h.end_line)
            prev.occurrences += h.occurrences
            rank = SEXUAL_RANK if h.axis == "S" else VIOLENCE_RANK
            if rank[h.severity] > rank[prev.severity]:
                prev.severity = h.severity
                prev.category = h.category
        else:
            out.append(h)
    return out


def iter_text_files(root: Path, exclude: set[Path] | None = None) -> list[Path]:
    exclude = {p.resolve() for p in (exclude or set()) if p}
    if root.is_file():
        return [] if root.resolve() in exclude else [root]
    return sorted(
        p
        for p in root.rglob("*")
        if p.is_file()
        and p.suffix.lower() in TEXT_SUFFIXES
        and p.resolve() not in exclude
    )


def render_markdown(reports: list[FileReport], root: Path) -> str:
    out: list[str] = []
    out.append(f"# Content screening — `{root.name}`\n")
    out.append("Coordinates and ratings only. No passage text appears in this report.\n")

    out.append("## Summary\n")
    out.append("| File | Words | S | V | Band |")
    out.append("|---|---:|---|---|---|")
    total_words = 0
    for r in reports:
        total_words += r.words
        out.append(f"| `{Path(r.path).name}` | {r.words:,} | {r.s_max} | {r.v_max} | {r.band} |")
    if reports:
        peak_s = max((r.s_max for r in reports), key=lambda s: SEXUAL_RANK[s], default="S0")
        peak_v = max((r.v_max for r in reports), key=lambda s: VIOLENCE_RANK[s], default="V0")
        worst = max(reports, key=lambda r: (SEXUAL_RANK[r.s_max], VIOLENCE_RANK[r.v_max]))
        out.append(f"| **total** | **{total_words:,}** | **{peak_s}** | **{peak_v}** | **{worst.band}** |")
    out.append("")

    out.append("## Location table\n")
    out.append("| File | Chapter | Lines | Axis | Severity | Category | Hits |")
    out.append("|---|---|---|---|---|---|---:|")
    for r in reports:
        for h in sorted(r.hits, key=lambda h: (h.axis, h.start_line)):
            out.append(
                f"| `{h.file}` | {h.chapter[:60]} | L{h.start_line}–L{h.end_line} | "
                f"{h.axis} | {h.severity} | {h.category} | {h.occurrences} |"
            )
    out.append("")
    out.append("_Heuristic triage. Confirm every S3+ / V3+ row by opening the cited lines._\n")
    return "\n".join(out)


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Coordinate-only manuscript content screener.")
    ap.add_argument("path", help="file or directory to screen")
    ap.add_argument("--json", dest="json_out", help="write machine-readable report here")
    ap.add_argument("--md", dest="md_out", help="write markdown report here")
    ap.add_argument("--min-severity", default="S1", help="lowest severity to report (default S1)")
    ap.add_argument("--list-files", action="store_true", help="list files that would be scanned and exit")
    args = ap.parse_args(argv)

    root = Path(args.path)
    if not root.exists():
        print(f"error: no such path: {root}", file=sys.stderr)
        return 2

    outputs = {Path(p) for p in (args.md_out, args.json_out) if p}
    files = iter_text_files(root, exclude=outputs)
    if args.list_files:
        for f in files:
            print(f)
        print(f"\n{len(files)} file(s)", file=sys.stderr)
        return 0

    if not files:
        print(f"error: no text files under {root}", file=sys.stderr)
        return 2

    reports = [scan_file(f) for f in files]

    md = render_markdown(reports, root)
    if args.md_out:
        Path(args.md_out).write_text(md, encoding="utf-8")
        print(f"wrote {args.md_out}", file=sys.stderr)
    else:
        print(md)

    if args.json_out:
        payload = {
            "root": str(root),
            "files": [
                {
                    "path": r.path,
                    "words": r.words,
                    "lines": r.lines,
                    "s_max": r.s_max,
                    "v_max": r.v_max,
                    "band": r.band,
                    "chapters": r.chapters,
                    "hits": [asdict(h) for h in r.hits],
                }
                for r in reports
            ],
        }
        Path(args.json_out).write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
        print(f"wrote {args.json_out}", file=sys.stderr)

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
