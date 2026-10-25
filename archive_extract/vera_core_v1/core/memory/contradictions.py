"""
Vera Bishop — core/memory/contradictions.py
===========================================

Module: 108
Version: 0.2.0
Status: Memory foundation / contradiction tracking

Purpose
-------
Maintain an explicit, bounded index of conflicting memory claims.

A contradiction is not automatically an error.

Two records can conflict because:

    * a previous belief was incorrect
    * new evidence changed the known state
    * two sources disagree
    * an observation was uncertain
    * an entity was incorrectly identified
    * information became stale
    * the same concept was interpreted differently
    * a memory was superseded rather than simply deleted

This module records the conflict.

It does NOT decide which claim is universally true.

Architectural position
----------------------
    observation
        |
        v
    candidate memory
        |
        +----> provenance
        |
        +----> contradiction index
        |
        v
    semantic / episodic / procedural storage

Design goals
------------
1. Explicit contradiction records.
2. Preserve both sides of a conflict.
3. Confidence-aware comparison.
4. Source/provenance awareness.
5. Bounded active storage.
6. Deterministic conflict identifiers.
7. Support supersession without destructive deletion.
8. Explainable conflict inspection.
9. Dependency-light implementation.
10. Safe serialization and restoration.

Architectural rules
-------------------
The contradiction index must not:

    * silently overwrite memory
    * decide truth by itself
    * delete the older claim
    * modify personality
    * perform causal reasoning
    * replace provenance
    * replace semantic memory
    * replace executive policy
    * invoke an LLM
    * access hardware

Resolution belongs to the subsystem that owns the disputed knowledge.

The index provides evidence for that decision.

Example
-------
Old:

    "The room is empty."

New:

    "Thomas is in the room."

The correct response is not:

    delete old memory

Instead the system can record:

    conflict:
        old claim = room empty
        new claim = Thomas present
        reason    = value_changed

A later subsystem may determine that the new observation supersedes
the old state because it is newer and more reliable.

This preserves epistemic history.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
import hashlib
import math
import time
from typing import Any, Iterable, Mapping


# ============================================================================
# SECTION 1 — CONSTANTS
# ============================================================================

CONTRADICTION_SCHEMA_VERSION = 1

DEFAULT_MAX_CONFLICTS = 2048

DEFAULT_CONFIDENCE = 0.5

MIN_CONFIDENCE = 0.0
MAX_CONFIDENCE = 1.0


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class ContradictionReason(str, Enum):
    """
    Common reasons why two memory claims may conflict.
    """

    VALUE_CHANGED = "value_changed"
    SOURCE_DISAGREEMENT = "source_disagreement"
    TEMPORAL_CHANGE = "temporal_change"
    ENTITY_MISMATCH = "entity_mismatch"
    INTERPRETATION_CONFLICT = "interpretation_conflict"
    LOW_CONFIDENCE = "low_confidence"
    STALE_MEMORY = "stale_memory"
    DUPLICATE_IDENTITY = "duplicate_identity"
    MANUAL = "manual"
    UNKNOWN = "unknown"


class ConflictStatus(str, Enum):
    """
    Current lifecycle state of a contradiction.

    OPEN:
        Conflict has not been resolved or superseded.

    REVIEWED:
        Conflict has been inspected but no definitive resolution
        has been established.

    RESOLVED:
        A later decision established how the conflict should be
        interpreted.

    SUPERSEDED:
        One claim replaced another because the world/state changed.

    DISMISSED:
        The conflict was determined not to represent a meaningful
        contradiction.
    """

    OPEN = "open"
    REVIEWED = "reviewed"
    RESOLVED = "resolved"
    SUPERSEDED = "superseded"
    DISMISSED = "dismissed"


class ResolutionType(str, Enum):
    """
    How a contradiction was resolved.
    """

    NEWER_CLAIM = "newer_claim"
    HIGHER_CONFIDENCE = "higher_confidence"
    MORE_RELIABLE_SOURCE = "more_reliable_source"
    BOTH_VALID_CONTEXTUAL = "both_valid_contextual"
    MANUAL = "manual"
    DISMISSED = "dismissed"
    UNKNOWN = "unknown"


# ============================================================================
# SECTION 3 — UTILITY FUNCTIONS
# ============================================================================

def _clamp(
    value: float,
    minimum: float,
    maximum: float,
) -> float:
    """Clamp a numeric value into a safe range."""
    try:
        numeric = float(value)
    except (TypeError, ValueError):
        numeric = minimum

    if not math.isfinite(numeric):
        numeric = minimum

    return max(
        minimum,
        min(maximum, numeric),
    )


def _timestamp(value: Any) -> float:
    """Normalize a timestamp into a finite float."""
    try:
        result = float(value)
    except (TypeError, ValueError):
        return time.time()

    if not math.isfinite(result):
        return time.time()

    return result


def _normalize_text(value: Any) -> str:
    """
    Produce a stable textual representation for identifiers and
    comparison keys.
    """
    if isinstance(value, str):
        return value.strip()

    return str(value).strip()


def _stable_value(value: Any) -> str:
    """
    Produce a deterministic representation suitable for hashing.

    This is intentionally not used as a truth evaluator.
    """
    if value is None:
        return "null"

    if isinstance(value, Mapping):
        parts = [
            f"{_stable_value(key)}={_stable_value(item)}"
            for key, item in sorted(
                value.items(),
                key=lambda pair: str(pair[0]),
            )
        ]
        return "{" + ",".join(parts) + "}"

    if isinstance(value, (list, tuple)):
        return "[" + ",".join(
            _stable_value(item)
            for item in value
        ) + "]"

    if isinstance(value, (set, frozenset)):
        return "{" + ",".join(
            sorted(
                _stable_value(item)
                for item in value
            )
        ) + "}"

    return repr(value)


def _json_safe(value: Any) -> Any:
    """Convert common Python values into JSON-compatible structures."""
    if value is None:
        return None

    if isinstance(value, (str, int, float, bool)):
        return value

    if isinstance(value, Mapping):
        return {
            str(key): _json_safe(item)
            for key, item in value.items()
        }

    if isinstance(value, (list, tuple)):
        return [
            _json_safe(item)
            for item in value
        ]

    if isinstance(value, (set, frozenset)):
        return [
            _json_safe(item)
            for item in sorted(
                value,
                key=lambda item: repr(item),
            )
        ]

    if hasattr(value, "to_dict"):
        try:
            return _json_safe(value.to_dict())
        except Exception:
            pass

    return repr(value)


# ============================================================================
# SECTION 4 — CONTRADICTION RECORD
# ============================================================================

@dataclass
class Contradiction:
    """
    One explicit conflict between two memory claims.

    The index deliberately stores both old and new claims.

    Nothing in this record declares either claim to be universally true.
    """

    old: Any
    new: Any

    reason: str = ContradictionReason.VALUE_CHANGED.value

    old_confidence: float = DEFAULT_CONFIDENCE
    new_confidence: float = DEFAULT_CONFIDENCE

    old_source: str | None = None
    new_source: str | None = None

    old_id: str | None = None
    new_id: str | None = None

    old_timestamp: float | None = None
    new_timestamp: float | None = None

    conflict_id: str | None = None

    status: ConflictStatus = ConflictStatus.OPEN

    resolution: ResolutionType = ResolutionType.UNKNOWN

    resolution_note: str | None = None

    created_at: float = field(
        default_factory=time.time
    )

    updated_at: float = field(
        default_factory=time.time
    )

    def __post_init__(self) -> None:
        self.reason = str(self.reason)

        self.old_confidence = _clamp(
            self.old_confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.new_confidence = _clamp(
            self.new_confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        if self.old_timestamp is not None:
            self.old_timestamp = _timestamp(
                self.old_timestamp
            )

        if self.new_timestamp is not None:
            self.new_timestamp = _timestamp(
                self.new_timestamp
            )

        self.created_at = _timestamp(
            self.created_at
        )

        self.updated_at = _timestamp(
            self.updated_at
        )

        if self.conflict_id is None:
            self.conflict_id = self.generate_id()

        self.conflict_id = str(
            self.conflict_id
        )

    # ------------------------------------------------------------------------
    # Identity
    # ------------------------------------------------------------------------

    def generate_id(self) -> str:
        """
        Generate a deterministic conflict identifier from the claims.

        The identifier is not a security credential.
        """
        material = "|".join(
            (
                _stable_value(self.old),
                _stable_value(self.new),
                str(self.old_id or ""),
                str(self.new_id or ""),
                self.reason,
            )
        )

        digest = hashlib.sha256(
            material.encode("utf-8")
        ).hexdigest()[:20]

        return f"conflict-{digest}"

    # ------------------------------------------------------------------------
    # Derived state
    # ------------------------------------------------------------------------

    @property
    def confidence_delta(self) -> float:
        """Difference between the confidence of the two claims."""
        return (
            self.new_confidence
            - self.old_confidence
        )

    @property
    def newer_claim(self) -> str | None:
        """
        Return which claim has the later timestamp.

        Returns None when timestamps are unavailable or equal.
        """
        if (
            self.old_timestamp is None
            or self.new_timestamp is None
        ):
            return None

        if self.new_timestamp > self.old_timestamp:
            return "new"

        if self.old_timestamp > self.new_timestamp:
            return "old"

        return None

    @property
    def confidence_winner(self) -> str | None:
        """
        Return the higher-confidence claim.

        Equal confidence produces no winner.
        """
        if (
            self.new_confidence
            > self.old_confidence
        ):
            return "new"

        if (
            self.old_confidence
            > self.new_confidence
        ):
            return "old"

        return None

    @property
    def is_open(self) -> bool:
        """Whether the contradiction still requires resolution."""
        return self.status == ConflictStatus.OPEN

    def resolve(
        self,
        resolution: ResolutionType,
        *,
        note: str | None = None,
        status: ConflictStatus = ConflictStatus.RESOLVED,
    ) -> None:
        """Record a resolution without deleting the conflicting claims."""
        self.resolution = resolution
        self.status = status
        self.resolution_note = note
        self.updated_at = time.time()

    def to_dict(self) -> dict[str, Any]:
        """Serialize the contradiction into migration-friendly data."""
        return {
            "conflict_id": self.conflict_id,
            "old": _json_safe(self.old),
            "new": _json_safe(self.new),
            "reason": self.reason,
            "old_confidence": self.old_confidence,
            "new_confidence": self.new_confidence,
            "old_source": self.old_source,
            "new_source": self.new_source,
            "old_id": self.old_id,
            "new_id": self.new_id,
            "old_timestamp": self.old_timestamp,
            "new_timestamp": self.new_timestamp,
            "status": self.status.value,
            "resolution": self.resolution.value,
            "resolution_note": self.resolution_note,
            "created_at": self.created_at,
            "updated_at": self.updated_at,
        }

    @classmethod
    def from_dict(
        cls,
        data: Mapping[str, Any],
    ) -> "Contradiction":
        """Restore a contradiction from serialized state."""
        if not isinstance(data, Mapping):
            raise ValueError(
                "contradiction data must be a mapping"
            )

        status_raw = data.get(
            "status",
            ConflictStatus.OPEN.value,
        )

        resolution_raw = data.get(
            "resolution",
            ResolutionType.UNKNOWN.value,
        )

        try:
            status = ConflictStatus(
                status_raw
            )
        except ValueError:
            status = ConflictStatus.OPEN

        try:
            resolution = ResolutionType(
                resolution_raw
            )
        except ValueError:
            resolution = ResolutionType.UNKNOWN

        return cls(
            old=data.get("old"),
            new=data.get("new"),
            reason=data.get(
                "reason",
                ContradictionReason.VALUE_CHANGED.value,
            ),
            old_confidence=data.get(
                "old_confidence",
                DEFAULT_CONFIDENCE,
            ),
            new_confidence=data.get(
                "new_confidence",
                DEFAULT_CONFIDENCE,
            ),
            old_source=data.get(
                "old_source"
            ),
            new_source=data.get(
                "new_source"
            ),
            old_id=data.get(
                "old_id"
            ),
            new_id=data.get(
                "new_id"
            ),
            old_timestamp=data.get(
                "old_timestamp"
            ),
            new_timestamp=data.get(
                "new_timestamp"
            ),
            conflict_id=data.get(
                "conflict_id"
            ),
            status=status,
            resolution=resolution,
            resolution_note=data.get(
                "resolution_note"
            ),
            created_at=data.get(
                "created_at",
                time.time(),
            ),
            updated_at=data.get(
                "updated_at",
                time.time(),
            ),
        )


# ============================================================================
# SECTION 5 — CONTRADICTION INDEX
# ============================================================================

class ContradictionIndex:
    """
    Bounded active contradiction index.

    The index is intentionally separate from MemoryStore.

    MemoryStore answers:

        "What information do we have?"

    ContradictionIndex answers:

        "Which pieces of information are currently in conflict?"

    Neither component independently determines absolute truth.
    """

    def __init__(
        self,
        max_conflicts: int = DEFAULT_MAX_CONFLICTS,
    ) -> None:
        if max_conflicts < 1:
            raise ValueError(
                "max_conflicts must be >= 1"
            )

        self.max_conflicts = int(
            max_conflicts
        )

        self.conflicts: list[
            Contradiction
        ] = []

        self._by_id: dict[
            str,
            Contradiction,
        ] = {}

    # ------------------------------------------------------------------------
    # Addition
    # ------------------------------------------------------------------------

    def add(
        self,
        old: Any,
        new: Any,
        reason: str = (
            ContradictionReason.VALUE_CHANGED.value
        ),
        *,
        old_confidence: float = DEFAULT_CONFIDENCE,
        new_confidence: float = DEFAULT_CONFIDENCE,
        old_source: str | None = None,
        new_source: str | None = None,
        old_id: str | None = None,
        new_id: str | None = None,
        old_timestamp: float | None = None,
        new_timestamp: float | None = None,
    ) -> Contradiction:
        """
        Record a contradiction.

        Existing identical conflict identifiers are not duplicated.
        """
        conflict = Contradiction(
            old=old,
            new=new,
            reason=reason,
            old_confidence=old_confidence,
            new_confidence=new_confidence,
            old_source=old_source,
            new_source=new_source,
            old_id=old_id,
            new_id=new_id,
            old_timestamp=old_timestamp,
            new_timestamp=new_timestamp,
        )

        existing = self._by_id.get(
            conflict.conflict_id
        )

        if existing is not None:
            return existing

        self.conflicts.append(
            conflict
        )

        self._by_id[
            conflict.conflict_id
        ] = conflict

        self._trim()

        return conflict

    # ------------------------------------------------------------------------
    # Compatibility helpers
    # ------------------------------------------------------------------------

    def record(
        self,
        old: Any,
        new: Any,
        **kwargs: Any,
    ) -> Contradiction:
        """Alias for add(), useful for semantic readability."""
        return self.add(
            old,
            new,
            **kwargs,
        )

    # ------------------------------------------------------------------------
    # Capacity management
    # ------------------------------------------------------------------------

    def _trim(self) -> None:
        """
        Retain the newest active conflict records.

        Resolved conflicts are not automatically treated as disposable
        merely because they have been resolved; history may be valuable.
        The oldest records are removed only when the active bound is
        exceeded.
        """
        if len(self.conflicts) <= self.max_conflicts:
            return

        self.conflicts.sort(
            key=lambda conflict:
                conflict.updated_at
        )

        excess = (
            len(self.conflicts)
            - self.max_conflicts
        )

        removed = self.conflicts[:excess]
        self.conflicts = self.conflicts[excess:]

        for conflict in removed:
            self._by_id.pop(
                conflict.conflict_id,
                None,
            )

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def get(
        self,
        conflict_id: str,
    ) -> Contradiction | None:
        """Retrieve one contradiction by identifier."""
        return self._by_id.get(
            str(conflict_id)
        )

    def all(
        self,
        *,
        status: ConflictStatus | str | None = None,
    ) -> list[Contradiction]:
        """
        Return conflicts ordered newest first.

        Optional status filtering is provided for diagnostics and
        resolution workflows.
        """
        selected = list(
            self.conflicts
        )

        if status is not None:
            if not isinstance(
                status,
                ConflictStatus,
            ):
                try:
                    status = ConflictStatus(
                        status
                    )
                except ValueError:
                    return []

            selected = [
                conflict
                for conflict in selected
                if conflict.status == status
            ]

        return sorted(
            selected,
            key=lambda conflict:
                conflict.updated_at,
            reverse=True,
        )

    def open_conflicts(self) -> list[Contradiction]:
        """Return unresolved conflicts."""
        return self.all(
            status=ConflictStatus.OPEN
        )

    # ------------------------------------------------------------------------
    # Search
    # ------------------------------------------------------------------------

    def find_by_memory_id(
        self,
        memory_id: str,
    ) -> list[Contradiction]:
        """
        Find contradictions involving a memory identifier.
        """
        identifier = str(memory_id)

        return [
            conflict
            for conflict in self.conflicts
            if (
                conflict.old_id == identifier
                or conflict.new_id == identifier
            )
        ]

    def find_by_source(
        self,
        source: str,
    ) -> list[Contradiction]:
        """Find contradictions involving a given source."""
        source = str(source)

        return [
            conflict
            for conflict in self.conflicts
            if (
                conflict.old_source == source
                or conflict.new_source == source
            )
        ]

    def find(
        self,
        *,
        old: Any = None,
        new: Any = None,
        reason: str | None = None,
    ) -> list[Contradiction]:
        """
        Search contradictions using optional claim/reason filters.
        """
        results = self.conflicts

        if old is not None:
            old_key = _stable_value(old)

            results = [
                conflict
                for conflict in results
                if _stable_value(
                    conflict.old
                ) == old_key
            ]

        if new is not None:
            new_key = _stable_value(new)

            results = [
                conflict
                for conflict in results
                if _stable_value(
                    conflict.new
                ) == new_key
            ]

        if reason is not None:
            reason = str(reason)

            results = [
                conflict
                for conflict in results
                if conflict.reason == reason
            ]

        return sorted(
            results,
            key=lambda conflict:
                conflict.updated_at,
            reverse=True,
        )

    # ------------------------------------------------------------------------
    # Resolution
    # ------------------------------------------------------------------------

    def resolve(
        self,
        conflict_id: str,
        resolution: ResolutionType | str,
        *,
        note: str | None = None,
        status: ConflictStatus = ConflictStatus.RESOLVED,
    ) -> Contradiction | None:
        """
        Mark a contradiction as resolved without deleting its history.
        """
        conflict = self.get(
            conflict_id
        )

        if conflict is None:
            return None

        if not isinstance(
            resolution,
            ResolutionType,
        ):
            try:
                resolution = ResolutionType(
                    resolution
                )
            except ValueError:
                resolution = ResolutionType.UNKNOWN

        conflict.resolve(
            resolution,
            note=note,
            status=status,
        )

        return conflict

    def supersede(
        self,
        conflict_id: str,
        *,
        note: str | None = None,
    ) -> Contradiction | None:
        """
        Mark a conflict as superseded.

        This is useful when new state legitimately replaces old state.
        """
        return self.resolve(
            conflict_id,
            ResolutionType.NEWER_CLAIM,
            note=note,
            status=ConflictStatus.SUPERSEDED,
        )

    def dismiss(
        self,
        conflict_id: str,
        *,
        note: str | None = None,
    ) -> Contradiction | None:
        """Mark a conflict as non-actionable."""
        return self.resolve(
            conflict_id,
            ResolutionType.DISMISSED,
            note=note,
            status=ConflictStatus.DISMISSED,
        )

    # ------------------------------------------------------------------------
    # Inspection
    # ------------------------------------------------------------------------

    def explain(
        self,
        conflict_id: str,
    ) -> dict[str, Any]:
        """
        Return an inspectable explanation of one contradiction.
        """
        conflict = self.get(
            conflict_id
        )

        if conflict is None:
            return {
                "exists": False,
                "conflict_id": str(
                    conflict_id
                ),
            }

        return {
            "exists": True,
            "conflict_id": conflict.conflict_id,
            "old": _json_safe(
                conflict.old
            ),
            "new": _json_safe(
                conflict.new
            ),
            "reason": conflict.reason,
            "old_confidence": (
                conflict.old_confidence
            ),
            "new_confidence": (
                conflict.new_confidence
            ),
            "confidence_delta": (
                conflict.confidence_delta
            ),
            "old_source": conflict.old_source,
            "new_source": conflict.new_source,
            "old_id": conflict.old_id,
            "new_id": conflict.new_id,
            "old_timestamp": (
                conflict.old_timestamp
            ),
            "new_timestamp": (
                conflict.new_timestamp
            ),
            "newer_claim": conflict.newer_claim,
            "confidence_winner": (
                conflict.confidence_winner
            ),
            "status": conflict.status.value,
            "resolution": (
                conflict.resolution.value
            ),
            "resolution_note": (
                conflict.resolution_note
            ),
            "created_at": conflict.created_at,
            "updated_at": conflict.updated_at,
        }

    # ------------------------------------------------------------------------
    # Statistics
    # ------------------------------------------------------------------------

    def statistics(self) -> dict[str, Any]:
        """Return bounded diagnostic statistics."""
        by_status: dict[str, int] = {}
        by_reason: dict[str, int] = {}

        for conflict in self.conflicts:
            status = conflict.status.value
            reason = conflict.reason

            by_status[status] = (
                by_status.get(status, 0) + 1
            )

            by_reason[reason] = (
                by_reason.get(reason, 0) + 1
            )

        return {
            "total": len(self.conflicts),
            "open": sum(
                1
                for conflict in self.conflicts
                if conflict.is_open
            ),
            "by_status": by_status,
            "by_reason": by_reason,
            "max_conflicts": self.max_conflicts,
        }

    # ------------------------------------------------------------------------
    # Maintenance
    # ------------------------------------------------------------------------

    def remove(
        self,
        conflict_id: str,
    ) -> bool:
        """
        Remove a contradiction from the active index.

        This should be used sparingly.

        Resolution is normally preferable to deletion because the
        historical conflict may be useful for audit and learning.
        """
        identifier = str(
            conflict_id
        )

        conflict = self._by_id.pop(
            identifier,
            None,
        )

        if conflict is None:
            return False

        self.conflicts = [
            item
            for item in self.conflicts
            if item.conflict_id != identifier
        ]

        return True

    def clear(
        self,
        *,
        include_resolved: bool = True,
    ) -> None:
        """
        Clear contradiction records.

        By default all records are cleared.

        If include_resolved=False, only open/reviewed conflicts are
        removed and resolved history remains available.
        """
        if include_resolved:
            self.conflicts.clear()
            self._by_id.clear()
            return

        retained = [
            conflict
            for conflict in self.conflicts
            if conflict.status
            in (
                ConflictStatus.RESOLVED,
                ConflictStatus.SUPERSEDED,
                ConflictStatus.DISMISSED,
            )
        ]

        self.conflicts = retained

        self._by_id = {
            conflict.conflict_id: conflict
            for conflict in retained
        }

    # ------------------------------------------------------------------------
    # Serialization
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the contradiction index.

        Plain data is used so persistence remains independent from the
        storage backend.
        """
        return {
            "schema_version": (
                CONTRADICTION_SCHEMA_VERSION
            ),
            "max_conflicts": (
                self.max_conflicts
            ),
            "conflicts": [
                conflict.to_dict()
                for conflict in self.conflicts
            ],
        }

    @classmethod
    def from_dict(
        cls,
        data: Mapping[str, Any],
    ) -> "ContradictionIndex":
        """Restore an index from serialized state."""
        if not isinstance(
            data,
            Mapping,
        ):
            raise ValueError(
                "contradiction index data must be a mapping"
            )

        index = cls(
            max_conflicts=data.get(
                "max_conflicts",
                DEFAULT_MAX_CONFLICTS,
            )
        )

        raw_conflicts = data.get(
            "conflicts",
            [],
        )

        if not isinstance(
            raw_conflicts,
            list,
        ):
            raise ValueError(
                "conflicts must be a list"
            )

        for raw in raw_conflicts:
            conflict = Contradiction.from_dict(
                raw
            )

            if conflict.conflict_id in index._by_id:
                continue

            index.conflicts.append(
                conflict
            )

            index._by_id[
                conflict.conflict_id
            ] = conflict

        index._trim()

        return index

    # ------------------------------------------------------------------------
    # Protocol support
    # ------------------------------------------------------------------------

    def __len__(self) -> int:
        return len(
            self.conflicts
        )

    def __iter__(self):
        return iter(
            self.all()
        )


