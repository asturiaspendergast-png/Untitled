"""A command longer than one visual line, typed and edited in a real PTY.

GNU readline assumes the prompt fits on one line; with that guaranteed, a
wrapped command redraws cleanly in the cell grid. These tests drive the real
StitchRIP shell through the emulator, one keystroke at a time, and compare the
final rows exactly so a stray fragment fails the run.
"""
from __future__ import annotations

import sys
import unittest

from stitchreaperos.terminal.app import run_headless

COLS = 30
PROMPT = "$ "


def type_then_edit(command: str, *, deletes: int) -> tuple[list[str], str]:
    # Wait for the prompt first: bytes sent before readline starts are echoed
    # by the tty line discipline and would never exercise its redraw.
    steps = [("wait", PROMPT)]
    steps += [("write", ch.encode()) for ch in command]
    steps += [("write", b"\x7f") for _ in range(deletes)]
    steps += [("write", b"\n"), ("write", b"exit\n")]
    terminal = run_headless(
        [sys.executable, "-m", "stitchreaperos.terminal.shell"],
        rows=16, cols=COLS, script=steps, feed_delay=0.02, timeout=40,
    )
    return list(terminal.screen.lines(trim=False)), terminal.screen.text(trim=True)


class TestLongLineRedraw(unittest.TestCase):
    def prompt_rows(self, lines: list[str]) -> int:
        for index, line in enumerate(lines):
            if line.startswith(PROMPT) and "exit" not in line:
                return index
        self.fail(f"no prompt row in {lines!r}")

    def row(self, lines: list[str], index: int, text: str) -> None:
        """One visual row, padded: a shifted wrap fails on the exact cell."""
        self.assertEqual(lines[index], text.ljust(COLS), f"row {index}")

    def test_three_line_command_types_and_executes_cleanly(self):
        command = "echo " + "cd " * 26
        lines, _ = type_then_edit(command, deletes=0)
        row = self.prompt_rows(lines)
        # The command occupies three visual rows: 28, 30 and 22 columns.
        self.row(lines, row, PROMPT + command[:28])
        self.row(lines, row + 1, command[28:58])
        self.row(lines, row + 2, command[58:])
        # The echo output follows on its own wrapped rows, then the prompt;
        # a leftover fragment row would shift the prompt down.
        output = " ".join(["cd"] * 26)
        reuse = "".join(lines[row + 3:row + 6])
        self.assertEqual(reuse.rstrip(), output)
        self.assertTrue(lines[row + 6].startswith(PROMPT + "exit"), lines[row + 6])

    def test_editing_a_three_line_command_leaves_no_fragments(self):
        command = "echo " + "ab " * 22
        lines, _ = type_then_edit(command, deletes=40)
        row = self.prompt_rows(lines)
        # Forty deletions shorten the 71-character command to 31, still two
        # visual rows; nothing from the longer line may survive behind it.
        self.row(lines, row, PROMPT + command[:28])
        self.row(lines, row + 1, command[28:31])
        output = " ".join(command[5:31].split())
        self.assertEqual(lines[row + 2].rstrip(), output)
        self.assertTrue(lines[row + 3].startswith(PROMPT + "exit"), lines[row + 3])


if __name__ == "__main__":
    unittest.main()
