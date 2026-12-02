#!/usr/bin/env python3
"""Render the offline StitchReaperOS documentation bundle.

The bundle is a set of local HTML pages under the staged Help directory. It
copies the Linux track docs and the app contracts, omits external URLs, uses a
local stylesheet, and links only to files inside the bundle or the Help index.
No server, browser, network or third-party package is required.

    make docs-bundle
    python3 scripts/docs_bundle.py --check
    python3 scripts/docs_bundle.py --root build/gnome/config/includes.chroot/usr/share/stitchreaperos/help/docs
"""

from __future__ import annotations

import argparse
import html
import re
import sys
from pathlib import Path
from typing import NamedTuple

LINUX = Path(__file__).resolve().parent.parent
DEFAULT_HELP = LINUX / "build" / "gnome" / "config" / "includes.chroot" / "usr" / "share" / "stitchreaperos" / "help"
EXTERNAL = re.compile(r"(?:https?://|www\.)\S+")
REFERENCE = re.compile(r'(?:href|src)="([^"]+)"', re.IGNORECASE)

STYLE = """\
:root { color-scheme: light dark; }
* { box-sizing: border-box; }
body {
  max-width: 72rem;
  margin: 2rem auto;
  padding: 0 1rem;
  font: 16px/1.55 system-ui, -apple-system, "Segoe UI", sans-serif;
}
header, footer { color: #666; font-size: 0.9rem; }
header { margin-bottom: 1.5rem; }
footer { margin-top: 2rem; border-top: 1px solid #ccc; padding-top: 0.75rem; }
h1 { line-height: 1.2; }
.source { color: #666; font-size: 0.9rem; }
pre {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  background: #f4f4f4;
  color: #111;
  padding: 1rem;
  border-radius: 6px;
}
a { color: #075ea8; }
@media (prefers-color-scheme: dark) {
  pre { background: #1d1f21; color: #eee; }
  header, footer, .source { color: #aaa; }
  a { color: #7cc4ff; }
}
"""


class Doc(NamedTuple):
    """One source document in the bundle."""

    group: str
    slug: str
    path: Path


class DocsBundleError(RuntimeError):
    """The bundle is missing, malformed or not offline."""


def documents() -> list[Doc]:
    """The curated Linux and application documents, in reading order."""
    rows = [
        ("Start here", "linux-track", LINUX / "README.md"),
        ("Design", "base-decision", LINUX / "docs" / "00_DISTRO_DECISION.md"),
        ("Design", "architecture", LINUX / "docs" / "01_ARCHITECTURE.md"),
        ("Design", "app-matrix", LINUX / "docs" / "02_APP_MATRIX.md"),
        ("Design", "migration", LINUX / "docs" / "03_MIGRATION.md"),
        ("Design", "layer-map", LINUX / "docs" / "05_LAYER_MAP.md"),
        ("Design", "minimal-variant", LINUX / "docs" / "10_MINIMAL_VARIANT.md"),
        ("Design", "recovery-design", LINUX / "docs" / "11_RECOVERY_DESIGN.md"),
        ("Build and operate", "welcome", LINUX / "docs" / "12_WELCOME.md"),
        ("Build and operate", "build-and-test", LINUX / "docs" / "04_BUILD_AND_TEST.md"),
        ("Build and operate", "smoke-test", LINUX / "docs" / "06_SMOKE_TEST.md"),
        ("Build and operate", "package-removal", LINUX / "docs" / "07_PACKAGE_REMOVAL.md"),
        ("Build and operate", "font-coverage", LINUX / "docs" / "08_FONT_COVERAGE.md"),
        ("Build and operate", "licence-audit", LINUX / "docs" / "09_LICENCE_AUDIT.md"),
        ("Build and operate", "known-issues", LINUX / "docs" / "known-issues.md"),
    ]
    for readme in sorted((LINUX / "apps").glob("*/README.md")):
        rows.append(("Applications", readme.parent.name, readme))
    return [Doc(*row) for row in rows]


def _title(text: str, fallback: str) -> str:
    for line in text.splitlines():
        if line.startswith("# "):
            return line[2:].strip()
    return fallback


def _offline_text(text: str) -> str:
    """Remove URLs from the rendered copy so no page can fetch the network."""
    return EXTERNAL.sub("[external link omitted]", text)


def _page(title: str, body: str, source: str) -> str:
    return (
        "<!doctype html>\n"
        '<html lang="en"><head><meta charset="utf-8">'
        '<meta name="viewport" content="width=device-width, initial-scale=1">'
        f"<title>{html.escape(title)} — StitchReaperOS documentation</title>"
        '<link rel="stylesheet" href="style.css"></head><body>'
        '<header><a href="../index.html">All help</a> · '
        '<a href="index.html">Documentation</a></header>'
        f"<h1>{html.escape(title)}</h1>"
        f'<p class="source">Source: {html.escape(source)} · '
        "offline copy; external URLs omitted.</p>"
        f"<pre>{html.escape(body)}</pre>"
        "<footer>StitchReaperOS offline documentation bundle. "
        "No network is used.</footer></body></html>\n"
    )


