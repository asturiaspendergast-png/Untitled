"""The loopback session server: one client, intents, and terminal frames."""
from __future__ import annotations

import base64
import binascii
import json
import os
import secrets
import socket
import threading
import time
from pathlib import Path
from typing import Any

from .apps import AppRegistry, AppSpec
from .machine import SessionMachine
from .protocol import (
    PROTOCOL_VERSION,
    ProtocolError,
    decode_message,
    encode_message,
    validate_hello,
)
from .state import Phase
from .qaz_app import QazApp
from .qaz_learner import QazEligibilityError, QazMasteryError
from .qaz_state import QazStateError
from .store import Store
from .terminal_app import TerminalApp
from .vera_panel import VeraPanelApp, VeraPanelError


class SessionServer:
    def __init__(
        self,
        home: Path | None = None,
        *,
        terminal_command: list[str] | None = None,
        token: str | None = None,
        skip_boot: bool = False,
        enable_vera: bool = False,
        enable_vera_3d: bool = False,
        vera_bridge_port: int = 8765,
    ) -> None:
        self.store = Store(home)
        self.store.ensure()
        self.token = token or secrets.token_urlsafe(32)
        self.terminal_command = terminal_command
        self.skip_boot = skip_boot
        self.registry = AppRegistry()
        self.registry.register(AppSpec(
            "terminal",
            "Terminal",
            lambda window: TerminalApp(
                window,
                home=self.store.home,
                command=self.terminal_command,
            ),
        ))
        self.registry.register(AppSpec(
            "qaz",
            "QAZ Academy",
            lambda window: QazApp(window, home=self.store.home),
        ))
        self._vera_3d = bool(enable_vera_3d)
        self._vera_bridge_port = int(vera_bridge_port)
        self._vera_allowed = bool(enable_vera or self._vera_3d)
        if self._vera_allowed:
            self.registry.register(AppSpec(
                "vera",
                "Vera",
                lambda window: VeraPanelApp(
                    window,
                    home=self.store.home / "vera",
                    live_3d=self._vera_3d,
                    live_port=self._vera_bridge_port,
                ),
            ))
        self.machine = SessionMachine(self.store, self.registry)
        self.port = 0
        self._server: socket.socket | None = None
        self._client: socket.socket | None = None
        self._stop = threading.Event()
        self._frames: dict[str, list[list]] = {}

    @property
    def endpoint_path(self) -> Path:
        return self.store.endpoint_path

    def start(self) -> int:
        if self._server is not None:
            return self.port
        server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        server.bind(("127.0.0.1", 0))
        server.listen(1)
        server.settimeout(0.2)
        self._server = server
        self.port = server.getsockname()[1]
        if self.skip_boot and self.machine.state.phase is Phase.BOOTING:
            self.machine.boot_complete()
        self._write_endpoint()
        return self.port

    def _write_endpoint(self) -> None:
        self.store.ensure()
        path = self.endpoint_path
        temp = path.with_name(path.name + ".tmp")
        try:
            temp.write_text(json.dumps({
                "port": self.port,
                "token": self.token,
                "pid": os.getpid(),
            }) + "\n", encoding="utf-8")
            os.replace(temp, path)
            path.chmod(0o600)
        finally:
            if temp.exists():
                try:
                    temp.unlink()
                except OSError:
                    pass

    def serve_forever(self) -> None:
        while not self._stop.is_set():
            server = self._server
            if server is None:
                return
            try:
                conn, _ = server.accept()
            except socket.timeout:
                continue
            except OSError:
                break
            self._client = conn
            conn.settimeout(0.1)
            try:
                self._serve_client(conn)
            finally:
                self._client = None
                try:
                    conn.close()
                except OSError:
                    pass
                if not self._stop.is_set() and self.machine.state.phase is Phase.DESKTOP:
                    try:
                        self.machine.logout()
                    except ValueError:
                        pass
                    self._frames.clear()

    def _serve_client(self, conn: socket.socket) -> None:
        buffer = b""
        deadline = time.monotonic() + 5.0
        hello: dict[str, Any] | None = None
        while not self._stop.is_set() and time.monotonic() < deadline:
            try:
                message, buffer = self._read_message(conn, buffer)
            except socket.timeout:
                continue
            except ProtocolError as exc:
                self._send_error(conn, "bad_message", str(exc))
                return
            if message is None:
                return
            hello = message
            break
        if hello is None:
            return
        try:
            validate_hello(hello, self.token)
        except ProtocolError as exc:
            self._send_error(conn, "bad_hello", str(exc))
            return

        self._send(conn, {
            "type": "welcome",
            "protocol": PROTOCOL_VERSION,
            "phase": self.machine.state.phase.value,
            "profile": self.machine.state.profile,
        })
        self._send_state(conn)
        while not self._stop.is_set():
            try:
                if b"\n" in buffer:
                    line, buffer = buffer.split(b"\n", 1)
                    if not line.strip():
                        continue
                    message = decode_message(line)
                    self._dispatch(conn, message)
                    self._pump(conn)
                    continue
                chunk = conn.recv(4096)
                if not chunk:
                    break
                buffer += chunk
            except socket.timeout:
                self._pump(conn)
            except ProtocolError as exc:
                self._send_error(conn, "bad_message", str(exc))
            except OSError:
                break

    @staticmethod
    def _read_message(conn: socket.socket, buffer: bytes) -> tuple[dict | None, bytes]:
        while b"\n" not in buffer:
            chunk = conn.recv(4096)
            if not chunk:
                return None, buffer
            buffer += chunk
        line, buffer = buffer.split(b"\n", 1)
        if not line.strip():
            return SessionServer._read_message(conn, buffer)
        return decode_message(line), buffer

    def _send(self, conn: socket.socket, message: dict[str, Any]) -> bool:
        try:
            conn.sendall(encode_message(message))
            return True
        except OSError:
            return False

    def _state_payload(self) -> dict[str, Any]:
        payload = self.machine.payload()
        app = self._vera_app()
        if app is not None:
            panel = app.panel.state()
            if panel is not None:
                payload["vera"] = panel
        return payload

    def _send_state(self, conn: socket.socket) -> None:
        self._send(conn, {"type": "state", **self._state_payload()})

    def _send_error(self, conn: socket.socket, code: str, message: str) -> None:
        self._send(conn, {"type": "error", "code": code, "message": message})

    def _dispatch(self, conn: socket.socket, message: dict[str, Any]) -> None:
        kind = message.get("type")
        if kind == "intent":
            self._dispatch_intent(conn, message)
        elif kind == "terminal.input":
            self._dispatch_input(conn, message)
        elif kind == "terminal.resize":
            self._dispatch_resize(conn, message)
        else:
            self._send_error(conn, "bad_type", "unknown message type")

    def _dispatch_intent(self, conn: socket.socket, message: dict[str, Any]) -> None:
        name = str(message.get("name", ""))
        close_result: dict[str, Any] | None = None
        try:
            if name == "boot_complete":
                self.machine.boot_complete()
            elif name == "login":
                self.machine.login(str(message.get("profile", "default")))
                self._frames.clear()
            elif name == "launch":
                app_id = str(message.get("app", ""))
                if app_id == "vera":
                    if not self._vera_allowed:
                        self._send_error(
                            conn,
                            "vera_disabled",
                            "the Vera panel is off; restart the session with --vera",
                        )
                        return
                    if self._vera_app() is not None:
                        self._send_error(
                            conn,
                            "vera_already_open",
                            "the Vera panel is already open",
                        )
                        return
                self.machine.launch(app_id)
            elif name == "close":
                window = str(message.get("window", ""))
                closing_vera = self._is_vera_window(window)
                close_result = self.machine.close(window)
                self._frames.pop(window, None)
                if closing_vera:
                    self._vera_allowed = False
            elif name == "qaz.scope":
                self._dispatch_qaz_scope(conn, str(message.get("window", "")))
                return
            elif name == "qaz.pathway":
                self._dispatch_qaz_pathway(conn, str(message.get("window", "")))
                return
            elif name == "qaz.complete":
                self._dispatch_qaz_pathway(
                    conn,
                    str(message.get("window", "")),
                    complete=True,
                    lesson=str(message.get("lesson", "")),
                )
                return
            elif name == "qaz.mastery":
                self._dispatch_qaz_mastery(conn, str(message.get("window", "")), message)
                return
            elif name == "qaz.eligibility":
                self._dispatch_qaz_eligibility(conn, str(message.get("window", "")), message)
                return
            elif name == "qaz.state":
                self._dispatch_qaz_state(conn, str(message.get("window", "")))
                return
            elif name == "qaz.hint":
                self._dispatch_qaz_hint(conn, str(message.get("window", "")), message)
                return
            elif name.startswith("vera."):
                self._dispatch_vera(conn, name, message)
                return
            elif name == "move":
                try:
                    x = int(message.get("x"))
                    y = int(message.get("y"))
                except (TypeError, ValueError):
                    self._send_error(conn, "bad_intent", "x and y must be integers")
                    return
                self.machine.move(str(message.get("window", "")), x, y)
            elif name == "resize":
                try:
                    x = int(message.get("x"))
                    y = int(message.get("y"))
                    w = int(message.get("w"))
                    h = int(message.get("h"))
                except (TypeError, ValueError):
                    self._send_error(
                        conn, "bad_intent", "x, y, w and h must be integers")
                    return
                self.machine.resize(str(message.get("window", "")), x, y, w, h)
            elif name == "logout":
                self.machine.logout()
                self._frames.clear()
            elif name == "shutdown":
                self.machine.shutdown()
                self._frames.clear()
                self._send_state(conn)
                self._stop.set()
                return
            else:
                self._send_error(conn, "bad_intent", "unknown intent")
                return
        except VeraPanelError as exc:
            self._send_error(conn, exc.code, str(exc))
            return
        except (KeyError, ValueError) as exc:
            self._send_error(conn, "bad_intent", str(exc))
            return
        self._send_state(conn)
        if close_result is not None:
            self._send(conn, {"type": "close.result", **close_result})

    def _terminal(self, window: str) -> TerminalApp | None:
        app = self.registry.get(window)
        return app if isinstance(app, TerminalApp) else None

    def _qaz(self, window: str) -> QazApp | None:
        app = self.registry.get(window)
        return app if isinstance(app, QazApp) else None

    def _vera_app(self) -> VeraPanelApp | None:
        for window in self.machine.state.windows:
            if window.app != "vera":
                continue
            app = self.registry.get(window.id)
            if isinstance(app, VeraPanelApp):
                return app
        return None

    def _is_vera_window(self, window_id: str) -> bool:
        window = self.machine.state.window(window_id)
        return bool(window is not None and window.app == "vera")

    def _dispatch_vera(
        self,
        conn: socket.socket,
        name: str,
        message: dict[str, Any],
    ) -> None:
        if not self._vera_allowed:
            self._send_error(
                conn,
                "vera_disabled",
                "the Vera panel is off; restart the session with --vera",
            )
            return
        app = self._vera_app()
        window = str(message.get("window", ""))
        if app is None or app.window.id != window:
            self._send_error(
                conn,
                "no_vera_window",
                "that window is not the Vera panel",
            )
            return
        if name == "vera.status":
            try:
                status = app.status()
            except VeraPanelError as exc:
                self._send_error(conn, exc.code, str(exc))
                return
            self._send(conn, {
                "type": "vera.status",
                "window": window,
                "status": status,
            })
            return
        if name == "vera.ask":
            try:
                answer = app.ask(str(message.get("query", "")))
            except VeraPanelError as exc:
                self._send_error(conn, exc.code, str(exc))
                return
            self._send(conn, {
                "type": "vera.answer",
                "window": window,
                **answer,
            })
            return
        if name == "vera.disable":
            try:
                self.machine.close(window)
            except (KeyError, ValueError) as exc:
                self._send_error(conn, "bad_intent", str(exc))
                return
            self._vera_allowed = False
            self._frames.pop(window, None)
            self._send(conn, {"type": "vera.disabled", "window": window})
            self._send_state(conn)
            return
        self._send_error(conn, "bad_intent", "unknown intent")

    def _dispatch_qaz_scope(self, conn: socket.socket, window: str) -> None:
        app = self._qaz(window)
        if app is None:
            self._send_error(conn, "no_window", "qaz window is not open")
            return
        try:
            scope = app.scope()
        except (KeyError, ValueError, OSError) as exc:
            self._send_error(conn, "qaz_scope_unavailable", str(exc))
            return
        self._send(conn, {
            "type": "qaz.scope",
            "window": window,
            "scope": scope,
        })

    def _dispatch_qaz_state(self, conn: socket.socket, window: str) -> None:
        app = self._qaz(window)
        if app is None:
            self._send_error(conn, "no_window", "qaz window is not open")
            return
        try:
            state = app.learner_state()
        except (KeyError, ValueError, OSError) as exc:
            self._send_error(conn, "qaz_state_unavailable", str(exc))
            return
        self._send(conn, {
            "type": "qaz.state",
            "window": window,
            "state": state,
        })

    def _dispatch_qaz_hint(
        self,
        conn: socket.socket,
        window: str,
        message: dict[str, Any],
    ) -> None:
        app = self._qaz(window)
        if app is None:
            self._send_error(conn, "no_window", "qaz window is not open")
            return
        try:
            result = app.record_hint_request(
                request_id=str(message.get("request_id", "")),
            )
        except QazStateError as exc:
            try:
                state = app.learner_state()
            except (KeyError, ValueError, OSError) as fallback:
                self._send_error(conn, "qaz_state_unavailable", str(fallback))
                return
            self._send(conn, {
                "type": "qaz.state",
                "window": window,
                "state": state,
                "error": {
                    "code": exc.code,
                    "message": str(exc),
                    "details": exc.details,
                },
            })
            return
        except (KeyError, ValueError, OSError) as exc:
            self._send_error(conn, "qaz_state_unavailable", str(exc))
            return
        event = result["event"]
        self._send(conn, {
            "type": "qaz.state",
            "window": window,
            "state": result["state"],
            "hint_receipt": {
                "request_id": event["id"],
                "at": event["at"],
                "deltas": dict(event["deltas"]),
            },
        })

    def _dispatch_qaz_pathway(
        self,
        conn: socket.socket,
        window: str,
        *,
        complete: bool = False,
        lesson: str = "",
    ) -> None:
        app = self._qaz(window)
        if app is None:
            self._send_error(conn, "no_window", "qaz window is not open")
            return
        try:
            result = app.complete_next(lesson) if complete else app.pathway()
        except QazEligibilityError as exc:
            try:
                result = app.pathway()
            except (KeyError, ValueError, OSError) as fallback:
                self._send_error(conn, "qaz_pathway_unavailable", str(fallback))
                return
            self._send(conn, {
                "type": "qaz.pathway",
                "window": window,
                **result,
                "error": {
                    "code": exc.code,
                    "message": str(exc),
                    "details": exc.details,
                },
            })
            return
        except (KeyError, ValueError, OSError) as exc:
            self._send_error(conn, "qaz_pathway_unavailable", str(exc))
            return
        self._send(conn, {
            "type": "qaz.pathway",
            "window": window,
            **result,
        })

    def _dispatch_qaz_eligibility(
        self,
        conn: socket.socket,
        window: str,
        message: dict[str, Any],
    ) -> None:
        app = self._qaz(window)
        if app is None:
            self._send_error(conn, "no_window", "qaz window is not open")
            return
        try:
            result = app.evaluate_eligibility(
                str(message.get("target", "")),
                learner=message.get("learner", {}),
                graph=message.get("graph", {}),
                planning=message.get("planning", {}),
            )
        except (TypeError, ValueError) as exc:
            self._send_error(conn, "bad_eligibility", str(exc))
            return
        self._send(conn, {
            "type": "qaz.eligibility",
            "window": window,
            "eligibility": result,
        })

    def _dispatch_qaz_mastery(
        self,
        conn: socket.socket,
        window: str,
        message: dict[str, Any],
    ) -> None:
        app = self._qaz(window)
        if app is None:
            self._send_error(conn, "no_window", "qaz window is not open")
            return
        fields = {
            key: message.get(key, "")
            for key in (
                "level",
                "task",
                "product",
                "verification_test",
                "failure_path",
                "defence",
                "limitation",
                "archive",
                "mentor",
                "mentor_decision",
                "mentor_reason",
                "scope",
                "assessed_on",
                "reassess_after",
            )
        }
        fields["verification_passed"] = message.get("verification_passed") is True
        fields["rubric"] = message.get("rubric", {})
        try:
            result = app.record_mastery(str(message.get("lesson", "")), fields)
        except QazMasteryError as exc:
            try:
                result = app.pathway()
            except (KeyError, ValueError, OSError) as fallback:
                self._send_error(conn, "qaz_pathway_unavailable", str(fallback))
                return
            self._send(conn, {
                "type": "qaz.pathway",
                "window": window,
                **result,
                "error": {
                    "code": exc.code,
                    "message": str(exc),
                    "details": exc.details,
                },
            })
            return
        except (KeyError, ValueError, OSError) as exc:
            self._send_error(conn, "qaz_mastery_unavailable", str(exc))
            return
        self._send(conn, {
            "type": "qaz.pathway",
            "window": window,
            **result,
        })

    def _dispatch_input(self, conn: socket.socket, message: dict[str, Any]) -> None:
        app = self._terminal(str(message.get("window", "")))
        if app is None:
            self._send_error(conn, "no_window", "terminal window is not open")
            return
        try:
            data = base64.b64decode(str(message.get("data", "")), validate=True)
        except (ValueError, binascii.Error):
            self._send_error(conn, "bad_input", "invalid base64")
            return
        app.write(data)
        self._pump(conn)

    def _dispatch_resize(self, conn: socket.socket, message: dict[str, Any]) -> None:
        app = self._terminal(str(message.get("window", "")))
        if app is None:
            self._send_error(conn, "no_window", "terminal window is not open")
            return
        try:
            rows = int(message.get("rows", 0))
            cols = int(message.get("cols", 0))
        except (TypeError, ValueError):
            self._send_error(conn, "bad_resize", "rows and cols must be integers")
            return
        if rows < 1 or cols < 1:
            self._send_error(conn, "bad_resize", "rows and cols must be positive")
            return
        app.resize(rows, cols)
        self._pump(conn)

    def _pump(self, conn: socket.socket) -> None:
        for window in list(self.machine.state.windows):
            app = self._terminal(window.id)
            if app is None:
                continue
            app.pump()
            if not app.terminal.dirty:
                continue
            frame, snapshot = app.frame(self._frames.get(window.id))
            if self._send(conn, frame):
                self._frames[window.id] = snapshot
                app.terminal.dirty = False

    def stop(self) -> None:
        self._stop.set()
        client = self._client
        if client is not None:
            try:
                client.close()
            except OSError:
                pass
        server = self._server
        if server is not None:
            try:
                server.close()
            except OSError:
                pass
        self._server = None
        try:
            self.machine.shutdown()
        except Exception:
            pass
        try:
            self.endpoint_path.unlink()
        except OSError:
            pass
