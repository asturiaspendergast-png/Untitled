"""
Vera Bishop — core/learning/reinforcement.py
============================================

Module: 104
Version: 0.1.0
Status: Learning Architecture / Reinforcement Signal Layer

Purpose
-------
Represent reinforcement signals as explicit, bounded learning events.

A reinforcement signal tells Vera that a previous behavior, prediction,
decision, or internal strategy produced an outcome that should increase,
decrease, or leave unchanged the likelihood of repeating that pattern.

This module provides the signal layer between experience/prediction
evaluation and later learning systems.

Architectural position
----------------------

    perception / interaction / prediction
                    |
                    v
            LearningCoordinator
                    |
                    v
             ExperienceBuffer
                    |
                    v
          Consolidation / Evaluation
                    |
                    v
          ReinforcementSignalEngine   <-- module 104
                    |
          +---------+---------+
          |                   |
          v                   v
      positive             negative
      reinforcement        reinforcement
          |                   |
          +---------+---------+
                    |
                    v
          future learning modules

This module does NOT:

    * execute actions
    * choose behavior
    * modify personality
    * directly modify long-term memory
    * claim that reward equals objective truth
    * perform unrestricted reinforcement learning
    * manipulate a user
    * replace prediction, reasoning, or planning

Core principle
--------------
Reward and punishment are learning signals, not moral judgments.

A positive signal means:

    "This outcome is currently useful according to the supplied
     evaluation."

A negative signal means:

    "This outcome is currently unfavorable according to the supplied
     evaluation."

The signal must remain separate from the interpretation of why the
outcome occurred.

Design goals
------------
1. Explicit reinforcement polarity.
2. Bounded signal magnitude.
3. Confidence tracking.
4. Source provenance.
5. Prediction-error compatibility.
6. Repeated-signal accumulation.
7. Contradiction tolerance.
8. Temporal decay support.
9. Bounded history.
10. Deterministic behavior.
11. Serialization.
12. Explainable learning state.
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

DEFAULT_MAX_SIGNALS = 2048
DEFAULT_MAX_SIGNALS_PER_TARGET = 64

MIN_SIGNAL = -1.0
MAX_SIGNAL = 1.0

MIN_CONFIDENCE = 0.0
MAX_CONFIDENCE = 1.0

DEFAULT_CONFIDENCE = 0.5

DEFAULT_LEARNING_RATE = 0.10
DEFAULT_DECAY_RATE = 0.01

POSITIVE_THRESHOLD = 0.10
NEGATIVE_THRESHOLD = -0.10

EPSILON = 1e-9


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class ReinforcementPolarity(str, Enum):
    """
    General interpretation of a reinforcement signal.
    """

    POSITIVE = "positive"
    NEGATIVE = "negative"
    NEUTRAL = "neutral"


class ReinforcementSource(str, Enum):
    """
    Origin of a reinforcement signal.

    The source describes where the signal came from, not whether the
    signal is objectively correct.
    """

    USER = "user"
    ENVIRONMENT = "environment"
    PREDICTION = "prediction"
    OUTCOME = "outcome"
    INTERNAL = "internal"
    SIMULATION = "simulation"
    SYSTEM = "system"
    UNKNOWN = "unknown"


class ReinforcementStatus(str, Enum):
    """
    Lifecycle state of a reinforcement record.
    """

    ACTIVE = "active"
    DECAYED = "decayed"
    SUPERSEDED = "superseded"
    ARCHIVED = "archived"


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
    Convert arbitrary input into a finite timestamp.
    """
    try:
        numeric = float(value)

        if math.isfinite(numeric):
            return numeric

    except (TypeError, ValueError):
        pass

    return time.time()


def _safe_positive_int(value: Any, default: int = 0) -> int:
    """
    Convert arbitrary input into a non-negative integer.
    """
    try:
        return max(0, int(value))
    except (TypeError, ValueError):
        return default


# ============================================================================
# SECTION 4 — REINFORCEMENT SIGNAL
# ============================================================================

