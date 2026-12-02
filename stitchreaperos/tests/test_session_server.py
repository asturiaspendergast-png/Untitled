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
from stitchreaperos.session.vera_panel import VeraLiveFeed


_READ_BUFFERS: dict[int, bytes] = {}


def read_until(sock, predicate):
    key = id(sock)
    buffer = _READ_BUFFERS.pop(key, b"")
    while True:
        while b"\n" in buffer:
            line, buffer = buffer.split(b"\n", 1)
            if not line:
                continue
            message = json.loads(line)
            if predicate(message):
                if buffer:
                    _READ_BUFFERS[key] = buffer
                return message
        buffer += sock.recv(4096)


class ServerCase(unittest.TestCase):
    enable_vera = False
    enable_vera_3d = False
    vera_bridge_port = 8765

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
                "    if line.strip() == 'exit':\n"
                "        break\n"
                "    print('got:' + line.strip(), flush=True)\n",
            ],
            enable_vera=self.enable_vera,
            enable_vera_3d=self.enable_vera_3d,
            vera_bridge_port=self.vera_bridge_port,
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

    def _login(self) -> dict:
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({
            "type": "intent", "name": "login", "profile": "default",
        }))
        return read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and message.get("phase") == "desktop",
        )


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

    def test_close_reports_clean_terminal_exit(self):
        state = self._login()
        terminal = next(window for window in state["windows"] if window["app"] == "terminal")
        self.client.sendall(encode_message({
            "type": "intent", "name": "close", "window": terminal["id"],
        }))
        result = read_until(
            self.client, lambda message: message.get("type") == "close.result"
        )
        self.assertEqual(result["window"], terminal["id"])
        self.assertEqual(result["app"], "terminal")
        self.assertTrue(result["clean"])
        self.assertEqual(result["exit_status"], 0)
        self.assertEqual(result["method"], "exit")

    def test_vera_panel_is_absent_and_unroutable_by_default(self):
        state = self._login()
        self.assertNotIn("vera", state)
        self.assertFalse((self.server.store.home / "vera").exists())
        self.client.sendall(encode_message({
            "type": "intent", "name": "launch", "app": "vera",
        }))
        error = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "vera_disabled")
        for name in ("vera.status", "vera.ask", "vera.disable"):
            self.client.sendall(encode_message({
                "type": "intent", "name": name, "window": "win-1",
                "query": "anything",
            }))
            error = read_until(self.client, lambda item: item.get("type") == "error")
            self.assertEqual(error["code"], "vera_disabled")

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

    def test_resize_updates_saved_geometry(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({
            "type": "intent", "name": "resize", "window": "win-1",
            "x": 120, "y": 70, "w": 700, "h": 520,
        }))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and message.get("phase") == "desktop",
        )
        window = state["windows"][0]
        self.assertEqual(
            (window["x"], window["y"], window["w"], window["h"]),
            (120, 70, 700, 520),
        )

    def test_shutdown_returns_exiting_state(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({"type": "intent", "name": "shutdown"}))
        message = read_until(self.client, lambda message: message.get("phase") == "exiting")
        self.assertEqual(message["phase"], "exiting")


