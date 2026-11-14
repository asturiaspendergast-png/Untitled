# Vera visual review — live panel

**Three 1280×720 frames from the real session service: waiting, live, and one explicitly labeled offline UI fixture.**

These are not mockups. Godot 4.3 ran on X11 backed by Xvfb, Mesa
`llvmpipe`, and the project's `gl_compatibility` renderer. The body is the
project's imported GLB: 39 bones, upright bounds **1.03 × 1.94 × 0.44 m**, no
capsule fallback.

## Frames

The opt-in panel sits over the one canonical body. The harness composes it at
620×650 at (80, 42) so the body remains visible beside it.

![Vera panel waiting: codex LIVE, body WAITING with no renderer](08_vera_panel_waiting.png)

![Vera panel live: codex LIVE, body LIVE with one received frame](09_vera_panel_live.png)

The offline composition is a UI fixture; the label in the frame says so.

![Vera panel offline fixture: codex OFFLINE, body OFFLINE](10_vera_panel_offline.png)

| # | Frame | What it records |
|---:|---|---|
| 08 | [Vera waiting](08_vera_panel_waiting.png) | Live panel: codex `LIVE`, body feed enabled, no renderer connected. |
| 09 | [Vera live](09_vera_panel_live.png) | Live panel: codex `LIVE`, body `LIVE · 1 frames`, real bridge pose on the canonical body. |
| 10 | [Vera offline fixture](10_vera_panel_offline.png) | The `OFFLINE` typography and disabled controls, rendered by injecting a status. Not a live feed failure. |

## Reproduce the live run

Start the service with Vera's 3D feed enabled and no Godot child:

```bash
python3 -m stitchreaperos.session --skip-boot --vera-3d --no-godot
```

Copy the harness into the Godot project, then point it at the endpoint printed
by the service:

```bash
cp docs/stitchreaperos/visual/capture_vera_panel.gd \
  vera_bishop/limbs/godot_project/os/tests/
VISUAL_OUT="$PWD/docs/stitchreaperos/visual" \
STITCHREAPEROS_ENDPOINT="/path/to/session.endpoint" \
STITCHREAPEROS_VERA=1 \
STITCHREAPEROS_VERA_3D=1 \
STITCHREAPEROS_VERA_BRIDGE_PORT=8765 \
xvfb-run -a -s "-screen 0 1280x720x24" \
  godot --path vera_bishop/limbs/godot_project \
  --display-driver x11 --rendering-driver opengl3 \
  --script res://os/tests/capture_vera_panel.gd
```

The harness logs `VISUAL_VERA_CAPTURE size=1280x720 shots=3` and writes the
three frames above. Frame 09's bridge description reports `connected=true`,
`frames=1`, `has_bones=true`, `has_face=true` and `pose=drink`.

## What this proves

- The shell renders at 1280×720 with its real scene and scripts.
- The body is upright, lit, casts a shadow, and is composed beside the panel.
- Frames 08 and 09 are a real session round trip: real login, real launch
  intent, real panel status, and a real 3D bridge frame on the one GLB body.
- `WAITING` is reachable without a renderer; `LIVE` is reachable after the
  canonical bridge connects.

## What this does not prove

- **Frame 10 is a UI fixture.** It injects a status to exercise the offline
  typography; the body behind it is still the live stage's last pose.
- **The panel layout is a capture composition.** The harness sets 620×650;
  the panel has no resize control.
- **It is not an Android, sensor, motion, or interaction proof.** Drag, resize,
  focus, real logout, and hardware GPU rendering were not exercised here.
