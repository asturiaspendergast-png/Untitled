"""The parser: sequences in, screen edits out, including split arrivals."""
from __future__ import annotations

import unittest

from stitchreaperos.terminal.ansi import AnsiParser
from stitchreaperos.terminal.screen import Screen


def make(rows: int = 6, cols: int = 20):
    screen = Screen(rows, cols)
    replies: list[str] = []
    titles: list[str] = []
    parser = AnsiParser(screen, on_reply=replies.append, on_title=titles.append)
    return screen, parser, replies, titles


class TestControlAndCursor(unittest.TestCase):
    def test_cursor_address_places_text(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[3;5Hhere")
        self.assertEqual(screen.row, 2)
        self.assertEqual(screen.col, 8)
        self.assertEqual(screen.row_text(2)[4:8], "here")

    def test_relative_moves_and_erase(self):
        screen, parser, _, _ = make()
        parser.feed("abcdef\x1b[2DXY")
        self.assertEqual(screen.row_text(0)[:6], "abcdXY")

    def test_erase_display_clears_to_cursor(self):
        screen, parser, _, _ = make()
        parser.feed("aaa\x1b[1;2H\x1b[J")
        self.assertEqual(screen.row_text(0).strip(), "a")

    def test_carriage_return_and_line_feed(self):
        screen, parser, _, _ = make()
        parser.feed("one\rtwo\nthree")
        self.assertEqual(screen.row_text(0).strip(), "two")
        self.assertEqual(screen.row_text(1).strip(), "three")

    def test_scroll_region_moves_only_the_region(self):
        screen, parser, _, _ = make(5, 10)
        parser.feed("0\r\n1\r\n2\r\n3\r\n4")
        parser.feed("\x1b[2;4r\x1b[4;1H\n")
        self.assertEqual(screen.row_text(0).strip(), "0")
        self.assertEqual(screen.row_text(4).strip(), "4")
        self.assertEqual(screen.row_text(1).strip(), "2")
        self.assertEqual(screen.row_text(2).strip(), "3")

    def test_reverse_index_at_top_scrolls_down(self):
        screen, parser, _, _ = make(3, 6)
        parser.feed("top\x1b[1;1H\x1bM")
        self.assertEqual(screen.row_text(1).strip(), "top")


class TestSgr(unittest.TestCase):
    def test_basic_colours_and_reset(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[31mR\x1b[42mG\x1b[0mN")
        self.assertEqual(screen.grid[0][0].fg, 1)
        self.assertEqual(screen.grid[0][1].bg, 2)
        self.assertEqual(screen.grid[0][2].fg, None)

    def test_256_and_truecolour(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[38;5;208mX\x1b[38;2;10;20;30mY")
        self.assertEqual(screen.grid[0][0].fg, 208)
        self.assertEqual(screen.grid[0][1].fg, (10, 20, 30))

    def test_colon_form_truecolour(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[38:2::1:2:3mZ")
        self.assertEqual(screen.grid[0][0].fg, (1, 2, 3))

    def test_attributes(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[1;3;4;9mA\x1b[22;23;24;29mB")
        self.assertTrue(screen.grid[0][0].bold)
        self.assertTrue(screen.grid[0][0].italic)
        self.assertTrue(screen.grid[0][0].underline)
        self.assertTrue(screen.grid[0][0].strike)
        self.assertFalse(screen.grid[0][1].bold)
        self.assertFalse(screen.grid[0][1].strike)


class TestSequences(unittest.TestCase):
    def test_sequence_split_between_reads(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[3")
        parser.feed(";7H")
        parser.feed("ok")
        self.assertEqual(screen.row_text(2)[6:8], "ok")

    def test_osc_title_bel_and_st(self):
        screen, parser, _, titles = make()
        parser.feed("\x1b]0;reaper\x07")
        parser.feed("\x1b]2;guild\x1b\\")
        self.assertEqual(titles, ["reaper", "guild"])
        self.assertEqual(screen.title, "guild")

    def test_device_status_report_answers_with_cursor(self):
        screen, parser, replies, _ = make()
        parser.feed("\x1b[4;3H\x1b[6n")
        self.assertEqual(replies, ["\x1b[4;3R"])
        parser.feed("\x1b[5n")
        self.assertEqual(replies[-1], "\x1b[0n")

    def test_alternate_screen_mode(self):
        screen, parser, _, _ = make()
        parser.feed("main\x1b[?1049hpanel\x1b[?1049l")
        self.assertFalse(screen.in_alternate_screen)
        self.assertEqual(screen.row_text(0).strip(), "main")

    def test_utf8_split_across_bytes(self):
        screen, parser, _, _ = make()
        data = "héllo".encode("utf-8")
        parser.feed_bytes(data[:2])
        parser.feed_bytes(data[2:])
        self.assertEqual(screen.row_text(0).strip(), "héllo")

    def test_unknown_sequences_are_dropped_not_printed(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[?9999h\x1b[99zX")
        self.assertEqual(screen.row_text(0).strip(), "X")

    def test_insert_mode_is_ansi_mode_four(self):
        screen, parser, _, _ = make(2, 12)
        parser.feed("abcdef\x1b[1;3H\x1b[4hXY\x1b[4lZ")
        self.assertEqual(screen.row_text(0), "abXYZdef    ")
        self.assertFalse(screen.insert_mode)

    def test_tab_stops_through_the_parser(self):
        screen, parser, _, _ = make(2, 40)
        parser.feed("ab\tc")
        self.assertEqual(screen.row_text(0)[:10], "ab      c ")
        parser.feed("\x1b[3g\x1b[1;1H\t")
        self.assertEqual(screen.col, 39)
        parser.feed("\x1b[1;5H\x1bH\x1b[1;1H\t")
        self.assertEqual(screen.col, 4)
        parser.feed("\x1b[2Z")
        self.assertEqual(screen.col, 0)

    def test_osc_eight_hyperlink_leaves_no_escape_leakage(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b]8;;https://example.invalid/x\x1b\\link\x1b]8;;\x1b\\")
        self.assertEqual(screen.row_text(0).strip(), "link")
        self.assertEqual(screen.title, "")

    def test_malformed_mouse_and_mode_sequences_are_safe(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b[?1000;1006hSGR")
        parser.feed("\x1b[?1002h\x1b[?1006l")
        parser.feed("\x1b[<0;10;5M\x1b[<0;10;5m")
        parser.feed("\x1b[?999999999999999999999h")
        self.assertEqual(screen.row_text(0).strip(), "SGR")

    def test_bell_callback(self):
        screen = Screen(2, 4)
        rings = []
        parser = AnsiParser(screen, on_bell=lambda: rings.append(1))
        parser.feed("\x07")
        self.assertEqual(rings, [1])


if __name__ == "__main__":
    unittest.main()
