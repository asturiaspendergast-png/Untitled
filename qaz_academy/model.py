"""QAZ Academy v5 curriculum model and integrity validator.

The academy is stored as plain JSON so the catalog can be read by the offline
explorer, exported to other tools, or audited without importing Python.  This
module gives the JSON a strict shape and refuses to publish a catalog whose
prerequisite graph, levels, or lesson specifications are incomplete.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Iterable, Iterator
import re

LEVEL_IDS = ("L0", "L1", "L2", "L3", "L4", "L5")
LEVEL_NAMES = {
    "L0": "Early Foundations",
    "L1": "Upper Elementary",
    "L2": "Middle School",
    "L3": "High School",
    "L4": "Undergraduate",
    "L5": "Advanced & Research",
}

TRACK_IDS = ("languages", "programming", "mathematics", "science")

SCIENCE_STRANDS = (
    "scientific-inquiry",
    "physics",
    "chemistry",
    "biology",
    "earth-space",
)

SAFE_WRITE_MARKERS = (
    "TemporaryDirectory",
    "tempfile",
    "tmp_path",
    "tempfile.NamedTemporaryFile",
    "pathlib.Path(tempfile",
)

UNSAFE_PATTERNS = (
    re.compile(r"open\(\s*['\"]example\.txt['\"]"),
    re.compile(r"open\(\s*['\"]output\.txt['\"]"),
    re.compile(r"\.unlink\(\s*\)"),
    re.compile(r"os\.remove\(\s*['\"]"),
    re.compile(r"rm\s+-rf\s+/\s*(?:$|[;&|])"),
)


class CurriculumError(ValueError):
    """Raised when a catalog cannot be loaded."""


@dataclass(frozen=True)
class Issue:
    severity: str
    code: str
    location: str
    message: str

    def as_dict(self) -> dict[str, str]:
        return {
            "severity": self.severity,
            "code": self.code,
            "location": self.location,
            "message": self.message,
        }

    def __str__(self) -> str:
        return f"[{self.severity}] {self.code} {self.location}: {self.message}"


@dataclass
class Lesson:
    id: str
    title: str
    minutes: int
    focus: str
    task: str
    evidence: str
    prereqs: list[str] = field(default_factory=list)
    code: str | None = None
    deep: str | None = None
    deep_markdown: str | None = None
    art: dict[str, Any] | None = None
    tags: list[str] = field(default_factory=list)
    status: str = "authored"

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Lesson":
        return cls(
            id=str(data["id"]),
            title=str(data["title"]),
            minutes=int(data.get("minutes", 60)),
            focus=str(data["focus"]),
            task=str(data["task"]),
            evidence=str(data["evidence"]),
            prereqs=[str(item) for item in data.get("prereqs", [])],
            code=data.get("code"),
            deep=data.get("deep"),
            deep_markdown=data.get("deep_markdown"),
            art=data.get("art"),
            tags=[str(item) for item in data.get("tags", [])],
            status=str(data.get("status", "authored")),
        )

    def to_dict(self) -> dict[str, Any]:
        data: dict[str, Any] = {
            "id": self.id,
            "title": self.title,
            "minutes": self.minutes,
            "focus": self.focus,
            "task": self.task,
            "evidence": self.evidence,
            "prereqs": list(self.prereqs),
            "tags": list(self.tags),
            "status": self.status,
        }
        if self.code:
            data["code"] = self.code
        if self.deep:
            data["deep"] = self.deep
        if self.deep_markdown:
            data["deep_markdown"] = self.deep_markdown
        if self.art:
            data["art"] = self.art
        return data


@dataclass
class Module:
    id: str
    title: str
    level: str
    strand: str
    big_idea: str
    outcomes: list[str]
    lessons: list[Lesson]
    lab: str
    assessment: str
    sources: list[str] = field(default_factory=list)
    status: str = "authored"

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Module":
        return cls(
            id=str(data["id"]),
            title=str(data["title"]),
            level=str(data["level"]),
            strand=str(data["strand"]),
            big_idea=str(data["big_idea"]),
            outcomes=[str(item) for item in data.get("outcomes", [])],
            lessons=[Lesson.from_dict(item) for item in data.get("lessons", [])],
            lab=str(data["lab"]),
            assessment=str(data["assessment"]),
            sources=[str(item) for item in data.get("sources", [])],
            status=str(data.get("status", "authored")),
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "title": self.title,
            "level": self.level,
            "strand": self.strand,
            "big_idea": self.big_idea,
            "outcomes": list(self.outcomes),
            "lessons": [lesson.to_dict() for lesson in self.lessons],
            "lab": self.lab,
            "assessment": self.assessment,
            "sources": list(self.sources),
            "status": self.status,
        }


@dataclass
class Track:
    id: str
    title: str
    subtitle: str
    description: str
    colour: str
    modules: list[Module]
    progression: list[str] = field(default_factory=list)
    scope_note: str = ""
    status: str = "authored"

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Track":
        return cls(
            id=str(data["id"]),
            title=str(data["title"]),
            subtitle=str(data["subtitle"]),
            description=str(data["description"]),
            colour=str(data.get("colour", "#8bd5ff")),
            modules=[Module.from_dict(item) for item in data.get("modules", [])],
            progression=[str(item) for item in data.get("progression", [])],
            scope_note=str(data.get("scope_note", "")),
            status=str(data.get("status", "authored")),
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "title": self.title,
            "subtitle": self.subtitle,
            "description": self.description,
            "colour": self.colour,
            "progression": list(self.progression),
            "scope_note": self.scope_note,
            "status": self.status,
            "modules": [module.to_dict() for module in self.modules],
        }

    def lessons(self) -> Iterator[Lesson]:
        for module in self.modules:
            yield from module.lessons

    def modules_at(self, level: str) -> list[Module]:
        return [module for module in self.modules if module.level == level]


@dataclass
class Academy:
    id: str
    title: str
    version: str
    released: str
    description: str
    tracks: list[Track]
    sources: dict[str, dict[str, Any]]
    records: list[dict[str, Any]]
    language_art: list[dict[str, Any]]
    policies: dict[str, Any] = field(default_factory=dict)
    levels: dict[str, str] = field(default_factory=lambda: dict(LEVEL_NAMES))

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Academy":
        levels = data.get("levels", {})
        if isinstance(levels, list):
            levels = {str(item["id"]): str(item["name"]) for item in levels}
        return cls(
            id=str(data["id"]),
            title=str(data["title"]),
            version=str(data["version"]),
            released=str(data["released"]),
            description=str(data["description"]),
            tracks=[Track.from_dict(item) for item in data.get("tracks", [])],
            sources={str(key): dict(value) for key, value in data.get("sources", {}).items()},
            records=[dict(item) for item in data.get("records", [])],
            language_art=[dict(item) for item in data.get("language_art", [])],
            policies=dict(data.get("policies", {})),
            levels={str(key): str(value) for key, value in levels.items()},
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "title": self.title,
            "version": self.version,
            "released": self.released,
            "description": self.description,
            "levels": dict(self.levels),
            "policies": dict(self.policies),
            "tracks": [track.to_dict() for track in self.tracks],
            "sources": dict(self.sources),
            "records": [dict(item) for item in self.records],
            "language_art": [dict(item) for item in self.language_art],
        }

    # ---------------------------------------------------------------- helpers
    def track(self, track_id: str) -> Track:
        for track in self.tracks:
            if track.id == track_id:
                return track
        raise KeyError(f"unknown track: {track_id}")

    def lessons(self) -> Iterator[Lesson]:
        for track in self.tracks:
            yield from track.lessons()

    def lesson_map(self) -> dict[str, Lesson]:
        return {lesson.id: lesson for lesson in self.lessons()}

    def module_for(self, lesson_id: str) -> Module:
        for module in (item for track in self.tracks for item in track.modules):
            if any(lesson.id == lesson_id for lesson in module.lessons):
                return module
        raise KeyError(lesson_id)

    def track_for(self, lesson_id: str) -> Track:
        for track in self.tracks:
            if any(lesson.id == lesson_id for lesson in track.lessons()):
                return track
        raise KeyError(lesson_id)

    def stats(self) -> dict[str, Any]:
        by_track = {}
        for track in self.tracks:
            lessons = list(track.lessons())
            by_track[track.id] = {
                "title": track.title,
                "modules": len(track.modules),
                "lessons": len(lessons),
                "minutes": sum(lesson.minutes for lesson in lessons),
                "deep_lessons": sum(1 for lesson in lessons if lesson.deep_markdown),
            }
        lessons = list(self.lessons())
        return {
            "tracks": len(self.tracks),
            "modules": sum(len(track.modules) for track in self.tracks),
            "lessons": len(lessons),
            "minutes": sum(lesson.minutes for lesson in lessons),
            "hours": round(sum(lesson.minutes for lesson in lessons) / 60, 1),
            "deep_lessons": sum(1 for lesson in lessons if lesson.deep_markdown),
            "levels": len(self.levels),
            "sources": len(self.sources),
            "records": len(self.records),
            "language_art_cards": len(self.language_art),
            "by_track": by_track,
        }

    def prerequisites(self, lesson_id: str) -> list[str]:
        """Return the transitive prerequisite closure in dependency order."""
        lessons = self.lesson_map()
        seen: set[str] = set()
        ordered: list[str] = []

        def visit(current: str) -> None:
            if current in seen:
                return
            if current not in lessons:
                raise KeyError(current)
            for parent in lessons[current].prereqs:
                visit(parent)
            seen.add(current)
            ordered.append(current)

        visit(lesson_id)
        return ordered

    def search(self, query: str, track: str | None = None, level: str | None = None) -> list[dict[str, Any]]:
        terms = [term for term in re.split(r"\s+", query.lower().strip()) if term]
        results: list[tuple[int, dict[str, Any]]] = []
        for current_track in self.tracks:
            if track and current_track.id != track:
                continue
            for module in current_track.modules:
                if level and module.level != level:
                    continue
                haystacks = {
                    "module": " ".join([module.title, module.big_idea, module.strand, *module.outcomes]).lower(),
                    "track": " ".join([current_track.title, current_track.subtitle]).lower(),
                }
                for lesson in module.lessons:
                    text = " ".join(
                        [lesson.title, lesson.focus, lesson.task, lesson.evidence, " ".join(lesson.tags)]
                    ).lower()
                    score = 0
                    for term in terms:
                        if term in lesson.title.lower():
                            score += 8
                        if term in text:
                            score += 4
                        if term in haystacks["module"]:
                            score += 2
                        if term in haystacks["track"]:
                            score += 1
                    if not terms or score:
                        results.append(
                            (
                                score,
                                {
                                    "id": lesson.id,
                                    "title": lesson.title,
                                    "track": current_track.id,
                                    "track_title": current_track.title,
                                    "level": module.level,
                                    "module": module.id,
                                    "module_title": module.title,
                                    "focus": lesson.focus,
                                    "minutes": lesson.minutes,
                                },
                            )
                        )
        results.sort(key=lambda item: (-item[0], item[1]["id"]))
        return [item[1] for item in results]

    # -------------------------------------------------------------- validation
    def validate(self) -> list[Issue]:
        issues: list[Issue] = []

        def error(code: str, location: str, message: str) -> None:
            issues.append(Issue("error", code, location, message))

        def warning(code: str, location: str, message: str) -> None:
            issues.append(Issue("warning", code, location, message))

        if not self.id or not self.version:
            error("academy.identity", "academy", "id and version are required")
        if not self.tracks:
            error("academy.empty", "academy", "at least one track is required")

        track_ids = [track.id for track in self.tracks]
        if len(track_ids) != len(set(track_ids)):
            error("track.duplicate", "academy", "track ids must be unique")
        for expected in TRACK_IDS:
            if expected not in track_ids:
                error("track.missing", "academy", f"required track missing: {expected}")

        module_ids: dict[str, Module] = {}
        lesson_ids: dict[str, Lesson] = {}
        lesson_owner: dict[str, str] = {}
        for track in self.tracks:
            if not track.modules:
                error("track.empty", track.id, "track has no modules")
            levels_seen = {module.level for module in track.modules}
            for level in LEVEL_IDS:
                if level not in levels_seen:
                    warning("track.level_missing", track.id, f"no module at {level} ({self.levels.get(level, '')})")
            for module in track.modules:
                if module.id in module_ids:
                    error("module.duplicate", module.id, "module id must be unique")
                module_ids[module.id] = module
                if module.level not in LEVEL_IDS:
                    error("module.level", module.id, f"invalid level: {module.level}")
                if len(module.outcomes) < 3:
                    error("module.outcomes", module.id, "at least three outcomes are required")
                if len(module.lessons) < 2:
                    error("module.lessons", module.id, "at least two lessons are required")
                if not module.big_idea or not module.lab or not module.assessment:
                    error("module.spec", module.id, "big_idea, lab and assessment are required")
                if not module.sources:
                    warning("module.sources", module.id, "no source ids attached")
                for source_id in module.sources:
                    if source_id not in self.sources:
                        error("module.source", module.id, f"unknown source: {source_id}")
                for lesson in module.lessons:
                    if lesson.id in lesson_ids:
                        error("lesson.duplicate", lesson.id, "lesson id must be unique")
                    lesson_ids[lesson.id] = lesson
                    lesson_owner[lesson.id] = track.id
                    if lesson.minutes < 10 or lesson.minutes > 600:
                        warning("lesson.minutes", lesson.id, f"unusual duration: {lesson.minutes}")
                    for field_name in ("focus", "task", "evidence"):
                        if not getattr(lesson, field_name).strip():
                            error("lesson.field", lesson.id, f"{field_name} is empty")
                    if lesson.status not in {"authored", "reviewed", "candidate"}:
                        warning("lesson.status", lesson.id, f"unknown status: {lesson.status}")
                    if lesson.deep_markdown and not lesson.deep:
                        warning("lesson.deep", lesson.id, "deep_markdown has no deep path")
                    if lesson.deep and not lesson.deep_markdown:
                        warning("lesson.deep", lesson.id, "deep path has no embedded markdown")
                    if lesson.code:
                        self._validate_code(lesson, error)

        # Prerequisite integrity.
        for lesson_id, lesson in lesson_ids.items():
            for parent in lesson.prereqs:
                if parent not in lesson_ids:
                    error("prereq.missing", lesson_id, f"unknown prerequisite: {parent}")
                elif parent == lesson_id:
                    error("prereq.self", lesson_id, "lesson depends on itself")

        # Cycle detection with DFS colouring.
        visiting: set[str] = set()
        done: set[str] = set()

        def visit(node: str, trail: list[str]) -> None:
            if node in done:
                return
            if node in visiting:
                cycle = " -> ".join(trail + [node])
                error("prereq.cycle", node, f"prerequisite cycle: {cycle}")
                return
            visiting.add(node)
            for parent in lesson_ids[node].prereqs:
                if parent in lesson_ids:
                    visit(parent, trail + [node])
            visiting.remove(node)
            done.add(node)

        for lesson_id in lesson_ids:
            visit(lesson_id, [])

        # Programming examples must never write into the caller's current dir.
        for track in self.tracks:
            if track.id != "programming":
                continue
            for lesson in track.lessons():
                if not lesson.code:
                    continue
                for pattern in UNSAFE_PATTERNS:
                    if pattern.search(lesson.code):
                        error("programming.unsafe_example", lesson.id, "unsafe filesystem example")
                if ("open(" in lesson.code or "unlink(" in lesson.code) and not any(
                    marker in lesson.code for marker in SAFE_WRITE_MARKERS
                ):
                    warning(
                        "programming.write_isolation",
                        lesson.id,
                        "file example should use a temporary directory",
                    )

        # Science must be a ladder, not a single survey course.
        science = next((track for track in self.tracks if track.id == "science"), None)
        if science:
            strands = {module.strand for module in science.modules}
            for strand in SCIENCE_STRANDS:
                if strand not in strands:
                    error("science.strand_missing", "science", f"required strand missing: {strand}")
            for level in LEVEL_IDS:
                if not science.modules_at(level):
                    error("science.level_missing", "science", f"no science content at {level}")

        # Language arts must expose the editable art cards the learner needs.
        if not self.language_art:
            error("languages.art_missing", "languages", "language art cards are required")
        art_ids = set()
        for card in self.language_art:
            card_id = str(card.get("id", ""))
            if not card_id:
                error("languages.art_id", "languages", "art card missing id")
            if card_id in art_ids:
                error("languages.art_duplicate", card_id, "art card id must be unique")
            art_ids.add(card_id)
            for field_name in ("headword", "prompt"):
                if not str(card.get(field_name, "")).strip():
                    error("languages.art_field", card_id, f"missing {field_name}")

        # Records are provenance, not decoration.
        record_ids = set()
        for record in self.records:
            record_id = str(record.get("id", ""))
            if not record_id:
                error("record.id", "records", "record missing id")
            if record_id in record_ids:
                error("record.duplicate", record_id, "record id must be unique")
            record_ids.add(record_id)
            for field_name in ("source", "title", "locator", "use"):
                if not str(record.get(field_name, "")).strip():
                    error("record.field", record_id, f"missing {field_name}")

        # Source registry shape.
        for source_id, source in self.sources.items():
            for field_name in ("title", "url", "licence", "use"):
                if not str(source.get(field_name, "")).strip():
                    error("source.field", source_id, f"missing {field_name}")

        return issues

    def _validate_code(self, lesson: Lesson, error: Any) -> None:
        code = lesson.code or ""
        if "\t" in code:
            error("lesson.code_tabs", lesson.id, "code examples must use spaces, not tabs")
        if len(code) > 12000:
            error("lesson.code_size", lesson.id, "code example is too large for a lesson card")


def load_academy(data: dict[str, Any]) -> Academy:
    academy = Academy.from_dict(data)
    issues = academy.validate()
    errors = [issue for issue in issues if issue.severity == "error"]
    if errors:
        detail = "\n".join(str(issue) for issue in errors[:20])
        raise CurriculumError(f"catalog has {len(errors)} error(s):\n{detail}")
    return academy
