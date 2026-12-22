"""Evidence-backed learning resume export for QAZ Academy.

A resume is a projection over recorded completion events and mastery records.
It never invents a credential, never upgrades completion to mastery, and refuses
a mastery claim that is missing its product, verification test, defence, mentor
decision or assessment date. The same state always produces the same resume.
"""
from __future__ import annotations

from datetime import date
from typing import Any

from .model import Academy
from .operator import FULL_UNITS, OperatorCurriculum, load_operator

SCHEMA = "qaz-learning-resume-v1"
MASTERY_LEVELS = (
    "M0", "M1", "M2", "M3", "M4", "M5", "M6", "M7", "M8", "M9", "M10", "M11",
)
MASTERED_REQUIRED_TEXT = (
    "task", "product", "verification_test", "failure_path", "defence",
    "limitation", "archive", "mentor", "mentor_reason", "assessed_on",
)

LIMITATIONS = (
    "This document is a projection of locally recorded evidence. It is not a degree, licence, certification or guarantee of employment.",
    "Lesson completion is separated from mastery. A completed lesson appears as activity only.",
    "A mastery entry appears only when a product, verification test, defence, limitation, mentor decision and assessment date were recorded.",
    "No AI model capability is claimed here. Capability evidence uses the separate C0-C5 ledger.",
)


class ResumeError(ValueError):
    """Raised when resume state is malformed or a mastery claim lacks evidence."""

    def __init__(self, message: str, issues: list[str] | None = None) -> None:
        super().__init__(message)
        self.issues = list(issues or [])


def _sentence_count(text: str) -> int:
    import re
    return len([part for part in re.split(r"(?<=[.!?])\s+", text.strip()) if part.strip()])


def _validated_mastery(academy: Academy, record: Any, index: int) -> tuple[dict[str, Any] | None, list[str]]:
    prefix = f"mastery[{index}]"
    errors: list[str] = []
    if not isinstance(record, dict):
        return None, [f"{prefix}: mastery record must be an object"]
    lesson_id = str(record.get("lesson", "")).strip()
    if not lesson_id:
        errors.append(f"{prefix}: lesson is required")
    elif lesson_id not in academy.lesson_map():
        errors.append(f"{prefix}: unknown lesson {lesson_id}")
    level = str(record.get("level", "")).strip()
    if level not in MASTERY_LEVELS:
        errors.append(f"{prefix}: level must be M0 through M11")
    for key in MASTERED_REQUIRED_TEXT:
        if not str(record.get(key, "")).strip():
            errors.append(f"{prefix}: missing required evidence field '{key}'")
    if record.get("mentor_decision") != "advance":
        errors.append(f"{prefix}: mentor_decision must be 'advance'")
    if record.get("verification_passed") is not True:
        errors.append(f"{prefix}: verification_passed must be true")
    defence = str(record.get("defence", "")).strip()
    if defence and not 3 <= _sentence_count(defence) <= 6:
        errors.append(f"{prefix}: defence must contain three to six sentences")
    assessed_on = str(record.get("assessed_on", "")).strip()
    if assessed_on:
        try:
            date.fromisoformat(assessed_on)
        except ValueError:
            errors.append(f"{prefix}: assessed_on must be an ISO date")
    if errors:
        return None, errors
    lesson = academy.lesson_map()[lesson_id]
    return {
        "lesson": lesson_id,
        "title": lesson.title,
        "level": level,
        "capability": str(record.get("capability", "")).strip(),
        "scope": str(record.get("scope", "")).strip() or f"lesson:{lesson_id}",
        "assessed_on": assessed_on,
        "product": str(record["product"]).strip(),
        "verification_test": str(record["verification_test"]).strip(),
        "defence": defence,
        "limitation": str(record["limitation"]).strip(),
        "archive": str(record["archive"]).strip(),
        "mentor": str(record["mentor"]).strip(),
        "mentor_decision": "advance",
        "rubric": dict(record.get("rubric", {})) if isinstance(record.get("rubric"), dict) else {},
    }, []


