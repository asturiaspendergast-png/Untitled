"""Command-line access to QAZ lesson retrieval.

The retriever itself lives in :mod:`qaz_academy.retrieval`; this file is only the
argument parser and the printer, so the same code the CLI uses is the code the
tests and the evaluator exercise.

Usage::

    python3 scripts/qaz_retrieval.py "why does borrowing work when subtracting"
    python3 scripts/qaz_retrieval.py "off by one" --track programming --top 8
    python3 scripts/qaz_retrieval.py "food chain" --json --explain
"""

from __future__ import annotations

from pathlib import Path
import argparse
import json
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from qaz_academy.retrieval import (  # noqa: E402
    DEFAULT_CORPUS,
    Retriever,
    format_results,
    load_corpus,
)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Search QAZ lesson sections and print citable passages."
    )
    parser.add_argument("query", nargs="+", help="the question or phrase to look for")
    parser.add_argument("--top", type=int, default=5, help="results to show (default 5)")
    parser.add_argument("--track", help="restrict to one track (mathematics, programming, ...)")
    parser.add_argument("--level", help="restrict to one level (L0..L5)")
    parser.add_argument("--corpus", default=str(DEFAULT_CORPUS), help="lesson root")
    parser.add_argument("--snippet", type=int, default=320, help="passage characters to print")
    parser.add_argument("--json", action="store_true", help="machine-readable output")
    parser.add_argument("--explain", action="store_true", help="show which terms scored")
    args = parser.parse_args(argv)

    try:
        retriever = Retriever(load_corpus(args.corpus))
    except (FileNotFoundError, ValueError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2

    query = " ".join(args.query)
    results = retriever.search(query, top=args.top, track=args.track, level=args.level)

    if args.json:
        print(
            json.dumps(
                {
                    "query": query,
                    "sections_indexed": len(retriever),
                    "results": [r.as_dict(args.snippet) for r in results],
                },
                indent=2,
                ensure_ascii=False,
            )
        )
        return 0

    print(f'query: "{query}"  ({len(retriever)} sections indexed)\n')
    print(format_results(results, args.snippet), end="")
    if args.explain and results:
        print("\nterm contributions (top result):")
        for term, value in sorted(results[0].matched.items(), key=lambda kv: -kv[1]):
            print(f"  {term:<20} {value:6.3f}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
