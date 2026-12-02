# Godot session shell — approved

**Status:** approved · **Canonical:** [`vera_bishop/limbs/godot_project/`](../../../vera_bishop/limbs/godot_project) · **Audited:** 2026-11-17

## Approved surface

The Godot 4 session shell is approved for the interactive desktop surface at
**1280×720**:

- boot → login → desktop → terminal → QAZ Academy → Vera panel → logout;
- window drag, bottom-right resize, focus/raise, and the terminal/QAZ/Vera title bars;
- the real StitchRIP PTY child, including typed input, output, resize, and a clean `exit` (server result `exit_status=0`, `clean=true`);
- the opt-in Vera panel at its default `620×650` geometry at `(80,42)`;
- the full eight-line panel status at 160 pixels high, without clipping;
- the live 3D body feed and the panel's kill switch stopping that feed;
- a six-second live 3D observation with four captures, 13 samples and 17 bridge frames.

## Evidence

`python3 -m vera_bishop.tools.verify_godot_rig` passes without an engine: 39
bones, bind error 4.98e-07 m, jaw isolation -0.0404 m, seven face bones, and all
scene references resolve.

Godot **4.3.stable.official.77dcf97d8** is installed at
`.tools/godot/Godot_v4.3-stable_linux.x86_64`. All seven headless smokes pass:
avatar, shell, terminal, reconnect, QAZ, Vera panel and Vera 3D. Logs are in
[`../../evidence/godot-smokes-2026-11-17/`](../../evidence/godot-smokes-2026-11-17/).

A live **1280×720** X11 pass ran against the real Python session service with
the real StitchRIP PTY and Vera 3D feed. Eleven frames and the interaction log
are in [`../../evidence/godot-interaction-2026-11-17/`](../../evidence/godot-interaction-2026-11-17/).
The pass recorded:

- live boot, login, desktop, terminal, QAZ, Vera and logout in one session;
- terminal drag `(244,92) → (320,120)` and resize `960×600 → 700×500`;
- real PTY echo and `stty size` returning `24 70` for the resized grid;
- terminal close result `exit_status=0`, `method=exit`, `clean=true`;
- Vera opening at `80,42,620,650`, with status lines `8/8` visible;
- 3D body `LIVE`; a 6.6-second window produced 13 samples, 17 bridge frames, 1.70 units of movement and four poses (`reach`, `look`, `idle`, `walk`);
- four motion captures, including the body and rigid skirt at the start and after two seconds;
- kill switch removing the panel and disconnecting the bridge (`17 → 18` frames);
- terminal/QAZ/Vera title-bar focus raise.

The earlier fixture-driven capture remains in
[`../../evidence/godot-visual-2026-11-17/`](../../evidence/godot-visual-2026-11-17/).

## Limits

- The live pass used Xvfb and Mesa `llvmpipe`; pointer/key events were synthetic
  Godot input events delivered to the real controls, not physical hardware.
- The live motion window proves bridge/rig continuity, not cloth-quality or
  GPU-quality. The shipping 39-bone scene has no cloth simulation or skirt
  chain (`skirt_bones=0`); the cape/skirt are rigid to the hips. The separate
  49-bone skirt driver is not loaded here.
- Mesa `llvmpipe` is software rendering. It cannot support a defensible review
  of materials, shading, shadows, anti-aliasing, cloth intersections or
  rendering quality. Two late motion captures (`13c`, `13d`) are visually
  occluded by a room pillar; the motion log still covers the whole window.
- Audio fell back to the dummy driver.
- The Linux ISO/installer path, Android host, and device or GPU packaging remain
  separate gates.
- The Python core remains approved separately in
  [`../vera-bishop/APP.md`](../vera-bishop/APP.md).

## Verification commands

```bash
python3 -m vera_bishop.tools.verify_godot_rig
for name in avatar shell terminal reconnect qaz vera vera3d; do
  .tools/godot/Godot_v4.3-stable_linux.x86_64 --headless \
    --path vera_bishop/limbs/godot_project \
    --script "res://os/tests/smoke_$name.gd"
done
```

The live command and the eleven-frame evidence are documented in
[`../../evidence/godot-interaction-2026-11-17/README.md`](../../evidence/godot-interaction-2026-11-17/README.md).

## Migration status — frozen reference

On 2026-11-17 the owner chose to move the **3D front end** to a PC-first UE5
migration. This approved Godot shell is preserved unchanged as **reference,
regression evidence and fallback**:

- no deletion, no tier change and no transfer of this approval to UE5;
- no new Godot feature work; security/evidence-critical fixes only;
- the Python session, QAZ data and real PTY remain canonical;
- the UE5 scaffold is source-only and unverified; its gates and fallback are in
  [`../../../ue5/DECISION.md`](../../../ue5/DECISION.md) and
  [`../../../ue5/VERTICAL_SLICE.md`](../../../ue5/VERTICAL_SLICE.md).

If the UE5 gates fail or the frame budget cannot be measured, this shell remains
the usable fallback. Do not claim a UE5 build until the engine is available.
