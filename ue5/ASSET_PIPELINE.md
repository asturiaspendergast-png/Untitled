# Asset cleanup and UE5 import package

> **Project detail.** Sequencing: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md);
> asset work is P3 and source-only until an engine host runs the import.

The provisional hero is the **StitchReaper PCVR v0.8 GLB**. It is staged under
`ue5/SourceAssets/StitchReaper/` so the scaffold does not depend on the ignored
`drive_dl/` folder being present. The original Drive pack remains untouched.

## Source

```text
ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb
sha256 20e8f0d38303f91ec030a62534b8afbb109035df89e6f321f3346d57f2ecd970
```

Observed from the GLB JSON:

| Property | Value |
|---|---|
| Bones | 60 |
| Mesh objects/parts | 152 |
| Materials | 19 |
| Embedded images/textures | 57 / 57 |
| Animations | `Idle_Breathing`, `Walk_Cycle`, `Hand_Finger_Curl_Test`, `Skirt_Sway_Test` |
| Status | Stable v0.8 proxy; not final |

The production pack says v0.8 is the stable playable proxy. v1.1 is a Blender
handoff/export gate, not a new rigged asset; no `.blend` exists in this
repository, and the pack itself records that no Unreal/OpenXR test has been
performed.

## Why this asset and not the Vera GLB

The Vera GLB is preserved as a legacy reference, but it is not the provisional
hero. Measured vertex by vertex in [VERA_REBUILD.md](VERA_REBUILD.md):

- 39 bones, no clavicle, no toe and no skirt, cape or ribbon bones;
- 514 separate mesh parts, 24,778 vertices and 47,076 triangles; 414 of the
  parts have 32 vertices or fewer;
- 33 material slots, 29 unique names, zero textures and zero images;
- 514 of 514 parts span the whole 0-1 UV square, so every part overlaps every
  other part;
- procedural four-influence weights, not hand-painted;
- four 1-second, three-key, rotation-only clips;
- no cloth, no solver and no skirt or cape chains.

Those are not disqualifying for a stylized prototype, but they are a much larger
character-art rebuild. The StitchReaper proxy already has 60 bones, embedded
textures and a skirt test, which makes it the better first import. This is a
provisional choice, not a permanent story decision.

## Vera legacy asset audit

The Vera GLB was audited by decoding its accessors, not by counting the JSON
top level. The result is a machine-readable rebuild checklist and a generated
human-readable version of the same data:

```text
ue5/vera_rebuild_checklist.json    50 items across 8 categories
ue5/VERA_REBUILD.md                generated from the same audit
ue5/tools/audit_vera.py            the audit and generator
```

| Fact | Measured |
|---|---:|
| Bones / mesh parts / materials | 39 / 514 / 33 |
| Vertices / triangles | 24,778 / 47,076 |
| Parts with 32 vertices or fewer | 414 |
| Textures / images | 0 / 0 |
| Unique material names | 29 (four duplicated) |
| Parts spanning the full 0-1 UV square | 514 of 514 |
| Max bone influences per vertex | 4 |
| Single-influence vertices | 15,644 (63.1%) |
| Animation clips | 4, all 1.0 s, 3 keys, rotation only |
| Skirt / cape bones | 0 / 0 |
| Skirt parts / vertices | 124 / 2,132 |
| Cape parts / vertices | 66 / 1,134 |
| Height on Z / feet at | 1.92 m / z=0.02 |

An earlier shorthand in this scaffold said the cape and skirt were "rigid to the
hips". That was imprecise. There is no cloth and there are no skirt or cape
bones, but the panels are blended: the skirt across `Pelvis`, `Hip_L` and
`Hip_R`, the cape across `Spine`, `Chest`, `Pelvis` and `Neck`. They cannot bend
independently of the torso, which is the constraint that matters for the slice.

The checklist states each item's acceptance metric, so a rebuilt asset can be
audited against it instead of against prose.

