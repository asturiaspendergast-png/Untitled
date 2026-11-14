"""QAZ learner state: relationship, mastery, quests and memory evidence.

The completion ledger in :mod:`qaz_learner` records what a learner finished and
the mastery ledger records scored assessment claims. Neither answers the
questions a tutor has in the room: how the working relationship stands, where a
quest is, what the learner asked to remember, or which mastery state the
evidence supports.

This module adds that projection without merging those ledgers. Every fact is an
append-only event with a caller-supplied request id, so a retry is idempotent and
a rejected write leaves the ledger untouched. A request id belongs to one event
payload across all four domains, so reusing it for another event is a collision
that the store rejects centrally. Four domains stay separate:

* relationship events move six bounded dimensions; they never award mastery and
  only a repair may lower friction, so asking for a hint or declining an offer
  is never punished;
* mastery events must cite completion evidence, and the later states must cite a
  scored record from the mastery ledger at a documented capability level;
* quest events follow the documented quest chain and reject a choice made
  against a stale state;
* memory events require explicit consent and keep correction lineage.

The blueprint this follows is the Vera dialogue model supplied with the working
tree. Adaptations are local decisions: six dimensions start at 50 on a 0-100
scale rather than an unrecorded baseline, memory entries require consent, and
Vera's claims are not a memory kind for QAZ. QAZ reads the academy corpus and
its own learner state; it has no path to Vera's records.
"""
from __future__ import annotations

import json
import os
import re
import uuid
from copy import deepcopy
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Callable, Iterable

from .qaz_learner import MASTERY_LEVELS

STATE_SCHEMA = 1
STATE_SCOPE = "qaz-persona"
STATE_LEDGER = "qaz/learner-state-events.jsonl"
COMPLETION_LEDGER = "qaz/learner-events.jsonl"
MASTERY_LEDGER = "qaz/mastery-events.jsonl"

EVENT_RELATIONSHIP = "relationship.observed"
EVENT_MASTERY = "mastery.observed"
EVENT_QUEST = "quest.transition"
EVENT_MEMORY = "memory.recorded"
EVENT_TYPES = (EVENT_RELATIONSHIP, EVENT_MASTERY, EVENT_QUEST, EVENT_MEMORY)

RELATIONSHIP_DIMENSIONS = (
    "trust",
    "rapport",
    "respect",
    "concern",
    "friction",
    "autonomy_support",
)
RELATIONSHIP_BASELINE = 50
RELATIONSHIP_MIN = 0
RELATIONSHIP_MAX = 100
RELATIONSHIP_DELTA_LIMIT = 10

# Each kind is an observable interaction, never a trait. The deltas are the
# default reading of that interaction; a caller may name explicit deltas.
RELATIONSHIP_EVENTS: dict[str, dict[str, int]] = {
    "hint_requested": {"autonomy_support": 1},
    "help_declined": {"autonomy_support": 1},
    "challenge_declined": {"autonomy_support": 1},
    "choice_declined": {"autonomy_support": 1},
    "preference_stated": {"rapport": 1, "autonomy_support": 1},
    "boundary_set": {"respect": 1, "autonomy_support": 1},
    "correction_accepted": {"trust": 1, "respect": 1},
    "quest_completed": {"trust": 1, "rapport": 1},
    "repair_attempted": {"trust": 1, "friction": -1},
}

MASTERY_STATES = (
    "unknown",
    "introduced",
    "practicing",
    "provisional",
    "demonstrated",
    "retained",
    "transferable",
)
MASTERY_ORDER = {state: index for index, state in enumerate(MASTERY_STATES)}

# A state above "practicing" cites the mastery ledger; the floor uses the
# documented M0-M11 scale (M4 Application, M5 Transfer, M7 Synthesis).
MASTERY_EVIDENCE: dict[str, dict[str, Any]] = {
    "introduced": {"ledger": "completion", "min_level": ""},
    "practicing": {"ledger": "completion", "min_level": ""},
    "provisional": {"ledger": "mastery", "min_level": "M0"},
    "demonstrated": {"ledger": "mastery", "min_level": "M4"},
    "retained": {"ledger": "mastery", "min_level": "M5"},
    "transferable": {"ledger": "mastery", "min_level": "M7"},
}

