from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import package_ledger  # noqa: E402


class PackageLedgerTests(unittest.TestCase):
    def test_every_package_is_recorded(self) -> None:
        self.assertEqual(package_ledger.validate(), [])

    def test_missing_package_fails(self) -> None:
        data = json.loads(package_ledger.LEDGER.read_text(encoding="utf-8"))
        data["groups"][0]["packages"].remove(data["groups"][0]["packages"][0])
        with tempfile.TemporaryDirectory() as temporary:
            path = Path(temporary) / "ledger.json"
            path.write_text(json.dumps(data), encoding="utf-8")
            errors = package_ledger.validate(path)
        self.assertTrue(any("no ledger row" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
