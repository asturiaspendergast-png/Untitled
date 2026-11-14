"""Small, dependency-free crash and clean-run logger for repository scripts.

The logger is deliberately opt-in: a script imports :func:`install` once, near
the top, and the returned run writes one JSON line and one human-readable line
when the process exits.  Uncaught exceptions from the main thread and worker
threads are recorded with the exception type, message, formatted traceback and
one record per stack frame (file, line, function and source line).

At the end of a clean process the record is::

    status: "no_error_yet_found"
    message: "<script name> no error yet found <UTC timestamp>"

Nothing here needs a third-party package.  The default destination is
``logs/dev/script-diagnostics.jsonl`` and ``logs/dev/script-diagnostics.log``;
override it with ``directory=...`` or ``STITCHREAPEROS_LOG_DIR``.

Usage at the end of a script (leave it commented out until needed)::

    # from stitchreaperos.dev.diagnostics import install
    # _diagnostics = install("my_script.py")

The import is intentionally not added to every executable in the repository:
one shared module avoids seven copies of the same hook drifting apart.  The
snippet in ``docs/DEVELOPMENT_DIAGNOSTICS.md`` can be copied into a script when
a developer wants its own local log.
"""

from __future__ import annotations

import atexit
import json
import os
import platform
import sys
import threading
import traceback
from dataclasses import dataclass, field
from datetime import datetime, timezone
from pathlib import Path
from types import TracebackType
from typing import Any

SCHEMA = "stitchreaperos.diagnostics.v1"
DEFAULT_JSONL = "script-diagnostics.jsonl"
DEFAULT_TEXT = "script-diagnostics.log"
MAX_SOURCE_LINE = 500
MAX_MESSAGE = 2000


def _utc_now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="milliseconds")


def _default_directory() -> Path:
    configured = os.environ.get("STITCHREAPEROS_LOG_DIR")
    if configured:
        return Path(configured).expanduser()
    return Path(__file__).resolve().parents[2] / "logs" / "dev"


def _script_name(value: str | None) -> str:
    if value:
        return Path(value).name
    return Path(sys.argv[0]).name or "interactive"


def _frame_records(tb: TracebackType | None) -> list[dict[str, Any]]:
    records: list[dict[str, Any]] = []
    for frame in traceback.extract_tb(tb):
        records.append(
            {
                "file": frame.filename,
                "line": frame.lineno,
                "function": frame.name,
                "source": (frame.line or "").strip()[:MAX_SOURCE_LINE],
            }
        )
    return records


def _error_record(
    exc_type: type[BaseException] | None,
    exc: BaseException | None,
    tb: TracebackType | None,
    *,
    thread: str,
    context: dict[str, Any] | None,
) -> dict[str, Any]:
    exception_type = getattr(exc_type, "__name__", type(exc).__name__ if exc else "UnknownError")
    message = str(exc) if exc is not None else "unknown exception"
    formatted = "".join(traceback.format_exception(exc_type, exc, tb)) if exc_type else ""
    return {
        "status": "error",
        "thread": thread,
        "exception": {
            "type": exception_type,
            "message": message[:MAX_MESSAGE],
        },
        "frames": _frame_records(tb),
        "traceback": formatted[-12000:],
        "context": context or {},
    }


