#!/usr/bin/env python3
"""Extract every mathematics worked example the numeric checker skipped."""
from __future__ import annotations

import json
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "artifacts"))
import verify_math_examples as verifier  # noqa: E402

TEACHING = ROOT / "qaz_academy" / "data" / "teaching"
OUT_JSON = ROOT / "artifacts" / "symbolic_examples.json"
OUT_MD = ROOT / "artifacts" / "symbolic_examples.md"


def category(lesson: str, prompt: str, steps: list[str]) -> str:
    text = " ".join([prompt, *steps]).lower()
    if any(
        term in text
        for term in (
            "prove", "proof", "induction", "contradiction", "contrapositive",
            "truth table", "tautology", "countermodel", "quantifier", "∀", "∃",
            "cauchy", "undecidable", "gödel", "halting", "equivalence relation",
            "countabl", "uncountabl", "irrational", "homeomorphic", "halt",
            "formalise", "formalize", "field axioms", "abelian group", "bijection",
            "injective", "surjective", "diagonal argument", "equivalence classes",
        )
    ):
        return "proof/logic/foundations"
    if any(
        term in text
        for term in (
            "matrix", "determinant", "eigen", "complex", "contour", "cauchy–riemann",
            "cauchy-riemann", "holomorphic", "analytic", "∮", "z̄", "residue",
            "hamming", "modulo",
        )
    ):
        return "matrix/complex/discrete"
    if any(
        term in text
        for term in (
            "lim_", "lim ", "limit", "differentiate", "derivative", "d/dx",
            "integral", "antiderivative", "∫", "∬", "dy/dx", "gradient",
            "lagrange", "substitution", "integration by parts", "ladder",
            "balloon", "spherical", "differentiate", "f''", "f'(x)",
        )
    ):
        return "calculus/analysis"
    if any(
        term in text
        for term in (
            "probability", "confidence interval", "residual", "entropy",
            "mutual information", "uncertainty", "martingale", "stationary",
            "simulation", "random", "volunteers", "correlation", "causal",
            "gradient descent", "simpson", "trapezoid", "bisection", "newton",
            "euler", "optimise", "optimize", "maximise", "minimise", "linear programming",
        )
    ):
        return "applied/numerical/probability"
    if any(
        term in text
        for term in (
            "domain", "range", "graph", "function", "log_", "logarithm", "sqrt",
            "sequence", "series", "arithmetic", "geometric", "salary", "linear",
            "quadratic", "discriminant", "distance", "midpoint", "slope", "system",
            "inequal", "vertex", "parabola", "exponential", "doubling", "half-life",
            "trigonometric", "radian", "degree",
        )
    ):
        return "algebra/functions"
    if any(
        term in text
        for term in ("place value", "round", "estimate", "factor", "multiple", "divide", "fraction", "decimal", "percent")
    ):
        return "number/arithmetic"
    return "geometry/other"


def main() -> None:
    skipped: list[dict] = []
    for path in sorted(TEACHING.glob("MATH-*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        for idx, worked in enumerate(data["worked"], 1):
            example_checks = 0
            context = " ".join(worked["steps"])
            for step_no, step in enumerate(worked["steps"], 1):
                for chain in verifier.equation_runs(step):
                    checks = verifier.check_chain(data["id"], idx, step_no, chain, context)
                    example_checks += sum(1 for check in checks if check.kind != "skip")
            if example_checks == 0:
                skipped.append(
                    {
                        "lesson": data["id"],
                        "title": data.get("title", ""),
                        "level": data.get("level", ""),
                        "index": idx,
                        "prompt": worked["prompt"],
                        "steps": worked["steps"],
                        "answer": worked.get("answer", ""),
                        "category": category(data["id"], worked["prompt"], worked["steps"]),
                    }
                )

    OUT_JSON.write_text(json.dumps(skipped, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    lines = [
        "# Uncertified mathematics worked examples",
        "",
        f"Extracted from `qaz_academy/data/teaching/MATH-*.json`: **{len(skipped)} examples** with no numeric comparison.",
        "",
        "Status key: `PASS` = claims checked and correct; `NOTE` = correct but imprecise or incomplete wording; `FAIL` = mathematical error.",
        "",
    ]
    for n, ex in enumerate(skipped, 1):
        lines.extend(
            [
                f"## {n}. {ex['lesson']} #{ex['index']} — {ex['category']}",
                "",
                f"**Prompt.** {ex['prompt']}",
                "",
                "**Steps.**",
                "",
            ]
        )
        for i, step in enumerate(ex["steps"], 1):
            lines.append(f"{i}. {step}")
        lines.extend(["", f"**Answer.** {ex['answer']}", "", "**Status.** PENDING", ""])
    OUT_MD.write_text("\n".join(lines), encoding="utf-8")

    counts = Counter(ex["category"] for ex in skipped)
    levels = Counter(ex["level"] for ex in skipped)
    print(f"wrote {len(skipped)} examples to {OUT_JSON.relative_to(ROOT)} and {OUT_MD.relative_to(ROOT)}")
    print("categories:", dict(sorted(counts.items())))
    print("levels:", dict(sorted(levels.items())))
    print("steps:", sum(len(ex["steps"]) for ex in skipped))
    print("markdown lines:", len(lines))


if __name__ == "__main__":
    main()
