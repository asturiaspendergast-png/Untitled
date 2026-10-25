"""
Vera Bishop — core/memory/checkpoints.py
========================================

Module: 107
Version: 0.2.0
Status: Memory foundation / checkpoint persistence

Purpose
-------
Provide a bounded, explicit checkpoint mechanism for Vera's persistent
state.

A checkpoint is a recoverable snapshot of application state. It is not
a replacement for the memory system, database, event log, or learning
system.

Architectural position
----------------------
    cognition / learning / memory
              |
              v
        checkpoint request
              |
              v
       CheckpointManager
              |
              v
       serialized snapshot

Design goals
------------
1. Dependency-light implementation.
2. Atomic writes where practical.
3. Explicit schema/version metadata.
4. Safe loading and validation.
5. Backward-compatible plain-data representation.
6. No hidden cognition or learning behavior.
7. No automatic deletion of historical checkpoints.
8. Deterministic behavior suitable for tests.
9. Clear failure modes.
10. Future migration support.

Important distinction
---------------------
A checkpoint preserves state.

It does NOT mean:

    checkpoint = memory

Memory contains knowledge and experience.

A checkpoint is a recovery boundary for a larger state graph.

The same checkpoint mechanism may eventually be used for:

    * runtime recovery
    * cognitive snapshots
    * test fixtures
    * deterministic replay preparation
    * migration safety
    * rollback
    * debugging
    * long-running learning sessions
"""

from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
import json
import os
import tempfile
import time
from typing import Any, Mapping


# ============================================================================
# SECTION 1 — CONSTANTS
# ============================================================================

CHECKPOINT_SCHEMA_VERSION = 1

DEFAULT_ENCODING = "utf-8"

DEFAULT_MAX_CHECKPOINTS = 32

CHECKPOINT_FILE_SUFFIX = ".json"


# ============================================================================
# SECTION 2 — EXCEPTIONS
# ============================================================================

class CheckpointError(Exception):
    """Base exception for checkpoint failures."""


class CheckpointValidationError(CheckpointError):
    """Raised when checkpoint data does not satisfy the contract."""


class CheckpointIOError(CheckpointError):
    """Raised when checkpoint persistence cannot be completed."""


# ============================================================================
# SECTION 3 — UTILITY FUNCTIONS
# ============================================================================

def _finite_timestamp(value: Any) -> float:
    """
    Convert a timestamp into a finite float.

    Invalid timestamps are rejected rather than silently becoming
    corrupted checkpoint metadata.
    """
    try:
        result = float(value)
    except (TypeError, ValueError) as exc:
        raise CheckpointValidationError(
            "checkpoint timestamp must be numeric"
        ) from exc

    if result != result:
        raise CheckpointValidationError(
            "checkpoint timestamp cannot be NaN"
        )

    if result in (float("inf"), float("-inf")):
        raise CheckpointValidationError(
            "checkpoint timestamp must be finite"
        )

    return result


def _safe_identifier(value: Any) -> str:
    """Normalize and validate a checkpoint identifier."""
    identifier = str(value).strip()

    if not identifier:
        raise CheckpointValidationError(
            "checkpoint id cannot be empty"
        )

    return identifier


def _json_safe(value: Any) -> Any:
    """
    Convert common Python values into JSON-compatible data.

    The checkpoint layer intentionally remains conservative. Unknown
    application objects are converted to repr() rather than attempting
    arbitrary object serialization.
    """
    if value is None:
        return None

    if isinstance(value, (str, int, float, bool)):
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
                key=lambda item: repr(item),
            )
        ]

    if hasattr(value, "to_dict"):
        try:
            return _json_safe(value.to_dict())
        except Exception:
            pass

    return repr(value)


# ============================================================================
# SECTION 4 — CHECKPOINT RECORD
# ============================================================================

