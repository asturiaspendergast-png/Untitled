"""Structured assessment records for QAZ Academy.

An assessment record is a design, not a learner result.  It states what evidence
a target capability requires, the decision rule, and where the design came from.
A record without evidence or provenance is refused at load time, as is a lesson
or domain reference that does not resolve.

The eight records in ``data/assessments.json`` were transcribed from the Notion
``QAZ Assessment Catalog Pilot v1`` page.  They are structured pilot designs, not
validated tests.  ``lesson`` and ``domain``/``subtopic`` are populated only where
a current lesson task or the domain inventory explicitly supports the link;
otherwise the record stays unmapped rather than carrying an inferred target.
"""
from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
from typing import Any
import json
import re

from .domains import DomainMap
from .model import Academy, Issue

SCHEMA_VERSION = 1
ASSESSMENTS_PATH = Path(__file__).resolve().parent / "data" / "assessments.json"
ASSESSMENT_STATUSES = ("candidate", "supported", "rejected")
ASSESSMENT_ID = re.compile(r"^ASM-\d{4}$")
PLACEHOLDER_VALUES = {
    "",
    "tbd",
    "todo",
    "n/a",
    "none",
    "placeholder",
    "unknown",
    "unsourced",
}
PLACEHOLDER_PREFIXES = ("todo", "tbd", "fixme", "placeholder", "lorem ipsum")
PROVENANCE_PREFIXES = ("notion:", "repo:", "file:", "measurement:")


class AssessmentError(ValueError):
    """An assessment catalog that cannot be loaded or fails its integrity gate."""

    def __init__(self, message: str, issues: list[Issue] | None = None) -> None:
        super().__init__(message)
        self.issues = list(issues or [])


def _text(value: Any) -> str:
    return "" if value is None else str(value).strip()


def _is_placeholder(value: str) -> bool:
    """Whether *value* is an unfilled marker rather than content."""
    text = value.strip().lower().rstrip(".!")
    if text in PLACEHOLDER_VALUES:
        return True
    if text.startswith("<") and text.endswith(">"):
        return True
    return any(re.match(rf"^{re.escape(prefix)}\b", text) for prefix in PLACEHOLDER_PREFIXES)


@dataclass
class AssessmentRecord:
    id: str
    name: str
    type: str
    source_target: str
    evidence: str
    status: str
    review_status: str
    provenance: str
    lesson: str = ""
    domain: str = ""
    subtopic: str = ""
    notes: str = ""

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "AssessmentRecord":
        return cls(
            id=_text(data.get("id")),
            name=_text(data.get("name")),
            type=_text(data.get("type")),
            source_target=_text(data.get("source_target")),
            evidence=_text(data.get("evidence")),
            status=_text(data.get("status")),
            review_status=_text(data.get("review_status")),
            provenance=_text(data.get("provenance")),
            lesson=_text(data.get("lesson")),
            domain=_text(data.get("domain")),
            subtopic=_text(data.get("subtopic")),
            notes=_text(data.get("notes")),
        )

    def mapping_status(self) -> str:
        if self.lesson and (self.domain or self.subtopic):
            return "lesson+domain"
        if self.lesson:
            return "lesson"
        if self.domain or self.subtopic:
            return "domain"
        return "unmapped"

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "name": self.name,
            "type": self.type,
            "source_target": self.source_target,
            "evidence": self.evidence,
            "status": self.status,
            "review_status": self.review_status,
            "provenance": self.provenance,
            "lesson": self.lesson or None,
            "domain": self.domain or None,
            "subtopic": self.subtopic or None,
            "notes": self.notes,
            "mapping_status": self.mapping_status(),
        }


