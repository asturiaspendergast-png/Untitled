"""QAZ learner evidence survives a real session-server process restart."""
from __future__ import annotations

import json
import socket
import subprocess
import sys
import tempfile
import time
import unittest
from pathlib import Path

from stitchreaperos.session.protocol import encode_message

ROOT = Path(__file__).resolve().parents[2]
MASTERY_EVIDENCE = {
    "level": "M4",
    "task": "Build and test a two-player score keeper.",
    "product": "archive/programming/LANG-L0-01-01/scorekeeper.py",
    "verification_test": "python test_scorekeeper.py; all eight cases pass",
    "verification_passed": True,
    "failure_path": "The zero-input case reports a diagnostic instead of crashing.",
    "defence": (
        "The score is kept by a pure reducer. "
        "A tie is represented explicitly, not as a missing score. "
        "The limitation is that undo history is not persisted."
    ),
    "limitation": "Undo history is not persisted between runs.",
    "archive": "archive/programming/LANG-L0-01-01/manifest.txt",
    "mentor": "Vera Bishop",
    "mentor_decision": "advance",
    "mentor_reason": "The failure path, revision and transfer sample were inspected.",
    "rubric": {
        "correctness": 3,
        "reasoning": 3,
        "evidence": 3,
        "transfer": 2,
    },
    "assessed_on": "2026-11-04",
}


def read_until(client: socket.socket, predicate, seconds: float = 8.0) -> dict:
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


def wait_for_endpoint(home: Path, process: subprocess.Popen, seconds: float = 8.0) -> dict:
    endpoint = home / "session.endpoint"
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        if process.poll() is not None:
            _, stderr = process.communicate()
            raise AssertionError(f"session server exited early: {stderr}")
        if endpoint.exists():
            try:
                value = json.loads(endpoint.read_text(encoding="utf-8"))
            except (OSError, json.JSONDecodeError):
                time.sleep(0.02)
                continue
            if isinstance(value, dict) and value.get("port") and value.get("token"):
                return value
        time.sleep(0.02)
    raise AssertionError("session server did not write its endpoint")


