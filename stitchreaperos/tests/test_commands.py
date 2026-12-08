"""The command layer: registry invariants, each command, and the adaptive paths."""
from __future__ import annotations

import hashlib
import io
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from stitchreaperos.terminal import commands, theme
from stitchreaperos.terminal.caps import ANSI256, MONO, Caps
from stitchreaperos.terminal.commands import COMMANDS, GROUPS, LOOKUP, command_reference
from stitchreaperos.terminal.config import Config
from stitchreaperos.terminal.shell import Shell
from stitchreaperos.terminal.text import clip, display_width, pad, wrap_ansi


def make_caps(*, cols: int = 100, rows: int = 30, depth: int = ANSI256,
              unicode: bool = True, tty: bool = True) -> Caps:
    return Caps(
        tty=tty, rows=rows, cols=cols, term="xterm-256color", term_program="test",
        colourterm="truecolor", depth=depth, depth_reason="test", encoding="utf-8",
        unicode=unicode, unicode_reason="test", platform="Linux", release="test",
        machine="x86_64", python="3.12", shell="bash", readline=True,
        is_windows=False, is_termux=False, is_wsl=False, is_android=False, no_color=False,
    )


class ShellCase(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory(prefix="stitch-cmd-")
        self.home = Path(self.folder.name)
        self.previous = os.getcwd()
        os.chdir(self.home)
        self.out = io.StringIO()
        self.shell = self.make_shell()

    def make_shell(self, *, caps: Caps | None = None, config: Config | None = None,
                   interactive: bool = False, key_source=None) -> Shell:
        self.out = io.StringIO()
        return Shell(out=self.out, err=self.out, config=config or Config(),
                     caps=caps or make_caps(), home=self.home, banner=False,
                     interactive=interactive, key_source=key_source)

    def text(self) -> str:
        return self.out.getvalue()

    def plain(self) -> str:
        return re.sub(r"\x1b\[[0-9;]*m", "", self.text())

    def tearDown(self):
        self.shell.close()
        os.chdir(self.previous)
        os.environ.pop("STITCHRIP_TEST_VALUE", None)
        os.environ.pop("STITCHRIP_TEST_OTHER", None)
        self.folder.cleanup()


class TestRegistry(unittest.TestCase):
    def test_every_command_is_documented(self):
        for name, item in COMMANDS.items():
            self.assertTrue(item.summary, name)
            self.assertTrue(item.usage, name)
            self.assertIn(item.group, dict(GROUPS), name)
            self.assertRegex(name, r"^[a-z][a-z0-9.+_-]*$")
            self.assertTrue(callable(item.handler), name)

    def test_aliases_resolve_and_do_not_collide(self):
        for alias, target in LOOKUP.items():
            self.assertIn(target, COMMANDS)
            self.assertNotIn(alias, COMMANDS)

    def test_registry_is_not_empty_and_covers_the_promise(self):
        self.assertGreaterEqual(len(COMMANDS), 30)
        for expected in ("help", "alias", "source", "calc", "doctor", "page", "theme"):
            self.assertIn(expected, COMMANDS)

    def test_reference_is_generated_for_every_command(self):
        reference = command_reference()
        for name in COMMANDS:
            self.assertIn(f"### `{name}`", reference)
        for group, label in GROUPS:
            self.assertIn(f"## {group} — {label}", reference)

    def test_reference_data_is_json_safe(self):
        data = commands.reference_data()
        self.assertEqual(len(data), len(COMMANDS))
        json.dumps(data)


class TestDocs(unittest.TestCase):
    def test_checked_in_reference_matches_the_registry(self):
        path = Path(__file__).resolve().parents[1] / "docs" / "COMMANDS.md"
        self.assertTrue(path.exists(), "docs/COMMANDS.md is missing; run --commands")
        self.assertEqual(path.read_text(encoding="utf-8"), command_reference())

    def test_the_cli_generates_the_same_file(self):
        """SH-020: the documented generation path, not just the function."""
        path = Path(__file__).resolve().parents[1] / "docs" / "COMMANDS.md"
        completed = subprocess.run(
            [sys.executable, "-m", "stitchreaperos.terminal.shell", "--commands"],
            capture_output=True, text=True, timeout=60,
            cwd=str(Path(__file__).resolve().parents[2]))
        self.assertEqual(completed.returncode, 0, completed.stderr)
        self.assertEqual(completed.stdout, path.read_text(encoding="utf-8"))

    def test_the_reference_ends_with_one_newline(self):
        reference = command_reference()
        self.assertTrue(reference.endswith("\n"))
        self.assertFalse(reference.endswith("\n\n"))


class TestHelp(ShellCase):
    def test_help_lists_every_command(self):
        self.assertEqual(self.shell.execute("help"), 0)
        for name in COMMANDS:
            self.assertIn(name, self.plain())

    def test_help_for_a_command_shows_usage(self):
        self.assertEqual(self.shell.execute("help calc"), 0)
        self.assertIn("calc <expression>", self.plain())

    def test_help_accepts_a_group_name(self):
        self.assertEqual(self.shell.execute("help tools"), 0)
        self.assertIn("banner", self.plain())
        self.assertIn("measurement and inspection", self.plain())

    def test_help_clips_summaries_on_a_narrow_shell(self):
        narrow = self.make_shell(caps=make_caps(cols=40))
        self.assertEqual(narrow.execute("help"), 0)
        for line in re.sub(r"\x1b\[[0-9;]*m", "", narrow.out.getvalue()).splitlines():
            self.assertLessEqual(len(line), 40, line)

    def test_help_for_an_alias_works(self):
        self.assertEqual(self.shell.execute("help ?"), 0)
        self.assertIn("list commands", self.plain())

    def test_help_unknown_is_an_error(self):
        self.assertEqual(self.shell.execute("help nope"), 1)
        self.assertIn("no such command", self.plain())

    def test_help_json_is_machine_readable(self):
        self.assertEqual(self.shell.execute("help --json"), 0)
        data = json.loads(self.text())
        self.assertTrue(any(item["name"] == "doctor" for item in data))

    def test_apropos_finds_by_description(self):
        self.assertEqual(self.shell.execute("apropos hash"), 0)
        self.assertIn("hash", self.plain())

    def test_apropos_without_a_match_fails(self):
        self.assertEqual(self.shell.execute("apropos zzzzz"), 1)

    def test_apropos_needs_a_word(self):
        self.assertEqual(self.shell.execute("apropos"), 2)


class TestAliases(ShellCase):
    def test_define_list_and_use(self):
        self.assertEqual(self.shell.execute("alias hello='help ver'"), 0)
        self.assertEqual(self.shell.aliases["hello"], "help ver")
        self.shell.execute("alias")
        self.assertIn("hello", self.plain())
        self.assertEqual(self.shell.execute("hello"), 0)
        self.assertIn("shell and host versions", self.plain())

    def test_alias_is_persisted(self):
        self.assertEqual(self.shell.execute("alias q=ver"), 0)
        saved = Config.load(self.home / "config.json")
        self.assertEqual(saved.aliases["q"], "ver")

    def test_alias_expansion_is_bounded(self):
        self.shell.aliases.update({"a": "b", "b": "a"})
        self.assertEqual(self.shell._expand_alias("a"), "a")

    def test_self_alias_is_refused(self):
        self.assertEqual(self.shell.execute("alias loop=loop"), 1)
        self.assertIn("itself", self.plain())

    def test_invalid_name_is_refused(self):
        self.assertEqual(self.shell.execute("alias 1bad=ver"), 1)

    def test_unalias_removes_and_reports(self):
        self.shell.execute("alias q=ver")
        self.assertEqual(self.shell.execute("unalias q"), 0)
        self.assertNotIn("q", self.shell.aliases)
        self.assertEqual(self.shell.execute("unalias q"), 1)

    def test_unalias_all(self):
        self.shell.aliases.update({"a": "ver", "b": "ver"})
        self.assertEqual(self.shell.execute("unalias -a"), 0)
        self.assertEqual(self.shell.aliases, {})

    def test_config_aliases_are_loaded_at_startup(self):
        config = Config(aliases={"hi": "help ver"})
        shell = self.make_shell(config=config)
        self.assertEqual(shell.aliases["hi"], "help ver")


class TestResolution(ShellCase):
    def test_type_reports_builtin_alias_and_external(self):
        self.shell.aliases["mine"] = "ver"
        self.assertEqual(self.shell.execute("type ver mine python3"), 0)
        text = self.plain()
        self.assertIn("ver is a StitchRIP builtin", text)
        self.assertIn("mine is aliased to 'ver'", text)
        self.assertIn("python3 is /", text)

    def test_type_missing_fails(self):
        self.assertEqual(self.shell.execute("type not-a-real-command-xyz"), 1)

    def test_which_finds_and_misses(self):
        self.assertEqual(self.shell.execute("which python3"), 0)
        self.assertEqual(self.shell.execute("which not-a-real-command-xyz"), 1)

    def test_resolution_order_prefers_alias(self):
        self.shell.aliases["ls"] = "ver"
        self.assertEqual(self.shell.resolve("ls").kind, "alias")

    def test_absolute_path_resolution(self):
        target = self.home / "script"
        target.write_text("#!/bin/sh\n", encoding="utf-8")
        target.chmod(0o755)
        self.assertEqual(self.shell.resolve(str(target)).kind, "external")


class TestEnvironment(ShellCase):
    def test_export_sets_the_real_environment(self):
        self.assertEqual(self.shell.execute("export STITCHRIP_TEST_VALUE=42"), 0)
        self.assertEqual(os.environ["STITCHRIP_TEST_VALUE"], "42")

    def test_env_reads_one_variable(self):
        self.shell.execute("export STITCHRIP_TEST_VALUE=ok")
        self.assertEqual(self.shell.execute("env STITCHRIP_TEST_VALUE"), 0)
        self.assertIn("ok", self.text())

    def test_export_rejects_bad_names(self):
        self.assertEqual(self.shell.execute("export 1BAD=1"), 1)

    def test_unset_removes(self):
        os.environ["STITCHRIP_TEST_OTHER"] = "x"
        self.assertEqual(self.shell.execute("unset STITCHRIP_TEST_OTHER"), 0)
        self.assertNotIn("STITCHRIP_TEST_OTHER", os.environ)

    def test_unset_rejects_an_invalid_name(self):
        self.assertEqual(self.shell.execute("unset 1BAD"), 1)
        self.assertIn("not a valid name", self.plain())

    def test_env_missing_variable_fails(self):
        self.assertEqual(self.shell.execute("env STITCHRIP_NOT_SET_AT_ALL"), 1)


class TestSource(ShellCase):
    def write(self, body: str) -> Path:
        path = self.home / "test.stitch"
        path.write_text(body, encoding="utf-8")
        return path

    def test_comments_and_blank_lines_are_ignored(self):
        path = self.write("# a comment\n\n   \necho sourced\n")
        self.assertEqual(self.shell.execute(f"source {path}"), 0)
        self.assertIn("sourced", self.text())

    def test_last_status_is_returned(self):
        path = self.write("echo one\nsh -c 'exit 3'\n")
        self.assertEqual(self.shell.execute(f"source {path}"), 3)

    def test_missing_file(self):
        self.assertEqual(self.shell.execute("source /nope/nothing"), 1)

    def test_recursion_is_refused(self):
        path = self.write("source %s\n" % (self.home / "test.stitch"))
        self.assertEqual(self.shell.execute(f"source {path}"), 1)
        self.assertIn("recursive", self.plain())

    def test_alias_dot_works(self):
        path = self.write("echo via-dot\n")
        self.assertEqual(self.shell.execute(f". {path}"), 0)
        self.assertIn("via-dot", self.text())


class TestHistory(ShellCase):
    def test_numbering_and_tail(self):
        self.shell.run(["echo one", "echo two"])
        self.shell.execute("history")
        self.assertIn("1  echo one", self.plain())
        self.out.seek(0)
        self.out.truncate(0)
        self.shell.execute("history 1")
        self.assertIn("history 1", self.plain())

    def test_replay_by_number_and_bang_bang(self):
        self.shell.run(["echo first"])
        self.shell.execute("!1")
        self.assertIn("echo first", self.text())
        self.shell.execute("!!")
        self.assertGreaterEqual(self.plain().count("first"), 3)

    def test_dedupe_keeps_one_of_a_repeat(self):
        self.shell.run(["echo same", "echo same"])
        self.assertEqual(self.shell.history.count("echo same"), 1)

    def test_leading_space_is_not_recorded(self):
        self.shell.run([" echo hidden"])
        self.assertNotIn("echo hidden", self.shell.history)
        self.assertIn("hidden", self.text())

    def test_clear_removes_memory_and_file(self):
        self.shell.run(["echo x"])
        self.shell.save_history()
        self.assertTrue(self.shell.history_path.exists())
        self.assertEqual(self.shell.execute("history -c"), 0)
        self.assertEqual(self.shell.history, [])
        self.assertFalse(self.shell.history_path.exists())

    def test_write_persists(self):
        self.shell.run(["echo persisted"])
        self.assertEqual(self.shell.execute("history -w"), 0)
        self.assertIn("echo persisted", self.shell.history_path.read_text())

    def test_reload_round_trip(self):
        self.shell.run(["echo kept"])
        self.shell.save_history()
        other = self.make_shell()
        other.load_history()
        self.assertIn("echo kept", other.history)


class TestCalc(ShellCase):
    def test_arithmetic_and_precedence(self):
        self.shell.execute("calc 2 + 3 * 4")
        self.assertIn("14", self.text())

    def test_functions_and_constants(self):
        self.shell.execute("calc round(pi * 100) / 100")
        self.assertIn("3.14", self.text())

    def test_hex_literal(self):
        self.shell.execute("calc 0xff")
        self.assertIn("255", self.text())

    def test_division_by_zero_is_an_error_not_a_traceback(self):
        self.assertEqual(self.shell.execute("calc 1/0"), 1)
        self.assertIn("division by zero", self.plain())

    def test_names_are_restricted(self):
        self.assertEqual(self.shell.execute("calc __import__('os')"), 1)
        self.assertIn("unknown", self.plain())

    def test_attributes_are_rejected(self):
        self.assertEqual(self.shell.execute("calc (1).__class__"), 1)

    def test_strings_are_rejected(self):
        self.assertEqual(self.shell.execute("calc 'text'"), 1)

    def test_huge_exponent_is_capped(self):
        self.assertEqual(self.shell.execute("calc 2 ** 5000"), 1)
        self.assertIn("capped", self.plain())

    def test_long_expression_is_capped(self):
        self.assertEqual(self.shell.execute("calc " + "1+" * 150 + "1"), 1)

    def test_empty_expression(self):
        self.assertEqual(self.shell.execute("calc"), 2)

    def test_evaluate_is_importable_without_the_shell(self):
        self.assertEqual(commands.evaluate("min(3, 4) + max(1, 2)"), 5)


class TestHashAndDump(ShellCase):
    def test_hash_matches_hashlib(self):
        path = self.home / "data.bin"
        payload = b"stitch" * 1000
        path.write_bytes(payload)
        self.assertEqual(self.shell.execute(f"hash {path}"), 0)
        self.assertIn(hashlib.sha256(payload).hexdigest(), self.text())

    def test_hash_algorithms(self):
        path = self.home / "data.bin"
        path.write_bytes(b"abc")
        for algo, digest in (("sha1", hashlib.sha1(b"abc").hexdigest()),
                             ("md5", hashlib.md5(b"abc").hexdigest()),
                             ("sha512", hashlib.sha512(b"abc").hexdigest())):
            self.out = io.StringIO()
            self.shell.out = self.out
            self.assertEqual(self.shell.execute(f"hash -a {algo} {path}"), 0)
            self.assertIn(digest, self.text())

    def test_hash_of_pipeline_text(self):
        self.assertEqual(self.shell.execute("echo hello | hash"), 0)
        self.assertIn(hashlib.sha256(b"hello\n").hexdigest(), self.text())

    def test_hash_bad_algorithm_and_missing_file(self):
        self.assertEqual(self.shell.execute("hash -a nope x"), 2)
        self.assertEqual(self.shell.execute("hash /nope/nothing"), 1)

    def test_hash_without_input_is_usage_not_a_hang(self):
        self.assertEqual(self.shell.execute("hash"), 2)

    def test_dump_hex_and_ascii(self):
        path = self.home / "data.bin"
        path.write_bytes(b"AB\x00CD")
        self.assertEqual(self.shell.execute(f"dump {path}"), 0)
        self.assertIn("41 42 00 43 44", self.text())
        self.assertIn("|AB.CD|", self.text())
        self.assertIn("5 bytes", self.text())

    def test_dump_width_adapts(self):
        path = self.home / "data.bin"
        path.write_bytes(bytes(range(20)))
        narrow = self.make_shell(caps=make_caps(cols=40))
        narrow.execute(f"dump {path}")
        lines = [line for line in self.out.getvalue().splitlines()
                 if re.match(r"^[0-9a-f]{8}  ", line)]
        self.assertEqual(len(lines), 5)  # 4 bytes a line at 40 columns
        wide = self.make_shell(caps=make_caps(cols=100))
        wide.execute(f"dump {path}")
        lines = [line for line in self.out.getvalue().splitlines()
                 if re.match(r"^[0-9a-f]{8}  ", line)]
        self.assertEqual(len(lines), 2)  # 16 bytes a line at 100 columns


class TestBannerAndKeys(ShellCase):
    def test_banner_draws_seven_rows(self):
        self.assertEqual(self.shell.execute("banner SR"), 0)
        rows = [line for line in self.text().splitlines() if line.strip()]
        self.assertEqual(len(rows), 7)

    def test_banner_refuses_text_wider_than_the_window(self):
        narrow = self.make_shell(caps=make_caps(cols=10))
        self.assertEqual(narrow.execute("banner STITCHRIP"), 1)

    def test_keys_mentions_the_detach_key(self):
        self.shell.execute("keys")
        self.assertIn("Ctrl-]", self.text())


class TestPage(ShellCase):
    def test_pages_a_file_and_cats_when_captured(self):
        path = self.home / "long.txt"
        path.write_text("\n".join(f"line-{index}" for index in range(30)), encoding="utf-8")
        self.assertEqual(self.shell.execute(f"page {path}"), 0)
        self.assertIn("line-29", self.text())

    def test_interactive_pager_stops_on_q(self):
        keys = [" ", "q"]
        shell = self.make_shell(interactive=True, key_source=lambda n: keys.pop(0),
                                caps=make_caps(rows=6, cols=80))
        shell.page("\n".join(f"line-{index}" for index in range(30)), source="test")
        output = self.out.getvalue()
        self.assertIn("space/enter/q", output)
        self.assertNotIn("line-29", output)

    def test_tiny_terminal_cats_instead_of_paging(self):
        shell = self.make_shell(interactive=True, caps=make_caps(rows=3),
                                key_source=lambda n: "q")
        shell.page("\n".join(f"line-{index}" for index in range(10)))
        self.assertIn("line-9", self.out.getvalue())

    def test_page_reads_stdin(self):
        self.assertEqual(self.shell.execute("echo piped | page"), 0)
        self.assertIn("piped", self.text())

    def test_page_file_and_stdin_forms(self):
        self.assertEqual(self.shell.execute("page"), 2)


class TestAdaptiveCommands(ShellCase):
    def test_caps_names_the_depth_and_the_reason(self):
        self.assertEqual(self.shell.execute("caps"), 0)
        self.assertIn("256", self.text())
        self.assertIn("test", self.text())

    def test_doctor_runs_and_warnings_do_not_fail(self):
        self.assertEqual(self.shell.execute("doctor"), 0)
        self.assertIn("checks", self.text())
        self.assertIn("settings directory writable", self.text())

    def test_doctor_marks_low_colour_as_a_warning(self):
        mono = self.make_shell(caps=make_caps(tty=False, depth=MONO, unicode=False))
        self.assertEqual(mono.execute("doctor"), 0)
        self.assertIn("ascii", self.out.getvalue())

    def test_fetch_widescreen_has_the_logo(self):
        self.assertEqual(self.shell.execute("fetch"), 0)
        self.assertIn("StitchReaperOS", self.text())
        self.assertIn(self.shell.block, self.text())

    def test_fetch_narrow_drops_the_logo(self):
        narrow = self.make_shell(caps=make_caps(cols=50))
        self.assertEqual(narrow.execute("fetch"), 0)
        self.assertIn("StitchReaperOS", self.out.getvalue())
        self.assertNotIn(narrow.block, self.out.getvalue())

    def test_status_reports_terminal_and_audit(self):
        self.assertEqual(self.shell.execute("status"), 0)
        self.assertIn("terminal", self.text())
        self.assertIn("audit", self.text())

    def test_ver_reports_the_version_and_caps(self):
        self.assertEqual(self.shell.execute("ver"), 0)
        self.assertIn(commands.VERSION, self.text())
        self.assertIn("256 colour", self.text())

    def test_about_and_boot(self):
        self.assertEqual(self.shell.execute("about"), 0)
        self.assertEqual(self.shell.execute("boot"), 0)
        self.assertIn("firmware", self.text())


class TestThemeAndPrompt(ShellCase):
    def test_theme_lists_and_switches(self):
        self.assertEqual(self.shell.execute("theme"), 0)
        self.assertIn("prism", self.text())
        self.assertEqual(self.shell.execute("theme ember"), 0)
        self.assertEqual(self.shell.palette.name, "ember")

    def test_theme_drops_descriptions_when_narrow(self):
        narrow = self.make_shell(caps=make_caps(cols=50))
        self.assertEqual(narrow.execute("theme"), 0)
        output = narrow.out.getvalue()
        self.assertIn("prism", output)
        self.assertNotIn("guild default", output)

    def test_theme_rejects_unknown(self):
        self.assertEqual(self.shell.execute("theme chartreuse"), 1)
        self.assertIn("unknown palette", self.plain())

    def test_theme_next_cycles(self):
        names = theme.names()
        self.shell.config.palette = names[0]
        self.shell.reload_theme()
        self.shell.execute("theme next")
        self.assertEqual(self.shell.palette.name, names[1])

    def test_theme_auto_picks_mono_without_colour(self):
        mono = self.make_shell(caps=make_caps(depth=MONO, tty=False))
        self.assertEqual(mono.execute("theme auto"), 0)
        self.assertEqual(mono.palette.name, "mono")

    def test_palette_renders_per_depth(self):
        deep = theme.get("prism", ANSI256)
        shallow = theme.get("prism", MONO)
        self.assertIn("\x1b[38;5;", deep.user)
        self.assertEqual(shallow.user, "")
        self.assertIn("\x1b[38;2;", theme.get("prism", 1 << 24).user)

    def test_prompt_sets_a_mode(self):
        self.assertEqual(self.shell.execute("prompt short"), 0)
        self.assertEqual(self.shell.config.prompt, "short")

    def test_prompt_rejects_unknown_mode(self):
        self.assertEqual(self.shell.execute("prompt enormous"), 1)

    def test_prompt_is_measured_and_marked_for_readline(self):
        shell = self.make_shell(interactive=True)
        with mock.patch.object(Caps, "resize", lambda self: self):
            full = shell.prompt()
        # The markers wrap the escape sequences only: readline must still count
        # the visible text, or it breaks a wrapped command in the wrong place.
        self.assertIn("\001", full)
        self.assertIn("\001\x1b", full)
        self.assertNotIn("\001fb8", full)
        visible = re.sub(r"\x1b\[[0-9;]*m|\001|\002", "", full)
        self.assertIn("@", visible)
        self.assertTrue(visible.endswith("$ "), repr(visible))

    def test_narrow_prompt_falls_back_to_minimal(self):
        shell = self.make_shell(interactive=False, caps=make_caps(cols=20))
        with mock.patch.object(Caps, "resize", lambda self: self):
            prompt = shell.prompt()
        plain = re.sub(r"\x1b\[[0-9;]*m", "", prompt)
        self.assertTrue(plain.endswith("$ "), plain)
        self.assertLessEqual(len(plain), 20)

    def test_prompt_modes_choose_different_content(self):
        shell = self.make_shell(interactive=False, caps=make_caps(cols=100))
        with mock.patch.object(Caps, "resize", lambda self: self):
            for mode, needle in (("full", "@"), ("short", os.path.basename(os.getcwd())),
                                 ("minimal", "$")):
                shell.config.prompt = mode
                self.assertIn(needle, shell.prompt())


class TestConfigCommand(ShellCase):
    def test_set_get_and_reset(self):
        self.assertEqual(self.shell.execute("config set palette ice"), 0)
        self.assertEqual(self.shell.palette.name, "ice")
        self.assertTrue((self.home / "config.json").exists())
        self.out = io.StringIO()
        self.shell.out = self.out
        self.assertEqual(self.shell.execute("config get palette"), 0)
        self.assertIn("ice", self.text())
        self.assertEqual(self.shell.execute("config reset"), 0)
        self.assertEqual(self.shell.palette.name, "prism")
        self.assertEqual(self.shell.aliases, {})

    def test_invalid_setting_is_refused_without_saving(self):
        self.assertEqual(self.shell.execute("config set palette nope"), 1)
        self.assertIn("palette must be", self.plain())

    def test_path_and_show(self):
        self.assertEqual(self.shell.execute("config path"), 0)
        self.assertIn("config.json", self.text())
        self.out = io.StringIO()
        self.shell.out = self.out
        self.assertEqual(self.shell.execute("config"), 0)
        self.assertIn("palette", self.text())


class TestLog(ShellCase):
    def test_audit_records_commands_and_statuses(self):
        self.assertEqual(self.shell.execute("log start"), 0)
        self.shell.execute("echo audited")
        self.shell.execute("calc 1/0")
        self.assertEqual(self.shell.execute("log stop"), 0)
        path = self.shell.audit.path
        self.assertIsNotNone(path)
        content = path.read_text(encoding="utf-8")
        self.assertIn("echo audited", content)
        self.assertIn("[  1] calc 1/0", content)

    def test_status_reports_state(self):
        self.shell.execute("log status")
        self.assertIn("auditing  no", self.text())
        self.shell.execute("log start")
        self.out = io.StringIO()
        self.shell.out = self.out
        self.shell.execute("log status")
        self.assertIn("auditing  yes", self.text())

    def test_stop_is_idempotent(self):
        self.assertEqual(self.shell.execute("log stop"), 0)

    def test_log_path(self):
        self.assertEqual(self.shell.execute("log path"), 0)
        self.assertIn("session.log", self.text())


class TestTime(ShellCase):
    def test_time_measures_and_keeps_the_status(self):
        self.assertEqual(self.shell.execute("time calc 6*7"), 0)
        self.assertIn("42", self.text())
        timing = self.shell.err.getvalue()
        self.assertIn("real", timing)
        self.assertIn("status 0", timing)

    def test_time_reports_a_failing_status(self):
        self.assertEqual(self.shell.execute("time calc 1/0"), 1)
        self.assertIn("status 1", self.shell.err.getvalue())

    def test_time_needs_a_command(self):
        self.assertEqual(self.shell.execute("time"), 2)


class TestPipelines(ShellCase):
    def test_builtin_pipeline_hashes_help_output(self):
        self.shell.execute("help")
        help_text = self.text()
        self.out.seek(0)
        self.out.truncate(0)
        expected = hashlib.sha256(help_text.encode()).hexdigest()
        self.assertEqual(self.shell.execute("help | hash"), 0)
        self.assertIn(expected, self.text())

    def test_builtin_pipeline_feeds_apropos(self):
        self.assertEqual(self.shell.execute("help | apropos alias"), 0)
        self.assertIn("alias", self.text())

    def test_builtin_pipeline_to_page(self):
        self.assertEqual(self.shell.execute("help | page"), 0)
        self.assertIn("list commands", self.text())

    def test_quoted_pipe_is_not_a_pipeline(self):
        self.assertEqual(self.shell.execute("echo 'a|b'"), 0)
        self.assertEqual(self.text().strip(), "a|b")

    def test_split_refuses_lines_the_host_shell_owns(self):
        for line in ("echo a > f", "echo a; echo b", "echo a && echo b",
                     "echo a || echo b", "echo `date`", "echo a &",
                     "echo $(date)"):
            self.assertIsNone(self.shell._split_pipeline(line), line)

    def test_split_respects_quotes(self):
        self.assertEqual(self.shell._split_pipeline("echo 'x|y'"), ["echo 'x|y'"])
        self.assertEqual(self.shell._split_pipeline("echo a | calc"), ["echo a", "calc"])

    def test_external_to_pager_is_captured(self):
        self.assertEqual(self.shell.execute("printf 'alpha\\nbeta\\n' | page"), 0)
        self.assertIn("alpha", self.text())
        self.assertIn("beta", self.text())

    def test_external_pipeline_still_reaches_the_host_shell(self):
        completed = __import__("subprocess").run(
            [__import__("sys").executable, "-m", "stitchreaperos.terminal.shell",
             "--no-banner", "-c", "printf 'a\\nb\\n' | wc -l"],
            capture_output=True, text=True, timeout=30,
            cwd=str(Path(__file__).resolve().parents[2]),
            env={**os.environ, "STITCHRIP_HOME": str(self.home)})
        self.assertEqual(completed.returncode, 0)
        self.assertIn("2", completed.stdout)


class TestShortenPath(unittest.TestCase):
    def test_short_paths_are_untouched(self):
        from stitchreaperos.terminal.shell import shorten_path

        self.assertEqual(shorten_path("/one/two", 40), "/one/two")

    def test_long_paths_keep_whole_components(self):
        from stitchreaperos.terminal.shell import shorten_path

        result = shorten_path("/one/two/three/four", 10)
        self.assertTrue(result.startswith("..."), result)
        self.assertLessEqual(len(result), 10, result)
        self.assertTrue(result.endswith("four"), result)
        self.assertNotIn("/t", result.replace("...", ""))


class TestCompletion(ShellCase):
    def test_command_names_complete(self):
        self.assertIn("help", self.shell._completions("he"))
        self.assertIn("doctor", self.shell._completions("doc"))

    def test_aliases_complete(self):
        self.shell.aliases["deploy"] = "ver"
        self.assertIn("deploy", self.shell._completions("dep"))

    def test_theme_names_complete(self):
        self.assertIn("matrix", self.shell._completions("theme mat"))
        self.assertIn("ember", self.shell._completions("theme em"))

    def test_config_keys_complete(self):
        self.assertIn("palette", self.shell._completions("config get pal"))

    def test_paths_complete(self):
        (self.home / "folder").mkdir()
        (self.home / "file.txt").write_text("x")
        self.assertIn("folder" + os.sep, self.shell._completions("cd fold"))
        self.assertIn("file.txt", self.shell._completions("page file"))

    def test_env_names_complete(self):
        os.environ["STITCHRIP_COMPLETE_ME"] = "1"
        try:
            self.assertIn("STITCHRIP_COMPLETE_ME",
                          self.shell._completions("export STITCHRIP_COMP"))
        finally:
            os.environ.pop("STITCHRIP_COMPLETE_ME")


class TestExitCodes(ShellCase):
    def test_exit_carries_a_status(self):
        self.assertEqual(self.shell.run(["exit 7"]), 7)
        self.assertEqual(self.shell.exit_status, 7)

    def test_exit_zero_clears_a_previous_failure(self):
        self.assertEqual(self.shell.run(["calc 1/0", "exit 0"]), 0)

    def test_bare_exit_uses_the_last_status(self):
        self.assertEqual(self.shell.run(["sh -c 'exit 4'", "exit"]), 4)

    def test_clear_emits_erase(self):
        self.shell.execute("clear")
        self.assertIn("\x1b[2J\x1b[H", self.text())

    def test_bad_exit_code(self):
        self.assertEqual(self.shell.execute("exit nonsense"), 2)

    def test_cd_dash_returns(self):
        first = self.home
        other = self.home / "other"
        other.mkdir()
        self.shell.execute(f"cd {other}")
        self.shell.execute("cd -")
        self.assertEqual(Path(os.getcwd()).resolve(), first.resolve())


class TestMixedPipelines(ShellCase):
    def test_external_produces_for_a_builtin(self):
        self.assertEqual(self.shell.execute("printf '6*7\\n' | calc"), 0)
        self.assertIn("42", self.text())

    def test_builtin_produces_for_an_external(self):
        self.assertEqual(self.shell.execute("calc 6*7 | wc -c"), 0)
        self.assertIn("3", self.text())

    def test_external_external_builtin_chain(self):
        self.assertEqual(self.shell.execute("printf 'a\\nb\\n' | wc -l | calc"), 0)
        self.assertIn("2", self.text())

    def test_builtin_external_builtin_chain(self):
        self.assertEqual(self.shell.execute("calc 6*7 | wc -c | calc"), 0)
        self.assertIn("3", self.text())

    def test_external_builtin_external_chain(self):
        self.assertEqual(self.shell.execute("printf '5\\n' | calc | wc -c"), 0)
        self.assertIn("2", self.text())

    def test_three_builtin_stages(self):
        self.assertEqual(self.shell.execute("echo 6*7 | calc | calc"), 0)
        self.assertIn("42", self.text())

    def test_external_stderr_does_not_become_stdin(self):
        status = self.shell.execute("sh -c 'echo oops >&2' | calc")
        self.assertEqual(status, 2)
        self.assertIn("oops", self.text())

    def test_last_external_stage_sets_the_status(self):
        self.assertEqual(self.shell.execute("calc 1/0 | sh -c 'exit 5'"), 5)

    def test_mixed_pipeline_to_page(self):
        self.assertEqual(self.shell.execute("printf 'alpha\\nbeta\\n' | page"), 0)
        self.assertIn("alpha", self.text())
        self.assertIn("beta", self.text())

    def test_mixed_pipeline_output_is_audited(self):
        self.shell.execute("log start")
        self.shell.execute("printf '6*7\\n' | calc")
        self.shell.execute("log stop")
        content = self.shell.audit.path.read_text(encoding="utf-8")
        self.assertIn("| 6*7", content)


class TestAuditOutput(ShellCase):
    def test_external_stdout_and_stderr_are_captured(self):
        self.assertEqual(self.shell.execute("log start"), 0)
        self.shell.execute("printf 'audited-line\\n'")
        self.shell.execute("sh -c 'echo err-line >&2; echo out-line'")
        self.shell.execute("log stop")
        content = self.shell.audit.path.read_text(encoding="utf-8")
        self.assertIn("| audited-line", content)
        self.assertIn("| err-line", content)
        self.assertIn("| out-line", content)

    def test_output_reaches_the_terminal_while_audited(self):
        self.shell.execute("log start")
        self.shell.execute("printf 'visible\\n'")
        self.shell.execute("log stop")
        self.assertIn("visible", self.text())

    def test_partial_line_is_flushed_on_stop(self):
        self.shell.execute("log start")
        self.shell.execute("printf 'no-newline'")
        self.shell.execute("log stop")
        self.assertIn("no-newline", self.shell.audit.path.read_text(encoding="utf-8"))

    def test_status_states_the_pipe_cost(self):
        self.shell.execute("log start")
        self.out.seek(0)
        self.out.truncate(0)
        self.shell.execute("log status")
        self.assertIn("children see a pipe", self.text())
        self.shell.execute("log stop")


class TestResolutionSources(ShellCase):
    def test_alias_builtin_external_and_direct_sources(self):
        self.shell.aliases["mine"] = "ver"
        script = self.home / "direct-script"
        script.write_text("#!/bin/sh\n", encoding="utf-8")
        script.chmod(0o755)
        self.assertEqual(self.shell.execute("type mine ver python3"), 0)
        text = self.plain()
        self.assertIn("mine is aliased to 'ver' (alias)", text)
        self.assertIn("ver is a StitchRIP builtin (builtin)", text)
        self.assertIn("python3 is /", text)
        self.assertIn("(PATH)", text)
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute(f"type {script}"), 0)
        self.assertIn("(direct)", self.plain())

    def test_which_reports_an_absolute_path_and_source(self):
        self.assertEqual(self.shell.execute("which python3"), 0)
        line = self.plain().strip()
        self.assertTrue(line.startswith(os.sep), line)
        self.assertIn("(PATH)", line)

    def test_which_reports_alias_and_builtin_sources(self):
        self.shell.aliases["mine"] = "ver"
        self.assertEqual(self.shell.execute("which mine ver"), 0)
        text = self.plain()
        self.assertIn("mine is aliased to 'ver' (alias)", text)
        self.assertIn("ver is a StitchRIP builtin (builtin)", text)

    def test_missing_type_suggests(self):
        self.assertEqual(self.shell.execute("type hlep"), 1)
        self.assertIn("help", self.plain())


