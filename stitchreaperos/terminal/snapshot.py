"""Turn a screen into a PNG, using the same bitmap font as the boot frames.

A terminal frame is normally verified by reading it. That works for text and
fails for colour, reverse video and layout, which is most of what a terminal
does. This renders the cells into the boot canvas instead: same font, same
integer-only drawing, so a snapshot is as sharp as the splash screen and can be
compared byte for byte.

It is also the honest way to show someone a session they did not run.
"""
from __future__ import annotations

from pathlib import Path

from ..boot.font import GLYPH_HEIGHT, GLYPH_WIDTH, glyph
from ..boot.frames import Canvas
from .screen import Cell, Colour, Screen
from .theme import ANSI16_RGB, xterm_rgb

INK = (10, 7, 16)
PAPER = (238, 232, 245)

#: Kept as a module-level name because snapshots and tests read it.
ANSI16 = ANSI16_RGB
palette_colour = xterm_rgb


def resolve(colour: Colour, *, default: tuple[int, int, int]) -> tuple[int, int, int]:
    if colour is None:
        return default
    if isinstance(colour, tuple):
        return colour
    return palette_colour(colour)


def cell_colours(cell: Cell) -> tuple[tuple[int, int, int], tuple[int, int, int]]:
    """Foreground and background for a cell, after reverse and dim."""
    fg = resolve(cell.fg, default=PAPER)
    bg = resolve(cell.bg, default=INK)
    if cell.reverse:
        fg, bg = bg, fg
    if cell.dim:
        fg = (fg[0] * 3 // 5, fg[1] * 3 // 5, fg[2] * 3 // 5)
    if cell.bold and cell.fg is not None:
        fg = (min(255, fg[0] + 30), min(255, fg[1] + 30), min(255, fg[2] + 30))
    return fg, bg


def render_screen(screen: Screen, *, scale: int = 2, padding: int = 12) -> Canvas:
    """Paint a screen into a canvas: one cell is 6x8 design pixels."""
    if scale < 1:
        raise ValueError("scale must be a positive integer")
    cell_w = (GLYPH_WIDTH + 1) * scale
    cell_h = (GLYPH_HEIGHT + 1) * scale
    width = padding * 2 + screen.cols * cell_w
    height = padding * 2 + screen.rows * cell_h
    canvas = Canvas(width, height, INK)

    for row in range(screen.rows):
        for col in range(screen.cols):
            cell = screen.grid[row][col]
            if cell.wide_tail:
                continue
            fg, bg = cell_colours(cell)
            x = padding + col * cell_w
            y = padding + row * cell_h
            canvas.rect(x, y, cell_w, cell_h, bg)
            if cell.ch.strip():
                for row_index, pattern in enumerate(glyph(cell.ch)):
                    for col_index, mark in enumerate(pattern):
                        if mark == "#":
                            canvas.rect(x + col_index * scale, y + row_index * scale,
                                        scale, scale, fg)
            if cell.underline:
                canvas.rect(x, y + (GLYPH_HEIGHT + 1) * scale - scale, cell_w - scale,
                            max(1, scale // 2), fg)
    return canvas


def save_screen(screen: Screen, path: Path, *, scale: int = 2) -> str:
    canvas = render_screen(screen, scale=scale)
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    digest = canvas.save(path)
    return digest
