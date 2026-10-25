"""
Vera Bishop — core/memory/entity_identity.py
============================================

Module: 109
Version: 0.2.0
Status: Memory foundation / entity identity resolution

Purpose
-------
Maintain a bounded, inspectable identity index that allows Vera to
associate different mentions with the same known entity.

Examples:

    "Thomas"
    "Tom"
    "Thomas Gilbert"
    "the user"

may refer to the same entity when sufficient evidence supports that
association.

This module does not decide identity from appearance, perform facial
recognition, infer sensitive attributes, or claim certainty where none
exists.

Architectural position
----------------------
    observation
        |
        v
    mention
        |
        v
    entity identity index
        |
        +---- candidate entities
        |
        +---- aliases
        |
        +---- confidence
        |
        +---- provenance
        |
        v
    memory / world model / cognition

Design goals
------------
1. Explicit entity identifiers.
2. Alias and mention tracking.
3. Confidence-aware resolution.
4. Provenance preservation.
5. Ambiguity preservation.
6. Bounded storage.
7. Deterministic scoring.
8. No destructive identity merging by default.
9. Serialization and restoration.
10. Dependency-light implementation.

Architectural rules
-------------------
This module must not:

    * perform facial recognition
    * access cameras or microphones
    * access hardware
    * make network requests
    * decide personality
    * decide interpersonal relationships
    * replace the world model
    * replace semantic memory
    * silently merge uncertain entities
    * treat a name as proof of identity
    * infer sensitive personal characteristics
    * claim that two mentions refer to the same entity without evidence

Identity resolution is an evidence problem.

A mention may have:

    exact identifier
    canonical name
    alias
    context
    source
    confidence
    temporal information
    provenance

The index stores those signals and returns candidates.

It does not manufacture certainty.

Resolution model
----------------
A useful result can contain:

    resolved entity
    confidence
    candidate ranking
    evidence used
    ambiguity state

Example:

    resolve("Tom")

might return:

    entity_id = "person-001"
    confidence = 0.82

while also retaining:

    person-001 -> "Tom"
    person-002 -> "Tom"

if both are plausible.

This prevents an ambiguous mention from silently corrupting memory.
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

ENTITY_IDENTITY_SCHEMA_VERSION = 1

DEFAULT_MAX_ENTITIES = 4096
DEFAULT_MAX_ALIASES_PER_ENTITY = 64
DEFAULT_MAX_CANDIDATES = 16

DEFAULT_CONFIDENCE = 0.5

MIN_CONFIDENCE = 0.0
MAX_CONFIDENCE = 1.0

DEFAULT_MIN_RESOLUTION_CONFIDENCE = 0.70
DEFAULT_AMBIGUITY_MARGIN = 0.10


# ============================================================================
# SECTION 2 — ENUMERATIONS
# ============================================================================

class EntityKind(str, Enum):
    """
    Broad non-sensitive entity categories.

    These categories are intentionally generic.

    The index does not require a category to resolve an identity.
    """

    UNKNOWN = "unknown"
    PERSON = "person"
    ORGANIZATION = "organization"
    PLACE = "place"
    OBJECT = "object"
    DEVICE = "device"
    ANIMAL = "animal"
    CONCEPT = "concept"


class EvidenceKind(str, Enum):
    """
    Type of evidence connecting a mention to an entity.
    """

    EXACT_ID = "exact_id"
    CANONICAL_NAME = "canonical_name"
    ALIAS = "alias"
    USER_PROVIDED = "user_provided"
    MEMORY = "memory"
    CONTEXT = "context"
    MANUAL = "manual"
    UNKNOWN = "unknown"


class ResolutionStatus(str, Enum):
    """
    Outcome of an identity lookup.
    """

    RESOLVED = "resolved"
    AMBIGUOUS = "ambiguous"
    UNKNOWN = "unknown"
    INVALID = "invalid"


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


def _normalize_mention(value: Any) -> str:
    """
    Normalize a textual mention for matching.

    Matching is intentionally conservative.

    This function does not perform semantic interpretation.
    """
    if value is None:
        return ""

    text = str(value).strip().casefold()

    # Normalize repeated whitespace.
    return " ".join(text.split())


def _stable_value(value: Any) -> str:
    """Create a deterministic representation suitable for hashing."""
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
    """Convert common values into serialization-safe structures."""
    if value is None:
        return None

    if isinstance(
        value,
        (str, int, float, bool),
    ):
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
                key=repr,
            )
        ]

    return repr(value)


# ============================================================================
# SECTION 4 — IDENTITY EVIDENCE
# ============================================================================

@dataclass(frozen=True)
class IdentityEvidence:
    """
    One piece of evidence associating a mention with an entity.
    """

    mention: str

    entity_id: str

    kind: EvidenceKind = EvidenceKind.UNKNOWN

    confidence: float = DEFAULT_CONFIDENCE

    source: str = "unknown"

    observation_id: str | None = None

    context: str | None = None

    timestamp: float = field(
        default_factory=time.time
    )

    def __post_init__(self) -> None:
        object.__setattr__(
            self,
            "mention",
            _normalize_mention(
                self.mention
            ),
        )

        object.__setattr__(
            self,
            "entity_id",
            str(self.entity_id),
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
            _timestamp(
                self.timestamp
            ),
        )

    def to_dict(self) -> dict[str, Any]:
        """Serialize evidence into plain data."""
        return {
            "mention": self.mention,
            "entity_id": self.entity_id,
            "kind": self.kind.value,
            "confidence": self.confidence,
            "source": self.source,
            "observation_id": self.observation_id,
            "context": self.context,
            "timestamp": self.timestamp,
        }

    @classmethod
    def from_dict(
        cls,
        data: Mapping[str, Any],
    ) -> "IdentityEvidence":
        """Restore evidence from serialized data."""
        raw_kind = data.get(
            "kind",
            EvidenceKind.UNKNOWN.value,
        )

        try:
            kind = EvidenceKind(
                raw_kind
            )
        except ValueError:
            kind = EvidenceKind.UNKNOWN

        return cls(
            mention=data.get(
                "mention",
                "",
            ),
            entity_id=data.get(
                "entity_id",
                "",
            ),
            kind=kind,
            confidence=data.get(
                "confidence",
                DEFAULT_CONFIDENCE,
            ),
            source=data.get(
                "source",
                "unknown",
            ),
            observation_id=data.get(
                "observation_id"
            ),
            context=data.get(
                "context"
            ),
            timestamp=data.get(
                "timestamp",
                time.time(),
            ),
        )


# ============================================================================
# SECTION 5 — ENTITY RECORD
# ============================================================================

@dataclass
class EntityRecord:
    """
    Canonical identity record.

    The record intentionally contains only identity-oriented metadata.

    Rich world state belongs in the world model.

    Personality and relationship state belong elsewhere.
    """

    entity_id: str

    canonical_name: str

    kind: EntityKind = EntityKind.UNKNOWN

    aliases: set[str] = field(
        default_factory=set
    )

    confidence: float = DEFAULT_CONFIDENCE

    metadata: dict[str, Any] = field(
        default_factory=dict
    )

    evidence: list[IdentityEvidence] = field(
        default_factory=list
    )

    created_at: float = field(
        default_factory=time.time
    )

    updated_at: float = field(
        default_factory=time.time
    )

    def __post_init__(self) -> None:
        self.entity_id = str(
            self.entity_id
        )

        self.canonical_name = (
            str(self.canonical_name).strip()
        )

        self.aliases = {
            _normalize_mention(alias)
            for alias in self.aliases
            if _normalize_mention(alias)
        }

        self.confidence = _clamp(
            self.confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.created_at = _timestamp(
            self.created_at
        )

        self.updated_at = _timestamp(
            self.updated_at
        )

    def add_alias(
        self,
        alias: str,
    ) -> bool:
        """
        Add an alias.

        Returns True when the alias was newly added.
        """
        normalized = _normalize_mention(
            alias
        )

        if not normalized:
            return False

        if normalized == _normalize_mention(
            self.canonical_name
        ):
            return False

        if normalized in self.aliases:
            return False

        self.aliases.add(
            normalized
        )

        self.updated_at = time.time()

        return True

    def add_evidence(
        self,
        evidence: IdentityEvidence,
        *,
        max_evidence: int = DEFAULT_MAX_ALIASES_PER_ENTITY,
    ) -> None:
        """Attach bounded identity evidence."""
        self.evidence.append(
            evidence
        )

        if len(self.evidence) > max_evidence:
            del self.evidence[
                :-max_evidence
            ]

        self.confidence = _clamp(
            max(
                self.confidence,
                evidence.confidence,
            ),
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.updated_at = time.time()

    def matches(
        self,
        mention: str,
    ) -> bool:
        """Return whether a mention exactly matches the known name/alias."""
        normalized = _normalize_mention(
            mention
        )

        if not normalized:
            return False

        if normalized == _normalize_mention(
            self.canonical_name
        ):
            return True

        return normalized in self.aliases

    def to_dict(self) -> dict[str, Any]:
        """Serialize the entity record."""
        return {
            "entity_id": self.entity_id,
            "canonical_name": self.canonical_name,
            "kind": self.kind.value,
            "aliases": sorted(
                self.aliases
            ),
            "confidence": self.confidence,
            "metadata": _json_safe(
                self.metadata
            ),
            "evidence": [
                evidence.to_dict()
                for evidence in self.evidence
            ],
            "created_at": self.created_at,
            "updated_at": self.updated_at,
        }

    @classmethod
    def from_dict(
        cls,
        data: Mapping[str, Any],
    ) -> "EntityRecord":
        """Restore an entity record."""
        raw_kind = data.get(
            "kind",
            EntityKind.UNKNOWN.value,
        )

        try:
            kind = EntityKind(
                raw_kind
            )
        except ValueError:
            kind = EntityKind.UNKNOWN

        evidence = [
            IdentityEvidence.from_dict(
                item
            )
            for item in data.get(
                "evidence",
                [],
            )
            if isinstance(
                item,
                Mapping,
            )
        ]

        return cls(
            entity_id=data.get(
                "entity_id",
                "",
            ),
            canonical_name=data.get(
                "canonical_name",
                "",
            ),
            kind=kind,
            aliases=set(
                data.get(
                    "aliases",
                    [],
                )
            ),
            confidence=data.get(
                "confidence",
                DEFAULT_CONFIDENCE,
            ),
            metadata=dict(
                data.get(
                    "metadata",
                    {},
                )
            ),
            evidence=evidence,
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
# SECTION 6 — RESOLUTION CANDIDATE
# ============================================================================

@dataclass(frozen=True)
class IdentityCandidate:
    """
    One candidate returned during mention resolution.
    """

    entity_id: str

    canonical_name: str

    score: float

    evidence_count: int = 0

    matched_alias: str | None = None

    kind: EntityKind = EntityKind.UNKNOWN

    def to_dict(self) -> dict[str, Any]:
        """Serialize a candidate."""
        return {
            "entity_id": self.entity_id,
            "canonical_name": self.canonical_name,
            "score": self.score,
            "evidence_count": self.evidence_count,
            "matched_alias": self.matched_alias,
            "kind": self.kind.value,
        }


@dataclass(frozen=True)
class IdentityResolution:
    """
    Complete result of an identity lookup.

    A resolution can contain candidates without selecting one.

    This is important because ambiguity is valid system state.
    """

    mention: str

    status: ResolutionStatus

    entity_id: str | None = None

    confidence: float = 0.0

    candidates: tuple[
        IdentityCandidate,
        ...
    ] = ()

    reason: str = ""

    def __post_init__(self) -> None:
        object.__setattr__(
            self,
            "confidence",
            _clamp(
                self.confidence,
                MIN_CONFIDENCE,
                MAX_CONFIDENCE,
            ),
        )

    @property
    def resolved(self) -> bool:
        """Return True only when one entity was selected."""
        return (
            self.status
            == ResolutionStatus.RESOLVED
            and self.entity_id is not None
        )

    @property
    def ambiguous(self) -> bool:
        """Return True when multiple plausible candidates remain."""
        return (
            self.status
            == ResolutionStatus.AMBIGUOUS
        )

    def to_dict(self) -> dict[str, Any]:
        """Serialize a resolution result."""
        return {
            "mention": self.mention,
            "status": self.status.value,
            "entity_id": self.entity_id,
            "confidence": self.confidence,
            "candidates": [
                candidate.to_dict()
                for candidate in self.candidates
            ],
            "reason": self.reason,
        }


# ============================================================================
# SECTION 7 — ENTITY IDENTITY INDEX
# ============================================================================

class EntityIdentityIndex:
    """
    Bounded entity identity index.

    Responsibilities
    ----------------
    * register canonical entities
    * register aliases
    * record identity evidence
    * resolve mentions
    * expose ambiguity
    * inspect identity history
    * serialize and restore identity state

    Non-responsibilities
    --------------------
    * world modeling
    * relationship modeling
    * personality
    * facial recognition
    * voice recognition
    * hardware access
    * semantic truth determination
    """

    def __init__(
        self,
        *,
        max_entities: int = DEFAULT_MAX_ENTITIES,
        max_aliases_per_entity: int = (
            DEFAULT_MAX_ALIASES_PER_ENTITY
        ),
        max_candidates: int = DEFAULT_MAX_CANDIDATES,
        min_resolution_confidence: float = (
            DEFAULT_MIN_RESOLUTION_CONFIDENCE
        ),
        ambiguity_margin: float = (
            DEFAULT_AMBIGUITY_MARGIN
        ),
    ) -> None:
        if max_entities < 1:
            raise ValueError(
                "max_entities must be >= 1"
            )

        if max_aliases_per_entity < 1:
            raise ValueError(
                "max_aliases_per_entity must be >= 1"
            )

        if max_candidates < 1:
            raise ValueError(
                "max_candidates must be >= 1"
            )

        self.max_entities = int(
            max_entities
        )

        self.max_aliases_per_entity = int(
            max_aliases_per_entity
        )

        self.max_candidates = int(
            max_candidates
        )

        self.min_resolution_confidence = _clamp(
            min_resolution_confidence,
            MIN_CONFIDENCE,
            MAX_CONFIDENCE,
        )

        self.ambiguity_margin = max(
            0.0,
            float(ambiguity_margin),
        )

        self._entities: dict[
            str,
            EntityRecord,
        ] = {}

        self._mention_index: dict[
            str,
            set[str],
        ] = {}

    # ------------------------------------------------------------------------
    # Entity registration
    # ------------------------------------------------------------------------

    def register(
        self,
        entity_id: str,
        canonical_name: str,
        *,
        kind: EntityKind = EntityKind.UNKNOWN,
        confidence: float = DEFAULT_CONFIDENCE,
        aliases: Iterable[str] = (),
        metadata: Mapping[str, Any] | None = None,
    ) -> EntityRecord:
        """
        Register or update an entity.

        Existing entity IDs are updated rather than duplicated.

        Alias collisions are preserved rather than silently forcing
        one entity to win.
        """
        entity_id = str(
            entity_id
        ).strip()

        canonical_name = str(
            canonical_name
        ).strip()

        if not entity_id:
            raise ValueError(
                "entity_id cannot be empty"
            )

        if not canonical_name:
            raise ValueError(
                "canonical_name cannot be empty"
            )

        existing = self._entities.get(
            entity_id
        )

        if existing is None:
            if len(
                self._entities
            ) >= self.max_entities:
                self._evict_weakest()

            record = EntityRecord(
                entity_id=entity_id,
                canonical_name=canonical_name,
                kind=kind,
                confidence=confidence,
                metadata=dict(
                    metadata or {}
                ),
            )

            self._entities[
                entity_id
            ] = record

        else:
            record = existing

            record.canonical_name = (
                canonical_name
            )

            record.kind = kind

            record.confidence = _clamp(
                confidence,
                MIN_CONFIDENCE,
                MAX_CONFIDENCE,
            )

            if metadata:
                record.metadata.update(
                    dict(metadata)
                )

            record.updated_at = time.time()

        self._index_mention(
            record.canonical_name,
            entity_id,
        )

        for alias in aliases:
            self.add_alias(
                entity_id,
                alias,
            )

        return record

    # ------------------------------------------------------------------------
    # Alias management
    # ------------------------------------------------------------------------

    def add_alias(
        self,
        entity_id: str,
        alias: str,
        *,
        confidence: float = DEFAULT_CONFIDENCE,
        source: str = "unknown",
    ) -> bool:
        """
        Associate an alias with an existing entity.

        Returns False when the alias is empty or already present.
        """
        record = self.get(
            entity_id
        )

        if record is None:
            raise KeyError(
                f"unknown entity: {entity_id}"
            )

        normalized = _normalize_mention(
            alias
        )

        if not normalized:
            return False

        if (
            len(record.aliases)
            >= self.max_aliases_per_entity
            and normalized
            not in record.aliases
        ):
            return False

        changed = record.add_alias(
            normalized
        )

        self._index_mention(
            normalized,
            record.entity_id,
        )

        if changed:
            evidence = IdentityEvidence(
                mention=normalized,
                entity_id=record.entity_id,
                kind=EvidenceKind.ALIAS,
                confidence=confidence,
                source=source,
            )

            record.add_evidence(
                evidence
            )

        return changed

    def _index_mention(
        self,
        mention: str,
        entity_id: str,
    ) -> None:
        """Add a mention to the reverse lookup index."""
        normalized = _normalize_mention(
            mention
        )

        if not normalized:
            return

        self._mention_index.setdefault(
            normalized,
            set(),
        ).add(
            entity_id
        )

    # ------------------------------------------------------------------------
    # Evidence
    # ------------------------------------------------------------------------

    def observe(
        self,
        mention: str,
        entity_id: str,
        *,
        kind: EvidenceKind = EvidenceKind.UNKNOWN,
        confidence: float = DEFAULT_CONFIDENCE,
        source: str = "unknown",
        observation_id: str | None = None,
        context: str | None = None,
        timestamp: float | None = None,
    ) -> IdentityEvidence:
        """
        Record evidence connecting a mention to an entity.

        The entity must already exist.

        This method does not automatically promote evidence into
        certainty.
        """
        record = self.get(
            entity_id
        )

        if record is None:
            raise KeyError(
                f"unknown entity: {entity_id}"
            )

        normalized = _normalize_mention(
            mention
        )

        if not normalized:
            raise ValueError(
                "mention cannot be empty"
            )

        evidence = IdentityEvidence(
            mention=normalized,
            entity_id=record.entity_id,
            kind=kind,
            confidence=confidence,
            source=source,
            observation_id=observation_id,
            context=context,
            timestamp=(
                time.time()
                if timestamp is None
                else timestamp
            ),
        )

        record.add_evidence(
            evidence
        )

        self._index_mention(
            normalized,
            record.entity_id,
        )

        return evidence

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def get(
        self,
        entity_id: str,
    ) -> EntityRecord | None:
        """Return an entity by canonical ID."""
        return self._entities.get(
            str(entity_id)
        )

    def all(self) -> list[EntityRecord]:
        """Return all registered entities."""
        return sorted(
            self._entities.values(),
            key=lambda entity:
                entity.entity_id,
        )

    def aliases_for(
        self,
        entity_id: str,
    ) -> tuple[str, ...]:
        """Return normalized aliases for an entity."""
        entity = self.get(
            entity_id
        )

        if entity is None:
            return ()

        return tuple(
            sorted(entity.aliases)
        )

    # ------------------------------------------------------------------------
    # Resolution
    # ------------------------------------------------------------------------

    def resolve(
        self,
        mention: str,
        *,
        minimum_confidence: float | None = None,
        ambiguity_margin: float | None = None,
        limit: int | None = None,
    ) -> IdentityResolution:
        """
        Resolve a textual mention into an entity candidate.

        Resolution uses only explicit identity records and evidence.

        No semantic model, external database, or hardware signal is
        consulted here.
        """
        normalized = _normalize_mention(
            mention
        )

        if not normalized:
            return IdentityResolution(
                mention="",
                status=ResolutionStatus.INVALID,
                reason="empty mention",
            )

        threshold = (
            self.min_resolution_confidence
            if minimum_confidence is None
            else _clamp(
                minimum_confidence,
                MIN_CONFIDENCE,
                MAX_CONFIDENCE,
            )
        )

        margin = (
            self.ambiguity_margin
            if ambiguity_margin is None
            else max(
                0.0,
                float(ambiguity_margin),
            )
        )

        candidate_limit = (
            self.max_candidates
            if limit is None
            else max(
                1,
                int(limit),
            )
        )

        entity_ids = self._mention_index.get(
            normalized,
            set(),
        )

        if not entity_ids:
            return IdentityResolution(
                mention=normalized,
                status=ResolutionStatus.UNKNOWN,
                reason="no known entity matches the mention",
            )

        candidates: list[
            IdentityCandidate
        ] = []

        for entity_id in entity_ids:
            entity = self.get(
                entity_id
            )

            if entity is None:
                continue

            score, matched_alias = (
                self._score_entity(
                    entity,
                    normalized,
                )
            )

            candidates.append(
                IdentityCandidate(
                    entity_id=entity.entity_id,
                    canonical_name=entity.canonical_name,
                    score=score,
                    evidence_count=len(
                        entity.evidence
                    ),
                    matched_alias=matched_alias,
                    kind=entity.kind,
                )
            )

        candidates.sort(
            key=lambda candidate: (
                candidate.score,
                candidate.evidence_count,
            ),
            reverse=True,
        )

        candidates = candidates[
            :candidate_limit
        ]

        if not candidates:
            return IdentityResolution(
                mention=normalized,
                status=ResolutionStatus.UNKNOWN,
                reason="indexed entities are no longer available",
            )

        best = candidates[0]

        if best.score < threshold:
            return IdentityResolution(
                mention=normalized,
                status=ResolutionStatus.UNKNOWN,
                confidence=best.score,
                candidates=tuple(
                    candidates
                ),
                reason=(
                    "best candidate is below "
                    "the resolution confidence threshold"
                ),
            )

        if len(candidates) > 1:
            second = candidates[1]

            if (
                best.score - second.score
                < margin
            ):
                return IdentityResolution(
                    mention=normalized,
                    status=ResolutionStatus.AMBIGUOUS,
                    confidence=best.score,
                    candidates=tuple(
                        candidates
                    ),
                    reason=(
                        "multiple candidates are "
                        "too close to resolve safely"
                    ),
                )

        return IdentityResolution(
            mention=normalized,
            status=ResolutionStatus.RESOLVED,
            entity_id=best.entity_id,
            confidence=best.score,
            candidates=tuple(
                candidates
            ),
            reason="best candidate exceeded the resolution threshold",
        )

    def _score_entity(
        self,
        entity: EntityRecord,
        mention: str,
    ) -> tuple[float, str | None]:
        """
        Calculate an explainable identity score.

        Scoring hierarchy:

            exact canonical name
                >
            exact alias
                >
            explicit evidence
                >
            entity confidence

        Scores are bounded to [0, 1].

        This is a matching heuristic, not a probability of identity.
        """
        normalized = _normalize_mention(
            mention
        )

        canonical = _normalize_mention(
            entity.canonical_name
        )

        if normalized == canonical:
            return (
                _clamp(
                    max(
                        0.95,
                        entity.confidence,
                    ),
                    0.0,
                    1.0,
                ),
                canonical,
            )

        if normalized in entity.aliases:
            alias_score = max(
                0.85,
                entity.confidence,
            )

            evidence_scores = [
                evidence.confidence
                for evidence in entity.evidence
                if evidence.mention
                == normalized
            ]

            if evidence_scores:
                alias_score = max(
                    alias_score,
                    max(evidence_scores),
                )

            return (
                _clamp(
                    alias_score,
                    0.0,
                    1.0,
                ),
                normalized,
            )

        evidence_scores = [
            evidence.confidence
            for evidence in entity.evidence
            if evidence.mention
            == normalized
        ]

        if evidence_scores:
            return (
                _clamp(
                    max(
                        max(evidence_scores),
                        entity.confidence * 0.75,
                    ),
                    0.0,
                    1.0,
                ),
                normalized,
            )

        return (
            _clamp(
                entity.confidence * 0.5,
                0.0,
                1.0,
            ),
            None,
        )

    # ------------------------------------------------------------------------
    # Candidate lookup
    # ------------------------------------------------------------------------

    def candidates(
        self,
        mention: str,
        *,
        limit: int | None = None,
    ) -> list[IdentityCandidate]:
        """
        Return candidates without forcing resolution.
        """
        resolution = self.resolve(
            mention,
            minimum_confidence=0.0,
            ambiguity_margin=0.0,
            limit=limit,
        )

        return list(
            resolution.candidates
        )

    # ------------------------------------------------------------------------
    # Ambiguity inspection
    # ------------------------------------------------------------------------

    def is_ambiguous(
        self,
        mention: str,
    ) -> bool:
        """Return whether a mention currently has unresolved ambiguity."""
        return self.resolve(
            mention
        ).ambiguous

    def explain(
        self,
        mention: str,
    ) -> dict[str, Any]:
        """
        Produce an inspectable explanation of identity resolution.
        """
        resolution = self.resolve(
            mention
        )

        return {
            "mention": resolution.mention,
            "status": resolution.status.value,
            "entity_id": resolution.entity_id,
            "confidence": resolution.confidence,
            "reason": resolution.reason,
            "candidates": [
                candidate.to_dict()
                for candidate
                in resolution.candidates
            ],
        }

    # ------------------------------------------------------------------------
    # Entity merging
    # ------------------------------------------------------------------------

    def merge(
        self,
        source_entity_id: str,
        target_entity_id: str,
        *,
        reason: str = "manual",
    ) -> EntityRecord:
        """
        Explicitly merge one entity into another.

        Merging is intentionally explicit because mistaken identity
        merges can contaminate large amounts of memory.

        The source entity is removed from active identity resolution,
        while its aliases and evidence are transferred to the target.

        Callers should create an audit record before invoking this
        operation when persistent history matters.
        """
        if (
            source_entity_id
            == target_entity_id
        ):
            raise ValueError(
                "source and target entities must differ"
            )

        source = self.get(
            source_entity_id
        )

        target = self.get(
            target_entity_id
        )

        if source is None:
            raise KeyError(
                f"unknown source entity: {source_entity_id}"
            )

        if target is None:
            raise KeyError(
                f"unknown target entity: {target_entity_id}"
            )

        for alias in source.aliases:
            if (
                len(target.aliases)
                < self.max_aliases_per_entity
            ):
                target.add_alias(
                    alias
                )

            self._index_mention(
                alias,
                target.entity_id,
            )

        for evidence in source.evidence:
            target.add_evidence(
                IdentityEvidence(
                    mention=evidence.mention,
                    entity_id=target.entity_id,
                    kind=evidence.kind,
                    confidence=evidence.confidence,
                    source=(
                        f"merged:{reason}:"
                        f"{evidence.source}"
                    ),
                    observation_id=(
                        evidence.observation_id
                    ),
                    context=evidence.context,
                    timestamp=evidence.timestamp,
                )
            )

        target.confidence = _clamp(
            max(
                target.confidence,
                source.confidence,
            ),
            0.0,
            1.0,
        )

        self.remove(
            source.entity_id
        )

        return target

    # ------------------------------------------------------------------------
    # Capacity management
    # ------------------------------------------------------------------------

    def _evict_weakest(self) -> None:
        """
        Evict the least-supported entity.

        The entity with the lowest confidence and oldest update time
        is selected.

        This active index is bounded; long-term persistence belongs
        elsewhere.
        """
        if not self._entities:
            return

        weakest = min(
            self._entities.values(),
            key=lambda entity: (
                entity.confidence,
                entity.updated_at,
            ),
        )

        self.remove(
            weakest.entity_id
        )

    # ------------------------------------------------------------------------
    # Removal
    # ------------------------------------------------------------------------

    def remove(
        self,
        entity_id: str,
    ) -> bool:
        """
        Remove an entity from active identity resolution.

        This does not imply that all memories concerning the entity
        should be deleted.
        """
        entity_id = str(
            entity_id
        )

        entity = self._entities.pop(
            entity_id,
            None,
        )

        if entity is None:
            return False

        for mention in {
            _normalize_mention(
                entity.canonical_name
            ),
            *entity.aliases,
            *(
                evidence.mention
                for evidence in entity.evidence
            ),
        }:
            ids = self._mention_index.get(
                mention
            )

            if ids is None:
                continue

            ids.discard(
                entity_id
            )

            if not ids:
                self._mention_index.pop(
                    mention,
                    None,
                )

        return True

    def clear(self) -> None:
        """Clear the active identity index."""
        self._entities.clear()
        self._mention_index.clear()

    # ------------------------------------------------------------------------
    # Statistics
    # ------------------------------------------------------------------------

    def statistics(self) -> dict[str, Any]:
        """Return diagnostic statistics."""
        alias_count = sum(
            len(entity.aliases)
            for entity
            in self._entities.values()
        )

        evidence_count = sum(
            len(entity.evidence)
            for entity
            in self._entities.values()
        )

        ambiguous_mentions = sum(
            1
            for mention, ids
            in self._mention_index.items()
            if len(ids) > 1
        )

        return {
            "entities": len(
                self._entities
            ),
            "aliases": alias_count,
            "evidence": evidence_count,
            "indexed_mentions": len(
                self._mention_index
            ),
            "ambiguous_mentions": (
                ambiguous_mentions
            ),
            "max_entities": self.max_entities,
            "max_aliases_per_entity": (
                self.max_aliases_per_entity
            ),
            "min_resolution_confidence": (
                self.min_resolution_confidence
            ),
            "ambiguity_margin": (
                self.ambiguity_margin
            ),
        }

    # ------------------------------------------------------------------------
    # Serialization
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """Serialize the identity index."""
        return {
            "schema_version": (
                ENTITY_IDENTITY_SCHEMA_VERSION
            ),
            "max_entities": self.max_entities,
            "max_aliases_per_entity": (
                self.max_aliases_per_entity
            ),
            "max_candidates": self.max_candidates,
            "min_resolution_confidence": (
                self.min_resolution_confidence
            ),
            "ambiguity_margin": (
                self.ambiguity_margin
            ),
            "entities": [
                entity.to_dict()
                for entity
                in self._entities.values()
            ],
        }

    @classmethod
    def from_dict(
        cls,
        data: Mapping[str, Any],
    ) -> "EntityIdentityIndex":
        """Restore an identity index from serialized state."""
        if not isinstance(
            data,
            Mapping,
        ):
            raise ValueError(
                "identity index data must be a mapping"
            )

        index = cls(
            max_entities=data.get(
                "max_entities",
                DEFAULT_MAX_ENTITIES,
            ),
            max_aliases_per_entity=data.get(
                "max_aliases_per_entity",
                DEFAULT_MAX_ALIASES_PER_ENTITY,
            ),
            max_candidates=data.get(
                "max_candidates",
                DEFAULT_MAX_CANDIDATES,
            ),
            min_resolution_confidence=data.get(
                "min_resolution_confidence",
                DEFAULT_MIN_RESOLUTION_CONFIDENCE,
            ),
            ambiguity_margin=data.get(
                "ambiguity_margin",
                DEFAULT_AMBIGUITY_MARGIN,
            ),
        )

        raw_entities = data.get(
            "entities",
            [],
        )

        if not isinstance(
            raw_entities,
            list,
        ):
            raise ValueError(
                "entities must be a list"
            )

        for raw in raw_entities:
            if not isinstance(
                raw,
                Mapping,
            ):
                continue

            entity = EntityRecord.from_dict(
                raw
            )

            if not entity.entity_id:
                continue

            if (
                entity.entity_id
                in index._entities
            ):
                continue

            if (
                len(index._entities)
                >= index.max_entities
            ):
                break

            entity.aliases = set(
                list(entity.aliases)[
                    :index.max_aliases_per_entity
                ]
            )

            entity.evidence = entity.evidence[
                -index.max_aliases_per_entity:
            ]

            index._entities[
                entity.entity_id
            ] = entity

            index._index_mention(
                entity.canonical_name,
                entity.entity_id,
            )

            for alias in entity.aliases:
                index._index_mention(
                    alias,
                    entity.entity_id,
                )

            for evidence in entity.evidence:
                index._index_mention(
                    evidence.mention,
                    entity.entity_id,
                )

        return index

    # ------------------------------------------------------------------------
    # Protocol helpers
    # ------------------------------------------------------------------------

    def __len__(self) -> int:
        return len(
            self._entities
        )

    def __iter__(self):
        return iter(
            self.all()
        )


# ============================================================================
# SECTION 8 — CONVENIENCE FUNCTIONS
# ============================================================================

def canonical_entity_id(
    kind: EntityKind | str,
    name: str,
) -> str:
    """
    Produce a deterministic entity identifier.

    This is useful when an application wants stable IDs for known
    canonical entities.

    It does not establish that the entity actually exists.
    """
    if not isinstance(
        kind,
        EntityKind,
    ):
        try:
            kind = EntityKind(
                kind
            )
        except ValueError:
            kind = EntityKind.UNKNOWN

    normalized_name = _normalize_mention(
        name
    )

    if not normalized_name:
        raise ValueError(
            "name cannot be empty"
        )

    material = (
        f"{kind.value}:{normalized_name}"
    )

    digest = hashlib.sha256(
        material.encode(
            "utf-8"
        )
    ).hexdigest()[:20]

    return (
        f"{kind.value}-{digest}"
    )


def same_entity(
    left: IdentityResolution,
    right: IdentityResolution,
) -> bool:
    """
    Compare two resolution results.

    Returns True only when both resolutions explicitly resolve to
    the same entity ID.
    """
    if not left.resolved:
        return False

    if not right.resolved:
        return False

    return (
        left.entity_id
        == right.entity_id
    )


# ============================================================================
# SECTION 9 — MODULE SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-free smoke tests.
    """
    results: dict[str, bool] = {}

    index = EntityIdentityIndex(
        max_entities=8,
        max_aliases_per_entity=4,
        min_resolution_confidence=0.70,
        ambiguity_margin=0.10,
    )

    # ------------------------------------------------------------------------
    # Entity creation
    # ------------------------------------------------------------------------

    person = index.register(
        "person-001",
        "Thomas Gilbert",
        kind=EntityKind.PERSON,
        confidence=0.90,
        aliases=("Thomas", "Tom"),
    )

    results["registration"] = (
        person.entity_id
        == "person-001"
        and person.canonical_name
        == "Thomas Gilbert"
    )

    results["alias_registration"] = (
        "tom"
        in person.aliases
        and "thomas"
        in person.aliases
    )

    # ------------------------------------------------------------------------
    # Exact resolution
    # ------------------------------------------------------------------------

    resolved = index.resolve(
        "Thomas"
    )

    results["alias_resolution"] = (
        resolved.resolved
        and resolved.entity_id
        == "person-001"
        and resolved.confidence
        >= 0.70
    )

    results["canonical_resolution"] = (
        index.resolve(
            "Thomas Gilbert"
        ).entity_id
        == "person-001"
    )

    # ------------------------------------------------------------------------
    # Evidence
    # ------------------------------------------------------------------------

    evidence = index.observe(
        "Tom",
        "person-001",
        kind=EvidenceKind.USER_PROVIDED,
        confidence=0.95,
        source="conversation",
        observation_id="obs-001",
    )

    results["evidence_recording"] = (
        evidence.entity_id
        == "person-001"
        and len(person.evidence)
        >= 1
    )

    # ------------------------------------------------------------------------
    # Unknown mention
    # ------------------------------------------------------------------------

    unknown = index.resolve(
        "Completely Unknown Entity"
    )

    results["unknown_resolution"] = (
        unknown.status
        == ResolutionStatus.UNKNOWN
        and unknown.entity_id
        is None
    )

    # ------------------------------------------------------------------------
    # Ambiguity
    # ------------------------------------------------------------------------

    second = index.register(
        "person-002",
        "Thomas O'Connor",
        kind=EntityKind.PERSON,
        confidence=0.90,
        aliases=("Tom",),
    )

    ambiguous = index.resolve(
        "Tom"
    )

    results["ambiguity_preserved"] = (
        ambiguous.status
        == ResolutionStatus.AMBIGUOUS
        and len(
            ambiguous.candidates
        )
        == 2
    )

    # ------------------------------------------------------------------------
    # Candidate lookup
    # ------------------------------------------------------------------------

    candidates = index.candidates(
        "Tom"
    )

    results["candidate_lookup"] = (
        len(candidates)
        == 2
    )

    # ------------------------------------------------------------------------
    # Explicit merge
    # ------------------------------------------------------------------------

    merged = index.merge(
        "person-002",
        "person-001",
        reason="self_test",
    )

    results["explicit_merge"] = (
        merged.entity_id
        == "person-001"
        and index.get(
            "person-002"
        )
        is None
    )

    # ------------------------------------------------------------------------
    # Resolution after merge
    # ------------------------------------------------------------------------

    post_merge = index.resolve(
        "Tom"
    )

    results["post_merge_resolution"] = (
        post_merge.resolved
        and post_merge.entity_id
        == "person-001"
    )

    # ------------------------------------------------------------------------
    # Explanation
    # ------------------------------------------------------------------------

    explanation = index.explain(
        "Thomas"
    )

    results["explanation"] = (
        explanation["status"]
        == ResolutionStatus.RESOLVED.value
        and explanation["entity_id"]
        == "person-001"
    )

    # ------------------------------------------------------------------------
    # Statistics
    # ------------------------------------------------------------------------

    stats = index.statistics()

    results["statistics"] = (
        stats["entities"]
        == 1
        and stats["aliases"]
        >= 2
    )

    # ------------------------------------------------------------------------
    # Serialization
    # ------------------------------------------------------------------------

    serialized = index.to_dict()

    restored = (
        EntityIdentityIndex.from_dict(
            serialized
        )
    )

    restored_resolution = (
        restored.resolve(
            "Thomas"
        )
    )

    results["round_trip"] = (
        restored_resolution.resolved
        and restored_resolution.entity_id
        == "person-001"
    )

    # ------------------------------------------------------------------------
    # Stable ID
    # ------------------------------------------------------------------------

    id_a = canonical_entity_id(
        EntityKind.PERSON,
        "Thomas Gilbert",
    )

    id_b = canonical_entity_id(
        EntityKind.PERSON,
        "Thomas Gilbert",
    )

    results["stable_entity_id"] = (
        id_a == id_b
        and id_a.startswith(
            "person-"
        )
    )

    # ------------------------------------------------------------------------
    # Resolution comparison
    # ------------------------------------------------------------------------

    same = same_entity(
        restored.resolve(
            "Thomas"
        ),
        restored.resolve(
            "Tom"
        ),
    )

    results["same_entity"] = same

    return results


# ============================================================================
# SECTION 10 — SCRIPT ENTRY POINT
# ============================================================================

if __name__ == "__main__":
    results = self_test()

    failed = [
        name
        for name, passed
        in results.items()
        if not passed
    ]

    if failed:
        raise SystemExit(
            "EntityIdentityIndex self-test failed: "
            + ", ".join(failed)
        )

    print(
        "EntityIdentityIndex self-test passed."
    )
