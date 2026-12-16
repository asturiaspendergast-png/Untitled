"""QAZ Calculator — a small, safe expression calculator.

This is the quick calculator app. Gem remains the full visual instrument on the
reference desktop. This module evaluates one expression, reads expressions from
standard input, or starts a small REPL. It uses ``ast`` and an explicit allow
list; it never calls ``eval``.

    python3 -m apps.qaz_calculator "2 + 3 * 4"
    python3 -m apps.qaz_calculator "sqrt(144) + 2^3"
    python3 -m apps.qaz_calculator --degrees "sin(30)"
    python3 -m apps.qaz_calculator --repl
    printf '1/3\\n2**10\\n' | python3 -m apps.qaz_calculator
"""
from __future__ import annotations

import argparse
import ast
import json
import math
import operator
import sys
from typing import Any

MAX_EXPONENT = 1000
MAX_INPUT = 4000

BINARY = {
    ast.Add: operator.add,
    ast.Sub: operator.sub,
    ast.Mult: operator.mul,
    ast.Div: operator.truediv,
    ast.FloorDiv: operator.floordiv,
    ast.Mod: operator.mod,
    ast.Pow: operator.pow,
}
UNARY = {ast.UAdd: operator.pos, ast.USub: operator.neg}
CONSTANTS = {"pi": math.pi, "e": math.e, "tau": math.tau}


class CalculatorError(ValueError):
    """An expression the calculator refuses to evaluate."""


def _number(value: float | int) -> float | int:
    if isinstance(value, complex) or not math.isfinite(float(value)):
        raise CalculatorError("the result is not a finite number")
    return value


def _sqrt(value: float) -> float:
    if value < 0:
        raise CalculatorError("sqrt needs a non-negative number")
    return math.sqrt(value)


def _log(value: float) -> float:
    if value <= 0:
        raise CalculatorError("log needs a positive number")
    return math.log(value)


def _log10(value: float) -> float:
    if value <= 0:
        raise CalculatorError("log10 needs a positive number")
    return math.log10(value)


def functions(degrees: bool = False) -> dict[str, Any]:
    def trig(fn):
        def wrapped(value: float) -> float:
            return fn(math.radians(value)) if degrees else fn(value)
        return wrapped

    def inverse(fn):
        def wrapped(value: float) -> float:
            result = fn(value)
            return math.degrees(result) if degrees else result
        return wrapped

    return {
        "sqrt": _sqrt,
        "sin": trig(math.sin),
        "cos": trig(math.cos),
        "tan": trig(math.tan),
        "asin": inverse(math.asin),
        "acos": inverse(math.acos),
        "atan": inverse(math.atan),
        "log": _log,
        "ln": _log,
        "log10": _log10,
        "exp": math.exp,
        "abs": abs,
        "round": round,
        "floor": math.floor,
        "ceil": math.ceil,
        "min": min,
        "max": max,
    }


def _check(node: ast.AST, degrees: bool) -> float | int:
    if isinstance(node, ast.Expression):
        return _check(node.body, degrees)
    if isinstance(node, ast.Constant):
        if isinstance(node.value, bool) or not isinstance(node.value, (int, float)):
            raise CalculatorError("only numbers are allowed")
        return _number(node.value)
    if isinstance(node, ast.Name):
        if node.id in CONSTANTS:
            return CONSTANTS[node.id]
        raise CalculatorError(f"unknown name: {node.id}")
    if isinstance(node, ast.BinOp):
        fn = BINARY.get(type(node.op))
        if fn is None:
            raise CalculatorError("that operator is not allowed")
        left = _check(node.left, degrees)
        right = _check(node.right, degrees)
        if isinstance(node.op, ast.Pow):
            if abs(float(right)) > MAX_EXPONENT:
                raise CalculatorError(f"exponent is larger than {MAX_EXPONENT}")
        if isinstance(node.op, (ast.Div, ast.FloorDiv, ast.Mod)) and right == 0:
            raise CalculatorError("division by zero")
        try:
            return _number(fn(left, right))
        except (ArithmeticError, ValueError) as error:
            raise CalculatorError(str(error)) from error
    if isinstance(node, ast.UnaryOp):
        fn = UNARY.get(type(node.op))
        if fn is None:
            raise CalculatorError("that unary operator is not allowed")
        return _number(fn(_check(node.operand, degrees)))
    if isinstance(node, ast.Call):
        if not isinstance(node.func, ast.Name):
            raise CalculatorError("only named functions are allowed")
        table = functions(degrees)
        fn = table.get(node.func.id)
        if fn is None:
            raise CalculatorError(f"unknown function: {node.func.id}")
        if node.keywords:
            raise CalculatorError("keyword arguments are not allowed")
        args = [_check(arg, degrees) for arg in node.args]
        try:
            return _number(fn(*args))
        except (ArithmeticError, ValueError) as error:
            raise CalculatorError(str(error)) from error
    raise CalculatorError(f"that expression is not allowed: {type(node).__name__}")


def evaluate(expression: str, *, degrees: bool = False) -> float | int:
    """Evaluate one expression with the allow-listed grammar."""
    text = expression.strip().replace("^", "**")
    if not text:
        raise CalculatorError("the expression is empty")
    if len(text) > MAX_INPUT:
        raise CalculatorError(f"the expression is longer than {MAX_INPUT} characters")
    try:
        tree = ast.parse(text, mode="eval")
    except SyntaxError as error:
        raise CalculatorError(f"invalid expression: {error.msg}") from error
    return _check(tree, degrees)


def format_result(value: float | int) -> str:
    if isinstance(value, int):
        return str(value)
    if value.is_integer() and abs(value) < 1e18:
        return str(int(value))
    return format(value, ".15g")


def _run_repl(degrees: bool) -> int:
    print("QAZ Calculator · type an expression, or 'quit'")
    while True:
        try:
            line = input("qaz> ")
        except (EOFError, KeyboardInterrupt):
            print()
            return 0
        if line.strip().lower() in {"quit", "exit"}:
            return 0
        if not line.strip():
            continue
        try:
            print(format_result(evaluate(line, degrees=degrees)))
        except CalculatorError as error:
            print(f"error: {error}")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="QAZ quick calculator.")
    parser.add_argument("expression", nargs="?", help="one expression; omit for stdin or --repl")
    parser.add_argument("--degrees", action="store_true", help="use degrees for trigonometry")
    parser.add_argument("--json", action="store_true", help="print a JSON result")
    parser.add_argument("--repl", action="store_true", help="start an interactive loop")
    args = parser.parse_args(argv)

    if args.repl:
        return _run_repl(args.degrees)

    expression = args.expression
    if expression is None:
        if sys.stdin.isatty():
            return _run_repl(args.degrees)
        expression = sys.stdin.read()

    try:
        value = evaluate(expression, degrees=args.degrees)
    except CalculatorError as error:
        print(f"qaz-calculator: {error}", file=sys.stderr)
        return 2
    if args.json:
        print(json.dumps({"expression": expression.strip(), "result": value, "degrees": args.degrees}))
    else:
        print(format_result(value))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
