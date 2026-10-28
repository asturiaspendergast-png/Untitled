"""QAZ Academy syllabus — units, lessons, objectives, package targets, citations.

The catalog (``data/academy.json``) says *what* is taught and in what order. The
syllabus is the teaching layer on top of it: for every one of the 360 lessons it
names the objective, the importable package/API the lesson exercises, and the
citation the Codex stores for the lesson pack.

It is **data**, not prose: ``data/syllabus.json`` is generated from the catalog by
``build_syllabus()`` and validated on load, so a syllabus cannot quietly describe
a lesson that is not in the catalog, a package that no longer imports, or a
citation that does not point at a real pack.

The package targets are deliberately restricted to this package's own public
surface. ``math_engine`` is JavaScript and ``split_repos/qaz-persona`` is a
different repository, so neither is claimed as importable here.
"""
from __future__ import annotations

import importlib
import json
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Iterable, Iterator

from .catalog import CATALOG_PATH, PACKAGE_ROOT
from .model import Academy

SYLLABUS_PATH = PACKAGE_ROOT / "data" / "syllabus.json"
SCHEMA_VERSION = 1
CATALOG_REF = "file:qaz_academy/data/academy.json"
CITATION_PREFIX = "file:qaz_academy/lessons/"

#: Every target a lesson may name. A test imports each one, so removing or
#: renaming a public method fails the suite instead of orphaning a lesson.
PACKAGE_TARGETS: tuple[str, ...] = (
    "qaz_academy.model.Academy",
    "qaz_academy.model.Academy.search",
    "qaz_academy.model.Academy.prerequisites",
    "qaz_academy.model.Academy.module_for",
    "qaz_academy.catalog.load_catalog",
    "qaz_academy.retrieval.search",
    "qaz_academy.retrieval.Retriever",
    "qaz_academy.sitegen.build",
    "qaz_academy.docsgen.build_docs",
    "qaz_academy.cli.main",
)

#: Which public surface a lesson in (track, level) exercises. Explicit per level
#: rather than computed, so the mapping can be read and argued with.
LESSON_BINDINGS: dict[tuple[str, str], str] = {
    ("languages", "L0"): "qaz_academy.model.Academy",
    ("languages", "L1"): "qaz_academy.model.Academy",
    ("languages", "L2"): "qaz_academy.catalog.load_catalog",
    ("languages", "L3"): "qaz_academy.catalog.load_catalog",
    ("languages", "L4"): "qaz_academy.docsgen.build_docs",
    ("languages", "L5"): "qaz_academy.docsgen.build_docs",
    ("programming", "L0"): "qaz_academy.model.Academy.search",
    ("programming", "L1"): "qaz_academy.model.Academy.search",
    ("programming", "L2"): "qaz_academy.cli.main",
    ("programming", "L3"): "qaz_academy.cli.main",
    ("programming", "L4"): "qaz_academy.sitegen.build",
    ("programming", "L5"): "qaz_academy.sitegen.build",
    ("mathematics", "L0"): "qaz_academy.retrieval.search",
    ("mathematics", "L1"): "qaz_academy.retrieval.search",
    ("mathematics", "L2"): "qaz_academy.retrieval.Retriever",
    ("mathematics", "L3"): "qaz_academy.retrieval.Retriever",
    ("mathematics", "L4"): "qaz_academy.model.Academy.prerequisites",
    ("mathematics", "L5"): "qaz_academy.model.Academy.prerequisites",
    ("science", "L0"): "qaz_academy.model.Academy.module_for",
    ("science", "L1"): "qaz_academy.model.Academy.module_for",
    ("science", "L2"): "qaz_academy.catalog.load_catalog",
    ("science", "L3"): "qaz_academy.catalog.load_catalog",
    ("science", "L4"): "qaz_academy.sitegen.build",
    ("science", "L5"): "qaz_academy.sitegen.build",
}


