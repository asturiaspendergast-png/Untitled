#!/usr/bin/env python3
"""Prove the staged preview host always serves fresh responses (OS-T-011).

Every response, including errors and HEAD, must carry ``Cache-Control: no-store``,
``Pragma: no-cache`` and ``Expires: 0`` so a rebuilt payload is never masked by a
client cache.

    make preview-cache
    python3 scripts/cache_headers.py --stage <includes.chroot>

Exit 0 only when every probed response carries all three headers. No browser is
opened and no non-loopback interface is used.
"""

from __future__ import annotations

import argparse
import socket
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
STAGE = LINUX / "build" / "gnome" / "config" / "includes.chroot"
REQUIRED = (
    ("Cache-Control", "no-store"),
    ("Pragma", "no-cache"),
    ("Expires", "0"),
)
PROBES = (
    ("GET", "/", 200),
    ("GET", "/api/state", 200),
    ("GET", "/qaz-academy", 200),
    ("GET", "/desktop/gem.html", 200),
    ("GET", "/favicon.ico", 204),
    ("GET", "/missing", 404),
    ("HEAD", "/", 200),
)


def free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
        sock.bind(("127.0.0.1", 0))
        return int(sock.getsockname()[1])


def wait_until_ready(base: str, process: subprocess.Popen[str]) -> str | None:
    deadline = time.monotonic() + 10
    while time.monotonic() < deadline:
        if process.poll() is not None:
            return (process.stderr.read() if process.stderr else "") or "server exited"
        try:
            with urllib.request.urlopen(f"{base}/api/state", timeout=1):
                return None
        except (OSError, urllib.error.URLError):
            time.sleep(0.1)
    return "timed out waiting for /api/state"


def probe(base: str, method: str, path: str) -> tuple[int, object]:
    request = urllib.request.Request(f"{base}{path}", method=method)
    try:
        with urllib.request.urlopen(request, timeout=5) as response:
            return response.status, response.headers
    except urllib.error.HTTPError as error:
        return error.code, error.headers


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check preview cache headers.")
    parser.add_argument(
        "--stage",
        type=Path,
        default=STAGE,
        help="staged includes.chroot directory",
    )
    args = parser.parse_args(argv)

    payload = (args.stage / "opt" / "stitchreaperos").resolve()
    host = payload / "desktop" / "host.py"
    if not host.is_file():
        print(f"cache headers: missing staged host: {host}", file=sys.stderr)
        return 1

    port = free_port()
    base = f"http://127.0.0.1:{port}"
    process = subprocess.Popen(
        [sys.executable, str(host), "--host", "127.0.0.1", "--port", str(port)],
        cwd=payload,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.PIPE,
        text=True,
    )
    errors: list[str] = []
    checked = 0
    try:
        failure = wait_until_ready(base, process)
        if failure:
            print(f"cache headers: {failure}", file=sys.stderr)
            return 1
        for method, path, expected in PROBES:
            status, headers = probe(base, method, path)
            if status != expected:
                errors.append(f"{method} {path}: status {status}, expected {expected}")
            for header, value in REQUIRED:
                actual = headers.get(header, "")
                if value == "0":
                    ok = actual.strip() == value
                else:
                    ok = value in actual
                if not ok:
                    errors.append(
                        f"{method} {path}: {header} is {actual!r}, expected {value!r}"
                    )
            checked += 1
    finally:
        process.terminate()
        try:
            process.wait(timeout=5)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()

    if errors:
        for error in errors:
            print(f"cache headers: {error}", file=sys.stderr)
        print(f"cache headers: {len(errors)} error(s)", file=sys.stderr)
        return 1
    print(
        f"cache headers: ok ({checked} responses: Cache-Control no-store, "
        "Pragma no-cache, Expires 0)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
