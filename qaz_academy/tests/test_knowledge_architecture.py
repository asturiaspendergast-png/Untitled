import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from qaz_academy.catalog import load_catalog
from qaz_academy.domains import load_domains
from qaz_academy.knowledge import (
    CATALOG_NAMES,
    EVIDENCE_CLASSES,
    LIFECYCLE_TRANSITIONS,
    build_knowledge_architecture,
    validate_architecture,
    validate_relationship,
    validate_transition,
)
from qaz_academy.operator import (
    EXPECTED_UNITS,
    FULL_UNITS,
    OperatorCurriculum,
    OperatorError,
    OperatorUnit,
    load_operator,
    operator_graph,
    validate_operator,
)
from qaz_academy.resume import ResumeError, build_resume, format_resume_markdown

ROOT = Path(__file__).resolve().parents[2]


def run(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run(
        [sys.executable, "-m", "qaz_academy", *args],
        cwd=ROOT,
        text=True,
        capture_output=True,
        check=False,
    )


class TestOperatorCurriculum(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.curriculum = load_operator()

    def test_twenty_six_units_in_order(self):
        self.assertEqual(len(self.curriculum.units), EXPECTED_UNITS)
        self.assertEqual(
            [unit.id for unit in self.curriculum.units],
            [f"QAZ-U{index:02d}" for index in range(26)],
        )

    def test_units_00_to_02_are_full_and_rest_are_scaffolds(self):
        for unit in self.curriculum.units:
            if unit.id in FULL_UNITS:
                self.assertEqual(unit.status, "full")
                self.assertEqual(unit.standard, "13-part")
                page = ROOT / "qaz_academy" / "operator" / "units" / f"{unit.id}.md"
                text = page.read_text(encoding="utf-8")
                self.assertIn("## 1. Identity and prerequisite check", text)
                self.assertIn("## 13. Archive and next dependency", text)
            else:
                self.assertEqual(unit.status, "scaffold")
                self.assertEqual(unit.standard, "scaffold")
                page = ROOT / "qaz_academy" / "operator" / "units" / f"{unit.id}.md"
                self.assertNotIn("## 13.", page.read_text(encoding="utf-8"))

    def test_graph_has_no_cycle_and_typed_edges(self):
        graph = operator_graph(self.curriculum)
        self.assertEqual(len(graph["nodes"]), 26)
        self.assertTrue(graph["edges"])
        for edge in graph["edges"]:
            self.assertEqual(edge["type"], "PREREQUISITE")
            self.assertIn(edge["strength"], ("hard", "soft"))
            self.assertTrue(edge["reason"])
        self.assertTrue(any(edge["strength"] == "soft" for edge in graph["edges"]))
        self.assertTrue(any(edge["strength"] == "hard" for edge in graph["edges"]))

    def test_hard_prerequisite_cycle_is_rejected(self):
        units = [unit.to_dict() for unit in self.curriculum.units]
        mutated = [OperatorUnit.from_dict({**item, "hard_prereqs": ["QAZ-U25"] if item["id"] == "QAZ-U00" else item["hard_prereqs"]}) for item in units]
        bad = OperatorCurriculum(schema=1, source="test", note="test", units=mutated)
        errors = validate_operator(bad)
        self.assertTrue(any("cycle" in problem for problem in errors))

    def test_full_unit_downgrade_is_rejected(self):
        units = [unit.to_dict() for unit in self.curriculum.units]
        units[0]["status"] = "scaffold"
        units[0]["standard"] = "scaffold"
        bad = OperatorCurriculum(schema=1, source="test", note="test", units=[OperatorUnit.from_dict(item) for item in units])
        errors = validate_operator(bad)
        self.assertTrue(any("QAZ-U00" in problem and "full 13-part" in problem for problem in errors))

    def test_unknown_unit_page_raises(self):
        result = run("operator", "--unit", "QAZ-U99")
        self.assertEqual(result.returncode, 2)
        self.assertIn("unknown operator unit", result.stderr)


class TestKnowledgeArchitecture(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.domain_map = load_domains(cls.academy)
        cls.payload = build_knowledge_architecture(cls.academy, cls.domain_map)

    def test_ten_separate_catalogs(self):
        self.assertEqual(tuple(self.payload["catalogs"].keys()), CATALOG_NAMES)
        self.assertEqual(self.payload["catalogs"]["knowledge"]["count"], 374)
        self.assertEqual(self.payload["catalogs"]["skill"]["count"], 374)
        self.assertEqual(self.payload["catalogs"]["procedure"]["count"], 121)
        self.assertEqual(self.payload["catalogs"]["competency"]["count"], 12)
        self.assertEqual(self.payload["catalogs"]["method"]["count"], 8)
        self.assertEqual(self.payload["catalogs"]["assessment"]["count"], 8)
        self.assertEqual(self.payload["catalogs"]["resource"]["count"], 47)
        self.assertEqual(self.payload["catalogs"]["event_history"]["records"], [])
        self.assertEqual(validate_architecture(self.payload), [])

    def test_domain_coverage_still_sums_to_224(self):
        totals = [domain["coverage"]["total"] for domain in self.payload["domains"]]
        self.assertEqual(len(totals), 16)
        self.assertEqual(sum(totals), 224)
        self.assertEqual(sum(domain["mapped_subtopics"] for domain in self.payload["domains"]), 121)
        self.assertEqual(sum(domain["unmapped_subtopics"] for domain in self.payload["domains"]), 103)

    def test_matrix_to_catalog_mapping_covers_all_16_domains(self):
        self.assertEqual(len(self.payload["mappings"]["matrix_to_catalog"]), 16)
        for domain in self.payload["domains"]:
            self.assertTrue(domain["mapped_catalog_domains"])

    def test_competencies_link_or_explicit_gap(self):
        statuses = {item["id"]: item["mapping_status"] for item in self.payload["competencies"]}
        self.assertEqual(len(statuses), 12)
        self.assertEqual(sum(1 for value in statuses.values() if value == "gap"), 1)
        for item in self.payload["competencies"]:
            if item["mapping_status"] == "linked":
                self.assertTrue(item["lesson"])
                self.assertIn(item["lesson"], self.academy.lesson_map())
            else:
                self.assertTrue(item["gap_reason"])

    def test_capability_ledger_is_c0_honest(self):
        ledger = self.payload["capability_ledger"]
        self.assertEqual(len(ledger), 16)
        self.assertTrue(all(record["status"] == "C0" for record in ledger))
        self.assertTrue(all(record["supported_tasks"] == [] for record in ledger))
        self.assertEqual(self.payload["mastery_policy"]["learner_records_committed"], 0)

    def test_legacy_unknown_ids_stay_opaque(self):
        by_id = {node["node_id"]: node for node in self.payload["legacy_nodes"]}
        self.assertEqual(by_id["QAZ-001"]["title"], "Number Sense")
        self.assertIsNone(by_id["QAZ-004"]["title"])
        self.assertEqual(by_id["QAZ-004"]["status"], "opaque-unresolved")
        self.assertIsNone(by_id["QAZ-017"]["title"])
        self.assertEqual(by_id["QAZ-017"]["spec_status"], "unresolved-source-identifier")

    def test_methods_use_only_bishop_evidence_classes(self):
        for method in self.payload["catalogs"]["method"]["records"]:
            self.assertIn(method["evidence_class"], EVIDENCE_CLASSES)

    def test_hard_edge_requires_reason(self):
        problems = validate_relationship({
            "from": "A", "to": "B", "type": "PREREQUISITE", "strength": "hard", "reason": "",
        })
        self.assertTrue(any("reason" in problem for problem in problems))
        self.assertTrue(any("missing required field" in problem for problem in problems))

    def test_relationship_type_and_strength_are_checked(self):
        problems = validate_relationship({
            "from": "A", "to": "B", "type": "FRIENDS_WITH", "strength": "maybe", "reason": "irrelevant text",
        })
        self.assertTrue(any("relationship type" in problem for problem in problems))
        self.assertTrue(any("edge strength" in problem for problem in problems))

    def test_lifecycle_transitions(self):
        self.assertTrue(validate_transition("DRAFT", "REVIEW"))
        self.assertTrue(validate_transition("ACTIVE", "DEPRECATED"))
        self.assertTrue(validate_transition("DEPRECATED", "RESTORED"))
        self.assertFalse(validate_transition("RETIRED", "ACTIVE"))
        self.assertFalse(validate_transition("DRAFT", "ACTIVE"))
        self.assertIn("REVISED", LIFECYCLE_TRANSITIONS["MONITORED"])


class TestResumeExport(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()

    def setUp(self):
        self.valid_mastery = {
            "lesson": "PROG-L1-02-01",
            "level": "M4",
            "capability": "Application",
            "scope": "lesson:PROG-L1-02-01",
            "task": "Write and test a small function with parameters and a return value.",
            "product": "functions.py with three tested functions",
            "verification_test": "pytest output: 5 passed",
            "verification_passed": True,
            "failure_path": "Empty parameter list handled with a clear error",
            "defence": "The function works because each input is bound once. Its scope ends at return. The empty case fails loudly rather than returning a wrong value.",
            "limitation": "Does not cover closure capture.",
            "archive": "archive/programming/PROG-L1-02-01/",
            "mentor": "Mentor name",
            "mentor_decision": "advance",
            "mentor_reason": "Evidence verified and defence answered.",
            "rubric": {"correctness": 3, "reasoning": 3, "evidence": 3, "transfer": 2},
            "assessed_on": "2026-12-22",
        }

    def test_resume_uses_only_recorded_state(self):
        state = {
            "learner_name": "Example Learner",
            "completed": ["PROG-L1-02-01", "PROG-L1-02-01", "QAZ-U00"],
            "mastery": [self.valid_mastery],
        }
        resume = build_resume(self.academy, state)
        self.assertEqual(resume["summary"]["lessons_completed"], 1)
        self.assertEqual(resume["summary"]["operator_units_completed"], 1)
        self.assertEqual(resume["summary"]["mastery_claims"], 1)
        self.assertEqual(resume["mastery_evidence"][0]["level"], "M4")
        markdown = format_resume_markdown(resume)
        self.assertIn("Recorded evidence only", markdown)
        self.assertIn("PROG-L1-02-01", markdown)
        self.assertEqual(resume, build_resume(self.academy, state))

    def test_unknown_completion_is_rejected(self):
        with self.assertRaises(ResumeError):
            build_resume(self.academy, {"completed": ["NO-SUCH-LESSON"]})

    def test_mastery_without_evidence_is_rejected(self):
        with self.assertRaises(ResumeError) as caught:
            build_resume(self.academy, {"mastery": [{"lesson": "PROG-L1-02-01", "level": "M4"}]})
        self.assertTrue(any("product" in problem for problem in caught.exception.issues))

    def test_mastery_without_defence_or_advance_is_rejected(self):
        record = dict(self.valid_mastery)
        record["defence"] = "Too short."
        record["mentor_decision"] = "revise"
        with self.assertRaises(ResumeError) as caught:
            build_resume(self.academy, {"mastery": [record]})
        joined = " ".join(caught.exception.issues)
        self.assertIn("defence", joined)
        self.assertIn("mentor_decision", joined)


class TestNewCLI(unittest.TestCase):
    def test_operator_check(self):
        result = run("operator", "--check")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("26 units", result.stdout)
        self.assertIn("3 full 13-part", result.stdout)
        self.assertIn("0 error(s)", result.stdout)

    def test_operator_unit_full(self):
        result = run("operator", "--unit", "QAZ-U02", "--full")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("Authorization gate", result.stdout)
        self.assertIn("## 13. Archive and next dependency", result.stdout)

    def test_knowledge_check(self):
        result = run("knowledge", "--check")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("knowledge     374", result.stdout)
        self.assertIn("224 total", result.stdout)
        self.assertIn("0 error(s)", result.stdout)

    def test_knowledge_json(self):
        result = run("knowledge", "--json")
        self.assertEqual(result.returncode, 0, result.stderr)
        payload = json.loads(result.stdout)
        self.assertEqual(tuple(payload["catalogs"].keys()), CATALOG_NAMES)

    def test_resume_cli(self):
        with tempfile.TemporaryDirectory() as tmp:
            state = Path(tmp) / "state.json"
            output = Path(tmp) / "resume.md"
            state.write_text(json.dumps({"learner_name": "CLI Learner", "completed": ["PROG-L1-02-01"]}), encoding="utf-8")
            result = run("resume", str(state), "--output", str(output))
            self.assertEqual(result.returncode, 0, result.stderr)
            text = output.read_text(encoding="utf-8")
            self.assertIn("CLI Learner", text)
            self.assertIn("1 / 374", text)

    def test_resume_cli_bad_state_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            state = Path(tmp) / "state.json"
            state.write_text("{not json", encoding="utf-8")
            result = run("resume", str(state))
            self.assertEqual(result.returncode, 2)
            self.assertIn("cannot read learner state", result.stderr)


if __name__ == "__main__":
    unittest.main()
