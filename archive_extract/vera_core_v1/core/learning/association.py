"""
Vera Bishop — core/learning/association.py
==========================================

Module: 106
Version: 0.1.0
Status: Learning Architecture / Association Learning

Purpose
-------
Maintain bounded, inspectable associations learned from repeated
co-occurrence, contextual similarity, and experience.

Architecture
------------

    perception / experience
            |
            v
    experience evaluation
            |
            v
    pattern extraction
            |
            v
    association.py                 <-- Module 106
            |
            +----> association strength
            |
            +----> confidence
            |
            +----> contextual links
            |
            v
    concepts / reasoning / prediction / planning

Association learning is distinct from causal learning.

Example:

    rain <-> umbrella

may become strongly associated because they repeatedly occur together.

That does NOT mean:

    rain causes umbrella

Causal direction belongs to causal.py.

This module therefore represents associative relationships without
claiming causation.

Architectural boundaries
------------------------
This module does NOT:

    * establish causality
    * replace the Thought Lattice
    * directly modify memory persistence
    * execute actions
    * control hardware
    * modify personality
    * rewrite system architecture
    * treat correlation as causation
    * perform unrestricted self-modification

Design goals
------------
1. Explicit associations.
2. Directional and bidirectional support.
3. Context-aware association strength.
4. Confidence tracking.
5. Bounded storage.
6. Decay support.
7. Evidence provenance.
8. Contradiction tolerance.
9. Deterministic behavior where practical.
10. Serialization for future persistence.
11. Compatibility with concepts, prediction, reasoning,
    and planning layers.

Important distinction
---------------------
Association answers:

    "What tends to occur or appear together?"

Causal reasoning answers:

    "What may produce or influence what?"

The two systems may exchange evidence, but they must remain
architecturally separate.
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

DEFAULT_MAX_ASSOCIATIONS = 4096
DEFAULT_MAX_EVIDENCE = 32

DEFAULT_STRENGTH = 0.0
DEFAULT_CONFIDENCE = 0.5

MIN_VALUE = 0.0
MAX_VALUE = 1.0

MIN_SIGNED_VALUE = -1.0
MAX_SIGNED_VALUE = 1.0

DEFAULT_LEARNING_RATE = 0.10
MIN_LEARNING_RATE = 0.001
MAX_LEARNING_RATE = 1.0

DEFAULT_DECAY_RATE = 0.01

EPSILON = 1e-9


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class AssociationType(str, Enum):
    """
    Broad semantic type of an association.
    """

    CO_OCCURRENCE = "co_occurrence"
    CONTEXTUAL = "contextual"
    SEMANTIC = "semantic"
    TEMPORAL = "temporal"
    SEQUENTIAL = "sequential"
    FEATURE = "feature"
    BEHAVIORAL = "behavioral"
    UNKNOWN = "unknown"


class AssociationPolarity(str, Enum):
    """
    Whether observations reinforce or weaken an association.
    """

    SUPPORTS = "supports"
    OPPOSES = "opposes"
    NEUTRAL = "neutral"


class AssociationStatus(str, Enum):
    """
    Current epistemic state of an association.
    """

    CANDIDATE = "candidate"
    ACTIVE = "active"
    WEAK = "weak"
    DISPUTED = "disputed"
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
    Convert an arbitrary value into a finite timestamp.
    """
    try:
        numeric = float(value)

        if math.isfinite(numeric):
            return numeric

    except (TypeError, ValueError):
        pass

    return time.time()


def _normalize_key(value: Any) -> str:
    """
    Normalize an association node identifier.
    """
    return str(value).strip()


def _association_key(
    left: str,
    right: str,
) -> tuple[str, str]:
    """
    Create the canonical directional association key.

    Associations are stored directionally so the system can distinguish:

        A -> B

        B -> A

    even when both represent related concepts.
    """
    return (
        _normalize_key(left),
        _normalize_key(right),
    )


# ============================================================================
# SECTION 4 — ASSOCIATION EVIDENCE
# ============================================================================

