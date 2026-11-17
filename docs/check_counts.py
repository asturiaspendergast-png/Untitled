"""Check hand-written current totals against the catalog and generated volumes.

Modules, lessons and learner hours come from ``qaz_academy/data/academy.json``;
the tracked test total comes from V100.05. The scan covers current authored
documents that quote totals. Frozen v5.2.0 totals are the only historical values
allowed, through the explicit ``FROZEN`` allowlist.

Historical release notes and changelogs quote superseded totals and are not
current-count documents. Run this through ``make docs-check``; the preceding
``build_all.py --check`` refuses a tree with unstaged changes.

    python docs/check_counts.py
"""

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VOLUMES = ROOT / "docs" / "volumes"
DOCUMENTS = (
    "README.md",
    "MASTER_ROADMAP.md",
    "CONTRIBUTING.md",
    "docs/000_START_HERE.md",
    "OWNERSHIP_AND_LICENSES.md",
    "docs/stitchreaperos/02_PERSONA.md",
    "docs/stitchreaperos/04_GAP_AUDIT.md",
    "docs/stitchreaperos/05_ROADMAP.md",
    "docs/stitchreaperos/README.md",
    "docs/volumes/V08_what_is_done/V08.04_academy_done.md",
    "docs/volumes/V15_academy/V15.45_content_gaps.md",
    "docs/volumes/V15_academy/V15.50_domain_map.md",
    "docs/volumes/V15_academy/V15.52_what_it_is_not.md",
    "qaz_academy/README.md",
    "qaz_academy/docs/catalog/CURRICULUM.md",
    "qaz_academy/docs/RELEASE_A_PILOT.md",
)

# The frozen v5.2.0 snapshot is the only historical total allowed anywhere in
# these current documents.
FROZEN = {
    "modules": {120},
    "lessons": {360},
    "hours": {357.8},
}

COUNT_PATTERNS = (
    ("modules", re.compile(r"(?<![\d/])\*{0,2}(?P<value>\d[\d,]*)\*{0,2} modules\b")),
    ("lessons", re.compile(r"(?<![\d/])\*{0,2}(?P<value>\d[\d,]*)\*{0,2} lessons?\b")),
    (
        "hours",
        re.compile(
            r"(?<![\d.])\*{0,2}(?P<value>\d+(?:\.\d+)?)\*{0,2}\s*"
            r"(?:learner\s+hours?|hours?|h)\b"
        ),
    ),
)

# V08.04 states the totals in a table, where the unit is a separate cell.
TABLE_COUNT = re.compile(
    r"\|\s*(?P<kind>modules|lessons|learner hours)\s*\|\s*\*{0,2}(?P<value>\d[\d,.]*)"
)
TABLE_KINDS = {"modules": "modules", "lessons": "lessons", "learner hours": "hours"}

# Accept both "1,420 tracked test functions" and "Tracked test functions: 1,420".
TEST_QUOTE = re.compile(
    r"\b(?:(?P<before>\d[\d,]*) tracked test functions"
    r"|tracked test functions:\s*(?P<after>\d[\d,]*))\b",
    re.IGNORECASE,
)

LABELS = {"modules": "modules", "lessons": "lessons", "hours": "learner hours"}


def _number(text: str) -> int:
    return int(text.replace(",", ""))


def _value(kind: str, text: str) -> int | float:
    return float(text) if kind == "hours" else _number(text)


def _display(kind: str, value: int | float) -> str:
    return f"{value:.1f}" if kind == "hours" else f"{int(value):,}"


def _line(text: str, offset: int) -> int:
    return text.count("\n", 0, offset) + 1


def _count_error(document: str, line: int, kind: str, actual, expected) -> str:
    frozen = ", ".join(_display(kind, value) for value in sorted(FROZEN[kind]))
    return (
        f"{document}:{line}: {LABELS[kind]} is {_display(kind, actual)}; "
        f"current is {_display(kind, expected)} (frozen: {frozen})"
    )


def _test_total() -> int:
    path = VOLUMES / "V100_indexes" / "V100.05_test_matrix.md"
    match = re.search(
        r"\| \*\*total\*\* \| \*\*\d[\d,]*\*\* \| \*\*(\d[\d,]*)\*\*",
        path.read_text(encoding="utf-8"),
    )
    if match is None:
        raise ValueError(f"{path.relative_to(ROOT)}: no test total; run make docs")
    return _number(match.group(1))


def main() -> int:
    try:
        catalog = json.loads(
            (ROOT / "qaz_academy" / "data" / "academy.json").read_text(encoding="utf-8")
        )
        tracks = catalog["tracks"]
        generated = {
            "modules": sum(len(track.get("modules", [])) for track in tracks),
            "lessons": sum(
                len(module.get("lessons", []))
                for track in tracks
                for module in track.get("modules", [])
            ),
            "hours": round(
                sum(
                    lesson.get("minutes", 0)
                    for track in tracks
                    for module in track.get("modules", [])
                    for lesson in module.get("lessons", [])
                )
                / 60,
                1,
            ),
            "tests": _test_total(),
        }
    except (OSError, ValueError, KeyError, TypeError) as error:
        print(error, file=sys.stderr)
        return 1

    errors: list[str] = []
    texts: dict[str, str] = {}
    for document in DOCUMENTS:
        try:
            texts[document] = (ROOT / document).read_text(encoding="utf-8")
        except OSError as error:
            errors.append(f"{document}: {error}")

    for document, text in texts.items():
        for kind, pattern in COUNT_PATTERNS:
            for match in pattern.finditer(text):
                actual = _value(kind, match.group("value"))
                if actual != generated[kind] and actual not in FROZEN[kind]:
                    errors.append(
                        _count_error(
                            document,
                            _line(text, match.start()),
                            kind,
                            actual,
                            generated[kind],
                        )
                    )

        for match in TABLE_COUNT.finditer(text):
            kind = TABLE_KINDS[match.group("kind")]
            actual = _value(kind, match.group("value"))
            if actual != generated[kind] and actual not in FROZEN[kind]:
                errors.append(
                    _count_error(
                        document,
                        _line(text, match.start()),
                        kind,
                        actual,
                        generated[kind],
                    )
                )

        for match in TEST_QUOTE.finditer(text):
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
        f"counts match: {generated['modules']:,} modules, "
        f"{generated['lessons']:,} lessons, "
        f"{generated['hours']:.1f} learner hours, "
        f"{generated['tests']:,} tracked test functions"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
