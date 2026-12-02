#!/usr/bin/env python3
"""Verify an exported Vera Detail 49 GLB against the current 39-bone asset.

This verifier does not need Blender. It reads the two GLBs directly and checks:

  * source bones are the current 39 and detail bones are the expected 49;
  * the detail hierarchy reparents only the shoulders;
  * all original bone rest heads are unchanged;
  * mesh vertex positions are unchanged at rest;
  * the ten armor parts are 100% on their clavicle;
  * the 124 skirt parts use the Detail 49 side/height weights;
  * every non-armor, non-skirt mesh keeps its original weights.

It does not prove skinning motion in an engine. It is the rest-pose and weight
gate that should run immediately after the Blender export and before Godot or
Unreal import.

Usage:

    python3 scripts/vera_detail_49_verify.py \
      --source vera_bishop/limbs/godot_project/assets/characters/vera_sorceress.glb \
      --detail path/to/vera_sorceress_detail49.glb

Exit status is 0 only when every check passes.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
# The Blender script lives beside this file. Importing it is safe without bpy:
# all bpy imports in that module are inside Blender-only functions.
sys.path.insert(0, str(ROOT))
sys.path.insert(0, str(Path(__file__).resolve().parent))
from vera_detail_49_blender import (  # noqa: E402
    ARMOR_PARTS,
    CURRENT_BONES,
    DETAIL_BONES,
    EXPECTED_HEADS,
    NEW_BONES,
    NEW_BONE_NAMES,
    skirt_weights,
)

from vera_bishop.tools.extend_rig import (  # noqa: E402
    accessor_data,
    global_matrices,
    node_index,
    parent_map,
    part_vertices,
    read_glb,
)

#: One bad export can break every skirt panel; print a sample, not the wall.
MAX_REPORTED = 20


def _skin_joint_names(document: dict[str, Any]) -> list[str]:
    skin = document.get("skins", [{}])[0]
    return [document["nodes"][index].get("name", "") for index in skin.get("joints", [])]


def _mesh_names(document: dict[str, Any]) -> list[str]:
    return [
        node.get("name", "")
        for node in document.get("nodes", [])
        if "mesh" in node and node.get("name")
    ]


def _parents(document: dict[str, Any]) -> dict[str, str | None]:
    names = {index: node.get("name", "") for index, node in enumerate(document["nodes"])}
    parents = parent_map(document)
    return {
        names[index]: names.get(parent, "") or None
        for index, parent in parents.items()
    }


def _heads(document: dict[str, Any]) -> dict[str, tuple[float, float, float]]:
    """Global rest head of every node, in the asset's Z-up space.

    ``global_matrices`` returns flat column-major 4x4 matrices, so the
    translation is at 12, 13, 14. Every bone node carries the bone head as its
    origin, which is how ``extend_rig`` builds the skeleton.
    """
    world = global_matrices(document)
    names = node_index(document)
    return {
        name: (world[index][12], world[index][13], world[index][14])
        for name, index in names.items()
        if index < len(world)
    }


def _weights_for_mesh(
    document: dict[str, Any], binary: bytearray, mesh_name: str
) -> list[dict[str, float]]:
    names = node_index(document)
    index = names[mesh_name]
    node = document["nodes"][index]
    joint_names = _skin_joint_names(document)
    output: list[dict[str, float]] = []
    for primitive in document["meshes"][node["mesh"]]["primitives"]:
        attributes = primitive["attributes"]
        if "JOINTS_0" not in attributes or "WEIGHTS_0" not in attributes:
            raise ValueError(f"{mesh_name}: primitive has no skin weights")
        joints = accessor_data(document, binary, attributes["JOINTS_0"])
        weights = accessor_data(document, binary, attributes["WEIGHTS_0"])
        for vertex in range(len(weights) // 4):
            values: dict[str, float] = {}
            for influence in range(4):
                weight = weights[vertex * 4 + influence]
                slot = joints[vertex * 4 + influence]
                if weight <= 1e-7:
                    continue
                if slot >= len(joint_names):
                    raise ValueError(f"{mesh_name}: joint slot {slot} is outside the skin")
                bone = joint_names[slot]
                values[bone] = values.get(bone, 0.0) + weight
            output.append(values)
    return output


def _weights_close(
    left: dict[str, float], right: dict[str, float], tolerance: float = 2e-4
) -> bool:
    keys = set(left) | set(right)
    return all(abs(left.get(key, 0.0) - right.get(key, 0.0)) <= tolerance for key in keys)


def _weight_sum(weights: dict[str, float]) -> float:
    return sum(weights.values())


def _same_point(
    left: tuple[float, float, float],
    right: tuple[float, float, float],
    tolerance: float = 1e-4,
) -> bool:
    return all(abs(a - b) <= tolerance for a, b in zip(left, right))


def _expected_parents() -> dict[str, str]:
    expected = {
        "Clavicle_L": "Chest",
        "Clavicle_R": "Chest",
        "Shoulder_L": "Clavicle_L",
        "Shoulder_R": "Clavicle_R",
    }
    for side in ("L", "R"):
        for segment in range(4):
            expected[f"Skirt_{side}_{segment}"] = (
                "Pelvis" if segment == 0 else f"Skirt_{side}_{segment - 1}"
            )
    return expected


def verify(source_path: Path, detail_path: Path) -> dict[str, Any]:
    source_document, source_binary = read_glb(source_path)
    detail_document, detail_binary = read_glb(detail_path)
    problems: list[str] = []

    source_joints = _skin_joint_names(source_document)
    detail_joints = _skin_joint_names(detail_document)
    if set(source_joints) != set(CURRENT_BONES) or len(source_joints) != 39:
        problems.append(
            f"source skin is not the current 39-bone contract: {len(source_joints)} joints"
        )
    if set(detail_joints) != set(DETAIL_BONES) or len(detail_joints) != 49:
        problems.append(
            f"detail skin is not the expected 49-bone contract: {len(detail_joints)} joints"
        )

    source_meshes = _mesh_names(source_document)
    detail_meshes = _mesh_names(detail_document)
    if set(source_meshes) != set(detail_meshes):
        missing = sorted(set(source_meshes) - set(detail_meshes))
        extra = sorted(set(detail_meshes) - set(source_meshes))
        problems.append(f"mesh names differ; missing={missing}, extra={extra}")

    source_parents = _parents(source_document)
    detail_parents = _parents(detail_document)
    for name, expected_parent in _expected_parents().items():
        if detail_parents.get(name) != expected_parent:
            problems.append(
                f"{name} parent is {detail_parents.get(name)!r}, expected {expected_parent!r}"
            )

    # Every original hierarchy edge except the deliberately changed shoulders
    # must still be identical.
    for name in CURRENT_BONES:
        if name in {"Shoulder_L", "Shoulder_R"}:
            continue
        if source_parents.get(name) != detail_parents.get(name):
            problems.append(
                f"{name} parent changed from {source_parents.get(name)!r} "
                f"to {detail_parents.get(name)!r}"
            )

    source_heads = _heads(source_document)
    detail_heads = _heads(detail_document)
    for name in CURRENT_BONES:
        if name not in source_heads or name not in detail_heads:
            problems.append(f"missing rest head for {name}")
            continue
        if not _same_point(source_heads[name], detail_heads[name]):
            problems.append(
                f"{name} rest head moved from {source_heads[name]} to {detail_heads[name]}"
            )
    for name, _parent, head, _tail in NEW_BONES:
        if name not in detail_heads:
            problems.append(f"missing detail rest head for {name}")
        elif not _same_point(detail_heads[name], head):
            problems.append(f"{name} rest head is {detail_heads[name]}, expected {head}")

    source_vertex_cache: dict[str, list[tuple[float, float, float]]] = {}
    detail_vertex_cache: dict[str, list[tuple[float, float, float]]] = {}

    for mesh_name in source_meshes:
        if mesh_name not in detail_meshes:
            continue
        source_vertices = part_vertices(source_document, source_binary, mesh_name)
        detail_vertices = part_vertices(detail_document, detail_binary, mesh_name)
        source_vertex_cache[mesh_name] = source_vertices
        detail_vertex_cache[mesh_name] = detail_vertices
        if len(source_vertices) != len(detail_vertices):
            problems.append(
                f"{mesh_name}: vertex count changed from {len(source_vertices)} "
                f"to {len(detail_vertices)}"
            )
            continue
        for index, (left, right) in enumerate(zip(source_vertices, detail_vertices)):
            if not _same_point(left, right):
                problems.append(f"{mesh_name}: vertex {index} moved at rest")
                break

    armor_names = {part for parts in ARMOR_PARTS.values() for part in parts}
    skirt_names = {name for name in detail_meshes if "skirt" in name.lower()}
    if len(armor_names) != 10:
        problems.append(f"armor contract has {len(armor_names)} parts, expected 10")
    if len(skirt_names) != 124:
        problems.append(f"detail has {len(skirt_names)} skirt meshes, expected 124")

    for mesh_name in source_meshes:
        if mesh_name not in detail_meshes:
            continue
        source_weights = _weights_for_mesh(source_document, source_binary, mesh_name)
        detail_weights = _weights_for_mesh(detail_document, detail_binary, mesh_name)

        if mesh_name in armor_names:
            expected_bone = next(
                bone for bone, parts in ARMOR_PARTS.items() if mesh_name in parts
            )
            for index, weights in enumerate(detail_weights):
                if set(weights) != {expected_bone}:
                    problems.append(
                        f"{mesh_name}: vertex {index} armour groups are {weights}, "
                        f"expected only {expected_bone}"
                    )
                    break
                if abs(_weight_sum(weights) - 1.0) > 2e-4:
                    problems.append(f"{mesh_name}: vertex {index} armour weight does not sum to 1")
                    break
            continue

        if mesh_name in skirt_names:
            positions = detail_vertex_cache.get(mesh_name, [])
            for index, weights in enumerate(detail_weights):
                if len(weights) > 3:
                    problems.append(
                        f"{mesh_name}: vertex {index} has {len(weights)} influences, maximum 3"
                    )
                    break
                if abs(_weight_sum(weights) - 1.0) > 2e-4:
                    problems.append(f"{mesh_name}: vertex {index} skirt weight does not sum to 1")
                    break
                if index >= len(positions):
                    problems.append(f"{mesh_name}: no vertex position for weight {index}")
                    break
                side = "L" if positions[index][0] < 0.0 else "R"
                expected = skirt_weights(positions[index][2], side)
                if not _weights_close(weights, expected):
                    problems.append(
                        f"{mesh_name}: vertex {index} skirt weights are {weights}, "
                        f"expected {expected}"
                    )
                    break
                if any(f"Skirt_L_" in bone for bone in weights) and any(
                    f"Skirt_R_" in bone for bone in weights
                ):
                    problems.append(f"{mesh_name}: vertex {index} crosses skirt sides")
                    break
            continue

        if len(source_weights) != len(detail_weights):
            problems.append(
                f"{mesh_name}: weight count changed from {len(source_weights)} "
                f"to {len(detail_weights)}"
            )
            continue
        for index, (left, right) in enumerate(zip(source_weights, detail_weights)):
            if not _weights_close(left, right):
                problems.append(
                    f"{mesh_name}: vertex {index} weights changed from {left} to {right}"
                )
                break

    return {
        "ok": not problems,
        "problems": problems,
        "source_bones": len(source_joints),
        "detail_bones": len(detail_joints),
        "meshes": len(source_meshes),
        "armor_meshes": len(armor_names),
        "skirt_meshes": len(skirt_names),
        "source": str(source_path),
        "detail": str(detail_path),
    }


def self_test() -> None:
    if len(CURRENT_BONES) != 39:
        raise AssertionError("current bone contract is not 39")
    if len(DETAIL_BONES) != 49:
        raise AssertionError("detail bone contract is not 49")
    if len(set(NEW_BONE_NAMES)) != 10:
        raise AssertionError("detail bone additions are not unique")
    for z in (1.0564, 1.035, 1.020, 1.005, 1.000, 0.800, 0.400, 0.200, 0.1986):
        for side in ("L", "R"):
            weights = skirt_weights(z, side)
            if abs(sum(weights.values()) - 1.0) > 1e-8:
                raise AssertionError(f"bad skirt weight sum at z={z}")
            if len(weights) > 3:
                raise AssertionError(f"too many skirt influences at z={z}")
    print("DETAIL_49_VERIFY_SELF_TEST OK")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verify a Vera Detail 49 GLB.")
    parser.add_argument("--source", type=Path, help="current 39-bone GLB")
    parser.add_argument("--detail", type=Path, help="exported 49-bone GLB")
    parser.add_argument("--json", action="store_true", help="print the full report as JSON")
    parser.add_argument("--self-test", action="store_true", help="run pure checks only")
    args = parser.parse_args(argv)

    if args.self_test:
        self_test()
        return 0
    if args.source is None or args.detail is None:
        parser.error("--source and --detail are required unless --self-test is used")
    try:
        report = verify(args.source, args.detail)
    except Exception as exc:
        print(f"DETAIL_49_VERIFY_ERROR {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1

    if args.json:
        print(json.dumps(report, indent=2))
    else:
        print(
            f"DETAIL_49_VERIFY source_bones={report['source_bones']} "
            f"detail_bones={report['detail_bones']} meshes={report['meshes']} "
            f"armor={report['armor_meshes']} skirt={report['skirt_meshes']}"
        )
        problems = report["problems"]
        for problem in problems[:MAX_REPORTED]:
            print(f"FAIL {problem}")
        if len(problems) > MAX_REPORTED:
            print(f"FAIL ... and {len(problems) - MAX_REPORTED} more problems (--json for all)")
        if not problems:
            print("OK")
    return 0 if report["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
