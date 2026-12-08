"""SH-021 to SH-032: the session under load, misuse and restart.

These are the properties a desktop must hold when it is not being demonstrated
politely: bounded memory, named refusals, contained crashes, independent client
frame caches, and a state file that brings the windows back.
"""
from __future__ import annotations

import base64
import json
import socket
import sys
import tempfile
import threading
import time
import unittest
from pathlib import Path

from stitchreaperos.session.apps import AppSpec
from stitchreaperos.session.doctor import diagnose, failed, report_lines
from stitchreaperos.session.protocol import MAX_LINE, encode_message
from stitchreaperos.session.server import SessionServer


class NoopApp:
    """A window with no PTY: enough for lifecycle and soak tests."""

    def __init__(self, window) -> None:
        self.window = window

    def close(self) -> dict[str, object]:
        return {"window": self.window.id, "app": "noop", "exit_status": 0,
                "clean": True, "method": "exit"}


_BUFFERS: dict[int, bytes] = {}


def read_until(sock: socket.socket, predicate, seconds: float = 6.0) -> dict:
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


def no_more(sock: socket.socket, predicate, seconds: float = 0.4) -> bool:
    try:
        read_until(sock, predicate, seconds=seconds)
    except AssertionError:
        return True
    return False


def start_server(home: Path, **kwargs) -> tuple[SessionServer, threading.Thread]:
    server = SessionServer(home, skip_boot=True, **kwargs)
    server.registry.register(AppSpec("noop", "Noop", lambda window: NoopApp(window)))
    server.start()
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()
    return server, thread


def connect(server: SessionServer, name: str = "hardening") -> socket.socket:
    client = socket.create_connection(("127.0.0.1", server.port), timeout=2)
    _BUFFERS.pop(id(client), None)  # a closed socket's id can be reused
    client.sendall(encode_message({
        "type": "hello", "protocol": 1, "token": server.token, "client": name,
    }))
    read_until(client, lambda item: item.get("type") == "welcome")
    return client


def login(server: SessionServer, client: socket.socket) -> dict:
    client.sendall(encode_message({"type": "intent", "name": "login"}))
    return read_until(client, lambda item: item.get("phase") == "desktop")


class HardeningCase(unittest.TestCase):
    server_kwargs: dict = {}

    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.home = Path(self.tmp.name) / "home"
        self.server, self.thread = start_server(self.home, **self.server_kwargs)
        self.addCleanup(self.server.stop)
        self.client = connect(self.server)
        self.addCleanup(self.client.close)

    def send(self, **message) -> None:
        self.client.sendall(encode_message(message))


class TestWindowLimits(HardeningCase):
    server_kwargs = {"max_windows": 3}

    def test_the_limit_is_a_named_refusal_and_the_server_survives(self):
        login(self.server, self.client)
        for _ in range(2):
            self.send(type="intent", name="launch", app="noop")
            read_until(self.client, lambda item: item.get("type") == "state"
                       and len(item.get("windows", [])) >= 2)
        before = len(self.server.machine.state.windows)
        self.send(type="intent", name="launch", app="noop")
        error = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "window_limit")
        self.assertEqual(len(self.server.machine.state.windows), before)
        self.send(type="intent", name="session.capabilities")
        caps = read_until(self.client,
                          lambda item: item.get("type") == "session.capabilities")
        self.assertEqual(caps["limits"]["windows"], 3)


class TestSoak(HardeningCase):
    def test_open_and_close_one_hundred_windows(self):
        login(self.server, self.client)
        for index in range(100):
            self.send(type="intent", name="launch", app="noop")
            state = read_until(
                self.client,
                lambda item: item.get("type") == "state"
                and any(window.get("app") == "noop" for window in item.get("windows", [])),
            )
            window = next(w for w in state["windows"] if w["app"] == "noop")["id"]
            self.send(type="intent", name="close", window=window)
            read_until(self.client, lambda item: item.get("type") == "close.result"
                       and item.get("window") == window)
            if index % 10 == 9:
                self.assertEqual(self.server.registry.running(), ["win-1"])
        self.assertEqual(self.server.registry.running(), ["win-1"])
        self.assertEqual(len(self.server.machine.state.windows), 1)
        self.send(type="intent", name="session.capabilities")
        read_until(self.client, lambda item: item.get("type") == "session.capabilities")


