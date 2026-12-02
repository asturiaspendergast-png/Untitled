#!/usr/bin/env python3
"""Vera Detail 49 — Blender bone-addition and weighting script.

This script implements docs/VERA_DETAIL_49.md. It adds two clavicles and eight
skirt bones to a *copy* of Vera's current 39-bone armature, reweights the five
armor parts per side to the clavicles, and smooth-weights the 124 skirt parts to
four-segment skirt chains.

It deliberately does not modify:

  * vera_sorceress.glb
  * vera_avatar.gd
  * main.tscn
  * rig.py
  * the current 39-bone tests or verifier

Run the pure checks without Blender:

    python3 scripts/vera_detail_49_blender.py --self-test

Run in Blender:

    blender --background --python scripts/vera_detail_49_blender.py -- \
      --input path/to/vera_source.blend \
      --blend-out path/to/vera_sorceress_detail49.blend \
      --glb-out path/to/vera_sorceress_detail49.glb

The input may be a .blend file or a .glb/.gltf file. A .blend is preferred:
it preserves the existing armature and material setup. The script refuses to
overwrite an existing output unless --force is supplied.

The asset space is the source GLB's Z-up space. The script validates the
armature's rest heads against that space and stops if the input has been
imported with a different up-axis or scale. Do not bypass that check; fix the
import or apply the armature transform first.
"""
from __future__ import annotations

import argparse
import math
import re
import sys
from collections import defaultdict
from pathlib import Path
from typing import Any, Iterable

# ---------------------------------------------------------------------------
# Contract constants

CURRENT_BONES: tuple[str, ...] = (
    "RigRoot", "Pelvis", "Spine", "Chest", "Neck", "Head",
    "Shoulder_L", "Elbow_L", "Hand_L",
    "Shoulder_R", "Elbow_R", "Hand_R",
    "Hip_L", "Knee_L", "Ankle_L", "Foot_L",
    "Hip_R", "Knee_R", "Ankle_R", "Foot_R",
    "Staff", "StaffTop",
    "Jaw", "Mouth_L", "Mouth_R", "Eye_L", "Eye_R", "Brow_L", "Brow_R",
    "Finger_L_0", "Finger_L_1", "Finger_L_2", "Finger_L_3",
    "Finger_R_0", "Finger_R_1", "Finger_R_2", "Finger_R_3",
    "Thumb_L", "Thumb_R",
)

# name, parent, head, tail — asset Z-up coordinates.
NEW_BONES: tuple[tuple[str, str, tuple[float, float, float], tuple[float, float, float]], ...] = (
    ("Clavicle_L", "Chest", (-0.020, 0.005, 1.380), (-0.135, 0.005, 1.380)),
    ("Clavicle_R", "Chest", (+0.020, 0.005, 1.380), (+0.135, 0.005, 1.380)),
    ("Skirt_L_0", "Pelvis", (-0.155, -0.118, 1.035), (-0.155, -0.118, 0.82625)),
    ("Skirt_L_1", "Skirt_L_0", (-0.155, -0.118, 0.82625), (-0.155, -0.118, 0.61750)),
    ("Skirt_L_2", "Skirt_L_1", (-0.155, -0.118, 0.61750), (-0.155, -0.118, 0.40875)),
    ("Skirt_L_3", "Skirt_L_2", (-0.155, -0.118, 0.40875), (-0.155, -0.118, 0.20000)),
    ("Skirt_R_0", "Pelvis", (+0.155, -0.118, 1.035), (+0.155, -0.118, 0.82625)),
    ("Skirt_R_1", "Skirt_R_0", (+0.155, -0.118, 0.82625), (+0.155, -0.118, 0.61750)),
    ("Skirt_R_2", "Skirt_R_1", (+0.155, -0.118, 0.61750), (+0.155, -0.118, 0.40875)),
    ("Skirt_R_3", "Skirt_R_2", (+0.155, -0.118, 0.40875), (+0.155, -0.118, 0.20000)),
)

NEW_BONE_NAMES: tuple[str, ...] = tuple(spec[0] for spec in NEW_BONES)
DETAIL_BONES: tuple[str, ...] = CURRENT_BONES + NEW_BONE_NAMES

