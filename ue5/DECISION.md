# Decision — UE5 3D front end, additive migration

> **Project detail.** Sequencing: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md);
> UE5 is P2 behind the Linux release. This record governs UE5 scope, not repo-wide order.

**Status:** recorded 2026-11-17. Source-only scaffold; not a UE5 build.
**Scope:** the 3D front end and the PC-first vertical slice. The Python/QAZ/PTY
backend is not being ported.

## Decision

Move the **3D front end** from Godot to Unreal Engine 5. This is an additive
migration, not a deletion or a claim that the current Godot shell is obsolete.

- Keep the approved Godot session shell in place as **reference, regression
  evidence and fallback**.
- Keep the canonical Python service, QAZ content and real PTY contract in
  `stitchreaperos/`, `qaz_academy/` and their existing tests.
- Build the UE5 client beside them under `ue5/`.
- Use the **StitchReaper PCVR v0.8 GLB** as the provisional hero. It is the only
  current character asset with a 60-joint rig, embedded textures and a skirt
  test clip.
- Target PC desktop first. VR, haptics and open-world content are outside the
  first slice.
- Do not transfer the Godot approval to UE5. UE5 gets its own evidence gate.

The earlier engine note in
[`docs/volumes/V10_problems_and_solutions/V10.07_engine_choice.md`](../docs/volumes/V10_problems_and_solutions/V10.07_engine_choice.md)
recommended staying on Godot until five conditions were met. This decision
supersedes that recommendation as a **direction**, but it does not close those
conditions. They are now gates on the UE5 work.

## Preserved Godot shell

The approved shell remains at
[`applications/approved/godot-session/APP.md`](../applications/approved/godot-session/APP.md)
and the source remains at
[`vera_bishop/limbs/godot_project/`](../vera_bishop/limbs/godot_project/).

- Frozen for feature work; security or evidence-critical fixes only.
- Its eleven-frame live evidence remains the reference for the existing shell.
- Do not delete it, rewrite its approval, or reuse its approval for UE5.
- The six-second motion window remains valid only for the Godot scene and its
  `llvmpipe` run; it is not evidence for a UE5 render.

## Provisional hero

The source staged for this scaffold is:

```text
ue5/SourceAssets/StitchReaper/StitchReaper_PC_VR_Articulated_v0.8.glb
sha256 20e8f0d38303f91ec030a62534b8afbb109035df89e6f321f3346d57f2ecd970
```

It is the stable v0.8 proxy from the production pack. Its own pack documentation
says it has not been imported into Unreal or tested on a headset, and the v1.1
Blender/retopology/export pass has not been executed. It is provisional, not a
final hero.

## Unverified conditions

None of these are satisfied by this scaffold:

1. **Engine availability.** No Unreal Engine 5 editor or packaged build exists in
   this runner. No `.uasset`, compiled binary or editor log was produced.
2. **Graphics and frame budget.** No GPU, target hardware, resolution, frame
   capture or `65–75 FPS` measurement exists.
3. **Asset import.** Retargeting, scale, coordinate conversion, material import,
   texture import, LODs and skeletal deformation have not been tested in UE5.
4. **Source art.** No `.blend` source exists in this repository; Blender is not
   installed. The cleanup script is source-only and has not been run.
5. **Protocol and UI port.** The Godot body bridge, window manager, terminal,
   QAZ view and status panel have not been reimplemented in C++/UMG/Slate.
6. **Camera and POV.** The fixed 2.5D camera and laptop-POV spline exist only as
   a plan.
7. **VR/haptics.** There is no OpenXR test, first-person hand rig, hand-tracking
   mapping, or haptic hardware.
8. **Licence and distribution.** The Unreal licence terms and the production
   pack's redistribution terms are owner decisions, not settled by this file.

## Fallback

If any of the vertical-slice gates fail, or if the target frame budget cannot be
met on named hardware:

- Keep the Godot shell as the approved, usable session shell.
- Keep the UE5 work experimental under `ue5/`; do not mark it approved.
- Keep the Python/QAZ/PTY backend unchanged.
- Do not delete the Godot source, evidence, or approvals.
- Do not present an unmeasured UE5 prototype as a replacement.

The fallback is not "go back to Godot forever"; it is "do not call the migration
successful without evidence."

## What would change the decision

A successful PC-first slice with all of these recorded:

- a clean import of the provisional hero with no missing bones or textures;
- the real Python terminal working through the UE5 client;
- the third-person-to-laptop camera transition working without pausing the
  session;
- a measured frame time at a named resolution and hardware target;
- an explicit asset/rig limit list that does not claim cloth, VR or final art
  quality that has not been produced. The measured limits for the legacy Vera
  asset are in [VERA_REBUILD.md](VERA_REBUILD.md).

Until then, the decision is a direction and a scaffold, not a completed port.
