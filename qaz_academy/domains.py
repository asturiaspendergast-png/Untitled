"""The QAZ Academy domain map: 21 domains and their 224 charter subtopics.

The charter's breadth model is not a second curriculum.  It is a subject index
over the same academy: each subtopic names the lessons whose *focus* teaches it,
or records that no lesson link has been reviewed yet.  Keeping the unresolved
state explicit is the point -- a keyword guess would turn search into a false
curriculum claim.

The inventory in ``data/domains.json`` was transcribed from the twenty-one
full-depth domain files recovered in the 2026-10-28 education intake.  A second
focus-based coverage pass reviewed all 224 subtopics and links 121 to current
lessons (22 full, 99 partial); the other 103 stay explicit gaps because no
current lesson was found to teach them. Release A added six learning-science
packs in ``SCI-L4-06`` and closed six of the original gaps.  The links are candidates for a
specialist, not a substitute for that review.  The
method is described in ``docs/volumes/V15_academy/V15.50_domain_map.md``.
"""
from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Iterator
import json

from .model import Academy, Issue

SCHEMA_VERSION = 1
EXPECTED_DOMAINS = 21
EXPECTED_SUBTOPICS = 224
COVERAGE_VERDICTS = ("full", "partial", "none")
MAX_LESSONS_PER_SUBTOPIC = 3
DOMAINS_PATH = Path(__file__).resolve().parent / "data" / "domains.json"


class DomainMapError(ValueError):
    """A domain map that cannot be loaded or does not pass its integrity gate."""

    def __init__(self, message: str, issues: list[Issue] | None = None) -> None:
        super().__init__(message)
        self.issues = list(issues or [])


@dataclass
class Subtopic:
    id: str
    name: str
    description: str
    lessons: list[str] = field(default_factory=list)
    coverage: str = "none"

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Subtopic":
        return cls(
            id=str(data.get("id", "")).strip(),
            name=str(data.get("name", "")).strip(),
            description=str(data.get("description", "")).strip(),
            lessons=[str(item).strip() for item in data.get("lessons", []) if str(item).strip()],
            coverage=str(data.get("coverage", "none")).strip(),
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "name": self.name,
            "description": self.description,
            "lessons": list(self.lessons),
            "coverage": self.coverage,
        }


@dataclass
class Domain:
    id: str
    name: str
    source: str
    subtopics: list[Subtopic] = field(default_factory=list)

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "Domain":
        return cls(
            id=str(data.get("id", "")).strip(),
            name=str(data.get("name", "")).strip(),
            source=str(data.get("source", "")).strip(),
            subtopics=[
                Subtopic.from_dict(item)
                for item in data.get("subtopics", [])
                if isinstance(item, dict)
            ],
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "name": self.name,
            "source": self.source,
            "subtopics": [subtopic.to_dict() for subtopic in self.subtopics],
        }


@dataclass
class DomainMap:
    schema: int
    source: dict[str, Any]
    mapping_note: str
    domains: list[Domain]

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "DomainMap":
        return cls(
            schema=int(data.get("schema", 0)),
            source=dict(data.get("source", {})),
            mapping_note=str(data.get("mapping_note", "")).strip(),
            domains=[
                Domain.from_dict(item)
                for item in data.get("domains", [])
                if isinstance(item, dict)
            ],
        )

    def subtopics(self) -> Iterator[Subtopic]:
        for domain in self.domains:
            yield from domain.subtopics

    def lesson_ids(self) -> set[str]:
        return {
            lesson_id
            for subtopic in self.subtopics()
            for lesson_id in subtopic.lessons
        }

    def stats(self) -> dict[str, Any]:
        coverage = {verdict: 0 for verdict in COVERAGE_VERDICTS}
        mapped = 0
        subtopics = list(self.subtopics())
        for subtopic in subtopics:
            if subtopic.coverage in coverage:
                coverage[subtopic.coverage] += 1
            if subtopic.lessons:
                mapped += 1
        if mapped == 0:
            status = "inventory-only"
        elif mapped < len(subtopics):
            status = "in-progress"
        else:
            status = "complete"
        return {
            "domains": len(self.domains),
            "subtopics": len(subtopics),
            "mapped": mapped,
            "unmapped": len(subtopics) - mapped,
            "coverage": coverage,
            "mapping_status": status,
            "unmapped_by_domain": {
                domain.id: sum(1 for subtopic in domain.subtopics if not subtopic.lessons)
                for domain in self.domains
            },
        }

    def to_dict(self) -> dict[str, Any]:
        return {
            "schema": self.schema,
            "source": dict(self.source),
            "mapping_note": self.mapping_note,
            "domains": [domain.to_dict() for domain in self.domains],
            "stats": self.stats(),
        }


