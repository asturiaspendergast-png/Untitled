"""The emulator: keys in, bytes to the child, cells to the glass.

Three pieces already exist: a :class:`Session` (the child), an
:class:`AnsiParser` (the child's instructions) and a :class:`Screen` (the cells).
This file is the loop that joins them and the renderer that paints the cells,
plus a headless mode used by the tests and by anything that needs a frame as
text rather than as pixels.

Interactive use needs raw mode, so Ctrl-C, Ctrl-D, arrows and Ctrl-Z reach the
child instead of being eaten by the local shell. On Windows the same loop runs
with ``msvcrt`` for keys and no resize events; that limitation is printed once
rather than hidden.
"""
from __future__ import annotations

import argparse
import os
import select
import shutil
import signal
import sys
import time

from dataclasses import replace
from pathlib import Path

from .ansi import AnsiParser
from .mouse import MouseEvent, Pointer
from .paste import PasteFilter
from .screen import Cell, Screen
from .session import IS_WINDOWS, Session, open_session

DETACH = b"\x1d"  # Ctrl-] leaves the emulator without killing the child.

#: Ask the host terminal for SGR mouse reports, and give the mouse back on
#: exit. 1006 is the encoding; 1000 is press/release only (no motion flood).
MOUSE_ENABLE = "\x1b[?1000h\x1b[?1006h"
MOUSE_DISABLE = "\x1b[?1006l\x1b[?1000l"


# ---------------------------------------------------------------- rendering
def _row_ansi(cells: list[Cell]) -> str:
    out: list[str] = []
    previous: str | None = None
    link: str | None = None
    for cell in cells:
        if cell.wide_tail:
            continue
        if cell.link != link:
            if link is not None:
                out.append("\x1b]8;;\x1b\\")
            if cell.link is not None:
                out.append(f"\x1b]8;;{cell.link}\x1b\\")
            link = cell.link
        style = cell.ansi()
        if style != previous:
            out.append(style)
            previous = style
        out.append(cell.ch)
    if link is not None:
        out.append("\x1b]8;;\x1b\\")
    if previous is not None:
        out.append("\x1b[0m")
    return "".join(out)


def display_rows(screen: Screen, offset: int = 0) -> list[list[Cell]]:
    """The rows the glass should show, history first when scrolled back.

    Scrollback rows can predate a resize, so every row is clipped or padded to
    the current width. A frame is always exactly ``screen.rows`` rows of
    ``screen.cols`` cells, whatever history contains.
    """
    offset = max(0, min(int(offset), len(screen.scrollback)))
    if offset == 0:
        source = screen.grid
    else:
        source = list(screen.scrollback[-offset:])
        source += screen.grid[: screen.rows - len(source)]
    rows: list[list[Cell]] = []
    for row in source:
        cells = list(row[: screen.cols])
        if len(cells) < screen.cols:
            cells.extend(Cell() for _ in range(screen.cols - len(cells)))
        rows.append(cells)
    return rows[: screen.rows]


def highlight_selection(
    screen: Screen,
    rows: list[list[Cell]],
    selection: object | None,
    offset: int = 0,
) -> list[list[Cell]]:
    """Invert the selected cells in place of the rows being displayed.

    A selection is held in grid coordinates, so when the view is scrolled back
    the highlight moves with the text instead of painting whatever now sits at
    the same row number.
    """
    if selection is None:
        return rows
    (first_row, first_col), (last_row, last_col) = selection.ordered  # type: ignore[attr-defined]
    offset = max(0, int(offset))
    for index, row in enumerate(rows):
        grid_row = index - offset
        if not first_row <= grid_row <= last_row:
            continue
        start = first_col if grid_row == first_row else 0
        end = last_col if grid_row == last_row else screen.cols - 1
        for col in range(max(0, start), min(screen.cols - 1, end) + 1):
            row[col] = replace(row[col], reverse=not row[col].reverse)
    return rows


def render_ansi(
    screen: Screen,
    *,
    cursor: bool = True,
    home: bool = True,
    offset: int = 0,
    selection: object | None = None,
) -> str:
    """A full frame as an ANSI string, one style run per stretch of cells.

    ``offset`` walks the scrollback (positive = back); the cursor is hidden
    while the view is not at the live screen. ``selection`` is drawn in reverse
    video, mapped through the same offset so it stays on its text.
    """
    offset = max(0, min(int(offset), len(screen.scrollback)))
    rows = highlight_selection(screen, display_rows(screen, offset), selection, offset)
    parts: list[str] = ["\x1b[H" if home else ""]
    for index in range(screen.rows):
        parts.append(_row_ansi(rows[index]))
        parts.append("\x1b[K")
        if index != screen.rows - 1:
            parts.append("\r\n")
    if cursor and offset == 0 and screen.cursor_visible:
        parts.append(f"\x1b[{screen.row + 1};{screen.col + 1}H\x1b[?25h")
    else:
        parts.append("\x1b[?25l")
    parts.append("\x1b[0m")
    return "".join(parts)