# The five rigid armor parts per side. L_upper_arm and L_cuff are intentionally
# absent: they carry real shoulder/elbow and hand/elbow blends.
ARMOR_PARTS: dict[str, tuple[str, ...]] = {
    "Clavicle_L": (
        "L_shoulder", "L_pauldron", "L_pauldron_gem",
        "L_pauldron_trim_1", "L_pauldron_trim_2",
    ),
    "Clavicle_R": (
        "R_shoulder", "R_pauldron", "R_pauldron_gem",
        "R_pauldron_trim_1", "R_pauldron_trim_2",
    ),
}

EXPECTED_HEADS: dict[str, tuple[float, float, float]] = {
    "Pelvis": (0.0, 0.015, 0.980),
    "Shoulder_L": (-0.135, 0.005, 1.380),
    "Shoulder_R": (+0.135, 0.005, 1.380),
}

Z_TOP = 1.035
Z_HEM = 0.200
Z_SPAN = Z_TOP - Z_HEM
PELVIS_LO = 1.005
PELVIS_HI = 1.035
EXPECTED_SKIRT_PARTS = 124
SPACE_TOLERANCE = 0.02
# Vertex groups are float32 in Blender, so a sum that is exactly 1.0 in float64
# reads back as 1.0000000298. The specification accepts 1.0 +/- 1e-5.
WEIGHT_SUM_TOLERANCE = 1e-5


# ---------------------------------------------------------------------------
# Pure weight rules

def skirt_weights(z: float, side: str) -> dict[str, float]:
    """Return the Detail 49 skirt weights for one vertex height.

    Two skirt bones below the waist blend; the 3 cm waist blend adds Pelvis, so
    the maximum influence count is three. The result is normalized.
    """
    if side not in ("L", "R"):
        raise ValueError(f"side must be 'L' or 'R', got {side!r}")

    if z >= Z_TOP:
        skirt = {f"Skirt_{side}_0": 1.0}
    elif z <= Z_HEM:
        skirt = {f"Skirt_{side}_3": 1.0}
    else:
        t = max(0.0, min(1.0, (Z_TOP - z) / Z_SPAN))
        u = t * 4.0
        if u >= 3.0:
            skirt = {f"Skirt_{side}_3": 1.0}
        else:
            index = int(u)
            fraction = u - index
            skirt = {
                f"Skirt_{side}_{index}": 1.0 - fraction,
                f"Skirt_{side}_{index + 1}": fraction,
            }

    # Continuous waist blend: pure skirt at PELVIS_LO, pure Pelvis at PELVIS_HI.
    blend = max(0.0, min(1.0, (z - PELVIS_LO) / (PELVIS_HI - PELVIS_LO)))
    weights = {
        bone: (1.0 - blend) * weight
        for bone, weight in skirt.items()
        if (1.0 - blend) * weight > 1e-12
    }
    if blend > 1e-12:
        weights["Pelvis"] = weights.get("Pelvis", 0.0) + blend

    total = sum(weights.values())
    if total <= 0.0:
        raise ValueError(f"no skirt weight at z={z}")
    return {bone: weight / total for bone, weight in weights.items()}


def validate_weights(weights: dict[str, float], *, max_influences: int = 3) -> None:
    if not weights:
        raise ValueError("empty weight set")
    if len(weights) > max_influences:
        raise ValueError(f"{len(weights)} influences exceeds {max_influences}: {weights}")
    if any(weight < -1e-12 for weight in weights.values()):
        raise ValueError(f"negative weight: {weights}")
    total = sum(weights.values())
    if abs(total - 1.0) > WEIGHT_SUM_TOLERANCE:
        raise ValueError(f"weights sum to {total}, not 1: {weights}")


# ---------------------------------------------------------------------------
# CLI

