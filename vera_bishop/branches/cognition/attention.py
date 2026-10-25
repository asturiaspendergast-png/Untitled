"""Cognition — attention.

Attention is a bounded resource, not a filter that passes everything at a
lower volume (Law L5). What is not selected here is not forgotten — it still
went into the codex — but it does not reach the executive, so it cannot cause
an action.
"""
from __future__ import annotations

from typing import Iterable

from ...bark.contracts import Percept

#: Labels that get extra pull when she is already alarmed.
THREAT_MARKERS = (
    "sharp", "edge", "fire", "smoke", "growl", "shout", "scream", "crash",
    "cold", "dark", "fall", "hit", "break", "alarm", "danger",
)


class Attention:
    def __init__(
        self,
        *,
        capacity: int = 6,
        threat_gain: float = 1.6,
        novelty_gain: float = 1.35,
        floor: float = 0.12,
    ) -> None:
        self.capacity = capacity
        self.threat_gain = threat_gain
        self.novelty_gain = novelty_gain
        self.floor = floor
        self.last_rejected: list[str] = []

    def _gain(self, percept: Percept, affect: dict[str, float]) -> float:
        gain = 1.0
        anxious = affect.get("threat", 0.0)
        curious = affect.get("curiosity", 0.5)
        if any(marker in percept.label.lower() for marker in THREAT_MARKERS):
            gain *= 1.0 + (self.threat_gain - 1.0) * anxious
        gain *= 1.0 + (self.novelty_gain - 1.0) * percept.novelty * curious
        if affect.get("energy", 1.0) < 0.25:
            gain *= 0.7
        return gain

    def select(self, percepts: Iterable[Percept], affect: dict[str, float] | None = None) -> list[Percept]:
        affect = affect or {}
        scored = []
        for percept in percepts:
            score = percept.salience * self._gain(percept, affect)
            if score >= self.floor:
                scored.append((score, percept))
        scored.sort(key=lambda pair: pair[0], reverse=True)
        chosen = [p for _, p in scored[: self.capacity]]
        self.last_rejected = [p.label for _, p in scored[self.capacity:]]
        return chosen