def render_plain(screen: Screen) -> str:
    return screen.text(trim=True)


# ------------------------------------------------------------------ terminal
def child_env() -> dict[str, str]:
    """Advertise the emulator's real capabilities to the child.

    Without this a container with no TERM hands the child ``dumb``, and every
    program that could use colour or a window size gives up. This emulator does
    have a size and does support 256 colours and truecolour, so it says so.
    """
    env = dict(os.environ)
    if env.get("TERM") in (None, "", "dumb", "unknown"):
        env["TERM"] = "xterm-256color"
    if not env.get("COLORTERM"):
        env["COLORTERM"] = "truecolor"
    if not env.get("TERM_PROGRAM"):
        env["TERM_PROGRAM"] = "stitchrip"
    return env


class Terminal:
    """The emulator state: one child, one screen, one parser."""

    def __init__(self, session: Session, screen: Screen | None = None,
                 transcript: str | Path | None = None) -> None:
        self.session = session
        self.screen = screen or Screen(session.rows, session.cols)
        self.parser = AnsiParser(
            self.screen,
            on_title=self._on_title,
            on_reply=session.write,
        )
        self.dirty = True
        #: The last 64 decoded mouse reports, oldest first, for the chrome.
        self.mouse_events: list[MouseEvent] = []
        #: Local wheel/selection behaviour, unused while a child claims reports.
        self.pointer = Pointer(self.screen)
        self.transcript_path = str(transcript) if transcript else None
        self._transcript = None
        if transcript:
            path = Path(transcript)
            path.parent.mkdir(parents=True, exist_ok=True)
            self._transcript = open(path, "ab")

    def close(self) -> None:
        if self._transcript is not None:
            try:
                self._transcript.close()
            finally:
                self._transcript = None

    def _on_title(self, title: str) -> None:
        self.screen.title = title

    def pump(self) -> bool:
        """Move whatever the child has produced into the screen."""
        chunk = self.session.drain()
        if not chunk:
            return False
        if self._transcript is not None:
            self._transcript.write(chunk)
            self._transcript.flush()
        self.parser.feed_bytes(chunk)
        self.dirty = True
        return True

    def resize(self, rows: int, cols: int) -> None:
        if rows < 1 or cols < 1 or (rows, cols) == (self.screen.rows, self.screen.cols):
            return
        self.screen.resize(rows, cols)
        self.session.resize(rows, cols)
        self.dirty = True

    def write(self, data: bytes) -> None:
        """Feed host input, keeping mouse reports out of an unclaimed child.

        The interactive glass asks the host terminal for SGR reports. A child
        that enabled reporting owns every report byte; otherwise the report is
        the glass's own selection or scroll wheel, and typing it into a shell
        prompt would corrupt the line. Ordinary input is forwarded untouched.
        """
        text = data.decode("utf-8", "replace")
        if self.parser.mouse.enabled:
            # The child asked for tracking, possibly in another encoding than
            # the SGR the host sends; translate rather than forward raw bytes.
            translated, events = self.parser.mouse.translate(
                text, self.parser.mouse.protocol)
            outgoing = data if translated == text else translated.encode("utf-8")
        else:
            clean, events = self.parser.mouse.decode_and_strip(text)
            outgoing = data if clean == text else clean.encode("utf-8")
        for event in events:
            self.mouse_events.append(event)
            action = self.pointer.handle(event, claimed=self.parser.mouse.enabled)
            if action in ("scroll", "select"):
                self.dirty = True
        if len(self.mouse_events) > 64:
            del self.mouse_events[:-64]
        if outgoing:
            self.session.write(outgoing)

    # ------------------------------------------------------ pointer conveniences
    @property
    def selection_text(self) -> str:
        return self.pointer.text()

    @property
    def scroll_offset(self) -> int:
        return self.pointer.scroll_offset

    def scroll(self, rows: int) -> int:
        """Scroll the history; positive goes back. Returns the new offset."""
        self.dirty = True
        return self.pointer.scroll(rows)

    def visible_lines(self) -> list[str]:
        return self.pointer.lines()

    def alive(self) -> bool:
        return self.session.poll() is None


