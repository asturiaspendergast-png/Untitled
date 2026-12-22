#!/usr/bin/env python3
"""Build the QAZ Edition of the three-volume Programming Compendium.

Stages:
1. Compose QAZ Edition Markdown from Source Edition 1.0 plus the curated
   editorial layer in edition_content.py.
2. Generate QAZ-themed covers.
3. Compile each volume and the Complete Edition to DOCX and PDF.
4. Write manifest.json, SHA256SUMS.txt, and a release ZIP.

Run with a Python environment that has python-docx, reportlab, pypdf,
pymupdf, pillow, and markdown-it-py installed.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import math
import re
import shutil
import sys
import tempfile
import zipfile
from pathlib import Path
from typing import Any

import edition_content as content

PKG = Path(__file__).resolve().parent
ROOT = PKG.parent
SRC = PKG / "source_edition_1.0"
FONT_DIR = ROOT / ".tools" / "chromium-libs" / "usr" / "share" / "fonts" / "truetype" / "liberation"
ASSETS = Path(tempfile.mkdtemp(prefix="qaz_compendium_assets_"))

# QAZ app palette (print-adjusted where needed)
NAVY = "#070A11"
INK = "#142033"
DEEP = "#0B3B52"
CYAN = "#38D9FF"
CYAN_DARK = "#0B6B8A"
AMBER = "#FFC857"
AMBER_DARK = "#8A5E00"
GREEN = "#5FF0A8"
GREEN_DARK = "#187A4C"
CORAL = "#FF7A66"
CORAL_DARK = "#9B3224"
VIOLET = "#9B7BFF"
VIOLET_DARK = "#5438A6"
MUTED = "#63718F"
RULE = "#D5DDEA"
PANEL_LIGHT = "#F4F7FB"


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


# ---------------------------------------------------------------------------
# 1. Markdown composition
# ---------------------------------------------------------------------------


def clean_spaces(text: str) -> str:
    return " ".join(text.split())


def apply_replacements(text: str, replacements: list[tuple[str, str]], label: str) -> str:
    for old, new in replacements:
        count = text.count(old)
        if count != 1:
            raise ValueError(f"{label}: replacement target found {count} times, expected 1: {old[:90]!r}")
        text = text.replace(old, new)
    return text


def demote_headings(text: str) -> str:
    """Add one '#' to real Markdown headings while ignoring fenced code."""
    out: list[str] = []
    in_fence = False
    for line in text.splitlines():
        if line.lstrip().startswith("```"):
            in_fence = not in_fence
            out.append(line)
            continue
        if not in_fence and re.match(r"^#{1,6} ", line):
            line = "#" + line
        out.append(line)
    return "\n".join(out)


def collapse_blank_lines(lines: list[str]) -> list[str]:
    out: list[str] = []
    in_fence = False
    blank = False
    for line in lines:
        if line.lstrip().startswith("```"):
            in_fence = not in_fence
        if not in_fence and not line.strip():
            if not blank and out:
                out.append("")
            blank = True
            continue
        out.append(line)
        blank = False
    while out and not out[-1].strip():
        out.pop()
    return out


def find_chapter_heads(lines: list[str]) -> dict[int, int]:
    heads: dict[int, int] = {}
    in_fence = False
    for i, line in enumerate(lines):
        if line.lstrip().startswith("```"):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        m = re.match(r"^## (\d+)\. ", line)
        if m:
            heads[int(m.group(1))] = i
    return heads


def chapter_end(lines: list[str], start: int, heads: dict[int, int]) -> int:
    later = [idx for idx in heads.values() if idx > start]
    return min(later) if later else len(lines)


def insert_after_paragraph(lines: list[str], start: int, end: int, anchor: str, payload: list[str], label: str) -> None:
    in_fence = False
    found = None
    for j in range(start + 1, end):
        line = lines[j]
        if line.lstrip().startswith("```"):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        if anchor in line:
            found = j
            break
    if found is None:
        raise ValueError(f"{label}: callout anchor not found: {anchor!r}")
    j = found + 1
    while j < end:
        line = lines[j]
        if not line.strip():
            break
        if line.startswith(("# ", "## ", "### ", "#### ", "> ", "|", "```")):
            break
        if line.startswith("- ") or line.startswith("* ") or re.match(r"^\d+\. ", line):
            break
        j += 1
    lines[j:j] = ["", *payload, ""]


def process_volume_body(key: str, cfg: dict[str, Any]) -> tuple[str, dict[str, int]]:
    source_path = SRC / cfg["source_dir"] / cfg["source_file"]
    raw = source_path.read_text(encoding="utf-8")
    marker = cfg["start_marker"]
    if marker not in raw:
        raise ValueError(f"{key}: start marker not found: {marker!r}")
    body_raw = marker + raw.split(marker, 1)[1]
    body_raw = apply_replacements(body_raw, cfg["replacements"], key)
    body_raw = body_raw.strip() + "\n"
    body = demote_headings(body_raw)
    lines = body.splitlines()

    heads = find_chapter_heads(lines)
    missing = sorted(set(cfg["frames"]) - set(heads))
    if missing:
        raise ValueError(f"{key}: chapter frame(s) have no heading: {missing}")

    # Insert WHAT / HOW / WHY frames after each chapter heading (bottom-up).
    for num in sorted(heads, reverse=True):
        frame = cfg["frames"][num]
        h = heads[num]
        triad = [
            "",
            f"> **WHAT** — {clean_spaces(frame['what'])}  ",
            f"> **HOW** — {clean_spaces(frame['how'])}  ",
            f"> **WHY** — {clean_spaces(frame['why'])}",
            "",
        ]
        lines[h + 1:h + 1] = triad

    # Insert one QAZ marker callout per chapter (bottom-up, after re-indexing).
    heads = find_chapter_heads(lines)
    for num in sorted(heads, reverse=True):
        frame = cfg["frames"][num]
        start = heads[num]
        end = chapter_end(lines, start, heads)
        marker_name = frame["marker"]
        callout = f"> **QAZ // {marker_name}** — {clean_spaces(frame['marker_text'])}"
        anchor = frame.get("anchor")
        if anchor is None:
            sep_idx = None
            in_fence = False
            for j in range(end - 1, start, -1):
                if lines[j].lstrip().startswith("```"):
                    in_fence = not in_fence
                    continue
                if not in_fence and lines[j].strip() == "---":
                    sep_idx = j
                    break
            if sep_idx is not None:
                lines[sep_idx:sep_idx] = [callout, ""]
            else:
                pos = end
                while pos > start + 1 and not lines[pos - 1].strip():
                    pos -= 1
                lines[pos:pos] = ["", callout]
        else:
            insert_after_paragraph(lines, start, end, anchor, [callout], f"{key} ch.{num}")

    # Insert larger editorial blocks before named headings.
    insert_counts: dict[str, int] = {}
    for spec in cfg.get("block_inserts", []):
        heading = spec["before_heading"]
        try:
            idx = lines.index(heading)
        except ValueError as exc:
            raise ValueError(f"{key}: block insert heading not found: {heading!r}") from exc
        block = spec["text"].strip("\n").splitlines()
        lines[idx:idx] = ["", *block, ""]
        insert_counts[heading] = len(block)

    lines = collapse_blank_lines(lines)
    body = "\n".join(lines) + "\n"
    stats = {
        "chapters": len(heads),
        "frames": len(cfg["frames"]),
        "markers": body.count("> **QAZ //"),
    }
    return body, stats


def title_block(meta: dict[str, Any], complete: bool = False) -> str:
    if complete:
        return f"""# {content.EDITION['series_title']}

## Complete Edition — Volumes I, II, and III

**{content.EDITION['name']}** · Compiled {content.EDITION['compiled']} · Research snapshot {content.EDITION['research_snapshot']}

*{content.COMPLETE['series_short']}*

> **QAZ:** {content.EDITION['epigraph']}  
> — {content.EDITION['epigraph_source']}

**Scope:** {content.COMPLETE['description']}
"""
    return f"""# {content.EDITION['series_title']}

## {meta['series_subtitle']}

**{content.EDITION['name']}** · Compiled {content.EDITION['compiled']} · Research snapshot {content.EDITION['research_snapshot']}

*{meta['series_short']}*

> **QAZ:** {content.EDITION['epigraph']}  
> — {content.EDITION['epigraph_source']}

