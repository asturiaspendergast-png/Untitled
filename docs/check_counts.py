"""Check hand-written counts against the generated volumes.

V03.03 is the source of truth for the lesson count and V100.05 for the tracked
test-function count. This checks one canonical current-count sentence per
document and every "N tracked test functions" phrase; repeated prose is not
special-cased. The live working-tree run count is deliberately not checked
because it depends on untracked and local tests.

Run this through ``make docs-check``. It writes nothing, and the preceding
``build_all.py --check`` refuses a tree with unstaged changes.

    python docs/check_counts.py
"""

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VOLUMES = ROOT / "docs" / "volumes"
DOCUMENTS = ("README.md", "MASTER_ROADMAP.md", "CONTRIBUTING.md")

# One canonical lesson-count sentence per document. Frozen snapshots and
# changelog history also mention lessons, but they are not current totals.
LESSON_QUOTES = (
    (
        "README.md",
        "current curriculum",
        r"QAZ Academy: 4 tracks, \d[\d,]* modules, (?P<lessons>\d[\d,]*) lessons",
    ),
    (
        "MASTER_ROADMAP.md",
        "current working tree",
        r"Current working tree \([^)]*\):.*?(?P<lessons>\d[\d,]*) lessons",
    ),
    (
        "CONTRIBUTING.md",
        "review status",
        r"0 of (?P<lessons>\d[\d,]*) lessons are",
    ),
)

# Accept both prose orders: "1,420 tracked test functions" and
# "Tracked test functions: 1,420". Scanning all of them catches a stale figure
# anywhere without one hand-written pattern per sentence.
TEST_QUOTE = re.compile(
    r"\b(?:(?P<before>\d[\d,]*) tracked test functions"
    r"|tracked test functions:\s*(?P<after>\d[\d,]*))\b",
    re.IGNORECASE,
)


def _number(text: str) -> int:
    return int(text.replace(",", ""))


def _line(text: str, offset: int) -> int:
    return text.count("\n", 0, offset) + 1


def _generated(relative: str, pattern: str, label: str) -> int:
    path = VOLUMES / relative
    match = re.search(pattern, path.read_text(encoding="utf-8"), re.MULTILINE)
    if match is None:
        raise ValueError(f"{path.relative_to(ROOT)}: no {label}; run make docs")
    return _number(match.group(1))


def main() -> int:
    try:
        generated = {
            "lessons": _generated(
                "V03_trees/V03.03_academy_tree.md",
                r"lessons/\s+\((\d[\d,]*) files\)",
                "lesson count",
            ),
            "tests": _generated(
                "V100_indexes/V100.05_test_matrix.md",
                r"\| \*\*total\*\* \| \*\*\d[\d,]*\*\* \| \*\*(\d[\d,]*)\*\*",
                "test total",
            ),
        }
    except (OSError, ValueError) as error:
        print(error, file=sys.stderr)
        return 1

    errors: list[str] = []
    texts: dict[str, str] = {}
    for document in DOCUMENTS:
        try:
            texts[document] = (ROOT / document).read_text(encoding="utf-8")
        except OSError as error:
            errors.append(f"{document}: {error}")

    for document, label, pattern in LESSON_QUOTES:
        text = texts.get(document)
        if text is None:
            continue
        matches = list(re.finditer(pattern, text, re.MULTILINE))
        if len(matches) != 1:
            errors.append(
                f"{document}: expected one {label} lesson count, found {len(matches)}"
            )
            continue
        match = matches[0]
        actual = _number(match.group("lessons"))
        if actual != generated["lessons"]:
            errors.append(
                f"{document}:{_line(text, match.start())}: {label} says "
                f"{actual:,} lessons; V03.03 says {generated['lessons']:,}"
            )

    for document, text in texts.items():
        matches = list(TEST_QUOTE.finditer(text))
        if not matches:
            errors.append(f"{document}: no 'N tracked test functions' count found")
            continue
        for match in matches:
            actual = _number(match.group("before") or match.group("after"))
            if actual != generated["tests"]:
                errors.append(
                    f"{document}:{_line(text, match.start())}: says "
                    f"{actual:,} tracked test functions; V100.05 says "
                    f"{generated['tests']:,}"
                )

    if errors:
        print("hand-written counts have drifted:", file=sys.stderr)
        for error in errors:
            print(f"  {error}", file=sys.stderr)
        print(
            "Update the quoted prose, or run make docs if the tree changed.",
            file=sys.stderr,
        )
        return 1

    print(
        f"counts match: {generated['lessons']:,} lessons, "
        f"{generated['tests']:,} tracked test functions"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