@dataclass
class AssessmentCatalog:
    schema: int
    source: dict[str, Any]
    mapping_note: str
    records: list[AssessmentRecord] = field(default_factory=list)

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "AssessmentCatalog":
        return cls(
            schema=int(data.get("schema", 0)),
            source=dict(data.get("source", {})),
            mapping_note=_text(data.get("mapping_note")),
            records=[
                AssessmentRecord.from_dict(item)
                for item in data.get("records", [])
                if isinstance(item, dict)
            ],
        )

    def stats(self) -> dict[str, Any]:
        statuses = {status: 0 for status in ASSESSMENT_STATUSES}
        for record in self.records:
            if record.status in statuses:
                statuses[record.status] += 1
        mapped = sum(1 for record in self.records if record.mapping_status() != "unmapped")
        lesson_links = sum(1 for record in self.records if record.lesson)
        domain_links = sum(
            1 for record in self.records if record.domain or record.subtopic
        )
        return {
            "records": len(self.records),
            "statuses": statuses,
            "pilots": sum(1 for record in self.records if record.review_status == "Pilot"),
            "mapped": mapped,
            "unmapped": len(self.records) - mapped,
            "lesson_links": lesson_links,
            "domain_links": domain_links,
            "lessons_cited": len({record.lesson for record in self.records if record.lesson}),
            "domains_cited": len(
                {record.domain for record in self.records if record.domain}
            ),
        }

    def to_dict(self) -> dict[str, Any]:
        return {
            "schema": self.schema,
            "source": dict(self.source),
            "mapping_note": self.mapping_note,
            "records": [record.to_dict() for record in self.records],
            "stats": self.stats(),
        }


