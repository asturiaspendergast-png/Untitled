"""Display-width text helpers.

A terminal cell is not a Python character. East Asian characters occupy two
columns, combining marks occupy none, and ANSI sequences occupy none at all.
Layout code that uses ``len()`` therefore drifts by a column or two exactly when
the window is already tight. These helpers are the one place that answers "how
wide will this be on the glass?", and the pager uses the ANSI-aware wrapper so
colour is preserved while a long line is broken.
"""
from __future__ import annotations

import re

from .screen import char_width

_ANSI = re.compile(
    r"\x1b\[[0-?]*[ -/]*[@-~]"
    r"|\x1b\][^\x07\x1b]*(?:\x07|\x1b\\)"
    r"|\x1b[@-_]"
)


def display_width(text: str) -> int:
    """Columns occupied by ``text``, ignoring ANSI controls."""
    return sum(char_width(char) for char in _ANSI.sub("", text))


def pad(text: str, width: int) -> str:
    """Pad to ``width`` columns, never truncating a wider string."""
    return text + " " * max(0, width - display_width(text))


def clip(text: str, width: int, mark: str = "…") -> str:
    """Keep at most ``width`` columns, adding an ellipsis when shortened."""
    if width <= 0:
        return ""
    if display_width(text) <= width:
        return text
    mark_width = display_width(mark)
    room = max(0, width - mark_width)
    kept: list[str] = []
    used = 0
    for char in text:
        step = char_width(char)
        if used + step > room:
            break
        kept.append(char)
        used += step
    return "".join(kept) + mark if mark_width <= width else "".join(kept)


def clip_left(text: str, width: int, mark: str = "...") -> str:
    """Keep the rightmost columns, for a path or prompt that must not wrap."""
    if width <= 0:
        return ""
    if display_width(text) <= width:
        return text
    mark_width = display_width(mark)
    room = max(0, width - mark_width)
    kept: list[str] = []
    used = 0
    for char in reversed(text):
        step = char_width(char)
        if used + step > room:
            break
        kept.append(char)
        used += step
    return mark + "".join(reversed(kept))


def wrap_ansi(text: str, width: int) -> list[str]:
    """Hard-wrap a line to ``width`` columns while retaining ANSI sequences.

    The pager previously let the terminal wrap long lines, which made its page
    arithmetic wrong and its prompt land in the middle of a logical line. The
    wrapper counts cells rather than characters and keeps escape sequences in
    the stream so colour survives the break.
    """
    if width <= 0:
        return [text]
    lines: list[str] = []
    current: list[str] = []
    used = 0
    index = 0
    while index < len(text):
        match = _ANSI.match(text, index)
        if match:
            current.append(match.group())
            index = match.end()
            continue
        char = text[index]
        step = char_width(char)
        if used and used + step > width:
            lines.append("".join(current))
            current = []
            used = 0
        current.append(char)
        used += step
        index += 1
    lines.append("".join(current))
    return lines
