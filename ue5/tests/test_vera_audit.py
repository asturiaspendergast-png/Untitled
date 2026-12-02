from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "ue5" / "tools"))

import audit_vera  # noqa: E402


class VeraAuditTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.report, cls.document = audit_vera.build()
        cls.facts = cls.report["facts"]
        cls.checklist = cls.report["checklist"]

    # ------------------------------------------------------------- generated
    def test_generated_files_are_current(self) -> None:
        self.assertEqual(
            audit_vera.CHECKLIST.read_text(encoding="utf-8"),
            audit_vera.encode(self.report),
            "vera_rebuild_checklist.json is stale; run audit_vera.py --write",
        )
        self.assertEqual(
            audit_vera.DOCUMENT.read_text(encoding="utf-8"),
            self.document,
            "VERA_REBUILD.md is stale; run audit_vera.py --write",
        )

    def test_output_is_deterministic(self) -> None:
        again, document = audit_vera.build()
        self.assertEqual(audit_vera.encode(again), audit_vera.encode(self.report))
        self.assertEqual(document, self.document)

    # ----------------------------------------------------------------- facts
    def test_source_hash_matches_the_staged_manifest(self) -> None:
        manifest = json.loads((ROOT / "ue5" / "asset_manifest.json").read_text(encoding="utf-8"))
        vera = {source["id"]: source for source in manifest["sources"]}["vera_sorceress_legacy"]
        self.assertEqual(self.facts["sha256"], vera["sha256"])
        self.assertEqual(self.facts["bytes"], vera["bytes"])

    def test_measured_counts_are_the_audited_ones(self) -> None:
        counts = self.facts["counts"]
        self.assertEqual(counts["bones"], 39)
        self.assertEqual(counts["mesh_parts"], 514)
        self.assertEqual(counts["primitives"], 514)
        self.assertEqual(counts["materials"], 33)
        self.assertEqual(counts["images"], 0)
        self.assertEqual(counts["textures"], 0)
        self.assertEqual(counts["animations"], 4)
        self.assertEqual(counts["vertices"], 24778)
        self.assertEqual(counts["triangles"], 47076)

    def test_bone_contract_and_rig_gaps(self) -> None:
        skeleton = self.facts["skeleton"]
        self.assertEqual(skeleton["root"], "RigRoot")
        self.assertEqual(len(set(skeleton["names"])), 39)
        self.assertEqual(skeleton["unweighted"], ["RigRoot"])
        self.assertEqual(len(skeleton["face_bones"]), 7)
        self.assertEqual(len(skeleton["finger_bones"]), 10)
        self.assertEqual(skeleton["cloth_bones"], [])
        self.assertEqual(skeleton["non_unit_scale"], [])
        self.assertEqual(skeleton["prop_bones"], ["Staff", "StaffTop"])

    def test_uvs_are_present_but_overlapping(self) -> None:
        uvs = self.facts["uvs"]
        self.assertEqual(uvs["sets"], ["TEXCOORD_0"])
        self.assertEqual(uvs["parts_spanning_unit_square"], 514)
        self.assertEqual(uvs["overlapping_parts"], 514)
        self.assertEqual(uvs["flat_parts"], 0)
        self.assertFalse(uvs["tangents"])
        self.assertFalse(uvs["vertex_colors"])

    def test_weights_are_normalised_procedural_and_four_bone(self) -> None:
        weights = self.facts["weights"]
        self.assertEqual(weights["sum_errors"], 0)
        self.assertEqual(weights["zero_weight_vertices"], 0)
        self.assertEqual(weights["max_influences"], 4)
        self.assertEqual(weights["primitives_with_skin"], 514)
        self.assertIn("procedural", weights["method"])
        self.assertGreater(weights["single_influence_ratio"], 0.5)
        self.assertEqual(weights["cross_side_parts"], [])

    def test_materials_are_flat_and_contain_duplicate_names(self) -> None:
        materials = self.facts["materials"]
        self.assertEqual(materials["slots"], 33)
        self.assertEqual(materials["textured"], 0)
        self.assertEqual(len(materials["duplicate_names"]), 4)
        self.assertEqual(materials["unused"], [])
        self.assertEqual(len(materials["emissive"]), 8)

    def test_animations_are_one_second_rotation_stubs(self) -> None:
        animations = self.facts["animations"]
        self.assertEqual([entry["name"] for entry in animations], ["Cast", "Idle", "Run", "Walk"])
        for entry in animations:
            self.assertEqual(entry["seconds"], 1.0)
            self.assertEqual(entry["keys"], 3)
            self.assertEqual(entry["paths"], {"rotation": entry["channels"]})
            self.assertLess(entry["bone_coverage"], 0.5)
        self.assertFalse(self.facts["animation_summary"]["root_motion"])

    def test_cloth_is_absent_and_garments_are_torso_weighted(self) -> None:
        cloth = self.facts["cloth"]
        self.assertFalse(cloth["solver"])
        self.assertEqual(cloth["bones"], [])
        self.assertEqual(cloth["parts_named_cloth"], 0)
        skirt = cloth["garments"]["skirt"]
        self.assertEqual((skirt["parts"], skirt["vertices"]), (124, 2132))
        self.assertTrue({"Pelvis", "Hip_L", "Hip_R"} <= {entry["bone"] for entry in skirt["bones"]})
        cape = cloth["garments"]["cape"]
        self.assertEqual((cape["parts"], cape["vertices"]), (66, 1134))
        self.assertTrue({"Spine", "Chest", "Pelvis"} <= {entry["bone"] for entry in cape["bones"]})

    def test_geometry_is_z_up_with_a_feet_offset(self) -> None:
        scene = self.facts["scene"]
        self.assertEqual(scene["height_axis"], "Z")
        self.assertAlmostEqual(scene["size"][2], 1.92, places=2)
        self.assertAlmostEqual(scene["feet_z"], 0.02, places=2)
        self.assertNotEqual(scene["x_center_offset"], 0.0)

    # ------------------------------------------------------------- checklist
    def test_every_part_is_classified(self) -> None:
        groups = self.facts["mesh_parts"]["groups"]
        self.assertNotIn("other", groups)
        self.assertEqual(sum(entry["parts"] for entry in groups.values()), 514)

    def test_checklist_covers_every_required_area(self) -> None:
        categories = [block["id"] for block in self.checklist["categories"]]
        self.assertEqual(
            categories,
            ["bones", "mesh_parts", "materials", "uvs", "weights", "animations", "cloth", "pipeline"],
        )
        required = {"bones", "mesh_parts", "materials", "uvs", "weights", "animations", "cloth"}
        self.assertTrue(required <= set(categories))

    def test_checklist_items_are_complete_and_unique(self) -> None:
        items = [entry for block in self.checklist["categories"] for entry in block["items"]]
        self.assertEqual(len(items), self.checklist["summary"]["items"])
        self.assertEqual(len({entry["id"] for entry in items}), len(items))
        for entry in items:
            self.assertIn(entry["state"], {"open", "verified"})
            self.assertIn(entry["priority"], {"P0", "P1", "P2"})
            self.assertTrue(entry["fact"].strip(), entry["id"])
            self.assertTrue(entry["action"].strip(), entry["id"])
            self.assertTrue(entry["acceptance"]["metric"].strip(), entry["id"])
            self.assertIn(entry["acceptance"]["op"], {"==", ">=", "<=", "contains"})
            self.assertIsInstance(entry["blocking"], bool)

    def test_checklist_counts_match_the_facts(self) -> None:
        summary = self.checklist["summary"]
        self.assertEqual(summary["items"], 50)
        self.assertEqual(summary["open"] + summary["verified"], summary["items"])
        self.assertEqual(sum(block["count"] for block in self.checklist["categories"]), summary["items"])
        by_priority = sum(summary["by_priority"].values())
        self.assertEqual(by_priority, summary["items"])
        self.assertEqual(sum(summary["by_owner"].values()), summary["items"])

    def test_cloth_items_refuse_a_cloth_claim(self) -> None:
        cloth = next(block for block in self.checklist["categories"] if block["id"] == "cloth")
        text = " ".join(f"{entry['title']} {entry['action']}" for entry in cloth["items"]).lower()
        self.assertIn("bone-driven", text)
        self.assertIn("solver", text)
        check = next(entry for entry in cloth["items"] if entry["id"] == "CLOTH-01")
        self.assertEqual(check["acceptance"], {"metric": "cloth.solver", "op": "==", "target": False})

    def test_document_mentions_every_checklist_item(self) -> None:
        for block in self.checklist["categories"]:
            for entry in block["items"]:
                self.assertIn(entry["id"], self.document, entry["id"])

    def test_document_states_no_rebuild_was_run(self) -> None:
        self.assertIn("No Blender or UE5 run exists", self.document)
        self.assertIn("Do not edit this file by hand", self.document)


if __name__ == "__main__":
    unittest.main()