class TestVariables(ShellCase):
    def test_set_is_not_exported_until_export(self):
        name = "STITCHRIP_SET_VAR"
        self.assertEqual(self.shell.execute(f"set {name}=bar"), 0)
        self.assertEqual(self.shell.variables[name], "bar")
        self.assertNotIn(name, os.environ)
        self.assertEqual(self.shell.execute(f"env {name}"), 1)
        self.assertIn("not exported", self.plain())
        self.assertEqual(self.shell.execute(f"export {name}"), 0)
        self.assertEqual(os.environ[name], "bar")
        self.assertEqual(self.shell.execute(f"set {name}"), 0)
        self.assertIn("(exported)", self.plain())
        os.environ.pop(name, None)

    def test_set_reads_and_lists(self):
        self.shell.execute("set ZED=last")
        self.shell.execute("set ALPHA=first")
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("set"), 0)
        lines = self.text().splitlines()
        self.assertLess(next(i for i, line in enumerate(lines) if line.startswith("ALPHA")),
                        next(i for i, line in enumerate(lines) if line.startswith("ZED")))
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("set ALPHA"), 0)
        self.assertIn("ALPHA=first", self.text())

    def test_set_reads_an_exported_variable_with_a_marker(self):
        os.environ["STITCHRIP_TEST_VALUE"] = "exported"
        self.assertEqual(self.shell.execute("set STITCHRIP_TEST_VALUE"), 0)
        self.assertIn("(exported)", self.plain())

    def test_invalid_names_and_missing_variables(self):
        self.assertEqual(self.shell.execute("set 1BAD=x"), 1)
        self.assertEqual(self.shell.execute("set NOT_SET_ANYWHERE"), 1)

    def test_unset_removes_both_copies(self):
        self.shell.execute("export STITCHRIP_TEST_VALUE=one")
        self.assertEqual(self.shell.execute("unset STITCHRIP_TEST_VALUE"), 0)
        self.assertNotIn("STITCHRIP_TEST_VALUE", os.environ)
        self.assertNotIn("STITCHRIP_TEST_VALUE", self.shell.variables)


