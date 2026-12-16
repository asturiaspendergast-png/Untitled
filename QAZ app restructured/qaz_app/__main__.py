"""Run QAZ Store: web host (default) or one terminal command."""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
if str(HERE.parent) not in sys.path:
    sys.path.insert(0, str(HERE.parent))

from qaz_app.runtime import QazRuntime  # noqa: E402
from qaz_app.server import main as serve_main  # noqa: E402


def terminal_main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Run QAZ Store terminal commands.")
    parser.add_argument("--state-dir", default=None)
    parser.add_argument("--seed", type=int, default=None)
    parser.add_argument("commands", nargs="*", help="commands; omit for a REPL")
    args = parser.parse_args(argv)
    runtime = QazRuntime(state_dir=args.state_dir, rpg_seed=args.seed)
    if args.commands:
        result = runtime.terminal.run(" ".join(args.commands))
        print(result.get("output", ""))
        return 0 if result.get("ok") else 1
    print(f"QAZ Store {runtime.version} terminal — type help or quit")
    while True:
        try:
            line = input("qaz> ")
        except (EOFError, KeyboardInterrupt):
            print()
            return 0
        if line.strip().casefold() in ("quit", "exit"):
            return 0
        result = runtime.terminal.run(line)
        if result.get("output"):
            print(result["output"])
        print()


def main(argv: list[str] | None = None) -> int:
    args = list(sys.argv[1:] if argv is None else argv)
    if args and args[0] == "serve":
        return serve_main(args[1:])
    if args and args[0] == "terminal":
        return terminal_main(args[1:])
    return serve_main(args)


if __name__ == "__main__":
    raise SystemExit(main())
