# Vera Detail 49 — skirt and clavicle rig specification

**Status:** bone and weight pass implemented; the 49-bone GLB is exported and passes the rest/weight verifier. No Godot or visual review yet.  
**Date:** 2026-11-07.  
**Scope:** a parallel 49-bone Vera asset. The current 39-bone Godot runtime, its GLB, scripts, scene, tests, and verifier remain unchanged.  
**Implementation artifacts:** [Blender checklist](VERA_DETAIL_49_BLENDER_CHECKLIST.md) · [bone/weight script](../scripts/vera_detail_49_blender.py)

## 1. Purpose

Vera’s anatomy already describes 58 joints, but the rendered asset has 39 bones. This specification adds the two details that use geometry Vera already has:

1. **Clavicles**, so the shoulder cap and pauldron can lift without being dragged by the upper arm.
2. **Skirt chains**, so the back skirt can bend independently of the pelvis.

It deliberately does **not** add finger PIP/DIP bones, thumb chains, subtalar/toe bones, cape bones, or ribbon bones. Those are later tiers.

The result is a **49-bone detail asset**:

```text
39 current Vera bones
+ 2 clavicles
+ 8 skirt bones
= 49 bones
```

The current 39-bone asset remains the canonical Godot body until the detail asset passes its own checks and a visual review.

## 2. Hard constraints

The following must not change in this work:

- `vera_bishop/limbs/godot_project/assets/characters/vera_sorceress.glb`
- `vera_bishop/limbs/godot_project/vera_avatar.gd`
- `vera_bishop/limbs/godot_project/main.tscn`
- `vera_bishop/branches/expression/rig.py`
- `vera_bishop/tools/extend_rig.py`
- `vera_bishop/tools/verify_godot_rig.py`
- `vera_bishop/tests/test_godot_scene.py`
- The existing 39-bone `ALL_BONES` contract.

The detail work is additive:

- a new detail asset;
- a new detail bone contract;
- a new detail avatar/scene for preview;
- a new detail verifier and tests.

The current 39-bone tests must continue to pass unchanged. A detail asset with 49 joints must never be placed at the current `vera_sorceress.glb` path.

## 3. Current evidence

Measured from the current `vera_sorceress.glb`:

| Item | Value |
|---|---:|
| Current bones | 39 |
| Anatomy joints | 58 |
| Anatomy joints with a bone | 42 |
| Intent-only finger PIP/DIP joints | 16 |
| Current mesh primitives | 514 |
| Skirt mesh nodes | 124 |
| Skirt vertices | 2,132 |

The skirt is a **back skirt**, not a full circular skirt. Binning its 2,132 vertices by 45° around the pelvis gives:

| Angular sector | Vertices |
|---|---:|
| 0–45° | 459 |
| 45–90° | 607 |
| 90–135° | 0 |
| 135–180° | 0 |
| 180–225° | 0 |
| 225–270° | 0 |
| 270–315° | 610 |
| 315–360° | 456 |

Four of the eight radial sectors are empty. That is why this design uses **four vertical skirt segments per side** instead of eight radial skirt bones. The eight-bone budget is the same; the bones follow the geometry that exists.

The skirt is also not rigidly weighted. The current base panels already blend:

| Panel | Pelvis | Hip | Spine | Chest |
|---|---:|---:|---:|---:|
| `left_skirt_outer` | 107.956 | 26.989 | 0.580 | 0.475 |
| `left_skirt_lining` | 71.989 | 17.997 | 0.007 | 0.006 |
| `right_skirt_outer` | 107.956 | 26.989 | 0.580 | 0.475 |
| `right_skirt_lining` | 71.989 | 17.997 | 0.007 | 0.006 |

Those values are sums of per-vertex weights, not vertex counts. The detail rig replaces the lower panel weights with skirt-chain weights while preserving a pelvis anchor at the waist.

The shoulder armor is different:

