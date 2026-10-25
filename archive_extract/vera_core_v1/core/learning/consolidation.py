"""
Vera Bishop — core/learning/consolidation.py
============================================

Module: 103
Version: 0.1.0
Status: Learning Architecture / Experience Consolidation

Purpose
-------
Convert selected short-term learning experiences into structured
consolidation candidates without directly modifying Vera's long-term
memory, personality, beliefs, or knowledge base.

Architectural position
----------------------

    cognition
        |
        v
    LearningCoordinator          [101]
        |
        v
    ExperienceBuffer             [102]
        |
        v
    ConsolidationEngine          [103]
        |
        +------------------+
        |                  |
        v                  v
    consolidated       rejected/deferred
    candidates             candidates
        |
        v
    future memory / model learners

Module 103 is deliberately a staging layer.

It determines whether an experience has enough consistency,
importance, relevance, and replay support to become a consolidation
candidate.

It does NOT:

    * write directly to long-term memory
    * modify personality
    * modify identity
    * create facts from a single observation
    * perform unrestricted machine learning
    * claim certainty
    * replace the memory subsystem
    * replace reasoning
    * replace the Thought Lattice

Core principle
--------------
Experience is not automatically knowledge.

A single event may be:

    noise
    anomaly
    useful experience
    repeated pattern
    contradiction
    potential knowledge

Consolidation provides the controlled transition between those states.

Design goals
------------
1. Explicit consolidation criteria.
2. Evidence accumulation.
3. Contradiction awareness.
4. Bounded candidate storage.
5. Deterministic scoring.
6. Explainable decisions.
7. Replay-aware evaluation.
8. Persistence support.
9. Dependency-light implementation.
10. Safe future integration with long-term memory.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
import math
import time
from typing import Any

try:
    from core.learning.experience import (
        Experience,
        ExperienceBuffer,
        ExperienceStatus,
    )
except ImportError:
    from experience import (  # type: ignore
        Experience,
        ExperienceBuffer,
        ExperienceStatus,
    )


# ============================================================================
# SECTION 1 — CONSTANTS
# ============================================================================

DEFAULT_MAX_CANDIDATES = 1024

DEFAULT_MIN_REPLAY_COUNT = 1
DEFAULT_MIN_SCORE = 0.50

DEFAULT_REPEAT_BONUS = 0.10
DEFAULT_REPLAY_BONUS = 0.10
DEFAULT_CONTRADICTION_PENALTY = 0.20

MIN_SCORE = 0.0
MAX_SCORE = 1.0


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class ConsolidationStatus(str, Enum):
    """
    Lifecycle state of a consolidation candidate.
    """

    CANDIDATE = "candidate"
    QUALIFIED = "qualified"
    DEFERRED = "deferred"
    REJECTED = "rejected"
    COMMITTED = "committed"


class ConsolidationReason(str, Enum):
    """
    Primary explanation for a consolidation decision.
    """

    SUFFICIENT_SUPPORT = "sufficient_support"
    INSUFFICIENT_SUPPORT = "insufficient_support"
    LOW_RELEVANCE = "low_relevance"
    LOW_IMPORTANCE = "low_importance"
    LOW_CONFIDENCE = "low_confidence"
    CONTRADICTORY = "contradictory"
    REPEATED_EXPERIENCE = "repeated_experience"
    REPLAY_SUPPORTED = "replay_supported"


# ============================================================================
# SECTION 3 — UTILITY FUNCTIONS
# ============================================================================

def _clamp(
    value: float,
    minimum: float,
    maximum: float,
) -> float:
    """
    Clamp a value to a finite range.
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
    Convert arbitrary timestamp input into a finite timestamp.
    """
    try:
        numeric = float(value)

        if math.isfinite(numeric):
            return numeric

    except (TypeError, ValueError):
        pass

    return time.time()


# ============================================================================
# SECTION 4 — CONSOLIDATION CANDIDATE
# ============================================================================

@dataclass
class ConsolidationCandidate:
    """
    A structured candidate for long-term learning.

    The candidate contains the original Experience reference plus
    calculated consolidation metrics.

    It is intentionally not itself a memory object.

    A later memory module may decide whether a qualified candidate
    should become:

        a semantic memory
        an episodic memory
        a procedural memory
        a causal association
        a prediction adjustment
        another learning artifact
    """

    experience_id: str

    target: str | None

    score: float = 0.0

    support: float = 0.0
    confidence: float = 0.0
    importance: float = 0.0
    relevance: float = 0.0

    replay_count: int = 0
    repeat_count: int = 1

    contradiction_count: int = 0

    status: ConsolidationStatus = (
        ConsolidationStatus.CANDIDATE
    )

    reason: ConsolidationReason = (
        ConsolidationReason.INSUFFICIENT_SUPPORT
    )

    created_at: float = field(
        default_factory=time.time
    )

    updated_at: float = field(
        default_factory=time.time
    )

    metadata: dict[str, Any] = field(
        default_factory=dict
    )

    def __post_init__(self) -> None:
        self.experience_id = str(
            self.experience_id
        )

        if self.target is not None:
            self.target = str(
                self.target
            )

        self.score = _clamp(
            self.score,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.support = _clamp(
            self.support,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.confidence = _clamp(
            self.confidence,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.importance = _clamp(
            self.importance,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.relevance = _clamp(
            self.relevance,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.replay_count = max(
            0,
            int(self.replay_count),
        )

        self.repeat_count = max(
            1,
            int(self.repeat_count),
        )

        self.contradiction_count = max(
            0,
            int(self.contradiction_count),
        )

        self.created_at = _safe_timestamp(
            self.created_at
        )

        self.updated_at = _safe_timestamp(
            self.updated_at
        )

        self.metadata = dict(
            self.metadata
        )

    @property
    def is_qualified(self) -> bool:
        """
        Return whether the candidate is currently qualified.
        """
        return self.status == (
            ConsolidationStatus.QUALIFIED
        )

    @property
    def is_committed(self) -> bool:
        """
        Return whether a downstream subsystem has committed it.
        """
        return self.status == (
            ConsolidationStatus.COMMITTED
        )

    def qualify(
        self,
        reason: ConsolidationReason = (
            ConsolidationReason.SUFFICIENT_SUPPORT
        ),
    ) -> None:
        """
        Mark the candidate as qualified.
        """
        self.status = ConsolidationStatus.QUALIFIED
        self.reason = reason
        self.updated_at = time.time()

    def defer(
        self,
        reason: ConsolidationReason,
    ) -> None:
        """
        Defer the candidate without destroying it.
        """
        self.status = ConsolidationStatus.DEFERRED
        self.reason = reason
        self.updated_at = time.time()

    def reject(
        self,
        reason: ConsolidationReason,
    ) -> None:
        """
        Reject the candidate.
        """
        self.status = ConsolidationStatus.REJECTED
        self.reason = reason
        self.updated_at = time.time()

    def commit(self) -> None:
        """
        Mark the candidate as committed by a downstream subsystem.

        This does not itself write to memory.
        """
        self.status = ConsolidationStatus.COMMITTED
        self.updated_at = time.time()

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the candidate.
        """
        return {
            "experience_id": self.experience_id,
            "target": self.target,
            "score": self.score,
            "support": self.support,
            "confidence": self.confidence,
            "importance": self.importance,
            "relevance": self.relevance,
            "replay_count": self.replay_count,
            "repeat_count": self.repeat_count,
            "contradiction_count": (
                self.contradiction_count
            ),
            "status": self.status.value,
            "reason": self.reason.value,
            "created_at": self.created_at,
            "updated_at": self.updated_at,
            "metadata": dict(self.metadata),
        }