def load_domains(
    academy: Academy | None = None, *, path: str | Path | None = None
) -> DomainMap:
    """Load the bundled domain map, or one at *path*, and validate it."""
    source_path = Path(path) if path else DOMAINS_PATH
    try:
        raw = json.loads(source_path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise DomainMapError(f"domain map not found: {source_path}") from exc
    except json.JSONDecodeError as exc:
        raise DomainMapError(f"domain map is not valid JSON ({source_path}): {exc}") from exc
    if not isinstance(raw, dict):
        raise DomainMapError(f"domain map root must be an object: {source_path}")

    domain_map = DomainMap.from_dict(raw)
    found = validate_domain_map(domain_map, academy)
    errors = [issue for issue in found if issue.severity == "error"]
    if errors:
        detail = "\n".join(str(issue) for issue in errors[:20])
        raise DomainMapError(
            f"domain map has {len(errors)} error(s):\n{detail}", found
        )
    return domain_map


def validate_domain_map(
    domain_map: DomainMap, academy: Academy | None = None
) -> list[Issue]:
    """Return every structural or referential error in *domain_map*."""
    issues: list[Issue] = []

    def error(code: str, location: str, message: str) -> None:
        issues.append(Issue("error", code, location, message))

    if domain_map.schema != SCHEMA_VERSION:
        error(
            "domain.schema",
            "domains",
            f"unsupported schema {domain_map.schema!r}; expected {SCHEMA_VERSION}",
        )
    for field_name in ("title", "locator", "retrieved"):
        if not str(domain_map.source.get(field_name, "")).strip():
            error("domain.source", "domains", f"source is missing {field_name}")
    if not domain_map.mapping_note:
        error("domain.mapping_note", "domains", "mapping note is required")

    if len(domain_map.domains) != EXPECTED_DOMAINS:
        error(
            "domain.count",
            "domains",
            f"expected {EXPECTED_DOMAINS} domains, found {len(domain_map.domains)}",
        )

    subtopics = list(domain_map.subtopics())
    if len(subtopics) != EXPECTED_SUBTOPICS:
        error(
            "domain.subtopic_count",
            "domains",
            f"expected {EXPECTED_SUBTOPICS} subtopics, found {len(subtopics)}",
        )

    lessons = academy.lesson_map() if academy is not None else None
    domain_ids: set[str] = set()
    domain_names: set[str] = set()
    subtopic_ids: set[str] = set()
    subtopic_pairs: set[tuple[str, str]] = set()

    for domain in domain_map.domains:
        location = domain.id or "domain"
        if not domain.id:
            error("domain.id", location, "domain has no id")
        elif domain.id in domain_ids:
            error("domain.duplicate_id", location, "domain id must be unique")
        domain_ids.add(domain.id)

        if not domain.name:
            error("domain.name", location, "domain has no name")
        elif domain.name in domain_names:
            error("domain.duplicate_name", location, "domain name must be unique")
        domain_names.add(domain.name)

        if not domain.source:
            error("domain.domain_source", location, "source file is required")
        if not domain.subtopics:
            error("domain.empty", location, "domain has no subtopics")

        for subtopic in domain.subtopics:
            sub_location = subtopic.id or f"{location}/subtopic"
            if not subtopic.id:
                error("domain.subtopic_id", sub_location, "subtopic has no id")
            elif subtopic.id in subtopic_ids:
                error("domain.subtopic_duplicate_id", sub_location, "subtopic id must be unique")
            subtopic_ids.add(subtopic.id)

            if not subtopic.name:
                error("domain.subtopic_name", sub_location, "subtopic has no name")
            pair = (domain.id, subtopic.name)
            if pair in subtopic_pairs:
                error(
                    "domain.subtopic_duplicate_name",
                    sub_location,
                    "subtopic name must be unique within its domain",
                )
            subtopic_pairs.add(pair)

            if subtopic.coverage not in COVERAGE_VERDICTS:
                error(
                    "domain.coverage",
                    sub_location,
                    f"unknown coverage verdict {subtopic.coverage!r}",
                )
            if len(subtopic.lessons) > MAX_LESSONS_PER_SUBTOPIC:
                error(
                    "domain.too_many_lessons",
                    sub_location,
                    f"at most {MAX_LESSONS_PER_SUBTOPIC} lessons may be named",
                )
            if len(subtopic.lessons) != len(set(subtopic.lessons)):
                error("domain.duplicate_lesson", sub_location, "lesson links must be unique")
            if subtopic.lessons and subtopic.coverage == "none":
                error(
                    "domain.coverage_mismatch",
                    sub_location,
                    "a subtopic with lessons cannot have coverage 'none'",
                )
            if not subtopic.lessons and subtopic.coverage != "none":
                error(
                    "domain.coverage_mismatch",
                    sub_location,
                    "a subtopic without lessons must have coverage 'none'",
                )
            if lessons is not None:
                for lesson_id in subtopic.lessons:
                    if lesson_id not in lessons:
                        error(
                            "domain.unknown_lesson",
                            sub_location,
                            f"unknown lesson: {lesson_id}",
                        )

    return issues


def format_domain_map(domain_map: DomainMap, *, subtopics: bool = False) -> str:
    """Render the coverage report; mapped counts are never inferred from keywords."""
    stats = domain_map.stats()
    lines = [
        f"QAZ Academy domain map — {stats['domains']} domains / {stats['subtopics']} subtopics",
        f"mapping status: {stats['mapping_status']}",
        (
            f"coverage: full {stats['coverage']['full']} · "
            f"partial {stats['coverage']['partial']} · none {stats['coverage']['none']}"
        ),
        f"mapped: {stats['mapped']}/{stats['subtopics']} subtopics",
        "",
        "A 'none' verdict means no lesson link has been reviewed yet; it is not proof",
        "that no lesson teaches the subtopic. The inventory is complete, the mapping is not.",
        "",
    ]
    width = max(len(domain.name) for domain in domain_map.domains)
    for domain in domain_map.domains:
        mapped = sum(1 for subtopic in domain.subtopics if subtopic.lessons)
        lines.append(
            f"{domain.id}  {domain.name:<{width}}  {mapped:>2}/{len(domain.subtopics):>2} mapped"
        )
        if subtopics:
            for subtopic in domain.subtopics:
                suffix = f" -> {', '.join(subtopic.lessons)}" if subtopic.lessons else ""
                lines.append(
                    f"    {subtopic.id}  {subtopic.name}  [{subtopic.coverage}]{suffix}"
                )
    return "\n".join(lines)
