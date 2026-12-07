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
