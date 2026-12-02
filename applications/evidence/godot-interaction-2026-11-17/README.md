# Godot live interaction evidence — 2026-11-17

This is a **live 1280×720 X11 session**, not a fixture capture. The Python
session service owned the boot/login/desktop state, the terminal was the real
StitchRIP PTY child, and Vera's 3D feed came from the real `VeraLiveFeed`
bridge.

**Latest rerun:** 2026-11-17. The eleven frames and logs in this directory were
produced by the current successful live run (`GODOT_EXIT=0`). Godot ran on
Xvfb with Mesa `llvmpipe` and the project's `gl_compatibility` renderer. The
3D body was sampled for **6.6 seconds** after the terminal closed: 13 samples,
four captures, and 17 bridge frames.

## Run

The service was started from the workspace with a fresh home:

```bash
python3 -m stitchreaperos.session \
  --home /tmp/godot-live-home \
  --vera-3d --no-godot
```

Godot was then started against the endpoint with `STITCHREAPEROS_VERA=1`,
`STITCHREAPEROS_VERA_3D=1`, `STITCHREAPEROS_VERA_BRIDGE_PORT=8765` and:

```bash
VISUAL_OUT=applications/evidence/godot-interaction-2026-11-17 \
  godot --path vera_bishop/limbs/godot_project \
  --display-driver x11 --rendering-driver opengl3 \
  --script res://os/tests/capture_interaction.gd
```

The local workspace uses `.tools/godot`, `.tools/xvfb`, and
`.tools/chromium-libs`; Xvfb needs a private mount namespace because it calls
`/usr/bin/xkbcomp` directly. The harness sends pointer and keyboard events
through Godot's real `Input.parse_input_event` path to the controls.

## Frames

| Frame | What it records |
|---|---|
| [09_interaction_boot.png](09_interaction_boot.png) | The live boot animation, 20% progress, before the real login phase. |
| [10_interaction_dragged.png](10_interaction_dragged.png) | Terminal dragged from `(244,92)` to `(320,120)` by its title bar. |
| [11_interaction_terminal_resized.png](11_interaction_terminal_resized.png) | Terminal resized from `960×600` to `700×500`; the real PTY reports `24 70`. |
| [12_interaction_qaz.png](12_interaction_qaz.png) | QAZ opened from the dock, received live scope data, and was focused. |
| [13a_interaction_motion_start.png](13a_interaction_motion_start.png) | Start of the six-second 3D window; the body and its rigid skirt are visible. |
| [13b_interaction_motion_2s.png](13b_interaction_motion_2s.png) | Two seconds in; the body has moved and changed pose, and bridge frames are still arriving. |
| [13c_interaction_motion_4s.png](13c_interaction_motion_4s.png) | Four seconds in; the body has moved behind a room pillar, a composition limit of the fixed camera. |
| [13d_interaction_motion_end.png](13d_interaction_motion_end.png) | End of the 6.6-second window; 17 bridge frames received, with the body still behind the pillar. |
| [13_interaction_vera_live.png](13_interaction_vera_live.png) | Vera at its default `620×650` at `(80,42)`, codex and 3D body `LIVE · 17 frames`, all eight status lines visible. |
| [14_interaction_after_kill.png](14_interaction_after_kill.png) | After the real “Turn panel off” click: panel gone, dock Vera item gone, bridge disconnected. |
| [15_interaction_logout.png](15_interaction_logout.png) | The real desktop logout button returned to the profile gate. |

## Assertions from the log

- `INTERACTION_DRAG from=(244, 92) to=(320, 120)`
- `INTERACTION_RESIZE from=(960, 600) to=(700, 500) view_grid=(70, 24)`
- `INTERACTION_PTY echo=ok` and `INTERACTION_PTY size=24 70` — the typed
  `echo GODOT_PTY_OK` and `stty size` both round-tripped through the real PTY.
- `INTERACTION_QAZ scope=ok focus=ok`
- `INTERACTION_PANEL geometry=80,42,620,650`
- `INTERACTION_FOCUS terminal_then_vera=ok`
- `INTERACTION_CLOSE terminal=ok exit_status=0 method=exit clean=true`
  — the real StitchRIP child was asked to `exit`, returned `0`, and the
  server-side `close.result` reached the shell before the window was removed.
- `INTERACTION_PANEL_DETAIL {"line_height":17,"lines":"(8, 8)","size":"(564, 160)"}`
  — all eight status lines were visible; `detail_fits()` was true.
- `INTERACTION_MOTION seconds=6.6 samples=13 captures=4 frames=1->17 moved=1.70 poses=reach,look,idle,walk chest_swing=1.7 hip_swing=47.9`
  — the actual live body moved continuously across 17 received frames, four
  poses and a 47.9° hip swing. Both position and skeleton pose were sampled.
- `INTERACTION_CLOTH skirt_bones=0 simulated=false note=rigid_to_hips`
  — the shipping 39-bone scene has no skirt/cloth chain.
- `INTERACTION_LIMIT renderer=llvmpipe (LLVM 20.1.2, 256 bits) software_render=true cloth=absent cloth_quality=unverified visual_quality=unverified`
- `INTERACTION_BODY frames=17 connected=true`
- `INTERACTION_PANEL_BODY 3D BODY · LIVE · 17 frames`
- `INTERACTION_KILL panel=removed bridge=disconnected frames=17->18`
- `INTERACTION_LOGOUT login=ok`
- `INTERACTION_CAPTURE size=1280x720 shots=11`

The service log is [server.log](server.log), the Godot output is
[godot-interaction.log](godot-interaction.log), the Xvfb output is
[xvfb.log](xvfb.log), and the post-logout snapshot is
[session-after-logout.json](session-after-logout.json). PNG hashes are in
[SHA256SUMS](SHA256SUMS).

## Limits

- Mesa `llvmpipe` is software rendering; no physical GPU or window manager was
  used. The motion run proves bridge delivery and rigid pose/translation, but
  it cannot support a defensible review of materials, shading, shadows,
  anti-aliasing, cloth intersections or rendering quality.
- **There is no cloth simulation to review.** The shipping 39-bone asset has
  zero bones whose names begin with `Skirt_`; the cape and skirt are rigid
  parts attached to the hips. The separate 49-bone skirt driver is not loaded
  by this scene. The visible garment in 13a/13b is therefore a rigid skinned
  part, not a cloth result. This is recorded in
  [BODY.md](../../../vera_bishop/docs/BODY.md).
- The six-second window is a real bridge/rig continuity observation, not a
  cloth-quality or GPU-quality claim. Frames 13c and 13d are visually occluded
  by a room pillar as the fixed three-quarter camera follows the walk; the
  position/frame/pose log still covers the whole window, but those two captures
  do not show the body.
- Audio fell back to the dummy driver.
- Pointer/key events are synthetic Godot input events delivered to the real
  controls, not physical hardware events.
- The QAZ live frame proves launch, scope data and focus. It is not a full QAZ
  content review.
