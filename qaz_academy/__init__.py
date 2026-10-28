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
from .lesson_resources import (
    LESSON_RESOURCES_PATH,
    LessonResource,
    LessonResourceError,
    LessonResources,
    load_lesson_resources,
)
from .retrieval import (
    Chunk,
    Result,
    Retriever,
    format_results,
    load_corpus,
    search,
)
from .syllabus import (
    SYLLABUS_PATH,
    Syllabus,
    SyllabusError,
    SyllabusLesson,
    SyllabusUnit,
    build_syllabus,
    format_syllabus,
    load_syllabus,
    resolve_target,
    write_syllabus,
)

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
    "LESSON_RESOURCES_PATH",
    "LessonResource",
    "LessonResourceError",
    "LessonResources",
    "load_lesson_resources",
    "Chunk",
    "Result",
    "Retriever",
    "format_results",
    "load_corpus",
    "search",
    "SYLLABUS_PATH",
    "Syllabus",
    "SyllabusError",
    "SyllabusLesson",
    "SyllabusUnit",
    "build_syllabus",
    "format_syllabus",
    "load_syllabus",
    "resolve_target",
    "write_syllabus",
]

__version__ = "5.3.0"
