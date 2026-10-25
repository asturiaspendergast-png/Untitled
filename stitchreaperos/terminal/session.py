"""The session: the program on the other side of the glass.

A terminal without a child process is a text editor. This file owns the real
thing: on POSIX it allocates a pseudo-terminal, puts the child on the slave side
and reads the master, so the child sees a terminal (isatty, window size, job
control, SIGWINCH) rather than a pipe. On Windows there is no portable PTY in
the standard library, so it falls back to pipes and says so through ``tty``
instead of pretending.

Nothing here interprets output. Bytes in, bytes out; the parser does the rest.
"""
from __future__ import annotations

import os
import shutil
import signal
import struct
import subprocess
import sys
import threading
import time
from dataclasses import dataclass

IS_WINDOWS = os.name == "nt"


def default_shell() -> list[str]:
    """The child used when none is given: a shell, not a login shell."""
    if IS_WINDOWS:
        return [os.environ.get("COMSPEC", "cmd.exe")]
    return [os.environ.get("SHELL") or "/bin/sh"]


@dataclass
class Exit:
    code: int


class Session:
    """Common surface for a PTY-backed or pipe-backed child."""

    tty = False

    def __init__(self, argv: list[str], *, cwd: str | None = None,
                 env: dict[str, str] | None = None, rows: int = 24, cols: int = 80) -> None:
        self.argv = argv
        self.cwd = cwd
        self.env = env
        self.rows = rows
        self.cols = cols
        self._running = False

    # ------------------------------------------------------------- lifecycle
    def start(self) -> "Session":
        raise NotImplementedError

    def close(self) -> None:
        raise NotImplementedError

    # ------------------------------------------------------------------- io
    def write(self, data: bytes) -> None:
        raise NotImplementedError

    def drain(self) -> bytes:
        raise NotImplementedError

    def resize(self, rows: int, cols: int) -> None:
        self.rows, self.cols = rows, cols

    def poll(self) -> int | None:
        raise NotImplementedError

    @property
    def running(self) -> bool:
        return self._running

    def wait_exit(self, timeout: float = 5.0) -> int | None:
        deadline = time.time() + timeout
        while time.time() < deadline:
            code = self.poll()
            if code is not None:
                return code
            time.sleep(0.02)
        return None


class PtySession(Session):
    """POSIX: the child really is on a terminal."""

    tty = True

    def __init__(self, argv: list[str], **kwargs) -> None:
        super().__init__(argv, **kwargs)
        self._master = -1
        self._slave = -1
        self._process: subprocess.Popen | None = None
        self._buffer = bytearray()
        self._lock = threading.Lock()
        self._reader: threading.Thread | None = None
        self._eof = threading.Event()

    def start(self) -> "PtySession":
        import fcntl
        import pty
        import termios

        self._master, self._slave = pty.openpty()
        self._set_winsize(self.rows, self.cols)
        try:
            self._process = subprocess.Popen(
                self.argv, stdin=self._slave, stdout=self._slave, stderr=self._slave,
                cwd=self.cwd, env=self.env, close_fds=True, start_new_session=True,
            )
        except FileNotFoundError:
            os.close(self._master)
            os.close(self._slave)
            raise
        os.close(self._slave)
        self._slave = -1
        os.set_blocking(self._master, True)
        self._running = True
        self._reader = threading.Thread(target=self._read_loop, daemon=True,
                                        name="stitchrip-pty")
        self._reader.start()
        return self

    def _set_winsize(self, rows: int, cols: int) -> None:
        import fcntl
        import termios

        packed = struct.pack("HHHH", rows, cols, 0, 0)
        try:
            fcntl.ioctl(self._master, termios.TIOCSWINSZ, packed)
        except OSError:
            pass

    def _read_loop(self) -> None:
        while True:
            try:
                chunk = os.read(self._master, 65536)
            except OSError:
                break
            if not chunk:
                break
            with self._lock:
                self._buffer.extend(chunk)
        self._eof.set()
        self._running = False

    # ------------------------------------------------------------------- io
    def write(self, data: bytes) -> None:
        if self._master < 0:
            return
        try:
            os.write(self._master, data)
        except OSError:
            self._running = False

    def drain(self) -> bytes:
        with self._lock:
            data = bytes(self._buffer)
            self._buffer.clear()
        return data

    def resize(self, rows: int, cols: int) -> None:
        super().resize(rows, cols)
        if self._master >= 0:
            self._set_winsize(rows, cols)
        # start_new_session=True leaves the child without a controlling
        # terminal, so the kernel cannot deliver SIGWINCH from the ioctl alone.
        # Deliver it explicitly; the size itself is already on the slave.
        if self._process is not None and self._process.poll() is None and hasattr(signal, "SIGWINCH"):
            try:
                self._process.send_signal(signal.SIGWINCH)
            except OSError:
                pass

    def poll(self) -> int | None:
        if self._process is None:
            return None
        return self._process.poll()

    def close(self) -> None:
        if self._process is not None and self._process.poll() is None:
            self._process.terminate()
            try:
                self._process.wait(timeout=2.0)
            except subprocess.TimeoutExpired:
                self._process.kill()
        for descriptor in (self._master,):
            if descriptor >= 0:
                try:
                    os.close(descriptor)
                except OSError:
                    pass
        self._master = -1
        self._running = False


class PipeSession(Session):
    """Everywhere else: pipes, no window size, no job control. Says so."""

    tty = False

    def __init__(self, argv: list[str], **kwargs) -> None:
        super().__init__(argv, **kwargs)
        self._process: subprocess.Popen | None = None
        self._buffer = bytearray()
        self._lock = threading.Lock()
        self._reader: threading.Thread | None = None

    def start(self) -> "PipeSession":
        flags = 0
        if IS_WINDOWS:
            flags = getattr(subprocess, "CREATE_NEW_PROCESS_GROUP", 0)
        self._process = subprocess.Popen(
            self.argv, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT, cwd=self.cwd, env=self.env,
            bufsize=0, creationflags=flags,
        )
        self._running = True
        self._reader = threading.Thread(target=self._read_loop, daemon=True,
                                        name="stitchrip-pipe")
        self._reader.start()
        return self

    def _read_loop(self) -> None:
        assert self._process is not None and self._process.stdout is not None
        while True:
            chunk = self._process.stdout.read(4096)
            if not chunk:
                break
            with self._lock:
                self._buffer.extend(chunk)
        self._running = False

    def write(self, data: bytes) -> None:
        if self._process is None or self._process.stdin is None:
            return
        try:
            self._process.stdin.write(data)
            self._process.stdin.flush()
        except (BrokenPipeError, ValueError):
            self._running = False

    def drain(self) -> bytes:
        with self._lock:
            data = bytes(self._buffer)
            self._buffer.clear()
        return data

    def poll(self) -> int | None:
        return self._process.poll() if self._process else None

    def close(self) -> None:
        if self._process is not None and self._process.poll() is None:
            self._process.terminate()
            try:
                self._process.wait(timeout=2.0)
            except subprocess.TimeoutExpired:
                self._process.kill()
        self._running = False


def open_session(argv: list[str] | None = None, **kwargs) -> Session:
    """Pick the best session this host can actually provide."""
    command = argv or default_shell()
    implementation = PipeSession if IS_WINDOWS else PtySession
    return implementation(command, **kwargs).start()
