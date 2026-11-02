"""The teaching scripts name a real lesson and its real pack; nothing is orphaned."""
from __future__ import annotations

import ast
import json
import math
import re
import unittest
from copy import deepcopy
from pathlib import Path

from qaz_academy import load_catalog

PACKAGE = Path(__file__).resolve().parents[1]
ROOT = PACKAGE.parent
TEACHING = PACKAGE / "data" / "teaching"
PACKS = PACKAGE / "lessons" / "mathematics"
CATALOG = PACKAGE / "data" / "academy.json"
MATHEMATICS_SOURCE = ROOT / "scripts" / "qaz_mathematics.py"
CLAIMS = PACKAGE / "tests" / "data" / "math_claim_registry.json"

_FORMULA_FUNCTIONS = {
    "acos": math.acos,
    "acosh": math.acosh,
    "log2": math.log2,
    "sqrt": math.sqrt,
}
_FORMULA_NAMES = {"pi": math.pi}
_NUMBER = re.compile(r"(?<![\w.])[-+]?(?:\d[\d,_]*(?:\.\d+)?|\.\d+)(?!\d)")
_FRACTION = re.compile(r"(?<![\w.])([-+]?\d+)\s*/\s*(\d+)(?!\d)")


def _load_claim_registry() -> dict:
    return json.loads(CLAIMS.read_text(encoding="utf-8"))


def _is_number(value: object) -> bool:
    return isinstance(value, (int, float)) and not isinstance(value, bool)


def _evaluate_formula(expression: str) -> float:
    """Evaluate the registry's arithmetic without exposing Python itself."""
    try:
        tree = ast.parse(expression, mode="eval")
    except SyntaxError as exc:
        raise ValueError(f"invalid formula syntax: {expression!r}") from exc

    def evaluate(node: ast.AST) -> float:
        if isinstance(node, ast.Expression):
            return evaluate(node.body)
        if isinstance(node, ast.Constant) and _is_number(node.value):
            return float(node.value)
        if isinstance(node, ast.Name):
            if node.id not in _FORMULA_NAMES:
                raise ValueError(f"unknown formula name: {node.id}")
            return float(_FORMULA_NAMES[node.id])
        if isinstance(node, ast.UnaryOp) and isinstance(node.op, (ast.UAdd, ast.USub)):
            value = evaluate(node.operand)
            return value if isinstance(node.op, ast.UAdd) else -value
        if isinstance(node, ast.BinOp) and isinstance(
            node.op, (ast.Add, ast.Sub, ast.Mult, ast.Div, ast.Pow)
        ):
            left = evaluate(node.left)
            right = evaluate(node.right)
            if isinstance(node.op, ast.Add):
                return left + right
            if isinstance(node.op, ast.Sub):
                return left - right
            if isinstance(node.op, ast.Mult):
                return left * right
            if isinstance(node.op, ast.Div):
                return left / right
            return left**right
        if isinstance(node, ast.Call):
            if (
                not isinstance(node.func, ast.Name)
                or node.func.id not in _FORMULA_FUNCTIONS
                or node.keywords
                or len(node.args) != 1
            ):
                raise ValueError("formula calls are restricted to one-argument helpers")
            return float(_FORMULA_FUNCTIONS[node.func.id](evaluate(node.args[0])))
        raise ValueError(f"unsupported formula element: {type(node).__name__}")

    try:
        value = evaluate(tree)
    except (ArithmeticError, TypeError, ValueError) as exc:
        raise ValueError(f"invalid formula {expression!r}: {exc}") from exc
    if not math.isfinite(value):
        raise ValueError(f"formula is not finite: {expression!r}")
    return value


def _numeric_values(text: str) -> list[float]:
    """Read decimals, grouped integers and simple fractions from an artifact."""
    text = text.replace("\u2212", "-")
    values: list[float] = []
    for match in _FRACTION.finditer(text):
        numerator = int(match.group(1))
        denominator = int(match.group(2))
        if denominator:
            values.append(numerator / denominator)
    for match in _NUMBER.finditer(text):
        raw = match.group(0).replace(",", "").replace("_", "")
        try:
            values.append(float(raw))
        except ValueError:
            continue
    return values


def _formula_errors(registry: dict) -> list[str]:
    errors: list[str] = []
    for claim in registry["claims"]:
        for check in claim["checks"]:
            formula = check.get("formula")
            if formula is None:
                continue
            try:
                actual = _evaluate_formula(formula)
            except ValueError as exc:
                errors.append(f"{claim['id']} / {check['label']}: {exc}")
                continue
            expected = float(check["expected"])
            tolerance = float(check["tolerance"])
            if abs(actual - expected) > tolerance:
                errors.append(
                    f"{claim['id']} / {check['label']}: formula gives "
                    f"{actual!r}, expected {expected!r} +/- {tolerance!r}"
                )
    return errors


