# StitchReaperOS Session Baseline (with Vera Stage) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver a boot → login → desktop → real StitchRIP terminal → logout session whose background is the existing 3D Vera body.

**Architecture:** Python owns the session state, profile/window persistence, app lifecycle, PTY, and terminal cell grid. The existing Godot project is the canonical shell host: `res://main.tscn` remains the body, `AvatarStage` instances it in a `SubViewport`, and new OS chrome lives under `res://os/`. A loopback JSON-line protocol joins the two runtimes.

**Tech Stack:** Python 3.11+ standard library, Godot 4.3 GL Compatibility, existing `stitchreaperos.terminal` PTY/VT stack, existing `vera_bishop` Godot body.

**Spec:** `docs/superpowers/specs/2026-11-02-stitchreaperos-session-baseline-design.md`

## Global Constraints

- Python 3.11+; **standard library only** in `stitchreaperos/session/` — no new dependencies.
- Godot **4.3**, GL Compatibility, **1280×720** design canvas.
- The canonical Godot host is `vera_bishop/limbs/godot_project`; `main.tscn` stays the body. Do **not** copy the `.glb`, `main.tscn`, or body scripts.
- The 3D stage is rendered; 0.1 does not start or fake a Vera motor/AI feed. The existing 8765 bridge is disabled in the shell by default.
- Session transport binds **127.0.0.1 only**, one client at a time, with a random token.
- One profile, `default`; 0.1 is a **profile gate**, not a password boundary.
- Terminal child runs with `--no-boot`; `STITCHRIP_HOME` is `$STITCHREAPEROS_HOME/terminal`.
- The existing **391** terminal tests must still pass. The full `stitchreaperos/tests` discovery will report more once the additive session tests land.
- `python -m unittest discover -s vera_bishop/tests -t .` must remain **689 passing**.
- Generated boot PNGs are not committed; `make boot-frames` regenerates them under `vera_bishop/limbs/godot_project/os/assets/boot/`.
- `session.endpoint` and all session JSON are owner-only: directory `0700`, files `0600`; no token in logs or `session.json`.
- No kernel, ISO, installer, multi-user support, free window manager, or second terminal implementation.

## Review Focus

These are the five failure modes most likely to hurt a user, and the task that pins each one:

1. **Orphaned terminal child** — logout, window close, or Godot disconnect must terminate the PTY. Pinned in Task 4 and Task 9.
2. **Stale or forged endpoint** — wrong token, stale PID, or leftover endpoint must not grant a session. Pinned in Task 4.
3. **Lost terminal rows** — resize, reconnect, or reconnect-after-crash must send a full frame rather than a diff over an empty canvas. Pinned in Task 3 and Task 4.
4. **Broken avatar seam** — the shell must instantiate exactly the canonical body, not a copy, and must not stall retrying an absent 8765 server. Pinned in Task 6.
5. **Key/Unicode corruption** — Enter, Ctrl-C, arrows, paste, and wide glyphs must not send wrong bytes or corrupt the grid. Pinned in Task 3 and Task 8.

---

## File Structure

```
stitchreaperos/session/
├── __init__.py
├── __main__.py          # CLI: serve, launch Godot, endpoint env
├── state.py             # Phase, WindowState, SessionState
├── store.py             # profile.json / session.json, atomic private writes
├── apps.py              # AppSpec, AppRegistry, App protocol
├── machine.py           # phase transitions + app lifecycle
├── terminal_app.py      # PTY TerminalApp, session_command, terminal_env
├── frames.py            # cell-to-wire terminal frame encoder
├── protocol.py          # JSON-line framing and hello validation
└── server.py            # loopback server, token, intents, frame pump

stitchreaperos/tests/
├── test_session_state.py
├── test_session_store.py
├── test_session_machine.py
├── test_session_terminal.py
├── test_session_protocol.py
├── test_session_server.py
├── test_session_cli.py
└── test_session_integration.py

vera_bishop/limbs/godot_project/
├── project.godot                         # modified: shell main scene, 1280×720
├── main.tscn / main.gd / vera_*.gd        # unchanged canonical body
└── os/
    ├── scenes/
    │   ├── session.tscn
    │   ├── avatar_stage.tscn
    │   ├── boot.tscn
    │   ├── login.tscn
    │   ├── desktop.tscn
    │   ├── dock.tscn
    │   └── terminal_window.tscn
    ├── scripts/
    │   ├── avatar_stage.gd
    │   ├── session_client.gd
    │   ├── session_shell.gd
    │   ├── boot_player.gd
    │   ├── login.gd
    │   ├── desktop.gd
    │   ├── dock.gd
    │   ├── terminal_view.gd
    │   ├── terminal_window.gd
    │   ├── window_frame.gd
    │   └── palette.gd
    ├── assets/boot/          # generated, gitignored
    └── tests/
        ├── smoke_avatar.gd
        ├── smoke_shell.gd
        └── smoke_terminal.gd

Makefile                                  # modified: session, boot-frames
.gitignore                                # modified: generated boot assets
```

`main.tscn` is never edited. The shell adds only `res://os/` and changes the project entry point after the shell scenes exist.

---

### Task 1: Session State and Private Store

**Files:**
- Create: `stitchreaperos/session/__init__.py`
- Create: `stitchreaperos/session/state.py`
- Create: `stitchreaperos/session/store.py`
- Test: `stitchreaperos/tests/test_session_state.py`
- Test: `stitchreaperos/tests/test_session_store.py`

**Interfaces:**
- `Phase(str, Enum)`: `BOOTING`, `LOGIN`, `DESKTOP`, `EXITING`.
- `WindowState`: fields `id: str`, `app: str`, `x: int`, `y: int`, `w: int`, `h: int`, `z: int`; `to_dict()`, `from_dict()`, `clamped(desktop_w=1280, desktop_h=720)`.
- `SessionState`: fields `phase`, `profile`, `windows: list[WindowState]`, `dock: list[str]`, `last_app: str`; `to_dict()`, `from_dict()`, `payload()`, `window(window_id) -> WindowState | None`.
- `Store(home: Path | None = None)`: `home`, `ensure()`, `load_profile() -> Profile`, `save_profile(profile)`, `load_session() -> SessionState`, `save_session(state)`, `mark_login()`, `endpoint_path -> Path`.
- `Profile`: `name="default"`, `created_at`, `last_login: str | None`.

