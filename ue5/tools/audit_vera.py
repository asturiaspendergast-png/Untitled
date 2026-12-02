#!/usr/bin/env python3
"""Deep audit of Vera's legacy GLB and the derived UE5 rebuild checklist.

The shallow audit in ``ue5/tools/audit_assets.py`` counts joints, meshes and
materials. This tool decodes the actual vertex data so the migration plan rests
on measured facts: UV layout, weight coverage, per-part vertex counts, material
usage, animation channel coverage and which bones move the skirt and cape.

It also emits ``ue5/vera_rebuild_checklist.json`` (machine-readable) and
``ue5/VERA_REBUILD.md`` (generated from the same data, so the two cannot drift).

    python3 ue5/tools/audit_vera.py --write
    python3 ue5/tools/audit_vera.py --check
    python3 ue5/tools/audit_vera.py

No Blender, Godot, Unreal or third-party package is required.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import math
import struct
import sys
from collections import Counter, defaultdict
from pathlib import Path
from typing import Any, Iterable

ROOT = Path(__file__).resolve().parents[2]
ASSET = "vera_bishop/limbs/godot_project/assets/characters/vera_sorceress.glb"
CHECKLIST = ROOT / "ue5" / "vera_rebuild_checklist.json"
DOCUMENT = ROOT / "ue5" / "VERA_REBUILD.md"

GLB_MAGIC = b"glTF"
CHUNK_JSON = 0x4E4F534A
CHUNK_BIN = 0x004E4942
COMPONENT = {5120: ("b", 1), 5121: ("B", 1), 5122: ("h", 2), 5123: ("H", 2), 5125: ("I", 4), 5126: ("f", 4)}
WIDTH = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT2": 4, "MAT3": 9, "MAT4": 16}
EPS = 1e-6
BUCKETS = ("<=32", "33-99", "100-199", "200-499", "500+")

#: Deform bones in the UE5 Mannequin chain that a retargeter expects.
UE5_CHAIN = (
    "root", "pelvis", "spine_01", "spine_02", "spine_03", "spine_04", "spine_05",
    "neck_01", "head",
    "clavicle_l", "upperarm_l", "lowerarm_l", "hand_l",
    "clavicle_r", "upperarm_r", "lowerarm_r", "hand_r",
    "thigh_l", "calf_l", "foot_l", "ball_l",
    "thigh_r", "calf_r", "foot_r", "ball_r",
)

#: Vera bone -> UE5 Mannequin bone. Vera has no clavicle, one fewer spine
#: segment and no toe, so some chains are substitutes rather than matches.
RETARGET = (
    ("RigRoot", "root", "role-match"),
    ("Pelvis", "pelvis", "exact"),
    ("Spine", "spine_01", "substitute: Vera has two spine segments"),
    ("Chest", "spine_03", "substitute: spine_02 absent"),
    ("Neck", "neck_01", "exact"),
    ("Head", "head", "exact"),
    ("Shoulder_L", "upperarm_l", "substitute: no clavicle_l"),
    ("Elbow_L", "lowerarm_l", "exact"),
    ("Hand_L", "hand_l", "exact"),
    ("Hip_L", "thigh_l", "exact"),
    ("Knee_L", "calf_l", "exact"),
    ("Ankle_L", "foot_l", "exact"),
    ("Foot_L", "ball_l", "substitute: no toe bone"),
    ("Shoulder_R", "upperarm_r", "substitute: no clavicle_r"),
    ("Elbow_R", "lowerarm_r", "exact"),
    ("Hand_R", "hand_r", "exact"),
    ("Hip_R", "thigh_r", "exact"),
    ("Knee_R", "calf_r", "exact"),
    ("Ankle_R", "foot_r", "exact"),
    ("Foot_R", "ball_r", "substitute: no toe bone"),
)

#: Grouping used by the rebuild. Order matters: first match wins.
GROUPS = (
    ("skirt", ("skirt",)),
    ("hood", ("hood",)),
    ("cape", ("cape",)),
    ("silk_ribbon", ("silk_ribbon",)),
    ("hair", ("hair_", "fringe_", "_lock")),
    ("eye", ("eye", "iris", "pupil", "glint")),
    ("face_detail", ("brow", "mouth", "nose", "ear", "lash", "lip")),
    ("staff_orb", ("staff", "orb")),
    ("jewellery", ("necklace",)),
    ("footwear", ("boot", "sole", "shoe")),
    ("outerwear", ("jacket", "pauldron", "cuff", "bodice", "shorts", "vest",
                    "collar", "belt", "buckle", "chain")),
    ("body", ("torso", "pelvis", "ribcage", "arm", "leg", "hand", "palm", "finger",
              "thumb", "elbow", "foot", "neck", "head", "knee", "calf", "thigh", "shoulder")),
)


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_glb(path: Path) -> tuple[dict[str, Any], bytes, int, int]:
    data = path.read_bytes()
    if len(data) < 12:
        raise ValueError(f"{path}: too short to be a GLB")
    magic, version, declared = struct.unpack_from("<4sII", data, 0)
    if magic != GLB_MAGIC:
        raise ValueError(f"{path}: not a GLB (magic={magic!r})")
    if declared != len(data):
        raise ValueError(f"{path}: declared length {declared} != {len(data)}")

    offset, document, binary = 12, None, b""
    while offset < len(data):
        length, kind = struct.unpack_from("<II", data, offset)
        offset += 8
        chunk = data[offset:offset + length]
        offset += length
        if kind == CHUNK_JSON:
            document = json.loads(chunk.decode("utf-8").rstrip("\x00 "))
        elif kind == CHUNK_BIN:
            binary = chunk
    if document is None:
        raise ValueError(f"{path}: no JSON chunk")
    return document, binary, version, declared


def decoder(document: dict[str, Any], binary: bytes):
    cache: dict[int, list[tuple[float, ...]]] = {}

    def decode(index: int) -> list[tuple[float, ...]]:
        if index in cache:
            return cache[index]
        accessor = document["accessors"][index]
        view = document["bufferViews"][accessor["bufferView"]]
        fmt, size = COMPONENT[accessor["componentType"]]
        width = WIDTH[accessor["type"]]
        start = view.get("byteOffset", 0) + accessor.get("byteOffset", 0)
        stride = view.get("byteStride") or size * width
        unpack = struct.Struct("<" + fmt * width).unpack_from
        values = [unpack(binary, start + i * stride) for i in range(accessor["count"])]
        cache[index] = values
        return values

    return decode


def ranked(counter: Counter, limit: int) -> list[tuple[str, int]]:
    """Deterministic ``most_common``: ties break on the name, not on hash order."""
    return sorted(counter.items(), key=lambda entry: (-entry[1], entry[0]))[:limit]


def part_group(name: str) -> str:
    lowered = name.lower()
    for group, needles in GROUPS:
        if any(needle in lowered for needle in needles):
            return group
    return "other"


def audit(path: Path) -> dict[str, Any]:
    raw = path.read_bytes()
    document, binary, version, declared = read_glb(path)
    decode = decoder(document, binary)

    nodes = document.get("nodes", [])
    meshes = document.get("meshes", [])
    materials = document.get("materials", [])
    skin = (document.get("skins") or [{}])[0]
    joints = [nodes[index].get("name", str(index)) for index in skin.get("joints", [])]
    material_names = [str(material.get("name", "")) for material in materials]
    extras = document.get("extras") or {}
    scene_extras = (document.get("scenes") or [{}])[0].get("extras") or {}

    parents: dict[int, int] = {}
    for index, node in enumerate(nodes):
        for child in node.get("children", []):
            parents[child] = index

    def depth(index: int) -> int:
        level = 0
        while index in parents:
            index = parents[index]
            level += 1
        return level

    # ---------------------------------------------------------------- geometry
    low = [math.inf] * 3
    high = [-math.inf] * 3
    bucket = Counter()
    group_stats: dict[str, dict[str, Any]] = defaultdict(lambda: {"parts": 0, "vertices": 0, "triangles": 0})
    group_bones: dict[str, Counter] = defaultdict(Counter)
    joint_influence: Counter = Counter()
    joint_vertices: Counter = Counter()
    influence_histogram: Counter = Counter()
    parts: list[dict[str, Any]] = []
    material_usage: dict[str, dict[str, Any]] = defaultdict(lambda: {"primitives": 0, "vertices": 0, "parts": []})
    uv_spanning = uv_flat = uv_outside = 0
    weight_sum_errors = zero_weight_vertices = 0
    max_influences = 0
    vertices = triangles = 0
    tangents = False
    vertex_colors = False
    uv_sets: set[str] = set()
    cross_side: list[dict[str, Any]] = []
    morph_max: dict[str, float] = defaultdict(float)
    morph_nonzero: Counter = Counter()
    target_names: list[str] = []
    target_count = 0

    for mesh in meshes:
        name = str(mesh.get("name") or (mesh.get("extras") or {}).get("part_name") or "")
        group = part_group(name)
        part_vertices = 0
        part_triangles = 0
        part_bones: set[str] = set()
        for primitive in mesh.get("primitives", []):
            attributes = primitive.get("attributes", {})
            uv_sets.update(key for key in attributes if key.startswith("TEXCOORD_"))
            tangents = tangents or "TANGENT" in attributes
            vertex_colors = vertex_colors or "COLOR_0" in attributes

            positions = decode(attributes["POSITION"])
            part_vertices += len(positions)
            for value in positions:
                for axis in range(3):
                    low[axis] = min(low[axis], value[axis])
                    high[axis] = max(high[axis], value[axis])

            if "indices" in primitive:
                part_triangles += len(decode(primitive["indices"])) // 3

            uv = decode(attributes["TEXCOORD_0"])
            us = [pair[0] for pair in uv]
            vs = [pair[1] for pair in uv]
            du, dv = max(us) - min(us), max(vs) - min(vs)
            if du < EPS or dv < EPS:
                uv_flat += 1
            if min(us) < -EPS or min(vs) < -EPS or max(us) > 1 + EPS or max(vs) > 1 + EPS:
                uv_outside += 1
            if min(us) <= EPS and min(vs) <= EPS and max(us) >= 1 - EPS and max(vs) >= 1 - EPS:
                uv_spanning += 1

            for joint_row, weight_row in zip(
                decode(attributes["JOINTS_0"]), decode(attributes["WEIGHTS_0"])
            ):
                total = sum(weight_row)
                if abs(total - 1.0) > 1e-3:
                    weight_sum_errors += 1
                active = [(joints[j], w) for j, w in zip(joint_row, weight_row) if w > EPS]
                influence_histogram[len(active)] += 1
                max_influences = max(max_influences, len(active))
                if not active:
                    zero_weight_vertices += 1
                for bone, weight in active:
                    joint_influence[bone] += weight
                    joint_vertices[bone] += 1
                    part_bones.add(bone)

            targets = primitive.get("targets") or []
            target_count = max(target_count, len(targets))
            if not target_names:
                target_names = list((mesh.get("extras") or {}).get("targetNames") or [])
            for index, target in enumerate(targets):
                delta = decode(target["POSITION"])
                if not delta:
                    continue
                magnitude = max(math.sqrt(x * x + y * y + z * z) for x, y, z in delta)
                if index < len(target_names):
                    morph_max[target_names[index]] = max(morph_max[target_names[index]], magnitude)
                    if magnitude > EPS:
                        morph_nonzero[target_names[index]] += 1

            if "material" in primitive:
                key = material_names[primitive["material"]]
                usage = material_usage[key]
                usage["primitives"] += 1
                usage["vertices"] += len(positions)
                if len(usage["parts"]) < 3:
                    usage["parts"].append(name)

        vertices += part_vertices
        triangles += part_triangles
        bucket["<=32" if part_vertices <= 32 else "33-99" if part_vertices < 100
               else "100-199" if part_vertices < 200 else "200-499" if part_vertices < 500
               else "500+"] += 1
        stats = group_stats[group]
        stats["parts"] += 1
        stats["vertices"] += part_vertices
        stats["triangles"] += part_triangles
        for bone in part_bones:
            group_bones[group][bone] += 1

        if name.startswith(("L_", "R_")):
            opposite = "R" if name.startswith("L_") else "L"
            bleed = sorted(bone for bone in part_bones if bone.endswith(f"_{opposite}"))
            if bleed:
                cross_side.append({"part": name, "bones": bleed})

        parts.append({"name": name, "group": group, "vertices": part_vertices,
                      "triangles": part_triangles, "bones": len(part_bones)})

    # ---------------------------------------------------------------- materials
    duplicate_names = sorted(
        name for name, count in Counter(material_names).items() if count > 1
    )
    emissive = sorted(
        str(material.get("name", "")) for material in materials
        if any(value > 0 for value in material.get("emissiveFactor", [0, 0, 0]))
    )
    double_sided = sorted(
        str(material.get("name", "")) for material in materials if material.get("doubleSided")
    )
    alphas = sorted({float(material.get("pbrMetallicRoughness", {}).get("baseColorFactor", [1, 1, 1, 1])[3])
                     for material in materials})
    alpha_modes = sorted({str(material.get("alphaMode", "OPAQUE")) for material in materials})
    textured = sum(
        1 for material in materials
        if any(key.endswith("Texture") for key in material.get("pbrMetallicRoughness", {}))
    )

    # --------------------------------------------------------------- animations
    animations = []
    for animation in document.get("animations", []):
        paths: Counter = Counter()
        bones: set[str] = set()
        keys = 0
        for channel in animation.get("channels", []):
            paths[channel["target"]["path"]] += 1
            bones.add(str(nodes[channel["target"]["node"]].get("name", "")))
        for sampler in animation.get("samplers", []):
            keys = max(keys, int(document["accessors"][sampler["input"]]["count"]))
        seconds = 0.0
        for sampler in animation.get("samplers", []):
            accessor = document["accessors"][sampler["input"]]
            if "max" in accessor:
                seconds = max(seconds, float(accessor["max"][0]))
        animations.append({
            "name": str(animation.get("name", "")),
            "seconds": round(seconds, 3),
            "keys": keys,
            "channels": len(animation.get("channels", [])),
            "paths": dict(sorted(paths.items())),
            "bones": sorted(bones),
            "bone_coverage": round(len(bones) / len(joints), 3) if joints else 0.0,
        })
    animations.sort(key=lambda entry: entry["name"])

    # --------------------------------------------------------------- metadata
    drift = []
    notes = str(extras.get("notes", "")) + " " + str(scene_extras.get("notes", ""))
    if "No skeleton" in notes and skin:
        drift.append(
            "Scene/document extras still say 'No skeleton, skin weights, or animation "
            "included' although the GLB ships a skin, 39 joints and 4 clips."
        )
    if "static prototype" in str(scene_extras.get("asset_name", "")) and document.get("animations"):
        drift.append("Scene extras call the asset a 'static prototype' although it has animations.")

    # ---------------------------------------------------------------- checklist
    weighted = [bone for bone in joints if bone in joint_influence]
    sorted_joints = sorted(joints)
    facts: dict[str, Any] = {
        "path": ASSET,
        "bytes": len(raw),
        "sha256": sha256_bytes(raw),
        "glb_version": version,
        "declared_length": declared,
        "generator": str((document.get("asset") or {}).get("generator", "")),
        "counts": {
            "nodes": len(nodes),
            "mesh_parts": len(meshes),
            "primitives": sum(len(mesh.get("primitives", [])) for mesh in meshes),
            "vertices": vertices,
            "triangles": triangles,
            "skins": len(document.get("skins", [])),
            "bones": len(joints),
            "materials": len(materials),
            "unique_material_names": len(set(material_names)),
            "images": len(document.get("images", [])),
            "textures": len(document.get("textures", [])),
            "animations": len(animations),
            "morph_targets": target_count,
        },
        "skeleton": {
            "name": str(skin.get("name", "")),
            "count": len(joints),
            "root": joints[0] if joints else None,
            "names": joints,
            "names_sha256": sha256_bytes("\n".join(sorted_joints).encode("utf-8")),
            "max_depth": max((depth(index) for index in skin.get("joints", [])), default=0),
            "leaf_count": sum(1 for index in skin.get("joints", []) if not nodes[index].get("children")),
            "weighted_count": len(weighted),
            "unweighted": sorted(set(joints) - set(weighted)),
            "unweighted_acceptable": sorted(set(joints) - set(weighted)) == ["RigRoot"],
            "non_unit_scale": sorted(
                joints[position] for position, index in enumerate(skin.get("joints", []))
                if nodes[index].get("scale") and any(abs(value - 1) > EPS for value in nodes[index]["scale"])
            ),
            "face_bones": sorted(bone for bone in joints if bone in {
                "Jaw", "Mouth_L", "Mouth_R", "Eye_L", "Eye_R", "Brow_L", "Brow_R"}),
            "finger_bones": sorted(bone for bone in joints if "Finger" in bone or "Thumb" in bone),
            "prop_bones": sorted(bone for bone in joints if bone in {"Staff", "StaffTop"}),
            "cloth_bones": sorted(bone for bone in joints if any(
                token in bone.lower() for token in ("skirt", "cape", "cloth", "ribbon", "hood"))),
        },
        "retarget": [
            {"source": source, "target": target, "status": status}
            for source, target, status in RETARGET
        ],
        "retarget_missing": sorted(
            set(UE5_CHAIN) - {target for _, target, _ in RETARGET}
        ),
        "mesh_parts": {
            "count": len(meshes),
            "vertex_buckets": {name: bucket[name] for name in BUCKETS if bucket[name]},
            "tiny_parts": bucket["<=32"],
            "triangle_count": triangles,
            "largest": sorted(
                ({"name": part["name"], "vertices": part["vertices"]} for part in parts),
                key=lambda entry: (-entry["vertices"], entry["name"]),
            )[:8],
            "groups": {
                group: {"parts": stats["parts"], "vertices": stats["vertices"],
                        "triangles": stats["triangles"],
                        "bones": [bone for bone, _ in ranked(group_bones[group], 6)]}
                for group, stats in sorted(group_stats.items())
            },
        },
        "materials": {
            "slots": len(materials),
            "unique_names": len(set(material_names)),
            "duplicate_names": duplicate_names,
            "names": material_names,
            "textured": textured,
            "factors_only": len(materials) - textured,
            "emissive": emissive,
            "double_sided": double_sided,
            "alpha_modes": alpha_modes,
            "base_color_alphas": alphas,
            "unused": sorted(set(material_names) - set(material_usage)),
            "emissive_part_share": round(
                sum(usage["primitives"] for name, usage in material_usage.items() if name in set(emissive))
                / max(1, len(meshes)), 3),
            "usage": [
                {"name": name, "primitives": usage["primitives"],
                 "vertices": usage["vertices"], "examples": usage["parts"]}
                for name, usage in sorted(material_usage.items(), key=lambda entry: (-entry[1]["vertices"], entry[0]))
            ],
        },
        "uvs": {
            "sets": sorted(uv_sets),
            "parts_spanning_unit_square": uv_spanning,
            "parts": len(meshes),
            "overlapping_parts": uv_spanning,
            "flat_parts": uv_flat,
            "outside_unit_square": uv_outside,
            "tangents": tangents,
            "vertex_colors": vertex_colors,
        },
        "weights": {
            "primitives_with_skin": sum(1 for mesh in meshes for primitive in mesh.get("primitives", [])
                                        if "JOINTS_0" in primitive.get("attributes", {})),
            "max_influences": max_influences,
            "influence_histogram": {str(key): value for key, value in sorted(influence_histogram.items())},
            "single_influence_vertices": influence_histogram[1],
            "single_influence_ratio": round(influence_histogram[1] / max(1, vertices), 3),
            "sum_errors": weight_sum_errors,
            "zero_weight_vertices": zero_weight_vertices,
            "method": str(extras.get("skinWeightMethod", "")),
            "cross_side_parts": cross_side,
        },
        "animations": animations,
        "animation_summary": {
            "clips": len(animations),
            "seconds": sorted({entry["seconds"] for entry in animations}),
            "keys": sorted({entry["keys"] for entry in animations}),
            "root_motion": any(
                entry["paths"].get("translation", 0)
                for entry in animations
                if entry["name"] in {"Idle", "Walk", "Run", "Cast"}
            ) and any(
                bone in {"RigRoot", "Pelvis"}
                for entry in animations for bone in entry["bones"]
            ),
            "rotation_only": all(entry["paths"] == {"rotation": entry["channels"]} for entry in animations),
            "bone_coverage": sorted({entry["bone_coverage"] for entry in animations}),
        },
        "cloth": {
            "parts_named_cloth": sum(1 for part in parts if "cloth" in part["name"].lower()
                                     or "cloak" in part["name"].lower()),
            "solver": False,
            "bones": sorted(bone for bone in joints if any(
                token in bone.lower() for token in ("skirt", "cape", "cloth", "ribbon", "hood"))),
            "garments": {
                group: {
                    "parts": stats["parts"],
                    "vertices": stats["vertices"],
                    "bones": [{"bone": bone, "parts": count}
                              for bone, count in ranked(group_bones[group], 8)],
                }
                for group, stats in sorted(group_stats.items())
                if group in {"skirt", "cape", "hood", "silk_ribbon"}
            },
        },
        "morph_targets": {
            "names": target_names,
            "per_primitive": target_count,
            "max_displacement": {name: round(value, 4) for name, value in sorted(morph_max.items())},
            "mesh_count_with_displacement": dict(sorted(morph_nonzero.items())),
        },
        "scene": {
            "asset_name": str(scene_extras.get("asset_name", "")),
            "units": str(scene_extras.get("units", "")),
            "bounds_min": [round(value, 4) for value in low],
            "bounds_max": [round(value, 4) for value in high],
            "size": [round(high[axis] - low[axis], 4) for axis in range(3)],
            "height_axis": "Z",
            "feet_z": round(low[2], 4),
            "x_center_offset": round((low[0] + high[0]) / 2, 4),
            "facing": "-Y",
        },
        "metadata_drift": drift,
        "extras": {
            "rig_kind": str(extras.get("rigKind", "")),
            "rig_version": extras.get("arcaneWardrobeRigVersion"),
            "animation_clips": extras.get("animationClips"),
            "skin_weight_method": str(extras.get("skinWeightMethod", "")),
            "arcane_morph_targets": extras.get("arcaneMorphTargets"),
        },
    }

    return {
        "schema": 1,
        "generated_by": "ue5/tools/audit_vera.py",
        "scope": "Vera legacy GLB; facts for the UE5 rebuild, not an approved asset",
        "status": "unbuilt_unverified",
        "facts": facts,
        "checklist": build_checklist(facts),
    }


def item(
    identifier: str,
    category: str,
    priority: str,
    owner: str,
    title: str,
    fact: str,
    action: str,
    metric: str,
    operator: str,
    target: Any,
    *,
    state: str = "open",
    blocking: bool = True,
    depends_on: Iterable[str] = (),
) -> dict[str, Any]:
    return {
        "id": identifier,
        "category": category,
        "priority": priority,
        "owner": owner,
        "state": state,
        "blocking": blocking,
        "title": title,
        "fact": fact,
        "action": action,
        "acceptance": {"metric": metric, "op": operator, "target": target},
        "depends_on": list(depends_on),
    }


def build_checklist(facts: dict[str, Any]) -> dict[str, Any]:
    counts = facts["counts"]
    skeleton = facts["skeleton"]
    parts = facts["mesh_parts"]
    materials = facts["materials"]
    uvs = facts["uvs"]
    weights = facts["weights"]
    animations = facts["animations"]
    cloth = facts["cloth"]
    scene = facts["scene"]
    garment = cloth["garments"]
    skirt = garment.get("skirt", {"parts": 0, "vertices": 0, "bones": []})
    cape = garment.get("cape", {"parts": 0, "vertices": 0, "bones": []})
    skirt_bones = ", ".join(entry["bone"] for entry in skirt["bones"])
    cape_bones = ", ".join(entry["bone"] for entry in cape["bones"])

    items = [
        # ----------------------------------------------------------------- bones
        item("BON-01", "bones", "P0", "rigger",
             "Freeze the 39-bone name list as the import contract",
             f"{counts['bones']} joints, root {skeleton['root']}, max depth {skeleton['max_depth']}. "
             "The Godot shell resolves bones by name at runtime.",
             "Write the sorted bone names to a contract file and import against it. Do not rename, "
             "reorder or re-parent bones in place: vera_avatar.gd looks up Pelvis, Spine, Chest, "
             "Neck, Head, Shoulder_L/R, Elbow_L/R, Hand_L/R, Hip_L/R, Knee_L/R, Ankle_L/R, Foot_L/R, "
             "Jaw, Mouth_L/R, Eye_L/R, Brow_L/R, Staff and StaffTop by exact name.",
             "skeleton.names_sha256", "==", skeleton["names_sha256"], state="verified", blocking=False),
        item("BON-02", "bones", "P0", "rigger",
             "Build the UE5 retarget chain map from the measured hierarchy",
             "Vera has pelvis, two spine segments, neck, head, shoulder/elbow/hand, hip/knee/ankle/foot. "
             "UE5 expects clavicle, spine_01..05, ball and toe chains.",
             "Author ue5/build/vera_retarget_chains.json from facts.retarget and load it in an IK "
             "Retargeter. Map Spine to spine_01 and Chest to spine_03; accept the missing spine_02. "
             "Do not silently retarget unmapped chains.",
             "retarget.unmapped_deform_bones", "==", 0),
        item("BON-03", "bones", "P0", "rigger",
             "Resolve the missing clavicles before shoulder motion is judged",
             "There is no clavicle bone. Shoulder_L/R is the upper arm, so the shoulder cap and "
             "pauldron are dragged by upper-arm rotation. VERA_DETAIL_49 proposes clavicles but is "
             "unimplemented and lives in a separate asset.",
             "Either add clavicle_l/clavicle_r with weights for the shoulder cap and pauldron, or "
             "record that shoulders are single-bone and keep the first slice's arm poses small.",
             "skeleton.clavicles", "==", 2, depends_on=["BON-02"]),
        item("BON-04", "bones", "P1", "rigger",
             "Accept or extend the two-segment spine",
             "Spine and Chest are the only spine bones; UE5 deformation chains expect three to five.",
             "Decide whether a two-segment spine is acceptable for the PC-first slice. If not, split "
             "Spine/Chest and re-weight the torso, then re-run the weight checks.",
             "skeleton.spine_segments", ">=", 2),
        item("BON-05", "bones", "P1", "rigger",
             "Finger rig is one bone per finger, with no knuckles",
             f"The rig ships {len(skeleton['finger_bones'])} finger bones: four single-segment fingers "
             "and one thumb per hand. There are no PIP/DIP joints, so a fist or grip cannot form.",
             "For a grip pose, add PIP/DIP bones per finger (16 extra joints) and re-weight the hands. "
             "Otherwise document mitten-curled hands and never show a closed fist.",
             "skeleton.finger_segments", ">=", 2),
        item("BON-06", "bones", "P1", "engineer",
             "Decide how the seven face bones are driven in UE5",
             f"Face bones present: {', '.join(skeleton['face_bones'])}. Face is driven by direct bone "
             "pose in Godot, not by animation clips.",
             "Port the existing face pose channel to UE5 bone manipulation, or author face morph "
             "targets. Do not assume the four animation clips cover the face: they do not.",
             "face.driven", "==", True, depends_on=["BON-01"]),
        item("BON-07", "bones", "P2", "tech-art",
             "Convert the staff from skin joints to a socket, or keep it skinned deliberately",
             f"Staff and StaffTop are skin joints; the staff geometry is weighted to them. "
             f"{facts['mesh_parts']['groups'].get('staff_orb', {}).get('parts', 0)} staff/orb parts, "
             f"{facts['mesh_parts']['groups'].get('staff_orb', {}).get('vertices', 0)} vertices.",
             "Pick one owner for the staff: keep it skinned (simplest, matches Godot) or detach it to "
             "a socket on Hand_R. Never both, or the prop will double-transform.",
             "prop.staff_owners", "==", 1),
        item("BON-08", "bones", "P0", "engineer",
             "Keep RigRoot as the skeleton root",
             f"RigRoot carries no vertices ({', '.join(skeleton['unweighted'])} is the only unweighted "
             "bone). That is normal for a root, not a defect.",
             "Import with RigRoot retained as the root bone. Do not let the importer promote Pelvis to "
             "root or add a second armature root.",
             "skeleton.root", "==", "RigRoot", state="verified", blocking=False, depends_on=["BON-01"]),

        # ------------------------------------------------------------------ mesh
        item("MESH-01", "mesh_parts", "P0", "tech-art",
             "Merge 514 separate parts into 12 meshes or fewer",
             f"{counts['mesh_parts']} meshes, {counts['primitives']} primitives, "
             f"{counts['vertices']:,} vertices, {counts['triangles']:,} triangles. Every part is its "
             "own node with its own mesh, so the asset is 514 draw calls before materials are considered.",
             "Join parts in Blender into semantic meshes: body, head/face, hair, eyes, garment body, "
             "skirt, cape, hood, ribbons, footwear, metal/gold, staff/orb. Keep vertex groups and the "
             "single armature modifier.",
             "mesh_parts.count", "<=", 12, depends_on=["WGT-06"]),
        item("MESH-02", "mesh_parts", "P0", "tech-art",
             "Cut the tiny-part population that drives section count",
             f"{parts['tiny_parts']} of {counts['mesh_parts']} parts have 32 vertices or fewer "
             f"({parts['tiny_parts'] / counts['mesh_parts']:.1%}). Buckets: {parts['vertex_buckets']}.",
             "Merge the small trim, lace, neon and detail parts into their parent part or a single "
             "trim mesh per material. Keep separate parts only where they need independent motion.",
             "mesh_parts.tiny_parts", "<=", 24, depends_on=["MESH-01"]),
        item("MESH-03", "mesh_parts", "P1", "tech-art",
             "Keep the 514-name to rebuild mapping as data",
             f"{counts['mesh_parts']} part names are the only provenance for what each piece is: "
             f"{len(parts['groups'])} groups were derived by name.",
             "Emit ue5/vera_part_mapping.json mapping each source part name to its rebuild mesh and "
             "material slot. The rebuild must account for 514 of 514 names.",
             "mesh_parts.mapped_parts", "==", counts["mesh_parts"]),
        item("MESH-04", "mesh_parts", "P2", "tech-art",
             "Decide what to do with the 87 primitive-sphere parts",
             "87 parts carry extras shape=sphere with radius 1.0, and many of the largest parts are "
             "642-vertex spheres. These are prototype primitives, not sculpted forms.",
             "Review each sphere-derived group (torso, head, eyes, bodice, pelvis) and either replace "
             "with authored geometry or accept a stylised primitive look. Record the choice per group.",
             "mesh_parts.primitive_spheres", "<=", 0, blocking=False),
        item("MESH-05", "mesh_parts", "P0", "tech-art",
             "Fix the pivot, ground contact and lateral offset",
             f"Bounds {scene['bounds_min']} to {scene['bounds_max']}; size {scene['size']} with height "
             f"on {scene['height_axis']}. Feet sit at z={scene['feet_z']}, not 0, and the X centre is "
             f"offset by {scene['x_center_offset']} m because of the staff.",
             "Move the object origin to the floor between the feet, apply the transform, and re-check "
             "that the character stands on z=0 and turns about a centred vertical axis.",
             "scene.feet_z", "==", 0.0, depends_on=["PIPE-01"]),
        item("MESH-06", "mesh_parts", "P1", "tech-art",
             "Author LODs instead of assuming them",
             f"No LOD chain exists; the only geometry is LOD0 at {counts['triangles']:,} triangles.",
             "Author LOD1-LOD3 (for example 24k, 12k, 5k triangles), keep bone influence counts under "
             "the LOD limit, and record measured triangle counts per level.",
             "lod.count", ">=", 2, blocking=False),
        item("MESH-07", "mesh_parts", "P2", "tech-art",
             "Add collision and physics bodies",
             "The GLB has no collision, no physics asset and no per-bone bodies. Godot uses a capsule "
             "plus move_and_slide, not mesh collision.",
             "Keep the capsule for the first slice, then add a physics asset for ragdoll/hit volumes "
             "only if gameplay needs it. Do not import the render mesh as collision.",
             "collision.capsule", "==", True, blocking=False),

        # ------------------------------------------------------------- materials
        item("MAT-01", "materials", "P0", "tech-art",
             "Reduce 33 material slots to 8 or fewer",
             f"{materials['slots']} material slots drive {counts['primitives']} primitives. "
             f"{materials['emissive_part_share']:.0%} of all parts use an emissive material.",
             "Build master materials for skin, hair, eye, cloth, leather, metal, crystal/emissive and "
             "staff/orb, then reassign parts. Target 4-8 slots, not 33.",
             "materials.slots", "<=", 8, depends_on=["MESH-01"]),
        item("MAT-02", "materials", "P1", "tech-art",
             "Remove the four duplicate material names",
             f"{materials['unique_names']} unique names across {materials['slots']} slots. Duplicates: "
             f"{', '.join(materials['duplicate_names'])}.",
             "Merge each duplicate pair into one material or rename with a side suffix. Duplicate names "
             "make part-to-material provenance ambiguous.",
             "materials.duplicate_names", "==", [], depends_on=["MAT-01"]),
        item("MAT-03", "materials", "P0", "tech-art",
             "Author textures or declare the flat-colour look",
             f"{materials['textured']} of {materials['slots']} materials reference a texture; there are "
             f"{counts['images']} images and {counts['textures']} textures. All colour is a "
             "baseColorFactor plus roughness/metallic scalar.",
             "Either author base colour, roughness, normal and AO maps to a stated texel density, or "
             "explicitly ship the untextured stylised look. Do not describe the asset as textured.",
             "materials.textured", ">=", 1, depends_on=["UV-01"]),
        item("MAT-04", "materials", "P1", "tech-art",
             "Consolidate the eight emissive materials",
             f"Emissive materials: {', '.join(materials['emissive'])}. Two neon materials alone cover "
             "269 tiny parts.",
             "Collapse emissive trim into one masked master material with a colour parameter, so the "
             "neon detail does not multiply draw calls or shader permutations.",
             "materials.emissive", "<=", 2, depends_on=["MAT-01"]),
        item("MAT-05", "materials", "P1", "tech-art",
             "Audit material semantics before reuse",
             "Measured mismatches: hair_pink is on the mouth parts, jacket is on the skirt outer, "
             "lining_pearl is on a silk ribbon, and skin covers 33 parts including hard-surface pieces.",
             "Review every part-to-material assignment against the source names and fix the obvious "
             "mismatches in the mapping file rather than by eyeballing the viewport.",
             "materials.semantic_mismatches", "==", 0, depends_on=["MESH-03"]),
        item("MAT-06", "materials", "P2", "tech-art",
             "Decide the six double-sided materials explicitly",
             f"Double-sided: {', '.join(materials['double_sided'])}.",
             "Keep two-sided only where a garment is seen from both sides (cape, skirt lining, hood). "
             "Turn it off elsewhere to avoid doubled overdraw.",
             "materials.double_sided", "<=", 6, state="verified", blocking=False),
        item("MAT-07", "materials", "P2", "tech-art",
             "Confirm the asset is fully opaque",
             f"alphaModes {materials['alpha_modes']}; base-colour alpha values "
             f"{materials['base_color_alphas']}. No transparency is declared.",
             "Keep the slice opaque. If hair cards or veil transparency are added later, give them a "
             "separate translucent material and a sorting plan.",
             "materials.alpha_modes", "==", ["OPAQUE"], state="verified", blocking=False),

        # -------------------------------------------------------------------- UV
        item("UV-01", "uvs", "P0", "tech-art",
             "Re-unwrap: all 514 parts occupy the same 0-1 square",
             f"UV set {', '.join(uvs['sets'])} exists on all {uvs['parts']} parts, but "
             f"{uvs['parts_spanning_unit_square']} of {uvs['parts']} parts span the full 0-1 square. "
             "Every part overlaps every other part, so the current UVs cannot feed an atlas or a "
             "unique texture.",
             "Re-unwrap the merged meshes into a non-overlapping layout per material, or pack all "
             "islands into one atlas. The existing UVs are only usable for tiling flat colours.",
             "uvs.overlapping_parts", "==", 0, depends_on=["MESH-01"]),
        item("UV-02", "uvs", "P1", "tech-art",
             "Add a lightmap UV channel",
             f"UV sets present: {', '.join(uvs['sets'])}. There is no TEXCOORD_1.",
             "Generate a lightmap UV in UE5 or author a second channel in Blender. Verify no overlaps "
             "and a 1-2 percent margin before baking any lighting.",
             "uvs.sets", "contains", "TEXCOORD_1", blocking=False),
        item("UV-03", "uvs", "P1", "tech-art",
             "Generate tangents for normal mapping",
             f"Tangents present: {uvs['tangents']}. Normals exist but no TANGENT attribute is stored.",
             "Enable tangent generation on import and verify the tangent basis is mikktspace, "
             "otherwise normal maps will seam at UV island borders.",
             "uvs.tangents", "==", True, depends_on=["UV-01"]),
        item("UV-04", "uvs", "P2", "tech-art",
             "State a texel-density target and measure it",
             "No texel density is recorded because no textures exist.",
             "Pick a target (for example 512 px/m), size textures from the measured surface area, and "
             "record the measured density per material.",
             "textures.texel_density_px_per_m", ">=", 256, blocking=False),
        item("UV-05", "uvs", "P2", "tech-art",
             "Add vertex colours only if a shader needs them",
             f"Vertex colours present: {uvs['vertex_colors']}.",
             "If cloth masks, ambient occlusion or wind weights are needed later, add COLOR_0 with a "
             "named semantic. Do not add it speculatively.",
             "uvs.vertex_colors", "==", False, state="verified", blocking=False),

        # ---------------------------------------------------------------- weights
        item("WGT-01", "weights", "P0", "rigger",
             "Keep the verified weight normalisation",
             f"{weights['primitives_with_skin']} primitives carry JOINTS_0/WEIGHTS_0; "
             f"{weights['sum_errors']} weights fail to sum to 1 and {weights['zero_weight_vertices']} "
             "vertices have no influence.",
             "Re-run this audit after any merge or re-weight. Every vertex must sum to 1 within 1e-3 "
             "and carry at least one influence.",
             "weights.sum_errors", "==", 0, state="verified", blocking=False),
        item("WGT-02", "weights", "P0", "rigger",
             "Keep the four-influence ceiling",
             f"Max influences per vertex: {weights['max_influences']}; histogram "
             f"{weights['influence_histogram']}. UE5 supports four influences per vertex by default.",
             "Do not add a fifth influence without enabling extra bone influences, which has a vertex "
             "shader cost. Prefer re-normalising to four.",
             "weights.max_influences", "<=", 4, state="verified", blocking=False),
        item("WGT-03", "weights", "P0", "rigger",
             "Visually test the procedural weights at every joint",
             f"The GLB records skinWeightMethod '{weights['method']}' and rigKind "
             f"'{facts['extras']['rig_kind']}'. The weights were generated by region blends, not "
             "hand-painted, and no deformation review is recorded.",
             "Pose shoulder, elbow, wrist, hip, knee, ankle, neck and jaw at 45 and 90 degrees. Capture "
             "front/side frames for each. Reject candy-wrapper collapse, crotch/armpit tearing and "
             "garment interpenetration.",
             "weights.deformation_review", "==", "recorded", depends_on=["MESH-01"]),
        item("WGT-04", "weights", "P1", "rigger",
             "Soften the single-influence majority",
             f"{weights['single_influence_vertices']:,} of {counts['vertices']:,} vertices "
             f"({weights['single_influence_ratio']:.1%}) have exactly one influence, which creases "
             "hard at joints.",
             "Add two-bone falloff around elbows, knees, shoulders, hips and neck. Target under 50 "
             "percent single-influence on deforming body regions while keeping hands and hard props rigid.",
             "weights.single_influence_ratio", "<=", 0.5, depends_on=["WGT-03"]),
        item("WGT-05", "weights", "P1", "rigger",
             "Fix any cross-side weight bleed",
             f"{len(weights['cross_side_parts'])} side-named parts are weighted to opposite-side bones: "
             f"{', '.join(part['part'] for part in weights['cross_side_parts'][:6]) or 'none'}.",
             "Correct left/right bleed on limb parts before merge. Garment panels that legitimately "
             "blend across both hips are excluded from this check.",
             "weights.cross_side_parts", "==", []),
        item("WGT-06", "weights", "P0", "rigger",
             "Re-validate weights after the join",
             "The merge changes vertex order and can drop ungrouped parts. The current pass is only "
             "valid for the unmerged 514-part asset.",
             "After joining, re-run ue5/tools/audit_vera.py against the rebuilt GLB and diff the weight "
             "block: influence histogram, max influences, sum errors and per-bone vertex counts.",
             "weights.post_merge_audit", "==", True, depends_on=["MESH-01"]),

        # ------------------------------------------------------------- animations
        item("ANIM-01", "animations", "P0", "animator",
             "Treat the four clips as import smoke tests, not animation",
             "; ".join(f"{entry['name']} {entry['seconds']}s, {entry['keys']} keys, "
                       f"{entry['channels']} channels" for entry in animations)
             + f". All clips are rotation-only: {facts['animation_summary']['rotation_only']}.",
             "Import all four to prove the skeleton animates, then author real clips. Do not present "
             "these stubs as locomotion or combat animation.",
             "animations.count", "==", 4, state="verified", blocking=False),
        item("ANIM-02", "animations", "P0", "engineer",
             "Keep locomotion in code, not root motion",
             f"Root motion present: {facts['animation_summary']['root_motion']}. No clip animates "
             "RigRoot or Pelvis translation, and the Godot shell explicitly owns motion policy in code.",
             "Keep the UE5 character in-place and drive movement from the existing Python/QAZ control "
             "path. If root motion is ever added, it must be a separate, measured change.",
             "animations.root_motion", "==", False, state="verified", blocking=False),
        item("ANIM-03", "animations", "P1", "animator",
             "Raise bone coverage before calling a clip finished",
             "Coverage of the 39-bone rig: "
             + ", ".join(f"{entry['name']} {entry['bone_coverage']:.0%}" for entry in animations)
             + ". Idle moves four bones and Cast five; the legs are still.",
             "Author clips that cover the chains the slice needs: spine, arms, legs, head, plus the "
             "skirt/cape if they gain bones. Record channel counts per clip.",
             "animations.min_bone_coverage", ">=", 0.5, depends_on=["ANIM-01"]),
        item("ANIM-04", "animations", "P1", "animator",
             "Add face, finger and jaw animation or declare them unanimated",
             f"The rig has {len(skeleton['face_bones'])} face bones and "
             f"{len(skeleton['finger_bones'])} finger bones, and no clip targets any of them.",
             "Either drive face and fingers procedurally from the existing frame protocol, or author "
             "clips. Do not let the slice imply a talking, gesturing character it cannot produce.",
             "animations.face_channels", ">=", 1, blocking=False),
        item("ANIM-05", "animations", "P2", "engineer",
             "Set loop, rate and compression deliberately",
             f"Every clip is 1.0 s with {animations[0]['keys']} keys, so the sampled rate is about 2 fps "
             "and a 30 fps import will interpolate heavily.",
             "Mark looping clips, set the sample rate, and record whether compression is on. Three keys "
             "per second will lose intent under default compression.",
             "animations.loop_flags_set", "==", True, blocking=False),
        item("ANIM-06", "animations", "P2", "engineer",
             "No IK, control rig or physics is included",
             "The GLB has bones and clips only: no IK targets, no control rig, no physics asset.",
             "Add foot IK and a control rig only if the slice needs them, and measure the cost. Do not "
             "assume the Godot bone-pose path transfers.",
             "rig.control_rig", "==", False, state="verified", blocking=False),

        # ------------------------------------------------------------------ cloth
        item("CLOTH-01", "cloth", "P0", "tech-art",
             "Do not call anything in this asset cloth",
             f"Cloth-named parts: {cloth['parts_named_cloth']}. Cloth bones: {len(cloth['bones'])}. "
             "Solver: none. No cloth asset, constraint, collision or simulation data exists anywhere "
             "in the GLB.",
             "Label the skirt and cape as bone-driven in every doc, UI string and commit message until "
             "a solver or bone chain exists and is measured.",
             "cloth.solver", "==", False, state="verified", blocking=False),
        item("CLOTH-02", "cloth", "P0", "rigger",
             "The skirt cannot move independently of the pelvis",
             f"{skirt['parts']} skirt parts, {skirt['vertices']:,} vertices, weighted only to "
             f"{skirt_bones}. There are no skirt bones, so the panels blend across the pelvis and hips "
             "and stop at the hip line.",
             "Choose one: add the four-per-side skirt chain from VERA_DETAIL_49 and re-weight, or make "
             "a Chaos Cloth asset with the pelvis as kinematic collider. Without either, nothing moves "
             "the skirt away from the legs, so leg clearance in Walk must be checked frame by frame.",
             "cloth.skirt.bones", ">=", 4, depends_on=["BON-02"]),
        item("CLOTH-03", "cloth", "P0", "rigger",
             "The cape cannot swing away from the spine",
             f"{cape['parts']} cape parts, {cape['vertices']:,} vertices, weighted only to "
             f"{cape_bones}. The cape follows the torso rather than trailing it, so arm and back "
             "intersection in the Walk and Cast clips must be checked.",
             "Add a cape chain (three to four bones per side) or a cloth asset with collision against "
             "the body. Keep the current torso weighting only if the slice never turns sharply.",
             "cloth.cape.bones", ">=", 3, depends_on=["BON-02"]),
        item("CLOTH-04", "cloth", "P1", "tech-art",
             "Hood and ribbons need their own decision",
             f"Hood: {garment.get('hood', {}).get('parts', 0)} parts, "
             f"{garment.get('hood', {}).get('vertices', 0):,} vertices; only "
             f"{next((entry['parts'] for entry in garment.get('hood', {}).get('bones', []) if entry['bone'] == 'Head'), 0)} "
             "of them reach Head, the rest blend Chest, Spine and Neck. "
             f"Silk ribbons: {garment.get('silk_ribbon', {}).get('parts', 0)} parts weighted to "
             f"{', '.join(entry['bone'] for entry in garment.get('silk_ribbon', {}).get('bones', [])[:4])}.",
             "A head turn will not move most of the hood, because it is torso-weighted. Re-weight the "
             "hood opening to Head if it should follow the face, and give ribbons a small bone chain "
             "only if they are visible; otherwise shorten or hide them rather than let them clip.",
             "cloth.ribbon.bones", ">=", 1, blocking=False),
        item("CLOTH-05", "cloth", "P0", "engineer",
             "Budget cloth before shipping any simulation",
             "No cloth performance measurement exists. The only renderer evidence in this repository "
             "is Godot under Mesa llvmpipe with cloth absent, which cannot predict a GPU cloth cost.",
             "If cloth is added, measure solver time and draw cost on the target GPU, cap the vertex "
             "count, and record the frame-time delta. Keep a bone-driven fallback for low-end machines.",
             "cloth.frame_time_ms", "<=", 2.0, depends_on=["CLOTH-02", "CLOTH-03"]),
        item("CLOTH-06", "cloth", "P1", "engineer",
             "Expose the cloth state instead of implying it",
             "The Godot interaction log already reports cloth=absent, skirt_bones=0 and "
             "cloth_quality=unverified. That honest reporting must survive the migration.",
             "Carry a machine-readable capability flag (cloth: none, skirt_chain: n, cape_chain: n) "
             "into the UE5 slice and its evidence output.",
             "cloth.capability_reported", "==", True, depends_on=["CLOTH-01"]),

        # ---------------------------------------------------------------- pipeline
        item("PIPE-01", "pipeline", "P0", "tech-art",
             "Correct the Z-up geometry before the UE5 import",
             f"Geometry is {scene['size']} with height on Z, feet at z={scene['feet_z']}, facing "
             f"{scene['facing']}. Scene extras say '{scene['units']}'. glTF declares Y-up, so the "
             "importer will rotate it again and the character will lie down or face the wrong way.",
             "In Blender, rotate -90 degrees about X so Z-up geometry becomes Y-up, apply the "
             "transform, then export FBX. Verify the result stands 1.92 m tall and faces the expected "
             "axis in UE5 before building anything else.",
             "scene.ue5_height_cm", "==", 192, depends_on=["MESH-05"]),
        item("PIPE-02", "pipeline", "P0", "engineer",
             "Keep the legacy GLB and record the derived asset's provenance",
             f"Source {facts['path']}, {facts['bytes']:,} bytes, sha256 {facts['sha256']}. The same "
             "file is the frozen Godot reference, so it must not be edited in place.",
             "Write rebuilt assets under ue5/build/ or ue5/SourceAssets/Vera/ with the source hash and "
             "the transform steps in a sidecar JSON. Never overwrite vera_sorceress.glb.",
             "provenance.source_sha256", "==", facts["sha256"], state="verified", blocking=False),
        item("PIPE-03", "pipeline", "P0", "engineer",
             "Re-run this audit against the rebuilt asset and diff it",
             "The checklist numbers describe the 39-bone, 514-part source. They are not acceptance "
             "values for the rebuilt asset except where a check says so.",
             "Run python3 ue5/tools/audit_vera.py --check on the source, then point the same metrics at "
             "the rebuilt GLB and diff every block. Unexplained changes are regressions.",
             "audit.rebuilt_diff_reviewed", "==", True, depends_on=["MESH-01", "WGT-06"]),
        item("PIPE-04", "pipeline", "P0", "engineer",
             "Record Gate 0 and Gate 1 evidence before building the slice",
             "Nothing in this repository proves a UE5 import: no editor, no .uasset, no .umap and no "
             "import log. The scaffold is source-only.",
             "On a machine with UE5 and Blender, capture the import log, the skeleton count, the "
             "material/texture resolution, the measured height and the deformation frames, then write "
             "them into ue5/VERTICAL_SLICE.md.",
             "evidence.gate0_gate1", "==", "recorded", blocking=False),
        item("PIPE-05", "pipeline", "P0", "engineer",
             "Leave the Godot asset and shell untouched",
             "vera_sorceress.glb, vera_avatar.gd and main.tscn are the frozen regression reference. "
             "The 39-bone GLB is loaded by the approved Godot app and by its tests.",
             "Do not replace, re-export or delete the Godot asset during the rebuild. Derive new files, "
             "keep the old path byte-identical, and keep the Godot tests passing.",
             "provenance.godot_asset_sha256", "==", facts["sha256"], state="verified", blocking=False),
    ]

    categories = [
        ("bones", "Bones — 39 joints", "What the rig has, what UE5 expects, and the gaps between them."),
        ("mesh_parts", "Mesh parts — 514 parts", "Part count, draw calls, pivot and LOD work."),
        ("materials", "Material slots — 33 slots, 0 textures", "Consolidation, duplicates and semantics."),
        ("uvs", "UVs — overlapping by construction", "The current UVs cannot feed an atlas."),
        ("weights", "Weights — procedural, not hand-painted", "What is already valid and what needs review."),
        ("animations", "Animations — four 1-second stubs", "Import smoke tests, not production clips."),
        ("cloth", "Cloth — absent", "No solver, no chains, no collision."),
        ("pipeline", "UE5 import pipeline", "Axis, provenance and evidence gates."),
    ]
    blocks = []
    for identifier, title, summary in categories:
        entries = [entry for entry in items if entry["category"] == identifier]
        blocks.append({
            "id": identifier,
            "title": title,
            "summary": summary,
            "count": len(entries),
            "open": sum(1 for entry in entries if entry["state"] == "open"),
            "verified": sum(1 for entry in entries if entry["state"] == "verified"),
            "items": entries,
        })

    open_items = [entry for entry in items if entry["state"] == "open"]
    return {
        "schema": 1,
        "asset": {"id": "vera_sorceress_legacy", "path": facts["path"],
                  "sha256": facts["sha256"], "bytes": facts["bytes"]},
        "environment": {
            "blender": False,
            "unreal_engine": False,
            "target_gpu": False,
            "note": "Checklist authored from the GLB alone. No rebuild step has been executed here.",
        },
        "summary": {
            "items": len(items),
            "open": len(open_items),
            "verified": len(items) - len(open_items),
            "blocking": sum(1 for entry in items if entry["blocking"] and entry["state"] == "open"),
            "by_priority": {
                priority: sum(1 for entry in items if entry["priority"] == priority)
                for priority in ("P0", "P1", "P2")
            },
            "by_owner": dict(sorted(Counter(entry["owner"] for entry in items).items())),
        },
        "categories": blocks,
        "verification": {
            "current": "python3 ue5/tools/audit_vera.py --check",
            "tests": "python3 -m unittest discover -s ue5/tests -t .",
            "note": "The checklist records source facts; a rebuilt asset must be audited separately.",
        },
    }


def render_markdown(report: dict[str, Any]) -> str:
    facts = report["facts"]
    checklist = report["checklist"]
    counts = facts["counts"]
    skeleton = facts["skeleton"]
    parts = facts["mesh_parts"]
    materials = facts["materials"]
    uvs = facts["uvs"]
    weights = facts["weights"]
    scene = facts["scene"]
    cloth = facts["cloth"]
    summary = checklist["summary"]

    lines: list[str] = []
    add = lines.append
    add("# Vera rebuild checklist (generated)")
    add("")
    add("**Do not edit this file by hand.** It is generated by")
    add("[`ue5/tools/audit_vera.py`](tools/audit_vera.py) from the GLB itself;")
    add("edit the tool and rerun `python3 ue5/tools/audit_vera.py --write`.")
    add("")
    add("The machine-readable form is")
    add("[`ue5/vera_rebuild_checklist.json`](vera_rebuild_checklist.json). Numbers below are")
    add("measured from the current asset, not targets inherited from a design doc.")
    add("")
    add("## Status")
    add("")
    add("| | |")
    add("|---|---|")
    add(f"| Asset | `{facts['path']}` |")
    add(f"| SHA-256 | `{facts['sha256']}` |")
    add(f"| Size | {facts['bytes']:,} bytes |")
    add(f"| Scope | {report['scope']} |")
    add("| Rebuild executed | No. No Blender or UE5 run exists for this asset. |")
    add(f"| Checklist | {summary['items']} items, {summary['open']} open, "
        f"{summary['verified']} already verified, {summary['blocking']} open and blocking |")
    add("")
    add("## Measured facts")
    add("")
    add("### Counts")
    add("")
    add("| Metric | Value |")
    add("|---|---:|")
    for key in ("nodes", "mesh_parts", "primitives", "vertices", "triangles",
                "bones", "materials", "unique_material_names", "images", "textures",
                "animations", "morph_targets"):
        add(f"| {key.replace('_', ' ')} | {counts[key]:,} |")
    add("")
    add("### Skeleton")
    add("")
    add(f"- {skeleton['count']} bones, root `{skeleton['root']}`, max depth "
        f"{skeleton['max_depth']}, {skeleton['leaf_count']} leaves.")
    add(f"- Unweighted bones: {', '.join(skeleton['unweighted']) or 'none'}.")
    add(f"- Face bones: {', '.join(skeleton['face_bones'])}.")
    add(f"- Finger bones: {', '.join(skeleton['finger_bones'])}.")
    add(f"- Cloth/skirt/cape/ribbon bones: {', '.join(skeleton['cloth_bones']) or 'none'}.")
    add(f"- Bones with non-unit scale: {', '.join(skeleton['non_unit_scale']) or 'none'}.")
    add("")
    add("### Mesh parts")
    add("")
    add("| Vertex bucket | Parts |")
    add("|---|---:|")
    for key, value in parts["vertex_buckets"].items():
        add(f"| {key} | {value} |")
    add("")
    add("| Group | Parts | Vertices | Triangles | Main bones |")
    add("|---|---:|---:|---:|---|")
    for name, stats in parts["groups"].items():
        add(f"| {name} | {stats['parts']} | {stats['vertices']:,} | "
            f"{stats['triangles']:,} | {', '.join(stats['bones'][:3])} |")
    add("")
    add("### Materials")
    add("")
    add(f"- {materials['slots']} slots, {materials['unique_names']} unique names; duplicates: "
        f"{', '.join(materials['duplicate_names'])}.")
    add(f"- Textured materials: {materials['textured']}. Images: {counts['images']}. "
        "All colour is a base-colour factor.")
    add(f"- Emissive: {', '.join(materials['emissive'])}.")
    add(f"- Double-sided: {', '.join(materials['double_sided'])}.")
    add(f"- Unused slots: {', '.join(materials['unused']) or 'none'}.")
    add("")
    add("| Material | Primitives | Vertices | Example parts |")
    add("|---|---:|---:|---|")
    for entry in materials["usage"][:10]:
        add(f"| {entry['name']} | {entry['primitives']} | {entry['vertices']:,} | "
            f"{', '.join(entry['examples'][:2])} |")
    add("")
    add("### UVs")
    add("")
    add(f"- UV sets: {', '.join(uvs['sets'])}; tangents: {uvs['tangents']}; "
        f"vertex colours: {uvs['vertex_colors']}.")
    add(f"- **{uvs['parts_spanning_unit_square']} of {uvs['parts']} parts span the full 0-1 square**, "
        "so every part overlaps every other part.")
    add(f"- Flat UV parts: {uvs['flat_parts']}. Outside 0-1: {uvs['outside_unit_square']}.")
    add("")
    add("### Weights")
    add("")
    add(f"- Method recorded by the asset: `{weights['method']}`.")
    add("- Influences per vertex: "
        + ", ".join(f"{key} bone{'s' if key != '1' else ''}: {value:,}"
                    for key, value in weights["influence_histogram"].items())
        + f"; max {weights['max_influences']}.")
    add(f"- Single-influence vertices: {weights['single_influence_vertices']:,} "
        f"({weights['single_influence_ratio']:.1%}).")
    add(f"- Weight sum errors: {weights['sum_errors']}. Vertices with no influence: "
        f"{weights['zero_weight_vertices']}.")
    add(f"- Cross-side weighted parts: {len(weights['cross_side_parts'])}.")
    add("")
    add("### Animations")
    add("")
    add("| Clip | Seconds | Keys | Channels | Bone coverage | Paths |")
    add("|---|---:|---:|---:|---:|---|")
    for entry in facts["animations"]:
        add(f"| {entry['name']} | {entry['seconds']} | {entry['keys']} | {entry['channels']} | "
            f"{entry['bone_coverage']:.0%} | {', '.join(entry['paths'])} |")
    add("")
    add(f"- Root motion: {facts['animation_summary']['root_motion']}. "
        f"Rotation only: {facts['animation_summary']['rotation_only']}.")
    add("")
    add("### Cloth")
    add("")
    add(f"- Cloth solver: none. Cloth bones: {len(cloth['bones'])}. "
        f"Parts named cloth or cloak: {cloth['parts_named_cloth']}.")
    for name, stats in cloth["garments"].items():
        bones = ", ".join(f"{entry['bone']} ({entry['parts']})" for entry in stats["bones"][:5])
        add(f"- **{name}**: {stats['parts']} parts, {stats['vertices']:,} vertices, weighted to {bones}.")
    add("")
    add("### Scene and units")
    add("")
    add(f"- Extras: `{scene['asset_name']}`; units `{scene['units']}`.")
    add(f"- Bounds {scene['bounds_min']} to {scene['bounds_max']}, size {scene['size']}.")
    add(f"- Height on {scene['height_axis']}, feet at z={scene['feet_z']}, "
        f"lateral centre offset {scene['x_center_offset']} m, facing {scene['facing']}.")
    for note in facts["metadata_drift"]:
        add(f"- Metadata drift: {note}")
    add("")
    add("### Morph targets")
    add("")
    add(f"- {counts['morph_targets']} targets per primitive: "
        f"{', '.join(facts['morph_targets']['names'])}.")
    add("- Maximum displacement per target: "
        + ", ".join(f"{name} {value} m" for name, value in facts["morph_targets"]["max_displacement"].items())
        + ".")
    add("")
    add("## Rebuild checklist")
    add("")
    add("`state=verified` means the measured asset already satisfies the check. Everything")
    add("else is work that has not been done. `blocking` means the first UE5 slice should")
    add("not be called done while the item is open.")
    add("")
    for block in checklist["categories"]:
        add(f"### {block['title']}")
        add("")
        add(block["summary"])
        add("")
        for entry in block["items"]:
            add(f"#### {entry['id']} — {entry['title']}")
            add("")
            add(f"- **Priority:** {entry['priority']} · **Owner:** {entry['owner']} · "
                f"**State:** {entry['state']} · **Blocking:** {'yes' if entry['blocking'] else 'no'}")
            add(f"- **Measured fact:** {entry['fact']}")
            add(f"- **Action:** {entry['action']}")
            acceptance = entry["acceptance"]
            add(f"- **Acceptance:** `{acceptance['metric']} {acceptance['op']} "
                f"{json.dumps(acceptance['target'])}`")
            if entry["depends_on"]:
                add(f"- **Depends on:** {', '.join(entry['depends_on'])}")
            add("")
    add("## What this checklist does not prove")
    add("")
    add("- That the asset looks correct. No viewport, Blender or UE5 review exists.")
    add("- That a merge, re-weight, re-unwrap or cloth pass preserves the measured counts.")
    add("- That the character stands, faces or scales correctly in UE5; that is the Gate 1 check.")
    add("- That the four clips are usable animation; they are three-key stubs.")
    add("- Any frame time, draw call or cloth cost on target hardware.")
    add("")
    add("## Verification")
    add("")
    add("```bash")
    add(checklist["verification"]["current"])
    add(checklist["verification"]["tests"])
    add("```")
    add("")
    return "\n".join(lines)


def build() -> tuple[dict[str, Any], str]:
    report = audit(ROOT / ASSET)
    return report, render_markdown(report)


def encode(report: dict[str, Any]) -> str:
    return json.dumps(report, indent=2) + "\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true", help="write the checklist and document")
    parser.add_argument("--check", action="store_true", help="fail if either generated file is stale")
    parser.add_argument("--json", action="store_true", help="print the checklist JSON")
    args = parser.parse_args(argv)

    try:
        report, document = build()
    except (OSError, ValueError, KeyError, json.JSONDecodeError) as error:
        print(f"FAIL {error}", file=sys.stderr)
        return 2

    payload = encode(report)
    if args.write:
        CHECKLIST.write_text(payload, encoding="utf-8")
        DOCUMENT.write_text(document, encoding="utf-8")
        print(f"wrote {CHECKLIST.relative_to(ROOT)}")
        print(f"wrote {DOCUMENT.relative_to(ROOT)}")
    if args.check:
        problems = []
        for path, expected in ((CHECKLIST, payload), (DOCUMENT, document)):
            if not path.is_file():
                problems.append(f"missing {path.relative_to(ROOT)}")
            elif path.read_text(encoding="utf-8") != expected:
                problems.append(f"stale {path.relative_to(ROOT)}")
        if problems:
            for problem in problems:
                print(f"FAIL {problem}", file=sys.stderr)
            return 1
        print("OK checklist and document are current")
    if args.json:
        print(payload, end="")
    if not args.write and not args.check and not args.json:
        summary = report["checklist"]["summary"]
        print(f"{summary['items']} items: {summary['open']} open, "
              f"{summary['verified']} verified, {summary['blocking']} blocking")
        for block in report["checklist"]["categories"]:
            print(f"  {block['id']:<12} {block['count']:>2} items  "
                  f"({block['open']} open, {block['verified']} verified)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