def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    if argv is None:
        argv = sys.argv[1:]
    if "--" in argv:
        argv = argv[argv.index("--") + 1:]

    parser = argparse.ArgumentParser(
        description="Add Vera Detail 49 clavicles and skirt chains to a Blender armature."
    )
    parser.add_argument("--input", type=Path, help="source .blend or .glb/.gltf")
    parser.add_argument("--blend-out", type=Path, help="output .blend")
    parser.add_argument("--glb-out", type=Path, help="output .glb")
    parser.add_argument("--force", action="store_true", help="overwrite existing outputs")
    parser.add_argument("--self-test", action="store_true", help="run pure checks without Blender")
    parser.add_argument(
        "--expect-skirt-parts", type=int, default=EXPECTED_SKIRT_PARTS,
        help=f"expected skirt mesh object count (default {EXPECTED_SKIRT_PARTS})",
    )
    args = parser.parse_args(argv)

    if args.self_test:
        return args
    if args.input is None:
        parser.error("--input is required unless --self-test is used")
    if args.blend_out is None and args.glb_out is None:
        parser.error("at least one of --blend-out or --glb-out is required")
    return args


# ---------------------------------------------------------------------------
# Blender-only implementation

def _guard_output(path: Path | None, input_path: Path, force: bool) -> None:
    if path is None:
        return
    if path.resolve() == input_path.resolve():
        raise RuntimeError(f"output must not overwrite the input: {path}")
    if path.exists() and not force:
        raise RuntimeError(f"output exists; pass --force after backing it up: {path}")


def _load_input(path: Path) -> None:
    import bpy  # type: ignore

    suffix = path.suffix.lower()
    if suffix == ".blend":
        bpy.ops.wm.open_mainfile(filepath=str(path))
    elif suffix in (".glb", ".gltf"):
        bpy.ops.wm.read_factory_settings(use_empty=True)
        bpy.ops.import_scene.gltf(filepath=str(path))
    else:
        raise RuntimeError(f"unsupported input suffix {suffix!r}; use .blend, .glb or .gltf")


def _find_armature() -> Any:
    import bpy  # type: ignore

    candidates = []
    for obj in bpy.data.objects:
        if obj.type != "ARMATURE":
            continue
        names = {bone.name for bone in obj.data.bones}
        if {"Pelvis", "Shoulder_L", "Shoulder_R"}.issubset(names):
            candidates.append(obj)
    if len(candidates) != 1:
        names = [obj.name for obj in candidates]
        raise RuntimeError(f"expected exactly one Vera armature, found {len(candidates)}: {names}")
    return candidates[0]


def _check_current_armature(arm: Any) -> None:
    names = {bone.name for bone in arm.data.bones}
    expected = set(CURRENT_BONES)
    missing = sorted(expected - names)
    extra = sorted(names - expected)
    if missing or extra:
        raise RuntimeError(
            "input is not the current 39-bone Vera armature; "
            f"missing={missing}, extra={extra}"
        )
    if len(names) != len(CURRENT_BONES):
        raise RuntimeError(f"expected {len(CURRENT_BONES)} bones, found {len(names)}")


def _check_space(arm: Any) -> None:
    from mathutils import Vector  # type: ignore

    problems = []
    for name, expected in EXPECTED_HEADS.items():
        if name not in arm.data.bones:
            problems.append(f"missing {name}")
            continue
        actual = arm.data.bones[name].head_local
        distance = (actual - Vector(expected)).length
        if distance > SPACE_TOLERANCE:
            problems.append(
                f"{name} head is {tuple(round(v, 4) for v in actual)}, "
                f"expected {expected} (distance {distance:.4f} m)"
            )
    if problems:
        raise RuntimeError(
            "armature space does not match the Z-up Detail 49 source; "
            "import with the source orientation and 1.0 scale, or apply the "
            "armature transform first. " + "; ".join(problems)
        )


