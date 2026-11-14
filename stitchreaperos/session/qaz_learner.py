"""QAZ learner evidence and the documented eligibility matrix.

The ledgers are deliberately small and local. Completion events are recorded
separately from mastery claims; a mastery claim must pass the assessment gate
and never substitutes for completion evidence. The pathway evaluates each
catalog lesson in catalog order and returns the first one that passes every
rule in ``ELIGIBILITY_MATRIX``.

Sources for the matrix, from the working tree:

* ``qaz_academy/README.md`` and ``qaz_academy/docs/ASSESSMENT_AND_MASTERY.md``:
  completion, evidence and mastery are distinct; a mastery claim needs a
  product, a verification test, a defence and a mentor decision.
* ``qaz_academy/docs/GOVERNANCE_AND_REVIEW.md``: ``candidate`` may be taught as
  a labelled draft, ``authored`` may be taught with a review caveat, and
  ``reviewed`` is canonical for its recorded scope.
* ``docs/volumes/V15_academy/V15.30_prerequisites.md`` and the catalog
  validator: prerequisites are a chain and must resolve without cycles.
* ``docs/volumes/V15_academy/V15.33_catalog_data_model.md``: a lesson needs
  focus, task and evidence fields.

The codex does not preserve the 12 case bodies from the Notion evaluator. This
matrix is the narrowest executable reading of the documented policy, not a
claim of byte-for-byte Notion parity. Decisions where the codex is silent are
recorded in ``docs/stitchreaperos/03_ARCHITECTURE.md``.
"""
from __future__ import annotations

import json
import os
import re
from copy import deepcopy
from datetime import date
from pathlib import Path
from typing import Any, Iterable

LEDGER_SCHEMA = 1
EVENT_COMPLETED = "lesson.completed"
COMPLETION_CLAIM = "completion"
MATRIX_VERSION = 1
MASTERY_SCHEMA = 1
EVENT_MASTERED = "lesson.mastered"
MASTERY_CLAIM = "mastery"

MASTERY_LEVELS: dict[str, str] = {
    "M0": "Exposure",
    "M1": "Recognition",
    "M2": "Recall",
    "M3": "Understanding",
    "M4": "Application",
    "M5": "Transfer",
    "M6": "Analysis",
    "M7": "Synthesis",
    "M8": "Creation",
    "M9": "Research",
    "M10": "Teaching",
    "M11": "Innovation",
}
MENTOR_DECISIONS = {"advance", "revise", "reenter"}
RUBRIC_DIMENSIONS = ("correctness", "reasoning", "evidence", "transfer")

# Governance table: teaching and canonical status are separate permissions.
REVIEW_STATUSES: dict[str, dict[str, Any]] = {
    "candidate": {
        "canonical": False,
        "caveat": "imported or generated; teach as a labelled draft",
    },
    "authored": {
        "canonical": False,
        "caveat": "written but not specialist-reviewed",
    },
    "reviewed": {
        "canonical": True,
        "caveat": "",
    },
    "revised": {
        "canonical": True,
        "caveat": "",
    },
}

MASTERY_POLICY: dict[str, Any] = {
    "claimed": False,
    "scale": "M0 Exposure → M11 Innovation",
    "requirements": [
        "task",
        "product",
        "verification_test",
        "failure_path",
        "defence",
        "archive",
        "mentor_decision",
        "rubric",
    ],
    "reason": (
        "QAZ records completion evidence only. A mastery claim needs a task, a "
        "product, a verification test with its failure path, a short defence, an "
        "archive note, rubric scores and a mentor advance decision."
    ),
}


class QazLearnerError(ValueError):
    """A learner ledger that cannot be trusted or projected."""


class QazEligibilityError(QazLearnerError):
    """A completion request rejected by the eligibility matrix."""

    def __init__(self, code: str, message: str, **details: Any) -> None:
        super().__init__(message)
        self.code = code
        self.details = details


class QazMasteryError(QazLearnerError):
    """A mastery claim rejected by the assessment gate."""

    def __init__(self, code: str, message: str, **details: Any) -> None:
        super().__init__(message)
        self.code = code
        self.details = details


