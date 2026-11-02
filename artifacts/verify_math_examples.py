#!/usr/bin/env python3
"""Audit the arithmetic printed in every mathematics teaching script.

This is deliberately a *numeric* checker. It extracts equation chains from the
structured worked examples and recomputes each side when the side is a plain
number, ratio, or tuple. Symbolic calculus, matrices and proof claims are
reported as skipped rather than being marked correct without evidence.
"""
from __future__ import annotations

import json
import math
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
TEACHING = ROOT / "qaz_academy" / "data" / "teaching"

NUM = r"(?:\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:\.\d+)?|\.\d+)"
TOKEN_RE = re.compile(
    rf"""
    (?P<space>\s+)
  | (?P<num>{NUM})
  | (?P<word>[A-Za-z\u0370-\u03ff]+(?:[_'][A-Za-z0-9]+)*'?)
  | (?P<sup>[⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻]+)
  | (?P<op>[+\-−–*/×÷·^=≈<>≤≥:;,!%$√°()\[\]|_'])
  | (?P<other>.)
    """,
    re.VERBOSE,
)

FUNCTIONS = {
    "sqrt", "sin", "cos", "tan", "asin", "acos", "atan", "arcsin", "arccos",
    "arctan", "log", "ln", "exp", "abs", "cosh", "sinh", "tanh", "pi",
}
UNITS = {
    "cm", "mm", "km", "m", "kg", "g", "mg", "s", "min", "h", "hr", "hrs",
    "ml", "l", "litre", "litres", "liter", "liters", "dollar", "dollars",
    "cent", "cents", "unit", "units", "item", "items", "person", "people",
    "ticket", "tickets", "hour", "hours", "minute", "minutes", "second",
    "seconds", "day", "days", "week", "weeks", "year", "years", "metre",
    "metres", "meter", "meters", "kilometre", "kilometres", "kilometer",
    "kilometers", "kilogram", "kilograms", "square", "cubic", "degree",
    "degrees", "radian", "radians",
}
MATH_WORDS = FUNCTIONS | UNITS
ALLOWED_UNIT_SUFFIXES = sorted(UNITS, key=len, reverse=True)
INTENTIONAL_FALSE = (
    "contradiction", "inconsistent", "no solution", "false",
    "would require", "not equal", "cannot equal", "impossible",
)
SUPERSCRIPTS = {
    "⁰": "0", "¹": "1", "²": "2", "³": "3", "⁴": "4",
    "⁵": "5", "⁶": "6", "⁷": "7", "⁸": "8", "⁹": "9",
    "⁺": "+", "⁻": "-",
}


@dataclass
class Check:
    lesson: str
    index: int
    step: int
    chain: str
    left: str
    right: str
    kind: str
    ok: bool | None
    note: str = ""


@dataclass
class Result:
    examples: int = 0
    steps: int = 0
    chains: int = 0
    checked: int = 0
    skipped: int = 0
    checks: list[Check] = field(default_factory=list)
    skipped_examples: list[tuple[str, int, str]] = field(default_factory=list)


def math_token(tok: str, kind: str) -> bool:
    if kind in {"num", "sup"}:
        return True
    if kind == "word":
        return (
            len(tok) == 1
            or tok.lower() in MATH_WORDS
            or "_" in tok
            or "'" in tok
            or tok.lower().startswith("log_")
        )
    if kind == "op":
        return tok not in {";", "?"}
    return False


def equation_runs(text: str) -> list[str]:
    runs: list[str] = []
    run: list[str] = []

    def flush() -> None:
        nonlocal run
        s = "".join(run).strip()
        s = re.sub(r"^[:;,]+\s*", "", s)
        if (
            len(s) > 2
            and ("=" in s or "≈" in s)
            and re.search(r"\d", s)
            and not re.match(r"^[=≈]|^[+\-−]\s", s)
        ):
            runs.append(s)
        run = []

    for m in TOKEN_RE.finditer(text):
        tok, kind = m.group(0), m.lastgroup or ""
        if kind == "space" or math_token(tok, kind):
            run.append(tok)
        else:
            flush()
    flush()
    return runs


def split_top_level(s: str, separators: str) -> list[str]:
    parts: list[str] = []
    depth = 0
    start = 0
    for i, ch in enumerate(s):
        if ch in "([":
            depth += 1
        elif ch in ")]":
            depth -= 1
        elif ch in separators and depth == 0:
            parts.append(s[start:i])
            start = i + 1
    parts.append(s[start:])
    return [p.strip() for p in parts if p.strip()]


