# StitchReaperOS Session Baseline — Design

**Status:** Draft for owner approval
**Date:** 2026-11-02
**Version:** 0.1
**Prepared for:** Thomas R. Gilbert II (StitchReaper)
**Repository:** `asturiaspendergast-png/Untitled`

---

## 1. Intent

StitchReaperOS already has a real terminal and a real boot animation, but it does
not yet have a session: there is no login, desktop, dock, window layer, or
per-user state connecting the boot screen to the shell.

This design defines the smallest honest OS-like session that can sit on top of
the existing Python terminal:

> Boot → login → desktop with a left dock → a real StitchRIP terminal window →
> logout, with profile and window state surviving a restart.

It is a **graphical Godot shell over a headless Python session service**, not a
kernel, bootable image, or installer. The session is the product boundary; the
Linux image can consume it later.

## 2. Current State

What exists and is proven:

- `stitchreaperos/terminal/` — 34 Python modules, 391 tests passing. Real PTY,
  VT parser, screen model, 46 commands, pipelines, VFS mounts, boot chain.
- `stitchreaperos/boot/` — deterministic 5×7 bitmap boot frames and a manifest.
- `vera_bishop/limbs/godot_project/` — a Godot 4.3 GL Compatibility avatar
  project with a verified loopback bridge.
- `docs/volumes/V10.08_os_foundation.md` — Debian stable + `live-build` is the
  eventual image direction, with `greetd`/`cage` for the kiosk session.
- Locked visual preference: refined dark editorial UI, left dock, window
  frames, boot/login sequence, no neon/emoji spam.

What does not exist:

- desktop, dock, login, window layer, session state;
- an app registry or application lifecycle;
- a bridge between the terminal process and a graphical shell;
- a 20-layer `os/` scaffold or installable image.

The `boot/` directory is a boot **animation**, not a bootloader. The existing
`FIRMWARE → KERNEL → VFS → SESSION → SHELL` chain is a `.stitch` script runner,
not kernel initialization. This design does not change that.

## 3. Baseline Definition

The baseline is a **session shell**, not an operating system distribution.

It starts as a normal desktop process on the host, opens a Godot window, plays
the boot sequence, presents a login/profile gate, shows a dark editorial desktop,
and launches the real StitchRIP shell inside a framed terminal window.

The first slice deliberately does **not** include:

- a kernel, init system, disk installer, ISO, or partition tool;
- multi-user accounts or password security claims;
- free window placement, physics, collision, or companion simulation;
- the 3D Vera avatar inside the shell;
- Android, Termux, or APK packaging;
- a second terminal implementation.

## 4. Goals

1. One command starts the Python session service and the Godot shell.
2. Boot frames hand off to a login/profile screen.
3. Login reaches a desktop with a left dock and a framed terminal window.
4. The terminal is the existing StitchRIP running in a real PTY; its 391 tests
   remain the terminal's contract.
5. Logout closes the terminal, saves state, and returns to login.
6. Restarting the session restores profile and window geometry, and opens a
   fresh terminal in the restored frame.
7. The Python core is testable headlessly; Godot is a replaceable view.
8. The shell honors the locked visual direction: dark editorial palette, left
   dock, window frames, restrained typography, no neon/emoji clutter.
9. The design leaves a clean seam for the future 3D avatar, Vera panel, Debian
   image, and Android host.

## 5. Non-Goals

- Building a kernel or a bootable ISO in this slice.
- Replacing `greetd`, `cage`, or the future Debian session manager.
- Multi-user profiles, remote login, or authentication security.
- A general-purpose window manager.
- Reimplementing ANSI parsing or shell dispatch in GDScript.
- Shipping the full 3D avatar or the game layer.
- Moving the existing Vera Godot project or duplicating its `.glb` assets.
- Internet access, telemetry, or a hosted service.

## 6. Anti-Goals

These are failures even if the screen looks correct:

- a login screen that implies security it does not provide;
- a second shell or a second ANSI parser;
- Python state living only in Godot scene nodes;
- the terminal child owning the UI event loop;
- a full-screen fake desktop that cannot be tested without a display;
- committing generated boot PNGs or build output without a reproducible command;
- adding a third-party Python dependency to the baseline.

## 7. Constraints

- **Python:** standard library only for the session core; Python 3.11+.
- **Godot:** 4.3, GL Compatibility, matching the existing avatar project.
- **Display:** 1280×720 design canvas, 16:9; windowed desktop app. The boot
  generator already targets 1280×720.
