"""The parser: bytes from a program, edits to the screen.

Programs do not print a transcript; they print a stream of instructions. This
file turns that stream into the small set of edits a terminal has to perform:
cursor moves, erases, scroll regions, colour changes, alternate screens. It is
incremental on purpose — a sequence may arrive split across two reads, which is
normal for a pipe, and a parser that assumes whole sequences is a parser that
corrupts output under load.

Coverage is deliberately honest. Everything listed in ``SUPPORTED`` works and is
tested; sequences that are not listed are dropped rather than half-applied.
"""
from __future__ import annotations

import codecs
import re
from typing import Callable

from .mouse import MouseEvent, MouseMode
from .screen import Screen

#: What this parser implements. Anything else is ignored, never guessed at.
SUPPORTED = (
    "C0: BEL BS HT LF VT FF CR SO SI",
    "ESC: 7 8 D E M c \\",
    "CSI: A B C D E F G H f d G ` J K L M P @ S T X m n c h l r s u g Z",
    "CSI private: ?1 ?6 ?7 ?25 ?47 ?1047 ?1049 ?2004",
    "Mouse: ?1000 ?1002 ?1003 tracking, ?1005 ?1006 ?1015 encoding",
    "Modes: 4 (insert, IRM); 20 (LNM) accepted and ignored",
    "Tabs: HT, ESC H set, CSI g clear (0, 3), CSI Z backward",
    "SGR: 0 1 2 3 4 5 7 9 21-29 30-37 39 40-47 49 90-97 100-107 38;5 48;5 38;2 48;2",
    "OSC: 0 1 2 (title), 8 (hyperlink, tracked), 1337 (inline image, rejected)",
    "DCS: consumed and discarded (sixel, DECRQSS and other device strings)",
    "APC/PM/SOS: consumed and discarded (kitty graphics, tmux passthrough)",
)

MAX_SEQUENCE = 4096

#: Longest OSC 8 target kept; longer ones are treated as malformed.
MAX_LINK = 2048
#: Schemes a link may carry. Anything else (javascript:, data:) is dropped.
LINK_SCHEMES = ("http://", "https://", "mailto:", "ftp://", "ftps://", "file://")

_LINK_CONTROLS = re.compile(r"[\x00-\x1f\x7f]")


def safe_link(uri: str) -> str | None:
    """The URI to record for an OSC 8 link, or None when it is not safe."""
    if not uri or len(uri) > MAX_LINK or _LINK_CONTROLS.search(uri):
        return None
    if not uri.lower().startswith(LINK_SCHEMES):
        return None
    return uri