| Part | Current weights |
|---|---|
| `L_shoulder` | 100% `Shoulder_L` |
| `L_pauldron` | 100% `Shoulder_L` |
| `L_pauldron_gem` | 100% `Shoulder_L` |
| `L_pauldron_trim_1` | 100% `Shoulder_L` |
| `L_pauldron_trim_2` | 100% `Shoulder_L` |
| `L_upper_arm` | 50.07% `Shoulder_L`, 49.93% `Elbow_L` |
| `L_cuff` | 72.71% `Hand_L`, 27.29% `Elbow_L` |

`L_upper_arm` and `L_cuff` must **not** be rebound to the clavicle. Atlas-style rigid rebinding would destroy their existing elbow/hand blend. Only the five armor/shoulder-cap parts move to the clavicle.

The same pattern applies on the right.

## 4. Bone list and hierarchy

### 4.1 New bones

Append these ten bones after the existing 39:

| Index | Bone | Parent | Purpose |
|---:|---|---|---|
| 39 | `Clavicle_L` | `Chest` | Lift/protract the left shoulder |
| 40 | `Clavicle_R` | `Chest` | Lift/protract the right shoulder |
| 41 | `Skirt_L_0` | `Pelvis` | Left skirt, waist segment |
| 42 | `Skirt_L_1` | `Skirt_L_0` | Left skirt, upper-middle segment |
| 43 | `Skirt_L_2` | `Skirt_L_1` | Left skirt, lower-middle segment |
| 44 | `Skirt_L_3` | `Skirt_L_2` | Left skirt, hem segment |
| 45 | `Skirt_R_0` | `Pelvis` | Right skirt, waist segment |
| 46 | `Skirt_R_1` | `Skirt_R_0` | Right skirt, upper-middle segment |
| 47 | `Skirt_R_2` | `Skirt_R_1` | Right skirt, lower-middle segment |
| 48 | `Skirt_R_3` | `Skirt_R_2` | Right skirt, hem segment |

`Shoulder_L` is reparented from `Chest` to `Clavicle_L`, and `Shoulder_R` from `Chest` to `Clavicle_R`, without changing their global rest transforms.

### 4.2 Full detail hierarchy

```text
RigRoot
└── Pelvis
    ├── Spine
    │   └── Chest
    │       ├── Clavicle_L
    │       │   └── Shoulder_L
    │       │       └── Elbow_L
    │       │           └── Hand_L
    │       │               ├── Finger_L_0 … Finger_L_3
    │       │               └── Thumb_L
    │       ├── Clavicle_R
    │       │   └── Shoulder_R
    │       │       └── Elbow_R
    │       │           └── Hand_R
    │       │               ├── Finger_R_0 … Finger_R_3
    │       │               └── Thumb_R
    │       └── Neck
    │           └── Head
    │               ├── Jaw
    │               ├── Mouth_L, Mouth_R
    │               ├── Eye_L, Eye_R
    │               └── Brow_L, Brow_R
    ├── Hip_L
    │   └── Knee_L
    │       └── Ankle_L
    │           └── Foot_L
    ├── Hip_R
    │   └── Knee_R
    │       └── Ankle_R
    │           └── Foot_R
    ├── Skirt_L_0 → Skirt_L_1 → Skirt_L_2 → Skirt_L_3
    └── Skirt_R_0 → Skirt_R_1 → Skirt_R_2 → Skirt_R_3
```

`Staff` and `StaffTop` keep their current parentage and weights.

### 4.3 Exact rest pivots

All coordinates are in the GLB asset’s Z-up space, before the existing `model.rotation_degrees = Vector3(-90, 0, 0)` correction.

