"""Turn the screen grid into the small wire format Godot draws.

Godot never sees an ANSI stream. Each dirty row is run-length encoded by style;
the terminal view paints text runs, not escape sequences. A resize or reconnect
is a full frame by construction because the previous dimensions no longer match.
"""
from __future__ import annotations

from typing import Any

from stitchreaperos.terminal.screen import Cell, Screen

FLAG_BITS = (
    ("bold", 1),
    ("dim", 2),
    ("italic", 4),
    ("underline", 8),
    ("blink", 16),
    ("reverse", 32),
    ("strike", 64),
)


def _colour(value: Any) -> Any:
    if isinstance(value, tuple):
        return list(value)
    return value


def _style(cell: Cell) -> list[Any]:
    flags = sum(bit for name, bit in FLAG_BITS if getattr(cell, name))
    return [_colour(cell.fg), _colour(cell.bg), flags]


def _runs(row: list[Cell]) -> list[list[Any]]:
    if all(cell.is_blank() for cell in row):
        return []
    runs: list[list[Any]] = []
    style: list[Any] | None = None
    text: list[str] = []
    for cell in row:
        if cell.wide_tail:
            continue
        current = _style(cell)
        if style is not None and current != style:
            runs.append(["".join(text), style])
            text = []
        style = current
        text.append(cell.ch)
    if text:
        runs.append(["".join(text), style])
    return runs


def encode_terminal_frame(
    window: str,
    screen: Screen,
    previous: list[list[Cell]] | None = None,
) -> tuple[dict[str, Any], list[list[Cell]]]:
    """Return ``(frame, snapshot)``; pass the snapshot back for row diffs."""
    snapshot = [list(row) for row in screen.grid]
    dimensions_changed = (
        previous is None
        or len(previous) != screen.rows
        or any(len(row) != screen.cols for row in previous)
    )
    dirty: list[list[Any]] = []
    for index, row in enumerate(screen.grid):
        if dimensions_changed or row != previous[index]:
            dirty.append([index, _runs(row)])
    frame = {
        "type": "terminal.frame",
        "window": window,
        "rows": screen.rows,
        "cols": screen.cols,
        "cursor": {
            "row": screen.row,
            "col": screen.col,
            "visible": screen.cursor_visible,
        },
        "dirty": dirty,
    }
    return frame, snapshot
