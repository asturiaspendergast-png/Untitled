"""What the interactive frame does with the pointer: offset and selection.

The Pointer model is only useful if the glass shows it. These tests render a
real frame with a scroll offset and a selection and check the visible text and
the reverse-video runs, plus one PTY run of ``interactive()`` that proves the
host mouse is enabled and released.
"""
from __future__ import annotations

import os
import pty
import re
import subprocess
import sys
import time
import unittest
from pathlib import Path

from stitchreaperos.terminal.app import (
    MOUSE_DISABLE,
    MOUSE_ENABLE,
    display_rows,
    render_ansi,
)
from stitchreaperos.terminal.mouse import Pointer, Selection
from stitchreaperos.terminal.screen import Cell, Screen

ROOT = Path(__file__).resolve().parents[2]
_CSI = re.compile(r"\x1b\[[0-9;?]*[A-Za-z]")


def frame_rows(frame: str) -> list[str]:
    return _CSI.sub("", frame).split("\r\n")


def scrollable(rows: int = 2, cols: int = 6) -> tuple[Screen, Pointer]:
    screen = Screen(rows, cols)
    for index in range(6):
        screen.write(f"l{index}")
        screen.carriage_return()
        screen.newline()
    return screen, Pointer(screen)


class TestScrollOffset(unittest.TestCase):
    def test_offset_shows_history_instead_of_the_live_grid(self):
        screen, pointer = scrollable()
        pointer.scroll(2)
        self.assertGreater(pointer.scroll_offset, 0)
        rendered = frame_rows(render_ansi(
            screen, offset=pointer.scroll_offset, cursor=False))
        visible = [line.rstrip() for line in pointer.lines()]
        self.assertEqual([row.rstrip() for row in rendered], visible)
        self.assertNotEqual(rendered[0].rstrip(), screen.row_text(0).rstrip())

    def test_display_rows_is_the_single_source_of_visible_rows(self):
        screen, _ = scrollable()
        self.assertEqual(len(display_rows(screen, 0)), screen.rows)
        self.assertEqual(len(display_rows(screen, 1)), screen.rows)
        self.assertEqual(len(display_rows(screen, 99)), screen.rows)

    def test_the_cursor_is_hidden_while_scrolled_back(self):
        screen, _ = scrollable()
        self.assertIn("\x1b[?25h", render_ansi(screen, cursor=True))
        self.assertIn("\x1b[?25l", render_ansi(screen, offset=1, cursor=True))
        self.assertIn("\x1b[?25l", render_ansi(screen, cursor=False))


class TestSelectionPaint(unittest.TestCase):
    def test_a_selection_is_drawn_in_reverse_video(self):
        screen = Screen(1, 6)
        screen.write("abcdef")
        selection = Selection((0, 0), (0, 2))
        frame = render_ansi(screen, cursor=False, selection=selection)
        self.assertIn("\x1b[7mabc", frame)
        self.assertNotIn("\x1b[7md", frame)
        self.assertNotIn("\x1b[7m", render_ansi(screen, cursor=False))

    def test_a_selection_can_span_two_rows(self):
        screen = Screen(2, 4)
        screen.write("abcd")
        screen.move(1, 0)
        screen.write("efgh")
        selection = Selection((0, 2), (1, 1))
        rows = frame_rows(render_ansi(screen, cursor=False, selection=selection))
        self.assertIn("\x1b[7m", render_ansi(screen, cursor=False, selection=selection))
        self.assertEqual(rows[0][2:], "cd")
        self.assertEqual(rows[1][:2], "ef")

    def test_the_highlight_follows_its_text_when_scrolled_back(self):
        screen, pointer = scrollable()
        pointer.scroll(1)
        offset = pointer.scroll_offset
        screen.pen.reset()
        screen.move(0, 0)
        selection = Selection((0, 0), (0, 1))
        frame = render_ansi(screen, offset=offset, cursor=False, selection=selection)
        rows = frame.split("\r\n")
        self.assertIn("\x1b[7m", rows[offset])
        if offset:
            self.assertNotIn("\x1b[7m", rows[offset - 1])

    def test_a_reverse_cell_is_toggled_not_left_flat(self):
        screen = Screen(1, 3)
        screen.write("abc")
        screen.grid[0][0] = Cell(ch="a", reverse=True)
        selection = Selection((0, 0), (0, 0))
        frame = render_ansi(screen, cursor=False, selection=selection)
        self.assertNotIn("\x1b[7ma", frame)


class TestInteractiveMouse(unittest.TestCase):
    def test_interactive_enables_and_releases_the_host_mouse(self):
        code = ("from stitchreaperos.terminal.app import interactive; "
                "raise SystemExit(interactive(['/bin/true']))")
        master, slave = pty.openpty()
        process = subprocess.Popen(
            [sys.executable, "-c", code],
            stdin=slave, stdout=slave, stderr=slave,
            close_fds=True, cwd=str(ROOT),
        )
        os.close(slave)
        output = bytearray()
        deadline = time.time() + 15
        try:
            while time.time() < deadline:
                try:
                    chunk = os.read(master, 65536)
                except OSError:
                    break
                if not chunk:
                    break
                output += chunk
        finally:
            process.wait(timeout=10)
            os.close(master)
        self.assertEqual(process.returncode, 0, output.decode("utf-8", "replace"))
        self.assertNotIn(b"Traceback", output)
        self.assertIn(MOUSE_ENABLE.encode("ascii"), output)
        self.assertIn(MOUSE_DISABLE.encode("ascii"), output)
        self.assertLess(output.index(MOUSE_ENABLE.encode("ascii")),
                        output.index(MOUSE_DISABLE.encode("ascii")))

    def test_the_constants_are_the_dec_modes_we_expect(self):
        self.assertEqual(MOUSE_ENABLE, "\x1b[?1000h\x1b[?1006h")
        self.assertEqual(MOUSE_DISABLE, "\x1b[?1006l\x1b[?1000l")


if __name__ == "__main__":
    unittest.main()