class SyllabusError(ValueError):
    """Raised when a syllabus cannot be loaded or disagrees with the catalog."""


@dataclass(frozen=True)
class SyllabusLesson:
    id: str
    title: str
    objective: str
    minutes: int
    package: str
    citation: str

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "SyllabusLesson":
        return cls(
            id=str(data["id"]),
            title=str(data["title"]),
            objective=str(data["objective"]),
            minutes=int(data["minutes"]),
            package=str(data["package"]),
            citation=str(data["citation"]),
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "title": self.title,
            "objective": self.objective,
            "minutes": self.minutes,
            "package": self.package,
            "citation": self.citation,
        }


@dataclass(frozen=True)
class SyllabusUnit:
    id: str
    track: str
    track_title: str
    level: str
    title: str
    big_idea: str
    objectives: tuple[str, ...]
    package_targets: tuple[str, ...]
    catalog_ref: str
    lessons: tuple[SyllabusLesson, ...]

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "SyllabusUnit":
        return cls(
            id=str(data["id"]),
            track=str(data["track"]),
            track_title=str(data["track_title"]),
            level=str(data["level"]),
            title=str(data["title"]),
            big_idea=str(data["big_idea"]),
            objectives=tuple(str(item) for item in data.get("objectives", [])),
            package_targets=tuple(str(item) for item in data.get("package_targets", [])),
            catalog_ref=str(data["catalog_ref"]),
            lessons=tuple(SyllabusLesson.from_dict(item) for item in data.get("lessons", [])),
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "track": self.track,
            "track_title": self.track_title,
            "level": self.level,
            "title": self.title,
            "big_idea": self.big_idea,
            "objectives": list(self.objectives),
            "package_targets": list(self.package_targets),
            "catalog_ref": self.catalog_ref,
            "lessons": [lesson.to_dict() for lesson in self.lessons],
        }