class TestCrashContainment(HardeningCase):
    def test_an_internal_failure_is_reported_and_the_session_continues(self):
        login(self.server, self.client)

        def boom(*args, **kwargs):
            raise RuntimeError("simulated failure")

        self.server.machine.launch = boom
        self.send(type="intent", name="launch", app="noop")
        error = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "server_error")
        del self.server.machine.launch
        self.send(type="intent", name="session.capabilities")
        caps = read_until(self.client,
                          lambda item: item.get("type") == "session.capabilities")
        self.assertEqual(caps["protocol"], 1)


class TestFrameCeiling(HardeningCase):
    server_kwargs = {"max_frame_bytes": 64}

    def test_an_oversized_frame_is_refused_atomically_then_recovers(self):
        login(self.server, self.client)
        error = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "frame_too_large")
        self.assertTrue(no_more(self.client,
                                lambda item: item.get("type") == "terminal.frame"))
        self.server.max_frame_bytes = 1 << 20
        self.send(type="terminal.resize", window="win-1", rows=24, cols=80)
        frame = read_until(self.client, lambda item: item.get("type") == "terminal.frame")
        self.assertEqual((frame["rows"], frame["cols"]), (24, 80))
        self.assertEqual(len(frame["dirty"]), 24)


class TestInputHardening(HardeningCase):
    def test_base64_fuzz_reports_each_invalid_payload_then_accepts_valid_input(self):
        login(self.server, self.client)
        payloads = ["!!!!", "*", "a", "%%%%", "abc", "A" * 5, "===="]
        for payload in payloads:
            with self.subTest(payload=payload):
                self.send(type="terminal.input", window="win-1", data=payload)
                error = read_until(self.client,
                                   lambda item: item.get("type") == "error")
                self.assertEqual(error["code"], "bad_input")
        self.send(type="terminal.input", window="win-1",
                  data=base64.b64encode(b"echo fuzz-ok\n").decode())
        frame = read_until(
            self.client,
            lambda item: item.get("type") == "terminal.frame"
            and "fuzz-ok" in "".join(run[0] for row in item.get("dirty", [])
                                     for run in row[1]),
        )
        self.assertEqual(frame["window"], "win-1")

    def test_input_to_an_unknown_window_is_named(self):
        login(self.server, self.client)
        self.send(type="terminal.input", window="win-missing",
                  data=base64.b64encode(b"x").decode())
        error = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "no_window")


class TestResizeStorm(HardeningCase):
    def test_resize_storm_keeps_the_grid_and_the_protocol_consistent(self):
        login(self.server, self.client)
        sizes = [(1, 1), (10, 20), (60, 200), (30, 100), (24, 80), (48, 160)]
        for index in range(80):
            rows, cols = sizes[index % len(sizes)]
            self.send(type="terminal.resize", window="win-1",
                      rows=rows, cols=cols)
        self.send(type="terminal.resize", window="win-1", rows=0, cols=80)
        error = read_until(self.client, lambda item: item.get("type") == "error")
        self.assertEqual(error["code"], "bad_resize")
        self.send(type="intent", name="session.capabilities")
        read_until(self.client, lambda item: item.get("type") == "session.capabilities")
        app = self.server.registry.get("win-1")
        last = sizes[79 % len(sizes)]
        self.assertEqual((app.terminal.screen.rows, app.terminal.screen.cols), last)


class TestTwoClients(HardeningCase):
    def test_each_client_has_its_own_frame_snapshot(self):
        login(self.server, self.client)
        read_until(self.client, lambda item: item.get("type") == "terminal.frame")
        second = connect(self.server, "second")
        self.addCleanup(second.close)
        read_until(second, lambda item: item.get("type") == "state")
        second.sendall(encode_message({
            "type": "terminal.resize", "window": "win-1", "rows": 20, "cols": 60,
        }))
        frame = read_until(second, lambda item: item.get("type") == "terminal.frame")
        # A fresh client must get a full repaint, not the diff another client
        # already consumed.
        self.assertEqual(len(frame["dirty"]), 20)
        self.assertEqual((frame["rows"], frame["cols"]), (20, 60))

    def test_a_second_client_sees_desktop_changes(self):
        login(self.server, self.client)
        second = connect(self.server, "second")
        self.addCleanup(second.close)
        read_until(second, lambda item: item.get("type") == "state")
        self.send(type="intent", name="launch", app="noop")
        state = read_until(
            second,
            lambda item: item.get("type") == "state"
            and any(window.get("app") == "noop" for window in item.get("windows", [])),
        )
        self.assertGreaterEqual(len(state["windows"]), 2)


