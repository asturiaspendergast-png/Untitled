"""Passage-level retrieval over the QAZ lesson corpus.

The academy already ships 374 authored lesson packs, and :mod:`qaz_academy.model`
can search their *metadata* (title, focus, task, tags).  That is useful for
browsing a catalogue, but it cannot answer "where in the corpus is this
explained?", because the explanation lives in the lesson body and the metadata
search never reads it.

This module indexes the bodies.  The unit is one H2 section, not one lesson:
a lesson is ~1,200 words spanning twelve different jobs (identity, what, why,
how, worked example, acceptance test...), so returning a whole lesson as "the
answer" buries the relevant paragraph in eleven irrelevant ones.

Scoring is BM25F -- BM25 with per-field length normalisation -- so a term found
in a section *heading* counts for more than the same term buried in prose.  It
is chosen over an embedding model for three reasons that matter here: it needs
no download, it runs on a phone-class CPU in milliseconds, and every score
decomposes into which query terms matched where, so a bad ranking can be
diagnosed instead of merely observed.

Every result carries a citation of the form ``path#Lstart-Lend`` so a teacher or
a learner can check the claim against the source in one click.  An answer that
cannot be checked is not a citation.

Two guards keep the scorer from lying:

``coverage``
    the share of the query's information a passage actually matched, multiplied
    into the score, so a passage cannot win by matching one common word out of
    five.

It deliberately does *not* claim confidence.  A score threshold was built and
measured against the gold set and then removed: hits scored 5.2-23.7 and misses
5.4-11.8, so the two distributions overlap and no threshold separates them.
Abstaining on a low score would therefore have rejected good answers as often as
bad ones while looking like a safety guarantee.  The measured numbers are in
``catalog/BLOB_INDEX_PLAN.md``; a query with no corpus vocabulary at all already
returns no matches, which is the only abstention that can be defended.

What this deliberately does not do:

* it does not generate prose -- it returns passages for a reader or a model;
* it does not invent synonyms -- if a learner's wording does not overlap the
  corpus, BM25 will miss, and :mod:`scripts.qaz_retrieval_eval` measures how
  often rather than hiding it;
* it does not import or execute anything from the corpus, only reads text.
"""

from __future__ import annotations

from collections import Counter
from dataclasses import dataclass, field
from pathlib import Path
import math
import re
import unicodedata

from .catalog import PACKAGE_ROOT

REPO_ROOT = PACKAGE_ROOT.parent
DEFAULT_CORPUS = PACKAGE_ROOT / "lessons"

# Field weights for BM25F.  A heading is the corpus author's own summary of the
# section, so it is the strongest single signal available without a model.
FIELD_WEIGHTS = {"heading": 3.0, "title": 2.0, "body": 1.0}
FIELDS = ("heading", "title", "body")

# BM25 parameters.  k1 controls term-frequency saturation, b the strength of
# length normalisation.  These are the standard published defaults, not values
# fitted to this corpus; the evaluation reports what they actually achieve.
K1 = 1.2
B = 0.75

# Coverage is raised to this power before being multiplied into the score.
# 0.5 (a square root) is deliberately gentle: a weaker passage should fall, not
# be annihilated by a single unmatched word.
COVERAGE_ALPHA = 0.5

# Weight given to a query word that appears nowhere in the corpus.  Its true
# IDF is enormous and would let one typo veto an otherwise perfect match, so it
# is capped.  Unknown words are evidence against a match, not proof that the
# corpus cannot help.
OOV_IDF_CAP = 4.0

_WORD_RE = re.compile(r"[^\W_]+", re.UNICODE)
_FENCE_RE = re.compile(r"```.*?```", re.DOTALL)
_META_RE = re.compile(
    r"\*\*Track:\*\*\s*(?P<track>[^·\n]+)·\s*\*\*Level:\*\*\s*(?P<level>L\d)"
    r"[^·\n]*·\s*\*\*Module:\*\*\s*(?P<module>[^·\n]+)"
)

_TRACK_BY_PREFIX = {
    "MATH": "Mathematics",
    "PROG": "Programming",
    "SCI": "Science",
    "LANG": "Languages",
}

STOPWORDS = frozenset(
    """
    a an and are as at be been being but by can could did do does doing done for from
    had has have having he her here hers him his how i if in into is it its itself
    just me more most my no nor not now of off on once only or other our out over own
    same she should so some such than that the their them then there these they this
    those through to too under until up very was we were what when where which while
    who whom why will with would you your yours yourself
    """.split()
)


def stem(token: str) -> str:
    """A deliberately small suffix stripper.

    Not a Porter stemmer: an aggressive stemmer conflates terms this corpus
    keeps distinct ("angle"/"angular", "cell"/"cellular") and inflates recall
    while destroying precision.  These three rules only touch endings that are
    almost always inflectional, and they run identically on documents and
    queries, which is what keeps the comparison fair.
    """
    if len(token) > 3 and token.endswith("s") and not token.endswith(("ss", "us", "is")):
        token = token[:-1]
    if len(token) > 5 and token.endswith("ing"):
        token = token[:-3]
    elif len(token) > 4 and token.endswith("ed"):
        token = token[:-2]
    return token


