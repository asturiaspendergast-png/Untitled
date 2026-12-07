from __future__ import annotations

import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import payload_budget  # noqa: E402
import stage as stager  # noqa: E402


def write_budget(directory: Path, components: list[dict], total: int) -> Path:
    path = directory / "budget.json"
    path.write_text(
        json.dumps({"schema": 1, "total_bytes": total, "components": components}),
        encoding="utf-8",
    )
    return path


def synthetic_payload(directory: Path, entries: dict[str, int]) -> Path:
    payload = directory / "payload"
    payload.mkdir()
    for name, size in entries.items():
        (payload / name).write_bytes(b"x" * size)
    return payload


class PayloadBudgetTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.temporary = tempfile.TemporaryDirectory()
        cls.staged = stager.stage("gnome", build_root=Path(cls.temporary.name))
        cls.includes = cls.staged / "config" / "includes.chroot"
        cls.payload = cls.includes / "opt" / "stitchreaperos"

    @classmethod
    def tearDownClass(cls) -> None:
        cls.temporary.cleanup()

    def test_shipped_budget_covers_the_staged_payload(self) -> None:
        self.assertEqual(payload_budget.validate(self.payload), [])
        measured = payload_budget.measure(self.payload)
        self.assertEqual(len(measured), 11)
        # 786 files in a clean clone; the caps above guard the size, so this
        # only has to catch a stage that silently copied almost nothing.
        self.assertGreater(payload_budget.count_files(self.payload), 700)
        data = json.loads(payload_budget.BUDGET.read_text(encoding="utf-8"))
        caps = {row["name"]: row["max_bytes"] for row in data["components"]}
        self.assertEqual(set(caps), set(measured))
        self.assertLessEqual(sum(caps.values()), data["total_bytes"])

    def test_component_over_budget_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            payload = synthetic_payload(directory, {"art": 200})
            budget = write_budget(
                directory,
                [{"name": "art", "max_bytes": 100, "reason": "test"}],
                10_000,
            )
            errors = payload_budget.validate(payload, budget)
        self.assertTrue(
            any("art" in error and "over the 100 budget" in error for error in errors),
            errors,
        )

    def test_unbudgeted_payload_entry_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            payload = synthetic_payload(directory, {"art": 10, "newdir": 10})
            budget = write_budget(
                directory,
                [{"name": "art", "max_bytes": 100, "reason": "test"}],
                10_000,
            )
            errors = payload_budget.validate(payload, budget)
        self.assertTrue(
            any("no budget row: newdir" in error for error in errors), errors
        )

    def test_budget_row_without_payload_entry_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            payload = synthetic_payload(directory, {"art": 10})
            budget = write_budget(
                directory,
                [
                    {"name": "art", "max_bytes": 100, "reason": "test"},
                    {"name": "gone", "max_bytes": 100, "reason": "test"},
                ],
                10_000,
            )
            errors = payload_budget.validate(payload, budget)
        self.assertTrue(
            any("no payload entry: gone" in error for error in errors), errors
        )

    def test_total_over_budget_fails(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            payload = synthetic_payload(directory, {"art": 60, "desktop": 60})
            budget = write_budget(
                directory,
                [
                    {"name": "art", "max_bytes": 100, "reason": "test"},
                    {"name": "desktop", "max_bytes": 100, "reason": "test"},
                ],
                100,
            )
            errors = payload_budget.validate(payload, budget)
        self.assertTrue(any("total budget" in error for error in errors), errors)
        self.assertTrue(
            any("component caps total" in error for error in errors), errors
        )

    def test_cli_reports_ok_and_refuses_a_missing_stage(self) -> None:
        result = subprocess.run(
            [
                sys.executable,
                str(SCRIPTS / "payload_budget.py"),
                "--stage",
                str(self.includes),
            ],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("payload budget: ok", result.stdout)
        self.assertIn("11 components", result.stdout)
        measured = payload_budget.measure(self.payload)
        self.assertIn(f"largest {max(measured, key=measured.get)}", result.stdout)

        with tempfile.TemporaryDirectory() as temporary:
            missing = subprocess.run(
                [
                    sys.executable,
                    str(SCRIPTS / "payload_budget.py"),
                    "--stage",
                    temporary,
                ],
                capture_output=True,
                text=True,
                timeout=60,
            )
        self.assertEqual(missing.returncode, 2, missing.stdout + missing.stderr)
        self.assertIn("run make stage-gnome", missing.stderr)

    def test_stage_target_enforces_the_budget(self) -> None:
        makefile = (LINUX / "Makefile").read_text(encoding="utf-8")
        for target in ("stage:", "stage-gnome:"):
            lines = makefile.splitlines()
            start = lines.index(target)
            recipe = []
            for line in lines[start + 1 :]:
                if not line.startswith("\t"):
                    break
                recipe.append(line)
            self.assertTrue(
                any("payload_budget.py" in line for line in recipe),
                f"{target} does not run the payload budget",
            )


if __name__ == "__main__":
    unittest.main()