QUEST_STATES = (
    "locked",
    "available",
    "offered",
    "accepted",
    "active",
    "blocked",
    "ready_to_turn_in",
    "completed",
    "failed",
    "abandoned",
    "archived",
)
QUEST_INITIAL = "locked"
QUEST_TRANSITIONS: dict[str, tuple[str, ...]] = {
    "locked": ("available",),
    "available": ("offered", "abandoned"),
    "offered": ("accepted", "available"),
    "accepted": ("active", "abandoned"),
    "active": ("blocked", "ready_to_turn_in", "abandoned", "failed"),
    "blocked": ("active", "failed", "abandoned"),
    "ready_to_turn_in": ("completed", "active", "failed"),
    "completed": ("archived",),
    "failed": ("available", "archived"),
    "abandoned": ("available", "archived"),
    "archived": (),
}

MEMORY_KINDS = (
    "world_fact",
    "player_action",
    "learning_evidence",
    "preference_explicit",
    "relationship_event",
    "open_question",
    "correction",
    "quest_commitment",
)
OUT_OF_SCOPE_MEMORY_KINDS = {"vera_claim"}

_ID_PATTERN = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_.:-]{0,79}$")


class QazStateError(ValueError):
    """A learner-state event that cannot be trusted, projected or stored."""

    def __init__(self, code: str, message: str, **details: Any) -> None:
        super().__init__(message)
        self.code = code
        self.details = details


def _now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="seconds").replace("+00:00", "Z")


def _request_id(value: str) -> str:
    text = str(value).strip()
    if not text:
        return f"state-{uuid.uuid4().hex}"
    if not _ID_PATTERN.fullmatch(text):
        raise QazStateError(
            "invalid_request_id",
            "request id must be 1-80 letters, digits, dots, colons, dashes or underscores",
        )
    return text


def _text(value: Any, field: str, *, limit: int) -> str:
    text = str(value).strip()
    if not text:
        raise QazStateError("missing_field", f"{field} is required", field=field)
    if len(text) > limit:
        raise QazStateError(
            "field_too_long",
            f"{field} exceeds {limit} characters",
            field=field,
        )
    return text


def _level_number(level: Any) -> int:
    text = str(level).strip().upper()
    if text not in MASTERY_LEVELS:
        raise QazStateError(
            "mastery_evidence_invalid",
            "mastery evidence needs a documented M0-M11 level",
            level=text,
        )
    return int(text[1:])


def _validate_relationship(event: dict[str, Any]) -> None:
    kind = str(event.get("kind", "")).strip()
    if kind not in RELATIONSHIP_EVENTS:
        raise QazStateError(
            "unknown_relationship_event",
            "that interaction is not a recorded relationship event",
            kind=kind,
        )
    deltas = event.get("deltas")
    if not isinstance(deltas, dict) or not deltas:
        raise QazStateError(
            "invalid_relationship_delta",
            "a relationship event needs at least one dimension delta",
        )
    for dimension, delta in deltas.items():
        if dimension not in RELATIONSHIP_DIMENSIONS:
            raise QazStateError(
                "unknown_relationship_dimension",
                f"{dimension} is not a relationship dimension",
                dimension=str(dimension),
            )
        if isinstance(delta, bool) or not isinstance(delta, int):
            raise QazStateError(
                "invalid_relationship_delta",
                "relationship deltas must be integers",
                dimension=str(dimension),
            )
        if delta == 0 or abs(delta) > RELATIONSHIP_DELTA_LIMIT:
            raise QazStateError(
                "invalid_relationship_delta",
                f"a delta must be nonzero and within {RELATIONSHIP_DELTA_LIMIT}",
                dimension=str(dimension),
                delta=delta,
            )
    negatives = {dimension for dimension, delta in deltas.items() if delta < 0}
    if negatives and (kind != "repair_attempted" or negatives - {"friction"}):
        raise QazStateError(
            "relationship_penalty_rejected",
            "only a repair may lower friction; asking for help or declining is not punished",
            kind=kind,
            dimensions=sorted(negatives),
        )