- [ ] **Step 1: Write the failing state tests**

```python
# stitchreaperos/tests/test_session_state.py
import unittest
from stitchreaperos.session.state import Phase, SessionState, WindowState


class TestSessionState(unittest.TestCase):
    def test_window_round_trip_preserves_geometry(self):
        window = WindowState("win-1", "terminal", 300, 120, 900, 560, 2)
        self.assertEqual(WindowState.from_dict(window.to_dict()), window)

    def test_payload_is_the_desktop_contract(self):
        state = SessionState(phase=Phase.DESKTOP, windows=[
            WindowState("win-1", "terminal", 244, 92, 960, 600, 1)
        ])
        payload = state.payload()
        self.assertEqual(payload["phase"], "desktop")
        self.assertEqual(payload["windows"][0]["app"], "terminal")
        self.assertEqual(payload["dock"], ["terminal"])

    def test_unknown_schema_is_rejected(self):
        with self.assertRaises(ValueError):
            SessionState.from_dict({"schema": 99, "windows": []})
```

- [ ] **Step 2: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_state -v`
Expected: `ModuleNotFoundError: No module named 'stitchreaperos.session'`

- [ ] **Step 3: Implement `state.py`**

Use `@dataclass(slots=True)` and a module constant `SCHEMA_VERSION = 1`. Serialize `phase.value`, not the enum. `clamped()` must keep the window at least 320×200 and inside the 1280×720 desktop; `from_dict()` must reject a schema other than `1` with `ValueError("unsupported schema")`.

- [ ] **Step 4: Write the failing store tests**

```python
# stitchreaperos/tests/test_session_store.py
import json
import stat
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.session.state import SessionState, WindowState
from stitchreaperos.session.store import Store


class TestStore(unittest.TestCase):
    def test_first_session_has_a_private_home(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder) / "home")
            store.save_session(SessionState(windows=[
                WindowState("win-1", "terminal", 244, 92, 960, 600, 1)
            ]))
            self.assertEqual(stat.S_IMODE(store.home.stat().st_mode), 0o700)
            self.assertFalse(list(store.home.glob("*.tmp")))
            self.assertEqual(store.load_session().windows[0].x, 244)

    def test_corrupt_session_is_quarantined(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder))
            store.ensure()
            (store.home / "session.json").write_text("{broken", encoding="utf-8")
            loaded = store.load_session()
            self.assertEqual(loaded.windows, [])
            self.assertTrue(list(store.home.glob("session.json.corrupt-*")))

    def test_profile_mark_login_writes_timestamp(self):
        with tempfile.TemporaryDirectory() as folder:
            store = Store(Path(folder))
            store.mark_login()
            profile = store.load_profile()
            self.assertEqual(profile.name, "default")
            self.assertIsNotNone(profile.last_login)
            self.assertEqual(json.loads((store.home / "profile.json").read_text())["name"], "default")
```

- [ ] **Step 5: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_store -v`
Expected: FAIL because `Store` is not defined.

- [ ] **Step 6: Implement `store.py`**

`ensure()` creates the home directory with `mode=0o700`. All writes use a sibling temporary file, `os.replace`, then `chmod(0o600)`. A corrupt JSON file is renamed to `<name>.corrupt-<unix timestamp>` and the default is returned. `load_profile()` creates a default in memory but writes it only through `save_profile()` or `mark_login()`. Timestamps are ISO-8601 UTC with `timespec="seconds"`.

- [ ] **Step 7: Run both test modules**

Run: `python -m unittest stitchreaperos.tests.test_session_state stitchreaperos.tests.test_session_store -v`
Expected: PASS.

- [ ] **Step 8: Commit**

```bash
git add stitchreaperos/session/__init__.py stitchreaperos/session/state.py stitchreaperos/session/store.py stitchreaperos/tests/test_session_state.py stitchreaperos/tests/test_session_store.py
git commit -m "feat: add session state and private store"
```

---

### Task 2: App Registry and Session Machine

**Files:**
- Create: `stitchreaperos/session/apps.py`
- Create: `stitchreaperos/session/machine.py`
- Test: `stitchreaperos/tests/test_session_machine.py`

**Interfaces:**
- `App(Protocol)`: `close() -> None`.
- `AppSpec`: `id: str`, `title: str`, `factory: Callable[[WindowState], App]`.
- `AppRegistry`: `register(spec)`, `open(app_id: str, window: WindowState) -> App`, `close(window_id: str)`, `close_all()`, `get(window_id: str) -> App | None`, `running() -> list[str]`.
- `SessionMachine(store: Store, apps: AppRegistry)`:
  - `state -> SessionState`
  - `boot_complete() -> None`
  - `login(profile: str = "default") -> None`
  - `launch(app: str) -> WindowState`
  - `close(window_id: str) -> None`
  - `logout() -> None`
  - `shutdown() -> None`
  - `payload() -> dict`

- [ ] **Step 1: Write the failing machine tests**

