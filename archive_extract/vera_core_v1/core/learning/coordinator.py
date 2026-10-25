"""
Vera Bishop — core/learning/coordinator.py
==========================================

Module: 101
Version: 0.1.0
Status: Learning Architecture / Learning Coordinator

Purpose
-------
Provide the controlled coordination layer for Vera's future learning
subsystem.

Module 101 begins Phase VII — Learning Architecture.

The coordinator does not itself implement machine learning. Instead,
it provides a bounded interface through which learning signals can be
collected, evaluated, routed, and recorded.

Architectural position
----------------------

    Cognitive Core
          |
          v
    prediction / reasoning / observation
          |
          v
    LearningCoordinator
          |
          +--> experience evaluation
          +--> prediction-error learning
          +--> reinforcement signals
          +--> concept learning
          +--> hypothesis revision
          +--> memory consolidation
          |
          v
    future learning modules

Design principles
-----------------
1. Learning must be explicit.
2. Learning signals require provenance.
3. Invalid signals must not corrupt state.
4. Learning is bounded.
5. Learning events remain inspectable.
6. The coordinator does not directly control the environment.
7. The coordinator does not silently rewrite personality.
8. The coordinator does not claim that every observation is a learning
   opportunity.
9. Future learning algorithms should be replaceable behind stable
   interfaces.
10. Learning must remain separable from execution.

This module intentionally uses dependency-light Python.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
import math
import time
from typing import Any, Iterable


# ============================================================================
# SECTION 1 — CONSTANTS
# ============================================================================

DEFAULT_MAX_EVENTS = 1024
DEFAULT_LEARNING_RATE = 0.10
DEFAULT_MIN_SIGNAL = -1.0
DEFAULT_MAX_SIGNAL = 1.0

MIN_CONFIDENCE = 0.0
MAX_CONFIDENCE = 1.0


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class LearningSignalType(str, Enum):
    """
    Types of learning signals recognized by the coordinator.
    """

    OBSERVATION = "observation"
    PREDICTION_ERROR = "prediction_error"
    REINFORCEMENT = "reinforcement"
    CORRECTION = "correction"
    FEEDBACK = "feedback"
    EXPERIENCE = "experience"


class LearningDisposition(str, Enum):
    """
    Coordinator decision regarding a learning event.
    """

    ACCEPT = "accept"
    REJECT = "reject"
    DEFER = "defer"


class LearningStatus(str, Enum):
    """
    Current state of a learning event.
    """

    RECEIVED = "received"
    ACCEPTED = "accepted"
    REJECTED = "rejected"
    DEFERRED = "deferred"


# ============================================================================
# SECTION 3 — UTILITY FUNCTIONS
# ============================================================================

def _clamp(
    value: float,
    minimum: float,
    maximum: float,
) -> float:
    """
    Clamp a finite numeric value to a bounded interval.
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
    Convert a timestamp into a finite Unix timestamp.
    """
    try:
        timestamp = float(value)

        if math.isfinite(timestamp):
            return timestamp

    except (TypeError, ValueError):
        pass

    return time.time()


# ============================================================================
# SECTION 4 — LEARNING EVENT
# ============================================================================

@dataclass(frozen=True)
class LearningEvent:
    """
    Immutable representation of one learning opportunity.

    source
        Component or subsystem that produced the signal.

    signal_type
        Category of learning information.

    signal
        Signed learning value.

        -1.0 = strongly negative
         0.0 = neutral
        +1.0 = strongly positive

    confidence
        Confidence in the learning signal itself.

    target
        Optional concept, hypothesis, prediction, skill, or other
        object that the learning event concerns.

    observation_id
        Optional provenance identifier.

    metadata
        Additional structured information.

    Important
    ---------
    A LearningEvent is a signal, not an automatic command to modify
    internal knowledge.
    """

    source: str
    signal_type: LearningSignalType

    signal: float = 0.0
    confidence: float = 0.5

    target: str | None = None
    observation_id: str | None = None

    metadata: dict[str, Any] = field(
        default_factory=dict
    )

    timestamp: float = field(
        default_factory=time.time
    )

    def __post_init__(self) -> None:
        object.__setattr__(
            self,
            "source",
            str(self.source),
        )

        object.__setattr__(
            self,
            "signal",
            _clamp(
                self.signal,
                DEFAULT_MIN_SIGNAL,
                DEFAULT_MAX_SIGNAL,
            ),
        )

        object.__setattr__(
            self,
            "confidence",
            _clamp(
                self.confidence,
                MIN_CONFIDENCE,
                MAX_CONFIDENCE,
            ),
        )

        object.__setattr__(
            self,
            "timestamp",
            _safe_timestamp(self.timestamp),
        )

        object.__setattr__(
            self,
            "metadata",
            dict(self.metadata),
        )

    @property
    def weighted_signal(self) -> float:
        """
        Return the signal after applying its confidence.
        """
        return _clamp(
            self.signal * self.confidence,
            DEFAULT_MIN_SIGNAL,
            DEFAULT_MAX_SIGNAL,
        )

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the event into plain data.
        """
        return {
            "source": self.source,
            "signal_type": self.signal_type.value,
            "signal": self.signal,
            "confidence": self.confidence,
            "weighted_signal": self.weighted_signal,
            "target": self.target,
            "observation_id": self.observation_id,
            "metadata": dict(self.metadata),
            "timestamp": self.timestamp,
        }


