#!/usr/bin/env python3
"""Prove the preview host can only bind loopback (OS-T-012).

The check imports the staged ``desktop/host.py``, requires ``make_server`` to
refuse ``0.0.0.0`` and accept ``127.0.0.1``, requires the CLI to reject a public
bind with exit 2, and requires the packaged launcher and user unit to pin
``127.0.0.1``.

    make loopback-only
    python3 scripts/loopback_only.py --stage <includes.chroot>

Exit 0 only when binding behaviour holds. It does not scan the machine for other
listeners or open a desktop session.
"""

from __future__ import annotations

import argparse
import importlib.util
import ipaddress
import subprocess
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
STAGE = LINUX / "build" / "gnome" / "config" / "includes.chroot"
PINNED = (
    "usr/local/bin/stitchreaperos-open",
    "usr/lib/systemd/user/stitchreaperos-host.service",
)


def load_host(path: Path):
    spec = importlib.util.spec_from_file_location("stitchreaperos_loopback_host", path)
    if spec is None or spec.loader is None:
        raise ImportError(f"cannot load {path}")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check preview loopback binding.")
    parser.add_argument(
        "--stage",
        type=Path,
        default=STAGE,
        help="staged includes.chroot directory",
    )
    args = parser.parse_args(argv)

    stage = args.stage.resolve()
    payload = stage / "opt" / "stitchreaperos"
    host_path = payload / "desktop" / "host.py"
    errors: list[str] = []

    if not host_path.is_file():
        errors.append(f"missing staged host: {host_path}")
    else:
        source = host_path.read_text(encoding="utf-8")
        if 'default="127.0.0.1"' not in source:
            errors.append("CLI default bind is not 127.0.0.1")
        try:
            host = load_host(host_path)
        except (ImportError, OSError) as error:
            errors.append(f"cannot import staged host: {error}")
        else:
            try:
                server = host.make_server("0.0.0.0", 0)
            except ValueError:
                pass
            except OSError as error:
                errors.append(f"public bind raised OSError instead of refusing: {error}")
            else:
                errors.append("make_server accepted 0.0.0.0")
                server.server_close()

            try:
                server = host.make_server("127.0.0.1", 0)
            except (OSError, ValueError) as error:
                errors.append(f"make_server refused 127.0.0.1: {error}")
            else:
                address = str(server.server_address[0])
                if not ipaddress.ip_address(address).is_loopback:
                    errors.append(f"bound a non-loopback address: {address}")
                server.server_close()

        try:
            refused = subprocess.run(
                [sys.executable, str(host_path), "--host", "0.0.0.0", "--port", "0"],
                capture_output=True,
                text=True,
                timeout=10,
            )
        except subprocess.TimeoutExpired:
            errors.append("CLI did not refuse 0.0.0.0 (server stayed running)")
        else:
            output = refused.stdout + refused.stderr
            if refused.returncode != 2:
                errors.append(
                    f"CLI 0.0.0.0 exited {refused.returncode}, expected 2"
                )
            if "non-loopback" not in output:
                errors.append("CLI did not explain the non-loopback refusal")

    for relative in PINNED:
        path = stage / relative
        try:
            text = path.read_text(encoding="utf-8")
        except OSError as error:
            errors.append(f"{relative}: {error}")
            continue
        if "--host 127.0.0.1" not in text:
            errors.append(f"{relative}: does not pin --host 127.0.0.1")

    if errors:
        for error in errors:
            print(f"loopback-only: {error}", file=sys.stderr)
        print(f"loopback-only: {len(errors)} error(s)", file=sys.stderr)
        return 1
    print(
        "loopback-only: ok (default 127.0.0.1; public bind refused; "
        f"{len(PINNED)} packaged entry points pinned)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
