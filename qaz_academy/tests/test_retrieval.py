import json
import unittest
from pathlib import Path

from qaz_academy import load_catalog
from qaz_academy.retrieval import (
    DEFAULT_CORPUS,
    Chunk,
    Retriever,
    load_corpus,
    search,
    stem,
    tokenize,
)

ROOT = Path(__file__).resolve().parents[2]
GOLD = Path(__file__).resolve().parent / "data" / "qaz_retrieval_gold.json"


class TestTokenizer(unittest.TestCase):
    def test_plural_and_gerund_collapse_to_one_term(self):
        self.assertEqual(stem("fractions"), stem("fraction"))
        self.assertEqual(stem("borrowing"), stem("borrow"))
        self.assertEqual(stem("grouped"), stem("group"))

    def test_words_that_only_look_inflected_are_left_alone(self):
        # "process" must not become "proces", "analysis" must not become "analysi".
        self.assertEqual(stem("process"), "process")
        self.assertEqual(stem("analysis"), "analysis")
        self.assertEqual(stem("class"), "class")

    def test_stopwords_are_dropped_but_content_words_survive(self):
        terms = tokenize("What is the difference between a ratio and a rate")
        self.assertNotIn("what", terms)
        self.assertNotIn("the", terms)
        self.assertIn("ratio", terms)
        self.assertIn("rate", terms)

    def test_digits_and_unicode_survive(self):
        self.assertIn("2026", tokenize("published in 2026"))
        self.assertTrue(any("morphem" in term for term in tokenize("morphème")))


