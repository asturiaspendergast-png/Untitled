# Interaction and visual evidence

Recorded **2026-11-17**. The browser section is a real Chromium session against the live reference host at **1280×720**; the Godot section is a separate Xvfb/Mesa capture. Neither is a substitute for an ISO boot or a live Linux desktop session.

## Why the cloud browser

The cross-surface pass was recorded in the cloud browser because the local VM initially lacked Chromium's NSS, X11, and font libraries. Those libraries are now installed into the untracked workspace prefix `.tools/chromium-libs` (36 Ubuntu 24.04 package downloads, 51 MB), and the existing Linux staged-host Playwright test passes locally against that prefix. The cloud results below remain the cross-surface record; the local run is a separate staged-host check.

## Local Linux staged-host run

The existing `linux.tests.test_qaz_academy_browser` tests were run locally, not skipped. Playwright 1.65.2 is in `/tmp/pw-venv` for this run; the browser bundle is in the normal Playwright cache. Neither is a repository dependency.

```bash
PATH=/tmp/pw-venv/bin:$PATH \
LD_LIBRARY_PATH=.tools/chromium-libs/usr/lib/x86_64-linux-gnu \
FONTCONFIG_PATH=.tools/chromium-libs/etc/fonts \
XDG_DATA_DIRS=.tools/chromium-libs/usr/share:/usr/local/share:/usr/share \
QAZ_BROWSER_REQUIRED=1 make linux-test
```

Result: **Ran 20 tests in 7.007s — OK; 0 skipped**, including both staged-host QAZ browser tests. `QAZ_BROWSER_REQUIRED=1` makes a missing browser a failure instead of a skip.

## Headless VNC boot probe (2026-12-03)

[`2026-12-03-headless-vnc-probe/`](2026-12-03-headless-vnc-probe/README.md) is the
measured half of V01.08 §10.5: QEMU's host-loopback VNC server with no display
server and no guest NIC, against an Alpine netboot kernel and a busybox probe
initramfs. It is **not** an ISO boot, a Calamares install or a desktop session.
Raw files: `serial.log` (23,501 bytes), `guest-probe.txt`, `host-result.json` and
`vnc-framebuffer.png` (720×400, 6,887 bytes).

## Godot session proof (2026-11-17)

Godot **4.3.stable.official.77dcf97d8** is installed at `.tools/godot/Godot_v4.3-stable_linux.x86_64`. The seven existing headless smokes were run with that binary and the real Godot project. All seven exit 0 and print their `OS_SMOKE` line:

```bash
for name in avatar shell terminal reconnect qaz vera vera3d; do
  .tools/godot/Godot_v4.3-stable_linux.x86_64 --headless \
    --path vera_bishop/limbs/godot_project \
    --script "res://os/tests/smoke_$name.gd"
done
```

| Smoke | Result |
|---|---|
| avatar | `OS_SMOKE avatar body=main children=1` |
| shell | `OS_SMOKE shell phases=boot,login,desktop dock=left window=1 retry=ok` |
| terminal | `OS_SMOKE terminal bytes=ok frame=ok` |
| reconnect | `OS_SMOKE reconnect first=ok lost=ok retry=ok` |
| qaz | `OS_SMOKE qaz launch=ok scope=ok pathway=ok state=ok hint=ok complete=ok mastery=ok reject=visible eligibility=ok fallback=ok loss=clean retry=ok` |
| vera | `OS_SMOKE vera launch=ok status=ok ask=ok trace=ok error=local kill=ok` |
| vera3d | `OS_SMOKE vera3d enabled=ok connected=ok frame=ok` |

Raw logs: [`godot-smokes-2026-11-17/`](godot-smokes-2026-11-17/).

A fresh static capture also ran at **1280×720** through Xvfb and Mesa `llvmpipe`, using the project's `capture_visual.gd` harness. It produced seven PNGs and measured the canonical body upright with bounds `1.027288 × 1.943648 × 0.436211`:

- [`01_boot.png`](godot-visual-2026-11-17/01_boot.png)
- [`02_login.png`](godot-visual-2026-11-17/02_login.png)
- [`03_login_retry.png`](godot-visual-2026-11-17/03_login_retry.png)
- [`04_desktop_terminal.png`](godot-visual-2026-11-17/04_desktop_terminal.png)
- [`05_qaz_scope.png`](godot-visual-2026-11-17/05_qaz_scope.png)
- [`06_qaz_learner_state.png`](godot-visual-2026-11-17/06_qaz_learner_state.png)
- [`07_login_return.png`](godot-visual-2026-11-17/07_login_return.png)

The capture ran with `--display-driver x11 --rendering-driver opengl3`; audio fell back to the dummy driver and the dummy-renderer mesh warnings from the headless smokes are expected. This is a **fixture-driven static pass**. The live interaction pass below supersedes its old panel-layout limits.

