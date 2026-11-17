"""Fail when hand-written counts drift from the generated volumes.

V03.03 is the source of truth for the lesson count and V100.05 is the source of
truth for the tracked test-function count. This reads those two figures and the
sentences in README.md, MASTER_ROADMAP.md and CONTRIBUTING.md that quote them.
It writes nothing; ``make docs-check`` runs it after the generated volumes have
been verified.

V100.05 counts tracked test functions from the committed files, not a live
filesystem discovery. ``make test`` discovers the working tree, so local or
untracked tests can make its run count larger (1,446 here versus 1,420 tracked).
Only the tracked total is gated: the run count depends on uncommitted state and
is not reproducible. An earlier 1,416 figure was a pre-mirror-test tracked count;
V100.05 is the authority now.

    python docs/check_counts.py
"""

from __future__ import annotations

import re
import sys
from dataclasses import dataclass
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from build_volumes import report_unstaged  # noqa: E402 — sibling script, not a package

ROOT = Path(__file__).resolve().parent.parent
VOLUMES = ROOT / "docs" / "volumes"


@dataclass(frozen=True)
class Quote:
    """One hand-written sentence that must carry a generated figure."""

    document: str
    label: str
    pattern: str
    kinds: tuple[str, ...]


# Working-tree run counts are deliberately not compared here. They depend on
# local and untracked test files, so they are observations, not a reproducible
# gate; every pattern below must capture the tracked figure instead.
QUOTES = (
    Quote(
        "README.md",
        "current curriculum",
        r"QAZ Academy: 4 tracks, \d[\d,]* modules, (?P<lessons>\d[\d,]*) lessons, [\d.]+ learner hours",
        ("lessons",),
    ),
    Quote(
        "README.md",
        "tracked test total",
        r"Tracked test functions: (?P<tests>\d[\d,]*) in the committed tree",
        ("tests",),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "current working tree",
        r"Current working tree \([^)]*\):.*?(?P<lessons>\d[\d,]*) lessons.*?; (?P<tests>\d[\d,]*) tracked test functions in the committed tree",
        ("lessons", "tests"),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "GitHub lesson packs",
        r"holds what actually runs:.*?(?P<lessons>\d[\d,]*) lesson packs",
        ("lessons",),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "current catalog",
        r"Current catalog: .*?\d[\d,]* modules and (?P<lessons>\d[\d,]*) lessons,.*?(?P<tests>\d[\d,]*) tracked test functions",
        ("lessons", "tests"),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "breadth model",
        r"Breadth model .*?4 tracks / \d[\d,]* modules / (?P<lessons>\d[\d,]*) lessons",
        ("lessons",),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "CI workflow",
        r"Add CI workflow running the (?P<tests>\d[\d,]*) tracked test functions",
        ("tests",),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "lesson linter",
        r"Add lesson front-matter linter \| All (?P<lessons>\d[\d,]*) packs pass",
        ("lessons",),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "comparative review",
        r"catalog \((?P<lessons>\d[\d,]*) lessons, 47 sources\).*?— (?P<tests>\d[\d,]*) tracked test functions",
        ("lessons", "tests"),
    ),
    Quote(
        "MASTER_ROADMAP.md",
        "changelog",
        r"Reconciled working-tree counts to .*?(?P<lessons>\d[\d,]*) lessons .*? and (?P<tests>\d[\d,]*) tracked test functions",
        ("lessons", "tests"),
    ),
    Quote(
        "CONTRIBUTING.md",
        "tracked test command",
        r"make test\s+# (?P<tests>\d[\d,]*) tracked test functions at HEAD",
        ("tests",),
    ),
    Quote(
        "CONTRIBUTING.md",
        "review status",
        r"0 of (?P<lessons>\d[\d,]*) lessons are",
        ("lessons",),
    ),
)


def _number(text: str) -> int:
    return int(text.replace(",", ""))


def _generated(path: Path, pattern: str, label: str) -> int:
    text = path.read_text(encoding="utf-8")
    found = re.search(pattern, text, re.MULTILINE)
    if not found:
        raise ValueError(f"{path.relative_to(ROOT)}: cannot find the {label}")
    return _number(found.group(1))


def main() -> int:
    if not report_unstaged():
        return 1
    try:
        generated = {
            "lessons": _generated(
                VOLUMES / "V03_trees" / "V03.03_academy_tree.md",
                r"lessons/\s+\((\d[\d,]*) files\)",
                "lesson directory",
            ),
            "tests": _generated(
                VOLUMES / "V100_indexes" / "V100.05_test_matrix.md",
                r"\|\s*\*\*total\*\*\s*\|\s*\*\*\d[\d,]*\*\*\s*\|\s*\*\*(\d[\d,]*)\*\*",
                "test total",
            ),
        }
    except (OSError, ValueError) as error:
        print(error, file=sys.stderr)
        return 1

    errors: list[str] = []
    for quote in QUOTES:
        path = ROOT / quote.document
        try:
            text = path.read_text(encoding="utf-8")
        except OSError as error:
            errors.append(str(error))
            continue

        found = list(re.finditer(quote.pattern, text, re.MULTILINE))
        if len(found) != 1:
            errors.append(
                f"{quote.document}: expected one {quote.label!r} count, found {len(found)}"
            )
            continue

        for kind in quote.kinds:
            actual = _number(found[0].group(kind))
            expected = generated[kind]
            if actual != expected:
                kind_label = "tracked test functions" if kind == "tests" else kind
                errors.append(
                    f"{quote.document}: {quote.label} {kind_label} is {actual:,}, "
                    f"generated {kind_label} is {expected:,}"
                )

    if errors:
        print("hand-written counts have drifted:", file=sys.stderr)
        for error in errors:
            print(f"  {error}", file=sys.stderr)
        print("update the quoted figures or regenerate the volumes", file=sys.stderr)
        return 1

    print(
        f"counts match: {generated['lessons']:,} lessons, "
        f"{generated['tests']:,} tracked test functions"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