def _fix_import_space(arm: Any) -> bool:
    """Undo the glTF importer's Y-up conversion when the input file is Z-up.

    The current asset is authored Z-up and exported with ``export_yup=False``,
    so a spec-conformant glTF importer lays it on its back. Rotating the
    armature and every mesh datablock by -90 degrees about X restores asset
    space without touching a weight or a bone name. Returns True when it
    rotated something.
    """
    import bpy  # type: ignore
    from mathutils import Matrix, Vector  # type: ignore

    expected = Vector(EXPECTED_HEADS["Pelvis"])
    actual = arm.data.bones["Pelvis"].head_local
    if (actual - expected).length <= SPACE_TOLERANCE:
        return False

    rotation = Matrix.Rotation(math.radians(-90.0), 4, "X")
    if (rotation @ actual - expected).length > SPACE_TOLERANCE:
        # Not the Y-up conversion; let _check_space report what it actually is.
        return False

    # A rigid rotation about the world origin only lines up if every imported
    # object sits at the identity, which is how a skinned glTF arrives. If that
    # ever stops being true, the mesh data and the armature could rotate apart.
    for obj in bpy.data.objects:
        if obj.type in {"ARMATURE", "MESH"} and obj.matrix_world != Matrix.Identity(4):
            raise RuntimeError(
                f"{obj.name} has a non-identity transform; fix the import space "
                "by hand before running this pass"
            )

    _object_mode()
    arm.select_set(True)
    bpy.context.view_layer.objects.active = arm
    if hasattr(arm.data, "transform"):
        arm.data.transform(rotation)
    else:
        bpy.ops.object.mode_set(mode="EDIT")
        for bone in arm.data.edit_bones:
            bone.matrix = rotation @ bone.matrix
        bpy.ops.object.mode_set(mode="OBJECT")

    # Rotating the rest data leaves the imported pose behind by the same amount,
    # and the armature modifier then deforms the mesh by that difference. Clearing
    # the pose makes pose == rest, so the modifier is identity at rest and the
    # exporter writes the authored geometry instead of a rotated one.
    for pose_bone in arm.pose.bones:
        pose_bone.matrix_basis = Matrix.Identity(4)

    for obj in bpy.data.objects:
        if obj.type != "MESH":
            continue
        if hasattr(obj.data, "transform"):
            obj.data.transform(rotation)
        else:
            for vertex in obj.data.vertices:
                vertex.co = rotation @ vertex.co
    return True


def _object_mode() -> None:
    import bpy  # type: ignore

    if bpy.context.object is not None and bpy.context.object.mode != "OBJECT":
        bpy.ops.object.mode_set(mode="OBJECT")


def _add_detail_bones(arm: Any) -> None:
    import bpy  # type: ignore
    from mathutils import Vector  # type: ignore

    existing = {bone.name for bone in arm.data.bones}
    clashes = sorted(set(NEW_BONE_NAMES) & existing)
    if clashes:
        raise RuntimeError(f"detail bones already exist: {clashes}")

    _object_mode()
    bpy.context.view_layer.objects.active = arm
    arm.select_set(True)
    bpy.ops.object.mode_set(mode="EDIT")
    edit_bones = arm.data.edit_bones

    for name, parent_name, head, tail in NEW_BONES:
        if parent_name not in edit_bones:
            raise RuntimeError(f"parent {parent_name!r} for {name!r} is missing")
        bone = edit_bones.new(name)
        bone.head = Vector(head)
        bone.tail = Vector(tail)
        bone.parent = edit_bones[parent_name]
        bone.use_connect = False
        bone.use_deform = True
        bone.roll = 0.0

    # Reparent after the clavicles exist, preserving the shoulders' rest heads
    # and tails. use_connect must stay false or Blender would snap the head.
    for side in ("L", "R"):
        shoulder = edit_bones[f"Shoulder_{side}"]
        head = shoulder.head.copy()
        tail = shoulder.tail.copy()
        shoulder.parent = edit_bones[f"Clavicle_{side}"]
        shoulder.use_connect = False
        shoulder.head = head
        shoulder.tail = tail

    bpy.ops.object.mode_set(mode="OBJECT")


def _verify_hierarchy(arm: Any) -> None:
    names = {bone.name for bone in arm.data.bones}
    expected = set(DETAIL_BONES)
    missing = sorted(expected - names)
    extra = sorted(names - expected)
    if missing or extra:
        raise RuntimeError(f"detail bone mismatch; missing={missing}, extra={extra}")
    if len(names) != len(DETAIL_BONES):
        raise RuntimeError(f"expected {len(DETAIL_BONES)} bones, found {len(names)}")

    def parent_of(name: str) -> str | None:
        parent = arm.data.bones[name].parent
        return parent.name if parent else None

    expected_parents = {
        "Clavicle_L": "Chest",
        "Clavicle_R": "Chest",
        "Shoulder_L": "Clavicle_L",
        "Shoulder_R": "Clavicle_R",
        **{
            f"Skirt_L_{i}": "Pelvis" if i == 0 else f"Skirt_L_{i - 1}"
            for i in range(4)
        },
        **{
            f"Skirt_R_{i}": "Pelvis" if i == 0 else f"Skirt_R_{i - 1}"
            for i in range(4)
        },
    }
    for name, parent in expected_parents.items():
        if parent_of(name) != parent:
            raise RuntimeError(f"{name} parent is {parent_of(name)!r}, expected {parent!r}")


