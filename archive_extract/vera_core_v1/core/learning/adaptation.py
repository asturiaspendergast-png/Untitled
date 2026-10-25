"""
Vera Bishop — core/learning/adaptation.py
=========================================

Module: 105
Version: 0.1.0
Status: Learning Architecture / Adaptive Update Layer

Purpose
-------
Provide a bounded, inspectable mechanism for converting evaluated
experience and reinforcement signals into adaptive state updates.

Architecture
------------
    experience
        |
        v
    evaluation
        |
        v
    reinforcement.py
        |
        v
    adaptation.py              <-- Module 105
        |
        +----> adaptive parameters
        |
        +----> strategy scores
        |
        +----> learning statistics
        |
        v
    future learning / planning systems

This module does NOT:
    * execute actions
    * modify personality
    * rewrite memory directly
    * autonomously change system architecture
    * treat reinforcement as objective truth
    * perform unrestricted self-modification
    * override safety or system constraints

Core principle
--------------
Learning changes bounded parameters, not the identity or architecture
of Vera.

Every adaptation should remain:
    observable
    reversible
    bounded
    attributable
    confidence-aware

The adaptation layer therefore acts as a controlled bridge between
learning signals and future decision systems.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
import math
import time
from typing import Any


# ============================================================================
# SECTION 1 — CONSTANTS
# ============================================================================

DEFAULT_MAX_PARAMETERS = 1024
DEFAULT_MAX_STRATEGIES = 512
DEFAULT_MAX_HISTORY_PER_TARGET = 32

MIN_VALUE = -1.0
MAX_VALUE = 1.0

MIN_CONFIDENCE = 0.0
MAX_CONFIDENCE = 1.0

DEFAULT_VALUE = 0.0
DEFAULT_CONFIDENCE = 0.5
DEFAULT_LEARNING_RATE = 0.10

MIN_LEARNING_RATE = 0.001
MAX_LEARNING_RATE = 1.0

EPSILON = 1e-9


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class AdaptationDirection(str, Enum):
    """
    Direction of an adaptive update.
    """

    INCREASE = "increase"
    DECREASE = "decrease"
    STABLE = "stable"


class AdaptationStatus(str, Enum):
    """
    Current status of an adaptive parameter.
    """

    ACTIVE = "active"
    STABLE = "stable"
    CONSTRAINED = "constrained"
    ARCHIVED = "archived"


class AdaptationSource(str, Enum):
    """
    Source of an adaptive update.
    """

    REINFORCEMENT = "reinforcement"
    PREDICTION_ERROR = "prediction_error"
    OUTCOME = "outcome"
    EXPERIENCE = "experience"
    SIMULATION = "simulation"
    SYSTEM = "system"
    UNKNOWN = "unknown"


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
    Convert a value into a finite timestamp.
    """
    try:
        numeric = float(value)

        if math.isfinite(numeric):
            return numeric

    except (TypeError, ValueError):
        pass

    return time.time()


def _safe_key(value: Any) -> str:
    """
    Normalize an adaptive target key.
    """
    return str(value).strip()


# ============================================================================
# SECTION 4 — ADAPTATION EVENT
# ============================================================================