class QazLearnerStore:
    """Append-only, owner-only learner events under ``STITCHREAPEROS_HOME/qaz``."""

    def __init__(self, home: Path) -> None:
        self.home = Path(home) / "qaz"
        self.ledger_path = self.home / "learner-events.jsonl"

    def ensure(self) -> None:
        self.home.mkdir(mode=0o700, parents=True, exist_ok=True)
        try:
            self.home.chmod(0o700)
        except OSError:
            pass

    def _events(self) -> list[dict[str, Any]]:
        if not self.ledger_path.exists():
            return []
        events: list[dict[str, Any]] = []
        try:
            lines = self.ledger_path.read_text(encoding="utf-8").splitlines()
        except (OSError, UnicodeDecodeError) as exc:
            raise QazLearnerError("the QAZ learner ledger is unreadable") from exc
        for number, line in enumerate(lines, start=1):
            if not line.strip():
                continue
            try:
                event = json.loads(line)
            except json.JSONDecodeError as exc:
                raise QazLearnerError(
                    f"QAZ learner event line {number} is not valid JSON"
                ) from exc
            if not isinstance(event, dict):
                raise QazLearnerError(f"QAZ learner event line {number} is not an object")
            if event.get("schema") != LEDGER_SCHEMA or event.get("event") != EVENT_COMPLETED:
                raise QazLearnerError(f"QAZ learner event line {number} has an unknown shape")
            lesson = str(event.get("lesson", "")).strip()
            if not lesson:
                raise QazLearnerError(f"QAZ learner event line {number} has no lesson")
            normalized: dict[str, Any] = {
                "schema": LEDGER_SCHEMA,
                "event": EVENT_COMPLETED,
                "lesson": lesson,
                "claim": COMPLETION_CLAIM,
            }
            for key in ("evidence_required", "review_status"):
                value = event.get(key)
                if value is not None:
                    normalized[key] = str(value)
            events.append(normalized)
        return events

    def completed(self) -> list[str]:
        """Project the ledger to unique lesson ids in first-completion order."""
        seen: set[str] = set()
        ordered: list[str] = []
        for event in self._events():
            lesson = event["lesson"]
            if lesson not in seen:
                seen.add(lesson)
                ordered.append(lesson)
        return ordered

    def snapshot(self) -> dict[str, Any]:
        events = self._events()
        completed: list[str] = []
        seen: set[str] = set()
        for event in events:
            lesson = event["lesson"]
            if lesson not in seen:
                seen.add(lesson)
                completed.append(lesson)
        return {
            "completed": completed,
            "completed_count": len(completed),
            "events": len(events),
            "ledger": "qaz/learner-events.jsonl",
        }

    def record_completion(
        self,
        lesson_id: str,
        *,
        evidence_required: str = "",
        review_status: str = "",
    ) -> dict[str, Any]:
        lesson = str(lesson_id).strip()
        if not lesson:
            raise QazLearnerError("lesson id is required")
        self.ensure()
        event: dict[str, Any] = {
            "schema": LEDGER_SCHEMA,
            "event": EVENT_COMPLETED,
            "lesson": lesson,
            "claim": COMPLETION_CLAIM,
        }
        if evidence_required:
            event["evidence_required"] = str(evidence_required)
        if review_status:
            event["review_status"] = str(review_status)
        try:
            with self.ledger_path.open("a", encoding="utf-8") as ledger:
                ledger.write(json.dumps(event, separators=(",", ":")) + "\n")
                ledger.flush()
                os.fsync(ledger.fileno())
            self.ledger_path.chmod(0o600)
        except OSError as exc:
            raise QazLearnerError("the QAZ learner ledger could not be written") from exc
        return event


