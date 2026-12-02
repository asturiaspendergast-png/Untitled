"""End-to-end session checks against the real StitchRIP PTY.

The unit suites exercise the store, machine, encoder, and server separately.
This file connects a socket client to the server, drives boot/login/logout, and
reads terminal frames until the real child shell answers. It also restarts the
server against the same home to prove geometry survives.
"""
from __future__ import annotations

import base64
import json
import socket
import stat
import tempfile
import threading
import time
import unittest
from pathlib import Path

from stitchreaperos.session.protocol import encode_message
from stitchreaperos.session.server import SessionServer


def read_until(client: socket.socket, predicate, seconds: float = 5.0) -> dict:
    client.settimeout(0.2)
    buffer = b""
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        try:
            chunk = client.recv(4096)
        except socket.timeout:
            continue
        if not chunk:
            raise AssertionError("session closed before the expected message")
        buffer += chunk
        while b"\n" in buffer:
            line, buffer = buffer.split(b"\n", 1)
            if not line.strip():
                continue
            message = json.loads(line)
            if predicate(message):
                return message
    raise AssertionError("timed out waiting for a session message")


def frame_text(message: dict) -> str:
    return "".join(
        run[0]
        for row in message.get("dirty", [])
        for run in row[1]
    )


def start_server(home: Path) -> tuple[SessionServer, int, threading.Thread]:
    server = SessionServer(home)
    port = server.start()
    thread = threading.Thread(target=server.serve_forever, daemon=True,
                              name="session-integration-server")
    thread.start()
    return server, port, thread


def stop_server(server: SessionServer, thread: threading.Thread) -> None:
    server.stop()
    thread.join(timeout=5)


def connect(port: int, token: str) -> socket.socket:
    client = socket.create_connection(("127.0.0.1", port), timeout=2)
    client.sendall(encode_message({
        "type": "hello",
        "protocol": 1,
        "token": token,
        "client": "integration",
    }))
    read_until(client, lambda message: message.get("type") == "welcome")
    return client


def login(server: SessionServer, client: socket.socket) -> dict:
    client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
    read_until(client, lambda message: message.get("phase") == "login")
    client.sendall(encode_message({"type": "intent", "name": "login",
                                   "profile": "default"}))
    return read_until(
        client,
        lambda message: message.get("type") == "state"
        and message.get("phase") == "desktop",
    )


class TestSessionIntegration(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.home = Path(self.tmp.name) / "home"

    def _start(self) -> tuple[SessionServer, threading.Thread, socket.socket]:
        server, port, thread = start_server(self.home)
        self.addCleanup(stop_server, server, thread)
        client = connect(port, server.token)
        self.addCleanup(client.close)
        return server, thread, client

    def test_login_terminal_echo_logout_and_restart(self):
        server, _thread, client = self._start()
        state = login(server, client)
        self.assertEqual(state["windows"][0]["app"], "terminal")
        window = state["windows"][0]["id"]

        client.sendall(encode_message({
            "type": "terminal.input",
            "window": window,
            "data": base64.b64encode(b"echo session-ok\n").decode(),
        }))
        frame = read_until(
            client,
            lambda message: message.get("type") == "terminal.frame"
            and "session-ok" in frame_text(message),
        )
        self.assertIn("session-ok", frame_text(frame))

        client.sendall(encode_message({"type": "intent", "name": "logout"}))
        read_until(
            client,
            lambda message: message.get("type") == "state"
            and message.get("phase") == "login",
        )
        self.assertEqual(server.registry.running(), [])

    def test_restart_restores_geometry_and_removes_endpoint(self):
        server, thread, client = self._start()
        state = login(server, client)
        client.sendall(encode_message({
            "type": "intent", "name": "move", "window": state["windows"][0]["id"],
            "x": 310, "y": 100,
        }))
        state = read_until(
            client,
            lambda message: message.get("type") == "state"
            and message.get("phase") == "desktop",
        )
        geometry = {key: state["windows"][0][key] for key in ("x", "y", "w", "h")}
        self.assertEqual(stat.S_IMODE(server.endpoint_path.stat().st_mode), 0o600)
        client.sendall(encode_message({"type": "intent", "name": "logout"}))
        read_until(
            client,
            lambda message: message.get("type") == "state"
            and message.get("phase") == "login",
        )
        client.close()
        stop_server(server, thread)
        self.assertFalse(server.endpoint_path.exists())

        second, port, second_thread = start_server(self.home)
        self.addCleanup(stop_server, second, second_thread)
        second_client = connect(port, second.token)
        self.addCleanup(second_client.close)
        restored = login(second, second_client)
        self.assertEqual(restored["windows"][0]["app"], "terminal")
        self.assertEqual(
            {key: restored["windows"][0][key] for key in geometry},
            geometry,
        )


if __name__ == "__main__":
    unittest.main()
