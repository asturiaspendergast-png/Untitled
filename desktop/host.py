#!/usr/bin/env python3
"""Serve the StitchReaperOS reference desktop from this checkout.

Standard library only. Three read-only directories are exposed — ``desktop/``,
``art/stitchreaperos/`` and ``math_engine/`` — plus the QAZ page at
``/qaz-academy`` and the read-only JSON endpoints ``/api/state`` and ``/api/gem``.
There is no command execution, no upload and no write path.
"""

from __future__ import annotations

import argparse
import ipaddress
import json
import mimetypes
import platform
import shutil
import sys
import urllib.parse
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DESKTOP = ROOT / "desktop"
ART = ROOT / "art" / "stitchreaperos"
MATH_ENGINE = ROOT / "math_engine"
ALLOWED_ROOTS = (DESKTOP.resolve(), ART.resolve(), MATH_ENGINE.resolve())
CONFIG = DESKTOP / "desktop.json"
CATALOG = ROOT / "qaz_academy" / "data" / "academy.json"
QAZ_SITE = ROOT / "qaz_academy" / "site" / "index.html"
WORKBOOK_CATALOG = MATH_ENGINE / "src" / "workbook_catalog.json"
MATH_BRIDGE = MATH_ENGINE / "src" / "qaz_math_bridge.json"
DETAIL_GLB = ROOT / "build" / "detail49" / "vera_sorceress_detail49.glb"
VERSIONS = {
    "vera_bishop": ROOT / "vera_bishop" / "VERSION",
    "qaz_academy": ROOT / "qaz_academy" / "VERSION",
}
TOOLS = ("dpkg-deb", "java", "kotlinc", "godot", "debootstrap", "mksquashfs", "xorriso")

# Fixed parts of the rig contract. The 39-bone runtime and the 49-bone detail
# asset are defined in docs/VERA_DETAIL_49.md, not inferred from the mesh.
RUNTIME_BONES = 39
DETAIL_BONES = 49


def _text(path: Path) -> str | None:
    try:
        return path.read_text(encoding="utf-8").strip()
    except OSError:
        return None


