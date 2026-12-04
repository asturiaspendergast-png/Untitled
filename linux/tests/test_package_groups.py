from __future__ import annotations

import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import package_groups  # noqa: E402


def _workspace(temporary: str) -> tuple[Path, Path]:
    config = Path(temporary) / "config"
    shutil.copytree(package_groups.CONFIG, config)
    return config / "package-groups.json", config / "common" / "package-lists"


def _append(path: Path, package: str) -> None:
    text = path.read_text(encoding="utf-8")
    if not text.endswith("\n"):
        text += "\n"
    path.write_text(text + package + "\n", encoding="utf-8")


class PackageGroupTests(unittest.TestCase):
    def test_real_tree_is_split_into_reviewable_groups(self) -> None:
        self.assertEqual(package_groups.check(), [])
        result = package_groups.summary()
        self.assertEqual(result["groups"], 9)
        self.assertEqual(result["packages"], 54)
        self.assertEqual(result["anchors"], 20)

    def test_undeclared_list_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            manifest, root = _workspace(temporary)
            (root / "90-extra.list.chroot").write_text("hello\n", encoding="utf-8")
            errors = package_groups.check(manifest, root)
        self.assertTrue(any("not declared" in error and "90-extra" in error for error in errors))

    def test_missing_group_file_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            manifest, root = _workspace(temporary)
            (root / "70-boot.list.chroot").unlink()
            errors = package_groups.check(manifest, root)
        self.assertTrue(any("missing package list" in error and "70-boot" in error for error in errors))

    def test_empty_group_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            manifest, root = _workspace(temporary)
            (root / "30-audio.list.chroot").write_text(
                "# no packages left in this group\n", encoding="utf-8"
            )
            errors = package_groups.check(manifest, root)
        self.assertTrue(
            any("30-audio.list.chroot" in error and "group has no packages" in error for error in errors),
            errors,
        )

    def test_required_package_moved_to_another_group_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            manifest, root = _workspace(temporary)
            kernel = root / "10-kernel.list.chroot"
            lines = [
                line
                for line in kernel.read_text(encoding="utf-8").splitlines()
                if line.strip() != "linux-image-amd64"
            ]
            kernel.write_text("\n".join(lines) + "\n", encoding="utf-8")
            _append(root / "40-runtime.list.chroot", "linux-image-amd64")
            errors = package_groups.check(manifest, root)
        self.assertTrue(
            any("10-kernel" in error and "linux-image-amd64" in error for error in errors)
        )

    def test_duplicate_package_across_groups_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            manifest, root = _workspace(temporary)
            _append(root / "20-network.list.chroot", "python3")
            errors = package_groups.check(manifest, root)
        self.assertTrue(
            any("python3" in error and "also appears" in error for error in errors)
        )

    def test_out_of_order_group_manifest_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            manifest, _root = _workspace(temporary)
            data = json.loads(manifest.read_text(encoding="utf-8"))
            data["groups"][0], data["groups"][1] = data["groups"][1], data["groups"][0]
            manifest.write_text(json.dumps(data), encoding="utf-8")
            errors = package_groups.check(
                manifest, manifest.parent / "common" / "package-lists"
            )
        self.assertEqual(
            errors,
            [f"{manifest}: groups must be ordered by file name"],
            errors,
        )

    def test_missing_required_group_is_rejected(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            manifest, _root = _workspace(temporary)
            data = json.loads(manifest.read_text(encoding="utf-8"))
            data["groups"] = [group for group in data["groups"] if group["name"] != "audio"]
            manifest.write_text(json.dumps(data), encoding="utf-8")
            errors = package_groups.check(manifest, manifest.parent / "common" / "package-lists")
        self.assertTrue(any("missing required groups: audio" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