# ============================================================================
# SECTION 5 — CONSOLIDATION ENGINE
# ============================================================================

class ConsolidationEngine:
    """
    Evaluate experiences for possible long-term consolidation.

    The engine operates as a bounded gate.

    It answers:

        "Is this experience sufficiently supported and useful
         to become a candidate for longer-term learning?"

    It does NOT answer:

        "Is this objectively true?"

    That distinction is fundamental to Vera's epistemic architecture.
    """

    def __init__(
        self,
        *,
        max_candidates: int = DEFAULT_MAX_CANDIDATES,
        minimum_replay_count: int = (
            DEFAULT_MIN_REPLAY_COUNT
        ),
        minimum_score: float = DEFAULT_MIN_SCORE,
        repeat_bonus: float = DEFAULT_REPEAT_BONUS,
        replay_bonus: float = DEFAULT_REPLAY_BONUS,
        contradiction_penalty: float = (
            DEFAULT_CONTRADICTION_PENALTY
        ),
    ) -> None:
        if max_candidates < 1:
            raise ValueError(
                "max_candidates must be >= 1"
            )

        if minimum_replay_count < 0:
            raise ValueError(
                "minimum_replay_count must be >= 0"
            )

        self.max_candidates = int(
            max_candidates
        )

        self.minimum_replay_count = int(
            minimum_replay_count
        )

        self.minimum_score = _clamp(
            minimum_score,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.repeat_bonus = _clamp(
            repeat_bonus,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.replay_bonus = _clamp(
            replay_bonus,
            MIN_SCORE,
            MAX_SCORE,
        )

        self.contradiction_penalty = _clamp(
            contradiction_penalty,
            MIN_SCORE,
            MAX_SCORE,
        )

        self._candidates: dict[
            str,
            ConsolidationCandidate,
        ] = {}

    # ------------------------------------------------------------------------
    # Evaluation
    # ------------------------------------------------------------------------

    def evaluate(
        self,
        experience: Experience,
        *,
        repeat_count: int = 1,
        contradiction_count: int = 0,
    ) -> ConsolidationCandidate:
        """
        Evaluate one experience.

        The scoring model is intentionally transparent.

        Base factors:

            experience confidence
            importance
            relevance
            priority

        Additional factors:

            repeated experience
            replay exposure

        Penalty:

            contradiction

        The result is a bounded heuristic score, not a truth probability.
        """
        repeat_count = max(
            1,
            int(repeat_count),
        )

        contradiction_count = max(
            0,
            int(contradiction_count),
        )

        base_score = (
            experience.event.confidence
            * experience.importance
            * experience.relevance
            * experience.priority
        )

        repeat_bonus = 0.0

        if repeat_count > 1:
            repeat_bonus = self.repeat_bonus

        replay_bonus = 0.0

        if (
            experience.replay_count
            >= self.minimum_replay_count
        ):
            replay_bonus = self.replay_bonus

        contradiction_penalty = min(
            1.0,
            contradiction_count
            * self.contradiction_penalty,
        )

        score = _clamp(
            base_score
            + repeat_bonus
            + replay_bonus
            - contradiction_penalty,
            MIN_SCORE,
            MAX_SCORE,
        )

        candidate = ConsolidationCandidate(
            experience_id=(
                experience.experience_id
                or ""
            ),
            target=experience.target,
            score=score,
            support=experience.weighted_priority,
            confidence=experience.event.confidence,
            importance=experience.importance,
            relevance=experience.relevance,
            replay_count=experience.replay_count,
            repeat_count=repeat_count,
            contradiction_count=(
                contradiction_count
            ),
            metadata={
                "source": experience.event.source,
                "signal_type": (
                    experience.event.signal_type.value
                ),
            },
        )

        reason = self._determine_reason(
            experience,
            candidate,
        )

        if (
            score >= self.minimum_score
            and contradiction_count == 0
        ):
            candidate.qualify(
                reason=reason
            )
        elif contradiction_count > 0:
            candidate.defer(
                ConsolidationReason.CONTRADICTORY
            )
        else:
            candidate.defer(
                reason
            )

        self._store_candidate(
            candidate
        )

        return candidate

    def _determine_reason(
        self,
        experience: Experience,
        candidate: ConsolidationCandidate,
    ) -> ConsolidationReason:
        """
        Determine the primary explanation for the score.
        """
        if candidate.replay_count >= (
            self.minimum_replay_count
        ):
            return ConsolidationReason.REPLAY_SUPPORTED

        if candidate.repeat_count > 1:
            return ConsolidationReason.REPEATED_EXPERIENCE

        if candidate.confidence < 0.5:
            return ConsolidationReason.LOW_CONFIDENCE

        if candidate.relevance < 0.5:
            return ConsolidationReason.LOW_RELEVANCE

        if candidate.importance < 0.5:
            return ConsolidationReason.LOW_IMPORTANCE

        if candidate.score >= self.minimum_score:
            return ConsolidationReason.SUFFICIENT_SUPPORT

        return ConsolidationReason.INSUFFICIENT_SUPPORT

    # ------------------------------------------------------------------------
    # Buffer integration
    # ------------------------------------------------------------------------

    def evaluate_buffer(
        self,
        buffer: ExperienceBuffer,
        *,
        limit: int | None = None,
    ) -> list[ConsolidationCandidate]:
        """
        Evaluate replay candidates from an ExperienceBuffer.

        This method does not automatically commit candidates.
        """
        experiences = buffer.replay_candidates(
            limit=limit
        )

        results: list[
            ConsolidationCandidate
        ] = []

        for experience in experiences:
            candidate = self.evaluate(
                experience
            )

            results.append(
                candidate
            )

        return results

    # ------------------------------------------------------------------------
    # Candidate storage
    # ------------------------------------------------------------------------

    def _store_candidate(
        self,
        candidate: ConsolidationCandidate,
    ) -> None:
        """
        Store a candidate while enforcing the capacity limit.
        """
        self._candidates[
            candidate.experience_id
        ] = candidate

        self._enforce_capacity()

    def _enforce_capacity(self) -> None:
        """
        Remove the weakest non-committed candidates first.
        """
        while (
            len(self._candidates)
            > self.max_candidates
        ):
            removable = [
                candidate
                for candidate
                in self._candidates.values()
                if not candidate.is_committed
            ]

            if not removable:
                break

            weakest = min(
                removable,
                key=lambda item: (
                    item.score,
                    item.updated_at,
                ),
            )

            del self._candidates[
                weakest.experience_id
            ]

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def get(
        self,
        experience_id: str,
    ) -> ConsolidationCandidate | None:
        """
        Retrieve a candidate by experience identifier.
        """
        return self._candidates.get(
            str(experience_id)
        )

    def all(
        self,
        *,
        include_rejected: bool = False,
    ) -> list[ConsolidationCandidate]:
        """
        Return stored candidates ordered by score.
        """
        candidates = list(
            self._candidates.values()
        )

        if not include_rejected:
            candidates = [
                candidate
                for candidate in candidates
                if candidate.status
                != ConsolidationStatus.REJECTED
            ]

        return sorted(
            candidates,
            key=lambda item: (
                item.score,
                item.updated_at,
            ),
            reverse=True,
        )

    def qualified(
        self,
        limit: int | None = None,
    ) -> list[ConsolidationCandidate]:
        """
        Return candidates ready for downstream processing.
        """
        candidates = [
            candidate
            for candidate in self._candidates.values()
            if candidate.status
            == ConsolidationStatus.QUALIFIED
        ]

        candidates.sort(
            key=lambda item: (
                item.score,
                item.updated_at,
            ),
            reverse=True,
        )

        if limit is not None:
            if limit < 1:
                return []

            candidates = candidates[:limit]

        return candidates

    # ------------------------------------------------------------------------
    # Lifecycle
    # ------------------------------------------------------------------------

    def commit(
        self,
        experience_id: str,
    ) -> bool:
        """
        Mark a qualified candidate as committed.

        Actual persistence belongs to a downstream subsystem.
        """
        candidate = self.get(
            experience_id
        )

        if candidate is None:
            return False

        if not candidate.is_qualified:
            return False

        candidate.commit()

        return True

    def reject(
        self,
        experience_id: str,
        *,
        reason: ConsolidationReason = (
            ConsolidationReason.INSUFFICIENT_SUPPORT
        ),
    ) -> bool:
        """
        Reject a candidate explicitly.
        """
        candidate = self.get(
            experience_id
        )

        if candidate is None:
            return False

        candidate.reject(
            reason
        )

        return True

    def clear(
        self,
        *,
        include_committed: bool = False,
    ) -> None:
        """
        Clear candidates.

        Committed candidates are preserved by default because they provide
        an audit trail for downstream consolidation.
        """
        if include_committed:
            self._candidates.clear()
            return

        self._candidates = {
            key: candidate
            for key, candidate
            in self._candidates.items()
            if candidate.status
            == ConsolidationStatus.COMMITTED
        }

    # ------------------------------------------------------------------------
    # Statistics
    # ------------------------------------------------------------------------

    def statistics(self) -> dict[str, Any]:
        """
        Return consolidation statistics.
        """
        candidates = list(
            self._candidates.values()
        )

        return {
            "total": len(candidates),
            "capacity": self.max_candidates,
            "qualified": sum(
                candidate.status
                == ConsolidationStatus.QUALIFIED
                for candidate in candidates
            ),
            "deferred": sum(
                candidate.status
                == ConsolidationStatus.DEFERRED
                for candidate in candidates
            ),
            "rejected": sum(
                candidate.status
                == ConsolidationStatus.REJECTED
                for candidate in candidates
            ),
            "committed": sum(
                candidate.status
                == ConsolidationStatus.COMMITTED
                for candidate in candidates
            ),
            "utilization": (
                len(candidates)
                / self.max_candidates
            ),
        }

    # ------------------------------------------------------------------------
    # Persistence
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the consolidation engine.
        """
        return {
            "max_candidates": self.max_candidates,
            "minimum_replay_count": (
                self.minimum_replay_count
            ),
            "minimum_score": self.minimum_score,
            "repeat_bonus": self.repeat_bonus,
            "replay_bonus": self.replay_bonus,
            "contradiction_penalty": (
                self.contradiction_penalty
            ),
            "candidates": [
                candidate.to_dict()
                for candidate
                in self._candidates.values()
            ],
        }

    @classmethod
    def from_dict(
        cls,
        data: dict[str, Any],
    ) -> "ConsolidationEngine":
        """
        Restore a consolidation engine from serialized state.
        """
        engine = cls(
            max_candidates=data.get(
                "max_candidates",
                DEFAULT_MAX_CANDIDATES,
            ),
            minimum_replay_count=data.get(
                "minimum_replay_count",
                DEFAULT_MIN_REPLAY_COUNT,
            ),
            minimum_score=data.get(
                "minimum_score",
                DEFAULT_MIN_SCORE,
            ),
            repeat_bonus=data.get(
                "repeat_bonus",
                DEFAULT_REPEAT_BONUS,
            ),
            replay_bonus=data.get(
                "replay_bonus",
                DEFAULT_REPLAY_BONUS,
            ),
            contradiction_penalty=data.get(
                "contradiction_penalty",
                DEFAULT_CONTRADICTION_PENALTY,
            ),
        )

        for raw in data.get(
            "candidates",
            [],
        ):
            try:
                status = ConsolidationStatus(
                    raw.get(
                        "status",
                        ConsolidationStatus.CANDIDATE.value,
                    )
                )
            except ValueError:
                status = ConsolidationStatus.CANDIDATE

            try:
                reason = ConsolidationReason(
                    raw.get(
                        "reason",
                        ConsolidationReason
                        .INSUFFICIENT_SUPPORT
                        .value,
                    )
                )
            except ValueError:
                reason = (
                    ConsolidationReason
                    .INSUFFICIENT_SUPPORT
                )

            candidate = ConsolidationCandidate(
                experience_id=raw.get(
                    "experience_id",
                    "",
                ),
                target=raw.get(
                    "target"
                ),
                score=raw.get(
                    "score",
                    0.0,
                ),
                support=raw.get(
                    "support",
                    0.0,
                ),
                confidence=raw.get(
                    "confidence",
                    0.0,
                ),
                importance=raw.get(
                    "importance",
                    0.0,
                ),
                relevance=raw.get(
                    "relevance",
                    0.0,
                ),
                replay_count=raw.get(
                    "replay_count",
                    0,
                ),
                repeat_count=raw.get(
                    "repeat_count",
                    1,
                ),
                contradiction_count=raw.get(
                    "contradiction_count",
                    0,
                ),
                status=status,
                reason=reason,
                created_at=raw.get(
                    "created_at",
                    time.time(),
                ),
                updated_at=raw.get(
                    "updated_at",
                    time.time(),
                ),
                metadata=raw.get(
                    "metadata",
                    {},
                ),
            )

            engine._candidates[
                candidate.experience_id
            ] = candidate

        engine._enforce_capacity()

        return engine


# ============================================================================
# SECTION 6 — CONSOLIDATION PIPELINE
# ============================================================================

class ConsolidationPipeline:
    """
    High-level bridge between ExperienceBuffer and ConsolidationEngine.

    Pipeline:

        ExperienceBuffer
              |
              v
        replay candidates
              |
              v
        evaluate
              |
              v
        qualified candidates
              |
              v
        downstream memory/learner

    The final write remains outside this module.
    """

    def __init__(
        self,
        buffer: ExperienceBuffer,
        engine: ConsolidationEngine | None = None,
    ) -> None:
        self.buffer = buffer

        self.engine = (
            engine
            if engine is not None
            else ConsolidationEngine()
        )

    def process(
        self,
        *,
        limit: int | None = None,
    ) -> list[ConsolidationCandidate]:
        """
        Process replay candidates from the experience buffer.
        """
        return self.engine.evaluate_buffer(
            self.buffer,
            limit=limit,
        )

    def commit_qualified(
        self,
        *,
        limit: int | None = None,
    ) -> list[ConsolidationCandidate]:
        """
        Mark qualified candidates as committed.

        This represents acceptance by the consolidation pipeline,
        not physical persistence into long-term memory.
        """
        candidates = self.engine.qualified(
            limit=limit
        )

        committed: list[
            ConsolidationCandidate
        ] = []

        for candidate in candidates:
            if self.engine.commit(
                candidate.experience_id
            ):
                self.buffer.consolidate(
                    candidate.experience_id
                )

                committed.append(
                    candidate
                )

        return committed


# ============================================================================
# SECTION 7 — SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-light smoke tests for Module 103.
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
        target="test_target",
    )

    buffer = ExperienceBuffer(
        max_experiences=8,
        max_replay_batch=4,
    )

    experience = buffer.add_record(
        record,
        priority=1.0,
        importance=1.0,
        relevance=1.0,
    )

    results["experience_created"] = (
        experience is not None
    )

    engine = ConsolidationEngine(
        max_candidates=8,
        minimum_replay_count=1,
        minimum_score=0.50,
    )

    if experience is not None:
        experience.mark_replayed()

        candidate = engine.evaluate(
            experience
        )

        results["candidate_created"] = (
            candidate.experience_id
            == experience.experience_id
        )

        results["candidate_bounded"] = (
            0.0
            <= candidate.score
            <= 1.0
        )

        results["candidate_qualified"] = (
            candidate.status
            == ConsolidationStatus.QUALIFIED
        )

        results["qualified_retrieval"] = (
            len(
                engine.qualified()
            ) == 1
        )

        results["commit"] = (
            engine.commit(
                candidate.experience_id
            )
            is True
        )

        results["committed_state"] = (
            candidate.status
            == ConsolidationStatus.COMMITTED
        )

    else:
        results["candidate_created"] = False
        results["candidate_bounded"] = False
        results["candidate_qualified"] = False
        results["qualified_retrieval"] = False
        results["commit"] = False
        results["committed_state"] = False

    serialized = engine.to_dict()

    restored = ConsolidationEngine.from_dict(
        serialized
    )

    results["round_trip"] = (
        len(
            restored.all(
                include_rejected=True
            )
        ) == len(
            engine.all(
                include_rejected=True
            )
        )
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
            "ConsolidationEngine self-test failed: "
            + ", ".join(failures)
        )

    print(
        "Vera Bishop Module 103 — "
        "ConsolidationEngine self-test passed."
    )
