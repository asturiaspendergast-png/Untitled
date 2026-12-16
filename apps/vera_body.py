"""Vera Body — run the rig contract check as its own app.

The body lives in ``vera_bishop``. This app runs the existing verifier; it does
not load a second body and does not claim a visual review.

    python3 -m apps.vera_body
    python3 -m apps.vera_body --print
"""
from __future__ import annotations

import argparse
import os
import shlex
import sys


def command(extra: list[str] | None = None) -> list[str]:
    return [sys.executable, "-m", "vera_bishop.tools.verify_godot_rig", *(extra or [])]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Check Vera's rig contract.")
    parser.add_argument("--print", dest="print_command", action="store_true",
                        help="print the command instead of running the check")
    args, extra = parser.parse_known_args(argv)
    cmd = command(extra)
    if args.print_command:
        print(shlex.join(cmd))
        return 0
    os.execv(sys.executable, cmd)
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