def strip_units(side: str) -> tuple[str, tuple[str, ...]]:
    s = side.strip().strip(".,;")
    found: list[str] = []
    # Remove a trailing unit phrase such as "dollars per kilogram".
    per = re.search(
        r"\s+(?:dollars?|cents?|units?|items?|people|persons?|tickets?|"
        r"kilometres?|kilometers?|metres?|meters?|hours?|minutes?|seconds?)"
        r"\s+per\s+(?:kilogram|kilograms?|hour|hours?|unit|units?|item|items?|"
        r"person|people|ticket|tickets?|metre|metres?|meter|meters?)\s*$",
        s,
        re.I,
    )
    if per:
        found.append("per-unit")
        s = s[:per.start()].rstrip()
    for _ in range(4):
        s = s.strip()
        if not s:
            break
        lower = s.lower()
        for unit in ALLOWED_UNIT_SUFFIXES:
            # A one-letter unit must be separated from the number; otherwise
            # 1.25m could be a variable rather than 1.25 metres.
            lead = r"\s+" if len(unit) == 1 else r"\s*"
            for pattern in (unit, unit + r"\^[23]", unit + r"s", unit + r"s\^[23]"):
                m = re.search(rf"(?<![A-Za-z]){lead}{pattern}\s*$", lower)
                if m and re.search(r"[\d)]", s[:m.start()]):
                    found.append(unit)
                    s = s[:m.start()].rstrip()
                    break
            else:
                continue
            break
        else:
            break
    return s, tuple(found)


def normalize_expr(side: str) -> str | None:
    """Turn a printed numeric side into a Python expression, or return None."""
    s = side.strip().strip(".,;")
    s = s.replace("−", "-").replace("–", "-").replace("×", "*").replace("·", "*")
    s = s.replace("÷", "/").replace("$", "")
    s = s.replace("≈", "=")
    # Convert superscripts before plain digits; 5² must not become 52.
    s = re.sub(
        r"[⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻]+",
        lambda m: "**(" + "".join(SUPERSCRIPTS[ch] for ch in m.group(0)) + ")",
        s,
    )
    s = s.replace("π", "pi").replace("√", "sqrt")
    s = re.sub(r"\|([^|]+)\|", r"math.fabs(\1)", s)
    s = s.replace("%", "/100")
    s, _units = strip_units(s)
    if not s:
        return None
    # Implicit multiplication, before the identifier check.
    s = re.sub(r"(?<=[\d)])\s*[xX]\s*(?=[\d(])", "*", s)
    s = re.sub(r"(?<=\d)\s*(?=pi\b)", "*", s)
    s = re.sub(r"(?<=\))\s*(?=pi\b)", "*", s)
    s = re.sub(r"(?<=\))\s*(?=\()", "*", s)
    s = re.sub(r"(?<=\d)\s*(?=\()", "*", s)
    s = re.sub(r"(?<=\))\s*(?=\d)", "*", s)
    s = re.sub(r"sqrt\s*([\d.]+)", r"sqrt(\1)", s)
    s = re.sub(r"(?<=\d)\s*(?=sqrt)", "*", s)
    s = re.sub(r"(?<=\))\s*(?=sqrt)", "*", s)
    s = s.replace("^", "**")
    # Logarithms with an explicit base.
    s = re.sub(
        r"\blog_(\d+)\s*\(([^()]*)\)",
        lambda m: f"math.log({m.group(2)}, {m.group(1)})",
        s,
    )
    s = re.sub(
        r"\blog_(\d+)\s+([\d.]+)",
        lambda m: f"math.log({m.group(2)}, {m.group(1)})",
        s,
    )
    s = re.sub(r"\b(arcsin|arccos|arctan)\b",
               lambda m: "math.a" + m.group(1)[3:], s)
    s = re.sub(
        r"\b(sqrt|sin|cos|tan|log|ln|exp|abs|cosh|sinh|tanh|asin|acos|atan)\b",
        lambda m: "math.fabs" if m.group(1) == "abs" else "math." + m.group(1),
        s,
    )
    s = re.sub(r"\bpi\b", "math.pi", s)
    # Anything still alphabetic is a variable or an unsupported function.
    remainder = re.sub(r"math\.[a-z]+", "", s)
    if re.search(r"[A-Za-z]", remainder):
        return None
    if not re.fullmatch(r"[0-9.+\-*/()\s,]+", s):
        return None
    if not re.search(r"\d|math\.pi", s):
        return None
    return s


def eval_side(side: str) -> tuple[Any, str]:
    """Return (number/tuple, note) or (None, reason)."""
    side = side.strip().strip(".,;")
    if not side:
        return None, "empty"
    if ":" in side:
        ratio = split_top_level(side, ":")
        if len(ratio) == 2:
            vals = []
            for part in ratio:
                v, _ = eval_side(part)
                if v is None or isinstance(v, tuple):
                    return None, "ratio-side"
                vals.append(v)
            return ("ratio", vals[0], vals[1]), "ratio"
    # Tuple / list with top-level commas.
    if side.startswith(("(", "[")) and side.endswith((")", "]")):
        inner = side[1:-1]
        parts = split_top_level(inner, ",")
        if len(parts) > 1:
            vals = []
            for p in parts:
                v, _ = eval_side(p)
                if v is None:
                    return None, "tuple-side"
                vals.append(v)
            return tuple(vals), "tuple"
    expr = normalize_expr(side)
    if expr is None:
        return None, "symbolic-or-unit"
    try:
        value = eval(expr, {"__builtins__": {}, "math": math}, {})
    except Exception as exc:  # noqa: BLE001 - report parse/eval failures
        return None, f"eval:{type(exc).__name__}"
    if isinstance(value, bool) or not isinstance(value, (int, float)):
        return None, "not-numeric"
    if not math.isfinite(float(value)):
        return None, "non-finite"
    return float(value), "numeric"


