"""Bracketed paste, normalized before it reaches the shell.

A paste is not typing. If a terminal sends the six lines of a pasted block as
six newline-terminated inputs, the shell runs six commands before the user has
read any of them. Bracketed paste (DEC 2004) lets the terminal mark the block;
this module turns that block into one editable line, with newlines folded to
spaces, so nothing executes until the user presses Enter.

The filter is a byte state machine because markers arrive split across reads in
practice, and because a terminal that has never heard of 2004 must pass through
untouched. It lives at the glass, not in the shell, so any child the emulator
runs can be given the same treatment.
"""
from __future__ import annotations

import re

START = b"\x1b[200~"
END = b"\x1b[201~"
START_TEXT = START.decode()
END_TEXT = END.decode()


def _partial_suffix(buffer: bytes, marker: bytes) -> int:
    """Length of the longest suffix of ``buffer`` that starts ``marker``."""
    limit = min(len(buffer), len(marker) - 1)
    for size in range(limit, 0, -1):
        if marker.startswith(buffer[-size:]):
            return size
    return 0


_CONTROL_BYTES = re.compile(
    rb"\x1b\[[0-?]*[ -/]*[@-~]"
    rb"|\x1b\][^\x07]*(?:\x07|\x1b\\)"
    rb"|\x1b[@-_]"
    rb"|[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]"
)
_CONTROL_TEXT = re.compile(
    r"\x1b\[[0-?]*[ -/]*[@-~]"
    r"|\x1b\][^\x07]*(?:\x07|\x1b\\)"
    r"|\x1b[@-_]"
    r"|[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]"
)


def _clean_bytes(block: bytes) -> bytes:
    """Remove controls copied alongside text, but keep tabs as spaces."""
    block = block.replace(b"\t", b" ")
    return _CONTROL_BYTES.sub(b"", block)


def _clean_text(text: str) -> str:
    return _CONTROL_TEXT.sub("", text.replace("\t", " "))


def normalize_block(block: bytes) -> bytes:
    """A pasted block becomes one safe line.

    CRLF, CR and LF each become a space. Control bytes and escape sequences
    copied from a coloured terminal are removed: a paste must not be able to
    inject a cursor movement or an operating-system command into the line.
    """
    text = _clean_bytes(block)
    text = text.replace(b"\r\n", b"\n").replace(b"\r", b"\n")
    return text.replace(b"\n", b" ")


class PasteFilter:
    """Incremental 200~/201~ stripper. Feed bytes, forward what it returns."""

    def __init__(self) -> None:
        self.active = False
        self._buffer = bytearray()
        self._pending = b""

    def feed(self, data: bytes) -> bytes:
        data = self._pending + data
        self._pending = b""
        out = bytearray()
        index = 0
        while index < len(data):
            if not self.active:
                start = data.find(START, index)
                if start == -1:
                    chunk = data[index:]
                    held = _partial_suffix(chunk, START)
                    out += chunk[:len(chunk) - held]
                    self._pending = chunk[len(chunk) - held:]
                    return bytes(out)
                out += data[index:start]
                self.active = True
                index = start + len(START)
            else:
                end = data.find(END, index)
                if end == -1:
                    chunk = data[index:]
                    held = _partial_suffix(chunk, END)
                    self._buffer += chunk[:len(chunk) - held]
                    self._pending = chunk[len(chunk) - held:]
                    return bytes(out)
                self._buffer += data[index:end]
                out += normalize_block(bytes(self._buffer))
                self._buffer.clear()
                self.active = False
                index = end + len(END)
        return bytes(out)

    def flush(self) -> bytes:
        """Return held bytes at end of input (a lone ESC is not a marker)."""
        pending = self._pending + bytes(self._buffer)
        self._pending = b""
        self._buffer.clear()
        self.active = False
        return pending


def normalize_line(text: str) -> str:
    """Shell-side fallback: strip markers and fold newlines into one line.

    Readline normally consumes the markers itself, but a bracketed paste that
    reaches the buffer as literal newlines must still not become several
    commands. Every newline in one submitted line is therefore folded, with or
    without markers; ``execute`` already receives one line at a time from files
    and pipes, so this only affects a multi-line paste.
    """
    text = text.replace(START_TEXT, "").replace(END_TEXT, "")
    text = _clean_text(text)
    return text.replace("\r\n", " ").replace("\r", " ").replace("\n", " ")


def has_markers(text: str) -> bool:
    return START_TEXT in text or END_TEXT in text
