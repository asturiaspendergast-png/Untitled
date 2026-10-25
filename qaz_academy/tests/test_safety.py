import re
import unittest

from qaz_academy import load_catalog


UNSAFE = (
    re.compile(r"open\(\s*['\"]example\.txt['\"]"),
    re.compile(r"open\(\s*['\"]output\.txt['\"]"),
    re.compile(r"\.unlink\(\s*\)"),
    re.compile(r"os\.remove\(\s*['\"]"),
    re.compile(r"rm\s+-rf\s+/\s*(?:$|[;&|])"),
)


class TestProgrammingExampleSafety(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.academy = load_catalog()
        cls.programming = cls.academy.track("programming")

    def test_no_unsafe_file_patterns(self):
        for lesson in self.programming.lessons():
            if not lesson.code:
                continue
            for pattern in UNSAFE:
                with self.subTest(lesson=lesson.id, pattern=pattern.pattern):
                    self.assertIsNone(pattern.search(lesson.code))

    def test_file_examples_use_isolated_workspace(self):
        for lesson in self.programming.lessons():
            if not lesson.code:
                continue
            if "write_text(" in lesson.code or "open(" in lesson.code:
                with self.subTest(lesson=lesson.id):
                    self.assertTrue(
                        "TemporaryDirectory" in lesson.code or "tempfile" in lesson.code,
                        "file example must use an isolated temporary workspace",
                    )

    def test_no_current_directory_relative_writes(self):
        for lesson in self.programming.lessons():
            if not lesson.code:
                continue
            self.assertNotRegex(
                lesson.code,
                r"Path\(\s*['\"][^/\\]+['\"]\s*\)\.write_text",
                lesson.id,
            )

    def test_safe_example_is_present_and_does_not_delete_arbitrary_paths(self):
        lesson = self.academy.lesson_map()["PROG-L1-03-01"]
        self.assertIn("TemporaryDirectory", lesson.code or "")
        self.assertNotIn(".unlink(", lesson.code or "")
        self.assertNotIn('open("example.txt"', lesson.code or "")

    def test_remediation_document_exists_and_explains_replacement(self):
        from pathlib import Path

        path = Path(__file__).resolve().parents[1] / "docs" / "CI02_REMEDIATION.md"
        text = path.read_text(encoding="utf-8")
        self.assertIn("TemporaryDirectory", text)
        self.assertIn("relative", text.lower())
        self.assertIn("PROG-L1-03-01", text)

    def test_no_lesson_claims_execution_for_unrun_languages(self):
        # v5 does not ship C/Rust/Java runnable suites; it must not call them tested.
        for lesson in self.programming.lessons():
            with self.subTest(lesson=lesson.id):
                self.assertNotIn("executed in this environment", (lesson.focus + lesson.evidence).lower())


if __name__ == "__main__":
    unittest.main()
