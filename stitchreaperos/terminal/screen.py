"""The screen: what a terminal actually is.

A terminal is not a text box. It is a grid of cells, a cursor, an attribute
state, a scroll region and a history, and every escape sequence a program emits
is a small edit to those five things. Keeping that model explicit is what makes
StitchRIP behave like a terminal instead of like a log view: cursor addressing
works, `top` can redraw in place, and colour is per cell rather than per line.
"""
from __future__ import annotations

import unicodedata
from dataclasses import dataclass, replace
from typing import Iterable

#: A colour is either an xterm palette index (0-255) or a 24-bit tuple.
Colour = int | tuple[int, int, int] | None

#: Default horizontal-tab interval, in columns, when no stop is set.
DEFAULT_TAB_WIDTH = 8

#: Attributes a cell can carry. Order is stable so they can be reported.
FLAGS = ("bold", "dim", "italic", "underline", "blink", "reverse", "strike")


@dataclass(frozen=True, slots=True)
class Cell:
    ch: str = " "
    fg: Colour = None
    bg: Colour = None
    bold: bool = False
    dim: bool = False
    italic: bool = False
    underline: bool = False
    blink: bool = False
    reverse: bool = False
    strike: bool = False
    #: True for the right-hand half of a double-width character.
    wide_tail: bool = False
    #: The OSC 8 target this cell belongs to, or None for ordinary text.
    link: str | None = None

    def is_blank(self) -> bool:
        return self.ch == " " and self.bg is None and not any(
            getattr(self, flag) for flag in FLAGS
        )

    def ansi(self) -> str:
        """The SGR sequence that selects this cell's look."""
        codes: list[str] = []
        if self.bold:
            codes.append("1")
        if self.dim:
            codes.append("2")
        if self.italic:
            codes.append("3")
        if self.underline:
            codes.append("4")
        if self.blink:
            codes.append("5")
        if self.reverse:
            codes.append("7")
        if self.strike:
            codes.append("9")
        if self.fg is not None:
            codes.append(_colour_code(self.fg, background=False))
        if self.bg is not None:
            codes.append(_colour_code(self.bg, background=True))
        return "\x1b[" + ";".join(codes) + "m" if codes else "\x1b[0m"


def _colour_code(colour: Colour, *, background: bool) -> str:
    if isinstance(colour, tuple):
        r, g, b = colour
        return f"{48 if background else 38};2;{r};{g};{b}"
    if isinstance(colour, int):
        return f"{48 if background else 38};5;{colour}"
    return "49" if background else "39"


def char_width(ch: str) -> int:
    """Columns a character occupies: 0 for combining, 2 for wide, else 1."""
    if not ch:
        return 0
    if unicodedata.combining(ch):
        return 0
    if unicodedata.east_asian_width(ch) in ("W", "F"):
        return 2
    # Control characters are never printed by the screen; treat as zero.
    if ord(ch) < 32 or ord(ch) == 127:
        return 0
    return 1


@dataclass
class Pen:
    """The current attribute state, set by SGR and copied into new cells."""

    fg: Colour = None
    bg: Colour = None
    bold: bool = False
    dim: bool = False
    italic: bool = False
    underline: bool = False
    blink: bool = False
    reverse: bool = False
    strike: bool = False
    #: The OSC 8 hyperlink currently open, inherited by every new cell.
    link: str | None = None

    def cell(self, ch: str = " ", *, wide_tail: bool = False) -> Cell:
        return Cell(ch=ch, fg=self.fg, bg=self.bg, bold=self.bold, dim=self.dim,
                    italic=self.italic, underline=self.underline,
                    blink=self.blink, reverse=self.reverse, strike=self.strike,
                    wide_tail=wide_tail, link=self.link)

    def reset(self) -> None:
        for flag in FLAGS:
            setattr(self, flag, False)
        self.fg = None
        self.bg = None

    def copy(self) -> "Pen":
        return replace(self)


def cells_text(cells: Iterable[Cell]) -> str:
    """The visible text of one row: wide tails dropped, marks kept attached."""
    return "".join(cell.ch for cell in cells if not cell.wide_tail)


