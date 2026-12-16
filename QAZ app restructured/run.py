#!/usr/bin/env python3
"""Entry point for the restructured QAZ app.

    python3 "QAZ app restructured/run.py"                  # start the local host
    python3 "QAZ app restructured/run.py" --port 3000      # pick a port
    python3 "QAZ app restructured/run.py" terminal "help"  # one terminal command
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
if str(HERE) not in sys.path:
    sys.path.insert(0, str(HERE))

from qaz_app.__main__ import main  # noqa: E402

if __name__ == "__main__":
    raise SystemExit(main())
