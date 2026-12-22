"""Standard-library unittest acceptance suite for persona.vera_bishop (RV2.05)."""

from __future__ import annotations

import unittest

from vera_bishop import GODOT_ASSETS_STATUS, STDLIB_ONLY, UPSTREAM_HASHED_ARCHIVE_STATUS
from vera_bishop.bridge_protocol import CONTRACT_VERSION, evaluate_memory_promotion, handle_bridge_request
from vera_bishop.manifest import CANONICAL_SUBPACKAGES, EXTERNAL_ASSETS_MISSING_REGISTER


class VeraBridgeContractTest(unittest.TestCase):
    def test_honest_archive_and_stdlib_only_invariants(self) -> None:
        self.assertTrue(STDLIB_ONLY)
        self.assertEqual(UPSTREAM_HASHED_ARCHIVE_STATUS, "MISSING_EXTERNAL_ARCHIVE")
        self.assertEqual(GODOT_ASSETS_STATUS, "MISSING_EXTERNAL_ASSETS")
        self.assertIn("branches.cognition", CANONICAL_SUBPACKAGES)
        self.assertIn("godot_project_and_glb", EXTERNAL_ASSETS_MISSING_REGISTER)

    def test_offline_deterministic_tick_without_llm(self) -> None:
        resp = handle_bridge_request(
            {
                "persona_id": "vera_bishop",
                "session_id": "s-offline",
                "event_id": "ev-1",
                "input_text": "Status check offline",
                "llm_connected": False,
            }
        )
        self.assertEqual(resp["contract_version"], CONTRACT_VERSION)
        self.assertEqual(resp["llm_route_status"], "UNAVAILABLE")
        self.assertEqual(resp["avatar_frame"]["bone_count"], 39)
        self.assertFalse(resp["avatar_frame"]["rendered_visual_verified"])

    def test_llm_provider_failure_does_not_corrupt_persona_state(self) -> None:
        resp = handle_bridge_request(
            {
                "persona_id": "vera_bishop",
                "session_id": "s-fault",
                "event_id": "ev-2",
                "input_text": "Handle local LLM crash",
                "llm_connected": True,
                "llm_provider_error": "ConnectionRefusedError: local llama.cpp down",
                "llm_proposed_reply": "Should not auto-promote",
            }
        )
        self.assertEqual(resp["llm_route_status"], "DEGRADED_LLM_FAULT")
        self.assertEqual(len(resp["accepted_memories"]), 1)
        self.assertEqual(resp["promotion_decisions"][0]["status"], "REJECTED_UNVERIFIED_LLM_OUTPUT")

    def test_qaz_and_vera_scopes_are_strictly_isolated(self) -> None:
        cross_write = evaluate_memory_promotion(
            persona_id="vera_bishop",
            candidate={
                "record_id": "m-cross",
                "persona_id": "qaz_teacher",
                "scope_id": "scope_qaz_isolated",
                "content": "QAZ memory",
                "provenance": "user_observation",
            },
        )
        self.assertFalse(cross_write["accepted"])
        self.assertEqual(cross_write["status"], "REJECTED_SCOPE_MISMATCH")


if __name__ == "__main__":
    unittest.main()
