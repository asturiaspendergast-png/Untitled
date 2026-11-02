"""Tests for the single-client session server."""
from __future__ import annotations

import json
import socket
import stat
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


class ServerCase(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.server = SessionServer(
            Path(self.tmp.name),
            terminal_command=[
                sys.executable, "-c",
                "import sys\n"
                "print('ready', flush=True)\n"
                "for line in sys.stdin:\n"
                "    print('got:' + line.strip(), flush=True)\n",
            ],
        )
        self.server.start()
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()
        self.addCleanup(self.server.stop)
        self.client = socket.create_connection(
            ("127.0.0.1", self.server.port), timeout=2)
        self.addCleanup(self.client.close)
        self.client.sendall(encode_message({
            "type": "hello", "protocol": 1, "token": self.server.token, "client": "test",
        }))
        read_until(self.client, lambda message: message["type"] == "welcome")


class TestServer(ServerCase):
    def test_login_creates_terminal_and_logout_closes_it(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state" and message.get("phase") == "desktop",
        )
        self.assertEqual(state["windows"][0]["app"], "terminal")
        read_until(self.client, lambda message: message.get("type") == "terminal.frame")
        self.assertEqual(self.server.registry.running(), ["win-1"])
        self.client.sendall(encode_message({"type": "intent", "name": "logout"}))
        read_until(
            self.client,
            lambda message: message.get("type") == "state" and message.get("phase") == "login",
        )
        self.assertEqual(self.server.machine.state.windows[0].app, "terminal")
        self.assertEqual(self.server.registry.running(), [])

    def test_terminal_input_reaches_the_frame(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        read_until(self.client, lambda message: message.get("type") == "state")
        self.client.sendall(encode_message({
            "type": "terminal.input", "window": "win-1",
            "data": "ZWNobyBzZXNzaW9uLW9rCg==",
        }))
        frame = read_until(
            self.client,
            lambda message: message.get("type") == "terminal.frame"
            and "session-ok" in "".join(
                run[0] for row in message.get("dirty", []) for run in row[1]),
        )
        self.assertEqual(frame["window"], "win-1")

    def test_move_updates_saved_geometry(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({
            "type": "intent", "name": "move", "window": "win-1",
            "x": 310, "y": 100,
        }))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and message.get("phase") == "desktop",
        )
        window = state["windows"][0]
        self.assertEqual((window["x"], window["y"]), (310, 100))

    def test_shutdown_returns_exiting_state(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({"type": "intent", "name": "shutdown"}))
        message = read_until(self.client, lambda message: message.get("phase") == "exiting")
        self.assertEqual(message["phase"], "exiting")


class TestServerSecurity(unittest.TestCase):
    def test_wrong_token_is_rejected(self):
        with tempfile.TemporaryDirectory() as folder:
            server = SessionServer(Path(folder))
            server.start()
            try:
                thread = threading.Thread(target=server.serve_forever, daemon=True)
                thread.start()
                client = socket.create_connection(("127.0.0.1", server.port), timeout=2)
                try:
                    client.sendall(encode_message({
                        "type": "hello", "protocol": 1, "token": "wrong",
                    }))
                    message = read_until(client, lambda message: message.get("type") == "error")
                    self.assertEqual(message["code"], "bad_hello")
                finally:
                    client.close()
            finally:
                server.stop()

    def test_endpoint_is_private_and_removed(self):
        with tempfile.TemporaryDirectory() as folder:
            server = SessionServer(Path(folder))
            server.start()
            endpoint = server.endpoint_path
            self.assertEqual(stat.S_IMODE(endpoint.stat().st_mode), 0o600)
            self.assertEqual(json.loads(endpoint.read_text())["port"], server.port)
            server.stop()
            self.assertFalse(endpoint.exists())

    def test_skip_boot_starts_at_login(self):
        with tempfile.TemporaryDirectory() as folder:
            server = SessionServer(Path(folder), skip_boot=True)
            server.start()
            try:
                thread = threading.Thread(target=server.serve_forever, daemon=True)
                thread.start()
                client = socket.create_connection(("127.0.0.1", server.port), timeout=2)
                try:
                    client.sendall(encode_message({
                        "type": "hello", "protocol": 1, "token": server.token,
                    }))
                    welcome = read_until(client, lambda message: message.get("type") == "welcome")
                    self.assertEqual(welcome["phase"], "login")
                finally:
                    client.close()
            finally:
                server.stop()


if __name__ == "__main__":
    unittest.main()