def _find_mesh(name: str) -> Any:
    import bpy  # type: ignore

    pattern = re.compile(re.escape(name) + r"(\.\d+)?$")
    candidates = []
    for obj in bpy.data.objects:
        if obj.type != "MESH":
            continue
        labels = (obj.name, obj.data.name if obj.data else "")
        if any(pattern.fullmatch(label) for label in labels if label):
            candidates.append(obj)
    unique = list({obj.name: obj for obj in candidates}.values())
    if len(unique) != 1:
        raise RuntimeError(f"expected one mesh object for {name!r}, found {[o.name for o in unique]}")
    return unique[0]


def _ensure_armature_modifier(obj: Any, arm: Any) -> None:
    for modifier in obj.modifiers:
        if modifier.type == "ARMATURE" and modifier.object == arm:
            return
    modifier = obj.modifiers.new(name="Armature", type="ARMATURE")
    modifier.object = arm


def _clear_groups(obj: Any) -> None:
    for group in list(obj.vertex_groups):
        obj.vertex_groups.remove(group)


def _weight_armor(arm: Any) -> list[str]:
    weighted = []
    for bone, parts in ARMOR_PARTS.items():
        for part in parts:
            obj = _find_mesh(part)
            _ensure_armature_modifier(obj, arm)
            _clear_groups(obj)
            group = obj.vertex_groups.new(name=bone)
            group.add(list(range(len(obj.data.vertices))), 1.0, "REPLACE")
            weighted.append(part)
    return weighted


def _weight_skirt(arm: Any) -> list[str]:
    import bpy  # type: ignore

    arm_inverse = arm.matrix_world.inverted()
    skirt_objects = []
    for obj in bpy.data.objects:
        if obj.type != "MESH":
            continue
        label = f"{obj.name} {obj.data.name if obj.data else ''}".lower()
        if "skirt" in label:
            skirt_objects.append(obj)
    if len(skirt_objects) != EXPECTED_SKIRT_PARTS:
        raise RuntimeError(
            f"expected {EXPECTED_SKIRT_PARTS} skirt mesh objects, "
            f"found {len(skirt_objects)}; pass --expect-skirt-parts only after "
            "checking the source import"
        )

    for obj in skirt_objects:
        _ensure_armature_modifier(obj, arm)
        weights_by_bone: dict[str, list[tuple[int, float]]] = defaultdict(list)
        for vertex in obj.data.vertices:
            position = arm_inverse @ obj.matrix_world @ vertex.co
            side = "L" if position.x < 0.0 else "R"
            weights = skirt_weights(position.z, side)
            validate_weights(weights)
            for bone, weight in weights.items():
                weights_by_bone[bone].append((vertex.index, weight))

        _clear_groups(obj)
        for bone in sorted(weights_by_bone):
            group = obj.vertex_groups.new(name=bone)
            for index, weight in weights_by_bone[bone]:
                group.add([index], weight, "REPLACE")
    return [obj.name for obj in skirt_objects]


def _group_name(obj: Any, group_index: int) -> str:
    return obj.vertex_groups[group_index].name


def _vertex_weights(obj: Any, vertex: Any) -> dict[str, float]:
    return {
        _group_name(obj, group.group): group.weight
        for group in vertex.groups
        if group.weight > 1e-8
    }


