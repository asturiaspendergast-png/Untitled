"""Mouse reporting: modes in, events out, malformed input never printed."""
from __future__ import annotations

import unittest

from stitchreaperos.terminal.ansi import AnsiParser
from stitchreaperos.terminal.app import Terminal
from stitchreaperos.terminal.mouse import (
    MouseEvent, MouseMode, Pointer, Selection, encode_report, word_bounds,
)
from stitchreaperos.terminal.screen import Screen


class FakeSession:
    rows = 24
    cols = 80

    def __init__(self) -> None:
        self.written: list[bytes] = []

    def write(self, data: bytes) -> None:
        self.written.append(data)

    def poll(self):
        return None

    def drain(self) -> bytes:
        return b""

    def resize(self, rows: int, cols: int) -> None:
        self.rows, self.cols = rows, cols

    def close(self) -> None:
        pass


def x10(button: int, col: int, row: int) -> str:
    return "\x1b[M" + "".join(chr(value + 32) for value in (button, col, row))


class TestModes(unittest.TestCase):
    def test_reporting_modes_turn_tracking_on_and_off(self):
        screen = Screen(2, 10)
        parser = AnsiParser(screen)
        self.assertFalse(parser.mouse.enabled)
        parser.feed("\x1b[?1000h")
        self.assertTrue(parser.mouse.enabled)
        self.assertEqual(parser.mouse.protocol, "x10")
        parser.feed("\x1b[?1006h")
        self.assertEqual(parser.mouse.protocol, "sgr")
        parser.feed("\x1b[?1000l")
        self.assertFalse(parser.mouse.enabled)
        self.assertEqual(parser.mouse.protocol, "sgr")

    def test_motion_and_encodings_are_tracked_independently(self):
        parser = AnsiParser(Screen(2, 10))
        parser.feed("\x1b[?1002h")
        self.assertTrue(parser.mouse.reports_motion)
        parser.feed("\x1b[?1002l\x1b[?1003h")
        self.assertTrue(parser.mouse.reports_motion)
        parser.feed("\x1b[?1015h")
        self.assertEqual(parser.mouse.protocol, "urxvt")
        parser.feed("\x1b[?1015l\x1b[?1005h")
        self.assertEqual(parser.mouse.protocol, "utf8")

    def test_a_non_mouse_private_mode_changes_nothing(self):
        parser = AnsiParser(Screen(2, 10))
        parser.feed("\x1b[?25l\x1b[?2004h")
        self.assertFalse(parser.mouse.enabled)
        self.assertEqual(parser.mouse.modes, frozenset())


class TestDecoding(unittest.TestCase):
    def setUp(self) -> None:
        self.mouse = MouseMode()
        self.mouse.set_mode(1000, True)

    def test_sgr_press_and_release(self):
        events = self.mouse.decode("\x1b[<0;5;3M\x1b[<0;5;3m")
        self.assertEqual(events[0], MouseEvent(0, 2, 4, "press"))
        self.assertEqual(events[1].action, "release")
        self.assertEqual((events[1].row, events[1].col), (2, 4))

    def test_sgr_drag_reports_motion(self):
        events = self.mouse.decode("\x1b[<32;7;2M")
        self.assertEqual(events[0].action, "move")
        self.assertEqual(events[0].button, 0)

    def test_wheel_and_modifiers(self):
        events = self.mouse.decode("\x1b[<65;1;1M\x1b[<28;2;2M")
        self.assertEqual(events[0].button, 65)
        self.assertTrue(events[0].is_wheel)
        self.assertEqual(events[1].button, 0)
        self.assertEqual(events[1].modifiers, frozenset({"shift", "alt", "ctrl"}))

    def test_x10_press_and_release(self):
        events = self.mouse.decode(x10(0, 5, 3) + x10(3, 5, 3))
        self.assertEqual(events[0], MouseEvent(0, 2, 4, "press"))
        self.assertEqual(events[1].action, "release")

    def test_urxvt_form(self):
        events = self.mouse.decode("\x1b[0;5;3M")
        self.assertEqual(events[0], MouseEvent(0, 2, 4, "press"))

    def test_report_split_across_reads_is_decoded_once(self):
        self.assertEqual(self.mouse.decode("\x1b[<0;5"), [])
        events = self.mouse.decode(";3M")
        self.assertEqual(events, [MouseEvent(0, 2, 4, "press")])

    def test_malformed_bodies_produce_no_event(self):
        self.assertEqual(self.mouse.decode("\x1b[<x;y;zM"), [])
        self.assertEqual(self.mouse.decode("\x1b[<\x00\x01\x02"), [])
        self.assertEqual(self.mouse.decode("plain text"), [])

    def test_a_short_report_can_still_complete(self):
        self.assertEqual(self.mouse.decode("\x1b[<0;1;1"), [])
        self.assertEqual(self.mouse.decode("M"), [MouseEvent(0, 0, 0, "press")])