```python
# stitchreaperos/tests/test_session_machine.py
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.session.apps import AppRegistry, AppSpec
from stitchreaperos.session.machine import SessionMachine
from stitchreaperos.session.state import Phase, WindowState
from stitchreaperos.session.store import Store


class FakeApp:
    def __init__(self):
        self.closed = False

    def close(self):
        self.closed = True


class TestMachine(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.store = Store(Path(self.tmp.name))
        self.apps = AppRegistry()
        self.made = []
        def factory(window):
            app = FakeApp()
            self.made.append((window.id, app))
            return app
        self.apps.register(AppSpec("terminal", "Terminal", factory))
        self.machine = SessionMachine(self.store, self.apps)

    def tearDown(self):
        self.tmp.cleanup()

    def test_login_opens_a_terminal_and_logout_closes_it_without_losing_geometry(self):
        self.machine.boot_complete()
        self.machine.login()
        self.assertEqual(self.machine.state.phase, Phase.DESKTOP)
        self.assertEqual(self.machine.state.windows[0].app, "terminal")
        self.machine.logout()
        self.assertEqual(self.machine.state.phase, Phase.LOGIN)
        self.assertTrue(self.made[0][1].closed)
        self.machine.login()
        self.assertEqual(self.machine.state.windows[0].x, 244)

    def test_unknown_profile_is_rejected(self):
        self.machine.boot_complete()
        with self.assertRaises(ValueError):
            self.machine.login("someone-else")
```

- [ ] **Step 2: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_machine -v`
Expected: FAIL because `apps`/`machine` do not exist.

- [ ] **Step 3: Implement `apps.py`**

`AppRegistry.open()` raises `KeyError` for an unknown app id and returns the existing app if the window id is already open. `close()` removes the app after calling `close()`; `close_all()` calls every app exactly once. `running()` returns window ids.

- [ ] **Step 4: Implement `machine.py`**

Load the saved state from the store. On construction, force `phase=BOOTING` and keep saved windows for restore. `boot_complete()` moves `BOOTING → LOGIN`, saves. `login()` requires `LOGIN` and the configured profile name; opens every saved window through the registry, or launches `terminal` when there are none; moves `LOGIN → DESKTOP`; saves and calls `store.mark_login()`. `launch()` requires `DESKTOP`, allocates `win-N` (next integer), clamps geometry, registers the window, and saves. `close()` closes and removes one window. `logout()` requires `DESKTOP`, closes apps, keeps the window list, moves to `LOGIN`, saves. `shutdown()` closes apps, moves to `EXITING`, saves.

- [ ] **Step 5: Run the machine tests**

Run: `python -m unittest stitchreaperos.tests.test_session_machine -v`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add stitchreaperos/session/apps.py stitchreaperos/session/machine.py stitchreaperos/tests/test_session_machine.py
git commit -m "feat: add session app registry and state machine"
```

---

### Task 3: Real PTY Adapter and Terminal Frame Encoding

**Files:**
- Create: `stitchreaperos/session/terminal_app.py`
- Create: `stitchreaperos/session/frames.py`
- Test: `stitchreaperos/tests/test_session_terminal.py`

**Interfaces:**
- `TERMINAL_ROWS = 30`, `TERMINAL_COLS = 100`.
- `session_command() -> list[str]` returns `[sys.executable, "-m", "stitchreaperos.terminal.shell", "--no-boot"]`.
- `terminal_env(home: Path) -> dict[str, str]` returns `child_env()` plus `STITCHRIP_HOME=str(home / "terminal")`.
- `TerminalApp(window: WindowState, *, home: Path, command: list[str] | None = None)`:
  - `pump() -> bool`
  - `write(data: bytes) -> None`
  - `resize(rows: int, cols: int) -> None`
  - `frame(previous: list[list[Cell]] | None = None) -> tuple[dict, list[list[Cell]]]`
  - `close() -> None`
  - `session`, `terminal` attributes
- `FLAG_BITS`: ordered `(name, bit)` pairs; bit values `1, 2, 4, 8, 16, 32, 64`.
- `encode_terminal_frame(window: str, screen: Screen, previous: list[list[Cell]] | None = None) -> tuple[dict, list[list[Cell]]]`.

- [ ] **Step 1: Write the failing frame-encoder test**

```python
# stitchreaperos/tests/test_session_terminal.py
import unittest
from stitchreaperos.session.frames import encode_terminal_frame
from stitchreaperos.terminal.screen import Screen


class TestFrameEncoder(unittest.TestCase):
    def test_first_frame_and_diff(self):
        screen = Screen(3, 8)
        screen.write("alpha")
        first, snapshot = encode_terminal_frame("win-1", screen)
        self.assertTrue(first["dirty"][0][1][0][0].startswith("alpha"))
        self.assertEqual(first["cursor"]["col"], 5)

        screen.move(1, 0)
        screen.write("beta")
        second, _ = encode_terminal_frame("win-1", screen, snapshot)
        self.assertEqual([row[0] for row in second["dirty"]], [1])
        self.assertTrue(second["dirty"][0][1][0][0].startswith("beta"))

    def test_resize_forces_a_full_frame(self):
        screen = Screen(3, 8)
        screen.write("alpha")
        first, snapshot = encode_terminal_frame("win-1", screen)
        screen.resize(4, 8)
        second, _ = encode_terminal_frame("win-1", screen, snapshot)
        self.assertEqual(len(second["dirty"]), 4)

    def test_wide_character_keeps_its_base_cell(self):
        screen = Screen(2, 6)
        screen.write("字")
        frame, _ = encode_terminal_frame("win-1", screen)
        text = "".join(run[0] for row in frame["dirty"] for run in row[1])
        self.assertIn("字", text)
```

- [ ] **Step 2: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_terminal.TestFrameEncoder -v`
Expected: FAIL because `stitchreaperos.session.frames` does not exist.

- [ ] **Step 3: Implement `frames.py`**

A row is run-length encoded by `(fg, bg, flags)`. Each run is `[text, [fg, bg, flags]]`. `fg`/`bg` are `None`, an integer palette index, or `[r, g, b]`. Skip `wide_tail` cells but keep their base character's text; a run's text may contain combining marks. A blank row is `[]`. `dirty` is a list of `[row_index, runs]`. If `previous is None` or its dimensions differ, every row is dirty. Cursor is `{"row": screen.row, "col": screen.col, "visible": screen.cursor_visible}`.

- [ ] **Step 4: Write the failing terminal tests**

```python
class TestTerminalApp(unittest.TestCase):
    def test_real_child_text_reaches_the_frame(self):
        with tempfile.TemporaryDirectory() as folder:
            window = WindowState("win-1", "terminal", 244, 92, 960, 600, 1)
            app = TerminalApp(window, home=Path(folder),
                              command=[sys.executable, "-c", "print('ready')"])
            try:
                for _ in range(100):
                    if app.pump():
                        break
                    time.sleep(0.02)
                frame, _ = app.frame()
            finally:
                app.close()
        text = "".join(run[0] for row in frame["dirty"] for run in row[1])
        self.assertIn("ready", text)

    def test_default_command_skips_the_boot_chain(self):
        self.assertEqual(session_command()[-1], "--no-boot")
