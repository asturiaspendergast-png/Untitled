"""Generate every volume until the set stops changing, then verify it.

The two generators count each other's output: V04.01 measures ``docs/`` in bytes
and V100.01 counts every document's lines, so one pass of each is always one pass
behind, whichever order they run in. This drives the pair to the fixed point the
set actually has, and stops rather than spinning if it does not reach one.

    python docs/build_all.py           # regenerate until stable
    python docs/build_all.py --check   # write nothing; exit 1 on unstaged edits or drift

The check enumerates the Git index and reads tracked bytes from disk, so it
refuses a tree with unstaged changes: that is not the tree CI will check.
"""

from __future__ import annotations

import contextlib
import io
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


def main(argv: list[str] | None = None) -> int:
    args = list(sys.argv[1:] if argv is None else argv)

    if "--check" in args:
        if not build_volumes.report_unstaged():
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
