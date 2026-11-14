"""The opt-in Vera panel and its codex-backed answer surface.

The panel is not a second Vera and it does not render a second body.  It is a
small session-side surface that opens Vera's real codex only after the session
was started with the explicit ``--vera`` flag.  With the flag absent this module
is never asked to import Vera, so the default session neither creates a Vera
home nor changes its state payload.

Answers come from :class:`vera_bishop.limbs.stitchrip.VeraSession`, which reads
the same ``vera-bishop`` scope through the same Codex bridge as the terminal
``vera`` builtin.  ``ask`` crosses that bridge, so every panel answer has a
trace; the panel formats no answer of its own.
"""
from __future__ import annotations

import threading
from pathlib import Path
from typing import Any

from .state import WindowState


class VeraPanelError(ValueError):
    """A panel request that cannot be answered without pretending."""

    def __init__(self, code: str, message: str) -> None:
        super().__init__(message)
        self.code = code


class VeraLiveFeed:
    """The opt-in 3D motor feed owned by the panel that opened it.

    The feed ticks the same ``VeraLoop`` the codex panel reads, so there is one
    Vera, not a second simulation. The local bridge is started only after an
    explicit panel launch; closing the panel stops both the socket and the
    tick thread. ``requested`` records the opt-in intent; ``enabled`` records a
    bridge that actually started. A failed bridge is offline, a started bridge
    with no renderer is waiting, and neither is silently treated as live.
    """

    def __init__(self, loop: Any, lock: Any, *, port: int = 8765,
                 interval: float = 0.4) -> None:
        self.loop = loop
        self._lock = lock
        self.port = int(port)
        self.interval = max(0.05, float(interval))
        self._bridge: Any | None = None
        self._original_send: Any | None = None
        self._thread: threading.Thread | None = None
        self._stop = threading.Event()
        self._requested = False
        self._error = ""
        self._frames = 0
        self._ticks = 0

    @property
    def enabled(self) -> bool:
        return self._bridge is not None

    @property
    def requested(self) -> bool:
        return self._requested

    def start(self) -> bool:
        self._requested = True
        self._error = ""
        if self._thread is not None:
            return True
        bridge = None
        try:
            from vera_bishop.limbs.godot_bridge import GodotBridge
            bridge = GodotBridge("127.0.0.1", self.port)
            bridge.start()
        except Exception as exc:
            if bridge is not None:
                bridge.stop()
            self._error = str(exc)
            return False
        self._bridge = bridge
        self._original_send = self.loop.avatar._send
        original_send = self._original_send

        def send(message: dict[str, Any]) -> None:
            original_send(message)
            if bridge.send(message):
                self._frames += 1

        self.loop.avatar._send = send
        self._stop.clear()
        self._thread = threading.Thread(
            target=self._run, name="vera-3d-feed", daemon=True
        )
        self._thread.start()
        return True

    def _run(self) -> None:
        while not self._stop.is_set():
            try:
                with self._lock:
                    if self._stop.is_set():
                        break
                    self.loop.tick()
                    self._ticks += 1
            except Exception as exc:
                self._error = str(exc)
                break
            self._stop.wait(self.interval)

    def stop(self) -> None:
        self._stop.set()
        thread = self._thread
        self._thread = None
        if thread is not None:
            thread.join(timeout=2.0)
        bridge = self._bridge
        self._bridge = None
        if bridge is not None:
            bridge.stop()
        if self._original_send is not None:
            self.loop.avatar._send = self._original_send
            self._original_send = None
        self._requested = False
        self._error = ""

    def snapshot(self) -> dict[str, Any]:
        bridge = self._bridge
        return {
            "requested": self._requested,
            "enabled": bridge is not None,
            "connected": bool(bridge is not None and bridge.connected),
            "port": int(bridge.port) if bridge is not None else 0,
            "frames": self._frames,
            "ticks": self._ticks,
            "error": self._error,
        }