## Godot live interaction — 2026-11-17

A live **1280×720** X11 pass ran against the real Python session service, the real StitchRIP PTY and the real Vera 3D feed. The latest rerun refreshed the eleven frames and logs in [`godot-interaction-2026-11-17/`](godot-interaction-2026-11-17/README.md):

- [`09_interaction_boot.png`](godot-interaction-2026-11-17/09_interaction_boot.png)
- [`10_interaction_dragged.png`](godot-interaction-2026-11-17/10_interaction_dragged.png)
- [`11_interaction_terminal_resized.png`](godot-interaction-2026-11-17/11_interaction_terminal_resized.png)
- [`12_interaction_qaz.png`](godot-interaction-2026-11-17/12_interaction_qaz.png)
- [`13a_interaction_motion_start.png`](godot-interaction-2026-11-17/13a_interaction_motion_start.png)
- [`13b_interaction_motion_2s.png`](godot-interaction-2026-11-17/13b_interaction_motion_2s.png)
- [`13c_interaction_motion_4s.png`](godot-interaction-2026-11-17/13c_interaction_motion_4s.png)
- [`13d_interaction_motion_end.png`](godot-interaction-2026-11-17/13d_interaction_motion_end.png)
- [`13_interaction_vera_live.png`](godot-interaction-2026-11-17/13_interaction_vera_live.png)
- [`14_interaction_after_kill.png`](godot-interaction-2026-11-17/14_interaction_after_kill.png)
- [`15_interaction_logout.png`](godot-interaction-2026-11-17/15_interaction_logout.png)

The run booted, logged in, opened the terminal, echoed through the PTY, resized to `700×500` with a `24 70` PTY grid, closed the terminal with a clean `exit_status=0`, opened and focused QAZ, opened Vera at `80,42,620,650`, and observed the live body for **6.6 seconds**: 13 samples, four captures, 17 bridge frames, four poses and 1.70 units of movement. It then killed the panel/bridge and logged out. Pointer and key events were synthetic Godot events delivered to the real controls; Mesa `llvmpipe` and the dummy audio driver were used. The shipping 39-bone model has no cloth simulation (`skirt_bones=0`); the late motion frames are also visually occluded by a room pillar.

## What was exercised

### Reference desktop

- Dismissed the boot plate.
- Opened QAZ from the dock and focused the existing StitchRIP window; focus moved and z-order changed from `22` to `24`.
- Mouse-dragged the StitchRIP window by its title bar from `(8,130)` to `(88,209)`.
- Touch-tapped the Reference dock button; the window opened and took focus.
- Touch-dragged the Reference window from `(8,174)` to `(68,248)`.

### Gem

- Clicked `7 + 8 =`; result `15`, history `7+8 = 15`.
- Switched to topology; pointer drag changed rotation from `x -12° · y 24°` to `x -30° · y 74°`.
- ArrowRight changed rotation to `x -30° · y 78°`.
- Touch drag changed rotation to `x -46° · y 116°`.
- Settings menu opened and closed on Escape; the workbook subject selector loaded 33 subjects.

### QAZ Academy

- Loaded `/qaz-academy`; 374 lesson rows at 1280×720.
- Searched `Hear the First Sound`; result count changed from 374 to 1 and the first row matched.
- Opened the lesson dialog; title matched and the body was 8,814 characters; closed it.
- Checked the first lesson; progress became `1/374`, `localStorage` stored `{"LANG-L0-01-01":true}`, and after reload the checkbox and `1/374` progress persisted.
- Opened the Language Art Studio; 36 cards rendered.
- Edited card `ART-001`, saved it (`Saved`), and exported all cards; the download succeeded with no failure.
- The copied export is [`qaz-language-art.json`](qaz-language-art.json). It contains `ART-001` with `"definition": "browser export marker"`.

The full machine-readable result is [`browser-results.json`](browser-results.json).

## Limits

- This proves browser interaction against the reference host at one viewport. It is **not** an ISO boot, a Linux desktop-session launch, or a Godot shell check.
- No screenshot or visual-composition review was performed; the checks are functional.
- The Linux staged-host browser tests passed locally only with the workspace-local Chromium prefix and a Playwright environment; the default system Python still lacks Playwright and will skip. The local check is still not an ISO boot or a Linux desktop-session launch.
- The Godot fixture set is static; the separate live interaction set proves the shell controls, PTY (including the child's clean `exit_status=0`), QAZ/Vera focus, panel layout, the 3D kill switch and a six-second live motion window. It does not prove cloth quality: the 39-bone scene has no cloth/skirt simulation and keeps the cape/skirt rigid to the hips. Mesa `llvmpipe` software rendering and the pillar occlusion of the late motion frames also prevent a GPU-quality or composition review. A real GPU, audio, and physical hardware input remain unverified.
