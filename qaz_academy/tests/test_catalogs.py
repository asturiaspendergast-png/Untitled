"""Tests — the four-catalog projection must be complete and referentially sound."""
from __future__ import annotations

import copy
import json
import unittest

from qaz_academy import load_catalog
from qaz_academy.catalogs import (
    CATALOG_NAMES,
    EDGE_TYPES,
    build_catalogs,
    format_catalogs,
    validate_catalogs,
)


class TestFourCatalogProjection(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.catalogs = build_catalogs(cls.academy)

    def test_four_catalogs_cover_every_lesson_and_module(self):
        stats = self.catalogs.stats()
        self.assertEqual(stats["knowledge"], 374)
        self.assertEqual(stats["skills"], 374)
        self.assertEqual(stats["methods"], 121)
        self.assertEqual(stats["roadmaps"], 4)
        self.assertEqual(stats["nodes"], 873)
        self.assertEqual(
            [item["id"] for item in self.catalogs.roadmaps],
            ["R-languages", "R-programming", "R-mathematics", "R-science"],
        )

    def test_every_skill_has_exactly_one_knowledge_node(self):
        lesson_ids = [item.id for item in self.academy.lessons()]
        knowledge_lessons = [item["lesson"] for item in self.catalogs.knowledge]
        self.assertEqual(knowledge_lessons, lesson_ids)
        self.assertEqual(len(set(knowledge_lessons)), len(knowledge_lessons))
        for skill in self.catalogs.skills:
            knowledge = [
                item for item in self.catalogs.knowledge
                if item["id"] == skill["knowledge"]
            ]
            self.assertEqual(len(knowledge), 1)
            self.assertEqual(knowledge[0]["lesson"], skill["id"])

    def test_every_method_owns_its_module_skills_once(self):
        self.assertEqual(
            sum(len(item["skills"]) for item in self.catalogs.methods),
            len(self.catalogs.skills),
        )
        owners: list[str] = []
        for method in self.catalogs.methods:
            owners.extend(method["skills"])
        self.assertEqual(len(owners), len(set(owners)))

    def test_every_roadmap_covers_its_modules_and_skills_once(self):
        modules = [module for item in self.catalogs.roadmaps for module in item["modules"]]
        skills = [skill for item in self.catalogs.roadmaps for skill in item["skills"]]
        self.assertEqual(len(modules), 121)
        self.assertEqual(len(set(modules)), 121)
        self.assertEqual(len(skills), 374)
        self.assertEqual(len(set(skills)), 374)

    def test_typed_edges_resolve_and_match_their_fields(self):
        edge_types = {edge["kind"] for edge in self.catalogs.edges}
        self.assertLessEqual(edge_types, set(EDGE_TYPES))
        requires = {
            (edge["from"], edge["to"])
            for edge in self.catalogs.edges
            if edge["kind"] == "requires"
        }
        expected_requires = {
            (prerequisite, skill["id"])
            for skill in self.catalogs.skills
            for prerequisite in skill["prerequisites"]
        }
        self.assertEqual(requires, expected_requires)
        applies = {
            (edge["from"], edge["to"])
            for edge in self.catalogs.edges
            if edge["kind"] == "applies"
        }
        expected_applies = {
            (skill["id"], skill["knowledge"]) for skill in self.catalogs.skills
        }
        expected_applies |= {
            (method["id"], skill)
            for method in self.catalogs.methods
            for skill in method["skills"]
        }
        self.assertEqual(applies, expected_applies)
        self.assertEqual(
            sum(1 for edge in self.catalogs.edges if edge["kind"] == "recommends"),
            0,
        )

    def test_integrity_gate_is_empty(self):
        self.assertEqual(validate_catalogs(self.catalogs), [])

    def test_projection_is_deterministic(self):
        again = build_catalogs(self.academy)
        self.assertEqual(again.to_dict(), self.catalogs.to_dict())

    def test_projection_is_json_and_has_no_duplicate_ids(self):
        payload = json.loads(json.dumps(self.catalogs.to_dict()))
        ids = [
            node["id"]
            for name in CATALOG_NAMES
            for node in payload[name]
        ]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertEqual(payload["schema"], 1)
        self.assertEqual(payload["source_version"], "5.2.0")

    def test_format_reports_zero_integrity_errors(self):
        text = format_catalogs(self.catalogs)
        self.assertIn("374 knowledge", text)
        self.assertIn("121 methods", text)
        self.assertIn("4 roadmaps", text)
        self.assertIn("integrity: 0 error(s)", text)


class TestCatalogIntegrityFailures(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.base = build_catalogs(load_catalog())

    def codes(self, catalogs):
        return {issue.code for issue in validate_catalogs(catalogs)}

    def test_duplicate_id_is_refused(self):
        catalogs = copy.deepcopy(self.base)
        catalogs.skills.append(copy.deepcopy(catalogs.skills[0]))
        self.assertIn("catalog.duplicate_id", self.codes(catalogs))

    def test_unknown_edge_endpoint_is_refused(self):
        catalogs = copy.deepcopy(self.base)
        catalogs.edges.append(
            {"from": "MISSING", "to": catalogs.skills[0]["id"], "kind": "requires"}
        )
        self.assertIn("catalog.edge_endpoint", self.codes(catalogs))

    def test_unknown_edge_type_is_refused(self):
        catalogs = copy.deepcopy(self.base)
        catalogs.edges.append(
            {
                "from": catalogs.skills[0]["id"],
                "to": catalogs.skills[1]["id"],
                "kind": "contains",
            }
        )
        self.assertIn("catalog.edge_type", self.codes(catalogs))

    def test_missing_knowledge_reference_is_refused(self):
        catalogs = copy.deepcopy(self.base)
        catalogs.skills[0]["knowledge"] = "K-MISSING"
        self.assertIn("catalog.skill_knowledge", self.codes(catalogs))

    def test_requires_cycle_is_refused(self):
        catalogs = copy.deepcopy(self.base)
        first, second = catalogs.skills[0], catalogs.skills[1]
        first["prerequisites"] = [second["id"]]
        second["prerequisites"] = [first["id"]]
        kept = [
            edge for edge in catalogs.edges
            if edge["kind"] != "requires"
            or first["id"] not in {edge["from"], edge["to"]}
            and second["id"] not in {edge["from"], edge["to"]}
        ]
        kept.extend(
            [
                {"from": second["id"], "to": first["id"], "kind": "requires"},
                {"from": first["id"], "to": second["id"], "kind": "requires"},
            ]
        )
        catalogs.edges = kept
        self.assertIn("catalog.edge_cycle", self.codes(catalogs))

    def test_recommends_is_a_valid_reserved_type(self):
        catalogs = copy.deepcopy(self.base)
        catalogs.edges.append(
            {
                "from": catalogs.skills[0]["id"],
                "to": catalogs.skills[1]["id"],
                "kind": "recommends",
            }
        )
        self.assertNotIn("catalog.edge_type", self.codes(catalogs))
        self.assertEqual(self.base.stats()["edge_types"]["recommends"], 0)
        self.assertEqual(catalogs.stats()["edge_types"]["recommends"], 1)


if __name__ == "__main__":
    unittest.main()