class QazMasteryStore:
    """Append-only mastery claims under ``STITCHREAPEROS_HOME/qaz``."""

    def __init__(self, home: Path) -> None:
        self.home = Path(home) / "qaz"
        self.ledger_path = self.home / "mastery-events.jsonl"

    def ensure(self) -> None:
        self.home.mkdir(mode=0o700, parents=True, exist_ok=True)
        try:
            self.home.chmod(0o700)
        except OSError:
            pass

    def _events(self) -> list[dict[str, Any]]:
        if not self.ledger_path.exists():
            return []
        events: list[dict[str, Any]] = []
        try:
            lines = self.ledger_path.read_text(encoding="utf-8").splitlines()
        except (OSError, UnicodeDecodeError) as exc:
            raise QazLearnerError("the QAZ mastery ledger is unreadable") from exc
        for number, line in enumerate(lines, start=1):
            if not line.strip():
                continue
            try:
                event = json.loads(line)
            except json.JSONDecodeError as exc:
                raise QazLearnerError(
                    f"QAZ mastery event line {number} is not valid JSON"
                ) from exc
            if not isinstance(event, dict):
                raise QazLearnerError(f"QAZ mastery event line {number} is not an object")
            if (
                event.get("schema") != MASTERY_SCHEMA
                or event.get("event") != EVENT_MASTERED
                or event.get("claim") != MASTERY_CLAIM
            ):
                raise QazLearnerError(f"QAZ mastery event line {number} has an unknown shape")
            lesson = str(event.get("lesson", "")).strip()
            if not lesson:
                raise QazLearnerError(f"QAZ mastery event line {number} has no lesson")
            events.append(event)
        return events

    def records(self) -> list[dict[str, Any]]:
        return [deepcopy(event) for event in self._events()]

    def summary(self) -> dict[str, Any]:
        records = self.records()
        return {
            "record_count": len(records),
            "latest": records[-1] if records else None,
        }

    def record(self, lesson_id: str, evidence: dict[str, Any] | None = None) -> dict[str, Any]:
        lesson = str(lesson_id).strip()
        if not lesson:
            raise QazMasteryError("lesson_required", "a mastery claim needs a lesson")
        payload = dict(evidence or {})
        level = str(payload.get("level", "")).strip().upper()
        if level not in MASTERY_LEVELS:
            raise QazMasteryError(
                "invalid_mastery_level",
                "mastery level must be M0 through M11",
                level=level,
            )
        if payload.get("verification_passed") is not True:
            raise QazMasteryError(
                "verification_not_passed",
                "the acceptance test, including its failure path, must pass",
            )
        decision = str(payload.get("mentor_decision", "")).strip().lower()
        if decision not in MENTOR_DECISIONS:
            raise QazMasteryError(
                "unknown_mentor_decision",
                "mentor decision must be advance, revise or reenter",
                decision=decision,
            )
        if decision != "advance":
            raise QazMasteryError(
                "mentor_decision_not_advance",
                "a mastery record needs an advance decision",
                decision=decision,
            )
        defence = _required_text(payload, "defence", limit=4000)
        sentence_count = len([
            part for part in re.split(r"(?<=[.!?])\s+", defence) if part.strip()
        ])
        if not 3 <= sentence_count <= 6:
            raise QazMasteryError(
                "defence_length",
                "the defence must contain three to six sentences",
                sentences=sentence_count,
            )
        rubric = _rubric(payload.get("rubric"))
        if level in {"M4", "M5"} and (
            rubric["correctness"] < 3
            or rubric["reasoning"] < 3
            or rubric["transfer"] < 1
        ):
            raise QazMasteryError(
                "transfer_sample_required",
                "M4/M5 needs rubric 3 in correctness and reasoning plus a transfer sample",
                rubric=rubric,
            )
        assessed_on = _iso_date(payload.get("assessed_on") or date.today().isoformat(), "assessed_on")
        reassess_after = payload.get("reassess_after")
        if reassess_after:
            reassess_after = _iso_date(reassess_after, "reassess_after")
            if reassess_after < assessed_on:
                raise QazMasteryError(
                    "reassess_before_assessment",
                    "reassess_after cannot precede assessed_on",
                )
        event: dict[str, Any] = {
            "schema": MASTERY_SCHEMA,
            "event": EVENT_MASTERED,
            "claim": MASTERY_CLAIM,
            "lesson": lesson,
            "level": level,
            "capability": MASTERY_LEVELS[level],
            "scope": _required_text(payload, "scope", limit=200, default=f"lesson:{lesson}"),
            "task": _required_text(payload, "task"),
            "product": _required_text(payload, "product"),
            "verification_test": _required_text(payload, "verification_test"),
            "verification_passed": True,
            "failure_path": _required_text(payload, "failure_path"),
            "defence": defence,
            "limitation": _required_text(payload, "limitation"),
            "archive": _required_text(payload, "archive"),
            "mentor": _required_text(payload, "mentor", limit=200),
            "mentor_decision": "advance",
            "mentor_reason": _required_text(payload, "mentor_reason"),
            "rubric": rubric,
            "assessed_on": assessed_on,
        }
        if reassess_after:
            event["reassess_after"] = reassess_after
        self.ensure()
        try:
            with self.ledger_path.open("a", encoding="utf-8") as ledger:
                ledger.write(json.dumps(event, separators=(",", ":")) + "\n")
                ledger.flush()
                os.fsync(ledger.fileno())
            self.ledger_path.chmod(0o600)
        except OSError as exc:
            raise QazLearnerError("the QAZ mastery ledger could not be written") from exc
        return event