@dataclass(frozen=True)
class Checkpoint:
    """
    Immutable checkpoint metadata plus application state.

    state remains plain application data whenever possible.

    The checkpoint object itself does not know how Vera interprets the
    state. That responsibility belongs to the owning subsystem.
    """

    checkpoint_id: str
    state: Mapping[str, Any]

    schema_version: int = CHECKPOINT_SCHEMA_VERSION

    created_at: float = field(
        default_factory=time.time
    )

    description: str | None = None

    source: str = "runtime"

    parent_checkpoint_id: str | None = None

    metadata: Mapping[str, Any] = field(
        default_factory=dict
    )

    def __post_init__(self) -> None:
        object.__setattr__(
            self,
            "checkpoint_id",
            _safe_identifier(self.checkpoint_id),
        )

        if not isinstance(self.state, Mapping):
            raise CheckpointValidationError(
                "checkpoint state must be a mapping"
            )

        try:
            version = int(self.schema_version)
        except (TypeError, ValueError) as exc:
            raise CheckpointValidationError(
                "schema_version must be an integer"
            ) from exc

        if version < 1:
            raise CheckpointValidationError(
                "schema_version must be >= 1"
            )

        object.__setattr__(
            self,
            "schema_version",
            version,
        )

        object.__setattr__(
            self,
            "created_at",
            _finite_timestamp(self.created_at),
        )

        object.__setattr__(
            self,
            "source",
            str(self.source),
        )

        if self.parent_checkpoint_id is not None:
            object.__setattr__(
                self,
                "parent_checkpoint_id",
                _safe_identifier(
                    self.parent_checkpoint_id
                ),
            )

    def to_dict(self) -> dict[str, Any]:
        """Serialize the checkpoint into JSON-compatible plain data."""
        return {
            "checkpoint_id": self.checkpoint_id,
            "schema_version": self.schema_version,
            "created_at": self.created_at,
            "description": self.description,
            "source": self.source,
            "parent_checkpoint_id": (
                self.parent_checkpoint_id
            ),
            "metadata": _json_safe(self.metadata),
            "state": _json_safe(self.state),
        }

    @classmethod
    def from_dict(
        cls,
        data: Mapping[str, Any],
    ) -> "Checkpoint":
        """Reconstruct a checkpoint from serialized data."""
        if not isinstance(data, Mapping):
            raise CheckpointValidationError(
                "checkpoint payload must be a mapping"
            )

        if "checkpoint_id" not in data:
            raise CheckpointValidationError(
                "checkpoint payload is missing checkpoint_id"
            )

        if "state" not in data:
            raise CheckpointValidationError(
                "checkpoint payload is missing state"
            )

        return cls(
            checkpoint_id=data["checkpoint_id"],
            schema_version=data.get(
                "schema_version",
                CHECKPOINT_SCHEMA_VERSION,
            ),
            created_at=data.get(
                "created_at",
                time.time(),
            ),
            description=data.get("description"),
            source=data.get(
                "source",
                "runtime",
            ),
            parent_checkpoint_id=data.get(
                "parent_checkpoint_id"
            ),
            metadata=data.get(
                "metadata",
                {},
            ),
            state=data["state"],
        )


# ============================================================================
# SECTION 5 — CHECKPOINT MANAGER
# ============================================================================

