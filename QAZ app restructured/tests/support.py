"""Shared helpers for the QAZ app restructured test suite."""
from __future__ import annotations

import shutil
import sys
import tempfile
import unittest
from pathlib import Path

APP_ROOT = Path(__file__).resolve().parent.parent
if str(APP_ROOT) not in sys.path:
    sys.path.insert(0, str(APP_ROOT))

from qaz_app.paths import find_workspace  # noqa: E402
from qaz_app.runtime import QazRuntime  # noqa: E402


class RuntimeCase(unittest.TestCase):
    """Test case with a temporary state directory and a real runtime."""

    seed: int | None = None

    def setUp(self) -> None:
        self._tmp = tempfile.mkdtemp(prefix="qaz-store-test-")
        self.state_dir = Path(self._tmp)
        self.workspace = find_workspace(APP_ROOT)
        self.runtime = QazRuntime(workspace=self.workspace, state_dir=self.state_dir, rpg_seed=self.seed)

    def tearDown(self) -> None:
        shutil.rmtree(self._tmp, ignore_errors=True)