# ============================================================================
# SECTION 6 — CONVENIENCE COMPARISON
# ============================================================================

def detect_contradiction(
    old: Any,
    new: Any,
) -> bool:
    """
    Determine whether two values are different enough to represent
    a candidate contradiction.

    This is intentionally conservative:

        different != necessarily contradictory

    Callers should provide semantic context before recording a conflict.
    """
    return _stable_value(old) != _stable_value(new)


# ============================================================================
# SECTION 7 — MODULE SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-free smoke tests for the contradiction subsystem.
    """
    results: dict[str, bool] = {}

    index = ContradictionIndex(
        max_conflicts=4
    )

    conflict = index.add(
        old={
            "room": "empty"
        },
        new={
            "room": "occupied"
        },
        reason=ContradictionReason.VALUE_CHANGED.value,
        old_confidence=0.60,
        new_confidence=0.90,
        old_source="memory",
        new_source="observation",
        old_id="memory-001",
        new_id="observation-002",
        old_timestamp=100.0,
        new_timestamp=200.0,
    )

    results["creation"] = (
        conflict.conflict_id is not None
        and len(index) == 1
    )

    results["preserves_old_claim"] = (
        conflict.old
        == {"room": "empty"}
    )

    results["preserves_new_claim"] = (
        conflict.new
        == {"room": "occupied"}
    )

    results["confidence_comparison"] = (
        conflict.confidence_winner
        == "new"
    )

    results["temporal_comparison"] = (
        conflict.newer_claim
        == "new"
    )

    results["open_state"] = (
        conflict.status
        == ConflictStatus.OPEN
    )

    explanation = index.explain(
        conflict.conflict_id
    )

    results["explanation"] = (
        explanation["exists"] is True
        and explanation["reason"]
        == ContradictionReason.VALUE_CHANGED.value
    )

    resolved = index.resolve(
        conflict.conflict_id,
        ResolutionType.NEWER_CLAIM,
        note="New observation supersedes stale state.",
    )

    results["resolution"] = (
        resolved is not None
        and resolved.status
        == ConflictStatus.RESOLVED
        and resolved.resolution
        == ResolutionType.NEWer_CLAIM
        if False
        else (
            resolved is not None
            and resolved.status
            == ConflictStatus.RESOLVED
            and resolved.resolution
            == ResolutionType.NEWER_CLAIM
        )
    )

    results["history_preserved"] = (
        len(index) == 1
        and index.get(
            conflict.conflict_id
        )
        is not None
    )

    serialized = index.to_dict()

    restored = (
        ContradictionIndex.from_dict(
            serialized
        )
    )

    results["round_trip"] = (
        len(restored) == 1
        and restored.get(
            conflict.conflict_id
        )
        is not None
    )

    results["difference_detection"] = (
        detect_contradiction(
            {"value": 1},
            {"value": 2},
        )
        is True
        and detect_contradiction(
            {"value": 1},
            {"value": 1},
        )
        is False
    )

    return results


# ============================================================================
# SECTION 8 — SCRIPT ENTRY POINT
# ============================================================================

if __name__ == "__main__":
    results = self_test()

    failed = [
        name
        for name, passed in results.items()
        if not passed
    ]

    if failed:
        raise SystemExit(
            "ContradictionIndex self-test failed: "
            + ", ".join(failed)
        )

    print(
        "ContradictionIndex self-test passed."
    )
