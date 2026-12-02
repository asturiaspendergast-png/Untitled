# Vera Detail 49 — Blender implementation checklist

**Companion to:** [VERA_DETAIL_49.md](VERA_DETAIL_49.md)  
**Script:** [scripts/vera_detail_49_blender.py](../scripts/vera_detail_49_blender.py)  
**Verifier:** [scripts/vera_detail_49_verify.py](../scripts/vera_detail_49_verify.py) (pure Python; no Blender needed)  
**Status:** run in Blender 4.4.3 against the current asset; the exported GLB passes the verifier.

This checklist turns the 49-bone specification into a concrete Blender pass. It adds two clavicles and eight skirt bones to a **copy** of the current 39-bone armature. It does not replace `vera_sorceress.glb` or touch the current Godot runtime.

## 0. Safety rules

- [ ] Work from a copy. Never point `--blend-out` or `--glb-out` at `vera_sorceress.glb`, `vera_avatar.gd`, `main.tscn`, or any current asset.
- [ ] Back up the source `.blend` before running with `--force`.
- [ ] Keep the current 39-bone files unchanged.
- [ ] Use Blender 4.0+; the script checks the version.
- [ ] Use metres and scale `1.0`. The script validates the armature against Vera’s Z-up rest heads and stops on a mismatch.

The current 39-bone asset remains the shipping body until the detail asset passes every check below and a visual review.

## 1. Prepare the source

- [ ] Open the existing Vera Blender source, or import the current GLB into a clean Blender scene.
- [ ] Confirm the armature contains exactly the 39 current bones:

```text
RigRoot Pelvis Spine Chest Neck Head
Shoulder_L Elbow_L Hand_L Shoulder_R Elbow_R Hand_R
Hip_L Knee_L Ankle_L Foot_L Hip_R Knee_R Ankle_R Foot_R
Staff StaffTop
Jaw Mouth_L Mouth_R Eye_L Eye_R Brow_L Brow_R
Finger_L_0..3 Finger_R_0..3 Thumb_L Thumb_R
```

- [ ] Confirm the face and staff bones are present and weighted.
- [ ] Confirm the armature is in Vera’s Z-up source space. The script checks these rest heads:

```text
Pelvis       (0.000, 0.015, 0.980)
Shoulder_L   (-0.135, 0.005, 1.380)
Shoulder_R   (+0.135, 0.005, 1.380)
```

- [ ] If the armature was imported Y-up or scaled, fix the import/apply the transform. Do not bypass the space check.
- [ ] Run the pure self-test before opening Blender:

```bash
python3 scripts/vera_detail_49_blender.py --self-test
# SELF_TEST OK current_bones=39 detail_bones=49 max_skirt_influences=3
```

- [ ] Run the verifier self-test too. It checks the 39/49 contract and the skirt weight rule without reading any asset:

```bash
python3 scripts/vera_detail_49_verify.py --self-test
# DETAIL_49_VERIFY_SELF_TEST OK
```

## 2. Run the bone/weight pass

From the repository root:

```bash
blender --background --python scripts/vera_detail_49_blender.py -- \
  --input path/to/vera_source.blend \
  --blend-out path/to/vera_sorceress_detail49.blend \
  --glb-out path/to/vera_sorceress_detail49.glb
```

- [ ] Use `--force` only after the output paths are backed up.
- [ ] If the source is a `.glb`, the script imports it into a clean scene first. A `.blend` source is preferred because it preserves the scene and material setup.
- [ ] Read the printed result. It must include:

```text
VERA_DETAIL_49 bones=49 armor_parts=10 skirt_parts=124
```

The script refuses to continue if the input has anything other than the current 39 bones, if the space check fails, if the armor parts are missing, or if the skirt count is not 124.

When a GLB is written, the script then repairs the export in place and prints:

```text
REPAIRED_EXPORT_SPACE joints=49
```

