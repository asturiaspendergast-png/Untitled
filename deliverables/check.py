"""Check this folder against its record — see ``scripts/check_provenance.py``.

The rule that the boot frames and screenshots stay in the snapshot was code here;
it is now ``"absent": ["stitchreaperos"]`` in ``PROVENANCE.json``, which is the
same check with the decision written down where the next person will read it.
"""
from __future__ import annotations

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))

from check_provenance import main  # noqa: E402  (path inserted above on purpose)

if __name__ == "__main__":
    sys.exit(main([str(Path(__file__).resolve().parent)]))