def _required_text(
    payload: dict[str, Any],
    key: str,
    *,
    limit: int = 2000,
    default: str = "",
) -> str:
    value = str(payload.get(key, "")).strip()
    if not value:
        value = str(default).strip()
    if not value:
        raise QazMasteryError("missing_field", f"{key} is required", field=key)
    if len(value) > limit:
        raise QazMasteryError(
            "field_too_long",
            f"{key} exceeds {limit} characters",
            field=key,
        )
    return value


def _rubric(value: Any) -> dict[str, int]:
    if not isinstance(value, dict):
        raise QazMasteryError("invalid_rubric", "rubric scores are required")
    scores: dict[str, int] = {}
    for dimension in RUBRIC_DIMENSIONS:
        score = value.get(dimension)
        if isinstance(score, bool) or not isinstance(score, int) or not 0 <= score <= 3:
            raise QazMasteryError(
                "invalid_rubric",
                f"rubric {dimension} must be an integer from 0 to 3",
                dimension=dimension,
            )
        scores[dimension] = score
    if any(score < 2 for score in scores.values()):
        raise QazMasteryError(
            "rubric_below_provisional",
            "every rubric dimension must reach 2 before a mastery claim",
            rubric=scores,
        )
    return scores


def _iso_date(value: Any, field: str) -> str:
    text = str(value).strip()
    try:
        return date.fromisoformat(text).isoformat()
    except ValueError as exc:
        raise QazMasteryError(
            "invalid_date",
            f"{field} must be an ISO date",
            field=field,
        ) from exc


def _reasons_for(lesson: Any, completed: set[str], academy: Any) -> tuple[list[dict[str, Any]], list[str], list[str]]:
    """Evaluate one lesson against the matrix, returning all rejection reasons."""
    reasons: list[dict[str, Any]] = []
    missing_fields = [
        field for field in ("focus", "task", "evidence")
        if not str(getattr(lesson, field, "")).strip()
    ]
    if missing_fields:
        reasons.append({
            "code": "lesson_spec_incomplete",
            "message": "lesson is missing required specification fields",
            "fields": missing_fields,
        })

    review = REVIEW_STATUSES.get(str(lesson.status))
    if review is None:
        reasons.append({
            "code": "unknown_review_status",
            "message": f"review status is not teachable: {lesson.status}",
            "review_status": str(lesson.status),
        })

    missing_prerequisites: list[str] = []
    try:
        closure = [
            item for item in academy.prerequisites(lesson.id)
            if item != lesson.id
        ]
    except (KeyError, ValueError):
        reasons.append({
            "code": "prerequisite_graph_invalid",
            "message": "the prerequisite graph could not resolve this lesson",
        })
        closure = []
    missing_prerequisites = [item for item in closure if item not in completed]
    if missing_prerequisites:
        reasons.append({
            "code": "prerequisites_incomplete",
            "message": "one or more prerequisites have no completion evidence",
            "missing": missing_prerequisites,
        })
    return reasons, missing_fields, missing_prerequisites


def evaluate_lesson(
    lesson: Any,
    completed: Iterable[str],
    academy: Any,
) -> dict[str, Any]:
    """Return one deterministic eligibility decision for a lesson."""
    done = {str(item) for item in completed}
    reasons, missing_fields, missing_prerequisites = _reasons_for(lesson, done, academy)
    review = REVIEW_STATUSES.get(str(lesson.status), {})
    return {
        "id": str(lesson.id),
        "title": str(lesson.title),
        "eligible": not reasons,
        "reasons": reasons,
        "missing_prerequisites": missing_prerequisites,
        "missing_fields": missing_fields,
        "review_status": str(lesson.status),
        "canonical": bool(review.get("canonical", False)),
        "review_caveat": str(review.get("caveat", "")),
        "evidence_required": str(getattr(lesson, "evidence", "")),
    }


