# Visual review — fixtures and live interaction

**The fixture set is from 2026-11-07. The live 1280×720 interaction pass is from
2026-11-17 and supersedes the old panel-layout defects.**

Godot ran on an X11 display backed by Xvfb, Mesa's `llvmpipe` software renderer,
and the project's `gl_compatibility` renderer. The container has no system Xvfb
or Mesa packages, so the workspace uses private Godot 4.3, Xvfb and Mesa
prefixes. The fixture harness is
[capture_visual.gd](../../../vera_bishop/limbs/godot_project/os/tests/capture_visual.gd).
It mounts the real `session.tscn`, stops the build animation on a generated boot
frame, and drives the actual login, desktop, dock, terminal and QAZ views.

## Live interaction pass — 2026-11-17

The current evidence is the eleven-frame live set in
[`applications/evidence/godot-interaction-2026-11-17/`](../../../applications/evidence/godot-interaction-2026-11-17/README.md).
It started the real Python session service, the real StitchRIP PTY and the real
Vera 3D feed, then drove the shell at **1280×720** with Godot input events:

| Frame | What it records |
|---|---|
| [09 boot](../../../applications/evidence/godot-interaction-2026-11-17/09_interaction_boot.png) | Live boot animation at 20%. |
| [10 dragged](../../../applications/evidence/godot-interaction-2026-11-17/10_interaction_dragged.png) | Terminal dragged from `(244,92)` to `(320,120)`. |
| [11 resized](../../../applications/evidence/godot-interaction-2026-11-17/11_interaction_terminal_resized.png) | Terminal resized to `700×500`; PTY grid `24 70`. |
| [12 QAZ](../../../applications/evidence/godot-interaction-2026-11-17/12_interaction_qaz.png) | QAZ opened from the dock, live scope received, title focused. |
| [13a motion start](../../../applications/evidence/godot-interaction-2026-11-17/13a_interaction_motion_start.png) | Six-second 3D window starts; body and rigid skirt visible. |
| [13b motion 2s](../../../applications/evidence/godot-interaction-2026-11-17/13b_interaction_motion_2s.png) | Body has moved and changed pose; bridge frames still arriving. |
| [13c motion 4s](../../../applications/evidence/godot-interaction-2026-11-17/13c_interaction_motion_4s.png) | Body has moved behind a room pillar; fixed-camera composition limit. |
| [13d motion end](../../../applications/evidence/godot-interaction-2026-11-17/13d_interaction_motion_end.png) | 6.6-second window ends after 17 frames; body still occluded. |
| [13 Vera live](../../../applications/evidence/godot-interaction-2026-11-17/13_interaction_vera_live.png) | Panel `620×650` at `(80,42)`, codex and body `LIVE · 17 frames`, all eight status lines visible. |
| [14 after kill](../../../applications/evidence/godot-interaction-2026-11-17/14_interaction_after_kill.png) | Panel and dock Vera removed; bridge disconnected (`17 → 18`). |
| [15 logout](../../../applications/evidence/godot-interaction-2026-11-17/15_interaction_logout.png) | Logout returned to the real profile gate. |

The log records `INTERACTION_DRAG`, `INTERACTION_RESIZE ... view_grid=(70,24)`,
`INTERACTION_PTY size=24 70`, `INTERACTION_CLOSE terminal=ok exit_status=0
method=exit clean=true`, `INTERACTION_QAZ scope=ok focus=ok`,
`INTERACTION_PANEL geometry=80,42,620,650`,
`INTERACTION_PANEL_DETAIL ... "lines":"(8, 8)"`,
`INTERACTION_MOTION seconds=6.6 samples=13 captures=4 frames=1->17
moved=1.70 poses=reach,look,idle,walk`, `INTERACTION_CLOTH skirt_bones=0
simulated=false note=rigid_to_hips`, `INTERACTION_BODY frames=17
connected=true`, and `INTERACTION_KILL panel=removed bridge=disconnected
frames=17->18`. The real close control was used for the terminal, QAZ and Vera
windows.

![Vera live at the default 620×650 geometry, with all status lines visible](../../../applications/evidence/godot-interaction-2026-11-17/13_interaction_vera_live.png)

## Historical fixture set

The fixture frames remain useful for composition, typography and shell states.
The profile gate leaves the body visible:

![Login, card on the left and Vera standing on the right](02_login.png)

The learner-state summary is below the QAZ fold, so the harness scrolls the real
window and records it directly:

![QAZ learner state: six relationship dimensions, mastery, quest and memory](06_qaz_learner_state.png)

The opt-in panel is a window over the one canonical body:

![Vera panel waiting: codex LIVE, body WAITING with no renderer](08_vera_panel_waiting.png)

![Vera panel live: codex LIVE, body LIVE with one received frame](09_vera_panel_live.png)

The offline composition is a UI fixture; the label in the frame says so:

