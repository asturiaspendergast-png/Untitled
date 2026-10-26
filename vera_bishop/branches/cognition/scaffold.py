"""Cognition — the scaffold's shared tick (modules 070–079, wired).

Modules 070–079 were recovered as separate small files. Importing them is not
the same as using them. This module runs one cheap, deterministic pass over the
whole set once per tick and returns a :class:`ScaffoldFrame`; the trunk loop
publishes that frame on ``TickReport.mobius["scaffold"]`` and in ``state()``.

Division of labour:

* **causal** proposes and counts evidence for a ``subject -> outcome`` link;
* **concepts** co-activates what was attended and spreads one hop;
* **cellular_memory** holds a leaky spatial trace of the attended labels;
* **working_memory** keeps the seven most active labels, on the tick clock;
* **prediction** forecasts her energy one tick ahead;
* **hypotheses** ranks explanations for what happened;
* **metacognition** classifies the leading hypothesis as hold/verify/accept;
* **planning** keeps a two-step intention that advances each tick;
* **reasoning** derives one conclusion from explicit rules;
* **thought_lattice_adapter** reads the residual lattice through one surface.

None of these chooses an action. The executive still does that, and the frame
is telemetry plus advisory state. That is deliberate: an unverified cognitive
module must not silently take the wheel.
"""
from __future__ import annotations

import zlib
from dataclasses import dataclass
from typing import Any, Iterable

from .causal import CausalModel, CausalRelationship, EvidencePolarity
from .cellular_memory import CognitiveCellField
from .concepts import ConceptNetwork
from .hypotheses import Hypothesis, HypothesisSet
from .metacognition import MetaCognition, MetaReview
from .planning import Plan, Planner
from .prediction import Prediction, Predictor
from .reasoning import Inference, Reasoner, default_rules
from .thought_lattice_adapter import ThoughtLatticeAdapter
from .working_memory import BoundedWorkingMemory, WorkingItem


@dataclass(frozen=True)
class ScaffoldFrame:
    tick: int
    dominant: str | None
    concepts: tuple[tuple[str, float], ...]
    field_total: float
    working: tuple[str, ...]
    plan: str | None
    plan_step: str | None
    prediction: dict[str, Any]
    hypothesis: dict[str, Any] | None
    review: dict[str, Any]
    inference: dict[str, Any]
    causal: dict[str, Any] | None
    lattice: tuple[tuple[str, float], ...]

    def to_dict(self) -> dict[str, Any]:
        return {
            "tick": self.tick,
            "dominant": self.dominant,
            "concepts": [list(item) for item in self.concepts],
            "field_total": self.field_total,
            "working": list(self.working),
            "plan": self.plan,
            "plan_step": self.plan_step,
            "prediction": self.prediction,
            "hypothesis": self.hypothesis,
            "review": self.review,
            "inference": self.inference,
            "causal": self.causal,
            "lattice": [list(item) for item in self.lattice],
        }