def decimal_places(side: str) -> int:
    values = re.findall(r"\d+\.(\d+)", side)
    return max((len(v) for v in values), default=0)


def numeric_close(a: float, b: float, left: str, right: str) -> bool:
    places = [d for d in (decimal_places(left), decimal_places(right)) if d]
    if places:
        tol = 0.5 * 10 ** (-min(min(places), 6))
    else:
        tol = 1e-7
    return math.isclose(float(a), float(b), rel_tol=tol, abs_tol=tol)


def close(a: Any, b: Any, left: str, right: str) -> bool:
    if isinstance(a, tuple) and isinstance(b, tuple):
        if len(a) != len(b):
            return False
        if a and a[0] == "ratio" and b and b[0] == "ratio":
            return math.isclose(a[1] * b[2], a[2] * b[1], rel_tol=1e-7, abs_tol=1e-7)
        return all(close(x, y, left, right) for x, y in zip(a, b))
    if isinstance(a, (int, float)) and isinstance(b, (int, float)):
        return numeric_close(float(a), float(b), left, right)
    return False


def check_chain(lesson: str, idx: int, step: int, chain: str, context: str) -> list[Check]:
    sides = split_top_level(chain, "=≈")
    if len(sides) < 2:
        return []
    out: list[Check] = []
    for left, right in zip(sides, sides[1:]):
        if any(term in context.lower() for term in INTENTIONAL_FALSE):
            out.append(Check(lesson, idx, step, chain, left, right, "skip", None,
                             "intentional false statement"))
            continue
        if "remainder" in context.lower() or "quotient" in context.lower():
            out.append(Check(lesson, idx, step, chain, left, right, "skip", None,
                             "quotient/remainder statement"))
            continue
        lv, ln = eval_side(left)
        rv, rn = eval_side(right)
        if lv is None or rv is None:
            out.append(Check(lesson, idx, step, chain, left, right, "skip", None,
                             f"{ln}; {rn}"))
        elif isinstance(lv, tuple) and lv and lv[0] == "ratio":
            if not (isinstance(rv, tuple) and rv and rv[0] == "ratio"):
                out.append(Check(lesson, idx, step, chain, left, right, "skip", None,
                                 "ratio vs scalar"))
            else:
                out.append(Check(lesson, idx, step, chain, left, right, "numeric",
                                 close(lv, rv, left, right), f"{lv!r} vs {rv!r}"))
        elif isinstance(rv, tuple) and rv and rv[0] == "ratio":
            out.append(Check(lesson, idx, step, chain, left, right, "skip", None,
                             "scalar vs ratio"))
        elif isinstance(lv, tuple) or isinstance(rv, tuple):
            if isinstance(lv, tuple) and isinstance(rv, tuple):
                out.append(Check(lesson, idx, step, chain, left, right, "numeric",
                                 close(lv, rv, left, right), f"{lv!r} vs {rv!r}"))
            else:
                out.append(Check(lesson, idx, step, chain, left, right, "skip", None,
                                 "tuple vs scalar"))
        else:
            out.append(Check(lesson, idx, step, chain, left, right, "numeric",
                             close(lv, rv, left, right), f"{lv!r} vs {rv!r}"))
    return out


def main() -> int:
    result = Result()
    for path in sorted(TEACHING.glob("MATH-*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        assert len(data["worked"]) >= 4
        for idx, worked in enumerate(data["worked"], 1):
            result.examples += 1
            example_checks = 0
            # A contradiction may be stated in one step and labelled false in
            # the next; use the whole worked run as context.
            worked_context = " ".join(worked["steps"])
            for step_no, step in enumerate(worked["steps"], 1):
                result.steps += 1
                for chain in equation_runs(step):
                    result.chains += 1
                    checks = check_chain(data["id"], idx, step_no, chain, worked_context)
                    result.checks.extend(checks)
                    example_checks += sum(1 for c in checks if c.kind != "skip")
            if example_checks == 0:
                result.skipped_examples.append((data["id"], idx, worked["prompt"]))
    result.checked = sum(1 for c in result.checks if c.kind != "skip")
    result.skipped = sum(1 for c in result.checks if c.kind == "skip")
    failures = [c for c in result.checks if c.ok is False]
    print(f"worked examples: {result.examples}")
    print(f"steps: {result.steps}")
    print(f"equation chains: {result.chains}")
    print(f"numeric comparisons: {result.checked}")
    print(f"skipped comparisons: {result.skipped}")
    print(f"examples with no numeric comparison: {len(result.skipped_examples)}")
    print(f"FAILURES: {len(failures)}")
    for c in failures:
        print(f"  {c.lesson} worked {c.index} step {c.step}: {c.chain}")
        print(f"    {c.left!r} = {c.right!r}; {c.note}")
    if result.skipped_examples:
        print("\nExamples without a numeric check:")
        for lesson, idx, prompt in result.skipped_examples:
            print(f"  {lesson} #{idx}: {prompt}")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