class TestEndpointLifecycle(HardeningCase):
    def test_a_second_server_refuses_a_live_home(self):
        # Another process owns the home: a live pid that is not ours. (The
        # harness and the intruder share one process, so a real second pid
        # has to be written by hand.)
        owned = Path(self.tmp.name) / "owned"
        owned.mkdir(mode=0o700)
        (owned / "session.endpoint").write_text(json.dumps({
            "port": 1, "token": "t", "pid": 1,
        }), encoding="utf-8")
        intruder = SessionServer(owned, skip_boot=True)
        with self.assertRaises(RuntimeError) as caught:
            intruder.start()
        self.assertIn("pid 1", str(caught.exception))

    def test_a_dead_owner_does_not_block_a_restart(self):
        endpoint = self.server.endpoint_path
        data = json.loads(endpoint.read_text(encoding="utf-8"))
        data["pid"] = 999_999_999
        endpoint.write_text(json.dumps(data), encoding="utf-8")
        self.server.stop()
        endpoint.write_text(json.dumps(data), encoding="utf-8")
        try:
            replacement = SessionServer(self.home, skip_boot=True)
            replacement.start()
            self.addCleanup(replacement.stop)
        finally:
            if endpoint.exists():
                endpoint.unlink()


class TestDoctor(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.home = Path(self.tmp.name) / "home"

    def test_a_missing_endpoint_names_the_fix(self):
        checks = diagnose(self.home, connect=False)
        self.assertTrue(failed(checks))
        text = "\n".join(report_lines(checks))
        self.assertIn("stitch-session", text)
        self.assertIn("missing", text)

    def test_a_stale_pid_is_named_with_a_fix(self):
        home = Path(self.tmp.name) / "stale"
        home.mkdir(mode=0o700)
        (home / "session.endpoint").write_text(json.dumps({
            "port": 1, "token": "t", "pid": 999_999_999,
        }), encoding="utf-8")
        (home / "session.endpoint").chmod(0o600)
        checks = diagnose(home, connect=False)
        self.assertTrue(failed(checks))
        text = "\n".join(report_lines(checks))
        self.assertIn("not running", text)
        self.assertIn("delete", text)

    def test_a_live_server_passes_every_check(self):
        server, thread = start_server(self.home)
        self.addCleanup(server.stop)
        self.addCleanup(thread.join, 2)
        checks = diagnose(self.home)
        self.assertFalse(failed(checks), "\n".join(report_lines(checks)))
        labels = {check.label for check in checks}
        self.assertIn("socket", labels)


class TestRestartRestoresWindows(unittest.TestCase):
    def test_two_windows_and_their_geometry_survive_a_restart(self):
        with tempfile.TemporaryDirectory() as folder:
            home = Path(folder) / "home"
            first, thread = start_server(home)
            client = connect(first, "first")
            state = login(first, client)
            client.sendall(encode_message({"type": "intent", "name": "launch", "app": "noop"}))
            state = read_until(
                client, lambda item: item.get("type") == "state"
                and any(window.get("app") == "noop" for window in item.get("windows", [])))
            window = next(w for w in state["windows"] if w["app"] == "noop")
            client.sendall(encode_message({
                "type": "intent", "name": "resize", "window": window["id"],
                "x": 300, "y": 120, "w": 640, "h": 420,
            }))
            state = read_until(
                client, lambda item: item.get("type") == "state"
                and any(w["id"] == window["id"] and w["x"] == 300
                        for w in item.get("windows", [])))
            saved = {w["id"]: {k: w[k] for k in ("x", "y", "w", "h")}
                     for w in state["windows"]}
            client.close()
            first.stop()

            second, second_thread = start_server(home)
            try:
                second_client = connect(second, "second")
                restored = login(second, second_client)
                self.assertEqual(len(restored["windows"]), len(saved))
                for item in restored["windows"]:
                    geometry = saved.get(item["id"])
                    self.assertIsNotNone(geometry, item["id"])
                    self.assertEqual({k: item[k] for k in ("x", "y", "w", "h")},
                                     geometry)
                second_client.close()
            finally:
                second.stop()


if __name__ == "__main__":
    unittest.main()
