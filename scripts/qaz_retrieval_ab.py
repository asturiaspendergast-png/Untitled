"""Run the Phase 3 gate: does retrieval actually improve answers?

Recall (measured by ``qaz_retrieval_eval.py``) says whether the right passage is
retrievable.  It does not say whether handing that passage to a model produces a
better answer -- a distractor passage can make an answer worse, and a confident
model can ignore good context.  Only a comparison of the two conditions answers
that, and only a human can judge which answer a learner is better served by.

So this script does the mechanical part and refuses the part it cannot honestly
do:

1. it asks the model the same question twice, once with no context (``base``)
   and once with the retrieved passages and their citations (``rag``);
2. it shuffles the two answers per question and writes a review sheet that does
   not say which is which, plus a separate key;
3. it records the citations each answer was given, so any claim can be checked.

If no generator is configured it prints the requests it *would* send and exits
non-zero.  It does not fabricate answers, and it does not call a remote service
on its own: a local server is the expected arrangement.

Generator configuration (any OpenAI-compatible ``/chat/completions``)::

    export QAZ_GENERATOR_URL=http://127.0.0.1:8080/v1
    export QAZ_GENERATOR_MODEL=qwen2.5-0.5b-instruct
    python3 scripts/qaz_retrieval_ab.py --out artifacts/ab

Then rate each answer in ``artifacts/ab/review.md`` (1-5, plus "correct",
"cites a real lesson", "admits it doesn't know") and run with ``--tally`` to
compare the two conditions against the sheet and the key.

Usage::

    python3 scripts/qaz_retrieval_ab.py --dry-run          # show what would be sent
    python3 scripts/qaz_retrieval_ab.py --out artifacts/ab # produce the sheet
    python3 scripts/qaz_retrieval_ab.py --out artifacts/ab --tally
"""

from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
import argparse
import json
import os
import random
import sys
import time
import urllib.error
import urllib.request

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from qaz_academy.retrieval import Retriever, load_corpus  # noqa: E402

GOLD_PATH = (
    Path(__file__).resolve().parent.parent
    / "qaz_academy"
    / "tests"
    / "data"
    / "qaz_retrieval_gold.json"
)

SYSTEM = (
    "You are a QAZ Academy mentor. Answer the learner's question directly and "
    "briefly. If you do not know, say so plainly rather than guessing."
)
RAG_INSTRUCTION = (
    "Use the lesson extracts below where they help. Cite the lesson id for any "
    "claim you take from them, like (SCI-L1-04-03). If the extracts do not "
    "answer the question, say so instead of inventing a lesson.\n\n"
    "Lesson extracts:\n{context}"
)
CONTEXT_CHARS = 900
CONTEXT_PASSAGES = 3


@dataclass
class Answer:
    question_id: str
    condition: str
    text: str
    citations: list[str]
    seconds: float


def build_context(retriever: Retriever, question: str) -> tuple[str, list[str]]:
    results = retriever.search(question, top=CONTEXT_PASSAGES)
    blocks: list[str] = []
    citations: list[str] = []
    for result in results:
        text = " ".join(result.chunk.text.split())[:CONTEXT_CHARS]
        blocks.append(f"[{result.chunk.lesson_id} · {result.chunk.section}]\n{text}")
        citations.append(result.chunk.citation)
    return "\n\n".join(blocks), citations


def prompt_for(question: str, context: str | None) -> list[dict[str, str]]:
    messages = [{"role": "system", "content": SYSTEM}]
    if context:
        messages.append(
            {"role": "system", "content": RAG_INSTRUCTION.format(context=context)}
        )
    messages.append({"role": "user", "content": question})
    return messages


def call_generator(url: str, model: str, messages: list[dict[str, str]], timeout: int = 120) -> str:
    endpoint = url.rstrip("/")
    if not endpoint.endswith("/chat/completions"):
        endpoint = f"{endpoint}/chat/completions"
    payload = json.dumps(
        {"model": model, "messages": messages, "temperature": 0.0, "max_tokens": 220}
    ).encode("utf-8")
    request = urllib.request.Request(
        endpoint,
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=timeout) as response:
        body = json.loads(response.read().decode("utf-8"))
    try:
        return body["choices"][0]["message"]["content"].strip()
    except (KeyError, IndexError) as exc:  # pragma: no cover - defensive
        raise RuntimeError(f"unexpected generator response: {body}") from exc


def write_sheet(records: list[dict], out: Path, seed: int) -> None:
    rng = random.Random(seed)
    lines = [
        "# Blind review -- base answer vs retrieval-augmented answer",
        "",
        "Two answers per question, in random order. Score each 1-5 for how well it",
        "serves a learner. Do not try to guess which is which; the key is separate.",
        "",
    ]
    key: list[dict] = []
    for record in records:
        pair = [("base", record["base"]), ("rag", record["rag"])]
        rng.shuffle(pair)
        labels = ["A", "B"]
        lines.append(f"## {record['id']} -- {record['question']}")
        lines.append("")
        for label, (condition, text) in zip(labels, pair):
            lines.append(f"**Answer {label}**")
            lines.append("")
            lines.append(text or "_(empty)_")
            lines.append("")
            lines.append(f"- score (1-5): \n- correct: yes / no / partly")
            lines.append(f"- cites a real lesson: yes / no / n/a")
            lines.append("")
        key.append(
            {
                "id": record["id"],
                "question": record["question"],
                "gold": record["gold"],
                "A": pair[0][0],
                "B": pair[1][0],
                "rag_citations": record["rag_citations"],
            }
        )
        lines.append("---")
        lines.append("")

    out.mkdir(parents=True, exist_ok=True)
    (out / "review.md").write_text("\n".join(lines), encoding="utf-8")
    (out / "key.json").write_text(json.dumps(key, indent=2, ensure_ascii=False), encoding="utf-8")


