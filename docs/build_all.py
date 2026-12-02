"""Generate every volume until the set stops changing, then verify it.

The two generators count each other's output: V04.01 measures ``docs/`` in bytes
and V100.01 counts every document's lines, so one pass of each is always one pass
behind, whichever order they run in. This drives the pair to the fixed point the
set actually has, and stops rather than spinning if it does not reach one.

    python docs/build_all.py                     # regenerate until stable
    python docs/build_all.py --check             # local working-tree verification
    python docs/build_all.py --check --strict    # clean-index verification

The census enumerates the Git index while bytes come from disk. Strict mode
refuses any unstaged tracked change; local mode renders those bytes, names the
uncommitted inputs and still fails on stale generated parts. CI environments
select strict automatically. `make docs-check-strict` is the release-gate form.
"""

from __future__ import annotations

import argparse
import contextlib
import io
import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import build_appendices  # noqa: E402 — sibling scripts, not a package
import build_volumes  # noqa: E402

#: A pair that has not agreed with the tree by now is not going to.
PASSES = 4


def _call(module, argv: list[str], *, quiet: bool = True) -> int:
    if not quiet:
        return module.main(argv)
    with contextlib.redirect_stdout(io.StringIO()):
        return module.main(argv)


def _current() -> bool:
    """Whether both generators agree with the files on disk. Writes nothing."""
    return _call(build_volumes, ["--check"]) == 0 and _call(build_appendices, ["--check"]) == 0


def _ci() -> bool:
    """Whether this is an automated run that must not render a dirty index."""
    return any(
        os.environ.get(name)
        for name in (
            "CI",
            "CONTINUOUS_INTEGRATION",
            "GITHUB_ACTIONS",
            "GITLAB_CI",
            "BUILDKITE",
            "JENKINS_URL",
        )
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Regenerate or verify the documentation set.")
    parser.add_argument("--check", action="store_true", help="write nothing; verify the generated parts")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument(
        "--strict",
        action="store_true",
        help="refuse any tracked input that differs from the Git index (default in CI)",
    )
    modes.add_argument(
        "--working-tree",
        action="store_true",
        help="render the working tree and report uncommitted inputs (default locally)",
    )
    args = parser.parse_args(argv)
    strict = args.strict or (not args.working_tree and _ci())

    if args.check:
        if not build_volumes.report_unstaged(strict=strict):
            return 1
        if _current():
            print("every part current; nothing written")
            return 0
        _call(build_volumes, ["--check"], quiet=False)
        _call(build_appendices, ["--check"], quiet=False)
        return 1

    for attempt in range(1, PASSES + 1):
        _call(build_volumes, [])
        _call(build_appendices, [])
        if _current():
            passes = "pass" if attempt == 1 else "passes"
            print(f"the set is current after {attempt} {passes}")
            return 0

    print(f"the set did not settle after {PASSES} passes")
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
