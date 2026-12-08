"""Capabilities: the probe, the fallbacks, and the reasons it reports."""
from __future__ import annotations

import io
import os
import unittest
from unittest import mock

from stitchreaperos.terminal import caps
from pathlib import Path

from stitchreaperos.terminal.caps import (
    ANSI16, ANSI256, MONO, TRUECOLOUR, ASCII_GLYPHS, UNICODE_GLYPHS,
    caps_json, collapses, detect, platform_label,
)

#: The schema ``caps --json`` promises (SH-015). Adding a key is allowed;
#: renaming or removing one is a breaking change and must fail this test.
CAPS_KEYS = {
    "tty", "rows", "cols", "term", "term_program", "colourterm", "depth",
    "depth_name", "depth_reason", "encoding", "unicode", "unicode_reason",
    "platform", "release", "machine", "python", "shell", "readline",
    "termux", "wsl", "android", "windows", "paste", "signals",
    "color_depth_effective", "platform_label", "config",
}


class Stream:
    """A text stream with a chosen isatty() and encoding, and no real fd."""

    def __init__(self, *, tty: bool = True, encoding: str = "utf-8") -> None:
        self._tty = tty
        self.encoding = encoding
        self.text = ""

    def write(self, data: str) -> int:
        self.text += data
        return len(data)

    def flush(self) -> None:
        return None

    def isatty(self) -> bool:
        return self._tty

    def fileno(self) -> int:
        raise io.UnsupportedOperation("no file descriptor")


class TestColourDepth(unittest.TestCase):
    def test_non_tty_is_mono(self):
        result = detect(Stream(tty=False), {"TERM": "xterm-256color"})
        self.assertEqual(result.depth, MONO)
        self.assertIn("not a terminal", result.depth_reason)

    def test_truecolor_from_colorterm(self):
        result = detect(Stream(), {"TERM": "xterm-256color", "COLORTERM": "truecolor"})
        self.assertEqual(result.depth, TRUECOLOUR)

    def test_256_from_term(self):
        result = detect(Stream(), {"TERM": "screen-256color"})
        self.assertEqual(result.depth, ANSI256)

    def test_conservative_sixteen(self):
        result = detect(Stream(), {"TERM": "vt100"})
        self.assertEqual(result.depth, ANSI16)
        self.assertIn("conservative", result.depth_reason)

    def test_no_color_wins(self):
        result = detect(Stream(), {"TERM": "xterm-256color", "NO_COLOR": "1"})
        self.assertEqual(result.depth, MONO)
        self.assertIn("NO_COLOR", result.depth_reason)

    def test_explicit_override_wins(self):
        result = detect(Stream(tty=False), {"STITCHRIP_COLOUR": "256"})
        self.assertEqual(result.depth, ANSI256)
        self.assertIn("STITCHRIP_COLOUR", result.depth_reason)

    def test_dumb_term_is_mono(self):
        self.assertEqual(detect(Stream(), {"TERM": "dumb"}).depth, MONO)


class TestUnicode(unittest.TestCase):
    def test_unicode_on_utf8_tty(self):
        self.assertTrue(detect(Stream(), {"TERM": "xterm-256color"}).unicode)

    def test_ascii_stream_falls_back(self):
        result = detect(Stream(encoding="ascii"), {"TERM": "xterm"})
        self.assertFalse(result.unicode)
        self.assertIn("ascii", result.unicode_reason)

    def test_override_off(self):
        result = detect(Stream(), {"STITCHRIP_UNICODE": "0", "TERM": "xterm"})
        self.assertFalse(result.unicode)

    def test_glyph_sets_are_complete(self):
        for glyphs in (ASCII_GLYPHS, UNICODE_GLYPHS):
            for name in glyphs.__dataclass_fields__:
                self.assertTrue(getattr(glyphs, name), name)

    def test_glyphs_property_switches_sets(self):
        self.assertIs(detect(Stream(), {"TERM": "xterm"}).glyphs, UNICODE_GLYPHS)
        self.assertIs(detect(Stream(encoding="ascii"), {"TERM": "xterm"}).glyphs,
                      ASCII_GLYPHS)


class TestCollapse(unittest.TestCase):
    def test_unencodable_characters_get_an_ascii_twin(self):
        self.assertEqual(collapses("a ✓ b", "ascii"), "a ok b")

    def test_encodable_text_is_untouched(self):
        self.assertEqual(collapses("café ✓", "utf-8"), "café ✓")

    def test_unknown_wide_character_is_replaced(self):
        self.assertEqual(collapses("→ →", "ascii"), "-> ->")