def tally(out: Path) -> int:
    sheet_path = out / "review.md"
    key_path = out / "key.json"
    if not sheet_path.is_file() or not key_path.is_file():
        print(f"nothing to tally: {sheet_path} or {key_path} missing", file=sys.stderr)
        return 2

    key = json.loads(key_path.read_text(encoding="utf-8"))
    text = sheet_path.read_text(encoding="utf-8")
    blocks = text.split("## ")[1:]
    scored: dict[str, list[float]] = {"base": [], "rag": []}
    mapping = {item["id"]: item for item in key}

    for block in blocks:
        question_id = block.split(" -- ", 1)[0].strip()
        entry = mapping.get(question_id)
        if not entry:
            continue
        for label in ("A", "B"):
            marker = f"**Answer {label}**"
            if marker not in block:
                continue
            segment = block.split(marker, 1)[1].split(f"**Answer {'B' if label == 'A' else 'A'}**", 1)[0]
            for line in segment.splitlines():
                if line.strip().startswith("- score (1-5):"):
                    raw = line.split(":", 1)[1].strip()
                    try:
                        scored[entry[label]].append(float(raw))
                    except ValueError:
                        pass

    print(f"review sheet: {sheet_path}")
    for condition in ("base", "rag"):
        values = scored[condition]
        if values:
            print(f"  {condition:<5} n={len(values):<3} mean={sum(values) / len(values):.2f}")
        else:
            print(f"  {condition:<5} no scores found yet")
    if not scored["base"] or not scored["rag"]:
        print("\nFill in the '- score (1-5):' lines in review.md, then re-run --tally.")
        return 1
    base_mean = sum(scored["base"]) / len(scored["base"])
    rag_mean = sum(scored["rag"]) / len(scored["rag"])
    verdict = "retrieval wins" if rag_mean > base_mean else "no gain from retrieval"
    print(f"\n  gate: {verdict} ({rag_mean - base_mean:+.2f} mean score)")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Blind A/B: base vs retrieval-augmented.")
    parser.add_argument("--out", default="artifacts/ab", help="output directory")
    parser.add_argument("--gold", default=str(GOLD_PATH), help="gold set path")
    parser.add_argument("--split", choices=("all", "dev", "test"), default="all")
    parser.add_argument("--seed", type=int, default=20261025, help="shuffle seed")
    parser.add_argument("--url", default=os.environ.get("QAZ_GENERATOR_URL"), help="OpenAI-compatible base URL")
    parser.add_argument("--model", default=os.environ.get("QAZ_GENERATOR_MODEL"), help="model name")
    parser.add_argument("--dry-run", action="store_true", help="print requests, call nothing")
    parser.add_argument("--tally", action="store_true", help="score a filled-in sheet")
    parser.add_argument("--limit", type=int, default=0, help="only the first N questions")
    args = parser.parse_args(argv)

    out = Path(args.out)
    if args.tally:
        return tally(out)

    retriever = Retriever(load_corpus())
    questions = json.loads(Path(args.gold).read_text(encoding="utf-8"))["questions"]
    if args.split != "all":
        questions = [q for q in questions if q["split"] == args.split]
    if args.limit:
        questions = questions[: args.limit]

    records: list[dict] = []
    for item in questions:
        context, citations = build_context(retriever, item["question"])
        if args.dry_run:
            print(f"--- {item['id']}: {item['question']}")
            print(f"    base  : {json.dumps(prompt_for(item['question'], None)[-1]['content'])}")
            print(f"    rag   : {len(context)} chars of context, {len(citations)} citations")
            continue
        if not args.url or not args.model:
            print(
                "error: no generator configured.\n"
                "  set QAZ_GENERATOR_URL (e.g. http://127.0.0.1:8080/v1) and\n"
                "  QAZ_GENERATOR_MODEL, or pass --url/--model.\n"
                "  This script will not invent answers to review.",
                file=sys.stderr,
            )
            return 2

        base_messages = prompt_for(item["question"], None)
        rag_messages = prompt_for(item["question"], context)

        started = time.perf_counter()
        base_text = call_generator(args.url, args.model, base_messages)
        base_seconds = time.perf_counter() - started

        started = time.perf_counter()
        rag_text = call_generator(args.url, args.model, rag_messages)
        rag_seconds = time.perf_counter() - started

        records.append(
            {
                "id": item["id"],
                "question": item["question"],
                "gold": item["gold"],
                "base": base_text,
                "base_seconds": round(base_seconds, 2),
                "rag": rag_text,
                "rag_seconds": round(rag_seconds, 2),
                "rag_citations": citations,
            }
        )
        print(f"{item['id']}: base {base_seconds:.1f}s  rag {rag_seconds:.1f}s")

    if args.dry_run:
        print(f"\n{len(questions)} questions prepared; nothing was sent.")
        return 0

    out.mkdir(parents=True, exist_ok=True)
    (out / "answers.json").write_text(
        json.dumps(records, indent=2, ensure_ascii=False), encoding="utf-8"
    )
    write_sheet(records, out, args.seed)
    print(f"\nwrote {out / 'answers.json'}, {out / 'review.md'}, {out / 'key.json'}")
    print("Rate the answers in review.md, then run again with --tally.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