class CheckpointManager:
    """
    Manage durable Vera state checkpoints.

    The manager deliberately owns checkpoint persistence only.

    It does not:
        * decide what should be remembered
        * perform learning
        * alter personality
        * migrate arbitrary application state
        * execute rollback automatically
        * control hardware
        * decide whether a checkpoint is semantically correct
    """

    def __init__(
        self,
        directory: str | Path | None = None,
        *,
        max_checkpoints: int = DEFAULT_MAX_CHECKPOINTS,
        schema_version: int = CHECKPOINT_SCHEMA_VERSION,
    ) -> None:
        if max_checkpoints < 1:
            raise ValueError(
                "max_checkpoints must be >= 1"
            )

        if schema_version < 1:
            raise ValueError(
                "schema_version must be >= 1"
            )

        self.directory = (
            Path(directory)
            if directory is not None
            else None
        )

        self.max_checkpoints = int(
            max_checkpoints
        )

        self.schema_version = int(
            schema_version
        )

        self._checkpoints: dict[
            str,
            Checkpoint,
        ] = {}

    # ------------------------------------------------------------------------
    # Creation
    # ------------------------------------------------------------------------

    def create(
        self,
        state: Mapping[str, Any],
        *,
        checkpoint_id: str | None = None,
        description: str | None = None,
        source: str = "runtime",
        parent_checkpoint_id: str | None = None,
        metadata: Mapping[str, Any] | None = None,
    ) -> Checkpoint:
        """
        Create an in-memory checkpoint.

        The checkpoint is not written to disk until save() or
        save_checkpoint() is called.
        """
        if checkpoint_id is None:
            checkpoint_id = self._generate_id()

        checkpoint = Checkpoint(
            checkpoint_id=checkpoint_id,
            state=dict(state),
            schema_version=self.schema_version,
            description=description,
            source=source,
            parent_checkpoint_id=parent_checkpoint_id,
            metadata=dict(metadata or {}),
        )

        self._store(checkpoint)

        return checkpoint

    def _generate_id(self) -> str:
        """Generate a time-based checkpoint identifier."""
        return (
            "checkpoint-"
            + str(int(time.time() * 1_000_000))
        )

    def _store(
        self,
        checkpoint: Checkpoint,
    ) -> None:
        """Store a checkpoint while respecting the active bound."""
        self._checkpoints[
            checkpoint.checkpoint_id
        ] = checkpoint

        self._enforce_memory_limit()

    def _enforce_memory_limit(self) -> None:
        """Remove oldest in-memory checkpoints beyond the configured limit."""
        while len(self._checkpoints) > self.max_checkpoints:
            oldest_id = min(
                self._checkpoints,
                key=lambda checkpoint_id:
                    self._checkpoints[
                        checkpoint_id
                    ].created_at,
            )

            del self._checkpoints[oldest_id]

    # ------------------------------------------------------------------------
    # Saving
    # ------------------------------------------------------------------------

    def save(
        self,
        state: Mapping[str, Any],
        path: str | Path,
        *,
        checkpoint_id: str | None = None,
        description: str | None = None,
        source: str = "runtime",
        parent_checkpoint_id: str | None = None,
        metadata: Mapping[str, Any] | None = None,
    ) -> Checkpoint:
        """
        Create and atomically persist a checkpoint.

        This preserves the simple legacy interface:

            manager.save(state, path)

        while adding structured checkpoint metadata.
        """
        checkpoint = self.create(
            state,
            checkpoint_id=checkpoint_id,
            description=description,
            source=source,
            parent_checkpoint_id=parent_checkpoint_id,
            metadata=metadata,
        )

        self.save_checkpoint(
            checkpoint,
            path,
        )

        return checkpoint

    def save_checkpoint(
        self,
        checkpoint: Checkpoint,
        path: str | Path,
    ) -> Path:
        """
        Persist an existing checkpoint.

        A temporary file is written first and then replaced into place.
        This reduces the chance of leaving a partially written JSON file
        after interruption.
        """
        destination = Path(path)

        destination.parent.mkdir(
            parents=True,
            exist_ok=True,
        )

        payload = checkpoint.to_dict()

        try:
            fd, temporary_name = tempfile.mkstemp(
                prefix=destination.name + ".",
                suffix=".tmp",
                dir=str(destination.parent),
                text=True,
            )

            try:
                with os.fdopen(
                    fd,
                    "w",
                    encoding=DEFAULT_ENCODING,
                ) as handle:
                    json.dump(
                        payload,
                        handle,
                        indent=2,
                        ensure_ascii=False,
                        sort_keys=True,
                    )
                    handle.write("\n")
                    handle.flush()
                    os.fsync(handle.fileno())

                os.replace(
                    temporary_name,
                    destination,
                )

            except Exception:
                try:
                    os.unlink(temporary_name)
                except OSError:
                    pass
                raise

        except OSError as exc:
            raise CheckpointIOError(
                f"unable to save checkpoint to {destination}"
            ) from exc

        return destination

    # ------------------------------------------------------------------------
    # Loading
    # ------------------------------------------------------------------------

    def load(
        self,
        path: str | Path,
    ) -> dict[str, Any]:
        """
        Compatibility loader.

        Returns the checkpoint's state rather than its metadata, preserving
        the original scaffold contract:

            state = manager.load(path)
        """
        checkpoint = self.load_checkpoint(path)
        return dict(checkpoint.state)

    def load_checkpoint(
        self,
        path: str | Path,
    ) -> Checkpoint:
        """Load and validate a complete checkpoint."""
        source = Path(path)

        try:
            with source.open(
                "r",
                encoding=DEFAULT_ENCODING,
            ) as handle:
                payload = json.load(handle)

        except (OSError, json.JSONDecodeError) as exc:
            raise CheckpointIOError(
                f"unable to load checkpoint from {source}"
            ) from exc

        checkpoint = Checkpoint.from_dict(
            payload
        )

        self._store(checkpoint)

        return checkpoint

    # ------------------------------------------------------------------------
    # Retrieval
    # ------------------------------------------------------------------------

    def get(
        self,
        checkpoint_id: str,
    ) -> Checkpoint | None:
        """Retrieve an in-memory checkpoint by identifier."""
        return self._checkpoints.get(
            str(checkpoint_id)
        )

    def latest(self) -> Checkpoint | None:
        """Return the newest in-memory checkpoint."""
        if not self._checkpoints:
            return None

        return max(
            self._checkpoints.values(),
            key=lambda checkpoint:
                checkpoint.created_at,
        )

    def all(self) -> tuple[Checkpoint, ...]:
        """Return checkpoints ordered newest first."""
        return tuple(
            sorted(
                self._checkpoints.values(),
                key=lambda checkpoint:
                    checkpoint.created_at,
                reverse=True,
            )
        )

    # ------------------------------------------------------------------------
    # Validation
    # ------------------------------------------------------------------------

    def validate(
        self,
        checkpoint: Checkpoint,
    ) -> list[str]:
        """
        Return validation errors without raising them.

        This is useful to diagnostics and migration tooling.
        """
        errors: list[str] = []

        if not checkpoint.checkpoint_id:
            errors.append(
                "checkpoint_id is empty"
            )

        if checkpoint.schema_version < 1:
            errors.append(
                "schema_version must be >= 1"
            )

        if not isinstance(
            checkpoint.state,
            Mapping,
        ):
            errors.append(
                "state must be a mapping"
            )

        if not isinstance(
            checkpoint.metadata,
            Mapping,
        ):
            errors.append(
                "metadata must be a mapping"
            )

        return errors

    # ------------------------------------------------------------------------
    # Removal
    # ------------------------------------------------------------------------

    def remove(
        self,
        checkpoint_id: str,
    ) -> bool:
        """Remove an in-memory checkpoint."""
        key = str(checkpoint_id)

        if key not in self._checkpoints:
            return False

        del self._checkpoints[key]

        return True

    def clear(self) -> None:
        """Clear only the in-memory checkpoint index."""
        self._checkpoints.clear()

    # ------------------------------------------------------------------------
    # Persistence discovery
    # ------------------------------------------------------------------------

    def discover(self) -> list[Path]:
        """
        Discover JSON checkpoint files in the configured directory.

        No files are loaded automatically.
        """
        if self.directory is None:
            return []

        if not self.directory.exists():
            return []

        if not self.directory.is_dir():
            raise CheckpointIOError(
                f"checkpoint directory is not a directory: "
                f"{self.directory}"
            )

        return sorted(
            self.directory.glob(
                f"*{CHECKPOINT_FILE_SUFFIX}"
            )
        )

    def load_directory(self) -> list[Checkpoint]:
        """
        Load all discoverable checkpoint files.

        Invalid files raise CheckpointIOError rather than being silently
        ignored. Silent corruption is dangerous for persistent state.
        """
        checkpoints: list[Checkpoint] = []

        for path in self.discover():
            checkpoints.append(
                self.load_checkpoint(path)
            )

        return checkpoints

    # ------------------------------------------------------------------------
    # Export
    # ------------------------------------------------------------------------

    def to_dict(self) -> dict[str, Any]:
        """Serialize the active checkpoint index."""
        return {
            "schema_version": self.schema_version,
            "max_checkpoints": self.max_checkpoints,
            "checkpoints": [
                checkpoint.to_dict()
                for checkpoint in self.all()
            ],
        }

    @classmethod
    def from_dict(
        cls,
        data: Mapping[str, Any],
    ) -> "CheckpointManager":
        """Restore an in-memory checkpoint manager."""
        if not isinstance(data, Mapping):
            raise CheckpointValidationError(
                "checkpoint manager state must be a mapping"
            )

        manager = cls(
            max_checkpoints=data.get(
                "max_checkpoints",
                DEFAULT_MAX_CHECKPOINTS,
            ),
            schema_version=data.get(
                "schema_version",
                CHECKPOINT_SCHEMA_VERSION,
            ),
        )

        raw_checkpoints = data.get(
            "checkpoints",
            [],
        )

        if not isinstance(
            raw_checkpoints,
            list,
        ):
            raise CheckpointValidationError(
                "checkpoints must be a list"
            )

        for raw_checkpoint in raw_checkpoints:
            checkpoint = Checkpoint.from_dict(
                raw_checkpoint
            )
            manager._store(checkpoint)

        return manager