![Vera panel offline fixture: codex OFFLINE, body OFFLINE](10_vera_panel_offline.png)

| # | Frame | What it records |
|---:|---|---|
| 01 | [Boot](01_boot.png) | Generated boot frame, progress and the shell scrim. |
| 02 | [Login](02_login.png) | Profile card at the left, upright body at the right. |
| 03 | [Retry](03_login_retry.png) | Transport loss: Continue disabled, Retry present, terminal not invented. |
| 04 | [Desktop and terminal](04_desktop_terminal.png) | Dock, framed StitchRIP window, cell-run typography and cursor. |
| 05 | [QAZ scope](05_qaz_scope.png) | Server-shaped scope facts, four-catalog integrity and design records. |
| 06 | [QAZ learner state](06_qaz_learner_state.png) | Relationship, mastery states, quest, memory and next pathway. |
| 07 | [Return to login](07_login_return.png) | Logout lands on a clean profile gate, not a dead desktop. Pixel-identical to frame 02; kept as proof of the path. |
| 08 | [Vera waiting](08_vera_panel_waiting.png) | Historical live panel: codex `LIVE`, body feed enabled, no renderer connected. |
| 09 | [Vera live](09_vera_panel_live.png) | Historical live panel: codex `LIVE`, body `LIVE · 1 frames`, real bridge pose on the canonical body. |
| 10 | [Vera offline fixture](10_vera_panel_offline.png) | The `OFFLINE` typography and disabled controls, rendered by injecting a status. Not a live feed failure. |

Frames 08 and 09 came from an earlier live `stitchreaperos.session` run with the
real login layer, default terminal close and Vera launch. They predate the
current `620×650` default and the resize/focus work; the 2026-11-17 live
interaction set is the current proof.

## Defects found and fixed

1. **The body was lying on the floor.** The GLB is authored Z-up, while glTF and
   Godot are Y-up. `vera_avatar.gd` applies a −90° X rotation to the model root.
   The harness asserts upright bounds (measured 1.03 × 1.94 × 0.44 m).
2. **The login card covered the body.** The card now occupies the left third;
   `avatar_stage.gd` frames the canonical body to the right.
3. **Failed 3D starts render `OFFLINE`.** `VeraLiveFeed` distinguishes
   `requested` from `enabled`; the port-conflict test covers the failed start.
4. **The default panel covered the body and clipped status.** The default is now
   **620×650 at (80,42)**, the status detail is a 160-pixel-high `Label`, and
   all eight status lines fit at the live 17-pixel line height. The live frame
   records `lines (8,8)`.
5. **There was no resize or focus path.** `WindowFrame` now has a bottom-right
   resize grip and title-bar raise; `WindowLayer` ignores empty-area mouse events
   so dock buttons remain clickable. The live pass resized to `700×500` and
   focused terminal, QAZ and Vera in turn.

## What this proves

- The shell renders at 1280×720 with its real scenes and scripts.
- The live path boot → login → desktop → terminal → QAZ → Vera → logout works in
  one session.
- The terminal is a real PTY: typed input, output, resize and close round-trip; the server reports the real child's `exit_status=0`/`clean=true`.
- Drag, resize and title-bar focus reach the real controls.
- The 620×650 panel leaves the body visible and shows all eight status lines.
- The panel's 3D body is a real received frame, and turning the panel off removes
  it and disconnects the bridge.

## What it does not prove

- **The fixture frames 01–07 and 10 remain fixture-driven.** Frame 10 is a UI
  fixture, not a live `VeraLiveFeed` error.
- **The live pass is a six-second motion observation, not a cloth or
  GPU-quality review.** It received 17 bridge frames, 13 samples and four poses
  while the body moved 1.70 units. The shipping 39-bone scene has no cloth
  solver or skirt chain (`skirt_bones=0`); the cape/skirt are rigid to the hips.
  Two late captures are occluded by a room pillar, and Mesa `llvmpipe` is
  software rendering, so animation/cloth quality still cannot be judged.
- **It is not a hardware/GPU review.** Mesa `llvmpipe` is software rendering, and
  pointer/key events were synthetic Godot events delivered to the real controls.
- **It is not an Android or sensor proof.**
- **The QAZ frame proves launch, live scope and focus**, not a full content or
  specialist review.

## What is still ugly

- The room is still four plain pillars and a floor.
- The canonical body is dark against the room; the silhouette and staff read, but
  the face and outfit do not.
- The offline fixture leaves the body in its last live pose.
- There is no motion or cloth-intersection review. The live feed is captured at
  one or two frames; that is frame-arrival evidence, not motion review.

## Next visual work

Review continuous motion and cloth on a real GPU, then review hardware input and
audio. The default panel geometry, status fit, drag, resize, focus, real terminal
child and 3D kill switch are now covered by the live pass and are not open
defects.
