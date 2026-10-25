"""Settings: defaults, round trips, bad files and the env overlay."""
from __future__ import annotations

import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from stitchreaperos.terminal import theme
from stitchreaperos.terminal.config import (
    Config, config_home, config_path, env_for_caps, history_path, log_dir, validate,
)


class ConfigCase(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory()
        self.home = Path(self.folder.name)
        self.path = self.home / "config.json"

    def tearDown(self):
        self.folder.cleanup()


class TestDefaults(ConfigCase):
    def test_missing_file_is_defaults_not_an_error(self):
        config = Config.load(self.path)
        self.assertEqual(config.palette, "prism")
        self.assertEqual(config.problems, [])
        self.assertEqual(config.aliases, {})

    def test_round_trip(self):
        config = Config(palette="matrix", prompt="short", colour="256",
                        history_size=20, aliases={"ll": "ls -l", "g": "grep"})
        config.save(self.path)
        loaded = Config.load(self.path)
        self.assertEqual(loaded.palette, "matrix")
        self.assertEqual(loaded.prompt, "short")
        self.assertEqual(loaded.colour, "256")
        self.assertEqual(loaded.history_size, 20)
        self.assertEqual(loaded.aliases, {"g": "grep", "ll": "ls -l"})
        self.assertEqual(loaded.problems, [])

    def test_file_is_readable_json_with_sorted_keys(self):
        Config(palette="ice").save(self.path)
        raw = json.loads(self.path.read_text())
        self.assertEqual(raw["palette"], "ice")
        self.assertEqual(list(raw), sorted(raw))

    def test_save_is_atomic_leaves_no_temp(self):
        config = Config()
        config.save(self.path)
        self.assertFalse((self.home / "config.json.tmp").exists())


class TestValidation(ConfigCase):
    def test_unknown_palette_is_rejected(self):
        with self.assertRaises(ValueError):
            validate("palette", "chartreuse")

    def test_every_shipped_palette_is_accepted(self):
        for name in theme.names():
            self.assertEqual(validate("palette", name), name)

    def test_bad_prompt_mode(self):
        with self.assertRaises(ValueError):
            validate("prompt", "huge")

    def test_history_size_range(self):
        self.assertEqual(validate("history_size", "12"), 12)
        with self.assertRaises(ValueError):
            validate("history_size", "999999")

    def test_boolean_forms(self):
        self.assertTrue(validate("audit", "yes"))
        self.assertFalse(validate("audit", "off"))
        with self.assertRaises(ValueError):
            validate("audit", "sometimes")

    def test_unknown_key(self):
        with self.assertRaises(ValueError):
            validate("colour_scheme", "x")

    def test_set_coerces_and_stores(self):
        config = Config()
        self.assertEqual(config.set("history_size", "42"), 42)
        self.assertEqual(config.get("history_size"), 42)


class TestDamagedFiles(ConfigCase):
    def test_invalid_json_is_reported_not_fatal(self):
        self.path.write_text("{not json", encoding="utf-8")
        config = Config.load(self.path)
        self.assertEqual(config.palette, "prism")
        self.assertTrue(any("not valid JSON" in problem for problem in config.problems))

    def test_broken_file_is_moved_aside_not_overwritten_silently(self):
        self.path.write_text("{{{", encoding="utf-8")
        config = Config.load(self.path)
        config.save(self.path)
        aside = list(self.home.glob("config.corrupt-*"))
        self.assertEqual(len(aside), 1)
        self.assertEqual(aside[0].read_text(encoding="utf-8"), "{{{")
        self.assertEqual(json.loads(self.path.read_text())["palette"], "prism")

    def test_unknown_keys_are_ignored_and_reported(self):
        self.path.write_text(json.dumps({"palette": "ember", "sparkles": True}), encoding="utf-8")
        config = Config.load(self.path)
        self.assertEqual(config.palette, "ember")
        self.assertTrue(any("sparkles" in problem for problem in config.problems))

    def test_wrong_type_is_reported_and_default_kept(self):
        self.path.write_text(json.dumps({"history_size": "many"}), encoding="utf-8")
        config = Config.load(self.path)
        self.assertEqual(config.history_size, 500)
        self.assertTrue(config.problems)

    def test_aliases_must_be_an_object(self):
        self.path.write_text(json.dumps({"aliases": ["ll"]}), encoding="utf-8")
        config = Config.load(self.path)
        self.assertEqual(config.aliases, {})
        self.assertTrue(config.problems)


class TestLocations(ConfigCase):
    def test_stitchrip_home_wins(self):
        with mock.patch.dict(os.environ, {"STITCHRIP_HOME": str(self.home)}, clear=False):
            self.assertEqual(config_home(), self.home)
            self.assertEqual(config_path().parent, self.home)
            self.assertEqual(history_path().parent, self.home)
            self.assertEqual(log_dir().parent, self.home)

    def test_xdg_is_honoured(self):
        env = {key: value for key, value in os.environ.items()
               if key not in ("STITCHRIP_HOME", "XDG_CONFIG_HOME", "APPDATA")}
        env["XDG_CONFIG_HOME"] = str(self.home / "xdg")
        with mock.patch.dict(os.environ, env, clear=True):
            self.assertEqual(config_home(), self.home / "xdg" / "stitchrip")


class TestCapOverlay(ConfigCase):
    def test_auto_sets_nothing(self):
        merged = env_for_caps(Config(), {"TERM": "xterm"})
        self.assertNotIn("STITCHRIP_COLOUR", merged)

    def test_colour_and_glyph_overrides(self):
        config = Config(colour="256", glyphs="ascii")
        merged = env_for_caps(config, {"TERM": "xterm"})
        self.assertEqual(merged["STITCHRIP_COLOUR"], "256")
        self.assertEqual(merged["STITCHRIP_UNICODE"], "0")

    def test_unicode_override(self):
        merged = env_for_caps(Config(glyphs="unicode"), {})
        self.assertEqual(merged["STITCHRIP_UNICODE"], "1")


if __name__ == "__main__":
    unittest.main()