# ------------------------------------------------------------------- headless
def run_headless(command: list[str] | None, *, rows: int = 24, cols: int = 80,
                 timeout: float = 10.0, quiet: float = 0.4,
                 feed: list[str] | None = None, feed_delay: float = 0.3,
                 transcript: str | None = None,
                 script: list[tuple[str, object]] | None = None,
                 normalize_paste: bool = False,
                 env: dict[str, str] | None = None,
                 cwd: str | Path | None = None) -> Terminal:
    """Run a child with no local terminal and return the final screen.

    ``feed`` types lines into the child, which is how an interactive shell can
    be captured as a real session instead of as a list of one-shot commands.
    ``script`` is the lower-level form: a list of ``("write", bytes)``,
    ``("resize", (rows, cols))``, ``("wait", text)`` or ``("call", fn)`` steps,
    used by the tests to wait for a prompt, resize or paste in the middle of a
    session. A ``wait`` step holds the queue until the screen contains the text,
    so keystrokes are never fed to a shell that has not drawn its prompt yet.
    ``normalize_paste`` routes those writes through the same bracketed-paste
    filter the interactive glass uses.
    """
    steps: list[tuple[str, object]] = []
    if script is not None:
        steps = list(script)
    elif feed:
        steps = [("write", (line + "\n").encode("utf-8")) for line in feed]
    paste_filter = PasteFilter() if normalize_paste else None
    child = child_env()
    if env:
        child.update(env)
    session = open_session(command, rows=rows, cols=cols, env=child,
                           cwd=str(cwd) if cwd is not None else None)
    terminal = Terminal(session, transcript=transcript)
    deadline = time.time() + timeout
    started = time.time()
    sent = 0
    try:
        while time.time() < deadline:
            if sent < len(steps) and time.time() - started > feed_delay * (sent + 1):
                action, value = steps[sent]
                if action == "wait":
                    if str(value) in terminal.screen.text(trim=False):
                        sent += 1
                else:
                    if action == "write":
                        data = value if isinstance(value, bytes) else str(value).encode("utf-8")
                        if paste_filter is not None:
                            data = paste_filter.feed(data)
                        session.write(data)
                    elif action == "resize":
                        new_rows, new_cols = value  # type: ignore[misc]
                        terminal.resize(int(new_rows), int(new_cols))
                    elif action == "call" and callable(value):
                        value(session)
                    sent += 1
            terminal.pump()
            if session.poll() is not None:
                # The child has exited, but its last writes may still be in the
                # reader thread. Drain until the pipe is quiet, not once.
                quiet_since = time.time()
                while time.time() - quiet_since < quiet and time.time() < deadline:
                    if terminal.pump():
                        quiet_since = time.time()
                    else:
                        time.sleep(0.01)
                break
            time.sleep(0.01)
    finally:
        terminal.close()
        session.close()
    return terminal


# ------------------------------------------------------------------ interactive
def _install_resize(handler) -> None:
    if IS_WINDOWS or not hasattr(signal, "SIGWINCH"):
        return
    signal.signal(signal.SIGWINCH, handler)


def _local_size(default: tuple[int, int]) -> tuple[int, int]:
    try:
        size = shutil.get_terminal_size()
        return size.lines, size.columns
    except OSError:
        return default