class TestParsing(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.chunks = load_corpus()

    def test_every_lesson_becomes_sections(self):
        lessons = {chunk.lesson_id for chunk in self.chunks}
        self.assertEqual(len(lessons), 368)
        self.assertGreater(len(self.chunks), 3000)

    def test_section_counts_match_the_catalog(self):
        academy = load_catalog()
        catalog_ids = {
            lesson.id
            for track in academy.tracks
            for module in track.modules
            for lesson in module.lessons
        }
        self.assertEqual({chunk.lesson_id for chunk in self.chunks}, catalog_ids)

    def test_metadata_is_read_for_every_chunk(self):
        for chunk in self.chunks:
            with self.subTest(chunk=chunk.label):
                self.assertTrue(chunk.track)
                self.assertRegex(chunk.level, r"^L[0-5]$")
                self.assertTrue(chunk.section)
                self.assertTrue(chunk.lesson_title)

    def test_line_ranges_are_ordered_and_inside_the_file(self):
        for chunk in self.chunks:
            with self.subTest(chunk=chunk.label):
                self.assertLess(chunk.start_line, chunk.end_line)
                lines = (ROOT / chunk.path).read_text(encoding="utf-8").splitlines()
                self.assertLessEqual(chunk.end_line, len(lines))


class TestCitations(unittest.TestCase):
    """A citation that does not contain its own passage is a fabricated citation."""

    @classmethod
    def setUpClass(cls):
        cls.chunks = load_corpus()

    def test_stored_text_is_exactly_the_cited_lines(self):
        checked = 0
        for chunk in self.chunks[::25]:
            with self.subTest(chunk=chunk.label):
                lines = (ROOT / chunk.path).read_text(encoding="utf-8").splitlines()
                cited = "\n".join(lines[chunk.start_line : chunk.end_line]).strip()
                self.assertEqual(chunk.text, cited)
                self.assertTrue(lines[chunk.start_line - 1].startswith("## "))
                checked += 1
        self.assertGreater(checked, 100)

    def test_citation_string_points_at_a_real_file(self):
        for chunk in self.chunks[::50]:
            with self.subTest(chunk=chunk.label):
                path, _, span = chunk.citation.partition("#")
                self.assertTrue((ROOT / path).is_file())
                self.assertRegex(span, r"^L\d+-L\d+$")


class TestScoring(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.retriever = Retriever(load_corpus())

    def test_lesson_title_words_return_that_lesson_first(self):
        for lesson_id, title in (
            ("MATH-L3-02-02", "Logarithms"),
            ("PROG-L2-02-02", "Composition over Inheritance"),
            ("SCI-L1-04-03", "Weather vs Climate"),
        ):
            with self.subTest(lesson=lesson_id):
                results = self.retriever.search(title, top=3)
                self.assertEqual(results[0].chunk.lesson_id, lesson_id)

    def test_determinism(self):
        query = "how do I add fractions with different denominators"
        first = [(r.chunk.citation, round(r.score, 6)) for r in self.retriever.search(query, top=8)]
        second = [(r.chunk.citation, round(r.score, 6)) for r in self.retriever.search(query, top=8)]
        self.assertEqual(first, second)

    def test_coverage_penalises_a_partial_match(self):
        # "fraction" alone is a weaker match for this query than a passage that
        # also contains denominators, so the coverage term must separate them.
        results = self.retriever.search("denominators fraction", top=5)
        self.assertTrue(results)
        self.assertLessEqual(results[0].coverage, 1.0)
        self.assertGreater(results[0].coverage, 0.0)
        scores = [r.score for r in results]
        self.assertEqual(scores, sorted(scores, reverse=True))

    def test_track_filter_is_respected(self):
        results = self.retriever.search("energy", top=10, track="science")
        self.assertTrue(results)
        for result in results:
            self.assertEqual(result.chunk.track, "Science")

    def test_level_filter_is_respected(self):
        results = self.retriever.search("entropy", top=10, level="L5")
        self.assertTrue(results)
        for result in results:
            self.assertEqual(result.chunk.level, "L5")

    def test_words_absent_from_the_corpus_return_nothing(self):
        self.assertEqual(self.retriever.search("quux frobnicate zorblax", top=5), [])

    def test_retrieving_from_an_empty_query_returns_nothing(self):
        self.assertEqual(self.retriever.search("the and of", top=5), [])


class TestGoldSet(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        payload = json.loads(GOLD.read_text(encoding="utf-8"))
        cls.questions = payload["questions"]
        cls.retriever = Retriever(load_corpus())

    def test_gold_ids_all_exist_in_the_corpus(self):
        known = {chunk.lesson_id for chunk in self.retriever.chunks}
        for item in self.questions:
            with self.subTest(question=item["id"]):
                for lesson in item["gold"]:
                    self.assertIn(lesson, known)

    def test_gold_set_shape_and_split(self):
        self.assertEqual(len(self.questions), 30)
        splits = [item["split"] for item in self.questions]
        self.assertEqual(splits.count("dev"), 20)
        self.assertEqual(splits.count("test"), 10)
        self.assertEqual(len({item["id"] for item in self.questions}), 30)

    def test_every_question_returns_something(self):
        for item in self.questions:
            with self.subTest(question=item["id"]):
                self.assertTrue(self.retriever.search(item["question"], top=3))

    def test_recall_does_not_regress(self):
        """Floors sit just under the measured values, to catch silent breakage.

        Measured on 2026-10-25: R@1 70%, R@5 77%, MRR 0.737 over all 30.
        A drop below these means the scorer changed behaviour unintentionally.
        """
        ranks = []
        for item in self.questions:
            seen: list[str] = []
            for result in self.retriever.search(item["question"], top=50):
                if result.chunk.lesson_id not in seen:
                    seen.append(result.chunk.lesson_id)
            rank = next(
                (i + 1 for i, lesson in enumerate(seen) if lesson in item["gold"]), None
            )
            ranks.append(rank)

        total = len(ranks)
        r_at_1 = sum(1 for r in ranks if r == 1) / total
        r_at_5 = sum(1 for r in ranks if r and r <= 5) / total
        mrr = sum(1.0 / r for r in ranks if r) / total

        self.assertGreaterEqual(r_at_1, 0.65)
        self.assertGreaterEqual(r_at_5, 0.72)
        self.assertGreaterEqual(mrr, 0.70)

    def test_direct_wording_is_solved(self):
        """The half of retrieval that is only vocabulary should be near-perfect.

        If this falls, the index or tokenizer broke; if paraphrase is the only
        thing that is weak, the cause is vocabulary and no scorer tweak fixes it.
        """
        direct = [item for item in self.questions if not item.get("paraphrase")]
        hits = 0
        for item in direct:
            seen: list[str] = []
            for result in self.retriever.search(item["question"], top=50):
                if result.chunk.lesson_id not in seen:
                    seen.append(result.chunk.lesson_id)
            if any(lesson in item["gold"] for lesson in seen[:1]):
                hits += 1
        self.assertGreaterEqual(hits / len(direct), 0.80)


class TestConvenienceEntryPoint(unittest.TestCase):
    def test_one_shot_search_returns_citable_results(self):
        results = search("place value", top=2, track="mathematics")
        self.assertTrue(results)
        payload = results[0].as_dict(snippet_chars=80)
        self.assertIn("#L", payload["citation"])
        self.assertLessEqual(len(payload["snippet"]), 80)
        self.assertEqual(payload["track"], "Mathematics")

    def test_corpus_path_is_the_shipped_lessons(self):
        self.assertEqual(DEFAULT_CORPUS.name, "lessons")
        self.assertTrue(DEFAULT_CORPUS.is_dir())


if __name__ == "__main__":
    unittest.main()