| Bone | Head | Tail |
|---|---|---|
| `Clavicle_L` | `(-0.020, 0.005, 1.380)` | `(-0.135, 0.005, 1.380)` |
| `Clavicle_R` | `(+0.020, 0.005, 1.380)` | `(+0.135, 0.005, 1.380)` |
| `Skirt_L_0` | `(-0.155, -0.118, 1.035)` | `(-0.155, -0.118, 0.82625)` |
| `Skirt_L_1` | `(-0.155, -0.118, 0.82625)` | `(-0.155, -0.118, 0.61750)` |
| `Skirt_L_2` | `(-0.155, -0.118, 0.61750)` | `(-0.155, -0.118, 0.40875)` |
| `Skirt_L_3` | `(-0.155, -0.118, 0.40875)` | `(-0.155, -0.118, 0.20000)` |
| `Skirt_R_0` | `(+0.155, -0.118, 1.035)` | `(+0.155, -0.118, 0.82625)` |
| `Skirt_R_1` | `(+0.155, -0.118, 0.82625)` | `(+0.155, -0.118, 0.61750)` |
| `Skirt_R_2` | `(+0.155, -0.118, 0.61750)` | `(+0.155, -0.118, 0.40875)` |
| `Skirt_R_3` | `(+0.155, -0.118, 0.40875)` | `(+0.155, -0.118, 0.20000)` |

The skirt coordinates use the measured skirt bounds:

- x: `-0.3058 … +0.3058`
- y: `-0.1506 … -0.0845`
- z: `0.1986 … 1.0564`

The chain center is `x = ±0.155`, `y = -0.118`. The four segments are each `0.20875 m` long. The waist anchor is `z = 1.035`, leaving the top 2 cm of the skirt geometry to blend into the pelvis.

## 5. Clavicle weighting

### 5.1 Parts moved to the clavicle

For each side, these five parts keep a **single influence** but change it from `Shoulder_*` to `Clavicle_*`:

```text
L_shoulder
L_pauldron
L_pauldron_gem
L_pauldron_trim_1
L_pauldron_trim_2

R_shoulder
R_pauldron
R_pauldron_gem
R_pauldron_trim_1
R_pauldron_trim_2
```

Set the dominant joint slot to the clavicle and weight to `1.0`; zero the other three influences.

### 5.2 Parts not moved

These keep their current weights exactly:

- `L_upper_arm`, `R_upper_arm`: existing shoulder/elbow blend.
- `L_cuff`, `R_cuff`: existing hand/elbow blend.
- All other body, face, and staff parts.

The upper arm and cuff still follow the clavicle indirectly because `Shoulder_*` is now a child of `Clavicle_*`. Their local weights do not need to change.

### 5.3 Clavicle rest preservation

For each clavicle:

1. Insert the clavicle node under `Chest`.
2. Set its global rest to a pure translation at the clavicle head, with identity rotation.
3. Reparent `Shoulder_*` under the clavicle.
4. Set the shoulder’s local translation so its global rest is unchanged.
5. Give the clavicle an inverse bind matrix of `T(-head)`.
6. Give the five armor parts the clavicle joint slot with weight 1.

Expected local transforms:

| Child | Parent | Local translation |
|---|---|---|
| `Clavicle_L` | `Chest` | `(-0.020, -0.007, 0.070)` |
| `Clavicle_R` | `Chest` | `(+0.020, -0.007, 0.070)` |
| `Shoulder_L` | `Clavicle_L` | `(-0.115, 0.000, 0.000)` |
| `Shoulder_R` | `Clavicle_R` | `(+0.115, 0.000, 0.000)` |

The exact right-side chest offset is mirrored: the clavicle head sits at `+0.020`, so its parent-local x is `+0.020`; the shoulder-local x is `+0.115`.

No rotation is baked into the clavicle rest. Animation rotates it about its head.

## 6. Skirt weighting

### 6.1 Parts in scope

Select every mesh node whose name contains `skirt`:

- `left_skirt_outer` and its `_neon_*` panels;
- `left_skirt_lining` and its `_neon_*` panels;
- `right_skirt_outer` and its `_neon_*` panels;
- `right_skirt_lining` and its `_neon_*` panels.

That is 124 mesh nodes and 2,132 vertices. Cape and ribbon panels are **not** in this pass; they remain on their current bones.

### 6.2 Side rule

For each vertex:

```text
side = L if x < 0 else R
```

The panels have a small center gap and no vertex exactly at `x = 0`, so this is deterministic.

