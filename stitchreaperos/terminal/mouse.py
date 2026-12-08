"""Mouse reporting: DEC 1000-1006 and 1015, decoded onto a real model.

Programs that want the mouse announce it with a private mode: 1000 sends
presses and releases, 1002 adds button-drag motion, 1003 adds all motion, and
1005/1006/1015 select the coordinate encoding. A host that ignores those
requests leaves full-screen programs unable to scroll or select, so the parser
records the announced modes and this module decodes the reports that come back
into :class:`MouseEvent` values the host can act on.

Decoding is observational. The report bytes are still forwarded to the child
unchanged, because the program that asked for the mouse is the one that expects
them; StitchRIP keeps its own copy for the chrome. Malformed and truncated
reports produce no event and never reach the screen.
"""
from __future__ import annotations

import re
from dataclasses import dataclass

from .screen import Screen, cells_text

#: DEC private modes this terminal tracks.
MODES = (1000, 1002, 1003, 1005, 1006, 1015)

#: SGR (1006): ``ESC [ < Pb ; Px ; Py M``; final ``m`` marks a release.
_SGR = re.compile(r"\x1b\[<(\d+);(\d+);(\d+)([Mm])")
#: urxvt (1015): the same fields without the ``<``.
_URXVT = re.compile(r"\x1b\[(\d+);(\d+);(\d+)M")

#: A partial report longer than this is treated as malformed, not pending.
MAX_PENDING = 32


@dataclass(frozen=True)
class MouseEvent:
    """One decoded report, with zero-based grid coordinates."""

    button: int
    row: int
    col: int
    action: str
    modifiers: frozenset[str] = frozenset()

    @property
    def is_wheel(self) -> bool:
        return self.button >= 64


def _modifiers(bits: int) -> frozenset[str]:
    found: set[str] = set()
    if bits & 4:
        found.add("shift")
    if bits & 8:
        found.add("alt")
    if bits & 16:
        found.add("ctrl")
    return frozenset(found)


def _event(button_byte: int, row: int, col: int, *, release: bool = False) -> MouseEvent:
    motion = bool(button_byte & 32)
    if button_byte & 64:
        button = 64 + (button_byte & 3)  # 64 wheel up, 65 wheel down
    else:
        button = button_byte & 3
    if motion:
        action = "move"
    elif release:
        action = "release"
    else:
        action = "press"
    return MouseEvent(
        button=button,
        row=max(0, row - 1),
        col=max(0, col - 1),
        action=action,
        modifiers=_modifiers(button_byte),
    )


class MouseMode:
    """Which reporting modes are on, and the decoder for their reports."""

    def __init__(self) -> None:
        self._modes: set[int] = set()
        self._buffer = ""

    # ------------------------------------------------------------- modes
    @property
    def modes(self) -> frozenset[int]:
        return frozenset(self._modes)

    @property
    def enabled(self) -> bool:
        """True when any reporting mode is on (1000, 1002 or 1003)."""
        return bool(self._modes & {1000, 1002, 1003})

    @property
    def reports_motion(self) -> bool:
        return bool(self._modes & {1002, 1003})

    @property
    def protocol(self) -> str:
        """The active encoding; the last set mode wins, as xterm resolves it."""
        if 1006 in self._modes:
            return "sgr"
        if 1015 in self._modes:
            return "urxvt"
        if 1005 in self._modes:
            return "utf8"
        return "x10"

    def set_mode(self, mode: int, enabled: bool) -> bool:
        """Track one DEC mode; return False when it is not a mouse mode."""
        if mode not in MODES:
            return False
        if enabled:
            self._modes.add(mode)
        else:
            self._modes.discard(mode)
        return True

    def reset(self) -> None:
        self._modes.clear()
        self._buffer = ""

    # ----------------------------------------------------------- decoding
    def decode(self, text: str) -> list[MouseEvent]:
        """Decode complete reports from ``text`` and keep any partial tail."""
        events: list[MouseEvent] = []
        self._buffer += text
        while self._buffer:
            buffer = self._buffer
            start = buffer.find("\x1b[")
            if start < 0:
                # Nothing report-shaped here; keep only a trailing ESC.
                self._buffer = "\x1b" if buffer.endswith("\x1b") else ""
                break
            if start:
                buffer = self._buffer = buffer[start:]
            if buffer.startswith("\x1b[<"):
                match = _SGR.match(buffer)
                if match is None:
                    if len(buffer) <= MAX_PENDING:
                        break  # possibly split across two reads
                    self._buffer = buffer[3:]
                    continue
                button, col, row = (int(match.group(index)) for index in (1, 2, 3))
                events.append(_event(button, row, col, release=match.group(4) == "m"))
                self._buffer = buffer[match.end():]
                continue
            if buffer.startswith("\x1b[M"):
                if len(buffer) < 6:
                    break
                values = [ord(ch) - 32 for ch in buffer[3:6]]
                if all(0 <= value <= 255 for value in values):
                    button, col, row = values
                    events.append(_event(button, row, col,
                                         release=(button & 3) == 3))
                self._buffer = buffer[6:]
                continue
            match = _URXVT.match(buffer)
            if match is not None:
                button, col, row = (int(match.group(index)) for index in (1, 2, 3))
                events.append(_event(button, row, col))
                self._buffer = buffer[match.end():]
                continue
            # Not a mouse report; step past the introducer.
            self._buffer = buffer[2:]
        return events