def build_resume(
    academy: Academy,
    state: dict[str, Any],
    *,
    operator: OperatorCurriculum | None = None,
) -> dict[str, Any]:
    """Build a deterministic resume dictionary from a learner state object."""
    if not isinstance(state, dict):
        raise ResumeError("learner state must be a JSON object")
    operator = operator or load_operator()
    units = operator.by_id()
    lesson_map = academy.lesson_map()

    completed_raw = state.get("completed", [])
    if not isinstance(completed_raw, list):
        raise ResumeError("'completed' must be a list of lesson or unit ids")
    completed_lessons: list[str] = []
    completed_units: list[str] = []
    errors: list[str] = []
    seen: set[str] = set()
    for index, raw in enumerate(completed_raw):
        item = str(raw).strip()
        if not item:
            errors.append(f"completed[{index}]: empty identifier")
            continue
        if item in seen:
            continue
        seen.add(item)
        if item in lesson_map:
            completed_lessons.append(item)
        elif item in units:
            completed_units.append(item)
        else:
            errors.append(f"completed[{index}]: unknown lesson or operator unit {item}")

    mastery_raw = state.get("mastery", [])
    if not isinstance(mastery_raw, list):
        errors.append("'mastery' must be a list of mastery records")
        mastery_raw = []
    mastery_records: list[dict[str, Any]] = []
    for index, record in enumerate(mastery_raw):
        validated, problems = _validated_mastery(academy, record, index)
        errors.extend(problems)
        if validated is not None:
            mastery_records.append(validated)
    if errors:
        raise ResumeError(f"resume state has {len(errors)} error(s)", errors)

    completed_set = set(completed_lessons)
    mastery_by_lesson: dict[str, list[dict[str, Any]]] = {}
    for record in mastery_records:
        mastery_by_lesson.setdefault(record["lesson"], []).append(record)

    tracks: list[dict[str, Any]] = []
    for track in academy.tracks:
        modules = []
        track_completed = 0
        track_total = 0
        for module in track.modules:
            done = [lesson.id for lesson in module.lessons if lesson.id in completed_set]
            track_completed += len(done)
            track_total += len(module.lessons)
            modules.append({
                "id": module.id,
                "title": module.title,
                "level": module.level,
                "completed_lessons": done,
                "completed": len(done),
                "total": len(module.lessons),
                "mastery_claims": [
                    record["level"] for lesson in module.lessons
                    for record in mastery_by_lesson.get(lesson.id, [])
                ],
            })
        tracks.append({
            "id": track.id,
            "title": track.title,
            "completed_lessons": track_completed,
            "total_lessons": track_total,
            "hours_completed": round(
                sum(lesson.minutes for lesson in track.lessons() if lesson.id in completed_set) / 60.0, 1
            ),
            "modules": modules,
        })

    lesson_minutes = sum(lesson.minutes for lesson in academy.lessons() if lesson.id in completed_set)
    operator_completed = [units[uid] for uid in completed_units if uid in units]
    learner_name = str(state.get("learner_name", "")).strip() or "Learner"

    return {
        "schema": SCHEMA,
        "learner_name": learner_name,
        "catalog_version": academy.version,
        "operator_curriculum": {
            "units_total": len(operator.units),
            "full_units": list(FULL_UNITS),
            "units_completed": len(operator_completed),
            "source": operator.source,
        },
        "summary": {
            "lessons_completed": len(completed_lessons),
            "lessons_total": len(lesson_map),
            "hours_completed": round(lesson_minutes / 60.0, 1),
            "mastery_claims": len(mastery_records),
            "operator_units_completed": len(operator_completed),
            "operator_units_total": len(operator.units),
        },
        "tracks": tracks,
        "mastery_evidence": mastery_records,
        "operator_units": [
            {"id": unit.id, "title": unit.title, "status": unit.status}
            for unit in operator_completed
        ],
        "limitations": list(LIMITATIONS),
    }


def format_resume_markdown(resume: dict[str, Any]) -> str:
    summary = resume["summary"]
    lines = [
        f"# {resume['learner_name']} — QAZ Learning Resume",
        "",
        f"Catalog {resume['catalog_version']} · operator curriculum {summary['operator_units_total']} units · schema `{resume['schema']}`",
        "",
        "> Recorded evidence only. This is not a degree, certification or guarantee of capability.",
        "",
        "## Summary",
        "",
        "| Measure | Recorded value |",
        "|---|---|",
        f"| Lessons completed | {summary['lessons_completed']} / {summary['lessons_total']} |",
        f"| Completed lesson hours | {summary['hours_completed']} |",
        f"| Mastery evidence records | {summary['mastery_claims']} |",
        f"| Operator units completed | {summary['operator_units_completed']} / {summary['operator_units_total']} |",
        "",
        "## Track activity",
        "",
        "| Track | Lessons completed | Total | Hours |",
        "|---|---|---|---|",
    ]
    for track in resume["tracks"]:
        lines.append(
            f"| {track['title']} | {track['completed_lessons']} | {track['total_lessons']} | {track['hours_completed']} |"
        )
    lines += ["", "Completion is activity, not mastery.", "", "## Mastery evidence", ""]
    if not resume["mastery_evidence"]:
        lines.append("No mastery evidence records are stored in this state.")
    else:
        for record in resume["mastery_evidence"]:
            lines += [
                f"### {record['lesson']} — {record['title']} ({record['level']})",
                "",
                f"- **Scope:** {record['scope']}",
                f"- **Assessed:** {record['assessed_on']}",
                f"- **Product:** {record['product']}",
                f"- **Verification test:** {record['verification_test']}",
                f"- **Defence:** {record['defence']}",
                f"- **Limitation:** {record['limitation']}",
                f"- **Archive:** {record['archive']}",
                f"- **Mentor:** {record['mentor']} · decision: {record['mentor_decision']}",
                "",
            ]
    lines += ["## Operator units completed", ""]
    if not resume["operator_units"]:
        lines.append("No operator units are recorded as complete in this state.")
    else:
        for unit in resume["operator_units"]:
            lines.append(f"- `{unit['id']}` — {unit['title']} ({unit['status']})")
    lines += ["", "## Limitations", ""]
    lines += [f"- {item}" for item in resume["limitations"]]
    return "\n".join(lines).rstrip() + "\n"


__all__ = [
    "LIMITATIONS", "MASTERED_REQUIRED_TEXT", "MASTERY_LEVELS", "ResumeError", "SCHEMA",
    "build_resume", "format_resume_markdown",
]