def _artifact_texts(lesson_id: str, shared_text: dict[str, str]) -> dict[str, str]:
    return {
        **shared_text,
        "teaching script": (TEACHING / f"{lesson_id}.json").read_text(
            encoding="utf-8"
        ),
        "pack": (PACKS / f"{lesson_id}.md").read_text(encoding="utf-8"),
    }


def _claim_evidence_errors(
    claim: dict, texts: dict[str, str], numbers: dict[str, list[float]]
) -> list[tuple[str, str]]:
    errors: list[tuple[str, str]] = []
    for artifact, text in texts.items():
        for phrase in claim["required"]:
            if phrase not in text:
                errors.append((artifact, f"missing required phrase: {phrase!r}"))
        for phrase in claim["forbidden"]:
            if phrase in text:
                errors.append((artifact, f"found forbidden phrase: {phrase!r}"))
    for check in claim["checks"]:
        expected = float(check["expected"])
        tolerance = float(check["tolerance"])
        for artifact, values in numbers.items():
            if not any(abs(value - expected) <= tolerance for value in values):
                errors.append(
                    (
                        artifact,
                        f"{check['label']}: expected {expected} "
                        f"within {tolerance}",
                    )
                )
    return errors


class TeachingScriptTest(unittest.TestCase):
    def test_every_script_describes_a_catalog_lesson(self):
        catalog = load_catalog()
        by_id = {lesson.id: lesson for lesson in catalog.lessons()}
        scripts = sorted(TEACHING.glob("*.json"))
        self.assertTrue(scripts, "no teaching scripts found")

        for path in scripts:
            with self.subTest(script=path.name):
                data = json.loads(path.read_text(encoding="utf-8"))
                self.assertEqual(data["schema"], 1)
                lesson = by_id[data["id"]]
                self.assertEqual(data["title"], lesson.title)
                self.assertEqual(data["track"], "mathematics")
                self.assertEqual(data["citation"], f"file:{lesson.deep}")
                self.assertTrue(data["opening"].strip())
                self.assertGreaterEqual(len(data["worked"]), 4)
                for worked in data["worked"]:
                    self.assertTrue(worked["steps"])
                    self.assertTrue(worked["answer"].strip())
                self.assertGreaterEqual(len(data["practice"]), 4)
                for item in data["practice"]:
                    self.assertTrue(item["answers"], item["prompt"])
                    self.assertTrue(item["hint"].strip(), item["prompt"])
                self.assertTrue(data["check"]["prompt"].strip())
                self.assertTrue(data["check"]["answers"])
                self.assertTrue(data["check"]["hint"].strip())

    def test_math_claim_registry_is_well_formed(self):
        registry = _load_claim_registry()
        self.assertEqual(registry["schema"], 2)
        claims = registry["claims"]
        self.assertTrue(claims, "claim registry is empty")
        catalog = {lesson.id for lesson in load_catalog().lessons()}
        seen: set[str] = set()
        required_keys = {
            "id",
            "lesson",
            "example",
            "summary",
            "required",
            "forbidden",
            "checks",
        }

        for index, claim in enumerate(claims):
            label = claim.get("id", index) if isinstance(claim, dict) else index
            with self.subTest(claim=label):
                self.assertIsInstance(claim, dict)
                self.assertTrue(required_keys <= set(claim))
                self.assertIsInstance(claim["id"], str)
                self.assertTrue(claim["id"].strip())
                self.assertNotIn(claim["id"], seen)
                seen.add(claim["id"])
                self.assertIsInstance(claim["lesson"], str)
                self.assertIn(claim["lesson"], catalog)
                self.assertIsInstance(claim["example"], int)
                self.assertGreaterEqual(claim["example"], 1)
                self.assertIsInstance(claim["summary"], str)
                self.assertTrue(claim["summary"].strip())

                teaching = json.loads(
                    (TEACHING / f"{claim['lesson']}.json").read_text(
                        encoding="utf-8"
                    )
                )
                self.assertLessEqual(claim["example"], len(teaching["worked"]))

                for field in ("required", "forbidden"):
                    self.assertIsInstance(claim[field], list)
                    self.assertEqual(len(claim[field]), len(set(claim[field])))
                    for phrase in claim[field]:
                        self.assertIsInstance(phrase, str)
                        self.assertTrue(phrase.strip())
                self.assertFalse(
                    set(claim["required"]) & set(claim["forbidden"])
                )
                self.assertIsInstance(claim["checks"], list)
                self.assertTrue(
                    claim["required"] or claim["checks"],
                    "a claim needs a textual anchor or a numeric check",
                )

                seen_checks: set[str] = set()
                for check in claim["checks"]:
                    self.assertIsInstance(check, dict)
                    self.assertEqual(check.get("type"), "number")
                    self.assertTrue(
                        {"type", "label", "expected", "tolerance"} <= set(check)
                    )
                    self.assertIsInstance(check["label"], str)
                    self.assertTrue(check["label"].strip())
                    self.assertNotIn(check["label"], seen_checks)
                    seen_checks.add(check["label"])
                    self.assertTrue(_is_number(check["expected"]))
                    self.assertTrue(math.isfinite(check["expected"]))
                    self.assertTrue(_is_number(check["tolerance"]))
                    self.assertGreaterEqual(check["tolerance"], 0)
                    self.assertTrue(math.isfinite(check["tolerance"]))
                    if "formula" in check:
                        self.assertIsInstance(check["formula"], str)
                        self.assertTrue(check["formula"].strip())

        formula_errors = _formula_errors(registry)
        self.assertEqual(formula_errors, [], "\n".join(formula_errors))

    def test_audited_math_claims_stay_aligned(self):
        """Every registered anchor and numeric value must survive in every form."""
        registry = _load_claim_registry()
        shared_text = {
            "generator": MATHEMATICS_SOURCE.read_text(encoding="utf-8"),
            "catalog": CATALOG.read_text(encoding="utf-8"),
        }

        for claim in registry["claims"]:
            texts = _artifact_texts(claim["lesson"], shared_text)
            numbers = {
                artifact: _numeric_values(text)
                for artifact, text in texts.items()
            }
            errors = _claim_evidence_errors(claim, texts, numbers)
            with self.subTest(claim=claim["id"]):
                self.assertFalse(
                    errors,
                    "\n".join(
                        f"{artifact}: {message}" for artifact, message in errors
                    ),
                )

    def test_math_claim_formula_evaluator_refuses_executable_formula(self):
        with self.assertRaises(ValueError):
            _evaluate_formula("__import__('os').system('false')")

    def test_math_claim_gate_rejects_corrupted_formula(self):
        registry = deepcopy(_load_claim_registry())
        claim = next(
            claim
            for claim in registry["claims"]
            if claim["id"] == "MATH-L3-04-02-salary-totals"
        )
        check = next(
            check
            for check in claim["checks"]
            if check["label"] == "geometric 20-year total"
        )
        check["formula"] = "40000*(1.04**20 - 1)/(1.04 + 1)"

        errors = _formula_errors(registry)
        self.assertTrue(
            any(
                claim["id"] in error and check["label"] in error
                for error in errors
            ),
            errors,
        )

    def test_math_claim_gate_rejects_corrupted_lesson_value(self):
        claim = next(
            claim
            for claim in _load_claim_registry()["claims"]
            if claim["id"] == "MATH-L0-01-01-zero-removal"
        )
        shared_text = {
            "generator": MATHEMATICS_SOURCE.read_text(encoding="utf-8"),
            "catalog": CATALOG.read_text(encoding="utf-8"),
        }
        texts = _artifact_texts(claim["lesson"], shared_text)
        numbers = {
            artifact: _numeric_values(text)
            for artifact, text in texts.items()
        }
        self.assertEqual(_claim_evidence_errors(claim, texts, numbers), [])

        original = "3,508"
        self.assertIn(original, texts["teaching script"])
        texts["teaching script"] = texts["teaching script"].replace(
            original, "3,500"
        )
        numbers["teaching script"] = _numeric_values(texts["teaching script"])
        errors = _claim_evidence_errors(claim, texts, numbers)
        self.assertEqual(
            {artifact for artifact, _ in errors},
            {"teaching script"},
            errors,
        )
        self.assertTrue(
            any(
                "without the thousands zero" in message
                for _, message in errors
            ),
            errors,
        )

    def test_mathematics_packs_have_no_literal_paragraph_markers(self):
        pack_root = Path(__file__).resolve().parents[1] / "lessons" / "mathematics"
        for path in sorted(pack_root.glob("MATH-*.md")):
            with self.subTest(pack=path.name):
                self.assertNotIn(
                    r"\n\n",
                    path.read_text(encoding="utf-8"),
                    f"{path.name} contains literal escaped paragraph markers",
                )

    def test_mathematics_packs_have_four_labelled_examples(self):
        pack_root = Path(__file__).resolve().parents[1] / "lessons" / "mathematics"
        for path in sorted(pack_root.glob("MATH-*.md")):
            with self.subTest(pack=path.name):
                text = path.read_text(encoding="utf-8")
                section = re.search(
                    r"## 5\. Work(?:ed|ing) example\s*(.*?)\n## 6\.", text, re.S
                )
                self.assertIsNotNone(section, f"{path.name} has no worked-example section")
                labels = re.findall(r"\*\*Example\s+\d+\b", section.group(1))
                self.assertEqual(
                    len(labels),
                    4,
                    f"{path.name} has {len(labels)} labelled examples, expected 4",
                )


if __name__ == "__main__":
    unittest.main()
