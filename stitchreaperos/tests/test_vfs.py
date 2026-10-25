"""Hybrid VFS: host bind mounts, memory mounts, path safety and shell commands."""
from __future__ import annotations

import io
import os
import tempfile
import unittest
from pathlib import Path

from stitchreaperos.terminal import bootchain
from stitchreaperos.terminal.config import Config
from stitchreaperos.terminal.shell import Shell
from stitchreaperos.terminal.vfs import Vfs, VfsError, mount_lines
from stitchreaperos.tests.test_commands import ShellCase


class VfsCase(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory(prefix="stitch-vfs-")
        self.home = Path(self.folder.name)
        self.vfs = Vfs()

    def tearDown(self):
        self.folder.cleanup()

    def source(self) -> Path:
        source = self.home / "source"
        source.mkdir()
        (source / "hello.txt").write_text("hello\n", encoding="utf-8")
        (source / "sub").mkdir()
        (source / "sub" / "nested.txt").write_text("nested\n", encoding="utf-8")
        return source


class TestHostMounts(VfsCase):
    def test_read_write_list_mkdir_and_remove(self):
        source = self.source()
        self.vfs.mount_host("/game", source)
        self.assertTrue(self.vfs.exists("/game/hello.txt"))
        self.assertEqual(self.vfs.read_text("/game/hello.txt"), "hello\n")
        self.assertEqual(self.vfs.listdir("/game"), ["hello.txt", "sub"])
        self.vfs.write_text("/game/new.txt", "new")
        self.assertEqual((source / "new.txt").read_text(encoding="utf-8"), "new")
        self.vfs.mkdir("/game/empty")
        self.assertTrue((source / "empty").is_dir())
        self.vfs.remove("/game/new.txt")
        self.assertFalse((source / "new.txt").exists())
        self.vfs.rmdir("/game/empty")
        self.assertFalse((source / "empty").exists())

    def test_relative_paths_use_cwd_and_cannot_escape_the_mount(self):
        self.vfs.mount_host("/game", self.source())
        self.assertEqual(self.vfs.read_text("hello.txt", "/game"), "hello\n")
        with self.assertRaises(VfsError):
            self.vfs.read_text("../outside", "/game")
        with self.assertRaises(VfsError):
            self.vfs.read_text("/game/../../outside")

    def test_host_symlink_outside_the_root_is_refused(self):
        if not hasattr(os, "symlink"):
            self.skipTest("symlinks are not available")
        source = self.source()
        outside = self.home / "outside.txt"
        outside.write_text("secret", encoding="utf-8")
        try:
            (source / "link").symlink_to(outside)
        except OSError as exc:
            self.skipTest(f"cannot create symlink: {exc}")
        self.vfs.mount_host("/game", source)
        with self.assertRaises(VfsError):
            self.vfs.read_text("/game/link")

    def test_read_only_refuses_writes_but_allows_reads(self):
        self.vfs.mount_host("/game", self.source(), read_only=True)
        self.assertEqual(self.vfs.read_text("/game/hello.txt"), "hello\n")
        with self.assertRaises(VfsError):
            self.vfs.write_text("/game/no.txt", "no")
        with self.assertRaises(VfsError):
            self.vfs.mkdir("/game/no-dir")
        with self.assertRaises(VfsError):
            self.vfs.remove("/game/hello.txt")

    def test_bad_sources_and_duplicate_points_are_rejected(self):
        self.assertRaises(VfsError, self.vfs.mount_host, "/a", self.home / "missing")
        file_source = self.home / "plain.txt"
        file_source.write_text("x", encoding="utf-8")
        self.assertRaises(VfsError, self.vfs.mount_host, "/a", file_source)
        self.vfs.mount_memory("/mem")
        self.assertRaises(VfsError, self.vfs.mount_memory, "/mem")
        self.assertRaises(VfsError, self.vfs.unmount, "/absent")


class TestMemoryMounts(VfsCase):
    def test_memory_tree_is_independent_and_writable(self):
        self.vfs.mount_memory("/mem")
        self.vfs.mkdir("/mem/dir")
        self.vfs.write_text("/mem/dir/file", "data")
        self.assertEqual(self.vfs.read_text("/mem/dir/file"), "data")
        self.assertEqual(self.vfs.listdir("/mem"), ["dir"])
        self.vfs.remove("/mem/dir/file")
        self.assertFalse(self.vfs.exists("/mem/dir/file"))
        self.vfs.rmdir("/mem/dir")
        self.assertFalse(self.vfs.exists("/mem/dir"))

    def test_memory_read_only_and_nonempty_rmdir(self):
        self.vfs.mount_memory("/ro", read_only=True)
        with self.assertRaises(VfsError):
            self.vfs.write_text("/ro/file", "x")
        self.vfs.mount_memory("/mem")
        self.vfs.mkdir("/mem/dir")
        self.vfs.write_text("/mem/dir/file", "x")
        with self.assertRaises(VfsError):
            self.vfs.rmdir("/mem/dir")
        with self.assertRaises(VfsError):
            self.vfs.rmdir("/mem")
        with self.assertRaises(VfsError):
            self.vfs.remove("/mem")

    def test_memory_rejects_writing_over_a_directory(self):
        self.vfs.mount_memory("/mem")
        self.vfs.mkdir("/mem/dir")
        with self.assertRaises(VfsError):
            self.vfs.write_text("/mem/dir", "x")
        self.vfs.write_text("/mem/file", "x")
        with self.assertRaises(VfsError):
            self.vfs.mkdir("/mem/file")


class TestNamespaces(VfsCase):
    def test_longest_mount_point_wins_and_children_block_unmount(self):
        host = self.source()
        self.vfs.mount_host("/game", host)
        self.vfs.mount_memory("/game/cache")
        self.vfs.write_text("/game/cache/blob", "memory")
        self.assertFalse((host / "cache").exists())
        self.assertEqual(self.vfs.read_text("/game/cache/blob"), "memory")
        self.assertEqual(self.vfs.resolve("/game/cache/blob").mount.point, "/game/cache")
        with self.assertRaises(VfsError):
            self.vfs.unmount("/game")
        self.vfs.unmount("/game/cache")
        self.vfs.unmount("/game")

    def test_root_mount_and_no_mount_errors(self):
        self.assertRaises(VfsError, self.vfs.resolve, "/anything")
        self.vfs.mount_host("/", self.source())
        self.assertEqual(self.vfs.resolve("/hello.txt").mount.point, "/")
        self.assertEqual(self.vfs.read_text("/hello.txt"), "hello\n")
        self.assertFalse(self.vfs.exists("/nope"))

    def test_mount_lines_are_stable_and_descriptive(self):
        self.assertEqual(mount_lines(self.vfs), [])
        self.vfs.mount_host("/game", self.source(), read_only=True)
        self.vfs.mount_memory("/mem")
        lines = mount_lines(self.vfs)
        self.assertEqual(lines[0], "MOUNT       MODE  KIND    SOURCE")
        self.assertTrue(any("/game" in line and "host" in line and "ro" in line for line in lines))
        self.assertTrue(any("/mem" in line and "memory" in line for line in lines))


class TestVfsCommands(ShellCase):
    def test_mount_list_host_memory_and_umount(self):
        self.assertEqual(self.shell.execute("mount"), 0)
        self.assertIn("no mounts", self.plain())
        self.assertEqual(self.shell.execute(f"mount {self.home} /host"), 0)
        self.assertIn("mounted", self.plain())
        self.assertEqual(self.shell.execute("mount --memory --read-only /mem"), 0)
        self.assertEqual(self.shell.execute("mount"), 0)
        self.assertIn("/host", self.plain())
        self.assertIn("/mem", self.plain())
        self.assertEqual(self.shell.execute("umount /mem"), 0)
        self.assertEqual(self.shell.execute("umount /host"), 0)

    def test_mount_errors(self):
        self.assertEqual(self.shell.execute("mount --memory"), 2)
        self.assertEqual(self.shell.execute("mount --read-only"), 2)
        self.assertEqual(self.shell.execute("mount --list /x"), 2)
        self.assertEqual(self.shell.execute("mount --nope"), 2)
        self.assertEqual(self.shell.execute(f"mount {self.home} /host"), 0)
        self.assertEqual(self.shell.execute(f"mount {self.home} /host"), 1)
        self.assertEqual(self.shell.execute("mount /missing /x"), 1)
        self.assertEqual(self.shell.execute("umount /missing"), 1)
        self.assertEqual(self.shell.execute("umount"), 2)
        self.assertEqual(self.shell.execute("umount --help"), 0)

    def test_vfs_tree_operations_and_resolution(self):
        self.assertEqual(self.shell.execute("mount --memory /mem"), 0)
        self.assertEqual(self.shell.execute("vfs mkdir /mem/dir"), 0)
        self.assertEqual(self.shell.execute("vfs write /mem/dir/file hello"), 0)
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("vfs cat /mem/dir/file"), 0)
        self.assertEqual(self.plain(), "hello")
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("vfs ls /mem/dir"), 0)
        self.assertEqual(self.plain().strip(), "file")
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("vfs resolve /mem/dir/file"), 0)
        self.assertIn("/mem (memory, rw)", self.plain())
        self.assertIn("relative: dir/file", self.plain())
        self.assertEqual(self.shell.execute("vfs remove /mem/dir/file"), 0)
        self.assertEqual(self.shell.execute("vfs remove /mem/dir"), 1)
        self.assertEqual(self.shell.execute("vfs rmdir /mem/dir"), 0)

    def test_vfs_write_from_a_pipeline_and_read_only_errors(self):
        self.assertEqual(self.shell.execute("mount --memory /mem"), 0)
        self.assertEqual(self.shell.execute("printf 'piped' | vfs write /mem/piped"), 0)
        self.out.seek(0)
        self.out.truncate(0)
        self.assertEqual(self.shell.execute("vfs cat /mem/piped"), 0)
        self.assertEqual(self.plain(), "piped")
        self.assertEqual(self.shell.execute("mount --memory --read-only /ro"), 0)
        self.assertEqual(self.shell.execute("vfs write /ro/file no"), 1)
        self.assertIn("read-only", self.plain())

    def test_vfs_errors_and_help(self):
        self.assertEqual(self.shell.execute("vfs"), 0)
        self.assertIn("no mounts", self.plain())
        self.assertEqual(self.shell.execute("vfs --help"), 0)
        self.assertEqual(self.shell.execute("vfs nope /x"), 2)
        self.assertEqual(self.shell.execute("vfs cat"), 2)
        self.assertEqual(self.shell.execute("vfs write /x"), 2)
        self.assertEqual(self.shell.execute("vfs cat /missing"), 1)
        self.assertEqual(self.shell.execute("vfs ls"), 1)

    def test_vfs_root_is_mounted_for_the_session(self):
        root = self.home / "root"
        root.mkdir()
        (root / "hello.txt").write_text("root\n", encoding="utf-8")
        shell = Shell(out=io.StringIO(), err=io.StringIO(), config=Config(),
                      home=self.home, banner=False, interactive=False, vfs_root=root)
        self.assertEqual(shell.execute("vfs cat /hello.txt"), 0)
        self.assertIn("root\n", shell.out.getvalue())
        shell.close()

    def test_boot_script_can_create_a_vfs_mount(self):
        chain = self.home / "chain"
        chain.mkdir()
        (chain / "03-vfs.stitch").write_text(
            "mount --memory /game\nvfs mkdir /game/save\nvfs write /game/save/slot 1\n",
            encoding="utf-8")
        run = bootchain.run_boot_chain(self.shell, chain, report=False)
        self.assertEqual(run.status, 0)
        self.assertTrue(self.shell.vfs.exists("/game/save/slot"))
        self.assertEqual(self.shell.vfs.read_text("/game/save/slot"), "1")


if __name__ == "__main__":
    unittest.main()
