# PC-first vertical slice

> **Project detail.** Sequencing: [documentation/00_MASTER_PLAN.md](../documentation/00_MASTER_PLAN.md);
> the UE5 gates are P2 and source-only until an engine host runs them.

This is the first UE5 target. It is deliberately smaller than the GDD and
deliberately measurable. It is not an open-world RPG, a VR product, or a
replacement for the approved Godot shell.

## Slice statement

A single **PC desktop** build with:

- the StitchReaper PCVR v0.8 proxy as the provisional player character;
- one interior room and one short exterior street view;
- third-person fixed/semi-locked 2.5D camera;
- one seamless transition into a seated laptop POV;
- one real terminal connected to the existing Python session and PTY;
- one short educational task;
- one visible threat while the laptop is open;
- a measured frame budget on named hardware.

The point is to prove the architecture and the feel, not to build the full GDD.

## Target platform

| Item | First slice target |
|---|---|
| OS | Windows 10/11 or a named Linux distribution |
| Engine | UE5, version selected by the owner and recorded before work |
| Resolution | 1920×1080 internal, fixed or dynamic resolution allowed |
| Frame target | 75 FPS cap; 60 FPS floor for acceptance |
| Renderer | Forward/desktop path with baked static lighting; Lumen disabled for the slice |
| Upscaling | Off for measurements, or a named fixed setting |
| Input | Keyboard and mouse; gamepad optional |
| VR | Out of scope |

`65–75 FPS` is a target range, not a guarantee. A 75 FPS cap is a setting; the
acceptance gate is a measured frame time at the named resolution and hardware.

## Vertical-slice content

### Character

- Import the StitchReaper PCVR proxy, cleaned and consolidated in Blender.
- Verify the 60-joint skeleton, orientation and scale before animation work.
- Use the four source clips only as import/deformation tests, not final gameplay.
- Add a small authored animation set for the slice: idle, walk, turn, sit, type,
  stand, react.
- Add foot IK and hand-on-keyboard IK.
- No cloth claim in the first slice. The skirt is bone-driven or rigid until a
  cloth pass is separately authored and tested.

Vera's Phase 1 bone-driven path, its file layout, acceptance tests and
performance gates are in [VERA_PHASE1.md](VERA_PHASE1.md). She is a second
character in this slice, not a replacement for the StitchReaper hero.

### Camera

- Third-person fixed/semi-locked camera with one or two authored angles.
- Camera collision and framing rules.
- A spline transition to a seated first-person/laptop view.
- Return transition without pausing the session.
- The threat must remain visible around the laptop bezel.

### Terminal and backend

- A Slate/UMG terminal widget with a real text grid, painted from styled runs.
- A thin C++ session client for the existing Python session/PTY — not a second
  shell or a second ANSI parser. Source-only clients and the screen model live
  under `ue5/Source/StitchReaperOS/{Public,Private}/{Session,Terminal}`; the
  widget is still missing and none of it has been compiled.
- Real command input and real output; no canned terminal output.
- QAZ data read from the existing backend.
- Keyboard focus, resize, selection/copy and paste tested.
- The Python service and its tests remain canonical.

### One room and one street view

- One interior with the laptop, a chair, a desk and a light source.
- One exterior street view through a window or doorway, using a small modular
  kit. This is a framing test, not a city.
- No enemies beyond the single threat.
- No quest chain, economy, inventory or progression.

### Threat

One drone or humanoid that remains visible while the laptop is open, with a
simple approach timer. The purpose is to prove peripheral awareness and the
camera composition, not combat AI.

## Gates

Do not move to the next gate because the scene looks good. Record the evidence.

### Gate 0 — Source and target

- [ ] Target OS, GPU, CPU, RAM, UE5 version and resolution recorded.
- [ ] Godot shell remains present and marked frozen reference.
- [ ] StitchReaper source hash matches `asset_manifest.json`.
- [ ] Blender 4.x dry-run report exists and has been reviewed.
- [ ] Licence/redistribution decision recorded by the owner.

### Gate 1 — Clean import

- [ ] One cleaned skeletal mesh (or a small, named set of sections) imported.
- [ ] 60 bones present; no missing bones or renamed duplicates.
- [ ] Orientation and scale match the intended character height.
- [ ] 19 source materials reduced to a documented target, with no missing
      textures.
- [ ] 57 embedded textures accounted for; no untextured magenta materials.
- [ ] Skeleton rest pose and bind pose are sane.
- [ ] LOD0 and at least one lower LOD exist.
- [ ] No `.uasset` is claimed before the editor actually creates it.

### Gate 2 — Movement and camera

- [ ] Third-person walk/turn/stop on a flat floor without foot sliding.
- [ ] Camera collision works at the authored angles.
- [ ] Seated transition reaches the laptop POV and returns.
- [ ] Hands land on the keyboard without clipping through the laptop.
- [ ] No cloth or VR claim is made.

### Gate 3 — Real terminal and peripheral threat

- [ ] Terminal input reaches the real Python/PTY backend.
- [ ] Output renders in the UE5 terminal widget.
- [ ] Resize, copy and paste work.
- [ ] The threat remains visible around the laptop while the terminal is active.
- [ ] The session does not pause when the terminal receives focus.

### Gate 4 — Measured performance

- [ ] Frame time recorded at 1920×1080 on the named hardware.
- [ ] The same scene measured idle, walking, terminal open and threat active.
- [ ] CPU and GPU frame times recorded separately.
- [ ] The 60 FPS floor is either met or the failure is recorded.
- [ ] Any use of LODs, baked lighting, outline pass, cloth and UI is listed.
- [ ] No claim of the full GDD's 65–75 FPS target without these numbers.

### Gate 5 — Slice review

- [ ] A short capture shows the full loop: third-person, sit, terminal, threat,
      stand, return.
- [ ] The capture is rendered on the target hardware, not on Mesa `llvmpipe`.
- [ ] The known limitations are included with the capture.
- [ ] The Godot shell and its evidence are still present and unchanged.
- [ ] No source, evidence or approval has been deleted.

## Out of scope for this slice

- Open-world city traversal.
- Full combat, bosses, mechs, squads or vehicles.
- Quest chains, guild economy, contracts, inventory or crafting.
- Cloth simulation as a shipped feature.
- VR, hand tracking, passthrough or haptic gloves.
- Real anti-cheat or external process inspection.
- Console certification.
- Final character art, final facial animation or final audio.

## Failure and fallback

A failed gate does not delete the Godot shell. The approved Godot session remains
the usable reference and fallback. The UE5 work stays experimental until the
gates are met; see [DECISION.md](DECISION.md#fallback).
