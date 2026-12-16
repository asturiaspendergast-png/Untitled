"""QAZ Terminal — a QAZ launch profile over the real StitchRIP terminal.

This app does not own a PTY and does not implement a second shell.
``stitchreaperos.terminal`` remains the only production PTY owner. The profile
only sets a separate QAZ config home and then replaces this process with the
real terminal.

    python3 -m apps.qaz_terminal
    python3 -m apps.qaz_terminal --print
    python3 -m apps.qaz_terminal --headless --send ver --timeout 8
"""
from __future__ import annotations

import argparse
import os
import shlex
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def default_home() -> Path:
    return Path.home() / ".qaz" / "terminal"


def command(extra: list[str] | None = None) -> list[str]:
    return [sys.executable, "-m", "stitchreaperos.terminal", *(extra or [])]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Start the QAZ profile of the StitchRIP terminal.")
    parser.add_argument("--print", dest="print_command", action="store_true",
                        help="print the command instead of starting the terminal")
    parser.add_argument("--home", default=None,
                        help="QAZ terminal config home (default: ~/.qaz/terminal)")
    args, extra = parser.parse_known_args(argv)

    cmd = command(extra)
    if args.print_command:
        print(shlex.join(cmd))
        return 0

    home = Path(args.home).expanduser() if args.home else default_home()
    os.environ.setdefault("STITCHRIP_HOME", str(home))
    if not ROOT.is_dir():
        print("qaz-terminal: project root is missing", file=sys.stderr)
        return 2
    os.execv(sys.executable, cmd)
    return 2  # execv only returns on failure


if __name__ == "__main__":
    raise SystemExit(main())
