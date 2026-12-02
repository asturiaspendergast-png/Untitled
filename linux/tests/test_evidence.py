from __future__ import annotations

import subprocess
import sys
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
EVIDENCE = LINUX / "scripts" / "evidence.py"


class EvidenceReportTests(unittest.TestCase):
    def test_next_gate_names_g_l1_on_debian_13_8(self) -> None:
        result = subprocess.run(
            [sys.executable, str(EVIDENCE)],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn(
            "Next gate: G-L1 — three ISOs and checksums on a Debian 13.8 amd64 root host.",
            result.stdout,
        )
        self.assertNotIn("Debian 13.7", result.stdout)


if __name__ == "__main__":
    unittest.main()
