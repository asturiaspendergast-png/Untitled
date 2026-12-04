#!/usr/bin/env python3
"""Generate the Linux known-issues page from the roadmap status ledger."""

from __future__ import annotations

import re
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
REPO = LINUX.parent
ROADMAP = (
    REPO
    / "documentation"
    / "volumes"
    / "V01_OPERATING_SYSTEMS"
    / "V01.02_LINUX_ROADMAP.md"
)
OUTPUT = LINUX / "docs" / "known-issues.md"
ROW_RE = re.compile(r"^\|\s*(DONE|PARTIAL|BLOCKED)\s*\|\s*(OS-L-\d{3})\s*\|\s*([^|]*)\|")


def phase_for(item: str) -> str:
    number = int(item.rsplit("-", 1)[1])
    if number <= 8:
        return "L0"
    if number <= 18:
        return "L1"
    if number <= 26:
        return "L2"
    if number <= 36:
        return "L3"
    if number <= 46:
        return "L4"
    if number <= 54:
        return "L5"
    if number <= 64:
        return "L6"
    if number <= 72:
        return "L7"
    if number <= 80:
        return "L8"
    return "L9"


def rows(text: str) -> list[tuple[str, str, str]]:
    return [
        (match.group(1), match.group(2), match.group(3).strip())
        for match in map(ROW_RE.match, text.splitlines())
        if match
    ]


def render(text: str) -> str:
    items = rows(text)
    if len(items) != 86:
        raise ValueError(f"roadmap ledger has {len(items)} rows; expected 86")
    open_items = [item for item in items if item[0] in {"BLOCKED", "PARTIAL"}]
    blocked = [item for item in items if item[0] == "BLOCKED"]
    partial = [item for item in items if item[0] == "PARTIAL"]
    l10 = 50
    lines = [
        "# Known issues",
        "",
        "Generated from the blocked and partial rows in",
        "[V01.02](../../documentation/volumes/V01_OPERATING_SYSTEMS/V01.02_LINUX_ROADMAP.md).",
        "Do not edit by hand; run `make known-issues`.",
        "",
        f"Open items: {len(open_items)} (blocked or partial); the other {86 - len(open_items)} are done.",
        "",
        "Scope: rows with a State column only. The 50 Phase L10 rows",
        "(OS-L-087–OS-L-136) have none yet, so V01.02 counts them as open/blocked:",
        f"{len(items) - len(open_items)} done, {len(partial)} partial and "
        f"{len(blocked) + l10} open/blocked of {len(items) + l10} ids.",
        "",
        "| State | ID | Phase | Gate / prerequisite |",
        "| --- | --- | --- | --- |",
    ]
    for state, item, gate in items:
        if state in {"BLOCKED", "PARTIAL"}:
            lines.append(f"| {state} | {item} | {phase_for(item)} | {gate} |")
    lines.append("")
    return "\n".join(lines)


def generate() -> Path:
    text = ROADMAP.read_text(encoding="utf-8")
    OUTPUT.write_text(render(text), encoding="utf-8")
    return OUTPUT


if __name__ == "__main__":
    print(generate())
