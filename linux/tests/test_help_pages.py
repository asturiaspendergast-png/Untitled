from __future__ import annotations

import stat
import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import help_pages  # noqa: E402


class HelpPageTests(unittest.TestCase):
    def test_every_app_readme_has_a_page_and_index_link(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            destination = Path(temporary)
            written = help_pages.render(destination)
            docs = help_pages.app_docs()
            self.assertEqual(len(written), len(docs) + 1)
            index = (destination / "index.html").read_text(encoding="utf-8")
            for slug, title, _body in docs:
                page = destination / f"{slug}.html"
                self.assertTrue(page.is_file(), slug)
                self.assertIn(f"{slug}.html", index)
                self.assertIn(title, page.read_text(encoding="utf-8"))

    def test_every_app_has_a_help_menu_entry(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            entries = Path(temporary)
            help_pages.write_desktop_entries(entries)
            docs = help_pages.app_docs()
            self.assertEqual(len(list(entries.glob("stitchreaperos-help-*.desktop"))), len(docs))
            for slug, title, _body in docs:
                entry = (entries / f"stitchreaperos-help-{slug}.desktop").read_text(
                    encoding="utf-8"
                )
                self.assertIn(f"Exec=stitchreaperos-help {slug}.html", entry)
                self.assertIn(title, entry)

    def test_help_is_offline_and_has_no_scripts(self) -> None:
        with tempfile.TemporaryDirectory() as temporary:
            destination = Path(temporary)
            help_pages.render(destination)
            for page in destination.glob("*.html"):
                text = page.read_text(encoding="utf-8")
                self.assertNotIn("<script", text)
                self.assertNotIn("http://", text)
                self.assertNotIn("https://", text)

    def test_desktop_files_exist(self) -> None:
        wrapper = LINUX / "overlay" / "usr" / "local" / "bin" / "stitchreaperos-help"
        entry = LINUX / "overlay" / "usr" / "share" / "applications" / "stitchreaperos-help.desktop"
        self.assertTrue(wrapper.is_file())
        self.assertTrue(wrapper.stat().st_mode & stat.S_IXUSR)
        self.assertTrue(entry.is_file())
        self.assertIn("Exec=stitchreaperos-help", entry.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
