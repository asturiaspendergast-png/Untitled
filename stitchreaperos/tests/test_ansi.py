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


class TestHyperlinks(unittest.TestCase):
    """SH-013: OSC 8 is tracked on the cells it wraps, never printed."""

    def test_visible_text_carries_the_link_and_nothing_else(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b]8;;https://example.com/x\x1b\\linked\x1b]8;;\x1b\\plain")
        self.assertEqual(screen.grid[0][0].link, "https://example.com/x")
        self.assertEqual(screen.grid[0][5].link, "https://example.com/x")
        self.assertIsNone(screen.grid[0][6].link)
        self.assertEqual(screen.row_text(0)[:11], "linkedplain")
        self.assertNotIn("example.com", screen.text())

    def test_bel_terminated_and_split_links(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b]8;id=7;https://a.test/")
        parser.feed("p\x07x")
        self.assertEqual(screen.grid[0][0].link, "https://a.test/p")

    def test_unsafe_and_malformed_targets_are_dropped(self):
        screen, parser, _, _ = make()
        for uri in ("javascript:alert(1)", "data:text/html,x", "https://a.test/\x01bad",
                    "https://a.test/" + "a" * 2100):
            parser.feed(f"\x1b]8;;{uri}\x1b\\x\x1b]8;;\x1b\\")
        self.assertIsNone(screen.grid[0][0].link)
        self.assertGreaterEqual(screen.links_rejected, 4)
        self.assertNotIn("javascript", screen.text())

    def test_a_title_still_works_beside_links(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b]0;a title\x07\x1b]8;;mailto:a@b.test\x07m\x1b]8;;\x07")
        self.assertEqual(screen.title, "a title")
        self.assertEqual(screen.grid[0][0].link, "mailto:a@b.test")


class TestGraphicsRejection(unittest.TestCase):
    """SH-014: sixel, kitty and inline images are consumed, not painted."""

    def test_sixel_dcs_prints_nothing_and_is_counted(self):
        screen, parser, _, _ = make()
        parser.feed("a\x1bPq#0;2;0;0;0#0~~@@\x1b\\b")
        self.assertEqual(screen.row_text(0).strip(), "ab")
        self.assertEqual(screen.graphics_ignored, {"sixel": 1})

    def test_kitty_apc_is_consumed(self):
        screen, parser, _, _ = make()
        parser.feed("a\x1b_Gf=100;AAAA\x1b\\b")
        self.assertEqual(screen.row_text(0).strip(), "ab")
        self.assertEqual(screen.graphics_ignored, {"kitty": 1})

    def test_iterm_inline_image_osc_is_consumed(self):
        screen, parser, _, _ = make()
        parser.feed("a\x1b]1337;File=inline=1:AAAA\x07b")
        self.assertEqual(screen.row_text(0).strip(), "ab")
        self.assertEqual(screen.graphics_ignored, {"iterm": 1})

    def test_generic_device_and_private_strings_are_consumed(self):
        screen, parser, _, _ = make()
        parser.feed("\x1bP1$r0m\x1b\\\x1b^private\x1b\\\x1bXstart\x1b\\x")
        self.assertEqual(screen.row_text(0).strip(), "x")
        self.assertEqual(screen.graphics_ignored, {"dcs": 1, "pm": 1, "sos": 1})

    def test_a_string_split_across_reads_is_still_consumed(self):
        screen, parser, _, _ = make()
        parser.feed("a\x1bPq#0~~")
        parser.feed("@@\x1b")
        parser.feed("\\b")
        self.assertEqual(screen.row_text(0).strip(), "ab")
        self.assertEqual(screen.graphics_ignored, {"sixel": 1})

    def test_an_unterminated_string_never_leaks_and_escape_recovers(self):
        screen, parser, _, _ = make()
        parser.feed("\x1bPqAAAA")
        self.assertEqual(screen.text().strip(), "")
        parser.feed("\x1b\\after")
        self.assertEqual(screen.row_text(0).strip(), "after")
        self.assertEqual(screen.graphics_ignored, {"sixel": 1})

    def test_flush_drops_a_partial_string(self):
        screen, parser, _, _ = make()
        parser.feed("\x1b_Gf=100")
        parser.flush()
        parser.feed("plain")
        self.assertEqual(screen.row_text(0).strip(), "plain")


if __name__ == "__main__":
    unittest.main()