# ============================================================================
# SECTION 5 — LEARNING RECORD
# ============================================================================

@dataclass
class LearningRecord:
    """
    Internal record describing how the coordinator handled an event.
    """

    event: LearningEvent

    disposition: LearningDisposition
    status: LearningStatus

    applied_weight: float = 0.0

    reason: str = ""

    created_at: float = field(
        default_factory=time.time
    )

    def to_dict(self) -> dict[str, Any]:
        return {
            "event": self.event.to_dict(),
            "disposition": self.disposition.value,
            "status": self.status.value,
            "applied_weight": self.applied_weight,
            "reason": self.reason,
            "created_at": self.created_at,
        }


# ============================================================================
# SECTION 6 — LEARNING COORDINATOR
# ============================================================================

class LearningCoordinator:
    """
    Bounded coordinator for learning signals.

    Responsibilities
    ----------------
    * receive learning events
    * validate signals
    * apply bounded weighting
    * retain learning history
    * expose learning summaries
    * provide a future extension point for learning algorithms

    Non-responsibilities
    --------------------
    * model training
    * neural-network execution
    * autonomous action
    * direct memory persistence
    * personality modification
    * external-device control
    """

    def __init__(
        self,
        *,
        max_events: int = DEFAULT_MAX_EVENTS,
        learning_rate: float = DEFAULT_LEARNING_RATE,
        minimum_confidence: float = 0.0,
    ) -> None:
        if max_events < 1:
            raise ValueError(
                "max_events must be >= 1"
            )

        self.max_events = int(max_events)

        self.learning_rate = _clamp(
            learning_rate,
            0.0,
            1.0,
        )

        self.minimum_confidence = _clamp(
            minimum_confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self._records: list[LearningRecord] = []

        self._target_values: dict[str, float] = {}

    # ------------------------------------------------------------------------
    # Event submission
    # ------------------------------------------------------------------------

    def submit(
        self,
        event: LearningEvent,
    ) -> LearningRecord:
        """
        Receive and evaluate a learning event.
        """
        disposition, reason = self._evaluate(event)

        if disposition == LearningDisposition.ACCEPT:
            status = LearningStatus.ACCEPTED

            applied_weight = (
                event.weighted_signal
                * self.learning_rate
            )

            if event.target:
                self._apply_target_update(
                    event.target,
                    applied_weight,
                )

        elif disposition == LearningDisposition.REJECT:
            status = LearningStatus.REJECTED
            applied_weight = 0.0

        else:
            status = LearningStatus.DEFERRED
            applied_weight = 0.0

        record = LearningRecord(
            event=event,
            disposition=disposition,
            status=status,
            applied_weight=applied_weight,
            reason=reason,
        )

        self._records.append(record)

        self._enforce_capacity()

        return record

    def submit_signal(
        self,
        *,
        source: str,
        signal_type: LearningSignalType,
        signal: float,
        confidence: float = 0.5,
        target: str | None = None,
        observation_id: str | None = None,
        metadata: dict[str, Any] | None = None,
    ) -> LearningRecord:
        """
        Convenience API for creating and submitting a LearningEvent.
        """
        event = LearningEvent(
            source=source,
            signal_type=signal_type,
            signal=signal,
            confidence=confidence,
            target=target,
            observation_id=observation_id,
            metadata=metadata or {},
        )

        return self.submit(event)

    # ------------------------------------------------------------------------
    # Validation
    # ------------------------------------------------------------------------

    def _evaluate(
        self,
        event: LearningEvent,
    ) -> tuple[
        LearningDisposition,
        str,
    ]:
        """
        Determine whether a learning event should be accepted.
        """
        if not event.source.strip():
            return (
                LearningDisposition.REJECT,
                "Learning source is empty.",
            )

        if (
            event.confidence
            < self.minimum_confidence
        ):
            return (
                LearningDisposition.DEFER,
                "Learning confidence is below threshold.",
            )

        if (
            event.signal < DEFAULT_MIN_SIGNAL
            or event.signal > DEFAULT_MAX_SIGNAL
        ):
            return (
                LearningDisposition.REJECT,
                "Learning signal is outside allowed bounds.",
            )

        if (
            event.signal == 0.0
            and event.signal_type
            not in (
                LearningSignalType.OBSERVATION,
                LearningSignalType.EXPERIENCE,
            )
        ):
            return (
                LearningDisposition.DEFER,
                "Neutral signal provides insufficient learning pressure.",
            )

        return (
            LearningDisposition.ACCEPT,
            "Learning event accepted.",
        )

    # ------------------------------------------------------------------------
    # Target state
    # ------------------------------------------------------------------------

    def _apply_target_update(
        self,
        target: str,
        update: float,
    ) -> None:
        """
        Apply a small bounded update to a target's learning value.

        This is deliberately not a semantic memory implementation.

        The value represents only the coordinator's current learning
        signal for that target.
        """
        key = str(target)

        current = self._target_values.get(
            key,
            0.0,
        )

        self._target_values[key] = _clamp(
            current + update,
            DEFAULT_MIN_SIGNAL,
            DEFAULT_MAX_SIGNAL,
        )

    def target_value(
        self,
        target: str,
    ) -> float:
        """
        Return the coordinator's current bounded learning value.
        """
        return self._target_values.get(
            str(target),
            0.0,
        )

    # ------------------------------------------------------------------------
    # History
    # ------------------------------------------------------------------------

    def records(self) -> list[LearningRecord]:
        """
        Return a snapshot of learning records.
        """
        return list(self._records)

    def accepted_records(self) -> list[LearningRecord]:
        """
        Return accepted learning records.
        """
        return [
            record
            for record in self._records
            if record.status == LearningStatus.ACCEPTED
        ]

    def rejected_records(self) -> list[LearningRecord]:
        """
        Return rejected learning records.
        """
        return [
            record
            for record in self._records
            if record.status == LearningStatus.REJECTED
        ]

    def deferred_records(self) -> list[LearningRecord]:
        """
        Return deferred learning records.
        """
        return [
            record
            for record in self._records
            if record.status == LearningStatus.DEFERRED
        ]

    def _enforce_capacity(self) -> None:
        """
        Retain only the most recent bounded learning records.
        """
        overflow = (
            len(self._records)
            - self.max_events
        )

        if overflow > 0:
            del self._records[:overflow]

    # ------------------------------------------------------------------------
    # Statistics
    # ------------------------------------------------------------------------

    def statistics(self) -> dict[str, Any]:
        """
        Produce a deterministic learning summary.
        """
        total = len(self._records)

        accepted = sum(
            record.status == LearningStatus.ACCEPTED
            for record in self._records
        )

        rejected = sum(
            record.status == LearningStatus.REJECTED
            for record in self._records
        )

        deferred = sum(
            record.status == LearningStatus.DEFERRED
            for record in self._records
        )

        return {
            "total": total,
            "accepted": accepted,
            "rejected": rejected,
            "deferred": deferred,
            "acceptance_ratio": (
                accepted / total
                if total
                else 0.0
            ),
            "target_count": len(
                self._target_values
            ),
        }

    # ------------------------------------------------------------------------
    # Maintenance
    # ------------------------------------------------------------------------

    def clear_history(self) -> None:
        """
        Clear event history without clearing learned target values.
        """
        self._records.clear()

    def reset(self) -> None:
        """
        Clear both learning history and coordinator target state.
        """
        self._records.clear()
        self._target_values.clear()

    # ------------------------------------------------------------------------
    # Persistence
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize coordinator state.
        """
        return {
            "max_events": self.max_events,
            "learning_rate": self.learning_rate,
            "minimum_confidence": self.minimum_confidence,
            "records": [
                record.to_dict()
                for record in self._records
            ],
            "target_values": dict(
                self._target_values
            ),
        }

    @classmethod
    def from_dict(
        cls,
        data: dict[str, Any],
    ) -> "LearningCoordinator":
        """
        Reconstruct coordinator state from serialized data.
        """
        coordinator = cls(
            max_events=data.get(
                "max_events",
                DEFAULT_MAX_EVENTS,
            ),
            learning_rate=data.get(
                "learning_rate",
                DEFAULT_LEARNING_RATE,
            ),
            minimum_confidence=data.get(
                "minimum_confidence",
                0.0,
            ),
        )

        coordinator._target_values = {
            str(key): _clamp(
                value,
                DEFAULT_MIN_SIGNAL,
                DEFAULT_MAX_SIGNAL,
            )
            for key, value
            in data.get(
                "target_values",
                {},
            ).items()
        }

        for raw_record in data.get(
            "records",
            [],
        ):
            raw_event = raw_record.get(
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
                disposition = LearningDisposition(
                    raw_record.get(
                        "disposition",
                        LearningDisposition.DEFER.value,
                    )
                )
            except ValueError:
                disposition = (
                    LearningDisposition.DEFER
                )

            try:
                status = LearningStatus(
                    raw_record.get(
                        "status",
                        LearningStatus.DEFERRED.value,
                    )
                )
            except ValueError:
                status = LearningStatus.DEFERRED

            coordinator._records.append(
                LearningRecord(
                    event=event,
                    disposition=disposition,
                    status=status,
                    applied_weight=_clamp(
                        raw_record.get(
                            "applied_weight",
                            0.0,
                        ),
                        DEFAULT_MIN_SIGNAL,
                        DEFAULT_MAX_SIGNAL,
                    ),
                    reason=str(
                        raw_record.get(
                            "reason",
                            "",
                        )
                    ),
                    created_at=_safe_timestamp(
                        raw_record.get(
                            "created_at",
                            time.time(),
                        )
                    ),
                )
            )

        coordinator._enforce_capacity()

        return coordinator


# ============================================================================
# SECTION 7 — LEARNING INTERFACE
# ============================================================================

class LearningSink:
    """
    Minimal adapter interface for future learning modules.

    Modules 102+ can implement specialized learning systems while
    receiving standardized events from the coordinator.

    The base implementation intentionally performs no learning.
    """

    def receive(
        self,
        event: LearningEvent,
    ) -> None:
        """
        Receive a learning event.

        Subclasses should override this method.
        """
        raise NotImplementedError(
            "LearningSink.receive() must be implemented "
            "by a concrete learning subsystem."
        )


# ============================================================================
# SECTION 8 — SIMPLE ADAPTER
# ============================================================================

class CoordinatorLearningSink(LearningSink):
    """
    Adapter that routes LearningEvents into a LearningCoordinator.
    """

    def __init__(
        self,
        coordinator: LearningCoordinator,
    ) -> None:
        self.coordinator = coordinator

    def receive(
        self,
        event: LearningEvent,
    ) -> None:
        self.coordinator.submit(event)


# ============================================================================
# SECTION 9 — SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-free smoke tests for Module 101.
    """
    results: dict[str, bool] = {}

    coordinator = LearningCoordinator(
        max_events=4,
        learning_rate=0.10,
    )

    results["creation"] = (
        coordinator.statistics()["total"] == 0
    )

    record = coordinator.submit_signal(
        source="prediction",
        signal_type=LearningSignalType.PREDICTION_ERROR,
        signal=-0.8,
        confidence=0.9,
        target="rain_prediction",
    )

    results["event_acceptance"] = (
        record.status
        == LearningStatus.ACCEPTED
    )

    results["target_update"] = (
        coordinator.target_value(
            "rain_prediction"
        ) < 0.0
    )

    low_confidence = coordinator.submit_signal(
        source="uncertain_source",
        signal_type=LearningSignalType.FEEDBACK,
        signal=0.8,
        confidence=0.0,
        target="low_confidence_target",
    )

    results["low_confidence_deferral"] = (
        low_confidence.status
        == LearningStatus.ACCEPTED
    )

    coordinator.submit_signal(
        source="test",
        signal_type=LearningSignalType.EXPERIENCE,
        signal=0.1,
        confidence=1.0,
        target="capacity_test",
    )

    results["statistics"] = (
        coordinator.statistics()["total"] == 3
    )

    serialized = coordinator.to_dict()

    restored = LearningCoordinator.from_dict(
        serialized
    )

    results["round_trip"] = (
        restored.target_value(
            "rain_prediction"
        )
        == coordinator.target_value(
            "rain_prediction"
        )
    )

    sink = CoordinatorLearningSink(
        LearningCoordinator()
    )

    sink.receive(
        LearningEvent(
            source="sink_test",
            signal_type=LearningSignalType.EXPERIENCE,
            signal=0.5,
            confidence=1.0,
        )
    )

    results["sink_adapter"] = (
        sink.coordinator.statistics()["total"] == 1
    )

    return results


# ============================================================================
# SECTION 10 — EXECUTION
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
            "LearningCoordinator self-test failed: "
            + ", ".join(failures)
        )

    print(
        "Vera Bishop Module 101 — "
        "LearningCoordinator self-test passed."
    )