### 6.3 Vertical blend rule

Use four segments per side. Define:

```text
z_top     = 1.035
z_hem     = 0.200
z_span    = z_top - z_hem          # 0.835
segment   = z_span / 4              # 0.20875
pelvis_lo = 1.005
pelvis_hi = 1.035
```

For every vertex:

```text
if z >= z_top:
    skirt = { Skirt_side_0: 1.0 }
elif z <= z_hem:
    skirt = { Skirt_side_3: 1.0 }
else:
    t = clamp((z_top - z) / z_span, 0.0, 1.0)
    u = t * 4.0

    if u >= 3.0:
        skirt = { Skirt_side_3: 1.0 }
    else:
        i = floor(u)
        f = u - i
        skirt = {
            Skirt_side_i:     1 - f,
            Skirt_side_(i+1): f,
        }

# Continuous waist blend: pure skirt at pelvis_lo, pure pelvis at pelvis_hi.
a = clamp((z - pelvis_lo) / (pelvis_hi - pelvis_lo), 0.0, 1.0)
weights = { bone: (1 - a) * weight for bone, weight in skirt.items() }
weights[Pelvis] = weights.get(Pelvis, 0.0) + a
```

Clamp `i` to `0..3`. Drop zero weights and normalize. Below the waist blend the maximum influence count is **2**; the blend adds `Pelvis`, so the maximum is **3**. All fit in `JOINTS_0` and `WEIGHTS_0` (four slots); do not add `JOINTS_1` for this pass.

The waist blend is deliberate. The skirt geometry extends to `z = 1.0564`, above the `Skirt_*_0` head at `1.035`. Without the pelvis blend, the top edge would move away from the belt when the skirt bone rotates.

### 6.4 What the weights replace

Remove the old `Pelvis`, `Hip_*`, `Spine`, and `Chest` influences from the lower skirt vertices. The new weights are the skirt bone chain plus the optional pelvis blend above `z = 1.005`.

The new detail asset therefore does **not** follow the current “every part is 100% one bone” rule. That rule is intentionally broken for the skirt to permit bending. The current 39-bone asset is unaffected.

### 6.5 Why not eight radial bones

StitchReaper has eight radial skirt joints because its skirt surrounds the hips. Vera’s skirt is a back half-skirt:

- four of eight 45° sectors contain zero vertices;
- the panels are left and right halves with a center gap;
- the useful deformation is vertical bend from waist to hem.

Four segments per side use all eight bones and follow the actual panel geometry. If Vera later gets a full circular skirt, a separate radial pass can be added; it should not be retrofitted to this asset.

## 7. Detail frame contract

The existing 39-bone frame remains unchanged. The detail renderer receives an optional `detail` object alongside the existing `bones` and `face` objects.

Example:

```json
{
  "v": 2,
  "op": "move",
  "pose": "walk",
  "bones": {
    "Spine": [3.1, 3.4, 0.0],
    "Shoulder_L": [4.2, 1.0, 0.0]
  },
  "face": {
    "Jaw": {"r": [2.1, 0.0, 0.0], "t": [0, 0, 0], "s": [1, 1, 1]}
  },
  "detail": {
    "Clavicle_L": [0.0, 2.5, 1.0],
    "Clavicle_R": [0.0, -2.5, -1.0],
    "Skirt_L_0": [2.0, 0.0, 0.0],
    "Skirt_L_1": [1.0, 0.0, 0.0],
    "Skirt_L_2": [0.5, 0.0, 0.0],
    "Skirt_L_3": [0.0, 0.0, 0.0],
    "Skirt_R_0": [2.0, 0.0, 0.0],
    "Skirt_R_1": [1.0, 0.0, 0.0],
    "Skirt_R_2": [0.5, 0.0, 0.0],
    "Skirt_R_3": [0.0, 0.0, 0.0]
  }
}
```

Rules:

