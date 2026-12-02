#!/usr/bin/env python3
"""Validate the offline first-run welcome page (OS-T-007).

The page is static and local. This checks that it links the three app guides,
has a dismiss control, and contains no network reference. It does not open a
window or prove a click.

    make welcome-page
    python3 scripts/welcome.py --check
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
PAGE = LINUX / "overlay" / "usr" / "share" / "stitchreaperos" / "help" / "welcome.html"
LINKS = ("gem.html", "qaz-academy.html", "vera.html")
NETWORK = re.compile(r"(?:https?:)?//|www\.", re.IGNORECASE)


class WelcomeError(RuntimeError):
    """The welcome page is missing a required local target or gained a network reference."""


def check(path: Path = PAGE) -> list[str]:
    try:
        text = path.read_text(encoding="utf-8")
    except OSError as error:
        return [f"cannot read {path}: {error}"]

    errors = []
    for target in LINKS:
        if f'href="{target}"' not in text:
            errors.append(f"missing local guide link: {target}")
    if 'id="welcome-dismiss"' not in text:
        errors.append("missing welcome-dismiss control")
    if "window.close" not in text:
        errors.append("dismiss control must close the window")
    if NETWORK.search(text):
        errors.append("welcome page must not contain a network reference")
    if "<script src=" in text.lower():
        errors.append("welcome page must not load an external script")
    if "<link" in text.lower() and "http" in text.lower():
        errors.append("welcome page must not load a remote stylesheet")
    return errors


def report(path: Path = PAGE) -> dict:
    text = path.read_text(encoding="utf-8")
    return {
        "links": sum(1 for target in LINKS if f'href="{target}"' in text),
        "dismiss": 'id="welcome-dismiss"' in text and "window.close" in text,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Validate the offline welcome page.")
    parser.add_argument("--check", action="store_true", help="validate the page")
    args = parser.parse_args(argv)
    if not args.check:
        parser.error("give --check")
    errors = check()
    if errors:
        print(f"welcome page: FAIL ({len(errors)} problem(s))", file=sys.stderr)
        for error in errors:
            print(f"  - {error}", file=sys.stderr)
        return 1
    result = report()
    print(
        "welcome page: ok "
        f"({result['links']} app links; dismiss control; 0 network references)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