def _verify_weights(arm: Any, skirt_names: Iterable[str]) -> None:
    for bone, parts in ARMOR_PARTS.items():
        for part in parts:
            obj = _find_mesh(part)
            for vertex in obj.data.vertices:
                weights = _vertex_weights(obj, vertex)
                if set(weights) != {bone}:
                    raise RuntimeError(f"{part} vertex {vertex.index} has groups {weights}, expected {bone}")
                if abs(sum(weights.values()) - 1.0) > WEIGHT_SUM_TOLERANCE:
                    raise RuntimeError(f"{part} vertex {vertex.index} weights do not sum to 1")

    for name in skirt_names:
        obj = _find_mesh(name)
        for vertex in obj.data.vertices:
            weights = _vertex_weights(obj, vertex)
            validate_weights(weights)
            bones = set(weights)
            if any("Skirt_L_" in bone for bone in bones) and any("Skirt_R_" in bone for bone in bones):
                raise RuntimeError(f"{name} vertex {vertex.index} crosses skirt sides: {weights}")


def _verify_rest_heads(arm: Any) -> None:
    from mathutils import Vector  # type: ignore

    for name, expected in EXPECTED_HEADS.items():
        actual = arm.data.bones[name].head_local
        if (actual - Vector(expected)).length > SPACE_TOLERANCE:
            raise RuntimeError(f"{name} rest head moved: {tuple(actual)}")


def _repair_export_space(path: Path) -> None:
    """Put Blender's exported GLB back into the asset's Z-up space.

    Blender 4.4.3 writes bone nodes as authored but applies the Y-up conversion
    to mesh vertices, and writes inverse bind matrices that leave every joint
    with a residual rotation, so the GLB rests deformed. Undo the vertex
    rotation and rebuild the bind matrices from the joint rest transforms.

    The verifier is the gate: if a Blender version ever changes this behaviour,
    the result is reported as moved vertices rather than shipped silently.
    """
    import struct

    root = Path(__file__).resolve().parents[1]
    if str(root) not in sys.path:
        sys.path.insert(0, str(root))
    from vera_bishop.tools.extend_rig import (  # noqa: PLC0415
        accessor_offset,
        global_matrices,
        invert,
        read_glb,
        write_glb,
    )

    document, binary = read_glb(path)
    angle = math.radians(-90.0)
    cos, sin = math.cos(angle), math.sin(angle)
    for node in document["nodes"]:
        if "mesh" not in node:
            continue
        for primitive in document["meshes"][node["mesh"]]["primitives"]:
            for key in ("POSITION", "NORMAL", "TANGENT"):
                index = primitive["attributes"].get(key)
                if index is None:
                    continue
                accessor = document["accessors"][index]
                view = document["bufferViews"][accessor["bufferView"]]
                if view.get("byteStride") is not None:
                    raise RuntimeError(f"{key} is interleaved; cannot repair in place")
                width = 4 if key == "TANGENT" else 3
                start = accessor_offset(document, index)
                for vertex in range(accessor["count"]):
                    offset = start + vertex * width * 4
                    values = struct.unpack_from(f"<{width}f", binary, offset)
                    x, y, z = values[0], values[1], values[2]
                    rotated = (x, y * cos - z * sin, y * sin + z * cos)
                    if width == 4:
                        struct.pack_into("<4f", binary, offset, *rotated, values[3])
                    else:
                        struct.pack_into("<3f", binary, offset, *rotated)

    skin = document["skins"][0]
    world = global_matrices(document)
    matrices: list[float] = []
    for joint in skin["joints"]:
        matrices.extend(invert(world[joint]))
    binary.extend(b"\x00" * (-len(binary) % 4))
    offset = len(binary)
    binary.extend(struct.pack(f"<{len(matrices)}f", *matrices))
    document["bufferViews"].append(
        {"buffer": 0, "byteOffset": offset, "byteLength": len(matrices) * 4})
    document["accessors"].append({
        "bufferView": len(document["bufferViews"]) - 1,
        "componentType": 5126,
        "count": len(skin["joints"]),
        "type": "MAT4",
    })
    skin["inverseBindMatrices"] = len(document["accessors"]) - 1
    document["buffers"][0]["byteLength"] = len(binary)
    write_glb(path, document, binary)
    print(f"REPAIRED_EXPORT_SPACE joints={len(skin['joints'])}")


