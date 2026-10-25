"""Boot frames, built rather than nudged.

The complaint about the old splash art was exact and fixable: offset, unstable,
blurry. All three are symptoms of the same thing — pixels chosen by eye at a
fractional scale. This file removes the eye:

* every coordinate is an integer, computed from the canvas size;
* every glyph is drawn from the 5x7 bitmap font at an integer scale;
* text is centred with ``(width - text_width) // 2``, so the offset cannot drift
  between frames;
* frames differ only in the values the boot actually advances (progress, stage,
  prompt), never in layout.

The output is a PNG written with zlib and struct, so it needs no imaging library
and produces byte-identical files on every run. That is what makes "stable"
checkable instead of a feeling.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import struct
import zlib
from dataclasses import dataclass, field
from pathlib import Path

from .font import GLYPH_HEIGHT, GLYPH_WIDTH, SPACING, text_height, text_width

RGB = tuple[int, int, int]

#: Prismatic guild palette. Deliberately few colours: a boot screen is chrome.
INK: RGB = (10, 7, 16)
INK_HIGH: RGB = (22, 16, 34)
PAPER: RGB = (238, 232, 245)
DIM: RGB = (120, 108, 138)
PRISM: tuple[RGB, ...] = (
    (255, 138, 214),  # magenta
    (196, 148, 255),  # violet
    (130, 196, 255),  # ice
    (126, 244, 220),  # mint
    (255, 196, 138),  # amber
)


def _chunk(kind: bytes, payload: bytes) -> bytes:
    return (struct.pack(">I", len(payload)) + kind + payload
            + struct.pack(">I", zlib.crc32(kind + payload) & 0xFFFFFFFF))


class Canvas:
    """An RGB pixel buffer with integer-only drawing."""

    def __init__(self, width: int, height: int, background: RGB = INK) -> None:
        if width < 1 or height < 1:
            raise ValueError("canvas needs a positive size")
        self.width = width
        self.height = height
        self.pixels = bytearray(bytes(background) * (width * height))

    # ------------------------------------------------------------- primitives
    def put(self, x: int, y: int, colour: RGB) -> None:
        if 0 <= x < self.width and 0 <= y < self.height:
            offset = (y * self.width + x) * 3
            self.pixels[offset:offset + 3] = bytes(colour)

    def rect(self, x: int, y: int, width: int, height: int, colour: RGB) -> None:
        x0, y0 = max(0, x), max(0, y)
        x1, y1 = min(self.width, x + width), min(self.height, y + height)
        if x1 <= x0 or y1 <= y0:
            return
        row = bytes(colour) * (x1 - x0)
        for row_index in range(y0, y1):
            offset = (row_index * self.width + x0) * 3
            self.pixels[offset:offset + len(row)] = row

    def frame(self, x: int, y: int, width: int, height: int, colour: RGB, *, thickness: int = 1) -> None:
        self.rect(x, y, width, thickness, colour)
        self.rect(x, y + height - thickness, width, thickness, colour)
        self.rect(x, y, thickness, height, colour)
        self.rect(x + width - thickness, y, thickness, height, colour)

    def line(self, x0: int, y0: int, x1: int, y1: int, colour: RGB, *, thickness: int = 1) -> None:
        """Bresenham; no antialiasing, so a diagonal is a stair, not a smear."""
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        error = dx + dy
        while True:
            if thickness <= 1:
                self.put(x0, y0, colour)
            else:
                self.rect(x0, y0, thickness, thickness, colour)
            if x0 == x1 and y0 == y1:
                break
            doubled = 2 * error
            if doubled >= dy:
                error += dy
                x0 += sx
            if doubled <= dx:
                error += dx
                y0 += sy

    # ------------------------------------------------------------------ text
    def text(self, value: str, x: int, y: int, *, scale: int = 2, colour: RGB = PAPER,
             spacing: int = SPACING) -> int:
        """Draw text at an integer scale; returns the x after the last glyph."""
        if scale < 1:
            raise ValueError("scale must be a positive integer")
        cursor = x
        for ch in value:
            rows = _glyph(ch)
            for row_index, row in enumerate(rows):
                for col_index, mark in enumerate(row):
                    if mark != "#":
                        continue
                    self.rect(cursor + col_index * scale, y + row_index * scale,
                              scale, scale, colour)
            cursor += (GLYPH_WIDTH + spacing) * scale
        return cursor

    def centred_text(self, value: str, y: int, *, scale: int = 2, colour: RGB = PAPER,
                     spacing: int = SPACING) -> int:
        """Centre exactly: integer division, so every frame lands identically."""
        width = text_width_spaced(value, scale, spacing)
        x = (self.width - width) // 2
        self.text(value, x, y, scale=scale, colour=colour, spacing=spacing)
        return x

    # ------------------------------------------------------------------- png
    def png(self) -> bytes:
        raw = bytearray()
        stride = self.width * 3
        for row in range(self.height):
            raw.append(0)  # filter: none, so no filter maths can shift a pixel
            start = row * stride
            raw.extend(self.pixels[start:start + stride])
        header = struct.pack(">IIBBBBB", self.width, self.height, 8, 2, 0, 0, 0)
        return (b"\x89PNG\r\n\x1a\n"
                + _chunk(b"IHDR", header)
                + _chunk(b"IDAT", zlib.compress(bytes(raw), 9))
                + _chunk(b"IEND", b""))

    def save(self, path: Path) -> str:
        data = self.png()
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
        return hashlib.sha256(data).hexdigest()


def _glyph(ch: str) -> tuple[str, ...]:
    from .font import glyph

    return glyph(ch)


def text_width_spaced(value: str, scale: int, spacing: int) -> int:
    if not value:
        return 0
    return (len(value) * (GLYPH_WIDTH + spacing) - spacing) * scale


@dataclass(frozen=True)
class BootSpec:
    """Everything about the screen that must not change between frames."""

    width: int = 1280
    height: int = 720
    title: str = "STITCHREAPEROS"
    subtitle: str = "GUILD KERNEL"
    version: str = "v0.1.0"
    stages: tuple[str, ...] = ("FIRMWARE", "KERNEL", "VFS", "SESSION", "SHELL")
    log_lines: tuple[str, ...] = (
        "mount /dev/stitch0      ok",
        "load  guild.vfs         ok",
        "start vera.bishop       ok",
        "open  session/reaper    ok",
    )
    margin: int = 64
    bar_width: int = 720
    bar_height: int = 14
    scanlines: bool = True

    def scaled(self, base: int) -> int:
        """Scale a design value by height, rounded down, never fractional."""
        return max(1, base * self.height // 720)

    @property
    def bar_w(self) -> int:
        """The bar clamped to the safe area, so small canvases still work."""
        return max(160, min(self.bar_width, self.width - 2 * self.margin))

    def check(self) -> None:
        """Layout invariants that would otherwise drift silently."""
        if self.width < 640 or self.height < 360:
            raise ValueError("boot screen smaller than 640x360 stops being legible")
        title_scale = self.scaled(10)
        if text_width_spaced(self.title, title_scale, SPACING) > self.width - 2 * self.margin:
            raise ValueError("title does not fit; lower the scale or shorten the title")
        stage_scale = self.scaled(2)
        stages = "   ".join(f"{index + 1} {name}" for index, name in enumerate(self.stages))
        if text_width_spaced(stages, stage_scale, SPACING) > self.width - 2 * self.margin:
            raise ValueError("stage line does not fit; shorten the stage names")
        if self.bar_w >= self.width - 2 * self.margin + 1:
            raise ValueError("progress bar is wider than the safe area")


@dataclass
class Frame:
    index: int
    progress: float
    stage: int
    prompt_visible: bool
    path: Path
    sha256: str


@dataclass
class Build:
    out_dir: Path
    spec: BootSpec
    frames: list[Frame] = field(default_factory=list)

    def manifest(self) -> dict:
        return {
            "generator": "stitchreaperos.boot.frames",
            "spec": {
                "width": self.spec.width,
                "height": self.spec.height,
                "title": self.spec.title,
                "subtitle": self.spec.subtitle,
                "version": self.spec.version,
                "stages": list(self.spec.stages),
                "scanlines": self.spec.scanlines,
            },
            "frames": [
                {
                    "index": frame.index,
                    "file": frame.path.name,
                    "progress": round(frame.progress, 4),
                    "stage": frame.stage,
                    "prompt_visible": frame.prompt_visible,
                    "sha256": frame.sha256,
                }
                for frame in self.frames
            ],
        }


def render(spec: BootSpec, progress: float, stage: int, prompt_visible: bool) -> Canvas:
    """Draw one frame. Layout is identical across frames by construction."""
    spec.check()
    canvas = Canvas(spec.width, spec.height, INK)
    margin = spec.margin
    title_scale = spec.scaled(10)
    subtitle_scale = spec.scaled(2)

    # Backdrop: one flat ink wash. No mid-screen band, because a horizontal
    # seam behind the title reads as a printing error rather than as depth.
    canvas.rect(0, 0, spec.width, spec.height, INK)

    # Prism rails: fixed positions, never scaled per frame.
    rail = spec.scaled(3)
    segments = len(PRISM)
    seg_width = spec.width // segments
    for index, colour in enumerate(PRISM):
        x = index * seg_width
        canvas.rect(x, 0, seg_width if index < segments - 1 else spec.width - x, rail, colour)
        canvas.rect(x, spec.height - rail, seg_width if index < segments - 1 else spec.width - x,
                    rail, colour)

    # Sigil: a stitched diamond above the title. Integer vertices only, and one
    # pixel of stroke per offset so the outline stays 1px at every size.
    centre_x = spec.width // 2
    sigil_h = spec.scaled(84)
    sigil_top = spec.height * 16 // 100
    half = sigil_h // 2
    stroke = spec.scaled(2)
    for offset in range(half):
        colour = PRISM[(offset * len(PRISM)) // half]
        for thickness in range(stroke):
            canvas.rect(centre_x - offset, sigil_top + offset + thickness, stroke, stroke, colour)
            canvas.rect(centre_x + offset, sigil_top + offset + thickness, stroke, stroke, colour)
            canvas.rect(centre_x - offset, sigil_top + 2 * half - offset + thickness, stroke, stroke, colour)
            canvas.rect(centre_x + offset, sigil_top + 2 * half - offset + thickness, stroke, stroke, colour)

    # Title and subtitle: centred by integer division.
    title_y = sigil_top + 2 * half + spec.scaled(34)
    canvas.centred_text(spec.title, title_y, scale=title_scale, colour=PAPER)
    subtitle_y = title_y + text_height(title_scale) + spec.scaled(16)
    canvas.centred_text(spec.subtitle, subtitle_y, scale=subtitle_scale, colour=DIM)

    # A thin prism rule closes the wordmark and gives the lower half a frame.
    rule_y = subtitle_y + text_height(subtitle_scale) + spec.scaled(20)
    rule_w = spec.bar_w
    rule_x = (spec.width - rule_w) // 2
    segments_rule = len(PRISM)
    for index in range(segments_rule):
        x0 = rule_x + index * rule_w // segments_rule
        x1 = rule_x + (index + 1) * rule_w // segments_rule
        canvas.rect(x0, rule_y, x1 - x0, max(1, spec.scaled(1)), PRISM[index])

    # Stage line: the current stage is PAPER, finished ones are mint, the rest DIM.
    stage_scale = spec.scaled(2)
    stage_y = rule_y + spec.scaled(26)
    labels = [f"{index + 1} {name}" for index, name in enumerate(spec.stages)]
    joined = "   ".join(labels)
    label_width = text_width_spaced(joined, stage_scale, SPACING)
    cursor = (spec.width - label_width) // 2
    for index, label in enumerate(labels):
        if index < stage:
            colour = PRISM[3]
        elif index == stage:
            colour = PAPER
        else:
            colour = DIM
        canvas.text(label, cursor, stage_y, scale=stage_scale, colour=colour)
        cursor += (len(label) * (GLYPH_WIDTH + SPACING)) * stage_scale + 3 * stage_scale

    # Progress bar: border first, then whole blocks only. A partially drawn
    # cell would be the beginning of a rounded, blurry edge.
    bar_x = (spec.width - spec.bar_w) // 2
    bar_y = stage_y + text_height(stage_scale) + spec.scaled(24)
    thickness = spec.scaled(2)
    canvas.frame(bar_x, bar_y, spec.bar_w, spec.bar_height, DIM, thickness=thickness)
    inner_x = bar_x + thickness
    inner_w = spec.bar_w - 2 * thickness
    inner_h = spec.bar_height - 2 * thickness
    cells = 48
    clamped = max(0.0, min(1.0, progress))
    # Proportional cell edges: the last cell ends exactly on the inner border,
    # so a full bar has no seam and no leftover gap at 100%.
    filled = int(clamped * cells)
    for cell in range(filled):
        x0 = inner_x + cell * inner_w // cells
        x1 = inner_x + (cell + 1) * inner_w // cells
        colour = PRISM[cell * len(PRISM) // cells]
        canvas.rect(x0, bar_y + thickness, x1 - x0, inner_h, colour)

    # Percent, right-aligned to the bar so it cannot jitter as digits change.
    percent = f"{int(clamped * 100):3d}%"
    percent_scale = spec.scaled(2)
    percent_x = bar_x + spec.bar_w - text_width_spaced(percent, percent_scale, SPACING)
    canvas.text(percent, percent_x, bar_y + spec.bar_height + spec.scaled(14),
                scale=percent_scale, colour=DIM)

    # Boot log: the part that makes it read as a bootloader rather than a title
    # card. Lines appear in order, left-anchored to the bar, never re-centred,
    # so the block cannot shift as it grows.
    log_scale = spec.scaled(2)
    log_y = bar_y + spec.bar_height + spec.scaled(64)
    revealed = int(clamped * (len(spec.log_lines) + 1))
    for index, line in enumerate(spec.log_lines[:revealed]):
        colour = PRISM[3] if index < revealed - 1 else PAPER
        canvas.text(line, bar_x, log_y + index * (text_height(log_scale) + spec.scaled(10)),
                    scale=log_scale, colour=colour)

    # Footer: version on the left, prompt on the right, both at fixed anchors.
    footer_y = spec.height - spec.scaled(52)
    canvas.text(spec.version.upper(), margin, footer_y, scale=spec.scaled(2), colour=DIM)
    if prompt_visible:
        prompt = "PRESS ANY KEY"
        prompt_scale = spec.scaled(2)
        canvas.text(prompt, spec.width - margin - text_width_spaced(prompt, prompt_scale, SPACING),
                    footer_y, scale=prompt_scale, colour=PRISM[0])

    if spec.scanlines:
        # One row in four, darkened by a fixed amount. Applied last so it cannot
        # move anything, and computed as integer arithmetic per channel.
        for row in range(0, spec.height, 4):
            offset = row * spec.width * 3
            span = canvas.pixels[offset:offset + spec.width * 3]
            for index in range(0, len(span), 3):
                span[index] = span[index] * 7 // 8
                span[index + 1] = span[index + 1] * 7 // 8
                span[index + 2] = span[index + 2] * 7 // 8
            canvas.pixels[offset:offset + spec.width * 3] = span

    return canvas


def build(out_dir: Path, *, spec: BootSpec | None = None, frames: int = 16) -> Build:
    """Write every frame plus manifest.json. Deterministic: same input, same bytes."""
    spec = spec or BootSpec()
    spec.check()
    out_dir.mkdir(parents=True, exist_ok=True)
    result = Build(out_dir=out_dir, spec=spec)
    for index in range(frames):
        progress = 1.0 if frames == 1 else index / (frames - 1)
        stage = min(len(spec.stages) - 1, int(progress * len(spec.stages)))
        prompt = progress >= 1.0
        canvas = render(spec, progress, stage, prompt)
        path = out_dir / f"boot_{index:03d}.png"
        digest = canvas.save(path)
        result.frames.append(Frame(index, progress, stage, prompt, path, digest))
    manifest = result.manifest()
    (out_dir / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    return result


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="stitch-boot", description="Build the boot splash frames.")
    parser.add_argument("--out", default="deliverables/stitchreaperos/boot")
    parser.add_argument("--frames", type=int, default=16)
    parser.add_argument("--width", type=int, default=1280)
    parser.add_argument("--height", type=int, default=720)
    parser.add_argument("--title", default="STITCHREAPEROS")
    parser.add_argument("--no-scanlines", action="store_true")
    args = parser.parse_args(argv)

    spec = BootSpec(width=args.width, height=args.height, title=args.title,
                    scanlines=not args.no_scanlines)
    result = build(Path(args.out), spec=spec, frames=args.frames)
    print(f"{len(result.frames)} frames at {spec.width}x{spec.height} -> {result.out_dir}")
    print(f"manifest: {result.out_dir / 'manifest.json'}")
    first = result.frames[0]
    print(f"first frame sha256 {first.sha256[:16]}  last {result.frames[-1].sha256[:16]}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
