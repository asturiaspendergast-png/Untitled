from __future__ import annotations

import json
import struct
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "ue5" / "tools"))

import ue_import_vera  # noqa: E402
import ue_verify_vera_import  # noqa: E402
import vera_import_contract as contract  # noqa: E402

VERA_39 = ROOT / "vera_bishop" / "limbs" / "godot_project" / "assets" / "characters" / "vera_sorceress.glb"
IMPORT_SCRIPT = ROOT / "ue5" / "tools" / "ue_import_vera.py"
VERIFY_SCRIPT = ROOT / "ue5" / "tools" / "ue_verify_vera_import.py"


def write_glb(path: Path, bones: list[str], parents: dict[str, str], *,
              with_skin: bool = True) -> Path:
    """A minimal GLB with just enough structure for the preflight to read.

    No buffers: this is a contract fixture, not an importable character.
    """
    nodes: list[dict] = [{"name": "world", "children": []}]
    index_of: dict[str, int] = {}
    children: dict[str, list[str]] = {bone: [] for bone in bones}
    for bone, parent in parents.items():
        if parent in children:
            children[parent].append(bone)
    for bone in bones:
        index_of[bone] = len(nodes)
        nodes.append({"name": bone, "children": []})
    for bone in bones:
        parent = parents.get(bone)
        if parent and parent in index_of:
            nodes[index_of[parent]]["children"].append(index_of[bone])
    if bones:
        nodes[0]["children"].append(index_of[bones[0]])

    document: dict = {
        "asset": {"version": "2.0", "generator": "test fixture"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": nodes,
        "meshes": [{"name": "part", "primitives": [{"attributes": {}, "material": 0}]}],
        "materials": [{"name": "M_test"}],
    }
    if with_skin:
        document["skins"] = [{
            "name": "VeraTest",
            "skeleton": index_of[bones[0]],
            "joints": [index_of[bone] for bone in bones],
        }]

    encoded = json.dumps(document).encode("utf-8")
    encoded += b" " * ((4 - len(encoded) % 4) % 4)
    total = 12 + 8 + len(encoded)
    path.write_bytes(struct.pack("<4sII", b"glTF", 2, total)
                     + struct.pack("<II", len(encoded), 0x4E4F534A) + encoded)
    return path


def synthetic_contract_bones() -> tuple[list[str], dict[str, str]]:
    loaded = contract.load_contract()
    parents = {bone: "RigRoot" for bone in loaded.bones if bone != "RigRoot"}
    parents.update(loaded.parents)
    return list(loaded.bones), parents


class ContractTests(unittest.TestCase):
    def test_contract_is_the_python_driver_contract(self) -> None:
        loaded = contract.load_contract()
        self.assertEqual(len(loaded.bones), 49)
        self.assertEqual(len(loaded.additions), 10)
        self.assertEqual(len(set(loaded.bones)), 49)
        self.assertEqual(set(loaded.additions), set(loaded.parents))
        self.assertEqual(loaded.bones[0], "RigRoot")
        for bone in ("Clavicle_L", "Skirt_L_0", "Skirt_R_3"):
            self.assertIn(bone, loaded.additions)

    def test_real_39_bone_glb_has_the_measured_shape(self) -> None:
        facts = contract.glb_facts(VERA_39)
        self.assertEqual(len(facts["bones"]), 39)
        self.assertEqual(facts["meshes"], 514)
        self.assertEqual(facts["primitives"], 514)
        self.assertEqual(len(facts["materials"]), 33)
        self.assertEqual(facts["images"], 0)
        self.assertEqual(len(facts["animations"]), 4)
        self.assertEqual(facts["sha256"],
                         "70e068180235aeb093bc3687c38768f55da3de60461e6580ad819258c5f44d0e")

    def test_real_39_bone_parent_graph(self) -> None:
        parents = contract.glb_facts(VERA_39)["bone_parents"]
        self.assertIsNone(parents["RigRoot"])
        self.assertEqual(parents["Pelvis"], "RigRoot")
        self.assertEqual(parents["Shoulder_L"], "Chest")
        self.assertEqual(parents["Skirt_L_0"] if "Skirt_L_0" in parents else "absent", "absent")

    def test_real_39_bone_glb_fails_only_on_the_ten_additions(self) -> None:
        facts = contract.glb_facts(VERA_39)
        problems = " ".join(contract.contract_problems(facts))
        self.assertIn("bone count is 39, expected 49", problems)
        self.assertIn("missing 10 bone(s)", problems)
        for bone in contract.load_contract().additions:
            self.assertIn(bone, problems)

    def test_synthetic_49_bone_glb_passes_contract_and_parents(self) -> None:
        bones, parents = synthetic_contract_bones()
        with tempfile.TemporaryDirectory() as directory:
            path = write_glb(Path(directory) / "vera49.glb", bones, parents)
            facts = contract.glb_facts(path)
            self.assertEqual(len(facts["bones"]), 49)
            self.assertEqual(contract.contract_problems(facts), [])
            self.assertEqual(contract.parent_problems(facts), [])

    def test_wrong_parent_is_reported(self) -> None:
        bones, parents = synthetic_contract_bones()
        parents = dict(parents)
        parents["Clavicle_L"] = "Shoulder_L"  # clavicle hanging off the arm
        with tempfile.TemporaryDirectory() as directory:
            path = write_glb(Path(directory) / "vera49_bad_parent.glb", bones, parents)
            problems = contract.parent_problems(contract.glb_facts(path))
        self.assertTrue(problems)
        self.assertIn("Clavicle_L parent is 'Shoulder_L', expected 'Chest'", problems[0])

    def test_duplicate_and_extra_bones_are_reported(self) -> None:
        loaded = contract.load_contract()
        facts = {
            "bones": list(loaded.bones) + ["Extra_Bone"],
            "bone_parents": {},
            "meshes": 1,
            "primitives": 1,
        }
        problems = contract.contract_problems(facts)
        joined = " ".join(problems)
        self.assertIn("bone count is 50", joined)
        self.assertIn("Extra_Bone", joined)

    def test_glb_without_skin_is_a_clear_error(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            path = write_glb(Path(directory) / "noskin.glb", ["RigRoot"], {}, with_skin=False)
            with self.assertRaises(contract.ContractError) as caught:
                contract.glb_facts(path)
        self.assertIn("no skin", str(caught.exception))

    def test_truncated_glb_is_a_clear_error(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "truncated.glb"
            path.write_bytes(struct.pack("<4sII", b"glTF", 2, 40))
            with self.assertRaises(contract.ContractError) as caught:
                contract.glb_facts(path)
        self.assertIn("declared length", str(caught.exception))

    def test_corrupt_json_chunk_is_a_clear_error(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "corrupt.glb"
            chunk = b'{not json}'
            path.write_bytes(
                struct.pack("<4sII", b"glTF", 2, 12 + 8 + len(chunk))
                + struct.pack("<II", len(chunk), 0x4E4F534A) + chunk
            )
            with self.assertRaises(contract.ContractError) as caught:
                contract.glb_facts(path)
        self.assertIn("unreadable GLB JSON", str(caught.exception))


class PreflightTests(unittest.TestCase):
    def test_preflight_accepts_a_conforming_asset(self) -> None:
        bones, parents = synthetic_contract_bones()
        with tempfile.TemporaryDirectory() as directory:
            source = write_glb(Path(directory) / "vera49.glb", bones, parents)
            problems, warnings, facts = ue_import_vera.preflight(source)
            self.assertEqual(problems, [])
            self.assertEqual(facts["bones"][0], "RigRoot")
            self.assertEqual(facts["meshes"], 1)
            self.assertIsInstance(warnings, list)

    def test_preflight_rejects_the_39_bone_asset(self) -> None:
        problems, warnings, facts = ue_import_vera.preflight(VERA_39)
        self.assertTrue(problems)
        self.assertIn("missing 10 bone(s)", " ".join(problems))
        self.assertEqual(len(facts["bones"]), 39)
        self.assertTrue(any("Phase 2" in warning for warning in warnings))

    def test_preflight_rejects_a_missing_file(self) -> None:
        problems, _warnings, facts = ue_import_vera.preflight(ROOT / "does_not_exist.glb")
        self.assertTrue(problems)
        self.assertIn("not found", problems[0])
        self.assertIsNone(facts)

    def test_preflight_cli_exit_codes_and_messages(self) -> None:
        bones, parents = synthetic_contract_bones()
        with tempfile.TemporaryDirectory() as directory:
            temp = Path(directory)
            source = write_glb(temp / "vera49.glb", bones, parents)
            good = subprocess.run(
                [sys.executable, str(IMPORT_SCRIPT), "--preflight-only",
                 "--source", str(source), "--report", str(temp / "ok.json")],
                capture_output=True, text=True,
            )
            self.assertEqual(good.returncode, 0, good.stderr)
            self.assertIn("PREFLIGHT OK bones=49", good.stdout)
            report = json.loads((temp / "ok.json").read_text(encoding="utf-8"))
            self.assertEqual(report["status"], "preflight_ok")
            self.assertEqual(report["facts"]["bones"], 49)

            bad = subprocess.run(
                [sys.executable, str(IMPORT_SCRIPT), "--preflight-only",
                 "--source", str(VERA_39), "--report", str(temp / "bad.json")],
                capture_output=True, text=True,
            )
            self.assertEqual(bad.returncode, 2)
            self.assertIn("FAIL preflight rejected", bad.stderr)
            self.assertIn("missing 10 bone(s)", bad.stderr)
            self.assertIn("fix:", bad.stderr)
            self.assertIn("scripts/vera_detail_49_blender.py", bad.stderr)
            failed = json.loads((temp / "bad.json").read_text(encoding="utf-8"))
            self.assertEqual(failed["status"], "preflight_failed")

    def test_import_script_help_works_without_unreal(self) -> None:
        result = subprocess.run([sys.executable, str(IMPORT_SCRIPT), "--help"],
                                capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("--preflight-only", result.stdout)

    def test_verify_script_help_works_without_unreal(self) -> None:
        result = subprocess.run([sys.executable, str(VERIFY_SCRIPT), "--help"],
                                capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("--expect-skeleton", result.stdout)

    def test_import_without_editor_explains_itself(self) -> None:
        bones, parents = synthetic_contract_bones()
        with tempfile.TemporaryDirectory() as directory:
            temp = Path(directory)
            source = write_glb(temp / "vera49.glb", bones, parents)
            result = subprocess.run(
                [sys.executable, str(IMPORT_SCRIPT), "--source", str(source),
                 "--report", str(temp / "editor.json")],
                capture_output=True, text=True,
            )
            self.assertEqual(result.returncode, 2)
            self.assertIn("cannot import without Unreal", result.stderr)
            self.assertIn("UnrealEditor", result.stderr)


class BoneComparisonTests(unittest.TestCase):
    def test_identical_skeletons_pass(self) -> None:
        parents = {"RigRoot": None, "Pelvis": "RigRoot"}
        summary = ue_verify_vera_import.summarise_bones(
            ["RigRoot", "Pelvis"], ["RigRoot", "Pelvis"], parents, dict(parents))
        self.assertTrue(summary["count_matches"])
        self.assertEqual(summary["missing"], [])
        self.assertEqual(summary["extra"], [])
        self.assertEqual(summary["parent_mismatches"], {})

    def test_missing_extra_and_parent_mismatch_are_reported(self) -> None:
        expected_parents = {"RigRoot": None, "Pelvis": "RigRoot", "Shoulder_L": "Clavicle_L"}
        actual_parents = {"RigRoot": None, "Pelvis": "Hips", "Shoulder_L": "Chest"}
        summary = ue_verify_vera_import.summarise_bones(
            ["RigRoot", "Pelvis", "Shoulder_L", "Skirt_L_0"],
            ["RigRoot", "Pelvis", "Shoulder_L"],
            expected_parents, actual_parents,
        )
        self.assertFalse(summary["count_matches"])
        self.assertEqual(summary["missing"], ["Skirt_L_0"])
        self.assertIn("Pelvis", summary["parent_mismatches"])
        self.assertEqual(summary["parent_mismatches"]["Shoulder_L"]["expected"], "Clavicle_L")
        self.assertEqual(summary["parent_mismatches"]["Shoulder_L"]["actual"], "Chest")

    def test_duplicate_bones_are_reported(self) -> None:
        summary = ue_verify_vera_import.summarise_bones(
            ["RigRoot", "Pelvis"], ["RigRoot", "Pelvis", "Pelvis"],
            {"RigRoot": None}, {"RigRoot": None},
        )
        self.assertEqual(summary["duplicates"], ["Pelvis"])

    def test_engine_binding_falls_through_to_the_working_call(self) -> None:
        def old_binding() -> int:
            raise TypeError("wrong signature")

        self.assertEqual(ue_verify_vera_import._first([old_binding, lambda: 49]), 49)
        with self.assertRaises(RuntimeError) as caught:
            ue_verify_vera_import._first([old_binding])
        self.assertIn("no usable engine binding", str(caught.exception))
        self.assertIn("wrong signature", str(caught.exception))

    def test_verify_asset_refuses_to_fake_an_engine(self) -> None:
        with self.assertRaises(RuntimeError) as caught:
            ue_verify_vera_import.verify_asset("/Game/Vera/Characters/SKM_Vera_D49", VERA_39)
        self.assertIn("requires the Unreal Editor", str(caught.exception))


if __name__ == "__main__":
    unittest.main()