```

Add `test_input_reaches_child`, `test_terminal_home_is_passed`, and `test_close_terminates_child`. The input child is:

```python
[sys.executable, "-c",
 "import sys; print('ready', flush=True); print('got:' + sys.stdin.readline().strip(), flush=True)"]
```

Write `b"stitch\n"`, pump until `got:stitch`, then close.

- [ ] **Step 5: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_terminal -v`
Expected: FAIL because `TerminalApp` does not exist.

- [ ] **Step 6: Implement `terminal_app.py`**

Create the session with `open_session(command or session_command(), rows=TERMINAL_ROWS, cols=TERMINAL_COLS, env=terminal_env(home))` and wrap it in `Terminal`. `close()` closes both the terminal transcript and session; it must be idempotent. `frame()` calls `encode_terminal_frame`.

- [ ] **Step 7: Run the terminal tests**

Run: `python -m unittest stitchreaperos.tests.test_session_terminal -v`
Expected: PASS.

- [ ] **Step 8: Commit**

```bash
git add stitchreaperos/session/terminal_app.py stitchreaperos/session/frames.py stitchreaperos/tests/test_session_terminal.py
git commit -m "feat: adapt the real PTY and encode terminal frames"
```

---

### Task 4: Loopback Protocol and Session Server

**Files:**
- Create: `stitchreaperos/session/protocol.py`
- Create: `stitchreaperos/session/server.py`
- Test: `stitchreaperos/tests/test_session_protocol.py`
- Test: `stitchreaperos/tests/test_session_server.py`

**Interfaces:**
- `PROTOCOL_VERSION = 1`.
- `ProtocolError(ValueError)`.
- `encode_message(message: dict) -> bytes`: compact UTF-8 JSON plus `\n`.
- `decode_message(line: str | bytes) -> dict`: exactly one object; reject blank, invalid JSON, non-object.
- `validate_hello(message: dict, token: str) -> None`: require `type=="hello"`, `protocol==1`, and `hmac.compare_digest(message.get("token",""), token)`; raise `ProtocolError` otherwise.
- `SessionServer(home: Path | None = None, *, terminal_command: list[str] | None = None, token: str | None = None, skip_boot: bool = False)`:
  - `start() -> int` binds `127.0.0.1:0`, writes the endpoint, returns the port.
  - `serve_forever() -> None`.
  - `stop() -> None`.
  - `port: int`, `token: str`, `endpoint_path: Path`, `machine: SessionMachine`, `registry: AppRegistry`.
  - `skip_boot=True` moves the machine to `LOGIN` before the client connects.
- Endpoint file JSON: `{"port": int, "token": str, "pid": int}`, mode `0600`.

- [ ] **Step 1: Write the failing protocol tests**

```python
# stitchreaperos/tests/test_session_protocol.py
import unittest
from stitchreaperos.session.protocol import ProtocolError, decode_message, encode_message, validate_hello


class TestProtocol(unittest.TestCase):
    def test_round_trip(self):
        self.assertEqual(decode_message(encode_message({"type": "hello"})), {"type": "hello"})

    def test_bad_json_is_rejected(self):
        with self.assertRaises(ProtocolError):
            decode_message("{")

    def test_wrong_token_is_rejected(self):
        with self.assertRaises(ProtocolError):
            validate_hello({"type": "hello", "protocol": 1, "token": "wrong"}, "right")
```

- [ ] **Step 2: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_protocol -v`
Expected: FAIL because `protocol.py` does not exist.

- [ ] **Step 3: Implement `protocol.py`**

Do not accept a list, string, or `null`. Use `hmac.compare_digest` for the token. The error message must not include the token.

- [ ] **Step 4: Write the failing server test**

```python
# stitchreaperos/tests/test_session_server.py
import json
import socket
import sys
import tempfile
import threading
import unittest
from pathlib import Path

from stitchreaperos.session.protocol import encode_message
from stitchreaperos.session.server import SessionServer


def read_until(sock, predicate):
    buffer = b""
    while True:
        while b"\n" in buffer:
            line, buffer = buffer.split(b"\n", 1)
            if not line:
                continue
            message = json.loads(line)
            if predicate(message):
                return message
        buffer += sock.recv(4096)


