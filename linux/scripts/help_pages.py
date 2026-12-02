#!/usr/bin/env python3
"""Generate the offline Help pages from the Linux app READMEs."""

from __future__ import annotations

import html
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
APPS = LINUX / "apps"


def app_docs() -> list[tuple[str, str, str]]:
    docs = []
    for readme in sorted(APPS.glob("*/README.md")):
        text = readme.read_text(encoding="utf-8").strip()
        title = next(
            (line[2:].strip() for line in text.splitlines() if line.startswith("# ")),
            readme.parent.name,
        )
        docs.append((readme.parent.name, title, text))
    return docs


def write_desktop_entries(destination: Path) -> list[Path]:
    """Write one menu entry per app page, in addition to the global Help entry."""
    destination.mkdir(parents=True, exist_ok=True)
    written = []
    for slug, title, _body in app_docs():
        path = destination / f"stitchreaperos-help-{slug}.desktop"
        path.write_text(
            "[Desktop Entry]\n"
            "Type=Application\n"
            "Version=1.0\n"
            f"Name=StitchReaperOS Help — {title}\n"
            f"Comment=Offline help for {title}\n"
            f"Exec=stitchreaperos-help {slug}.html\n"
            "Icon=help-browser\n"
            "Terminal=false\n"
            "Categories=System;Documentation;\n"
            f"X-StitchReaper-Id=help-{slug}\n",
            encoding="utf-8",
        )
        written.append(path)
    return written


def _page(title: str, body: str) -> str:
    return (
        "<!doctype html>\n"
        '<html lang="en"><head><meta charset="utf-8">'
        f"<title>{html.escape(title)}</title></head><body>"
        f"<h1>{html.escape(title)}</h1><pre>{html.escape(body)}</pre>"
        '<p><a href="index.html">All help</a></p></body></html>\n'
    )


def render(destination: Path) -> list[Path]:
    """Write one page per app README plus an offline index."""
    destination.mkdir(parents=True, exist_ok=True)
    written = []
    docs = app_docs()
    links = []
    for slug, title, body in docs:
        path = destination / f"{slug}.html"
        path.write_text(_page(title, body), encoding="utf-8")
        written.append(path)
        links.append(f'<li><a href="{slug}.html">{html.escape(title)}</a></li>')
    index = (
        "<!doctype html>\n"
        '<html lang="en"><head><meta charset="utf-8">'
        "<title>StitchReaperOS Help</title></head><body>"
        "<h1>StitchReaperOS Help</h1><ul>"
        + "".join(links)
        + "</ul><p><a href=\"welcome.html\">Welcome to StitchReaperOS</a></p>"
        + "<p>Offline pages generated from the app contracts.</p>"
        '<p><a href="docs/index.html">Offline documentation bundle</a></p>'
        "</body></html>\n"
    )
    index_path = destination / "index.html"
    index_path.write_text(index, encoding="utf-8")
    written.append(index_path)
    return written
