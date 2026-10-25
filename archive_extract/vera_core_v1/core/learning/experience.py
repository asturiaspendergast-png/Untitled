"""
Vera Bishop — core/learning/experience.py
=========================================

Module: 102
Version: 0.1.0
Status: Learning Architecture / Experience Buffer

Purpose
-------
Provide Vera with a bounded experience buffer between cognitive processing
and downstream learning systems.

Architectural position
----------------------

    perception / memory / cognition
                |
                v
        LearningCoordinator
                |
                v
         ExperienceBuffer
                |
        +-------+-------+
        |       |       |
        v       v       v
    prediction  feedback  future learners

Module 101 — LearningCoordinator
    decides whether a learning signal should be accepted.

Module 102 — ExperienceBuffer
    retains accepted experience records long enough for downstream
    learning systems to process them.

This separation is intentional.

The coordinator decides:
    "Is this a learning event worth processing?"

The experience buffer decides:
    "What recent learning experiences should remain available?"

The buffer does NOT:
    * perform machine learning
    * decide causality
    * modify personality
    * control hardware
    * replace long-term memory
    * claim that recent experience is permanent knowledge

Design goals
------------
1. Bounded storage.
2. Explicit provenance.
3. Recency-aware retrieval.
4. Priority-aware retrieval.
5. Duplicate handling.
6. Stable serialization.
7. Deterministic behavior where practical.
8. Easy integration with Module 101.
9. Future support for replay and consolidation.
10. No hidden learning.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
import math
import time
from typing import Any, Iterable

try:
    from core.learning.coordinator import (
        LearningEvent,
        LearningRecord,
        LearningStatus,
    )
except ImportError:
    # Allows direct development/testing from unusual execution contexts.
    from coordinator import (  # type: ignore
        LearningEvent,
        LearningRecord,
        LearningStatus,
    )


# ============================================================================
# SECTION 1 — CONSTANTS
# ============================================================================

DEFAULT_MAX_EXPERIENCES = 2048
DEFAULT_MAX_REPLAY_BATCH = 32

MIN_PRIORITY = 0.0
MAX_PRIORITY = 1.0

MIN_IMPORTANCE = 0.0
MAX_IMPORTANCE = 1.0

MIN_RELEVANCE = 0.0
MAX_RELEVANCE = 1.0


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class ExperienceStatus(str, Enum):
    """
    Lifecycle state of an experience.

    ACTIVE:
        Available for normal learning retrieval.

    REPLAYED:
        Previously selected for downstream replay.

    CONSOLIDATED:
        Marked as processed by a downstream learning system.

    DISCARDED:
        No longer considered active.
    """

    ACTIVE = "active"
    REPLAYED = "replayed"
    CONSOLIDATED = "consolidated"
    DISCARDED = "discarded"


# ============================================================================
# SECTION 3 — UTILITY FUNCTIONS
# ============================================================================

def _clamp(
    value: float,
    minimum: float,
    maximum: float,
) -> float:
    """
    Clamp a numeric value to a finite range.
    """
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


def _safe_timestamp(value: Any) -> float:
    """
    Convert a value to a finite timestamp.
    """
    try:
        timestamp = float(value)

        if math.isfinite(timestamp):
            return timestamp

    except (TypeError, ValueError):
        pass

    return time.time()


# ============================================================================
# SECTION 4 — EXPERIENCE
# ============================================================================

@dataclass
class Experience:
    """
    One bounded learning experience.

    An Experience wraps a LearningEvent while adding information useful
    to replay and consolidation.

    priority:
        How strongly the experience should compete for replay.

    importance:
        How important the experience is judged to be for future learning.

    relevance:
        Current relevance to retrieval.

    replay_count:
        Number of times the experience has been replayed.

    status:
        Current lifecycle state.

    The values are intentionally bounded and inspectable.
    """

    event: LearningEvent

    priority: float = 0.5
    importance: float = 0.5
    relevance: float = 0.5

    replay_count: int = 0

    status: ExperienceStatus = ExperienceStatus.ACTIVE

    experience_id: str | None = None

    created_at: float = field(
        default_factory=time.time
    )

    last_replayed_at: float | None = None

    metadata: dict[str, Any] = field(
        default_factory=dict
    )

    def __post_init__(self) -> None:
        self.priority = _clamp(
            self.priority,
            MIN_PRIORITY,
            MAX_PRIORITY,
        )

        self.importance = _clamp(
            self.importance,
            MIN_IMPORTANCE,
            MAX_IMPORTANCE,
        )

        self.relevance = _clamp(
            self.relevance,
            MIN_RELEVANCE,
            MAX_RELEVANCE,
        )

        self.replay_count = max(
            0,
            int(self.replay_count),
        )

        self.created_at = _safe_timestamp(
            self.created_at
        )

        if self.last_replayed_at is not None:
            self.last_replayed_at = _safe_timestamp(
                self.last_replayed_at
            )

        if self.experience_id is not None:
            self.experience_id = str(
                self.experience_id
            )

        self.metadata = dict(self.metadata)

    @property
    def target(self) -> str | None:
        """
        Convenience access to the event target.
        """
        return self.event.target

    @property
    def weighted_priority(self) -> float:
        """
        Combine priority, importance, relevance, and event confidence.

        This is a retrieval score, not a probability.
        """
        return _clamp(
            self.priority
            * self.importance
            * self.relevance
            * self.event.confidence,
            0.0,
            1.0,
        )

    def mark_replayed(self) -> None:
        """
        Mark this experience as having been replayed.
        """
        self.replay_count += 1
        self.last_replayed_at = time.time()

        if self.status == ExperienceStatus.ACTIVE:
            self.status = ExperienceStatus.REPLAYED

    def mark_consolidated(self) -> None:
        """
        Mark this experience as processed by a downstream learner.
        """
        self.status = ExperienceStatus.CONSOLIDATED

    def mark_discarded(self) -> None:
        """
        Mark this experience as inactive.
        """
        self.status = ExperienceStatus.DISCARDED

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the experience.
        """
        return {
            "event": self.event.to_dict(),
            "priority": self.priority,
            "importance": self.importance,
            "relevance": self.relevance,
            "weighted_priority": self.weighted_priority,
            "replay_count": self.replay_count,
            "status": self.status.value,
            "experience_id": self.experience_id,
            "created_at": self.created_at,
            "last_replayed_at": self.last_replayed_at,
            "metadata": dict(self.metadata),
        }


