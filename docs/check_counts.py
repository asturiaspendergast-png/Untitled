"""Check hand-written current totals against the catalog and generated volumes.

Modules, lessons and learner hours come from ``qaz_academy/data/academy.json``;
the tracked test total comes from V100.05. The scan covers current authored
documents that quote totals. Frozen v5.2.0 totals are the only historical values
allowed, through the explicit ``FROZEN`` allowlist.

Historical release notes and changelogs quote superseded totals and are not
current-count documents. The ``Unreleased`` section of
``qaz_academy/CHANGELOG.md`` is the exception: its current totals are checked,
while its older release sections remain historical. Run this through
``make docs-check``. The preceding ``build_all.py --check`` renders a local
working tree and reports its uncommitted inputs; CI and
``make docs-check-strict`` require a clean Git index.

    python docs/check_counts.py
"""

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VOLUMES = ROOT / "docs" / "volumes"
CHANGELOG = "qaz_academy/CHANGELOG.md"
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
    CHANGELOG,
)

# Only the top section of the changelog is current. The rest records released
# totals and must not be compared with the live catalog.
CURRENT_SECTIONS = {CHANGELOG: "Unreleased"}

# The frozen v5.2.0 snapshot is the only historical total allowed anywhere in
# these current documents.
FROZEN = {
    "modules": {120},
    "lessons": {360},
    "hours": {357.8},
}

# One unit-bearing count phrase. The negative lookbehind leaves slashed
# comparisons such as 87/87 lessons alone; optional bold covers catalog totals.
COUNT_QUOTE = re.compile(
    r"(?<![\d/])\*{0,2}(?P<value>\d[\d,.]*)\*{0,2}\s+"
    r"(?P<unit>learner\s+hours|h|modules|lessons|lesson\s+packs|lesson\s+specifications)\b"
)

# V08.04 states some totals in a table, with the unit before the number.
TABLE_QUOTE = re.compile(
    r"\|\s*(?P<unit>learner\s+hours|modules|lessons)\s*\|\s*"
    r"\*{0,2}(?P<value>\d[\d,.]*)"
)

UNIT_KIND = {
    "modules": "modules",
    "lessons": "lessons",
    "lesson packs": "lessons",
    "lesson specifications": "lessons",
    "learner hours": "hours",
    "h": "hours",
}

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


def _scanned_text(document: str, text: str) -> str:
    """Limit a sectioned document to its current section, preserving lines."""
    heading = CURRENT_SECTIONS.get(document)
    if heading is None:
        return text
    match = re.search(rf"(?m)^## {re.escape(heading)}\b.*$", text)
    if match is None:
        raise ValueError(f"no '## {heading}' section")
    following = re.search(r"(?m)^## ", text[match.end():])
    end = match.end() + following.start() if following else len(text)
    # Blank out the preamble instead of slicing it away so error line numbers
    # still refer to the real changelog.
    return "\n" * text.count("\n", 0, match.start()) + text[match.start():end]


def _count_matches(text: str):
    for match in COUNT_QUOTE.finditer(text):
        yield match, UNIT_KIND[" ".join(match.group("unit").lower().split())]
    for match in TABLE_QUOTE.finditer(text):
        yield match, UNIT_KIND[" ".join(match.group("unit").lower().split())]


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
            text = (ROOT / document).read_text(encoding="utf-8")
            texts[document] = _scanned_text(document, text)
        except (OSError, ValueError) as error:
            errors.append(f"{document}: {error}")

    for document, text in texts.items():
        for match, kind in _count_matches(text):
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
