"""Structured method records for QAZ Academy.

A method record states *why* a lesson is shaped the way it is.  The fields are
deliberately stricter than a free-text teaching note: a claim without evidence,
or a record pointing at a lesson that no longer exists, is refused at load time.

The pilot records in ``data/methods.json`` were transcribed from the Notion
``QAZ Method Catalog Pilot v1`` page.  Their target nodes are preserved in
``source_target`` and their exact source anchors in ``provenance``.  ``used_by``
is populated only where a current lesson explicitly names the method in its task;
otherwise it stays empty and the record reports itself as unmapped.  They remain candidates: the source itself
labels them pilot hypotheses, not validated effectiveness claims.
"""
from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
from typing import Any
import json
import re

from .model import Academy, Issue

SCHEMA_VERSION = 1
METHODS_PATH = Path(__file__).resolve().parent / "data" / "methods.json"
METHOD_STATUSES = ("candidate", "supported", "rejected")
METHOD_ID = re.compile(r"^MTH-\d{4}$")
PLACEHOLDER_EVIDENCE = {"", "tbd", "todo", "n/a", "none", "placeholder"}
PROVENANCE_PREFIXES = ("notion:", "repo:", "file:", "measurement:")


class MethodError(ValueError):
    """A method catalog that cannot be loaded or does not pass its integrity gate."""

    def __init__(self, message: str, issues: list[Issue] | None = None) -> None:
        super().__init__(message)
        self.issues = list(issues or [])


@dataclass
class MethodRecord:
    id: str
    name: str
    claim: str
    evidence: str
    status: str
    used_by: list[str]
    source_target: str = ""
    type: str = ""
    mechanism: str = ""
    review_status: str = ""
    provenance: str = ""

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "MethodRecord":
        return cls(
            id=str(data.get("id", "")).strip(),
            name=str(data.get("name", "")).strip(),
            claim=str(data.get("claim", "")).strip(),
            evidence=str(data.get("evidence", "")).strip(),
            status=str(data.get("status", "")).strip(),
            used_by=[str(item).strip() for item in data.get("used_by", []) if str(item).strip()],
            source_target=str(data.get("source_target", "")).strip(),
            type=str(data.get("type", "")).strip(),
            mechanism=str(data.get("mechanism", "")).strip(),
            review_status=str(data.get("review_status", "")).strip(),
            provenance=str(data.get("provenance", "")).strip(),
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "name": self.name,
            "claim": self.claim,
            "evidence": self.evidence,
            "status": self.status,
            "used_by": list(self.used_by),
            "mapping_status": "mapped" if self.used_by else "unmapped",
            "source_target": self.source_target,
            "type": self.type,
            "mechanism": self.mechanism,
            "review_status": self.review_status,
            "provenance": self.provenance,
        }


@dataclass
class MethodCatalog:
    schema: int
    source: dict[str, Any]
    records: list[MethodRecord] = field(default_factory=list)

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "MethodCatalog":
        return cls(
            schema=int(data.get("schema", 0)),
            source=dict(data.get("source", {})),
            records=[
                MethodRecord.from_dict(item)
                for item in data.get("records", [])
                if isinstance(item, dict)
            ],
        )

    def stats(self) -> dict[str, Any]:
        statuses = {status: 0 for status in METHOD_STATUSES}
        for record in self.records:
            if record.status in statuses:
                statuses[record.status] += 1
        used = {lesson for record in self.records for lesson in record.used_by}
        mapped = sum(1 for record in self.records if record.used_by)
        return {
            "records": len(self.records),
            "statuses": statuses,
            "lessons_used": len(used),
            "mapped": mapped,
            "unmapped": len(self.records) - mapped,
            "pilots": sum(1 for record in self.records if record.review_status == "Pilot"),
            "candidates": sum(1 for record in self.records if record.review_status == "Candidate"),
        }

    def to_dict(self) -> dict[str, Any]:
        return {
            "schema": self.schema,
            "source": dict(self.source),
            "records": [record.to_dict() for record in self.records],
            "stats": self.stats(),
        }