- **Platform:** Linux first; Windows/macOS are development hosts, not baseline
  targets. The image target is Debian later.
- **Loopback only:** the session bridge binds `127.0.0.1`; no network service.
- **Single user:** one active profile in 0.1.
- **No Godot binary in this cloud workspace:** Python tests can run here; Godot
  smoke and visual tests require a local Godot 4.3 install.

## 8. Approaches Considered

### A. Godot shell + Python session core — chosen

Godot renders boot, login, desktop, dock, and window frames. Python owns the
state machine, profile store, app lifecycle, and PTY. A loopback JSON-line
protocol joins them. The terminal's existing `Screen`/`AnsiParser` produce a
compact cell frame for Godot to draw.

**Why chosen:** it matches the locked visual direction, uses the project's
Godot direction, keeps the tested Python terminal intact, and leaves a direct
path to the Debian `cage` session. It also keeps the UI replaceable: a future
web or TUI shell can speak the same session protocol.

**Trade-off:** two runtimes, a new protocol, and a custom terminal view in Godot.
Godot 4.3 must be installed. The 3D avatar is not in the first slice because it
lives in a separate Godot project and must not be duplicated.

### B. Web desktop + Python session core

A local Python server serves an HTML/CSS/JS desktop; the terminal is rendered by
xterm.js (or a small renderer) attached to the real PTY.

**Why not chosen:** fastest visual iteration, but introduces a second frontend
stack and has no existing 3D avatar. It remains a viable later shell because the
Python session core is presentation-independent.

### C. ANSI/TUI desktop

Use `Screen` and `AnsiParser` directly for login, dock, and window panes.

**Why not chosen:** smallest and most testable, but it cannot meet the locked
graphical style or show Vera's body. It remains useful as a headless contract
harness and a fallback for machines without Godot.

## 9. Architecture

```
┌──────────────────────────────┐
│ Godot shell (4.3)            │
│ boot · login · desktop       │
│ dock · window frame          │
│ terminal cell renderer       │
└──────────────┬───────────────┘
               │ loopback JSON lines
┌──────────────▼───────────────┐
│ Python session service       │
│ state machine · profile      │
│ app registry · window state  │
│ terminal adapter             │
│  ├─ Screen / AnsiParser      │
│  └─ PTY → StitchRIP shell    │
└──────────────────────────────┘
```

The Python session is authoritative. Godot sends intents and renders state; it
does not decide whether a login succeeded, whether a terminal exists, or what
the saved window geometry is. The terminal child starts with `--no-boot` in
0.1; the `FIRMWARE → KERNEL → VFS → SESSION → SHELL` chain remains available
for the future image rather than running twice.

### 9.1 New files

```
stitchreaperos/session/
├── __init__.py
├── __main__.py        # start server, write endpoint, optionally launch Godot
├── state.py           # phase enum and transitions
├── store.py           # profile.json / session.json, atomic writes
├── apps.py            # app registry and lifecycle
├── terminal_app.py    # PTY + Terminal + Screen frame snapshots
├── protocol.py        # JSON-line message validation
└── server.py          # loopback listener, token, client loop

stitchreaperos/shell/
├── project.godot      # Godot 4.3, GL Compatibility, 1280×720
├── scenes/
│   ├── session.tscn   # root state host
│   ├── boot.tscn
│   ├── login.tscn
│   ├── desktop.tscn
│   ├── dock.tscn
│   └── terminal_window.tscn
├── scripts/
│   ├── session_client.gd
│   ├── session_shell.gd
│   ├── boot_player.gd
│   ├── terminal_view.gd
│   └── window_frame.gd
├── assets/boot/       # generated PNG sequence, not hand-authored
└── tests/smoke.gd
```

The existing `vera_bishop/limbs/godot_project/` remains untouched. The OS shell
does not import it. A later slice may introduce a shared `art/` asset contract
for the avatar; copying the `.glb` or scenes into the shell is forbidden.

### 9.2 State machine

```
BOOTING ──boot_complete──▶ LOGIN ──login──▶ DESKTOP
                              ▲               │
                              └──logout───────┤
                                              └──shutdown──▶ EXITING
```

Rules:

- `BOOTING` runs once per process start; `--skip-boot` starts at `LOGIN`.
- `LOGIN` accepts the configured profile name only; 0.1 has no password.
- `DESKTOP` requires an active profile and at least one app registry entry.
- A fresh profile opens one terminal after login; an existing profile restores
  its saved windows.
