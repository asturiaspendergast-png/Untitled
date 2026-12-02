from __future__ import annotations

import sys
import tempfile
import unittest
from pathlib import Path

LINUX = Path(__file__).resolve().parent.parent
SCRIPTS = LINUX / "scripts"
sys.path.insert(0, str(SCRIPTS))

import docs_bundle  # noqa: E402
import help_pages  # noqa: E402


class DocsBundleTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.help_root = Path(self.temporary.name) / "help"
        help_pages.render(self.help_root)
        self.root = self.help_root / "docs"
        docs_bundle.render(self.root)

    def test_bundle_indexes_every_document_and_is_linked_from_help(self) -> None:
        docs = docs_bundle.documents()
        self.assertGreaterEqual(len(docs), 15)
        self.assertEqual(len(list(self.root.glob("*.html"))), len(docs) + 1)
        index = (self.root / "index.html").read_text(encoding="utf-8")
        for doc in docs:
            self.assertTrue((self.root / f"{doc.slug}.html").is_file(), doc.slug)
            self.assertIn(f'href="{doc.slug}.html"', index)
            self.assertIn(doc.group, index)
        help_index = (self.help_root / "index.html").read_text(encoding="utf-8")
        self.assertIn('href="docs/index.html"', help_index)
        self.assertIn('href="../index.html"', index)

    def test_bundle_is_offline_and_every_local_link_resolves(self) -> None:
        self.assertEqual(docs_bundle.check(self.root), [])
        for page in self.root.glob("*.html"):
            text = page.read_text(encoding="utf-8")
            self.assertNotIn("http://", text, page.name)
            self.assertNotIn("https://", text, page.name)
            self.assertNotIn("<script", text.lower(), page.name)
            self.assertNotIn("@import", text, page.name)
            self.assertNotIn("url(", text, page.name)
        css = (self.root / "style.css").read_text(encoding="utf-8")
        self.assertNotIn("http", css)
        self.assertNotIn("@import", css)

    def test_check_rejects_an_external_reference(self) -> None:
        page = self.root / "linux-track.html"
        page.write_text(
            page.read_text(encoding="utf-8")
            + '<img src="https://example.invalid/tracker.png">',
            encoding="utf-8",
        )
        errors = docs_bundle.check(self.root)
        self.assertTrue(errors)
        self.assertTrue(any("external" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
