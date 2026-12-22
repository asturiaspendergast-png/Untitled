"""QAZ operator curriculum loader and graph validator (QAZ-U00 to QAZ-U25).

The 26-unit computing charter is a sequencing overlay across the four academy
tracks, not a fifth track. Units 00-02 are authored to the 13-part standard;
units 03-25 are scaffolds. This module loads the metadata and pages, validates
the hard/soft prerequisite graph, and refuses a scaffold that pretends to be a
full lesson pack.
"""
from __future__ import annotations

from dataclasses import dataclass, field
import json
from pathlib import Path
from typing import Any

PACKAGE_ROOT = Path(__file__).resolve().parent
OPERATOR_DIR = PACKAGE_ROOT / "operator"
UNITS_DIR = OPERATOR_DIR / "units"
OPERATOR_DATA_PATH = PACKAGE_ROOT / "data" / "operator_units.json"
EXPECTED_UNITS = 26
FULL_UNITS = ("QAZ-U00", "QAZ-U01", "QAZ-U02")

SECTION_HEADINGS = (
    "Identity and prerequisite check",
    "What",
    "Why",
    "How",
    "Worked example",
    "Terminology and reference sheet",
    "Guided laboratory",
    "Assignment",
    "Acceptance test",
    "Troubleshooting",
    "Mentor log",
    "Bibliography",
    "Archive and next dependency",
)


class OperatorError(ValueError):
    """Raised when the operator curriculum cannot be loaded or fails validation."""

    def __init__(self, message: str, issues: list[str] | None = None) -> None:
        super().__init__(message)
        self.issues = list(issues or [])


@dataclass
class OperatorUnit:
    id: str
    order: int
    title: str
    scope: str
    topics: str
    status: str
    hard_prereqs: list[str] = field(default_factory=list)
    soft_prereqs: list[str] = field(default_factory=list)
    safety_boundary: str = ""
    standard: str = "scaffold"
    source: str = ""
    page: str = ""

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "OperatorUnit":
        return cls(
            id=str(data.get("id", "")).strip(),
            order=int(data.get("order", -1)),
            title=str(data.get("title", "")).strip(),
            scope=str(data.get("scope", "")).strip(),
            topics=str(data.get("topics", "")).strip(),
            status=str(data.get("status", "")).strip(),
            hard_prereqs=[str(item) for item in data.get("hard_prereqs", [])],
            soft_prereqs=[str(item) for item in data.get("soft_prereqs", [])],
            safety_boundary=str(data.get("safety_boundary", "")).strip(),
            standard=str(data.get("standard", "")).strip(),
            source=str(data.get("source", "")).strip(),
            page=str(data.get("page", "")).strip(),
        )

    def to_dict(self) -> dict[str, Any]:
        data = {
            "id": self.id,
            "order": self.order,
            "title": self.title,
            "scope": self.scope,
            "topics": self.topics,
            "status": self.status,
            "hard_prereqs": list(self.hard_prereqs),
            "soft_prereqs": list(self.soft_prereqs),
            "safety_boundary": self.safety_boundary,
            "standard": self.standard,
            "source": self.source,
        }
        if self.page:
            data["page"] = self.page
        return data


@dataclass
class OperatorCurriculum:
    schema: int
    source: str
    note: str
    units: list[OperatorUnit]

    def by_id(self) -> dict[str, OperatorUnit]:
        return {unit.id: unit for unit in self.units}

    def to_dict(self) -> dict[str, Any]:
        return {
            "schema": self.schema,
            "source": self.source,
            "note": self.note,
            "units": [unit.to_dict() for unit in self.units],
        }


def _cycle(units: list[OperatorUnit]) -> list[str] | None:
    graph = {unit.id: unit.hard_prereqs for unit in units}
    visiting: set[str] = set()
    visited: set[str] = set()

    def walk(node: str, stack: list[str]) -> list[str] | None:
        if node in visiting:
            start = stack.index(node)
            return stack[start:] + [node]
        if node in visited:
            return None
        visiting.add(node)
        stack.append(node)
        for parent in graph.get(node, []):
            found = walk(parent, stack)
            if found:
                return found
        stack.pop()
        visiting.discard(node)
        visited.add(node)
        return None

    for node in sorted(graph):
        found = walk(node, [])
        if found:
            return found
    return None


