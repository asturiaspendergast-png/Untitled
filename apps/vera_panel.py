"""Vera Panel — start the session with the opt-in Vera panel.

The panel itself lives in ``stitchreaperos/session/vera_panel.py`` and reads the
real Vera codex through the existing bridge. This app only starts the session
service with ``--vera`` and no Godot client.

    python3 -m apps.vera_panel
    python3 -m apps.vera_panel --print
    python3 -m apps.vera_panel --home /tmp/vera-home
"""
from __future__ import annotations

import argparse
import os
import shlex
import sys


def command(extra: list[str] | None = None) -> list[str]:
    return [sys.executable, "-m", "stitchreaperos.session", "--vera", "--no-godot", *(extra or [])]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Start the session with the opt-in Vera panel.")
    parser.add_argument("--print", dest="print_command", action="store_true",
                        help="print the command instead of starting the session")
    args, extra = parser.parse_known_args(argv)
    cmd = command(extra)
    if args.print_command:
        print(shlex.join(cmd))
        return 0
    os.execv(sys.executable, cmd)
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
