import re
import tempfile
import unittest
from pathlib import Path

from qaz_academy import load_catalog
from qaz_academy.docsgen import build_docs
from qaz_academy.sitegen import build, render


class TestSite(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.tmp = tempfile.TemporaryDirectory()
        cls.site = build(cls.academy, Path(cls.tmp.name) / "index.html")
        cls.html = cls.site.read_text(encoding="utf-8")

    @classmethod
    def tearDownClass(cls):
        cls.tmp.cleanup()

    def test_site_is_self_contained(self):
        self.assertNotRegex(self.html, r"<script[^>]+src=")
        self.assertNotRegex(self.html, r"<link[^>]+stylesheet")
        self.assertIn("window.QAZ_DATA", self.html)

    def test_every_track_and_lesson_is_embedded(self):
        for track in self.academy.tracks:
            self.assertIn(track.title, self.html)
        for lesson in self.academy.lessons():
            self.assertIn(lesson.id, self.html)

    def test_studio_is_editable(self):
        self.assertIn("contenteditable=\"true\"", self.html)
        self.assertIn("Language Art Studio", self.html)
        self.assertIn("qaz.art.v5", self.html)
        self.assertIn("exportArt", self.html)
        self.assertIn("draw", self.html.lower())

    def test_progress_is_local(self):
        self.assertIn("qaz.progress.v5", self.html)
        self.assertIn("localStorage", self.html)

    def test_full_packs_are_embedded(self):
        self.assertIn("Full QAZ lesson pack", self.html)
        self.assertIn("## 13. Archive", self.html)

    def test_no_unrendered_template_placeholders(self):
        for marker in ("{{", "None", "undefined"):
            with self.subTest(marker=marker):
                self.assertNotIn(marker, re.sub(r"<script>.*?</script>", "", self.html, flags=re.S))

    def test_html_escapes_script_close_sequences(self):
        # No raw </script> inside the JSON island.
        first = self.html.index("window.QAZ_DATA = ")
        script_end = self.html.index("</script>", first)
        island = self.html[first:script_end]
        self.assertNotIn("</script>", island)

    def test_build_is_deterministic(self):
        second = render(self.academy)
        self.assertEqual(self.html, second)

    def test_catalog_docs_build(self):
        out = Path(self.tmp.name) / "docs"
        written = build_docs(self.academy, out)
        self.assertEqual(len(written), 7)
        names = {path.name for path in written}
        self.assertEqual(names, {"CURRICULUM.md", "LANGUAGES.md", "PROGRAMMING.md", "MATHEMATICS.md", "SCIENCE.md", "SOURCES.md", "LANGUAGE_ART.md"})
        curriculum = (out / "CURRICULUM.md").read_text(encoding="utf-8")
        self.assertIn("360", curriculum)
        self.assertIn("120", curriculum)


if __name__ == "__main__":
    unittest.main()
