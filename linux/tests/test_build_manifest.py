from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import build_manifest  # noqa: E402
import stage as stager  # noqa: E402


class BuildManifestTests(unittest.TestCase):
    def test_manifest_records_equal_builds_and_payload(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            stage_root = stager.stage("gnome", build_root=root / "stage")
            output = build_manifest.write_manifest(
                stage_root, root / "build-manifest.json", "gnome"
            )
            data = json.loads(output.read_text(encoding="utf-8"))
        self.assertEqual(data["schema"], 1)
        self.assertEqual(data["edition"], "gnome")
        self.assertTrue(data["reproducible"])
        self.assertEqual(data["package"]["sha256"], data["second_build_sha256"])
        self.assertEqual(len(data["payload_sha256"]), 64)


if __name__ == "__main__":
    unittest.main()