def load_methods(
    academy: Academy | None = None, *, path: str | Path | None = None
) -> MethodCatalog:
    """Load the bundled method records, or those at *path*, and validate them."""
    source_path = Path(path) if path else METHODS_PATH
    try:
        raw = json.loads(source_path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise MethodError(f"method catalog not found: {source_path}") from exc
    except json.JSONDecodeError as exc:
        raise MethodError(f"method catalog is not valid JSON ({source_path}): {exc}") from exc
    if not isinstance(raw, dict):
        raise MethodError(f"method catalog root must be an object: {source_path}")

    catalog = MethodCatalog.from_dict(raw)
    found = validate_methods(catalog, academy)
    errors = [issue for issue in found if issue.severity == "error"]
    if errors:
        detail = "\n".join(str(issue) for issue in errors[:20])
        raise MethodError(
            f"method catalog has {len(errors)} error(s):\n{detail}", found
        )
    return catalog


def validate_methods(
    catalog: MethodCatalog, academy: Academy | None = None
) -> list[Issue]:
    """Return every structural or referential error in *catalog*."""
    issues: list[Issue] = []

    def error(code: str, location: str, message: str) -> None:
        issues.append(Issue("error", code, location, message))

    if catalog.schema != SCHEMA_VERSION:
        error(
            "method.schema",
            "methods",
            f"unsupported schema {catalog.schema!r}; expected {SCHEMA_VERSION}",
        )
    for field_name in ("title", "locator", "retrieved"):
        if not str(catalog.source.get(field_name, "")).strip():
            error("method.source", "methods", f"source is missing {field_name}")
    if not catalog.records:
        error("method.empty", "methods", "at least one method record is required")

    known_lessons = academy.lesson_map() if academy is not None else None
    record_ids: set[str] = set()
    for record in catalog.records:
        location = record.id or "method"
        if not METHOD_ID.match(record.id):
            error("method.id", location, "method id must look like MTH-0001")
        if record.id in record_ids:
            error("method.duplicate_id", location, "method id must be unique")
        record_ids.add(record.id)

        for field_name in ("name", "claim", "evidence", "status"):
            if not getattr(record, field_name):
                error("method.field", location, f"missing {field_name}")
        if record.status and record.status not in METHOD_STATUSES:
            error(
                "method.status",
                location,
                f"status must be one of {', '.join(METHOD_STATUSES)}",
            )
        if record.evidence.lower() in PLACEHOLDER_EVIDENCE:
            error("method.evidence", location, "evidence must name a source or measurement")
        if not record.review_status:
            error("method.review_status", location, "review status is required")
        if not record.provenance:
            error("method.provenance", location, "provenance is required")
        elif not record.provenance.startswith(PROVENANCE_PREFIXES):
            error(
                "method.provenance",
                location,
                "provenance must start with notion:, repo:, file: or measurement:",
            )
        if len(record.used_by) != len(set(record.used_by)):
            error("method.duplicate_lesson", location, "lesson links must be unique")
        if known_lessons is not None:
            for lesson_id in record.used_by:
                if lesson_id not in known_lessons:
                    error("method.unknown_lesson", location, f"unknown lesson: {lesson_id}")

    return issues


def format_methods(catalog: MethodCatalog) -> str:
    stats = catalog.stats()
    lines = [
        f"QAZ method records — {stats['records']} record(s)",
        (
            f"status: candidate {stats['statuses']['candidate']} · "
            f"supported {stats['statuses']['supported']} · "
            f"rejected {stats['statuses']['rejected']}"
        ),
        (
            f"review stage: pilot {stats['pilots']} · "
            f"candidate {stats['candidates']} · mapped {stats['mapped']} · "
            f"unmapped {stats['unmapped']} · lessons cited {stats['lessons_used']}"
        ),
        "",
    ]
    for record in catalog.records:
        lines += [
            f"{record.id}  {record.name}  [{record.status} / {record.review_status}]",
            f"    claim: {record.claim}",
            f"    evidence: {record.evidence}",
            f"    provenance: {record.provenance}",
            (
                f"    used by: {', '.join(record.used_by)}"
                if record.used_by
                else "    used by: unmapped (no reviewed lesson link)"
            ),
        ]
        if record.source_target:
            lines.append(f"    source target: {record.source_target}")
        lines.append("")
    return "\n".join(lines).rstrip()
