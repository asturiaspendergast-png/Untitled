"""Find the QAZ source packages and the writable app state directory.

The restructured app imports the real packages in place. It never copies them.
Two layouts are supported:

* the live workspace: ``qaz_academy/``, ``vera_bishop/``, ``math_engine/`` and
  ``split_repos/qaz-persona/`` at the repository root;
* a snapshot repository such as QAZ-GEMSTONE:
  ``updated-2026-12-16/{QAZ-Academy,Vera-Bishop,QAZ-Persona}``.
"""
from __future__ import annotations

import os
import sys
from dataclasses import dataclass
from pathlib import Path

APP_VERSION_FALLBACK = "1.00"
PACKAGE_DIR = Path(__file__).resolve().parent
APP_DIR = PACKAGE_DIR.parent


@dataclass(frozen=True)
class Workspace:
    """Resolved locations of the source packages."""

    root: Path
    academy_root: Path
    math_engine: Path
    persona_root: Path
    vera_root: Path
    book_root: Path | None = None


def _first_dir(*candidates: Path) -> Path | None:
    for candidate in candidates:
        if candidate.is_dir():
            return candidate.resolve()
    return None


def _looks_like_academy(path: Path) -> bool:
    return (path / "qaz_academy" / "__init__.py").is_file()


def _looks_like_persona(path: Path) -> bool:
    return (path / "qaz_persona" / "__init__.py").is_file()


def _looks_like_vera(path: Path) -> bool:
    return (path / "vera_bishop" / "__init__.py").is_file()


def _layout_at(root: Path) -> Workspace | None:
    """Return a workspace for either the live tree or a snapshot repository."""
    if _looks_like_academy(root) and _looks_like_vera(root):
        persona_root = _first_dir(root / "split_repos" / "qaz-persona")
        math_engine = _first_dir(root / "math_engine")
        if persona_root and _looks_like_persona(persona_root) and math_engine:
            return Workspace(
                root=root,
                academy_root=root,
                math_engine=math_engine,
                persona_root=persona_root,
                vera_root=root,
                book_root=_first_dir(persona_root / "juniper_breeze"),
            )

    for snapshot in (root / "updated-2026-12-16", root):
        qa = _first_dir(snapshot / "QAZ-Academy")
        vb = _first_dir(snapshot / "Vera-Bishop")
        qp = _first_dir(snapshot / "QAZ-Persona")
        if not (qa and vb and qp):
            continue
        if not (_looks_like_academy(qa) and _looks_like_vera(vb) and _looks_like_persona(qp)):
            continue
        math_engine = _first_dir(qa / "math_engine")
        if math_engine:
            return Workspace(
                root=snapshot,
                academy_root=qa,
                math_engine=math_engine,
                persona_root=qp,
                vera_root=vb,
                book_root=_first_dir(qp / "juniper_breeze"),
            )
    return None


def find_workspace(start: Path | None = None) -> Workspace:
    """Find the workspace from an explicit root, the environment, or the tree."""
    candidates: list[Path] = []
    env_root = os.environ.get("QAZ_APP_ROOT")
    if env_root:
        candidates.append(Path(env_root).expanduser())
    base = (start or APP_DIR).resolve()
    candidates.extend([base, *base.parents])
    for candidate in candidates:
        layout = _layout_at(candidate)
        if layout is not None:
            return layout
    raise FileNotFoundError(
        "Cannot find the QAZ source packages (qaz_academy, vera_bishop, qaz_persona). "
        "Run from the workspace or set QAZ_APP_ROOT."
    )


def expose_sources(workspace: Workspace) -> None:
    """Put the real packages first on sys.path so the apps import them in place."""
    for path in (workspace.academy_root, workspace.vera_root, workspace.persona_root, workspace.root):
        text = str(path)
        if text in sys.path:
            sys.path.remove(text)
        sys.path.insert(0, text)


def default_state_dir() -> Path:
    env = os.environ.get("QAZ_STORE_HOME")
    if env:
        return Path(env).expanduser()
    return Path.home() / ".qaz_store"


def app_version() -> str:
    version_file = APP_DIR / "VERSION"
    try:
        text = version_file.read_text(encoding="utf-8").strip()
    except OSError:
        return APP_VERSION_FALLBACK
    return text.splitlines()[0].strip() if text else APP_VERSION_FALLBACK


def source_version(base: Path) -> str | None:
    for candidate in (base / "VERSION", base / "vera_bishop" / "VERSION"):
        try:
            text = candidate.read_text(encoding="utf-8").strip()
        except OSError:
            continue
        if text:
            return text.splitlines()[0].strip()
    return None