@dataclass(frozen=True)
class ReinforcementSignal:
    """
    One bounded learning signal.

    magnitude:
        Signed strength of the signal.

        +1.0 = strongest positive reinforcement
         0.0 = neutral
        -1.0 = strongest negative reinforcement

    confidence:
        Confidence in the evaluation that produced the signal.

    target:
        The behavior, prediction, strategy, association, or learning
        target to which the signal applies.

    context:
        Optional structured context describing the situation.

    Important:
        A reinforcement signal is not itself a behavior instruction.
    """

    target: str

    magnitude: float

    confidence: float = DEFAULT_CONFIDENCE

    source: ReinforcementSource = (
        ReinforcementSource.UNKNOWN
    )

    context: dict[str, Any] = field(
        default_factory=dict
    )

    observation_id: str | None = None

    timestamp: float = field(
        default_factory=time.time
    )

    def __post_init__(self) -> None:
        object.__setattr__(
            self,
            "target",
            str(self.target),
        )

        object.__setattr__(
            self,
            "magnitude",
            _clamp(
                self.magnitude,
                MIN_SIGNAL,
                MAX_SIGNAL,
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
    def polarity(self) -> ReinforcementPolarity:
        """
        Determine the signal polarity from its magnitude.
        """
        if self.magnitude > POSITIVE_THRESHOLD:
            return ReinforcementPolarity.POSITIVE

        if self.magnitude < NEGATIVE_THRESHOLD:
            return ReinforcementPolarity.NEGATIVE

        return ReinforcementPolarity.NEUTRAL

    @property
    def weighted_value(self) -> float:
        """
        Apply confidence to the signal magnitude.

        This remains bounded to [-1, 1].
        """
        return _clamp(
            self.magnitude * self.confidence,
            MIN_SIGNAL,
            MAX_SIGNAL,
        )

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the signal.
        """
        return {
            "target": self.target,
            "magnitude": self.magnitude,
            "confidence": self.confidence,
            "source": self.source.value,
            "polarity": self.polarity.value,
            "context": dict(self.context),
            "observation_id": self.observation_id,
            "timestamp": self.timestamp,
        }


# ============================================================================
# SECTION 5 — TARGET STATE
# ============================================================================

@dataclass
class ReinforcementState:
    """
    Aggregated reinforcement state for one learning target.

    The state summarizes recent reinforcement without pretending that
    the aggregate is a probability.

    positive_total:
        Accumulated positive weighted signal.

    negative_total:
        Accumulated absolute negative weighted signal.

    net_value:
        Signed aggregate learning signal.

    stability:
        How consistent recent signals have been.
    """

    target: str

    positive_total: float = 0.0
    negative_total: float = 0.0

    net_value: float = 0.0

    confidence: float = DEFAULT_CONFIDENCE

    signal_count: int = 0

    positive_count: int = 0
    negative_count: int = 0
    neutral_count: int = 0

    stability: float = 0.0

    last_signal_at: float = field(
        default_factory=time.time
    )

    updated_at: float = field(
        default_factory=time.time
    )

    status: ReinforcementStatus = (
        ReinforcementStatus.ACTIVE
    )

    def __post_init__(self) -> None:
        self.target = str(self.target)

        self.positive_total = max(
            0.0,
            float(self.positive_total),
        )

        self.negative_total = max(
            0.0,
            float(self.negative_total),
        )

        self.net_value = _clamp(
            self.net_value,
            MIN_SIGNAL,
            MAX_SIGNAL,
        )

        self.confidence = _clamp(
            self.confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.signal_count = max(
            0,
            int(self.signal_count),
        )

        self.positive_count = max(
            0,
            int(self.positive_count),
        )

        self.negative_count = max(
            0,
            int(self.negative_count),
        )

        self.neutral_count = max(
            0,
            int(self.neutral_count),
        )

        self.stability = _clamp(
            self.stability,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.last_signal_at = _safe_timestamp(
            self.last_signal_at
        )

        self.updated_at = _safe_timestamp(
            self.updated_at
        )

    @property
    def polarity(self) -> ReinforcementPolarity:
        """
        Current aggregate reinforcement polarity.
        """
        if self.net_value > POSITIVE_THRESHOLD:
            return ReinforcementPolarity.POSITIVE

        if self.net_value < NEGATIVE_THRESHOLD:
            return ReinforcementPolarity.NEGATIVE

        return ReinforcementPolarity.NEUTRAL

    def apply(
        self,
        signal: ReinforcementSignal,
        *,
        learning_rate: float = DEFAULT_LEARNING_RATE,
    ) -> None:
        """
        Apply a signal to this aggregate state.

        The update is incremental rather than replacing the previous
        state, allowing repeated experience to gradually influence the
        aggregate.
        """
        rate = _clamp(
            learning_rate,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        value = signal.weighted_value

        self.signal_count += 1

        if signal.polarity == ReinforcementPolarity.POSITIVE:
            self.positive_count += 1
            self.positive_total += abs(value)

        elif signal.polarity == ReinforcementPolarity.NEGATIVE:
            self.negative_count += 1
            self.negative_total += abs(value)

        else:
            self.neutral_count += 1

        previous_value = self.net_value

        self.net_value = _clamp(
            previous_value
            + (
                value - previous_value
            ) * rate,
            MIN_SIGNAL,
            MAX_SIGNAL,
        )

        confidence_delta = (
            signal.confidence
            - self.confidence
        ) * rate

        self.confidence = _clamp(
            self.confidence
            + confidence_delta,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self._update_stability(
            value
        )

        self.last_signal_at = (
            signal.timestamp
        )

        self.updated_at = time.time()

        self.status = ReinforcementStatus.ACTIVE

    def _update_stability(
        self,
        value: float,
    ) -> None:
        """
        Update signal consistency.

        Stability rises when a new signal agrees with the existing
        aggregate and falls when it strongly contradicts it.
        """
        if self.signal_count <= 1:
            self.stability = 1.0
            return

        agreement = (
            1.0
            - abs(
                value - self.net_value
            ) / 2.0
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

    def decay(
        self,
        *,
        elapsed_seconds: float,
        decay_rate: float = DEFAULT_DECAY_RATE,
    ) -> float:
        """
        Apply bounded temporal decay.

        Returns the resulting net value.

        Decay moves the state toward neutrality rather than toward
        either positive or negative reinforcement.
        """
        elapsed = max(
            0.0,
            float(elapsed_seconds),
        )

        rate = _clamp(
            decay_rate,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        if elapsed <= 0.0 or rate <= 0.0:
            return self.net_value

        decay_factor = math.exp(
            -rate * elapsed
        )

        self.net_value = _clamp(
            self.net_value
            * decay_factor,
            MIN_SIGNAL,
            MAX_SIGNAL,
        )

        self.positive_total *= decay_factor
        self.negative_total *= decay_factor

        self.updated_at = time.time()

        if abs(self.net_value) <= EPSILON:
            self.status = ReinforcementStatus.DECAYED

        return self.net_value

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize aggregate state.
        """
        return {
            "target": self.target,
            "positive_total": self.positive_total,
            "negative_total": self.negative_total,
            "net_value": self.net_value,
            "confidence": self.confidence,
            "signal_count": self.signal_count,
            "positive_count": self.positive_count,
            "negative_count": self.negative_count,
            "neutral_count": self.neutral_count,
            "stability": self.stability,
            "last_signal_at": self.last_signal_at,
            "updated_at": self.updated_at,
            "status": self.status.value,
        }


# ============================================================================
# SECTION 6 — REINFORCEMENT ENGINE
# ============================================================================

class ReinforcementEngine:
    """
    Bounded reinforcement signal manager.

    Responsibilities
    ----------------
    * receive reinforcement signals
    * maintain bounded signal history
    * aggregate signals by target
    * expose current reinforcement state
    * detect conflicting reinforcement
    * apply optional temporal decay
    * serialize learning state

    Non-responsibilities
    --------------------
    * selecting actions
    * executing actions
    * changing personality
    * directly editing memory
    * deciding objective morality
    * autonomous reward generation
    """

    def __init__(
        self,
        *,
        max_signals: int = DEFAULT_MAX_SIGNALS,
        max_signals_per_target: int = (
            DEFAULT_MAX_SIGNALS_PER_TARGET
        ),
        learning_rate: float = DEFAULT_LEARNING_RATE,
        decay_rate: float = DEFAULT_DECAY_RATE,
    ) -> None:
        if max_signals < 1:
            raise ValueError(
                "max_signals must be >= 1"
            )

        if max_signals_per_target < 1:
            raise ValueError(
                "max_signals_per_target must be >= 1"
            )

        self.max_signals = int(
            max_signals
        )

        self.max_signals_per_target = int(
            max_signals_per_target
        )

        self.learning_rate = _clamp(
            learning_rate,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.decay_rate = _clamp(
            decay_rate,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self._signals: list[
            ReinforcementSignal
        ] = []

        self._target_signals: dict[
            str,
            list[ReinforcementSignal],
        ] = {}

        self._states: dict[
            str,
            ReinforcementState,
        ] = {}

    # ------------------------------------------------------------------------
    # Signal submission
    # ------------------------------------------------------------------------

    def emit(
        self,
        target: str,
        magnitude: float,
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        source: ReinforcementSource = (
            ReinforcementSource.UNKNOWN
        ),
        context: dict[str, Any] | None = None,
        observation_id: str | None = None,
        timestamp: float | None = None,
    ) -> ReinforcementSignal:
        """
        Create and register a reinforcement signal.
        """
        signal = ReinforcementSignal(
            target=target,
            magnitude=magnitude,
            confidence=confidence,
            source=source,
            context=(
                {}
                if context is None
                else context
            ),
            observation_id=observation_id,
            timestamp=(
                time.time()
                if timestamp is None
                else timestamp
            ),
        )

        self.add_signal(
            signal
        )

        return signal

    def add_signal(
        self,
        signal: ReinforcementSignal,
    ) -> None:
        """
        Register an existing signal.
        """
        self._signals.append(
            signal
        )

        target_history = self._target_signals.setdefault(
            signal.target,
            [],
        )

        target_history.append(
            signal
        )

        if len(target_history) > (
            self.max_signals_per_target
        ):
            del target_history[
                :-self.max_signals_per_target
            ]

        state = self._states.get(
            signal.target
        )

        if state is None:
            state = ReinforcementState(
                target=signal.target
            )

            self._states[
                signal.target
            ] = state

        state.apply(
            signal,
            learning_rate=self.learning_rate,
        )

        self._enforce_capacity()

    def _enforce_capacity(self) -> None:
        """
        Keep global signal history bounded.
        """
        if len(self._signals) <= (
            self.max_signals
        ):
            return

        self._signals = self._signals[
            -self.max_signals:
        ]

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def get_state(
        self,
        target: str,
    ) -> ReinforcementState | None:
        """
        Return aggregate reinforcement state for a target.
        """
        return self._states.get(
            str(target)
        )

    def signals_for(
        self,
        target: str,
        *,
        limit: int | None = None,
    ) -> list[ReinforcementSignal]:
        """
        Return recent signals for a target.
        """
        signals = list(
            self._target_signals.get(
                str(target),
                [],
            )
        )

        signals.reverse()

        if limit is not None:
            if limit < 1:
                return []

            signals = signals[:limit]

        return signals

    def all_states(
        self,
    ) -> list[ReinforcementState]:
        """
        Return aggregate states ordered by absolute signal strength.
        """
        return sorted(
            self._states.values(),
            key=lambda state: abs(
                state.net_value
            ),
            reverse=True,
        )

    def all_signals(
        self,
    ) -> list[ReinforcementSignal]:
        """
        Return recent signals.
        """
        return list(
            self._signals
        )

    # ------------------------------------------------------------------------
    # Analysis
    # ------------------------------------------------------------------------

    def evaluate_target(
        self,
        target: str,
    ) -> dict[str, Any]:
        """
        Produce an inspectable reinforcement summary.
        """
        state = self.get_state(
            target
        )

        if state is None:
            return {
                "exists": False,
                "target": str(target),
                "polarity": (
                    ReinforcementPolarity
                    .NEUTRAL
                    .value
                ),
                "net_value": 0.0,
                "confidence": 0.0,
                "signal_count": 0,
            }

        return {
            "exists": True,
            "target": state.target,
            "polarity": state.polarity.value,
            "net_value": state.net_value,
            "confidence": state.confidence,
            "stability": state.stability,
            "signal_count": state.signal_count,
            "positive_count": state.positive_count,
            "negative_count": state.negative_count,
            "neutral_count": state.neutral_count,
            "positive_total": state.positive_total,
            "negative_total": state.negative_total,
            "status": state.status.value,
        }

    def detect_conflict(
        self,
        target: str,
        *,
        minimum_count: int = 1,
    ) -> dict[str, Any]:
        """
        Determine whether a target has received meaningful positive
        and negative reinforcement.
        """
        state = self.get_state(
            target
        )

        if state is None:
            return {
                "conflict": False,
                "positive_count": 0,
                "negative_count": 0,
            }

        minimum = max(
            1,
            int(minimum_count),
        )

        conflict = (
            state.positive_count >= minimum
            and state.negative_count >= minimum
        )

        return {
            "conflict": conflict,
            "target": state.target,
            "positive_count": state.positive_count,
            "negative_count": state.negative_count,
            "net_value": state.net_value,
            "stability": state.stability,
        }

    # ------------------------------------------------------------------------
    # Prediction-error bridge
    # ------------------------------------------------------------------------

    def from_prediction_error(
        self,
        target: str,
        prediction_error: float,
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        source: ReinforcementSource = (
            ReinforcementSource.PREDICTION
        ),
        context: dict[str, Any] | None = None,
        observation_id: str | None = None,
    ) -> ReinforcementSignal:
        """
        Convert a signed prediction error into a reinforcement signal.

        This method deliberately preserves the sign supplied by the
        upstream learning system.

        A positive prediction error does not inherently mean "good"
        and a negative prediction error does not inherently mean "bad".

        The caller must decide what the error means in the learning
        context.

        This method therefore acts as a transport/normalization bridge,
        not an interpretation engine.
        """
        return self.emit(
            target=target,
            magnitude=_clamp(
                prediction_error,
                MIN_SIGNAL,
                MAX_SIGNAL,
            ),
            confidence=confidence,
            source=source,
            context=context,
            observation_id=observation_id,
        )

    # ------------------------------------------------------------------------
    # Decay
    # ------------------------------------------------------------------------

    def decay(
        self,
        *,
        now: float | None = None,
        max_age_seconds: float | None = None,
    ) -> None:
        """
        Apply temporal decay to all target states.

        max_age_seconds optionally limits decay to states older than
        the specified age.
        """
        current = _safe_timestamp(
            now
            if now is not None
            else time.time()
        )

        for state in self._states.values():
            elapsed = max(
                0.0,
                current
                - state.last_signal_at,
            )

            if (
                max_age_seconds is not None
                and elapsed
                < max(0.0, float(max_age_seconds))
            ):
                continue

            state.decay(
                elapsed_seconds=elapsed,
                decay_rate=self.decay_rate,
            )

    # ------------------------------------------------------------------------
    # Maintenance
    # ------------------------------------------------------------------------

    def archive_target(
        self,
        target: str,
    ) -> bool:
        """
        Mark a target's reinforcement state as archived.
        """
        state = self.get_state(
            target
        )

        if state is None:
            return False

        state.status = (
            ReinforcementStatus.ARCHIVED
        )

        state.updated_at = time.time()

        return True

    def clear(
        self,
        *,
        preserve_states: bool = False,
    ) -> None:
        """
        Clear reinforcement history.

        Aggregate states may optionally be preserved.
        """
        self._signals.clear()
        self._target_signals.clear()

        if not preserve_states:
            self._states.clear()

    def statistics(self) -> dict[str, Any]:
        """
        Return engine statistics.
        """
        states = list(
            self._states.values()
        )

        return {
            "signal_count": len(
                self._signals
            ),
            "target_count": len(
                states
            ),
            "capacity": self.max_signals,
            "capacity_utilization": (
                len(self._signals)
                / self.max_signals
            ),
            "positive_targets": sum(
                state.net_value
                > POSITIVE_THRESHOLD
                for state in states
            ),
            "negative_targets": sum(
                state.net_value
                < NEGATIVE_THRESHOLD
                for state in states
            ),
            "neutral_targets": sum(
                abs(state.net_value)
                <= POSITIVE_THRESHOLD
                for state in states
            ),
        }

    # ------------------------------------------------------------------------
    # Persistence
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the reinforcement engine.
        """
        return {
            "max_signals": self.max_signals,
            "max_signals_per_target": (
                self.max_signals_per_target
            ),
            "learning_rate": self.learning_rate,
            "decay_rate": self.decay_rate,
            "signals": [
                signal.to_dict()
                for signal in self._signals
            ],
            "states": [
                state.to_dict()
                for state in self._states.values()
            ],
        }

    @classmethod
    def from_dict(
        cls,
        data: dict[str, Any],
    ) -> "ReinforcementEngine":
        """
        Restore an engine from serialized state.
        """
        engine = cls(
            max_signals=data.get(
                "max_signals",
                DEFAULT_MAX_SIGNALS,
            ),
            max_signals_per_target=data.get(
                "max_signals_per_target",
                DEFAULT_MAX_SIGNALS_PER_TARGET,
            ),
            learning_rate=data.get(
                "learning_rate",
                DEFAULT_LEARNING_RATE,
            ),
            decay_rate=data.get(
                "decay_rate",
                DEFAULT_DECAY_RATE,
            ),
        )

        for raw_signal in data.get(
            "signals",
            [],
        ):
            try:
                source = ReinforcementSource(
                    raw_signal.get(
                        "source",
                        ReinforcementSource.UNKNOWN.value,
                    )
                )
            except ValueError:
                source = ReinforcementSource.UNKNOWN

            signal = ReinforcementSignal(
                target=raw_signal.get(
                    "target",
                    "",
                ),
                magnitude=raw_signal.get(
                    "magnitude",
                    0.0,
                ),
                confidence=raw_signal.get(
                    "confidence",
                    DEFAULT_CONFIDENCE,
                ),
                source=source,
                context=raw_signal.get(
                    "context",
                    {},
                ),
                observation_id=raw_signal.get(
                    "observation_id"
                ),
                timestamp=raw_signal.get(
                    "timestamp",
                    time.time(),
                ),
            )

            engine._signals.append(
                signal
            )

            target_history = (
                engine._target_signals
                .setdefault(
                    signal.target,
                    [],
                )
            )

            target_history.append(
                signal
            )

        for raw_state in data.get(
            "states",
            [],
        ):
            try:
                status = ReinforcementStatus(
                    raw_state.get(
                        "status",
                        ReinforcementStatus.ACTIVE.value,
                    )
                )
            except ValueError:
                status = ReinforcementStatus.ACTIVE

            state = ReinforcementState(
                target=raw_state.get(
                    "target",
                    "",
                ),
                positive_total=raw_state.get(
                    "positive_total",
                    0.0,
                ),
                negative_total=raw_state.get(
                    "negative_total",
                    0.0,
                ),
                net_value=raw_state.get(
                    "net_value",
                    0.0,
                ),
                confidence=raw_state.get(
                    "confidence",
                    DEFAULT_CONFIDENCE,
                ),
                signal_count=raw_state.get(
                    "signal_count",
                    0,
                ),
                positive_count=raw_state.get(
                    "positive_count",
                    0,
                ),
                negative_count=raw_state.get(
                    "negative_count",
                    0,
                ),
                neutral_count=raw_state.get(
                    "neutral_count",
                    0,
                ),
                stability=raw_state.get(
                    "stability",
                    0.0,
                ),
                last_signal_at=raw_state.get(
                    "last_signal_at",
                    time.time(),
                ),
                updated_at=raw_state.get(
                    "updated_at",
                    time.time(),
                ),
                status=status,
            )

            engine._states[
                state.target
            ] = state

        engine._enforce_capacity()

        for target, signals in (
            engine._target_signals.items()
        ):
            if len(signals) > (
                engine.max_signals_per_target
            ):
                engine._target_signals[
                    target
                ] = signals[
                    -engine.max_signals_per_target:
                ]

        return engine


# ============================================================================
# SECTION 7 — REINFORCEMENT POLICY VIEW
# ============================================================================

class ReinforcementPolicyView:
    """
    Read-only interpretation layer for downstream learning modules.

    This class does not choose an action.

    It converts aggregate reinforcement state into bounded descriptive
    information that later modules can use when updating models.
    """

    def __init__(
        self,
        engine: ReinforcementEngine,
    ) -> None:
        self.engine = engine

    def preference_signal(
        self,
        target: str,
    ) -> float:
        """
        Return the current bounded reinforcement value.

        This is a learning signal, not a behavioral command.
        """
        state = self.engine.get_state(
            target
        )

        if state is None:
            return 0.0

        return state.net_value

    def confidence(
        self,
        target: str,
    ) -> float:
        """
        Return confidence in the aggregate reinforcement state.
        """
        state = self.engine.get_state(
            target
        )

        if state is None:
            return 0.0

        return state.confidence

    def stability(
        self,
        target: str,
    ) -> float:
        """
        Return consistency of recent reinforcement.
        """
        state = self.engine.get_state(
            target
        )

        if state is None:
            return 0.0

        return state.stability

    def summary(
        self,
        target: str,
    ) -> dict[str, Any]:
        """
        Return a compact downstream learning view.
        """
        state = self.engine.get_state(
            target
        )

        if state is None:
            return {
                "target": str(target),
                "signal": 0.0,
                "confidence": 0.0,
                "stability": 0.0,
                "polarity": (
                    ReinforcementPolarity
                    .NEUTRAL
                    .value
                ),
            }

        return {
            "target": state.target,
            "signal": state.net_value,
            "confidence": state.confidence,
            "stability": state.stability,
            "polarity": state.polarity.value,
        }


# ============================================================================
# SECTION 8 — SELF TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-free smoke tests for Module 104.
    """
    results: dict[str, bool] = {}

    engine = ReinforcementEngine(
        max_signals=16,
        max_signals_per_target=4,
        learning_rate=0.20,
        decay_rate=0.01,
    )

    signal = engine.emit(
        target="test_strategy",
        magnitude=0.8,
        confidence=0.9,
        source=ReinforcementSource.OUTCOME,
        context={
            "test": True,
        },
        observation_id="obs-001",
    )

    results["signal_creation"] = (
        signal.target
        == "test_strategy"
        and signal.polarity
        == ReinforcementPolarity.POSITIVE
    )

    results["bounded_signal"] = (
        -1.0
        <= signal.magnitude
        <= 1.0
    )

    state = engine.get_state(
        "test_strategy"
    )

    results["state_created"] = (
        state is not None
    )

    if state is not None:
        results["positive_learning"] = (
            state.net_value > 0.0
            and state.positive_count == 1
        )

        results["confidence_bounded"] = (
            0.0
            <= state.confidence
            <= 1.0
        )

    else:
        results["positive_learning"] = False
        results["confidence_bounded"] = False

    engine.emit(
        target="test_strategy",
        magnitude=-0.9,
        confidence=1.0,
        source=ReinforcementSource.OUTCOME,
        observation_id="obs-002",
    )

    conflict = engine.detect_conflict(
        "test_strategy"
    )

    results["conflict_detection"] = (
        conflict["conflict"] is True
    )

    policy = ReinforcementPolicyView(
        engine
    )

    results["policy_view"] = (
        -1.0
        <= policy.preference_signal(
            "test_strategy"
        )
        <= 1.0
    )

    results["statistics"] = (
        engine.statistics()[
            "signal_count"
        ] == 2
    )

    serialized = engine.to_dict()

    restored = ReinforcementEngine.from_dict(
        serialized
    )

    restored_state = restored.get_state(
        "test_strategy"
    )

    results["round_trip"] = (
        restored_state is not None
        and restored_state.signal_count
        == state.signal_count + 1
        if state is not None
        else False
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
            "ReinforcementEngine self-test failed: "
            + ", ".join(failures)
        )

    print(
        "Vera Bishop Module 104 — "
        "ReinforcementEngine self-test passed."
    )