def _write_outputs(args: argparse.Namespace) -> None:
    import bpy  # type: ignore

    if args.blend_out is not None:
        args.blend_out.parent.mkdir(parents=True, exist_ok=True)
        bpy.ops.wm.save_as_mainfile(filepath=str(args.blend_out), check_existing=False)
        print(f"BLEND_OUT {args.blend_out}")

    if args.glb_out is not None:
        args.glb_out.parent.mkdir(parents=True, exist_ok=True)
        bpy.ops.object.select_all(action="DESELECT")
        for obj in bpy.data.objects:
            if obj.type in {"ARMATURE", "MESH"}:
                obj.select_set(True)
        armatures = [obj for obj in bpy.data.objects if obj.type == "ARMATURE"]
        if len(armatures) != 1:
            raise RuntimeError(f"expected one armature for export, found {len(armatures)}")
        bpy.context.view_layer.objects.active = armatures[0]
        bpy.ops.export_scene.gltf(
            filepath=str(args.glb_out),
            export_format="GLB",
            use_selection=True,
            export_yup=False,
            export_animations=False,
            export_skins=True,
            export_def_bones=False,
        )
        _repair_export_space(args.glb_out)
        print(f"GLB_OUT {args.glb_out}")


def run_blender(args: argparse.Namespace) -> None:
    import bpy  # type: ignore

    if bpy.app.version < (4, 0, 0):
        raise RuntimeError(f"Blender 4.0+ required, found {bpy.app.version_string}")

    input_path: Path = args.input
    _guard_output(args.blend_out, input_path, args.force)
    _guard_output(args.glb_out, input_path, args.force)

    _load_input(input_path)
    arm = _find_armature()
    _check_current_armature(arm)
    if _fix_import_space(arm):
        print("IMPORT_SPACE rotated -90 X to restore Z-up asset space")
    _check_space(arm)

    _add_detail_bones(arm)
    _verify_hierarchy(arm)
    armor = _weight_armor(arm)
    skirt = _weight_skirt(arm)
    _verify_weights(arm, skirt)
    _verify_rest_heads(arm)

    print(
        f"VERA_DETAIL_49 bones={len(arm.data.bones)} "
        f"armor_parts={len(armor)} skirt_parts={len(skirt)}"
    )
    _write_outputs(args)


# ---------------------------------------------------------------------------
# Self-test

def self_test() -> None:
    assert len(CURRENT_BONES) == 39, len(CURRENT_BONES)
    assert len(NEW_BONES) == 10, len(NEW_BONES)
    assert len(DETAIL_BONES) == 49, len(DETAIL_BONES)
    assert len(set(DETAIL_BONES)) == 49
    assert not set(NEW_BONE_NAMES) & set(CURRENT_BONES)
    assert len(ARMOR_PARTS) == 2
    assert all(len(parts) == 5 for parts in ARMOR_PARTS.values())
    assert len({part for parts in ARMOR_PARTS.values() for part in parts}) == 10

    samples = (1.0564, 1.035, 1.020, 1.005, 1.000, 0.800, 0.400, 0.200, 0.1986)
    for side in ("L", "R"):
        for z in samples:
            weights = skirt_weights(z, side)
            validate_weights(weights)
            if any("Skirt_L_" in bone for bone in weights) and any(
                "Skirt_R_" in bone for bone in weights
            ):
                raise AssertionError(f"cross-side weights at z={z}: {weights}")

    top = skirt_weights(1.035, "L")
    if set(top) != {"Pelvis"}:
        raise AssertionError(f"waist anchor is not pure pelvis: {top}")
    hem = skirt_weights(0.200, "L")
    if set(hem) != {"Skirt_L_3"}:
        raise AssertionError(f"hem is not pure Skirt_L_3: {hem}")

    maximum = 0
    for step in range(1900, 10601):
        z = step / 10000.0
        for side in ("L", "R"):
            weights = skirt_weights(z, side)
            validate_weights(weights)
            maximum = max(maximum, len(weights))
    if maximum > 3:
        raise AssertionError(f"maximum influence count is {maximum}, expected <= 3")

    print(
        f"SELF_TEST OK current_bones={len(CURRENT_BONES)} "
        f"detail_bones={len(DETAIL_BONES)} max_skirt_influences={maximum}"
    )


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    if args.self_test:
        self_test()
        return 0
    try:
        run_blender(args)
    except Exception as exc:  # Blender's background mode benefits from a clear message.
        print(f"VERA_DETAIL_49_ERROR {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