class TestAliasRemoveAndCycles(ShellCase):
    def test_a_cycle_is_refused_not_recursed(self):
        self.assertEqual(self.shell.execute("alias a=b"), 0)
        self.assertEqual(self.shell.execute("alias b=a"), 1)
        self.assertIn("cycle", self.plain())
        self.assertNotIn("b", self.shell.aliases)

    def test_remove(self):
        self.shell.execute("alias gone=ver")
        self.assertEqual(self.shell.execute("alias --remove gone"), 0)
        self.assertNotIn("gone", self.shell.aliases)
        self.assertEqual(self.shell.execute("alias --remove gone"), 1)
        self.assertEqual(self.shell.execute("alias --remove"), 2)

    def test_listing_is_sorted(self):
        self.shell.aliases.update({"zeta": "ver", "alpha": "ver"})
        self.shell.execute("alias")
        lines = [line for line in self.plain().splitlines() if line.strip()]
        self.assertLess(next(i for i, line in enumerate(lines) if line.startswith("alpha")),
                        next(i for i, line in enumerate(lines) if line.startswith("zeta")))


class TestSourceStrict(ShellCase):
    def write(self, body: str) -> Path:
        path = self.home / "boot.stitch"
        path.write_text(body, encoding="utf-8")
        return path

    def test_normal_mode_continues_and_numbers_the_failure(self):
        path = self.write("calc 1/0\necho after\n")
        self.assertEqual(self.shell.execute(f"source {path}"), 0)
        self.assertIn("boot.stitch:1: status 1", self.plain())
        self.assertIn("after", self.plain())

    def test_strict_mode_stops_at_the_first_failure(self):
        path = self.write("calc 1/0\necho after\n")
        self.assertEqual(self.shell.execute(f"source --strict {path}"), 1)
        self.assertIn("boot.stitch:1: status 1", self.plain())
        self.assertIn("stopped by --strict", self.plain())
        self.assertNotIn("after", self.plain())

    def test_strict_short_flag(self):
        path = self.write("calc 1/0\necho after\n")
        self.assertEqual(self.shell.execute(f"source -s {path}"), 1)
        self.assertNotIn("after", self.plain())