class ScaffoldCognition:
    """One deterministic pass over the recovered cognition scaffold."""

    def __init__(
        self,
        *,
        lattice: Any = None,
        working_capacity: int = 7,
        field_size: int = 16,
        max_concepts: int = 128,
    ) -> None:
        self.concepts = ConceptNetwork(max_concepts=max_concepts)
        self.field = CognitiveCellField(field_size, field_size)
        self.working = BoundedWorkingMemory(working_capacity)
        self.causal = CausalModel()
        self.predictor = Predictor()
        self.hypotheses = HypothesisSet()
        self.metacognition = MetaCognition()
        self.planner = Planner()
        self.reasoner = Reasoner(default_rules())
        self.lattice = ThoughtLatticeAdapter(lattice)
        self._plan: Plan | None = None
        self._last: ScaffoldFrame | None = None

    # -- helpers --------------------------------------------------------------
    def _slot(self, label: str) -> tuple[int, int]:
        """Stable placement: CRC32, not Python's salted ``hash``."""
        value = zlib.crc32(label.encode("utf-8"))
        return value % self.field.width, (value // self.field.width) % self.field.height

    def _normalise(self, labels: Iterable[str]) -> list[str]:
        seen: list[str] = []
        for label in labels:
            text = str(label).strip()
            if text and text not in seen:
                seen.append(text)
        return seen

    # -- the pass -------------------------------------------------------------
    def observe(
        self,
        tick: int,
        labels: Iterable[str],
        *,
        outcome: str | None = None,
        energy: float = 0.5,
        valence: float = 0.0,
        verdict: Any = None,
        intent: Any = None,
        harm: float = 0.0,
        threat: bool = False,
    ) -> ScaffoldFrame:
        tick = int(tick)
        names = self._normalise(labels)
        dominant = names[0] if names else None

        # Concepts: co-occurrence plus one hop of spreading activation.
        self.concepts.observe(names)
        if dominant:
            self.concepts.activate(dominant, 0.4)
        self.concepts.spread()
        top_concepts = tuple((c.name, c.activation) for c in self.concepts.top(3))

        # Cell field: place what was attended, then diffuse one synchronous step.
        for index, name in enumerate(names):
            x, y = self._slot(name)
            self.field.seed(
                x, y,
                activation=min(0.9, 0.45 + 0.1 * index),
                label=name,
                salience=min(1.0, 1.0 / (index + 1)),
                confidence=0.5,
            )
        self.field.step()

        # Working memory: the seven most active labels, aged on the tick clock.
        for index, name in enumerate(names):
            self.working.note(
                WorkingItem(
                    label=name,
                    salience=1.0 / (index + 1),
                    relevance=0.5,
                    emotional_weight=max(0.0, min(0.2, float(valence) * 0.2)),
                    source="tick",
                    created_at=float(tick),
                ),
                now=tick,
            )
        working_labels = tuple(item.label for item in self.working.top(7, now=tick))

        # Causal evidence: only when the world actually answered an action.
        relationship: CausalRelationship | None = None
        if outcome:
            cause = str(intent.target) if getattr(intent, "target", None) else (dominant or "room")
            relationship = self.causal.observe(
                cause,
                str(outcome),
                polarity=EvidencePolarity.SUPPORTS,
                confidence=0.65 if harm > 0 else 0.5,
                source="tick",
                timestamp=float(tick),
                note=f"harm={harm:.3f}" if harm else "",
            )

        # One-step energy forecast. Observe first so the returned value is the
        # forecast for the *next* tick, not a restatement of this one.
        prediction: Prediction = self.predictor.observe(float(energy))

        # Hypotheses: an event claim, or a presence claim when nothing happened.
        if relationship is not None:
            statement = f"{relationship.cause} -> {relationship.effect}"
        else:
            statement = f"{dominant or 'room'} is present"
        hypothesis = self.hypotheses.add(
            statement,
            confidence=0.55,
            evidence=names[:3],
        )
        hypothesis.support(f"tick:{tick}", weight=0.08)
        leading: Hypothesis | None = self.hypotheses.best()

        review: MetaReview = self.metacognition.review(
            leading.statement if leading else statement,
            leading.confidence if leading else 0.0,
            names,
        )

        # Planning: a short intention, advanced one step per tick.
        if self._plan is None or self._plan.status != "open":
            self._plan = self.planner.build(
                f"attend to {dominant or 'the room'}",
                [f"notice {dominant or 'the room'}", f"understand {dominant or 'the room'}"],
            )
        else:
            self.planner.advance(self._plan)
        plan_goal = self._plan.goal
        plan_step = self._plan.current.name if self._plan.current else None

        # Reasoning: explicit facts, explicit rules, no model call.
        facts: set[str] = set(names)
        facts.add("energy_ok" if float(energy) >= 0.25 else "energy_low")
        if threat:
            facts.add("threat_seen")
        else:
            facts.add("not threat_seen")
        if getattr(getattr(verdict, "status", None), "value", None) == "verified":
            facts.add("verified")
        inference: Inference = self.reasoner.infer(sorted(facts))

        frame = ScaffoldFrame(
            tick=tick,
            dominant=dominant,
            concepts=top_concepts,
            field_total=round(self.field.total_activation, 6),
            working=working_labels,
            plan=plan_goal,
            plan_step=plan_step,
            prediction=prediction.to_dict(),
            hypothesis=leading.to_dict() if leading else None,
            review=review.to_dict(),
            inference=inference.to_dict(),
            causal=relationship.to_dict() if relationship is not None else None,
            lattice=tuple(self.lattice.active(3)),
        )
        self._last = frame
        return frame

    # -- inspection -----------------------------------------------------------
    def status(self) -> dict[str, Any]:
        return {
            "concepts": len(self.concepts),
            "field_cells": len(self.field),
            "field_total": round(self.field.total_activation, 6),
            "working": len(self.working),
            "causal_relationships": len(self.causal.relationships()),
            "hypotheses": len(self.hypotheses),
            "plan": (self._plan.to_dict() if self._plan is not None else None),
            "prediction": self.predictor.predict().to_dict(),
            "last": self._last.to_dict() if self._last is not None else None,
        }

    def reset(self) -> None:
        self.__init__(
            lattice=self.lattice.lattice,
            working_capacity=self.working.capacity,
            field_size=self.field.width,
            max_concepts=self.concepts.max_concepts,
        )
