"""List, show, check and run the individual apps.

    python3 -m apps
    python3 -m apps list qaz
    python3 -m apps show qaz-book
    python3 -m apps check
    python3 -m apps run qaz-calculator "2 + 2"
"""
from __future__ import annotations

import argparse
import subprocess
import sys

from . import catalog


def _list(suite_id: str | None) -> int:
    rows = catalog.apps()
    if suite_id:
        rows = [row for row in rows if row["suite"] == suite_id]
        if not rows:
            print(f"apps: unknown suite {suite_id}", file=sys.stderr)
            return 2
    current = ""
    for row in rows:
        if row["suite"] != current:
            current = row["suite"]
            print(f"\n{row['suite_name']}")
        launch = "launchable" if row["launch"] else "no window"
        print(f"  {row['id']:<18} {row['role']:<12} {launch:<10} {row['summary']}")
    return 0


def _show(app_id: str) -> int:
    try:
        row = catalog.find(app_id)
    except catalog.CatalogError as error:
        print(f"apps: {error}", file=sys.stderr)
        return 2
    for key in ("id", "name", "suite_name", "role", "tier", "version", "canonical_path", "summary"):
        print(f"{key:<15} {row[key]}")
    if row["launch"]:
        print(f"{'launch':<15} {' '.join(catalog.command_for(app_id))}")
    else:
        print(f"{'launch':<15} not launchable — {row['launch_note']}")
    return 0


def _run(app_id: str, extra: list[str]) -> int:
    try:
        cmd = catalog.command_for(app_id)
    except catalog.CatalogError as error:
        print(f"apps: {error}", file=sys.stderr)
        return 2
    return subprocess.call([*cmd, *extra])


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="StitchReaperOS individual app suites.")
    sub = parser.add_subparsers(dest="command")

    list_cmd = sub.add_parser("list", help="list apps")
    list_cmd.add_argument("suite", nargs="?")

    show_cmd = sub.add_parser("show", help="show one app")
    show_cmd.add_argument("app")

    run_cmd = sub.add_parser("run", help="run one launchable app")
    run_cmd.add_argument("app")
    run_cmd.add_argument("args", nargs=argparse.REMAINDER)

    sub.add_parser("check", help="validate the suite catalog")

    args = parser.parse_args(argv)
    if args.command is None:
        return catalog.main([])
    if args.command == "list":
        return _list(args.suite)
    if args.command == "show":
        return _show(args.app)
    if args.command == "run":
        return _run(args.app, args.args)
    if args.command == "check":
        return catalog.main(["--check"])
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