# ============================================================================
# SECTION 5 — EXPERIENCE BUFFER
# ============================================================================

class ExperienceBuffer:
    """
    Bounded short-to-medium-term learning experience store.

    Responsibilities
    ----------------
    * accept learning records
    * retain accepted experiences
    * rank replay candidates
    * retrieve recent experiences
    * retrieve target-specific experiences
    * track replay
    * mark consolidation
    * enforce storage limits
    * serialize state

    Non-responsibilities
    --------------------
    * deciding whether an event is valid
    * performing gradient-based learning
    * long-term autobiographical memory
    * causal discovery
    * action execution
    """

    def __init__(
        self,
        *,
        max_experiences: int = DEFAULT_MAX_EXPERIENCES,
        max_replay_batch: int = DEFAULT_MAX_REPLAY_BATCH,
    ) -> None:
        if max_experiences < 1:
            raise ValueError(
                "max_experiences must be >= 1"
            )

        if max_replay_batch < 1:
            raise ValueError(
                "max_replay_batch must be >= 1"
            )

        self.max_experiences = int(
            max_experiences
        )

        self.max_replay_batch = int(
            max_replay_batch
        )

        self._experiences: list[Experience] = []

        self._sequence = 0

    # ------------------------------------------------------------------------
    # Insertion
    # ------------------------------------------------------------------------

    def add(
        self,
        event: LearningEvent,
        *,
        priority: float = 0.5,
        importance: float = 0.5,
        relevance: float = 0.5,
        experience_id: str | None = None,
        metadata: dict[str, Any] | None = None,
    ) -> Experience:
        """
        Add a learning event to the experience buffer.

        The event itself is preserved rather than modified.
        """
        if experience_id is None:
            experience_id = self._generate_id()

        experience = Experience(
            event=event,
            priority=priority,
            importance=importance,
            relevance=relevance,
            experience_id=experience_id,
            metadata=metadata or {},
        )

        self._experiences.append(experience)

        self._enforce_capacity()

        return experience

    def add_record(
        self,
        record: LearningRecord,
        *,
        priority: float | None = None,
        importance: float = 0.5,
        relevance: float = 0.5,
        experience_id: str | None = None,
        metadata: dict[str, Any] | None = None,
    ) -> Experience | None:
        """
        Add an accepted LearningRecord.

        Rejected and deferred records are not automatically inserted.
        """
        if record.status != LearningStatus.ACCEPTED:
            return None

        if priority is None:
            priority = abs(
                record.applied_weight
            )

        return self.add(
            record.event,
            priority=priority,
            importance=importance,
            relevance=relevance,
            experience_id=experience_id,
            metadata=metadata,
        )

    def _generate_id(self) -> str:
        """
        Generate a deterministic process-local experience identifier.
        """
        self._sequence += 1

        return f"exp-{self._sequence:08d}"

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def all(
        self,
        *,
        include_discarded: bool = False,
    ) -> list[Experience]:
        """
        Return experiences in insertion order.
        """
        if include_discarded:
            return list(self._experiences)

        return [
            experience
            for experience in self._experiences
            if experience.status
            != ExperienceStatus.DISCARDED
        ]

    def recent(
        self,
        limit: int = 10,
    ) -> list[Experience]:
        """
        Return the most recent active experiences.
        """
        if limit < 1:
            return []

        active = self.all()

        return list(
            reversed(active[-limit:])
        )

    def by_target(
        self,
        target: str,
        *,
        limit: int | None = None,
    ) -> list[Experience]:
        """
        Retrieve experiences associated with a target.
        """
        matches = [
            experience
            for experience in self._experiences
            if experience.status
            != ExperienceStatus.DISCARDED
            and experience.target == str(target)
        ]

        matches.sort(
            key=lambda item: (
                item.weighted_priority,
                item.created_at,
            ),
            reverse=True,
        )

        if limit is not None:
            if limit < 1:
                return []

            matches = matches[:limit]

        return matches

    def replay_candidates(
        self,
        limit: int | None = None,
    ) -> list[Experience]:
        """
        Return active experiences ranked for replay.
        """
        if limit is None:
            limit = self.max_replay_batch

        if limit < 1:
            return []

        candidates = [
            experience
            for experience in self._experiences
            if experience.status
            in (
                ExperienceStatus.ACTIVE,
                ExperienceStatus.REPLAYED,
            )
        ]

        candidates.sort(
            key=lambda item: (
                item.weighted_priority,
                item.created_at,
            ),
            reverse=True,
        )

        return candidates[:limit]

    # ------------------------------------------------------------------------
    # Replay
    # ------------------------------------------------------------------------

    def replay(
        self,
        limit: int | None = None,
    ) -> list[Experience]:
        """
        Select and mark replay candidates.

        The experiences are returned to the caller for downstream
        learning systems.
        """
        candidates = self.replay_candidates(
            limit=limit
        )

        for experience in candidates:
            experience.mark_replayed()

        return list(candidates)

    # ------------------------------------------------------------------------
    # Lifecycle
    # ------------------------------------------------------------------------

    def consolidate(
        self,
        experience_id: str,
    ) -> bool:
        """
        Mark an experience as consolidated.
        """
        experience = self.get(
            experience_id
        )

        if experience is None:
            return False

        experience.mark_consolidated()

        return True

    def discard(
        self,
        experience_id: str,
    ) -> bool:
        """
        Mark an experience as discarded.
        """
        experience = self.get(
            experience_id
        )

        if experience is None:
            return False

        experience.mark_discarded()

        return True

    def get(
        self,
        experience_id: str,
    ) -> Experience | None:
        """
        Retrieve one experience by identifier.
        """
        identifier = str(experience_id)

        for experience in self._experiences:
            if experience.experience_id == identifier:
                return experience

        return None

    # ------------------------------------------------------------------------
    # Capacity management
    # ------------------------------------------------------------------------

    def _enforce_capacity(self) -> None:
        """
        Remove the least useful experiences when the buffer overflows.

        The buffer favors:
            higher retrieval value
            higher importance
            higher relevance

        Old experiences naturally become candidates for removal when
        newer, more valuable experiences arrive.
        """
        while len(self._experiences) > self.max_experiences:
            active = [
                experience
                for experience in self._experiences
                if experience.status
                != ExperienceStatus.DISCARDED
            ]

            if not active:
                self._experiences.pop(0)
                continue

            weakest = min(
                active,
                key=lambda item: (
                    item.weighted_priority,
                    item.created_at,
                ),
            )

            self._experiences.remove(
                weakest
            )

    # ------------------------------------------------------------------------
    # Statistics
    # ------------------------------------------------------------------------

    def statistics(self) -> dict[str, Any]:
        """
        Return buffer statistics.
        """
        experiences = self.all(
            include_discarded=True
        )

        active = sum(
            item.status
            in (
                ExperienceStatus.ACTIVE,
                ExperienceStatus.REPLAYED,
            )
            for item in experiences
        )

        replayed = sum(
            item.status
            == ExperienceStatus.REPLAYED
            for item in experiences
        )

        consolidated = sum(
            item.status
            == ExperienceStatus.CONSOLIDATED
            for item in experiences
        )

        discarded = sum(
            item.status
            == ExperienceStatus.DISCARDED
            for item in experiences
        )

        return {
            "total": len(experiences),
            "active": active,
            "replayed": replayed,
            "consolidated": consolidated,
            "discarded": discarded,
            "capacity": self.max_experiences,
            "utilization": (
                len(experiences)
                / self.max_experiences
            ),
        }

    # ------------------------------------------------------------------------
    # Maintenance
    # ------------------------------------------------------------------------

    def clear(
        self,
        *,
        include_consolidated: bool = True,
    ) -> None:
        """
        Clear buffer contents.

        If include_consolidated is False, consolidated experiences
        remain available.
        """
        if include_consolidated:
            self._experiences.clear()
            return

        self._experiences = [
            experience
            for experience in self._experiences
            if experience.status
            == ExperienceStatus.CONSOLIDATED
        ]

    # ------------------------------------------------------------------------
    # Persistence
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the experience buffer.
        """
        return {
            "max_experiences": self.max_experiences,
            "max_replay_batch": self.max_replay_batch,
            "sequence": self._sequence,
            "experiences": [
                experience.to_dict()
                for experience in self._experiences
            ],
        }

    @classmethod
    def from_dict(
        cls,
        data: dict[str, Any],
    ) -> "ExperienceBuffer":
        """
        Reconstruct an experience buffer.
        """
        # Importing here avoids unnecessary dependency work during
        # normal module initialization.
        try:
            from core.learning.coordinator import (
                LearningEvent,
                LearningSignalType,
            )
        except ImportError:
            from coordinator import (  # type: ignore
                LearningEvent,
                LearningSignalType,
            )

        buffer = cls(
            max_experiences=data.get(
                "max_experiences",
                DEFAULT_MAX_EXPERIENCES,
            ),
            max_replay_batch=data.get(
                "max_replay_batch",
                DEFAULT_MAX_REPLAY_BATCH,
            ),
        )

        buffer._sequence = max(
            0,
            int(
                data.get(
                    "sequence",
                    0,
                )
            ),
        )

        for raw in data.get(
            "experiences",
            [],
        ):
            raw_event = raw.get(
                "event",
                {},
            )

            try:
                signal_type = LearningSignalType(
                    raw_event.get(
                        "signal_type",
                        LearningSignalType.EXPERIENCE.value,
                    )
                )
            except ValueError:
                signal_type = (
                    LearningSignalType.EXPERIENCE
                )

            event = LearningEvent(
                source=raw_event.get(
                    "source",
                    "unknown",
                ),
                signal_type=signal_type,
                signal=raw_event.get(
                    "signal",
                    0.0,
                ),
                confidence=raw_event.get(
                    "confidence",
                    0.5,
                ),
                target=raw_event.get(
                    "target"
                ),
                observation_id=raw_event.get(
                    "observation_id"
                ),
                metadata=raw_event.get(
                    "metadata",
                    {},
                ),
                timestamp=raw_event.get(
                    "timestamp",
                    time.time(),
                ),
            )

            try:
                status = ExperienceStatus(
                    raw.get(
                        "status",
                        ExperienceStatus.ACTIVE.value,
                    )
                )
            except ValueError:
                status = ExperienceStatus.ACTIVE

            experience = Experience(
                event=event,
                priority=raw.get(
                    "priority",
                    0.5,
                ),
                importance=raw.get(
                    "importance",
                    0.5,
                ),
                relevance=raw.get(
                    "relevance",
                    0.5,
                ),
                replay_count=raw.get(
                    "replay_count",
                    0,
                ),
                status=status,
                experience_id=raw.get(
                    "experience_id"
                ),
                created_at=raw.get(
                    "created_at",
                    time.time(),
                ),
                last_replayed_at=raw.get(
                    "last_replayed_at"
                ),
                metadata=raw.get(
                    "metadata",
                    {},
                ),
            )

            buffer._experiences.append(
                experience
            )

        buffer._enforce_capacity()

        return buffer


# ============================================================================
# SECTION 6 — COORDINATOR BRIDGE
# ============================================================================

class ExperienceBridge:
    """
    Convenience bridge between Module 101 and Module 102.

    This does not replace LearningCoordinator.

    It simply provides a clean path:

        LearningRecord
              |
              v
        ExperienceBridge
              |
              v
        ExperienceBuffer
    """

    def __init__(
        self,
        buffer: ExperienceBuffer,
    ) -> None:
        self.buffer = buffer

    def accept(
        self,
        record: LearningRecord,
        *,
        priority: float | None = None,
        importance: float = 0.5,
        relevance: float = 0.5,
    ) -> Experience | None:
        """
        Add an accepted coordinator record to the buffer.
        """
        return self.buffer.add_record(
            record,
            priority=priority,
            importance=importance,
            relevance=relevance,
        )


# ============================================================================
# SECTION 7 — SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-light smoke tests for Module 102.
    """
    try:
        from core.learning.coordinator import (
            LearningCoordinator,
            LearningSignalType,
        )
    except ImportError:
        from coordinator import (  # type: ignore
            LearningCoordinator,
            LearningSignalType,
        )

    results: dict[str, bool] = {}

    coordinator = LearningCoordinator()

    record = coordinator.submit_signal(
        source="prediction",
        signal_type=LearningSignalType.PREDICTION_ERROR,
        signal=-0.8,
        confidence=1.0,
        target="test_prediction",
    )

    buffer = ExperienceBuffer(
        max_experiences=4,
        max_replay_batch=2,
    )

    experience = buffer.add_record(
        record,
        priority=0.9,
        importance=0.8,
        relevance=0.9,
    )

    results["accepted_record_inserted"] = (
        experience is not None
    )

    results["buffer_size"] = (
        len(buffer.all()) == 1
    )

    results["target_lookup"] = (
        len(
            buffer.by_target(
                "test_prediction"
            )
        ) == 1
    )

    candidates = buffer.replay(
        limit=1
    )

    results["replay"] = (
        len(candidates) == 1
        and candidates[0].replay_count == 1
    )

    experience_id = (
        candidates[0].experience_id
    )

    results["consolidation"] = (
        experience_id is not None
        and buffer.consolidate(
            experience_id
        )
        is True
    )

    serialized = buffer.to_dict()

    restored = ExperienceBuffer.from_dict(
        serialized
    )

    results["round_trip"] = (
        len(
            restored.all(
                include_discarded=True
            )
        ) == 1
    )

    return results


# ============================================================================
# SECTION 8 — EXECUTION
# ============================================================================

if __name__ == "__main__":
    results = self_test()

    failures = [
        name
        for name, passed in results.items()
        if not passed
    ]

    if failures:
        raise SystemExit(
            "ExperienceBuffer self-test failed: "
            + ", ".join(failures)
        )

    print(
        "Vera Bishop Module 102 — "
        "ExperienceBuffer self-test passed."
    )
"""