@dataclass(frozen=True)
class AssociationEvidence:
    """
    One observation contributing to an association.

    Evidence is deliberately generic.

    It may originate from:

        perception
        experience
        concept activation
        language
        memory retrieval
        sequence detection
        simulation
        user-provided information

    The association layer records evidence but does not independently
    determine whether the source itself is truthful.
    """

    source: str

    polarity: AssociationPolarity = (
        AssociationPolarity.SUPPORTS
    )

    confidence: float = DEFAULT_CONFIDENCE

    observation_id: str | None = None

    context: str | None = None

    description: str | None = None

    timestamp: float = field(
        default_factory=time.time
    )

    weight: float = 1.0

    def __post_init__(self) -> None:
        object.__setattr__(
            self,
            "source",
            str(self.source),
        )

        object.__setattr__(
            self,
            "confidence",
            _clamp(
                self.confidence,
                MIN_VALUE,
                MAX_VALUE,
            ),
        )

        object.__setattr__(
            self,
            "weight",
            _clamp(
                self.weight,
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

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize evidence.
        """
        return {
            "source": self.source,
            "polarity": self.polarity.value,
            "confidence": self.confidence,
            "observation_id": self.observation_id,
            "context": self.context,
            "description": self.description,
            "timestamp": self.timestamp,
            "weight": self.weight,
        }


# ============================================================================
# SECTION 5 — ASSOCIATION
# ============================================================================

@dataclass
class Association:
    """
    One learned associative relationship.

    left / right:
        Nodes participating in the relationship.

    strength:
        Current associative strength from 0.0 to 1.0.

    confidence:
        Confidence that the association is meaningful.

    support_count:
        Number of supporting evidence events.

    opposition_count:
        Number of opposing evidence events.

    activation_count:
        Number of times the association has been activated.

    Directionality
    -------------
    Associations may be directional.

    Example:

        "question" -> "answer"

    can be represented independently from:

        "answer" -> "question"

    This allows sequence and contextual associations to retain order.

    Symmetric associations can be created through AssociationModel.link().
    """

    left: str

    right: str

    association_type: AssociationType = (
        AssociationType.CO_OCCURRENCE
    )

    strength: float = DEFAULT_STRENGTH

    confidence: float = DEFAULT_CONFIDENCE

    support_count: int = 0

    opposition_count: int = 0

    activation_count: int = 0

    evidence: list[
        AssociationEvidence
    ] = field(default_factory=list)

    created_at: float = field(
        default_factory=time.time
    )

    updated_at: float = field(
        default_factory=time.time
    )

    status: AssociationStatus = (
        AssociationStatus.CANDIDATE
    )

    def __post_init__(self) -> None:
        self.left = _normalize_key(
            self.left
        )

        self.right = _normalize_key(
            self.right
        )

        self.strength = _clamp(
            self.strength,
            MIN_VALUE,
            MAX_VALUE,
        )

        self.confidence = _clamp(
            self.confidence,
            MIN_VALUE,
            MAX_VALUE,
        )

        self.support_count = max(
            0,
            int(self.support_count),
        )

        self.opposition_count = max(
            0,
            int(self.opposition_count),
        )

        self.activation_count = max(
            0,
            int(self.activation_count),
        )

        self.created_at = _safe_timestamp(
            self.created_at
        )

        self.updated_at = _safe_timestamp(
            self.updated_at
        )

    @property
    def key(self) -> tuple[str, str]:
        """
        Return the canonical directional key.
        """
        return _association_key(
            self.left,
            self.right,
        )

    @property
    def total_evidence(self) -> int:
        """
        Return the number of non-neutral observations.
        """
        return (
            self.support_count
            + self.opposition_count
        )

    @property
    def support_ratio(self) -> float:
        """
        Return the fraction of non-neutral evidence that supports.
        """
        total = self.total_evidence

        if total <= 0:
            return 0.0

        return (
            self.support_count
            / total
        )

    @property
    def net_evidence(self) -> float:
        """
        Return signed evidence balance.

        +1.0 = entirely supportive
         0.0 = balanced / unavailable
        -1.0 = entirely opposing
        """
        total = self.total_evidence

        if total <= 0:
            return 0.0

        return (
            self.support_count
            - self.opposition_count
        ) / total

    def add_evidence(
        self,
        evidence: AssociationEvidence,
        *,
        max_evidence: int = DEFAULT_MAX_EVIDENCE,
        learning_rate: float = DEFAULT_LEARNING_RATE,
    ) -> None:
        """
        Add evidence and update associative strength.

        The update is bounded and incremental.

        This is a learning heuristic, not a statistical proof of
        association.
        """
        self.evidence.append(
            evidence
        )

        if len(self.evidence) > max_evidence:
            del self.evidence[
                :-max_evidence
            ]

        if evidence.polarity == (
            AssociationPolarity.SUPPORTS
        ):
            self.support_count += 1

            target = evidence.confidence

        elif evidence.polarity == (
            AssociationPolarity.OPPOSES
        ):
            self.opposition_count += 1

            target = 1.0 - evidence.confidence

        else:
            target = self.strength

        rate = _clamp(
            learning_rate,
            MIN_LEARNING_RATE,
            MAX_LEARNING_RATE,
        )

        weighted_target = (
            target
            * evidence.weight
        )

        self.strength = _clamp(
            self.strength
            + (
                weighted_target
                - self.strength
            )
            * rate,
            MIN_VALUE,
            MAX_VALUE,
        )

        self.confidence = _clamp(
            self.confidence
            + (
                evidence.confidence
                - self.confidence
            )
            * rate,
            MIN_VALUE,
            MAX_VALUE,
        )

        self.updated_at = time.time()

        self._update_status()

    def activate(
        self,
        amount: float = 1.0,
    ) -> float:
        """
        Record activation of the association.

        Returns the resulting activation-weighted strength.

        Activation does not automatically increase learned strength.
        Learning and activation are deliberately separated.
        """
        self.activation_count += 1

        activation = _clamp(
            amount,
            MIN_VALUE,
            MAX_VALUE,
        )

        return _clamp(
            self.strength
            * activation,
            MIN_VALUE,
            MAX_VALUE,
        )

    def decay(
        self,
        rate: float = DEFAULT_DECAY_RATE,
    ) -> float:
        """
        Apply bounded passive decay.

        Returns the new strength.
        """
        decay_rate = _clamp(
            rate,
            MIN_VALUE,
            MAX_VALUE,
        )

        self.strength = _clamp(
            self.strength
            * (
                1.0 - decay_rate
            ),
            MIN_VALUE,
            MAX_VALUE,
        )

        self.updated_at = time.time()

        self._update_status()

        return self.strength

    def _update_status(self) -> None:
        """
        Determine the current association status.
        """
        if self.status == (
            AssociationStatus.ARCHIVED
        ):
            return

        if self.total_evidence == 0:
            self.status = (
                AssociationStatus.CANDIDATE
            )
            return

        if (
            self.net_evidence < -0.25
            and self.opposition_count > 0
        ):
            self.status = (
                AssociationStatus.DISPUTED
            )
            return

        if (
            self.strength >= 0.60
            and self.confidence >= 0.60
        ):
            self.status = (
                AssociationStatus.ACTIVE
            )
            return

        if self.strength < 0.15:
            self.status = (
                AssociationStatus.WEAK
            )
            return

        self.status = (
            AssociationStatus.CANDIDATE
        )

    def score(self) -> float:
        """
        Produce a bounded usefulness score.

        This is NOT a probability.

        It combines:

            strength
            confidence
            evidence support
        """
        evidence_factor = _clamp(
            (
                self.net_evidence
                + 1.0
            ) / 2.0,
            MIN_VALUE,
            MAX_VALUE,
        )

        return _clamp(
            self.strength
            * self.confidence
            * evidence_factor,
            MIN_VALUE,
            MAX_VALUE,
        )

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the association.
        """
        return {
            "left": self.left,
            "right": self.right,
            "association_type": (
                self.association_type.value
            ),
            "strength": self.strength,
            "confidence": self.confidence,
            "support_count": self.support_count,
            "opposition_count": (
                self.opposition_count
            ),
            "activation_count": (
                self.activation_count
            ),
            "evidence": [
                item.to_dict()
                for item in self.evidence
            ],
            "created_at": self.created_at,
            "updated_at": self.updated_at,
            "status": self.status.value,
        }


# ============================================================================
# SECTION 6 — ASSOCIATION MODEL
# ============================================================================

class AssociationModel:
    """
    Bounded symbolic association-learning substrate.

    Responsibilities
    ----------------
    * create associations
    * learn from observations
    * retrieve related nodes
    * maintain contextual links
    * support sequential relationships
    * apply bounded decay
    * expose associative candidates
    * serialize active associative state

    Non-responsibilities
    --------------------
    * causal inference
    * long-term memory persistence
    * action selection
    * personality
    * executive control
    * hardware control
    * unrestricted autonomous learning
    """

    def __init__(
        self,
        *,
        max_associations: int = (
            DEFAULT_MAX_ASSOCIATIONS
        ),
        max_evidence_per_association: int = (
            DEFAULT_MAX_EVIDENCE
        ),
        learning_rate: float = (
            DEFAULT_LEARNING_RATE
        ),
        decay_rate: float = (
            DEFAULT_DECAY_RATE
        ),
    ) -> None:
        if max_associations < 1:
            raise ValueError(
                "max_associations must be >= 1"
            )

        if max_evidence_per_association < 1:
            raise ValueError(
                "max_evidence_per_association "
                "must be >= 1"
            )

        self.max_associations = int(
            max_associations
        )

        self.max_evidence_per_association = int(
            max_evidence_per_association
        )

        self.learning_rate = _clamp(
            learning_rate,
            MIN_LEARNING_RATE,
            MAX_LEARNING_RATE,
        )

        self.decay_rate = _clamp(
            decay_rate,
            MIN_VALUE,
            MAX_VALUE,
        )

        self._associations: dict[
            tuple[str, str],
            Association,
        ] = {}

    # ------------------------------------------------------------------------
    # Association creation
    # ------------------------------------------------------------------------

    def relate(
        self,
        left: str,
        right: str,
        *,
        association_type: AssociationType = (
            AssociationType.CO_OCCURRENCE
        ),
        strength: float = DEFAULT_STRENGTH,
        confidence: float = DEFAULT_CONFIDENCE,
    ) -> Association:
        """
        Create or update one directional association.
        """
        key = _association_key(
            left,
            right,
        )

        existing = self._associations.get(
            key
        )

        if existing is not None:
            existing.strength = _clamp(
                strength,
                MIN_VALUE,
                MAX_VALUE,
            )

            existing.confidence = _clamp(
                confidence,
                MIN_VALUE,
                MAX_VALUE,
            )

            existing.association_type = (
                association_type
            )

            existing.updated_at = time.time()

            existing._update_status()

            return existing

        self._ensure_capacity()

        association = Association(
            left=str(left),
            right=str(right),
            association_type=association_type,
            strength=strength,
            confidence=confidence,
        )

        self._associations[
            association.key
        ] = association

        return association

    def link(
        self,
        left: str,
        right: str,
        *,
        association_type: AssociationType = (
            AssociationType.CO_OCCURRENCE
        ),
        strength: float = DEFAULT_STRENGTH,
        confidence: float = DEFAULT_CONFIDENCE,
        bidirectional: bool = True,
    ) -> tuple[
        Association,
        Association | None,
    ]:
        """
        Create an association and optionally its reverse.

        Returns:

            (forward_association, reverse_association)
        """
        forward = self.relate(
            left,
            right,
            association_type=association_type,
            strength=strength,
            confidence=confidence,
        )

        reverse = None

        if bidirectional:
            reverse = self.relate(
                right,
                left,
                association_type=association_type,
                strength=strength,
                confidence=confidence,
            )

        return forward, reverse

    def _ensure_capacity(self) -> None:
        """
        Evict the weakest and oldest association when capacity is full.
        """
        if len(self._associations) < (
            self.max_associations
        ):
            return

        weakest_key, _ = min(
            self._associations.items(),
            key=lambda item: (
                item[1].score(),
                item[1].updated_at,
            ),
        )

        del self._associations[
            weakest_key
        ]

    # ------------------------------------------------------------------------
    # Learning
    # ------------------------------------------------------------------------

    def observe(
        self,
        left: str,
        right: str,
        *,
        polarity: AssociationPolarity = (
            AssociationPolarity.SUPPORTS
        ),
        confidence: float = DEFAULT_CONFIDENCE,
        source: str = "unknown",
        observation_id: str | None = None,
        context: str | None = None,
        description: str | None = None,
        weight: float = 1.0,
        association_type: AssociationType = (
            AssociationType.CO_OCCURRENCE
        ),
    ) -> Association:
        """
        Record evidence that two nodes are associated.

        Observation updates association strength but does not establish
        causality.
        """
        association = self._associations.get(
            _association_key(
                left,
                right,
            )
        )

        if association is None:
            association = self.relate(
                left,
                right,
                association_type=association_type,
                strength=DEFAULT_STRENGTH,
                confidence=confidence,
            )

        evidence = AssociationEvidence(
            source=source,
            polarity=polarity,
            confidence=confidence,
            observation_id=observation_id,
            context=context,
            description=description,
            weight=weight,
        )

        association.add_evidence(
            evidence,
            max_evidence=(
                self.max_evidence_per_association
            ),
            learning_rate=self.learning_rate,
        )

        return association

    def observe_pair(
        self,
        left: str,
        right: str,
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        source: str = "unknown",
        observation_id: str | None = None,
        context: str | None = None,
        association_type: AssociationType = (
            AssociationType.CO_OCCURRENCE
        ),
        bidirectional: bool = True,
    ) -> tuple[
        Association,
        Association | None,
    ]:
        """
        Learn a co-occurrence from a pair of observed nodes.

        Bidirectional learning is useful for symmetric associations.
        """
        forward = self.observe(
            left,
            right,
            confidence=confidence,
            source=source,
            observation_id=observation_id,
            context=context,
            association_type=association_type,
        )

        reverse = None

        if bidirectional:
            reverse = self.observe(
                right,
                left,
                confidence=confidence,
                source=source,
                observation_id=observation_id,
                context=context,
                association_type=association_type,
            )

        return forward, reverse

    def learn_sequence(
        self,
        sequence: list[str],
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        source: str = "sequence",
        observation_id: str | None = None,
        bidirectional: bool = False,
    ) -> list[Association]:
        """
        Learn adjacent associations from an ordered sequence.

        Example:

            [A, B, C]

        produces:

            A -> B
            B -> C

        When bidirectional=True, reverse links are also learned.
        """
        learned: list[Association] = []

        if len(sequence) < 2:
            return learned

        for left, right in zip(
            sequence,
            sequence[1:],
        ):
            association = self.observe(
                left,
                right,
                confidence=confidence,
                source=source,
                observation_id=observation_id,
                association_type=(
                    AssociationType.SEQUENTIAL
                ),
            )

            learned.append(
                association
            )

            if bidirectional:
                reverse = self.observe(
                    right,
                    left,
                    confidence=confidence,
                    source=source,
                    observation_id=observation_id,
                    association_type=(
                        AssociationType.SEQUENTIAL
                    ),
                )

                learned.append(
                    reverse
                )

        return learned

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def get(
        self,
        left: str,
        right: str,
    ) -> Association | None:
        """
        Retrieve one directional association.
        """
        return self._associations.get(
            _association_key(
                left,
                right,
            )
        )

    def related_to(
        self,
        node: str,
        *,
        minimum_strength: float = 0.0,
        minimum_confidence: float = 0.0,
        limit: int = 10,
    ) -> list[Association]:
        """
        Return strongest associations involving a node.
        """
        if limit < 1:
            return []

        strength_threshold = _clamp(
            minimum_strength,
            MIN_VALUE,
            MAX_VALUE,
        )

        confidence_threshold = _clamp(
            minimum_confidence,
            MIN_VALUE,
            MAX_VALUE,
        )

        key = _normalize_key(
            node
        )

        matches = [
            association
            for association
            in self._associations.values()
            if (
                association.left == key
                or association.right == key
            )
            and association.strength
            >= strength_threshold
            and association.confidence
            >= confidence_threshold
        ]

        matches.sort(
            key=lambda association: (
                association.score(),
                association.updated_at,
            ),
            reverse=True,
        )

        return matches[:limit]

    def neighbors(
        self,
        node: str,
        *,
        minimum_strength: float = 0.0,
        minimum_confidence: float = 0.0,
        limit: int = 10,
    ) -> list[str]:
        """
        Return related node identifiers.
        """
        key = _normalize_key(
            node
        )

        associations = self.related_to(
            key,
            minimum_strength=minimum_strength,
            minimum_confidence=minimum_confidence,
            limit=limit,
        )

        result: list[str] = []

        for association in associations:
            if association.left == key:
                result.append(
                    association.right
                )
            else:
                result.append(
                    association.left
                )

        return result

    def effects_of(
        self,
        node: str,
        *,
        minimum_strength: float = 0.0,
        limit: int = 10,
    ) -> list[Association]:
        """
        Return directional associations originating at a node.
        """
        key = _normalize_key(
            node
        )

        matches = [
            association
            for association
            in self._associations.values()
            if (
                association.left == key
                and association.strength
                >= _clamp(
                    minimum_strength,
                    MIN_VALUE,
                    MAX_VALUE,
                )
            )
        ]

        matches.sort(
            key=lambda association: (
                association.score(),
                association.updated_at,
            ),
            reverse=True,
        )

        return matches[:max(0, limit)]

    def causes_of(
        self,
        node: str,
        *,
        minimum_strength: float = 0.0,
        limit: int = 10,
    ) -> list[Association]:
        """
        Return directional associations terminating at a node.

        The name "causes_of" is intentionally avoided here because
        association is not causality.

        This method is therefore named incoming().
        """
        return self.incoming(
            node,
            minimum_strength=minimum_strength,
            limit=limit,
        )

    def incoming(
        self,
        node: str,
        *,
        minimum_strength: float = 0.0,
        limit: int = 10,
    ) -> list[Association]:
        """
        Return associations directed toward a node.
        """
        key = _normalize_key(
            node
        )

        threshold = _clamp(
            minimum_strength,
            MIN_VALUE,
            MAX_VALUE,
        )

        matches = [
            association
            for association
            in self._associations.values()
            if (
                association.right == key
                and association.strength
                >= threshold
            )
        ]

        matches.sort(
            key=lambda association: (
                association.score(),
                association.updated_at,
            ),
            reverse=True,
        )

        return matches[:max(0, limit)]

    def strongest(
        self,
        *,
        limit: int = 10,
    ) -> list[Association]:
        """
        Return the strongest active associations.
        """
        if limit < 1:
            return []

        return sorted(
            self._associations.values(),
            key=lambda association: (
                association.score(),
                association.updated_at,
            ),
            reverse=True,
        )[:limit]

    # ------------------------------------------------------------------------
    # Activation
    # ------------------------------------------------------------------------

    def activate(
        self,
        node: str,
        *,
        limit: int = 10,
    ) -> list[dict[str, Any]]:
        """
        Activate the strongest associations surrounding a node.

        Activation is read-oriented and does not itself constitute
        learning.
        """
        associations = self.related_to(
            node,
            minimum_strength=0.0,
            minimum_confidence=0.0,
            limit=limit,
        )

        results: list[
            dict[str, Any]
        ] = []

        for association in associations:
            activation = association.activate()

            results.append(
                {
                    "left": association.left,
                    "right": association.right,
                    "strength": association.strength,
                    "confidence": association.confidence,
                    "activation": activation,
                    "score": association.score(),
                }
            )

        return results

    # ------------------------------------------------------------------------
    # Context
    # ------------------------------------------------------------------------

    def contextual(
        self,
        node: str,
        context: str,
        *,
        minimum_strength: float = 0.0,
        limit: int = 10,
    ) -> list[Association]:
        """
        Return associations that contain matching contextual evidence.
        """
        key = _normalize_key(
            node
        )

        context_key = str(
            context
        )

        threshold = _clamp(
            minimum_strength,
            MIN_VALUE,
            MAX_VALUE,
        )

        matches: list[
            Association
        ] = []

        for association in (
            self._associations.values()
        ):
            if (
                association.left != key
                and association.right != key
            ):
                continue

            if association.strength < threshold:
                continue

            if any(
                evidence.context
                == context_key
                for evidence
                in association.evidence
            ):
                matches.append(
                    association
                )

        matches.sort(
            key=lambda association: (
                association.score(),
                association.updated_at,
            ),
            reverse=True,
        )

        return matches[:max(0, limit)]

    # ------------------------------------------------------------------------
    # Maintenance
    # ------------------------------------------------------------------------

    def decay_all(
        self,
        rate: float | None = None,
    ) -> int:
        """
        Apply decay to all active associations.

        Returns the number of associations processed.
        """
        decay_rate = (
            self.decay_rate
            if rate is None
            else _clamp(
                rate,
                MIN_VALUE,
                MAX_VALUE,
            )
        )

        processed = 0

        for association in (
            self._associations.values()
        ):
            if association.status == (
                AssociationStatus.ARCHIVED
            ):
                continue

            association.decay(
                decay_rate
            )

            processed += 1

        return processed

    def archive(
        self,
        left: str,
        right: str,
    ) -> bool:
        """
        Mark an association as archived.
        """
        association = self.get(
            left,
            right,
        )

        if association is None:
            return False

        association.status = (
            AssociationStatus.ARCHIVED
        )

        association.updated_at = time.time()

        return True

    def remove(
        self,
        left: str,
        right: str,
    ) -> bool:
        """
        Remove one association.
        """
        key = _association_key(
            left,
            right,
        )

        if key not in self._associations:
            return False

        del self._associations[
            key
        ]

        return True

    def clear(self) -> None:
        """
        Clear the active association model.
        """
        self._associations.clear()

    def __len__(self) -> int:
        return len(
            self._associations
        )

    # ------------------------------------------------------------------------
    # Diagnostics
    # ------------------------------------------------------------------------

    def explain(
        self,
        left: str,
        right: str,
    ) -> dict[str, Any]:
        """
        Produce an inspectable explanation of an association.
        """
        association = self.get(
            left,
            right,
        )

        if association is None:
            return {
                "exists": False,
                "left": _normalize_key(left),
                "right": _normalize_key(right),
                "strength": 0.0,
                "confidence": 0.0,
                "status": (
                    AssociationStatus.ARCHIVED.value
                ),
                "evidence": [],
            }

        return {
            "exists": True,
            "left": association.left,
            "right": association.right,
            "association_type": (
                association.association_type.value
            ),
            "strength": association.strength,
            "confidence": association.confidence,
            "support_count": (
                association.support_count
            ),
            "opposition_count": (
                association.opposition_count
            ),
            "activation_count": (
                association.activation_count
            ),
            "support_ratio": (
                association.support_ratio
            ),
            "net_evidence": (
                association.net_evidence
            ),
            "score": association.score(),
            "status": association.status.value,
            "evidence": [
                evidence.to_dict()
                for evidence
                in association.evidence
            ],
        }

    def statistics(self) -> dict[str, Any]:
        """
        Return model statistics.
        """
        associations = list(
            self._associations.values()
        )

        return {
            "association_count": len(
                associations
            ),
            "capacity": (
                self.max_associations
            ),
            "capacity_utilization": (
                len(associations)
                / self.max_associations
            ),
            "active": sum(
                association.status
                == AssociationStatus.ACTIVE
                for association
                in associations
            ),
            "candidate": sum(
                association.status
                == AssociationStatus.CANDIDATE
                for association
                in associations
            ),
            "weak": sum(
                association.status
                == AssociationStatus.WEAK
                for association
                in associations
            ),
            "disputed": sum(
                association.status
                == AssociationStatus.DISPUTED
                for association
                in associations
            ),
            "archived": sum(
                association.status
                == AssociationStatus.ARCHIVED
                for association
                in associations
            ),
            "total_supporting_observations": sum(
                association.support_count
                for association
                in associations
            ),
            "total_opposing_observations": sum(
                association.opposition_count
                for association
                in associations
            ),
            "total_activations": sum(
                association.activation_count
                for association
                in associations
            ),
        }

    # ------------------------------------------------------------------------
    # Persistence
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """
        Serialize the active association model.
        """
        return {
            "max_associations": (
                self.max_associations
            ),
            "max_evidence_per_association": (
                self.max_evidence_per_association
            ),
            "learning_rate": (
                self.learning_rate
            ),
            "decay_rate": (
                self.decay_rate
            ),
            "associations": [
                association.to_dict()
                for association
                in self._associations.values()
            ],
        }

    @classmethod
    def from_dict(
        cls,
        data: dict[str, Any],
    ) -> "AssociationModel":
        """
        Restore an association model from serialized data.
        """
        model = cls(
            max_associations=data.get(
                "max_associations",
                DEFAULT_MAX_ASSOCIATIONS,
            ),
            max_evidence_per_association=data.get(
                "max_evidence_per_association",
                DEFAULT_MAX_EVIDENCE,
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

        for raw in data.get(
            "associations",
            [],
        ):
            try:
                association_type = (
                    AssociationType(
                        raw.get(
                            "association_type",
                            AssociationType.CO_OCCURRENCE.value,
                        )
                    )
                )
            except ValueError:
                association_type = (
                    AssociationType.UNKNOWN
                )

            try:
                status = AssociationStatus(
                    raw.get(
                        "status",
                        AssociationStatus.CANDIDATE.value,
                    )
                )
            except ValueError:
                status = (
                    AssociationStatus.CANDIDATE
                )

            association = Association(
                left=raw.get(
                    "left",
                    "",
                ),
                right=raw.get(
                    "right",
                    "",
                ),
                association_type=association_type,
                strength=raw.get(
                    "strength",
                    DEFAULT_STRENGTH,
                ),
                confidence=raw.get(
                    "confidence",
                    DEFAULT_CONFIDENCE,
                ),
                support_count=raw.get(
                    "support_count",
                    0,
                ),
                opposition_count=raw.get(
                    "opposition_count",
                    0,
                ),
                activation_count=raw.get(
                    "activation_count",
                    0,
                ),
                created_at=raw.get(
                    "created_at",
                    time.time(),
                ),
                updated_at=raw.get(
                    "updated_at",
                    time.time(),
                ),
                status=status,
            )

            for raw_evidence in raw.get(
                "evidence",
                [],
            ):
                try:
                    polarity = (
                        AssociationPolarity(
                            raw_evidence.get(
                                "polarity",
                                AssociationPolarity.SUPPORTS.value,
                            )
                        )
                    )
                except ValueError:
                    polarity = (
                        AssociationPolarity.NEUTRAL
                    )

                association.evidence.append(
                    AssociationEvidence(
                        source=raw_evidence.get(
                            "source",
                            "unknown",
                        ),
                        polarity=polarity,
                        confidence=raw_evidence.get(
                            "confidence",
                            DEFAULT_CONFIDENCE,
                        ),
                        observation_id=raw_evidence.get(
                            "observation_id"
                        ),
                        context=raw_evidence.get(
                            "context"
                        ),
                        description=raw_evidence.get(
                            "description"
                        ),
                        timestamp=raw_evidence.get(
                            "timestamp",
                            time.time(),
                        ),
                        weight=raw_evidence.get(
                            "weight",
                            1.0,
                        ),
                    )
                )

            association.evidence = (
                association.evidence[
                    -model.max_evidence_per_association:
                ]
            )

            model._associations[
                association.key
            ] = association

        return model


# ============================================================================
# SECTION 7 — READ-ONLY ASSOCIATION VIEW
# ============================================================================

class AssociationView:
    """
    Read-oriented interface for downstream cognitive modules.

    The view prevents downstream modules from needing direct ownership
    of the mutable AssociationModel.
    """

    def __init__(
        self,
        model: AssociationModel,
    ) -> None:
        self.model = model

    def related(
        self,
        node: str,
        *,
        limit: int = 10,
    ) -> list[dict[str, Any]]:
        """
        Return compact associative candidates.
        """
        associations = self.model.related_to(
            node,
            limit=limit,
        )

        return [
            {
                "left": association.left,
                "right": association.right,
                "strength": association.strength,
                "confidence": association.confidence,
                "score": association.score(),
                "status": association.status.value,
            }
            for association
            in associations
        ]

    def neighbors(
        self,
        node: str,
        *,
        limit: int = 10,
    ) -> list[str]:
        """
        Return related node identifiers.
        """
        return self.model.neighbors(
            node,
            limit=limit,
        )

    def strength(
        self,
        left: str,
        right: str,
    ) -> float:
        """
        Return current association strength.
        """
        association = self.model.get(
            left,
            right,
        )

        if association is None:
            return 0.0

        return association.strength

    def confidence(
        self,
        left: str,
        right: str,
    ) -> float:
        """
        Return current association confidence.
        """
        association = self.model.get(
            left,
            right,
        )

        if association is None:
            return 0.0

        return association.confidence


# ============================================================================
# SECTION 8 — SELF TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-free smoke tests for Module 106.
    """
    results: dict[str, bool] = {}

    model = AssociationModel(
        max_associations=32,
        max_evidence_per_association=8,
        learning_rate=0.20,
        decay_rate=0.05,
    )

    association = model.relate(
        "rain",
        "umbrella",
        association_type=(
            AssociationType.CO_OCCURRENCE
        ),
    )

    results["association_creation"] = (
        association.left == "rain"
        and association.right == "umbrella"
    )

    model.observe(
        "rain",
        "umbrella",
        confidence=0.9,
        source="observation",
        observation_id="obs-001",
        context="weather",
    )

    results["supporting_observation"] = (
        association.support_count == 1
        and association.strength > 0.0
    )

    model.observe(
        "rain",
        "umbrella",
        polarity=AssociationPolarity.OPPOSES,
        confidence=0.8,
        source="counterexample",
        observation_id="obs-002",
        context="weather",
    )

    results["opposing_observation"] = (
        association.opposition_count == 1
    )

    results["bounded_strength"] = (
        MIN_VALUE
        <= association.strength
        <= MAX_VALUE
    )

    results["bounded_confidence"] = (
        MIN_VALUE
        <= association.confidence
        <= MAX_VALUE
    )

    forward, reverse = model.link(
        "book",
        "reading",
        association_type=(
            AssociationType.SEMANTIC
        ),
        strength=0.7,
        confidence=0.8,
        bidirectional=True,
    )

    results["bidirectional_link"] = (
        reverse is not None
        and model.get(
            "reading",
            "book",
        )
        is reverse
        and forward is model.get(
            "book",
            "reading",
        )
    )

    sequence = model.learn_sequence(
        [
            "wake",
            "think",
            "act",
        ],
        confidence=0.8,
        source="routine",
    )

    results["sequence_learning"] = (
        len(sequence) == 2
        and model.get(
            "wake",
            "think",
        )
        is not None
        and model.get(
            "think",
            "act",
        )
        is not None
    )

    neighbors = model.neighbors(
        "rain"
    )

    results["neighbor_lookup"] = (
        "umbrella"
        in neighbors
    )

    activated = model.activate(
        "rain"
    )

    results["activation"] = (
        len(activated) >= 1
        and association.activation_count >= 1
    )

    contextual = model.contextual(
        "rain",
        "weather",
    )

    results["context_lookup"] = (
        association in contextual
    )

    before_decay = association.strength

    model.decay_all(
        rate=0.10
    )

    results["decay"] = (
        association.strength
        <= before_decay
    )

    serialized = model.to_dict()

    restored = AssociationModel.from_dict(
        serialized
    )

    restored_association = restored.get(
        "rain",
        "umbrella",
    )

    results["round_trip"] = (
        restored_association is not None
        and restored_association.left
        == "rain"
        and restored_association.right
        == "umbrella"
    )

    view = AssociationView(
        restored
    )

    results["read_view"] = (
        0.0
        <= view.strength(
            "rain",
            "umbrella",
        )
        <= 1.0
        and 0.0
        <= view.confidence(
            "rain",
            "umbrella",
        )
        <= 1.0
    )

    results["statistics"] = (
        restored.statistics()[
            "association_count"
        ]
        >= 4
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
            "AssociationModel self-test failed: "
            + ", ".join(failures)
        )

    print(
        "Vera Bishop Module 106 — "
        "AssociationModel self-test passed."
    )
