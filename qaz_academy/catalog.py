"""Load and query the shipped QAZ Academy v5 catalog."""

from __future__ import annotations

from pathlib import Path
import json
from typing import Any

from .model import Academy, CurriculumError, Issue, load_academy

PACKAGE_ROOT = Path(__file__).resolve().parent
DATA_ROOT = PACKAGE_ROOT / "data"
CATALOG_PATH = DATA_ROOT / "academy.json"


def load_catalog(path: Path | str | None = None) -> Academy:
    """Load the bundled catalog, or a catalog at *path*.

    Raises CurriculumError when the data cannot be parsed or fails validation.
    """
    catalog_path = Path(path) if path else CATALOG_PATH
    try:
        raw = json.loads(catalog_path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise CurriculumError(f"catalog not found: {catalog_path}") from exc
    except json.JSONDecodeError as exc:
        raise CurriculumError(f"catalog is not valid JSON ({catalog_path}): {exc}") from exc
    if not isinstance(raw, dict):
        raise CurriculumError(f"catalog root must be an object: {catalog_path}")
    return load_academy(raw)


def load_raw(path: Path | str | None = None) -> dict[str, Any]:
    catalog_path = Path(path) if path else CATALOG_PATH
    return json.loads(catalog_path.read_text(encoding="utf-8"))


def issues(academy: Academy) -> list[Issue]:
    return academy.validate()


def format_stats(academy: Academy) -> str:
    stats = academy.stats()
    lines = [
        f"QAZ Academy {academy.version}  ({academy.released})",
        f"{stats['tracks']} tracks · {stats['modules']} modules · {stats['lessons']} lessons · "
        f"{stats['hours']} learner hours",
        f"{stats['deep_lessons']} full QAZ-standard lesson packs · {stats['sources']} sources · "
        f"{stats['language_art_cards']} language-art cards",
        "",
    ]
    width = max(len(track["title"]) for track in stats["by_track"].values())
    for track in stats["by_track"].values():
        lines.append(
            f"{track['title']:<{width}}  {track['modules']:>3} modules  "
            f"{track['lessons']:>3} lessons  {track['minutes'] / 60:>6.1f} h  "
            f"{track['deep_lessons']:>2} deep"
        )
    return "\n".join(lines)
