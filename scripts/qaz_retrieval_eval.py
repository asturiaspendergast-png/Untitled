"""Measure QAZ lesson retrieval against the 30-question gold set.

The Phase 3 gate in ``catalog/BLOB_INDEX_PLAN.md`` is "on 30 real QAZ questions,
retrieval-augmented answers beat the base alone".  That gate has two halves and
this script settles the first, cheaper half: **does retrieval put the right
lesson in front of the model at all?**  If the answering passage is not in the
top k, no amount of prompt tuning can recover it, and adding adapters would be
money spent on the wrong problem.

What is measured, at lesson level (not section level, because a learner asks
about a lesson and the section is an internal detail):

``recall@k``
    the share of questions whose gold lesson appears in the top k distinct
    lessons.  k=1 is "the first thing we show is right".

``MRR``
    mean reciprocal rank of the gold lesson.  Punishes a gold lesson that sits
    at rank 5 more than one at rank 2, which recall@5 alone cannot see.

``label_overlap``
    share of the question's content words that appear in the gold lesson.  This
    audits the gold set, not the retriever: a zero would mean the label is
    probably wrong, and reporting the number keeps a bad label from being read
    as a retrieval failure.

There is no confidence/abstention metric because the scorer has no honest one:
an earlier threshold was measured and removed, since hit and miss scores overlap
(the numbers are printed by ``--diagnostics`` and recorded in the plan).

The gold set is split.  ``dev`` may be used to change the scorer; ``test`` is
reported once and left alone, so the test numbers are an honest estimate rather
than a fitted one.  Results are also broken down by ``paraphrase``, because that
flag marks the questions whose wording the corpus does not use -- the cases a
lexical scorer is *known* to lose, and therefore the cases that decide whether
an embedding model is worth its download.

Usage::

    python3 scripts/qaz_retrieval_eval.py
    python3 scripts/qaz_retrieval_eval.py --split test --show-misses
    python3 scripts/qaz_retrieval_eval.py --json > retrieval_eval.json
"""

from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
import argparse
import json
import statistics
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from qaz_academy.retrieval import Chunk, Retriever, load_corpus, tokenize  # noqa: E402

GOLD_PATH = (
    Path(__file__).resolve().parent.parent
    / "qaz_academy"
    / "tests"
    / "data"
    / "qaz_retrieval_gold.json"
)


@dataclass
class Outcome:
    question_id: str
    split: str
    track: str
    paraphrase: bool
    question: str
    gold: list[str]
    ranked_lessons: list[str] = field(default_factory=list)
    label_overlap: float = 0.0
    top_score: float = 0.0
    top_coverage: float = 0.0
    margin_z: float = 0.0

    def rank_of_gold(self) -> int | None:
        for position, lesson in enumerate(self.ranked_lessons, start=1):
            if lesson in self.gold:
                return position
        return None


def load_gold(path: Path = GOLD_PATH) -> list[dict]:
    payload = json.loads(path.read_text(encoding="utf-8"))
    return payload["questions"]


def label_overlap(question: str, chunks: list[Chunk], gold: list[str]) -> float:
    """Share of the question's content words that appear in the gold lesson.

    A zero here is a warning that the *label* may be wrong, not that the
    retriever is wrong -- so it is reported next to the scores rather than
    silently trusted.
    """
    query_terms = set(tokenize(question))
    if not query_terms:
        return 0.0
    text = " ".join(chunk.text for chunk in chunks if chunk.lesson_id in gold)
    lesson_terms = set(tokenize(text))
    return len(query_terms & lesson_terms) / len(query_terms)


def evaluate(retriever: Retriever, questions: list[dict], depth: int = 10) -> list[Outcome]:
    outcomes: list[Outcome] = []
    for item in questions:
        results = retriever.search(item["question"], top=200)
        seen: list[str] = []
        for result in results:
            if result.chunk.lesson_id not in seen:
                seen.append(result.chunk.lesson_id)
            if len(seen) >= depth:
                break
        scores = [result.score for result in results] or [0.0]
        mean = statistics.fmean(scores)
        spread = statistics.pstdev(scores) or 1.0
        outcomes.append(
            Outcome(
                question_id=item["id"],
                split=item["split"],
                track=item["track"],
                paraphrase=bool(item.get("paraphrase")),
                question=item["question"],
                gold=item["gold"],
                ranked_lessons=seen,
                label_overlap=label_overlap(item["question"], retriever.chunks, item["gold"]),
                top_score=scores[0],
                top_coverage=results[0].coverage if results else 0.0,
                margin_z=(scores[0] - mean) / spread,
            )
        )
    return outcomes


def summarise(outcomes: list[Outcome]) -> dict:
    if not outcomes:
        return {"n": 0}
    ranks = [o.rank_of_gold() for o in outcomes]
    found = [r for r in ranks if r is not None]
    return {
        "n": len(outcomes),
        "recall@1": sum(1 for r in found if r == 1) / len(outcomes),
        "recall@3": sum(1 for r in found if r <= 3) / len(outcomes),
        "recall@5": sum(1 for r in found if r <= 5) / len(outcomes),
        "recall@10": len(found) / len(outcomes),
        "mrr": sum(1.0 / r for r in found) / len(outcomes),
        "mean_label_overlap": statistics.fmean(o.label_overlap for o in outcomes),
    }