class TestExec(ShellCase):
    def test_no_argument(self):
        self.assertEqual(self.shell.execute("exec"), 2)

    def test_builtin_is_refused(self):
        self.assertEqual(self.shell.execute("exec ver"), 126)
        self.assertIn("builtin", self.plain())

    def test_missing_is_127(self):
        self.assertEqual(self.shell.execute("exec not-a-real-command-xyz"), 127)

    def test_alias_is_refused(self):
        self.shell.aliases["ll"] = "ls -l"
        self.assertEqual(self.shell.execute("exec ll"), 126)
        self.assertIn("alias", self.plain())

    def test_exec_replaces_the_process_and_propagates_status(self):
        with tempfile.TemporaryDirectory() as home:
            completed = subprocess.run(
                [sys.executable, "-m", "stitchreaperos.terminal.shell", "--no-banner",
                 "-c", "exec sh -c 'exit 7'"],
                capture_output=True, text=True, timeout=30,
                cwd=str(Path(__file__).resolve().parents[2]),
                env={**os.environ, "STITCHRIP_HOME": home})
        self.assertEqual(completed.returncode, 7)


class TestSuggestions(ShellCase):
    def test_misspelled_command_suggests_the_nearest(self):
        self.assertEqual(self.shell.execute("hlep"), 127)
        self.assertIn("command not found", self.plain())
        self.assertIn("help", self.plain())

    def test_help_unknown_suggests_and_names_groups(self):
        self.assertEqual(self.shell.execute("help hlep"), 1)
        self.assertIn("did you mean", self.plain())
        self.assertIn("help <group>", self.plain())

    def test_no_suggestion_for_nonsense(self):
        self.assertEqual(self.shell.execute("zzzzzzzz"), 127)
        self.assertNotIn("did you mean", self.plain())

    def test_assignment_is_left_to_the_host_shell(self):
        # The child only sees the value if the prefix reached the host shell.
        self.assertEqual(
            self.shell.execute('FOO=assignment sh -c \'test "$FOO" = assignment\''), 0)