def validate_operator(curriculum: OperatorCurriculum, directory: Path | None = None) -> list[str]:
    errors: list[str] = []
    root = directory or OPERATOR_DIR
    units = curriculum.units
    expected = [f"QAZ-U{index:02d}" for index in range(EXPECTED_UNITS)]

    if curriculum.schema != 1:
        errors.append(f"operator schema must be 1, got {curriculum.schema!r}")
    if len(units) != EXPECTED_UNITS:
        errors.append(f"expected {EXPECTED_UNITS} units, found {len(units)}")
    ids = [unit.id for unit in units]
    if ids != expected:
        errors.append("unit ids must be QAZ-U00 through QAZ-U25 in order")
    if sorted(unit.order for unit in units) != list(range(EXPECTED_UNITS)):
        errors.append("unit order values must be 0 through 25 exactly once")

    known = set(ids)
    for unit in units:
        if not unit.title or not unit.scope or not unit.topics or not unit.safety_boundary:
            errors.append(f"{unit.id}: title, scope, topics and safety_boundary are required")
        if unit.status != "full" and unit.status != "scaffold":
            errors.append(f"{unit.id}: status must be 'full' or 'scaffold'")
        if unit.id in FULL_UNITS and unit.status != "full":
            errors.append(f"{unit.id}: must be authored to the full 13-part standard")
        if unit.id not in FULL_UNITS and unit.status == "full":
            errors.append(f"{unit.id}: only Units 00-02 may be marked full in this release")
        if unit.standard != ("13-part" if unit.status == "full" else "scaffold"):
            errors.append(f"{unit.id}: standard label disagrees with status")

        for prereq in unit.hard_prereqs + unit.soft_prereqs:
            if prereq not in known:
                errors.append(f"{unit.id}: prerequisite {prereq} does not resolve")
            if prereq == unit.id:
                errors.append(f"{unit.id}: cannot depend on itself")
        overlap = set(unit.hard_prereqs) & set(unit.soft_prereqs)
        if overlap:
            errors.append(f"{unit.id}: prerequisite listed as both hard and soft: {sorted(overlap)}")

        page = root / "units" / f"{unit.id}.md"
        if not page.is_file():
            errors.append(f"{unit.id}: page {page.name} is missing")
            continue
        text = page.read_text(encoding="utf-8")
        if f"# {unit.id} — {unit.title}" not in text:
            errors.append(f"{unit.id}: page title does not match metadata")
        if unit.status == "full":
            for number, heading in enumerate(SECTION_HEADINGS, start=1):
                marker = f"## {number}. {heading}"
                if marker not in text:
                    errors.append(f"{unit.id}: full unit is missing heading '{marker}'")
            if len(text.splitlines()) < 80:
                errors.append(f"{unit.id}: full unit is too short to be a 13-part pack")
        else:
            if "scaffold" not in text.lower():
                errors.append(f"{unit.id}: scaffold page must say it is a scaffold")
            if "## 13." in text:
                errors.append(f"{unit.id}: scaffold must not claim a full 13-part pack")

    found_cycle = _cycle(units)
    if found_cycle:
        errors.append("hard prerequisite cycle: " + " -> ".join(found_cycle))
    return errors


def load_operator(
    path: Path | str | None = None,
    *,
    directory: Path | str | None = None,
) -> OperatorCurriculum:
    data_path = Path(path) if path else OPERATOR_DATA_PATH
    root = Path(directory) if directory else OPERATOR_DIR
    try:
        raw = json.loads(data_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise OperatorError(f"cannot load operator units: {exc}") from exc
    if not isinstance(raw, dict):
        raise OperatorError("operator unit data must be a JSON object")
    units = [OperatorUnit.from_dict(item) for item in raw.get("units", []) if isinstance(item, dict)]
    curriculum = OperatorCurriculum(
        schema=int(raw.get("schema", 0)),
        source=str(raw.get("source", "")),
        note=str(raw.get("note", "")),
        units=units,
    )
    errors = validate_operator(curriculum, root)
    if errors:
        raise OperatorError(f"operator curriculum has {len(errors)} error(s)", errors)
    return curriculum


def operator_graph(curriculum: OperatorCurriculum) -> dict[str, Any]:
    """Return a typed, reasoned graph over the 26 operator units."""
    nodes = [unit.id for unit in curriculum.units]
    edges: list[dict[str, Any]] = []
    for unit in curriculum.units:
        for prereq in unit.hard_prereqs:
            edges.append({
                "from": prereq,
                "to": unit.id,
                "type": "PREREQUISITE",
                "strength": "hard",
                "reason": "unit prerequisite: earlier capability required before this unit",
            })
        for prereq in unit.soft_prereqs:
            edges.append({
                "from": prereq,
                "to": unit.id,
                "type": "PREREQUISITE",
                "strength": "soft",
                "reason": "routing advice only; does not block progression",
            })
    return {"nodes": nodes, "edges": edges}


def format_operator(curriculum: OperatorCurriculum) -> str:
    full = sum(1 for unit in curriculum.units if unit.status == "full")
    scaffold = len(curriculum.units) - full
    lines = [
        f"Operator curriculum — {len(curriculum.units)} units ({full} full 13-part, {scaffold} scaffolds)",
        f"Source: {curriculum.source}",
        "",
    ]
    for unit in curriculum.units:
        prereq = ", ".join(unit.hard_prereqs) or "entry"
        lines.append(f"{unit.id}  [{unit.status}]  {unit.title}  (prereqs: {prereq})")
    return "\n".join(lines)


def format_operator_unit(curriculum: OperatorCurriculum, unit_id: str, *, full: bool = False) -> str:
    unit = curriculum.by_id().get(unit_id)
    if unit is None:
        raise OperatorError(f"unknown operator unit: {unit_id}")
    lines = [
        f"{unit.id} — {unit.title}",
        f"Status: {unit.status} · Standard: {unit.standard} · Order: {unit.order:02d}",
        f"Scope: {unit.scope}",
        f"Hard prerequisites: {', '.join(unit.hard_prereqs) or 'none'}",
        f"Soft prerequisites: {', '.join(unit.soft_prereqs) or 'none'}",
        f"Safety boundary: {unit.safety_boundary}",
        "",
        "Topics:",
    ]
    lines += [f"  - {item.strip()}" for item in unit.topics.split(",")]
    lines += ["", f"Page: {unit.page or f'qaz_academy/operator/units/{unit.id}.md'}"]
    if full:
        path = OPERATOR_DIR / "units" / f"{unit.id}.md"
        lines += ["", path.read_text(encoding="utf-8")]
    return "\n".join(lines)


__all__ = [
    "EXPECTED_UNITS",
    "FULL_UNITS",
    "OPERATOR_DATA_PATH",
    "OPERATOR_DIR",
    "OperatorCurriculum",
    "OperatorError",
    "OperatorUnit",
    "SECTION_HEADINGS",
    "UNITS_DIR",
    "format_operator",
    "format_operator_unit",
    "load_operator",
    "operator_graph",
    "validate_operator",
]
