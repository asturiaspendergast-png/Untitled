"""SH-016: the spec's claimed features, exercised in one place.

``terminal/ansi.py`` publishes a ``SUPPORTED`` list. A claim without a case is
how a terminal quietly regresses, so this suite runs one or more cases for
every group in that list and fails when a group has no case at all. Each case
also proves the escape never reaches the visible text.
"""
from __future__ import annotations

import unittest

from stitchreaperos.terminal.ansi import AnsiParser, SUPPORTED
from stitchreaperos.terminal.screen import Screen

ROWS, COLS = 4, 12


def run(feed: str) -> tuple[Screen, AnsiParser]:
    screen = Screen(ROWS, COLS)
    parser = AnsiParser(screen)
    parser.feed(feed)
    return screen, parser


def check_c0(screen: Screen, parser: AnsiParser) -> None:
    assert screen.row_text(0).startswith("b"), screen.row_text(0)


def check_esc(screen: Screen, parser: AnsiParser) -> None:
    assert screen.row_text(0).startswith("Xbc"), screen.row_text(0)
    assert screen.grid[1][1].ch == "d", screen.grid[1][1]


def check_csi(screen: Screen, parser: AnsiParser) -> None:
    assert screen.row_text(2)[3:5] == "xy", screen.row_text(2)
    assert screen.row == 0 and screen.col == 0, (screen.row, screen.col)


def check_csi_private(screen: Screen, parser: AnsiParser) -> None:
    assert screen.in_alternate_screen and not screen.cursor_visible


def check_mouse(screen: Screen, parser: AnsiParser) -> None:
    assert parser.mouse.enabled, parser.mouse.modes
    assert parser.mouse.reports_motion, parser.mouse.modes
    assert parser.mouse.protocol == "sgr", parser.mouse.protocol


def check_modes(screen: Screen, parser: AnsiParser) -> None:
    assert screen.insert_mode


def check_tabs(screen: Screen, parser: AnsiParser) -> None:
    assert screen.col == 2, screen.col


def check_sgr(screen: Screen, parser: AnsiParser) -> None:
    cell = screen.grid[0][0]
    assert cell.fg == 196 and cell.bg == (1, 2, 3), (cell.fg, cell.bg)
    assert screen.grid[0][1].bold


def check_osc(screen: Screen, parser: AnsiParser) -> None:
    assert screen.title == "conformance", screen.title
    assert screen.grid[0][0].link == "https://x.test/", screen.grid[0][0]
    assert screen.graphics_ignored.get("iterm") == 1, screen.graphics_ignored


def check_dcs(screen: Screen, parser: AnsiParser) -> None:
    assert screen.graphics_ignored.get("sixel") == 1, screen.graphics_ignored


def check_apc(screen: Screen, parser: AnsiParser) -> None:
    assert screen.graphics_ignored.get("kitty") == 1, screen.graphics_ignored
    assert screen.graphics_ignored.get("pm") == 1, screen.graphics_ignored
    assert screen.graphics_ignored.get("sos") == 1, screen.graphics_ignored


#: (group tag from SUPPORTED, case name, input, verifier)
CASES: list[tuple[str, str, str, object]] = [
    ("C0", "backspace over a character", "a\x08b", check_c0),
    ("ESC", "save, restore and index", "\x1b7abc\x1b8X\x1bDd", check_esc),
    ("CSI", "address, write and home", "\x1b[3;4Hxy\x1b[1;1H", check_csi),
    ("CSI private", "alternate screen and cursor", "\x1b[?1049h\x1b[?25l", check_csi_private),
    ("Mouse", "tracking and encoding modes", "\x1b[?1000h\x1b[?1002h\x1b[?1006h", check_mouse),
    ("Modes", "insert mode (IRM)", "\x1b[4h", check_modes),
    ("Tabs", "set a stop, then tab to it", "\x1b[3G\x1bH\x1b[1G\t", check_tabs),
    ("SGR", "256, truecolour and bold",
     "\x1b[38;5;196;48;2;1;2;3mA\x1b[1mB", check_sgr),
    ("OSC", "title, hyperlink and inline image",
     "\x1b]0;conformance\x07\x1b]8;;https://x.test/\x07link\x1b]8;;\x07"
     "\x1b]1337;File=inline=1:AAAA\x07", check_osc),
    ("DCS", "sixel is consumed", "\x1bPq#0;2;0;0;0#0~~\x1b\\", check_dcs),
    ("APC/PM/SOS", "kitty, private message and start of string",
     "\x1b_Gf=100;AAAA\x1b\\\x1b^pm\x1b\\\x1bXsos\x1b\\", check_apc),
]


class TestConformance(unittest.TestCase):
    def test_every_case_runs_and_matches(self):
        for tag, name, feed, check in CASES:
            with self.subTest(group=tag, case=name):
                screen, parser = run(feed)
                check(screen, parser)  # type: ignore[operator]
                self.assertNotIn("\x1b", screen.text())
                self.assertNotIn("\x07", screen.text())

    def test_every_claimed_group_has_a_case(self):
        claimed = {line.split(":", 1)[0] for line in SUPPORTED}
        covered = {tag for tag, _, _, _ in CASES}
        self.assertEqual(claimed - covered, set())

    def test_mouse_case_decodes_a_report(self):
        screen = Screen(ROWS, COLS)
        parser = AnsiParser(screen)
        parser.feed("\x1b[?1000h\x1b[?1006h")
        events = parser.feed_input("\x1b[<0;2;3M")
        self.assertEqual(len(events), 1)
        self.assertEqual((events[0].row, events[0].col), (2, 1))

    def test_hyperlinked_text_is_still_readable(self):
        screen, _ = run("\x1b]8;;https://x.test/\x1b\\link\x1b]8;;\x1b\\")
        self.assertEqual(screen.row_text(0).strip(), "link")


if __name__ == "__main__":
    unittest.main()
