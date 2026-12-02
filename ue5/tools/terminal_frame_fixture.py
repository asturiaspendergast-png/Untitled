#!/usr/bin/env python3
"""Regenerate the terminal frame fixture from the real session encoder.

The fixture is one ``terminal.frame`` exactly as
``stitchreaperos.session.frames.encode_terminal_frame`` emits it: a 4x16 grid
with a plain row, a styled row, a blank row, and a cursor. It exercises all
three wire colour forms (unset, xterm index, RGB triple) and two flag sets.

The UE5 parser (Public/Session/SessionClient.cpp) reads this shape; the
terminal screen (Public/Terminal/TerminalScreen.h) applies it. This tool does
not need Unreal.

    python3 ue5/tools/terminal_frame_fixture.py --write
    python3 ue5/tools/terminal_frame_fixture.py --check
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from stitchreaperos.session.frames import encode_terminal_frame  # noqa: E402
from stitchreaperos.terminal.screen import Screen  # noqa: E402

FIXTURE = ROOT / "ue5" / "tests" / "fixtures" / "terminal_frame_v1.json"
WINDOW = "win-1"


def build_frame() -> dict[str, Any]:
    screen = Screen(4, 16)

    # Row 0: default style.
    screen.write("stitch> ready")

    # Row 1: bold + underline, RGB foreground and background.
    screen.move(1, 0)
    screen.pen.bold = True
    screen.pen.underline = True
    screen.pen.fg = (255, 140, 0)
    screen.pen.bg = (20, 20, 30)
    screen.write("warn")

    # Row 1 again: an xterm index and a different flag, so a second run exists.
    screen.pen.reset()
    screen.move(1, 10)
    screen.pen.fg = 196
    screen.pen.dim = True
    screen.write("red")

    # Row 2 stays blank: the encoder must send an empty run list.

    # Row 3: a palette index with no flags, and the final cursor position.
    screen.pen.reset()
    screen.move(3, 0)
    screen.pen.fg = 250
    screen.write("bye")

    frame, _snapshot = encode_terminal_frame(WINDOW, screen)
    return frame


def build() -> str:
    return json.dumps(build_frame(), indent=2, sort_keys=True) + "\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true")
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args(argv)

    expected = build()
    if args.write:
        FIXTURE.parent.mkdir(parents=True, exist_ok=True)
        FIXTURE.write_text(expected, encoding="utf-8")
        print(f"wrote {FIXTURE.relative_to(ROOT)}")
    if args.check:
        if not FIXTURE.is_file():
            print(f"FAIL missing {FIXTURE.relative_to(ROOT)}", file=sys.stderr)
            return 1
        if FIXTURE.read_text(encoding="utf-8") != expected:
            print(f"FAIL stale {FIXTURE.relative_to(ROOT)}", file=sys.stderr)
            return 1
        print("OK terminal fixture is current")
    if not args.write and not args.check:
        print(expected, end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