def _validate_mastery(event: dict[str, Any]) -> None:
    lesson = str(event.get("lesson", "")).strip()
    if not lesson:
        raise QazStateError("missing_field", "lesson is required", field="lesson")
    state = str(event.get("state", "")).strip().lower()
    if state not in MASTERY_EVIDENCE:
        raise QazStateError(
            "mastery_state_not_recordable",
            "mastery.observed records an evidenced state above unknown",
            state=state,
        )
    evidence = event.get("evidence")
    if not isinstance(evidence, dict) or not str(evidence.get("kind", "")).strip():
        raise QazStateError(
            "missing_mastery_evidence",
            "a mastery state must name the ledger that supports it",
        )


def _validate_quest(event: dict[str, Any]) -> None:
    quest = str(event.get("quest", "")).strip()
    if not _ID_PATTERN.fullmatch(quest):
        raise QazStateError(
            "invalid_quest_id",
            "quest id must be 1-80 letters, digits, dots, colons, dashes or underscores",
        )
    for field in ("from", "to"):
        state = str(event.get(field, "")).strip().lower()
        if state not in QUEST_STATES:
            raise QazStateError(
                "unknown_quest_state",
                f"{field} is not a documented quest state",
                state=state,
            )


def _validate_memory(event: dict[str, Any]) -> None:
    kind = str(event.get("kind", "")).strip().lower()
    if kind in OUT_OF_SCOPE_MEMORY_KINDS:
        raise QazStateError(
            "scope_violation",
            "QAZ learner memory does not hold claims about Vera",
            kind=kind,
        )
    if kind not in MEMORY_KINDS:
        raise QazStateError(
            "unknown_memory_kind",
            "that memory kind is not part of the learner model",
            kind=kind,
        )
    if event.get("consent") is not True:
        raise QazStateError(
            "consent_required",
            "a learner memory needs explicit consent",
        )
    for field in ("memory", "subject", "text"):
        if not str(event.get(field, "")).strip():
            raise QazStateError("missing_field", f"{field} is required", field=field)
    supersedes = str(event.get("supersedes", "")).strip()
    if kind == "correction" and not supersedes:
        raise QazStateError(
            "missing_supersedes",
            "a correction must name the memory it corrects",
        )
    if kind != "correction" and supersedes:
        raise QazStateError(
            "unexpected_supersedes",
            "only a correction carries a supersedes reference",
        )


def _validate_event(event: Any, number: int) -> dict[str, Any]:
    if not isinstance(event, dict):
        raise QazStateError(
            "ledger_malformed",
            f"QAZ learner-state event line {number} is not an object",
        )
    if event.get("schema") != STATE_SCHEMA:
        raise QazStateError(
            "ledger_malformed",
            f"QAZ learner-state event line {number} has an unknown schema",
        )
    kind = event.get("event")
    if kind not in EVENT_TYPES:
        raise QazStateError(
            "ledger_malformed",
            f"QAZ learner-state event line {number} has an unknown type",
        )
    if not str(event.get("id", "")).strip():
        raise QazStateError(
            "ledger_malformed",
            f"QAZ learner-state event line {number} has no request id",
        )
    if kind == EVENT_RELATIONSHIP:
        _validate_relationship(event)
    elif kind == EVENT_MASTERY:
        _validate_mastery(event)
    elif kind == EVENT_QUEST:
        _validate_quest(event)
    else:
        _validate_memory(event)
    return event


# Fields that change on every legitimate retry or are generated by the store.
# They must not make an otherwise identical request look like a collision.
_VOLATILE_EVENT_FIELDS = frozenset({"at", "memory"})


def _event_fingerprint(event: dict[str, Any]) -> dict[str, Any]:
    """Return the caller-owned payload used to detect request-id reuse."""
    return {
        key: value
        for key, value in event.items()
        if key not in _VOLATILE_EVENT_FIELDS
    }


