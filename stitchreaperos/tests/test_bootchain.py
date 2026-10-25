"""The /etc/stitch boot chain: discovery, ordering, strict execution and startup."""
from __future__ import annotations

import unittest
from pathlib import Path
from unittest import mock

from stitchreaperos.terminal import bootchain
from stitchreaperos.tests.test_commands import ShellCase


class TestBootChain(ShellCase):
    def chain(self, scripts: dict[str, str]) -> Path:
        root = self.home / "etc-stitch"
        root.mkdir(exist_ok=True)
        for name, body in scripts.items():
            (root / name).write_text(body, encoding="utf-8")
        return root

    def test_discovery_orders_by_stage_not_filename(self):
        root = self.chain({
            "99-shell.stitch": "echo shell\n",
            "50-session.stitch": "echo session\n",
            "03-vfs.stitch": "echo vfs\n",
            "02-kernel.stitch": "echo kernel\n",
            "01-firmware.stitch": "echo firmware\n",
        })
        plan = bootchain.discover(root)
        self.assertTrue(plan.exists)
        self.assertEqual([entry.label for entry in plan.entries],
                         ["FIRMWARE", "KERNEL", "VFS", "SESSION", "SHELL"])
        self.assertEqual(plan.ignored, ())

    def test_stage_name_variants_and_ignored_files(self):
        root = self.chain({
            "FIRMWARE.stitch": "echo f\n",
            "20_kernel.stitch": "echo k\n",
            "bootstrap.stitch": "echo not-run\n",
            "notes.txt": "not a script\n",
        })
        plan = bootchain.discover(root)
        self.assertEqual([entry.stage for entry in plan.entries], ["firmware", "kernel"])
        self.assertEqual([path.name for path in plan.ignored], ["bootstrap.stitch"])

    def test_missing_directory_is_not_an_error(self):
        plan = bootchain.discover(self.home / "absent")
        self.assertFalse(plan.exists)
        self.assertEqual(plan.entries, ())
        run = bootchain.run_boot_chain(self.shell, self.home / "absent", report=False)
        self.assertEqual(run.status, 0)
        self.assertEqual(run.completed, 0)

    def test_each_stage_receives_its_name_and_runs_in_order(self):
        root = self.chain({
            "01-firmware.stitch": "echo stage=$1\n",
            "02-kernel.stitch": "echo stage=$1\n",
            "03-vfs.stitch": "echo stage=$1\n",
        })
        run = bootchain.run_boot_chain(self.shell, root, report=False)
        self.assertTrue(run.ok)
        self.assertEqual(run.completed, 3)
        self.assertEqual(self.plain().splitlines(), ["stage=firmware", "stage=kernel", "stage=vfs"])

    def test_failure_stops_the_chain_and_returns_its_status(self):
        root = self.chain({
            "01-firmware.stitch": "echo firmware-ran\n",
            "02-kernel.stitch": "return 3\n",
            "03-vfs.stitch": "echo vfs-must-not-run\n",
        })
        run = bootchain.run_boot_chain(self.shell, root, report=False)
        self.assertEqual(run.status, 3)
        self.assertEqual([result.entry.label for result in run.results],
                         ["FIRMWARE", "KERNEL"])
        self.assertNotIn("vfs-must-not-run", self.plain())

    def test_boot_list_does_not_execute_and_boot_run_does(self):
        root = self.chain({"01-firmware.stitch": "echo firmware-ran\n"})
        self.assertEqual(self.shell.execute(f"boot --list {root}"), 0)
        self.assertIn("FIRMWARE", self.plain())
        self.assertNotIn("firmware-ran", self.plain())
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute(f"boot --run {root}"), 0)
        self.assertIn("firmware-ran", self.plain())
        self.assertIn("1 stage(s) completed", self.plain())

    def test_boot_run_reports_a_failed_stage(self):
        root = self.chain({
            "01-firmware.stitch": "echo started\n",
            "02-kernel.stitch": "return 3\n",
        })
        self.assertEqual(self.shell.execute(f"boot --run {root}"), 3)
        text = self.plain()
        self.assertIn("KERNEL failed with status 3", text)
        self.assertIn("stopped after 2 of 2", text)

    def test_boot_rejects_unknown_options_and_missing_chain(self):
        missing = self.home / "no-chain"
        self.assertEqual(self.shell.execute("boot --wat"), 2)
        self.assertEqual(self.shell.execute(f"boot --list {missing}"), 1)
        self.assertIn("not present", self.plain())
        self.assertEqual(self.shell.execute("boot --complete"), 2)
        self.assertEqual(self.shell.execute("boot --list --run"), 2)

    def test_startup_runs_the_chain_before_the_prompt(self):
        root = self.chain({"01-firmware.stitch": "echo startup=$1\n"})
        shell = self.make_shell(interactive=True)
        shell.boot_dir = root
        with mock.patch("builtins.input", side_effect=EOFError):
            self.assertEqual(shell.run(), 0)
        self.assertEqual(shell.boot_status, 0)
        self.assertEqual(len(shell.boot_results), 1)
        self.assertIn("startup=firmware", shell.out.getvalue())
        shell.close()

    def test_startup_boot_can_be_disabled_by_argument(self):
        root = self.chain({"01-firmware.stitch": "echo must-not-run\n"})
        shell = self.make_shell(interactive=True)
        shell.boot_enabled = False
        shell.boot_dir = root
        with mock.patch("builtins.input", side_effect=EOFError):
            shell.run()
        self.assertNotIn("must-not-run", shell.out.getvalue())
        shell.close()


if __name__ == "__main__":
    unittest.main()
