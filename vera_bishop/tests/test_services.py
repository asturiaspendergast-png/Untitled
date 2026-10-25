import unittest

from vera_bishop.bark.contracts import (
    Provenance,
    Route,
    ToolOutcome,
    ToolStatus,
    Verification,
)
from vera_bishop.bark.errors import DataContractError
from vera_bishop.bark.workspace import Workspace
from vera_bishop.branches.action.front import Front
from vera_bishop.branches.action.router import Router, strip_lead_in


class TestRouting(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.router = Router()

    def route_of(self, text: str) -> Route:
        return self.router.decide(text).route

    def test_units_before_arithmetic(self):
        # "12 km to m" contains digits but is not an expression.
        self.assertIs(self.route_of("12 km to m"), Route.UNITS)

    def test_symbolic_before_arithmetic(self):
        self.assertIs(self.route_of("solve 2x + 3 = 11"), Route.SYMBOLIC)

    def test_arithmetic_expression(self):
        self.assertIs(self.route_of("what is 7/8 + 3/8"), Route.ARITHMETIC)
        self.assertIs(self.route_of("2^10"), Route.ARITHMETIC)

    def test_code_requests(self):
        self.assertIs(self.route_of("can you run this python: print(1)"), Route.CODE)

    def test_curriculum_questions(self):
        self.assertIs(self.route_of("which lesson teaches place value"), Route.CURRICULUM)
        self.assertIs(
            self.route_of("how do I add fractions with different denominators"),
            Route.CURRICULUM,
        )

    def test_nothing_deterministic_falls_through_to_direct(self):
        self.assertIs(self.route_of("hello vera"), Route.DIRECT)
        self.assertIs(self.route_of(""), Route.DIRECT)

    def test_every_decision_is_readable(self):
        decision = self.router.decide("12 km to m")
        self.assertTrue(decision.rule)
        self.assertTrue(decision.reason)
        self.assertIn("units", str(decision))
        self.assertGreater(decision.confidence, 0.0)

    def test_log_contains_the_request_and_the_rule(self):
        router = Router()
        router.decide("12 km to m")
        router.decide("solve x = 2")
        log = router.log()
        self.assertIn("12 km to m", log)
        self.assertIn("unit-conversion", log)
        self.assertIn("symbolic-algebra", log)

    def test_strip_lead_in_leaves_the_expression(self):
        self.assertEqual(strip_lead_in("what is 2 + 2?"), "2 + 2")
        self.assertEqual(strip_lead_in("calculate 3 * 4"), "3 * 4")


class TestFrontGate(unittest.TestCase):
    """The Phase 5 gate: math produces a *verified* answer, decisions are readable."""

    def setUp(self):
        self.front = Front()

    def test_math_task_produces_a_verified_answer(self):
        outcome = self.front.handle("what is 7/8 + 3/8")
        self.assertIs(outcome.status, ToolStatus.OK)
        answer = self.front.workspace.answer()
        self.assertIsNotNone(answer, "an arithmetic answer must reach the workspace")
        self.assertIs(answer.provenance.verification, Verification.VERIFIED)
        self.assertIn("exact rationals agree", answer.provenance.detail)
        self.assertEqual(answer.value, "1.25")

    def test_decision_is_written_to_the_workspace_and_is_readable(self):
        self.front.handle("what is 7/8 + 3/8")
        decisions = self.front.workspace.entries("decision")
        self.assertEqual(len(decisions), 1)
        self.assertIn("arithmetic", decisions[0].content)
        self.assertIn("arithmetic-expression", decisions[0].content)
        self.assertEqual(decisions[0].value["route"], "arithmetic")
        log = self.front.router.log()
        self.assertIn("what is 7/8 + 3/8", log)
        self.assertIn("arithmetic-expression", log)

    def test_workspace_records_the_request_first_and_the_answer_last(self):
        self.front.handle("12 km to m")
        kinds = [entry.kind for entry in self.front.workspace]
        self.assertEqual(kinds[0], "request")
        self.assertEqual(kinds[-1], "answer")
        self.assertIn("conversion", kinds)

    def test_refusal_is_a_note_not_an_answer(self):
        outcome = self.front.handle("10 / 0")
        self.assertIs(outcome.status, ToolStatus.REFUSED)
        self.assertIsNone(self.front.workspace.answer())
        notes = self.front.workspace.entries("note")
        self.assertTrue(notes)
        self.assertIn("division by zero", notes[-1].content)

    def test_unit_conversion_is_verified(self):
        self.front.handle("12 km to m")
        self.assertIs(
            self.front.workspace.answer().provenance.verification, Verification.VERIFIED
        )

    def test_code_route_does_not_fabricate_an_answer(self):
        outcome = self.front.handle("run this python: print(1)")
        self.assertIs(outcome.status, ToolStatus.UNAVAILABLE)
        self.assertIsNone(outcome.value)
        self.assertIsNone(self.front.workspace.answer())
        self.assertIn("no sandbox", outcome.detail)

    def test_direct_route_does_not_fabricate_an_answer(self):
        outcome = self.front.handle("hello vera")
        self.assertIs(outcome.status, ToolStatus.UNAVAILABLE)
        self.assertIsNone(self.front.workspace.answer())
        self.assertIn("not loaded", outcome.detail)

    def test_curriculum_route_cites_and_does_not_claim_verification(self):
        outcome = self.front.handle("which lesson teaches place value")
        self.assertIs(outcome.status, ToolStatus.OK)
        citations = self.front.workspace.entries("citation")
        self.assertTrue(citations)
        for entry in citations:
            self.assertEqual(len(entry.provenance.citations), 1)
            self.assertIn("#L", entry.provenance.citations[0])
        answer = self.front.workspace.answer()
        self.assertIsNotNone(answer)
        self.assertIs(answer.provenance.verification, Verification.UNVERIFIED)

    def test_curriculum_miss_is_recorded_not_dropped(self):
        # A word the corpus has never seen, phrased as a question so the router
        # still sends it to the curriculum tool rather than to the model.
        outcome = self.front.handle("what is a zorblax?")
        self.assertIs(outcome.status, ToolStatus.OK)
        self.assertEqual(outcome.value, [])
        notes = self.front.workspace.entries("note")
        self.assertTrue(notes)
        self.assertIn("no passage matched", notes[-1].content)

    def test_same_request_gives_the_same_answer(self):
        first = self.front.handle("what is 7/8 + 3/8").value
        second = Front().handle("what is 7/8 + 3/8").value
        self.assertEqual(first, second)


class TestWorkspaceContract(unittest.TestCase):
    def test_entry_without_provenance_source_is_refused(self):
        workspace = Workspace()
        with self.assertRaises(DataContractError):
            workspace.add(
                "answer", "42", provenance=Provenance(source="", method="guess")
            )

    def test_verified_entry_must_state_its_check(self):
        workspace = Workspace()
        with self.assertRaises(DataContractError):
            workspace.add(
                "answer",
                "42",
                provenance=Provenance(
                    source="tool", method="exact", verification=Verification.VERIFIED, detail=""
                ),
            )

    def test_verified_entry_with_a_check_is_accepted(self):
        workspace = Workspace()
        entry = workspace.add(
            "answer",
            "42",
            provenance=Provenance(
                source="tool",
                method="exact",
                verification=Verification.VERIFIED,
                detail="recomputed two ways",
            ),
        )
        self.assertIn(entry, workspace.verified())

    def test_empty_content_is_refused(self):
        workspace = Workspace()
        with self.assertRaises(DataContractError):
            workspace.add("note", "  ", provenance=Provenance(source="test", method="unit"))

    def test_capacity_drops_oldest_and_counts_them(self):
        workspace = Workspace(capacity=3)
        for index in range(5):
            workspace.add(
                "note", f"n{index}", provenance=Provenance(source="test", method="unit")
            )
        self.assertEqual(len(workspace), 3)
        self.assertEqual(workspace.dropped, 2)
        self.assertEqual([entry.content for entry in workspace], ["n2", "n3", "n4"])

    def test_unverified_answers_are_surfaced(self):
        workspace = Workspace()
        workspace.add(
            "answer",
            "unguarded claim",
            provenance=Provenance(source="model", method="generation"),
        )
        self.assertEqual(len(workspace.unverified_answers()), 1)

    def test_render_includes_provenance_and_check(self):
        workspace = Workspace()
        workspace.add(
            "answer",
            "42",
            provenance=Provenance(
                source="tool",
                method="exact",
                verification=Verification.VERIFIED,
                detail="two paths agreed",
            ),
        )
        rendered = workspace.render()
        self.assertIn("verified", rendered)
        self.assertIn("source=tool", rendered)
        self.assertIn("two paths agreed", rendered)


class TestContractsAreTyped(unittest.TestCase):
    def test_tool_outcome_serialises_without_losing_verification(self):
        outcome = ToolOutcome(
            status=ToolStatus.OK,
            value="4",
            detail="2+2",
            provenance=Provenance(
                source="tool", method="exact", verification=Verification.VERIFIED, detail="checked"
            ),
        )
        payload = outcome.to_dict()
        self.assertEqual(payload["provenance"]["verification"], "verified")
        self.assertTrue(outcome.ok)

    def test_route_covers_every_tool(self):
        names = {route.value for route in Route}
        self.assertEqual(
            names, {"arithmetic", "symbolic", "units", "curriculum", "code", "direct"}
        )


if __name__ == "__main__":
    unittest.main()