def interactive(command: list[str] | None, *, fps: float = 30.0,
                transcript: str | None = None) -> int:
    rows, cols = _local_size((24, 80))
    session = open_session(command, rows=rows, cols=cols, env=child_env())
    terminal = Terminal(session, transcript=transcript)
    # Only the StitchRIP shell is given paste folding: arbitrary children may
    # want the newlines (an editor, a REPL), and guessing wrong corrupts a paste.
    paste_filter = PasteFilter() if command == default_command() else None

    if IS_WINDOWS:
        return _interactive_windows(terminal, fps=fps)

    import termios
    import tty

    stdin = sys.stdin.fileno()
    stdout = sys.stdout.fileno()
    saved = termios.tcgetattr(stdin)

    def on_resize(signum, frame):  # noqa: ANN001
        new_rows, new_cols = _local_size((terminal.screen.rows, terminal.screen.cols))
        terminal.resize(new_rows, new_cols)

    _install_resize(on_resize)
    tty.setraw(stdin)
    sys.stdout.write("\x1b[?1049h\x1b[?25l" + MOUSE_ENABLE)
    if paste_filter is not None:
        sys.stdout.write("\x1b[?2004h")
    sys.stdout.flush()
    frame_budget = 1.0 / max(1.0, fps)
    try:
        while True:
            ready, _, _ = select.select([stdin], [], [], 1.0 / max(1.0, fps))
            if ready:
                data = os.read(stdin, 4096)
                if not data:
                    break
                if paste_filter is not None:
                    data = paste_filter.feed(data)
                if DETACH in data:
                    break
                terminal.write(data)
            if terminal.pump():
                terminal.dirty = True
            if terminal.dirty:
                os.write(stdout, render_ansi(
                    terminal.screen,
                    offset=terminal.scroll_offset,
                    selection=terminal.pointer.selection,
                ).encode("utf-8"))
                terminal.dirty = False
            if session.poll() is not None:
                terminal.pump()
                os.write(stdout, render_ansi(
                    terminal.screen,
                    offset=terminal.scroll_offset,
                    selection=terminal.pointer.selection,
                ).encode("utf-8"))
                break
            time.sleep(min(frame_budget, 0.05))
    except KeyboardInterrupt:
        pass
    finally:
        termios.tcsetattr(stdin, termios.TCSADRAIN, saved)
        sys.stdout.write(MOUSE_DISABLE)
        sys.stdout.write("\x1b[?2004l" if paste_filter is not None else "")
        sys.stdout.write("\x1b[?25h\x1b[?1049l")
        sys.stdout.flush()
        terminal.close()
        session.close()
    return 0


def _interactive_windows(terminal: Terminal, *, fps: float) -> int:
    import msvcrt

    print("StitchRIP: Windows console — no PTY, no resize events (Ctrl-] detaches).")
    try:
        while True:
            if msvcrt.kbhit():
                char = msvcrt.getwch()
                if char == "\x1d":
                    break
                terminal.write(char.encode("utf-8", "replace"))
            terminal.pump()
            if terminal.dirty:
                sys.stdout.write(render_ansi(terminal.screen))
                sys.stdout.flush()
                terminal.dirty = False
            if terminal.session.poll() is not None:
                break
            time.sleep(1.0 / max(1.0, fps))
    finally:
        terminal.close()
        terminal.session.close()
    return 0


# ---------------------------------------------------------------------- main
def default_command() -> list[str]:
    """The child a bare `stitch-terminal` starts: this package's own shell."""
    return [sys.executable, "-m", "stitchreaperos.terminal.shell"]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        prog="stitch-terminal",
        description="StitchReaperOS terminal emulator (StitchRIP inside by default).",
    )
    parser.add_argument("--run", action="append", default=[],
                        help="command to run instead of the shell (repeatable, joined)")
    parser.add_argument("--rows", type=int, default=None)
    parser.add_argument("--cols", type=int, default=None)
    parser.add_argument("--headless", action="store_true",
                        help="run the child, print the final screen, exit")
    parser.add_argument("--ansi", action="store_true", help="print ANSI instead of plain text")
    parser.add_argument("--png", default=None, help="also write the final frame as a PNG")
    parser.add_argument("--png-scale", type=int, default=2)
    parser.add_argument("--send", action="append", default=[],
                        help="type a line into the child (headless; repeatable)")
    parser.add_argument("--feed-delay", type=float, default=0.3)
    parser.add_argument("--timeout", type=float, default=10.0)
    parser.add_argument("--fps", type=float, default=30.0)
    parser.add_argument("--transcript", default=None,
                        help="write the child's raw output to this file (replayable)")
    args = parser.parse_args(argv)

    command = None
    if args.run:
        joined = " ".join(args.run)
        command = [os.environ.get("COMSPEC", "cmd.exe"), "/c", joined] if IS_WINDOWS else ["/bin/sh", "-c", joined]
    if args.headless:
        rows = args.rows or 24
        cols = args.cols or 80
        feed = list(args.send)
        if command is None and feed:
            command = default_command()
            feed.append("exit")  # close the shell so the capture is prompt
        terminal = run_headless(command, rows=rows, cols=cols, timeout=args.timeout,
                                feed=feed or None, feed_delay=args.feed_delay,
                                transcript=args.transcript)
        if args.png:
            from .snapshot import save_screen

            digest = save_screen(terminal.screen, __import__("pathlib").Path(args.png),
                                 scale=args.png_scale)
            print(f"png: {args.png} sha256 {digest[:16]}", file=sys.stderr)
        output = render_ansi(terminal.screen) if args.ansi else render_plain(terminal.screen)
        sys.stdout.write(output + "\n")
        return 0
    if command is None:
        command = default_command()
    return interactive(command, fps=args.fps, transcript=args.transcript)


if __name__ == "__main__":
    sys.exit(main())
