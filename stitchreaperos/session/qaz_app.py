"""The QAZ session app: a server-owned view of the academy scope.

Godot may draw the banner, but it does not own the numbers or the scope
boundary. The server reads the shipped academy catalog and returns one
authoritative snapshot per request.
"""
from __future__ import annotations

from copy import deepcopy
from functools import lru_cache
from pathlib import Path
from typing import Any

from qaz_academy.assessments import load_assessments
from qaz_academy.catalogs import build_catalogs, validate_catalogs
from qaz_academy.domains import load_domains
from qaz_academy.methods import load_methods

from .qaz_eligibility import evaluate_target
from .qaz_learner import (
    QazEligibilityError,
    QazLearnerStore,
    QazMasteryError,
    QazMasteryStore,
    qaz_pathway,
)
from .qaz_state import QazLearnerState, QazStateError
from .state import WindowState

QAZ_BANNER = "QAZ / ACADEMY"
QAZ_SCOPE = "qaz-persona"
QAZ_CORPUS = "qaz-academy"
VERA_SCOPE = "vera-bishop"


@lru_cache(maxsize=1)
def qaz_scope_snapshot() -> dict[str, Any]:
    """Read the real catalog once and return the scope facts it supports."""
    from qaz_academy.catalog import load_catalog

    academy = load_catalog()
    stats = academy.stats()
    lessons = list(academy.lessons())
    reviewed = sum(1 for lesson in lessons if lesson.status == "reviewed")
    authored = sum(1 for lesson in lessons if lesson.status == "authored")
    catalog_set = build_catalogs(academy)
    catalog_stats = catalog_set.stats()
    catalog_issues = validate_catalogs(catalog_set)
    domain_map = load_domains(academy)
    assessment_catalog = load_assessments(academy, domain_map)
    method_catalog = load_methods(academy)
    assessment_stats = assessment_catalog.stats()
    method_stats = method_catalog.stats()
    domain_stats = domain_map.stats()
    return {
        "schema": 1,
        "banner": QAZ_BANNER,
        "scope_line": f"{QAZ_SCOPE} + {QAZ_CORPUS} · {VERA_SCOPE} excluded",
        "title": academy.title,
        "version": academy.version,
        "released": academy.released,
        "tracks": stats["tracks"],
        "modules": stats["modules"],
        "lessons": stats["lessons"],
        "hours": stats["hours"],
        "sources": stats["sources"],
        "reviewed_lessons": reviewed,
        "authored_lessons": authored,
        "memory": QAZ_SCOPE,
        "corpus": QAZ_CORPUS,
        "excluded": [VERA_SCOPE],
        "lab": "disabled",
        "source": "qaz_academy/data/academy.json",
        "catalogs": {
            "schema": catalog_stats["schema"],
            "model_version": catalog_stats["model_version"],
            "knowledge": catalog_stats["knowledge"],
            "skills": catalog_stats["skills"],
            "methods": catalog_stats["methods"],
            "roadmaps": catalog_stats["roadmaps"],
            "edges": catalog_stats["edges"],
            "edge_types": dict(catalog_stats["edge_types"]),
            "integrity": {
                "errors": len(catalog_issues),
                "issues": [issue.code for issue in catalog_issues],
            },
        },
        "design_records": {
            "scope": "designs only; learner results are not stored",
            "learner_results": 0,
            "assessments": {
                "records": assessment_stats["records"],
                "mapped": assessment_stats["mapped"],
                "unmapped": assessment_stats["unmapped"],
                "lesson_links": assessment_stats["lesson_links"],
                "domain_links": assessment_stats["domain_links"],
                "pilot_records": assessment_stats["pilots"],
            },
            "methods": {
                "records": method_stats["records"],
                "mapped": method_stats["mapped"],
                "unmapped": method_stats["unmapped"],
                "lesson_links": method_stats["lessons_used"],
            },
            "domains": {
                "domains": domain_stats["domains"],
                "subtopics": domain_stats["subtopics"],
                "mapped": domain_stats["mapped"],
                "unmapped": domain_stats["unmapped"],
                "mapping_status": domain_stats["mapping_status"],
            },
        },
    }