class TestServer(unittest.TestCase):
    def test_login_creates_a_terminal_and_logout_removes_it(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        server = SessionServer(Path(tmp.name), terminal_command=[
            sys.executable, "-c",
            "import sys; print('ready', flush=True); print('got:' + sys.stdin.readline().strip(), flush=True)"
        ])
        port = server.start()
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        self.addCleanup(server.stop)
        client = socket.create_connection(("127.0.0.1", port), timeout=2)
        self.addCleanup(client.close)
        client.sendall(encode_message({"type": "hello", "protocol": 1,
                                       "token": server.token, "client": "test"}))
        self.assertEqual(read_until(client, lambda message: message["type"] == "welcome")["type"], "welcome")
        client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        self.assertEqual(read_until(client, lambda message: message.get("phase") == "login")["phase"], "login")
        client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        state = read_until(client, lambda message: message.get("type") == "state" and message.get("phase") == "desktop")
        self.assertEqual(state["windows"][0]["app"], "terminal")
        client.sendall(encode_message({"type": "intent", "name": "logout"}))
        self.assertEqual(read_until(client, lambda message: message.get("type") == "state" and message.get("phase") == "login")["phase"], "login")
        self.assertEqual(server.machine.state.windows[0].app, "terminal")
        self.assertEqual(server.registry.running(), [])
```

Add `test_wrong_token_is_rejected`, `test_endpoint_is_private_and_removed`, and `test_resize_and_reconnect_send_full_frame`. The reconnect test logs in again after `logout` and asserts a frame with `len(dirty) == rows`.

- [ ] **Step 5: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_server -v`
Expected: FAIL because `SessionServer` does not exist.

- [ ] **Step 6: Implement `server.py`**

`start()` must bind before writing the endpoint. Use `secrets.token_urlsafe(32)` when no token is supplied. The server sends `welcome` and then a `state` message after a valid hello. Dispatch these client messages:

```text
intent: boot_complete, login, launch, close, move, logout, shutdown
terminal.input: {"window": id, "data": base64}
terminal.resize: {"window": id, "rows": int, "cols": int}
```

If `skip_boot` is true, call `machine.boot_complete()` in `start()` so the first welcome is `login`. After every state-changing intent, send a `state` message. On `shutdown`, send the state and stop. On client disconnect, call `machine.logout()` if the phase is `DESKTOP`, close the connection, and accept the next client. Pump every terminal app in a loop with a short socket timeout; send only when the app's `pump()` returns true. Keep a per-window previous grid; send a full frame on first frame and after any reconnect. `stop()` calls `machine.shutdown()`, closes the listener/client, joins the serve thread if one exists, and removes the endpoint file. `server.registry` is the live `AppRegistry`.

- [ ] **Step 7: Run protocol and server tests**

Run: `python -m unittest stitchreaperos.tests.test_session_protocol stitchreaperos.tests.test_session_server -v`
Expected: PASS.

- [ ] **Step 8: Commit**

```bash
git add stitchreaperos/session/protocol.py stitchreaperos/session/server.py stitchreaperos/tests/test_session_protocol.py stitchreaperos/tests/test_session_server.py
git commit -m "feat: add loopback session protocol and server"
```

---

### Task 5: Launch Command, Endpoint Environment, and Make Targets

**Files:**
- Create: `stitchreaperos/session/__main__.py`
- Modify: `Makefile:5` (`.PHONY`), `Makefile:10` (help), and append targets
- Modify: `.gitignore`
- Test: `stitchreaperos/tests/test_session_cli.py`

**Interfaces:**
- `find_godot() -> str | None`: first non-empty `GODOT`, then `shutil.which("godot4")`, then `shutil.which("godot")`.
- `godot_command(executable: str, project: Path, scene: str = "res://os/scenes/session.tscn") -> list[str]`.
- `main(argv: list[str] | None = None) -> int`:
  - options `--home`, `--skip-boot`, `--launch-godot`, `--no-godot`, `--godot`, `--scene`;
  - starts the server, writes the endpoint, launches Godot with `STITCHREAPEROS_HOME` and `STITCHREAPEROS_ENDPOINT` in its environment;
  - waits for Godot, stops the server, returns the child exit code;
  - returns `2` with a clear stderr message if no Godot is found and `--no-godot` is absent.
- Make targets:
  - `boot-frames`: `python -m stitchreaperos.boot --out vera_bishop/limbs/godot_project/os/assets/boot --frames 16 --width 1280 --height 720`
  - `session: boot-frames`: `python -m stitchreaperos.session --launch-godot`
- `.gitignore`: ignore `vera_bishop/limbs/godot_project/os/assets/boot/`.

- [ ] **Step 1: Write the failing CLI tests**

```python
# stitchreaperos/tests/test_session_cli.py
import unittest
from pathlib import Path
from stitchreaperos.session.__main__ import godot_command


class TestCli(unittest.TestCase):
    def test_godot_targets_the_os_scene(self):
        command = godot_command("/usr/bin/godot", Path("/repo/game"))
        self.assertEqual(command, [
            "/usr/bin/godot", "--path", "/repo/game",
            "res://os/scenes/session.tscn",
        ])
```

- [ ] **Step 2: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_cli -v`
Expected: FAIL because `__main__.py` does not exist.

- [ ] **Step 3: Implement `__main__.py`**

Resolve the project as `Path(__file__).resolve().parents[2] / "vera_bishop" / "limbs" / "godot_project"`. The endpoint environment variable must point at `server.endpoint_path`; the home variable must point at `store.home`. Use `subprocess.Popen` with `stdin=subprocess.DEVNULL`. On `KeyboardInterrupt`, stop cleanly and return `0`. `--no-godot` serves until interrupted.

- [ ] **Step 4: Update `Makefile` and `.gitignore`**

Add `session` and `boot-frames` to `.PHONY` and `help`. `session` depends on `boot-frames`. Append the two targets. Add the boot asset directory to `.gitignore`.

- [ ] **Step 5: Run the CLI test and help**

Run: `python -m unittest stitchreaperos.tests.test_session_cli -v`
Run: `python -m stitchreaperos.session --help`
Expected: PASS; help lists `--no-godot`, `--godot`, and `--scene`.

- [ ] **Step 6: Commit**

```bash
git add stitchreaperos/session/__main__.py stitchreaperos/tests/test_session_cli.py Makefile .gitignore
git commit -m "feat: launch the session shell and generate boot frames"
```

---

### Task 6: Godot Host and Avatar Stage

**Files:**
- Create: `vera_bishop/limbs/godot_project/os/scenes/avatar_stage.tscn`
- Create: `vera_bishop/limbs/godot_project/os/scripts/avatar_stage.gd`
- Create: `vera_bishop/limbs/godot_project/os/tests/smoke_avatar.gd`
- Read-only: `main.tscn`, `main.gd`, `vera_avatar.gd`, `vera_bridge.gd`

**Interfaces:**
- `avatar_stage.tscn` root: `SubViewportContainer` with a `SubViewport` child named `Viewport`.
- `avatar_stage.gd`: `extends SubViewportContainer`; on ready, instance `res://main.tscn`, set `VeraBridge.auto_connect = false` and `set_process(false)`, hide `HUD`, disable `VeraProbe` processing, and add the body under `Viewport`.
- The body must be exactly one `main.tscn` instance; no `.glb` copy.

- [ ] **Step 1: Write the failing avatar smoke test**

```gdscript
# vera_bishop/limbs/godot_project/os/tests/smoke_avatar.gd
extends SceneTree

func _initialize() -> void:
    var stage := load("res://os/scenes/avatar_stage.tscn").instantiate()
    root.add_child(stage)
    await process_frame
    var viewport := stage.get_node("Viewport")
    assert(viewport.get_child_count() == 1)
    var body := viewport.get_child(0)
    assert(body.name == "Main")
    assert(body.get_node("VeraBridge").auto_connect == false)
    assert(body.get_node("HUD").visible == false)
    print("OS_SMOKE avatar=1 bridge=off body=1")
    quit(0)
```

- [ ] **Step 2: Run it to verify it fails**

Run: `godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_avatar.gd`
Expected: FAIL because `avatar_stage.tscn` does not exist. (If Godot is absent, record that and continue; the Python work is testable here.)

- [ ] **Step 3: Create `avatar_stage.tscn`**

Root `SubViewportContainer`, `stretch = true`, anchors full rect, script attached. Child `SubViewport` named `Viewport`: `size = Vector2i(1280, 720)`, `own_world_3d = true`, `render_target_update_mode = 4`.

- [ ] **Step 4: Implement `avatar_stage.gd`**

Instance `preload("res://main.tscn")`. Before adding it to the viewport, set the bridge's `auto_connect` to `false`, set `bridge.set_process(false)`, set `HUD.visible = false`, and set the probe's process off. Do not edit `main.tscn` or the body scripts.

- [ ] **Step 5: Run the avatar smoke test**

Run: `godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_avatar.gd`
Expected: `OS_SMOKE avatar=1 bridge=off body=1`.

- [ ] **Step 6: Commit**

```bash
git add vera_bishop/limbs/godot_project/os/scenes/avatar_stage.tscn vera_bishop/limbs/godot_project/os/scripts/avatar_stage.gd vera_bishop/limbs/godot_project/os/tests/smoke_avatar.gd
git commit -m "feat: host the existing Vera body as the shell stage"
```

---

### Task 7: Shell Scenes, Boot, Login, Desktop, and Dock

**Files:**
- Modify: `vera_bishop/limbs/godot_project/project.godot`
- Create: `os/scenes/session.tscn`, `os/scenes/boot.tscn`, `os/scenes/login.tscn`, `os/scenes/desktop.tscn`, `os/scenes/dock.tscn`
- Create: `os/scripts/session_client.gd`, `os/scripts/session_shell.gd`, `os/scripts/boot_player.gd`, `os/scripts/login.gd`, `os/scripts/desktop.gd`, `os/scripts/dock.gd`
- Create: `os/tests/smoke_shell.gd`

**Interfaces:**
- `SessionClient`: `signal state_received(state: Dictionary)`, `signal terminal_frame(frame: Dictionary)`, `signal connection_error(message: String)`; `connect_to_session()`, `send_intent(name: String, fields: Dictionary = {})`, `send_input(window: String, data: PackedByteArray)`, `send_resize(window: String, rows: int, cols: int)`.
- `SessionShell`: owns `SessionClient`, `BootLayer`, `LoginLayer`, `DesktopLayer`; sends `boot_complete`, `login`, `launch`, `close`, `logout`, `shutdown`.
- `BootPlayer`: `signal finished`; loads `res://os/assets/boot/manifest.json` and its `boot_%03d.png` files; 12 fps; skip on key/click; emits `finished` once.
- `Login`: `signal continue_pressed`; profile label `default`; button `Continue`.
- `Dock`: `signal terminal_pressed`; `set_running(bool)`; one Terminal item.
- `Desktop`: `apply_state(state)`; creates one `terminal_window.tscn` for the `terminal` window; forwards terminal frames and input.

- [ ] **Step 1: Write the failing shell smoke test**

```gdscript
# vera_bishop/limbs/godot_project/os/tests/smoke_shell.gd
extends SceneTree

func _initialize() -> void:
    var shell := load("res://os/scenes/session.tscn").instantiate()
    shell.get_node("SessionClient").autostart = false
    root.add_child(shell)
    await process_frame
    assert(shell.get_node("BootLayer") != null)
    assert(shell.get_node("LoginLayer") != null)
    assert(shell.get_node("DesktopLayer") != null)
    assert(shell.get_node("DesktopLayer/Dock") != null)
    print("OS_SMOKE shell=1 boot=1 login=1 desktop=1 dock=1")
    quit(0)
```

- [ ] **Step 2: Run it to verify it fails**

Run: `godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_shell.gd`
Expected: FAIL because `session.tscn` does not exist.

- [ ] **Step 3: Update `project.godot`**

Set `config/name="StitchReaperOS"`, a short description, `run/main_scene="res://os/scenes/session.tscn"`, `viewport_width=1280`, `viewport_height=720`, and keep `config/features=PackedStringArray("4.3", "GL Compatibility")` and the GL renderer. `main.tscn` remains runnable directly.

- [ ] **Step 4: Create the shell scenes and client**

`session.tscn`: full-rect `Control`; `AvatarStage`; `Scrim`; `BootLayer`; `LoginLayer`; `DesktopLayer`; `SessionClient` with `autostart=true`. `SessionClient` reads `STITCHREAPEROS_ENDPOINT` (fallback `~/.stitchreaperos/session.endpoint`), reads `{port, token, pid}`, connects to `127.0.0.1`, sends `hello`, and buffers newline JSON. It must emit `connection_error` instead of crashing if the file or server is missing.

`boot.tscn`: `TextureRect` plus `BootPlayer`. If the manifest or first frame is missing, emit `finished` after 0.5s rather than blocking the session.

`login.tscn`: dark card over the stage; profile name `default`; `Continue` emits `continue_pressed`.

`desktop.tscn`: full-rect `Control`; `Dock`; a `WindowLayer`; `apply_state` creates `terminal_window.tscn` for the first terminal window and updates the dock marker.

`dock.tscn`: left vertical bar, one `Terminal` button; emits `terminal_pressed`.

`session_shell.gd`: hide login/desktop while booting; on `finished` send `boot_complete`; on state `login` show login; on `desktop` show desktop and apply state; on `exiting` quit. Wire login Continue, dock Terminal, close, and logout intents.

- [ ] **Step 5: Generate boot frames and run the smoke test**

Run: `make boot-frames`
Run: `godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_shell.gd`
Expected: `OS_SMOKE shell=1 boot=1 login=1 desktop=1 dock=1`.

- [ ] **Step 6: Commit**

```bash
git add vera_bishop/limbs/godot_project/project.godot vera_bishop/limbs/godot_project/os/scenes/session.tscn vera_bishop/limbs/godot_project/os/scenes/boot.tscn vera_bishop/limbs/godot_project/os/scenes/login.tscn vera_bishop/limbs/godot_project/os/scenes/desktop.tscn vera_bishop/limbs/godot_project/os/scenes/dock.tscn vera_bishop/limbs/godot_project/os/scripts/session_client.gd vera_bishop/limbs/godot_project/os/scripts/session_shell.gd vera_bishop/limbs/godot_project/os/scripts/boot_player.gd vera_bishop/limbs/godot_project/os/scripts/login.gd vera_bishop/limbs/godot_project/os/scripts/desktop.gd vera_bishop/limbs/godot_project/os/scripts/dock.gd vera_bishop/limbs/godot_project/os/tests/smoke_shell.gd
git commit -m "feat: add boot login desktop and dock shell"
```

---

### Task 8: Terminal Window, Cell Renderer, and Key Mapping

**Files:**
- Create: `os/scenes/terminal_window.tscn`
- Create: `os/scripts/terminal_window.gd`, `os/scripts/terminal_view.gd`, `os/scripts/window_frame.gd`, `os/scripts/palette.gd`
- Create: `os/tests/smoke_terminal.gd`

**Interfaces:**
- `TerminalView`: `apply_frame(frame: Dictionary) -> void`, `key_to_bytes(event: InputEventKey) -> PackedByteArray`, `paste_bytes(text: String) -> PackedByteArray`, `signal input(bytes: PackedByteArray)`.
- `WindowFrame`: `signal closed`; title bar drag; clamps to the desktop; close control.
- `TerminalWindow`: `window_id: String`; `apply_frame(frame)`; sends input and resize through the shell.
- `palette.gd`: `color_for(value: Variant, fallback: Color) -> Color`; handles `#rrggbb`, `null`, and 0–15 xterm base colors.

- [ ] **Step 1: Write the failing terminal-renderer smoke test**

```gdscript
# vera_bishop/limbs/godot_project/os/tests/smoke_terminal.gd
extends SceneTree

func _initialize() -> void:
    var view := load("res://os/scripts/terminal_view.gd").new()
    root.add_child(view)
    var enter := InputEventKey.new()
    enter.keycode = KEY_ENTER
    assert(view.key_to_bytes(enter) == PackedByteArray([13]))
    var ctrl_c := InputEventKey.new()
    ctrl_c.keycode = KEY_C
    ctrl_c.ctrl_pressed = true
    assert(view.key_to_bytes(ctrl_c) == PackedByteArray([3]))
    var up := InputEventKey.new()
    up.keycode = KEY_UP
    assert(view.key_to_bytes(up) == PackedByteArray([27, 91, 65]))
    assert(view.paste_bytes("a\nb").get_string_from_utf8().find("a b") >= 0)
    view.apply_frame({"rows": 2, "cols": 5, "dirty": [[0, [["hi", [null, null, 0]]]]]})
    print("OS_SMOKE terminal=1 enter=1 ctrl_c=1 up=1")
    quit(0)
```

- [ ] **Step 2: Run it to verify it fails**

Run: `godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_terminal.gd`
Expected: FAIL because `terminal_view.gd` does not exist.

- [ ] **Step 3: Implement `palette.gd` and `terminal_view.gd`**

Use `SystemFont` with `font_names = ["JetBrains Mono", "DejaVu Sans Mono", "Liberation Mono", "monospace"]`. Compute `cell_w` from `font.get_string_size("M")` and `cell_h` from `font.get_height()`. For each dirty row: fill background runs, draw text runs at `row * cell_h`, then draw a cursor rectangle. Keep the frame's row data, not the ANSI stream. `key_to_bytes` maps printable Unicode, Enter→13, Backspace→127, Tab→9, Esc→27, arrows/Home/End/Delete→CSI bytes, and Ctrl-A..Ctrl-Z→1..26. `paste_bytes` normalizes `\r\n`/`\n` to spaces and sends UTF-8; the shell receives one paste, not a command per line. Focus the view when the terminal window is shown.

- [ ] **Step 4: Implement `window_frame.gd` and `terminal_window.gd`**

Title-bar drag changes the frame position and clamps it inside 1280×720. Close emits `closed`; the shell sends the close intent. `TerminalWindow` connects `TerminalView.input` to `SessionClient.send_input`, and `resized` to `send_resize`.

- [ ] **Step 5: Run the terminal smoke test**

Run: `godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_terminal.gd`
Expected: `OS_SMOKE terminal=1 enter=1 ctrl_c=1 up=1`.

- [ ] **Step 6: Commit**

```bash
git add vera_bishop/limbs/godot_project/os/scenes/terminal_window.tscn vera_bishop/limbs/godot_project/os/scripts/terminal_window.gd vera_bishop/limbs/godot_project/os/scripts/terminal_view.gd vera_bishop/limbs/godot_project/os/scripts/window_frame.gd vera_bishop/limbs/godot_project/os/scripts/palette.gd vera_bishop/limbs/godot_project/os/tests/smoke_terminal.gd
git commit -m "feat: render terminal cells and map input in Godot"
```

---

### Task 9: End-to-End Session, Persistence, and Verification

**Files:**
- Create: `stitchreaperos/tests/test_session_integration.py`
- Modify: none production unless a test exposes a defect
- Verify: `Makefile`, `project.godot`, generated boot assets

**Interfaces:**
- Uses `SessionServer`, `encode_message`, `decode_message` from earlier tasks.
- Uses the real `session_command()`; the test must not fake the terminal.

- [ ] **Step 1: Write the failing end-to-end test**

```python
# stitchreaperos/tests/test_session_integration.py
import json
import socket
import tempfile
import threading
import time
import unittest
from pathlib import Path

from stitchreaperos.session.protocol import encode_message
from stitchreaperos.session.server import SessionServer


def read_messages(client, seconds=3.0):
    client.settimeout(0.2)
    messages = []
    buffer = b""
    deadline = time.time() + seconds
    while time.time() < deadline:
        try:
            buffer += client.recv(4096)
        except socket.timeout:
            continue
        while b"\n" in buffer:
            line, buffer = buffer.split(b"\n", 1)
            if line:
                messages.append(json.loads(line))
    return messages


class TestSessionIntegration(unittest.TestCase):
    def test_login_terminal_echo_logout_and_restart(self):
        with tempfile.TemporaryDirectory() as folder:
            home = Path(folder) / "home"
            server = SessionServer(home)
            port = server.start()
            thread = threading.Thread(target=server.serve_forever, daemon=True)
            thread.start()
            self.addCleanup(server.stop)
            client = socket.create_connection(("127.0.0.1", port), timeout=2)
            self.addCleanup(client.close)
            client.sendall(encode_message({"type": "hello", "protocol": 1,
                                           "token": server.token, "client": "test"}))
            client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
            client.sendall(encode_message({"type": "intent", "name": "login"}))
            client.sendall(encode_message({"type": "terminal.input",
                                           "window": "win-1", "data": "ZWNobyBzZXNzaW9uLW9rCg=="}))
            messages = read_messages(client)
            text = "".join(run[0] for message in messages
                           if message.get("type") == "terminal.frame"
                           for row in message.get("dirty", [])
                           for run in row[1])
            self.assertIn("session-ok", text)
            client.sendall(encode_message({"type": "intent", "name": "logout"}))
            messages = read_messages(client)
            self.assertIn("login", [message.get("phase") for message in messages
                                    if message.get("type") == "state"])
            self.assertEqual(server.registry.running(), [])
```

Add `test_restart_restores_window_geometry` using the same `home`, and `test_endpoint_is_removed_after_stop`. Add `test_logout_closes_terminal_child`: the child writes `os.getpid()` to a file; after logout, `os.kill(pid, 0)` raises `ProcessLookupError` (retry for up to 2 seconds).

- [ ] **Step 2: Run it to verify it fails**

Run: `python -m unittest stitchreaperos.tests.test_session_integration -v`
Expected: FAIL if the end-to-end wiring is incomplete; use the failure to fix the owner module, not the test.

- [ ] **Step 3: Fix the wiring, then run the full Python gate**

Run:

```bash
python -m unittest stitchreaperos.tests.test_session_integration -v
python -m unittest discover -s stitchreaperos/tests -t .
python -m unittest discover -s vera_bishop/tests -t .
```

Expected: all pass; the original **391** terminal tests and all **689** Vera tests remain green. The full stitch suite now also includes the new session tests.

- [ ] **Step 4: Run the Godot smoke tests**

Run:

```bash
make boot-frames
godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_avatar.gd
godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_shell.gd
godot --headless --path vera_bishop/limbs/godot_project --script res://os/tests/smoke_terminal.gd
```

Expected: three `OS_SMOKE` lines, each exit `0`.

- [ ] **Step 5: Manual visual pass**

Run: `make session`

Check, in order:
1. Boot frames reach the login card; Vera's room is visible behind it.
2. Continue reaches the desktop; the left dock has Terminal.
3. The terminal opens, `ver` prints, `echo session-ok` prints.
4. Ctrl-C interrupts a sleeping command.
5. Logout returns to login; the terminal process is gone.
6. Relaunch restores the terminal frame position.

This step is **required** on a machine with Godot 4.3. It cannot be claimed from a headless Python run.

- [ ] **Step 6: Commit**

```bash
git add stitchreaperos/tests/test_session_integration.py
git commit -m "test: verify the end-to-end session baseline"
```

---

## Self-Review Notes

- **Spec coverage:** boot/login/desktop/dock/window (Tasks 6–8), real PTY (Task 3), session state/store (Tasks 1–2), loopback protocol (Task 4), launch/packaging (Task 5), 3D body (Task 6), tests/exit criteria (Task 9).
- **Deliberate exclusions:** live Vera motor feed, free window resize, multiple windows, kernel/ISO/installer, Android.
- **Type consistency:** `WindowState.id` is the wire `window`; `TerminalApp.frame()` returns `(frame, snapshot)`; `AppRegistry.running()` is the shutdown assertion; `main.tscn` is never modified.
- **Proportion:** the plan adds focused modules; it does not rewrite the 391-test terminal or the 689-test Vera body.

## Execution Handoff

Plan complete and saved to `docs/superpowers/plans/2026-11-02-stitchreaperos-session-baseline.md`. Please review the plan. Which execution approach would you prefer?

- **Subagent-driven** — a fresh subagent implements each task and a fresh reviewer checks it before the next one starts, then a whole-branch review at the end. Most thorough; costs a fresh context per task and per review.
- **Native** — I implement every task myself in this session, the way this harness runs work, then one fresh reviewer on the most capable model checks the whole branch. Cheapest and fastest; no independent review until the end. Runs well with a mid-tier session model, since the plan carries the design.

For this plan I recommend **subagent-driven**, because the Python server and the Godot shell share a protocol boundary and the avatar seam is the highest-risk part; an independent check after each task is worth the extra cost. Does the plan capture what you want, and which approach should we use?