class TestPlatform(unittest.TestCase):
    def test_platform_label_prefers_the_specific_host(self):
        base = detect(Stream(), {"TERM": "xterm"})
        self.assertEqual(platform_label(base), "linux")
        self.assertEqual(platform_label(base.__class__(**{**base.__dict__, "is_termux": True})),
                         "termux")
        self.assertEqual(platform_label(base.__class__(**{**base.__dict__, "is_windows": True})),
                         "windows")

    def test_size_is_at_least_one_cell(self):
        with mock.patch("stitchreaperos.terminal.caps.shutil.get_terminal_size",
                        return_value=os.terminal_size((0, 0))):
            result = detect(Stream(), {"TERM": "xterm"})
        self.assertGreaterEqual(result.rows, 1)
        self.assertGreaterEqual(result.cols, 1)

    def test_with_size_is_immutable(self):
        base = detect(Stream(), {"TERM": "xterm"})
        resized = base.with_size(10, 20)
        self.assertEqual(resized.size, (10, 20))
        self.assertNotEqual(base.size, (10, 20))

    def test_as_dict_has_the_reasons(self):
        data = detect(Stream(), {"TERM": "xterm"}).as_dict()
        self.assertIn("depth_reason", data)
        self.assertIn("unicode_reason", data)
        self.assertEqual(data["depth_name"], "16")


class TestReadlineProbe(unittest.TestCase):
    def test_probe_matches_the_import(self):
        try:
            import readline  # noqa: F401
        except ImportError:
            self.assertFalse(caps.has_readline())
        else:
            self.assertTrue(caps.has_readline())


class TestPasteSignalsAndEffectiveDepth(unittest.TestCase):
    def test_bracketed_paste_on_a_real_tty(self):
        result = detect(Stream(), {"TERM": "xterm-256color"})
        self.assertEqual(result.paste, "bracketed")

    def test_plain_paste_without_a_tty(self):
        self.assertEqual(detect(Stream(tty=False), {"TERM": "xterm"}).paste, "plain")

    def test_paste_override(self):
        self.assertEqual(detect(Stream(), {"STITCHRIP_PASTE": "off"}).paste, "plain")
        self.assertEqual(detect(Stream(tty=False), {"STITCHRIP_PASTE": "bracketed"}).paste,
                         "bracketed")

    def test_effective_depth_is_the_applied_depth(self):
        result = detect(Stream(), {"TERM": "xterm-256color"})
        self.assertEqual(result.color_depth_effective, result.depth)
        self.assertEqual(result.color_depth_effective, ANSI256)

    def test_no_color_is_effective_mono(self):
        result = detect(Stream(), {"TERM": "xterm-256color", "NO_COLOR": "1"})
        self.assertEqual(result.color_depth_effective, MONO)

    def test_signals_are_reported_and_winch_exists_on_posix(self):
        result = detect(Stream(), {"TERM": "xterm"})
        self.assertIn("SIGINT", result.signals)
        if os.name != "nt":
            self.assertIn("SIGWINCH", result.signals)

    def test_caps_json_is_serialisable_with_the_new_fields(self):
        import json

        data = detect(Stream(), {"TERM": "xterm"}).as_dict()
        json.dumps(data)
        self.assertEqual(data["paste"], "bracketed")
        self.assertIsInstance(data["signals"], list)
        self.assertEqual(data["color_depth_effective"], data["depth"])


class TestSchema(unittest.TestCase):
    """SH-015: the JSON keys are stable, flat and serialisable."""

    def report(self) -> dict[str, object]:
        import json

        data = caps_json(detect(Stream(), {"TERM": "xterm-256color"}),
                         Path("/home/user/.stitchrip/config.toml"))
        return json.loads(json.dumps(data))

    def test_key_set_is_exactly_the_published_schema(self):
        self.assertEqual(set(self.report()), CAPS_KEYS)

    def test_new_keys_are_appended_never_inserted(self):
        data = self.report()
        self.assertEqual(list(data)[-2:], ["platform_label", "config"])

    def test_values_keep_their_types(self):
        data = self.report()
        self.assertIsInstance(data["rows"], int)
        self.assertIsInstance(data["paste"], str)
        self.assertIsInstance(data["signals"], list)
        self.assertIsInstance(data["depth_name"], str)
        self.assertEqual(data["config"], "/home/user/.stitchrip/config.toml")

    def test_without_a_config_path_the_key_is_absent(self):
        self.assertNotIn("config", caps_json(detect(Stream(), {"TERM": "xterm"})))


if __name__ == "__main__":
    unittest.main()
