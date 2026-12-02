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
        self._close_result: dict[str, object] | None = None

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

    def close(self) -> dict[str, object]:
        """Close the terminal and report whether the real child left cleanly.

        The shell is asked to exit first so closing a window is not a SIGTERM.
        A child that ignores the line is terminated after a short grace period;
        its negative return code is recorded instead of calling that clean.
        """
        if self._closed:
            return dict(self._close_result or {})
        self._closed = True
        self.terminal.close()
        status = self.session.poll()
        method = "already-exited"
        if status is None:
            self.session.write(b"exit\n")
            status = self.session.wait_exit(1.0)
            method = "exit" if status is not None else "terminated"
        closed_status = self.session.close()
        if status is None:
            status = closed_status
        clean = status == 0
        self._close_result = {
            "window": self.window.id,
            "app": "terminal",
            "exit_status": status,
            "clean": clean,
            "method": method,
        }
        return dict(self._close_result)
