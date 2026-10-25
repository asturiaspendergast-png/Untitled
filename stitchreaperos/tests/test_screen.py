"""The cell grid: wrapping, scrolling, wide characters, resize, alt screen."""
from __future__ import annotations

import unittest

from stitchreaperos.terminal.screen import Cell, Screen, char_width


class TestWriting(unittest.TestCase):
    def test_text_lands_in_cells(self):
        screen = Screen(3, 10)
        screen.write("hello")
        self.assertEqual(screen.row_text(0), "hello     ")
        self.assertEqual(screen.col, 5)

    def test_wrap_is_deferred_until_the_next_character(self):
        screen = Screen(3, 5)
        screen.write("abcde")
        self.assertEqual(screen.row_text(0), "abcde")
        self.assertTrue(screen.wrap_pending)
        screen.write("f")
        self.assertEqual(screen.row_text(1)[0], "f")
        self.assertEqual(screen.row, 1)

    def test_newline_scrolls_at_the_bottom(self):
        # A terminal's LF moves down without returning the carriage, exactly as
        # a real VT does; programs send CRLF. The test sends both.
        screen = Screen(2, 8)
        for line in ("one", "two", "three"):
            screen.write(line)
            screen.carriage_return()
            screen.newline()
        self.assertEqual(screen.row_text(0).strip(), "three")
        self.assertTrue(any("one" in "".join(c.ch for c in row) for row in screen.scrollback))

    def test_carriage_return_and_backspace(self):
        screen = Screen(2, 8)
        screen.write("abcd")
        screen.carriage_return()
        screen.write("x")
        self.assertEqual(screen.row_text(0)[:4], "xbcd")
        screen.backspace()
        self.assertEqual(screen.col, 0)

    def test_wide_character_takes_two_cells(self):
        self.assertEqual(char_width("界"), 2)
        screen = Screen(2, 6)
        screen.write("a界b")
        self.assertEqual(screen.row_text(0)[:3], "a界b")
        self.assertTrue(screen.grid[0][2].wide_tail)
        self.assertEqual(screen.col, 4)

    def test_combining_mark_attaches_without_moving(self):
        screen = Screen(2, 4)
        screen.write("e")
        screen.write("\u0301")
        self.assertEqual(screen.grid[0][0].ch, "e\u0301")
        self.assertEqual(screen.col, 1)

    def test_control_characters_are_not_cells(self):
        screen = Screen(2, 4)
        screen.write("\x00\x01")
        self.assertEqual(screen.row_text(0), "    ")


class TestErasing(unittest.TestCase):
    def test_erase_to_end_of_line(self):
        screen = Screen(2, 8)
        screen.write("abcdef")
        screen.move(0, 2)
        screen.erase_line(0)
        self.assertEqual(screen.row_text(0), "ab      ")

    def test_erase_display_clears_rows(self):
        screen = Screen(3, 6)
        screen.write("aaa")
        screen.move(1, 0)
        screen.erase_display(0)
        self.assertEqual(screen.text(trim=False).splitlines()[1].strip(), "")
        self.assertEqual(screen.text(trim=False).splitlines()[2].strip(), "")

    def test_insert_and_delete_characters(self):
        screen = Screen(1, 8)
        screen.write("abcdef")
        screen.move(0, 2)
        screen.insert_characters(2)
        self.assertEqual(screen.row_text(0), "ab  cdef")
        screen.move(0, 2)
        screen.delete_characters(2)
        self.assertEqual(screen.row_text(0), "abcdef  ")

    def test_insert_and_delete_lines(self):
        screen = Screen(3, 4)
        screen.write("1")
        screen.newline()
        screen.write("2")
        screen.move(0, 0)
        screen.insert_lines(1)
        self.assertEqual(screen.row_text(0).strip(), "")
        self.assertEqual(screen.row_text(1).strip(), "1")
        screen.move(0, 0)
        screen.delete_lines(1)
        self.assertEqual(screen.row_text(0).strip(), "1")


class TestCursorAndModes(unittest.TestCase):
    def test_save_and_restore(self):
        screen = Screen(4, 8)
        screen.move(2, 3)
        screen.pen.bold = True
        screen.save_cursor()
        screen.move(0, 0)
        screen.pen.reset()
        screen.restore_cursor()
        self.assertEqual((screen.row, screen.col), (2, 3))
        self.assertTrue(screen.pen.bold)

    def test_alternate_screen_round_trip(self):
        screen = Screen(3, 8)
        screen.write("main")
        screen.enter_alternate_screen()
        self.assertTrue(screen.in_alternate_screen)
        screen.write("alt")
        self.assertEqual(screen.row_text(0), "alt     ")
        screen.leave_alternate_screen()
        self.assertFalse(screen.in_alternate_screen)
        self.assertEqual(screen.row_text(0), "main    ")

    def test_scroll_region_keeps_rows_outside_it(self):
        screen = Screen(5, 4)
        for index in range(5):
            screen.move(index, 0)
            screen.write(str(index))
        screen.set_scroll_region(1, 3)
        screen.move(3, 0)
        screen.newline()
        self.assertEqual(screen.row_text(0).strip(), "0")
        self.assertEqual(screen.row_text(4).strip(), "4")
        self.assertEqual(screen.row_text(1).strip(), "2")

    def test_resize_crops_and_pads_without_moving_text(self):
        screen = Screen(2, 6)
        screen.write("abcdef")
        screen.resize(4, 4)
        self.assertEqual(screen.rows, 4)
        self.assertEqual(screen.row_text(0), "abcd")
        screen.resize(2, 8)
        self.assertEqual(screen.row_text(0), "abcd    ")

    def test_reset_clears_everything(self):
        screen = Screen(2, 4)
        screen.write("x")
        screen.pen.bold = True
        screen.reset()
        self.assertEqual(screen.text(trim=False), "\n".join(["    ", "    "]))
        self.assertFalse(screen.pen.bold)

    def test_blank_cell_recognises_attributes(self):
        self.assertTrue(Cell().is_blank())
        self.assertFalse(Cell(bold=True).is_blank())
        self.assertFalse(Cell(bg=1).is_blank())


if __name__ == "__main__":
    unittest.main()