# ============================================================================
# SECTION 6 — MODULE SELF-TEST
# ============================================================================

def self_test() -> dict[str, bool]:
    """
    Dependency-free checkpoint smoke tests.

    The tests verify:
        * creation
        * state preservation
        * metadata
        * serialization
        * round-trip restoration
        * bounded storage
    """
    results: dict[str, bool] = {}

    manager = CheckpointManager(
        max_checkpoints=2,
    )

    first = manager.create(
        {
            "mood": "calm",
            "attention": ["test"],
        },
        checkpoint_id="checkpoint-001",
        description="test snapshot",
        source="self_test",
    )

    results["creation"] = (
        first.checkpoint_id
        == "checkpoint-001"
    )

    results["state"] = (
        first.state["mood"]
        == "calm"
    )

    results["metadata"] = (
        first.description
        == "test snapshot"
        and first.source
        == "self_test"
    )

    serialized = first.to_dict()

    restored = Checkpoint.from_dict(
        serialized
    )

    results["round_trip"] = (
        restored.checkpoint_id
        == first.checkpoint_id
        and restored.state
        == first.state
    )

    manager.create(
        {"value": 2},
        checkpoint_id="checkpoint-002",
    )

    manager.create(
        {"value": 3},
        checkpoint_id="checkpoint-003",
    )

    results["bounded_storage"] = (
        len(manager)
        == 2
    ) if hasattr(manager, "__len__") else (
        len(manager.all())
        == 2
    )

    manager_state = manager.to_dict()

    restored_manager = (
        CheckpointManager.from_dict(
            manager_state
        )
    )

    results["manager_round_trip"] = (
        len(restored_manager.all())
        == len(manager.all())
    )

    return results


# ============================================================================
# SECTION 7 — LENGTH SUPPORT
# ============================================================================

def _manager_len(self: CheckpointManager) -> int:
    """Return the number of active in-memory checkpoints."""
    return len(self._checkpoints)


CheckpointManager.__len__ = _manager_len


# ============================================================================
# SECTION 8 — SCRIPT ENTRY POINT
# ============================================================================

if __name__ == "__main__":
    results = self_test()

    failed = [
        name
        for name, passed in results.items()
        if not passed
    ]

    if failed:
        raise SystemExit(
            "CheckpointManager self-test failed: "
            + ", ".join(failed)
        )

    print(
        "CheckpointManager self-test passed."
    )