class QazStateStore:
    """Append-only learner-state events under ``STITCHREAPEROS_HOME/qaz``."""

    @staticmethod
    def _conflict(
        request_id: str,
        existing: dict[str, Any],
        *,
        event_type: str = "",
        event_kind: str = "",
    ) -> QazStateError:
        details: dict[str, Any] = {"request_id": request_id}
        if event_type:
            details["existing_event"] = str(existing.get("event", ""))
            details["requested_event"] = event_type
        if event_kind:
            details["existing_kind"] = str(existing.get("kind", ""))
            details["requested_kind"] = event_kind
        return QazStateError(
            "request_id_conflict",
            "that request id belongs to a different learner-state event",
            **details,
        )

    def __init__(self, home: Path) -> None:
        self.home = Path(home) / "qaz"
        self.ledger_path = self.home / "learner-state-events.jsonl"

    def ensure(self) -> None:
        self.home.mkdir(mode=0o700, parents=True, exist_ok=True)
        try:
            self.home.chmod(0o700)
        except OSError:
            pass

    def events(self) -> list[dict[str, Any]]:
        if not self.ledger_path.exists():
            return []
        try:
            lines = self.ledger_path.read_text(encoding="utf-8").splitlines()
        except (OSError, UnicodeDecodeError) as exc:
            raise QazStateError(
                "ledger_unreadable",
                "the QAZ learner-state ledger is unreadable",
            ) from exc
        seen: dict[str, dict[str, Any]] = {}
        ordered: list[dict[str, Any]] = []
        for number, line in enumerate(lines, start=1):
            if not line.strip():
                continue
            try:
                raw = json.loads(line)
            except json.JSONDecodeError as exc:
                raise QazStateError(
                    "ledger_malformed",
                    f"QAZ learner-state event line {number} is not valid JSON",
                ) from exc
            event = _validate_event(raw, number)
            previous = seen.get(event["id"])
            if previous is not None:
                if previous != event:
                    raise QazStateError(
                        "conflicting_event_id",
                        f"QAZ learner-state request id {event['id']} has two payloads",
                    )
                continue
            seen[event["id"]] = event
            ordered.append(deepcopy(event))
        return ordered

    def find(
        self,
        request_id: str,
        *,
        event_type: str = "",
        event_kind: str = "",
    ) -> dict[str, Any] | None:
        """Return an event for a request id, refusing cross-domain reuse.

        A writer can name the event type and kind it expects. If the id already
        belongs to another type or kind, this is a collision and must not be
        projected as the requested write or silently treated as a retry.
        """
        for event in self.events():
            if event["id"] != request_id:
                continue
            if event_type and event["event"] != event_type:
                raise self._conflict(request_id, event, event_type=event_type)
            if event_kind and str(event.get("kind", "")) != event_kind:
                raise self._conflict(request_id, event, event_kind=event_kind)
            return event
        return None

    def append(self, event: dict[str, Any]) -> dict[str, Any]:
        """Store one event; a repeated identical request returns the stored event.

        A request id belongs to exactly one event payload. Reusing it for a
        different event type, or for different caller-owned fields, is a
        collision and is refused here so every writer gets the same policy.
        """
        self.ensure()
        request_id = str(event.get("id", ""))
        existing = self.find(request_id)
        if existing is not None:
            if _event_fingerprint(existing) != _event_fingerprint(event):
                raise self._conflict(
                    request_id,
                    existing,
                    event_type=str(event.get("event", "")),
                    event_kind=str(event.get("kind", "")),
                )
            return deepcopy(existing)
        _validate_event(event, 0)
        try:
            with self.ledger_path.open("a", encoding="utf-8") as ledger:
                ledger.write(
                    json.dumps(event, separators=(",", ":"), sort_keys=True) + "\n"
                )
                ledger.flush()
                os.fsync(ledger.fileno())
            self.ledger_path.chmod(0o600)
        except OSError as exc:
            raise QazStateError(
                "ledger_write_failed",
                "the QAZ learner-state ledger could not be written",
            ) from exc
        return deepcopy(event)


def _project_relationship(
    events: Iterable[dict[str, Any]],
) -> tuple[dict[str, int], int]:
    values = {dimension: RELATIONSHIP_BASELINE for dimension in RELATIONSHIP_DIMENSIONS}
    count = 0
    for event in events:
        if event["event"] != EVENT_RELATIONSHIP:
            continue
        count += 1
        for dimension, delta in event["deltas"].items():
            values[dimension] = max(
                RELATIONSHIP_MIN,
                min(RELATIONSHIP_MAX, values[dimension] + delta),
            )
    return values, count


