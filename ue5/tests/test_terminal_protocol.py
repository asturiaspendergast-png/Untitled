from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "ue5" / "tools"))

import terminal_frame_fixture  # noqa: E402

FIXTURE = ROOT / "ue5" / "tests" / "fixtures" / "terminal_frame_v1.json"
SESSION_HEADER = ROOT / "ue5" / "Source" / "StitchReaperOS" / "Public" / "Session" / "SessionClient.h"
SCREEN_HEADER = ROOT / "ue5" / "Source" / "StitchReaperOS" / "Public" / "Terminal" / "TerminalScreen.h"


class TerminalFrameTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.text = FIXTURE.read_text(encoding="utf-8")
        cls.frame = json.loads(cls.text)
        cls.rows = {int(row[0]): row[1] for row in cls.frame["dirty"]}

    def test_fixture_is_byte_identical_to_the_session_encoder(self) -> None:
        self.assertEqual(self.text, terminal_frame_fixture.build())

    def test_frame_header_matches_the_server_contract(self) -> None:
        self.assertEqual(self.frame["type"], "terminal.frame")
        self.assertEqual(self.frame["window"], "win-1")
        self.assertEqual((self.frame["rows"], self.frame["cols"]), (4, 16))
        self.assertEqual(self.frame["cursor"], {"row": 3, "col": 3, "visible": True})

    def test_dirty_rows_are_unique_and_inside_the_grid(self) -> None:
        indices = [int(row[0]) for row in self.frame["dirty"]]
        self.assertEqual(indices, sorted(indices))
        self.assertEqual(len(indices), len(set(indices)))
        for index in indices:
            self.assertGreaterEqual(index, 0)
            self.assertLess(index, self.frame["rows"])

    def test_blank_row_is_an_empty_run_list(self) -> None:
        self.assertEqual(self.rows[2], [])

    def test_row_text_and_runs(self) -> None:
        # Non-blank rows are padded to the full width by the encoder; a style
        # change creates a spacer run between two coloured runs.
        self.assertEqual([run[0] for run in self.rows[0]], ["stitch> ready   "])
        self.assertEqual([run[0] for run in self.rows[1]], ["warn", "      ", "red", "   "])
        self.assertEqual([run[0] for run in self.rows[3]], ["bye", "             "])

    def test_non_blank_rows_cover_every_column(self) -> None:
        for index in (0, 1, 3):
            width = sum(len(run[0]) for run in self.rows[index])
            self.assertEqual(width, self.frame["cols"], index)

    def test_style_carries_both_colour_forms_and_flags(self) -> None:
        warm = self.rows[1][0][1]
        self.assertEqual(warm[0], [255, 140, 0])
        self.assertEqual(warm[1], [20, 20, 30])
        self.assertEqual(warm[2], 1 | 8)  # bold + underline

        red = next(run[1] for run in self.rows[1] if run[0] == "red")
        self.assertEqual(red[0], 196)
        self.assertIsNone(red[1])
        self.assertEqual(red[2], 2)  # dim

        plain = self.rows[0][0][1]
        self.assertEqual(plain, [None, None, 0])

    def test_every_run_uses_the_wire_shape_the_cpp_parser_requires(self) -> None:
        for row, runs in self.rows.items():
            self.assertLessEqual(len(runs), self.frame["cols"], row)
            for text, style in runs:
                self.assertIsInstance(text, str)
                self.assertEqual(len(style), 3, (row, text))
                for colour in style[:2]:
                    if colour is None:
                        continue
                    if isinstance(colour, int):
                        self.assertGreaterEqual(colour, 0)
                        self.assertLessEqual(colour, 255)
                    else:
                        self.assertEqual(len(colour), 3)
                        for component in colour:
                            self.assertGreaterEqual(component, 0)
                            self.assertLessEqual(component, 255)
                self.assertGreaterEqual(style[2], 0)
                self.assertLessEqual(style[2], 127)

    def test_grid_fits_the_cpp_screen_caps(self) -> None:
        screen = SCREEN_HEADER.read_text(encoding="utf-8")
        self.assertIn("MaxRows = 512", screen)
        self.assertIn("MaxCols = 512", screen)
        self.assertLessEqual(self.frame["rows"], 512)
        self.assertLessEqual(self.frame["cols"], 512)

    def test_client_documents_the_wire_types_it_sends(self) -> None:
        client = SESSION_HEADER.read_text(encoding="utf-8")
        for needle in (
            '"type":"hello"',
            '"type":"intent"',
            '"type":"terminal.input"',
            '"type":"terminal.resize"',
            '"type":"terminal.frame"',
            "version 1",
        ):
            self.assertIn(needle, client, needle)


if __name__ == "__main__":
    unittest.main()
