from __future__ import annotations

import sys
import tarfile
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import hardware_report  # noqa: E402


class HardwareReportTests(unittest.TestCase):
    def test_collects_fake_root_into_one_bundle(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary) / "root"
            (root / "proc").mkdir(parents=True)
            (root / "proc" / "cpuinfo").write_text("model name: Test CPU\n", encoding="utf-8")
            (root / "sys" / "class" / "dmi" / "id").mkdir(parents=True)
            (root / "sys" / "class" / "dmi" / "id" / "product_name").write_text(
                "Test Board\n", encoding="utf-8"
            )
            output = hardware_report.collect(
                Path(temporary) / "bundle.tar.gz", root=root, commands=False
            )
            self.assertTrue(output.is_file())
            with tarfile.open(output, "r:gz") as archive:
                names = archive.getnames()
                self.assertTrue(all(name.startswith("stitchreaperos-hardware/") for name in names))
                cpu = archive.extractfile("stitchreaperos-hardware/files/proc_cpuinfo").read()
            self.assertIn(b"Test CPU", cpu)

    def test_missing_command_is_recorded_without_failing(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary) / "root"
            root.mkdir()
            output = hardware_report.collect(
                Path(temporary) / "bundle.tar.gz", root=root, commands=False
            )
            with tarfile.open(output, "r:gz") as archive:
                summary = archive.extractfile("stitchreaperos-hardware/summary.txt").read()
            self.assertIn(b"skipped by request", summary)


if __name__ == "__main__":
    unittest.main()
