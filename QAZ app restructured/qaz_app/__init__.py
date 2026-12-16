"""QAZ Store — the restructured QAZ app suite (version 1.00).

One store, one unified window shell, and one terminal. The apps inside are
wired to the real workspace packages: ``qaz_academy``, ``math_engine``,
``split_repos/qaz-persona`` (QAZ AI), and ``vera_bishop`` (Vera Bishop AI).
"""
from __future__ import annotations

from .paths import app_version

__version__ = app_version()
__all__ = ["__version__"]
