#!/usr/bin/env python3
"""SH-051: fail when a second PTY authority appears outside stitchreaperos/.

    python3 scripts/check_terminal_ownership.py
    python3 scripts/check_terminal_ownership.py --root path/to/tree

Python is checked with the AST, so an import or call is reported but a comment
or docstring is not. Native, GDScript, shell and JavaScript sources are checked
for the named POSIX/Node allocation primitives. Frozen snapshots, downloaded
corpora and build output are skipped as evidence.
"""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from stitchreaperos.dev.terminal_ownership import main  # noqa: E402


if __name__ == "__main__":
    sys.exit(main())
