"""SH-017: a fixed colour frame renders byte for byte, every run.

A cell grid that looks right can still be wrong: one dropped attribute or a
palette index read as RGB changes the bytes without changing the text. This
frame exercises 256-colour, 24-bit colour, the attribute flags and a
double-width plus combining pair, then compares the rendered ANSI and the
rendered PNG digest against checked-in values.
"""
from __future__ import annotations

import tempfile
import unittest
from pathlib import Path

from stitchreaperos.terminal.ansi import AnsiParser
from stitchreaperos.terminal.app import render_ansi
from stitchreaperos.terminal.screen import Screen
from stitchreaperos.terminal.snapshot import save_screen

ROWS = 4
COLS = 10

FRAME = (
    "\x1b[38;5;196;48;5;17mPALETTE\x1b[0m\r\n"
    "\x1b[38;2;255;128;0;48;2;0;32;64mTRUE\x1b[0m\r\n"
    "\x1b[1;4;7mATTRS\x1b[0m\r\n"
    "\x1b[38;5;33mWIDE \u754c e\u0301\x1b[0m"
)

GOLDEN = (
    "\x1b[H"
    "\x1b[38;5;196;48;5;17m" "PALETTE" "\x1b[0m" "   " "\x1b[0m" "\x1b[K" "\r\n"
    "\x1b[38;2;255;128;0;48;2;0;32;64m" "TRUE" "\x1b[0m" "      " "\x1b[0m" "\x1b[K" "\r\n"
    "\x1b[1;4;7m" "ATTRS" "\x1b[0m" "     " "\x1b[0m" "\x1b[K" "\r\n"
    "\x1b[38;5;33m" "WIDE \u754c e\u0301" "\x1b[0m" " " "\x1b[0m" "\x1b[K"
    "\x1b[?25l\x1b[0m"
)

GOLDEN_PNG = "689073189e763fa799958cb985a41d3c9e48ce1c18cbeb1de2bc0985ec6c6639"


def frame() -> Screen:
    screen = Screen(ROWS, COLS)
    AnsiParser(screen).feed(FRAME)
    return screen


class TestColourFrame(unittest.TestCase):
    def test_the_frame_lands_in_the_expected_cells(self):
        screen = frame()
        self.assertEqual(screen.lines(trim=True),
                         ["PALETTE", "TRUE", "ATTRS", "WIDE \u754c e\u0301"])
        self.assertEqual(screen.grid[0][0].fg, 196)
        self.assertEqual(screen.grid[0][0].bg, 17)
        self.assertEqual(screen.grid[1][0].fg, (255, 128, 0))
        self.assertEqual(screen.grid[1][0].bg, (0, 32, 64))
        self.assertTrue(screen.grid[2][0].bold)
        self.assertTrue(screen.grid[2][0].underline)
        self.assertTrue(screen.grid[2][0].reverse)

    def test_rendered_ansi_is_byte_identical(self):
        self.assertEqual(render_ansi(frame(), cursor=False), GOLDEN)

    def test_rendered_png_digest_is_stable(self):
        with tempfile.TemporaryDirectory(prefix="stitch-colour-") as folder:
            digest = save_screen(frame(), Path(folder) / "frame.png", scale=2)
        self.assertEqual(digest, GOLDEN_PNG)


class TestRenderedLinks(unittest.TestCase):
    """OSC 8 is written back out around exactly the linked cells."""

    def test_a_link_becomes_one_osc8_run(self):
        screen = Screen(1, 8)
        AnsiParser(screen).feed("\x1b]8;;https://x.test/\x1b\\link\x1b]8;;\x1b\\.")
        rendered = render_ansi(screen, cursor=False)
        self.assertIn("\x1b]8;;https://x.test/\x1b\\", rendered)
        self.assertEqual(rendered.count("\x1b]8;;"), 2)
        self.assertIn("link", rendered)

    def test_unlinked_text_has_no_osc8_at_all(self):
        screen = Screen(1, 8)
        screen.write("plain")
        self.assertNotIn("\x1b]8;;", render_ansi(screen, cursor=False))


if __name__ == "__main__":
    unittest.main()