def _project_quests(events: Iterable[dict[str, Any]]) -> dict[str, dict[str, Any]]:
    quests: dict[str, dict[str, Any]] = {}
    for event in events:
        if event["event"] != EVENT_QUEST:
            continue
        quest = event["quest"]
        record = quests.get(quest)
        if record is None:
            if event["from"] != QUEST_INITIAL:
                raise QazStateError(
                    "quest_history_inconsistent",
                    "a quest must begin locked",
                    quest=quest,
                    state=event["from"],
                )
            record = {"state": event["from"], "history": []}
            quests[quest] = record
        elif event["from"] != record["state"]:
            raise QazStateError(
                "quest_history_inconsistent",
                "a quest event does not follow the projected state",
                quest=quest,
                state=record["state"],
                from_state=event["from"],
            )
        record["state"] = event["to"]
        record["history"].append({
            "from": event["from"],
            "to": event["to"],
            "at": str(event.get("at", "")),
            "source": str(event.get("source", "")),
        })
    return quests


def _project_memories(events: Iterable[dict[str, Any]]) -> list[dict[str, Any]]:
    entries: list[dict[str, Any]] = []
    superseded: dict[str, str] = {}
    for event in events:
        if event["event"] != EVENT_MEMORY:
            continue
        entry = {
            "id": event["memory"],
            "kind": event["kind"],
            "subject": event["subject"],
            "text": event["text"],
            "source": str(event.get("source", "")),
            "at": str(event.get("at", "")),
            "supersedes": str(event.get("supersedes", "")),
            "superseded_by": "",
        }
        entries.append(entry)
        if event["kind"] == "correction":
            target = str(event.get("supersedes", ""))
            if target not in {item["id"] for item in entries[:-1]}:
                raise QazStateError(
                    "unknown_supersedes",
                    "a correction must point at an earlier memory",
                    supersedes=target,
                )
            superseded[target] = event["memory"]
    for entry in entries:
        entry["superseded_by"] = superseded.get(entry["id"], "")
    return entries


def _project_mastery(
    events: Iterable[dict[str, Any]],
) -> tuple[dict[str, str], dict[str, dict[str, Any]]]:
    states: dict[str, str] = {}
    evidence: dict[str, dict[str, Any]] = {}
    for event in events:
        if event["event"] != EVENT_MASTERY:
            continue
        states[event["lesson"]] = event["state"]
        evidence[event["lesson"]] = deepcopy(event["evidence"])
    return states, evidence


