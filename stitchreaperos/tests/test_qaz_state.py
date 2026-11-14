"""Tests for the QAZ learner-state event model and its evidence boundaries."""
from __future__ import annotations

import json
import stat
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.session.qaz_app import QazApp
from stitchreaperos.session.qaz_state import (
    MASTERY_STATES,
    MEMORY_KINDS,
    QUEST_STATES,
    RELATIONSHIP_BASELINE,
    RELATIONSHIP_DIMENSIONS,
    QazLearnerState,
    QazStateError,
)
from stitchreaperos.session.state import WindowState


def _state(
    folder: str,
    *,
    completed: list[str] | None = None,
    mastery: list[dict] | None = None,
) -> QazLearnerState:
    done = completed if completed is not None else []
    records = mastery if mastery is not None else []
    return QazLearnerState(
        Path(folder),
        completed=lambda: done,
        mastery=lambda: records,
    )


def _record(lesson: str, level: str = "M4") -> dict:
    return {"lesson": lesson, "level": level}


class TestQazRelationshipState(unittest.TestCase):
    def test_dimensions_start_at_baseline_and_stay_bounded(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            snapshot = state.snapshot()
            dimensions = snapshot["relationship"]["dimensions"]
            self.assertEqual(set(dimensions), set(RELATIONSHIP_DIMENSIONS))
            self.assertTrue(
                all(value == RELATIONSHIP_BASELINE for value in dimensions.values())
            )
            self.assertEqual(
                snapshot["relationship"]["bounds"], {"min": 0, "max": 100}
            )
            for index in range(8):
                state.observe_relationship(
                    "hint_requested",
                    {"autonomy_support": 10},
                    request_id=f"hint-{index}",
                )
            self.assertEqual(
                state.snapshot()["relationship"]["dimensions"]["autonomy_support"],
                100,
            )
            for index in range(8):
                state.observe_relationship(
                    "repair_attempted",
                    {"friction": -10},
                    request_id=f"repair-{index}",
                )
            self.assertEqual(
                state.snapshot()["relationship"]["dimensions"]["friction"],
                0,
            )

    def test_hints_and_declines_can_never_lower_a_dimension(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            for kind in (
                "hint_requested",
                "help_declined",
                "challenge_declined",
                "choice_declined",
            ):
                with self.subTest(kind=kind):
                    with self.assertRaises(QazStateError) as rejected:
                        state.observe_relationship(
                            kind,
                            {"trust": -1},
                            request_id=f"penalty-{kind}",
                        )
                    self.assertEqual(
                        rejected.exception.code, "relationship_penalty_rejected"
                    )
            self.assertEqual(state.snapshot()["relationship"]["events"], 0)
            self.assertFalse(state.store.ledger_path.exists())

    def test_an_interaction_cannot_assert_a_trait(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            with self.assertRaises(QazStateError) as rejected:
                state.observe_relationship("learner_is_lazy")
            self.assertEqual(
                rejected.exception.code, "unknown_relationship_event"
            )
            self.assertEqual(state.snapshot()["events"], 0)

    def test_relationship_is_not_mastery_or_quest_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            for kind in ("correction_accepted", "quest_completed", "boundary_set"):
                state.observe_relationship(kind, request_id=f"rel-{kind}")
            snapshot = state.snapshot()
            self.assertEqual(snapshot["mastery"]["lessons"], {})
            self.assertEqual(sum(snapshot["mastery"]["counts"].values()), 0)
            self.assertEqual(snapshot["quests"], {})
            self.assertEqual(snapshot["memory"]["entries"], [])


class TestQazMasteryState(unittest.TestCase):
    def test_mastery_needs_completion_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            with self.assertRaises(QazStateError) as rejected:
                state.observe_mastery("LANG-L0-01-01", "introduced")
            self.assertEqual(rejected.exception.code, "mastery_without_completion")
            self.assertEqual(state.snapshot()["events"], 0)

    def test_mastery_state_must_match_its_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            records: list[dict] = []
            state = _state(folder, completed=["LANG-L0-01-01"], mastery=records)
            state.observe_mastery("LANG-L0-01-01", "introduced")
            state.observe_mastery("LANG-L0-01-01", "practicing")
            with self.assertRaises(QazStateError) as unassessed:
                state.observe_mastery("LANG-L0-01-01", "provisional")
            self.assertEqual(
                unassessed.exception.code, "mastery_without_assessment"
            )
            records.append(_record("LANG-L0-01-01", "M2"))
            state.observe_mastery("LANG-L0-01-01", "provisional")
            with self.assertRaises(QazStateError) as weak:
                state.observe_mastery("LANG-L0-01-01", "demonstrated")
            self.assertEqual(weak.exception.code, "mastery_evidence_too_weak")
            self.assertEqual(weak.exception.details["required"], "M4")
            records.append(_record("LANG-L0-01-01", "M4"))
            state.observe_mastery("LANG-L0-01-01", "demonstrated")
            self.assertEqual(
                state.snapshot()["mastery"]["lessons"]["LANG-L0-01-01"],
                "demonstrated",
            )

    def test_mastery_cannot_regress_or_repeat(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder, completed=["LANG-L0-01-01"])
            state.observe_mastery("LANG-L0-01-01", "introduced")
            state.observe_mastery("LANG-L0-01-01", "practicing")
            for state_name in ("practicing", "introduced"):
                with self.subTest(state=state_name):
                    with self.assertRaises(QazStateError) as rejected:
                        state.observe_mastery(
                            "LANG-L0-01-01",
                            state_name,
                            request_id=f"repeat-{state_name}",
                        )
                    self.assertEqual(
                        rejected.exception.code, "mastery_not_advancing"
                    )
            self.assertEqual(
                state.snapshot()["mastery"]["lessons"]["LANG-L0-01-01"],
                "practicing",
            )

    def test_unknown_is_not_a_recordable_event(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder, completed=["LANG-L0-01-01"])
            with self.assertRaises(QazStateError) as rejected:
                state.observe_mastery("LANG-L0-01-01", "unknown")
            self.assertEqual(
                rejected.exception.code, "mastery_state_not_recordable"
            )

    def test_events_name_the_ledger_that_supports_them(self):
        with tempfile.TemporaryDirectory() as folder:
            records = [_record("LANG-L0-01-01", "M4")]
            state = _state(folder, completed=["LANG-L0-01-01"], mastery=records)
            completion = state.observe_mastery("LANG-L0-01-01", "introduced")
            self.assertEqual(
                completion["evidence"],
                {"kind": "completion", "lesson": "LANG-L0-01-01"},
            )
            assessed = state.observe_mastery("LANG-L0-01-01", "demonstrated")
            self.assertEqual(assessed["evidence"]["kind"], "mastery")
            self.assertEqual(assessed["evidence"]["level"], "M4")
            self.assertEqual(assessed["evidence"]["record"], 1)
            snapshot = state.snapshot()
            self.assertEqual(
                snapshot["mastery"]["evidence"]["LANG-L0-01-01"]["kind"],
                "mastery",
            )
            self.assertEqual(
                snapshot["mastery"]["counts"],
                {name: (1 if name == "demonstrated" else 0) for name in MASTERY_STATES},
            )


class TestQazQuestState(unittest.TestCase):
    def test_quest_follows_the_documented_chain(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            steps = [
                ("locked", "available"),
                ("available", "offered"),
                ("offered", "accepted"),
                ("accepted", "active"),
                ("active", "blocked"),
                ("blocked", "active"),
                ("active", "ready_to_turn_in"),
                ("ready_to_turn_in", "completed"),
                ("completed", "archived"),
            ]
            for index, (expected, target) in enumerate(steps):
                event = state.quest_transition(
                    "Q-1",
                    target,
                    expected_state=expected,
                    source=f"step-{index}",
                )
                self.assertEqual(event["from"], expected)
                self.assertEqual(event["to"], target)
            quest = state.snapshot()["quests"]["Q-1"]
            self.assertEqual(quest["state"], "archived")
            self.assertEqual(len(quest["history"]), len(steps))
            self.assertTrue(
                all(step["to"] in QUEST_STATES for step in quest["history"])
            )

    def test_a_stale_choice_is_rejected_without_writing(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            state.quest_transition("Q-1", "available", expected_state="locked")
            state.quest_transition("Q-1", "offered", expected_state="available")
            with self.assertRaises(QazStateError) as rejected:
                state.quest_transition("Q-1", "accepted", expected_state="available")
            self.assertEqual(rejected.exception.code, "stale_quest_state")
            self.assertEqual(rejected.exception.details["current"], "offered")
            self.assertEqual(state.snapshot()["events"], 2)
            self.assertEqual(state.snapshot()["quests"]["Q-1"]["state"], "offered")

    def test_an_undeclared_transition_is_rejected(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            with self.assertRaises(QazStateError) as rejected:
                state.quest_transition("Q-1", "active", expected_state="locked")
            self.assertEqual(
                rejected.exception.code, "invalid_quest_transition"
            )
            self.assertEqual(state.snapshot()["events"], 0)

    def test_declining_an_offer_returns_it_to_available_without_penalty(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            state.quest_transition("Q-1", "available", expected_state="locked")
            state.quest_transition("Q-1", "offered", expected_state="available")
            state.quest_transition("Q-1", "available", expected_state="offered")
            dimensions = state.snapshot()["relationship"]["dimensions"]
            self.assertEqual(
                dimensions,
                {name: RELATIONSHIP_BASELINE for name in RELATIONSHIP_DIMENSIONS},
            )
            state.observe_relationship("choice_declined")
            self.assertEqual(
                state.snapshot()["relationship"]["dimensions"]["autonomy_support"],
                RELATIONSHIP_BASELINE + 1,
            )


class TestQazMemoryState(unittest.TestCase):
    def test_memory_requires_explicit_consent(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            with self.assertRaises(QazStateError) as rejected:
                state.remember("world_fact", "catalog", "368 lessons")
            self.assertEqual(rejected.exception.code, "consent_required")
            self.assertEqual(state.snapshot()["events"], 0)

    def test_correction_keeps_the_original_and_the_lineage(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            fact = state.remember(
                "world_fact",
                "catalog size",
                "368 lessons",
                source="operator",
                consent=True,
            )
            correction = state.remember(
                "correction",
                "catalog size",
                "370 lessons after the review pass",
                source="operator",
                consent=True,
                supersedes=fact["memory"],
            )
            entries = state.snapshot()["memory"]["entries"]
            self.assertEqual(len(entries), 2)
            self.assertEqual(entries[0]["id"], fact["memory"])
            self.assertEqual(entries[0]["superseded_by"], correction["memory"])
            self.assertEqual(entries[1]["supersedes"], fact["memory"])
            self.assertEqual(
                state.snapshot()["memory"]["counts"]["correction"], 1
            )

    def test_correction_needs_a_known_target(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            with self.assertRaises(QazStateError) as missing:
                state.remember(
                    "correction", "catalog", "revision", consent=True
                )
            self.assertEqual(missing.exception.code, "missing_supersedes")
            with self.assertRaises(QazStateError) as unknown:
                state.remember(
                    "correction",
                    "catalog",
                    "revision",
                    consent=True,
                    supersedes="mem-missing",
                )
            self.assertEqual(unknown.exception.code, "unknown_supersedes")

    def test_vera_claims_are_out_of_scope(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            with self.assertRaises(QazStateError) as rejected:
                state.remember(
                    "vera_claim", "vera", "she said the door was open", consent=True
                )
            self.assertEqual(rejected.exception.code, "scope_violation")
            self.assertEqual(state.snapshot()["events"], 0)
            self.assertEqual(state.snapshot()["excluded"], ["vera-bishop"])

    def test_memory_is_not_mastery_evidence(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            state.remember(
                "learning_evidence",
                "LANG-L0-01-01",
                "wrote and ran a ten-card sort",
                source="learner",
                consent=True,
            )
            snapshot = state.snapshot()
            self.assertEqual(snapshot["mastery"]["lessons"], {})
            self.assertEqual(sum(snapshot["mastery"]["counts"].values()), 0)
            self.assertEqual(snapshot["memory"]["counts"]["learning_evidence"], 1)
            self.assertEqual(
                set(snapshot["memory"]["counts"]), set(MEMORY_KINDS)
            )


class TestQazStateStore(unittest.TestCase):
    def test_idempotent_replay_returns_the_stored_event(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            first = state.observe_relationship(
                "hint_requested", request_id="retry-1"
            )
            second = state.observe_relationship(
                "hint_requested", request_id="retry-1"
            )
            self.assertEqual(first, second)
            self.assertEqual(
                len(state.store.ledger_path.read_text(encoding="utf-8").splitlines()),
                1,
            )
            self.assertEqual(state.snapshot()["relationship"]["events"], 1)

    def test_request_id_cannot_be_reused_across_event_types(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            state.observe_relationship("hint_requested", request_id="shared-id")
            with self.assertRaises(QazStateError) as rejected:
                state.remember(
                    "preference_explicit",
                    "pace",
                    "short sessions",
                    consent=True,
                    request_id="shared-id",
                )
            self.assertEqual(rejected.exception.code, "request_id_conflict")
            self.assertEqual(rejected.exception.details["request_id"], "shared-id")
            self.assertEqual(
                rejected.exception.details["existing_event"], "relationship.observed"
            )
            self.assertEqual(
                rejected.exception.details["requested_event"], "memory.recorded"
            )
            snapshot = state.snapshot()
            self.assertEqual(snapshot["relationship"]["events"], 1)
            self.assertEqual(snapshot["memory"]["events"], 0)

    def test_store_append_rejects_a_changed_payload_for_the_same_id(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            event = state.observe_relationship(
                "hint_requested", request_id="append-shared"
            )
            changed = dict(event)
            changed["deltas"] = {"trust": 2}
            with self.assertRaises(QazStateError) as rejected:
                state.store.append(changed)
            self.assertEqual(rejected.exception.code, "request_id_conflict")
            self.assertEqual(state.snapshot()["relationship"]["events"], 1)

    def test_request_id_cannot_be_reused_for_another_relationship_event(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            state.observe_relationship("hint_requested", request_id="shared-kind")
            with self.assertRaises(QazStateError) as rejected:
                state.observe_relationship(
                    "quest_completed", request_id="shared-kind"
                )
            self.assertEqual(rejected.exception.code, "request_id_conflict")
            self.assertEqual(
                rejected.exception.details["existing_kind"], "hint_requested"
            )
            self.assertEqual(
                rejected.exception.details["requested_kind"], "quest_completed"
            )
            self.assertEqual(state.snapshot()["relationship"]["events"], 1)

    def test_a_rejected_write_leaves_the_ledger_untouched(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            with self.assertRaises(QazStateError):
                state.observe_relationship(
                    "hint_requested", {"trust": -2}, request_id="bad-1"
                )
            self.assertFalse(state.store.ledger_path.exists())
            state.observe_relationship("hint_requested", request_id="good-1")
            self.assertEqual(
                len(state.store.ledger_path.read_text(encoding="utf-8").splitlines()),
                1,
            )

    def test_save_and_load_round_trip(self):
        with tempfile.TemporaryDirectory() as folder:
            first = _state(folder, completed=["LANG-L0-01-01"])
            first.observe_relationship("preference_stated", request_id="rel-1")
            first.observe_mastery("LANG-L0-01-01", "introduced", request_id="mst-1")
            first.quest_transition(
                "Q-1", "available", expected_state="locked", request_id="q-1"
            )
            first.remember(
                "world_fact",
                "catalog",
                "368 lessons",
                consent=True,
                request_id="mem-1",
            )
            second = _state(folder, completed=["LANG-L0-01-01"])
            self.assertEqual(first.snapshot(), second.snapshot())
            self.assertEqual(second.snapshot()["events"], 4)

    def test_malformed_ledger_is_refused(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            state.store.ensure()
            state.store.ledger_path.write_text("{broken\n", encoding="utf-8")
            with self.assertRaises(QazStateError) as rejected:
                state.snapshot()
            self.assertEqual(rejected.exception.code, "ledger_malformed")

    def test_ledger_is_owner_only(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            state.observe_relationship("hint_requested", request_id="perm-1")
            self.assertEqual(
                stat.S_IMODE(state.store.ledger_path.stat().st_mode), 0o600
            )
            self.assertEqual(stat.S_IMODE(state.store.home.stat().st_mode), 0o700)

    def test_conflicting_duplicate_ids_are_refused(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            event = state.observe_relationship(
                "hint_requested", request_id="dup-1"
            )
            altered = dict(event)
            altered["deltas"] = {"trust": 2}
            state.store.ledger_path.write_text(
                json.dumps(event) + "\n" + json.dumps(altered) + "\n",
                encoding="utf-8",
            )
            with self.assertRaises(QazStateError) as rejected:
                state.snapshot()
            self.assertEqual(rejected.exception.code, "conflicting_event_id")

    def test_an_identical_replayed_line_projects_once(self):
        with tempfile.TemporaryDirectory() as folder:
            state = _state(folder)
            event = state.observe_relationship(
                "hint_requested", request_id="replay-1"
            )
            line = json.dumps(event)
            state.store.ledger_path.write_text(
                f"{line}\n{line}\n", encoding="utf-8"
            )
            self.assertEqual(state.snapshot()["relationship"]["events"], 1)
            self.assertEqual(state.snapshot()["events"], 1)


class TestQazAppLearnerState(unittest.TestCase):
    def test_app_shares_completion_evidence_with_the_state_model(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            lesson = app.pathway()["next"]["id"]
            app.complete_next(lesson)
            snapshot = app.learner_state()
            self.assertEqual(snapshot["scope"], "qaz-persona")
            self.assertEqual(snapshot["mastery"]["lessons"], {})
            event = app.state.observe_mastery(lesson, "introduced")
            self.assertEqual(event["evidence"]["kind"], "completion")
            self.assertEqual(
                app.learner_state()["mastery"]["lessons"][lesson], "introduced"
            )
            self.assertEqual(app.pathway()["learner"]["completed_count"], 1)

    def test_closed_app_refuses_learner_state(self):
        with tempfile.TemporaryDirectory() as folder:
            app = QazApp(WindowState("win-qaz", "qaz"), Path(folder))
            app.close()
            with self.assertRaises(ValueError):
                app.learner_state()


if __name__ == "__main__":
    unittest.main()