class TestParserAndTerminal(unittest.TestCase):
    def test_parser_returns_events_and_calls_the_hook(self):
        seen: list[MouseEvent] = []
        parser = AnsiParser(Screen(2, 10), on_mouse=seen.append)
        parser.feed("\x1b[?1006h")
        events = parser.feed_input("\x1b[<2;9;4M")
        self.assertEqual(events, seen)
        self.assertEqual(events[0], MouseEvent(2, 3, 8, "press"))

    def test_terminal_records_reports_and_forwards_claimed_ones(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.parser.feed("\x1b[?1000h\x1b[?1006h")
        terminal.write(b"\x1b[<0;3;2M")
        self.assertEqual(terminal.mouse_events, [MouseEvent(0, 1, 2, "press")])
        self.assertEqual(session.written, [b"\x1b[<0;3;2M"])

    def test_terminal_keeps_only_the_recent_reports(self):
        terminal = Terminal(FakeSession())
        for index in range(70):
            terminal.write(f"\x1b[<0;{index + 1};1M".encode("ascii"))
        self.assertEqual(len(terminal.mouse_events), 64)
        self.assertEqual(terminal.mouse_events[-1].col, 69)


class TestPointer(unittest.TestCase):
    """The local pointer: drag selects, wheel walks history, child wins."""

    def make(self, rows: int = 3, cols: int = 12) -> tuple[Screen, Pointer]:
        screen = Screen(rows, cols)
        return screen, Pointer(screen)

    def test_drag_selects_a_row_and_reverse_drag_is_normalized(self):
        screen, pointer = self.make()
        screen.write("hello world")
        pointer.handle(MouseEvent(0, 0, 0, "press"))
        pointer.handle(MouseEvent(0, 0, 4, "move"))
        self.assertEqual(pointer.text(), "hello")
        pointer.handle(MouseEvent(0, 0, 10, "move"))
        pointer.handle(MouseEvent(0, 0, 10, "release"))
        self.assertEqual(pointer.text(), "hello world")
        pointer.handle(MouseEvent(0, 0, 1, "move"))
        self.assertEqual(pointer.text(), "he")

    def test_selection_spans_rows(self):
        screen, pointer = self.make()
        screen.write("abcdef")
        screen.move(1, 0)
        screen.write("ghijkl")
        pointer.handle(MouseEvent(0, 0, 2, "press"))
        pointer.handle(MouseEvent(0, 1, 3, "release"))
        self.assertEqual(pointer.text(), "cdef\nghij")

    def test_word_bounds_and_word_selection(self):
        screen, pointer = self.make()
        screen.write("foo-bar baz")
        self.assertEqual(word_bounds(screen, 0, 1), (0, 7))
        self.assertEqual(word_bounds(screen, 0, 8), (8, 11))
        self.assertEqual(word_bounds(screen, 0, 7), (7, 7))
        pointer.select(0, 1, word=True)
        self.assertEqual(pointer.text(), "foo-bar")

    def test_wheel_scrolls_scrollback_and_clamps(self):
        screen, pointer = self.make(rows=3, cols=8)
        for index in range(8):
            screen.write(f"line{index}\n")
        self.assertGreaterEqual(len(screen.scrollback), 1)
        self.assertEqual(pointer.handle(MouseEvent(64, 0, 0, "press")), "scroll")
        self.assertEqual(pointer.scroll_offset,
                         min(Pointer.SCROLL_STEP, len(screen.scrollback)))
        self.assertTrue(pointer.lines()[0].startswith("line"))
        pointer.scroll(10_000)
        self.assertEqual(pointer.scroll_offset, len(screen.scrollback))
        pointer.scroll(-10_000)
        self.assertEqual(pointer.scroll_offset, 0)
        self.assertEqual(pointer.lines(), screen.lines())

    def test_a_claimed_mouse_is_left_to_the_child(self):
        screen, pointer = self.make()
        screen.write("abcdef")
        event = MouseEvent(0, 0, 2, "press")
        self.assertEqual(pointer.handle(event, claimed=True), "claimed")
        self.assertIsNone(pointer.selection)
        self.assertEqual(pointer.handle(MouseEvent(64, 0, 0, "press"), claimed=True), "claimed")
        self.assertEqual(pointer.scroll_offset, 0)

    def test_terminal_applies_pointer_only_when_unclaimed(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.screen.write("abcdef")
        terminal.write(b"\x1b[<0;2;1M")
        terminal.write(b"\x1b[<32;4;1M")
        self.assertEqual(terminal.selection_text, "bcd")
        # No child claimed the mouse, so neither report may be typed into it.
        self.assertEqual(session.written, [])
        terminal.parser.feed("\x1b[?1000h\x1b[?1006h")
        terminal.pointer.clear()
        terminal.write(b"\x1b[<0;2;1M\x1b[<32;4;1M")
        self.assertEqual(terminal.selection_text, "")
        self.assertEqual(session.written,
                         [b"\x1b[<0;2;1M\x1b[<32;4;1M"])

    def test_lines_never_exceed_the_window(self):
        screen, pointer = self.make(rows=2, cols=8)
        for index in range(6):
            screen.write(f"row{index}\n")
        pointer.scroll(99)
        self.assertEqual(len(pointer.lines()), 2)

    def test_scroll_offset_survives_a_new_selection(self):
        screen, pointer = self.make(rows=2, cols=8)
        for index in range(5):
            screen.write(f"row{index}\n")
        pointer.scroll(2)
        pointer.handle(MouseEvent(0, 0, 0, "press"))
        self.assertEqual(pointer.scroll_offset, 0)
        self.assertIsInstance(pointer.selection, Selection)


class TestReportFiltering(unittest.TestCase):
    """Host reports are the glass's, unless the child claimed the mouse."""

    def test_an_unclaimed_report_is_not_typed_into_the_child(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.screen.write("abcdef")
        terminal.write(b"a\x1b[<0;2;1Mb")
        self.assertEqual(session.written, [b"ab"])
        self.assertEqual(terminal.selection_text, "b")

    def test_a_split_report_is_held_until_it_completes(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.write(b"\x1b[<0;2")
        self.assertEqual(session.written, [])
        terminal.write(b";1M")
        self.assertEqual(session.written, [])
        self.assertEqual(len(terminal.mouse_events), 1)
        terminal.write(b"x")
        self.assertEqual(session.written, [b"x"])

    def test_a_lone_escape_is_forwarded_at_once(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.write(b"\x1b")
        self.assertEqual(session.written, [b"\x1b"])

    def test_ordinary_keys_are_forwarded_byte_for_byte(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.write("héllo€".encode("utf-8"))
        terminal.write(b"\x1b[A")
        self.assertEqual(session.written,
                         ["héllo€".encode("utf-8"), b"\x1b[A"])

    def test_x10_and_urxvt_reports_are_filtered_too(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.write(x10(0, 3, 2).encode("latin-1"))
        terminal.write(b"\x1b[0;3;2M")
        self.assertEqual(session.written, [])
        self.assertEqual(len(terminal.mouse_events), 2)

    def test_a_claimed_child_receives_reports_unchanged(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.parser.feed("\x1b[?1000h\x1b[?1006h")
        terminal.write(b"\x1b[<0;2;1M")
        self.assertEqual(session.written, [b"\x1b[<0;2;1M"])

    def test_a_child_tracking_in_x10_receives_x10_not_sgr(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.parser.feed("\x1b[?1000h")  # child's protocol stays x10
        terminal.write(b"\x1b[<0;2;1M")
        self.assertEqual(session.written, [x10(0, 2, 1).encode("latin-1")])
        self.assertEqual(terminal.mouse_events, [MouseEvent(0, 0, 1, "press")])

    def test_a_child_tracking_in_urxvt_receives_urxvt(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.parser.feed("\x1b[?1000h\x1b[?1015h")
        terminal.write(b"\x1b[<0;2;1M")
        self.assertEqual(session.written, [b"\x1b[0;2;1M"])

    def test_encoding_one_event_round_trips_in_every_protocol(self):
        event = MouseEvent(65, 4, 2, "press", frozenset({"ctrl"}))
        for protocol in ("sgr", "urxvt", "x10", "utf8"):
            with self.subTest(protocol=protocol):
                decoder = MouseMode()
                decoded = decoder.decode(encode_report(event, protocol))
                self.assertEqual(len(decoded), 1)
                self.assertEqual((decoded[0].button, decoded[0].row, decoded[0].col),
                                 (65, 4, 2))

    def test_the_filter_and_the_decoder_agree(self):
        mouse = MouseMode()
        clean, events = mouse.decode_and_strip("pre\x1b[<0;2;3Mpost")
        self.assertEqual(clean, "prepost")
        self.assertEqual(events, [MouseEvent(0, 2, 1, "press")])


if __name__ == "__main__":
    unittest.main()