Blender 4.4.3 exports bone nodes as authored but rotates mesh vertices by `+90° X` and writes bind matrices that leave every joint with a residual rotation. The repair undoes the vertex rotation and rebuilds `inverseBindMatrices` from the joint rest transforms, so skin and geometry share the asset's Z-up space. Do not remove it; the verifier reports the defect if it is missing or if a different Blender version behaves differently.

## 3. Verify the bones

In Blender, select the armature and check:

- [ ] Exactly **49** bones.
- [ ] `Clavicle_L` and `Clavicle_R` are children of `Chest`.
- [ ] `Shoulder_L` is a child of `Clavicle_L`; `Shoulder_R` is a child of `Clavicle_R`.
- [ ] The shoulder heads and tails did not move when reparented.
- [ ] `Skirt_L_0..3` form a chain under `Pelvis`.
- [ ] `Skirt_R_0..3` form a chain under `Pelvis`.
- [ ] All ten new bones have `use_deform` enabled.
- [ ] `Staff`, `StaffTop`, and the seven face bones are unchanged.

Clavicle rest positions:

```text
Clavicle_L: head (-0.020, 0.005, 1.380)  tail (-0.135, 0.005, 1.380)
Clavicle_R: head (+0.020, 0.005, 1.380)  tail (+0.135, 0.005, 1.380)
```

Skirt rest positions:

```text
Skirt_L_0: (-0.155, -0.118, 1.035) -> (-0.155, -0.118, 0.82625)
Skirt_L_1: (-0.155, -0.118, 0.82625) -> (-0.155, -0.118, 0.61750)
Skirt_L_2: (-0.155, -0.118, 0.61750) -> (-0.155, -0.118, 0.40875)
Skirt_L_3: (-0.155, -0.118, 0.40875) -> (-0.155, -0.118, 0.20000)
```

Mirror x for the right side.

## 4. Verify the armor weights

The script moves only these five parts per side:

```text
L_shoulder L_pauldron L_pauldron_gem L_pauldron_trim_1 L_pauldron_trim_2
R_shoulder R_pauldron R_pauldron_gem R_pauldron_trim_1 R_pauldron_trim_2
```

- [ ] Each of those ten objects has exactly one vertex group: `Clavicle_L` or `Clavicle_R`.
- [ ] Every vertex in those objects has weight `1.0`.
- [ ] `L_upper_arm` / `R_upper_arm` still have their existing shoulder/elbow blend.
- [ ] `L_cuff` / `R_cuff` still have their existing hand/elbow blend.
- [ ] The shoulder cap and pauldron move with the clavicle, while the upper arm still follows the shoulder.

The current weights to preserve:

```text
L_upper_arm: 50.07% Shoulder_L, 49.93% Elbow_L
L_cuff:      72.71% Hand_L,     27.29% Elbow_L
R_upper_arm: 50.07% Shoulder_R, 49.93% Elbow_R
R_cuff:      72.71% Hand_R,     27.29% Elbow_R
```

## 5. Verify the skirt weights

- [ ] All **124** mesh objects whose names contain `skirt` are weighted to the skirt chains.
- [ ] Left and right panels never cross sides.
- [ ] Below the waist blend, each vertex has at most two skirt influences.
- [ ] In the 3 cm waist blend, a vertex may have `Pelvis` plus two skirt bones; never more than three influences.
- [ ] Every vertex weight set sums to `1.0`.
- [ ] The top edge of the skirt stays attached to the pelvis.
- [ ] Rotating `Skirt_L_0` or `Skirt_R_0` moves the skirt without moving any body part.
- [ ] Rotating `Skirt_L_3` or `Skirt_R_3` moves the hem and leaves the face and staff still.

Useful manual test rotations:

```text
Skirt_L_0  X +10°   -> waist/upper skirt moves
Skirt_L_1  X +10°   -> upper-middle skirt moves
Skirt_L_2  X +10°   -> lower-middle skirt moves
Skirt_L_3  X +10°   -> hem moves
```

The skirt is a back half-skirt. Do not add eight radial bones; four vertical segments per side follow the actual panels.

## 6. Verify the rest pose

