"""QAZ Academy — a complete, auditable curriculum for the QAZ mentor system."""

from .model import (
    Academy,
    CurriculumError,
    Issue,
    Lesson,
    Module,
    Track,
    LEVEL_IDS,
    LEVEL_NAMES,
    SCIENCE_STRANDS,
)
from .catalog import CATALOG_PATH, DATA_ROOT, PACKAGE_ROOT, load_catalog, load_raw

__all__ = [
    "Academy",
    "CurriculumError",
    "Issue",
    "Lesson",
    "Module",
    "Track",
    "LEVEL_IDS",
    "LEVEL_NAMES",
    "SCIENCE_STRANDS",
    "CATALOG_PATH",
    "DATA_ROOT",
    "PACKAGE_ROOT",
    "load_catalog",
    "load_raw",
]

__version__ = "5.2.0"