@dataclass(frozen=True)
class AdaptationEvent:
    """
    Immutable record of one adaptive update.

    target:
        Parameter or strategy being updated.

    delta:
        Requested signed change.

    confidence:
        Confidence in the learning signal.

    source:
        Origin of the update.

    previous_value:
        Value before adaptation.

    resulting_value:
        Value after bounded adaptation.
    """

    target: str
    delta: float

    confidence: float = DEFAULT_CONFIDENCE

    source: AdaptationSource = (
        AdaptationSource.UNKNOWN
    )

    previous_value: float = DEFAULT_VALUE
    resulting_value: float = DEFAULT_VALUE

    timestamp: float = field(
        default_factory=time.time
    )

    observation_id: str | None = None

    context: dict[str, Any] = field(
        default_factory=dict
    )

    def __post_init__(self) -> None:
        object.__setattr__(
            self,
            "target",
            _safe_key(self.target),
        )

        object.__setattr__(
            self,
            "delta",
            _clamp(
                self.delta,
                MIN_VALUE,
                MAX_VALUE,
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
            "previous_value",
            _clamp(
                self.previous_value,
                MIN_VALUE,
                MAX_VALUE,
            ),
        )

        object.__setattr__(
            self,
            "resulting_value",
            _clamp(
                self.resulting_value,
                MIN_VALUE,
                MAX_VALUE,
            ),
        )

        object.__setattr__(
            self,
            "timestamp",
            _safe_timestamp(
                self.timestamp
            ),
        )

        object.__setattr__(
            self,
            "context",
            dict(self.context),
        )

    @property
    def direction(self) -> AdaptationDirection:
        """
        Determine update direction.
        """
        if self.delta > EPSILON:
            return AdaptationDirection.INCREASE

        if self.delta < -EPSILON:
            return AdaptationDirection.DECREASE

        return AdaptationDirection.STABLE

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the event.
        """
        return {
            "target": self.target,
            "delta": self.delta,
            "confidence": self.confidence,
            "source": self.source.value,
            "previous_value": self.previous_value,
            "resulting_value": self.resulting_value,
            "direction": self.direction.value,
            "timestamp": self.timestamp,
            "observation_id": self.observation_id,
            "context": dict(self.context),
        }


# ============================================================================
# SECTION 5 — ADAPTIVE PARAMETER
# ============================================================================

@dataclass
class AdaptiveParameter:
    """
    Bounded adaptive value.

    value:
        Current learned value.

    confidence:
        Confidence in the current learned estimate.

    stability:
        Consistency of recent updates.

    update_count:
        Number of accepted updates.

    min_value / max_value:
        Explicit safety bounds.

    The parameter is intentionally generic so it can represent:

        strategy preference
        heuristic weight
        prediction adjustment
        planning bias
        confidence calibration
        resource allocation weight

    It must not be used to silently rewrite personality or system policy.
    """

    name: str

    value: float = DEFAULT_VALUE

    confidence: float = DEFAULT_CONFIDENCE

    stability: float = 0.0

    update_count: int = 0

    min_value: float = MIN_VALUE
    max_value: float = MAX_VALUE

    status: AdaptationStatus = (
        AdaptationStatus.STABLE
    )

    created_at: float = field(
        default_factory=time.time
    )

    updated_at: float = field(
        default_factory=time.time
    )

    def __post_init__(self) -> None:
        self.name = _safe_key(
            self.name
        )

        if self.min_value > self.max_value:
            raise ValueError(
                "min_value cannot exceed max_value"
            )

        self.value = _clamp(
            self.value,
            self.min_value,
            self.max_value,
        )

        self.confidence = _clamp(
            self.confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.stability = _clamp(
            self.stability,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.update_count = max(
            0,
            int(self.update_count),
        )

        self.created_at = _safe_timestamp(
            self.created_at
        )

        self.updated_at = _safe_timestamp(
            self.updated_at
        )

    def apply(
        self,
        delta: float,
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        learning_rate: float = DEFAULT_LEARNING_RATE,
    ) -> tuple[float, float]:
        """
        Apply a bounded adaptive update.

        Returns:
            (previous_value, resulting_value)
        """
        rate = _clamp(
            learning_rate,
            MIN_LEARNING_RATE,
            MAX_LEARNING_RATE,
        )

        signal_confidence = _clamp(
            confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        previous = self.value

        effective_delta = (
            float(delta)
            * signal_confidence
            * rate
        )

        resulting = _clamp(
            previous + effective_delta,
            self.min_value,
            self.max_value,
        )

        actual_delta = resulting - previous

        self.value = resulting

        self.confidence = _clamp(
            self.confidence
            + (
                signal_confidence
                - self.confidence
            ) * rate,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.update_count += 1

        if self.update_count == 1:
            self.stability = 1.0
        else:
            agreement = (
                1.0
                - abs(
                    actual_delta
                    - effective_delta
                )
                / max(
                    abs(effective_delta),
                    EPSILON,
                )
            )

            agreement = _clamp(
                agreement,
                MIN_CONFIDENCE,
                MAX_CONFIDENCE,
            )

            self.stability = _clamp(
                self.stability * 0.90
                + agreement * 0.10,
                MIN_CONFIDENCE,
                MAX_CONFIDENCE,
            )

        self.updated_at = time.time()

        if (
            abs(self.value - self.min_value)
            <= EPSILON
            or abs(self.value - self.max_value)
            <= EPSILON
        ):
            self.status = (
                AdaptationStatus.CONSTRAINED
            )
        elif abs(actual_delta) <= EPSILON:
            self.status = (
                AdaptationStatus.STABLE
            )
        else:
            self.status = (
                AdaptationStatus.ACTIVE
            )

        return previous, resulting

    def reset(
        self,
        value: float = DEFAULT_VALUE,
    ) -> None:
        """
        Explicitly reset the parameter.

        Resetting is an administrative operation, not a learned update.
        """
        self.value = _clamp(
            value,
            self.min_value,
            self.max_value,
        )

        self.confidence = DEFAULT_CONFIDENCE
        self.stability = 0.0
        self.status = AdaptationStatus.STABLE
        self.updated_at = time.time()

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the parameter.
        """
        return {
            "name": self.name,
            "value": self.value,
            "confidence": self.confidence,
            "stability": self.stability,
            "update_count": self.update_count,
            "min_value": self.min_value,
            "max_value": self.max_value,
            "status": self.status.value,
            "created_at": self.created_at,
            "updated_at": self.updated_at,
        }


# ============================================================================
# SECTION 6 — ADAPTATION ENGINE
# ============================================================================

class AdaptationEngine:
    """
    Bounded adaptive learning manager.

    Responsibilities
    ----------------
    * register adaptive parameters
    * apply reinforcement-derived updates
    * maintain bounded update history
    * expose parameter state
    * detect conflicting adaptation
    * reset individual parameters
    * serialize adaptive state

    Non-responsibilities
    --------------------
    * action selection
    * action execution
    * memory persistence
    * personality modification
    * architecture modification
    * safety-policy modification
    """

    def __init__(
        self,
        *,
        max_parameters: int = DEFAULT_MAX_PARAMETERS,
        max_strategies: int = DEFAULT_MAX_STRATEGIES,
        max_history_per_target: int = (
            DEFAULT_MAX_HISTORY_PER_TARGET
        ),
        learning_rate: float = DEFAULT_LEARNING_RATE,
    ) -> None:
        if max_parameters < 1:
            raise ValueError(
                "max_parameters must be >= 1"
            )

        if max_strategies < 1:
            raise ValueError(
                "max_strategies must be >= 1"
            )

        if max_history_per_target < 1:
            raise ValueError(
                "max_history_per_target must be >= 1"
            )

        self.max_parameters = int(
            max_parameters
        )

        self.max_strategies = int(
            max_strategies
        )

        self.max_history_per_target = int(
            max_history_per_target
        )

        self.learning_rate = _clamp(
            learning_rate,
            MIN_LEARNING_RATE,
            MAX_LEARNING_RATE,
        )

        self._parameters: dict[
            str,
            AdaptiveParameter,
        ] = {}

        self._history: dict[
            str,
            list[AdaptationEvent],
        ] = {}

    # ------------------------------------------------------------------------
    # Parameter registration
    # ------------------------------------------------------------------------

    def register(
        self,
        name: str,
        *,
        initial_value: float = DEFAULT_VALUE,
        confidence: float = DEFAULT_CONFIDENCE,
        min_value: float = MIN_VALUE,
        max_value: float = MAX_VALUE,
    ) -> AdaptiveParameter:
        """
        Register an adaptive parameter.

        Existing parameters are returned unchanged unless explicit
        administrative reset is requested elsewhere.
        """
        key = _safe_key(name)

        if not key:
            raise ValueError(
                "parameter name cannot be empty"
            )

        existing = self._parameters.get(
            key
        )

        if existing is not None:
            return existing

        if len(self._parameters) >= (
            self.max_parameters
        ):
            self._evict_weakest()

        parameter = AdaptiveParameter(
            name=key,
            value=initial_value,
            confidence=confidence,
            min_value=min_value,
            max_value=max_value,
        )

        self._parameters[
            key
        ] = parameter

        return parameter

    def _evict_weakest(self) -> None:
        """
        Remove the least-established adaptive parameter.
        """
        if not self._parameters:
            return

        weakest_name, _ = min(
            self._parameters.items(),
            key=lambda item: (
                item[1].confidence,
                item[1].update_count,
                item[1].updated_at,
            ),
        )

        del self._parameters[
            weakest_name
        ]

        self._history.pop(
            weakest_name,
            None,
        )

    # ------------------------------------------------------------------------
    # Update
    # ------------------------------------------------------------------------

    def adapt(
        self,
        target: str,
        signal: float,
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        source: AdaptationSource = (
            AdaptationSource.UNKNOWN
        ),
        observation_id: str | None = None,
        context: dict[str, Any] | None = None,
        learning_rate: float | None = None,
    ) -> AdaptationEvent:
        """
        Apply a bounded learning signal to a target.

        The signal is normalized and confidence-weighted before being
        applied to the parameter.
        """
        parameter = self._parameters.get(
            _safe_key(target)
        )

        if parameter is None:
            parameter = self.register(
                target
            )

        rate = (
            self.learning_rate
            if learning_rate is None
            else _clamp(
                learning_rate,
                MIN_LEARNING_RATE,
                MAX_LEARNING_RATE,
            )
        )

        previous, resulting = (
            parameter.apply(
                signal,
                confidence=confidence,
                learning_rate=rate,
            )
        )

        event = AdaptationEvent(
            target=parameter.name,
            delta=_clamp(
                resulting - previous,
                MIN_VALUE,
                MAX_VALUE,
            ),
            confidence=confidence,
            source=source,
            previous_value=previous,
            resulting_value=resulting,
            observation_id=observation_id,
            context=(
                {}
                if context is None
                else context
            ),
        )

        history = self._history.setdefault(
            parameter.name,
            [],
        )

        history.append(
            event
        )

        if len(history) > (
            self.max_history_per_target
        ):
            del history[
                :-self.max_history_per_target
            ]

        return event

    def increase(
        self,
        target: str,
        amount: float = 0.1,
        **kwargs: Any,
    ) -> AdaptationEvent:
        """
        Convenience method for positive adaptation.
        """
        return self.adapt(
            target,
            abs(float(amount)),
            **kwargs,
        )

    def decrease(
        self,
        target: str,
        amount: float = 0.1,
        **kwargs: Any,
    ) -> AdaptationEvent:
        """
        Convenience method for negative adaptation.
        """
        return self.adapt(
            target,
            -abs(float(amount)),
            **kwargs,
        )

    # ------------------------------------------------------------------------
    # Reinforcement bridge
    # ------------------------------------------------------------------------

    def apply_reinforcement(
        self,
        target: str,
        reinforcement_value: float,
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        observation_id: str | None = None,
        context: dict[str, Any] | None = None,
    ) -> AdaptationEvent:
        """
        Convert a reinforcement value into an adaptive update.

        This is deliberately a thin bridge.

        reinforcement.py owns reinforcement aggregation;
        adaptation.py owns bounded parameter adjustment.
        """
        return self.adapt(
            target=target,
            signal=_clamp(
                reinforcement_value,
                MIN_VALUE,
                MAX_VALUE,
            ),
            confidence=confidence,
            source=AdaptationSource.REINFORCEMENT,
            observation_id=observation_id,
            context=context,
        )

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def get(
        self,
        target: str,
    ) -> AdaptiveParameter | None:
        """
        Retrieve one adaptive parameter.
        """
        return self._parameters.get(
            _safe_key(target)
        )

    def history(
        self,
        target: str,
        *,
        limit: int | None = None,
    ) -> list[AdaptationEvent]:
        """
        Return recent adaptation events.
        """
        events = list(
            self._history.get(
                _safe_key(target),
                [],
            )
        )

        events.reverse()

        if limit is not None:
            if limit < 1:
                return []

            events = events[:limit]

        return events

    def all_parameters(
        self,
    ) -> list[AdaptiveParameter]:
        """
        Return parameters ordered by confidence and activity.
        """
        return sorted(
            self._parameters.values(),
            key=lambda parameter: (
                parameter.confidence,
                parameter.update_count,
            ),
            reverse=True,
        )

    # ------------------------------------------------------------------------
    # Analysis
    # ------------------------------------------------------------------------

    def evaluate(
        self,
        target: str,
    ) -> dict[str, Any]:
        """
        Return an inspectable parameter evaluation.
        """
        parameter = self.get(
            target
        )

        if parameter is None:
            return {
                "exists": False,
                "target": _safe_key(target),
                "value": 0.0,
                "confidence": 0.0,
                "stability": 0.0,
            }

        return {
            "exists": True,
            "target": parameter.name,
            "value": parameter.value,
            "confidence": parameter.confidence,
            "stability": parameter.stability,
            "update_count": parameter.update_count,
            "status": parameter.status.value,
            "bounds": {
                "minimum": parameter.min_value,
                "maximum": parameter.max_value,
            },
        }

    def detect_conflict(
        self,
        target: str,
        *,
        minimum_events: int = 2,
    ) -> dict[str, Any]:
        """
        Detect whether recent updates contain opposing directions.
        """
        events = self.history(
            target
        )

        minimum = max(
            1,
            int(minimum_events),
        )

        positive = sum(
            event.delta > EPSILON
            for event in events
        )

        negative = sum(
            event.delta < -EPSILON
            for event in events
        )

        return {
            "target": _safe_key(target),
            "conflict": (
                positive >= minimum
                and negative >= minimum
            ),
            "positive_updates": positive,
            "negative_updates": negative,
            "event_count": len(events),
        }

    # ------------------------------------------------------------------------
    # Maintenance
    # ------------------------------------------------------------------------

    def reset(
        self,
        target: str,
        *,
        value: float = DEFAULT_VALUE,
    ) -> bool:
        """
        Explicitly reset one adaptive parameter.
        """
        parameter = self.get(
            target
        )

        if parameter is None:
            return False

        parameter.reset(
            value
        )

        return True

    def archive(
        self,
        target: str,
    ) -> bool:
        """
        Mark one parameter as archived.
        """
        parameter = self.get(
            target
        )

        if parameter is None:
            return False

        parameter.status = (
            AdaptationStatus.ARCHIVED
        )

        parameter.updated_at = time.time()

        return True

    def remove(
        self,
        target: str,
    ) -> bool:
        """
        Remove one adaptive parameter and its local history.
        """
        key = _safe_key(
            target
        )

        if key not in self._parameters:
            return False

        del self._parameters[
            key
        ]

        self._history.pop(
            key,
            None,
        )

        return True

    def clear(self) -> None:
        """
        Clear all adaptive state.
        """
        self._parameters.clear()
        self._history.clear()

    def statistics(self) -> dict[str, Any]:
        """
        Return engine statistics.
        """
        parameters = list(
            self._parameters.values()
        )

        return {
            "parameter_count": len(
                parameters
            ),
            "capacity": self.max_parameters,
            "capacity_utilization": (
                len(parameters)
                / self.max_parameters
            ),
            "active_parameters": sum(
                parameter.status
                == AdaptationStatus.ACTIVE
                for parameter in parameters
            ),
            "constrained_parameters": sum(
                parameter.status
                == AdaptationStatus.CONSTRAINED
                for parameter in parameters
            ),
            "stable_parameters": sum(
                parameter.status
                == AdaptationStatus.STABLE
                for parameter in parameters
            ),
            "total_updates": sum(
                parameter.update_count
                for parameter in parameters
            ),
        }

    # ------------------------------------------------------------------------
    # Persistence
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize adaptive state.
        """
        return {
            "max_parameters": (
                self.max_parameters
            ),
            "max_strategies": (
                self.max_strategies
            ),
            "max_history_per_target": (
                self.max_history_per_target
            ),
            "learning_rate": (
                self.learning_rate
            ),
            "parameters": [
                parameter.to_dict()
                for parameter in self._parameters.values()
            ],
            "history": {
                target: [
                    event.to_dict()
                    for event in events
                ]
                for target, events
                in self._history.items()
            },
        }

    @classmethod
    def from_dict(
        cls,
        data: dict[str, Any],
    ) -> "AdaptationEngine":
        """
        Restore adaptive state from serialized data.
        """
        engine = cls(
            max_parameters=data.get(
                "max_parameters",
                DEFAULT_MAX_PARAMETERS,
            ),
            max_strategies=data.get(
                "max_strategies",
                DEFAULT_MAX_STRATEGIES,
            ),
            max_history_per_target=data.get(
                "max_history_per_target",
                DEFAULT_MAX_HISTORY_PER_TARGET,
            ),
            learning_rate=data.get(
                "learning_rate",
                DEFAULT_LEARNING_RATE,
            ),
        )

        for raw_parameter in data.get(
            "parameters",
            [],
        ):
            try:
                status = AdaptationStatus(
                    raw_parameter.get(
                        "status",
                        AdaptationStatus.STABLE.value,
                    )
                )
            except ValueError:
                status = AdaptationStatus.STABLE

            parameter = AdaptiveParameter(
                name=raw_parameter.get(
                    "name",
                    "",
                ),
                value=raw_parameter.get(
                    "value",
                    DEFAULT_VALUE,
                ),
                confidence=raw_parameter.get(
                    "confidence",
                    DEFAULT_CONFIDENCE,
                ),
                stability=raw_parameter.get(
                    "stability",
                    0.0,
                ),
                update_count=raw_parameter.get(
                    "update_count",
                    0,
                ),
                min_value=raw_parameter.get(
                    "min_value",
                    MIN_VALUE,
                ),
                max_value=raw_parameter.get(
                    "max_value",
                    MAX_VALUE,
                ),
                status=status,
                created_at=raw_parameter.get(
                    "created_at",
                    time.time(),
                ),
                updated_at=raw_parameter.get(
                    "updated_at",
                    time.time(),
                ),
            )

            engine._parameters[
                parameter.name
            ] = parameter

        for target, raw_events in (
            data.get(
                "history",
                {},
            ).items()
        ):
            events: list[
                AdaptationEvent
            ] = []

            for raw_event in raw_events:
                try:
                    source = AdaptationSource(
                        raw_event.get(
                            "source",
                            AdaptationSource.UNKNOWN.value,
                        )
                    )
                except ValueError:
                    source = AdaptationSource.UNKNOWN

                event = AdaptationEvent(
                    target=raw_event.get(
                        "target",
                        target,
                    ),
                    delta=raw_event.get(
                        "delta",
                        0.0,
                    ),
                    confidence=raw_event.get(
                        "confidence",
                        DEFAULT_CONFIDENCE,
                    ),
                    source=source,
                    previous_value=raw_event.get(
                        "previous_value",
                        DEFAULT_VALUE,
                    ),
                    resulting_value=raw_event.get(
                        "resulting_value",
                        DEFAULT_VALUE,
                    ),
                    timestamp=raw_event.get(
                        "timestamp",
                        time.time(),
                    ),
                    observation_id=raw_event.get(
                        "observation_id"
                    ),
                    context=raw_event.get(
                        "context",
                        {},
                    ),
                )

                events.append(
                    event
                )

            engine._history[
                _safe_key(target)
            ] = events[
                -engine.max_history_per_target:
            ]

        return engine


# ============================================================================
# SECTION 7 — READ-ONLY ADAPTATION VIEW
# ============================================================================

class AdaptationView:
    """
    Read-oriented interface for downstream cognitive modules.

    This layer intentionally exposes values without granting downstream
    systems direct ownership of the adaptation engine.
    """

    def __init__(
        self,
        engine: AdaptationEngine,
    ) -> None:
        self.engine = engine

    def value(
        self,
        target: str,
    ) -> float:
        """
        Return current bounded adaptive value.
        """
        parameter = self.engine.get(
            target
        )

        if parameter is None:
            return DEFAULT_VALUE

        return parameter.value

    def confidence(
        self,
        target: str,
    ) -> float:
        """
        Return current confidence.
        """
        parameter = self.engine.get(
            target
        )

        if parameter is None:
            return 0.0

        return parameter.confidence

    def stability(
        self,
        target: str,
    ) -> float:
        """
        Return current stability.
        """
        parameter = self.engine.get(
            target
        )

        if parameter is None:
            return 0.0

        return parameter.stability

    def summary(
        self,
        target: str,
    ) -> dict[str, Any]:
        """
        Return compact downstream state.
        """
        return self.engine.evaluate(
            target
        )


# ============================================================================
# SECTION 8 — SELF TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-free smoke tests for Module 105.
    """
    results: dict[str, bool] = {}

    engine = AdaptationEngine(
        max_parameters=16,
        max_history_per_target=8,
        learning_rate=0.20,
    )

    parameter = engine.register(
        "strategy.test",
        initial_value=0.0,
        confidence=0.5,
        min_value=-1.0,
        max_value=1.0,
    )

    results["registration"] = (
        parameter.name
        == "strategy.test"
    )

    event = engine.adapt(
        "strategy.test",
        0.8,
        confidence=1.0,
        source=AdaptationSource.OUTCOME,
        observation_id="obs-001",
    )

    results["adaptation_event"] = (
        event.target
        == "strategy.test"
        and event.direction
        == AdaptationDirection.INCREASE
    )

    updated = engine.get(
        "strategy.test"
    )

    results["parameter_updated"] = (
        updated is not None
        and updated.value > 0.0
    )

    results["bounded_parameter"] = (
        updated is not None
        and -1.0
        <= updated.value
        <= 1.0
    )

    engine.decrease(
        "strategy.test",
        amount=0.5,
        confidence=1.0,
        source=AdaptationSource.REINFORCEMENT,
    )

    conflict = engine.detect_conflict(
        "strategy.test"
    )

    results["conflict_detection"] = (
        conflict["conflict"] is True
    )

    view = AdaptationView(
        engine
    )

    results["read_view"] = (
        -1.0
        <= view.value(
            "strategy.test"
        )
        <= 1.0
        and 0.0
        <= view.confidence(
            "strategy.test"
        )
        <= 1.0
    )

    results["statistics"] = (
        engine.statistics()[
            "total_updates"
        ]
        == 2
    )

    serialized = engine.to_dict()

    restored = AdaptationEngine.from_dict(
        serialized
    )

    restored_parameter = restored.get(
        "strategy.test"
    )

    results["round_trip"] = (
        restored_parameter is not None
        and restored_parameter.value
        == updated.value
        - 0.5 * 1.0 * 0.20
    )

    results["reset"] = (
        restored.reset(
            "strategy.test",
            value=0.0,
        )
        is True
        and restored.get(
            "strategy.test"
        ).value
        == 0.0
    )

    return results


# ============================================================================
# SECTION 9 — EXECUTION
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
            "AdaptationEngine self-test failed: "
            + ", ".join(failures)
        )

    print(
        "Vera Bishop Module 105 — "
        "AdaptationEngine self-test passed."
    )