- `logout` closes all app processes, saves state, returns to `LOGIN`.
- `shutdown` closes apps, saves state, stops the server, and exits.
- `LOCKED` is reserved for a later slice; 0.1 exposes no lock control.
- A client disconnect does not silently destroy the profile; it returns to
  `LOGIN` after the active terminal is closed and state is saved. If the
  service launched Godot and Godot exits, the service saves state and stops the
  terminal child before exiting.

## 10. Session and Storage

`STITCHREAPEROS_HOME` defaults to `~/.stitchreaperos` and contains:

```
profile.json      # schema, display name, created/last-login timestamps
session.json      # schema, phase, window geometry, dock order, last app
terminal/         # STITCHRIP_HOME for the child: config, history, logs
session.endpoint  # mode 0600: port, token, pid
```

The directory is mode 0700 and the endpoint file is mode 0600. All writes are
temp-file + `os.replace`. A corrupt JSON file is moved aside as
`<name>.corrupt-<epoch>` and defaults are used; the shell reports the recovery.
Window geometry is saved on drag-end, close, and logout, not on every mouse
move.

`session.json` uses a versioned schema:

```json
{
  "schema": 1,
  "profile": "default",
  "windows": [
    {"id": "win-1", "app": "terminal", "x": 244, "y": 92,
     "w": 960, "h": 600, "z": 1}
  ],
  "dock": ["terminal"],
  "last_app": "terminal"
}
```

The terminal's own history/config live under `STITCHREAPEROS_HOME/terminal`, so
the OS owns its storage without inventing a second terminal configuration.

## 11. Protocol

Transport: TCP on `127.0.0.1`, newline-delimited JSON, one client. The server
writes `session.endpoint` with a random port and a 32-byte token. Godot reads
that file and sends the token in its first message. The endpoint file is mode
0600 and is removed on clean shutdown.

Client → server:

```json
{"type":"hello","protocol":1,"token":"…","client":"godot"}
{"type":"intent","name":"login","profile":"default"}
{"type":"intent","name":"launch","app":"terminal"}
{"type":"intent","name":"close","window":"win-1"}
{"type":"intent","name":"logout"}
{"type":"intent","name":"shutdown"}
{"type":"terminal.input","window":"win-1","data":"<base64>"}
{"type":"terminal.resize","window":"win-1","rows":30,"cols":100}
```

Server → client:

```json
{"type":"welcome","protocol":1,"phase":"login","profile":"default"}
{"type":"state","phase":"desktop","windows":[…],"dock":["terminal"]}
{"type":"terminal.frame","window":"win-1","rows":30,"cols":100,
 "cursor":{"row":4,"col":12,"visible":true},
 "dirty":[[0,[["$ ",[null,null,2]],["> ",[76,null,0]],["ver",[null,null,0]]]]],
 …}
{"type":"terminal.exit","window":"win-1","status":0}
{"type":"error","code":"bad_intent","message":"…"}
```

A terminal frame contains only rows that changed since the last frame. On first
attach, after a resize, or after a reconnect it contains the full screen. Each
row is a list of run-length encoded `[text, [fg, bg, flags]]` pairs; `fg` and
`bg` are palette indices or `#rrggbb`, and `flags` is a small attribute bitmask.
The Python side computes the diff from `Screen.grid`; Godot never parses ANSI.
The session token is never written to `session.json`, logs, or terminal
scrollback.

## 12. Godot Shell

- **Boot:** plays the PNG sequence generated by `stitchreaperos/boot` at 12 fps,
  skips on key/click, then sends `boot_complete`. Generate the assets with a
  documented build target; do not hand-edit them.
- **Login:** a dark editorial card with the profile name and a single Continue
  action. 0.1 has no password; the screen says it is a profile gate, not an
  authentication boundary.
- **Desktop:** charcoal/ink background, subtle paper grain if it is a cheap
  shader, left dock, top status strip. No neon gradients or emoji.
- **Dock:** vertical, left edge, one icon for Terminal in 0.1. Running state is
  a small marker, not an animated badge.
- **Window frame:** title bar with app name, close control, focus border. A
  single terminal window is draggable by its title bar; geometry is clamped to
  the desktop. Free resize, stacking, and physics are deferred.
- **Terminal view:** a custom `Control` that draws the cell grid with a
  monospace `SystemFont`; cursor, selection, and scrollback are later. It maps
  printable keys, Enter, Tab, Backspace, Esc, arrows, Ctrl-C/D/L, and paste to
  the PTY. The Python side owns all byte semantics.
