"""Persona wiring: real QAZ and Vera Bishop packages, separate scopes."""
from __future__ import annotations

import json
import unittest

from support import RuntimeCase

from qaz_app.personas import PersonaError


class PersonaTests(RuntimeCase):
    def test_qaz_uses_the_real_session(self) -> None:
        hub = self.runtime.personas
        module = hub._qaz()
        session = hub.qaz_session()
        self.assertEqual(type(session).__name__, "QazSession")
        status = hub.qaz_status()
        self.assertEqual(status["name"], "QAZ")
        self.assertEqual(status["version"], getattr(module, "__version__", "unknown"))
        self.assertTrue(status["opening"])
        reply = hub.ask_qaz("What is place value?")
        self.assertEqual(reply.persona, "qaz")
        self.assertTrue(reply.text.strip())
        data = reply.data
        for key in ("move", "reason", "allowed", "requires_roe", "citation", "scope", "status"):
            self.assertIn(key, data)
        self.assertEqual(data["scope"], hub._policy().for_persona("qaz").scope)
        self.assertIsInstance(data["status"], dict)
        self.assertGreaterEqual(data["status"].get("turns", 0), 1)

    def test_vera_identity_and_front_are_real(self) -> None:
        hub = self.runtime.personas
        identity = hub.vera_identity()
        self.assertEqual(identity["name"], "Vera Bishop")
        self.assertTrue(identity["self_description"])
        self.assertTrue(identity["values"])
        status = hub.vera_status()
        self.assertEqual(status["scope"], hub._policy().for_persona("vera").scope)
        reply = hub.ask_vera("12 km/h to m/s")
        self.assertEqual(reply.persona, "vera")
        self.assertTrue(reply.text.strip())
        data = reply.data
        for key in ("ok", "status", "route", "rule", "reason", "confidence", "verification", "method", "citations", "scope"):
            self.assertIn(key, data)
        self.assertEqual(data["scope"], hub._policy().for_persona("vera").scope)
        self.assertTrue(data["citations"] or data["ok"])

    def test_vera_answers_honestly_when_route_is_unavailable(self) -> None:
        reply = self.runtime.personas.ask_vera("write me a poem about the sea")
        self.assertEqual(reply.persona, "vera")
        self.assertTrue(reply.text.strip())
        if not reply.data["ok"]:
            self.assertTrue(reply.data["status"])
            self.assertTrue(reply.data["citations"] or reply.data["detail"] is not None)

    def test_scopes_are_separate_on_disk(self) -> None:
        hub = self.runtime.personas
        policy = hub._policy()
        qaz_scope = policy.for_persona("qaz").scope
        vera_scope = policy.for_persona("vera").scope
        self.assertNotEqual(qaz_scope, vera_scope)
        hub.ask_qaz("Hello QAZ")
        hub.ask_vera("12 km/h to m/s")
        memory_dir = self.state_dir / "personas"
        qaz_file = memory_dir / f"{qaz_scope}_memory.jsonl"
        vera_file = memory_dir / f"{vera_scope}_memory.jsonl"
        self.assertTrue(qaz_file.is_file())
        self.assertTrue(vera_file.is_file())
        qaz_records = [json.loads(line) for line in qaz_file.read_text(encoding="utf-8").splitlines() if line.strip()]
        vera_records = [json.loads(line) for line in vera_file.read_text(encoding="utf-8").splitlines() if line.strip()]
        self.assertTrue(qaz_records)
        self.assertTrue(vera_records)
        self.assertTrue(all(record["scope"] == qaz_scope for record in qaz_records))
        self.assertTrue(all(record["scope"] == vera_scope for record in vera_records))
        self.assertTrue(all(record["persona"] == "qaz" for record in qaz_records))
        self.assertTrue(all(record["persona"] == "vera" for record in vera_records))
        self.assertTrue(hub.memory_records("qaz"))
        self.assertTrue(hub.memory_records("vera"))
        # QAZ memory never leaks into the Vera file and the other way round.
        self.assertNotIn("Hello QAZ", vera_file.read_text(encoding="utf-8"))
        self.assertNotIn("12 km/h", qaz_file.read_text(encoding="utf-8"))

    def test_policy_blocks_cross_scope_reads(self) -> None:
        hub = self.runtime.personas
        policy = hub._policy()
        with self.assertRaises(Exception):
            policy.assert_read("qaz", policy.for_persona("vera").scope)
        with self.assertRaises(Exception):
            policy.assert_write("vera", policy.for_persona("qaz").scope)

    def test_unknown_persona_and_empty_message(self) -> None:
        hub = self.runtime.personas
        with self.assertRaises(PersonaError):
            hub.ask("someone", "hello")
        with self.assertRaises(PersonaError):
            hub.ask_qaz("   ")
        with self.assertRaises(PersonaError):
            hub.ask_vera("")

    def test_vera_tick_runs_the_real_loop(self) -> None:
        hub = self.runtime.personas
        result = hub.vera_tick(1)
        self.assertEqual(result["ticks"], 1)
        self.assertEqual(len(result["reports"]), 1)
        report = result["reports"][0]
        for key in ("tick", "summary", "attention", "action", "target", "reason"):
            self.assertIn(key, report)
        self.assertTrue(report["summary"])
        self.assertIsInstance(report["attention"], list)
        self.assertTrue(result["mood"])
        self.assertEqual(result["scope"], hub._policy().for_persona("vera").scope)
        self.assertTrue(hub.memory_records("vera"))
        clamped = hub.vera_tick(999)
        self.assertEqual(clamped["ticks"], 20)
        with self.assertRaises(PersonaError):
            hub.vera_tick("many")

    def test_status_keeps_both_personas_separate(self) -> None:
        status = self.runtime.personas.status()
        self.assertEqual(status["qaz"]["scope"], "qaz-persona")
        self.assertEqual(status["vera"]["scope"], "vera-bishop")
        self.assertTrue(status["scopes"]["shared_terminal"])
        self.assertNotEqual(status["scopes"]["qaz"], status["scopes"]["vera"])
        self.assertNotIn("error", status["qaz"])
        self.assertNotIn("error", status["vera"])


if __name__ == "__main__":
    unittest.main()