**Scope:** {meta['description']}
"""


def volume_block(key: str, meta: dict[str, Any], body: str, complete: bool = False) -> str:
    preface = meta["preface"].strip()
    archive = meta["archive"].strip()
    title = f"# VOLUME {meta['roman']} — {meta['title']}\n\n**{content.EDITION['name']}** · Compiled {content.EDITION['compiled']} · Research snapshot {content.EDITION['research_snapshot']}\n" if complete else ""
    return f"{title}\n{preface}\n\n---\n\n{body.strip()}\n\n---\n\n{archive}\n"


def compose_all() -> dict[str, dict[str, Any]]:
    editions: dict[str, dict[str, Any]] = {}
    volume_blocks: list[str] = []
    stats: dict[str, int] = {}

    for key in ("v1", "v2", "v3"):
        cfg = content.VOLUMES[key]
        body, vstats = process_volume_body(key, cfg)
        stats[key] = vstats
        vblock = volume_block(key, cfg, body, complete=False)
        render_md = f"{content.COMMON_GUIDE.strip()}\n\n{vblock.strip()}\n"
        full_md = f"{title_block(cfg)}\n{render_md}"
        editions[key] = {
            "meta": cfg,
            "full_md": full_md,
            "render_md": render_md,
            "stats": vstats,
            "kind": "volume",
            "complete": False,
        }
        volume_blocks.append(volume_block(key, cfg, body, complete=True))

    complete_head = (
        f"{content.COMMON_GUIDE.strip()}\n\n"
        f"{content.SERIES_MAP.strip()}\n\n"
        f"---\n\n{content.COMPLETE['preface'].strip()}\n\n---\n\n"
    )
    complete_render = (
        complete_head
        + "\n\n---\n\n".join(b.strip() for b in volume_blocks)
        + "\n\n---\n\n"
        + content.COMPLETE["archive"].strip()
        + "\n"
    )
    complete_full = f"{title_block(content.COMPLETE, complete=True)}\n{complete_render}"
    editions["complete"] = {
        "meta": content.COMPLETE,
        "full_md": complete_full,
        "render_md": complete_render,
        "stats": stats,
        "kind": "complete",
        "complete": True,
    }
    return editions


def write_markdown(editions: dict[str, dict[str, Any]]) -> dict[str, Path]:
    paths: dict[str, Path] = {}
    for key, ed in editions.items():
        out = PKG / f"{ed['meta']['output_stem']}.md"
        out.write_text(ed["full_md"], encoding="utf-8")
        paths[key] = out
    return paths


# ---------------------------------------------------------------------------
# 2. Covers
# ---------------------------------------------------------------------------


def font(name: str, size: int):
    from PIL import ImageFont

    return ImageFont.truetype(str(FONT_DIR / name), size)


def wrap_px(draw, text: str, fnt, max_width: int) -> list[str]:
    words = text.split()
    lines: list[str] = []
    current = ""
    for word in words:
        probe = word if not current else f"{current} {word}"
        if draw.textlength(probe, font=fnt) <= max_width or not current:
            current = probe
        else:
            lines.append(current)
            current = word
    if current:
        lines.append(current)
    return lines


def make_cover(meta: dict[str, Any], complete: bool, out_path: Path) -> None:
    from PIL import Image, ImageDraw

    W, H = 1530, 1980
    img = Image.new("RGB", (W, H), (7, 10, 17))
    draw = ImageDraw.Draw(img)

    # Vertical gradient
    top = (7, 10, 17)
    bottom = (13, 23, 42)
    for y in range(H):
        t = y / (H - 1)
        color = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        draw.line([(0, y), (W, y)], fill=color)

    # Grid
    grid = (20, 33, 58)
    for x in range(0, W, 85):
        draw.line([(x, 0), (x, H)], fill=grid, width=1)
    for y in range(0, H, 85):
        draw.line([(0, y), (W, y)], fill=grid, width=1)

    # Left accent bar
    draw.rectangle([112, 140, 122, 1840], fill=(56, 217, 255))
    draw.rectangle([112, 140, 122, 262], fill=(255, 200, 87))

    left = 164
    right = 1412
    max_w = right - left

    # Top lockup
    f_qaz = font("LiberationMono-Bold.ttf", 43)
    f_comp = font("LiberationMono-Regular.ttf", 31)
    f_ed = font("LiberationMono-Bold.ttf", 23)
    qaz = "QAZ //"
    draw.text((left, 140), qaz, font=f_qaz, fill=(56, 217, 255))
    qw = draw.textlength(qaz, font=f_qaz)
    draw.text((left + qw + 22, 150), "PROGRAMMING COMPENDIUM", font=f_comp, fill=(233, 239, 252))
    ed_text = "QAZ EDITION 1.0"
    ed_w = draw.textlength(ed_text, font=f_ed)
    draw.text((right - ed_w, 151), ed_text, font=f_ed, fill=(255, 200, 87))

    draw.line([(left, 242), (right, 242)], fill=(255, 200, 87), width=3)

    # Volume label
    label = meta["label"]
    label_size = 94 if len(label) > 10 else 122
    f_label = font("LiberationSans-Bold.ttf", label_size)
    draw.text((left, 370), label, font=f_label, fill=(56, 217, 255))

    # Title
    title_size = 62 if complete or len(meta["title"]) > 62 else 74
    f_title = font("LiberationSans-Bold.ttf", title_size)
    title_lines = wrap_px(draw, meta["title"], f_title, max_w)
    y = 560
    for line in title_lines:
        draw.text((left, y), line, font=f_title, fill=(242, 246, 255))
        y += int(title_size * 1.20)
    y += 28

    # Description
    desc_size = 30
    f_desc = font("LiberationSans-Regular.ttf", desc_size)
    desc_lines = wrap_px(draw, meta["description"], f_desc, max_w - 30)
    for line in desc_lines:
        draw.text((left, y), line, font=f_desc, fill=(169, 184, 214))
        y += 43

    # Bottom panel
    line_y = 1482
    draw.line([(left, line_y), (right, line_y)], fill=(36, 49, 80), width=2)
    f_kick = font("LiberationMono-Bold.ttf", 23)
    draw.text((left, line_y + 34), "RESEARCH SNAPSHOT · 19 DEC 2026", font=f_kick, fill=(255, 200, 87))

    f_epi = font("LiberationSerif-Italic.ttf", 37)
    epi_lines = wrap_px(draw, content.EDITION["epigraph"], f_epi, max_w - 20)
    ey = line_y + 92
    for line in epi_lines:
        draw.text((left, ey), line, font=f_epi, fill=(233, 239, 252))
        ey += 47
    f_src = font("LiberationMono-Regular.ttf", 24)
    draw.text((left, ey + 12), f"— {content.EDITION['epigraph_source']}", font=f_src, fill=(142, 157, 187))

    # Bottom row
    f_small = font("LiberationMono-Regular.ttf", 22)
    f_small_b = font("LiberationMono-Bold.ttf", 22)
    draw.text((left, 1852), "MARKDOWN · DOCX · PDF", font=f_small, fill=(142, 157, 187))
    tail = "QAZ // ARCHIVE"
    tw = draw.textlength(tail, font=f_small_b)
    draw.text((right - tw, 1852), tail, font=f_small_b, fill=(56, 217, 255))

    # Corner ticks
    draw.line([(right - 54, 60), (right, 60)], fill=(56, 217, 255), width=4)
    draw.line([(right, 60), (right, 114)], fill=(56, 217, 255), width=4)
    draw.line([(54, H - 60), (108, H - 60)], fill=(255, 200, 87), width=4)
    draw.line([(54, H - 114), (54, H - 60)], fill=(255, 200, 87), width=4)

    img.save(out_path, "PNG", optimize=True)


# ---------------------------------------------------------------------------
# 3. Markdown -> IR
# ---------------------------------------------------------------------------

from markdown_it import MarkdownIt  # noqa: E402

MD_PARSER = MarkdownIt("commonmark", {"html": False}).enable("table")


def parse_markdown(text: str) -> list[dict[str, Any]]:
    tokens = MD_PARSER.parse(text)
    pos = 0

    def parse_until(end_types: set[str]) -> list[dict[str, Any]]:
        nonlocal pos
        out: list[dict[str, Any]] = []
        while pos < len(tokens) and tokens[pos].type not in end_types:
            t = tokens[pos]
            if t.type == "heading_open":
                level = int(t.tag[1])
                inline = tokens[pos + 1]
                out.append({"type": "heading", "level": level, "children": inline.children or []})
                pos += 3
            elif t.type == "paragraph_open":
                inline = tokens[pos + 1]
                out.append({"type": "paragraph", "children": inline.children or []})
                pos += 3
            elif t.type in ("bullet_list_open", "ordered_list_open"):
                ordered = t.type == "ordered_list_open"
                close = "ordered_list_close" if ordered else "bullet_list_close"
                start = 1
                if ordered:
                    attr = t.attrGet("start")
                    if attr is not None:
                        start = int(attr)
                pos += 1
                items: list[list[dict[str, Any]]] = []
                while pos < len(tokens) and tokens[pos].type != close:
                    if tokens[pos].type == "list_item_open":
                        pos += 1
                        item = parse_until({"list_item_close"})
                        if pos < len(tokens) and tokens[pos].type == "list_item_close":
                            pos += 1
                        items.append(item)
                    else:
                        pos += 1
                if pos < len(tokens):
                    pos += 1
                out.append({"type": "list", "ordered": ordered, "start": start, "items": items})
            elif t.type == "table_open":
                pos += 1
                header: list[list[Any]] = []
                rows: list[list[list[Any]]] = []
                while pos < len(tokens) and tokens[pos].type != "table_close":
                    if tokens[pos].type == "tr_open":
                        pos += 1
                        cells: list[list[Any]] = []
                        is_head = False
                        while pos < len(tokens) and tokens[pos].type != "tr_close":
                            if tokens[pos].type in ("th_open", "td_open"):
                                is_head = tokens[pos].type == "th_open"
                                if pos + 1 < len(tokens) and tokens[pos + 1].type == "inline":
                                    cells.append(tokens[pos + 1].children or [])
                                else:
                                    cells.append([])
                                pos += 1
                                while pos < len(tokens) and tokens[pos].type not in ("th_close", "td_close"):
                                    pos += 1
                                if pos < len(tokens):
                                    pos += 1
                            else:
                                pos += 1
                        if pos < len(tokens) and tokens[pos].type == "tr_close":
                            pos += 1
                        if is_head:
                            header = cells
                        else:
                            rows.append(cells)
                    else:
                        pos += 1
                if pos < len(tokens):
                    pos += 1
                out.append({"type": "table", "header": header, "rows": rows})
            elif t.type in ("fence", "code_block"):
                out.append({"type": "code", "info": (t.info or "").strip(), "text": t.content})
                pos += 1
            elif t.type == "blockquote_open":
                pos += 1
                inner = parse_until({"blockquote_close"})
                if pos < len(tokens):
                    pos += 1
                out.append({"type": "blockquote", "blocks": inner})
            elif t.type == "hr":
                out.append({"type": "hr"})
                pos += 1
            else:
                pos += 1
        return out

    return parse_until(set())


def plain_inline(children: list[Any]) -> str:
    parts: list[str] = []
    for c in children:
        if c.type in ("text", "code_inline", "html_inline"):
            parts.append(c.content)
        elif c.type == "softbreak":
            parts.append(" ")
        elif c.type == "hardbreak":
            parts.append(" ")
        elif c.type == "image":
            parts.append(c.content or "")
    return "".join(parts)


def plain_blocks(blocks: list[dict[str, Any]]) -> str:
    parts: list[str] = []
    for b in blocks:
        if b["type"] == "paragraph":
            parts.append(plain_inline(b["children"]))
        elif b["type"] == "list":
            for item in b["items"]:
                parts.append(plain_blocks(item))
        elif b["type"] == "blockquote":
            parts.append(plain_blocks(b["blocks"]))
    return "\n".join(parts)


# ---------------------------------------------------------------------------
# 4. PDF generation
# ---------------------------------------------------------------------------

from reportlab.lib import colors as rl_colors  # noqa: E402
from reportlab.lib.enums import TA_LEFT  # noqa: E402
from reportlab.lib.pagesizes import LETTER  # noqa: E402
from reportlab.lib.styles import ParagraphStyle  # noqa: E402
from reportlab.lib.units import inch  # noqa: E402
from reportlab.pdfbase import pdfmetrics  # noqa: E402
from reportlab.pdfbase.ttfonts import TTFont  # noqa: E402
from reportlab.pdfgen import canvas as rl_canvas  # noqa: E402
from reportlab.platypus import (  # noqa: E402
    BaseDocTemplate,
    Frame,
    HRFlowable,
    Image,
    KeepTogether,
    NextPageTemplate,
    PageBreak,
    PageTemplate,
    Paragraph,
    Spacer,
    Table,
    TableStyle,
)
from reportlab.platypus.tableofcontents import TableOfContents  # noqa: E402

PDF_W, PDF_H = LETTER
PDF_LM = PDF_RM = 0.85 * inch
PDF_TM = 0.95 * inch
PDF_BM = 0.82 * inch
PDF_CW = PDF_W - PDF_LM - PDF_RM

FONT_FILES = {
    "LibSans": "LiberationSans-Regular.ttf",
    "LibSans-Bold": "LiberationSans-Bold.ttf",
    "LibSans-Italic": "LiberationSans-Italic.ttf",
    "LibSans-BoldItalic": "LiberationSans-BoldItalic.ttf",
    "LibSerif": "LiberationSerif-Regular.ttf",
    "LibSerif-Bold": "LiberationSerif-Bold.ttf",
    "LibSerif-Italic": "LiberationSerif-Italic.ttf",
    "LibSerif-BoldItalic": "LiberationSerif-BoldItalic.ttf",
    "LibMono": "LiberationMono-Regular.ttf",
    "LibMono-Bold": "LiberationMono-Bold.ttf",
    "LibMono-Italic": "LiberationMono-Italic.ttf",
    "LibMono-BoldItalic": "LiberationMono-BoldItalic.ttf",
}

FONTS_READY = False


def ensure_pdf_fonts() -> None:
    global FONTS_READY
    if FONTS_READY:
        return
    for name, filename in FONT_FILES.items():
        path = FONT_DIR / filename
        if not path.exists():
            raise FileNotFoundError(f"Font not found: {path}")
        pdfmetrics.registerFont(TTFont(name, str(path)))
    pdfmetrics.registerFontFamily("LibSans", normal="LibSans", bold="LibSans-Bold", italic="LibSans-Italic", boldItalic="LibSans-BoldItalic")
    pdfmetrics.registerFontFamily("LibSerif", normal="LibSerif", bold="LibSerif-Bold", italic="LibSerif-Italic", boldItalic="LibSerif-BoldItalic")
    pdfmetrics.registerFontFamily("LibMono", normal="LibMono", bold="LibMono-Bold", italic="LibMono-Italic", boldItalic="LibMono-BoldItalic")
    FONTS_READY = True


def pdf_escape(text: str) -> str:
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


ACCENT_LABELS = {"WHAT", "HOW", "WHY", "QAZ // NOTE", "QAZ // VERIFY", "QAZ // WARNING", "QAZ // ARCHIVE"}


def pdf_inline(
    children: list[Any],
    *,
    base_size: float = 9.9,
    code_size: float = 8.7,
    link_color: str = "#0B5F7A",
    code_color: str = "#0B4F6C",
    marker_color: str | None = None,
) -> str:
    out: list[str] = []
    strong_stack: list[bool] = []
    i = 0
    while i < len(children):
        c = children[i]
        if c.type == "text":
            out.append(pdf_escape(c.content))
        elif c.type == "code_inline":
            out.append(f'<font name="LibMono" size="{code_size:.1f}" color="{code_color}">{pdf_escape(c.content)}</font>')
        elif c.type == "strong_open":
            label = ""
            j = i + 1
            buf: list[str] = []
            while j < len(children) and children[j].type != "strong_close":
                if children[j].type in ("text", "code_inline"):
                    buf.append(children[j].content)
                j += 1
            label = "".join(buf).strip()
            colored = marker_color is not None and label in ACCENT_LABELS
            strong_stack.append(colored)
            if colored:
                out.append(f'<font color="{marker_color}"><b>')
            else:
                out.append("<b>")
        elif c.type == "strong_close":
            colored = strong_stack.pop() if strong_stack else False
            out.append("</b></font>" if colored else "</b>")
        elif c.type == "em_open":
            out.append("<i>")
        elif c.type == "em_close":
            out.append("</i>")
        elif c.type == "link_open":
            href = c.attrGet("href") or ""
            href = pdf_escape(str(href)).replace('"', "%22")
            out.append(f'<a href="{href}" color="{link_color}">')
        elif c.type == "link_close":
            out.append("</a>")
        elif c.type == "softbreak":
            out.append(" ")
        elif c.type == "hardbreak":
            out.append("<br/>")
        elif c.type == "image":
            out.append(pdf_escape(c.content or ""))
        i += 1
    return "".join(out)


def callout_palette(plain: str) -> dict[str, str]:
    head = plain.strip()
    if head.startswith("QAZ // NOTE"):
        return {"fill": "#EAF9FD", "accent": CYAN, "dark": "#0A5C74"}
    if head.startswith("QAZ // VERIFY"):
        return {"fill": "#EBFCF2", "accent": GREEN, "dark": GREEN_DARK}
    if head.startswith("QAZ // WARNING"):
        return {"fill": "#FFF1EE", "accent": CORAL, "dark": CORAL_DARK}
    if head.startswith("QAZ // ARCHIVE"):
        return {"fill": "#F3EFFF", "accent": VIOLET, "dark": VIOLET_DARK}
    if head.startswith("WHAT") or head.startswith("HOW") or head.startswith("WHY"):
        return {"fill": "#FFF8E8", "accent": AMBER, "dark": AMBER_DARK}
    return {"fill": "#EEF2FA", "accent": "#243150", "dark": "#243150"}


def make_pdf_styles(has_h1: bool) -> dict[str, ParagraphStyle]:
    S: dict[str, ParagraphStyle] = {}
    S["body"] = ParagraphStyle(
        "Body", fontName="LibSerif", fontSize=9.9, leading=14.4, textColor=rl_colors.HexColor(INK),
        bulletFontName="LibSans", bulletFontSize=9.9, spaceAfter=6.2, alignment=TA_LEFT, splitLongWords=1,
    )
    S["h1"] = ParagraphStyle(
        "QAZH1", fontName="LibSans-Bold", fontSize=21.5, leading=26.5, textColor=rl_colors.HexColor("#07101F"),
        spaceBefore=0, spaceAfter=12, keepWithNext=1, splitLongWords=1,
    )
    S["h2"] = ParagraphStyle(
        "QAZH2", fontName="LibSans-Bold", fontSize=14.6, leading=19.2, textColor=rl_colors.HexColor(DEEP),
        spaceBefore=15, spaceAfter=5, keepWithNext=1, splitLongWords=1,
    )
    S["h2part"] = ParagraphStyle(
        "QAZH2Part", fontName="LibSans-Bold", fontSize=18.5, leading=23.5, textColor=rl_colors.HexColor("#07101F"),
        spaceBefore=8, spaceAfter=10, keepWithNext=1, splitLongWords=1,
    )
    S["h3"] = ParagraphStyle(
        "QAZH3", fontName="LibSans-Bold", fontSize=11.4, leading=15.2, textColor=rl_colors.HexColor("#10213C"),
        spaceBefore=10, spaceAfter=3, keepWithNext=1, splitLongWords=1,
    )
    S["h4"] = ParagraphStyle(
        "QAZH4", fontName="LibSans-Bold", fontSize=9.9, leading=13.4, textColor=rl_colors.HexColor("#243150"),
        spaceBefore=7, spaceAfter=2, keepWithNext=1, splitLongWords=1,
    )
    S["callout"] = ParagraphStyle(
        "QAZCallout", fontName="LibSans", fontSize=9.0, leading=12.7, textColor=rl_colors.HexColor(INK),
        spaceAfter=0, splitLongWords=1,
    )
    S["table"] = ParagraphStyle(
        "QAZTable", fontName="LibSans", fontSize=8.0, leading=10.4, textColor=rl_colors.HexColor(INK),
        spaceAfter=0, splitLongWords=1,
    )
    S["table_head"] = ParagraphStyle(
        "QAZTableHead", fontName="LibSans-Bold", fontSize=7.9, leading=10.2, textColor=rl_colors.white,
        spaceAfter=0, splitLongWords=1,
    )
    S["code"] = ParagraphStyle(
        "QAZCode", fontName="LibMono", fontSize=7.7, leading=10.5, textColor=rl_colors.HexColor("#E9EFFC"),
        spaceAfter=0, splitLongWords=1,
    )
    S["code_label"] = ParagraphStyle(
        "QAZCodeLabel", fontName="LibMono-Bold", fontSize=7.0, leading=8.8, textColor=rl_colors.HexColor(CYAN_DARK),
        spaceBefore=4, spaceAfter=1.5, keepWithNext=1,
    )
    S["toc_title"] = ParagraphStyle(
        "QAZTOCTitle", fontName="LibSans-Bold", fontSize=22, leading=27, textColor=rl_colors.HexColor("#07101F"),
        spaceAfter=3,
    )
    S["toc_sub"] = ParagraphStyle(
        "QAZTOCSub", fontName="LibSans", fontSize=9.0, leading=12.5, textColor=rl_colors.HexColor(MUTED),
        spaceAfter=0,
    )
    if has_h1:
        S["toc0"] = ParagraphStyle(
            "QAZTOC0", fontName="LibSans-Bold", fontSize=10.6, leading=18, textColor=rl_colors.HexColor("#07101F"),
            spaceBefore=7, leftIndent=0,
        )
        S["toc1"] = ParagraphStyle(
            "QAZTOC1", fontName="LibSans", fontSize=9.1, leading=14.0, textColor=rl_colors.HexColor("#243150"),
            leftIndent=14,
        )
    else:
        S["toc0"] = ParagraphStyle(
            "QAZTOC0", fontName="LibSans", fontSize=9.5, leading=14.8, textColor=rl_colors.HexColor("#142033"),
            leftIndent=0,
        )
        S["toc1"] = ParagraphStyle(
            "QAZTOC1", fontName="LibSans", fontSize=9.1, leading=14.0, textColor=rl_colors.HexColor("#243150"),
            leftIndent=14,
        )
    for depth in range(6):
        S[f"list{depth}"] = ParagraphStyle(
            f"QAZList{depth}", parent=S["body"], leftIndent=16 + depth * 17, bulletIndent=3 + depth * 17,
            spaceAfter=2.4, leading=13.8,
        )
        S[f"list_cont{depth}"] = ParagraphStyle(
            f"QAZListCont{depth}", parent=S["body"], leftIndent=16 + depth * 17,
            spaceAfter=2.4, leading=13.8,
        )
    return S


def compute_col_widths(header: list[list[Any]], rows: list[list[list[Any]]], total: float) -> list[float]:
    ncols = max([len(header)] + [len(r) for r in rows] + [1])
    weights: list[float] = []
    minimums: list[float] = []
    for c in range(ncols):
        samples: list[str] = []
        if c < len(header):
            samples.append(plain_inline(header[c]))
        for r in rows:
            if c < len(r):
                samples.append(plain_inline(r[c]))
        if not samples:
            samples = [""]
        lengths = [len(s) for s in samples]
        avg = sum(lengths) / len(lengths)
        mx = max(lengths)
        raw = max(9.0, min(72.0, 0.55 * avg + 0.45 * min(mx, 72)))
        weights.append(raw ** 0.78)
        # Never squeeze a column narrower than its longest unbreakable word
        # (for example "Language", "JavaScript", or inline error names).
        longest_word = max((len(word) for s in samples for word in s.split()), default=4)
        minimums.append(min(longest_word * 4.6 + 12.0, total * 0.30))
    if sum(minimums) > total:
        scale = total / sum(minimums)
        minimums = [m * scale for m in minimums]
    widths = [total * w / sum(weights) for w in weights]
    for _ in range(ncols * 2):
        below = [i for i in range(ncols) if widths[i] < minimums[i] - 0.05]
        if not below:
            break
        below_set = set(below)
        for i in below:
            widths[i] = minimums[i]
        free = [i for i in range(ncols) if i not in below_set]
        if not free:
            break
        remaining = total - sum(widths[i] for i in below)
        free_weight = sum(weights[i] for i in free)
        for i in free:
            widths[i] = remaining * weights[i] / free_weight
    scale = total / sum(widths)
    return [w * scale for w in widths]


def wrap_code_lines(text: str, max_chars: int = 95) -> list[str]:
    result: list[str] = []
    for raw in text.rstrip("\n").splitlines():
        line = raw.expandtabs(4)
        if not line:
            result.append("")
            continue
        first = True
        while len(line) > max_chars:
            result.append(line[:max_chars])
            line = "    " + line[max_chars:]
            first = False
        result.append(line)
    return result or [""]


def pdf_table_flowable(header: list[list[Any]], rows: list[list[list[Any]]], S: dict[str, ParagraphStyle]) -> Table:
    ncols = max([len(header)] + [len(r) for r in rows] + [1])
    normalized_rows: list[list[list[Any]]] = []
    for r in rows:
        norm = list(r) + [[] for _ in range(ncols - len(r))]
        normalized_rows.append(norm[:ncols])
    norm_header = list(header) + [[] for _ in range(ncols - len(header))] if header else []
    data: list[list[Any]] = []
    has_header = any(norm_header)
    if has_header:
        head_cells = []
        for cell in norm_header[:ncols]:
            markup = pdf_inline(cell, base_size=7.9, code_size=7.1, link_color="#BFEAFF", code_color="#BFEAFF")
            head_cells.append(Paragraph(markup, S["table_head"]))
        data.append(head_cells)
    for r in normalized_rows:
        row_cells = []
        for cell in r:
            markup = pdf_inline(cell, base_size=8.0, code_size=7.1)
            row_cells.append(Paragraph(markup, S["table"]))
        data.append(row_cells)
    widths = compute_col_widths(norm_header, normalized_rows, PDF_CW)
    style_cmds = [
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 5),
        ("RIGHTPADDING", (0, 0), (-1, -1), 5),
        ("TOPPADDING", (0, 0), (-1, -1), 4),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 4),
        ("GRID", (0, 0), (-1, -1), 0.35, rl_colors.HexColor(RULE)),
    ]
    if has_header:
        style_cmds += [
            ("BACKGROUND", (0, 0), (-1, 0), rl_colors.HexColor("#0F1E38")),
            ("LINEBELOW", (0, 0), (-1, 0), 0.9, rl_colors.HexColor(CYAN)),
            ("ROWBACKGROUNDS", (0, 1), (-1, -1), [rl_colors.white, rl_colors.HexColor(PANEL_LIGHT)]),
        ]
    else:
        style_cmds += [("ROWBACKGROUNDS", (0, 0), (-1, -1), [rl_colors.white, rl_colors.HexColor(PANEL_LIGHT)])]
    tbl = Table(data, colWidths=widths, repeatRows=1 if has_header else 0, splitByRow=1, hAlign="LEFT")
    tbl.setStyle(TableStyle(style_cmds))
    return tbl


def pdf_code_flowables(block: dict[str, Any], S: dict[str, ParagraphStyle]) -> list[Any]:
    out: list[Any] = []
    info = block["info"].split()[0] if block["info"] else ""
    if info:
        out.append(Paragraph(pdf_escape(info.upper()), S["code_label"]))
    lines = wrap_code_lines(block["text"])
    rendered_lines: list[str] = []
    for line in lines:
        esc = pdf_escape(line).replace(" ", "&nbsp;")
        rendered_lines.append(esc if esc else "&nbsp;")
    para = Paragraph("<br/>".join(rendered_lines), S["code"])
    tbl = Table([[para]], colWidths=[PDF_CW], splitByRow=1, hAlign="LEFT")
    tbl.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, -1), rl_colors.HexColor("#0B1324")),
        ("LINEBEFORE", (0, 0), (0, -1), 2.2, rl_colors.HexColor(CYAN)),
        ("BOX", (0, 0), (-1, -1), 0.4, rl_colors.HexColor("#1E3152")),
        ("LEFTPADDING", (0, 0), (-1, -1), 10),
        ("RIGHTPADDING", (0, 0), (-1, -1), 8),
        ("TOPPADDING", (0, 0), (-1, -1), 8),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 8),
    ]))
    out.append(tbl)
    out.append(Spacer(1, 7))
    return out


def pdf_callout(block: dict[str, Any], S: dict[str, ParagraphStyle]) -> Any:
    plain = plain_blocks(block["blocks"])
    pal = callout_palette(plain)
    inner: list[Any] = []
    for sub in block["blocks"]:
        if sub["type"] == "paragraph":
            markup = pdf_inline(
                sub["children"], base_size=9.0, code_size=8.1, marker_color=pal["dark"],
            )
            inner.append(Paragraph(markup, S["callout"]))
        elif sub["type"] == "list":
            for item in sub["items"]:
                for item_block in item:
                    if item_block["type"] == "paragraph":
                        markup = pdf_inline(item_block["children"], base_size=9.0, code_size=8.1)
                        inner.append(Paragraph("• " + markup, S["callout"]))
        elif sub["type"] == "blockquote":
            nested = plain_blocks(sub["blocks"])
            inner.append(Paragraph(pdf_inline([], base_size=9.0), S["callout"]) if not nested else Paragraph(pdf_escape(nested), S["callout"]))
    if not inner:
        inner = [Paragraph(pdf_escape(plain), S["callout"])]
    tbl = Table([[inner]], colWidths=[PDF_CW], hAlign="LEFT", splitByRow=1)
    tbl.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, -1), rl_colors.HexColor(pal["fill"])),
        ("LINEBEFORE", (0, 0), (0, -1), 3.2, rl_colors.HexColor(pal["accent"])),
        ("BOX", (0, 0), (-1, -1), 0.35, rl_colors.HexColor(RULE)),
        ("LEFTPADDING", (0, 0), (-1, -1), 11),
        ("RIGHTPADDING", (0, 0), (-1, -1), 9),
        ("TOPPADDING", (0, 0), (-1, -1), 7),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 7),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
    ]))
    return KeepTogether([tbl, Spacer(1, 7)])


def pdf_list_flowables(block: dict[str, Any], S: dict[str, ParagraphStyle], depth: int = 0) -> list[Any]:
    out: list[Any] = []
    for idx, item_blocks in enumerate(block["items"]):
        if block["ordered"]:
            bullet = f"{block['start'] + idx}."
        else:
            bullet = "•" if depth % 2 == 0 else "–"
        first = True
        for sub in item_blocks:
            if sub["type"] == "paragraph" and first:
                markup = pdf_inline(sub["children"], base_size=9.9, code_size=8.7)
                out.append(Paragraph(markup, S[f"list{depth}"], bulletText=bullet))
                first = False
            elif sub["type"] == "paragraph":
                markup = pdf_inline(sub["children"], base_size=9.9, code_size=8.7)
                out.append(Paragraph(markup, S[f"list_cont{depth}"]))
                first = False
            elif sub["type"] == "list":
                out.extend(pdf_list_flowables(sub, S, depth + 1))
                first = False
            elif sub["type"] == "blockquote":
                out.append(pdf_callout(sub, S))
                first = False
            elif sub["type"] == "code":
                out.extend(pdf_code_flowables(sub, S))
                first = False
            elif sub["type"] == "hr":
                out.append(HRFlowable(width="100%", thickness=0.5, color=rl_colors.HexColor(RULE), spaceBefore=2, spaceAfter=2))
    return out


def pdf_flowables(blocks: list[dict[str, Any]], S: dict[str, ParagraphStyle], complete: bool) -> list[Any]:
    out: list[Any] = []
    pending_headings: list[Any] = []

    def flush(produced: list[Any]) -> None:
        nonlocal pending_headings
        if pending_headings:
            if produced:
                # Keep heading(s) with the first following flowable so a chapter
                # title never sits orphaned at the bottom of a page.
                out.append(KeepTogether([*pending_headings, produced[0]]))
                out.extend(produced[1:])
            else:
                out.extend(pending_headings)
            pending_headings = []
        else:
            out.extend(produced)

    for block in blocks:
        typ = block["type"]
        if typ == "heading":
            level = block["level"]
            text = plain_inline(block["children"]).strip()
            is_volume = level == 1 and text.upper().startswith("VOLUME ")
            is_part = level == 2 and text.upper().startswith("PART ")
            if is_volume or is_part:
                if pending_headings:
                    out.extend(pending_headings)
                    pending_headings = []
                if out and not isinstance(out[-1], PageBreak):
                    out.append(PageBreak())
            if level == 1:
                markup = pdf_inline(block["children"], base_size=21.5, code_size=18.5, link_color=CYAN_DARK, code_color=CYAN_DARK)
                pending_headings.append(Paragraph(markup, S["h1"]))
            elif is_part:
                markup = pdf_inline(block["children"], base_size=18.5, code_size=16.0, link_color=CYAN_DARK, code_color=CYAN_DARK)
                pending_headings.append(Paragraph(markup, S["h2part"]))
            elif level == 2:
                markup = pdf_inline(block["children"], base_size=14.6, code_size=12.6, link_color=CYAN_DARK, code_color=CYAN_DARK)
                pending_headings.append(Paragraph(markup, S["h2"]))
            elif level == 3:
                markup = pdf_inline(block["children"], base_size=11.4, code_size=10.0, link_color=CYAN_DARK, code_color=CYAN_DARK)
                pending_headings.append(Paragraph(markup, S["h3"]))
            else:
                markup = pdf_inline(block["children"], base_size=9.9, code_size=8.7, link_color=CYAN_DARK, code_color=CYAN_DARK)
                pending_headings.append(Paragraph(markup, S["h4"]))
            continue

        produced: list[Any] = []
        if typ == "paragraph":
            markup = pdf_inline(block["children"], base_size=9.9, code_size=8.7)
            produced.append(Paragraph(markup, S["body"]))
        elif typ == "list":
            produced.extend(pdf_list_flowables(block, S, 0))
            produced.append(Spacer(1, 3))
        elif typ == "table":
            produced.append(pdf_table_flowable(block["header"], block["rows"], S))
            produced.append(Spacer(1, 8))
        elif typ == "code":
            produced.extend(pdf_code_flowables(block, S))
        elif typ == "blockquote":
            produced.append(pdf_callout(block, S))
        elif typ == "hr":
            produced.append(Spacer(1, 2))
            produced.append(HRFlowable(width="100%", thickness=0.6, color=rl_colors.HexColor(RULE), spaceBefore=1, spaceAfter=5))
        flush(produced)
    if pending_headings:
        out.extend(pending_headings)
    return out


class CompendiumDocTemplate(BaseDocTemplate):
    def __init__(self, filename: str, *, cover_path: str, header_right: str, toc_mode: str, **kw: Any):
        self.cover_path = cover_path
        self.header_right = header_right
        self.toc_mode = toc_mode
        self._seq = 0
        super().__init__(
            filename,
            pagesize=LETTER,
            leftMargin=PDF_LM,
            rightMargin=PDF_RM,
            topMargin=PDF_TM,
            bottomMargin=PDF_BM,
            initialFontName="LibSans",
            **kw,
        )
        cover_frame = Frame(0, 0, PDF_W, PDF_H, id="cover", leftPadding=0, rightPadding=0, topPadding=0, bottomPadding=0)
        body_frame = Frame(PDF_LM, PDF_BM, PDF_CW, PDF_H - PDF_TM - PDF_BM, id="body", leftPadding=0, rightPadding=0, topPadding=0, bottomPadding=0)
        self.addPageTemplates([
            PageTemplate(id="cover", frames=[cover_frame], onPage=self._draw_cover),
            PageTemplate(id="body", frames=[body_frame], onPage=self._draw_body),
        ])

    def beforeDocument(self) -> None:
        # Reset heading bookmarks and outline state for each multiBuild pass.
        self._seq = 0
        self._seen_h1 = False

    def _draw_cover(self, canv, doc) -> None:
        canv.drawImage(self.cover_path, 0, 0, PDF_W, PDF_H, mask=None)

    def _draw_body(self, canv, doc) -> None:
        canv.saveState()
        canv.setStrokeColor(rl_colors.HexColor(CYAN))
        canv.setLineWidth(0.8)
        canv.line(PDF_LM, PDF_H - 0.62 * inch, PDF_W - PDF_RM, PDF_H - 0.62 * inch)
        canv.setFont("LibSans-Bold", 7.1)
        canv.setFillColor(rl_colors.HexColor(DEEP))
        canv.drawString(PDF_LM, PDF_H - 0.54 * inch, "QAZ // PROGRAMMING COMPENDIUM")
        canv.setFont("LibMono", 6.9)
        canv.setFillColor(rl_colors.HexColor(MUTED))
        canv.drawRightString(PDF_W - PDF_RM, PDF_H - 0.54 * inch, self.header_right)
        canv.setStrokeColor(rl_colors.HexColor(RULE))
        canv.setLineWidth(0.5)
        canv.line(PDF_LM, 0.62 * inch, PDF_W - PDF_RM, 0.62 * inch)
        canv.setFont("LibSans", 6.9)
        canv.setFillColor(rl_colors.HexColor(MUTED))
        canv.drawString(PDF_LM, 0.44 * inch, "QAZ Edition 1.0 · Research snapshot 19 December 2026")
        page_no = max(1, doc.page - 1)
        canv.setFont("LibMono-Bold", 7.2)
        canv.setFillColor(rl_colors.HexColor(DEEP))
        canv.drawRightString(PDF_W - PDF_RM, 0.44 * inch, f"QAZ // {page_no:03d}")
        canv.restoreState()

    def afterFlowable(self, flowable) -> None:
        if not isinstance(flowable, Paragraph):
            return
        sname = flowable.style.name
        level: int | None = None
        text = flowable.getPlainText()
        if self.toc_mode == "h1h2":
            if sname == "QAZH1":
                level = 0
                self._seen_h1 = True
            elif sname in ("QAZH2", "QAZH2Part"):
                level = 1 if self._seen_h1 else 0
                if text.strip().startswith("QAZ // ARCHIVE — Complete Edition"):
                    level = 0
        else:
            if sname in ("QAZH2", "QAZH2Part"):
                level = 0
        if level is None:
            return
        if not text.strip():
            return
        self._seq += 1
        key = f"h{self._seq}"
        self.canv.bookmarkPage(key)
        self.canv.addOutlineEntry(text, key, level=level, closed=False)
        self.notify("TOCEntry", (level, text, max(1, self.page - 1), key))


def render_pdf(render_md: str, meta: dict[str, Any], cover_path: Path, out_path: Path) -> None:
    ensure_pdf_fonts()
    blocks = parse_markdown(render_md)
    has_h1 = any(b["type"] == "heading" and b["level"] == 1 for b in blocks)
    S = make_pdf_styles(has_h1)
    header_right = meta["pdf_header_right"]
    doc = CompendiumDocTemplate(
        str(out_path),
        cover_path=str(cover_path),
        header_right=header_right,
        toc_mode="h1h2" if has_h1 else "h2only",
        title=f"{content.EDITION['series_title']} — {meta['label']}",
        author="QAZ Compendium Project",
        subject=meta["series_subtitle"],
        creator="QAZ Compendium builder (ReportLab)",
    )
    toc = TableOfContents()
    toc.dotsMinLevel = 0
    toc.rightColumnWidth = 34
    toc.levelStyles = [S["toc0"], S["toc1"]]
    story: list[Any] = [
        NextPageTemplate("body"),
        PageBreak(),
        Spacer(1, 10),
        Paragraph("Contents", S["toc_title"]),
        Paragraph(
            f"{content.EDITION['name']} · Compiled {content.EDITION['compiled']} · Research snapshot {content.EDITION['research_snapshot']}",
            S["toc_sub"],
        ),
        Spacer(1, 14),
        toc,
        PageBreak(),
    ]
    story.extend(pdf_flowables(blocks, S, complete=has_h1))
    doc.multiBuild(story)


# ---------------------------------------------------------------------------
# 5. DOCX generation
# ---------------------------------------------------------------------------

from docx import Document  # noqa: E402
from docx.enum.section import WD_SECTION  # noqa: E402
from docx.enum.text import WD_ALIGN_PARAGRAPH  # noqa: E402
from docx.opc.constants import RELATIONSHIP_TYPE as RT  # noqa: E402
from docx.oxml import OxmlElement  # noqa: E402
from docx.oxml.ns import qn  # noqa: E402
from docx.shared import Inches, Pt, RGBColor  # noqa: E402


def rgb(hexstr: str) -> RGBColor:
    return RGBColor.from_string(hexstr.replace("#", "").upper())

PPR_ORDER = [
    "pStyle", "keepNext", "keepLines", "pageBreakBefore", "framePr", "widowControl", "numPr",
    "suppressLineNumbers", "pBdr", "shd", "tabs", "suppressAutoHyphens", "kinsoku", "wordWrap",
    "overflowPunct", "topLinePunct", "autoSpaceDE", "autoSpaceDN", "bidi", "adjustRightInd",
    "snapToGrid", "spacing", "ind", "contextualSpacing", "mirrorIndents", "suppressOverlap", "jc",
    "textDirection", "textAlignment", "textboxTightWrap", "outlineLvl", "divId", "cnfStyle", "rPr",
    "sectPr", "pPrChange",
]
TBLPR_ORDER = [
    "tblStyle", "tblpPr", "tblOverlap", "bidiVisual", "tblStyleRowBandSize", "tblStyleColBandSize",
    "tblW", "jc", "tblCellSpacing", "tblInd", "tblBorders", "shd", "tblLayout", "tblCellMar",
    "tblLook", "tblCaption", "tblDescription", "tblPrChange",
]


def insert_ordered(parent, child, order: list[str]) -> None:
    """Insert a WordprocessingML child in schema order instead of blindly appending."""
    name = child.tag.split("}")[-1]
    priority = order.index(name) if name in order else len(order)
    for idx, existing in enumerate(list(parent)):
        ename = existing.tag.split("}")[-1]
        epriority = order.index(ename) if ename in order else len(order)
        if epriority > priority:
            parent.insert(idx, child)
            return
    parent.append(child)


def set_run_font(run, name: str, size: float | None = None, color: str | None = None, bold: bool | None = None, italic: bool | None = None) -> None:
    run.font.name = name
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.insert(0, rFonts)
    rFonts.set(qn("w:ascii"), name)
    rFonts.set(qn("w:hAnsi"), name)
    rFonts.set(qn("w:eastAsia"), name)
    if size is not None:
        run.font.size = Pt(size)
    if color is not None:
        run.font.color.rgb = rgb(color)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic


def add_hyperlink(paragraph, text: str, url: str, *, size: float, color: str = "#0B5F7A", bold: bool = False) -> None:
    part = paragraph.part
    r_id = part.relate_to(url, RT.HYPERLINK, is_external=True)
    hyperlink = OxmlElement("w:hyperlink")
    hyperlink.set(qn("r:id"), r_id)
    new_run = OxmlElement("w:r")
    rPr = OxmlElement("w:rPr")
    rFonts = OxmlElement("w:rFonts")
    rFonts.set(qn("w:ascii"), "Arial")
    rFonts.set(qn("w:hAnsi"), "Arial")
    rPr.append(rFonts)
    if bold:
        rPr.append(OxmlElement("w:b"))
    c = OxmlElement("w:color")
    c.set(qn("w:val"), color.replace("#", ""))
    rPr.append(c)
    sz = OxmlElement("w:sz")
    sz.set(qn("w:val"), str(int(round(size * 2))))
    rPr.append(sz)
    szcs = OxmlElement("w:szCs")
    szcs.set(qn("w:val"), str(int(round(size * 2))))
    rPr.append(szcs)
    u = OxmlElement("w:u")
    u.set(qn("w:val"), "single")
    rPr.append(u)
    new_run.append(rPr)
    t = OxmlElement("w:t")
    t.set(qn("xml:space"), "preserve")
    t.text = text
    new_run.append(t)
    hyperlink.append(new_run)
    paragraph._p.append(hyperlink)


def add_inline_docx(
    paragraph,
    children: list[Any],
    *,
    base_size: float = 10.5,
    base_font: str = "Georgia",
    color: str = INK,
    code_font: str = "Consolas",
    code_size: float | None = None,
    code_color: str = "#0B4F6C",
    bold_all: bool = False,
    italic_all: bool = False,
) -> None:
    bold = bold_all
    italic = italic_all
    i = 0
    while i < len(children):
        c = children[i]
        if c.type == "text":
            run = paragraph.add_run(c.content)
            set_run_font(run, base_font, base_size, color, bold=bold, italic=italic)
        elif c.type == "code_inline":
            run = paragraph.add_run(c.content)
            set_run_font(run, code_font, code_size or max(7.0, base_size - 1.0), code_color, bold=bold, italic=False)
        elif c.type == "strong_open":
            bold = True
        elif c.type == "strong_close":
            bold = bold_all
        elif c.type == "em_open":
            italic = True
        elif c.type == "em_close":
            italic = italic_all
        elif c.type == "link_open":
            url = str(c.attrGet("href") or "")
            text_parts: list[str] = []
            j = i + 1
            while j < len(children) and children[j].type != "link_close":
                if children[j].type in ("text", "code_inline"):
                    text_parts.append(children[j].content)
                j += 1
            add_hyperlink(paragraph, "".join(text_parts), url, size=base_size, bold=bold)
            i = j
        elif c.type == "softbreak":
            run = paragraph.add_run(" ")
            set_run_font(run, base_font, base_size, color)
        elif c.type == "hardbreak":
            run = paragraph.add_run()
            run.add_break()
        i += 1


def set_para_border(paragraph, *, side: str, color: str, sz: int = 8, space: int = 4) -> None:
    pPr = paragraph._p.get_or_add_pPr()
    pBdr = pPr.find(qn("w:pBdr"))
    if pBdr is None:
        pBdr = OxmlElement("w:pBdr")
        insert_ordered(pPr, pBdr, PPR_ORDER)
    border = OxmlElement(f"w:{side}")
    border.set(qn("w:val"), "single")
    border.set(qn("w:sz"), str(sz))
    border.set(qn("w:space"), str(space))
    border.set(qn("w:color"), color.replace("#", ""))
    pBdr.append(border)


def shade_paragraph(paragraph, fill: str) -> None:
    pPr = paragraph._p.get_or_add_pPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill.replace("#", ""))
    insert_ordered(pPr, shd, PPR_ORDER)


def shade_cell(cell, fill: str) -> None:
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill.replace("#", ""))
    tcPr.append(shd)


def set_cell_margins(table, top=60, start=80, bottom=60, end=80) -> None:
    tblPr = table._tbl.tblPr
    mar = OxmlElement("w:tblCellMar")
    for tag, value in (("top", top), ("left", start), ("bottom", bottom), ("right", end)):
        el = OxmlElement(f"w:{tag}")
        el.set(qn("w:w"), str(value))
        el.set(qn("w:type"), "dxa")
        mar.append(el)
    insert_ordered(tblPr, mar, TBLPR_ORDER)


def set_table_borders(table, color: str = "D5DDEA", sz: int = 4) -> None:
    tblPr = table._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), str(sz))
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), color.replace("#", ""))
        borders.append(el)
    insert_ordered(tblPr, borders, TBLPR_ORDER)


def set_table_fixed_layout(table) -> None:
    tblPr = table._tbl.tblPr
    layout = tblPr.find(qn("w:tblLayout"))
    if layout is None:
        layout = OxmlElement("w:tblLayout")
        insert_ordered(tblPr, layout, TBLPR_ORDER)
    layout.set(qn("w:type"), "fixed")


def add_page_field(paragraph, size: float = 7.5, color: str = DEEP, bold: bool = True) -> None:
    fld = OxmlElement("w:fldSimple")
    fld.set(qn("w:instr"), " PAGE ")
    run = OxmlElement("w:r")
    rPr = OxmlElement("w:rPr")
    c = OxmlElement("w:color")
    c.set(qn("w:val"), color.replace("#", ""))
    rPr.append(c)
    sz = OxmlElement("w:sz")
    sz.set(qn("w:val"), str(int(round(size * 2))))
    rPr.append(sz)
    if bold:
        rPr.append(OxmlElement("w:b"))
    run.append(rPr)
    t = OxmlElement("w:t")
    t.text = "1"
    run.append(t)
    fld.append(run)
    paragraph._p.append(fld)


def set_page_start(section, start: int = 1) -> None:
    sectPr = section._sectPr
    pgNumType = sectPr.find(qn("w:pgNumType"))
    if pgNumType is None:
        pgNumType = OxmlElement("w:pgNumType")
        successors = [
            "w:cols", "w:formProt", "w:vAlign", "w:noEndnote", "w:titlePg",
            "w:textDirection", "w:bidi", "w:rtlGutter", "w:docGrid", "w:printerSettings",
        ]
        inserted = False
        for tag in successors:
            el = sectPr.find(qn(tag))
            if el is not None:
                el.addprevious(pgNumType)
                inserted = True
                break
        if not inserted:
            sectPr.append(pgNumType)
    pgNumType.set(qn("w:start"), str(start))


def configure_docx_styles(doc) -> None:
    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Georgia"
    normal.font.size = Pt(10.5)
    normal.font.color.rgb = rgb(INK)
    normal.paragraph_format.space_after = Pt(5.5)
    normal.paragraph_format.line_spacing = 1.14
    rPr = normal.element.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.insert(0, rFonts)
    for attr in ("w:ascii", "w:hAnsi", "w:eastAsia"):
        rFonts.set(qn(attr), "Georgia")

    heading_specs = {
        1: ("Arial", 21.5, "#07101F", 0, 9),
        2: ("Arial", 14.6, DEEP, 14, 5),
        3: ("Arial", 11.6, "#10213C", 10, 3),
        4: ("Arial", 10.2, "#243150", 7, 2),
    }
    for level, (fname, size, color, before, after) in heading_specs.items():
        st = styles[f"Heading {level}"]
        st.font.name = fname
        st.font.size = Pt(size)
        st.font.bold = True
        st.font.color.rgb = rgb(color)
        st.paragraph_format.space_before = Pt(before)
        st.paragraph_format.space_after = Pt(after)
        st.paragraph_format.keep_with_next = True
        st.paragraph_format.line_spacing = 1.02
        rPr = st.element.get_or_add_rPr()
        rFonts = rPr.find(qn("w:rFonts"))
        if rFonts is None:
            rFonts = OxmlElement("w:rFonts")
            rPr.insert(0, rFonts)
        for attr in ("w:ascii", "w:hAnsi", "w:eastAsia"):
            rFonts.set(qn(attr), fname)


def docx_setup_header_footer(section, meta: dict[str, Any]) -> None:
    section.header.is_linked_to_previous = False
    section.footer.is_linked_to_previous = False
    hp = section.header.paragraphs[0]
    hp.text = ""
    hp.paragraph_format.tab_stops.add_tab_stop(Inches(6.8), alignment=2)  # right tab
    run = hp.add_run("QAZ // PROGRAMMING COMPENDIUM")
    set_run_font(run, "Arial", 7.3, DEEP, bold=True)
    run = hp.add_run("\t" + meta["pdf_header_right"])
    set_run_font(run, "Consolas", 7.0, MUTED)
    set_para_border(hp, side="bottom", color=CYAN.replace("#", ""), sz=8, space=4)
    fp = section.footer.paragraphs[0]
    fp.text = ""
    fp.paragraph_format.tab_stops.add_tab_stop(Inches(6.8), alignment=2)
    run = fp.add_run("QAZ Edition 1.0 · Research snapshot 19 December 2026")
    set_run_font(run, "Arial", 7.0, MUTED)
    run = fp.add_run("\tQAZ // PAGE ")
    set_run_font(run, "Consolas", 7.0, DEEP, bold=True)
    add_page_field(fp, size=7.2, color=DEEP, bold=True)
    set_para_border(fp, side="top", color=RULE.replace("#", ""), sz=4, space=4)


def add_docx_contents(doc, blocks: list[dict[str, Any]]) -> None:
    has_h1 = any(b["type"] == "heading" and b["level"] == 1 for b in blocks)
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(2)
    run = p.add_run("Contents")
    set_run_font(run, "Arial", 22, "#07101F", bold=True)
    p2 = doc.add_paragraph()
    p2.paragraph_format.space_after = Pt(10)
    run = p2.add_run(
        f"{content.EDITION['name']} · Compiled {content.EDITION['compiled']} · Research snapshot {content.EDITION['research_snapshot']}"
    )
    set_run_font(run, "Arial", 9, MUTED)
    for b in blocks:
        if b["type"] != "heading" or b["level"] not in (1, 2):
            continue
        level = b["level"]
        if has_h1:
            if level == 1:
                depth = 0
            else:
                depth = 1
        else:
            if level != 2:
                continue
            depth = 0
        text = plain_inline(b["children"]).strip()
        tp = doc.add_paragraph()
        tp.paragraph_format.left_indent = Inches(0.0 if depth == 0 else 0.22)
        tp.paragraph_format.space_before = Pt(6 if depth == 0 else 0)
        tp.paragraph_format.space_after = Pt(1)
        tp.paragraph_format.line_spacing = 1.04
        run = tp.add_run(text)
        if depth == 0:
            set_run_font(run, "Arial", 10.3, "#07101F", bold=True)
        else:
            set_run_font(run, "Arial", 9.2, "#243150")


def docx_table(doc, header: list[list[Any]], rows: list[list[list[Any]]]) -> None:
    ncols = max([len(header)] + [len(r) for r in rows] + [1])
    has_header = any(header)
    norm_rows = [list(r) + [[] for _ in range(ncols - len(r))] for r in rows]
    norm_header = list(header) + [[] for _ in range(ncols - len(header))] if has_header else []
    table = doc.add_table(rows=(1 if has_header else 0) + len(norm_rows), cols=ncols)
    table.autofit = False
    set_table_fixed_layout(table)
    set_table_borders(table)
    set_cell_margins(table)
    widths_pt = compute_col_widths(norm_header, norm_rows, 6.8 * 72)
    widths_in = [w / 72.0 for w in widths_pt]
    for c_idx, width in enumerate(widths_in):
        table.columns[c_idx].width = Inches(width)
    all_rows: list[tuple[list[list[Any]], bool, int]] = []
    if has_header:
        all_rows.append((norm_header, True, 0))
    for i, r in enumerate(norm_rows):
        all_rows.append((r, False, i + 1))
    for r_idx, (cells, is_head, body_idx) in enumerate(all_rows):
        row = table.rows[r_idx]
        trPr = row._tr.get_or_add_trPr()
        if is_head:
            trPr.append(OxmlElement("w:tblHeader"))
        for c_idx in range(ncols):
            cell = row.cells[c_idx]
            cell.width = Inches(widths_in[c_idx])
            if is_head:
                shade_cell(cell, "#0F1E38")
            elif body_idx % 2 == 0:
                shade_cell(cell, PANEL_LIGHT)
            p = cell.paragraphs[0]
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.line_spacing = 1.02
            children = cells[c_idx] if c_idx < len(cells) else []
            if is_head:
                add_inline_docx(p, children, base_size=8.1, base_font="Arial", color="#FFFFFF", code_size=7.4, code_color="#BFEAFF", bold_all=True)
            else:
                add_inline_docx(p, children, base_size=8.3, base_font="Arial", color=INK, code_size=7.6)
    # small spacer paragraph after table
    sp = doc.add_paragraph()
    sp.paragraph_format.space_before = Pt(0)
    sp.paragraph_format.space_after = Pt(2)
    sp.paragraph_format.line_spacing = 0.7
    r = sp.add_run("")
    set_run_font(r, "Arial", 3)


def docx_list(doc, block: dict[str, Any], depth: int = 0) -> None:
    for idx, item_blocks in enumerate(block["items"]):
        bullet = f"{block['start'] + idx}." if block["ordered"] else ("•" if depth % 2 == 0 else "–")
        first = True
        for sub in item_blocks:
            if sub["type"] == "paragraph" and first:
                p = doc.add_paragraph()
                p.paragraph_format.left_indent = Inches(0.30 + depth * 0.24)
                p.paragraph_format.first_line_indent = Inches(-0.22)
                p.paragraph_format.space_after = Pt(2.6)
                p.paragraph_format.line_spacing = 1.12
                run = p.add_run(bullet + "  ")
                set_run_font(run, "Arial", 9.6, DEEP, bold=True)
                add_inline_docx(p, sub["children"], base_size=10.5)
                first = False
            elif sub["type"] == "paragraph":
                p = doc.add_paragraph()
                p.paragraph_format.left_indent = Inches(0.30 + depth * 0.24)
                p.paragraph_format.space_after = Pt(2.6)
                add_inline_docx(p, sub["children"], base_size=10.5)
                first = False
            elif sub["type"] == "list":
                docx_list(doc, sub, depth + 1)
                first = False
            elif sub["type"] == "blockquote":
                docx_callout(doc, sub)
                first = False
            elif sub["type"] == "code":
                docx_code(doc, sub)
                first = False


def docx_callout(doc, block: dict[str, Any]) -> None:
    plain = plain_blocks(block["blocks"])
    pal = callout_palette(plain)
    for sub in block["blocks"]:
        if sub["type"] == "paragraph":
            p = doc.add_paragraph()
            p.paragraph_format.left_indent = Inches(0.12)
            p.paragraph_format.right_indent = Inches(0.04)
            p.paragraph_format.space_before = Pt(5)
            p.paragraph_format.space_after = Pt(7)
            p.paragraph_format.line_spacing = 1.10
            p.paragraph_format.keep_together = True
            shade_paragraph(p, pal["fill"])
            set_para_border(p, side="left", color=pal["accent"].replace("#", ""), sz=24, space=7)
            add_inline_docx(
                p, sub["children"], base_size=9.6, base_font="Arial", color=INK,
                code_font="Consolas", code_size=8.7, code_color=pal["dark"],
            )
        elif sub["type"] == "list":
            for item in sub["items"]:
                for b in item:
                    if b["type"] == "paragraph":
                        p = doc.add_paragraph()
                        p.paragraph_format.left_indent = Inches(0.24)
                        p.paragraph_format.space_before = Pt(2)
                        p.paragraph_format.space_after = Pt(4)
                        shade_paragraph(p, pal["fill"])
                        set_para_border(p, side="left", color=pal["accent"].replace("#", ""), sz=24, space=7)
                        add_inline_docx(p, b["children"], base_size=9.6, base_font="Arial", color=INK)


def docx_code(doc, block: dict[str, Any]) -> None:
    info = block["info"].split()[0] if block["info"] else ""
    if info:
        p = doc.add_paragraph()
        p.paragraph_format.space_before = Pt(4)
        p.paragraph_format.space_after = Pt(1)
        p.paragraph_format.keep_with_next = True
        run = p.add_run(info.upper())
        set_run_font(run, "Consolas", 7.2, CYAN_DARK, bold=True)
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Inches(0.10)
    p.paragraph_format.right_indent = Inches(0.04)
    p.paragraph_format.space_before = Pt(1)
    p.paragraph_format.space_after = Pt(9)
    p.paragraph_format.line_spacing = 1.0
    p.paragraph_format.keep_together = True
    shade_paragraph(p, "#0B1324")
    set_para_border(p, side="left", color=CYAN.replace("#", ""), sz=22, space=7)
    lines = wrap_code_lines(block["text"], max_chars=96)
    for idx, line in enumerate(lines):
        run = p.add_run(line)
        set_run_font(run, "Consolas", 7.9, "#E9EFFC")
        if idx < len(lines) - 1:
            run.add_break()


def docx_hr(doc) -> None:
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(3)
    p.paragraph_format.space_after = Pt(5)
    p.paragraph_format.line_spacing = 0.5
    run = p.add_run("")
    set_run_font(run, "Arial", 2)
    set_para_border(p, side="bottom", color=RULE.replace("#", ""), sz=6, space=1)


def render_docx(render_md: str, meta: dict[str, Any], cover_path: Path, out_path: Path) -> None:
    blocks = parse_markdown(render_md)
    doc = Document()
    configure_docx_styles(doc)
    doc.core_properties.title = f"{content.EDITION['series_title']} — {meta['label']}"
    doc.core_properties.author = "QAZ Compendium Project"
    doc.core_properties.subject = meta["series_subtitle"]
    doc.core_properties.comments = (
        "QAZ Edition 1.0. Compiled 22 December 2026 from Source Edition 1.0 "
        "(research snapshot 19 December 2026)."
    )

    # Section 1: cover
    sec1 = doc.sections[0]
    sec1.page_width = Inches(8.5)
    sec1.page_height = Inches(11)
    sec1.left_margin = sec1.right_margin = Inches(0.8)
    sec1.top_margin = sec1.bottom_margin = Inches(0.8)
    sec1.header_distance = Inches(0.3)
    sec1.footer_distance = Inches(0.3)
    # make sure cover section has empty header/footer
    sec1.header.is_linked_to_previous = False
    sec1.footer.is_linked_to_previous = False
    doc.add_picture(str(cover_path), width=Inches(6.9))

    # Section 2: body with running header/footer; restart page numbering at 1
    sec2 = doc.add_section(WD_SECTION.NEW_PAGE)
    sec2.page_width = Inches(8.5)
    sec2.page_height = Inches(11)
    sec2.left_margin = sec2.right_margin = Inches(0.85)
    sec2.top_margin = Inches(0.9)
    sec2.bottom_margin = Inches(0.8)
    sec2.header_distance = Inches(0.4)
    sec2.footer_distance = Inches(0.35)
    set_page_start(sec2, 1)
    docx_setup_header_footer(sec2, meta)

    add_docx_contents(doc, blocks)
    doc.add_page_break()

    just_broke = True
    for block in blocks:
        typ = block["type"]
        if typ == "heading":
            level = min(block["level"], 4)
            text = plain_inline(block["children"]).strip()
            is_volume = level == 1 and text.upper().startswith("VOLUME ")
            is_part = level == 2 and text.upper().startswith("PART ")
            if (is_volume or is_part) and not just_broke:
                doc.add_page_break()
                just_broke = True
            p = doc.add_paragraph(style=f"Heading {level}")
            p.paragraph_format.keep_with_next = True
            if is_volume:
                add_inline_docx(p, block["children"], base_size=21.5, base_font="Arial", color="#07101F", code_font="Consolas", code_size=19.0, code_color=DEEP, bold_all=True)
                set_para_border(p, side="bottom", color=CYAN.replace("#", ""), sz=14, space=4)
            elif is_part:
                add_inline_docx(p, block["children"], base_size=18.5, base_font="Arial", color="#07101F", code_font="Consolas", code_size=16.0, code_color=DEEP, bold_all=True)
                set_para_border(p, side="bottom", color=AMBER.replace("#", ""), sz=14, space=4)
            elif level == 2:
                add_inline_docx(p, block["children"], base_size=14.6, base_font="Arial", color=DEEP, code_font="Consolas", code_size=12.8, code_color=DEEP, bold_all=True)
            elif level == 3:
                add_inline_docx(p, block["children"], base_size=11.6, base_font="Arial", color="#10213C", code_font="Consolas", code_size=10.4, code_color=DEEP, bold_all=True)
            else:
                add_inline_docx(p, block["children"], base_size=10.2, base_font="Arial", color="#243150", code_font="Consolas", code_size=9.2, code_color=DEEP, bold_all=True)
            just_broke = False
        elif typ == "paragraph":
            p = doc.add_paragraph()
            add_inline_docx(p, block["children"], base_size=10.5)
            just_broke = False
        elif typ == "list":
            docx_list(doc, block)
            just_broke = False
        elif typ == "table":
            docx_table(doc, block["header"], block["rows"])
            just_broke = False
        elif typ == "code":
            docx_code(doc, block)
            just_broke = False
        elif typ == "blockquote":
            docx_callout(doc, block)
            just_broke = False
        elif typ == "hr":
            docx_hr(doc)
            just_broke = False

    doc.save(str(out_path))


# ---------------------------------------------------------------------------
# 6. Manifest, checksums, ZIP, validation
# ---------------------------------------------------------------------------


def validate_markdown(editions: dict[str, dict[str, Any]]) -> dict[str, Any]:
    report: dict[str, Any] = {"volumes": {}, "checks": {}}
    marker_counts: dict[str, int] = {}
    for key in ("v1", "v2", "v3", "complete"):
        md = editions[key]["full_md"]
        marker_counts[key] = md.count("> **QAZ //")
    v1 = editions["v1"]["full_md"]
    v2 = editions["v2"]["full_md"]
    v3 = editions["v3"]["full_md"]
    checks = {
        "v1_bad_pg_link_absent": not re.search(r"https://www\.postgresql\.org/docs/current/sql-select\.htm(?!l)", v1),
        "v1_source_use_map_present": "### QAZ source-use map" in v1,
        "v1_r11_cited_in_body": "[R11]" in v1.split("## 9. How Volume One fits", 1)[0],
        "v2_cover_title_correct": "## Volume II — Universal Programming Structure & Execution Atlas" in v2,
        "v2_old_wrong_title_absent": "PROGRAMMING LANGUAGE BIBLIOGRAPHY COMPENDIUM\n## Volume Two" not in v2,
        "v2_go_import_present": 'import "fmt"' in v2,
        "v2_pragma_note_present": "#pragma once` is widely supported but is not part of the ISO C++ standard" in v2,
        "v2_diagnostic_table_present": "### Nine-language diagnostic clues" in v2,
        "v3_kotlin_citation_fixed": "blocking a thread [R11]." in v3 and "blocking a thread [R16]." not in v3,
        "v3_go_citation_fixed": "shared access [R10]." in v3 and "shared access [R17]." not in v3,
        "v3_no_duplicate_r16_r17_entries": "**[R16]" not in v3 and "**[R17]" not in v3,
        "v3_owasp_link_correct": "https://owasp.org/Top10/" in v3 and "https://owasp.org/projects/Top-ten" not in v3,
        "complete_contains_all": all(
            token in editions["complete"]["full_md"]
            for token in (
                "VOLUME I — Language Landscape, Execution Order, and Name Resolution",
                "VOLUME II — Universal Programming Structure & Execution Atlas",
                "VOLUME III — The Complete Programming, Computer Science & Secure Software Engineering Compendium",
            )
        ),
    }
    checks["v3_existing_bib_sections_preserved"] = "### E. Security, secure development, and supply chain" in v3 and "### G. Series cross-references and existing learning materials" in v3
    report["checks"] = checks
    report["marker_counts"] = marker_counts
    report["frames"] = {k: editions[k]["stats"] for k in ("v1", "v2", "v3")}
    report["complete_heading_count"] = sum(
        1 for line in editions["complete"]["full_md"].splitlines() if line.startswith("## ") or line.startswith("# ")
    )
    if not all(checks.values()):
        failed = [k for k, ok in checks.items() if not ok]
        raise AssertionError(f"Markdown validation failed: {failed}")
    if editions["v1"]["stats"]["frames"] != 9 or editions["v2"]["stats"]["frames"] != 21 or editions["v3"]["stats"]["frames"] != 20:
        raise AssertionError("Unexpected chapter frame count")
    return report


def pdf_page_count(path: Path) -> int:
    from pypdf import PdfReader

    return len(PdfReader(str(path)).pages)


def build_manifest(outputs: list[dict[str, Any]], validation: dict[str, Any]) -> dict[str, Any]:
    source_files = []
    for p in sorted(SRC.rglob("*.md")):
        source_files.append({"file": str(p.relative_to(PKG)), "bytes": p.stat().st_size, "sha256": sha256_file(p)})
    return {
        "title": content.EDITION["series_title"],
        "edition": content.EDITION["name"],
        "compiled": content.EDITION["compiled"],
        "research_snapshot": content.EDITION["research_snapshot"],
        "source_edition": content.EDITION["source_edition"],
        "voice_source": "qaz_academy/docs/QAZ_4_0_PERSONA_CHARTER.md",
        "method_sources": [
            "qaz_academy/docs/QAZ_ACADEMY_CHARTER.md",
            "qaz_academy/docs/QAZ_KNOWLEDGE_MASTERY_MATRIX.md",
            "qaz_academy/docs/QAZ_RESEARCH_ENGINE.md",
        ],
        "source_files": source_files,
        "outputs": outputs,
        "validation": validation,
    }


def write_checksums(paths: list[Path], out_path: Path) -> None:
    lines = []
    for p in paths:
        if p.name in ("SHA256SUMS.txt",) or p.suffix == ".zip":
            continue
        rel = p.relative_to(PKG)
        lines.append(f"{sha256_file(p)}  {rel.as_posix()}")
    out_path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def make_zip(zip_path: Path) -> None:
    include: list[Path] = []
    for pattern in ("*.md", "*.docx", "*.pdf", "manifest.json", "SHA256SUMS.txt", "build_compendium.py", "edition_content.py"):
        include.extend(sorted(PKG.glob(pattern)))
    for p in sorted(SRC.rglob("*")):
        if p.is_file():
            include.append(p)
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as zf:
        for p in include:
            if p.name == zip_path.name:
                continue
            zf.write(p, p.relative_to(PKG).as_posix())


def main() -> int:
    parser = argparse.ArgumentParser(description="Build the QAZ Edition programming compendium.")
    parser.add_argument("--md-only", action="store_true", help="Compose Markdown only; skip DOCX, PDF, manifest, and ZIP.")
    args = parser.parse_args()

    if not FONT_DIR.exists():
        raise SystemExit(f"Liberation fonts not found at {FONT_DIR}")

    editions = compose_all()
    md_paths = write_markdown(editions)
    validation = validate_markdown(editions)
    print("Markdown composed and validated.")
    for key, ed in editions.items():
        print(f"  {key}: {md_paths[key].name} ({md_paths[key].stat().st_size} bytes)")
    if args.md_only:
        shutil.rmtree(ASSETS, ignore_errors=True)
        return 0

    outputs: list[dict[str, Any]] = []
    # Cover images
    for key, ed in editions.items():
        meta = ed["meta"]
        cover = ASSETS / f"cover_{key}.png"
        make_cover(meta, ed["complete"], cover)
        meta["cover_path"] = cover
        meta["pdf_header_right"] = {
            "v1": "VOLUME I · QAZ EDITION",
            "v2": "VOLUME II · QAZ EDITION",
            "v3": "VOLUME III · QAZ EDITION",
            "complete": "COMPLETE EDITION · VOLUMES I–III",
        }[key]

    for key in ("v1", "v2", "v3", "complete"):
        ed = editions[key]
        meta = ed["meta"]
        stem = meta["output_stem"]
        md_path = PKG / f"{stem}.md"
        docx_path = PKG / f"{stem}.docx"
        pdf_path = PKG / f"{stem}.pdf"
        print(f"Rendering {key}: DOCX...")
        render_docx(ed["render_md"], meta, meta["cover_path"], docx_path)
        print(f"Rendering {key}: PDF...")
        render_pdf(ed["render_md"], meta, meta["cover_path"], pdf_path)
        pages = pdf_page_count(pdf_path)
        ed["pages"] = pages
        for fmt, path in (("markdown", md_path), ("docx", docx_path), ("pdf", pdf_path)):
            outputs.append({
                "id": key,
                "label": meta["label"],
                "title": meta["title"],
                "format": fmt,
                "file": path.name,
                "bytes": path.stat().st_size,
                "sha256": sha256_file(path),
                **({"pages": pages} if fmt == "pdf" else {}),
            })
        print(f"  {key}: PDF {pages} pages, DOCX {docx_path.stat().st_size} bytes")

    manifest = build_manifest(outputs, validation)
    manifest_path = PKG / "manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    checksum_targets = [PKG / f"{editions[k]['meta']['output_stem']}.{ext}" for k in ("v1", "v2", "v3", "complete") for ext in ("md", "docx", "pdf")]
    checksum_targets += [manifest_path, Path(__file__).resolve(), PKG / "edition_content.py"]
    for optional in ("README.md", "EDITORIAL_RECORD.md"):
        optional_path = PKG / optional
        if optional_path.exists():
            checksum_targets.append(optional_path)
    write_checksums(checksum_targets, PKG / "SHA256SUMS.txt")

    # README and EDITORIAL_RECORD are kept as source Markdown and included in the ZIP.
    make_zip(PKG / "QAZ_Programming_Compendium_QAZ_Edition.zip")
    shutil.rmtree(ASSETS, ignore_errors=True)
    print("Build complete.")
    for out in outputs:
        extra = f", {out['pages']} pages" if "pages" in out else ""
        print(f"  {out['file']} — {out['bytes']} bytes{extra}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