- **Error state:** if the session server is unreachable, the shell shows a
  clear retry screen with the endpoint path; it does not pretend the terminal is
  running.

The shell is a replaceable view. A future web or TUI frontend can speak the same
protocol without changing the session core.

## 13. Launch and Packaging

Development:

```bash
make session
# or
python -m stitchreaperos.session --launch-godot
```

`make session` starts the Python service, writes the endpoint, resolves
`GODOT`/`godot4`, and opens `stitchreaperos/shell`. If Godot is missing, it
prints the exact install/setup message and leaves the service stopped. The
service owns the Godot child: a Godot exit saves state and closes the terminal;
a service exit leaves Godot on its disconnected/retry screen.

The future Debian image starts the Python service and launches Godot under
`cage`; the image is out of scope here. A `--headless` session mode runs the
state machine and a fake client for tests.

## 14. Testing

Python:

- state transitions and invalid intents;
- profile/session store atomicity and corrupt-file recovery;
- endpoint file permissions and token rejection;
- protocol validation and framing;
- terminal adapter: spawn, output frame, input bytes, resize, exit;
- end-to-end fake client: boot → login → desktop → terminal → `ver` output →
  logout → restart restores geometry.

Godot:

- headless smoke: load `session.tscn`, instantiate boot/login/desktop/terminal,
  assert dock and window nodes exist;
- manual visual pass at 1280×720: boot, login, desktop, terminal `ver`, `ls`,
  logout, relaunch;
- no screenshot is committed unless it is generated by a documented command.

Existing terminal suite:

```bash
python -m unittest discover -s stitchreaperos/tests -t .
```

must remain **391 passing**. The new suite is additive.

## 15. First Slice

The first shippable slice is deliberately narrow:

1. Python session service with state, store, protocol, and a real PTY.
2. Godot boot → login → desktop → one terminal window → logout.
3. Window geometry and profile persist across restart.
4. Terminal input/output covers ordinary commands and Ctrl-C.
5. Headless Python integration test plus Godot smoke test.

Not in the first slice: Vera panel, 3D avatar, multiple windows, free resize,
physics, notifications, settings app, file manager, Android, ISO.

## 16. Exit Criteria

- `make session` opens the shell on a machine with Godot 4.3.
- Boot sequence reaches login; Continue reaches desktop.
- Terminal opens StitchRIP, runs `ver` and a pipeline, and accepts Ctrl-C.
- Logout returns to login; terminal child is gone.
- Relaunch restores profile and terminal frame geometry.
- Existing 391 terminal tests pass; new Python tests pass.
- Godot headless smoke passes; manual visual inspection matches the locked
  dark editorial direction.
- No second shell, ANSI parser, or terminal implementation exists.

## 17. Risks and Open Decisions

| Risk / decision | Mitigation / call |
|---|---|
| Godot not installed in this VM | Python core tests run here; visual tests require a local Godot 4.3. Report this honestly. |
| Terminal frame volume | Dirty-row runs, 20–30 fps cap, full frame only on attach. |
| Font/wide-character alignment | Monospace `SystemFont` first; test ASCII and a few wide glyphs; bundle a font only if needed. |
| Profile gate mistaken for security | Label it as a profile gate; real authentication belongs to `greetd` in the image. |
| 3D avatar lives in a separate Godot project | Do not copy it; defer to a shared `art/` contract. 0.1 uses no avatar. |
| Free window management expands scope | 0.1: one draggable terminal window, fixed initial size, clamped geometry. |
| Boot asset drift | Generate PNGs from `boot/frames.py`; never hand-edit. |
| Protocol compatibility | `protocol: 1` in `hello`; reject mismatches with a clear error. |

Builder calls made in this draft (owner may override):

- no password in 0.1;
- 1280×720 design canvas;
- no 3D avatar in 0.1;
- one terminal window, draggable but not freely resizable;
- monospace `SystemFont` rather than a bundled font;
- `stitchreaperos/shell/` rather than `06_GAME/` for the OS chrome. The latter
  remains the long-term hierarchy name; this is the working location.

## 18. What This Unlocks

Once this session contract exists, the next slices can attach without rewriting
the shell:

- a Vera panel reading `state()`;
- the 3D avatar in a shared art project;
- a files app over the VFS;
- settings and a profile picker;
- the Debian `cage` image;
- a web or TUI frontend speaking the same protocol.

The baseline is successful when the terminal is no longer the whole product:
boot, identity, desktop, application lifecycle, and storage form one session.
