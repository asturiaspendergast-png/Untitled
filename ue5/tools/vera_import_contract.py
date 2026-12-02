#!/usr/bin/env python3
"""Pure-Python contract shared by the Vera import and verification scripts.

This module imports no Unreal API, so it runs in a plain interpreter. The two
editor scripts use it to preflight the GLB before touching the editor, and the
unit tests use it without an engine.

The 49-bone contract is not copied here: it is read from
``vera_bishop.branches.expression.rig_detail``, the same source the Python frame
driver uses. If that import fails the message says so instead of silently
checking a stale list.
"""
from __future__ import annotations

import hashlib
import json
import struct
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

GLB_MAGIC = b"glTF"
CHUNK_JSON = 0x4E4F534A


class ContractError(RuntimeError):
    """The repository contract could not be loaded, or the GLB is unreadable."""


@dataclass(frozen=True)
class Contract:
    bones: tuple[str, ...]
    additions: tuple[str, ...]
    parents: dict[str, str]


_CONTRACT: Contract | None = None


def load_contract() -> Contract:
    """The 49-bone contract from the Python rig driver, loaded once."""
    global _CONTRACT
    if _CONTRACT is not None:
        return _CONTRACT
    try:
        from vera_bishop.branches.expression.rig_detail import (  # noqa: PLC0415
            DETAIL_ADDITIONS,
            DETAIL_BONES,
            DETAIL_PARENT,
        )
    except Exception as error:  # pragma: no cover - environment failure
        raise ContractError(
            f"cannot import the Vera bone contract from {ROOT}: {error}. "
            "Run this script from the repository root so the vera_bishop package is importable."
        ) from error
    _CONTRACT = Contract(
        bones=tuple(DETAIL_BONES),
        additions=tuple(DETAIL_ADDITIONS),
        parents=dict(DETAIL_PARENT),
    )
    return _CONTRACT


def read_glb_json(path: Path) -> dict[str, Any]:
    """Return the JSON chunk of a GLB without validating geometry."""
    data = path.read_bytes()
    if len(data) < 12:
        raise ContractError(f"{path.name}: too short to be a GLB")
    magic, _version, declared = struct.unpack_from("<4sII", data, 0)
    if magic != GLB_MAGIC:
        raise ContractError(f"{path.name}: not a GLB (magic={magic!r})")
    if declared != len(data):
        raise ContractError(f"{path.name}: declared length {declared} != {len(data)}")

    offset = 12
    document: dict[str, Any] | None = None
    try:
        while offset < len(data):
            length, kind = struct.unpack_from("<II", data, offset)
            offset += 8
            chunk = data[offset:offset + length]
            offset += length
            if kind == CHUNK_JSON:
                document = json.loads(chunk.decode("utf-8").rstrip("\x00 "))
    except (struct.error, UnicodeDecodeError, json.JSONDecodeError) as error:
        raise ContractError(f"{path.name}: unreadable GLB JSON: {error}") from error
    if document is None:
        raise ContractError(f"{path.name}: no JSON chunk")
    return document


def glb_facts(path: Path) -> dict[str, Any]:
    """Bones, parent edges, mesh/material counts and clips for a GLB."""
    document = read_glb_json(path)
    nodes = document.get("nodes", [])
    skins = document.get("skins", [])
    if not skins:
        raise ContractError(f"{path.name}: no skin, so there is no bone contract to check")
    joints = [int(index) for index in skins[0].get("joints", [])]
    if not joints:
        raise ContractError(f"{path.name}: the skin has no joints")
    outside = [index for index in joints if not 0 <= index < len(nodes)]
    if outside:
        raise ContractError(f"{path.name}: skin joints reference missing nodes {outside[:8]}")

    parent_of: dict[int, int] = {}
    for index, node in enumerate(nodes):
        for child in node.get("children", []):
            parent_of[int(child)] = index

    joint_set = set(joints)
    names = [str(nodes[index].get("name", index)) for index in joints]
    parents: dict[str, str | None] = {}
    for index, name in zip(joints, names):
        ancestor = parent_of.get(index)
        while ancestor is not None and ancestor not in joint_set:
            ancestor = parent_of.get(ancestor)
        parents[name] = None if ancestor is None else str(nodes[ancestor].get("name", ancestor))

    materials = [str(material.get("name", "")) for material in document.get("materials", [])]
    used: list[str] = []
    primitives = 0
    for mesh in document.get("meshes", []):
        for primitive in mesh.get("primitives", []):
            primitives += 1
            if "material" in primitive and primitive["material"] < len(materials):
                used.append(materials[primitive["material"]])

    return {
        "path": str(path),
        "bytes": path.stat().st_size,
        "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
        "generator": str((document.get("asset") or {}).get("generator", "")),
        "bones": names,
        "bone_parents": parents,
        "meshes": len(document.get("meshes", [])),
        "primitives": primitives,
        "materials": materials,
        "used_materials": sorted(set(used)),
        "images": len(document.get("images", [])),
        "textures": len(document.get("textures", [])),
        "animations": [str(animation.get("name", "")) for animation in document.get("animations", [])],
    }


def contract_problems(facts: dict[str, Any], contract: Contract | None = None) -> list[str]:
    """Every way the GLB departs from the 49-bone contract, as readable lines."""
    contract = contract or load_contract()
    problems: list[str] = []
    names = list(facts.get("bones", []))
    expected = set(contract.bones)

    if not names:
        problems.append("the skin has no joints")
    if len(names) != len(expected):
        problems.append(f"bone count is {len(names)}, expected {len(expected)}")
    duplicates = sorted({name for name in names if names.count(name) > 1})
    if duplicates:
        problems.append(f"duplicate bone names: {', '.join(duplicates)}")
    missing = sorted(expected - set(names))
    extra = sorted(set(names) - expected)
    if missing:
        problems.append(f"missing {len(missing)} bone(s): {', '.join(missing)}")
    if extra:
        problems.append(f"{len(extra)} unexpected bone(s): {', '.join(extra)}")
    if facts.get("primitives", 0) == 0:
        problems.append("the GLB has no mesh primitives")
    if facts.get("meshes", 0) == 0:
        problems.append("the GLB has no meshes")
    return problems


def parent_problems(facts: dict[str, Any], contract: Contract | None = None) -> list[str]:
    """Parent edges that disagree with the contract, for the ten added bones."""
    contract = contract or load_contract()
    parents = facts.get("bone_parents") or {}
    problems: list[str] = []
    for bone in contract.additions:
        expected = contract.parents.get(bone)
        actual = parents.get(bone)
        if bone not in parents:
            continue
        if actual != expected:
            problems.append(f"{bone} parent is {actual!r}, expected {expected!r}")
    return problems


def format_problems(problems: list[str], limit: int = 12) -> str:
    shown = problems[:limit]
    lines = [f"  - {problem}" for problem in shown]
    if len(problems) > limit:
        lines.append(f"  - ... and {len(problems) - limit} more")
    return "\n".join(lines)


def summarise(facts: dict[str, Any]) -> str:
    return (
        f"bones={len(facts.get('bones', []))} meshes={facts.get('meshes', 0)} "
        f"primitives={facts.get('primitives', 0)} materials={len(facts.get('materials', []))} "
        f"images={facts.get('images', 0)} animations={len(facts.get('animations', []))}"
    )