class TestTimeJson(ShellCase):
    def test_builtin_output_is_captured_in_json(self):
        self.assertEqual(self.shell.execute("time --json calc 6*7"), 0)
        payload = json.loads(self.text())
        # The command field is replayable shell text, so shlex quotes the glob.
        self.assertEqual(payload["command"], "calc '6*7'")
        self.assertEqual(payload["status"], 0)
        self.assertEqual(payload["output"], "42\n")
        for key in ("real_s", "user_s", "sys_s"):
            self.assertGreaterEqual(payload[key], 0)
            self.assertIsInstance(payload[key], (int, float))

    def test_external_output_is_captured_in_json(self):
        self.assertEqual(self.shell.execute("time --json sh -c 'printf hi'"), 0)
        payload = json.loads(self.text())
        self.assertEqual(payload["output"], "hi")
        self.assertEqual(payload["status"], 0)

    def test_failing_status_is_reported(self):
        self.assertEqual(self.shell.execute("time --json calc 1/0"), 1)
        payload = json.loads(self.text())
        self.assertEqual(payload["status"], 1)
        self.assertIn("division by zero", payload["output"])

    def test_json_needs_a_command(self):
        self.assertEqual(self.shell.execute("time --json"), 2)


class TestCapsAndDoctorFields(ShellCase):
    def test_caps_reports_paste_signals_and_effective_depth(self):
        self.assertEqual(self.shell.execute("caps"), 0)
        text = self.plain()
        self.assertIn("paste", text)
        self.assertIn("signals", text)
        self.assertIn("colour eff", text)

    def test_doctor_reports_paste_and_resize(self):
        self.assertEqual(self.shell.execute("doctor"), 0)
        text = self.plain()
        self.assertIn("bracketed paste", text)
        self.assertIn("resize signals", text)

    def test_doctor_gives_fixes_for_plain_paste_and_no_winch(self):
        caps = make_caps()
        plain = self.make_shell(caps=caps.__class__(**{**caps.__dict__, "paste": "plain",
                                                       "signals": ()}))
        self.assertEqual(plain.execute("doctor"), 0)
        text = plain.out.getvalue()
        self.assertIn("STITCHRIP_PASTE", text)
        self.assertIn("SIGWINCH", text)

    def test_caps_json_command_emits_the_stable_schema(self):
        self.assertEqual(self.shell.execute("caps --json"), 0)
        payload = json.loads(self.plain())
        for key in ("cols", "rows", "depth", "depth_name", "depth_reason",
                    "paste", "signals", "platform_label", "config"):
            self.assertIn(key, payload)
        self.assertEqual(payload["cols"], 100)

    def test_caps_cli_is_valid_json(self):
        completed = subprocess.run(
            [sys.executable, "-m", "stitchreaperos.terminal.shell", "--caps"],
            capture_output=True, text=True, timeout=30,
            cwd=str(Path(__file__).resolve().parents[2]))
        self.assertEqual(completed.returncode, 0)
        payload = json.loads(completed.stdout)
        self.assertIn("paste", payload)
        self.assertIn("signals", payload)
        self.assertIn("color_depth_effective", payload)