def fold_accents(token: str) -> str:
    """Strip diacritics so ``morphème`` and ``morpheme`` are one term.

    Standard practice in information retrieval, and it matters here: the
    Languages track teaches several writing systems, so the same word arrives
    with and without its marks depending on who typed it and in which language.
    """
    decomposed = unicodedata.normalize("NFKD", token)
    return "".join(char for char in decomposed if not unicodedata.combining(char))


def tokenize(text: str) -> list[str]:
    """Lowercase, split on non-word characters, fold accents, drop stopwords, stem."""
    out: list[str] = []
    for raw in _WORD_RE.findall(text.casefold()):
        raw = fold_accents(raw)
        if raw in STOPWORDS or len(raw) < 2:
            continue
        out.append(stem(raw))
    return out


@dataclass(frozen=True)
class Chunk:
    """One H2 section of one lesson."""

    lesson_id: str
    lesson_title: str
    track: str
    level: str
    module: str
    section: str
    order: int
    text: str
    path: str
    start_line: int
    end_line: int

    @property
    def citation(self) -> str:
        return f"{self.path}#L{self.start_line}-L{self.end_line}"

    @property
    def label(self) -> str:
        return f"{self.lesson_id} §{self.section}"


@dataclass
class Result:
    score: float
    chunk: Chunk
    matched: dict[str, float] = field(default_factory=dict)
    coverage: float = 1.0

    def as_dict(self, snippet_chars: int = 320) -> dict:
        text = " ".join(self.chunk.text.split())
        return {
            "score": round(self.score, 4),
            "coverage": round(self.coverage, 3),
            "lesson_id": self.chunk.lesson_id,
            "lesson_title": self.chunk.lesson_title,
            "section": self.chunk.section,
            "track": self.chunk.track,
            "level": self.chunk.level,
            "module": self.chunk.module,
            "citation": self.chunk.citation,
            "snippet": text[:snippet_chars],
            "matched": {k: round(v, 3) for k, v in sorted(self.matched.items())},
        }


def _parse_lesson(path: Path, display_root: Path) -> list[Chunk]:
    lines = path.read_text(encoding="utf-8").splitlines()
    lesson_title = ""
    track = level = module = ""
    for line in lines[:12]:
        if not lesson_title and line.startswith("# "):
            lesson_title = line[2:].strip()
        if match := _META_RE.search(line):
            track = match.group("track").strip()
            level = match.group("level").strip()
            module = match.group("module").strip()
        if lesson_title and track:
            break

    lesson_id = path.stem
    # "MATH-L0-01-01 — Place Value" -> the id, then the human title.
    if "—" in lesson_title:
        head, _, tail = lesson_title.partition("—")
        lesson_id = head.strip() or lesson_id
        lesson_title = tail.strip() or lesson_title

    if not track:
        track = _TRACK_BY_PREFIX.get(
            lesson_id.split("-")[0].upper(), path.parent.name.title()
        )
    if not level:
        found = re.search(r"-(L\d)-", f"-{lesson_id}-")
        level = found.group(1) if found else ""

    try:
        rel_name = str(path.resolve().relative_to(display_root.resolve())).replace("\\", "/")
    except ValueError:
        rel_name = str(path).replace("\\", "/")

    sections: list[Chunk] = []
    current_head: str | None = None
    current_start = 0
    buffer: list[str] = []

    def flush(end_line: int) -> None:
        if current_head is None:
            return
        body = _FENCE_RE.sub(" ", "\n".join(buffer))
        if not body.strip():
            return
        sections.append(
            Chunk(
                lesson_id=lesson_id,
                lesson_title=lesson_title,
                track=track,
                level=level,
                module=module,
                section=current_head,
                order=len(sections),
                text="\n".join(buffer).strip(),
                path=rel_name,
                start_line=current_start,
                end_line=end_line,
            )
        )

    for number, line in enumerate(lines, start=1):
        if line.startswith("## "):
            flush(number - 1)
            current_head = line[3:].strip()
            current_start = number
            buffer = []
        elif current_head is not None:
            buffer.append(line)
    flush(len(lines))

    return sections


def load_corpus(root: Path | str = DEFAULT_CORPUS) -> list[Chunk]:
    """Parse every lesson under *root* into sections. Never executes content."""
    root = Path(root)
    if not root.is_dir():
        raise FileNotFoundError(f"lesson corpus not found: {root}")
    chunks: list[Chunk] = []
    for path in sorted(root.glob("*/*.md")):
        chunks.extend(_parse_lesson(path, REPO_ROOT))
    if not chunks:
        raise ValueError(f"no lesson sections parsed under {root}")
    return chunks