def _index(docs: list[Doc]) -> str:
    groups: dict[str, list[Doc]] = {}
    for doc in docs:
        groups.setdefault(doc.group, []).append(doc)
    sections = []
    for group, rows in groups.items():
        items = []
        for doc in rows:
            text = doc.path.read_text(encoding="utf-8")
            title = _title(text, doc.slug)
            items.append(
                f'<li><a href="{doc.slug}.html">{html.escape(title)}</a></li>'
            )
        sections.append(
            f"<h2>{html.escape(group)}</h2><ul>{''.join(items)}</ul>"
        )
    return (
        "<!doctype html>\n"
        '<html lang="en"><head><meta charset="utf-8">'
        '<meta name="viewport" content="width=device-width, initial-scale=1">'
        "<title>StitchReaperOS documentation</title>"
        '<link rel="stylesheet" href="style.css"></head><body>'
        "<h1>StitchReaperOS documentation</h1>"
        "<p>Offline copy of the Linux track and app contracts. "
        "Nothing here is fetched from a network.</p>"
        + "".join(sections)
        + '<p><a href="../index.html">All help</a></p>'
        "<footer>StitchReaperOS offline documentation bundle. "
        "No network is used.</footer></body></html>\n"
    )


def render(destination: Path = DEFAULT_HELP / "docs") -> list[Path]:
    """Write the bundle and return every file it owns."""
    destination = Path(destination)
    destination.mkdir(parents=True, exist_ok=True)
    docs = documents()
    written: list[Path] = []

    style = destination / "style.css"
    style.write_text(STYLE, encoding="utf-8")
    written.append(style)

    for doc in docs:
        text = doc.path.read_text(encoding="utf-8")
        page = destination / f"{doc.slug}.html"
        page.write_text(
            _page(
                _title(text, doc.slug),
                _offline_text(text),
                doc.path.relative_to(LINUX).as_posix(),
            ),
            encoding="utf-8",
        )
        written.append(page)

    index = destination / "index.html"
    index.write_text(_index(docs), encoding="utf-8")
    written.append(index)
    return written


def _local_reference(page: Path, reference: str) -> Path | None:
    if reference.startswith(("#", "mailto:", "data:")):
        return None
    if reference.startswith(("http:", "https:", "//")):
        raise DocsBundleError(f"{page.name}: external reference {reference}")
    without_fragment = reference.split("#", 1)[0].split("?", 1)[0]
    if not without_fragment:
        return None
    return (page.parent / without_fragment).resolve()


def check(destination: Path = DEFAULT_HELP / "docs") -> list[str]:
    """Return every missing file, broken local link or network reference."""
    destination = Path(destination)
    if not destination.is_dir():
        return [f"bundle directory does not exist: {destination}"]
    errors: list[str] = []
    docs = documents()
    index = destination / "index.html"
    style = destination / "style.css"
    for required in (index, style):
        if not required.is_file():
            errors.append(f"missing {required.name}")
    if index.is_file():
        index_text = index.read_text(encoding="utf-8")
        for doc in docs:
            if f'href="{doc.slug}.html"' not in index_text:
                errors.append(f"index has no link to {doc.slug}.html")
    for doc in docs:
        page = destination / f"{doc.slug}.html"
        if not page.is_file():
            errors.append(f"missing {page.name}")
            continue
        text = page.read_text(encoding="utf-8")
        if "<script" in text.lower():
            errors.append(f"{page.name}: scripts are not allowed")
        if EXTERNAL.search(text):
            errors.append(f"{page.name}: external URL survives in the bundle")
        if "@import" in text or "url(" in text:
            errors.append(f"{page.name}: remote CSS reference is not allowed")
        for reference in REFERENCE.findall(text):
            try:
                target = _local_reference(page, reference)
            except DocsBundleError as error:
                errors.append(str(error))
                continue
            if target is not None and not target.is_file():
                errors.append(f"{page.name}: broken local reference {reference}")
    if style.is_file():
        css = style.read_text(encoding="utf-8")
        if EXTERNAL.search(css) or "@import" in css or "url(" in css:
            errors.append("style.css: external CSS reference is not allowed")
    return errors


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Render or verify the offline StitchReaperOS documentation bundle."
    )
    parser.add_argument("--check", action="store_true", help="verify an existing bundle")
    parser.add_argument("--root", type=Path, help="bundle directory")
    args = parser.parse_args(argv)
    destination = args.root or (DEFAULT_HELP / "docs")
    try:
        if args.check:
            errors = check(destination)
            if errors:
                print(f"docs bundle: FAIL ({len(errors)} problem(s))", file=sys.stderr)
                for error in errors:
                    print(f"  - {error}", file=sys.stderr)
                return 1
            pages = len(list(destination.glob("*.html")))
            print(
                f"docs bundle: ok ({len(documents())} documents, "
                f"{pages} HTML pages, 0 network references)"
            )
            return 0
        written = render(destination)
    except OSError as error:
        print(f"docs bundle: {error}", file=sys.stderr)
        return 2
    print(f"docs bundle: wrote {len(written)} files to {destination}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