class TestResizeMidCommand(ShellCase):
    def test_on_resize_updates_the_measured_size(self):
        with mock.patch.object(Caps, "resize", lambda self: make_caps(rows=20, cols=60)):
            self.shell.on_resize()
        self.assertEqual((self.shell.rows, self.shell.cols), (20, 60))
        self.assertEqual(self.shell.resize_count, 1)

    def test_pager_repages_when_the_window_shrinks(self):
        text = "\n".join(f"line-{index}" for index in range(30))
        keys = iter(" " * 40)
        shell = self.make_shell(interactive=True, key_source=lambda n: next(keys),
                                caps=make_caps(rows=10, cols=80))
        shell.page(text)
        baseline = shell.out.getvalue().count("space/enter/q")

        shell2 = self.make_shell(interactive=True, key_source=lambda n: " ",
                                 caps=make_caps(rows=10, cols=80))

        shrunk = False

        def shrink(*_):
            nonlocal shrunk
            if not shrunk:
                shrunk = True
                with mock.patch.object(Caps, "resize", lambda self: make_caps(rows=6, cols=80)):
                    shell2.on_resize()
            return " "

        shell2._key_source = shrink
        shell2.page(text)
        resized = shell2.out.getvalue().count("space/enter/q")
        self.assertGreater(resized, baseline)
        self.assertEqual(shell2.resize_count, 1)