class QazApp:
    """A window-scoped QAZ app with no Vera access of its own."""

    def __init__(self, window: WindowState, home: Path) -> None:
        self.window = window
        self.learner = QazLearnerStore(home)
        self.mastery = QazMasteryStore(home)
        self.state = QazLearnerState(
            home,
            completed=self.learner.completed,
            mastery=self.mastery.records,
        )
        self._closed = False

    def scope(self) -> dict[str, Any]:
        if self._closed:
            raise ValueError("qaz window is closed")
        return deepcopy(qaz_scope_snapshot())

    def pathway(self) -> dict[str, Any]:
        if self._closed:
            raise ValueError("qaz window is closed")
        result = qaz_pathway(self.learner.completed())
        learner = result.get("learner", {})
        snapshot = self.learner.snapshot()
        completed = snapshot["completed"]
        result["learner"] = {
            "completed_count": snapshot["completed_count"],
            "catalog_lessons": learner.get("catalog_lessons", 0),
            "events": snapshot["events"],
            "last_completed_lesson": completed[-1] if completed else None,
        }
        policy = result.get("mastery", {})
        summary = self.mastery.summary()
        latest = summary.get("latest") or {}
        result["mastery"] = {
            "claimed": bool(policy.get("claimed", False)),
            "record_count": summary["record_count"],
            "latest_level": latest.get("level", ""),
            "latest_lesson": latest.get("lesson", ""),
        }
        return result

    def complete_next(self, lesson_id: str = "") -> dict[str, Any]:
        if self._closed:
            raise ValueError("qaz window is closed")
        pathway = self.pathway()
        next_lesson = pathway.get("next")
        if not isinstance(next_lesson, dict) or not next_lesson.get("id"):
            raise QazEligibilityError(
                "no_eligible_lesson",
                "no lesson passes the eligibility matrix",
                blocked=pathway.get("blocked", []),
                all_complete=pathway.get("learner", {}).get("completed_count", 0)
                == pathway.get("learner", {}).get("catalog_lessons", -1),
            )
        expected = str(next_lesson["id"])
        requested = str(lesson_id).strip()
        if requested and requested in self.learner.completed():
            raise QazEligibilityError(
                "already_completed",
                "that lesson already has completion evidence",
                lesson=requested,
                next_lesson=expected,
            )
        if requested and requested != expected:
            raise QazEligibilityError(
                "lesson_not_next",
                "that lesson is not the current eligible next lesson",
                requested=requested,
                next_lesson=expected,
            )
        event = self.learner.record_completion(
            expected,
            evidence_required=str(next_lesson.get("evidence_required", "")),
            review_status=str(next_lesson.get("review_status", "")),
        )
        updated = self.pathway()
        updated["completion_receipt"] = {
            "claim": str(event.get("claim", "completion")),
            "lesson": str(event.get("lesson", expected)),
        }
        return updated

    def evaluate_eligibility(
        self,
        target: str,
        learner: dict[str, Any] | None = None,
        graph: dict[str, Any] | None = None,
        planning: dict[str, Any] | None = None,
    ) -> dict[str, Any]:
        """Evaluate a target with the server-owned T01-T12 rule engine."""
        if self._closed:
            raise ValueError("qaz window is closed")
        return evaluate_target(target, learner=learner, graph=graph, planning=planning)

    def record_mastery(self, lesson_id: str, evidence: dict[str, Any] | None = None) -> dict[str, Any]:
        """Record an assessment only for a lesson with completion evidence."""
        if self._closed:
            raise ValueError("qaz window is closed")
        lesson = str(lesson_id).strip()
        if not lesson:
            raise QazMasteryError("lesson_required", "a mastery claim needs a lesson")
        if lesson not in self.learner.completed():
            raise QazMasteryError(
                "lesson_not_completed",
                "mastery needs recorded completion evidence first",
                lesson=lesson,
            )
        event = self.mastery.record(lesson, evidence)
        updated = self.pathway()
        updated["mastery_receipt"] = {
            "claim": str(event.get("claim", "mastery")),
            "lesson": str(event.get("lesson", lesson)),
            "level": str(event.get("level", "")),
        }
        return updated

    def learner_state(self) -> dict[str, Any]:
        """Return the four evidence domains without merging them."""
        if self._closed:
            raise ValueError("qaz window is closed")
        return self.state.snapshot()

    def record_hint_request(self, request_id: str = "") -> dict[str, Any]:
        """Record the one relationship observation exposed by the session."""
        if self._closed:
            raise ValueError("qaz window is closed")
        event = self.state.observe_relationship(
            "hint_requested",
            request_id=request_id,
        )
        if event.get("kind") != "hint_requested":
            raise QazStateError(
                "request_id_conflict",
                "that request id belongs to a different learner-state event",
                request_id=str(event.get("id", "")),
            )
        return {"event": event, "state": self.state.snapshot()}

    def close(self) -> None:
        self._closed = True


__all__ = ["QazApp", "qaz_scope_snapshot"]
