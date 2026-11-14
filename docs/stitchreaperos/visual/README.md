# Visual review — 2026-11-07

**Ten 1280×720 frames: seven shell fixtures, two live Vera states, and one explicitly labeled offline UI fixture.**

This is the Phase 0 visual pass the codex asked for. It is not a mockup and it is
not a headless capture: Godot ran on an X11 display backed by Xvfb, Mesa's
`llvmpipe` software renderer, and the project's `gl_compatibility` renderer.

This container has no system Xvfb or Mesa packages, so the run used a private
Godot 4.3 binary, a private Xvfb display, and Mesa `llvmpipe` from a temporary
prefix. The equivalent command on a machine with Godot 4.3 and `xvfb-run` on
`PATH` is:

```bash
VISUAL_OUT="$PWD/docs/stitchreaperos/visual" \
xvfb-run -a -s "-screen 0 1280x720x24" \
  godot --path vera_bishop/limbs/godot_project \
  --display-driver x11 --rendering-driver opengl3 \
  --script res://os/tests/capture_visual.gd
```

The fixture harness is [capture_visual.gd](../../../vera_bishop/limbs/godot_project/os/tests/capture_visual.gd).
It mounts the real `session.tscn`, stops the build animation on a generated boot
frame, and drives the actual login, desktop, dock, terminal and QAZ views. It
asserts a 1280×720 viewport and an upright avatar before writing any frame.

Frames 08 and 09 came from a different run: a live
`stitchreaperos.session` service, the real login layer, the default terminal
closed through the real close intent, and Vera launched from the actual desktop.
The live harness is [capture_vera_panel.gd](capture_vera_panel.gd); it is not in
the automatic test suite and needs a live endpoint plus an X11 display.

## Key frames

The profile gate now leaves the body visible instead of covering it:

![Login, card on the left and Vera standing on the right](02_login.png)

The learner-state summary is below the QAZ fold, so the harness scrolls the real
window and records it directly:

![QAZ learner state: six relationship dimensions, mastery, quest and memory](06_qaz_learner_state.png)

The opt-in panel is a window over the one canonical body. The harness keeps the
body clear of the panel so the live feed can be judged rather than inferred:

![Vera panel waiting: codex LIVE, body WAITING with no renderer](08_vera_panel_waiting.png)

![Vera panel live: codex LIVE, body LIVE with one received frame](09_vera_panel_live.png)

The offline composition is a UI fixture; the label in the frame says so:

![Vera panel offline fixture: codex OFFLINE, body OFFLINE](10_vera_panel_offline.png)

## Full set

| # | Frame | What it records |
|---:|---|---|
| 01 | [Boot](01_boot.png) | Generated boot frame, progress and the shell scrim. |
| 02 | [Login](02_login.png) | Profile card at the left, upright body at the right. |
| 03 | [Retry](03_login_retry.png) | Transport loss: Continue disabled, Retry present, terminal not invented. |
| 04 | [Desktop and terminal](04_desktop_terminal.png) | Dock, framed StitchRIP window, cell-run typography and cursor. |
| 05 | [QAZ scope](05_qaz_scope.png) | Server-shaped scope facts, four-catalog integrity and design records. |
| 06 | [QAZ learner state](06_qaz_learner_state.png) | Relationship, mastery states, quest, memory and next pathway. |
| 07 | [Return to login](07_login_return.png) | Logout lands on a clean profile gate, not a dead desktop. Pixel-identical to frame 02; kept as proof of the path. |
| 08 | [Vera waiting](08_vera_panel_waiting.png) | Live panel: codex `LIVE`, body feed enabled, no renderer connected. |
| 09 | [Vera live](09_vera_panel_live.png) | Live panel: codex `LIVE`, body `LIVE · 1 frames`, real bridge pose on the canonical body. |
| 10 | [Vera offline fixture](10_vera_panel_offline.png) | The `OFFLINE` typography and disabled controls, rendered by injecting a status. Not a live feed failure. |

## Live Vera run

The live run used `python3 -m stitchreaperos.session --skip-boot --vera-3d
--no-godot` and a separately launched Godot shell. It logged in through the
real login layer, closed the session's default terminal through the desktop
close signal, and opened Vera through the real `vera_requested` signal. The
panel's status came from the server; the body was the project's imported GLB,
with 39 bones and no capsule fallback.

- **08 — waiting:** `LIVE · tick 1 · mood neutral · memory 3` for the codex;
  `3D BODY · WAITING · no renderer connected`. The codex and body are separate
  status lines: the codex is live while the 3D renderer is absent.
