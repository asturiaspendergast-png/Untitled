"""Bark — the shared contracts of the Vera tree.

Bark is the protective boundary between the tree and the world: every value
that crosses from one branch to another is one of these types. Nothing in a
branch is allowed to invent its own payload shape.
"""
from __future__ import annotations

import time
import uuid
from dataclasses import dataclass, field, asdict
from enum import Enum
from typing import Any


class SenseName(str, Enum):
    """The Big Five. Sight, hearing, touch, scent, taste."""

    SIGHT = "sight"
    HEARING = "hearing"
    TOUCH = "touch"
    SCENT = "scent"
    TASTE = "taste"


class Phase(str, Enum):
    """The four phases every sense organ runs, in this order.

    Organs may repeat or skip a phase, but they may never reorder it. The
    order is what makes the five modalities comparable in the fusion stage.
    """

    TRANSDUCE = "transduce"
    NORMALIZE = "normalize"
    ATTEND = "attend"
    ENCODE = "encode"


class ActionType(str, Enum):
    MOVE = "move"
    LOOK = "look"
    TOUCH = "touch"
    SPEAK = "speak"
    REST = "rest"
    EXPLORE = "explore"
    CONSUME = "consume"


class IntentStatus(str, Enum):
    PROPOSED = "proposed"
    ACCEPTED = "accepted"
    REJECTED = "rejected"
    EXECUTED = "executed"
    FAILED = "failed"


@dataclass(frozen=True)
class Percept:
    """One encoded unit of experience, produced by exactly one sense organ."""

    sense: SenseName
    label: str
    features: dict[str, float] = field(default_factory=dict)
    salience: float = 0.0
    confidence: float = 0.5
    novelty: float = 0.0
    spatial: tuple[float, float] | None = None
    phase_trace: tuple[str, ...] = ()
    timestamp: float = field(default_factory=time.time)
    percept_id: str = field(default_factory=lambda: uuid.uuid4().hex[:12])

    def clamped(self) -> "Percept":
        """Return a copy with every bounded field forced into range."""
        return Percept(
            sense=self.sense,
            label=self.label,
            features={k: min(1.0, max(0.0, float(v))) for k, v in self.features.items()},
            salience=min(1.0, max(0.0, self.salience)),
            confidence=min(1.0, max(0.0, self.confidence)),
            novelty=min(1.0, max(0.0, self.novelty)),
            spatial=self.spatial,
            phase_trace=self.phase_trace,
            timestamp=self.timestamp,
            percept_id=self.percept_id,
        )

    def to_dict(self) -> dict[str, Any]:
        data = asdict(self)
        data["sense"] = self.sense.value
        data["phase_trace"] = list(self.phase_trace)
        return data


@dataclass
class PerceptSet:
    """Everything Vera perceives in one tick, plus the fusion result."""

    percepts: list[Percept] = field(default_factory=list)
    tick: int = 0
    skipped: dict[str, str] = field(default_factory=dict)

    def by_sense(self, sense: SenseName) -> list[Percept]:
        return [p for p in self.percepts if p.sense is sense]

    @property
    def dominant(self) -> Percept | None:
        return max(self.percepts, key=lambda p: p.salience) if self.percepts else None

    @property
    def total_salience(self) -> float:
        return sum(p.salience for p in self.percepts)

    def top(self, n: int = 5) -> list[Percept]:
        return sorted(self.percepts, key=lambda p: p.salience, reverse=True)[:n]

    def labels(self) -> list[str]:
        return [p.label for p in self.percepts]


@dataclass
class Intent:
    """A proposed action. Nothing acts until the executive accepts an intent."""

    action: ActionType
    target: str = ""
    parameters: dict[str, Any] = field(default_factory=dict)
    reason: str = ""
    confidence: float = 0.5
    status: IntentStatus = IntentStatus.PROPOSED
    intent_id: str = field(default_factory=lambda: uuid.uuid4().hex[:12])

    def accept(self, confidence: float | None = None) -> "Intent":
        self.status = IntentStatus.ACCEPTED
        if confidence is not None:
            self.confidence = min(1.0, max(0.0, confidence))
        return self

    def to_dict(self) -> dict[str, Any]:
        return {
            "intent_id": self.intent_id,
            "action": self.action.value,
            "target": self.target,
            "parameters": self.parameters,
            "reason": self.reason,
            "confidence": self.confidence,
            "status": self.status.value,
        }


@dataclass
class ActionResult:
    """What actually happened when an intent reached an effector."""

    intent_id: str
    ok: bool
    detail: str = ""
    position: tuple[float, float] | None = None
    arrived: bool = False
    elapsed: float = 0.0

    def to_dict(self) -> dict[str, Any]:
        data = asdict(self)
        data["position"] = list(self.position) if self.position else None
        return data


@dataclass
class BodyState:
    """Vera's own body: where the avatar is, and how much capacity she has."""

    x: float = 0.0
    y: float = 0.0
    facing: float = 0.0
    energy: float = 1.0
    arousal: float = 0.3
    pose: str = "idle"

    def distance_to(self, target: tuple[float, float]) -> float:
        return ((self.x - target[0]) ** 2 + (self.y - target[1]) ** 2) ** 0.5

    def to_dict(self) -> dict[str, Any]:
        return {
            "x": round(self.x, 4),
            "y": round(self.y, 4),
            "facing": round(self.facing, 4),
            "energy": round(self.energy, 4),
            "arousal": round(self.arousal, 4),
            "pose": self.pose,
        }


@dataclass
class TickReport:
    """The full record of one perception-action cycle."""

    tick: int
    percepts: PerceptSet
    attention: list[str] = field(default_factory=list)
    intent: Intent | None = None
    result: ActionResult | None = None
    appraisal: dict[str, float] = field(default_factory=dict)
    memory_writes: int = 0
    mobius: dict[str, Any] = field(default_factory=dict)
    body: BodyState | None = None
    notes: list[str] = field(default_factory=list)
    elapsed_ms: float = 0.0

    def summary(self) -> str:
        act = self.intent.action.value if self.intent else "none"
        return (
            f"tick {self.tick:03d} | dominant={self.percepts.dominant.label if self.percepts.dominant else '-'} "
            f"| act={act} | ok={self.result.ok if self.result else '-'} "
            f"| writes={self.memory_writes} | {self.elapsed_ms:.1f}ms"
        )