class VeraPanel:
    """The codex-backed half of the live panel.

    ``home`` is Vera's own codex directory, normally ``<session home>/vera``.
    The default-off path never constructs this class at all.
    """

    def __init__(self, home: Path, *, live_3d: bool = False,
                 live_port: int = 8765, live_interval: float = 0.4) -> None:
        self.home = Path(home)
        self._session: Any | None = None
        self._status: dict[str, Any] = {}
        self._live_3d = bool(live_3d)
        self._live_port = int(live_port)
        self._live_interval = float(live_interval)
        self._live: VeraLiveFeed | None = None
        self._lock = threading.RLock()

    @property
    def enabled(self) -> bool:
        return self._session is not None

    def _require_session(self) -> Any:
        if self._session is None:
            raise VeraPanelError("vera_disabled", "the Vera panel is off")
        return self._session

    def enable(self) -> dict[str, Any]:
        """Open Vera's codex and return the panel's first status."""
        with self._lock:
            if self._session is not None:
                return self.status()
            try:
                from vera_bishop.limbs.stitchrip import VeraSession
            except Exception as exc:  # pragma: no cover - dependency failure
                raise VeraPanelError(
                    "vera_unavailable",
                    "Vera is not importable in this installation",
                ) from exc
            try:
                self._session = VeraSession(self.home)
            except Exception as exc:
                raise VeraPanelError(
                    "vera_unavailable",
                    "Vera's codex could not be opened",
                ) from exc
            if self._live_3d and self._live is None:
                self._live = VeraLiveFeed(
                    self._session.loop,
                    self._lock,
                    port=self._live_port,
                    interval=self._live_interval,
                )
                self._live.start()
            return self.status()

    def _body_snapshot(self) -> dict[str, Any]:
        if self._live is not None:
            return self._live.snapshot()
        return {
            "requested": False,
            "enabled": False,
            "connected": False,
            "port": 0,
            "frames": 0,
            "ticks": 0,
            "error": "",
        }

    def refresh(self) -> None:
        """Read Vera's real status without ever inventing an offline success."""
        with self._lock:
            session = self._require_session()
            try:
                loop = session.loop
                text = session.status()
                status = {
                    "enabled": True,
                    "live": True,
                    "tick": int(loop.tick_count),
                    "mood": str(loop.personality.mood),
                    "memory_records": int(loop.memory.count()),
                    "text": text,
                }
            except Exception as exc:
                status = {
                    "enabled": True,
                    "live": False,
                    "tick": 0,
                    "mood": "",
                    "memory_records": 0,
                    "text": "",
                    "error": str(exc),
                }
            status["body"] = self._body_snapshot()
            self._status = status

    def status(self) -> dict[str, Any]:
        self.refresh()
        with self._lock:
            return dict(self._status)

    def state(self) -> dict[str, Any] | None:
        """The small state object the session may carry while the panel is open."""
        with self._lock:
            if not self.enabled:
                return None
            body = self._body_snapshot()
            return {
                "enabled": True,
                "live": bool(self._status.get("live", False)),
                "tick": int(self._status.get("tick", 0)),
                "mood": str(self._status.get("mood", "")),
                "memory_records": int(self._status.get("memory_records", 0)),
                "body": body,
            }

    def ask(self, query: str) -> dict[str, Any]:
        """Return Vera's actual codex-backed recall text for *query*."""
        with self._lock:
            session = self._require_session()
            text = str(query).strip()
            if not text:
                raise VeraPanelError("query_required", "Vera needs a question to search for")
            if len(text) > 500:
                raise VeraPanelError("query_too_long", "the query is longer than 500 characters")
            try:
                result = session.bridge.call("recall", query=text)
            except Exception as exc:
                self._status = {
                    **self._status,
                    "live": False,
                    "text": "",
                    "error": str(exc),
                }
                raise VeraPanelError(
                    "vera_unavailable",
                    "Vera could not answer from her codex",
                ) from exc
            if not result.ok:
                self._status = {
                    **self._status,
                    "live": False,
                    "text": "",
                    "error": result.text,
                }
                raise VeraPanelError("vera_unavailable", result.text)
            return {
                "query": text,
                "answer": result.text,
                "live": bool(self._status.get("live", False)),
                "trace": result.trace.trace_id,
            }

    def close(self) -> None:
        """Stop the optional body feed, then drop the codex reference."""
        live = self._live
        if live is not None:
            live.stop()
        with self._lock:
            self._live = None
            self._session = None
            self._status = {}


class VeraPanelApp:
    """A session window that owns one opt-in Vera panel."""

    def __init__(self, window: WindowState, home: Path, *,
                 live_3d: bool = False, live_port: int = 8765) -> None:
        self.window = window
        self.panel = VeraPanel(
            home, live_3d=live_3d, live_port=live_port
        )
        self.panel.enable()

    def close(self) -> None:
        self.panel.close()

    def status(self) -> dict[str, Any]:
        return self.panel.status()

    def ask(self, query: str) -> dict[str, Any]:
        return self.panel.ask(query)


__all__ = ["VeraLiveFeed", "VeraPanel", "VeraPanelApp", "VeraPanelError"]