class Retriever:
    """Inverted index + BM25F scoring over lesson sections."""

    def __init__(self, chunks: list[Chunk], k1: float = K1, b: float = B) -> None:
        self.chunks = chunks
        self.k1 = k1
        self.b = b
        self._field_tf: list[dict[str, Counter[str]]] = []
        self._field_len: dict[str, list[int]] = {name: [] for name in FIELDS}
        self._avg_len: dict[str, float] = {}
        postings: dict[str, list[tuple[int, float]]] = {}

        for index, chunk in enumerate(chunks):
            counts = {
                "heading": Counter(tokenize(chunk.section)),
                "title": Counter(tokenize(chunk.lesson_title)),
                "body": Counter(tokenize(chunk.text)),
            }
            self._field_tf.append(counts)
            for name in FIELDS:
                self._field_len[name].append(sum(counts[name].values()))
            combined: dict[str, float] = {}
            for name in FIELDS:
                for term in counts[name]:
                    combined[term] = combined.get(term, 0.0) + FIELD_WEIGHTS[name]
            for term in combined:
                postings.setdefault(term, []).append((index, combined[term]))

        for name in FIELDS:
            lengths = self._field_len[name]
            self._avg_len[name] = (sum(lengths) / len(lengths)) if lengths else 0.0

        self._postings = postings
        self._n = len(chunks)

    def __len__(self) -> int:
        return self._n

    def _idf(self, term: str) -> float:
        df = len(self._postings.get(term, ()))
        if df == 0:
            return math.log(1.0 + (self._n + 0.5) / 0.5)
        return math.log(1.0 + (self._n - df + 0.5) / (df + 0.5))

    def _normaliser(self, index: int, field_name: str) -> float:
        avg = self._avg_len[field_name] or 1.0
        length = self._field_len[field_name][index]
        return 1.0 - self.b + self.b * (length / avg)

    def search(
        self,
        query: str,
        top: int = 5,
        track: str | None = None,
        level: str | None = None,
    ) -> list[Result]:
        """Rank sections for *query*, best first, with citations."""
        terms = list(dict.fromkeys(tokenize(query)))
        if not terms:
            return []

        query_idf: dict[str, float] = {}
        for term in terms:
            known = term in self._postings
            query_idf[term] = self._idf(term) if known else min(self._idf(term), OOV_IDF_CAP)
        total_idf = sum(query_idf.values()) or 1.0

        scores: dict[int, float] = {}
        matched: dict[int, dict[str, float]] = {}
        matched_idf: dict[int, float] = {}

        for term in terms:
            postings = self._postings.get(term)
            if not postings:
                continue
            idf = self._idf(term)
            for index, _weight in postings:
                chunk = self.chunks[index]
                if track and chunk.track.casefold() != track.casefold():
                    continue
                if level and chunk.level.casefold() != level.casefold():
                    continue
                tfs = self._field_tf[index]
                saturated = 0.0
                for name in FIELDS:
                    tf = tfs[name].get(term, 0)
                    if tf:
                        saturated += FIELD_WEIGHTS[name] * tf / self._normaliser(index, name)
                if saturated <= 0.0:
                    continue
                contribution = idf * (saturated * (self.k1 + 1.0)) / (self.k1 + saturated)
                scores[index] = scores.get(index, 0.0) + contribution
                matched.setdefault(index, {})[term] = contribution
                matched_idf[index] = matched_idf.get(index, 0.0) + query_idf[term]

        adjusted: dict[int, tuple[float, float]] = {}
        for index, raw in scores.items():
            coverage = matched_idf.get(index, 0.0) / total_idf
            adjusted[index] = (raw * (coverage**COVERAGE_ALPHA), coverage)

        ranked = sorted(
            adjusted.items(),
            key=lambda item: (
                -item[1][0],
                self.chunks[item[0]].lesson_id,
                self.chunks[item[0]].order,
            ),
        )
        return [
            Result(score, self.chunks[i], matched[i], coverage)
            for i, (score, coverage) in ranked[:top]
        ]


def search(query: str, top: int = 5, track: str | None = None, level: str | None = None) -> list[Result]:
    """Convenience one-shot search that builds the index each call.

    For repeated queries, construct :class:`Retriever` once instead.
    """
    return Retriever(load_corpus()).search(query, top=top, track=track, level=level)


def format_results(results: list[Result], snippet_chars: int = 320) -> str:
    if not results:
        return "no matches"
    lines: list[str] = []
    for rank, result in enumerate(results, start=1):
        chunk = result.chunk
        lines.append(
            f"{rank:>2}. {result.score:6.3f}  {chunk.label}   "
            f"({chunk.track} · {chunk.level})  coverage {result.coverage:.0%}"
        )
        lines.append(f"    {chunk.citation}")
        text = " ".join(chunk.text.split())
        lines.append(f"    {text[:snippet_chars]}{'…' if len(text) > snippet_chars else ''}")
        lines.append("")
    return "\n".join(lines).rstrip() + "\n"
