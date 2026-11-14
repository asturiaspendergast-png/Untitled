"""QAZ session-server tests, kept outside the Vera-only index slice."""
from __future__ import annotations

import json
import unittest

from stitchreaperos.session.protocol import encode_message
from stitchreaperos.tests.test_session_server import ServerCase, read_until


class TestQazSessionServer(ServerCase):
    def test_qaz_launch_returns_server_scope(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({"type": "intent", "name": "launch", "app": "qaz"}))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "qaz" for window in message.get("windows", [])),
        )
        qaz_window = next(window["id"] for window in state["windows"] if window["app"] == "qaz")
        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.scope", "window": qaz_window,
        }))
        message = read_until(self.client, lambda item: item.get("type") == "qaz.scope")
        self.assertEqual(message["window"], qaz_window)
        scope = message["scope"]
        self.assertEqual(scope["banner"], "QAZ / ACADEMY")
        self.assertEqual(scope["memory"], "qaz-persona")
        self.assertEqual(scope["excluded"], ["vera-bishop"])
        self.assertGreater(scope["lessons"], 0)
        self.assertGreater(scope["tracks"], 0)
        self.assertEqual(scope["catalogs"]["knowledge"], 374)
        self.assertEqual(scope["catalogs"]["edges"], 1118)
        self.assertEqual(scope["catalogs"]["integrity"]["errors"], 0)
        records = scope["design_records"]
        self.assertEqual(records["learner_results"], 0)
        self.assertEqual(records["assessments"]["records"], 8)
        self.assertEqual(records["assessments"]["mapped"], 2)
        self.assertEqual(records["methods"]["records"], 8)
        self.assertEqual(records["methods"]["mapped"], 1)
        self.assertEqual(records["domains"]["subtopics"], 224)
        self.assertEqual(records["domains"]["mapped"], 121)


    def test_qaz_state_reads_the_learner_projection_without_writing(self):
        self._login()
        self.client.sendall(encode_message({"type": "intent", "name": "launch", "app": "qaz"}))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "qaz" for window in message.get("windows", [])),
        )
        window = next(item["id"] for item in state["windows"] if item["app"] == "qaz")
        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.state", "window": window,
        }))
        message = read_until(self.client, lambda item: item.get("type") == "qaz.state")
        learner = message["state"]
        self.assertEqual(message["window"], window)
        self.assertEqual(learner["scope"], "qaz-persona")
        self.assertEqual(learner["excluded"], ["vera-bishop"])
        self.assertEqual(learner["events"], 0)
        self.assertEqual(learner["relationship"]["dimensions"]["trust"], 50)
        self.assertEqual(learner["ledger"], "qaz/learner-state-events.jsonl")
        self.assertFalse(
            (self.server.store.home / "qaz" / "learner-state-events.jsonl").exists()
        )

        app = self.server.registry.get(window)
        app.state.observe_relationship("hint_requested", request_id="server-state-hint")
        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.state", "window": window,
        }))
        updated = read_until(self.client, lambda item: item.get("type") == "qaz.state")
        self.assertEqual(updated["state"]["events"], 1)
        self.assertEqual(
            updated["state"]["relationship"]["dimensions"]["autonomy_support"], 51
        )


    def test_qaz_hint_records_one_idempotent_observation(self):
        self._login()
        self.client.sendall(encode_message({"type": "intent", "name": "launch", "app": "qaz"}))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "qaz" for window in message.get("windows", [])),
        )
        window = next(item["id"] for item in state["windows"] if item["app"] == "qaz")
        request = {
            "type": "intent",
            "name": "qaz.hint",
            "window": window,
            "request_id": "server-hint",
        }
        self.client.sendall(encode_message(request))
        updated = read_until(self.client, lambda item: item.get("type") == "qaz.state")
        self.assertEqual(updated["hint_receipt"]["request_id"], "server-hint")
        self.assertEqual(updated["hint_receipt"]["deltas"], {"autonomy_support": 1})
        self.assertEqual(updated["state"]["events"], 1)
        self.assertEqual(
            updated["state"]["relationship"]["dimensions"]["autonomy_support"], 51
        )

        self.client.sendall(encode_message(request))
        duplicate = read_until(self.client, lambda item: item.get("type") == "qaz.state")
        self.assertEqual(duplicate["state"]["events"], 1)
        self.assertEqual(
            duplicate["state"]["relationship"]["dimensions"]["autonomy_support"], 51
        )

        self.client.sendall(encode_message({
            "type": "intent",
            "name": "qaz.hint",
            "window": window,
            "request_id": "bad request id",
        }))
        rejected = read_until(self.client, lambda item: item.get("type") == "qaz.state")
        self.assertEqual(rejected["error"]["code"], "invalid_request_id")
        self.assertEqual(rejected["state"]["events"], 1)

        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.state", "window": window,
        }))
        readable = read_until(self.client, lambda item: item.get("type") == "qaz.state")
        self.assertEqual(readable["state"]["events"], 1)


    def test_qaz_surfaces_do_not_expose_veras_records(self):
        from vera_bishop.branches.memory.codex_bridge import CodexBridge

        sentinel = "VERA_BOUNDARY_SENTINEL_7f3a"
        vera = CodexBridge(self.server.store.home / "vera", scope="vera-bishop")
        vera.remember(content=f"{sentinel} is a private observation", source="test")
        self.assertEqual(vera.count(), 1)

        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({"type": "intent", "name": "launch", "app": "qaz"}))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "qaz" for window in message.get("windows", [])),
        )
        window = next(item["id"] for item in state["windows"] if item["app"] == "qaz")

        payloads = [state]
        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.scope", "window": window,
        }))
        scope = read_until(self.client, lambda message: message.get("type") == "qaz.scope")
        self.assertEqual(scope["scope"]["excluded"], ["vera-bishop"])
        payloads.append(scope)

        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.pathway", "window": window,
        }))
        pathway = read_until(self.client, lambda message: message.get("type") == "qaz.pathway")
        payloads.append(pathway)

        self.client.sendall(encode_message({
            "type": "intent", "name": "vera.ask", "window": window,
            "query": sentinel,
        }))
        refusal = read_until(self.client, lambda message: message.get("type") == "error")
        self.assertEqual(refusal["code"], "vera_disabled")

        for payload in payloads:
            wire = json.dumps(payload, sort_keys=True)
            self.assertNotIn(sentinel, wire)
            self.assertNotIn("codex.sqlite3", wire)
        self.assertTrue(vera.recall(sentinel))


    def test_qaz_eligibility_round_trip_uses_server_rule_matrix(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({"type": "intent", "name": "launch", "app": "qaz"}))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "qaz" for window in message.get("windows", [])),
        )
        window = next(item["id"] for item in state["windows"] if item["app"] == "qaz")
        self.client.sendall(encode_message({
            "type": "intent",
            "name": "qaz.eligibility",
            "window": window,
            "target": "QAZ-011",
            "learner": {"demonstrated": ["QAZ-009"]},
            "graph": {
                "nodes": ["QAZ-009", "QAZ-010", "QAZ-011"],
                "edges": [
                    {"from": "QAZ-009", "to": "QAZ-011", "strength": "hard"},
                    {"from": "QAZ-010", "to": "QAZ-011", "strength": "soft"},
                ],
            },
        }))
        message = read_until(self.client, lambda item: item.get("type") == "qaz.eligibility")
        self.assertEqual(message["window"], window)
        eligibility = message["eligibility"]
        self.assertEqual(eligibility["decision"], "CONDITIONAL")
        self.assertTrue(eligibility["admitted"])
        self.assertEqual(eligibility["reasons"][0]["code"], "soft_dependency_missing")
        self.assertEqual(len(eligibility["route_candidates"]), 2)


    def test_qaz_pathway_completion_round_trip(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        self.client.sendall(encode_message({"type": "intent", "name": "launch", "app": "qaz"}))
        state = read_until(
            self.client,
            lambda message: message.get("type") == "state"
            and any(window.get("app") == "qaz" for window in message.get("windows", [])),
        )
        window = next(item["id"] for item in state["windows"] if item["app"] == "qaz")
        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.pathway", "window": window,
        }))
        first = read_until(self.client, lambda item: item.get("type") == "qaz.pathway")
        self.assertEqual(first["next"]["id"], "LANG-L0-01-01")
        self.assertEqual(first["next"]["review_status"], "authored")
        self.assertFalse(first["next"]["canonical"])
        self.assertEqual(first["next"]["eligibility"]["matrix_version"], 1)
        self.assertFalse(first["mastery"]["claimed"])
        self.assertEqual(first["learner"]["completed_count"], 0)
        self.assertIsNone(first["learner"]["last_completed_lesson"])
        self.assertNotIn("completed", first["learner"])
        lesson = first["next"]["evidence_required"]

        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.complete", "window": window,
            "lesson": first["next"]["id"],
        }))
        second = read_until(self.client, lambda item: item.get("type") == "qaz.pathway")
        self.assertEqual(second["completion_receipt"]["lesson"], "LANG-L0-01-01")
        self.assertEqual(second["completion_receipt"]["claim"], "completion")
        self.assertNotIn("event", second)
        self.assertEqual(second["next"]["id"], "LANG-L0-01-02")
        self.assertEqual(second["learner"]["completed_count"], 1)
        self.assertEqual(second["learner"]["last_completed_lesson"], "LANG-L0-01-01")
        self.assertNotIn("completed", second["learner"])

        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.mastery", "window": window,
            "lesson": "LANG-L0-01-01",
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
            "assessed_on": "2026-11-02",
        }))
        mastered = read_until(self.client, lambda item: item.get("type") == "qaz.pathway")
        self.assertEqual(mastered["mastery_receipt"]["claim"], "mastery")
        self.assertEqual(mastered["mastery_receipt"]["level"], "M4")
        self.assertNotIn("mastery_event", mastered)
        self.assertEqual(mastered["mastery"]["record_count"], 1)
        self.assertEqual(mastered["mastery"]["latest_level"], "M4")
        self.assertEqual(mastered["mastery"]["latest_lesson"], "LANG-L0-01-01")
        self.assertNotIn("latest", mastered["mastery"])
        self.assertEqual(mastered["next"]["id"], "LANG-L0-01-02")

        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.complete", "window": window,
            "lesson": "LANG-L0-01-01",
        }))
        rejected = read_until(self.client, lambda item: item.get("type") == "qaz.pathway")
        self.assertEqual(rejected["error"]["code"], "already_completed")
        self.assertEqual(rejected["next"]["id"], "LANG-L0-01-02")
        self.assertEqual(rejected["learner"]["completed_count"], 1)
        self.assertEqual(rejected["learner"]["last_completed_lesson"], "LANG-L0-01-01")
        self.assertNotIn("completed", rejected["learner"])

        self.client.sendall(encode_message({
            "type": "intent", "name": "qaz.complete", "window": window,
            "lesson": "PROG-L0-01-01",
        }))
        wrong = read_until(self.client, lambda item: item.get("type") == "qaz.pathway")
        self.assertEqual(wrong["error"]["code"], "lesson_not_next")
        self.assertEqual(wrong["next"]["id"], "LANG-L0-01-02")


    def test_qaz_intents_refuse_a_terminal_window(self):
        self.client.sendall(encode_message({"type": "intent", "name": "boot_complete"}))
        read_until(self.client, lambda message: message.get("phase") == "login")
        self.client.sendall(encode_message({"type": "intent", "name": "login", "profile": "default"}))
        read_until(self.client, lambda message: message.get("phase") == "desktop")
        for name in ("qaz.scope", "qaz.pathway", "qaz.complete", "qaz.mastery", "qaz.eligibility", "qaz.hint"):
            self.client.sendall(encode_message({
                "type": "intent", "name": name, "window": "win-1",
            }))
            message = read_until(self.client, lambda item: item.get("type") == "error")
            self.assertEqual(message["code"], "no_window")


if __name__ == "__main__":
    unittest.main()
