"""Tests for the reference desktop host. Run: python -m unittest discover -s desktop/tests."""

from __future__ import annotations

import json
import sys
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path

DESKTOP_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(DESKTOP_DIR))

import host  # noqa: E402


class DesktopHostTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.server = host.make_server("127.0.0.1", 0)
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()
        cls.base = f"http://127.0.0.1:{cls.server.server_address[1]}"

    @classmethod
    def tearDownClass(cls) -> None:
        cls.server.shutdown()
        cls.server.server_close()

    def get(self, path: str):
        return urllib.request.urlopen(f"{self.base}{path}", timeout=10)

    def test_index_is_served(self) -> None:
        with self.get("/") as response:
            body = response.read().decode("utf-8")
        self.assertEqual(response.status, 200)
        self.assertIn("STITCHREAPEROS", body)
        self.assertIn("desktop.js", body)

    def test_state_reports_real_catalog(self) -> None:
        with self.get("/api/state") as response:
            data = json.loads(response.read())
        self.assertEqual(data["app"]["desktop_version"], "0.1.0")
        self.assertTrue(data["catalog"]["available"])
        self.assertGreater(data["catalog"]["lessons"], 0)
        self.assertEqual(data["catalog"]["tracks"], len(data["catalog"]["track_list"]))
        self.assertEqual(data["vera"]["runtime_bones"], 39)
        self.assertEqual(data["vera"]["detail_bones"], 49)
        self.assertFalse(data["vera"]["engine_import"])

    def test_gem_catalogue_reports_the_math_ladder_and_workbook(self) -> None:
        with self.get("/api/gem") as response:
            data = json.loads(response.read())
        self.assertEqual(response.status, 200)
        self.assertEqual(data["math"]["lessons"], 87)
        self.assertEqual(data["math"]["modules"], 29)
        self.assertEqual(data["math"]["levels"], 6)
        self.assertEqual(data["math"]["authored"], 87)
        self.assertEqual(data["math"]["reviewed"], 0)
        self.assertEqual(data["math"]["workbook_subjects"], 33)
        self.assertEqual(len(data["subjects"]), 33)
        self.assertEqual(data["math"]["bridge_lessons"], 87)
        self.assertTrue(data["engine_page"].endswith("Mathematics_Workbook_Generator_v3.html"))
        self.assertTrue(all(subject["lessons"] > 0 for subject in data["subjects"]))

    def test_gem_page_and_math_engine_are_served(self) -> None:
        with self.get("/desktop/gem.html") as response:
            body = response.read().decode("utf-8")
        self.assertEqual(response.status, 200)
        self.assertIn("GEM", body.upper())
        self.assertIn("StitchGems", body)

        with self.get("/math_engine/Mathematics_Workbook_Generator_v3.html") as response:
            engine = response.read().decode("utf-8")
        self.assertEqual(response.status, 200)
        self.assertIn("Mathematics Workbook", engine)

    def test_concept_board_is_served(self) -> None:
        with self.get("/art/stitchreaperos/concept_board.png") as response:
            head = response.read(8)
        self.assertEqual(response.status, 200)
        self.assertEqual(head, b"\x89PNG\r\n\x1a\n")

    def test_path_traversal_is_rejected(self) -> None:
        with self.assertRaises(urllib.error.HTTPError) as caught:
            self.get("/desktop/%2e%2e/%2e%2e/pyproject.toml")
        self.assertEqual(caught.exception.code, 404)

    def test_unknown_path_is_rejected(self) -> None:
        with self.assertRaises(urllib.error.HTTPError) as caught:
            self.get("/desktop/nope.txt")
        self.assertEqual(caught.exception.code, 404)


if __name__ == "__main__":
    unittest.main()