class TestQazProcessRestart(unittest.TestCase):
    def test_completion_and_mastery_survive_process_restart(self):
        with tempfile.TemporaryDirectory() as folder:
            home = Path(folder)
            first = first_client = None
            second = second_client = None
            try:
                first, first_client, window = self._start(home)
                scope = self._intent(
                    first_client, "qaz.scope", "qaz.scope", window=window
                )
                self.assertEqual(scope["scope"]["design_records"]["learner_results"], 0)
                self.assertNotIn("completed", scope["scope"])

                pathway = self._intent(
                    first_client, "qaz.pathway", "qaz.pathway", window=window
                )
                self.assertEqual(pathway["learner"]["completed_count"], 0)
                self.assertIsNone(pathway["learner"]["last_completed_lesson"])
                self.assertNotIn("completed", pathway["learner"])
                self.assertNotIn("latest", pathway["mastery"])
                lesson = pathway["next"]["id"]
                next_lesson = "LANG-L0-01-02"

                completed = self._intent(
                    first_client,
                    "qaz.complete",
                    "qaz.pathway",
                    window=window,
                    lesson=lesson,
                )
                self.assertEqual(completed["completion_receipt"]["lesson"], lesson)
                self.assertEqual(completed["learner"]["completed_count"], 1)
                self.assertEqual(completed["learner"]["last_completed_lesson"], lesson)
                self.assertNotIn("completed", completed["learner"])
                self.assertNotIn("event", completed)
                self.assertEqual(completed["mastery"]["record_count"], 0)
                self.assertEqual(completed["next"]["id"], next_lesson)

                mastered = self._intent(
                    first_client,
                    "qaz.mastery",
                    "qaz.pathway",
                    window=window,
                    lesson=lesson,
                    **MASTERY_EVIDENCE,
                )
                self.assertEqual(mastered["mastery_receipt"]["claim"], "mastery")
                self.assertEqual(mastered["mastery_receipt"]["lesson"], lesson)
                self.assertEqual(mastered["mastery_receipt"]["level"], "M4")
                self.assertEqual(mastered["mastery"]["record_count"], 1)
                self.assertEqual(mastered["mastery"]["latest_level"], "M4")
                self.assertEqual(mastered["mastery"]["latest_lesson"], lesson)
                self.assertNotIn("latest", mastered["mastery"])
                self.assertNotIn("mastery_event", mastered)

                self._shutdown(first, first_client)
                first = first_client = None

                learner_events = self._events(home / "qaz" / "learner-events.jsonl")
                mastery_events = self._events(home / "qaz" / "mastery-events.jsonl")
                self.assertEqual([event["lesson"] for event in learner_events], [lesson])
                self.assertEqual([event["lesson"] for event in mastery_events], [lesson])
                self.assertEqual(mastery_events[0]["level"], "M4")

                second, second_client, restored_window = self._start(home)
                restored_scope = self._intent(
                    second_client,
                    "qaz.scope",
                    "qaz.scope",
                    window=restored_window,
                )
                self.assertEqual(
                    restored_scope["scope"]["design_records"]["assessments"]["records"],
                    8,
                )
                self.assertEqual(
                    restored_scope["scope"]["design_records"]["learner_results"], 0
                )
                self.assertNotIn("completed", restored_scope["scope"])

                restored = self._intent(
                    second_client,
                    "qaz.pathway",
                    "qaz.pathway",
                    window=restored_window,
                )
                self.assertEqual(restored["learner"]["completed_count"], 1)
                self.assertEqual(restored["learner"]["last_completed_lesson"], lesson)
                self.assertEqual(restored["learner"]["events"], 1)
                self.assertNotIn("completed", restored["learner"])
                self.assertEqual(restored["mastery"]["record_count"], 1)
                self.assertEqual(restored["mastery"]["latest_level"], "M4")
                self.assertEqual(restored["mastery"]["latest_lesson"], lesson)
                self.assertNotIn("latest", restored["mastery"])
                self.assertEqual(restored["next"]["id"], next_lesson)
                self.assertTrue(restored["next"]["eligibility"]["eligible"])
                self.assertEqual(restored["next"]["eligibility"]["matrix_version"], 1)

                self._shutdown(second, second_client)
                second = second_client = None
            finally:
                for process, client in ((second, second_client), (first, first_client)):
                    if client is not None:
                        try:
                            client.close()
                        except OSError:
                            pass
                    if process is not None:
                        self._stop_process(process)

    def test_two_learner_homes_do_not_share_state(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            alice_home = root / "alice"
            bob_home = root / "bob"
            alice = alice_client = bob = bob_client = None
            try:
                alice, alice_client, alice_window = self._start(alice_home)
                bob, bob_client, bob_window = self._start(bob_home)
                alice_before = self._intent(
                    alice_client, "qaz.pathway", "qaz.pathway", window=alice_window
                )
                bob_before = self._intent(
                    bob_client, "qaz.pathway", "qaz.pathway", window=bob_window
                )
                self.assertEqual(alice_before["learner"]["completed_count"], 0)
                self.assertEqual(bob_before["learner"]["completed_count"], 0)
                lesson = alice_before["next"]["id"]
                self.assertEqual(bob_before["next"]["id"], lesson)

                completed = self._intent(
                    alice_client,
                    "qaz.complete",
                    "qaz.pathway",
                    window=alice_window,
                    lesson=lesson,
                )
                self.assertEqual(completed["learner"]["completed_count"], 1)
                mastered = self._intent(
                    alice_client,
                    "qaz.mastery",
                    "qaz.pathway",
                    window=alice_window,
                    lesson=lesson,
                    **MASTERY_EVIDENCE,
                )
                self.assertEqual(mastered["mastery"]["record_count"], 1)
                self.assertEqual(mastered["mastery"]["latest_level"], "M4")

                self._shutdown(alice, alice_client)
                alice = alice_client = None
                self._shutdown(bob, bob_client)
                bob = bob_client = None
                self.assertFalse((bob_home / "qaz" / "learner-events.jsonl").exists())
                self.assertFalse((bob_home / "qaz" / "mastery-events.jsonl").exists())

                alice, alice_client, alice_window = self._start(alice_home)
                bob, bob_client, bob_window = self._start(bob_home)
                alice_restored = self._intent(
                    alice_client, "qaz.pathway", "qaz.pathway", window=alice_window
                )
                bob_restored = self._intent(
                    bob_client, "qaz.pathway", "qaz.pathway", window=bob_window
                )
                self.assertEqual(alice_restored["learner"]["completed_count"], 1)
                self.assertEqual(alice_restored["learner"]["last_completed_lesson"], lesson)
                self.assertEqual(alice_restored["mastery"]["record_count"], 1)
                self.assertEqual(alice_restored["mastery"]["latest_level"], "M4")
                self.assertEqual(bob_restored["learner"]["completed_count"], 0)
                self.assertIsNone(bob_restored["learner"]["last_completed_lesson"])
                self.assertEqual(bob_restored["mastery"]["record_count"], 0)
                self.assertEqual(bob_restored["mastery"]["latest_level"], "")
                self.assertEqual(bob_restored["next"]["id"], lesson)
                self.assertNotIn("completed", bob_restored["learner"])
                self.assertNotIn("latest", bob_restored["mastery"])

                self._shutdown(alice, alice_client)
                alice = alice_client = None
                self._shutdown(bob, bob_client)
                bob = bob_client = None
            finally:
                for process, client in (
                    (bob, bob_client),
                    (alice, alice_client),
                ):
                    if client is not None:
                        try:
                            client.close()
                        except OSError:
                            pass
                    if process is not None:
                        self._stop_process(process)

    def _start(self, home: Path):
        process = subprocess.Popen(
            [
                sys.executable,
                "-m",
                "stitchreaperos.session",
                "--no-godot",
                "--home",
                str(home),
            ],
            cwd=ROOT,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.PIPE,
            text=True,
        )
        try:
            endpoint = wait_for_endpoint(home, process)
            client = socket.create_connection(
                ("127.0.0.1", int(endpoint["port"])), timeout=2
            )
            client.sendall(
                encode_message(
                    {
                        "type": "hello",
                        "protocol": 1,
                        "token": endpoint["token"],
                        "client": "restart-test",
                    }
                )
            )
            read_until(client, lambda message: message.get("type") == "welcome")
            client.sendall(
                encode_message({"type": "intent", "name": "boot_complete"})
            )
            read_until(client, lambda message: message.get("phase") == "login")
            client.sendall(
                encode_message(
                    {"type": "intent", "name": "login", "profile": "default"}
                )
            )
            state = read_until(
                client,
                lambda message: message.get("type") == "state"
                and message.get("phase") == "desktop",
            )
            window = self._qaz_window(state)
            if window is None:
                client.sendall(
                    encode_message({"type": "intent", "name": "launch", "app": "qaz"})
                )
                state = read_until(
                    client,
                    lambda message: message.get("type") == "state"
                    and any(
                        item.get("app") == "qaz"
                        for item in message.get("windows", [])
                    ),
                )
                window = self._qaz_window(state)
            if window is None:
                raise AssertionError("QAZ window was not created")
            return process, client, window
        except Exception:
            self._stop_process(process)
            raise

    @staticmethod
    def _qaz_window(state: dict) -> str | None:
        for window in state.get("windows", []):
            if window.get("app") == "qaz":
                return str(window["id"])
        return None

    @staticmethod
    def _intent(client: socket.socket, name: str, response_type: str, **fields) -> dict:
        client.sendall(
            encode_message({"type": "intent", "name": name, **fields})
        )
        return read_until(
            client, lambda message: message.get("type") == response_type
        )

    @staticmethod
    def _events(path: Path) -> list[dict]:
        return [
            json.loads(line)
            for line in path.read_text(encoding="utf-8").splitlines()
            if line.strip()
        ]

    @classmethod
    def _shutdown(cls, process: subprocess.Popen, client: socket.socket) -> None:
        try:
            client.sendall(
                encode_message({"type": "intent", "name": "shutdown"})
            )
            read_until(client, lambda message: message.get("phase") == "exiting")
        except OSError:
            pass
        finally:
            client.close()
        try:
            process.wait(timeout=8)
        except subprocess.TimeoutExpired:
            cls._stop_process(process)
            raise AssertionError("session server did not shut down")
        _, stderr = process.communicate()
        if process.returncode != 0:
            raise AssertionError(f"session server exited with {process.returncode}: {stderr}")

    @staticmethod
    def _stop_process(process: subprocess.Popen) -> None:
        if process.poll() is None:
            process.terminate()
            try:
                process.wait(timeout=5)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=5)
        process.communicate()


if __name__ == "__main__":
    unittest.main()