def _next_payload(lesson: Any, academy: Any, decision: dict[str, Any]) -> dict[str, Any]:
    track = academy.track_for(lesson.id)
    module = academy.module_for(lesson.id)
    return {
        "id": lesson.id,
        "title": lesson.title,
        "track": track.id,
        "track_title": track.title,
        "level": module.level,
        "module": module.id,
        "module_title": module.title,
        "minutes": lesson.minutes,
        "focus": lesson.focus,
        "task": lesson.task,
        "prerequisites": list(lesson.prereqs),
        "prerequisite_closure": list(academy.prerequisites(lesson.id))[:-1],
        "evidence_required": lesson.evidence,
        "status": lesson.status,
        "review_status": decision["review_status"],
        "canonical": decision["canonical"],
        "review_caveat": decision["review_caveat"],
        "eligibility": {
            "matrix_version": MATRIX_VERSION,
            "eligible": True,
            "checks": ["prerequisite_closure", "lesson_spec", "review_status"],
            "missing_prerequisites": [],
        },
        "mastery": deepcopy(MASTERY_POLICY),
    }


def _learner(done: list[str], lessons: list[Any]) -> dict[str, Any]:
    return {
        "completed": done,
        "completed_count": len(done),
        "catalog_lessons": len(lessons),
    }


def _evidence(catalog: Any, done: list[str], lessons: list[Any], blocked: int) -> dict[str, Any]:
    return {
        "rule": "eligibility_matrix_v1",
        "matrix_version": MATRIX_VERSION,
        "tie_break": "catalog_order",
        "checks": ["prerequisite_closure", "lesson_spec", "review_status"],
        "catalog_version": str(catalog.version),
        "completed_count": len(done),
        "catalog_lessons": len(lessons),
        "reviewed_lessons": sum(
            1 for lesson in lessons if str(lesson.status) in {"reviewed", "revised"}
        ),
        "blocked_count": blocked,
        "mastery_claimed": False,
    }


def qaz_pathway(
    completed: Iterable[str],
    *,
    academy: Any | None = None,
) -> dict[str, Any]:
    """Choose the first eligible lesson in catalog order.

    Every uncompleted lesson is evaluated, not just the first one. A completed
    lesson is skipped because its evidence is already in the ledger; a lesson
    with any failing matrix rule is recorded in ``blocked`` when no candidate
    remains. The same completed set and catalog therefore produce the same
    selection, reason and rejection list.
    """
    from qaz_academy.catalog import load_catalog

    catalog = academy or load_catalog()
    done = list(dict.fromkeys(str(item) for item in completed))
    done_set = set(done)
    lessons = list(catalog.lessons())
    blocked: list[dict[str, Any]] = []
    for lesson in lessons:
        if lesson.id in done_set:
            continue
        decision = evaluate_lesson(lesson, done, catalog)
        if decision["eligible"]:
            next_lesson = _next_payload(lesson, catalog, decision)
            return {
                "schema": 2,
                "next": next_lesson,
                "reason": (
                    "First catalog lesson with a complete prerequisite closure, "
                    "a complete lesson specification and a teachable review status."
                ),
                "evidence": _evidence(catalog, done, lessons, len(blocked)),
                "learner": _learner(done, lessons),
                "mastery": deepcopy(MASTERY_POLICY),
            }
        blocked.append(decision)

    all_complete = len(blocked) == 0
    return {
        "schema": 2,
        "next": None,
        "reason": (
            "All catalog lessons are complete."
            if all_complete
            else "No catalog lesson passes eligibility matrix v1."
        ),
        "evidence": _evidence(catalog, done, lessons, len(blocked)),
        "blocked": blocked,
        "learner": _learner(done, lessons),
        "mastery": deepcopy(MASTERY_POLICY),
    }


__all__ = [
    "COMPLETION_CLAIM",
    "EVENT_COMPLETED",
    "LEDGER_SCHEMA",
    "EVENT_MASTERED",
    "MASTERY_CLAIM",
    "MASTERY_LEVELS",
    "MASTERY_POLICY",
    "MASTERY_SCHEMA",
    "MATRIX_VERSION",
    "MENTOR_DECISIONS",
    "QazMasteryError",
    "QazMasteryStore",
    "RUBRIC_DIMENSIONS",
    "QazEligibilityError",
    "QazLearnerError",
    "QazLearnerStore",
    "REVIEW_STATUSES",
    "evaluate_lesson",
    "qaz_pathway",
]