#: Characters that count as part of a word for a double-click selection.
WORD_EXTRA = set("_-./:\\@")


def is_word_char(ch: str) -> bool:
    return bool(ch) and (ch.isalnum() or ch in WORD_EXTRA)


def word_bounds(screen: Screen, row: int, col: int) -> tuple[int, int]:
    """The half-open column range of the word under ``(row, col)``.

    Empty space selects nothing (start == end), so a double-click on a gap
    does not select a whole line by accident.
    """
    if not 0 <= row < screen.rows:
        return 0, 0
    cells = screen.grid[row]
    index = max(0, min(screen.cols - 1, col))
    if cells[index].wide_tail and index > 0:
        index -= 1
    if not is_word_char(cells[index].ch[:1]):
        return index, index
    start = index
    while start > 0 and is_word_char(cells[start - 1].ch[:1]):
        start -= 1
    end = index + 1
    while end < screen.cols and is_word_char(cells[end].ch[:1]):
        end += 1
    return start, end


@dataclass
class Selection:
    """An anchor and a cursor: drag, then read the text between them."""

    anchor: tuple[int, int]
    cursor: tuple[int, int]

    def extend(self, row: int, col: int) -> None:
        self.cursor = (row, col)

    @property
    def ordered(self) -> tuple[tuple[int, int], tuple[int, int]]:
        """Start and end with the earlier corner first, as a drag implies."""
        return (self.anchor, self.cursor) if self.anchor <= self.cursor else (self.cursor, self.anchor)

    def is_empty(self) -> bool:
        return self.anchor == self.cursor

    def text(self, screen: Screen) -> str:
        """The selected cells, one line per row, trailing blanks removed."""
        (first_row, first_col), (last_row, last_col) = self.ordered
        first_row = max(0, min(screen.rows - 1, first_row))
        last_row = max(0, min(screen.rows - 1, last_row))
        lines: list[str] = []
        for row in range(first_row, last_row + 1):
            start = first_col if row == first_row else 0
            end = last_col + 1 if row == last_row else screen.cols
            lines.append(cells_text(screen.grid[row][start:end]).rstrip())
        return "\n".join(lines)


class Pointer:
    """What the glass does with the mouse when no child has claimed it.

    A full-screen program that enables DEC 1000 owns every report, so this
    model stays out of the way (``"claimed"``). Otherwise the wheel walks the
    scrollback and a drag builds a selection the chrome can copy, which is the
    behaviour a user expects from a terminal that tracks the mouse at all.
    """

    #: Rows a single wheel notch moves through the history.
    SCROLL_STEP = 3

    def __init__(self, screen: Screen) -> None:
        self.screen = screen
        self.selection: Selection | None = None
        self.scroll_offset = 0

    def handle(self, event: MouseEvent, *, claimed: bool = False) -> str:
        """Apply one report; return claimed/scroll/select/ignored."""
        if claimed:
            return "claimed"
        if event.button in (64, 65):
            # Wheel up walks back into history; wheel down returns to the live
            # screen. Positive offsets mean "rows behind the bottom".
            step = self.SCROLL_STEP if event.button == 64 else -self.SCROLL_STEP
            self.scroll(step)
            return "scroll"
        if event.button >= 64:
            return "ignored"  # horizontal wheel: nothing to scroll sideways
        if event.action == "press" and event.button == 0:
            self.scroll_offset = 0
            self.selection = Selection((event.row, event.col), (event.row, event.col))
            return "select"
        if event.action in ("move", "release") and self.selection is not None:
            self.selection.extend(event.row, event.col)
            return "select"
        return "ignored"

    def select(self, row: int, col: int, *, word: bool = False) -> Selection:
        """Start a selection, optionally snapping to the word under the cell."""
        if word:
            start, end = word_bounds(self.screen, row, col)
            self.selection = Selection((row, start), (row, max(start, end - 1)))
        else:
            self.selection = Selection((row, col), (row, col))
        return self.selection

    def scroll(self, rows: int) -> int:
        """Move through history; positive scrolls back. Returns the offset."""
        limit = len(self.screen.scrollback)
        self.scroll_offset = max(0, min(limit, self.scroll_offset + rows))
        return self.scroll_offset

    def lines(self) -> list[str]:
        """The visible rows, history first when scrolled back."""
        if self.scroll_offset <= 0:
            return self.screen.lines()
        history = self.screen.scrollback[-self.scroll_offset:]
        visible = [cells_text(row) for row in history]
        visible += self.screen.lines()[: self.screen.rows - len(visible)]
        return visible

    def text(self) -> str:
        """The selected text, or an empty string when nothing is selected."""
        if self.selection is None:
            return ""
        return self.selection.text(self.screen)

    def clear(self) -> None:
        self.selection = None
        self.scroll_offset = 0