class TestEscapedCompletion(ShellCase):
    def test_escaped_space_file(self):
        (self.home / "my file.txt").write_text("contents", encoding="utf-8")
        self.assertIn("my\\ file.txt", self.shell._completions("page my\\ f"))
        self.assertIn("my\\ file.txt", self.shell._completions("cd my\\ f"))

    def test_single_quoted_directory(self):
        (self.home / "dir with space").mkdir()
        self.assertIn("'dir with space/'", self.shell._completions("cd 'dir"))

    def test_double_quoted_directory(self):
        (self.home / "dir with space").mkdir()
        self.assertIn('"dir with space/"', self.shell._completions('cd "dir'))

    def test_complete_trims_the_part_readline_already_has(self):
        (self.home / "my file.txt").write_text("contents", encoding="utf-8")
        with mock.patch("stitchreaperos.terminal.shell._readline_buffer",
                        return_value="page my\\ f"):
            self.assertEqual(self.shell.complete("f", 0), "file.txt")

    def test_last_word_respects_escapes_and_quotes(self):
        from stitchreaperos.terminal.shell import _last_word

        self.assertEqual(_last_word("page my\\ f"), "my\\ f")
        self.assertEqual(_last_word("cd 'dir with"), "'dir with")
        self.assertEqual(_last_word("cd "), "")


class TestExpansion(ShellCase):
    def test_variables_expand_in_builtins_and_quotes_are_respected(self):
        self.assertEqual(self.shell.execute("set NAME=world"), 0)
        self.assertEqual(self.shell.execute("echo hello $NAME"), 0)
        self.assertIn("hello world", self.plain())
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("echo '${NAME}' \"$NAME\""), 0)
        self.assertIn("${NAME} world", self.plain())

    def test_variable_values_field_split_unquoted(self):
        self.shell.execute("set PAIR='two words'")
        self.assertEqual(self.shell.execute("time --json printf '<%s>\\n' $PAIR"), 0)
        self.assertEqual(json.loads(self.text())["output"], "<two>\n<words>\n")
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute('time --json printf \'<%s>\\n\' "$PAIR"'), 0)
        self.assertEqual(json.loads(self.text())["output"], "<two words>\n")

    def test_status_escaped_dollar_and_braced_names(self):
        self.assertEqual(self.shell.execute("calc 1/0"), 1)
        self.assertEqual(self.shell.execute("echo status=$?"), 0)
        self.assertIn("status=1", self.plain())
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("echo \\$NAME ${NAME}"), 0)
        self.assertIn("$NAME", self.plain())

    def test_tilde_expands_only_when_unquoted(self):
        self.assertEqual(self.shell.execute("echo ~"), 0)
        self.assertIn(os.path.expanduser("~"), self.plain())
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute('echo "~" \'~\''), 0)
        self.assertEqual(self.plain().strip(), "~ ~")

    def test_tilde_path_with_escaped_space(self):
        target = self.home / "space home"
        target.mkdir()
        previous = os.environ.get("HOME")
        os.environ["HOME"] = str(self.home)
        try:
            self.assertEqual(self.shell.execute("cd ~/space\\ home"), 0)
            self.assertEqual(Path(os.getcwd()).resolve(), target.resolve())
        finally:
            if previous is None:
                os.environ.pop("HOME", None)
            else:
                os.environ["HOME"] = previous

    def test_unterminated_expansion_is_a_parse_error(self):
        self.assertEqual(self.shell.execute("echo ${NAME"), 2)
        self.assertIn("unterminated", self.plain())


class TestDirectoryStack(ShellCase):
    def test_push_pop_and_list(self):
        one = self.home / "one"
        two = self.home / "two"
        one.mkdir()
        two.mkdir()
        self.assertEqual(self.shell.execute(f"pushd {one}"), 0)
        self.assertEqual(self.shell.execute(f"pushd {two}"), 0)
        self.assertIn("one", self.shell.directory_stack[-1])
        self.assertEqual(self.shell.execute("dirs"), 0)
        self.assertIn(str(two), self.plain())
        self.assertEqual(self.shell.execute("popd"), 0)
        self.assertEqual(Path(os.getcwd()).resolve(), one.resolve())
        self.assertEqual(self.shell.execute("popd"), 0)
        self.assertEqual(Path(os.getcwd()).resolve(), self.home.resolve())
        self.assertEqual(self.shell.execute("popd"), 1)

    def test_pushd_without_argument_swaps_and_dirs_clear(self):
        one = self.home / "one"
        one.mkdir()
        self.assertEqual(self.shell.execute(f"pushd {one}"), 0)
        self.assertEqual(self.shell.execute("pushd"), 0)
        self.assertEqual(Path(os.getcwd()).resolve(), self.home.resolve())
        self.assertEqual(self.shell.execute("dirs -c"), 0)
        self.assertEqual(self.shell.directory_stack, [])
        self.assertEqual(self.shell.execute("pushd"), 1)


class TestTestAndRead(ShellCase):
    def test_file_string_and_numeric_tests(self):
        target = self.home / "file.txt"
        target.write_text("x", encoding="utf-8")
        self.assertEqual(self.shell.execute(f"test -f {target}"), 0)
        self.assertEqual(self.shell.execute("test -d ."), 0)
        self.assertEqual(self.shell.execute("test ! -e /no/such/path"), 0)
        self.assertEqual(self.shell.execute("test alpha = alpha"), 0)
        self.assertEqual(self.shell.execute("test 7 -gt 3"), 0)
        self.assertEqual(self.shell.execute("[ -n value ]"), 0)
        self.assertEqual(self.shell.execute("test 3 -gt 9"), 1)

    def test_bad_test_operands_are_status_two(self):
        self.assertEqual(self.shell.execute("test 3 -zz 4"), 2)
        self.assertEqual(self.shell.execute("test a b c d"), 2)

    def test_read_from_a_pipeline(self):
        self.assertEqual(self.shell.execute("printf 'alpha beta gamma\\n' | read A B"), 0)
        self.assertEqual(self.shell.variables["A"], "alpha")
        self.assertEqual(self.shell.variables["B"], "beta gamma")
        self.assertEqual(self.shell.execute("echo A=$A B=$B"), 0)
        self.assertIn("A=alpha B=beta gamma", self.plain())

    def test_read_one_name_keeps_spaces_and_raw_keeps_backslash(self):
        self.shell.execute("printf 'alpha beta\\n' | read LINE")
        self.assertEqual(self.shell.variables["LINE"], "alpha beta")
        with mock.patch("sys.stdin", io.StringIO("a\\b\n")):
            self.assertEqual(self.shell.execute("read -r RAW"), 0)
        self.assertEqual(self.shell.variables["RAW"], "a\\b")

    def test_read_eof_returns_one(self):
        self.assertEqual(self.shell.execute("printf '' | read MISSING"), 1)