def _config() -> dict:
    try:
        return json.loads(CONFIG.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return {}


def academy_summary() -> dict:
    summary = {
        "title": "QAZ Academy",
        "version": None,
        "available": False,
        "tracks": 0,
        "modules": 0,
        "lessons": 0,
        "track_list": [],
    }
    try:
        data = json.loads(CATALOG.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return summary

    rows = []
    modules = 0
    lessons = 0
    for track in data.get("tracks") or []:
        track_modules = track.get("modules") or []
        track_lessons = 0
        for module in track_modules:
            track_lessons += len(module.get("lessons") or module.get("lesson_ids") or [])
        modules += len(track_modules)
        lessons += track_lessons
        rows.append(
            {
                "id": track.get("id", ""),
                "title": track.get("title", ""),
                "status": track.get("status", ""),
                "modules": len(track_modules),
                "lessons": track_lessons,
            }
        )

    summary.update(
        version=data.get("version"),
        available=True,
        tracks=len(data.get("tracks") or []),
        modules=modules,
        lessons=lessons,
        track_list=rows,
    )
    return summary


def gem_summary() -> dict:
    """Read the QAZ mathematics catalogue and the workbook engine manifest.

    The Gem page needs the lesson count and the 33 workbook subject names, but
    it must not receive the very large lesson bodies.  This endpoint is therefore
    a small, explicit projection rather than a static file server for the whole
    academy.
    """
    summary = {
        "math": {
            "levels": 0,
            "modules": 0,
            "lessons": 0,
            "hours": 0.0,
            "authored": 0,
            "reviewed": 0,
            "workbook_subjects": 0,
            "bridge_lessons": 0,
        },
        "subjects": [],
        "engine_page": "/math_engine/Mathematics_Workbook_Generator_v3.html",
        "bridge_version": None,
        "catalog_version": None,
    }

    try:
        academy = json.loads(CATALOG.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return summary

    math_track = next(
        (track for track in academy.get("tracks") or [] if track.get("id") == "mathematics"),
        {},
    )
    modules = math_track.get("modules") or []
    lessons: list[dict] = []
    for module in modules:
        lessons.extend(module.get("lessons") or [])

    minutes = 0
    authored = 0
    reviewed = 0
    for lesson in lessons:
        try:
            minutes += int(lesson.get("minutes") or 0)
        except (TypeError, ValueError):
            pass
        status = str(lesson.get("status") or "")
        if status == "authored":
            authored += 1
        if "review" in status.lower():
            reviewed += 1

    levels = academy.get("levels") or []
    if isinstance(levels, (list, dict)):
        level_count = len(levels)
    else:
        level_count = 0

    summary["math"].update(
        levels=level_count,
        modules=len(modules),
        lessons=len(lessons),
        hours=round(minutes / 60, 1) if minutes else 0.0,
        authored=authored,
        reviewed=reviewed,
    )
    summary["catalog_version"] = academy.get("version")

    try:
        workbook = json.loads(WORKBOOK_CATALOG.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        workbook = {}

    try:
        bridge = json.loads(MATH_BRIDGE.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        bridge = {}

    by_subject: dict[str, dict] = {}
    for mapping in bridge.get("mappings") or []:
        lesson_id = mapping.get("lesson", "")
        level = mapping.get("level", "")
        for subject in mapping.get("workbook_subjects") or []:
            row = by_subject.setdefault(subject, {"lessons": [], "levels": set()})
            row["lessons"].append(lesson_id)
            if level:
                row["levels"].add(level)

    subjects = []
    for subject in workbook.get("subjects") or []:
        name = subject.get("name", "")
        row = by_subject.get(name, {"lessons": [], "levels": set()})
        templates = subject.get("templates") or {}
        subjects.append(
            {
                "name": name,
                "guide": bool(subject.get("guide")),
                "tips": bool(subject.get("tips")),
                "templates": templates,
                "total_templates": sum(
                    int(value or 0) for value in templates.values()
                ),
                "lessons": len(set(row["lessons"])),
                "levels": sorted(row["levels"]),
            }
        )

    summary["subjects"] = subjects
    summary["math"].update(
        workbook_subjects=len(subjects),
        bridge_lessons=len(bridge.get("mappings") or []),
    )
    summary["bridge_version"] = bridge.get("version")
    return summary


def state() -> dict:
    config = _config()
    detail = DETAIL_GLB.is_file()
    return {
        "app": {
            "name": config.get("title", "StitchReaperOS"),
            "desktop_version": config.get("version", "0.0.0"),
            "mode": config.get("mode", "reference"),
        },
        "host": {
            "python": platform.python_version(),
            "platform": platform.platform(),
            "machine": platform.machine(),
        },
        "packages": {name: _text(path) for name, path in VERSIONS.items()},
        "catalog": academy_summary(),
        "vera": {
            "runtime_bones": RUNTIME_BONES,
            "detail_bones": DETAIL_BONES,
            "detail_glb": detail,
            "detail_glb_bytes": DETAIL_GLB.stat().st_size if detail else 0,
            # Kept explicit: no engine has imported the detail asset here.
            "engine_import": False,
        },
        "tools": {name: bool(shutil.which(name)) for name in TOOLS},
    }


class DesktopHandler(BaseHTTPRequestHandler):
    server_version = "StitchReaperOSDesktop/0.1"
    protocol_version = "HTTP/1.1"

    def do_GET(self) -> None:  # noqa: N802 - stdlib naming
        self._respond(send_body=True)

    def do_HEAD(self) -> None:  # noqa: N802 - stdlib naming
        self._respond(send_body=False)

    def _respond(self, send_body: bool) -> None:
        path = urllib.parse.unquote(urllib.parse.urlsplit(self.path).path)

        if path in ("/", "/index.html"):
            return self._send_file(DESKTOP / "index.html", send_body)
        if path == "/api/state":
            body = json.dumps(state(), indent=2).encode("utf-8")
            return self._send(body, "application/json; charset=utf-8", send_body)
        if path == "/api/gem":
            body = json.dumps(gem_summary(), indent=2).encode("utf-8")
            return self._send(body, "application/json; charset=utf-8", send_body)
        if path == "/qaz-academy":
            return self._send_file(QAZ_SITE, send_body)
        if path == "/favicon.ico":
            return self._send(b"", "image/x-icon", send_body, HTTPStatus.NO_CONTENT)

        target = (ROOT / path.lstrip("/")).resolve()
        if not any(target.is_relative_to(root) for root in ALLOWED_ROOTS):
            return self._not_found(send_body)
        if target.is_dir():
            target = target / "index.html"
        if not target.is_file():
            return self._not_found(send_body)
        return self._send_file(target, send_body)

    def _send_file(self, path: Path, send_body: bool) -> None:
        try:
            body = path.read_bytes()
        except OSError:
            return self._not_found(send_body)
        content_type = mimetypes.guess_type(str(path))[0] or "application/octet-stream"
        if content_type.startswith("text/") or content_type in ("application/javascript", "application/json"):
            content_type += "; charset=utf-8"
        self._send(body, content_type, send_body)

    def _not_found(self, send_body: bool) -> None:
        self._send(b"not found\n", "text/plain; charset=utf-8", send_body, HTTPStatus.NOT_FOUND)

    def _send(
        self,
        body: bytes,
        content_type: str,
        send_body: bool,
        status: HTTPStatus = HTTPStatus.OK,
    ) -> None:
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("Pragma", "no-cache")
        self.send_header("Expires", "0")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.end_headers()
        if send_body and body:
            try:
                self.wfile.write(body)
            except (BrokenPipeError, ConnectionResetError):
                # The client closed the tab or stopped reading; not a server fault.
                pass

    def log_message(self, fmt: str, *args: object) -> None:
        sys.stderr.write(f"{self.address_string()} {fmt % args}\n")


def loopback_host(hostname: str) -> str:
    """Refuse any bind address that is not a numeric loopback address."""
    try:
        address = ipaddress.ip_address(hostname)
    except ValueError:
        raise ValueError(f"host must be a loopback address, not {hostname!r}") from None
    if not address.is_loopback:
        raise ValueError(f"refusing to bind non-loopback address {hostname!r}")
    return hostname


def make_server(hostname: str, port: int) -> ThreadingHTTPServer:
    loopback_host(hostname)
    server = ThreadingHTTPServer((hostname, port), DesktopHandler)
    server.daemon_threads = True
    return server


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Serve the StitchReaperOS reference desktop.")
    parser.add_argument(
        "--host",
        default="127.0.0.1",
        help="loopback bind address (default 127.0.0.1; others refused)",
    )
    parser.add_argument("--port", type=int, default=8788, help="port (default 8788)")
    parser.add_argument("--check", action="store_true", help="print the state payload and exit")
    args = parser.parse_args(argv)

    if args.check:
        print(json.dumps(state(), indent=2))
        return 0

    try:
        server = make_server(args.host, args.port)
    except ValueError as error:
        print(f"stitchreaperos desktop: {error}", file=sys.stderr)
        return 2
    hostname, port = server.server_address[:2]
    print(f"stitchreaperos desktop: http://{hostname}:{port}/", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