class Screen:
    """A fixed grid with scrollback, a cursor, and a pen."""

    def __init__(self, rows: int = 24, cols: int = 80, *, scrollback: int = 2000) -> None:
        if rows < 1 or cols < 1:
            raise ValueError("screen must have at least one row and one column")
        self.rows = rows
        self.cols = cols
        self.scrollback_limit = scrollback
        self.pen = Pen()
        self.cursor_visible = True
        self.wrap_pending = False
        self.title = ""
        #: ANSI mode 4 (IRM): printing shifts the rest of the line right.
        self.insert_mode = False
        #: Graphics strings (sixel, kitty) and unsafe links seen and dropped.
        self.graphics_ignored: dict[str, int] = {}
        self.links_rejected = 0
        self.tab_stops: set[int] = set(range(DEFAULT_TAB_WIDTH, cols, DEFAULT_TAB_WIDTH))
        self.scrollback: list[list[Cell]] = []
        self.top = 0
        self.bottom = rows - 1
        self.row = 0
        self.col = 0
        self._saved: tuple[int, int, Pen] | None = None
        self._alt: tuple[int, int, list[list[Cell]], Pen] | None = None
        self.grid = [self.blank_row() for _ in range(rows)]

    # ------------------------------------------------------------- helpers
    def blank_row(self) -> list[Cell]:
        return [self.pen.cell() for _ in range(self.cols)]

    def contains(self, row: int, col: int) -> bool:
        return 0 <= row < self.rows and 0 <= col < self.cols

    # -------------------------------------------------------------- writing
    def put(self, ch: str) -> None:
        """Write one printable character at the cursor, wrapping if needed."""
        if len(ch) != 1 or ord(ch) < 32 or ord(ch) == 127:
            return
        width = char_width(ch)
        if width == 0:
            self._combine(ch)
            return
        if width == 2 and self.cols < 2:
            return  # a single-column screen cannot show half a character
        if self.wrap_pending:
            self._line_feed()
            self.col = 0
            self.wrap_pending = False
        if self.col + width > self.cols:
            if width == 1:
                self._line_feed()
                self.col = 0
            else:
                # A double-width character cannot straddle the margin.
                self._line_feed()
                self.col = 0
        if width == 2 and self.col == self.cols - 1:
            self.grid[self.row][self.col] = self.pen.cell(" ")
            self._line_feed()
            self.col = 0
        if self.insert_mode:
            self.insert_characters(width)
        # Overwriting either half of a double-width character must not leave
        # the other half behind: an orphan tail drops a column of text.
        self._clear_wide_at(self.col)
        self.grid[self.row][self.col] = self.pen.cell(ch)
        if width == 2:
            self._clear_wide_at(self.col + 1)
            self.grid[self.row][self.col + 1] = self.pen.cell(" ", wide_tail=True)
        self.col += width
        if self.col >= self.cols:
            self.col = self.cols - 1
            self.wrap_pending = True

    def _clear_wide_at(self, col: int) -> None:
        """Blank the partner of a wide cell at ``col`` before overwriting it."""
        if not 0 <= col < self.cols:
            return
        row = self.grid[self.row]
        if row[col].wide_tail:
            if col > 0:
                row[col - 1] = self.pen.cell()
        elif col + 1 < self.cols and row[col + 1].wide_tail:
            row[col + 1] = self.pen.cell()

    def _combine(self, ch: str) -> None:
        index = self.col - 1
        if index < 0:
            return
        cell = self.grid[self.row][index]
        if cell.wide_tail and index > 0:
            index -= 1
            cell = self.grid[self.row][index]
        self.grid[self.row][index] = replace(cell, ch=cell.ch + ch)

    def write(self, text: str) -> None:
        for ch in text:
            self.put(ch)

    # -------------------------------------------------------------- cursor
    def move(self, row: int, col: int) -> None:
        self.row = max(0, min(self.rows - 1, row))
        self.col = max(0, min(self.cols - 1, col))
        self.wrap_pending = False

    def move_relative(self, d_row: int, d_col: int) -> None:
        self.move(self.row + d_row, self.col + d_col)

    def _line_feed(self) -> None:
        if self.row == self.bottom:
            self._scroll_up(1)
        elif self.row < self.rows - 1:
            self.row += 1
        self.wrap_pending = False

    def newline(self) -> None:
        self._line_feed()

    def carriage_return(self) -> None:
        self.col = 0
        self.wrap_pending = False

    def backspace(self) -> None:
        if self.col > 0:
            self.col -= 1
        self.wrap_pending = False

    def tab(self) -> None:
        """Horizontal tabulation (HT): move to the next stop.

        Stops live in :attr:`tab_stops` so ``ESC H`` and ``CSI g`` can set and
        clear them like a real terminal. With no stop ahead, HT moves to the
        last column, as xterm does at the right margin.
        """
        ahead = [stop for stop in self.tab_stops if stop > self.col]
        self.col = min(self.cols - 1, min(ahead) if ahead else self.cols - 1)
        self.wrap_pending = False

    def backtab(self) -> None:
        """Cursor backward tabulation (CBT): move to the previous stop."""
        behind = [stop for stop in self.tab_stops if stop < self.col]
        self.col = max(0, max(behind) if behind else 0)
        self.wrap_pending = False

    def set_tab_stop(self) -> None:
        self.tab_stops.add(self.col)

    def clear_tab_stop(self) -> None:
        self.tab_stops.discard(self.col)

    def clear_all_tab_stops(self) -> None:
        self.tab_stops.clear()

    # ----------------------------------------------------------- hyperlinks
    def begin_link(self, uri: str) -> None:
        """Open an OSC 8 hyperlink; later cells carry :attr:`Cell.link`."""
        self.pen.link = uri

    def end_link(self) -> None:
        self.pen.link = None

    def note_graphics(self, kind: str) -> None:
        """Count one rejected graphics or device string by name."""
        self.graphics_ignored[kind] = self.graphics_ignored.get(kind, 0) + 1

    # ----------------------------------------------------------- scrolling
    def _scroll_up(self, count: int = 1) -> None:
        for _ in range(max(0, count)):
            removed = self.grid[self.top]
            if self.top == 0 and self.bottom == self.rows - 1:
                self._push_scrollback(removed)
            del self.grid[self.top]
            self.grid.insert(self.bottom, self.blank_row())

    def _scroll_down(self, count: int = 1) -> None:
        for _ in range(max(0, count)):
            del self.grid[self.bottom]
            self.grid.insert(self.top, self.blank_row())

    def _push_scrollback(self, row: list[Cell]) -> None:
        if self.scrollback_limit <= 0:
            return
        self.scrollback.append(row)
        if len(self.scrollback) > self.scrollback_limit:
            del self.scrollback[0]

    def scroll_up(self, count: int = 1) -> None:
        self._scroll_up(count)

    def scroll_down(self, count: int = 1) -> None:
        self._scroll_down(count)

    def set_scroll_region(self, top: int, bottom: int) -> None:
        top = max(0, min(self.rows - 1, top))
        bottom = max(0, min(self.rows - 1, bottom))
        if bottom <= top:
            return
        self.top, self.bottom = top, bottom
        self.move(top, 0)

    def reset_scroll_region(self) -> None:
        self.top, self.bottom = 0, self.rows - 1

    # -------------------------------------------------------------- erasing
    def erase_line(self, mode: int = 0) -> None:
        row = self.grid[self.row]
        if mode == 0:
            span = range(self.col, self.cols)
        elif mode == 1:
            span = range(0, self.col + 1)
        elif mode == 2:
            span = range(0, self.cols)
        else:
            return
        if mode == 0 and self.col > 0 and row[self.col - 1].wide_tail:
            row[self.col - 1] = self.pen.cell()
        for index in span:
            row[index] = self.pen.cell()
        self.wrap_pending = False

    def erase_display(self, mode: int = 0) -> None:
        if mode == 0:
            self.erase_line(0)
            for row in range(self.row + 1, self.rows):
                self.grid[row] = self.blank_row()
        elif mode == 1:
            self.erase_line(1)
            for row in range(0, self.row):
                self.grid[row] = self.blank_row()
        elif mode == 2:
            self.grid = [self.blank_row() for _ in range(self.rows)]
            self.row = min(self.row, self.rows - 1)
        elif mode == 3:
            self.scrollback.clear()

    def insert_characters(self, count: int = 1) -> None:
        count = max(1, count)
        row = self.grid[self.row]
        for _ in range(count):
            row.insert(self.col, self.pen.cell())
            row.pop()
        self.wrap_pending = False

    def delete_characters(self, count: int = 1) -> None:
        count = max(1, count)
        row = self.grid[self.row]
        for _ in range(count):
            if self.col < len(row):
                del row[self.col]
                row.append(self.pen.cell())
        self.wrap_pending = False

    def insert_lines(self, count: int = 1) -> None:
        if not (self.top <= self.row <= self.bottom):
            return
        for _ in range(max(1, count)):
            del self.grid[self.bottom]
            self.grid.insert(self.row, self.blank_row())
        self.col = 0

    def delete_lines(self, count: int = 1) -> None:
        if not (self.top <= self.row <= self.bottom):
            return
        for _ in range(max(1, count)):
            del self.grid[self.row]
            self.grid.insert(self.bottom, self.blank_row())
        self.col = 0

    # --------------------------------------------------------------- modes
    def save_cursor(self) -> None:
        self._saved = (self.row, self.col, self.pen.copy())

    def restore_cursor(self) -> None:
        if self._saved is None:
            self.move(0, 0)
            return
        self.row, self.col, pen = self._saved
        self.pen = pen.copy()
        self.wrap_pending = False

    def enter_alternate_screen(self) -> None:
        if self._alt is not None:
            return
        self._alt = (self.row, self.col, self.grid, self.pen.copy())
        self.grid = [self.blank_row() for _ in range(self.rows)]
        self.row, self.col = 0, 0
        self.reset_scroll_region()
        self.wrap_pending = False

    def leave_alternate_screen(self) -> None:
        if self._alt is None:
            return
        self.row, self.col, self.grid, pen = self._alt
        self.pen = pen
        self._alt = None
        self.reset_scroll_region()
        self.wrap_pending = False

    @property
    def in_alternate_screen(self) -> bool:
        return self._alt is not None

    def reset(self) -> None:
        """RIS: back to a blank screen with default attributes."""
        self.scrollback.clear()
        self.pen = Pen()
        self.grid = [self.blank_row() for _ in range(self.rows)]
        self.row = self.col = 0
        self.wrap_pending = False
        self.top, self.bottom = 0, self.rows - 1
        self._saved = None
        self._alt = None
        self.cursor_visible = True
        self.title = ""
        self.insert_mode = False
        self.graphics_ignored.clear()
        self.links_rejected = 0
        self.tab_stops = set(range(DEFAULT_TAB_WIDTH, self.cols, DEFAULT_TAB_WIDTH))

    # -------------------------------------------------------------- resizing
    def resize(self, rows: int, cols: int) -> None:
        if rows < 1 or cols < 1:
            return
        if rows == self.rows and cols == self.cols:
            return
        for row in self.grid:
            if len(row) < cols:
                row.extend(self.pen.cell() for _ in range(cols - len(row)))
            elif len(row) > cols:
                del row[cols:]
        if rows > self.rows:
            for _ in range(rows - self.rows):
                self.grid.append(self.blank_row())
        elif rows < self.rows:
            # Keep the cursor visible: drop lines above it first, and only then
            # from the bottom. Dropping blindly from one end moves the text
            # under the user's eyes, which is the bug this test caught.
            excess = self.rows - rows
            drop_top = min(excess, max(0, self.row - (rows - 1)))
            for _ in range(drop_top):
                removed = self.grid.pop(0)
                if self.bottom == self.rows - 1:
                    self._push_scrollback(removed)
            for _ in range(excess - drop_top):
                self.grid.pop()
            self.row -= drop_top
        self.rows, self.cols = rows, cols
        self.tab_stops = set(range(DEFAULT_TAB_WIDTH, cols, DEFAULT_TAB_WIDTH))
        self.reset_scroll_region()
        self.row = min(self.row, rows - 1)
        self.col = min(self.col, cols - 1)
        self.wrap_pending = False

    # ------------------------------------------------------------- reading
    def row_text(self, row: int) -> str:
        return cells_text(self.grid[row])

    def lines(self, *, trim: bool = False) -> list[str]:
        rows = [self.row_text(index) for index in range(self.rows)]
        return [line.rstrip() for line in rows] if trim else rows

    def text(self, *, trim: bool = True) -> str:
        return "\n".join(self.lines(trim=trim))

    def cells(self) -> Iterable[tuple[int, int, Cell]]:
        for row_index, row in enumerate(self.grid):
            for col_index, cell in enumerate(row):
                yield row_index, col_index, cell

    def __repr__(self) -> str:  # pragma: no cover - debugging aid
        return f"Screen(rows={self.rows}, cols={self.cols}, cursor={self.row},{self.col})"
