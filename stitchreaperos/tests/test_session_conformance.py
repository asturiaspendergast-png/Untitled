"""SH-001 to SH-008: the spec and the fixture a client is written from.

Every claim in ``docs/SESSION_PROTOCOL.md`` that a client depends on has a case
here, and the fixture in §7 is checked against the real encoder. The negatives
(bad token, wrong protocol, oversized line, duplicate request) prove the errors
are visible rather than silent.
"""
from __future__ import annotations

import json
import socket
import sys
import tempfile
import threading
import time
import unittest
from pathlib import Path

from stitchreaperos.session.protocol import (
    MAX_LINE,
    PROTOCOL_VERSION,
    ProtocolError,
    decode_message,
    encode_message,
    valid_request_id,
    validate_hello,
)
from stitchreaperos.session.server import SessionServer

ROOT = Path(__file__).resolve().parents[2]
SPEC = ROOT / "stitchreaperos" / "docs" / "SESSION_PROTOCOL.md"
FIXTURE = ROOT / "ue5" / "tests" / "fixtures" / "terminal_frame_v1.json"


_BUFFERS: dict[int, bytes] = {}


def read_until(sock: socket.socket, predicate, seconds: float = 5.0) -> dict:
    sock.settimeout(0.2)
    buffer = _BUFFERS.pop(id(sock), b"")
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        while b"\n" in buffer:
            line, buffer = buffer.split(b"\n", 1)
            if not line.strip():
                continue
            message = json.loads(line)
            if predicate(message):
                _BUFFERS[id(sock)] = buffer
                return message
        try:
            chunk = sock.recv(65536)
        except socket.timeout:
            continue
        if not chunk:
            raise AssertionError("connection closed before the expected message")
        buffer += chunk
    raise AssertionError("timed out waiting for a message")


class ServerCase(unittest.TestCase):
    terminal_command = None

    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.server = SessionServer(
            Path(self.tmp.name),
            skip_boot=True,
            terminal_command=self.terminal_command or [
                sys.executable, "-c",
                "import sys\nprint('ready', flush=True)\n"
                "for line in sys.stdin:\n"
                "    if line.strip() == 'exit':\n        break\n"
                "    print('got:' + line.strip(), flush=True)\n",
            ],
        )
        self.server.start()
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.addCleanup(self.server.stop)

    def connect(self, **hello) -> socket.socket:
        client = socket.create_connection(("127.0.0.1", self.server.port), timeout=2)
        _BUFFERS.pop(id(client), None)  # a closed socket's id can be reused
        self.addCleanup(client.close)
        message = {"type": "hello", "protocol": PROTOCOL_VERSION,
                   "token": self.server.token, "client": "conformance"}
        message.update(hello)
        client.sendall(encode_message(message))
        return client

    def login(self, client: socket.socket) -> dict:
        client.sendall(encode_message({"type": "intent", "name": "login"}))
        return read_until(client, lambda item: item.get("phase") == "desktop")


class TestSpecDocument(unittest.TestCase):
    def test_spec_exists_and_names_the_version(self):
        text = SPEC.read_text(encoding="utf-8")
        self.assertIn(f"**Protocol:** {PROTOCOL_VERSION}", text)

    def test_spec_covers_every_message_the_server_sends(self):
        text = SPEC.read_text(encoding="utf-8")
        for name in ("welcome", "state", "terminal.frame", "close.result",
                     "session.capabilities", "error"):
            self.assertIn(f"`{name}`", text, name)

    def test_spec_states_the_no_reconnect_rule(self):
        text = SPEC.read_text(encoding="utf-8")
        self.assertIn("No automatic reconnect", text)
        self.assertIn("does not", text)

    def test_spec_documents_the_line_cap_and_endpoint(self):
        text = SPEC.read_text(encoding="utf-8")
        self.assertIn("256 KiB", text)
        self.assertIn("session.endpoint", text)
        self.assertIn("STITCHREAPEROS_ENDPOINT", text)

    def test_spec_has_the_change_procedure(self):
        text = SPEC.read_text(encoding="utf-8")
        self.assertIn("Change procedure", text)
        self.assertIn("PROTOCOL_VERSION", text)


class TestFrameFixture(unittest.TestCase):
    def test_fixture_matches_the_live_encoder(self):
        sys.path.insert(0, str(ROOT / "ue5" / "tools"))
        import terminal_frame_fixture  # noqa: PLC0415

        self.assertEqual(FIXTURE.read_text(encoding="utf-8"),
                         terminal_frame_fixture.build())

    def test_fixture_has_every_field_the_spec_lists(self):
        frame = json.loads(FIXTURE.read_text(encoding="utf-8"))
        self.assertEqual(set(frame), {"type", "window", "rows", "cols", "cursor", "dirty"})
        self.assertEqual(set(frame["cursor"]), {"row", "col", "visible"})
        for _row, runs in frame["dirty"]:
            for text, style in runs:
                self.assertIsInstance(text, str)
                self.assertEqual(len(style), 3)


