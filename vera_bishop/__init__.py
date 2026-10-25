"""Vera Bishop — the tree.

    root      who she is, and the laws the runtime enforces
    bark      the contracts and ports that cross every branch
    trunk     lifecycle, event bus, and the perception-action tick
    branches  perception, cognition, memory, affect, learning, expression, action
    limbs     adapters: Godot avatar bridge, terminal, Android host
    leaves    runnable entry points
    sandbox   the world, the map graph and the life grid

Everything below is standard library. Nothing here calls out to a network.
"""
from __future__ import annotations

from .bark.contracts import (
    ActionType, ActionResult, BodyState, Intent, IntentStatus, Percept,
    PerceptSet, SenseName, TickReport,
)
from .branches.action.executive import Executive
from .branches.affect.personality import Personality
from .branches.cognition.mobius import ClaimStatus, Gate, GateOp, MobiusCircuit, Verdict, threat_circuit
from .branches.expression.avatar import AvatarController
from .branches.expression.voice import Voice
from .branches.memory.codex_bridge import CodexBridge
from .root.identity import IDENTITY, VeraIdentity
from .root.manifest import TREE, verify
from .sandbox.world import LifeGrid, MapGraph, World, default_world
from .trunk.bus import EventBus
from .trunk.kernel import VeraKernel
from .trunk.loop import VeraLoop

__version__ = "1.0.0"

__all__ = [
    "ActionType", "ActionResult", "AvatarController", "BodyState", "ClaimStatus",
    "CodexBridge", "EventBus", "Executive", "Gate", "GateOp", "IDENTITY", "Intent",
    "IntentStatus", "LifeGrid", "MapGraph", "MobiusCircuit", "Percept", "PerceptSet",
    "Personality", "SenseName", "TREE", "TickReport", "Verdict", "VeraIdentity",
    "VeraKernel", "VeraLoop", "Voice", "World", "__version__", "build", "default_world",
    "threat_circuit", "verify",
]


def build(home: str | None = None, *, world: World | None = None, identity: VeraIdentity = IDENTITY) -> VeraLoop:
    """Assemble a complete Vera: world, codex, five senses, one loop."""
    world = world or default_world()
    memory = CodexBridge(home)
    return VeraLoop(world, memory, identity=identity)