class QazLearnerState:
    """Project QAZ learner state from its own events and the evidence ledgers."""

    def __init__(
        self,
        home: Path,
        *,
        completed: Callable[[], list[str]] | None = None,
        mastery: Callable[[], list[dict[str, Any]]] | None = None,
    ) -> None:
        self.store = QazStateStore(home)
        self._completed = completed or (lambda: [])
        self._mastery = mastery or (lambda: [])

    # -- reads -------------------------------------------------------------

    def snapshot(self) -> dict[str, Any]:
        events = self.store.events()
        relationship, relationship_count = _project_relationship(events)
        quests = _project_quests(events)
        memories = _project_memories(events)
        mastery_states, mastery_evidence = _project_mastery(events)
        mastery_counts = {state: 0 for state in MASTERY_STATES}
        for state in mastery_states.values():
            mastery_counts[state] += 1
        memory_counts = {kind: 0 for kind in MEMORY_KINDS}
        for entry in memories:
            memory_counts[entry["kind"]] += 1
        return {
            "schema": STATE_SCHEMA,
            "scope": STATE_SCOPE,
            "excluded": ["vera-bishop"],
            "relationship": {
                "dimensions": relationship,
                "bounds": {"min": RELATIONSHIP_MIN, "max": RELATIONSHIP_MAX},
                "events": relationship_count,
            },
            "mastery": {
                "lessons": mastery_states,
                "evidence": mastery_evidence,
                "counts": mastery_counts,
                "events": sum(
                    1 for event in events if event["event"] == EVENT_MASTERY
                ),
            },
            "quests": quests,
            "memory": {
                "entries": memories,
                "counts": memory_counts,
                "events": len(memories),
            },
            "events": len(events),
            "ledger": STATE_LEDGER,
            "evidence_ledgers": {
                "completion": COMPLETION_LEDGER,
                "mastery": MASTERY_LEDGER,
            },
        }

    # -- writes ------------------------------------------------------------

    def observe_relationship(
        self,
        kind: str,
        deltas: dict[str, int] | None = None,
        *,
        note: str = "",
        source: str = "session",
        request_id: str = "",
    ) -> dict[str, Any]:
        """Record one observable interaction against the six dimensions."""
        request = _request_id(request_id)
        existing = self.store.find(
            request,
            event_type=EVENT_RELATIONSHIP,
            event_kind=str(kind).strip(),
        )
        if existing is not None:
            return existing
        name = str(kind).strip()
        default = RELATIONSHIP_EVENTS.get(name)
        if default is None:
            raise QazStateError(
                "unknown_relationship_event",
                "that interaction is not a recorded relationship event",
                kind=name,
            )
        event = {
            "schema": STATE_SCHEMA,
            "event": EVENT_RELATIONSHIP,
            "id": request,
            "at": _now(),
            "kind": name,
            "deltas": dict(default if deltas is None else deltas),
            "note": str(note).strip()[:500],
            "source": str(source).strip()[:120],
        }
        return self.store.append(event)

    def observe_mastery(
        self,
        lesson_id: str,
        state: str,
        *,
        note: str = "",
        request_id: str = "",
    ) -> dict[str, Any]:
        """Advance one lesson's mastery state along its evidence."""
        request = _request_id(request_id)
        existing = self.store.find(request, event_type=EVENT_MASTERY)
        if existing is not None:
            return existing
        lesson = _text(lesson_id, "lesson", limit=80)
        name = str(state).strip().lower()
        if name not in MASTERY_EVIDENCE:
            raise QazStateError(
                "mastery_state_not_recordable",
                "mastery.observed records an evidenced state above unknown",
                state=name,
            )
        if lesson not in {str(item) for item in self._completed()}:
            raise QazStateError(
                "mastery_without_completion",
                "a mastery state needs completion evidence first",
                lesson=lesson,
            )
        current = _project_mastery(self.store.events())[0].get(lesson, "unknown")
        if MASTERY_ORDER[name] <= MASTERY_ORDER[current]:
            raise QazStateError(
                "mastery_not_advancing",
                "a recorded mastery state must move forward",
                lesson=lesson,
                current=current,
                requested=name,
            )
        requirement = MASTERY_EVIDENCE[name]
        evidence: dict[str, Any] = {"kind": "completion", "lesson": lesson}
        if requirement["ledger"] == "mastery":
            records = list(self._mastery())
            matches = [
                (index, record)
                for index, record in enumerate(records, start=1)
                if str(record.get("lesson", "")).strip() == lesson
            ]
            if not matches:
                raise QazStateError(
                    "mastery_without_assessment",
                    "that state needs a scored mastery record",
                    lesson=lesson,
                    state=name,
                )
            index, record = matches[-1]
            level = str(record.get("level", "")).strip().upper()
            if _level_number(level) < _level_number(requirement["min_level"]):
                raise QazStateError(
                    "mastery_evidence_too_weak",
                    "the scored record is below the level this state requires",
                    lesson=lesson,
                    state=name,
                    level=level,
                    required=requirement["min_level"],
                )
            evidence = {
                "kind": "mastery",
                "lesson": lesson,
                "level": level,
                "record": index,
            }
        event = {
            "schema": STATE_SCHEMA,
            "event": EVENT_MASTERY,
            "id": request,
            "at": _now(),
            "lesson": lesson,
            "state": name,
            "evidence": evidence,
            "note": str(note).strip()[:500],
        }
        return self.store.append(event)

    def quest_transition(
        self,
        quest: str,
        to_state: str,
        *,
        expected_state: str,
        source: str = "",
        note: str = "",
        request_id: str = "",
    ) -> dict[str, Any]:
        """Move a quest, refusing a choice made against a stale state."""
        request = _request_id(request_id)
        existing = self.store.find(request, event_type=EVENT_QUEST)
        if existing is not None:
            return existing
        quest_id = _text(quest, "quest", limit=80)
        if not _ID_PATTERN.fullmatch(quest_id):
            raise QazStateError(
                "invalid_quest_id",
                "quest id must be 1-80 letters, digits, dots, colons, dashes or underscores",
            )
        target = str(to_state).strip().lower()
        expected = str(expected_state).strip().lower()
        for name in (expected, target):
            if name not in QUEST_STATES:
                raise QazStateError(
                    "unknown_quest_state",
                    "that is not a documented quest state",
                    state=name,
                )
        current = _project_quests(self.store.events()).get(quest_id, {})
        current_state = str(current.get("state", QUEST_INITIAL))
        if expected != current_state:
            raise QazStateError(
                "stale_quest_state",
                "the choice was made against a stale quest state",
                quest=quest_id,
                expected=expected,
                current=current_state,
            )
        allowed = QUEST_TRANSITIONS[current_state]
        if target not in allowed:
            raise QazStateError(
                "invalid_quest_transition",
                "that quest transition is not in the documented chain",
                quest=quest_id,
                current=current_state,
                requested=target,
                allowed=list(allowed),
            )
        event = {
            "schema": STATE_SCHEMA,
            "event": EVENT_QUEST,
            "id": request,
            "at": _now(),
            "quest": quest_id,
            "from": current_state,
            "to": target,
            "expected_state": expected,
            "source": str(source).strip()[:120],
            "note": str(note).strip()[:500],
        }
        return self.store.append(event)

    def remember(
        self,
        kind: str,
        subject: str,
        text: str,
        *,
        source: str = "",
        consent: bool = False,
        supersedes: str = "",
        request_id: str = "",
    ) -> dict[str, Any]:
        """Record a consented memory; a correction keeps its lineage."""
        request = _request_id(request_id)
        existing = self.store.find(
            request,
            event_type=EVENT_MEMORY,
            event_kind=str(kind).strip().lower(),
        )
        if existing is not None:
            return existing
        name = str(kind).strip().lower()
        if name in OUT_OF_SCOPE_MEMORY_KINDS:
            raise QazStateError(
                "scope_violation",
                "QAZ learner memory does not hold claims about Vera",
                kind=name,
            )
        if name not in MEMORY_KINDS:
            raise QazStateError(
                "unknown_memory_kind",
                "that memory kind is not part of the learner model",
                kind=name,
            )
        if consent is not True:
            raise QazStateError(
                "consent_required",
                "a learner memory needs explicit consent",
            )
        label = _text(subject, "subject", limit=120)
        body = _text(text, "text", limit=2000)
        target = str(supersedes).strip()
        if name == "correction":
            if not target:
                raise QazStateError(
                    "missing_supersedes",
                    "a correction must name the memory it corrects",
                )
            known = {entry["id"] for entry in _project_memories(self.store.events())}
            if target not in known:
                raise QazStateError(
                    "unknown_supersedes",
                    "a correction must point at an earlier memory",
                    supersedes=target,
                )
        elif target:
            raise QazStateError(
                "unexpected_supersedes",
                "only a correction carries a supersedes reference",
            )
        event = {
            "schema": STATE_SCHEMA,
            "event": EVENT_MEMORY,
            "id": request,
            "at": _now(),
            "memory": f"mem-{uuid.uuid4().hex}",
            "kind": name,
            "subject": label,
            "text": body,
            "source": str(source).strip()[:120],
            "consent": True,
            "supersedes": target,
        }
        return self.store.append(event)


__all__ = [
    "COMPLETION_LEDGER",
    "EVENT_MEMORY",
    "EVENT_MASTERY",
    "EVENT_QUEST",
    "EVENT_RELATIONSHIP",
    "EVENT_TYPES",
    "MASTERY_EVIDENCE",
    "MASTERY_LEDGER",
    "MASTERY_ORDER",
    "MASTERY_STATES",
    "MEMORY_KINDS",
    "OUT_OF_SCOPE_MEMORY_KINDS",
    "QUEST_INITIAL",
    "QUEST_STATES",
    "QUEST_TRANSITIONS",
    "QazLearnerState",
    "QazStateError",
    "QazStateStore",
    "RELATIONSHIP_BASELINE",
    "RELATIONSHIP_DELTA_LIMIT",
    "RELATIONSHIP_DIMENSIONS",
    "RELATIONSHIP_EVENTS",
    "RELATIONSHIP_MAX",
    "RELATIONSHIP_MIN",
    "STATE_LEDGER",
    "STATE_SCHEMA",
    "STATE_SCOPE",
]