- [ ] The original 39-bone rest pose is unchanged.
- [ ] No armor or skirt vertex shifts at rest.
- [ ] No face, staff, finger, or leg part was reweighted.
- [ ] The 20° jaw-isolation test still holds.
- [ ] The 39-bone source asset still passes its own checks.

Run the existing checks against the current, untouched asset:

```bash
python3 -m vera_bishop.tools.verify_godot_rig
python3 -m unittest vera_bishop.tests.test_godot_scene
```

Expected current result: **39 bones**, bind error **4.98 × 10⁻⁷ m**, no problems. These checks are not supposed to run against the 49-bone detail asset.

The detail asset has its own rest-pose and weight gate, and it runs on the exported GLB without Blender:

```bash
python3 scripts/vera_detail_49_verify.py \
  --source vera_bishop/limbs/godot_project/assets/characters/vera_sorceress.glb \
  --detail path/to/vera_sorceress_detail49.glb
```

Expected:

```text
DETAIL_49_VERIFY source_bones=39 detail_bones=49 meshes=514 armor=10 skirt=124
OK
```

It compares the two GLBs directly: joint counts and names, every parent edge except the two intentional shoulder reparents, every original rest head, every mesh vertex at rest, the ten armor parts at 100% clavicle, the 124 skirt parts against the height/side rule, and every other mesh's weights. Any failure prints one `FAIL` line per problem and exits non-zero. Add `--json` for the full report. It checks rest pose and weights only; it does not prove skinning motion, so the Blender and Godot checks below still apply.

## 7. Export and Godot preview

- [ ] Export the detail GLB with `export_yup=False`. The source is authored Z-up and the current renderer applies the `-90° X` correction.
- [ ] Import space is corrected automatically, and the pose must be cleared with it. A GLB authored Z-up is laid on its back by a spec-conformant glTF importer, so the script rotates the armature and meshes by `-90° X` and then clears the imported pose. Without the pose clear the saved scene keeps a pose/rest difference.
- [ ] Run `scripts/vera_detail_49_verify.py` against the exported GLB before opening Godot; it must print `OK`.
- [ ] Do not export animation clips into the detail asset; the detail rig is driven by frames.
- [ ] Put the detail GLB and its `.import` beside the current assets with a distinct name:

```text
vera_sorceress_detail49.glb
```

- [ ] Create a separate detail preview scene. Do not point `main.tscn` at the detail asset.
- [ ] Import in Godot and confirm **49 bones** and no new import errors.
- [ ] Confirm the current `main.tscn` still loads `vera_sorceress.glb`.
- [ ] Confirm the current 39-bone tests still pass.

## 8. Visual review

- [ ] Front, three-quarter, side, and back views.
- [ ] Shoulders raised, lowered, and rotated; no pauldron tearing.
- [ ] Skirt at rest, walking, and a 10° sway; no waist gap or leg clipping.
- [ ] Face, jaw, eyes, brows, and staff unchanged.
- [ ] No detached neon strips on the skirt.
- [ ] No stretched vertices at the left/right skirt boundary.

## 9. Rollback

If any check fails:

1. Delete the detail `.blend`, detail `.glb`, `.import`, and preview scene.
2. Leave the current 39-bone asset and scripts untouched.
3. Do not patch the current asset to compensate.

The detail asset is an additive branch, not a replacement.

## 10. Known limitations

- The script has been run in Blender 4.4.3 in this workspace against the current 39-bone GLB: 49 bones, 10 armour parts, 124 skirt parts, and a GLB that passes `scripts/vera_detail_49_verify.py`. Import-space and pose handling are version-sensitive; re-run the verifier before trusting an asset built with a different Blender.
- Bone roll is set to zero. The local axes of the new bones must be reviewed before the `detail` frame’s Euler values are treated as final animation channels.
- The skirt driver is not implemented. The asset supports manual/cloth-driven skirt rotations; a deterministic lag driver is a later step.
- The cape and ribbon panels remain on their current bones.
- Finger PIP/DIP, thumb chains, subtalar/toe bones, and Unreal Control Rig work are outside Detail 49.
- No headset or Unreal validation exists for this pass.