def print_why_no_threshold(outcomes: list[Outcome]) -> None:
    """Show that no scalar separates a hit from a miss.

    This exists so the claim "we measured a threshold and removed it" can be
    re-run rather than believed.  If a future change ever does produce
    separated ranges, that is the moment to reconsider abstention.
    """
    def band(label: str, group: list[Outcome]) -> None:
        if not group:
            return
        scores = [o.top_score for o in group]
        covers = [o.top_coverage for o in group]
        zs = [o.margin_z for o in group]
        print(
            f"  {label:<10} n={len(group):<3} "
            f"score {min(scores):5.2f}-{max(scores):5.2f}   "
            f"coverage {min(covers):4.0%}-{max(covers):4.0%}   "
            f"margin z {min(zs):4.2f}-{max(zs):4.2f}"
        )

    hits = [o for o in outcomes if (o.rank_of_gold() or 99) <= 5]
    misses = [o for o in outcomes if (o.rank_of_gold() or 99) > 5]
    print("no-threshold check -- overlapping bands mean a score cut cannot abstain:")
    band("hit@5", hits)
    band("miss@5", misses)


def print_block(title: str, stats: dict) -> None:
    if not stats.get("n"):
        print(f"{title}: no questions")
        return
    print(
        f"{title:<34} n={stats['n']:<3} "
        f"R@1={stats['recall@1']:.0%}  R@3={stats['recall@3']:.0%}  "
        f"R@5={stats['recall@5']:.0%}  R@10={stats['recall@10']:.0%}  "
        f"MRR={stats['mrr']:.3f}"
    )


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Evaluate QAZ lesson retrieval.")
    parser.add_argument("--split", choices=("all", "dev", "test"), default="all")
    parser.add_argument("--show-misses", action="store_true", help="list questions that missed")
    parser.add_argument("--json", action="store_true", help="machine-readable output")
    parser.add_argument("--gold", default=str(GOLD_PATH), help="gold set path")
    parser.add_argument(
        "--diagnostics",
        action="store_true",
        help="print the score/coverage spread of hits vs misses (why no threshold is used)",
    )
    args = parser.parse_args(argv)

    retriever = Retriever(load_corpus())
    questions = load_gold(Path(args.gold))
    outcomes = evaluate(retriever, questions)

    selected = outcomes if args.split == "all" else [o for o in outcomes if o.split == args.split]

    if args.json:
        print(
            json.dumps(
                {
                    "sections_indexed": len(retriever),
                    "split": args.split,
                    "overall": summarise(selected),
                    "by_split": {
                        name: summarise([o for o in outcomes if o.split == name])
                        for name in ("dev", "test")
                    },
                    "by_paraphrase": {
                        label: summarise([o for o in selected if o.paraphrase is flag])
                        for label, flag in (("direct", False), ("paraphrase", True))
                    },
                    "outcomes": [
                        {
                            "id": o.question_id,
                            "split": o.split,
                            "track": o.track,
                            "paraphrase": o.paraphrase,
                            "question": o.question,
                            "gold": o.gold,
                            "gold_rank": o.rank_of_gold(),
                            "label_overlap": round(o.label_overlap, 2),
                            "top": o.ranked_lessons[:5],
                        }
                        for o in selected
                    ],
                },
                indent=2,
                ensure_ascii=False,
            )
        )
        return 0

    print(f"{len(retriever)} sections indexed over 360 lessons")
    print(f"gold set: {len(questions)} questions\n")

    print_block("all questions", summarise(selected))
    print()
    for name in ("dev", "test"):
        print_block(f"  split = {name}", summarise([o for o in outcomes if o.split == name]))
    print()
    for label, flag in (("direct wording", False), ("paraphrase", True)):
        print_block(
            f"  {label}", summarise([o for o in selected if o.paraphrase is flag])
        )
    print()

    if args.diagnostics:
        print_why_no_threshold(selected)
        print()

    thin = [o for o in selected if o.label_overlap == 0.0]
    if thin:
        print("label check -- gold lesson shares no content word with the question:")
        for o in thin:
            print(f"  {o.question_id}  {o.question!r} -> {o.gold}")
        print()

    misses = [o for o in selected if o.rank_of_gold() is None]
    if args.show_misses:
        print(f"misses ({len(misses)} of {len(selected)}):")
        for o in misses:
            print(f"  {o.question_id} [{o.track}, paraphrase={o.paraphrase}] {o.question!r}")
            print(f"      gold {o.gold} not in top 10; got {o.ranked_lessons[:3]}")
        print()
    elif misses:
        print(f"{len(misses)} of {len(selected)} missed the top 10 (use --show-misses)")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