- **09 — live:** `LIVE · tick 2 · mood content · memory 6` for the codex;
  `3D BODY · LIVE · 1 frames`. The Godot bridge reported `connected=true`,
  `frames=1`, `has_bones=true`, `has_face=true` and `pose=drink`; the status
  detail shows the same `pose=drink`. The visible pose is therefore a real
  received frame, not a fixture.
- **10 — offline fixture:** `OFFLINE · tick 1 · mood — · memory 0`;
  `3D BODY · OFFLINE · visual state fixture: renderer disconnected`. This
  frame exercises the panel's error typography and disabled Ask button, but the
  body behind it is still the live stage's last pose. It is not a real
  disconnected feed.

The live body bounds are 1.03 × 1.94 × 0.44 m. The capture window is 620×650 at
(80, 42), above the scene's 480×280 minimum. That geometry is set by the
harness to keep the body visible; the server's default panel geometry is
960×600, and the frame deliberately has no resize control. The dock remains
visible at the left.

## What this proves

- The shell renders at 1280×720 with its real scenes and scripts.
- The body stands upright, is lit, casts a shadow, and is composed beside the
  profile card rather than behind it.
- The terminal renderer paints real cell runs received in the server's frame
  shape, including colour, monospace metrics and the cursor.
- The QAZ view renders the scope, catalog, design-record, learner-state and
  pathway sections from the same response shapes the server sends.
- The retry state is visible and does not leave a fake terminal on screen.
- Frames 08 and 09 are a real session round trip: real login, real launch
  intent, real panel status, and a real 3D bridge frame on the one GLB body.
- The `WAITING` body state is reachable without a renderer, and the `LIVE` body
  state is reachable after the canonical bridge connects.

## What it does not prove

- **Frames 01–07 and 10 are fixture-driven.** Frame 10 is a UI fixture, not a
  real `VeraLiveFeed` error. Frames 08 and 09 are the live protocol evidence.
- **The panel layout is a capture composition.** The 620×650 panel was set by
  the harness. The default 960×600 panel covers the body, and the window frame
  has no resize gesture. A user cannot reproduce this composition without
  resizing the node.
- **The offline frame remains a UI fixture.** The failed-start branch now
  reports `requested` separately from `enabled`, so a bridge-start error renders
  `OFFLINE`; the server test exercises a real port conflict. Frame 10 itself was
  still captured by injecting a status, so it does not show a live failure.
- **It is not an Android or sensor proof.** There is still no phone and no
  hardware sense path.
- **It is not an interaction review.** Drag, resize, keyboard focus, scroll
  gestures and the real logout click were not exercised frame by frame.
- **It is not a hardware/GPU review.** Mesa `llvmpipe` is software rendering.
  A real GPU, display scaling and another window manager may differ.

## Defects found and fixed

1. **The body was lying on the floor.** The GLB is authored Z-up, while glTF and
   Godot are Y-up. The importer was not correcting it. `vera_avatar.gd` now
   applies a −90° X rotation to the model root. The harness asserts the resulting
   bounds are upright (measured 1.03 × 1.94 × 0.44 m).
2. **The login card covered the body.** The card was centred over Vera's head and
   torso. It now occupies the left third; `avatar_stage.gd` frames the canonical
   body to the right through `main.gd`'s `framing_offset`. The default `main.tscn`
   framing remains centred.
3. **Failed 3D starts now render `OFFLINE`.** `VeraLiveFeed` records `requested`
   before attempting the bridge, keeps `enabled` false when the start fails and
   preserves the error. `vera_window.gd` uses `requested` to distinguish "not
   requested" from "requested but offline"; the port conflict is covered by
   `TestVeraLivePanel`.

## Defects still open

1. **The default panel hides most of the body.** At 960×600 the window covers
   the stage where Vera stands; only the room is visible around it. There is no
   resize control, and the harness has to set 620×650. The panel should either
   open smaller, move aside, or expose a resize affordance.
2. **The status detail is clipped at the fixed 92-pixel height.** The body,
   mood and energy lines scroll inside the panel; the last line is cut at
   620×650. The content is present in the status payload but not all visible at
   once.

## What is still ugly

- The room is still four plain pillars and a floor. This pass fixes orientation
  and composition, not art direction.
- The canonical body is dark against the room at the capture exposure; the
  silhouette and staff read, but the face and outfit do not.
- The offline fixture leaves the body in its last live pose, so the frame
  documents state text and controls, not a genuinely disconnected body.
- There is no motion or cloth-intersection review. The feed is captured at one
  frame; the `drink` pose is evidence that frames arrive, not a motion review.

## Next visual work

Decide the default panel geometry so the body is not hidden, then review motion
and pointer interaction. Static frames alone will not prove drag, resize, focus
or a real offline recovery.