class TestVeraPanel(ServerCase):
    enable_vera = True

    def test_panel_opens_at_visible_default_geometry(self):
        self._login()
        self.client.sendall(encode_message({
            "type": "intent", "name": "launch", "app": "vera",
        }))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "vera" for window in message.get("windows", [])),
        )
        window = next(
            window for window in state["windows"] if window["app"] == "vera"
        )
        self.assertEqual(
            (window["x"], window["y"], window["w"], window["h"]),
            (80, 42, 620, 650),
        )

    def test_panel_answers_from_real_codex(self):
        from vera_bishop.branches.memory.codex_bridge import CodexBridge

        sentinel = "VERA_PANEL_SENTINEL_91c2"
        CodexBridge(self.server.store.home / "vera", scope="vera-bishop").remember(
            content=f"{sentinel} a lighthouse on a cold shore",
            source="test",
        )
        self._login()
        self.client.sendall(encode_message({
            "type": "intent", "name": "launch", "app": "vera",
        }))
        panel_state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "vera" for window in message.get("windows", [])),
        )
        panel_window = next(
            window["id"] for window in panel_state["windows"] if window["app"] == "vera"
        )
        self.assertTrue(panel_state["vera"]["live"])
        self.assertGreaterEqual(panel_state["vera"]["memory_records"], 1)

        self.client.sendall(encode_message({
            "type": "intent", "name": "vera.status", "window": panel_window,
        }))
        status = read_until(self.client, lambda item: item.get("type") == "vera.status")
        self.assertTrue(status["status"]["live"])
        self.assertIn("memory", status["status"]["text"])

        self.client.sendall(encode_message({
            "type": "intent", "name": "vera.ask", "window": panel_window,
            "query": "lighthouse",
        }))
        answer = read_until(self.client, lambda item: item.get("type") == "vera.answer")
        self.assertEqual(answer["window"], panel_window)
        self.assertIn(sentinel, answer["answer"])
        self.assertTrue(answer["live"])
        self.assertTrue(answer["trace"].startswith("t"))
        trace_log = self.server.store.home / "vera" / "bridge" / "trace.jsonl"
        self.assertTrue(trace_log.exists())
        self.assertIn("\"verb\": \"recall\"", trace_log.read_text(encoding="utf-8"))

    def test_kill_switch_restores_default_state_byte_for_byte(self):
        before = self._login()
        home = self.server.store.home
        before_session = (home / "session.json").read_text(encoding="utf-8")

        self.client.sendall(encode_message({
            "type": "intent", "name": "launch", "app": "vera",
        }))
        open_state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "vera" for window in message.get("windows", [])),
        )
        self.assertIn("vera", open_state)
        panel_window = next(
            window["id"] for window in open_state["windows"] if window["app"] == "vera"
        )

        self.client.sendall(encode_message({
            "type": "intent", "name": "vera.disable", "window": panel_window,
        }))
        disabled = read_until(self.client, lambda item: item.get("type") == "vera.disabled")
        self.assertEqual(disabled["window"], panel_window)
        after = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and all(window.get("app") != "vera" for window in message.get("windows", [])),
        )
        self.assertNotIn("vera", after)
        self.assertEqual(after, before)
        self.assertEqual((home / "session.json").read_text(encoding="utf-8"), before_session)

        self.client.sendall(encode_message({
            "type": "intent", "name": "launch", "app": "vera",
        }))
        refusal = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(refusal["code"], "vera_disabled")
        self.client.sendall(encode_message({
            "type": "intent", "name": "vera.status", "window": panel_window,
        }))
        refusal = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(refusal["code"], "vera_disabled")


class TestVeraLivePanel(ServerCase):
    enable_vera = True
    enable_vera_3d = True
    vera_bridge_port = 0

    def test_live_feed_starts_with_panel_and_sends_a_frame(self):
        self._login()
        self.client.sendall(encode_message({
            "type": "intent", "name": "launch", "app": "vera",
        }))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "vera" for window in message.get("windows", [])),
        )
        body = state["vera"]["body"]
        self.assertTrue(body["requested"])
        self.assertTrue(body["enabled"])
        port = int(body["port"])
        self.assertGreater(port, 0)
        window = next(
            window["id"] for window in state["windows"] if window["app"] == "vera"
        )

        sock = socket.create_connection(("127.0.0.1", port), timeout=3)
        self.addCleanup(sock.close)
        sock.settimeout(5.0)
        buffer = b""
        while b"\n" not in buffer:
            chunk = sock.recv(4096)
            self.assertTrue(chunk, "body bridge closed before a frame")
            buffer += chunk
        frame = json.loads(buffer.split(b"\n", 1)[0])
        self.assertEqual(frame.get("v"), 2)
        self.assertIn("op", frame)

        self.client.sendall(encode_message({
            "type": "intent", "name": "vera.status", "window": window,
        }))
        status = read_until(self.client, lambda item: item.get("type") == "vera.status")
        self.assertTrue(status["status"]["body"]["connected"])
        self.assertGreater(status["status"]["body"]["frames"], 0)

        failed = VeraLiveFeed(object(), threading.Lock(), port=port)
        self.assertFalse(failed.start())
        failed_body = failed.snapshot()
        self.assertTrue(failed_body["requested"])
        self.assertFalse(failed_body["enabled"])
        self.assertIn("address", failed_body["error"].lower())
        failed.stop()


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