```bash
python3 ue5/tools/audit_vera.py --check
```

## Blender cleanup

Requirements: Blender 4.x, the staged GLB, and a machine with a viewport. The
script defaults to a **dry run**.

```bash
blender --background --python ue5/tools/blender_cleanup_stitchreaper.py -- \
  --source ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb \
  --report ue5/build/blender_dry_run.json
```

The dry run imports, counts, and reports without saving. After a manual viewport
review, apply the cleanup:

```bash
blender --background --python ue5/tools/blender_cleanup_stitchreaper.py -- \
  --source ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb \
  --apply \
  --blend ue5/build/StitchReaper_Hero.blend \
  --fbx ue5/build/StitchReaper_Hero.fbx \
  --glb ue5/build/StitchReaper_Hero.glb \
  --report ue5/build/blender_apply.json
```

The apply path:

- requires exactly one armature;
- refuses to join if any mesh is not skinned to that armature;
- joins the mesh parts, preserving vertex groups and the armature modifier;
- removes unused material slots;
- saves the `.blend`;
- exports FBX for UE5 and GLB for archival/inspection.

It does **not** retopologize, repaint, rebake textures, add LODs, add cloth, add
fingers, or produce final art. It is a consolidation/export helper, not a
character-art pass.

## UE5 import

Use the Unreal Editor Python plugin from the project:

```bash
UnrealEditor StitchReaperOS.uproject \
  -run=pythonscript \
  -script="ue5/tools/ue_import_stitchreaper.py"
```

The default destination is:

```text
/Game/StitchReaper/Characters/Hero
```

The script imports an FBX as a skeletal mesh with animations, materials and
textures. It is a recipe, not a verified build. After import, check:

1. Skeleton bone count is 60.
2. The character faces the expected direction and is at the correct scale.
3. All 19 source materials resolve; all 57 embedded textures resolve.
4. No material is untextured/magenta unless explicitly listed.
5. The four animations import and play.
6. LODs are authored, not assumed.
7. The skirt/skirt test is bone-driven, not called cloth.

## Material and texture plan

The source has embedded textures, which is an advantage over Vera, but it is not
a final material set. The target is:

- 4–8 master materials for the hero, not 19 independent full material graphs;
- one or two texture atlases where practical;
- base colour, roughness, normal and AO/curvature for the stylized matte-PBR
  look;
- a single outline/cel treatment applied consistently;
- no per-part material decisions that increase draw calls without a visual
  reason.

Changing the material count is an art/tech-art task. The import script does not
invent atlases or merge material semantics.

## Scale and coordinates

The production pack says the GLB scale is provisional. Do not assume it is
correct for UE5. Record the measured height and the import axis conversion in the
Gate 1 report. The Godot project's coordinate assumptions are not proof for UE5.

## Cloth

There is no shipped cloth in either current character asset. The StitchReaper
proxy has a `Skirt_Sway_Test` and skirt joints, but that is a deformation test,
not a cloth solver. Vera has neither: its skirt and cape are weighted to torso
bones and no cloth, constraint or collision data exists in the GLB.

For the first slice, keep the skirt bone-driven/rigid and label it as such. A
later cloth pass must add simulation or additional skirt bones, collision and
performance measurements. Do not call it cloth before that exists.

## What is not in this package

- A `.blend` file.
- A `.uasset` or `.umap`.
- A compiled UE5 project or executable.
- A retargeted UE5 skeleton.
- Final LODs, physics asset, Control Rig or IK.
- Final textures/materials.
- Cloth, VR hands, haptics or gameplay assets.
- An Unreal/OpenXR performance result.

## Failure handling

If the FBX import fails, the skeleton count changes, the materials/textures do
not resolve, or scale cannot be reconciled, stop and record the failure. Do not
delete the original GLB or the Godot project. The fallback is recorded in
[DECISION.md](DECISION.md#fallback).