@dataclass(frozen=True)
class Syllabus:
    schema: int
    catalog_version: str
    generated_from: str
    citation_convention: str
    units: tuple[SyllabusUnit, ...] = ()

    # ---------------------------------------------------------------- helpers
    def lessons(self) -> Iterator[SyllabusLesson]:
        for unit in self.units:
            yield from unit.lessons

    def lesson_map(self) -> dict[str, SyllabusLesson]:
        return {lesson.id: lesson for lesson in self.lessons()}

    def unit_for(self, lesson_id: str) -> SyllabusUnit:
        for unit in self.units:
            if any(lesson.id == lesson_id for lesson in unit.lessons):
                return unit
        raise KeyError(lesson_id)

    def packages(self) -> list[str]:
        seen: list[str] = []
        for lesson in self.lessons():
            if lesson.package not in seen:
                seen.append(lesson.package)
        return sorted(seen)

    def stats(self) -> dict[str, Any]:
        lessons = list(self.lessons())
        by_track: dict[str, dict[str, Any]] = {}
        for unit in self.units:
            entry = by_track.setdefault(
                unit.track, {"title": unit.track_title, "units": 0, "lessons": 0, "minutes": 0}
            )
            entry["units"] += 1
            entry["lessons"] += len(unit.lessons)
            entry["minutes"] += sum(lesson.minutes for lesson in unit.lessons)
        return {
            "tracks": len(by_track),
            "units": len(self.units),
            "lessons": len(lessons),
            "minutes": sum(lesson.minutes for lesson in lessons),
            "hours": round(sum(lesson.minutes for lesson in lessons) / 60, 1),
            "packages": len(self.packages()),
            "citations": len({lesson.citation for lesson in lessons}),
            "by_track": by_track,
        }

    def to_dict(self) -> dict[str, Any]:
        return {
            "schema": self.schema,
            "catalog_version": self.catalog_version,
            "generated_from": self.generated_from,
            "citation_convention": self.citation_convention,
            "units": [unit.to_dict() for unit in self.units],
        }

    # -------------------------------------------------------------- validation
    def validate(self, academy: Academy | None = None, *, resolve: bool = False) -> list[str]:
        """Structural errors, and (optionally) whether every package target imports.

        Returns a list of messages; empty means the syllabus is usable. A
        catalogue is needed to prove the syllabus has not drifted from it.
        """
        problems: list[str] = []
        if self.schema != SCHEMA_VERSION:
            problems.append(f"unsupported syllabus schema {self.schema!r}")
        if not self.units:
            problems.append("syllabus has no units")

        unit_ids = [unit.id for unit in self.units]
        if len(unit_ids) != len(set(unit_ids)):
            problems.append("unit ids are not unique")

        lesson_ids: list[str] = []
        for unit in self.units:
            if unit.level not in {"L0", "L1", "L2", "L3", "L4", "L5"}:
                problems.append(f"{unit.id}: invalid level {unit.level!r}")
            if not unit.objectives:
                problems.append(f"{unit.id}: no objectives")
            if not unit.package_targets:
                problems.append(f"{unit.id}: no package targets")
            for target in unit.package_targets:
                if target not in PACKAGE_TARGETS:
                    problems.append(f"{unit.id}: undeclared package target {target!r}")
            for lesson in unit.lessons:
                lesson_ids.append(lesson.id)
                if lesson.package not in unit.package_targets:
                    problems.append(f"{lesson.id}: package {lesson.package!r} is not on its unit")
                if not lesson.citation.startswith(CITATION_PREFIX):
                    problems.append(f"{lesson.id}: citation {lesson.citation!r} is not a lesson pack")
                if lesson.minutes < 1:
                    problems.append(f"{lesson.id}: non-positive minutes")
                if not lesson.objective.strip():
                    problems.append(f"{lesson.id}: empty objective")
        if len(lesson_ids) != len(set(lesson_ids)):
            problems.append("lesson ids are not unique")

        if resolve:
            for target in self.packages():
                try:
                    resolve_target(target)
                except (ImportError, AttributeError) as exc:
                    problems.append(f"package target {target!r} does not import: {exc}")

        if academy is not None:
            catalog_ids = [lesson.id for lesson in academy.lessons()]
            missing = sorted(set(catalog_ids) - set(lesson_ids))
            extra = sorted(set(lesson_ids) - set(catalog_ids))
            if missing:
                problems.append(f"lessons missing from the syllabus: {missing[:5]}")
            if extra:
                problems.append(f"syllabus lessons not in the catalog: {extra[:5]}")
            index = {lesson_id: position for position, lesson_id in enumerate(lesson_ids)}
            for lesson in academy.lessons():
                for prereq in lesson.prereqs:
                    if prereq in index and lesson.id in index and index[prereq] > index[lesson.id]:
                        problems.append(f"{lesson.id}: prerequisite {prereq} comes later")
            order = {lesson.id: position for position, lesson in enumerate(self.lessons())}
            for unit in self.units:
                positions = [order[lesson.id] for lesson in unit.lessons]
                if positions != sorted(positions):
                    problems.append(f"{unit.id}: lessons are not in catalog order")
        return problems


def resolve_target(target: str) -> Any:
    """Import the longest module prefix of *target* and walk the attributes."""
    parts = target.split(".")
    for cut in range(len(parts), 0, -1):
        module_name = ".".join(parts[:cut])
        try:
            module = importlib.import_module(module_name)
        except ImportError:
            continue
        value: Any = module
        for name in parts[cut:]:
            value = getattr(value, name)
        return value
    raise ImportError(f"no module prefix of {target!r} could be imported")


