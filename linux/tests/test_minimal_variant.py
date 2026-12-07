from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import minimal_variant  # noqa: E402


class MinimalVariantTests(unittest.TestCase):
    def test_proposal_is_consistent_with_the_package_policy(self) -> None:
        self.assertEqual(minimal_variant.check(), [])
        result = minimal_variant.report()
        self.assertEqual(result["edition"], "gnome")
        self.assertEqual(result["ram_mb"], 2048)
        self.assertEqual(result["disk_gb"], 8)
        self.assertEqual(result["base_packages"], 71)
        self.assertEqual(result["removed"], 5)
        self.assertEqual(result["remaining"], 66)
        self.assertEqual(result["protected"], 9)
        self.assertEqual(result["added"], 0)

    def test_protected_package_cannot_be_removed(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            path = Path(temporary) / "minimal-variant.json"
            data = json.loads(minimal_variant.PROPOSAL.read_text(encoding="utf-8"))
            data["packages"]["removed"].append("python3")
            path.write_text(json.dumps(data), encoding="utf-8")
            errors = minimal_variant.check(path)
        self.assertTrue(any("protected" in error for error in errors))

    def test_unknown_removal_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            path = Path(temporary) / "minimal-variant.json"
            data = json.loads(minimal_variant.PROPOSAL.read_text(encoding="utf-8"))
            data["packages"]["removed"].append("not-a-real-package")
            path.write_text(json.dumps(data), encoding="utf-8")
            errors = minimal_variant.check(path)
        self.assertTrue(any("not in any package list" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
