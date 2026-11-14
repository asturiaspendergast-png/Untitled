"""The twelve T01-T12 cases through the real session server transport."""
from __future__ import annotations

import json
import socket
import sys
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


class TestQazEligibilityCases(unittest.TestCase):
    """Each case reaches the qaz.eligibility intent through SessionServer."""

    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.server = SessionServer(
            Path(self.tmp.name) / "home",
            terminal_command=[sys.executable, "-c", "import time; time.sleep(30)"],
        )
        self.server.start()
        self.thread = threading.Thread(
            target=self.server.serve_forever,
            daemon=True,
            name="qaz-eligibility-test-server",
        )
        self.thread.start()
        self.addCleanup(self._stop_server)
        self.client = socket.create_connection(
            ("127.0.0.1", self.server.port),
            timeout=2,
        )
        self.addCleanup(self.client.close)
        self.window = self._login_and_launch_qaz()

    def _stop_server(self):
        self.server.stop()
        self.thread.join(timeout=5)

    def _login_and_launch_qaz(self) -> str:
        self.client.sendall(encode_message({
            "type": "hello",
            "protocol": 1,
            "token": self.server.token,
            "client": "eligibility-test",
        }))
        read_until(self.client, lambda message: message.get("type") == "welcome")
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({
            "type": "intent",
            "name": "login",
            "profile": "default",
        }))
        read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and message.get("phase") == "desktop",
        )
        self.client.sendall(encode_message({
            "type": "intent",
            "name": "launch",
            "app": "qaz",
        }))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "qaz" for window in message.get("windows", [])),
        )
        return next(
            window["id"]
            for window in state["windows"]
            if window["app"] == "qaz"
        )

    def evaluate(self, target, *, learner=None, graph=None, planning=None):
        self.client.sendall(encode_message({
            "type": "intent",
            "name": "qaz.eligibility",
            "window": self.window,
            "target": target,
            "learner": learner or {},
            "graph": graph or {},
            "planning": planning or {},
        }))
        message = read_until(
            self.client,
            lambda item: item.get("type") == "qaz.eligibility",
        )
        self.assertEqual(message["window"], self.window)
        return message["eligibility"]

    def test_t01_all_hard_dependencies_demonstrated_is_eligible(self):
        result = self.evaluate(
            "QAZ-011",
            learner={"demonstrated": ["QAZ-009"]},
            graph={
                "nodes": ["QAZ-009", "QAZ-011"],
                "edges": [{"from": "QAZ-009", "to": "QAZ-011", "strength": "hard"}],
            },
        )
        self.assertEqual(result["decision"], "ELIGIBLE")
        self.assertTrue(result["admitted"])
        self.assertEqual(result["reasons"], [])
        self.assertEqual(result["blocking_dependencies"], [])

    def test_t02_one_missing_hard_dependency_is_blocked(self):
        result = self.evaluate(
            "QAZ-011",
            learner={"demonstrated": []},
            graph={
                "nodes": ["QAZ-009", "QAZ-011"],
                "edges": [{"from": "QAZ-009", "to": "QAZ-011", "strength": "hard"}],
            },
        )
        self.assertEqual(result["decision"], "BLOCKED")
        self.assertFalse(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "hard_dependency_missing")
        self.assertEqual(result["reasons"][0]["missing"], ["QAZ-009"])
        self.assertEqual(result["blocking_dependencies"][0]["from"], "QAZ-009")

    def test_t03_missing_soft_dependency_is_conditionally_eligible(self):
        result = self.evaluate(
            "QAZ-011",
            learner={"demonstrated": ["QAZ-009"]},
            graph={
                "nodes": ["QAZ-009", "QAZ-010", "QAZ-011"],
                "edges": [
                    {"from": "QAZ-009", "to": "QAZ-011", "strength": "hard"},
                    {"from": "QAZ-010", "to": "QAZ-011", "strength": "soft"},
                ],
            },
        )
        self.assertEqual(result["decision"], "CONDITIONAL")
        self.assertTrue(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "soft_dependency_missing")
        self.assertEqual(result["reasons"][0]["dependencies"], ["QAZ-010"])
        self.assertEqual(result["advisory_dependencies"][0]["from"], "QAZ-010")

    def test_t04_uncertain_dependency_stays_uncertain(self):
        result = self.evaluate(
            "QAZ-011",
            graph={
                "nodes": ["QAZ-009", "QAZ-011"],
                "edges": [{
                    "from": "QAZ-009",
                    "to": "QAZ-011",
                    "strength": "uncertain",
                    "evidence_status": "uncertain",
                }],
            },
        )
        self.assertEqual(result["decision"], "UNCERTAIN")
        self.assertFalse(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "uncertain_dependency")
        self.assertEqual(result["uncertain_dependencies"][0]["from"], "QAZ-009")

    def test_t05_unsupported_or_rejected_dependency_is_ignored(self):
        result = self.evaluate(
            "QAZ-011",
            graph={
                "nodes": ["QAZ-009", "QAZ-011"],
                "edges": [{
                    "from": "QAZ-009",
                    "to": "QAZ-011",
                    "strength": "hard",
                    "evidence_status": "rejected",
                }],
            },
        )
        self.assertEqual(result["decision"], "ELIGIBLE")
        self.assertTrue(result["admitted"])
        self.assertEqual(result["blocking_dependencies"], [])
        self.assertEqual(result["ignored_dependencies"][0]["from"], "QAZ-009")
        self.assertEqual(result["reasons"][0]["code"], "unsupported_dependency_ignored")

    def test_t06_mastered_target_with_failed_retention_is_retained(self):
        result = self.evaluate(
            "QAZ-014",
            learner={"mastered": ["QAZ-014"], "retention_failed": True},
            graph={"nodes": ["QAZ-014"], "edges": []},
        )
        self.assertEqual(result["decision"], "RETAIN")
        self.assertFalse(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "retention_required")
        self.assertEqual(result["next_action"], "schedule retention practice before new learning")

    def test_t07_application_without_transfer_requires_transfer(self):
        result = self.evaluate(
            "QAZ-011",
            learner={"application_demonstrated": True, "transfer_demonstrated": False},
            graph={"nodes": ["QAZ-011"], "edges": []},
        )
        self.assertEqual(result["decision"], "TRANSFER")
        self.assertFalse(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "transfer_required")
        self.assertEqual(result["next_action"], "collect transfer evidence in a changed context")

    def test_t08_workload_over_capacity_requires_replan(self):
        result = self.evaluate(
            "QAZ-005",
            graph={"nodes": ["QAZ-005"], "edges": []},
            planning={"projected_load": 12, "capacity": 10},
        )
        self.assertEqual(result["decision"], "REPLAN")
        self.assertFalse(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "workload_exceeds_capacity")
        self.assertEqual(result["reasons"][0]["projected_load"], 12.0)
        self.assertEqual(result["reasons"][0]["capacity"], 10.0)

    def test_t09_equivalent_validated_evidence_satisfies_hard_dependency(self):
        result = self.evaluate(
            "QAZ-011",
            learner={"equivalents": {"QAZ-009": ["QAZ-009-EQ"]}},
            graph={
                "nodes": ["QAZ-009", "QAZ-011"],
                "edges": [{"from": "QAZ-009", "to": "QAZ-011", "strength": "hard"}],
            },
        )
        self.assertEqual(result["decision"], "ELIGIBLE")
        self.assertTrue(result["admitted"])
        self.assertEqual(result["equivalents_used"], {"QAZ-009": ["QAZ-009-EQ"]})
        self.assertEqual(result["reasons"][0]["code"], "equivalent_evidence")

    def test_t10_hard_prerequisite_cycle_is_an_integrity_failure(self):
        result = self.evaluate(
            "QAZ-010",
            graph={
                "nodes": ["QAZ-009", "QAZ-010"],
                "edges": [
                    {"from": "QAZ-009", "to": "QAZ-010", "strength": "hard"},
                    {"from": "QAZ-010", "to": "QAZ-009", "strength": "hard"},
                ],
            },
        )
        self.assertEqual(result["decision"], "INTEGRITY_FAILURE")
        self.assertFalse(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "hard_prerequisite_cycle")
        self.assertEqual(result["reasons"][0]["cycle"][0], "QAZ-010")

    def test_t11_target_referencing_missing_node_is_an_integrity_failure(self):
        result = self.evaluate(
            "QAZ-011",
            graph={
                "nodes": ["QAZ-011"],
                "edges": [{"from": "QAZ-MISSING", "to": "QAZ-011", "strength": "hard"}],
            },
        )
        self.assertEqual(result["decision"], "INTEGRITY_FAILURE")
        self.assertFalse(result["admitted"])
        self.assertEqual(result["reasons"][0]["code"], "missing_node")
        self.assertEqual(
            result["reasons"][0]["edge"],
            {"from": "QAZ-MISSING", "to": "QAZ-011"},
        )

    def test_t12_bypassable_soft_dependency_generates_two_routes(self):
        result = self.evaluate(
            "QAZ-011",
            learner={"demonstrated": ["QAZ-009"]},
            graph={
                "nodes": ["QAZ-009", "QAZ-010", "QAZ-011"],
                "edges": [
                    {"from": "QAZ-009", "to": "QAZ-011", "strength": "hard"},
                    {"from": "QAZ-010", "to": "QAZ-011", "strength": "soft"},
                ],
            },
        )
        self.assertEqual(result["decision"], "CONDITIONAL")
        self.assertTrue(result["admitted"])
        self.assertGreaterEqual(len(result["route_candidates"]), 2)
        routes = {
            route["id"]: route["nodes"]
            for route in result["route_candidates"]
        }
        self.assertEqual(routes["direct"], ["QAZ-011"])
        self.assertEqual(routes["conservative"], ["QAZ-010", "QAZ-011"])


if __name__ == "__main__":
    unittest.main()