def build_syllabus(academy: Academy, *, catalog_path: Path | None = None) -> Syllabus:
    """Derive the syllabus from a loaded catalog. Deterministic and total."""
    units: list[SyllabusUnit] = []
    for track in academy.tracks:
        for module in track.modules:
            lessons: list[SyllabusLesson] = []
            for lesson in module.lessons:
                binding = LESSON_BINDINGS.get((track.id, module.level))
                if binding is None:
                    raise SyllabusError(
                        f"no package binding for track {track.id!r} at {module.level!r}"
                    )
                if not lesson.deep:
                    raise SyllabusError(f"{lesson.id}: catalog lesson has no pack path")
                lessons.append(
                    SyllabusLesson(
                        id=lesson.id,
                        title=lesson.title,
                        objective=lesson.focus,
                        minutes=lesson.minutes,
                        package=binding,
                        citation=f"file:{lesson.deep}",
                    )
                )
            targets: list[str] = []
            for lesson in lessons:
                if lesson.package not in targets:
                    targets.append(lesson.package)
            units.append(
                SyllabusUnit(
                    id=module.id,
                    track=track.id,
                    track_title=track.title,
                    level=module.level,
                    title=module.title,
                    big_idea=module.big_idea,
                    objectives=tuple(module.outcomes),
                    package_targets=tuple(targets),
                    catalog_ref=CATALOG_REF,
                    lessons=tuple(lessons),
                )
            )
    return Syllabus(
        schema=SCHEMA_VERSION,
        catalog_version=academy.version,
        generated_from=str((catalog_path or CATALOG_PATH).relative_to(PACKAGE_ROOT.parent)),
        citation_convention=(
            "file:<path relative to the repository root> — the exact string the Codex "
            "stores as a record source, so a citation resolves by source lookup"
        ),
        units=tuple(units),
    )


def write_syllabus(syllabus: Syllabus, path: Path | None = None) -> Path:
    destination = Path(path) if path else SYLLABUS_PATH
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_text(
        json.dumps(syllabus.to_dict(), indent=2, ensure_ascii=False) + "\n",
        encoding="utf-8",
    )
    return destination


def load_syllabus(path: Path | str | None = None) -> Syllabus:
    """Load the bundled syllabus, validating it against the bundled catalog."""
    source = Path(path) if path else SYLLABUS_PATH
    try:
        raw = json.loads(source.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise SyllabusError(f"syllabus not found: {source}") from exc
    except json.JSONDecodeError as exc:
        raise SyllabusError(f"syllabus is not valid JSON ({source}): {exc}") from exc
    if not isinstance(raw, dict):
        raise SyllabusError(f"syllabus root must be an object: {source}")
    from .catalog import load_catalog

    syllabus = Syllabus(
        schema=int(raw.get("schema", 0)),
        catalog_version=str(raw.get("catalog_version", "")),
        generated_from=str(raw.get("generated_from", "")),
        citation_convention=str(raw.get("citation_convention", "")),
        units=tuple(SyllabusUnit.from_dict(item) for item in raw.get("units", [])),
    )
    academy = load_catalog()
    problems = syllabus.validate(academy)
    if problems:
        raise SyllabusError(f"{source} does not match the catalog: " + "; ".join(problems[:5]))
    return syllabus


def format_syllabus(syllabus: Syllabus) -> str:
    stats = syllabus.stats()
    lines = [
        f"QAZ Academy syllabus {syllabus.catalog_version}",
        f"{stats['tracks']} tracks · {stats['units']} units · {stats['lessons']} lessons · "
        f"{stats['hours']} learner hours",
        f"{stats['packages']} package surfaces · {stats['citations']} distinct citations",
        "",
    ]
    width = max(len(track["title"]) for track in stats["by_track"].values())
    for track_id, track in stats["by_track"].items():
        lines.append(
            f"{track['title']:<{width}}  {track['units']:>3} units  "
            f"{track['lessons']:>3} lessons  {track['minutes'] / 60:>6.1f} h"
        )
    return "\n".join(lines)


def iter_units(syllabus: Syllabus, track: str | None = None) -> Iterable[SyllabusUnit]:
    for unit in syllabus.units:
        if track is None or unit.track == track:
            yield unit
