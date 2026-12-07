from __future__ import annotations

import hashlib
import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import package_ledger  # noqa: E402
import package_removal  # noqa: E402


def _config_digest(root: Path) -> str:
    digest = hashlib.sha256()
    for path in sorted(root.rglob("*")):
        if path.is_file():
            digest.update(path.relative_to(root).as_posix().encode())
            digest.update(path.read_bytes())
    return digest.hexdigest()


class PackageRemovalTests(unittest.TestCase):
    def test_every_package_is_protected_or_removable(self) -> None:
        result = package_removal.self_check()
        self.assertEqual(result["failures"], [])
        self.assertGreater(result["packages"], 70)
        self.assertGreater(result["protected"], 0)
        self.assertEqual(
            result["packages"], result["protected"] + result["removable"]
        )

    def test_protected_package_is_refused(self) -> None:
        with self.assertRaises(package_removal.RemovalError) as raised:
            package_removal.plan("python3")
        self.assertIn("protected", str(raised.exception))
        self.assertIn("payload runtime", str(raised.exception))

    def test_unknown_package_is_refused(self) -> None:
        with self.assertRaises(package_removal.RemovalError):
            package_removal.plan("not-a-real-package")

    def test_complete_simulation_passes_and_leaves_the_tree_untouched(self) -> None:
        before = _config_digest(package_removal.CONFIG)
        result = package_removal.simulate("nano")
        self.assertEqual(result["errors"], [])
        self.assertEqual(result["group"], "runtime")
        self.assertEqual(_config_digest(package_removal.CONFIG), before)

    def test_list_only_removal_fails_the_gate(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config = Path(temporary) / "config"
            shutil.copytree(package_removal.CONFIG, config)
            for path in config.rglob("*.list.chroot"):
                text = path.read_text(encoding="utf-8")
                lines = [
                    line
                    for line in text.splitlines(keepends=True)
                    if line.strip() != "nano"
                ]
                path.write_text("".join(lines), encoding="utf-8")
            errors = package_ledger.validate(
                config / "package-ledger.json", config_root=config
            )
        self.assertTrue(any("not in a package list: nano" in error for error in errors))

    def test_ledger_only_removal_fails_the_gate(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config = Path(temporary) / "config"
            shutil.copytree(package_removal.CONFIG, config)
            ledger = config / "package-ledger.json"
            data = json.loads(ledger.read_text(encoding="utf-8"))
            for group in data["groups"]:
                if "nano" in group["packages"]:
                    group["packages"].remove("nano")
            ledger.write_text(json.dumps(data), encoding="utf-8")
            errors = package_ledger.validate(ledger, config_root=config)
        self.assertTrue(any("no ledger row: nano" in error for error in errors))

    def test_apply_edits_both_sides_in_a_disposable_copy(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config = Path(temporary) / "config"
            shutil.copytree(package_removal.CONFIG, config)
            result = package_removal.apply(
                "nano",
                config=config,
                ledger=config / "package-ledger.json",
                record=config / "package-removal.json",
            )
            self.assertEqual(
                package_ledger.validate(
                    config / "package-ledger.json", config_root=config
                ),
                [],
            )
            self.assertNotIn(
                "nano", package_removal.ledger_groups(config / "package-ledger.json")
            )
            for path in config.rglob("*.list.chroot"):
                entries = [
                    line.strip()
                    for line in path.read_text(encoding="utf-8").splitlines()
                ]
                self.assertNotIn("nano", entries)
        self.assertEqual(len(result["changed"]), 2)

    def test_apply_rolls_back_when_the_gate_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            config = Path(temporary) / "config"
            shutil.copytree(package_removal.CONFIG, config)
            ledger = config / "package-ledger.json"
            data = json.loads(ledger.read_text(encoding="utf-8"))
            data["groups"][0]["packages"].append("orphan-package")
            ledger.write_text(json.dumps(data), encoding="utf-8")
            before = _config_digest(config)
            with self.assertRaises(package_removal.RemovalError):
                package_removal.apply(
                    "nano",
                    config=config,
                    ledger=ledger,
                    record=config / "package-removal.json",
                )
            self.assertEqual(_config_digest(config), before)


if __name__ == "__main__":
    unittest.main()