def load_assessments(
    academy: Academy | None = None,
    domain_map: DomainMap | None = None,
    *,
    path: str | Path | None = None,
) -> AssessmentCatalog:
    """Load the bundled assessment designs, or one at *path*, and validate them."""
    source_path = Path(path) if path else ASSESSMENTS_PATH
    try:
        raw = json.loads(source_path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise AssessmentError(f"assessment catalog not found: {source_path}") from exc
    except json.JSONDecodeError as exc:
        raise AssessmentError(
            f"assessment catalog is not valid JSON ({source_path}): {exc}"
        ) from exc
    if not isinstance(raw, dict):
        raise AssessmentError(f"assessment catalog root must be an object: {source_path}")

    raw_records = raw.get("records", [])
    if not isinstance(raw_records, list):
        raise AssessmentError(f"assessment records must be a list: {source_path}")
    if any(not isinstance(item, dict) for item in raw_records):
        raise AssessmentError(f"assessment records must be objects: {source_path}")

    catalog = AssessmentCatalog.from_dict(raw)
    found = validate_assessments(catalog, academy, domain_map)
    errors = [issue for issue in found if issue.severity == "error"]
    if errors:
        detail = "\n".join(str(issue) for issue in errors[:20])
        raise AssessmentError(
            f"assessment catalog has {len(errors)} error(s):\n{detail}", found
        )
    return catalog


def validate_assessments(
    catalog: AssessmentCatalog,
    academy: Academy | None = None,
    domain_map: DomainMap | None = None,
) -> list[Issue]:
    """Return every structural or referential error in *catalog*."""
    issues: list[Issue] = []

    def error(code: str, location: str, message: str) -> None:
        issues.append(Issue("error", code, location, message))

    if catalog.schema != SCHEMA_VERSION:
        error(
            "assessment.schema",
            "assessments",
            f"unsupported schema {catalog.schema!r}; expected {SCHEMA_VERSION}",
        )
    for field_name in ("title", "locator", "retrieved"):
        if not str(catalog.source.get(field_name, "")).strip():
            error("assessment.source", "assessments", f"source is missing {field_name}")
    if not catalog.mapping_note:
        error("assessment.mapping_note", "assessments", "mapping note is required")

    known_lessons = academy.lesson_map() if academy is not None else None
    domain_ids = {domain.id for domain in domain_map.domains} if domain_map else None
    subtopics = (
        {subtopic.id: domain.id for domain in domain_map.domains for subtopic in domain.subtopics}
        if domain_map
        else None
    )

    record_ids: set[str] = set()
    for record in catalog.records:
        location = record.id or "assessment"
        if not ASSESSMENT_ID.match(record.id):
            error("assessment.id", location, "assessment id must look like ASM-0001")
        if record.id in record_ids:
            error("assessment.duplicate_id", location, "assessment id must be unique")
        record_ids.add(record.id)

        for field_name in (
            "name",
            "type",
            "source_target",
            "evidence",
            "status",
            "review_status",
            "provenance",
        ):
            if not getattr(record, field_name):
                error("assessment.field", location, f"missing {field_name}")
        for field_name in ("name", "type", "source_target", "review_status"):
            if _is_placeholder(getattr(record, field_name)):
                error(
                    "assessment.field",
                    location,
                    f"{field_name} must describe real content, not a placeholder",
                )
        if record.status and record.status not in ASSESSMENT_STATUSES:
            error(
                "assessment.status",
                location,
                f"status must be one of {', '.join(ASSESSMENT_STATUSES)}",
            )
        if _is_placeholder(record.evidence):
            error(
                "assessment.evidence",
                location,
                "evidence must describe observable work, not a placeholder",
            )
        if _is_placeholder(record.provenance):
            error(
                "assessment.provenance",
                location,
                "provenance must name a source, not a placeholder",
            )
        elif record.provenance and not any(
            record.provenance.startswith(prefix) and len(record.provenance) > len(prefix)
            for prefix in PROVENANCE_PREFIXES
        ):
            error(
                "assessment.provenance",
                location,
                "provenance must use notion:, repo:, file: or measurement:",
            )

        if record.lesson and known_lessons is not None:
            if record.lesson not in known_lessons:
                error(
                    "assessment.unknown_lesson",
                    location,
                    f"unknown lesson: {record.lesson}",
                )
        if record.subtopic and not record.domain:
            error(
                "assessment.subtopic_domain",
                location,
                "a subtopic reference requires its domain id",
            )
        if record.domain and domain_ids is not None:
            if record.domain not in domain_ids:
                error(
                    "assessment.unknown_domain",
                    location,
                    f"unknown domain: {record.domain}",
                )
        if record.subtopic and subtopics is not None:
            if record.subtopic not in subtopics:
                error(
                    "assessment.unknown_subtopic",
                    location,
                    f"unknown subtopic: {record.subtopic}",
                )
            elif record.domain and subtopics[record.subtopic] != record.domain:
                error(
                    "assessment.domain_mismatch",
                    location,
                    f"{record.subtopic} belongs to {subtopics[record.subtopic]}, not {record.domain}",
                )

    return issues


def format_assessments(catalog: AssessmentCatalog) -> str:
    stats = catalog.stats()
    lines = [
        f"QAZ assessment designs — {stats['records']} record(s)",
        "scope: designs only · learner results not stored",
        (
            f"status: candidate {stats['statuses']['candidate']} · "
            f"supported {stats['statuses']['supported']} · "
            f"rejected {stats['statuses']['rejected']}"
        ),
        (
            f"mapping: {stats['mapped']}/{stats['records']} mapped · "
            f"{stats['unmapped']} unmapped · "
            f"lesson links {stats['lesson_links']} · domain links {stats['domain_links']}"
        ),
        "",
    ]
    if not catalog.records:
        lines.append("no assessment records have been ingested yet")
        return "\n".join(lines)

    for record in catalog.records:
        refs = []
        if record.lesson:
            refs.append(record.lesson)
        if record.subtopic:
            refs.append(record.subtopic)
        elif record.domain:
            refs.append(record.domain)
        mapping = ", ".join(refs) if refs else "unmapped (no reviewed lesson or domain link)"
        lines += [
            f"{record.id}  {record.name}  [{record.status} / {record.review_status}]",
            f"    source target: {record.source_target}",
            f"    evidence: {record.evidence}",
            f"    provenance: {record.provenance}",
            f"    mapping: {mapping}",
        ]
        if record.notes:
            lines.append(f"    notes: {record.notes}")
        lines.append("")
    return "\n".join(lines).rstrip()
