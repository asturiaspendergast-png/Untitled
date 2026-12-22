#!/usr/bin/env python3
"""
QAZ GEMSTONE Remaster v2.0 — Phase 5 (RV2.05):
Standard-Library-Only Versioned Kotlin/Python Persona Bridge (`contract_version = "1.0.0"`).

Guarantees:
  - Zero Android Context, Compose, Win32, or OS file-descriptor leakage across boundary.
  - Runs deterministically offline with NO LLM dependency (reports llm_route_status = "UNAVAILABLE").
  - Strictly blocks auto-promotion of `llm_proposed_output` into verified persona memory.
  - Enforces strict isolation between `qaz_teacher` and `vera_bishop` memory scopes.
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from typing import Any

CONTRACT_VERSION = "1.0.0"

ALLOWED_SCOPES = {
    "qaz_teacher": "scope_qaz_isolated",
    "vera_bishop": "scope_vera_bishop_isolated",
}


def evaluate_memory_promotion(
    persona_id: str,
    candidate: dict[str, Any],
    explicit_persona_verification: bool = False,
) -> dict[str, Any]:
    expected_scope = ALLOWED_SCOPES.get(persona_id)
    if expected_scope is None or candidate.get("persona_id") != persona_id or candidate.get("scope_id") != expected_scope:
        return {
            "status": "REJECTED_SCOPE_MISMATCH",
            "accepted": False,
            "reason": "Cross-persona memory write blocked.",
        }
    if candidate.get("provenance") == "llm_proposed_output" and not explicit_persona_verification:
        return {
            "status": "REJECTED_UNVERIFIED_LLM_OUTPUT",
            "accepted": False,
            "reason": "LLM output cannot be auto-promoted to verified persona memory.",
        }
    return {
        "status": "ACCEPTED_VERIFIED",
        "accepted": True,
        "reason": "Accepted into isolated persona memory scope.",
    }


def handle_bridge_request(request: dict[str, Any]) -> dict[str, Any]:
    started_ns = time.perf_counter_ns()
    persona_id = request.get("persona_id", "vera_bishop")
    if persona_id not in ALLOWED_SCOPES:
        return {
            "contract_version": CONTRACT_VERSION,
            "structured_error": f"Unknown persona_id: {persona_id}",
            "llm_route_status": "UNAVAILABLE",
        }

    scope_id = ALLOWED_SCOPES[persona_id]
    event_id = str(request.get("event_id", "ev-0"))
    session_id = str(request.get("session_id", "sess-0"))
    input_text = str(request.get("input_text", ""))
    llm_connected = bool(request.get("llm_connected", False))
    llm_error = request.get("llm_provider_error")
    llm_proposed = request.get("llm_proposed_reply")

    obs_record = {
        "record_id": f"{event_id}-obs",
        "persona_id": persona_id,
        "scope_id": scope_id,
        "content": input_text.strip(),
        "provenance": "user_observation",
        "verified_by_persona": True,
    }

    proposed_memories: list[dict[str, Any]] = []
    accepted_memories: list[dict[str, Any]] = [obs_record]
    promotion_decisions: list[dict[str, Any]] = []

    if llm_proposed:
        llm_candidate = {
            "record_id": f"{event_id}-llm-prop",
            "persona_id": persona_id,
            "scope_id": scope_id,
            "content": str(llm_proposed),
            "provenance": "llm_proposed_output",
            "verified_by_persona": False,
        }
        decision = evaluate_memory_promotion(persona_id, llm_candidate, explicit_persona_verification=False)
        promotion_decisions.append(decision)
        proposed_memories.append(llm_candidate)

    if llm_error:
        route_status = "DEGRADED_LLM_FAULT"
    elif not llm_connected:
        route_status = "UNAVAILABLE"
    else:
        route_status = "CONNECTED_SEPARATED_PROVENANCE"

    affect = "focused_analytical" if ("error" in input_text.lower() or llm_error) else "calm_attentive"
    elapsed_us = max(1, (time.perf_counter_ns() - started_ns) // 1000)

    return {
        "contract_version": CONTRACT_VERSION,
        "persona_id": persona_id,
        "persona_version": "vera-bridge-1.0.0" if persona_id == "vera_bishop" else "qaz-teacher-1.0.0",
        "scope_id": scope_id,
        "session_id": session_id,
        "event_id": event_id,
        "event_type": str(request.get("event_type", "user_turn")),
        "provenance": "deterministic_persona_tick",
        "affect_summary": affect,
        "accepted_intent": "deterministic_observation_logged",
        "tool_approval_state": "not_required",
        "llm_route_status": route_status,
        "proposed_memories": proposed_memories,
        "accepted_memories": accepted_memories,
        "promotion_decisions": promotion_decisions,
        "avatar_frame": {
            "bone_count": 39,
            "facial_channel_count": 7,
            "facs_action_unit_count": 17,
            "expression_label": affect,
            "rendered_visual_verified": False,
        },
        "structured_error": llm_error,
        "latency_micros": elapsed_us,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="QAZ/Vera versioned JSON persona bridge")
    parser.add_argument("--self-test", action="store_true", help="Run built-in deterministic bridge self-test")
    args = parser.parse_args()

    if args.self_test:
        sample_req = {
            "persona_id": "vera_bishop",
            "session_id": "rv2-p5-selftest",
            "event_id": "ev-selftest-1",
            "input_text": "Verify offline deterministic persona tick",
            "llm_connected": False,
            "llm_proposed_reply": "Unverified model hallucination",
            "llm_provider_error": None,
        }
        resp = handle_bridge_request(sample_req)
        print(json.dumps(resp, indent=2))
        ok = (
            resp["contract_version"] == CONTRACT_VERSION
            and resp["llm_route_status"] == "UNAVAILABLE"
            and len(resp["accepted_memories"]) == 1
            and len(resp["proposed_memories"]) == 1
            and resp["promotion_decisions"][0]["status"] == "REJECTED_UNVERIFIED_LLM_OUTPUT"
        )
        return 0 if ok else 1

    raw = sys.stdin.read().strip()
    if not raw:
        print(json.dumps({"contract_version": CONTRACT_VERSION, "structured_error": "Empty request"}))
        return 1
    req = json.loads(raw)
    print(json.dumps(handle_bridge_request(req)))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
