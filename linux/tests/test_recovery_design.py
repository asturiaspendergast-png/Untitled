from __future__ import annotations

import copy
import json
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import recovery_design  # noqa: E402


class RecoveryDesignTests(unittest.TestCase):
    def setUp(self) -> None:
        self.data = json.loads(recovery_design.POLICY.read_text(encoding="utf-8"))

    def write(self, data: dict) -> Path:
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        path = Path(temporary.name) / "recovery-policy.json"
        path.write_text(json.dumps(data), encoding="utf-8")
        return path

    def test_design_is_complete_and_local_only(self) -> None:
        self.assertEqual(recovery_design.check(), [])
        result = recovery_design.report()
        self.assertEqual(result["restores"], 3)
        self.assertEqual(result["exclusions"], 6)
        self.assertEqual(result["flow"], 7)
        self.assertEqual(result["failures"], 5)
        self.assertEqual(result["not_implemented"], 4)

    def test_bootloader_exclusion_cannot_be_dropped(self) -> None:
        self.data["does_not_restore"] = [
            item
            for item in self.data["does_not_restore"]
            if "bootloader" not in item
        ]
        errors = recovery_design.check(self.write(self.data))
        self.assertTrue(any("bootloader" in error for error in errors))

    def test_url_or_non_string_input_is_rejected(self) -> None:
        cases = (
            ("required", "https://example.invalid/payload.deb"),
            ("optional", "www.example.invalid/state.tar"),
            ("required", 42),
            ("optional", None),
        )
        for field, bad_value in cases:
            with self.subTest(field=field, value=bad_value):
                data = copy.deepcopy(self.data)
                data["inputs"][field] = ["local payload .deb", bad_value]
                errors = recovery_design.check(self.write(data))
                self.assertTrue(
                    any(f"inputs.{field}" in error for error in errors), errors
                )

    def test_network_input_is_rejected(self) -> None:
        self.data["inputs"]["network"] = True
        errors = recovery_design.check(self.write(self.data))
        self.assertTrue(any("network" in error for error in errors))

    def test_missing_rollback_step_is_rejected(self) -> None:
        self.data["flow"] = [
            step for step in self.data["flow"] if "rollback" not in step
        ]
        errors = recovery_design.check(self.write(self.data))
        self.assertTrue(any("rollback" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