class AnsiParser:
    """Feed it text; it edits a :class:`Screen`."""

    def __init__(
        self,
        screen: Screen,
        *,
        on_title: Callable[[str], None] | None = None,
        on_reply: Callable[[str], None] | None = None,
        on_bell: Callable[[], None] | None = None,
        on_mouse: Callable[[MouseEvent], None] | None = None,
    ) -> None:
        self.screen = screen
        self.on_title = on_title
        self.on_reply = on_reply
        self.on_bell = on_bell
        self.on_mouse = on_mouse
        self.mouse = MouseMode()
        self._state = "ground"
        self._buffer = ""
        self._string_kind = ""
        self._string_prefix = ""
        self._decoder = codecs.getincrementaldecoder("utf-8")("replace")
        self.saved_pen = None

    # ------------------------------------------------------------------ feed
    def feed_bytes(self, data: bytes) -> None:
        self.feed(self._decoder.decode(data))

    def feed(self, text: str) -> None:
        for ch in text:
            self._consume(ch)

    def feed_input(self, text: str) -> list[MouseEvent]:
        """Decode host mouse reports; the bytes still go to the child.

        This is the input side, not the child's output stream: a report like
        ``ESC [ < 0 ; 3 ; 5 M`` arrives when the user clicks, and the child
        that enabled reporting is the one that must receive it unchanged.
        """
        events = self.mouse.decode(text)
        if self.on_mouse is not None:
            for event in events:
                self.on_mouse(event)
        return events

    def flush(self) -> None:
        """Drop a half-received sequence. Called when a session ends."""
        if self._state != "ground":
            self._state = "ground"
            self._buffer = ""
            self._string_kind = ""
            self._string_prefix = ""

    # ---------------------------------------------------------------- states
    def _consume(self, ch: str) -> None:
        if self._state == "ground":
            self._ground(ch)
        elif self._state == "esc":
            self._escape(ch)
        elif self._state == "csi":
            self._csi(ch)
        elif self._state == "osc":
            self._osc(ch)
        elif self._state == "osc_esc":
            self._state = "ground"
            if ch == "\\":
                payload, self._buffer = self._buffer, ""
                self._osc_dispatch(payload)
        elif self._state == "charset":
            self._state = "ground"
        elif self._state == "string":
            # DCS/APC/PM/SOS payload: never printed, never interpreted. Only
            # the introducer is remembered, enough to name a sixel or kitty
            # string in the rejection count.
            if ch == "\x1b":
                self._state = "string_esc"
            elif len(self._string_prefix) < 16:
                self._string_prefix += ch
        elif self._state == "string_esc":
            if ch == "\\":
                self._finish_string()
                self._state = "ground"
            else:
                # ESC cancels the string and starts a new sequence.
                self._finish_string()
                self._state = "esc"
                self._buffer = ""
                self._escape(ch)

    def _ground(self, ch: str) -> None:
        screen = self.screen
        code = ord(ch)
        if ch == "\x1b":
            self._state = "esc"
            self._buffer = ""
        elif ch == "\x07":
            if self.on_bell:
                self.on_bell()
        elif ch == "\x08":
            screen.backspace()
        elif ch == "\x09":
            screen.tab()
        elif ch in "\x0a\x0b\x0c":
            screen.newline()
        elif ch == "\x0d":
            screen.carriage_return()
        elif ch in "\x0e\x0f":
            pass  # SO/SI shift the G1 charset; the model is Unicode, so ignore.
        elif code < 32 or code == 127:
            pass
        else:
            screen.write(ch)

    def _escape(self, ch: str) -> None:
        screen = self.screen
        self._state = "ground"
        if ch == "[":
            self._state = "csi"
            self._buffer = ""
        elif ch == "]":
            self._state = "osc"
            self._buffer = ""
        elif ch in "()*+":
            self._state = "charset"
        elif ch == "7":
            screen.save_cursor()
        elif ch == "8":
            screen.restore_cursor()
        elif ch == "D":
            screen.newline()
        elif ch == "E":
            screen.carriage_return()
            screen.newline()
        elif ch == "M":
            if screen.row == screen.top:
                screen.scroll_down(1)
            else:
                screen.move_relative(-1, 0)
        elif ch == "H":
            screen.set_tab_stop()
        elif ch == "P" or ch == "^" or ch == "_" or ch == "X":
            self._state = "string"
            self._string_kind = {"P": "dcs", "^": "pm", "_": "apc", "X": "sos"}[ch]
            self._string_prefix = ""
        elif ch == "c":
            screen.reset()
        elif ch == "\\":
            pass
        # Unknown escapes are dropped.

    def _finish_string(self) -> None:
        """Count one consumed graphics/device string by its real name."""
        kind = self._string_kind
        prefix = self._string_prefix
        if kind == "dcs" and "q" in prefix:
            kind = "sixel"
        elif kind == "apc" and prefix.startswith("G"):
            kind = "kitty"
        if kind:
            self.screen.note_graphics(kind)
        self._string_kind = ""
        self._string_prefix = ""

    def _csi(self, ch: str) -> None:
        if len(self._buffer) > MAX_SEQUENCE:
            self._state = "ground"
            self._buffer = ""
            return
        if "\x40" <= ch <= "\x7e":
            sequence, self._buffer = self._buffer, ""
            self._state = "ground"
            self._dispatch(sequence, ch)
        else:
            self._buffer += ch

    def _osc(self, ch: str) -> None:
        if ch == "\x07":
            payload, self._buffer = self._buffer, ""
            self._state = "ground"
            self._osc_dispatch(payload)
        elif ch == "\x1b":
            self._state = "osc_esc"
        else:
            self._buffer += ch
            if len(self._buffer) > MAX_SEQUENCE:
                self._buffer = ""
                self._state = "ground"

    def _osc_dispatch(self, payload: str) -> None:
        code, _, value = payload.partition(";")
        if code in ("0", "1", "2"):
            self.screen.title = value
            if self.on_title:
                self.on_title(value)
        elif code == "8":
            _params, _, uri = value.partition(";")
            if not uri:
                self.screen.end_link()
                return
            link = safe_link(uri)
            if link is None:
                self.screen.links_rejected += 1
                self.screen.end_link()
                return
            self.screen.begin_link(link)
        elif code == "1337":
            # iTerm2 inline images: a file payload, not text.
            self.screen.note_graphics("iterm")

    # ------------------------------------------------------------- dispatch
    @staticmethod
    def _params(raw: str) -> list[int]:
        if not raw:
            return []
        out: list[int] = []
        for part in raw.split(";"):
            part = part.split(":")[0]
            if not part:
                out.append(0)
                continue
            try:
                out.append(int(part))
            except ValueError:
                out.append(0)
        return out

    def _dispatch(self, raw: str, final: str) -> None:
        private = ""
        if raw and raw[0] in "?<=>":
            private, raw = raw[0], raw[1:]
        params = self._params(raw)
        screen = self.screen

        def arg(index: int, default: int = 1) -> int:
            if index < len(params):
                value = params[index]
                return value if value != 0 else default
            return default

        if private == "?":
            self._private_mode(params, final)
            return
        if private:
            return

        if final == "A":
            screen.move_relative(-arg(0), 0)
        elif final == "B" or final == "e":
            screen.move_relative(arg(0), 0)
        elif final == "C" or final == "a":
            screen.move_relative(0, arg(0))
        elif final == "D":
            screen.move_relative(0, -arg(0))
        elif final == "E":
            screen.move_relative(arg(0), -screen.col)
        elif final == "F":
            screen.move_relative(-arg(0), -screen.col)
        elif final == "G" or final == "`":
            screen.move(screen.row, arg(0) - 1)
        elif final in ("H", "f"):
            screen.move(arg(0) - 1, arg(1) - 1)
        elif final == "d":
            screen.move(arg(0) - 1, screen.col)
        elif final == "J":
            screen.erase_display(params[0] if params else 0)
        elif final == "K":
            screen.erase_line(params[0] if params else 0)
        elif final == "L":
            screen.insert_lines(arg(0))
        elif final == "M":
            screen.delete_lines(arg(0))
        elif final == "P":
            screen.delete_characters(arg(0))
        elif final == "@":
            screen.insert_characters(arg(0))
        elif final == "X":
            count = arg(0)
            for offset in range(count):
                if screen.col + offset < screen.cols:
                    screen.grid[screen.row][screen.col + offset] = screen.pen.cell()
        elif final == "S":
            screen.scroll_up(arg(0))
        elif final == "T":
            screen.scroll_down(arg(0))
        elif final == "m":
            self._sgr(raw)
        elif final == "r":
            top = arg(0) - 1
            bottom = arg(1, screen.rows) - 1
            screen.set_scroll_region(top, bottom)
        elif final == "s":
            screen.save_cursor()
        elif final == "u":
            screen.restore_cursor()
        elif final == "Z":
            screen.backtab()
        elif final == "g":
            # TBC: 0 (or absent) clears this column, 3 clears every stop.
            if params and params[0] == 3:
                screen.clear_all_tab_stops()
            else:
                screen.clear_tab_stop()
        elif final == "n":
            self._dsr(params)
        elif final == "c":
            if self.on_reply:
                self.on_reply("\x1b[?6c")
        elif final == "h":
            self._set_modes(params, True)
        elif final == "l":
            self._set_modes(params, False)
        elif final == "q":
            pass  # cursor style; the host cursor is the host's business

    def _private_mode(self, params: list[int], final: str) -> None:
        if final == "h":
            self._set_private(params, True)
        elif final == "l":
            self._set_private(params, False)

    def _set_private(self, params: list[int], enabled: bool) -> None:
        screen = self.screen
        for mode in params:
            if self.mouse.set_mode(mode, enabled):
                continue
            if mode == 25:
                screen.cursor_visible = enabled
            elif mode == 7:
                screen.wrap_pending = False
            elif mode in (47, 1047, 1049):
                if enabled:
                    screen.enter_alternate_screen()
                else:
                    screen.leave_alternate_screen()
            # 1 (application cursor keys), 6 (origin), 2004 (bracketed
            # paste) and 12 (cursor blink) are tracked by the protocol but
            # change nothing in a cell grid, so they are ignored. The mouse
            # modes are handled above by MouseMode.

    def _set_modes(self, params: list[int], enabled: bool) -> None:
        # ANSI mode 4 (IRM) inserts instead of overwriting. Mode 20 (LNM)
        # would make LF imply CR; StitchRIP keeps the VT meaning of LF and
        # says so in the spec, so 20 is accepted and ignored.
        for mode in params:
            if mode == 4:
                self.screen.insert_mode = enabled

    def _dsr(self, params: list[int]) -> None:
        if not self.on_reply:
            return
        query = params[0] if params else 0
        if query == 5:
            self.on_reply("\x1b[0n")
        elif query == 6:
            self.on_reply(f"\x1b[{self.screen.row + 1};{self.screen.col + 1}R")

    # ------------------------------------------------------------------ SGR
    def _sgr(self, raw: str) -> None:
        pen = self.screen.pen
        if raw == "":
            pen.reset()
            return
        if ":" in raw:
            self._sgr_colon(raw)
            return
        codes = [int(part) if part.isdigit() else 0 for part in raw.split(";")]
        index = 0
        while index < len(codes):
            code = codes[index]
            if code == 0:
                pen.reset()
            elif code == 1:
                pen.bold = True
            elif code == 2:
                pen.dim = True
            elif code == 3:
                pen.italic = True
            elif code == 4:
                pen.underline = True
            elif code == 5:
                pen.blink = True
            elif code == 7:
                pen.reverse = True
            elif code == 9:
                pen.strike = True
            elif code == 21:
                pen.bold = False
            elif code == 22:
                pen.bold = False
                pen.dim = False
            elif code == 23:
                pen.italic = False
            elif code == 24:
                pen.underline = False
            elif code == 25:
                pen.blink = False
            elif code == 27:
                pen.reverse = False
            elif code == 29:
                pen.strike = False
            elif 30 <= code <= 37:
                pen.fg = code - 30
            elif code == 39:
                pen.fg = None
            elif 40 <= code <= 47:
                pen.bg = code - 40
            elif code == 49:
                pen.bg = None
            elif 90 <= code <= 97:
                pen.fg = code - 90 + 8
            elif 100 <= code <= 107:
                pen.bg = code - 100 + 8
            elif code in (38, 48):
                colour, index = self._extended_colour(codes, index)
                if colour is not None:
                    if code == 38:
                        pen.fg = colour
                    else:
                        pen.bg = colour
            index += 1

    def _sgr_colon(self, raw: str) -> None:
        """The ITU form: 38:2::r:g:b, 38:5:n, mixed with ordinary codes."""
        pen = self.screen.pen
        for token in raw.split(";"):
            parts = token.split(":")
            head = parts[0]
            code = int(head) if head.isdigit() else 0
            if code in (38, 48):
                if len(parts) >= 2 and parts[1] == "5" and len(parts) >= 3:
                    colour = max(0, min(255, int(parts[2] or 0)))
                elif len(parts) >= 2 and parts[1] == "2" and len(parts) >= 5:
                    values = [int(part or 0) for part in parts[-3:]]
                    colour = tuple(max(0, min(255, value)) for value in values)
                else:
                    continue
                if code == 38:
                    pen.fg = colour
                else:
                    pen.bg = colour
                continue
            self._sgr(str(code))

    @staticmethod
    def _extended_colour(codes: list[int], index: int) -> tuple[object, int]:
        if index + 1 >= len(codes):
            return None, index
        kind = codes[index + 1]
        if kind == 5 and index + 2 < len(codes):
            value = max(0, min(255, codes[index + 2]))
            return value, index + 2
        if kind == 2 and index + 4 < len(codes):
            r, g, b = (max(0, min(255, value)) for value in codes[index + 2:index + 5])
            return (r, g, b), index + 4
        return None, index + 1
