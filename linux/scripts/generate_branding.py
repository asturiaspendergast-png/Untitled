#!/usr/bin/env python3
"""Generate the StitchReaperOS Linux brand images.

The generated PNGs are committed so the image build does not depend on Pillow.
Run this only when the brand art intentionally changes.
"""

from __future__ import annotations

import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
BRAND = ROOT / "branding"
FONT_ROOTS = (Path("/usr/share/fonts/truetype/dejavu"), Path("/usr/share/fonts"))

BG_TOP = (2, 5, 7)
BG_BOTTOM = (6, 13, 21)
CYAN = (77, 230, 224)
ICE = (164, 247, 255)
GOLD = (217, 182, 115)
SILVER = (207, 225, 230)
MUTED = (111, 141, 151)


def font(name: str, size: int) -> ImageFont.FreeTypeFont:
    for root in FONT_ROOTS:
        candidate = root / name
        if candidate.is_file():
            return ImageFont.truetype(str(candidate), size)
    for candidate in Path(sys.prefix).glob(f"lib/python*/site-packages/matplotlib/mpl-data/fonts/ttf/{name}"):
        return ImageFont.truetype(str(candidate), size)
    return ImageFont.load_default(size=size)


def gradient(width: int, height: int) -> Image.Image:
    image = Image.new("RGB", (width, height), BG_TOP)
    pixels = image.load()
    for y in range(height):
        ratio = y / max(1, height - 1)
        color = tuple(
            round(BG_TOP[index] + (BG_BOTTOM[index] - BG_TOP[index]) * ratio)
            for index in range(3)
        )
        for x in range(width):
            pixels[x, y] = color
    return image


def diamond(draw: ImageDraw.ImageDraw, cx: int, cy: int, radius: int, outline=CYAN) -> None:
    points = [
        (cx, cy - radius),
        (cx + radius * 0.78, cy - radius * 0.12),
        (cx, cy + radius),
        (cx - radius * 0.78, cy - radius * 0.12),
    ]
    draw.polygon(points, fill=(8, 28, 38), outline=outline)
    draw.line([(cx, cy - radius), (cx, cy + radius)], fill=ICE, width=max(1, radius // 90))
    draw.line([(cx - radius * 0.78, cy - radius * 0.12), (cx + radius * 0.78, cy - radius * 0.12)], fill=CYAN, width=max(1, radius // 120))
    draw.polygon(
        [(cx, cy - radius), (cx + radius * 0.78, cy - radius * 0.12), (cx, cy + radius * 0.15)],
        fill=(32, 95, 112),
    )
    draw.polygon(
        [(cx, cy - radius), (cx - radius * 0.78, cy - radius * 0.12), (cx, cy + radius * 0.15)],
        fill=(18, 62, 82),
    )


def make_logo() -> None:
    size = 512
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    diamond(draw, size // 2, size // 2, 190)
    draw.ellipse((96, 96, 416, 416), outline=(77, 230, 224, 70), width=2)
    image.save(BRAND / "logo.png")


def make_wallpaper() -> None:
    width, height = 1920, 1080
    image = gradient(width, height)
    draw = ImageDraw.Draw(image)
    # Sparse circuit/diamond field; quiet enough for desktop icons.
    for x in range(-200, width + 200, 160):
        draw.line([(x, 0), (x + 520, height)], fill=(16, 42, 53), width=1)
    for y in range(0, height, 120):
        draw.line([(0, y), (width, y + 160)], fill=(12, 34, 44), width=1)
    diamond(draw, 1470, 430, 245)
    diamond(draw, 1470, 430, 340, outline=(45, 100, 112))
    draw.line([(180, 770), (780, 770)], fill=GOLD, width=3)
    draw.text((180, 640), "STITCHREAPEROS", font=font("DejaVuSerif-Bold.ttf", 74), fill=SILVER)
    draw.text(
        (184, 740),
        "LINUX  ·  REDUCED TO THE SIGNAL",
        font=font("DejaVuSansMono.ttf", 24),
        fill=MUTED,
    )
    image.save(BRAND / "wallpaper.png")


def make_welcome() -> None:
    width, height = 880, 560
    image = gradient(width, height)
    draw = ImageDraw.Draw(image)
    diamond(draw, 205, 250, 135)
    draw.text((390, 175), "STITCHREAPEROS", font=font("DejaVuSerif-Bold.ttf", 34), fill=SILVER)
    draw.text(
        (394, 230),
        "LINUX  ·  GNOME / PLASMA",
        font=font("DejaVuSansMono.ttf", 17),
        fill=CYAN,
    )
    draw.line([(394, 280), (790, 280)], fill=GOLD, width=2)
    draw.multiline_text(
        (394, 312),
        "One instrument.\nFour authorities.\nNo extra noise.",
        font=font("DejaVuSans.ttf", 20),
        fill=SILVER,
        spacing=8,
    )
    draw.text(
        (394, 455),
        "installer  ·  offline first  ·  local by default",
        font=font("DejaVuSansMono.ttf", 15),
        fill=MUTED,
    )
    image.save(BRAND / "welcome.png")


def main() -> int:
    BRAND.mkdir(parents=True, exist_ok=True)
    make_logo()
    make_wallpaper()
    make_welcome()
    print("generated", ", ".join(str(BRAND / name) for name in ("logo.png", "wallpaper.png", "welcome.png")))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