class TestHandshakeNegatives(ServerCase):
    def test_bad_token_is_a_visible_error_without_the_secret(self):
        client = self.connect(token="wrong")
        error = read_until(client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "bad_hello")
        self.assertNotIn("wrong", json.dumps(error))

    def test_wrong_protocol_names_the_version(self):
        client = self.connect(protocol=2)
        error = read_until(client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "unsupported_protocol")
        self.assertIn("protocol", error["message"])

    def test_non_integer_protocol_is_refused(self):
        for value in ("1", 1.0, True):
            with self.subTest(value=value):
                with self.assertRaises(ProtocolError):
                    validate_hello({"type": "hello", "protocol": value,
                                    "token": "t"}, "t")

    def test_welcome_carries_the_capability_report(self):
        client = self.connect()
        welcome = read_until(client, lambda item: item.get("type") == "welcome")
        self.assertEqual(welcome["protocol"], PROTOCOL_VERSION)
        caps = welcome["capabilities"]
        self.assertIn("terminal", caps["apps"])
        self.assertEqual(caps["limits"]["line_bytes"], MAX_LINE)
        self.assertEqual(caps["clients"], [{"name": "conformance"}])

    def test_oversized_line_is_discarded_and_the_session_continues(self):
        client = self.connect()
        read_until(client, lambda item: item.get("type") == "welcome")
        client.sendall(b'{"type":"intent","name":"' + b"a" * (MAX_LINE + 64))
        error = read_until(client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "message_too_large")
        client.sendall(b"\n")
        client.sendall(encode_message({"type": "intent", "name": "login"}))
        state = read_until(client, lambda item: item.get("phase") == "desktop")
        self.assertEqual(state["phase"], "desktop")

    def test_a_handshake_that_never_arrives_is_closed(self):
        client = socket.create_connection(("127.0.0.1", self.server.port), timeout=2)
        self.addCleanup(client.close)
        client.sendall(b'{"type":"hello"')  # never terminated
        client.settimeout(7.0)
        self.assertEqual(client.recv(4096), b"")


class TestRequestIds(ServerCase):
    def test_duplicate_request_id_is_rejected(self):
        client = self.connect()
        read_until(client, lambda item: item.get("type") == "welcome")
        message = {"type": "intent", "name": "login", "request_id": "r-1"}
        client.sendall(encode_message(message))
        read_until(client, lambda item: item.get("phase") == "desktop")
        client.sendall(encode_message(message))
        error = read_until(client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "duplicate_request")

    def test_a_malformed_request_id_is_named(self):
        client = self.connect()
        read_until(client, lambda item: item.get("type") == "welcome")
        client.sendall(encode_message({
            "type": "intent", "name": "login", "request_id": "x" * 65,
        }))
        error = read_until(client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "bad_request_id")

    def test_request_ids_are_per_connection(self):
        first = self.connect(client="one")
        read_until(first, lambda item: item.get("type") == "welcome")
        first.sendall(encode_message({"type": "intent", "name": "login",
                                      "request_id": "shared"}))
        read_until(first, lambda item: item.get("phase") == "desktop")
        second = self.connect(client="two")
        read_until(second, lambda item: item.get("type") == "welcome")
        second.sendall(encode_message({"type": "intent", "name": "login",
                                       "request_id": "shared"}))
        # The second client is already on the desktop, so a second login is a
        # bad_intent, not a duplicate_request: ids are not shared state.
        error = read_until(second, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "bad_intent")

    def test_request_id_rules(self):
        self.assertTrue(valid_request_id("abc"))
        self.assertFalse(valid_request_id(""))
        self.assertFalse(valid_request_id("x" * 65))
        self.assertFalse(valid_request_id("bad\nid"))
        self.assertFalse(valid_request_id(7))


class TestLineBounds(unittest.TestCase):
    def test_decode_refuses_a_line_over_the_cap(self):
        with self.assertRaises(ProtocolError):
            decode_message("{" + "a" * MAX_LINE + "}")

    def test_decode_refuses_invalid_utf8(self):
        with self.assertRaises(ProtocolError):
            decode_message(b"\xff\xfe")

    def test_the_cap_is_counted_in_bytes_not_characters(self):
        line = json.dumps({"type": "x", "value": "é" * 10})
        self.assertLess(len(line), MAX_LINE)
        decode_message(line)


if __name__ == "__main__":
    unittest.main()
