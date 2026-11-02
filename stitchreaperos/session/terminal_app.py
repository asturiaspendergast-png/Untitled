"""The session's terminal app: the existing StitchRIP PTY, no second shell."""
from __future__ import annotations

import sys
from pathlib import Path

from stitchreaperos.terminal.app import Terminal, child_env
from stitchreaperos.terminal.screen import Cell
from stitchreaperos.terminal.session import open_session

from .frames import encode_terminal_frame
from .state import WindowState

TERMINAL_ROWS = 30
TERMINAL_COLS = 100


def session_command() -> list[str]:
    """The child shell, with its own boot chain skipped."""
    return [sys.executable, "-m", "stitchreaperos.terminal.shell", "--no-boot"]


def terminal_env(home: Path) -> dict[str, str]:
    env = child_env()
    env["STITCHRIP_HOME"] = str(Path(home) / "terminal")
    return env


class TerminalApp:
    def __init__(
        self,
        window: WindowState,
        *,
        home: Path,
        command: list[str] | None = None,
    ) -> None:
        self.window = window
        self.session = open_session(
            command or session_command(),
            rows=TERMINAL_ROWS,
            cols=TERMINAL_COLS,
            env=terminal_env(home),
        )
        self.terminal = Terminal(self.session)
        self._closed = False

    def pump(self) -> bool:
        return self.terminal.pump()

    def write(self, data: bytes) -> None:
        self.terminal.write(data)

    def resize(self, rows: int, cols: int) -> None:
        self.terminal.resize(rows, cols)

    def frame(
        self,
        previous: list[list[Cell]] | None = None,
    ) -> tuple[dict, list[list[Cell]]]:
        return encode_terminal_frame(self.window.id, self.terminal.screen, previous)

    def close(self) -> None:
        if self._closed:
            return
        self._closed = True
        self.terminal.close()
        self.session.close()