- `detail` is optional.
- Missing detail bones mean identity rotation.
- Old 39-bone renderers ignore `detail`.
- `vera_bridge.gd` already forwards the whole frame; it needs no change.
- The detail avatar applies `detail` after `bones` and `face`.
- The existing `RigFrame.to_dict()` is not modified; a detail producer adds the block.

The producer now exists: `DetailRig.attach(frame)` in
`vera_bishop/branches/expression/rig_detail.py` returns the ordinary 39-bone
payload plus a `detail` block of all ten bones. It never mutates the frame, and
the existing tests still see exactly the payload they saw before. With no
explicit clavicle input it falls back to a quarter of the shoulder abduction;
the skirt lags its four segments behind pelvis tilt and half the mean hip-flexion
magnitude, so a stride drags the hem even though the hips alternate sign. Every axis is clamped to `±12°` because the new bones were authored
with zero roll and have not had a visual review.

### 7.1 Clavicle driver

The anatomy table already has `clavicle_l` and `clavicle_r` with `elevation` and `protraction` axes. They currently share the shoulder bone. The detail contract may use them as a rotation proxy:

```text
Clavicle_L = [0.0,  elevation,  protraction]
Clavicle_R = [0.0, -elevation, -protraction]
```

This is a rendering proxy for a plane joint, not a claim that the anatomical clavicle is a hinge. It gives the armor a shoulder-lift channel without changing the current anatomy table.

If no explicit clavicle channel is supplied, the first detail producer may derive a conservative follow value from the existing shoulder rotation. That derivation belongs in the detail rig, not in the current `rig.py`.

### 7.2 Skirt driver

The anatomy table has no skirt joints, so the skirt is an asset-level secondary layer. This specification defines the bones and weights; it does not require a cloth solver.

A first deterministic driver may lag pelvis and hip motion across `Skirt_*_0..3`, but that is a separate motion program. The asset is complete when the skirt bones can be rotated manually and the mesh follows without moving the body.

## 8. Implementation files

The Blender script, the verifier, and the frame driver now exist. The asset and
its renderer remain proposed:

| File | Purpose |
|---|---|
| `docs/VERA_DETAIL_49_BLENDER_CHECKLIST.md` | Implemented Blender runbook |
| `scripts/vera_detail_49_blender.py` | Implemented bone/weight pass |
| `scripts/vera_detail_49_verify.py` | Implemented pure-GLB rest/weight verifier |
| `vera_bishop/branches/expression/rig_detail.py` | Implemented 49-bone contract and detail frame driver |
| `vera_bishop/tests/test_rig_detail.py` | Implemented driver and contract tests |
| `vera_bishop/limbs/godot_project/assets/characters/vera_sorceress_detail49.glb` | Detail asset; exported to `build/detail49/` and rest/weight verified (not yet imported into Godot) |
| `vera_bishop/tools/verify_detail_rig.py` | Bind, weight, and motion checks (not yet written) |
| `vera_bishop/limbs/godot_project/vera_detail_avatar.gd` | Detail renderer (not yet written) |
| `vera_bishop/limbs/godot_project/os/scenes/vera_detail_preview.tscn` | Isolated preview scene (not yet written) |

No current asset, script, scene, or test is replaced.

The exported GLB is gated before any engine import by a verifier that needs neither Blender nor Godot:

```bash
python3 scripts/vera_detail_49_verify.py \
  --source vera_bishop/limbs/godot_project/assets/characters/vera_sorceress.glb \
  --detail path/to/vera_sorceress_detail49.glb
```

It checks §9.1 and the static half of §9.2 — joint count and names, parent edges, rest heads, rest vertices, armor and skirt weights, and untouched weights elsewhere — and prints `DETAIL_49_VERIFY source_bones=39 detail_bones=49 meshes=514 armor=10 skirt=124` followed by `OK`. The motion checks in §9.3 remain engine-side work.

## 9. Acceptance checks

The detail asset is accepted only when all of these pass.

### 9.1 Contract

