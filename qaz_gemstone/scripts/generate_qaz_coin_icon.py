#!/usr/bin/env python3
"""
QAZ GEMSTONE Holographic Coin Icon Generator
Generates borderless PS Vita-inspired circular metallic coin PNG icons with
transparent background (zero external dependencies — pure Python stdlib).

Usage:
    python3 scripts/generate_qaz_coin_icon.py --name "Obsidian" --out obsidian_coin.png --size 256
"""

import argparse
import hashlib
import math
import struct
import zlib

PALETTES = [
    ((0, 229, 255), (156, 77, 255)),   # Cyber Cyan / Violet
    ((255, 61, 181), (0, 229, 255)),   # Neon Magenta / Cyan
    ((34, 229, 138), (0, 229, 255)),   # Emerald / Cyan
    ((255, 193, 77), (255, 61, 181)),  # Amber / Magenta
    ((156, 77, 255), (34, 229, 138)),  # Violet / Emerald
    ((255, 107, 107), (255, 193, 77)), # Coral / Amber
]


def lerp_rgb(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
    )


def clamp_byte(v):
    return max(0, min(255, int(v)))


def write_png(path, width, height, rgba_bytes):
    def chunk(chunk_type, data):
        raw = chunk_type + data
        return struct.pack(">I", len(data)) + raw + struct.pack(">I", zlib.crc32(raw) & 0xFFFFFFFF)

    scanlines = bytearray()
    stride = width * 4
    for y in range(height):
        scanlines.append(0)
        scanlines.extend(rgba_bytes[y * stride : (y + 1) * stride])

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(scanlines), 6)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def render_coin_png(name: str, size: int = 256, out_path: str = "qaz_coin.png"):
    digest = hashlib.sha256(name.encode("utf-8")).digest()
    p_idx = digest[0] % len(PALETTES)
    primary, secondary = PALETTES[p_idx]
    sides = 4 + (digest[1] % 5)  # 4..8 faceted sigil in core
    angle_offset = (digest[2] / 255.0) * math.pi

    buf = bytearray(size * size * 4)
    cx = (size - 1) / 2.0
    cy = (size - 1) / 2.0
    outer_r = size * 0.47
    bezel_inner_r = size * 0.415
    sigil_r = size * 0.24

    for y in range(size):
        for x in range(size):
            dx = x - cx
            dy = y - cy
            dist = math.hypot(dx, dy)
            idx = (y * size + x) * 4

            if dist > outer_r + 1.5:
                continue  # Fully transparent exterior (no square tile!)

            edge_alpha = 1.0 if dist <= outer_r else max(0.0, 1.0 - (dist - outer_r) / 1.5)
            theta = math.atan2(dy, dx)

            if dist >= bezel_inner_r:
                # Brushed metallic holographic chrome bezel
                sweep = 0.5 + 0.5 * math.sin(theta * 2.0 + 0.7)
                chrome = lerp_rgb((230, 244, 255), primary, sweep * 0.75)
                rgb = lerp_rgb(chrome, secondary, 0.25 * (0.5 + 0.5 * math.cos(theta * 3.0)))
                alpha = int(255 * edge_alpha)
            else:
                # Spherical glassy core + radial specular light + geometric facet sigil
                grad_t = min(1.0, math.hypot(x - size * 0.35, y - size * 0.30) / (outer_r * 1.35))
                base = lerp_rgb(primary, (10, 16, 36), min(1.0, grad_t * 1.15))
                if abs(dist - size * 0.39) < size * 0.012:
                    base = lerp_rgb(base, primary, 0.72)

                # Glossy top dome arc
                if dy < 0 and dist < size * 0.37:
                    dome = max(0.0, (1.0 - (y / (size * 0.48))) * 0.36)
                    base = lerp_rgb(base, (255, 255, 255), dome)

                # Inner holographic polygon crest
                sector = (theta - angle_offset) % (2.0 * math.pi / sides)
                half_sector = math.pi / sides
                poly_dist = sigil_r * math.cos(half_sector) / max(0.25, math.cos(sector - half_sector))
                if abs(dist - poly_dist) < size * 0.022 or dist < size * 0.065:
                    base = lerp_rgb(base, (245, 252, 255), 0.85)

                rgb = base
                alpha = int(255 * edge_alpha)

            buf[idx] = clamp_byte(rgb[0])
            buf[idx + 1] = clamp_byte(rgb[1])
            buf[idx + 2] = clamp_byte(rgb[2])
            buf[idx + 3] = clamp_byte(alpha)

    write_png(out_path, size, size, buf)
    return digest[:4].hex(), p_idx


def main():
    parser = argparse.ArgumentParser(description="Generate borderless QAZ Vita holographic coin PNG.")
    parser.add_argument("--name", required=True, help="Application name for deterministic coin style")
    parser.add_argument("--out", default="qaz_coin.png", help="Output PNG path")
    parser.add_argument("--size", type=int, default=256, help="Output icon dimension in px")
    args = parser.parse_args()
    seed_hex, p_idx = render_coin_png(args.name, args.size, args.out)
    print(f"Generated {args.out} ({args.size}x{args.size}) seed={seed_hex} palette={p_idx}")


if __name__ == "__main__":
    main()