@dataclass
class DiagnosticsRun:
    """One process-scoped diagnostics run."""

    script: str
    directory: Path
    started_at: str = field(default_factory=_utc_now)
    run_id: str = field(default_factory=lambda: os.urandom(8).hex())
    jsonl_name: str = DEFAULT_JSONL
    text_name: str = DEFAULT_TEXT
    _errors: list[dict[str, Any]] = field(default_factory=list, init=False)
    _closed: bool = field(default=False, init=False)
    _lock: threading.Lock = field(default_factory=threading.Lock, init=False)

    @property
    def jsonl_path(self) -> Path:
        return self.directory / self.jsonl_name

    @property
    def text_path(self) -> Path:
        return self.directory / self.text_name

    def record_exception(
        self,
        exc_type: type[BaseException] | None,
        exc: BaseException | None,
        tb: TracebackType | None,
        *,
        thread: str = "main",
        context: dict[str, Any] | None = None,
    ) -> None:
        """Record an exception.  The first one is retained as the primary error."""
        with self._lock:
            if not self._errors:
                self._errors.append(
                    _error_record(exc_type, exc, tb, thread=thread, context=context)
                )

    def record_error(self, message: str, *, context: dict[str, Any] | None = None) -> None:
        """Record a handled error that should still make the run fail."""
        self.record_exception(RuntimeError, RuntimeError(message), None, context=context)

    def close(self, *, status: str | None = None) -> dict[str, Any] | None:
        """Write the final record once and return it.

        ``status`` is accepted for callers that already know the outcome; when it
        is omitted, a recorded error wins over a clean run.  Closed runs are
        idempotent, so a late thread hook cannot create a second record.
        """
        with self._lock:
            if self._closed:
                return None
            self._closed = True
            finished_at = _utc_now()
            primary = self._errors[0] if self._errors else None
            final_status = status or ("error" if primary else "no_error_yet_found")

            record: dict[str, Any] = {
                "schema": SCHEMA,
                "run_id": self.run_id,
                "script": self.script,
                "status": final_status,
                "started_at": self.started_at,
                "finished_at": finished_at,
                "cwd": os.getcwd(),
                "argv": list(sys.argv),
                "python": platform.python_version(),
                "platform": platform.platform(),
                "pid": os.getpid(),
                "error_count": len(self._errors),
            }
            if final_status == "no_error_yet_found":
                record["message"] = (
                    f"{self.script} no error yet found {finished_at}"
                )
                record["exception"] = None
                record["frames"] = []
                record["traceback"] = ""
            else:
                record["message"] = (
                    f"{self.script} failed: {primary['exception']['type']}: "
                    f"{primary['exception']['message']}"
                    if primary
                    else f"{self.script} failed"
                )
                record.update(primary or {})

        self._write(record)
        return record

    def _write(self, record: dict[str, Any]) -> None:
        try:
            self.directory.mkdir(parents=True, exist_ok=True)
            with self.jsonl_path.open("a", encoding="utf-8") as handle:
                handle.write(json.dumps(record, ensure_ascii=False) + "\n")
            line = (
                f"{record['finished_at']} [{record['script']}] "
                f"{record['message']}\n"
            )
            if record["status"] == "error":
                line += record.get("traceback", "")
                if line and not line.endswith("\n"):
                    line += "\n"
            with self.text_path.open("a", encoding="utf-8") as handle:
                handle.write(line)
        except OSError as write_error:
            # Logging must never be the reason a script cannot finish.
            print(
                f"diagnostics: could not write {self.directory}: {write_error}",
                file=sys.stderr,
            )


def install(
    script_name: str | None = None,
    *,
    directory: str | Path | None = None,
    jsonl_name: str = DEFAULT_JSONL,
    text_name: str = DEFAULT_TEXT,
    capture_threads: bool = True,
) -> DiagnosticsRun:
    """Install process-wide exception hooks and return the run handle.

    Call once per process, normally at module import time.  The clean record is
    written by ``atexit``; an uncaught exception is recorded by the exception
    hook and then written by the same exit path.
    """
    run = DiagnosticsRun(
        script=_script_name(script_name),
        directory=Path(directory).expanduser() if directory else _default_directory(),
        jsonl_name=jsonl_name,
        text_name=text_name,
    )

    previous_excepthook = sys.excepthook

    def excepthook(
        exc_type: type[BaseException],
        exc: BaseException,
        tb: TracebackType | None,
    ) -> None:
        run.record_exception(exc_type, exc, tb, thread="main")
        previous_excepthook(exc_type, exc, tb)

    sys.excepthook = excepthook

    previous_thread_hook = threading.excepthook

    if capture_threads:
        def thread_hook(args: threading.ExceptHookArgs) -> None:
            thread_name = args.thread.name if args.thread is not None else "unknown"
            run.record_exception(
                args.exc_type,
                args.exc_value,
                args.exc_traceback,
                thread=thread_name,
            )
            previous_thread_hook(args)

        threading.excepthook = thread_hook

    atexit.register(run.close)
    return run