class TestSourceArguments(ShellCase):
    def write_script(self) -> Path:
        path = self.home / "args.stitch"
        path.write_text(
            "echo zero=$0 count=$# one=$1 two=$2\n"
            "shift\n"
            "echo shifted=$# first=$1\n"
            "return 7\n"
            "echo unreachable\n",
            encoding="utf-8")
        return path

    def test_arguments_shift_and_return(self):
        path = self.write_script()
        self.assertEqual(self.shell.execute(f"source {path} alpha 'two words'"), 7)
        text = self.plain()
        self.assertIn(f"zero={path} count=2 one=alpha two=two words", text)
        self.assertIn("shifted=1 first=two words", text)
        self.assertNotIn("unreachable", text)
        self.assertEqual(self.shell.positional, [])

    def test_return_outside_a_source_is_refused(self):
        self.assertEqual(self.shell.execute("return 3"), 1)
        self.assertIn("not in a sourced file", self.plain())

    def test_shift_without_arguments_fails(self):
        self.assertEqual(self.shell.execute("shift"), 1)


class TestResolutionAll(ShellCase):
    def test_which_and_type_report_every_path_match(self):
        first = self.home / "bin-one"
        second = self.home / "bin-two"
        first.mkdir()
        second.mkdir()
        for folder in (first, second):
            script = folder / "v4prog"
            script.write_text("#!/bin/sh\n", encoding="utf-8")
            script.chmod(0o755)
        old = os.environ.get("PATH", "")
        os.environ["PATH"] = os.pathsep.join((str(first), str(second), old))
        try:
            self.assertEqual(self.shell.execute("which -a v4prog"), 0)
            text = self.plain()
            self.assertIn(str(first / "v4prog"), text)
            self.assertIn(str(second / "v4prog"), text)
            self.out.seek(0)
            self.out.truncate(0)
            self.assertEqual(self.shell.execute("type -a v4prog"), 0)
            self.assertIn(str(first / "v4prog"), self.plain())
            self.assertIn(str(second / "v4prog"), self.plain())
        finally:
            os.environ["PATH"] = old

    def test_all_reports_alias_builtin_and_path(self):
        self.shell.aliases["v4alias"] = "ver"
        self.assertEqual(self.shell.execute("which -a v4alias"), 0)
        self.assertIn("aliased to 'ver'", self.plain())
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("type -a ver"), 0)
        self.assertIn("StitchRIP builtin", self.plain())


class TestHistoryEditing(ShellCase):
    def test_delete_and_append(self):
        self.shell.run(["echo one", "echo two"])
        self.assertEqual(self.shell.execute("history -s 'manual entry'"), 0)
        self.assertIn("manual entry", self.shell.history)
        self.assertEqual(self.shell.execute("history -d 1"), 0)
        self.assertNotIn("echo one", self.shell.history)
        self.assertIn("echo two", self.shell.history)
        self.assertEqual(self.shell.execute("history -d 99"), 1)


class TestTimeRepeat(ShellCase):
    def test_repeat_json_has_each_run_and_a_mean(self):
        self.assertEqual(self.shell.execute("time --repeat 3 --json calc 1+1"), 0)
        payload = json.loads(self.text())
        self.assertEqual(payload["repeat"], 3)
        self.assertEqual(len(payload["runs"]), 3)
        self.assertEqual(payload["output"], "2\n" * 3)
        for key in ("real_s", "user_s", "sys_s", "min_real_s", "max_real_s", "total_s"):
            self.assertIsInstance(payload[key], (int, float))
        self.assertEqual(payload["status"], 0)

    def test_repeat_human_summary_and_bad_count(self):
        self.assertEqual(self.shell.execute("time --repeat 2 calc 1+1"), 0)
        self.assertIn("2 runs", self.shell.err.getvalue())
        self.assertEqual(self.shell.execute("time --repeat 0 calc 1+1"), 2)
        self.assertEqual(self.shell.execute("time --repeat"), 2)


class TestDoctorJson(ShellCase):
    def test_json_lists_each_check_and_fix(self):
        self.assertEqual(self.shell.execute("doctor --json"), 0)
        payload = json.loads(self.text())
        self.assertTrue(any(item["label"] == "bracketed paste" for item in payload))
        for item in payload:
            self.assertIn(item["state"], ("ok", "warn", "fail"))
            self.assertIn("fix", item)

    def test_json_preserves_failure_status(self):
        with mock.patch("stitchreaperos.terminal.commands._doctor_checks",
                        return_value=[commands.Check("fail", "forced", "detail", "fix it")]):
            self.assertEqual(self.shell.execute("doctor --json"), 1)
        payload = json.loads(self.text())
        self.assertEqual(payload[0]["state"], "fail")


class TestDisplayWidth(ShellCase):
    def test_wide_and_combining_characters(self):
        self.assertEqual(display_width("漢字"), 4)
        self.assertEqual(display_width("e\u0301"), 1)
        self.assertEqual(clip("漢字", 3), "漢…")
        self.assertEqual(pad("漢", 4), "漢  ")

    def test_table_and_prompt_stay_within_the_window(self):
        from stitchreaperos.terminal.commands import _table

        rows = [("名前", "値"), ("name", "value")]
        for line in _table(self.shell, rows):
            self.assertLessEqual(display_width(line), self.shell.cols)
        cwd = self.home / "漢字"
        cwd.mkdir()
        os.chdir(cwd)
        narrow = self.make_shell(caps=make_caps(cols=30))
        with mock.patch.object(Caps, "resize", lambda self: self):
            prompt = narrow.prompt()
        self.assertLessEqual(display_width(re.sub(r"\x1b\[[0-9;]*m", "", prompt)), 30)


class TestPagerWrapping(ShellCase):
    def test_long_lines_are_wrapped_to_the_window(self):
        self.shell.page("x" * 250)
        lines = self.text().splitlines()
        self.assertGreater(len(lines), 1)
        for line in lines:
            self.assertLessEqual(display_width(line), self.shell.cols)

    def test_ansi_is_not_counted_and_survives(self):
        lines = wrap_ansi("\x1b[31m" + "x" * 90 + "\x1b[0m", 30)
        self.assertGreater(len(lines), 1)
        for line in lines:
            self.assertLessEqual(display_width(line), 30)
        self.assertTrue(lines[0].startswith("\x1b[31m"))


class TestFetchHeight(ShellCase):
    def test_short_window_drops_logo_and_trims_facts(self):
        short = self.make_shell(caps=make_caps(rows=8, cols=100))
        self.assertEqual(short.execute("fetch"), 0)
        text = short.out.getvalue()
        self.assertNotIn(short.block, text)
        self.assertIn("more facts at this height", text)
        self.assertLessEqual(len(text.splitlines()), 7)


class TestPasteInShell(ShellCase):
    def test_marked_paste_becomes_one_command(self):
        self.assertEqual(self.shell.execute("echo \x1b[200~one\ntwo\x1b[201~"), 0)
        self.assertEqual(self.text().strip(), "one two")
        self.assertEqual(self.shell.history[-1], "echo one two")


if __name__ == "__main__":
    unittest.main()
