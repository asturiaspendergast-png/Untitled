"""Check this folder against its record — see ``scripts/check_provenance.py``.

Kept as a two-line entry point so the command in ``README.md`` still works.
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))

from check_provenance import main  # noqa: E402  (path inserted above on purpose)

if __name__ == "__main__":
    sys.exit(main([str(Path(__file__).resolve().parent)]))