- The GLB skin has exactly **49** joints.
- The first 39 joint names equal the current `ALL_BONES` exactly.
- The ten added names are exactly the list in §4.1.
- `Clavicle_L` is the parent of `Shoulder_L`; `Clavicle_R` is the parent of `Shoulder_R`.
- The four left skirt bones form a chain under `Pelvis`; the four right bones do the same.
- `Staff`, `StaffTop`, and all seven face bones are present and unchanged.

### 9.2 Rest pose

- Every original vertex has a rest-position error below `1e-4 m` when compared with the current 39-bone asset.
- The five armor parts per side are unchanged at rest after moving to the clavicle.
- The skirt is unchanged at rest after reweighting.
- No vertex has a weight sum outside `1.0 ± 1e-5`.
- No skirt vertex has more than three influences; below the waist blend, no more than two.
- No skirt vertex is influenced by both a left and a right skirt bone.

### 9.3 Motion

- A 10° rotation of each clavicle moves at least one armor vertex and leaves the face and staff still.
- A 10° rotation of each skirt bone moves at least one skirt vertex.
- Rotating a skirt bone does not move any non-skirt vertex.
- The upper arm and cuff keep their existing shoulder/elbow and hand/elbow blends; the clavicle must not overwrite them.
- The jaw-isolation result from the current rig remains true.

### 9.4 Compatibility

- `python -m vera_bishop.tools.verify_godot_rig` still passes against the current asset.
- `vera_bishop.tests.test_godot_scene` still passes unchanged.
- The current `main.tscn` still loads `vera_sorceress.glb`.
- The detail preview is a separate scene; it does not replace the current session body.
- Godot imports the detail GLB with 49 bones and no new import errors.

## 10. Implementation order

1. Approve this specification and the five-armor-part boundary.
2. Define the 49-bone contract and tests without touching `rig.py`.
3. In Blender, add the clavicles and reparent the shoulders while preserving global rest.
4. Add the eight skirt chain bones and the pelvis anchor.
5. Reweight the five armor parts per side to the clavicles.
6. Reweight the 124 skirt parts with the side/height rule.
7. Export `vera_sorceress_detail49.glb`.
8. Run the rest-pose and motion checks.
9. Preview in the isolated Godot detail scene.
10. Only then consider the Unreal/Control Rig path.

The current 39-bone body remains the shipping body throughout.

## 11. Known limitations

- The clavicle is a plane joint in anatomy but a rotation bone in the detail asset; the spec uses a rotation proxy.
- The skirt is a back half-skirt. It is not a full radial skirt, and the eight bones are chain segments, not radial spokes.
- Cape and ribbon panels remain on `Neck`, `Chest`, `Spine`, and `Pelvis`; they are not in this pass.
- There is no cloth simulation. The skirt bones are a driver surface, not a physics solver.
- The detail driver's gains, signs, and `±12°` clamp are reasoned, not rendered: with no 49-bone asset there has been no visual review of how the skirt and armour actually follow.
- Fingers remain one bone per digit; PIP/DIP is Tier 2.
- Thumbs remain one bone each; thumb PIP/DIP is Tier 3.
- Subtalar and toe remain shared on `Foot_*`; separate foot roll is a later pass.
- Godot, Unreal, and headset validation have not been run for this specification. The Blender pass has, in 4.4.3, and the exported GLB passes the rest/weight verifier; it has not been rendered.

## 12. Decision summary

| Decision | Choice | Reason |
|---|---|---|
| Target count | 49 | Current 39 + 2 clavicles + 8 skirt |
| Clavicle parts | 5 armor parts per side | `L_upper_arm` and `L_cuff` have real elbow blends |
| Skirt layout | 4 segments × 2 sides | Vera’s skirt is a back half-skirt; radial sectors 90–270° are empty |
| Skirt weights | 2 skirt influences; 3 including the pelvis blend | Allows bending without a waist seam |
| Current runtime | Unchanged | Exact 39-bone contract and tests stay green |
| Detail delivery | Parallel asset and scene | Clean rollback; no risk to Vera’s current body |

This is a design specification only. No current Vera script or asset has been changed.
