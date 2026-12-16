"""Local web host for QAZ Store.

One HTML shell is served to phones and desktops. The browser chooses the
layout from the same app catalog the terminal uses, so the Android-style and
desktop-style views never show different apps or different wiring.

The server binds to 127.0.0.1 by default. It has no upload, no shell execution
and no write path except the RPG save slots and the persona memory log under
the local state directory.
"""
from __future__ import annotations

import argparse
import json
import mimetypes
import urllib.parse
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any

from .paths import APP_DIR
from .runtime import QazRuntime

WEB_DIR = (APP_DIR / "qaz_app" / "web").resolve()
MAX_BODY = 64 * 1024


class QazServer(ThreadingHTTPServer):
    """Threaded host that carries one runtime."""

    daemon_threads = True
    allow_reuse_address = True

    def __init__(self, address: tuple[str, int], runtime: QazRuntime) -> None:
        self.runtime = runtime
        super().__init__(address, QazRequestHandler)


class QazRequestHandler(BaseHTTPRequestHandler):
    server_version = "QazStore/1.00"
    server: QazServer

    def log_message(self, fmt: str, *args: Any) -> None:  # keep test output quiet
        return

    # ---- responses -------------------------------------------------------------

    def _send(self, status: int, body: bytes, content_type: str) -> None:
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Referrer-Policy", "no-referrer")
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)

    def _json(self, status: int, payload: dict[str, Any]) -> None:
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self._send(status, body, "application/json; charset=utf-8")

    def _not_found(self) -> None:
        self._json(HTTPStatus.NOT_FOUND, {"ok": False, "error": "not found"})

    def _read_json(self) -> dict[str, Any]:
        try:
            length = int(self.headers.get("Content-Length", "0") or 0)
        except ValueError as error:
            raise ValueError("bad Content-Length") from error
        if length < 0 or length > MAX_BODY:
            raise ValueError("request body is too large")
        raw = self.rfile.read(length) if length else b"{}"
        try:
            data = json.loads(raw.decode("utf-8"))
        except (UnicodeDecodeError, ValueError) as error:
            raise ValueError(f"invalid JSON body: {error}") from error
        if not isinstance(data, dict):
            raise ValueError("JSON body must be an object")
        return data

    def _static(self, name: str) -> None:
        if not name or name.startswith(".") or "\x00" in name:
            self._not_found()
            return
        relative = Path(name)
        if relative.is_absolute() or ".." in relative.parts:
            self._not_found()
            return
        try:
            target = (WEB_DIR / relative).resolve()
            target.relative_to(WEB_DIR)
        except (OSError, ValueError):
            self._not_found()
            return
        if not target.is_file():
            self._not_found()
            return
        content_type = mimetypes.guess_type(target.name)[0] or "application/octet-stream"
        if target.suffix == ".js":
            content_type = "text/javascript"
        if target.suffix in (".html", ".css", ".js", ".json"):
            content_type += "; charset=utf-8"
        self._send(HTTPStatus.OK, target.read_bytes(), content_type)

    # ---- HTTP verbs ------------------------------------------------------------

    def do_GET(self) -> None:
        path = urllib.parse.urlsplit(self.path).path
        runtime = self.server.runtime
        if path == "/":
            self._static("index.html")
        elif path == "/api/state":
            self._json(HTTPStatus.OK, runtime.snapshot())
        elif path == "/api/health":
            self._json(HTTPStatus.OK, {"ok": True, "version": runtime.version, "name": "QAZ Store"})
        elif path == "/api/rpg/state":
            self._json(HTTPStatus.OK, {"ok": True, "state": runtime.rpg.state()})
        elif path.startswith("/static/"):
            self._static(path[len("/static/"):])
        else:
            self._not_found()

    def do_HEAD(self) -> None:
        self.do_GET()

    def do_POST(self) -> None:
        path = urllib.parse.urlsplit(self.path).path
        routes = {
            "/api/terminal": self._post_terminal,
            "/api/personas/ask": self._post_personas_ask,
            "/api/vera/tick": self._post_vera_tick,
            "/api/rpg/new": self._post_rpg_new,
            "/api/rpg/action": self._post_rpg_action,
            "/api/rpg/travel": self._post_rpg_travel,
            "/api/rpg/boss": self._post_rpg_boss,
            "/api/rpg/explore": self._post_rpg_explore,
            "/api/rpg/save": self._post_rpg_save,
            "/api/rpg/load": self._post_rpg_load,
            "/api/academy/search": self._post_academy_search,
            "/api/academy/lesson": self._post_academy_lesson,
            "/api/math/generate": self._post_math_generate,
            "/api/calc": self._post_calc,
        }
        handler = routes.get(path)
        if handler is None:
            self._not_found()
            return
        try:
            body = self._read_json()
            result = handler(body)
        except Exception as error:  # domain errors are user input faults, not crashes
            self._json(HTTPStatus.BAD_REQUEST, {"ok": False, "error": str(error)})
            return
        self._json(HTTPStatus.OK, result)

    # ---- POST handlers ---------------------------------------------------------

    def _post_terminal(self, body: dict[str, Any]) -> dict[str, Any]:
        command = body.get("command")
        if not isinstance(command, str):
            raise ValueError("command must be a string")
        return self.server.runtime.terminal.run(command)

    def _post_personas_ask(self, body: dict[str, Any]) -> dict[str, Any]:
        persona = body.get("persona", "qaz")
        message = body.get("message")
        if not isinstance(persona, str) or not isinstance(message, str):
            raise ValueError("persona and message must be strings")
        if not message.strip():
            raise ValueError("message is empty")
        reply = self.server.runtime.personas.ask(persona, message[:2000])
        return {"ok": True, **reply.to_dict()}

    def _post_vera_tick(self, body: dict[str, Any]) -> dict[str, Any]:
        result = self.server.runtime.personas.vera_tick(body.get("ticks", 1))
        return {"ok": True, "result": result}

    def _post_rpg_new(self, body: dict[str, Any]) -> dict[str, Any]:
        name = body.get("name", "Bladebearer")
        seed = body.get("seed")
        if not isinstance(name, str):
            raise ValueError("name must be a string")
        if seed is not None and (isinstance(seed, bool) or not isinstance(seed, int)):
            raise ValueError("seed must be an integer")
        return {"ok": True, "state": self.server.runtime.rpg.new_game(name, seed)}

    def _post_rpg_action(self, body: dict[str, Any]) -> dict[str, Any]:
        action = body.get("action")
        if not isinstance(action, str):
            raise ValueError("action must be a string")
        return self.server.runtime.rpg.action(action)

    def _post_rpg_travel(self, body: dict[str, Any]) -> dict[str, Any]:
        zone = body.get("zone")
        if not isinstance(zone, str):
            raise ValueError("zone must be a string")
        return self.server.runtime.rpg.travel(zone)

    def _post_rpg_boss(self, body: dict[str, Any]) -> dict[str, Any]:
        return self.server.runtime.rpg.challenge_boss()

    def _post_rpg_explore(self, body: dict[str, Any]) -> dict[str, Any]:
        return self.server.runtime.rpg.explore()

    def _post_rpg_save(self, body: dict[str, Any]) -> dict[str, Any]:
        result = self.server.runtime.rpg.save(body.get("slot", 1))
        result.pop("path", None)
        return result

    def _post_rpg_load(self, body: dict[str, Any]) -> dict[str, Any]:
        result = self.server.runtime.rpg.load(body.get("slot", 1))
        return {"ok": True, "slot": result["slot"], "text": result["text"], "state": result["state"]}

    def _post_academy_search(self, body: dict[str, Any]) -> dict[str, Any]:
        query = body.get("query")
        if not isinstance(query, str):
            raise ValueError("query must be a string")
        results = self.server.runtime.academy.search(
            query,
            track=body.get("track") if isinstance(body.get("track"), str) else None,
            level=body.get("level") if isinstance(body.get("level"), str) else None,
            top=body.get("top", 8),
        )
        return {"ok": True, "results": results}

    def _post_academy_lesson(self, body: dict[str, Any]) -> dict[str, Any]:
        lesson_id = body.get("lesson_id")
        if not isinstance(lesson_id, str):
            raise ValueError("lesson_id must be a string")
        return {"ok": True, "lesson": self.server.runtime.academy.lesson(lesson_id)}

    def _post_math_generate(self, body: dict[str, Any]) -> dict[str, Any]:
        subject = body.get("subject")
        if not isinstance(subject, str):
            raise ValueError("subject must be a string")
        seed = body.get("seed")
        if isinstance(seed, bool) or not isinstance(seed, int):
            seed = None
        result = self.server.runtime.math.generate(
            subject,
            difficulty=str(body.get("difficulty") or "easy"),
            count=body.get("count", 3),
            seed=seed,
        )
        return {"ok": True, **result}

    def _post_calc(self, body: dict[str, Any]) -> dict[str, Any]:
        expression = body.get("expression")
        if not isinstance(expression, str) or not expression.strip():
            raise ValueError("expression must be a non-empty string")
        result = self.server.runtime.terminal.run("calc " + expression.replace("\n", " ")[:200])
        if not result.get("ok"):
            raise ValueError(result.get("error") or "cannot evaluate expression")
        return result


def make_server(
    runtime: QazRuntime,
    host: str = "127.0.0.1",
    port: int = 8787,
) -> QazServer:
    return QazServer((host, int(port)), runtime)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Run the QAZ Store local web host.")
    parser.add_argument("--host", default="127.0.0.1", help="bind address (default 127.0.0.1)")
    parser.add_argument("--port", type=int, default=8787, help="port (default 8787; 0 picks a free port)")
    parser.add_argument("--state-dir", default=None, help="state directory (default ~/.qaz_store)")
    parser.add_argument("--workspace", default=None, help="workspace root (default: auto-detect)")
    parser.add_argument("--seed", type=int, default=None, help="RPG seed for a new game")
    args = parser.parse_args(argv)

    workspace = None
    if args.workspace:
        from .paths import find_workspace

        workspace = find_workspace(Path(args.workspace))
    runtime = QazRuntime(workspace=workspace, state_dir=args.state_dir, rpg_seed=args.seed)
    server = make_server(runtime, args.host, args.port)
    host, port = server.server_address[:2]
    print(f"QAZ Store {runtime.version} — http://{host}:{port}/", flush=True)
    print(f"workspace: {runtime.workspace.root}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nQAZ Store stopped.", flush=True)
    finally:
        server.server_close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
