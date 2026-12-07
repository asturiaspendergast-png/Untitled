"""Mouse reporting: modes in, events out, malformed input never printed."""
from __future__ import annotations

import unittest

from stitchreaperos.terminal.ansi import AnsiParser
from stitchreaperos.terminal.app import Terminal
from stitchreaperos.terminal.mouse import MouseEvent, MouseMode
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

    def test_terminal_records_reports_and_forwards_every_byte(self):
        session = FakeSession()
        terminal = Terminal(session)
        terminal.parser.feed("\x1b[?1000h")
        terminal.write(b"\x1b[<0;3;2M")
        self.assertEqual(terminal.mouse_events, [MouseEvent(0, 1, 2, "press")])
        self.assertEqual(session.written, [b"\x1b[<0;3;2M"])

    def test_terminal_keeps_only_the_recent_reports(self):
        terminal = Terminal(FakeSession())
        for index in range(70):
            terminal.write(f"\x1b[<0;{index + 1};1M".encode("ascii"))
        self.assertEqual(len(terminal.mouse_events), 64)
        self.assertEqual(terminal.mouse_events[-1].col, 69)


if __name__ == "__main__":
    unittest.main()
