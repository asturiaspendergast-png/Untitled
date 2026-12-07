"""The emulator end to end: a real child, a real screen, a rendered frame."""
from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.terminal.app import default_command, render_ansi, render_plain, run_headless
from stitchreaperos.terminal.screen import Screen


class TestHeadless(unittest.TestCase):
    def run_python(self, code: str, **kwargs):
        return run_headless([sys.executable, "-c", code], timeout=10.0, **kwargs)

    def test_plain_output_lands_on_the_screen(self):
        terminal = self.run_python("print('alpha'); print('beta')", rows=6, cols=20)
        self.assertEqual(terminal.screen.row_text(0).strip(), "alpha")
        self.assertEqual(terminal.screen.row_text(1).strip(), "beta")

    def test_escape_sequences_are_interpreted_not_printed(self):
        terminal = self.run_python("print('\\x1b[31mred\\x1b[0m')", rows=4, cols=20)
        self.assertEqual(terminal.screen.row_text(0).strip(), "red")
        self.assertEqual(terminal.screen.grid[0][0].fg, 1)

    def test_cursor_addressing_works_through_a_pty(self):
        terminal = self.run_python("print('\\x1b[2J\\x1b[3;4HX', end='')", rows=5, cols=12)
        self.assertEqual(terminal.screen.row_text(2)[3], "X")

    def test_utf8_survives_the_pipe(self):
        terminal = self.run_python("print('café')", rows=4, cols=20)
        self.assertIn("café", terminal.screen.row_text(0))

    def test_child_is_told_it_has_a_colour_terminal(self):
        terminal = self.run_python(
            "import os; print(os.environ.get('TERM'), os.environ.get('COLORTERM'))",
            rows=4, cols=60)
        row = terminal.screen.row_text(0)
        self.assertIn("xterm-256color", row)
        self.assertIn("truecolor", row)

    def test_transcript_records_the_child_byte_stream(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "session.log"
            self.run_python("print('recorded')", rows=4, cols=20, transcript=str(path))
            data = path.read_bytes()
        self.assertIn(b"recorded", data)

    def test_transcript_is_replayable_as_a_terminal_stream(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "session.log"
            self.run_python("print('\\x1b[31mred\\x1b[0m')", rows=4, cols=20,
                            transcript=str(path))
            from stitchreaperos.terminal.ansi import AnsiParser
            screen = Screen(4, 20)
            AnsiParser(screen).feed_bytes(path.read_bytes())
        self.assertEqual(screen.row_text(0).strip(), "red")
        self.assertEqual(screen.grid[0][0].fg, 1)


class TestLiveUpgrades(unittest.TestCase):
    def shell(self, **kwargs):
        options = dict(rows=12, cols=70, timeout=25, feed_delay=0.6)
        options.update(kwargs)
        return run_headless(default_command(), **options)

    def test_mixed_pipeline_through_a_real_pty(self):
        terminal = self.shell(script=[
            ("write", b"printf '6*7\\n' | calc\r"),
            ("write", b"exit\r"),
        ])
        self.assertIn("42", terminal.screen.text())

    def test_bracketed_paste_becomes_one_line_in_the_glass(self):
        terminal = self.shell(rows=14, cols=70, normalize_paste=True, script=[
            ("write", b"\x1b[200~echo paste-one\necho paste-two\x1b[201~\r"),
            ("write", b"exit\r"),
        ])
        # Newlines fold to spaces, so the block is one command whose arguments
        # are the original words; the second "echo" stays an argument.
        self.assertIn("paste-one echo paste-two", terminal.screen.text())

    def test_resize_mid_session_reaches_the_shell(self):
        terminal = self.shell(rows=30, cols=100, script=[
            ("write", b"ver\r"),
            ("resize", (20, 60)),
            ("write", b"ver\r"),
            ("write", b"exit\r"),
        ])
        text = terminal.screen.text()
        self.assertEqual((terminal.screen.rows, terminal.screen.cols), (20, 60))
        self.assertIn("100x30", text)
        self.assertIn("60x20", text)

    def test_expansion_and_source_arguments_through_a_real_pty(self):
        with tempfile.TemporaryDirectory() as folder:
            script = Path(folder) / "args.stitch"
            script.write_text("echo one=$1 count=$#\nreturn 7\n", encoding="utf-8")
            terminal = self.shell(rows=16, cols=80, script=[
                ("write", b"set NAME=pty\r"),
                ("write", b"echo hello $NAME\r"),
                ("write", (f"source {script} alpha 'two words'\r").encode()),
                ("write", b"echo status=$?\r"),
                ("write", b"exit\r"),
            ])
        text = terminal.screen.text()
        self.assertIn("hello pty", text)
        self.assertIn("one=alpha count=2", text)
        self.assertIn("status=7", text)

    def test_pager_repages_after_a_real_sigwinch(self):
        with tempfile.TemporaryDirectory() as folder:
            # A minimal prompt is two columns wide, so the shell's closing
            # prompt-and-echo cannot wrap and scroll a paged line off the
            # screen; the default prompt carries the working directory, which
            # made this test depend on where the checkout lives.
            home = Path(folder) / "config"
            home.mkdir()
            (home / "config.json").write_text(json.dumps({"prompt": "minimal"}),
                                             encoding="utf-8")
            path = Path(folder) / "long.txt"
            path.write_text("\n".join(f"line-{index}" for index in range(80)) + "\n",
                            encoding="utf-8")
            terminal = self.shell(rows=30, cols=80, feed_delay=1.2,
                                  env={"STITCHRIP_HOME": str(home)}, script=[
                ("write", b"\r"),
                ("write", (f"page {path}\r").encode()),
                ("resize", (10, 80)),
                ("write", b" "),
                ("write", b"q"),
                ("write", b"exit\r"),
            ])
        text = terminal.screen.text()
        self.assertEqual((terminal.screen.rows, terminal.screen.cols), (10, 80))
        # A 10-row window pages seven lines; the second page starts at line-27.
        for index in range(27, 34):
            self.assertIn(f"line-{index}", text)
        self.assertNotIn("line-40", text)


class TestChildEnvironment(unittest.TestCase):
    def test_dumb_term_is_promoted_to_what_the_emulator_supports(self):
        from unittest import mock
        from stitchreaperos.terminal.app import child_env

        with mock.patch.dict("os.environ", {"TERM": "dumb", "COLORTERM": ""}, clear=True):
            env = child_env()
        self.assertEqual(env["TERM"], "xterm-256color")
        self.assertEqual(env["COLORTERM"], "truecolor")
        self.assertEqual(env["TERM_PROGRAM"], "stitchrip")

    def test_unknown_term_is_promoted_to_what_the_emulator_supports(self):
        from unittest import mock
        from stitchreaperos.terminal.app import child_env

        with mock.patch.dict("os.environ", {"TERM": "unknown", "COLORTERM": ""}, clear=True):
            env = child_env()
        self.assertEqual(env["TERM"], "xterm-256color")

    def test_a_real_term_is_not_overwritten(self):
        from unittest import mock
        from stitchreaperos.terminal.app import child_env

        with mock.patch.dict("os.environ", {"TERM": "screen-256color"}, clear=True):
            self.assertEqual(child_env()["TERM"], "screen-256color")


class TestRenderer(unittest.TestCase):
    def test_ansi_renderer_emits_styles_and_cursor(self):
        screen = Screen(2, 6)
        screen.write("hi")
        screen.pen.bold = True
        screen.write("!")
        frame = render_ansi(screen)
        self.assertTrue(frame.startswith("\x1b[H"))
        self.assertIn("\x1b[1m", frame)
        self.assertIn("\x1b[1;4H", frame)  # cursor parked after "hi!"
        self.assertIn("\x1b[?25h", frame)

    def test_cursor_hidden_when_the_screen_says_so(self):
        screen = Screen(1, 4)
        screen.cursor_visible = False
        self.assertIn("\x1b[?25l", render_ansi(screen))

    def test_plain_renderer_trims_trailing_space(self):
        screen = Screen(3, 10)
        screen.write("one")
        self.assertEqual(render_plain(screen).splitlines()[0], "one")

    def test_resize_keeps_the_terminal_consistent(self):
        terminal = run_headless([sys.executable, "-c", "print('x' * 40)"], rows=4, cols=50)
        terminal.resize(6, 20)
        self.assertEqual(terminal.screen.rows, 6)
        self.assertEqual(terminal.screen.cols, 20)
        self.assertEqual(terminal.session.rows, 6)


if __name__ == "__main__":
    unittest.main()


class TestSnapshot(unittest.TestCase):
    def test_snapshot_dimensions_and_colour(self):
        from stitchreaperos.terminal.snapshot import render_screen

        screen = Screen(2, 10)
        screen.pen.fg = 1      # red
        screen.pen.bg = 4      # blue
        screen.write("R")
        canvas = render_screen(screen, scale=2, padding=4)
        self.assertEqual(canvas.width, 4 * 2 + 10 * 12)
        self.assertEqual(canvas.height, 4 * 2 + 2 * 16)
        # First '#' of the R glyph sits at the top-left of the cell.
        offset = (4 * canvas.width + 4) * 3
        self.assertEqual(tuple(canvas.pixels[offset:offset + 3]), (205, 49, 49))

    def test_snapshot_is_a_png(self):
        from stitchreaperos.terminal.snapshot import save_screen
        import tempfile
        from pathlib import Path

        screen = Screen(1, 4)
        screen.write("ok")
        with tempfile.TemporaryDirectory() as folder:
            digest = save_screen(screen, Path(folder) / "frame.png")
            data = (Path(folder) / "frame.png").read_bytes()
        self.assertTrue(data.startswith(b"\x89PNG"))
        self.assertEqual(len(digest), 64)
