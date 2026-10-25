"""Boot frames: exact centring, integer geometry, full bar, stable bytes."""
from __future__ import annotations

import json
import struct
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.boot.frames import INK, PAPER, PRISM, BootSpec, Canvas, build, render
from stitchreaperos.boot.font import glyph, text_height, text_width


def non_background_columns(canvas: Canvas, y0: int, y1: int, background=INK) -> tuple[int, int]:
    left, right = canvas.width, -1
    for y in range(y0, min(y1, canvas.height)):
        for x in range(canvas.width):
            offset = (y * canvas.width + x) * 3
            if tuple(canvas.pixels[offset:offset + 3]) != background:
                left = min(left, x)
                right = max(right, x)
    return left, right


class TestFont(unittest.TestCase):
    def test_every_glyph_is_five_by_seven(self):
        for ch in "AZ09.:-_/[]()<>|+!*#? ":
            rows = glyph(ch)
            self.assertEqual(len(rows), 7, ch)
            self.assertTrue(all(len(row) == 5 for row in rows), ch)

    def test_widths_are_exact(self):
        self.assertEqual(text_width("AB", 3), (2 * (5 + 1) - 1) * 3)
        self.assertEqual(text_height(4), 28)

    def test_unknown_character_renders_a_box(self):
        self.assertEqual(len(glyph("☃")), 7)

    def test_full_block_is_solid_not_a_box(self):
        self.assertEqual(glyph("█"), ("#####",) * 7)

    def test_half_blocks_have_their_own_shape(self):
        self.assertEqual(glyph("▌")[0], "###..")
        self.assertEqual(glyph("▏")[0], "#....")


class TestCanvas(unittest.TestCase):
    def test_png_header_and_dimensions(self):
        canvas = Canvas(7, 5)
        data = canvas.png()
        self.assertTrue(data.startswith(b"\x89PNG\r\n\x1a\n"))
        width, height, depth, colour = struct.unpack(">IIBB", data[16:26])
        self.assertEqual((width, height, depth, colour), (7, 5, 8, 2))
        self.assertIn(b"IEND", data[-12:])

    def test_rect_clips_instead_of_raising(self):
        canvas = Canvas(4, 4)
        canvas.rect(-2, -2, 3, 3, (255, 0, 0))
        self.assertEqual(tuple(canvas.pixels[0:3]), (255, 0, 0))
        canvas.rect(10, 10, 5, 5, (0, 255, 0))  # entirely outside

    def test_text_is_centred_within_one_pixel(self):
        canvas = Canvas(101, 20)
        canvas.centred_text("AB", 2, scale=2)
        left, right = non_background_columns(canvas, 0, 20)
        self.assertLessEqual(abs(left - (canvas.width - 1 - right)), 1)


class TestFrames(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.spec = BootSpec(width=960, height=540, scanlines=False)

    def test_layout_invariants_reject_impossible_screens(self):
        with self.assertRaises(ValueError):
            BootSpec(width=320, height=200).check()
        with self.assertRaises(ValueError):
            BootSpec(title="A" * 40).check()

    def test_title_is_centred(self):
        canvas = render(self.spec, 1.0, 4, True)
        # The wordmark is the widest bright run above the rule.
        title_scale = self.spec.scaled(10)
        top = self.spec.height * 16 // 100 + self.spec.scaled(84) + self.spec.scaled(34)
        left, right = non_background_columns(canvas, top, top + text_height(title_scale))
        self.assertLessEqual(abs(left - (canvas.width - 1 - right)), 2)

    def test_full_bar_has_no_gap(self):
        """At 100% the fill must touch the DIM border on both sides."""
        canvas = render(BootSpec(width=960, height=540, scanlines=False), 1.0, 4, True)
        thickness = self.spec.scaled(2)
        inner_w = self.spec.bar_w - 2 * thickness
        found = False
        for y in range(canvas.height):
            x = 0
            while x < canvas.width:
                offset = (y * canvas.width + x) * 3
                if tuple(canvas.pixels[offset:offset + 3]) not in PRISM:
                    x += 1
                    continue
                start = x
                while x < canvas.width:
                    offset = (y * canvas.width + x) * 3
                    if tuple(canvas.pixels[offset:offset + 3]) not in PRISM:
                        break
                    x += 1
                if x - start == inner_w:
                    def pixel(px: int) -> tuple[int, int, int]:
                        at = (y * canvas.width + px) * 3
                        return tuple(canvas.pixels[at:at + 3])
                    left_border = pixel(start - 1)
                    right_border = pixel(x)
                    self.assertNotIn(left_border, PRISM)
                    self.assertNotIn(right_border, PRISM)
                    found = True
        self.assertTrue(found, "no full-width contiguous bar run found")

    def test_build_is_deterministic(self):
        with tempfile.TemporaryDirectory() as first, tempfile.TemporaryDirectory() as second:
            one = build(Path(first), spec=BootSpec(width=640, height=360, scanlines=False), frames=3)
            two = build(Path(second), spec=BootSpec(width=640, height=360, scanlines=False), frames=3)
            self.assertEqual([f.sha256 for f in one.frames], [f.sha256 for f in two.frames])
            self.assertEqual((Path(first) / "boot_000.png").read_bytes(),
                             (Path(second) / "boot_000.png").read_bytes())

    def test_progress_is_monotonic_and_ends_at_one(self):
        with tempfile.TemporaryDirectory() as folder:
            result = build(Path(folder), spec=BootSpec(width=640, height=360, scanlines=False), frames=6)
            progress = [frame.progress for frame in result.frames]
            self.assertEqual(progress[0], 0.0)
            self.assertEqual(progress[-1], 1.0)
            self.assertEqual(progress, sorted(progress))
            self.assertTrue(Path(folder, "manifest.json").is_file())

    def test_manifest_matches_the_written_files(self):
        with tempfile.TemporaryDirectory() as folder:
            build(Path(folder), spec=BootSpec(width=640, height=360, scanlines=False), frames=4)
            manifest = json.loads((Path(folder) / "manifest.json").read_text())
            self.assertEqual(len(manifest["frames"]), 4)
            for frame in manifest["frames"]:
                data = (Path(folder) / frame["file"]).read_bytes()
                import hashlib
                self.assertEqual(hashlib.sha256(data).hexdigest(), frame["sha256"])

    def test_wordmark_pixels_are_identical_across_every_frame(self):
        """Stability, measured: the top of the screen cannot move."""
        first = render(self.spec, 0.0, 0, False)
        last = render(self.spec, 1.0, 4, True)
        cutoff = self.spec.height * 40 // 100
        end = cutoff * self.spec.width * 3
        self.assertEqual(first.pixels[:end], last.pixels[:end])

    def test_frames_differ_only_where_the_boot_advances(self):
        early = render(self.spec, 0.0, 0, False)
        late = render(self.spec, 1.0, 4, True)
        # The top-left corner outside the rails never changes: layout is fixed.
        self.assertEqual(early.pixels[0:9], late.pixels[0:9])
        self.assertNotEqual(bytes(early.pixels), bytes(late.pixels))


if __name__ == "__main__":
    unittest.main()
