"""Bracketed paste: markers, split reads, and never turning a block into commands."""
from __future__ import annotations

import unittest

from stitchreaperos.terminal.paste import (
    END, START, PasteFilter, has_markers, normalize_block, normalize_line,
)


class TestNormalizeBlock(unittest.TestCase):
    def test_newlines_become_spaces(self):
        self.assertEqual(normalize_block(b"one\ntwo"), b"one two")

    def test_crlf_is_one_space(self):
        self.assertEqual(normalize_block(b"one\r\ntwo"), b"one two")

    def test_lone_cr_is_one_space(self):
        self.assertEqual(normalize_block(b"one\rtwo"), b"one two")

    def test_plain_block_is_untouched(self):
        self.assertEqual(normalize_block(b"one two"), b"one two")

    def test_control_bytes_and_escape_sequences_are_removed(self):
        block = b"a\x00b\t c\x1b[31mred\x1b[0m\x1b]0;title\x07"
        self.assertEqual(normalize_block(block), b"ab  cred")

    def test_tab_becomes_a_space_not_a_completion(self):
        self.assertEqual(normalize_block(b"one\ttwo"), b"one two")


class TestPasteFilter(unittest.TestCase):
    def test_plain_input_passes_through(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(b"hello"), b"hello")
        self.assertEqual(stream.feed(b" world"), b" world")

    def test_block_is_stripped_and_folded(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(START + b"echo one\necho two" + END),
                         b"echo one echo two")

    def test_markers_split_across_reads(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(b"\x1b[20"), b"")
        self.assertEqual(stream.feed(b"0~one\ntwo"), b"")
        self.assertEqual(stream.feed(b"\x1b[20"), b"")
        self.assertEqual(stream.feed(b"1~"), b"one two")

    def test_content_outside_the_markers_is_kept(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(b"A" + START + b"x\ny" + END + b"B"), b"Ax yB")

    def test_empty_block_emits_nothing(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(START + END), b"")

    def test_crlf_in_a_block(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(START + b"a\r\nb" + END), b"a b")

    def test_a_lone_escape_is_held_then_released(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(b"\x1b"), b"")
        self.assertEqual(stream.feed(b"[A"), b"\x1b[A")

    def test_flush_returns_a_held_marker_prefix(self):
        stream = PasteFilter()
        self.assertEqual(stream.feed(b"\x1b[20"), b"")
        self.assertEqual(stream.flush(), b"\x1b[20")

    def test_active_state_tracks_the_block(self):
        stream = PasteFilter()
        stream.feed(START + b"half")
        self.assertTrue(stream.active)
        stream.feed(END)
        self.assertFalse(stream.active)


class TestShellFallback(unittest.TestCase):
    def test_markers_are_stripped_and_newlines_folded(self):
        text = "echo " + START.decode() + "one\ntwo" + END.decode()
        self.assertEqual(normalize_line(text), "echo one two")

    def test_plain_text_is_untouched(self):
        self.assertEqual(normalize_line("echo one"), "echo one")

    def test_newlines_without_markers_are_folded(self):
        # Readline may strip 200~/201~ and leave the block's newlines behind.
        self.assertEqual(normalize_line("echo one\necho two"), "echo one echo two")

    def test_line_fallback_removes_controls(self):
        self.assertEqual(normalize_line("a\x00b\t c\x1b[31mred\x1b[0m"), "ab  cred")

    def test_has_markers(self):
        self.assertTrue(has_markers(START.decode() + "x" + END.decode()))
        self.assertFalse(has_markers("x"))


if __name__ == "__main__":
    unittest.main()
